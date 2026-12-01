"""
Pruebas de integración de comunicados: publicar, programar y borrador; estados calculados; edición según el
estado; archivar, duplicar y eliminar; imagen; filtros y tarjetas; alcance por sede; e Inicio.
"""
import logging
from datetime import timedelta
from unittest import mock

from django.utils import timezone

from bitacora.persistencia.models import RegistroBitacora, TipoEvento
from comunicados.persistencia.models import Comunicado
from panel.aplicacion import services as panel
from sedes.tests.test_api import PruebaSedesApi, imagen

URL_COMUNICADOS = "/api/v1/comunicados"
CLAVES = {
    "identificador", "titulo", "mensaje", "tipo", "tipo_texto", "estado", "estado_texto", "sede", "destino",
    "foto_url", "notificar", "notificacion_enviada", "fecha_publicacion", "visible_hasta", "fecha_creacion",
    "autor", "editable",
}


def url(comunicado, accion=""):
    return f"{URL_COMUNICADOS}/{comunicado['identificador']}{accion}"


def iso(delta):
    return (timezone.now() + delta).isoformat()


class PruebaComunicadosApi(PruebaSedesApi):
    @classmethod
    def setUpClass(cls):
        super().setUpClass()
        cls.enterClassContext(mock.patch.object(logging.getLogger("comunicados"), "disabled", True))

    def setUp(self):
        super().setUp()
        self.sede = self.crear()

    def datos(self, **cambios):
        return {"titulo": "  Horario   de feriado ", "mensaje": " El lunes abrimos de 8:00 a 14:00.  \n\nTe esperamos.",
                "tipo": "aviso", "accion": "publicar", **cambios}

    def crear_comunicado(self, **cambios):
        respuesta = self.post(URL_COMUNICADOS, self.datos(**cambios))
        self.assertEqual(respuesta.status_code, 201, respuesta.content)
        return respuesta.json()


class AltaTests(PruebaComunicadosApi):
    def test_publica_para_todas_las_sedes(self):
        comunicado = self.crear_comunicado(notificar=True)
        self.assertEqual(set(comunicado), CLAVES)
        self.assertEqual(comunicado["titulo"], "Horario de feriado")
        self.assertEqual(comunicado["mensaje"], "El lunes abrimos de 8:00 a 14:00.\n\nTe esperamos.")
        self.assertEqual((comunicado["estado"], comunicado["destino"]), ("publicado", "Todas las sedes"))
        self.assertTrue(comunicado["notificar"])
        self.assertFalse(comunicado["notificacion_enviada"])
        self.assertTrue(comunicado["editable"])
        self.assertIsNotNone(comunicado["fecha_publicacion"])
        self.assertEqual(RegistroBitacora.objects.get(tipo=TipoEvento.ALTA_COMUNICADO).valor_nuevo, "publicado")

    def test_programa_y_borrador(self):
        programado = self.crear_comunicado(accion="programar", fecha_programada=iso(timedelta(days=2)),
                                           sede=self.sede["identificador"])
        self.assertEqual((programado["estado"], programado["destino"]), ("programado", "PikaFit Miraflores"))
        borrador = self.crear_comunicado(accion="borrador")
        self.assertEqual(borrador["estado"], "borrador")
        self.assertIsNone(borrador["fecha_publicacion"])

    def test_validaciones(self):
        respuesta = self.post(URL_COMUNICADOS, {})
        for campo in ("titulo", "mensaje", "tipo", "accion"):
            self.assertIn(campo, respuesta.json()["errors"])
        sin_fecha = self.post(URL_COMUNICADOS, self.datos(accion="programar"))
        self.assertIn("fecha_programada", sin_fecha.json()["errors"])
        pasada = self.post(URL_COMUNICADOS, self.datos(accion="programar", fecha_programada=iso(-timedelta(hours=1))))
        self.assertIn("fecha_programada", pasada.json()["errors"])
        fin = self.post(URL_COMUNICADOS, self.datos(visible_hasta=iso(-timedelta(days=1))))
        self.assertIn("visible_hasta", fin.json()["errors"])
        largo = self.post(URL_COMUNICADOS, self.datos(titulo="x" * 81))
        self.assertIn("titulo", largo.json()["errors"])


