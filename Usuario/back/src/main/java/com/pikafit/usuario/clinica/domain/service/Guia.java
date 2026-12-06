package com.pikafit.usuario.clinica.domain.service;

import com.pikafit.usuario.clinica.domain.model.Clinica;
import java.util.ArrayList;
import java.util.List;

/** Guía del chequeo general que ve el socio, igual que en el panel (clinicas/dominio/constantes.py). */
public final class Guia {

    /** Primer paso de toda guía: lo agrega el sistema, no lo guarda ni lo edita el panel. */
    public static final String PASO_QR = "Pide tu atención en PikaFit, da tu DNI en recepción y escanea con la app el "
            + "QR que te muestren.";

    private Guia() {
    }

    public static List<String> de(Clinica clinica) {
        List<String> pasos = new ArrayList<>();
        pasos.add(PASO_QR);
        pasos.addAll(clinica.getRequisitos());
        return List.copyOf(pasos);
    }
}
