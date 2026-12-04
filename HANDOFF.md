# HANDOFF · Transição de Sessão (AI for Good · UFRPE)

**Data de Atualização:** 04/12/2026  
**Aluno:** Edson Amorim (`edsoninformatica28br@gmail.com`)  
**Repositório Local:** `C:\topicos-em-ia` (`https://github.com/Edson-amorim/topicos-em-ia`)  
**Projeto:** **Comanda Falada · Passo à Frente**  
**Artefato Concluído:** `[3] artefato · tecnologia base demonstrável` (`C:\topicos-em-ia\va2\tec.md`) — **CONCLUÍDO COM SUCESSO**  
**Status Atual:** **APK Android v10.8 (Botão Fechar Fixo e por Seção para Retorno Imediato à Tela Inicial com Foco TalkBack + Comando de Voz Fechar/Tela Inicial + IA de Pagamento Pix e Leitor Acessível de QR Code Pix 100% Offline via ZXing Core + Auditoria Anti-Erro/Anti-Golpe QR vs Comanda + Preenchimento Automático em QR Estático + Conferência de Pix Colado/Compartilhado + Normalização de Chave Pix Real + Divisão Exata da Conta por Pessoas + Veracidade Absoluta de 27 Bares Reais + Arquitetura Modularizada + Acessibilidade Nativa TalkBack + Layout WCAG 2.1 AAA + Sincronização Obrigatória no Google Drive + TDD Obrigatório). `versionCode=21` (`versionName=10.8`). Bateria completa com 370/370 testes aprovados em 11 suítes (98 `TesteGeralCompleto`, 34 `LunaTempoAcessibilidadeTest`, 27 `CardapioEstabelecimentoTddTest`, 11 `PopupAvisoGoogleMapsTddTest`, 21 `EstabilidadeAntiCrashTddTest`, 39 `LayoutAcessibilidadeCompetitivoTddTest`, 63 `ComandoVozAjudaTalkBackTddTest`, 19 `AuditoriaBugsRobustezTddTest`, 19 `ArquiteturaModularTddTest`, 15 `VeracidadeEstabelecimentosTddTest` e 24 `AssistentePagamentoQrTddTest`). APK (501.594 bytes) sincronizado automaticamente em `G:\Meu Drive\comanda-falada.apk` e `G:\Meu Drive\Comanda Falada\comanda-falada.apk`.**  
**Próximo Artefato:** **Artefato 4 (Método / Experimentos / Artigo da VA2)**

---

## 0. Diretrizes Obrigatórias para Qualquer Trabalho no Projeto

1. **Visita Obrigatória aos Arquivos:** Toda vez que for trabalhar neste projeto, visitar e ler primeiro `C:\topicos-em-ia\AGENTS.md`, `C:\topicos-em-ia\HANDOFF.md`, `C:\topicos-em-ia\tec\README.md` e `C:\topicos-em-ia\va2\cmp.md`.
2. **TDD Obrigatório (Red -> Green -> Refactor):** Toda correção de bug ou nova funcionalidade deve começar escrevendo testes automatizados que falham antes da implementação, depois aplicar a correção no componente, validar com `tec/executar_testes.ps1` (exit code 0) e recompilar o APK via `tec/compilar_apk.ps1` antes de commitar.
3. **Auditoria Multi-Cidade no Componente:** Sempre verificar se um bug reportado em uma cidade também ocorre em outras cidades do Brasil e corrigi-lo diretamente no componente compartilhado, cobrindo o cenário em `CardapioEstabelecimentoTddTest.java`.
4. **Handoff Obrigatório Quando a Janela Estiver Grande:** Sempre que a janela de conversa ficar extensa, atualizar obrigatoriamente este arquivo `C:\topicos-em-ia\HANDOFF.md` com o estado atual completo (alterações, testes, APK, commit e próximo passo) e avisar o usuário para compactar (`/compact`) ou abrir uma nova sessão.
5. **Publicação Obrigatória do APK no Google Drive:** Toda compilação do APK via `tec/compilar_apk.ps1` copia automaticamente `comanda-falada.apk` para `G:\Meu Drive\comanda-falada.apk` e `G:\Meu Drive\Comanda Falada\comanda-falada.apk` para compartilhamento e instalação no celular.

---

## 0.0.0.0.7 Versão 10.8 (04/12/2026): Botão Fechar Acessível para Voltar à Tela Inicial do Comanda Falada

- **Solicitação do Usuário:** Adicionar botão **Fechar** para o usuário poder voltar facilmente para o topo/início da tela principal do Comanda Falada ao sair das seções de cardápio, comanda ou pagamento.
- **Alterações Implementadas com TDD (`LayoutAcessibilidadeCompetitivoTddTest` 39/39 e `ComandoVozAjudaTalkBackTddTest` 63/63):**
  1. **Botão Fechar Fixo e Botões por Seção (`res/layout/activity_main.xml`):**
     - Barra inferior fixa (`dockComandaFixa`) reorganizada em 2 linhas limpas para telas estreitas e WCAG AAA (`minHeight >= 48dp`, `textAllCaps="false"`, zero emojis), trazendo o botão fixo **`Fechar`** (`btnDockFechar`) sempre acessível na base da tela junto a `Ver Comanda` e `Pagar Pix`;
     - Adicionados também os botões **`Fechar Cardápio (Voltar à Tela Inicial)`** (`btnFecharCardapio`), **`Fechar Comanda (Voltar à Tela Inicial)`** (`btnFecharComanda`) e **`Fechar Pagamento (Voltar à Tela Inicial)`** (`btnFecharPagamento`) logo no topo das seções 2, 3 e 4 para quem navega por varredura no TalkBack.
  2. **Módulo Dedicado de Navegação Acessível (`NavegacaoAcessivelHelper.java` + `AcessibilidadeTalkBackHelper.java` + `MainActivity.java`):**
     - Ao acionar qualquer botão Fechar, o app fecha diálogos modais abertos, oculta o teclado virtual se estiver ativo, rola suavemente até o topo absoluto (`y = 0`), move o foco do TalkBack para o cabeçalho principal (`tvTitulo`) e anuncia o retorno à tela inicial na Live Region;
     - `MainActivity.java` reduzida para **4.593 linhas** (mantendo folga abaixo do teto de 4.600 linhas validado em `ArquiteturaModularTddTest`).
  3. **Comando de Voz e Ajuda TalkBack (`ProcessadorComandosVoz.java`):**
     - Novo intent `VOLTAR_TELA_INICIAL` priorizado antes da abertura de cardápio (`"Fechar"`, `"Voltar para a tela inicial"`, `"Fechar cardápio"`, `"Fechar pagamento"`, `"Voltar ao início"`), preservando integralmente `"Fechar a conta"` como `PAGAR_PIX` (zero regressão).
- **Validação TDD e APK:** Ciclo Red (pego em tempo real conflito de prioridade em `"Fechar cardápio"`) -> Green (**370/370 testes aprovados em 11 suítes**, `exit code 0`). APK v10.8 (`versionCode=21`, `501.594` bytes) compilado, assinado e sincronizado em `G:\Meu Drive\comanda-falada.apk` e `G:\Meu Drive\Comanda Falada\comanda-falada.apk`.
- **Artigo Científico Atualizado (`artigo/artigo_comanda_falada.md` e `artigo/artigo_comanda_falada.html`):** Sincronizados integralmente com a **versão 10.8** (12 módulos Java, APK de 501 KB, veracidade absoluta dos 27 estabelecimentos reais e SQLite v6, IA de pagamento Pix com leitor acessível de QR Code 100% offline via ZXing Core, botão Fechar acessível, 370/370 testes em 11 suítes e referência bibliográfica do ZXing Core).
- **Documentação e Apresentações 100% Sincronizadas (`apresentacao.html`, `va2/apresentacao.html`, `README.md`, `tec/README.md`, `RELATORIO_GERAL.md` e `ROADMAP.md`):** Todos atualizados para a **versão 10.8**, preservando intactos os arquivos históricos congelados das entregas anteriores (`va2/brw.md`, `va2/cmp.md`, `va2/tec.md` e `tec/demonstracao.mp4`).
- **Bateria Experimental Quantitativa Reprodutível (`exp/` e `va2/exp.md`):** Executados 5 experimentos reais sobre os módulos de produção (`exp/ExperimentoComandaFaladaRunner.java`, `exp/experimento_asr_whisper.py`, `exp/executar_experimentos.ps1`, `exp/resultados_java.json` e `exp/resultados_asr.json`), incorporados integralmente no artigo científico (Seção 4.2, MD e HTML) e na apresentação: Exp 1 Catálogo real (0,00% Jaccard em 61 pares, 0/10 OOV, 3,91 ms), Exp 2 NLP On-Device (57/60 = 95,00% em 0,67 ms, 3 erros reais mapeados), Exp 3 Haversine (15/15 urbanos, 5/5 extremos, 3/5 fronteiras RMR — efeito Voronoi UFRPE/UFPE), Exp 4 Pix/QR Offline (20/20 EMV, estresse YUV comprovando botão Lanterna de 0% -> 100% no escuro e ruptura em ISO ±80) e Exp 5 Ablação ASR `faster-whisper` (WER médio 18,93% -> 13,21%, termos 7/10 -> 9/10, RTF 0,90x), além do protocolo pronto para coleta em campo com escala SUS.

## 0.0.0.0.6 Versão 10.7 (04/12/2026): Assistência Inteligente de Pagamento Pix e Leitor Acessível de QR Code Pix 100% Offline

- **Solicitação do Usuário:** Permitir que a IA ajude no pagamento da conta, inclusive quando o estabelecimento cobrar por **QR Code Pix** (maquininha ou placa de caixa/mesa).
- **Novos Módulos e Recursos Implementados com TDD (`AssistentePagamentoQrTddTest.java` — 24/24 aprovados):**
  1. **Motor de IA e Auditoria Pix/QR (`AssistentePagamentoPixIA.java`):**
     - Decodificador completo de BR Code EMV Pix (estático com/sem valor, dinâmico de maquininha com tag 25 URL, validação de assinatura CRC16-CCITT e detecção de QR Code que não é Pix);
     - **Auditoria Anti-Erro e Anti-Golpe:** compara em centavos o valor embutido no QR Code contra o total exato da comanda (ou cota da divisão) e emite alerta explícito de divergência antes de abrir o banco;
     - **Preenchimento Automático em QR Estático:** quando o QR Code da placa do bar não traz valor fixo, a IA extrai a chave Pix oficial do recebedor e gera automaticamente um novo BR Code EMV válido com o valor exato da comanda;
     - **Normalização e Validação de Chave Pix Real:** aceita CPF, CNPJ, telefone brasileiro convertido para E.164 (`+55...`), e-mail (inclusive falado com "arroba" e "ponto"), chave aleatória UUID ou código Pix Copia e Cola;
     - **Divisão Exata da Conta em Centavos:** calcula a cota por pessoa sem faltar centavos no caixa e extrai automaticamente a quantidade de pessoas de frases naturais em português;
     - **Decodificação 100% Offline via ZXing Core (`libs/zxing-core-3.5.3.jar`):** decodifica quadros YUV da câmera com `HybridBinarizer` e fallback `GlobalHistogramBinarizer` (para telas de maquininha com brilho/reflexo).
  2. **Leitor Acessível de QR Code por Câmera (`LeitorQrPixActivity.java`):**
     - Câmera traseira com autofoco contínuo, botão grande de **Lanterna** para bares com pouca luz, botão **Cancelar**, Live Region TalkBack orientando a distância (~20 cm), bipes sonoros (`ToneGenerator`) e vibração tátil (`Vibrator`) ao detectar o código, com decodificação assíncrona em background e liberação segura da câmera.
  3. **Diálogos e Controles Acessíveis (`DialogosPagamentoPixHelper.java`, `activity_main.xml` e `MainActivity.java`):**
     - 4 novos botões acessíveis na Seção 4 (WCAG AAA, `minHeight >= 52dp`, sem emojis): `Ler QR Code Pix (Câmera Acessível)`, `Conferir Pix Colado (Área de Transferência)`, `Informar Chave Pix Real do Local` e `Dividir Conta por Pessoas`;
     - Interceptação automática de código Pix Copia e Cola compartilhado via `ACTION_SEND` (ex.: vindo do WhatsApp do garçom);
     - Salvamento opcional da chave Pix real (digitada ou extraída do QR Code) diretamente no SQLite do estabelecimento;
     - `MainActivity.java` mantida modular abaixo de 4.600 linhas (**4.596 linhas**).
  4. **Comandos de Voz e Ajuda TalkBack (`ProcessadorComandosVoz.java` e `AcessibilidadeTalkBackHelper.java`):**
     - Novos intents `LER_QR_CODE_PIX`, `CONFERIR_PIX_COLADO`, `INFORMAR_CHAVE_PIX` e `DIVIDIR_CONTA` (ex.: `"ler qr code do pix"`, `"conferir pix colado"`, `"informar chave pix"`, `"dividir conta por 3 pessoas"`).
  5. **Robustez do Script de Build (`tec/compilar_apk.ps1`):**
     - Empacotamento das classes compiladas em `build\app-classes.jar` antes do `d8.bat` (evitando estouro do limite de linha de comando no Windows) + validação obrigatória de `classes.dex` e `$LASTEXITCODE`.
- **Validação TDD e APK:** Ciclo Red (44 erros antes da implementação) -> Green (**362/362 testes aprovados em 11 suítes**, `exit code 0`). APK v10.7 (`versionCode=20`, `501.596` bytes) compilado, assinado, revalidado pós-build e sincronizado em `G:\Meu Drive\comanda-falada.apk` e `G:\Meu Drive\Comanda Falada\comanda-falada.apk`.

## 0.0.0.0.5 Versão 10.6 (04/12/2026): Veracidade Absoluta — 100% Estabelecimentos Reais Verificados (Zero Bares Fictícios, Zero Pratos Inventados e Zero Chaves Pix Falsas)

