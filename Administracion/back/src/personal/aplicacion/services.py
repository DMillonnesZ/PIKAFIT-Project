"""
Gestión del personal (HU-005 asignación de cargos y HU-007 alta del personal).

No conoce HTTP: recibe datos validados y lanza excepciones de dominio. Eliminar una cuenta la quita de la lista y le
impide entrar, pero el documento nunca se borra: su historial (bitácora, pases validados) se conserva. Cada cambio
queda en la bitácora.

Quién gestiona a quién:
- La gerencia general registra y modifica a la gerencia, a los jefes de sede y a los jefes de clínica. Un jefe de
  sede los consulta sin modificarlos (ve a los jefes de sede y de clínica).
- Los recepcionistas son de cada clínica: solo su jefe los registra y modifica (clinicas.aplicacion.mi_clinica). El
  gimnasio no los ve ni los toca.
Las funciones que terminan en _cuenta reciben la cuenta ya validada por quien la gestiona; las demás, el
identificador que llega del gimnasio.

Nadie puede cambiar su propio cargo ni desactivarse: como quien hace estos cambios es una cuenta activa con permiso,
siempre queda al menos una.
"""
import logging
from typing import Any

from django.utils import timezone
from rest_framework.exceptions import ValidationError

from bitacora.aplicacion import services as bitacora
from bitacora.persistencia.models import TipoEvento
from core.excepciones import RecursoNoEncontrado
from core.identificadores import extraer_codigo
from cuenta.aplicacion import services as cuenta_services
from cuenta.aplicacion.alcance import cargo_de, es_general, sede_principal
from cuenta.persistencia.models import Administrador, CodigoRecuperacion, IntentoInicioSesion
from cuenta.dominio.roles import Cargo, Rol
from sedes.persistencia.models import Sede

from clinicas.aplicacion import services as clinicas
from clinicas.persistencia.models import Clinica
from sedes.aplicacion import services as sedes

from personal.dominio.excepciones import DatoDuplicado, OperacionNoPermitida

registro = logging.getLogger("personal")

MENSAJE_SIN_CLINICAS = "Aún no hay clínicas registradas. Primero registra la clínica en el módulo Clínicas."
MENSAJE_SIN_SEDES = "Primero registra otra sede en Sedes: la principal es de la gerencia general."
CAMPOS_DATOS = ("nombres", "apellidos", "dni")
LARGO_VALOR_BITACORA = 200
# Dominio reservado (RFC 2606): nunca recibe correos. Reemplaza el correo de una cuenta eliminada para liberarlo.
DOMINIO_ELIMINADAS = "cuenta-eliminada.invalid"


# Utilidades internas
def _del_gimnasio():
    """Las cuentas que gestiona el gimnasio: todas salvo las eliminadas y los recepcionistas (son de cada clínica)."""
    return Administrador.objects.filter(eliminado=False).exclude(rol=Rol.RECEPCIONISTA_CLINICA)


def _obtener(identificador) -> Administrador:
    """Cuenta del gimnasio por su identificador público (slug-código o solo el código); si no existe, 404."""
    codigo = extraer_codigo(identificador)
    cuenta = _del_gimnasio().filter(codigo=codigo).first() if codigo else None
    if cuenta is None:
        raise RecursoNoEncontrado("La cuenta del personal no existe.")
    return cuenta


def _validar_unicos(correo=None, dni=None, excluir=None):
    """El correo y el DNI no pueden repetirse entre las cuentas del personal (CA de la HU-007)."""
    cuentas = Administrador.objects.all()
    if excluir is not None:
        cuentas = cuentas.exclude(pk=excluir.pk)
    if correo and cuentas.filter(correo=correo).exists():
        raise DatoDuplicado("correo", "Este correo ya está registrado.")
    if dni and cuentas.filter(dni=dni).exists():
        raise DatoDuplicado("dni", "Este DNI ya está registrado.")


def _clinica_del_jefe(identificador) -> Clinica:
    """Clínica del jefe de clínica: obligatoria, activa y vigente."""
    if not identificador:
        mensaje = "Elige la clínica." if clinicas.hay_clinicas_activas() else MENSAJE_SIN_CLINICAS
        raise ValidationError({"clinica": [mensaje]})
    return clinicas.clinica_asignable(identificador)


def _sede_del_jefe(identificador) -> Sede:
    """Sede del jefe de sede: obligatoria, activa y distinta de la principal (esa es de la gerencia general)."""
    if not identificador:
        mensaje = "Elige la sede de este jefe." if sedes.hay_sedes_para_jefes() else MENSAJE_SIN_SEDES
        raise ValidationError({"sede": [mensaje]})
    sede = sedes.sede_asignable(identificador)
    if sede.principal:
        raise ValidationError({"sede": ["La sede principal es de la gerencia general. Elige otra sede."]})
    return sede


