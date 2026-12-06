"""
Categoría y grupo muscular pasan a un catálogo editable desde el panel (colección opciones_maquina), la máquina
gana grupos musculares secundarios y su nivel de impacto. Las máquinas ya registradas se convierten solas.
"""
import django.utils.timezone
import django_mongodb_backend.fields
from django.db import migrations, models

import core.identificadores
from core.identificadores import slugificar

CATEGORIAS = (
    ("Cardio", "Caminadoras, elípticas, bicicletas y remos"),
    ("Fuerza guiada", "Máquinas de placas: prensa, extensiones, jalón"),
    ("Poleas / multifunción", "Cruce de poleas y polea dual ajustable"),
    ("Peso libre y racks", "Jaula, Smith y bancos olímpicos"),
    ("Funcional", "Cajones, trineos, TRX y kettlebells"),
)
GRUPOS = (
    ("Pecho", ""),
    ("Espalda", ""),
    ("Hombros", ""),
    ("Brazos", "Bíceps y tríceps"),
    ("Piernas", "Cuádriceps, isquiotibiales y pantorrillas"),
    ("Glúteos", ""),
    ("Core", "Abdomen y zona lumbar"),
    ("Cuerpo completo", "Cardio y funcional"),
)
# Valores fijos de la versión anterior → nombre en el catálogo e impacto por defecto
CATEGORIA_ANTERIOR = {"cardio": ("Cardio", "moderado"), "fuerza": ("Fuerza guiada", "bajo"),
                      "funcional": ("Funcional", "alto")}
GRUPO_ANTERIOR = {"pecho": "Pecho", "espalda": "Espalda", "hombros": "Hombros", "brazos": "Brazos",
                  "piernas": "Piernas", "gluteos": "Glúteos", "core": "Core", "cuerpo_completo": "Cuerpo completo"}


def sembrar_catalogo(apps, schema_editor):
    OpcionMaquina = apps.get_model("maquinas", "OpcionMaquina")
    for tipo, lista in (("categoria", CATEGORIAS), ("grupo_muscular", GRUPOS)):
        for orden, (nombre, descripcion) in enumerate(lista, start=1):
            if not OpcionMaquina.objects.filter(tipo=tipo, clave=slugificar(nombre)).exists():
                OpcionMaquina.objects.create(tipo=tipo, nombre=nombre, clave=slugificar(nombre),
                                             descripcion=descripcion, orden=orden)


def convertir_maquinas(apps, schema_editor):
    OpcionMaquina = apps.get_model("maquinas", "OpcionMaquina")
    Maquina = apps.get_model("maquinas", "Maquina")

    def opcion(tipo, nombre):
        return OpcionMaquina.objects.get(tipo=tipo, clave=slugificar(nombre)).pk

    for maquina in Maquina.objects.all():
        nombre_categoria, impacto = CATEGORIA_ANTERIOR.get(maquina.categoria, ("Fuerza guiada", "bajo"))
        maquina.categoria_id = opcion("categoria", nombre_categoria)
        maquina.grupo_principal_id = opcion("grupo_muscular", GRUPO_ANTERIOR.get(maquina.grupo_muscular,
                                                                                 "Cuerpo completo"))
        maquina.impacto = impacto
        maquina.save(update_fields=["categoria_id", "grupo_principal_id", "impacto"])


class Migration(migrations.Migration):

    dependencies = [
        ("maquinas", "0001_inicial"),
    ]

    operations = [
        migrations.CreateModel(
            name="OpcionMaquina",
            fields=[
                (
                    "id",
                    django_mongodb_backend.fields.ObjectIdAutoField(
                        auto_created=True, primary_key=True, serialize=False, verbose_name="ID"
                    ),
                ),
                (
                    "codigo",
                    models.CharField(
                        default=core.identificadores.generar_codigo, editable=False, max_length=15, unique=True
                    ),
                ),
                (
                    "tipo",
                    models.CharField(
                        choices=[("categoria", "categoría"), ("grupo_muscular", "grupo muscular")], max_length=15
                    ),
                ),
                ("nombre", models.CharField(max_length=40)),
                ("clave", models.CharField(max_length=60)),
                ("descripcion", models.CharField(blank=True, default="", max_length=80)),
                ("activa", models.BooleanField(default=True)),
                ("orden", models.PositiveIntegerField(default=0)),
                ("fecha_creacion", models.DateTimeField(default=django.utils.timezone.now)),
                ("fecha_actualizacion", models.DateTimeField(default=django.utils.timezone.now)),
            ],
            options={
                "verbose_name": "opción de máquina",
                "verbose_name_plural": "opciones de máquina",
                "db_table": "opciones_maquina",
            },
        ),
        migrations.RunPython(sembrar_catalogo, migrations.RunPython.noop),
        migrations.AddField(
            model_name="maquina",
            name="categoria_id",
            field=django_mongodb_backend.fields.ObjectIdField(null=True),
        ),
        migrations.AddField(
            model_name="maquina",
            name="grupo_principal_id",
            field=django_mongodb_backend.fields.ObjectIdField(null=True),
        ),
        migrations.AddField(
            model_name="maquina",
            name="grupos_secundarios_ids",
            field=django_mongodb_backend.fields.ArrayField(
                base_field=django_mongodb_backend.fields.ObjectIdField(), blank=True, default=list, size=None
            ),
        ),
        migrations.AddField(
            model_name="maquina",
            name="impacto",
            field=models.CharField(
                choices=[("bajo", "Bajo impacto"), ("moderado", "Impacto moderado"), ("alto", "Alto impacto")],
                default="bajo",
                max_length=10,
            ),
        ),
        migrations.RunPython(convertir_maquinas, migrations.RunPython.noop),
        migrations.RemoveField(model_name="maquina", name="categoria"),
        migrations.RemoveField(model_name="maquina", name="grupo_muscular"),
        migrations.AlterField(
            model_name="maquina",
            name="categoria_id",
            field=django_mongodb_backend.fields.ObjectIdField(),
        ),
        migrations.AlterField(
            model_name="maquina",
            name="grupo_principal_id",
            field=django_mongodb_backend.fields.ObjectIdField(),
        ),
    ]
