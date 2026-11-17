"""
Pruebas unitarias de cuenta.services.

No usan la base de datos ni envían correos: base_simulada() los reemplaza por dobles. Si una prueba
intentara consultar la base, SimpleTestCase la haría fallar. Cada llamada al servicio se hace dentro de
registro_seguridad(), que captura el log de seguridad para revisarlo y evita que ensucie la salida.
"""
from unittest import mock

from django.contrib.auth.hashers import check_password
from django.conf import settings
from django.test import SimpleTestCase, override_settings
from rest_framework.exceptions import Throttled, ValidationError

from cuenta.aplicacion import services
from cuenta.dominio.excepciones import (
    CodigoInvalido,
    CredencialesInvalidas,
    CuentaBloqueada,
    CuentaInactiva,
    RestablecimientoInvalido,
    SesionInvalida,
)


from cuenta.persistencia.models import IntentoInicioSesion
from cuenta.tests import datos


class PruebaServicios(SimpleTestCase):
    """Base común: hasher rápido y captura del log de seguridad."""

    @classmethod
    def setUpClass(cls):
        super().setUpClass()
        # Hasher rápido para toda la clase; se revierte solo al terminar
        cls.enterClassContext(override_settings(PASSWORD_HASHERS=datos.HASHER_RAPIDO))

    def registro_seguridad(self):
        return self.assertLogs(datos.LOG_SEGURIDAD, level="INFO")

    def assertRegistro(self, log, texto):
        self.assertTrue(any(texto in linea for linea in log.output), f"No se registró: {texto}\n{log.output}")


class InicioSesionTests(PruebaServicios):
    def test_credenciales_correctas_entregan_tokens_y_la_cuenta(self):
        cuenta = datos.administrador()
        with datos.base_simulada(cuenta=cuenta) as base, self.registro_seguridad() as log:
            resultado = services.iniciar_sesion(datos.CORREO_GIMNASIO, datos.CONTRASENA_VALIDA, datos.IP)
        self.assertIn("token_acceso", resultado)
        self.assertIn("token_renovacion", resultado)
        self.assertIs(resultado["usuario"], cuenta)
        base.guardar_cuenta.assert_called_once()  # registra el último acceso
        self.assertRegistro(log, f"Inicio de sesión (cuenta {cuenta.codigo})")

    def test_contrasena_incorrecta(self):
        with datos.base_simulada(cuenta=datos.administrador()), self.registro_seguridad() as log:
            with self.assertRaises(CredencialesInvalidas):
                services.iniciar_sesion(datos.CORREO_GIMNASIO, "otra-contrasena", datos.IP)
        self.assertRegistro(log, "contraseña incorrecta")

    def test_correo_no_registrado_da_el_mismo_error_y_no_expone_el_correo(self):
        with datos.base_simulada(cuenta=None), self.registro_seguridad() as log:
            with self.assertRaises(CredencialesInvalidas):
                services.iniciar_sesion(datos.CORREO_NO_REGISTRADO, datos.CONTRASENA_VALIDA, datos.IP)
        self.assertRegistro(log, "no***@pikafit.pe")
        self.assertNotIn(datos.CORREO_NO_REGISTRADO, "".join(log.output))

    def test_cuenta_inactiva_solo_se_informa_con_la_contrasena_correcta(self):
        with datos.base_simulada(cuenta=datos.administrador_inactivo()), self.registro_seguridad():
            with self.assertRaises(CuentaInactiva):
                services.iniciar_sesion(datos.CORREO_INACTIVO, datos.CONTRASENA_VALIDA, datos.IP)
            with self.assertRaises(CredencialesInvalidas):
                services.iniciar_sesion(datos.CORREO_INACTIVO, "otra-contrasena", datos.IP)

    def test_el_log_nunca_contiene_la_contrasena(self):
        with datos.base_simulada(cuenta=datos.administrador()), self.registro_seguridad() as log:
            with self.assertRaises(CredencialesInvalidas):
                services.iniciar_sesion(datos.CORREO_GIMNASIO, "contrasena-secreta-intentada", datos.IP)
        self.assertNotIn("contrasena-secreta-intentada", "".join(log.output))


class SesionTests(PruebaServicios):
    def test_renovar_con_sesion_vigente(self):
        cuenta = datos.administrador()
        tokens = services.emitir_tokens(cuenta)
        with datos.base_simulada(cuenta=cuenta):
            self.assertTrue(services.renovar_sesion(tokens["token_renovacion"]))

    def test_cerrar_sesion_invalida_la_renovacion(self):
        cuenta = datos.administrador()
        tokens = services.emitir_tokens(cuenta)
        with datos.base_simulada(cuenta=cuenta), self.registro_seguridad() as log:
            services.cerrar_sesion(cuenta)
            with self.assertRaises(SesionInvalida):
                services.renovar_sesion(tokens["token_renovacion"])
        self.assertRegistro(log, f"Cierre de sesión (cuenta {cuenta.codigo})")

    def test_renovar_con_token_alterado(self):
        with datos.base_simulada(cuenta=datos.administrador()), self.registro_seguridad():
            with self.assertRaises(SesionInvalida):
                services.renovar_sesion("token-alterado")


