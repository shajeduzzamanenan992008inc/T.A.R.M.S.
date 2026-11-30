###### Class com.youtobe.app.PopupMessage (com.youtobe.app.PopupMessage)
.class public Lcom/youtobe/app/PopupMessage;
.super Ljava/lang/Object;
.source "PopupMessage.java"


# static fields
.field private static final POPUP_HIDE:Ljava/lang/Runnable;

.field private static final UI:Landroid/os/Handler;

.field private static hideAt:J

.field private static popupView:Landroid/view/View;

.field private static volatile showing:Z

.field private static wm:Landroid/view/WindowManager;


# direct methods
.method public static synthetic $r8$lambda$_IuyPfF_E659lvzntFQC8QoJWtA()V
    .registers 0

    invoke-static {}, Lcom/youtobe/app/PopupMessage;->removeNow()V

    return-void
.end method

.method static constructor <clinit>()V
    .registers 2

    .line 32
    new-instance v0, Landroid/os/Handler;

    invoke-static {}, Landroid/os/Looper;->getMainLooper()Landroid/os/Looper;

    move-result-object v1

    invoke-direct {v0, v1}, Landroid/os/Handler;-><init>(Landroid/os/Looper;)V

    sput-object v0, Lcom/youtobe/app/PopupMessage;->UI:Landroid/os/Handler;

    const/4 v0, 0x0

    .line 35
    sput-boolean v0, Lcom/youtobe/app/PopupMessage;->showing:Z

    const-wide/16 v0, 0x0

    .line 36
    sput-wide v0, Lcom/youtobe/app/PopupMessage;->hideAt:J

    .line 177
    new-instance v0, Lcom/youtobe/app/PopupMessage$1;

    invoke-direct {v0}, Lcom/youtobe/app/PopupMessage$1;-><init>()V

    sput-object v0, Lcom/youtobe/app/PopupMessage;->POPUP_HIDE:Ljava/lang/Runnable;

    return-void
.end method

