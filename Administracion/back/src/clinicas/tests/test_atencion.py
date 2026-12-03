"""
Pruebas de integración del personal de la clínica: recepción (pendientes por DNI, QR y estado), su clínica y sus
recepcionistas. Las solicitudes de atención las crea el back del socio en atenciones_clinica: aquí se insertan con
la misma forma.
"""
import hashlib
from datetime import datetime, time, timedelta
from unittest import mock

from django.db import connection
from django.utils import timezone

from clinicas.persistencia import atenciones
from clinicas.persistencia.models import Clinica
from clinicas.tests.test_api import CLINICA, URL_CLINICAS, semana
from cuenta.dominio.roles import Rol
from cuenta.persistencia.models import Administrador
from cuenta.tests import datos
from parametros.tests.test_api import URL_PARAMETROS
from socios.dominio.fechas import MESES_CORTOS
from socios.persistencia.models import Socio
from socios.tests.test_api import PruebaSociosApi

URL = "/api/v1/clinica"


class PruebaClinicaPersonal(PruebaSociosApi):
    def setUp(self):
        super().setUp()  # como administración general
        connection.database["atenciones_clinica"].delete_many({})  # colección del back del socio
        # Atiende a cualquier hora en que corra la prueba (fuera de horario no se genera el QR)
        todo_el_dia = ("00:00", "23:59")
        respuesta = self.post(URL_CLINICAS, {**CLINICA, "horario": semana(todo_el_dia, todo_el_dia, todo_el_dia)})
        self.assertEqual(respuesta.status_code, 201, respuesta.content)
        self.clinica = Clinica.objects.get()
        self.socio = self.crear_socio()
        self.admin_clinica = datos.guardar(datos.administrador_clinica(clinica_id=self.clinica.pk, dni="33445566"))
        self.recepcion = datos.guardar(datos.administrador(
            correo="recepcion@vidasana.pe", dni="44556677", rol=Rol.RECEPCIONISTA_CLINICA, clinica_id=self.clinica.pk))

    def pk_socio(self, socio=None):
        return Socio.objects.get(codigo=(socio or self.socio)["identificador"].rsplit("-", 1)[-1]).pk

    def solicitud(self, socio=None, codigo="atencion0000001", vence_en=None, estado="pendiente", clinica_id=None):
        """Lo que guarda el back del socio cuando el socio presiona "Solicitar atención aquí"."""
        ahora = timezone.now()
        connection.database["atenciones_clinica"].insert_one({
            "codigo": codigo, "socio_id": self.pk_socio(socio), "clinica_id": clinica_id or self.clinica.pk,
            "estado": estado, "creada_en": ahora, "vence_en": vence_en or ahora + timedelta(hours=8),
            "atendida_en": ahora if estado == "atendida" else None,
        })
        return codigo

    def atendida(self, codigo, atendida_en, socio=None, por=None):
        """Atención ya registrada en una fecha y hora dadas, con el QR que generó `por` (cuenta de la clínica)."""
        por = por or self.recepcion
        connection.database["atenciones_clinica"].insert_one({
            "codigo": codigo, "socio_id": self.pk_socio(socio), "clinica_id": self.clinica.pk, "estado": "atendida",
            "creada_en": atendida_en, "vence_en": atendida_en, "atendida_en": atendida_en,
            "qr": {"token_hash": "x", "expira": atendida_en, "generado_por": por.codigo,
                   "generado_por_nombre": por.nombre_completo},
        })

    def escanear(self, svg_qr_token, codigo="atencion0000001"):
        """Lo que hace el back del socio al escanear: compara el hash y la marca atendida."""
        documento = connection.database["atenciones_clinica"].find_one({"codigo": codigo})
        self.assertEqual(documento["qr"]["token_hash"], hashlib.sha256(svg_qr_token.encode()).hexdigest())
        connection.database["atenciones_clinica"].update_one(
            {"codigo": codigo}, {"$set": {"estado": "atendida", "atendida_en": timezone.now()}})


