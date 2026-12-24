package run.halo.authskins.settings;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Resolved plugin settings. Values are read from the settings form, so every field is parsed
 * leniently and falls back to a safe default.
 */
public record AuthSkinsSettings(
    boolean enabled,
    String activeSkin,
    Set<String> pages,
    boolean keepBrandMark,
    String injectMode,
    boolean debugComment,
    Diy diy) {

    public static final String SCOPE_LOGIN = "login";
    public static final String SCOPE_SIGNUP = "signup";
    public static final String SCOPE_LOGOUT = "logout";
    public static final String SCOPE_PASSWORD_RESET = "password-reset";
    public static final String SCOPE_TWO_FACTOR = "two-factor";

    public static final String DEFAULT_SKIN = "zangbai";

    public static final AuthSkinsSettings DEFAULT = new AuthSkinsSettings(
        true,
        DEFAULT_SKIN,
        new LinkedHashSet<>(List.of(SCOPE_LOGIN, SCOPE_SIGNUP, SCOPE_LOGOUT,
            SCOPE_PASSWORD_RESET, SCOPE_TWO_FACTOR)),
        false,
        "decorate",
        false,
        Diy.DEFAULT);

    /**
     * Builds settings from the raw ConfigMap groups.
     */
    public static AuthSkinsSettings from(Map<String, Map<String, Object>> groups) {
        var basic = groups.getOrDefault(SettingsStore.GROUP_BASIC, Map.of());
        var advanced = groups.getOrDefault(SettingsStore.GROUP_ADVANCED, Map.of());
        var diy = groups.getOrDefault(SettingsStore.GROUP_DIY, Map.of());

        var pages = new LinkedHashSet<String>();
        for (var page : Values.stringList(basic.get("pages"))) {
            if (page != null && !page.isBlank()) {
                pages.add(page.trim());
            }
        }
        if (pages.isEmpty() && basic.get("pages") == null) {
            pages.addAll(DEFAULT.pages());
        }

        return new AuthSkinsSettings(
            Values.bool(basic.get("enabled"), DEFAULT.enabled),
            Values.text(basic.get("activeSkin"), DEFAULT.activeSkin),
            pages,
            Values.bool(basic.get("keepBrandMark"), DEFAULT.keepBrandMark),
            Values.text(advanced.get("injectMode"), DEFAULT.injectMode),
            Values.bool(advanced.get("debugComment"), false),
            Diy.from(diy));
    }

    public boolean isActive() {
        return enabled && !"off".equalsIgnoreCase(injectMode);
    }

    public boolean appliesTo(String scope) {
        return isActive() && (pages.contains(scope) || pages.contains("all"));
    }

    /**
     * DIY overrides applied on top of the selected skin.
     */
    public record Diy(
        boolean enabled,
        String primaryColor,
        String accentColor,
        String backgroundType,
        String backgroundValue,
        int backgroundOverlay,
        int radius,
        String fontFamily,
        String fontFamilyCustom,
        String fontUrl,
        String brandName,
        String logoUrl,
        String title,
        String subtitle,
        String footer,
        String colorScheme,
        boolean showLanguageSwitcher,
        boolean hideSocialLogin,
        boolean hideSignupNotice,
        String customCss,
        boolean showReturnToSite,
        String maxWidth,
        String density,
        String headingSize,
        String tokenOverrides,
        String backgroundImage,
        String surfaceColor,
        String inputColor,
        String borderColor,
        String buttonTextColor) {

        public static final Diy DEFAULT = new Diy(
            false, null, null, "inherit", null, 0, -1, "inherit", null, null,
            null, null, null, null, null, "inherit", false, false, false, null,
            false, null, "inherit", "inherit", null,
            null, null, null, null, null);

        static Diy from(Map<String, Object> values) {
            var defaults = DEFAULT;
            return new Diy(
                Values.bool(values.get("diyEnabled"), false),
                Values.text(values.get("primaryColor"), null),
                Values.text(values.get("accentColor"), null),
                Values.text(values.get("backgroundType"), "inherit"),
                Values.text(values.get("backgroundValue"), null),
                Values.integer(values.get("backgroundOverlay"), 0),
                Values.integer(values.get("radius"), -1),
                Values.text(values.get("fontFamily"), "inherit"),
                Values.text(values.get("fontFamilyCustom"), null),
                Values.text(values.get("fontUrl"), null),
                Values.text(values.get("brandName"), null),
                Values.text(values.get("logoUrl"), null),
                Values.text(values.get("title"), null),
                Values.text(values.get("subtitle"), null),
                Values.text(values.get("footer"), null),
                Values.text(values.get("colorScheme"), "inherit"),
                Values.bool(values.get("showLanguageSwitcher"), defaults.showLanguageSwitcher()),
                Values.bool(values.get("hideSocialLogin"), defaults.hideSocialLogin()),
                Values.bool(values.get("hideSignupNotice"), defaults.hideSignupNotice()),
                Values.text(values.get("customCss"), null),
                Values.bool(values.get("showReturnToSite"), defaults.showReturnToSite()),
                Values.text(values.get("maxWidth"), null),
                Values.text(values.get("density"), "inherit"),
                Values.text(values.get("headingSize"), "inherit"),
                Values.text(values.get("tokenOverrides"), null),
                Values.text(values.get("backgroundImage"), null),
                Values.text(values.get("surfaceColor"), null),
                Values.text(values.get("inputColor"), null),
                Values.text(values.get("borderColor"), null),
                Values.text(values.get("buttonTextColor"), null));
        }
    }

    /**
     * Small helpers to read loosely typed values from the settings form.
     */
    static final class Values {

        private Values() {
        }

        static String text(Object value, String fallback) {
            if (value == null) {
                return fallback;
            }
            var text = String.valueOf(value).trim();
            return text.isEmpty() ? fallback : text;
        }

        static boolean bool(Object value, boolean fallback) {
            if (value instanceof Boolean b) {
                return b;
            }
            if (value instanceof String s) {
                if (s.isBlank()) {
                    return fallback;
                }
                return Boolean.parseBoolean(s);
            }
            return fallback;
        }

        static int integer(Object value, int fallback) {
            if (value instanceof Number n) {
                return n.intValue();
            }
            if (value instanceof String s && !s.isBlank()) {
                try {
                    return Integer.parseInt(s.trim());
                } catch (NumberFormatException ignored) {
                    return fallback;
                }
            }
            return fallback;
        }

        @SuppressWarnings("unchecked")
        static Collection<String> stringList(Object value) {
            if (value instanceof Collection<?> collection) {
                return collection.stream()
                    .filter(java.util.Objects::nonNull)
                    .map(String::valueOf)
                    .toList();
            }
            if (value instanceof String s && !s.isBlank()) {
                return List.of(s.split(","));
            }
            return List.of();
        }
    }
}
