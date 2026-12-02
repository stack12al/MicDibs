package io.github.stack12al.micguard;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import java.util.Locale;

/** 起動されたら常駐サービスを開始(または停止)してすぐ閉じる */
public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        boolean ja = Locale.getDefault().getLanguage().equals("ja");
        Intent i = new Intent(this, MicGuardService.class);
        if ("stop".equals(getIntent().getStringExtra("cmd"))) {
            stopService(i);
            Toast.makeText(this, ja ? "MicGuard を停止しました" : "MicGuard stopped", Toast.LENGTH_LONG).show();
        } else {
            i.putExtras(getIntent());
            startForegroundService(i);
            Toast.makeText(this, ja ? "MicGuard が動作中です(再起動後はもう一度開いてください)"
                    : "MicGuard is running (open it again after a reboot)", Toast.LENGTH_LONG).show();
        }
        finish();
    }
}
