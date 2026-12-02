"""Horario de atención por día de las clínicas: textos para mostrarlo, si atiende en un momento dado y cuándo abre."""
from datetime import datetime, time, timedelta

from clinicas.dominio.constantes import DIAS, NOMBRES_DIAS

CORTOS = {"lunes": "Lun", "martes": "Mar", "miercoles": "Mié", "jueves": "Jue", "viernes": "Vie",
          "sabado": "Sáb", "domingo": "Dom"}


def nombre(dia: str) -> str:
    return NOMBRES_DIAS[dia].lower()


def vacio() -> list[dict]:
    return [{"dia": dia, "abierto": False, "apertura": "", "cierre": ""} for dia in DIAS]


def resumen(horario: list[dict]) -> str:
    """
    Días seguidos con el mismo horario en un tramo: "Lun – Vie 08:00–18:00 · Sáb 08:00–13:00".
    Los días cerrados no se nombran.
    """
    tramos: list[list] = []  # [primer día, último día, horas]
    for dia in horario:
        if not dia.get("abierto"):
            tramos.append([None, None, None])
            continue
        horas = f"{dia['apertura']}–{dia['cierre']}"
        if tramos and tramos[-1][2] == horas:
            tramos[-1][1] = dia["dia"]
        else:
            tramos.append([dia["dia"], dia["dia"], horas])
    partes = []
    for inicio, fin, horas in tramos:
        if horas is None:
            continue
        dias = CORTOS[inicio] if inicio == fin else f"{CORTOS[inicio]} – {CORTOS[fin]}"
        partes.append(f"{dias} {horas}")
    return " · ".join(partes) or "Sin horario"


def abierta(horario: list[dict], momento: datetime) -> bool:
    """
    Si la clínica atiende en ese momento (hora local de Lima): desde la apertura hasta antes del cierre.
    Igual que Horario.abierta del back del socio. Un horario mal guardado cuenta como cerrado.
    """
    hoy = DIAS[momento.weekday()]
    hora = momento.time().replace(tzinfo=None)
    for dia in horario:
        if dia.get("dia") != hoy or not dia.get("abierto"):
            continue
        try:
            if time.fromisoformat(dia["apertura"]) <= hora < time.fromisoformat(dia["cierre"]):
                return True
        except (KeyError, TypeError, ValueError):
            continue
    return False


def proxima_apertura(horario: list[dict], momento: datetime) -> str:
    """
    Cuándo vuelve a atender si ahora está cerrada: "Abre hoy a las 08:00", "Abre mañana a las 08:00" o "Abre el
    lunes a las 08:00". Vacío si atiende ahora o no tiene ningún día de atención.
    """
    if abierta(horario, momento):
        return ""
    por_dia = {dia.get("dia"): dia for dia in horario if dia.get("abierto")}
    hora = momento.time().replace(tzinfo=None)
    for dias in range(8):
        fecha = momento + timedelta(days=dias)
        dia = por_dia.get(DIAS[fecha.weekday()])
        if dia is None:
            continue
        try:
            apertura = time.fromisoformat(dia["apertura"])
        except (KeyError, TypeError, ValueError):
            continue
        if dias == 0 and apertura <= hora:
            continue  # hoy ya cerró
        cuando = "hoy" if dias == 0 else "mañana" if dias == 1 else f"el {nombre(dia['dia'])}"
        return f"Abre {cuando} a las {dia['apertura']}"
    return ""
