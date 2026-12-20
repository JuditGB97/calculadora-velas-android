package com.velas.calculadora;
import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebSettings;
public class MainActivity extends Activity {
  private WebView w;
  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    w = new WebView(this);
    WebSettings s = w.getSettings();
    s.setJavaScriptEnabled(true);
    s.setDomStorageEnabled(true);
    s.setAllowFileAccess(true);
    w.setWebChromeClient(new WebChromeClient());
    w.addJavascriptInterface(new Bridge(), "Android");
    getWindow().setStatusBarColor(0xFFB9642C);
    setContentView(w);
    if (b != null) w.restoreState(b); else w.loadUrl("file:///android_asset/index.html");
  }
  @Override protected void onSaveInstanceState(Bundle b) { super.onSaveInstanceState(b); w.saveState(b); }

  // Atrás: primero cierra ventanas/menú o vuelve a la calculadora; si no, sale.
  @Override public void onBackPressed() {
    w.evaluateJavascript("window.appBack?appBack():false", new ValueCallback<String>() {
      @Override public void onReceiveValue(String v) {
        if (!"true".equals(v)) MainActivity.super.onBackPressed();
      }
    });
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
  }
}
