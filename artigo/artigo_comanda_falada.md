# Comanda Falada: Autonomia Gastronômica, Espacial e Financeira para Pessoas com Deficiência Visual via IA On-Device, Acessibilidade Nativa Android e Regras Determinísticas

**Edson Amorim**  
Departamento de Computação — Universidade Federal Rural de Pernambuco (UFRPE)  
`edsoninformatica28br@gmail.com`

**Orientador / Docente:** Prof. Dr. Lucas Silva Figueiredo  
*Disciplina: Tópicos em Inteligência Artificial (AI for Good)*

---

## Resumo

O atendimento presencial em bares e restaurantes ainda impõe severas barreiras de acessibilidade a pessoas cegas e com baixa visão. Cardápios impressos, arquivos em PDF ou imagem sem estrutura semântica e sistemas baseados exclusivamente em QR Codes na mesa privam o cliente com deficiência visual de autonomia, obrigando-o a depender de terceiros ou de funcionários ocupados. Este artigo apresenta o **Comanda Falada · Passo à Frente (versão 10.0)**, uma aplicação móvel nativa para Android (APK de 211 KB) fundamentada na união de quatro pilares: (1) **acessibilidade nativa Android 100% delegada ao leitor de tela do sistema (TalkBack)**, sem sintetizador de voz próprio concorrente e sem componentes redundantes rejeitados pela comunidade cega, adotando `accessibilityLiveRegion`, `<Switch>`, `labelFor`, `accessibilityHeading`, `AccessibilityAction`, contraste WCAG 2.1 AAA (≥ 7,0:1) e rótulos livres de emojis; (2) **entrada opcional por comandos de voz on-device** via reconhecimento de fala e processamento sintático-semântico local (`ProcessadorComandosVoz`); (3) **classificação geoespacial on-device por distância de Haversine** (`EngineIALocalizacao`) priorizada offline (0 ms) contra travamentos de rede, com suporte aos 5.570 municípios brasileiros, integração bidirecional com o Google Maps, selo de conforto acústico em decibéis e início de sessão sempre limpo (`R$ 0,00`); e (4) **persistência offline em SQLite v4** com cardápios únicos por estabelecimento (12 a 17 itens em 28 perfis gastronômicos) e **regras financeiras determinísticas** em centavos inteiros que eliminam erros de arredondamento, controlam teto de gastos, gerenciam a taxa de serviço de 10%, liberam pedido antecipado na chegada por GPS com senha curta de 4 dígitos e geram Pix Copia e Cola no padrão EMV BR Code com CRC16-CCITT. A engenharia da solução foi validada em ciclo TDD rigoroso por uma bateria de **274 testes automatizados distribuídos em 6 suítes**, alcançando **100% de aprovação (274/274)**.

**Palavras-chave:** Acessibilidade Nativa Android, Deficiência Visual, TalkBack, WCAG 2.1 AAA, IA Conversacional On-Device, Localização Geoespacial, Regras Determinísticas, Pix, TDD.

---

## Abstract

On-site service in bars and restaurants still imposes severe accessibility barriers for blind and low-vision individuals. Printed menus, unstructured PDF or image menus, and QR Code-only table systems deprive visually impaired customers of independence, forcing them to rely on companions or busy staff. This paper presents **Comanda Falada · Passo à Frente (version 10.0)**, a lightweight native Android application (211 KB APK) built on four core pillars: (1) **native Android accessibility fully delegated to the system screen reader (TalkBack)**, without competing custom Text-to-Speech engines or redundant widgets disliked by blind users, leveraging `accessibilityLiveRegion`, native `<Switch>`, `labelFor`, `accessibilityHeading`, `AccessibilityAction`, WCAG 2.1 AAA contrast (≥ 7.0:1), and emoji-free labels; (2) **optional on-device voice command input** via speech recognition and local NLP (`ProcessadorComandosVoz`); (3) **offline-first on-device geospatial classification using the Haversine formula** (`EngineIALocalizacao`) to prevent network-induced ANRs and city hallucinations across all 5,570 Brazilian municipalities, integrated with Google Maps, acoustic comfort badges in decibels, and a guaranteed clean session start (R$ 0.00); and (4) **offline SQLite v4 persistence** with unique menus per venue (12 to 17 items across 28 venue profiles) combined with **deterministic integer-cent financial rules** covering spending limits, 10% service fee toggling, GPS-triggered order-ahead release with a 4-digit table code, and valid Pix EMV BR Code payloads with CRC16-CCITT checksums. The software was verified under a strict Test-Driven Development (TDD) workflow across **274 automated tests in 6 suites**, achieving a **100% pass rate (274/274)**.

