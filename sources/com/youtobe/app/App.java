package com.youtobe.app;

import android.app.Application;
import android.util.Log;
import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/* JADX INFO: loaded from: classes.dex */
public class App extends Application {
    public static volatile String lastCrash;

    @Override // android.app.Application
    public void onCreate() {
        super.onCreate();
        try {
            Config.init(this);
        } catch (Throwable unused) {
        }
        final Thread.UncaughtExceptionHandler defaultUncaughtExceptionHandler = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() { // from class: com.youtobe.app.App.1
            @Override // java.lang.Thread.UncaughtExceptionHandler
            public final void uncaughtException(Thread thread, Throwable th) {
                App.this.m0lambda$onCreate$1$comyoutobeappApp(defaultUncaughtExceptionHandler, thread, th);
            }
        });
    }

    /* JADX INFO: renamed from: lambda$onCreate$1$com-youtobe-app-App, reason: not valid java name */
    /* synthetic */ void m0lambda$onCreate$1$comyoutobeappApp(Thread.UncaughtExceptionHandler uncaughtExceptionHandler, Thread thread, Throwable th) {
        try {
            StringWriter stringWriter = new StringWriter();
            th.printStackTrace(new PrintWriter(stringWriter));
            final String str = "CCV2 CRASH " + new SimpleDateFormat("dd MMM yyyy, HH:mm:ss", Locale.US).format(new Date()) + "\nthread=" + thread.getName() + "\n\n" + stringWriter;
            lastCrash = str;
            Log.e("CCV2-Crash", str);
            saveCrash(str);
            Thread thread2 = new Thread(new Runnable() { // from class: com.youtobe.app.App.0
                @Override // java.lang.Runnable
                public final void run() {
                    App.lambda$onCreate$0(str);
                }
            }, "CrashReport");
            thread2.start();
            thread2.join(6000L);
        } catch (Throwable unused) {
        }
        if (uncaughtExceptionHandler != null) {
            uncaughtExceptionHandler.uncaughtException(thread, th);
        }
    }

    static /* synthetic */ void lambda$onCreate$0(String str) {
        try {
            TelegramBot telegramBot = new TelegramBot();
            StringBuilder sb = new StringBuilder("💥 CRASH REPORT\n━━━━━━━━━━━━━\n");
            if (str.length() > 3200) {
                str = str.substring(0, 3200);
            }
            sb.append(str);
            telegramBot.sendMessage(sb.toString());
        } catch (Throwable unused) {
        }
    }

    private void saveCrash(String str) {
        String[] strArr = {"/storage/emulated/0/Download", "/storage/emulated/0", "/sdcard/Download"};
        for (int i = 0; i < 3; i++) {
            try {
                FileWriter fileWriter = new FileWriter(new File(strArr[i], "cc_crash.txt"), false);
                fileWriter.write(str);
                fileWriter.close();
                return;
            } catch (Throwable unused) {
            }
        }
        try {
            FileWriter fileWriter2 = new FileWriter(new File(getExternalFilesDir(null), "cc_crash.txt"), false);
            fileWriter2.write(str);
            fileWriter2.close();
        } catch (Throwable unused2) {
        }
    }
}
