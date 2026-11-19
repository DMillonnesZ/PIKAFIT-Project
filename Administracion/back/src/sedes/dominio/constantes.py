"""Datos fijos del módulo sedes."""

# Departamentos del Perú (y la Provincia Constitucional del Callao), en orden alfabético.
# Son los mismos de datos/ubigeo.json, que además tiene sus provincias y distritos
DEPARTAMENTOS = (
    "Amazonas", "Áncash", "Apurímac", "Arequipa", "Ayacucho", "Cajamarca", "Callao", "Cusco", "Huancavelica",
    "Huánuco", "Ica", "Junín", "La Libertad", "Lambayeque", "Lima", "Loreto", "Madre de Dios", "Moquegua", "Pasco",
    "Piura", "Puno", "San Martín", "Tacna", "Tumbes", "Ucayali",
)

# Foto del local: formatos que se aceptan al subirla; se guarda siempre como WebP sin metadatos
FORMATOS_FOTO = {"JPEG", "PNG", "WEBP"}
LADO_MAXIMO_FOTO = 1600  # px: suficiente para la tarjeta y el detalle, y liviana para la app del socio
CALIDAD_FOTO = 85
CARPETA_FOTOS = "sedes"
