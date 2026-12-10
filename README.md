# MicDibs

Meta Quest 3 / 3S / Quest 2（Horizon OS v2.9 以降）で、Virtual Desktop（VD）経由の VRChat などを使うときに、自分の声が小さくなったり相手の声をマイクが拾ってしまったりする不具合を防ぐ非公式アプリです。

[English version](#micdibs-english)

## どんな不具合を防ぐのか

Horizon OS v2.9 以降の Quest で VD 経由の VRChat などを使うと、次の不具合が起きることがあります。

- 相手の声やゲーム音がマイクに回り込む
- 自分の声が小さくなる

マイクの入口が空いた瞬間に、Quest のシステムが加工なし（エコー消しなし）の方式で先にマイクを開くと、そのあと開いた VD もその経路に乗ってしまうことが原因です。

MicDibs は、通話用の方式で先にマイクを開き、スリープ中も含めて常に持ち続けることで、正しい経路を確保します。仕組みの詳細は下の「[不具合の原因と MicDibs の仕組み](#不具合の原因と-micdibs-の仕組み)」で説明しています。

## インストール（PC 不要）

> [!NOTE]
> スクリーンショットは開発当時のものです。画像内では旧名称「MicGuard」と表示されていますが、現在は「MicDibs」に変わっています。

1. Quest のブラウザで **`stack12al.github.io/MicDibs`** を開き（大文字・小文字を区別して入力してください）、「APK をダウンロード」を押します。[Releases](https://github.com/stack12al/MicDibs/releases/latest) から `MicDibs-x.y.z.apk` をダウンロードすることもできます。
2. **ファイル** アプリを開き、「ダウンロード」にある APK の横の「…」を押します。

   <img src="docs/images/install-1-downloads.jpg" width="480" alt="ファイルアプリのダウンロードに MicDibs の APK がある">

3. 「**使用するアプリを選択**」→「**パッケージインストーラー**」（画面上では「パッケージ…」と表示）を選びます。

   <img src="docs/images/install-2-menu.jpg" width="400" alt="… メニューの「使用するアプリを選択」"> <img src="docs/images/install-3-package.jpg" width="400" alt="「パッケージ…」を選ぶ">

4. 初回のみ「この提供元からの不明なアプリをインストールすることはできません」と表示されます。「**設定**」を押し、「**この提供元のアプリを許可**」をオンにしたあと、前の画面に戻ります。

   <img src="docs/images/install-4-blocked.jpg" width="400" alt="提供元の許可を求めるダイアログ"> <img src="docs/images/install-5-allow.jpg" width="400" alt="「この提供元のアプリを許可」のスイッチ">

5. 確認画面が出たら「**インストール**」を押し、完了後に「**開く**」を押します。マイクの権限を求められたら許可してください。MicDibs の画面に「MicDibs が動作中です」と表示されれば完了です。画面は「閉じる」で閉じてかまいません。

   <img src="docs/images/install-6-confirm.jpg" width="400" alt="インストールの確認"> <img src="docs/images/install-7-done.jpg" width="400" alt="インストール完了、「開く」">

6. 次回からは「提供元不明」の一覧から開きます（下の「[MicDibs の開き方](#micdibs-の開き方)」を参照）。

PC（SideQuest または ADB）からインストールする方法は、下の「[PC からインストールする場合](#pc-からインストールする場合)」を参照してください。

### MicDibs の開き方

ストア以外からインストールしたアプリは通常のアプリ一覧には表示されず、「提供元不明」の一覧に表示されます。

1. 下のメニューバーにある **アプリライブラリ**（9 つの点のアイコン）を押します。

   <img src="docs/images/launch-1-library-button.jpg" width="360" alt="メニューバーのアプリボタン">

2. アプリ一覧の **左端にある「≡」（リスト）ボタン** を押します。虫眼鏡アイコンのすぐ下です。

   <img src="docs/images/launch-2-list-icon.jpg" width="110" alt="アプリ一覧の左端の ≡ ボタン">

3. 開いたメニューから「**提供元不明**」を選びます。

   <img src="docs/images/launch-3-unknown-sources.jpg" width="360" alt="メニューの「提供元不明」">

4. 一覧の **MicDibs** (`io.github.stack12al.micdibs`) を押すと起動します。

   <img src="docs/images/install-8-unknown.jpg" width="480" alt="提供元不明の一覧に MicDibs がある">

## 使い方

### 普段の使い方

1. Quest を起動したら、**VD を起動する前に**「提供元不明」から MicDibs を一度だけ開きます（この順番がいちばん確実です）。画面に「MicDibs が動作中です」と表示されたら、「閉じる」で閉じてかまいません。
2. あとはいつもどおり Virtual Desktop で PC につなぎ、VRChat などを起動します。MicDibs を操作する必要はありません。
3. MicDibs はバックグラウンドで動き続け、スリープ中も含めてマイクを常に持ち続けます。

### 通知の表示と直し方

MicDibs の動作中は、マイクの状態が通知に表示されます。表示は、マイクが最初にどの方式で開かれたかから推定したものです。

- **正常**: 通話用の正しい経路でマイクが確保されています。そのまま使えます。
- **要注意**: マイクの経路が異常な可能性があります。
- **不明**: MicDibs を開いたとき、すでにほかのアプリ（VD など）がマイクを使っていた場合に出ます。インストール直後や再起動後に開いたときに出やすく、実際は正常なこともあります。VD を使っている最中に MicDibs を開き直したときも、次にマイクが空くまで「不明」のままです。

「要注意」や「不明」のときは、通知に直し方が出ます。声の不具合が出ているときは、お使いの機種に合わせて次の手順で直してください。

- **Quest 2**: 電源ボタンで一度スリープし、15 秒ほど置いてから起こすと直ります。
- **Quest 3 / 3S**: VD を終了 → 電源ボタンでスリープし、15 秒ほど置いてから起こす → VD を起動、の順で直ります。（Quest 3 では、誰かがマイクを持っている間はスリープ復帰だけでは経路が作り直されないためです）

なお、ほかのアプリがマイクを使っている間は、相手の録音を止めてしまわないよう、MicDibs が自分からマイクを手放すことはありません。

### ご注意

- **マイク使用中の表示が出たままになります。** スリープ中も含めてマイクを持ち続けるための正常な動作です。MicDibs は音を保存も送信もしません。
- **Quest を再起動したあとは、MicDibs を一度開き直す必要があります。** Android の制限で、起動時に自動で動かし始めることができないためです。設定から強制停止したあとも同様に開き直してください（すでに動いているときに開き直しても問題ありません）。

### 不具合の報告

それでも不具合が改善しない場合は、MicDibs を開いたときの画面から報告できます。

1. 「**不具合を報告**」を押します。ログがコピーされ、報告フォームが開きます。
2. フォームの「ログ」欄を長押しして「貼り付け」を選び、起きたことを書いて送信してください。

ログには MicDibs 自身の記録だけが入っています。Horizon OS・VD・MicDibs のバージョン、機種、マイクの状態の移り変わり（マイクの確保、経路の推定、スリープ、ほかのアプリの録音の開始と終了）です。音声は入っていません。

フォームに貼り付けられないときは、「**ログを保存**」を押してください。ファイル アプリの「ダウンロード」にテキストファイルとして保存されます。

GitHub の [Issues](https://github.com/stack12al/MicDibs/issues) でも受け付けています。

## 不具合の原因と MicDibs の仕組み

<details>
<summary>原因と試験・測定データを表示</summary>

### 原因

1. マイクの入口が空いた瞬間に、Quest のシステム（声に合わせてアバターの口を動かす機能など）が、エコー消しなどの加工を行わない方式で先にマイクを開くことがあります。
2. Quest 内部では、最初にマイクを開いたアプリの方式でマイクの経路が決まり、そのあとから開いた VD も同じ経路に乗ってしまいます。
3. 加工なしの経路に乗ると、エコー消しやノイズ抑制が働かず、相手の声やゲーム音の回り込み、自分の声の低下が起きます。

ログの見方や実装の詳細は [docs/technical.md](docs/technical.md) にまとめています。

### MicDibs の動作

- 起動すると、エコー消しなどが有効な通話用の方式でマイクを開き、スリープ中も含めて常に持ち続けます。
- これまではスリープ復帰のあとにマイクを取りに行っていたため、長めのスリープのあとに VD が一瞬マイクを閉じると、そのすき間にシステムへ先を越されることがありました。常に持ち続けることで、このすき間が生まれません。
- MicDibs だけがマイクを使っている状態で経路が崩れたときは、自分で取り直します。
- マイクから読み取った音はその場で破棄しており、通信の権限も持っていません。

### 測定例

Quest 3 / VD 1.34.25.0 で、PC から流した音がマイクにどれだけ回り込むかを測った結果は次のとおりです。

| 状態 | 回り込み |
|---|---|
| 不具合時 | 約 -50〜-55 dB |
| MicDibs あり | 約 -68 dB |
| 正常時 | 約 -73 dB |

* 数値が小さい（マイナスが大きい）ほど回り込みが少なく良好です。

</details>

## PC からインストールする場合

<details>
<summary>SideQuest / ADB でのインストール手順を表示</summary>

PC からインストールする場合（SideQuest、ADB）は、Quest の開発者モードをオンにする必要があります。ヘッドセットだけでインストールする場合は不要です。

### SideQuest を使う場合

1. Quest を PC に接続し、SideQuest を開きます。
2. `MicDibs-x.y.z.apk` を SideQuest のウィンドウにドラッグ&ドロップします。

### ADB を使う場合

```
adb install -r MicDibs-x.y.z.apk
adb shell pm grant io.github.stack12al.micdibs android.permission.RECORD_AUDIO
adb shell am start -n io.github.stack12al.micdibs/.MainActivity
```

### インストール後

1. 上の「[MicDibs の開き方](#micdibs-の開き方)」の手順で **MicDibs** を開きます（ADB の手順で起動した場合は不要です）。
2. マイクの権限を求められたら許可してください（ADB で許可した場合は表示されません）。
3. 画面に「MicDibs が動作中です」と表示されれば完了です。

</details>

## 開発者向け情報

<details>
<summary>停止・アンインストール・動作確認・ビルド</summary>

### 停止・アンインストール

- 停止: `adb shell am start -n io.github.stack12al.micdibs/.MainActivity --es cmd stop`
- アンインストール: 「設定 → アプリ → インストール済み」から MicDibs を選んでアンインストールするか、`adb uninstall io.github.stack12al.micdibs` を実行します。

### 動作確認

Quest を PC に ADB で接続した状態で、次のコマンドを実行すると動作ログを確認できます。

```
adb logcat -s MicDibs
```

### ソースからビルドする

必要なものとビルド手順は、英語版の「[Build from source](#build-from-source)」を参照してください。

</details>

## 注意

- Meta や Virtual Desktop とは関係のない非公式アプリです。
- 対応機種: Quest 3、Quest 3S、Quest 2。
- 動作確認済みの環境: Quest 2・Quest 3（Horizon OS v2.10）、VD 1.34.25.0。Quest 3S はユーザーの方からの報告で動作が確認されています（開発者の手元では試していません）。ほかの環境では挙動が異なる可能性があります。
- OS や VD のアップデートで仕様が変わると、正常に機能しなくなる可能性があります。
- 本アプリは無保証で提供されます（詳細は [LICENSE](LICENSE) を参照してください）。

## 更新履歴

- **1.4.0**: MicDibs を開いたときに、マイクの状態と「不具合を報告」「ログを保存」「閉じる」のボタンを表示するようにしました。不具合の報告用に、MicDibs 自身の動きを記録するようにしました（音声は含みません）。
- **1.3.0**: スリープ中も含めてマイクを常に持ち続けるようにしました。マイクの状態（正常・要注意・不明）と直し方の案内を通知に表示するようにしました。マイクの許可がないときは通知で知らせ、設定画面を開くようにしました。
- **1.2.0**: Quest 2 に対応しました。画面がついている間に VD がマイクの使用をやめたとき（切断・再接続、VD の起動し直し）も、すぐにマイクを確保するようにしました。
- **1.1.0**: アプリ名を MicGuard から MicDibs に変更しました。

# MicDibs (English)

An unofficial app for Meta Quest 3, 3S, and Quest 2 (Horizon OS v2.9 and later) that prevents a bug where using VRChat or other apps over Virtual Desktop (VD) makes your own voice quiet and lets your mic pick up other people's voices.

## The bug

On Quest headsets running Horizon OS v2.9 or later, using VRChat and other apps over Virtual Desktop (VD) can cause:

- Other people's voices and game audio to leak into your mic.
- Your own voice to become quiet.

This happens because, the moment the mic becomes free, the Quest system can open it first without echo cancellation. Any app that opens the mic afterward, including VD, then shares that same path.

MicDibs opens the mic first in voice-call mode and keeps holding it—even during sleep—so the right path stays in place. See "[Cause and how MicDibs works](#cause-and-how-micdibs-works)" below for details.

## Install (no PC)

> [!NOTE]
> The screenshots in the Japanese section were taken during development and show the app's earlier name, "MicGuard". The released app is shown as "MicDibs".

1. In the Quest browser, go to **`stack12al.github.io/MicDibs`** (case-sensitive) and press "Download". You can also get `MicDibs-x.y.z.apk` from [Releases](https://github.com/stack12al/MicDibs/releases/latest).
2. Open the **Files** app → Downloads → tap "…" next to the APK → **Open with** → **Package installer**.
3. On the first install, a dialog says apps from this source can't be installed. Tap **Settings**, enable **Allow from this source**, and go back.
4. Tap **Install**, then **Open**, and allow microphone access. When the MicDibs screen shows "MicDibs が動作中です" (MicDibs is running), you are done. You can close the screen with **閉じる** (Close).
5. From then on, open it from *Unknown Sources* (see below).

To install from a PC (SideQuest or ADB), see "[Install with a PC](#install-with-a-pc)".

### Opening MicDibs

Sideloaded apps do not appear in the normal app list:

1. In the bottom menu bar, select the **app library button** (the 9-dot icon).
2. On the left edge of the library, select the **"≡" list button**, just below the magnifying glass.
3. In the menu that opens, choose **Unknown Sources**.
4. Select **MicDibs** (`io.github.stack12al.micdibs`).

## Everyday use

1. After the Quest starts, open MicDibs once from *Unknown Sources* **before starting VD** (this order is the most reliable). When the screen shows "MicDibs が動作中です" (MicDibs is running), you can close it with **閉じる** (Close).
2. Use Virtual Desktop and VRChat as usual. You don't need to touch MicDibs.
3. MicDibs keeps running in the background and holds the mic continuously, including while the headset is asleep.

### Notification status and how to fix issues

While MicDibs is running, its notification shows the estimated mic status based on which mode opened the mic first:

- **Normal**: The mic is on the proper voice-call path and ready to use.
- **Warning**: The mic path may be in the wrong state.
- **Unknown**: Shown when another app (such as VD) was already using the mic when you opened MicDibs. This often appears right after installing or after a reboot, and the mic may actually be fine. If you reopen MicDibs while VD is in use, it also stays Unknown until the mic is free again.

For Warning and Unknown, the notification shows how to fix it. If your voice sounds wrong, follow the steps for your headset:

- **Quest 2**: Press the power button to put the headset to sleep, wait about 15 seconds, then wake it up.
- **Quest 3 / 3S**: Close VD → press the power button to sleep, wait about 15 seconds, and wake the headset → start VD again. (On Quest 3, the mic path is not rebuilt on wake while another app is still holding the mic.)

MicDibs never releases the mic on its own while another app is using it, so it won't interrupt recording in other apps.

### Notes on daily use

- **The microphone-in-use indicator stays on.** This is expected because MicDibs keeps holding the mic, even during sleep. MicDibs never saves or sends any audio.
- **Reopen MicDibs once after every Quest reboot.** Android does not allow an app to start using the mic automatically at boot. Also reopen it if you force-stopped it in Settings (opening it again while it is already running is harmless).

### Reporting a problem

If the problem still happens, you can report it from the screen that appears when you open MicDibs.

1. Press **不具合を報告** (Report a problem). The log is copied and the report form opens.
2. Long-press the "ログの貼り付け" (log) field in the form, choose **Paste**, describe what happened, and submit.

The log only contains MicDibs's own records: the Horizon OS, VD, and MicDibs versions, your headset model, and how the mic status changed (mic hold, route guess, sleep, other apps' recording starting and stopping). It contains no audio.

If you cannot paste into the form, press **ログを保存** (Save log). It saves a text file to Downloads (Files app).

You can also open an [issue](https://github.com/stack12al/MicDibs/issues) on GitHub.

## Cause and how MicDibs works

<details>
<summary>Show cause, test results, and measurements</summary>

- The moment the mic becomes free, the Quest system (such as audio-driven lip sync) can open it first with raw, unprocessed input (no echo cancellation).
- The Quest audio path is decided by whichever app opens the mic first, and VD joins that same path when it opens the mic afterward.
- When VD ends up on the unprocessed path, echo cancellation and noise suppression are disabled, causing echo and low voice volume.

Technical details (log lines, DSP graph names, implementation): [docs/technical.md](docs/technical.md).

**What MicDibs does**

- When started, it opens the mic in voice-call mode (with echo cancellation enabled) and keeps holding it continuously, including during sleep.
- Earlier versions waited until wake to claim the mic, so if VD briefly closed the mic after a long sleep, the system could beat MicDibs to it. Holding the mic continuously removes that gap.
- If the path breaks while MicDibs is the only app using the mic, it reopens the mic on its own.
- Audio samples are discarded immediately, and the app has no `INTERNET` permission.

Measured echo coupling (Quest 3 / VD 1.34.25.0): about -50 to -55 dB when affected, about -68 dB with MicDibs, and about -73 dB when normal. Lower (more negative) is better.

</details>

## Install with a PC

<details>
<summary>Show SideQuest / ADB steps</summary>

Developer mode must be on to install from a PC. It is not needed for the on-headset install above.

- **SideQuest:** connect the Quest to your PC, open SideQuest, and drag and drop `MicDibs-x.y.z.apk` onto its window.
- **ADB:**

```
adb install -r MicDibs-x.y.z.apk
adb shell pm grant io.github.stack12al.micdibs android.permission.RECORD_AUDIO
adb shell am start -n io.github.stack12al.micdibs/.MainActivity
```

Then open **MicDibs** once from *Unknown Sources* (not needed if you started it with the ADB command above), and allow microphone access if asked.

</details>

## For developers

<details>
<summary>Stop, uninstall, verify, build</summary>

- Stop: `adb shell am start -n io.github.stack12al.micdibs/.MainActivity --es cmd stop`
- Uninstall: Settings → Apps → Installed apps → MicDibs, or `adb uninstall io.github.stack12al.micdibs`
- Logs (with the Quest connected over ADB): `adb logcat -s MicDibs`

### Build from source

Requires the Android SDK (platforms/android-34, build-tools/36.1.0) and JDK 17 or later. Gradle is not needed.

```
.\build.ps1            # debug build -> MicDibs.apk
.\build.ps1 -Release   # release build -> dist\MicDibs-<version>.apk
```

</details>

## Notes

- This app is not affiliated with Meta or Virtual Desktop.
- Supported: Quest 3, Quest 3S, Quest 2.
- Tested on Quest 2 and Quest 3 (Horizon OS v2.10) with VD 1.34.25.0. Quest 3S is confirmed working by user reports (not tested by the developer).
- A future OS or VD update may change this behavior.
- No warranty (see [LICENSE](LICENSE)).

## Changelog

- **1.4.0**: Opening MicDibs now shows the mic status and **不具合を報告** (Report a problem), **ログを保存** (Save log), and **閉じる** (Close) buttons. MicDibs now keeps a log of its own events for problem reports (no audio).
- **1.3.0**: Holds the mic continuously, including during sleep. Added mic status (Normal / Warning / Unknown) and recovery steps to the notification. Shows a notification and opens settings when mic access is missing.
- **1.2.0**: Quest 2 support. MicDibs now also claims the mic when VD stops using it while the screen is on (disconnect/reconnect, VD restart).
- **1.1.0**: Renamed from MicGuard to MicDibs.