package run.halo.authskins.web;

import java.nio.charset.StandardCharsets;
import lombok.extern.slf4j.Slf4j;
import org.reactivestreams.Publisher;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.http.server.reactive.ServerHttpResponseDecorator;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import run.halo.authskins.settings.AuthSkinsSettings;
import run.halo.authskins.skin.SkinDefinition;

/**
 * Buffers the rendered authentication page, injects the skin and writes it back.
 *
 * <p>Both {@code writeWith} and {@code writeAndFlushWith} are overridden on purpose: Thymeleaf
 * renders the login page through {@code writeAndFlushWith}, and
 * {@link ServerHttpResponseDecorator}'s default implementation of that method forwards straight
 * to the delegate, which would silently skip the injection entirely.</p>
 */
@Slf4j
final class SkinResponseDecorator extends ServerHttpResponseDecorator {

    private final AuthHtmlInjector injector;
    private final SkinDefinition skin;
    private final AuthSkinsSettings settings;
    private final String css;

    SkinResponseDecorator(ServerHttpResponse delegate, AuthHtmlInjector injector,
        SkinDefinition skin, AuthSkinsSettings settings, String css) {
        super(delegate);
        this.injector = injector;
        this.skin = skin;
        this.settings = settings;
        this.css = css;
    }

    @Override
    public Mono<Void> writeWith(Publisher<? extends DataBuffer> body) {
        if (!isHtml()) {
            log.debug("Skipping skin injection: content type is {}",
                getDelegate().getHeaders().getContentType());
            return super.writeWith(body);
        }
        return DataBufferUtils.join(body)
            .map(this::injectInto)
            .flatMap(this::writeBytes)
            .switchIfEmpty(Mono.defer(() -> super.setComplete()));
    }

    @Override
    public Mono<Void> writeAndFlushWith(
        Publisher<? extends Publisher<? extends DataBuffer>> body) {
        if (!isHtml()) {
            return super.writeAndFlushWith(body);
        }
        return DataBufferUtils.join(Flux.from(body).concatMap(Flux::from))
            .map(this::injectInto)
            .flatMap(this::writeBytes)
            .switchIfEmpty(Mono.defer(() -> super.setComplete()));
    }

    private boolean isHtml() {
        var headers = getDelegate().getHeaders();
        var contentType = headers.getContentType();
        return contentType != null && MediaType.TEXT_HTML.isCompatibleWith(contentType)
            && headers.getFirst(HttpHeaders.CONTENT_ENCODING) == null;
    }

    private byte[] injectInto(DataBuffer buffer) {
        try {
            var bytes = new byte[buffer.readableByteCount()];
            buffer.read(bytes);
            var html = new String(bytes, StandardCharsets.UTF_8);
            var injected = injector.inject(html, skin, settings, css);
            log.debug("Injected skin into {} bytes of html, result {} bytes", bytes.length,
                injected.length());
            return injected.getBytes(StandardCharsets.UTF_8);
        } finally {
            DataBufferUtils.release(buffer);
        }
    }

    private Mono<Void> writeBytes(byte[] bytes) {
        var headers = getDelegate().getHeaders();
        headers.remove(HttpHeaders.CONTENT_ENCODING);
        headers.setContentLength(bytes.length);
        return super.writeWith(Mono.just(getDelegate().bufferFactory().wrap(bytes)));
    }
}
