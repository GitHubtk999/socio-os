package com.socio.os;
import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.webkit.*;
import android.graphics.Color;
import java.util.Locale;
public class MainActivity extends Activity {
    private WebView web;
    private TextToSpeech tts;
    private boolean ttsReady = false;
    private int generation = 0;
    private final Handler ui = new Handler(Looper.getMainLooper());

    public class TtsBridge {
        @JavascriptInterface public boolean isReady() { return ttsReady; }
        @JavascriptInterface public void stop() { ui.post(() -> { generation++; if (tts != null) tts.stop(); }); }
        @JavascriptInterface public void speakTurn(final int index, String speaker, final String text, final float pitch, final float rate) {
            ui.post(() -> {
                if (!ttsReady || tts == null || text == null || text.trim().isEmpty()) {
                    notifyJs("window.onTtsTurnError && window.onTtsTurnError(" + index + ")");
                    return;
                }
                tts.setPitch(Math.max(0.7f, Math.min(1.3f, pitch)));
                tts.setSpeechRate(Math.max(0.8f, Math.min(1.2f, rate)));
                String clean = text.length() > 900 ? text.substring(0, 900) : text;
                String id = "g" + generation + "-turn-" + index;
                int r = tts.speak(clean, TextToSpeech.QUEUE_FLUSH, null, id);
                if (r == TextToSpeech.ERROR) notifyJs("window.onTtsTurnError && window.onTtsTurnError(" + index + ")");
            });
        }
    }
    private void notifyJs(final String script) { ui.post(() -> { if (web != null) web.evaluateJavascript(script, null); }); }
    private int parseIndex(String id) { try { return Integer.parseInt(id.substring(id.lastIndexOf('-') + 1)); } catch (Exception e) { return -1; } }
    private int parseGen(String id) { try { return Integer.parseInt(id.substring(1, id.indexOf('-'))); } catch (Exception e) { return -1; } }

    protected void onCreate(Bundle b) {
        super.onCreate(b);
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                int r = tts.setLanguage(new Locale("pt", "BR"));
                ttsReady = r != TextToSpeech.LANG_MISSING_DATA && r != TextToSpeech.LANG_NOT_SUPPORTED;
                if (ttsReady) {
                    tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                        public void onStart(String id) { if (parseGen(id) == generation) notifyJs("window.onTtsTurnStart && window.onTtsTurnStart(" + parseIndex(id) + ")"); }
                        public void onDone(String id) { if (parseGen(id) == generation) notifyJs("window.onTtsTurnDone && window.onTtsTurnDone(" + parseIndex(id) + ")"); }
                        public void onError(String id) { if (parseGen(id) == generation) notifyJs("window.onTtsTurnError && window.onTtsTurnError(" + parseIndex(id) + ")"); }
                    });
                }
            }
            notifyJs("window.onTtsState && window.onTtsState(" + ttsReady + ")");
        });
        web = new WebView(this);
        web.setBackgroundColor(Color.parseColor("#01040c"));
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        web.addJavascriptInterface(new TtsBridge(), "AndroidTTS");
        web.setWebViewClient(new WebViewClient() {
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) {
                String u = req.getUrl().toString();
                return !(u.startsWith("file:///android_asset/") || u.startsWith("https://api.open-meteo.com") || u.startsWith("https://api.coingecko.com"));
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            public void onPermissionRequest(PermissionRequest r) { r.deny(); }
        });
        setContentView(web);
        web.loadUrl("file:///android_asset/index.html");
    }
    public void onBackPressed() {
        web.evaluateJavascript("window.__voltar ? window.__voltar() : false", v -> {
            if (!"true".equals(v)) { if (web.canGoBack()) web.goBack(); else finish(); }
        });
    }
    protected void onDestroy() {
        if (tts != null) { tts.stop(); tts.shutdown(); tts = null; }
        if (web != null) { web.removeJavascriptInterface("AndroidTTS"); web.destroy(); }
        super.onDestroy();
    }
}