def _asignacion(cargo, clinica, sede) -> tuple[str, Any, Any]:
    """Rol, clínica y sede (sus id) de un cargo del gimnasio. clinica y sede: los identificadores enviados."""
    if cargo == Cargo.JEFE_CLINICA:
        if sede:
            raise ValidationError({"sede": ["El jefe de clínica no tiene sede."]})
        return Rol.ADMINISTRADOR_CLINICA, _clinica_del_jefe(clinica).pk, None
    if clinica:
        raise ValidationError({"clinica": ["Solo el jefe de clínica tiene clínica."]})
    if cargo == Cargo.GERENTE_GENERAL:
        if sede:
            raise ValidationError({"sede": ["La gerencia general no elige sede: trabaja en la sede principal."]})
        principal = sede_principal()  # sin sedes todavía queda sin sede (acceso total)
        return Rol.ADMINISTRADOR_GIMNASIO, None, principal.pk if principal else None
    return Rol.ADMINISTRADOR_GIMNASIO, None, _sede_del_jefe(sede).pk


def _asignacion_editada(cuenta, datos) -> tuple[str, Any, Any]:
    """Sin cargo, sede ni clínica en los datos, la cuenta conserva los suyos; si no, se resuelven otra vez."""
    actual = cargo_de(cuenta)
    cargo = datos.get("cargo", actual)
    if cargo == actual and not {"sede", "clinica"} & datos.keys():
        return cuenta.rol, cuenta.clinica_id, cuenta.sede_id
    return _asignacion(cargo, datos.get("clinica"), datos.get("sede"))


def _nombre_clinica(clinica_id):
    clinica = Clinica.objects.filter(pk=clinica_id).first() if clinica_id else None
    return clinica.nombre if clinica else ""


def _nombre_sede(sede_id):
    if sede_id is None:
        return "Sin sede (acceso total)"
    sede = Sede.objects.filter(pk=sede_id).first()
    return sede.nombre if sede else "Sede eliminada"


def _no_sobre_si_mismo(cuenta, realizado_por, mensaje):
    if cuenta.pk == realizado_por.pk:
        raise OperacionNoPermitida(mensaje)


def _recortar(texto):
    return texto if len(texto) <= LARGO_VALOR_BITACORA else texto[: LARGO_VALOR_BITACORA - 1] + "…"


def _registrar_alta(datos: dict[str, Any], rol, clinica_id, sede_id, realizado_por) -> Administrador:
    """
    Crea la cuenta sin contraseña y le envía el código de activación por correo.
    La persona define su contraseña con ese código (mismo flujo que la recuperación).
    """
    correo = datos["correo"].strip().lower()
    cuenta = Administrador.objects.create_user(
        correo=correo,
        password=None,  # contraseña inutilizable: la cuenta queda pendiente de activación
        nombres=datos["nombres"],
        apellidos=datos["apellidos"],
        dni=datos["dni"],
        rol=rol,
        clinica_id=clinica_id,
        sede_id=sede_id,
    )
    try:
        bitacora.registrar(TipoEvento.ALTA_PERSONAL, realizado_por, cuenta.codigo, "", cargo_de(cuenta).label)
    except Exception:
        # Sin transacciones en MongoDB: si la bitácora falla no queda una cuenta creada sin registro (RNF-10)
        Administrador.objects.filter(pk=cuenta.pk).delete()
        registro.exception("No se pudo registrar en la bitácora el alta de %s; se deshizo", cuenta.codigo)
        raise
    cuenta_services.enviar_codigo_activacion_cuenta(cuenta)
    registro.info("Alta de personal %s como %s (por %s)", cuenta.codigo, cuenta.rol, realizado_por.codigo)
    return cuenta


# Consulta
def referencias() -> dict[str, Any]:
    """
    Sedes, clínicas y sede principal, para mostrar la sede o clínica y el cargo de cada cuenta sin una consulta por
    cuenta.
    """
    todas = {sede.pk: sede for sede in Sede.objects.filter(eliminada=False)}
    return {
        "sedes": todas,
        "clinicas": {clinica.pk: clinica for clinica in Clinica.objects.all()},
        "principal": next((sede for sede in todas.values() if sede.principal), None),
    }


def listar(cuenta) -> list[Administrador]:
    """
    Personal del gimnasio (activo, pendiente e inactivo) por apellidos y nombres. La gerencia general ve a todos; un
    jefe de sede, a los jefes de sede y de clínica.
    """
    lista = list(_del_gimnasio().order_by("apellidos", "nombres"))
    principal = sede_principal()
    if es_general(cuenta, principal):
        return lista
    return [otra for otra in lista if cargo_de(otra, principal) != Cargo.GERENTE_GENERAL]