**Keywords:** Native Android Accessibility, Visual Impairment, TalkBack, WCAG 2.1 AAA, On-Device Voice NLP, Geospatial Classification, Deterministic Rules, Pix, TDD.

---

## 1. Introdução

A alimentação fora do lar constitui uma dimensão central da convivência social e da cidadania. Entretanto, evidências empíricas demonstram que pessoas com deficiência visual enfrentam barreiras persistentes em estabelecimentos gastronômicos: 79,1% relatam desconforto ao precisar solicitar auxílio em restaurantes e 61,5% evitam comer fora desacompanhadas por depender de terceiros (Chung et al., 2021).

A digitalização acelerada do setor agravou frequentemente esse cenário de exclusão. Grande parte dos bares e restaurantes adotou adesivos de QR Code nas mesas, imagens de cardápio em redes sociais ou arquivos PDF sem marcação estrutural. Como demonstrado por Bigham et al. (2017), cardápios digitais mal estruturados fazem com que usuários cegos gastem quase o dobro do tempo de navegação sem saber se determinado prato não existe ou se a interface está inacessível. Além disso, pagar em papel-moeda ou operar maquininhas de cartão sensíveis ao toque sem referências táteis aumenta o risco de erro financeiro e reduz a autonomia do cliente.

Para enfrentar o problema de ponta a ponta, foi desenvolvido o **Comanda Falada · Passo à Frente**, no âmbito da disciplina *Tópicos em Inteligência Artificial (AI for Good)* da Universidade Federal Rural de Pernambuco (UFRPE). A contribuição central do sistema consiste em unificar toda a jornada presencial em um fluxo acessível, sem depender de câmera, QR Code na mesa, fala em voz alta no salão barulhento ou papel-moeda:

1. **Antes de sair:** escolher um estabelecimento confortável filtrando por cidade, categoria e nível de ruído acústico (em decibéis), com integração direta ao Google Maps;
2. **A caminho ou em casa:** explorar o cardápio estruturado por categorias com contagem explícita de itens pelo leitor de tela do sistema (TalkBack) ou ditar pedidos por comando de voz;
3. **Pedido antecipado e chegada pelo GPS:** montar a comanda previamente com conferência exata em centavos, teto de gastos e geração de senha curta de 4 dígitos, liberando o preparo na chegada pelo GPS sem depender de QR Code;
4. **No fechamento da conta:** decidir sobre a taxa de serviço de 10% por chave nativa acessível, copiar o código Pix EMV válido e abrir diretamente o aplicativo bancário instalado no celular.

---

## 2. Trabalhos Relacionados

A literatura em Interação Humano-Computador (IHC) e Tecnologias Assistivas, bem como o mercado comercial de food-tech, oferece soluções parciais que não cobrem integralmente a jornada presencial autônoma do cliente cego:

- **AccessMenu (Venkatraman et al., 2025):** Publicado na conferência ACM W4A '25, emprega modelos de linguagem multimodais (LLM) em uma extensão de navegador desktop para extrair cardápios em imagem ou PDF e responder consultas em linguagem natural para usuários de leitor de tela. Apesar do avanço na limpeza de cardápios online, limita-se ao delivery em computador para um restaurante por vez, sem comparar conforto presencial de bares, sem pagamento Pix e sem liberação por GPS na mesa.
- **Improving Mealtime Experiences (Chung et al., 2021):** Artigo completo na ACM W4A '21 baseado em levantamento com 91 pessoas com deficiência visual e avaliação de protótipo por voz com 14 participantes. O protótipo foca em localizar alimentos já servidos no prato à mesa, sem tratar escolha do estabelecimento, consulta prévia de cardápios ou pagamento.
- **"Siri Talks at You" (Abdolrahmani et al., 2018) e "Nobody Speaks that Fast!" (Choi et al., 2020):** Estudos em veículos de excelência (ACM ASSETS e ACM CHI) que investigam o uso real de assistentes de voz por pessoas cegas. Comprovam que falar em voz alta em ambientes públicos ruidosos gera falhas de transcrição e perda de privacidade, além de evidenciar que usuários cegos possuem preferências próprias e consolidadas de velocidade e voz no leitor de tela do sistema.
- **Bigham et al. (2017):** Experimento controlado na ACM ASSETS '17 com 30 usuários cegos e 30 videntes demonstrando que a ausência de cabeçalhos e estrutura em cardápios digitais gera incerteza severa ("não saber o que não se sabe").
- **Soluções Comerciais (Anota AI, Goomer, Envision AI, Guiaderodas, SoundPrint e Allset):** O *Anota AI* automatiza pedidos e Pix no WhatsApp, mas foca em delivery e envia cardápios visuais isolados; o *Goomer* agiliza pedidos no salão, mas depende de QR Code ou tablet visual; o *Envision AI* lê cardápios impressos via câmera na mesa, mas não compara bares antes de sair nem envia pedidos; *Guiaderodas* e *SoundPrint* avaliam acessibilidade física ou ruído sem cardápio nem comanda; e o *Allset* oferece pedido antecipado presencial, mas via interface puramente visual sem acessibilidade por voz ou conforto acústico.

