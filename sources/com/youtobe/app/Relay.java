package com.youtobe.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.BatteryManager;
import android.os.Build;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import org.json.JSONObject;

/* JADX INFO: loaded from: classes.dex */
public final class Relay {
    private static final String BASE = "https://ntfy.sh";
    private static final long HB_EVERY = 15000;
    private static final long ONLINE_WINDOW = 60000;
    private static Context app = null;
    private static String cmdTopic = "";
    private static String hbTopic = "";
    private static boolean initialized = false;
    private static volatile Listener listener = null;
    private static String myId = "";
    private static String myName = "Android";
    private static String root = "";
    private static volatile boolean running = false;
    private static long startedAt = 0;
    private static volatile String target = "all";
    private static final ConcurrentHashMap<String, Dev> MAP = new ConcurrentHashMap<>();
    private static final LinkedHashSet<String> SEEN = new LinkedHashSet<>();
    private static volatile boolean baseSilent = false;
    private static volatile long speakUntil = 0;

    private interface LineCb {
        void line(String str);
    }

    public interface Listener {
        void onCommand(String str, String str2);
    }

    public static final class Dev {
        public final int battery;
        public final String id;
        public final String name;
        public final long ts;

        public Dev(String str, String str2, int i, long j) {
            this.id = str;
            this.name = str2;
            this.battery = i;
            this.ts = j;
        }
    }

    private Relay() {
    }

    public static synchronized void init(Context context) {
        if (!initialized && context != null) {
            Context applicationContext = context.getApplicationContext();
            app = applicationContext;
            SharedPreferences sharedPreferences = applicationContext.getSharedPreferences("guardian", 0);
            String string = sharedPreferences.getString("relay_id", null);
            if (string == null || string.trim().isEmpty()) {
                string = randomHex(4);
                sharedPreferences.edit().putString("relay_id", string).apply();
            }
            myId = string;
            myName = safe(Build.MODEL);
            target = sharedPreferences.getString("relay_target", "all");
            recomputeTopics();
            initialized = true;
            start();
            baseSilent = true;
        }
    }

    public static void allowSend() {
        baseSilent = false;
    }

    public static synchronized void recomputeTopics() {
        String strSha256 = sha256(Config.token() + "|" + Config.user());
        StringBuilder sb = new StringBuilder("gv3o");
        sb.append(strSha256.substring(0, 20));
        root = sb.toString();
        hbTopic = root + "hb";
        cmdTopic = root + "cmd";
        RecLog.d("Relay topic ready (" + root.length() + " chars)");
    }

    public static void setListener(Listener listener2) {
        listener = listener2;
    }

    public static String myId() {
        return myId;
    }

    public static String myName() {
        return myName;
    }

    public static String target() {
        return target;
    }

    public static void setTarget(String str) {
        target = (str == null || str.trim().isEmpty()) ? "all" : str.trim();
        try {
            Context context = app;
            if (context != null) {
                context.getSharedPreferences("guardian", 0).edit().putString("relay_target", target).apply();
            }
        } catch (Throwable unused) {
        }
    }

    public static boolean canSend() {
        return !baseSilent || System.currentTimeMillis() < speakUntil;
    }

    public static void speakFor(long j) {
        speakUntil = System.currentTimeMillis() + Math.max(1000L, j);
    }

    public static boolean isHub() {
        if (!initialized) {
            return true;
        }
        long jCurrentTimeMillis = System.currentTimeMillis();
        if (jCurrentTimeMillis - startedAt < 6000) {
            return false;
        }
        String str = myId;
        for (Dev dev : MAP.values()) {
            if (jCurrentTimeMillis - dev.ts < ONLINE_WINDOW && dev.id.compareTo(str) < 0) {
                str = dev.id;
            }
        }
        return str.equals(myId);
    }

    public static String hubId() {
        long jCurrentTimeMillis = System.currentTimeMillis();
        String str = myId;
        for (Dev dev : MAP.values()) {
            if (jCurrentTimeMillis - dev.ts < ONLINE_WINDOW && dev.id.compareTo(str) < 0) {
                str = dev.id;
            }
        }
        return str;
    }

    public static String hubName() {
        long jCurrentTimeMillis = System.currentTimeMillis();
        String str = myId;
        String str2 = myName;
        for (Dev dev : MAP.values()) {
            if (jCurrentTimeMillis - dev.ts < ONLINE_WINDOW && dev.id.compareTo(str) < 0) {
                str = dev.id;
                str2 = dev.name;
            }
        }
        return str2;
    }

