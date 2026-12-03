"""
Pruebas de integración de socios y membresías (HU-057): alta, duplicados con oferta de renovación, fechas,
renovación, filtros y paginación, alcance por sede, tarjetas de resumen y bloques de Inicio.
"""
from datetime import timedelta
from decimal import Decimal

from django.db import connection
from django.utils import timezone

from bitacora.persistencia.models import RegistroBitacora, TipoEvento
from panel.aplicacion import services as panel
from planes.tests.test_api import URL_PLANES, PruebaPlanesApi
from sedes.persistencia.models import Sede
from sedes.tests.test_api import url as url_sede
from socios.dominio import fechas
from socios.persistencia.models import Membresia, MotivoSolicitud, SolicitudCodigoSocio, Socio

URL_SOCIOS = "/api/v1/socios"
CLAVES_SOCIO = {
    "identificador", "nombres", "apellidos", "nombre_completo", "dni", "correo", "telefono", "sede", "membresia",
    "estado", "estado_detalle", "activo", "fecha_alta", "membresias", "renovacion_inicio", "cuenta_app",
    "ultima_asistencia", "asistencia_detalle", "sin_asistir",
}


def url(socio, accion=""):
    return f"{URL_SOCIOS}/{socio['identificador']}{accion}"


class PruebaSociosApi(PruebaPlanesApi):
    def setUp(self):
        super().setUp()
        self.hoy = fechas.hoy()
        self.sede = self.crear()
        self.mensual = self.crear_plan()
        self.anual = self.crear_plan(nombre="Anual", duracion=12, precio="1000")

    def datos_socio(self, **cambios):
        return {
            "nombres": " Carlos ", "apellidos": "Ramírez  Soto", "dni": "45678912", "correo": "Carlos.R@Gmail.com",
            "telefono": "987 654 321", "sede": self.sede["identificador"], "plan": self.mensual["identificador"],
            **cambios,
        }

    def crear_socio(self, **cambios):
        respuesta = self.post(URL_SOCIOS, self.datos_socio(**cambios))
        self.assertEqual(respuesta.status_code, 201, respuesta.content)
        return respuesta.json()

    def vencer(self, socio, dias=5):
        """Deja la membresía actual del socio vencida hace unos días (directo en la base)."""
        inicio, fin = self.hoy - timedelta(days=40), self.hoy - timedelta(days=dias)
        codigo = socio["identificador"].rsplit("-", 1)[-1]
        Socio.objects.filter(codigo=codigo).update(fecha_inicio=inicio, fecha_fin=fin)
        pk = Socio.objects.get(codigo=codigo).pk
        Membresia.objects.filter(socio_id=pk).update(fecha_inicio=inicio, fecha_fin=fin)


