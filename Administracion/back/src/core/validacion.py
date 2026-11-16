"""
Validación en la base ($jsonSchema) de las colecciones del panel que también lee la app del socio (Spring Boot).

Cada esquema es el contrato entre los dos backs: los campos que la app lee, su tipo y los valores posibles. MongoDB
rechaza cualquier escritura que no lo cumpla, venga del panel, de la app o de alguien conectado a la base. Solo se
describen los campos del contrato: el panel puede guardar otros campos propios sin tocar el esquema.

validationLevel "moderate": los documentos nuevos y los que ya cumplen se validan siempre; un documento antiguo que
no cumple se puede seguir editando (para corregirlo), así un cambio de esquema nunca bloquea datos ya guardados.

Para cambiar un esquema: se edita aquí (o en el esquemas.py de la app) y se crea una migración nueva con
validacion.operacion(...) para que se vuelva a aplicar.
"""

from django.db import migrations

CODIGO = {"bsonType": "string", "pattern": "^[0-9a-z]{15}$"}
TEXTO = {"bsonType": "string"}
TEXTO_NO_VACIO = {"bsonType": "string", "minLength": 1}
BOOLEANO = {"bsonType": "bool"}
FECHA = {"bsonType": "date"}
FECHA_O_NULO = {"bsonType": ["date", "null"]}
ID = {"bsonType": "objectId"}
ID_O_NULO = {"bsonType": ["objectId", "null"]}
ENTERO = {"bsonType": ["int", "long"]}
NUMERO_O_NULO = {"bsonType": ["double", "int", "long", "decimal", "null"]}
LATITUD = {**NUMERO_O_NULO, "minimum": -90, "maximum": 90}
LONGITUD = {**NUMERO_O_NULO, "minimum": -180, "maximum": 180}
DINERO = {"bsonType": "decimal"}
LISTA_DE_TEXTOS = {"bsonType": "array", "items": TEXTO}


def opciones(*valores) -> dict:
    return {"bsonType": "string", "enum": list(valores)}


def esquema(requeridos: list[str], propiedades: dict, descripcion: str) -> dict:
    return {"bsonType": "object", "title": descripcion, "required": requeridos, "properties": propiedades}


def operacion(esquemas: dict[str, dict]):
    """Operación de migración que aplica (o, al revertir, quita) los esquemas {colección: esquema}."""

    def aplicar(apps, schema_editor):
        bd = schema_editor.connection.database
        existentes = set(bd.list_collection_names())
        for coleccion, contrato in esquemas.items():
            if coleccion not in existentes:
                bd.create_collection(coleccion)
            bd.command("collMod", coleccion, validator={"$jsonSchema": contrato}, validationLevel="moderate",
                       validationAction="error")

    def quitar(apps, schema_editor):
        bd = schema_editor.connection.database
        existentes = set(bd.list_collection_names())
        for coleccion in esquemas:
            if coleccion in existentes:
                bd.command("collMod", coleccion, validator={}, validationLevel="off")

    return migrations.RunPython(aplicar, quitar)
