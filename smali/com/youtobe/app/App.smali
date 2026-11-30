###### Class com.youtobe.app.App (com.youtobe.app.App)
.class public Lcom/youtobe/app/App;
.super Landroid/app/Application;
.source "App.java"


# static fields
.field public static volatile lastCrash:Ljava/lang/String;


# direct methods
.method static constructor <clinit>()V
    .registers 0

    return-void
.end method

.method public constructor <init>()V
    .registers 1

    .line 18
    invoke-direct {p0}, Landroid/app/Application;-><init>()V

    return-void
.end method

.method static synthetic lambda$onCreate$0(Ljava/lang/String;)V
    .registers 5

    const-string v0, "\ud83d\udca5 CRASH REPORT\n\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\n"

    .line 46
    :try_start_2
    new-instance v1, Lcom/youtobe/app/TelegramBot;

    invoke-direct {v1}, Lcom/youtobe/app/TelegramBot;-><init>()V

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    .line 47
    invoke-virtual {p0}, Ljava/lang/String;->length()I

    move-result v0

    const/16 v3, 0xc80

    if-le v0, v3, :cond_19

    const/4 v0, 0x0

    invoke-virtual {p0, v0, v3}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object p0

    :cond_19
    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    .line 46
    invoke-virtual {v1, p0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;
    :try_end_23
    .catchall {:try_start_2 .. :try_end_23} :catchall_23

    :catchall_23
    return-void
.end method

.method private saveCrash(Ljava/lang/String;)V
    .registers 8

    .line 62
    const-string v0, "/storage/emulated/0"

    const-string v1, "/sdcard/Download"

    const-string v2, "/storage/emulated/0/Download"

    filled-new-array {v2, v0, v1}, [Ljava/lang/String;

    move-result-object v0

    const/4 v1, 0x0

    move v2, v1

    .line 67
    :goto_c
    const-string v3, "cc_crash.txt"

    const/4 v4, 0x3

    if-ge v2, v4, :cond_27

    aget-object v4, v0, v2

    .line 69
    :try_start_13
    new-instance v5, Ljava/io/File;

    invoke-direct {v5, v4, v3}, Ljava/io/File;-><init>(Ljava/lang/String;Ljava/lang/String;)V

    .line 70
    new-instance v3, Ljava/io/FileWriter;

    invoke-direct {v3, v5, v1}, Ljava/io/FileWriter;-><init>(Ljava/io/File;Z)V

    .line 71
    invoke-virtual {v3, p1}, Ljava/io/FileWriter;->write(Ljava/lang/String;)V

    .line 72
    invoke-virtual {v3}, Ljava/io/FileWriter;->close()V
    :try_end_23
    .catchall {:try_start_13 .. :try_end_23} :catchall_24

    goto :goto_3c

    :catchall_24
    add-int/lit8 v2, v2, 0x1

    goto :goto_c

    .line 78
    :cond_27
    :try_start_27
    new-instance v0, Ljava/io/File;

    const/4 v2, 0x0

    invoke-virtual {p0, v2}, Lcom/youtobe/app/App;->getExternalFilesDir(Ljava/lang/String;)Ljava/io/File;

    move-result-object p0

    invoke-direct {v0, p0, v3}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    .line 79
    new-instance p0, Ljava/io/FileWriter;

    invoke-direct {p0, v0, v1}, Ljava/io/FileWriter;-><init>(Ljava/io/File;Z)V

    .line 80
    invoke-virtual {p0, p1}, Ljava/io/FileWriter;->write(Ljava/lang/String;)V

    .line 81
    invoke-virtual {p0}, Ljava/io/FileWriter;->close()V
    :try_end_3c
    .catchall {:try_start_27 .. :try_end_3c} :catchall_3c

    :catchall_3c
    :goto_3c
    return-void
.end method


# virtual methods
.method synthetic lambda$onCreate$1$com-youtobe-app-App(Ljava/lang/Thread$UncaughtExceptionHandler;Ljava/lang/Thread;Ljava/lang/Throwable;)V
    .registers 9

    .line 0
    const-string v0, "CCV2 CRASH "

    .line 33
    :try_start_2
    new-instance v1, Ljava/io/StringWriter;

    invoke-direct {v1}, Ljava/io/StringWriter;-><init>()V

    .line 34
    new-instance v2, Ljava/io/PrintWriter;

    invoke-direct {v2, v1}, Ljava/io/PrintWriter;-><init>(Ljava/io/Writer;)V

    invoke-virtual {p3, v2}, Ljava/lang/Throwable;->printStackTrace(Ljava/io/PrintWriter;)V

    .line 35
    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    new-instance v0, Ljava/text/SimpleDateFormat;

    const-string v3, "dd MMM yyyy, HH:mm:ss"

    sget-object v4, Ljava/util/Locale;->US:Ljava/util/Locale;

    invoke-direct {v0, v3, v4}, Ljava/text/SimpleDateFormat;-><init>(Ljava/lang/String;Ljava/util/Locale;)V

    new-instance v3, Ljava/util/Date;

    invoke-direct {v3}, Ljava/util/Date;-><init>()V

    .line 36
    invoke-virtual {v0, v3}, Ljava/text/SimpleDateFormat;->format(Ljava/util/Date;)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, "\nthread="

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 37
    invoke-virtual {p2}, Ljava/lang/Thread;->getName()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, "\n\n"

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    .line 39
    sput-object v0, Lcom/youtobe/app/App;->lastCrash:Ljava/lang/String;

    .line 40
    const-string v1, "CCV2-Crash"

    invoke-static {v1, v0}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;)I

    .line 41
    invoke-direct {p0, v0}, Lcom/youtobe/app/App;->saveCrash(Ljava/lang/String;)V

    .line 44
    new-instance p0, Ljava/lang/Thread;

    new-instance v1, Lcom/youtobe/app/App$0;

    invoke-direct {v1, v0}, Lcom/youtobe/app/App$0;-><init>(Ljava/lang/String;)V

    const-string v0, "CrashReport"

    invoke-direct {p0, v1, v0}, Ljava/lang/Thread;-><init>(Ljava/lang/Runnable;Ljava/lang/String;)V

    .line 51
    invoke-virtual {p0}, Ljava/lang/Thread;->start()V

    const-wide/16 v0, 0x1770

    .line 52
    invoke-virtual {p0, v0, v1}, Ljava/lang/Thread;->join(J)V
    :try_end_5f
    .catchall {:try_start_2 .. :try_end_5f} :catchall_5f

    :catchall_5f
    if-eqz p1, :cond_64

    .line 57
    invoke-interface {p1, p2, p3}, Ljava/lang/Thread$UncaughtExceptionHandler;->uncaughtException(Ljava/lang/Thread;Ljava/lang/Throwable;)V

    :cond_64
    return-void
.end method

.method public onCreate()V
    .registers 3

    .line 24
    invoke-super {p0}, Landroid/app/Application;->onCreate()V

    .line 27
    :try_start_3
    invoke-static {p0}, Lcom/youtobe/app/Config;->init(Landroid/content/Context;)V
    :try_end_6
    .catchall {:try_start_3 .. :try_end_6} :catchall_6

    .line 30
    :catchall_6
    invoke-static {}, Ljava/lang/Thread;->getDefaultUncaughtExceptionHandler()Ljava/lang/Thread$UncaughtExceptionHandler;

    move-result-object v0

    .line 31
    new-instance v1, Lcom/youtobe/app/App$1;

    invoke-direct {v1, p0, v0}, Lcom/youtobe/app/App$1;-><init>(Lcom/youtobe/app/App;Ljava/lang/Thread$UncaughtExceptionHandler;)V

    invoke-static {v1}, Ljava/lang/Thread;->setDefaultUncaughtExceptionHandler(Ljava/lang/Thread$UncaughtExceptionHandler;)V

    return-void
.end method

###### Class com.youtobe.app.App.AnonymousClass0 (com.youtobe.app.App$0)
.class public final synthetic Lcom/youtobe/app/App$0;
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

    iput-object p1, p0, Lcom/youtobe/app/App$0;->f$0:Ljava/lang/String;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 1

    .line 0
    iget-object p0, p0, Lcom/youtobe/app/App$0;->f$0:Ljava/lang/String;

    invoke-static {p0}, Lcom/youtobe/app/App;->lambda$onCreate$0(Ljava/lang/String;)V

    return-void
.end method

###### Class com.youtobe.app.App.AnonymousClass1 (com.youtobe.app.App$1)
.class public final synthetic Lcom/youtobe/app/App$1;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Thread$UncaughtExceptionHandler;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/App;

.field public final synthetic f$1:Ljava/lang/Thread$UncaughtExceptionHandler;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/App;Ljava/lang/Thread$UncaughtExceptionHandler;)V
    .registers 3

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/App$1;->f$0:Lcom/youtobe/app/App;

    iput-object p2, p0, Lcom/youtobe/app/App$1;->f$1:Ljava/lang/Thread$UncaughtExceptionHandler;

    return-void
.end method


# virtual methods
.method public final uncaughtException(Ljava/lang/Thread;Ljava/lang/Throwable;)V
    .registers 4

    .line 0
    iget-object v0, p0, Lcom/youtobe/app/App$1;->f$0:Lcom/youtobe/app/App;

    iget-object p0, p0, Lcom/youtobe/app/App$1;->f$1:Ljava/lang/Thread$UncaughtExceptionHandler;

    invoke-virtual {v0, p0, p1, p2}, Lcom/youtobe/app/App;->lambda$onCreate$1$com-youtobe-app-App(Ljava/lang/Thread$UncaughtExceptionHandler;Ljava/lang/Thread;Ljava/lang/Throwable;)V

    return-void
.end method
