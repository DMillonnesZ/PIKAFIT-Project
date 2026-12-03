"""
Pruebas de integración de máquinas (HU-014, HU-015 y HU-019): alta con QR, duplicados, estado, filtros y
paginación, alcance por sede, foto, bitácora, sede con máquinas, Inicio y el catálogo de categorías y grupos.
"""
import logging
from unittest import mock

from bitacora.persistencia.models import RegistroBitacora, TipoEvento
from core.identificadores import slugificar
from maquinas.dominio.constantes import CATEGORIAS_INICIALES, GRUPOS_INICIALES
from maquinas.persistencia.models import Maquina, OpcionMaquina
from panel.aplicacion import services as panel
from sedes.tests.test_api import PruebaSedesApi, imagen
from sedes.tests.test_api import url as url_sede

URL_MAQUINAS = "/api/v1/maquinas"
CLAVES = {
    "identificador", "nombre", "codigo_equipo", "numero_serie", "marca", "categoria", "grupos_musculares",
    "impacto", "impacto_texto", "estado", "estado_texto", "disponible", "sede", "foto_url",
    "fecha_estado", "fecha_creacion",
}
URL_CATALOGO = f"{URL_MAQUINAS}/catalogo"


def sembrar_catalogo():
    """El catálogo inicial que siembra la migración (entre pruebas la base se vacía)."""
    for tipo, lista in (("categoria", CATEGORIAS_INICIALES), ("grupo_muscular", GRUPOS_INICIALES)):
        for orden, (nombre, descripcion) in enumerate(lista, start=1):
            if not OpcionMaquina.objects.filter(tipo=tipo, clave=slugificar(nombre)).exists():
                OpcionMaquina.objects.create(tipo=tipo, nombre=nombre, clave=slugificar(nombre),
                                             descripcion=descripcion, orden=orden)


def opcion(tipo, nombre):
    """Identificador de una opción del catálogo inicial."""
    return OpcionMaquina.objects.get(tipo=tipo, clave=slugificar(nombre)).identificador


def categoria(nombre):
    return opcion("categoria", nombre)


def grupo(nombre):
    return opcion("grupo_muscular", nombre)


def url(maquina, accion=""):
    return f"{URL_MAQUINAS}/{maquina['identificador']}{accion}"


class PruebaMaquinasApi(PruebaSedesApi):
    @classmethod
    def setUpClass(cls):
        super().setUpClass()
        cls.enterClassContext(mock.patch.object(logging.getLogger("maquinas"), "disabled", True))

    def setUp(self):
        super().setUp()
        sembrar_catalogo()
        self.sede = self.crear()

    def datos(self, **cambios):
        return {"nombre": " Caminadora  T100 ", "codigo_equipo": "ct-100", "numero_serie": "tg-2026-001",
                "marca": "Technogym", "categoria": categoria("Cardio"), "impacto": "moderado",
                "grupos_musculares": [grupo("Piernas"), grupo("Glúteos")],
                "sede": self.sede["identificador"], **cambios}

    def crear_maquina(self, **cambios):
        respuesta = self.post(URL_MAQUINAS, self.datos(**cambios))
        self.assertEqual(respuesta.status_code, 201, respuesta.content)
        return respuesta.json()


