"""Modelos del módulo cuenta: cuentas del personal, códigos (recuperación y activación) e intentos fallidos de inicio de sesión."""
from django.contrib.auth.base_user import AbstractBaseUser
from django.core.exceptions import ValidationError
from django.db import models
from django.utils import timezone
from django_mongodb_backend.fields import ObjectIdField

from core.identificadores import primera_palabra, slugificar
from core.models import ConIdentificadorPublico

from cuenta.persistencia.managers import AdministradorManager
from cuenta.dominio.roles import ROLES_CLINICA, Rol


class Administrador(AbstractBaseUser, ConIdentificadorPublico):
    """Cuenta del personal del gimnasio o de una clínica afiliada. Colección: administradores."""

    correo = models.EmailField(unique=True)
    nombres = models.CharField(max_length=80)
    apellidos = models.CharField(max_length=80)
    # Obligatorio al registrar personal desde el panel (HU-007); vacío en las cuentas creadas antes por comando.
    # Su unicidad la revisa personal.services: un índice único de MongoDB chocaría entre las cuentas sin DNI.
    dni = models.CharField(max_length=8, blank=True, default="")
    rol = models.CharField(max_length=30, choices=Rol.choices)
    # Referencia a "clinicas". Su existencia la valida el módulo clinica.
    clinica_id = ObjectIdField(null=True, blank=True)
    # Solo el personal del gimnasio. El gerente general es uno solo (lo revisa personal.services) y no guarda sede: la
    # suya es la principal vigente. Los jefes de sede tienen la suya, que define su alcance (ver cuenta.alcance).
    gerente_general = models.BooleanField(default=False)
    sede_id = ObjectIdField(null=True, blank=True)
    activo = models.BooleanField(default=True)
    # Eliminada desde el panel (HU-007): ya no se lista ni puede entrar, pero el documento y su historial se conservan.
    # Al eliminarla se liberan su correo y su DNI para poder registrar de nuevo a la persona (ver personal.services).
    eliminado = models.BooleanField(default=False)
    fecha_eliminacion = models.DateTimeField(null=True, blank=True)
    # Se incrementa al cerrar sesión o cambiar la contraseña: invalida todos los JWT emitidos antes.
    version_sesion = models.PositiveIntegerField(default=0)
    es_superusuario = models.BooleanField(default=False)
    fecha_creacion = models.DateTimeField(default=timezone.now)

    # Campos heredados de AbstractBaseUser, renombrados en la base para mantener el español
    password = models.CharField("contraseña", max_length=128, db_column="contrasena_hash")
    last_login = models.DateTimeField("último acceso", null=True, blank=True, db_column="ultimo_acceso")

    objects: AdministradorManager = AdministradorManager()

    USERNAME_FIELD = "correo"
    EMAIL_FIELD = "correo"
    REQUIRED_FIELDS = ["nombres", "apellidos"]

    class Meta:
        db_table = "administradores"
        indexes = [
            # Personal asignado a una sede
            models.Index(fields=["sede_id"], name="administrador_sede"),
        ]
        verbose_name = "administrador"
        verbose_name_plural = "administradores"

    def __str__(self):
        return f"{self.correo} ({self.rol})"

    @property
    def nombre_completo(self):
        return f"{self.nombres} {self.apellidos}".strip()

    @property
    def pendiente_activacion(self):
        """Creada desde el panel y aún sin contraseña: la persona todavía no usó su código de activación."""
        return not self.has_usable_password()

    @property
    def estado(self):
        """activo, inactivo o pendiente (de activación): lo que muestra la pantalla de Personal."""
        if not self.activo:
            return "inactivo"
        return "pendiente" if self.pendiente_activacion else "activo"

    # Identificador público: primer nombre y primer apellido (josé maría ñúñez pérez -> jose-nunez)
    def armar_slug(self):
        return slugificar(primera_palabra(self.nombres), primera_palabra(self.apellidos))

    # Compatibilidad con Django (auth, /admin interno y simplejwt)
    @property
    def is_active(self):
        return self.activo

    @property
    def is_staff(self):
        return self.es_superusuario

    @property
    def is_superuser(self):
        return self.es_superusuario

    def has_perm(self, perm, obj=None):
        return self.activo and self.es_superusuario

    def has_module_perms(self, app_label):
        return self.activo and self.es_superusuario

    # Validaciones del documento
    def clean(self):
        super().clean()
        self.correo = (self.correo or "").strip().lower()
        if self.rol in ROLES_CLINICA and not self.clinica_id:
            raise ValidationError({"clinica_id": "El rol seleccionado requiere una clínica asignada."})
        if self.rol == Rol.ADMINISTRADOR_GIMNASIO and self.clinica_id:
            raise ValidationError({"clinica_id": "El personal del gimnasio no puede estar asignado a una clínica."})
        if self.rol in ROLES_CLINICA and self.sede_id:
            raise ValidationError({"sede": "El personal de clínica no tiene sede del gimnasio."})
        if self.gerente_general and (self.rol != Rol.ADMINISTRADOR_GIMNASIO or self.sede_id):
            raise ValidationError({"sede": "El gerente general es del gimnasio y su sede es la principal."})