# Alta (HU-007)
def crear(datos: dict[str, Any], realizado_por) -> Administrador:
    """Gerencia, jefe de sede o jefe de clínica, registrado por la gerencia general."""
    _validar_unicos(correo=datos["correo"].strip().lower(), dni=datos["dni"])
    rol, clinica_id, sede_id = _asignacion(datos["cargo"], datos.get("clinica"), datos.get("sede"))
    return _registrar_alta(datos, rol, clinica_id, sede_id, realizado_por)


def crear_recepcionista(datos: dict[str, Any], clinica: Clinica, realizado_por) -> Administrador:
    """Recepcionista de la clínica de su jefe (la clínica ya la validó mi_clinica)."""
    _validar_unicos(correo=datos["correo"].strip().lower(), dni=datos["dni"])
    return _registrar_alta(datos, Rol.RECEPCIONISTA_CLINICA, clinica.pk, None, realizado_por)


# Edición: datos y cargo (HU-005)
def editar(identificador, datos: dict[str, Any], realizado_por) -> Administrador:
    """Datos y cargo de una cuenta del gimnasio (incluidos los jefes de clínica)."""
    return editar_cuenta(_obtener(identificador), datos, realizado_por)


def editar_cuenta(cuenta, datos: dict[str, Any], realizado_por) -> Administrador:
    """
    Cambia nombres, apellidos, DNI y, si llegan, cargo, clínica o sede. El correo no se edita: es con lo que se inicia
    sesión. El nuevo cargo rige desde la siguiente petición de esa persona: los permisos leen el rol de la base, no del
    token.
    """
    anteriores = {campo: getattr(cuenta, campo) for campo in (*CAMPOS_DATOS, "rol", "clinica_id", "sede_id")}
    cargo_anterior = cargo_de(cuenta)
    rol, clinica_id, sede_id = _asignacion_editada(cuenta, datos)
    cambia_rol = rol != cuenta.rol
    cambia_clinica = clinica_id != cuenta.clinica_id
    cambia_sede = sede_id != cuenta.sede_id
    if cambia_rol or cambia_sede:
        _no_sobre_si_mismo(cuenta, realizado_por, "No puedes cambiar tu propio cargo ni tu sede.")
    if datos.get("dni") and datos["dni"] != cuenta.dni:
        _validar_unicos(dni=datos["dni"], excluir=cuenta)

    for campo in CAMPOS_DATOS:
        if campo in datos:
            setattr(cuenta, campo, datos[campo])
    cuenta.rol, cuenta.clinica_id, cuenta.sede_id = rol, clinica_id, sede_id

    datos_cambiados = [campo for campo in CAMPOS_DATOS if getattr(cuenta, campo) != anteriores[campo]]
    if not cambia_rol and not cambia_sede and not cambia_clinica and not datos_cambiados:
        return cuenta  # nada que guardar ni registrar

    cuenta.full_clean(exclude=["password"])
    cuenta.save()
    try:
        cargo_nuevo = cargo_de(cuenta)
        if cargo_nuevo != cargo_anterior:
            bitacora.registrar(TipoEvento.CAMBIO_ROL, realizado_por, cuenta.codigo, cargo_anterior.label,
                               cargo_nuevo.label)
        if cambia_clinica and cuenta.clinica_id is not None:
            bitacora.registrar(TipoEvento.ASIGNACION_CLINICA, realizado_por, cuenta.codigo,
                               _nombre_clinica(anteriores["clinica_id"]), _nombre_clinica(cuenta.clinica_id))
        if cambia_sede:
            bitacora.registrar(TipoEvento.ASIGNACION_SEDE, realizado_por, cuenta.codigo,
                               _nombre_sede(anteriores["sede_id"]), _nombre_sede(cuenta.sede_id))
        if datos_cambiados:
            antes = "; ".join(f"{campo}: {anteriores[campo]}" for campo in datos_cambiados)
            despues = "; ".join(f"{campo}: {getattr(cuenta, campo)}" for campo in datos_cambiados)
            bitacora.registrar(TipoEvento.CAMBIO_DATOS_PERSONAL, realizado_por, cuenta.codigo,
                               _recortar(antes), _recortar(despues))
    except Exception:
        Administrador.objects.filter(pk=cuenta.pk).update(**anteriores)
        registro.exception("No se pudo registrar en la bitácora el cambio de %s; se devolvieron sus datos", cuenta.codigo)
        raise
    registro.info("Personal %s actualizado (por %s)", cuenta.codigo, realizado_por.codigo)
    return cuenta


# Activar y desactivar
def cambiar_estado(identificador, activo: bool, realizado_por) -> Administrador:
    return cambiar_estado_cuenta(_obtener(identificador), activo, realizado_por)


