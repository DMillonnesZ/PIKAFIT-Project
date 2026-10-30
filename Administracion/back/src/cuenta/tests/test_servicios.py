"""
Pruebas unitarias de cuenta.services.

No usan la base de datos ni envían correos: base_simulada() los reemplaza por dobles. Si una prueba
intentara consultar la base, SimpleTestCase la haría fallar. Cada llamada al servicio se hace dentro de
registro_seguridad(), que captura el log de seguridad para revisarlo y evita que ensucie la salida.
"""
from unittest import mock

from django.contrib.auth.hashers import check_password
from django.test import SimpleTestCase, override_settings
from rest_framework.exceptions import Throttled, ValidationError

from cuenta import services
from cuenta.excepciones import (
    CodigoInvalido,
    CredencialesInvalidas,
    CuentaBloqueada,
    CuentaInactiva,
    RestablecimientoInvalido,
    SesionInvalida,
)

from parametros.catalogo import CLAVE_BLOQUEO_INICIO_SESION_MINUTOS, CLAVE_INTENTOS_INICIO_SESION

from . import datos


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
            resultado = services.iniciar_sesion(datos.CORREO_GIMNASIO, datos.CONTRASENA_VALIDA)
        self.assertIn("token_acceso", resultado)
        self.assertIn("token_renovacion", resultado)
        self.assertIs(resultado["usuario"], cuenta)
        base.guardar_cuenta.assert_called_once()  # registra el último acceso
        self.assertRegistro(log, f"Inicio de sesión (cuenta {cuenta.codigo})")

    def test_contrasena_incorrecta(self):
        with datos.base_simulada(cuenta=datos.administrador()), self.registro_seguridad() as log:
            with self.assertRaises(CredencialesInvalidas):
                services.iniciar_sesion(datos.CORREO_GIMNASIO, "otra-contrasena")
        self.assertRegistro(log, "contraseña incorrecta")

    def test_correo_no_registrado_da_el_mismo_error_y_no_expone_el_correo(self):
        with datos.base_simulada(cuenta=None), self.registro_seguridad() as log:
            with self.assertRaises(CredencialesInvalidas):
                services.iniciar_sesion(datos.CORREO_NO_REGISTRADO, datos.CONTRASENA_VALIDA)
        self.assertRegistro(log, "no***@pikafit.pe")
        self.assertNotIn(datos.CORREO_NO_REGISTRADO, "".join(log.output))

    def test_cuenta_inactiva_solo_se_informa_con_la_contrasena_correcta(self):
        with datos.base_simulada(cuenta=datos.administrador_inactivo()), self.registro_seguridad():
            with self.assertRaises(CuentaInactiva):
                services.iniciar_sesion(datos.CORREO_INACTIVO, datos.CONTRASENA_VALIDA)
            with self.assertRaises(CredencialesInvalidas):
                services.iniciar_sesion(datos.CORREO_INACTIVO, "otra-contrasena")

    def test_el_log_nunca_contiene_la_contrasena(self):
        with datos.base_simulada(cuenta=datos.administrador()), self.registro_seguridad() as log:
            with self.assertRaises(CredencialesInvalidas):
                services.iniciar_sesion(datos.CORREO_GIMNASIO, "contrasena-secreta-intentada")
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
    def intento_guardado(self, base):
        """El registro de fallos que el servicio intentó guardar (autospec: el primer argumento es self)."""
        base.guardar_intento.assert_called_once()
        return base.guardar_intento.call_args.args[0]

    def test_cada_fallo_suma_un_intento(self):
        with datos.base_simulada(cuenta=datos.administrador()) as base, self.registro_seguridad():
            with self.assertRaises(CredencialesInvalidas):
                services.iniciar_sesion(datos.CORREO_GIMNASIO, "otra-contrasena")
        intento = self.intento_guardado(base)
        self.assertEqual(intento.fallidos, 1)
        self.assertIsNone(intento.bloqueado_hasta)

    def test_el_correo_no_registrado_tambien_suma_para_no_revelar_si_existe(self):
        with datos.base_simulada(cuenta=None) as base, self.registro_seguridad():
            with self.assertRaises(CredencialesInvalidas):
                services.iniciar_sesion(datos.CORREO_NO_REGISTRADO, datos.CONTRASENA_VALIDA)
        self.assertEqual(self.intento_guardado(base).correo, datos.CORREO_NO_REGISTRADO)

    def test_al_quinto_fallo_seguido_se_bloquea(self):
        anteriores = datos.VALORES_PARAMETROS[CLAVE_INTENTOS_INICIO_SESION] - 1
        with datos.base_simulada(cuenta=datos.administrador(), intento=datos.intentos_fallidos(anteriores)) as base, \
                self.registro_seguridad() as log:
            with self.assertRaises(CredencialesInvalidas):
                services.iniciar_sesion(datos.CORREO_GIMNASIO, "otra-contrasena")
        self.assertIsNotNone(self.intento_guardado(base).bloqueado_hasta)
        self.assertRegistro(log, "Correo bloqueado")

    def test_bloqueado_rechaza_aunque_la_contrasena_sea_correcta(self):
        with datos.base_simulada(cuenta=datos.administrador(), intento=datos.correo_bloqueado()) as base, \
                self.registro_seguridad():
            with self.assertRaises(CuentaBloqueada) as contexto:
                services.iniciar_sesion(datos.CORREO_GIMNASIO, datos.CONTRASENA_VALIDA)
        self.assertGreater(int(contexto.exception.cabeceras["Retry-After"]), 0)
        base.guardar_cuenta.assert_not_called()  # no hubo inicio de sesión

    def test_los_fallos_antiguos_no_se_acumulan(self):
        viejo = datos.intentos_fallidos(4, hace_minutos=datos.VALORES_PARAMETROS[CLAVE_BLOQUEO_INICIO_SESION_MINUTOS] + 5)
        with datos.base_simulada(cuenta=datos.administrador(), intento=viejo) as base, self.registro_seguridad():
            with self.assertRaises(CredencialesInvalidas):
                services.iniciar_sesion(datos.CORREO_GIMNASIO, "otra-contrasena")
        intento = self.intento_guardado(base)
        self.assertEqual(intento.fallidos, 1)
        self.assertIsNone(intento.bloqueado_hasta)

    def test_inicio_correcto_borra_los_fallos(self):
        with datos.base_simulada(cuenta=datos.administrador(), intento=datos.intentos_fallidos(3)) as base, \
                self.registro_seguridad():
            services.iniciar_sesion(datos.CORREO_GIMNASIO, datos.CONTRASENA_VALIDA)
        base.borrar_intento.assert_called_once()
        base.guardar_intento.assert_not_called()

    def test_cuenta_inactiva_no_suma_fallos(self):
        with datos.base_simulada(cuenta=datos.administrador_inactivo()) as base, self.registro_seguridad():
            with self.assertRaises(CuentaInactiva):
                services.iniciar_sesion(datos.CORREO_INACTIVO, datos.CONTRASENA_VALIDA)
        base.guardar_intento.assert_not_called()

    def test_el_maximo_de_intentos_lo_fija_el_parametro(self):
        cuenta, intento = datos.administrador(), datos.intentos_fallidos(1)
        with datos.base_simulada(cuenta=cuenta, intento=intento) as base, self.registro_seguridad():
            with mock.patch("cuenta.services.obtener_valor",
                            side_effect={**datos.VALORES_PARAMETROS, CLAVE_INTENTOS_INICIO_SESION: 2}.__getitem__):
                with self.assertRaises(CredencialesInvalidas):
                    services.iniciar_sesion(datos.CORREO_GIMNASIO, "otra-contrasena")
        self.assertIsNotNone(self.intento_guardado(base).bloqueado_hasta)


class ParametrosEnCuentaTests(PruebaServicios):
    def test_la_vigencia_del_codigo_la_fija_el_entorno(self):
        with override_settings(PASSWORD_RESET_TIMEOUT=30 * 60):
            self.assertEqual(services._vigencia_segundos(), 30 * 60)
