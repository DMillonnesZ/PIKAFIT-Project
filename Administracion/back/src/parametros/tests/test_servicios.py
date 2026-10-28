"""
Pruebas unitarias de parametros.services (HU-060).

No usan la base de datos: las consultas a Parametro se reemplazan por dobles de cuenta.tests.datos. Si una prueba
intentara consultar la base, SimpleTestCase la haría fallar.
"""
from typing import cast
from unittest import mock

from django.test import SimpleTestCase
from django.utils import timezone
from rest_framework.exceptions import ValidationError

from cuenta.tests import datos as datos_cuenta
from bitacora.models import TipoEvento
from parametros import services
from parametros.catalogo import (
    CATALOGO,
    CATALOGO_POR_CLAVE,
    CLAVE_ACTIVACION_CODIGO_HORAS,
    CLAVE_ARCHIVO_TAMANO_MAXIMO_MB,
    CLAVE_BLOQUEO_INICIO_SESION_MINUTOS,
    CLAVE_DIAS_AVISO_VENCIMIENTO,
    CLAVE_INTENTOS_INICIO_SESION,
    CLAVE_MAXIMO_CLINICAS,
    CLAVE_PASE_MEDICO_MINUTOS,
    CLAVE_RADIO_CLINICAS_KM,
    CLAVE_RESULTADOS_MEDICOS_DIAS,
    CLAVE_RPE_DESCARGA,
    CLAVE_RPE_SESIONES_MINIMAS,
    CLAVE_RPE_SOBRECARGA,
    CLAVE_SOCIO_INACTIVO_DIAS,
    CLAVE_UMBRAL_FATIGA,
    CLAVE_UMBRAL_SUENO_HORAS,
)
from parametros.excepciones import ParametroNoEncontrado
from parametros.models import Parametro

CLAVES_HU_060 = {
    CLAVE_INTENTOS_INICIO_SESION,
    CLAVE_BLOQUEO_INICIO_SESION_MINUTOS,
    CLAVE_DIAS_AVISO_VENCIMIENTO,
    CLAVE_PASE_MEDICO_MINUTOS,
    CLAVE_RESULTADOS_MEDICOS_DIAS,
    CLAVE_SOCIO_INACTIVO_DIAS,
    CLAVE_RADIO_CLINICAS_KM,
    CLAVE_MAXIMO_CLINICAS,
    CLAVE_ACTIVACION_CODIGO_HORAS,
    # CA-060.1: tamaño máximo de archivos y umbrales de fatiga, sueño y RPE
    CLAVE_ARCHIVO_TAMANO_MAXIMO_MB,
    CLAVE_UMBRAL_FATIGA,
    CLAVE_UMBRAL_SUENO_HORAS,
    CLAVE_RPE_SOBRECARGA,
    CLAVE_RPE_DESCARGA,
    CLAVE_RPE_SESIONES_MINIMAS,
}


def sin_documento():
    """La consulta no encuentra el parámetro: rige el valor por defecto."""
    return mock.patch.object(Parametro.objects, "filter", return_value=datos_cuenta.ConsultaSimulada(None))


def mensaje_valor(contexto) -> str:
    """Primer mensaje del campo "valor" de un ValidationError capturado con assertRaises."""
    detalle = cast(dict, contexto.exception.detail)  # DRF declara detail como lista, dict o texto
    return str(detalle["valor"][0])


def con_documento(clave, valor):
    """La consulta encuentra un valor guardado por el administrador."""
    guardado = Parametro(clave=clave, valor=valor, fecha_actualizacion=timezone.now(), actualizado_por="CUENTA01")
    return mock.patch.object(Parametro.objects, "filter", return_value=datos_cuenta.ConsultaSimulada(guardado))


class CatalogoTests(SimpleTestCase):
    def test_incluye_todos_los_parametros_de_la_hu_060(self):
        self.assertEqual(set(CATALOGO_POR_CLAVE), CLAVES_HU_060)

    def test_las_claves_no_se_repiten(self):
        self.assertEqual(len(CATALOGO_POR_CLAVE), len(CATALOGO))

    def test_cada_valor_por_defecto_esta_dentro_de_su_rango(self):
        for definicion in CATALOGO:
            with self.subTest(clave=definicion.clave):
                self.assertLessEqual(definicion.minimo, definicion.por_defecto)
                self.assertLessEqual(definicion.por_defecto, definicion.maximo)


