package com.pikafit.usuario.cuenta.infrastructure.persistence.mapper;

import com.pikafit.usuario.cuenta.domain.model.CodigoVerificacion;
import com.pikafit.usuario.cuenta.domain.model.CuentaSocio;
import com.pikafit.usuario.cuenta.domain.model.EstadoCuenta;
import com.pikafit.usuario.cuenta.domain.model.PropositoCodigo;
import com.pikafit.usuario.cuenta.domain.model.SesionSocio;
import com.pikafit.usuario.cuenta.domain.model.SolicitudCodigo;
import com.pikafit.usuario.cuenta.domain.model.Terminos;
import com.pikafit.usuario.cuenta.infrastructure.persistence.document.CuentaSocioDocument;
import com.pikafit.usuario.cuenta.infrastructure.persistence.document.CuentaSocioDocument.CodigoDocument;
import com.pikafit.usuario.cuenta.infrastructure.persistence.document.CuentaSocioDocument.TerminosDocument;
import com.pikafit.usuario.cuenta.infrastructure.persistence.document.SesionSocioDocument;
import com.pikafit.usuario.cuenta.infrastructure.persistence.document.SolicitudCodigoDocument;
import org.bson.types.ObjectId;

/** Traduce entre los documentos de Mongo y el modelo del dominio de la cuenta, en los dos sentidos. */
public final class CuentaDocumentMapper {

    private CuentaDocumentMapper() {
    }

    public static CuentaSocio aDominio(CuentaSocioDocument d) {
        CodigoDocument c = d.getCodigo();
        TerminosDocument t = d.getTerminos();
        return CuentaSocio.restaurar(
                texto(d.getId()), texto(d.getSocioId()), d.getCorreo(), EstadoCuenta.valueOf(d.getEstado()),
                d.getContrasenaHash(),
                c == null ? null : CodigoVerificacion.restaurar(PropositoCodigo.valueOf(c.proposito()), c.hash(),
                        c.intentos(), c.enviadoEn(), c.venceEn()),
                t == null ? null : new Terminos(t.version(), t.aceptadosEn()),
                d.getGoogleSub(), d.getVersionSesion(), d.getIntentosFallidos(), d.getBloqueadaHasta(),
                d.getActivadaEn(), d.getUltimoAcceso(), d.getFechaCreacion(), d.getFechaActualizacion(),
                d.getRevision());
    }

    public static CuentaSocioDocument aDocumento(CuentaSocio cuenta) {
        CodigoVerificacion c = cuenta.getCodigo();
        Terminos t = cuenta.getTerminos();
        return new CuentaSocioDocument(
                id(cuenta.getId()), id(cuenta.getSocioId()), cuenta.getCorreo(), cuenta.getEstado().name(),
                cuenta.getContrasenaHash(),
                c == null ? null : new CodigoDocument(c.getProposito().name(), c.getHash(), c.getIntentos(),
                        c.getEnviadoEn(), c.getVenceEn()),
                t == null ? null : new TerminosDocument(t.getVersion(), t.getAceptadosEn()),
                cuenta.getGoogleSub(), cuenta.getVersionSesion(), cuenta.getIntentosFallidos(),
                cuenta.getBloqueadaHasta(), cuenta.getActivadaEn(), cuenta.getUltimoAcceso(),
                cuenta.getFechaCreacion(), cuenta.getFechaActualizacion(), cuenta.getRevision());
    }

    public static SesionSocio aDominio(SesionSocioDocument d) {
        return new SesionSocio(texto(d.getId()), texto(d.getCuentaId()), d.getTokenHash(), d.getCreadaEn(),
                d.getExpiraEn(), d.getRevocadaEn());
    }

    public static SesionSocioDocument aDocumento(SesionSocio sesion) {
        return new SesionSocioDocument(id(sesion.getId()), id(sesion.getCuentaId()), sesion.getTokenHash(),
                sesion.getCreadaEn(), sesion.getExpiraEn(), sesion.getRevocadaEn());
    }

    public static SolicitudCodigo aDominio(SolicitudCodigoDocument d) {
        return new SolicitudCodigo(texto(d.getId()), texto(d.getSocioId()), d.getMotivo(), d.getFechaSolicitud());
    }

    static String texto(ObjectId id) {
        return id == null ? null : id.toHexString();
    }

    /** null para lo nuevo: Mongo le asigna su id al guardarlo. */
    static ObjectId id(String texto) {
        return texto == null ? null : new ObjectId(texto);
    }
}
