"""
Pruebas de integración de reportes: rangos de fechas, datos de cada pestaña, alcance por sede, descargas en Excel y
PDF con su copia, la lista de reportes recientes y la bitácora.
"""
import logging
from datetime import timedelta
from io import BytesIO
from unittest import mock

from bson import ObjectId
from django.test import SimpleTestCase
from openpyxl import load_workbook

from bitacora.persistencia.models import RegistroBitacora, TipoEvento
from core.identificadores import extraer_codigo
from cuenta.dominio.roles import Rol
from panel.aplicacion import services as panel
from reportes.dominio import rango as rangos
from reportes.persistencia.models import ReporteGenerado
from socios.tests.test_api import PruebaSociosApi

URL_REPORTES = "/api/v1/reportes"
URL_DESCARGAS = f"{URL_REPORTES}/descargas"


class PruebaReportesApi(PruebaSociosApi):
    @classmethod
    def setUpClass(cls):
        super().setUpClass()
        cls.enterClassContext(mock.patch.object(logging.getLogger("reportes"), "disabled", True))

    def setUp(self):
        super().setUp()
        self.crear_socio()
        self.crear_socio(nombres="Lucía", dni="11223344", correo="lucia@gmail.com", plan=self.anual["identificador"])

    def descargar(self, **datos):
        respuesta = self.post(URL_DESCARGAS, {"tipo": "ventas", "formato": "xlsx", "rango": "30_dias", **datos})
        self.assertEqual(respuesta.status_code, 201, respuesta.content)
        return respuesta.json()


class RangoTests(PruebaReportesApi):
    def test_atajos_y_tramos(self):
        hoy = self.hoy
        treinta = rangos.resolver("30_dias")
        self.assertEqual((treinta.desde, treinta.hasta, treinta.dias), (hoy - timedelta(days=29), hoy, 30))
        self.assertEqual(treinta.anterior.hasta, hoy - timedelta(days=30))
        self.assertEqual(len(rangos.tramos(treinta)), 30)  # por día
        self.assertLessEqual(len(rangos.tramos(rangos.resolver("90_dias"))), 14)  # por semana
        anio = rangos.Rango(hoy - timedelta(days=364), hoy)
        self.assertIn(len(rangos.tramos(anio)), (12, 13))  # por mes

    def test_personalizado_valida(self):
        url = f"{URL_REPORTES}/ventas?rango=personalizado"
        self.assertIn("desde", self.get(url).json()["errors"])
        manana = (self.hoy + timedelta(days=1)).isoformat()
        self.assertIn("hasta", self.get(f"{url}&desde={self.hoy.isoformat()}&hasta={manana}").json()["errors"])
        al_reves = f"{url}&desde={self.hoy.isoformat()}&hasta={(self.hoy - timedelta(days=3)).isoformat()}"
        self.assertIn("desde", self.get(al_reves).json()["errors"])
        bien = self.get(f"{url}&desde={(self.hoy - timedelta(days=3)).isoformat()}&hasta={self.hoy.isoformat()}")
        self.assertEqual(bien.status_code, 200, bien.content)


