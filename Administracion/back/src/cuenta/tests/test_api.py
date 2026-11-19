"""
Pruebas de integración de la API de autenticación.

Recorren la petición completa (URL, vista, serializer, servicio, base de datos y respuesta JSON) contra la
base de pruebas test_<MONGO_DB>, que Django crea al empezar y borra al terminar. Solo se reemplaza el envío
real de correos: en pruebas Django los guarda en mail.outbox.

MongoDB sin réplica no tiene transacciones, así que Django vacía las colecciones después de cada prueba y los
datos se crean en setUp (setUpTestData no se ejecuta sin transacciones).
"""
import logging
import re
from typing import Any
from unittest import mock

from django.core import mail
from django.core.cache import cache
from django.db import connection
from django.test import override_settings
from rest_framework.test import APITestCase

from bitacora.persistencia.models import EventoSeguridad
from cuenta.persistencia.models import CodigoRecuperacion, IntentoInicioSesion

from cuenta.tests import datos


class PruebaApi(APITestCase):
    """Base común: hasher rápido, correos activos y en el momento, logs silenciados y límites por IP reiniciados."""

    @classmethod
    def setUpClass(cls):
        super().setUpClass()
        cls.enterClassContext(
            override_settings(PASSWORD_HASHERS=datos.HASHER_RAPIDO, EMAIL_ENABLED=True, EMAIL_SEGUNDO_PLANO=False)
        )
        # Los 4xx esperados generan avisos en el log; se silencian para que la salida muestre solo las pruebas
        for nombre in (datos.LOG_SEGURIDAD, "django.request"):
            cls.enterClassContext(mock.patch.object(logging.getLogger(nombre), "disabled", True))

    def setUp(self):
        cache.clear()  # el límite de solicitudes por IP se guarda en caché y no debe pasar de una prueba a otra
        self.cuenta = datos.guardar(datos.administrador())

    # Peticiones JSON a través del cliente de pruebas de DRF
    @property
    def cliente(self) -> Any:
        """El cliente de pruebas como Any: DRF declara mal sus tipos y el editor marcaría errores falsos."""
        return self.client

    def post(self, url, cuerpo=None):
        return self.cliente.post(url, cuerpo or {}, format="json")

    def get(self, url):
        return self.cliente.get(url)

    def delete(self, url):
        return self.cliente.delete(url)

    def put(self, url, cuerpo=None):
        return self.cliente.put(url, cuerpo or {}, format="json")

    def post_texto(self, url, texto):
        return self.cliente.post(url, texto, content_type="application/json")

    def autenticar(self, token_acceso=None):
        """Envía el token en las siguientes peticiones; sin token, deja de enviarlo."""
        if token_acceso is None:
            self.cliente.credentials()
        else:
            self.cliente.credentials(HTTP_AUTHORIZATION=f"Bearer {token_acceso}")

    def correos_enviados(self) -> list[Any]:
        """Buzón de pruebas: Django crea mail.outbox al empezar y lo vacía antes de cada prueba."""
        return getattr(mail, "outbox", [])

    def iniciar_sesion(self, correo=datos.CORREO_GIMNASIO, contrasena=datos.CONTRASENA_VALIDA, ip="127.0.0.1"):
        return self.cliente.post(datos.URL_SESION, {"correo": correo, "contrasena": contrasena}, format="json",
                                 REMOTE_ADDR=ip)

    def assertError(self, respuesta, estado, codigo) -> Any:
        """Comprueba el código HTTP, el formato común de error y el código de negocio."""
        self.assertEqual(respuesta.status_code, estado, respuesta.content)
        cuerpo = respuesta.json()
        self.assertEqual(set(cuerpo), datos.CLAVES_ERROR)
        self.assertEqual(cuerpo["status"], estado)
        self.assertEqual(cuerpo["codigo"], codigo)
        return cuerpo


