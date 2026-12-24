package run.halo.authskins.web;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import reactor.core.publisher.Mono;
import run.halo.app.plugin.ApiVersion;
import run.halo.authskins.settings.AuthSkinsSettings;
import run.halo.authskins.settings.SettingsStore;
import run.halo.authskins.skin.SkinRepository;
import run.halo.authskins.skin.SkinService;

/**
 * Console API of the plugin, mounted at
 * {@code /apis/authskins.halo.run/v1alpha1}.
 *
 * <p>Mutating endpoints are protected by the plugin role template and therefore require the
 * "manage plugins" permission.</p>
 */
@ApiVersion("authskins.halo.run/v1alpha1")
@RestController
@RequestMapping("/")
public class SkinEndpoint {

    private final SkinService skinService;
    private final SkinRepository repository;
    private final PreviewRenderer previewRenderer;
    private final SettingsStore settingsStore;

    public SkinEndpoint(SkinService skinService, SkinRepository repository,
        PreviewRenderer previewRenderer, SettingsStore settingsStore) {
        this.skinService = skinService;
        this.repository = repository;
        this.previewRenderer = previewRenderer;
        this.settingsStore = settingsStore;
    }

    @GetMapping("/skins")
    public Mono<SkinService.GalleryState> list() {
        return skinService.gallery();
    }

    @PostMapping("/skins/{name}/activate")
    public Mono<Map<String, Object>> activate(@PathVariable String name) {
        return skinService.activate(name).thenReturn(Map.of("ok", true, "activeSkin", name));
    }

    @PostMapping("/skins/{name}/duplicate")
    public Mono<Map<String, Object>> duplicate(@PathVariable String name,
        @RequestParam(required = false) String displayName) {
        return skinService.duplicate(name, displayName)
            .map(skin -> Map.of(
                "name", skin.getMetadata().getName(),
                "displayName", skin.getSpec().getDisplayName()));
    }

    @PostMapping("/skins")
    public Mono<Map<String, Object>> importSkin(@RequestBody JsonNode document) {
        return skinService.importSkin(document)
            .map(skin -> Map.of(
                "name", skin.getMetadata().getName(),
                "displayName", skin.getSpec().getDisplayName()));
    }

    @PutMapping("/skins/{name}")
    public Mono<Map<String, Object>> update(@PathVariable String name,
        @RequestBody JsonNode document) {
        return skinService.update(name, document)
            .map(skin -> Map.of(
                "name", skin.getMetadata().getName(),
                "displayName", skin.getSpec().getDisplayName()));
    }

    @DeleteMapping("/skins/{name}")
    public Mono<Map<String, Object>> delete(@PathVariable String name) {
        return skinService.delete(name).thenReturn(Map.of("ok", true));
    }

    @GetMapping("/skins/{name}/export")
    public Mono<JsonNode> export(@PathVariable String name) {
        return skinService.export(name);
    }

    /**
     * Renders an HTML preview of a skin. The console shows it inside an iframe.
     */
    @GetMapping(value = "/preview/{name}", produces = MediaType.TEXT_HTML_VALUE)
    public Mono<ResponseEntity<String>> preview(@PathVariable String name,
        @RequestParam(required = false, defaultValue = "false") boolean diy) {
        return settingsStore.readGroups()
            .flatMap(groups -> {
                var settings = AuthSkinsSettings.from(groups);
                var effective = diy ? settings : withoutDiy(settings);
                return repository.find(name)
                    .flatMap(optional -> optional
                        .map(skin -> Mono.just(ResponseEntity.ok()
                            .contentType(MediaType.TEXT_HTML)
                            .header("Cache-Control", "no-store")
                            .body(previewRenderer.render(skin, effective))))
                        .orElseGet(() -> Mono.error(new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Skin " + name + " does not exist"))));
            });
    }

    private AuthSkinsSettings withoutDiy(AuthSkinsSettings settings) {
        return new AuthSkinsSettings(
            settings.enabled(),
            settings.activeSkin(),
            settings.pages(),
            settings.keepBrandMark(),
            "decorate",
            false,
            AuthSkinsSettings.Diy.DEFAULT);
    }
}
