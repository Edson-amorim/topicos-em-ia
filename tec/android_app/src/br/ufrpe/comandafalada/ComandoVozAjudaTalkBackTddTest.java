package br.ufrpe.comandafalada;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Suíte TDD para correção definitiva do bug:
 * "Ao utilizar o comando de voz e pedir ajuda, o leitor de tela (TalkBack) fica repetindo o cardápio."
 *
 * Referências de mercado e literatura científica (va2/cmp.md):
 * - Google Android Accessibility Guidelines (Live Regions concisas, foco em diálogos modais, sem dupla notificação);
 * - Push-to-Talk acessível / Global Help Intent (Google Assistant, Be My Eyes, Seeing AI, Envision AI);
 * - Abdolrahmani et al. (ASSETS 2018): evitar reabertura automática do microfone que gera auto-captura do leitor de tela;
 * - Lee et al. (CHI 2021) e AccessMenu (Venkatraman et al., W4A 2025): evitar despejo monolítico do cardápio em anúncios de voz.
 */
public class ComandoVozAjudaTalkBackTddTest {

    private static int totalTestes = 0;
    private static int sucessos = 0;
    private static final List<String> falhas = new ArrayList<String>();
    private static final File DIR_APP = resolverDirApp();

    public static void main(String[] args) {
        System.out.println("================================================================================");
        System.out.println(">>> INICIANDO SUÍTE TDD: COMANDO DE VOZ AJUDA + ANTI-REPETIÇÃO DE CARDÁPIO (TALKBACK)");
        System.out.println("================================================================================");

        testarNlpReconhecimentoAbrangenteDeAjuda();
        testarPrioridadeGlobalDeAjudaSemDispararCardapio();
        testarAusenciaDeLoopDeReaberturaAutomaticaMicrofone();
        testarResumoCurtoCardapioNaLiveRegion();
        testarLiveRegionSemDuplaNotificacaoEDeduplicacao();
        testarProtecaoDeFocoNoOnResumeEOnPause();
        testarDialogoAjudaSemConflitoDeLiveRegionNemEmojis();
        testarComandoVozVoltarTelaInicialEFechar();

        System.out.println("\n================================================================================");
        System.out.printf(">>> RELATÓRIO TDD VOZ AJUDA & TALKBACK: %d/%d TESTES APROVADOS (%d FALHAS)\n",
                sucessos, totalTestes, falhas.size());
        System.out.println("================================================================================");

        if (!falhas.isEmpty()) {
            System.err.println("\n[RED - BUGS DE VOZ/AJUDA E REPETIÇÃO NO TALKBACK DETECTADOS]:");
            for (int i = 0; i < falhas.size(); i++) {
                System.err.println("  " + (i + 1) + ". " + falhas.get(i));
            }
            System.exit(1);
        } else {
            System.out.println("\n>>> [GREEN] TODOS OS TESTES TDD DE VOZ AJUDA E ANTI-REPETIÇÃO NO TALKBACK APROVADOS!");
        }
    }

    private static File resolverDirApp() {
        File direto = new File("C:\\topicos-em-ia\\tec\\android_app");
        if (direto.exists()) return direto;
        return new File(".");
    }

    private static String lerArquivo(String caminhoRelativo) {
        try {
            File f = new File(DIR_APP, caminhoRelativo);
            if (!f.exists()) return "";
            return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return "";
        }
    }

    private static void checar(boolean condicao, String sucessoMsg, String falhaMsg) {
        totalTestes++;
        if (condicao) {
            sucessos++;
            System.out.println("  [PASSOU] " + sucessoMsg);
        } else {
            falhas.add(falhaMsg);
            System.err.println("  [FALHA] " + falhaMsg);
        }
    }

    private static boolean contemEmoji(String texto) {
        if (texto == null || texto.isEmpty()) return false;
        for (int i = 0; i < texto.length(); ) {
            int cp = texto.codePointAt(i);
            i += Character.charCount(cp);
            if ((cp >= 0x1F300 && cp <= 0x1FAFF)
                    || (cp >= 0x2600 && cp <= 0x27BF)
                    || cp == 0xFE0F) {
                return true;
            }
        }
        return false;
    }

