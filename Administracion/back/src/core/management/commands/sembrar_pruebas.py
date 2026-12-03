"""
Datos de prueba para desarrollo: planes, sedes con su jefe, clínicas con su jefe y recepcionistas, y socios con su
membresía vigente. Todas las cuentas quedan activas, con correos ficticios (@correo.test) y la misma contraseña.

Se puede ejecutar varias veces: lo que ya existe (mismo nombre o mismo correo) no se vuelve a crear. Las cuentas de
los socios en la app las activa después database/mongo/pruebas.js (esa colección es del back de Usuario).
"""
from datetime import time, timedelta

from django.core.management.base import BaseCommand

from clinicas.dominio.constantes import DIAS
from clinicas.persistencia.models import Clinica
from cuenta.dominio.roles import Rol
from cuenta.persistencia.models import Administrador
from planes.persistencia.models import Plan, Tema, UnidadDuracion
from sedes.persistencia.models import Sede
from socios.dominio import fechas
from socios.persistencia.models import Membresia, Socio, TipoMembresia

DOMINIO = "correo.test"  # reservado para pruebas: ningún correo llega a una persona real
CONTRASENA = "Prueba2026*"

PLANES = [
    # nombre, duración, unidad, precio, tema, insignia, beneficios
    ("Pase semanal", 7, UnidadDuracion.DIAS, "35.00", Tema.VERDE, "", ["Acceso a máquinas", "Vestidores"]),
    ("Mensual", 1, UnidadDuracion.MESES, "99.00", Tema.CLARO, "", ["Acceso a máquinas", "Clases grupales"]),
    ("Trimestral", 3, UnidadDuracion.MESES, "270.00", Tema.AZUL, "Más popular",
     ["Acceso a máquinas", "Clases grupales", "Chequeo en clínica afiliada"]),
    ("Anual", 12, UnidadDuracion.MESES, "899.00", Tema.OSCURO, "Mejor precio",
     ["Acceso a todas las sedes", "Clases grupales", "Chequeo en clínica afiliada", "Plan de entrenamiento"]),
]

SEDES = [
    # nombre, dirección, distrito, latitud, longitud, teléfono, jefe (nombres, apellidos, DNI)
    ("Sede Miraflores", "Av. José Larco 812", "Miraflores", -12.1255, -77.0300, "987100200",
     ("Diego Alonso", "Ramírez Soto", "41000001")),
    ("Sede San Miguel", "Av. La Marina 2355", "San Miguel", -12.0770, -77.0870, "987100300",
     ("Lucía Fernanda", "Quispe Rojas", "41000002")),
    ("Sede Los Olivos", "Av. Carlos Izaguirre 813", "Los Olivos", -11.9905, -77.0700, "987100400",
     ("Martín Andrés", "Huamán Vega", "41000003")),
]

CLINICAS = [
    # nombre, RUC, dirección, distrito, latitud, longitud, teléfono, jefe, recepcionistas
    ("Centro Médico Salud Total", "20601234565", "Av. Javier Prado Oeste 1650", "San Isidro", -12.0930, -77.0480,
     "014401100", ("Carmen Rosa", "Salazar Díaz", "42000001"),
     [("Valeria", "Campos Ruiz", "43000001"), ("Jorge Luis", "Paredes Mori", "43000002")]),
    ("Clínica Bienestar Integral", "20602345671", "Av. Brasil 1420", "Jesús María", -12.0760, -77.0480,
     "014402200", ("Ricardo", "Medina Flores", "42000002"),
     [("Andrea", "Lozano Pinto", "43000003"), ("Kevin", "Torres Gálvez", "43000004")]),
    ("Policlínico Santa Rosa", "20603456786", "Av. Antúnez de Mayolo 1050", "Los Olivos", -11.9930, -77.0610,
     "015403300", ("Patricia", "Gómez Arce", "42000003"),
     [("Milagros", "Chávez León", "43000005"), ("Renzo", "Vargas Cruz", "43000006")]),
    ("Clínica Costa Verde", "20604567891", "Av. Ricardo Palma 320", "Miraflores", -12.1210, -77.0260,
     "014404400", ("Fernando", "Castillo Ríos", "42000004"),
     [("Daniela", "Mendoza Silva", "43000007"), ("Bruno", "Rojas Llanos", "43000008")]),
]

