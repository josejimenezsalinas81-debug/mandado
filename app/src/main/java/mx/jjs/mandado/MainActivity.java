package mx.jjs.mandado;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * Muestra la pantalla de la app. La pantalla es una sola pagina (web/index.html):
 * viene empacada en el APK y, al abrir con conexion, la app baja la version mas
 * nueva del repositorio y la usa desde entonces, sin instalar otro APK.
 * La pagina se sirve siempre desde la misma direccion interna para que la lista
 * y los gastos guardados en el telefono no cambien de lugar.
 */
public class MainActivity extends Activity {
    private static final String HOST = "mandado.local";
    private static final String INICIO = "https://" + HOST + "/index.html";
    private static final String NUBE =
            "https://raw.githubusercontent.com/josejimenezsalinas81-debug/mandado/main/web/index.html";
    private static final String MARCA = "<!--mandado-app-->";

    private WebView web;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        descartarPaginaVieja();
        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setTextZoom(100);
        web.setWebViewClient(new Cliente());
        setContentView(web);
        web.loadUrl(INICIO);
        buscarVersionNueva();
    }

    @Override
    public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }

    private File paginaBajada() {
        return new File(getFilesDir(), "index.html");
    }

    /** Un APK nuevo trae su propia pagina: la bajada antes puede ser mas vieja. */
    private void descartarPaginaVieja() {
        try {
            long v = getPackageManager().getPackageInfo(getPackageName(), 0).getLongVersionCode();
            SharedPreferences p = getSharedPreferences("app", MODE_PRIVATE);
            if (p.getLong("version", -1) != v) {
                paginaBajada().delete();
                p.edit().putLong("version", v).apply();
            }
        } catch (PackageManager.NameNotFoundException ignored) {
            // Sin version legible se conserva la pagina bajada.
        }
    }

    private InputStream abrirPagina() throws IOException {
        File f = paginaBajada();
        if (f.exists() && f.length() > 5000) return new FileInputStream(f);
        return getAssets().open("index.html");
    }

    private static byte[] leer(InputStream in) throws IOException {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            return out.toByteArray();
        } finally {
            in.close();
        }
    }

    private void buscarVersionNueva() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    HttpURLConnection c = (HttpURLConnection) new URL(NUBE + "?t=" + System.currentTimeMillis()).openConnection();
                    c.setConnectTimeout(8000);
                    c.setReadTimeout(15000);
                    c.setUseCaches(false);
                    if (c.getResponseCode() != 200) return;
                    byte[] nueva = leer(c.getInputStream());
                    String texto = new String(nueva, StandardCharsets.UTF_8);
                    if (nueva.length < 5000 || !texto.contains(MARCA) || !texto.trim().endsWith("</html>")) return;
                    if (Arrays.equals(nueva, leer(abrirPagina()))) return;
                    File tmp = new File(getFilesDir(), "index.tmp");
                    FileOutputStream out = new FileOutputStream(tmp);
                    try {
                        out.write(nueva);
                    } finally {
                        out.close();
                    }
                    if (!tmp.renameTo(paginaBajada())) return;
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (web != null) web.evaluateJavascript("window.hayVersionNueva&&window.hayVersionNueva()", null);
                        }
                    });
                } catch (IOException ignored) {
                    // Sin conexion la app sigue con la pagina que ya tiene.
                }
            }
        }).start();
    }

    private final class Cliente extends WebViewClient {
        @Override
        public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
            if (!HOST.equals(r.getUrl().getHost())) return null;
            try {
                return new WebResourceResponse("text/html", "utf-8", abrirPagina());
            } catch (IOException e) {
                return null;
            }
        }

        @Override
        public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
            Uri u = r.getUrl();
            if (HOST.equals(u.getHost())) return false;
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, u));
            } catch (ActivityNotFoundException ignored) {
                // Sin navegador instalado el enlace simplemente no abre.
            }
            return true;
        }
    }
}
