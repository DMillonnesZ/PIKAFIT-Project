"""
Volumen de datos de prueba para ver todo el panel lleno: primero corre sembrar_pruebas y luego agrega sedes y planes,
unas 100 clínicas (con su jefe y recepcionistas), 100 socios en todos los estados (vigentes, por vencer, vencidos,
antiguos con renovaciones y desactivados), sus asistencias del último mes, 100 máquinas de todo tipo, 100 rutinas y
100 comunicados en todos los estados.

Las atenciones de las clínicas (recepción y socios atendidos) son de la app del socio: las agrega después
database/mongo/pruebas.js, junto con las cuentas de los socios.

Todo es ficticio (@correo.test) y reproducible (siempre los mismos datos). Se puede ejecutar varias veces: lo que ya
existe no se duplica. Solo para desarrollo, nunca en producción.
"""
import random
import secrets
from datetime import datetime, time, timedelta
from zoneinfo import ZoneInfo

from django.conf import settings
from django.utils import timezone

from asistencias.dominio.constantes import Metodo
from asistencias.persistencia.models import Asistencia
from clinicas.dominio import ruc as reglas_ruc
from clinicas.persistencia.models import Clinica
from comunicados.dominio.constantes import Tipo
from comunicados.persistencia.models import Comunicado
from core.identificadores import slugificar
from core.management.commands import sembrar_pruebas as base
from cuenta.dominio.roles import Rol
from cuenta.persistencia.models import Administrador
from maquinas.dominio.constantes import Estado, TipoOpcion
from maquinas.persistencia.models import Maquina, OpcionMaquina
from planes.persistencia.models import Plan, Tema, UnidadDuracion
from rutinas.dominio.constantes import Nivel, Objetivo
from rutinas.persistencia.models import Ejercicio, Rutina
from sedes.persistencia.models import Sede
from socios.dominio import fechas
from socios.persistencia.models import Membresia, Socio, TipoMembresia

CANTIDAD = 100
POR_SEDE_PROPIA = 10  # socios de prueba en cada sede activa que no es de prueba (la del gerente, etc.)
LIMA = ZoneInfo(settings.TIME_ZONE)

SEDES = [
    ("Sede Surco", "Av. Caminos del Inca 1500", "Santiago de Surco", -12.1390, -76.9930, "987100500",
     ("Rodrigo", "Paredes Salinas", "41000004")),
    ("Sede San Isidro", "Av. Camino Real 390", "San Isidro", -12.0970, -77.0360, "987100600",
     ("Natalia", "Cáceres Bravo", "41000005")),
    ("Sede La Molina", "Av. Javier Prado Este 5200", "La Molina", -12.0790, -76.9450, "987100700",
     ("Óscar", "Villanueva Neyra", "41000006")),
    ("Sede Jesús María", "Av. Salaverry 2020", "Jesús María", -12.0800, -77.0500, "987100800",
     ("Alejandra", "Benites Ochoa", "41000007")),
    ("Sede Chorrillos", "Av. Huaylas 1100", "Chorrillos", -12.1700, -77.0150, "987100900",
     ("Gustavo", "Palacios Lazo", "41000008")),
]

PLANES = [
    ("Pase diario", 1, UnidadDuracion.DIAS, "12.00", Tema.CLARO, "", ["Acceso a máquinas por un día"]),
    ("Quincenal", 15, UnidadDuracion.DIAS, "55.00", Tema.VERDE, "", ["Acceso a máquinas", "Vestidores"]),
    ("Bimestral", 2, UnidadDuracion.MESES, "189.00", Tema.MORADO, "", ["Acceso a máquinas", "Clases grupales"]),
    ("Semestral", 6, UnidadDuracion.MESES, "499.00", Tema.NARANJA, "Nuevo",
     ["Acceso a máquinas", "Clases grupales", "Chequeo en clínica afiliada"]),
    ("Estudiante mensual", 1, UnidadDuracion.MESES, "79.00", Tema.AZUL, "Con carné",
     ["Acceso a máquinas", "Horario de 6 a 16 h"]),
    ("Corporativo trimestral", 3, UnidadDuracion.MESES, "240.00", Tema.OSCURO, "",
     ["Acceso a todas las sedes", "Chequeo en clínica afiliada"]),
    ("Nocturno mensual", 1, UnidadDuracion.MESES, "69.00", Tema.MORADO, "", ["Acceso de 19 a 23 h"]),
    ("Anual plus", 12, UnidadDuracion.MESES, "1099.00", Tema.NARANJA, "Premium",
     ["Acceso a todas las sedes", "Plan de entrenamiento", "Nutricionista", "Chequeo trimestral"]),
]

