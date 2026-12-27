param(
    [string]$ProjectDir = (Split-Path $PSScriptRoot -Parent),
    [string]$Output = "$ProjectDir\build\omnidash-debug.apk",
    [switch]$Release
)

$ErrorActionPreference = "Stop"
$sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { "$env:LOCALAPPDATA\Android\Sdk" }
$buildTools = Join-Path $sdk "build-tools\34.0.0"
$platformJar = Join-Path $sdk "platforms\android-34\android.jar"
$aapt2 = Join-Path $buildTools "aapt2.exe"
$zipalign = Join-Path $buildTools "zipalign.exe"
$apksigner = Join-Path $buildTools "apksigner.bat"

$versionFile = Join-Path $ProjectDir "version.json"
if (-not (Test-Path $versionFile)) { throw "Missing version.json: $versionFile" }
$verInfo = Get-Content $versionFile -Raw | ConvertFrom-Json
$verCode = [int]$verInfo.version_code
$verName = [string]$verInfo.version_name
if ($verCode -lt 1 -or $verName -notmatch '^\d+\.\d+\.\d+$') { throw "Invalid version.json values: $verCode / $verName" }

$versionBlood = "namespace omnidash`n`n// Generated from version.json by scripts/package-apk.ps1 and scripts/release_dash.py.`nconst APP_VERSION_NAME: str = `"$verName`"`nconst APP_VERSION_CODE: i64 = ${verCode}i64`n"
[System.IO.File]::WriteAllText((Join-Path $ProjectDir "version.blood"), $versionBlood, [System.Text.UTF8Encoding]::new($false))

# Keep AndroidManifest.xml version attributes truthful too (aapt2 also receives explicit flags below).
$manifestPath = Join-Path $ProjectDir "android\AndroidManifest.xml"
$manifestText = [System.IO.File]::ReadAllText($manifestPath, [System.Text.Encoding]::UTF8)
$manifestText = [regex]::Replace($manifestText, 'android:versionCode="\d+"', ('android:versionCode="' + $verCode + '"'))
$manifestText = [regex]::Replace($manifestText, 'android:versionName="[^"]+"', ('android:versionName="' + $verName + '"'))
[System.IO.File]::WriteAllText($manifestPath, $manifestText, [System.Text.UTF8Encoding]::new($false))

$ksPass = "pass:android"
$keyPass = "pass:android"
$ksAlias = "androiddebugkey"
if ($Release) {
    $propsFile = Join-Path $env:LOCALAPPDATA "OmniDashRelease\keystore.properties"
    if (-not (Test-Path $propsFile)) { throw "Release keystore.properties missing at $propsFile (run scripts/release_keys.py first)" }
    $props = @{}
    foreach ($line in (Get-Content $propsFile -Encoding UTF8)) {
        $t = $line.Trim()
        if ($t -eq "" -or $t.StartsWith("#")) { continue }
        $idx = $t.IndexOf("=")
        if ($idx -gt 0) { $props[$t.Substring(0, $idx).Trim()] = $t.Substring($idx + 1).Trim() }
    }
    $keystore = $props["storeFile"]
    $ksPass = "pass:" + $props["storePassword"]
    $keyPass = "pass:" + $props["keyPassword"]
    $ksAlias = $props["keyAlias"]
} else {
    $keystore = Join-Path $env:USERPROFILE ".android\debug.keystore"
}

foreach ($tool in @($aapt2, $zipalign, $apksigner, $platformJar, $keystore)) {
    if (-not (Test-Path $tool)) { throw "Missing build input: $tool" }
}

$libSrc = Join-Path $ProjectDir "libomnidash.so"
if (-not (Test-Path $libSrc)) { throw "Missing Blood library: $libSrc" }

$outDir = Split-Path $Output -Parent
$work = Join-Path $ProjectDir "build\apk"
Remove-Item -Recurse -Force $work -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force $work, $outDir | Out-Null

$manifest = Join-Path $ProjectDir "android\AndroidManifest.xml"
$resDir = Join-Path $ProjectDir "android\res"
$resArgs = @()
if (Test-Path $resDir) {
    # aapt2 needs resources compiled into a flat archive before they can be linked.
    $resFlat = Join-Path $work "res.zip"
    & $aapt2 compile --dir $resDir -o $resFlat
    if ($LASTEXITCODE -ne 0) { throw "aapt2 compile failed with exit code $LASTEXITCODE" }
    $resArgs = @("--auto-add-overlay", "-R", $resFlat)
}

& $aapt2 link -o "$work\base.apk" --manifest $manifest -I $platformJar @resArgs --min-sdk-version 28 --target-sdk-version 34 --version-code $verCode --version-name $verName
if ($LASTEXITCODE -ne 0) { throw "aapt2 link failed with exit code $LASTEXITCODE" }

$javaSrc = Get-ChildItem (Join-Path $ProjectDir "android\java") -Recurse -Filter *.java -File
$libsDir = Join-Path $ProjectDir "android\libs"
$jars = @()
if (Test-Path $libsDir) {
    $jars = @(Get-ChildItem $libsDir -Filter *.jar -File | ForEach-Object { $_.FullName })
}
$cp = $platformJar
if ($jars.Count -gt 0) { $cp = $cp + ";" + ($jars -join ";") }
$classesDir = Join-Path $work "classes"
$dexDir = Join-Path $work "dex"
New-Item -ItemType Directory -Force $classesDir, $dexDir | Out-Null
& javac -source 8 -target 8 -encoding UTF-8 -classpath $cp -d $classesDir @($javaSrc.FullName)
if ($LASTEXITCODE -ne 0) { throw "javac failed with exit code $LASTEXITCODE" }
$classFiles = Get-ChildItem $classesDir -Recurse -Filter *.class -File
& "$buildTools\d8.bat" --lib $platformJar --min-api 28 --output $dexDir @($classFiles.FullName) @jars
if ($LASTEXITCODE -ne 0) { throw "d8 failed with exit code $LASTEXITCODE" }

Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [IO.Compression.ZipFile]::Open("$work\base.apk", 'Update')
$dexFiles = Get-ChildItem $dexDir -Filter "classes*.dex" -File | Sort-Object Name
foreach ($df in $dexFiles) {
    $dexEntry = $zip.CreateEntry($df.Name, [IO.Compression.CompressionLevel]::NoCompression)
    $dexStream = $dexEntry.Open()
    $dexBytes = [IO.File]::ReadAllBytes($df.FullName)
    $dexStream.Write($dexBytes, 0, $dexBytes.Length)
    $dexStream.Dispose()
}
$entry = $zip.CreateEntry("lib/arm64-v8a/libomnidash.so", [IO.Compression.CompressionLevel]::NoCompression)
$in = [IO.File]::OpenRead($libSrc)
$out = $entry.Open()
$in.CopyTo($out)
$out.Dispose(); $in.Dispose()
$assetsDir = Join-Path $ProjectDir "android\assets"
if (Test-Path $assetsDir) {
    Get-ChildItem $assetsDir -Recurse -File | ForEach-Object {
        $rel = "assets/" + $_.FullName.Substring($assetsDir.Length + 1).Replace('\', '/')
        $assetEntry = $zip.CreateEntry($rel, [IO.Compression.CompressionLevel]::NoCompression)
        $astream = $assetEntry.Open()
        $abytes = [IO.File]::ReadAllBytes($_.FullName)
        $astream.Write($abytes, 0, $abytes.Length)
        $astream.Dispose()
    }
}
$zip.Dispose()

& $zipalign -f -p 4 "$work\base.apk" "$work\aligned.apk" | Out-Null
if ($LASTEXITCODE -ne 0) { throw "zipalign failed" }

& $apksigner sign --ks $keystore --ks-pass $ksPass --key-pass $keyPass --ks-key-alias $ksAlias --out $Output "$work\aligned.apk"
if ($LASTEXITCODE -ne 0) { throw "apksigner failed with exit code $LASTEXITCODE" }

& $zipalign -c -p 4 $Output | Out-Null
if ($LASTEXITCODE -ne 0) { throw "zipalign verification failed" }
& $apksigner verify --verbose $Output
if ($LASTEXITCODE -ne 0) { throw "apksigner verification failed" }
Write-Output "APK ready: $Output"
