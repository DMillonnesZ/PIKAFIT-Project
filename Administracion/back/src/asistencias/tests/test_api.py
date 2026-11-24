"""
Pruebas de integración de las asistencias: el lector de la sede lee el pase QR del socio (que genera el back del
socio en pases_socio) o se ingresa el DNI, y el panel registra una asistencia por socio, sede y día: el ingreso y,
pasados unos minutos, la salida.
"""
import hashlib
import secrets
from datetime import timedelta

from django.db import connection
from django.utils import timezone

from asistencias.persistencia.models import Asistencia
from socios.persistencia.models import Socio
from socios.tests.test_api import URL_SOCIOS, PruebaSociosApi, url as url_socio

URL = "/api/v1/asistencias"


class PruebaAsistencias(PruebaSociosApi):
    def setUp(self):
        super().setUp()
        self.socio = self.crear_socio()
        connection.database["pases_socio"].delete_many({})  # colección del back del socio: Django no la vacía

    def pk(self, socio):
        return Socio.objects.get(codigo=socio["identificador"].rsplit("-", 1)[-1]).pk

    def pase(self, socio=None, segundos=60, usado=False):
        """Lo que guarda el back del socio al abrir "Mi pase": devuelve el texto del QR."""
        token = secrets.token_urlsafe(32)
        ahora = timezone.now()
        connection.database["pases_socio"].insert_one({
            "socio_id": self.pk(socio or self.socio), "token_hash": hashlib.sha256(token.encode()).hexdigest(),
            "creado_en": ahora, "expira": ahora + timedelta(seconds=segundos), "usado_en": ahora if usado else None,
        })
        return f"pikafit:pase:{token}"

    def leer(self, qr, sede=None):
        return self.post(URL, {"qr": qr, "sede": sede if sede is not None else self.sede["identificador"]})


