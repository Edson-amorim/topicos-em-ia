package br.ufrpe.comandafalada;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Suíte TDD para o bug relatado:
 * Passos para reproduzir:
 * 1. Abrir o app;
 * 2. Acessar um estabelecimento em São Lourenço da Mata;
 * Resultado incorreto anterior: o app aparentava/exibia o cardápio do estabelecimento anterior.
 *
 * Valida:
 * 1. Cada estabelecimento de São Lourenço da Mata possui cardápio próprio e distinto (sem clones idênticos);
 * 2. Especialidades no topo do cardápio são coerentes com o perfil de cada estabelecimento (Peixaria, Burguer, Pastelaria, Bistrô, etc.);
 * 3. Ao buscar/filtrar bares em São Lourenço da Mata, o estabelecimento selecionado é atualizado para a nova cidade (não fica preso no estabelecimento anterior);
 * 4. Busca textual prioriza a cidade ativa (São Lourenço da Mata) em vez de retornar estabelecimento anterior de Recife;
 * 5. Compartilhamento do Google Maps para um local em São Lourenço da Mata não abre estabelecimento de outra cidade;
 * 6. Callback assíncrono de GPS não sobrescreve estabelecimento já escolhido manualmente pelo usuário, e trocar de bar limpa comanda anterior quando solicitado;
 * 7. Banco SQLite incrementa versão (>= 3) para recarregar os cardápios únicos nos aparelhos já instalados.
 */
public class CardapioEstabelecimentoTddTest {

    private static int totalTestes = 0;
    private static int sucessos = 0;
    private static final List<String> falhas = new ArrayList<String>();