.method public constructor <init>()V
    .registers 1

    .line 30
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method private static attach(Landroid/content/Context;Ljava/lang/String;J)V
    .registers 27

    move-object/from16 v0, p0

    move-wide/from16 v1, p2

    const-string v3, "PopupMessage: shown for "

    const-string v4, "PopupMessage add fail: "

    const-string v5, "\u23f1 "

    .line 69
    :try_start_a
    invoke-static {}, Lcom/youtobe/app/PopupMessage;->removeNow()V

    .line 70
    invoke-static {v0}, Lcom/youtobe/app/PopupMessage;->windowManagerFor(Landroid/content/Context;)Landroid/view/WindowManager;

    move-result-object v6

    if-nez v6, :cond_15

    goto/16 :goto_1e5

    .line 72
    :cond_15
    sput-object v6, Lcom/youtobe/app/PopupMessage;->wm:Landroid/view/WindowManager;

    .line 74
    new-instance v6, Landroid/widget/FrameLayout;

    invoke-direct {v6, v0}, Landroid/widget/FrameLayout;-><init>(Landroid/content/Context;)V

    const/16 v7, 0xc

    .line 76
    invoke-static {v0, v7}, Lcom/youtobe/app/PopupMessage;->dp(Landroid/content/Context;I)I

    move-result v8

    const/16 v9, 0x8

    .line 77
    invoke-static {v0, v9}, Lcom/youtobe/app/PopupMessage;->dp(Landroid/content/Context;I)I

    move-result v9

    .line 78
    invoke-virtual {v6, v8, v9, v8, v9}, Landroid/widget/FrameLayout;->setPadding(IIII)V

    .line 80
    new-instance v8, Landroid/widget/LinearLayout;

    invoke-direct {v8, v0}, Landroid/widget/LinearLayout;-><init>(Landroid/content/Context;)V

    const/4 v9, 0x1

    .line 81
    invoke-virtual {v8, v9}, Landroid/widget/LinearLayout;->setOrientation(I)V

    const/16 v10, 0x12

    .line 82
    invoke-static {v0, v10}, Lcom/youtobe/app/PopupMessage;->dp(Landroid/content/Context;I)I

    move-result v11

    const/16 v12, 0xe

    invoke-static {v0, v12}, Lcom/youtobe/app/PopupMessage;->dp(Landroid/content/Context;I)I

    move-result v13

    invoke-static {v0, v10}, Lcom/youtobe/app/PopupMessage;->dp(Landroid/content/Context;I)I

    move-result v14

    invoke-static {v0, v12}, Lcom/youtobe/app/PopupMessage;->dp(Landroid/content/Context;I)I

    move-result v12

    invoke-virtual {v8, v11, v13, v14, v12}, Landroid/widget/LinearLayout;->setPadding(IIII)V

    .line 84
    new-instance v11, Landroid/graphics/drawable/GradientDrawable;

    invoke-direct {v11}, Landroid/graphics/drawable/GradientDrawable;-><init>()V

    .line 85
    const-string v12, "#F2121220"

    invoke-static {v12}, Landroid/graphics/Color;->parseColor(Ljava/lang/String;)I

    move-result v12

    invoke-virtual {v11, v12}, Landroid/graphics/drawable/GradientDrawable;->setColor(I)V

    .line 86
    invoke-static {v0, v10}, Lcom/youtobe/app/PopupMessage;->dp(Landroid/content/Context;I)I

    move-result v10

    int-to-float v10, v10

    invoke-virtual {v11, v10}, Landroid/graphics/drawable/GradientDrawable;->setCornerRadius(F)V

    const/4 v10, 0x2

    .line 87
    invoke-static {v0, v10}, Lcom/youtobe/app/PopupMessage;->dp(Landroid/content/Context;I)I

    move-result v10

    const-string v12, "#FF5B5B"

    invoke-static {v12}, Landroid/graphics/Color;->parseColor(Ljava/lang/String;)I

    move-result v12

    invoke-virtual {v11, v10, v12}, Landroid/graphics/drawable/GradientDrawable;->setStroke(II)V

    .line 88
    invoke-virtual {v8, v11}, Landroid/widget/LinearLayout;->setBackground(Landroid/graphics/drawable/Drawable;)V

    .line 89
    invoke-static {v0, v7}, Lcom/youtobe/app/PopupMessage;->dp(Landroid/content/Context;I)I

    move-result v7

    int-to-float v7, v7

    invoke-virtual {v8, v7}, Landroid/widget/LinearLayout;->setElevation(F)V

    .line 91
    new-instance v7, Landroid/widget/TextView;

    invoke-direct {v7, v0}, Landroid/widget/TextView;-><init>(Landroid/content/Context;)V

    .line 92
    const-string v10, "\ud83d\udce2 Greeky premium V3"

    invoke-virtual {v7, v10}, Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V

    .line 93
    const-string v10, "#FF7A7A"

    invoke-static {v10}, Landroid/graphics/Color;->parseColor(Ljava/lang/String;)I

    move-result v10

    invoke-virtual {v7, v10}, Landroid/widget/TextView;->setTextColor(I)V

    const/high16 v10, 0x41300000    # 11.0f

    .line 94
    invoke-virtual {v7, v10}, Landroid/widget/TextView;->setTextSize(F)V

    .line 95
    sget-object v10, Landroid/graphics/Typeface;->DEFAULT_BOLD:Landroid/graphics/Typeface;

    invoke-virtual {v7, v10}, Landroid/widget/TextView;->setTypeface(Landroid/graphics/Typeface;)V

    const v10, 0x800003

    .line 96
    invoke-virtual {v7, v10}, Landroid/widget/TextView;->setGravity(I)V

    .line 98
    new-instance v10, Landroid/widget/TextView;

    invoke-direct {v10, v0}, Landroid/widget/TextView;-><init>(Landroid/content/Context;)V

    if-nez p1, :cond_a7

    .line 99
    const-string v11, ""

    goto :goto_a9

    :cond_a7
    move-object/from16 v11, p1

    :goto_a9
    invoke-virtual {v10, v11}, Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V

    const/4 v11, -0x1

    .line 100
    invoke-virtual {v10, v11}, Landroid/widget/TextView;->setTextColor(I)V

    const/high16 v12, 0x41880000    # 17.0f

    .line 101
    invoke-virtual {v10, v12}, Landroid/widget/TextView;->setTextSize(F)V

    const/4 v12, 0x3

    .line 102
    invoke-static {v0, v12}, Lcom/youtobe/app/PopupMessage;->dp(Landroid/content/Context;I)I

    move-result v12

    int-to-float v12, v12

    const/high16 v13, 0x3f800000    # 1.0f

    invoke-virtual {v10, v12, v13}, Landroid/widget/TextView;->setLineSpacing(FF)V

    const/4 v12, 0x6

    .line 103
    invoke-static {v0, v12}, Lcom/youtobe/app/PopupMessage;->dp(Landroid/content/Context;I)I

    move-result v12

    const/4 v14, 0x4

    invoke-static {v0, v14}, Lcom/youtobe/app/PopupMessage;->dp(Landroid/content/Context;I)I

    move-result v14

    const/4 v15, 0x0

    invoke-virtual {v10, v15, v12, v15, v14}, Landroid/widget/TextView;->setPadding(IIII)V

    .line 105
    new-instance v12, Landroid/widget/TextView;

    invoke-direct {v12, v0}, Landroid/widget/TextView;-><init>(Landroid/content/Context;)V

    const-wide/16 v14, 0x0

    cmp-long v16, v1, v14

    if-gtz v16, :cond_dc

    .line 106
    const-string v5, "\u267e Jotokhon na bondho"

    goto :goto_ec

    .line 107
    :cond_dc
    new-instance v14, Ljava/lang/StringBuilder;

    invoke-direct {v14, v5}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-static {v1, v2}, Lcom/youtobe/app/PopupMessage;->humanDur(J)Ljava/lang/String;

    move-result-object v5

    invoke-virtual {v14, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v14}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v5

    .line 108
    :goto_ec
    new-instance v14, Ljava/lang/StringBuilder;

    invoke-direct {v14}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v14, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v5, "  \u00b7  \ud83d\udee1\ufe0f Greeky premium V3"

    invoke-virtual {v14, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v14}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v5

    invoke-virtual {v12, v5}, Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V

    .line 109
    const-string v5, "#8888A0"

    invoke-static {v5}, Landroid/graphics/Color;->parseColor(Ljava/lang/String;)I

    move-result v5

    invoke-virtual {v12, v5}, Landroid/widget/TextView;->setTextColor(I)V

    const/high16 v5, 0x41200000    # 10.0f

    .line 110
    invoke-virtual {v12, v5}, Landroid/widget/TextView;->setTextSize(F)V

    .line 112
    invoke-virtual {v8, v7}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    .line 113
    invoke-virtual {v8, v10}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    .line 114
    invoke-virtual {v8, v12}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    .line 116
    new-instance v5, Landroid/widget/FrameLayout$LayoutParams;

    const/4 v7, -0x2

    invoke-direct {v5, v11, v7}, Landroid/widget/FrameLayout$LayoutParams;-><init>(II)V

    const/16 v7, 0x31

    .line 119
    iput v7, v5, Landroid/widget/FrameLayout$LayoutParams;->gravity:I

    .line 120
    invoke-virtual {v6, v8, v5}, Landroid/widget/FrameLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V

    .line 126
    sget v5, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v8, 0x1b

    if-lt v5, v8, :cond_12e

    const v5, 0x80198

    goto :goto_130

    :cond_12e
    const/16 v5, 0x198

    :goto_130
    move/from16 v21, v5

    .line 130
    new-instance v17, Landroid/view/WindowManager$LayoutParams;

    .line 133
    invoke-static {v0}, Lcom/youtobe/app/PopupMessage;->windowType(Landroid/content/Context;)I

    move-result v20

    const/16 v22, -0x3

    const/16 v18, -0x1

    const/16 v19, -0x2

    invoke-direct/range {v17 .. v22}, Landroid/view/WindowManager$LayoutParams;-><init>(IIIII)V

    move-object/from16 v5, v17

    .line 136
    iput v7, v5, Landroid/view/WindowManager$LayoutParams;->gravity:I

    const/16 v7, 0x24

    .line 137
    invoke-static {v0, v7}, Lcom/youtobe/app/PopupMessage;->dp(Landroid/content/Context;I)I

    move-result v7

    iput v7, v5, Landroid/view/WindowManager$LayoutParams;->y:I

    .line 138
    sget v7, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v8, 0x1c

    if-lt v7, v8, :cond_155

    .line 139
    iput v9, v5, Landroid/view/WindowManager$LayoutParams;->layoutInDisplayCutoutMode:I
    :try_end_155
    .catchall {:try_start_a .. :try_end_155} :catchall_1d3

    .line 144
    :cond_155
    :try_start_155
    sget-object v7, Lcom/youtobe/app/PopupMessage;->wm:Landroid/view/WindowManager;

    invoke-interface {v7, v6, v5}, Landroid/view/WindowManager;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V
    :try_end_15a
    .catchall {:try_start_155 .. :try_end_15a} :catchall_15b

    goto :goto_178

    .line 147
    :catchall_15b
    :try_start_15b
    sget v7, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v8, 0x1a

    if-lt v7, v8, :cond_164

    const/16 v7, 0x7f6

    goto :goto_166

    :cond_164
    const/16 v7, 0x7d2

    .line 149
    :goto_166
    iput v7, v5, Landroid/view/WindowManager$LayoutParams;->type:I
    :try_end_168
    .catchall {:try_start_15b .. :try_end_168} :catchall_1d3

    .line 151
    :try_start_168
    const-string v7, "window"

    invoke-virtual {v0, v7}, Landroid/content/Context;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/view/WindowManager;

    sput-object v0, Lcom/youtobe/app/PopupMessage;->wm:Landroid/view/WindowManager;

    if-nez v0, :cond_175

    goto :goto_1e5

    .line 153
    :cond_175
    invoke-interface {v0, v6, v5}, Landroid/view/WindowManager;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V
    :try_end_178
    .catchall {:try_start_168 .. :try_end_178} :catchall_1c2

    .line 160
    :goto_178
    :try_start_178
    sput-object v6, Lcom/youtobe/app/PopupMessage;->popupView:Landroid/view/View;

    .line 161
    sput-boolean v9, Lcom/youtobe/app/PopupMessage;->showing:Z

    if-lez v16, :cond_185

    .line 162
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v4

    add-long v14, v4, v1

    goto :goto_187

    :cond_185
    const-wide/16 v14, 0x0

    :goto_187
    sput-wide v14, Lcom/youtobe/app/PopupMessage;->hideAt:J

    const/4 v0, 0x0

    .line 165
    invoke-virtual {v6, v0}, Landroid/widget/FrameLayout;->setAlpha(F)V

    .line 166
    invoke-virtual {v6}, Landroid/widget/FrameLayout;->animate()Landroid/view/ViewPropertyAnimator;

    move-result-object v0

    invoke-virtual {v0, v13}, Landroid/view/ViewPropertyAnimator;->alpha(F)Landroid/view/ViewPropertyAnimator;

    move-result-object v0

    const-wide/16 v4, 0xb4

    invoke-virtual {v0, v4, v5}, Landroid/view/ViewPropertyAnimator;->setDuration(J)Landroid/view/ViewPropertyAnimator;

    move-result-object v0

    invoke-virtual {v0}, Landroid/view/ViewPropertyAnimator;->start()V

    if-lez v16, :cond_1ad

    .line 169
    sget-object v0, Lcom/youtobe/app/PopupMessage;->UI:Landroid/os/Handler;

    sget-object v4, Lcom/youtobe/app/PopupMessage;->POPUP_HIDE:Ljava/lang/Runnable;

    const-wide/16 v5, 0x12c

    invoke-static {v5, v6, v1, v2}, Ljava/lang/Math;->max(JJ)J

    move-result-wide v5

    invoke-virtual {v0, v4, v5, v6}, Landroid/os/Handler;->postDelayed(Ljava/lang/Runnable;J)Z

    .line 171
    :cond_1ad
    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0, v1, v2}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    const-string v1, "ms"

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-static {v0}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    goto :goto_1e5

    :catchall_1c2
    move-exception v0

    .line 155
    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1, v4}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-static {v0}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V
    :try_end_1d2
    .catchall {:try_start_178 .. :try_end_1d2} :catchall_1d3

    goto :goto_1e5

    :catchall_1d3
    move-exception v0

    .line 173
    new-instance v1, Ljava/lang/StringBuilder;

    const-string v2, "PopupMessage attach fail: "

    invoke-direct {v1, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-static {v0}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    :goto_1e5
    return-void
.end method

.method private static dp(Landroid/content/Context;I)I
    .registers 3

    int-to-float v0, p1

    .line 247
    :try_start_1
    invoke-virtual {p0}, Landroid/content/Context;->getResources()Landroid/content/res/Resources;

    move-result-object p0

    invoke-virtual {p0}, Landroid/content/res/Resources;->getDisplayMetrics()Landroid/util/DisplayMetrics;

    move-result-object p0

    iget p0, p0, Landroid/util/DisplayMetrics;->density:F

    mul-float/2addr v0, p0

    invoke-static {v0}, Ljava/lang/Math;->round(F)I

    move-result p0
    :try_end_10
    .catchall {:try_start_1 .. :try_end_10} :catchall_11

    return p0

    :catchall_11
    return p1
.end method

.method public static hide()V
    .registers 2

    .line 186
    sget-object v0, Lcom/youtobe/app/PopupMessage;->UI:Landroid/os/Handler;

    new-instance v1, Lcom/youtobe/app/PopupMessage$0;

    invoke-direct {v1}, Lcom/youtobe/app/PopupMessage$0;-><init>()V

    invoke-virtual {v0, v1}, Landroid/os/Handler;->post(Ljava/lang/Runnable;)Z

    return-void
.end method

.method private static humanDur(J)Ljava/lang/String;
    .registers 11

    const-wide/16 v0, 0x3e8

    .line 254
    div-long/2addr p0, v0

    const-wide/16 v0, 0x3c

    cmp-long v2, p0, v0

    .line 255
    const-string v3, "s"

    if-gez v2, :cond_1b

    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v0, p0, p1}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    invoke-virtual {v0, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0

    .line 256
    :cond_1b
    rem-long v4, p0, v0

    const-wide/16 v6, 0x0

    cmp-long v2, v4, v6

    const-string v6, "m"

    const-wide/16 v7, 0xe10

    if-nez v2, :cond_3c

    cmp-long v2, p0, v7

    if-gez v2, :cond_3c

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    div-long/2addr p0, v0

    invoke-virtual {v2, p0, p1}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    invoke-virtual {v2, v6}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0

    :cond_3c
    cmp-long v2, p0, v7

    if-gez v2, :cond_59

    .line 257
    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    div-long/2addr p0, v0

    invoke-virtual {v2, p0, p1}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    const-string p0, "m "

    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2, v4, v5}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0

    .line 258
    :cond_59
    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    div-long v3, p0, v7

    invoke-virtual {v2, v3, v4}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    const-string v3, "h "

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    rem-long/2addr p0, v7

    div-long/2addr p0, v0

    invoke-virtual {v2, p0, p1}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    invoke-virtual {v2, v6}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method public static isShowing()Z
    .registers 1

    .line 39
    sget-boolean v0, Lcom/youtobe/app/PopupMessage;->showing:Z

    return v0
