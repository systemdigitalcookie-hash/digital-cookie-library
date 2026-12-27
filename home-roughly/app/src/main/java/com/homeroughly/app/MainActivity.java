package com.homeroughly.app;

import android.app.Activity;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.os.Bundle;
import android.webkit.WebView;

/** Shows the bundled game. It needs no internet permission: everything is in assets/www. */
public class MainActivity extends Activity {
    private WebView web;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        turn(getResources().getConfiguration());
        web = new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setTextZoom(100);
        web.getSettings().setMediaPlaybackRequiresUserGesture(false);
        web.setOverScrollMode(WebView.OVER_SCROLL_NEVER);
        setContentView(web);
        web.loadUrl("file:///android_asset/www/index.html");
    }
    /** Upright on a phone or a closed foldable; any way round on an unfolded one or a tablet. */
    private void turn(Configuration c) {
        setRequestedOrientation(c.smallestScreenWidthDp >= 540 ? ActivityInfo.SCREEN_ORIENTATION_FULL_USER : ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
    }
    @Override public void onConfigurationChanged(Configuration c) { super.onConfigurationChanged(c); turn(c); }
    @Override protected void onPause() { web.evaluateJavascript("window.onHide && onHide()", null); web.onPause(); super.onPause(); }
    @Override protected void onResume() { super.onResume(); web.onResume(); web.evaluateJavascript("window.onShow && onShow()", null); }
    @Override protected void onDestroy() { web.destroy(); super.onDestroy(); }
    @Override public void onBackPressed() {
        web.evaluateJavascript("window.onBack && onBack()", used -> { if (!"true".equals(used)) moveTaskToBack(true); });
    }
}
