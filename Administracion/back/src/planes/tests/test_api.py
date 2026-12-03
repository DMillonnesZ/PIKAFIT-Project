"""
Pruebas de integración del catálogo de planes (HU-057).

Usan la base común de las pruebas de sedes (administrador general con sesión y logs silenciados).
"""
import logging
from io import BytesIO
from unittest import mock

from django.core.files.uploadedfile import SimpleUploadedFile
from PIL import Image

from bitacora.persistencia.models import RegistroBitacora, TipoEvento
from planes.dominio import textos
from sedes.tests.test_api import PruebaSedesApi, imagen

URL_PLANES = "/api/v1/planes"
CLAVES_PLAN = {
    "identificador", "nombre", "descripcion", "duracion", "unidad_duracion", "duracion_texto", "periodo_texto", "tipo",
    "tipo_texto", "precio", "precio_texto", "beneficios", "foto_url", "icono_url", "tema", "insignia", "nota", "activo", "socios", "fecha_creacion",
    "estadisticas", "ultimas_suscripciones", "socios_muestra",
}
PLAN = {"nombre": "  Plan   Mensual ", "descripcion": "Acceso libre", "duracion": 1, "precio": "120",
        "beneficios": [" Acceso   ilimitado ", "Clases grupales"]}


def url(plan, accion=""):
    return f"{URL_PLANES}/{plan['identificador']}{accion}"


class PruebaPlanesApi(PruebaSedesApi):
    @classmethod
    def setUpClass(cls):
        super().setUpClass()
        for nombre in ("planes", "socios"):
            cls.enterClassContext(mock.patch.object(logging.getLogger(nombre), "disabled", True))

    def crear_plan(self, **cambios):
        respuesta = self.post(URL_PLANES, {**PLAN, **cambios})
        self.assertEqual(respuesta.status_code, 201, respuesta.content)
        return respuesta.json()


class TextosTests(PruebaPlanesApi):
    def test_duracion_y_precio_legibles(self):
        self.assertEqual(textos.duracion(1), "1 mes")
        self.assertEqual(textos.duracion(3), "3 meses")
        self.assertEqual(textos.duracion(12), "1 año")
        self.assertEqual(textos.duracion(24), "2 años")
        self.assertEqual(textos.duracion(1, textos.DIAS), "1 día")
        self.assertEqual(textos.periodo(1, textos.DIAS), "día")
        self.assertEqual(textos.periodo(12), "año")
        self.assertEqual(textos.tipo(3), ("trimestral", "Trimestral"))
        self.assertEqual(textos.tipo(1, textos.DIAS), ("diario", "Pase diario"))
        self.assertEqual(textos.soles(48750), "S/ 48,750.00")


class AltaPlanTests(PruebaPlanesApi):
    def test_crea_el_plan_y_lo_registra_en_la_bitacora(self):
        plan = self.crear_plan()
        self.assertEqual(set(plan), CLAVES_PLAN)
        self.assertEqual(plan["nombre"], "Plan Mensual")
        self.assertEqual(plan["precio"], "120.00")
        self.assertEqual(plan["precio_texto"], "S/ 120.00")
        self.assertEqual(plan["duracion_texto"], "1 mes")
        self.assertEqual((plan["periodo_texto"], plan["tipo"], plan["tipo_texto"]), ("mes", "mensual", "Mensual"))
        self.assertEqual(plan["beneficios"], ["Acceso ilimitado", "Clases grupales"])
        self.assertTrue(plan["activo"])
        self.assertEqual((plan["socios"], plan["socios_muestra"]), (0, []))
        self.assertEqual(RegistroBitacora.objects.filter(tipo=TipoEvento.ALTA_PLAN).count(), 1)

    def test_rechaza_un_nombre_repetido(self):
        self.crear_plan()
        respuesta = self.post(URL_PLANES, {**PLAN, "nombre": "plan mensual"})
        self.assertEqual(respuesta.status_code, 409)
        self.assertIn("nombre", respuesta.json()["errors"])

    def test_valida_precio_y_duracion(self):
        respuesta = self.post(URL_PLANES, {**PLAN, "precio": "0"})
        self.assertEqual(respuesta.status_code, 400)
        self.assertEqual(respuesta.json()["errors"]["precio"], ["El precio debe ser mayor que cero."])
        respuesta = self.post(URL_PLANES, {**PLAN, "duracion": 25})
        self.assertEqual(respuesta.json()["errors"]["duracion"], ["La duración va de 1 a 24 meses."])
        respuesta = self.post(URL_PLANES, {**PLAN, "duracion": 91, "unidad_duracion": "dias"})
        self.assertEqual(respuesta.json()["errors"]["duracion"], ["La duración va de 1 a 90 días."])
        respuesta = self.post(URL_PLANES, {**PLAN, "beneficios": ["Sauna", "sauna"]})
        self.assertEqual(respuesta.json()["errors"]["beneficios"], ["Hay beneficios repetidos."])

    def test_pase_diario(self):
        plan = self.crear_plan(nombre="Day Pass", duracion=1, unidad_duracion="dias", precio="25")
        self.assertEqual((plan["tipo_texto"], plan["periodo_texto"]), ("Pase diario", "día"))

    def test_lista_los_activos_primero(self):
        anual = self.crear_plan(nombre="Anual", duracion=12, precio="1000", descripcion="Ahorro todo el año")
        self.crear_plan()
        self.crear_plan(nombre="Day Pass", duracion=1, unidad_duracion="dias", precio="25")
        self.patch(url(anual, "/estado"), {"activo": False})

        def nombres(consulta=""):
            return [plan["nombre"] for plan in self.get(f"{URL_PLANES}?{consulta}").json()]

        self.assertEqual(nombres(), ["Day Pass", "Plan Mensual", "Anual"])
        self.assertEqual(nombres("estado=inactivo"), ["Anual"])
        self.assertEqual(nombres("tipo=diario"), ["Day Pass"])
        self.assertEqual(nombres("tipo=diario,anual"), ["Day Pass", "Anual"])
        self.assertEqual(nombres("estado=activo,inactivo"), ["Day Pass", "Plan Mensual", "Anual"])
        self.assertEqual(nombres("busqueda=ahorro"), ["Anual"])
        resumen = self.get(f"{URL_PLANES}/resumen").json()
        self.assertEqual((resumen["total_planes"], resumen["planes_activos"]), (3, 2))
        self.assertEqual([t["valor"] for t in resumen["tipos"]], ["diario", "mensual", "anual"])