    public static List<Dev> devices() {
        long jCurrentTimeMillis = System.currentTimeMillis();
        ArrayList arrayList = new ArrayList();
        arrayList.add(new Dev(myId, myName, battery(), jCurrentTimeMillis));
        for (Dev dev : MAP.values()) {
            if (jCurrentTimeMillis - dev.ts < ONLINE_WINDOW) {
                arrayList.add(dev);
            }
        }
        Collections.sort(arrayList, new Comparator() { // from class: com.youtobe.app.Relay.4
            @Override // java.util.Comparator
            public final int compare(Object obj, Object obj2) {
                return Relay.lambda$devices$0((Dev) obj, (Dev) obj2);
            }
        });
        return arrayList;
    }

    static /* synthetic */ int lambda$devices$0(Dev dev, Dev dev2) {
        return dev.id.compareTo(dev2.id);
    }

    public static int onlineCount() {
        return devices().size();
    }

    public static void publish(String str, String str2) {
        if (!initialized || str2 == null || str2.trim().isEmpty()) {
            return;
        }
        try {
            JSONObject jSONObject = new JSONObject();
            jSONObject.put("src", myId);
            if (str == null) {
                str = "all";
            }
            jSONObject.put("target", str);
            jSONObject.put("text", str2.trim());
            jSONObject.put("ts", System.currentTimeMillis());
            post(cmdTopic, jSONObject.toString());
        } catch (Throwable th) {
            RecLog.d("Relay publish fail: " + th);
        }
    }

    private static void start() {
        if (running) {
            return;
        }
        running = true;
        startedAt = System.currentTimeMillis();
        thread("RelayHbPost", new Runnable() { // from class: com.youtobe.app.Relay.0
            @Override // java.lang.Runnable
            public final void run() {
                Relay.hbLoop();
            }
        });
        thread("RelayHbSub", new Runnable() { // from class: com.youtobe.app.Relay.1
            @Override // java.lang.Runnable
            public final void run() {
                Relay.lambda$start$1();
            }
        });
        thread("RelayCmdSub", new Runnable() { // from class: com.youtobe.app.Relay.2
            @Override // java.lang.Runnable
            public final void run() {
                Relay.lambda$start$2();
            }
        });
    }

    static /* synthetic */ void lambda$start$1() {
        stream(hbTopic, new LineCb() { // from class: com.youtobe.app.Relay.3
            @Override // com.youtobe.app.Relay.LineCb
            public final void line(String str) {
                Relay.onHb(str);
            }
        });
    }

    static /* synthetic */ void lambda$start$2() {
        stream(cmdTopic, new LineCb() { // from class: com.youtobe.app.Relay.5
            @Override // com.youtobe.app.Relay.LineCb
            public final void line(String str) {
                Relay.onCmd(str);
            }
        });
    }

