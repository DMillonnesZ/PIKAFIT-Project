package com.pikafit.usuario.shared.web;

/**
 * Rutas de la API, escritas una sola vez. Los controladores las usan en sus @RequestMapping y la seguridad (rutas
 * públicas, espacio del socio y límite por IP) las toma de aquí: una ruta no puede cambiar en un lado y no en el otro.
 */
public final class RutasApi {

    public static final String BASE = "/api/v1";

    // Cuenta: lo único público (activar, entrar, renovar y recuperar)
    public static final String AUTH = BASE + "/auth";
    public static final String AUTH_SESION = AUTH + "/sesion";
    public static final String AUTH_SESION_GOOGLE = AUTH_SESION + "/google";
    public static final String AUTH_RENOVACION = AUTH_SESION + "/renovacion";
    public static final String AUTH_CIERRE = AUTH_SESION + "/cierre";
    public static final String AUTH_ACTIVACION = AUTH + "/activacion";
    public static final String AUTH_ACTIVACION_VERIFICACION = AUTH_ACTIVACION + "/verificacion";
    public static final String AUTH_RECUPERACION = AUTH + "/recuperacion";
    public static final String AUTH_RECUPERACION_VERIFICACION = AUTH_RECUPERACION + "/verificacion";
    public static final String AUTH_RECUPERACION_CONTRASENA = AUTH_RECUPERACION + "/contrasena";

    // Con sesión: el chequeo general y lo del gimnasio
    public static final String SESION = BASE + "/sesion";
    public static final String INICIO = BASE + "/inicio";
    public static final String SEDES = BASE + "/sedes";
    public static final String PLANES = BASE + "/planes";
    public static final String MEMBRESIA = BASE + "/membresia";
    public static final String MAQUINAS = BASE + "/maquinas";
    public static final String CLINICAS = BASE + "/clinicas";
    public static final String ATENCION = BASE + "/atencion";
    public static final String RESULTADOS = BASE + "/resultados";
    public static final String COMUNICADOS = BASE + "/comunicados";

    // Espacio del socio: además de la sesión, piden el chequeo completo
    public static final String PASE = BASE + "/pase";
    public static final String RUTINAS = BASE + "/rutinas";
    public static final String RECOMENDACION = RUTINAS + "/recomendacion";
    public static final String COACH = BASE + "/coach";
    public static final String SOCIO = BASE + "/socios/yo";

    /** Fotos que guarda y sirve el panel (las sirve el back de Administración). */
    public static final String ARCHIVOS_PANEL = BASE + "/archivos";

    private RutasApi() {
    }
}