    private static MainActivity.Estabelecimento criarBarTesteComCardapioCompleto() {
        MainActivity.Estabelecimento est = new MainActivity.Estabelecimento(
                "bar_tdd_ajuda", "Boteco Tradição do Recife", "Bar & Petiscaria",
                "Nordeste", "Pernambuco", "PE", "Recife", "Recife Antigo",
                "pix@botecotradicao.com.br", -8.0631, -34.8711, 58, "Silencioso",
                "Música ambiente baixa", "Rampa acessível"
        );
        for (int i = 1; i <= 16; i++) {
            String cat = (i <= 4) ? "Entrada" : (i <= 8) ? "Prato Principal" : (i <= 13) ? "Bebida" : "Sobremesa";
            est.cardapio.add(new MainActivity.ItemCardapio(
                    "item_" + i, "Item Especial " + i, cat, 1200 + (i * 150), "item" + i
            ));
        }
        return est;
    }

    private static void testarNlpReconhecimentoAbrangenteDeAjuda() {
        System.out.println("\n--- [TDD Voz Ajuda 1] Reconhecimento NLP de Todas as Variações de Pedido de Ajuda ---");
        MainActivity.Estabelecimento est = criarBarTesteComCardapioCompleto();

        String[] frasesAjuda = new String[]{
                "ajuda",
                "peço ajuda",
                "peco ajuda",
                "me ajuda",
                "me ajude",
                "preciso de ajuda",
                "pode me ajudar",
                "quero ajuda",
                "socorro",
                "como funciona",
                "como usar",
                "o que posso falar",
                "ajuda com o cardápio",
                "me ajude no cardápio"
        };

        for (String frase : frasesAjuda) {
            ProcessadorComandosVoz.ResultadoComando res = ProcessadorComandosVoz.processar(frase, est, 0, false);
            checar(res.acao == ProcessadorComandosVoz.TipoAcao.AJUDA_VOZ,
                    "NLP classificou \"" + frase + "\" corretamente como AJUDA_VOZ",
                    "NLP falhou para \"" + frase + "\": retornou " + res.acao + " em vez de AJUDA_VOZ!");
            checar(!contemEmoji(res.mensagemVisual) && !contemEmoji(res.mensagemTalkBack),
                    "Mensagem de ajuda para \"" + frase + "\" sem emojis para leitura limpa no TalkBack",
                    "Mensagem de ajuda para \"" + frase + "\" ainda contém emojis!");
        }
    }

    private static void testarPrioridadeGlobalDeAjudaSemDispararCardapio() {
        System.out.println("\n--- [TDD Voz Ajuda 2] Intenção Global de Ajuda (Escape Hatch em Qualquer Estado) ---");

        checar(ProcessadorComandosVoz.ehIntencaoAjuda("peço ajuda"),
                "ehIntencaoAjuda reconhece 'peço ajuda' globalmente",
                "ehIntencaoAjuda falhou para 'peço ajuda'!");

        checar(ProcessadorComandosVoz.ehIntencaoAjuda("me ajude por favor"),
                "ehIntencaoAjuda reconhece 'me ajude por favor' globalmente",
                "ehIntencaoAjuda falhou para 'me ajude por favor'!");

        checar(ProcessadorComandosVoz.ehIntencaoAjuda("ajuda com o cardápio"),
                "ehIntencaoAjuda intercepta 'ajuda com o cardápio' sem disparar leitura repetida do cardápio",
                "ehIntencaoAjuda não interceptou 'ajuda com o cardápio'!");

        checar(!ProcessadorComandosVoz.ehIntencaoAjuda("quero um caldinho de feijão"),
                "ehIntencaoAjuda não dispara falso positivo para pedido de prato",
                "Falso positivo de ajuda em pedido de prato!");

        checar(!ProcessadorComandosVoz.ehIntencaoAjuda("abrir cardápio completo"),
                "ehIntencaoAjuda não bloqueia pedido explícito de abrir cardápio",
                "Falso positivo de ajuda em 'abrir cardápio completo'!");

        String javaMain = lerArquivo("src/br/ufrpe/comandafalada/MainActivity.java");
        int idxOnActivityResult = javaMain.indexOf("protected void onActivityResult(");
        int idxFimOnActivityResult = javaMain.indexOf("private void executarComandoVozUniversal(");
        String corpoOnActivityResult = (idxOnActivityResult > 0 && idxFimOnActivityResult > idxOnActivityResult)
                ? javaMain.substring(idxOnActivityResult, idxFimOnActivityResult)
                : "";
        checar(corpoOnActivityResult.contains("ehIntencaoAjuda"),
                "onActivityResult intercepta pedido de ajuda globalmente em qualquer requestCode de voz",
                "onActivityResult NÃO intercepta ajuda globalmente antes de despachar para busca/cardápio/banco!");
    }

