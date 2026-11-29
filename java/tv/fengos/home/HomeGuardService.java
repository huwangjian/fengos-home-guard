package tv.fengos.home;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.ComponentName;
import android.content.Intent;
import android.os.SystemClock;
import android.util.Log;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;



/**
 * FengOS Home Guard: the firmware's package manager only lets its own
 * launcher resolve the HOME intent, so a normal launcher can never win.
 * This service instead intercepts the HOME key globally and opens the
 * native LaunchBoard, and forwards whenever the firmware's FallbackHome
 * blank screen comes to the front (e.g. right after boot).
 */
public class HomeGuardService extends AccessibilityService {

    private static final ComponentName LAUNCH_BOARD = new ComponentName(
            "com.formovie.launchboard", "com.formovie.launchboard.MainActivity");
    private static final String FALLBACK_HOME_CLS =
            "com.android.tv.settings.system.FallbackHome";
    private static final String TAG = "FengHome";

    private long lastForwardMs = 0;

    @Override
    protected void onServiceConnected() {
        AccessibilityServiceInfo info = getServiceInfo();
        info.eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED;
        info.feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC;
        info.flags |= AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS;
        info.flags |= AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS;
        info.notificationTimeout = 100;
        setServiceInfo(info);

        // At boot the firmware's FallbackHome blank screen comes up before we
        // are bound, so no window event will announce it. Probe the active
        // window shortly after connect (twice, for slow boots).
        android.os.Handler h = new android.os.Handler(android.os.Looper.getMainLooper());
        Runnable probe = new Runnable() {
            @Override public void run() {
                probeFallbackHome();
            }
        };
        h.postDelayed(probe, 2000);
        h.postDelayed(probe, 6000);
    }

    private void probeFallbackHome() {
        try {
            android.view.accessibility.AccessibilityNodeInfo root = getRootInActiveWindow();
            CharSequence pkg = root == null ? null : root.getPackageName();
            if (pkg != null && "com.android.tv.settings".contentEquals(pkg)) {
                forward("boot-active-window");
            }
        } catch (Exception e) {
            Log.w(TAG, "probe failed: " + e);
        }
    }

    @Override
    protected boolean onKeyEvent(KeyEvent event) {
        Log.d(TAG, "key " + event.getKeyCode() + " " + event.getAction());
        if (event.getAction() == KeyEvent.ACTION_UP
                && event.getKeyCode() == KeyEvent.KEYCODE_HOME) {
            return forward("home-key");
        }
        return false;
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return;
        CharSequence cls = event.getClassName();
        Log.d(TAG, "window " + event.getPackageName() + "/" + cls);
        if (cls != null && FALLBACK_HOME_CLS.contentEquals(cls)) {
            forward("fallback-visible");
        }
    }

    /** Returns true if the launch succeeded (consume the key only then). */
    private boolean forward(String why) {
        long now = SystemClock.uptimeMillis();
        if (now - lastForwardMs < 800) return true; // debounce key repeats / event storms
        lastForwardMs = now;
        Intent i = new Intent();
        i.setComponent(LAUNCH_BOARD);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        try {
            startActivity(i);
            Log.d(TAG, "forward ok (" + why + ")");
            return true;
        } catch (Exception e) {
            Log.w(TAG, "forward failed (" + why + "): " + e);
            return false;
        }
    }

    @Override
    public void onInterrupt() {
    }
}
