package com.pikafit.usuario.clinica.infrastructure.web.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** El texto del QR que la recepción muestra en la pantalla del panel. */
public record EscaneoAtencionRequest(
        @NotBlank(message = "Escanea el QR que te muestran en la recepción.") @Size(max = 200) String qr) {
}
