package run.halo.authskins.settings;

import com.fasterxml.jackson.core.type.TypeReference;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;
import run.halo.app.extension.ConfigMap;
import run.halo.app.extension.Metadata;
import run.halo.app.extension.ReactiveExtensionClient;
import run.halo.authskins.util.Json;

/**
 * Reads and writes the plugin's {@link ConfigMap} (the storage behind its settings form).
 *
 * <p>Every settings group is stored as a JSON object in the ConfigMap data, so partial or
 * missing groups are tolerated.</p>
 */
@Slf4j
@Component
public class SettingsStore {

    public static final String CONFIG_MAP_NAME = "zb-auth-skins-config";

    public static final String GROUP_BASIC = "basic";
    public static final String GROUP_DIY = "diy";
    public static final String GROUP_ADVANCED = "advanced";

    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };

    private final ReactiveExtensionClient client;

    public SettingsStore(ReactiveExtensionClient client) {
        this.client = client;
    }

    /**
     * Returns all settings groups, parsed from the ConfigMap data. Unknown or malformed values
     * are skipped so a broken save never takes the authentication pages down.
     */
    public Mono<Map<String, Map<String, Object>>> readGroups() {
        return client.fetch(ConfigMap.class, CONFIG_MAP_NAME)
            .map(this::parse)
            .defaultIfEmpty(Map.of());
    }

    public Mono<Map<String, Object>> readGroup(String group) {
        return readGroups().map(groups -> groups.getOrDefault(group, Map.of()));
    }

    /**
     * Merges the given values into one settings group and saves the ConfigMap.
     */
    public Mono<Void> updateGroup(String group, Map<String, Object> values) {
        return client.fetch(ConfigMap.class, CONFIG_MAP_NAME)
            .flatMap(configMap -> {
                var data = new LinkedHashMap<>(
                    configMap.getData() == null ? Map.<String, String>of() : configMap.getData());
                var merged = new LinkedHashMap<String, Object>(readGroupFromData(data, group));
                merged.putAll(values);
                data.put(group, writeJson(merged));
                configMap.setData(data);
                return client.update(configMap);
            })
            .switchIfEmpty(Mono.defer(() -> {
                var configMap = new ConfigMap();
                var metadata = new Metadata();
                metadata.setName(CONFIG_MAP_NAME);
                configMap.setMetadata(metadata);
                configMap.setData(new LinkedHashMap<>(Map.of(group, writeJson(values))));
                return client.create(configMap);
            }))
            .retryWhen(Retry.backoff(3, Duration.ofMillis(80))
                .filter(OptimisticLockingFailureException.class::isInstance))
            .then();
    }

    private Map<String, Map<String, Object>> parse(ConfigMap configMap) {
        var data = configMap.getData();
        if (data == null || data.isEmpty()) {
            return Map.of();
        }
        var groups = new LinkedHashMap<String, Map<String, Object>>();
        data.forEach((group, json) -> {
            var parsed = readJson(json);
            if (!parsed.isEmpty()) {
                groups.put(group, parsed);
            }
        });
        return groups;
    }

    private Map<String, Object> readGroupFromData(Map<String, String> data, String group) {
        return readJson(data.get(group));
    }

    private Map<String, Object> readJson(String json) {
        if (json == null || json.isBlank()) {
            return Map.of();
        }
        try {
            var value = Json.mapper().readValue(json, MAP_TYPE);
            return value == null ? Map.of() : value;
        } catch (Exception e) {
            log.warn("Ignoring malformed auth-skins settings value: {}", e.getMessage());
            return Map.of();
        }
    }

    private String writeJson(Map<String, Object> values) {
        try {
            return Json.mapper().writeValueAsString(values);
        } catch (Exception e) {
            throw new IllegalStateException("Unable to serialize auth-skins settings", e);
        }
    }
}
