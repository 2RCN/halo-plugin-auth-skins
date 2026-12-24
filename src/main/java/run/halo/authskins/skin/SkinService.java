package run.halo.authskins.skin;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import run.halo.app.extension.ReactiveExtensionClient;
import run.halo.authskins.settings.AuthSkinsSettings;
import run.halo.authskins.settings.SettingsStore;
import run.halo.authskins.util.Json;

/**
 * Application service behind the console gallery: list, apply, duplicate, import, edit, delete
 * and export skins.
 */
@Service
public class SkinService {

    private static final int MAX_CSS_LENGTH = 200_000;
    private static final int MAX_DISPLAY_NAME_LENGTH = 60;

    private final SkinRepository repository;
    private final ReactiveExtensionClient client;
    private final SettingsStore settingsStore;

    public SkinService(SkinRepository repository, ReactiveExtensionClient client,
        SettingsStore settingsStore) {
        this.repository = repository;
        this.client = client;
        this.settingsStore = settingsStore;
    }

    /**
     * Loads the gallery state: every skin plus which one is currently applied.
     */
    public Mono<GalleryState> gallery() {
        return settingsStore.readGroups()
            .flatMap(groups -> {
                var settings = AuthSkinsSettings.from(groups);
                return repository.list().collectList()
                    .map(skins -> {
                        var items = skins.stream()
                            .map(skin -> toSummary(skin, skin.id().equals(settings.activeSkin())))
                            .toList();
                        return new GalleryState(items, settings.activeSkin(), settings.enabled(),
                            settings.diy().enabled());
                    });
            });
    }

