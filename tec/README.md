# Comanda Falada · Demonstração Tecnológica Base

Este diretório contém a implementação demonstrável do **Comanda Falada · Passo à Frente**, integrando as 4 peças abertas da arquitetura:
1. **ASR (faster-whisper / whisper.cpp):** Transcrição de áudios em português brasileiro com injeção de vocabulário de cardápio via `initial_prompt`.
2. **GraphRAG (NetworkX):** Grafo de conhecimento com bares, bairros do Recife, níveis de conforto acústico (decibéis e tipo de som), relatos de acessibilidade física e cardápios estruturados (`bares_grafo.json`).
3. **Regras Determinísticas (`regras.py`):** Soma exata da conta sem erro de arredondamento/ponto flutuante, validação de teto de gasto, cálculo de proximidade GPS via fórmula de Haversine, geração de senha falada de 4 dígitos e payload Pix Copia e Cola (BR Code EMV) com CRC16 válido.
4. **Aplicação Android Nativa e APK Demonstrativo:** Código Java nativo em `android_app/` e APK assinado `comanda-falada.apk` pronto para instalação e teste no celular.

## Estrutura de Arquivos

- `transcrever.py`: Pipeline principal integrando transcrição, consulta ao grafo de bares e cálculo da comanda.
- `grafo.py`: Módulo NetworkX para modelagem e recuperação em grafo.
- `regras.py`: Módulo determinístico para comanda, Haversine, senha e Pix.
- `bares_grafo.json`: Base de conhecimento de bares do Recife e cardápios.
- `audios/`: Áudios em português para teste dos 3 casos (incluindo áudio com ruído simulado de bar).
- `comanda-falada.apk`: Aplicativo demonstrativo compilado para dispositivos Android.
- `android_app/`: Código-fonte da aplicação Android (layout acessível e Text-to-Speech).
- `compilar_apk.ps1`: Script PowerShell autônomo de compilação do APK usando o Android SDK.
- `executar_testes.ps1`: Script PowerShell que compila e executa todas as suítes de testes automatizados (`TesteGeralCompleto`, `LunaTempoAcessibilidadeTest`, `CardapioEstabelecimentoTddTest`, `PopupAvisoGoogleMapsTddTest`, `EstabilidadeAntiCrashTddTest`, `LayoutAcessibilidadeCompetitivoTddTest`, `ComandoVozAjudaTalkBackTddTest`, `AuditoriaBugsRobustezTddTest` e `ArquiteturaModularTddTest`).

## Política de TDD Obrigatório, Qualidade Multi-Cidade, Google Drive e Handoff

Antes de trabalhar neste projeto, visite e leia `AGENTS.md`, `HANDOFF.md`, `va2/cmp.md` e este `tec/README.md`.

Toda correção de bug ou nova funcionalidade no aplicativo Comanda Falada segue obrigatoriamente **TDD (Test-Driven Development)**:

1. **Red (Vermelho):** escrever primeiro o teste automatizado que reproduz o bug ou especifica a nova regra e comprovar que ele falha antes de alterar o código de produção.
2. **Green (Verde):** corrigir o problema diretamente no componente compartilhado (verificando sempre se o bug ocorre também em outras cidades e categorias) até que todos os testes passem.
3. **Refactor, Build e Google Drive Obrigatório:** refatorar mantendo a clareza, recompilar o APK com `compilar_apk.ps1` (que copia automaticamente o APK para `G:\Meu Drive\comanda-falada.apk` e `G:\Meu Drive\Comanda Falada\comanda-falada.apk`) e validar novamente com `executar_testes.ps1`.
4. **Handoff Obrigatório:** quando a janela de conversa estiver grande, atualizar obrigatoriamente `HANDOFF.md` com o estado completo do projeto antes de continuar ou encerrar.

### Como executar a bateria completa de testes

```powershell
powershell -ExecutionPolicy Bypass -File .\executar_testes.ps1
```

## Como rodar o pipeline no PC

```bash
pip install -r requirements.txt
python transcrever.py
```

## Como instalar o APK no Android

Conecte o smartphone Android com a Depuração USB ativada e execute:

```bash
adb install -r comanda-falada.apk
```
Ou copie o arquivo `comanda-falada.apk` para o armazenamento do celular e toque nele para instalar diretamente.
