"""Pruebas del resumen de Inicio del gimnasio: actividad reciente desde la bitácora y bloques pendientes."""
from datetime import timedelta

from django.test import TestCase
from django.utils import timezone

from bitacora.persistencia.models import RegistroBitacora, TipoEvento
from cuenta.dominio.roles import Rol
from cuenta.tests import datos as datos_cuenta
from panel.aplicacion import services
from sedes.persistencia.models import Sede


def cambio(afectado="intentos_inicio_sesion", anterior="5", nuevo="3", hace_minutos=0,
           tipo=TipoEvento.CAMBIO_PARAMETRO):
    """Guarda un evento (por defecto, un cambio de parámetro) con fecha fija, para que el orden no dependa del reloj."""
    registro = RegistroBitacora(
        fecha=timezone.now() - timedelta(minutes=hace_minutos),
        tipo=tipo,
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

    def test_una_clave_desconocida_se_muestra_tal_cual(self):
        cambio(afectado="parametro_retirado")
        self.assertEqual(services.actividad_reciente()[0]["accion"], "Cambió «parametro_retirado» de 5 a 3")

    def test_un_parametro_retirado_conserva_su_nombre(self):
        """El bloqueo de acceso ya no se configura en el panel, pero sus cambios antiguos se siguen leyendo bien."""
        cambio(afectado="bloqueo_inicio_sesion_minutos", anterior="15", nuevo="30")
        self.assertEqual(services.actividad_reciente()[0]["accion"],
                         "Cambió «Duración del bloqueo de acceso» de 15 a 30 minutos")

    def test_muestra_solo_los_ultimos_del_mas_nuevo_al_mas_antiguo(self):
        for minutos in range(services.LIMITE_ACTIVIDAD + 2):
            cambio(nuevo=str(minutos), hace_minutos=minutos)

        actividad = services.actividad_reciente()

        self.assertEqual(len(actividad), services.LIMITE_ACTIVIDAD)
        self.assertTrue(actividad[0]["accion"].startswith("Cambió «Intentos de inicio de sesión» de 5 a 0"))
        fechas = [evento["fecha"] for evento in actividad]
        self.assertEqual(fechas, sorted(fechas, reverse=True))

    def test_los_eventos_del_personal_muestran_el_nombre_de_la_cuenta(self):
        afectada = datos_cuenta.guardar(datos_cuenta.administrador(correo="laura@pikafit.pe", nombres="Laura",
                                                                   apellidos="Martínez"))
        cambio(afectada.codigo, "Jefe de sede", "Gerente general", tipo=TipoEvento.CAMBIO_ROL)
        # Los registros anteriores guardaban el valor del rol: se muestra su nombre
        cambio(afectada.codigo, "", Rol.ADMINISTRADOR_GIMNASIO, hace_minutos=1, tipo=TipoEvento.ALTA_PERSONAL)

        acciones = [evento["accion"] for evento in services.actividad_reciente()]

        self.assertEqual(acciones, [
            "Cambió el cargo de Laura Martínez de Jefe de sede a Gerente general",
            "Registró a Laura Martínez como Personal del gimnasio",
        ])

    def test_describe_los_eventos_de_sedes_con_el_nombre_actual(self):
        sede = Sede.objects.create(nombre="Surco", direccion="Av. 1", departamento="Lima", provincia="Lima",
                                   distrito="Surco", telefono="987654321", hora_apertura="06:00",
                                   hora_cierre="22:00")
        cambio(afectado=sede.codigo, anterior="", nuevo="Surco", tipo=TipoEvento.ALTA_SEDE, hace_minutos=1)
        cambio(afectado=sede.codigo, anterior="Surco", nuevo="Surco", tipo=TipoEvento.CAMBIO_SEDE_PRINCIPAL)
        acciones = [evento["accion"] for evento in services.actividad_reciente()]
        self.assertEqual(acciones, ["Marcó la sede Surco como principal", "Registró la sede Surco"])

    def test_sin_eventos_la_lista_esta_vacia(self):
        self.assertEqual(services.actividad_reciente(), [])


class ResumenTests(TestCase):
    def test_trae_todos_los_bloques(self):
        datos = services.resumen()
        self.assertEqual(set(datos), {
            "actividad_reciente", "estadisticas", "socios", "membresias_activas", "evolucion_membresias",
            "estado_membresias", "proximos_vencimientos", "maquinas", "comunicados",
        })
        self.assertEqual(datos["comunicados"], [])

    def test_las_estadisticas_cuentan_las_sedes_activas(self):
        Sede.objects.create(nombre="Centro", direccion="Av. 1", departamento="Lima", provincia="Lima",
                            distrito="Lima", telefono="987654321", hora_apertura="06:00", hora_cierre="22:00")
        Sede.objects.create(nombre="Norte", direccion="Av. 2", departamento="Lima", provincia="Lima",
                            distrito="Comas", telefono="987654321", hora_apertura="06:00", hora_cierre="22:00",
                            activa=False)
        estadisticas = services.resumen()["estadisticas"]
        self.assertEqual(estadisticas["sedes_activas"], 1)
        self.assertEqual(estadisticas["planes_activos"], 0)
        self.assertEqual(estadisticas["maquinas_mantenimiento"], 0)

    def test_el_admin_de_sede_no_recibe_la_actividad(self):
        self.assertEqual(services.resumen(general=False)["actividad_reciente"], [])
