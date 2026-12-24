package run.halo.authskins.util;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Validation helpers for values that end up inside the generated stylesheet.
 */
public final class SafeValues {

    private static final Pattern HEX = Pattern.compile("^#([0-9a-fA-F]{3}|[0-9a-fA-F]{4}|[0-9a-fA-F]{6}|[0-9a-fA-F]{8})$");
    private static final Pattern FUNCTION_COLOR =
        Pattern.compile("^(rgb|rgba|hsl|hsla)\\([0-9a-zA-Z.,%\\s/+-]+\\)$");
    private static final Pattern GRADIENT =
        Pattern.compile("^(-[a-z-]+-)?(linear|radial|conic)-gradient\\(.*\\)$", Pattern.DOTALL);
    private static final Pattern FONT_STACK =
        Pattern.compile("^[\\p{L}0-9\\s,'\"\\-_.]+$");

    private SafeValues() {
    }

    /**
     * Normalizes a CSS color. Returns {@code null} when the value is not a color we accept.
     */
    public static String color(String value) {
        if (value == null) {
            return null;
        }
        var text = value.trim();
        if (text.isEmpty()) {
            return null;
        }
        if (HEX.matcher(text).matches()) {
            return text.toLowerCase(Locale.ROOT);
        }
        if (FUNCTION_COLOR.matcher(text).matches()) {
            return text;
        }
        return null;
    }

    /**
     * Accepts CSS gradients only; used for the background value in the DIY form.
     */
    public static String gradient(String value) {
        if (value == null) {
            return null;
        }
        var text = value.replaceAll("[\\r\\n]", " ").trim();
        return GRADIENT.matcher(text).matches() ? text : null;
    }

    /**
     * Allows relative URLs and http(s) URLs. Everything else (including {@code javascript:})
     * is rejected.
     */
    public static String url(String value) {
        if (value == null) {
            return null;
        }
        var text = value.trim();
        if (text.isEmpty()) {
            return null;
        }
        var lower = text.toLowerCase(Locale.ROOT);
        if (lower.startsWith("javascript:") || lower.startsWith("vbscript:")) {
            return null;
        }
        if (text.startsWith("/") || text.startsWith("./") || text.startsWith("../")) {
            return text;
        }
        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            return text;
        }
        return null;
    }

    /**
     * Escapes a URL for use inside {@code url("...")}.
     */
    public static String cssUrlValue(String url) {
        return url.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "");
    }

    /**
     * Validates a CSS font stack such as {@code "Inter", system-ui, sans-serif}.
     */
    public static String fontFamily(String value) {
        if (value == null) {
            return null;
        }
        var text = value.trim();
        if (text.isEmpty() || text.length() > 200) {
            return null;
        }
        return FONT_STACK.matcher(text).matches() ? text : null;
    }

    /**
     * Removes anything that could terminate the surrounding {@code <style>} element.
     */
    public static String styleSheet(String css) {
        if (css == null) {
            return "";
        }
        return css.replaceAll("(?i)</style", "<\\\\/style");
    }
}
