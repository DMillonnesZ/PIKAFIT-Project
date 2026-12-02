/*
 * Activa en la app las cuentas de los socios de prueba (correos @correo.test) que creó
 * "python manage.py sembrar_pruebas" (o sembrar_volumen) y les crea atenciones en las clínicas que tienen
 * recepcionistas: historial de atendidas de los últimos 6 meses y solicitudes pendientes de hoy. cuentas_socio y
 * atenciones_clinica son del back de Usuario y el panel no puede escribirlas: por eso este paso va aparte y con el
 * usuario root. Contraseña de todas: Prueba2026*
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

// --- Atenciones en las clínicas (recepción y socios atendidos) -------------------------------------------------

const ATENDIDAS_POR_CLINICA = 25;
const PENDIENTES_PRIMERA = 12; // la primera clínica con más pendientes, para ver la paginación de la recepción
const PENDIENTES_OTRAS = 3;
const MINUTO = 60 * 1000;
const DIA = 24 * 60 * MINUTO;
const LIMA = -5 * 60 * MINUTO; // Perú no cambia de hora

function codigo() {
    const letras = '0123456789abcdefghijklmnopqrstuvwxyz';
    let texto = '';
    for (let i = 0; i < 15; i += 1) texto += letras[Math.floor(Math.random() * letras.length)];
    return texto;
}

function hashAlAzar() {
    let texto = '';
    for (let i = 0; i < 64; i += 1) texto += Math.floor(Math.random() * 16).toString(16);
    return texto;
}

/** Fin del día en Lima de una fecha (23:59:59.999 hora local). */
function finDelDia(fecha) {
    const local = new Date(fecha.getTime() + LIMA);
    local.setUTCHours(23, 59, 59, 999);
    return new Date(local.getTime() - LIMA);
}

/** Una hora de atención entre las 8 y las 19 (Lima) de hace "dias" días. */
function horaDeAtencion(dias) {
    const local = new Date(ahora.getTime() + LIMA - dias * DIA);
    local.setUTCHours(8 + Math.floor(Math.random() * 11), Math.floor(Math.random() * 60), 0, 0);
    return new Date(local.getTime() - LIMA);
}

const sociosPrueba = db.socios.find({ correo: DOMINIO }, { _id: 1 }).toArray().map((socio) => socio._id);
const recepcionistas = db.administradores.find(
    { rol: 'recepcionista_clinica', eliminado: false, clinica_id: { $ne: null } },
    { codigo: 1, nombres: 1, apellidos: 1, clinica_id: 1 },
).sort({ fecha_creacion: 1 }).toArray();
const porClinica = {};
recepcionistas.forEach((cuenta) => {
    const clave = cuenta.clinica_id.toString();
    (porClinica[clave] = porClinica[clave] || { id: cuenta.clinica_id, cuentas: [] }).cuentas.push(cuenta);
});

let atendidas = 0;
let pendientes = 0;
Object.values(porClinica).forEach((clinica, posicion) => {
    // Historial: si ya lo tiene, no se duplica
    const previas = db.atenciones_clinica.countDocuments({
        clinica_id: clinica.id, estado: 'atendida', socio_id: { $in: sociosPrueba },
    });
    for (let i = previas; i < ATENDIDAS_POR_CLINICA && sociosPrueba.length; i += 1) {
        const atendida = horaDeAtencion(Math.floor(Math.random() * 180) + 1);
        const recepcion = clinica.cuentas[i % clinica.cuentas.length];
        db.atenciones_clinica.insertOne({
            codigo: codigo(),
            socio_id: sociosPrueba[Math.floor(Math.random() * sociosPrueba.length)],
            clinica_id: clinica.id,
            estado: 'atendida',
            creada_en: new Date(atendida.getTime() - (10 + Math.floor(Math.random() * 120)) * MINUTO),
            vence_en: finDelDia(atendida),
            qr: {
                token_hash: hashAlAzar(),
                expira: new Date(atendida.getTime() + 5 * MINUTO),
                generado_por: recepcion.codigo,
                generado_por_nombre: `${recepcion.nombres} ${recepcion.apellidos}`,
            },
            atendida_en: atendida,
        });
        atendidas += 1;
    }
    // Pendientes de hoy: una por socio en todo el sistema (índice único de la app)
    const cupo = posicion === 0 ? PENDIENTES_PRIMERA : PENDIENTES_OTRAS;
    const yaPendientes = db.atenciones_clinica.countDocuments({ clinica_id: clinica.id, estado: 'pendiente' });
    const ocupados = new Set(db.atenciones_clinica.distinct('socio_id', { estado: 'pendiente' }).map(String));
    const libres = sociosPrueba.filter((id) => !ocupados.has(String(id)));
    for (let i = 0; i < cupo - yaPendientes && i < libres.length; i += 1) {
        db.atenciones_clinica.insertOne({
            codigo: codigo(),
            socio_id: libres[i],
            clinica_id: clinica.id,
            estado: 'pendiente',
            creada_en: new Date(ahora.getTime() - (i + 1) * 7 * MINUTO),
            vence_en: finDelDia(ahora),
            qr: null,
            atendida_en: null,
        });
        pendientes += 1;
    }
});

print(`Atenciones de prueba: ${atendidas} atendidas y ${pendientes} pendientes nuevas `
    + `(${Object.keys(porClinica).length} clínicas con recepcionistas)`);
