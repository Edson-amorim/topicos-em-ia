package br.ufrpe.comandafalada;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * Suíte TDD para validação da Arquitetura Modular do aplicativo Comanda Falada (v10.4).
 * Garante a extração limpa de responsabilidades da MainActivity para 4 módulos coesos
 * sem quebrar nenhuma funcionalidade ou contrato existente:
 * 1. ComandaPixUtilitarios (Pix EMV/CRC16 UTF-8, Haversine, moeda e texto);
 * 2. AcessibilidadeTalkBackHelper (Live Region, TalkBack, ajuda, selos e barra fixa);
 * 3. IntegracaoGoogleMapsParser (extração de dados e links do Google Maps);
 * 4. CatalogoEstabelecimentosRepositorio (catálogo base, ecossistema multi-cidade, cardápios e busca).
 */
public class ArquiteturaModularTddTest {

    private static int totalTestes = 0;
    private static int sucessos = 0;
    private static final List<String> falhas = new ArrayList<String>();
    private static final File DIR_APP = resolverDirApp();

    public static void main(String[] args) {
        System.out.println("================================================================================");
        System.out.println(">>> INICIANDO SUÍTE TDD: ARQUITETURA MODULAR E MANUTENIBILIDADE (v10.4)");
        System.out.println("================================================================================");

        testarModuloComandaPixUtilitarios();
        testarModuloAcessibilidadeTalkBackHelper();
        testarModuloIntegracaoGoogleMapsParser();
        testarModuloCatalogoEstabelecimentosRepositorio();
        testarReducaoTamanhoMainActivity();

        System.out.println("\n================================================================================");
        System.out.printf(">>> RELATÓRIO TDD ARQUITETURA MODULAR: %d/%d TESTES APROVADOS (%d FALHAS)\n",
                sucessos, totalTestes, falhas.size());
        System.out.println("================================================================================");

        if (!falhas.isEmpty()) {
            System.err.println("\n[RED - FALHAS NA MODULARIZAÇÃO DETECTADAS]:");
            for (int i = 0; i < falhas.size(); i++) {
                System.err.println("  " + (i + 1) + ". " + falhas.get(i));
            }
            System.exit(1);
        } else {
            System.out.println("\n>>> [GREEN] TODOS OS TESTES TDD DE ARQUITETURA MODULAR APROVADOS!");
        }
    }

    private static File resolverDirApp() {
        File direto = new File("C:\\topicos-em-ia\\tec\\android_app");
        if (direto.exists()) return direto;
        return new File(".");
    }

