"""
Pruebas unitarias de los permisos por rol (HU-006).

No usan base de datos: las cuentas y las peticiones se arman en memoria.
"""
from types import SimpleNamespace

from django.contrib.auth.models import AnonymousUser
from django.test import SimpleTestCase, override_settings

from cuenta.api.permisos import EsAdministradorGimnasio, TieneRol

from cuenta.tests import datos


def peticion(usuario, metodo="GET", ruta="/api/v1/parametros"):
    return SimpleNamespace(user=usuario, method=metodo, path=ruta)


@override_settings(PASSWORD_HASHERS=datos.HASHER_RAPIDO)
class EsAdministradorGimnasioTests(SimpleTestCase):
    def setUp(self):
        self.permiso = EsAdministradorGimnasio()

    def test_administrador_del_gimnasio_puede_pasar(self):
        self.assertTrue(self.permiso.has_permission(peticion(datos.administrador()), None))

    def test_personal_de_clinica_no_puede_pasar_y_queda_en_el_log(self):
        with self.assertLogs(datos.LOG_SEGURIDAD, level="WARNING") as registro:
            permitido = self.permiso.has_permission(peticion(datos.administrador_clinica(), "PATCH"), None)

        self.assertFalse(permitido)
        self.assertIn("Acceso denegado", registro.output[0])
        self.assertIn("PATCH", registro.output[0])

    def test_el_log_de_acceso_denegado_no_expone_el_correo(self):
        cuenta = datos.administrador_clinica()
        with self.assertLogs(datos.LOG_SEGURIDAD, level="WARNING") as registro:
            self.permiso.has_permission(peticion(cuenta), None)

        self.assertNotIn(cuenta.correo, registro.output[0])
        self.assertIn(cuenta.codigo, registro.output[0])

    def test_sin_sesion_no_puede_pasar(self):
        self.assertFalse(self.permiso.has_permission(peticion(AnonymousUser()), None))
        self.assertFalse(self.permiso.has_permission(peticion(None), None))


@override_settings(PASSWORD_HASHERS=datos.HASHER_RAPIDO)
class TieneRolTests(SimpleTestCase):
    def test_sin_roles_permitidos_nadie_pasa(self):
        with self.assertLogs(datos.LOG_SEGURIDAD, level="WARNING"):
            self.assertFalse(TieneRol().has_permission(peticion(datos.administrador()), None))
