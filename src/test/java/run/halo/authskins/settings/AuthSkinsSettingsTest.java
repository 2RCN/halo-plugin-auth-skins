package run.halo.authskins.settings;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AuthSkinsSettingsTest {

    @Test
    @DisplayName("空配置回落到默认值")
    void fallsBackToDefaults() {
        var settings = AuthSkinsSettings.from(Map.of());

        assertThat(settings.enabled()).isTrue();
        assertThat(settings.activeSkin()).isEqualTo("zangbai");
        assertThat(settings.pages()).containsExactly("login", "signup", "logout",
            "password-reset", "two-factor");
        assertThat(settings.diy().enabled()).isFalse();
    }

    @Test
    @DisplayName("表单值宽松解析：字符串布尔、数字字符串、逗号分隔列表")
    void parsesLooselyTypedValues() {
        var settings = AuthSkinsSettings.from(Map.of(
            SettingsStore.GROUP_BASIC, Map.of(
                "enabled", "false",
                "activeSkin", "apple",
                "pages", "login, password-reset"),
            SettingsStore.GROUP_DIY, Map.of(
                "diyEnabled", "true",
                "primaryColor", "#123456",
                "radius", "12",
                "backgroundOverlay", "40")));

        assertThat(settings.enabled()).isFalse();
        assertThat(settings.activeSkin()).isEqualTo("apple");
        assertThat(settings.pages()).containsExactly("login", "password-reset");
        assertThat(settings.diy().enabled()).isTrue();
        assertThat(settings.diy().radius()).isEqualTo(12);
        assertThat(settings.diy().backgroundOverlay()).isEqualTo(40);
    }

    @Test
    @DisplayName("关闭开关或注入模式为 off 时不影响页面")
    void activeFlag() {
        var off = new AuthSkinsSettings(false, "zangbai", java.util.Set.of("login"), false,
            "decorate", false, AuthSkinsSettings.Diy.DEFAULT);
        var debugOff = new AuthSkinsSettings(true, "zangbai", java.util.Set.of("login"), false,
            "off", false, AuthSkinsSettings.Diy.DEFAULT);

        assertThat(off.appliesTo("login")).isFalse();
        assertThat(debugOff.appliesTo("login")).isFalse();
    }

    @Test
    @DisplayName("只对勾选的页面生效，all 表示全部")
    void appliesToSelectedPages() {
        var settings = new AuthSkinsSettings(true, "zangbai", java.util.Set.of("signup"), false,
            "decorate", false, AuthSkinsSettings.Diy.DEFAULT);
        var all = new AuthSkinsSettings(true, "zangbai", java.util.Set.of("all"), false,
            "decorate", false, AuthSkinsSettings.Diy.DEFAULT);

        assertThat(settings.appliesTo("login")).isFalse();
        assertThat(settings.appliesTo("signup")).isTrue();
        assertThat(all.appliesTo("two-factor")).isTrue();
    }

    @Test
    @DisplayName("多选值也可以直接来自列表")
    void acceptsListValues() {
        var settings = AuthSkinsSettings.from(Map.of(
            SettingsStore.GROUP_BASIC, Map.of("pages", List.of("login", "logout"))));

        assertThat(settings.pages()).containsExactly("login", "logout");
    }
}