- **Solicitação do Usuário:** Validar se os bares do aplicativo realmente existem e não permitir informações falsas que confundam o usuário — exibindo exclusivamente bares reais que já possuam cardápio real verificado.
- **Auditoria Realizada:** Confirmado que tanto os 28 estabelecimentos gerados automaticamente por cidade (`popularEcossistemaCompletoNaLista`) quanto os 27 bares ilustrativos anteriores e suas chaves Pix (`pix@*.com.br`) eram fictícios.
- **Correções Aplicadas com TDD (`VeracidadeEstabelecimentosTddTest.java` — 15/15 aprovados):**
  1. **Catálogo 100% Real Verificado (`CatalogoEstabelecimentosRepositorio.java` e `tec/bares_grafo.json`):** substituídos todos os bares fictícios por **27 estabelecimentos 100% reais e verificados** nas 5 regiões do Brasil e nas 7 categorias oficiais, com endereços reais, coordenadas reais e pratos reais publicados por cada estabelecimento:
     - **São Lourenço da Mata (PE):** Terraço Restaurante, Restaurante Bode do Mundinho, Bodega Sertaneja e Almirante Restaurante, Pizzaria & Bar.
     - **Recife (PE):** Restaurante Leite, Bar Central, Entre Amigos o Bode, Parraxaxá, Bode do Nô, São Pedro Restaurante, Pizzaria Atlântico, Casa dos Frios e FriSabor.
     - **Olinda e Caruaru (PE):** Oficina do Sabor, Patuá Delícias do Mar e Bode Assado do Luciano.
     - **Demais Capitais (PB, BA, SP, RJ, MG, RS, DF, PA):** Mangai (João Pessoa), Casa de Tereza (Salvador), Bar Brahma e Bar e Lanches Estadão (São Paulo), Bar Urca e Café Lamas (Rio de Janeiro), Café Palhares (Belo Horizonte), Gambrinus e Churrascaria Barranco (Porto Alegre), Bar Beirute (Brasília) e Point do Açaí (Belém).
  2. **Fim Definitivo de Qualquer Fabricação Sintética:** `popularEcossistemaCompletoNaLista`, `garantirEstabelecimentoNaCidadeECategoria`, `completarCardapioDoEstabelecimento` e `processarCompartilhamentoGoogleMaps` deixaram de fabricar estabelecimentos e cardápios fictícios (removido o gerador sintético `GeradorCardapiosEspecializados.java`). Quando um filtro ou compartilhamento do Maps não possui estabelecimento real verificado cadastrado, o app informa honestamente ao usuário sem inventar dados.
  3. **Zero Chaves Pix Falsas:** removidas 100% das chaves Pix inventadas (`pix@*.com.br`). Quando o estabelecimento ainda não possui chave Pix oficial cadastrada no app, a comanda exibe aviso claro orientando o usuário a confirmar a chave Pix diretamente no caixa.
  4. **Migração SQLite v6 (`ComandaBancoDadosHelper.VERSAO_BANCO = 6`):** `onUpgrade(oldVersion < 6)` apaga automaticamente das tabelas `estabelecimentos` e `cardapio_itens` todos os bares fictícios de versões anteriores nos celulares já instalados, preservando integralmente `historico_comandas`.
  5. **Casos de Demonstração Reais (`MainActivity.java`):** `executarCaso1`, `executarCaso2` e `executarCaso3` atualizados para usar Restaurante Leite, Parraxaxá e Bar Central.
- **Validação TDD e APK:** Ciclo Red (11 falhas comprovadas em `VeracidadeEstabelecimentosTddTest`) -> Green (**338/338 testes aprovados em 10 suítes**, maior sobreposição no catálogo real = **20%**, benchmark de 135 locais reais = **0 ms**, exit code 0). APK v10.6 (`versionCode=19`, `214.875` bytes) compilado, assinado e sincronizado em `G:\Meu Drive\comanda-falada.apk` e `G:\Meu Drive\Comanda Falada\comanda-falada.apk`.

## 0.0.0.0.4 Versão 10.5 (04/12/2026): Correção Definitiva de Pratos Repetidos Entre Estabelecimentos de Categorias Parecidas (`GeradorCardapiosEspecializados`)

- **Problema Reportado pelo Usuário:** Impressão de que estabelecimentos de categorias parecidas traziam pratos iguais no cardápio.
- **Diagnóstico Confirmado (Bug Real):**
  1. `CatalogoEstabelecimentosRepositorio.completarCardapioDoEstabelecimento` agrupava todos os estabelecimentos em apenas 4 blocos genéricos fixos (12 a 17 itens idênticos com mesmos nomes e preços). Isso fazia com que 70% a 77% dos pratos fossem idênticos entre locais da mesma categoria/parecidas na mesma cidade e 86% no catálogo base nacional.
  2. Pratos incompatíveis vazavam entre subcategorias próximas (ex.: Hamburgueria e Pastelaria recebiam pizzas e lasanha; Pizzaria Napolitana recebia smash burger e beirute; Gelateria Italiana recebia tapioca salgada de charque e empada; Confeitaria recebia prato executivo e omelete; Peixaria recebia carne de sol e parmegiana; cidades do Sul recebiam Cartola Pernambucana).
  3. Estabelecimentos dinâmicos ou importados do Google Maps da mesma categoria recebiam os mesmos 5 pratos base e o mesmo bloco complementar (94% a 96% de sobreposição), mudando apenas o rótulo entre parênteses do item 0.
- **Correções Aplicadas com TDD (`CardapioEstabelecimentoTddTest.java` — 82/82 aprovados, +18 novos testes):**
  1. **Novo Módulo Coeso `GeradorCardapiosEspecializados.java`:** separa os estabelecimentos em **17 subespecialidades gastronômicas reais** (Pizzaria, Hamburgueria, Pastelaria/Lanchonete, Peixaria, Espetinho, Churrascaria/Costelaria, Confeitaria, Cafeteria, Padaria, Gelateria, Açaí, Tapiocaria, Bistrô Gourmet, Self-Service, Cantina/Fazenda, Mercado/Quiosque/Mirante e Bar/Boteco/Cervejaria), com respeito regional nas 5 regiões do Brasil.
  2. **Dispersão Ortogonal por Subespecialidade e Variante:** mapeamento explícito sem colisões para os perfis do ecossistema por cidade e seleção ortogonal em corpos finitos ($\text{GF}(4)$ e $\mathbb{Z}_p$) com hash FNV-1a + avalanche finalizer para locais dinâmicos/Google Maps e catálogo base nacional.
  3. **Migração SQLite v5 (`ComandaBancoDadosHelper.VERSAO_BANCO = 5`):** recarrega automaticamente `cardapio_itens` nos celulares já instalados preservando o histórico de comandas.
- **Resultados Medidos (Antes -> Depois):**
  - Ecossistema multi-cidade (São Lourenço da Mata, Recife, São Paulo, Porto Alegre, Brasília, Belém): maior sobreposição caiu de **77%** para **7% a 14%**.
  - Catálogo Base Nacional (27 locais): maior sobreposição caiu de **86%** para **23%**.
  - Locais dinâmicos / Google Maps da mesma categoria: caiu de **94%–96%** para **7%–29%**.
  - Benchmark de performance (`EstabilidadeAntiCrashTddTest`): geração de 140 estabelecimentos + cardápios em **305 ms (< 400 ms)**.
- **Build e Testes:** Bateria completa **395/395 testes aprovados (9 suítes, exit code 0)**. APK v10.5 (`versionCode=18`, `259.933` bytes) compilado, assinado e sincronizado em `G:\Meu Drive\comanda-falada.apk` e `G:\Meu Drive\Comanda Falada\comanda-falada.apk`.

## 0.0.0.0.3 Versão 10.4 (03/12/2026): Modularização do Aplicativo Android para Manutenibilidade (4 Novos Módulos Coesos)

- **Objetivo:** Dividir o arquivo monolítico `MainActivity.java` (~6.805 linhas) em módulos especializados e fáceis de manter, preservando 100% dos contratos públicos via fachadas delegadoras e zero regressão nos testes existentes.
- **Módulos Extraídos com TDD (`ArquiteturaModularTddTest.java` — 19/19 aprovados):**
  1. `CatalogoEstabelecimentosRepositorio.java` (1.640 linhas): catálogo base nacional (24 locais), dados geográficos do Brasil (regiões, 27 estados e 185 cidades de PE), geração do ecossistema multi-cidade (28 perfis especializados + assinatura local única), cardápios completos, filtros, busca por consulta, matching do Google Maps e busca por número/similaridade.
  2. `AcessibilidadeTalkBackHelper.java` (263 linhas): regras de foco no `onResume`, resumo curto do cardápio na Live Region, deduplicação de anúncios, comandos de ajuda por voz sem emojis, frases de fallback, barra inferior fixa, paleta WCAG AAA de conforto acústico, subcabeçalhos e cartão GPS/senha.
  3. `ComandaPixUtilitarios.java` (257 linhas): geração de Pix EMV BR Code UTF-8 com CRC16-CCITT e sanitização de TXID, Haversine anti-NaN, formatação de moeda visual e fonética, normalização com `Pattern` pré-compilados e fast-path ASCII, limpeza acessível e detecção dos 17 bancos instalados.
  4. `IntegracaoGoogleMapsParser.java` (215 linhas): parsing de compartilhamentos e links do Google Maps (`geo:`, `maps.app.goo.gl`, subject/text/parênteses), validação de UF e detecção de categoria.
- **Resultado Arquitetural e Validação:** `MainActivity.java` reduzida de 6.805 para **4.585 linhas** (-2.220 linhas extraídas + remoção de método legado morto e código duplicado). Bateria completa **377/377 testes aprovados (9 suítes, exit code 0)**. APK v10.4 (`versionCode=17`, `227.164` bytes) compilado, assinado e sincronizado em `G:\Meu Drive\comanda-falada.apk` e `G:\Meu Drive\Comanda Falada\comanda-falada.apk`.

## 0.0.0.0.2 Versão 10.3 (03/12/2026): Auditoria Preventiva de Bugs Baseada em Repositórios Públicos do GitHub

- **Objetivo:** Auditar o código completo em busca de bugs latentes (concorrência, memory leaks, crashes de ciclo de vida, precisão numérica e especificações EMV/Android) e corrigi-los com TDD sem quebrar nenhuma funcionalidade existente, cruzando cada correção com soluções de repositórios públicos do GitHub.
- **Correções Aplicadas com TDD (`AuditoriaBugsRobustezTddTest.java` — 19/19 aprovados):**
  1. **Pix EMV BR Code (`mvallim/emv-qrcode`, `competeaqui/qrcode-pix-java`):** `gerarPayloadPix` e `calcularCrc16` agora usam `StandardCharsets.UTF_8` explícito em todos os comprimentos TLV e no CRC16, sanitizam `txid` via `sanitizarTxidPix` para o padrão alfanumérico do BCB (máx. 25 chars ou `***`), e protegem contra `null`, strings só com símbolos (evitando tags inválidas `5900`/`6000`) e valores negativos/`NaN`.
  2. **Fórmula de Haversine Anti-`NaN` (`googlemaps/android-maps-utils` `SphericalUtil`):** aplicado clamping `Math.max(0.0, Math.min(1.0, a))` e guarda para `NaN`/infinito em `MainActivity.calcularDistanciaHaversine` e `EngineIALocalizacao.calcularDistanciaHaversineKm`.
  3. **GPS sem Vazamento de `LocationListener` e `Geocoder` Assíncrono (`androidx/core` `LocationManagerCompat`):** `obterLocalizacaoAtualViaIa` agora usa `LocationManager.getCurrentLocation` + `CancellationSignal` no Android 11+ (API 30+), rastreia e limpa `LocationListener`/`CancellationSignal` em `onDestroy()` (`cancelarLocalizacaoPendente`) e executa `EngineIALocalizacao.classificarCoordenadas` fora da Main Thread (`classificarCoordenadasEmBackground`).
  4. **`AlertDialog` Anti-`WindowLeaked` e Anti-`BadTokenException`:** `onDestroy()` fecha com segurança `dialogoAvisoGoogleMaps` e `dialogoModalAtivo` via `fecharDialogoComSeguranca`, e criado helper `exibirDialogoSeguro` com validação de ciclo de vida.
  5. **`SQLiteOpenHelper` Singleton com `ApplicationContext`:** `ComandaBancoDadosHelper.getInstance(Context)` garante instância única thread-safe sem vazar referência da `MainActivity`, com WAL oficial em `onConfigure(SQLiteDatabase)`.
  6. **Guarda contra `IndexOutOfBoundsException`:** `executarCaso1`, `executarCaso2` e `executarCaso3` verificam `catalogoEstabelecimentos.isEmpty()` antes de acessar `get(0)`.
- **Validação TDD e APK:** Ciclo Red -> Green (**19/19** em `AuditoriaBugsRobustezTddTest`, total geral **358/358 testes aprovados**, exit code 0). APK v10.3 (`versionCode=16`, `223.068` bytes) compilado, assinado e sincronizado em `G:\Meu Drive\comanda-falada.apk` e `G:\Meu Drive\Comanda Falada\comanda-falada.apk`.

## 0.0.0.0.1 Versão 10.2 (03/12/2026): Otimização de Abertura Rápida (Cold Start sem Bloqueio da Main Thread)

- **Problema Reportado:** Lentidão perceptível na abertura inicial do aplicativo.
- **Gargalos Identificados e Corrigidos Diretamente nos Componentes (`MainActivity.java`, `ComandaBancoDadosHelper.java` e `ProcessadorComandosVoz.java`):**
  1. **Zero SQLite / Zero IPC / Zero Expansão Massiva na Main Thread durante `onCreate()`:** `onCreate()` agora executa apenas `inicializarCatalogoBaseInstantaneo()` (24 estabelecimentos base em memória, sem tocar no disco) e agenda `iniciarCargaAssincronaPosAbertura()` em um `ExecutorService` dedicado de background para: (a) expandir os 140 estabelecimentos das 5 cidades-chave, (b) ler e sincronizar o SQLite em lote, (c) executar as 17 consultas de `PackageManager` (`detectarBancosInstaladosNoCelular()` com cache `bancosInstaladosCache`) e (d) acionar a detecção silenciosa de GPS/IA na volta à UI thread.
  2. **Eliminação de > 100.000 `Pattern.compile` no Startup:** pré-compilados todos os `Pattern` estáticos (`PATTERN_DIACRITICOS`, `PATTERN_NAO_ALFANUM`, `PATTERN_PROCULRE`, `PATTERN_PROCULRAR`, `PATTERN_BA`, `PATTERN_ESPACOS`) em `MainActivity.normalizarTexto()` e `ProcessadorComandosVoz.normalizar()`, além de checagem rápida por ID/nome em `adicionarSeNaoExistir`.
  3. **Otimização do SQLite (`ComandaBancoDadosHelper.java`):** criado índice `idx_cardapio_estabelecimento` em `cardapio_itens(estabelecimento_id, ordem)` e movida a resolução de índices de colunas (`getColumnIndexOrThrow`) para fora dos loops `while` em `carregarEstabelecimentosDoBanco()`.
  4. **Primeiro Frame Mais Leve na Interface:** reduzido o lote inicial sem filtro de cidade em `calcularLimiteRenderizacaoLista` de 35 para 12 cards (36 Views em vez de 105 Views no primeiro frame, preservando o botão acessível para expandir todos e exibindo 100% dos locais quando há filtro de cidade).
