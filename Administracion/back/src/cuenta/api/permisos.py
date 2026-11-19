"""
Permisos por rol del personal (HU-006).

Se combinan con IsAuthenticated en permission_classes: sin sesión la API responde 401 y con sesión pero sin el
rol necesario, 403. El rol se lee de la cuenta cargada desde la base en cada petición (no del token), así que un
cambio de rol o una desactivación se aplica de inmediato.
"""
import logging

from rest_framework.permissions import BasePermission

from cuenta.aplicacion.alcance import es_general
from cuenta.dominio.roles import ROLES_CLINICA, Rol

# Los accesos denegados quedan en el log de seguridad: solo código de cuenta, rol, método y ruta
seguridad = logging.getLogger("cuenta.seguridad")


class TieneRol(BasePermission):
    """Base: deja pasar la petición solo si el rol de la cuenta está en roles_permitidos."""

    roles_permitidos: frozenset[str] = frozenset()
    message = "No tienes permisos para realizar esta acción."

    def has_permission(self, request, view) -> bool:
        cuenta = request.user
        if cuenta is None or not cuenta.is_authenticated:
            return False  # la autenticación ya respondió 401; esto solo protege si se usa sin IsAuthenticated
        if cuenta.rol in self.roles_permitidos:
            return True
        seguridad.warning(
            "Acceso denegado: la cuenta %s (rol %s) intentó %s %s",
            cuenta.codigo, cuenta.rol, request.method, request.path,
        )
        return False


class EsAdministradorGimnasio(TieneRol):
    """Cualquier administrador del gimnasio, general o de sede (cada servicio filtra por su sede)."""

    roles_permitidos = frozenset({Rol.ADMINISTRADOR_GIMNASIO})


class EsAdministradorGeneral(EsAdministradorGimnasio):
    """Solo la administración general (sede principal): parámetros, personal, gestión de sedes y clínicas."""

    message = "Esta sección es solo para la administración general del gimnasio."

    def has_permission(self, request, view) -> bool:
        if not super().has_permission(request, view):
            return False
        if es_general(request.user):
            return True
        seguridad.warning(
            "Acceso denegado: la cuenta %s (administrador de sede) intentó %s %s",
            request.user.codigo, request.method, request.path,
        )
        return False


class EsPersonalClinica(TieneRol):
    """Administrador o recepcionista de una clínica afiliada: solo ve y atiende lo de su clínica (clinica_id)."""

    roles_permitidos = frozenset(ROLES_CLINICA)
    message = "Esta sección es solo para el personal de la clínica."

    def has_permission(self, request, view) -> bool:
        return super().has_permission(request, view) and request.user.clinica_id is not None


class EsAdministradorClinica(EsPersonalClinica):
    """Solo el administrador de la clínica: sus recepcionistas, los datos de su clínica y el historial completo."""

    roles_permitidos = frozenset({Rol.ADMINISTRADOR_CLINICA})
    message = "Esta sección es solo para el administrador de la clínica."
