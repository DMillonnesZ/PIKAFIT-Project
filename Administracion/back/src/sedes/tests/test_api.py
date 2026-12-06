"""
Pruebas de integración de la API de sedes (HU-010) y del alcance por sede (HU-006).

Recorren la petición completa contra la base de pruebas. Usan la base común de las pruebas de cuenta
(hasher rápido, correos en mail.outbox y logs silenciados). Las fotos se guardan en una carpeta temporal.
"""
import logging
import shutil
import tempfile
from io import BytesIO
from pathlib import Path
from unittest import mock

from django.core.files.uploadedfile import SimpleUploadedFile
from django.test import override_settings
from PIL import Image

from bitacora.persistencia.models import RegistroBitacora, TipoEvento
from cuenta.dominio.roles import Cargo
from cuenta.tests import datos
from cuenta.tests.test_api import PruebaApi
from sedes.dominio import ubigeo
from sedes.dominio.constantes import DEPARTAMENTOS
from sedes.persistencia.models import Sede

URL_SEDES = "/api/v1/sedes"
CLAVES_SEDE = {
    "identificador", "nombre", "descripcion", "direccion", "departamento", "provincia", "distrito", "latitud",
    "longitud", "telefono", "telefono_secundario", "correo", "hora_apertura", "hora_cierre", "activa", "principal",
    "foto_url", "administradores", "fecha_creacion",
}
SEDE = {
    "nombre": "  PikaFit   Miraflores ",
    "descripcion": "Sede con piscina",
    "direccion": "Av. Larco 123",
    "departamento": "Lima",
    "provincia": "Lima",
    "distrito": "Miraflores",
    "latitud": -12.1211,
    "longitud": -77.0297,
    "telefono": "987 654 321",
    "correo": "Miraflores@PikaFit.pe",
    "hora_apertura": "06:00",
    "hora_cierre": "22:00",
}


def url(sede, accion=""):
    identificador = sede["identificador"] if isinstance(sede, dict) else sede.identificador
    return f"{URL_SEDES}/{identificador}{accion}"


def imagen(formato="JPEG", tamano=(2400, 1200), nombre="foto.jpg"):
    contenido = BytesIO()
    Image.new("RGB", tamano, (200, 80, 40)).save(contenido, formato)
    return SimpleUploadedFile(nombre, contenido.getvalue(), content_type="image/jpeg")


class PruebaSedesApi(PruebaApi):
    @classmethod
    def setUpClass(cls):
        super().setUpClass()
        cls.media = tempfile.mkdtemp()
        cls.enterClassContext(override_settings(MEDIA_ROOT=cls.media))
        for nombre in ("sedes", "personal"):
            cls.enterClassContext(mock.patch.object(logging.getLogger(nombre), "disabled", True))

    @classmethod
    def tearDownClass(cls):
        shutil.rmtree(cls.media, ignore_errors=True)
        super().tearDownClass()

    def setUp(self):
        super().setUp()  # self.cuenta: administrador del gimnasio sin sede (general)
        self.entrar(self.cuenta)

    def entrar(self, cuenta):
        respuesta = self.iniciar_sesion(cuenta.correo, datos.CONTRASENA_VALIDA)
        self.assertEqual(respuesta.status_code, 200, respuesta.content)
        self.autenticar(respuesta.json()["token_acceso"])
        return respuesta.json()

    def patch(self, ruta, cuerpo):
        return self.cliente.patch(ruta, cuerpo, format="json")

    def crear(self, **cambios):
        respuesta = self.post(URL_SEDES, {**SEDE, **cambios})
        self.assertEqual(respuesta.status_code, 201, respuesta.content)
        return respuesta.json()

    def admin_de(self, sede, correo="sede.admin@pikafit.pe", dni="22334455"):
        """Administrador del gimnasio asignado a la sede (guardado directo en la base)."""
        pk = Sede.objects.get(codigo=sede["identificador"].rsplit("-", 1)[-1]).pk
        return datos.guardar(datos.administrador(correo=correo, dni=dni, sede_id=pk))

    def subir_foto(self, sede, archivo):
        return self.cliente.put(url(sede, "/foto"), {"foto": archivo}, format="multipart")