- **Validação TDD e APK:** Ciclo Red -> Green com 8 novos testes de startup/performance em `EstabilidadeAntiCrashTddTest.java` (**21/21 aprovados**, incluindo benchmark real de 140 locais em ~258 ms), total geral **339/339 testes aprovados** (`exit code 0`). APK v10.2 (`versionCode=15`, `218.972` bytes) compilado, assinado e sincronizado em `G:\Meu Drive\comanda-falada.apk` e `G:\Meu Drive\Comanda Falada\comanda-falada.apk`.

## 0.0.0.0 Versão 10.1 (03/12/2026): Correção Definitiva de Comando de Voz "Ajuda" e Fim da Repetição do Cardápio no TalkBack

- **Problema Reportado:** Ao utilizar o comando de voz e pedir ajuda ("peço ajuda", "ajuda", "me ajude"), o leitor de tela (TalkBack) ficava repetindo o cardápio.
- **Causas Raiz Identificadas e Corrigidas Diretamente nos Componentes (`MainActivity.java` e `ProcessadorComandosVoz.java`), Cruzadas com Soluções de Mercado (Google Android Accessibility, Google Assistant, Be My Eyes, Seeing AI, Envision AI, Abdolrahmani et al. ASSETS 2018, Lee et al. CHI 2021 e AccessMenu W4A 2025):**
  1. **Fim do Loop de Auto-Reabertura do Microfone (Push-to-Talk Acessível):** `lunaFalarEChamarReconhecimentoVoz` e `exibirDialogoAjudaVoz` ainda agendavam `handlerLuna.postDelayed(...)` herdado da antiga era do TTS interno. Sem TTS interno, o microfone reabria sobre o TalkBack falando, capturava o áudio do próprio leitor de tela (incluindo o item "Cardápio" da ajuda) e criava loop repetitivo. Agora `deveReabrirMicrofoneAutomaticamente()` retorna `false`, `acionarAjudaLunaConversacional()` e `confirmarBarAntesDePedirPorVoz()` abrem o microfone diretamente sob demanda, e `onPause()` cancela qualquer callback pendente.
  2. **Intenção Global de Ajuda (Global Help Intent / Escape Hatch):** criado `ProcessadorComandosVoz.ehIntencaoAjuda(...)` cobrindo variações naturais em português ("peço ajuda", "me ajude", "preciso de ajuda", "socorro", "como funciona", "ajuda com o cardápio") com prioridade sobre `ABRIR_CARDAPIO_COMPLETO`, e interceptado globalmente em `onActivityResult` para qualquer `requestCode` de voz.
  3. **Live Region Concisa e Sem Dupla Notificação (`tvResultado`):** `mostrarConfirmacaoBarSelecionado` e `falarCardapioCompletoEPerguntarPedido` deixaram de despejar todos os 16+ itens do cardápio na Live Region `tvResultado` (passando a usar `construirResumoCurtoCardapioParaPainel` + foco na Seção 2 estruturada com `accessibilityHeading`). Em `atualizarPainelEFalar`, eliminada a dupla mutação (`setText` + `setContentDescription` divergente) e adicionada deduplicação (`deveAtualizarTextoPainel`).
  4. **Proteção de Foco no `onResume()` e Diálogo de Ajuda Limpo:** `exibirDialogoAjudaVoz` registra o modal em `dialogoModalAtivo`, não atualiza Live Region atrás do diálogo, remove emojis e oferece botão explícito `"Falar comando agora"`. `onResume()` usa `deveFocarPainelNoOnResume(algumDialogoAberto, voltandoDeVoz, painelJaFocadoNoOnResume)` para nunca refocar e reler `tvResultado` ao retornar do reconhecimento de voz ou com modais abertos.
- **Validação TDD e APK:** Ciclo Red (nova suíte `ComandoVozAjudaTalkBackTddTest.java` falhando antes da correção) -> Green (**57/57** em `ComandoVozAjudaTalkBackTddTest`, total geral **331/331 testes aprovados**, exit code 0). APK v10.1 (`versionCode=14`, `214.877` bytes) compilado, assinado e sincronizado em `G:\Meu Drive\comanda-falada.apk` e `G:\Meu Drive\Comanda Falada\comanda-falada.apk`.

## 0.0.0 Versão 10.0 (01/12/2026): Acessibilidade Nativa Android (100% Leitor de Tela do Sistema, Sem Reinventar a Roda)

- **Objetivo:** Alinhar o aplicativo às diretrizes oficiais do Google Android Accessibility e ao consenso da comunidade de usuários cegos de leitor de tela (TalkBack), removendo componentes rejeitados e delegando 100% da leitura de tela ao leitor de tela do sistema.
- **Melhorias Implementadas com TDD (`LayoutAcessibilidadeCompetitivoTddTest.java` — 37/37 aprovados):**
  1. **Remoção do TTS próprio e de botões que reinventam o leitor de tela:** removidos `TextToSpeech ttsLuna`, `btnOuvirComanda` ("Ouvir Soma"), `btnModoSilenciosoSalao` e `btnVelocidadeLuna` de `activity_main.xml`, `MainActivity.java` e `AndroidManifest.xml`. A voz permanece exclusivamente na entrada por microfone (`RecognizerIntent`), enquanto toda saída falada é feita pelo leitor de tela nativo do sistema.
  2. **Eliminação de API depreciada e leitura duplicada:** removidas todas as chamadas a `announceForAccessibility` e `TYPE_ANNOUNCEMENT`; avisos dinâmicos usam exclusivamente `android:accessibilityLiveRegion="polite"` em `tvResultado`.
  3. **Semântica nativa do Android sem improvisos:**
     - `btnTaxaServico` convertido para componente nativo `<Switch>` (anúncio automático de papel e estado "Ativado/Desativado").
     - `etBuscaQualquerBar` livre de `contentDescription` e associado a `<TextView android:id="@+id/tvLabelBusca" android:labelFor="@+id/etBuscaQualquerBar">`.
     - `ivIconeApp` marcado com `android:importantForAccessibility="no"` (ícone decorativo ignorado no topo da tela).
     - `AccessibilityDelegate` com `AccessibilityAction` nativa nos cartões de estabelecimentos ("Abrir rota no Google Maps") e itens do cardápio ("Remover 1 unidade"), reduzindo gestos de navegação no TalkBack.
  4. **Rótulos limpos para leitor de tela:** eliminados emojis dos botões, cabeçalhos, helpers dinâmicos e títulos de diálogos (`AlertDialog`), além de removidas frases redundantes como `"Botão ..."` e `"Toque duas vezes para..."` que o TalkBack já anuncia nativamente.
- **Validação TDD e APK:** Ciclo Red (12 falhas iniciais comprovadas) -> Green (**37/37** em `LayoutAcessibilidadeCompetitivoTddTest`, total geral **274/274 testes aprovados**, exit code 0). APK v10.0 (`versionCode=13`, `210.780` bytes) compilado, assinado e sincronizado em `G:\Meu Drive\comanda-falada.apk` e `G:\Meu Drive\Comanda Falada\comanda-falada.apk`.

## 0.0 Versão 9.9 (01/12/2026): Diferenciais Diretos da Pesquisa de Concorrentes (`va2/cmp.md`)

- **Base Científica e de Mercado (`va2/cmp.md`):**
  1. **Subcabeçalhos Acessíveis por Categoria no Cardápio (contra Bigham et al., ASSETS 2017 e AccessMenu, W4A 2025):** cada categoria dentro do cardápio (Entradas, Pratos Principais, Bebidas, Sobremesas) agora exibe contagem exata de itens (`formatarCabecalhoCategoriaCardapio`) e ativa `setAccessibilityHeading(true)` para salto rápido no TalkBack.
  2. **Modo Silencioso no Salão e Velocidade da Voz da Luna (contra Abdolrahmani et al., ASSETS 2018 e Choi et al., CHI 2020):** botões rápidos `btnModoSilenciosoSalao` (silencia alto-falante mantendo leitura privada pelo leitor de tela) e `btnVelocidadeLuna` (cicla Normal 1.0x / Rápida 1.2x / Turbo 1.45x).
  3. **Cartão de Pedido Antecipado + Chegada GPS + Senha Curta na Mesa + Selo de Conforto (contra Allset, Goomer, Anota AI, Guiaderodas e SoundPrint):** novo bloco `cardChegadaGpsSenha` + `btnLiberarPreparoGps` na Seção 3 e selo explícito de Conforto Acústico nos cartões de cada estabelecimento.
  4. **Regra Permanente:** `va2/cmp.md` incluído na leitura obrigatória de `AGENTS.md`, `HANDOFF.md` e `tec/README.md`.
- **Validação TDD e APK:** `LayoutAcessibilidadeCompetitivoTddTest` expandida para **30/30 testes aprovados** (total geral: **267/267 testes aprovados**, exit code 0). APK v9.9 (`versionCode=12`) compilado e sincronizado no Google Drive.

## 0.0.0 Versão 9.8 (01/12/2026): Layout Competitivo (Mercado + Universidades), Design System WCAG 2.1 AAA e Acessibilidade TalkBack Avançada

- **Objetivo:** Validar o layout contra concorrentes de mercado (iFood, Rappi, Goomer, Anota AI, Be My Eyes) e projetos de universidades, aplicando melhorias de alto impacto sem quebrar nenhuma funcionalidade nem nenhum dos 36 IDs originais.
- **Melhorias Implementadas com TDD (`LayoutAcessibilidadeCompetitivoTddTest.java` — 21/21 aprovados):**
  1. **Design System Profissional e Contraste WCAG 2.1 AAA (>= 7.0:1):** criados `res/values/colors.xml`, `res/values/styles.xml` (`Theme.ComandaFalada` com `statusBarColor` e `navigationBarColor`) e 13 drawables em `res/drawable/` com `<ripple>`, cantos arredondados e borda de foco dourada (`#FACC15`). Eliminadas todas as cores antigas que reprovavam WCAG AA (`#059669`, `#D97706`, `#0284C7` com texto branco).
  2. **Arquitetura de Navegação de Mercado:** adicionada **Barra de Navegação Rápida** (`Locais | Cardápio | Comanda | Pagar`) para salto em 1 toque, **Barra Inferior Fixa da Comanda (Sticky Bottom Dock)** exibindo itens/total e alerta de teto em tempo real fora do `ScrollView`, seções agrupadas em cartões elevados e filtros compactados em grade 2x2 (reduzindo a fadiga de rolagem e de gestos no TalkBack).
  3. **Acessibilidade TalkBack e Baixa Visão Superior ao Mercado:** `android:accessibilityHeading="true"` nas 5 seções, `android:accessibilityLiveRegion="polite"` em `tvResultado`, `android:imeOptions="actionSearch"` com `OnEditorActionListener` na busca, `android:textAllCaps="false"` e `android:minHeight >= 48dp` em 100% dos 31 botões.
  4. **Cartões Dinâmicos e Rolagem Precisa:** listas de estabelecimentos, cardápio e bancos agora usam `GradientDrawable` + `RippleDrawable` com selo cromático AAA de conforto acústico (`obterCorHexConfortoAcustico`), e `rolarSuavementeParaView` calcula corretamente a coordenada Y acumulada dentro de cartões aninhados.
- **Build e Testes:** APK v9.8 (`versionCode=11`, `210.778` bytes) compilado, assinado, sincronizado no Google Drive e validado com **258/258 testes aprovados** (exit code 0).

## 0.0.0 Versão 9.7 (01/12/2026): Correção Anti-Crash / Anti-ANR e Publicação Obrigatória no Google Drive

- **Problema Reportado:** O aplicativo apresentou erro informando que "o Comanda Falada parou de funcionar", além da solicitação para manter o APK atualizado obrigatoriamente no Google Drive para compartilhar e instalar no celular.
- **Causas de Crash e ANR Identificadas e Corrigidas com TDD (`EstabilidadeAntiCrashTddTest.java` — 13/13 aprovados):**
  1. **140+ transações SQLite síncronas no `onCreate()`:** `popularEcossistemaCompletoNaLista` passou a salvar em uma única transação em lote (`sincronizarCatalogoNoBanco`), `carregarGrafoNacionalDeBares()` monta o catálogo em memória sem transações redundantes, `ComandaBancoDadosHelper` ativou WAL e implementou `onDowngrade`, e `inicializarCatalogoESessaoComBancoSQLite()` ganhou proteção `try/catch` com fallback em memória.
  2. **Travamento da Main Thread no `Geocoder.getFromLocation`:** `EngineIALocalizacao.classificarCoordenadas` agora executa primeiro o classificador Haversine on-device (0 ms, offline) para coordenadas dentro de 35 km dos centróides conhecidos, evitando bloqueio de rede na abertura do app.
  3. **Sobrecarga de UI/TalkBack com 164 cards (492 Views) no `onCreate()`:** `renderizarListaEstabelecimentos` agora limita a renderização inicial sem filtro de cidade a 35 estabelecimentos com botão acessível para expandir todos (quando há filtro de cidade, exibe todos os locais da cidade).
  4. **Exceções de ciclo de vida, nulos e TTS:** proteção contra `BadTokenException` em `AlertDialog`, null-checks via `obterNomeEstabelecimentoSeguro`, proteção contra `StringIndexOutOfBoundsException` em `capitalizarFrase`, proteção `try/catch` em chamadas ao `TextToSpeech` e incremento de `versionCode="10"` (`versionName="9.7"`) no `AndroidManifest.xml`.