class AltaSocioTests(PruebaSociosApi):
    def test_registra_al_socio_activo_con_su_membresia(self):
        socio = self.crear_socio()
        self.assertEqual(set(socio), CLAVES_SOCIO)
        self.assertEqual(socio["nombres"], "Carlos")
        self.assertEqual(socio["apellidos"], "Ramírez Soto")
        self.assertEqual(socio["correo"], "carlos.r@gmail.com")
        self.assertEqual(socio["telefono"], "987654321")
        self.assertTrue(socio["activo"])
        self.assertEqual(socio["estado"], "vigente")
        self.assertEqual(socio["sede"]["nombre"], "PikaFit Miraflores")
        fin = fechas.fin_por_defecto(self.hoy, 1)
        self.assertEqual(socio["membresia"]["fecha_fin"], fin.isoformat())  # calculada con la duración del plan
        self.assertEqual(socio["membresia"]["plan"]["nombre"], "Plan Mensual")
        self.assertEqual(len(socio["membresias"]), 1)
        self.assertEqual(socio["membresias"][0]["precio_texto"], "S/ 120.00")
        self.assertEqual(socio["membresias"][0]["tipo"], "alta")
        self.assertEqual(RegistroBitacora.objects.filter(tipo=TipoEvento.ALTA_SOCIO).count(), 1)

    def test_datos_obligatorios(self):
        respuesta = self.post(URL_SOCIOS, {"dni": "1234"})
        self.assertEqual(respuesta.status_code, 400)
        errores = respuesta.json()["errors"]
        for campo in ("nombres", "apellidos", "correo", "plan"):
            self.assertIn(campo, errores)
        self.assertEqual(errores["dni"], ["El DNI tiene 8 dígitos."])

    def test_el_inicio_es_el_dia_del_registro_y_el_fin_lo_pone_el_plan(self):
        # Aunque lleguen otras fechas, la membresía empieza hoy y dura lo que dice el plan (mensual)
        ayer = (self.hoy - timedelta(days=1)).isoformat()
        otro_dia = (self.hoy + timedelta(days=200)).isoformat()
        socio = self.post(URL_SOCIOS, self.datos_socio(fecha_inicio=ayer, fecha_fin=otro_dia)).json()
        self.assertEqual(socio["membresia"]["fecha_inicio"], self.hoy.isoformat())
        self.assertEqual(socio["membresia"]["fecha_fin"],
                         fechas.fin_por_defecto(self.hoy, 1, "meses").isoformat())

    def test_un_plan_inactivo_no_se_ofrece(self):
        self.patch(f"{URL_PLANES}/{self.anual['identificador']}/estado", {"activo": False})
        respuesta = self.post(URL_SOCIOS, self.datos_socio(plan=self.anual["identificador"]))
        self.assertEqual(respuesta.status_code, 400)
        self.assertEqual(respuesta.json()["errors"]["plan"], ["El plan no existe o está inactivo."])

    def test_una_sede_inactiva_no_recibe_socios(self):
        otra = self.crear(nombre="PikaFit Surco")
        self.patch(url_sede(otra, "/estado"), {"activa": False})
        respuesta = self.post(URL_SOCIOS, self.datos_socio(sede=otra["identificador"]))
        self.assertEqual(respuesta.status_code, 400)
        self.assertIn("sede", respuesta.json()["errors"])


    def test_el_detalle_del_plan_muestra_a_sus_socios(self):
        socio = self.crear_socio()
        plan = self.get(f"/api/v1/planes/{self.mensual['identificador']}").json()
        self.assertEqual(plan["socios"], 1)
        self.assertEqual(plan["socios_muestra"], [{"identificador": socio["identificador"],
                                                   "nombre": "Carlos Ramírez Soto"}])
        anual = self.get(f"/api/v1/planes/{self.anual['identificador']}").json()
        self.assertEqual(anual["socios_muestra"], [])


class DuplicadosTests(PruebaSociosApi):
    def test_dni_de_un_socio_vigente_se_rechaza(self):
        self.crear_socio()
        respuesta = self.post(URL_SOCIOS, self.datos_socio(correo="otro@gmail.com"))
        self.assertEqual(respuesta.status_code, 409)
        self.assertEqual(respuesta.json()["codigo"], "DATO_DUPLICADO")
        self.assertEqual(respuesta.json()["errors"]["dni"], ["Este DNI ya está registrado."])

    def test_dni_de_un_socio_vencido_ofrece_renovar(self):
        socio = self.crear_socio()
        self.vencer(socio)
        respuesta = self.post(URL_SOCIOS, self.datos_socio(correo="otro@gmail.com"))
        self.assertEqual(respuesta.status_code, 409)
        cuerpo = respuesta.json()
        self.assertEqual(cuerpo["codigo"], "SOCIO_RENOVABLE")
        self.assertEqual(cuerpo["errors"]["socio"], [socio["identificador"]])
        self.assertIn("Carlos Ramírez Soto", cuerpo["errors"]["dni"][0])
        self.assertEqual(Socio.objects.count(), 1)  # no se creó otra cuenta

    def test_correo_repetido(self):
        self.crear_socio()
        respuesta = self.post(URL_SOCIOS, self.datos_socio(dni="11112222", correo="CARLOS.R@gmail.com"))
        self.assertEqual(respuesta.status_code, 409)
        self.assertIn("correo", respuesta.json()["errors"])


