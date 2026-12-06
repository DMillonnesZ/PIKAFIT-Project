package com.pikafit.usuario;

import com.pikafit.usuario.clinica.application.port.ProveedorRutas;
import com.pikafit.usuario.clinica.domain.model.Coordenadas;
import com.pikafit.usuario.clinica.domain.model.Maniobra;
import com.pikafit.usuario.clinica.domain.model.ModoViaje;
import com.pikafit.usuario.clinica.domain.model.Ruta;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Servicio de rutas de mentira: sale por Avenida Arequipa hacia el sur, gira a la derecha en Avenida José Pardo y
 * llega con la clínica a la izquierda. En auto 2.4 km en 8 minutos; a pie 2.1 km en 28 minutos.
 */
public class RutasDePrueba implements ProveedorRutas {

    private final List<Coordenadas> origenes = new ArrayList<>();
    private boolean caido;

    @Override
    public Optional<Ruta> calcular(ModoViaje modo, Coordenadas origen, Coordenadas destino) {
        origenes.add(origen);
        if (caido || modo == ModoViaje.TRANSPORTE) {
            return Optional.empty();  // como OSRM: sin transporte público
        }
        boolean auto = modo == ModoViaje.AUTO;
        List<Maniobra> maniobras = List.of(
                new Maniobra("depart", null, "Avenida Arequipa", auto ? 1600 : 1300, null, 182),
                new Maniobra("turn", "right", "Avenida José Pardo", 650, null, 270),
                new Maniobra("new name", "straight", "Avenida José Pardo", 150, null, 270),
                new Maniobra("arrive", "left", "", 0, null, 0));
        return Optional.of(new Ruta(auto ? 2400 : 2100, auto ? 470 : 1650, List.of(origen, destino), maniobras));
    }

    /** El servicio deja de responder. */
    public void caer() {
        caido = true;
    }

    /** Desde dónde se pidió cada ruta. */
    public List<Coordenadas> origenes() {
        return List.copyOf(origenes);
    }

    void reiniciar() {
        caido = false;
        origenes.clear();
    }
}
