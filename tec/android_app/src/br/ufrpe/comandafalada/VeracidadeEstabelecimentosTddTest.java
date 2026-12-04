package br.ufrpe.comandafalada;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Suíte TDD de Veracidade Absoluta dos Estabelecimentos e Cardápios (v10.6).
 * Garante que o aplicativo Comanda Falada NUNCA exiba bares fictícios, cardápios inventados
 * nem chaves Pix falsas que possam confundir o usuário:
 * 1. Catálogo contém exclusivamente estabelecimentos reais verificados com endereços e pratos reais;
 * 2. Zero nomes fictícios legados (Bar Cais do Sertão, Arena Grill, Galo Frito, Boteco Tradição de X, etc.);
 * 3. popularEcossistemaCompletoNaLista NÃO fabrica bares falsos em nenhuma cidade;
 * 4. completarCardapioDoEstabelecimento NÃO injeta pratos fictícios sobre cardápios reais;
 * 5. Zero chaves Pix falsas (pix@*.com.br) cadastradas nos estabelecimentos reais;
 * 6. Compartilhamento do Google Maps e filtros NÃO inventam bares nem cardápios falsos;
 * 7. Migração SQLite v6 limpa estabelecimentos e cardápios fictícios antigos preservando histórico;
 * 8. Cobertura real nas 5 regiões do Brasil e nas 7 categorias gastronômicas com coordenadas reais.
 */
public class VeracidadeEstabelecimentosTddTest {

    private static int totalTestes = 0;
    private static int sucessos = 0;
    private static final List<String> falhas = new ArrayList<String>();

