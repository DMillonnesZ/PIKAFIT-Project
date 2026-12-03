"""
Socios y sus membresías (HU-057). Colecciones: socios y membresias.

Contrato con el back del socio (Spring Boot, HU-002 y HU-003): solo Django escribe en estas colecciones; Spring Boot
las lee. El socio entra (web y app) con "correo" y su contraseña si "activo" es true, y puede usar las
funciones restringidas mientras la fecha de hoy esté entre "fecha_inicio" y "fecha_fin" (membresía actual). Al vencer,
la cuenta sigue activa y solo se restringen funciones (HU-003).
"""
from django.db import models
from django.utils import timezone
from django_mongodb_backend.fields import ObjectIdField

from core.identificadores import LONGITUD_CODIGO, primera_palabra, slugificar
from core.models import ConIdentificadorPublico
from planes.dominio import textos


class Socio(ConIdentificadorPublico):
    nombres = models.CharField(max_length=80)
    apellidos = models.CharField(max_length=80)
    dni = models.CharField(max_length=8, unique=True)
    correo = models.EmailField(unique=True)  # con el que activa su cuenta e inicia sesión en la web y la app (HU-002)
    telefono = models.CharField(max_length=15, blank=True, default="")
    sede_id = ObjectIdField()  # referencia a "sedes": la sede en la que se inscribió
    activo = models.BooleanField(default=True)  # desactivado: no puede iniciar sesión (web ni app)
    # Membresía actual (copia de la última de "membresias"): la lee Spring Boot en cada solicitud restringida
    plan_id = ObjectIdField()
    plan_nombre = models.CharField(max_length=60)
    fecha_inicio = models.DateField()
    fecha_fin = models.DateField()
    fecha_creacion = models.DateTimeField(default=timezone.now)  # fecha de alta
    fecha_actualizacion = models.DateTimeField(default=timezone.now)
    # Última vez que el lector de una sede leyó su pase (copia de la más reciente de "asistencias")
    ultima_asistencia = models.DateTimeField(null=True, blank=True)

    objects = models.Manager()

    class Meta:
        db_table = "socios"
        indexes = [
            # Lista de socios (toda la red o una sede), los más recientes primero
            models.Index(fields=["sede_id", "-fecha_creacion"], name="socio_sede_recientes"),
            models.Index(fields=["-fecha_creacion"], name="socio_recientes"),
            # Por vencer y vencidos (panel, reportes y avisos)
            models.Index(fields=["fecha_fin"], name="socio_vencimiento"),
        ]
        verbose_name = "socio"
        verbose_name_plural = "socios"

    def __str__(self):
        return self.nombre_completo

    @property
    def nombre_completo(self) -> str:
        return f"{self.nombres} {self.apellidos}"

    def armar_slug(self):
        return slugificar(primera_palabra(self.nombres), primera_palabra(self.apellidos))


class TipoMembresia(models.TextChoices):
    ALTA = "alta", "Alta"
    RENOVACION = "renovacion", "Renovación"


class Membresia(models.Model):
    """
    Cada plan vendido a un socio: el historial de sus membresías y la base de los ingresos.
    Guarda una copia del plan (nombre, duración y precio) y de quién la registró: no cambia aunque cambien después.
    """

    socio_id = ObjectIdField()
    sede_id = ObjectIdField()  # sede del socio al registrarla (los ingresos se cuentan por sede)
    plan_id = ObjectIdField()
    plan_nombre = models.CharField(max_length=60)
    duracion = models.PositiveSmallIntegerField()
    unidad_duracion = models.CharField(max_length=5, default=textos.MESES)  # "dias" o "meses"
    precio = models.DecimalField(max_digits=8, decimal_places=2)
    fecha_inicio = models.DateField()
    fecha_fin = models.DateField()
    tipo = models.CharField(max_length=12, choices=TipoMembresia.choices)
    registrada_por = models.CharField(max_length=LONGITUD_CODIGO)
    registrada_por_nombre = models.CharField(max_length=170)
    fecha_registro = models.DateTimeField(default=timezone.now)

    objects = models.Manager()

    class Meta:
        db_table = "membresias"
        ordering = ["-fecha_inicio"]
        indexes = [
            # Historial de membresías del socio (panel y app)
            models.Index(fields=["socio_id", "-fecha_inicio"], name="membresia_socio_historial"),
            # Ingresos y renovaciones por sede (estadísticas y reportes)
            models.Index(fields=["sede_id", "-fecha_registro"], name="membresia_sede_registro"),
        ]
        verbose_name = "membresía"
        verbose_name_plural = "membresías"

    def __str__(self):
        return f"{self.plan_nombre} {self.fecha_inicio:%d/%m/%Y} – {self.fecha_fin:%d/%m/%Y}"

    @property
    def precio_texto(self) -> str:
        return textos.soles(self.precio)

    @property
    def duracion_texto(self) -> str:
        return textos.duracion(self.duracion, self.unidad_duracion)



class MotivoSolicitud(models.TextChoices):
    ALTA = "alta", "Alta del socio"
    REENVIO = "reenvio", "Reenvío desde el panel"


class SolicitudCodigoSocio(models.Model):
    """
    Pedido para que el back de Usuario (Spring Boot) envíe al socio el código de activación de su cuenta en la
    app. Se crea al registrar al socio y con "Reenviar código". Contrato entre los dos backs: el panel crea el
    documento; Spring escribe solo procesando_desde, atendida_en y resultado (enviado, ya_activa,
    socio_no_disponible). Colección: solicitudes_codigo_socio.
    """

    socio_id = ObjectIdField()
    motivo = models.CharField(max_length=10, choices=MotivoSolicitud.choices)
    solicitada_por = models.CharField(max_length=LONGITUD_CODIGO)  # código público del administrador
    fecha_solicitud = models.DateTimeField(default=timezone.now)
    procesando_desde = models.DateTimeField(null=True, blank=True)
    atendida_en = models.DateTimeField(null=True, blank=True)
    resultado = models.CharField(max_length=30, blank=True, default="")

    objects = models.Manager()

    class Meta:
        db_table = "solicitudes_codigo_socio"
        indexes = [models.Index(fields=["socio_id", "atendida_en"], name="solicitud_socio_pendiente")]

    def __str__(self):
        return f"{self.get_motivo_display()} · {self.socio_id}"
