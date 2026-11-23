"""
Alcance del personal del gimnasio (HU-006 y HU-010).

Gerencia general: su sede es la principal o aún no tiene sede (las cuentas anteriores a las sedes). Ve y gestiona todo.
Jefe de sede: su sede es otra. Solo ve lo de su sede; Personal y Clínicas los consulta sin modificarlos, y no entra a
la gestión de Sedes ni a Configuración.
El alcance se calcula en cada petición con los datos de la base: cambiar la sede principal o la sede de una cuenta
rige de inmediato, sin volver a iniciar sesión.
"""
from cuenta.dominio.roles import Cargo, Rol


def sede_principal():
    """La sede principal vigente (o None si todavía no hay sedes)."""
    from sedes.persistencia.models import Sede  # import tardío: sedes también usa cuenta

    return Sede.objects.filter(principal=True, eliminada=False).first()


def es_general(cuenta, principal=None) -> bool:
    """True si la cuenta es una cuenta del gimnasio con acceso a todo el panel (gerencia general)."""
    if cuenta is None or getattr(cuenta, "rol", None) != Rol.ADMINISTRADOR_GIMNASIO:
        return False
    if cuenta.sede_id is None:
        return True
    principal = principal if principal is not None else sede_principal()
    return principal is not None and principal.pk == cuenta.sede_id


def cargo_de(cuenta, principal=None) -> Cargo:
    """
    Cargo visible de la cuenta. principal: la sede principal ya consultada (en una lista, para no consultarla por
    cada cuenta).
    """
    if cuenta.rol == Rol.ADMINISTRADOR_CLINICA:
        return Cargo.JEFE_CLINICA
    if cuenta.rol == Rol.RECEPCIONISTA_CLINICA:
        return Cargo.RECEPCIONISTA
    return Cargo.GERENTE_GENERAL if es_general(cuenta, principal) else Cargo.JEFE_SEDE


def organizacion_de(cuenta) -> dict:
    """Clínica o sede de la cuenta y su alcance; el front arma el menú con esto."""
    if cuenta.clinica_id:
        from clinicas.aplicacion.services import resumen_de  # import tardío: clinicas también usa cuenta

        return {"tipo": "clinica", "clinica_id": str(cuenta.clinica_id), "clinica": resumen_de(cuenta.clinica_id)}
    # Gimnasio: alcance general (sede principal o sin sede) o de una sede
    principal = sede_principal()
    sede = None
    if cuenta.sede_id:
        from sedes.persistencia.models import Sede  # import tardío: sedes también usa cuenta

        encontrada = Sede.objects.filter(pk=cuenta.sede_id, eliminada=False).first()
        if encontrada:
            sede = {"identificador": encontrada.identificador, "nombre": encontrada.nombre,
                    "principal": encontrada.principal}
    return {
        "tipo": "gimnasio",
        "clinica_id": None,
        "alcance": "general" if es_general(cuenta, principal) else "sede",
        "sede": sede,
    }