class RecepcionTests(PruebaClinicaPersonal):
    def setUp(self):
        super().setUp()
        self.entrar(self.recepcion)

    def test_la_clinica_no_ve_la_membresia_del_socio(self):
        self.solicitud()
        fila = self.get(f"{URL}/atenciones/pendientes").json()["resultados"][0]
        self.assertEqual(set(fila["socio"]), {"identificador", "nombre_completo", "dni"})  # sin plan ni membresía
        self.assertNotIn("habilitado", fila)
        self.assertFalse(fila["qr_generado"])

    def test_la_membresia_la_valida_el_gimnasio_no_la_recepcion(self):
        """Si la membresía vence después de pedir la atención, la clínica igual genera el QR: no es su regla."""
        self.solicitud()
        self.entrar(self.cuenta)
        self.vencer(self.socio)
        self.entrar(self.recepcion)
        respuesta = self.post(f"{URL}/atenciones/atencion0000001/qr")
        self.assertEqual(respuesta.status_code, 201, respuesta.content)

    def test_el_qr_se_adapta_y_se_centra_en_su_recuadro(self):
        self.solicitud()
        svg = self.post(f"{URL}/atenciones/atencion0000001/qr").json()["svg"]
        self.assertIn("viewBox=", svg)
        self.assertNotIn('width="', svg)

    def test_el_recepcionista_no_ve_estadisticas_ni_socios_atendidos(self):
        self.assertEqual(self.get(f"{URL}/panel").status_code, 403)
        self.assertEqual(self.get(f"{URL}/socios").status_code, 403)

    def test_pendientes_de_su_clinica_filtradas_por_dni(self):
        self.solicitud()
        otro = self.crear_socio_en_bd()
        self.solicitud(socio=otro, codigo="atencion0000002", clinica_id=Clinica.objects.create(
            nombre="Otra", ruc="20512345678", direccion="x", departamento="Lima", provincia="Lima", distrito="Lince",
            telefono="014445555").pk)  # pendiente en otra clínica: no se ve
        cuerpo = self.get(f"{URL}/atenciones/pendientes").json()
        self.assertEqual([f["socio"]["dni"] for f in cuerpo["resultados"]], ["45678912"])
        self.assertEqual(self.get(f"{URL}/atenciones/pendientes?dni=4567").json()["resultados"][0]["codigo"],
                         "atencion0000001")
        self.assertEqual(self.get(f"{URL}/atenciones/pendientes?dni=9999").json()["resultados"], [])

    def test_pendientes_por_paginas(self):
        for numero in range(1, 5):
            self.solicitud(codigo=f"atencion000000{numero}")
        cuerpo = self.get(f"{URL}/atenciones/pendientes?por_pagina=3").json()
        self.assertEqual((cuerpo["total"], cuerpo["paginas"], len(cuerpo["resultados"])), (4, 2, 3))
        segunda = self.get(f"{URL}/atenciones/pendientes?por_pagina=3&pagina=2").json()
        self.assertEqual([fila["codigo"] for fila in segunda["resultados"]], ["atencion0000004"])
        # La página pedida ya no existe (se atendieron las de la última): llega la última que hay
        self.assertEqual(self.get(f"{URL}/atenciones/pendientes?por_pagina=3&pagina=9").json()["pagina"], 2)
        self.assertEqual(self.get(f"{URL}/atenciones/pendientes?por_pagina=5").status_code, 400)

    def crear_socio_en_bd(self):
        self.entrar(self.cuenta)
        otro = self.crear_socio(dni="11223344", correo="lucia@gmail.com", nombres="Lucía")
        self.entrar(self.recepcion)
        return otro

    def test_genera_el_qr_y_ve_cuando_el_socio_lo_escanea(self):
        self.solicitud()
        respuesta = self.post(f"{URL}/atenciones/atencion0000001/qr")
        self.assertEqual(respuesta.status_code, 201, respuesta.content)
        cuerpo = respuesta.json()
        self.assertTrue(cuerpo["svg"].startswith("<svg"))
        self.assertEqual(cuerpo["segundos"], 15 * 60)  # parámetro Vigencia del pase médico (15 por defecto)
        guardado = connection.database["atenciones_clinica"].find_one()["qr"]
        self.assertEqual(guardado["generado_por_nombre"], self.recepcion.nombre_completo)
        self.assertNotIn("token", guardado)  # solo el hash
        self.assertIsNotNone(self.get(f"{URL}/atenciones/atencion0000001").json()["qr_vigente_hasta"])

        # La recepción vuelve a generar: el QR anterior deja de servir
        self.post(f"{URL}/atenciones/atencion0000001/qr")
        self.assertNotEqual(connection.database["atenciones_clinica"].find_one()["qr"]["token_hash"],
                            guardado["token_hash"])

    def test_el_token_del_qr_es_el_que_valida_la_app(self):
        self.solicitud()
        with mock.patch("clinicas.aplicacion.atenciones.secrets.token_urlsafe", return_value="token-fijo"):
            self.post(f"{URL}/atenciones/atencion0000001/qr")
        self.escanear("token-fijo")
        estado = self.get(f"{URL}/atenciones/atencion0000001").json()
        self.assertEqual(estado["estado"], "atendida")
        self.assertEqual(estado["atendida_por"], self.recepcion.nombre_completo)
        self.assertEqual(self.post(f"{URL}/atenciones/atencion0000001/qr").json()["codigo"],
                         "OPERACION_NO_PERMITIDA")  # ya atendida
        self.assertEqual(self.get(f"{URL}/atenciones/pendientes").json()["resultados"], [])
        self.assertEqual(self.get(f"{URL}/atenciones").json()["total"], 1)  # atenciones de hoy

    def test_la_vigencia_del_qr_sale_del_parametro(self):
        self.entrar(self.cuenta)
        self.patch(f"{URL_PARAMETROS}/pase_medico_vigencia_minutos", {"valor": 5})
        self.entrar(self.recepcion)
        self.solicitud()
        self.assertEqual(self.post(f"{URL}/atenciones/atencion0000001/qr").json()["segundos"], 300)

    def test_fuera_de_horario_no_genera_el_qr(self):
        self.solicitud()
        Clinica.objects.filter(pk=self.clinica.pk).update(horario=semana(None, None, None))
        respuesta = self.post(f"{URL}/atenciones/atencion0000001/qr")
        self.assertEqual(respuesta.status_code, 409)
        self.assertIn("fuera de su horario", respuesta.json()["message"])
        self.assertNotIn("qr", connection.database["atenciones_clinica"].find_one())

    def test_solicitud_vencida_o_de_otra_clinica(self):
        self.solicitud(vence_en=timezone.now() - timedelta(minutes=1))
        self.assertEqual(self.post(f"{URL}/atenciones/atencion0000001/qr").status_code, 409)
        self.assertEqual(self.get(f"{URL}/atenciones/noexiste0000000").status_code, 404)

    def test_el_recepcionista_no_gestiona_recepcionistas_ni_edita_la_clinica(self):
        self.assertEqual(self.get(f"{URL}/recepcionistas").status_code, 403)
        self.assertEqual(self.patch(URL, {"telefono": "987654321"}).status_code, 403)
        self.assertEqual(self.get(URL).status_code, 200)  # pero sí la ve

    def test_el_personal_del_gimnasio_no_entra_a_la_recepcion(self):
        self.entrar(self.cuenta)
        self.assertEqual(self.get(f"{URL}/atenciones/pendientes").status_code, 403)


