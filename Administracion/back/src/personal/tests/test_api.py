"""
Pruebas de integración de la API del personal (HU-005 asignación de cargos y HU-007 alta del personal).

Recorren la petición completa contra la base de pruebas. Usan la base común de las pruebas de cuenta
(hasher rápido, correos en mail.outbox y logs silenciados).
"""
import logging
import re
from unittest import mock

from bitacora.persistencia.models import RegistroBitacora, TipoEvento
from clinicas.persistencia.models import Clinica
from cuenta.persistencia.models import Administrador
from cuenta.dominio.roles import Cargo, Rol
from cuenta.tests import datos
from cuenta.tests.test_api import PruebaApi
from sedes.persistencia.models import Sede

URL_PERSONAL = "/api/v1/personal"
CLAVES_PERSONAL = {"identificador", "nombres", "apellidos", "correo", "dni", "rol", "cargo", "clinica", "sede",
                   "estado", "ultimo_acceso", "fecha_creacion"}
NUEVO = {
    "nombres": "  Laura   Sofía ",
    "apellidos": "Martínez Paz",
    "dni": "45678912",
    "correo": "Laura.Martinez@PikaFit.pe",
    "cargo": Cargo.GERENTE_GENERAL,
}


def url(cuenta, accion=""):
    return f"{URL_PERSONAL}/{cuenta.identificador}{accion}"


class PruebaPersonalApi(PruebaApi):
    @classmethod
    def setUpClass(cls):
        super().setUpClass()
        cls.enterClassContext(mock.patch.object(logging.getLogger("personal"), "disabled", True))

    def setUp(self):
        super().setUp()  # crea self.cuenta: administrador del gimnasio activo
        self.entrar(self.cuenta)

    def entrar(self, cuenta, contrasena=datos.CONTRASENA_VALIDA):
        respuesta = self.iniciar_sesion(cuenta.correo, contrasena)
        self.assertEqual(respuesta.status_code, 200, respuesta.content)
        self.autenticar(respuesta.json()["token_acceso"])
        return respuesta.json()["token_acceso"]

    def patch(self, ruta, cuerpo):
        return self.cliente.patch(ruta, cuerpo, format="json")

    def otro_administrador(self, **cambios):
        valores = {"correo": "otro.admin@pikafit.pe", "nombres": "Carlos", "apellidos": "Ramírez", "dni": "11223344"}
        return datos.guardar(datos.administrador(**{**valores, **cambios}))

    def clinica(self, nombre="Clínica Vida", activa=True):
        """Clínica afiliada guardada directo en la base (HU-010)."""
        return Clinica.objects.create(
            nombre=nombre, ruc="20100047218", direccion="Av. Arequipa 100", departamento="Lima", provincia="Lima",
            distrito="Lince", telefono="014445555", activa=activa,
            horario=[{"dia": d, "abierto": True, "apertura": "08:00", "cierre": "18:00"} for d in
                     ("lunes", "martes", "miercoles", "jueves", "viernes", "sabado", "domingo")],
        )

    def sede(self, nombre, principal=False):
        """Sede activa guardada directo en la base (HU-010)."""
        return Sede.objects.create(nombre=nombre, direccion="Av. Larco 123", departamento="Lima", provincia="Lima",
                                   distrito="Miraflores", telefono="987654321", hora_apertura="06:00",
                                   hora_cierre="22:00", principal=principal)

    def jefe_de_la_principal(self):
        """Cargo y sede de un jefe de la sede principal (la crea): el alta que siempre se puede hacer."""
        principal = Sede.objects.filter(principal=True).first() or self.sede("PikaFit Miraflores", principal=True)
        return {"cargo": Cargo.JEFE_SEDE, "sede": principal.identificador}

    def recepcionista(self, clinica):
        return datos.guardar(datos.administrador(correo="recepcion@vida.pe", dni="77889900",
                                                 rol=Rol.RECEPCIONISTA_CLINICA, clinica_id=clinica.pk))

    def eventos(self, tipo):
        return list(RegistroBitacora.objects.filter(tipo=tipo))

    def codigo_del_correo(self):
        """Lee el código de 6 dígitos del último correo enviado (versión en texto plano)."""
        coincidencia = re.search(r"\b(\d{6})\b", self.correos_enviados()[-1].body)
        self.assertIsNotNone(coincidencia, "El correo no contiene un código de 6 dígitos")
        return coincidencia.group(1) if coincidencia else ""


