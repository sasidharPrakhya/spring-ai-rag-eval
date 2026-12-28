package io.github.sasidharprakhya.rageval;

/** One retrieved piece of the handbook. */
public record Passage(String source, String section, String text, double score) {
}
