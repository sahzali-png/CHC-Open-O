package ca.openosp.openo.utility;

import java.util.List;

/**
 * Wraps values as message arguments for Struts 2 {@code getText(key, args)}.
 *
 * <p>In Struts 2, {@code getText(String key, String value)} treats {@code value} as the <em>default message</em>,
 * not as the {@code {0}} argument it was in Struts 1, and default messages are evaluated for {@code ${...}}
 * expressions. Passing user data there both shows the wrong text and lets that data reach the OGNL evaluator.
 * {@code getText(key, TextArgs.of(value))} always calls the argument overload instead; the compiler picks the
 * {@code of} overload from the value's type.</p>
 *
 * @since 2026-12-25
 */
public final class TextArgs {

    private TextArgs() {
    }

    /**
     * @param value String one argument, may be null
     * @return String[] a one-element argument array
     */
    public static String[] of(String value) {
        return new String[]{value};
    }

    /**
     * @param values String[] the arguments, returned as they are
     * @return String[] the same arguments
     */
    public static String[] of(String[] values) {
        return values;
    }

    /**
     * @param values List&lt;?&gt; the arguments, in order
     * @return String[] each argument as text
     */
    public static String[] of(List<?> values) {
        String[] out = new String[values.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = String.valueOf(values.get(i));
        }
        return out;
    }

    /**
     * @param value Object one argument of any other type (numbers, dates and so on)
     * @return String[] a one-element argument array holding its text
     */
    public static String[] of(Object value) {
        return new String[]{String.valueOf(value)};
    }
}
