"""
Bitácora de auditoría (RNF-10). Colección: bitacora.

Solo se agregan registros: el modelo impide editarlos y eliminarlos (CA-008.2). La usan los cambios de parámetros
(HU-060), del personal (HU-005 y HU-007), de sedes y clínicas (HU-010), de planes y socios (HU-057) y de
máquinas (HU-015).
La consulta con filtros es la HU-008.
"""
from django.db import models
from django.utils import timezone

from core.identificadores import LONGITUD_CODIGO


class TipoEvento(models.TextChoices):
    CAMBIO_PARAMETRO = "cambio_parametro", "Cambio de parámetro"
    # Personal (HU-005 y HU-007): en estos eventos "afectado" es el código público de la cuenta
    ALTA_PERSONAL = "alta_personal", "Alta de personal"
    CAMBIO_ROL = "cambio_rol", "Cambio de rol"
    CAMBIO_DATOS_PERSONAL = "cambio_datos_personal", "Cambio de datos del personal"
    DESACTIVACION_CUENTA = "desactivacion_cuenta", "Desactivación de cuenta"
    REACTIVACION_CUENTA = "reactivacion_cuenta", "Reactivación de cuenta"
    ELIMINACION_CUENTA = "eliminacion_cuenta", "Eliminación de cuenta"  # se quita de la lista; el historial queda
    ASIGNACION_SEDE = "asignacion_sede", "Asignación de sede"  # sede (alcance) de una cuenta del gimnasio
    ASIGNACION_CLINICA = "asignacion_clinica", "Asignación de clínica"  # clínica del personal de clínica
    # Sedes (HU-010): en estos eventos "afectado" es el código público de la sede
    ALTA_SEDE = "alta_sede", "Alta de sede"
    CAMBIO_DATOS_SEDE = "cambio_datos_sede", "Cambio de datos de sede"
    CAMBIO_FOTO_SEDE = "cambio_foto_sede", "Cambio de foto de sede"
    DESACTIVACION_SEDE = "desactivacion_sede", "Desactivación de sede"
    REACTIVACION_SEDE = "reactivacion_sede", "Reactivación de sede"
    CAMBIO_SEDE_PRINCIPAL = "cambio_sede_principal", "Cambio de sede principal"
    ELIMINACION_SEDE = "eliminacion_sede", "Eliminación de sede"
    # Clínicas afiliadas (HU-010): en estos eventos "afectado" es el código público de la clínica
    ALTA_CLINICA = "alta_clinica", "Alta de clínica"
    CAMBIO_DATOS_CLINICA = "cambio_datos_clinica", "Cambio de datos de clínica"
    CAMBIO_FOTO_CLINICA = "cambio_foto_clinica", "Cambio de foto de clínica"
    DESACTIVACION_CLINICA = "desactivacion_clinica", "Desactivación de clínica"
    REACTIVACION_CLINICA = "reactivacion_clinica", "Reactivación de clínica"
    ELIMINACION_CLINICA = "eliminacion_clinica", "Eliminación de clínica"
    # Planes (HU-057): en estos eventos "afectado" es el código público del plan
    ALTA_PLAN = "alta_plan", "Alta de plan"
    CAMBIO_DATOS_PLAN = "cambio_datos_plan", "Cambio de datos de plan"
    DESACTIVACION_PLAN = "desactivacion_plan", "Desactivación de plan"
    REACTIVACION_PLAN = "reactivacion_plan", "Reactivación de plan"
    ELIMINACION_PLAN = "eliminacion_plan", "Eliminación de plan"
    CAMBIO_FOTO_PLAN = "cambio_foto_plan", "Cambio de foto de plan"
    # Socios (HU-057): en estos eventos "afectado" es el código público del socio
    ALTA_SOCIO = "alta_socio", "Alta de socio"
    CAMBIO_DATOS_SOCIO = "cambio_datos_socio", "Cambio de datos de socio"
    RENOVACION_MEMBRESIA = "renovacion_membresia", "Renovación de membresía"
    DESACTIVACION_SOCIO = "desactivacion_socio", "Desactivación de socio"
    REACTIVACION_SOCIO = "reactivacion_socio", "Reactivación de socio"
    ENVIO_CODIGO_SOCIO = "envio_codigo_socio", "Envío de código de activación al socio"
    # Máquinas (HU-015 y HU-019): en estos eventos "afectado" es el código público de la máquina
    ALTA_MAQUINA = "alta_maquina", "Alta de máquina"
    CAMBIO_DATOS_MAQUINA = "cambio_datos_maquina", "Cambio de datos de máquina"
    CAMBIO_ESTADO_MAQUINA = "cambio_estado_maquina", "Cambio de estado de máquina"
    CAMBIO_FOTO_MAQUINA = "cambio_foto_maquina", "Cambio de foto de máquina"
    ELIMINACION_MAQUINA = "eliminacion_maquina", "Eliminación de máquina"
    # Catálogo de categorías y grupos musculares de máquinas: "afectado" es el código de la opción
    ALTA_OPCION_MAQUINA = "alta_opcion_maquina", "Alta de opción de máquina"
    CAMBIO_OPCION_MAQUINA = "cambio_opcion_maquina", "Cambio de opción de máquina"
    ELIMINACION_OPCION_MAQUINA = "eliminacion_opcion_maquina", "Eliminación de opción de máquina"
    # Catálogo de rutinas: "afectado" es el código de la rutina
    ALTA_RUTINA = "alta_rutina", "Alta de rutina"
    CAMBIO_RUTINA = "cambio_rutina", "Cambio de rutina"
    CAMBIO_MEDIO_RUTINA = "cambio_medio_rutina", "Cambio de GIF o video de rutina"
    DESTACADO_RUTINA = "destacado_rutina", "Cambio de rutina destacada"
    ELIMINACION_RUTINA = "eliminacion_rutina", "Eliminación de rutina"
    # Comunicados: "afectado" es el código del comunicado y "valor_anterior" su título
    ALTA_COMUNICADO = "alta_comunicado", "Alta de comunicado"
    CAMBIO_COMUNICADO = "cambio_comunicado", "Cambio de comunicado"
    PUBLICACION_COMUNICADO = "publicacion_comunicado", "Publicación de comunicado"
    ARCHIVO_COMUNICADO = "archivo_comunicado", "Archivo de comunicado"
    ELIMINACION_COMUNICADO = "eliminacion_comunicado", "Eliminación de comunicado"
    # Reportes: "afectado" es el código del reporte generado y "valor_nuevo" su nombre y formato
    DESCARGA_REPORTE = "descarga_reporte", "Descarga de reporte"
    REENVIO_ACTIVACION = "reenvio_activacion", "Reenvío del código de activación"
    ACTIVACION_CUENTA = "activacion_cuenta", "Activación de cuenta"  # la hace la propia persona con su código


