"""
Pruebas de integración de la API de clínicas afiliadas (HU-010).

Recorren la petición completa contra la base de pruebas. Usan la base común de las pruebas de sedes
(administrador general con sesión, fotos en una carpeta temporal y logs silenciados).
"""
import logging
from datetime import datetime, timedelta
from unittest import mock
from zoneinfo import ZoneInfo

from bitacora.persistencia.models import RegistroBitacora, TipoEvento
from clinicas.dominio import horarios, ruc
from clinicas.dominio.constantes import DIAS, PASO_QR
from clinicas.persistencia.models import Clinica
from cuenta.dominio.roles import Rol
from cuenta.tests import datos
from sedes.tests.test_api import PruebaSedesApi, imagen

URL_CLINICAS = "/api/v1/clinicas"
CLAVES_CLINICA = {
    "identificador", "nombre", "ruc", "descripcion", "direccion", "departamento", "provincia", "distrito", "latitud",
    "longitud", "telefono", "correo", "horario", "horario_resumen", "requisitos", "guia", "activa", "abierta_ahora",
    "proxima_apertura", "foto_url",
    "jefes", "recepcionistas", "fecha_creacion",
}


def semana(lunes_a_viernes=("08:00", "18:00"), sabado=("08:00", "13:00"), domingo=None):
    dias = []
    for dia in DIAS:
        horas = {"sabado": sabado, "domingo": domingo}.get(dia, lunes_a_viernes)
        dias.append({"dia": dia, "abierto": horas is not None, "apertura": horas[0] if horas else "",
                     "cierre": horas[1] if horas else ""})
    return dias


CLINICA = {
    "nombre": "  Clínica   Vida Sana ",
    "ruc": "20100047218",
    "descripcion": "Chequeo general para socios",
    "direccion": "Av. Arequipa 1200",
    "departamento": "Lima",
    "provincia": "lima",
    "distrito": "lince",
    "latitud": -12.0849,
    "longitud": -77.0353,
    "telefono": "01 444 5555",
    "correo": "Contacto@VidaSana.pe",
    "horario": semana(),
    "requisitos": ["Ayuno de 8 horas", "  Llevar   DNI "],
}


def url(clinica, accion=""):
    identificador = clinica["identificador"] if isinstance(clinica, dict) else clinica.identificador
    return f"{URL_CLINICAS}/{identificador}{accion}"


class PruebaClinicasApi(PruebaSedesApi):
    @classmethod
    def setUpClass(cls):
        super().setUpClass()
        cls.enterClassContext(mock.patch.object(logging.getLogger("clinicas"), "disabled", True))

    def crear_clinica(self, **cambios):
        respuesta = self.post(URL_CLINICAS, {**CLINICA, **cambios})
        self.assertEqual(respuesta.status_code, 201, respuesta.content)
        return respuesta.json()


class RucTests(PruebaClinicasApi):
    def test_digito_verificador(self):
        self.assertTrue(ruc.es_valido("20100047218"))
        self.assertTrue(ruc.es_valido("10464646464"))
        self.assertFalse(ruc.es_valido("20100047219"))  # dígito verificador errado
        self.assertFalse(ruc.es_valido("30100047218"))  # prefijo inexistente
        self.assertFalse(ruc.es_valido("2010004721"))