NOMBRES_MUJER = ["María José", "Ana Lucía", "Daniela", "Fernanda", "Gabriela", "Paola", "Ximena", "Rocío",
                 "Andrea", "Carla", "Diana", "Elena", "Fiorella", "Giuliana", "Karen", "Lorena", "Melissa",
                 "Nicole", "Patricia", "Rosa", "Silvana", "Tatiana", "Vanessa", "Yesenia", "Zoe"]
NOMBRES_HOMBRE = ["José Luis", "Carlos", "Diego", "Eduardo", "Fernando", "Gonzalo", "Héctor", "Iván", "Jorge",
                  "Kevin", "Luis Miguel", "Marco", "Nicolás", "Omar", "Pablo", "Raúl", "Santiago", "Tomás",
                  "Víctor", "Walter", "Álvaro", "Bruno", "César", "Franco", "Hugo"]
APELLIDOS = ["Quispe", "Flores", "Sánchez", "Rojas", "Díaz", "Torres", "Vargas", "Ramírez", "Castillo", "Mendoza",
             "Chávez", "Gutiérrez", "Ríos", "Herrera", "Salazar", "Medina", "Paredes", "Aguilar", "Cárdenas",
             "Espinoza", "Huamán", "Mamani", "Ccori", "Ponce", "Valdivia", "Zegarra", "Bustamante", "Ugarte"]
DISTRITOS = [("Miraflores", -12.121, -77.030), ("San Isidro", -12.097, -77.036), ("Surco", -12.139, -76.993),
             ("La Molina", -12.079, -76.945), ("San Borja", -12.101, -76.999), ("Lince", -12.085, -77.035),
             ("Pueblo Libre", -12.075, -77.064), ("Magdalena", -12.091, -77.071), ("Los Olivos", -11.990, -77.070),
             ("San Miguel", -12.077, -77.087), ("Barranco", -12.149, -77.021), ("Ate", -12.025, -76.920),
             ("Comas", -11.938, -77.049), ("Callao", -12.056, -77.118), ("Chorrillos", -12.170, -77.015)]
TIPOS_CLINICA = ["Clínica", "Centro Médico", "Policlínico", "Clínica Integral", "Centro de Salud"]

# Máquinas: nombre, categoría, grupos musculares, impacto, marca, prefijo del código
MAQUINAS = [
    ("Caminadora", "Cardio", ["Piernas", "Cuerpo completo"], "moderado", "Technogym", "CAM"),
    ("Elíptica", "Cardio", ["Piernas", "Cuerpo completo"], "bajo", "Life Fitness", "ELI"),
    ("Bicicleta estática", "Cardio", ["Piernas"], "bajo", "Matrix", "BIC"),
    ("Remo ergómetro", "Cardio", ["Espalda", "Cuerpo completo"], "bajo", "Concept2", "REM"),
    ("Escaladora", "Cardio", ["Piernas", "Glúteos"], "moderado", "StairMaster", "ESC"),
    ("Prensa de piernas 45°", "Fuerza guiada", ["Piernas", "Glúteos"], "moderado", "Hammer Strength", "PRE"),
    ("Extensión de cuádriceps", "Fuerza guiada", ["Piernas"], "bajo", "Technogym", "EXT"),
    ("Curl femoral", "Fuerza guiada", ["Piernas"], "bajo", "Life Fitness", "CFE"),
    ("Jalón al pecho", "Fuerza guiada", ["Espalda", "Brazos"], "bajo", "Matrix", "JAL"),
    ("Press de pecho sentado", "Fuerza guiada", ["Pecho", "Brazos"], "bajo", "Technogym", "PPE"),
    ("Press de hombros", "Fuerza guiada", ["Hombros", "Brazos"], "bajo", "Hammer Strength", "PHO"),
    ("Abductores", "Fuerza guiada", ["Glúteos", "Piernas"], "bajo", "Matrix", "ABD"),
    ("Hip thrust guiado", "Fuerza guiada", ["Glúteos"], "moderado", "Gym80", "HIP"),
    ("Cruce de poleas", "Poleas / multifunción", ["Pecho", "Hombros", "Brazos"], "bajo", "Life Fitness", "CRU"),
    ("Polea dual ajustable", "Poleas / multifunción", ["Espalda", "Brazos", "Core"], "bajo", "Matrix", "POL"),
    ("Multiestación", "Poleas / multifunción", ["Cuerpo completo"], "bajo", "BodySolid", "MUL"),
    ("Jaula de sentadillas", "Peso libre y racks", ["Piernas", "Glúteos", "Core"], "alto", "Rogue", "RAC"),
    ("Máquina Smith", "Peso libre y racks", ["Piernas", "Pecho", "Hombros"], "moderado", "Technogym", "SMI"),
    ("Banco olímpico", "Peso libre y racks", ["Pecho", "Brazos"], "moderado", "Rogue", "BAN"),
    ("Plataforma de peso muerto", "Peso libre y racks", ["Espalda", "Piernas", "Glúteos"], "alto", "Eleiko", "PLA"),
    ("Rack de mancuernas", "Peso libre y racks", ["Brazos", "Hombros", "Pecho"], "moderado", "Rogue", "MAN"),
    ("Cajón pliométrico", "Funcional", ["Piernas", "Cuerpo completo"], "alto", "Rogue", "CAJ"),
    ("Trineo de empuje", "Funcional", ["Piernas", "Cuerpo completo"], "alto", "Rogue", "TRI"),
    ("Kettlebells", "Funcional", ["Cuerpo completo", "Core"], "moderado", "Eleiko", "KET"),
    ("TRX", "Funcional", ["Core", "Cuerpo completo"], "bajo", "TRX", "TRX"),
]