class CodigoRecuperacion(models.Model):
    """
    Código de 6 dígitos para restablecer la contraseña o activar una cuenta nueva. Colección: codigos_recuperacion.

    La activación usa el mismo código y los mismos pasos que la recuperación; solo cambia la vigencia (ACTIVACION_HORAS)
    y el texto del correo.

    Hay un solo documento por correo. También se crea para correos sin cuenta activa (con codigo_hash vacío)
    para que el límite de reenvío y la respuesta sean iguales exista o no la cuenta.
    """

    correo = models.EmailField(unique=True)
    # Hash del código (nunca el código en texto); vacío si el correo no pertenece a una cuenta activa
    codigo_hash = models.CharField(max_length=128, blank=True)
    intentos = models.PositiveSmallIntegerField(default=0)
    fecha_envio = models.DateTimeField()
    fecha_expiracion = models.DateTimeField()

    objects = models.Manager()

    class Meta:
        db_table = "codigos_recuperacion"
        verbose_name = "código de recuperación"
        verbose_name_plural = "códigos de recuperación"

    def __str__(self):
        return f"{self.correo} (vence {self.fecha_expiracion:%Y-%m-%d %H:%M})"


class IntentoInicioSesion(models.Model):
    """
    Intentos fallidos de inicio de sesión. Colección: intentos_inicio_sesion. Cada correo puede tener dos registros:

    - Correo + IP: tras BLOQUEO_INTENTOS fallos seguidos desde esa IP, ese correo no puede entrar desde ella durante
      BLOQUEO_MINUTOS. Quien prueba contraseñas desde su conexión no bloquea al dueño de la cuenta en la suya.
    - Correo en todas las IP (ip vacía): tope BLOQUEO_INTENTOS_CUENTA, para quien va cambiando de IP.

    Se registra también para correos sin cuenta: así el bloqueo se comporta igual exista o no la cuenta y no sirve
    para averiguar qué correos están registrados. Al iniciar sesión bien o cambiar la contraseña se borran.
    MongoDB borra solo los registros vencidos: índice TTL sobre "expira" (migración 0010).
    """

    TODAS_LAS_IP = ""

    correo = models.EmailField()
    ip = models.CharField(max_length=45, blank=True)  # IPv4 o IPv6; vacía = el tope en todas las IP
    fallidos = models.PositiveSmallIntegerField(default=0)
    fecha_ultimo_fallo = models.DateTimeField(null=True, blank=True)
    bloqueado_hasta = models.DateTimeField(null=True, blank=True)
    # Desde aquí el registro ya no cuenta para nada: el último fallo salió de la ventana y el bloqueo terminó
    expira = models.DateTimeField()

    objects = models.Manager()

    class Meta:
        db_table = "intentos_inicio_sesion"
        constraints = [models.UniqueConstraint(fields=["correo", "ip"], name="intento_correo_ip")]
        verbose_name = "intento de inicio de sesión"
        verbose_name_plural = "intentos de inicio de sesión"

    def __str__(self):
        desde = self.ip or "todas las IP"
        return f"{self.correo} desde {desde} ({self.fallidos} fallidos)"