class RenovacionTests(PruebaSociosApi):
    def test_renovar_un_socio_vencido_empieza_hoy(self):
        socio = self.crear_socio()
        self.vencer(socio)
        respuesta = self.post(url(socio, "/membresias"), {"plan": self.anual["identificador"]})
        self.assertEqual(respuesta.status_code, 201, respuesta.content)
        renovado = respuesta.json()
        self.assertEqual(renovado["estado"], "vigente")
        self.assertEqual(renovado["membresia"]["fecha_inicio"], self.hoy.isoformat())
        self.assertEqual(renovado["membresia"]["fecha_fin"], fechas.fin_por_defecto(self.hoy, 12).isoformat())
        self.assertEqual(renovado["membresia"]["plan"]["nombre"], "Anual")
        self.assertEqual([m["tipo"] for m in renovado["membresias"]], ["renovacion", "alta"])
        self.assertEqual(RegistroBitacora.objects.filter(tipo=TipoEvento.RENOVACION_MEMBRESIA).count(), 1)

    def test_renovar_un_socio_vigente_continua_sin_cortes(self):
        socio = self.crear_socio()
        fin_actual = fechas.date.fromisoformat(socio["membresia"]["fecha_fin"])
        self.assertEqual(socio["renovacion_inicio"], (fin_actual + timedelta(days=1)).isoformat())
        renovado = self.post(url(socio, "/membresias"), {"plan": self.mensual["identificador"]}).json()
        self.assertEqual(renovado["membresia"]["fecha_inicio"], self.hoy.isoformat())  # el acceso sigue continuo
        nuevo_fin = fechas.fin_por_defecto(fin_actual + timedelta(days=1), 1)
        self.assertEqual(renovado["membresia"]["fecha_fin"], nuevo_fin.isoformat())

    def test_la_renovacion_no_elige_su_inicio_ni_se_superpone(self):
        socio = self.crear_socio()
        fin_actual = fechas.date.fromisoformat(socio["membresia"]["fecha_fin"])
        respuesta = self.post(url(socio, "/membresias"), {"plan": self.mensual["identificador"],
                                                          "fecha_inicio": self.hoy.isoformat()})
        self.assertEqual(respuesta.status_code, 201, respuesta.content)
        renovacion = respuesta.json()["membresias"][0]
        self.assertEqual(renovacion["fecha_inicio"], (fin_actual + timedelta(days=1)).isoformat())

    def test_cambiar_el_precio_no_altera_lo_vendido(self):
        socio = self.crear_socio()
        self.patch(f"{URL_PLANES}/{self.mensual['identificador']}", {"precio": "150"})
        detalle = self.get(url(socio)).json()
        self.assertEqual(detalle["membresias"][0]["precio"], "120.00")

    def test_un_plan_con_membresias_no_se_elimina(self):
        self.crear_socio()
        respuesta = self.delete(f"{URL_PLANES}/{self.mensual['identificador']}")
        self.assertEqual(respuesta.status_code, 409)
        self.assertEqual(self.get(URL_PLANES).json()[0]["socios"], 1)


class EdicionYEstadoTests(PruebaSociosApi):
    def test_edita_correo_y_telefono_y_los_registra(self):
        socio = self.crear_socio()
        respuesta = self.patch(url(socio), {"telefono": "912345678", "correo": " Carlos.Nuevo@Gmail.com "})
        self.assertEqual(respuesta.status_code, 200, respuesta.content)
        self.assertEqual((respuesta.json()["correo"], respuesta.json()["telefono"]),
                         ("carlos.nuevo@gmail.com", "912345678"))
        evento = RegistroBitacora.objects.get(tipo=TipoEvento.CAMBIO_DATOS_SOCIO)
        self.assertEqual(evento.valor_nuevo, "Cambió: correo, teléfono")

    def test_solo_se_editan_correo_y_telefono(self):
        socio = self.crear_socio()
        for datos in ({"nombres": "Otro"}, {"apellidos": "Otro"}, {"dni": "11112222"},
                      {"sede": self.sede["identificador"]}, {"telefono": "912345678", "nombres": "Otro"}):
            respuesta = self.patch(url(socio), datos)
            self.assertEqual(respuesta.status_code, 400, datos)
        detalle = self.get(url(socio)).json()
        self.assertEqual((detalle["nombres"], detalle["dni"], detalle["telefono"]),
                         (socio["nombres"], socio["dni"], socio["telefono"]))

    def test_editar_con_un_correo_ajeno_se_rechaza(self):
        self.crear_socio()
        otro = self.crear_socio(dni="11112222", correo="ana@gmail.com")
        self.assertEqual(self.patch(url(otro), {"correo": "carlos.r@gmail.com"}).status_code, 409)

    def test_desactivar_la_cuenta(self):
        socio = self.crear_socio()
        respuesta = self.patch(url(socio, "/estado"), {"activo": False})
        self.assertEqual(respuesta.json()["estado"], "inactivo")
        renovar = self.post(url(socio, "/membresias"), {"plan": self.mensual["identificador"]})
        self.assertEqual(renovar.status_code, 409)

    def test_una_sede_con_socios_no_se_elimina(self):
        otra = self.crear(nombre="PikaFit Surco")
        self.crear_socio(sede=otra["identificador"])
        respuesta = self.delete(url_sede(otra))
        self.assertEqual(respuesta.status_code, 409)
        self.assertIn("1 socio(s)", respuesta.json()["message"])