class BitacoraInalterable(Exception):
    """Se intentó editar o eliminar un registro de la bitácora."""


class RegistroBitacora(models.Model):
    fecha = models.DateTimeField(default=timezone.now)
    tipo = models.CharField(max_length=40, choices=TipoEvento.choices)
    # Quién lo hizo: código público fijo y una copia del nombre de ese momento (aunque después cambie)
    realizado_por = models.CharField(max_length=LONGITUD_CODIGO)
    realizado_por_nombre = models.CharField(max_length=170)
    # Qué se afectó: la clave del parámetro o el código público de la cuenta del personal o de la sede
    afectado = models.CharField(max_length=100)
    valor_anterior = models.CharField(max_length=200, blank=True)
    valor_nuevo = models.CharField(max_length=200)
    id_solicitud = models.CharField(max_length=20, blank=True)  # enlaza el registro con el log de esa petición

    objects = models.Manager()

    class Meta:
        db_table = "bitacora"
        ordering = ["-fecha"]
        indexes = [
            # Actividad reciente y reportes por rango de fechas
            models.Index(fields=["-fecha"], name="bitacora_fecha"),
            # Historial de un registro (máquina, plan, clínica, comunicado…)
            models.Index(fields=["afectado", "-fecha"], name="bitacora_afectado_fecha"),
        ]
        verbose_name = "registro de bitácora"
        verbose_name_plural = "registros de bitácora"

    def __str__(self):
        return f"{self.fecha:%Y-%m-%d %H:%M} {self.tipo} {self.afectado}"

    def save(self, *args, **kwargs):
        if self.pk is not None:
            raise BitacoraInalterable("Los registros de la bitácora no se pueden editar.")
        super().save(*args, **kwargs)

    def delete(self, *args, **kwargs):
        raise BitacoraInalterable("Los registros de la bitácora no se pueden eliminar.")


# Eventos de seguridad (fuerza bruta) del panel y de la app del socio. Colección: eventos_seguridad.
class TipoEventoSeguridad(models.TextChoices):
    BLOQUEO_CORREO_IP = "bloqueo_correo_ip", "Correo bloqueado desde una IP"
    BLOQUEO_CORREO = "bloqueo_correo", "Correo bloqueado en todas las IP"
    LIMITE_SOLICITUDES = "limite_solicitudes", "Límite de solicitudes por IP superado"


class OrigenEvento(models.TextChoices):
    PANEL = "panel", "Panel de administración"
    APP = "app", "App del socio"


DIAS_EVENTOS_SEGURIDAD = 90  # MongoDB los borra solo pasado este tiempo (índice TTL sobre "fecha")


class EventoSeguridad(models.Model):
    """
    Lo escriben los dos backs (contrato en bitacora/persistencia/esquemas.py) para detectar ataques de fuerza bruta:
    bloqueos temporales de un correo y límites por IP superados (uno por IP y zona en cada ventana, no uno por
    petición). Nunca guarda contraseñas, códigos ni el correo completo. Solo se agregan registros.
    """

    fecha = models.DateTimeField(default=timezone.now)
    origen = models.CharField(max_length=10, choices=OrigenEvento.choices)
    tipo = models.CharField(max_length=30, choices=TipoEventoSeguridad.choices)
    ip = models.CharField(max_length=45)
    correo = models.CharField(max_length=254, blank=True)  # enmascarado: ad***@pikafit.pe
    # Endpoint limitado: inicio_sesion, verificacion, recuperacion o renovacion (solo en limite_solicitudes)
    zona = models.CharField(max_length=30, blank=True)
    id_solicitud = models.CharField(max_length=20, blank=True)  # enlaza el evento con el log de esa petición

    objects = models.Manager()

    class Meta:
        db_table = "eventos_seguridad"
        ordering = ["-fecha"]
        verbose_name = "evento de seguridad"
        verbose_name_plural = "eventos de seguridad"

    def __str__(self):
        return f"{self.fecha:%Y-%m-%d %H:%M} {self.origen} {self.tipo} {self.ip}"

    def save(self, *args, **kwargs):
        if self.pk is not None:
            raise BitacoraInalterable("Los eventos de seguridad no se pueden editar.")
        super().save(*args, **kwargs)

    def delete(self, *args, **kwargs):
        raise BitacoraInalterable("Los eventos de seguridad no se pueden eliminar.")
