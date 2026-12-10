package io.github.stack12al.micdibs;

import android.Manifest;
import android.app.Activity;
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
        } else {
            toast("マイクの許可がないため MicDibs は動作できません。もう一度開いて許可してください。",
                    "MicDibs needs microphone permission. Open it again and allow it.");
            finish();
        }
    }

    private void startGuard() {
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
