"""
Alcance del personal del gimnasio (HU-006 y HU-010).

Gerente general: uno solo, marcado en su cuenta (gerente_general). Su sede es la principal vigente, así que no se
guarda: si se marca otra sede como principal, pasa a ser la suya. Ve y gestiona todo.
Jefe de sede: cualquier otra cuenta del gimnasio. Tiene una sede (puede ser la principal; varios jefes atienden a la
vez en el mismo local) y solo ve lo de esa sede; Personal y Clínicas los consulta sin modificarlos, y no entra a la
gestión de Sedes ni a Configuración.
El alcance se calcula en cada petición con los datos de la base: un cambio de cargo o de sede rige de inmediato, sin
volver a iniciar sesión.
"""
from cuenta.dominio.roles import Cargo, Rol


def sede_principal():
    """La sede principal vigente (o None si todavía no hay sedes)."""
    from sedes.persistencia.models import Sede  # import tardío: sedes también usa cuenta

    return Sede.objects.filter(principal=True, eliminada=False).first()


def es_general(cuenta) -> bool:
    """True si la cuenta es la del gerente general (acceso a todo el panel)."""
    return (cuenta is not None and getattr(cuenta, "rol", None) == Rol.ADMINISTRADOR_GIMNASIO
            and bool(getattr(cuenta, "gerente_general", False)))


def cargo_de(cuenta) -> Cargo:
    """Cargo visible de la cuenta."""
    if cuenta.rol == Rol.ADMINISTRADOR_CLINICA:
        return Cargo.JEFE_CLINICA
    if cuenta.rol == Rol.RECEPCIONISTA_CLINICA:
        return Cargo.RECEPCIONISTA
    return Cargo.GERENTE_GENERAL if es_general(cuenta) else Cargo.JEFE_SEDE


def organizacion_de(cuenta) -> dict:
    """Clínica o sede de la cuenta y su alcance; el front arma el menú con esto."""
    if cuenta.clinica_id:
        from clinicas.aplicacion.services import resumen_de  # import tardío: clinicas también usa cuenta

        return {"tipo": "clinica", "clinica_id": str(cuenta.clinica_id), "clinica": resumen_de(cuenta.clinica_id)}
    # Gimnasio: el gerente general (su sede es la principal) o un jefe de sede
    general = es_general(cuenta)
    if general:
        encontrada = sede_principal()
    elif cuenta.sede_id:
        from sedes.persistencia.models import Sede  # import tardío: sedes también usa cuenta

        encontrada = Sede.objects.filter(pk=cuenta.sede_id, eliminada=False).first()
    else:
        encontrada = None
    sede = None
    if encontrada:
        sede = {"identificador": encontrada.identificador, "nombre": encontrada.nombre,
                "principal": encontrada.principal}
    return {
        "tipo": "gimnasio",
        "clinica_id": None,
        "alcance": "general" if general else "sede",
        "sede": sede,
    }