    public static void main(String[] args) {
        System.out.println("================================================================================");
        System.out.println(">>> INICIANDO SUÍTE TDD: CARDÁPIO ÚNICO E SELEÇÃO EM SÃO LOURENÇO DA MATA");
        System.out.println("================================================================================");

        testarCardapiosUnicosEmSaoLourencoDaMata();
        testarCoerenciaEspecializadaDeCardapiosPorPerfil();
        testarTrocaDeEstabelecimentoAoFiltrarSaoLourencoDaMata();
        testarBuscaPriorizaCidadeAtivaSaoLourencoDaMata();
        testarMapsNaoAbreEstabelecimentoDeOutraCidade();
        testarProtecaoSelecaoManualContraGpsELimpezaComanda();
        testarVersaoBancoDadosParaMigracaoDeCardapios();

        System.out.println("\n================================================================================");
        System.out.printf(">>> RELATÓRIO TDD: %d/%d TESTES APROVADOS (%d FALHAS)\n",
                sucessos, totalTestes, falhas.size());
        System.out.println("================================================================================");

        if (!falhas.isEmpty()) {
            System.err.println("\n[RED - FALHAS DETECTADAS NO TDD]:");
            for (int i = 0; i < falhas.size(); i++) {
                System.err.println("  " + (i + 1) + ". " + falhas.get(i));
            }
            System.exit(1);
        } else {
            System.out.println("\n>>> [GREEN] TODOS OS TESTES TDD APROVADOS!");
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

    private static String assinaturaTopoCardapio(MainActivity.Estabelecimento est, int qtdItens) {
        StringBuilder sb = new StringBuilder();
        int limite = Math.min(qtdItens, est.cardapio.size());
        for (int i = 0; i < limite; i++) {
            MainActivity.ItemCardapio it = est.cardapio.get(i);
            sb.append(MainActivity.normalizarTexto(it.nome))
                    .append("|")
                    .append(it.precoCentavos)
                    .append(";");
        }
        return sb.toString();
    }

    private static List<MainActivity.Estabelecimento> criarCatalogoComRecifeESaoLourenco() {
        MainActivity.EstadoInfo stPe = new MainActivity.EstadoInfo(
                "Pernambuco", "PE", "Recife", "Nordeste", -8.0617, -34.8711,
                "Recife", "São Lourenço da Mata", "Olinda", "Caruaru"
        );
        List<MainActivity.Estabelecimento> catalogo = new ArrayList<MainActivity.Estabelecimento>();

        MainActivity.Estabelecimento barRecife = new MainActivity.Estabelecimento(
                "bar_cais_antigo",
                "Bar Cais do Sertão & Chopp",
                "Bar & Petiscaria",
                "Nordeste", "Pernambuco", "PE", "Recife", "Recife Antigo",
                "pix@barcaisdosertao.com.br",
                -8.0617, -34.8711, 58, "Baixo (Confortável)",
                "Música instrumental ambiente baixa",
                "Calçada acessível"
        );
        barRecife.cardapio.add(new MainActivity.ItemCardapio("cais_caldinho", "Caldinho de Feijão", "Entrada", 1200, "caldinho", "feijao"));
        barRecife.cardapio.add(new MainActivity.ItemCardapio("cais_suco", "Suco de Laranja Natural", "Bebida", 1000, "suco", "laranja"));
        MainActivity.completarCardapioDoEstabelecimento(barRecife);
        catalogo.add(barRecife);

        MainActivity.Estabelecimento restRecife = new MainActivity.Estabelecimento(
                "rest_sabor_recife",
                "Restaurante Sabor da Terra Regional de Recife",
                "Restaurantes, Bistrôs e Self-Service",
                "Nordeste", "Pernambuco", "PE", "Recife", "Graças",
                "pix@saborrecife.com.br",
                -8.0400, -34.9000, 52, "Silencioso",
                "Ambiente calmo",
                "Acesso térreo"
        );
        MainActivity.completarCardapioDoEstabelecimento(restRecife);
        catalogo.add(restRecife);

        MainActivity.Estabelecimento arenaSlm = new MainActivity.Estabelecimento(
                "boteco_arena_grill_slm",
                "Boteco & Restaurante Arena Grill",
                "Bar & Petiscaria",
                "Nordeste", "Pernambuco", "PE", "São Lourenço da Mata", "Penedo / Perto da Arena",
                "pix@arenagrillslm.com.br",
                -8.0089, -35.0181, 58, "Baixo (Confortável)",
                "Ambiente climatizado e MPB acústica suave",
                "Rampa com piso antiderrapante"
        );
        arenaSlm.cardapio.add(new MainActivity.ItemCardapio("slm_picanha", "Picanha na Chapa com Queijo Coalho", "Prato Principal", 5600, "picanha", "carne", "queijo"));
        arenaSlm.cardapio.add(new MainActivity.ItemCardapio("slm_caldinho", "Caldinho de Feijão com Ovo de Codorna", "Entrada", 1200, "caldinho", "feijao"));
        arenaSlm.cardapio.add(new MainActivity.ItemCardapio("slm_isca", "Isca de Frango Empanada com Molho da Casa", "Petisco", 2800, "isca", "frango"));
        MainActivity.completarCardapioDoEstabelecimento(arenaSlm);
        catalogo.add(arenaSlm);

        MainActivity.popularEcossistemaCompletoNaLista(stPe, "São Lourenço da Mata", catalogo, null);
        return catalogo;
    }

    // TDD 1: Nenhum par de estabelecimentos em São Lourenço da Mata pode ter cardápio clonado/idêntico
    private static void testarCardapiosUnicosEmSaoLourencoDaMata() {
        System.out.println("\n--- [TDD 1] Unicidade de Cardápios em São Lourenço da Mata ---");
        List<MainActivity.Estabelecimento> catalogo = criarCatalogoComRecifeESaoLourenco();

        String normSlm = MainActivity.normalizarTexto("São Lourenço da Mata");
        List<MainActivity.Estabelecimento> locaisSlm = new ArrayList<MainActivity.Estabelecimento>();
        for (MainActivity.Estabelecimento e : catalogo) {
            if (MainActivity.normalizarTexto(e.cidade).equals(normSlm)) {
                locaisSlm.add(e);
            }
        }

        checar(locaisSlm.size() >= 24,
                "São Lourenço da Mata possui " + locaisSlm.size() + " estabelecimentos carregados",
                "São Lourenço da Mata possui menos de 24 estabelecimentos (" + locaisSlm.size() + ")");

        Map<String, String> assinaturasVistas = new HashMap<String, String>();
        int duplicados = 0;
        String primeiroConflito = "";

        for (MainActivity.Estabelecimento est : locaisSlm) {
            checar(est.cardapio.size() >= 12,
                    est.nome + " possui cardápio completo (" + est.cardapio.size() + " itens)",
                    est.nome + " possui menos de 12 itens (" + est.cardapio.size() + ")");

            String assinatura = assinaturaTopoCardapio(est, 5);
            if (assinaturasVistas.containsKey(assinatura)) {
                duplicados++;
                if (primeiroConflito.isEmpty()) {
                    primeiroConflito = "'" + est.nome + "' possui cardápio idêntico ao de '" + assinaturasVistas.get(assinatura) + "'";
                }
            } else {
                assinaturasVistas.put(assinatura, est.nome);
            }
        }

        checar(duplicados == 0,
                "Todos os " + locaisSlm.size() + " estabelecimentos de São Lourenço da Mata possuem cardápios distintos no topo (0 clones)",
                "Detectados " + duplicados + " estabelecimentos com cardápio clonado em São Lourenço da Mata! Ex.: " + primeiroConflito);
    }

    // TDD 2: Coerência especializada por perfil (Peixaria, Burguer, Pastelaria, Bistrô, etc.)
    private static void testarCoerenciaEspecializadaDeCardapiosPorPerfil() {
        System.out.println("\n--- [TDD 2] Coerência Especializada dos Cardápios por Perfil ---");
        List<MainActivity.Estabelecimento> catalogo = criarCatalogoComRecifeESaoLourenco();

        MainActivity.Estabelecimento peixaria = null;
        MainActivity.Estabelecimento burguer = null;
        MainActivity.Estabelecimento pastelaria = null;
        MainActivity.Estabelecimento bistro = null;
        MainActivity.Estabelecimento boteco = null;

        for (MainActivity.Estabelecimento e : catalogo) {
            if (!MainActivity.normalizarTexto(e.cidade).equals(MainActivity.normalizarTexto("São Lourenço da Mata"))) continue;
            String n = MainActivity.normalizarTexto(e.nome);
            if (n.contains("peixaria")) peixaria = e;
            if (n.contains("burguer na brasa")) burguer = e;
            if (n.contains("pastelaria")) pastelaria = e;
            if (n.contains("bistro das artes")) bistro = e;
            if (n.contains("boteco") && n.contains("tradicao")) boteco = e;
        }

        checar(peixaria != null && !peixaria.cardapio.isEmpty() &&
                        (MainActivity.normalizarTexto(peixaria.cardapio.get(0).nome).contains("peixe") ||
                                MainActivity.normalizarTexto(peixaria.cardapio.get(0).nome).contains("camarao") ||
                                MainActivity.normalizarTexto(peixaria.cardapio.get(0).nome).contains("moqueca") ||
                                MainActivity.normalizarTexto(peixaria.cardapio.get(0).nome).contains("tilapia")),
                "Peixaria em São Lourenço da Mata abre cardápio com especialidade de peixe/frutos do mar",
                "Peixaria abriu com prato incompatível: " + (peixaria != null && !peixaria.cardapio.isEmpty() ? peixaria.cardapio.get(0).nome : "null"));

        checar(burguer != null && !burguer.cardapio.isEmpty() &&
                        (MainActivity.normalizarTexto(burguer.cardapio.get(0).nome).contains("hamburguer") ||
                                MainActivity.normalizarTexto(burguer.cardapio.get(0).nome).contains("burger") ||
                                MainActivity.normalizarTexto(burguer.cardapio.get(0).nome).contains("smash")),
                "Hamburgueria em São Lourenço da Mata abre cardápio com hambúrguer artesanal",
                "Hamburgueria abriu com prato clonado da pizzaria: " + (burguer != null && !burguer.cardapio.isEmpty() ? burguer.cardapio.get(0).nome : "null"));

        checar(pastelaria != null && !pastelaria.cardapio.isEmpty() &&
                        MainActivity.normalizarTexto(pastelaria.cardapio.get(0).nome).contains("pastel"),
                "Pastelaria em São Lourenço da Mata abre cardápio com pastéis",
                "Pastelaria abriu com prato incompatível: " + (pastelaria != null && !pastelaria.cardapio.isEmpty() ? pastelaria.cardapio.get(0).nome : "null"));

        checar(bistro != null && boteco != null &&
                        !assinaturaTopoCardapio(bistro, 3).equals(assinaturaTopoCardapio(boteco, 3)),
                "Bistrô Gourmet e Boteco Tradição em São Lourenço da Mata têm cardápios diferentes",
                "Bistrô Gourmet e Boteco Tradição ainda possuem cardápios idênticos!");
    }

    // TDD 3: Ao filtrar/buscar estabelecimentos em São Lourenço da Mata, seleção não pode ficar no bar anterior
    private static void testarTrocaDeEstabelecimentoAoFiltrarSaoLourencoDaMata() {
        System.out.println("\n--- [TDD 3] Atualização da Seleção de Estabelecimento ao Mudar para São Lourenço da Mata ---");
        List<MainActivity.Estabelecimento> catalogo = criarCatalogoComRecifeESaoLourenco();

        MainActivity.Estabelecimento barAnteriorRecife = catalogo.get(0); // Bar Cais do Sertão (Recife)
        List<MainActivity.Estabelecimento> listaSlm = new ArrayList<MainActivity.Estabelecimento>();
        for (MainActivity.Estabelecimento e : catalogo) {
            if (MainActivity.normalizarTexto(e.cidade).equals(MainActivity.normalizarTexto("São Lourenço da Mata"))) {
                listaSlm.add(e);
            }
        }

        MainActivity.Estabelecimento selecionadoAposFiltro =
                MainActivity.resolverEstabelecimentoAposFiltroCidade(barAnteriorRecife, listaSlm);

        checar(selecionadoAposFiltro != null &&
                        MainActivity.normalizarTexto(selecionadoAposFiltro.cidade).equals(MainActivity.normalizarTexto("São Lourenço da Mata")),
                "Após filtrar São Lourenço da Mata, estabelecimento selecionado muda para São Lourenço da Mata: " +
                        (selecionadoAposFiltro != null ? selecionadoAposFiltro.nome : "null"),
                "Bug reproduzido: após filtrar São Lourenço da Mata, seleção continuou no bar anterior (" +
                        (selecionadoAposFiltro != null ? selecionadoAposFiltro.nome + " - " + selecionadoAposFiltro.cidade : "null") + ")");

        // Se o estabelecimento atual JÁ pertence à lista filtrada de São Lourenço da Mata, deve preservá-lo
        MainActivity.Estabelecimento escolhidoEmSlm = listaSlm.get(3);
        MainActivity.Estabelecimento mantido =
                MainActivity.resolverEstabelecimentoAposFiltroCidade(escolhidoEmSlm, listaSlm);
        checar(mantido == escolhidoEmSlm,
                "Quando o estabelecimento atual já pertence à cidade filtrada, sua seleção é preservada",
                "Estabelecimento já pertencente à cidade foi trocado indevidamente");
    }

    // TDD 4: Busca textual prioriza a cidade ativa (São Lourenço da Mata)
    private static void testarBuscaPriorizaCidadeAtivaSaoLourencoDaMata() {
        System.out.println("\n--- [TDD 4] Busca Textual Prioriza São Lourenço da Mata sobre Bar Anterior de Recife ---");
        List<MainActivity.Estabelecimento> catalogo = criarCatalogoComRecifeESaoLourenco();

        MainActivity.Estabelecimento encontrado = MainActivity.buscarMelhorEstabelecimentoPorConsulta(
                catalogo,
                "Restaurante Sabor da Terra",
                "São Lourenço da Mata",
                "PE"
        );

        checar(encontrado != null &&
                        MainActivity.normalizarTexto(encontrado.cidade).equals(MainActivity.normalizarTexto("São Lourenço da Mata")),
                "Busca por 'Restaurante Sabor da Terra' com filtro em São Lourenço da Mata retornou local de São Lourenço da Mata",
                "Bug reproduzido: busca retornou estabelecimento de outra cidade (" +
                        (encontrado != null ? encontrado.nome + " - " + encontrado.cidade : "null") + ")");
    }

    // TDD 5: Compartilhamento do Google Maps em São Lourenço da Mata nunca retorna estabelecimento de Recife
    private static void testarMapsNaoAbreEstabelecimentoDeOutraCidade() {
        System.out.println("\n--- [TDD 5] Compartilhamento Maps em São Lourenço da Mata Não Abre Bar de Outra Cidade ---");
        List<MainActivity.Estabelecimento> catalogo = criarCatalogoComRecifeESaoLourenco();

        // Simula local compartilhado de São Lourenço da Mata com nome semelhante a um local de Recife ("Bar Cais do Sertão")
        MainActivity.DadosBarMaps dadosMapsSlm = new MainActivity.DadosBarMaps(
                "Bar Cais do Sertão",
                "Centro, São Lourenço da Mata - PE",
                "São Lourenço da Mata",
                "PE",
                true
        );

        MainActivity.Estabelecimento encontrado = MainActivity.buscarEstabelecimentoParaMaps(catalogo, dadosMapsSlm);

        checar(encontrado == null ||
                        MainActivity.normalizarTexto(encontrado.cidade).equals(MainActivity.normalizarTexto("São Lourenço da Mata")),
                "Compartilhamento Maps de São Lourenço da Mata não associou indevidamente ao bar homônimo de Recife",
                "Bug reproduzido: Maps em São Lourenço da Mata abriu estabelecimento de outra cidade (" +
                        (encontrado != null ? encontrado.nome + " - " + encontrado.cidade : "null") + ")");
    }

    // TDD 6: GPS assíncrono não sobrescreve escolha manual e limparComandaAnterior é respeitado
    private static void testarProtecaoSelecaoManualContraGpsELimpezaComanda() {
        System.out.println("\n--- [TDD 6] Proteção Contra Sobrescrita por GPS e Limpeza de Comanda ---");

        boolean sobrescreveAposEscolhaManual = MainActivity.deveSobrescreverSelecaoPorLocalizacao(true, false);
        checar(!sobrescreveAposEscolhaManual,
                "GPS em segundo plano NÃO sobrescreve estabelecimento já escolhido manualmente pelo usuário",
                "Bug reproduzido: GPS automático sobrescrevia o estabelecimento já escolhido pelo usuário");

        boolean sobrescreveQuandoUsuarioPedeGps = MainActivity.deveSobrescreverSelecaoPorLocalizacao(true, true);
        checar(sobrescreveQuandoUsuarioPedeGps,
                "Quando o usuário toca explicitamente em atualizar localização (interativo=true), a seleção pode atualizar",
                "Atualização interativa de GPS foi bloqueada indevidamente");

        boolean carregaComandaAntigaQuandoLimparTrue = MainActivity.deveCarregarComandaSalvaAoSelecionar(true);
        checar(!carregaComandaAntigaQuandoLimparTrue,
                "Ao acessar novo estabelecimento com limparComandaAnterior=true, comanda inicia zerada sem recarregar itens antigos",
                "Bug reproduzido: selecionarEstabelecimento ignorava limparComandaAnterior=true");
    }

    // TDD 7: Versão do SQLite incrementada para forçar atualização dos cardápios únicos
    private static void testarVersaoBancoDadosParaMigracaoDeCardapios() {
        System.out.println("\n--- [TDD 7] Versão do Banco SQLite para Migração de Cardápios Únicos ---");
        checar(ComandaBancoDadosHelper.VERSAO_BANCO >= 3,
                "ComandaBancoDadosHelper.VERSAO_BANCO atualizada para " + ComandaBancoDadosHelper.VERSAO_BANCO + " (>= 3)",
                "VERSAO_BANCO ainda está em " + ComandaBancoDadosHelper.VERSAO_BANCO + "; aparelhos existentes manteriam cardápios clonados em cache");
    }
}