class AltaSedeApiTests(PruebaSedesApi):
    def test_crea_la_primera_sede_como_principal_y_normaliza_los_datos(self):
        sede = self.crear()
        self.assertEqual(set(sede), CLAVES_SEDE)
        self.assertEqual(sede["nombre"], "PikaFit Miraflores")
        self.assertEqual(sede["telefono"], "987654321")
        self.assertEqual(sede["correo"], "miraflores@pikafit.pe")
        self.assertEqual(sede["hora_apertura"], "06:00")
        self.assertTrue(sede["principal"])
        self.assertTrue(sede["activa"])
        self.assertIsNone(sede["foto_url"])
        self.assertTrue(sede["identificador"].startswith("pikafit-miraflores-"))
        self.assertEqual(RegistroBitacora.objects.filter(tipo=TipoEvento.ALTA_SEDE).count(), 1)

    def test_la_segunda_sede_no_es_principal(self):
        self.crear()
        segunda = self.crear(nombre="PikaFit Surco")
        self.assertFalse(segunda["principal"])
        nombres = [sede["nombre"] for sede in self.get(URL_SEDES).json()]
        self.assertEqual(nombres, ["PikaFit Miraflores", "PikaFit Surco"])  # la principal primero

    def test_rechaza_un_nombre_repetido_sin_importar_mayusculas(self):
        self.crear()
        respuesta = self.post(URL_SEDES, {**SEDE, "nombre": "pikafit miraflores"})
        self.assertEqual(respuesta.status_code, 409)
        self.assertEqual(respuesta.json()["codigo"], "DATO_DUPLICADO")
        self.assertIn("nombre", respuesta.json()["errors"])

    def test_valida_los_campos(self):
        respuesta = self.post(URL_SEDES, {
            **SEDE, "nombre": "", "departamento": "Narnia", "telefono": "12", "correo": "no-es-correo",
            "hora_apertura": "22:00", "hora_cierre": "06:00",
        })
        self.assertEqual(respuesta.status_code, 400)
        errores = respuesta.json()["errors"]
        self.assertTrue({"nombre", "departamento", "telefono", "correo"} <= set(errores), errores)

    def test_el_telefono_tiene_9_digitos_y_el_51_es_opcional(self):
        for invalido in ("98765432a", "98765432", "9876543210", "+51 9876 5432"):
            respuesta = self.post(URL_SEDES, {**SEDE, "telefono": invalido})
            self.assertEqual(respuesta.status_code, 400, invalido)
            self.assertEqual(respuesta.json()["errors"]["telefono"], ["El teléfono debe tener 9 dígitos."])
        respuesta = self.post(URL_SEDES, {**SEDE, "telefono": "+51 987 654 321"})
        self.assertEqual(respuesta.status_code, 201, respuesta.json())
        self.assertEqual(respuesta.json()["telefono"], "987654321")

    def test_el_horario_de_cierre_va_despues_de_la_apertura(self):
        respuesta = self.post(URL_SEDES, {**SEDE, "hora_apertura": "22:00", "hora_cierre": "06:00"})
        self.assertEqual(respuesta.status_code, 400)
        self.assertIn("hora_cierre", respuesta.json()["errors"])

    def test_la_ubicacion_va_completa(self):
        respuesta = self.post(URL_SEDES, {**SEDE, "longitud": None})
        self.assertEqual(respuesta.status_code, 400)
        self.assertIn("ubicacion", respuesta.json()["errors"])

    def test_el_punto_debe_estar_en_el_peru(self):
        respuesta = self.post(URL_SEDES, {**SEDE, "latitud": 40.4168, "longitud": -3.7038})  # Madrid
        self.assertEqual(respuesta.status_code, 400)
        self.assertIn("ubicacion", respuesta.json()["errors"])

    def test_guarda_el_ubigeo_con_su_nombre_oficial(self):
        sede = self.crear(provincia="LIMA", distrito="jesus maria")
        self.assertEqual((sede["provincia"], sede["distrito"]), ("Lima", "Jesús María"))

    def test_la_provincia_debe_ser_del_departamento(self):
        respuesta = self.post(URL_SEDES, {**SEDE, "departamento": "Arequipa"})
        self.assertEqual(respuesta.status_code, 400)
        self.assertIn("provincia", respuesta.json()["errors"])

    def test_el_distrito_debe_ser_de_la_provincia(self):
        respuesta = self.post(URL_SEDES, {**SEDE, "distrito": "Bellavista"})  # es del Callao
        self.assertEqual(respuesta.status_code, 400)
        self.assertEqual(respuesta.json()["errors"]["distrito"], ["Elige un distrito de la provincia Lima."])

    def test_entrega_el_catalogo_de_ubigeo(self):
        respuesta = self.get("/api/v1/ubigeo")
        self.assertEqual(respuesta.status_code, 200)
        departamentos = respuesta.json()
        self.assertEqual(len(departamentos), 25)
        lima = next(d for d in departamentos if d["nombre"] == "Lima")
        provincia_lima = next(p for p in lima["provincias"] if p["nombre"] == "Lima")
        self.assertIn("Miraflores", provincia_lima["distritos"])
        callao = next(d for d in departamentos if d["nombre"] == "Callao")
        self.assertIn("Mi Perú", callao["provincias"][0]["distritos"])
        # Los departamentos del catálogo son los mismos que acepta el modelo
        self.assertEqual([d["nombre"] for d in departamentos], sorted(DEPARTAMENTOS, key=ubigeo.clave))
        distritos = sum(len(p["distritos"]) for d in departamentos for p in d["provincias"])
        self.assertEqual(distritos, 1893)

    def test_sin_ubicacion_tambien_se_registra(self):
        cuerpo = {clave: valor for clave, valor in SEDE.items() if clave not in ("latitud", "longitud")}
        respuesta = self.post(URL_SEDES, cuerpo)
        self.assertEqual(respuesta.status_code, 201, respuesta.content)
        self.assertIsNone(respuesta.json()["latitud"])

    def test_el_personal_de_clinica_no_entra(self):
        clinica = datos.guardar(datos.administrador_clinica(dni="99887766"))
        self.entrar(clinica)
        self.assertEqual(self.get(URL_SEDES).status_code, 403)
        self.assertEqual(self.post(URL_SEDES, SEDE).status_code, 403)

    def test_sin_sesion_no_entra(self):
        self.autenticar(None)
        self.assertEqual(self.get(URL_SEDES).status_code, 401)


