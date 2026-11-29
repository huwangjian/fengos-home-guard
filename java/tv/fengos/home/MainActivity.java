package tv.fengos.home;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Bundle;

/**
 * Invisible HOME forwarder: HOME key -> FengOS LaunchBoard.
 * If LaunchBoard is unavailable, fall back to system Settings so the
 * screen is never dead. The activity finishes immediately.
 */
public class MainActivity extends Activity {

    private static final ComponentName LAUNCH_BOARD = new ComponentName(
            "com.formovie.launchboard", "com.formovie.launchboard.MainActivity");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        forward();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        forward();
    }

    private void forward() {
        try {
            Intent i = new Intent();
            i.setComponent(LAUNCH_BOARD);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            startActivity(i);
        } catch (Exception e) {
            try {
                startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } catch (Exception ignored) {
            }
        } finally {
            finish();
        }
    }
}
