# MicGuard を Quest に入れて起動する(Quest 以外の端末がつながっていても Quest を選ぶ)
$ErrorActionPreference = 'Stop'
$serial = (adb devices -l | Select-String 'model:Quest' | Select-Object -First 1).Line -split '\s+' | Select-Object -First 1
if (-not $serial) { throw "Quest が見つかりません。USB でつなぎ、ヘッドセット内の USB デバッグ許可を確認してください。" }
adb -s $serial install -r "$PSScriptRoot\MicGuard.apk"
adb -s $serial shell pm grant io.github.stack12al.micguard android.permission.RECORD_AUDIO
adb -s $serial shell pm grant io.github.stack12al.micguard android.permission.POST_NOTIFICATIONS 2>$null
adb -s $serial shell am start -n io.github.stack12al.micguard/.MainActivity
Start-Sleep 2
adb -s $serial logcat -d -s MicGuard
