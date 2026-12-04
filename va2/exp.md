# exp · Avaliação Experimental e Protocolo Empírico — Comanda Falada · Passo à Frente (v10.8)

**Aluno:** Edson Amorim (`edsoninformatica28br@gmail.com`)  
**Orientador / Docente:** Prof. Dr. Lucas Silva Figueiredo  
**Disciplina:** Tópicos em Inteligência Artificial (*AI for Good* · UFRPE)  
**Versão Avaliada:** `Comanda Falada v10.8` (`versionCode=21`, APK de 501 KB, 12 módulos Java, 370/370 testes TDD em 11 suítes)  
**Reprodutibilidade:** Todos os resultados quantitativos abaixo foram obtidos diretamente a partir do código-fonte real via:

```powershell
powershell -ExecutionPolicy Bypass -File .\exp\executar_experimentos.ps1
```

Saídas brutas versionadas: [exp/resultados_java.json](../exp/resultados_java.json) e [exp/resultados_asr.json](../exp/resultados_asr.json).

---

## 1. Questões de Pesquisa e Desenho Experimental

Para avaliar de forma rigorosa e honesta tanto os ganhos quanto os limites reais da arquitetura neuro-simbólica do **Comanda Falada v10.8**, definimos cinco questões de pesquisa (QP1 a QP5):

- **QP1 (Veracidade e Alucinação Zero):** O catálogo verificado elimina duplicação de cardápios entre estabelecimentos da mesma categoria e evita falsos positivos quando o usuário compartilha locais não cadastrados?
- **QP2 (Precisão e Latência do NLP On-Device):** Qual a acurácia e a latência do analisador sintático-semântico local (`ProcessadorComandosVoz`) diante de comandos reais, pares ambíguos (`"Fechar a conta"` vs. `"Fechar cardápio"`) e entradas fora do domínio/cardápio (OOV)?
- **QP3 (Precisão Geoespacial e Limites de Centróide):** Como se comporta a classificação offline por distância de Haversine (`EngineIALocalizacao`) em pontos urbanos, fronteiras metropolitanas conurbadas (RMR) e extremos numéricos?
- **QP4 (Segurança Financeira e Robustez do Leitor de QR Code Offline):** A auditoria de QR Code Pix detecta divergências de cobrança até o nível de centavo, e qual é o impacto quantitativo da iluminação/lanterna e do ruído de sensor na decodificação offline com ZXing Core 3.5.3?
- **QP5 (Ablação de ASR e Efeito do Ruído / TalkBack):** Quanto a injeção de vocabulário de cardápio (`initial_prompt`) no `faster-whisper` reduz o WER e melhora a extração de pedidos em silêncio, sob ruído de bar e na voz real do autor com TalkBack ao fundo?

### Ambiente de Execução
- **Hardware/SO:** Windows (CPU x86-64 sem GPU dedicada), Java 17.0.12 (Oracle JDK 17), Python 3.13.2, Android SDK Platform 35, ZXing Core 3.5.3 (Apache 2.0) e `faster-whisper` (`small`, CPU `int8`).
- **Scripts reprodutíveis:** [exp/ExperimentoComandaFaladaRunner.java](../exp/ExperimentoComandaFaladaRunner.java) e [exp/experimento_asr_whisper.py](../exp/experimento_asr_whisper.py).

---

## 2. Resultados Experimentais Medidos (Código Real)

### 2.1. Experimento 1 — Veracidade, Singularidade de Cardápios e Consultas Fora do Catálogo

Executado diretamente sobre `CatalogoEstabelecimentosRepositorio.carregarEstabelecimentosBase()` e `IntegracaoGoogleMapsParser` / `buscarEstabelecimentoParaMaps`:

| Métrica Medida | Resultado Real | Interpretação |
| :--- | :---: | :--- |
| Estabelecimentos reais verificados | **27** | Cobertura em todas as 5 regiões do Brasil e 7 categorias oficiais |
| Pratos reais verificados | **158** (média 5,9; mín 5; máx 7) | 100% vinculados a locais reais, sem geração sintética |
| Chaves Pix fictícias | **0** | Nenhuma chave inventada (`pix@*.com.br`) no catálogo |
| Tempo de carregamento em memória | **3,91 ms** | Abertura instantânea sem bloqueio da *Main Thread* |
| Sobreposição Jaccard na mesma categoria (61 pares) | **Média 0,00% / Máx 0,00%** | Zero pratos clonados entre locais da mesma categoria |
| Falsos positivos em 10 consultas Maps fora do catálogo | **0 / 10 (0,0% alucinação)** | Sistema informa honestamente ausência de cardápio verificado |

