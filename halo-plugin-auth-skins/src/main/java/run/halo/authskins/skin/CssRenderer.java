package run.halo.authskins.skin;

import java.util.LinkedHashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import run.halo.authskins.settings.AuthSkinsSettings;
import run.halo.authskins.util.SafeValues;

/**
 * Renders the stylesheet for a skin.
 *
 * <p>The stylesheet is composed of, in order: the shared base styles, the skin stylesheet,
 * the skin design tokens, the user's DIY overrides and finally the user's custom CSS. Later
 * rules win, which is what makes DIY tweaks sit on top of a bundled skin.</p>
 */
@Slf4j
@Component
public class CssRenderer {

    private static final String BASE_STYLESHEET = "skins/base.css";

    /**
     * Fallback dark palette for skins that don't define their own dark tokens. It only applies
     * when the page is rendered in dark mode.
     */
    private static final String GENERIC_DARK_STYLES = """
        body.at-page[data-at-scheme="dark"]{
          --at-bg:#0b1220;--at-bg-image:none;--at-surface:#111a2c;--at-card-bg:#111a2c;
          --at-surface-text:#e6ebf5;--at-muted:#93a1b8;--at-card-border:rgba(148,163,184,.18);
          --at-input-bg:rgba(255,255,255,.04);--at-heading-color:#f1f5f9;--at-pill-hover:rgba(255,255,255,.06);
          --at-border-soft:rgba(148,163,184,.24);
        }
        body.at-page[data-at-scheme="dark"] .gateway-wrapper{
          --color-text:#e6ebf5;--color-border:#334155;--color-secondary:#3b82f6;
        }
        @media (prefers-color-scheme: dark){
          body.at-page[data-at-scheme="auto"]{
            --at-bg:#0b1220;--at-bg-image:none;--at-surface:#111a2c;--at-card-bg:#111a2c;
            --at-surface-text:#e6ebf5;--at-muted:#93a1b8;--at-card-border:rgba(148,163,184,.18);
            --at-input-bg:rgba(255,255,255,.04);--at-heading-color:#f1f5f9;--at-pill-hover:rgba(255,255,255,.06);
          --at-border-soft:rgba(148,163,184,.24);
          }
          body.at-page[data-at-scheme="auto"] .gateway-wrapper{
            --color-text:#e6ebf5;--color-border:#334155;--color-secondary:#3b82f6;
          }
        }
        """;

    /** Tokens that map onto Halo's own CSS variables, declared on the gateway wrapper. */
    private static final Map<String, String> HALO_VARIABLES = Map.ofEntries(
        Map.entry("primary", "--color-primary"),
        Map.entry("secondary", "--color-secondary"),
        Map.entry("link", "--color-link"),
        Map.entry("text", "--color-text"),
        Map.entry("border", "--color-border"),
        Map.entry("radius", "--rounded-base"),
        Map.entry("radiusLg", "--rounded-lg"));

    private final BundledSkins bundledSkins;

    private volatile String baseStylesheet;

    public CssRenderer(BundledSkins bundledSkins) {
        this.bundledSkins = bundledSkins;
    }

    public String render(SkinDefinition skin, AuthSkinsSettings settings) {
        var sb = new StringBuilder(4096);
        sb.append(baseCss()).append('\n');
        if (skin != null && skin.css() != null) {
            sb.append(sanitize(skin.css())).append('\n');
        }

        var spec = skin == null ? new AuthSkin.Spec() : skin.spec();
        emitTokens(sb, spec.getTokens(), "body.at-page", "body.at-page .gateway-wrapper");

        var darkTokens = spec.getDarkTokens();
        if (darkTokens != null && !darkTokens.isEmpty()) {
            emitTokens(sb, darkTokens,
                "body.at-page[data-at-scheme=\"dark\"]",
                "body.at-page[data-at-scheme=\"dark\"] .gateway-wrapper");
            sb.append("@media (prefers-color-scheme: dark){");
            emitTokens(sb, darkTokens,
                "body.at-page[data-at-scheme=\"auto\"]",
                "body.at-page[data-at-scheme=\"auto\"] .gateway-wrapper");
            sb.append("}\n");
        } else {
            sb.append(GENERIC_DARK_STYLES);
        }

        var diy = settings.diy();
        if (diy.enabled()) {
            appendDiy(sb, diy);
        }
        return sb.toString();
    }

