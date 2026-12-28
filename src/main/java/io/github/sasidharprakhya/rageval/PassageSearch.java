package io.github.sasidharprakhya.rageval;

import java.util.List;

import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Component;

/** Finds the passages closest in meaning to a question. No LLM is involved. */
@Component
public class PassageSearch {

    private final VectorStore store;

    private final RagProperties properties;

    public PassageSearch(EmbeddingModel embeddingModel, RagProperties properties) {
        // In memory. Swap in PgVectorStore, Redis, etc. for real data.
        this.store = SimpleVectorStore.builder(embeddingModel).build();
        this.store.add(HandbookLoader.load("classpath:handbook/*.md"));
        this.properties = properties;
    }

    public List<Passage> search(String question) {
        return search(question, this.properties.topK(), this.properties.minScore());
    }

    List<Passage> search(String question, int topK, double minScore) {
        SearchRequest request = SearchRequest.builder()
            .query(question)
            .topK(topK)
            .similarityThreshold(minScore)
            .build();
        return this.store.similaritySearch(request)
            .stream()
            .map(d -> new Passage((String) d.getMetadata().get("source"), (String) d.getMetadata().get("section"),
                    d.getText(), d.getScore()))
            .toList();
    }
}
