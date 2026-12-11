package it.ste976.punpsv;

import android.app.Activity;
import android.os.Bundle;
import android.view.ViewGroup;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

public class MainActivity extends Activity {

    private WebView web;

    @Override
    protected void onCreate(Bundle stato) {
        super.onCreate(stato);

        web = new WebView(this);
        web.setLayoutParams(new ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(false);
        s.setSupportZoom(false);
        s.setMediaPlaybackRequiresUserGesture(true);
        // la pagina è nostra e sta negli asset: nessun contenuto esterno da caricare
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);

        // tutta la rete passa dal ponte nativo: la pagina non naviga altrove
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                return true;
            }
        });

        web.addJavascriptInterface(
            new Ponte(web, getFilesDir(), getAssets()), "AndroidPonte");

        web.loadUrl("file:///android_asset/index.html");
        setContentView(web);
    }

    /** Riaprendo l'app si ricarica, così i dati si aggiornano all'apertura. */
    @Override
    protected void onResume() {
        super.onResume();
        if (web != null) web.evaluateJavascript(
            "if (typeof aggiorna === 'function' && document.visibilityState === 'visible') "
            + "{ try { aggiorna(); } catch(e) {} }", null);
    }

    @Override
    public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        if (web != null) {
            web.removeJavascriptInterface("AndroidPonte");
            web.destroy();
            web = null;
        }
        super.onDestroy();
    }
}