REQUISITOS = ["Ayuno de 8 horas", "Lleva tu DNI", "Ropa cómoda", "Llega 15 minutos antes"]

SOCIOS = [
    # nombres, apellidos, DNI, teléfono; se reparten por sede y por plan en orden
    ("Sofía Valentina", "García López", "70000001", "912000001"),
    ("Mateo", "Rodríguez Paz", "70000002", "912000002"),
    ("Camila", "Fernández Ruiz", "70000003", "912000003"),
    ("Sebastián", "Torres Medina", "70000004", "912000004"),
    ("Valentina", "Flores Castro", "70000005", "912000005"),
    ("Thiago", "Sánchez Vera", "70000006", "912000006"),
    ("Isabella", "Ramos Ortiz", "70000007", "912000007"),
    ("Gabriel", "Cruz Navarro", "70000008", "912000008"),
    ("Mariana", "Morales Peña", "70000009", "912000009"),
    ("Joaquín", "Herrera Luna", "70000010", "912000010"),
    ("Luciana", "Díaz Cabrera", "70000011", "912000011"),
    ("Adrián", "Romero Salas", "70000012", "912000012"),
]
SOCIOS_POR_SEDE = 4


def correo(*partes):
    """Partes unidas con puntos, sin espacios, tildes ni eñes: ("Sofía", "García") → sofia.garcia@correo.test."""
    usuario = ".".join(parte.replace(" ", "") for parte in partes).lower()
    return f"{usuario.translate(str.maketrans('áéíóúüñ', 'aeiouun'))}@{DOMINIO}"


def correo_de(nombres, apellidos):
    """Correo de una persona: primer nombre y primer apellido."""
    return correo(nombres.split()[0], apellidos.split()[0])


def semana():
    """Lunes a viernes 07:00–20:00, sábado 08:00–14:00 y domingo cerrado."""
    horas = {"sabado": ("08:00", "14:00"), "domingo": None}
    dias = []
    for dia in DIAS:
        apertura_cierre = horas.get(dia, ("07:00", "20:00"))
        abierto = apertura_cierre is not None
        dias.append({"dia": dia, "abierto": abierto, "apertura": apertura_cierre[0] if abierto else "",
                     "cierre": apertura_cierre[1] if abierto else ""})
    return dias


