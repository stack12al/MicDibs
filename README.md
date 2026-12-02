# MicGuard

**Meta Quest 3 で、スリープから復帰したあと Virtual Desktop のマイクが「相手の声を拾う」「自分の声が小さい」状態になる不具合を防ぐ、非公式の小さなアプリです。**

English version below.

---

## どんな不具合を防ぐのか

Horizon OS のある時期のバージョンから、次の不具合が報告されています。

- Virtual Desktop(VD)経由の VRChat などで、**相手の声やゲーム音がマイクに回り込む**
- **自分の声が小さくなる**
- クイック設定でマイクをミュートして解除すると直る

### 原因(調査で分かったこと)

1. Quest は、スリープから復帰すると **音声から口の動きを作るリップシンク機能** を動かし始めます。このとき、マイクを「処理なし」の設定で開きます。
2. Quest 内部の音声処理は、**最初にマイクを開いたアプリの設定** で経路が決まります。
3. 復帰のときにリップシンクが VD より先にマイクを開くと、**エコー除去やノイズ処理のない経路** になります。VD もその経路に乗ってしまうため、回り込みが起きます。
4. VD が先に開けば、処理ありの経路になり、問題は起きません。

詳しい解説(ログの見方、DSP グラフ名、MicGuard の実装)は [docs/technical.md](docs/technical.md) にあります。

### MicGuard がすること

- 復帰の瞬間(画面 ON)に、**通話用の設定でいち早くマイクを開きます**。そうして「処理あり」の経路を先に確保します。
- VD がマイクを使い始めたのを確認してから、5 秒後にマイクを手放します(最長 90 秒)。
- **録った音は一切保存も送信もしません**。読み取ってすぐ捨てます。インターネットの権限も持っていません。

測定例(Quest 3 / VD 1.34.25.0)では、マイクへの回り込みは次のとおりでした。

| 状態 | 回り込み |
|---|---|
| 不具合時 | 約 -50〜-55 dB |
| MicGuard あり | 約 -68 dB |
| 正常時 | 約 -73 dB |

---

## インストール

Quest の **開発者モード** が必要です。

### ヘッドセットだけで入れる場合(PC 不要)