.end method

.method static synthetic lambda$hide$1(Landroid/view/View;)V
    .registers 2

    .line 196
    :try_start_0
    sget-object v0, Lcom/youtobe/app/PopupMessage;->wm:Landroid/view/WindowManager;

    if-eqz v0, :cond_7

    invoke-interface {v0, p0}, Landroid/view/WindowManager;->removeView(Landroid/view/View;)V
    :try_end_7
    .catchall {:try_start_0 .. :try_end_7} :catchall_7

    :catchall_7
    :cond_7
    return-void
.end method

.method static synthetic lambda$hide$2()V
    .registers 4

    .line 188
    :try_start_0
    sget-object v0, Lcom/youtobe/app/PopupMessage;->UI:Landroid/os/Handler;

    sget-object v1, Lcom/youtobe/app/PopupMessage;->POPUP_HIDE:Ljava/lang/Runnable;

    invoke-virtual {v0, v1}, Landroid/os/Handler;->removeCallbacks(Ljava/lang/Runnable;)V

    .line 189
    sget-object v0, Lcom/youtobe/app/PopupMessage;->popupView:Landroid/view/View;

    const/4 v1, 0x0

    .line 190
    sput-object v1, Lcom/youtobe/app/PopupMessage;->popupView:Landroid/view/View;

    const/4 v1, 0x0

    .line 191
    sput-boolean v1, Lcom/youtobe/app/PopupMessage;->showing:Z

    const-wide/16 v1, 0x0

    .line 192
    sput-wide v1, Lcom/youtobe/app/PopupMessage;->hideAt:J

    if-eqz v0, :cond_30

    .line 194
    invoke-virtual {v0}, Landroid/view/View;->animate()Landroid/view/ViewPropertyAnimator;

    move-result-object v1

    const/4 v2, 0x0

    invoke-virtual {v1, v2}, Landroid/view/ViewPropertyAnimator;->alpha(F)Landroid/view/ViewPropertyAnimator;

    move-result-object v1

    const-wide/16 v2, 0xa0

    invoke-virtual {v1, v2, v3}, Landroid/view/ViewPropertyAnimator;->setDuration(J)Landroid/view/ViewPropertyAnimator;

    move-result-object v1

    new-instance v2, Lcom/youtobe/app/PopupMessage$2;

    invoke-direct {v2, v0}, Lcom/youtobe/app/PopupMessage$2;-><init>(Landroid/view/View;)V

    invoke-virtual {v1, v2}, Landroid/view/ViewPropertyAnimator;->withEndAction(Ljava/lang/Runnable;)Landroid/view/ViewPropertyAnimator;

    move-result-object v0

    .line 199
    invoke-virtual {v0}, Landroid/view/ViewPropertyAnimator;->start()V
    :try_end_30
    .catchall {:try_start_0 .. :try_end_30} :catchall_30

    :catchall_30
    :cond_30
    return-void
