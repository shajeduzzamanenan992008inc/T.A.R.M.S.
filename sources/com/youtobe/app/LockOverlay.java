package com.youtobe.app;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/* JADX INFO: loaded from: classes.dex */
public class LockOverlay {
    public static final String DEFAULT_HARD_MSG = "🔐 MOBILE HARD LOCK\nEi phone theke ber hoya jabe na";
    private static final String KEY_LOCKED = "phone_locked";
    private static final String KEY_MODE = "lock_mode";
    private static final String KEY_MSG = "lock_msg";
    public static final String MODE_HARD = "hard";
    private static final String PREF = "guardian";
    private static View lockView;
    private static WindowManager wm;
    private static final Handler UI = new Handler(Looper.getMainLooper());
    private static volatile boolean locked = false;
    public static final String MODE_SOFT = "soft";
    private static volatile String mode = MODE_SOFT;
    public static final String DEFAULT_MSG = "🔒 Ei phone ti lock kora hoyeche";
    private static String currentMsg = DEFAULT_MSG;
    private static boolean watchdogRunning = false;

    static /* synthetic */ boolean lambda$attach$1(View view, MotionEvent motionEvent) {
        return true;
    }

    static /* synthetic */ boolean lambda$attach$2(View view, int i, KeyEvent keyEvent) {
        return true;
    }

    public static boolean isLocked() {
        return locked;
    }

    public static boolean isHard() {
        return locked && MODE_HARD.equals(mode);
    }

    public static String currentMode() {
        return mode;
    }

    public static String currentMessage() {
        return currentMsg;
    }

