package com.odddrive.app;

import android.app.Activity;
import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;

/** Swipe to hit, lean to steer. Everything is in assets/www, and it needs no internet. */
public class MainActivity extends Activity implements SensorEventListener {
    private WebView web;
    private SensorManager sensors;
    private Sensor turn, down;
    private float[] g;
    private long at;

    private class Phone {
        private Vibrator motor() { return (Vibrator) getSystemService(Context.VIBRATOR_SERVICE); }
        /** Can this phone feel how it leans? If not, the game steers with a finger. */
        @JavascriptInterface public boolean club() { return turn != null && down != null; }
        @JavascriptInterface public void feel(int ms, int strength) {
            Vibrator v = motor(); if (v == null || !v.hasVibrator()) return; boolean fine = v.hasAmplitudeControl(); if (!fine && strength < 70) return;
            v.vibrate(VibrationEffect.createOneShot(Math.max(1, Math.min(400, ms)), fine ? Math.max(1, Math.min(255, strength)) : VibrationEffect.DEFAULT_AMPLITUDE));
        }
        @JavascriptInterface public void hum(String times, String strengths) {
            Vibrator v = motor(); if (v == null || !v.hasVibrator()) return; String[] a = times.split(","), b = strengths.split(","); int n = Math.min(40, Math.min(a.length, b.length)); long[] t = new long[n]; int[] s = new int[n];
            try { for (int i = 0; i < n; i++) { t[i] = Math.max(1, Math.min(200, Long.parseLong(a[i].trim()))); s[i] = Math.max(0, Math.min(255, Integer.parseInt(b[i].trim()))); } v.vibrate(VibrationEffect.createWaveform(t, s, -1)); } catch (IllegalArgumentException e) { }
        }
    }
    private void listen(boolean on) {
        sensors.unregisterListener(this); at = 0; g = null;
        if (!on || turn == null || down == null) return;
        sensors.registerListener(this, down, 8000);
        sensors.registerListener(this, turn, 8000);
    }
    @Override public void onSensorChanged(SensorEvent e) {
        float[] v = e.values;
        if (e.sensor.getType() == Sensor.TYPE_GYROSCOPE) {
            float dt = at == 0 ? .005f : (e.timestamp - at) / 1e9f; at = e.timestamp;
            if (g != null) web.evaluateJavascript("window.onSwing&&onSwing(" + v[0] + "," + v[1] + "," + v[2] + "," + g[0] + "," + g[1] + "," + g[2] + "," + dt + ")", null);
        } else g = new float[] { v[0], v[1], v[2] };
    }
    @Override public void onAccuracyChanged(Sensor s, int accuracy) { }
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        sensors = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        turn = sensors.getDefaultSensor(Sensor.TYPE_GYROSCOPE); down = sensors.getDefaultSensor(Sensor.TYPE_GRAVITY); if (down == null) down = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        web = new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setTextZoom(100);
        web.getSettings().setSupportZoom(false); // two fingers must never make the picture bigger
        web.getSettings().setMediaPlaybackRequiresUserGesture(false);
        web.addJavascriptInterface(new Phone(), "Phone");
        web.setOverScrollMode(WebView.OVER_SCROLL_NEVER);
        WindowManager.LayoutParams p = getWindow().getAttributes();
        if (Build.VERSION.SDK_INT >= 28) p.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        float best = 0; for (android.view.Display.Mode m : getWindowManager().getDefaultDisplay().getSupportedModes()) best = Math.max(best, m.getRefreshRate());
        p.preferredRefreshRate = best;
        getWindow().setAttributes(p);
        setContentView(web);
        web.loadUrl("file:///android_asset/www/index.html");
    }
    private void hideBars() {
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController c = getWindow().getInsetsController(); if (c == null) return;
            c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE); c.hide(WindowInsets.Type.systemBars());
        } else getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
    }
    @Override public void onWindowFocusChanged(boolean on) { super.onWindowFocusChanged(on); if (on) hideBars(); }
    @Override protected void onPause() { listen(false); web.evaluateJavascript("window.onHide && onHide()", null); web.onPause(); super.onPause(); }
    @Override protected void onResume() { super.onResume(); web.onResume(); listen(true); web.evaluateJavascript("window.onShow && onShow()", null); }
    @Override protected void onDestroy() { web.destroy(); super.onDestroy(); }
    @Override public void onBackPressed() { moveTaskToBack(true); }
}
