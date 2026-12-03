package com.pikafit.usuario.ia.domain.service;

import com.pikafit.usuario.ia.domain.model.Recomendacion;
import com.pikafit.usuario.ia.domain.model.Recomendacion.Motivo;
import com.pikafit.usuario.ia.domain.model.RutinaCatalogo;
import com.pikafit.usuario.shared.exception.ServicioNoDisponibleException;
import com.pikafit.usuario.socio.api.FichaSocio;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.bson.Document;

/**
 * Lo que se le pide a la IA para analizar los resultados médicos y clasificar las rutinas del gimnasio, y cómo se lee
 * su respuesta. La respuesta nunca se usa tal cual: solo cuentan las rutinas que existen en el catálogo, como mucho
 * MAXIMO_RECOMENDADAS, si una rutina aparece en las dos listas gana la restricción (primero la salud) y, si la IA
 * recomendó pocas, GarantiaRecomendadas completa las que faltan.
 */
public final class PromptRecomendacion {

    public static final int MAXIMO_RECOMENDADAS = 3;
    static final int MAXIMO_CUIDADOS = 5;
    static final int LARGO_RESUMEN = 600;
    static final int LARGO_FRASE = 200;
    static final String NO_ENTENDIO = "La IA no pudo analizar tus resultados. Inténtalo de nuevo en unos minutos.";

    public static final String INSTRUCCIONES = """
            Eres el asistente de entrenamiento de PikaFit, un gimnasio en el Perú con clínicas afiliadas.
            Recibes los resultados médicos del chequeo del socio (PDF) y el catálogo de rutinas del gimnasio.
            1. Lee los resultados y resume en 2 o 3 oraciones, en español claro y sin alarmar, lo que importa para \
            entrenar (presión arterial, glucosa, colesterol, IMC, lesiones o indicaciones del médico). No diagnostiques \
            ni nombres enfermedades que el documento no diga.
            2. Escribe hasta 5 cuidados para entrenar que salgan de esos resultados, en frases cortas dirigidas al socio \
            (por ejemplo: "Evita el alto impacto en las rodillas").
            3. Clasifica las rutinas del catálogo. Recomienda SIEMPRE entre 2 y 3 (o todas las que haya si son menos): \
            las que mejor encajen con su salud y su objetivo; si ninguna encaja del todo, elige las más seguras (menor \
            impacto, intensidad y nivel) y en el motivo dile cómo hacerla con cuidado. Nunca dejes "recomendadas" \
            vacía si el catálogo tiene rutinas. Restringe solo las que de verdad podrían dañar su salud (por el \
            impacto, la intensidad, el nivel o los grupos musculares que trabaja) y nunca restrinjas todo el catálogo; \
            una rutina recomendada no puede estar restringida. Cada una con un motivo de una frase dirigida al socio \
            (de "tú"). Las demás no van en ninguna lista.
            4. Si los PDF no son resultados médicos o no se pueden leer, dilo en el resumen, no restrinjas nada y \
            recomienda las rutinas de nivel principiante (o las de nivel más bajo que haya).
            5. Copia en "datos" los datos del socio solo si están escritos en los resultados: peso en kilos, talla en \
            centímetros (1.68 m son 168), fecha de nacimiento (AAAA-MM-DD) y alergias. Lo que no aparezca va como \
            null: no lo calcules ni lo inventes.
            Usa solo los códigos del catálogo. Responde únicamente con un objeto JSON, sin texto antes ni después:
            {"resumen": "...", "cuidados": ["..."], "recomendadas": [{"codigo": "...", "motivo": "..."}], \
            "restringidas": [{"codigo": "...", "motivo": "..."}], \
            "datos": {"peso_kg": null, "altura_cm": null, "fecha_nacimiento": null, "alergias": null}}""";

    private PromptRecomendacion() {
    }

    /** El objetivo del socio y el catálogo del gimnasio, una rutina por línea. */
    /** datosSocio: lo que contó en su perfil (DatosDelSocio.texto), vacío si no completó nada. */
    public static String pedido(List<RutinaCatalogo> catalogo, String objetivo, String datosSocio) {
        StringBuilder texto = new StringBuilder("Objetivo del socio: ")
                .append(objetivo == null ? "no lo indicó" : RutinaCatalogo.objetivoTexto(objetivo)).append(".\n")
                .append(datosSocio);
        if (catalogo.isEmpty()) {
            return texto.append("El gimnasio aún no tiene rutinas: deja las listas de rutinas vacías.").toString();
        }
        texto.append("Catálogo de rutinas del gimnasio:\n");
        for (RutinaCatalogo rutina : catalogo) {
            texto.append("- codigo: ").append(rutina.codigo())
                    .append(" | ").append(rutina.nombre())
                    .append(" | objetivo: ").append(RutinaCatalogo.objetivoTexto(rutina.objetivo()))
                    .append(" | nivel: ").append(RutinaCatalogo.nivelTexto(rutina.nivel()))
                    .append(" | ").append(rutina.duracionMinutos()).append(" min");
            if (rutina.descripcion() != null && !rutina.descripcion().isBlank()) {
                texto.append(" | ").append(rutina.descripcion().strip());
            }
            texto.append(" | ejercicios: ").append(rutina.ejercicios().stream()
                    .map(PromptRecomendacion::ejercicio).collect(Collectors.joining("; "))).append('\n');
        }
        return texto.toString();
    }