class EstadosTests(PruebaComunicadosApi):
    def test_finalizado_y_programado_que_llega(self):
        comunicado = self.crear_comunicado(visible_hasta=iso(timedelta(days=3)))
        Comunicado.objects.update(visible_hasta=timezone.now() - timedelta(minutes=1))
        self.assertEqual(self.get(url(comunicado)).json()["estado"], "finalizado")
        programado = self.crear_comunicado(accion="programar", fecha_programada=iso(timedelta(hours=1)))
        Comunicado.objects.filter(codigo=programado["identificador"].rsplit("-", 1)[-1]).update(
            fecha_publicacion=timezone.now() - timedelta(minutes=1))
        self.assertEqual(self.get(url(programado)).json()["estado"], "publicado")

    def test_publicar_ahora_archivar_y_eliminar(self):
        borrador = self.crear_comunicado(accion="borrador")
        self.assertEqual(self.post(url(borrador, "/archivar"), {}).status_code, 409)  # aún no se publicó
        publicado = self.post(url(borrador, "/publicar"), {}).json()
        self.assertEqual(publicado["estado"], "publicado")
        self.assertEqual(self.delete(url(publicado)).status_code, 409)  # publicado: se archiva
        archivado = self.post(url(publicado, "/archivar"), {}).json()
        self.assertEqual(archivado["estado"], "archivado")
        self.assertEqual(self.patch(url(archivado), {"titulo": "Otro"}).status_code, 409)
        otro = self.crear_comunicado(accion="borrador")
        self.assertEqual(self.delete(url(otro)).status_code, 204)
        self.assertEqual(Comunicado.objects.count(), 1)
        # Su historial está en la bitácora (Reportes > Actividad), filtrado por el comunicado
        bitacora = self.get(f"/api/v1/reportes/actividad?registro={archivado['identificador']}").json()
        self.assertEqual([fila[2] for fila in bitacora["tabla"]["filas"]],
                         [f"Archivó el comunicado «{archivado['titulo']}»",
                          f"Publicó el comunicado «{archivado['titulo']}»",
                          f"Creó como borrador el comunicado «{archivado['titulo']}»"])
        self.assertEqual(bitacora["registro"]["nombre"], archivado["titulo"])
        self.assertEqual(bitacora["rango"]["texto"], "Todo el historial")


class EdicionTests(PruebaComunicadosApi):
    def test_publicado_solo_cambia_contenido_y_fin(self):
        comunicado = self.crear_comunicado()
        cambios = {"titulo": "Feriado: nuevo horario", "visible_hasta": iso(timedelta(days=5))}
        respuesta = self.patch(url(comunicado), cambios)
        self.assertEqual(respuesta.status_code, 200, respuesta.content)
        evento = RegistroBitacora.objects.get(tipo=TipoEvento.CAMBIO_COMUNICADO)
        self.assertEqual(evento.valor_nuevo, "Cambió: título, visible hasta")
        self.assertEqual(self.patch(url(comunicado), {"accion": "borrador"}).status_code, 409)
        self.assertEqual(self.patch(url(comunicado), {"sede": self.sede["identificador"]}).status_code, 409)

    def test_borrador_se_programa_desde_la_edicion(self):
        borrador = self.crear_comunicado(accion="borrador")
        respuesta = self.patch(url(borrador), {"accion": "programar", "fecha_programada": iso(timedelta(days=1)),
                                               "sede": self.sede["identificador"], "notificar": True})
        self.assertEqual(respuesta.status_code, 200, respuesta.content)
        self.assertEqual((respuesta.json()["estado"], respuesta.json()["notificar"]), ("programado", True))
        self.assertTrue(RegistroBitacora.objects.filter(tipo=TipoEvento.PUBLICACION_COMUNICADO,
                                                        valor_nuevo="programado").exists())

    def test_imagen_y_duplicar(self):
        comunicado = self.crear_comunicado()
        respuesta = self.cliente.put(url(comunicado, "/foto"), {"foto": imagen()}, format="multipart")
        self.assertEqual(respuesta.status_code, 200, respuesta.content)
        foto = respuesta.json()["foto_url"]
        self.assertEqual(self.cliente.get(foto).status_code, 200)
        copia = self.post(url(comunicado, "/duplicar"), {}).json()
        self.assertEqual((copia["titulo"], copia["estado"]), ("Horario de feriado (copia)", "borrador"))
        self.assertNotEqual(copia["foto_url"], foto)
        self.assertEqual(self.cliente.get(copia["foto_url"]).status_code, 200)
        self.assertIsNone(self.cliente.delete(url(comunicado, "/foto")).json()["foto_url"])


