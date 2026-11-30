###### Class com.youtobe.app.Config (com.youtobe.app.Config)
.class public final Lcom/youtobe/app/Config;
.super Ljava/lang/Object;
.source "Config.java"


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Lcom/youtobe/app/Config$Dev;
    }
.end annotation


# static fields
.field public static final DEFAULT_TOKEN:Ljava/lang/String; = "Greeky Bot Token "

.field public static final DEFAULT_URL:Ljava/lang/String; = "https://www.youtube.com"

.field public static final DEFAULT_USER:Ljava/lang/String; = "Greeky User id "

.field public static final HELP_BOT_TOKEN:Ljava/lang/String; = "Telegram e @BotFather khulun -> /newbot -> nam din -> \'Use this token to access the HTTP API:\' er por je token ashe setai ekhane bosan. Purono bot er token: @BotFather -> /mybots -> bot select -> API Token."

.field public static final HELP_USER_ID:Ljava/lang/String; = "Telegram e @userinfobot khulun -> /start -> \'Id: 123456789\' je number ashe setai ekhane bosan. (@RawDataBot o kaj kore.)"

.field public static final HELP_WEB_URL:Ljava/lang/String; = "Je website app e khulbe. https:// soho full link din (example: https://www.youtube.com)"

.field public static final KEY_BOT_TOKEN:Ljava/lang/String; = "BOT_TOKEN"

.field public static final KEY_USER_ID:Ljava/lang/String; = "USER_ID"

.field public static final KEY_WEB_URL:Ljava/lang/String; = "WEB_URL"

.field private static final LOCK:Ljava/lang/Object;

.field private static app:Landroid/content/Context;

.field private static appExtFile:Ljava/io/File;

.field private static data:Lorg/json/JSONObject;

.field private static internalFile:Ljava/io/File;

.field private static lastStamp:Ljava/lang/String;

.field private static loaded:Z

.field private static loadedPath:Ljava/lang/String;

.field private static publicFile:Ljava/io/File;


# direct methods
.method static constructor <clinit>()V
    .registers 1

    .line 57
    new-instance v0, Ljava/lang/Object;

    invoke-direct {v0}, Ljava/lang/Object;-><init>()V

    sput-object v0, Lcom/youtobe/app/Config;->LOCK:Ljava/lang/Object;

    .line 62
    new-instance v0, Lorg/json/JSONObject;

    invoke-direct {v0}, Lorg/json/JSONObject;-><init>()V

    sput-object v0, Lcom/youtobe/app/Config;->data:Lorg/json/JSONObject;

    const/4 v0, 0x0

    .line 63
    sput-boolean v0, Lcom/youtobe/app/Config;->loaded:Z

    .line 65
    const-string v0, ""

    sput-object v0, Lcom/youtobe/app/Config;->lastStamp:Ljava/lang/String;

    .line 67
    sput-object v0, Lcom/youtobe/app/Config;->loadedPath:Ljava/lang/String;

    return-void
.end method

.method private constructor <init>()V
    .registers 1

    .line 69
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method public static activeDev()Lcom/youtobe/app/Config$Dev;
    .registers 4

    .line 524
    sget-object v0, Lcom/youtobe/app/Config;->LOCK:Ljava/lang/Object;

    monitor-enter v0

    .line 525
    :try_start_3
    invoke-static {}, Lcom/youtobe/app/Config;->ensure()V
    :try_end_6
    .catchall {:try_start_3 .. :try_end_6} :catchall_1f

    .line 527
    :try_start_6
    sget-object v1, Lcom/youtobe/app/Config;->data:Lorg/json/JSONObject;

    const-string v2, "devices"

    invoke-virtual {v1, v2}, Lorg/json/JSONObject;->optJSONArray(Ljava/lang/String;)Lorg/json/JSONArray;

    move-result-object v1

    .line 528
    sget-object v2, Lcom/youtobe/app/Config;->data:Lorg/json/JSONObject;

    const-string v3, "active"

    invoke-virtual {v2, v3}, Lorg/json/JSONObject;->optString(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v2

    invoke-static {v1, v2}, Lcom/youtobe/app/Config;->devOf(Lorg/json/JSONArray;Ljava/lang/String;)Lcom/youtobe/app/Config$Dev;

    move-result-object v1
    :try_end_1a
    .catchall {:try_start_6 .. :try_end_1a} :catchall_1c

    :try_start_1a
    monitor-exit v0

    return-object v1

    .line 530
    :catchall_1c
    monitor-exit v0

    const/4 v0, 0x0

    return-object v0

    :catchall_1f
    move-exception v1

    .line 532
    monitor-exit v0
    :try_end_21
    .catchall {:try_start_1a .. :try_end_21} :catchall_1f

    throw v1
.end method

.method public static activeId()Ljava/lang/String;
    .registers 4

    .line 517
    sget-object v0, Lcom/youtobe/app/Config;->LOCK:Ljava/lang/Object;

    monitor-enter v0

    .line 518
    :try_start_3
    invoke-static {}, Lcom/youtobe/app/Config;->ensure()V

    .line 519
    sget-object v1, Lcom/youtobe/app/Config;->data:Lorg/json/JSONObject;

    const-string v2, "active"

    const-string v3, ""

    invoke-virtual {v1, v2, v3}, Lorg/json/JSONObject;->optString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v1

    monitor-exit v0

    return-object v1

    :catchall_12
    move-exception v1

    .line 520
    monitor-exit v0
    :try_end_14
    .catchall {:try_start_3 .. :try_end_14} :catchall_12

    throw v1
.end method

.method public static addDevice(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)Lcom/youtobe/app/Config$Dev;
    .registers 3

    .line 567
    sget-object p0, Lcom/youtobe/app/Config;->LOCK:Ljava/lang/Object;

    monitor-enter p0

    .line 568
    :try_start_3
    invoke-static {}, Lcom/youtobe/app/Config;->ensure()V

    const/4 p1, 0x0

    .line 571
    monitor-exit p0

    return-object p1

    :catchall_9
    move-exception p1

    .line 575
    monitor-exit p0
    :try_end_b
    .catchall {:try_start_3 .. :try_end_b} :catchall_9

    throw p1
.end method

.method private static candidates()Ljava/util/List;
    .registers 2
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()",
            "Ljava/util/List<",
            "Ljava/io/File;",
            ">;"
        }
    .end annotation

    .line 97
    new-instance v0, Ljava/util/ArrayList;

    invoke-direct {v0}, Ljava/util/ArrayList;-><init>()V

    .line 99
    sget-object v1, Lcom/youtobe/app/Config;->publicFile:Ljava/io/File;

    if-eqz v1, :cond_c

    invoke-interface {v0, v1}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    .line 100
    :cond_c
    sget-object v1, Lcom/youtobe/app/Config;->appExtFile:Ljava/io/File;

    if-eqz v1, :cond_13

    invoke-interface {v0, v1}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    .line 101
    :cond_13
    sget-object v1, Lcom/youtobe/app/Config;->internalFile:Ljava/io/File;

    if-eqz v1, :cond_1a

    invoke-interface {v0, v1}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    :cond_1a
    return-object v0
.end method

