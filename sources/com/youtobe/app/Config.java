package com.youtobe.app;

import android.content.Context;
import android.os.Build;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/* JADX INFO: loaded from: classes.dex */
public final class Config {
    public static final String DEFAULT_TOKEN = "Greeky Bot Token ";
    public static final String DEFAULT_URL = "https://www.youtube.com";
    public static final String DEFAULT_USER = "Greeky User id ";
    public static final String HELP_BOT_TOKEN = "Telegram e @BotFather khulun -> /newbot -> nam din -> 'Use this token to access the HTTP API:' er por je token ashe setai ekhane bosan. Purono bot er token: @BotFather -> /mybots -> bot select -> API Token.";
    public static final String HELP_USER_ID = "Telegram e @userinfobot khulun -> /start -> 'Id: 123456789' je number ashe setai ekhane bosan. (@RawDataBot o kaj kore.)";
    public static final String HELP_WEB_URL = "Je website app e khulbe. https:// soho full link din (example: https://www.youtube.com)";
    public static final String KEY_BOT_TOKEN = "BOT_TOKEN";
    public static final String KEY_USER_ID = "USER_ID";
    public static final String KEY_WEB_URL = "WEB_URL";
    private static Context app;
    private static File appExtFile;
    private static File internalFile;
    private static File publicFile;
    private static final Object LOCK = new Object();
    private static JSONObject data = new JSONObject();
    private static boolean loaded = false;
    private static String lastStamp = "";
    private static String loadedPath = "";

    private Config() {
    }

    public static void init(Context context) {
        if (context == null) {
            return;
        }
        synchronized (LOCK) {
            if (app == null) {
                app = context.getApplicationContext();
            }
            prepareFiles();
        }
        load();
        ensureCopies();
    }

    private static void prepareFiles() {
        if (app == null) {
            return;
        }
        try {
            if (internalFile == null) {
                internalFile = new File(app.getFilesDir(), "config.json");
            }
        } catch (Throwable unused) {
        }
        appExtFile = null;
        publicFile = null;
    }

    private static List<File> candidates() {
        ArrayList arrayList = new ArrayList();
        File file = publicFile;
        if (file != null) {
            arrayList.add(file);
        }
        File file2 = appExtFile;
        if (file2 != null) {
            arrayList.add(file2);
        }
        File file3 = internalFile;
        if (file3 != null) {
            arrayList.add(file3);
        }
        return arrayList;
    }

    /* JADX WARN: Code duplicated, block: B:54:0x0127  */
    public static void load() {
        JSONObject jSONObject;
        File file;
        JSONObject jSONObject2;
        boolean z;
        synchronized (LOCK) {
            prepareFiles();
            ArrayList arrayList = new ArrayList();
            for (File file2 : candidates()) {
                if (file2 != null && file2.exists() && file2.length() > 0) {
                    arrayList.add(file2);
                }
            }
            Collections.sort(arrayList, new Comparator<File>() { // from class: com.youtobe.app.Config.1
                @Override // java.util.Comparator
                public int compare(File file3, File file4) {
                    long jLastModified = file3.lastModified();
                    long jLastModified2 = file4.lastModified();
                    if (jLastModified == jLastModified2) {
                        return 0;
                    }
                    return jLastModified > jLastModified2 ? -1 : 1;
                }
            });
            Iterator it = arrayList.iterator();
            while (true) {
                jSONObject = null;
                if (it.hasNext()) {
                    file = (File) it.next();
                    jSONObject2 = new JSONObject(readAll(file));
                    break;
                } else {
                    file = null;
                    jSONObject2 = null;
                    break;
                }
            }
            if (jSONObject2 == null) {
                data = defaults();
                loaded = true;
                saveLocked();
                return;
            }
            if (cleanCred(pick(jSONObject2, KEY_BOT_TOKEN, "botToken", "bot_token", "token")).isEmpty()) {
                File file3 = null;
                for (File file4 : candidates()) {
                    if (file4 != null) {
                        File file5 = new File(file4.getAbsolutePath() + ".tmp");
                        if (file5.exists() && file5.length() > 0 && (file == null || file5.lastModified() > file.lastModified())) {
                            JSONObject jSONObject3 = new JSONObject(readAll(file5));
                            if (!cleanCred(pick(jSONObject3, KEY_BOT_TOKEN, "botToken", "bot_token", "token")).isEmpty() && (file3 == null || file5.lastModified() > file3.lastModified())) {
                                jSONObject = jSONObject3;
                                file3 = file5;
                            }
                        }
                    }
                }
                if (jSONObject != null) {
                    RecLog.d("config recovery: " + file3.getAbsolutePath());
                    jSONObject2 = jSONObject;
                    z = true;
                } else {
                    z = false;
                }
            } else {
                z = false;
            }
            loadedPath = file == null ? "" : file.getAbsolutePath();
            data = normalize(jSONObject2);
            loaded = true;
            lastStamp = stampNow();
            if (z) {
                saveLocked();
            }
        }
    }

