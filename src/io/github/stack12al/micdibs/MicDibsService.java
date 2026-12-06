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
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioRecord;
import android.media.AudioRecordingConfiguration;
import android.media.MediaRecorder;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.util.Log;

import java.util.List;

/**
 * 復帰(画面ON)の瞬間に、通話用(VOICE_COMMUNICATION)でマイクを先に開く。
 * Quest は最初にマイクを開いたクライアントの種類で入力の DSP 経路を決めるため、
 * リップシンク(処理なし UNPROCESSED)より先に開けば、エコー除去ありの経路になる。
 * 他の VOICE_COMMUNICATION 録音(VD)が始まったのを確認してから手放す。
 *
 * 1.2: 画面がついている間、他の VOICE_COMMUNICATION 録音(VD)が消えたら(切断・アプリ終了)
 * すぐにマイクを開いて握り、入力を途切れさせない。VD が戻ったら 5 秒後に手放す。
 * 10 分たっても戻らなければ手放し、次の画面ON か、VD の録音が再び現れて消えるまで待つ。
 * 画面OFF では手放す(Quest 2 では VD がスリープ中も入力を保持するため)。
 */
public class MicDibsService extends Service {
    static final String TAG = "MicDibs";
    static final int SR = 48000;

    private volatile Thread worker;
    private boolean registered = false;
    private long holdAfterOtherMs = 5000;   // 他の通話用録音を確認してから手放すまで
    private long maxHoldMs = 90000;         // 画面ON時に握る最長時間
    private long gapMaxHoldMs = 600000;     // VD が消えたあとに握る最長時間(10 分)
    private boolean holdForever = false;    // true なら手放さない

