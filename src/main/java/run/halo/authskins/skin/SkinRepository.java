package run.halo.authskins.skin;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import run.halo.app.extension.ListOptions;
import run.halo.app.extension.ReactiveExtensionClient;
import run.halo.authskins.util.Json;

/**
 * Reads skins from both sources: bundled skins on the classpath and user skins stored as
 * {@link AuthSkin} extensions.
 */
@Slf4j
@Component
public class SkinRepository {

    public static final String FALLBACK_SKIN = "zangbai";

    private final BundledSkins bundledSkins;
    private final ReactiveExtensionClient client;

    public SkinRepository(BundledSkins bundledSkins, ReactiveExtensionClient client) {
        this.bundledSkins = bundledSkins;
        this.client = client;
    }

    /**
     * Resolves a skin by identifier. Bundled skins win over user skins with the same name, and
     * an unknown identifier falls back to the bundled default skin.
     */
    public Mono<SkinDefinition> resolve(String id) {
        return find(id).flatMap(Mono::justOrEmpty)
            .switchIfEmpty(find(FALLBACK_SKIN).flatMap(Mono::justOrEmpty))
            .switchIfEmpty(Mono.fromSupplier(this::emptySkin));
    }

    public Mono<Optional<SkinDefinition>> find(String id) {
        if (id == null || id.isBlank()) {
            return Mono.just(Optional.empty());
        }
        var bundled = bundledSkins.find(id);
        if (bundled.isPresent()) {
            return Mono.just(bundled);
        }
        return client.fetch(AuthSkin.class, id)
            .map(this::toDefinition)
            .map(Optional::of)
            .defaultIfEmpty(Optional.empty());
    }

    /**
     * All skins, bundled first (by priority) and then user skins (by priority).
     */
    public Flux<SkinDefinition> list() {
        return Mono.fromSupplier(bundledSkins::all)
            .flatMapMany(Flux::fromIterable)
            .concatWith(client.listAll(AuthSkin.class, ListOptions.builder().build(),
                    org.springframework.data.domain.Sort.unsorted())
                .map(this::toDefinition)
                .sort((left, right) -> Integer.compare(priority(left), priority(right))));
    }

    public List<SkinDefinition> bundled() {
        return bundledSkins.all();
    }

    public SkinDefinition toDefinition(AuthSkin skin) {
        var spec = skin.getSpec() == null ? new AuthSkin.Spec() : skin.getSpec();
        var css = spec.getCss();
        if (css == null || css.isBlank()) {
            css = bundledSkins.readStylesheet(spec.getStylesheet());
        }
        var id = skin.getMetadata() == null ? "custom" : skin.getMetadata().getName();
        return new SkinDefinition(id, spec, css == null ? "" : css, false);
    }

    /**
     * Copies a skin into a new, editable {@link AuthSkin} resource (used by "duplicate").
     */
    public AuthSkin copyOf(SkinDefinition source, String name, String displayName) {
        var spec = copySpec(source.spec());
        spec.setDisplayName(displayName);
        spec.setStylesheet(null);
        spec.setCss(source.css());
        var skin = new AuthSkin();
        var metadata = new run.halo.app.extension.Metadata();
        metadata.setName(name);
        metadata.setLabels(new LinkedHashMap<>(java.util.Map.of(AuthSkin.CUSTOM_LABEL, "true")));
        metadata.setAnnotations(new LinkedHashMap<>(java.util.Map.of(
            "authskins.halo.run/source", String.valueOf(source.id()))));
        skin.setMetadata(metadata);
        skin.setSpec(spec);
        return skin;
    }

    private AuthSkin.Spec copySpec(AuthSkin.Spec source) {
        return Json.mapper().convertValue(source, AuthSkin.Spec.class);
    }

    private int priority(SkinDefinition skin) {
        var priority = skin.spec().getPriority();
        return priority == null ? 0 : priority;
    }

    private SkinDefinition emptySkin() {
        var spec = new AuthSkin.Spec();
        spec.setDisplayName("Halo");
        return new SkinDefinition("empty", spec, "", true);
    }
}
