package ca.openosp.openo.test.security;

import ca.openosp.openo.utility.TextArgs;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests that {@link TextArgs} turns any value into Struts message arguments, so action messages never pass
 * request data as an OGNL-evaluated default message.
 *
 * @since 2026-12-25
 */
@DisplayName("Struts message arguments")
@Tag("unit")
@Tag("security")
class TextArgsTest {

    @Test
    @DisplayName("should wrap a single string, including one that looks like an expression")
    void shouldWrapString_whenSingleValue() {
        assertThat(TextArgs.of("${#context}")).containsExactly("${#context}");
    }

    @Test
    @DisplayName("should keep a string array as it is")
    void shouldKeepArray_whenArrayGiven() {
        String[] values = {"a", "b"};
        assertThat(TextArgs.of(values)).isSameAs(values);
    }

    @Test
    @DisplayName("should convert list items and other values to text")
    void shouldConvertToText_whenListOrNumberGiven() {
        assertThat(TextArgs.of(Arrays.asList("x", 2))).containsExactly("x", "2");
        assertThat(TextArgs.of(Integer.valueOf(7))).containsExactly("7");
    }
}