A Tabela 1 sintetiza o posicionamento comparativo do **Comanda Falada v10.0** frente aos principais trabalhos científicos e comerciais.

| Solução / Trabalho | Origem / Veículo | Canal e Acessibilidade | Escolha de Local e Conforto | Pedido Antecipado e GPS na Mesa | Pagamento Pix Determinístico |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **AccessMenu (Venkatraman et al., 2025)** | ACM W4A '25 | Extensão Web (Desktop) + LLM | Não compara bares presenciais | Não possui | Não possui |
| **Chung et al. (2021)** | ACM W4A '21 | Voz (pratos já servidos) | Não possui | Não possui | Não possui |
| **Anota AI** | Comercial (BR) | WhatsApp + link visual | Não compara conforto | Parcial (foco delivery) | Sim |
| **Goomer** | Comercial (BR) | QR Code / Tablet visual | Não compara conforto | Parcial (salão visual) | Sim |
| **Envision AI** | Comercial | Câmera OCR + LLM na mesa | Não possui | Não possui | Não possui |
| **Comanda Falada (v10.0)** | **UFRPE (2026)** | **Acessibilidade Nativa Android (TalkBack) + Voz On-Device** | **Multi-cidade + Selo dB + Google Maps** | **Sim (GPS + Senha Curta 4 dígitos)** | **Sim (Centavos inteiros + Pix EMV CRC16)** |

---

## 3. Arquitetura e Engenharia do Sistema

O aplicativo foi construído diretamente sobre o Android SDK (Java nativo, `minSdk 26`, `targetSdk 34`, compilado sobre a plataforma Android 35), gerando um APK leve de **211 KB** sem dependências pesadas. A arquitetura organiza-se em cinco pilares técnicos.

### 3.1. Acessibilidade Nativa Android 100% Delegada ao Leitor de Tela do Sistema
Um dos aprendizados centrais da evolução até a versão 10.0 foi alinhar a interface às diretrizes oficiais do **Android Developers Accessibility** e às preferências reais da comunidade de usuários cegos, evitando "reinventar a roda" com soluções artificiais de fala:

- **Eliminação de TTS próprio concorrente e de widgets rejeitados:** Versões intermediárias do protótipo mantinham um sintetizador `TextToSpeech` interno e botões paralelos ("Ouvir Soma", "Modo Silencioso no Salão" e "Velocidade da Voz"). A auditoria de usabilidade com base na literatura e nas práticas da comunidade de leitores de tela revelou que usuários cegos desaprovam botões de "ler em voz alta" e controles próprios de velocidade dentro de apps, pois eles competem com o TalkBack e ignoram a voz, a cadência e a saída de áudio (fone ou alto-falante) já configuradas no sistema operacional. Na v10.0, todo o TTS interno e esses três botões foram removidos: toda leitura da interface é feita exclusivamente pelo leitor de tela do sistema, mantendo-se a voz apenas como **entrada opcional por microfone** (`RecognizerIntent`) quando acionada explicitamente pelo usuário.
- **Fim da leitura duplicada e de APIs depreciadas:** Foram removidas todas as chamadas a `View.announceForAccessibility()` e `AccessibilityEvent.TYPE_ANNOUNCEMENT` (oficialmente depreciadas no Android). Os avisos dinâmicos utilizam exclusivamente `android:accessibilityLiveRegion="polite"` no painel de status (`tvResultado`), garantindo anúncio único e não intrusivo.
- **Semântica nativa e redução de gestos no TalkBack:**
  - A taxa de 10% do garçom utiliza componente nativo `<Switch>`, para que o TalkBack anuncie automaticamente papel e estado ("Ativado" ou "Desativado").
  - O campo de busca (`EditText`) não utiliza `android:contentDescription` (anti-pattern oficial que sobrescreve o texto digitado), empregando um `<TextView>` associado via `android:labelFor` junto com `android:hint` e `android:imeOptions="actionSearch"`.
  - O ícone decorativo do cabeçalho usa `android:importantForAccessibility="no"`.
  - As 5 seções principais e todos os subcabeçalhos de categorias do cardápio ativam `android:accessibilityHeading="true"` com contagem exata de itens (por exemplo, `ENTRADA (3 itens)`), mitigando a incerteza estrutural descrita por Bigham et al. (2017).
  - Cartões dinâmicos de estabelecimentos e itens do cardápio registram `View.AccessibilityDelegate` com `AccessibilityNodeInfo.AccessibilityAction` personalizada ("Abrir rota no Google Maps" e "Remover 1 unidade"), reduzindo a quantidade de gestos de varredura necessários.
  - Todos os rótulos de botões, cabeçalhos e diálogos (`AlertDialog`) foram limpos de emojis (que geram ruído ao serem lidos por extenso pelo leitor de tela) e de instruções redundantes ("Botão...", "Toque duas vezes para...").