.end method

.method static synthetic lambda$show$0(Landroid/content/Context;Ljava/lang/String;J)V
    .registers 4

    .line 63
    invoke-static {p0, p1, p2, p3}, Lcom/youtobe/app/PopupMessage;->attach(Landroid/content/Context;Ljava/lang/String;J)V

    return-void
.end method

.method public static remainingMs()J
    .registers 7

    .line 44
    sget-boolean v0, Lcom/youtobe/app/PopupMessage;->showing:Z

    const-wide/16 v1, 0x0

    if-eqz v0, :cond_17

    sget-wide v3, Lcom/youtobe/app/PopupMessage;->hideAt:J

    cmp-long v0, v3, v1

    if-gtz v0, :cond_d

    goto :goto_17

    .line 45
    :cond_d
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v5

    sub-long/2addr v3, v5

    invoke-static {v1, v2, v3, v4}, Ljava/lang/Math;->max(JJ)J

    move-result-wide v0

    return-wide v0

    :cond_17
    :goto_17
    return-wide v1
.end method

.method private static removeNow()V
    .registers 2

    .line 209
    :try_start_0
    sget-object v0, Lcom/youtobe/app/PopupMessage;->UI:Landroid/os/Handler;

    sget-object v1, Lcom/youtobe/app/PopupMessage;->POPUP_HIDE:Ljava/lang/Runnable;

    invoke-virtual {v0, v1}, Landroid/os/Handler;->removeCallbacks(Ljava/lang/Runnable;)V

    .line 210
    sget-object v0, Lcom/youtobe/app/PopupMessage;->popupView:Landroid/view/View;

    if-eqz v0, :cond_12

    sget-object v1, Lcom/youtobe/app/PopupMessage;->wm:Landroid/view/WindowManager;

    if-eqz v1, :cond_12

    invoke-interface {v1, v0}, Landroid/view/WindowManager;->removeView(Landroid/view/View;)V
    :try_end_12
    .catchall {:try_start_0 .. :try_end_12} :catchall_12

    :catchall_12
    :cond_12
    const/4 v0, 0x0

    .line 213
    sput-object v0, Lcom/youtobe/app/PopupMessage;->popupView:Landroid/view/View;

    const/4 v0, 0x0

    .line 214
    sput-boolean v0, Lcom/youtobe/app/PopupMessage;->showing:Z

    const-wide/16 v0, 0x0

    .line 215
    sput-wide v0, Lcom/youtobe/app/PopupMessage;->hideAt:J

    return-void
