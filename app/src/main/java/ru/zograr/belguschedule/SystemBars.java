package ru.zograr.belguschedule;

import android.graphics.Color;
import android.os.Build;
import android.view.View;
import android.view.Window;
import android.view.WindowInsetsController;

final class SystemBars {
    private SystemBars() {}

    static void apply(Window window, int top, int bottom, boolean lightTop, boolean lightBottom) {
        window.setStatusBarColor(top);
        window.setNavigationBarColor(Build.VERSION.SDK_INT < 26 && lightBottom ? Color.BLACK : bottom);
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController controller = window.getInsetsController();
            if (controller == null) return;
            int status = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS;
            int navigation = WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
            controller.setSystemBarsAppearance((lightTop ? status : 0) | (lightBottom ? navigation : 0),
                    status | navigation);
        } else {
            View decor = window.getDecorView();
            int status = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            int navigation = Build.VERSION.SDK_INT >= 26 ? View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR : 0;
            int otherFlags = decor.getSystemUiVisibility() & ~(status | navigation);
            decor.setSystemUiVisibility(otherFlags | (lightTop ? status : 0) | (lightBottom ? navigation : 0));
        }
    }
}