    private volatile int mySession = 0;     // 今握っている録音のセッション(0 なら握っていない)
    private boolean otherPresent = false;   // 直前の時点で他の VOICE_COMMUNICATION 録音があったか
    private AudioManager am;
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
            Log.i(TAG, "broadcast " + i.getAction());
            if (Intent.ACTION_SCREEN_OFF.equals(i.getAction())) {
                if (!holdForever) release("screen_off");
                return;
            }
            grab("screen_on", maxHoldMs);
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("guard", "MicDibs", NotificationManager.IMPORTANCE_LOW));
        Notification n = new Notification.Builder(this, "guard")
                .setContentTitle("MicDibs")
                .setContentText("復帰時と再接続時にマイクの経路を確保します")
                .setSmallIcon(android.R.drawable.ic_btn_speak_now)
                .setOngoing(true)
                .build();
        try {
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE);
        } catch (Throwable e) {
            // マイクの許可がない、または裏からの再開が許されない場合は落ちずに止まる
            Log.e(TAG, "cannot start as microphone service: " + e);
            stopSelf();
            return;
        }
        IntentFilter f = new IntentFilter(Intent.ACTION_SCREEN_ON);
        f.addAction(Intent.ACTION_SCREEN_OFF);
        f.setPriority(IntentFilter.SYSTEM_HIGH_PRIORITY);
        registerReceiver(receiver, f);
        registered = true;
        am = getSystemService(AudioManager.class);
        am.registerAudioRecordingCallback(recCb, main);
        otherPresent = otherVoiceComm(am.getActiveRecordingConfigurations(), 0);
        Log.i(TAG, "service started (gap guard), other VOICE_COMMUNICATION present=" + otherPresent);
    }

    @Override
    public int onStartCommand(Intent i, int flags, int id) {
        if (i != null) {
            holdAfterOtherMs = i.getLongExtra("hold_after_ms", holdAfterOtherMs);
            maxHoldMs = i.getLongExtra("max_hold_ms", maxHoldMs);
            gapMaxHoldMs = i.getLongExtra("gap_max_hold_ms", gapMaxHoldMs);
            holdForever = i.getBooleanExtra("hold_forever", holdForever);
            if (i.getBooleanExtra("grab_now", false)) grab("manual", maxHoldMs);
        }
        Log.i(TAG, "config hold_after_ms=" + holdAfterOtherMs + " max_hold_ms=" + maxHoldMs
                + " gap_max_hold_ms=" + gapMaxHoldMs + " hold_forever=" + holdForever);
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        if (registered) unregisterReceiver(receiver);
        if (am != null) am.unregisterAudioRecordingCallback(recCb);
        Thread w = worker;
        if (w != null) w.interrupt();
        Log.i(TAG, "service stopped");
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent i) {
        return null;
    }

    /** 録音の構成が変わるたびに呼ばれる(メインスレッド)。VD の録音が消えたら、すぐ握る */
    private void onRecordingChanged(List<AudioRecordingConfiguration> configs) {
        boolean now = otherVoiceComm(configs, mySession);
        boolean was = otherPresent;
        otherPresent = now;
        if (was == now) return;
        Log.i(TAG, "other VOICE_COMMUNICATION capture " + (now ? "appeared" : "disappeared"));
        if (now) return;  // 出現後の手放しは hold() のループが受け持つ
        if (!getSystemService(PowerManager.class).isInteractive()) {
            Log.i(TAG, "gap ignored: screen is off");
            return;
        }
        Thread w = worker;
        if (mySession != 0 && w != null && w.isAlive()) {
            Log.i(TAG, "gap: already holding session " + mySession);
            return;
        }
        grab("gap", gapMaxHoldMs);
    }

    /** 握っている録音があれば手放す */
    synchronized void release(String reason) {
        Thread w = worker;
        if (w != null && w.isAlive()) {
            Log.i(TAG, "release requested (" + reason + ")");
            w.interrupt();
        }
        worker = null;
    }

    /** 前の録音が残っていれば止めて、すぐ開き直す */
    synchronized void grab(final String reason, final long limitMs) {
        Thread old = worker;
        if (old != null) old.interrupt();
        Thread t = new Thread(() -> hold(reason, limitMs), "micdibs");
        t.setPriority(Thread.MAX_PRIORITY);
        worker = t;
        t.start();
    }

    private void hold(String reason, long limitMs) {
        long t0 = SystemClock.elapsedRealtime();
        AudioRecord rec = null;
        PowerManager.WakeLock wl = null;
        try {
            wl = getSystemService(PowerManager.class)
                    .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "micdibs:hold");
            wl.acquire(limitMs + 5000);
        } catch (Throwable e) {
            Log.w(TAG, "wakelock unavailable: " + e);  // なくても動作は続ける
            wl = null;
        }
        try {
            int min = AudioRecord.getMinBufferSize(SR, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
            // 開けるまで短い間隔で再試行(復帰直後はオーディオ機器の再開待ちで失敗することがある)
            for (int attempt = 1; !Thread.interrupted(); attempt++) {
                rec = new AudioRecord(MediaRecorder.AudioSource.VOICE_COMMUNICATION, SR,
                        AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, Math.max(min, 9600));
                if (rec.getState() == AudioRecord.STATE_INITIALIZED) {
                    rec.startRecording();
                    if (rec.getRecordingState() == AudioRecord.RECORDSTATE_RECORDING) {
                        mySession = rec.getAudioSessionId();
                        Log.i(TAG, "grabbed mic (" + reason + ") after " + (SystemClock.elapsedRealtime() - t0)
                                + " ms, attempt " + attempt + ", session " + mySession);
                        // 開いた直後の通知では自分の録音を他人と数えていることがあるので、数え直す
                        main.post(() -> onRecordingChanged(am.getActiveRecordingConfigurations()));
                        break;
                    }
                }
                rec.release();
                rec = null;
                if (SystemClock.elapsedRealtime() - t0 > 5000) {
                    Log.w(TAG, "could not open mic within 5 s (" + reason + ")");
                    return;
                }
                Thread.sleep(20);
            }
            if (rec == null) return;

            byte[] buf = new byte[1920];
            long seenOther = 0;
            while (!Thread.currentThread().isInterrupted()) {
                rec.read(buf, 0, buf.length);  // 中身は使わない(読み捨て)
                long now = SystemClock.elapsedRealtime();
                if (holdForever) continue;
                if (seenOther == 0 && otherVoiceComm(am.getActiveRecordingConfigurations(), rec.getAudioSessionId())) {
                    seenOther = now;
                    Log.i(TAG, "other VOICE_COMMUNICATION capture seen after " + (now - t0) + " ms (" + reason + ")");
                }
                if (seenOther != 0 && now - seenOther >= holdAfterOtherMs) break;
                if (now - t0 >= limitMs) {
                    Log.w(TAG, "max hold " + limitMs + " ms reached without seeing another capture (" + reason + ")");
                    break;
                }
            }
        } catch (InterruptedException e) {
            // 次の grab に置き換えられた、または画面OFF
        } catch (Throwable e) {
            Log.e(TAG, "hold failed", e);
        } finally {
            if (rec != null) {
                mySession = 0;
                try { rec.stop(); } catch (Throwable ignored) { }
                rec.release();
                Log.i(TAG, "released mic (" + reason + ") after " + (SystemClock.elapsedRealtime() - t0) + " ms");
            }
            if (wl != null && wl.isHeld()) wl.release();
        }
    }

    /** 自分以外に VOICE_COMMUNICATION の録音があるか(VD を想定) */
    private static boolean otherVoiceComm(List<AudioRecordingConfiguration> list, int mySession) {
        if (list == null) return false;
        for (AudioRecordingConfiguration c : list) {
            if ((mySession == 0 || c.getClientAudioSessionId() != mySession)
                    && c.getClientAudioSource() == MediaRecorder.AudioSource.VOICE_COMMUNICATION) {
                return true;
            }
        }
        return false;
    }
}