class SolicitudCodigoTests(PruebaServicios):
    def test_el_codigo_tiene_seis_digitos(self):
        for _ in range(200):
            self.assertRegex(services._generar_codigo_numerico(), r"^\d{6}$")

    def test_cuenta_activa_recibe_el_codigo_y_se_guarda_solo_su_hash(self):
        with datos.base_simulada(cuenta=datos.administrador()) as base, self.registro_seguridad() as log:
            tiempos = services.solicitar_recuperacion(datos.CORREO_GIMNASIO)
        base.enviar_codigo.assert_called_once()
        codigo_enviado = base.enviar_codigo.call_args.args[1]
        guardado = base.guardar_codigo.call_args.kwargs["defaults"]
        self.assertNotEqual(guardado["codigo_hash"], codigo_enviado)
        self.assertTrue(check_password(codigo_enviado, guardado["codigo_hash"]))
        self.assertEqual(tiempos["reenvio_segundos"], services.REENVIO_SEGUNDOS)
        self.assertNotIn(codigo_enviado, "".join(log.output))

    def test_correo_no_registrado_no_envia_nada_pero_responde_igual(self):
        with datos.base_simulada(cuenta=None) as base, self.registro_seguridad():
            tiempos = services.solicitar_recuperacion(datos.CORREO_NO_REGISTRADO)
        base.enviar_codigo.assert_not_called()
        self.assertEqual(base.guardar_codigo.call_args.kwargs["defaults"]["codigo_hash"], "")
        self.assertEqual(tiempos["reenvio_segundos"], services.REENVIO_SEGUNDOS)

    def test_normaliza_el_correo(self):
        with datos.base_simulada(cuenta=datos.administrador()) as base, self.registro_seguridad():
            services.solicitar_recuperacion("  Admin.Gimnasio@PikaFit.pe ")
        self.assertEqual(base.guardar_codigo.call_args.kwargs["correo"], datos.CORREO_GIMNASIO)

    def test_reenvio_antes_de_sesenta_segundos(self):
        cuenta, registro = datos.administrador(), datos.codigo_enviado_hace(10)
        with datos.base_simulada(cuenta=cuenta, registro=registro) as base, self.registro_seguridad():
            with self.assertRaises(Throttled) as error:
                services.solicitar_recuperacion(datos.CORREO_GIMNASIO)
        espera = error.exception.wait or 0  # Throttled.wait es opcional (float | None); si faltara, la prueba falla
        self.assertAlmostEqual(espera, 50, delta=2)
        base.enviar_codigo.assert_not_called()

    def test_reenvio_despues_de_sesenta_segundos(self):
        cuenta, registro = datos.administrador(), datos.codigo_enviado_hace(61)
        with datos.base_simulada(cuenta=cuenta, registro=registro) as base, self.registro_seguridad():
            services.solicitar_recuperacion(datos.CORREO_GIMNASIO)
        base.enviar_codigo.assert_called_once()


class VerificacionCodigoTests(PruebaServicios):
    def test_codigo_correcto_entrega_autorizacion_y_se_consume(self):
        cuenta, registro = datos.administrador(), datos.codigo_recuperacion()
        with datos.base_simulada(cuenta=cuenta, registro=registro) as base, self.registro_seguridad():
            resultado = services.verificar_codigo(datos.CORREO_GIMNASIO, datos.CODIGO_OTP)
        self.assertIn("token_restablecimiento", resultado)
        base.borrar_codigo.assert_called_once()

    def test_codigo_incorrecto_suma_un_intento(self):
        cuenta, registro = datos.administrador(), datos.codigo_recuperacion()
        with datos.base_simulada(cuenta=cuenta, registro=registro) as base, self.registro_seguridad() as log:
            with self.assertRaises(CodigoInvalido):
                services.verificar_codigo(datos.CORREO_GIMNASIO, "999999")
        self.assertEqual(registro.intentos, 1)
        base.actualizar_codigo.assert_called_once()
        base.borrar_codigo.assert_not_called()
        self.assertRegistro(log, f"intento 1 de {services.INTENTOS_MAXIMOS}")

    def test_al_agotar_los_intentos_el_codigo_se_borra(self):
        cuenta = datos.administrador()
        registro = datos.codigo_recuperacion(intentos=services.INTENTOS_MAXIMOS - 1)
        with datos.base_simulada(cuenta=cuenta, registro=registro) as base, self.registro_seguridad() as log:
            with self.assertRaises(CodigoInvalido):
                services.verificar_codigo(datos.CORREO_GIMNASIO, "999999")
        base.borrar_codigo.assert_called_once()
        self.assertRegistro(log, "intentos agotados")

    def test_codigo_vencido(self):
        cuenta, registro = datos.administrador(), datos.codigo_vencido()
        with datos.base_simulada(cuenta=cuenta, registro=registro), self.registro_seguridad():
            with self.assertRaises(CodigoInvalido):
                services.verificar_codigo(datos.CORREO_GIMNASIO, datos.CODIGO_OTP)

    def test_sin_codigo_solicitado(self):
        with datos.base_simulada(cuenta=datos.administrador(), registro=None), self.registro_seguridad():
            with self.assertRaises(CodigoInvalido):
                services.verificar_codigo(datos.CORREO_GIMNASIO, datos.CODIGO_OTP)

    def test_correo_no_registrado_nunca_valida(self):
        registro = datos.codigo_recuperacion(correo=datos.CORREO_NO_REGISTRADO, codigo_hash="")
        with datos.base_simulada(cuenta=None, registro=registro), self.registro_seguridad():
            with self.assertRaises(CodigoInvalido):
                services.verificar_codigo(datos.CORREO_NO_REGISTRADO, datos.CODIGO_OTP)


