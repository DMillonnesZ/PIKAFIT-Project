"""Variación frente al periodo anterior, la misma en todo el panel (tarjetas del Inicio, Reportes, Planes, Clínicas)."""


def variacion(actual, anterior) -> int | None:
    """
    Cuánto cambió, en %, siempre entre -100 y +100: la diferencia se mide sobre el mayor de los dos periodos.
    Así una baja de 10 a 5 es -50% y una subida de 5 a 10 es +50% (no +100%), y de 1 a 26 es +96% en vez de +2500%,
    que no se puede leer. None si el periodo anterior fue 0: no hay con qué comparar.
    """
    if not anterior:
        return None
    return round((actual - anterior) * 100 / max(actual, anterior))
