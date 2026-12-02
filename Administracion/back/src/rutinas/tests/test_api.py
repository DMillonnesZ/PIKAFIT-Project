"""
Pruebas de integración del catálogo de rutinas: alta con ejercicios ligados a máquinas, filtros, alcance por sede,
destacadas, GIF o video de cada ejercicio, video con IA (servicio externo simulado) y la clasificación.
"""
import logging
import urllib.error
from datetime import timedelta
from io import BytesIO
from unittest import mock

from django.core.files.uploadedfile import SimpleUploadedFile
from django.test import override_settings
from django.utils import timezone
from PIL import Image

from bitacora.persistencia.models import RegistroBitacora, TipoEvento
from maquinas.tests.test_api import PruebaMaquinasApi, categoria
from rutinas.aplicacion import generacion
from rutinas.persistencia.models import Rutina
from sedes.tests.test_api import imagen

URL_RUTINAS = "/api/v1/rutinas"
CLAVES = {
    "identificador", "nombre", "descripcion", "objetivo", "objetivo_texto", "nivel", "nivel_texto",
    "duracion_minutos", "sede", "destacada", "editable", "mia", "portada", "portada_rutina", "generando", "ejercicios",
    "fecha_creacion",
}
MP4 = b"\x00\x00\x00\x18ftypmp42\x00\x00\x00\x00mp42isom" + b"\x00" * 64


def gif():
    contenido = BytesIO()
    cuadros = [Image.new("RGB", (40, 30), color) for color in ((250, 240, 0), (20, 20, 20))]
    cuadros[0].save(contenido, "GIF", save_all=True, append_images=cuadros[1:], duration=200, loop=0)
    return SimpleUploadedFile("sentadilla.gif", contenido.getvalue(), content_type="image/gif")


def url(rutina, accion=""):
    return f"{URL_RUTINAS}/{rutina['identificador']}{accion}"


class PruebaRutinasApi(PruebaMaquinasApi):
    @classmethod
    def setUpClass(cls):
        super().setUpClass()
        cls.enterClassContext(mock.patch.object(logging.getLogger("rutinas"), "disabled", True))

    def setUp(self):
        super().setUp()
        self.prensa = self.crear_maquina(nombre="Prensa 45", codigo_equipo="PR-45", numero_serie="S-1",
                                         impacto="bajo")
        self.rack = self.crear_maquina(nombre="Rack olímpico", codigo_equipo="RK-1", numero_serie="S-2",
                                       impacto="alto", categoria=categoria("Peso libre y racks"))

    def ejercicio(self, **cambios):
        return {"nombre": " Sentadilla  guiada ", "maquina": self.prensa["identificador"], "series": 4,
                "repeticiones": "10 - 12", "descanso_segundos": 60, **cambios}

    def datos_rutina(self, **cambios):
        return {"nombre": "Piernas y glúteos", "descripcion": "Base de tren inferior", "objetivo": "hipertrofia",
                "nivel": "intermedio", "duracion_minutos": 45, "sede": self.sede["identificador"],
                "ejercicios": [self.ejercicio()], **cambios}

    def crear_rutina(self, **cambios):
        respuesta = self.post(URL_RUTINAS, self.datos_rutina(**cambios))
        self.assertEqual(respuesta.status_code, 201, respuesta.content)
        return respuesta.json()

    def listar(self, consulta=""):
        respuesta = self.get(f"{URL_RUTINAS}?{consulta}")
        self.assertEqual(respuesta.status_code, 200, respuesta.content)
        return respuesta.json()

    def subir(self, rutina, clave, archivo):
        return self.cliente.put(url(rutina, f"/ejercicios/{clave}/medio"), {"medio": archivo}, format="multipart")