# Ejercicios por categoría de la máquina: nombre, repeticiones
EJERCICIOS = {
    "Cardio": [("Trote continuo", "20 min"), ("Intervalos", "30 s"), ("Ritmo suave", "15 min")],
    "Fuerza guiada": [("Serie guiada", "12"), ("Repeticiones lentas", "10-12"), ("Serie al fallo", "8-10")],
    "Poleas / multifunción": [("Jalón en polea", "12"), ("Aperturas en polea", "15"), ("Remo en polea", "12")],
    "Peso libre y racks": [("Sentadilla con barra", "8-10"), ("Peso muerto", "6-8"), ("Press de banca", "8-10")],
    "Funcional": [("Circuito funcional", "45 s"), ("Saltos al cajón", "10"), ("Plancha", "30 s")],
}
# Qué categorías usa cada objetivo al armar la rutina
CATEGORIAS_OBJETIVO = {
    Objetivo.PERDIDA_GRASA: ["Cardio", "Funcional", "Poleas / multifunción"],
    Objetivo.HIPERTROFIA: ["Fuerza guiada", "Peso libre y racks", "Poleas / multifunción"],
    Objetivo.MOVILIDAD: ["Poleas / multifunción", "Funcional", "Cardio"],
    Objetivo.REHABILITACION: ["Fuerza guiada", "Cardio"],
    Objetivo.FUERZA: ["Peso libre y racks", "Fuerza guiada"],
}
NOMBRES_RUTINA = {
    Objetivo.PERDIDA_GRASA: ["Quema grasa", "Full Body Express", "Cardio + core", "HIIT de 30", "Metabólica"],
    Objetivo.HIPERTROFIA: ["Piernas y glúteos", "Tren superior", "Pecho y espalda", "Brazos y hombros", "Push Pull"],
    Objetivo.MOVILIDAD: ["Movilidad y espalda", "Estiramiento activo", "Cadera libre", "Postura y core"],
    Objetivo.REHABILITACION: ["Rodilla segura", "Vuelta al gimnasio", "Espalda baja", "Bajo impacto"],
    Objetivo.FUERZA: ["Fuerza base", "5x5 clásico", "Potencia", "Fuerza total", "Básicos con barra"],
}

