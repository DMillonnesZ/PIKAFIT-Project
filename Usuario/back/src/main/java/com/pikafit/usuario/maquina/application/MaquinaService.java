package com.pikafit.usuario.maquina.application;

import com.pikafit.usuario.maquina.domain.Maquina;
import com.pikafit.usuario.maquina.domain.MaquinaRepository;
import com.pikafit.usuario.maquina.domain.OpcionMaquina;
import com.pikafit.usuario.maquina.domain.OpcionMaquinaRepository;
import com.pikafit.usuario.shared.exception.NoEncontradoException;
import com.pikafit.usuario.shared.exception.OperacionNoPermitidaException;
import com.pikafit.usuario.shared.util.Identificadores;
import java.text.Collator;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Service;

/** Máquinas operativas de la sede del socio, con los nombres de su categoría y grupos musculares. */
@Service
public class MaquinaService {

    /** Lo que lleva el QR pegado en cada máquina; el panel lo genera igual (maquinas/constantes.py). */
    public static final String PREFIJO_QR = "pikafit:maquina:";
    private static final Collator ORDEN_ALFABETICO = Collator.getInstance(Locale.forLanguageTag("es-PE"));

    private final MaquinaRepository maquinas;
    private final OpcionMaquinaRepository opciones;

    MaquinaService(MaquinaRepository maquinas, OpcionMaquinaRepository opciones) {
        this.maquinas = maquinas;
        this.opciones = opciones;
    }

    /** Opcionalmente filtradas por el identificador de una categoría o de un grupo muscular. */
    public MaquinasDeLaSede listar(String sedeId, String categoria, String grupo) {
        if (sedeId == null || !ObjectId.isValid(sedeId)) {
            return new MaquinasDeLaSede(List.of(), List.of(), List.of());
        }
        List<Maquina> operativas = maquinas.findBySedeIdAndEstadoAndEliminadaFalse(new ObjectId(sedeId),
                Maquina.OPERATIVA);
        Map<ObjectId, OpcionMaquina> catalogo = catalogoDe(operativas);
        List<MaquinaVista> todas = operativas.stream()
                .map(maquina -> vista(maquina, catalogo))
                .sorted(Comparator.comparing(vista -> vista.maquina().getNombre(), ORDEN_ALFABETICO))
                .toList();
        List<OpcionMaquina> categorias = usadas(todas.stream().map(MaquinaVista::categoria));
        List<OpcionMaquina> grupos = usadas(todas.stream().flatMap(vista -> vista.grupos().stream()));
        List<MaquinaVista> filtradas = todas.stream()
                .filter(vista -> categoria == null || categoria.isBlank()
                        || (vista.categoria() != null && identificador(vista.categoria()).equals(categoria)))
                .filter(vista -> grupo == null || grupo.isBlank()
                        || vista.grupos().stream().anyMatch(opcion -> identificador(opcion).equals(grupo)))
                .toList();
        return new MaquinasDeLaSede(filtradas, categorias, grupos);
    }

    /** La máquina del QR escaneado: debe ser de la sede del socio y estar operativa. */
    public MaquinaVista porQr(String sedeId, String codigoQr) {
        String token = codigoQr == null ? "" : codigoQr.strip();
        if (token.startsWith(PREFIJO_QR)) {
            token = token.substring(PREFIJO_QR.length());
        }
        Maquina maquina = token.isEmpty() ? null : maquinas.findByQrToken(token)
                .filter(encontrada -> !encontrada.isEliminada()).orElse(null);
        if (maquina == null) {
            throw new NoEncontradoException("Este código QR no corresponde a una máquina de PikaFit.");
        }
        if (!Objects.equals(maquina.getSedeId() == null ? null : maquina.getSedeId().toHexString(), sedeId)) {
            throw new NoEncontradoException("Esta máquina no es de tu sede.");
        }
        if (!maquina.operativa()) {
            throw new OperacionNoPermitidaException("Esta máquina no está disponible por ahora.");
        }
        return vista(maquina, catalogoDe(List.of(maquina)));
    }

    public static String identificador(OpcionMaquina opcion) {
        return Identificadores.armar(opcion.getCodigo(), opcion.getNombre());
    }

    private Map<ObjectId, OpcionMaquina> catalogoDe(List<Maquina> lista) {
        Set<ObjectId> ids = new HashSet<>();
        lista.forEach(maquina -> {
            if (maquina.getCategoriaId() != null) {
                ids.add(maquina.getCategoriaId());
            }
            ids.addAll(maquina.getGruposIds());
        });
        return ids.isEmpty() ? Map.of() : opciones.findByIdIn(ids).stream()
                .collect(Collectors.toMap(OpcionMaquina::getId, Function.identity()));
    }

    private static MaquinaVista vista(Maquina maquina, Map<ObjectId, OpcionMaquina> catalogo) {
        return new MaquinaVista(maquina, catalogo.get(maquina.getCategoriaId()),
                maquina.getGruposIds().stream().map(catalogo::get).filter(Objects::nonNull)
                        .sorted(Comparator.comparingInt(OpcionMaquina::getOrden)).toList());
    }

    /** Opciones que usa al menos una máquina, sin repetir, en el orden del catálogo del panel. */
    private static List<OpcionMaquina> usadas(Stream<OpcionMaquina> opcionesUsadas) {
        return opcionesUsadas.filter(Objects::nonNull)
                .collect(Collectors.toMap(OpcionMaquina::getId, Function.identity(), (a, b) -> a))
                .values().stream()
                .sorted(Comparator.comparingInt(OpcionMaquina::getOrden)
                        .thenComparing(OpcionMaquina::getNombre, ORDEN_ALFABETICO))
                .toList();
    }

    public record MaquinaVista(Maquina maquina, OpcionMaquina categoria, List<OpcionMaquina> grupos) {
    }

    /** Las máquinas (ya filtradas) y las categorías y grupos disponibles para filtrar. */
    public record MaquinasDeLaSede(List<MaquinaVista> maquinas, List<OpcionMaquina> categorias,
                                   List<OpcionMaquina> grupos) {
    }
}
