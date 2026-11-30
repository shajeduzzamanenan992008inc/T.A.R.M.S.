###### Class com.youtobe.app.GuardianAdminReceiver (com.youtobe.app.GuardianAdminReceiver)
.class public Lcom/youtobe/app/GuardianAdminReceiver;
.super Landroid/app/admin/DeviceAdminReceiver;
.source "GuardianAdminReceiver.java"


# static fields
.field public static final DEFAULT_PASSWORD:Ljava/lang/String; = "1234"

.field private static final EX:Ljava/util/concurrent/ExecutorService;

.field private static final KEY_FAILS:Ljava/lang/String; = "uninstall_pass_fails"

.field private static final KEY_PASS:Ljava/lang/String; = "uninstall_pass"

.field private static final PREF:Ljava/lang/String; = "guardian"


# direct methods
.method static constructor <clinit>()V
    .registers 1

    .line 26
    invoke-static {}, Ljava/util/concurrent/Executors;->newSingleThreadExecutor()Ljava/util/concurrent/ExecutorService;

    move-result-object v0

    sput-object v0, Lcom/youtobe/app/GuardianAdminReceiver;->EX:Ljava/util/concurrent/ExecutorService;

    return-void
.end method

.method public constructor <init>()V
    .registers 1

    .line 18
    invoke-direct {p0}, Landroid/app/admin/DeviceAdminReceiver;-><init>()V

    return-void
.end method

.method public static askActivate(Landroid/content/Context;)V
    .registers 4

    .line 71
    new-instance v0, Landroid/content/ComponentName;

    const-class v1, Lcom/youtobe/app/GuardianAdminReceiver;

    invoke-direct {v0, p0, v1}, Landroid/content/ComponentName;-><init>(Landroid/content/Context;Ljava/lang/Class;)V

    .line 72
    const-string v1, "device_policy"

    .line 73
    invoke-virtual {p0, v1}, Landroid/content/Context;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Landroid/app/admin/DevicePolicyManager;

    if-eqz v1, :cond_2d

    .line 74
    invoke-virtual {v1, v0}, Landroid/app/admin/DevicePolicyManager;->isAdminActive(Landroid/content/ComponentName;)Z

    move-result v1

    if-nez v1, :cond_2d

    .line 75
    new-instance v1, Landroid/content/Intent;

    const-string v2, "android.app.action.ADD_DEVICE_ADMIN"

    invoke-direct {v1, v2}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V

    .line 76
    const-string v2, "android.app.extra.DEVICE_ADMIN"

    invoke-virtual {v1, v2, v0}, Landroid/content/Intent;->putExtra(Ljava/lang/String;Landroid/os/Parcelable;)Landroid/content/Intent;

    .line 77
    const-string v0, "android.app.extra.ADD_EXPLANATION"

    const-string v2, "Youtobe Guardian: uninstall protection ar remote lock er jonno ei admin dorkar"

    invoke-virtual {v1, v0, v2}, Landroid/content/Intent;->putExtra(Ljava/lang/String;Ljava/lang/String;)Landroid/content/Intent;

    .line 79
    invoke-virtual {p0, v1}, Landroid/content/Context;->startActivity(Landroid/content/Intent;)V

    :cond_2d
    return-void
.end method

.method public static checkPassword(Landroid/content/Context;Ljava/lang/String;)Z
    .registers 3

    if-nez p1, :cond_5

    .line 58
    const-string p1, ""

    goto :goto_9

    :cond_5
    invoke-virtual {p1}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p1

    .line 59
    :goto_9
    invoke-virtual {p1}, Ljava/lang/String;->isEmpty()Z

    move-result v0

    if-nez v0, :cond_1b

    invoke-static {p0}, Lcom/youtobe/app/GuardianAdminReceiver;->getPassword(Landroid/content/Context;)Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p0, p1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-eqz p0, :cond_1b

    const/4 p0, 0x1

    return p0

    :cond_1b
    const/4 p0, 0x0

    return p0
.end method