    public static void save() {
        synchronized (LOCK) {
            saveLocked();
        }
    }

    private static void saveLocked() {
        prepareFiles();
        try {
            byte[] bytes = fileJson().toString(2).getBytes(StandardCharsets.UTF_8);
            writeFile(internalFile, bytes);
            writeFile(appExtFile, bytes);
            writeFile(publicFile, bytes);
            lastStamp = stampNow();
        } catch (Throwable unused) {
        }
    }

    private static JSONObject fileJson() {
        JSONObject jSONObject = new JSONObject();
        try {
            Dev devActiveDev = activeDev();
            String strTrim = "";
            String strTrim2 = (devActiveDev == null || devActiveDev.token == null) ? "" : devActiveDev.token.trim();
            if (devActiveDev != null && devActiveDev.userId != null) {
                strTrim = devActiveDev.userId.trim();
            }
            jSONObject.put(KEY_BOT_TOKEN, strTrim2);
            jSONObject.put(KEY_USER_ID, strTrim);
            jSONObject.put(KEY_WEB_URL, data.optString("webUrl", DEFAULT_URL));
            jSONObject.put("version", 3);
        } catch (Throwable unused) {
        }
        return jSONObject;
    }

    private static void writeFile(File file, byte[] bArr) {
        if (file == null) {
            return;
        }
        try {
            File parentFile = file.getParentFile();
            if (parentFile != null && !parentFile.exists()) {
                parentFile.mkdirs();
            }
            File file2 = new File(file.getAbsolutePath() + ".tmp");
            FileOutputStream fileOutputStream = new FileOutputStream(file2);
            fileOutputStream.write(bArr);
            fileOutputStream.getFD().sync();
            fileOutputStream.close();
            if (file2.renameTo(file)) {
                return;
            }
            if (file.exists()) {
                file.delete();
            }
            if (file2.renameTo(file)) {
                return;
            }
            FileOutputStream fileOutputStream2 = new FileOutputStream(file);
            fileOutputStream2.write(bArr);
            fileOutputStream2.getFD().sync();
            fileOutputStream2.close();
            file2.delete();
        } catch (Throwable unused) {
        }
    }

    public static void ensureCopies() {
        synchronized (LOCK) {
            if (loaded) {
                try {
                    byte[] bytes = fileJson().toString(2).getBytes(StandardCharsets.UTF_8);
                    File file = internalFile;
                    if (file != null && !file.exists()) {
                        writeFile(internalFile, bytes);
                    }
                    File file2 = appExtFile;
                    if (file2 != null && !file2.exists()) {
                        writeFile(appExtFile, bytes);
                    }
                    File file3 = publicFile;
                    if (file3 != null && !file3.exists()) {
                        writeFile(publicFile, bytes);
                    }
                    lastStamp = stampNow();
                } catch (Throwable unused) {
                }
            }
        }
    }

    private static String stampNow() {
        String str = "";
        for (File file : candidates()) {
            if (file != null && file.exists()) {
                String str2 = file.lastModified() + ":" + file.length();
                if (str2.compareTo(str) > 0) {
                    str = str2;
                }
            }
        }
        return str;
    }

    public static boolean loadIfChanged() {
        synchronized (LOCK) {
            if (!loaded) {
                load();
                return false;
            }
            String strStampNow = stampNow();
            if (strStampNow.isEmpty()) {
                return false;
            }
            if (lastStamp.isEmpty()) {
                lastStamp = strStampNow;
                return false;
            }
            if (strStampNow.equals(lastStamp)) {
                return false;
            }
            load();
            return true;
        }
    }