    public Mono<Void> activate(String id) {
        return repository.find(id)
            .flatMap(optional -> optional
                .map(skin -> settingsStore.updateGroup(SettingsStore.GROUP_BASIC,
                    Map.of("activeSkin", skin.id())))
                .orElseGet(() -> Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Skin " + id + " does not exist"))));
    }

    public Mono<AuthSkin> duplicate(String id, String displayName) {
        return repository.find(id)
            .flatMap(optional -> optional
                .map(skin -> {
                    var name = nextName();
                    var name1 = displayName == null || displayName.isBlank()
                        ? skin.displayName() + " 副本"
                        : displayName;
                    return client.create(repository.copyOf(skin, name, name1));
                })
                .orElseGet(() -> Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Skin " + id + " does not exist"))));
    }

    /**
     * Imports a skin document. Accepts either a full {@code AuthSkin} resource or a bare spec.
     */
    public Mono<AuthSkin> importSkin(JsonNode document) {
        var specNode = document.has("spec") ? document.get("spec") : document;
        if (specNode == null || !specNode.isObject()) {
            return Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "请求体需要是套装 JSON 或套装 spec 对象"));
        }
        AuthSkin.Spec spec;
        try {
            spec = Json.mapper().treeToValue(specNode, AuthSkin.Spec.class);
        } catch (Exception e) {
            return Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "无法解析套装内容：" + e.getMessage()));
        }
        var validation = validate(spec);
        if (validation != null) {
            return Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, validation));
        }
        var name = nextName();
        spec.setDisplayName(spec.getDisplayName().trim());
        var skin = new AuthSkin();
        var metadata = new run.halo.app.extension.Metadata();
        metadata.setName(name);
        metadata.setLabels(new LinkedHashMap<>(Map.of(AuthSkin.CUSTOM_LABEL, "true")));
        metadata.setAnnotations(new LinkedHashMap<>(Map.of(
            "authskins.halo.run/imported", "true")));
        skin.setMetadata(metadata);
        skin.setSpec(spec);
        return client.create(skin);
    }

    /**
     * Updates an editable (user) skin. Bundled skins are read-only; duplicate them first.
     */
    public Mono<AuthSkin> update(String name, JsonNode document) {
        return client.fetch(AuthSkin.class, name)
            .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND,
                "套装 " + name + " 不存在或为内置套装，请先复制再编辑")))
            .flatMap(existing -> {
                var specNode = document.has("spec") ? document.get("spec") : document;
                AuthSkin.Spec incoming;
                try {
                    incoming = Json.mapper().treeToValue(specNode, AuthSkin.Spec.class);
                } catch (Exception e) {
                    return Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "无法解析套装内容：" + e.getMessage()));
                }
                var validation = validate(incoming);
                if (validation != null) {
                    return Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, validation));
                }
                incoming.setDisplayName(incoming.getDisplayName().trim());
                incoming.setCss(incoming.getCss());
                existing.setSpec(incoming);
                return client.update(existing);
            });
    }

    public Mono<Void> delete(String name) {
        return client.fetch(AuthSkin.class, name)
            .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND,
                "套装 " + name + " 不存在或为内置套装，内置套装不可删除")))
            .flatMap(skin -> settingsStore.readGroup(SettingsStore.GROUP_BASIC)
                .flatMap(basic -> {
                    if (name.equals(String.valueOf(basic.get("activeSkin")))) {
                        return Mono.error(new ResponseStatusException(HttpStatus.CONFLICT,
                            "该套装正在使用中，请先切换到其他套装"));
                    }
                    return client.delete(skin);
                }))
            .then();
    }

    /**
     * Exports a skin as an {@code AuthSkin} document that can be imported on another site.
     */
    public Mono<JsonNode> export(String id) {
        return repository.find(id)
            .flatMap(optional -> optional
                .map(skin -> {
                    var document = Json.mapper().createObjectNode();
                    document.put("apiVersion", AuthSkin.GROUP + "/" + AuthSkin.VERSION);
                    document.put("kind", AuthSkin.KIND);
                    var metadata = document.putObject("metadata");
                    metadata.put("name", skin.id());
                    document.set("spec", Json.mapper().valueToTree(skin.spec()));
                    return Mono.just((JsonNode) document);
                })
                .orElseGet(() -> Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Skin " + id + " does not exist"))));
    }

    private SkinSummary toSummary(SkinDefinition skin, boolean active) {
        return new SkinSummary(
            skin.id(),
            skin.displayName(),
            skin.spec().getDescription(),
            skin.spec().getAuthor(),
            skin.layout(),
            skin.spec().getTags() == null ? List.of() : skin.spec().getTags(),
            skin.builtIn(),
            active,
            skin.spec().getPriority() == null ? 0 : skin.spec().getPriority(),
            skin.spec().getTokens() == null ? Map.of() : skin.spec().getTokens(),
            skin.spec().getContent(),
            "/apis/" + AuthSkin.GROUP + "/" + AuthSkin.VERSION + "/preview/" + skin.id());
    }

    private String validate(AuthSkin.Spec spec) {
        if (spec.getDisplayName() == null || spec.getDisplayName().isBlank()) {
            return "套装名称不能为空";
        }
        if (spec.getDisplayName().trim().length() > MAX_DISPLAY_NAME_LENGTH) {
            return "套装名称不能超过 " + MAX_DISPLAY_NAME_LENGTH + " 个字符";
        }
        if (spec.getCss() != null && spec.getCss().length() > MAX_CSS_LENGTH) {
            return "套装 CSS 过大，请控制在 " + MAX_CSS_LENGTH + " 个字符以内";
        }
        if (spec.getLayout() != null) {
            spec.setLayout(spec.getLayout().replaceAll("[^a-zA-Z0-9_-]", ""));
        }
        return null;
    }

    private String nextName() {
        return "skin-" + Long.toString(System.currentTimeMillis(), 36);
    }

    /**
     * Gallery payload returned to the console.
     */
    public record GalleryState(List<SkinSummary> items, String activeSkin, boolean enabled,
        boolean diyEnabled) {
    }

    /**
     * A skin as shown in the console gallery.
     */
    public record SkinSummary(
        String name,
        String displayName,
        String description,
        String author,
        String layout,
        List<String> tags,
        boolean builtIn,
        boolean active,
        int priority,
        Map<String, String> tokens,
        AuthSkin.Content content,
        String previewUrl) {
    }
}
