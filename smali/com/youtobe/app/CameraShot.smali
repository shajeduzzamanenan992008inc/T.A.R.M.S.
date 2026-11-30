###### Class com.youtobe.app.CameraShot (com.youtobe.app.CameraShot)
.class public Lcom/youtobe/app/CameraShot;
.super Ljava/lang/Object;
.source "CameraShot.java"


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Lcom/youtobe/app/CameraShot$Cb;
    }
.end annotation


# direct methods
.method public constructor <init>()V
    .registers 1

    .line 14
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method private static findId(Z)I
    .registers 5

    .line 58
    new-instance v0, Landroid/hardware/Camera$CameraInfo;

    invoke-direct {v0}, Landroid/hardware/Camera$CameraInfo;-><init>()V

    const/4 v1, 0x0

    move v2, v1

    .line 61
    :goto_7
    invoke-static {}, Landroid/hardware/Camera;->getNumberOfCameras()I

    move-result v3

    if-ge v2, v3, :cond_18

    .line 62
    invoke-static {v2, v0}, Landroid/hardware/Camera;->getCameraInfo(ILandroid/hardware/Camera$CameraInfo;)V

    .line 63
    iget v3, v0, Landroid/hardware/Camera$CameraInfo;->facing:I

    if-ne v3, p0, :cond_15

    return v2

    :cond_15
    add-int/lit8 v2, v2, 0x1

    goto :goto_7

    :cond_18
    return v1
.end method

