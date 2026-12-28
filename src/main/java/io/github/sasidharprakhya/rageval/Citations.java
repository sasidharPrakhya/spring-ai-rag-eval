package io.github.sasidharprakhya.rageval;

import java.util.SortedSet;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads the [1] style markers in an answer and checks that they exist. */
record Citations(SortedSet<Integer> valid, SortedSet<Integer> invented) {

    private static final Pattern MARKER = Pattern.compile("\\[(\\d{1,3})]");

    static Citations in(String answer, int passageCount) {
        SortedSet<Integer> valid = new TreeSet<>();
        SortedSet<Integer> invented = new TreeSet<>();
        Matcher matcher = MARKER.matcher(answer);
        while (matcher.find()) {
            int number = Integer.parseInt(matcher.group(1));
            (number >= 1 && number <= passageCount ? valid : invented).add(number);
        }
        return new Citations(valid, invented);
    }

    boolean areSound() {
        return !this.valid.isEmpty() && this.invented.isEmpty();
    }
}
