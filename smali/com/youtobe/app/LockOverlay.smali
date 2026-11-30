###### Class com.youtobe.app.LockOverlay (com.youtobe.app.LockOverlay)
.class public Lcom/youtobe/app/LockOverlay;
.super Ljava/lang/Object;
.source "LockOverlay.java"


# static fields
.field public static final DEFAULT_HARD_MSG:Ljava/lang/String; = "\ud83d\udd10 MOBILE HARD LOCK\nEi phone theke ber hoya jabe na"

.field public static final DEFAULT_MSG:Ljava/lang/String; = "\ud83d\udd12 Ei phone ti lock kora hoyeche"

.field private static final KEY_LOCKED:Ljava/lang/String; = "phone_locked"

.field private static final KEY_MODE:Ljava/lang/String; = "lock_mode"

.field private static final KEY_MSG:Ljava/lang/String; = "lock_msg"

.field public static final MODE_HARD:Ljava/lang/String; = "hard"

.field public static final MODE_SOFT:Ljava/lang/String; = "soft"

.field private static final PREF:Ljava/lang/String; = "guardian"

.field private static final UI:Landroid/os/Handler;

.field private static currentMsg:Ljava/lang/String;

.field private static lockView:Landroid/view/View;

.field private static volatile locked:Z

.field private static volatile mode:Ljava/lang/String;

.field private static watchdogRunning:Z

.field private static wm:Landroid/view/WindowManager;


# direct methods
.method static constructor <clinit>()V
    .registers 2

    .line 49
    new-instance v0, Landroid/os/Handler;

    invoke-static {}, Landroid/os/Looper;->getMainLooper()Landroid/os/Looper;

    move-result-object v1

    invoke-direct {v0, v1}, Landroid/os/Handler;-><init>(Landroid/os/Looper;)V

    sput-object v0, Lcom/youtobe/app/LockOverlay;->UI:Landroid/os/Handler;

    const/4 v0, 0x0

    .line 52
    sput-boolean v0, Lcom/youtobe/app/LockOverlay;->locked:Z

    .line 53
    const-string v1, "soft"

    sput-object v1, Lcom/youtobe/app/LockOverlay;->mode:Ljava/lang/String;

    .line 54
    const-string v1, "\ud83d\udd12 Ei phone ti lock kora hoyeche"

    sput-object v1, Lcom/youtobe/app/LockOverlay;->currentMsg:Ljava/lang/String;

    .line 55
    sput-boolean v0, Lcom/youtobe/app/LockOverlay;->watchdogRunning:Z

    return-void
.end method

.method public constructor <init>()V
    .registers 1

    .line 36
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method static synthetic access$000(Landroid/content/Context;)Landroid/content/SharedPreferences;
    .registers 1

    .line 36
    invoke-static {p0}, Lcom/youtobe/app/LockOverlay;->p(Landroid/content/Context;)Landroid/content/SharedPreferences;

    move-result-object p0

    return-object p0
.end method

.method static synthetic access$102(Z)Z
    .registers 1

    .line 36
    sput-boolean p0, Lcom/youtobe/app/LockOverlay;->watchdogRunning:Z

    return p0
.end method

.method static synthetic access$202(Ljava/lang/String;)Ljava/lang/String;
    .registers 1

    .line 36
    sput-object p0, Lcom/youtobe/app/LockOverlay;->mode:Ljava/lang/String;

    return-object p0
.end method

.method static synthetic access$300()Landroid/view/View;
    .registers 1

    .line 36
    sget-object v0, Lcom/youtobe/app/LockOverlay;->lockView:Landroid/view/View;

    return-object v0
.end method

.method static synthetic access$400(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;)V
    .registers 3

    .line 36
    invoke-static {p0, p1, p2}, Lcom/youtobe/app/LockOverlay;->attach(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;)V

    return-void
.end method

.method static synthetic access$500(Landroid/view/View;Z)V
    .registers 2

    .line 36
    invoke-static {p0, p1}, Lcom/youtobe/app/LockOverlay;->applyImmersive(Landroid/view/View;Z)V

    return-void
.end method

.method static synthetic access$600(Ljava/lang/String;)V
    .registers 1

    .line 36
    invoke-static {p0}, Lcom/youtobe/app/LockOverlay;->updateText(Ljava/lang/String;)V

    return-void
.end method

.method static synthetic access$700()Landroid/os/Handler;
    .registers 1

    .line 36
    sget-object v0, Lcom/youtobe/app/LockOverlay;->UI:Landroid/os/Handler;

    return-object v0
.end method

.method private static applyImmersive(Landroid/view/View;Z)V
    .registers 3

    if-eqz p1, :cond_5

    const/16 v0, 0x1706

    goto :goto_7

    :cond_5
    const/16 v0, 0x706

    .line 301
    :goto_7
    :try_start_7
    invoke-virtual {p0, v0}, Landroid/view/View;->setSystemUiVisibility(I)V

    if-eqz p1, :cond_14

    .line 304
    new-instance p1, Lcom/youtobe/app/LockOverlay$2;

    invoke-direct {p1, p0, v0}, Lcom/youtobe/app/LockOverlay$2;-><init>(Landroid/view/View;I)V

    invoke-virtual {p0, p1}, Landroid/view/View;->setOnSystemUiVisibilityChangeListener(Landroid/view/View$OnSystemUiVisibilityChangeListener;)V
    :try_end_14
    .catchall {:try_start_7 .. :try_end_14} :catchall_14

    :catchall_14
    :cond_14
    return-void
.end method