COMUNICADOS = {
    Tipo.AVISO: [("Nuevo horario de atención", "Desde el lunes abrimos de 5:30 a 23:00 horas."),
                 ("Uso de toalla obligatorio", "Por higiene, lleva tu toalla para usar las máquinas."),
                 ("Casilleros renovados", "Ya puedes usar los nuevos casilleros con candado digital.")],
    Tipo.PROMOCION: [("Trae a un amigo", "Tu amigo entrena gratis una semana y tú ganas 10 % de descuento."),
                     ("Renueva con descuento", "Renueva tu plan antes de que venza y obtén 15 % de descuento."),
                     ("Plan anual en cuotas", "Este mes paga tu plan anual en 3 cuotas sin intereses.")],
    Tipo.EVENTO: [("Clase masiva de spinning", "Este sábado a las 9:00 clase gratuita para todos los socios."),
                  ("Reto de sentadillas", "Participa y gana un mes gratis. Inscríbete en recepción."),
                  ("Charla de nutrición", "El jueves a las 19:00 charla abierta con nuestra nutricionista.")],
    Tipo.MANTENIMIENTO: [("Mantenimiento de piscina", "La piscina estará cerrada el martes por limpieza."),
                         ("Cambio de máquinas de cardio", "Instalamos caminadoras nuevas: zona cerrada 2 días."),
                         ("Corte de agua programado", "El miércoles de 8 a 12 h no habrá duchas.")],
}