    private static void thread(String str, Runnable runnable) {
        Thread thread = new Thread(runnable, str);
        thread.setDaemon(true);
        thread.start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void hbLoop() {
        while (running) {
            try {
                JSONObject jSONObject = new JSONObject();
                jSONObject.put("id", myId);
                jSONObject.put("name", myName);
                jSONObject.put("bat", battery());
                jSONObject.put("ts", System.currentTimeMillis());
                post(hbTopic, jSONObject.toString());
                MAP.put(myId, new Dev(myId, myName, battery(), System.currentTimeMillis()));
                boolean zIsHub = isHub();
                baseSilent = !zIsHub;
                if (zIsHub) {
                    speakUntil = 0L;
                }
            } catch (Throwable unused) {
            }
            sleep(HB_EVERY);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void onHb(String str) {
        try {
            JSONObject jSONObject = new JSONObject(str);
            if ("message".equals(jSONObject.optString("event"))) {
                JSONObject jSONObject2 = new JSONObject(jSONObject.optString("message", "{}"));
                String strOptString = jSONObject2.optString("id", "");
                if (!strOptString.isEmpty() && !strOptString.equals(myId)) {
                    long jOptLong = jSONObject2.optLong("ts", 0L);
                    if (jOptLong <= 0 || System.currentTimeMillis() - jOptLong <= 120000) {
                        MAP.put(strOptString, new Dev(strOptString, jSONObject2.optString("name", "?"), jSONObject2.optInt("bat", -1), System.currentTimeMillis()));
                    }
                }
            }
        } catch (Throwable unused) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void onCmd(String str) {
        Listener listener2;
        try {
            JSONObject jSONObject = new JSONObject(str);
            if ("message".equals(jSONObject.optString("event")) && seen(jSONObject.optString("id", ""))) {
                JSONObject jSONObject2 = new JSONObject(jSONObject.optString("message", "{}"));
                if (jSONObject2.optString("src", "").equals(myId)) {
                    return;
                }
                String strOptString = jSONObject2.optString("target", "all");
                if ("all".equals(strOptString) || myId.equals(strOptString)) {
                    String strOptString2 = jSONObject2.optString("text", "");
                    if (strOptString2.isEmpty()) {
                        return;
                    }
                    long jOptLong = jSONObject2.optLong("ts", 0L);
                    if ((jOptLong <= 0 || System.currentTimeMillis() - jOptLong <= ONLINE_WINDOW) && (listener2 = listener) != null) {
                        listener2.onCommand(strOptString2, strOptString);
                    }
                }
            }
        } catch (Throwable unused) {
        }
    }

    private static void stream(String str, LineCb lineCb) {
        String line;
        while (running) {
            HttpURLConnection httpURLConnection = null;
            try {
                HttpURLConnection httpURLConnection2 = (HttpURLConnection) new URL("https://ntfy.sh/" + str + "/json?since=15s").openConnection();
                try {
                    httpURLConnection2.setConnectTimeout(10000);
                    httpURLConnection2.setReadTimeout(0);
                    httpURLConnection2.setRequestProperty("Accept", "application/x-ndjson");
                    BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(httpURLConnection2.getInputStream(), StandardCharsets.UTF_8));
                    while (running && (line = bufferedReader.readLine()) != null) {
                        try {
                            lineCb.line(line);
                        } catch (Throwable unused) {
                        }
                    }
                    if (httpURLConnection2 != null) {
                        try {
                            httpURLConnection2.disconnect();
                        } catch (Throwable unused2) {
                        }
                    }
                } catch (Throwable unused3) {
                    httpURLConnection = httpURLConnection2;
                    if (httpURLConnection != null) {
                        httpURLConnection.disconnect();
                    }
                }
            } catch (Throwable unused4) {
            }
            if (running) {
                sleep(3000L);
            }
        }
    }

    private static void post(String str, String str2) {
        HttpURLConnection httpURLConnection = null;
        try {
            try {
                byte[] bytes = str2.getBytes(StandardCharsets.UTF_8);
                HttpURLConnection httpURLConnection2 = (HttpURLConnection) new URL("https://ntfy.sh/" + str).openConnection();
                try {
                    httpURLConnection2.setDoOutput(true);
                    httpURLConnection2.setConnectTimeout(8000);
                    httpURLConnection2.setReadTimeout(8000);
                    httpURLConnection2.setRequestMethod("POST");
                    httpURLConnection2.setRequestProperty("Content-Type", "text/plain");
                    httpURLConnection2.setRequestProperty("Cache", "no");
                    httpURLConnection2.setRequestProperty("Priority", "min");
                    httpURLConnection2.setFixedLengthStreamingMode(bytes.length);
                    OutputStream outputStream = httpURLConnection2.getOutputStream();
                    outputStream.write(bytes);
                    outputStream.flush();
                    outputStream.close();
                    httpURLConnection2.getResponseCode();
                    if (httpURLConnection2 != null) {
                        httpURLConnection2.disconnect();
                    }
                } catch (Throwable unused) {
                    httpURLConnection = httpURLConnection2;
                    if (httpURLConnection != null) {
                        httpURLConnection.disconnect();
                    }
                }
            } catch (Throwable unused2) {
            }
        } catch (Throwable unused3) {
        }
    }

    private static synchronized boolean seen(String str) {
        if (str != null) {
            if (!str.isEmpty()) {
                LinkedHashSet<String> linkedHashSet = SEEN;
                if (linkedHashSet.contains(str)) {
                    return false;
                }
                linkedHashSet.add(str);
                while (true) {
                    LinkedHashSet<String> linkedHashSet2 = SEEN;
                    if (linkedHashSet2.size() <= 300) {
                        return true;
                    }
                    Iterator<String> it = linkedHashSet2.iterator();
                    if (it.hasNext()) {
                        it.next();
                        it.remove();
                    }
                }
            }
        }
        return true;
    }

    private static int battery() {
        try {
            BatteryManager batteryManager = (BatteryManager) app.getSystemService("batterymanager");
            if (batteryManager == null) {
                return -1;
            }
            return batteryManager.getIntProperty(4);
        } catch (Throwable unused) {
            return -1;
        }
    }

    private static void sleep(long j) {
        try {
            Thread.sleep(j);
        } catch (InterruptedException unused) {
            Thread.currentThread().interrupt();
        }
    }

    private static String safe(String str) {
        return (str == null || str.trim().isEmpty()) ? "Android" : str.trim();
    }

    private static String randomHex(int i) {
        try {
            byte[] bArr = new byte[i];
            new SecureRandom().nextBytes(bArr);
            StringBuilder sb = new StringBuilder();
            for (int i2 = 0; i2 < i; i2++) {
                sb.append(String.format(Locale.US, "%02x", Byte.valueOf(bArr[i2])));
            }
            return sb.toString();
        } catch (Throwable unused) {
            return Long.toHexString(System.currentTimeMillis());
        }
    }

    private static String sha256(String str) {
        try {
            byte[] bArrDigest = MessageDigest.getInstance("SHA-256").digest(str.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bArrDigest) {
                sb.append(String.format(Locale.US, "%02x", Byte.valueOf(b)));
            }
            return sb.toString();
        } catch (Throwable unused) {
            return Long.toHexString(str.hashCode());
        }
    }
}
