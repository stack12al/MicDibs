# MicDibs

Meta Quest 3 で、スリープから復帰したあとに Virtual Desktop のマイクが相手の声を拾ってしまったり、自分の声が小さくなったりする不具合を防ぐ非公式アプリです。

English version below.

---

## どんな不具合を防ぐのか

Horizon OS のあるバージョン以降、次の不具合が報告されています。

- Virtual Desktop(VD)経由の VRChat などで、相手の声やゲーム音がマイクに回り込む
- 自分の声が小さくなる
- クイック設定でマイクをミュートして解除すると直る

### 原因(調査で分かったこと)

1. Quest はスリープから復帰すると、音声からアバターの口を動かすリップシンク機能を起動します。このとき、エコーキャンセルなどの音声処理を行わない設定でマイクを開きます。
2. Quest 内部の音声入力は、最初にマイクを開いたアプリの設定で経路が決まります。
3. 復帰時にリップシンクが VD より先にマイクを開くと、エコーキャンセルやノイズ抑制のない経路になります。VD も同じ経路を使うことになり、音の回り込みが起きます。
4. VD が先にマイクを開けば、エコーキャンセルなどが有効な経路になり、問題は起きません。

ログの見方や DSP グラフ名、実装の詳細は [docs/technical.md](docs/technical.md) にまとめています。

### MicDibs の動作

- 復帰時(画面 ON)に、通話用の設定で先にマイクを開き、エコーキャンセルなどが有効な経路を確保します。
- VD がマイクを使い始めたのを確認してから、5 秒後にマイクを解放します(最長 90 秒)。
- 録音した音声は一切保存も送信もしません。読み取ったデータはすぐに破棄し、インターネットの権限も持っていません。

測定例(Quest 3 / VD 1.34.25.0)では、マイクへの回り込みは次のとおりでした。

| 状態 | 回り込み |
|---|---|
| 不具合時 | 約 -50〜-55 dB |
| MicDibs あり | 約 -68 dB |
| 正常時 | 約 -73 dB |

---

## インストール

> スクリーンショットは開発中のものです。画面上のアプリ名やファイル名は開発中の名前「MicGuard」になっていますが、実際には「MicDibs」と表示されます。

### ヘッドセットだけでインストールする場合(PC 不要)

