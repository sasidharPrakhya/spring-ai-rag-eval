package io.github.sasidharprakhya.rageval;

import java.util.List;

import com.anthropic.errors.AnthropicException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
class RagController {

    private static final Logger log = LoggerFactory.getLogger(RagController.class);

    private static final int MAX_QUESTION_LENGTH = 1000;

    private final PassageSearch search;

    private final AnswerService answers;

    RagController(PassageSearch search, AnswerService answers) {
        this.search = search;
        this.answers = answers;
    }

    record Question(String question) {
    }

    /** Retrieval only: no API key and no cost. */
    @GetMapping("/search")
    List<Passage> search(@RequestParam("q") String question) {
        return this.search.search(checked(question));
    }

    /** Retrieval, then an answer from Claude with checked citations. */
    @PostMapping("/ask")
    Answer ask(@RequestBody Question body) {
        return this.answers.ask(checked(body.question()));
    }

    @ExceptionHandler
    ProblemDetail claudeFailed(AnthropicException ex) {
        log.warn("The call to Claude failed: {}", ex.getMessage());
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY,
                "The call to Claude failed. Check ANTHROPIC_API_KEY and the server log.");
    }

    private static String checked(String question) {
        if (question == null || question.isBlank() || question.length() > MAX_QUESTION_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Send a question of 1 to " + MAX_QUESTION_LENGTH + " characters");
        }
        return question;
    }
}
