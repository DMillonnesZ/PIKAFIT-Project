"""
Pruebas unitarias de core: identificador público, formato de error, id de solicitud, envío de correos y variación en %.
Sin base de datos.
"""
import logging
import threading
from unittest import mock

from django.http import HttpResponse
from django.test import RequestFactory, SimpleTestCase, override_settings
from rest_framework import exceptions

from core import solicitudes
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


class VariacionTests(SimpleTestCase):
    def test_siempre_entre_menos_100_y_100(self):
        from core.porcentajes import variacion

        self.assertEqual(variacion(10, 5), 50)  # subió a 10: 5 de 10
        self.assertEqual(variacion(5, 10), -50)
        self.assertEqual(variacion(26, 1), 96)  # no +2500%
        self.assertEqual(variacion(0, 7), -100)
        self.assertEqual(variacion(4, 4), 0)
        self.assertIsNone(variacion(9, 0))  # antes no hubo nada: no hay con qué comparar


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
        # El hilo ejecuta enviar_correo dentro de una copia del contexto de la petición
        self.assertIs(hilo.call_args.kwargs["args"][0], enviar)
        self.assertEqual(hilo.call_args.kwargs["args"][1:], self.ARGUMENTOS)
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

    @override_settings(EMAIL_SEGUNDO_PLANO=True)
    def test_el_hilo_del_correo_conserva_el_id_de_la_peticion(self):
        visto = {}
        terminado = threading.Event()

        def enviar_falso(*_):
            visto["id"] = solicitudes.id_actual()
            terminado.set()

        def vista(request):
            email_service.enviar_correo_en_segundo_plano(*self.ARGUMENTOS)
            return HttpResponse()

        with mock.patch.object(email_service, "enviar_correo", enviar_falso):
            respuesta = solicitudes.IdSolicitudMiddleware(vista)(RequestFactory().get("/"))
            self.assertTrue(terminado.wait(2))

        self.assertEqual(visto["id"], respuesta[solicitudes.ENCABEZADO])


class CorreoConsolaTests(SimpleTestCase):
    """EMAIL_MODO=consola: una línea legible con el código en el log, sin mandar el correo entero."""

    @override_settings(EMAIL_ENABLED=True, EMAIL_BACKEND=email_service.CONSOLA)
    def test_en_consola_deja_el_codigo_en_una_linea(self):
        with mock.patch("core.emails.email_service.EmailMultiAlternatives") as correo, \
                self.assertLogs("core.emails.email_service", level="WARNING") as registro:
            enviado = email_service.enviar_correo("rita@vidasana.pe", "Activa tu cuenta", "codigo_activacion",
                                                  {"codigo": "482913", "nombre": "Rita"})
        self.assertTrue(enviado)
        correo.assert_not_called()
        self.assertIn("codigo_activacion para rita@vidasana.pe: código 482913", registro.output[0])


class IdSolicitudTests(SimpleTestCase):
    def test_cada_peticion_recibe_un_id_distinto_en_la_cabecera(self):
        vistos = []

        def vista(request):
            vistos.append(solicitudes.id_actual())
            return HttpResponse()

        middleware = solicitudes.IdSolicitudMiddleware(vista)
        primera = middleware(RequestFactory().get("/"))
        segunda = middleware(RequestFactory().get("/"))

        self.assertRegex(primera[solicitudes.ENCABEZADO], r"^[0-9a-f]{12}$")
        self.assertNotEqual(primera[solicitudes.ENCABEZADO], segunda[solicitudes.ENCABEZADO])
        self.assertEqual(vistos[0], primera[solicitudes.ENCABEZADO])  # disponible durante la petición
        self.assertEqual(solicitudes.id_actual(), solicitudes.SIN_SOLICITUD)  # se limpia al terminar

    def test_ignora_el_id_enviado_por_el_cliente(self):
        middleware = solicitudes.IdSolicitudMiddleware(lambda request: HttpResponse())
        respuesta = middleware(RequestFactory().get("/", HTTP_X_REQUEST_ID="falso"))
        self.assertNotEqual(respuesta[solicitudes.ENCABEZADO], "falso")

    def test_el_filtro_agrega_el_id_a_cada_linea_del_log(self):
        registro = logging.LogRecord("core", logging.INFO, __file__, 1, "mensaje", None, None)
        self.assertTrue(solicitudes.FiltroIdSolicitud().filter(registro))
        self.assertEqual(registro.id_solicitud, solicitudes.SIN_SOLICITUD)
