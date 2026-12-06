package com.pikafit.usuario.shared.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * URL de las fotos que guarda y sirve el panel (rutas públicas RutasApi.ARCHIVOS_PANEL/<carpeta>/<archivo>): clínicas,
 * sedes, planes, máquinas y comunicados. La app las muestra tal cual.
 */
@Component
public class ArchivosPanel {

    private final String base;

    ArchivosPanel(@Value("${app.archivos.url-base}") String urlBase) {
        this.base = urlBase.replaceAll("/+$", "") + RutasApi.ARCHIVOS_PANEL + "/";
    }

    /** null si no hay foto: la app muestra su imagen por defecto. */
    public String url(String carpeta, String archivo) {
        return archivo == null || archivo.isBlank() ? null : base + carpeta + "/" + archivo;
    }
}