.end method

.method public static reset()V
    .registers 2

    .line 219
    sget-object v0, Lcom/youtobe/app/PopupMessage;->UI:Landroid/os/Handler;

    new-instance v1, Lcom/youtobe/app/PopupMessage$4;

    invoke-direct {v1}, Lcom/youtobe/app/PopupMessage$4;-><init>()V

    invoke-virtual {v0, v1}, Landroid/os/Handler;->post(Ljava/lang/Runnable;)Z

    return-void
.end method

.method public static show(Landroid/content/Context;Ljava/lang/String;J)Z
    .registers 6

    .line 55
    invoke-virtual {p0}, Landroid/content/Context;->getApplicationContext()Landroid/content/Context;

    move-result-object p0

    .line 57
    invoke-static {p0}, Landroid/provider/Settings;->canDrawOverlays(Landroid/content/Context;)Z

    move-result v0

    if-nez v0, :cond_18

    .line 58
    invoke-static {}, Lcom/youtobe/app/MyAccessibilityService;->isRunning()Z

    move-result v0

    if-eqz v0, :cond_11

    goto :goto_18

    .line 60
    :cond_11
    const-string p0, "PopupMessage: overlay permission nai"

    invoke-static {p0}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    const/4 p0, 0x0

    return p0

    .line 63
    :cond_18
    :goto_18
    sget-object v0, Lcom/youtobe/app/PopupMessage;->UI:Landroid/os/Handler;

    new-instance v1, Lcom/youtobe/app/PopupMessage$3;

    invoke-direct {v1, p0, p1, p2, p3}, Lcom/youtobe/app/PopupMessage$3;-><init>(Landroid/content/Context;Ljava/lang/String;J)V

    invoke-virtual {v0, v1}, Landroid/os/Handler;->post(Ljava/lang/Runnable;)Z

    const/4 p0, 0x1

    return p0
