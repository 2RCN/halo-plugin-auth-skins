package run.halo.authskins.skin;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BundledSkinsTest {

    private final BundledSkins skins = new BundledSkins();

    @Test
    @DisplayName("自带六套套装，按 priority 升序")
    void loadsBundledSkins() {
        var all = skins.all();

        assertThat(all).extracting(SkinDefinition::id)
            .containsExactly("zangbai", "apple", "google", "github", "notion", "linear");
        assertThat(all).allSatisfy(skin -> {
            assertThat(skin.builtIn()).isTrue();
            assertThat(skin.displayName()).isNotBlank();
            assertThat(skin.layout()).isNotBlank();
            assertThat(skin.spec().getTokens()).isNotEmpty();
            assertThat(skin.css()).as("css of %s", skin.id()).contains(".at-");
        });
    }

    @Test
    @DisplayName("能按 id 查找，未知 id 返回空")
    void findsById() {
        assertThat(skins.find("linear")).isPresent();
        assertThat(skins.find("nope")).isEmpty();
    }

    @Test
    @DisplayName("没有套装再用 CSS 隐藏品牌图标：填了 logo 就必须能显示")
    void neverHidesBrandLogo() {
        for (var skin : skins.all()) {
            assertThat(skin.css())
                .as("stylesheet of %s", skin.id())
                .doesNotContainPattern("\\.at-brand-logo\\s*\\{[^}]*display:\\s*none");
        }
    }

    @Test
    @DisplayName("样式表缺失时返回空字符串而不是抛异常")
    void missingStylesheetIsEmpty() {
        assertThat(skins.readStylesheet("skins/does-not-exist.css")).isEmpty();
        assertThat(skins.readStylesheet(null)).isEmpty();
    }
}