class ListaTests(PruebaSociosApi):
    def test_pagina_de_diez_con_rango(self):
        for numero in range(12):
            self.crear_socio(dni=f"{10000000 + numero}", correo=f"socio{numero}@gmail.com")
        primera = self.get(URL_SOCIOS).json()
        self.assertEqual((primera["total"], primera["paginas"], primera["desde"], primera["hasta"]), (12, 2, 1, 10))
        segunda = self.get(f"{URL_SOCIOS}?pagina=2").json()
        self.assertEqual(len(segunda["resultados"]), 2)
        self.assertEqual((segunda["desde"], segunda["hasta"]), (11, 12))
        todos = self.get(f"{URL_SOCIOS}?por_pagina=20").json()
        self.assertEqual((todos["paginas"], todos["por_pagina"], len(todos["resultados"])), (1, 20, 12))
        self.assertEqual(self.get(f"{URL_SOCIOS}?por_pagina=7").status_code, 400)

    def test_filtros_por_estado_plan_y_busqueda(self):
        vencido = self.crear_socio()
        self.vencer(vencido)
        self.crear_socio(dni="11112222", correo="ana@gmail.com", nombres="Ana", apellidos="Torres",
                         plan=self.anual["identificador"])

        def nombres(consulta):
            return [s["nombres"] for s in self.get(f"{URL_SOCIOS}?{consulta}").json()["resultados"]]

        self.assertEqual(nombres("estado=vencida"), ["Carlos"])
        self.assertEqual(nombres("estado=vigente"), ["Ana"])
        # Varios a la vez: cualquiera de los elegidos
        self.assertEqual(nombres("estado=vigente,vencida"), ["Ana", "Carlos"])
        self.assertEqual(nombres(f"plan={self.anual['identificador']},{self.mensual['identificador']}"), ["Ana", "Carlos"])
        self.assertEqual(self.get(f"{URL_SOCIOS}?estado=vigente,otro").status_code, 400)
        self.assertEqual(nombres(f"plan={self.anual['identificador']}"), ["Ana"])
        self.assertEqual(nombres("busqueda=ana torres"), ["Ana"])
        self.assertEqual(nombres("busqueda=45678912"), ["Carlos"])
        self.assertEqual(nombres(f"alta_desde={self.hoy.isoformat()}&alta_hasta={self.hoy.isoformat()}"),
                         ["Ana", "Carlos"])

    def test_rango_de_alta_invertido(self):
        respuesta = self.get(f"{URL_SOCIOS}?alta_desde=2026-11-20&alta_hasta=2026-11-01")
        self.assertEqual(respuesta.status_code, 400)
        self.assertIn("alta_hasta", respuesta.json()["errors"])
        manana = (self.hoy + timedelta(days=1)).isoformat()
        futuro = self.get(f"{URL_SOCIOS}?alta_hasta={manana}").json()["errors"]
        self.assertEqual(futuro["alta_hasta"], ["La fecha final no puede ser posterior a hoy."])


