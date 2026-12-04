package br.ufrpe.comandafalada;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Módulo de acessibilidade nativa Android (TalkBack / WCAG 2.1 AAA) e formatação de interface
 * do Comanda Falada. Centraliza regras de foco, Live Region limpa/deduplicada, comandos de ajuda,
 * cores de conforto acústico, subcabeçalhos do cardápio, barra inferior fixa e cartão GPS/senha.
 */
public final class AcessibilidadeTalkBackHelper {

    private AcessibilidadeTalkBackHelper() {
    }

    public static String obterTituloPopupAvisoGoogleMaps() {
        return "Aviso sobre os Cardápios";
    }

    public static String obterMensagemPopupAvisoGoogleMaps() {
        return "O Comanda Falada só tem acesso a cardápios de estabelecimentos disponíveis no Google Maps. " +
                "Escolha um local integrado ao Google Maps ou compartilhe o estabelecimento diretamente pelo aplicativo Google Maps.";
    }

    public static boolean deveExibirPopupAvisoGoogleMaps(boolean jaExibidoNaSessao, boolean veioDeIntentGoogleMaps) {
        return !jaExibidoNaSessao && !veioDeIntentGoogleMaps;
    }

    public static boolean deveFocarPainelNoOnResume(boolean popupAvisoAberto) {
        return !popupAvisoAberto;
    }

    public static boolean deveFocarPainelNoOnResume(boolean algumDialogoModalAberto, boolean retornandoDeComandoVoz, boolean painelJaFocadoNaSessao) {
        return !algumDialogoModalAberto && !retornandoDeComandoVoz && !painelJaFocadoNaSessao;
    }

    public static boolean deveReabrirMicrofoneAutomaticamente() {
        return false;
    }

    public static String obterNomeEstabelecimentoSeguro(MainActivity.Estabelecimento est) {
        if (est != null && est.nome != null && !est.nome.trim().isEmpty()) {
            return est.nome;
        }
        return "Estabelecimento";
    }