1. Quest のブラウザで [Releases](https://github.com/stack12al/MicGuard/releases/latest) を開き、`MicGuard-x.y.z.apk` をダウンロードします。
2. **ファイル** アプリを開き、「ダウンロード」に入った APK の「…」を押します。

   <img src="docs/images/install-1-downloads.jpg" width="480" alt="ファイルアプリのダウンロードに MicGuard の APK がある">

3. 「**使用するアプリを選択**」→「**パッケージ…**(パッケージインストーラー)」を選びます。

   <img src="docs/images/install-2-menu.jpg" width="400" alt="… メニューの「使用するアプリを選択」"> <img src="docs/images/install-3-package.jpg" width="400" alt="「パッケージ…」を選ぶ">

4. 初回だけ「この提供元からの不明なアプリをインストールすることはできません」と出ます。「**設定**」を押し、「**この提供元のアプリを許可**」をオンにして戻ります。

   <img src="docs/images/install-4-blocked.jpg" width="400" alt="提供元の許可を求めるダイアログ"> <img src="docs/images/install-5-allow.jpg" width="400" alt="「この提供元のアプリを許可」のスイッチ">

5. 「このアプリをインストールしますか?」で「**インストール**」、終わったら「**開く**」を押します。マイクの許可を求められたら許可してください。

   <img src="docs/images/install-6-confirm.jpg" width="400" alt="インストールの確認"> <img src="docs/images/install-7-done.jpg" width="400" alt="インストール完了、「開く」">

6. 以後は「提供元不明」の一覧から開きます(開き方は下の「[MicGuard の開き方](#micguard-の開き方提供元不明)」を参照)。

### SideQuest を使う場合
1. SideQuest で Quest をつなぎます。
2. `MicGuard-x.y.z.apk` を SideQuest のウィンドウにドラッグ&ドロップします。

### ADB を使う場合
```
adb install -r MicGuard-x.y.z.apk
adb shell pm grant io.github.stack12al.micguard android.permission.RECORD_AUDIO
adb shell am start -n io.github.stack12al.micguard/.MainActivity
```

### MicGuard の開き方(提供元不明)

ストア以外から入れたアプリは、ふつうのアプリ一覧には出ず、「提供元不明」という一覧に入ります。

1. 下のメニューバーで、**9 つの点のボタン**(アプリ)を押してアプリ一覧を開きます。

   <img src="docs/images/launch-1-library-button.jpg" width="360" alt="メニューバーのアプリボタン">

2. アプリ一覧の **左端にある「≡」(リスト)のボタン** を押します。虫眼鏡のすぐ下です。

   <img src="docs/images/launch-2-list-icon.jpg" width="110" alt="アプリ一覧の左端の ≡ ボタン">

3. 出てきた「メニュー」で「**提供元不明**」を選びます。

   <img src="docs/images/launch-3-unknown-sources.jpg" width="360" alt="メニューの「提供元不明」">

4. 一覧の **MicGuard**(`io.github.stack12al.micguard`)を押すと起動します。

   <img src="docs/images/install-8-unknown.jpg" width="480" alt="提供元不明の一覧に MicGuard がある">

### 初回起動
1. 上の手順で **MicGuard** を開きます。
2. マイクの許可を求められたら許可します(ADB で許可した場合は出ません)。
3. 「MicGuard が動作中です」と表示されて閉じれば完了です。以後は裏で動き続けます。

> **Quest を再起動したあとは、もう一度 MicGuard を開いてください。** Android の制限で、起動時にマイクを使う常駐を自動では始められません。

## 止める・アンインストール
- 止める:`adb shell am start -n io.github.stack12al.micguard/.MainActivity --es cmd stop`
- アンインストール:設定 → アプリ → インストール済み、または `adb uninstall io.github.stack12al.micguard`

## 動作確認
```
adb logcat -s MicGuard
```
復帰のたびに `grabbed mic (screen_on) after XX ms` と出ていれば動いています。

## 注意
- Meta や Virtual Desktop とは関係のない、**非公式のアプリ** です。
- 確認環境:Quest 3、Horizon OS ビルド 53145330025800520、VD 1.34.25.0。ほかの環境では動きが違う可能性があります。
- Quest や VD のアップデートで不具合の仕組みが変わると、効かなくなる可能性があります。
- 無保証です(LICENSE を参照)。

---

# MicGuard (English)

**An unofficial helper app for Meta Quest 3. It prevents a bug where, after waking from sleep, the Virtual Desktop mic picks up other people's voices (echo) or makes your own voice quiet.**

## The bug and its cause

On recent Horizon OS versions, after a sleep→wake:

- the Quest's **audio-driven lip sync** opens the mic in UNPROCESSED mode about 1 second after wake;
- the Quest's audio DSP chooses its input path based on **whichever client opens the mic first**;
- if the lip sync wins the race, the input runs on a raw path **without echo cancellation or noise suppression**, and Virtual Desktop's VOICE_COMMUNICATION stream joins that same path. This causes echo and low voice level;
- if VD opens first, the processed path is used and everything works. That is why muting and unmuting the mic in Quick Settings fixes it.

Technical details (log lines, DSP graph names, implementation): [docs/technical.md](docs/technical.md).

## What MicGuard does

- Right at wake (SCREEN_ON), it opens the mic with **VOICE_COMMUNICATION**, so the processed path is claimed first.
- Once it sees VD capturing, it waits 5 seconds and releases the mic (max 90 seconds).
- **Audio is never stored or sent.** It is read and discarded. The app has no INTERNET permission.

Measured echo coupling (Quest 3 / VD 1.34.25.0): bug about -50 to -55 dB, with MicGuard about -68 dB, normal about -73 dB.

## Install

Developer mode is required.

**In the headset only (no PC):**
1. In the Quest browser, open [Releases](https://github.com/stack12al/MicGuard/releases/latest) and download `MicGuard-x.y.z.apk`.
2. Open the **Files** app → Downloads → tap "…" on the APK → **Open with** → **Package installer**.
3. The first time, a dialog says apps from this source can't be installed. Tap **Settings** and turn on **Allow from this source**, then go back.
4. Tap **Install**, then **Open**, and allow the microphone.

(The Japanese section above has screenshots of each step.)

**With a PC:** sideload `MicGuard-x.y.z.apk` with SideQuest, or:

```
adb install -r MicGuard-x.y.z.apk
adb shell pm grant io.github.stack12al.micguard android.permission.RECORD_AUDIO
adb shell am start -n io.github.stack12al.micguard/.MainActivity
```

Then open **MicGuard** once from *Unknown Sources*. Sideloaded apps do not appear in the normal app list:
1. In the bottom menu bar, press the **app library button** (the 9-dot icon).
2. At the left edge of the library, press the **"≡" list button**, just below the magnifier.
3. In the menu that opens, choose **Unknown Sources**.
4. Press **MicGuard** (`io.github.stack12al.micguard`).

 **After every Quest reboot, open it again**, because Android does not allow a microphone foreground service to start automatically at boot.

- Stop: `adb shell am start -n io.github.stack12al.micguard/.MainActivity --es cmd stop`
- Uninstall: `adb uninstall io.github.stack12al.micguard`
- Check it works: `adb logcat -s MicGuard` shows `grabbed mic (screen_on) after XX ms` on each wake.

## Notes
- This app is **not affiliated with Meta or Virtual Desktop**.
- Tested on Quest 3, Horizon OS build 53145330025800520, VD 1.34.25.0.
- A future OS or VD update may change the behaviour.
- No warranty (see LICENSE).

## Build from source

You need the Android SDK (platforms/android-34, build-tools/36.1.0) and JDK 17 or later. Gradle isn't needed.

```
.\build.ps1            # debug build  -> MicGuard.apk
.\build.ps1 -Release   # release build -> dist\MicGuard-<version>.apk
```