class EdicionSedeApiTests(PruebaSedesApi):
    def setUp(self):
        super().setUp()
        self.principal = self.crear()
        self.surco = self.crear(nombre="PikaFit Surco")

    def test_edita_solo_lo_enviado_y_lo_registra(self):
        respuesta = self.patch(url(self.surco), {"telefono": "014567890", "distrito": "Santiago de Surco"})
        self.assertEqual(respuesta.status_code, 200, respuesta.content)
        self.assertEqual(respuesta.json()["telefono"], "014567890")
        self.assertEqual(respuesta.json()["nombre"], "PikaFit Surco")
        evento = RegistroBitacora.objects.get(tipo=TipoEvento.CAMBIO_DATOS_SEDE)
        self.assertIn("teléfono", evento.valor_nuevo)
        self.assertIn("distrito", evento.valor_nuevo)

    def test_sin_cambios_no_registra_nada(self):
        respuesta = self.patch(url(self.surco), {"telefono": self.surco["telefono"]})
        self.assertEqual(respuesta.status_code, 200)
        self.assertFalse(RegistroBitacora.objects.filter(tipo=TipoEvento.CAMBIO_DATOS_SEDE).exists())

    def test_no_permite_el_nombre_de_otra_sede(self):
        respuesta = self.patch(url(self.surco), {"nombre": "PIKAFIT MIRAFLORES"})
        self.assertEqual(respuesta.status_code, 409)

    def test_valida_el_horario_con_los_datos_guardados(self):
        respuesta = self.patch(url(self.surco), {"hora_cierre": "05:00"})
        self.assertEqual(respuesta.status_code, 400)
        self.assertIn("hora_cierre", respuesta.json()["errors"])

    def test_valida_el_distrito_con_la_provincia_guardada(self):
        respuesta = self.patch(url(self.surco), {"distrito": "Ventanilla"})  # es del Callao
        self.assertEqual(respuesta.status_code, 400)
        self.assertIn("distrito", respuesta.json()["errors"])
        self.assertEqual(self.get(url(self.surco)).json()["distrito"], "Miraflores")

    def test_pide_al_menos_un_dato(self):
        self.assertEqual(self.patch(url(self.surco), {}).status_code, 400)

    def test_sede_inexistente(self):
        respuesta = self.patch(f"{URL_SEDES}/no-existe-abc123", {"telefono": "987654321"})
        self.assertEqual(respuesta.status_code, 404)