class RestablecimientoContrasenaTests(PruebaServicios):
    def setUp(self):
        self.cuenta = datos.administrador()
        with datos.base_simulada(cuenta=self.cuenta, registro=datos.codigo_recuperacion()), self.registro_seguridad():
            resultado = services.verificar_codigo(datos.CORREO_GIMNASIO, datos.CODIGO_OTP)
        self.autorizacion = resultado["token_restablecimiento"]

    def _restablecer(self, autorizacion, contrasena=datos.CONTRASENA_NUEVA):
        with datos.base_simulada(cuenta=self.cuenta), self.registro_seguridad() as log:
            try:
                services.restablecer_contrasena(autorizacion, contrasena)
            finally:
                self.log = log

    def test_cambia_la_contrasena_y_cierra_las_sesiones(self):
        self._restablecer(self.autorizacion)
        self.assertTrue(self.cuenta.check_password(datos.CONTRASENA_NUEVA))
        self.assertEqual(self.cuenta.version_sesion, 1)
        self.assertRegistro(self.log, f"Contraseña restablecida y sesiones cerradas (cuenta {self.cuenta.codigo})")

    def test_la_autorizacion_es_de_un_solo_uso(self):
        self._restablecer(self.autorizacion)
        with self.assertRaises(RestablecimientoInvalido):
            self._restablecer(self.autorizacion, "Otra-Clave-Segura-2026")

    def test_autorizacion_alterada(self):
        with self.assertRaises(RestablecimientoInvalido):
            self._restablecer(self.autorizacion[:-2] + "xx")

    def test_autorizacion_vencida(self):
        with mock.patch.object(services, "_vigencia_segundos", return_value=-1):
            with self.assertRaises(RestablecimientoInvalido):
                self._restablecer(self.autorizacion)

    def test_contrasena_debil_indica_el_campo(self):
        with self.assertRaises(ValidationError) as error:
            with datos.base_simulada(cuenta=self.cuenta):
                services.restablecer_contrasena(self.autorizacion, datos.CONTRASENA_DEBIL)
        self.assertIn("nueva_contrasena", error.exception.detail)
        self.assertFalse(self.cuenta.check_password(datos.CONTRASENA_DEBIL))


