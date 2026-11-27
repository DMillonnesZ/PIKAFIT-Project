"""
Datos de prueba del módulo cuenta: constantes, cuentas y códigos listos para usar.

Lo usan las pruebas unitarias (objetos en memoria y base simulada) y las de integración (objetos guardados
en la base de pruebas). Así cada prueba solo dice qué cambia respecto del caso normal.
"""
from contextlib import contextmanager
from datetime import timedelta
from types import SimpleNamespace
from unittest import mock

from bson import ObjectId
from django.contrib.auth.hashers import make_password
from django.utils import timezone

from cuenta.persistencia.models import Administrador, CodigoRecuperacion, IntentoInicioSesion
from cuenta.dominio.roles import Rol

# Logger de los eventos de seguridad (inicio de sesión, cierre, recuperación de contraseña)
LOG_SEGURIDAD = "cuenta.seguridad"

# Hasher rápido solo para pruebas: bcrypt tarda a propósito y volvería lentas las pruebas
HASHER_RAPIDO = ["django.contrib.auth.hashers.MD5PasswordHasher"]

# Valores de los parámetros en pruebas unitarias: los de por defecto del catálogo, sin consultar la base
CONTRASENA_VALIDA = "Gimnasio-Seguro-2026"
CONTRASENA_NUEVA = "Nueva-Clave-Segura-2026"
CONTRASENA_DEBIL = "123"
CORREO_GIMNASIO = "admin.gimnasio@pikafit.pe"
CORREO_CLINICA = "admin.clinica@pikafit.pe"
CORREO_INACTIVO = "inactivo@pikafit.pe"
CORREO_NO_REGISTRADO = "no.existe@pikafit.pe"
CLINICA_ID = ObjectId("6717b0a1c2d3e4f5a6b7c8d9")
CODIGO_OTP = "012345"  # empieza en 0 a propósito: el código es texto, no número
IP = "198.51.100.20"  # IP del cliente en las pruebas unitarias (rango reservado para documentación)

# Rutas de la API (integración)
URL_SESION = "/api/v1/auth/sesion"
URL_RENOVACION = "/api/v1/auth/sesion/renovacion"
URL_RECUPERACION = "/api/v1/auth/contrasena/recuperacion"
URL_VERIFICACION = "/api/v1/auth/contrasena/verificacion"
URL_RESTABLECIMIENTO = "/api/v1/auth/contrasena/restablecimiento"
CLAVES_ERROR = {"timestamp", "status", "error", "message", "path", "codigo", "errors"}


# Cuentas
def administrador(**cambios):
    """Cuenta activa del gimnasio en memoria (no se guarda); sin sede es el gerente general. Los cambios reemplazan los valores por defecto."""
    datos = {
        "correo": CORREO_GIMNASIO,
        "nombres": "Ana María",
        "apellidos": "Torres Ríos",
        "rol": Rol.ADMINISTRADOR_GIMNASIO,
        "activo": True,
    }
    datos.update(cambios)
    # Del gimnasio y sin sede: el gerente general. Con sede, un jefe de esa sede.
    datos.setdefault("gerente_general", datos["rol"] == Rol.ADMINISTRADOR_GIMNASIO and not datos.get("sede_id"))
    contrasena = datos.pop("contrasena", CONTRASENA_VALIDA)
    cuenta = Administrador(**datos)
    cuenta.set_password(contrasena)
    return cuenta


def administrador_clinica(**cambios):
    valores = {"correo": CORREO_CLINICA, "rol": Rol.ADMINISTRADOR_CLINICA, "clinica_id": CLINICA_ID}
    return administrador(**{**valores, **cambios})


def administrador_inactivo(**cambios):
    return administrador(**{"correo": CORREO_INACTIVO, "activo": False, **cambios})


def guardar(cuenta):
    """Guarda en la base de pruebas una cuenta armada con las funciones anteriores (solo integración)."""
    if cuenta.clinica_id == CLINICA_ID:
        clinica_de_prueba()  # el personal de clínica solo entra si su clínica existe y está activa
    cuenta.full_clean()  # aplica las reglas del modelo (clean y campos) aunque no pase por el serializer
    cuenta.save()
    return cuenta


def clinica_de_prueba():
    """La clínica activa de CLINICA_ID, guardada en la base de pruebas si aún no está (solo integración)."""
    from clinicas.persistencia.models import Clinica  # import tardío: clinicas también usa cuenta

    clinica, _ = Clinica.objects.get_or_create(pk=CLINICA_ID, defaults={
        "nombre": "Clínica de prueba", "ruc": "20587654321", "direccion": "Av. Prueba 123", "departamento": "Lima",
        "provincia": "Lima", "distrito": "Lince", "telefono": "014445566",
    })
    return clinica