class DatosTests(PruebaReportesApi):
    def test_resumen_y_ventas(self):
        resumen = self.get(f"{URL_REPORTES}/resumen").json()
        tarjetas = {t["etiqueta"]: t for t in resumen["tarjetas"]}
        self.assertEqual(tarjetas["Socios activos"]["valor"], 2)
        self.assertEqual(tarjetas["Membresías vendidas"]["valor"], 2)
        self.assertEqual(tarjetas["Ingresos"]["texto"], "S/ 1,120.00")
        self.assertEqual(sum(resumen["evolucion"]["socios_nuevos"]), 2)
        self.assertEqual({p["plan"] for p in resumen["planes"]}, {"Plan Mensual", "Anual"})
        self.assertEqual(resumen["por_sede"], [{"sede": "PikaFit Miraflores", "total": 2}])
        ventas = self.get(f"{URL_REPORTES}/ventas").json()
        self.assertEqual(ventas["tabla"]["total"], 2)
        self.assertEqual(ventas["tabla"]["filas"][0][5], "S/ 1,000.00")  # la más reciente: anual
        self.assertEqual(ventas["por_plan"][0]["nombre"], "Anual")

    def test_socios_actividad_personal_instalaciones(self):
        socios = self.get(f"{URL_REPORTES}/socios?por_pagina=10").json()
        self.assertEqual(socios["tabla"]["total"], 2)
        self.assertEqual(socios["tabla"]["columnas"][0]["titulo"], "Socio")
        actividad = self.get(f"{URL_REPORTES}/actividad").json()
        self.assertGreater(actividad["tabla"]["total"], 0)
        self.assertIn("Socios", [m["nombre"] for m in actividad["por_modulo"]])
        personal = self.get(f"{URL_REPORTES}/personal").json()
        self.assertGreaterEqual(personal["tabla"]["total"], 1)
        instalaciones = self.get(f"{URL_REPORTES}/instalaciones").json()
        self.assertEqual(instalaciones["rango"]["texto"], "Estado actual")
        self.assertEqual(instalaciones["tablas"][0]["filas"][0][0], "PikaFit Miraflores")

    def test_admin_de_sede(self):
        surco = self.crear(nombre="PikaFit Surco")
        self.entrar(self.admin_de(surco))
        resumen = self.get(f"{URL_REPORTES}/resumen").json()
        self.assertEqual({t["etiqueta"]: t["valor"] for t in resumen["tarjetas"]}["Socios activos"], 0)
        self.assertEqual(self.get(f"{URL_REPORTES}/actividad").status_code, 403)
        self.assertEqual(self.get(f"{URL_REPORTES}/personal").status_code, 403)
        tipos = [t["valor"] for t in self.get(f"{URL_REPORTES}/opciones").json()["tipos"]]
        self.assertNotIn("actividad", tipos)
        self.assertEqual(self.get(f"{URL_REPORTES}/otro").status_code, 404)


class DescargaTests(PruebaReportesApi):
    def test_excel_con_copia_y_bitacora(self):
        reporte = self.descargar()
        self.assertEqual((reporte["nombre"], reporte["formato_texto"]), ("Reporte de ventas", "Excel"))
        archivo = self.cliente.get(f"{URL_DESCARGAS}/{reporte['identificador']}/archivo")
        self.assertEqual(archivo.status_code, 200)
        self.assertIn("attachment", archivo["Content-Disposition"])
        libro = load_workbook(BytesIO(b"".join(archivo.streaming_content)))
        self.assertEqual(libro.sheetnames[:2], ["Resumen", "Membresías vendidas"])
        hoja = libro["Membresías vendidas"]
        self.assertEqual(hoja["F1"].value, "Precio")
        self.assertEqual(hoja["F2"].value, 1000)  # número de verdad, no texto
        evento = RegistroBitacora.objects.get(tipo=TipoEvento.DESCARGA_REPORTE)
        self.assertEqual(evento.valor_nuevo, "reporte de ventas (Excel)")
        acciones = [e["accion"] for e in panel.resumen()["actividad_reciente"]]
        self.assertIn("Descargó el reporte de ventas (Excel)", acciones)

    def test_el_excel_y_el_pdf_llevan_las_graficas(self):
        reporte = self.descargar(tipo="resumen")
        archivo = self.cliente.get(f"{URL_DESCARGAS}/{reporte['identificador']}/archivo")
        libro = load_workbook(BytesIO(b"".join(archivo.streaming_content)))
        # Cada tabla con datos lleva su gráfica nativa de Excel (lee las celdas de la hoja)
        graficas = {hoja: len(libro[hoja]._charts) for hoja in libro.sheetnames}
        self.assertEqual((graficas["Evolución"], graficas["Planes vendidos"], graficas["Socios activos por sede"]),
                         (1, 1, 1))
        self.assertEqual(graficas["Resumen"], 0)

        from reportes.aplicacion.documento import BARRAS, Columna, Documento, Grafica, Tabla, a_pdf
        con = Documento("Prueba", [("Rango", "Hoy")], tablas=[
            Tabla("Por sede", [Columna("Sede"), Columna("Socios", "numero")], [["A", 3], ["B", 1]],
                  Grafica(BARRAS, [1]))])
        sin = Documento("Prueba", [("Rango", "Hoy")], tablas=[
            Tabla("Por sede", [Columna("Sede"), Columna("Socios", "numero")], [["A", 3], ["B", 1]])])
        self.assertGreater(len(a_pdf(con)), len(a_pdf(sin)))  # la gráfica va dibujada en el PDF

    def test_pdf_de_cada_reporte(self):
        for tipo in ("resumen", "socios", "ventas", "actividad", "personal", "instalaciones", "asistencias"):
            reporte = self.descargar(tipo=tipo, formato="pdf")
            archivo = self.cliente.get(f"{URL_DESCARGAS}/{reporte['identificador']}/archivo")
            self.assertTrue(b"".join(archivo.streaming_content).startswith(b"%PDF"), tipo)
        recientes = self.get(f"{URL_DESCARGAS}?por_pagina=5").json()
        self.assertEqual((recientes["total"], len(recientes["resultados"])), (7, 5))
        self.assertEqual(recientes["resultados"][1]["rango_texto"], "Estado del día")  # instalaciones

    def test_alcance_de_las_descargas(self):
        general = self.descargar()
        surco = self.crear(nombre="PikaFit Surco")
        self.entrar(self.admin_de(surco))
        self.assertEqual(self.get(URL_DESCARGAS).json()["total"], 0)
        self.assertEqual(self.cliente.get(f"{URL_DESCARGAS}/{general['identificador']}/archivo").status_code, 404)
        propio = self.descargar(sede="")
        self.assertEqual(propio["sede"], "PikaFit Surco")
        self.assertEqual(self.post(URL_DESCARGAS, {"tipo": "personal", "formato": "pdf"}).status_code, 403)
        self.assertEqual(ReporteGenerado.objects.count(), 2)
        self.cliente.credentials()
        self.assertEqual(self.cliente.get(f"{URL_DESCARGAS}/{propio['identificador']}/archivo").status_code, 401)