class EdicionPlanTests(PruebaPlanesApi):
    def test_edita_el_precio(self):
        plan = self.crear_plan()
        respuesta = self.patch(url(plan), {"precio": "135.50"})
        self.assertEqual(respuesta.status_code, 200, respuesta.content)
        self.assertEqual(respuesta.json()["precio_texto"], "S/ 135.50")
        evento = RegistroBitacora.objects.get(tipo=TipoEvento.CAMBIO_DATOS_PLAN)
        self.assertEqual(evento.valor_nuevo, "Cambió: precio")
        # Su historial está en la bitácora (Reportes > Actividad), filtrado por el plan
        bitacora = self.get(f"/api/v1/reportes/actividad?registro={plan['identificador']}").json()
        self.assertEqual([fila[2] for fila in bitacora["tabla"]["filas"]],
                         [f"Actualizó el plan {plan['nombre']} (precio)", f"Creó el plan {plan['nombre']}"])
        self.assertEqual(bitacora["registro"]["nombre"], plan["nombre"])

    def test_cambiar_a_dias_valida_el_maximo(self):
        plan = self.crear_plan(duracion=6)
        respuesta = self.patch(url(plan), {"unidad_duracion": "dias", "duracion": 120})
        self.assertEqual(respuesta.status_code, 400)
        self.assertEqual(respuesta.json()["errors"]["duracion"], ["La duración va de 1 a 90 días."])

    def test_foto_del_plan(self):
        plan = self.crear_plan()
        respuesta = self.cliente.put(url(plan, "/foto"), {"foto": imagen()}, format="multipart")
        self.assertEqual(respuesta.status_code, 200, respuesta.content)
        foto = respuesta.json()["foto_url"]
        self.assertIn("/api/v1/archivos/planes/", foto)
        self.assertEqual(self.cliente.get(foto).status_code, 200)
        self.assertIsNone(self.cliente.delete(url(plan, "/foto")).json()["foto_url"])

    def test_tarjeta_del_plan_tema_insignia_nota_e_icono(self):
        plan = self.crear_plan(tema="oscuro", insignia="  Más   popular ", nota="Lleva tu rendimiento al máximo")
        self.assertEqual((plan["tema"], plan["insignia"], plan["nota"]),
                         ("oscuro", "Más popular", "Lleva tu rendimiento al máximo"))
        self.assertIn("tema", self.patch(url(plan), {"tema": "rosado"}).json()["errors"])
        self.assertIn("insignia", self.patch(url(plan), {"insignia": "x" * 21}).json()["errors"])
        self.assertEqual(self.patch(url(plan), {"tema": "verde"}).json()["tema"], "verde")

        # Icono: PNG con transparencia; una foto JPG no sirve como icono
        png = BytesIO()
        Image.new("RGBA", (800, 800), (0, 0, 0, 0)).save(png, "PNG")
        respuesta = self.cliente.put(url(plan, "/icono"), {"icono": SimpleUploadedFile("icono.png", png.getvalue(),
                                                                                       content_type="image/png")},
                                     format="multipart")
        self.assertEqual(respuesta.status_code, 200, respuesta.content)
        icono = respuesta.json()["icono_url"]
        guardado = self.cliente.get(icono)
        with Image.open(BytesIO(b"".join(guardado.streaming_content))) as leida:
            self.assertEqual((leida.mode, max(leida.size)), ("RGBA", 512))  # conserva la transparencia
        jpg = self.cliente.put(url(plan, "/icono"), {"icono": imagen()}, format="multipart")
        self.assertIn("icono", jpg.json()["errors"])
        self.assertIsNone(self.cliente.delete(url(plan, "/icono")).json()["icono_url"])
        bitacora = self.get(f"/api/v1/reportes/actividad?registro={plan['identificador']}").json()
        acciones = [fila[2] for fila in bitacora["tabla"]["filas"]]
        self.assertIn(f"Cambió el icono del plan {plan['nombre']}", acciones)
        self.assertIn(f"Quitó el icono del plan {plan['nombre']}", acciones)

    def test_eliminar_un_plan_sin_membresias(self):
        plan = self.crear_plan()
        self.assertEqual(self.delete(url(plan)).status_code, 204)
        self.assertEqual(self.get(URL_PLANES).json(), [])
        self.assertEqual(self.get(url(plan)).status_code, 404)


class AlcancePlanesTests(PruebaPlanesApi):
    def test_el_administrador_de_sede_consulta_pero_no_modifica(self):
        plan = self.crear_plan()
        self.crear()  # principal
        otra = self.crear(nombre="PikaFit Surco")
        self.entrar(self.admin_de(otra))
        self.assertEqual(self.get(URL_PLANES).status_code, 200)
        self.assertEqual(self.post(URL_PLANES, PLAN).status_code, 403)
        self.assertEqual(self.patch(url(plan), {"precio": "1"}).status_code, 403)