# Códigos de recuperación
def codigo_recuperacion(codigo=CODIGO_OTP, **cambios):
    """Código vigente, sin intentos usados, enviado hace un momento (en memoria)."""
    ahora = timezone.now()
    datos = {
        "correo": CORREO_GIMNASIO,
        "codigo_hash": make_password(codigo),
        "intentos": 0,
        "fecha_envio": ahora,
        "fecha_expiracion": ahora + timedelta(minutes=10),
    }
    datos.update(cambios)
    return CodigoRecuperacion(**datos)


def codigo_vencido(**cambios):
    envio = timezone.now() - timedelta(minutes=11)
    return codigo_recuperacion(fecha_envio=envio, fecha_expiracion=envio + timedelta(minutes=10), **cambios)


def codigo_enviado_hace(segundos, **cambios):
    return codigo_recuperacion(fecha_envio=timezone.now() - timedelta(seconds=segundos), **cambios)


# Intentos fallidos de inicio de sesión
def intentos_fallidos(fallidos, hace_minutos=1, ip=IP, **cambios):
    """Registro con fallos recientes (dentro de la ventana) del correo de la cuenta del gimnasio desde ip."""
    ultimo = timezone.now() - timedelta(minutes=hace_minutos)
    datos = {
        "correo": CORREO_GIMNASIO,
        "ip": ip,
        "fallidos": fallidos,
        "fecha_ultimo_fallo": ultimo,
        "expira": ultimo + timedelta(minutes=15),
    }
    datos.update(cambios)
    return IntentoInicioSesion(**datos)


def intentos_en_todas_las_ip(fallidos, **cambios):
    return intentos_fallidos(fallidos, ip=IntentoInicioSesion.TODAS_LAS_IP, **cambios)


def correo_bloqueado(minutos_restantes=10, ip=IP):
    return intentos_fallidos(0, ip=ip, bloqueado_hasta=timezone.now() + timedelta(minutes=minutos_restantes))


# Base de datos simulada para pruebas unitarias
class ConsultaSimulada:
    """Imita el resultado de Modelo.objects.filter(...): first() devuelve el objeto indicado y delete() no toca nada."""

    def __init__(self, objeto=None):
        self.objeto = objeto

    def first(self):
        return self.objeto

    def delete(self):
        return (0, {})


@contextmanager
def base_simulada(cuenta=None, registro=None, intento=None, intento_cuenta=None):
    """
    Reemplaza la base de datos y el envío de correos que usa cuenta.services (equivale a @Mock + when() de Mockito).

    cuenta:   lo que devuelven las consultas de Administrador (None = no existe).
    registro: lo que devuelven las consultas de CodigoRecuperacion (None = no hay código).
    intento:  el registro de fallos del correo desde la IP de la petición (None = sin fallos previos).
    intento_cuenta: el registro de fallos del correo en todas las IP (None = sin fallos previos).
    Entrega los dobles para verificar llamadas (equivale a verify() de Mockito).
    """
    borrar_intentos = mock.Mock(return_value=(0, {}))

    def intentos(**filtros):
        if "ip" not in filtros:  # filter(correo=...).delete(): borra los fallos del correo en todas las IP
            return SimpleNamespace(delete=borrar_intentos, first=lambda: None)
        if filtros["ip"] == IntentoInicioSesion.TODAS_LAS_IP:
            return ConsultaSimulada(intento_cuenta)
        return ConsultaSimulada(intento)

    with mock.patch.object(Administrador.objects, "filter", return_value=ConsultaSimulada(cuenta)), \
            mock.patch.object(Administrador, "save") as guardar_cuenta, \
            mock.patch.object(CodigoRecuperacion.objects, "filter", return_value=ConsultaSimulada(registro)), \
            mock.patch.object(CodigoRecuperacion.objects, "update_or_create") as guardar_codigo, \
            mock.patch.object(CodigoRecuperacion, "save") as actualizar_codigo, \
            mock.patch.object(CodigoRecuperacion, "delete") as borrar_codigo, \
            mock.patch.object(IntentoInicioSesion.objects, "filter", side_effect=intentos), \
            mock.patch.object(IntentoInicioSesion, "save", autospec=True) as guardar_intento, \
            mock.patch("cuenta.aplicacion.services.registrar_evento") as evento, \
            mock.patch("cuenta.aplicacion.services.enviar_codigo_recuperacion") as enviar_codigo:
        yield SimpleNamespace(
            guardar_cuenta=guardar_cuenta,
            guardar_codigo=guardar_codigo,
            actualizar_codigo=actualizar_codigo,
            borrar_codigo=borrar_codigo,
            enviar_codigo=enviar_codigo,
            guardar_intento=guardar_intento,
            borrar_intentos=borrar_intentos,
            evento=evento,
        )