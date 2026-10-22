"""Pruebas unitarias de core: identificador público, formato de error y envío de correos. No usan la base de datos."""
from unittest import mock

from django.test import RequestFactory, SimpleTestCase, override_settings
from rest_framework import exceptions

from core.emails import email_service

from core.excepciones import (
    MENSAJE_NO_ENCONTRADO,
    NegocioException,
    ServicioNoDisponible,
    manejador_global,
    ruta_no_encontrada,
)
from core.identificadores import (
    ALFABETO,
    LONGITUD_CODIGO,
    armar_identificador,
    extraer_codigo,
    generar_codigo,
    primera_palabra,
    slugificar,
)

CLAVES_ERROR = {"timestamp", "status", "error", "message", "path", "codigo", "errors"}


class IdentificadoresTests(SimpleTestCase):
    def test_generar_codigo_tiene_longitud_y_alfabeto_correctos(self):
        codigo = generar_codigo()
        self.assertEqual(len(codigo), LONGITUD_CODIGO)
        self.assertTrue(set(codigo) <= set(ALFABETO))

    def test_generar_codigo_no_repite_valores(self):
        codigos = {generar_codigo() for _ in range(1000)}
        self.assertEqual(len(codigos), 1000)

    def test_slugificar_quita_tildes_enie_y_mayusculas(self):
        slug = slugificar(primera_palabra("José María"), primera_palabra("Ñúñez Pérez"))
        self.assertEqual(slug, "jose-nunez")

    def test_armar_identificador_sin_slug_devuelve_solo_el_codigo(self):
        self.assertEqual(armar_identificador("", "34hkfp2jzz4kfyf"), "34hkfp2jzz4kfyf")

    def test_extraer_codigo_acepta_identificador_completo_codigo_solo_y_mayusculas(self):
        codigo = generar_codigo()
        self.assertEqual(extraer_codigo(f"jose-nunez-{codigo}"), codigo)
        self.assertEqual(extraer_codigo(codigo), codigo)
        self.assertEqual(extraer_codigo(f"jose-nunez-{codigo.upper()}"), codigo)

    def test_extraer_codigo_rechaza_formatos_invalidos(self):
        for texto in (None, "", "jose-nunez", "jose-nunez-123", "0123456789abcdi", "6717b0a1c2d3e4f5a6b7c8d9"):
            with self.subTest(texto=texto):
                self.assertIsNone(extraer_codigo(texto))


class FormatoErrorTests(SimpleTestCase):
    def setUp(self):
        self.request = RequestFactory().post("/api/v1/auth/sesion")

    def _responder(self, excepcion):
        """Devuelve la respuesta y su cuerpo como dict (DRF tipa Response.data como opcional)."""
        respuesta = manejador_global(excepcion, {"request": self.request})
        cuerpo = respuesta.data if isinstance(respuesta.data, dict) else {}
        return respuesta, cuerpo

    def test_excepcion_de_negocio_usa_su_estado_codigo_y_mensaje(self):
        respuesta, cuerpo = self._responder(ServicioNoDisponible())
        self.assertEqual(respuesta.status_code, 503)
        self.assertEqual(set(cuerpo), CLAVES_ERROR)
        self.assertEqual(cuerpo["codigo"], "SERVICIO_NO_DISPONIBLE")
        self.assertEqual(cuerpo["error"], "Service Unavailable")
        self.assertEqual(cuerpo["path"], "/api/v1/auth/sesion")

    def test_negocio_exception_por_defecto_es_400(self):
        respuesta, _ = self._responder(NegocioException())
        self.assertEqual(respuesta.status_code, 400)

    def test_validacion_agrupa_errores_por_campo(self):
        error = exceptions.ValidationError({"correo": ["Ingresa tu correo."], "non_field_errors": ["Revisa los datos."]})
        respuesta, cuerpo = self._responder(error)
        self.assertEqual(respuesta.status_code, 400)
        self.assertEqual(cuerpo["codigo"], "DATOS_INVALIDOS")
        self.assertEqual(cuerpo["errors"], {"correo": ["Ingresa tu correo."], "general": ["Revisa los datos."]})

    def test_limite_de_solicitudes_envia_retry_after(self):
        respuesta, cuerpo = self._responder(exceptions.Throttled(wait=42))
        self.assertEqual(respuesta.status_code, 429)
        self.assertEqual(cuerpo["codigo"], "DEMASIADAS_SOLICITUDES")
        self.assertEqual(respuesta["Retry-After"], "42")

    def test_error_inesperado_responde_500_sin_detalles_internos(self):
        with self.assertLogs("core.excepciones", level="ERROR"):
            respuesta, cuerpo = self._responder(KeyError("clave_interna"))
        self.assertEqual(respuesta.status_code, 500)
        self.assertEqual(cuerpo["codigo"], "ERROR_INTERNO")
        self.assertNotIn("clave_interna", str(cuerpo))

    def test_ruta_inexistente_responde_json(self):
        respuesta = ruta_no_encontrada(RequestFactory().get("/api/v1/no-existe"))
        self.assertEqual(respuesta.status_code, 404)
        self.assertEqual(respuesta["Content-Type"], "application/json")
        self.assertIn(MENSAJE_NO_ENCONTRADO, respuesta.content.decode())


class EnvioCorreoTests(SimpleTestCase):
    ARGUMENTOS = ("ana@pikafit.pe", "Asunto", "codigo_verificacion", {"codigo": "123456"})

    @override_settings(EMAIL_SEGUNDO_PLANO=True)
    def test_en_segundo_plano_lanza_un_hilo_y_no_envia_en_la_peticion(self):
        with mock.patch.object(email_service.threading, "Thread") as hilo, \
                mock.patch.object(email_service, "enviar_correo") as enviar:
            email_service.enviar_correo_en_segundo_plano(*self.ARGUMENTOS)

        hilo.assert_called_once()
        self.assertEqual(hilo.call_args.kwargs["args"], self.ARGUMENTOS)
        self.assertTrue(hilo.call_args.kwargs["daemon"])
        hilo.return_value.start.assert_called_once()
        enviar.assert_not_called()

    @override_settings(EMAIL_SEGUNDO_PLANO=False)
    def test_sin_segundo_plano_envia_en_el_momento(self):
        with mock.patch.object(email_service.threading, "Thread") as hilo, \
                mock.patch.object(email_service, "enviar_correo") as enviar:
            email_service.enviar_correo_en_segundo_plano(*self.ARGUMENTOS)

        enviar.assert_called_once_with(*self.ARGUMENTOS)
        hilo.assert_not_called()