class IntegridadTests(PruebaReportesApi):
    def test_personal_muestra_la_asignacion_real(self):
        from cuenta.tests import datos as cuentas

        huerfana = cuentas.guardar(cuentas.administrador_clinica(clinica_id=ObjectId()))  # su clínica no existe
        recepcionista = cuentas.guardar(cuentas.administrador(correo="recepcion@vida.pe", dni="77889900",
                                                              rol=Rol.RECEPCIONISTA_CLINICA,
                                                              clinica_id=cuentas.CLINICA_ID))
        personal = self.get(f"{URL_REPORTES}/personal").json()
        filas = {fila[1]: fila for fila in personal["tabla"]["filas"]}
        self.assertEqual(filas[huerfana.correo][2:4], ["Jefe de clínica", "Sin clínica"])
        self.assertEqual(filas[self.cuenta.correo][2:4], ["Gerente general", "Todas las sedes"])
        self.assertNotIn(recepcionista.correo, filas)  # los gestiona cada clínica
        estados = {e["nombre"] for e in personal["por_estado"]}
        self.assertEqual(estados, {"Activa", "Pendiente de activar", "Desactivada"})

    def test_corrige_cuentas_sin_clinica(self):
        from importlib import import_module

        from django.apps import apps

        from cuenta.persistencia.models import Administrador
        from cuenta.tests import datos as cuentas

        huerfana = cuentas.guardar(cuentas.administrador_clinica(clinica_id=ObjectId()))  # su clínica no existe
        import_module("cuenta.migrations.0008_personal_sin_clinica").desactivar_sin_clinica(apps, None)
        self.assertFalse(Administrador.objects.get(pk=huerfana.pk).activo)
        self.assertTrue(Administrador.objects.get(pk=self.cuenta.pk).activo)

    def test_cada_socio_cuenta_una_vez_y_estados(self):
        resumen = self.get(f"{URL_REPORTES}/resumen").json()
        activos = {t["etiqueta"]: t["valor"] for t in resumen["tarjetas"]}["Socios activos"]
        self.assertEqual(sum(s["total"] for s in resumen["por_sede"]), activos)
        estados = {e["estado"]: e["total"] for e in resumen["estado_membresias"]}
        self.assertEqual(estados["Vigentes"] + estados["Por vencer"], activos)
        socios = self.get(f"{URL_REPORTES}/socios").json()
        self.assertEqual(socios["estado_membresias"], resumen["estado_membresias"])
        actividad = self.get(f"{URL_REPORTES}/actividad").json()
        self.assertEqual(sum(p["total"] for p in actividad["por_persona"]), actividad["tabla"]["total"])
        instalaciones = self.get(f"{URL_REPORTES}/instalaciones").json()
        self.assertEqual(instalaciones["socios_por_sede"][0], {"nombre": "PikaFit Miraflores", "total": 2})


