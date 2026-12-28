package io.github.sasidharprakhya.rageval;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Measures retrieval on labelled questions, with the real local embedding model. The build
 * fails when a change to the passages, model or cut-off makes search worse.
 */
@SpringBootTest
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class RetrievalEvalTests {

    record Case(String group, String question, String expected) {
    }

    @Autowired
    PassageSearch search;

    List<Case> cases;

    @BeforeAll
    void readCases() throws IOException {
        this.cases = new ClassPathResource("eval-questions.csv").getContentAsString(StandardCharsets.UTF_8)
            .lines()
            .skip(1)
            .map(line -> line.split("\\|", -1))
            .map(f -> new Case(f[0], f[1], f[2]))
            .toList();
    }

    @Test
    void closeWordingFindsTheRightPassageFirst() {
        assertThat(hits("close", 1)).isEqualTo(count("close"));
    }

    @Test
    void rewordedQuestionsFindTheRightPassage() {
        assertThat(hits("reworded", 1)).isGreaterThanOrEqualTo(MIN_REWORDED_TOP1);
        assertThat(hits("reworded", 3)).isGreaterThanOrEqualTo(MIN_REWORDED_TOP3);
    }

    /** These questions were never used to choose the cut-off, so this is the honest score. */
    @Test
    void heldOutQuestionsFindTheRightPassage() {
        assertThat(hits("heldout", 1)).isGreaterThanOrEqualTo(MIN_HELDOUT_TOP1);
        assertThat(hits("heldout", 3)).isGreaterThanOrEqualTo(MIN_HELDOUT_TOP3);
    }

    @Test
    void unrelatedQuestionsFindNothing() {
        assertThat(rejected("unrelated")).isEqualTo(count("unrelated"));
        assertThat(rejected("heldout-unrelated")).isEqualTo(count("heldout-unrelated"));
    }

    /** Use this output to choose rag.min-score again after changing the passages or the model. */
    @Test
    void printScoreRanges() {
        for (String group : List.of("close", "reworded", "unrelated", "heldout", "heldout-unrelated")) {
            System.out.printf("SCORES %-18s %s%n", group,
                    group(group).stream().map(this::score).sorted().map("%.2f"::formatted).toList());
        }
    }

    // Set to the measured results. Raise them when search improves.
    private static final int MIN_REWORDED_TOP1 = 11;

    private static final int MIN_REWORDED_TOP3 = 12;

    private static final int MIN_HELDOUT_TOP1 = 7;

    private static final int MIN_HELDOUT_TOP3 = 10;

    /** The score of the right passage or, for an unrelated question, of the best one. */
    private double score(Case c) {
        return this.search.search(c.question(), 100, 0)
            .stream()
            .filter(p -> c.expected().isEmpty() || p.section().equals(c.expected()))
            .mapToDouble(Passage::score)
            .max()
            .orElse(0);
    }

    private int rejected(String group) {
        int rejected = (int) group(group).stream().filter(c -> this.search.search(c.question()).isEmpty()).count();
        System.out.printf("EVAL %s rejected: %d/%d%n", group, rejected, count(group));
        return rejected;
    }

    private List<Case> group(String name) {
        return this.cases.stream().filter(c -> c.group().equals(name)).toList();
    }

    private int count(String group) {
        return group(group).size();
    }

    private int hits(String group, int k) {
        int hits = 0;
        for (Case c : group(group)) {
            List<Passage> found = this.search.search(c.question());
            boolean hit = found.stream().limit(k).anyMatch(p -> p.section().equals(c.expected()));
            if (hit) {
                hits++;
            }
            else {
                System.out.printf("EVAL miss@%d: \"%s\" wanted %s, got %s%n", k, c.question(), c.expected(),
                        found.stream().map(p -> "%s %.2f".formatted(p.section(), p.score())).toList());
            }
        }
        System.out.printf("EVAL %s top-%d: %d/%d%n", group, k, hits, count(group));
        return hits;
    }
}
