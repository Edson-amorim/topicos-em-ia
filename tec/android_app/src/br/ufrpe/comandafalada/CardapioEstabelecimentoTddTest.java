package br.ufrpe.comandafalada;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Suíte TDD para cardápios reais únicos, baixa sobreposição e seleção correta em São Lourenço da Mata
 * e em todas as 5 regiões do Brasil (v10.6 — Veracidade Absoluta, zero bares fictícios).
 *
 * Valida:
 * 1. Cada estabelecimento real de São Lourenço da Mata e do Brasil possui cardápio próprio e distinto (0 clones);
 * 2. Coerência gastronômica real dos pratos por estabelecimento (Terraço, Bode do Mundinho, Bodega Sertaneja,
 *    Almirante, Restaurante Leite, Bar Central, FriSabor, Casa dos Frios, São Pedro, Pizzaria Atlântico, etc.);
 * 3. Baixa sobreposição de pratos entre quaisquer dois estabelecimentos reais (<= 25%);
 * 4. Ao filtrar São Lourenço da Mata, o estabelecimento selecionado muda para São Lourenço da Mata;
 * 5. Busca textual prioriza a cidade ativa em vez de retornar estabelecimento de outra cidade;
 * 6. Compartilhamento do Google Maps em São Lourenço da Mata não abre local de outra cidade;
 * 7. GPS assíncrono não sobrescreve escolha manual e limparComandaAnterior zera comanda;
 * 8. Banco SQLite versão >= 6 garante limpeza de estabelecimentos/cardápios antigos nos celulares já instalados.
 */
public class CardapioEstabelecimentoTddTest {

    private static int totalTestes = 0;
    private static int sucessos = 0;
    private static final List<String> falhas = new ArrayList<String>();