class AltaTests(PruebaMaquinasApi):
    def test_registra_la_maquina_operativa_con_su_qr(self):
        maquina = self.crear_maquina()
        self.assertEqual(set(maquina), CLAVES)
        self.assertEqual((maquina["nombre"], maquina["codigo_equipo"]), ("Caminadora T100", "CT-100"))
        self.assertEqual((maquina["estado"], maquina["disponible"]), ("operativa", True))
        self.assertEqual(maquina["sede"]["nombre"], "PikaFit Miraflores")
        self.assertEqual(maquina["categoria"]["nombre"], "Cardio")
        self.assertEqual([g["nombre"] for g in maquina["grupos_musculares"]], ["Piernas", "Glúteos"])
        self.assertEqual(maquina["impacto_texto"], "Impacto moderado")
        qr = self.cliente.get(url(maquina, "/qr"))
        self.assertEqual(qr.status_code, 200)
        self.assertEqual(qr["Content-Type"], "image/png")
        self.assertIn('filename="qr-ct-100.png"', qr["Content-Disposition"])
        self.assertTrue(qr.content.startswith(b"\x89PNG"))
        token = Maquina.objects.get().qr_token
        self.assertGreaterEqual(len(token), 20)
        self.assertEqual(RegistroBitacora.objects.filter(tipo=TipoEvento.ALTA_MAQUINA).count(), 1)

    def test_datos_obligatorios(self):
        respuesta = self.post(URL_MAQUINAS, {})
        errores = respuesta.json()["errors"]
        for campo in ("nombre", "codigo_equipo", "numero_serie", "categoria", "grupos_musculares", "impacto"):
            self.assertIn(campo, errores)

    def test_codigo_y_serie_unicos(self):
        self.crear_maquina()
        respuesta = self.post(URL_MAQUINAS, self.datos(numero_serie="OTRA-1"))
        self.assertEqual(respuesta.status_code, 409)
        self.assertEqual(respuesta.json()["errors"]["codigo_equipo"], ["Ya hay una máquina con este código."])
        respuesta = self.post(URL_MAQUINAS, self.datos(codigo_equipo="CT-200"))
        self.assertEqual(respuesta.json()["errors"]["numero_serie"], ["Ya hay una máquina con este número de serie."])

    def test_una_sede_inactiva_no_recibe_maquinas(self):
        otra = self.crear(nombre="PikaFit Surco")
        self.patch(url_sede(otra, "/estado"), {"activa": False})
        respuesta = self.post(URL_MAQUINAS, self.datos(sede=otra["identificador"]))
        self.assertEqual(respuesta.status_code, 400)
        self.assertIn("sede", respuesta.json()["errors"])

    def test_eliminar_libera_el_codigo(self):
        maquina = self.crear_maquina()
        self.assertEqual(self.delete(url(maquina)).status_code, 204)
        self.crear_maquina()  # el mismo código y serie quedan libres
        self.assertEqual(self.get(url(maquina)).status_code, 404)


class EstadoYEdicionTests(PruebaMaquinasApi):
    def test_fuera_de_servicio_deja_de_estar_disponible(self):
        maquina = self.crear_maquina()
        respuesta = self.patch(url(maquina, "/estado"), {"estado": "fuera_servicio"})
        self.assertEqual(respuesta.status_code, 200)
        cuerpo = respuesta.json()
        self.assertEqual((cuerpo["estado_texto"], cuerpo["disponible"]), ("Fuera de servicio", False))
        cambio = RegistroBitacora.objects.filter(tipo=TipoEvento.CAMBIO_ESTADO_MAQUINA).first()
        self.assertEqual(cambio.valor_nuevo, "fuera de servicio")  # queda en la bitácora (Reportes · Actividad)

    def test_editar_datos(self):
        maquina = self.crear_maquina()
        respuesta = self.patch(url(maquina), {"marca": "Life Fitness", "grupos_musculares": [grupo("Cuerpo completo")]})
        self.assertEqual(respuesta.status_code, 200, respuesta.content)
        self.assertEqual([g["nombre"] for g in respuesta.json()["grupos_musculares"]], ["Cuerpo completo"])
        evento = RegistroBitacora.objects.get(tipo=TipoEvento.CAMBIO_DATOS_MAQUINA)
        self.assertEqual(evento.valor_nuevo, "Cambió: marca, grupos musculares")

    def test_grupos_musculares(self):
        # Sin repetidos, al menos uno y como máximo cinco
        maquina = self.crear_maquina(grupos_musculares=[grupo("Piernas"), grupo("Glúteos"), grupo("Glúteos")])
        self.assertEqual([g["nombre"] for g in maquina["grupos_musculares"]], ["Piernas", "Glúteos"])
        seis = [grupo(nombre) for nombre in ("Pecho", "Espalda", "Hombros", "Brazos", "Core", "Piernas")]
        respuesta = self.patch(url(maquina), {"grupos_musculares": seis})
        self.assertEqual(respuesta.status_code, 400)
        self.assertIn("grupos_musculares", respuesta.json()["errors"])
        respuesta = self.patch(url(maquina), {"grupos_musculares": []})
        self.assertEqual(respuesta.status_code, 400)

    def test_foto(self):
        maquina = self.crear_maquina()
        respuesta = self.cliente.put(url(maquina, "/foto"), {"foto": imagen()}, format="multipart")
        self.assertEqual(respuesta.status_code, 200, respuesta.content)
        self.assertEqual(self.cliente.get(respuesta.json()["foto_url"]).status_code, 200)

    def test_una_sede_con_maquinas_no_se_elimina(self):
        otra = self.crear(nombre="PikaFit Surco")
        self.crear_maquina(sede=otra["identificador"])
        respuesta = self.delete(url_sede(otra))
        self.assertEqual(respuesta.status_code, 409)
        self.assertIn("1 máquina(s)", respuesta.json()["message"])


