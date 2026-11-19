"""
Pruebas de integración de la API de parámetros (HU-060).

Recorren la petición completa (URL, permisos, serializer, servicio y base de datos) contra la base de pruebas.
Las cuentas se crean con cuenta.tests.datos y la sesión se inicia con el endpoint real de autenticación.
"""
from typing import Any

from django.core.cache import cache
from django.test import override_settings
from rest_framework.test import APITestCase

from cuenta.tests import datos as datos_cuenta
from bitacora.persistencia.models import RegistroBitacora
from parametros.dominio.catalogo import (
    CATALOGO,
    CLAVE_DIAS_AVISO_VENCIMIENTO,
    CLAVE_PASE_MEDICO_MINUTOS,
    CLAVE_SOCIO_INACTIVO_DIAS,
)

URL_PARAMETROS = "/api/v1/parametros"


def url_parametro(clave):
    return f"{URL_PARAMETROS}/{clave}"


@override_settings(PASSWORD_HASHERS=datos_cuenta.HASHER_RAPIDO)
class PruebaParametrosApi(APITestCase):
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

    def cambiar(self, clave, valor):
        return self.cliente.patch(url_parametro(clave), {"valor": valor}, format="json")


class ConsultaParametrosApiTests(PruebaParametrosApi):
    def test_lista_todos_los_parametros_con_su_valor_por_defecto(self):
        self.iniciar_sesion_como(self.administrador)
        respuesta = self.cliente.get(URL_PARAMETROS)
        self.assertEqual(respuesta.status_code, 200)
        cuerpo = respuesta.json()
        self.assertEqual(len(cuerpo), len(CATALOGO))
        aviso = next(p for p in cuerpo if p["clave"] == CLAVE_DIAS_AVISO_VENCIMIENTO)
        self.assertEqual(aviso["valor"], aviso["por_defecto"])
        self.assertIsNone(aviso["actualizado_por"])
        self.assertEqual((aviso["grupo"], aviso["grupo_nombre"]), ("membresias", "Membresías"))
        # El bloqueo de acceso es una regla de seguridad fija (.env), no un parámetro editable
        self.assertNotIn("intentos_inicio_sesion", {p["clave"] for p in cuerpo})
        self.assertNotIn("acceso", {p["grupo"] for p in cuerpo})

    def test_sin_sesion_responde_401(self):
        self.assertEqual(self.cliente.get(URL_PARAMETROS).status_code, 401)


class CambioParametrosApiTests(PruebaParametrosApi):
    def test_cambia_el_valor_y_queda_registrado_quien_lo_hizo(self):
        self.iniciar_sesion_como(self.administrador)
        respuesta = self.cambiar(CLAVE_PASE_MEDICO_MINUTOS, 20)
        self.assertEqual(respuesta.status_code, 200)
        self.assertEqual(respuesta.json()["valor"], 20)
        self.assertEqual(respuesta.json()["actualizado_por"], self.administrador.codigo)

        consulta = self.cliente.get(URL_PARAMETROS).json()
        vigente = next(p for p in consulta if p["clave"] == CLAVE_PASE_MEDICO_MINUTOS)
        self.assertEqual(vigente["valor"], 20)

        registro = RegistroBitacora.objects.get(afectado=CLAVE_PASE_MEDICO_MINUTOS)
        self.assertEqual(registro.realizado_por, self.administrador.codigo)
        self.assertEqual((registro.valor_anterior, registro.valor_nuevo), ("15", "20"))
        self.assertEqual(registro.id_solicitud, respuesta["X-Request-ID"])

    def test_un_valor_rechazado_no_queda_en_la_bitacora(self):
        self.iniciar_sesion_como(self.administrador)
        self.assertEqual(self.cambiar(CLAVE_DIAS_AVISO_VENCIMIENTO, 0).status_code, 400)
        self.assertFalse(RegistroBitacora.objects.exists())

    def test_valor_fuera_de_rango_responde_datos_invalidos_por_campo(self):
        self.iniciar_sesion_como(self.administrador)
        respuesta = self.cambiar(CLAVE_DIAS_AVISO_VENCIMIENTO, 99)
        self.assertEqual(respuesta.status_code, 400)
        cuerpo = respuesta.json()
        self.assertEqual(cuerpo["codigo"], "DATOS_INVALIDOS")
        self.assertIn("valor", cuerpo["errors"])

    def test_valor_que_no_es_entero_responde_datos_invalidos(self):
        self.iniciar_sesion_como(self.administrador)
        respuesta = self.cliente.patch(url_parametro(CLAVE_DIAS_AVISO_VENCIMIENTO), {"valor": "abc"}, format="json")
        self.assertEqual(respuesta.json()["codigo"], "DATOS_INVALIDOS")

    def test_valor_vacio_responde_indicando_el_rango(self):
        self.iniciar_sesion_como(self.administrador)
        respuesta = self.cliente.patch(url_parametro(CLAVE_DIAS_AVISO_VENCIMIENTO), {}, format="json")
        self.assertEqual(respuesta.status_code, 400)
        self.assertIn("entre 1 y 30 días", respuesta.json()["errors"]["valor"][0])

    def test_clave_inexistente_responde_404(self):
        self.iniciar_sesion_como(self.administrador)
        self.assertEqual(self.cambiar("no_existe", 1).status_code, 404)


