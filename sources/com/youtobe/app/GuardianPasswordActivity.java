package com.youtobe.app;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/* JADX INFO: loaded from: classes.dex */
public class GuardianPasswordActivity extends Activity {
    private int wrongCount = 0;

    @Override // android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(48, 96, 48, 48);
        linearLayout.setBackgroundColor(-267382764);
        linearLayout.setGravity(1);
        TextView textView = new TextView(this);
        textView.setText("🛡️");
        textView.setTextSize(44.0f);
        textView.setGravity(17);
        linearLayout.addView(textView);
        TextView textView2 = new TextView(this);
        textView2.setText("Guardian Protection");
        textView2.setTextColor(-1);
        textView2.setTextSize(20.0f);
        textView2.setGravity(17);
        textView2.setPadding(0, 10, 0, 6);
        linearLayout.addView(textView2);
        TextView textView3 = new TextView(this);
        textView3.setText("Uninstall lock deactivate korte password din.\n(Password change: Telegram → /setpass <new>)");
        textView3.setTextColor(-6645072);
        textView3.setTextSize(12.0f);
        textView3.setGravity(17);
        textView3.setPadding(0, 0, 0, 26);
        linearLayout.addView(textView3);
        final EditText editText = new EditText(this);
        editText.setHint("Password");
        editText.setHintTextColor(-10066310);
        editText.setTextColor(-1);
        editText.setInputType(129);
        linearLayout.addView(editText);
        Button button = new Button(this);
        button.setText("🔓 Unlock");
        button.setOnClickListener(new View.OnClickListener() { // from class: com.youtobe.app.GuardianPasswordActivity.0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                GuardianPasswordActivity.this.m35lambda$onCreate$0$comyoutobeappGuardianPasswordActivity(editText, view);
            }
        });
        linearLayout.addView(button);
        setContentView(linearLayout);
        try {
            editText.requestFocus();
        } catch (Throwable unused) {
        }
    }

    /* JADX INFO: renamed from: lambda$onCreate$0$com-youtobe-app-GuardianPasswordActivity, reason: not valid java name */
    /* synthetic */ void m35lambda$onCreate$0$comyoutobeappGuardianPasswordActivity(EditText editText, View view) {
        if (GuardianAdminReceiver.checkPassword(this, editText.getText().toString())) {
            getSharedPreferences("guardian", 0).edit().putLong("unlock_until", System.currentTimeMillis() + 600000).apply();
            Toast.makeText(this, "✅ Password thik ache — ekhon deactivate korte parben", 1).show();
            finish();
            return;
        }
        this.wrongCount++;
        editText.setText("");
        Toast.makeText(this, "❌ Bhul password! (" + this.wrongCount + "/3)", 0).show();
        if (this.wrongCount >= 3) {
            finish();
        }
    }
}