    private static void testarAusenciaDeLoopDeReaberturaAutomaticaMicrofone() {
        System.out.println("\n--- [TDD Voz Ajuda 3] Zero Loop de Auto-Reabertura do Microfone (Push-to-Talk Acessível) ---");

        checar(!MainActivity.deveReabrirMicrofoneAutomaticamente(),
                "deveReabrirMicrofoneAutomaticamente() retorna false (impede auto-captura do TalkBack em loop)",
                "BUG: deveReabrirMicrofoneAutomaticamente() ainda permite reabertura automática por timer sobre o TalkBack!");

        String javaMain = lerArquivo("src/br/ufrpe/comandafalada/MainActivity.java");

        int idxAjuda = javaMain.indexOf("private void exibirDialogoAjudaVoz(");
        int idxFimAjuda = javaMain.indexOf("private List<ItemCardapio> encontrarItensNaFrase(");
        String corpoAjuda = (idxAjuda > 0 && idxFimAjuda > idxAjuda)
                ? javaMain.substring(idxAjuda, idxFimAjuda)
                : "";
        checar(!corpoAjuda.contains("lunaFalarEChamarReconhecimentoVoz") && !corpoAjuda.contains("postDelayed"),
                "exibirDialogoAjudaVoz não chama lunaFalarEChamarReconhecimentoVoz nem reabre microfone sobre o diálogo",
                "BUG CRÍTICO: exibirDialogoAjudaVoz ainda chama lunaFalarEChamarReconhecimentoVoz / timer sobre o diálogo de ajuda!");

        int idxLunaFalar = javaMain.indexOf("private void lunaFalarEChamarReconhecimentoVoz(final String textoVisual");
        int idxFimLunaFalar = javaMain.indexOf("private void falar(String texto)");
        String corpoLunaFalar = (idxLunaFalar > 0 && idxFimLunaFalar > idxLunaFalar)
                ? javaMain.substring(idxLunaFalar, idxFimLunaFalar)
                : "";
        checar(!corpoLunaFalar.contains("postDelayed"),
                "lunaFalarEChamarReconhecimentoVoz não agenda postDelayed cego para reabrir microfone enquanto TalkBack fala",
                "BUG CRÍTICO: lunaFalarEChamarReconhecimentoVoz ainda usa handlerLuna.postDelayed para reabrir microfone automaticamente!");

        int idxAcionar = javaMain.indexOf("private void acionarAjudaLunaConversacional()");
        int idxFimAcionar = javaMain.indexOf("private void perguntarSeContinuaNoUltimoBarLuna()");
        String corpoAcionar = (idxAcionar > 0 && idxFimAcionar > idxAcionar)
                ? javaMain.substring(idxAcionar, idxFimAcionar)
                : "";
        checar(corpoAcionar.contains("iniciarReconhecimentoVoz(") && !corpoAcionar.contains("lunaFalarEChamarReconhecimentoVoz"),
                "Botão de comando de voz abre o microfone diretamente (padrão push-to-talk de mercado, sem atraso nem loop)",
                "acionarAjudaLunaConversacional ainda enfileira discurso na Live Region + timer antes de abrir o microfone!");
    }