class AltaYEdicionTests(PruebaRutinasApi):
    def test_sube_la_rutina_con_sus_ejercicios(self):
        rutina = self.crear_rutina()
        self.assertEqual(set(rutina), CLAVES)
        self.assertEqual((rutina["objetivo_texto"], rutina["nivel_texto"]), ("Hipertrofia", "Intermedio"))
        self.assertEqual(rutina["sede"]["nombre"], "PikaFit Miraflores")
        self.assertTrue(rutina["editable"] and rutina["mia"])
        ejercicio = rutina["ejercicios"][0]
        self.assertEqual((ejercicio["nombre"], ejercicio["repeticiones"]), ("Sentadilla guiada", "10-12"))
        self.assertEqual(ejercicio["maquina"]["nombre"], "Prensa 45")
        self.assertIsNone(ejercicio["medio"])
        self.assertEqual(RegistroBitacora.objects.filter(tipo=TipoEvento.ALTA_RUTINA).count(), 1)

    def test_valida_los_datos(self):
        errores = self.post(URL_RUTINAS, {}).json()["errors"]
        for campo in ("nombre", "objetivo", "nivel", "duracion_minutos", "ejercicios"):
            self.assertIn(campo, errores)
        errores = self.post(URL_RUTINAS, self.datos_rutina(ejercicios=[self.ejercicio(repeticiones="muchas")])).json()
        self.assertIn("ejercicios.0.repeticiones", errores["errors"])

    def test_la_maquina_debe_ser_de_la_sede_de_la_rutina(self):
        otra = self.crear(nombre="PikaFit Surco")
        respuesta = self.post(URL_RUTINAS, self.datos_rutina(sede=otra["identificador"]))
        self.assertEqual(respuesta.status_code, 400)
        self.assertEqual(respuesta.json()["errors"]["ejercicios.0.maquina"],
                         ["Elige una máquina de la sede de la rutina."])

    def test_editar_conserva_el_gif_de_los_ejercicios_que_quedan(self):
        rutina = self.crear_rutina(ejercicios=[self.ejercicio(), self.ejercicio(nombre="Peso muerto",
                                                                                maquina=self.rack["identificador"])])
        primero, segundo = (e["clave"] for e in rutina["ejercicios"])
        self.assertEqual(self.subir(rutina, primero, gif()).status_code, 200)
        self.assertEqual(self.subir(rutina, segundo, gif()).status_code, 200)
        borrado = Rutina.objects.get().ejercicios[1].medio
        datos = self.datos_rutina(nombre="Piernas 2", ejercicios=[self.ejercicio(clave=primero, series=5)])
        editada = self.put(url(rutina), datos).json()
        self.assertEqual(editada["nombre"], "Piernas 2")
        self.assertEqual(len(editada["ejercicios"]), 1)
        self.assertEqual(editada["ejercicios"][0]["series"], 5)
        self.assertEqual(editada["ejercicios"][0]["medio"]["tipo"], "gif")
        self.assertEqual(self.get(f"/api/v1/archivos/rutinas/{borrado}").status_code, 404)

    def test_eliminar_la_quita_del_catalogo(self):
        rutina = self.crear_rutina()
        self.assertEqual(self.delete(url(rutina)).status_code, 204)
        self.assertEqual(self.get(url(rutina)).status_code, 404)
        self.assertEqual(self.listar()["total"], 0)


