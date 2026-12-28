package com.offtales.app;

import java.io.IOException;
import java.util.UUID;

final class StoryPrompt {
    private StoryPrompt() {
    }

    static String systemPrompt() {
        return "Eres un autor de ficción interactiva. Crea una historia original en español a partir de los datos del usuario. "
                + "Devuelve únicamente un objeto JSON compacto, sin markdown ni texto adicional, con las claves schemaVersion, id, title, summary, genre, theme, tone, startNodeId y nodes. "
                + "schemaVersion debe ser 1. id debe contener solo letras, números, guiones o guiones bajos. nodes debe ser una lista de 6 a 8 objetos con id, text y choices. "
                + "Cada choice debe tener id, label y nextNodeId. Todos los identificadores deben ser únicos dentro de su ámbito. El nodo startNodeId debe existir. "
                + "Incluye entre 6 y 8 nodos, al menos 2 nodos finales con choices vacía y decisiones de 2 a 4 opciones en los nodos que no terminan. "
                + "Cada text debe tener como máximo 2 frases cortas y cada label como máximo 6 palabras. No añadas campos ni explicaciones. "
                + "Todas las decisiones deben apuntar a nextNodeId existentes y todos los nodos deben ser accesibles desde startNodeId. "
                + "Crea ramificaciones significativas y varios finales diferentes. Las acciones del jugador son siempre opciones predefinidas, nunca texto libre.";
    }

    static Story parse(String content) throws IOException {
        String json = extractJson(content);
        try {
            Story parsed = StoryJson.fromJson(json);
            return new Story(
                    parsed.getSchemaVersion(),
                    UUID.randomUUID().toString(),
                    parsed.getTitle(),
                    parsed.getSummary(),
                    parsed.getGenre(),
                    parsed.getTheme(),
                    parsed.getTone(),
                    parsed.getStartNodeId(),
                    parsed.getNodes()
            );
        } catch (IllegalArgumentException error) {
            throw new IOException("La IA devolvió una historia inválida: " + error.getMessage(), error);
        }
    }

    private static String extractJson(String content) {
        String value = content == null ? "" : content.trim();
        if (value.startsWith("```")) {
            int firstNewline = value.indexOf('\n');
            if (firstNewline >= 0) {
                value = value.substring(firstNewline + 1).trim();
            }
            if (value.endsWith("```")) {
                value = value.substring(0, value.length() - 3).trim();
            }
        }
        int start = value.indexOf('{');
        int end = value.lastIndexOf('}');
        if (start >= 0 && end > start) {
            return value.substring(start, end + 1);
        }
        return value;
    }
}