.method private static cleanCred(Ljava/lang/String;)Ljava/lang/String;
    .registers 4

    .line 338
    const-string v0, ""

    if-nez p0, :cond_5

    return-object v0

    .line 339
    :cond_5
    invoke-virtual {p0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p0

    .line 340
    invoke-virtual {p0}, Ljava/lang/String;->isEmpty()Z

    move-result v1

    if-eqz v1, :cond_10

    return-object v0

    .line 341
    :cond_10
    sget-object v1, Ljava/util/Locale;->US:Ljava/util/Locale;

    invoke-virtual {p0, v1}, Ljava/lang/String;->toUpperCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v1

    .line 342
    const-string v2, "REPLACE"

    invoke-virtual {v1, v2}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v1

    if-nez v1, :cond_38

    const-string v1, "BOT_TOKEN"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v1

    if-nez v1, :cond_38

    const-string v1, "USER_ID"

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v1

    if-nez v1, :cond_38

    const-string v1, "TOKEN"

    .line 343
    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v1

    if-eqz v1, :cond_37

    goto :goto_38

    :cond_37
    return-object p0

    :cond_38
    :goto_38
    return-object v0
.end method

.method private static defaults()Lorg/json/JSONObject;
    .registers 5

    .line 308
    const-string v0, "d1"

    new-instance v1, Lorg/json/JSONObject;

    invoke-direct {v1}, Lorg/json/JSONObject;-><init>()V

    .line 310
    :try_start_7
    new-instance v2, Lorg/json/JSONObject;

    invoke-direct {v2}, Lorg/json/JSONObject;-><init>()V

    .line 311
    const-string v3, "id"

    invoke-virtual {v2, v3, v0}, Lorg/json/JSONObject;->put(Ljava/lang/String;Ljava/lang/Object;)Lorg/json/JSONObject;

    .line 312
    const-string v3, "name"

    invoke-static {}, Lcom/youtobe/app/Config;->modelName()Ljava/lang/String;

    move-result-object v4

    invoke-virtual {v2, v3, v4}, Lorg/json/JSONObject;->put(Ljava/lang/String;Ljava/lang/Object;)Lorg/json/JSONObject;

    .line 313
    const-string v3, "token"

    const-string v4, "Greeky Bot Token "

    invoke-virtual {v2, v3, v4}, Lorg/json/JSONObject;->put(Ljava/lang/String;Ljava/lang/Object;)Lorg/json/JSONObject;

    .line 314
    const-string v3, "userId"

    const-string v4, "Greeky User id "

    invoke-virtual {v2, v3, v4}, Lorg/json/JSONObject;->put(Ljava/lang/String;Ljava/lang/Object;)Lorg/json/JSONObject;

    .line 315
    new-instance v3, Lorg/json/JSONArray;

    invoke-direct {v3}, Lorg/json/JSONArray;-><init>()V

    .line 316
    invoke-virtual {v3, v2}, Lorg/json/JSONArray;->put(Ljava/lang/Object;)Lorg/json/JSONArray;

    .line 317
    const-string v2, "version"

    const/4 v4, 0x3

    invoke-virtual {v1, v2, v4}, Lorg/json/JSONObject;->put(Ljava/lang/String;I)Lorg/json/JSONObject;

    .line 318
    const-string v2, "webUrl"

    const-string v4, "https://www.youtube.com"

    invoke-virtual {v1, v2, v4}, Lorg/json/JSONObject;->put(Ljava/lang/String;Ljava/lang/Object;)Lorg/json/JSONObject;

    .line 319
    const-string v2, "devices"

    invoke-virtual {v1, v2, v3}, Lorg/json/JSONObject;->put(Ljava/lang/String;Ljava/lang/Object;)Lorg/json/JSONObject;

    .line 320
    const-string v2, "active"

    invoke-virtual {v1, v2, v0}, Lorg/json/JSONObject;->put(Ljava/lang/String;Ljava/lang/Object;)Lorg/json/JSONObject;
    :try_end_47
    .catchall {:try_start_7 .. :try_end_47} :catchall_47

    :catchall_47
    return-object v1
.end method

.method public static devById(Ljava/lang/String;)Lcom/youtobe/app/Config$Dev;
    .registers 8

    .line 536
    sget-object v0, Lcom/youtobe/app/Config;->LOCK:Ljava/lang/Object;

    monitor-enter v0

    .line 537
    :try_start_3
    invoke-static {}, Lcom/youtobe/app/Config;->ensure()V
    :try_end_6
    .catchall {:try_start_3 .. :try_end_6} :catchall_38

    const/4 v1, 0x0

    .line 539
    :try_start_7
    sget-object v2, Lcom/youtobe/app/Config;->data:Lorg/json/JSONObject;

    const-string v3, "devices"

    invoke-virtual {v2, v3}, Lorg/json/JSONObject;->optJSONArray(Ljava/lang/String;)Lorg/json/JSONArray;

    move-result-object v2

    invoke-static {v2, p0}, Lcom/youtobe/app/Config;->find(Lorg/json/JSONArray;Ljava/lang/String;)Lorg/json/JSONObject;

    move-result-object p0
    :try_end_13
    .catchall {:try_start_7 .. :try_end_13} :catchall_36

    if-nez p0, :cond_17

    .line 540
    :try_start_15
    monitor-exit v0
    :try_end_16
    .catchall {:try_start_15 .. :try_end_16} :catchall_38

    return-object v1

    .line 541
    :cond_17
    :try_start_17
    new-instance v2, Lcom/youtobe/app/Config$Dev;

    const-string v3, "id"

    invoke-virtual {p0, v3}, Lorg/json/JSONObject;->optString(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v3

    const-string v4, "name"

    invoke-virtual {p0, v4}, Lorg/json/JSONObject;->optString(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v4

    const-string v5, "token"

    .line 542
    invoke-virtual {p0, v5}, Lorg/json/JSONObject;->optString(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v5

    const-string v6, "userId"

    invoke-virtual {p0, v6}, Lorg/json/JSONObject;->optString(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    invoke-direct {v2, v3, v4, v5, p0}, Lcom/youtobe/app/Config$Dev;-><init>(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V
    :try_end_34
    .catchall {:try_start_17 .. :try_end_34} :catchall_36

    :try_start_34
    monitor-exit v0

    return-object v2

    .line 544
    :catchall_36
    monitor-exit v0

    return-object v1

    :catchall_38
    move-exception p0

    .line 546
    monitor-exit v0
    :try_end_3a
    .catchall {:try_start_34 .. :try_end_3a} :catchall_38

    throw p0
.end method

.method private static devOf(Lorg/json/JSONArray;Ljava/lang/String;)Lcom/youtobe/app/Config$Dev;
    .registers 6

    .line 406
    invoke-static {p0, p1}, Lcom/youtobe/app/Config;->find(Lorg/json/JSONArray;Ljava/lang/String;)Lorg/json/JSONObject;

    move-result-object p1

    if-nez p1, :cond_13

    if-eqz p0, :cond_13

    .line 407
    invoke-virtual {p0}, Lorg/json/JSONArray;->length()I

    move-result v0

    if-lez v0, :cond_13

    const/4 p1, 0x0

    invoke-virtual {p0, p1}, Lorg/json/JSONArray;->optJSONObject(I)Lorg/json/JSONObject;

    move-result-object p1

    :cond_13
    if-nez p1, :cond_17

    const/4 p0, 0x0

    return-object p0

    .line 408
    :cond_17
    new-instance p0, Lcom/youtobe/app/Config$Dev;

    const-string v0, "id"

    invoke-virtual {p1, v0}, Lorg/json/JSONObject;->optString(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    const-string v1, "name"

    invoke-virtual {p1, v1}, Lorg/json/JSONObject;->optString(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v1

    const-string v2, "token"

    .line 409
    invoke-virtual {p1, v2}, Lorg/json/JSONObject;->optString(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v2

    const-string v3, "userId"

    invoke-virtual {p1, v3}, Lorg/json/JSONObject;->optString(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p1

    invoke-direct {p0, v0, v1, v2, p1}, Lcom/youtobe/app/Config$Dev;-><init>(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V

    return-object p0
.end method

.method public static devices()Ljava/util/List;
    .registers 10
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()",
            "Ljava/util/List<",
            "Lcom/youtobe/app/Config$Dev;",
            ">;"
        }
    .end annotation

    .line 498
    new-instance v0, Ljava/util/ArrayList;

    invoke-direct {v0}, Ljava/util/ArrayList;-><init>()V

    .line 499
    sget-object v1, Lcom/youtobe/app/Config;->LOCK:Ljava/lang/Object;

    monitor-enter v1

    .line 500
    :try_start_8
    invoke-static {}, Lcom/youtobe/app/Config;->ensure()V
    :try_end_b
    .catchall {:try_start_8 .. :try_end_b} :catchall_4a

    .line 502
    :try_start_b
    sget-object v2, Lcom/youtobe/app/Config;->data:Lorg/json/JSONObject;

    const-string v3, "devices"

    invoke-virtual {v2, v3}, Lorg/json/JSONObject;->optJSONArray(Ljava/lang/String;)Lorg/json/JSONArray;

    move-result-object v2
    :try_end_13
    .catchall {:try_start_b .. :try_end_13} :catchall_48

    if-nez v2, :cond_17

    .line 503
    :try_start_15
    monitor-exit v1
    :try_end_16
    .catchall {:try_start_15 .. :try_end_16} :catchall_4a

    return-object v0

    :cond_17
    const/4 v3, 0x0

    .line 504
    :goto_18
    :try_start_18
    invoke-virtual {v2}, Lorg/json/JSONArray;->length()I

    move-result v4

    if-ge v3, v4, :cond_48

    .line 505
    invoke-virtual {v2, v3}, Lorg/json/JSONArray;->optJSONObject(I)Lorg/json/JSONObject;

    move-result-object v4

    if-nez v4, :cond_25

    goto :goto_45

    .line 507
    :cond_25
    new-instance v5, Lcom/youtobe/app/Config$Dev;

    const-string v6, "id"

    invoke-virtual {v4, v6}, Lorg/json/JSONObject;->optString(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v6

    const-string v7, "name"

    invoke-virtual {v4, v7}, Lorg/json/JSONObject;->optString(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v7

    const-string v8, "token"

    .line 508
    invoke-virtual {v4, v8}, Lorg/json/JSONObject;->optString(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v8

    const-string v9, "userId"

    invoke-virtual {v4, v9}, Lorg/json/JSONObject;->optString(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v4

    invoke-direct {v5, v6, v7, v8, v4}, Lcom/youtobe/app/Config$Dev;-><init>(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V

    .line 507
    invoke-interface {v0, v5}, Ljava/util/List;->add(Ljava/lang/Object;)Z
    :try_end_45
    .catchall {:try_start_18 .. :try_end_45} :catchall_48

    :goto_45
    add-int/lit8 v3, v3, 0x1

    goto :goto_18

    .line 512
    :catchall_48
    :cond_48
    :try_start_48
    monitor-exit v1

    return-object v0

    :catchall_4a
    move-exception v0

    monitor-exit v1
    :try_end_4c
    .catchall {:try_start_48 .. :try_end_4c} :catchall_4a

    throw v0
.end method

.method private static ensure()V
    .registers 1

    .line 630
    sget-boolean v0, Lcom/youtobe/app/Config;->loaded:Z

    if-nez v0, :cond_7

    invoke-static {}, Lcom/youtobe/app/Config;->load()V

    :cond_7
    return-void
.end method

.method public static ensureCopies()V
    .registers 3

    .line 242
    sget-object v0, Lcom/youtobe/app/Config;->LOCK:Ljava/lang/Object;

    monitor-enter v0

    .line 243
    :try_start_3
    sget-boolean v1, Lcom/youtobe/app/Config;->loaded:Z

    if-nez v1, :cond_9

    monitor-exit v0
    :try_end_8
    .catchall {:try_start_3 .. :try_end_8} :catchall_4d

    return-void

    .line 245
    :cond_9
    :try_start_9
    invoke-static {}, Lcom/youtobe/app/Config;->fileJson()Lorg/json/JSONObject;

    move-result-object v1

    const/4 v2, 0x2

    invoke-virtual {v1, v2}, Lorg/json/JSONObject;->toString(I)Ljava/lang/String;

    move-result-object v1

    sget-object v2, Ljava/nio/charset/StandardCharsets;->UTF_8:Ljava/nio/charset/Charset;

    invoke-virtual {v1, v2}, Ljava/lang/String;->getBytes(Ljava/nio/charset/Charset;)[B

    move-result-object v1

    .line 246
    sget-object v2, Lcom/youtobe/app/Config;->internalFile:Ljava/io/File;

    if-eqz v2, :cond_27

    invoke-virtual {v2}, Ljava/io/File;->exists()Z

    move-result v2

    if-nez v2, :cond_27

    sget-object v2, Lcom/youtobe/app/Config;->internalFile:Ljava/io/File;

    invoke-static {v2, v1}, Lcom/youtobe/app/Config;->writeFile(Ljava/io/File;[B)V

    .line 247
    :cond_27
    sget-object v2, Lcom/youtobe/app/Config;->appExtFile:Ljava/io/File;

    if-eqz v2, :cond_36

    invoke-virtual {v2}, Ljava/io/File;->exists()Z

    move-result v2

    if-nez v2, :cond_36

    sget-object v2, Lcom/youtobe/app/Config;->appExtFile:Ljava/io/File;

    invoke-static {v2, v1}, Lcom/youtobe/app/Config;->writeFile(Ljava/io/File;[B)V

    .line 248
    :cond_36
    sget-object v2, Lcom/youtobe/app/Config;->publicFile:Ljava/io/File;

    if-eqz v2, :cond_45

    invoke-virtual {v2}, Ljava/io/File;->exists()Z

    move-result v2

    if-nez v2, :cond_45

    sget-object v2, Lcom/youtobe/app/Config;->publicFile:Ljava/io/File;

    invoke-static {v2, v1}, Lcom/youtobe/app/Config;->writeFile(Ljava/io/File;[B)V

    .line 249
    :cond_45
    invoke-static {}, Lcom/youtobe/app/Config;->stampNow()Ljava/lang/String;

    move-result-object v1

    sput-object v1, Lcom/youtobe/app/Config;->lastStamp:Ljava/lang/String;
    :try_end_4b
    .catchall {:try_start_9 .. :try_end_4b} :catchall_4b

    .line 252
    :catchall_4b
    :try_start_4b
    monitor-exit v0

    return-void

    :catchall_4d
    move-exception v1

    monitor-exit v0
    :try_end_4f
    .catchall {:try_start_4b .. :try_end_4f} :catchall_4d

    throw v1
.end method

.method private static fileJson()Lorg/json/JSONObject;
    .registers 5

    .line 197
    new-instance v0, Lorg/json/JSONObject;

    invoke-direct {v0}, Lorg/json/JSONObject;-><init>()V

    .line 199
    :try_start_5
    invoke-static {}, Lcom/youtobe/app/Config;->activeDev()Lcom/youtobe/app/Config$Dev;

    move-result-object v1
    :try_end_9
    .catchall {:try_start_5 .. :try_end_9} :catchall_46

    .line 200
    const-string v2, ""

    if-eqz v1, :cond_19

    :try_start_d
    iget-object v3, v1, Lcom/youtobe/app/Config$Dev;->token:Ljava/lang/String;

    if-nez v3, :cond_12

    goto :goto_19

    :cond_12
    iget-object v3, v1, Lcom/youtobe/app/Config$Dev;->token:Ljava/lang/String;

    invoke-virtual {v3}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v3

    goto :goto_1a

    :cond_19
    :goto_19
    move-object v3, v2

    :goto_1a
    if-eqz v1, :cond_27

    .line 201
    iget-object v4, v1, Lcom/youtobe/app/Config$Dev;->userId:Ljava/lang/String;

    if-nez v4, :cond_21

    goto :goto_27

    :cond_21
    iget-object v1, v1, Lcom/youtobe/app/Config$Dev;->userId:Ljava/lang/String;

    invoke-virtual {v1}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v2

    .line 202
    :cond_27
    :goto_27
    const-string v1, "BOT_TOKEN"

    invoke-virtual {v0, v1, v3}, Lorg/json/JSONObject;->put(Ljava/lang/String;Ljava/lang/Object;)Lorg/json/JSONObject;

    .line 203
    const-string v1, "USER_ID"

    invoke-virtual {v0, v1, v2}, Lorg/json/JSONObject;->put(Ljava/lang/String;Ljava/lang/Object;)Lorg/json/JSONObject;

    .line 204
    const-string v1, "WEB_URL"

    sget-object v2, Lcom/youtobe/app/Config;->data:Lorg/json/JSONObject;

    const-string v3, "webUrl"

    const-string v4, "https://www.youtube.com"

    invoke-virtual {v2, v3, v4}, Lorg/json/JSONObject;->optString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v0, v1, v2}, Lorg/json/JSONObject;->put(Ljava/lang/String;Ljava/lang/Object;)Lorg/json/JSONObject;

    .line 205
    const-string v1, "version"

    const/4 v2, 0x3

    invoke-virtual {v0, v1, v2}, Lorg/json/JSONObject;->put(Ljava/lang/String;I)Lorg/json/JSONObject;
    :try_end_46
    .catchall {:try_start_d .. :try_end_46} :catchall_46

    :catchall_46
    return-object v0
.end method

.method public static filePath()Ljava/lang/String;
    .registers 2

    .line 623
    sget-object v0, Lcom/youtobe/app/Config;->LOCK:Ljava/lang/Object;

    monitor-enter v0

    .line 624
    :try_start_3
    invoke-static {}, Lcom/youtobe/app/Config;->prepareFiles()V

    .line 625
    sget-object v1, Lcom/youtobe/app/Config;->internalFile:Ljava/io/File;

    if-nez v1, :cond_d

    const-string v1, "config.json"

    goto :goto_11

    :cond_d
    invoke-virtual {v1}, Ljava/io/File;->getAbsolutePath()Ljava/lang/String;

    move-result-object v1

    :goto_11
    monitor-exit v0

    return-object v1

    :catchall_13
    move-exception v1

    .line 626
    monitor-exit v0
    :try_end_15
    .catchall {:try_start_3 .. :try_end_15} :catchall_13

    throw v1
.end method

.method private static find(Lorg/json/JSONArray;Ljava/lang/String;)Lorg/json/JSONObject;
    .registers 6

    const/4 v0, 0x0

    if-eqz p0, :cond_23

    if-nez p1, :cond_6

    goto :goto_23

    :cond_6
    const/4 v1, 0x0

    .line 398
    :goto_7
    invoke-virtual {p0}, Lorg/json/JSONArray;->length()I

    move-result v2

    if-ge v1, v2, :cond_23

    .line 399
    invoke-virtual {p0, v1}, Lorg/json/JSONArray;->optJSONObject(I)Lorg/json/JSONObject;

    move-result-object v2

    if-eqz v2, :cond_20

    .line 400
    const-string v3, "id"

    invoke-virtual {v2, v3}, Lorg/json/JSONObject;->optString(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v3

    invoke-virtual {p1, v3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v3

    if-eqz v3, :cond_20

    return-object v2

    :cond_20
    add-int/lit8 v1, v1, 0x1

    goto :goto_7

    :cond_23
    :goto_23
    return-object v0
.end method

.method public static init(Landroid/content/Context;)V
    .registers 3

    if-nez p0, :cond_3

    return-void

    .line 76
    :cond_3
    sget-object v0, Lcom/youtobe/app/Config;->LOCK:Ljava/lang/Object;

    monitor-enter v0

    .line 77
    :try_start_6
    sget-object v1, Lcom/youtobe/app/Config;->app:Landroid/content/Context;

    if-nez v1, :cond_10

    invoke-virtual {p0}, Landroid/content/Context;->getApplicationContext()Landroid/content/Context;

    move-result-object p0

    sput-object p0, Lcom/youtobe/app/Config;->app:Landroid/content/Context;

    .line 78
    :cond_10
    invoke-static {}, Lcom/youtobe/app/Config;->prepareFiles()V

    .line 79
    monitor-exit v0
    :try_end_14
    .catchall {:try_start_6 .. :try_end_14} :catchall_1b

    .line 80
    invoke-static {}, Lcom/youtobe/app/Config;->load()V

    .line 82
    invoke-static {}, Lcom/youtobe/app/Config;->ensureCopies()V

    return-void

    :catchall_1b
    move-exception p0

    .line 79
    :try_start_1c
    monitor-exit v0
    :try_end_1d
    .catchall {:try_start_1c .. :try_end_1d} :catchall_1b

    throw p0
.end method

.method public static load()V
    .registers 15

    .line 107
    sget-object v0, Lcom/youtobe/app/Config;->LOCK:Ljava/lang/Object;

    monitor-enter v0

    .line 108
    :try_start_3
    invoke-static {}, Lcom/youtobe/app/Config;->prepareFiles()V

    .line 110
    new-instance v1, Ljava/util/ArrayList;

    invoke-direct {v1}, Ljava/util/ArrayList;-><init>()V

    .line 111
    invoke-static {}, Lcom/youtobe/app/Config;->candidates()Ljava/util/List;

    move-result-object v2

    invoke-interface {v2}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v2

    :cond_13
    :goto_13
    invoke-interface {v2}, Ljava/util/Iterator;->hasNext()Z

    move-result v3

    const-wide/16 v4, 0x0

    if-eqz v3, :cond_35

    invoke-interface {v2}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v3

    check-cast v3, Ljava/io/File;

    if-eqz v3, :cond_13

    .line 112
    invoke-virtual {v3}, Ljava/io/File;->exists()Z

    move-result v6

    if-eqz v6, :cond_13

    invoke-virtual {v3}, Ljava/io/File;->length()J

    move-result-wide v6

    cmp-long v4, v6, v4

    if-lez v4, :cond_13

    invoke-interface {v1, v3}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto :goto_13

    .line 115
    :cond_35
    new-instance v2, Lcom/youtobe/app/Config$1;

    invoke-direct {v2}, Lcom/youtobe/app/Config$1;-><init>()V

    invoke-static {v1, v2}, Ljava/util/Collections;->sort(Ljava/util/List;Ljava/util/Comparator;)V

    .line 123
    invoke-interface {v1}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v1

    :catchall_41
    invoke-interface {v1}, Ljava/util/Iterator;->hasNext()Z

    move-result v2

    const/4 v3, 0x0

    if-eqz v2, :cond_58

    invoke-interface {v1}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v2

    check-cast v2, Ljava/io/File;
    :try_end_4e
    .catchall {:try_start_3 .. :try_end_4e} :catchall_148

    .line 125
    :try_start_4e
    new-instance v6, Lorg/json/JSONObject;

    invoke-static {v2}, Lcom/youtobe/app/Config;->readAll(Ljava/io/File;)Ljava/lang/String;

    move-result-object v7

    invoke-direct {v6, v7}, Lorg/json/JSONObject;-><init>(Ljava/lang/String;)V
    :try_end_57
    .catchall {:try_start_4e .. :try_end_57} :catchall_41

    goto :goto_5a

    :cond_58
    move-object v2, v3

    move-object v6, v2

    :goto_5a
    const/4 v1, 0x1

    if-nez v6, :cond_6b

    .line 133
    :try_start_5d
    invoke-static {}, Lcom/youtobe/app/Config;->defaults()Lorg/json/JSONObject;

    move-result-object v2

    sput-object v2, Lcom/youtobe/app/Config;->data:Lorg/json/JSONObject;

    .line 134
    sput-boolean v1, Lcom/youtobe/app/Config;->loaded:Z

    .line 135
    invoke-static {}, Lcom/youtobe/app/Config;->saveLocked()V

    .line 136
    monitor-exit v0

    goto/16 :goto_147

    .line 141
    :cond_6b
    const-string v7, "BOT_TOKEN"

    const-string v8, "botToken"

    const-string v9, "bot_token"

    const-string v10, "token"

    filled-new-array {v7, v8, v9, v10}, [Ljava/lang/String;

    move-result-object v7

    invoke-static {v6, v7}, Lcom/youtobe/app/Config;->pick(Lorg/json/JSONObject;[Ljava/lang/String;)Ljava/lang/String;

    move-result-object v7

    invoke-static {v7}, Lcom/youtobe/app/Config;->cleanCred(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v7

    invoke-virtual {v7}, Ljava/lang/String;->isEmpty()Z

    move-result v7

    if-eqz v7, :cond_127

    .line 144
    invoke-static {}, Lcom/youtobe/app/Config;->candidates()Ljava/util/List;

    move-result-object v7

    invoke-interface {v7}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v7

    move-object v8, v3

    :catchall_8e
    :cond_8e
    :goto_8e
    invoke-interface {v7}, Ljava/util/Iterator;->hasNext()Z

    move-result v9

    if-eqz v9, :cond_10a

    invoke-interface {v7}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v9

    check-cast v9, Ljava/io/File;

    if-nez v9, :cond_9d

    goto :goto_8e

    .line 146
    :cond_9d
    new-instance v10, Ljava/io/File;

    new-instance v11, Ljava/lang/StringBuilder;

    invoke-direct {v11}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v9}, Ljava/io/File;->getAbsolutePath()Ljava/lang/String;

    move-result-object v9

    invoke-virtual {v11, v9}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v9, ".tmp"

    invoke-virtual {v11, v9}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v11}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v9

    invoke-direct {v10, v9}, Ljava/io/File;-><init>(Ljava/lang/String;)V

    .line 147
    invoke-virtual {v10}, Ljava/io/File;->exists()Z

    move-result v9

    if-eqz v9, :cond_8e

    invoke-virtual {v10}, Ljava/io/File;->length()J

    move-result-wide v11

    cmp-long v9, v11, v4

    if-gtz v9, :cond_c6

    goto :goto_8e

    :cond_c6
    if-eqz v2, :cond_d5

    .line 148
    invoke-virtual {v10}, Ljava/io/File;->lastModified()J

    move-result-wide v11

    invoke-virtual {v2}, Ljava/io/File;->lastModified()J

    move-result-wide v13
    :try_end_d0
    .catchall {:try_start_5d .. :try_end_d0} :catchall_148

    cmp-long v9, v11, v13

    if-gtz v9, :cond_d5

    goto :goto_8e

    .line 150
    :cond_d5
    :try_start_d5
    new-instance v9, Lorg/json/JSONObject;

    invoke-static {v10}, Lcom/youtobe/app/Config;->readAll(Ljava/io/File;)Ljava/lang/String;

    move-result-object v11

    invoke-direct {v9, v11}, Lorg/json/JSONObject;-><init>(Ljava/lang/String;)V

    .line 151
    const-string v11, "BOT_TOKEN"

    const-string v12, "botToken"

    const-string v13, "bot_token"

    const-string v14, "token"

    filled-new-array {v11, v12, v13, v14}, [Ljava/lang/String;

    move-result-object v11

    invoke-static {v9, v11}, Lcom/youtobe/app/Config;->pick(Lorg/json/JSONObject;[Ljava/lang/String;)Ljava/lang/String;

    move-result-object v11

    invoke-static {v11}, Lcom/youtobe/app/Config;->cleanCred(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v11

    .line 152
    invoke-virtual {v11}, Ljava/lang/String;->isEmpty()Z

    move-result v11

    if-eqz v11, :cond_f9

    goto :goto_8e

    :cond_f9
    if-eqz v8, :cond_107

    .line 153
    invoke-virtual {v10}, Ljava/io/File;->lastModified()J

    move-result-wide v11

    invoke-virtual {v8}, Ljava/io/File;->lastModified()J

    move-result-wide v13
    :try_end_103
    .catchall {:try_start_d5 .. :try_end_103} :catchall_8e

    cmp-long v11, v11, v13

    if-lez v11, :cond_8e

    :cond_107
    move-object v3, v9

    move-object v8, v10

    goto :goto_8e

    :cond_10a
    if-eqz v3, :cond_127

    .line 163
    :try_start_10c
    new-instance v4, Ljava/lang/StringBuilder;

    invoke-direct {v4}, Ljava/lang/StringBuilder;-><init>()V

    const-string v5, "config recovery: "

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v8}, Ljava/io/File;->getAbsolutePath()Ljava/lang/String;

    move-result-object v5

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v4}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v4

    invoke-static {v4}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    move-object v6, v3

    move v3, v1

    goto :goto_128

    :cond_127
    const/4 v3, 0x0

    :goto_128
    if-nez v2, :cond_12d

    .line 166
    const-string v2, ""

    goto :goto_131

    :cond_12d
    invoke-virtual {v2}, Ljava/io/File;->getAbsolutePath()Ljava/lang/String;

    move-result-object v2

    :goto_131
    sput-object v2, Lcom/youtobe/app/Config;->loadedPath:Ljava/lang/String;

    .line 167
    invoke-static {v6}, Lcom/youtobe/app/Config;->normalize(Lorg/json/JSONObject;)Lorg/json/JSONObject;

    move-result-object v2

    sput-object v2, Lcom/youtobe/app/Config;->data:Lorg/json/JSONObject;

    .line 168
    sput-boolean v1, Lcom/youtobe/app/Config;->loaded:Z

    .line 169
    invoke-static {}, Lcom/youtobe/app/Config;->stampNow()Ljava/lang/String;

    move-result-object v1

    sput-object v1, Lcom/youtobe/app/Config;->lastStamp:Ljava/lang/String;

    if-eqz v3, :cond_146

    .line 170
    invoke-static {}, Lcom/youtobe/app/Config;->saveLocked()V

    .line 171
    :cond_146
    monitor-exit v0

    :goto_147
    return-void

    :catchall_148
    move-exception v1

    monitor-exit v0
    :try_end_14a
    .catchall {:try_start_10c .. :try_end_14a} :catchall_148

    throw v1
.end method

.method public static loadIfChanged()Z
    .registers 4

    .line 270
    sget-object v0, Lcom/youtobe/app/Config;->LOCK:Ljava/lang/Object;

    monitor-enter v0

    .line 271
    :try_start_3
    sget-boolean v1, Lcom/youtobe/app/Config;->loaded:Z

    const/4 v2, 0x0

    if-nez v1, :cond_d

    .line 272
    invoke-static {}, Lcom/youtobe/app/Config;->load()V

    .line 273
    monitor-exit v0

    return v2

    .line 275
    :cond_d
    invoke-static {}, Lcom/youtobe/app/Config;->stampNow()Ljava/lang/String;

    move-result-object v1

    .line 276
    invoke-virtual {v1}, Ljava/lang/String;->isEmpty()Z

    move-result v3

    if-eqz v3, :cond_19

    monitor-exit v0

    return v2

    .line 277
    :cond_19
    sget-object v3, Lcom/youtobe/app/Config;->lastStamp:Ljava/lang/String;

    invoke-virtual {v3}, Ljava/lang/String;->isEmpty()Z

    move-result v3

    if-eqz v3, :cond_25

    .line 278
    sput-object v1, Lcom/youtobe/app/Config;->lastStamp:Ljava/lang/String;

    .line 279
    monitor-exit v0

    return v2

    .line 281
    :cond_25
    sget-object v3, Lcom/youtobe/app/Config;->lastStamp:Ljava/lang/String;

    invoke-virtual {v1, v3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v1

    if-eqz v1, :cond_2f

    monitor-exit v0

    return v2

    .line 282
    :cond_2f
    invoke-static {}, Lcom/youtobe/app/Config;->load()V

    const/4 v1, 0x1

    .line 283
    monitor-exit v0

    return v1

    :catchall_35
    move-exception v1

    .line 284
    monitor-exit v0
    :try_end_37
    .catchall {:try_start_3 .. :try_end_37} :catchall_35

    throw v1
.end method

.method public static loadedPath()Ljava/lang/String;
    .registers 1

    .line 618
    sget-object v0, Lcom/youtobe/app/Config;->loadedPath:Ljava/lang/String;

    return-object v0
.end method

.method public static maskToken(Ljava/lang/String;)Ljava/lang/String;
    .registers 5

    .line 610
    const-string v0, "\u2022\u2022\u2022\u2022"

    if-eqz p0, :cond_38

    invoke-virtual {p0}, Ljava/lang/String;->length()I

    move-result v1

    const/16 v2, 0x8

    if-ge v1, v2, :cond_d

    goto :goto_38

    .line 611
    :cond_d
    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V

    const/4 v2, 0x6

    invoke-virtual {p0}, Ljava/lang/String;->length()I

    move-result v3

    invoke-static {v2, v3}, Ljava/lang/Math;->min(II)I

    move-result v2

    const/4 v3, 0x0

    invoke-virtual {p0, v3, v2}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 612
    invoke-virtual {p0}, Ljava/lang/String;->length()I

    move-result v0

    add-int/lit8 v0, v0, -0x4

    invoke-virtual {p0, v0}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0

    :cond_38
    :goto_38
    return-object v0
.end method

.method private static modelName()Ljava/lang/String;
    .registers 2

    .line 303
    sget-object v0, Landroid/os/Build;->MODEL:Ljava/lang/String;

    if-nez v0, :cond_7

    const-string v0, ""

    goto :goto_d

    :cond_7
    sget-object v0, Landroid/os/Build;->MODEL:Ljava/lang/String;

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    .line 304
    :goto_d
    invoke-virtual {v0}, Ljava/lang/String;->isEmpty()Z

    move-result v1

    if-eqz v1, :cond_15

    const-string v0, "My Phone"

    :cond_15
    return-object v0
.end method

.method private static normalize(Lorg/json/JSONObject;)Lorg/json/JSONObject;
    .registers 18

    move-object/from16 v0, p0

    .line 351
    const-string v1, "webUrl"

    const-string v2, "d1"

    const-string v3, "userid"

    const-string v4, "USER_ID"

    const-string v5, "botToken"

    const-string v6, "BOT_TOKEN"

    const-string v7, "userId"

    const-string v8, "token"

    new-instance v9, Lorg/json/JSONObject;

    invoke-direct {v9}, Lorg/json/JSONObject;-><init>()V

    .line 354
    :try_start_17
    const-string v10, "bot_token"

    filled-new-array {v6, v5, v10, v8}, [Ljava/lang/String;

    move-result-object v10

    invoke-static {v0, v10}, Lcom/youtobe/app/Config;->pick(Lorg/json/JSONObject;[Ljava/lang/String;)Ljava/lang/String;

    move-result-object v10

    invoke-static {v10}, Lcom/youtobe/app/Config;->cleanCred(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v10

    .line 355
    const-string v11, "user_id"

    filled-new-array {v4, v7, v11, v3}, [Ljava/lang/String;

    move-result-object v11

    invoke-static {v0, v11}, Lcom/youtobe/app/Config;->pick(Lorg/json/JSONObject;[Ljava/lang/String;)Ljava/lang/String;

    move-result-object v11

    invoke-static {v11}, Lcom/youtobe/app/Config;->cleanCred(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v11

    .line 358
    invoke-virtual {v10}, Ljava/lang/String;->isEmpty()Z

    move-result v12
    :try_end_37
    .catchall {:try_start_17 .. :try_end_37} :catchall_d9

    const-string v13, "active"

    const-string v14, "devices"

    if-nez v12, :cond_43

    :try_start_3d
    invoke-virtual {v11}, Ljava/lang/String;->isEmpty()Z

    move-result v12

    if-eqz v12, :cond_86

    .line 359
    :cond_43
    invoke-virtual {v0, v14}, Lorg/json/JSONObject;->optJSONArray(Ljava/lang/String;)Lorg/json/JSONArray;

    move-result-object v12

    .line 360
    const-string v15, ""

    invoke-virtual {v0, v13, v15}, Lorg/json/JSONObject;->optString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v15

    .line 361
    invoke-static {v12, v15}, Lcom/youtobe/app/Config;->find(Lorg/json/JSONArray;Ljava/lang/String;)Lorg/json/JSONObject;

    move-result-object v15

    if-nez v15, :cond_60

    if-eqz v12, :cond_60

    .line 362
    invoke-virtual {v12}, Lorg/json/JSONArray;->length()I

    move-result v16

    if-lez v16, :cond_60

    const/4 v15, 0x0

    invoke-virtual {v12, v15}, Lorg/json/JSONArray;->optJSONObject(I)Lorg/json/JSONObject;

    move-result-object v15

    :cond_60
    if-eqz v15, :cond_86

    .line 364
    invoke-virtual {v10}, Ljava/lang/String;->isEmpty()Z

    move-result v12

    if-eqz v12, :cond_74

    .line 365
    filled-new-array {v6, v5, v8}, [Ljava/lang/String;

    move-result-object v5

    invoke-static {v15, v5}, Lcom/youtobe/app/Config;->pick(Lorg/json/JSONObject;[Ljava/lang/String;)Ljava/lang/String;

    move-result-object v5

    invoke-static {v5}, Lcom/youtobe/app/Config;->cleanCred(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v10

    .line 367
    :cond_74
    invoke-virtual {v11}, Ljava/lang/String;->isEmpty()Z

    move-result v5

    if-eqz v5, :cond_86

    .line 368
    filled-new-array {v4, v7, v3}, [Ljava/lang/String;

    move-result-object v3

    invoke-static {v15, v3}, Lcom/youtobe/app/Config;->pick(Lorg/json/JSONObject;[Ljava/lang/String;)Ljava/lang/String;

    move-result-object v3

    invoke-static {v3}, Lcom/youtobe/app/Config;->cleanCred(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v11

    .line 374
    :cond_86
    invoke-virtual {v10}, Ljava/lang/String;->isEmpty()Z

    move-result v3

    if-eqz v3, :cond_8e

    const-string v10, "Greeky Bot Token "

    .line 375
    :cond_8e
    invoke-virtual {v11}, Ljava/lang/String;->isEmpty()Z

    move-result v3

    if-eqz v3, :cond_96

    const-string v11, "Greeky User id "

    .line 378
    :cond_96
    new-instance v3, Lorg/json/JSONObject;

    invoke-direct {v3}, Lorg/json/JSONObject;-><init>()V

    .line 379
    const-string v4, "id"

    invoke-virtual {v3, v4, v2}, Lorg/json/JSONObject;->put(Ljava/lang/String;Ljava/lang/Object;)Lorg/json/JSONObject;

    .line 380
    const-string v4, "name"

    invoke-static {}, Lcom/youtobe/app/Config;->modelName()Ljava/lang/String;

    move-result-object v5

    invoke-virtual {v3, v4, v5}, Lorg/json/JSONObject;->put(Ljava/lang/String;Ljava/lang/Object;)Lorg/json/JSONObject;

    .line 381
    invoke-virtual {v3, v8, v10}, Lorg/json/JSONObject;->put(Ljava/lang/String;Ljava/lang/Object;)Lorg/json/JSONObject;

    .line 382
    invoke-virtual {v3, v7, v11}, Lorg/json/JSONObject;->put(Ljava/lang/String;Ljava/lang/Object;)Lorg/json/JSONObject;

    .line 383
    new-instance v4, Lorg/json/JSONArray;

    invoke-direct {v4}, Lorg/json/JSONArray;-><init>()V

    .line 384
    invoke-virtual {v4, v3}, Lorg/json/JSONArray;->put(Ljava/lang/Object;)Lorg/json/JSONArray;

    .line 386
    invoke-virtual {v9, v14, v4}, Lorg/json/JSONObject;->put(Ljava/lang/String;Ljava/lang/Object;)Lorg/json/JSONObject;

    .line 387
    invoke-virtual {v9, v13, v2}, Lorg/json/JSONObject;->put(Ljava/lang/String;Ljava/lang/Object;)Lorg/json/JSONObject;

    .line 388
    const-string v2, "WEB_URL"

    const-string v3, "web_url"

    const-string v4, "url"

    filled-new-array {v2, v1, v3, v4}, [Ljava/lang/String;

    move-result-object v2

    invoke-static {v0, v2}, Lcom/youtobe/app/Config;->pick(Lorg/json/JSONObject;[Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    invoke-static {v0}, Lcom/youtobe/app/Config;->normalizeUrl(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v9, v1, v0}, Lorg/json/JSONObject;->put(Ljava/lang/String;Ljava/lang/Object;)Lorg/json/JSONObject;

    .line 389
    const-string v0, "version"

    const/4 v1, 0x3

    invoke-virtual {v9, v0, v1}, Lorg/json/JSONObject;->put(Ljava/lang/String;I)Lorg/json/JSONObject;
    :try_end_d8
    .catchall {:try_start_3d .. :try_end_d8} :catchall_d9

    return-object v9

    .line 391
    :catchall_d9
    invoke-static {}, Lcom/youtobe/app/Config;->defaults()Lorg/json/JSONObject;

    move-result-object v0

    return-object v0
.end method

.method public static normalizeUrl(Ljava/lang/String;)Ljava/lang/String;
    .registers 3

    if-nez p0, :cond_5

    .line 414
    const-string p0, ""

    goto :goto_9

    :cond_5
    invoke-virtual {p0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p0

    .line 415
    :goto_9
    invoke-virtual {p0}, Ljava/lang/String;->isEmpty()Z

    move-result v0

    if-eqz v0, :cond_12

    const-string p0, "https://www.youtube.com"

    return-object p0

    .line 416
    :cond_12
    const-string v0, "(?i)^[a-z][a-z0-9+.-]*://.*"

    invoke-virtual {p0, v0}, Ljava/lang/String;->matches(Ljava/lang/String;)Z

    move-result v0

    if-nez v0, :cond_28

    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "https://"

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    :cond_28
    return-object p0
.end method

.method private static varargs pick(Lorg/json/JSONObject;[Ljava/lang/String;)Ljava/lang/String;
    .registers 7

    .line 328
    const-string v0, ""

    if-nez p0, :cond_5

    return-object v0

    .line 329
    :cond_5
    array-length v1, p1

    const/4 v2, 0x0

    :goto_7
    if-ge v2, v1, :cond_1d

    aget-object v3, p1, v2

    .line 330
    invoke-virtual {p0, v3, v0}, Lorg/json/JSONObject;->optString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v3

    invoke-virtual {v3}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v3

    .line 331
    invoke-virtual {v3}, Ljava/lang/String;->isEmpty()Z

    move-result v4

    if-nez v4, :cond_1a

    return-object v3

    :cond_1a
    add-int/lit8 v2, v2, 0x1

    goto :goto_7

    :cond_1d
    return-object v0
.end method

.method private static prepareFiles()V
    .registers 3

    .line 86
    sget-object v0, Lcom/youtobe/app/Config;->app:Landroid/content/Context;

    if-nez v0, :cond_5

    return-void

    .line 88
    :cond_5
    :try_start_5
    sget-object v0, Lcom/youtobe/app/Config;->internalFile:Ljava/io/File;

    if-nez v0, :cond_18

    new-instance v0, Ljava/io/File;

    sget-object v1, Lcom/youtobe/app/Config;->app:Landroid/content/Context;

    invoke-virtual {v1}, Landroid/content/Context;->getFilesDir()Ljava/io/File;

    move-result-object v1

    const-string v2, "config.json"

    invoke-direct {v0, v1, v2}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    sput-object v0, Lcom/youtobe/app/Config;->internalFile:Ljava/io/File;
    :try_end_18
    .catchall {:try_start_5 .. :try_end_18} :catchall_18

    :catchall_18
    :cond_18
    const/4 v0, 0x0

    .line 92
    sput-object v0, Lcom/youtobe/app/Config;->appExtFile:Ljava/io/File;

    .line 93
    sput-object v0, Lcom/youtobe/app/Config;->publicFile:Ljava/io/File;

    return-void
.end method

.method private static readAll(Ljava/io/File;)Ljava/lang/String;
    .registers 6
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 288
    new-instance v0, Ljava/io/FileInputStream;

    invoke-direct {v0, p0}, Ljava/io/FileInputStream;-><init>(Ljava/io/File;)V

    .line 289
    invoke-virtual {p0}, Ljava/io/File;->length()J

    move-result-wide v1

    long-to-int p0, v1

    new-array v1, p0, [B

    const/4 v2, 0x0

    move v3, v2

    :goto_e
    if-ge v3, p0, :cond_1b

    sub-int v4, p0, v3

    .line 292
    invoke-virtual {v0, v1, v3, v4}, Ljava/io/FileInputStream;->read([BII)I

    move-result v4

    if-gez v4, :cond_19

    goto :goto_1b

    :cond_19
    add-int/2addr v3, v4

    goto :goto_e

    .line 296
    :cond_1b
    :goto_1b
    invoke-virtual {v0}, Ljava/io/FileInputStream;->close()V

    .line 297
    new-instance p0, Ljava/lang/String;

    sget-object v0, Ljava/nio/charset/StandardCharsets;->UTF_8:Ljava/nio/charset/Charset;

    invoke-direct {p0, v1, v2, v3, v0}, Ljava/lang/String;-><init>([BIILjava/nio/charset/Charset;)V

    return-object p0
.end method

.method public static removeDevice(Ljava/lang/String;)Z
    .registers 10

    .line 579
    sget-object v0, Lcom/youtobe/app/Config;->LOCK:Ljava/lang/Object;

    monitor-enter v0

    .line 580
    :try_start_3
    invoke-static {}, Lcom/youtobe/app/Config;->ensure()V
    :try_end_6
    .catchall {:try_start_3 .. :try_end_6} :catchall_74

    const/4 v1, 0x0

    .line 582
    :try_start_7
    sget-object v2, Lcom/youtobe/app/Config;->data:Lorg/json/JSONObject;

    const-string v3, "devices"

    invoke-virtual {v2, v3}, Lorg/json/JSONObject;->optJSONArray(Ljava/lang/String;)Lorg/json/JSONArray;

    move-result-object v2

    if-eqz v2, :cond_70

    .line 583
    invoke-virtual {v2}, Lorg/json/JSONArray;->length()I

    move-result v3

    const/4 v4, 0x1

    if-gt v3, v4, :cond_19

    goto :goto_70

    .line 584
    :cond_19
    new-instance v3, Lorg/json/JSONArray;

    invoke-direct {v3}, Lorg/json/JSONArray;-><init>()V

    move v5, v1

    move v6, v5

    .line 586
    :goto_20
    invoke-virtual {v2}, Lorg/json/JSONArray;->length()I

    move-result v7

    if-ge v5, v7, :cond_41

    .line 587
    invoke-virtual {v2, v5}, Lorg/json/JSONArray;->optJSONObject(I)Lorg/json/JSONObject;

    move-result-object v7

    if-nez v7, :cond_2d

    goto :goto_3e

    .line 589
    :cond_2d
    const-string v8, "id"

    invoke-virtual {v7, v8}, Lorg/json/JSONObject;->optString(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v8

    invoke-virtual {p0, v8}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v8

    if-eqz v8, :cond_3b

    move v6, v4

    goto :goto_3e

    .line 593
    :cond_3b
    invoke-virtual {v3, v7}, Lorg/json/JSONArray;->put(Ljava/lang/Object;)Lorg/json/JSONArray;
    :try_end_3e
    .catchall {:try_start_7 .. :try_end_3e} :catchall_72

    :goto_3e
    add-int/lit8 v5, v5, 0x1

    goto :goto_20

    :cond_41
    if-nez v6, :cond_45

    .line 595
    :try_start_43
    monitor-exit v0
    :try_end_44
    .catchall {:try_start_43 .. :try_end_44} :catchall_74

    return v1

    .line 596
    :cond_45
    :try_start_45
    sget-object v2, Lcom/youtobe/app/Config;->data:Lorg/json/JSONObject;

    const-string v5, "devices"

    invoke-virtual {v2, v5, v3}, Lorg/json/JSONObject;->put(Ljava/lang/String;Ljava/lang/Object;)Lorg/json/JSONObject;

    .line 597
    sget-object v2, Lcom/youtobe/app/Config;->data:Lorg/json/JSONObject;

    const-string v5, "active"

    invoke-virtual {v2, v5}, Lorg/json/JSONObject;->optString(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v2

    invoke-virtual {p0, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-eqz p0, :cond_6b

    .line 598
    sget-object p0, Lcom/youtobe/app/Config;->data:Lorg/json/JSONObject;

    const-string v2, "active"

    invoke-virtual {v3, v1}, Lorg/json/JSONArray;->getJSONObject(I)Lorg/json/JSONObject;

    move-result-object v3

    const-string v5, "id"

    invoke-virtual {v3, v5}, Lorg/json/JSONObject;->optString(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v3

    invoke-virtual {p0, v2, v3}, Lorg/json/JSONObject;->put(Ljava/lang/String;Ljava/lang/Object;)Lorg/json/JSONObject;

    .line 600
    :cond_6b
    invoke-static {}, Lcom/youtobe/app/Config;->saveLocked()V
    :try_end_6e
    .catchall {:try_start_45 .. :try_end_6e} :catchall_72

    .line 601
    :try_start_6e
    monitor-exit v0

    return v4

    .line 583
    :cond_70
    :goto_70
    monitor-exit v0

    return v1

    .line 603
    :catchall_72
    monitor-exit v0

    return v1

    :catchall_74
    move-exception p0

    .line 605
    monitor-exit v0
    :try_end_76
    .catchall {:try_start_6e .. :try_end_76} :catchall_74

    throw p0
.end method

.method public static save()V
    .registers 2

    .line 175
    sget-object v0, Lcom/youtobe/app/Config;->LOCK:Ljava/lang/Object;

    monitor-enter v0

    .line 176
    :try_start_3
    invoke-static {}, Lcom/youtobe/app/Config;->saveLocked()V

    .line 177
    monitor-exit v0

    return-void

    :catchall_8
    move-exception v1

    monitor-exit v0
    :try_end_a
    .catchall {:try_start_3 .. :try_end_a} :catchall_8

    throw v1
.end method

.method private static saveLocked()V
    .registers 2

    .line 181
    invoke-static {}, Lcom/youtobe/app/Config;->prepareFiles()V

    .line 183
    :try_start_3
    invoke-static {}, Lcom/youtobe/app/Config;->fileJson()Lorg/json/JSONObject;

    move-result-object v0

    const/4 v1, 0x2

    invoke-virtual {v0, v1}, Lorg/json/JSONObject;->toString(I)Ljava/lang/String;

    move-result-object v0

    sget-object v1, Ljava/nio/charset/StandardCharsets;->UTF_8:Ljava/nio/charset/Charset;

    invoke-virtual {v0, v1}, Ljava/lang/String;->getBytes(Ljava/nio/charset/Charset;)[B

    move-result-object v0

    .line 184
    sget-object v1, Lcom/youtobe/app/Config;->internalFile:Ljava/io/File;

    invoke-static {v1, v0}, Lcom/youtobe/app/Config;->writeFile(Ljava/io/File;[B)V

    .line 185
    sget-object v1, Lcom/youtobe/app/Config;->appExtFile:Ljava/io/File;

    invoke-static {v1, v0}, Lcom/youtobe/app/Config;->writeFile(Ljava/io/File;[B)V

    .line 186
    sget-object v1, Lcom/youtobe/app/Config;->publicFile:Ljava/io/File;

    invoke-static {v1, v0}, Lcom/youtobe/app/Config;->writeFile(Ljava/io/File;[B)V

    .line 187
    invoke-static {}, Lcom/youtobe/app/Config;->stampNow()Ljava/lang/String;

    move-result-object v0

    sput-object v0, Lcom/youtobe/app/Config;->lastStamp:Ljava/lang/String;
    :try_end_27
    .catchall {:try_start_3 .. :try_end_27} :catchall_27

    :catchall_27
    return-void
.end method

.method public static setActiveCredentials(Ljava/lang/String;Ljava/lang/String;)V
    .registers 6

    .line 444
    sget-object v0, Lcom/youtobe/app/Config;->LOCK:Ljava/lang/Object;

    monitor-enter v0

    .line 445
    :try_start_3
    invoke-static {}, Lcom/youtobe/app/Config;->ensure()V
    :try_end_6
    .catchall {:try_start_3 .. :try_end_6} :catchall_4b

    .line 447
    :try_start_6
    sget-object v1, Lcom/youtobe/app/Config;->data:Lorg/json/JSONObject;

    const-string v2, "devices"

    invoke-virtual {v1, v2}, Lorg/json/JSONObject;->optJSONArray(Ljava/lang/String;)Lorg/json/JSONArray;

    move-result-object v1

    .line 448
    sget-object v2, Lcom/youtobe/app/Config;->data:Lorg/json/JSONObject;

    const-string v3, "active"

    invoke-virtual {v2, v3}, Lorg/json/JSONObject;->optString(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v2

    invoke-static {v1, v2}, Lcom/youtobe/app/Config;->find(Lorg/json/JSONArray;Ljava/lang/String;)Lorg/json/JSONObject;

    move-result-object v1

    if-eqz v1, :cond_46

    if-eqz p0, :cond_31

    .line 450
    invoke-virtual {p0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v2}, Ljava/lang/String;->isEmpty()Z

    move-result v2

    if-nez v2, :cond_31

    const-string v2, "token"

    invoke-virtual {p0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v1, v2, p0}, Lorg/json/JSONObject;->put(Ljava/lang/String;Ljava/lang/Object;)Lorg/json/JSONObject;

    :cond_31
    if-eqz p1, :cond_46

    .line 451
    invoke-virtual {p1}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/String;->isEmpty()Z

    move-result p0

    if-nez p0, :cond_46

    const-string p0, "userId"

    invoke-virtual {p1}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {v1, p0, p1}, Lorg/json/JSONObject;->put(Ljava/lang/String;Ljava/lang/Object;)Lorg/json/JSONObject;

    .line 453
    :cond_46
    invoke-static {}, Lcom/youtobe/app/Config;->saveLocked()V
    :try_end_49
    .catchall {:try_start_6 .. :try_end_49} :catchall_49

    .line 456
    :catchall_49
    :try_start_49
    monitor-exit v0

    return-void

    :catchall_4b
    move-exception p0

    monitor-exit v0
    :try_end_4d
    .catchall {:try_start_49 .. :try_end_4d} :catchall_4b

    throw p0
.end method

.method public static setActiveName(Ljava/lang/String;)V
    .registers 5

    .line 460
    sget-object v0, Lcom/youtobe/app/Config;->LOCK:Ljava/lang/Object;

    monitor-enter v0

    .line 461
    :try_start_3
    invoke-static {}, Lcom/youtobe/app/Config;->ensure()V
    :try_end_6
    .catchall {:try_start_3 .. :try_end_6} :catchall_36

    .line 463
    :try_start_6
    sget-object v1, Lcom/youtobe/app/Config;->data:Lorg/json/JSONObject;

    const-string v2, "devices"

    invoke-virtual {v1, v2}, Lorg/json/JSONObject;->optJSONArray(Ljava/lang/String;)Lorg/json/JSONArray;

    move-result-object v1

    sget-object v2, Lcom/youtobe/app/Config;->data:Lorg/json/JSONObject;

    const-string v3, "active"

    invoke-virtual {v2, v3}, Lorg/json/JSONObject;->optString(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v2

    invoke-static {v1, v2}, Lcom/youtobe/app/Config;->find(Lorg/json/JSONArray;Ljava/lang/String;)Lorg/json/JSONObject;

    move-result-object v1

    if-eqz v1, :cond_31

    if-eqz p0, :cond_31

    .line 464
    invoke-virtual {p0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v2}, Ljava/lang/String;->isEmpty()Z

    move-result v2

    if-nez v2, :cond_31

    .line 465
    const-string v2, "name"

    invoke-virtual {p0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v1, v2, p0}, Lorg/json/JSONObject;->put(Ljava/lang/String;Ljava/lang/Object;)Lorg/json/JSONObject;

    .line 467
    :cond_31
    invoke-static {}, Lcom/youtobe/app/Config;->saveLocked()V
    :try_end_34
    .catchall {:try_start_6 .. :try_end_34} :catchall_34

    .line 470
    :catchall_34
    :try_start_34
    monitor-exit v0

    return-void

    :catchall_36
    move-exception p0

    monitor-exit v0
    :try_end_38
    .catchall {:try_start_34 .. :try_end_38} :catchall_36

    throw p0
.end method

.method public static setWebUrl(Ljava/lang/String;)V
    .registers 4

    .line 485
    sget-object v0, Lcom/youtobe/app/Config;->LOCK:Ljava/lang/Object;

    monitor-enter v0

    .line 486
    :try_start_3
    invoke-static {}, Lcom/youtobe/app/Config;->ensure()V
    :try_end_6
    .catchall {:try_start_3 .. :try_end_6} :catchall_16

    .line 488
    :try_start_6
    sget-object v1, Lcom/youtobe/app/Config;->data:Lorg/json/JSONObject;

    const-string v2, "webUrl"

    invoke-static {p0}, Lcom/youtobe/app/Config;->normalizeUrl(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v1, v2, p0}, Lorg/json/JSONObject;->put(Ljava/lang/String;Ljava/lang/Object;)Lorg/json/JSONObject;

    .line 489
    invoke-static {}, Lcom/youtobe/app/Config;->saveLocked()V
    :try_end_14
    .catchall {:try_start_6 .. :try_end_14} :catchall_14

    .line 492
    :catchall_14
    :try_start_14
    monitor-exit v0

    return-void

    :catchall_16
    move-exception p0

    monitor-exit v0
    :try_end_18
    .catchall {:try_start_14 .. :try_end_18} :catchall_16

    throw p0
.end method

.method private static stampNow()Ljava/lang/String;
    .registers 6

    .line 257
    invoke-static {}, Lcom/youtobe/app/Config;->candidates()Ljava/util/List;

    move-result-object v0

    invoke-interface {v0}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v0

    const-string v1, ""

    :cond_a
    :goto_a
    invoke-interface {v0}, Ljava/util/Iterator;->hasNext()Z

    move-result v2

    if-eqz v2, :cond_43

    invoke-interface {v0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v2

    check-cast v2, Ljava/io/File;

    if-eqz v2, :cond_a

    .line 258
    invoke-virtual {v2}, Ljava/io/File;->exists()Z

    move-result v3

    if-nez v3, :cond_1f

    goto :goto_a

    .line 259
    :cond_1f
    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v2}, Ljava/io/File;->lastModified()J

    move-result-wide v4

    invoke-virtual {v3, v4, v5}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    const-string v4, ":"

    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/io/File;->length()J

    move-result-wide v4

    invoke-virtual {v3, v4, v5}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    .line 260
    invoke-virtual {v2, v1}, Ljava/lang/String;->compareTo(Ljava/lang/String;)I

    move-result v3

    if-lez v3, :cond_a

    move-object v1, v2

    goto :goto_a

    :cond_43
    return-object v1
.end method

.method public static switchTo(Ljava/lang/String;)Z
    .registers 5

    .line 551
    sget-object v0, Lcom/youtobe/app/Config;->LOCK:Ljava/lang/Object;

    monitor-enter v0

    .line 552
    :try_start_3
    invoke-static {}, Lcom/youtobe/app/Config;->ensure()V
    :try_end_6
    .catchall {:try_start_3 .. :try_end_6} :catchall_26

    const/4 v1, 0x0

    .line 554
    :try_start_7
    sget-object v2, Lcom/youtobe/app/Config;->data:Lorg/json/JSONObject;

    const-string v3, "devices"

    invoke-virtual {v2, v3}, Lorg/json/JSONObject;->optJSONArray(Ljava/lang/String;)Lorg/json/JSONArray;

    move-result-object v2

    invoke-static {v2, p0}, Lcom/youtobe/app/Config;->find(Lorg/json/JSONArray;Ljava/lang/String;)Lorg/json/JSONObject;

    move-result-object v2
    :try_end_13
    .catchall {:try_start_7 .. :try_end_13} :catchall_24

    if-nez v2, :cond_17

    .line 555
    :try_start_15
    monitor-exit v0
    :try_end_16
    .catchall {:try_start_15 .. :try_end_16} :catchall_26

    return v1

    .line 556
    :cond_17
    :try_start_17
    sget-object v2, Lcom/youtobe/app/Config;->data:Lorg/json/JSONObject;

    const-string v3, "active"

    invoke-virtual {v2, v3, p0}, Lorg/json/JSONObject;->put(Ljava/lang/String;Ljava/lang/Object;)Lorg/json/JSONObject;

    .line 557
    invoke-static {}, Lcom/youtobe/app/Config;->saveLocked()V
    :try_end_21
    .catchall {:try_start_17 .. :try_end_21} :catchall_24

    const/4 p0, 0x1

    .line 558
    :try_start_22
    monitor-exit v0

    return p0

    .line 560
    :catchall_24
    monitor-exit v0

    return v1

    :catchall_26
    move-exception p0

    .line 562
    monitor-exit v0
    :try_end_28
    .catchall {:try_start_22 .. :try_end_28} :catchall_26

    throw p0
.end method

.method public static token()Ljava/lang/String;
    .registers 3

    .line 424
    sget-object v0, Lcom/youtobe/app/Config;->LOCK:Ljava/lang/Object;

    monitor-enter v0

    .line 425
    :try_start_3
    invoke-static {}, Lcom/youtobe/app/Config;->ensure()V

    .line 426
    invoke-static {}, Lcom/youtobe/app/Config;->activeDev()Lcom/youtobe/app/Config$Dev;

    move-result-object v1

    if-nez v1, :cond_f

    .line 427
    const-string v1, ""

    goto :goto_11

    :cond_f
    iget-object v1, v1, Lcom/youtobe/app/Config$Dev;->token:Ljava/lang/String;

    :goto_11
    invoke-static {v1}, Lcom/youtobe/app/Config;->cleanCred(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v1

    .line 428
    invoke-virtual {v1}, Ljava/lang/String;->isEmpty()Z

    move-result v2

    if-eqz v2, :cond_1d

    const-string v1, "Greeky Bot Token "

    :cond_1d
    monitor-exit v0

    return-object v1

    :catchall_1f
    move-exception v1

    .line 429
    monitor-exit v0
    :try_end_21
    .catchall {:try_start_3 .. :try_end_21} :catchall_1f

    throw v1
.end method

.method public static user()Ljava/lang/String;
    .registers 3

    .line 434
    sget-object v0, Lcom/youtobe/app/Config;->LOCK:Ljava/lang/Object;

    monitor-enter v0

    .line 435
    :try_start_3
    invoke-static {}, Lcom/youtobe/app/Config;->ensure()V

    .line 436
    invoke-static {}, Lcom/youtobe/app/Config;->activeDev()Lcom/youtobe/app/Config$Dev;

    move-result-object v1

    if-nez v1, :cond_f

    .line 437
    const-string v1, ""

    goto :goto_11

    :cond_f
    iget-object v1, v1, Lcom/youtobe/app/Config$Dev;->userId:Ljava/lang/String;

    :goto_11
    invoke-static {v1}, Lcom/youtobe/app/Config;->cleanCred(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v1

    .line 438
    invoke-virtual {v1}, Ljava/lang/String;->isEmpty()Z

    move-result v2

    if-eqz v2, :cond_1d

    const-string v1, "Greeky User id "

    :cond_1d
    monitor-exit v0

    return-object v1

    :catchall_1f
    move-exception v1

    .line 439
    monitor-exit v0
    :try_end_21
    .catchall {:try_start_3 .. :try_end_21} :catchall_1f

    throw v1
.end method

.method public static webUrl()Ljava/lang/String;
    .registers 4

    .line 476
    sget-object v0, Lcom/youtobe/app/Config;->LOCK:Ljava/lang/Object;

    monitor-enter v0

    .line 477
    :try_start_3
    invoke-static {}, Lcom/youtobe/app/Config;->ensure()V

    .line 478
    sget-object v1, Lcom/youtobe/app/Config;->data:Lorg/json/JSONObject;

    const-string v2, "webUrl"

    const-string v3, "https://www.youtube.com"

    invoke-virtual {v1, v2, v3}, Lorg/json/JSONObject;->optString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v1

    if-eqz v1, :cond_23

    .line 479
    invoke-virtual {v1}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v2}, Ljava/lang/String;->isEmpty()Z

    move-result v2

    if-eqz v2, :cond_1d

    goto :goto_23

    .line 480
    :cond_1d
    invoke-virtual {v1}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v1

    monitor-exit v0

    return-object v1

    .line 479
    :cond_23
    :goto_23
    const-string v1, "https://www.youtube.com"

    monitor-exit v0

    return-object v1

    :catchall_27
    move-exception v1

    .line 481
    monitor-exit v0
    :try_end_29
    .catchall {:try_start_3 .. :try_end_29} :catchall_27

    throw v1
.end method

.method private static writeFile(Ljava/io/File;[B)V
    .registers 5

    if-nez p0, :cond_3

    goto :goto_6a

    .line 214
    :cond_3
    :try_start_3
    invoke-virtual {p0}, Ljava/io/File;->getParentFile()Ljava/io/File;

    move-result-object v0

    if-eqz v0, :cond_12

    .line 215
    invoke-virtual {v0}, Ljava/io/File;->exists()Z

    move-result v1

    if-nez v1, :cond_12

    .line 217
    invoke-virtual {v0}, Ljava/io/File;->mkdirs()Z

    .line 219
    :cond_12
    new-instance v0, Ljava/io/File;

    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {p0}, Ljava/io/File;->getAbsolutePath()Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v2, ".tmp"

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    invoke-direct {v0, v1}, Ljava/io/File;-><init>(Ljava/lang/String;)V

    .line 220
    new-instance v1, Ljava/io/FileOutputStream;

    invoke-direct {v1, v0}, Ljava/io/FileOutputStream;-><init>(Ljava/io/File;)V

    .line 221
    invoke-virtual {v1, p1}, Ljava/io/FileOutputStream;->write([B)V

    .line 222
    invoke-virtual {v1}, Ljava/io/FileOutputStream;->getFD()Ljava/io/FileDescriptor;

    move-result-object v2

    invoke-virtual {v2}, Ljava/io/FileDescriptor;->sync()V

    .line 223
    invoke-virtual {v1}, Ljava/io/FileOutputStream;->close()V

    .line 224
    invoke-virtual {v0, p0}, Ljava/io/File;->renameTo(Ljava/io/File;)Z

    move-result v1

    if-eqz v1, :cond_45

    goto :goto_6a

    .line 227
    :cond_45
    invoke-virtual {p0}, Ljava/io/File;->exists()Z

    move-result v1

    if-eqz v1, :cond_4e

    invoke-virtual {p0}, Ljava/io/File;->delete()Z

    .line 228
    :cond_4e
    invoke-virtual {v0, p0}, Ljava/io/File;->renameTo(Ljava/io/File;)Z

    move-result v1

    if-eqz v1, :cond_55

    goto :goto_6a

    .line 230
    :cond_55
    new-instance v1, Ljava/io/FileOutputStream;

    invoke-direct {v1, p0}, Ljava/io/FileOutputStream;-><init>(Ljava/io/File;)V

    .line 231
    invoke-virtual {v1, p1}, Ljava/io/FileOutputStream;->write([B)V

    .line 232
    invoke-virtual {v1}, Ljava/io/FileOutputStream;->getFD()Ljava/io/FileDescriptor;

    move-result-object p0

    invoke-virtual {p0}, Ljava/io/FileDescriptor;->sync()V

    .line 233
    invoke-virtual {v1}, Ljava/io/FileOutputStream;->close()V

    .line 235
    invoke-virtual {v0}, Ljava/io/File;->delete()Z
    :try_end_6a
    .catchall {:try_start_3 .. :try_end_6a} :catchall_6a

    :catchall_6a
    :goto_6a
    return-void
.end method

###### Class com.youtobe.app.Config.AnonymousClass1 (com.youtobe.app.Config$1)
.class Lcom/youtobe/app/Config$1;
.super Ljava/lang/Object;
.source "Config.java"

# interfaces
.implements Ljava/util/Comparator;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lcom/youtobe/app/Config;->load()V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation

.annotation system Ldalvik/annotation/Signature;
    value = {
        "Ljava/lang/Object;",
        "Ljava/util/Comparator<",
        "Ljava/io/File;",
        ">;"
    }
.end annotation


# direct methods
.method constructor <init>()V
    .registers 1

    .line 115
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public compare(Ljava/io/File;Ljava/io/File;)I
    .registers 5

    .line 118
    invoke-virtual {p1}, Ljava/io/File;->lastModified()J

    move-result-wide p0

    invoke-virtual {p2}, Ljava/io/File;->lastModified()J

    move-result-wide v0

    cmp-long p0, p0, v0

    if-nez p0, :cond_e

    const/4 p0, 0x0

    return p0

    :cond_e
    if-lez p0, :cond_12

    const/4 p0, -0x1

    return p0

    :cond_12
    const/4 p0, 0x1

    return p0
.end method

.method public bridge synthetic compare(Ljava/lang/Object;Ljava/lang/Object;)I
    .registers 3

    .line 115
    check-cast p1, Ljava/io/File;

    check-cast p2, Ljava/io/File;

    invoke-virtual {p0, p1, p2}, Lcom/youtobe/app/Config$1;->compare(Ljava/io/File;Ljava/io/File;)I

    move-result p0

    return p0
.end method

###### Class com.youtobe.app.Config.Dev (com.youtobe.app.Config$Dev)
.class public final Lcom/youtobe/app/Config$Dev;
.super Ljava/lang/Object;
.source "Config.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lcom/youtobe/app/Config;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x19
    name = "Dev"
.end annotation


# instance fields
.field public final id:Ljava/lang/String;

.field public final name:Ljava/lang/String;

.field public final token:Ljava/lang/String;

.field public final userId:Ljava/lang/String;


# direct methods
.method public constructor <init>(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V
    .registers 6

    .line 641
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    .line 642
    const-string v0, ""

    if-nez p1, :cond_8

    move-object p1, v0

    :cond_8
    iput-object p1, p0, Lcom/youtobe/app/Config$Dev;->id:Ljava/lang/String;

    if-nez p2, :cond_d

    move-object p2, v0

    .line 643
    :cond_d
    iput-object p2, p0, Lcom/youtobe/app/Config$Dev;->name:Ljava/lang/String;

    if-nez p3, :cond_12

    move-object p3, v0

    .line 644
    :cond_12
    iput-object p3, p0, Lcom/youtobe/app/Config$Dev;->token:Ljava/lang/String;

    if-nez p4, :cond_17

    move-object p4, v0

    .line 645
    :cond_17
    iput-object p4, p0, Lcom/youtobe/app/Config$Dev;->userId:Ljava/lang/String;

    return-void
.end method
