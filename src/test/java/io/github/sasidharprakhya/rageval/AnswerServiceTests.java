package io.github.sasidharprakhya.rageval;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class AnswerServiceTests {

    static final FakeClaude claude = new FakeClaude();

    @Autowired
    AnswerService answers;

    @DynamicPropertySource
    static void useFakeClaude(DynamicPropertyRegistry registry) {
        registry.add("spring.ai.anthropic.base-url", claude::url);
        registry.add("spring.ai.anthropic.api-key", () -> "test");
    }

    @BeforeEach
    void reset() {
        claude.reset();
    }

    @AfterAll
    static void stop() {
        claude.close();
    }

    @Test
    void returnsTheAnswerWithItsSource() {
        claude.replyText("The limit is 140 euros a night [1].");

        Answer answer = this.answers.ask("What is the hotel limit per night?");

        assertThat(answer.status()).isEqualTo(Answer.Status.ANSWERED);
        assertThat(answer.sources()).containsExactly(new Answer.Source(1, "expenses.md", "Hotels"));
    }

    @Test
    void sendsOnlyRetrievedPassagesAndNoRemovedParameters() {
        claude.replyText("140 euros [1].");

        this.answers.ask("What is the hotel limit per night?");

        assertThat(claude.requests).singleElement()
            .asString()
            .contains("claude-opus-5-6", "The hotel limit is 140 euros")
            .doesNotContain("temperature", "top_p", "top_k", "budget_tokens", "photosynthesis");
    }

    @Test
    void doesNotCallTheModelWhenNothingRelevantIsFound() {
        Answer answer = this.answers.ask("What is photosynthesis?");

        assertThat(answer.status()).isEqualTo(Answer.Status.NOT_IN_HANDBOOK);
        assertThat(claude.requests).isEmpty();
    }

    @Test
    void acceptsTheModelSayingItIsNotThere() {
        claude.replyText("NOT_FOUND");

        assertThat(this.answers.ask("Is there a hotel limit in Japan?").status())
            .isEqualTo(Answer.Status.NOT_IN_HANDBOOK);
    }

    @Test
    void withholdsAnAnswerThatCitesAPassageThatWasNeverSent() {
        claude.replyText("The limit is 500 euros [9].");

        Answer answer = this.answers.ask("What is the hotel limit per night?");

        assertThat(answer.status()).isEqualTo(Answer.Status.BAD_CITATIONS);
        assertThat(answer.text()).isNull();
    }

    @Test
    void withholdsAnAnswerWithoutCitations() {
        claude.replyText("The limit is 140 euros.");

        assertThat(this.answers.ask("What is the hotel limit per night?").status())
            .isEqualTo(Answer.Status.BAD_CITATIONS);
    }

    @Test
    void withholdsATextThatWasCutOff() {
        claude.reply("max_tokens", "{\"type\":\"text\",\"text\":\"The limit is 140 [1] and\"}");

        assertThat(this.answers.ask("What is the hotel limit per night?").status())
            .isEqualTo(Answer.Status.NO_COMPLETE_REPLY);
    }

    @Test
    void reportsARefusal() {
        claude.reply("refusal", "");

        assertThat(this.answers.ask("What is the hotel limit per night?").status())
            .isEqualTo(Answer.Status.NO_COMPLETE_REPLY);
    }

    @Test
    void questionsMayContainBraces() {
        claude.replyText("140 euros [1].");

        assertThat(this.answers.ask("What is the {hotel} limit per <night>?").status())
            .isEqualTo(Answer.Status.ANSWERED);
    }
}
