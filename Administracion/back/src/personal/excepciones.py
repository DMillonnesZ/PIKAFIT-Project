"""Errores de dominio del módulo personal. El formato de respuesta lo arma core.excepciones."""
from core.excepciones import ConflictoException, NegocioException


class DatoDuplicado(ConflictoException):
    """El correo o el DNI ya pertenecen a otra cuenta: el mensaje va bajo el campo repetido."""

    codigo = "DATO_DUPLICADO"
    mensaje = "Ya existe una cuenta con ese dato. Revisa los campos indicados."

    def __init__(self, campo, mensaje_campo):
        super().__init__(errores={campo: [mensaje_campo]})


class OperacionNoPermitida(NegocioException):
    """La acción es válida en general pero no sobre esta cuenta (la propia, una ya activada…)."""

    estado = 409
    codigo = "OPERACION_NO_PERMITIDA"