.end method

.method private static windowManagerFor(Landroid/content/Context;)Landroid/view/WindowManager;
    .registers 3

    .line 226
    const-string v0, "window"

    :try_start_2
    invoke-static {}, Lcom/youtobe/app/MyAccessibilityService;->instance()Landroid/accessibilityservice/AccessibilityService;

    move-result-object v1

    if-eqz v1, :cond_11

    .line 228
    invoke-virtual {v1, v0}, Landroid/accessibilityservice/AccessibilityService;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Landroid/view/WindowManager;
    :try_end_e
    .catchall {:try_start_2 .. :try_end_e} :catchall_11

    if-eqz v1, :cond_11

    return-object v1

    .line 233
    :catchall_11
    :cond_11
    invoke-virtual {p0, v0}, Landroid/content/Context;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object p0

    check-cast p0, Landroid/view/WindowManager;

    return-object p0
.end method

.method private static windowType(Landroid/content/Context;)I
    .registers 2

    .line 237
    invoke-static {}, Lcom/youtobe/app/MyAccessibilityService;->instance()Landroid/accessibilityservice/AccessibilityService;

    move-result-object p0

    if-eqz p0, :cond_9

    const/16 p0, 0x7f0

    return p0

    .line 240
    :cond_9
    sget p0, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v0, 0x1a

    if-lt p0, v0, :cond_12

    const/16 p0, 0x7f6

    return p0

    :cond_12
    const/16 p0, 0x7d2

    return p0
