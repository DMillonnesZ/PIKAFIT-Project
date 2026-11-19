"""Rutas del módulo cuenta. Se montan en config/urls.py bajo /api/v1/auth/."""
from django.urls import path

from cuenta.api.views import (
    RecuperacionContrasenaView,
    RenovacionSesionView,
    RestablecimientoContrasenaView,
    SesionView,
    VerificacionCodigoView,
)

app_name = "cuenta"

urlpatterns = [
    # Sesión
    path("sesion", SesionView.as_view(), name="sesion"),
    path("sesion/renovacion", RenovacionSesionView.as_view(), name="renovacion-sesion"),
    # Recuperación de contraseña en tres pasos: código por correo, verificación y nueva contraseña
    path("contrasena/recuperacion", RecuperacionContrasenaView.as_view(), name="recuperacion-contrasena"),
    path("contrasena/verificacion", VerificacionCodigoView.as_view(), name="verificacion-codigo"),
    path("contrasena/restablecimiento", RestablecimientoContrasenaView.as_view(), name="restablecimiento-contrasena"),
]