class FiltrosActividadTests(PruebaReportesApi):
    """La bitácora con filtros (HU-008): módulo, acción, quién la hizo y el historial completo de un registro."""

    def filas(self, consulta=""):
        respuesta = self.get(f"{URL_REPORTES}/actividad{consulta}")
        self.assertEqual(respuesta.status_code, 200, respuesta.content)
        return respuesta.json()

    def test_las_opciones_traen_los_modulos_con_sus_acciones(self):
        modulos = {m["valor"]: m for m in self.get(f"{URL_REPORTES}/opciones").json()["modulos"]}
        self.assertEqual(list(modulos)[:3], ["socios", "planes", "personal"])
        self.assertIn({"valor": "alta_plan", "texto": "Creó un plan"}, modulos["planes"]["acciones"])
        self.assertIn({"valor": "alta_socio", "texto": "Registró un socio"}, modulos["socios"]["acciones"])
        self.assertIn("asignacion_sede", [a["valor"] for a in modulos["personal"]["acciones"]])

    def test_filtra_por_modulo_accion_y_responsable(self):
        todos = self.filas()
        solo_planes = self.filas("?modulo=planes")
        self.assertTrue(solo_planes["tabla"]["total"])
        self.assertEqual({fila[3] for fila in solo_planes["tabla"]["filas"]}, {"Planes"})
        self.assertLess(solo_planes["tabla"]["total"], todos["tabla"]["total"])
        altas = self.filas("?modulo=planes&accion=alta_plan")
        self.assertTrue(all(fila[2].startswith("Creó el plan") for fila in altas["tabla"]["filas"]))
        self.assertEqual(self.filas("?modulo=socios&accion=alta_plan")["tabla"]["total"], 0)  # no es de ese módulo
        responsable = todos["responsables"][0]
        suyas = self.filas(f"?responsable={responsable['valor']}")
        self.assertEqual({fila[1] for fila in suyas["tabla"]["filas"]}, {responsable["texto"]})
        self.assertEqual(self.filas("?responsable=zzzzzz")["tabla"]["total"], 0)

    def test_valida_los_filtros(self):
        respuesta = self.get(f"{URL_REPORTES}/actividad?modulo=cocina&accion=otra")
        self.assertEqual(respuesta.status_code, 400)
        self.assertEqual(set(respuesta.json()["errors"]), {"modulo", "accion"})

    def test_el_registro_inexistente_no_trae_nada(self):
        datos = self.filas("?registro=no-existe")
        self.assertEqual((datos["tabla"]["total"], datos["registro"]["nombre"]), (0, ""))

    def test_un_plan_cargado_con_la_semilla_muestra_su_alta_y_sus_ventas(self):
        plan = self.anual["identificador"]
        RegistroBitacora.objects.filter(afectado=extraer_codigo(plan)).delete()  # como los cargados con la semilla
        datos = self.filas(f"?registro={plan}")
        self.assertEqual(datos["registro"], {"identificador": plan, "nombre": self.anual["nombre"], "cambios": 2})
        acciones = [fila[2] for fila in datos["tabla"]["filas"]]
        self.assertTrue(acciones[0].startswith("Vendió el plan a Lucía"), acciones)  # la más reciente primero
        self.assertIn("(DNI 11223344) por S/ ", acciones[0])
        self.assertEqual(acciones[1], f"Se creó el plan {self.anual['nombre']}")
        self.assertEqual(datos["tabla"]["filas"][0][1], self.cuenta.nombre_completo)  # quien la registró
        # Con una acción concreta de la bitácora no aparecen; con su responsable sí
        self.assertEqual(self.filas(f"?registro={plan}&modulo=planes&accion=alta_plan")["tabla"]["total"], 0)
        self.assertEqual(self.filas(f"?registro={plan}&responsable={self.cuenta.codigo}")["tabla"]["total"], 1)

    def test_una_clinica_muestra_las_atenciones_que_registro(self):
        from django.db import connection
        from django.utils import timezone

        from clinicas.persistencia.models import Clinica
        from socios.persistencia.models import Socio

        clinica = Clinica.objects.create(
            nombre="Clínica Vida", ruc="20100047218", direccion="Av. Arequipa 100", departamento="Lima",
            provincia="Lima", distrito="Lince", telefono="014445555",
            fecha_creacion=timezone.now() - timedelta(days=30))
        socio = Socio.objects.get(dni="11223344")
        atendida = (timezone.now() - timedelta(days=1)).replace(tzinfo=None)  # el back del socio la guarda sin zona
        connection.database["atenciones_clinica"].insert_one({
            "codigo": "atencion0000001", "socio_id": socio.pk, "clinica_id": clinica.pk, "estado": "atendida",
            "creada_en": atendida, "atendida_en": atendida,
            "qr": {"generado_por": "recepcion0001", "generado_por_nombre": "Valeria Campos"}})
        datos = self.filas(f"?registro={clinica.identificador}")
        self.assertEqual([fila[1:] for fila in datos["tabla"]["filas"]], [
            ["Valeria Campos", f"Atendió a {socio.nombre_completo} (DNI 11223344)", "Clínicas"],
            ["Datos iniciales", "Se afilió la clínica Clínica Vida", "Clínicas"],
        ])
        self.assertIn({"valor": "recepcion0001", "texto": "Valeria Campos"}, datos["responsables"])

    def test_un_comunicado_muestra_cuando_se_redacto_y_se_publico(self):
        from django.utils import timezone

        from comunicados.persistencia.models import Comunicado

        ahora = timezone.now()
        comunicado = Comunicado.objects.create(
            titulo="Horario de feriado", mensaje="Abrimos de 8 a 14.", autor_id=self.cuenta.pk, borrador=False,
            fecha_publicacion=ahora - timedelta(hours=1), fecha_creacion=ahora - timedelta(hours=2))
        filas = self.filas(f"?registro={comunicado.identificador}")["tabla"]["filas"]
        self.assertEqual([fila[1:3] for fila in filas], [
            [self.cuenta.nombre_completo, "Se publicó el comunicado «Horario de feriado»"],
            [self.cuenta.nombre_completo, "Redactó el comunicado «Horario de feriado»"],
        ])

    def test_el_archivo_lleva_los_filtros(self):
        reporte = self.descargar(tipo="actividad", formato="xlsx", modulo="planes", accion="alta_plan")
        archivo = self.cliente.get(f"{URL_DESCARGAS}/{reporte['identificador']}/archivo")
        hoja = load_workbook(BytesIO(b"".join(archivo.streaming_content)))["Resumen"]
        valores = [str(celda.value) for fila in hoja.iter_rows() for celda in fila if celda.value]
        self.assertIn("Planes", valores)
        self.assertIn("Creó un plan", valores)