class ConsultaTests(PruebaRutinasApi):
    def test_filtros_busqueda_y_destacadas_primero(self):
        self.crear_rutina(nombre="Fuerza base", objetivo="fuerza", nivel="avanzado")
        movilidad = self.crear_rutina(nombre="Movilidad y espalda", objetivo="movilidad", nivel="principiante",
                                      ejercicios=[self.ejercicio(nombre="Remo suave")])
        self.patch(url(movilidad, "/destacada"), {"destacada": True})
        nombres = [r["nombre"] for r in self.listar()["resultados"]]
        self.assertEqual(nombres[0], "Movilidad y espalda")
        self.assertEqual(self.listar("objetivo=fuerza")["total"], 1)
        self.assertEqual(self.listar("nivel=principiante,avanzado")["total"], 2)
        self.assertEqual(self.listar("busqueda=remo")["total"], 1)  # por ejercicio
        self.assertEqual(self.listar("busqueda=miraflores")["total"], 2)  # por sede
        self.assertEqual(self.listar("mias=true")["total"], 2)

    def test_resumen_y_maquinas_de_la_sede(self):
        resumen = self.get(f"{URL_RUTINAS}/resumen").json()
        self.assertTrue(resumen["puede_destacar"])
        self.assertFalse(resumen["generacion_ia"])
        self.assertEqual([a["texto"] for a in resumen["opciones"]["atajos"]][-2:], ["Principiantes", "Avanzados"])
        maquinas = self.get(f"{URL_RUTINAS}/maquinas?sede={self.sede['identificador']}").json()
        self.assertEqual([m["texto"] for m in maquinas], ["Prensa 45 (PR-45)", "Rack olímpico (RK-1)"])


class AlcanceTests(PruebaRutinasApi):
    def test_el_jefe_de_sede_ve_todo_pero_cambia_solo_lo_suyo(self):
        rutina = self.crear_rutina()
        otra = self.crear(nombre="PikaFit Surco")
        self.entrar(self.admin_de(otra))
        vista = self.get(url(rutina)).json()
        self.assertFalse(vista["editable"])
        self.assertEqual(self.put(url(rutina), self.datos_rutina()).status_code, 403)
        self.assertEqual(self.delete(url(rutina)).status_code, 403)
        self.assertEqual(self.patch(url(rutina, "/destacada"), {"destacada": True}).status_code, 403)
        self.assertFalse(self.get(f"{URL_RUTINAS}/resumen").json()["puede_destacar"])


class MedioTests(PruebaRutinasApi):
    def test_sube_gif_o_video_y_rechaza_otros_archivos(self):
        rutina = self.crear_rutina()
        clave = rutina["ejercicios"][0]["clave"]
        con_gif = self.subir(rutina, clave, gif()).json()
        self.assertEqual(con_gif["portada"]["tipo"], "gif")
        archivo = self.get(con_gif["portada"]["url"])
        self.assertEqual(archivo["Content-Type"], "image/gif")
        video = SimpleUploadedFile("clip.mp4", MP4, content_type="video/mp4")
        con_video = self.subir(rutina, clave, video).json()
        self.assertEqual(con_video["ejercicios"][0]["medio"]["tipo"], "video")
        self.assertEqual(self.get(con_gif["portada"]["url"]).status_code, 404)  # el GIF anterior se borró
        texto = SimpleUploadedFile("nota.gif", b"hola", content_type="image/gif")
        self.assertEqual(self.subir(rutina, clave, texto).status_code, 400)
        sin_medio = self.delete(url(rutina, f"/ejercicios/{clave}/medio")).json()
        self.assertIsNone(sin_medio["portada"])
        self.assertEqual(self.subir(rutina, "no-existe", gif()).status_code, 404)

    def test_la_foto_se_guarda_como_webp_reducida(self):
        rutina = self.crear_rutina()
        clave = rutina["ejercicios"][0]["clave"]
        con_foto = self.subir(rutina, clave, imagen()).json()
        medio = con_foto["ejercicios"][0]["medio"]
        self.assertEqual(medio["tipo"], "foto")
        archivo = self.get(medio["url"])
        self.assertEqual(archivo["Content-Type"], "image/webp")
        with Image.open(BytesIO(b"".join(archivo.streaming_content))) as foto:
            self.assertEqual((foto.format, max(foto.size)), ("WEBP", 1600))
        portada = self.cliente.put(url(rutina, "/portada"), {"medio": imagen("PNG", (300, 200), "p.png")},
                                   format="multipart").json()
        self.assertEqual(portada["portada_rutina"]["medio"]["tipo"], "foto")
        maquinas = self.get(f"{URL_RUTINAS}/maquinas?sede={self.sede['identificador']}").json()
        self.assertEqual({m["con_foto"] for m in maquinas}, {False})