class HorarioTests(PruebaClinicasApi):
    def test_resumen_agrupa_los_dias_seguidos(self):
        self.assertEqual(horarios.resumen(semana()), "Lun – Vie 08:00–18:00 · Sáb 08:00–13:00")
        self.assertEqual(horarios.resumen(semana(sabado=None)), "Lun – Vie 08:00–18:00")
        self.assertEqual(horarios.resumen(semana(sabado=("08:00", "18:00"), domingo=("08:00", "18:00"))),
                         "Lun – Dom 08:00–18:00")

    def test_abierta_desde_la_apertura_hasta_antes_del_cierre(self):
        lima = ZoneInfo("America/Lima")
        lunes = datetime(2026, 11, 30, tzinfo=lima)  # lunes
        horario = semana(lunes_a_viernes=("07:00", "19:00"))
        self.assertFalse(horarios.abierta(horario, lunes.replace(hour=6, minute=59)))
        self.assertTrue(horarios.abierta(horario, lunes.replace(hour=7)))
        self.assertTrue(horarios.abierta(horario, lunes.replace(hour=18, minute=59)))
        self.assertFalse(horarios.abierta(horario, lunes.replace(hour=19)))  # ya cerró
        self.assertFalse(horarios.abierta(horario, (lunes + timedelta(days=6)).replace(hour=10)))  # domingo cerrado
        self.assertTrue(horarios.abierta(horario, (lunes + timedelta(days=5)).replace(hour=12)))  # sábado 08:00–13:00
        mal = [{**dia, "cierre": "x"} for dia in horario]
        self.assertFalse(horarios.abierta(mal, lunes.replace(hour=10)))

    def test_dice_cuando_vuelve_a_abrir(self):
        lunes = datetime(2026, 11, 30, tzinfo=ZoneInfo("America/Lima"))
        horario = semana(lunes_a_viernes=("07:00", "19:00"))
        self.assertEqual(horarios.proxima_apertura(horario, lunes.replace(hour=10)), "")  # atiende ahora
        self.assertEqual(horarios.proxima_apertura(horario, lunes.replace(hour=3)), "Abre hoy a las 07:00")
        self.assertEqual(horarios.proxima_apertura(horario, lunes.replace(hour=20)), "Abre mañana a las 07:00")
        sabado = (lunes + timedelta(days=5)).replace(hour=14)  # ya cerró; el domingo no atiende
        self.assertEqual(horarios.proxima_apertura(horario, sabado), "Abre el lunes a las 07:00")
        self.assertEqual(horarios.proxima_apertura(semana(lunes_a_viernes=None, sabado=None), lunes), "")

    def test_la_api_dice_si_atiende_ahora(self):
        clinica = self.crear_clinica(horario=semana(lunes_a_viernes=("07:00", "19:00")))
        for hora, esperado in ((10, True), (19, False)):
            momento = datetime(2026, 11, 30, hora, tzinfo=ZoneInfo("America/Lima"))
            with mock.patch("clinicas.api.serializers.timezone.localtime", return_value=momento):
                respuesta = self.get(url(clinica))
            self.assertIs(respuesta.json()["abierta_ahora"], esperado, hora)


class AltaClinicaApiTests(PruebaClinicasApi):
    def test_registra_la_clinica_con_su_guia_y_horario(self):
        clinica = self.crear_clinica()
        self.assertEqual(set(clinica), CLAVES_CLINICA)
        self.assertEqual(clinica["nombre"], "Clínica Vida Sana")
        self.assertEqual((clinica["provincia"], clinica["distrito"]), ("Lima", "Lince"))
        self.assertEqual(clinica["telefono"], "014445555")
        self.assertEqual(clinica["correo"], "contacto@vidasana.pe")
        self.assertEqual(clinica["requisitos"], ["Ayuno de 8 horas", "Llevar DNI"])
        self.assertEqual(clinica["guia"], [PASO_QR, "Ayuno de 8 horas", "Llevar DNI"])
        self.assertEqual(clinica["horario_resumen"], "Lun – Vie 08:00–18:00 · Sáb 08:00–13:00")
        self.assertEqual(clinica["horario"][6], {"dia": "domingo", "abierto": False, "apertura": "", "cierre": ""})
        self.assertTrue(clinica["activa"])
        self.assertEqual((clinica["jefes"], clinica["recepcionistas"]), ([], 0))
        self.assertTrue(RegistroBitacora.objects.filter(tipo=TipoEvento.ALTA_CLINICA).exists())

    def test_rechaza_un_ruc_invalido_o_repetido(self):
        respuesta = self.post(URL_CLINICAS, {**CLINICA, "ruc": "20100047219"})
        self.assertEqual(respuesta.status_code, 400)
        self.assertIn("ruc", respuesta.json()["errors"])
        self.crear_clinica()
        respuesta = self.post(URL_CLINICAS, {**CLINICA, "nombre": "Otra"})
        self.assertEqual(respuesta.status_code, 409)
        self.assertEqual(respuesta.json()["codigo"], "DATO_DUPLICADO")

    def test_valida_el_horario(self):
        horario = semana()
        horario[0] = {"dia": "lunes", "abierto": True, "apertura": "18:00", "cierre": "08:00"}
        respuesta = self.post(URL_CLINICAS, {**CLINICA, "horario": horario})
        self.assertEqual(respuesta.status_code, 400)
        self.assertIn("lunes", respuesta.json()["errors"]["horario"][0])
        cerrado = [{"dia": dia, "abierto": False} for dia in DIAS]
        respuesta = self.post(URL_CLINICAS, {**CLINICA, "horario": cerrado})
        self.assertEqual(respuesta.json()["errors"]["horario"], ["Marca al menos un día de atención."])
        respuesta = self.post(URL_CLINICAS, {**CLINICA, "horario": semana()[:5]})
        self.assertIn("horario", respuesta.json()["errors"])

    def test_valida_la_guia(self):
        respuesta = self.post(URL_CLINICAS, {**CLINICA, "requisitos": ["DNI", "dni"]})
        self.assertEqual(respuesta.json()["errors"]["requisitos"], ["Hay requisitos repetidos."])
        respuesta = self.post(URL_CLINICAS, {**CLINICA, "requisitos": [f"Requisito {n}" for n in range(16)]})
        self.assertIn("requisitos", respuesta.json()["errors"])

    def test_valida_el_ubigeo(self):
        respuesta = self.post(URL_CLINICAS, {**CLINICA, "distrito": "Ventanilla"})
        self.assertEqual(respuesta.status_code, 400)
        self.assertIn("distrito", respuesta.json()["errors"])