    private static String ejercicio(RutinaCatalogo.Ejercicio ejercicio) {
        List<String> datos = new ArrayList<>();
        if (!ejercicio.maquina().isBlank()) {
            datos.add(ejercicio.maquina() + (ejercicio.categoria().isBlank() ? "" : ", " + ejercicio.categoria()));
        }
        if (!ejercicio.grupos().isEmpty()) {
            datos.add(String.join(", ", ejercicio.grupos()));
        }
        if (!ejercicio.impacto().isBlank()) {
            datos.add("impacto " + ejercicio.impacto());
        }
        datos.add(ejercicio.series() + "x" + ejercicio.repeticiones());
        return ejercicio.nombre() + " (" + String.join("; ", datos) + ")";
    }

    /**
     * Lee la respuesta de la IA. Lanza ServicioNoDisponibleException si no es el JSON pedido.
     *
     * @param resultados códigos de los PDF analizados
     */
    public static Recomendacion leer(String respuesta, List<RutinaCatalogo> catalogo, List<String> resultados,
                                     String objetivo, Instant ahora) {
        Document json = json(respuesta);
        Object resumen = json.get("resumen");
        if (!(resumen instanceof String texto) || texto.isBlank()) {
            throw new ServicioNoDisponibleException(NO_ENTENDIO);
        }
        Set<String> codigos = catalogo.stream().map(RutinaCatalogo::codigo).collect(Collectors.toSet());
        List<Motivo> restringidas = motivos(json.get("restringidas"), codigos, Set.of(), Integer.MAX_VALUE);
        Set<String> yaRestringidas = new HashSet<>();
        restringidas.forEach(motivo -> yaRestringidas.add(motivo.rutina()));
        List<Motivo> recomendadas = motivos(json.get("recomendadas"), codigos, yaRestringidas, MAXIMO_RECOMENDADAS);
        List<String> cuidados = new ArrayList<>();
        if (json.get("cuidados") instanceof List<?> lista) {
            lista.stream().filter(String.class::isInstance).map(cuidado -> frase((String) cuidado, LARGO_FRASE))
                    .filter(cuidado -> !cuidado.isEmpty()).limit(MAXIMO_CUIDADOS).forEach(cuidados::add);
        }
        return GarantiaRecomendadas.completar(new Recomendacion(frase(texto, LARGO_RESUMEN), cuidados, recomendadas,
                restringidas, List.copyOf(resultados), objetivo, ahora), catalogo);
    }

    /**
     * Los datos del socio que la IA copió de sus resultados (peso, altura, nacimiento y alergias); cada uno null si no
     * venía o no se entiende. Nunca falla: sin "datos" devuelve todo null.
     */
    public static FichaSocio datos(String respuesta) {
        Document datos;
        try {
            datos = json(respuesta).get("datos") instanceof Document leido ? leido : new Document();
        } catch (ServicioNoDisponibleException error) {
            datos = new Document();
        }
        Double peso = datos.get("peso_kg") instanceof Number numero ? numero.doubleValue() : null;
        Integer altura = datos.get("altura_cm") instanceof Number numero ? (int) Math.round(numero.doubleValue())
                : null;
        LocalDate nacimiento = null;
        if (datos.get("fecha_nacimiento") instanceof String fecha) {
            try {
                nacimiento = LocalDate.parse(fecha.strip());
            } catch (DateTimeParseException error) {
                nacimiento = null;
            }
        }
        String alergias = datos.get("alergias") instanceof String texto && !texto.isBlank()
                ? frase(texto, LARGO_FRASE) : null;
        return new FichaSocio(nacimiento, peso, altura, null, alergias);
    }

    /** El objeto JSON de la respuesta, aunque venga entre ```json ... ``` o con texto alrededor. */
    private static Document json(String respuesta) {
        int inicio = respuesta == null ? -1 : respuesta.indexOf('{');
        int fin = respuesta == null ? -1 : respuesta.lastIndexOf('}');
        if (inicio < 0 || fin <= inicio) {
            throw new ServicioNoDisponibleException(NO_ENTENDIO);
        }
        try {
            return Document.parse(respuesta.substring(inicio, fin + 1));
        } catch (RuntimeException error) {
            throw new ServicioNoDisponibleException(NO_ENTENDIO);
        }
    }

    private static List<Motivo> motivos(Object valor, Set<String> validos, Set<String> excluidos, int maximo) {
        Map<String, Motivo> elegidas = new LinkedHashMap<>();
        if (valor instanceof List<?> lista) {
            for (Object elemento : lista) {
                if (elegidas.size() >= maximo) {
                    break;
                }
                if (elemento instanceof Document item && item.get("codigo") instanceof String codigo
                        && validos.contains(codigo) && !excluidos.contains(codigo) && !elegidas.containsKey(codigo)) {
                    String motivo = item.get("motivo") instanceof String texto ? frase(texto, LARGO_FRASE) : "";
                    elegidas.put(codigo, new Motivo(codigo, motivo));
                }
            }
        }
        return List.copyOf(elegidas.values());
    }

    private static String frase(String texto, int largo) {
        String limpio = texto.strip().replaceAll("\\s+", " ");
        return limpio.length() <= largo ? limpio : limpio.substring(0, largo - 1).strip() + "…";
    }
}