@override_settings(FAL_KEY="clave-de-prueba")
class GeneracionTests(PruebaRutinasApi):
    def generar(self, rutina, clave, **cuerpo):
        with mock.patch.object(generacion, "iniciar", return_value="pedido-1") as iniciar:
            respuesta = self.post(url(rutina, f"/ejercicios/{clave}/medio/ia"), {"indicaciones": "lento", **cuerpo})
        self.assertEqual(respuesta.status_code, 202, respuesta.content)
        self.prompt, self.negativo = iniciar.call_args.args
        self.imagen = iniciar.call_args.kwargs["imagen"]
        return respuesta.json()

    def test_el_video_lleva_el_contexto_de_la_maquina_y_la_persona(self):
        rutina = self.crear_rutina(ejercicios=[self.ejercicio(), self.ejercicio(nombre="Peso muerto",
                                                                                maquina=self.rack["identificador"])])
        primero, segundo = (e["clave"] for e in rutina["ejercicios"])
        self.generar(rutina, primero)
        self.assertIn("adult woman", self.prompt)  # sin elegir: mujer en el primero
        self.assertIn('"Sentadilla guiada" (squat)', self.prompt)
        self.assertIn('"Prensa 45" (leg press) (Cardio equipment)', self.prompt)
        self.assertIn("cardio motion", self.prompt)
        self.assertIn("targets the legs, glutes", self.prompt)
        self.assertIn("Additional notes (in Spanish): lento", self.prompt)
        self.assertIn("cartoon", self.negativo)
        self.generar(rutina, segundo)
        self.assertIn("adult man", self.prompt)  # y hombre en el segundo
        self.assertIn("Free-weight lift", self.prompt)  # el rack es de peso libre

    def test_con_foto_de_la_maquina_el_video_parte_de_ella(self):
        foto = self.cliente.put(f"/api/v1/maquinas/{self.prensa['identificador']}/foto", {"foto": imagen()},
                                format="multipart")
        self.assertEqual(foto.status_code, 200, foto.content)
        rutina = self.crear_rutina()
        clave = rutina["ejercicios"][0]["clave"]
        self.assertTrue(rutina["ejercicios"][0]["maquina"]["con_foto"])
        self.generar(rutina, clave)
        contenido, tipo = self.imagen
        self.assertEqual(tipo, "image/webp")
        self.assertTrue(contenido.startswith(b"RIFF"))
        self.assertIn("reference image", self.prompt)
        Rutina.objects.filter(pk=Rutina.objects.get().pk).delete()
        rutina = self.crear_rutina()
        self.generar(rutina, rutina["ejercicios"][0]["clave"], usar_foto=False)
        self.assertIsNone(self.imagen)
        self.assertNotIn("reference image", self.prompt)

    def test_la_portada_de_la_rutina_se_sube_o_se_genera_aparte(self):
        rutina = self.crear_rutina()
        self.assertEqual(self.subir(rutina, rutina["ejercicios"][0]["clave"], gif()).status_code, 200)
        video = SimpleUploadedFile("portada.mp4", MP4, content_type="video/mp4")
        propia = self.cliente.put(url(rutina, "/portada"), {"medio": video}, format="multipart").json()
        self.assertEqual(propia["portada"]["tipo"], "video")  # la propia manda sobre la del ejercicio
        self.assertEqual(propia["portada_rutina"]["medio"]["tipo"], "video")
        sin_propia = self.delete(url(rutina, "/portada")).json()
        self.assertEqual(sin_propia["portada"]["tipo"], "gif")  # vuelve la del primer ejercicio
        with mock.patch.object(generacion, "iniciar", return_value="pedido-portada") as iniciar:
            pedida = self.post(url(rutina, "/portada/ia"), {"persona": "hombre"})
        self.assertEqual(pedida.status_code, 202, pedida.content)
        self.assertTrue(pedida.json()["portada_rutina"]["generando"])
        prompt = iniciar.call_args.args[0]
        self.assertIn('Cover clip for the gym workout routine "Piernas y glúteos (Hipertrofia)"', prompt)
        with mock.patch.object(generacion, "resultado", return_value=MP4):
            lista = self.get(url(rutina)).json()
        self.assertFalse(lista["generando"])
        self.assertEqual(lista["portada"]["tipo"], "video")

    def test_se_puede_elegir_quien_lo_hace(self):
        rutina = self.crear_rutina()
        self.generar(rutina, rutina["ejercicios"][0]["clave"], persona="hombre")
        self.assertIn("adult man", self.prompt)
        respuesta = self.post(url(rutina, f"/ejercicios/{rutina['ejercicios'][0]['clave']}/medio/ia"),
                              {"persona": "nino"})
        self.assertEqual(respuesta.status_code, 400)

    def test_pide_el_video_y_lo_recoge_cuando_esta_listo(self):
        rutina = self.crear_rutina()
        clave = rutina["ejercicios"][0]["clave"]
        self.assertTrue(self.get(f"{URL_RUTINAS}/resumen").json()["generacion_ia"])
        self.assertTrue(self.generar(rutina, clave)["ejercicios"][0]["generando"])
        repetido = self.post(url(rutina, f"/ejercicios/{clave}/medio/ia"))
        self.assertEqual(repetido.status_code, 409)
        with mock.patch.object(generacion, "resultado", side_effect=generacion.Pendiente()):
            self.assertTrue(self.get(url(rutina)).json()["generando"])
        with mock.patch.object(generacion, "resultado", return_value=MP4):
            lista = self.get(url(rutina)).json()
        self.assertFalse(lista["generando"])
        self.assertEqual(lista["ejercicios"][0]["medio"]["tipo"], "video")

    def test_un_fallo_o_una_espera_larga_dejan_un_mensaje(self):
        rutina = self.crear_rutina()
        clave = rutina["ejercicios"][0]["clave"]
        self.generar(rutina, clave)
        with mock.patch.object(generacion, "resultado", side_effect=generacion.Fallida()):
            ejercicio = self.get(url(rutina)).json()["ejercicios"][0]
        self.assertEqual(ejercicio["error_generacion"], "No se pudo generar el video. Prueba con otras indicaciones.")
        self.generar(rutina, clave)
        vieja = Rutina.objects.get()
        vieja.ejercicios[0].generacion_desde = timezone.now() - timedelta(minutes=30)
        vieja.save()
        with mock.patch.object(generacion, "resultado", side_effect=generacion.Pendiente()):
            ejercicio = self.get(url(rutina)).json()["ejercicios"][0]
        self.assertFalse(ejercicio["generando"])
        self.assertEqual(ejercicio["error_generacion"], "La generación tardó demasiado. Vuelve a intentarlo.")

    @override_settings(FAL_KEY="")
    def test_sin_clave_no_se_ofrece(self):
        rutina = self.crear_rutina()
        respuesta = self.post(url(rutina, f"/ejercicios/{rutina['ejercicios'][0]['clave']}/medio/ia"))
        self.assertEqual(respuesta.status_code, 503)


