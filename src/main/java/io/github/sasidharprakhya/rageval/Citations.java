package io.github.sasidharprakhya.rageval;

import java.util.SortedSet;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads markers such as [1], [1, 2] and [1-3] in an answer and checks that they exist. */
record Citations(SortedSet<Integer> valid, SortedSet<Integer> invented) {

    private static final Pattern MARKER = Pattern
        .compile("\\[\\s*(\\d+(?:\\s*[,;\u2013-]\\s*\\d+)*)\\s*]");

    private static final Pattern NUMBER_OR_RANGE = Pattern.compile("(\\d+)(?:\\s*[\u2013-]\\s*(\\d+))?");

    static Citations in(String answer, int passageCount) {
        SortedSet<Integer> valid = new TreeSet<>();
        SortedSet<Integer> invented = new TreeSet<>();
        Matcher matcher = MARKER.matcher(answer);
        while (matcher.find()) {
            Matcher part = NUMBER_OR_RANGE.matcher(matcher.group(1));
            while (part.find()) {
                int first = number(part.group(1));
                int last = part.group(2) == null ? first : number(part.group(2));
                boolean known = isKnown(first, passageCount) && isKnown(last, passageCount) && first <= last;
                if (known) {
                    for (int n = first; n <= last; n++) {
                        valid.add(n);
                    }
                }
                else {
                    // One wrong end makes the whole range unreliable
                    invented.add(first);
                    invented.add(last);
                }
            }
        }
        return new Citations(valid, invented);
    }

    private static boolean isKnown(int number, int passageCount) {
        return number >= 1 && number <= passageCount;
    }

    /** A number too long for an int is certainly not a passage. */
    private static int number(String digits) {
        return digits.length() > 9 ? Integer.MAX_VALUE : Integer.parseInt(digits);
    }

    boolean areSound() {
        return !this.valid.isEmpty() && this.invented.isEmpty();
    }
}
