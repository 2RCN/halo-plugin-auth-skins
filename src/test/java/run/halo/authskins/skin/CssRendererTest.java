package run.halo.authskins.skin;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashSet;
import java.util.Set;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import run.halo.authskins.settings.AuthSkinsSettings;

class CssRendererTest {

    private static BundledSkins bundledSkins;
    private static CssRenderer renderer;

    @BeforeAll
    static void setUp() {
        bundledSkins = new BundledSkins();
        renderer = new CssRenderer(bundledSkins);
    }

    private static AuthSkinsSettings.Diy diy(String primary, String backgroundType,
        String backgroundValue, int radius, String customCss) {
        return new AuthSkinsSettings.Diy(
            true, primary, null, backgroundType, backgroundValue, 0, radius, "inherit", null,
            null, null, null, null, null, null, "inherit", false, false, false, customCss,
            true, null, "inherit", "inherit", null,
            null, null, null, null, null);
    }

    private static AuthSkinsSettings settings(AuthSkinsSettings.Diy diy) {
        return new AuthSkinsSettings(true, "zangbai",
            new LinkedHashSet<>(Set.of("login")), false, "decorate", false, diy);
    }

    @Test
    @DisplayName("六套内置套装都能渲染出样式")
    void rendersEveryBundledSkin() {
        assertThat(bundledSkins.all()).hasSize(6);
        for (var skin : bundledSkins.all()) {
            var css = renderer.render(skin, settings(AuthSkinsSettings.Diy.DEFAULT));
            assertThat(css).as("css of %s", skin.id()).contains(".at-page");
            assertThat(skin.css()).as("stylesheet of %s", skin.id()).isNotBlank();
        }
    }

    @Test
    @DisplayName("设计变量映射到 Halo 变量与 --at-* 变量")
    void mapsTokens() {
        var skin = bundledSkins.find("zangbai").orElseThrow();
        var css = renderer.render(skin, settings(AuthSkinsSettings.Diy.DEFAULT));

        assertThat(css).contains("--color-primary:#111111");
        assertThat(css).contains("--rounded-base:10px");
        assertThat(css).contains("--at-card-radius:14px");
        assertThat(css).contains("--at-max-width:23em");

        var linear = renderer.render(bundledSkins.find("linear").orElseThrow(),
            settings(AuthSkinsSettings.Diy.DEFAULT));
        assertThat(linear).contains("--at-bg-image:radial-gradient");
    }

    @Test
    @DisplayName("暗夜套装带自己的暗色变量")
    void emitsDarkTokens() {
        var skin = bundledSkins.find("github").orElseThrow();
        var css = renderer.render(skin, settings(AuthSkinsSettings.Diy.DEFAULT));

        assertThat(css).contains("body.at-page[data-at-scheme=\"dark\"]");
        assertThat(css).contains("@media (prefers-color-scheme: dark)");
    }

    @Test
    @DisplayName("DIY 覆盖排在套装变量之后，自定义 CSS 排最后")
    void diyWinsOverSkin() {
        var skin = bundledSkins.find("zangbai").orElseThrow();
        var css = renderer.render(skin, settings(diy("#ff0000", "color", "#0f172a", 8,
            ".halo-logo{display:none}")));

        var skinToken = css.indexOf("--color-primary:#111111");
        var diyToken = css.indexOf("--color-primary:#ff0000");
        var customCss = css.indexOf(".halo-logo{display:none}");

        assertThat(skinToken).isGreaterThan(-1);
        assertThat(diyToken).isGreaterThan(skinToken);
        assertThat(customCss).isGreaterThan(diyToken);
        assertThat(css).contains("--at-bg:#0f172a");
        assertThat(css).contains("--rounded-base:8px");
    }

    @Test
    @DisplayName("DIY 版式项与高级变量覆盖都能生效")
    void diyLayoutAndTokenOverrides() {
        var skin = bundledSkins.find("zangbai").orElseThrow();
        var diy = new AuthSkinsSettings.Diy(
            true, null, null, "inherit", null, 0, -1, "inherit", null, null,
            null, null, null, null, null, "inherit", true, false, false, null,
            true, "30", "roomy", "large",
            "--at-accent:#e11d48\n--at-card-radius:2px\n<script>bad()</script>",
            null, null, null, null, null);
        var css = renderer.render(skin, settings(diy));

        assertThat(css).contains("--at-max-width:30.0em");
        assertThat(css).contains("--at-heading-size:2.15em");
        assertThat(css).contains("--at-card-padding:2.9em");
        assertThat(css).contains("--at-accent:#e11d48");
        assertThat(css).contains("--at-card-radius:2px");
        assertThat(css).doesNotContain("<script>");
    }

    @Test
    @DisplayName("DIY 主色同时作用在按钮与焦点描边，卡片底色等也能覆盖")
    void diyColorsReachTheVisibleParts() {
        var skin = bundledSkins.find("zangbai").orElseThrow();
        var diy = new AuthSkinsSettings.Diy(
            true, "#e11d48", "#0ea5e9", "inherit", null, 0, -1, "inherit", null, null,
            null, null, null, null, null, "inherit", false, false, false, null,
            false, null, "inherit", "inherit", null,
            null, "#fafafa", "#f2f2f2", "#dddddd", "#ffffff");
        var css = renderer.render(skin, settings(diy));

        assertThat(css).contains("--color-primary:#e11d48");
        assertThat(css).contains("--at-button-bg:#e11d48");
        // 强调色覆盖在 --at-accent 上，是最终生效的那个
        assertThat(css).contains("--at-accent:#0ea5e9");
        assertThat(css).contains("--color-link:#0ea5e9");
        assertThat(css).contains("--at-focus-ring:rgba(14, 165, 233, 0.25)");
        assertThat(css).contains("--at-card-bg:#fafafa");
        assertThat(css).contains("--at-input-bg:#f2f2f2");
        assertThat(css).contains("--at-border-soft:#dddddd");
        assertThat(css).contains("--at-button-text:#ffffff");
    }

    @Test
    @DisplayName("附件库里选的背景图优先生效")
    void attachmentBackgroundWins() {
        var skin = bundledSkins.find("zangbai").orElseThrow();
        var diy = new AuthSkinsSettings.Diy(
            true, null, null, "image", "https://example.com/a.jpg", 0, -1, "inherit", null,
            null, null, null, null, null, null, "inherit", false, false, false, null,
            false, null, "inherit", "inherit", null,
            "/upload/picked.jpg", null, null, null, null);
        var css = renderer.render(skin, settings(diy));

        assertThat(css).contains("url(\"/upload/picked.jpg\")");
        assertThat(css).doesNotContain("a.jpg");
    }

    @Test
    @DisplayName("非法颜色、渐变与 URL 被丢弃")
    void dropsUnsafeValues() {
        var skin = bundledSkins.find("zangbai").orElseThrow();
        var css = renderer.render(skin, settings(diy("not-a-color", "image",
            "javascript:alert(1)", -1, null)));

        assertThat(css).doesNotContain("not-a-color");
        assertThat(css).doesNotContain("javascript:");
    }

    @Test
    @DisplayName("自定义 CSS 不能闭合 style 标签")
    void escapesStyleBreakout() {
        var skin = bundledSkins.find("zangbai").orElseThrow();
        var css = renderer.render(skin, settings(diy(null, "inherit", null, -1,
            "body{color:red}</style><script>alert(1)</script>")));

        assertThat(css).doesNotContain("</style>");
        assertThat(css).contains("<\\/style>");
    }
}
