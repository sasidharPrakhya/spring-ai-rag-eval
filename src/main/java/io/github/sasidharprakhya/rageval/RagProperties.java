package io.github.sasidharprakhya.rageval;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param topK how many passages to retrieve
 * @param minScore passages scoring below this are treated as unrelated
 */
@ConfigurationProperties("rag")
public record RagProperties(int topK, double minScore) {
}
