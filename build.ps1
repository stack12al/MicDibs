# MicGuard を Gradle なしでビルドする(Android SDK の build-tools と platform だけを使う)
#   .\build.ps1            … 開発用(デバッグ鍵で署名 → MicGuard.apk)
#   .\build.ps1 -Release   … 配布用(配布鍵で署名 → dist\MicGuard-<版>.apk)
param([switch]$Release)
$ErrorActionPreference = 'Stop'
$sdk   = "$env:LOCALAPPDATA\Android\Sdk"
$bt    = "$sdk\build-tools\36.1.0"
$jar   = "$sdk\platforms\android-34\android.jar"
$root  = $PSScriptRoot
$out   = "$root\build"

function Find-Keytool {
    $javaBin = Split-Path (Get-Command java).Source
    @("$javaBin\keytool.exe") + (Get-ChildItem 'C:\Program Files\Java' -Recurse -Filter keytool.exe -Depth 3 -ErrorAction SilentlyContinue | ForEach-Object FullName) |
        Where-Object { Test-Path $_ } | Select-Object -First 1
}

if (Test-Path $out) { Remove-Item -Recurse -Force $out }
New-Item -ItemType Directory -Force "$out\classes", "$out\dex" | Out-Null

# 1. Java → class
$srcs = Get-ChildItem -Recurse "$root\src" -Filter *.java | ForEach-Object FullName
& javac --release 17 -encoding UTF-8 -classpath $jar -d "$out\classes" @srcs
if ($LASTEXITCODE) { throw "javac failed" }

# 2. class → dex
$classes = Get-ChildItem -Recurse "$out\classes" -Filter *.class | ForEach-Object FullName
& "$bt\d8.bat" --release --min-api 29 --lib $jar --output "$out\dex" @classes
if ($LASTEXITCODE) { throw "d8 failed" }

# 3. マニフェストから APK の骨格を作り、dex を入れる
& "$bt\aapt2.exe" link -o "$out\unsigned.apk" --manifest "$root\AndroidManifest.xml" -I $jar --min-sdk-version 29 --target-sdk-version 34
if ($LASTEXITCODE) { throw "aapt2 failed" }
& python -I -c "import sys,zipfile; z=zipfile.ZipFile(sys.argv[1],'a',zipfile.ZIP_DEFLATED); z.write(sys.argv[2],'classes.dex'); z.close()" "$out\unsigned.apk" "$out\dex\classes.dex"
if ($LASTEXITCODE) { throw "adding dex failed" }
& "$bt\zipalign.exe" -f -p 4 "$out\unsigned.apk" "$out\aligned.apk"

# 4. 署名
if ($Release) {
    # 配布鍵は release\ に置く。この鍵とパスワードを失うと、同じアプリとして更新を配れなくなる
    $ks = "$root\release\micguard-release.jks"
    $pwFile = "$root\release\keystore-password.txt"
    if (-not (Test-Path $ks)) {
        New-Item -ItemType Directory -Force "$root\release" | Out-Null
        $bytes = New-Object byte[] 24; [Security.Cryptography.RandomNumberGenerator]::Fill($bytes)
        $pw = [Convert]::ToBase64String($bytes) -replace '[+/=]', 'x'
        Set-Content -NoNewline -Encoding ascii $pwFile $pw
        & (Find-Keytool) -genkeypair -keystore $ks -storetype PKCS12 -storepass $pw -alias micguard `
            -keyalg RSA -keysize 4096 -validity 36500 -dname "CN=MicGuard" | Out-Null
        if ($LASTEXITCODE) { throw "keytool failed" }
        Write-Host "配布鍵を作成しました: $ks(パスワードは $pwFile)。両方を安全な場所にバックアップしてください。"
    }
    $pw = (Get-Content -Raw $pwFile).Trim()
    $ver = ([xml](Get-Content -Raw "$root\AndroidManifest.xml")).manifest.versionName
    New-Item -ItemType Directory -Force "$root\dist" | Out-Null
    $apk = "$root\dist\MicGuard-$ver.apk"
    & "$bt\apksigner.bat" sign --ks $ks --ks-pass "pass:$pw" --ks-key-alias micguard --out $apk "$out\aligned.apk"
} else {
    $ks = "$root\debug.keystore"
    if (-not (Test-Path $ks)) {
        & (Find-Keytool) -genkeypair -keystore $ks -storepass android -keypass android -alias micguard `
            -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=MicGuard Local" | Out-Null
    }
    $apk = "$root\MicGuard.apk"
    & "$bt\apksigner.bat" sign --ks $ks --ks-pass pass:android --key-pass pass:android --out $apk "$out\aligned.apk"
}
if ($LASTEXITCODE) { throw "apksigner failed" }
Write-Host "OK: $apk"