class ConsultaTests(PruebaComunicadosApi):
    def test_filtros_paginacion_y_tarjetas(self):
        for numero in range(12):
            self.crear_comunicado(titulo=f"Aviso {numero:02d}", accion="borrador" if numero % 3 == 0 else "publicar")
        self.crear_comunicado(titulo="Clase de spinning", accion="programar", fecha_programada=iso(timedelta(days=1)))
        pagina = self.get(URL_COMUNICADOS).json()
        self.assertEqual((pagina["total"], pagina["paginas"], len(pagina["resultados"])), (13, 2, 10))
        self.assertEqual(self.get(f"{URL_COMUNICADOS}?estado=borrador").json()["total"], 4)
        self.assertEqual(self.get(f"{URL_COMUNICADOS}?estado=borrador,programado").json()["total"], 5)
        self.assertEqual(self.get(f"{URL_COMUNICADOS}?busqueda=spinning").json()["total"], 1)
        self.assertEqual(self.get(f"{URL_COMUNICADOS}?periodo=7").json()["total"], 13)
        resumen = self.get(f"{URL_COMUNICADOS}/resumen").json()
        numeros = ("total", "total_mes", "publicados", "borradores", "programados")
        self.assertEqual(tuple(resumen[clave] for clave in numeros), (13, 13, 8, 4, 1))
        self.assertEqual(len(resumen["actividad"]), 5)
        self.assertEqual(resumen["actividad"][0]["accion"], "Creó y programó el comunicado «Clase de spinning»")


class AlcanceTests(PruebaComunicadosApi):
    def test_admin_de_sede_publica_en_la_suya_y_ve_los_generales(self):
        # La sede principal (Miraflores) ve todo; Surco solo lo suyo y lo de todas las sedes
        surco = self.crear(nombre="PikaFit Surco")
        general = self.crear_comunicado(titulo="Para todos")
        de_miraflores = self.crear_comunicado(titulo="Solo Miraflores", sede=self.sede["identificador"])
        self.entrar(self.admin_de(surco))
        propio = self.crear_comunicado(titulo="Solo Surco", sede="")
        self.assertEqual(propio["destino"], "PikaFit Surco")
        titulos = {c["titulo"]: c["editable"] for c in self.get(URL_COMUNICADOS).json()["resultados"]}
        self.assertEqual(titulos, {"Para todos": False, "Solo Surco": True})
        self.assertEqual(self.patch(url(general), {"titulo": "X"}).status_code, 403)
        self.assertEqual(self.get(url(de_miraflores)).status_code, 404)
        otra = self.post(URL_COMUNICADOS, self.datos(sede=self.sede["identificador"]))
        self.assertEqual(otra.status_code, 403)
        copia = self.post(url(general, "/duplicar"), {}).json()  # se copia a su sede
        self.assertEqual(copia["destino"], "PikaFit Surco")

    def test_inicio_muestra_los_publicados(self):
        self.crear_comunicado(titulo="Publicado", mensaje="m" * 200)
        self.crear_comunicado(titulo="Borrador", accion="borrador")
        recientes = panel.resumen()["comunicados"]
        self.assertEqual([c["titulo"] for c in recientes], ["Publicado"])
        self.assertTrue(recientes[0]["resumen"].endswith("…"))
        acciones = [evento["accion"] for evento in panel.resumen()["actividad_reciente"]]
        self.assertIn("Creó y publicó el comunicado «Publicado»", acciones)
