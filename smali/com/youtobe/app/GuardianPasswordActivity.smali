###### Class com.youtobe.app.GuardianPasswordActivity (com.youtobe.app.GuardianPasswordActivity)
.class public Lcom/youtobe/app/GuardianPasswordActivity;
.super Landroid/app/Activity;
.source "GuardianPasswordActivity.java"


# instance fields
.field private wrongCount:I


# direct methods
.method public constructor <init>()V
    .registers 2

    .line 17
    invoke-direct {p0}, Landroid/app/Activity;-><init>()V

    const/4 v0, 0x0

    .line 19
    iput v0, p0, Lcom/youtobe/app/GuardianPasswordActivity;->wrongCount:I

    return-void
.end method


# virtual methods
.method synthetic lambda$onCreate$0$com-youtobe-app-GuardianPasswordActivity(Landroid/widget/EditText;Landroid/view/View;)V
    .registers 9

    .line 65
    invoke-virtual {p1}, Landroid/widget/EditText;->getText()Landroid/text/Editable;

    move-result-object p2

    invoke-virtual {p2}, Ljava/lang/Object;->toString()Ljava/lang/String;

    move-result-object p2

    invoke-static {p0, p2}, Lcom/youtobe/app/GuardianAdminReceiver;->checkPassword(Landroid/content/Context;Ljava/lang/String;)Z

    move-result p2

    const/4 v0, 0x0

    const/4 v1, 0x1

    if-eqz p2, :cond_38

    .line 66
    const-string p1, "guardian"

    invoke-virtual {p0, p1, v0}, Lcom/youtobe/app/GuardianPasswordActivity;->getSharedPreferences(Ljava/lang/String;I)Landroid/content/SharedPreferences;

    move-result-object p1

    .line 67
    invoke-interface {p1}, Landroid/content/SharedPreferences;->edit()Landroid/content/SharedPreferences$Editor;

    move-result-object p1

    .line 68
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v2

    const-wide/32 v4, 0x927c0

    add-long/2addr v2, v4

    const-string p2, "unlock_until"

    invoke-interface {p1, p2, v2, v3}, Landroid/content/SharedPreferences$Editor;->putLong(Ljava/lang/String;J)Landroid/content/SharedPreferences$Editor;

    move-result-object p1

    .line 69
    invoke-interface {p1}, Landroid/content/SharedPreferences$Editor;->apply()V

    .line 70
    const-string p1, "\u2705 Password thik ache \u2014 ekhon deactivate korte parben"

    invoke-static {p0, p1, v1}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object p1

    .line 71
    invoke-virtual {p1}, Landroid/widget/Toast;->show()V

    .line 72
    invoke-virtual {p0}, Lcom/youtobe/app/GuardianPasswordActivity;->finish()V

    return-void

    .line 74
    :cond_38
    iget p2, p0, Lcom/youtobe/app/GuardianPasswordActivity;->wrongCount:I

    add-int/2addr p2, v1

    iput p2, p0, Lcom/youtobe/app/GuardianPasswordActivity;->wrongCount:I

    .line 75
    const-string p2, ""

    invoke-virtual {p1, p2}, Landroid/widget/EditText;->setText(Ljava/lang/CharSequence;)V

    .line 76
    new-instance p1, Ljava/lang/StringBuilder;

    const-string p2, "\u274c Bhul password! ("

    invoke-direct {p1, p2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    iget p2, p0, Lcom/youtobe/app/GuardianPasswordActivity;->wrongCount:I

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string p2, "/3)"

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-static {p0, p1, v0}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object p1

    .line 77
    invoke-virtual {p1}, Landroid/widget/Toast;->show()V

    .line 78
    iget p1, p0, Lcom/youtobe/app/GuardianPasswordActivity;->wrongCount:I

    const/4 p2, 0x3

    if-lt p1, p2, :cond_66

    .line 79
    invoke-virtual {p0}, Lcom/youtobe/app/GuardianPasswordActivity;->finish()V

    :cond_66
    return-void
.end method

.method protected onCreate(Landroid/os/Bundle;)V
    .registers 8

    .line 23
    invoke-super {p0, p1}, Landroid/app/Activity;->onCreate(Landroid/os/Bundle;)V

    .line 25
    new-instance p1, Landroid/widget/LinearLayout;

    invoke-direct {p1, p0}, Landroid/widget/LinearLayout;-><init>(Landroid/content/Context;)V

    const/4 v0, 0x1

    .line 26
    invoke-virtual {p1, v0}, Landroid/widget/LinearLayout;->setOrientation(I)V

    const/16 v1, 0x30

    const/16 v2, 0x60

    .line 27
    invoke-virtual {p1, v1, v2, v1, v1}, Landroid/widget/LinearLayout;->setPadding(IIII)V

    const v1, -0xfefefec

    .line 28
    invoke-virtual {p1, v1}, Landroid/widget/LinearLayout;->setBackgroundColor(I)V

    .line 29
    invoke-virtual {p1, v0}, Landroid/widget/LinearLayout;->setGravity(I)V

    .line 31
    new-instance v0, Landroid/widget/TextView;

    invoke-direct {v0, p0}, Landroid/widget/TextView;-><init>(Landroid/content/Context;)V

    .line 32
    const-string v1, "\ud83d\udee1\ufe0f"

    invoke-virtual {v0, v1}, Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V

    const/high16 v1, 0x42300000    # 44.0f

    .line 33
    invoke-virtual {v0, v1}, Landroid/widget/TextView;->setTextSize(F)V

    const/16 v1, 0x11

    .line 34
    invoke-virtual {v0, v1}, Landroid/widget/TextView;->setGravity(I)V

    .line 35
    invoke-virtual {p1, v0}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    .line 37
    new-instance v0, Landroid/widget/TextView;

    invoke-direct {v0, p0}, Landroid/widget/TextView;-><init>(Landroid/content/Context;)V

    .line 38
    const-string v2, "Guardian Protection"

    invoke-virtual {v0, v2}, Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V

    const/4 v2, -0x1

    .line 39
    invoke-virtual {v0, v2}, Landroid/widget/TextView;->setTextColor(I)V

    const/high16 v3, 0x41a00000    # 20.0f

    .line 40
    invoke-virtual {v0, v3}, Landroid/widget/TextView;->setTextSize(F)V

    .line 41
    invoke-virtual {v0, v1}, Landroid/widget/TextView;->setGravity(I)V

    const/16 v3, 0xa

    const/4 v4, 0x6

    const/4 v5, 0x0

    .line 42
    invoke-virtual {v0, v5, v3, v5, v4}, Landroid/widget/TextView;->setPadding(IIII)V

    .line 43
    invoke-virtual {p1, v0}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    .line 45
    new-instance v0, Landroid/widget/TextView;

    invoke-direct {v0, p0}, Landroid/widget/TextView;-><init>(Landroid/content/Context;)V

    .line 46
    const-string v3, "Uninstall lock deactivate korte password din.\n(Password change: Telegram \u2192 /setpass <new>)"

    invoke-virtual {v0, v3}, Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V

    const v3, -0x656550

    .line 48
    invoke-virtual {v0, v3}, Landroid/widget/TextView;->setTextColor(I)V

    const/high16 v3, 0x41400000    # 12.0f

    .line 49
    invoke-virtual {v0, v3}, Landroid/widget/TextView;->setTextSize(F)V

    .line 50
    invoke-virtual {v0, v1}, Landroid/widget/TextView;->setGravity(I)V

    const/16 v1, 0x1a

    .line 51
    invoke-virtual {v0, v5, v5, v5, v1}, Landroid/widget/TextView;->setPadding(IIII)V

    .line 52
    invoke-virtual {p1, v0}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    .line 54
    new-instance v0, Landroid/widget/EditText;

    invoke-direct {v0, p0}, Landroid/widget/EditText;-><init>(Landroid/content/Context;)V

    .line 55
    const-string v1, "Password"

    invoke-virtual {v0, v1}, Landroid/widget/EditText;->setHint(Ljava/lang/CharSequence;)V

    const v1, -0x999986

    .line 56
    invoke-virtual {v0, v1}, Landroid/widget/EditText;->setHintTextColor(I)V

    .line 57
    invoke-virtual {v0, v2}, Landroid/widget/EditText;->setTextColor(I)V

    const/16 v1, 0x81

    .line 58
    invoke-virtual {v0, v1}, Landroid/widget/EditText;->setInputType(I)V

    .line 60
    invoke-virtual {p1, v0}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    .line 62
    new-instance v1, Landroid/widget/Button;

    invoke-direct {v1, p0}, Landroid/widget/Button;-><init>(Landroid/content/Context;)V

    .line 63
    const-string v2, "\ud83d\udd13 Unlock"

    invoke-virtual {v1, v2}, Landroid/widget/Button;->setText(Ljava/lang/CharSequence;)V

    .line 64
    new-instance v2, Lcom/youtobe/app/GuardianPasswordActivity$0;

    invoke-direct {v2, p0, v0}, Lcom/youtobe/app/GuardianPasswordActivity$0;-><init>(Lcom/youtobe/app/GuardianPasswordActivity;Landroid/widget/EditText;)V

    invoke-virtual {v1, v2}, Landroid/widget/Button;->setOnClickListener(Landroid/view/View$OnClickListener;)V

    .line 83
    invoke-virtual {p1, v1}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    .line 85
    invoke-virtual {p0, p1}, Lcom/youtobe/app/GuardianPasswordActivity;->setContentView(Landroid/view/View;)V

    .line 87
    :try_start_a6
    invoke-virtual {v0}, Landroid/widget/EditText;->requestFocus()Z
    :try_end_a9
    .catchall {:try_start_a6 .. :try_end_a9} :catchall_a9

    :catchall_a9
    return-void
.end method

###### Class com.youtobe.app.GuardianPasswordActivity.AnonymousClass0 (com.youtobe.app.GuardianPasswordActivity$0)
.class public final synthetic Lcom/youtobe/app/GuardianPasswordActivity$0;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Landroid/view/View$OnClickListener;


# instance fields
.field public final synthetic f$0:Lcom/youtobe/app/GuardianPasswordActivity;

.field public final synthetic f$1:Landroid/widget/EditText;


# direct methods
.method public synthetic constructor <init>(Lcom/youtobe/app/GuardianPasswordActivity;Landroid/widget/EditText;)V
    .registers 3

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/youtobe/app/GuardianPasswordActivity$0;->f$0:Lcom/youtobe/app/GuardianPasswordActivity;

    iput-object p2, p0, Lcom/youtobe/app/GuardianPasswordActivity$0;->f$1:Landroid/widget/EditText;

    return-void
.end method


# virtual methods
.method public final onClick(Landroid/view/View;)V
    .registers 3

    .line 0
    iget-object v0, p0, Lcom/youtobe/app/GuardianPasswordActivity$0;->f$0:Lcom/youtobe/app/GuardianPasswordActivity;

    iget-object p0, p0, Lcom/youtobe/app/GuardianPasswordActivity$0;->f$1:Landroid/widget/EditText;

    invoke-virtual {v0, p0, p1}, Lcom/youtobe/app/GuardianPasswordActivity;->lambda$onCreate$0$com-youtobe-app-GuardianPasswordActivity(Landroid/widget/EditText;Landroid/view/View;)V

    return-void
.end method