class AccionesBitacoraTests(SimpleTestCase):
    def test_cada_tipo_de_evento_tiene_su_accion_y_su_modulo(self):
        """Un tipo nuevo de la bitácora sin texto propio saldría con su nombre interno en el filtro."""
        from bitacora.persistencia.models import TipoEvento
        from reportes.dominio.actividad import ACCIONES, Modulo, modulo_de

        self.assertEqual(set(ACCIONES), set(TipoEvento))
        self.assertTrue(all(modulo_de(tipo) in Modulo for tipo in TipoEvento.values))

    def test_la_tabla_usa_el_mismo_verbo_que_el_filtro(self):
        """Lo que dice la tabla ("Registró al socio Carla…") empieza con el verbo de su acción en el filtro."""
        from bitacora.persistencia.models import RegistroBitacora, TipoEvento
        from panel.aplicacion.services import describir
        from reportes.dominio.actividad import accion_de

        ejemplos = {"afectado": "abc123", "valor_anterior": "Anterior", "valor_nuevo": "Cambió: nombre"}
        especiales = {
            TipoEvento.CAMBIO_PARAMETRO: {"afectado": "dias_aviso_vencimiento"},
            TipoEvento.CAMBIO_OPCION_MAQUINA: {"valor_nuevo": "la categoría Cardio: desactivada"},
            TipoEvento.ALTA_COMUNICADO: {"valor_nuevo": "borrador"},
            TipoEvento.PUBLICACION_COMUNICADO: {"valor_nuevo": "programado"},
            TipoEvento.CAMBIO_FOTO_PLAN: {"valor_nuevo": "sin icono"},
            TipoEvento.CAMBIO_FOTO_CLINICA: {"valor_nuevo": "sin foto"},
        }
        for tipo in TipoEvento:
            with self.subTest(tipo=tipo):
                registro = RegistroBitacora(tipo=tipo, **{**ejemplos, **especiales.get(tipo, {})})
                verbo = describir(registro, {"abc123": "Nombre"}).split()[0].lower()
                self.assertIn(verbo, accion_de(tipo).lower().replace(",", "").split())
