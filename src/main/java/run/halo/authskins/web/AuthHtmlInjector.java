package run.halo.authskins.web;

import java.util.LinkedHashSet;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;
import run.halo.authskins.settings.AuthSkinsSettings;
import run.halo.authskins.skin.AuthSkin;
import run.halo.authskins.skin.SkinDefinition;
import run.halo.authskins.util.SafeValues;

/**
 * Injects the skin into the HTML Halo already rendered for an authentication page.
 *
 * <p>Halo's native markup, forms and scripts are left untouched: the injector only adds a
 * stylesheet, a few {@code data-*} attributes and optional decorative blocks (brand, heading,
 * panel, footer). If a theme replaced the native markup, injection degrades to styling only
 * instead of failing the request.</p>
 */
@Component
public class AuthHtmlInjector {

    static final String MARKER = "data-auth-skins";

    private static final Pattern BODY_TAG = Pattern.compile("<body([^>]*)>", Pattern.CASE_INSENSITIVE);
    private static final Pattern HEAD_END = Pattern.compile("</head\\s*>", Pattern.CASE_INSENSITIVE);
    private static final Pattern BODY_END = Pattern.compile("</body\\s*>", Pattern.CASE_INSENSITIVE);
    private static final Pattern FORM_WRAPPER = Pattern.compile(
        "<div\\s+class=\"halo-form-wrapper\"\\s*>", Pattern.CASE_INSENSITIVE);
    private static final Pattern GATEWAY_WRAPPER = Pattern.compile(
        "<div\\s+class=\"gateway-wrapper\"\\s*>", Pattern.CASE_INSENSITIVE);
    private static final Pattern CLASS_ATTRIBUTE = Pattern.compile("class\\s*=\\s*\"([^\"]*)\"",
        Pattern.CASE_INSENSITIVE);
    private static final Pattern NATIVE_TITLE = Pattern.compile(
        "<h1\\s+class=\"form-title\"\\s*>", Pattern.CASE_INSENSITIVE);

    /**
     * Injects the rendered skin into the HTML document.
     */
    public String inject(String html, SkinDefinition skin, AuthSkinsSettings settings, String css) {
        if (html == null || html.isEmpty() || html.contains(MARKER + "=\"1\"")) {
            return html;
        }
        var content = resolveContent(skin, settings);

        // The stylesheet goes in last: its comments mention markup such as
        // `<h1 class="form-title">`, which would otherwise be mistaken for the page's own title.
        var result = addBodyAttributes(html, skin, settings, content);
        result = insertAfterBody(result, buildDecor(content));
        result = insertHeading(result, content);
        result = insertBeforeBodyEnd(result, buildFooter(content));
        return addHead(result, skin, settings, css, content);
    }

    private String addHead(String html, SkinDefinition skin, AuthSkinsSettings settings,
        String css, Content content) {
        var head = new StringBuilder(256);
        head.append("<meta ").append(MARKER).append("=\"1\" content=\"")
            .append(HtmlUtils.htmlEscape(skin == null ? "custom" : skin.id())).append("\">");
        var fontUrl = SafeValues.url(settings.diy().fontUrl());
        if (fontUrl != null) {
            head.append("<link rel=\"stylesheet\" href=\"")
                .append(HtmlUtils.htmlEscape(fontUrl)).append("\">");
        }
        head.append("<style id=\"auth-skins-style\">").append(css).append("</style>");
        if (settings.debugComment()) {
            head.append("<!-- auth-skins: ")
                .append(HtmlUtils.htmlEscape(skin == null ? "" : skin.id()))
                .append(" layout=").append(HtmlUtils.htmlEscape(content.layout()))
                .append(" -->");
        }
        return replace(HEAD_END, html, head + "</head>", html);
    }

