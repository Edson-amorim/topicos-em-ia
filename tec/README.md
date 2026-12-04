# Comanda Falada · Demonstração Tecnológica e Aplicativo Android (v10.8)

Este diretório reúne o pipeline demonstrativo em Python (Artefato 3) e o código-fonte completo do aplicativo Android nativo **Comanda Falada · Passo à Frente (v10.8, `versionCode=21`, 501 KB)**, estruturado em **12 módulos Java coesos** e certificado por **370/370 testes automatizados TDD em 11 suítes**:

1. **ASR (faster-whisper / whisper.cpp + Reconhecimento Nativo Push-to-Talk):** Transcrição de comandos de voz em português brasileiro sob demanda, sem auto-reabertura de microfone sobre o TalkBack.
2. **GraphRAG e Catálogo 100% Real Verificado (`NetworkX`, `bares_grafo.json` e `CatalogoEstabelecimentosRepositorio.java`):** **27 estabelecimentos reais verificados** nas 5 regiões do Brasil e 7 categorias oficiais, com coordenadas reais, conforto acústico em decibéis, zero bares fictícios, zero pratos inventados e zero chaves Pix falsas.
3. **Acessibilidade Nativa Android (`AcessibilidadeTalkBackHelper.java` e `NavegacaoAcessivelHelper.java`):** 100% delegada ao leitor de tela do sistema (**TalkBack**), zero TTS próprio concorrente, contraste WCAG 2.1 AAA (maior ou igual a 7,0:1), zero emojis em rótulos, `accessibilityLiveRegion="polite"` concisa e deduplicada e **botão Fechar acessível** (fixo na barra inferior e no topo das seções Cardápio, Comanda e Pagamento) para retorno imediato ao topo da tela inicial.
4. **IA de Pagamento Pix e Leitor Acessível de QR Code 100% Offline (`AssistentePagamentoPixIA.java`, `LeitorQrPixActivity.java`, `DialogosPagamentoPixHelper.java` e `ComandaPixUtilitarios.java`):** Decodificação offline via **ZXing Core 3.5.3** (`libs/zxing-core-3.5.3.jar`), autofoco contínuo, lanterna, bipes, vibração, auditoria anti-erro/anti-golpe contra divergência de valor, preenchimento automático em QR Code estático, conferência de Pix colado/compartilhado, normalização de chave Pix real, divisão exata da conta em centavos e geração EMV BR Code UTF-8 com CRC16-CCITT.

## Estrutura de Arquivos

- `transcrever.py`, `grafo.py`, `regras.py`: Pipeline Python demonstrativo do Artefato 3 (Whisper, NetworkX e regras determinísticas).
- `bares_grafo.json`: Base estruturada sincronizada com os 27 estabelecimentos reais verificados.
- `audios/` e `demonstracao.mp4`: Áudios de teste e vídeo oficial do Artefato 3 (incluindo gravação real com a voz do autor).
- `comanda-falada.apk`: APK Android v10.8 compilado, alinhado e assinado (`501.594` bytes).
- `android_app/`: Código-fonte Java nativo (12 módulos de produção, layout XML WCAG 2.1 AAA, `libs/zxing-core-3.5.3.jar` e 11 suítes TDD).
- `compilar_apk.ps1`: Script PowerShell autônomo de compilação (`aapt2`, `javac`, `jar`, `d8`, `zipalign`, `apksigner`) com sincronização automática no Google Drive.
- `executar_testes.ps1`: Script PowerShell que compila e executa todas as **11 suítes TDD (370/370 testes aprovados)**:
  1. `TesteGeralCompleto` (98/98)
  2. `LunaTempoAcessibilidadeTest` (34/34)
  3. `CardapioEstabelecimentoTddTest` (27/27)
  4. `PopupAvisoGoogleMapsTddTest` (11/11)
  5. `EstabilidadeAntiCrashTddTest` (21/21)
  6. `LayoutAcessibilidadeCompetitivoTddTest` (39/39)
  7. `ComandoVozAjudaTalkBackTddTest` (63/63)
  8. `AuditoriaBugsRobustezTddTest` (19/19)
  9. `ArquiteturaModularTddTest` (19/19)
  10. `VeracidadeEstabelecimentosTddTest` (15/15)
  11. `AssistentePagamentoQrTddTest` (24/24)

## Política de TDD Obrigatório, Veracidade, Google Drive e Handoff

Antes de trabalhar neste projeto, visite e leia `AGENTS.md`, `HANDOFF.md`, `va2/cmp.md` e este `tec/README.md`.

Toda correção de bug ou nova funcionalidade segue obrigatoriamente **TDD (Red -> Green -> Refactor)**:

1. **Red:** escrever primeiro o teste automatizado que reproduz o bug ou especifica a nova regra e comprovar que ele falha antes da alteração.
2. **Green:** implementar no componente compartilhado preservando veracidade absoluta (zero dados fictícios), acessibilidade TalkBack nativa e o limite de 4.600 linhas em `MainActivity.java`.
3. **Refactor, Build e Google Drive Obrigatório:** recompilar com `compilar_apk.ps1` (que atualiza `G:\Meu Drive\comanda-falada.apk` e `G:\Meu Drive\Comanda Falada\comanda-falada.apk`) e revalidar 100% com `executar_testes.ps1`.
4. **Handoff Obrigatório:** atualizar `HANDOFF.md` ao concluir cada marco relevante.

### Comandos Principais

```powershell
# Rodar todas as 11 suítes TDD (370 testes)
powershell -ExecutionPolicy Bypass -File .\executar_testes.ps1

# Compilar e assinar o APK v10.8
powershell -ExecutionPolicy Bypass -File .\compilar_apk.ps1

# Instalar no smartphone Android via ADB
adb install -r comanda-falada.apk
```

### Rodar o pipeline Python no PC

```bash
pip install -r requirements.txt
python transcrever.py
```