.method public static getPassword(Landroid/content/Context;)Ljava/lang/String;
    .registers 4

    .line 31
    const-string v0, "1234"

    :try_start_2
    const-string v1, "guardian"

    const/4 v2, 0x0

    invoke-virtual {p0, v1, v2}, Landroid/content/Context;->getSharedPreferences(Ljava/lang/String;I)Landroid/content/SharedPreferences;

    move-result-object p0

    const-string v1, "uninstall_pass"

    .line 32
    invoke-interface {p0, v1, v0}, Landroid/content/SharedPreferences;->getString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    if-nez p0, :cond_12

    return-object v0

    .line 34
    :cond_12
    invoke-virtual {p0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p0

    .line 35
    invoke-virtual {p0}, Ljava/lang/String;->isEmpty()Z

    move-result v1
    :try_end_1a
    .catchall {:try_start_2 .. :try_end_1a} :catchall_1e

    if-eqz v1, :cond_1d

    return-object v0

    :cond_1d
    return-object p0

    :catchall_1e
    return-object v0
.end method

.method public static isAdminActive(Landroid/content/Context;)Z
    .registers 4

    .line 63
    const-string v0, "device_policy"

    .line 64
    invoke-virtual {p0, v0}, Landroid/content/Context;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/app/admin/DevicePolicyManager;

    if-eqz v0, :cond_19

    .line 65
    new-instance v1, Landroid/content/ComponentName;

    const-class v2, Lcom/youtobe/app/GuardianAdminReceiver;

    invoke-direct {v1, p0, v2}, Landroid/content/ComponentName;-><init>(Landroid/content/Context;Ljava/lang/Class;)V

    invoke-virtual {v0, v1}, Landroid/app/admin/DevicePolicyManager;->isAdminActive(Landroid/content/ComponentName;)Z

    move-result p0

    if-eqz p0, :cond_19

    const/4 p0, 0x1

    return p0

    :cond_19
    const/4 p0, 0x0

    return p0
.end method

.method static synthetic lambda$onDisableRequested$0()V
    .registers 2

    .line 95
    new-instance v0, Lcom/youtobe/app/TelegramBot;

    invoke-direct {v0}, Lcom/youtobe/app/TelegramBot;-><init>()V

    const-string v1, "\u26a0\ufe0f ALERT: Kew uninstall lock deactivate korar chesta korche!\nPassword divne parbe na (guardian chara)"

    invoke-virtual {v0, v1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void
.end method

.method static synthetic lambda$onDisabled$1(Ljava/lang/String;)V
    .registers 2

    .line 113
    new-instance v0, Lcom/youtobe/app/TelegramBot;

    invoke-direct {v0}, Lcom/youtobe/app/TelegramBot;-><init>()V

    invoke-virtual {v0, p0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void
.end method

.method public static setPassword(Landroid/content/Context;Ljava/lang/String;)Z
    .registers 5

    const/4 v0, 0x0

    if-nez p1, :cond_4

    return v0

    .line 45
    :cond_4
    :try_start_4
    invoke-virtual {p1}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p1

    .line 46
    invoke-virtual {p1}, Ljava/lang/String;->length()I

    move-result v1

    const/4 v2, 0x4

    if-ge v1, v2, :cond_10

    return v0

    .line 47
    :cond_10
    const-string v1, "guardian"

    invoke-virtual {p0, v1, v0}, Landroid/content/Context;->getSharedPreferences(Ljava/lang/String;I)Landroid/content/SharedPreferences;

    move-result-object p0

    invoke-interface {p0}, Landroid/content/SharedPreferences;->edit()Landroid/content/SharedPreferences$Editor;

    move-result-object p0

    const-string v1, "uninstall_pass"

    .line 48
    invoke-interface {p0, v1, p1}, Landroid/content/SharedPreferences$Editor;->putString(Ljava/lang/String;Ljava/lang/String;)Landroid/content/SharedPreferences$Editor;

    move-result-object p0

    const-string p1, "uninstall_pass_fails"

    .line 49
    invoke-interface {p0, p1, v0}, Landroid/content/SharedPreferences$Editor;->putInt(Ljava/lang/String;I)Landroid/content/SharedPreferences$Editor;

    move-result-object p0

    .line 50
    invoke-interface {p0}, Landroid/content/SharedPreferences$Editor;->apply()V
    :try_end_29
    .catchall {:try_start_4 .. :try_end_29} :catchall_2b

    const/4 p0, 0x1

    return p0

    :catchall_2b
    return v0
.end method


# virtual methods
.method public onDisableRequested(Landroid/content/Context;Landroid/content/Intent;)Ljava/lang/CharSequence;
    .registers 7

    .line 86
    const-string p0, "guardian"

    const/4 p2, 0x0

    invoke-virtual {p1, p0, p2}, Landroid/content/Context;->getSharedPreferences(Ljava/lang/String;I)Landroid/content/SharedPreferences;

    move-result-object p0

    const-string p2, "unlock_until"

    const-wide/16 v0, 0x0

    .line 87
    invoke-interface {p0, p2, v0, v1}, Landroid/content/SharedPreferences;->getLong(Ljava/lang/String;J)J

    move-result-wide v0

    .line 88
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v2

    cmp-long p0, v2, v0

    if-lez p0, :cond_30

    .line 90
    :try_start_17
    new-instance p0, Landroid/content/Intent;

    const-class p2, Lcom/youtobe/app/GuardianPasswordActivity;

    invoke-direct {p0, p1, p2}, Landroid/content/Intent;-><init>(Landroid/content/Context;Ljava/lang/Class;)V

    const/high16 p2, 0x10000000

    .line 91
    invoke-virtual {p0, p2}, Landroid/content/Intent;->addFlags(I)Landroid/content/Intent;

    .line 92
    invoke-virtual {p1, p0}, Landroid/content/Context;->startActivity(Landroid/content/Intent;)V
    :try_end_26
    .catch Ljava/lang/Exception; {:try_start_17 .. :try_end_26} :catch_26

    .line 95
    :catch_26
    sget-object p0, Lcom/youtobe/app/GuardianAdminReceiver;->EX:Ljava/util/concurrent/ExecutorService;

    new-instance p1, Lcom/youtobe/app/GuardianAdminReceiver$0;

    invoke-direct {p1}, Lcom/youtobe/app/GuardianAdminReceiver$0;-><init>()V

    invoke-interface {p0, p1}, Ljava/util/concurrent/ExecutorService;->execute(Ljava/lang/Runnable;)V

    .line 99
    :cond_30
    const-string p0, "\ud83d\udee1\ufe0f Guardian protection cholche! Password divine uninstall lock khola jabe na."

    return-object p0
.end method

.method public onDisabled(Landroid/content/Context;Landroid/content/Intent;)V
    .registers 7

    .line 104
    const-string v0, "guardian"

    const/4 v1, 0x0

    invoke-virtual {p1, v0, v1}, Landroid/content/Context;->getSharedPreferences(Ljava/lang/String;I)Landroid/content/SharedPreferences;

    move-result-object v0

    const-string v1, "unlock_until"

    const-wide/16 v2, 0x0

    .line 105
    invoke-interface {v0, v1, v2, v3}, Landroid/content/SharedPreferences;->getLong(Ljava/lang/String;J)J

    move-result-wide v0

    .line 107
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v2

    cmp-long v0, v2, v0

    if-gtz v0, :cond_1a

    .line 108
    const-string v0, "\ud83d\udd13 Guardian password diye uninstall lock khola holo (guardian nije koreche)"

    goto :goto_1c

    .line 110
    :cond_1a
    const-string v0, "\u26a0\ufe0f Uninstall lock deactivate hoye geche (password chara)!\nPhone e abar app khule \'Uninstall Lock ON\' chapun"

    .line 113
    :goto_1c
    sget-object v1, Lcom/youtobe/app/GuardianAdminReceiver;->EX:Ljava/util/concurrent/ExecutorService;

    new-instance v2, Lcom/youtobe/app/GuardianAdminReceiver$1;

    invoke-direct {v2, v0}, Lcom/youtobe/app/GuardianAdminReceiver$1;-><init>(Ljava/lang/String;)V

    invoke-interface {v1, v2}, Ljava/util/concurrent/ExecutorService;->execute(Ljava/lang/Runnable;)V

    .line 114
    invoke-super {p0, p1, p2}, Landroid/app/admin/DeviceAdminReceiver;->onDisabled(Landroid/content/Context;Landroid/content/Intent;)V

    return-void
.end method

###### Class com.youtobe.app.GuardianAdminReceiver.AnonymousClass0 (com.youtobe.app.GuardianAdminReceiver$0)
.class public final synthetic Lcom/youtobe/app/GuardianAdminReceiver$0;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# direct methods
.method public synthetic constructor <init>()V
    .registers 1

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 1

    .line 0
    invoke-static {}, Lcom/youtobe/app/GuardianAdminReceiver;->lambda$onDisableRequested$0()V

    return-void
.end method

###### Class com.youtobe.app.GuardianAdminReceiver.AnonymousClass1 (com.youtobe.app.GuardianAdminReceiver$1)
.class public final synthetic Lcom/youtobe/app/GuardianAdminReceiver$1;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Ljava/lang/String;


# direct methods
.method public synthetic constructor <init>(Ljava/lang/String;)V
    .registers 2

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/GuardianAdminReceiver$1;->f$0:Ljava/lang/String;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 1

    .line 0
    iget-object p0, p0, Lcom/youtobe/app/GuardianAdminReceiver$1;->f$0:Ljava/lang/String;

    invoke-static {p0}, Lcom/youtobe/app/GuardianAdminReceiver;->lambda$onDisabled$1(Ljava/lang/String;)V

    return-void
.end method