class AlcanceSociosTests(PruebaSociosApi):
    def test_el_administrador_de_sede_solo_ve_y_registra_en_su_sede(self):
        surco = self.crear(nombre="PikaFit Surco")
        del_principal = self.crear_socio()
        self.entrar(self.admin_de(surco))
        propio = self.crear_socio(dni="11112222", correo="ana@gmail.com", sede="")  # va a su sede sin elegirla
        self.assertEqual(propio["sede"]["nombre"], "PikaFit Surco")
        lista = self.get(URL_SOCIOS).json()
        self.assertEqual([s["dni"] for s in lista["resultados"]], ["11112222"])
        self.assertEqual(self.get(url(del_principal)).status_code, 403)
        otra_sede = self.post(URL_SOCIOS, self.datos_socio(dni="33334444", correo="x@gmail.com"))
        self.assertEqual(otra_sede.status_code, 403)

    def test_un_dni_de_otra_sede_no_ofrece_renovar(self):
        surco = self.crear(nombre="PikaFit Surco")
        socio = self.crear_socio()
        self.vencer(socio)
        self.entrar(self.admin_de(surco))
        respuesta = self.post(URL_SOCIOS, self.datos_socio(sede="", correo="otro@gmail.com"))
        self.assertEqual(respuesta.json()["codigo"], "DATO_DUPLICADO")
        self.assertEqual(respuesta.json()["errors"]["dni"], ["Este DNI ya está registrado en otra sede."])


class ResumenYPanelTests(PruebaSociosApi):
    def test_tarjetas_de_socios(self):
        self.crear_socio()
        vencido = self.crear_socio(dni="11112222", correo="ana@gmail.com", plan=self.anual["identificador"])
        self.vencer(vencido)
        tarjetas = self.get(f"{URL_SOCIOS}/resumen").json()
        self.assertEqual(tarjetas["socios_totales"]["total"], 2)
        self.assertEqual(tarjetas["nuevos_mes"]["total"], 2)
        self.assertEqual(tarjetas["activos"], {**tarjetas["activos"], "total": 1, "porcentaje": 50})
        self.assertEqual(Decimal(tarjetas["ingresos_mes"]["total"]), Decimal("1120"))
        self.assertEqual(tarjetas["ingresos_mes"]["total_texto"], "S/ 1,120.00")
        self.assertEqual(len(tarjetas["socios_totales"]["serie"]), 6)
        # Quiénes son los nuevos del mes, el más reciente primero (con su plan)
        self.assertEqual([p["nombre"] for p in tarjetas["nuevos_mes"]["personas"]],
                         [vencido["nombre_completo"], "Carlos Ramírez Soto"])
        self.assertEqual(tarjetas["nuevos_mes"]["personas"][0]["detalle"], "Anual")
        self.assertNotIn("personas", tarjetas["socios_totales"])

    def test_bloques_de_inicio(self):
        socio = self.crear_socio()
        codigo = socio["identificador"].rsplit("-", 1)[-1]
        Socio.objects.filter(codigo=codigo).update(fecha_fin=self.hoy + timedelta(days=3))
        datos = panel.resumen()
        self.assertEqual(datos["estado_membresias"], {"activas": 0, "por_vencer": 1, "vencidas": 0})
        self.assertEqual(datos["proximos_vencimientos"][0]["dias_restantes"], 3)
        self.assertEqual(datos["proximos_vencimientos"][0]["socio"], "Carlos Ramírez Soto")
        self.assertEqual(datos["estadisticas"]["planes_activos"], 2)
        self.assertEqual(sum(datos["evolucion_membresias"]["30_dias"]["nuevas"]), 1)
        self.assertEqual(len(datos["evolucion_membresias"]["1_anio"]["etiquetas"]), 12)
        acciones = [evento["accion"] for evento in datos["actividad_reciente"]]
        self.assertIn("Registró al socio Carlos Ramírez Soto", acciones)

    def test_el_panel_de_un_administrador_de_sede_solo_cuenta_su_sede(self):
        surco = self.crear(nombre="PikaFit Surco")
        self.crear_socio()
        sede_id = Sede.objects.get(codigo=surco["identificador"].rsplit("-", 1)[-1]).pk
        self.assertEqual(panel.resumen(general=False, sede_id=sede_id)["socios"]["total"], 0)
        self.assertEqual(panel.resumen()["socios"]["total"], 1)


class FechasTests(PruebaSociosApi):
    def test_sumar_meses_respeta_el_fin_de_mes(self):
        self.assertEqual(fechas.sumar_meses(fechas.date(2026, 1, 31), 1), fechas.date(2026, 2, 28))
        self.assertEqual(fechas.fin_por_defecto(fechas.date(2026, 11, 23), 1), fechas.date(2026, 12, 22))
        self.assertEqual(fechas.fin_por_defecto(fechas.date(2026, 11, 23), 12), fechas.date(2027, 11, 22))