class AdministradorClinicaTests(PruebaClinicaPersonal):
    def setUp(self):
        super().setUp()
        self.entrar(self.admin_clinica)

    def test_edita_solo_telefono_correo_horario_y_guia(self):
        respuesta = self.patch(URL, {"telefono": "987654321", "requisitos": ["Ayuno de 12 horas"],
                                     "nombre": "Otro nombre", "ruc": "20999999999"})
        self.assertEqual(respuesta.status_code, 200, respuesta.content)
        self.clinica.refresh_from_db()
        self.assertEqual(self.clinica.telefono, "987654321")
        self.assertEqual(self.clinica.requisitos, ["Ayuno de 12 horas"])
        self.assertEqual(self.clinica.nombre, "Clínica Vida Sana")  # el nombre y el RUC no cambian aquí
        self.assertEqual(self.clinica.ruc, "20100047218")

    def test_registra_y_gestiona_recepcionistas_de_su_clinica(self):
        respuesta = self.post(f"{URL}/recepcionistas", {"nombres": "Rosa", "apellidos": "Quispe", "dni": "55667788",
                                                        "correo": "rosa@vidasana.pe"})
        self.assertEqual(respuesta.status_code, 201, respuesta.content)
        self.assertEqual(respuesta.json()["cargo"], "recepcionista")
        nueva = Administrador.objects.get(correo="rosa@vidasana.pe")
        self.assertEqual((nueva.rol, nueva.clinica_id), (Rol.RECEPCIONISTA_CLINICA, self.clinica.pk))
        lista = self.get(f"{URL}/recepcionistas").json()
        self.assertEqual(len(lista), 2)
        identificador = respuesta.json()["identificador"]
        self.assertEqual(self.patch(f"{URL}/recepcionistas/{identificador}/estado", {"activo": False}).json()["estado"],
                         "inactivo")
        self.assertEqual(self.patch(f"{URL}/recepcionistas/{identificador}", {"rol": "administrador_gimnasio",
                                                                              "nombres": "Rosa María"}).status_code, 200)
        nueva.refresh_from_db()
        self.assertEqual((nueva.nombres, nueva.rol), ("Rosa María", Rol.RECEPCIONISTA_CLINICA))  # el rol no cambia
        self.assertEqual(self.delete(f"{URL}/recepcionistas/{identificador}").status_code, 204)

    def test_no_toca_al_personal_de_otra_clinica_ni_del_gimnasio(self):
        self.assertEqual(self.delete(f"{URL}/recepcionistas/{self.cuenta.identificador}").status_code, 404)

    def test_historial_por_rango_y_resumen(self):
        self.solicitud(estado="atendida")
        self.solicitud(socio=None, codigo="atencion0000003")  # misma persona, otra pendiente (en la base de prueba)
        resumen = self.get(f"{URL}/resumen").json()
        personas = resumen.pop("personas")
        self.assertEqual(resumen, {"pendientes": 1, "atendidas_hoy": 1, "atendidas_semana": 1})
        # Los socios de cada tarjeta, con lo único que la clínica ve: nombre y DNI
        self.assertEqual(personas["pendientes"]["total"], 1)
        self.assertEqual(personas["atendidas_hoy"]["lista"][0]["detalle"], f"DNI {self.socio['dni']}")
        self.assertEqual(set(personas["atendidas_hoy"]["lista"][0]), {"identificador", "nombre", "detalle"})
        ayer = (self.hoy - timedelta(days=1)).isoformat()
        self.assertEqual(self.get(f"{URL}/atenciones?desde={ayer}&hasta={ayer}").json()["total"], 0)
        manana = (self.hoy + timedelta(days=1)).isoformat()
        self.assertIn("hasta", self.get(f"{URL}/atenciones?hasta={manana}").json()["errors"])
        historial = self.get(f"{URL}/atenciones").json()
        self.assertEqual((historial["total"], historial["desde"], historial["hasta"]), (1, 1, 1))


