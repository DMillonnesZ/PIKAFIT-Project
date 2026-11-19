"""
Alcance del administrador del gimnasio (HU-006 y HU-010).

General: su sede es la principal o aún no tiene sede (las cuentas anteriores a las sedes). Ve y gestiona todo.
De sede: su sede es otra. Solo ve lo de su sede y no entra a Sedes (gestión), Personal, Clínicas ni Configuración.
El alcance se calcula en cada petición con los datos de la base: cambiar la sede principal o la sede de una cuenta
rige de inmediato, sin volver a iniciar sesión.
"""
from cuenta.dominio.roles import Rol


def sede_principal():
    """La sede principal vigente (o None si todavía no hay sedes)."""
    from sedes.persistencia.models import Sede  # import tardío: sedes también usa cuenta

    return Sede.objects.filter(principal=True, eliminada=False).first()


def es_general(cuenta, principal=None) -> bool:
    """True si la cuenta es un administrador del gimnasio con acceso a todo el panel."""
    if cuenta is None or getattr(cuenta, "rol", None) != Rol.ADMINISTRADOR_GIMNASIO:
        return False
    if cuenta.sede_id is None:
        return True
    principal = principal if principal is not None else sede_principal()
    return principal is not None and principal.pk == cuenta.sede_id


def organizacion_de(cuenta) -> dict:
    """Clínica o sede de la cuenta y su alcance; el front arma el menú con esto."""
    if cuenta.clinica_id:
        from clinicas.aplicacion.services import resumen_de  # import tardío: clinicas también usa cuenta

        return {"tipo": "clinica", "clinica_id": str(cuenta.clinica_id), "clinica": resumen_de(cuenta.clinica_id)}
    # Gimnasio: alcance general (sede principal o sin sede) o de una sede
    principal = sede_principal()
    sede = None
    if cuenta.sede_id:
        from sedes.persistencia.models import Sede  # import tardío: sedes también usa cuenta

        encontrada = Sede.objects.filter(pk=cuenta.sede_id, eliminada=False).first()
        if encontrada:
            sede = {"identificador": encontrada.identificador, "nombre": encontrada.nombre,
                    "principal": encontrada.principal}
    return {
        "tipo": "gimnasio",
        "clinica_id": None,
        "alcance": "general" if es_general(cuenta, principal) else "sede",
        "sede": sede,
    }
