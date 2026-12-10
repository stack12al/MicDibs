package io.github.stack12al.micdibs;

import android.Manifest;
import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.Toast;

import java.util.Locale;

/** 起動されたら(必要ならマイクの許可を求めてから)常駐サービスを開始または停止し、すぐ閉じる */
public class MainActivity extends Activity {
    private static final int REQ_MIC = 1;
    private boolean ja;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        ja = Locale.getDefault().getLanguage().equals("ja");
        if ("stop".equals(getIntent().getStringExtra("cmd"))) {
            stopService(new Intent(this, MicDibsService.class));
            toast("MicDibs を停止しました", "MicDibs stopped");
            finish();
            return;
        }
        String cmd = getIntent().getStringExtra("cmd");
        if (cmd != null && checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            // 検証用の操作(adb から am start ... --es cmd <操作>)。サービスに渡して実行する
            Intent i = new Intent(this, MicDibsService.class);
            i.putExtras(getIntent());
            i.putExtra("debug", cmd);
            startForegroundService(i);
            toast("検証操作: " + cmd, "Test action: " + cmd);
            finish();
            return;
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            startGuard();
        } else {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_MIC);
        }
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        if (code == REQ_MIC && results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) {
            startGuard();
            return;
        }
        // Quest のトーストは先頭の十数文字しか見えないので、短く出して、詳しい案内は通知に残す
        toast("マイク未許可・停止中", "No mic permission");
        boolean canAskAgain = shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO);
        showPermissionNotice(canAskAgain);
        if (!canAskAgain) {
            // 「設定を保存」などで、もう許可を求められない: アプリの設定画面を開く
            openAppSettings();
        }
        finish();
    }

    private static final int PERM_NOTICE_ID = 2;

    private void showPermissionNotice(boolean canAskAgain) {
        try {
            NotificationManager nm = getSystemService(NotificationManager.class);
            nm.createNotificationChannel(new NotificationChannel("perm", "MicDibs", NotificationManager.IMPORTANCE_DEFAULT));
            String text = canAskAgain
                    ? (ja ? "マイクが許可されていないため、MicDibs は動いていません。MicDibs をもう一度開いて「許可」を選んでください。"
                          : "MicDibs is not running: microphone permission was denied. Open MicDibs again and choose Allow.")
                    : (ja ? "マイクが許可されていないため、MicDibs は動いていません。この通知を押して「アクセス許可」でマイクをオンにしてから、MicDibs をもう一度開いてください。"
                          : "MicDibs is not running: microphone permission is denied. Tap here, turn on Microphone under Permissions, then open MicDibs again.");
            Notification.Builder nb = new Notification.Builder(this, "perm")
                    .setContentTitle(ja ? "MicDibs: マイクの許可がありません" : "MicDibs: no microphone permission")
                    .setContentText(text)
                    .setStyle(new Notification.BigTextStyle().bigText(text))
                    .setSmallIcon(android.R.drawable.ic_btn_speak_now)
                    .setAutoCancel(true);
            if (!canAskAgain) {
                nb.setContentIntent(PendingIntent.getActivity(this, 0, appSettingsIntent(), PendingIntent.FLAG_IMMUTABLE));
            }
            nm.notify(PERM_NOTICE_ID, nb.build());
        } catch (Throwable ignored) {
            // 通知を出せなくても、トーストと設定画面で案内する
        }
    }

    private Intent appSettingsIntent() {
        return new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                android.net.Uri.fromParts("package", getPackageName(), null))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    }

    private void openAppSettings() {
        try {
            startActivity(appSettingsIntent());
        } catch (Throwable ignored) {
            // 設定画面を開けない端末では、通知での案内だけにする
        }
    }
    private void startGuard() {
        getSystemService(NotificationManager.class).cancel(PERM_NOTICE_ID);
        Intent i = new Intent(this, MicDibsService.class);
        i.putExtras(getIntent());
        startForegroundService(i);
        String s = MicDibsService.statusLine;
        toast("MicDibs が動作中です(再起動後はもう一度開いてください)" + (s.isEmpty() ? "" : "\n" + s),
                "MicDibs is running (open it again after a reboot)" + (s.isEmpty() ? "" : "\n" + s));
        finish();
    }

    private void toast(String jaText, String enText) {
        Toast.makeText(this, ja ? jaText : enText, Toast.LENGTH_LONG).show();
    }
}
