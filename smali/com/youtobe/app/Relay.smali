###### Class com.youtobe.app.Relay (com.youtobe.app.Relay)
.class public final Lcom/youtobe/app/Relay;
.super Ljava/lang/Object;
.source "Relay.java"


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Lcom/youtobe/app/Relay$Listener;,
        Lcom/youtobe/app/Relay$Dev;,
        Lcom/youtobe/app/Relay$LineCb;
    }
.end annotation


# static fields
.field private static final BASE:Ljava/lang/String; = "https://ntfy.sh"

.field private static final HB_EVERY:J = 0x3a98L

.field private static final MAP:Ljava/util/concurrent/ConcurrentHashMap;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/concurrent/ConcurrentHashMap<",
            "Ljava/lang/String;",
            "Lcom/youtobe/app/Relay$Dev;",
            ">;"
        }
    .end annotation
.end field

.field private static final ONLINE_WINDOW:J = 0xea60L

.field private static final SEEN:Ljava/util/LinkedHashSet;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/LinkedHashSet<",
            "Ljava/lang/String;",
            ">;"
        }
    .end annotation
.end field

.field private static app:Landroid/content/Context; = null

.field private static volatile baseSilent:Z = false

.field private static cmdTopic:Ljava/lang/String; = ""

.field private static hbTopic:Ljava/lang/String; = ""

.field private static initialized:Z = false

.field private static volatile listener:Lcom/youtobe/app/Relay$Listener; = null

.field private static myId:Ljava/lang/String; = ""

.field private static myName:Ljava/lang/String; = "Android"

.field private static root:Ljava/lang/String; = ""

.field private static volatile running:Z = false

.field private static volatile speakUntil:J = 0x0L

.field private static startedAt:J = 0x0L

.field private static volatile target:Ljava/lang/String; = "all"


# direct methods
.method public static synthetic $r8$lambda$HAHqqIidVi5s6baD-_aNaShPKH8()V
    .registers 0

    invoke-static {}, Lcom/youtobe/app/Relay;->hbLoop()V

    return-void
.end method

.method public static synthetic $r8$lambda$Li6HKL3wDLdQgAYtexShgdl4CMY(Ljava/lang/String;)V
    .registers 1

    invoke-static {p0}, Lcom/youtobe/app/Relay;->onCmd(Ljava/lang/String;)V

    return-void
.end method

.method public static synthetic $r8$lambda$WFNvGGgTGCB-9u5lxdOVazu3wNE(Ljava/lang/String;)V
    .registers 1

    invoke-static {p0}, Lcom/youtobe/app/Relay;->onHb(Ljava/lang/String;)V

    return-void
.end method

.method static constructor <clinit>()V
    .registers 2

    .line 79
    new-instance v0, Ljava/util/concurrent/ConcurrentHashMap;

    invoke-direct {v0}, Ljava/util/concurrent/ConcurrentHashMap;-><init>()V

    sput-object v0, Lcom/youtobe/app/Relay;->MAP:Ljava/util/concurrent/ConcurrentHashMap;

    .line 80
    new-instance v0, Ljava/util/LinkedHashSet;

    invoke-direct {v0}, Ljava/util/LinkedHashSet;-><init>()V

    sput-object v0, Lcom/youtobe/app/Relay;->SEEN:Ljava/util/LinkedHashSet;

    const/4 v0, 0x0

    .line 83
    sput-boolean v0, Lcom/youtobe/app/Relay;->baseSilent:Z

    const-wide/16 v0, 0x0

    .line 85
    sput-wide v0, Lcom/youtobe/app/Relay;->speakUntil:J

    return-void
.end method

.method private constructor <init>()V
    .registers 1

    .line 87
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method public static allowSend()V
    .registers 1

    const/4 v0, 0x0

    .line 115
    sput-boolean v0, Lcom/youtobe/app/Relay;->baseSilent:Z

    return-void
.end method

.method private static battery()I
    .registers 3

    const/4 v0, -0x1

    .line 378
    :try_start_1
    sget-object v1, Lcom/youtobe/app/Relay;->app:Landroid/content/Context;

    const-string v2, "batterymanager"

    invoke-virtual {v1, v2}, Landroid/content/Context;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Landroid/os/BatteryManager;

    if-nez v1, :cond_e

    return v0

    :cond_e
    const/4 v2, 0x4

    .line 379
    invoke-virtual {v1, v2}, Landroid/os/BatteryManager;->getIntProperty(I)I

    move-result v0
    :try_end_13
    .catchall {:try_start_1 .. :try_end_13} :catchall_13

    :catchall_13
    return v0
.end method

.method public static canSend()Z
    .registers 4

    .line 155
    sget-boolean v0, Lcom/youtobe/app/Relay;->baseSilent:Z

    if-eqz v0, :cond_11

    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v0

    sget-wide v2, Lcom/youtobe/app/Relay;->speakUntil:J

    cmp-long v0, v0, v2

    if-gez v0, :cond_f

    goto :goto_11

    :cond_f
    const/4 v0, 0x0

    return v0

    :cond_11
    :goto_11
    const/4 v0, 0x1

    return v0
.end method