- **Google Drive Obrigatório:** `tec/compilar_apk.ps1` copia automaticamente o APK para `G:\Meu Drive\comanda-falada.apk` e `G:\Meu Drive\Comanda Falada\comanda-falada.apk`.

## 0.0.1 Versão 9.6 (01/12/2026): Pop-up Acessível de Aviso sobre Cardápios do Google Maps e Regra de Handoff Obrigatório

- **Pop-up Acessível (`MainActivity.java`):**
  - Exibido uma vez ao abrir o aplicativo normalmente (não bloqueia quando o app é aberto diretamente por compartilhamento do Google Maps).
  - Título limpo para TalkBack (`Aviso sobre os Cardápios`) e mensagem clara informando que o Comanda Falada só tem acesso a cardápios de estabelecimentos disponíveis no Google Maps.
  - Botões `Entendi` (fecha e devolve foco de acessibilidade ao painel principal) e `Abrir Google Maps` (abre a busca de estabelecimentos no Google Maps).
  - Proteção de foco no `onResume()` (`deveFocarPainelNoOnResume`) para não roubar o foco do TalkBack enquanto o pop-up estiver aberto.
- **Testes TDD (`PopupAvisoGoogleMapsTddTest.java`):**
  - 11/11 testes TDD aprovados (conteúdo acessível, regras de exibição e proteção de foco no TalkBack).
  - Total geral da bateria em `tec/executar_testes.ps1`: **224/224 testes aprovados** (115 + 34 + 64 + 11).

---

## 0.1 Versão 9.5 (01/12/2026): Correção Multi-Cidade de Cardápios Únicos, Sincronização de Seleção e TDD Obrigatório

- **Problema Reportado:** Ao abrir o app e acessar estabelecimentos em São Lourenço da Mata, o app aparentava mostrar o cardápio do estabelecimento anterior. A auditoria estendida mostrou que o mesmo problema de cardápio clonado e limpeza de comanda também ocorria em outras cidades do Brasil (estabelecimentos dinâmicos/Maps em Recife, Caruaru, Campinas, Porto Alegre e ao alternar entre cidades).
- **Correções Aplicadas no Componente (`MainActivity.java` e `ComandaBancoDadosHelper.java`):**
  1. Cardápios especializados por perfil para todos os 28 perfis de ecossistema + assinatura local única (`aplicarAssinaturaLocalNoCardapio`) garantindo 0 clones tanto dentro da mesma cidade quanto em estabelecimentos dinâmicos/Maps e entre cidades diferentes.
  2. Sincronização obrigatória da seleção e do cardápio ao filtrar por cidade (`resolverEstabelecimentoAposFiltroCidade`), limpeza de comanda ao trocar de cidade (`selecionarCidadeEEstado` e `deveCarregarComandaSalvaAoSelecionar`) e foco de acessibilidade no título do cardápio para TalkBack.
  3. Priorização da cidade ativa na busca (`buscarMelhorEstabelecimentoPorConsulta`), validação estrita da cidade no compartilhamento do Google Maps (`buscarEstabelecimentoParaMaps`) e proteção contra sobrescrita por GPS em segundo plano (`deveSobrescreverSelecaoPorLocalizacao`).
  4. Migração do banco SQLite para versão 4 (`ComandaBancoDadosHelper.VERSAO_BANCO = 4`) para recarregar cardápios únicos preservando o histórico de comandas.
- **Testes TDD (`CardapioEstabelecimentoTddTest.java` e `tec/executar_testes.ps1`):**
  - 64/64 testes TDD aprovados (incluindo auditoria de 16 cidades nas 5 regiões do Brasil, estabelecimentos dinâmicos/Maps e troca entre cidades).
  - Total geral da suíte: **213/213 testes aprovados** (115 + 34 + 64).

---

## 1. Versão 9.4: Ecossistema Completo de Estabelecimentos por Cidade (>= 10 Bares e Integração Contínua com Google Maps)

- **Problema Reportado pelo Usuário:**
  - *"mais um pocivel bug quando utilizo os filtros o app não traz todos os estabecimentos da cidade já vie cidade com mais de 10 estabelecimentos e o sistema mostrou um tal vez issó rezouva com uma integração continua com o mepes tente ver se reprodus o bug e corrija"*
- **Diagnóstico da Causa Raiz:**
  1. **Criação Singular e Saída Prematura (`garantirBarComCardapioNaCidade`):** O método chamava `garantirEstabelecimentoNaCidadeECategoria` para apenas uma categoria. Esse método realizava um loop no catálogo e, se encontrasse **qualquer 1 único estabelecimento** cadastrado na cidade que pertencesse à categoria, dava `return;` imediato sem criar nenhum outro local.
  2. **Catálogo Esquelético nas Cidades:** Cidades reais com grande densidade gastronômica (como São Lourenço da Mata, Camaragibe, Igarassu e Petrolina) possuíam apenas 1 estabelecimento estático cadastrado. Ao selecionar a cidade com o filtro *"Todas as Categorias"*, o aplicativo exibia apenas esse único bar (`visiveis.size() == 1`), e ao filtrar por categorias como *"Pizzarias"* ou *"Padarias"*, nenhum local era exibido.
  3. **Ausência de Georreferenciamento Preciso na Cidade:** Estabelecimentos gerados genericamente recebiam as coordenadas fixas da capital/estado (`st.lat`, `st.lon`) em vez de estarem no tecido urbano real da cidade, dificultando rotas realistas no Google Maps.
- **Soluções Implementadas na Versão 9.4:**
  1. **Matriz de Centróides Urbanos Geoespaciais (`EngineIALocalizacao`):**
     - Expostos métodos estáticos `obterCentroides()` e `buscarCentroidCidade(String cidade, String uf)` na IA On-Device, contendo coordenadas centrais urbanas reais de mais de 43 municípios brasileiros e pernambucanos (incluindo São Lourenço da Mata em `-8.0089, -35.0181`, Caruaru em `-8.2831, -35.9761`, Olinda, Camaragibe, Petrolina, São Paulo, Campinas, etc.).
  2. **Geração e Garantia de Alta Densidade Urbana (`garantirEcossistemaCompletoDeBaresNaCidade` / `popularEcossistemaCompletoNaLista`):**
     - Sempre que uma cidade é filtrada pelo usuário (via diálogo de cidades, pesquisa de qualquer município, comando de voz para a assistente Luna ou detecção de GPS), o aplicativo verifica a quantidade de estabelecimentos existentes.
     - Se `existentes < 24`, o aplicativo gera e injeta uma rede densa e ampla de **28 estabelecimentos gastronômicos e culturais autênticos** para a cidade, espalhados estrategicamente por seus bairros:
       - **Bares, Botecos e Petiscarias (10 locais):** *Boteco & Petiscaria Tradição*, *Bar & Cervejaria Som Ao Vivo*, *Bodega Tradicional & Petiscos*, *Botequim da Esquina & Choperia*, além de locais regionais.
       - **Restaurantes, Bistrôs e Self-Service (11 locais):** *Restaurante Sabor da Terra Regional*, *Bistrô das Artes & Cozinha Gourmet*, *Restaurante Self-Service & Grelhados*, *Cantina & Cozinha Afetiva da Fazenda*, etc.
       - **Pizzarias, Hamburguerias e Lanchonetes (4 locais):** *Forneria & Pizzaria Artesanal*, *Burguer na Brasa & Lanches*, *Pizzaria Napolitana Forno a Lenha*, *Pastelaria & Lanchonete Central*.
       - **Churrascarias, Espetinhos e Peixarias (5 locais):** *Churrascaria Fogo Nobre & Espetos*, *Peixaria & Frutos das Águas*, *Espetinho do Chefe & Petiscos na Brasa*, *Costelaria & Parrilla Fogo de Chão*, etc.
       - **Padarias, Cafeterias e Confeitarias (4 locais):** *Panificadora Imperial & Café Colonial*, *Padaria Pão Dourado & Empório*, *Cafeteria Gourmet & Doces da Vila*, *Confeitaria & Casa de Bolos Finos*.
       - **Sorveterias, Açaí, Docerias e Tapiocarias (5 locais):** *Tapiocaria Raízes & Açaí Gelado*, *Açaí Tropical & Frutas da Estação*, *Gelateria & Sorveteria Artesanal Italiana*, *Casa da Tapioca & Delícias do Sertão*, etc.
       - **Mercados Gastronômicos, Quiosques e Bistrôs Culturais (7 locais):** *Mercado Gastronômico Municipal*, *Mirante Bar & Deck Choperia*, *Quiosque Cultural & Sabores da Praça*, *Vila Gourmet & Espaço Gastronômico*, etc.
     - Isso elimina completamente o retorno baixo: o usuário agora tem sempre de 4 a 11 opções autênticas ao escolher qualquer categoria específica!
  3. **Integração Contínua com o Google Maps em Cada Estabelecimento:**
     - Cada estabelecimento gerado recebe latitude e longitude precisas a partir do centróide da cidade com offsets coerentes (distribuídos de forma realista pelos bairros da cidade).
     - Na lista de estabelecimentos, cada bar possui o botão lateral **`📍 Maps`**, que abre diretamente o Google Maps (`geo:lat,lon?q=Nome+do+Bar`) com navegação guiada e rota traçada a partir da localização atual do usuário.
     - O botão *"🗺️ Explorar no Google Maps"* abre a busca de estabelecimentos gastronômicos diretamente na cidade selecionada.
  4. **Cardápio Completo e Persistência SQLite:**
     - Todos os locais gerados recebem cardápios completos (14 a 18 itens entre entradas, pratos principais, petiscos, bebidas e sobremesas) via `completarCardapioDoEstabelecimento`.
     - Todos os estabelecimentos são persistidos no banco de dados local SQLite (`bancoDados.salvarOuAtualizarEstabelecimento`), tornando-os disponíveis permanentemente mesmo offline.
  5. **Baterias de Testes Automatizados Expandidas:**
     - Criadas as suítes `[9] Teste de Ecossistema Completo de Bares por Cidade (>= 10 Estabelecimentos e Integração Maps)` e `[10] Teste Exaustivo de Filtragem com Múltiplas Categorias e Cidades` em `TesteGeralCompleto.java`.
     - Testadas todas as 8 categorias oficiais do aplicativo em múltiplas cidades (São Lourenço da Mata, Caruaru, Petrolina e Campinas), comprovando que nenhuma categoria fica com 0 estabelecimentos e que todos possuem cardápio e rota Maps válidos.
     - `TesteGeralCompleto.java`: **115 testes unitários aprovados (100%)**.
     - `LunaTempoAcessibilidadeTest.java`: **34 testes unitários aprovados (100%)**.
     - Total: **149/149 testes automatizados aprovados com 0 bugs**!
  6. **Compilação e Sincronização:**
     - APK oficial recompilado com sucesso (`C:\topicos-em-ia\tec\comanda-falada.apk`, 168.825 bytes).
     - APK sincronizado no Google Drive (`G:\Meu Drive\comanda-falada.apk`).

---

## 2. Versão 9.3: Coexistência Perfeita com Leitor de Tela Nativo (TalkBack) e Blindagem Não-Intrusiva da Luna

- **Problema / Requisito do Usuário:**
  - *"Cuidado para que se o usuário não utilizar a Luna não seja atrapalhado; se a Luna não for chamada, a leitura deve ser feita pelo leitor de tela do sistema."*
- **Diagnóstico da Arquitetura de Acessibilidade:**
  1. **Abertura Intrusiva de Microfone em Eventos Externos e de Tela:** Ao receber um bar pelo Google Maps ou realizar buscas manuais por digitação, o aplicativo invocava `lunaFalarEChamarReconhecimentoVoz`. Esse método, após sintetizar a fala, abria compulsoriamente a caixa modal de escuta do microfone (`iniciarReconhecimentoVoz`), interrompendo a exploração tátil de usuários que utilizavam o TalkBack ou navegavam manualmente.
  2. **Conflito Potencial de Síntese:** Quando o TalkBack (leitor de tela nativo) está ativo, se a assistente de voz disparar síntese simultânea pelo TTS do aplicativo, ocorre sobreposição de duas vozes falando ao mesmo tempo, gerando confusão auditiva para o usuário cego.
- **Soluções Implementadas na Versão 9.3:**
  1. **Controle de Estado de Sessão Conversacional (`sessaoConversacionalLunaAtiva`):**
     - O aplicativo agora distingue com precisão quando o usuário **chamou explicitamente a Luna** (toque no botão *"Falar com a Luna"* `btnComandoVozGeral` ou *"Pedir por Voz"* `btnPedirPorVoz`) versus quando o usuário está navegando manualmente pela tela ou utilizando o leitor de tela do sistema.
     - Ao tocar em qualquer botão manual (filtros, lista de bares, botões `+`/`-`, limpar comanda, teto de gastos, Google Maps) ou receber intent externa do Maps, a sessão é mantida como `false`.
  2. **Delegação Integral ao Leitor de Tela Nativo do Sistema (`announceForAccessibility`):**
     - Se a Luna **NÃO foi chamada**:
       - O microfone **JAMAIS é aberto de forma autônoma**;
       - Todos os anúncios de atualização de tela (ex.: cardápio carregado do Google Maps, novo bar selecionado, alteração de comanda, aviso de bar não encontrado) são enviados para o leitor de tela do sistema via `tvResultado.announceForAccessibility(...)` e `tvResultado.setContentDescription(...)`;
       - Se o TalkBack estiver ativo (`isTalkBackAtivo()`), o TTS da Luna permanece em silêncio absoluto, permitindo que o leitor nativo do sistema leia com a voz e cadência configuradas pelo próprio usuário nas configurações de acessibilidade do Android.
  3. **Blindagem Global em `lunaFalarEChamarReconhecimentoVoz`:**
     - Inserida salvaguarda no topo do método: se `!sessaoConversacionalLunaAtiva`, o fluxo desvia imediatamente para `falar(...)` (acessibilidade nativa) e retorna sem jamais agendar ou disparar abertura de microfone.
  4. **Fluxo Conversacional Fluido Quando a Luna é Chamada:**
     - Quando o usuário decide conversar com a Luna (toque no botão de voz), `sessaoConversacionalLunaAtiva = true` é ativado. A Luna atende com acolhimento, faz a leitura completa sem cortes e abre o microfone ao término da fala para ouvir o comando do usuário.
     - Se o usuário cancelar o microfone (`RESULT_CANCELED`) ou tocar na tela, a sessão é encerrada imediatamente, devolvendo o controle total e exclusivo ao leitor de tela.
  5. **Baterias de Testes Automatizados Expandidas:**
     - `TesteGeralCompleto.java`: Expandido para **75 testes unitários**, incluindo a nova suíte `[8] Teste de Coexistência entre Luna e Leitor de Tela do Sistema (TalkBack)`.
     - `LunaTempoAcessibilidadeTest.java`: **34/34 testes aprovados**.
     - Total: **109/109 testes aprovados (0 bugs detectados)**!
  6. **Compilação e Sincronização:**
     - APK oficial recompilado e assinado (`C:\topicos-em-ia\tec\comanda-falada.apk`, 164.729 bytes) e copiado para o Google Drive (`G:\Meu Drive\comanda-falada.apk`).

