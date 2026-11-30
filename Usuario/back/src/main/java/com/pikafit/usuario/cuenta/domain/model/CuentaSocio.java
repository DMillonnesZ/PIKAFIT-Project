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
    // Correo con el que se activó la cuenta (la fuente es "socios"). Si el panel lo cambia, la cuenta activa deja de
    // servir hasta que el socio la active de nuevo con el código que le llega al correo nuevo
    private String correo;
    private EstadoCuenta estado;
    private String contrasenaHash;
    private CodigoVerificacion codigo;
    private Terminos terminos;
    private String googleSub;
    // Cambia al cambiar la contraseña: los tokens de acceso emitidos antes dejan de servir
    private int versionSesion;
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
                                        String googleSub, int versionSesion, Instant activadaEn, Instant ultimoAcceso,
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

    /**
     * El correo con el que se activó sigue siendo el del socio. Si el panel lo cambió, la cuenta no sirve para entrar
     * (ni las sesiones abiertas) hasta activarla de nuevo. Las cuentas sin correo guardado se dan por vigentes.
     */
    public boolean correoVigente(String correoSocio) {
        return correo == null || correo.equals(correoSocio);
    }

    /** Activa y con el mismo correo que tiene hoy el socio: puede entrar. */
    public boolean usable(String correoSocio) {
        return activa() && correoVigente(correoSocio);
    }

    /**
     * El panel cambió el correo de una cuenta ya activada: vuelve a quedar pendiente con el correo nuevo. Se borran la
     * contraseña y la cuenta de Google vinculada (eran del correo anterior) y se cierran todas las sesiones.
     */
    public void reiniciarPorCambioDeCorreo(String correoNuevo, Instant ahora) {
        estado = EstadoCuenta.PENDIENTE;
        correo = correoNuevo;
        contrasenaHash = null;
        googleSub = null;
        codigo = null;
        activadaEn = null;
        versionSesion++;
        fechaActualizacion = ahora;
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
        fechaActualizacion = ahora;
    }

    /** Nueva contraseña: cierra todas las sesiones abiertas (por si alguien más la conocía). */
    public void cambiarContrasena(String hashContrasena, Instant ahora) {
        contrasenaHash = hashContrasena;
        codigo = null;
        versionSesion++;
        fechaActualizacion = ahora;
    }

    public void aceptarTerminos(int version, Instant ahora) {
        terminos = new Terminos(version, ahora);
        fechaActualizacion = ahora;
    }

    public boolean debeAceptarTerminos(int versionActual) {
        return terminos == null || terminos.getVersion() < versionActual;
    }

    public void accesoCorrecto(Instant ahora) {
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
