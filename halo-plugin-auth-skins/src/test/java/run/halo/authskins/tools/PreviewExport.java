package run.halo.authskins.tools;

import java.nio.file.Files;
import java.nio.file.Path;
import run.halo.authskins.settings.AuthSkinsSettings;
import run.halo.authskins.skin.BundledSkins;
import run.halo.authskins.skin.CssRenderer;
import run.halo.authskins.web.AuthHtmlInjector;
import run.halo.authskins.web.PreviewRenderer;

/**
 * Developer utility: renders every bundled skin into static HTML files so the result can be
 * inspected in a browser (or screenshotted) without starting Halo.
 *
 * <p>Run with {@code ./gradlew exportPreviews}; output goes to {@code build/preview}.</p>
 */
public final class PreviewExport {

    private PreviewExport() {
    }

    public static void main(String[] args) throws Exception {
        var output = Path.of(args.length > 0 ? args[0] : "build/preview");
        Files.createDirectories(output);

        var skins = new BundledSkins();
        var renderer = new CssRenderer(skins);
        var preview = new PreviewRenderer(renderer, new AuthHtmlInjector());
        var settings = AuthSkinsSettings.DEFAULT;

        var index = new StringBuilder();
        index.append("""
            <!doctype html><html lang="zh-CN"><head><meta charset="utf-8">
            <title>登录注册美化 · 套装预览</title>
            <style>
              body{margin:0;padding:24px;background:#0f172a;color:#e2e8f0;
                font-family:system-ui,-apple-system,"PingFang SC",sans-serif}
              h1{font-size:18px;margin:0 0 16px}
              .grid{display:grid;gap:18px;grid-template-columns:repeat(auto-fill,minmax(420px,1fr))}
              figure{margin:0;background:#111c2e;border:1px solid #1f2b3d;border-radius:14px;overflow:hidden}
              figcaption{padding:10px 14px;font-size:13px;color:#93a1b8}
              iframe{width:100%;height:520px;border:0;background:#fff;display:block}
            </style></head><body><h1>内置套装预览</h1><div class="grid">
            """);

        for (var skin : skins.all()) {
            var html = preview.render(skin, settings);
            Files.writeString(output.resolve(skin.id() + ".html"), html);
            index.append("<figure><iframe src=\"./").append(skin.id())
                .append(".html\"></iframe><figcaption>")
                .append(skin.displayName()).append(" · ").append(skin.id())
                .append(" · layout=").append(skin.layout())
                .append("</figcaption></figure>");
        }
        index.append("</div></body></html>");
        Files.writeString(output.resolve("index.html"), index.toString());

        System.out.println("Rendered " + skins.all().size() + " previews into " + output.toAbsolutePath());
    }
}