    private static void testarResumoCurtoCardapioNaLiveRegion() {
        System.out.println("\n--- [TDD Voz Ajuda 4] Live Region Concisa (Sem Despejar 16+ Itens do Cardápio em tvResultado) ---");
        MainActivity.Estabelecimento est = criarBarTesteComCardapioCompleto();

        String resumoCurto = MainActivity.construirResumoCurtoCardapioParaPainel(est);
        checar(resumoCurto != null && !resumoCurto.trim().isEmpty(),
                "construirResumoCurtoCardapioParaPainel gera mensagem concisa: \"" + resumoCurto + "\"",
                "construirResumoCurtoCardapioParaPainel retornou vazio!");

        checar(resumoCurto != null && resumoCurto.length() <= 260,
                "Resumo do cardápio para Live Region é conciso (" + (resumoCurto != null ? resumoCurto.length() : 0) + " chars <= 260)",
                "Resumo do cardápio na Live Region está longo demais (" + (resumoCurto != null ? resumoCurto.length() : 0) + " chars > 260)!");

        checar(resumoCurto != null && resumoCurto.contains(est.nome) && resumoCurto.contains("16"),
                "Resumo informa nome do estabelecimento e contagem de itens (" + est.cardapio.size() + ")",
                "Resumo não informa nome do bar e contagem de itens!");

        checar(resumoCurto != null && !resumoCurto.contains("Opção 1:") && !resumoCurto.contains("Item Especial 10"),
                "Resumo NÃO despeja a lista corrida de todos os itens na Live Region",
                "BUG: Resumo ainda despeja itens corridos do cardápio na Live Region!");

        checar(resumoCurto != null && !contemEmoji(resumoCurto),
                "Resumo do cardápio para Live Region possui 0 emojis",
                "Resumo do cardápio ainda contém emojis!");

        String javaMain = lerArquivo("src/br/ufrpe/comandafalada/MainActivity.java");
        int idxConfirmar = javaMain.indexOf("private void mostrarConfirmacaoBarSelecionado(");
        int idxFimConfirmar = javaMain.indexOf("private void executarPedidoConversacionalLuna(");
        String corpoConfirmar = (idxConfirmar > 0 && idxFimConfirmar > idxConfirmar)
                ? javaMain.substring(idxConfirmar, idxFimConfirmar)
                : "";
        checar(corpoConfirmar.contains("construirResumoCurtoCardapioParaPainel") && !corpoConfirmar.contains("Cardápio completo de "),
                "mostrarConfirmacaoBarSelecionado usa resumo curto na Live Region em vez de despejar todos os itens",
                "BUG: mostrarConfirmacaoBarSelecionado ainda despeja todos os itens do cardápio na Live Region tvResultado!");

        int idxFalarCard = javaMain.indexOf("private void falarCardapioCompletoEPerguntarPedido()");
        int idxFimFalarCard = javaMain.indexOf("private void executarConsultaTotalPorVoz()");
        String corpoFalarCard = (idxFalarCard > 0 && idxFimFalarCard > idxFalarCard)
                ? javaMain.substring(idxFalarCard, idxFimFalarCard)
                : "";
        checar(corpoFalarCard.contains("construirResumoCurtoCardapioParaPainel") && !corpoFalarCard.contains("Cardápio completo de "),
                "falarCardapioCompletoEPerguntarPedido usa resumo curto + navegação estruturada sem despejar textão na Live Region",
                "BUG: falarCardapioCompletoEPerguntarPedido ainda despeja todos os itens do cardápio na Live Region tvResultado!");
    }

    private static void testarLiveRegionSemDuplaNotificacaoEDeduplicacao() {
        System.out.println("\n--- [TDD Voz Ajuda 5] Live Region Sem Dupla Notificação (setText único + deduplicação) ---");

        String textoUnico = MainActivity.resolverTextoUnicoPainel("Visual curto", "Falado limpo");
        checar(textoUnico != null && !textoUnico.isEmpty() && !contemEmoji(textoUnico),
                "resolverTextoUnicoPainel gera texto único limpo para a Live Region: \"" + textoUnico + "\"",
                "resolverTextoUnicoPainel retornou valor inválido ou com emoji!");

        checar(!MainActivity.deveAtualizarTextoPainel("Cardápio aberto.", "Cardápio aberto."),
                "Deduplicação impede reanúncio repetido quando o texto da Live Region não mudou",
                "Live Region reanunciaria o mesmo texto repetidamente!");

        checar(MainActivity.deveAtualizarTextoPainel("Cardápio aberto.", "Comandos de voz disponíveis."),
                "Live Region anuncia normalmente quando o texto efetivamente muda",
                "Live Region bloqueou atualização de texto novo!");

        String javaMain = lerArquivo("src/br/ufrpe/comandafalada/MainActivity.java");
        int idxAtualizar = javaMain.indexOf("private void atualizarPainelEFalar(");
        int idxFimAtualizar = javaMain.indexOf("private void lunaFalarEChamarReconhecimentoVoz(final String textoParaFalar");
        String corpoAtualizar = (idxAtualizar > 0 && idxFimAtualizar > idxAtualizar)
                ? javaMain.substring(idxAtualizar, idxFimAtualizar)
                : "";
        checar(corpoAtualizar.contains("deveAtualizarTextoPainel") && !corpoAtualizar.contains("setContentDescription(limparTextoAcessivel"),
                "atualizarPainelEFalar evita mutação dupla (setText + setContentDescription divergente) e aplica deduplicação",
                "BUG: atualizarPainelEFalar ainda chama setText + setContentDescription divergente na Live Region (causa leitura dupla no TalkBack)!");
    }

