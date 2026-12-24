package run.halo.authskins;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import run.halo.app.extension.ReactiveExtensionClient;
import run.halo.app.extension.SchemeManager;
import run.halo.app.plugin.PluginContext;
import run.halo.authskins.settings.SettingsStore;
import run.halo.authskins.skin.BundledSkins;
import run.halo.authskins.skin.CssRenderer;
import run.halo.authskins.skin.SkinRepository;
import run.halo.authskins.skin.SkinService;
import run.halo.authskins.web.AuthHtmlInjector;
import run.halo.authskins.web.AuthPageWebFilter;
import run.halo.authskins.web.PreviewRenderer;
import run.halo.authskins.web.SkinEndpoint;

/**
 * Wires the plugin's beans in a plain Spring context.
 *
 * <p>Halo creates one application context per plugin and only exposes a few beans to it
 * ({@code ReactiveExtensionClient}, {@code SchemeManager}, {@code PluginContext}, ...). This test
 * reproduces that constraint: if a component starts depending on a bean Halo does not publish
 * (for example an {@code ObjectMapper}), the context fails to refresh here instead of inside a
 * running Halo instance.</p>
 */
class PluginContextWiringTest {

    @Test
    @DisplayName("插件上下文只依赖 Halo 公开的 bean 也能完整装配")
    void wiresWithoutHaloInternalBeans() {
        try (var context = new AnnotationConfigApplicationContext()) {
            context.registerBean(ReactiveExtensionClient.class,
                () -> mock(ReactiveExtensionClient.class));
            context.registerBean(SchemeManager.class, () -> mock(SchemeManager.class));
            context.registerBean(PluginContext.class, () -> mock(PluginContext.class));
            context.scan("run.halo.authskins");
            context.refresh();

            assertThat(context.getBean(AuthSkinsPlugin.class)).isNotNull();
            assertThat(context.getBean(SettingsStore.class)).isNotNull();
            assertThat(context.getBean(BundledSkins.class).all()).hasSize(6);
            assertThat(context.getBean(SkinRepository.class)).isNotNull();
            assertThat(context.getBean(CssRenderer.class)).isNotNull();
            assertThat(context.getBean(SkinService.class)).isNotNull();
            assertThat(context.getBean(AuthHtmlInjector.class)).isNotNull();
            assertThat(context.getBean(PreviewRenderer.class)).isNotNull();
            assertThat(context.getBean(SkinEndpoint.class)).isNotNull();
            assertThat(context.getBean(AuthPageWebFilter.class)).isNotNull();

            // the mapper must not be a bean dependency: it is owned by the plugin itself
            assertThat(context.getBeanNamesForType(
                com.fasterxml.jackson.databind.ObjectMapper.class)).isEmpty();
        }
    }
}
