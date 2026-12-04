# Relatório Geral de Desenvolvimento — Comanda Falada · Passo à Frente (v10.8)

**Aluno:** Edson Amorim (`edsoninformatica28br@gmail.com`)  
**Disciplina:** Tópicos em Inteligência Artificial (*AI for Good* · UFRPE · Prof. Dr. Lucas Silva Figueiredo)  
**Repositório Oficial:** [C:\topicos-em-ia](file:///C:/topicos-em-ia) (`https://github.com/Edson-amorim/topicos-em-ia`)  
**APK Final Pronto para Instalação:** [comanda-falada.apk](file:///C:/topicos-em-ia/tec/comanda-falada.apk) (`501 KB`, `versionCode=21`, `versionName=10.8`, assinado com V1/V2/V3 e sincronizado automaticamente em `G:\Meu Drive\comanda-falada.apk` e `G:\Meu Drive\Comanda Falada\comanda-falada.apk`)  
**Validação Automatizada (TDD):** **370/370 testes aprovados em 11 suítes (0 falhas, `exit code 0`)**

---

## 1. Visão Geral da Arquitetura Neuro-Simbólica (`v10.8`)

O aplicativo **Comanda Falada · Passo à Frente** oferece **autonomia gastronômica, espacial e financeira** a pessoas cegas e com baixa visão em bares e restaurantes, estruturado em **12 módulos Java coesos** sob o pacote `br.ufrpe.comandafalada`:

- **Camada Perceptual / IA On-Device:** reconhecimento de fala sob demanda (*push-to-talk*), analisador sintático-semântico local (`ProcessadorComandosVoz`), classificador geoespacial Haversine anti-`NaN` (`EngineIALocalizacao`) e leitor de QR Code Pix 100% offline via **ZXing Core 3.5.3** (`LeitorQrPixActivity`).
- **Camada Simbólica Determinística e Veracidade Absoluta:** catálogo curado com **27 estabelecimentos reais verificados** (`CatalogoEstabelecimentosRepositorio`), persistência offline **SQLite v6 Singleton** (`ComandaBancoDadosHelper`), aritmética exata em centavos inteiros, auditoria anti-erro/anti-golpe de QR Code Pix (`AssistentePagamentoPixIA`), preenchimento automático em QR estático, divisão exata de conta por pessoas e geração EMV BR Code UTF-8 com CRC16-CCITT (`ComandaPixUtilitarios`).
- **Camada de Acessibilidade Nativa Android:** 100% delegada ao leitor de tela do sistema (**TalkBack**), zero TTS próprio concorrente, contraste WCAG 2.1 AAA (maior ou igual a 7,0:1), zero emojis em rótulos, `accessibilityLiveRegion="polite"` concisa e deduplicada (`AcessibilidadeTalkBackHelper`) e **botão Fechar acessível** para retorno imediato ao topo da tela inicial (`NavegacaoAcessivelHelper`).

```mermaid
flowchart TD
    A["Usuario (TalkBack Nativo / Voz Push-to-Talk / Toque)"] --> B["ProcessadorComandosVoz (NLP On-Device 0 ms)"]
    A --> L["EngineIALocalizacao (GPS + Haversine Anti-NaN Offline)"]
    A --> Q["LeitorQrPixActivity (Camera Offline ZXing Core + Lanterna + Bipes)"]
    L --> C["CatalogoEstabelecimentosRepositorio (27 Locais Reais Verificados)"]
    B --> C
    C --> D["ComandaBancoDadosHelper (SQLite v6 Singleton + WAL)"]
    D --> E["Regras Deterministicas em Centavos (Teto, 10%, Divisao, Senha GPS)"]
    Q --> P["AssistentePagamentoPixIA (Auditoria Anti-Erro QR vs Comanda)"]
    E --> P
    P --> F["ComandaPixUtilitarios (EMV BR Code UTF-8 CRC16) + 17 Bancos"]
    A --> N["NavegacaoAcessivelHelper (Botao Fechar Fixo e por Secao -> Topo)"]
```

---

## 2. Os 12 Módulos Java de Produção (`v10.8`)

| Módulo Java | Linhas | Responsabilidade Principal |
| :--- | :---: | :--- |
| `MainActivity.java` | 4.593 | Orquestração do ciclo de vida Android, renderização de seções, controle de diálogos seguros e fachadas (mantida abaixo do teto arquitetural de 4.600 linhas) |
| `CatalogoEstabelecimentosRepositorio.java` | 1.142 | Catálogo 100% real com 27 estabelecimentos verificados nas 5 regiões do Brasil e 7 categorias oficiais, zero dados fictícios e zero chaves Pix falsas |
| `ProcessadorComandosVoz.java` | 1.060 | Motor NLP on-device com ajuda global, pedidos, remoções, 8 bancos, comandos de QR/Pix/chave/divisão e retorno à tela inicial (`VOLTAR_TELA_INICIAL`) |
| `ComandaBancoDadosHelper.java` | 574 | Persistência offline SQLite v6 Singleton com `ApplicationContext`, WAL, índice composto e migração `onUpgrade(v6)` anti-fictícios preservando histórico |
| `EngineIALocalizacao.java` | 547 | Classificação geoespacial on-device por Haversine anti-`NaN` priorizada offline (0 ms) |
| `AssistentePagamentoPixIA.java` | 544 | Decodificador EMV BR Code estático/dinâmico, auditoria anti-erro QR vs comanda, preenchimento automático em QR estático, normalização de chave Pix real, divisão em centavos e decodificação YUV via ZXing Core |
| `DialogosPagamentoPixHelper.java` | 408 | Diálogos acessíveis sem emojis para chave Pix real, divisão de conta, auditoria de QR Code, análise da área de transferência e lista de bancos |
| `LeitorQrPixActivity.java` | 369 | Câmera traseira acessível 100% offline com autofoco contínuo, lanterna, orientação TalkBack (~20 cm), bipes (`ToneGenerator`), vibração (`Vibrator`) e liberação segura |
| `AcessibilidadeTalkBackHelper.java` | 274 | Live Region concisa e deduplicada, proteção de foco no `onResume`, 13 comandos de ajuda limpos, mensagem de retorno ao início e selos acústicos WCAG AAA |
| `ComandaPixUtilitarios.java` | 268 | Geração Pix EMV BR Code UTF-8 com CRC16-CCITT e sanitização de `txid`, Haversine, formatação monetária e detecção de 17 bancos |
| `IntegracaoGoogleMapsParser.java` | 215 | Parsing bidirecional de compartilhamentos e links do Google Maps (`geo:`, `ACTION_SEND`, `ACTION_VIEW`) |
| `NavegacaoAcessivelHelper.java` | 106 | Vinculação dos botões Fechar (`btnDockFechar`, `btnFecharCardapio`, `btnFecharComanda`, `btnFecharPagamento`), ocultação de teclado e foco TalkBack no topo |

---

## 3. Bateria de Validação TDD (`370/370` Testes Aprovados em 11 Suítes)

1. **`TesteGeralCompleto.java` (98/98):** cardápios reais verificados, tempos de resposta, aritmética em centavos, taxa de 10%, NLP, Haversine, Google Maps e TalkBack.
2. **`LunaTempoAcessibilidadeTest.java` (34/34):** salvaguardas temporais, formatação fonética de moeda e confirmação prévia de sessão.
3. **`CardapioEstabelecimentoTddTest.java` (27/27):** singularidade dos cardápios reais nas 5 regiões do Brasil (sobreposição máxima de 20%, zero clones).
4. **`PopupAvisoGoogleMapsTddTest.java` (11/11):** conteúdo limpo do aviso de origem do Google Maps e proteção de foco no `onResume`.
5. **`EstabilidadeAntiCrashTddTest.java` (21/21):** cold start assíncrono, limite inicial de 12 cartões, regex pré-compiladas com fast-path ASCII, índice SQLite e proteção contra `BadTokenException`.
6. **`LayoutAcessibilidadeCompetitivoTddTest.java` (39/39):** contraste WCAG 2.1 AAA (maior ou igual a 7,0:1), alvos mínimos de 48dp, `accessibilityHeading`, `accessibilityLiveRegion="polite"`, `<Switch>`, `labelFor`, `AccessibilityAction`, zero TTS próprio, zero emojis e botões Fechar fixo e por seção.
7. **`ComandoVozAjudaTalkBackTddTest.java` (63/63):** ajuda global, push-to-talk sem auto-reabertura de microfone, Live Region concisa/deduplicada, proteção de foco e comando `VOLTAR_TELA_INICIAL` preservando "Fechar a conta" como `PAGAR_PIX`.
8. **`AuditoriaBugsRobustezTddTest.java` (19/19):** Pix EMV UTF-8 com sanitização de `txid`, Haversine anti-`NaN`, GPS seguro com `CancellationSignal`, `Geocoder` fora da Main Thread, fechamento seguro de diálogos e Singleton SQLite.
9. **`ArquiteturaModularTddTest.java` (19/19):** integridade contratual dos módulos extraídos e controle de `MainActivity.java` abaixo de 4.600 linhas.
10. **`VeracidadeEstabelecimentosTddTest.java` (15/15):** 100% dos 27 locais reais verificados, zero bares fictícios, zero chaves Pix falsas, zero cardápios fabricados e migração SQLite v6.
11. **`AssistentePagamentoQrTddTest.java` (24/24):** decodificação EMV estático/dinâmico, CRC16, auditoria anti-erro, preenchimento automático em QR estático, normalização de chave Pix real, divisão exata, NLP de QR/Pix e decodificação real de imagem QR via ZXing Core offline.

---

## 4. Artigos Científicos de Referência (`va2/cmp.md`)

| Artigo Científico Principal | Veículo | O que Faz de Parecido | Onde o `Comanda Falada v10.8` Vai Além |
| :--- | :--- | :--- | :--- |
| **[AccessMenu](https://doi.org/10.1145/3744257.3744275) (Venkatraman et al., 2025)** | ACM W4A '25 | Usa LLM em extensão desktop para estruturar cardápios de sites e responder consultas em linguagem natural | Roda nativo no Android com TalkBack sem TTS concorrente, compara conforto acústico de 27 locais reais verificados, libera pedido via GPS e oferece auditoria acessível de QR Code Pix offline |
| **[Improving Mealtime Experiences](https://doi.org/10.1145/3430263.3452421) (Chung et al., 2021)** | ACM W4A '21 | Levantamento com 91 pessoas com deficiência visual e protótipo de voz para alimentos já servidos no prato | Cobre toda a jornada presencial: escolha do local confortável, cardápio acessível, pedido antecipado com senha curta GPS, divisão da conta e pagamento Pix auditado |
| **["Siri Talks at You"](https://doi.org/10.1145/3234695.3236344) (Abdolrahmani et al., 2018) e ["Nobody Speaks that Fast!"](https://doi.org/10.1145/3313831.3376569) (Choi et al., 2020)** | ACM ASSETS '18 (A1) e ACM CHI '20 (A1) | Comprovam problemas de voz em público ruidoso e conflito entre assistentes e leitor de tela do usuário | Fundamentam o padrão *push-to-talk* sob demanda, delegação 100% nativa ao TalkBack e confirmação tátil/determinística na conta e no QR Code |
| **[Not Knowing What You Don't Know](https://doi.org/10.1145/3132525.3132533) (Bigham et al., 2017)** | ACM ASSETS '17 (A1) | Demonstra que cardápios sem cabeçalhos dobram o tempo de busca de usuários cegos | Fundamenta a marcação de todas as seções e categorias com `accessibilityHeading="true"` e contagem exata de itens |

---

## 5. Resumo dos Artefatos no Repositório

| Artefato / Arquivo | Caminho no Repositório | Status |
| :--- | :--- | :--- |
| **Artefato 1 — Brainwriting Híbrido** | [va2/brw.md](file:///C:/topicos-em-ia/va2/brw.md) | Concluído |
| **Artefato 2 — Competidores e Contribuição** | [va2/cmp.md](file:///C:/topicos-em-ia/va2/cmp.md) | Concluído e Auditado |
| **Artefato 3 — Tecnologia Base Demonstrável** | [va2/tec.md](file:///C:/topicos-em-ia/va2/tec.md) | Concluído e Auditado |
| **Artefato 4 — Experimentos e Protocolo SUS** | [va2/exp.md](file:///C:/topicos-em-ia/va2/exp.md) | 5 experimentos reais concluídos (`exp/`) + protocolo de campo SUS pronto |
| **Artigo Científico (v10.8)** | [artigo/artigo_comanda_falada.md](file:///C:/topicos-em-ia/artigo/artigo_comanda_falada.md) / [HTML](file:///C:/topicos-em-ia/artigo/artigo_comanda_falada.html) | Atualizado (`v10.8`) |
| **Apresentação Web Acessível (v10.8)** | [apresentacao.html](file:///C:/topicos-em-ia/apresentacao.html) / [va2/apresentacao.html](file:///C:/topicos-em-ia/va2/apresentacao.html) | Atualizada (`v10.8`) |
| **Vídeo Demonstrativo do Artefato 3** | [tec/demonstracao.mp4](file:///C:/topicos-em-ia/tec/demonstracao.mp4) | Concluído (histórico congelado do Artefato 3) |
| **Aplicativo Android Nativo (APK v10.8)** | [tec/comanda-falada.apk](file:///C:/topicos-em-ia/tec/comanda-falada.apk) | Compilado (501 KB), 370/370 TDD e sincronizado no Drive |
| **Documento de Handoff** | [HANDOFF.md](file:///C:/topicos-em-ia/HANDOFF.md) | Atualizado (`v10.8`) |