    private void appendDiy(StringBuilder sb, AuthSkinsSettings.Diy diy) {
        var wrapper = new LinkedHashMap<String, String>();
        var body = new LinkedHashMap<String, String>();

        var primary = SafeValues.color(diy.primaryColor());
        if (primary != null) {
            wrapper.put("--color-primary", primary);
            wrapper.put("--at-accent", primary);
            // 主色同时作用在按钮上，否则改主色看不出任何变化（各套装的按钮底色来自 --at-button-bg）
            wrapper.put("--at-button-bg", primary);
        }
        var accent = SafeValues.color(diy.accentColor());
        if (accent != null) {
            wrapper.put("--at-accent", accent);
            wrapper.put("--color-link", accent);
        }
        var focusRing = focusRingFor(accent != null ? accent : primary);
        if (focusRing != null) {
            wrapper.put("--at-focus-ring", focusRing);
        }
        var surface = SafeValues.color(diy.surfaceColor());
        if (surface != null) {
            body.put("--at-surface", surface);
            body.put("--at-card-bg", surface);
        }
        var input = SafeValues.color(diy.inputColor());
        if (input != null) {
            body.put("--at-input-bg", input);
        }
        var border = SafeValues.color(diy.borderColor());
        if (border != null) {
            body.put("--at-card-border", border);
            body.put("--at-border-soft", border);
            wrapper.put("--color-border", border);
        }
        var buttonText = SafeValues.color(diy.buttonTextColor());
        if (buttonText != null) {
            body.put("--at-button-text", buttonText);
        }
        if (diy.radius() >= 0) {
            wrapper.put("--rounded-base", diy.radius() + "px");
            wrapper.put("--rounded-lg", Math.round(diy.radius() * 1.6) + "px");
            wrapper.put("--at-radius", diy.radius() + "px");
        }
        var fontFamily = fontFamilyFor(diy);
        if (fontFamily != null) {
            body.put("--at-font-family", fontFamily);
        }
        if (diy.backgroundOverlay() > 0) {
            body.put("--at-bg-overlay", String.valueOf(Math.min(100, diy.backgroundOverlay()) / 100d));
        }
        var maxWidth = maxWidthFor(diy.maxWidth());
        if (maxWidth != null) {
            body.put("--at-max-width", maxWidth);
        }
        var headingSize = headingSizeFor(diy.headingSize());
        if (headingSize != null) {
            body.put("--at-heading-size", headingSize);
        }
        switch (diy.density() == null ? "inherit" : diy.density()) {
            case "compact" -> {
                body.put("--at-card-padding", "1.65em");
                body.put("--at-row-gap", "0.95em");
                body.put("--at-page-padding", "clamp(48px, 8vh, 96px) 1.25em 72px");
            }
            case "roomy" -> {
                body.put("--at-card-padding", "2.9em");
                body.put("--at-row-gap", "1.75em");
                body.put("--at-page-padding", "clamp(110px, 18vh, 190px) 1.25em 110px");
            }
            default -> {
                // keep the skin's own rhythm
            }
        }

        emitTokens(sb, body, "body.at-page", null);
        emitTokens(sb, wrapper, "body.at-page .gateway-wrapper", null);

        var backgroundType = diy.backgroundType() == null ? "inherit" : diy.backgroundType();
        var backgroundValue = diy.backgroundValue();
        switch (backgroundType) {
            case "color" -> {
                var color = SafeValues.color(backgroundValue);
                if (color != null) {
                    sb.append("body.at-page{--at-bg:").append(color)
                        .append(";--at-bg-image:none;}\n");
                }
            }
            case "gradient" -> {
                var gradient = SafeValues.gradient(backgroundValue);
                if (gradient != null) {
                    sb.append("body.at-page{--at-bg-image:").append(gradient).append(";}\n");
                }
            }
            case "image" -> {
                var picked = SafeValues.url(diy.backgroundImage());
                var url = picked != null ? picked : SafeValues.url(backgroundValue);
                if (url != null) {
                    sb.append("body.at-page{--at-bg-image:url(\"")
                        .append(SafeValues.cssUrlValue(url)).append("\");}\n");
                }
            }
            default -> {
                // inherit from the skin
            }
        }

        if (diy.customCss() != null && !diy.customCss().isBlank()) {
            sb.append("/* custom css */\n").append(sanitize(diy.customCss())).append('\n');
        }
        appendTokenOverrides(sb, diy.tokenOverrides());
    }

    /**
     * Applies free-form {@code --at-*} overrides written one per line, e.g.
     * {@code --at-accent:#e11d48}. This is the escape hatch for anything the form does not
     * expose, so unknown variable names are allowed as long as they are well formed.
     */
    private void appendTokenOverrides(StringBuilder sb, String raw) {
        if (raw == null || raw.isBlank()) {
            return;
        }
        var declarations = new StringBuilder(128);
        for (var line : raw.split("\\R")) {
            var text = line.trim();
            if (text.isEmpty() || text.startsWith("/*") || text.startsWith("#") && !text.startsWith("--")) {
                continue;
            }
            var colon = text.indexOf(':');
            if (colon <= 2) {
                continue;
            }
            var name = text.substring(0, colon).trim();
            var value = text.substring(colon + 1).trim();
            if (!name.startsWith("--") || !name.matches("--[a-zA-Z0-9-]{1,48}")) {
                continue;
            }
            if (!(value.startsWith("--") || value.matches("[a-zA-Z0-9#%.,()\\s'\"-]{1,240}"))) {
                continue;
            }
            var safeValue = value.replaceAll("[;{}<>\\r\\n]", "").trim();
            if (safeValue.isEmpty() || safeValue.length() > 240) {
                continue;
            }
            declarations.append(name).append(':').append(safeValue).append(';');
        }
        if (!declarations.isEmpty()) {
            sb.append("/* token overrides */\nbody.at-page{")
                .append(declarations)
                .append("}\n");
        }
    }

