$ErrorActionPreference = "Stop"

$platformJar = "C:\Users\edson\AppData\Local\Android\Sdk\platforms\android-35\android.jar"
$javaDir = "C:\Program Files\Java\jdk-17\bin"
$appDir = "C:\topicos-em-ia\tec\android_app"
$srcDir = "$appDir\src"
$testBin = "$appDir\build\test_bin"

if (-not (Test-Path $testBin)) {
    New-Item -ItemType Directory -Force -Path $testBin | Out-Null
}

$libsJars = @()
if (Test-Path "$appDir\libs") {
    $libsJars = Get-ChildItem -Path "$appDir\libs" -Filter *.jar | ForEach-Object { $_.FullName }
}
$cpCompilacao = (@($platformJar, $srcDir) + $libsJars) -join ";"
$cpExecucao = (@($platformJar, $testBin) + $libsJars) -join ";"

$javaFiles = Get-ChildItem -Recurse -Include *.java "$srcDir", "$appDir\build\gen" | ForEach-Object { $_.FullName }
& "$javaDir\javac.exe" -encoding UTF-8 -cp $cpCompilacao -d $testBin $javaFiles
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host "`n>>> [TESTE 1] EXECUTANDO TESTE GERAL COMPLETO..."
& "$javaDir\java.exe" -cp $cpExecucao br.ufrpe.comandafalada.TesteGeralCompleto
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host "`n>>> [TESTE 2] EXECUTANDO LUNA TEMPO ACESSIBILIDADE TEST..."
& "$javaDir\java.exe" -cp $cpExecucao br.ufrpe.comandafalada.LunaTempoAcessibilidadeTest
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host "`n>>> [TESTE 3] EXECUTANDO SUÍTE TDD CARDÁPIO E SELEÇÃO DE ESTABELECIMENTO..."
& "$javaDir\java.exe" -cp $cpExecucao br.ufrpe.comandafalada.CardapioEstabelecimentoTddTest
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host "`n>>> [TESTE 4] EXECUTANDO SUÍTE TDD POP-UP AVISO GOOGLE MAPS..."
& "$javaDir\java.exe" -cp $cpExecucao br.ufrpe.comandafalada.PopupAvisoGoogleMapsTddTest
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host "`n>>> [TESTE 5] EXECUTANDO SUÍTE TDD ESTABILIDADE ANTI-CRASH / ANTI-ANR..."
& "$javaDir\java.exe" -cp $cpExecucao br.ufrpe.comandafalada.EstabilidadeAntiCrashTddTest
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host "`n>>> [TESTE 6] EXECUTANDO SUÍTE TDD LAYOUT COMPETITIVO, WCAG 2.1 AAA E INTEGRIDADE..."
& "$javaDir\java.exe" -cp $cpExecucao br.ufrpe.comandafalada.LayoutAcessibilidadeCompetitivoTddTest
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host "`n>>> [TESTE 7] EXECUTANDO SUÍTE TDD COMANDO DE VOZ AJUDA & ANTI-REPETIÇÃO NO TALKBACK..."
& "$javaDir\java.exe" -cp $cpExecucao br.ufrpe.comandafalada.ComandoVozAjudaTalkBackTddTest
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host "`n>>> [TESTE 8] EXECUTANDO SUÍTE TDD AUDITORIA PREVENTIVA DE BUGS E ROBUSTEZ (GITHUB)..."
& "$javaDir\java.exe" -cp $cpExecucao br.ufrpe.comandafalada.AuditoriaBugsRobustezTddTest
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host "`n>>> [TESTE 9] EXECUTANDO SUÍTE TDD ARQUITETURA MODULAR E MANUTENIBILIDADE..."
& "$javaDir\java.exe" -cp $cpExecucao br.ufrpe.comandafalada.ArquiteturaModularTddTest
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host "`n>>> [TESTE 10] EXECUTANDO SUÍTE TDD VERACIDADE ABSOLUTA DE BARES E CARDÁPIOS..."
& "$javaDir\java.exe" -cp $cpExecucao br.ufrpe.comandafalada.VeracidadeEstabelecimentosTddTest
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host "`n>>> [TESTE 11] EXECUTANDO SUÍTE TDD IA DE PAGAMENTO PIX E LEITOR DE QR CODE ACESSÍVEL..."
& "$javaDir\java.exe" -cp $cpExecucao br.ufrpe.comandafalada.AssistentePagamentoQrTddTest
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