- **Design System WCAG 2.1 AAA e baixa visão:** Paleta centralizada em `colors.xml` com razão de contraste matematicamente verificada ≥ 7,0:1 (WCAG 2.1 AAA) em 100% dos estilos de botão e selos de conforto acústico, alvos de toque com `minHeight >= 48dp`, `textAllCaps="false"`, barra de navegação rápida por seções (`Locais`, `Cardápio`, `Comanda`, `Pagar`) e barra inferior fixa da comanda (Sticky Bottom Dock).

### 3.2. Entrada Conversacional por Voz On-Device (`ProcessadorComandosVoz`)
Quando o usuário opta por acionar o microfone (`btnComandoVozGeral`, `btnBuscarVozLocal` ou `btnPedirPorVoz`), a transcrição é processada localmente pelo módulo `ProcessadorComandosVoz.java` sem custo de nuvem (0 ms). O analisador interpreta pedidos por nome ou numeração ordinal/cardinal, quantidades compostas, remoções parciais, alternância da taxa de 10%, troca de cidade e seleção direta entre 8 instituições bancárias para pagamento Pix. Caso o usuário navegue apenas por toque ou pelo TalkBack, a sessão de microfone permanece inativa (`sessaoConversacionalLunaAtiva = false`) e o microfone jamais é aberto de forma involuntária.

### 3.3. Classificador Geoespacial Haversine, Anti-ANR e Integração Google Maps
O módulo `EngineIALocalizacao.java` implementa classificação geoespacial on-device com base na distância ortodrômica de Haversine:

$$d = 2R \arcsin\left(\sqrt{\sin^2\left(\frac{\Delta \phi}{2}\right) + \cos(\phi_1)\cos(\phi_2)\sin^2\left(\frac{\Delta \lambda}{2}\right)}\right)$$

Para evitar travamentos da thread principal (ANR) provocados por chamadas síncronas de rede ao `Geocoder`, coordenadas dentro de 35 km de qualquer um dos mais de 43 centróides urbanos brasileiros cadastrados são resolvidas instantaneamente offline (0 ms). Por exemplo, coordenadas em São Lourenço da Mata (-8.0089, -35.0181) são classificadas com precisão em Pernambuco e separadas em 101 km de João Pessoa (PB), eliminando alucinações geográficas. O sistema suporta busca em qualquer um dos 5.570 municípios do Brasil, inicia sempre com a comanda zerada (`R$ 0,00`) e integra-se bidirecionalmente ao **Google Maps** (rotas `geo:`, exploração da cidade e recebimento de estabelecimentos compartilhados via `ACTION_SEND` e `ACTION_VIEW`), exibindo aviso claro quando um local compartilhado não possui cardápio sem jamais abrir o cardápio de outro bar.

