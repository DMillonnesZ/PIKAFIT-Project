package com.pikafit.usuario.shared;

import static org.assertj.core.api.Assertions.assertThat;

import com.pikafit.usuario.shared.util.Identificadores;
import org.junit.jupiter.api.Test;

/** Mismo formato de identificador público que el panel. */
class IdentificadoresTests {

    @Test
    void armaElSlugComoDjango() {
        assertThat(Identificadores.armar("9pakwkgwc2asnbr", "PikaFit Miraflores"))
                .isEqualTo("pikafit-miraflores-9pakwkgwc2asnbr");
        assertThat(Identificadores.armar("9pakwkgwc2asnbr", "José", "Ñúñez")).isEqualTo("jose-nunez-9pakwkgwc2asnbr");
        assertThat(Identificadores.armar("9pakwkgwc2asnbr", "")).isEqualTo("9pakwkgwc2asnbr");
    }

    @Test
    void extraeElCodigo() {
        assertThat(Identificadores.extraerCodigo("pikafit-miraflores-9pakwkgwc2asnbr")).contains("9pakwkgwc2asnbr");
        assertThat(Identificadores.extraerCodigo("no-valido")).isEmpty();
    }
}
