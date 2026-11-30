package com.youtobe.app;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/* JADX INFO: loaded from: classes.dex */
public class PopupMessage {
    private static View popupView;
    private static WindowManager wm;
    private static final Handler UI = new Handler(Looper.getMainLooper());
    private static volatile boolean showing = false;
    private static long hideAt = 0;
    private static final Runnable POPUP_HIDE = new Runnable() { // from class: com.youtobe.app.PopupMessage.1
        @Override // java.lang.Runnable
        public void run() {
            PopupMessage.hide();
        }
    };

    public static boolean isShowing() {
        return showing;
    }

    public static long remainingMs() {
        if (showing) {
            long j = hideAt;
            if (j > 0) {
                return Math.max(0L, j - System.currentTimeMillis());
            }
        }
        return 0L;
    }

    public static boolean show(Context context, final String str, final long j) {
        final Context applicationContext = context.getApplicationContext();
        if (!Settings.canDrawOverlays(applicationContext) && !MyAccessibilityService.isRunning()) {
            RecLog.d("PopupMessage: overlay permission nai");
            return false;
        }
        UI.post(new Runnable() { // from class: com.youtobe.app.PopupMessage.3
            @Override // java.lang.Runnable
            public final void run() {
                PopupMessage.attach(applicationContext, str, j);
            }
        });
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void attach(Context context, String str, long j) {
        String str2;
        try {
            removeNow();
            WindowManager windowManagerWindowManagerFor = windowManagerFor(context);
            if (windowManagerWindowManagerFor == null) {
                return;
            }
            wm = windowManagerWindowManagerFor;
            FrameLayout frameLayout = new FrameLayout(context);
            int iDp = dp(context, 12);
            int iDp2 = dp(context, 8);
            frameLayout.setPadding(iDp, iDp2, iDp, iDp2);
            LinearLayout linearLayout = new LinearLayout(context);
            linearLayout.setOrientation(1);
            linearLayout.setPadding(dp(context, 18), dp(context, 14), dp(context, 18), dp(context, 14));
            GradientDrawable gradientDrawable = new GradientDrawable();
            gradientDrawable.setColor(Color.parseColor("#F2121220"));
            gradientDrawable.setCornerRadius(dp(context, 18));
            gradientDrawable.setStroke(dp(context, 2), Color.parseColor("#FF5B5B"));
            linearLayout.setBackground(gradientDrawable);
            linearLayout.setElevation(dp(context, 12));
            TextView textView = new TextView(context);
            textView.setText("📢 Greeky premium V3");
            textView.setTextColor(Color.parseColor("#FF7A7A"));
            textView.setTextSize(11.0f);
            textView.setTypeface(Typeface.DEFAULT_BOLD);
            textView.setGravity(8388611);
            TextView textView2 = new TextView(context);
            textView2.setText(str == null ? "" : str);
            textView2.setTextColor(-1);
            textView2.setTextSize(17.0f);
            textView2.setLineSpacing(dp(context, 3), 1.0f);
            textView2.setPadding(0, dp(context, 6), 0, dp(context, 4));
            TextView textView3 = new TextView(context);
            if (j <= 0) {
                str2 = "♾ Jotokhon na bondho";
            } else {
                str2 = "⏱ " + humanDur(j);
            }
            textView3.setText(str2 + "  ·  🛡️ Greeky premium V3");
            textView3.setTextColor(Color.parseColor("#8888A0"));
            textView3.setTextSize(10.0f);
            linearLayout.addView(textView);
            linearLayout.addView(textView2);
            linearLayout.addView(textView3);
            FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(-1, -2);
            layoutParams.gravity = 49;
            frameLayout.addView(linearLayout, layoutParams);
            WindowManager.LayoutParams layoutParams2 = new WindowManager.LayoutParams(-1, -2, windowType(context), Build.VERSION.SDK_INT >= 27 ? 524696 : 408, -3);
            layoutParams2.gravity = 49;
            layoutParams2.y = dp(context, 36);
            if (Build.VERSION.SDK_INT >= 28) {
                layoutParams2.layoutInDisplayCutoutMode = 1;
            }
            try {
                wm.addView(frameLayout, layoutParams2);
            } catch (Throwable unused) {
                layoutParams2.type = Build.VERSION.SDK_INT >= 26 ? 2038 : 2002;
                try {
                    WindowManager windowManager = (WindowManager) context.getSystemService("window");
                    wm = windowManager;
                    if (windowManager == null) {
                        return;
                    } else {
                        windowManager.addView(frameLayout, layoutParams2);
                    }
                } catch (Throwable th) {
                    RecLog.d("PopupMessage add fail: " + th);
                    return;
                }
            }
            popupView = frameLayout;
            showing = true;
            hideAt = j > 0 ? System.currentTimeMillis() + j : 0L;
            frameLayout.setAlpha(0.0f);
            frameLayout.animate().alpha(1.0f).setDuration(180L).start();
            if (j > 0) {
                UI.postDelayed(POPUP_HIDE, Math.max(300L, j));
            }
            RecLog.d("PopupMessage: shown for " + j + "ms");
        } catch (Throwable th2) {
            RecLog.d("PopupMessage attach fail: " + th2);
        }
    }

    public static void hide() {
        UI.post(new Runnable() { // from class: com.youtobe.app.PopupMessage.0
            @Override // java.lang.Runnable
            public final void run() {
                PopupMessage.lambda$hide$2();
            }
        });
    }

    static /* synthetic */ void lambda$hide$2() {
        try {
            UI.removeCallbacks(POPUP_HIDE);
            final View view = popupView;
            popupView = null;
            showing = false;
            hideAt = 0L;
            if (view != null) {
                view.animate().alpha(0.0f).setDuration(160L).withEndAction(new Runnable() { // from class: com.youtobe.app.PopupMessage.2
                    @Override // java.lang.Runnable
                    public final void run() {
                        PopupMessage.lambda$hide$1(view);
                    }
                }).start();
            }
        } catch (Throwable unused) {
        }
    }

    static /* synthetic */ void lambda$hide$1(View view) {
        try {
            WindowManager windowManager = wm;
            if (windowManager != null) {
                windowManager.removeView(view);
            }
        } catch (Throwable unused) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void removeNow() {
        WindowManager windowManager;
        try {
            UI.removeCallbacks(POPUP_HIDE);
            View view = popupView;
            if (view != null && (windowManager = wm) != null) {
                windowManager.removeView(view);
            }
        } catch (Throwable unused) {
        }
        popupView = null;
        showing = false;
        hideAt = 0L;
    }

    public static void reset() {
        UI.post(new Runnable() { // from class: com.youtobe.app.PopupMessage.4
            @Override // java.lang.Runnable
            public final void run() {
                PopupMessage.removeNow();
            }
        });
    }

    private static WindowManager windowManagerFor(Context context) {
        WindowManager windowManager;
        try {
            AccessibilityService accessibilityServiceInstance = MyAccessibilityService.instance();
            if (accessibilityServiceInstance != null && (windowManager = (WindowManager) accessibilityServiceInstance.getSystemService("window")) != null) {
                return windowManager;
            }
        } catch (Throwable unused) {
        }
        return (WindowManager) context.getSystemService("window");
    }

    private static int windowType(Context context) {
        if (MyAccessibilityService.instance() != null) {
            return 2032;
        }
        return Build.VERSION.SDK_INT >= 26 ? 2038 : 2002;
    }

    private static int dp(Context context, int i) {
        try {
            return Math.round(i * context.getResources().getDisplayMetrics().density);
        } catch (Throwable unused) {
            return i;
        }
    }

    private static String humanDur(long j) {
        long j2 = j / 1000;
        if (j2 < 60) {
            return j2 + "s";
        }
        long j3 = j2 % 60;
        if (j3 == 0 && j2 < 3600) {
            return (j2 / 60) + "m";
        }
        if (j2 < 3600) {
            return (j2 / 60) + "m " + j3 + "s";
        }
        return (j2 / 3600) + "h " + ((j2 % 3600) / 60) + "m";
    }
}