class InicioSesionApiTests(PruebaApi):
    def test_credenciales_correctas(self):
        respuesta = self.iniciar_sesion()
        self.assertEqual(respuesta.status_code, 200)
        cuerpo = respuesta.json()
        self.assertEqual(cuerpo["tipo_token"], "Bearer")
        self.assertEqual(cuerpo["usuario"]["identificador"], self.cuenta.identificador)
        self.assertNotIn("id", cuerpo["usuario"])
        self.assertNotIn("contrasena_hash", cuerpo["usuario"])

    def test_registra_el_ultimo_acceso(self):
        self.iniciar_sesion()
        self.cuenta.refresh_from_db()
        self.assertIsNotNone(self.cuenta.last_login)

    def test_contrasena_incorrecta_y_correo_no_registrado_responden_igual(self):
        incorrecta = self.assertError(self.iniciar_sesion(contrasena="otra"), 401, "CREDENCIALES_INVALIDAS")
        respuesta = self.iniciar_sesion(correo=datos.CORREO_NO_REGISTRADO)
        no_registrado = self.assertError(respuesta, 401, "CREDENCIALES_INVALIDAS")
        self.assertEqual(incorrecta["message"], no_registrado["message"])

    def test_cuerpo_vacio_indica_cada_campo(self):
        respuesta = self.post(datos.URL_SESION)
        cuerpo = self.assertError(respuesta, 400, "DATOS_INVALIDOS")
        self.assertIn("correo", cuerpo["errors"])
        self.assertIn("contrasena", cuerpo["errors"])

    def test_cuenta_inactiva(self):
        datos.guardar(datos.administrador_inactivo())
        self.assertError(self.iniciar_sesion(correo=datos.CORREO_INACTIVO), 403, "CUENTA_INACTIVA")

    def test_cinco_fallos_seguidos_bloquean_el_correo_aunque_luego_acierte(self):
        for _ in range(5):
            self.assertError(self.iniciar_sesion(contrasena="otra"), 401, "CREDENCIALES_INVALIDAS")
        respuesta = self.iniciar_sesion()  # contraseña correcta, pero el correo está bloqueado
        self.assertError(respuesta, 429, "INTENTOS_AGOTADOS")
        self.assertIn("Retry-After", respuesta)

    def test_el_bloqueo_de_un_correo_no_afecta_a_otra_cuenta(self):
        datos.guardar(datos.administrador_clinica())
        for _ in range(5):
            self.iniciar_sesion(contrasena="otra")
        self.assertEqual(self.iniciar_sesion(correo=datos.CORREO_CLINICA).status_code, 200)

    def test_el_bloqueo_por_ip_no_impide_entrar_al_dueno_desde_otra_ip(self):
        for _ in range(5):
            self.iniciar_sesion(contrasena="otra", ip="203.0.113.5")  # alguien prueba contraseñas desde su conexión
        self.assertError(self.iniciar_sesion(ip="203.0.113.5"), 429, "INTENTOS_AGOTADOS")
        self.assertEqual(self.iniciar_sesion(ip="198.51.100.9").status_code, 200)  # el dueño, desde su casa

    def test_el_bloqueo_queda_en_eventos_de_seguridad_sin_el_correo_completo(self):
        for _ in range(5):
            self.iniciar_sesion(contrasena="otra", ip="203.0.113.5")
        evento = EventoSeguridad.objects.get()
        self.assertEqual((evento.origen, evento.tipo, evento.ip), ("panel", "bloqueo_correo_ip", "203.0.113.5"))
        self.assertEqual(evento.correo, "ad***@pikafit.pe")
        self.assertTrue(evento.id_solicitud)

    @override_settings(BLOQUEO_INTENTOS_CUENTA=6)
    def test_cambiar_de_ip_no_evade_el_tope_del_correo(self):
        for numero in range(6):
            self.iniciar_sesion(contrasena="otra", ip=f"203.0.113.{numero}")
        self.assertError(self.iniciar_sesion(ip="198.51.100.9"), 429, "INTENTOS_AGOTADOS")
        self.assertTrue(EventoSeguridad.objects.filter(tipo="bloqueo_correo").exists())

    def test_correo_no_registrado_se_bloquea_igual(self):
        for _ in range(5):
            self.assertError(self.iniciar_sesion(correo=datos.CORREO_NO_REGISTRADO, contrasena="otra"), 401,
                             "CREDENCIALES_INVALIDAS")
        self.assertError(self.iniciar_sesion(correo=datos.CORREO_NO_REGISTRADO), 429, "INTENTOS_AGOTADOS")

    def test_los_intentos_vencen_solos_en_mongodb(self):
        self.iniciar_sesion(contrasena="otra")
        self.assertIsNotNone(IntentoInicioSesion.objects.get(ip="127.0.0.1").expira)
        ttl = connection.database["intentos_inicio_sesion"].index_information()["intento_caduca"]
        self.assertEqual(ttl["expireAfterSeconds"], 0)
        ttl = connection.database["eventos_seguridad"].index_information()["evento_seguridad_caduca"]
        self.assertEqual(ttl["expireAfterSeconds"], 90 * 24 * 3600)

    def test_limite_de_intentos_por_ip(self):
        for _ in range(10):
            self.iniciar_sesion(contrasena="otra")
        respuesta = self.iniciar_sesion()
        self.assertError(respuesta, 429, "DEMASIADAS_SOLICITUDES")
        self.assertIn("Retry-After", respuesta)

    def test_superar_el_limite_por_ip_deja_un_solo_evento_por_ventana(self):
        for _ in range(13):
            self.iniciar_sesion(correo=datos.CORREO_NO_REGISTRADO, contrasena="otra")
        eventos = EventoSeguridad.objects.filter(tipo="limite_solicitudes")
        self.assertEqual([(e.zona, e.ip) for e in eventos], [("inicio_sesion", "127.0.0.1")])

    def test_cambiar_la_cabecera_x_forwarded_for_no_evade_el_limite_por_ip(self):
        """Sin proxy de confianza (PROXIES_CONFIABLES=0) la IP sale de la conexión, no de una cabecera falsificable."""
        for numero in range(10):
            self.cliente.post(datos.URL_SESION, {"correo": datos.CORREO_GIMNASIO, "contrasena": "otra"},
                              format="json", HTTP_X_FORWARDED_FOR=f"203.0.113.{numero}")
        respuesta = self.cliente.post(datos.URL_SESION, {"correo": datos.CORREO_CLINICA, "contrasena": "otra"},
                                      format="json", HTTP_X_FORWARDED_FOR="198.51.100.7")
        self.assertError(respuesta, 429, "DEMASIADAS_SOLICITUDES")


