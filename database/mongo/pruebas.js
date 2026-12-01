/*
 * Activa en la app las cuentas de los socios de prueba (correos @correo.test) que creó
 * "python manage.py sembrar_pruebas". La colección cuentas_socio es del back de Usuario y el panel no puede
 * escribirla: por eso este paso va aparte y con el usuario root. Contraseña de todas: Prueba2026*
 *
 *   docker compose exec -T mongo sh -c 'cat > /tmp/pruebas.js' < database/mongo/pruebas.js
 *   docker compose exec mongo sh -c 'mongosh --quiet -u "$MONGO_INITDB_ROOT_USERNAME" \
 *     -p "$MONGO_INITDB_ROOT_PASSWORD" --authenticationDatabase admin "$MONGO_DB" /tmp/pruebas.js'
 *
 * Se puede ejecutar varias veces: solo agrega las cuentas que faltan. Solo para desarrollo, nunca en producción.
 */
const DOMINIO = /@correo\.test$/;
// BCrypt de "Prueba2026*" en el formato del back de Usuario ({bcrypt} + hash)
const CONTRASENA_HASH = '{bcrypt}$2b$10$rJUnyhYbexvezRBYfdvekemkL4PmpFcDi85ZMsbFq0yhHYf8.liMS';
const VERSION_TERMINOS = 1; // usuario.cuenta.version-terminos del back de Usuario

const ahora = new Date();
let activadas = 0;
let socios = 0;
db.socios.find({ correo: DOMINIO }, { correo: 1 }).forEach((socio) => {
    const resultado = db.cuentas_socio.updateOne(
        { socio_id: socio._id },
        {
            $setOnInsert: {
                socio_id: socio._id,
                correo: socio.correo,
                estado: 'ACTIVA',
                contrasena_hash: CONTRASENA_HASH,
                terminos: { version: NumberInt(VERSION_TERMINOS), aceptados_en: ahora },
                version_sesion: NumberInt(0),
                activada_en: ahora,
                fecha_creacion: ahora,
                fecha_actualizacion: ahora,
                revision: NumberLong('0'),
            },
        },
        { upsert: true },
    );
    activadas += resultado.upsertedCount;
    socios += 1;
});

print(`Cuentas de socios de prueba activadas: ${activadas} nuevas (${socios} socios de prueba)`);
