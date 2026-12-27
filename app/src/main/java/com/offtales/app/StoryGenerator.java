package com.offtales.app;

import java.io.IOException;

public interface StoryGenerator {
    Story generate(String genre, String theme, String tone) throws IOException;

    String getProviderName();
}