class Command(BaseCommand):
    help = (
        f"Crea datos de prueba con cuentas activas (@{DOMINIO}, contraseña {CONTRASENA}). "
        "Las cuentas de los socios en la app se activan después con database/mongo/pruebas.js."
    )

    def handle(self, *args, **opciones):
        self.creados = {"planes": 0, "sedes": 0, "clínicas": 0, "personal": 0, "socios": 0}
        planes = [self._plan(*datos) for datos in PLANES]
        sedes = [self._sede(*datos) for datos in SEDES]
        for datos in CLINICAS:
            self._clinica(*datos)
        for indice, datos in enumerate(SOCIOS):
            sede, jefe = sedes[indice // SOCIOS_POR_SEDE]
            self._socio(*datos, sede=sede, plan=planes[indice % len(planes)], registrador=jefe, indice=indice)

        resumen = ", ".join(f"{cantidad} {nombre}" for nombre, cantidad in self.creados.items())
        self.stdout.write(self.style.SUCCESS(f"Datos de prueba listos ({resumen} nuevos)."))
        self.stdout.write(f"Contraseña de todas las cuentas: {CONTRASENA}")

    # Catálogo y locales
    def _plan(self, nombre, duracion, unidad, precio, tema, insignia, beneficios):
        plan = Plan.objects.filter(nombre=nombre, eliminado=False).first()
        if plan:
            return plan
        self.creados["planes"] += 1
        return Plan.objects.create(nombre=nombre, descripcion=f"Plan {nombre.lower()} de prueba", duracion=duracion,
                                   unidad_duracion=unidad, precio=precio, beneficios=beneficios, tema=tema,
                                   insignia=insignia)

    def _sede(self, nombre, direccion, distrito, latitud, longitud, telefono, jefe):
        sede = Sede.objects.filter(nombre=nombre, eliminada=False).first()
        if not sede:
            self.creados["sedes"] += 1
            sede = Sede.objects.create(
                nombre=nombre, descripcion="Sede de prueba", direccion=direccion, departamento="Lima",
                provincia="Lima", distrito=distrito, latitud=latitud, longitud=longitud, telefono=telefono,
                correo=correo("sede", distrito), hora_apertura=time(6), hora_cierre=time(22),
            )
        cuenta = self._cuenta(*jefe, rol=Rol.ADMINISTRADOR_GIMNASIO, sede_id=sede.pk)
        return sede, cuenta

    def _clinica(self, nombre, ruc, direccion, distrito, latitud, longitud, telefono, jefe, recepcionistas):
        clinica = Clinica.objects.filter(nombre=nombre, eliminada=False).first()
        if not clinica:
            self.creados["clínicas"] += 1
            clinica = Clinica.objects.create(
                nombre=nombre, ruc=ruc, descripcion="Chequeo general para socios", direccion=direccion,
                departamento="Lima", provincia="Lima", distrito=distrito, latitud=latitud, longitud=longitud,
                telefono=telefono, correo=correo("contacto", nombre.split()[-1]), horario=semana(),
                requisitos=REQUISITOS,
            )
        self._cuenta(*jefe, rol=Rol.ADMINISTRADOR_CLINICA, clinica_id=clinica.pk)
        for recepcionista in recepcionistas:
            self._cuenta(*recepcionista, rol=Rol.RECEPCIONISTA_CLINICA, clinica_id=clinica.pk)

    # Personas
    def _cuenta(self, nombres, apellidos, dni, rol, sede_id=None, clinica_id=None):
        direccion = correo_de(nombres, apellidos)
        cuenta = Administrador.objects.filter(correo=direccion).first()
        if cuenta:
            return cuenta
        self.creados["personal"] += 1
        return Administrador.objects.create_user(
            correo=direccion, password=CONTRASENA, nombres=nombres, apellidos=apellidos,
            dni=self._dni_libre(dni, Administrador.objects.filter(eliminado=False)), rol=rol, sede_id=sede_id,
            clinica_id=clinica_id, activo=True,
        )

    def _socio(self, nombres, apellidos, dni, telefono, sede, plan, registrador, indice):
        direccion = correo_de(nombres, apellidos)
        if Socio.objects.filter(correo=direccion).exists():
            return
        self.creados["socios"] += 1
        # Inicios escalonados (hasta 5 días atrás) para que no venzan todas el mismo día; todas siguen vigentes
        inicio = fechas.hoy() - timedelta(days=indice % 6)
        fin = fechas.fin_por_defecto(inicio, plan.duracion, plan.unidad_duracion)
        socio = Socio.objects.create(
            nombres=nombres, apellidos=apellidos, dni=self._dni_libre(dni, Socio.objects.all()), correo=direccion,
            telefono=telefono, sede_id=sede.pk, plan_id=plan.pk, plan_nombre=plan.nombre, fecha_inicio=inicio,
            fecha_fin=fin,
        )
        Membresia.objects.create(
            socio_id=socio.pk, sede_id=sede.pk, plan_id=plan.pk, plan_nombre=plan.nombre, duracion=plan.duracion,
            unidad_duracion=plan.unidad_duracion, precio=plan.precio, fecha_inicio=inicio, fecha_fin=fin,
            tipo=TipoMembresia.ALTA, registrada_por=registrador.codigo,
            registrada_por_nombre=registrador.nombre_completo,
        )

    @staticmethod
    def _dni_libre(dni, consulta):
        """El DNI de la lista o el siguiente que nadie tenga (por si la base ya tiene uno igual)."""
        numero = int(dni)
        while consulta.filter(dni=f"{numero:08d}").exists():
            numero += 1
        return f"{numero:08d}"