class ConsultaPersonalApiTests(PruebaPersonalApi):
    def test_lista_el_personal_sin_datos_internos(self):
        self.otro_administrador()
        respuesta = self.get(URL_PERSONAL)
        self.assertEqual(respuesta.status_code, 200)
        self.assertEqual(len(respuesta.json()), 2)
        self.assertEqual(set(respuesta.json()[0]), CLAVES_PERSONAL)
        self.assertEqual({p["estado"] for p in respuesta.json()}, {"activo"})
        self.assertEqual({p["cargo"] for p in respuesta.json()}, {"gerente_general"})

    def test_los_recepcionistas_no_estan_en_el_personal_del_gimnasio(self):
        """Los gestiona el jefe de cada clínica: el gimnasio no los lista ni los modifica."""
        recepcionista = self.recepcionista(self.clinica())
        self.assertNotIn(recepcionista.correo, [p["correo"] for p in self.get(URL_PERSONAL).json()])
        self.assertError(self.patch(url(recepcionista), {"nombres": "Otra"}), 404, "NO_ENCONTRADO")
        self.assertError(self.patch(url(recepcionista, "/estado"), {"activo": False}), 404, "NO_ENCONTRADO")
        self.assertError(self.cliente.delete(url(recepcionista)), 404, "NO_ENCONTRADO")
        self.assertTrue(Administrador.objects.get(pk=recepcionista.pk).activo)

    def test_el_jefe_de_sede_consulta_a_los_jefes_sin_modificarlos(self):
        principal = self.sede("PikaFit Miraflores", principal=True)
        surco = self.sede("PikaFit Surco")
        jefe = self.otro_administrador(sede_id=surco.pk)
        jefe_clinica = datos.guardar(datos.administrador_clinica(dni="66778899"))
        jefe_principal = self.otro_administrador(correo="jefe.principal@pikafit.pe", dni="11223355",
                                                 sede_id=principal.pk)
        self.entrar(jefe)

        respuesta = self.get(URL_PERSONAL)
        self.assertEqual(respuesta.status_code, 200)
        # Al gerente general (self.cuenta) no lo ve; a los jefes, también a los de la sede principal, sí
        self.assertEqual({(p["correo"], p["cargo"]) for p in respuesta.json()},
                         {(jefe.correo, "jefe_sede"), (jefe_principal.correo, "jefe_sede"),
                          (jefe_clinica.correo, "jefe_clinica")})
        self.assertNotIn("dni", respuesta.json()[0])  # no lo necesita para ubicar a cada jefe
        self.assertNotIn("ultimo_acceso", respuesta.json()[0])
        self.assertError(self.post(URL_PERSONAL, NUEVO), 403, "SIN_PERMISO")
        self.assertError(self.patch(url(jefe_clinica), {"nombres": "Otra"}), 403, "SIN_PERMISO")

    def test_sin_sesion_responde_401(self):
        self.autenticar(None)
        self.assertError(self.get(URL_PERSONAL), 401, "NO_AUTENTICADO")

    def test_el_personal_de_clinica_recibe_403(self):
        clinica = datos.guardar(datos.administrador_clinica())
        self.entrar(clinica)
        self.assertError(self.get(URL_PERSONAL), 403, "SIN_PERMISO")


