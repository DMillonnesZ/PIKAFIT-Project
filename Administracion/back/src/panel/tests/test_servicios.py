"""Pruebas del resumen de Inicio del gimnasio: actividad reciente desde la bitácora y bloques pendientes."""
from datetime import timedelta

from django.test import TestCase
from django.utils import timezone

from bitacora.models import RegistroBitacora, TipoEvento
from panel import services
from parametros.catalogo import CLAVE_INTENTOS_INICIO_SESION


def cambio(afectado=CLAVE_INTENTOS_INICIO_SESION, anterior="5", nuevo="3", hace_minutos=0):
    """Guarda un cambio de parámetro con fecha fija, para que el orden no dependa del reloj."""
    registro = RegistroBitacora(
        fecha=timezone.now() - timedelta(minutes=hace_minutos),
        tipo=TipoEvento.CAMBIO_PARAMETRO,
        realizado_por="abc123",
        realizado_por_nombre="Ana María Torres Ríos",
        afectado=afectado,
        valor_anterior=anterior,
        valor_nuevo=nuevo,
    )
    registro.save()
    return registro


class ActividadRecienteTests(TestCase):
    def test_describe_el_cambio_con_el_nombre_y_la_unidad_del_parametro(self):
        cambio()
        actividad = services.actividad_reciente()
        self.assertEqual(actividad[0]["accion"], "Cambió «Intentos de inicio de sesión» de 5 a 3 intentos")
        self.assertEqual(actividad[0]["responsable"], "Ana María Torres Ríos")

    def test_un_parametro_que_ya_no_existe_se_muestra_con_su_clave(self):
        cambio(afectado="parametro_retirado")
        self.assertEqual(services.actividad_reciente()[0]["accion"], "Cambió «parametro_retirado» de 5 a 3")

    def test_muestra_solo_los_ultimos_del_mas_nuevo_al_mas_antiguo(self):
        for minutos in range(services.LIMITE_ACTIVIDAD + 2):
            cambio(nuevo=str(minutos), hace_minutos=minutos)

        actividad = services.actividad_reciente()

        self.assertEqual(len(actividad), services.LIMITE_ACTIVIDAD)
        self.assertTrue(actividad[0]["accion"].startswith("Cambió «Intentos de inicio de sesión» de 5 a 0"))
        fechas = [evento["fecha"] for evento in actividad]
        self.assertEqual(fechas, sorted(fechas, reverse=True))

    def test_sin_eventos_la_lista_esta_vacia(self):
        self.assertEqual(services.actividad_reciente(), [])


class ResumenTests(TestCase):
    def test_los_bloques_sin_modulo_llegan_vacios(self):
        datos = services.resumen()
        self.assertEqual(set(datos), {"actividad_reciente", *services.BLOQUES_PENDIENTES})
        for bloque in services.BLOQUES_PENDIENTES:
            self.assertIsNone(datos[bloque])