### 3.4. Persistência Offline SQLite v4 e Ecossistema Multi-Cidade Sem Clones
O banco relacional offline `ComandaBancoDadosHelper.java` (versão 4, com modo WAL ativado, transação única em lote no carregamento inicial e proteção `onDowngrade`) mantém 5 tabelas (`estabelecimentos`, `cardapio_itens`, `comanda_ativa`, `configuracoes_sessao` e `historico_comandas`). Cada cidade filtrada conta com ecossistema gastronômico diversificado (28 perfis de estabelecimentos entre bares, restaurantes, pizzarias, churrascarias, padarias, tapiocarias e mercados culturais), com **cardápios completos de 12 a 17 itens e assinatura local única**, garantindo zero cardápios clonados dentro da mesma cidade ou entre cidades diferentes. A renderização inicial sem filtro limita a lista a 35 cartões com botão de expansão sob demanda, prevenindo sobrecarga da árvore de acessibilidade.

### 3.5. Regras Determinísticas Financeiras, Pedido Antecipado por GPS e Pix EMV
Toda lógica financeira é executada por aritmética inteira determinística em centavos, eliminando qualquer risco de alucinação numérica ou erro de ponto flutuante em subtotais, taxa de serviço de 10% e verificação de teto de gastos. Ao montar a comanda antes de sair, o aplicativo gera uma **senha curta de 4 dígitos** e disponibiliza o cartão de **Chegada GPS** para liberar o preparo ao chegar ao estabelecimento sem QR Code e sem fila. O código **Pix Copia e Cola** segue a especificação EMVCo / Banco Central do Brasil (BR Code) com cálculo de integridade polinomial **CRC16-CCITT (0x1021)** e abertura direta dos principais aplicativos bancários instalados no aparelho.

---

## 4. Avaliação Experimental e Resultados

A verificação do sistema adotou **Desenvolvimento Guiado por Testes (TDD)** obrigatório (ciclo Red → Green → Refactor), com execução automatizada integral pelo script `tec/executar_testes.ps1`. Na versão 10.0, **274 de 274 testes automatizados** foram aprovados com código de saída 0, distribuídos em 6 suítes especializadas:

1. **`TesteGeralCompleto.java` (115/115 aprovados):** Valida integridade de cardápios completos (17 itens, zero locais limitados a 5), tempos de resposta da entrada por voz, cálculos financeiros exatos com e sem 10%, detecção de teto de gastos, parser NLP (cardápio, pedidos ordinais, remoções e 8 bancos Pix), classificação geoespacial Haversine (São Lourenço da Mata, Recife, Caruaru e João Pessoa), recebimento de intents do Google Maps, coexistência passiva com o TalkBack e cobertura de todas as 8 categorias gastronômicas por município.
2. **`LunaTempoAcessibilidadeTest.java` (34/34 aprovados):** Valida tempos de salvaguarda de abertura do microfone (< 3,8 s em comandos curtos e sem corte prematuro em textos extensos), formatação fonética de valores em reais, parser NLP e lógica de confirmação prévia de sessão.
3. **`CardapioEstabelecimentoTddTest.java` (64/64 aprovados):** Auditoria multi-cidade abrangendo **16 cidades nas 5 regiões do Brasil**, comprovando 0 cardápios clonados entre bares da mesma cidade, entre cidades diferentes e em locais importados do Google Maps, além da limpeza correta da comanda ao alternar de cidade.
4. **`PopupAvisoGoogleMapsTddTest.java` (11/11 aprovados):** Valida conteúdo acessível e limpo do aviso de origem dos cardápios do Google Maps, exibição única por sessão (sem interromper intents diretas do Maps) e proteção contra roubo de foco do TalkBack no `onResume`.
5. **`EstabilidadeAntiCrashTddTest.java` (13/13 aprovados):** Comprova prevenção de crashes e ANRs — transação única em lote no SQLite, prioridade offline do Haversine (0 ms), limite seguro de renderização inicial (≤ 35 cartões), proteção contra `BadTokenException`, null-safety e implementação de `onDowngrade`.
6. **`LayoutAcessibilidadeCompetitivoTddTest.java` (37/37 aprovados):** Valida preservação dos 35 IDs essenciais, Design System com 12 drawables com `RippleDrawable`, auditoria matemática de contraste WCAG 2.1 AAA (≥ 7,0:1 em todos os botões e selos acústicos), alvos ≥ 48dp, `textAllCaps="false"`, 5 seções e subcabeçalhos com `accessibilityHeading="true"`, presença exclusiva de `accessibilityLiveRegion="polite"`, ausência total de `TextToSpeech` interno e botões rejeitados (`btnOuvirComanda`, `btnModoSilenciosoSalao`, `btnVelocidadeLuna`), ausência de `announceForAccessibility` / `TYPE_ANNOUNCEMENT`, `EditText` com `labelFor` sem `contentDescription`, `<Switch>` nativo para taxa de 10%, ícone decorativo com `importantForAccessibility="no"`, `AccessibilityDelegate` com `AccessibilityAction` nos cartões dinâmicos e zero emojis ou frases redundantes nos rótulos.

