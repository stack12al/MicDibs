package io.github.stack12al.micdibs;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ServiceInfo;
import android.media.AudioDeviceInfo;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioRecord;
import android.media.AudioRecordingConfiguration;
import android.media.MediaRecorder;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;

import java.util.List;
import java.util.Locale;

/**
 * 通話用(VOICE_COMMUNICATION)でマイクを開いたまま、ずっと持ち続ける。
 * Quest は最初にマイクを開いたクライアントの種類で入力の DSP 経路を決め、だれかが開いている間は
 * その経路を保つ。MicDibs が常に開いていれば、VD が開き直しても、システムの処理なし(UNPROCESSED)
 * 録音が先に経路を決めることはない。
 *
 * 1.2.5-dev(試作): 経路が悪いときに開き直すのは、自分しか録音していないときだけ。ほかが使っているときは案内を出すだけ。
 * 1.2.4-dev: 経路が悪いときは自分で手放して開き直す(自己修復)。Quest 3/3S は復帰では経路を判定し直さない。
 * 1.2.3-dev:
 * - 確保状態と経路の推定を常駐通知に表示する。経路は「入力が閉じた状態から最初に開いた録音の種類」で
 *   推定しているだけで、DSP の実際の状態は読めない。
 * - 検証用の操作(MainActivity に --es cmd で渡す): setmode / mute / prefdev / restart / hold_off / hold_on / status
 */
public class MicDibsService extends Service {
    static final String TAG = "MicDibs";
    static final int SR = 48000;

    // 経路の推定
    static final int ROUTE_CLOSED = 0, ROUTE_UNKNOWN = 1, ROUTE_PROCESSED = 2, ROUTE_RAW = 3;
    static volatile String statusLine = "";   // MainActivity から表示する

    private volatile Thread worker;
    private volatile int mySession = 0;       // 今持っている録音のセッション(0 なら持っていない)
    private volatile boolean mySilenced = false;
    private volatile boolean holdDisabled = false;  // 検証用: 持つのをやめる
    private volatile String pending = null;   // 録音スレッドで行う検証操作(restart / prefdev)
    private int route = ROUTE_CLOSED;
    private int lastActive = 0;   // 直前の時点で消音されていない録音の数(0 ならスリープ中か閉じている)
    // Quest 2(旧 HAL)は復帰のたびに DSP の経路を決め直す。Quest 3/3S は誰かが持っている限り、最初に決まった経路のまま
    static final boolean REBUILDS_ON_WAKE = "hollywood".equals(Build.DEVICE);
    // 自己修復: 経路が悪いとき、自分の録音を手放し、入力が空いたらすぐ通話用で開き直して先頭を取る
    private volatile boolean healing = false;
    private int healFails = 0;            // 続けて失敗した回数。2 回で諦めて案内を出す
    private long lastHealAt = 0;
    private boolean startupChecked = false;
    private boolean registered = false;
    private boolean ja;
    private AudioManager am;
    private NotificationManager nm;
    private final Handler main = new Handler(Looper.getMainLooper());

