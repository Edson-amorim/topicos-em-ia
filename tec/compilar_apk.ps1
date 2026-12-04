$ErrorActionPreference = "Stop"

$sdkDir = "C:\Users\edson\AppData\Local\Android\Sdk"
$buildToolsDir = "$sdkDir\build-tools\35.0.0"
$platformJar = "$sdkDir\platforms\android-35\android.jar"
$javaDir = "C:\Program Files\Java\jdk-17\bin"
$appDir = "C:\topicos-em-ia\tec\android_app"

Write-Host ">>> Iniciando compilação do APK Comanda Falada..."

Set-Location $appDir

# Criar diretórios limpos
if (Test-Path "build") { Remove-Item -Recurse -Force "build" }
New-Item -ItemType Directory -Force -Path "build\gen" | Out-Null
New-Item -ItemType Directory -Force -Path "build\obj" | Out-Null
New-Item -ItemType Directory -Force -Path "build\dex" | Out-Null
New-Item -ItemType Directory -Force -Path "build\bin" | Out-Null

# 1. Compilar recursos com AAPT2
Write-Host "[1/6] Compilando recursos com aapt2..."
& "$buildToolsDir\aapt2.exe" compile --dir res -o build\resources.zip

# 2. Vincular recursos e gerar R.java e APK base
Write-Host "[2/6] Vinculando recursos e gerando R.java..."
& "$buildToolsDir\aapt2.exe" link -I $platformJar --manifest AndroidManifest.xml -o build\bin\app-unaligned.apk --java build\gen build\resources.zip --auto-add-overlay

# 3. Compilar classes Java
Write-Host "[3/6] Compilando classes Java com javac..."
$javaFiles = Get-ChildItem -Recurse -Include *.java "$appDir\src", "$appDir\build\gen" | ForEach-Object { $_.FullName }
$libsJars = @()
if (Test-Path "$appDir\libs") {
    $libsJars = Get-ChildItem -Path "$appDir\libs" -Filter *.jar | ForEach-Object { $_.FullName }
}
$javacCp = (@($platformJar) + $libsJars) -join ";"
& "$javaDir\javac.exe" -encoding UTF-8 -source 8 -target 8 -cp $javacCp -d build\obj $javaFiles
if ($LASTEXITCODE -ne 0) { throw "Falha na compilação Java (javac)." }

# 4. Converter bytecode Java em Dalvik DEX com D8 (empacotando em JAR para evitar estouro de linha de comando no Windows)
Write-Host "[4/6] Convertendo para DEX com d8..."
$appClassesJar = "$appDir\build\app-classes.jar"
& "$javaDir\jar.exe" cf $appClassesJar -C "$appDir\build\obj" .
if ($LASTEXITCODE -ne 0) { throw "Falha ao empacotar classes compiladas em JAR." }

& "$buildToolsDir\d8.bat" --min-api 26 --lib $platformJar --output "$appDir\build\dex" $appClassesJar $libsJars
if ($LASTEXITCODE -ne 0 -or -not (Test-Path "$appDir\build\dex\classes.dex")) {
    throw "Falha na conversão para DEX (classes.dex não foi gerado pelo d8)."
}

# Adicionar classes.dex (e eventuais classes2.dex) ao APK base usando jar/zip
Set-Location "$appDir\build\dex"
$dexFiles = Get-ChildItem -Filter "*.dex" | ForEach-Object { $_.Name }
& "$javaDir\jar.exe" -uf "$appDir\build\bin\app-unaligned.apk" $dexFiles
if ($LASTEXITCODE -ne 0) { throw "Falha ao inserir DEX no APK." }
Set-Location $appDir

# 5. Alinhar APK com zipalign
Write-Host "[5/6] Alinhando APK com zipalign..."
& "$buildToolsDir\zipalign.exe" -v -p -f 4 "$appDir\build\bin\app-unaligned.apk" "$appDir\build\bin\app-aligned.apk"

# 6. Criar keystore de depuração se não existir e assinar
$keystorePath = "$appDir\debug.keystore"
if (-not (Test-Path $keystorePath)) {
    Write-Host "Gerando chave debug para assinatura..."
    & "$javaDir\keytool.exe" -genkey -v -keystore $keystorePath -storepass android -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US"
}

Write-Host "[6/6] Assinando APK com apksigner..."
& "$buildToolsDir\apksigner.bat" sign --ks $keystorePath --ks-pass pass:android --key-pass pass:android --out "$appDir\build\bin\comanda-falada.apk" "$appDir\build\bin\app-aligned.apk"

# Copiar para o destino final em tec/
Copy-Item "$appDir\build\bin\comanda-falada.apk" "C:\topicos-em-ia\tec\comanda-falada.apk" -Force

# Cópia obrigatória para o Google Drive (raiz para instalar no celular e pasta do projeto para compartilhar)
$driveRaiz = "G:\Meu Drive"
if (Test-Path $driveRaiz) {
    Copy-Item "C:\topicos-em-ia\tec\comanda-falada.apk" "$driveRaiz\comanda-falada.apk" -Force
    Write-Host ">>> APK copiado para o Google Drive (raiz): $driveRaiz\comanda-falada.apk"

    $drivePastaProjeto = "$driveRaiz\Comanda Falada"
    if (-not (Test-Path $drivePastaProjeto)) {
        New-Item -ItemType Directory -Force -Path $drivePastaProjeto | Out-Null
    }
    Copy-Item "C:\topicos-em-ia\tec\comanda-falada.apk" "$drivePastaProjeto\comanda-falada.apk" -Force
    Write-Host ">>> APK copiado para o Google Drive (pasta compartilhável): $drivePastaProjeto\comanda-falada.apk"
} else {
    Write-Warning "Google Drive ($driveRaiz) não encontrado neste momento. Verifique se o Google Drive para computador está montado."
}

Write-Host ">>> APK gerado com sucesso em: C:\topicos-em-ia\tec\comanda-falada.apk"
Get-Item "C:\topicos-em-ia\tec\comanda-falada.apk" | Select-Object Name, Length, LastWriteTime