class SesionApiTests(PruebaApi):
    def setUp(self):
        super().setUp()
        self.tokens = self.iniciar_sesion().json()

    def test_consultar_sesion_con_token(self):
        self.autenticar(self.tokens["token_acceso"])
        respuesta = self.get(datos.URL_SESION)
        self.assertEqual(respuesta.status_code, 200)
        self.assertEqual(respuesta.json()["correo"], datos.CORREO_GIMNASIO)

    def test_consultar_sesion_sin_token(self):
        self.assertError(self.get(datos.URL_SESION), 401, "NO_AUTENTICADO")

    def test_renovar_entrega_un_token_de_acceso_valido(self):
        respuesta = self.post(datos.URL_RENOVACION, {"token_renovacion": self.tokens["token_renovacion"]})
        self.assertEqual(respuesta.status_code, 200)
        self.autenticar(respuesta.json()["token_acceso"])
        self.assertEqual(self.get(datos.URL_SESION).status_code, 200)

    def test_cerrar_sesion_invalida_ambos_tokens(self):
        self.autenticar(self.tokens["token_acceso"])
        self.assertEqual(self.delete(datos.URL_SESION).status_code, 204)
        self.assertError(self.get(datos.URL_SESION), 401, "SESION_INVALIDA")
        self.autenticar()
        renovacion = self.post(datos.URL_RENOVACION, {"token_renovacion": self.tokens["token_renovacion"]})
        self.assertError(renovacion, 401, "SESION_INVALIDA")