class ClasificacionTests(PruebaRutinasApi):
    def test_ordena_por_coincidencia_con_el_perfil(self):
        self.crear_rutina(nombre="Fuerza pesada", objetivo="fuerza", nivel="avanzado",
                          ejercicios=[self.ejercicio(maquina=self.rack["identificador"])])
        self.crear_rutina(nombre="Quema grasa suave", objetivo="perdida_grasa", nivel="principiante")
        ejemplo = self.get(f"{URL_RUTINAS}/clasificacion").json()
        self.assertEqual(ejemplo["perfil"]["nivel_sugerido"], "Principiante")
        self.assertEqual([i["clave"] for i in ejemplo["perfil"]["indicadores"]], ["imc", "masa_muscular", "movilidad"])
        primera = ejemplo["recomendadas"][0]
        self.assertEqual((primera["rutina"]["nombre"], primera["coincidencia"]), ("Quema grasa suave", 90))
        perfil = {"objetivo": "fuerza", "imc": 23, "masa_muscular": 38, "cantidad": 1}
        otro = self.post(f"{URL_RUTINAS}/clasificacion", perfil).json()
        self.assertEqual([r["rutina"]["nombre"] for r in otro["recomendadas"]], ["Fuerza pesada"])
        self.assertEqual(self.post(f"{URL_RUTINAS}/clasificacion", {"imc": 5}).status_code, 400)


