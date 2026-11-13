package com.pikafit.usuario.cuenta.domain;

import java.time.Duration;
import java.time.Instant;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

/**
 * Cuenta del socio en la app. Se crea al atender la primera solicitud de código (alta en el panel) y queda
 * PENDIENTE hasta que el socio la activa con el código y crea su contraseña. Las reglas viven aquí: el servicio
 * solo orquesta.
 */
@Document("cuentas_socio")
public class CuentaSocio {

    @Id
    private ObjectId id;
    @Indexed(unique = true)
    @Field("socio_id")
    private ObjectId socioId;
    // Copia informativa del correo del socio (la fuente es "socios"); se actualiza si el panel lo cambia
    private String correo;
    private EstadoCuenta estado;
    @Field("contrasena_hash")
    private String contrasenaHash;
    private CodigoVerificacion codigo;
    private Terminos terminos;
    @Indexed(unique = true, sparse = true)
    @Field("google_sub")
    private String googleSub;
    // Cambia al cambiar la contraseña: los tokens de acceso emitidos antes dejan de servir
    @Field("version_sesion")
    private int versionSesion;
    @Field("intentos_fallidos")
    private int intentosFallidos;
    @Field("bloqueada_hasta")
    private Instant bloqueadaHasta;
    @Field("activada_en")
    private Instant activadaEn;
    @Field("ultimo_acceso")
    private Instant ultimoAcceso;
    @Field("fecha_creacion")
    private Instant fechaCreacion;
    @Field("fecha_actualizacion")
    private Instant fechaActualizacion;
    // Evita que dos peticiones a la vez pisen los cambios de la otra (por ejemplo, dos intentos de código)
    @Version
    private Long revision;

    protected CuentaSocio() {
        // para Spring Data
    }

    public static CuentaSocio nueva(ObjectId socioId, String correo, Instant ahora) {
        CuentaSocio cuenta = new CuentaSocio();
        cuenta.socioId = socioId;
        cuenta.correo = correo;
        cuenta.estado = EstadoCuenta.PENDIENTE;
        cuenta.fechaCreacion = ahora;
        cuenta.fechaActualizacion = ahora;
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

    public ObjectId getId() {
        return id;
    }

    public ObjectId getSocioId() {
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
}
