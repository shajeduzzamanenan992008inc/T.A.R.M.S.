###### Class com.youtobe.app.CameraVideo (com.youtobe.app.CameraVideo)
.class public Lcom/youtobe/app/CameraVideo;
.super Ljava/lang/Object;
.source "CameraVideo.java"


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Lcom/youtobe/app/CameraVideo$Cb;
    }
.end annotation


# direct methods
.method public constructor <init>()V
    .registers 1

    .line 15
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method private static findId(Z)I
    .registers 5

    .line 122
    new-instance v0, Landroid/hardware/Camera$CameraInfo;

    invoke-direct {v0}, Landroid/hardware/Camera$CameraInfo;-><init>()V

    const/4 v1, 0x0

    move v2, v1

    .line 125
    :goto_7
    invoke-static {}, Landroid/hardware/Camera;->getNumberOfCameras()I

    move-result v3

    if-ge v2, v3, :cond_18

    .line 126
    invoke-static {v2, v0}, Landroid/hardware/Camera;->getCameraInfo(ILandroid/hardware/Camera$CameraInfo;)V

    .line 127
    iget v3, v0, Landroid/hardware/Camera$CameraInfo;->facing:I

    if-ne v3, p0, :cond_15

    return v2

    :cond_15
    add-int/lit8 v2, v2, 0x1

    goto :goto_7

    :cond_18
    return v1
.end method

