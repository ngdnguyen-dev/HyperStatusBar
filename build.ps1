$ErrorActionPreference = "Stop"

$root = "c:\Users\Administrator\Desktop\DBS"
$sdk = "$env:LOCALAPPDATA\Android\Sdk"
$cmake = "$sdk\cmake\3.22.1\bin\cmake.exe"
$ninja = "$sdk\cmake\3.22.1\bin\ninja.exe"
$toolchain = "$sdk\ndk\27.0.12077973\build\cmake\android.toolchain.cmake"
$androidJar = "$sdk\platforms\android-34\android.jar"
$d8 = "$sdk\build-tools\36.0.0\d8.bat"

Write-Host "[1/4] Building Zygisk native library (arm64-v8a)..."
$nativeBuild = "$root\build\native-arm64"
& $cmake -S "$root\native" -B $nativeBuild -G Ninja `
  "-DCMAKE_TOOLCHAIN_FILE=$toolchain" `
  "-DCMAKE_MAKE_PROGRAM=$ninja" `
  "-DANDROID_ABI=arm64-v8a" `
  "-DANDROID_PLATFORM=android-34" `
  "-DCMAKE_BUILD_TYPE=Release" | Out-Null
& $cmake --build $nativeBuild

Write-Host "[2/4] Building Java DEX engine..."
$clsDir = "$root\build\classes"
$dexDir = "$root\build\dex"
if (Test-Path $clsDir) { Remove-Item -Recurse -Force $clsDir }
if (Test-Path $dexDir) { Remove-Item -Recurse -Force $dexDir }
New-Item -ItemType Directory -Force -Path $clsDir, $dexDir | Out-Null

$javaFiles = Get-ChildItem -Path "$root\java" -Filter "*.java" -Recurse | Select-Object -ExpandProperty FullName
javac --release 11 -cp $androidJar -d $clsDir $javaFiles
$classFiles = Get-ChildItem -Path $clsDir -Filter "*.class" -Recurse | Select-Object -ExpandProperty FullName
& $d8 --min-api 30 --lib $androidJar --output $dexDir $classFiles
Move-Item -Force "$dexDir\classes.dex" "$dexDir\hyperstatusbar.dex"

Write-Host "[3/4] Staging KernelSU module with LF line endings..."
$stage = "$root\build\stage"
if (Test-Path $stage) { Remove-Item -Recurse -Force $stage }
New-Item -ItemType Directory -Force -Path "$stage\zygisk", "$stage\webroot", "$stage\META-INF\com\google\android" | Out-Null

Copy-Item "$root\module\module.prop" "$stage\module.prop"
Copy-Item "$root\module\config.default.json" "$stage\config.default.json"
Copy-Item "$root\module\customize.sh" "$stage\customize.sh"
Copy-Item "$root\module\service.sh" "$stage\service.sh"
Copy-Item "$root\module\action.sh" "$stage\action.sh"
Copy-Item "$root\module\uninstall.sh" "$stage\uninstall.sh"
if (Test-Path "$root\LICENSE") { Copy-Item "$root\LICENSE" "$stage\LICENSE" }
Copy-Item "$root\module\webroot\*" "$stage\webroot\"
Copy-Item "$nativeBuild\libhyperstatusbar.so" "$stage\zygisk\arm64-v8a.so"
Copy-Item "$dexDir\hyperstatusbar.dex" "$stage\hyperstatusbar.dex"

# Standard Magisk/KernelSU module zip metadata
$updateBinary = "#!/sbin/sh`numask 022`nui_print() { echo `"`$1`"; }`nrequire_new_magisk() { ui_print `"Use KernelSU Manager`"; exit 1; }`nOUTFD=`$2`nZIPFILE=`$3`nmount /data 2>/dev/null`n[ -f /data/adb/magisk/util_functions.sh ] && . /data/adb/magisk/util_functions.sh && install_module && exit 0`nexit 0`n"
[System.IO.File]::WriteAllText("$stage\META-INF\com\google\android\update-binary", $updateBinary, (New-Object System.Text.UTF8Encoding $false))
[System.IO.File]::WriteAllText("$stage\META-INF\com\google\android\updater-script", "#MAGISK`n", (New-Object System.Text.UTF8Encoding $false))

# Normalize LF for all shell & prop files
foreach ($f in @("module.prop", "customize.sh", "service.sh", "action.sh", "uninstall.sh")) {
  $p = Join-Path $stage $f
  $txt = [System.IO.File]::ReadAllText($p) -replace "`r`n", "`n"
  [System.IO.File]::WriteAllText($p, $txt, (New-Object System.Text.UTF8Encoding $false))
}

# Read version & versionCode directly from module.prop and sync update.json
$propText = [System.IO.File]::ReadAllText("$root\module\module.prop")
$ver = ([regex]::Match($propText, '(?m)^version=(.+)$').Groups[1].Value).Trim()
$verCode = [int]([regex]::Match($propText, '(?m)^versionCode=(\d+)$').Groups[1].Value).Trim()
$zipName = "HyperStatusBar-$ver.zip"

Write-Host "[4/4] Packaging $zipName..."
$zipOut = "$root\$zipName"
if (Test-Path $zipOut) { Remove-Item -Force $zipOut }
Push-Location $stage
7z a -tzip -mx=9 $zipOut * | Out-Null
Pop-Location

$updateJson = @"
{
  "version": "$ver",
  "versionCode": $verCode,
  "zipUrl": "https://github.com/ngdnguyen-dev/HyperStatusBar/releases/download/$ver/$zipName",
  "changelog": "https://raw.githubusercontent.com/ngdnguyen-dev/HyperStatusBar/main/changelog.md"
}
"@ -replace "`r`n", "`n"
[System.IO.File]::WriteAllText("$root\update.json", $updateJson + "`n", (New-Object System.Text.UTF8Encoding $false))

Get-Item $zipOut | Select-Object Name, Length, FullName