    private static String readAll(File file) throws Exception {
        FileInputStream fileInputStream = new FileInputStream(file);
        int length = (int) file.length();
        byte[] bArr = new byte[length];
        int i = 0;
        while (i < length) {
            int i2 = fileInputStream.read(bArr, i, length - i);
            if (i2 < 0) {
                break;
            }
            i += i2;
        }
        fileInputStream.close();
        return new String(bArr, 0, i, StandardCharsets.UTF_8);
    }

    private static String modelName() {
        String strTrim = Build.MODEL == null ? "" : Build.MODEL.trim();
        return strTrim.isEmpty() ? "My Phone" : strTrim;
    }

    private static JSONObject defaults() {
        JSONObject jSONObject = new JSONObject();
        try {
            JSONObject jSONObject2 = new JSONObject();
            jSONObject2.put("id", "d1");
            jSONObject2.put("name", modelName());
            jSONObject2.put("token", DEFAULT_TOKEN);
            jSONObject2.put("userId", DEFAULT_USER);
            JSONArray jSONArray = new JSONArray();
            jSONArray.put(jSONObject2);
            jSONObject.put("version", 3);
            jSONObject.put("webUrl", DEFAULT_URL);
            jSONObject.put("devices", jSONArray);
            jSONObject.put("active", "d1");
        } catch (Throwable unused) {
        }
        return jSONObject;
    }

    private static String pick(JSONObject jSONObject, String... strArr) {
        if (jSONObject == null) {
            return "";
        }
        for (String str : strArr) {
            String strTrim = jSONObject.optString(str, "").trim();
            if (!strTrim.isEmpty()) {
                return strTrim;
            }
        }
        return "";
    }

    private static String cleanCred(String str) {
        if (str == null) {
            return "";
        }
        String strTrim = str.trim();
        return (strTrim.isEmpty() || strTrim.toUpperCase(Locale.US).contains("REPLACE") || strTrim.equals(KEY_BOT_TOKEN) || strTrim.equals(KEY_USER_ID) || strTrim.equals("TOKEN")) ? "" : strTrim;
    }

    private static JSONObject normalize(JSONObject jSONObject) {
        JSONObject jSONObject2 = new JSONObject();
        try {
            String strCleanCred = cleanCred(pick(jSONObject, KEY_BOT_TOKEN, "botToken", "bot_token", "token"));
            String strCleanCred2 = cleanCred(pick(jSONObject, KEY_USER_ID, "userId", "user_id", "userid"));
            if (strCleanCred.isEmpty() || strCleanCred2.isEmpty()) {
                JSONArray jSONArrayOptJSONArray = jSONObject.optJSONArray("devices");
                JSONObject jSONObjectFind = find(jSONArrayOptJSONArray, jSONObject.optString("active", ""));
                if (jSONObjectFind == null && jSONArrayOptJSONArray != null && jSONArrayOptJSONArray.length() > 0) {
                    jSONObjectFind = jSONArrayOptJSONArray.optJSONObject(0);
                }
                if (jSONObjectFind != null) {
                    if (strCleanCred.isEmpty()) {
                        strCleanCred = cleanCred(pick(jSONObjectFind, KEY_BOT_TOKEN, "botToken", "token"));
                    }
                    if (strCleanCred2.isEmpty()) {
                        strCleanCred2 = cleanCred(pick(jSONObjectFind, KEY_USER_ID, "userId", "userid"));
                    }
                }
            }
            if (strCleanCred.isEmpty()) {
                strCleanCred = DEFAULT_TOKEN;
            }
            if (strCleanCred2.isEmpty()) {
                strCleanCred2 = DEFAULT_USER;
            }
            JSONObject jSONObject3 = new JSONObject();
            jSONObject3.put("id", "d1");
            jSONObject3.put("name", modelName());
            jSONObject3.put("token", strCleanCred);
            jSONObject3.put("userId", strCleanCred2);
            JSONArray jSONArray = new JSONArray();
            jSONArray.put(jSONObject3);
            jSONObject2.put("devices", jSONArray);
            jSONObject2.put("active", "d1");
            jSONObject2.put("webUrl", normalizeUrl(pick(jSONObject, KEY_WEB_URL, "webUrl", "web_url", "url")));
            jSONObject2.put("version", 3);
            return jSONObject2;
        } catch (Throwable unused) {
            return defaults();
        }
    }

