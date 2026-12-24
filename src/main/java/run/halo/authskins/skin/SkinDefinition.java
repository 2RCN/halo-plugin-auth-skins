package run.halo.authskins.skin;

/**
 * A resolved skin: its identifier, presentation spec and the CSS that should be emitted for it.
 *
 * @param id the skin identifier (resource name for custom skins, file name for bundled ones)
 * @param spec presentation spec
 * @param css the skin stylesheet (may be empty)
 * @param builtIn whether the skin ships with the plugin
 */
public record SkinDefinition(String id, AuthSkin.Spec spec, String css, boolean builtIn) {

    public String displayName() {
        var name = spec.getDisplayName();
        return name == null || name.isBlank() ? id : name;
    }

    public String layout() {
        var layout = spec.getLayout();
        return layout == null || layout.isBlank() ? "card" : layout;
    }

    /**
     * Declared colour scheme of the skin, or {@code null} when the skin does not care.
     */
    public String scheme() {
        var scheme = spec.getScheme();
        if (scheme == null) {
            return null;
        }
        var value = scheme.trim().toLowerCase();
        return switch (value) {
            case "light", "dark", "auto" -> value;
            default -> null;
        };
    }
}