class PlanesConSociosTests(PruebaSociosApi):
    """Los números de Planes salen de las membresías de los socios."""

    def test_detalle_del_plan_con_sus_suscripciones(self):
        self.crear_socio()
        vencido = self.crear_socio(dni="11112222", correo="ana@gmail.com", nombres="Ana")
        self.vencer(vencido, dias=3)
        detalle = self.get(f"{URL_PLANES}/{self.mensual['identificador']}").json()
        numeros = detalle["estadisticas"]
        self.assertEqual(numeros["suscripciones_activas"]["total"], 1)
        self.assertEqual(numeros["nuevas_mes"]["total"], 2)
        self.assertEqual(numeros["rendimiento"]["totales"]["vencidas"], 1)
        self.assertEqual(numeros["renovaciones_mes"]["total"], 0)
        self.assertEqual(len(numeros["rendimiento"]["etiquetas"]), 30)
        self.assertEqual(len(detalle["ultimas_suscripciones"]), 2)
        self.assertEqual({s["estado"] for s in detalle["ultimas_suscripciones"]}, {"vigente", "vencida"})

        # Renovar al vencido en el anual: cuenta como renovación del anual y deja de ser vencida sin renovar
        self.post(url(vencido, "/membresias"), {"plan": self.anual["identificador"]})
        anual = self.get(f"{URL_PLANES}/{self.anual['identificador']}").json()["estadisticas"]
        self.assertEqual(anual["renovaciones_mes"]["total"], 1)
        self.assertEqual(anual["suscripciones_activas"]["total"], 1)
        mensual = self.get(f"{URL_PLANES}/{self.mensual['identificador']}").json()["estadisticas"]
        self.assertEqual(mensual["rendimiento"]["totales"]["vencidas"], 0)

        pagina = self.get(f"{URL_PLANES}/{self.mensual['identificador']}/suscripciones").json()
        self.assertEqual((pagina["total"], pagina["desde"], pagina["hasta"]), (2, 1, 2))
        self.assertEqual(pagina["resultados"][0]["socio"]["nombre"], "Ana Ramírez Soto")

        resumen = self.get(f"{URL_PLANES}/resumen").json()
        self.assertEqual(resumen["suscripciones_activas"]["total"], 2)
        self.assertEqual(resumen["tasa_renovacion"]["porcentaje"], 100)  # la única vencida se renovó

    def test_pase_diario_vence_el_mismo_dia(self):
        pase = self.crear_plan(nombre="Day Pass", duracion=1, unidad_duracion="dias", precio="25")
        socio = self.crear_socio(plan=pase["identificador"])
        self.assertEqual(socio["membresia"]["fecha_fin"], self.hoy.isoformat())
        self.assertEqual(socio["membresias"][0]["duracion_texto"], "1 día")

    def test_el_administrador_de_sede_ve_solo_los_numeros_de_su_sede(self):
        surco = self.crear(nombre="PikaFit Surco")
        self.crear_socio()
        self.entrar(self.admin_de(surco))
        detalle = self.get(f"{URL_PLANES}/{self.mensual['identificador']}").json()
        self.assertEqual(detalle["estadisticas"]["suscripciones_activas"]["total"], 0)
        self.assertEqual(detalle["socios"], 0)
        self.assertEqual(detalle["ultimas_suscripciones"], [])
        self.assertEqual(self.get(f"/api/v1/reportes/actividad?registro={self.mensual['identificador']}").status_code,
                         403)


