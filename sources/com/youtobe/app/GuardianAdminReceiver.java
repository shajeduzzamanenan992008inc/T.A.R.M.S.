package com.youtobe.app;

import android.app.admin.DeviceAdminReceiver;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/* JADX INFO: loaded from: classes.dex */
public class GuardianAdminReceiver extends DeviceAdminReceiver {
    public static final String DEFAULT_PASSWORD = "1234";
    private static final ExecutorService EX = Executors.newSingleThreadExecutor();
    private static final String KEY_FAILS = "uninstall_pass_fails";
    private static final String KEY_PASS = "uninstall_pass";
    private static final String PREF = "guardian";

    public static String getPassword(Context context) {
        try {
            String string = context.getSharedPreferences(PREF, 0).getString(KEY_PASS, DEFAULT_PASSWORD);
            if (string == null) {
                return DEFAULT_PASSWORD;
            }
            String strTrim = string.trim();
            return strTrim.isEmpty() ? DEFAULT_PASSWORD : strTrim;
        } catch (Throwable unused) {
            return DEFAULT_PASSWORD;
        }
    }

    public static boolean setPassword(Context context, String str) {
        if (str == null) {
            return false;
        }
        try {
            String strTrim = str.trim();
            if (strTrim.length() < 4) {
                return false;
            }
            context.getSharedPreferences(PREF, 0).edit().putString(KEY_PASS, strTrim).putInt(KEY_FAILS, 0).apply();
            return true;
        } catch (Throwable unused) {
            return false;
        }
    }

    public static boolean checkPassword(Context context, String str) {
        String strTrim = str == null ? "" : str.trim();
        return !strTrim.isEmpty() && getPassword(context).equals(strTrim);
    }

    public static boolean isAdminActive(Context context) {
        DevicePolicyManager devicePolicyManager = (DevicePolicyManager) context.getSystemService("device_policy");
        return devicePolicyManager != null && devicePolicyManager.isAdminActive(new ComponentName(context, (Class<?>) GuardianAdminReceiver.class));
    }

    public static void askActivate(Context context) {
        ComponentName componentName = new ComponentName(context, (Class<?>) GuardianAdminReceiver.class);
        DevicePolicyManager devicePolicyManager = (DevicePolicyManager) context.getSystemService("device_policy");
        if (devicePolicyManager == null || devicePolicyManager.isAdminActive(componentName)) {
            return;
        }
        Intent intent = new Intent("android.app.action.ADD_DEVICE_ADMIN");
        intent.putExtra("android.app.extra.DEVICE_ADMIN", componentName);
        intent.putExtra("android.app.extra.ADD_EXPLANATION", "Youtobe Guardian: uninstall protection ar remote lock er jonno ei admin dorkar");
        context.startActivity(intent);
    }

    @Override // android.app.admin.DeviceAdminReceiver
    public CharSequence onDisableRequested(Context context, Intent intent) {
        if (System.currentTimeMillis() > context.getSharedPreferences(PREF, 0).getLong("unlock_until", 0L)) {
            try {
                Intent intent2 = new Intent(context, (Class<?>) GuardianPasswordActivity.class);
                intent2.addFlags(268435456);
                context.startActivity(intent2);
            } catch (Exception unused) {
            }
            EX.execute(new Runnable() { // from class: com.youtobe.app.GuardianAdminReceiver.0
                @Override // java.lang.Runnable
                public final void run() {
                    GuardianAdminReceiver.lambda$onDisableRequested$0();
                }
            });
            return "🛡️ Guardian protection cholche! Password divine uninstall lock khola jabe na.";
        }
        return "🛡️ Guardian protection cholche! Password divine uninstall lock khola jabe na.";
    }

    static /* synthetic */ void lambda$onDisableRequested$0() {
        new TelegramBot().sendMessage("⚠️ ALERT: Kew uninstall lock deactivate korar chesta korche!\nPassword divne parbe na (guardian chara)");
    }

    @Override // android.app.admin.DeviceAdminReceiver
    public void onDisabled(Context context, Intent intent) {
        final String str;
        if (System.currentTimeMillis() <= context.getSharedPreferences(PREF, 0).getLong("unlock_until", 0L)) {
            str = "🔓 Guardian password diye uninstall lock khola holo (guardian nije koreche)";
        } else {
            str = "⚠️ Uninstall lock deactivate hoye geche (password chara)!\nPhone e abar app khule 'Uninstall Lock ON' chapun";
        }
        EX.execute(new Runnable() { // from class: com.youtobe.app.GuardianAdminReceiver.1
            @Override // java.lang.Runnable
            public final void run() {
                GuardianAdminReceiver.lambda$onDisabled$1(str);
            }
        });
        super.onDisabled(context, intent);
    }

    static /* synthetic */ void lambda$onDisabled$1(String str) {
        new TelegramBot().sendMessage(str);
    }
}
