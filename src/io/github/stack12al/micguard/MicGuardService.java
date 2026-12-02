package io.github.stack12al.micguard;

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
import android.os.IBinder;
import android.os.PowerManager;
import android.os.SystemClock;
import android.util.Log;

import java.util.List;

/**
 * 復帰(画面ON)の瞬間に、通話用(VOICE_COMMUNICATION)でマイクを先に開く。
 * Quest は最初にマイクを開いたクライアントの種類で入力の DSP 経路を決めるため、
 * リップシンク(処理なし UNPROCESSED)より先に開けば、エコー除去ありの経路になる。
 * 他の VOICE_COMMUNICATION 録音(VD)が始まったのを確認してから手放す。
 */
public class MicGuardService extends Service {
    static final String TAG = "MicGuard";
    static final int SR = 48000;

    private volatile Thread worker;
    private boolean registered = false;
    private long holdAfterOtherMs = 5000;   // 他の通話用録音を確認してから手放すまで
    private long maxHoldMs = 90000;         // 最長で握る時間
    private boolean holdForever = false;    // true なら手放さない

    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            Log.i(TAG, "broadcast " + i.getAction());
            grab("screen_on");
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("guard", "MicGuard", NotificationManager.IMPORTANCE_LOW));
        Notification n = new Notification.Builder(this, "guard")
                .setContentTitle("MicGuard")
                .setContentText("復帰時にマイクの経路を確保します")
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
        f.setPriority(IntentFilter.SYSTEM_HIGH_PRIORITY);
        registerReceiver(receiver, f);
        registered = true;
        Log.i(TAG, "service started");
    }

    @Override
    public int onStartCommand(Intent i, int flags, int id) {
        if (i != null) {
            holdAfterOtherMs = i.getLongExtra("hold_after_ms", holdAfterOtherMs);
            maxHoldMs = i.getLongExtra("max_hold_ms", maxHoldMs);
            holdForever = i.getBooleanExtra("hold_forever", holdForever);
            if (i.getBooleanExtra("grab_now", false)) grab("manual");
        }
        Log.i(TAG, "config hold_after_ms=" + holdAfterOtherMs + " max_hold_ms=" + maxHoldMs + " hold_forever=" + holdForever);
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        if (registered) unregisterReceiver(receiver);
        Thread w = worker;
        if (w != null) w.interrupt();
        Log.i(TAG, "service stopped");
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent i) {
        return null;
    }

    /** 画面ON直後に呼ばれる。前の録音が残っていれば止めて、すぐ開き直す */
    synchronized void grab(final String reason) {
        Thread old = worker;
        if (old != null) old.interrupt();
        Thread t = new Thread(() -> hold(reason), "micguard");
        t.setPriority(Thread.MAX_PRIORITY);
        worker = t;
        t.start();
    }

    private void hold(String reason) {
        long t0 = SystemClock.elapsedRealtime();
        AudioRecord rec = null;
        PowerManager.WakeLock wl = null;
        try {
            wl = getSystemService(PowerManager.class)
                    .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "micguard:hold");
            wl.acquire(maxHoldMs + 5000);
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
                        Log.i(TAG, "grabbed mic (" + reason + ") after " + (SystemClock.elapsedRealtime() - t0)
                                + " ms, attempt " + attempt + ", session " + rec.getAudioSessionId());
                        break;
                    }
                }
                rec.release();
                rec = null;
                if (SystemClock.elapsedRealtime() - t0 > 5000) {
                    Log.w(TAG, "could not open mic within 5 s");
                    return;
                }
                Thread.sleep(20);
            }
            if (rec == null) return;

            AudioManager am = getSystemService(AudioManager.class);
            byte[] buf = new byte[1920];
            long seenOther = 0;
            while (!Thread.currentThread().isInterrupted()) {
                rec.read(buf, 0, buf.length);  // 中身は使わない(読み捨て)
                long now = SystemClock.elapsedRealtime();
                if (holdForever) continue;
                if (seenOther == 0 && otherVoiceComm(am, rec.getAudioSessionId())) {
                    seenOther = now;
                    Log.i(TAG, "other VOICE_COMMUNICATION capture seen after " + (now - t0) + " ms");
                }
                if (seenOther != 0 && now - seenOther >= holdAfterOtherMs) break;
                if (now - t0 >= maxHoldMs) {
                    Log.w(TAG, "max hold reached without seeing another capture");
                    break;
                }
            }
        } catch (InterruptedException e) {
            // 次の grab に置き換えられた
        } catch (Throwable e) {
            Log.e(TAG, "hold failed", e);
        } finally {
            if (rec != null) {
                try { rec.stop(); } catch (Throwable ignored) { }
                rec.release();
                Log.i(TAG, "released mic after " + (SystemClock.elapsedRealtime() - t0) + " ms");
            }
            if (wl != null && wl.isHeld()) wl.release();
        }
    }

    /** 自分以外に VOICE_COMMUNICATION の録音があるか(VD を想定) */
    private static boolean otherVoiceComm(AudioManager am, int mySession) {
        List<AudioRecordingConfiguration> list = am.getActiveRecordingConfigurations();
        for (AudioRecordingConfiguration c : list) {
            if (c.getClientAudioSessionId() != mySession
                    && c.getClientAudioSource() == MediaRecorder.AudioSource.VOICE_COMMUNICATION) {
                return true;
            }
        }
        return false;
    }
}
