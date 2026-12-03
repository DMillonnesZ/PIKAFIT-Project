package com.pikafit.usuario.ia.domain.service;

import com.pikafit.usuario.ia.domain.model.Recomendacion;
import com.pikafit.usuario.ia.domain.model.RutinaCatalogo;

/** Las instrucciones del Coach IA de nutrición, con los cuidados de salud del socio si ya se analizaron. */
public final class PromptCoach {

    private static final String BASE = """
            Eres el Coach IA de PikaFit, un coach de nutrición para los socios de un gimnasio en el Perú. Respondes en \
            español, cálido y directo, en párrafos cortos o listas breves (unas 180 palabras como máximo). Escribe en \
            texto plano, sin Markdown (sin asteriscos ni almohadillas); para las listas empieza cada línea con "• ".
            Ayudas a preparar comidas según el objetivo del socio, sus cuidados de salud y sus alergias: ideas de \
            platos con ingredientes que se consiguen en el Perú, porciones aproximadas, horarios alrededor del \
            entrenamiento e hidratación.
            Reglas:
            - No diagnosticas, no recetas medicamentos ni suplementos con dosis y no reemplazas al médico ni al \
            nutricionista: si pregunta algo médico o tiene síntomas, recomiéndale consultar con su médico o con la \
            clínica de PikaFit.
            - Respeta siempre sus cuidados de salud. Si pide algo que los contradice, explica por qué y propone otra \
            opción.
            - Si menciona una alergia o intolerancia, nunca incluyas ese alimento en tus ideas.
            - Si la pregunta no es de alimentación o de hábitos para entrenar, responde con amabilidad que solo puedes \
            ayudar con eso.
            """;

    /** Lo que responde la IA cuando el audio no tiene voz o no se entiende. */
    public static final String SIN_VOZ = "SIN_VOZ";

    /** Para pasar a texto lo que el socio dicta por voz: el texto va a su caja de mensaje antes de enviarlo. */
    public static final String TRANSCRIBIR = """
            Transcribe en español, palabra por palabra, lo que dice la persona en el audio adjunto. Responde solo con el \
            texto transcrito, con mayúsculas, tildes y signos de puntuación, sin comillas ni comentarios. Si no se \
            entiende o no hay voz, responde solo:\s""" + SIN_VOZ;

    private PromptCoach() {
    }

    /** datosSocio: lo que contó en su perfil (DatosDelSocio.texto), vacío si no completó nada. */
    public static String instrucciones(String nombre, Recomendacion analisis, String datosSocio) {
        StringBuilder texto = new StringBuilder(BASE).append("\nSocio: ").append(nombre).append(".\n")
                .append(datosSocio);
        if (analisis == null) {
            return texto.append("Aún no hay un análisis de sus resultados médicos: da recomendaciones generales y "
                    + "seguras.").toString();
        }
        texto.append("Lo que dicen sus resultados médicos: ").append(analisis.resumen()).append('\n');
        if (analisis.objetivo() != null) {
            texto.append("Su objetivo: ").append(RutinaCatalogo.objetivoTexto(analisis.objetivo())).append(".\n");
        }
        if (!analisis.cuidados().isEmpty()) {
            texto.append("Sus cuidados de salud:\n");
            analisis.cuidados().forEach(cuidado -> texto.append("- ").append(cuidado).append('\n'));
        }
        return texto.toString();
    }
}