    private final AudioManager.AudioRecordingCallback recCb = new AudioManager.AudioRecordingCallback() {
        @Override
        public void onRecordingConfigChanged(List<AudioRecordingConfiguration> configs) {
            onRecordingChanged(configs);
        }
    };

    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            boolean alive = isHolding();
            EventLog.i((Intent.ACTION_SCREEN_ON.equals(i.getAction()) ? "screen on" : "screen off") + ", holding=" + alive + " session=" + mySession);
            // 開き直すと一瞬マイクが空くので、持っている間は何もしない
            if (!alive) ensureHolding(Intent.ACTION_SCREEN_ON.equals(i.getAction()) ? "screen_on" : "screen_off");
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        EventLog.init(this);
        ja = Locale.getDefault().getLanguage().equals("ja");
        nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("guard", "MicDibs", NotificationManager.IMPORTANCE_LOW));
        try {
            startForeground(1, buildNotification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE);
        } catch (Throwable e) {
            // マイクの許可がない、または裏からの再開が許されない場合は落ちずに止まる
            EventLog.e("cannot start as microphone service: " + e);
            stopSelf();
            return;
        }
        IntentFilter f = new IntentFilter(Intent.ACTION_SCREEN_ON);
        f.addAction(Intent.ACTION_SCREEN_OFF);
        f.setPriority(IntentFilter.SYSTEM_HIGH_PRIORITY);
        registerReceiver(receiver, f);
        registered = true;
        am = getSystemService(AudioManager.class);
        List<AudioRecordingConfiguration> initial = am.getActiveRecordingConfigurations();
        lastActive = activeCount(initial);
        route = (initial == null || initial.isEmpty()) ? ROUTE_CLOSED : ROUTE_UNKNOWN;  // すでに開いていれば、誰が先かは分からない
        logConfigs("initial", initial);
        if (initial != null) for (AudioRecordingConfiguration c : initial)
            lastCaptures.put(c.getClientAudioSessionId(), describe(c) + (c.isClientSilenced() ? " silenced" : ""));
        am.registerAudioRecordingCallback(recCb, main);
        EventLog.i("service started: app " + appVersion() + ", device=" + Build.MODEL + " (" + Build.DEVICE + "), os=" + Build.DISPLAY
                + ", initial captures=" + describe(initial) + ", route=" + routeName(route));
        ensureHolding("start");
        // ほかの録音がすでに入力を開いていたら、誰が先かは分からない(「不明」と案内を出す。ほかが使っている間は手放さない)
    }

    @Override
    public int onStartCommand(Intent i, int flags, int id) {
        String cmd = i == null ? null : i.getStringExtra("debug");
        if (cmd != null) runDebug(cmd, i);
        else ensureHolding("start_command");
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        if (registered) unregisterReceiver(receiver);
        if (am != null) am.unregisterAudioRecordingCallback(recCb);
        Thread w = worker;
        worker = null;
        if (w != null) w.interrupt();
        EventLog.i("service stopped");
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent i) {
        return null;
    }

    private boolean isHolding() {
        Thread w = worker;
        return w != null && w.isAlive();
    }

    /** 持っていなければ、すぐに持ちに行く */
    synchronized void ensureHolding(String reason) {
        if (holdDisabled || healing || isHolding()) return;
        Thread t = new Thread(() -> holdLoop(reason), "micdibs");
        t.setPriority(Thread.MAX_PRIORITY);
        worker = t;
        t.start();
    }

    // ---------------------------------------------------------------- 状態表示

    private void onRecordingChanged(List<AudioRecordingConfiguration> configs) {
        int count = configs == null ? 0 : configs.size();
        logConfigs("changed", configs);
        logCaptureChanges(configs);
        boolean mine = false, silenced = false;
        if (configs != null) {
            for (AudioRecordingConfiguration c : configs) {
                if (mySession != 0 && c.getClientAudioSessionId() == mySession) {
                    mine = true;
                    silenced = c.isClientSilenced();
                }
            }
        }
        mySilenced = silenced;
        if (count == 0) {
            if (route != ROUTE_CLOSED) EventLog.i("route: input closed (no captures)");
            route = ROUTE_CLOSED;
        } else if (lastActive == 0 && activeCount(configs) > 0 && (REBUILDS_ON_WAKE || route == ROUTE_CLOSED)) {
            // 入力が閉じた状態から開いた(Quest 2 ではスリープからの復帰も含む)。このとき経路が決まるので、
            // 最初に動き出した録音の種類で判定する。Quest 3/3S は復帰では決め直さない(持たれている間は経路が残る)。
            // 同じ通知に複数いて順番が分からないときは、通話用がいれば処理ありとみなす
            boolean vc = false, unprocessed = false;
            for (AudioRecordingConfiguration c : configs) {
                if (c.isClientSilenced()) continue;
                int src = c.getClientAudioSource();
                if (src == MediaRecorder.AudioSource.VOICE_COMMUNICATION) vc = true;
                if (src == MediaRecorder.AudioSource.UNPROCESSED) unprocessed = true;
            }
            route = vc ? ROUTE_PROCESSED : unprocessed ? ROUTE_RAW : ROUTE_UNKNOWN;
            EventLog.i("route: input opened or resumed, guess=" + routeName(route) + " (" + statusRouteJa() + "), first active=" + describeActive(configs));
            if (route == ROUTE_PROCESSED) healFails = 0;
        }
        lastActive = activeCount(configs);
        Log.i(TAG, "status: holding=" + isHolding() + " mine_visible=" + mine + " silenced=" + silenced
                + " route_guess=" + routeName(route));
        updateNotification();
        if (!isHolding() && !healing) ensureHolding("callback");
        maybeHeal(configs);
    }

    /** 経路が悪い(または不明な)とき、修復できそうなら試す */
    private void maybeHeal(List<AudioRecordingConfiguration> configs) {
        if (healing || holdDisabled || route == ROUTE_PROCESSED || route == ROUTE_CLOSED) return;
        int others = 0;
        if (configs != null) for (AudioRecordingConfiguration c : configs)
            if (mySession == 0 || c.getClientAudioSessionId() != mySession) others++;
        // 自分しか持っていないときだけ開き直す(例: スリープ中にシステム側が止まり、VD もいない)。手放せば必ず入力が空く。
        // ほかが使っているときに手放すと、ほかの録音が無効になることがある(Quest 2 で確認)ので、案内を出すだけにする
        if (others == 0 && isHolding() && android.os.SystemClock.elapsedRealtime() - lastHealAt > 3000) {
            tryHeal("alone");
        }
    }

    /** 自分しか録音していないことを確かめてから手放し、入力が空くのを最大 2 秒待って、すぐに開き直す */
    private void tryHeal(String why) {
        if (healing || holdDisabled) return;
        List<AudioRecordingConfiguration> nowCfg = am.getActiveRecordingConfigurations();
        if (nowCfg != null) for (AudioRecordingConfiguration c : nowCfg) {
            if (mySession == 0 || c.getClientAudioSessionId() != mySession) {
                EventLog.i("heal (" + why + ") skipped: another capture is active");
                return;
            }
        }
        healing = true;
        lastHealAt = android.os.SystemClock.elapsedRealtime();
        EventLog.i("heal (" + why + "): releasing to let the input close, route=" + routeName(route)
                + " fails=" + healFails);
        updateNotification();
        new Thread(() -> {
            Thread w = worker;
            worker = null;
            if (w != null) {
                w.interrupt();
                try { w.join(1000); } catch (InterruptedException ignored) { }
            }
            long t0 = android.os.SystemClock.elapsedRealtime();
            boolean idle = false;
            while (android.os.SystemClock.elapsedRealtime() - t0 < 2000) {
                List<AudioRecordingConfiguration> now = am.getActiveRecordingConfigurations();
                if (now == null || now.isEmpty()) { idle = true; break; }
                try { Thread.sleep(10); } catch (InterruptedException e) { break; }
            }
            EventLog.i("heal (" + why + "): input idle=" + idle + " after "
                    + (android.os.SystemClock.elapsedRealtime() - t0) + " ms, re-grabbing");
            healing = false;
            ensureHolding("heal_" + why);
            lastHealAt = android.os.SystemClock.elapsedRealtime();  // 次の試みは開き直してから 3 秒以上あける
            main.postDelayed(() -> {
                boolean ok = route == ROUTE_PROCESSED;
                if (ok) healFails = 0; else if (!"alone".equals(why)) healFails++;
                EventLog.i("heal (" + why + ") result: route=" + routeName(route) + " fails=" + healFails);
                updateNotification();
            }, 1000);
        }, "micdibs-heal").start();
    }

    private static int activeCount(List<AudioRecordingConfiguration> configs) {
        int n = 0;
        if (configs != null) for (AudioRecordingConfiguration c : configs) if (!c.isClientSilenced()) n++;
        return n;
    }

    private Notification buildNotification() {
        String text = statusText();
        statusLine = text;
        String big = text;
        // 自分で直せなかったときだけ、利用者に案内を出す
        if (!healing && (route == ROUTE_RAW || route == ROUTE_UNKNOWN)) {
            big = text + "\n" + guidance();
        }
        return new Notification.Builder(this, "guard")
                .setContentTitle("MicDibs")
                .setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(big))
                .setSmallIcon(android.R.drawable.ic_btn_speak_now)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .build();
    }

    private void updateNotification() {
        try {
            nm.notify(1, buildNotification());
        } catch (Throwable e) {
            Log.w(TAG, "notification update failed: " + e);
        }
    }

    private String guidance() {
        if (REBUILDS_ON_WAKE) {
            return ja ? "電源ボタンでスリープして、15 秒ほど置いてから起こすと直ります。"
                      : "Press the power button to sleep, wait about 15 seconds, then wake the headset to fix it.";
        }
        // Quest 3/3S: 全員がマイクを手放す必要がある。VD を閉じてスリープすると、システム側も止まり MicDibs だけが残るので、MicDibs が開き直せる
        return ja ? "VD を終了し、電源ボタンでスリープして 15 秒ほど置いてから起こし、VD を起動し直してください。"
                  : "Close Virtual Desktop, press the power button to sleep, wait about 15 seconds, wake the headset, then start Virtual Desktop again.";
    }

    String statusText() {
        boolean held = mySession != 0;
        String hold = held ? (ja ? "マイク確保中" : "Mic held") : (ja ? "マイク未確保" : "Mic not held");
        if (held && mySilenced) hold += ja ? "(スリープ中)" : " (asleep)";
        if (holdDisabled) hold += ja ? "【検証: 保持停止中】" : " [test: hold disabled]";
        if (healing) hold += ja ? "(経路を直しています)" : " (fixing route)";
        String r;
        switch (route) {
            case ROUTE_PROCESSED: r = ja ? "正常" : "OK"; break;
            case ROUTE_RAW: r = ja ? "要注意" : "Check"; break;
            case ROUTE_CLOSED: r = ja ? "閉じている" : "closed"; break;
            default: r = ja ? "不明" : "unknown";
        }
        return hold + (ja ? "・経路: " : " / route: ") + r;
    }

    private static String routeName(int r) {
        switch (r) {
            case ROUTE_CLOSED: return "closed";
            case ROUTE_PROCESSED: return "processed";
            case ROUTE_RAW: return "RAW";
            default: return "unknown";
        }
    }

    private void logConfigs(String why, List<AudioRecordingConfiguration> configs) {
        StringBuilder b = new StringBuilder("configs (" + why + ", mine=" + mySession + "):");
        if (configs != null) {
            for (AudioRecordingConfiguration c : configs) {
                b.append(" [src=").append(c.getClientAudioSource())
                        .append(" sess=").append(c.getClientAudioSessionId())
                        .append(" silenced=").append(c.isClientSilenced())
                        .append("]");
            }
        }
        Log.i(TAG, b.toString());
    }

    // ---------------------------------------------------------------- 検証用の操作

    private void runDebug(String cmd, Intent i) {
        Log.i(TAG, "debug " + cmd + " BEFORE: mode=" + am.getMode() + " micMute=" + am.isMicrophoneMute()
                + " " + statusText());
        switch (cmd) {
            case "setmode": {
                long secs = i.getIntExtra("secs", 5);
                am.setMode(AudioManager.MODE_IN_COMMUNICATION);
                Log.i(TAG, "debug setmode: now mode=" + am.getMode() + ", back to NORMAL in " + secs + " s");
                main.postDelayed(() -> {
                    am.setMode(AudioManager.MODE_NORMAL);
                    Log.i(TAG, "debug setmode AFTER: mode=" + am.getMode());
                }, secs * 1000);
                break;
            }
            case "mute": {
                long ms = i.getIntExtra("ms", 1000);
                am.setMicrophoneMute(true);
                Log.i(TAG, "debug mute: micMute=" + am.isMicrophoneMute() + ", unmute in " + ms + " ms");
                main.postDelayed(() -> {
                    am.setMicrophoneMute(false);
                    Log.i(TAG, "debug mute AFTER: micMute=" + am.isMicrophoneMute());
                }, ms);
                break;
            }
            case "prefdev":
            case "restart":
                if (!isHolding()) Log.w(TAG, "debug " + cmd + ": not holding, nothing to do");
                pending = cmd;  // 録音スレッドで実行する
                break;
            case "hold_off":
                holdDisabled = true;
                Thread w = worker;
                worker = null;
                if (w != null) w.interrupt();
                Log.i(TAG, "debug hold_off: released, will not re-grab until hold_on");
                break;
            case "hold_on":
                holdDisabled = false;
                ensureHolding("hold_on");
                break;
            case "status":
            default:
                break;
        }
        updateNotification();
        Log.i(TAG, "debug " + cmd + " requested; " + statusText());
    }

    /** 録音スレッドの中で、保留中の検証操作を行う */
    private void runPending(AudioRecord rec) {
        String cmd = pending;
        if (cmd == null) return;
        pending = null;
        try {
            if ("restart".equals(cmd)) {
                rec.stop();
                rec.startRecording();
                Log.i(TAG, "debug restart AFTER: state=" + rec.getRecordingState() + " session=" + rec.getAudioSessionId());
            } else if ("prefdev".equals(cmd)) {
                AudioDeviceInfo builtin = null;
                for (AudioDeviceInfo d : am.getDevices(AudioManager.GET_DEVICES_INPUTS)) {
                    if (d.getType() == AudioDeviceInfo.TYPE_BUILTIN_MIC) { builtin = d; break; }
                }
                boolean a = rec.setPreferredDevice(null);
                boolean b = builtin != null && rec.setPreferredDevice(builtin);
                AudioDeviceInfo routed = rec.getRoutedDevice();
                Log.i(TAG, "debug prefdev AFTER: clear=" + a + " set_builtin=" + b
                        + " builtin=" + (builtin == null ? "none" : builtin.getId())
                        + " routed=" + (routed == null ? "none" : routed.getType() + "/" + routed.getId()));
            }
        } catch (Throwable e) {
            Log.w(TAG, "debug " + cmd + " failed: " + e);
        }
    }

    // ---------------------------------------------------------------- 録音

    /** 録音を開いて、途切れたら開き直す。サービスが止まるか検証で止めるまで終わらない */
    private void holdLoop(String reason) {
        // ウェイクロックは取らない(スリープ中は録音側が止まっていても、開いたままであればよい)
        int min = AudioRecord.getMinBufferSize(SR, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
        byte[] buf = new byte[1920];
        String why = reason;
        try {
            while (!Thread.currentThread().isInterrupted() && worker == Thread.currentThread()) {
                AudioRecord rec = open(why, min);
                if (rec == null) return;  // 割り込まれた
                main.post(this::updateNotification);
                try {
                    while (!Thread.currentThread().isInterrupted()) {
                        runPending(rec);
                        int n = rec.read(buf, 0, buf.length);  // 中身は使わない(読み捨て)
                        if (n < 0) {
                            EventLog.w("read error " + n + ", reopening");
                            why = "read_error_" + n;
                            break;
                        }
                        if (rec.getRecordingState() != AudioRecord.RECORDSTATE_RECORDING) {
                            EventLog.w("record stopped by system, reopening");
                            why = "stopped";
                            break;
                        }
                        if (n == 0) Thread.sleep(10);  // 何も返らないときに空回りしない
                    }
                } finally {
                    mySession = 0;
                    try { rec.stop(); } catch (Throwable ignored) { }
                    rec.release();
                    EventLog.i("released mic (" + why + ")");
                    main.post(this::updateNotification);
                }
            }
        } catch (InterruptedException e) {
            // サービス停止、または検証で保持を止めた
        } catch (Throwable e) {
            EventLog.e("hold failed: " + e);
        } finally {
            if (worker == Thread.currentThread()) {
                worker = null;
                // サービスが動いている限り、すぐに持ち直す
                main.post(() -> ensureHolding("restart_after_failure"));
            }
        }
    }

    /** 開けるまで再試行する。最初の 5 秒は 20 ms ごと、その後は 500 ms ごと */
    private AudioRecord open(String reason, int min) throws InterruptedException {
        long t0 = SystemClock.elapsedRealtime();
        for (int attempt = 1; ; attempt++) {
            if (Thread.currentThread().isInterrupted()) return null;
            AudioRecord rec = null;
            try {
                rec = new AudioRecord(MediaRecorder.AudioSource.VOICE_COMMUNICATION, SR,
                        AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, Math.max(min, 9600));
                if (rec.getState() == AudioRecord.STATE_INITIALIZED) {
                    rec.startRecording();
                    if (rec.getRecordingState() == AudioRecord.RECORDSTATE_RECORDING) {
                        mySession = rec.getAudioSessionId();
                        EventLog.i("grabbed mic (" + reason + ") after " + (SystemClock.elapsedRealtime() - t0)
                                + " ms, attempt " + attempt + ", session " + mySession);
                        return rec;
                    }
                }
            } catch (Throwable e) {
                if (attempt == 1) EventLog.w("open failed: " + e);
            }
            if (rec != null) rec.release();
            long waited = SystemClock.elapsedRealtime() - t0;
            if (attempt == 1 || attempt % 50 == 0) EventLog.w("could not open mic yet (" + reason + "), " + waited + " ms");
            Thread.sleep(waited < 5000 ? 20 : 500);
        }
    }

    // ---------------------------------------------------------------- 記録(不具合報告用)

    private final java.util.HashMap<Integer, String> lastCaptures = new java.util.HashMap<>();

    /** ほかのアプリも含めた録音の開始・終了・消音の変化を記録する(誰のものかは Android の制限で種類とセッションしか分からない) */
    private void logCaptureChanges(List<AudioRecordingConfiguration> configs) {
        java.util.HashMap<Integer, String> now = new java.util.HashMap<>();
        if (configs != null) for (AudioRecordingConfiguration c : configs) {
            now.put(c.getClientAudioSessionId(), describe(c) + (c.isClientSilenced() ? " silenced" : ""));
        }
        for (java.util.Map.Entry<Integer, String> e : now.entrySet()) {
            String before = lastCaptures.get(e.getKey());
            if (before == null) EventLog.i("capture started: " + e.getValue());
            else if (!before.equals(e.getValue())) EventLog.i("capture changed: " + e.getValue());
        }
        for (java.util.Map.Entry<Integer, String> e : lastCaptures.entrySet()) {
            if (!now.containsKey(e.getKey())) EventLog.i("capture stopped: " + e.getValue());
        }
        lastCaptures.clear();
        lastCaptures.putAll(now);
    }

    private String describe(AudioRecordingConfiguration c) {
        boolean mine = mySession != 0 && c.getClientAudioSessionId() == mySession;
        return (mine ? "MicDibs " : "other ") + EventLog.sourceName(c.getClientAudioSource())
                + " sess=" + c.getClientAudioSessionId();
    }

    private String describe(List<AudioRecordingConfiguration> configs) {
        if (configs == null || configs.isEmpty()) return "none";
        StringBuilder b = new StringBuilder();
        for (AudioRecordingConfiguration c : configs) {
            if (b.length() > 0) b.append(", ");
            b.append(describe(c)).append(c.isClientSilenced() ? " silenced" : "");
        }
        return b.toString();
    }

    private String describeActive(List<AudioRecordingConfiguration> configs) {
        StringBuilder b = new StringBuilder();
        if (configs != null) for (AudioRecordingConfiguration c : configs) {
            if (c.isClientSilenced()) continue;
            if (b.length() > 0) b.append(", ");
            b.append(describe(c));
        }
        return b.length() == 0 ? "none" : b.toString();
    }

    private String statusRouteJa() {
        switch (route) {
            case ROUTE_PROCESSED: return "正常";
            case ROUTE_RAW: return "要注意";
            case ROUTE_CLOSED: return "閉じている";
            default: return "不明";
        }
    }

    private String appVersion() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Throwable e) {
            return "?";
        }
    }
}