class EstadoYPrincipalApiTests(PruebaSedesApi):
    def setUp(self):
        super().setUp()
        self.principal = self.crear()
        self.surco = self.crear(nombre="PikaFit Surco")

    def test_desactiva_y_reactiva_una_sede(self):
        respuesta = self.patch(url(self.surco, "/estado"), {"activa": False})
        self.assertEqual(respuesta.status_code, 200)
        self.assertFalse(respuesta.json()["activa"])
        self.assertTrue(self.patch(url(self.surco, "/estado"), {"activa": True}).json()["activa"])
        self.assertTrue(RegistroBitacora.objects.filter(tipo=TipoEvento.DESACTIVACION_SEDE).exists())
        self.assertTrue(RegistroBitacora.objects.filter(tipo=TipoEvento.REACTIVACION_SEDE).exists())

    def test_la_principal_no_se_desactiva(self):
        respuesta = self.patch(url(self.principal, "/estado"), {"activa": False})
        self.assertEqual(respuesta.status_code, 409)
        self.assertEqual(respuesta.json()["codigo"], "OPERACION_NO_PERMITIDA")

    def test_no_se_desactiva_con_jefes_asignados(self):
        self.admin_de(self.surco)
        respuesta = self.patch(url(self.surco, "/estado"), {"activa": False})
        self.assertEqual(respuesta.status_code, 409)
        self.assertIn("jefe(s) de sede", respuesta.json()["message"])

    def test_cambia_la_sede_principal(self):
        respuesta = self.post(url(self.surco, "/principal"))
        self.assertEqual(respuesta.status_code, 200)
        self.assertTrue(respuesta.json()["principal"])
        principales = list(Sede.objects.filter(principal=True).values_list("nombre", flat=True))
        self.assertEqual(principales, ["PikaFit Surco"])
        self.assertTrue(RegistroBitacora.objects.filter(tipo=TipoEvento.CAMBIO_SEDE_PRINCIPAL).exists())

    def test_una_sede_inactiva_no_puede_ser_principal(self):
        self.patch(url(self.surco, "/estado"), {"activa": False})
        self.assertEqual(self.post(url(self.surco, "/principal")).status_code, 409)

    def test_el_cambio_de_principal_mueve_al_gerente_y_no_cambia_a_los_jefes(self):
        admin_surco = self.admin_de(self.surco)
        self.post(url(self.surco, "/principal"))
        # El jefe de Surco sigue siendo jefe de su sede, ahora la principal
        sesion = self.entrar(admin_surco)
        self.assertEqual(sesion["usuario"]["organizacion"]["alcance"], "sede")
        self.assertEqual(self.get("/api/v1/parametros").status_code, 403)
        # El gerente sigue con todo y su sede pasa a ser la nueva principal
        sesion = self.entrar(self.cuenta)
        self.assertEqual(sesion["usuario"]["organizacion"]["alcance"], "general")
        self.assertEqual(sesion["usuario"]["organizacion"]["sede"]["nombre"], "PikaFit Surco")


class EliminarSedeApiTests(PruebaSedesApi):
    def setUp(self):
        super().setUp()
        self.principal = self.crear()
        self.surco = self.crear(nombre="PikaFit Surco")

    def test_elimina_una_sede_registrada_por_error(self):
        respuesta = self.delete(url(self.surco))
        self.assertEqual(respuesta.status_code, 204)
        self.assertEqual(len(self.get(URL_SEDES).json()), 1)
        self.assertEqual(self.get(url(self.surco)).status_code, 404)
        self.assertTrue(Sede.objects.filter(nombre="PikaFit Surco", eliminada=True).exists())  # historial
        self.assertTrue(RegistroBitacora.objects.filter(tipo=TipoEvento.ELIMINACION_SEDE).exists())

    def test_el_nombre_de_una_sede_eliminada_se_puede_reusar(self):
        self.delete(url(self.surco))
        self.crear(nombre="PikaFit Surco")

    def test_la_principal_no_se_elimina(self):
        self.assertEqual(self.delete(url(self.principal)).status_code, 409)

    def test_no_se_elimina_con_administradores_asignados(self):
        self.admin_de(self.surco)
        self.assertEqual(self.delete(url(self.surco)).status_code, 409)