class AltaPersonalApiTests(PruebaPersonalApi):
    def test_crea_la_cuenta_pendiente_y_envia_el_codigo_de_activacion(self):
        respuesta = self.post(URL_PERSONAL, {**NUEVO, **self.jefe_de_la_principal()})

        self.assertEqual(respuesta.status_code, 201, respuesta.content)
        cuerpo = respuesta.json()
        self.assertEqual((cuerpo["nombres"], cuerpo["correo"]), ("Laura Sofía", "laura.martinez@pikafit.pe"))
        self.assertEqual(cuerpo["estado"], "pendiente")
        correo = self.correos_enviados()[-1]
        self.assertEqual(correo.to, ["laura.martinez@pikafit.pe"])
        self.assertIn("activa tu cuenta", correo.subject.lower())
        self.assertEqual((cuerpo["cargo"], cuerpo["rol"]), ("jefe_sede", Rol.ADMINISTRADOR_GIMNASIO))
        self.assertEqual(cuerpo["sede"]["nombre"], "PikaFit Miraflores")
        self.assertIn("como Jefe de sede", correo.body)
        alta = self.eventos(TipoEvento.ALTA_PERSONAL)[0]
        self.assertEqual((alta.realizado_por, alta.valor_nuevo), (self.cuenta.codigo, "Jefe de sede"))

    def test_solo_hay_un_gerente_general(self):
        cuerpo = self.assertError(self.post(URL_PERSONAL, NUEVO), 400, "DATOS_INVALIDOS")
        self.assertEqual(cuerpo["errors"]["cargo"], ["Ya hay un gerente general registrado. Elige otro cargo."])
        self.assertFalse(Administrador.objects.filter(dni=NUEVO["dni"]).exists())


    def test_la_persona_activa_su_cuenta_con_el_codigo_y_luego_inicia_sesion(self):
        self.post(URL_PERSONAL, {**NUEVO, **self.jefe_de_la_principal()})
        self.autenticar(None)
        # Sin activar: mismo rechazo genérico que una contraseña incorrecta
        self.assertError(self.iniciar_sesion("laura.martinez@pikafit.pe", "cualquiera"), 401, "CREDENCIALES_INVALIDAS")

        codigo = self.codigo_del_correo()
        verificacion = self.post(datos.URL_VERIFICACION, {"correo": "laura.martinez@pikafit.pe", "codigo": codigo})
        self.assertEqual(verificacion.status_code, 200, verificacion.content)
        activacion = self.post(datos.URL_RESTABLECIMIENTO, {
            "token_restablecimiento": verificacion.json()["token_restablecimiento"],
            "nueva_contrasena": datos.CONTRASENA_NUEVA,
        })
        self.assertEqual(activacion.status_code, 204)

        self.assertEqual(self.iniciar_sesion("laura.martinez@pikafit.pe", datos.CONTRASENA_NUEVA).status_code, 200)
        self.assertEqual(Administrador.objects.get(correo="laura.martinez@pikafit.pe").estado, "activo")
        self.assertEqual(len(self.eventos(TipoEvento.ACTIVACION_CUENTA)), 1)

    def test_correo_repetido_indica_el_campo(self):
        cuerpo = self.assertError(self.post(URL_PERSONAL, {**NUEVO, "correo": datos.CORREO_GIMNASIO.upper()}),
                                  409, "DATO_DUPLICADO")
        self.assertIn("correo", cuerpo["errors"])

    def test_dni_repetido_indica_el_campo(self):
        self.otro_administrador(dni=NUEVO["dni"])
        cuerpo = self.assertError(self.post(URL_PERSONAL, NUEVO), 409, "DATO_DUPLICADO")
        self.assertIn("dni", cuerpo["errors"])

    def test_datos_invalidos_indican_cada_campo(self):
        cuerpo = self.assertError(self.post(URL_PERSONAL, {"nombres": "Ana3", "dni": "1234567", "correo": "x",
                                                           "cargo": "socio"}), 400, "DATOS_INVALIDOS")
        self.assertEqual(set(cuerpo["errors"]), {"nombres", "apellidos", "dni", "correo", "cargo"})
        self.assertFalse(self.correos_enviados())

    def test_el_gimnasio_no_registra_recepcionistas(self):
        cuerpo = self.assertError(self.post(URL_PERSONAL, {**NUEVO, "cargo": Cargo.RECEPCIONISTA,
                                                           "clinica": self.clinica().identificador}),
                                  400, "DATOS_INVALIDOS")
        self.assertEqual(cuerpo["errors"]["cargo"], ["Elige un cargo válido."])
        self.assertFalse(Administrador.objects.filter(dni=NUEVO["dni"]).exists())

    def test_el_jefe_de_clinica_necesita_una_clinica_registrada(self):
        cuerpo = self.assertError(self.post(URL_PERSONAL, {**NUEVO, "cargo": Cargo.JEFE_CLINICA}),
                                  400, "DATOS_INVALIDOS")
        self.assertIn("Primero registra la clínica", cuerpo["errors"]["clinica"][0])
        self.assertFalse(Administrador.objects.filter(dni=NUEVO["dni"]).exists())

    def test_registra_al_jefe_de_clinica_con_su_clinica(self):
        clinica = self.clinica()
        respuesta = self.post(URL_PERSONAL, {**NUEVO, "cargo": Cargo.JEFE_CLINICA, "clinica": clinica.identificador})
        self.assertEqual(respuesta.status_code, 201, respuesta.content)
        self.assertEqual(respuesta.json()["clinica"], {"identificador": clinica.identificador, "nombre": "Clínica Vida"})
        self.assertEqual((respuesta.json()["cargo"], respuesta.json()["rol"]),
                         ("jefe_clinica", Rol.ADMINISTRADOR_CLINICA))
        self.assertIsNone(respuesta.json()["sede"])
        self.assertIn("como Jefe de clínica", self.correos_enviados()[-1].body)

    def test_con_clinicas_pide_elegir_una_activa(self):
        self.clinica()
        inactiva = self.clinica("Clínica Cerrada", activa=False)
        cuerpo = self.assertError(self.post(URL_PERSONAL, {**NUEVO, "cargo": Cargo.JEFE_CLINICA}),
                                  400, "DATOS_INVALIDOS")
        self.assertEqual(cuerpo["errors"]["clinica"], ["Elige la clínica."])
        cuerpo = self.assertError(self.post(URL_PERSONAL, {**NUEVO, "cargo": Cargo.JEFE_CLINICA,
                                                           "clinica": inactiva.identificador}), 400, "DATOS_INVALIDOS")
        self.assertIn("inactiva", cuerpo["errors"]["clinica"][0])

    def test_el_jefe_de_sede_necesita_una_sede_y_puede_ser_la_principal(self):
        jefe = {**NUEVO, "cargo": Cargo.JEFE_SEDE}
        cuerpo = self.assertError(self.post(URL_PERSONAL, jefe), 400, "DATOS_INVALIDOS")
        self.assertEqual(cuerpo["errors"]["sede"], ["Primero registra una sede en Sedes."])
        principal = self.sede("PikaFit Miraflores", principal=True)
        cuerpo = self.assertError(self.post(URL_PERSONAL, jefe), 400, "DATOS_INVALIDOS")
        self.assertEqual(cuerpo["errors"]["sede"], ["Elige la sede de este jefe."])

        # Varios jefes en la misma sede, también en la principal: atienden a la vez
        primero = self.post(URL_PERSONAL, {**jefe, "sede": principal.identificador})
        segundo = self.post(URL_PERSONAL, {**jefe, "sede": principal.identificador, "dni": "45678913",
                                           "correo": "otro.jefe@pikafit.pe"})
        self.assertEqual((primero.status_code, segundo.status_code), (201, 201), segundo.content)
        self.assertEqual({primero.json()["cargo"], segundo.json()["cargo"]}, {"jefe_sede"})
        self.assertEqual(segundo.json()["sede"]["identificador"], principal.identificador)

    def test_la_gerencia_no_tiene_clinica(self):
        clinica = self.clinica()
        cuerpo = self.assertError(self.post(URL_PERSONAL, {**NUEVO, "clinica": clinica.identificador}),
                                  400, "DATOS_INVALIDOS")
        self.assertIn("clinica", cuerpo["errors"])