### Limitações Atuais e Escopo da Validação
Embora o aplicativo tenha sido continuamente testado pelo autor (usuário cego de leitor de telas) e certificado por 274 testes automatizados de engenharia, estabilidade e conformidade estrutural de acessibilidade, ainda não foi conduzido um experimento formal em campo com amostra ampliada de participantes cegos independentes e estabelecimentos parceiros reais. Essa avaliação empírica com usuários externos constitui a próxima etapa metodológica do trabalho.

---

## 5. Conclusão e Trabalhos Futuros

O **Comanda Falada · Passo à Frente (v10.0)** demonstra que a combinação entre acessibilidade nativa Android (respeitando integralmente o leitor de tela do sistema, sem sobrepor vozes nem reinventar controles assistivos), processamento local de comandos de voz, classificação geoespacial offline por Haversine e regras financeiras determinísticas viabiliza autonomia de ponta a ponta para pessoas com deficiência visual em bares e restaurantes — com um aplicativo leve (211 KB), estável e validado por 274 testes TDD.

Como trabalhos futuros, prevê-se: (1) condução de estudo empírico de usabilidade em campo com múltiplos participantes cegos e de baixa visão utilizando TalkBack e o aplicativo oficial Google Accessibility Scanner; (2) integração com servidores GraphRAG em produção e atualização colaborativa de cardápios e avaliações de conforto acústico; e (3) conexão direta com sistemas de ponto de venda (PDV) de estabelecimentos parceiros para confirmação automática do preparo na cozinha mediante chegada via GPS e senha curta.

---

## Referências Bibliográficas

- **Abdolrahmani, A., Kuber, R., & Branham, S. M. (2018).** "Siri Talks at You": An Empirical Investigation of Voice-Activated Personal Assistant Usage by Individuals Who Are Blind. In *Proceedings of the 20th International ACM SIGACCESS Conference on Computers and Accessibility (ASSETS '18)*, pp. 249–258. DOI: [10.1145/3234695.3236344](https://doi.org/10.1145/3234695.3236344).
- **Android Developers (Google).** Principles for improving app accessibility & Make apps more accessible. Documentação oficial Android Accessibility (`accessibilityLiveRegion`, `labelFor`, `importantForAccessibility`, `AccessibilityAction` e depreciação de `announceForAccessibility`). Disponível em: [https://developer.android.com/guide/topics/ui/accessibility](https://developer.android.com/guide/topics/ui/accessibility).
- **Bigham, J. P., Lin, I., & Savage, S. (2017).** The Effects of "Not Knowing What You Don't Know" on Web Accessibility for Blind Web Users. In *Proceedings of the 19th International ACM SIGACCESS Conference on Computers and Accessibility (ASSETS '17)*, pp. 101–109. DOI: [10.1145/3132525.3132533](https://doi.org/10.1145/3132525.3132533).
- **Choi, E., Kwak, S. S., & Lee, U. (2020).** "Nobody Speaks that Fast!" An Empirical Study of Speech Rate in Conversational Agents for People with Vision Impairments. In *Proceedings of the 2020 CHI Conference on Human Factors in Computing Systems (CHI '20)*, pp. 1–13. DOI: [10.1145/3313831.3376569](https://doi.org/10.1145/3313831.3376569).
- **Chung, J., et al. (2021).** Improving Mealtime Experiences of People with Visual Impairments. In *Proceedings of the 18th International Web for All Conference (W4A '21)*, Article 14, pp. 1–12. DOI: [10.1145/3430263.3452421](https://doi.org/10.1145/3430263.3452421).
- **Venkatraman, S., et al. (2025).** AccessMenu: Enhancing Usability of Online Restaurant Menus for Screen Reader Users. In *Proceedings of the 22nd International Web for All Conference (W4A '25)*, pp. 1–10. DOI: [10.1145/3744257.3744275](https://doi.org/10.1145/3744257.3744275).
- **W3C (2018).** Web Content Accessibility Guidelines (WCAG) 2.1 — Nível AAA (Razão de Contraste ≥ 7,0:1 e Alvos de Toque). Disponível em: [https://www.w3.org/TR/WCAG21/](https://www.w3.org/TR/WCAG21/).
