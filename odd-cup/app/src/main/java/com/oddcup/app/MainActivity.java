package com.oddcup.app;

import android.app.Activity;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.Surface;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;

/** Shows the bundled game. It needs no internet permission: everything is in assets/www. */
public class MainActivity extends Activity implements SensorEventListener {
    private WebView web;
    private SensorManager sensors;
    private boolean shaking;
    private float[] gravity;
    private String pose = "null";
    private final float[] turnTo = new float[9];
    private long pushAt;
    private boolean quick;

    /** What the game may ask of the phone. Movement is read only while a drink is being shaken, and never leaves the phone. */
    private class Phone {
        @JavascriptInterface public void motion(boolean on) { runOnUiThread(() -> listen(on)); }
        /** From version ten on: feel the hand more often, and show as many pictures a second as the screen can. */
        @JavascriptInterface public void fast() { runOnUiThread(() -> hurry(true)); }
        private Vibrator motor() { return (Vibrator) getSystemService(Context.VIBRATOR_SERVICE); }
        @JavascriptInterface public void feel(int ms, int strength) { // one knock, soft (1) to hard (255)
            Vibrator v = motor(); if (v == null || !v.hasVibrator()) return; boolean fine = v.hasAmplitudeControl(); if (!fine && strength < 70) return;
            v.vibrate(VibrationEffect.createOneShot(Math.max(1, Math.min(400, ms)), fine ? Math.max(1, Math.min(255, strength)) : VibrationEffect.DEFAULT_AMPLITUDE));
        }
        @JavascriptInterface public void hum(String times, String strengths) { // a pattern, for a cat
            Vibrator v = motor(); if (v == null || !v.hasVibrator()) return; String[] a = times.split(","), b = strengths.split(","); int n = Math.min(40, Math.min(a.length, b.length)); long[] t = new long[n]; int[] s = new int[n];
            try { for (int i = 0; i < n; i++) { t[i] = Math.max(1, Math.min(200, Long.parseLong(a[i].trim()))); s[i] = Math.max(0, Math.min(255, Integer.parseInt(b[i].trim()))); } v.vibrate(VibrationEffect.createWaveform(t, s, -1)); } catch (IllegalArgumentException e) { }
        }
        @JavascriptInterface public void buzz(int ms) {
            Vibrator v = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (v != null && v.hasVibrator()) v.vibrate(VibrationEffect.createOneShot(Math.max(1, Math.min(400, ms)), VibrationEffect.DEFAULT_AMPLITUDE));
        }
    }
    private void hurry(boolean on) {
        if (quick == on) return;
        quick = on;
        float best = 0;
        if (on) for (android.view.Display.Mode m : getWindowManager().getDefaultDisplay().getSupportedModes()) best = Math.max(best, m.getRefreshRate());
        WindowManager.LayoutParams p = getWindow().getAttributes();
        p.preferredRefreshRate = best; // 0 leaves it to the phone
        getWindow().setAttributes(p);
        if (shaking) listen(true);
    }
    private void listen(boolean on) {
        if (sensors == null) return;
        sensors.unregisterListener(this);
        shaking = on;
        int pace = quick ? 8000 : SensorManager.SENSOR_DELAY_GAME; // 8000: 125 times a second
        if (on) {
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LOCKED); // or the screen would turn round in the middle of a shake
            Sensor s = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            if (s != null) sensors.registerListener(this, s, pace);
            // these two come from the gyroscope as well, and they tell a move from a tilt
            Sensor up = sensors.getDefaultSensor(Sensor.TYPE_GRAVITY), push = sensors.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION);
            gravity = null; pushAt = 0; pose = "null";
            Sensor aim = sensors.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR); // which way the phone points, the way phone VR does it
            if (aim != null) sensors.registerListener(this, aim, pace);
            if (up != null && push != null) { sensors.registerListener(this, up, pace); sensors.registerListener(this, push, pace); }
        } else turn(getResources().getConfiguration());
    }
    @Override public void onSensorChanged(SensorEvent e) {
        int kind = e.sensor.getType();
        if (kind == Sensor.TYPE_GAME_ROTATION_VECTOR) {
            SensorManager.getRotationMatrixFromVector(turnTo, e.values);
            StringBuilder b = new StringBuilder("[");
            for (int i = 0; i < 3; i++) for (float f : screen(new float[] { turnTo[i * 3], turnTo[i * 3 + 1], turnTo[i * 3 + 2] })) b.append(b.length() > 1 ? "," : "").append(f);
            pose = b.append("]").toString();
            return;
        }
        float[] v = screen(e.values);
        if (kind == Sensor.TYPE_GRAVITY) { gravity = v; return; }
        if (kind == Sensor.TYPE_ACCELEROMETER) { web.evaluateJavascript("window.onMotion&&onMotion(" + v[0] + "," + v[1] + "," + v[2] + ")", null); return; }
        float dt = pushAt == 0 ? .02f : (e.timestamp - pushAt) / 1e9f;
        pushAt = e.timestamp;
        if (gravity != null) web.evaluateJavascript("window.onHand&&onHand(" + v[0] + "," + v[1] + "," + v[2] + "," + gravity[0] + "," + gravity[1] + "," + gravity[2] + "," + dt + "," + pose + ")", null);
    }
    /** From the phone's own directions to the screen's. */
    private float[] screen(float[] v) {
        switch (getWindowManager().getDefaultDisplay().getRotation()) {
            case Surface.ROTATION_90: return new float[] { -v[1], v[0], v[2] };
            case Surface.ROTATION_180: return new float[] { -v[0], -v[1], v[2] };
            case Surface.ROTATION_270: return new float[] { v[1], -v[0], v[2] };
            default: return new float[] { v[0], v[1], v[2] };
        }
    }
    @Override public void onAccuracyChanged(Sensor s, int accuracy) { }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        turn(getResources().getConfiguration());
        web = new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setTextZoom(100);
        web.getSettings().setMediaPlaybackRequiresUserGesture(false);
        sensors = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        web.addJavascriptInterface(new Phone(), "Phone");
        web.setWebViewClient(new android.webkit.WebViewClient() { @Override public void onPageStarted(WebView w, String url, android.graphics.Bitmap icon) { hurry(false); } }); // older versions stay as they were
        web.setOverScrollMode(WebView.OVER_SCROLL_NEVER);
        if (Build.VERSION.SDK_INT >= 28) { // let the sky run up beside the camera hole
            WindowManager.LayoutParams p = getWindow().getAttributes();
            p.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            getWindow().setAttributes(p);
        }
        setContentView(web);
        web.loadUrl("file:///android_asset/www/index.html");
    }
    /** The clock and battery step aside while you play. A swipe from the edge brings them back for a moment. */
    private void hideBars() {
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController c = getWindow().getInsetsController();
            if (c == null) return;
            c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            c.hide(WindowInsets.Type.systemBars());
        } else getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
    }
    @Override public void onWindowFocusChanged(boolean on) { super.onWindowFocusChanged(on); if (on) hideBars(); }
    /** Upright on a phone or a closed foldable; any way round on an unfolded one or a tablet. */
    private void turn(Configuration c) {
        setRequestedOrientation(c.smallestScreenWidthDp >= 540 ? ActivityInfo.SCREEN_ORIENTATION_FULL_USER : ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
    }
    @Override public void onConfigurationChanged(Configuration c) { super.onConfigurationChanged(c); if (!shaking) turn(c); }
    @Override protected void onPause() { listen(false); web.evaluateJavascript("window.onHide && onHide()", null); web.onPause(); super.onPause(); }
    @Override protected void onResume() { super.onResume(); web.onResume(); web.evaluateJavascript("window.onShow && onShow()", null); }
    @Override protected void onDestroy() { web.destroy(); super.onDestroy(); }
    @Override public void onBackPressed() {
        web.evaluateJavascript("window.onBack && onBack()", used -> { if (!"true".equals(used)) moveTaskToBack(true); });
    }
}
