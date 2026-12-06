"""Pestaña Asistencias de Reportes: números, gráficas, detalle por socio, filtros y archivo."""
from datetime import datetime, time, timedelta

from django.utils import timezone

from asistencias.persistencia.models import Asistencia
from sedes.persistencia.models import Sede
from socios.persistencia.models import Socio

from reportes.tests.test_api import URL_DESCARGAS, URL_REPORTES, PruebaReportesApi

URL = f"{URL_REPORTES}/asistencias"


class AsistenciasReporteTests(PruebaReportesApi):
    def setUp(self):
        super().setUp()  # dos socios: Carlos (mensual) y Lucía (anual), en Miraflores
        self.carlos = Socio.objects.get(dni="45678912")
        self.lucia = Socio.objects.get(dni="11223344")
        self.sede_pk = Sede.objects.get().pk

    def vino(self, socio, dias_atras=0, hora=7, sede_id=None):
        dia = self.hoy - timedelta(days=dias_atras)
        Asistencia.objects.create(
            socio_id=socio.pk, sede_id=sede_id or self.sede_pk, dia=dia,
            fecha=timezone.make_aware(datetime.combine(dia, time(hora, 15))), plan_id=socio.plan_id,
            plan_nombre=socio.plan_nombre, registrada_por="x", registrada_por_nombre="Lector")

    def test_tarjetas_graficas_y_detalle(self):
        for atras in (0, 1, 2):
            self.vino(self.carlos, atras, hora=7)
        self.vino(self.lucia, 0, hora=19)
        datos = self.get(f"{URL}?rango=7_dias").json()
        tarjetas = {t["etiqueta"]: t for t in datos["tarjetas"]}
        self.assertEqual(tarjetas["Asistencias totales"]["valor"], 4)
        self.assertEqual(tarjetas["Socios con asistencia"]["valor"], 2)
        self.assertEqual(tarjetas["Promedio por socio"]["texto"], "2.0")
        self.assertEqual(tarjetas["Tasa de asistencia"]["texto"], "100%")  # los dos con membresía vinieron
        self.assertEqual(sum(datos["evolucion_asistencias"]["asistencias"]), 4)
        self.assertEqual(sum(d["total"] for d in datos["por_dia_semana"]), 4)
        mapa = datos["mapa_horario"]
        self.assertEqual(sum(fila[self.hoy.weekday()] for fila in mapa["valores"]), 2)
        self.assertEqual(sum(mapa["valores"][0]), 3)  # 7:15 → antes de las 9
        self.assertEqual(sum(mapa["valores"][4]), 1)  # 19:15 → desde las 18
        self.assertEqual({p["plan"]: p["total"] for p in datos["asistencias_por_plan"]},
                         {"Plan Mensual": 3, "Anual": 1})
        detalle = datos["detalle_asistencias"]
        self.assertEqual(detalle["total"], 2)
        primero = detalle["filas"][0]
        self.assertEqual((primero["socio"], primero["asistencias"]), ("Carlos Ramírez Soto", 3))
        self.assertTrue(primero["identificador"].endswith(self.carlos.codigo))  # el ojo abre su ficha
        self.assertGreater(primero["tasa"], 0)
        self.assertEqual(datos["asistencias_por_sede"], [{"nombre": "PikaFit Miraflores", "total": 4}])

    def test_filtros_de_plan_y_estado(self):
        self.vino(self.carlos)
        self.vino(self.lucia)
        plan = f"{URL}?rango=7_dias&plan={self.anual['identificador']}"
        self.assertEqual(self.get(plan).json()["tarjetas"][0]["valor"], 1)
        self.vencer({"identificador": self.carlos.identificador})
        vencidos = self.get(f"{URL}?rango=7_dias&estado=vencida").json()
        self.assertEqual([f["socio"] for f in vencidos["detalle_asistencias"]["filas"]], ["Carlos Ramírez Soto"])
        self.assertEqual(self.get(f"{URL}?estado=otro").status_code, 400)
        # Varios estados a la vez
        varios = self.get(f"{URL}?rango=7_dias&estado=vencida,vigente").json()
        self.assertEqual(len(varios["detalle_asistencias"]["filas"]), 2)

    def test_el_admin_de_sede_ve_solo_su_sede(self):
        surco = self.crear(nombre="PikaFit Surco")
        surco_pk = Sede.objects.get(nombre="PikaFit Surco").pk
        self.vino(self.carlos)
        self.vino(self.lucia, sede_id=surco_pk)
        self.entrar(self.admin_de(surco))
        self.assertIn("asistencias", [t["valor"] for t in self.get(f"{URL_REPORTES}/opciones").json()["tipos"]])
        datos = self.get(URL).json()
        self.assertEqual(datos["tarjetas"][0]["valor"], 1)
        self.assertNotIn("asistencias_por_sede", datos)  # una sola sede: no hay comparación por sede

    def test_descarga_en_excel_y_pdf(self):
        self.vino(self.carlos)
        for formato in ("xlsx", "pdf"):
            respuesta = self.post(URL_DESCARGAS, {"tipo": "asistencias", "formato": formato, "rango": "30_dias",
                                                  "estado": "vigente"})
            self.assertEqual(respuesta.status_code, 201, respuesta.content)
            self.assertEqual(respuesta.json()["nombre"], "Reporte de asistencias")
