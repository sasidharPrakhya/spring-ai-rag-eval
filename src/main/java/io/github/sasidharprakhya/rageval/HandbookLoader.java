package io.github.sasidharprakhya.rageval;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.ai.document.Document;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

/** Splits each Markdown file into one passage per "## " section. */
final class HandbookLoader {

    private HandbookLoader() {
    }

    static List<Document> load(String pattern) {
        try {
            List<Document> passages = new ArrayList<>();
            for (Resource file : new PathMatchingResourcePatternResolver().getResources(pattern)) {
                passages.addAll(split(file.getFilename(), file.getContentAsString(StandardCharsets.UTF_8)));
            }
            return passages;
        }
        catch (IOException ex) {
            throw new UncheckedIOException("Could not read " + pattern, ex);
        }
    }

    static List<Document> split(String source, String markdown) {
        List<Document> passages = new ArrayList<>();
        String[] sections = markdown.split("(?m)^## ");
        // sections[0] is the page title, before the first section
        for (int i = 1; i < sections.length; i++) {
            String[] parts = sections[i].split("\\R", 2);
            String title = parts[0].strip();
            String body = parts.length > 1 ? parts[1].strip() : "";
            if (!body.isEmpty()) {
                // The title is part of the text, so it counts in the search too.
                passages.add(new Document(title + "\n" + body, Map.of("source", source, "section", title)));
            }
        }
        return passages;
    }
}