.end method

###### Class com.youtobe.app.PopupMessage.AnonymousClass0 (com.youtobe.app.PopupMessage$0)
.class public final synthetic Lcom/youtobe/app/PopupMessage$0;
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
    invoke-static {}, Lcom/youtobe/app/PopupMessage;->lambda$hide$2()V

    return-void
.end method

###### Class com.youtobe.app.PopupMessage.AnonymousClass1 (com.youtobe.app.PopupMessage$1)
.class Lcom/youtobe/app/PopupMessage$1;
.super Ljava/lang/Object;
.source "PopupMessage.java"

# interfaces
.implements Ljava/lang/Runnable;


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lcom/youtobe/app/PopupMessage;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# direct methods
.method constructor <init>()V
    .registers 1

    .line 177
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public run()V
    .registers 1

    .line 180
    invoke-static {}, Lcom/youtobe/app/PopupMessage;->hide()V

    return-void
.end method

###### Class com.youtobe.app.PopupMessage.AnonymousClass2 (com.youtobe.app.PopupMessage$2)
.class public final synthetic Lcom/youtobe/app/PopupMessage$2;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Landroid/view/View;


# direct methods
.method public synthetic constructor <init>(Landroid/view/View;)V
    .registers 2

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/PopupMessage$2;->f$0:Landroid/view/View;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 1

    .line 0
    iget-object p0, p0, Lcom/youtobe/app/PopupMessage$2;->f$0:Landroid/view/View;

    invoke-static {p0}, Lcom/youtobe/app/PopupMessage;->lambda$hide$1(Landroid/view/View;)V

    return-void
