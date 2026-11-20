"""
Pruebas de integración del personal de la clínica: recepción (pendientes por DNI, QR y estado), su clínica y sus
recepcionistas. Las solicitudes de atención las crea el back del socio en atenciones_clinica: aquí se insertan con
la misma forma.
"""
import hashlib
from datetime import timedelta
from unittest import mock

from django.db import connection
from django.utils import timezone

from clinicas.persistencia.models import Clinica
from clinicas.tests.test_api import CLINICA, URL_CLINICAS
from cuenta.dominio.roles import Rol
from cuenta.persistencia.models import Administrador
from cuenta.tests import datos
from parametros.tests.test_api import URL_PARAMETROS
from socios.persistencia.models import Socio
from socios.tests.test_api import PruebaSociosApi

URL = "/api/v1/clinica"


class PruebaClinicaPersonal(PruebaSociosApi):
    def setUp(self):
        super().setUp()  # como administración general
        connection.database["atenciones_clinica"].delete_many({})  # colección del back del socio
        respuesta = self.post(URL_CLINICAS, CLINICA)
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
        self.assertEqual(resumen, {"pendientes": 1, "atendidas_hoy": 1, "atendidas_semana": 1})
        ayer = (self.hoy - timedelta(days=1)).isoformat()
        self.assertEqual(self.get(f"{URL}/atenciones?desde={ayer}&hasta={ayer}").json()["total"], 0)
        manana = (self.hoy + timedelta(days=1)).isoformat()
        self.assertIn("hasta", self.get(f"{URL}/atenciones?hasta={manana}").json()["errors"])
        historial = self.get(f"{URL}/atenciones").json()
        self.assertEqual((historial["total"], historial["desde"], historial["hasta"]), (1, 1, 1))