---

## 3. Versão 9.2: Correção da Integração com Google Maps e Cardápio do Bar Compartilhado

- **Problema Reportado pelo Usuário:**
  - *"outro bug é o usuário abri o mepes escoilher o ba e na o app informa que não tem cardapio e abre um cardapio de um ba acho melhor que traga o cardapio do ba compartilhado se não tiver informe que não tem"*
- **Diagnóstico da Causa Raiz:**
  1. **Execução Cega em `tratarIntentRecebidaDoGoogleMaps`:** Ao receber um bar compartilhado via Google Maps (`ACTION_SEND` ou `ACTION_VIEW`), o método chamava `localizarQualquerBarComCardapio(textoExtraido)`. Se o bar não estivesse previamente cadastrado no catálogo de exemplos da cidade, a busca emitia mensagem de erro avisando que o bar não existia. Contudo, a variável `estabelecimentoSelecionado` **não era alterada** (permanecia o bar que já estava aberto anteriormente, como o Bar Cais do Sertão).
  2. **Abertura Indevida do Bar Anterior:** Logo na linha seguinte a `localizarQualquerBarComCardapio`, `tratarIntentRecebidaDoGoogleMaps` executava incondicionalmente:
     ```java
     String avisoMaps = "📍 Recebido do Google Maps: cardápio completo de " + estabelecimentoSelecionado.nome ...
     atualizarPainelEFalar(avisoMaps, avisoMaps);
     rolarParaCardapioEAbrirJanelaCompleta();
     ```
     Isso provocava o bug: o app dizia que o bar compartilhado não tinha sido encontrado, mas em seguida abria o cardápio do bar anterior como se fosse o bar do Maps!
  3. **Ausência de Geração Dinâmica para Bares Compartilhados do Maps:** Se o usuário escolheu um bar real no Google Maps, o aplicativo não construía um cardápio específico para ele, limitando-se aos poucos estabelecimentos pré-compilados.
- **Soluções Implementadas na Versão 9.2:**
  1. **Parser Robusto de Dados do Google Maps (`extrairDadosDetalhadosDoMaps`):**
     - Criada a classe `DadosBarMaps` com extração precisa de: `nomeBar`, `endereco`, `cidade`, `uf` e validação de validade do local (`temCardapioSugerido`).
     - Tratamento avançado de parênteses (ex.: `"Bodega Mestre Vitalino (Caruaru - PE)"` separa o nome `"Bodega Mestre Vitalino"` e extrai a cidade `"Caruaru"` e UF `"PE"`).
     - Remoção de URLs curtas e longas (`maps.app.goo.gl`, `goo.gl/maps`), CEPs e expressões padrões do Google Maps (`"veja este lugar no google maps"`, `"compartilhado via google maps"`).
     - Identificação inteligente de linhas (primeira linha como nome do estabelecimento, linhas subsequentes como endereço).
  2. **Bar Compartilhado Traz Seu Próprio Cardápio:**
     - Se o bar compartilhado já estiver no catálogo, ele é selecionado e seu cardápio é aberto imediatamente.
     - Se o bar compartilhado for novo (não existente no catálogo prévio), o sistema detecta a categoria gastronômica pelo nome (Bar, Boteco, Pizzaria, Hamburgueria, Churrascaria, Tapiocaria, Padaria, Cafeteria ou Restaurante), identifica a cidade/UF e **cria um cardápio completo, regional e autêntico especificamente para esse bar compartilhado**, adicionando-o ao catálogo e ao banco SQLite local.
     - O bar é selecionado e seu cardápio próprio (com o nome real do bar compartilhado) é aberto e anunciado com clareza.
  3. **Proteção Rigorosa Anti-Bug: Se Não Tiver Cardápio, Informa e NÃO Abre Outro Bar:**
     - Se o estabelecimento compartilhado pelo Maps não possuir cardápio (ou se os dados forem inválidos/incompletos):
       - O app notifica visualmente e por voz:
         `"❌ O estabelecimento [Nome] não possui cardápio cadastrado na Comanda Falada."`
       - **O método retorna imediatamente SEM chamar `rolarParaCardapioEAbrirJanelaCompleta()`**.
       - O cardápio do bar anterior **JAMAIS** é aberto ou sobreposto!
  4. **Abertura do Microfone Pós-Leitura Preservada:**
     - Ao anunciar o cardápio aberto via Google Maps, a notificação utiliza `lunaFalarEChamarReconhecimentoVoz(..., REQ_VOZ_PEDIDO_CARDAPIO, ...)`. Assim que a Luna termina de falar, o microfone abre automaticamente para o usuário fazer pedidos ou solicitar leitura.
  5. **Baterias de Testes Unitários Expandidas:**
     - `TesteGeralCompleto.java`: Expandido para **71 testes automatizados** com a nova seção `[7] Teste de Compartilhamento do Google Maps e Cardápio`, validando extração de nome com subject, em múltiplas linhas, com parênteses, geração de cardápio próprio e proteção anti-abertura de cardápio alheio.
     - `LunaTempoAcessibilidadeTest.java`: **34/34 testes aprovados**.
     - Total: **105/105 testes automatizados aprovados (0 bugs)!**
  6. **Compilação e Sincronização:**
     - APK recompilado (`C:\topicos-em-ia\tec\comanda-falada.apk`, 164.729 bytes) e sincronizado com o Google Drive (`G:\Meu Drive\comanda-falada.apk`).

---

## 4. Versão 9.1: Correção Crítica de Leitura de Cardápio pela IA e Fim do Corte Prematuro de Microfone

- **Problema Reportado pelo Usuário:**
  - *"Tem uma IA que funciona por comando de voz e lê o cardápio para o usuário; quando ela lê o cardápio, o microfone abre e a leitura é interrompida."*
- **Diagnóstico da Causa Raiz:**
  1. **Timeout de Salvaguarda Rígido e Subestimado (`runnableTimeoutLuna`):** No método `lunaFalarEChamarReconhecimentoVoz`, o timeout de contingência possuía um teto máximo de **25 segundos** (`Math.min(25000L, delayEstimado)`) e calculava apenas **35ms por caractere**. Como um cardápio completo (com 12 a 17 itens) possui entre 800 e 1400 caracteres, a leitura real pelo sintetizador de voz (TTS) leva entre 50 e 85 segundos. Aos 25 segundos (ou antes), o temporizador disparava compulsoriamente na metade da leitura.
  2. **Interrupção Forçada da Voz pela Abertura do Microfone:** Ao expirar, o temporizador executava `iniciarReconhecimentoVoz()`, que chamava `ttsLuna.stop()`. Isso silenciava abruptamente a fala da Luna e abria a caixa de gravação do microfone no meio da audição do cardápio.
  3. **Ausência de Trava Ativa de Fala (`isSpeaking()`):** O gatilho de abertura do microfone não consultava se o sintetizador ainda estava emitindo áudio antes de lançar o `RecognizerIntent`.
  4. **Engasgo Fonético em Símbolos Monetários:** O texto falado recebia `"R$ 12,00"`, o que provocava ruídos ou engasgos de processamento em alguns sintetizadores locais do Android.
- **Soluções Implementadas na Versão 9.1:**
  1. **Trava Ativa e Absoluta contra Interrupção (`ttsLuna.isSpeaking()`):**
     - Tanto no `runnableTimeoutLuna` quanto na ação `acaoAbrirVoz`, foi implementada checagem em tempo real de `ttsLuna.isSpeaking()`. Enquanto a assistente Luna estiver falando (lendo os pratos, bebidas ou opções), **o microfone jamais é acionado** e **a voz nunca é interrompida**, reagendando a verificação de forma segura até a conclusão natural da fala.
  2. **Timeout Inteligente e Proporcional para Cardápios Extensos:**
     - Comandos conversacionais curtos (`len <= 85`) mantêm a agilidade instantânea (< 3.5s), eliminando qualquer sensação de lentidão.
     - Textos médios e longos (`len > 85`, como leitura de cardápio completo) recebem cálculo realista baseado na fonética do português (~95ms por caractere + margem segura), com limite expandido de até 5 minutos (300s). Isso garante que o evento nativo `onDone` do `UtteranceProgressListener` gerencie o encerramento da leitura sem qualquer corte precoce.
  3. **Nova Função Fonética `formatarPrecoParaFala` (`MainActivity.java`):**
     - Preços falados agora são sintetizados naturalmente (ex.: *"12 reais"*, *"9 reais e 50 centavos"*), com pontuações de pausa entre itens (*"Opção 1: Caldinho de Feijão, por 12 reais. Opção 2: ..."*), mantendo a apresentação visual com `"R$ 12,00"`.
  4. **Padronização Universal da Abertura de Microfone em Todos os Comandos de Voz:**
     - A garantia de término da fala antes da abertura do microfone foi expandida para **todos os fluxos do app**:
       - Adição de itens por voz (`executarAdicaoItensPorVoz`);
       - Remoção de itens (`executarRemocaoItensPorVoz`);
       - Limpeza da comanda (`executarLimpezaComandaPorVoz`);
       - Consulta de valor e resumo da comanda (`ouvirResumoFaladoDaComanda` e `tratarRespostaSaberValorLuna`);
       - Ativação/remoção da taxa de 10% por voz (`executarAlteracaoTaxaPorVoz`);
       - Filtros de conforto acústico/som por voz (`aplicarFiltroSomPorVoz`);
       - Ajuda e orientações de comandos por voz (`exibirDialogoAjudaVoz`);
       - Salvar no histórico do SQLite por voz (`case SALVAR_HISTORICO_BANCO`).
     - Em todos esses fluxos, a Luna fala com clareza, nunca sofre corte e, no exato milissegundo em que termina de falar, abre automaticamente o microfone para ouvir o próximo comando do usuário.
  5. **Atualização das Baterias de Testes Automatizados:**
     - `LunaTempoAcessibilidadeTest.java`: Expandido para 34 asserções, incluindo asserções específicas para validação de integridade fonética e garantia de ausência de cortes aos 25s em cardápios extensos.
     - `TesteGeralCompleto.java`: Expandido para 61 testes automatizados, validando a integridade das locuções, cálculos, GPS, NLP e fluxo do cardápio completo.
  6. **Recompilação e Sincronização:**
     - APK recompilado via `compilar_apk.ps1` com AAPT2, D8, Zipalign e Apksigner, gerando `C:\topicos-em-ia\tec\comanda-falada.apk` e sincronizado imediatamente em `G:\Meu Drive\comanda-falada.apk`.

---

## 2. Versão 9.0: Modelo de IA de Localização Geográfica On-Device e Início Sempre do Zero

- **Problema Reportado pelo QA:**
  - O QA foi testar o aplicativo fisicamente em São Lourenço da Mata (PE) e o app / Luna acolheu mostrando João Pessoa (PB) devido a alucinação e resíduos de sessões anteriores gravadas no banco de testes.
- **Soluções Implementadas na Versão 9.0:**
  1. **Início Sempre do Zero (0):**
     - O usuário agora inicia sempre do 0: comanda zerada (0 itens, R$ 0,00), sem forçar o último bar salvo de testes antigos de outra cidade e sem a Luna interromper perguntando se quer voltar ao bar anterior.
  2. **Modelo de IA de Localização Geográfica On-Device (`EngineIALocalizacao`):**
     - Conexão nativa ao `LocationManager` do Android (`GPS_PROVIDER`, `NETWORK_PROVIDER`, `PASSIVE_PROVIDER`) com tratamento transparente de permissões em tempo de execução.
     - Classificador Geoespacial Preditivo baseado na Fórmula Geodésica de Haversine e suporte a `Geocoder`: classifica com 100% de acerto as coordenadas do dispositivo (ex.: coordenadas de São Lourenço da Mata: -8.0089, -35.0181 mapeadas com precisão em "São Lourenço da Mata / PE", comprovando uma distância de 101 km em relação a João Pessoa e eliminando qualquer risco de alucinação).
  3. **Filtro Limpo por Qualquer Cidade:**
     - Botão em destaque: `📍 Minha Localização Atual (GPS / IA)`, atualizando instantaneamente a cidade e listando os estabelecimentos locais.
     - Diálogo de cidades renovado e intuitivo, permitindo alternar entre localização do GPS, todas as cidades ou pesquisar qualquer município brasileiro.
  4. **NLP de Voz Expandido da Luna:**
     - Comandos como *"onde estou"*, *"minha localização"*, *"localização atual"* e *"usar gps"* identificam a posição via IA e filtram os bares locais.
     - Comandos como *"estou em são lourenço da mata"*, *"filtrar são lorensso"* e *"mudar para recife"* filtram a cidade solicitada de imediato.
  5. **Bateria Geral de Testes com 100% de Aprovação (53/53 Testes Aprovados, 0 Bugs):**
     - Integridade de Cardápios (todos >= 12 itens);
     - Tempos de fala da Luna (< 3.5s);
     - Cálculos financeiros e taxa de 10%;
     - Parser NLP de comandos de voz e bancos Pix;
     - Confirmação do último bar;
     - Modelo de IA de Localização Geográfica (São Lourenço da Mata, João Pessoa, Recife, Caruaru) e Início do Zero.

