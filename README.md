# Comanda Falada · Passo à Frente (v10.8)

Repositório oficial do projeto **Comanda Falada · Passo à Frente**, desenvolvido por **Edson Amorim** (`edsoninformatica28br@gmail.com`) na disciplina **Tópicos em Inteligência Artificial (AI for Good)** da Universidade Federal Rural de Pernambuco (**UFRPE**), sob orientação do **Prof. Dr. Lucas Silva Figueiredo**.

## Sobre o Projeto

O **Comanda Falada · Passo à Frente** é um aplicativo Android nativo (Java, `minSdk 26`, `targetSdk 34`, APK de **501 KB**) projetado para oferecer autonomia gastronômica, espacial e financeira a pessoas cegas e com baixa visão em bares e restaurantes, unindo:

1. **Acessibilidade Nativa Android 100% Delegada ao TalkBack:** zero sintetizador próprio concorrente, zero emojis em rótulos, `accessibilityLiveRegion="polite"` concisa e deduplicada, contraste WCAG 2.1 AAA (maior ou igual a 7,0:1), `<Switch>` nativo para taxa de 10%, cabeçalhos semânticos (`accessibilityHeading="true"`) e **botão Fechar acessível** (fixo na barra inferior e no topo de Cardápio, Comanda e Pagamento) para retorno imediato ao topo da tela inicial.
2. **Entrada por Voz On-Device Push-to-Talk (`ProcessadorComandosVoz`):** reconhecimento local (0 ms) com intenção global de ajuda, comandos de pedido, remoção, pagamento Pix, leitura de QR Code, divisão de conta e retorno à tela inicial.
3. **Veracidade Absoluta e Persistência SQLite v6 (`CatalogoEstabelecimentosRepositorio` e `ComandaBancoDadosHelper`):** **27 estabelecimentos reais verificados** nas 5 regiões do Brasil e 7 categorias oficiais, zero bares fictícios, zero pratos inventados, zero chaves Pix falsas e migração automática SQLite v6 preservando o histórico de comandas.
4. **IA de Pagamento Pix e Leitor Acessível de QR Code 100% Offline (`AssistentePagamentoPixIA`, `LeitorQrPixActivity` e `DialogosPagamentoPixHelper`):** baseado em **ZXing Core 3.5.3** offline, com autofoco, lanterna, orientação TalkBack (~20 cm), bipes, vibração, **auditoria anti-erro/anti-golpe** contra divergência de valor, preenchimento automático em QR Code estático, conferência de Pix colado/compartilhado, normalização de chave Pix real e divisão exata da conta em centavos.
5. **Qualidade Garantida por TDD:** **370/370 testes automatizados aprovados em 11 suítes** (`exit code 0`), distribuídos sobre **12 módulos Java coesos**.

## Navegação Rápida pelo Repositório

| Documento / Artefato | Caminho | Descrição |
| :--- | :--- | :--- |
| **Artigo Científico (v10.8)** | [artigo/artigo_comanda_falada.md](artigo/artigo_comanda_falada.md) / [HTML](artigo/artigo_comanda_falada.html) | Artigo completo atualizado com arquitetura neuro-simbólica, 12 módulos e 370 testes TDD |
| **Apresentação Web Acessível (v10.8)** | [apresentacao.html](apresentacao.html) | Apresentação acessível com alto contraste e modo claro |
| **Relatório Geral de Engenharia (v10.8)** | [RELATORIO_GERAL.md](RELATORIO_GERAL.md) | Resumo executivo da arquitetura, módulos, testes e literatura |
| **Aplicativo Android (APK v10.8)** | [tec/comanda-falada.apk](tec/comanda-falada.apk) | APK assinado pronto para instalação (`versionCode=21`, 501 KB) |
| **Artefato 1 — Brainwriting Híbrido** | [va2/brw.md](va2/brw.md) | Ideação híbrida e definição da ideia completa |
| **Artefato 2 — Competidores e Contribuição** | [va2/cmp.md](va2/cmp.md) | Análise comparativa de apps comerciais e artigos científicos |
| **Artefato 3 — Tecnologia Base Demonstrável** | [va2/tec.md](va2/tec.md) | Peças abertas, commits base, vídeo e auditoria cega |
| **Artefato 4 — Experimentos e Protocolo SUS** | [va2/exp.md](va2/exp.md) | 5 experimentos quantitativos reprodutíveis (`exp/`) + protocolo de campo SUS |
| **Vídeo Demonstrativo (Artefato 3)** | [tec/demonstracao.mp4](tec/demonstracao.mp4) | Demonstração com a voz real do autor e Samsung Galaxy A15 |
| **Roadmap e Handoff** | [ROADMAP.md](ROADMAP.md) / [HANDOFF.md](HANDOFF.md) | Acompanhamento de entregas e transição entre sessões |

## Como Executar os Testes TDD e Compilar o APK

```powershell
# Executar todas as 11 suítes TDD (370/370 testes)
powershell -ExecutionPolicy Bypass -File .\tec\executar_testes.ps1

# Compilar e assinar o APK v10.8 (gera tec\comanda-falada.apk e sincroniza no Google Drive)
powershell -ExecutionPolicy Bypass -File .\tec\compilar_apk.ps1

# Reproduzir todos os 5 experimentos quantitativos (Java + ASR Python)
powershell -ExecutionPolicy Bypass -File .\exp\executar_experimentos.ps1
```
