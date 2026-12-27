param([switch]$Online,[switch]$ManagerOnly)
$ErrorActionPreference = 'Stop'
$root = $PSScriptRoot
$env:ANDROID_HOME = if($env:ANDROID_HOME){$env:ANDROID_HOME}else{"$env:LOCALAPPDATA\Android\Sdk"}
$bt = Get-ChildItem "$env:ANDROID_HOME\build-tools" -Directory | Sort-Object Name -Descending | Select-Object -First 1
if(-not $bt){throw "Android SDK build tools are missing"}
$gradle = Get-Command gradle -ErrorAction SilentlyContinue
if($gradle){$gradle = $gradle.Source}else{$gradle = (Get-ChildItem "$env:USERPROFILE\.gradle\wrapper\dists\gradle-8.14.3-bin" -Recurse -Filter gradle.bat | Select-Object -First 1).FullName}
if(-not $gradle){throw "Install Gradle 8.14.3 or set it on PATH"}
$signing = "$env:USERPROFILE\.android\vyperia-component-control-signing"
New-Item -ItemType Directory -Force $signing | Out-Null
$key = "$signing\release.jks"
$secret = "$signing\password.dpapi"
if(-not (Test-Path $key)){
    $pw = [guid]::NewGuid().ToString('N') + [guid]::NewGuid().ToString('N')
    ConvertTo-SecureString $pw -AsPlainText -Force | ConvertFrom-SecureString | Set-Content -LiteralPath $secret
    $env:VCC_SIGN_PASS=$pw
    & keytool -genkeypair -keystore $key -storetype PKCS12 -storepass:env VCC_SIGN_PASS -keypass:env VCC_SIGN_PASS -alias vyperia-component-control -keyalg RSA -keysize 3072 -validity 10000 -dname "CN=Vyperia Component Control"
    if($LASTEXITCODE -ne 0){throw "Signing key creation failed"}
}else{
    if(-not (Test-Path $secret)){throw "Signing key password file is missing"}
    $secure = Get-Content -LiteralPath $secret | ConvertTo-SecureString
    $env:VCC_SIGN_PASS = [System.Net.NetworkCredential]::new('', $secure).Password
}
function Gradle([string[]]$tasks){
    $opts=@('-p',$root,'--no-daemon')
    if(-not $Online){$opts+='--offline'}
    & $gradle @opts @tasks
    if($LASTEXITCODE -ne 0){throw "Gradle failed"}
}
function SignApk($srcPath,$output){
    $aligned="$output.aligned"
    & "$($bt.FullName)\zipalign.exe" -f -p 4 $srcPath $aligned
    if($LASTEXITCODE -ne 0){throw "Alignment failed"}
    & "$($bt.FullName)\apksigner.bat" sign --ks $key --ks-key-alias vyperia-component-control --ks-pass env:VCC_SIGN_PASS --key-pass env:VCC_SIGN_PASS --out $output $aligned
    if($LASTEXITCODE -ne 0){throw "Signing failed"}
    Remove-Item -LiteralPath $aligned -Force
    & "$($bt.FullName)\apksigner.bat" verify $output
    if($LASTEXITCODE -ne 0){throw "Signature verification failed"}
}
try{
    $dist="$root\dist"
    $assets="$root\app\src\main\assets\placeholders"
    New-Item -ItemType Directory -Force $dist,$assets|Out-Null
    if(-not $ManagerOnly){
    Gradle @(':safetycore:assembleRelease',':verifier:assembleRelease',':contactkeys:assembleRelease')
    foreach($name in @('safetycore','verifier','contactkeys')){
        $apk="$dist\$name-placeholder.apk"
        $unsigned="$dist\$name-unsigned.apk"
        Copy-Item -LiteralPath "$root\$name\build\outputs\apk\release\$name-release-unsigned.apk" -Destination $unsigned -Force
        Add-Type -AssemblyName System.IO.Compression
        Add-Type -AssemblyName System.IO.Compression.FileSystem
        $zip=[IO.Compression.ZipFile]::Open($unsigned,[IO.Compression.ZipArchiveMode]::Update)
        try { @($zip.Entries | Where-Object {$_.FullName -match '^classes.*\.dex$|^lib/'}) | ForEach-Object {$_.Delete()} } finally {$zip.Dispose()}
        SignApk $unsigned $apk
        Remove-Item -LiteralPath $unsigned -Force
        Copy-Item -LiteralPath $apk -Destination "$assets\$name.apk" -Force
    }
    }else{
        foreach($name in @('safetycore','verifier','contactkeys')){if(-not (Test-Path "$assets\$name.apk")){throw 'Build placeholders first'}}
    }
    Gradle @(':app:assembleRelease')
    SignApk "$root\app\build\outputs\apk\release\app-release-unsigned.apk" "$dist\Vyperia-Component-Control-1.0.0.apk"
    Get-ChildItem $dist -Filter '*.apk' | ForEach-Object { "{0}  {1} bytes  {2}" -f $_.Name,$_.Length,(Get-FileHash $_.FullName -Algorithm SHA256).Hash }
}finally{
    Remove-Item Env:VCC_SIGN_PASS -ErrorAction SilentlyContinue
}