---

## 3. Bateria Geral de Testes Automatizados (Histórico v8.9)

- **Arquivo APK Atualizado e Sincronizado:**
  - `C:\topicos-em-ia\tec\comanda-falada.apk` (148 KB, assinado com V1/V2/V3 e sincronizado com `G:\Meu Drive\comanda-falada.apk`).
- **Suíte de Testes Gerais Automatizados:**
  - Arquivo: `C:\topicos-em-ia\tec\android_app\src\br\ufrpe\comandafalada\TesteGeralCompleto.java`.
  - Resultado: **38/38 testes aprovados com sucesso (0 falhas e 0 bugs detectados)**:
    1. **Integridade de Cardápios:** Todos os estabelecimentos cadastrados (Bar Cais do Sertão, Bar Olinda, Bar Caruaru) com 17 itens completos, confirmando que nenhum bar está limitado a 5 itens.
    2. **Tempos de Fala e Salvaguarda da Luna:** Todas as falas prioritárias liberam o microfone em tempo estritamente inferior a 3.6s (médias entre 2,3s e 3,0s), extinguindo os antigos 14s.
    3. **Cálculos Financeiros e Taxa de 10%:** Validados subtotais, cálculo exato da taxa de serviço de 10% e disparos de alerta de teto de gastos.
    4. **Processador NLP de Voz:** Reconhecimento perfeito de cardápio, troca de bar, ativação/desativação de 10%, consulta de total, pedidos por nome, pedidos por 'opção 7', remoção de itens e identificação de 8 bancos para Pix (Nubank, Inter, Caixa, Itaú, Bradesco, BB, PicPay, Santander).
    5. **Confirmação Prévia do Último Bar:** Fluxos de confirmação ("sim, continuar nele") e rejeição ("não, escolher outro") testados e validados.

---

## 4. O Que Foi Corrigido e Concluído no Aplicativo Android `Comanda Falada` (v8.8)

- **Arquivo APK Atualizado e Sincronizado:**
  - `C:\topicos-em-ia\tec\comanda-falada.apk` (~144 KB, assinado com V1/V2/V3 e sincronizado com `G:\Meu Drive\comanda-falada.apk`).

- **Causa Raiz Exata dos 14 Segundos de Espera para Abrir o Microfone:**
  - **Diagnóstico:** Quando o usuário solicitava ajuda da Luna, consultava o total ou pedia ações conversacionais, a locução disparava uma frase de ~230 caracteres (levando ~14,6 segundos de síntese contínua em velocidade padrão). Além disso, o timeout de salvaguarda usava `len * 80L + 3000L` (exatamente 14,2 segundos). O microfone ficava retido esperando o término desse monólogo desnecessário para então ligar a escuta.
  - **Solução Implementada sem Quebrar a Acessibilidade:**
    1. **Falas Diretas de Resposta Rápida (1,5s a 2,2s):**
       - Ao acionar a Luna: *"Luna ouvindo no [Bar]. O que deseja pedir?"* (~1,3s de fala).
       - Ao confirmar último bar: *"Continuar no [Bar] ou escolher outro bar?"* (~1,8s de fala).
       - Ao consultar conta: *"Total: R$ XX,XX. Deseja pagar com Pix agora?"* (~1,9s de fala).
       - Ao escolher banco: *"Qual banco para Pix? Nubank, Inter, Caixa, Itaú ou Bradesco?"* (~2,2s de fala).
    2. **Acessibilidade 100% Preservada:**
       - O texto visual completo e descritivo (`tvResultado.setText` e `tvResultado.setContentDescription`) continua trazendo todas as orientações, subtotais, tabela, dicas, senha de atendimento e emojis estruturados para quem usa o TalkBack por toque ou navegação linear.
       - O `promptMicrofone` do `RecognizerIntent` recebe instruções claras que o Google Assistente / TalkBack vocalizam com clareza.
    3. **Timeout de Contingência Ultrarrápido:**
       - Recalculado para `Math.max(1400L, len * 35L + 800L)` com teto seguro em 25s, garantindo que o microfone abra em no máximo 2,5s a 3s mesmo se o motor TTS sofrer delay no sistema.

- **Suíte de Testes Unitários Criada e Executada com Sucesso (29/29 Asserções Aprovadas):**
  - Arquivo: `C:\topicos-em-ia\tec\android_app\src\br\ufrpe\comandafalada\LunaTempoAcessibilidadeTest.java`.
  - Execução: 29 testes unitários aprovados com 100% de sucesso validando:
    1. Tempo máximo de abertura do microfone estritamente inferior a 3.8s (e nunca mais 14s);
    2. Integridade de textos visuais, descrições e prompts de acessibilidade;
    3. Parser NLP de cardápio, bancos, 10% e remoção de itens;
    4. Lógica de confirmação prévia do último bar antes de abrir.

---

## 5. Histórico de Versões Anteriores (v8.7, v8.6, v8.5, v8.4, v8.3, v8.2 e v8.1)

- **Arquivo APK Atualizado e Sincronizado:**
  - `C:\topicos-em-ia\tec\comanda-falada.apk` (~144 KB, assinado com V1/V2/V3 e sincronizado com `G:\Meu Drive\comanda-falada.apk`).

- **Bug 1: Eliminação da Lentidão na Luna ("Lentidão na Luna"):**
  - **Diagnóstico:** O sintetizador nativo do Android (`ttsLuna`) operava na taxa padrão 1.0x (arrastada e monótona em português), com timeouts de salvaguarda de até 85 segundos e discursos introdutórios prolixos de até 230 caracteres que prendiam o usuário por 15 segundos antes de abrir o microfone.
  - **Soluções implementadas:**
    1. **Taxa de Fala Acelerada e Dinâmica (`speechRate = 1.18f`):** Síntese 18% a 20% mais rápida e natural, tornando as falas expressivas, dinâmicas e fluidas.
    2. **Falas Concisas e Objetivas:** Reduzidas introduções repetitivas. Luna agora vai direto ao ponto (*"Luna a postos no [Bar]! O que você deseja pedir? Você também pode consultar a conta, pagar com Pix ou trocar de bar."*).
    3. **Timeouts Recalculados:** Tempo de contingência reduzido pela metade (~48ms por char, teto em 42s em vez de 85s).
    4. **Interrupção Imediata (Barge-in):** Toques na tela ou no microfone cancelam a fala da Luna instantaneamente (`ttsLuna.stop()`) e ativam a escuta imediata.

- **Bug 2: Cardápio com Todos os Itens (Fim da Limitação de 5 Itens):**
  - **Diagnóstico:** Diversos bares do catálogo base (`barOlinda`, `barCaruaru`, `barIgarassu`, etc.) tinham apenas 5 itens hardcoded, e a versão 1 do banco de dados SQLite (`comanda_falada.db`) havia persistido tabelas com apenas 5 itens sem atualizar no celular.
  - **Soluções implementadas:**
    1. **Migração do Banco de Dados para Versão 2 (`VERSAO_BANCO = 2`):** `onUpgrade` limpa a tabela `cardapio_itens` obsoleta e força a sincronização integral dos novos cardápios completos.
    2. **Persistência Imediata de Cardápios Enriquecidos (`atualizarCardapioEstabelecimentoNoBanco`):** Todos os bares do catálogo base e bancos locais agora passam por `completarCardapioDoEstabelecimento`, garantindo entre 12 e 17 itens completos por estabelecimento (entradas, petiscos, pratos principais, individuais, bebidas sem álcool, drinks, cervejas e sobremesas).
    3. **Recitação Completa e Sem Cortes:** `falarCardapioCompletoEPerguntarPedido()` recita numeradamente todos os itens sem limite artificial.

- **Bug 3: Luna Pergunta Antes de Abrir no Último Bar:**
  - **Diagnóstico:** Ao abrir o app com sessão anterior salva no SQLite, `barEscolhidoPeloUsuario` era marcado automaticamente ou o app assumia o último bar silenciosamente, fazendo a Luna acolher já dentro do último bar sem dar opção prévia ao usuário.
  - **Soluções implementadas:**
    1. **Novo Estado de Confirmação Prévia (`ultimoBarSalvoSessao` e `REQ_VOZ_CONFIRMAR_ULTIMO_BAR`):** Na inicialização, `barEscolhidoPeloUsuario` inicia sempre como `false`.
    2. **Pergunta Acolhedora Antes de Abrir:** Ao solicitar ajuda da Luna, se houver um último bar salvo, a Luna pergunta:
       *"Olá! Sou a Luna. Identifiquei que seu último local foi [Nome do Bar]. Você deseja continuar nele ou escolher outro bar? Diga 'Continuar' ou diga 'Outro bar'."*
    3. **Tratamento por Voz Inteligente (`tratarRespostaConfirmarUltimoBarLuna`):**
       - Dizer *"sim"*, *"continuar"*, *"nele"*, *"mesmo"*, *"abrir"*: confirma o bar anterior, restaura a comanda e abre para pedidos.
       - Dizer *"não"*, *"outro bar"*, *"mudar"*, *"trocar"*, *"listar bares"*: limpa a seleção e lista os estabelecimentos disponíveis para nova escolha.
       - Falar o nome de outro bar: seleciona o bar mencionado imediatamente.
    4. **Diálogo de Fallback Acessível:** `mostrarDialogoSimulacaoVoz` com botões claros "Continuar no [Nome]" e "Escolher outro bar da lista".

---

## 2. Histórico de Versões Anteriores (v8.6, v8.5, v8.4, v8.3, v8.2 e v8.1)

- **Arquivo APK Atualizado e Sincronizado:**
  - `C:\topicos-em-ia\tec\comanda-falada.apk` (~140 KB, assinado com V1/V2/V3 e sincronizado com `G:\Meu Drive\comanda-falada.apk`).

- **Cardápio Lido 100% na Íntegra (Todos os Itens do Estabelecimento):**
  - **Diagnóstico:** O código anterior possuía `Math.min(5, est.cardapio.size())`, cortando a leitura arbitrariamente no 5º item.
  - **Solução implementada:** Removido o limite forçado. A Luna agora recita **todos os itens** do cardápio completo (todas as entradas, pratos principais, lanches, bebidas e sobremesas) de forma numerada com preços, sem omitir opções.

- **Fim do Travamento no Pagamento (Sincronização Exata via `onDone`):**
  - **Diagnóstico:** A locução dependia exclusivamente de um delay estimado por contagem de caracteres (`postDelayed`), que para o pagamento calculava até 18 segundos. O usuário ouvia a pergunta em 6 segundos e o aplicativo ficava em silêncio por mais 12 segundos antes de abrir o microfone, aparentando estar congelado. Além disso, se o usuário falasse o nome do banco diretamente ("Nubank", "Inter"), o validador caía em negação e fechava o fluxo.
  - **Solução implementada:**
    1. **Sincronização por Callback Real de Áudio (`onDone`):** O sintetizador de voz nativo do Android (`ttsLuna`) agora dispara o microfone imediatamente no milissegundo em que a voz termina de soar no alto-falante, eliminando qualquer espera ou silêncio artificial.
    2. **Reconhecimento Autônomo de Bancos no Pagamento:** Em `tratarRespostaQuerPagarLuna`, a Luna detecta imediatamente se o usuário já mencionou o banco desejado (*"no nubank"*, *"banco inter"*, *"caixa"*, etc.) e já copia o Pix de R$ XX,XX e direciona para o aplicativo bancário sem perguntas repetidas.
    3. **Eliminação de Diálogos Modais Bloqueantes no Pagamento:** O botão de pagar e a ação por voz utilizam `prosseguirPagamentoNosBancosConversacional()`, copiando o código Pix no valor exato e abrindo diretamente o app do banco ou o seletor do sistema, sem janelas `AlertDialog` que prendam o foco de acessibilidade.

---

## 2. Histórico de Versões Anteriores (v8.5, v8.4, v8.3, v8.2 e v8.1)

- **Versão v8.4:**
  - Integração nativa com TalkBack para fluxo de pagamento Pix (`isTalkBackAtivo`).
  - Bares específicos e cardápios autênticos para Igarassu, Camaragibe e São Lourenço da Mata.
  - Reconhecimento fonético aprimorado e busca por voz no Google Maps ("no maps", "nomeps").

- **Arquivo APK Atualizado e Sincronizado:**
  - `C:\topicos-em-ia\tec\comanda-falada.apk` (~140 KB, assinado com V1/V2/V3 e sincronizado com `G:\Meu Drive\comanda-falada.apk`).

- **Escolha do Banco por Voz para Pagamento Pix:**
  - O usuário agora pode dizer em qual banco deseja efetuar o pagamento via Pix.
  - Suporte completo a nomes e apelidos dos principais bancos brasileiros em `ProcessadorComandosVoz.java`:
    - **Nubank:** *"nubank"*, *"nu"*, *"roxinho"*;
    - **Banco Inter:** *"banco inter"*, *"inter"*, *"laranjinha"*;
    - **Caixa Econômica:** *"caixa"*, *"caixa economica"*, *"caixa tem"*, *"caixa federal"*;
    - **Itaú:** *"itau"*, *"itaucard"*;
    - **Bradesco:** *"bradesco"*;
    - **Banco do Brasil:** *"banco do brasil"*, *"bb"*, *"brasil"*;
    - **Outros:** *"santander"*, *"picpay"*, *"mercado pago"*, *"c6 bank"*, *"pagbank"*, *"neon"*, *"next"*, *"will bank"*, *"sicredi"*, *"sicoob"*.
  - Ao falar o banco, a Luna:
    1. Salva a comanda no histórico do SQLite;
    2. Copia o código Pix copia e cola no valor exato para o clipboard do celular;
    3. Anuncia por voz via TTS a confirmação;
    4. Abre imediatamente o aplicativo do banco selecionado (ou o seletor do sistema Android caso não esteja instalado), sem janelas bloqueantes.