    private static void testarProtecaoDeFocoNoOnResumeEOnPause() {
        System.out.println("\n--- [TDD Voz Ajuda 6] Proteção de Foco no onResume (Retorno de Voz / Diálogo) e onPause ---");

        // Deve focar apenas na primeira entrada limpa (sem modal, sem retorno de voz, ainda não focado)
        checar(MainActivity.deveFocarPainelNoOnResume(false, false, false),
                "onResume foca o painel na primeira entrada limpa sem modais",
                "onResume não focou o painel na abertura inicial limpa!");

        checar(!MainActivity.deveFocarPainelNoOnResume(true, false, false),
                "onResume NÃO rouba foco quando qualquer diálogo modal (Ajuda, Maps, Cardápio) está aberto",
                "BUG: onResume roubou foco com diálogo modal aberto!");

        checar(!MainActivity.deveFocarPainelNoOnResume(false, true, false),
                "onResume NÃO refoca tvResultado ao retornar do reconhecimento de voz (evita releitura repetida!)",
                "BUG: onResume refocou tvResultado logo após retorno do microfone, repetindo o conteúdo anterior!");

        checar(!MainActivity.deveFocarPainelNoOnResume(false, false, true),
                "onResume NÃO força releitura repetida do painel quando o foco inicial já ocorreu na sessão",
                "BUG: onResume continua repetindo a leitura do painel a cada retorno de tela!");

        String javaMain = lerArquivo("src/br/ufrpe/comandafalada/MainActivity.java");
        checar(javaMain.contains("protected void onPause()"),
                "MainActivity implementa onPause() para cancelar callbacks pendentes ao sair para microfone/outro app",
                "MainActivity não implementa onPause() para cancelar callbacks pendentes!");
    }

    private static void testarDialogoAjudaSemConflitoDeLiveRegionNemEmojis() {
        System.out.println("\n--- [TDD Voz Ajuda 7] Conteúdo Limpo do Diálogo de Ajuda (Zero Emojis / Ação Explícita) ---");

        String[] itensAjuda = MainActivity.obterComandosAjudaVoz();
        checar(itensAjuda != null && itensAjuda.length >= 6,
                "Diálogo de ajuda fornece " + (itensAjuda != null ? itensAjuda.length : 0) + " comandos claros de exemplo",
                "Lista de comandos de ajuda está vazia ou incompleta!");

        boolean todosLimpos = true;
        if (itensAjuda != null) {
            for (String item : itensAjuda) {
                if (item == null || item.trim().isEmpty() || contemEmoji(item)) {
                    todosLimpos = false;
                }
            }
        }
        checar(todosLimpos,
                "100% dos itens do diálogo de ajuda possuem texto limpo sem emojis para o TalkBack",
                "Itens do diálogo de ajuda contêm emojis ou texto vazio!");

        String javaMain = lerArquivo("src/br/ufrpe/comandafalada/MainActivity.java");
        int idxAjuda = javaMain.indexOf("private void exibirDialogoAjudaVoz(");
        int idxFimAjuda = javaMain.indexOf("private List<ItemCardapio> encontrarItensNaFrase(");
        String corpoAjuda = (idxAjuda > 0 && idxFimAjuda > idxAjuda)
                ? javaMain.substring(idxAjuda, idxFimAjuda)
                : "";
        checar(corpoAjuda.contains("dialogoModalAtivo"),
                "exibirDialogoAjudaVoz registra o diálogo em dialogoModalAtivo para proteger o foco do TalkBack",
                "exibirDialogoAjudaVoz não registra o diálogo em dialogoModalAtivo!");
    }

    private static void testarComandoVozVoltarTelaInicialEFechar() {
        System.out.println("\n--- [TDD Voz Ajuda 8] Comando de Voz Fechar e Voltar para a Tela Inicial ---");
        MainActivity.Estabelecimento est = criarBarTesteComCardapioCompleto();

        String[] frasesVoltar = new String[]{
                "Fechar",
                "Voltar para a tela inicial",
                "Fechar cardápio",
                "Fechar pagamento",
                "Voltar ao início"
        };
        for (int i = 0; i < frasesVoltar.length; i++) {
            ProcessadorComandosVoz.ResultadoComando r = ProcessadorComandosVoz.processar(frasesVoltar[i], est, 0, false);
            checar(r.acao == ProcessadorComandosVoz.TipoAcao.VOLTAR_TELA_INICIAL,
                    "NLP reconhece \"" + frasesVoltar[i] + "\" como VOLTAR_TELA_INICIAL",
                    "NLP não reconheceu \"" + frasesVoltar[i] + "\" como VOLTAR_TELA_INICIAL (retornou " + r.acao + ")!");
        }

        ProcessadorComandosVoz.ResultadoComando fecharConta = ProcessadorComandosVoz.processar("Fechar a conta", est, 0, false);
        checar(fecharConta.acao == ProcessadorComandosVoz.TipoAcao.PAGAR_PIX,
                "NLP preserva \"Fechar a conta\" como PAGAR_PIX (sem conflito com botão Fechar)",
                "REGRESSÃO: \"Fechar a conta\" deixou de ser PAGAR_PIX e retornou " + fecharConta.acao + "!");
    }
}
