package run.halo.authskins.skin;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.EqualsAndHashCode;
import run.halo.app.extension.AbstractExtension;
import run.halo.app.extension.GVK;

/**
 * A visual skin for Halo's authentication pages (login, signup, logout, password reset,
 * two-factor).
 *
 * <p>A skin never replaces Halo's forms or scripts: it only describes presentation
 * (layout, design tokens, copy and extra CSS). That keeps the authentication flow intact.</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@GVK(
    group = AuthSkin.GROUP,
    version = AuthSkin.VERSION,
    kind = AuthSkin.KIND,
    singular = "authskin",
    plural = "authskins")
public class AuthSkin extends AbstractExtension {

    public static final String GROUP = "authskins.halo.run";
    public static final String VERSION = "v1alpha1";
    public static final String KIND = "AuthSkin";

    /** Label that marks skins created by the user (as opposed to bundled skins). */
    public static final String CUSTOM_LABEL = "authskins.halo.run/custom";

    private Spec spec = new Spec();

    @Data
    public static class Spec {
        /** Name shown in the console gallery. */
        private String displayName;
        private String description;
        private String author;
        /** Lower value shows first. */
        private Integer priority = 0;
        /**
         * Layout hint exposed to CSS as {@code data-at-layout}. Bundled layouts are
         * {@code zangbai}, {@code apple}, {@code google}, {@code github}, {@code notion}
         * and {@code linear}; custom skins may use any value together with their own CSS.
         */
        private String layout = "card";
        /**
         * Colour scheme the skin is designed for: {@code light}, {@code dark} or
         * {@code auto}. Exposed to CSS as {@code data-at-scheme}.
         */
        private String scheme;
        /** Design tokens, mapped to CSS custom properties by the renderer. */
        private Map<String, String> tokens = new LinkedHashMap<>();
        /** Tokens applied when the page renders in dark mode. */
        private Map<String, String> darkTokens = new LinkedHashMap<>();
        /** Optional free-form CSS appended after the bundled stylesheet. */
        private String css;
        /** Classpath stylesheet of a bundled skin, e.g. {@code skins/zangbai.css}. */
        private String stylesheet;
        private Content content = new Content();
        private List<String> tags = new ArrayList<>();
        /** Schema version of the skin document, for future migrations. */
        private String schemaVersion = "1";
    }

    @Data
    public static class Content {
        private String brandName;
        private String logoUrl;
        private String badge;
        private String title;
        private String subtitle;
        /** Headline of the split layout's brand panel. */
        private String panelTitle;
        /** Supporting paragraph of the split layout's brand panel. */
        private String panelText;
        private String footer;
    }
}