    public static void main(String[] args) {
        System.out.println("================================================================================");
        System.out.println(">>> INICIANDO SUÍTE TDD: VERACIDADE ABSOLUTA DE BARES E CARDÁPIOS (ZERO FALSOS)");
        System.out.println("================================================================================");

        testarZeroEstabelecimentosFicticiosNoCatalogo();
        testarPresencaDeEstabelecimentosReaisVerificados();
        testarProibicaoDeFabricacaoSinteticaPorCidade();
        testarProibicaoDeInjecaoDePratosFicticios();
        testarZeroChavesPixFalsasNoCatalogo();
        testarMapsEFiltrosNaoInventamEstabelecimentoFalso();
        testarMigracaoSqliteLimpaEstabelecimentosFicticiosAntigos();
        testarCoberturaRealMultiRegiaoECategorias();

        System.out.println("\n================================================================================");
        System.out.printf(">>> RELATÓRIO TDD VERACIDADE: %d/%d TESTES APROVADOS (%d FALHAS)\n",
                sucessos, totalTestes, falhas.size());
        System.out.println("================================================================================");

        if (!falhas.isEmpty()) {
            System.err.println("\n[RED - FALHAS DE VERACIDADE DETECTADAS]:");
            for (int i = 0; i < falhas.size(); i++) {
                System.err.println("  " + (i + 1) + ". " + falhas.get(i));
            }
            System.exit(1);
        } else {
            System.out.println("\n>>> [GREEN] 100% DOS TESTES DE VERACIDADE APROVADOS (ZERO BARES/CARDÁPIOS FALSOS)!");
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

    private static String lerArquivoApp(String caminhoRelativo) {
        try {
            File f = new File("C:\\topicos-em-ia\\tec\\android_app", caminhoRelativo);
            if (!f.exists()) f = new File(caminhoRelativo);
            if (!f.exists()) return "";
            return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return "";
        }
    }

    // 1. Nenhum estabelecimento fictício legado pode existir no catálogo
    private static void testarZeroEstabelecimentosFicticiosNoCatalogo() {
        System.out.println("\n--- [TDD Veracidade 1] Zero Estabelecimentos Fictícios no Catálogo ---");
        List<MainActivity.Estabelecimento> base = CatalogoEstabelecimentosRepositorio.carregarEstabelecimentosBase();
        String[] proibidos = new String[]{
                "bar cais do sertao",
                "sabor do agreste",
                "varanda jardim da praia",
                "boteco do galo frito",
                "arena grill",
                "bodega & bar mestre vitalino",
                "sitio dos marcos",
                "espetaria aldeia camaragibe",
                "solar do pelourinho",
                "brisa de iracema",
                "esquina paulista",
                "bossa de copacabana",
                "prosa da savassi",
                "galpao & chopp gaucho",
                "varanda do cerrado",
                "estacao amazonia",
                "forno de pedra",
                "jardim da varzea",
                "samba da moeda",
                "toca do forro",
                "samba & forro dos quatro cantos",
                "roda de samba da lapa",
                "boteco & petiscaria tradicao",
                "forneria & pizzaria artesanal"
        };

        List<String> encontradosFalsos = new ArrayList<String>();
        for (MainActivity.Estabelecimento est : base) {
            String n = ComandaPixUtilitarios.normalizarTexto(est.nome);
            for (String p : proibidos) {
                if (n.contains(ComandaPixUtilitarios.normalizarTexto(p))) {
                    encontradosFalsos.add(est.nome);
                    break;
                }
            }
        }

        checar(encontradosFalsos.isEmpty(),
                "Catálogo base não contém nenhum estabelecimento fictício legado (0 de " + base.size() + " locais)",
                "Bug de veracidade: catálogo ainda contém " + encontradosFalsos.size() + " estabelecimentos fictícios! Ex.: " + encontradosFalsos);
    }

    // 2. Presença de estabelecimentos reais verificados em São Lourenço da Mata, Recife, Olinda, Caruaru e capitais
    private static void testarPresencaDeEstabelecimentosReaisVerificados() {
        System.out.println("\n--- [TDD Veracidade 2] Estabelecimentos Reais Verificados Presentes ---");
        List<MainActivity.Estabelecimento> base = CatalogoEstabelecimentosRepositorio.carregarEstabelecimentosBase();
        Set<String> nomesNorm = new HashSet<String>();
        for (MainActivity.Estabelecimento est : base) {
            nomesNorm.add(ComandaPixUtilitarios.normalizarTexto(est.nome));
        }

        String[] reaisObrigatorios = new String[]{
                "Terraço Restaurante",
                "Restaurante Bode do Mundinho",
                "Bodega Sertaneja",
                "Restaurante Leite",
                "Bar Central",
                "Entre Amigos o Bode",
                "Parraxaxá",
                "Bode do Nô",
                "São Pedro Restaurante",
                "Pizzaria Atlântico",
                "Casa dos Frios",
                "FriSabor",
                "Oficina do Sabor",
                "Patuá Delícias do Mar",
                "Bode Assado do Luciano",
                "Mangai",
                "Casa de Tereza",
                "Bar Brahma",
                "Bar e Lanches Estadão",
                "Bar Urca",
                "Café Lamas",
                "Café Palhares",
                "Gambrinus",
                "Churrascaria Barranco",
                "Bar Beirute",
                "Point do Açaí"
        };

        List<String> ausentes = new ArrayList<String>();
        for (String real : reaisObrigatorios) {
            String rn = ComandaPixUtilitarios.normalizarTexto(real);
            boolean achou = false;
            for (String n : nomesNorm) {
                if (n.contains(rn)) {
                    achou = true;
                    break;
                }
            }
            if (!achou) ausentes.add(real);
        }

        checar(ausentes.isEmpty(),
                "Todos os " + reaisObrigatorios.length + " estabelecimentos reais verificados estão presentes no catálogo",
                "Estabelecimentos reais ausentes no catálogo: " + ausentes);
    }

    // 3. popularEcossistemaCompletoNaLista JAMAIS pode fabricar estabelecimentos fictícios
    private static void testarProibicaoDeFabricacaoSinteticaPorCidade() {
        System.out.println("\n--- [TDD Veracidade 3] Proibição de Fabricação Sintética de Bares por Cidade ---");
        MainActivity.EstadoInfo stPe = new MainActivity.EstadoInfo("Pernambuco", "PE", "Recife", "Nordeste", -8.0617, -34.8711);
        MainActivity.EstadoInfo stSp = new MainActivity.EstadoInfo("São Paulo", "SP", "São Paulo", "Sudeste", -23.5558, -46.6896);
        MainActivity.EstadoInfo stCe = new MainActivity.EstadoInfo("Ceará", "CE", "Fortaleza", "Nordeste", -3.7258, -38.4984);

        List<MainActivity.Estabelecimento> listaSlm = new ArrayList<MainActivity.Estabelecimento>();
        CatalogoEstabelecimentosRepositorio.popularEcossistemaCompletoNaLista(stPe, "São Lourenço da Mata", listaSlm, null);
        checar(listaSlm.isEmpty(),
                "popularEcossistemaCompletoNaLista NÃO fabrica bares falsos em São Lourenço da Mata (0 inventados)",
                "Bug: popularEcossistemaCompletoNaLista ainda fabricou " + listaSlm.size() + " bares fictícios em São Lourenço da Mata!");

        List<MainActivity.Estabelecimento> listaCampinas = new ArrayList<MainActivity.Estabelecimento>();
        CatalogoEstabelecimentosRepositorio.popularEcossistemaCompletoNaLista(stSp, "Campinas", listaCampinas, null);
        checar(listaCampinas.isEmpty(),
                "popularEcossistemaCompletoNaLista NÃO fabrica bares falsos em Campinas (0 inventados)",
                "Bug: popularEcossistemaCompletoNaLista ainda fabricou " + listaCampinas.size() + " bares fictícios em Campinas!");

        List<MainActivity.Estabelecimento> listaSobral = new ArrayList<MainActivity.Estabelecimento>();
        CatalogoEstabelecimentosRepositorio.popularEcossistemaCompletoNaLista(stCe, "Sobral", listaSobral, null);
        checar(listaSobral.isEmpty(),
                "popularEcossistemaCompletoNaLista NÃO fabrica bares falsos em Sobral (0 inventados)",
                "Bug: popularEcossistemaCompletoNaLista ainda fabricou " + listaSobral.size() + " bares fictícios em Sobral!");
    }

    // 4. completarCardapioDoEstabelecimento NÃO pode injetar pratos fictícios sobre cardápio real
    private static void testarProibicaoDeInjecaoDePratosFicticios() {
        System.out.println("\n--- [TDD Veracidade 4] Proibição de Injeção de Pratos Fictícios ---");
        MainActivity.Estabelecimento estReal = new MainActivity.Estabelecimento(
                "real_teste", "Bar Central", "Bares, Botecos e Petiscarias",
                "Nordeste", "Pernambuco", "PE", "Recife", "Santo Amaro",
                "", -8.0539, -34.8856, 64, "Médio (Referência)",
                "Som ambiente em radiola de fichas", "Endereço real: Rua Mamede Simões, 144"
        );
        estReal.cardapio.add(new MainActivity.ItemCardapio("bc_1", "Faláfel (Porção)", "Entrada", 2800, "falafel"));
        estReal.cardapio.add(new MainActivity.ItemCardapio("bc_2", "Homus com Pão Sírio", "Entrada", 2400, "homus"));

        CatalogoEstabelecimentosRepositorio.completarCardapioDoEstabelecimento(estReal);
        checar(estReal.cardapio.size() == 2,
                "completarCardapioDoEstabelecimento preserva exatamente os 2 pratos reais sem inventar novos itens",
                "Bug: completarCardapioDoEstabelecimento injetou " + (estReal.cardapio.size() - 2) + " pratos fictícios no cardápio real!");
    }

    // 5. Nenhuma chave Pix falsa (pix@*.com.br) pode existir no catálogo real
    private static void testarZeroChavesPixFalsasNoCatalogo() {
        System.out.println("\n--- [TDD Veracidade 5] Zero Chaves Pix Falsas no Catálogo ---");
        List<MainActivity.Estabelecimento> base = CatalogoEstabelecimentosRepositorio.carregarEstabelecimentosBase();
        List<String> pixFalsos = new ArrayList<String>();
        for (MainActivity.Estabelecimento est : base) {
            if (est.chavePix != null && !est.chavePix.trim().isEmpty()) {
                pixFalsos.add(est.nome + " -> " + est.chavePix);
            }
        }
        checar(pixFalsos.isEmpty(),
                "Nenhum estabelecimento possui chave Pix fictícia inventada (0 chaves falsas)",
                "Bug: encontrados " + pixFalsos.size() + " estabelecimentos com chave Pix falsa! Ex.: " + (pixFalsos.isEmpty() ? "" : pixFalsos.get(0)));
    }

    // 6. Compartilhamento do Maps e filtros não inventam bares nem cardápios falsos
    private static void testarMapsEFiltrosNaoInventamEstabelecimentoFalso() {
        System.out.println("\n--- [TDD Veracidade 6] Google Maps e Filtros Não Inventam Bares Nem Cardápios Falsos ---");
        String javaMain = lerArquivoApp("src/br/ufrpe/comandafalada/MainActivity.java");

        checar(!javaMain.contains("Padaria & Café Central de ") && !javaMain.contains("Bar & Petiscaria Estação de "),
                "MainActivity não gera mais nomes de bares fictícios em garantirEstabelecimentoNaCidadeECategoria",
                "Bug: MainActivity ainda possui fábrica de nomes fictícios em garantirEstabelecimentoNaCidadeECategoria!");

        int idxMaps = javaMain.indexOf("private void processarCompartilhamentoGoogleMaps(");
        int idxFimMaps = javaMain.indexOf("private void abrirPopupOrientacaoGoogleMaps(", idxMaps > 0 ? idxMaps : 0);
        if (idxFimMaps <= idxMaps) idxFimMaps = javaMain.indexOf("private void ", idxMaps + 40);
        String corpoMaps = (idxMaps > 0 && idxFimMaps > idxMaps) ? javaMain.substring(idxMaps, idxFimMaps) : "";
        checar(!corpoMaps.isEmpty() && !corpoMaps.contains("criarEstabelecimentoPorCategoria("),
                "processarCompartilhamentoGoogleMaps NÃO inventa cardápio sintético quando o local não está verificado",
                "Bug: processarCompartilhamentoGoogleMaps ainda inventa cardápio falso via criarEstabelecimentoPorCategoria!");
    }

    // 7. SQLite versão >= 6 limpa estabelecimentos e cardápios fictícios antigos preservando histórico
    private static void testarMigracaoSqliteLimpaEstabelecimentosFicticiosAntigos() {
        System.out.println("\n--- [TDD Veracidade 7] Migração SQLite v6 Limpa Bares Fictícios Antigos ---");
        checar(ComandaBancoDadosHelper.VERSAO_BANCO >= 6,
                "ComandaBancoDadosHelper.VERSAO_BANCO atualizada para " + ComandaBancoDadosHelper.VERSAO_BANCO + " (>= 6)",
                "VERSAO_BANCO está em " + ComandaBancoDadosHelper.VERSAO_BANCO + "; aparelhos já instalados manteriam bares fictícios antigos no SQLite!");

        String javaBanco = lerArquivoApp("src/br/ufrpe/comandafalada/ComandaBancoDadosHelper.java");
        int idxUp = javaBanco.indexOf("public void onUpgrade(");
        int idxDown = javaBanco.indexOf("public void onDowngrade(");
        String corpoUp = (idxUp > 0 && idxDown > idxUp) ? javaBanco.substring(idxUp, idxDown) : "";
        checar(corpoUp.contains("db.delete(\"estabelecimentos\"") && corpoUp.contains("db.delete(\"cardapio_itens\"")
                        && !corpoUp.contains("db.delete(\"historico_comandas\""),
                "onUpgrade(v6) limpa estabelecimentos e cardápios fictícios antigos preservando historico_comandas",
                "onUpgrade ainda não limpa a tabela estabelecimentos para apagar bares fictícios antigos!");
    }

    // 8. Cobertura real nas 5 regiões do Brasil, 7 categorias e coordenadas válidas
    private static void testarCoberturaRealMultiRegiaoECategorias() {
        System.out.println("\n--- [TDD Veracidade 8] Cobertura Real (5 Regiões, 7 Categorias e Coordenadas Válidas) ---");
        List<MainActivity.Estabelecimento> base = CatalogoEstabelecimentosRepositorio.carregarEstabelecimentosBase();
        Set<String> regioes = new HashSet<String>();
        boolean todosValidos = !base.isEmpty();
        int locaisSlm = 0;
        int locaisRecife = 0;

        for (MainActivity.Estabelecimento est : base) {
            regioes.add(est.regiao);
            if (est.latitude < -34.0 || est.latitude > 6.0 || est.longitude < -74.0 || est.longitude > -34.0) {
                todosValidos = false;
            }
            if (est.cardapio == null || est.cardapio.size() < 4) {
                todosValidos = false;
            }
            if (est.bairro == null || est.bairro.trim().isEmpty()) {
                todosValidos = false;
            }
            String cidNorm = ComandaPixUtilitarios.normalizarTexto(est.cidade);
            if ("sao lourenco da mata".equals(cidNorm)) locaisSlm++;
            if ("recife".equals(cidNorm)) locaisRecife++;
        }

        checar(todosValidos && base.size() >= 25,
                "Todos os " + base.size() + " estabelecimentos reais têm coordenadas brasileiras válidas, bairro real e cardápio real verificado",
                "Falha de integridade em um ou mais estabelecimentos reais do catálogo!");

        checar(regioes.size() == 5,
                "Catálogo real cobre todas as 5 regiões do Brasil: " + regioes,
                "Catálogo real não cobre as 5 regiões (encontradas: " + regioes + ")");

        checar(locaisSlm >= 4 && locaisRecife >= 8,
                "Cobertura real verificada em Pernambuco: São Lourenço da Mata (" + locaisSlm + " locais reais) e Recife (" + locaisRecife + " locais reais)",
                "Cobertura real insuficiente em São Lourenço da Mata (" + locaisSlm + ") ou Recife (" + locaisRecife + ")");

        boolean todasCategorias = true;
        String catFaltante = "";
        for (String cat : MainActivity.CATEGORIAS_ESTABELECIMENTO) {
            int count = 0;
            for (MainActivity.Estabelecimento est : base) {
                if (CatalogoEstabelecimentosRepositorio.pertenceACategoria(est, cat)) {
                    count++;
                }
            }
            if (count == 0) {
                todasCategorias = false;
                catFaltante = cat;
                break;
            }
        }
        checar(todasCategorias,
                "Todas as 7 categorias oficiais possuem estabelecimentos reais verificados",
                "Categoria sem nenhum estabelecimento real verificado: " + catFaltante);
    }
}
