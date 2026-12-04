$ErrorActionPreference = "Stop"

Write-Host "================================================================================"
Write-Host "REPRODUZINDO BATERIA EXPERIMENTAL COMPLETA — COMANDA FALADA v10.8"
Write-Host "================================================================================"

$androidJar = "C:\Users\edson\AppData\Local\Android\Sdk\platforms\android-35\android.jar"
$zxingJar = "C:\topicos-em-ia\tec\android_app\libs\zxing-core-3.5.3.jar"
$outDir = "C:\topicos-em-ia\tec\android_app\build\exp_classes"
New-Item -ItemType Directory -Force -Path $outDir | Out-Null

Write-Host "`n[ETAPA 1/2] Compilando e executando Experimentos Java (Exp 1 a 4)..."
$fontes = @(Get-ChildItem "C:\topicos-em-ia\tec\android_app\src\br\ufrpe\comandafalada\*.java" |
    Where-Object { $_.Name -notmatch "Test\.java$|TesteGeralCompleto\.java$" } |
    ForEach-Object { $_.FullName })
$fontes += "C:\topicos-em-ia\tec\android_app\build\gen\br\ufrpe\comandafalada\R.java"
$fontes += "C:\topicos-em-ia\exp\ExperimentoComandaFaladaRunner.java"

javac -encoding UTF-8 -cp "$androidJar;$zxingJar" -d $outDir $fontes
if ($LASTEXITCODE -ne 0) { throw "Falha ao compilar ExperimentoComandaFaladaRunner.java" }

java "-Dfile.encoding=UTF-8" -cp "$outDir;$androidJar;$zxingJar" br.ufrpe.comandafalada.ExperimentoComandaFaladaRunner
if ($LASTEXITCODE -ne 0) { throw "Falha na execução de ExperimentoComandaFaladaRunner" }

Write-Host "`n[ETAPA 2/2] Executando Experimento 5 ASR (faster-whisper — ablação)..."
python "C:\topicos-em-ia\exp\experimento_asr_whisper.py"
if ($LASTEXITCODE -ne 0) { throw "Falha na execução de experimento_asr_whisper.py" }

Write-Host "`n>>> TODOS OS 5 EXPERIMENTOS CONCLUÍDOS COM SUCESSO!"