class BloqueoInicioSesionTests(PruebaServicios):
    def intentos_guardados(self, base):
        """Registros de fallos guardados, por IP ("" = todas las IP; autospec: el primer argumento es self)."""
        return {llamada.args[0].ip: llamada.args[0] for llamada in base.guardar_intento.call_args_list}

    def fallar(self, correo=datos.CORREO_GIMNASIO, **base):
        """Un inicio de sesión con la contraseña equivocada; devuelve los dobles de la base."""
        base.setdefault("cuenta", datos.administrador())
        with datos.base_simulada(**base) as dobles, self.registro_seguridad() as log:
            with self.assertRaises(CredencialesInvalidas):
                services.iniciar_sesion(correo, "otra-contrasena", datos.IP)
        dobles.log = log
        return dobles

    def test_cada_fallo_suma_desde_la_ip_y_en_todas_las_ip(self):
        guardados = self.intentos_guardados(self.fallar())
        self.assertEqual(set(guardados), {datos.IP, ""})
        for intento in guardados.values():
            self.assertEqual(intento.fallidos, 1)
            self.assertIsNone(intento.bloqueado_hasta)
            self.assertGreater(intento.expira, intento.fecha_ultimo_fallo)  # MongoDB lo borra al vencer (TTL)

    def test_el_correo_no_registrado_tambien_suma_para_no_revelar_si_existe(self):
        base = self.fallar(correo=datos.CORREO_NO_REGISTRADO, cuenta=None)
        self.assertEqual(self.intentos_guardados(base)[datos.IP].correo, datos.CORREO_NO_REGISTRADO)

    def test_al_quinto_fallo_desde_la_ip_se_bloquea_y_queda_el_evento(self):
        base = self.fallar(intento=datos.intentos_fallidos(settings.BLOQUEO_INTENTOS - 1))
        guardados = self.intentos_guardados(base)
        self.assertIsNotNone(guardados[datos.IP].bloqueado_hasta)
        self.assertIsNone(guardados[""].bloqueado_hasta)  # en las demás IP el dueño sigue entrando
        self.assertRegistro(base.log, f"Correo bloqueado {settings.BLOQUEO_MINUTOS} minutos desde la IP {datos.IP}")
        base.evento.assert_called_once_with("bloqueo_correo_ip", datos.IP, correo="ad***@pikafit.pe")

    def test_el_tope_en_todas_las_ip_frena_a_quien_cambia_de_ip(self):
        base = self.fallar(intento_cuenta=datos.intentos_en_todas_las_ip(settings.BLOQUEO_INTENTOS_CUENTA - 1))
        self.assertIsNotNone(self.intentos_guardados(base)[""].bloqueado_hasta)
        self.assertRegistro(base.log, "Correo bloqueado 15 minutos en todas las IP")
        base.evento.assert_called_once_with("bloqueo_correo", datos.IP, correo="ad***@pikafit.pe")

    def test_bloqueado_desde_la_ip_rechaza_aunque_la_contrasena_sea_correcta(self):
        with datos.base_simulada(cuenta=datos.administrador(), intento=datos.correo_bloqueado()) as base, \
                self.registro_seguridad():
            with self.assertRaises(CuentaBloqueada) as contexto:
                services.iniciar_sesion(datos.CORREO_GIMNASIO, datos.CONTRASENA_VALIDA, datos.IP)
        self.assertGreater(int(contexto.exception.cabeceras["Retry-After"]), 0)
        base.guardar_cuenta.assert_not_called()  # no hubo inicio de sesión

    def test_bloqueado_en_todas_las_ip_tambien_rechaza(self):
        bloqueo = datos.correo_bloqueado(ip=IntentoInicioSesion.TODAS_LAS_IP)
        with datos.base_simulada(cuenta=datos.administrador(), intento_cuenta=bloqueo), self.registro_seguridad():
            with self.assertRaises(CuentaBloqueada):
                services.iniciar_sesion(datos.CORREO_GIMNASIO, datos.CONTRASENA_VALIDA, datos.IP)

    def test_los_fallos_antiguos_no_se_acumulan(self):
        base = self.fallar(intento=datos.intentos_fallidos(4, hace_minutos=settings.BLOQUEO_MINUTOS + 5))
        intento = self.intentos_guardados(base)[datos.IP]
        self.assertEqual(intento.fallidos, 1)
        self.assertIsNone(intento.bloqueado_hasta)

    def test_inicio_correcto_borra_los_fallos_en_todas_las_ip(self):
        with datos.base_simulada(cuenta=datos.administrador(), intento=datos.intentos_fallidos(3)) as base, \
                self.registro_seguridad():
            services.iniciar_sesion(datos.CORREO_GIMNASIO, datos.CONTRASENA_VALIDA, datos.IP)
        base.borrar_intentos.assert_called_once()
        base.guardar_intento.assert_not_called()

    def test_cuenta_inactiva_no_suma_fallos(self):
        with datos.base_simulada(cuenta=datos.administrador_inactivo()) as base, self.registro_seguridad():
            with self.assertRaises(CuentaInactiva):
                services.iniciar_sesion(datos.CORREO_INACTIVO, datos.CONTRASENA_VALIDA, datos.IP)
        base.guardar_intento.assert_not_called()

    def test_los_topes_los_fija_el_entorno(self):
        with override_settings(BLOQUEO_INTENTOS=2, BLOQUEO_INTENTOS_CUENTA=2):
            base = self.fallar(intento=datos.intentos_fallidos(1), intento_cuenta=datos.intentos_en_todas_las_ip(1))
        for intento in self.intentos_guardados(base).values():
            self.assertIsNotNone(intento.bloqueado_hasta)


class ParametrosEnCuentaTests(PruebaServicios):
    def test_la_vigencia_del_codigo_la_fija_el_entorno(self):
        with override_settings(PASSWORD_RESET_TIMEOUT=30 * 60):
            self.assertEqual(services._vigencia_segundos(), 30 * 60)