class CodigoActivacionTests(PruebaSociosApi):
    """Contrato con el back de Usuario (Spring): el panel pide el código y lee el estado de la cuenta."""

    def socio_id(self, socio):
        return Socio.objects.get(codigo=socio["identificador"].rsplit("-", 1)[-1]).pk

    def atender(self, socio, estado_cuenta=None, vence_en=None):
        """Simula a Spring: atiende la solicitud y deja la cuenta como la dejaría él."""
        socio_id = self.socio_id(socio)
        SolicitudCodigoSocio.objects.filter(socio_id=socio_id, atendida_en__isnull=True).update(
            atendida_en=timezone.now(), resultado="enviado")
        if estado_cuenta:
            # Spring guarda el correo con el que se activó (el que tenía el socio al enviarle el código)
            cuenta = {"socio_id": socio_id, "estado": estado_cuenta, "correo": Socio.objects.get(pk=socio_id).correo}
            if vence_en:
                cuenta["codigo"] = {"proposito": "ACTIVACION", "hash": "x", "intentos": 0, "vence_en": vence_en}
            connection.database["cuentas_socio"].replace_one({"socio_id": socio_id}, cuenta, upsert=True)

    def tearDown(self):
        connection.database["cuentas_socio"].delete_many({})
        super().tearDown()

    def test_el_alta_pide_el_codigo_de_activacion(self):
        socio = self.crear_socio()
        solicitud = SolicitudCodigoSocio.objects.get(socio_id=self.socio_id(socio))
        self.assertEqual((solicitud.motivo, solicitud.solicitada_por), (MotivoSolicitud.ALTA, self.cuenta.codigo))
        self.assertEqual(socio["cuenta_app"]["estado"], "enviando")

    def test_estados_de_la_cuenta_del_socio(self):
        socio = self.crear_socio()
        self.atender(socio, "PENDIENTE", timezone.now() + timedelta(hours=20))
        cuenta = self.get(url(socio)).json()["cuenta_app"]
        self.assertEqual((cuenta["estado"], cuenta["estado_texto"]), ("pendiente", "Pendiente de activar"))
        self.assertIsNotNone(cuenta["codigo_vence"])
        self.assertTrue(cuenta["reenviable"])
        self.atender(socio, "PENDIENTE", timezone.now() - timedelta(minutes=1))
        self.assertEqual(self.get(url(socio)).json()["cuenta_app"]["estado"], "codigo_vencido")
        self.atender(socio, "ACTIVA")
        lista = self.get(URL_SOCIOS).json()["resultados"]
        self.assertEqual(lista[0]["cuenta_app"]["estado"], "activa")

    def test_reenviar_el_codigo_cuando_vencio(self):
        socio = self.crear_socio()
        respuesta = self.post(url(socio, "/codigo-activacion"), {})
        self.assertError(respuesta, 409, "OPERACION_NO_PERMITIDA")  # aún se está enviando el primero
        self.atender(socio, "PENDIENTE", timezone.now() - timedelta(hours=1))
        respuesta = self.post(url(socio, "/codigo-activacion"), {})
        self.assertEqual(respuesta.status_code, 202, respuesta.content)
        self.assertEqual(respuesta.json()["cuenta_app"]["estado"], "enviando")
        solicitudes = SolicitudCodigoSocio.objects.filter(socio_id=self.socio_id(socio)).order_by("fecha_solicitud")
        self.assertEqual([s.motivo for s in solicitudes], ["alta", "reenvio"])
        evento = RegistroBitacora.objects.get(tipo=TipoEvento.ENVIO_CODIGO_SOCIO)
        self.assertEqual(evento.valor_nuevo, "carlos.r@gmail.com")

    def test_no_se_reenvia_a_una_cuenta_activa_ni_desactivada(self):
        socio = self.crear_socio()
        self.atender(socio, "ACTIVA")
        self.assertError(self.post(url(socio, "/codigo-activacion"), {}), 409, "OPERACION_NO_PERMITIDA")
        self.patch(url(socio, "/estado"), {"activo": False})
        self.assertError(self.post(url(socio, "/codigo-activacion"), {}), 409, "OPERACION_NO_PERMITIDA")

    def test_socios_antiguos_sin_codigo(self):
        socio = self.crear_socio()
        SolicitudCodigoSocio.objects.all().delete()
        self.assertEqual(self.get(url(socio)).json()["cuenta_app"]["estado"], "sin_codigo")
        self.assertEqual(self.post(url(socio, "/codigo-activacion"), {}).status_code, 202)

    def test_reactivar_sin_activar_la_app_envia_un_codigo_nuevo(self):
        socio = self.crear_socio()
        self.atender(socio, "PENDIENTE", timezone.now() - timedelta(hours=1))
        self.patch(url(socio, "/estado"), {"activo": False})
        respuesta = self.patch(url(socio, "/estado"), {"activo": True})
        self.assertEqual(respuesta.status_code, 200, respuesta.content)
        self.assertEqual(respuesta.json()["cuenta_app"]["estado"], "enviando")
        solicitudes = SolicitudCodigoSocio.objects.filter(socio_id=self.socio_id(socio)).order_by("fecha_solicitud")
        self.assertEqual([s.motivo for s in solicitudes], ["alta", "reenvio"])
        self.assertTrue(RegistroBitacora.objects.filter(tipo=TipoEvento.ENVIO_CODIGO_SOCIO).exists())

    def test_reactivar_con_la_app_activada_no_envia_codigo(self):
        socio = self.crear_socio()
        self.atender(socio, "ACTIVA")
        self.patch(url(socio, "/estado"), {"activo": False})
        respuesta = self.patch(url(socio, "/estado"), {"activo": True})
        self.assertEqual(respuesta.json()["cuenta_app"]["estado"], "activa")
        self.assertFalse(respuesta.json()["cuenta_app"]["reenviable"])
        self.assertEqual(SolicitudCodigoSocio.objects.filter(socio_id=self.socio_id(socio)).count(), 1)
        self.assertFalse(RegistroBitacora.objects.filter(tipo=TipoEvento.ENVIO_CODIGO_SOCIO).exists())

    def test_cambiar_el_correo_sin_activar_envia_un_codigo_al_nuevo(self):
        socio = self.crear_socio()
        self.atender(socio, "PENDIENTE", timezone.now() + timedelta(hours=20))
        respuesta = self.patch(url(socio), {"correo": "carlos.bien@gmail.com"})
        self.assertEqual(respuesta.json()["cuenta_app"]["estado"], "enviando")
        solicitudes = SolicitudCodigoSocio.objects.filter(socio_id=self.socio_id(socio)).order_by("fecha_solicitud")
        self.assertEqual([s.motivo for s in solicitudes], ["alta", "reenvio"])
        evento = RegistroBitacora.objects.get(tipo=TipoEvento.ENVIO_CODIGO_SOCIO)
        self.assertEqual(evento.valor_nuevo, "carlos.bien@gmail.com")

    def test_cambiar_el_correo_con_la_cuenta_activa_obliga_a_activarla_de_nuevo(self):
        socio = self.crear_socio()
        self.atender(socio, "ACTIVA")
        self.patch(url(socio), {"telefono": "987654321"})  # el teléfono no toca la cuenta
        self.assertEqual(SolicitudCodigoSocio.objects.filter(socio_id=self.socio_id(socio)).count(), 1)
        respuesta = self.patch(url(socio), {"correo": "carlos.bien@gmail.com", "telefono": "912345678"})
        self.assertEqual(respuesta.json()["cuenta_app"]["estado"], "enviando")
        solicitudes = SolicitudCodigoSocio.objects.filter(socio_id=self.socio_id(socio)).order_by("fecha_solicitud")
        self.assertEqual([s.motivo for s in solicitudes], ["alta", "reenvio"])
        # Spring la deja pendiente con el código para el correo nuevo
        self.atender(socio, "PENDIENTE", timezone.now() + timedelta(hours=20))
        self.assertEqual(self.get(url(socio)).json()["cuenta_app"]["estado"], "pendiente")

    def test_cambiar_el_correo_de_un_socio_desactivado_envia_el_codigo_al_reactivarlo(self):
        socio = self.crear_socio()
        self.atender(socio, "ACTIVA")
        self.patch(url(socio, "/estado"), {"activo": False})
        respuesta = self.patch(url(socio), {"correo": "carlos.bien@gmail.com"})
        cuenta = respuesta.json()["cuenta_app"]
        self.assertEqual((cuenta["estado"], cuenta["reenviable"]), ("sin_codigo", False))
        self.assertEqual(SolicitudCodigoSocio.objects.filter(socio_id=self.socio_id(socio)).count(), 1)
        respuesta = self.patch(url(socio, "/estado"), {"activo": True})
        self.assertEqual(respuesta.json()["cuenta_app"]["estado"], "enviando")
        self.assertEqual(SolicitudCodigoSocio.objects.filter(socio_id=self.socio_id(socio)).count(), 2)

    def test_el_administrador_de_otra_sede_no_puede_reenviar(self):
        socio = self.crear_socio()
        surco = self.crear(nombre="PikaFit Surco")
        self.entrar(self.admin_de(surco))
        self.assertError(self.post(url(socio, "/codigo-activacion"), {}), 403, "SIN_PERMISO")
