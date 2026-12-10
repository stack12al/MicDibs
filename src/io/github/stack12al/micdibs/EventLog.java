package io.github.stack12al.micdibs;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.media.MediaRecorder;
import android.os.Build;
import android.util.Log;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.Date;
import java.util.Locale;

/**
 * MicDibs 自身の出来事だけを残す記録(不具合報告用)。音声は一切残さない。
 * 直近 MAX 行をメモリに持ち、アプリ専用の領域(events.log)にも追記する。ファイルが 2×MAX 行を超えたら直近 MAX 行に詰め直す。
 * logcat にも同じ内容を出す(タグ MicDibs)。
 */
final class EventLog {
    static final String TAG = MicDibsService.TAG;
    static final int MAX = 500;

    private static final ArrayDeque<String> lines = new ArrayDeque<>();
    private static File file;
    private static int fileLines = 0;
    private static final SimpleDateFormat TS = new SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.US);

    private EventLog() { }

    /** 最初に一度呼ぶ(サービスとアクティビティの両方から呼んでよい) */
    static synchronized void init(Context c) {
        if (file != null) return;
        file = new File(c.getApplicationContext().getFilesDir(), "events.log");
        if (!file.exists()) return;
        try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String s;
            while ((s = r.readLine()) != null) {
                lines.addLast(s);
                fileLines++;
                if (lines.size() > MAX) lines.removeFirst();
            }
        } catch (Throwable e) {
            Log.w(TAG, "event log read failed: " + e);
        }
    }

    static void i(String msg) { Log.i(TAG, msg); add("I", msg); }
    static void w(String msg) { Log.w(TAG, msg); add("W", msg); }
    static void e(String msg) { Log.e(TAG, msg); add("E", msg); }

    private static synchronized void add(String level, String msg) {
        String line = TS.format(new Date()) + " " + level + " " + msg.replace('\n', ' ');
        lines.addLast(line);
        while (lines.size() > MAX) lines.removeFirst();
        if (file == null) return;
        try {
            if (fileLines + 1 > 2 * MAX) {
                rewrite();
            } else {
                try (Writer w = new OutputStreamWriter(new FileOutputStream(file, true), StandardCharsets.UTF_8)) {
                    w.write(line);
                    w.write('\n');
                }
                fileLines++;
            }
        } catch (Throwable e) {
            Log.w(TAG, "event log write failed: " + e);
        }
    }

    private static void rewrite() throws Exception {
        try (Writer w = new OutputStreamWriter(new FileOutputStream(file, false), StandardCharsets.UTF_8)) {
            for (String s : lines) {
                w.write(s);
                w.write('\n');
            }
        }
        fileLines = lines.size();
    }

    /** 報告用のテキスト: 端末とアプリの情報、そのあとに記録 */
    static String report(Context c) {
        StringBuilder b = new StringBuilder();
        b.append("MicDibs report ").append(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.US).format(new Date())).append('\n');
        try {
            PackageInfo p = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            b.append("app: ").append(p.versionName).append(" (").append(p.getLongVersionCode()).append(")\n");
        } catch (Throwable ignored) { }
        b.append("device: ").append(Build.MANUFACTURER).append(' ').append(Build.MODEL)
                .append(" (").append(Build.DEVICE).append(")\n");
        b.append("os: ").append(Build.DISPLAY).append(" / id ").append(Build.ID)
                .append(" / sdk ").append(Build.VERSION.SDK_INT).append('\n');
        b.append("fingerprint: ").append(Build.FINGERPRINT).append('\n');
        b.append("horizon: ").append(prop("ro.hzos.build.display_name")).append(" / build ").append(Build.VERSION.INCREMENTAL)
                .append(" / os api ").append(prop("ro.ovr.os.api.version")).append('\n');
        b.append("vd: ").append(vdVersion(c)).append('\n');
        b.append("permission: mic=").append(granted(c, Manifest.permission.RECORD_AUDIO))
                .append(" notifications=").append(granted(c, Manifest.permission.POST_NOTIFICATIONS)).append('\n');
        String s = MicDibsService.statusLine;
        b.append("status: ").append(s.isEmpty() ? "(service not running in this process)" : s).append('\n');
        b.append("---- events (last ").append(MAX).append(") ----\n");
        synchronized (EventLog.class) {
            for (String line : lines) b.append(line).append('\n');
        }
        return b.toString();
    }

    /** システムの設定値を読む(読めないときは "?")。Horizon OS の版(例 2.10.0)は ro.hzos.build.display_name にある */
    private static String prop(String name) {
        try {
            Process p = new ProcessBuilder("/system/bin/getprop", name).redirectErrorStream(true).start();
            try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                String s = r.readLine();
                p.waitFor();
                return (s == null || s.trim().isEmpty()) ? "?" : s.trim();
            }
        } catch (Throwable e) {
            return "?";
        }
    }
    /** Virtual Desktop の版(マニフェストの queries で見えるようにしてある) */
    private static String vdVersion(Context c) {
        try {
            PackageInfo p = c.getPackageManager().getPackageInfo("VirtualDesktop.Android", 0);
            return p.versionName + " (" + p.getLongVersionCode() + ")";
        } catch (PackageManager.NameNotFoundException e) {
            return "未インストール";
        } catch (Throwable e) {
            return "?";
        }
    }
    private static String granted(Context c, String perm) {
        return c.checkSelfPermission(perm) == PackageManager.PERMISSION_GRANTED ? "granted" : "DENIED";
    }

    static String sourceName(int src) {
        switch (src) {
            case MediaRecorder.AudioSource.DEFAULT: return "DEFAULT";
            case MediaRecorder.AudioSource.MIC: return "MIC";
            case MediaRecorder.AudioSource.CAMCORDER: return "CAMCORDER";
            case MediaRecorder.AudioSource.VOICE_RECOGNITION: return "VOICE_RECOGNITION";
            case MediaRecorder.AudioSource.VOICE_COMMUNICATION: return "VOICE_COMMUNICATION";
            case MediaRecorder.AudioSource.UNPROCESSED: return "UNPROCESSED";
            case MediaRecorder.AudioSource.VOICE_PERFORMANCE: return "VOICE_PERFORMANCE";
            default: return "src" + src;
        }
    }
}
