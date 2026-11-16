"""
RUC peruano (SUNAT): 11 dígitos, prefijo de contribuyente válido y dígito verificador (módulo 11).
No consulta a SUNAT: solo confirma que el número esté bien formado.
"""

PREFIJOS = ("10", "15", "16", "17", "20")  # persona natural, no domiciliado, otros y persona jurídica
FACTORES = (5, 4, 3, 2, 7, 6, 5, 4, 3, 2)


def digito_verificador(primeros_diez: str) -> int:
    suma = sum(int(digito) * factor for digito, factor in zip(primeros_diez, FACTORES))
    resto = 11 - suma % 11
    return {10: 0, 11: 1}.get(resto, resto)


def es_valido(ruc: str) -> bool:
    if len(ruc) != 11 or not ruc.isdigit() or not ruc.startswith(PREFIJOS):
        return False
    return digito_verificador(ruc[:10]) == int(ruc[10])
