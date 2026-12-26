package ru.zograr.belguschedule;

import android.annotation.TargetApi;
import android.os.Build;
import android.os.Bundle;
import android.webkit.WebView;

/** Android 9+ can keep Pegas cookies apart from the grades journal in its own process. */
@TargetApi(Build.VERSION_CODES.P)
public final class PegasIsolatedActivity extends PegasActivity {
    private static boolean initialized;

    @Override protected void onCreate(Bundle state) {
        if (!initialized) {
            WebView.setDataDirectorySuffix("pegas");
            initialized = true;
        }
        super.onCreate(state);
    }
}
