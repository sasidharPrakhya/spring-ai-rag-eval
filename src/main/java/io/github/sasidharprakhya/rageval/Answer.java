package io.github.sasidharprakhya.rageval;

import java.util.List;

/** The reply to a question. {@code text} is null unless the status is ANSWERED. */
public record Answer(Status status, String text, List<Source> sources) {

    public enum Status {

        /** Every citation in the text points to a passage that was sent. */
        ANSWERED,
        /** The handbook does not cover the question. */
        NOT_IN_HANDBOOK,
        /** The model's text had missing or made-up citations, so it is withheld. */
        BAD_CITATIONS,
        /** The model declined, or its text was cut off. */
        NO_COMPLETE_REPLY

    }

    public record Source(int number, String file, String section) {
    }

    static Answer without(Status status) {
        return new Answer(status, null, List.of());
    }
}