class ListaYAlcanceTests(PruebaMaquinasApi):
    def test_pagina_y_filtros(self):
        for numero in range(8):
            self.crear_maquina(codigo_equipo=f"M-{numero}", numero_serie=f"S-{numero}", nombre=f"Máquina {numero}",
                               categoria=categoria("Fuerza guiada") if numero % 2 else categoria("Cardio"))
        primera = self.get(URL_MAQUINAS).json()
        self.assertEqual((primera["total"], primera["paginas"], len(primera["resultados"])), (8, 2, 6))
        self.assertEqual(self.get(f"{URL_MAQUINAS}?por_pagina=12").json()["paginas"], 1)
        self.assertEqual(self.get(f"{URL_MAQUINAS}?categoria={categoria('Fuerza guiada')}").json()["total"], 4)
        dos = f"{categoria('Fuerza guiada')},{categoria('Cardio')}"
        self.assertEqual(self.get(f"{URL_MAQUINAS}?categoria={dos}").json()["total"], 8)
        self.assertEqual(self.get(f"{URL_MAQUINAS}?estado=operativa,mantenimiento").json()["total"], 8)
        self.assertEqual(self.get(f"{URL_MAQUINAS}?sede={self.sede['identificador']},no-existe").status_code, 404)
        self.assertEqual(self.get(f"{URL_MAQUINAS}?grupo={grupo('Glúteos')}").json()["total"], 8)
        self.assertEqual(self.get(f"{URL_MAQUINAS}?busqueda=s-3").json()["total"], 1)
        resumen = self.get(f"{URL_MAQUINAS}/resumen").json()
        self.assertEqual(resumen["total"], 8)
        self.assertEqual(resumen["estados"][0], {"valor": "operativa", "texto": "Operativa", "total": 8,
                                                 "porcentaje": 100.0})
        self.assertEqual(len(resumen["opciones"]["grupos_musculares"]), 8)
        self.assertEqual(len(resumen["opciones"]["categorias"]), 5)
        self.assertEqual([i["valor"] for i in resumen["opciones"]["impactos"]], ["bajo", "moderado", "alto"])

    def test_el_administrador_de_sede_solo_ve_y_registra_en_su_sede(self):
        surco = self.crear(nombre="PikaFit Surco")
        de_la_principal = self.crear_maquina()
        self.entrar(self.admin_de(surco))
        propia = self.crear_maquina(codigo_equipo="SU-1", numero_serie="SU-1", sede="")
        self.assertEqual(propia["sede"]["nombre"], "PikaFit Surco")
        self.assertEqual([m["codigo_equipo"] for m in self.get(URL_MAQUINAS).json()["resultados"]], ["SU-1"])
        self.assertEqual(self.get(url(de_la_principal)).status_code, 403)
        self.assertEqual(self.patch(url(de_la_principal, "/estado"), {"estado": "mantenimiento"}).status_code, 403)
        self.assertEqual(self.get(f"{URL_MAQUINAS}/resumen").json()["alcance"], "En PikaFit Surco")

    def test_inicio_cuenta_las_maquinas(self):
        maquina = self.crear_maquina()
        self.patch(url(maquina, "/estado"), {"estado": "mantenimiento"})
        datos = panel.resumen()
        self.assertEqual(datos["maquinas"]["total"], 1)
        self.assertEqual(datos["estadisticas"]["maquinas_mantenimiento"], 1)
        acciones = [evento["accion"] for evento in datos["actividad_reciente"]]
        self.assertIn("Cambió el estado de la máquina Caminadora T100 a en mantenimiento", acciones)


