package run.halo.authskins.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AuthPageWebFilterTest {

    @Test
    @DisplayName("认证页路径映射到设置里的页面标识")
    void mapsPathsToScopes() {
        assertThat(AuthPageWebFilter.scopeOf("/login")).isEqualTo("login");
        assertThat(AuthPageWebFilter.scopeOf("/LOGIN")).isEqualTo("login");
        assertThat(AuthPageWebFilter.scopeOf("/signup")).isEqualTo("signup");
        assertThat(AuthPageWebFilter.scopeOf("/logout")).isEqualTo("logout");
        assertThat(AuthPageWebFilter.scopeOf("/password-reset")).isEqualTo("password-reset");
        assertThat(AuthPageWebFilter.scopeOf("/password-reset/email")).isEqualTo("password-reset");
        assertThat(AuthPageWebFilter.scopeOf("/challenges/two-factor/totp"))
            .isEqualTo("two-factor");
    }

    @Test
    @DisplayName("非认证页不处理")
    void ignoresOtherPaths() {
        assertThat(AuthPageWebFilter.scopeOf("/")).isNull();
        assertThat(AuthPageWebFilter.scopeOf("/archives")).isNull();
        assertThat(AuthPageWebFilter.scopeOf("/login/extra")).isNull();
        assertThat(AuthPageWebFilter.scopeOf(null)).isNull();
    }
}
