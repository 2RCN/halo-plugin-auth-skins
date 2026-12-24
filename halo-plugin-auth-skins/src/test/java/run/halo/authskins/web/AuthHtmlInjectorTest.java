package run.halo.authskins.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashSet;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import run.halo.authskins.settings.AuthSkinsSettings;
import run.halo.authskins.skin.AuthSkin;
import run.halo.authskins.skin.SkinDefinition;

class AuthHtmlInjectorTest {

    private static final String HALO_PAGE = """
        <!DOCTYPE html>
        <html lang="zh">
        <head>
          <meta charset="utf-8">
          <title>登录 - Halo</title>
        </head>
        <body class="gateway-page">
          <div class="gateway-wrapper">
            <img class="halo-logo" src="/images/logo.png" alt="Halo">
            <div class="halo-form-wrapper">
              <form class="halo-form" id="login-form" method="post" action="/login">
                <div class="form-item">
                  <label for="username">用户名</label>
                  <input class="form-input" id="username" name="username" type="text">
                </div>
                <button class="form-submit" type="submit">登录</button>
              </form>
            </div>
          </div>
        </body>
        </html>
        """;

    private final AuthHtmlInjector injector = new AuthHtmlInjector();

    private static AuthSkinsSettings settings(boolean diyEnabled, String customCss) {
        return new AuthSkinsSettings(
            true,
            "demo",
            new LinkedHashSet<>(Set.of("login", "signup")),
            false,
            "decorate",
            false,
            new AuthSkinsSettings.Diy(
                diyEnabled, null, null, "inherit", null, 0, -1, "inherit", null, null,
                null, null, null, null, null, "inherit", false, false, false, customCss,
                false, null, "inherit", "inherit", null,
            null, null, null, null, null));
    }

    @Test
    @DisplayName("样式注释里的 form-title 不会被当成页面原生标题")
    void ignoresMarkupInsideStylesheet() {
        var style = "<style id=\"docs\">/* pages ship <h1 class=\"form-title\"> */</style>";
        var page = HALO_PAGE.replace("<title>登录 - Halo</title>",
            "<title>登录 - Halo</title>" + style);
        var css = "/* signup pages ship their own <h1 class=\"form-title\"> */ body{}";

        var html = injector.inject(page, skin("zangbai", content()), AuthSkinsSettings.DEFAULT,
            css);

        assertThat(html).contains("<div class=\"at-head\">");
        assertThat(html).contains("<h1 class=\"at-title\">");
    }

    @Test
    @DisplayName("默认不显示语言切换与返回网站，也不依赖 DIY 开关")
    void hidesChromeByDefault() {
        var html = injector.inject(HALO_PAGE, skin("zangbai", content()),
            AuthSkinsSettings.DEFAULT, "");

        assertThat(html).doesNotContain("at-show-language");
        assertThat(html).doesNotContain("at-show-return");
        assertThat(AuthSkinsSettings.DEFAULT.diy().enabled()).isFalse();
        assertThat(AuthSkinsSettings.DEFAULT.diy().showLanguageSwitcher()).isFalse();
        assertThat(AuthSkinsSettings.DEFAULT.diy().showReturnToSite()).isFalse();
    }

    private static SkinDefinition skin(String layout, AuthSkin.Content content) {
        var spec = new AuthSkin.Spec();
        spec.setDisplayName("演示套装");
        spec.setLayout(layout);
        spec.setContent(content);
        return new SkinDefinition("demo", spec, ".demo{}", false);
    }

    private static AuthSkin.Content content() {
        var content = new AuthSkin.Content();
        content.setBrandName("我的站点");
        content.setTitle("欢迎回来");
        content.setSubtitle("登录后继续");
        content.setFooter("© 2026 我的站点");
        return content;
    }