class FotoSedeApiTests(PruebaSedesApi):
    def setUp(self):
        super().setUp()
        self.sede = self.crear()

    def archivos(self):
        return list((Path(self.media) / "sedes").glob("*.webp"))

    def test_sube_la_foto_reducida_en_webp_y_la_sirve(self):
        respuesta = self.subir_foto(self.sede, imagen())
        self.assertEqual(respuesta.status_code, 200, respuesta.content)
        foto_url = respuesta.json()["foto_url"]
        self.assertRegex(foto_url, r"^http://testserver/api/v1/archivos/sedes/[0-9a-f]{32}\.webp$")
        self.autenticar(None)  # es pública
        archivo = self.get(foto_url.replace("http://testserver", ""))
        self.assertEqual(archivo.status_code, 200)
        self.assertEqual(archivo["Content-Type"], "image/webp")
        with Image.open(BytesIO(b"".join(archivo.streaming_content))) as guardada:
            self.assertEqual(guardada.format, "WEBP")
            self.assertEqual(max(guardada.size), 1600)

    def test_reemplazar_la_foto_borra_la_anterior(self):
        self.subir_foto(self.sede, imagen())
        self.subir_foto(self.sede, imagen("PNG", (300, 300), "foto.png"))
        self.assertEqual(len(self.archivos()), 1)

    def test_quitar_la_foto(self):
        self.subir_foto(self.sede, imagen())
        respuesta = self.delete(url(self.sede, "/foto"))
        self.assertEqual(respuesta.status_code, 200)
        self.assertIsNone(respuesta.json()["foto_url"])
        self.assertEqual(self.archivos(), [])

    def test_rechaza_lo_que_no_es_imagen(self):
        falso = SimpleUploadedFile("foto.jpg", b"<?php echo 1; ?>", content_type="image/jpeg")
        respuesta = self.subir_foto(self.sede, falso)
        self.assertEqual(respuesta.status_code, 400)
        self.assertIn("foto", respuesta.json()["errors"])

    def test_rechaza_formatos_no_permitidos(self):
        self.assertEqual(self.subir_foto(self.sede, imagen("GIF", (50, 50), "foto.gif")).status_code, 400)

    def test_rechaza_una_foto_demasiado_grande(self):
        with mock.patch("sedes.persistencia.archivos.obtener_valor", return_value=0):
            respuesta = self.subir_foto(self.sede, imagen())
        self.assertEqual(respuesta.status_code, 413)
        self.assertEqual(respuesta.json()["codigo"], "ARCHIVO_MUY_GRANDE")

    def test_archivo_inexistente_o_nombre_invalido(self):
        self.assertEqual(self.get("/api/v1/archivos/sedes/" + "a" * 32 + ".webp").status_code, 404)
        self.assertEqual(self.get("/api/v1/archivos/sedes/..%2Fsettings.py").status_code, 404)


URL_PERSONAL = "/api/v1/personal"
NUEVO_ADMIN = {"nombres": "Laura", "apellidos": "Martínez", "dni": "45678912", "correo": "laura@pikafit.pe",
               "cargo": Cargo.JEFE_SEDE}