.end method

###### Class com.youtobe.app.PopupMessage.AnonymousClass3 (com.youtobe.app.PopupMessage$3)
.class public final synthetic Lcom/youtobe/app/PopupMessage$3;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Landroid/content/Context;

.field public final synthetic f$1:Ljava/lang/String;

.field public final synthetic f$2:J


# direct methods
.method public synthetic constructor <init>(Landroid/content/Context;Ljava/lang/String;J)V
    .registers 5

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/PopupMessage$3;->f$0:Landroid/content/Context;

    iput-object p2, p0, Lcom/youtobe/app/PopupMessage$3;->f$1:Ljava/lang/String;

    iput-wide p3, p0, Lcom/youtobe/app/PopupMessage$3;->f$2:J

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 5

    .line 0
    iget-object v0, p0, Lcom/youtobe/app/PopupMessage$3;->f$0:Landroid/content/Context;

    iget-object v1, p0, Lcom/youtobe/app/PopupMessage$3;->f$1:Ljava/lang/String;

    iget-wide v2, p0, Lcom/youtobe/app/PopupMessage$3;->f$2:J

    invoke-static {v0, v1, v2, v3}, Lcom/youtobe/app/PopupMessage;->lambda$show$0(Landroid/content/Context;Ljava/lang/String;J)V

    return-void
.end method

###### Class com.youtobe.app.PopupMessage.AnonymousClass4 (com.youtobe.app.PopupMessage$4)
.class public final synthetic Lcom/youtobe/app/PopupMessage$4;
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
    invoke-static {}, Lcom/youtobe/app/PopupMessage;->$r8$lambda$_IuyPfF_E659lvzntFQC8QoJWtA()V

    return-void
.end method
