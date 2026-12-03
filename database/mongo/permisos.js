/*
 * Usuarios y permisos de MongoDB de PikaFit (mínimo privilegio). Cada back entra con su propio usuario y solo
 * puede tocar las colecciones que usa:
 *
 *   - Panel (Django, ADMIN_DB_USER): dueño de casi todas las colecciones y de su estructura (migraciones, índices
 *     y validación $jsonSchema). Solo lee cuentas_socio (estado de la cuenta de la app), marca como usados los
 *     pases_socio que lee el lector de la sede, escribe el QR de recepción en atenciones_clinica y no tiene
 *     acceso a los resultados médicos.
 *   - App del socio (Spring Boot, USUARIO_DB_USER): dueña de cuentas_socio, sesiones_socio, intentos_acceso_socio,
 *     pases_socio, atenciones_clinica, resultados_medicos, recomendaciones_socio, perfiles_socio y lecturas_comunicados;
 *     atiende solicitudes_codigo_socio, actualiza el perfil en socios y agrega sus eventos en eventos_seguridad; todo
 *     lo demás solo lo lee. Aplica la validación
 *     $jsonSchema de sus colecciones. No puede crear, borrar ni cambiar la estructura de las del panel.
 *
 * Se ejecuta solo al crear la base (docker-entrypoint-initdb.d). Se puede volver a ejecutar sin romper nada para
 * aplicar los cambios en una base que ya existe (actualiza roles, permisos y contraseñas del .env):
 *
 *   docker compose exec mongo sh -c 'mongosh --quiet -u "$MONGO_INITDB_ROOT_USERNAME" \
 *     -p "$MONGO_INITDB_ROOT_PASSWORD" --authenticationDatabase admin /docker-entrypoint-initdb.d/01-permisos.js'
 *
 * Al agregar una colección (un modelo nuevo en el panel o un documento nuevo en la app), agrégala aquí en la lista
 * de su dueño y vuelve a ejecutar el comando: sin eso, ese back no podrá leerla ni escribirla.
 */
const nombreBd = process.env.MONGO_DB || 'pikafit';
const bd = db.getSiblingDB(nombreBd);

// --- Quién es dueño de qué -------------------------------------------------------------------------------------

/** Colecciones del panel (db_table de los modelos de Django más las propias de Django). */
const DEL_PANEL = [
    // Django
    'django_migrations', 'django_content_type', 'django_session', 'django_admin_log',
    'auth_group', 'auth_group_permissions', 'auth_permission',
    // Cuentas del personal
    'administradores', 'codigos_recuperacion', 'intentos_inicio_sesion',
    // Gimnasio
    'sedes', 'clinicas', 'planes', 'socios', 'membresias', 'solicitudes_codigo_socio', 'asistencias',
    'maquinas', 'opciones_maquina', 'rutinas', 'comunicados',
    // Configuración, auditoría (también eventos_seguridad: bloqueos y límites por IP de los dos backs) y reportes
    'parametros', 'bitacora', 'eventos_seguridad', 'reportes_generados',
];

/** Colecciones de la app del socio (solo las escribe Spring Boot). */
const DE_LA_APP = ['cuentas_socio', 'sesiones_socio', 'intentos_acceso_socio', 'pases_socio',
    'atenciones_clinica', 'resultados_medicos.files', 'resultados_medicos.chunks', 'recomendaciones_socio',
    'perfiles_socio', 'lecturas_comunicados'];

/** Del panel que la app también modifica: atiende las solicitudes de código y el socio edita su perfil. */
const LA_APP_ACTUALIZA = ['socios', 'solicitudes_codigo_socio'];

/** Del panel donde la app solo agrega documentos (no lee, no edita ni borra). */
const LA_APP_AGREGA = ['eventos_seguridad'];

/** Del panel que la app solo lee. */
const LA_APP_LEE = ['sedes', 'clinicas', 'parametros', 'planes', 'membresias', 'maquinas', 'opciones_maquina',
    'rutinas', 'comunicados'];

/** De la app que el panel solo lee (estado de la cuenta del socio). */
const EL_PANEL_LEE = ['cuentas_socio'];

/**
 * De la app que el panel lee y actualiza: marca el pase como usado al registrar la asistencia y escribe el QR que
 * genera la recepción de la clínica en la atención del socio.
 */
const EL_PANEL_ACTUALIZA = ['pases_socio', 'atenciones_clinica'];

// --- Acciones ----------------------------------------------------------------------------------------------------

const DATOS = ['find', 'insert', 'update', 'remove'];
const INDICES = ['createCollection', 'createIndex', 'dropIndex', 'listIndexes', 'collStats'];

function sobre(colecciones, acciones) {
    return colecciones.map((coleccion) => ({ resource: { db: nombreBd, collection: coleccion }, actions: acciones }));
}

/** Acciones sobre la base completa (no sobre los datos de una colección). */
function enLaBase(acciones) {
    return [{ resource: { db: nombreBd, collection: '' }, actions: acciones }];
}

// --- Roles -------------------------------------------------------------------------------------------------------

const ROLES = {
    // Las migraciones crean colecciones e índices nuevos: esas dos acciones van sobre toda la base. Leer y escribir
    // datos, o borrar colecciones, solo en las suyas.
    pikafit_panel: [
        ...enLaBase(['listCollections', 'createCollection', 'createIndex', 'listIndexes', 'dbStats']),
        ...sobre(DEL_PANEL, [...DATOS, ...INDICES, 'collMod', 'dropCollection']),
        ...sobre(EL_PANEL_LEE, ['find', 'listIndexes']),
        ...sobre(EL_PANEL_ACTUALIZA, ['find', 'update']),
    ],
    pikafit_app: [
        ...enLaBase(['listCollections']),
        // collMod: aplica al arrancar la validación ($jsonSchema) de sus propias colecciones
        ...sobre(DE_LA_APP, [...DATOS, ...INDICES, 'collMod']),
        ...sobre(LA_APP_ACTUALIZA, ['find', 'update']),
        ...sobre(LA_APP_AGREGA, ['insert']),
        ...sobre(LA_APP_LEE, ['find']),
    ],
};

function guardarRol(nombre, privilegios) {
    if (bd.getRole(nombre)) {
        bd.updateRole(nombre, { privileges: privilegios, roles: [] });
    } else {
        bd.createRole({ role: nombre, privileges: privilegios, roles: [] });
    }
}

/** Crea el usuario o, si ya existe, le deja solo estos roles y la contraseña del .env. */
function guardarUsuario(usuario, clave, roles) {
    if (!usuario || !clave) {
        throw new Error('Falta el usuario o la contraseña en el .env');
    }
    if (bd.getUser(usuario)) {
        bd.updateUser(usuario, { pwd: clave, roles });
    } else {
        bd.createUser({ user: usuario, pwd: clave, roles });
    }
}

Object.entries(ROLES).forEach(([nombre, privilegios]) => guardarRol(nombre, privilegios));

guardarUsuario(process.env.ADMIN_DB_USER, process.env.ADMIN_DB_PASSWORD, [
    { role: 'pikafit_panel', db: nombreBd },
    // Base temporal que crea "manage.py test" y borra al terminar: ahí el panel lo controla todo
    { role: 'dbOwner', db: 'test_' + nombreBd },
]);
guardarUsuario(process.env.USUARIO_DB_USER, process.env.USUARIO_DB_PASSWORD, [
    { role: 'pikafit_app', db: nombreBd },
]);

print(`Permisos aplicados en "${nombreBd}": ${process.env.ADMIN_DB_USER} → pikafit_panel, `
    + `${process.env.USUARIO_DB_USER} → pikafit_app`);