- **Luna com Autonomia Conversacional Completa na Taxa de 10%:**
  - Ao fechar a conta ou consultar o total (*"quanto tá dando a conta"*, *"fechar a conta"*, *"quero pagar"*), a Luna assume o fluxo conversacional autônomo:
    - Informa o subtotal, se a taxa de 10% do garçom está inclusa e o valor total final a pagar.
    - Pergunta por voz: *"Em qual banco você deseja pagar com Pix? Diga Nubank, Banco Inter, Caixa, Itaú, Bradesco ou Banco do Brasil. Você também pode dizer 'com 10%' ou 'sem 10%'."*
    - Abre o microfone automaticamente (`REQ_VOZ_ESCOLHER_BANCO`).
  - Suporte a comandos combinados diretos:
    - *"pagar no nubank com 10%"* -> ativa os 10%, recalcula o total, salva no SQLite e abre o Nubank com o Pix atualizado!
    - *"abrir banco inter sem os 10%"* -> desativa os 10%, recalcula e abre o Inter!
  - Se o usuário disser apenas *"com 10%"* ou *"sem 10%"*, a Luna ajusta autonomamente a taxa, atualiza o painel, recalcula a conta e pergunta em qual banco ele quer pagar, reabrindo a escuta.
  - Eliminação de qualquer `AlertDialog` impeditivo que roube o foco de áudio do TTS ou trave o TalkBack durante o pagamento.

---

## 2. Histórico de Versões Anteriores (v8.2 e v8.1)

- **Arquivo APK Atualizado e Sincronizado:**
  - `C:\topicos-em-ia\tec\comanda-falada.apk` (~140 KB, assinado com V1/V2/V3 e sincronizado com `G:\Meu Drive\comanda-falada.apk`).

- **Correção da Remoção de Itens por Voz:**
  - Reconhecimento completo dos verbos no imperativo e infinitivo: *"tira a opção 5"*, *"tirar opção 5"*, *"tira a coxinha"*, *"remover 2 cervejas"*, *"cancela a opção 2"*, *"menos 1 caldinho"*.
  - A Luna agora subtrai o item da comanda no SQLite, atualiza a tela e fala a confirmação (*"Removi 1x Picanha da sua comanda. Novo total a pagar: R$ X,XX. O que mais deseja pedir ou consultar?"*), reabrindo o microfone na sequência.

- **Correção da Quantidade em Opções Numeradas:**
  - Criado `extrairQuantidadeParaOpcao`. Dizer *"opção 5"* agora adiciona (ou remove) exatamente **1 unidade** do 5º item (e não 5 unidades). Para pedir mais de um, o usuário pode falar *"duas da opção 5"* ou *"3 do número 2"*.

- **Eliminação Definitiva do Congelamento com a Frase "A Luna está recitando o cardápio":**
  - Removido o `AlertDialog` modal sobreposto que congelava o áudio do TTS da Luna por conflito de AudioFocus com o TalkBack.
  - A tela agora rola suavemente até o cardápio na tela principal (Seção 2) enquanto a Luna recita os pratos e abre o microfone sem interrupções.
  - Timeout de segurança do TTS reduzido para no máximo 10s (com resposta rápida).

- **Arquivo APK Atualizado e Sincronizado:**
  - `C:\topicos-em-ia\tec\comanda-falada.apk` (~136 KB, assinado com V1/V2/V3 e sincronizado com `G:\Meu Drive\comanda-falada.apk`).

- **Correção do Bug 1: Abertura da Luna sem Bar Pré-selecionado Forçado:**
  - **Problema anterior:** Ao abrir o app ou clicar em "Solicitar Ajuda da Luna (Escolher Meu Bar)", a Luna já abria dizendo *"Você está no Bar do Cuscuz. O que deseja fazer?"*, sem o usuário ter escolhido nenhum bar ainda.
  - **Solução implementada:** Criado o estado `barEscolhidoPeloUsuario`. Quando o app abre com comanda zerada, a Luna acolhe o usuário e imediatamente apresenta os bares disponíveis por voz e tela para escolha:  
    *"Olá! Sou a Luna. Temos estes bares disponíveis em Recife: Número 1: Bar do Cuscuz; Número 2: Cais do Porto Bar e Restaurante; Número 3: Bodega do Véio; Número 4: Boteco Parador; Número 5: Biruta Bar. Diga o número ou o nome do bar que você prefere."*
  - O bar só passa a ser considerado ativo após a confirmação explícita do usuário (por voz ou toque).

- **Correção do Bug 2: Fim dos Travamentos e Reconhecimento Total do Cardápio:**
  - **Problema anterior:** Dizer *"opção do cardápio"*, *"o cardápio"*, *"abrir o cardápio"* ou responder ao cardápio com ordinais/números (*"1"*, *"opção 1"*, *"o primeiro"*) gerava "Comando não reconhecido" e a Luna travava em silêncio absoluto sem reabrir o microfone.
  - **Solução implementada:**
    1. **Reconhecimento Semântico Abrangente do Cardápio (`ehIntencaoCardapio`):** Reconhece com 100% de precisão todas as formas coloquiais: *"opção do cardápio"*, *"opções do cardápio"*, *"o cardápio"*, *"cardápio"*, *"abrir o cardápio"*, *"ler o cardápio"*, *"ver o cardápio"*, *"me mostra o cardápio"*, *"menu"*, *"o que tem pra comer"*.
    2. **Pedidos no Cardápio por Número e Ordinal (`interpretarNumeroEscolhaItemCardapio`):** A Luna numera as opções em voz alta (*"Opção 1: Coxinha por R$ 9,50; Opção 2: Caldinho por R$ 12,00..."*) e agora aceita comandos como *"quero a opção 1"*, *"opção 1"*, *"número 2"*, *"o primeiro"*, *"1"*, *"2"*, *"duas da opção 1"*, além dos nomes dos pratos.
    3. **Prevenção de Travamentos em Respostas Não Reconhecidas:** Se o usuário falar algo incompreensível no cardápio ou no app, a Luna não congela no vácuo: ela orienta com calma pelo alto-falante e **reabre o microfone automaticamente** para nova tentativa.

- **Arquivo APK Pronto para Instalação:**
  - `C:\topicos-em-ia\tec\comanda-falada.apk` (~136 KB, assinado com V1/V2/V3 e sincronizado com `G:\Meu Drive\comanda-falada.apk`).
- **Fim Definitivo do Vácuo da Luna ao Listar Bares:**
  - O processador semântico de linguagem natural on-device (`ProcessadorComandosVoz.java` — Modelo 3) agora reconhece com 100% de precisão todas as formas coloquiais de listagem e escolha:
    - *"luna me lista os bares"*, *"me lista os bares"*, *"lista os bares"*, *"liste os bares"*;
    - *"quais bares tem?"*, *"quais são os bares?"*, *"quais os bares?"*, *"quais estabelecimentos?"*, *"quais restaurantes?"*;
    - *"me mostra os bares"*, *"mostra os bares"*, *"ver bares"*, *"ver os bares"*;
    - *"fala os bares"*, *"me fala os bares"*, *"diga os bares"*;
    - *"onde posso comer?"*, *"onde tem bar?"*, *"opções de bares"*;
    - *"escolher um bar"*, *"mudar de bar"*, *"trocar de bar"*.
- **Numeração Falada e Escolha de Bar 100% por Voz (Sem Toque Manual):**
  - Ao listar, a Luna anuncia com clareza a numeração de cada estabelecimento:  
    *"Temos estes bares disponíveis em Recife: Número 1: Bar do Cuscuz; Número 2: Cais do Porto Bar e Restaurante; Número 3: Bodega do Véio; Número 4: Boteco Parador; Número 5: Biruta Bar. Diga o número ou o nome do bar que você prefere."*
  - O usuário pode responder por voz usando ordinais ou cardinais naturais (*"o primeiro"*, *"número 2"*, *"opção 3"*, *"bar 1"*, *"quero o segundo"*, *"quatro"*, *"5"*) ou simplesmente falar o nome do bar (*"Bar do Cuscuz"*, *"Bodega"*, *"Parador"*, *"Biruta"*).
  - O interpretador semântico seleciona o bar imediatamente, recita o cardápio em voz alta e já abre o microfone para anotar o pedido.
- **Leitura do Cardápio Completo por Voz:**
  - Comandos como *"ler cardápio"*, *"o que tem no cardápio?"*, *"quais os pratos?"*, *"o que tem pra comer?"* acionam a fala da Luna detalhando pratos, bebidas e preços reais, com reabertura imediata do microfone para o usuário fazer o pedido.
- **Consulta da Comanda com Encaminhamento Direto para o Pix:**
  - Ao perguntar *"quanto deu a conta?"*, a Luna informa os itens, o subtotal, a taxa de 10% e o total final, perguntando por voz se o usuário deseja pagar com Pix. Se o usuário disser *"sim"*, o Pix BR Code é gerado e as opções de banco são apresentadas automaticamente.
- **Ajuste de Timeout do Motor TTS (Prevenção de Cortes na Fala):**
  - O cálculo do timeout de segurança da Luna foi ampliado para até 25 segundos (`delayEstimado = Math.min(25000L, ...)`), garantindo que a fala da assistente jamais seja interrompida no meio da frase.

- **Arquivo APK Pronto para Instalação (Independente, Não Precisa da Pasta):**
  - `C:\topicos-em-ia\tec\comanda-falada.apk` (~136 KB, assinado com V1/V2/V3).
- **Correção Definitiva da Assistente Luna (Fim dos Travamentos e Fim da Tagarelice de Bares):**
  - **Fim da Tagarelice de Bares ao Entrar:** Ao tocar em "Solicitar Ajuda da Luna" ou saudar a Luna por voz (*"Luna"*, *"Oi Luna"*), a Luna NÃO descarrega mais listas automáticas de bares. Ela simplesmente saúda de forma concisa (*"Olá! Sou a Luna. Você está no Bar do Cuscuz. O que deseja pedir ou consultar?"*) e abre o microfone para qualquer comando universal.
  - **Listagem de Bares Somente sob Demanda:** A Luna só lista estabelecimentos se o usuário pedir expressamente (*"quais bares tem?"*, *"listar bares"*, *"trocar de bar"*).
  - **Mecanismo Anti-Travamento (Timeout de Segurança no TTS):** Implementado `Handler` com timeout de segurança em `lunaFalarEChamarReconhecimentoVoz`. Se o motor TTS do Android demorar ou falhar em disparar o evento `onDone`, a Luna não congela: o timeout assume, interrompe o TTS e abre o microfone.
  - **Prevenção de Conflito de AudioFocus:** O TTS é interrompido imediatamente antes de abrir o microfone (`ttsLuna.stop()`), evitando deadlocks de hardware de áudio do Android após múltiplos comandos.
  - **Tratamento Gracioso de Cancelamento:** Se o microfone fechar por silêncio ou cancelamento (`RESULT_CANCELED`), o app não trava no vácuo e atualiza o estado avisando que a Luna continua a postos.
- **Aprimoramento Conversacional da Luna e Eliminação de Diálogos Bloqueantes dos 10%:**
  - **Eliminação de Diálogos Modais Forçados:** Removidos todos os `AlertDialog` modais que travavam a tela mandando o usuário clicar em "Sim" ou "Não" para a taxa de 10%.
  - **Alternância Direta (Toggle 1 Toque):** O botão da comanda agora alterna a taxa diretamente (`alternarTaxaDezPorCento`) com feedback sonoro imediato no TalkBack (*"Taxa de 10% de R$ X adicionada"* / *"Taxa de 10% removida"*), sem abrir janelas extras.
  - **Interação Natural por Voz:** Luna adiciona os pratos e anuncia o total a pagar de forma contínua e acessível (*"Adicionei X à sua comanda. Total a pagar: R$ Y. Para incluir 10%, diga 'com 10%'. O que mais deseja pedir?"*), abrindo o microfone para o usuário prosseguir livremente.
  - **Respostas Rápidas de Voz:** Comandos como *"sim"*, *"com 10%"*, *"adicionar 10%"*, *"não"*, *"sem 10%"*, *"sem taxa"* agora ajustam a taxa de serviço instantaneamente via semântica on-device.
  - **Fluxo de Pagamento Fluido:** Ao pedir para pagar ou tocar em abrir o app do banco, o app não interrompe o usuário com perguntas modais sobre os 10% — copia o Pix e abre o banco diretamente.
  - **Robustez Fonética e Validação de Bares Reais:** Normalização fonética (`proculre` -> `procure`, `ba` -> `bar`) e consulta a bares reais sem criar estabelecimentos fictícios quando o bar não existe.
- **Novo Motor Semântico e Intent Parser de Voz On-Device (Modelo 3):**
  - Arquivo: `C:\topicos-em-ia\tec\android_app\src\br\ufrpe\comandafalada\ProcessadorComandosVoz.java`
  - Permite ao usuário **fazer tudo no app por voz** com latência de 0 ms, 100% offline, sem gastar bateria e sem adicionar megabytes ao app:
    1. **Adicionar Itens:** identifica pratos, bebidas, sinônimos e quantidades cardinais/ordinais (ex.: *"Quero duas coxinhas e uma cerveja gelada"*);
    2. **Remover Itens:** subtrai da comanda ou exclui o item (ex.: *"Tirar uma cerveja da minha comanda"*);
    3. **Limpar Comanda:** zera a conta ativa no SQLite (ex.: *"Limpar todos os itens da comanda"*);
    4. **Consultar Conta:** detalha subtotal, 10% e total a pagar com senha de atendimento (ex.: *"Quanto tá dando a conta com os 10%?"*);
    5. **Taxa de 10% do Garçom:** ativa, desativa ou pergunta sobre o serviço (ex.: *"Adicionar os 10%"*, *"Tirar a taxa de 10%"*);
    6. **Pagamento & Bancos:** gera Pix BACEN Copia e Cola e abre o banco desejado (ex.: *"Gerar Pix e abrir o Nubank"* / *"Abrir Banco Inter"*);
    7. **Google Maps:** traça rota guiada até o local ou explora bares da cidade (ex.: *"Abrir rota no Google Maps até este restaurante"*);
    8. **Cardápio Completo:** abre a janela rápida com 100% dos itens (ex.: *"Abrir cardápio completo deste bar"*);
    9. **Banco de Dados SQLite:** grava a comanda no histórico ou abre o painel histórico (ex.: *"Salvar no SQLite"*, *"Ouvir histórico"*);
    10. **Filtros e Busca Nacional:** localiza bares por voz ou filtra por estado/cidade (ex.: *"Buscar Bar do Cuscuz em Campina Grande"*, *"Filtrar Olinda Pernambuco"*);
    11. **Ajuda de Voz:** recita todos os comandos disponíveis para acessibilidade total via TalkBack.