class RegistroTests(PruebaAsistencias):
    def test_el_lector_registra_la_asistencia_y_el_pase_queda_usado(self):
        qr = self.pase()
        respuesta = self.leer(qr)
        self.assertEqual(respuesta.status_code, 201, respuesta.content)
        cuerpo = respuesta.json()
        self.assertEqual(cuerpo["estado"], "registrada")
        self.assertEqual(cuerpo["mensaje"], "Asistencia registrada: Carlos Ramírez Soto.")
        self.assertEqual(cuerpo["socio"]["plan"], "Plan Mensual")
        self.assertFalse(cuerpo["otra_sede"])
        self.assertEqual(Asistencia.objects.count(), 1)
        pase = connection.database["pases_socio"].find_one()
        self.assertIsNotNone(pase["usado_en"])
        self.assertEqual(self.leer(qr).json()["codigo"], "PASE_VENCIDO")  # un solo uso

    def test_una_asistencia_por_dia_y_sede(self):
        self.leer(self.pase())
        respuesta = self.leer(self.pase())
        self.assertEqual(respuesta.status_code, 200)
        self.assertEqual(respuesta.json()["estado"], "ya_registrada")
        self.assertEqual(Asistencia.objects.count(), 1)

    def test_pase_vencido_o_que_no_es_de_pikafit(self):
        self.assertEqual(self.leer(self.pase(segundos=-1)).json()["codigo"], "PASE_VENCIDO")
        self.assertEqual(self.leer(self.pase(usado=True)).json()["codigo"], "PASE_VENCIDO")
        respuesta = self.leer("https://otra-cosa.com/qr")
        self.assertEqual((respuesta.status_code, respuesta.json()["codigo"]), (400, "PASE_INVALIDO"))
        self.assertEqual(Asistencia.objects.count(), 0)

    def test_con_el_plan_vencido_no_entra_y_el_pase_sigue_sin_usar(self):
        self.vencer(self.socio)
        respuesta = self.leer(self.pase())
        self.assertEqual((respuesta.status_code, respuesta.json()["codigo"]), (409, "ACCESO_NO_PERMITIDO"))
        self.assertIn("Carlos Ramírez Soto venció", respuesta.json()["message"])
        self.assertIsNone(connection.database["pases_socio"].find_one()["usado_en"])
        self.assertEqual(Asistencia.objects.count(), 0)

    def test_socio_desactivado_no_entra(self):
        self.patch(url_socio(self.socio, "/estado"), {"activo": False})
        respuesta = self.leer(self.pase())
        self.assertEqual(respuesta.json()["codigo"], "ACCESO_NO_PERMITIDO")
        self.assertIn("desactivada", respuesta.json()["message"])

    def test_el_socio_de_otra_sede_entra_y_se_indica(self):
        surco = self.crear(nombre="PikaFit Surco", correo="surco@pikafit.pe")
        cuerpo = self.leer(self.pase(), sede=surco["identificador"]).json()
        self.assertTrue(cuerpo["otra_sede"])
        self.assertEqual(cuerpo["socio"]["sede"]["nombre"], "PikaFit Miraflores")

    def test_la_general_elige_la_sede_y_el_de_sede_solo_registra_en_la_suya(self):
        self.assertIn("sede", self.leer(self.pase(), sede="").json()["errors"])
        surco = self.crear(nombre="PikaFit Surco", correo="surco@pikafit.pe")
        self.entrar(self.admin_de(surco))
        respuesta = self.post(URL, {"qr": self.pase()})  # sin sede: la suya
        self.assertEqual(respuesta.status_code, 201, respuesta.content)
        self.assertEqual(Asistencia.objects.get().sede_id, self.pk_sede(surco))
        self.assertEqual(self.leer(self.pase(), sede=self.sede["identificador"]).status_code, 403)

    def test_la_siguiente_lectura_pasados_unos_minutos_es_la_salida(self):
        self.leer(self.pase())
        Asistencia.objects.update(fecha=timezone.now() - timedelta(minutes=40))
        respuesta = self.leer(self.pase())
        self.assertEqual(respuesta.status_code, 200, respuesta.content)
        cuerpo = respuesta.json()
        self.assertEqual((cuerpo["estado"], cuerpo["tipo"]), ("salida_registrada", "salida"))
        self.assertEqual(cuerpo["mensaje"], "Salida registrada: Carlos Ramírez Soto.")
        self.assertIsNotNone(cuerpo["salida"])
        tercera = self.leer(self.pase()).json()
        self.assertEqual(tercera["estado"], "ya_registrada")
        self.assertIn("ya registró su ingreso y su salida", tercera["mensaje"])
        self.assertEqual(Asistencia.objects.count(), 1)

    def test_la_salida_se_registra_aunque_la_membresia_ya_no_este_en_curso(self):
        self.leer(self.pase())
        Asistencia.objects.update(fecha=timezone.now() - timedelta(minutes=40))
        self.vencer(self.socio)
        self.assertEqual(self.leer(self.pase()).json()["estado"], "salida_registrada")

    def test_por_dni_sin_pase(self):
        respuesta = self.post(URL, {"dni": "45678912", "sede": self.sede["identificador"]})
        self.assertEqual(respuesta.status_code, 201, respuesta.content)
        self.assertEqual(Asistencia.objects.get().metodo, "manual")
        no_existe = self.post(URL, {"dni": "99999999", "sede": self.sede["identificador"]})
        self.assertEqual(no_existe.status_code, 404)
        self.assertEqual(no_existe.json()["message"], "No hay un socio con ese DNI.")
        self.assertIn("dni", self.post(URL, {"dni": "123", "sede": self.sede["identificador"]}).json()["errors"])
        self.assertIn("qr", self.post(URL, {"sede": self.sede["identificador"]}).json()["errors"])

    def test_por_dni_tambien_valida_la_membresia(self):
        self.vencer(self.socio)
        respuesta = self.post(URL, {"dni": "45678912", "sede": self.sede["identificador"]})
        self.assertEqual(respuesta.json()["codigo"], "ACCESO_NO_PERMITIDO")

    def pk_sede(self, sede):
        from sedes.persistencia.models import Sede
        return Sede.objects.get(codigo=sede["identificador"].rsplit("-", 1)[-1]).pk


