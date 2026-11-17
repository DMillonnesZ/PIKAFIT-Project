"""
Índices TTL (Time To Live) de MongoDB: la base borra sola los documentos vencidos, sin tareas programadas.

Mongo revisa los índices TTL cada 60 segundos aproximadamente, así que un documento puede durar hasta un minuto más
de lo indicado: las reglas nunca dependen de que ya se haya borrado (comparan las fechas igual).

- segundos=0: el campo guarda la fecha exacta en que vence cada documento (cada uno decide la suya).
- segundos>0: el documento se borra esa cantidad de segundos después de la fecha del campo (misma vida para todos).
"""

from django.db import migrations


def operacion(coleccion: str, campo: str, nombre: str, segundos: int = 0):
    """Operación de migración que crea (o, al revertir, quita) el índice TTL sobre coleccion.campo."""

    def crear(apps, schema_editor):
        bd = schema_editor.connection.database
        bd[coleccion].create_index(campo, name=nombre, expireAfterSeconds=segundos)

    def quitar(apps, schema_editor):
        bd = schema_editor.connection.database
        if nombre in bd[coleccion].index_information():
            bd[coleccion].drop_index(nombre)

    return migrations.RunPython(crear, quitar)
