package io.github.stack12al.micdibs;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 起動されたら(必要ならマイクの許可を求めてから)常駐サービスを開始する。
 * 状態と「不具合を報告」「ログを保存」のボタンを表示する(Quest のトーストは先頭の数文字しか見えないため、画面に出す)。
 */
public class MainActivity extends Activity {
    private static final int REQ_MIC = 1;
    private static final int PERM_NOTICE_ID = 2;
    static final String REPORT_FORM_URL =
            "https://docs.google.com/forms/d/e/1FAIpQLSeBW2x5tn0sy9AS98aR1OGNpgE2h532UINC2IpzM-q_uirJXQ/viewform";

    private boolean ja;
    private TextView statusView;
    private String headline = "";
    private final Handler main = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        ja = Locale.getDefault().getLanguage().equals("ja");
        EventLog.init(this);
        String cmd = getIntent().getStringExtra("cmd");
        if ("stop".equals(cmd)) {
            stopService(new Intent(this, MicDibsService.class));
            EventLog.i("stopped by command");
            toast("MicDibs を停止しました", "MicDibs stopped");
            finish();
            return;
        }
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
        buildScreen();
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            startGuard();
        } else {
            EventLog.i("app opened: mic permission not granted, asking");
            setHeadline(t("マイクの許可を確認しています…", "Checking microphone permission…"));
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_MIC);
        }
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        if (code == REQ_MIC && results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) {
            EventLog.i("mic permission granted");
            startGuard();
            return;
        }
        boolean canAskAgain = shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO);
        EventLog.w("mic permission denied (can ask again=" + canAskAgain + ")");
        toast("マイク未許可・停止中", "No mic permission");
        setHeadline(canAskAgain
                ? t("マイクが許可されていないため、MicDibs は動いていません。もう一度開いて「許可」を選んでください。",
                    "MicDibs is not running: microphone permission was denied. Open it again and choose Allow.")
                : t("マイクが許可されていないため、MicDibs は動いていません。設定の「アクセス許可」でマイクをオンにしてから、もう一度 MicDibs を開いてください。",
                    "MicDibs is not running: microphone permission is denied. Turn on Microphone under Permissions in Settings, then open MicDibs again."));
        showPermissionNotice(canAskAgain);
        if (!canAskAgain) {
            // 「設定を保存」などで、もう許可を求められない: アプリの設定画面を開く(この起動につき 1 回だけ)
            openAppSettings();
        }
    }

    private void startGuard() {
        getSystemService(NotificationManager.class).cancel(PERM_NOTICE_ID);
        Intent i = new Intent(this, MicDibsService.class);
        i.putExtras(getIntent());
        startForegroundService(i);
        toast("MicDibs 動作中", "MicDibs running");
        setHeadline(t("MicDibs が動作中です。この画面は閉じてかまいません(Quest を再起動したあとは、もう一度開いてください)。",
                "MicDibs is running. You can close this window (open it again after a Quest reboot)."));
        // サービスが状態を決めるまで少し待ってから表示を更新する
        main.postDelayed(this::refreshStatus, 1500);
    }

    // ---------------------------------------------------------------- 画面

    private void buildScreen() {
        int pad = dp(20);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);
        root.setGravity(Gravity.CENTER_HORIZONTAL);

        TextView title = new TextView(this);
        title.setText("MicDibs");
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24);
        root.addView(title);

        statusView = new TextView(this);
        statusView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        statusView.setPadding(0, dp(12), 0, dp(16));
        root.addView(statusView);

        root.addView(button(t("不具合を報告", "Report a problem"), this::report));
        root.addView(button(t("ログを保存", "Save log"), this::saveLog));
        root.addView(button(t("閉じる", "Close"), this::finish));
        setContentView(root);
    }

    private Button button(String label, Runnable action) {
        Button btn = new Button(this);
        btn.setText(label);
        btn.setAllCaps(false);
        btn.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(8);
        btn.setLayoutParams(lp);
        return btn;
    }

    private void setHeadline(String s) {
        headline = s;
        refreshStatus();
    }

    private void refreshStatus() {
        if (statusView == null) return;
        String s = MicDibsService.statusLine;
        statusView.setText(s.isEmpty() ? headline : headline + "\n\n" + t("状態: ", "Status: ") + s);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 表示の更新だけ。許可を求め直したり、設定を開き直したりはしない
        refreshStatus();
    }

    // ---------------------------------------------------------------- 報告とログ

    /** ログをクリップボードにコピーし、案内を出してから報告フォームを開く */
    private void report() {
        String text = EventLog.report(this);
        try {
            ClipboardManager cm = getSystemService(ClipboardManager.class);
            cm.setPrimaryClip(ClipData.newPlainText("MicDibs log", text));
            EventLog.i("report: log copied to clipboard (" + text.length() + " chars)");
        } catch (Throwable e) {
            EventLog.w("report: clipboard failed: " + e);
            dialog(t("ログをコピーできませんでした。「ログを保存」で保存したファイルを添えてください。",
                    "Could not copy the log. Please use Save log and attach the file."), null);
            return;
        }
        dialog(t("ログをコピーしました。\n\n次に開くフォームの「ログ」欄を長押しして「貼り付け」を選び、起きたことを書いて送信してください。\n\nログには MicDibs 自身の動き(マイクの確保、経路の推定、スリープ、ほかの録音の開始・終了)と端末の機種・OS だけが入っています。音声は入っていません。",
                        "The log was copied.\n\nIn the form that opens next, long-press the \"Log\" field, choose Paste, describe what happened, and submit.\n\nThe log only contains MicDibs's own events (mic hold, route guess, sleep, other captures starting/stopping) and your headset model and OS. No audio."),
                () -> {
                    try {
                        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(REPORT_FORM_URL)));
                    } catch (Throwable e) {
                        EventLog.w("report: cannot open browser: " + e);
                        dialog(t("ブラウザを開けませんでした。次のアドレスを開いてください:\n" + REPORT_FORM_URL,
                                "Could not open the browser. Please open:\n" + REPORT_FORM_URL), null);
                    }
                });
    }

    /** ログを「ダウンロード」フォルダに .txt で保存する(追加の権限は不要) */
    private void saveLog() {
        String name = "MicDibs-log-" + new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(new Date()) + ".txt";
        try {
            ContentValues v = new ContentValues();
            v.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
            v.put(MediaStore.MediaColumns.MIME_TYPE, "text/plain");
            v.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
            Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
            if (uri == null) throw new IllegalStateException("insert returned null");
            try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                out.write(EventLog.report(this).getBytes(StandardCharsets.UTF_8));
            }
            EventLog.i("log saved: Download/" + name);
            dialog(t("ログを保存しました。\n\nファイル アプリの「ダウンロード」にある " + name + " です。",
                    "Saved the log.\n\nIt is " + name + " in Downloads (Files app)."), null);
        } catch (Throwable e) {
            EventLog.w("log save failed: " + e);
            dialog(t("ログを保存できませんでした: " + e.getMessage(), "Could not save the log: " + e.getMessage()), null);
        }
    }

    private void dialog(String message, Runnable onOk) {
        AlertDialog.Builder d = new AlertDialog.Builder(this)
                .setTitle("MicDibs")
                .setMessage(message)
                .setPositiveButton(onOk == null ? "OK" : t("フォームを開く", "Open the form"),
                        (x, w) -> { if (onOk != null) onOk.run(); });
        if (onOk != null) d.setNegativeButton(t("キャンセル", "Cancel"), null);
        d.show();
    }

    // ---------------------------------------------------------------- 許可の案内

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
            // 通知を出せなくても、画面と設定画面で案内する
        }
    }

    private Intent appSettingsIntent() {
        return new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", getPackageName(), null))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    }

    private void openAppSettings() {
        try {
            startActivity(appSettingsIntent());
        } catch (Throwable ignored) {
            // 設定画面を開けない端末では、画面と通知での案内だけにする
        }
    }

    // ---------------------------------------------------------------- 小物

    private String t(String jaText, String enText) {
        return ja ? jaText : enText;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private void toast(String jaText, String enText) {
        Toast.makeText(this, ja ? jaText : enText, Toast.LENGTH_SHORT).show();
    }
}
