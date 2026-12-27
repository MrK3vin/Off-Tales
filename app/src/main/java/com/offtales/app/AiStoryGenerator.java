package com.offtales.app;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class AiStoryGenerator implements StoryGenerator {
    private final List<StoryGenerator> generators;

    public AiStoryGenerator(String mistralApiKey) {
        this(defaultGenerators(mistralApiKey));
    }

    AiStoryGenerator(List<StoryGenerator> generators) {
        this.generators = Collections.unmodifiableList(new ArrayList<>(generators));
    }

    private static List<StoryGenerator> defaultGenerators(String mistralApiKey) {
        List<StoryGenerator> result = new ArrayList<>();
        result.add(AnonymousStoryGenerator.ovhCloud());
        result.add(AnonymousStoryGenerator.aiHorde());
        if (mistralApiKey != null && !mistralApiKey.trim().isEmpty()) {
            result.add(new MistralStoryGenerator(mistralApiKey));
        }
        return result;
    }

    @Override
    public Story generate(String genre, String theme, String tone) throws IOException {
        List<String> errors = new ArrayList<>();
        for (StoryGenerator generator : generators) {
            try {
                return generator.generate(genre, theme, tone);
            } catch (Exception error) {
                String message = error.getMessage();
                if (message == null || message.trim().isEmpty()) {
                    message = error.getClass().getSimpleName();
                }
                errors.add(generator.getProviderName() + ": " + message);
            }
        }
        String detail = errors.isEmpty() ? "No hay proveedores disponibles." : String.join(" | ", errors);
        throw new IOException("No se pudo generar la historia. " + detail);
    }

    @Override
    public String getProviderName() {
        return "Automático";
    }
}