---

### 2.2. Experimento 2 — Motor NLP On-Device (`ProcessadorComandosVoz`) em 60 Frases Reais e Adversariais

Avaliado sobre o cardápio real do **Bar Central (Recife)** após aquecimento da JVM, totalizando **60 comandos** divididos em 8 grupos, incluindo 8 casos adversariais e fora do domínio (OOV):

| Grupo de Comandos | Acertos / Total | Taxa de Acerto |
| :--- | :---: | :---: |
| Pedidos reais do cardápio (`ADICIONAR_ITENS`) | 10 / 10 | 100,0% |
| Consulta de conta e taxa de 10% | 6 / 6 | 100,0% |
| Ajuda global (`AJUDA_VOZ`, incluindo *"ajuda com o cardápio"*) | 6 / 6 | 100,0% |
| Navegação, cardápio e botão Fechar (`VOLTAR_TELA_INICIAL`) | 7 / 7 | 100,0% |
| Localização, conforto acústico e Google Maps | 6 / 6 | 100,0% |
| Pagamento Pix, QR Code, chave, divisão e bancos | 11 / 12 | 91,7% |
| Casos adversariais / fora do cardápio (OOV) e ruído | 7 / 8 | 87,5% |
| Remoção de itens e limpeza de comanda | 4 / 5 | 80,0% |
| **Total Global (60 casos)** | **57 / 60** | **95,00%** |

- **Latência de inferência on-device:** média **0,67 ms**, mediana (P50) **0,09 ms**, P95 **4,16 ms**, máxima **21,65 ms** (0 ms de rede).
- **Análise honesta dos 3 erros reais detectados (onde o NLP falha hoje):**
  1. `"Limpar todos os itens da comanda"` retornou `COMANDO_NAO_RECONHECIDO` em vez de `LIMPAR_COMANDA` porque a regra atual exige `"limpar comanda"` ou `"limpar a comanda"` contíguos, não capturando a frase com palavras intermediárias (*"todos os itens da"*).
  2. `"Verificar código copiado"` retornou `COMANDO_NAO_RECONHECIDO` em vez de `CONFERIR_PIX_COLADO` por exigir menção explícita à palavra `"pix"`.
  3. `"Me traz a senha do wifi do bar"` gerou falso positivo para `FILTRAR_OU_BUSCAR_LOCAL` porque a expressão `"do bar"` disparou a heurística de busca de estabelecimento.
- **Conclusão de QP2:** O motor local alcança **95,00%** em tempo sub-milissegundo e separa corretamente pares críticos (`"Fechar a conta"` → `PAGAR_PIX` vs. `"Fechar cardápio"` → `VOLTAR_TELA_INICIAL`), mas revela 3 lacunas sintáticas concretas que orientam melhorias pontuais sem exigir LLM em nuvem.

---

### 2.3. Experimento 3 — Classificação Geoespacial Haversine (`EngineIALocalizacao`) em 25 Coordenadas

| Categoria de Coordenada | Acertos / Total | Taxa | Observação Empírica |
| :--- | :---: | :---: | :--- |
| Pontos urbanos em 15 cidades brasileiras | **15 / 15** | **100,0%** | Classificação offline exata em 0,07 ms médios |
| Pontos extremos (> 35 km, oceano, polo, antípodas) | **5 / 5** | **100,0%** | Zero `NaN`/infinito; rejeita corretamente prioridade offline |
| Fronteiras metropolitanas conurbadas (RMR) | **3 / 5** | **60,0%** | Limitação real de partição de Voronoi por centróide único |

- **Análise honesta dos 2 erros reais em fronteiras metropolitanas:**
  - **UFRPE (Dois Irmãos, Recife — `-8.0175, -34.9495`)** foi classificada como **Camaragibe** (`3,53 km` do centróide de Camaragibe contra distância maior até o centróide do Recife Antigo).
  - **UFPE (Várzea, Recife — `-8.0520, -34.9510`)** foi classificada como **Camaragibe** (`4,86 km`).
- **Conclusão de QP3:** O classificador Haversine offline é extremamente rápido (**0,07 ms**) e 100% estável numericamente, mas a aproximação por **centróide único por município** cria ambiguidade em bairros de divisa de regiões metropolitanas conurbadas (efeito Voronoi). Em trabalhos futuros, polígonos municipais simplificados (ou múltiplos subcentróides de bairros no Recife) eliminam esse viés mantendo execução 100% offline.

---

### 2.4. Experimento 4 — IA de Pagamento Pix e Estresse de Câmera Offline (ZXing Core 3.5.3)

