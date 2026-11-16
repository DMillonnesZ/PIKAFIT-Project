package com.pikafit.usuario.cuenta.domain.model;

import java.time.Duration;
import java.time.Instant;

/**
 * Cuenta del socio en la app. Se crea al atender la primera solicitud de código (alta en el panel) y queda
 * PENDIENTE hasta que el socio la activa con el código y crea su contraseña. Las reglas viven aquí: el servicio
 * solo orquesta. Modelo del dominio: no sabe cómo ni dónde se guarda (eso es del adaptador de persistencia).
 */
public class CuentaSocio {
    private String id;
    private String socioId;
    // Copia informativa del correo del socio (la fuente es "socios"); se actualiza si el panel lo cambia
    private String correo;
    private EstadoCuenta estado;
    private String contrasenaHash;
    private CodigoVerificacion codigo;
    private Terminos terminos;
    private String googleSub;
    // Cambia al cambiar la contraseña: los tokens de acceso emitidos antes dejan de servir
    private int versionSesion;
    private int intentosFallidos;
    private Instant bloqueadaHasta;
    private Instant activadaEn;
    private Instant ultimoAcceso;
    private Instant fechaCreacion;
    private Instant fechaActualizacion;
    // Versión del registro guardado: evita que dos peticiones a la vez pisen los cambios de la otra
    private Long revision;

    private CuentaSocio() {
    }

    public static CuentaSocio nueva(String socioId, String correo, Instant ahora) {
        CuentaSocio cuenta = new CuentaSocio();
        cuenta.socioId = socioId;
        cuenta.correo = correo;
        cuenta.estado = EstadoCuenta.PENDIENTE;
        cuenta.fechaCreacion = ahora;
        cuenta.fechaActualizacion = ahora;
        return cuenta;
    }

    /** Rearma una cuenta ya guardada (lo usa el adaptador de persistencia). */
    @SuppressWarnings("java:S107")  // es el estado completo de la cuenta
    public static CuentaSocio restaurar(String id, String socioId, String correo, EstadoCuenta estado,
                                        String contrasenaHash, CodigoVerificacion codigo, Terminos terminos,
                                        String googleSub, int versionSesion, int intentosFallidos,
                                        Instant bloqueadaHasta, Instant activadaEn, Instant ultimoAcceso,
                                        Instant fechaCreacion, Instant fechaActualizacion, Long revision) {
        CuentaSocio cuenta = new CuentaSocio();
        cuenta.id = id;
        cuenta.socioId = socioId;
        cuenta.correo = correo;
        cuenta.estado = estado;
        cuenta.contrasenaHash = contrasenaHash;
        cuenta.codigo = codigo;
        cuenta.terminos = terminos;
        cuenta.googleSub = googleSub;
        cuenta.versionSesion = versionSesion;
        cuenta.intentosFallidos = intentosFallidos;
        cuenta.bloqueadaHasta = bloqueadaHasta;
        cuenta.activadaEn = activadaEn;
        cuenta.ultimoAcceso = ultimoAcceso;
        cuenta.fechaCreacion = fechaCreacion;
        cuenta.fechaActualizacion = fechaActualizacion;
        cuenta.revision = revision;
        return cuenta;
    }

    public boolean activa() {
        return estado == EstadoCuenta.ACTIVA;
    }

    /** Reemplaza cualquier código anterior: solo vale el último enviado. */
    public void nuevoCodigo(PropositoCodigo proposito, String hash, Instant ahora, Duration vigencia) {
        codigo = new CodigoVerificacion(proposito, hash, ahora, ahora.plus(vigencia));
        fechaActualizacion = ahora;
    }

    public boolean tieneCodigo(PropositoCodigo proposito) {
        return codigo != null && codigo.getProposito() == proposito;
    }

    /** Cuenta un intento equivocado; al llegar al máximo el código deja de servir. */
    public void codigoEquivocado(int maximo, Instant ahora) {
        codigo.sumarIntento();
        if (codigo.getIntentos() >= maximo) {
            codigo = null;
        }
        fechaActualizacion = ahora;
    }

    public void activar(String hashContrasena, int versionTerminos, Instant ahora) {
        estado = EstadoCuenta.ACTIVA;
        contrasenaHash = hashContrasena;
        terminos = new Terminos(versionTerminos, ahora);
        codigo = null;
        activadaEn = ahora;
        intentosFallidos = 0;
        bloqueadaHasta = null;
        fechaActualizacion = ahora;
    }

    /** Nueva contraseña: cierra todas las sesiones abiertas (por si alguien más la conocía). */
    public void cambiarContrasena(String hashContrasena, Instant ahora) {
        contrasenaHash = hashContrasena;
        codigo = null;
        versionSesion++;
        intentosFallidos = 0;
        bloqueadaHasta = null;
        fechaActualizacion = ahora;
    }

    public void aceptarTerminos(int version, Instant ahora) {
        terminos = new Terminos(version, ahora);
        fechaActualizacion = ahora;
    }

    public boolean debeAceptarTerminos(int versionActual) {
        return terminos == null || terminos.getVersion() < versionActual;
    }

    public boolean bloqueada(Instant ahora) {
        return bloqueadaHasta != null && bloqueadaHasta.isAfter(ahora);
    }

    /** Un intento de acceso fallido; al llegar al máximo se bloquea un tiempo aunque luego acierte. */
    public void accesoFallido(int maximo, Duration bloqueo, Instant ahora) {
        intentosFallidos++;
        if (intentosFallidos >= maximo) {
            bloqueadaHasta = ahora.plus(bloqueo);
            intentosFallidos = 0;
        }
        fechaActualizacion = ahora;
    }

    public void accesoCorrecto(Instant ahora) {
        intentosFallidos = 0;
        bloqueadaHasta = null;
        ultimoAcceso = ahora;
        fechaActualizacion = ahora;
    }

    public void actualizarCorreo(String correoActual, Instant ahora) {
        if (correoActual != null && !correoActual.equals(correo)) {
            correo = correoActual;
            fechaActualizacion = ahora;
        }
    }

    public void vincularGoogle(String sub, Instant ahora) {
        googleSub = sub;
        fechaActualizacion = ahora;
    }

    public String getId() {
        return id;
    }

    public String getSocioId() {
        return socioId;
    }

    public String getCorreo() {
        return correo;
    }

    public EstadoCuenta getEstado() {
        return estado;
    }

    public String getContrasenaHash() {
        return contrasenaHash;
    }

    public CodigoVerificacion getCodigo() {
        return codigo;
    }

    public Terminos getTerminos() {
        return terminos;
    }

    public String getGoogleSub() {
        return googleSub;
    }

    public int getVersionSesion() {
        return versionSesion;
    }

    public Instant getActivadaEn() {
        return activadaEn;
    }

    public Instant getUltimoAcceso() {
        return ultimoAcceso;
    }

    public int getIntentosFallidos() {
        return intentosFallidos;
    }

    public Instant getBloqueadaHasta() {
        return bloqueadaHasta;
    }

    public Instant getFechaCreacion() {
        return fechaCreacion;
    }

    public Instant getFechaActualizacion() {
        return fechaActualizacion;
    }

    public Long getRevision() {
        return revision;
    }
}
