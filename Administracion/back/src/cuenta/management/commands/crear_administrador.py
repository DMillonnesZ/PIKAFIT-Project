"""Comando para crear cuentas del personal en entornos de desarrollo y pruebas."""
import getpass

from bson import ObjectId
from bson.errors import InvalidId
from django.contrib.auth.password_validation import validate_password
from django.core.exceptions import ValidationError
from django.core.management.base import BaseCommand, CommandError

from cuenta.persistencia.models import Administrador
from cuenta.aplicacion.alcance import cargo_de
from cuenta.dominio.roles import Rol


class Command(BaseCommand):
    help = (
        "Crea una cuenta del personal. La contraseña se pide por teclado y solo se guarda su hash. Con el rol del "
        "gimnasio crea al gerente general (hay uno solo); los jefes de sede se registran desde Personal."
    )

    def add_arguments(self, parser):
        parser.add_argument("--correo", required=True)
        parser.add_argument("--nombres", required=True)
        parser.add_argument("--apellidos", required=True)
        parser.add_argument("--rol", required=True, choices=Rol.values)
        parser.add_argument("--clinica-id", dest="clinica_id", help="Id de la clínica (24 caracteres hexadecimales)")
        parser.add_argument("--inactivo", action="store_true", help="Crea la cuenta desactivada")

    def handle(self, *args, **opciones):
        gerente = opciones["rol"] == Rol.ADMINISTRADOR_GIMNASIO
        if gerente and Administrador.objects.filter(gerente_general=True, eliminado=False).exists():
            raise CommandError("Ya hay un gerente general. Registra a los jefes de sede desde Personal en el panel.")
        clinica_id = self._clinica_id(opciones["clinica_id"])
        contrasena = self._pedir_contrasena()

        try:
            validate_password(contrasena)
            administrador = Administrador.objects.create_user(
                correo=opciones["correo"],
                password=contrasena,
                nombres=opciones["nombres"],
                apellidos=opciones["apellidos"],
                rol=opciones["rol"],
                gerente_general=gerente,
                clinica_id=clinica_id,
                activo=not opciones["inactivo"],
            )
        except ValidationError as error:
            raise CommandError(" ".join(error.messages))

        estado = "inactiva" if opciones["inactivo"] else "activa"
        cargo = cargo_de(administrador).label
        self.stdout.write(self.style.SUCCESS(
            f"Cuenta {estado} creada: {administrador.correo} · {cargo} · {administrador.identificador}"
        ))

    # Utilidades internas
    def _clinica_id(self, valor):
        if not valor:
            return None
        try:
            clinica_id = ObjectId(valor)
        except InvalidId:
            raise CommandError("El id de la clínica debe tener 24 caracteres hexadecimales.")
        from clinicas.persistencia.models import Clinica  # import tardío: clinicas también usa cuenta

        # La cuenta debe quedar ligada a una clínica real y activa (si no, aparecería con una clínica inexistente)
        if not Clinica.objects.filter(pk=clinica_id, eliminada=False, activa=True).exists():
            raise CommandError("No hay una clínica activa con ese id. Regístrala primero en Clínicas.")
        return clinica_id

    def _pedir_contrasena(self):
        contrasena = getpass.getpass("Contraseña: ")
        if contrasena != getpass.getpass("Repite la contraseña: "):
            raise CommandError("Las contraseñas no coinciden.")
        return contrasena