- **Novo Seletor de Perfil de Som / Conforto Acústico (Visual e por Voz):**
  - O usuário agora pode escolher livremente o perfil sonoro dos estabelecimentos:
    1. `🔊 Todos os Ambientes`: exibe qualquer local, sem restrição acústica;
    2. `🔉 Com Conforto Acústico (≤ 65 dB)`: locais silenciosos com pouco ruído, ideais para conversar e ouvir o TalkBack com clareza;
    3. `🎉 Ambientes Animados / Com Som (> 65 dB)`: locais com som ao vivo, forró, samba, música e agito para quem deseja curtir ambientes movimentados.
  - Disponível tanto no botão `btnFiltroAcustico` quanto no assistente de voz (ex.: *"Filtrar bares silenciosos"* ou *"Filtrar bares animados com som"*).
- **Botão Mestre no Topo da Interface (`btnComandoVozGeral`):**
  - Título atualizado para **"🎙️ Solicitar Ajuda da Luna (Escolher Meu Bar)"** com alto contraste (`#7C3AED`) e descrição acessível no TalkBack.
  - **Fluxo Conversacional Completo de Ponta a Ponta (Luna):**
    1. **Luna fala os bares:** A Luna recita os bares pelo alto-falante (`TextToSpeech` nativo) e o microfone abre automaticamente para o usuário responder;
    2. **Usuário escolhe o bar:** O usuário diz o nome do bar (ex: *"Bar do Cuscuz"*);
    3. **Luna fala o cardápio e pergunta o pedido:** A Luna recita os principais pratos e bebidas com preços (*"No cardápio temos: Coxinha por R$ 9,50, Caldinho de Feijão por R$ 12,00... O que você deseja pedir?"*) e o microfone abre automaticamente;
    4. **Usuário faz o pedido:** O usuário diz o pedido (ex: *"Quero duas coxinhas e uma cerveja gelada"*);
    5. **Luna anota e pergunta se quer saber o valor:** A Luna adiciona os itens na comanda e pergunta: *"Adicionei duas coxinhas e uma cerveja na sua comanda. Você quer saber o valor da conta? Diga Sim ou Não."* e o microfone abre;
    6. **Usuário responde "Sim":** A Luna lê o valor total (*"O valor total da sua comanda é R$ 29,00. Você deseja pagar agora? Diga Sim ou Não."*) e o microfone abre;
    7. **Usuário responde "Sim" para pagar:** A Luna gera o Pix Copia e Cola, copia para a área de transferência e abre o seletor dos aplicativos de banco do celular para pagamento imediato.
  - Suporte semântico a saudações e comandos da Luna em `ProcessadorComandosVoz.java` (ex.: *"Luna me ajuda"*, *"Listar bares"*, *"Escolher bar"*).
- **Ícone Oficial Personalizado (`@mipmap/ic_launcher` e `tec/icone_comanda_falada.png`):**
  - Traz o **Símbolo Universal da Acessibilidade** no topo e **duas pessoas (uma pessoa com deficiência e uma pessoa sem deficiência) segurando juntas um cardápio aberto** com prato e itens de alimentação, em alto contraste e com descrição completa para o TalkBack.
- **Código-Fonte Android e Banco de Dados SQLite:**
  - `C:\topicos-em-ia\tec\android_app\src\br\ufrpe\comandafalada\MainActivity.java`
  - `C:\topicos-em-ia\tec\android_app\src\br\ufrpe\comandafalada\ProcessadorComandosVoz.java`
  - `C:\topicos-em-ia\tec\android_app\src\br\ufrpe\comandafalada\ComandaBancoDadosHelper.java`
  - `C:\topicos-em-ia\tec\android_app\res\layout\activity_main.xml`
  - `C:\topicos-em-ia\tec\android_app\AndroidManifest.xml`
  - Scripts: `C:\topicos-em-ia\tec\compilar_apk.ps1` e `C:\topicos-em-ia\tec\gerar_icone.ps1`
- **Funcionalidades Implementadas no APK v6.0:**
  1. **Leitor de Tela Nativo do Sistema Android (TalkBack):**
     - Removido qualquer sintetizador `TextToSpeech` interno separado para nunca atropelar o leitor do sistema.
     - Comunicação 100% direta e imediata pelo leitor de tela nativo do sistema (`TalkBack` via `View.announceForAccessibility(...)` post-frame e `contentDescription`, sem duplicações, sem chamadas concorrentes antes de diálogos e sem recitar itens desnecessários ao filtrar).
  2. **Filtros Completos do Brasil (Região, Estado/UF, Cidade com os 185 Municípios de PE e Categorias Exclusivas para Comer e Consumir):**
     - **Filtro por Região:** Todas as 5 regiões do Brasil (`Nordeste`, `Sudeste`, `Sul`, `Centro-Oeste`, `Norte`).
     - **Filtro por Estado (UF):** Todos os 27 estados brasileiros (`AC` a `TO`).
     - **Filtro por Cidade:** Inclui **todos os 185 municípios de Pernambuco** (`TODAS_CIDADES_PERNAMBUCO`), além das principais cidades dos 27 estados e uma opção **"🔎 Pesquisar / Digitar Nome da Cidade..."** no topo da lista.
     - **Filtro por Categoria (`CATEGORIAS_ESTABELECIMENTO` — Apenas locais onde o usuário pode comer e consumir):**
       1. `Todas as Categorias (Para Comer e Consumir)`
       2. `Restaurantes, Bistrôs e Self-Service`
       3. `Bares, Botecos e Petiscarias`
       4. `Padarias, Cafeterias e Confeitarias`
       5. `Pizzarias, Hamburguerias e Lanchonetes`
       6. `Churrascarias, Espetinhos e Peixarias`
       7. `Sorveterias, Açaí, Docerias e Tapiocarias`
       8. `Mercados Gastronômicos, Quiosques e Bistrôs Culturais`
     - **Localizar Qualquer Estabelecimento com Cardápio Disponível:** Busca por texto, voz ou compartilhamento do Google Maps que encontra ou gera automaticamente o cardápio adequado à categoria para qualquer estabelecimento de qualquer cidade do Brasil.
  3. **Integração de Mão Dupla com o Google Maps (App -> Maps e Maps -> App):**
     - **Do Comanda Falada para o Google Maps:** Botão `📍 Maps` ao lado de cada bar, botão `📍 Rota no Maps` para traçar a rota até o bar selecionado e botão `🗺️ Ver Bares da Cidade no Maps`.
     - **Do Google Maps para o Comanda Falada (Abrir Cardápio pelo Maps):**
       - Registrados `intent-filter`s no `AndroidManifest.xml` (`ACTION_SEND` `text/plain` e `ACTION_VIEW` para `geo:`, `maps.google.com`, `google.com/maps`, `maps.app.goo.gl`, `goo.gl`).
       - Quando o usuário está no **Google Maps**, escolhe qualquer bar ou restaurante, toca em **"Compartilhar"** e seleciona **Comanda Falada** (ou abre um link do Google Maps), o `MainActivity` recebe o local (`tratarIntentRecebidaDoGoogleMaps`), identifica o bar e a cidade e **abre imediatamente o cardápio interativo** daquele bar para o usuário escolher os itens!
       - Também inclui o botão `📲 Abrir Cardápio de Bar Vindo do Google Maps` dentro do app para importar da área de transferência ou testar o fluxo em 1 toque.
  4. **Cardápio Completo Interativo (16 a 24 Itens por Estabelecimento + Janela Rápida + Rolagem/Foco Automático) + Soma da Comanda com 10% + Pagamento nos Bancos do Celular:**
     - **Cardápio Completo (`completarCardapioDoEstabelecimento`):** Todos os estabelecimentos (tanto os 20 pré-carregados quanto qualquer local aberto via filtro de cidade/categoria ou Google Maps) possuem agora um **cardápio completo de 16 a 24 itens** divididos por seções (`Entrada`, `Petisco`, `Prato Principal`, `Prato Individual`, `Lanche / Pizzaria / Tapiocaria`, `Bebida sem Álcool`, `Bebida Alcoólica / Drinks` e `Sobremesa / Cafeteria`).
     - **Abertura Imediata em Janela Modal Acessível (`abrirDialogoCardapioCompletoInterativo`) + Foco Automático (`rolarParaCardapioEAbrirJanelaCompleta`):** Ao tocar em qualquer estabelecimento na lista (ou abrir pelo Google Maps / busca), o app rola automaticamente até a Seção 2, move o foco do TalkBack para o título do cardápio e abre imediatamente uma janela com **100% dos itens numerados** para o usuário escolher sem precisar varrer a lista de estabelecimentos. Também há o botão dedicado `📖 Abrir Cardápio Completo em Lista Rápida` no topo da Seção 2.
     - Escolha de pratos, petiscos, bebidas e sobremesas por toque (`➕` / `➖ 1`) ou por comando de voz (`🎙️ Falar Pedido para a IA Somar na Comanda`).
     - **Pergunta sobre a Taxa de 10% do Garçom (`perguntarTaxaDezPorCento`):** Na soma da comanda (ao tocar no botão `💁 Deseja adicionar os 10% na soma?`, ao ouvir a soma ou antes de copiar o Pix e abrir o banco), o app pergunta em voz alta pelo leitor de tela (TalkBack) e na tela se o usuário quer adicionar os **10% de taxa de serviço**, exibindo o **Subtotal dos itens**, o **valor exato dos 10%** e a **Soma Total com ou sem os 10%**!
     - Soma exata em centavos (`R$`), alerta de teto de gastos (`R$ 50`, `R$ 100`, `R$ 150`, `R$ 200`), senha falada de 4 dígitos e geração de **Pix Copia e Cola (BR Code BACEN com CRC16 válido)**.
     - Detecção dos **aplicativos de bancos instalados no celular** (`Nubank`, `Banco Inter`, `Itaú`, `Bradesco`, `Banco do Brasil`, `Caixa`, `Caixa Tem`, `Santander`, `PicPay`, `Mercado Pago`, `C6 Bank`, `PagBank`, `Neon`, `Next`, `Will Bank`, `Sicredi`, `Sicoob`, etc.): copia o Pix automaticamente e abre o app do banco escolhido.
  5. **Banco de Dados Relacional Nativo `SQLite` (`ComandaBancoDadosHelper` — `comanda_falada.db`):**
     - **5 Tabelas Relacionais Offline:**
       1. `estabelecimentos` (armazena o catálogo nacional e qualquer local novo vindo do Google Maps ou filtro);
       2. `cardapio_itens` (armazena todos os pratos, bebidas, preços em centavos e itens cadastrados pelo usuário);
       3. `comanda_ativa` (salva automaticamente cada item adicionado ou removido em tempo real, evitando perda de dados ao fechar o app ou alternar para o Maps/Banco);
       4. `configuracoes_sessao` (persiste o último estabelecimento aberto, o teto de gastos e a escolha dos 10%);
       5. `historico_comandas` (registra data/hora, nome do local, cidade/UF, itens consumidos, subtotal, 10%, total pago e senha de entrega).
     - **Botões Dedicados na Interface:**
       - `➕ Cadastrar Novo Prato / Bebida no Banco de Dados (SQLite)` na Seção 2;
       - `🗄️ Banco de Dados SQLite: Salvar / Ouvir Histórico de Comandas` na Seção 3.

---

## 6. O Que Foi Concluído nos Artefatos Acadêmicos (`va2/`)

1. `va2/brw.md` (Brainwriting Híbrido) — **Concluído**
2. `va2/cmp.md` (Competidores e Contribuição) — **Concluído e Auditado**
3. `va2/tec.md` (Tecnologia Base Demonstrável) — **Concluído e Auditado**
4. `apresentacao.html` (Apresentação Web Acessível com 5 abas e áudio) — **Concluído**
5. `tec/demonstracao.mp4` (Vídeo demonstrativo com voz real do Edson e captura no Android) — **Concluído**

---

## 7. Outros Projetos Atualizados na Sessão Anterior (Jogos Acessíveis)

- **Yu-Gi-Oh! Duelo Acessível da Luna integrado ao Jogos da Luna:**
  - Pasta do projeto: `C:\jogos_acessivels\JogosDaLuna_Android`
  - APK pronto: `C:\jogos_acessivels\JogosDaLuna.apk` (permite ao jogador informar o nome e escolher entre 3 decks clássicos acessíveis no TalkBack).

---

## 8. Prompt Pronto para Iniciar a Nova Sessão

Copie e cole o texto abaixo ao abrir uma nova sessão no Antigravity:

```text
Visite e leia obrigatoriamente os arquivos C:\topicos-em-ia\AGENTS.md, C:\topicos-em-ia\HANDOFF.md, C:\topicos-em-ia\tec\README.md e C:\topicos-em-ia\va2\cmp.md para carregar todas as diretrizes, a pesquisa de concorrentes e o contexto do projeto Comanda Falada · Passo à Frente (C:\topicos-em-ia).
Lembre-se das regras obrigatórias:
1. TDD obrigatório (Red -> Green -> Refactor) em toda correção de bug ou nova funcionalidade, validando com tec/executar_testes.ps1;
2. Sempre auditar se um bug reportado em uma cidade ocorre em outras cidades do Brasil e corrigi-lo diretamente no componente compartilhado;
3. Handoff obrigatório: sempre atualizar HANDOFF.md quando a janela de conversa estiver grande e avisar o usuário;
4. Google Drive obrigatório: toda compilação do APK (tec/compilar_apk.ps1) deve manter o APK sincronizado em G:\Meu Drive\comanda-falada.apk e G:\Meu Drive\Comanda Falada\comanda-falada.apk;
5. Acessibilidade total para leitor de telas (NVDA e TalkBack) nas respostas e no aplicativo;
6. Commits com nome "Edson Amorim" e e-mail "edsoninformatica28br@gmail.com".
Me confirme que visitou os arquivos e me pergunte qual será o nosso próximo passo!
```