    public static String construirResumoCurtoCardapioParaPainel(MainActivity.Estabelecimento est) {
        if (est == null) {
            return "Nenhum estabelecimento selecionado. Escolha um local na lista ou toque em Falar com a Luna.";
        }
        String nome = obterNomeEstabelecimentoSeguro(est);
        int totalItens = est.cardapio != null ? est.cardapio.size() : 0;
        List<String> categorias = new ArrayList<String>();
        if (est.cardapio != null) {
            for (int i = 0; i < est.cardapio.size(); i++) {
                String cat = est.cardapio.get(i).categoria;
                if (cat != null && !cat.trim().isEmpty() && !categorias.contains(cat.trim())) {
                    categorias.add(cat.trim());
                }
            }
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Cardápio de ").append(nome)
                .append(" aberto com ").append(totalItens).append(totalItens == 1 ? " item" : " itens");
        if (!categorias.isEmpty()) {
            sb.append(" (");
            int limiteCat = Math.min(4, categorias.size());
            for (int i = 0; i < limiteCat; i++) {
                sb.append(categorias.get(i));
                if (i < limiteCat - 1) sb.append(", ");
            }
            sb.append(")");
        }
        sb.append(". Navegue pela seção Cardápio abaixo ou toque no botão de voz para pedir.");
        return ComandaPixUtilitarios.limparTextoAcessivel(sb.toString());
    }

    public static String resolverTextoUnicoPainel(String textoVisual, String textoFalado) {
        String faladoLimpo = ComandaPixUtilitarios.limparTextoAcessivel(textoFalado);
        String visualLimpo = ComandaPixUtilitarios.limparTextoAcessivel(textoVisual);
        if (!faladoLimpo.isEmpty()) {
            return faladoLimpo;
        }
        return visualLimpo;
    }

    public static boolean deveAtualizarTextoPainel(String textoAnterior, String novoTexto) {
        if (novoTexto == null || novoTexto.trim().isEmpty()) {
            return false;
        }
        if (textoAnterior == null) {
            return true;
        }
        return !textoAnterior.trim().equals(novoTexto.trim());
    }

    public static String[] obterComandosAjudaVoz() {
        return new String[]{
                "1. Pedir itens: diga Quero duas coxinhas e uma cerveja",
                "2. Remover item: diga Tirar uma cerveja da comanda",
                "3. Consultar conta: diga Quanto está dando a conta",
                "4. Taxa de 10%: diga Adicionar os 10% ou Tirar os 10%",
                "5. Filtro acústico: diga Filtrar bares com conforto acústico",
                "6. Pagamento Pix: diga Pagar com Pix, Ler QR Code Pix ou Conferir Pix colado",
                "7. Chave Pix e Divisão: diga Informar chave Pix ou Dividir conta por 3 pessoas",
                "8. Rota no mapa: diga Abrir rota no Google Maps até o bar",
                "9. Explorar opções: diga Ver pratos ou navegue pela seção Cardápio",
                "10. Histórico: diga Salvar no histórico ou Ouvir histórico",
                "11. Localização e bares: diga Minha localização, Listar bares ou nome da cidade",
                "12. Limpar comanda: diga Limpar todos os itens da comanda",
                "13. Voltar ao início: diga Fechar ou Voltar para a tela inicial"
        };
    }

    public static String formatarMensagemVoltaTelaInicial(String nomeLocal) {
        if (nomeLocal != null && !nomeLocal.trim().isEmpty() && !"Estabelecimento".equalsIgnoreCase(nomeLocal.trim())) {
            return ComandaPixUtilitarios.limparTextoAcessivel(
                    "Você voltou para a tela inicial do Comanda Falada. Local selecionado: " + nomeLocal.trim() + "."
            );
        }
        return "Você voltou para a tela inicial do Comanda Falada.";
    }

    public static String formatarResumoBarraInferior(int totalItens, int totalCentavos, int tetoCentavos) {
        int qtdSegura = Math.max(0, totalItens);
        int centavosSeguro = Math.max(0, totalCentavos);
        String rotuloItens = qtdSegura == 1 ? "1 item" : (qtdSegura + " itens");
        String valorFmt = ComandaPixUtilitarios.formatarMoedaCentavos(centavosSeguro);
        if (qtdSegura > 0 && tetoCentavos > 0 && centavosSeguro > tetoCentavos) {
            return "Comanda: " + rotuloItens + " • " + valorFmt + " (Acima do teto)";
        }
        return "Comanda: " + rotuloItens + " • " + valorFmt;
    }

    public static String obterCorHexConfortoAcustico(int decibeis) {
        if (decibeis <= 62) {
            return "#166534"; // Verde AAA (7.13:1) - Conforto acústico silencioso
        } else if (decibeis <= 74) {
            return "#92400E"; // Âmbar escuro AAA (7.08:1) - Som moderado
        } else {
            return "#991B1B"; // Vermelho escuro AAA (8.09:1) - Ambiente agitado
        }
    }

    public static String formatarCabecalhoCategoriaCardapio(String categoria, int qtdItens) {
        String catLimpa = (categoria == null || categoria.trim().isEmpty()) ? "Cardápio" : categoria.trim();
        int qtdSegura = Math.max(0, qtdItens);
        String contagem = qtdSegura == 1 ? "1 item" : (qtdSegura + " itens");
        return catLimpa.toUpperCase(new Locale("pt", "BR")) + " (" + contagem + ")";
    }

    public static String formatarCartaoChegadaGpsSenha(int totalItens, String senhaCurta, boolean preparoLiberadoGps, String nomeLocal) {
        String localSeguro = (nomeLocal == null || nomeLocal.trim().isEmpty()) ? "estabelecimento escolhido" : nomeLocal.trim();
        String senhaSegura = (senhaCurta == null || senhaCurta.trim().isEmpty()) ? "0000" : senhaCurta.trim();
        if (totalItens <= 0) {
            return "Pedido Antecipado (Antes de Sair): Monte sua comanda para gerar sua Senha Curta e liberar o preparo na chegada pelo GPS, sem QR Code e sem fila.";
        }
        if (preparoLiberadoGps) {
            return "Chegada GPS confirmada em " + localSeguro + " • Preparo liberado. Senha Curta na Mesa: " + senhaSegura + " (informe ao garçom, sem QR Code e sem fila).";
        }
        return "Senha Curta na Mesa: " + senhaSegura + " • Pedido Antecipado pronto em " + localSeguro + ". Ao chegar, libere o preparo pelo GPS sem QR Code e sem fila.";
    }

    public static String formatarSeloConfortoEstabelecimento(int decibeis, String nivelRuido) {
        String nivelSeguro = (nivelRuido == null || nivelRuido.trim().isEmpty()) ? "Moderado" : nivelRuido.trim();
        return "Selo Conforto Acústico: " + nivelSeguro + " (" + decibeis + " dB) • Sem QR Code / GPS";
    }

    public static String[] obterOpcoesSimulacaoBanco() {
        return new String[]{
                "Nubank (com 10%)",
                "Banco Inter (sem 10%)",
                "Caixa Econômica / Caixa Tem",
                "Itaú",
                "Bradesco",
                "Banco do Brasil",
                "PicPay / Mercado Pago",
                "Adicionar 10% do garçom",
                "Tirar 10% do garçom",
                "Cancelar e pagar depois"
        };
    }

    public static String[] obterFrasesSimulacaoBusca() {
        return new String[]{
                "Quero um bar no Recife Antigo em Pernambuco com música baixa",
                "Localizar bar no Alto da Sé em Olinda",
                "Buscar bar em Caruaru no Alto do Moura",
                "Localizar Bar do Cuscuz em Campina Grande na Paraíba",
                "Buscar bar na Vila Madalena em São Paulo",
                "Localizar restaurante na Estação das Docas em Belém do Pará"
        };
    }

    public static String[] obterFrasesSimulacaoPedido() {
        return new String[]{
                "Quero um caldinho de feijão e um suco de laranja natural",
                "Me vê dois chopes gelados e uma macaxeira frita com queijo coalho",
                "Adicionar o prato principal do cardápio e um suco natural",
                "Quero uma porção de entrada e dois chopes gelados"
        };
    }

    public static String[] obterFrasesSimulacaoUniversal() {
        return new String[]{
                "Quero duas coxinhas e uma cerveja gelada",
                "Tirar uma cerveja da minha comanda",
                "Quanto tá dando a conta com os 10%?",
                "Adicionar os 10% de taxa de serviço",
                "Tirar a taxa de 10% do garçom",
                "Filtrar bares com conforto acústico (silenciosos)",
                "Filtrar bares animados com som e música ao vivo",
                "Mostrar bares com todos os níveis de som",
                "Gerar Pix e abrir o aplicativo do Nubank",
                "Abrir rota no Google Maps até este restaurante",
                "Abrir cardápio completo deste bar",
                "Salvar esta comanda no histórico do SQLite",
                "Ouvir histórico de comandas salvas no banco",
                "Localizar Bar do Cuscuz em Campina Grande",
                "Limpar todos os itens da comanda",
                "Ajuda com comandos de voz"
        };
    }

    public static boolean ehAfirmacao(String texto) {
        if (texto == null || texto.trim().isEmpty()) return false;
        String n = " " + ComandaPixUtilitarios.normalizarTexto(texto) + " ";
        return n.contains(" sim ") || n.contains(" quero ") || n.contains(" pode ") ||
                n.contains(" quanto ") || n.contains(" pagar ") || n.contains(" com certeza ") ||
                n.contains(" claro ") || n.contains(" por favor ") || n.contains(" bora ") ||
                n.contains(" vamos ") || n.contains(" me diga ") || n.contains(" fale ") ||
                n.contains(" ok ") || n.contains(" positivo ");
    }

    public static boolean ehNegacao(String texto) {
        if (texto == null || texto.trim().isEmpty()) return false;
        String n = " " + ComandaPixUtilitarios.normalizarTexto(texto) + " ";
        return n.contains(" nao ") || n.contains(" depois ") || n.contains(" agora nao ") ||
                n.contains(" ainda nao ") || n.contains(" deixa ") || n.contains(" cancelar ") ||
                n.contains(" negativo ");
    }

    public static boolean ehIntencaoDeBuscaOuFiltroBares(String textoNorm) {
        if (textoNorm == null || textoNorm.trim().isEmpty()) return false;
        String t = " " + textoNorm.trim().toLowerCase(Locale.ROOT) + " ";

        if (t.contains(" procure ") || t.contains(" procurar ") ||
            t.contains(" proculre ") || t.contains(" proculrar ") ||
            t.contains(" busca ") || t.contains(" buscar ") || t.contains(" busque ") ||
            t.contains(" localizar ") || t.contains(" localize ") ||
            t.contains(" pesquisar ") || t.contains(" pesquise ") ||
            t.contains(" filtrar ") || t.contains(" filtre ") ||
            t.contains(" achar ") || t.contains(" ache ") ||
            t.contains(" encontrar ") || t.contains(" encontre ") ||
            t.contains(" listar ") || t.contains(" liste ") ||
            t.contains(" quais ") || t.contains(" quais sao ") ||
            t.contains(" ver ") || t.contains(" mostrar ") ||
            t.contains(" tem bar ") || t.contains(" tem ba ") || t.contains(" tem bares ")) {
            return true;
        }

        if ((t.contains(" bar ") || t.contains(" ba ") || t.contains(" bares ") || t.contains(" boteco ") || t.contains(" restaurante ")) &&
            (t.contains(" em ") || t.contains(" no ") || t.contains(" na ") || t.contains(" de "))) {
            return true;
        }

        MainActivity.EstadoInfo st = CatalogoEstabelecimentosRepositorio.detectarEstadoNoTexto(textoNorm);
        String cid = CatalogoEstabelecimentosRepositorio.detectarCidadeNoTexto(textoNorm, st);
        return cid != null && (textoNorm.trim().equalsIgnoreCase(ComandaPixUtilitarios.normalizarTexto(cid))
                || t.contains(" bar ") || t.contains(" ba "));
    }
}
