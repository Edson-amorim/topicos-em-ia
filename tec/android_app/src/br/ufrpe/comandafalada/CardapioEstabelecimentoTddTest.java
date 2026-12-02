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
        testarAuditoriaMultiCidadeEmTodasRegioesDoBrasil();
        testarEstabelecimentosDinamicosEMapsNaoClonamCardapio();
        testarTrocaEntreCidadesMantemCardapioDistintoEComandaZerada();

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

    // TDD 8: Auditoria completa em múltiplas cidades de todas as 5 regiões do Brasil
    private static void testarAuditoriaMultiCidadeEmTodasRegioesDoBrasil() {
        System.out.println("\n--- [TDD 8] Auditoria Multi-Cidade (5 Regiões do Brasil) ---");

        MainActivity.EstadoInfo stPe = new MainActivity.EstadoInfo("Pernambuco", "PE", "Recife", "Nordeste", -8.0617, -34.8711);
        MainActivity.EstadoInfo stPb = new MainActivity.EstadoInfo("Paraíba", "PB", "João Pessoa", "Nordeste", -7.1195, -34.8450);
        MainActivity.EstadoInfo stBa = new MainActivity.EstadoInfo("Bahia", "BA", "Salvador", "Nordeste", -12.9714, -38.5086);
        MainActivity.EstadoInfo stCe = new MainActivity.EstadoInfo("Ceará", "CE", "Fortaleza", "Nordeste", -3.7258, -38.4984);
        MainActivity.EstadoInfo stSp = new MainActivity.EstadoInfo("São Paulo", "SP", "São Paulo", "Sudeste", -23.5558, -46.6896);
        MainActivity.EstadoInfo stRj = new MainActivity.EstadoInfo("Rio de Janeiro", "RJ", "Rio de Janeiro", "Sudeste", -22.9711, -43.1825);
        MainActivity.EstadoInfo stPr = new MainActivity.EstadoInfo("Paraná", "PR", "Curitiba", "Sul", -25.4284, -49.2733);
        MainActivity.EstadoInfo stRs = new MainActivity.EstadoInfo("Rio Grande do Sul", "RS", "Porto Alegre", "Sul", -30.0392, -51.2214);
        MainActivity.EstadoInfo stDf = new MainActivity.EstadoInfo("Distrito Federal", "DF", "Brasília", "Centro-Oeste", -15.8195, -47.9022);
        MainActivity.EstadoInfo stPa = new MainActivity.EstadoInfo("Pará", "PA", "Belém", "Norte", -1.4485, -48.5002);
        MainActivity.EstadoInfo stAm = new MainActivity.EstadoInfo("Amazonas", "AM", "Manaus", "Norte", -3.1190, -60.0217);

        Object[][] cidades = new Object[][]{
                {stPe, "Recife"},
                {stPe, "Olinda"},
                {stPe, "Caruaru"},
                {stPe, "Camaragibe"},
                {stPe, "Petrolina"},
                {stPb, "João Pessoa"},
                {stBa, "Salvador"},
                {stCe, "Sobral"},
                {stSp, "São Paulo"},
                {stSp, "Campinas"},
                {stRj, "Rio de Janeiro"},
                {stPr, "Curitiba"},
                {stRs, "Porto Alegre"},
                {stDf, "Brasília"},
                {stPa, "Belém"},
                {stAm, "Manaus"}
        };

        for (int idx = 0; idx < cidades.length; idx++) {
            MainActivity.EstadoInfo st = (MainActivity.EstadoInfo) cidades[idx][0];
            String cid = (String) cidades[idx][1];
            List<MainActivity.Estabelecimento> cat = new ArrayList<MainActivity.Estabelecimento>();
            MainActivity.popularEcossistemaCompletoNaLista(st, cid, cat, null);

            Map<String, String> assinaturas = new HashMap<String, String>();
            int clones = 0;
            String exemplo = "";
            boolean todosCompletos = true;
            for (MainActivity.Estabelecimento e : cat) {
                if (e.cardapio.size() < 12) todosCompletos = false;
                String ass = assinaturaTopoCardapio(e, 5);
                if (assinaturas.containsKey(ass)) {
                    clones++;
                    if (exemplo.isEmpty()) exemplo = e.nome + " == " + assinaturas.get(ass);
                } else {
                    assinaturas.put(ass, e.nome);
                }
            }
            checar(cat.size() >= 24 && todosCompletos && clones == 0,
                    "Cidade " + cid + "/" + st.uf + ": " + cat.size() + " locais com cardápios completos e 0 clones",
                    "Bug em " + cid + "/" + st.uf + ": clones=" + clones + " (" + exemplo + ")");
        }
    }

    // TDD 9: Estabelecimentos dinâmicos ou importados do Maps na mesma cidade não podem clonar cardápio
    private static void testarEstabelecimentosDinamicosEMapsNaoClonamCardapio() {
        System.out.println("\n--- [TDD 9] Estabelecimentos Dinâmicos / Google Maps Sem Cardápio Clonado ---");

        MainActivity.EstadoInfo stPe = new MainActivity.EstadoInfo("Pernambuco", "PE", "Recife", "Nordeste", -8.0617, -34.8711);
        MainActivity.EstadoInfo stSp = new MainActivity.EstadoInfo("São Paulo", "SP", "São Paulo", "Sudeste", -23.5558, -46.6896);
        MainActivity.EstadoInfo stRs = new MainActivity.EstadoInfo("Rio Grande do Sul", "RS", "Porto Alegre", "Sul", -30.0392, -51.2214);

        MainActivity.Estabelecimento barRecife1 = MainActivity.criarEstabelecimentoPorCategoriaEGeo(
                "maps_rec_1", "Bar do Zé", "Bares, Botecos e Petiscarias", stPe, "Recife", "Centro", -8.06, -34.87, 58, "Baixo");
        MainActivity.Estabelecimento barRecife2 = MainActivity.criarEstabelecimentoPorCategoriaEGeo(
                "maps_rec_2", "Bar da Praça Antiga", "Bares, Botecos e Petiscarias", stPe, "Recife", "Santo Antônio", -8.06, -34.88, 60, "Baixo");

        checar(!assinaturaTopoCardapio(barRecife1, 5).equals(assinaturaTopoCardapio(barRecife2, 5)),
                "Recife (Maps): 'Bar do Zé' e 'Bar da Praça Antiga' têm cardápios distintos no topo",
                "Bug em Recife: dois bares importados do Maps receberam o mesmo cardápio clonado!");

        MainActivity.Estabelecimento pizCaruaru1 = MainActivity.criarEstabelecimentoPorCategoriaEGeo(
                "maps_car_1", "Pizzaria Bella Massa", "Pizzarias, Hamburguerias e Lanchonetes", stPe, "Caruaru", "Centro", -8.28, -35.97, 55, "Baixo");
        MainActivity.Estabelecimento pizCaruaru2 = MainActivity.criarEstabelecimentoPorCategoriaEGeo(
                "maps_car_2", "Pizzaria da Serra", "Pizzarias, Hamburguerias e Lanchonetes", stPe, "Caruaru", "Maurício de Nassau", -8.29, -35.98, 56, "Baixo");

        checar(!assinaturaTopoCardapio(pizCaruaru1, 5).equals(assinaturaTopoCardapio(pizCaruaru2, 5)),
                "Caruaru (Maps): 'Pizzaria Bella Massa' e 'Pizzaria da Serra' têm cardápios distintos no topo",
                "Bug em Caruaru: duas pizzarias importadas do Maps receberam o mesmo cardápio clonado!");

        MainActivity.Estabelecimento padCampinas1 = MainActivity.criarEstabelecimentoPorCategoriaEGeo(
                "maps_cam_1", "Padaria Estrela", "Padarias, Cafeterias e Confeitarias", stSp, "Campinas", "Cambuí", -22.90, -47.06, 50, "Silencioso");
        MainActivity.Estabelecimento padCampinas2 = MainActivity.criarEstabelecimentoPorCategoriaEGeo(
                "maps_cam_2", "Padaria Central", "Padarias, Cafeterias e Confeitarias", stSp, "Campinas", "Centro", -22.91, -47.05, 52, "Silencioso");

        checar(!assinaturaTopoCardapio(padCampinas1, 5).equals(assinaturaTopoCardapio(padCampinas2, 5)),
                "Campinas (Maps): 'Padaria Estrela' e 'Padaria Central' têm cardápios distintos no topo",
                "Bug em Campinas: duas padarias importadas do Maps receberam o mesmo cardápio clonado!");

        MainActivity.Estabelecimento churPoa1 = MainActivity.criarEstabelecimentoPorCategoriaEGeo(
                "maps_poa_1", "Churrascaria Pampa", "Churrascarias, Espetinhos e Peixarias", stRs, "Porto Alegre", "Centro", -30.03, -51.22, 60, "Baixo");
        MainActivity.Estabelecimento churPoa2 = MainActivity.criarEstabelecimentoPorCategoriaEGeo(
                "maps_poa_2", "Churrascaria Sul", "Churrascarias, Espetinhos e Peixarias", stRs, "Porto Alegre", "Moinhos", -30.02, -51.20, 62, "Baixo");

        checar(!assinaturaTopoCardapio(churPoa1, 5).equals(assinaturaTopoCardapio(churPoa2, 5)),
                "Porto Alegre (Maps): 'Churrascaria Pampa' e 'Churrascaria Sul' têm cardápios distintos no topo",
                "Bug em Porto Alegre: duas churrascarias importadas do Maps receberam o mesmo cardápio clonado!");
    }

    // TDD 10: Mesmo perfil em cidades diferentes (Recife vs Caruaru vs São Lourenço da Mata) tem identidade própria
    private static void testarTrocaEntreCidadesMantemCardapioDistintoEComandaZerada() {
        System.out.println("\n--- [TDD 10] Identidade de Cardápio Entre Cidades Diferentes ---");

        MainActivity.EstadoInfo stPe = new MainActivity.EstadoInfo("Pernambuco", "PE", "Recife", "Nordeste", -8.0617, -34.8711);
        List<MainActivity.Estabelecimento> catRecife = new ArrayList<MainActivity.Estabelecimento>();
        List<MainActivity.Estabelecimento> catCaruaru = new ArrayList<MainActivity.Estabelecimento>();
        List<MainActivity.Estabelecimento> catSlm = new ArrayList<MainActivity.Estabelecimento>();

        MainActivity.popularEcossistemaCompletoNaLista(stPe, "Recife", catRecife, null);
        MainActivity.popularEcossistemaCompletoNaLista(stPe, "Caruaru", catCaruaru, null);
        MainActivity.popularEcossistemaCompletoNaLista(stPe, "São Lourenço da Mata", catSlm, null);

        MainActivity.Estabelecimento botecoRecife = catRecife.get(0);
        MainActivity.Estabelecimento botecoCaruaru = catCaruaru.get(0);
        MainActivity.Estabelecimento botecoSlm = catSlm.get(0);

        String assRec = assinaturaTopoCardapio(botecoRecife, 5);
        String assCar = assinaturaTopoCardapio(botecoCaruaru, 5);
        String assSlm = assinaturaTopoCardapio(botecoSlm, 5);

        checar(!assRec.equals(assSlm) && !assRec.equals(assCar) && !assCar.equals(assSlm),
                "Trocar entre Recife, Caruaru e São Lourenço da Mata apresenta identidade própria no cardápio de cada cidade",
                "Bug entre cidades: estabelecimentos de Recife, Caruaru e São Lourenço da Mata exibiram o mesmo cardápio idêntico!");
    }
}