class EdicionClinicaApiTests(PruebaClinicasApi):
    def setUp(self):
        super().setUp()
        self.clinica = self.crear_clinica()

    def test_edita_la_afiliacion_y_lo_registra(self):
        respuesta = self.patch(url(self.clinica), {"nombre": "Clínica Vida Plena", "descripcion": "Chequeos"})
        self.assertEqual(respuesta.status_code, 200, respuesta.content)
        self.assertEqual(respuesta.json()["nombre"], "Clínica Vida Plena")
        evento = RegistroBitacora.objects.get(tipo=TipoEvento.CAMBIO_DATOS_CLINICA)
        self.assertEqual(evento.valor_nuevo, "Cambió: nombre, descripción")

    def test_el_contacto_el_horario_y_la_guia_los_mantiene_la_clinica(self):
        respuesta = self.patch(url(self.clinica), {"telefono": "987654321", "horario": semana(sabado=None),
                                                   "requisitos": [], "nombre": "Otra"})
        self.assertEqual(respuesta.status_code, 400)
        self.assertEqual(set(respuesta.json()["errors"]), {"telefono", "horario", "requisitos"})
        self.assertIn("la propia clínica", respuesta.json()["errors"]["horario"][0])
        guardada = self.get(url(self.clinica)).json()
        self.assertEqual((guardada["nombre"], guardada["telefono"]), ("Clínica Vida Sana", "014445555"))

    def test_sin_cambios_no_registra(self):
        self.patch(url(self.clinica), {"nombre": "Clínica Vida Sana"})
        self.assertFalse(RegistroBitacora.objects.filter(tipo=TipoEvento.CAMBIO_DATOS_CLINICA).exists())

    def test_su_historial_esta_en_la_bitacora(self):
        self.patch(url(self.clinica), {"descripcion": "Chequeos"})
        self.patch(url(self.clinica, "/estado"), {"activa": False})
        respuesta = self.get(f"/api/v1/reportes/actividad?registro={self.clinica['identificador']}&modulo=clinicas")
        self.assertEqual(respuesta.status_code, 200)
        acciones = [fila[2] for fila in respuesta.json()["tabla"]["filas"]]
        self.assertEqual(acciones, ["Desactivó la clínica Clínica Vida Sana",
                                    "Actualizó la clínica Clínica Vida Sana (descripción)",
                                    "Registró la clínica Clínica Vida Sana"])


