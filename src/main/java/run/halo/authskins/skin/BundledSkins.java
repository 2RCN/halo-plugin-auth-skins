package run.halo.authskins.skin;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;
import org.springframework.util.StreamUtils;
import run.halo.authskins.util.Json;

/**
 * Loads the skins that ship with the plugin from {@code classpath:skins/*.json}.
 *
 * <p>Bundled skins live on the classpath instead of in the database so plugin upgrades can
 * improve them without migrating user data. When a user edits a bundled skin from the console,
 * the plugin creates a regular editable copy in the database.</p>
 */
@Slf4j
@Component
public class BundledSkins {

    private static final String LOCATION_PATTERN = "classpath*:skins/*.json";

    private volatile Map<String, SkinDefinition> cache;

    public BundledSkins() {
        // no injected dependencies: Halo's plugin context has no ObjectMapper bean
    }

    public List<SkinDefinition> all() {
        return cache().values().stream()
            .sorted(Comparator
                .comparing((SkinDefinition skin) ->
                    skin.spec().getPriority() == null ? 0 : skin.spec().getPriority())
                .thenComparing(SkinDefinition::displayName))
            .toList();
    }

    public Optional<SkinDefinition> find(String id) {
        return Optional.ofNullable(cache().get(id));
    }

    /**
     * Reads the stylesheet referenced by {@link AuthSkin.Spec#getStylesheet()} from the
     * classpath. Returns an empty string when the skin has no bundled stylesheet.
     *
     * <p>The plugin class loader is passed explicitly: Halo renders requests on Netty threads
     * whose thread context class loader is the host application's, and a resolver built from
     * that loader cannot see resources inside the plugin jar.</p>
     */
    public String readStylesheet(String location) {
        if (location == null || location.isBlank()) {
            return "";
        }
        var path = location.startsWith("classpath:") ? location.substring("classpath:".length())
            : location;
        try (InputStream in = new ClassPathResource(path, BundledSkins.class.getClassLoader())
            .getInputStream()) {
            return StreamUtils.copyToString(in, java.nio.charset.StandardCharsets.UTF_8);
        } catch (IOException e) {
            log.warn("Unable to read bundled skin stylesheet {}", location, e);
            return "";
        }
    }

    private Map<String, SkinDefinition> cache() {
        var current = cache;
        if (current == null) {
            synchronized (this) {
                current = cache;
                if (current == null) {
                    current = load();
                    cache = current;
                }
            }
        }
        return current;
    }

    private Map<String, SkinDefinition> load() {
        var result = new LinkedHashMap<String, SkinDefinition>();
        Resource[] resources;
        try {
            resources = new PathMatchingResourcePatternResolver(BundledSkins.class.getClassLoader())
                .getResources(LOCATION_PATTERN);
        } catch (IOException e) {
            throw new UncheckedIOException("Unable to list bundled skins", e);
        }
        for (Resource resource : resources) {
            var filename = resource.getFilename();
            if (filename == null || !filename.endsWith(".json")) {
                continue;
            }
            var id = filename.substring(0, filename.length() - ".json".length());
            try (InputStream in = resource.getInputStream()) {
                var spec = Json.mapper().readValue(in, AuthSkin.Spec.class);
                var css = readStylesheet(spec.getStylesheet());
                result.put(id, new SkinDefinition(id, spec, css, true));
            } catch (IOException e) {
                log.warn("Unable to load bundled skin {}", filename, e);
            }
        }
        log.info("Loaded {} bundled auth skins: {}", result.size(), result.keySet());
        return Map.copyOf(result);
    }
}
