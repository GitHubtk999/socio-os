package com.socio.os;
import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.speech.SpeechRecognizer;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.content.Intent;
import android.content.pm.PackageManager;
import java.util.ArrayList;
import android.os.Build;
import android.webkit.*;
import android.graphics.Color;
import java.util.Locale;
public class MainActivity extends Activity {
    private WebView web;
    private TextToSpeech tts;
    private boolean ttsReady = false;
    private int generation = 0;
    private SpeechRecognizer stt;
    private boolean sttWanted = false;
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

    public class SttBridge {
        @JavascriptInterface public boolean isAvailable() { return SpeechRecognizer.isRecognitionAvailable(MainActivity.this); }
        @JavascriptInterface public void start() { ui.post(() -> startListening()); }
        @JavascriptInterface public void stop() { ui.post(() -> { sttWanted=false; if (stt!=null) stt.cancel(); }); }
    }
    private String jsStr(String t){ return org.json.JSONObject.quote(t==null?"":t); }
    private void startListening(){
        if (Build.VERSION.SDK_INT>=23 && checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){
            sttWanted=true; requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO}, 42); return;
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)){ notifyJs("window.onSttError && window.onSttError('sem reconhecedor de voz no aparelho')"); return; }
        if (stt!=null){ stt.destroy(); }
        stt=SpeechRecognizer.createSpeechRecognizer(this);
        stt.setRecognitionListener(new RecognitionListener(){
            public void onReadyForSpeech(Bundle p){}
            public void onBeginningOfSpeech(){}
            public void onRmsChanged(float r){}
            public void onBufferReceived(byte[] b){}
            public void onEndOfSpeech(){}
            public void onError(int e){ notifyJs("window.onSttError && window.onSttError('erro "+e+"')"); }
            public void onResults(Bundle r){ ArrayList<String> m=r.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if(m!=null&&!m.isEmpty()) notifyJs("window.onSttResult && window.onSttResult("+jsStr(m.get(0))+")");
                else notifyJs("window.onSttError && window.onSttError('nada ouvido')"); }
            public void onPartialResults(Bundle r){ ArrayList<String> m=r.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if(m!=null&&!m.isEmpty()) notifyJs("window.onSttPartial && window.onSttPartial("+jsStr(m.get(0))+")"); }
            public void onEvent(int t, Bundle p){}
        });
        Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR");
        i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
        try{ stt.startListening(i); }catch(Exception e){ notifyJs("window.onSttError && window.onSttError('falha ao abrir microfone')"); }
    }
    public void onRequestPermissionsResult(int code,String[] perms,int[] res){
        super.onRequestPermissionsResult(code,perms,res);
        if(code==42){ if(res.length>0&&res[0]==PackageManager.PERMISSION_GRANTED&&sttWanted){sttWanted=false;startListening();}
            else notifyJs("window.onSttError && window.onSttError('permissão de microfone negada')"); }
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
        web.addJavascriptInterface(new SttBridge(), "AndroidSTT");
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
        if (web != null) { web.removeJavascriptInterface("AndroidTTS"); web.removeJavascriptInterface("AndroidSTT"); if(stt!=null){stt.destroy();stt=null;} web.destroy(); }
        super.onDestroy();
    }
}