class EdicionPersonalApiTests(PruebaPersonalApi):
    def test_cambia_los_datos_pero_no_el_correo(self):
        otro = self.otro_administrador()
        respuesta = self.patch(url(otro), {"apellidos": "Ramírez Soto", "correo": "nuevo@pikafit.pe"})

        self.assertEqual(respuesta.status_code, 200, respuesta.content)
        self.assertEqual(respuesta.json()["apellidos"], "Ramírez Soto")
        self.assertEqual(respuesta.json()["correo"], "otro.admin@pikafit.pe")
        cambio = self.eventos(TipoEvento.CAMBIO_DATOS_PERSONAL)[0]
        self.assertEqual((cambio.valor_anterior, cambio.valor_nuevo), ("apellidos: Ramírez", "apellidos: Ramírez Soto"))

    def test_el_cambio_de_cargo_rige_desde_la_siguiente_peticion(self):
        """CA-005: sin volver a iniciar sesión, el token que ya tenía deja de servir para lo del gimnasio."""
        otro = self.otro_administrador()
        token_otro = self.entrar(otro)
        self.assertEqual(self.get("/api/v1/parametros").status_code, 200)

        self.entrar(self.cuenta)
        clinica = self.clinica()
        respuesta = self.patch(url(otro), {"cargo": Cargo.JEFE_CLINICA, "clinica": clinica.identificador})
        self.assertEqual(respuesta.status_code, 200, respuesta.content)
        self.assertEqual((respuesta.json()["clinica"]["nombre"], respuesta.json()["cargo"]),
                         ("Clínica Vida", "jefe_clinica"))
        asignacion = self.eventos(TipoEvento.ASIGNACION_CLINICA)[0]
        self.assertEqual((asignacion.valor_anterior, asignacion.valor_nuevo), ("", "Clínica Vida"))

        self.autenticar(token_otro)
        self.assertError(self.get("/api/v1/parametros"), 403, "SIN_PERMISO")
        cargo = self.eventos(TipoEvento.CAMBIO_ROL)[0]
        self.assertEqual((cargo.valor_anterior, cargo.valor_nuevo), ("Gerente general", "Jefe de clínica"))

    def test_cambia_la_clinica_de_un_jefe_de_clinica_sin_repetir_el_cargo(self):
        jefe = datos.guardar(datos.administrador_clinica(dni="66778899"))
        otra = self.clinica("Clínica Norte")
        respuesta = self.patch(url(jefe), {"clinica": otra.identificador})
        self.assertEqual(respuesta.status_code, 200, respuesta.content)
        self.assertEqual(respuesta.json()["clinica"]["nombre"], "Clínica Norte")
        self.assertFalse(self.eventos(TipoEvento.CAMBIO_ROL))

    def test_nadie_cambia_su_propio_cargo(self):
        clinica = self.clinica()
        respuesta = self.patch(url(self.cuenta), {"cargo": Cargo.JEFE_CLINICA, "clinica": clinica.identificador})
        self.assertError(respuesta, 409, "OPERACION_NO_PERMITIDA")
        self.assertFalse(RegistroBitacora.objects.exists())

    def test_sin_cambios_no_registra_nada(self):
        otro = self.otro_administrador()
        self.assertEqual(self.patch(url(otro), {"nombres": "Carlos"}).status_code, 200)
        self.assertFalse(RegistroBitacora.objects.exists())

    def test_cuenta_inexistente_responde_404(self):
        self.assertError(self.patch(f"{URL_PERSONAL}/nadie-0000000000zzzzz", {"nombres": "Ana"}), 404, "NO_ENCONTRADO")