1. Quest のブラウザで **`stack12al.github.io/MicDibs`** を開き(大文字・小文字もこのとおりに入力してください)、「APK をダウンロード」を押します。[Releases](https://github.com/stack12al/MicDibs/releases/latest) から `MicDibs-x.y.z.apk` をダウンロードしてもかまいません。
2. **ファイル** アプリを開き、「ダウンロード」にある APK の「…」を押します。

   <img src="docs/images/install-1-downloads.jpg" width="480" alt="ファイルアプリのダウンロードに MicDibs の APK がある">

3. 「**使用するアプリを選択**」→「**パッケージ…**(パッケージインストーラー)」を選びます。

   <img src="docs/images/install-2-menu.jpg" width="400" alt="… メニューの「使用するアプリを選択」"> <img src="docs/images/install-3-package.jpg" width="400" alt="「パッケージ…」を選ぶ">

4. 初回だけ「この提供元からの不明なアプリをインストールすることはできません」と表示されます。「**設定**」を押し、「**この提供元のアプリを許可**」をオンにして戻ります。

   <img src="docs/images/install-4-blocked.jpg" width="400" alt="提供元の許可を求めるダイアログ"> <img src="docs/images/install-5-allow.jpg" width="400" alt="「この提供元のアプリを許可」のスイッチ">

5. 「このアプリをインストールしますか?」で「**インストール**」、終わったら「**開く**」を押します。マイクの権限を求められたら許可してください。

   <img src="docs/images/install-6-confirm.jpg" width="400" alt="インストールの確認"> <img src="docs/images/install-7-done.jpg" width="400" alt="インストール完了、「開く」">

6. 以後は「提供元不明」の一覧から開きます(手順は下の「[MicDibs の開き方](#micdibs-の開き方提供元不明)」を参照)。

### SideQuest を使う場合
PC からインストールする場合(SideQuest、ADB)は、Quest の開発者モードをオンにする必要があります。

1. SideQuest で Quest を接続します。
2. `MicDibs-x.y.z.apk` を SideQuest のウィンドウにドラッグ&ドロップします。

### ADB を使う場合
```
adb install -r MicDibs-x.y.z.apk
adb shell pm grant io.github.stack12al.micdibs android.permission.RECORD_AUDIO
adb shell am start -n io.github.stack12al.micdibs/.MainActivity
```

### MicDibs の開き方(提供元不明)

ストア以外からインストールしたアプリは通常のアプリ一覧には表示されず、「提供元不明」の一覧に入ります。

1. 下のメニューバーで、**9 つの点のボタン**(アプリ)を押してアプリ一覧を開きます。

   <img src="docs/images/launch-1-library-button.jpg" width="360" alt="メニューバーのアプリボタン">

2. アプリ一覧の **左端にある「≡」(リスト)のボタン** を押します。虫眼鏡アイコンのすぐ下です。

   <img src="docs/images/launch-2-list-icon.jpg" width="110" alt="アプリ一覧の左端の ≡ ボタン">

3. 開いた「メニュー」で「**提供元不明**」を選びます。

   <img src="docs/images/launch-3-unknown-sources.jpg" width="360" alt="メニューの「提供元不明」">

4. 一覧の **MicDibs**(`io.github.stack12al.micdibs`)を押すと起動します。

   <img src="docs/images/install-8-unknown.jpg" width="480" alt="提供元不明の一覧に MicDibs がある">

   (画像は開発中のもので、「MicGuard」と表示されています。実際には「MicDibs」と表示されます。)

### 初回起動
1. 上の手順で **MicDibs** を開きます。
2. マイクの権限を求められたら許可します(ADB で許可した場合は出ません)。
3. 「MicDibs が動作中です」と表示されて閉じれば完了です。以降はバックグラウンドで動き続けます。

> **入れて開いた直後は、まだ効果はありません。** MicDibs はスリープから復帰した瞬間にマイクを押さえるアプリなので、効き始めるのは次にスリープ→復帰したときからです。いま症状が出ている場合は、一度スリープして復帰するか、クイック設定でマイクのミュートを切り替えてください。

> **Quest を再起動したあとは、もう一度 MicDibs を開いてください。** Android の制限により、起動時にマイクを使うフォアグラウンドサービスを自動で開始できません。

## 使い方

### ふだんの流れ

1. Quest を起動したら、「提供元不明」から MicDibs を一度だけ開きます。「MicDibs が動作中です」と表示されて、すぐに閉じます。画面には何も残りませんが、裏で動いています。
2. あとはいつもどおり Virtual Desktop で PC につなぎ、VRChat などを使います。MicDibs を操作する必要はありません。
3. Quest を外してスリープし、もう一度かぶって復帰したときに、MicDibs が自動でマイクを先に開きます。こちらも操作は不要です。

起動した直後はマイクは正常なので、わざわざスリープさせる必要はありません。ただし、MicDibs を開く前にすでに症状が出ている場合(MicDibs を開く前に一度スリープした場合など)は、その場では直りません。MicDibs が効くのは、開いたあとの復帰からです。その場合は一度スリープして復帰するか、クイック設定でマイクのミュートを切り替えてください。

MicDibs がマイクを開いているのは、復帰してから VD がマイクを使い始めるまでの数秒間だけです(最長 90 秒)。その間、マイク使用中の表示が出ることがありますが、異常ではありません。

### もう一度開く必要があるとき

- Quest を再起動したとき、または電源を完全に切ってから入れたとき
- 設定から MicDibs を強制停止したとき

開き直す必要があるか分からないときは、もう一度開いても問題ありません。二重に動くことはありません。

### それでも症状が出たとき

1. クイック設定でマイクをミュートにして、もう一度解除します。これでその場は直ります。
2. Quest を再起動したあと MicDibs を開き忘れていないか確認し、開き直します。
3. それでも続く場合は、GitHub の [Issues](https://github.com/stack12al/MicDibs/issues) で、Quest と VD のバージョンを添えてお知らせください。

## 停止・アンインストール
- 停止: `adb shell am start -n io.github.stack12al.micdibs/.MainActivity --es cmd stop`
- アンインストール: 設定 → アプリ → インストール済み、または `adb uninstall io.github.stack12al.micdibs`

## 動作確認
```
adb logcat -s MicDibs
```
スリープ復帰のたびに `grabbed mic (screen_on) after XX ms` と出力されていれば動作しています。

## 注意
- Meta や Virtual Desktop とは関係のない非公式アプリです。
- 確認環境: Quest 3、Horizon OS ビルド 53145330025800520、VD 1.34.25.0。ほかの環境では挙動が異なる可能性があります。
- Quest や VD のアップデートで不具合の仕組みが変わると、効かなくなる可能性があります。
- 無保証です(LICENSE を参照)。

---

# MicDibs (English)

An unofficial app for Meta Quest 3 that prevents a sleep-wake bug where the Virtual Desktop microphone picks up other people's voices (echo) and lowers your own voice level.

## The bug and its cause

On recent Horizon OS versions, after waking from sleep:

- Quest's audio-driven lip sync opens the mic with the `UNPROCESSED` audio source about 1 second after wake.
- The Quest audio DSP selects its input path based on whichever client opens the mic first.
- If lip sync opens the mic first, the input uses a raw path without echo cancellation or noise suppression. Virtual Desktop's `VOICE_COMMUNICATION` stream joins that same path, causing echo and low voice volume.
- If VD opens it first, the processed path is used and the mic works normally. Muting and unmuting the mic in Quick Settings fixes it for the same reason.

Technical details (log lines, DSP graph names, implementation): [docs/technical.md](docs/technical.md).

## What MicDibs does

- On wake (`SCREEN_ON`), it opens the mic with `VOICE_COMMUNICATION` first so the processed input path is selected.
- Once VD starts capturing, it waits 5 seconds and releases the mic (max 90 seconds).
- Audio is never stored or transmitted. Samples are read and discarded immediately, and the app has no `INTERNET` permission.

Measured echo coupling (Quest 3 / VD 1.34.25.0): about -50 to -55 dB when affected, about -68 dB with MicDibs, and about -73 dB when normal.

## Install

**On the headset (no PC):**
1. In the Quest browser, go to **`stack12al.github.io/MicDibs`** (case-sensitive) and press "Download". You can also get `MicDibs-x.y.z.apk` from [Releases](https://github.com/stack12al/MicDibs/releases/latest).
2. Open the **Files** app → Downloads → tap "…" on the APK → **Open with** → **Package installer**.
3. On the first install, a dialog says apps from this source can't be installed. Tap **Settings**, enable **Allow from this source**, and go back.
4. Tap **Install**, then **Open**, and allow microphone access.

(The Japanese section above has screenshots of each step. They were taken during development and show the app's earlier name, "MicGuard". The released app is shown as "MicDibs".)

**With a PC** (developer mode must be on): sideload `MicDibs-x.y.z.apk` with SideQuest, or run:

```
adb install -r MicDibs-x.y.z.apk
adb shell pm grant io.github.stack12al.micdibs android.permission.RECORD_AUDIO
adb shell am start -n io.github.stack12al.micdibs/.MainActivity
```

Then open **MicDibs** once from *Unknown Sources*. It does nothing right away: it takes effect from the next sleep and wake. If the problem is happening now, sleep and wake once, or mute and unmute the mic in Quick Settings. Sideloaded apps do not appear in the normal app list:
1. In the bottom menu bar, select the **app library button** (the 9-dot icon).
2. On the left edge of the library, select the **"≡" list button**, just below the magnifying glass.
3. In the menu that opens, choose **Unknown Sources**.
4. Select **MicDibs** (`io.github.stack12al.micdibs`).

**Reopen MicDibs after every Quest reboot.** Android does not allow a microphone foreground service to start automatically at boot.

## Everyday use

1. After the Quest starts, open MicDibs once from *Unknown Sources*. It shows "MicDibs is running" and closes right away. Nothing stays on screen, but it keeps running in the background.
2. Use Virtual Desktop and VRChat as usual. You don't need to touch MicDibs.
3. When you take the headset off and put it back on (sleep and wake), MicDibs opens the mic first automatically.

Right after the Quest starts, the mic is fine, so you don't need to sleep it on purpose. But if the problem is already happening when you open MicDibs (for example, the Quest slept before you opened it), MicDibs won't fix it on the spot; it works from the next wake. Sleep and wake once, or mute and unmute the mic in Quick Settings.

MicDibs holds the mic only for a few seconds after wake, until VD starts using it (90 seconds at most). A microphone-in-use indicator may appear during that time; this is expected.

Open it again after a reboot, after a full power-off, or if you force-stopped it in Settings. Opening it again when it is already running is harmless.

If the problem still happens: mute and unmute the mic in Quick Settings to fix it for now, check that you reopened MicDibs after the last reboot, and if it keeps happening, open an [issue](https://github.com/stack12al/MicDibs/issues) with your Quest and VD versions.

- Stop: `adb shell am start -n io.github.stack12al.micdibs/.MainActivity --es cmd stop`
- Uninstall: `adb uninstall io.github.stack12al.micdibs`
- Verify: `adb logcat -s MicDibs` prints `grabbed mic (screen_on) after XX ms` on each wake.

## Notes
- This app is not affiliated with Meta or Virtual Desktop.
- Tested on Quest 3, Horizon OS build 53145330025800520, VD 1.34.25.0.
- A future OS or VD update may change this behavior.
- No warranty (see LICENSE).

## Build from source

Requires the Android SDK (platforms/android-34, build-tools/36.1.0) and JDK 17 or later. Gradle is not needed.

```
.\build.ps1            # debug build  -> MicDibs.apk
.\build.ps1 -Release   # release build -> dist\MicDibs-<version>.apk
```
