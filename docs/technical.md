# 技術的な解説 / Technical notes

English summary at the end.

ここでは、不具合の原因と MicGuard の仕組みを、Android やオーディオに詳しい方向けに説明します。内容は次の環境で `adb` から観察した結果です。Meta の公式な説明ではありません。

- 確認環境:Quest 3、Horizon OS ビルド 53145330025800520、Virtual Desktop 1.34.25.0
- 使ったもの:`dumpsys media.audio_flinger`、`dumpsys audio`、`logcat`、PC から再生したテスト音の回り込み測定

## 1. 症状

スリープから復帰したあと、Virtual Desktop(VD)経由のマイク入力が次のようになります。

- エコー除去(EC)とノイズ抑制(NS)が効いていない。PC から Quest に流した相手の声やゲーム音が、そのままマイクに戻る
- 自分の声のレベルが下がる
- クイック設定でマイクをミュートして解除すると直る。電源ボタンを何度か押すと、たまたま直ることもある

## 2. 原因

### 2.1 復帰時に、OS のリップシンクがマイクを開く

復帰すると、`system_server`(uid 1000)の中の `TrackingServiceProxy` がマイクを開きます。これはアバターの口を音声から動かすリップシンク(audio-driven lip sync)の機能です。TrackingService のログには `LST: 1`(リップシンク有効)と、FACE の fidelity `LOW` が出ていました。

- 音源:`UNPROCESSED`
- 形式:16 kHz
- タイミング:画面 ON から約 1.2 秒後

`dumpsys audio` の RecordActivityMonitor では、`-- source client=UNPROCESSED` で uid 1000 の録音が開始されるのが見えます。

### 2.2 DSP の入力経路は「最初に開いたクライアント」で決まる

Quest のオーディオ HAL では、ハンドセットマイク(`pcm_device_id=0`)の入力グラフは、**最初にマイクを開いたクライアントの音源の種類** で作られます。あとから来たクライアントは、すでに開いているグラフに相乗りします。

`dumpsys media.audio_flinger` の `operation=graph_open phase=end ... pcm_device_id=0` の行で、どちらの経路になったかが分かります。

| 最初に開いたもの | グラフ | 結果 |
|---|---|---|
| リップシンク(UNPROCESSED) | `graph_alias="29 \| DeviceTX_Handset_Mic_StreamTX_RAW_Record"` | EC/NS なしの RAW 経路。VD の VOICE_COMMUNICATION もこれに乗る → 不具合 |
| VD または MicGuard(VOICE_COMMUNICATION) | `graph_alias_status=not_found`(処理ありの通常経路) | 正常。あとからリップシンクが来ても問題なし |

つまり、不具合の正体は **復帰直後のマイクの取り合い(競合)** です。VD は復帰後にストリームを開き直しますが、リップシンクのほうが先に開くと RAW 経路に固定されます。ミュート解除で直るのは、全クライアントのキャプチャが一度止まり、VD が先に開き直す形になってグラフが作り直されるためだと考えられます。

### 2.3 効かなかったこと

- `cmd sensor_privacy` によるマイク切り替え:経路は変わりませんでした
- `com.oculus.vrshell` の FACE_TRACKING 権限の取り消し:リップシンクは止まりませんでした(権限は元に戻してあります)
- リップシンクを止めるユーザー設定:見つかりませんでした

## 3. MicGuard の仕組み

方針は「リップシンクより先に、通話用の音源でマイクを開く」です。

1. `foregroundServiceType="microphone"` のフォアグラウンドサービスとして常駐します(Android 14 では `FOREGROUND_SERVICE_MICROPHONE` と `RECORD_AUDIO` が必要)。
2. 動的に登録したレシーバーで `ACTION_SCREEN_ON` を受けます(`SCREEN_ON` はマニフェストのレシーバーでは受け取れません)。
3. 受け取ったら、優先度最高のスレッドで `AudioRecord`(`VOICE_COMMUNICATION`、48 kHz、モノラル、16 bit)を開きます。復帰直後は開けないことがあるので、20 ms ごとに最長 5 秒まで再試行します。
4. 読み取ったデータはすぐ捨てます。保存も送信もしません(INTERNET 権限なし)。
5. `AudioManager.getActiveRecordingConfigurations()` で、自分以外の `VOICE_COMMUNICATION` 録音(VD)が始まったのを確認します。その 5 秒後にマイクを手放します。確認できない場合も、最長 90 秒で手放します。

VD が同じ処理ありのグラフに相乗りしたあとは、MicGuard が手放してもグラフはそのまま残ります。

### 実測

PC からテスト音を再生し、VD のマイク入力への回り込みを測りました(値が小さいほど良い)。

| 状態 | 回り込み |
|---|---|
| 正常時 | 約 -73 dB |
| 不具合時 | 約 -50〜-55 dB |
| MicGuard あり(復帰後) | 約 -68 dB |

MicGuard ありの初回テストでは、画面 ON から +0.15 秒で MicGuard がマイクを開き、+0.8 秒にリップシンクが来ましたが、グラフは処理ありの経路のままでした。

### 制限

- フォアグラウンドから起動する必要があるため、Quest の再起動後に自動では始まりません。再起動のたびに一度開いてください。
- OS 側の処理順が変わると効かなくなる可能性があります。
- 検証の回数はまだ多くありません。

## 4. 自分で確認する方法

```
# どの経路になったか(最初の pcm_device_id=0 の graph_open を見る)
adb shell dumpsys media.audio_flinger | findstr "graph_open"

# 誰がどの音源で録音しているか
adb shell dumpsys audio | findstr "source client="

# MicGuard の動作
adb logcat -s MicGuard
```

`RAW_Record` が出ていれば不具合の状態、`graph_alias_status=not_found` なら正常です。

---

## English summary

- After sleep→wake, `TrackingServiceProxy` in `system_server` (the audio-driven lip sync, `LST: 1`) opens the mic as `UNPROCESSED` at 16 kHz, about 1.2 s after screen-on.
- The Quest audio HAL builds the handset-mic DSP graph (`pcm_device_id=0`) from **the first client's source type**. Later clients join the existing graph.
- If the lip sync wins, the graph is `29 | DeviceTX_Handset_Mic_StreamTX_RAW_Record` (no EC/NS), and Virtual Desktop's `VOICE_COMMUNICATION` stream joins it: echo and low voice level. If VD wins, you get the processed path (`graph_alias_status=not_found`) and the lip sync joining later is harmless.
- Mute/unmute in Quick Settings fixes it because capture restarts and VD reopens first.
- MicGuard is a microphone foreground service. It listens for `SCREEN_ON`, opens `AudioRecord(VOICE_COMMUNICATION)` immediately (retry every 20 ms for up to 5 s), discards the audio, and releases 5 s after it sees another `VOICE_COMMUNICATION` capture (max 90 s).
- Measured echo coupling: normal about -73 dB, bug about -50 to -55 dB, with MicGuard about -68 dB.
- Observed on Quest 3, Horizon OS build 53145330025800520, VD 1.34.25.0. Not an official explanation from Meta.