class EstadoPersonalApiTests(PruebaPersonalApi):
    def test_desactivar_cierra_su_sesion_y_conserva_la_cuenta(self):
        otro = self.otro_administrador()
        token_otro = self.entrar(otro)
        self.entrar(self.cuenta)

        respuesta = self.patch(url(otro, "/estado"), {"activo": False})

        self.assertEqual(respuesta.json()["estado"], "inactivo")
        self.autenticar(token_otro)
        self.assertEqual(self.get(datos.URL_SESION).status_code, 401)
        self.assertError(self.iniciar_sesion(otro.correo, datos.CONTRASENA_VALIDA), 403, "CUENTA_INACTIVA")
        self.assertTrue(Administrador.objects.filter(pk=otro.pk).exists())
        self.assertEqual(len(self.eventos(TipoEvento.DESACTIVACION_CUENTA)), 1)

    def test_reactivar_devuelve_el_acceso(self):
        otro = self.otro_administrador(activo=False)
        self.assertEqual(self.patch(url(otro, "/estado"), {"activo": True}).json()["estado"], "activo")
        self.assertEqual(self.iniciar_sesion(otro.correo, datos.CONTRASENA_VALIDA).status_code, 200)
        self.assertEqual(len(self.eventos(TipoEvento.REACTIVACION_CUENTA)), 1)

    def test_nadie_se_desactiva_a_si_mismo(self):
        self.assertError(self.patch(url(self.cuenta, "/estado"), {"activo": False}), 409, "OPERACION_NO_PERMITIDA")
        self.assertTrue(Administrador.objects.get(pk=self.cuenta.pk).activo)