#### Parte 4A — Auditoria EMV Anti-Erro/Anti-Golpe, Chaves Reais e Divisão Exata (20 cenários)
- **Taxa de acerto:** **20 / 20 (100,0%)**.
- Validou QR estático com valor exato, preenchimento automático de valor em QR estático sem valor, QR dinâmico de maquininha (tag `25` URL), detecção de divergência desde **+R$ 0,01** até +R$ 38,40 (e valor a menor), bloqueio de CRC16 adulterado, rejeição de URL não-Pix, normalização de 6 formatos de chave Pix (incluindo e-mail ditado com *"arroba"* e *"ponto"*) e divisão exata em centavos sem faltar valor no caixa.

#### Parte 4B — Estresse de Decodificação Offline de Quadros YUV 640×480 (50 quadros em 10 condições)

| Condição Ambiental Simulada | Sucessos / Tentativas | Taxa (%) | Tempo Médio (ms) |
| :--- | :---: | :---: | :---: |
| 1. Ideal (alto contraste) | 5 / 5 | 100,0% | 8,61 |
| 2. Bar iluminado | 5 / 5 | 100,0% | 1,85 |
| 3. Bar meia-luz | 5 / 5 | 100,0% | 1,67 |
| 4. Bar escuro sem lanterna (contraste 40) | 5 / 5 | 100,0% | 1,65 |
| **5. Bar muito escuro sem lanterna (contraste 16)** | **0 / 5** | **0,0%** | **10,71** |
| **6. Bar escuro COM lanterna ativada** | **5 / 5** | **100,0%** | **1,25** |
| 7. Tela de maquininha com reflexo luminoso | 5 / 5 | 100,0% | 1,22 |
| 8. Desfoque leve (mão tremendo, filtro 3×3) | 5 / 5 | 100,0% | 1,12 |
| 9. Ruído de sensor ISO alto (±45) | 5 / 5 | 100,0% | 3,16 |
| **10. Ruído de sensor ISO extremo (±80)** | **0 / 5** | **0,0%** | **4,58** |
| **Total Geral (50 quadros sob estresse)** | **40 / 50** | **80,0%** | **3,58** |

- **Descoberta central de QP4:** Em ambiente muito escuro sem lanterna (contraste 16), a decodificação offline cai para **0%**. Ativar a lanterna restaura imediatamente a taxa para **100,0%** em **1,25 ms** — comprovando quantitativamente a necessidade do botão **Lanterna** no `LeitorQrPixActivity`. Além disso, a falha sob ruído ISO extremo (±80: 0%) justifica oferecer o fallback **Conferir Pix Colado** e **Informar Chave Pix** para o usuário cego nunca ficar bloqueado no caixa.

---

### 2.5. Experimento 5 — Ablação de ASR (`faster-whisper small` CPU INT8) nos 5 Áudios Reais

Tempo de carga do modelo em CPU comum (sem GPU): **2,09 s**. Comparação direta entre transcrição **sem `initial_prompt`** vs. **com `initial_prompt` de cardápio**:

| Áudio Real (`tec/audios/`) | Duração | WER Sem Prompt | WER Com Prompt | Termos Sem Prompt | Termos Com Prompt | RTF Com Prompt |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: |
| `audio1_busca_bar.wav` (silêncio) | 7,28 s | 0,00% | 0,00% | 2 / 2 | 2 / 2 | 0,68x |
| `audio2_pedido_direto.wav` (silêncio) | 7,22 s | 0,00% | 0,00% | 2 / 2 | 2 / 2 | 0,71x |
| `audio3_pedido_limpo.wav` (controle limpo) | 6,69 s | **7,14%** (*torpes*) | **0,00%** (*chopes*) | **1 / 2** | **2 / 2** | 0,73x |
| `audio3_pedido_ruido.wav` (ruído de bar) | 6,69 s | **50,00%** (*corpos / toalho*) | **28,57%** (*copos / coalho*) | **0 / 2** | **1 / 2** | 0,74x |
| `audio_edson_pedido.wav` (voz real + TalkBack) | 21,27 s | 37,50% | 37,50% | 2 / 2 | 2 / 2 | 1,64x |
| **Média / Total (5 áudios)** | **9,83 s** | **18,93%** | **13,21%** | **7 / 10 (70%)** | **9 / 10 (90%)** | **0,90x** |

