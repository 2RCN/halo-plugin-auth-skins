package run.halo.authskins.web;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.reactivestreams.Publisher;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponseDecorator;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import run.halo.app.security.AfterSecurityWebFilter;
import run.halo.authskins.settings.AuthSkinsSettings;
import run.halo.authskins.settings.SettingsStore;
import run.halo.authskins.skin.CssRenderer;
import run.halo.authskins.skin.SkinRepository;

/**
 * Applies the active skin to Halo's authentication pages.
 *
 * <p>The filter runs after Spring Security, so credentials, CSRF, sessions and redirects are
 * already handled by Halo. It only decorates the HTML response of GET requests, which means
 * the login flow keeps working even if a skin is broken.</p>
 */
@Component
@Order(Ordered.LOWEST_PRECEDENCE)
@lombok.extern.slf4j.Slf4j
public class AuthPageWebFilter implements AfterSecurityWebFilter {

    private final SettingsStore settingsStore;
    private final SkinRepository skinRepository;
    private final CssRenderer cssRenderer;
    private final AuthHtmlInjector injector;

    public AuthPageWebFilter(SettingsStore settingsStore, SkinRepository skinRepository,
        CssRenderer cssRenderer, AuthHtmlInjector injector) {
        this.settingsStore = settingsStore;
        this.skinRepository = skinRepository;
        this.cssRenderer = cssRenderer;
        this.injector = injector;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        if (!HttpMethod.GET.equals(exchange.getRequest().getMethod())) {
            return chain.filter(exchange);
        }
        var path = exchange.getRequest().getPath().pathWithinApplication().value();
        var scope = scopeOf(path);
        if (scope == null) {
            return chain.filter(exchange);
        }
        log.debug("Auth page request {} matched scope {}", path, scope);
        return settingsStore.readGroups()
            .map(AuthSkinsSettings::from)
            .flatMap(settings -> {
                log.debug("Settings enabled={}, activeSkin={}, pages={}", settings.enabled(),
                    settings.activeSkin(), settings.pages());
                if (!settings.appliesTo(scope)) {
                    log.debug("Skin not applied to scope {}", scope);
                    return chain.filter(exchange);
                }
                return skinRepository.resolve(settings.activeSkin())
                    .flatMap(skin -> {
                        var css = cssRenderer.render(skin, settings);
                        log.debug("Applying skin {} to {} ({} chars of css)", skin.displayName(),
                            path, css.length());
                        var decorated = exchange.mutate()
                            .response(new SkinResponseDecorator(exchange.getResponse(), injector,
                                skin, settings, css))
                            .build();
                        return chain.filter(decorated);
                    });
            })
            .onErrorResume(error -> {
                // Never break authentication because of a skin: fall back to the native page.
                log.warn("Failed to apply auth skin to {}, falling back to the native page", path, error);
                return chain.filter(exchange);
            });
    }

    /**
     * Maps a request path to the scope used by the "pages" setting.
     */
    static String scopeOf(String path) {
        var normalized = path == null ? "" : path.toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "/login" -> AuthSkinsSettings.SCOPE_LOGIN;
            case "/signup" -> AuthSkinsSettings.SCOPE_SIGNUP;
            case "/logout" -> AuthSkinsSettings.SCOPE_LOGOUT;
            default -> {
                if (normalized.startsWith("/password-reset")) {
                    yield AuthSkinsSettings.SCOPE_PASSWORD_RESET;
                }
                if (normalized.startsWith("/challenges/")) {
                    yield AuthSkinsSettings.SCOPE_TWO_FACTOR;
                }
                yield null;
            }
        };
    }

}
