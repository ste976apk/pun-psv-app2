package it.ste976.punpsv;

import android.webkit.JavascriptInterface;
import android.webkit.WebView;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Il ponte fra la pagina e Android.
 *
 * Serve a tre cose, tutte impossibili dentro una pagina web:
 *  - scaricare da siti che non dichiarano CORS, senza intermediari;
 *  - conservare i dati in un file dell'app, che sopravvive alla
 *    cancellazione dei dati del browser;
 *  - leggere lo storico incluso nell'APK.
 */
public class Ponte {

    private final WebView web;
    private final File cartella;
    private final android.content.res.AssetManager assets;
    private final ExecutorService pool = Executors.newFixedThreadPool(4);

    Ponte(WebView web, File cartella, android.content.res.AssetManager assets) {
        this.web = web;
        this.cartella = cartella;
        this.assets = assets;
    }

    /** Richiesta HTTP asincrona: la risposta torna a window.__ponteRisposta. */
    @JavascriptInterface
    public void richiedi(final String id, final String url) {
        pool.execute(new Runnable() {
            @Override public void run() {
                String corpo = null, errore = null;
                HttpURLConnection c = null;
                try {
                    URL u = new URL(url);
                    String p = u.getProtocol();
                    if (!"https".equals(p) && !"http".equals(p))
                        throw new IllegalArgumentException("protocollo non ammesso");
                    c = (HttpURLConnection) u.openConnection();
                    c.setRequestMethod("GET");
                    c.setConnectTimeout(20000);
                    c.setReadTimeout(25000);
                    c.setInstanceFollowRedirects(true);
                    c.setRequestProperty("User-Agent",
                        "Mozilla/5.0 (Linux; Android 12) AppleWebKit/537.36 "
                        + "(KHTML, like Gecko) Chrome/120.0 Mobile Safari/537.36");
                    c.setRequestProperty("Accept", "application/json, text/html;q=0.9, */*;q=0.8");
                    c.setRequestProperty("Accept-Language", "it-IT,it;q=0.9");
                    int stato = c.getResponseCode();
                    InputStream in = (stato >= 200 && stato < 400)
                        ? c.getInputStream() : c.getErrorStream();
                    String testo = in == null ? "" : leggiTutto(in);
                    if (stato < 200 || stato >= 400) throw new Exception("HTTP " + stato);
                    corpo = testo;
                } catch (Exception e) {
                    String m = e.getMessage();
                    errore = (m == null || m.isEmpty())
                        ? e.getClass().getSimpleName() : m;
                } finally {
                    if (c != null) c.disconnect();
                }
                rispondi(id, corpo, errore);
            }
        });
    }

    private void rispondi(final String id, final String corpo, final String errore) {
        final String js = "window.__ponteRisposta("
            + JSONObject.quote(id) + ","
            + (corpo == null ? "null" : JSONObject.quote(corpo)) + ","
            + (errore == null ? "null" : JSONObject.quote(errore)) + ")";
        web.post(new Runnable() {
            @Override public void run() { web.evaluateJavascript(js, null); }
        });
    }

    private static String leggiTutto(InputStream in) throws Exception {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n, tot = 0;
        while ((n = in.read(buf)) > 0) {
            tot += n;
            if (tot > 12 * 1024 * 1024) throw new Exception("risposta troppo grande");
            b.write(buf, 0, n);
        }
        in.close();
        return new String(b.toByteArray(), StandardCharsets.UTF_8);
    }

    /* ---- persistenza su file interno dell'app ---- */

    private File fileDi(String nome) {
        // il nome arriva dalla pagina: lo riduco a caratteri innocui
        String pulito = nome.replaceAll("[^A-Za-z0-9._-]", "_");
        return new File(cartella, pulito + ".json");
    }

    @JavascriptInterface
    public void salva(String nome, String testo) {
        try {
            FileOutputStream o = new FileOutputStream(fileDi(nome));
            o.write(testo.getBytes(StandardCharsets.UTF_8));
            o.close();
        } catch (Exception ignored) { }
    }

    @JavascriptInterface
    public String leggi(String nome) {
        try {
            File f = fileDi(nome);
            if (!f.exists()) return null;
            return leggiTutto(new FileInputStream(f));
        } catch (Exception e) { return null; }
    }

    /** Lo storico incluso nell'APK. */
    @JavascriptInterface
    public String seed() {
        try { return leggiTutto(assets.open("seed.json")); }
        catch (Exception e) { return null; }
    }
}
