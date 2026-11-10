"""Pruebas de integración de GET /api/v1/panel/resumen: sesión, permiso por rol y formato."""
from typing import Any

from django.core.cache import cache
from django.test import override_settings
from rest_framework.test import APITestCase

from bitacora import services as bitacora
from bitacora.models import TipoEvento
from cuenta.tests import datos as datos_cuenta
from parametros.catalogo import CLAVE_INTENTOS_INICIO_SESION

URL_RESUMEN = "/api/v1/panel/resumen"


@override_settings(PASSWORD_HASHERS=datos_cuenta.HASHER_RAPIDO)
class ResumenPanelApiTests(APITestCase):
    def setUp(self):
        cache.clear()  # el límite de solicitudes por IP se guarda en caché y no debe pasar de una prueba a otra
        self.administrador = datos_cuenta.guardar(datos_cuenta.administrador())

    @property
    def cliente(self) -> Any:
        """El cliente de pruebas como Any: DRF declara mal sus tipos y el editor marcaría errores falsos."""
        return self.client

    def iniciar_sesion_como(self, cuenta):
        respuesta = self.cliente.post(
            datos_cuenta.URL_SESION,
            {"correo": cuenta.correo, "contrasena": datos_cuenta.CONTRASENA_VALIDA},
            format="json",
        )
        self.assertEqual(respuesta.status_code, 200, respuesta.content)
        self.cliente.credentials(HTTP_AUTHORIZATION=f"Bearer {respuesta.json()['token_acceso']}")

    def test_sin_sesion_responde_401(self):
        self.assertEqual(self.cliente.get(URL_RESUMEN).status_code, 401)

    def test_el_gimnasio_ve_la_actividad_reciente_de_la_bitacora(self):
        bitacora.registrar(TipoEvento.CAMBIO_PARAMETRO, self.administrador, CLAVE_INTENTOS_INICIO_SESION, 5, 4)
        self.iniciar_sesion_como(self.administrador)

        respuesta = self.cliente.get(URL_RESUMEN)

        self.assertEqual(respuesta.status_code, 200)
        evento = respuesta.json()["actividad_reciente"][0]
        self.assertEqual(set(evento), {"fecha", "responsable", "accion"})
        self.assertEqual(evento["responsable"], self.administrador.nombre_completo)
        self.assertIn("de 5 a 4 intentos", evento["accion"])
        self.assertEqual(respuesta.json()["socios"]["total"], 0)  # sin socios aún
        self.assertEqual(respuesta.json()["maquinas"]["total"], 0)  # sin máquinas aún
        self.assertEqual(respuesta.json()["comunicados"], [])

    def test_el_personal_de_clinica_recibe_403(self):
        """El resumen tiene datos del gimnasio: la clínica no puede pedirlo (HU-006)."""
        clinica = datos_cuenta.guardar(datos_cuenta.administrador_clinica())
        self.iniciar_sesion_como(clinica)

        with self.assertLogs(datos_cuenta.LOG_SEGURIDAD, level="WARNING"):
            respuesta = self.cliente.get(URL_RESUMEN)

        self.assertEqual(respuesta.status_code, 403)
        self.assertNotIn("actividad_reciente", respuesta.json())
