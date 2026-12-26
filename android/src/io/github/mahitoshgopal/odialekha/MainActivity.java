// Odia Lekha Studio for Android. Copyright (c) 2026 Mahitosh Gopal. MIT licence.
package io.github.mahitoshgopal.odialekha;
import android.app.Activity;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.util.Base64;
import android.webkit.*;
import android.widget.Toast;
import java.io.*;
public class MainActivity extends Activity {
  static final String HOME = "file:///android_asset/index.html";
  static final int PICK = 1, SAVE = 2;
  WebView web; ValueCallback<Uri[]> picker; File waiting;
  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    try { web = new WebView(this); }
    catch (RuntimeException e) { Toast.makeText(this, "Please update Android System WebView in the Play Store", Toast.LENGTH_LONG).show(); finish(); return; }
    setContentView(web);
    WebSettings s = web.getSettings();
    s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true); s.setTextZoom(100); s.setAllowFileAccess(false);
    web.addJavascriptInterface(new Bridge(), "OdiaApp");
    web.setWebViewClient(new WebViewClient() {
      @SuppressWarnings("deprecation") @Override public boolean shouldOverrideUrlLoading(WebView v, String u) {
        if (u.startsWith("file:///android_asset/")) return false;
        if (u.startsWith("https://") || u.startsWith("mailto:")) try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(u))); } catch (ActivityNotFoundException e) { }
        return true;
      }
    });
    web.setWebChromeClient(new WebChromeClient() {
      @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
        if (picker != null) picker.onReceiveValue(null);
        picker = cb;
        String[] a = p.getAcceptTypes();
        Intent i = new Intent(Intent.ACTION_GET_CONTENT).addCategory(Intent.CATEGORY_OPENABLE)
          .setType(a.length > 0 && a[0].startsWith("image/") ? "image/*" : "*/*")
          .putExtra(Intent.EXTRA_ALLOW_MULTIPLE, p.getMode() == FileChooserParams.MODE_OPEN_MULTIPLE);
        try { startActivityForResult(i, PICK); } catch (ActivityNotFoundException e) { picker = null; return false; }
        return true;
      }
    });
    if (b == null || web.restoreState(b) == null) web.loadUrl(HOME);
  }
  @Override protected void onSaveInstanceState(Bundle b) { super.onSaveInstanceState(b); if (web != null) web.saveState(b); }
  @Override public void onBackPressed() { moveTaskToBack(true); }
  @Override protected void onDestroy() { if (web != null) web.destroy(); super.onDestroy(); }
  @Override protected void onActivityResult(int r, int ok, Intent d) {
    if (r == PICK && picker != null) {
      Uri[] u = null;
      if (ok == RESULT_OK && d != null) {
        ClipData c = d.getClipData();
        if (c != null) { u = new Uri[c.getItemCount()]; for (int i = 0; i < u.length; i++) u[i] = c.getItemAt(i).getUri(); }
        else if (d.getData() != null) u = new Uri[]{d.getData()};
      }
      picker.onReceiveValue(u); picker = null;
    }
    if (r == SAVE) {
      final File f = waiting; waiting = null;
      if (f == null) return;
      final Uri u = ok == RESULT_OK && d != null ? d.getData() : null;
      new Thread(new Runnable() { public void run() {
        String res = "declined";
        if (u != null) try { copy(f, u); res = "saved"; } catch (Exception e) { res = "failed"; }
        f.delete(); done(res);
      }}).start();
    }
  }
  void copy(File f, Uri u) throws IOException {
    InputStream in = new FileInputStream(f); OutputStream o = null;
    try { o = getContentResolver().openOutputStream(u); if (o == null) throw new IOException(); byte[] k = new byte[65536]; int n; while ((n = in.read(k)) > 0) o.write(k, 0, n); }
    finally { in.close(); if (o != null) o.close(); }
  }
  void done(final String r) { runOnUiThread(new Runnable() { public void run() { web.evaluateJavascript("window.__odiaSaved&&__odiaSaved('" + r + "')", null); } }); }
  static String mime(String n) {
    n = n.toLowerCase(java.util.Locale.ROOT);
    return n.endsWith(".png") ? "image/png" : n.endsWith(".mp4") ? "video/mp4" : n.endsWith(".pdf") ? "application/pdf" : n.endsWith(".json") ? "application/json" : n.endsWith(".ttf") ? "font/ttf" : "application/octet-stream";
  }
  class Bridge {
    File f; OutputStream o;
    @JavascriptInterface public synchronized boolean begin() { try { if (o != null) o.close(); f = File.createTempFile("save", null, getCacheDir()); o = new FileOutputStream(f); return true; } catch (IOException e) { return false; } }
    @JavascriptInterface public synchronized boolean part(String b64) { try { o.write(Base64.decode(b64, Base64.DEFAULT)); return true; } catch (Exception e) { return false; } }
    @JavascriptInterface public synchronized void end(String name) {
      final String n = name.replaceAll("[^A-Za-z0-9._ -]", "_"), m = mime(n);
      try { o.close(); o = null; } catch (Exception e) { done("failed"); return; }
      if (Build.VERSION.SDK_INT >= 29) {
        String dir = m.startsWith("image/") ? "Pictures" : m.startsWith("video/") ? "Movies" : "Download";
        String col = m.startsWith("image/") ? "images/media" : m.startsWith("video/") ? "video/media" : "downloads";
        Uri u = null; String res = "saved";
        try {
          ContentValues v = new ContentValues();
          v.put("_display_name", n); v.put("mime_type", m); v.put("relative_path", dir + "/Odia Lekha"); v.put("is_pending", 1);
          u = getContentResolver().insert(Uri.parse("content://media/external_primary/" + col), v);
          if (u == null) throw new IOException();
          copy(f, u);
          v.clear(); v.put("is_pending", 0); getContentResolver().update(u, v, null, null);
        } catch (Exception e) { res = "failed"; if (u != null) try { getContentResolver().delete(u, null, null); } catch (Exception x) { } }
        f.delete(); done(res);
      } else {
        final File t = f;
        runOnUiThread(new Runnable() { public void run() {
          waiting = t;
          try { startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(m).putExtra(Intent.EXTRA_TITLE, n), SAVE); }
          catch (ActivityNotFoundException e) { waiting = null; t.delete(); done("failed"); }
        }});
      }
    }
    @JavascriptInterface public void copyText(final String t) { runOnUiThread(new Runnable() { public void run() { ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Odia", t)); } }); }
  }
}
