package com.pikafit.usuario.shared.exception;

/** Textos de error comunes. Son los mismos del panel para que el socio vea mensajes coherentes. */
public final class Mensajes {

    public static final String ERROR_INTERNO = "Ocurrió un error inesperado. Inténtalo nuevamente más tarde.";
    public static final String NO_ENCONTRADO = "El recurso solicitado no existe.";
    public static final String NO_AUTENTICADO = "Debes iniciar sesión para acceder a este recurso.";
    public static final String SIN_PERMISO = "No tienes permisos para realizar esta acción.";
    public static final String DATOS_INVALIDOS = "Algunos datos no son válidos. Revisa los campos indicados.";
    public static final String PETICION_INVALIDA = "El cuerpo de la petición debe ser un JSON válido.";
    public static final String METODO_NO_PERMITIDO = "El método HTTP utilizado no está permitido en este recurso.";
    public static final String ARCHIVO_MUY_GRANDE = "El archivo es demasiado grande.";
    public static final String SERVICIO_NO_DISPONIBLE =
            "Un servicio externo no está disponible en este momento. Inténtalo nuevamente más tarde.";
    public static final String SESION_INVALIDA = "Tu sesión no es válida o ha expirado. Inicia sesión nuevamente.";
    public static final String CUENTA_INACTIVA = "Tu cuenta está desactivada. Comunícate con tu sede.";
    public static final String CHEQUEO_PENDIENTE =
            "Completa tu chequeo general en una clínica afiliada y sube tus resultados para continuar.";
    public static final String DEMASIADAS_SOLICITUDES =
            "Has realizado demasiados intentos. Espera unos minutos e inténtalo de nuevo.";
    public static final String DATO_DUPLICADO = "Ya existe un registro con ese dato. Revisa los campos indicados.";

    private Mensajes() {
    }
}