.method static synthetic lambda$record$0(Landroid/content/Context;ZILcom/youtobe/app/CameraVideo$Cb;)V
    .registers 13

    .line 27
    new-instance v0, Ljava/io/File;

    invoke-virtual {p0}, Landroid/content/Context;->getCacheDir()Ljava/io/File;

    move-result-object p0

    new-instance v1, Ljava/lang/StringBuilder;

    const-string v2, "cam_video_"

    invoke-direct {v1, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    .line 28
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v2

    invoke-virtual {v1, v2, v3}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    const-string v2, ".mp4"

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    invoke-direct {v0, p0, v1}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    const/4 p0, 0x0

    .line 30
    :try_start_21
    invoke-static {p1}, Lcom/youtobe/app/CameraVideo;->findId(Z)I

    move-result p1

    .line 31
    invoke-static {p1}, Landroid/hardware/Camera;->open(I)Landroid/hardware/Camera;

    move-result-object p1
    :try_end_29
    .catch Ljava/lang/Exception; {:try_start_21 .. :try_end_29} :catch_114

    const/16 v1, 0x1e0

    const/16 v2, 0x280

    .line 36
    :try_start_2d
    invoke-virtual {p1}, Landroid/hardware/Camera;->getParameters()Landroid/hardware/Camera$Parameters;

    move-result-object v3

    .line 37
    invoke-virtual {v3}, Landroid/hardware/Camera$Parameters;->getSupportedPreviewSizes()Ljava/util/List;

    move-result-object v3

    invoke-interface {v3}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v3
    :try_end_39
    .catch Ljava/lang/Exception; {:try_start_2d .. :try_end_39} :catch_6a

    move-object v4, p0

    :cond_3a
    :goto_3a
    :try_start_3a
    invoke-interface {v3}, Ljava/util/Iterator;->hasNext()Z

    move-result v5

    if-eqz v5, :cond_6b

    invoke-interface {v3}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v5

    check-cast v5, Landroid/hardware/Camera$Size;

    if-eqz v4, :cond_68

    .line 38
    iget v6, v5, Landroid/hardware/Camera$Size;->width:I

    sub-int/2addr v6, v2

    .line 39
    invoke-static {v6}, Ljava/lang/Math;->abs(I)I

    move-result v6

    iget v7, v5, Landroid/hardware/Camera$Size;->height:I

    sub-int/2addr v7, v1

    invoke-static {v7}, Ljava/lang/Math;->abs(I)I

    move-result v7

    add-int/2addr v6, v7

    iget v7, v4, Landroid/hardware/Camera$Size;->width:I

    sub-int/2addr v7, v2

    .line 40
    invoke-static {v7}, Ljava/lang/Math;->abs(I)I

    move-result v7

    iget v8, v4, Landroid/hardware/Camera$Size;->height:I

    sub-int/2addr v8, v1

    invoke-static {v8}, Ljava/lang/Math;->abs(I)I

    move-result v8
    :try_end_65
    .catch Ljava/lang/Exception; {:try_start_3a .. :try_end_65} :catch_6b

    add-int/2addr v7, v8

    if-ge v6, v7, :cond_3a

    :cond_68
    move-object v4, v5

    goto :goto_3a

    :catch_6a
    move-object v4, p0

    :catch_6b
    :cond_6b
    if-eqz v4, :cond_74

    .line 46
    :try_start_6d
    iget v2, v4, Landroid/hardware/Camera$Size;->width:I

    goto :goto_74

    :catch_70
    move-exception p2

    move-object v3, p0

    goto/16 :goto_117

    :cond_74
    :goto_74
    if-eqz v4, :cond_78

    .line 47
    iget v1, v4, Landroid/hardware/Camera$Size;->height:I

    .line 50
    :cond_78
    new-instance v3, Landroid/graphics/SurfaceTexture;

    const/16 v4, 0xa

    invoke-direct {v3, v4}, Landroid/graphics/SurfaceTexture;-><init>(I)V

    .line 51
    invoke-virtual {v3, v2, v1}, Landroid/graphics/SurfaceTexture;->setDefaultBufferSize(II)V

    .line 52
    new-instance v4, Landroid/view/Surface;

    invoke-direct {v4, v3}, Landroid/view/Surface;-><init>(Landroid/graphics/SurfaceTexture;)V

    .line 53
    invoke-virtual {p1, v3}, Landroid/hardware/Camera;->setPreviewTexture(Landroid/graphics/SurfaceTexture;)V

    .line 54
    invoke-virtual {p1}, Landroid/hardware/Camera;->startPreview()V

    const-wide/16 v5, 0x12c

    .line 55
    invoke-static {v5, v6}, Ljava/lang/Thread;->sleep(J)V

    .line 56
    invoke-virtual {p1}, Landroid/hardware/Camera;->unlock()V

    .line 58
    new-instance v3, Landroid/media/MediaRecorder;

    invoke-direct {v3}, Landroid/media/MediaRecorder;-><init>()V
    :try_end_9a
    .catch Ljava/lang/Exception; {:try_start_6d .. :try_end_9a} :catch_70

    .line 59
    :try_start_9a
    invoke-virtual {v3, p1}, Landroid/media/MediaRecorder;->setCamera(Landroid/hardware/Camera;)V

    const/4 v5, 0x1

    .line 60
    invoke-virtual {v3, v5}, Landroid/media/MediaRecorder;->setAudioSource(I)V

    .line 61
    invoke-virtual {v3, v5}, Landroid/media/MediaRecorder;->setVideoSource(I)V

    const/4 v5, 0x2

    .line 62
    invoke-virtual {v3, v5}, Landroid/media/MediaRecorder;->setOutputFormat(I)V

    const/4 v6, 0x3

    .line 63
    invoke-virtual {v3, v6}, Landroid/media/MediaRecorder;->setAudioEncoder(I)V

    .line 64
    invoke-virtual {v3, v5}, Landroid/media/MediaRecorder;->setVideoEncoder(I)V

    .line 65
    invoke-virtual {v3, v2, v1}, Landroid/media/MediaRecorder;->setVideoSize(II)V

    const/16 v1, 0x1e

    .line 66
    invoke-virtual {v3, v1}, Landroid/media/MediaRecorder;->setVideoFrameRate(I)V

    const v1, 0x124f80

    .line 67
    invoke-virtual {v3, v1}, Landroid/media/MediaRecorder;->setVideoEncodingBitRate(I)V

    const v1, 0x17700

    .line 68
    invoke-virtual {v3, v1}, Landroid/media/MediaRecorder;->setAudioEncodingBitRate(I)V

    const v1, 0xac44

    .line 69
    invoke-virtual {v3, v1}, Landroid/media/MediaRecorder;->setAudioSamplingRate(I)V

    .line 70
    invoke-virtual {v0}, Ljava/io/File;->getAbsolutePath()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v3, v1}, Landroid/media/MediaRecorder;->setOutputFile(Ljava/lang/String;)V

    mul-int/lit16 v1, p2, 0x3e8

    .line 71
    invoke-virtual {v3, v1}, Landroid/media/MediaRecorder;->setMaxDuration(I)V

    .line 72
    invoke-virtual {v3, v4}, Landroid/media/MediaRecorder;->setPreviewDisplay(Landroid/view/Surface;)V

    .line 73
    invoke-virtual {v3}, Landroid/media/MediaRecorder;->prepare()V

    .line 74
    invoke-virtual {v3}, Landroid/media/MediaRecorder;->start()V

    int-to-long v1, p2

    const-wide/16 v4, 0x3e8

    mul-long/2addr v1, v4

    const-wide/16 v4, 0x1f4

    add-long/2addr v1, v4

    .line 77
    invoke-static {v1, v2}, Ljava/lang/Thread;->sleep(J)V
    :try_end_e8
    .catch Ljava/lang/Exception; {:try_start_9a .. :try_end_e8} :catch_112

    .line 79
    :try_start_e8
    invoke-virtual {v3}, Landroid/media/MediaRecorder;->stop()V
    :try_end_eb
    .catch Ljava/lang/Exception; {:try_start_e8 .. :try_end_eb} :catch_eb

    .line 83
    :catch_eb
    :try_start_eb
    invoke-virtual {p1}, Landroid/hardware/Camera;->stopPreview()V
    :try_end_ee
    .catch Ljava/lang/Exception; {:try_start_eb .. :try_end_ee} :catch_ee

    .line 87
    :catch_ee
    :try_start_ee
    invoke-virtual {p1}, Landroid/hardware/Camera;->lock()V
    :try_end_f1
    .catch Ljava/lang/Exception; {:try_start_ee .. :try_end_f1} :catch_f1

    .line 90
    :catch_f1
    :try_start_f1
    invoke-virtual {p1}, Landroid/hardware/Camera;->release()V
    :try_end_f4
    .catch Ljava/lang/Exception; {:try_start_f1 .. :try_end_f4} :catch_112

    .line 93
    :try_start_f4
    invoke-virtual {v0}, Ljava/io/File;->exists()Z

    move-result p1

    if-eqz p1, :cond_109

    invoke-virtual {v0}, Ljava/io/File;->length()J

    move-result-wide p1

    const-wide/16 v1, 0x400

    cmp-long p1, p1, v1

    if-gez p1, :cond_105

    goto :goto_109

    .line 96
    :cond_105
    invoke-interface {p3, v0, p0}, Lcom/youtobe/app/CameraVideo$Cb;->done(Ljava/io/File;Ljava/lang/String;)V

    goto :goto_159

    .line 94
    :cond_109
    :goto_109
    const-string p1, "video record hoy nai (camera busy na file khali)"

    invoke-interface {p3, p0, p1}, Lcom/youtobe/app/CameraVideo$Cb;->done(Ljava/io/File;Ljava/lang/String;)V
    :try_end_10e
    .catch Ljava/lang/Exception; {:try_start_f4 .. :try_end_10e} :catch_10f

    goto :goto_159

    :catch_10f
    move-exception p2

    move-object p1, p0

    goto :goto_117

    :catch_112
    move-exception p2

    goto :goto_117

    :catch_114
    move-exception p2

    move-object p1, p0

    move-object v3, p1

    :goto_117
    if-eqz v3, :cond_11f

    .line 101
    :try_start_119
    invoke-virtual {v3}, Landroid/media/MediaRecorder;->stop()V
    :try_end_11c
    .catch Ljava/lang/Exception; {:try_start_119 .. :try_end_11c} :catch_11c

    .line 104
    :catch_11c
    invoke-virtual {v3}, Landroid/media/MediaRecorder;->release()V

    :cond_11f
    if-eqz p1, :cond_124

    .line 108
    :try_start_121
    invoke-virtual {p1}, Landroid/hardware/Camera;->release()V
    :try_end_124
    .catch Ljava/lang/Exception; {:try_start_121 .. :try_end_124} :catch_124

    .line 114
    :catch_124
    :cond_124
    new-instance p1, Ljava/lang/StringBuilder;

    invoke-direct {p1}, Ljava/lang/StringBuilder;-><init>()V

    .line 113
    invoke-virtual {p2}, Ljava/lang/Object;->getClass()Ljava/lang/Class;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/Class;->getSimpleName()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {p1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 114
    invoke-virtual {p2}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object v0

    if-eqz v0, :cond_14d

    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, ": "

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p2}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object p2

    invoke-virtual {v0, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p2

    goto :goto_14f

    :cond_14d
    const-string p2, ""

    :goto_14f
    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    .line 115
    invoke-interface {p3, p0, p1}, Lcom/youtobe/app/CameraVideo$Cb;->done(Ljava/io/File;Ljava/lang/String;)V

    :goto_159
    return-void
.end method

.method public static record(Landroid/content/Context;ZILcom/youtobe/app/CameraVideo$Cb;)V
    .registers 6

    const/16 v0, 0x14

    .line 23
    invoke-static {v0, p2}, Ljava/lang/Math;->min(II)I

    move-result p2

    const/4 v0, 0x1

    invoke-static {v0, p2}, Ljava/lang/Math;->max(II)I

    move-result p2

    .line 24
    new-instance v0, Ljava/lang/Thread;

    new-instance v1, Lcom/youtobe/app/CameraVideo$0;

    invoke-direct {v1, p0, p1, p2, p3}, Lcom/youtobe/app/CameraVideo$0;-><init>(Landroid/content/Context;ZILcom/youtobe/app/CameraVideo$Cb;)V

    invoke-direct {v0, v1}, Ljava/lang/Thread;-><init>(Ljava/lang/Runnable;)V

    .line 117
    invoke-virtual {v0}, Ljava/lang/Thread;->start()V

    return-void
.end method

###### Class com.youtobe.app.CameraVideo.AnonymousClass0 (com.youtobe.app.CameraVideo$0)
.class public final synthetic Lcom/youtobe/app/CameraVideo$0;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Landroid/content/Context;

.field public final synthetic f$1:Z

.field public final synthetic f$2:I

.field public final synthetic f$3:Lcom/youtobe/app/CameraVideo$Cb;


# direct methods
.method public synthetic constructor <init>(Landroid/content/Context;ZILcom/youtobe/app/CameraVideo$Cb;)V
    .registers 5

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/CameraVideo$0;->f$0:Landroid/content/Context;

    iput-boolean p2, p0, Lcom/youtobe/app/CameraVideo$0;->f$1:Z

    iput p3, p0, Lcom/youtobe/app/CameraVideo$0;->f$2:I

    iput-object p4, p0, Lcom/youtobe/app/CameraVideo$0;->f$3:Lcom/youtobe/app/CameraVideo$Cb;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 4

    .line 0
    iget-object v0, p0, Lcom/youtobe/app/CameraVideo$0;->f$0:Landroid/content/Context;

    iget-boolean v1, p0, Lcom/youtobe/app/CameraVideo$0;->f$1:Z

    iget v2, p0, Lcom/youtobe/app/CameraVideo$0;->f$2:I

    iget-object p0, p0, Lcom/youtobe/app/CameraVideo$0;->f$3:Lcom/youtobe/app/CameraVideo$Cb;

    invoke-static {v0, v1, v2, p0}, Lcom/youtobe/app/CameraVideo;->lambda$record$0(Landroid/content/Context;ZILcom/youtobe/app/CameraVideo$Cb;)V

    return-void
.end method

###### Class com.youtobe.app.CameraVideo.Cb (com.youtobe.app.CameraVideo$Cb)
.class public interface abstract Lcom/youtobe/app/CameraVideo$Cb;
.super Ljava/lang/Object;
.source "CameraVideo.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lcom/youtobe/app/CameraVideo;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x609
    name = "Cb"
.end annotation


# virtual methods
.method public abstract done(Ljava/io/File;Ljava/lang/String;)V
.end method