    private static int contarLinhasArquivo(String caminhoRelativo) {
        try {
            File f = new File(DIR_APP, caminhoRelativo);
            if (!f.exists()) return -1;
            List<String> linhas = Files.readAllLines(f.toPath(), StandardCharsets.UTF_8);
            return linhas.size();
        } catch (Exception e) {
            return -1;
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

    private static void testarModuloComandaPixUtilitarios() {
        System.out.println("\n--- [TDD Modular 1] Módulo ComandaPixUtilitarios ---");

        String pixModulo = ComandaPixUtilitarios.gerarPayloadPix("pix@bar.com.br", "Bar Cais", "Recife", 35.0, "CF1234");
        String pixFachada = MainActivity.gerarPayloadPix("pix@bar.com.br", "Bar Cais", "Recife", 35.0, "CF1234");
        checar(pixModulo != null && pixModulo.equals(pixFachada) && pixModulo.startsWith("000201"),
                "ComandaPixUtilitarios.gerarPayloadPix gera payload idêntico à fachada MainActivity",
                "Divergência entre ComandaPixUtilitarios e MainActivity no Pix!");

        checar("12 reais e 50 centavos".equals(ComandaPixUtilitarios.formatarPrecoParaFala(1250)),
                "ComandaPixUtilitarios.formatarPrecoParaFala formata centavos naturalmente",
                "Falha em ComandaPixUtilitarios.formatarPrecoParaFala!");

        checar("R$ 42,90".equals(ComandaPixUtilitarios.formatarMoedaCentavos(4290)),
                "ComandaPixUtilitarios.formatarMoedaCentavos formata moeda brasileira",
                "Falha em ComandaPixUtilitarios.formatarMoedaCentavos!");

        double dist = ComandaPixUtilitarios.calcularDistanciaHaversine(0.0, 0.0, 0.0, 180.0);
        checar(!Double.isNaN(dist) && dist > 20000000.0,
                "ComandaPixUtilitarios.calcularDistanciaHaversine mantém clamping anti-NaN",
                "Falha em ComandaPixUtilitarios.calcularDistanciaHaversine!");

        checar("sao lourenco da mata".equals(ComandaPixUtilitarios.normalizarTexto("São Lourenço da Mata!")),
                "ComandaPixUtilitarios.normalizarTexto normaliza acentos e pontuação",
                "Falha em ComandaPixUtilitarios.normalizarTexto!");

        checar("Bar limpo".equals(ComandaPixUtilitarios.limparTextoAcessivel("📍 Bar limpo")),
                "ComandaPixUtilitarios.limparTextoAcessivel remove emojis corretamente",
                "Falha em ComandaPixUtilitarios.limparTextoAcessivel!");
    }

    private static void testarModuloAcessibilidadeTalkBackHelper() {
        System.out.println("\n--- [TDD Modular 2] Módulo AcessibilidadeTalkBackHelper ---");

        String[] ajuda = AcessibilidadeTalkBackHelper.obterComandosAjudaVoz();
        checar(ajuda != null && ajuda.length >= 10,
                "AcessibilidadeTalkBackHelper.obterComandosAjudaVoz fornece lista limpa (" + (ajuda != null ? ajuda.length : 0) + " comandos)",
                "Falha em AcessibilidadeTalkBackHelper.obterComandosAjudaVoz!");

        String cor = AcessibilidadeTalkBackHelper.obterCorHexConfortoAcustico(58);
        checar("#166534".equals(cor),
                "AcessibilidadeTalkBackHelper.obterCorHexConfortoAcustico preserva paleta WCAG AAA",
                "Falha em AcessibilidadeTalkBackHelper.obterCorHexConfortoAcustico!");

        String resumo = AcessibilidadeTalkBackHelper.formatarResumoBarraInferior(2, 3000, 10000);
        checar(resumo != null && resumo.contains("2 itens") && resumo.contains("30,00"),
                "AcessibilidadeTalkBackHelper.formatarResumoBarraInferior formata corretamente: " + resumo,
                "Falha em AcessibilidadeTalkBackHelper.formatarResumoBarraInferior!");

        checar(!AcessibilidadeTalkBackHelper.deveAtualizarTextoPainel("Igual", "Igual")
                        && AcessibilidadeTalkBackHelper.deveAtualizarTextoPainel("A", "B"),
                "AcessibilidadeTalkBackHelper.deveAtualizarTextoPainel deduplica Live Region corretamente",
                "Falha em AcessibilidadeTalkBackHelper.deveAtualizarTextoPainel!");

        checar(AcessibilidadeTalkBackHelper.deveFocarPainelNoOnResume(false, false, false)
                        && !AcessibilidadeTalkBackHelper.deveFocarPainelNoOnResume(false, true, false),
                "AcessibilidadeTalkBackHelper.deveFocarPainelNoOnResume protege foco no retorno de voz",
                "Falha em AcessibilidadeTalkBackHelper.deveFocarPainelNoOnResume!");
    }

    private static void testarModuloIntegracaoGoogleMapsParser() {
        System.out.println("\n--- [TDD Modular 3] Módulo IntegracaoGoogleMapsParser ---");

        checar(IntegracaoGoogleMapsParser.ehUfValida("PE") && !IntegracaoGoogleMapsParser.ehUfValida("ZZ"),
                "IntegracaoGoogleMapsParser.ehUfValida valida siglas de estados brasileiros",
                "Falha em IntegracaoGoogleMapsParser.ehUfValida!");

        MainActivity.DadosBarMaps dados = IntegracaoGoogleMapsParser.extrairDadosDetalhadosDoMaps(
                "Bodega Mestre Vitalino (Caruaru - PE)",
                "https://maps.app.goo.gl/teste123",
                null, "Recife", "PE"
        );
        checar(dados != null && dados.temCardapioSugerido
                        && "Bodega Mestre Vitalino".equals(dados.nomeBar)
                        && "Caruaru".equalsIgnoreCase(dados.cidade)
                        && "PE".equalsIgnoreCase(dados.uf),
                "IntegracaoGoogleMapsParser extrai nome, cidade e UF de compartilhamento do Maps",
                "Falha em IntegracaoGoogleMapsParser.extrairDadosDetalhadosDoMaps!");

        checar("Pizzarias, Hamburguerias e Lanchonetes".equals(
                        IntegracaoGoogleMapsParser.detectarCategoriaNoTexto("pizzaria artesanal", "Todas as Categorias")),
                "IntegracaoGoogleMapsParser.detectarCategoriaNoTexto identifica categoria corretamente",
                "Falha em IntegracaoGoogleMapsParser.detectarCategoriaNoTexto!");
    }

    private static void testarModuloCatalogoEstabelecimentosRepositorio() {
        System.out.println("\n--- [TDD Modular 4] Módulo CatalogoEstabelecimentosRepositorio ---");

        List<MainActivity.Estabelecimento> base = CatalogoEstabelecimentosRepositorio.carregarEstabelecimentosBase();
        checar(base != null && base.size() >= 20,
                "CatalogoEstabelecimentosRepositorio.carregarEstabelecimentosBase carrega " + (base != null ? base.size() : 0) + " locais base completos",
                "Falha em CatalogoEstabelecimentosRepositorio.carregarEstabelecimentosBase!");

        boolean todosCardapioCompleto = true;
        if (base != null) {
            for (MainActivity.Estabelecimento e : base) {
                if (e.cardapio == null || e.cardapio.size() < 5) {
                    todosCardapioCompleto = false;
                }
            }
        }
        checar(todosCardapioCompleto,
                "100% dos estabelecimentos reais carregados pelo repositório possuem cardápio real verificado (>= 5 itens)",
                "Estabelecimentos reais com cardápio incompleto no repositório!");

        List<MainActivity.Estabelecimento> listaSlm = new ArrayList<MainActivity.Estabelecimento>();
        MainActivity.EstadoInfo pe = new MainActivity.EstadoInfo("Pernambuco", "PE", "Recife", "Nordeste", -8.0476, -34.8770);
        CatalogoEstabelecimentosRepositorio.popularEcossistemaCompletoNaLista(pe, "São Lourenço da Mata", listaSlm, null);
        checar(listaSlm.isEmpty(),
                "CatalogoEstabelecimentosRepositorio respeita política anti-fictícios (não fabrica bares falsos)",
                "Falha: popularEcossistemaCompletoNaLista ainda fabricou " + listaSlm.size() + " locais fictícios!");
    }

    private static void testarReducaoTamanhoMainActivity() {
        System.out.println("\n--- [TDD Modular 5] Redução Real de Complexidade e Linhas em MainActivity.java ---");

        int linhasMain = contarLinhasArquivo("src/br/ufrpe/comandafalada/MainActivity.java");
        int linhasCat = contarLinhasArquivo("src/br/ufrpe/comandafalada/CatalogoEstabelecimentosRepositorio.java");
        int linhasPix = contarLinhasArquivo("src/br/ufrpe/comandafalada/ComandaPixUtilitarios.java");
        int linhasAcess = contarLinhasArquivo("src/br/ufrpe/comandafalada/AcessibilidadeTalkBackHelper.java");
        int linhasMaps = contarLinhasArquivo("src/br/ufrpe/comandafalada/IntegracaoGoogleMapsParser.java");

        checar(linhasCat > 500 && linhasPix > 120 && linhasAcess > 100 && linhasMaps > 120,
                "Todos os 4 módulos foram extraídos com responsabilidade real (Catalogo=" + linhasCat +
                        ", Pix=" + linhasPix + ", Acessibilidade=" + linhasAcess + ", Maps=" + linhasMaps + " linhas)",
                "Um ou mais módulos estão vazios ou ausentes!");

        checar(linhasMain > 0 && linhasMain < 4600,
                "MainActivity.java reduzida com sucesso para " + linhasMain + " linhas (< 4.600, antes ~6.805 linhas)",
                "MainActivity.java ainda está muito extensa (" + linhasMain + " linhas >= 4.600)!");
    }
}
