package com.desphyxia.superfooty.tv;

import android.app.Activity;
import android.content.Context;
import android.hardware.input.InputManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.util.SparseIntArray;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

/**
 * Super Footy '94 on a TV: the game (packed in the app's assets), full screen.
 *
 * Controller input is forwarded to the page as window.footyPad.native(pad, kind, index, value)
 * in the browser's "standard gamepad" numbering, because the TV's browser view doesn't pass
 * controllers to the page by itself. kind: 'b' button (0/1), 'a' stick axis (-1..1),
 * 'c' connected (0/1). Pads are numbered 0, 1, ... in the order first used; a controller that
 * reconnects gets its old number back if it's free.
 */
public class MainActivity extends Activity implements InputManager.InputDeviceListener {
    static final String GAME_URL = "file:///android_asset/game/index.html";

    private WebView web;
    private InputManager inputManager;
    private final Handler main = new Handler(Looper.getMainLooper());
    /** Android input device id -> pad number. */
    private final SparseIntArray padOf = new SparseIntArray();
    /** Pad number -> last values sent: 4 stick axes, then hat x/y. */
    private final float[][] lastAxes = new float[8][6];

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON | WindowManager.LayoutParams.FLAG_FULLSCREEN);

        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(true);
        web.setBackgroundColor(0xff000000);
        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                send("Sound.unlock();");
            }
        });
        web.addJavascriptInterface(new TvBridge(), "footyTv");
        setContentView(web);
        hideSystemBars();
        web.loadUrl(GAME_URL);

        inputManager = (InputManager) getSystemService(Context.INPUT_SERVICE);
        if (inputManager != null) inputManager.registerInputDeviceListener(this, main);
    }

    @Override
    protected void onDestroy() {
        if (inputManager != null) inputManager.unregisterInputDeviceListener(this);
        web.destroy();
        super.onDestroy();
    }

    @Override
    protected void onPause() {
        // Pause the match when the TV switches away (Home button, another app).
        send("if (typeof App !== 'undefined' && App.screen === 'match' && !App.paused && M.phase !== 'fulltime') tvBack();");
        web.onPause();
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        web.onResume();
        hideSystemBars();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) hideSystemBars();
    }

    @SuppressWarnings("deprecation")
    private void hideSystemBars() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
    }

    /** Called from the page (window.footyTv). */
    class TvBridge {
        /** Rumble a pad, if the controller supports it on this TV. */
        @JavascriptInterface
        @SuppressWarnings("deprecation")
        public void rumble(int pad, int ms, double strength) {
            int deviceId = deviceFor(pad);
            if (deviceId < 0) return;
            InputDevice dev = InputDevice.getDevice(deviceId);
            if (dev == null) return;
            Vibrator v = dev.getVibrator();
            if (v == null || !v.hasVibrator()) return;
            try {
                if (Build.VERSION.SDK_INT >= 26) {
                    int amp = Math.max(1, Math.min(255, (int) Math.round(strength * 255)));
                    v.vibrate(VibrationEffect.createOneShot(Math.max(10, ms), amp));
                } else {
                    v.vibrate(Math.max(10, ms));
                }
            } catch (RuntimeException e) {
                // Rumble is optional.
            }
        }
    }

    // --- Back -----------------------------------------------------------------

    /** The game pauses or goes back a step if it can; at the start screen the app closes. */
    private void back() {
        web.evaluateJavascript("(window.footyPad && window.footyPad.back()) ? 'y' : 'n'", result -> {
            if (result == null || !result.contains("y")) finish();
        });
    }

    // --- Controllers ------------------------------------------------------------

    private static boolean isPad(int source) {
        return (source & InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
                || (source & InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK;
    }

    private int deviceFor(int pad) {
        for (int i = 0; i < padOf.size(); i++) if (padOf.valueAt(i) == pad) return padOf.keyAt(i);
        return -1;
    }

    /** The pad number for a device: its own, or the lowest free one. */
    private int pad(int deviceId) {
        int p = padOf.get(deviceId, -1);
        if (p >= 0) return p;
        p = 0;
        while (deviceFor(p) >= 0) p++;
        if (p >= lastAxes.length) p = lastAxes.length - 1;
        padOf.put(deviceId, p);
        java.util.Arrays.fill(lastAxes[p], 0f);
        send(call(p, 'c', 0, 1));
        return p;
    }

    @Override
    public void onInputDeviceAdded(int deviceId) { }

    @Override
    public void onInputDeviceChanged(int deviceId) { }

    @Override
    public void onInputDeviceRemoved(int deviceId) {
        int p = padOf.get(deviceId, -1);
        if (p < 0) return;
        padOf.delete(deviceId);
        send(call(p, 'c', 0, 0));
    }

    /** Android key code -> standard gamepad button number, or -1. */
    private static int buttonFor(int code) {
        switch (code) {
            case KeyEvent.KEYCODE_BUTTON_A: return 0;      // PS4 cross
            case KeyEvent.KEYCODE_BUTTON_B: return 1;      // circle
            case KeyEvent.KEYCODE_BUTTON_X: return 2;      // square
            case KeyEvent.KEYCODE_BUTTON_Y: return 3;      // triangle
            case KeyEvent.KEYCODE_BUTTON_L1: return 4;
            case KeyEvent.KEYCODE_BUTTON_R1: return 5;
            case KeyEvent.KEYCODE_BUTTON_L2: return 6;
            case KeyEvent.KEYCODE_BUTTON_R2: return 7;
            case KeyEvent.KEYCODE_BUTTON_SELECT: return 8; // share
            case KeyEvent.KEYCODE_BUTTON_START: return 9;  // options
            case KeyEvent.KEYCODE_BUTTON_THUMBL: return 10;
            case KeyEvent.KEYCODE_BUTTON_THUMBR: return 11;
            case KeyEvent.KEYCODE_DPAD_UP: return 12;
            case KeyEvent.KEYCODE_DPAD_DOWN: return 13;
            case KeyEvent.KEYCODE_DPAD_LEFT: return 14;
            case KeyEvent.KEYCODE_DPAD_RIGHT: return 15;
            case KeyEvent.KEYCODE_BUTTON_MODE: return 16;  // PS button
            default: return -1;
        }
    }

    private void send(String js) {
        web.evaluateJavascript("if (window.footyPad) {" + js + "}", null);
    }

    private static String call(int pad, char kind, int index, float value) {
        return "window.footyPad.native(" + pad + ",'" + kind + "'," + index + "," + value + ");";
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        int code = e.getKeyCode();
        boolean down = e.getAction() == KeyEvent.ACTION_DOWN;
        boolean fromPad = isPad(e.getSource());

        // The remote's Back: pause / one step back in the menus.
        if (code == KeyEvent.KEYCODE_BACK && !fromPad) {
            if (!down) back();
            return true;
        }
        if (fromPad) {
            int b = buttonFor(code);
            if (b >= 0) {
                if (e.getRepeatCount() == 0) send(call(pad(e.getDeviceId()), 'b', b, down ? 1 : 0));
                return true;
            }
            // A pad's own Back (some controllers send it for Share/Select): pause.
            if (code == KeyEvent.KEYCODE_BACK) {
                if (!down) back();
                return true;
            }
        }
        // Everything else (the TV remote's arrows and OK) works the page as keys.
        return super.dispatchKeyEvent(e);
    }

    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent e) {
        if ((e.getSource() & InputDevice.SOURCE_JOYSTICK) != InputDevice.SOURCE_JOYSTICK || e.getAction() != MotionEvent.ACTION_MOVE) {
            return super.dispatchGenericMotionEvent(e);
        }
        int p = pad(e.getDeviceId());
        float[] now = {
                e.getAxisValue(MotionEvent.AXIS_X),
                e.getAxisValue(MotionEvent.AXIS_Y),
                e.getAxisValue(MotionEvent.AXIS_Z),
                e.getAxisValue(MotionEvent.AXIS_RZ),
                e.getAxisValue(MotionEvent.AXIS_HAT_X),
                e.getAxisValue(MotionEvent.AXIS_HAT_Y),
        };
        float[] was = lastAxes[p];
        StringBuilder js = new StringBuilder();
        for (int i = 0; i < 4; i++) {
            if (Math.abs(now[i] - was[i]) > 0.01f) js.append(call(p, 'a', i, now[i]));
        }
        // D-pad as a hat (PS4 on Android): -1/0/1 per direction.
        if (Math.round(now[4]) != Math.round(was[4])) {
            js.append(call(p, 'b', 14, now[4] < -0.5f ? 1 : 0)).append(call(p, 'b', 15, now[4] > 0.5f ? 1 : 0));
        }
        if (Math.round(now[5]) != Math.round(was[5])) {
            js.append(call(p, 'b', 12, now[5] < -0.5f ? 1 : 0)).append(call(p, 'b', 13, now[5] > 0.5f ? 1 : 0));
        }
        // L2 / R2 come only as their button key events. The trigger axes aren't
        // used: on some TVs the right stick is reported on them (see Ghost League).
        System.arraycopy(now, 0, was, 0, now.length);
        if (js.length() > 0) send(js.toString());
        return true;
    }
}