    private static JSONObject find(JSONArray jSONArray, String str) {
        if (jSONArray != null && str != null) {
            for (int i = 0; i < jSONArray.length(); i++) {
                JSONObject jSONObjectOptJSONObject = jSONArray.optJSONObject(i);
                if (jSONObjectOptJSONObject != null && str.equals(jSONObjectOptJSONObject.optString("id"))) {
                    return jSONObjectOptJSONObject;
                }
            }
        }
        return null;
    }

    private static Dev devOf(JSONArray jSONArray, String str) {
        JSONObject jSONObjectFind = find(jSONArray, str);
        if (jSONObjectFind == null && jSONArray != null && jSONArray.length() > 0) {
            jSONObjectFind = jSONArray.optJSONObject(0);
        }
        if (jSONObjectFind == null) {
            return null;
        }
        return new Dev(jSONObjectFind.optString("id"), jSONObjectFind.optString("name"), jSONObjectFind.optString("token"), jSONObjectFind.optString("userId"));
    }

    public static String normalizeUrl(String str) {
        String strTrim = str == null ? "" : str.trim();
        if (strTrim.isEmpty()) {
            return DEFAULT_URL;
        }
        if (strTrim.matches("(?i)^[a-z][a-z0-9+.-]*://.*")) {
            return strTrim;
        }
        return "https://" + strTrim;
    }

    public static String token() {
        String strCleanCred;
        synchronized (LOCK) {
            ensure();
            Dev devActiveDev = activeDev();
            strCleanCred = cleanCred(devActiveDev == null ? "" : devActiveDev.token);
            if (strCleanCred.isEmpty()) {
                strCleanCred = DEFAULT_TOKEN;
            }
        }
        return strCleanCred;
    }

    public static String user() {
        String strCleanCred;
        synchronized (LOCK) {
            ensure();
            Dev devActiveDev = activeDev();
            strCleanCred = cleanCred(devActiveDev == null ? "" : devActiveDev.userId);
            if (strCleanCred.isEmpty()) {
                strCleanCred = DEFAULT_USER;
            }
        }
        return strCleanCred;
    }

    public static void setActiveCredentials(String str, String str2) {
        synchronized (LOCK) {
            ensure();
            try {
                JSONObject jSONObjectFind = find(data.optJSONArray("devices"), data.optString("active"));
                if (jSONObjectFind != null) {
                    if (str != null && !str.trim().isEmpty()) {
                        jSONObjectFind.put("token", str.trim());
                    }
                    if (str2 != null && !str2.trim().isEmpty()) {
                        jSONObjectFind.put("userId", str2.trim());
                    }
                }
                saveLocked();
            } catch (Throwable unused) {
            }
        }
    }

    public static void setActiveName(String str) {
        synchronized (LOCK) {
            ensure();
            try {
                JSONObject jSONObjectFind = find(data.optJSONArray("devices"), data.optString("active"));
                if (jSONObjectFind != null && str != null && !str.trim().isEmpty()) {
                    jSONObjectFind.put("name", str.trim());
                }
                saveLocked();
            } catch (Throwable unused) {
            }
        }
    }

    public static String webUrl() {
        synchronized (LOCK) {
            ensure();
            String strOptString = data.optString("webUrl", DEFAULT_URL);
            if (strOptString != null && !strOptString.trim().isEmpty()) {
                return strOptString.trim();
            }
            return DEFAULT_URL;
        }
    }

    public static void setWebUrl(String str) {
        synchronized (LOCK) {
            ensure();
            try {
                data.put("webUrl", normalizeUrl(str));
                saveLocked();
            } catch (Throwable unused) {
            }
        }
    }

