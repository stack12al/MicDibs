# 技術的な解説 / Technical notes

English summary at the end.

ここでは、不具合の原因と MicGuard の仕組みを Android やオーディオに詳しい方向けに説明します。内容は次の環境で `adb` から確認した結果であり、Meta の公式な説明ではありません。

- 確認環境: Quest 3、Horizon OS ビルド 53145330025800520、Virtual Desktop 1.34.25.0
- 調査に使ったもの: `dumpsys media.audio_flinger`、`dumpsys audio`、`logcat`、PC から再生したテスト音の回り込み測定

## 1. 症状

スリープから復帰したあと、Virtual Desktop(VD)経由のマイク入力に次の症状が出ます。

- エコーキャンセル(EC)とノイズ抑制(NS)が効かなくなり、PC から Quest に流した相手の声やゲーム音がそのままマイクに回り込む
- 自分の声の入力レベルが下がる
- クイック設定でマイクをミュートして解除すると直る。電源ボタンを何度か押すと、たまたま直ることもある

## 2. 原因

### 2.1 復帰時に OS のリップシンクがマイクを開く

復帰すると、`system_server`(uid 1000)内の `TrackingServiceProxy` がマイクを開きます。音声からアバターの口を動かすリップシンク(audio-driven lip sync)の機能です。TrackingService のログには、`LST: 1`(リップシンク有効)と FACE の fidelity `LOW` が出力されていました。

- オーディオソース: `UNPROCESSED`
- サンプリングレート: 16 kHz
- タイミング: 画面 ON から約 1.2 秒後

`dumpsys audio` の RecordActivityMonitor では、`-- source client=UNPROCESSED` で uid 1000 の録音が開始されるのが確認できます。

### 2.2 DSP の入力経路は最初に開いたクライアントで決まる

Quest のオーディオ HAL では、ハンドセットマイク(`pcm_device_id=0`)の入力グラフは最初にマイクを開いたクライアントのオーディオソースで作られます。あとから開いたクライアントは、既存のグラフを共有します。

`dumpsys media.audio_flinger` の `operation=graph_open phase=end ... pcm_device_id=0` の行で、どちらの経路になったかを確認できます。

| 最初に開いたクライアント | グラフ | 結果 |
|---|---|---|
| リップシンク(UNPROCESSED) | `graph_alias="29 \| DeviceTX_Handset_Mic_StreamTX_RAW_Record"` | EC/NS なしの RAW 経路。VD の VOICE_COMMUNICATION もこれを使う → 不具合 |
| VD または MicGuard(VOICE_COMMUNICATION) | `graph_alias_status=not_found`(EC/NS が有効な通常経路) | 正常。あとからリップシンクが開いても問題なし |

不具合の原因は、復帰直後にどちらが先にマイクを開くかの競合です。VD は復帰後にストリームを開き直しますが、リップシンクのほうが先に開くと RAW 経路に固定されます。ミュート解除で直るのは、全クライアントのキャプチャが一度停止し、VD が先に開き直してグラフが作り直されるためだと考えられます。

### 2.3 効果がなかった方法

- `cmd sensor_privacy` によるマイク切り替え: 入力経路は変わりませんでした
- `com.oculus.vrshell` の FACE_TRACKING 権限の取り消し: リップシンクは止まりませんでした(権限は元に戻してあります)
- リップシンクを無効にするユーザー設定: 見つかりませんでした

## 3. MicGuard の仕組み

リップシンクより先に、通話用のオーディオソースでマイクを開く方針にしています。

1. `foregroundServiceType="microphone"` のフォアグラウンドサービスとして常駐します(Android 14 では `FOREGROUND_SERVICE_MICROPHONE` と `RECORD_AUDIO` が必要)。
2. 動的に登録した BroadcastReceiver で `ACTION_SCREEN_ON` を受信します(`SCREEN_ON` はマニフェスト登録のレシーバーでは受け取れません)。
3. 受信すると、最高優先度のスレッドで `AudioRecord`(`VOICE_COMMUNICATION`、48 kHz、モノラル、16 bit)を開きます。復帰直後は開けないことがあるため、20 ms ごとに最長 5 秒まで再試行します。
4. 読み取ったデータはすぐに破棄します。保存も送信もしません(INTERNET 権限なし)。
5. `AudioManager.getActiveRecordingConfigurations()` で、自アプリ以外の `VOICE_COMMUNICATION` の録音(VD)が始まったのを確認してから、5 秒後にマイクを解放します。確認できない場合も、最長 90 秒で解放します。

VD が同じ通常経路のグラフを共有したあとは、MicGuard がマイクを解放してもグラフはそのまま残ります。

### 実測

PC からテスト音を再生し、VD のマイク入力への回り込みを測定しました(値が小さいほど回り込みが少ない)。

| 状態 | 回り込み |
|---|---|
| 正常時 | 約 -73 dB |
| 不具合時 | 約 -50〜-55 dB |
| MicGuard あり(復帰後) | 約 -68 dB |

MicGuard ありの初回テストでは、画面 ON から +0.15 秒で MicGuard がマイクを開き、+0.8 秒にリップシンクが開始されましたが、グラフは EC/NS が有効な通常経路のままでした。

### 制限

- フォアグラウンドから起動する必要があるため、Quest の再起動後に自動では開始されません。再起動のたびに一度開いてください。
- OS 側の処理順が変わると効かなくなる可能性があります。
- 検証の回数はまだ多くありません。

## 4. 自分で確認する方法

```
# どの経路になったか(最初の pcm_device_id=0 の graph_open を見る)
adb shell dumpsys media.audio_flinger | findstr "graph_open"

# どのクライアントがどのオーディオソースで録音しているか
adb shell dumpsys audio | findstr "source client="

# MicGuard の動作ログ
adb logcat -s MicGuard
```

`RAW_Record` が出力されていれば不具合の状態、`graph_alias_status=not_found` であれば正常です。

---

## English summary

- After waking from sleep, `TrackingServiceProxy` in `system_server` (audio-driven lip sync, `LST: 1`) opens the mic with the `UNPROCESSED` audio source at 16 kHz, about 1.2 s after screen-on.
- The Quest audio HAL builds the handset-mic DSP graph (`pcm_device_id=0`) from the first client's audio source. Later clients share the existing graph.
- If lip sync opens the mic first, the graph becomes `29 | DeviceTX_Handset_Mic_StreamTX_RAW_Record` (no EC/NS), and Virtual Desktop's `VOICE_COMMUNICATION` stream joins it, causing echo and low voice level. If VD opens it first, the processed path (`graph_alias_status=not_found`) is used and lip sync joining later causes no issue.
- Muting and unmuting in Quick Settings fixes it because capture restarts and VD reopens the mic first.
- MicGuard runs as a microphone foreground service. It listens for `SCREEN_ON`, opens `AudioRecord` with `VOICE_COMMUNICATION` immediately (retrying every 20 ms for up to 5 s), discards the audio, and releases the mic 5 s after detecting another `VOICE_COMMUNICATION` capture (max 90 s).
- Measured echo coupling: normal about -73 dB, bug about -50 to -55 dB, with MicGuard about -68 dB.
- Observed on Quest 3, Horizon OS build 53145330025800520, VD 1.34.25.0. Not an official explanation from Meta.