class CatalogoTests(PruebaMaquinasApi):
    def test_agrega_una_categoria_y_se_puede_usar(self):
        respuesta = self.post(URL_CATALOGO, {"tipo": "categoria", "nombre": " Estiramiento ", "descripcion": "Bandas"})
        self.assertEqual(respuesta.status_code, 201, respuesta.content)
        nueva = respuesta.json()
        self.assertEqual((nueva["nombre"], nueva["activa"], nueva["en_uso"]), ("Estiramiento", True, 0))
        maquina = self.crear_maquina(categoria=nueva["identificador"])
        self.assertEqual(maquina["categoria"]["nombre"], "Estiramiento")
        # Sin importar tildes ni mayúsculas
        repetida = self.post(URL_CATALOGO, {"tipo": "categoria", "nombre": "ESTIRAMIENTO"})
        self.assertEqual(repetida.status_code, 409)
        self.assertIn("nombre", repetida.json()["errors"])
        self.assertEqual(RegistroBitacora.objects.filter(tipo=TipoEvento.ALTA_OPCION_MAQUINA).count(), 1)

    def test_desactivada_no_se_ofrece_pero_la_maquina_la_conserva(self):
        maquina = self.crear_maquina()
        cardio = categoria("Cardio")
        respuesta = self.patch(f"{URL_CATALOGO}/{cardio}", {"activa": False})
        self.assertEqual(respuesta.status_code, 200, respuesta.content)
        self.assertEqual(respuesta.json()["en_uso"], 1)
        self.assertEqual(self.patch(url(maquina), {"marca": "Matrix"}).status_code, 200)  # la conserva
        nueva = self.post(URL_MAQUINAS, self.datos(codigo_equipo="X-1", numero_serie="X-1"))
        self.assertEqual(nueva.status_code, 400)
        self.assertIn("categoria", nueva.json()["errors"])
        acciones = [evento["accion"] for evento in panel.resumen()["actividad_reciente"]]
        self.assertIn("Desactivó la categoría Cardio", acciones)

    def test_renombrar_cambia_el_nombre_en_las_maquinas(self):
        maquina = self.crear_maquina()
        self.patch(f"{URL_CATALOGO}/{grupo('Piernas')}", {"nombre": "Tren inferior"})
        self.assertEqual(self.get(url(maquina)).json()["grupos_musculares"][0]["nombre"], "Tren inferior")

    def test_solo_se_elimina_si_no_esta_en_uso(self):
        self.crear_maquina()
        respuesta = self.delete(f"{URL_CATALOGO}/{grupo('Glúteos')}")  # la máquina lo tiene
        self.assertEqual(respuesta.status_code, 409)
        self.assertIn("1 máquina(s)", respuesta.json()["message"])
        self.assertEqual(self.delete(f"{URL_CATALOGO}/{grupo('Pecho')}").status_code, 204)
        nombres = [g["nombre"] for g in self.get(URL_CATALOGO).json()["grupos_musculares"]]
        self.assertNotIn("Pecho", nombres)

    def test_queda_al_menos_una_activa(self):
        for nombre in ("Cardio", "Fuerza guiada", "Poleas / multifunción", "Peso libre y racks"):
            self.assertEqual(self.patch(f"{URL_CATALOGO}/{categoria(nombre)}", {"activa": False}).status_code, 200)
        respuesta = self.patch(f"{URL_CATALOGO}/{categoria('Funcional')}", {"activa": False})
        self.assertEqual(respuesta.status_code, 409)

    def test_solo_la_administracion_general_lo_modifica(self):
        surco = self.crear(nombre="PikaFit Surco")
        self.entrar(self.admin_de(surco))
        self.assertEqual(self.get(URL_CATALOGO).status_code, 200)
        self.assertEqual(self.post(URL_CATALOGO, {"tipo": "categoria", "nombre": "Otra"}).status_code, 403)
        self.assertEqual(self.patch(f"{URL_CATALOGO}/{categoria('Cardio')}", {"activa": False}).status_code, 403)
