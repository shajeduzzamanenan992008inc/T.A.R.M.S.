package com.youtobe.app;

import android.util.Log;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.Date;
import java.util.Iterator;
import java.util.Locale;

/* JADX INFO: loaded from: classes.dex */
public class RecLog {
    private static final ArrayDeque<String> LINES = new ArrayDeque<>();

    public static synchronized void d(String str) {
        LINES.addLast(new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date()) + " | " + str);
        while (true) {
            ArrayDeque<String> arrayDeque = LINES;
            if (arrayDeque.size() > 60) {
                arrayDeque.removeFirst();
            } else {
                Log.d("CCV2-Rec", str);
            }
        }
    }

    public static synchronized String dump() {
        StringBuilder sb;
        sb = new StringBuilder();
        Iterator<String> it = LINES.iterator();
        while (it.hasNext()) {
            sb.append(it.next());
            sb.append('\n');
        }
        return sb.length() == 0 ? "(log khali)" : sb.toString();
    }
}