.method static synthetic lambda$take$0([[BLjava/util/concurrent/CountDownLatch;[BLandroid/hardware/Camera;)V
    .registers 4

    .line 35
    :try_start_0
    invoke-virtual {p3}, Landroid/hardware/Camera;->release()V
    :try_end_3
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_3} :catch_3

    :catch_3
    const/4 p3, 0x0

    .line 38
    aput-object p2, p0, p3

    .line 39
    invoke-virtual {p1}, Ljava/util/concurrent/CountDownLatch;->countDown()V

    return-void
.end method

.method static synthetic lambda$take$1(ZLcom/youtobe/app/CameraShot$Cb;)V
    .registers 10

    const/4 v0, 0x0

    const/4 v1, 0x1

    const/4 v2, 0x0

    if-eqz p0, :cond_a

    .line 25
    :try_start_5
    invoke-static {v1}, Lcom/youtobe/app/CameraShot;->findId(Z)I

    move-result p0

    goto :goto_e

    :cond_a
    invoke-static {v0}, Lcom/youtobe/app/CameraShot;->findId(Z)I

    move-result p0

    .line 26
    :goto_e
    invoke-static {p0}, Landroid/hardware/Camera;->open(I)Landroid/hardware/Camera;

    move-result-object p0
    :try_end_12
    .catch Ljava/lang/Exception; {:try_start_5 .. :try_end_12} :catch_4d

    .line 27
    :try_start_12
    new-instance v3, Landroid/graphics/SurfaceTexture;

    const/16 v4, 0xa

    invoke-direct {v3, v4}, Landroid/graphics/SurfaceTexture;-><init>(I)V

    invoke-virtual {p0, v3}, Landroid/hardware/Camera;->setPreviewTexture(Landroid/graphics/SurfaceTexture;)V

    .line 28
    invoke-virtual {p0}, Landroid/hardware/Camera;->startPreview()V

    const-wide/16 v3, 0x2bc

    .line 29
    invoke-static {v3, v4}, Ljava/lang/Thread;->sleep(J)V

    .line 31
    new-instance v3, Ljava/util/concurrent/CountDownLatch;

    invoke-direct {v3, v1}, Ljava/util/concurrent/CountDownLatch;-><init>(I)V

    .line 32
    new-array v1, v1, [[B

    .line 33
    new-instance v4, Lcom/youtobe/app/CameraShot$0;

    invoke-direct {v4, v1, v3}, Lcom/youtobe/app/CameraShot$0;-><init>([[BLjava/util/concurrent/CountDownLatch;)V

    invoke-virtual {p0, v2, v2, v4}, Landroid/hardware/Camera;->takePicture(Landroid/hardware/Camera$ShutterCallback;Landroid/hardware/Camera$PictureCallback;Landroid/hardware/Camera$PictureCallback;)V

    .line 41
    sget-object v4, Ljava/util/concurrent/TimeUnit;->SECONDS:Ljava/util/concurrent/TimeUnit;

    const-wide/16 v5, 0xf

    invoke-virtual {v3, v5, v6, v4}, Ljava/util/concurrent/CountDownLatch;->await(JLjava/util/concurrent/TimeUnit;)Z

    .line 42
    aget-object v0, v1, v0

    if-nez v0, :cond_44

    const-string v0, "pic neya jacche na (timeout)"

    invoke-interface {p1, v2, v0}, Lcom/youtobe/app/CameraShot$Cb;->done([BLjava/lang/String;)V

    return-void

    .line 43
    :cond_44
    invoke-interface {p1, v0, v2}, Lcom/youtobe/app/CameraShot$Cb;->done([BLjava/lang/String;)V
    :try_end_47
    .catch Ljava/lang/Exception; {:try_start_12 .. :try_end_47} :catch_48

    return-void

    :catch_48
    move-exception v0

    move-object v7, v0

    move-object v0, p0

    move-object p0, v7

    goto :goto_4f

    :catch_4d
    move-exception p0

    move-object v0, v2

    :goto_4f
    if-eqz v0, :cond_54

    .line 47
    :try_start_51
    invoke-virtual {v0}, Landroid/hardware/Camera;->release()V
    :try_end_54
    .catch Ljava/lang/Exception; {:try_start_51 .. :try_end_54} :catch_54

    .line 51
    :catch_54
    :cond_54
    invoke-virtual {p0}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object p0

    invoke-interface {p1, v2, p0}, Lcom/youtobe/app/CameraShot$Cb;->done([BLjava/lang/String;)V

    return-void
.end method

.method public static take(ZLcom/youtobe/app/CameraShot$Cb;)V
    .registers 4

    .line 22
    new-instance v0, Ljava/lang/Thread;

    new-instance v1, Lcom/youtobe/app/CameraShot$1;

    invoke-direct {v1, p0, p1}, Lcom/youtobe/app/CameraShot$1;-><init>(ZLcom/youtobe/app/CameraShot$Cb;)V

    invoke-direct {v0, v1}, Ljava/lang/Thread;-><init>(Ljava/lang/Runnable;)V

    .line 53
    invoke-virtual {v0}, Ljava/lang/Thread;->start()V

    return-void
.end method

###### Class com.youtobe.app.CameraShot.AnonymousClass0 (com.youtobe.app.CameraShot$0)
.class public final synthetic Lcom/youtobe/app/CameraShot$0;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Landroid/hardware/Camera$PictureCallback;


# instance fields
.field public final synthetic f$0:[[B

.field public final synthetic f$1:Ljava/util/concurrent/CountDownLatch;


# direct methods
.method public synthetic constructor <init>([[BLjava/util/concurrent/CountDownLatch;)V
    .registers 3

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/CameraShot$0;->f$0:[[B

    iput-object p2, p0, Lcom/youtobe/app/CameraShot$0;->f$1:Ljava/util/concurrent/CountDownLatch;

    return-void
.end method


# virtual methods
.method public final onPictureTaken([BLandroid/hardware/Camera;)V
    .registers 4

    .line 0
    iget-object v0, p0, Lcom/youtobe/app/CameraShot$0;->f$0:[[B

    iget-object p0, p0, Lcom/youtobe/app/CameraShot$0;->f$1:Ljava/util/concurrent/CountDownLatch;

    invoke-static {v0, p0, p1, p2}, Lcom/youtobe/app/CameraShot;->lambda$take$0([[BLjava/util/concurrent/CountDownLatch;[BLandroid/hardware/Camera;)V

    return-void
.end method

###### Class com.youtobe.app.CameraShot.AnonymousClass1 (com.youtobe.app.CameraShot$1)
.class public final synthetic Lcom/youtobe/app/CameraShot$1;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Z

.field public final synthetic f$1:Lcom/youtobe/app/CameraShot$Cb;


# direct methods
.method public synthetic constructor <init>(ZLcom/youtobe/app/CameraShot$Cb;)V
    .registers 3

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-boolean p1, p0, Lcom/youtobe/app/CameraShot$1;->f$0:Z

    iput-object p2, p0, Lcom/youtobe/app/CameraShot$1;->f$1:Lcom/youtobe/app/CameraShot$Cb;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 2

    .line 0
    iget-boolean v0, p0, Lcom/youtobe/app/CameraShot$1;->f$0:Z

    iget-object p0, p0, Lcom/youtobe/app/CameraShot$1;->f$1:Lcom/youtobe/app/CameraShot$Cb;

    invoke-static {v0, p0}, Lcom/youtobe/app/CameraShot;->lambda$take$1(ZLcom/youtobe/app/CameraShot$Cb;)V

    return-void
.end method

###### Class com.youtobe.app.CameraShot.Cb (com.youtobe.app.CameraShot$Cb)
.class public interface abstract Lcom/youtobe/app/CameraShot$Cb;
.super Ljava/lang/Object;
.source "CameraShot.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lcom/youtobe/app/CameraShot;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x609
    name = "Cb"
.end annotation


# virtual methods
.method public abstract done([BLjava/lang/String;)V
.end method
