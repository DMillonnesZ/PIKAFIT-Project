"""Pruebas de la bitácora: registrar guarda el evento y los registros no se pueden editar ni eliminar."""
from django.test import TestCase

from bitacora.aplicacion import services
from bitacora.persistencia.models import BitacoraInalterable, RegistroBitacora, TipoEvento
from cuenta.tests import datos as datos_cuenta


class RegistrarTests(TestCase):
    def setUp(self):
        self.cuenta = datos_cuenta.guardar(datos_cuenta.administrador())

    def registrar(self):
        return services.registrar(TipoEvento.CAMBIO_PARAMETRO, self.cuenta, "intentos_inicio_sesion", 5, 4)

    def test_guarda_quien_que_y_los_valores(self):
        registro = RegistroBitacora.objects.get(pk=self.registrar().pk)
        self.assertEqual(registro.tipo, TipoEvento.CAMBIO_PARAMETRO)
        self.assertEqual(registro.realizado_por, self.cuenta.codigo)
        self.assertEqual(registro.realizado_por_nombre, self.cuenta.nombre_completo)
        self.assertEqual(registro.afectado, "intentos_inicio_sesion")
        self.assertEqual((registro.valor_anterior, registro.valor_nuevo), ("5", "4"))
        self.assertEqual(registro.id_solicitud, "")  # fuera de una petición no hay id

    def test_un_registro_no_se_puede_editar(self):
        registro = self.registrar()
        registro.valor_nuevo = "10"
        with self.assertRaises(BitacoraInalterable):
            registro.save()
        self.assertEqual(RegistroBitacora.objects.get(pk=registro.pk).valor_nuevo, "4")

    def test_un_registro_no_se_puede_eliminar(self):
        registro = self.registrar()
        with self.assertRaises(BitacoraInalterable):
            registro.delete()
        self.assertTrue(RegistroBitacora.objects.filter(pk=registro.pk).exists())