class ConsultaTests(PruebaAsistencias):
    def test_lista_del_dia_con_el_socio_y_la_sede(self):
        self.leer(self.pase())
        cuerpo = self.get(URL).json()
        self.assertEqual(cuerpo["fecha"], self.hoy.isoformat())
        self.assertEqual(cuerpo["total"], 1)
        fila = cuerpo["resultados"][0]
        self.assertEqual(fila["socio"]["nombre_completo"], "Carlos Ramírez Soto")
        self.assertEqual(fila["sede"]["nombre"], "PikaFit Miraflores")
        ayer = (self.hoy - timedelta(days=1)).isoformat()
        self.assertEqual(self.get(f"{URL}?fecha={ayer}").json()["total"], 0)
        manana = (timezone.localdate() + timedelta(days=1)).isoformat()
        self.assertIn("fecha", self.get(f"{URL}?fecha={manana}").json()["errors"])

    def test_historial_del_socio_y_ultima_asistencia_en_socios(self):
        self.leer(self.pase())
        historial = self.get(url_socio(self.socio, "/asistencias")).json()
        self.assertEqual(historial["total"], 1)
        socio = self.get(url_socio(self.socio)).json()
        self.assertIsNotNone(socio["ultima_asistencia"])
        self.assertEqual(socio["asistencia_detalle"], "Vino hoy")
        self.assertFalse(socio["sin_asistir"])

    def test_sin_asistir_segun_el_parametro_de_inactividad(self):
        otro = self.crear_socio(dni="11223344", correo="lucia@gmail.com", nombres="Lucía")
        hace = timezone.now() - timedelta(days=30)
        Socio.objects.filter(pk=self.pk(otro)).update(fecha_creacion=hace)  # se inscribió hace un mes y nunca vino
        self.leer(self.pase())
        cuerpo = self.get(f"{URL_SOCIOS}?asistencia=sin_asistir").json()
        self.assertEqual([s["nombres"] for s in cuerpo["resultados"]], ["Lucía"])
        self.assertTrue(self.get(url_socio(otro)).json()["sin_asistir"])

    def test_movimientos_con_ingresos_y_salidas(self):
        URL_MOVIMIENTOS = f"{URL}/movimientos"
        otro = self.crear_socio(dni="11223344", correo="lucia@gmail.com", nombres="Lucía")
        self.leer(self.pase())
        Asistencia.objects.update(fecha=timezone.now() - timedelta(minutes=40))
        self.leer(self.pase())  # salida de Carlos
        self.post(URL, {"dni": "11223344", "sede": self.sede["identificador"]})
        cuerpo = self.get(URL_MOVIMIENTOS).json()
        self.assertEqual((cuerpo["total"], cuerpo["ingresos"], cuerpo["salidas"]), (3, 2, 1))
        self.assertEqual([f["tipo"] for f in cuerpo["resultados"]], ["ingreso", "salida", "ingreso"])  # Lucía, salida y ingreso de Carlos
        self.assertEqual(cuerpo["resultados"][0]["metodo"], "manual")
        self.assertEqual(cuerpo["resultados"][1]["sede"]["nombre"], "PikaFit Miraflores")
        solo_salidas = self.get(f"{URL_MOVIMIENTOS}?tipo=salida").json()
        self.assertEqual(solo_salidas["total"], 1)
        por_nombre = self.get(f"{URL_MOVIMIENTOS}?busqueda=lucía").json()
        self.assertEqual([f["socio"]["identificador"] for f in por_nombre["resultados"]], [otro["identificador"]])
        self.assertEqual(self.get(f"{URL_MOVIMIENTOS}?rango=ayer").json()["total"], 0)
        self.assertEqual(self.get(f"{URL_MOVIMIENTOS}?rango=7_dias").json()["total"], 3)