@override_settings(FAL_KEY="clave-de-prueba")
class ServicioExternoTests(PruebaRutinasApi):
    """El cliente de fal.ai con la red simulada: encola, consulta el estado y descarga el video."""

    def test_encola_consulta_y_descarga(self):
        respuestas = {
            generacion.COLA: {"request_id": "abc"},
            f"{generacion.COLA}/requests/abc/status": {"status": "COMPLETED"},
            f"{generacion.COLA}/requests/abc": {"video": {"url": "https://v3.fal.media/files/clip.mp4"}},
        }
        with mock.patch.object(generacion, "_pedir", side_effect=lambda ruta, cuerpo=None: respuestas[ruta]):
            self.assertEqual(generacion.iniciar("prompt", "negativo"), "abc")
            descarga = mock.MagicMock()
            descarga.__enter__.return_value.read.return_value = MP4
            with mock.patch("urllib.request.urlopen", return_value=descarga):
                self.assertEqual(generacion.resultado("abc"), MP4)
            respuestas[f"{generacion.COLA}/requests/abc/status"] = {"status": "IN_PROGRESS"}
            with self.assertRaises(generacion.Pendiente):
                generacion.resultado("abc")

    def test_con_imagen_sube_la_foto_y_usa_el_modo_imagen_a_video(self):
        pedidos = []

        def pedir(ruta, cuerpo=None):
            pedidos.append((ruta, cuerpo))
            return {"request_id": "xyz"}

        with mock.patch.object(generacion, "_pedir", side_effect=pedir), \
                mock.patch.object(generacion.fal_client, "SyncClient") as cliente:
            cliente.return_value.upload.return_value = "https://v3.fal.media/files/foto.webp"
            self.assertEqual(generacion.iniciar("prompt", "negativo", imagen=(b"RIFF", "image/webp")), "xyz")
        ruta, cuerpo = pedidos[0]
        self.assertEqual(ruta, generacion.DESDE_IMAGEN)
        self.assertEqual(cuerpo["image_url"], "https://v3.fal.media/files/foto.webp")

    def test_la_clave_rechazada_se_explica_sin_dejar_la_rutina_generando(self):
        rutina = self.crear_rutina()
        casos = (
            (401, b'{"detail": "No user found for Key ID and Secret"}', generacion.MENSAJE_CLAVE),
            (403, b'{"detail": "User is locked. Reason: Exhausted balance."}', generacion.MENSAJE_SALDO),
            (403, b'{"detail": "Key not allowed for this application"}', generacion.MENSAJE_PERMISO),
        )
        for codigo, cuerpo, mensaje in casos:
            error = urllib.error.HTTPError(generacion.COLA, codigo, "rechazado", {}, BytesIO(cuerpo))
            with self.subTest(codigo=codigo, mensaje=mensaje), mock.patch("urllib.request.urlopen", side_effect=error):
                respuesta = self.post(url(rutina, "/portada/ia"), {"persona": "mujer"})
                self.assertEqual(respuesta.status_code, 409, respuesta.content)
                self.assertEqual(respuesta.json()["message"], mensaje)
        self.assertFalse(self.get(url(rutina)).json()["portada_rutina"]["generando"])