class EstadisticasClinicaTests(PruebaClinicaPersonal):
    """Inicio del administrador de la clínica y su lista de socios atendidos."""

    def setUp(self):
        super().setUp()
        self.entrar(self.cuenta)
        self.otro = self.crear_socio(dni="11223344", correo="lucia@gmail.com", nombres="Lucía")
        self.entrar(self.admin_clinica)
        hoy_10 = timezone.make_aware(datetime.combine(self.hoy, time(10, 15)))
        self.atendida("atencion0000001", hoy_10)
        self.atendida("atencion0000002", hoy_10 - timedelta(days=1, hours=1), por=self.admin_clinica)
        self.atendida("atencion0000003", hoy_10 + timedelta(minutes=30), socio=self.otro)
        self.atendida("atencion0000004", hoy_10 - timedelta(days=8))  # periodo anterior de 7 días
        self.solicitud(codigo="atencion0000005")

    def test_indicadores_frente_al_periodo_anterior(self):
        panel = self.get(f"{URL}/panel").json()
        self.assertEqual((panel["dias"], panel["pendientes"], panel["atendidas_hoy"]), (7, 1, 2))
        self.assertEqual(panel["atenciones"], {"total": 3, "anterior": 1, "variacion": 67})
        self.assertEqual(panel["socios"], {"total": 2, "anterior": 1, "variacion": 50})
        # Socios de las tarjetas: el último atendido primero y cada uno una vez
        self.assertEqual(panel["personas"]["periodo"]["total"], 2)
        self.assertEqual([p["nombre"] for p in panel["personas"]["periodo"]["lista"]],
                         [self.otro["nombre_completo"], self.socio["nombre_completo"]])
        self.assertEqual(panel["personas"]["atendidas_hoy"]["total"], 2)
        self.assertEqual(panel["personas"]["pendientes"]["total"], 1)

    def test_atenciones_por_dia_hora_y_recepcionista(self):
        panel = self.get(f"{URL}/panel").json()
        self.assertEqual(len(panel["por_dia"]), 7)
        self.assertEqual(panel["por_dia"][-1], {"fecha": self.hoy.isoformat(),
                                                "etiqueta": f"{self.hoy.day} {MESES_CORTOS[self.hoy.month - 1]}",
                                                "total": 2})
        self.assertEqual(panel["por_dia"][-2]["total"], 1)
        self.assertEqual(panel["por_hora"], [{"hora": 9, "etiqueta": "09:00", "total": 1},
                                             {"hora": 10, "etiqueta": "10:00", "total": 2}])
        self.assertEqual(panel["por_recepcionista"], [
            {"nombre": self.recepcion.nombre_completo, "total": 2},
            {"nombre": self.admin_clinica.nombre_completo, "total": 1}])
        self.assertEqual([fila["codigo"] for fila in panel["ultimas"]],
                         ["atencion0000003", "atencion0000001", "atencion0000002", "atencion0000004"])
        self.assertEqual(self.get(f"{URL}/panel?dias=90").json()["atenciones"]["total"], 4)
        self.assertEqual(self.get(f"{URL}/panel?dias=15").status_code, 400)

    def test_sugiere_el_periodo_que_llega_a_la_ultima_atencion(self):
        self.assertEqual(self.get(f"{URL}/panel").json()["periodo_con_atenciones"], 7)
        # Solo queda la de hace 8 días: los últimos 7 salen vacíos y el de 30 la incluye
        atenciones._coleccion().delete_many({"codigo": {"$ne": "atencion0000004"}, "estado": "atendida"})
        panel = self.get(f"{URL}/panel").json()
        self.assertEqual((panel["atenciones"]["total"], panel["periodo_con_atenciones"]), (0, 30))
        atenciones._coleccion().delete_many({"estado": "atendida"})
        self.assertIsNone(self.get(f"{URL}/panel").json()["periodo_con_atenciones"])

    def test_socios_atendidos_con_sus_visitas(self):
        lista = self.get(f"{URL}/socios").json()
        self.assertEqual(lista["total"], 2)
        primero, segundo = lista["resultados"]
        self.assertEqual((primero["socio"]["dni"], primero["visitas"]), ("11223344", 1))
        self.assertEqual((segundo["socio"]["dni"], segundo["visitas"]), ("45678912", 3))
        self.assertEqual(self.get(f"{URL}/socios?dni=1122").json()["total"], 1)
        ayer = (self.hoy - timedelta(days=1)).isoformat()
        filtrada = self.get(f"{URL}/socios?desde={ayer}&hasta={ayer}").json()
        self.assertEqual([(fila["socio"]["dni"], fila["visitas"]) for fila in filtrada["resultados"]],
                         [("45678912", 1)])

        visitas = self.get(f"{URL}/socios/{segundo['socio']['identificador']}").json()
        self.assertEqual(visitas["socio"]["dni"], "45678912")
        self.assertEqual(visitas["total"], 3)
        self.assertEqual(visitas["resultados"][1]["atendida_por"], self.admin_clinica.nombre_completo)

    def test_no_ve_socios_que_no_se_atendieron_en_su_clinica(self):
        self.entrar(self.cuenta)
        nuevo = self.crear_socio(dni="22334455", correo="ana@gmail.com", nombres="Ana")
        self.entrar(self.admin_clinica)
        self.assertEqual(self.get(f"{URL}/socios/{nuevo['identificador']}").status_code, 404)
        self.assertEqual(self.get(f"{URL}/socios/no-existe").status_code, 404)
