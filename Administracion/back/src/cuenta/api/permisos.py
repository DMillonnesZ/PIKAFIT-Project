"""
Permisos por cargo del personal (HU-006). Cada vista usa una de estas clases; ninguna arma sus permisos a mano.

  Gimnasio:  EsPersonalGimnasio (gerencia general y jefes de sede; cada servicio filtra por su sede)
             EsGerenciaGeneral (solo la gerencia general, la de la sede principal)
             LecturaGimnasioEscrituraGerencia (todo el gimnasio consulta; solo la gerencia modifica)
  Clínica:   EsPersonalClinica (jefe y recepcionistas, solo lo de su clínica)
             EsJefeClinica (solo el jefe de la clínica)
             LecturaClinicaEscrituraJefe (todo el personal de la clínica consulta; solo su jefe modifica)

Se combinan con IsAuthenticated en permission_classes: sin sesión la API responde 401 y con sesión pero sin el
cargo necesario, 403. El rol se lee de la cuenta cargada desde la base en cada petición (no del token), así que un
cambio de cargo o una desactivación se aplica de inmediato.
"""
import logging

from rest_framework.permissions import SAFE_METHODS, BasePermission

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


class _LecturaYEscritura(BasePermission):
    """Base: un permiso para consultar (GET, HEAD, OPTIONS) y otro para registrar, modificar o eliminar."""

    lectura: type[BasePermission]
    escritura: type[BasePermission]

    def has_permission(self, request, view) -> bool:
        permiso = self.lectura() if request.method in SAFE_METHODS else self.escritura()
        return permiso.has_permission(request, view)


# Gimnasio
class EsPersonalGimnasio(TieneRol):
    """Cualquier cuenta del gimnasio, gerencia general o jefe de sede (cada servicio filtra por su sede)."""

    roles_permitidos = frozenset({Rol.ADMINISTRADOR_GIMNASIO})


class EsGerenciaGeneral(EsPersonalGimnasio):
    """Solo la gerencia general (sede principal): parámetros, personal, gestión de sedes, clínicas y planes."""

    message = "Esta acción es solo para la gerencia general del gimnasio."

    def has_permission(self, request, view) -> bool:
        if not super().has_permission(request, view):
            return False
        if es_general(request.user):
            return True
        seguridad.warning(
            "Acceso denegado: la cuenta %s (jefe de sede) intentó %s %s",
            request.user.codigo, request.method, request.path,
        )
        return False


class LecturaGimnasioEscrituraGerencia(_LecturaYEscritura):
    """Toda cuenta del gimnasio consulta; solo la gerencia general registra, modifica o elimina."""

    lectura = EsPersonalGimnasio
    escritura = EsGerenciaGeneral


# Clínica
class EsPersonalClinica(TieneRol):
    """Jefe o recepcionista de una clínica afiliada: solo ve y atiende lo de su clínica (clinica_id)."""

    roles_permitidos = frozenset(ROLES_CLINICA)
    message = "Esta sección es solo para el personal de la clínica."

    def has_permission(self, request, view) -> bool:
        return super().has_permission(request, view) and request.user.clinica_id is not None


class EsJefeClinica(EsPersonalClinica):
    """Solo el jefe de la clínica: sus recepcionistas, los datos de su clínica y el historial completo."""

    roles_permitidos = frozenset({Rol.ADMINISTRADOR_CLINICA})
    message = "Esta sección es solo para el jefe de la clínica."


class LecturaClinicaEscrituraJefe(_LecturaYEscritura):
    """Todo el personal de la clínica consulta; solo su jefe modifica."""

    lectura = EsPersonalClinica
    escritura = EsJefeClinica
