"""Pruebas de los eventos de seguridad: se guardan sin datos sensibles y un fallo de la base no corta la petición."""
from datetime import datetime, timezone
from unittest import mock

from django.db import DatabaseError, connection
from django.test import TestCase
from pymongo.errors import WriteError

from bitacora.aplicacion.seguridad import registrar_evento
from bitacora.persistencia.models import BitacoraInalterable, EventoSeguridad, TipoEventoSeguridad


class EventosSeguridadTests(TestCase):
    def test_guarda_el_evento_del_panel(self):
        registrar_evento(TipoEventoSeguridad.BLOQUEO_CORREO_IP, "203.0.113.5", correo="ad***@pikafit.pe")
        evento = EventoSeguridad.objects.get()
        self.assertEqual((evento.origen, evento.tipo, evento.ip), ("panel", "bloqueo_correo_ip", "203.0.113.5"))
        self.assertEqual((evento.correo, evento.zona), ("ad***@pikafit.pe", ""))

    def test_no_se_puede_editar_ni_borrar(self):
        registrar_evento(TipoEventoSeguridad.LIMITE_SOLICITUDES, "203.0.113.5", zona="inicio_sesion")
        evento = EventoSeguridad.objects.get()
        with self.assertRaises(BitacoraInalterable):
            evento.save()
        with self.assertRaises(BitacoraInalterable):
            evento.delete()

    def test_si_la_base_falla_solo_queda_en_el_log(self):
        with mock.patch.object(EventoSeguridad.objects, "create", side_effect=DatabaseError("sin conexión")), \
                self.assertLogs("cuenta.seguridad", level="ERROR"):
            registrar_evento(TipoEventoSeguridad.BLOQUEO_CORREO, "203.0.113.5")  # no lanza

    def test_la_base_rechaza_el_correo_completo(self):
        """Contrato en la base (vale también para la app del socio): el correo solo se guarda enmascarado."""
        documento = {"fecha": datetime.now(timezone.utc), "origen": "app", "tipo": "bloqueo_correo_ip",
                     "ip": "203.0.113.5", "correo": "admin.gimnasio@pikafit.pe"}
        with self.assertRaises(WriteError):
            connection.database["eventos_seguridad"].insert_one(documento)
        connection.database["eventos_seguridad"].insert_one({**documento, "correo": "ad***@pikafit.pe"})