def cambiar_estado_cuenta(cuenta, activo: bool, realizado_por) -> Administrador:
    """
    Desactivar impide iniciar sesión y cierra las sesiones abiertas; el historial se conserva.
    Reactivar devuelve el acceso con la misma contraseña (o deja la cuenta pendiente si nunca se activó).
    """
    if cuenta.activo == activo:
        return cuenta
    if not activo:
        _no_sobre_si_mismo(cuenta, realizado_por, "No puedes desactivar tu propia cuenta.")

    cuenta.activo = activo
    campos = ["activo"]
    if not activo:
        cuenta.version_sesion += 1  # invalida los tokens ya emitidos
        campos.append("version_sesion")
    cuenta.save(update_fields=campos)
    try:
        tipo = TipoEvento.REACTIVACION_CUENTA if activo else TipoEvento.DESACTIVACION_CUENTA
        anterior, nuevo = ("inactivo", "activo") if activo else ("activo", "inactivo")
        bitacora.registrar(tipo, realizado_por, cuenta.codigo, anterior, nuevo)
    except Exception:
        Administrador.objects.filter(pk=cuenta.pk).update(activo=not activo)
        registro.exception("No se pudo registrar en la bitácora el cambio de estado de %s; se deshizo", cuenta.codigo)
        raise
    if not activo:
        CodigoRecuperacion.objects.filter(correo=cuenta.correo).delete()  # un código pendiente ya no sirve
    registro.info("Personal %s %s (por %s)", cuenta.codigo, "reactivado" if activo else "desactivado",
                  realizado_por.codigo)
    return cuenta


# Eliminar (la cuenta sale de la lista; el documento y su historial se conservan)
def eliminar(identificador, realizado_por) -> None:
    eliminar_cuenta(_obtener(identificador), realizado_por)


def eliminar_cuenta(cuenta, realizado_por) -> None:
    """
    Para corregir un registro equivocado (por ejemplo, un correo mal escrito) o dar de baja a alguien.
    La cuenta deja de listarse, no puede iniciar sesión y se cierran sus sesiones. Su correo y su DNI quedan libres
    para registrarla otra vez; los originales quedan en la bitácora junto con quién y cuándo la eliminó.
    """
    _no_sobre_si_mismo(cuenta, realizado_por, "No puedes eliminar tu propia cuenta.")
    anteriores = {campo: getattr(cuenta, campo) for campo in ("correo", "dni", "activo", "version_sesion")}

    cuenta.eliminado = True
    cuenta.fecha_eliminacion = timezone.now()
    cuenta.activo = False
    cuenta.version_sesion += 1  # invalida los tokens ya emitidos
    cuenta.correo = f"eliminado-{cuenta.codigo}@{DOMINIO_ELIMINADAS}"  # libera el correo (único) sin perder el documento
    cuenta.dni = ""
    cuenta.save(update_fields=["eliminado", "fecha_eliminacion", "activo", "version_sesion", "correo", "dni"])
    try:
        bitacora.registrar(TipoEvento.ELIMINACION_CUENTA, realizado_por, cuenta.codigo,
                           _recortar(f"correo: {anteriores['correo']}; dni: {anteriores['dni'] or '-'}"), "eliminada")
    except Exception:
        Administrador.objects.filter(pk=cuenta.pk).update(eliminado=False, fecha_eliminacion=None, **anteriores)
        registro.exception("No se pudo registrar en la bitácora la eliminación de %s; se deshizo", cuenta.codigo)
        raise
    # Un código de activación o recuperación pendiente ya no sirve, y los intentos fallidos se olvidan
    CodigoRecuperacion.objects.filter(correo=anteriores["correo"]).delete()
    IntentoInicioSesion.objects.filter(correo=anteriores["correo"]).delete()
    registro.info("Personal %s eliminado de la lista (por %s)", cuenta.codigo, realizado_por.codigo)


# Reenvío del código de activación
def reenviar_activacion(identificador, realizado_por) -> dict[str, int]:
    return reenviar_activacion_cuenta(_obtener(identificador), realizado_por)


def reenviar_activacion_cuenta(cuenta, realizado_por) -> dict[str, int]:
    """Nuevo código para una cuenta activa que aún no se activó (por ejemplo, porque el anterior venció)."""
    if not cuenta.activo:
        raise OperacionNoPermitida("La cuenta está desactivada. Reactívala antes de reenviar el código.")
    if not cuenta.pendiente_activacion:
        raise OperacionNoPermitida("Esta cuenta ya está activada.")
    tiempos = cuenta_services.enviar_codigo_activacion_cuenta(cuenta)
    bitacora.registrar(TipoEvento.REENVIO_ACTIVACION, realizado_por, cuenta.codigo, "", "código enviado")
    return tiempos