class EstadoYEliminarClinicaApiTests(PruebaClinicasApi):
    def setUp(self):
        super().setUp()
        self.clinica = self.crear_clinica()

    def pk(self):
        return Clinica.objects.get(codigo=self.clinica["identificador"].rsplit("-", 1)[-1]).pk

    def asignar_jefe(self):
        return datos.guardar(datos.administrador_clinica(clinica_id=self.pk(), dni="55667788"))

    def asignar_recepcionista(self):
        return datos.guardar(datos.administrador(correo="recepcion@vidasana.pe", dni="44556677",
                                                 rol=Rol.RECEPCIONISTA_CLINICA, clinica_id=self.pk()))

    def test_desactiva_y_reactiva(self):
        self.assertFalse(self.patch(url(self.clinica, "/estado"), {"activa": False}).json()["activa"])
        self.assertTrue(self.patch(url(self.clinica, "/estado"), {"activa": True}).json()["activa"])

    def test_desactivada_su_personal_no_entra_hasta_reactivarla(self):
        jefe = self.asignar_jefe()
        token_jefe = self.entrar(jefe)["token_acceso"]
        self.entrar(self.cuenta)

        self.assertEqual(self.patch(url(self.clinica, "/estado"), {"activa": False}).status_code, 200)

        self.autenticar(token_jefe)
        self.assertEqual(self.get(datos.URL_SESION).status_code, 401)  # su sesión abierta se cerró
        respuesta = self.iniciar_sesion(jefe.correo, datos.CONTRASENA_VALIDA)
        self.assertEqual((respuesta.status_code, respuesta.json()["codigo"]), (403, "CLINICA_INACTIVA"))
        self.autenticar(None)
        self.entrar(self.cuenta)
        self.patch(url(self.clinica, "/estado"), {"activa": True})
        self.assertEqual(self.iniciar_sesion(jefe.correo, datos.CONTRASENA_VALIDA).status_code, 200)

    def test_muestra_sus_jefes_y_solo_cuantos_recepcionistas_tiene(self):
        jefe = self.asignar_jefe()
        self.asignar_recepcionista()
        clinica = self.get(url(self.clinica)).json()
        self.assertEqual(clinica["jefes"], [{"identificador": jefe.identificador, "nombre": jefe.nombre_completo,
                                             "estado": "activo"}])
        self.assertEqual(clinica["recepcionistas"], 1)

    def test_con_jefe_no_se_elimina(self):
        self.asignar_jefe()
        respuesta = self.delete(url(self.clinica))
        self.assertEqual(respuesta.status_code, 409)
        self.assertIn("jefe de clínica", respuesta.json()["message"])

    def test_con_recepcionistas_no_se_elimina_sino_que_se_desactiva(self):
        self.asignar_recepcionista()
        respuesta = self.delete(url(self.clinica))
        self.assertEqual(respuesta.status_code, 409)
        self.assertIn("Desactívala", respuesta.json()["message"])

    def test_elimina_una_registrada_por_error(self):
        self.assertEqual(self.delete(url(self.clinica)).status_code, 204)
        self.assertEqual(self.get(URL_CLINICAS).json(), [])
        self.assertTrue(Clinica.objects.filter(eliminada=True).exists())
        self.crear_clinica()  # el RUC queda libre

    def test_foto(self):
        respuesta = self.cliente.put(url(self.clinica, "/foto"), {"foto": imagen()}, format="multipart")
        self.assertEqual(respuesta.status_code, 200, respuesta.content)
        foto_url = respuesta.json()["foto_url"]
        self.assertIn("/api/v1/archivos/clinicas/", foto_url)
        self.autenticar(None)
        self.assertEqual(self.get(foto_url.replace("http://testserver", "")).status_code, 200)


class AlcanceClinicasApiTests(PruebaClinicasApi):
    def setUp(self):
        super().setUp()
        self.principal = self.crear()
        surco = self.crear(nombre="PikaFit Surco")
        self.admin_surco = self.admin_de(surco)
        self.clinica = self.crear_clinica()

    def test_el_jefe_de_sede_consulta_con_sus_jefes_pero_sin_historial(self):
        self.entrar(self.admin_surco)
        lista = self.get(URL_CLINICAS).json()
        self.assertEqual([clinica["nombre"] for clinica in lista], ["Clínica Vida Sana"])
        self.assertEqual(lista[0]["jefes"], [])
        self.assertEqual(self.get(url(self.clinica)).status_code, 200)
        # La bitácora (Reportes > Actividad) es de la gerencia general
        self.assertEqual(self.get(f"/api/v1/reportes/actividad?registro={self.clinica['identificador']}").status_code,
                         403)

    def test_el_admin_de_sede_no_modifica(self):
        self.entrar(self.admin_surco)
        self.assertEqual(self.post(URL_CLINICAS, {**CLINICA, "ruc": "20601123453"}).status_code, 403)
        self.assertEqual(self.patch(url(self.clinica), {"telefono": "987654321"}).status_code, 403)
        self.assertEqual(self.patch(url(self.clinica, "/estado"), {"activa": False}).status_code, 403)
        self.assertEqual(self.delete(url(self.clinica)).status_code, 403)

    def test_el_personal_de_clinica_no_entra(self):
        self.entrar(datos.guardar(datos.administrador_clinica(dni="99887766")))
        self.assertEqual(self.get(URL_CLINICAS).status_code, 403)

    def test_inicio_cuenta_las_clinicas_y_su_actividad(self):
        resumen = self.get("/api/v1/panel/resumen").json()
        self.assertEqual(resumen["estadisticas"]["clinicas_afiliadas"], 1)
        acciones = [item["accion"] for item in resumen["actividad_reciente"]]
        self.assertIn("Registró la clínica Clínica Vida Sana", acciones)

    def test_la_sesion_del_personal_de_clinica_trae_su_clinica(self):
        pk = Clinica.objects.get().pk
        cuenta = datos.guardar(datos.administrador_clinica(clinica_id=pk, dni="99887766"))
        organizacion = self.entrar(cuenta)["usuario"]["organizacion"]
        self.assertEqual(organizacion["tipo"], "clinica")
        self.assertEqual(organizacion["clinica"]["nombre"], "Clínica Vida Sana")