class ObtenerValorTests(SimpleTestCase):
    def test_sin_valor_guardado_rige_el_por_defecto(self):
        with sin_documento():
            self.assertEqual(services.obtener_valor(CLAVE_INTENTOS_INICIO_SESION), 5)

    def test_con_valor_guardado_rige_el_guardado(self):
        with con_documento(CLAVE_INTENTOS_INICIO_SESION, 4):
            self.assertEqual(services.obtener_valor(CLAVE_INTENTOS_INICIO_SESION), 4)

    def test_clave_desconocida_no_consulta_la_base(self):
        with self.assertRaises(ParametroNoEncontrado):
            services.obtener_valor("no_existe")


class ActualizarParametroTests(SimpleTestCase):
    def test_valor_fuera_de_rango_no_se_guarda(self):
        with (
            mock.patch.object(Parametro.objects, "update_or_create") as guardar,
            self.assertRaises(ValidationError) as error,
        ):
            services.actualizar_parametro(CLAVE_INTENTOS_INICIO_SESION, 99, datos_cuenta.administrador())
        guardar.assert_not_called()
        self.assertTrue(mensaje_valor(error))

    def test_guarda_el_valor_y_quien_lo_cambio_y_lo_deja_en_la_bitacora(self):
        cuenta = datos_cuenta.administrador()
        guardado = Parametro(clave=CLAVE_PASE_MEDICO_MINUTOS, valor=30, fecha_actualizacion=timezone.now(),
                             actualizado_por=cuenta.codigo)
        with (
            sin_documento(),
            mock.patch.object(Parametro.objects, "update_or_create", return_value=(guardado, True)) as guardar,
            mock.patch("parametros.services.bitacora.registrar") as registrar,
            self.assertLogs("parametros", level="INFO") as log,
        ):
            resultado = services.actualizar_parametro(CLAVE_PASE_MEDICO_MINUTOS, 30, cuenta)

        defaults = guardar.call_args.kwargs["defaults"]
        self.assertEqual(defaults["valor"], 30)
        self.assertEqual(defaults["actualizado_por"], cuenta.codigo)
        self.assertEqual(resultado["valor"], 30)
        # valor anterior: el de por defecto (15), porque no había documento
        registrar.assert_called_once_with(TipoEvento.CAMBIO_PARAMETRO, cuenta, CLAVE_PASE_MEDICO_MINUTOS, 15, 30)
        self.assertIn(CLAVE_PASE_MEDICO_MINUTOS, log.output[0])

    def test_si_la_bitacora_falla_se_devuelve_el_valor_anterior(self):
        cuenta = datos_cuenta.administrador()
        guardado = mock.Mock(spec=Parametro)
        with (
            sin_documento(),
            mock.patch.object(Parametro.objects, "update_or_create", return_value=(guardado, True)),
            mock.patch("parametros.services.bitacora.registrar", side_effect=RuntimeError("sin base")),
            self.assertLogs("parametros", level="ERROR"),
            self.assertRaises(RuntimeError),
        ):
            services.actualizar_parametro(CLAVE_PASE_MEDICO_MINUTOS, 30, cuenta)
        guardado.delete.assert_called_once()  # no había valor guardado: se borra el nuevo y rige el por defecto

    def test_el_rechazo_por_rango_indica_el_rango(self):
        with self.assertRaises(ValidationError) as error:
            services.actualizar_parametro(CLAVE_INTENTOS_INICIO_SESION, 0, datos_cuenta.administrador())
        self.assertIn("entre 3 y 10 intentos", mensaje_valor(error))

    def test_rpe_de_sobrecarga_igual_o_mayor_al_de_descarga_no_se_guarda(self):
        # Por defecto: sobrecarga 6 y descarga 9
        with (
            sin_documento(),
            mock.patch.object(Parametro.objects, "update_or_create") as guardar,
            self.assertRaises(ValidationError) as error,
        ):
            services.actualizar_parametro(CLAVE_RPE_SOBRECARGA, 9, datos_cuenta.administrador())
        guardar.assert_not_called()
        self.assertIn("menor", mensaje_valor(error))

    def test_rpe_de_descarga_igual_o_menor_al_de_sobrecarga_no_se_guarda(self):
        with (
            sin_documento(),
            mock.patch.object(Parametro.objects, "update_or_create") as guardar,
            self.assertRaises(ValidationError) as error,
        ):
            services.actualizar_parametro(CLAVE_RPE_DESCARGA, 6, datos_cuenta.administrador())
        guardar.assert_not_called()
        self.assertIn("mayor", mensaje_valor(error))

    def test_clave_desconocida_no_se_guarda(self):
        with (
            mock.patch.object(Parametro.objects, "update_or_create") as guardar,
            self.assertRaises(ParametroNoEncontrado),
        ):
            services.actualizar_parametro("no_existe", 1, datos_cuenta.administrador())
        guardar.assert_not_called()