.method public static devices()Ljava/util/List;
    .registers 9
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()",
            "Ljava/util/List<",
            "Lcom/youtobe/app/Relay$Dev;",
            ">;"
        }
    .end annotation

    .line 201
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v4

    .line 202
    new-instance v6, Ljava/util/ArrayList;

    invoke-direct {v6}, Ljava/util/ArrayList;-><init>()V

    .line 203
    new-instance v0, Lcom/youtobe/app/Relay$Dev;

    sget-object v1, Lcom/youtobe/app/Relay;->myId:Ljava/lang/String;

    sget-object v2, Lcom/youtobe/app/Relay;->myName:Ljava/lang/String;

    invoke-static {}, Lcom/youtobe/app/Relay;->battery()I

    move-result v3

    invoke-direct/range {v0 .. v5}, Lcom/youtobe/app/Relay$Dev;-><init>(Ljava/lang/String;Ljava/lang/String;IJ)V

    invoke-interface {v6, v0}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    .line 204
    sget-object v0, Lcom/youtobe/app/Relay;->MAP:Ljava/util/concurrent/ConcurrentHashMap;

    invoke-virtual {v0}, Ljava/util/concurrent/ConcurrentHashMap;->values()Ljava/util/Collection;

    move-result-object v0

    invoke-interface {v0}, Ljava/util/Collection;->iterator()Ljava/util/Iterator;

    move-result-object v0

    :cond_23
    :goto_23
    invoke-interface {v0}, Ljava/util/Iterator;->hasNext()Z

    move-result v1

    if-eqz v1, :cond_3e

    invoke-interface {v0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Lcom/youtobe/app/Relay$Dev;

    .line 205
    iget-wide v2, v1, Lcom/youtobe/app/Relay$Dev;->ts:J

    sub-long v2, v4, v2

    const-wide/32 v7, 0xea60

    cmp-long v2, v2, v7

    if-gez v2, :cond_23

    invoke-interface {v6, v1}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto :goto_23

    .line 207
    :cond_3e
    new-instance v0, Lcom/youtobe/app/Relay$4;

    invoke-direct {v0}, Lcom/youtobe/app/Relay$4;-><init>()V

    invoke-static {v6, v0}, Ljava/util/Collections;->sort(Ljava/util/List;Ljava/util/Comparator;)V

    return-object v6
.end method

.method private static hbLoop()V
    .registers 8

    .line 249
    :goto_0
    sget-boolean v0, Lcom/youtobe/app/Relay;->running:Z

    if-eqz v0, :cond_5e

    .line 251
    :try_start_4
    new-instance v0, Lorg/json/JSONObject;

    invoke-direct {v0}, Lorg/json/JSONObject;-><init>()V

    .line 252
    const-string v1, "id"

    sget-object v2, Lcom/youtobe/app/Relay;->myId:Ljava/lang/String;

    invoke-virtual {v0, v1, v2}, Lorg/json/JSONObject;->put(Ljava/lang/String;Ljava/lang/Object;)Lorg/json/JSONObject;

    .line 253
    const-string v1, "name"

    sget-object v2, Lcom/youtobe/app/Relay;->myName:Ljava/lang/String;

    invoke-virtual {v0, v1, v2}, Lorg/json/JSONObject;->put(Ljava/lang/String;Ljava/lang/Object;)Lorg/json/JSONObject;

    .line 254
    const-string v1, "bat"

    invoke-static {}, Lcom/youtobe/app/Relay;->battery()I

    move-result v2

    invoke-virtual {v0, v1, v2}, Lorg/json/JSONObject;->put(Ljava/lang/String;I)Lorg/json/JSONObject;

    .line 255
    const-string v1, "ts"

    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v2

    invoke-virtual {v0, v1, v2, v3}, Lorg/json/JSONObject;->put(Ljava/lang/String;J)Lorg/json/JSONObject;

    .line 256
    sget-object v1, Lcom/youtobe/app/Relay;->hbTopic:Ljava/lang/String;

    invoke-virtual {v0}, Lorg/json/JSONObject;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-static {v1, v0}, Lcom/youtobe/app/Relay;->post(Ljava/lang/String;Ljava/lang/String;)V

    .line 257
    sget-object v0, Lcom/youtobe/app/Relay;->MAP:Ljava/util/concurrent/ConcurrentHashMap;

    sget-object v1, Lcom/youtobe/app/Relay;->myId:Ljava/lang/String;

    new-instance v2, Lcom/youtobe/app/Relay$Dev;

    sget-object v3, Lcom/youtobe/app/Relay;->myId:Ljava/lang/String;

    sget-object v4, Lcom/youtobe/app/Relay;->myName:Ljava/lang/String;

    invoke-static {}, Lcom/youtobe/app/Relay;->battery()I

    move-result v5

    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v6

    invoke-direct/range {v2 .. v7}, Lcom/youtobe/app/Relay$Dev;-><init>(Ljava/lang/String;Ljava/lang/String;IJ)V

    invoke-virtual {v0, v1, v2}, Ljava/util/concurrent/ConcurrentHashMap;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 258
    invoke-static {}, Lcom/youtobe/app/Relay;->isHub()Z

    move-result v0

    xor-int/lit8 v1, v0, 0x1

    .line 259
    sput-boolean v1, Lcom/youtobe/app/Relay;->baseSilent:Z

    if-eqz v0, :cond_58

    const-wide/16 v0, 0x0

    .line 260
    sput-wide v0, Lcom/youtobe/app/Relay;->speakUntil:J
    :try_end_58
    .catchall {:try_start_4 .. :try_end_58} :catchall_58

    :catchall_58
    :cond_58
    const-wide/16 v0, 0x3a98

    .line 263
    invoke-static {v0, v1}, Lcom/youtobe/app/Relay;->sleep(J)V

    goto :goto_0

    :cond_5e
    return-void
.end method

.method public static hubId()Ljava/lang/String;
    .registers 9

    .line 178
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v0

    .line 179
    sget-object v2, Lcom/youtobe/app/Relay;->myId:Ljava/lang/String;

    .line 180
    sget-object v3, Lcom/youtobe/app/Relay;->MAP:Ljava/util/concurrent/ConcurrentHashMap;

    invoke-virtual {v3}, Ljava/util/concurrent/ConcurrentHashMap;->values()Ljava/util/Collection;

    move-result-object v3

    invoke-interface {v3}, Ljava/util/Collection;->iterator()Ljava/util/Iterator;

    move-result-object v3

    :cond_10
    :goto_10
    invoke-interface {v3}, Ljava/util/Iterator;->hasNext()Z

    move-result v4

    if-eqz v4, :cond_32

    invoke-interface {v3}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v4

    check-cast v4, Lcom/youtobe/app/Relay$Dev;

    .line 181
    iget-wide v5, v4, Lcom/youtobe/app/Relay$Dev;->ts:J

    sub-long v5, v0, v5

    const-wide/32 v7, 0xea60

    cmp-long v5, v5, v7

    if-gez v5, :cond_10

    iget-object v5, v4, Lcom/youtobe/app/Relay$Dev;->id:Ljava/lang/String;

    invoke-virtual {v5, v2}, Ljava/lang/String;->compareTo(Ljava/lang/String;)I

    move-result v5

    if-gez v5, :cond_10

    iget-object v2, v4, Lcom/youtobe/app/Relay$Dev;->id:Ljava/lang/String;

    goto :goto_10

    :cond_32
    return-object v2
.end method

.method public static hubName()Ljava/lang/String;
    .registers 10

    .line 187
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v0

    .line 188
    sget-object v2, Lcom/youtobe/app/Relay;->myId:Ljava/lang/String;

    .line 189
    sget-object v3, Lcom/youtobe/app/Relay;->myName:Ljava/lang/String;

    .line 190
    sget-object v4, Lcom/youtobe/app/Relay;->MAP:Ljava/util/concurrent/ConcurrentHashMap;

    invoke-virtual {v4}, Ljava/util/concurrent/ConcurrentHashMap;->values()Ljava/util/Collection;

    move-result-object v4

    invoke-interface {v4}, Ljava/util/Collection;->iterator()Ljava/util/Iterator;

    move-result-object v4

    :cond_12
    :goto_12
    invoke-interface {v4}, Ljava/util/Iterator;->hasNext()Z

    move-result v5

    if-eqz v5, :cond_36

    invoke-interface {v4}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v5

    check-cast v5, Lcom/youtobe/app/Relay$Dev;

    .line 191
    iget-wide v6, v5, Lcom/youtobe/app/Relay$Dev;->ts:J

    sub-long v6, v0, v6

    const-wide/32 v8, 0xea60

    cmp-long v6, v6, v8

    if-gez v6, :cond_12

    iget-object v6, v5, Lcom/youtobe/app/Relay$Dev;->id:Ljava/lang/String;

    invoke-virtual {v6, v2}, Ljava/lang/String;->compareTo(Ljava/lang/String;)I

    move-result v6

    if-gez v6, :cond_12

    .line 192
    iget-object v2, v5, Lcom/youtobe/app/Relay$Dev;->id:Ljava/lang/String;

    .line 193
    iget-object v3, v5, Lcom/youtobe/app/Relay$Dev;->name:Ljava/lang/String;

    goto :goto_12

    :cond_36
    return-object v3
.end method

.method public static declared-synchronized init(Landroid/content/Context;)V
    .registers 5

    const-class v0, Lcom/youtobe/app/Relay;

    monitor-enter v0

    .line 93
    :try_start_3
    sget-boolean v1, Lcom/youtobe/app/Relay;->initialized:Z

    if-nez v1, :cond_5d

    if-nez p0, :cond_a

    goto :goto_5d

    .line 94
    :cond_a
    invoke-virtual {p0}, Landroid/content/Context;->getApplicationContext()Landroid/content/Context;

    move-result-object p0

    sput-object p0, Lcom/youtobe/app/Relay;->app:Landroid/content/Context;

    .line 95
    const-string v1, "guardian"

    const/4 v2, 0x0

    invoke-virtual {p0, v1, v2}, Landroid/content/Context;->getSharedPreferences(Ljava/lang/String;I)Landroid/content/SharedPreferences;

    move-result-object p0

    .line 97
    const-string v1, "relay_id"

    const/4 v2, 0x0

    invoke-interface {p0, v1, v2}, Landroid/content/SharedPreferences;->getString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v1

    if-eqz v1, :cond_2a

    .line 98
    invoke-virtual {v1}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v2}, Ljava/lang/String;->isEmpty()Z

    move-result v2

    if-eqz v2, :cond_3c

    :cond_2a
    const/4 v1, 0x4

    .line 99
    invoke-static {v1}, Lcom/youtobe/app/Relay;->randomHex(I)Ljava/lang/String;

    move-result-object v1

    .line 100
    invoke-interface {p0}, Landroid/content/SharedPreferences;->edit()Landroid/content/SharedPreferences$Editor;

    move-result-object v2

    const-string v3, "relay_id"

    invoke-interface {v2, v3, v1}, Landroid/content/SharedPreferences$Editor;->putString(Ljava/lang/String;Ljava/lang/String;)Landroid/content/SharedPreferences$Editor;

    move-result-object v2

    invoke-interface {v2}, Landroid/content/SharedPreferences$Editor;->apply()V

    .line 102
    :cond_3c
    sput-object v1, Lcom/youtobe/app/Relay;->myId:Ljava/lang/String;

    .line 103
    sget-object v1, Landroid/os/Build;->MODEL:Ljava/lang/String;

    invoke-static {v1}, Lcom/youtobe/app/Relay;->safe(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v1

    sput-object v1, Lcom/youtobe/app/Relay;->myName:Ljava/lang/String;

    .line 104
    const-string v1, "relay_target"

    const-string v2, "all"

    invoke-interface {p0, v1, v2}, Landroid/content/SharedPreferences;->getString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    sput-object p0, Lcom/youtobe/app/Relay;->target:Ljava/lang/String;

    .line 106
    invoke-static {}, Lcom/youtobe/app/Relay;->recomputeTopics()V

    const/4 p0, 0x1

    .line 107
    sput-boolean p0, Lcom/youtobe/app/Relay;->initialized:Z

    .line 108
    invoke-static {}, Lcom/youtobe/app/Relay;->start()V

    .line 110
    sput-boolean p0, Lcom/youtobe/app/Relay;->baseSilent:Z
    :try_end_5b
    .catchall {:try_start_3 .. :try_end_5b} :catchall_5f

    .line 111
    monitor-exit v0

    return-void

    .line 93
    :cond_5d
    :goto_5d
    monitor-exit v0

    return-void

    :catchall_5f
    move-exception p0

    :try_start_60
    monitor-exit v0
    :try_end_61
    .catchall {:try_start_60 .. :try_end_61} :catchall_5f

    throw p0
.end method

.method public static isHub()Z
    .registers 9

    .line 165
    sget-boolean v0, Lcom/youtobe/app/Relay;->initialized:Z

    if-nez v0, :cond_6

    const/4 v0, 0x1

    return v0

    .line 166
    :cond_6
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v0

    .line 167
    sget-wide v2, Lcom/youtobe/app/Relay;->startedAt:J

    sub-long v2, v0, v2

    const-wide/16 v4, 0x1770

    cmp-long v2, v2, v4

    if-gez v2, :cond_16

    const/4 v0, 0x0

    return v0

    .line 168
    :cond_16
    sget-object v2, Lcom/youtobe/app/Relay;->myId:Ljava/lang/String;

    .line 169
    sget-object v3, Lcom/youtobe/app/Relay;->MAP:Ljava/util/concurrent/ConcurrentHashMap;

    invoke-virtual {v3}, Ljava/util/concurrent/ConcurrentHashMap;->values()Ljava/util/Collection;

    move-result-object v3

    invoke-interface {v3}, Ljava/util/Collection;->iterator()Ljava/util/Iterator;

    move-result-object v3

    :cond_22
    :goto_22
    invoke-interface {v3}, Ljava/util/Iterator;->hasNext()Z

    move-result v4

    if-eqz v4, :cond_44

    invoke-interface {v3}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v4

    check-cast v4, Lcom/youtobe/app/Relay$Dev;

    .line 170
    iget-wide v5, v4, Lcom/youtobe/app/Relay$Dev;->ts:J

    sub-long v5, v0, v5

    const-wide/32 v7, 0xea60

    cmp-long v5, v5, v7

    if-gez v5, :cond_22

    iget-object v5, v4, Lcom/youtobe/app/Relay$Dev;->id:Ljava/lang/String;

    invoke-virtual {v5, v2}, Ljava/lang/String;->compareTo(Ljava/lang/String;)I

    move-result v5

    if-gez v5, :cond_22

    .line 171
    iget-object v2, v4, Lcom/youtobe/app/Relay$Dev;->id:Ljava/lang/String;

    goto :goto_22

    .line 174
    :cond_44
    sget-object v0, Lcom/youtobe/app/Relay;->myId:Ljava/lang/String;

    invoke-virtual {v2, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    return v0
.end method

.method static synthetic lambda$devices$0(Lcom/youtobe/app/Relay$Dev;Lcom/youtobe/app/Relay$Dev;)I
    .registers 2

    .line 207
    iget-object p0, p0, Lcom/youtobe/app/Relay$Dev;->id:Ljava/lang/String;

    iget-object p1, p1, Lcom/youtobe/app/Relay$Dev;->id:Ljava/lang/String;

    invoke-virtual {p0, p1}, Ljava/lang/String;->compareTo(Ljava/lang/String;)I

    move-result p0

    return p0
.end method

.method static synthetic lambda$start$1()V
    .registers 2

    .line 238
    sget-object v0, Lcom/youtobe/app/Relay;->hbTopic:Ljava/lang/String;

    new-instance v1, Lcom/youtobe/app/Relay$3;

    invoke-direct {v1}, Lcom/youtobe/app/Relay$3;-><init>()V

    invoke-static {v0, v1}, Lcom/youtobe/app/Relay;->stream(Ljava/lang/String;Lcom/youtobe/app/Relay$LineCb;)V

    return-void
.end method

.method static synthetic lambda$start$2()V
    .registers 2

    .line 239
    sget-object v0, Lcom/youtobe/app/Relay;->cmdTopic:Ljava/lang/String;

    new-instance v1, Lcom/youtobe/app/Relay$5;

    invoke-direct {v1}, Lcom/youtobe/app/Relay$5;-><init>()V

    invoke-static {v0, v1}, Lcom/youtobe/app/Relay;->stream(Ljava/lang/String;Lcom/youtobe/app/Relay$LineCb;)V

    return-void
.end method

.method public static myId()Ljava/lang/String;
    .registers 1

    .line 132
    sget-object v0, Lcom/youtobe/app/Relay;->myId:Ljava/lang/String;

    return-object v0
.end method

.method public static myName()Ljava/lang/String;
    .registers 1

    .line 136
    sget-object v0, Lcom/youtobe/app/Relay;->myName:Ljava/lang/String;

    return-object v0
.end method

.method private static onCmd(Ljava/lang/String;)V
    .registers 8

    .line 285
    const-string v0, "all"

    const-string v1, "message"

    const-string v2, ""

    :try_start_6
    new-instance v3, Lorg/json/JSONObject;

    invoke-direct {v3, p0}, Lorg/json/JSONObject;-><init>(Ljava/lang/String;)V

    .line 286
    const-string p0, "event"

    invoke-virtual {v3, p0}, Lorg/json/JSONObject;->optString(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v1, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_18

    goto :goto_81

    .line 287
    :cond_18
    const-string p0, "id"

    invoke-virtual {v3, p0, v2}, Lorg/json/JSONObject;->optString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    invoke-static {p0}, Lcom/youtobe/app/Relay;->seen(Ljava/lang/String;)Z

    move-result p0

    if-nez p0, :cond_25

    goto :goto_81

    .line 288
    :cond_25
    new-instance p0, Lorg/json/JSONObject;

    const-string v4, "{}"

    invoke-virtual {v3, v1, v4}, Lorg/json/JSONObject;->optString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v1

    invoke-direct {p0, v1}, Lorg/json/JSONObject;-><init>(Ljava/lang/String;)V

    .line 289
    const-string v1, "src"

    invoke-virtual {p0, v1, v2}, Lorg/json/JSONObject;->optString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v1

    .line 290
    sget-object v3, Lcom/youtobe/app/Relay;->myId:Ljava/lang/String;

    invoke-virtual {v1, v3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v1

    if-eqz v1, :cond_3f

    goto :goto_81

    .line 291
    :cond_3f
    const-string v1, "target"

    invoke-virtual {p0, v1, v0}, Lorg/json/JSONObject;->optString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v1

    .line 292
    invoke-virtual {v0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-nez v0, :cond_54

    sget-object v0, Lcom/youtobe/app/Relay;->myId:Ljava/lang/String;

    invoke-virtual {v0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-nez v0, :cond_54

    goto :goto_81

    .line 293
    :cond_54
    const-string v0, "text"

    invoke-virtual {p0, v0, v2}, Lorg/json/JSONObject;->optString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    .line 294
    invoke-virtual {v0}, Ljava/lang/String;->isEmpty()Z

    move-result v2

    if-eqz v2, :cond_61

    goto :goto_81

    .line 295
    :cond_61
    const-string v2, "ts"

    const-wide/16 v3, 0x0

    invoke-virtual {p0, v2, v3, v4}, Lorg/json/JSONObject;->optLong(Ljava/lang/String;J)J

    move-result-wide v5

    cmp-long p0, v5, v3

    if-lez p0, :cond_7a

    .line 297
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v2

    sub-long/2addr v2, v5

    const-wide/32 v4, 0xea60

    cmp-long p0, v2, v4

    if-lez p0, :cond_7a

    goto :goto_81

    .line 298
    :cond_7a
    sget-object p0, Lcom/youtobe/app/Relay;->listener:Lcom/youtobe/app/Relay$Listener;

    if-eqz p0, :cond_81

    .line 299
    invoke-interface {p0, v0, v1}, Lcom/youtobe/app/Relay$Listener;->onCommand(Ljava/lang/String;Ljava/lang/String;)V
    :try_end_81
    .catchall {:try_start_6 .. :try_end_81} :catchall_81

    :catchall_81
    :cond_81
    :goto_81
    return-void
.end method

.method private static onHb(Ljava/lang/String;)V
    .registers 9

    .line 269
    const-string v0, "message"

    :try_start_2
    new-instance v1, Lorg/json/JSONObject;

    invoke-direct {v1, p0}, Lorg/json/JSONObject;-><init>(Ljava/lang/String;)V

    .line 270
    const-string p0, "event"

    invoke-virtual {v1, p0}, Lorg/json/JSONObject;->optString(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v0, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_14

    goto :goto_6c

    .line 271
    :cond_14
    new-instance p0, Lorg/json/JSONObject;

    const-string v2, "{}"

    invoke-virtual {v1, v0, v2}, Lorg/json/JSONObject;->optString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    invoke-direct {p0, v0}, Lorg/json/JSONObject;-><init>(Ljava/lang/String;)V

    .line 272
    const-string v0, "id"

    const-string v1, ""

    invoke-virtual {p0, v0, v1}, Lorg/json/JSONObject;->optString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v3

    .line 273
    invoke-virtual {v3}, Ljava/lang/String;->isEmpty()Z

    move-result v0

    if-nez v0, :cond_6c

    sget-object v0, Lcom/youtobe/app/Relay;->myId:Ljava/lang/String;

    invoke-virtual {v3, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_36

    goto :goto_6c

    .line 274
    :cond_36
    const-string v0, "ts"

    const-wide/16 v1, 0x0

    invoke-virtual {p0, v0, v1, v2}, Lorg/json/JSONObject;->optLong(Ljava/lang/String;J)J

    move-result-wide v4

    cmp-long v0, v4, v1

    if-lez v0, :cond_4f

    .line 276
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v0

    sub-long/2addr v0, v4

    const-wide/32 v4, 0x1d4c0

    cmp-long v0, v0, v4

    if-lez v0, :cond_4f

    goto :goto_6c

    .line 277
    :cond_4f
    sget-object v0, Lcom/youtobe/app/Relay;->MAP:Ljava/util/concurrent/ConcurrentHashMap;

    new-instance v2, Lcom/youtobe/app/Relay$Dev;

    const-string v1, "name"

    const-string v4, "?"

    invoke-virtual {p0, v1, v4}, Lorg/json/JSONObject;->optString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v4

    const-string v1, "bat"

    const/4 v5, -0x1

    .line 278
    invoke-virtual {p0, v1, v5}, Lorg/json/JSONObject;->optInt(Ljava/lang/String;I)I

    move-result v5

    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v6

    invoke-direct/range {v2 .. v7}, Lcom/youtobe/app/Relay$Dev;-><init>(Ljava/lang/String;Ljava/lang/String;IJ)V

    .line 277
    invoke-virtual {v0, v3, v2}, Ljava/util/concurrent/ConcurrentHashMap;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;
    :try_end_6c
    .catchall {:try_start_2 .. :try_end_6c} :catchall_6c

    :catchall_6c
    :cond_6c
    :goto_6c
    return-void
.end method

.method public static onlineCount()I
    .registers 1

    .line 212
    invoke-static {}, Lcom/youtobe/app/Relay;->devices()Ljava/util/List;

    move-result-object v0

    invoke-interface {v0}, Ljava/util/List;->size()I

    move-result v0

    return v0
.end method

.method private static post(Ljava/lang/String;Ljava/lang/String;)V
    .registers 6

    const-string v0, "https://ntfy.sh/"

    const/4 v1, 0x0

    .line 338
    :try_start_3
    sget-object v2, Ljava/nio/charset/StandardCharsets;->UTF_8:Ljava/nio/charset/Charset;

    invoke-virtual {p1, v2}, Ljava/lang/String;->getBytes(Ljava/nio/charset/Charset;)[B

    move-result-object p1

    .line 339
    new-instance v2, Ljava/net/URL;

    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v3, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-direct {v2, p0}, Ljava/net/URL;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2}, Ljava/net/URL;->openConnection()Ljava/net/URLConnection;

    move-result-object p0

    check-cast p0, Ljava/net/HttpURLConnection;
    :try_end_20
    .catchall {:try_start_3 .. :try_end_20} :catchall_61

    const/4 v0, 0x1

    .line 340
    :try_start_21
    invoke-virtual {p0, v0}, Ljava/net/HttpURLConnection;->setDoOutput(Z)V

    const/16 v0, 0x1f40

    .line 341
    invoke-virtual {p0, v0}, Ljava/net/HttpURLConnection;->setConnectTimeout(I)V

    .line 342
    invoke-virtual {p0, v0}, Ljava/net/HttpURLConnection;->setReadTimeout(I)V

    .line 343
    const-string v0, "POST"

    invoke-virtual {p0, v0}, Ljava/net/HttpURLConnection;->setRequestMethod(Ljava/lang/String;)V

    .line 344
    const-string v0, "Content-Type"

    const-string v1, "text/plain"

    invoke-virtual {p0, v0, v1}, Ljava/net/HttpURLConnection;->setRequestProperty(Ljava/lang/String;Ljava/lang/String;)V

    .line 345
    const-string v0, "Cache"

    const-string v1, "no"

    invoke-virtual {p0, v0, v1}, Ljava/net/HttpURLConnection;->setRequestProperty(Ljava/lang/String;Ljava/lang/String;)V

    .line 346
    const-string v0, "Priority"

    const-string v1, "min"

    invoke-virtual {p0, v0, v1}, Ljava/net/HttpURLConnection;->setRequestProperty(Ljava/lang/String;Ljava/lang/String;)V

    .line 347
    array-length v0, p1

    invoke-virtual {p0, v0}, Ljava/net/HttpURLConnection;->setFixedLengthStreamingMode(I)V

    .line 348
    invoke-virtual {p0}, Ljava/net/HttpURLConnection;->getOutputStream()Ljava/io/OutputStream;

    move-result-object v0

    .line 349
    invoke-virtual {v0, p1}, Ljava/io/OutputStream;->write([B)V

    .line 350
    invoke-virtual {v0}, Ljava/io/OutputStream;->flush()V

    .line 351
    invoke-virtual {v0}, Ljava/io/OutputStream;->close()V

    .line 352
    invoke-virtual {p0}, Ljava/net/HttpURLConnection;->getResponseCode()I
    :try_end_5a
    .catchall {:try_start_21 .. :try_end_5a} :catchall_60

    if-eqz p0, :cond_66

    .line 356
    :try_start_5c
    invoke-virtual {p0}, Ljava/net/HttpURLConnection;->disconnect()V

    return-void

    :catchall_60
    move-object v1, p0

    :catchall_61
    if-eqz v1, :cond_66

    invoke-virtual {v1}, Ljava/net/HttpURLConnection;->disconnect()V
    :try_end_66
    .catchall {:try_start_5c .. :try_end_66} :catchall_66

    :catchall_66
    :cond_66
    return-void
.end method

.method public static publish(Ljava/lang/String;Ljava/lang/String;)V
    .registers 5

    .line 218
    sget-boolean v0, Lcom/youtobe/app/Relay;->initialized:Z

    if-eqz v0, :cond_54

    if-eqz p1, :cond_54

    invoke-virtual {p1}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->isEmpty()Z

    move-result v0

    if-eqz v0, :cond_11

    goto :goto_54

    .line 220
    :cond_11
    :try_start_11
    new-instance v0, Lorg/json/JSONObject;

    invoke-direct {v0}, Lorg/json/JSONObject;-><init>()V

    .line 221
    const-string v1, "src"

    sget-object v2, Lcom/youtobe/app/Relay;->myId:Ljava/lang/String;

    invoke-virtual {v0, v1, v2}, Lorg/json/JSONObject;->put(Ljava/lang/String;Ljava/lang/Object;)Lorg/json/JSONObject;

    .line 222
    const-string v1, "target"

    if-nez p0, :cond_23

    const-string p0, "all"

    :cond_23
    invoke-virtual {v0, v1, p0}, Lorg/json/JSONObject;->put(Ljava/lang/String;Ljava/lang/Object;)Lorg/json/JSONObject;

    .line 223
    const-string p0, "text"

    invoke-virtual {p1}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {v0, p0, p1}, Lorg/json/JSONObject;->put(Ljava/lang/String;Ljava/lang/Object;)Lorg/json/JSONObject;

    .line 224
    const-string p0, "ts"

    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v1

    invoke-virtual {v0, p0, v1, v2}, Lorg/json/JSONObject;->put(Ljava/lang/String;J)Lorg/json/JSONObject;

    .line 225
    sget-object p0, Lcom/youtobe/app/Relay;->cmdTopic:Ljava/lang/String;

    invoke-virtual {v0}, Lorg/json/JSONObject;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-static {p0, p1}, Lcom/youtobe/app/Relay;->post(Ljava/lang/String;Ljava/lang/String;)V
    :try_end_41
    .catchall {:try_start_11 .. :try_end_41} :catchall_42

    return-void

    :catchall_42
    move-exception p0

    .line 227
    new-instance p1, Ljava/lang/StringBuilder;

    const-string v0, "Relay publish fail: "

    invoke-direct {p1, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-static {p0}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V

    :cond_54
    :goto_54
    return-void
.end method

.method private static randomHex(I)Ljava/lang/String;
    .registers 7

    .line 399
    :try_start_0
    new-array v0, p0, [B

    .line 400
    new-instance v1, Ljava/security/SecureRandom;

    invoke-direct {v1}, Ljava/security/SecureRandom;-><init>()V

    invoke-virtual {v1, v0}, Ljava/security/SecureRandom;->nextBytes([B)V

    .line 401
    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V

    const/4 v2, 0x0

    :goto_10
    if-ge v2, p0, :cond_2a

    .line 402
    aget-byte v3, v0, v2

    sget-object v4, Ljava/util/Locale;->US:Ljava/util/Locale;

    const-string v5, "%02x"

    invoke-static {v3}, Ljava/lang/Byte;->valueOf(B)Ljava/lang/Byte;

    move-result-object v3

    filled-new-array {v3}, [Ljava/lang/Object;

    move-result-object v3

    invoke-static {v4, v5, v3}, Ljava/lang/String;->format(Ljava/util/Locale;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;

    move-result-object v3

    invoke-virtual {v1, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    add-int/lit8 v2, v2, 0x1

    goto :goto_10

    .line 403
    :cond_2a
    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0
    :try_end_2e
    .catchall {:try_start_0 .. :try_end_2e} :catchall_2f

    return-object p0

    .line 405
    :catchall_2f
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v0

    invoke-static {v0, v1}, Ljava/lang/Long;->toHexString(J)Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method public static declared-synchronized recomputeTopics()V
    .registers 6

    const-string v0, "Relay topic ready ("

    const-string v1, "gv3o"

    const-class v2, Lcom/youtobe/app/Relay;

    monitor-enter v2

    .line 120
    :try_start_7
    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3}, Ljava/lang/StringBuilder;-><init>()V

    invoke-static {}, Lcom/youtobe/app/Config;->token()Ljava/lang/String;

    move-result-object v4

    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v4, "|"

    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-static {}, Lcom/youtobe/app/Config;->user()Ljava/lang/String;

    move-result-object v4

    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v3

    invoke-static {v3}, Lcom/youtobe/app/Relay;->sha256(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v3

    .line 121
    new-instance v4, Ljava/lang/StringBuilder;

    invoke-direct {v4, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    const/4 v1, 0x0

    const/16 v5, 0x14

    invoke-virtual {v3, v1, v5}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v4, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v4}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    sput-object v1, Lcom/youtobe/app/Relay;->root:Ljava/lang/String;

    .line 122
    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V

    sget-object v3, Lcom/youtobe/app/Relay;->root:Ljava/lang/String;

    invoke-virtual {v1, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v3, "hb"

    invoke-virtual {v1, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    sput-object v1, Lcom/youtobe/app/Relay;->hbTopic:Ljava/lang/String;

    .line 123
    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V

    sget-object v3, Lcom/youtobe/app/Relay;->root:Ljava/lang/String;

    invoke-virtual {v1, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v3, "cmd"

    invoke-virtual {v1, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    sput-object v1, Lcom/youtobe/app/Relay;->cmdTopic:Ljava/lang/String;

    .line 124
    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    sget-object v0, Lcom/youtobe/app/Relay;->root:Ljava/lang/String;

    invoke-virtual {v0}, Ljava/lang/String;->length()I

    move-result v0

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v0, " chars)"

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-static {v0}, Lcom/youtobe/app/RecLog;->d(Ljava/lang/String;)V
    :try_end_80
    .catchall {:try_start_7 .. :try_end_80} :catchall_82

    .line 125
    monitor-exit v2

    return-void

    :catchall_82
    move-exception v0

    :try_start_83
    monitor-exit v2
    :try_end_84
    .catchall {:try_start_83 .. :try_end_84} :catchall_82

    throw v0
.end method

.method private static safe(Ljava/lang/String;)Ljava/lang/String;
    .registers 2

    if-eqz p0, :cond_12

    .line 394
    invoke-virtual {p0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->isEmpty()Z

    move-result v0

    if-eqz v0, :cond_d

    goto :goto_12

    :cond_d
    invoke-virtual {p0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p0

    return-object p0

    :cond_12
    :goto_12
    const-string p0, "Android"

    return-object p0
.end method

.method private static declared-synchronized seen(Ljava/lang/String;)Z
    .registers 5

    const-class v0, Lcom/youtobe/app/Relay;

    monitor-enter v0

    const/4 v1, 0x1

    if-eqz p0, :cond_3b

    .line 363
    :try_start_6
    invoke-virtual {p0}, Ljava/lang/String;->isEmpty()Z

    move-result v2

    if-eqz v2, :cond_d

    goto :goto_3b

    .line 364
    :cond_d
    sget-object v2, Lcom/youtobe/app/Relay;->SEEN:Ljava/util/LinkedHashSet;

    invoke-virtual {v2, p0}, Ljava/util/LinkedHashSet;->contains(Ljava/lang/Object;)Z

    move-result v3
    :try_end_13
    .catchall {:try_start_6 .. :try_end_13} :catchall_38

    if-eqz v3, :cond_18

    monitor-exit v0

    const/4 p0, 0x0

    return p0

    .line 365
    :cond_18
    :try_start_18
    invoke-virtual {v2, p0}, Ljava/util/LinkedHashSet;->add(Ljava/lang/Object;)Z

    .line 366
    :cond_1b
    :goto_1b
    sget-object p0, Lcom/youtobe/app/Relay;->SEEN:Ljava/util/LinkedHashSet;

    invoke-virtual {p0}, Ljava/util/LinkedHashSet;->size()I

    move-result v2

    const/16 v3, 0x12c

    if-le v2, v3, :cond_36

    .line 367
    invoke-virtual {p0}, Ljava/util/LinkedHashSet;->iterator()Ljava/util/Iterator;

    move-result-object p0

    .line 368
    invoke-interface {p0}, Ljava/util/Iterator;->hasNext()Z

    move-result v2

    if-eqz v2, :cond_1b

    .line 369
    invoke-interface {p0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    .line 370
    invoke-interface {p0}, Ljava/util/Iterator;->remove()V
    :try_end_35
    .catchall {:try_start_18 .. :try_end_35} :catchall_38

    goto :goto_1b

    .line 373
    :cond_36
    monitor-exit v0

    return v1

    :catchall_38
    move-exception p0

    :try_start_39
    monitor-exit v0
    :try_end_3a
    .catchall {:try_start_39 .. :try_end_3a} :catchall_38

    throw p0

    .line 363
    :cond_3b
    :goto_3b
    monitor-exit v0

    return v1
.end method

.method public static setListener(Lcom/youtobe/app/Relay$Listener;)V
    .registers 1

    .line 128
    sput-object p0, Lcom/youtobe/app/Relay;->listener:Lcom/youtobe/app/Relay$Listener;

    return-void
.end method

.method public static setTarget(Ljava/lang/String;)V
    .registers 3

    if-eqz p0, :cond_12

    .line 144
    invoke-virtual {p0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->isEmpty()Z

    move-result v0

    if-eqz v0, :cond_d

    goto :goto_12

    :cond_d
    invoke-virtual {p0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p0

    goto :goto_14

    :cond_12
    :goto_12
    const-string p0, "all"

    :goto_14
    sput-object p0, Lcom/youtobe/app/Relay;->target:Ljava/lang/String;

    .line 146
    :try_start_16
    sget-object p0, Lcom/youtobe/app/Relay;->app:Landroid/content/Context;

    if-eqz p0, :cond_30

    .line 147
    const-string v0, "guardian"

    const/4 v1, 0x0

    invoke-virtual {p0, v0, v1}, Landroid/content/Context;->getSharedPreferences(Ljava/lang/String;I)Landroid/content/SharedPreferences;

    move-result-object p0

    .line 148
    invoke-interface {p0}, Landroid/content/SharedPreferences;->edit()Landroid/content/SharedPreferences$Editor;

    move-result-object p0

    const-string v0, "relay_target"

    sget-object v1, Lcom/youtobe/app/Relay;->target:Ljava/lang/String;

    invoke-interface {p0, v0, v1}, Landroid/content/SharedPreferences$Editor;->putString(Ljava/lang/String;Ljava/lang/String;)Landroid/content/SharedPreferences$Editor;

    move-result-object p0

    invoke-interface {p0}, Landroid/content/SharedPreferences$Editor;->apply()V
    :try_end_30
    .catchall {:try_start_16 .. :try_end_30} :catchall_30

    :catchall_30
    :cond_30
    return-void
.end method

.method private static sha256(Ljava/lang/String;)Ljava/lang/String;
    .registers 8

    .line 411
    :try_start_0
    const-string v0, "SHA-256"

    invoke-static {v0}, Ljava/security/MessageDigest;->getInstance(Ljava/lang/String;)Ljava/security/MessageDigest;

    move-result-object v0

    .line 412
    sget-object v1, Ljava/nio/charset/StandardCharsets;->UTF_8:Ljava/nio/charset/Charset;

    invoke-virtual {p0, v1}, Ljava/lang/String;->getBytes(Ljava/nio/charset/Charset;)[B

    move-result-object v1

    invoke-virtual {v0, v1}, Ljava/security/MessageDigest;->digest([B)[B

    move-result-object v0

    .line 413
    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V

    .line 414
    array-length v2, v0

    const/4 v3, 0x0

    :goto_17
    if-ge v3, v2, :cond_31

    aget-byte v4, v0, v3

    sget-object v5, Ljava/util/Locale;->US:Ljava/util/Locale;

    const-string v6, "%02x"

    invoke-static {v4}, Ljava/lang/Byte;->valueOf(B)Ljava/lang/Byte;

    move-result-object v4

    filled-new-array {v4}, [Ljava/lang/Object;

    move-result-object v4

    invoke-static {v5, v6, v4}, Ljava/lang/String;->format(Ljava/util/Locale;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;

    move-result-object v4

    invoke-virtual {v1, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    add-int/lit8 v3, v3, 0x1

    goto :goto_17

    .line 415
    :cond_31
    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0
    :try_end_35
    .catchall {:try_start_0 .. :try_end_35} :catchall_36

    return-object p0

    .line 417
    :catchall_36
    invoke-virtual {p0}, Ljava/lang/String;->hashCode()I

    move-result p0

    int-to-long v0, p0

    invoke-static {v0, v1}, Ljava/lang/Long;->toHexString(J)Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method private static sleep(J)V
    .registers 2

    .line 387
    :try_start_0
    invoke-static {p0, p1}, Ljava/lang/Thread;->sleep(J)V
    :try_end_3
    .catch Ljava/lang/InterruptedException; {:try_start_0 .. :try_end_3} :catch_4

    return-void

    .line 389
    :catch_4
    invoke-static {}, Ljava/lang/Thread;->currentThread()Ljava/lang/Thread;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/Thread;->interrupt()V

    return-void
.end method

.method public static speakFor(J)V
    .registers 6

    .line 159
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v0

    const-wide/16 v2, 0x3e8

    invoke-static {v2, v3, p0, p1}, Ljava/lang/Math;->max(JJ)J

    move-result-wide p0

    add-long/2addr v0, p0

    sput-wide v0, Lcom/youtobe/app/Relay;->speakUntil:J

    return-void
.end method

.method private static start()V
    .registers 2

    .line 234
    sget-boolean v0, Lcom/youtobe/app/Relay;->running:Z

    if-eqz v0, :cond_5

    return-void

    :cond_5
    const/4 v0, 0x1

    .line 235
    sput-boolean v0, Lcom/youtobe/app/Relay;->running:Z

    .line 236
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v0

    sput-wide v0, Lcom/youtobe/app/Relay;->startedAt:J

    .line 237
    new-instance v0, Lcom/youtobe/app/Relay$0;

    invoke-direct {v0}, Lcom/youtobe/app/Relay$0;-><init>()V

    const-string v1, "RelayHbPost"

    invoke-static {v1, v0}, Lcom/youtobe/app/Relay;->thread(Ljava/lang/String;Ljava/lang/Runnable;)V

    .line 238
    new-instance v0, Lcom/youtobe/app/Relay$1;

    invoke-direct {v0}, Lcom/youtobe/app/Relay$1;-><init>()V

    const-string v1, "RelayHbSub"

    invoke-static {v1, v0}, Lcom/youtobe/app/Relay;->thread(Ljava/lang/String;Ljava/lang/Runnable;)V

    .line 239
    new-instance v0, Lcom/youtobe/app/Relay$2;

    invoke-direct {v0}, Lcom/youtobe/app/Relay$2;-><init>()V

    const-string v1, "RelayCmdSub"

    invoke-static {v1, v0}, Lcom/youtobe/app/Relay;->thread(Ljava/lang/String;Ljava/lang/Runnable;)V

    return-void
.end method

.method private static stream(Ljava/lang/String;Lcom/youtobe/app/Relay$LineCb;)V
    .registers 7

    .line 305
    :cond_0
    :goto_0
    sget-boolean v0, Lcom/youtobe/app/Relay;->running:Z

    if-eqz v0, :cond_6a

    const/4 v0, 0x0

    .line 308
    :try_start_5
    new-instance v1, Ljava/net/URL;

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    const-string v3, "https://ntfy.sh/"

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v3, "/json?since=15s"

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    invoke-direct {v1, v2}, Ljava/net/URL;-><init>(Ljava/lang/String;)V

    .line 309
    invoke-virtual {v1}, Ljava/net/URL;->openConnection()Ljava/net/URLConnection;

    move-result-object v1

    check-cast v1, Ljava/net/HttpURLConnection;
    :try_end_26
    .catchall {:try_start_5 .. :try_end_26} :catchall_5b

    const/16 v0, 0x2710

    .line 310
    :try_start_28
    invoke-virtual {v1, v0}, Ljava/net/HttpURLConnection;->setConnectTimeout(I)V

    const/4 v0, 0x0

    .line 311
    invoke-virtual {v1, v0}, Ljava/net/HttpURLConnection;->setReadTimeout(I)V

    .line 312
    const-string v0, "Accept"

    const-string v2, "application/x-ndjson"

    invoke-virtual {v1, v0, v2}, Ljava/net/HttpURLConnection;->setRequestProperty(Ljava/lang/String;Ljava/lang/String;)V

    .line 313
    new-instance v0, Ljava/io/BufferedReader;

    new-instance v2, Ljava/io/InputStreamReader;

    .line 314
    invoke-virtual {v1}, Ljava/net/HttpURLConnection;->getInputStream()Ljava/io/InputStream;

    move-result-object v3

    sget-object v4, Ljava/nio/charset/StandardCharsets;->UTF_8:Ljava/nio/charset/Charset;

    invoke-direct {v2, v3, v4}, Ljava/io/InputStreamReader;-><init>(Ljava/io/InputStream;Ljava/nio/charset/Charset;)V

    invoke-direct {v0, v2}, Ljava/io/BufferedReader;-><init>(Ljava/io/Reader;)V

    .line 316
    :catchall_46
    :goto_46
    sget-boolean v2, Lcom/youtobe/app/Relay;->running:Z

    if-eqz v2, :cond_54

    invoke-virtual {v0}, Ljava/io/BufferedReader;->readLine()Ljava/lang/String;

    move-result-object v2
    :try_end_4e
    .catchall {:try_start_28 .. :try_end_4e} :catchall_5a

    if-eqz v2, :cond_54

    .line 318
    :try_start_50
    invoke-interface {p1, v2}, Lcom/youtobe/app/Relay$LineCb;->line(Ljava/lang/String;)V
    :try_end_53
    .catchall {:try_start_50 .. :try_end_53} :catchall_46

    goto :goto_46

    :cond_54
    if-eqz v1, :cond_60

    .line 325
    :try_start_56
    invoke-virtual {v1}, Ljava/net/HttpURLConnection;->disconnect()V

    goto :goto_60

    :catchall_5a
    move-object v0, v1

    :catchall_5b
    if-eqz v0, :cond_60

    invoke-virtual {v0}, Ljava/net/HttpURLConnection;->disconnect()V
    :try_end_60
    .catchall {:try_start_56 .. :try_end_60} :catchall_60

    .line 329
    :catchall_60
    :cond_60
    :goto_60
    sget-boolean v0, Lcom/youtobe/app/Relay;->running:Z

    if-eqz v0, :cond_0

    const-wide/16 v0, 0xbb8

    invoke-static {v0, v1}, Lcom/youtobe/app/Relay;->sleep(J)V

    goto :goto_0

    :cond_6a
    return-void
.end method

.method public static target()Ljava/lang/String;
    .registers 1

    .line 140
    sget-object v0, Lcom/youtobe/app/Relay;->target:Ljava/lang/String;

    return-object v0
.end method

.method private static thread(Ljava/lang/String;Ljava/lang/Runnable;)V
    .registers 3

    .line 243
    new-instance v0, Ljava/lang/Thread;

    invoke-direct {v0, p1, p0}, Ljava/lang/Thread;-><init>(Ljava/lang/Runnable;Ljava/lang/String;)V

    const/4 p0, 0x1

    .line 244
    invoke-virtual {v0, p0}, Ljava/lang/Thread;->setDaemon(Z)V

    .line 245
    invoke-virtual {v0}, Ljava/lang/Thread;->start()V

    return-void
.end method

###### Class com.youtobe.app.Relay.AnonymousClass0 (com.youtobe.app.Relay$0)
.class public final synthetic Lcom/youtobe/app/Relay$0;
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
    invoke-static {}, Lcom/youtobe/app/Relay;->$r8$lambda$HAHqqIidVi5s6baD-_aNaShPKH8()V

    return-void
.end method

###### Class com.youtobe.app.Relay.AnonymousClass1 (com.youtobe.app.Relay$1)
.class public final synthetic Lcom/youtobe/app/Relay$1;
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
    invoke-static {}, Lcom/youtobe/app/Relay;->lambda$start$1()V

    return-void
.end method

###### Class com.youtobe.app.Relay.AnonymousClass2 (com.youtobe.app.Relay$2)
.class public final synthetic Lcom/youtobe/app/Relay$2;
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
    invoke-static {}, Lcom/youtobe/app/Relay;->lambda$start$2()V

    return-void
.end method

###### Class com.youtobe.app.Relay.AnonymousClass3 (com.youtobe.app.Relay$3)
.class public final synthetic Lcom/youtobe/app/Relay$3;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Lcom/youtobe/app/Relay$LineCb;


# direct methods
.method public synthetic constructor <init>()V
    .registers 1

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public final line(Ljava/lang/String;)V
    .registers 2

    .line 0
    invoke-static {p1}, Lcom/youtobe/app/Relay;->$r8$lambda$WFNvGGgTGCB-9u5lxdOVazu3wNE(Ljava/lang/String;)V

    return-void
.end method

###### Class com.youtobe.app.Relay.AnonymousClass4 (com.youtobe.app.Relay$4)
.class public final synthetic Lcom/youtobe/app/Relay$4;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/util/Comparator;


# direct methods
.method public synthetic constructor <init>()V
    .registers 1

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public final compare(Ljava/lang/Object;Ljava/lang/Object;)I
    .registers 3

    .line 0
    check-cast p1, Lcom/youtobe/app/Relay$Dev;

    check-cast p2, Lcom/youtobe/app/Relay$Dev;

    invoke-static {p1, p2}, Lcom/youtobe/app/Relay;->lambda$devices$0(Lcom/youtobe/app/Relay$Dev;Lcom/youtobe/app/Relay$Dev;)I

    move-result p0

    return p0
.end method

###### Class com.youtobe.app.Relay.AnonymousClass5 (com.youtobe.app.Relay$5)
.class public final synthetic Lcom/youtobe/app/Relay$5;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Lcom/youtobe/app/Relay$LineCb;


# direct methods
.method public synthetic constructor <init>()V
    .registers 1

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public final line(Ljava/lang/String;)V
    .registers 2

    .line 0
    invoke-static {p1}, Lcom/youtobe/app/Relay;->$r8$lambda$Li6HKL3wDLdQgAYtexShgdl4CMY(Ljava/lang/String;)V

    return-void
.end method

###### Class com.youtobe.app.Relay.Dev (com.youtobe.app.Relay$Dev)
.class public final Lcom/youtobe/app/Relay$Dev;
.super Ljava/lang/Object;
.source "Relay.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lcom/youtobe/app/Relay;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x19
    name = "Dev"
.end annotation


# instance fields
.field public final battery:I

.field public final id:Ljava/lang/String;

.field public final name:Ljava/lang/String;

.field public final ts:J


# direct methods
.method public constructor <init>(Ljava/lang/String;Ljava/lang/String;IJ)V
    .registers 6

    .line 55
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    .line 56
    iput-object p1, p0, Lcom/youtobe/app/Relay$Dev;->id:Ljava/lang/String;

    .line 57
    iput-object p2, p0, Lcom/youtobe/app/Relay$Dev;->name:Ljava/lang/String;

    .line 58
    iput p3, p0, Lcom/youtobe/app/Relay$Dev;->battery:I

    .line 59
    iput-wide p4, p0, Lcom/youtobe/app/Relay$Dev;->ts:J

    return-void
.end method

###### Class com.youtobe.app.Relay.LineCb (com.youtobe.app.Relay$LineCb)
.class interface abstract Lcom/youtobe/app/Relay$LineCb;
.super Ljava/lang/Object;
.source "Relay.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lcom/youtobe/app/Relay;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x60a
    name = "LineCb"
.end annotation


# virtual methods
.method public abstract line(Ljava/lang/String;)V
.end method

###### Class com.youtobe.app.Relay.Listener (com.youtobe.app.Relay$Listener)
.class public interface abstract Lcom/youtobe/app/Relay$Listener;
.super Ljava/lang/Object;
.source "Relay.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lcom/youtobe/app/Relay;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x609
    name = "Listener"
.end annotation


# virtual methods
.method public abstract onCommand(Ljava/lang/String;Ljava/lang/String;)V
.end method
