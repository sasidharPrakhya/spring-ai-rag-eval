package io.github.sasidharprakhya.rageval;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

/** Three passages were sent in every test. */
class CitationsTests {

    @Test
    void readsSingleGroupedAndRangeMarkers() {
        assertThat(Citations.in("One [2].", 3).valid()).containsExactly(2);
        assertThat(Citations.in("Two [1, 3].", 3).valid()).containsExactly(1, 3);
        assertThat(Citations.in("Two [1;2].", 3).valid()).containsExactly(1, 2);
        assertThat(Citations.in("All [1-3].", 3).valid()).containsExactly(1, 2, 3);
        assertThat(Citations.in("All [1\u20133].", 3).valid()).containsExactly(1, 2, 3);
    }

    @ParameterizedTest
    @ValueSource(strings = { "Good [1]. Bad [2, 9].", "Good [1]. Bad [2-9].", "Good [1]. Bad [0].",
            "Good [1]. Bad [1234].", "Good [1]. Bad [99999999999].", "Good [1]. Bad [3-1]." })
    void anInventedNumberIsFoundNextToGoodOnes(String answer) {
        assertThat(Citations.in(answer, 3).areSound()).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = { "No marker.", "Not a number [a].", "Empty []." })
    void anAnswerWithoutMarkersIsNotSound(String answer) {
        assertThat(Citations.in(answer, 3).areSound()).isFalse();
    }
}