def _persona(indice: int) -> tuple[str, str]:
    """Nombres y apellidos distintos para cada índice, alternando mujer y hombre."""
    nombres = (NOMBRES_MUJER if indice % 2 == 0 else NOMBRES_HOMBRE)[(indice // 2) % 25]
    primero = APELLIDOS[indice % len(APELLIDOS)]
    segundo = APELLIDOS[(indice // len(APELLIDOS) + indice * 7 + 3) % len(APELLIDOS)]
    return nombres, f"{primero} {segundo}"


def _ruc(numero: int) -> str:
    primeros = f"20{numero:08d}"
    return f"{primeros}{reglas_ruc.digito_verificador(primeros)}"


def _momento(dia, hora: int, minuto: int) -> datetime:
    return datetime.combine(dia, time(hora, minuto), tzinfo=LIMA)


class Command(base.Command):
    help = (
        f"Llena el panel con unos {CANTIDAD} registros de prueba por sección (@{base.DOMINIO}, contraseña "
        f"{base.CONTRASENA}). Después corre database/mongo/pruebas.js para las cuentas y atenciones de la app."
    )

    def handle(self, *args, **opciones):
        self.cuenta = {"sedes": 0, "planes": 0, "clínicas": 0, "personal": 0, "socios": 0, "membresías": 0,
                       "asistencias": 0, "máquinas": 0, "rutinas": 0, "comunicados": 0}
        super().handle(*args, **opciones)
        self.azar = random.Random(2026)
        self.hoy = fechas.hoy()
        for datos in SEDES:
            self._sede(*datos)
        for datos in PLANES:
            self._plan(*datos)
        self.sedes = list(Sede.objects.filter(eliminada=False, correo__endswith=f"@{base.DOMINIO}").order_by("nombre"))
        # Las sedes activas creadas a mano también reciben socios con asistencias: el escáner y el historial de
        # cualquier sede muestran datos
        self.propias = list(Sede.objects.filter(eliminada=False, activa=True)
                            .exclude(correo__endswith=f"@{base.DOMINIO}").order_by("nombre"))
        gerencia = Administrador.objects.filter(rol=Rol.ADMINISTRADOR_GIMNASIO, eliminado=False).order_by("id").first()
        self.jefes = {sede.pk: Administrador.objects.filter(sede_id=sede.pk, eliminado=False).first() or gerencia
                      for sede in [*self.sedes, *self.propias]}
        self.planes = list(Plan.objects.filter(eliminado=False, activo=True).order_by("precio"))
        self._clinicas()
        self._socios()
        self._socios_de_sedes_propias()
        self._asistencias()
        self._maquinas()
        self._rutinas()
        self._comunicados()
        resumen = ", ".join(f"{cantidad} {nombre}" for nombre, cantidad in self.cuenta.items())
        self.stdout.write(self.style.SUCCESS(f"Volumen listo ({resumen} nuevos)."))
        self.stdout.write("Falta: cuentas de la app y atenciones de las clínicas con database/mongo/pruebas.js")

    # Clínicas con su jefe; las primeras 20 nuevas, además, con dos recepcionistas
    def _clinicas(self):
        existentes = Clinica.objects.filter(eliminada=False, correo__endswith=f"@{base.DOMINIO}").count()
        for i in range(max(0, CANTIDAD - existentes)):
            numero = existentes + i
            distrito, latitud, longitud = DISTRITOS[numero % len(DISTRITOS)]
            nombres, apellidos = _persona(numero + 300)
            nombre = f"{TIPOS_CLINICA[numero % len(TIPOS_CLINICA)]} {apellidos.split()[0]} {distrito} {numero + 1}"
            if Clinica.objects.filter(nombre=nombre, eliminada=False).exists():
                continue
            clinica = Clinica.objects.create(
                nombre=nombre, ruc=_ruc(70000000 + numero), descripcion="Chequeo general y evaluación física",
                direccion=f"Av. Principal {100 + numero * 7}", departamento="Lima", provincia="Lima",
                distrito=distrito, latitud=latitud + self.azar.uniform(-0.01, 0.01),
                longitud=longitud + self.azar.uniform(-0.01, 0.01), telefono=f"01{4500000 + numero}",
                correo=base.correo("clinica", str(numero + 1)), horario=base.semana(), requisitos=base.REQUISITOS,
                activa=numero % 20 != 7,  # unas pocas desactivadas
                fecha_creacion=timezone.now() - timedelta(days=self.azar.randint(1, 600)),
            )
            self.cuenta["clínicas"] += 1
            self._cuenta_unica(nombres, apellidos, f"{44000000 + numero:08d}", f"jefe{numero + 1}",
                               rol=Rol.ADMINISTRADOR_CLINICA, clinica_id=clinica.pk)
            if i < 20:
                for extra in (1, 2):
                    rn, ra = _persona(numero * 3 + extra + 600)
                    self._cuenta_unica(rn, ra, f"{45000000 + numero * 3 + extra:08d}", f"recep{numero + 1}{extra}",
                                       rol=Rol.RECEPCIONISTA_CLINICA, clinica_id=clinica.pk)

    def _cuenta_unica(self, nombres, apellidos, dni, etiqueta, rol, clinica_id):
        """Como _cuenta, pero con la etiqueta en el correo: dos personas con el mismo nombre no comparten cuenta."""
        direccion = base.correo(nombres.split()[0], apellidos.split()[0], etiqueta)
        if Administrador.objects.filter(correo=direccion).exists():
            return
        Administrador.objects.create_user(
            correo=direccion, password=base.CONTRASENA, nombres=nombres, apellidos=apellidos,
            dni=self._dni_libre(dni, Administrador.objects.filter(eliminado=False)), rol=rol, clinica_id=clinica_id,
            activo=True,
        )
        self.cuenta["personal"] += 1

    # Socios: vigentes, por vencer, vencidos, antiguos con renovaciones y desactivados
    def _socios(self):
        existentes = Socio.objects.filter(correo__endswith=f"@{base.DOMINIO}").count()
        for i in range(max(0, CANTIDAD - existentes)):
            nombres, apellidos = _persona(i)
            direccion = base.correo(nombres.split()[0], apellidos.split()[0], str(i + 1))
            if Socio.objects.filter(correo=direccion).exists():
                continue
            self._crear_socio(i, nombres, apellidos, direccion, f"{71000000 + i:08d}", self.sedes[i % len(self.sedes)])

    def _socios_de_sedes_propias(self):
        """POR_SEDE_PROPIA socios de prueba (con todos los casos) en cada sede activa que no es de prueba."""
        for numero_sede, sede in enumerate(self.propias):
            if self.jefes.get(sede.pk) is None:
                continue
            # El correo lleva el nombre de la sede (ej. gabriela.diaz.smarfit1@correo.test)
            etiqueta = slugificar(sede.nombre).replace("-", "")[:12] or "sede"
            anterior = slugificar(sede.codigo or str(sede.pk))[:12]  # versiones previas usaban el código interno
            for i in range(POR_SEDE_PROPIA):
                indice = 500 + numero_sede * POR_SEDE_PROPIA + i
                nombres, apellidos = _persona(indice)
                direccion = base.correo(nombres.split()[0], apellidos.split()[0], f"{etiqueta}{i + 1}")
                viejo = base.correo(nombres.split()[0], apellidos.split()[0], f"{anterior}{i + 1}")
                if Socio.objects.filter(correo=viejo).exists() and not Socio.objects.filter(correo=direccion).exists():
                    Socio.objects.filter(correo=viejo).update(correo=direccion)
                if Socio.objects.filter(correo=direccion).exists():
                    continue
                self._crear_socio(i, nombres, apellidos, direccion, f"{72000000 + indice:08d}", sede)

    def _crear_socio(self, i, nombres, apellidos, direccion, dni, sede):
        """El socio con sus membresías del alta a la última (caso según i: vigente, vencido, antiguo…)."""
        caso = i % 10
        periodos = self._periodos(caso)
        alta = periodos[0][1]
        ultimo = periodos[-1]
        socio = Socio.objects.create(
            nombres=nombres, apellidos=apellidos, dni=self._dni_libre(dni, Socio.objects),
            correo=direccion, telefono=f"9{14000000 + int(dni[-6:]):08d}", sede_id=sede.pk, plan_id=ultimo[0].pk,
            plan_nombre=ultimo[0].nombre, fecha_inicio=ultimo[1], fecha_fin=ultimo[2],
            activo=caso != 9, fecha_creacion=_momento(alta, 9 + i % 9, (i * 7) % 60),
        )
        self.cuenta["socios"] += 1
        jefe = self.jefes[sede.pk]
        for numero, (plan_periodo, inicio, fin) in enumerate(periodos):
            Membresia.objects.create(
                socio_id=socio.pk, sede_id=sede.pk, plan_id=plan_periodo.pk, plan_nombre=plan_periodo.nombre,
                duracion=plan_periodo.duracion, unidad_duracion=plan_periodo.unidad_duracion,
                precio=plan_periodo.precio, fecha_inicio=inicio, fecha_fin=fin,
                tipo=TipoMembresia.ALTA if numero == 0 else TipoMembresia.RENOVACION,
                registrada_por=jefe.codigo, registrada_por_nombre=jefe.nombre_completo,
                fecha_registro=_momento(inicio, 10, 0),
            )
            self.cuenta["membresías"] += 1

    def _periodos(self, caso):
        """
        [(plan, inicio, fin)] seguidos, del alta a la última membresía. Se arman hacia atrás desde el fin de la
        última: 0-4 vigente, 5 por vencer (en 7 días), 6-7 vencido (hace 1 a 120 días), 8 antiguo (vigente, con 3 a 8
        renovaciones antes) y 9 desactivado (vigente, pero sin acceso).
        """
        mensuales = [p for p in self.planes if p.unidad_duracion == UnidadDuracion.MESES] or self.planes
        por_dias = [p for p in self.planes if p.unidad_duracion == UnidadDuracion.DIAS and p.duracion >= 7]
        if caso == 5 and por_dias:
            plan = self.azar.choice(por_dias)
            fin = self.hoy + timedelta(days=self.azar.randint(0, 6))
            return [(plan, fin - timedelta(days=plan.duracion - 1), fin)]
        plan = self.azar.choice(mensuales)
        if caso in (6, 7):
            fin = self.hoy - timedelta(days=self.azar.randint(1, 120))
            anteriores = self.azar.randint(0, 2)
        else:
            # La última empezó hace 0 a 25 días (si dura poco y ya terminó, se elige otro plan)
            inicio = self.hoy - timedelta(days=self.azar.randint(0, 25))
            fin = fechas.fin_por_defecto(inicio, plan.duracion, plan.unidad_duracion)
            if fin < self.hoy + timedelta(days=8):
                plan = max(mensuales, key=lambda p: p.duracion)
                fin = fechas.fin_por_defecto(inicio, plan.duracion, plan.unidad_duracion)
            anteriores = self.azar.randint(3, 8) if caso == 8 else 0
        periodos = []
        for numero in range(anteriores + 1):
            actual = plan if numero == 0 else self.azar.choice(mensuales)
            inicio = fechas.sumar_meses(fin + timedelta(days=1), -actual.duracion)
            periodos.append((actual, inicio, fin))
            fin = inicio - timedelta(days=1)
        return periodos[::-1]

    # Asistencias de los últimos 30 días (una por socio, sede y día), con salida salvo los que siguen dentro.
    # Al volver a ejecutarlo completa solo los días desde la última asistencia de cada socio hasta hoy.
    def _asistencias(self):
        socios = list(Socio.objects.filter(correo__endswith=f"@{base.DOMINIO}", activo=True))
        ahora = timezone.localtime()
        # Las de días anteriores que quedaron abiertas (seguían dentro al sembrar) se cierran
        for abierta in Asistencia.objects.filter(socio_id__in=[socio.pk for socio in socios], salida=None,
                                                 dia__lt=self.hoy):
            abierta.salida = abierta.fecha + timedelta(minutes=90)
            abierta.salida_por_nombre = abierta.registrada_por_nombre
            abierta.salida_metodo = Metodo.QR
            abierta.save(update_fields=["salida", "salida_por_nombre", "salida_metodo"])
        for socio in socios:
            previa = Asistencia.objects.filter(socio_id=socio.pk).order_by("-dia").first()
            desde = previa.dia + timedelta(days=1) if previa else self.hoy - timedelta(days=30)
            ultima = None
            for atras in range((self.hoy - desde).days, -1, -1):
                dia = self.hoy - timedelta(days=atras)
                # Azar fijo por socio y día: volver a ejecutarlo decide lo mismo y no agrega días ya descartados
                azar = random.Random(f"{socio.pk}:{dia.isoformat()}")
                if not (socio.fecha_inicio <= dia <= socio.fecha_fin) or azar.random() > 0.3:
                    continue
                if dia == self.hoy:  # hoy solo entradas que ya pasaron
                    entrada = ahora - timedelta(minutes=azar.randint(5, 240))
                else:
                    entrada = _momento(dia, azar.choice([6, 7, 8, 12, 13, 18, 19, 20]), azar.randint(0, 59))
                local = entrada.astimezone(LIMA)
                if local.date() != dia or local.hour < 6 or Asistencia.objects.filter(
                        socio_id=socio.pk, sede_id=socio.sede_id, dia=dia).exists():
                    continue
                salida = entrada + timedelta(minutes=azar.randint(45, 120))
                jefe = self.jefes.get(socio.sede_id)
                if jefe is None:
                    continue
                Asistencia.objects.create(
                    socio_id=socio.pk, sede_id=socio.sede_id, dia=dia, plan_id=socio.plan_id,
                    plan_nombre=socio.plan_nombre, fecha=entrada, registrada_por=jefe.codigo,
                    registrada_por_nombre=jefe.nombre_completo,
                    metodo=Metodo.MANUAL if self.azar.random() < 0.1 else Metodo.QR,
                    salida=salida if salida < ahora else None,
                    salida_por_nombre=jefe.nombre_completo if salida < ahora else "",
                    salida_metodo=Metodo.QR if salida < ahora else "",
                )
                self.cuenta["asistencias"] += 1
                ultima = entrada
            if ultima and (socio.ultima_asistencia is None or socio.ultima_asistencia < ultima):
                Socio.objects.filter(pk=socio.pk).update(ultima_asistencia=ultima)

    # Máquinas de todas las categorías repartidas por sede, casi todas operativas
    def _maquinas(self):
        opciones = {(o.tipo, o.clave): o for o in OpcionMaquina.objects.all()}

        def opcion(tipo, nombre):
            return opciones.get((tipo, slugificar(nombre)))

        for i in range(CANTIDAD):
            nombre, categoria, grupos, impacto, marca, prefijo = MAQUINAS[i % len(MAQUINAS)]
            sede = self.sedes[i % len(self.sedes)]
            codigo = f"{prefijo}-{i + 1:03d}"
            categoria_opcion = opcion(TipoOpcion.CATEGORIA, categoria)
            grupos_ids = [g.pk for g in (opcion(TipoOpcion.GRUPO_MUSCULAR, n) for n in grupos) if g]
            if not categoria_opcion or not grupos_ids or Maquina.objects.filter(
                    codigo_equipo=codigo, eliminada=False).exists():
                continue
            estado = Estado.OPERATIVA if i % 10 < 8 else (Estado.MANTENIMIENTO if i % 10 == 8 else Estado.FUERA_SERVICIO)
            Maquina.objects.create(
                nombre=f"{nombre} {marca}", codigo_equipo=codigo, numero_serie=f"SN-2026-{i + 1:04d}", marca=marca,
                categoria_id=categoria_opcion.pk, grupos_ids=grupos_ids, impacto=impacto, sede_id=sede.pk,
                estado=estado, fecha_creacion=timezone.now() - timedelta(days=self.azar.randint(1, 700)),
            )
            self.cuenta["máquinas"] += 1

    # Rutinas con ejercicios ligados a máquinas de su sede (sin GIF: se suben o generan desde el panel)
    def _rutinas(self):
        existentes = Rutina.objects.filter(eliminada=False, descripcion__startswith="Rutina de ").count()
        categorias = {o.pk: o.nombre for o in OpcionMaquina.objects.filter(tipo=TipoOpcion.CATEGORIA)}
        objetivos, niveles = list(Objetivo), list(Nivel)
        for i in range(max(0, CANTIDAD - existentes)):
            numero = existentes + i
            sede = self.sedes[numero % len(self.sedes)]
            objetivo = objetivos[numero % len(objetivos)]
            nivel = niveles[(numero // len(objetivos)) % len(niveles)]
            maquinas = [m for m in Maquina.objects.filter(sede_id=sede.pk, eliminada=False)
                        if categorias.get(m.categoria_id) in CATEGORIAS_OBJETIVO[objetivo]]
            if not maquinas:
                continue
            self.azar.shuffle(maquinas)
            ejercicios = []
            for maquina in maquinas[: self.azar.randint(3, 6)]:
                ejercicio, repeticiones = self.azar.choice(EJERCICIOS[categorias[maquina.categoria_id]])
                ejercicios.append(Ejercicio(
                    clave=secrets.token_hex(6), nombre=f"{ejercicio} en {maquina.nombre.split()[0].lower()}"[:60],
                    maquina_id=maquina.pk, series=self.azar.randint(2, 5), repeticiones=repeticiones,
                    descanso_segundos=self.azar.choice([30, 45, 60, 90]),
                ))
            nombres = NOMBRES_RUTINA[objetivo]
            jefe = self.jefes[sede.pk]
            Rutina.objects.create(
                nombre=f"{nombres[numero % len(nombres)]} {numero // len(objetivos) + 1}",
                descripcion=f"Rutina de {objetivo.label.lower()} para nivel {nivel.label.lower()}.",
                objetivo=objetivo, nivel=nivel, duracion_minutos=self.azar.choice([20, 30, 40, 45, 60]),
                sede_id=sede.pk, ejercicios=ejercicios, creada_por=jefe.pk,
                fecha_creacion=timezone.now() - timedelta(days=self.azar.randint(0, 200)),
            )
            self.cuenta["rutinas"] += 1

    # Comunicados: publicados, programados, borradores, archivados y vencidos; para todas las sedes o una
    def _comunicados(self):
        plantillas = [mensaje for lista in COMUNICADOS.values() for _, mensaje in lista]
        existentes = Comunicado.objects.filter(mensaje__in=plantillas).count()
        tipos = list(COMUNICADOS)
        autor = Administrador.objects.filter(gerente_general=True, eliminado=False).first()
        ahora = timezone.now()
        for i in range(max(0, CANTIDAD - existentes)):
            numero = existentes + i
            tipo = tipos[numero % len(tipos)]
            titulo, mensaje = COMUNICADOS[tipo][(numero // len(tipos)) % 3]
            sede = None if numero % 3 == 0 else self.sedes[numero % len(self.sedes)]
            caso = numero % 10
            creado = ahora - timedelta(days=self.azar.randint(1, 120))
            datos = {"borrador": False, "archivado": False, "fecha_publicacion": None, "visible_hasta": None,
                     "fecha_archivo": None}
            if caso in (0, 1):  # borrador
                datos["borrador"] = True
            elif caso == 2:  # programado
                datos["fecha_publicacion"] = ahora + timedelta(days=self.azar.randint(1, 20))
            elif caso == 3:  # archivado
                datos.update(fecha_publicacion=creado, archivado=True, fecha_archivo=creado + timedelta(days=10))
            elif caso == 4:  # vencido: ya no se muestra
                datos.update(fecha_publicacion=creado, visible_hasta=creado + timedelta(days=7))
            else:  # publicado
                datos["fecha_publicacion"] = creado + timedelta(hours=self.azar.randint(0, 48))
            Comunicado.objects.create(
                titulo=f"{titulo} #{numero + 1}"[:80], mensaje=mensaje, tipo=tipo,
                sede_id=sede.pk if sede else None, autor_id=(autor or self.jefes[self.sedes[0].pk]).pk,
                notificar=numero % 4 == 0, fecha_creacion=creado, fecha_actualizacion=creado, **datos,
            )
            self.cuenta["comunicados"] += 1

    # Reutiliza el alta de sedes y planes de sembrar_pruebas contando las nuevas
    def _sede(self, *datos):
        antes = self.creados["sedes"]
        resultado = super()._sede(*datos)
        self.cuenta["sedes"] += self.creados["sedes"] - antes
        self.cuenta["personal"] = self.creados["personal"]
        return resultado

    def _plan(self, *datos):
        antes = self.creados["planes"]
        resultado = super()._plan(*datos)
        self.cuenta["planes"] += self.creados["planes"] - antes
        return resultado

