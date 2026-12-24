package run.halo.authskins;

import org.springframework.stereotype.Component;
import run.halo.app.extension.Scheme;
import run.halo.app.extension.SchemeManager;
import run.halo.app.plugin.BasePlugin;
import run.halo.app.plugin.PluginContext;
import run.halo.authskins.skin.AuthSkin;

/**
 * Registers the plugin's custom model for its lifetime.
 */
@Component
public class AuthSkinsPlugin extends BasePlugin {

    private final SchemeManager schemeManager;

    public AuthSkinsPlugin(PluginContext pluginContext, SchemeManager schemeManager) {
        super(pluginContext);
        this.schemeManager = schemeManager;
    }

    @Override
    public void start() {
        schemeManager.register(AuthSkin.class);
    }

    @Override
    public void stop() {
        schemeManager.unregister(Scheme.buildFromType(AuthSkin.class));
    }
}