class RecuperacionApiTests(PruebaApi):
    def solicitar_codigo(self, correo=datos.CORREO_GIMNASIO):
        return self.post(datos.URL_RECUPERACION, {"correo": correo})

    def verificar(self, codigo, correo=datos.CORREO_GIMNASIO):
        return self.post(datos.URL_VERIFICACION, {"correo": correo, "codigo": codigo})

    def restablecer(self, autorizacion, contrasena=datos.CONTRASENA_NUEVA):
        cuerpo = {"token_restablecimiento": autorizacion, "nueva_contrasena": contrasena}
        return self.post(datos.URL_RESTABLECIMIENTO, cuerpo)

    def codigo_del_correo(self):
        """Lee el código de 6 dígitos del último correo enviado (versión en texto plano)."""
        coincidencia = re.search(r"\b(\d{6})\b", self.correos_enviados()[-1].body)
        self.assertIsNotNone(coincidencia, "El correo no contiene un código de 6 dígitos")
        return coincidencia.group(1) if coincidencia else ""

    def test_flujo_completo_de_recuperacion(self):
        respuesta = self.solicitar_codigo()
        self.assertEqual(respuesta.status_code, 202)
        self.assertEqual(len(self.correos_enviados()), 1)
        self.assertEqual(self.correos_enviados()[0].to, [datos.CORREO_GIMNASIO])

        verificacion = self.verificar(self.codigo_del_correo())
        self.assertEqual(verificacion.status_code, 200)

        restablecimiento = self.restablecer(verificacion.json()["token_restablecimiento"])
        self.assertEqual(restablecimiento.status_code, 204)
        self.assertEqual(self.iniciar_sesion(contrasena=datos.CONTRASENA_NUEVA).status_code, 200)
        self.assertError(self.iniciar_sesion(contrasena=datos.CONTRASENA_VALIDA), 401, "CREDENCIALES_INVALIDAS")

    def test_el_correo_lleva_html_imagenes_y_texto(self):
        self.solicitar_codigo()
        correo = self.correos_enviados()[0]
        codigo = self.codigo_del_correo()
        html = correo.alternatives[0][0]
        self.assertIn("cid:logo", html)
        self.assertTrue(all(digito in html for digito in codigo))
        self.assertEqual(len(correo.attachments), 2)  # logo e ilustración incrustados

    def test_el_codigo_se_guarda_solo_como_hash(self):
        self.solicitar_codigo()
        registro = CodigoRecuperacion.objects.get(correo=datos.CORREO_GIMNASIO)
        self.assertNotEqual(registro.codigo_hash, self.codigo_del_correo())

    def test_correo_no_registrado_responde_igual_y_no_envia_nada(self):
        registrado = self.solicitar_codigo()
        cache.clear()
        no_registrado = self.solicitar_codigo(datos.CORREO_NO_REGISTRADO)
        self.assertEqual(no_registrado.status_code, 202)
        self.assertEqual(no_registrado.json(), registrado.json())
        self.assertEqual(len(self.correos_enviados()), 1)  # solo el del correo registrado

    def test_reenvio_antes_de_sesenta_segundos(self):
        self.solicitar_codigo()
        respuesta = self.solicitar_codigo()
        self.assertError(respuesta, 429, "DEMASIADAS_SOLICITUDES")
        self.assertIn("Retry-After", respuesta)
        self.assertEqual(len(self.correos_enviados()), 1)

    def test_formato_invalido_no_consume_intentos(self):
        self.solicitar_codigo()
        self.assertError(self.verificar("12a45"), 400, "DATOS_INVALIDOS")
        self.assertEqual(CodigoRecuperacion.objects.get(correo=datos.CORREO_GIMNASIO).intentos, 0)

    def test_al_agotar_los_intentos_ni_el_codigo_correcto_sirve(self):
        self.solicitar_codigo()
        codigo = self.codigo_del_correo()
        incorrecto = "000000" if codigo != "000000" else "111111"
        for _ in range(5):
            self.assertError(self.verificar(incorrecto), 400, "CODIGO_INVALIDO_O_VENCIDO")
        self.assertError(self.verificar(codigo), 400, "CODIGO_INVALIDO_O_VENCIDO")

    def test_el_codigo_y_la_autorizacion_son_de_un_solo_uso(self):
        self.solicitar_codigo()
        codigo = self.codigo_del_correo()
        autorizacion = self.verificar(codigo).json()["token_restablecimiento"]
        self.assertError(self.verificar(codigo), 400, "CODIGO_INVALIDO_O_VENCIDO")
        self.assertEqual(self.restablecer(autorizacion).status_code, 204)
        reuso = self.restablecer(autorizacion, "Otra-Clave-Segura-2026")
        self.assertError(reuso, 400, "RESTABLECIMIENTO_INVALIDO_O_VENCIDO")

    def test_contrasena_debil(self):
        self.solicitar_codigo()
        autorizacion = self.verificar(self.codigo_del_correo()).json()["token_restablecimiento"]
        cuerpo = self.assertError(self.restablecer(autorizacion, datos.CONTRASENA_DEBIL), 400, "DATOS_INVALIDOS")
        self.assertIn("nueva_contrasena", cuerpo["errors"])

    def test_restablecer_cierra_las_sesiones_abiertas(self):
        tokens = self.iniciar_sesion().json()
        self.solicitar_codigo()
        autorizacion = self.verificar(self.codigo_del_correo()).json()["token_restablecimiento"]
        self.restablecer(autorizacion)
        self.autenticar(tokens["token_acceso"])
        self.assertError(self.get(datos.URL_SESION), 401, "SESION_INVALIDA")


class ErroresGeneralesApiTests(PruebaApi):
    def test_ruta_inexistente_responde_json(self):
        respuesta = self.post("/api/v1/auth/sesion/renovar")
        self.assertError(respuesta, 404, "NO_ENCONTRADO")

    def test_json_mal_formado(self):
        respuesta = self.post_texto(datos.URL_SESION, '{"correo": ')
        self.assertError(respuesta, 400, "PETICION_INVALIDA")

    def test_metodo_no_permitido(self):
        self.autenticar(self.iniciar_sesion().json()["token_acceso"])
        self.assertError(self.put(datos.URL_SESION), 405, "METODO_NO_PERMITIDO")