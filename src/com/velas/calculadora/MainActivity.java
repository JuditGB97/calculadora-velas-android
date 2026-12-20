package com.velas.calculadora;
import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/*
 * La calculadora es una página web (assets/index.html) dentro de un WebView.
 * Actualización automática: al abrir la app se descarga la última versión de la
 * página desde GitHub y se guarda; la próxima vez se usa esa (o al pulsar "Actualizar").
 * La página descargada se carga con la misma dirección base (file:///android_asset/index.html),
 * y además la página guarda una copia de los datos en un archivo de la app (datos.json),
 * así que las recetas no se pierden aunque el navegador interno cambie.
 * Si una página descargada no arranca, se borra y se vuelve a la que trae el APK.
 */
public class MainActivity extends Activity {
  static final int NATIVE_VERSION = 3; // súbelo si la página necesita algo nuevo de esta parte Android
  static final String UPDATE_URL = "https://raw.githubusercontent.com/JuditGB97/calculadora-velas-android/main/assets/index.html";
  static final String START = "file:///android_asset/index.html";
  static final Pattern VER = Pattern.compile("name=\"web-version\" content=\"(\\d+)\"");
  static final Pattern MIN = Pattern.compile("name=\"min-native\" content=\"(\\d+)\"");

  private WebView w;
  private File web;
  private final Handler h = new Handler(Looper.getMainLooper());
  private volatile boolean ready, usingDownloaded;
  private volatile int loadedVersion, assetVersion = -1;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    web = new File(getFilesDir(), "web-index.html");
    w = new WebView(this);
    WebSettings s = w.getSettings();
    s.setJavaScriptEnabled(true);
    s.setDomStorageEnabled(true);
    s.setAllowFileAccess(true);
    w.setWebChromeClient(new WebChromeClient());
    w.setWebViewClient(new WebViewClient());
    w.addJavascriptInterface(new Bridge(), "Android");
    getWindow().setStatusBarColor(0xFFB9642C);
    setContentView(w);
    loadPage();
    checkUpdate(false);
  }

  /* ---- Cargar la página: la descargada si es más nueva, si no la del APK ---- */
  private void loadPage() {
    byte[] page = pickPage();
    if (page == null) { w.loadUrl(START); return; }
    try { w.loadDataWithBaseURL(START, new String(page, "UTF-8"), "text/html", "utf-8", START); }
    catch (Exception e) { w.loadUrl(START); }
  }

  // Atrás: primero cierra ventanas/menú o vuelve a la calculadora; si no, sale.
  @Override public void onBackPressed() {
    w.evaluateJavascript("window.appBack?appBack():false", new ValueCallback<String>() {
      @Override public void onReceiveValue(String v) {
        if (!"true".equals(v)) MainActivity.super.onBackPressed();
      }
    });
  }

  /* ---- Qué página mostrar: la descargada si es más nueva que la del APK ---- */
  private byte[] pickPage() {
    ready = false; usingDownloaded = false;
    int av = assetVersion();
    loadedVersion = av;
    if (!web.exists()) return null;
    byte[] d = read(web);
    if (d == null || !compatible(d) || version(d) <= av) return null;
    usingDownloaded = true; loadedVersion = version(d);
    h.postDelayed(new Runnable() { public void run() {
      if (usingDownloaded && !ready) { web.delete(); loadPage(); } // no arrancó: volver a la del APK
    }}, 8000);
    return d;
  }
  private int assetVersion() {
    if (assetVersion < 0) {
      try { assetVersion = version(readAll(getAssets().open("index.html"), 0)); } catch (Exception e) { assetVersion = 0; }
    }
    return assetVersion;
  }

  /* ---- Buscar versión nueva en GitHub ---- */
  private void checkUpdate(final boolean manual) {
    new Thread(new Runnable() { public void run() {
      try {
        HttpURLConnection c = (HttpURLConnection) new URL(UPDATE_URL + "?t=" + System.currentTimeMillis()).openConnection();
        c.setConnectTimeout(8000); c.setReadTimeout(15000); c.setUseCaches(false);
        if (c.getResponseCode() != 200) throw new Exception("HTTP " + c.getResponseCode());
        byte[] d = readAll(c.getInputStream(), 5 << 20);
        c.disconnect();
        int v = version(d);
        int have = Math.max(loadedVersion, Math.max(assetVersion(), web.exists() ? version(read(web)) : 0));
        if (compatible(d) && v > have) {
          File tmp = new File(getFilesDir(), "web-index.tmp");
          FileOutputStream o = new FileOutputStream(tmp); o.write(d); o.close();
          if (!tmp.renameTo(web)) throw new Exception("rename");
        }
        if (compatible(d) && v > loadedVersion && web.exists() && version(read(web)) > loadedVersion) js("window.onWebUpdate&&onWebUpdate(" + version(read(web)) + ")");
        else if (manual) js("window.onWebUpToDate&&onWebUpToDate()");
      } catch (Exception e) {
        if (manual) js("window.onWebUpdateError&&onWebUpdateError()");
      }
    }}).start();
  }

  private void js(final String code) {
    h.post(new Runnable() { public void run() { w.evaluateJavascript(code, null); } });
  }
  static int version(byte[] d) { return num(VER, d); }
  static boolean compatible(byte[] d) { int v = num(VER, d), m = num(MIN, d); return v > 0 && m <= NATIVE_VERSION; }
  static int num(Pattern p, byte[] d) {
    if (d == null) return 0;
    try { Matcher m = p.matcher(new String(d, 0, Math.min(d.length, 4096), "UTF-8")); return m.find() ? Integer.parseInt(m.group(1)) : 0; }
    catch (Exception e) { return 0; }
  }
  static byte[] read(File f) { try { return readAll(new FileInputStream(f), 0); } catch (Exception e) { return null; } }
  static byte[] readAll(InputStream in, int max) throws Exception {
    ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] buf = new byte[16384]; int n;
    try { while ((n = in.read(buf)) > 0) { o.write(buf, 0, n); if (max > 0 && o.size() > max) throw new Exception("too big"); } }
    finally { in.close(); }
    return o.toByteArray();
  }

  class Bridge {
    @JavascriptInterface public void share(final String text, final String title) {
      runOnUiThread(new Runnable() { public void run() {
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_SUBJECT, title);
        i.putExtra(Intent.EXTRA_TEXT, text);
        startActivity(Intent.createChooser(i, title));
      }});
    }
    @JavascriptInterface public void ready() { ready = true; }
    @JavascriptInterface public void reload() { h.post(new Runnable() { public void run() { loadPage(); } }); }
    // Copia de los datos (recetas, materiales, ajustes) en un archivo de la app
    @JavascriptInterface public void saveData(String json) {
      try {
        File tmp = new File(getFilesDir(), "datos.tmp");
        FileOutputStream o = new FileOutputStream(tmp); o.write(json.getBytes("UTF-8")); o.close();
        tmp.renameTo(new File(getFilesDir(), "datos.json"));
      } catch (Exception e) { }
    }
    @JavascriptInterface public String loadData() {
      byte[] d = read(new File(getFilesDir(), "datos.json"));
      try { return d == null ? null : new String(d, "UTF-8"); } catch (Exception e) { return null; }
    }
    @JavascriptInterface public void checkUpdate() { MainActivity.this.checkUpdate(true); }
    @JavascriptInterface public int nativeVersion() { return NATIVE_VERSION; }
  }
}