    private String addBodyAttributes(String html, SkinDefinition skin, AuthSkinsSettings settings,
        Content content) {
        var matcher = BODY_TAG.matcher(html);
        if (!matcher.find()) {
            return html;
        }
        var attributes = matcher.group(1);

        var classes = new LinkedHashSet<String>();
        var classMatcher = CLASS_ATTRIBUTE.matcher(attributes);
        if (classMatcher.find()) {
            for (var token : classMatcher.group(1).split("\\s+")) {
                if (!token.isBlank()) {
                    classes.add(token);
                }
            }
        }
        classes.add("at-page");
        classes.add("at-skin-" + safeToken(skin == null ? "custom" : skin.id()));
        classes.add("at-layout-" + safeToken(content.layout()));
        if (content.brandName() != null) {
            classes.add("at-has-brand");
        }
        if (content.title() != null || content.subtitle() != null) {
            classes.add("at-has-heading");
        }
        if (content.footer() != null) {
            classes.add("at-has-footer");
        }
        // Element toggles are page-level preferences, so they apply whether or not the user
        // also enabled the visual DIY overrides. Chrome the plugin strips by default (language
        // switcher, "back to site" link) only comes back when explicitly switched on.
        if (settings.diy().showLanguageSwitcher()) {
            classes.add("at-show-language");
        }
        if (settings.diy().showReturnToSite()) {
            classes.add("at-show-return");
        }
        if (settings.diy().hideSocialLogin()) {
            classes.add("at-hide-social");
        }
        if (settings.diy().hideSignupNotice()) {
            classes.add("at-hide-signup-notice");
        }

        var remaining = CLASS_ATTRIBUTE.matcher(attributes).replaceFirst("").trim();
        var body = new StringBuilder(256);
        body.append("<body");
        if (!remaining.isEmpty()) {
            body.append(' ').append(remaining);
        }
        body.append(" class=\"").append(String.join(" ", classes)).append('"');
        body.append(" data-at-layout=\"").append(HtmlUtils.htmlEscape(content.layout())).append('"');
        body.append(" data-at-scheme=\"").append(HtmlUtils.htmlEscape(content.scheme())).append("\">");

        return html.substring(0, matcher.start()) + body + html.substring(matcher.end());
    }

    private String insertAfterBody(String html, String block) {
        if (block.isEmpty()) {
            return html;
        }
        var matcher = BODY_TAG.matcher(html);
        if (!matcher.find()) {
            return html;
        }
        return html.substring(0, matcher.end()) + block + html.substring(matcher.end());
    }

    /**
     * Adds the skin heading, or reuses the one Halo already rendered.
     *
     * <p>Signup, password reset and challenge pages render their own {@code h1.form-title}
     * ("注册"、"重置密码" …). Adding a second heading there would show two titles, so the native
     * element simply receives the {@code at-title} class and keeps its page-specific copy.</p>
     */
    private String insertHeading(String html, Content content) {
        // Only the body is searched: <head> may hold styles whose comments contain markup.
        var bodyIndex = html.indexOf("<body");
        if (bodyIndex < 0) {
            return insertIntoFormWrapper(html, buildHeading(content));
        }
        var head = html.substring(0, bodyIndex);
        var body = html.substring(bodyIndex);
        var nativeTitle = NATIVE_TITLE.matcher(body);
        if (nativeTitle.find()) {
            body = body.substring(0, nativeTitle.start())
                + "<h1 class=\"form-title at-title\">"
                + body.substring(nativeTitle.end());
            return head + body;
        }
        return head + insertIntoFormWrapper(body, buildHeading(content));
    }

    private String insertIntoFormWrapper(String html, String block) {
        if (block.isEmpty()) {
            return html;
        }
        var matcher = FORM_WRAPPER.matcher(html);
        if (matcher.find()) {
            return html.substring(0, matcher.end()) + block + html.substring(matcher.end());
        }
        matcher = GATEWAY_WRAPPER.matcher(html);
        if (matcher.find()) {
            return html.substring(0, matcher.end()) + block + html.substring(matcher.end());
        }
        return html;
    }

    private String insertBeforeBodyEnd(String html, String block) {
        if (block.isEmpty()) {
            return html;
        }
        return replace(BODY_END, html, block + "</body>", html);
    }

    private String replace(Pattern pattern, String html, String replacement, String fallback) {
        var matcher = pattern.matcher(html);
        if (!matcher.find()) {
            return fallback;
        }
        return html.substring(0, matcher.start()) + replacement + html.substring(matcher.end());
    }

