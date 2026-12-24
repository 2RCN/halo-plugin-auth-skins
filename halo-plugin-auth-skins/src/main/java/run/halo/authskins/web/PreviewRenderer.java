package run.halo.authskins.web;

import org.springframework.stereotype.Component;
import run.halo.authskins.settings.AuthSkinsSettings;
import run.halo.authskins.skin.CssRenderer;
import run.halo.authskins.skin.SkinDefinition;

/**
 * Renders a standalone preview of a skin.
 *
 * <p>The preview reuses Halo's own base stylesheet and a mock of the native login markup, so the
 * gallery shows the real result without touching the live authentication page.</p>
 */
@Component
public class PreviewRenderer {

    /** Inline wordmark so the preview never shows a broken image. */
    private static final String WORDMARK = "data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' "
        + "viewBox='0 0 120 32'%3E%3Ccircle cx='16' cy='16' r='13' fill='%234ccba0'/%3E%3Ctext x='38' "
        + "y='23' font-family='system-ui,sans-serif' font-size='20' font-weight='700' "
        + "fill='%230f172a'%3EHalo%3C/text%3E%3C/svg%3E";

    private static final String MOCK_PAGE = """
        <!doctype html>
        <html lang="zh-CN">
        <head>
          <meta charset="utf-8">
          <meta name="viewport" content="width=device-width, initial-scale=1">
          <title>套装预览</title>
          <link rel="stylesheet" href="/styles/main.css">
          <link rel="stylesheet" href="/webjars/normalize.css/8.0.1/normalize.css">
        </head>
        <body class="gateway-page">
          <div class="gateway-wrapper">
            <div class="halo-logo"><img src="WORDMARK_PLACEHOLDER" alt="Halo"></div>
            <div class="halo-form-wrapper">
              <form class="halo-form" id="login-form" onsubmit="return false">
                <div class="form-item">
                  <label for="username">用户名</label>
                  <div class="form-input"><input id="username" type="text" value="halo" readonly></div>
                </div>
                <div class="form-item">
                  <div class="form-label-group">
                    <label for="password">密码</label>
                    <a class="form-item-extra-link" href="javascript:void(0)">忘记密码？</a>
                  </div>
                  <div class="form-input form-input-stack toggle-password-display-flag">
                    <input id="password" type="password" value="password" readonly>
                    <div class="form-input-stack-icon toggle-password-button">
                      <svg viewBox="0 0 24 24" width="1em" height="1em"><path fill="currentColor" d="M12 3c5.392 0 9.878 3.88 10.819 9c-.94 5.12-5.427 9-10.819 9c-5.392 0-9.878-3.88-10.818-9C2.122 6.88 6.608 3 12 3Z"/></svg>
                    </div>
                  </div>
                </div>
                <div class="form-item-compact">
                  <input type="checkbox" id="remember-me" checked>
                  <label for="remember-me">记住我</label>
                </div>
                <div class="form-item"><button type="submit">登录</button></div>
              </form>
              <div class="divider-wrapper"><hr><span>其他登录方式</span><hr></div>
              <ul class="pill-items">
                <li><a href="javascript:void(0)"><span>GitHub</span></a></li>
                <li><a href="javascript:void(0)"><span>微信</span></a></li>
              </ul>
            </div>
            <div class="signup-notice-content"><div>还没有账号？<a href="javascript:void(0)">立即注册</a></div></div>
            <div class="language-switcher">
              <label for="language-select">中文</label>
              <select id="language-select"><option>简体中文</option></select>
            </div>
          </div>
        </body>
        </html>
        """.replace("WORDMARK_PLACEHOLDER", WORDMARK);

    private final CssRenderer cssRenderer;
    private final AuthHtmlInjector injector;

    public PreviewRenderer(CssRenderer cssRenderer, AuthHtmlInjector injector) {
        this.cssRenderer = cssRenderer;
        this.injector = injector;
    }

    /**
     * Renders the preview page for the given skin.
     */
    public String render(SkinDefinition skin, AuthSkinsSettings settings) {
        return injector.inject(MOCK_PAGE, skin, settings, cssRenderer.render(skin, settings));
    }
}