- **Descobertas centrais de QP5:**
  1. **Eficácia comprovada da ablação:** o `initial_prompt` reduziu o WER médio de **18,93% para 13,21%** (**-30,2% de redução relativa de erro**) e elevou a recuperação de termos do cardápio de **70% para 90%**, mantendo processamento abaixo de tempo real em CPU (**RTF médio 0,90x**).
  2. **Limite real sob ruído de bar:** no `audio3_pedido_ruido.wav`, mesmo com o `initial_prompt` salvando *"macaxeira frita com queijo coalho"* (reduzindo o WER de 50,00% para 28,57%), o termo *"chopes"* continuou sendo trocado por *"copos"*, omitindo a bebida do pedido. Isso valida a arquitetura neuro-simbólica: a IA apoia a entrada no silêncio, mas a conferência final e a conta ficam sob controle determinístico.
  3. **Evidência empírica de vazamento do TalkBack:** na gravação real do autor (`audio_edson_pedido.wav`), os 2 itens do pedido (*"coca gelada"* e *"carne de sol com fritas"*) foram 100% reconhecidos, mas o WER de 37,50% ocorreu justamente pelas palavras do TalkBack (*"pausado, botão"*) captadas pelo microfone — explicando experimentalmente por que a remoção da auto-reabertura do microfone (padrão *push-to-talk*) foi indispensável.

---

## 3. Ameaças à Validade

1. **Validade Externa (Câmera Física vs. Simulação YUV):** O Experimento 4B estressa o decodificador real ZXing Core 3.5.3 sobre quadros YUV gerados sinteticamente sob iluminação, reflexo, desfoque e ruído controlados; em bares reais, ângulos oblíquos e enquadramento manual por pessoas cegas adicionam variabilidade extra a ser medida em campo.
2. **Tamanho da Amostra de Áudios ASR:** O Experimento 5 utiliza os 5 áudios reais versionados no repositório (incluindo 1 gravação real do autor com TalkBack). Ampliar o corpus para múltiplos falantes com sotaques regionais e diferentes níveis de decibéis reais fortalecerá a significância estatística.
3. **Avaliação com Usuários Externos:** Embora testado continuamente em dispositivo real pelo autor (usuário cego de TalkBack), ainda não foi concluída a coleta formal com amostra externa de participantes independentes — motivo pelo qual o protocolo de campo abaixo é fornecido pronto e transparente, sem nenhum dado humano fabricado.

---

## 4. Protocolo Pronto para Estudo Empírico com Usuários Humanos (Etapa de Campo)

Este protocolo está estruturado para ser aplicado em dispositivo Android com o **Comanda Falada v10.8** e **TalkBack** ativo com 5 a 10 participantes voluntários (pessoas cegas, com baixa visão ou participantes videntes em modo venda/TalkBack):

### 4.1. Tarefas Cronometradas no Smartphone
| ID | Tarefa Experimental | Critério de Sucesso | Métricas Coletadas |
| :---: | :--- | :--- | :--- |
| **T1** | Filtrar cidade e selecionar um estabelecimento real com conforto acústico | Local selecionado sem auxílio externo | Tempo (s), nº de toques/gestos, sucesso (S/N) |
| **T2** | Abrir o cardápio, adicionar 2 itens à comanda e ativar/desativar os 10% | Total exato conferido no resumo da comanda | Tempo (s), erros de seleção, sucesso (S/N) |
| **T3** | Dividir a conta por 3 pessoas e voltar à tela inicial pelo botão **Fechar** | Cota individual exibida e foco no topo inicial | Tempo (s), sucesso (S/N) |
| **T4** | Ler 1 QR Code Pix estático (com lanterna em ambiente escuro) e 1 QR Code divergente | Aprovação do QR válido e recusa segura do QR divergente | Tempo de enquadramento (s), detecção de golpe (S/N) |
| **T5** | Acionar ajuda por voz (*"peço ajuda"*) e realizar 1 pedido por voz sob demanda | Comando reconhecido sem repetição de cardápio | Tempo (s), falhas ASR, sucesso (S/N) |

### 4.2. Instrumento de Usabilidade (SUS — System Usability Scale)
Após a execução de T1–T5, cada participante responde aos 10 itens padronizados da escala **SUS** (escala Likert de 1 = Discordo totalmente a 5 = Concordo totalmente), gerando pontuação de 0 a 100 (meta de excelência: SUS ≥ 80), seguida de 3 perguntas abertas sobre autonomia percebida, segurança financeira no pagamento Pix e pontos de atrito no TalkBack.

> **Nota de Integridade Científica:** Nenhuma linha de participante humano foi pré-preenchida neste documento. As tabelas de coleta em campo devem ser preenchidas exclusivamente após a execução real das sessões com voluntários e consentimento informado.