    @Test
    @DisplayName("注入样式、标记与装饰块，且保留原生表单")
    void injectsDecorations() {
        var html = injector.inject(HALO_PAGE, skin("card", content()), settings(false, null),
            ".demo{color:red}");

        assertThat(html).contains("<style id=\"auth-skins-style\">.demo{color:red}</style>");
        assertThat(html).contains("data-auth-skins=\"1\"");
        assertThat(html).contains("class=\"gateway-page at-page at-skin-demo at-layout-card "
            + "at-has-brand at-has-heading at-has-footer\"");
        assertThat(html).contains("data-at-layout=\"card\"");
        assertThat(html).contains("data-at-scheme=\"auto\"");
        // decorative blocks
        assertThat(html).contains("<div class=\"at-brand\">");
        assertThat(html).contains("<div class=\"at-head\"><h1 class=\"at-title\">欢迎回来</h1>");
        assertThat(html).contains("<footer class=\"at-footer\">&copy; 2026 我的站点</footer>");
        // native form untouched
        assertThat(html).contains("<form class=\"halo-form\" id=\"login-form\"");
        assertThat(html).contains("name=\"username\"");
        // heading goes inside the form wrapper so it sits above the form
        assertThat(html).contains("<div class=\"halo-form-wrapper\"><div class=\"at-head\">");
    }

    @Test
    @DisplayName("注册页复用原生 h1.form-title，不重复标题")
    void reusesNativeTitle() {
        var signup = """
            <html><head></head><body class="gateway-page">
              <div class="gateway-wrapper">
                <div class="halo-form-wrapper">
                  <h1 class="form-title">注册</h1>
                  <form class="halo-form" id="signup-form"></form>
                </div>
              </div>
            </body></html>
            """;

        var html = injector.inject(signup, skin("card", content()), settings(false, null), "");

        assertThat(html).contains("<h1 class=\"form-title at-title\">注册</h1>");
        assertThat(html).doesNotContain("at-head");
        assertThat(html).doesNotContain("欢迎回来");
    }

    @Test
    @DisplayName("重复注入不会叠加")
    void injectionIsIdempotent() {
        var once = injector.inject(HALO_PAGE, skin("card", content()), settings(false, null), "");
        var twice = injector.inject(once, skin("card", content()), settings(false, null), "");

        assertThat(twice).isEqualTo(once);
        assertThat(occurrences(twice, "id=\"auth-skins-style\"")).isEqualTo(1);
    }

    @Test
    @DisplayName("没有可注入的 body 时保持原样")
    void degradesWithoutBody() {
        var fragment = "<div>plain fragment</div>";
        assertThat(injector.inject(fragment, skin("card", content()), settings(false, null), ""))
            .isEqualTo(fragment);
    }

    @Test
    @DisplayName("未知主题结构只做样式注入，不破坏页面")
    void survivesCustomThemeMarkup() {
        var custom = "<html><head></head><body><main><form></form></main></body></html>";
        var html = injector.inject(custom, skin("split", new AuthSkin.Content()),
            settings(false, null), ".x{}");

        assertThat(html).contains("<style id=\"auth-skins-style\">");
        assertThat(html).contains("<body class=\"at-page at-skin-demo at-layout-split\"");
        assertThat(html).doesNotContain("at-brand");
    }

    @Test
    @DisplayName("DIY 文案覆盖套装文案，隐藏项写入 body class")
    void diyOverridesContentAndAddsClasses() {
        var diy = new AuthSkinsSettings.Diy(
            true, "#123456", null, "inherit", null, 0, -1, "inherit", null, null,
            "DIY 站点", null, "DIY 标题", null, null, "dark", true, true, true, null,
            true, null, "inherit", "inherit", null,
            null, null, null, null, null);
        var settings = new AuthSkinsSettings(true, "demo",
            new LinkedHashSet<>(Set.of("login")), false, "decorate", false, diy);

        var html = injector.inject(HALO_PAGE, skin("card", content()), settings, "");

        assertThat(html).contains("<h1 class=\"at-title\">DIY 标题</h1>");
        assertThat(html).contains("at-show-language");
        assertThat(html).contains("at-show-return");
        assertThat(html).contains("at-hide-social");
        assertThat(html).contains("at-hide-signup-notice");
        assertThat(html).contains("data-at-scheme=\"dark\"");
    }

    @Test
    @DisplayName("内容会被转义，不能注入标签")
    void escapesContent() {
        var content = new AuthSkin.Content();
        content.setTitle("<script>alert(1)</script>");
        var html = injector.inject(HALO_PAGE, skin("card", content), settings(false, null), "");

        assertThat(html).doesNotContain("<script>alert(1)</script>");
        assertThat(html).contains("&lt;script&gt;alert(1)&lt;/script&gt;");
    }

    private static int occurrences(String text, String needle) {
        var count = 0;
        var index = text.indexOf(needle);
        while (index >= 0) {
            count++;
            index = text.indexOf(needle, index + needle.length());
        }
        return count;
    }
}
