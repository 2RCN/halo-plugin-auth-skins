package run.halo.authskins.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DefaultDataBufferFactory;
import org.springframework.http.MediaType;
import org.springframework.mock.http.server.reactive.MockServerHttpResponse;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import run.halo.authskins.settings.AuthSkinsSettings;
import run.halo.authskins.skin.AuthSkin;
import run.halo.authskins.skin.SkinDefinition;

/**
 * Guards the response decoration: Halo renders the login page through
 * {@code writeAndFlushWith}, so both write paths have to inject the skin.
 */
class SkinResponseDecoratorTest {

    private static final String HTML = """
        <!DOCTYPE html>
        <html><head><title>登录</title></head>
        <body class="gateway-page"><div class="gateway-wrapper"></div></body></html>
        """;

    private static final String CSS = ".gateway-page{background:#fff}";

    private SkinResponseDecorator decorator(MockServerHttpResponse response) {
        var spec = new AuthSkin.Spec();
        spec.setDisplayName("素白");
        spec.setLayout("card");
        var skin = new SkinDefinition("default", spec, "", true);
        var settings = AuthSkinsSettings.DEFAULT;
        return new SkinResponseDecorator(response, new AuthHtmlInjector(), skin, settings, CSS);
    }

    private MockServerHttpResponse htmlResponse() {
        var response = new MockServerHttpResponse();
        response.getHeaders().setContentType(MediaType.TEXT_HTML);
        return response;
    }

    private String bodyOf(MockServerHttpResponse response) {
        return response.getBodyAsString().block();
    }

    @Test
    @DisplayName("writeWith 也会注入皮肤")
    void injectsOnWriteWith() {
        var response = htmlResponse();
        var buffer = response.bufferFactory().wrap(HTML.getBytes(StandardCharsets.UTF_8));
        decorator(response).writeWith(Mono.just((DataBuffer) buffer)).block();

        var body = bodyOf(response);
        assertThat(body).contains("<style id=\"auth-skins-style\">");
        assertThat(body).contains(CSS);
        assertThat(body).contains("data-auth-skins=\"1\"");
        assertThat(body).contains("data-at-layout=\"card\"");
        assertThat(response.getHeaders().getContentLength()).isEqualTo(body.getBytes(
            StandardCharsets.UTF_8).length);
    }

    @Test
    @DisplayName("writeAndFlushWith（Thymeleaf 实际走的路径）也会注入皮肤")
    void injectsOnWriteAndFlushWith() {
        var response = htmlResponse();
        var factory = new DefaultDataBufferFactory();
        var half = HTML.length() / 2;
        var chunks = Flux.just(
            Mono.just(factory.wrap(HTML.substring(0, half).getBytes(StandardCharsets.UTF_8))),
            Mono.just(factory.wrap(HTML.substring(half).getBytes(StandardCharsets.UTF_8))));

        decorator(response).writeAndFlushWith(chunks).block();

        var body = bodyOf(response);
        assertThat(body).contains("<style id=\"auth-skins-style\">");
        assertThat(body).contains(CSS);
        assertThat(body).contains("data-auth-skins=\"1\"");
    }

    @Test
    @DisplayName("非 HTML 响应保持原样")
    void leavesNonHtmlUntouched() {
        var response = new MockServerHttpResponse();
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        var payload = "{\"ok\":true}";
        decorator(response)
            .writeWith(Mono.just(response.bufferFactory().wrap(payload.getBytes(StandardCharsets.UTF_8))))
            .block();

        assertThat(bodyOf(response)).isEqualTo(payload);
    }
}
