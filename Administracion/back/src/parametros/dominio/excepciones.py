from core.excepciones import RecursoNoEncontrado


class ParametroNoEncontrado(RecursoNoEncontrado):
    """La clave no está en el catálogo de parámetros."""

    mensaje = "El parámetro indicado no existe."
