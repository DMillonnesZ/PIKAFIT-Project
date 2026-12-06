"""Datos fijos del módulo clínicas."""

# Horario de atención: un registro por día, siempre en este orden
DIAS = ("lunes", "martes", "miercoles", "jueves", "viernes", "sabado", "domingo")
NOMBRES_DIAS = {
    "lunes": "Lunes", "martes": "Martes", "miercoles": "Miércoles", "jueves": "Jueves", "viernes": "Viernes",
    "sabado": "Sábado", "domingo": "Domingo",
}

# Guía del chequeo general: requisitos que el socio lleva o cumple al ir a la clínica
MAXIMO_REQUISITOS = 15
LARGO_REQUISITO = 120
# Primer paso de toda guía: lo agrega el sistema (no se guarda ni se edita)
PASO_QR = "Pide tu atención en PikaFit, da tu DNI en recepción y escanea con la app el QR que te muestren."

CARPETA_FOTOS = "clinicas"