class EliminacionPersonalApiTests(PruebaPersonalApi):
    def test_eliminar_la_quita_de_la_lista_y_le_impide_entrar(self):
        otro = self.otro_administrador()
        token_otro = self.entrar(otro)
        self.entrar(self.cuenta)

        self.assertEqual(self.cliente.delete(url(otro)).status_code, 204)

        self.assertNotIn(otro.correo, [p["correo"] for p in self.get(URL_PERSONAL).json()])
        self.autenticar(token_otro)
        self.assertEqual(self.get(datos.URL_SESION).status_code, 401)
        self.assertError(self.iniciar_sesion(otro.correo, datos.CONTRASENA_VALIDA), 401, "CREDENCIALES_INVALIDAS")

    def test_el_historial_se_conserva_con_el_correo_y_el_dni_originales(self):
        otro = self.otro_administrador()
        self.cliente.delete(url(otro))

        guardada = Administrador.objects.get(pk=otro.pk)  # el documento no se borra
        self.assertTrue(guardada.eliminado)
        self.assertFalse(guardada.activo)
        evento = self.eventos(TipoEvento.ELIMINACION_CUENTA)[0]
        self.assertEqual(evento.realizado_por, self.cuenta.codigo)
        self.assertEqual(evento.valor_anterior, "correo: otro.admin@pikafit.pe; dni: 11223344")

    def test_el_correo_y_el_dni_quedan_libres_para_registrarla_de_nuevo(self):
        otro = self.otro_administrador()
        self.cliente.delete(url(otro))

        respuesta = self.post(URL_PERSONAL, {**NUEVO, **self.jefe_de_la_principal(), "correo": otro.correo,
                                             "dni": otro.dni})

        self.assertEqual(respuesta.status_code, 201, respuesta.content)

    def test_una_cuenta_eliminada_ya_no_se_puede_editar(self):
        otro = self.otro_administrador()
        self.cliente.delete(url(otro))
        self.assertError(self.patch(url(otro), {"nombres": "Ana"}), 404, "NO_ENCONTRADO")

    def test_nadie_se_elimina_a_si_mismo(self):
        self.assertError(self.cliente.delete(url(self.cuenta)), 409, "OPERACION_NO_PERMITIDA")
        self.assertFalse(Administrador.objects.get(pk=self.cuenta.pk).eliminado)


class ReenvioActivacionApiTests(PruebaPersonalApi):
    def test_reenvia_a_una_cuenta_pendiente_con_espera_minima(self):
        self.post(URL_PERSONAL, {**NUEVO, **self.jefe_de_la_principal()})
        cuenta = Administrador.objects.get(correo="laura.martinez@pikafit.pe")

        self.assertError(self.post(url(cuenta, "/codigo-activacion")), 429, "DEMASIADAS_SOLICITUDES")
        with mock.patch("cuenta.aplicacion.services.REENVIO_SEGUNDOS", 0):
            respuesta = self.post(url(cuenta, "/codigo-activacion"))
        self.assertEqual(respuesta.status_code, 202, respuesta.content)
        self.assertEqual(len(self.correos_enviados()), 2)
        self.assertEqual(len(self.eventos(TipoEvento.REENVIO_ACTIVACION)), 1)

    def test_una_cuenta_ya_activada_no_recibe_codigo(self):
        otro = self.otro_administrador()
        self.assertError(self.post(url(otro, "/codigo-activacion")), 409, "OPERACION_NO_PERMITIDA")

