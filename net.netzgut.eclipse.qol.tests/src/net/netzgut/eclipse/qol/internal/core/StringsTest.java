package net.netzgut.eclipse.qol.internal.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import org.jspecify.annotations.NullMarked;

@NullMarked
class StringsTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
        # text             | maxLength | expected
        if (x == null)     | 40        | if (x == null)
        if (x == null)     | 14        | if (x == null)
        if (x == null)     | 13        | if (x == n...
        if (x == null)     | 3         | ...
        if (x == null)     | 2         | ...
        """)
    void truncatesToMaxLengthWithEllipsis(String text, int maxLength, String expected) {
        // ACT
        String truncated = Strings.truncate(text, maxLength);

        // ASSERT
        assertEquals(expected, truncated);
    }
}
