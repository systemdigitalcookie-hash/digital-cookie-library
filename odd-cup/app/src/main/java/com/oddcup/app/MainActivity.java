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

    /** What the game may ask of the phone. Movement is read only while a drink is being shaken, and never leaves the phone. */
    private class Phone {
        @JavascriptInterface public void motion(boolean on) { runOnUiThread(() -> listen(on)); }
        @JavascriptInterface public void buzz(int ms) {
            Vibrator v = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (v != null && v.hasVibrator()) v.vibrate(VibrationEffect.createOneShot(Math.max(1, Math.min(400, ms)), VibrationEffect.DEFAULT_AMPLITUDE));
        }
    }
    private void listen(boolean on) {
        if (sensors == null) return;
        sensors.unregisterListener(this);
        shaking = on;
        if (on) {
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LOCKED); // or the screen would turn round in the middle of a shake
            Sensor s = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            if (s != null) sensors.registerListener(this, s, SensorManager.SENSOR_DELAY_GAME);
        } else turn(getResources().getConfiguration());
    }
    @Override public void onSensorChanged(SensorEvent e) {
        float x = e.values[0], y = e.values[1], sx = x, sy = y;
        switch (getWindowManager().getDefaultDisplay().getRotation()) { // from the phone's own directions to the screen's
            case Surface.ROTATION_90: sx = -y; sy = x; break;
            case Surface.ROTATION_180: sx = -x; sy = -y; break;
            case Surface.ROTATION_270: sx = y; sy = -x; break;
            default:
        }
        web.evaluateJavascript("window.onMotion&&onMotion(" + sx + "," + sy + "," + e.values[2] + ")", null);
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