class GuardadoPorSeccionApiTests(PruebaParametrosApi):
    """PATCH /parametros: el botón "Guardar" de una sección envía todos sus cambios juntos."""

    def guardar_varios(self, valores):
        return self.cliente.patch(URL_PARAMETROS, {"valores": valores}, format="json")

    def test_guarda_la_seccion_y_registra_cada_cambio_en_la_bitacora(self):
        self.iniciar_sesion_como(self.administrador)
        respuesta = self.guardar_varios({CLAVE_DIAS_AVISO_VENCIMIENTO: 4, CLAVE_SOCIO_INACTIVO_DIAS: 30})
        self.assertEqual(respuesta.status_code, 200, respuesta.content)
        cuerpo = {p["clave"]: p for p in respuesta.json()}
        self.assertEqual(len(cuerpo), len(CATALOGO))
        self.assertEqual(cuerpo[CLAVE_DIAS_AVISO_VENCIMIENTO]["valor"], 4)
        self.assertEqual(cuerpo[CLAVE_SOCIO_INACTIVO_DIAS]["valor"], 30)
        self.assertEqual(RegistroBitacora.objects.count(), 2)

    def test_un_valor_invalido_no_guarda_ninguno_y_marca_su_campo(self):
        self.iniciar_sesion_como(self.administrador)
        respuesta = self.guardar_varios({CLAVE_DIAS_AVISO_VENCIMIENTO: 4, CLAVE_SOCIO_INACTIVO_DIAS: 0})
        self.assertEqual(respuesta.status_code, 400)
        self.assertIn(CLAVE_SOCIO_INACTIVO_DIAS, respuesta.json()["errors"])
        self.assertNotIn(CLAVE_DIAS_AVISO_VENCIMIENTO, respuesta.json()["errors"])
        self.assertFalse(RegistroBitacora.objects.exists())
        consulta = {p["clave"]: p for p in self.cliente.get(URL_PARAMETROS).json()}
        self.assertEqual(consulta[CLAVE_DIAS_AVISO_VENCIMIENTO]["valor"], 7)  # sigue el de por defecto

    def test_sin_parametros_responde_400(self):
        self.iniciar_sesion_como(self.administrador)
        self.assertEqual(self.guardar_varios({}).status_code, 400)


class PermisosParametrosApiTests(PruebaParametrosApi):
    def setUp(self):
        super().setUp()
        self.clinica = datos_cuenta.guardar(datos_cuenta.administrador_clinica())

    def test_personal_de_clinica_no_puede_consultar_parametros(self):
        self.iniciar_sesion_como(self.clinica)
        self.assertEqual(self.cliente.get(URL_PARAMETROS).status_code, 403)

    def test_personal_de_clinica_no_puede_cambiar_parametros(self):
        self.iniciar_sesion_como(self.clinica)
        respuesta = self.cambiar(CLAVE_DIAS_AVISO_VENCIMIENTO, 4)
        self.assertEqual(respuesta.status_code, 403)
        self.assertEqual(respuesta.json()["codigo"], "SIN_PERMISO")

    def test_personal_de_clinica_no_puede_guardar_una_seccion(self):
        self.iniciar_sesion_como(self.clinica)
        respuesta = self.cliente.patch(URL_PARAMETROS, {"valores": {CLAVE_DIAS_AVISO_VENCIMIENTO: 4}}, format="json")
        self.assertEqual(respuesta.status_code, 403)