    /**
     * Turns a hex accent color into a translucent ring color so the focus outline follows DIY colors.
     */
    private String focusRingFor(String raw) {
        var color = SafeValues.color(raw);
        if (color == null || color.length() < 7 || !color.startsWith("#")) {
            return null;
        }
        var hex = color.substring(1, 7);
        if (!hex.matches("[0-9a-f]{6}")) {
            return null;
        }
        var r = Integer.parseInt(hex.substring(0, 2), 16);
        var g = Integer.parseInt(hex.substring(2, 4), 16);
        var b = Integer.parseInt(hex.substring(4, 6), 16);
        return "rgba(" + r + ", " + g + ", " + b + ", 0.25)";
    }

    private String maxWidthFor(String raw) {
        if (raw == null || raw.isBlank() || "inherit".equals(raw)) {
            return null;
        }
        var digits = raw.replaceAll("[^0-9.]", "");
        if (digits.isEmpty()) {
            return null;
        }
        try {
            var value = Double.parseDouble(digits);
            if (value < 14 || value > 60) {
                return null;
            }
            return value + "em";
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String headingSizeFor(String raw) {
        if (raw == null) {
            return null;
        }
        return switch (raw) {
            case "small" -> "1.34em";
            case "large" -> "2.15em";
            case "xlarge" -> "2.6em";
            case "medium" -> "1.7em";
            default -> null;
        };
    }

    private String fontFamilyFor(AuthSkinsSettings.Diy diy) {
        var preset = diy.fontFamily() == null ? "inherit" : diy.fontFamily();
        return switch (preset) {
            case "system" ->
                "ui-sans-serif, system-ui, -apple-system, \"Segoe UI\", Roboto, "
                    + "\"Noto Sans SC\", \"PingFang SC\", \"Microsoft YaHei\", sans-serif";
            case "serif" ->
                "\"Noto Serif SC\", \"Songti SC\", Georgia, \"Times New Roman\", serif";
            case "mono" ->
                "ui-monospace, SFMono-Regular, Menlo, Consolas, \"Liberation Mono\", monospace";
            case "rounded" ->
                "\"Nunito\", \"Quicksand\", ui-rounded, \"Hiragino Sans GB\", "
                    + "\"PingFang SC\", system-ui, sans-serif";
            case "custom" -> SafeValues.fontFamily(diy.fontFamilyCustom());
            default -> null;
        };
    }

    /**
     * Emits design tokens as CSS custom properties.
     *
     * @param bodySelector selector that receives {@code --at-*} variables, may be {@code null}
     * @param wrapperSelector selector that receives Halo's variables, may be {@code null}
     */
    private void emitTokens(StringBuilder sb, Map<String, String> tokens,
        String bodySelector, String wrapperSelector) {
        if (tokens == null || tokens.isEmpty()) {
            return;
        }
        var bodyVariables = new LinkedHashMap<String, String>();
        var wrapperVariables = new LinkedHashMap<String, String>();
        tokens.forEach((key, value) -> {
            if (key == null || value == null) {
                return;
            }
            var clean = sanitizeValue(value);
            if (clean.isEmpty()) {
                return;
            }
            var haloVariable = HALO_VARIABLES.get(key.trim());
            if (haloVariable != null) {
                wrapperVariables.put(haloVariable, clean);
            } else if (key.trim().startsWith("--")) {
                bodyVariables.put(key.trim(), clean);
            } else {
                bodyVariables.put("--at-" + kebab(key.trim()), clean);
            }
        });
        if (bodySelector != null && !bodyVariables.isEmpty()) {
            sb.append(bodySelector).append('{');
            bodyVariables.forEach((name, value) -> sb.append(name).append(':').append(value).append(';'));
            sb.append("}\n");
        }
        if (wrapperSelector != null && !wrapperVariables.isEmpty()) {
            sb.append(wrapperSelector).append('{');
            wrapperVariables.forEach((name, value) -> sb.append(name).append(':').append(value).append(';'));
            sb.append("}\n");
        }
    }

    private String kebab(String value) {
        var sb = new StringBuilder(value.length() + 4);
        for (var i = 0; i < value.length(); i++) {
            var c = value.charAt(i);
            if (Character.isUpperCase(c)) {
                if (i > 0) {
                    sb.append('-');
                }
                sb.append(Character.toLowerCase(c));
            } else if (c == '_' || c == ' ') {
                sb.append('-');
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    /**
     * Strips characters that could break out of a declaration or the surrounding style element.
     */
    private String sanitizeValue(String value) {
        return value.replaceAll("[{}<>;\\r\\n]", "").trim();
    }

    private String sanitize(String css) {
        return SafeValues.styleSheet(css);
    }

    private String baseCss() {
        var current = baseStylesheet;
        if (current == null) {
            current = bundledSkins.readStylesheet(BASE_STYLESHEET);
            baseStylesheet = current;
        }
        return current;
    }
}