class AlcancePorSedeApiTests(PruebaSedesApi):
    def setUp(self):
        super().setUp()
        self.principal = self.crear()
        self.surco = self.crear(nombre="PikaFit Surco")
        self.admin_surco = self.admin_de(self.surco)

    def test_la_sesion_indica_el_alcance(self):
        sesion = self.entrar(self.admin_surco)
        organizacion = sesion["usuario"]["organizacion"]
        self.assertEqual(organizacion["alcance"], "sede")
        self.assertEqual(organizacion["sede"]["nombre"], "PikaFit Surco")
        self.assertFalse(organizacion["sede"]["principal"])
        sesion = self.entrar(self.cuenta)
        self.assertEqual(sesion["usuario"]["organizacion"]["alcance"], "general")

    def test_el_admin_de_sede_solo_ve_su_sede(self):
        self.entrar(self.admin_surco)
        sedes = self.get(URL_SEDES).json()
        self.assertEqual([sede["nombre"] for sede in sedes], ["PikaFit Surco"])
        self.assertEqual(self.get(url(self.surco)).status_code, 200)
        respuesta = self.get(url(self.principal))
        self.assertEqual(respuesta.status_code, 403)
        self.assertEqual(respuesta.json()["codigo"], "SIN_PERMISO")

    def test_el_admin_de_sede_no_gestiona_sedes_personal_ni_configuracion(self):
        self.entrar(self.admin_surco)
        self.assertEqual(self.post(URL_SEDES, {**SEDE, "nombre": "Otra"}).status_code, 403)
        self.assertEqual(self.patch(url(self.surco), {"telefono": "987654321"}).status_code, 403)
        self.assertEqual(self.delete(url(self.surco)).status_code, 403)
        self.assertEqual(self.get(URL_PERSONAL).status_code, 200)  # consulta a los jefes sin modificarlos
        self.assertEqual(self.post(URL_PERSONAL, {**NUEVO_ADMIN, "sede": self.surco["identificador"]}).status_code,
                         403)
        self.assertEqual(self.get("/api/v1/parametros").status_code, 403)

    def test_el_admin_de_sede_no_ve_la_actividad_de_la_empresa(self):
        self.entrar(self.admin_surco)
        respuesta = self.get("/api/v1/panel/resumen")
        self.assertEqual(respuesta.status_code, 200)
        self.assertEqual(respuesta.json()["actividad_reciente"], [])
        self.entrar(self.cuenta)
        textos = [item["accion"] for item in self.get("/api/v1/panel/resumen").json()["actividad_reciente"]]
        self.assertIn("Registró la sede PikaFit Surco", textos)

    def test_la_sede_aparece_en_la_tarjeta_con_sus_administradores(self):
        sede = self.get(url(self.surco)).json()
        self.assertEqual([admin["nombre"] for admin in sede["administradores"]], ["Ana María Torres Ríos"])
        # El gerente general va en la principal, junto a los jefes de esa sede
        self.admin_de(self.principal, correo="jefe.principal@pikafit.pe", dni="22334466")
        principal = self.get(url(self.principal)).json()
        self.assertEqual([admin["identificador"] for admin in principal["administradores"]].count(
            self.cuenta.identificador), 1)
        self.assertEqual(len(principal["administradores"]), 2)

    def test_el_jefe_de_sede_nuevo_necesita_una_sede_y_puede_ser_la_principal(self):
        respuesta = self.post(URL_PERSONAL, NUEVO_ADMIN)
        self.assertEqual(respuesta.status_code, 400)
        self.assertEqual(respuesta.json()["errors"]["sede"], ["Elige la sede de este jefe."])
        respuesta = self.post(URL_PERSONAL, {**NUEVO_ADMIN, "sede": self.principal["identificador"]})
        self.assertEqual(respuesta.status_code, 201, respuesta.content)
        cuerpo = respuesta.json()
        self.assertEqual((cuerpo["sede"]["nombre"], cuerpo["cargo"]), ("PikaFit Miraflores", "jefe_sede"))
        respuesta = self.post(URL_PERSONAL, {**NUEVO_ADMIN, "sede": self.surco["identificador"],
                                             "correo": "b@pikafit.pe", "dni": "45678913"})
        self.assertEqual(respuesta.status_code, 201, respuesta.content)
        self.assertEqual(respuesta.json()["sede"]["nombre"], "PikaFit Surco")

    def test_el_jefe_de_la_principal_solo_ve_su_sede(self):
        jefe = self.admin_de(self.principal, correo="jefe.principal@pikafit.pe", dni="22334466")
        sesion = self.entrar(jefe)
        self.assertEqual(sesion["usuario"]["organizacion"]["alcance"], "sede")
        self.assertEqual([sede["nombre"] for sede in self.get(URL_SEDES).json()], ["PikaFit Miraflores"])
        self.assertEqual(self.get(url(self.surco)).status_code, 403)
        self.assertEqual(self.get("/api/v1/parametros").status_code, 403)

    def test_hay_un_solo_gerente_general_y_su_sede_es_la_principal(self):
        lista = {cuenta["correo"]: cuenta for cuenta in self.get(URL_PERSONAL).json()}
        gerente = lista[self.cuenta.correo]
        self.assertEqual((gerente["cargo"], gerente["sede"]["nombre"]), ("gerente_general", "PikaFit Miraflores"))
        respuesta = self.post(URL_PERSONAL, {**NUEVO_ADMIN, "cargo": Cargo.GERENTE_GENERAL})
        self.assertEqual(respuesta.status_code, 400)
        self.assertEqual(respuesta.json()["errors"]["cargo"], ["Ya hay un gerente general registrado. Elige otro cargo."])
        respuesta = self.post(URL_PERSONAL, {**NUEVO_ADMIN, "cargo": Cargo.GERENTE_GENERAL,
                                             "sede": self.surco["identificador"]})
        self.assertIn("sede", respuesta.json()["errors"])

    def test_no_se_asigna_una_sede_inactiva(self):
        tercera = self.crear(nombre="PikaFit Lince")
        self.patch(url(tercera, "/estado"), {"activa": False})
        respuesta = self.post(URL_PERSONAL, {**NUEVO_ADMIN, "sede": tercera["identificador"]})
        self.assertEqual(respuesta.status_code, 400)
        self.assertIn("sede", respuesta.json()["errors"])

    def test_un_jefe_de_sede_no_pasa_a_gerente_mientras_haya_uno(self):
        respuesta = self.patch(f"{URL_PERSONAL}/{self.admin_surco.identificador}", {"cargo": Cargo.GERENTE_GENERAL})
        self.assertEqual(respuesta.status_code, 400)
        self.assertIn("cargo", respuesta.json()["errors"])
        self.assertFalse(RegistroBitacora.objects.filter(tipo=TipoEvento.CAMBIO_ROL).exists())

    def test_pasar_un_jefe_a_la_principal_queda_en_la_bitacora(self):
        respuesta = self.patch(f"{URL_PERSONAL}/{self.admin_surco.identificador}",
                               {"sede": self.principal["identificador"]})
        self.assertEqual(respuesta.status_code, 200, respuesta.content)
        self.assertEqual((respuesta.json()["sede"]["nombre"], respuesta.json()["cargo"]),
                         ("PikaFit Miraflores", "jefe_sede"))
        evento = RegistroBitacora.objects.get(tipo=TipoEvento.ASIGNACION_SEDE)
        self.assertEqual((evento.valor_anterior, evento.valor_nuevo), ("PikaFit Surco", "PikaFit Miraflores"))

    def test_cambia_la_sede_de_un_jefe_de_sede(self):
        tercera = self.crear(nombre="PikaFit Lince")
        respuesta = self.patch(f"{URL_PERSONAL}/{self.admin_surco.identificador}", {"sede": tercera["identificador"]})
        self.assertEqual(respuesta.status_code, 200, respuesta.content)
        cuerpo = respuesta.json()
        self.assertEqual((cuerpo["sede"]["nombre"], cuerpo["cargo"]), ("PikaFit Lince", "jefe_sede"))
        self.assertFalse(RegistroBitacora.objects.filter(tipo=TipoEvento.CAMBIO_ROL).exists())

    def test_no_cambia_su_propia_sede(self):
        respuesta = self.patch(f"{URL_PERSONAL}/{self.cuenta.identificador}",
                               {"cargo": Cargo.JEFE_SEDE, "sede": self.surco["identificador"]})
        self.assertEqual(respuesta.status_code, 409)

    def test_el_personal_de_clinica_no_tiene_sede(self):
        respuesta = self.post(URL_PERSONAL, {**NUEVO_ADMIN, "cargo": Cargo.JEFE_CLINICA,
                                             "sede": self.surco["identificador"]})
        self.assertEqual(respuesta.status_code, 400)