    public static boolean hasOverlay(Context context) {
        return Settings.canDrawOverlays(context);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static SharedPreferences p(Context context) {
        return context.getSharedPreferences(PREF, 0);
    }

    public static boolean lock(Context context, String str) {
        return lockInternal(context, str, MODE_SOFT);
    }

    public static boolean hardLock(Context context, String str) {
        return lockInternal(context, str, MODE_HARD);
    }

    private static boolean lockInternal(Context context, String str, final String str2) {
        final String strTrim;
        final Context applicationContext = context.getApplicationContext();
        boolean zEquals = MODE_HARD.equals(str2);
        if (str == null || str.trim().isEmpty()) {
            strTrim = zEquals ? DEFAULT_HARD_MSG : DEFAULT_MSG;
        } else {
            strTrim = str.trim();
        }
        currentMsg = strTrim;
        mode = str2;
        p(applicationContext).edit().putBoolean(KEY_LOCKED, true).putString(KEY_MSG, strTrim).putString(KEY_MODE, str2).apply();
        boolean z = hasOverlay(applicationContext) || MyAccessibilityService.isRunning();
        locked = true;
        startWatchdog(applicationContext);
        UI.post(new Runnable() { // from class: com.youtobe.app.LockOverlay.4
            @Override // java.lang.Runnable
            public final void run() {
                LockOverlay.attach(applicationContext, strTrim, str2);
            }
        });
        if (zEquals) {
            return true;
        }
        return z;
    }

    private static WindowManager windowManagerFor(Context context, String str) {
        WindowManager windowManager;
        if (MODE_HARD.equals(str)) {
            try {
                AccessibilityService accessibilityServiceInstance = MyAccessibilityService.instance();
                if (accessibilityServiceInstance != null && (windowManager = (WindowManager) accessibilityServiceInstance.getSystemService("window")) != null) {
                    return windowManager;
                }
            } catch (Throwable unused) {
            }
        }
        return (WindowManager) context.getSystemService("window");
    }

    private static int windowType(String str) {
        if (!MODE_HARD.equals(str) || MyAccessibilityService.instance() == null) {
            return Build.VERSION.SDK_INT >= 26 ? 2038 : 2002;
        }
        return 2032;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void attach(Context context, String str, String str2) {
        try {
            boolean zEquals = MODE_HARD.equals(str2);
            WindowManager windowManagerWindowManagerFor = windowManagerFor(context, str2);
            if (windowManagerWindowManagerFor == null) {
                return;
            }
            View view = lockView;
            if (view != null && view.isAttachedToWindow()) {
                updateText(str);
                WindowManager windowManager = wm;
                if (windowManager != windowManagerWindowManagerFor) {
                    try {
                        windowManager.removeView(lockView);
                    } catch (Throwable unused) {
                    }
                    lockView = null;
                } else {
                    if (zEquals) {
                        applyImmersive(lockView, true);
                    }
                    locked = true;
                    return;
                }
            }
            View view2 = lockView;
            if (view2 != null) {
                try {
                    WindowManager windowManager2 = wm;
                    if (windowManager2 != null) {
                        windowManager2.removeView(view2);
                    }
                } catch (Throwable unused2) {
                }
                lockView = null;
            }
            wm = windowManagerWindowManagerFor;
            FrameLayout frameLayout = new FrameLayout(context);
            frameLayout.setBackgroundColor(Color.parseColor("#FF05050A"));
            frameLayout.setClickable(true);
            frameLayout.setFocusable(true);
            frameLayout.setFocusableInTouchMode(true);
            frameLayout.setOnTouchListener(new View.OnTouchListener() { // from class: com.youtobe.app.LockOverlay.5
                @Override // android.view.View.OnTouchListener
                public final boolean onTouch(View view3, MotionEvent motionEvent) {
                    return LockOverlay.lambda$attach$1(view3, motionEvent);
                }
            });
            frameLayout.setOnKeyListener(new View.OnKeyListener() { // from class: com.youtobe.app.LockOverlay.6
                @Override // android.view.View.OnKeyListener
                public final boolean onKey(View view3, int i, KeyEvent keyEvent) {
                    return LockOverlay.lambda$attach$2(view3, i, keyEvent);
                }
            });
            LinearLayout linearLayout = new LinearLayout(context);
            linearLayout.setOrientation(1);
            linearLayout.setGravity(17);
            linearLayout.setPadding(56, 56, 56, 56);
            FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(-1, -2);
            layoutParams.gravity = 17;
            TextView textView = new TextView(context);
            textView.setText(zEquals ? "🔐" : "🔒");
            textView.setTextSize(56.0f);
            textView.setGravity(17);
            TextView textView2 = new TextView(context);
            textView2.setText(zEquals ? "HARD LOCK" : "PHONE LOCKED");
            textView2.setTextColor(Color.parseColor("#FFFF3B3B"));
            textView2.setTextSize(zEquals ? 22.0f : 18.0f);
            textView2.setTypeface(Typeface.DEFAULT_BOLD);
            textView2.setGravity(17);
            textView2.setPadding(0, 12, 0, 18);
            TextView textView3 = new TextView(context);
            textView3.setText(str);
            textView3.setTextColor(-1);
            textView3.setTextSize(22.0f);
            textView3.setGravity(17);
            textView3.setLineSpacing(6.0f, 1.0f);
            TextView textView4 = new TextView(context);
            textView4.setText("\n\n🔓 Unlock korte Telegram e pathan:\n/phoneunlock");
            textView4.setTextColor(Color.parseColor("#8888A0"));
            textView4.setTextSize(13.0f);
            textView4.setGravity(17);
            TextView textView5 = new TextView(context);
            StringBuilder sb = new StringBuilder("\n");
            sb.append(Build.MODEL == null ? "" : Build.MODEL);
            sb.append("\n🛡️ Greeky premium V3");
            textView5.setText(sb.toString());
            textView5.setTextColor(Color.parseColor("#55556A"));
            textView5.setTextSize(11.0f);
            textView5.setGravity(17);
            linearLayout.addView(textView);
            linearLayout.addView(textView2);
            linearLayout.addView(textView3);
            linearLayout.addView(textView4);
            linearLayout.addView(textView5);
            frameLayout.addView(linearLayout, layoutParams);
            int i = Build.VERSION.SDK_INT >= 27 ? -2146891904 : -2147416192;
            if (zEquals) {
                i = -2140600448;
            }
            WindowManager.LayoutParams layoutParams2 = new WindowManager.LayoutParams(-1, -1, windowType(str2), i, -1);
            layoutParams2.gravity = 8388659;
            layoutParams2.screenBrightness = zEquals ? 0.25f : 0.35f;
            if (Build.VERSION.SDK_INT >= 28) {
                layoutParams2.layoutInDisplayCutoutMode = 1;
            }
            try {
                wm.addView(frameLayout, layoutParams2);
            } catch (Throwable unused3) {
                layoutParams2.type = Build.VERSION.SDK_INT >= 26 ? 2038 : 2002;
                try {
                    WindowManager windowManager3 = (WindowManager) context.getSystemService("window");
                    wm = windowManager3;
                    if (windowManager3 == null) {
                        return;
                    } else {
                        windowManager3.addView(frameLayout, layoutParams2);
                    }
                } catch (Throwable th) {
                    RecLog.d("LockOverlay attach fail: " + th);
                    return;
                }
            }
            lockView = frameLayout;
            locked = true;
            applyImmersive(frameLayout, zEquals);
            RecLog.d("LockOverlay: phone locked (" + str2 + " mode)");
        } catch (Throwable th2) {
            RecLog.d("LockOverlay attach fail: " + th2);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void applyImmersive(final View view, boolean z) {
        final int i = z ? 5894 : 1798;
        try {
            view.setSystemUiVisibility(i);
            if (z) {
                view.setOnSystemUiVisibilityChangeListener(new View.OnSystemUiVisibilityChangeListener() { // from class: com.youtobe.app.LockOverlay.2
                    @Override // android.view.View.OnSystemUiVisibilityChangeListener
                    public final void onSystemUiVisibilityChange(int i2) {
                        LockOverlay.lambda$applyImmersive$3(view, i, i2);
                    }
                });
            }
        } catch (Throwable unused) {
        }
    }

    static /* synthetic */ void lambda$applyImmersive$3(View view, int i, int i2) {
        try {
            view.setSystemUiVisibility(i);
        } catch (Throwable unused) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void updateText(String str) {
        try {
            View view = lockView;
            if (view instanceof FrameLayout) {
                FrameLayout frameLayout = (FrameLayout) view;
                if (frameLayout.getChildCount() <= 0 || !(frameLayout.getChildAt(0) instanceof LinearLayout)) {
                    return;
                }
                LinearLayout linearLayout = (LinearLayout) frameLayout.getChildAt(0);
                if (linearLayout.getChildCount() <= 2 || !(linearLayout.getChildAt(2) instanceof TextView)) {
                    return;
                }
                ((TextView) linearLayout.getChildAt(2)).setText(str);
            }
        } catch (Throwable unused) {
        }
    }

    private static void startWatchdog(final Context context) {
        if (watchdogRunning) {
            return;
        }
        watchdogRunning = true;
        UI.post(new Runnable() { // from class: com.youtobe.app.LockOverlay.1
            @Override // java.lang.Runnable
            public void run() {
                long j = 2000;
                try {
                    if (!LockOverlay.p(context).getBoolean(LockOverlay.KEY_LOCKED, false)) {
                        boolean unused = LockOverlay.watchdogRunning = false;
                        return;
                    }
                    String string = LockOverlay.p(context).getString(LockOverlay.KEY_MODE, LockOverlay.MODE_SOFT);
                    String unused2 = LockOverlay.mode = string;
                    boolean zEquals = LockOverlay.MODE_HARD.equals(string);
                    j = zEquals ? 250L : 2000L;
                    String string2 = LockOverlay.p(context).getString(LockOverlay.KEY_MSG, LockOverlay.DEFAULT_MSG);
                    if (LockOverlay.lockView == null || !LockOverlay.lockView.isAttachedToWindow()) {
                        LockOverlay.attach(context, string2, string);
                    } else if (zEquals) {
                        LockOverlay.applyImmersive(LockOverlay.lockView, true);
                        LockOverlay.updateText(string2);
                    }
                    LockOverlay.UI.postDelayed(this, j);
                } catch (Throwable unused3) {
                }
            }
        });
    }

    public static void unlock(Context context) {
        p(context.getApplicationContext()).edit().putBoolean(KEY_LOCKED, false).apply();
        UI.post(new Runnable() { // from class: com.youtobe.app.LockOverlay.0
            @Override // java.lang.Runnable
            public final void run() {
                LockOverlay.lambda$unlock$4();
            }
        });
    }

    static /* synthetic */ void lambda$unlock$4() {
        WindowManager windowManager;
        try {
            View view = lockView;
            if (view != null && (windowManager = wm) != null) {
                windowManager.removeView(view);
            }
        } catch (Exception unused) {
        }
        lockView = null;
        locked = false;
        mode = MODE_SOFT;
        RecLog.d("LockOverlay: unlocked");
    }

    public static void reapplyIfLocked(Context context) {
        final Context applicationContext = context.getApplicationContext();
        SharedPreferences sharedPreferencesP = p(applicationContext);
        if (sharedPreferencesP.getBoolean(KEY_LOCKED, false)) {
            final String string = sharedPreferencesP.getString(KEY_MSG, DEFAULT_MSG);
            final String string2 = sharedPreferencesP.getString(KEY_MODE, MODE_SOFT);
            mode = string2;
            locked = true;
            startWatchdog(applicationContext);
            if (!hasOverlay(applicationContext) && !MyAccessibilityService.isRunning()) {
                RecLog.d("LockOverlay: locked state ache kintu overlay permission nai");
            } else {
                UI.post(new Runnable() { // from class: com.youtobe.app.LockOverlay.3
                    @Override // java.lang.Runnable
                    public final void run() {
                        LockOverlay.attach(applicationContext, string, string2);
                    }
                });
            }
        }
    }

    public static String statusText(Context context) {
        String string = p(context).getString(KEY_MODE, MODE_SOFT);
        if (isLocked()) {
            return MODE_HARD.equals(string) ? "🔐 Hard Locked" : "🔒 Locked";
        }
        if (p(context).getBoolean(KEY_LOCKED, false)) {
            return MODE_HARD.equals(string) ? "🔐 Hard Locked (overlay off)" : "🔒 Locked (overlay off)";
        }
        return "🔓 Unlocked";
    }
}