    public static void main(String[] args) {
        System.out.println("================================================================================");
        System.out.println(">>> INICIANDO SUÍTE TDD: CARDÁPIOS REAIS ÚNICOS E SELEÇÃO MULTI-CIDADE (v10.6)");
        System.out.println("================================================================================");

        testarCardapiosUnicosEmSaoLourencoDaMata();
        testarCoerenciaRealDeCardapiosPorEstabelecimento();
        testarTrocaDeEstabelecimentoAoFiltrarSaoLourencoDaMata();
        testarBuscaPriorizaCidadeAtivaSaoLourencoDaMata();
        testarMapsNaoAbreEstabelecimentoDeOutraCidade();
        testarProtecaoSelecaoManualContraGpsELimpezaComanda();
        testarVersaoBancoDadosParaMigracaoDeCardapios();
        testarAuditoriaMultiRegiaoCatalogoRealNacional();
        testarBaixaSobreposicaoDePratosNoCatalogoReal();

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

    private static double calcularTaxaSobreposicaoPratos(MainActivity.Estabelecimento a, MainActivity.Estabelecimento b) {
        if (a == null || b == null || a.cardapio.isEmpty() || b.cardapio.isEmpty()) return 0.0;
        Set<String> nomesA = new HashSet<String>();
        for (MainActivity.ItemCardapio it : a.cardapio) {
            nomesA.add(MainActivity.normalizarTexto(it.nome));
        }
        int iguais = 0;
        Set<String> nomesB = new HashSet<String>();
        for (MainActivity.ItemCardapio it : b.cardapio) {
            String norm = MainActivity.normalizarTexto(it.nome);
            if (nomesB.add(norm) && nomesA.contains(norm)) {
                iguais++;
            }
        }
        int menor = Math.min(nomesA.size(), nomesB.size());
        return menor > 0 ? ((double) iguais / (double) menor) : 0.0;
    }

    private static boolean cardapioContemTermo(MainActivity.Estabelecimento est, String termo) {
        if (est == null || est.cardapio == null) return false;
        String t = MainActivity.normalizarTexto(termo);
        for (MainActivity.ItemCardapio it : est.cardapio) {
            if (MainActivity.normalizarTexto(it.nome).contains(t)) {
                return true;
            }
        }
        return false;
    }

    // TDD 1: Todos os estabelecimentos reais de São Lourenço da Mata possuem cardápio próprio e 0 clones
    private static void testarCardapiosUnicosEmSaoLourencoDaMata() {
        System.out.println("\n--- [TDD 1] Unicidade de Cardápios Reais em São Lourenço da Mata ---");
        List<MainActivity.Estabelecimento> catalogo = CatalogoEstabelecimentosRepositorio.carregarEstabelecimentosBase();

        String normSlm = MainActivity.normalizarTexto("São Lourenço da Mata");
        List<MainActivity.Estabelecimento> locaisSlm = new ArrayList<MainActivity.Estabelecimento>();
        for (MainActivity.Estabelecimento e : catalogo) {
            if (MainActivity.normalizarTexto(e.cidade).equals(normSlm)) {
                locaisSlm.add(e);
            }
        }

        checar(locaisSlm.size() >= 4,
                "São Lourenço da Mata possui " + locaisSlm.size() + " estabelecimentos reais verificados",
                "São Lourenço da Mata possui menos de 4 estabelecimentos reais (" + locaisSlm.size() + ")");

        Map<String, String> assinaturasVistas = new HashMap<String, String>();
        int duplicados = 0;
        String primeiroConflito = "";

        for (MainActivity.Estabelecimento est : locaisSlm) {
            checar(est.cardapio.size() >= 5,
                    est.nome + " possui cardápio real verificado (" + est.cardapio.size() + " itens)",
                    est.nome + " possui menos de 5 itens reais (" + est.cardapio.size() + ")");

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
                "Todos os " + locaisSlm.size() + " estabelecimentos reais de São Lourenço da Mata possuem cardápios distintos (0 clones)",
                "Detectados " + duplicados + " clones em São Lourenço da Mata! Ex.: " + primeiroConflito);
    }

    // TDD 2: Coerência real dos pratos em estabelecimentos de diferentes categorias
    private static void testarCoerenciaRealDeCardapiosPorEstabelecimento() {
        System.out.println("\n--- [TDD 2] Coerência Real dos Cardápios por Estabelecimento ---");
        List<MainActivity.Estabelecimento> catalogo = CatalogoEstabelecimentosRepositorio.carregarEstabelecimentosBase();

        MainActivity.Estabelecimento saoPedro = null;
        MainActivity.Estabelecimento pizzariaAtl = null;
        MainActivity.Estabelecimento frisabor = null;
        MainActivity.Estabelecimento casaFrios = null;
        MainActivity.Estabelecimento barranco = null;
        MainActivity.Estabelecimento leite = null;

        for (MainActivity.Estabelecimento e : catalogo) {
            String n = MainActivity.normalizarTexto(e.nome);
            if (n.contains("sao pedro")) saoPedro = e;
            if (n.contains("pizzaria atlantico")) pizzariaAtl = e;
            if (n.contains("frisabor")) frisabor = e;
            if (n.contains("casa dos frios")) casaFrios = e;
            if (n.contains("barranco")) barranco = e;
            if (n.contains("restaurante leite")) leite = e;
        }

        checar(saoPedro != null && cardapioContemTermo(saoPedro, "caranguejo") && !cardapioContemTermo(saoPedro, "parmegiana"),
                "São Pedro Restaurante traz frutos do mar reais (Arroz de Caranguejo) sem parmegiana clonada",
                "Cardápio do São Pedro Restaurante está incoerente!");

        checar(pizzariaAtl != null && cardapioContemTermo(pizzariaAtl, "pizza") && cardapioContemTermo(pizzariaAtl, "frango a cubana"),
                "Pizzaria Atlântico traz pratos reais da casa (Pizzas e Frango à Cubana)",
                "Cardápio da Pizzaria Atlântico está incoerente!");

        checar(frisabor != null && cardapioContemTermo(frisabor, "sorvete") && !cardapioContemTermo(frisabor, "charque"),
                "FriSabor traz sorvetes/Friçaí reais sem pratos salgados incompatíveis",
                "Cardápio da FriSabor está incoerente!");

        checar(casaFrios != null && cardapioContemTermo(casaFrios, "bolo de rolo") && cardapioContemTermo(casaFrios, "souza leao"),
                "Casa dos Frios traz especialidades reais (Bolo de Rolo e Bolo Souza Leão)",
                "Cardápio da Casa dos Frios está incoerente!");

        checar(barranco != null && cardapioContemTermo(barranco, "picanha") && !cardapioContemTermo(barranco, "cartola pernambucana"),
                "Churrascaria Barranco (Porto Alegre/RS) traz cortes reais gaúchos sem pratos de outra região",
                "Cardápio da Churrascaria Barranco está incoerente!");

        checar(leite != null && cardapioContemTermo(leite, "bacalhau") && cardapioContemTermo(leite, "cartola"),
                "Restaurante Leite (Recife/PE) traz seus clássicos reais (Bacalhau à Manoel Leite e Cartola)",
                "Cardápio do Restaurante Leite está incoerente!");
    }

    // TDD 3: Ao filtrar São Lourenço da Mata, seleção muda do bar de Recife para local real de SLM
    private static void testarTrocaDeEstabelecimentoAoFiltrarSaoLourencoDaMata() {
        System.out.println("\n--- [TDD 3] Atualização da Seleção ao Mudar para São Lourenço da Mata ---");
        List<MainActivity.Estabelecimento> catalogo = CatalogoEstabelecimentosRepositorio.carregarEstabelecimentosBase();

        MainActivity.Estabelecimento barAnteriorRecife = null;
        List<MainActivity.Estabelecimento> listaSlm = new ArrayList<MainActivity.Estabelecimento>();
        for (MainActivity.Estabelecimento e : catalogo) {
            if (MainActivity.normalizarTexto(e.cidade).equals("recife") && barAnteriorRecife == null) {
                barAnteriorRecife = e;
            }
            if (MainActivity.normalizarTexto(e.cidade).equals(MainActivity.normalizarTexto("São Lourenço da Mata"))) {
                listaSlm.add(e);
            }
        }

        MainActivity.Estabelecimento selecionadoAposFiltro =
                MainActivity.resolverEstabelecimentoAposFiltroCidade(barAnteriorRecife, listaSlm);

        checar(selecionadoAposFiltro != null &&
                        MainActivity.normalizarTexto(selecionadoAposFiltro.cidade).equals(MainActivity.normalizarTexto("São Lourenço da Mata")),
                "Após filtrar São Lourenço da Mata, seleção muda para local real de SLM: " +
                        (selecionadoAposFiltro != null ? selecionadoAposFiltro.nome : "null"),
                "Bug: após filtrar SLM, seleção continuou em outra cidade!");

        MainActivity.Estabelecimento escolhidoEmSlm = listaSlm.get(listaSlm.size() - 1);
        MainActivity.Estabelecimento mantido =
                MainActivity.resolverEstabelecimentoAposFiltroCidade(escolhidoEmSlm, listaSlm);
        checar(mantido == escolhidoEmSlm,
                "Quando o estabelecimento atual já pertence à cidade filtrada, sua seleção é preservada",
                "Estabelecimento já pertencente à cidade foi trocado indevidamente");
    }

    // TDD 4: Busca textual prioriza a cidade ativa (São Lourenço da Mata)
    private static void testarBuscaPriorizaCidadeAtivaSaoLourencoDaMata() {
        System.out.println("\n--- [TDD 4] Busca Textual Prioriza São Lourenço da Mata ---");
        List<MainActivity.Estabelecimento> catalogo = CatalogoEstabelecimentosRepositorio.carregarEstabelecimentosBase();

        MainActivity.Estabelecimento encontrado = MainActivity.buscarMelhorEstabelecimentoPorConsulta(
                catalogo,
                "Bode",
                "São Lourenço da Mata",
                "PE"
        );

        checar(encontrado != null &&
                        MainActivity.normalizarTexto(encontrado.cidade).equals(MainActivity.normalizarTexto("São Lourenço da Mata")),
                "Busca por 'Bode' com filtro em São Lourenço da Mata retornou local real de SLM: " +
                        (encontrado != null ? encontrado.nome : "null"),
                "Bug: busca retornou estabelecimento de outra cidade (" +
                        (encontrado != null ? encontrado.nome + " - " + encontrado.cidade : "null") + ")");
    }

    // TDD 5: Compartilhamento do Google Maps em São Lourenço da Mata não abre bar de Recife
    private static void testarMapsNaoAbreEstabelecimentoDeOutraCidade() {
        System.out.println("\n--- [TDD 5] Compartilhamento Maps em SLM Não Abre Bar de Outra Cidade ---");
        List<MainActivity.Estabelecimento> catalogo = CatalogoEstabelecimentosRepositorio.carregarEstabelecimentosBase();

        MainActivity.DadosBarMaps dadosMapsSlm = new MainActivity.DadosBarMaps(
                "Bar Central",
                "Centro, São Lourenço da Mata - PE",
                "São Lourenço da Mata",
                "PE",
                true
        );

        MainActivity.Estabelecimento encontrado = MainActivity.buscarEstabelecimentoParaMaps(catalogo, dadosMapsSlm);

        checar(encontrado == null ||
                        MainActivity.normalizarTexto(encontrado.cidade).equals(MainActivity.normalizarTexto("São Lourenço da Mata")),
                "Compartilhamento Maps de SLM não associou indevidamente ao Bar Central de Recife",
                "Bug: Maps em SLM abriu estabelecimento de outra cidade (" +
                        (encontrado != null ? encontrado.nome + " - " + encontrado.cidade : "null") + ")");

        checar(!CatalogoEstabelecimentosRepositorio.deveInventarCardapioParaLocalSemCadastro(),
                "Local do Google Maps sem cadastro verificado não recebe cardápio sintético inventado",
                "Bug: ainda permite inventar cardápio sintético para local sem cadastro!");
    }

    // TDD 6: GPS assíncrono não sobrescreve escolha manual e limparComandaAnterior é respeitado
    private static void testarProtecaoSelecaoManualContraGpsELimpezaComanda() {
        System.out.println("\n--- [TDD 6] Proteção Contra Sobrescrita por GPS e Limpeza de Comanda ---");

        checar(!MainActivity.deveSobrescreverSelecaoPorLocalizacao(true, false),
                "GPS em segundo plano NÃO sobrescreve estabelecimento já escolhido manualmente pelo usuário",
                "Bug: GPS automático sobrescrevia escolha manual do usuário");

        checar(MainActivity.deveSobrescreverSelecaoPorLocalizacao(true, true),
                "Atualização interativa de GPS solicitada pelo usuário é permitida",
                "Atualização interativa de GPS foi bloqueada indevidamente");

        checar(!MainActivity.deveCarregarComandaSalvaAoSelecionar(true),
                "Ao acessar novo estabelecimento com limparComandaAnterior=true, comanda inicia zerada",
                "Bug: selecionarEstabelecimento ignorava limparComandaAnterior=true");
    }

    // TDD 7: Versão do SQLite >= 6 limpa bares fictícios antigos preservando histórico
    private static void testarVersaoBancoDadosParaMigracaoDeCardapios() {
        System.out.println("\n--- [TDD 7] Versão do Banco SQLite para Migração de Catálogo Real ---");
        checar(ComandaBancoDadosHelper.VERSAO_BANCO >= 6,
                "ComandaBancoDadosHelper.VERSAO_BANCO atualizada para " + ComandaBancoDadosHelper.VERSAO_BANCO + " (>= 6)",
                "VERSAO_BANCO está em " + ComandaBancoDadosHelper.VERSAO_BANCO + "; celulares existentes manteriam bares antigos");
    }

    // TDD 8: Auditoria completa em todas as 5 regiões do Brasil no catálogo real
    private static void testarAuditoriaMultiRegiaoCatalogoRealNacional() {
        System.out.println("\n--- [TDD 8] Auditoria Multi-Região no Catálogo Real Nacional ---");
        List<MainActivity.Estabelecimento> base = CatalogoEstabelecimentosRepositorio.carregarEstabelecimentosBase();
        String[] regioes = new String[]{"Nordeste", "Sudeste", "Sul", "Centro-Oeste", "Norte"};

        for (String reg : regioes) {
            int count = 0;
            boolean todosValidos = true;
            for (MainActivity.Estabelecimento e : base) {
                if (reg.equalsIgnoreCase(e.regiao)) {
                    count++;
                    if (e.cardapio == null || e.cardapio.size() < 5) todosValidos = false;
                }
            }
            checar(count >= 1 && todosValidos,
                    "Região " + reg + ": " + count + " estabelecimento(s) real(is) com cardápio verificado",
                    "Região " + reg + " sem estabelecimentos reais válidos!");
        }
    }

    // TDD 9: Baixa sobreposição de pratos entre quaisquer dois estabelecimentos reais no Brasil inteiro
    private static void testarBaixaSobreposicaoDePratosNoCatalogoReal() {
        System.out.println("\n--- [TDD 9] Baixa Sobreposição Entre Quaisquer Dois Estabelecimentos Reais ---");
        List<MainActivity.Estabelecimento> base = CatalogoEstabelecimentosRepositorio.carregarEstabelecimentosBase();
        double maiorSobreposicao = 0.0;
        String piorPar = "";

        for (int i = 0; i < base.size(); i++) {
            for (int j = i + 1; j < base.size(); j++) {
                double taxa = calcularTaxaSobreposicaoPratos(base.get(i), base.get(j));
                if (taxa > maiorSobreposicao) {
                    maiorSobreposicao = taxa;
                    piorPar = base.get(i).nome + " vs " + base.get(j).nome;
                }
            }
        }

        checar(maiorSobreposicao <= 0.25,
                String.format("Catálogo Real Nacional (%d locais): maior sobreposição entre quaisquer 2 locais = %.0f%% (<= 25%%)",
                        base.size(), maiorSobreposicao * 100.0),
                String.format("Sobreposição alta no Catálogo Real: %.0f%%! Pior par: %s",
                        maiorSobreposicao * 100.0, piorPar));
    }
}