    private String buildDecor(Content content) {
        if (content.brandName() == null && !content.hasPanel()) {
            return "";
        }
        var sb = new StringBuilder(512);
        if (content.hasPanel()) {
            sb.append("<aside class=\"at-panel\"><div class=\"at-panel-inner\">");
            if (content.panelBadge() != null) {
                sb.append("<span class=\"at-panel-badge\">")
                    .append(HtmlUtils.htmlEscape(content.panelBadge())).append("</span>");
            }
            if (content.panelTitle() != null) {
                sb.append("<h2 class=\"at-panel-title\">")
                    .append(HtmlUtils.htmlEscape(content.panelTitle())).append("</h2>");
            }
            if (content.panelText() != null) {
                sb.append("<p class=\"at-panel-text\">")
                    .append(HtmlUtils.htmlEscape(content.panelText())).append("</p>");
            }
            sb.append("</div></aside>");
        }
        if (content.brandName() != null) {
            sb.append("<div class=\"at-brand\">");
            if (content.logoUrl() != null) {
                sb.append("<img class=\"at-brand-logo\" src=\"")
                    .append(HtmlUtils.htmlEscape(content.logoUrl())).append("\" alt=\"\">");
            }
            sb.append("<span class=\"at-brand-name\">")
                .append(HtmlUtils.htmlEscape(content.brandName())).append("</span>");
            sb.append("</div>");
        }
        return sb.toString();
    }

    private String buildHeading(Content content) {
        if (content.title() == null && content.subtitle() == null) {
            return "";
        }
        var sb = new StringBuilder(256);
        sb.append("<div class=\"at-head\">");
        if (content.title() != null) {
            sb.append("<h1 class=\"at-title\">").append(HtmlUtils.htmlEscape(content.title()))
                .append("</h1>");
        }
        if (content.subtitle() != null) {
            sb.append("<p class=\"at-subtitle\">").append(HtmlUtils.htmlEscape(content.subtitle()))
                .append("</p>");
        }
        sb.append("</div>");
        return sb.toString();
    }

    private String buildFooter(Content content) {
        if (content.footer() == null) {
            return "";
        }
        return "<footer class=\"at-footer\">" + HtmlUtils.htmlEscape(content.footer()) + "</footer>";
    }

    private Content resolveContent(SkinDefinition skin, AuthSkinsSettings settings) {
        var spec = skin == null ? new AuthSkin.Spec() : skin.spec();
        var source = spec.getContent() == null ? new AuthSkin.Content() : spec.getContent();
        var diy = settings.diy();
        var diyEnabled = diy.enabled();

        var brandName = firstNonBlank(diyEnabled ? diy.brandName() : null, source.getBrandName());
        // No fallback logo: Halo's own mark does not belong in a branded auth page. Skins
        // without a logoURL simply render the wordmark.
        var logoUrl = SafeValues.url(firstNonBlank(diyEnabled ? diy.logoUrl() : null,
            source.getLogoUrl()));
        var title = firstNonBlank(diyEnabled ? diy.title() : null, source.getTitle());
        var subtitle = firstNonBlank(diyEnabled ? diy.subtitle() : null, source.getSubtitle());
        var footer = firstNonBlank(diyEnabled ? diy.footer() : null, source.getFooter());

        return new Content(
            brandName,
            logoUrl,
            firstNonBlank(source.getBadge(), null),
            title,
            subtitle,
            firstNonBlank(source.getPanelTitle(), null),
            firstNonBlank(source.getPanelText(), null),
            footer,
            skin == null ? "card" : skin.layout(),
            resolveScheme(diy, skin));
    }

    private String resolveScheme(AuthSkinsSettings.Diy diy, SkinDefinition skin) {
        if (diy.enabled() && diy.colorScheme() != null) {
            var value = diy.colorScheme();
            if ("light".equals(value) || "dark".equals(value) || "auto".equals(value)) {
                return value;
            }
        }
        if (skin != null && skin.scheme() != null) {
            return skin.scheme();
        }
        return skin != null && "night".equals(skin.layout()) ? "dark" : "auto";
    }

    private String firstNonBlank(String first, String second) {
        if (first != null && !first.isBlank()) {
            return first.trim();
        }
        if (second != null && !second.isBlank()) {
            return second.trim();
        }
        return null;
    }

    private String safeToken(String value) {
        return value.replaceAll("[^a-zA-Z0-9_-]", "-");
    }

    /**
     * Content resolved for one page render.
     */
    private record Content(
        String brandName,
        String logoUrl,
        String panelBadge,
        String title,
        String subtitle,
        String panelTitle,
        String panelText,
        String footer,
        String layout,
        String scheme) {

        boolean hasPanel() {
            return panelTitle != null || panelText != null;
        }
    }
}
