# MicDibs

Meta Quest 3 / 3S / Quest 2 で、スリープからの復帰や Virtual Desktop の再接続のあとに、VD のマイクが相手の声を拾ってしまったり、自分の声が小さくなったりする不具合を防ぐ非公式アプリです。

v1.2.0 から Quest 2 に対応しました（Quest 2 でも Horizon OS v2.10 から同じ不具合が出るようになりました）。

[English version](#micdibs-english)

---

## どんな不具合を防ぐのか

最近の Horizon OS では、スリープからの復帰や VD の再接続のあとに、次の不具合が報告されています。

- Virtual Desktop（VD）経由の VRChat などで、相手の声やゲーム音がマイクに回り込む
- 自分の声が小さくなる

クイック設定でマイクを一度ミュートにしてから解除すると、一時的に直るのが特徴です。

MicDibs は、スリープからの復帰時や VD の再接続時にマイクを先に確保して、この不具合が起きないようにします。仕組みは下の「[不具合の原因と MicDibs の仕組み](#不具合の原因と-micdibs-の仕組み)」で説明しています。

---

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

5. 確認画面が出たら「**インストール**」を押し、完了後に「**開く**」を押します。マイクの権限を求められたら許可してください。「MicDibs が動作中です」と表示されたあと、画面は自動で閉じます。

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

4. 一覧の **MicDibs**（`io.github.stack12al.micdibs`）を押すと起動します。

   <img src="docs/images/install-8-unknown.jpg" width="480" alt="提供元不明の一覧に MicDibs がある">

---

## 使い方

### 普段の使い方

1. Quest を起動したら、「提供元不明」から MicDibs を一度だけ開きます。「MicDibs が動作中です」と表示されたあと、画面は自動で閉じます。画面には何も残りませんが、バックグラウンドで動き続けます。
2. あとはいつもどおり Virtual Desktop で PC につなぎ、VRChat などを起動します。MicDibs を操作する必要はありません。
3. Quest を外してスリープ状態になり、再びかぶって復帰したときや、VD を切断して再接続したときに、MicDibs が自動でマイクを先に確保します。

### 使い方のポイント

> [!IMPORTANT]
> **Quest を再起動したあとは、もう一度 MicDibs を開いてください。** Android の制限で、Quest の起動時にマイクを使うアプリを自動で動かし始めることができないためです。

- **効果が表れるのは、MicDibs を開いたあとのスリープ復帰や VD の再接続からです。** Quest の起動直後はマイクが正常なため、わざわざスリープさせる必要はありません。すでに症状が出ている場合（MicDibs を開く前に一度スリープしていた場合など）は、一度スリープから復帰させるか、クイック設定でマイクを一度ミュートにしてから解除してください。
- **MicDibs がマイクを使うのは、復帰してから VD がマイクを使い始めて 5 秒たつまでの短い間（最長 90 秒）と、VD を切断してから再接続するまでの間（最長 10 分）だけです。** その間、マイク使用中の表示が出ることがありますが、正常な動作です。
- 次のときは、もう一度 MicDibs を開いてください。
  - Quest を再起動したとき、または電源を完全に切ってから入れたとき
  - 設定から MicDibs を強制停止したとき

  開き直す必要があるか分からないときは、もう一度開いても問題ありません。すでに動いていても多重起動はしません。

### それでも症状が出たとき

1. クイック設定でマイクを一度ミュートにしてから解除します。これで一時的に解消します。
2. Quest を再起動したあと MicDibs を開き忘れていないか確認し、開き直します。
3. それでも改善しない場合は、GitHub の [Issues](https://github.com/stack12al/MicDibs/issues) で、Quest と VD のバージョンを添えてご報告ください。

---

## 不具合の原因と MicDibs の仕組み

<details>
<summary>原因と測定データを表示</summary>

### 原因（調査で分かったこと）

1. Quest はスリープから復帰すると、声に合わせてアバターの口を動かすリップシンク機能が動き始めます。このとき、エコーキャンセルなどの音声処理を行わない設定でマイクを使い始めます。
2. Quest 内部では、最初にマイクを使い始めたアプリの設定で、マイク入力の音声処理の方式が決まります。あとから使うアプリも同じ方式を使います。
3. 復帰時にリップシンクが VD より先にマイクを使い始めると、エコーキャンセルやノイズ抑制のない方式になります。VD もその方式でマイク入力を受け取ることになり、音の回り込みが起きます。
4. VD が先にマイクを使い始めれば、エコーキャンセルなどが有効な方式になり、問題は起きません。ミュートして解除すると直るのも、VD が先にマイクを使い直すためです。
5. 不具合が起きるのは、VD がマイクを使い直すときに、Quest のシステム側が先にマイクを使い始めていた場合です。Quest 3 では復帰の直後に VD がマイクを使い直すことがあるため、復帰のときに起きます。Quest 2 では主に、VD の接続・再接続や VD を起動し直したときに起きます。

ログの見方や DSP グラフ名、実装の詳細は [docs/technical.md](docs/technical.md) にまとめています。

### MicDibs の動作

- 復帰時（画面 ON）に、エコーキャンセルなどが有効な通話用のモードで先にマイクを使い始め、その音声処理の方式を確保します。
- VD がマイクを使い始めてから 5 秒後に、マイクの使用を終えます（VD がマイクを使い始めない場合でも、最長 90 秒で自動的に終了します）。
- （v1.2.0）画面がついている間に VD がマイクの使用をやめたとき（切断や、VD の終了など）は、すぐにマイクを使い始めて、VD が再びマイクを使い始めるまで確保します。VD が戻ってから 5 秒後に終了します。10 分たっても VD が戻らないときや、画面が消えたときも終了します。
- 読み取った音声データはその場で破棄しており、通信の権限も持たないため、音声の保存や外部への送信は一切行いません。

### 測定例

Quest 3 / VD 1.34.25.0 で、PC から流した音がマイクにどれだけ回り込むかを測った結果は次のとおりです。

| 状態 | 回り込み |
|---|---|
| 不具合時 | 約 -50〜-55 dB |
| MicDibs あり | 約 -68 dB |
| 正常時 | 約 -73 dB |

※ 数値が小さい（マイナスが大きい）ほど回り込みが少なく良好です。

Quest 2（Horizon OS v2.10）では、VD の切断→再接続や VD の終了→起動を手動で 5 回試し、5 回ともエコーキャンセルが有効な方式になりました。MicDibs がない状態では、VD がマイクを使い直した 3 回とも不具合の方式になっていました。

</details>

---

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
3. 「MicDibs が動作中です」と表示されて画面が閉じれば完了です。

</details>

---

## 開発者向け情報

<details>
<summary>停止・アンインストール・動作確認・ビルド</summary>

### 停止・アンインストール

- 停止: `adb shell am start -n io.github.stack12al.micdibs/.MainActivity --es cmd stop`
- アンインストール: 「設定 → アプリ → インストール済み」から MicDibs を選んでアンインストールするか、`adb uninstall io.github.stack12al.micdibs` を実行します。

### 動作確認

Quest を PC に ADB で接続した状態で、次のコマンドを実行します。

```
adb logcat -s MicDibs
```

スリープ復帰のたびに `grabbed mic (screen_on) after XX ms`、VD の切断のたびに `grabbed mic (gap) after XX ms` と出力されていれば動作しています。

### ソースからビルドする

必要なものとビルド手順は、英語版の「[Build from source](#build-from-source)」を参照してください。

</details>

---

## 注意

- Meta や Virtual Desktop とは関係のない非公式アプリです。
- 対応機種: Quest 3、Quest 3S、Quest 2。
- 動作確認済みの環境: Quest 3（Horizon OS ビルド 53145330025800520 / 53145330033300520）、Quest 2（Horizon OS v2.10、ビルド 52371960020200150）、VD 1.34.25.0。Quest 3S は Quest 3 と同じ仕組みで動くと考えていますが、実機ではまだ確認していません。動作したかどうか、[Issues](https://github.com/stack12al/MicDibs/issues) でお知らせいただけると助かります。ほかの環境では挙動が異なる可能性があります。
- OS や VD のアップデートで仕様が変わると、正常に機能しなくなる可能性があります。
- 本アプリは無保証で提供されます（詳細は [LICENSE](LICENSE) を参照してください）。

## 更新履歴

- **1.2.0**: Quest 2 に対応しました。画面がついている間に VD がマイクの使用をやめたとき（切断・再接続、VD の起動し直し）も、すぐにマイクを確保するようにしました。
- **1.1.0**: アプリ名を MicGuard から MicDibs に変更しました。

---

# MicDibs (English)

An unofficial app for Meta Quest 3, 3S and Quest 2 that prevents a bug where, after waking from sleep or reconnecting Virtual Desktop, the VD microphone picks up other people's voices (echo) and lowers your own voice level. Quest 2 is supported from v1.2.0 (Horizon OS v2.10 brought the same bug to Quest 2).

## The bug

On recent Horizon OS versions, after waking from sleep or reconnecting VD:

- In VRChat and other apps over Virtual Desktop (VD), other people's voices and game audio leak into your mic.
- Your own voice gets quieter.

Muting and then unmuting the mic in Quick Settings fixes it temporarily. MicDibs claims the mic first on wake and on VD reconnects so the bug doesn't happen. See "[Cause and how MicDibs works](#cause-and-how-micdibs-works)" below.

## Install (no PC)

> [!NOTE]
> The screenshots in the Japanese section were taken during development and show the app's earlier name, "MicGuard". The released app is shown as "MicDibs".

1. In the Quest browser, go to **`stack12al.github.io/MicDibs`** (case-sensitive) and press "Download". You can also get `MicDibs-x.y.z.apk` from [Releases](https://github.com/stack12al/MicDibs/releases/latest).
2. Open the **Files** app → Downloads → tap "…" next to the APK → **Open with** → **Package installer**.
3. On the first install, a dialog says apps from this source can't be installed. Tap **Settings**, enable **Allow from this source**, and go back.
4. Tap **Install**, then **Open**, and allow microphone access. It shows "MicDibs is running" and closes by itself.
5. From then on, open it from *Unknown Sources* (see below).

To install from a PC (SideQuest or ADB), see "[Install with a PC](#install-with-a-pc)".

### Opening MicDibs

Sideloaded apps do not appear in the normal app list:

1. In the bottom menu bar, select the **app library button** (the 9-dot icon).
2. On the left edge of the library, select the **"≡" list button**, just below the magnifying glass.
3. In the menu that opens, choose **Unknown Sources**.
4. Select **MicDibs** (`io.github.stack12al.micdibs`).

## Everyday use

1. After the Quest starts, open MicDibs once from *Unknown Sources*. It shows "MicDibs is running" and closes right away. Nothing stays on screen, but it keeps running in the background.
2. Use Virtual Desktop and VRChat as usual. You don't need to touch MicDibs.
3. When you take the headset off and put it back on (sleep and wake), or disconnect and reconnect VD, MicDibs claims the mic first automatically.

### Key points

> [!IMPORTANT]
> **Reopen MicDibs after every Quest reboot.** Android does not allow an app to start using the microphone automatically at boot.

- **It takes effect from the next wake or VD reconnect after you open it.** Right after the Quest starts, the mic is fine, so you don't need to sleep it on purpose. If the problem is already happening (for example, the Quest slept before you opened MicDibs), sleep and wake once, or mute and unmute the mic in Quick Settings.
- **MicDibs uses the mic only briefly after wake, until 5 seconds after VD starts using it** (90 seconds at most), **and between a VD disconnect and reconnect** (10 minutes at most). A microphone-in-use indicator may appear during that time; this is expected.
- Open it again after a reboot, after a full power-off, or if you force-stopped it in Settings. Opening it again when it is already running is harmless.

### If the problem still happens

1. Mute and unmute the mic in Quick Settings to fix it for now.
2. Check that you reopened MicDibs after the last reboot.
3. If it keeps happening, open an [issue](https://github.com/stack12al/MicDibs/issues) with your Quest and VD versions.

## Cause and how MicDibs works

<details>
<summary>Show cause and measurements</summary>

- On wake, Quest's audio-driven lip sync opens the mic with the `UNPROCESSED` audio source about 1 second after wake.
- The Quest audio DSP selects its input path based on whichever client opens the mic first.
- If lip sync opens the mic first, the input uses a raw path without echo cancellation or noise suppression. Virtual Desktop's `VOICE_COMMUNICATION` stream joins that same path, causing echo and low voice volume.
- If VD opens it first, the processed path is used and the mic works normally. Muting and unmuting the mic in Quick Settings fixes it for the same reason.
- The bug happens when VD reopens the mic and the system has already opened it. On Quest 3, VD sometimes reopens the mic right after wake. On Quest 2, it happens mainly when VD connects, reconnects or is restarted.

Technical details (log lines, DSP graph names, implementation): [docs/technical.md](docs/technical.md).

**What MicDibs does**

- On wake (`SCREEN_ON`), it opens the mic with `VOICE_COMMUNICATION` first so the processed input path is selected.
- Once VD starts capturing, it waits 5 seconds and releases the mic. If VD never starts, it releases the mic after 90 seconds at most.
- (v1.2.0) If VD stops capturing while the screen is on (disconnect, VD closed), MicDibs opens the mic immediately and holds it until VD captures again, then releases it 5 seconds later. It also releases after 10 minutes without VD, or when the screen turns off.
- Audio is never stored or transmitted. Samples are read and discarded immediately, and the app has no `INTERNET` permission.

Measured echo coupling (Quest 3 / VD 1.34.25.0): about -50 to -55 dB when affected, about -68 dB with MicDibs, and about -73 dB when normal. Lower (more negative) is better. On Quest 2 (Horizon OS v2.10), 5 out of 5 manual VD reconnects and restarts kept the processed path with MicDibs 1.2.0; without MicDibs, all 3 fresh VD mic opens got the raw path.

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
- Verify (with the Quest connected over ADB): `adb logcat -s MicDibs` prints `grabbed mic (screen_on) after XX ms` on each wake and `grabbed mic (gap) after XX ms` on each VD disconnect.

### Build from source

Requires the Android SDK (platforms/android-34, build-tools/36.1.0) and JDK 17 or later. Gradle is not needed.

```
.\build.ps1            # debug build  -> MicDibs.apk
.\build.ps1 -Release   # release build -> dist\MicDibs-<version>.apk
```

</details>

## Notes
- This app is not affiliated with Meta or Virtual Desktop.
- Supported: Quest 3, Quest 3S, Quest 2.
- Tested on Quest 3 (Horizon OS builds 53145330025800520 / 53145330033300520) and Quest 2 (Horizon OS v2.10, build 52371960020200150), VD 1.34.25.0. Quest 3S should work the same way as Quest 3 but has not been tested on a real device yet; reports in [Issues](https://github.com/stack12al/MicDibs/issues) are welcome.
- A future OS or VD update may change this behavior.
- No warranty (see [LICENSE](LICENSE)).

## Changelog

- **1.2.0**: Quest 2 support. MicDibs now also claims the mic when VD stops using it while the screen is on (disconnect/reconnect, VD restart).
- **1.1.0**: Renamed from MicGuard to MicDibs.