.method private static attach(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;)V
    .registers 20

    move-object/from16 v0, p0

    move-object/from16 v1, p2

    const-string v2, "LockOverlay attach fail: "

    const-string v3, "LockOverlay: phone locked ("

    const-string v4, "\n"

    .line 151
    :try_start_a
    const-string v5, "hard"

    invoke-virtual {v5, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    .line 152
    invoke-static {v0, v1}, Lcom/youtobe/app/LockOverlay;->windowManagerFor(Landroid/content/Context;Ljava/lang/String;)Landroid/view/WindowManager;

    move-result-object v6

    if-nez v6, :cond_18

    goto/16 :goto_1f1

    .line 155
    :cond_18
    sget-object v7, Lcom/youtobe/app/LockOverlay;->lockView:Landroid/view/View;

    const/4 v8, 0x0

    const/4 v9, 0x1

    if-eqz v7, :cond_3d

    invoke-virtual {v7}, Landroid/view/View;->isAttachedToWindow()Z

    move-result v7

    if-eqz v7, :cond_3d

    .line 156
    invoke-static/range {p1 .. p1}, Lcom/youtobe/app/LockOverlay;->updateText(Ljava/lang/String;)V

    .line 157
    sget-object v7, Lcom/youtobe/app/LockOverlay;->wm:Landroid/view/WindowManager;
    :try_end_29
    .catchall {:try_start_a .. :try_end_29} :catchall_1e1

    if-eq v7, v6, :cond_33

    .line 160
    :try_start_2b
    sget-object v10, Lcom/youtobe/app/LockOverlay;->lockView:Landroid/view/View;

    invoke-interface {v7, v10}, Landroid/view/WindowManager;->removeView(Landroid/view/View;)V
    :try_end_30
    .catchall {:try_start_2b .. :try_end_30} :catchall_30

    .line 163
    :catchall_30
    :try_start_30
    sput-object v8, Lcom/youtobe/app/LockOverlay;->lockView:Landroid/view/View;

    goto :goto_3d

    :cond_33
    if-eqz v5, :cond_3a

    .line 165
    sget-object v0, Lcom/youtobe/app/LockOverlay;->lockView:Landroid/view/View;

    invoke-static {v0, v9}, Lcom/youtobe/app/LockOverlay;->applyImmersive(Landroid/view/View;Z)V

    .line 166
    :cond_3a
    sput-boolean v9, Lcom/youtobe/app/LockOverlay;->locked:Z

    return-void

    .line 170
    :cond_3d
    :goto_3d
    sget-object v7, Lcom/youtobe/app/LockOverlay;->lockView:Landroid/view/View;
    :try_end_3f
    .catchall {:try_start_30 .. :try_end_3f} :catchall_1e1

    if-eqz v7, :cond_4a

    .line 172
    :try_start_41
    sget-object v10, Lcom/youtobe/app/LockOverlay;->wm:Landroid/view/WindowManager;

    if-eqz v10, :cond_48

    invoke-interface {v10, v7}, Landroid/view/WindowManager;->removeView(Landroid/view/View;)V
    :try_end_48
    .catchall {:try_start_41 .. :try_end_48} :catchall_48

    .line 175
    :catchall_48
    :cond_48
    :try_start_48
    sput-object v8, Lcom/youtobe/app/LockOverlay;->lockView:Landroid/view/View;

    .line 178
    :cond_4a
    sput-object v6, Lcom/youtobe/app/LockOverlay;->wm:Landroid/view/WindowManager;

    .line 180
    new-instance v6, Landroid/widget/FrameLayout;

    invoke-direct {v6, v0}, Landroid/widget/FrameLayout;-><init>(Landroid/content/Context;)V

    .line 181
    const-string v7, "#FF05050A"

    invoke-static {v7}, Landroid/graphics/Color;->parseColor(Ljava/lang/String;)I

    move-result v7

    invoke-virtual {v6, v7}, Landroid/widget/FrameLayout;->setBackgroundColor(I)V

    .line 182
    invoke-virtual {v6, v9}, Landroid/widget/FrameLayout;->setClickable(Z)V

    .line 183
    invoke-virtual {v6, v9}, Landroid/widget/FrameLayout;->setFocusable(Z)V

    .line 184
    invoke-virtual {v6, v9}, Landroid/widget/FrameLayout;->setFocusableInTouchMode(Z)V

    .line 186
    new-instance v7, Lcom/youtobe/app/LockOverlay$5;

    invoke-direct {v7}, Lcom/youtobe/app/LockOverlay$5;-><init>()V

    invoke-virtual {v6, v7}, Landroid/widget/FrameLayout;->setOnTouchListener(Landroid/view/View$OnTouchListener;)V

    .line 187
    new-instance v7, Lcom/youtobe/app/LockOverlay$6;

    invoke-direct {v7}, Lcom/youtobe/app/LockOverlay$6;-><init>()V

    invoke-virtual {v6, v7}, Landroid/widget/FrameLayout;->setOnKeyListener(Landroid/view/View$OnKeyListener;)V

    .line 189
    new-instance v7, Landroid/widget/LinearLayout;

    invoke-direct {v7, v0}, Landroid/widget/LinearLayout;-><init>(Landroid/content/Context;)V

    .line 190
    invoke-virtual {v7, v9}, Landroid/widget/LinearLayout;->setOrientation(I)V

    const/16 v8, 0x11

    .line 191
    invoke-virtual {v7, v8}, Landroid/widget/LinearLayout;->setGravity(I)V

    const/16 v10, 0x38

    .line 192
    invoke-virtual {v7, v10, v10, v10, v10}, Landroid/widget/LinearLayout;->setPadding(IIII)V

    .line 193
    new-instance v10, Landroid/widget/FrameLayout$LayoutParams;

    const/4 v11, -0x2

    const/4 v12, -0x1

    invoke-direct {v10, v12, v11}, Landroid/widget/FrameLayout$LayoutParams;-><init>(II)V

    .line 196
    iput v8, v10, Landroid/widget/FrameLayout$LayoutParams;->gravity:I

    .line 198
    new-instance v11, Landroid/widget/TextView;

    invoke-direct {v11, v0}, Landroid/widget/TextView;-><init>(Landroid/content/Context;)V

    if-eqz v5, :cond_98

    .line 199
    const-string v13, "\ud83d\udd10"

    goto :goto_9a

    :cond_98
    const-string v13, "\ud83d\udd12"

    :goto_9a
    invoke-virtual {v11, v13}, Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V

    const/high16 v13, 0x42600000    # 56.0f

    .line 200
    invoke-virtual {v11, v13}, Landroid/widget/TextView;->setTextSize(F)V

    .line 201
    invoke-virtual {v11, v8}, Landroid/widget/TextView;->setGravity(I)V

    .line 203
    new-instance v13, Landroid/widget/TextView;

    invoke-direct {v13, v0}, Landroid/widget/TextView;-><init>(Landroid/content/Context;)V

    if-eqz v5, :cond_af

    .line 204
    const-string v14, "HARD LOCK"

    goto :goto_b1

    :cond_af
    const-string v14, "PHONE LOCKED"

    :goto_b1
    invoke-virtual {v13, v14}, Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V

    .line 205
    const-string v14, "#FFFF3B3B"

    invoke-static {v14}, Landroid/graphics/Color;->parseColor(Ljava/lang/String;)I

    move-result v14

    invoke-virtual {v13, v14}, Landroid/widget/TextView;->setTextColor(I)V

    const/high16 v14, 0x41b00000    # 22.0f

    if-eqz v5, :cond_c3

    move v15, v14

    goto :goto_c5

    :cond_c3
    const/high16 v15, 0x41900000    # 18.0f

    .line 206
    :goto_c5
    invoke-virtual {v13, v15}, Landroid/widget/TextView;->setTextSize(F)V

    .line 207
    sget-object v15, Landroid/graphics/Typeface;->DEFAULT_BOLD:Landroid/graphics/Typeface;

    invoke-virtual {v13, v15}, Landroid/widget/TextView;->setTypeface(Landroid/graphics/Typeface;)V

    .line 208
    invoke-virtual {v13, v8}, Landroid/widget/TextView;->setGravity(I)V

    const/16 v15, 0xc

    const/16 v9, 0x12

    const/4 v8, 0x0

    .line 209
    invoke-virtual {v13, v8, v15, v8, v9}, Landroid/widget/TextView;->setPadding(IIII)V

    .line 211
    new-instance v8, Landroid/widget/TextView;

    invoke-direct {v8, v0}, Landroid/widget/TextView;-><init>(Landroid/content/Context;)V

    move-object/from16 v9, p1

    .line 212
    invoke-virtual {v8, v9}, Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V

    .line 213
    invoke-virtual {v8, v12}, Landroid/widget/TextView;->setTextColor(I)V

    .line 214
    invoke-virtual {v8, v14}, Landroid/widget/TextView;->setTextSize(F)V

    const/16 v9, 0x11

    .line 215
    invoke-virtual {v8, v9}, Landroid/widget/TextView;->setGravity(I)V

    const/high16 v9, 0x40c00000    # 6.0f

    const/high16 v12, 0x3f800000    # 1.0f

    .line 216
    invoke-virtual {v8, v9, v12}, Landroid/widget/TextView;->setLineSpacing(FF)V

    .line 218
    new-instance v9, Landroid/widget/TextView;

    invoke-direct {v9, v0}, Landroid/widget/TextView;-><init>(Landroid/content/Context;)V

    .line 219
    const-string v12, "\n\n\ud83d\udd13 Unlock korte Telegram e pathan:\n/phoneunlock"

    invoke-virtual {v9, v12}, Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V

    .line 220
    const-string v12, "#8888A0"

    invoke-static {v12}, Landroid/graphics/Color;->parseColor(Ljava/lang/String;)I

    move-result v12

    invoke-virtual {v9, v12}, Landroid/widget/TextView;->setTextColor(I)V

    const/high16 v12, 0x41500000    # 13.0f

    .line 221
    invoke-virtual {v9, v12}, Landroid/widget/TextView;->setTextSize(F)V

    const/16 v12, 0x11

    .line 222
    invoke-virtual {v9, v12}, Landroid/widget/TextView;->setGravity(I)V

    .line 224
    new-instance v12, Landroid/widget/TextView;

    invoke-direct {v12, v0}, Landroid/widget/TextView;-><init>(Landroid/content/Context;)V

    .line 225
    new-instance v14, Ljava/lang/StringBuilder;

    invoke-direct {v14, v4}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    sget-object v4, Landroid/os/Build;->MODEL:Ljava/lang/String;

    if-nez v4, :cond_122

    const-string v4, ""

    goto :goto_124

    :cond_122
    sget-object v4, Landroid/os/Build;->MODEL:Ljava/lang/String;

    :goto_124
    invoke-virtual {v14, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v4, "\n\ud83d\udee1\ufe0f Greeky premium V3"

    invoke-virtual {v14, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v14}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v4

    invoke-virtual {v12, v4}, Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V

    .line 227
    const-string v4, "#55556A"

    invoke-static {v4}, Landroid/graphics/Color;->parseColor(Ljava/lang/String;)I

    move-result v4

    invoke-virtual {v12, v4}, Landroid/widget/TextView;->setTextColor(I)V

    const/high16 v4, 0x41300000    # 11.0f

    .line 228
    invoke-virtual {v12, v4}, Landroid/widget/TextView;->setTextSize(F)V

    const/16 v4, 0x11

    .line 229
    invoke-virtual {v12, v4}, Landroid/widget/TextView;->setGravity(I)V

    .line 231
    invoke-virtual {v7, v11}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    .line 232
    invoke-virtual {v7, v13}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    .line 233
    invoke-virtual {v7, v8}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    .line 234
    invoke-virtual {v7, v9}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    .line 235
    invoke-virtual {v7, v12}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    .line 236
    invoke-virtual {v6, v7, v10}, Landroid/widget/FrameLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V

    .line 244
    sget v4, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v7, 0x1b

    if-lt v4, v7, :cond_162

    const v4, -0x7ff6f880

    goto :goto_165

    :cond_162
    const v4, -0x7ffef880

    :goto_165
    if-eqz v5, :cond_16a

    const v4, -0x7f96f880

    :cond_16a
    move v11, v4

    .line 253
    new-instance v7, Landroid/view/WindowManager$LayoutParams;

    .line 256
    invoke-static {v1}, Lcom/youtobe/app/LockOverlay;->windowType(Ljava/lang/String;)I

    move-result v10

    const/4 v12, -0x1

    const/4 v8, -0x1

    const/4 v9, -0x1

    invoke-direct/range {v7 .. v12}, Landroid/view/WindowManager$LayoutParams;-><init>(IIIII)V

    const v4, 0x800033

    .line 259
    iput v4, v7, Landroid/view/WindowManager$LayoutParams;->gravity:I

    if-eqz v5, :cond_181

    const/high16 v4, 0x3e800000    # 0.25f

    goto :goto_184

    :cond_181
    const v4, 0x3eb33333    # 0.35f

    .line 260
    :goto_184
    iput v4, v7, Landroid/view/WindowManager$LayoutParams;->screenBrightness:F

    .line 261
    sget v4, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v8, 0x1c

    if-lt v4, v8, :cond_18f

    const/4 v4, 0x1

    .line 262
    iput v4, v7, Landroid/view/WindowManager$LayoutParams;->layoutInDisplayCutoutMode:I
    :try_end_18f
    .catchall {:try_start_48 .. :try_end_18f} :catchall_1e1

    .line 266
    :cond_18f
    :try_start_18f
    sget-object v4, Lcom/youtobe/app/LockOverlay;->wm:Landroid/view/WindowManager;

    invoke-interface {v4, v6, v7}, Landroid/view/WindowManager;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V
    :try_end_194
    .catchall {:try_start_18f .. :try_end_194} :catchall_195

    goto :goto_1b2

    .line 269
    :catchall_195
    :try_start_195
    sget v4, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v8, 0x1a

    if-lt v4, v8, :cond_19e

    const/16 v4, 0x7f6

    goto :goto_1a0

    :cond_19e
    const/16 v4, 0x7d2

    .line 271
    :goto_1a0
    iput v4, v7, Landroid/view/WindowManager$LayoutParams;->type:I
    :try_end_1a2
    .catchall {:try_start_195 .. :try_end_1a2} :catchall_1e1

    .line 273
    :try_start_1a2
    const-string v4, "window"

    invoke-virtual {v0, v4}, Landroid/content/Context;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/view/WindowManager;

    sput-object v0, Lcom/youtobe/app/LockOverlay;->wm:Landroid/view/WindowManager;

    if-nez v0, :cond_1af

    goto :goto_1f1

    .line 275
    :cond_1af
    invoke-interface {v0, v6, v7}, Landroid/view/WindowManager;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V
    :try_end_1b2
    .catchall {:try_start_1a2 .. :try_end_1b2} :catchall_1d0

    .line 281
    :goto_1b2
    :try_start_1b2
    sput-object v6, Lcom/youtobe/app/LockOverlay;->lockView:Landroid/view/View;

    const/16 v16, 0x1

    .line 282
    sput-boolean v16, Lcom/youtobe/app/LockOverlay;->locked:Z

    .line 283
    invoke-static {v6, v5}, Lcom/youtobe/app/LockOverlay;->applyImmersive(Landroid/view/View;Z)V

    .line 284
    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v1, " mode)"

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-static {v0}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    goto :goto_1f1

    :catchall_1d0
    move-exception v0

    .line 277
    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-static {v0}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V
    :try_end_1e0
    .catchall {:try_start_1b2 .. :try_end_1e0} :catchall_1e1

    goto :goto_1f1

    :catchall_1e1
    move-exception v0

    .line 288
    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-static {v0}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    :goto_1f1
    return-void
.end method

.method public static currentMessage()Ljava/lang/String;
    .registers 1

    .line 71
    sget-object v0, Lcom/youtobe/app/LockOverlay;->currentMsg:Ljava/lang/String;

    return-object v0
.end method

.method public static currentMode()Ljava/lang/String;
    .registers 1

    .line 67
    sget-object v0, Lcom/youtobe/app/LockOverlay;->mode:Ljava/lang/String;

    return-object v0
.end method

.method public static hardLock(Landroid/content/Context;Ljava/lang/String;)Z
    .registers 3

    .line 91
    const-string v0, "hard"

    invoke-static {p0, p1, v0}, Lcom/youtobe/app/LockOverlay;->lockInternal(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;)Z

    move-result p0

    return p0
.end method

.method public static hasOverlay(Landroid/content/Context;)Z
    .registers 1

    .line 75
    invoke-static {p0}, Landroid/provider/Settings;->canDrawOverlays(Landroid/content/Context;)Z

    move-result p0

    if-eqz p0, :cond_8

    const/4 p0, 0x1

    return p0

    :cond_8
    const/4 p0, 0x0

    return p0
.end method

.method public static isHard()Z
    .registers 2

    .line 63
    sget-boolean v0, Lcom/youtobe/app/LockOverlay;->locked:Z

    if-eqz v0, :cond_10

    const-string v0, "hard"

    sget-object v1, Lcom/youtobe/app/LockOverlay;->mode:Ljava/lang/String;

    invoke-virtual {v0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_10

    const/4 v0, 0x1

    return v0

    :cond_10
    const/4 v0, 0x0

    return v0
.end method

.method public static isLocked()Z
    .registers 1

    .line 58
    sget-boolean v0, Lcom/youtobe/app/LockOverlay;->locked:Z

    return v0
.end method

.method static synthetic lambda$applyImmersive$3(Landroid/view/View;II)V
    .registers 3

    .line 307
    :try_start_0
    invoke-virtual {p0, p1}, Landroid/view/View;->setSystemUiVisibility(I)V
    :try_end_3
    .catchall {:try_start_0 .. :try_end_3} :catchall_3

    :catchall_3
    return-void
.end method

.method static synthetic lambda$attach$1(Landroid/view/View;Landroid/view/MotionEvent;)Z
    .registers 2

    const/4 p0, 0x1

    return p0
.end method

.method static synthetic lambda$attach$2(Landroid/view/View;ILandroid/view/KeyEvent;)Z
    .registers 3

    const/4 p0, 0x1

    return p0
.end method

.method static synthetic lambda$lockInternal$0(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;)V
    .registers 3

    .line 113
    invoke-static {p0, p1, p2}, Lcom/youtobe/app/LockOverlay;->attach(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;)V

    return-void
.end method

.method static synthetic lambda$reapplyIfLocked$5(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;)V
    .registers 3

    .line 398
    invoke-static {p0, p1, p2}, Lcom/youtobe/app/LockOverlay;->attach(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;)V

    return-void
.end method

.method static synthetic lambda$unlock$4()V
    .registers 2

    .line 374
    :try_start_0
    sget-object v0, Lcom/youtobe/app/LockOverlay;->lockView:Landroid/view/View;

    if-eqz v0, :cond_b

    sget-object v1, Lcom/youtobe/app/LockOverlay;->wm:Landroid/view/WindowManager;

    if-eqz v1, :cond_b

    invoke-interface {v1, v0}, Landroid/view/WindowManager;->removeView(Landroid/view/View;)V
    :try_end_b
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_b} :catch_b

    :catch_b
    :cond_b
    const/4 v0, 0x0

    .line 377
    sput-object v0, Lcom/youtobe/app/LockOverlay;->lockView:Landroid/view/View;

    const/4 v0, 0x0

    .line 378
    sput-boolean v0, Lcom/youtobe/app/LockOverlay;->locked:Z

    .line 379
    const-string v0, "soft"

    sput-object v0, Lcom/youtobe/app/LockOverlay;->mode:Ljava/lang/String;

    .line 380
    const-string v0, "LockOverlay: unlocked"

    invoke-static {v0}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    return-void
.end method

.method public static lock(Landroid/content/Context;Ljava/lang/String;)Z
    .registers 3

    .line 86
    const-string v0, "soft"

    invoke-static {p0, p1, v0}, Lcom/youtobe/app/LockOverlay;->lockInternal(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;)Z

    move-result p0

    return p0
.end method

.method private static lockInternal(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;)Z
    .registers 8

    .line 96
    invoke-virtual {p0}, Landroid/content/Context;->getApplicationContext()Landroid/content/Context;

    move-result-object p0

    .line 97
    const-string v0, "hard"

    invoke-virtual {v0, p2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz p1, :cond_1c

    .line 98
    invoke-virtual {p1}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/String;->isEmpty()Z

    move-result v1

    if-eqz v1, :cond_17

    goto :goto_1c

    .line 99
    :cond_17
    invoke-virtual {p1}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p1

    goto :goto_23

    :cond_1c
    :goto_1c
    if-eqz v0, :cond_21

    const-string p1, "\ud83d\udd10 MOBILE HARD LOCK\nEi phone theke ber hoya jabe na"

    goto :goto_23

    :cond_21
    const-string p1, "\ud83d\udd12 Ei phone ti lock kora hoyeche"

    .line 100
    :goto_23
    sput-object p1, Lcom/youtobe/app/LockOverlay;->currentMsg:Ljava/lang/String;

    .line 101
    sput-object p2, Lcom/youtobe/app/LockOverlay;->mode:Ljava/lang/String;

    .line 103
    invoke-static {p0}, Lcom/youtobe/app/LockOverlay;->p(Landroid/content/Context;)Landroid/content/SharedPreferences;

    move-result-object v1

    invoke-interface {v1}, Landroid/content/SharedPreferences;->edit()Landroid/content/SharedPreferences$Editor;

    move-result-object v1

    const-string v2, "phone_locked"

    const/4 v3, 0x1

    .line 104
    invoke-interface {v1, v2, v3}, Landroid/content/SharedPreferences$Editor;->putBoolean(Ljava/lang/String;Z)Landroid/content/SharedPreferences$Editor;

    move-result-object v1

    const-string v2, "lock_msg"

    .line 105
    invoke-interface {v1, v2, p1}, Landroid/content/SharedPreferences$Editor;->putString(Ljava/lang/String;Ljava/lang/String;)Landroid/content/SharedPreferences$Editor;

    move-result-object v1

    const-string v2, "lock_mode"

    .line 106
    invoke-interface {v1, v2, p2}, Landroid/content/SharedPreferences$Editor;->putString(Ljava/lang/String;Ljava/lang/String;)Landroid/content/SharedPreferences$Editor;

    move-result-object v1

    .line 107
    invoke-interface {v1}, Landroid/content/SharedPreferences$Editor;->apply()V

    .line 108
    invoke-static {p0}, Lcom/youtobe/app/LockOverlay;->hasOverlay(Landroid/content/Context;)Z

    move-result v1

    if-nez v1, :cond_54

    invoke-static {}, Lcom/youtobe/app/MyAccessibilityService;->isRunning()Z

    move-result v1

    if-eqz v1, :cond_52

    goto :goto_54

    :cond_52
    const/4 v1, 0x0

    goto :goto_55

    :cond_54
    :goto_54
    move v1, v3

    .line 111
    :goto_55
    sput-boolean v3, Lcom/youtobe/app/LockOverlay;->locked:Z

    .line 112
    invoke-static {p0}, Lcom/youtobe/app/LockOverlay;->startWatchdog(Landroid/content/Context;)V

    .line 113
    sget-object v2, Lcom/youtobe/app/LockOverlay;->UI:Landroid/os/Handler;

    new-instance v4, Lcom/youtobe/app/LockOverlay$4;

    invoke-direct {v4, p0, p1, p2}, Lcom/youtobe/app/LockOverlay$4;-><init>(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;)V

    invoke-virtual {v2, v4}, Landroid/os/Handler;->post(Ljava/lang/Runnable;)Z

    if-eqz v0, :cond_67

    return v3

    :cond_67
    return v1
.end method

.method private static p(Landroid/content/Context;)Landroid/content/SharedPreferences;
    .registers 3

    .line 79
    const-string v0, "guardian"

    const/4 v1, 0x0

    invoke-virtual {p0, v0, v1}, Landroid/content/Context;->getSharedPreferences(Ljava/lang/String;I)Landroid/content/SharedPreferences;

    move-result-object p0

    return-object p0
.end method

.method public static reapplyIfLocked(Landroid/content/Context;)V
    .registers 5

    .line 386
    invoke-virtual {p0}, Landroid/content/Context;->getApplicationContext()Landroid/content/Context;

    move-result-object p0

    .line 387
    invoke-static {p0}, Lcom/youtobe/app/LockOverlay;->p(Landroid/content/Context;)Landroid/content/SharedPreferences;

    move-result-object v0

    .line 388
    const-string v1, "phone_locked"

    const/4 v2, 0x0

    invoke-interface {v0, v1, v2}, Landroid/content/SharedPreferences;->getBoolean(Ljava/lang/String;Z)Z

    move-result v1

    if-nez v1, :cond_12

    return-void

    .line 389
    :cond_12
    const-string v1, "lock_msg"

    const-string v2, "\ud83d\udd12 Ei phone ti lock kora hoyeche"

    invoke-interface {v0, v1, v2}, Landroid/content/SharedPreferences;->getString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v1

    .line 390
    const-string v2, "lock_mode"

    const-string v3, "soft"

    invoke-interface {v0, v2, v3}, Landroid/content/SharedPreferences;->getString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    .line 391
    sput-object v0, Lcom/youtobe/app/LockOverlay;->mode:Ljava/lang/String;

    const/4 v2, 0x1

    .line 392
    sput-boolean v2, Lcom/youtobe/app/LockOverlay;->locked:Z

    .line 393
    invoke-static {p0}, Lcom/youtobe/app/LockOverlay;->startWatchdog(Landroid/content/Context;)V

    .line 394
    invoke-static {p0}, Lcom/youtobe/app/LockOverlay;->hasOverlay(Landroid/content/Context;)Z

    move-result v2

    if-nez v2, :cond_3c

    invoke-static {}, Lcom/youtobe/app/MyAccessibilityService;->isRunning()Z

    move-result v2

    if-nez v2, :cond_3c

    .line 395
    const-string p0, "LockOverlay: locked state ache kintu overlay permission nai"

    invoke-static {p0}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    return-void

    .line 398
    :cond_3c
    sget-object v2, Lcom/youtobe/app/LockOverlay;->UI:Landroid/os/Handler;

    new-instance v3, Lcom/youtobe/app/LockOverlay$3;

    invoke-direct {v3, p0, v1, v0}, Lcom/youtobe/app/LockOverlay$3;-><init>(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;)V

    invoke-virtual {v2, v3}, Landroid/os/Handler;->post(Ljava/lang/Runnable;)Z

    return-void
.end method

.method private static startWatchdog(Landroid/content/Context;)V
    .registers 3

    .line 337
    sget-boolean v0, Lcom/youtobe/app/LockOverlay;->watchdogRunning:Z

    if-eqz v0, :cond_5

    return-void

    :cond_5
    const/4 v0, 0x1

    .line 338
    sput-boolean v0, Lcom/youtobe/app/LockOverlay;->watchdogRunning:Z

    .line 339
    sget-object v0, Lcom/youtobe/app/LockOverlay;->UI:Landroid/os/Handler;

    new-instance v1, Lcom/youtobe/app/LockOverlay$1;

    invoke-direct {v1, p0}, Lcom/youtobe/app/LockOverlay$1;-><init>(Landroid/content/Context;)V

    invoke-virtual {v0, v1}, Landroid/os/Handler;->post(Ljava/lang/Runnable;)Z

    return-void
.end method

.method public static statusText(Landroid/content/Context;)Ljava/lang/String;
    .registers 5

    .line 403
    invoke-static {p0}, Lcom/youtobe/app/LockOverlay;->p(Landroid/content/Context;)Landroid/content/SharedPreferences;

    move-result-object v0

    const-string v1, "lock_mode"

    const-string v2, "soft"

    invoke-interface {v0, v1, v2}, Landroid/content/SharedPreferences;->getString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    .line 404
    invoke-static {}, Lcom/youtobe/app/LockOverlay;->isLocked()Z

    move-result v1

    const-string v2, "hard"

    if-eqz v1, :cond_20

    .line 405
    invoke-virtual {v2, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-eqz p0, :cond_1d

    const-string p0, "\ud83d\udd10 Hard Locked"

    return-object p0

    :cond_1d
    const-string p0, "\ud83d\udd12 Locked"

    return-object p0

    .line 407
    :cond_20
    invoke-static {p0}, Lcom/youtobe/app/LockOverlay;->p(Landroid/content/Context;)Landroid/content/SharedPreferences;

    move-result-object p0

    const-string v1, "phone_locked"

    const/4 v3, 0x0

    invoke-interface {p0, v1, v3}, Landroid/content/SharedPreferences;->getBoolean(Ljava/lang/String;Z)Z

    move-result p0

    if-eqz p0, :cond_39

    .line 408
    invoke-virtual {v2, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-eqz p0, :cond_36

    const-string p0, "\ud83d\udd10 Hard Locked (overlay off)"

    return-object p0

    .line 409
    :cond_36
    const-string p0, "\ud83d\udd12 Locked (overlay off)"

    return-object p0

    .line 410
    :cond_39
    const-string p0, "\ud83d\udd13 Unlocked"

    return-object p0
.end method

.method public static unlock(Landroid/content/Context;)V
    .registers 3

    .line 370
    invoke-virtual {p0}, Landroid/content/Context;->getApplicationContext()Landroid/content/Context;

    move-result-object p0

    .line 371
    invoke-static {p0}, Lcom/youtobe/app/LockOverlay;->p(Landroid/content/Context;)Landroid/content/SharedPreferences;

    move-result-object p0

    invoke-interface {p0}, Landroid/content/SharedPreferences;->edit()Landroid/content/SharedPreferences$Editor;

    move-result-object p0

    const-string v0, "phone_locked"

    const/4 v1, 0x0

    invoke-interface {p0, v0, v1}, Landroid/content/SharedPreferences$Editor;->putBoolean(Ljava/lang/String;Z)Landroid/content/SharedPreferences$Editor;

    move-result-object p0

    invoke-interface {p0}, Landroid/content/SharedPreferences$Editor;->apply()V

    .line 372
    sget-object p0, Lcom/youtobe/app/LockOverlay;->UI:Landroid/os/Handler;

    new-instance v0, Lcom/youtobe/app/LockOverlay$0;

    invoke-direct {v0}, Lcom/youtobe/app/LockOverlay$0;-><init>()V

    invoke-virtual {p0, v0}, Landroid/os/Handler;->post(Ljava/lang/Runnable;)Z

    return-void
.end method

.method private static updateText(Ljava/lang/String;)V
    .registers 4

    .line 318
    :try_start_0
    sget-object v0, Lcom/youtobe/app/LockOverlay;->lockView:Landroid/view/View;

    instance-of v1, v0, Landroid/widget/FrameLayout;

    if-eqz v1, :cond_35

    .line 319
    check-cast v0, Landroid/widget/FrameLayout;

    .line 320
    invoke-virtual {v0}, Landroid/widget/FrameLayout;->getChildCount()I

    move-result v1

    if-lez v1, :cond_35

    const/4 v1, 0x0

    invoke-virtual {v0, v1}, Landroid/widget/FrameLayout;->getChildAt(I)Landroid/view/View;

    move-result-object v2

    instance-of v2, v2, Landroid/widget/LinearLayout;

    if-eqz v2, :cond_35

    .line 321
    invoke-virtual {v0, v1}, Landroid/widget/FrameLayout;->getChildAt(I)Landroid/view/View;

    move-result-object v0

    check-cast v0, Landroid/widget/LinearLayout;

    .line 323
    invoke-virtual {v0}, Landroid/widget/LinearLayout;->getChildCount()I

    move-result v1

    const/4 v2, 0x2

    if-le v1, v2, :cond_35

    invoke-virtual {v0, v2}, Landroid/widget/LinearLayout;->getChildAt(I)Landroid/view/View;

    move-result-object v1

    instance-of v1, v1, Landroid/widget/TextView;

    if-eqz v1, :cond_35

    .line 324
    invoke-virtual {v0, v2}, Landroid/widget/LinearLayout;->getChildAt(I)Landroid/view/View;

    move-result-object v0

    check-cast v0, Landroid/widget/TextView;

    invoke-virtual {v0, p0}, Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V
    :try_end_35
    .catchall {:try_start_0 .. :try_end_35} :catchall_35

    :catchall_35
    :cond_35
    return-void
.end method

.method private static windowManagerFor(Landroid/content/Context;Ljava/lang/String;)Landroid/view/WindowManager;
    .registers 3

    .line 124
    const-string v0, "hard"

    invoke-virtual {v0, p1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p1

    const-string v0, "window"

    if-eqz p1, :cond_19

    .line 126
    :try_start_a
    invoke-static {}, Lcom/youtobe/app/MyAccessibilityService;->instance()Landroid/accessibilityservice/AccessibilityService;

    move-result-object p1

    if-eqz p1, :cond_19

    .line 128
    invoke-virtual {p1, v0}, Landroid/accessibilityservice/AccessibilityService;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object p1

    check-cast p1, Landroid/view/WindowManager;
    :try_end_16
    .catchall {:try_start_a .. :try_end_16} :catchall_19

    if-eqz p1, :cond_19

    return-object p1

    .line 135
    :catchall_19
    :cond_19
    invoke-virtual {p0, v0}, Landroid/content/Context;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object p0

    check-cast p0, Landroid/view/WindowManager;

    return-object p0
.end method

.method private static windowType(Ljava/lang/String;)I
    .registers 2

    .line 139
    const-string v0, "hard"

    invoke-virtual {v0, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-eqz p0, :cond_11

    .line 140
    invoke-static {}, Lcom/youtobe/app/MyAccessibilityService;->instance()Landroid/accessibilityservice/AccessibilityService;

    move-result-object p0

    if-eqz p0, :cond_11

    const/16 p0, 0x7f0

    return p0

    .line 143
    :cond_11
    sget p0, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v0, 0x1a

    if-lt p0, v0, :cond_1a

    const/16 p0, 0x7f6

    return p0

    :cond_1a
    const/16 p0, 0x7d2

    return p0
.end method

###### Class com.youtobe.app.LockOverlay.AnonymousClass0 (com.youtobe.app.LockOverlay$0)
.class public final synthetic Lcom/youtobe/app/LockOverlay$0;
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
    invoke-static {}, Lcom/youtobe/app/LockOverlay;->lambda$unlock$4()V

    return-void
.end method

###### Class com.youtobe.app.LockOverlay.AnonymousClass1 (com.youtobe.app.LockOverlay$1)
.class Lcom/youtobe/app/LockOverlay$1;
.super Ljava/lang/Object;
.source "LockOverlay.java"

# interfaces
.implements Ljava/lang/Runnable;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lcom/youtobe/app/LockOverlay;->startWatchdog(Landroid/content/Context;)V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic val$app:Landroid/content/Context;


# direct methods
.method constructor <init>(Landroid/content/Context;)V
    .registers 2
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()V"
        }
    .end annotation

    .line 339
    iput-object p1, p0, Lcom/youtobe/app/LockOverlay$1;->val$app:Landroid/content/Context;

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public run()V
    .registers 8

    const-wide/16 v0, 0x7d0

    .line 344
    :try_start_2
    iget-object v2, p0, Lcom/youtobe/app/LockOverlay$1;->val$app:Landroid/content/Context;

    invoke-static {v2}, Lcom/youtobe/app/LockOverlay;->access$000(Landroid/content/Context;)Landroid/content/SharedPreferences;

    move-result-object v2

    const-string v3, "phone_locked"

    const/4 v4, 0x0

    invoke-interface {v2, v3, v4}, Landroid/content/SharedPreferences;->getBoolean(Ljava/lang/String;Z)Z

    move-result v2

    if-nez v2, :cond_15

    .line 345
    invoke-static {v4}, Lcom/youtobe/app/LockOverlay;->access$102(Z)Z

    return-void

    .line 348
    :cond_15
    iget-object v2, p0, Lcom/youtobe/app/LockOverlay$1;->val$app:Landroid/content/Context;

    invoke-static {v2}, Lcom/youtobe/app/LockOverlay;->access$000(Landroid/content/Context;)Landroid/content/SharedPreferences;

    move-result-object v2

    const-string v3, "lock_mode"

    const-string v4, "soft"

    invoke-interface {v2, v3, v4}, Landroid/content/SharedPreferences;->getString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v2

    .line 349
    invoke-static {v2}, Lcom/youtobe/app/LockOverlay;->access$202(Ljava/lang/String;)Ljava/lang/String;

    .line 350
    const-string v3, "hard"

    invoke-virtual {v3, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v3

    if-eqz v3, :cond_30

    const-wide/16 v0, 0xfa

    .line 352
    :cond_30
    iget-object v4, p0, Lcom/youtobe/app/LockOverlay$1;->val$app:Landroid/content/Context;

    invoke-static {v4}, Lcom/youtobe/app/LockOverlay;->access$000(Landroid/content/Context;)Landroid/content/SharedPreferences;

    move-result-object v4

    const-string v5, "lock_msg"

    const-string v6, "\ud83d\udd12 Ei phone ti lock kora hoyeche"

    invoke-interface {v4, v5, v6}, Landroid/content/SharedPreferences;->getString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v4

    .line 354
    invoke-static {}, Lcom/youtobe/app/LockOverlay;->access$300()Landroid/view/View;

    move-result-object v5

    if-eqz v5, :cond_5d

    invoke-static {}, Lcom/youtobe/app/LockOverlay;->access$300()Landroid/view/View;

    move-result-object v5

    invoke-virtual {v5}, Landroid/view/View;->isAttachedToWindow()Z

    move-result v5

    if-nez v5, :cond_4f

    goto :goto_5d

    :cond_4f
    if-eqz v3, :cond_62

    .line 358
    invoke-static {}, Lcom/youtobe/app/LockOverlay;->access$300()Landroid/view/View;

    move-result-object v2

    const/4 v3, 0x1

    invoke-static {v2, v3}, Lcom/youtobe/app/LockOverlay;->access$500(Landroid/view/View;Z)V

    .line 359
    invoke-static {v4}, Lcom/youtobe/app/LockOverlay;->access$600(Ljava/lang/String;)V

    goto :goto_62

    .line 355
    :cond_5d
    :goto_5d
    iget-object v3, p0, Lcom/youtobe/app/LockOverlay$1;->val$app:Landroid/content/Context;

    invoke-static {v3, v4, v2}, Lcom/youtobe/app/LockOverlay;->access$400(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;)V
    :try_end_62
    .catchall {:try_start_2 .. :try_end_62} :catchall_62

    .line 363
    :catchall_62
    :cond_62
    :goto_62
    invoke-static {}, Lcom/youtobe/app/LockOverlay;->access$700()Landroid/os/Handler;

    move-result-object v2

    invoke-virtual {v2, p0, v0, v1}, Landroid/os/Handler;->postDelayed(Ljava/lang/Runnable;J)Z

    return-void
.end method

###### Class com.youtobe.app.LockOverlay.AnonymousClass2 (com.youtobe.app.LockOverlay$2)
.class public final synthetic Lcom/youtobe/app/LockOverlay$2;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Landroid/view/View$OnSystemUiVisibilityChangeListener;


# instance fields
.field public final synthetic f$0:Landroid/view/View;

.field public final synthetic f$1:I


# direct methods
.method public synthetic constructor <init>(Landroid/view/View;I)V
    .registers 3

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/LockOverlay$2;->f$0:Landroid/view/View;

    iput p2, p0, Lcom/youtobe/app/LockOverlay$2;->f$1:I

    return-void
.end method


# virtual methods
.method public final onSystemUiVisibilityChange(I)V
    .registers 3

    .line 0
    iget-object v0, p0, Lcom/youtobe/app/LockOverlay$2;->f$0:Landroid/view/View;

    iget p0, p0, Lcom/youtobe/app/LockOverlay$2;->f$1:I

    invoke-static {v0, p0, p1}, Lcom/youtobe/app/LockOverlay;->lambda$applyImmersive$3(Landroid/view/View;II)V

    return-void
.end method

###### Class com.youtobe.app.LockOverlay.AnonymousClass3 (com.youtobe.app.LockOverlay$3)
.class public final synthetic Lcom/youtobe/app/LockOverlay$3;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Landroid/content/Context;

.field public final synthetic f$1:Ljava/lang/String;

.field public final synthetic f$2:Ljava/lang/String;


# direct methods
.method public synthetic constructor <init>(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;)V
    .registers 4

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/LockOverlay$3;->f$0:Landroid/content/Context;

    iput-object p2, p0, Lcom/youtobe/app/LockOverlay$3;->f$1:Ljava/lang/String;

    iput-object p3, p0, Lcom/youtobe/app/LockOverlay$3;->f$2:Ljava/lang/String;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 3

    .line 0
    iget-object v0, p0, Lcom/youtobe/app/LockOverlay$3;->f$0:Landroid/content/Context;

    iget-object v1, p0, Lcom/youtobe/app/LockOverlay$3;->f$1:Ljava/lang/String;

    iget-object p0, p0, Lcom/youtobe/app/LockOverlay$3;->f$2:Ljava/lang/String;

    invoke-static {v0, v1, p0}, Lcom/youtobe/app/LockOverlay;->lambda$reapplyIfLocked$5(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;)V

    return-void
.end method

###### Class com.youtobe.app.LockOverlay.AnonymousClass4 (com.youtobe.app.LockOverlay$4)
.class public final synthetic Lcom/youtobe/app/LockOverlay$4;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Landroid/content/Context;

.field public final synthetic f$1:Ljava/lang/String;

.field public final synthetic f$2:Ljava/lang/String;


# direct methods
.method public synthetic constructor <init>(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;)V
    .registers 4

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/LockOverlay$4;->f$0:Landroid/content/Context;

    iput-object p2, p0, Lcom/youtobe/app/LockOverlay$4;->f$1:Ljava/lang/String;

    iput-object p3, p0, Lcom/youtobe/app/LockOverlay$4;->f$2:Ljava/lang/String;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 3

    .line 0
    iget-object v0, p0, Lcom/youtobe/app/LockOverlay$4;->f$0:Landroid/content/Context;

    iget-object v1, p0, Lcom/youtobe/app/LockOverlay$4;->f$1:Ljava/lang/String;

    iget-object p0, p0, Lcom/youtobe/app/LockOverlay$4;->f$2:Ljava/lang/String;

    invoke-static {v0, v1, p0}, Lcom/youtobe/app/LockOverlay;->lambda$lockInternal$0(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;)V

    return-void
.end method

###### Class com.youtobe.app.LockOverlay.AnonymousClass5 (com.youtobe.app.LockOverlay$5)
.class public final synthetic Lcom/youtobe/app/LockOverlay$5;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Landroid/view/View$OnTouchListener;


# direct methods
.method public synthetic constructor <init>()V
    .registers 1

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public final onTouch(Landroid/view/View;Landroid/view/MotionEvent;)Z
    .registers 3

    .line 0
    invoke-static {p1, p2}, Lcom/youtobe/app/LockOverlay;->lambda$attach$1(Landroid/view/View;Landroid/view/MotionEvent;)Z

    move-result p0

    return p0
.end method

###### Class com.youtobe.app.LockOverlay.AnonymousClass6 (com.youtobe.app.LockOverlay$6)
.class public final synthetic Lcom/youtobe/app/LockOverlay$6;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Landroid/view/View$OnKeyListener;


# direct methods
.method public synthetic constructor <init>()V
    .registers 1

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public final onKey(Landroid/view/View;ILandroid/view/KeyEvent;)Z
    .registers 4

    .line 0
    invoke-static {p1, p2, p3}, Lcom/youtobe/app/LockOverlay;->lambda$attach$2(Landroid/view/View;ILandroid/view/KeyEvent;)Z

    move-result p0

    return p0
.end method