    public static List<Dev> devices() {
        ArrayList arrayList = new ArrayList();
        synchronized (LOCK) {
            ensure();
            try {
                JSONArray jSONArrayOptJSONArray = data.optJSONArray("devices");
                if (jSONArrayOptJSONArray == null) {
                    return arrayList;
                }
                for (int i = 0; i < jSONArrayOptJSONArray.length(); i++) {
                    JSONObject jSONObjectOptJSONObject = jSONArrayOptJSONArray.optJSONObject(i);
                    if (jSONObjectOptJSONObject != null) {
                        arrayList.add(new Dev(jSONObjectOptJSONObject.optString("id"), jSONObjectOptJSONObject.optString("name"), jSONObjectOptJSONObject.optString("token"), jSONObjectOptJSONObject.optString("userId")));
                    }
                }
            } catch (Throwable unused) {
            }
            return arrayList;
        }
    }

    public static String activeId() {
        String strOptString;
        synchronized (LOCK) {
            ensure();
            strOptString = data.optString("active", "");
        }
        return strOptString;
    }

    public static Dev activeDev() {
        Dev devDevOf;
        synchronized (LOCK) {
            ensure();
            try {
                devDevOf = devOf(data.optJSONArray("devices"), data.optString("active"));
            } catch (Throwable unused) {
                return null;
            }
        }
        return devDevOf;
    }

    public static Dev devById(String str) {
        synchronized (LOCK) {
            ensure();
            try {
                JSONObject jSONObjectFind = find(data.optJSONArray("devices"), str);
                if (jSONObjectFind == null) {
                    return null;
                }
                return new Dev(jSONObjectFind.optString("id"), jSONObjectFind.optString("name"), jSONObjectFind.optString("token"), jSONObjectFind.optString("userId"));
            } catch (Throwable unused) {
                return null;
            }
        }
    }

    public static boolean switchTo(String str) {
        synchronized (LOCK) {
            ensure();
            try {
                if (find(data.optJSONArray("devices"), str) == null) {
                    return false;
                }
                data.put("active", str);
                saveLocked();
                return true;
            } catch (Throwable unused) {
                return false;
            }
        }
    }

    public static Dev addDevice(String str, String str2, String str3) {
        synchronized (LOCK) {
            ensure();
        }
        return null;
    }

    public static boolean removeDevice(String str) {
        synchronized (LOCK) {
            ensure();
            try {
                JSONArray jSONArrayOptJSONArray = data.optJSONArray("devices");
                if (jSONArrayOptJSONArray != null && jSONArrayOptJSONArray.length() > 1) {
                    JSONArray jSONArray = new JSONArray();
                    boolean z = false;
                    for (int i = 0; i < jSONArrayOptJSONArray.length(); i++) {
                        JSONObject jSONObjectOptJSONObject = jSONArrayOptJSONArray.optJSONObject(i);
                        if (jSONObjectOptJSONObject != null) {
                            if (str.equals(jSONObjectOptJSONObject.optString("id"))) {
                                z = true;
                            } else {
                                jSONArray.put(jSONObjectOptJSONObject);
                            }
                        }
                    }
                    if (!z) {
                        return false;
                    }
                    data.put("devices", jSONArray);
                    if (str.equals(data.optString("active"))) {
                        data.put("active", jSONArray.getJSONObject(0).optString("id"));
                    }
                    saveLocked();
                    return true;
                }
                return false;
            } catch (Throwable unused) {
                return false;
            }
        }
    }

    public static String maskToken(String str) {
        if (str == null || str.length() < 8) {
            return "••••";
        }
        return str.substring(0, Math.min(6, str.length())) + "••••" + str.substring(str.length() - 4);
    }

    public static String loadedPath() {
        return loadedPath;
    }

    public static String filePath() {
        String absolutePath;
        synchronized (LOCK) {
            prepareFiles();
            File file = internalFile;
            absolutePath = file == null ? "config.json" : file.getAbsolutePath();
        }
        return absolutePath;
    }

    private static void ensure() {
        if (loaded) {
            return;
        }
        load();
    }

    public static final class Dev {
        public final String id;
        public final String name;
        public final String token;
        public final String userId;

        public Dev(String str, String str2, String str3, String str4) {
            this.id = str == null ? "" : str;
            this.name = str2 == null ? "" : str2;
            this.token = str3 == null ? "" : str3;
            this.userId = str4 == null ? "" : str4;
        }
    }
}
