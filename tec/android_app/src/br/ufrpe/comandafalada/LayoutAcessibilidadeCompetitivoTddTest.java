package br.ufrpe.comandafalada;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Suíte TDD para validação de Layout Profissional, Acessibilidade (TalkBack / WCAG 2.1 AAA)
 * e Arquitetura Competitiva (Mercado + Universidades) sem quebrar o app.
 */
public class LayoutAcessibilidadeCompetitivoTddTest {

    private static int totalTestes = 0;
    private static int sucessos = 0;
    private static final List<String> falhas = new ArrayList<String>();

    private static final File DIR_APP = resolverDirApp();

    public static void main(String[] args) throws Exception {
        System.out.println("================================================================================");
        System.out.println(">>> INICIANDO SUÍTE TDD: LAYOUT COMPETITIVO, WCAG 2.1 AAA E INTEGRIDADE DE VIEWS");
        System.out.println("================================================================================");

        testarPreservacaoTodosIdsOriginais();
        testarDesignSystemDrawablesETema();
        testarContrasteWcagPaletaELayout();
        testarAcessibilidadeAvancadaTalkBackEBaixaVisao();
        testarNavegacaoRapidaEBarraInferiorFixa();
        testarHelpersDinamicosDeLayout();
        testarDiferenciaisCompetitivosPesquisaCmpMd();

        System.out.println("\n================================================================================");
        System.out.printf(">>> RELATÓRIO TDD LAYOUT COMPETITIVO: %d/%d TESTES APROVADOS (%d FALHAS)\n",
                sucessos, totalTestes, falhas.size());
        System.out.println("================================================================================");

        if (!falhas.isEmpty()) {
            System.err.println("\n[RED - PONTOS DE MELHORIA / FALHAS DE LAYOUT DETECTADAS]:");
            for (int i = 0; i < falhas.size(); i++) {
                System.err.println("  " + (i + 1) + ". " + falhas.get(i));
            }
            System.exit(1);
        } else {
            System.out.println("\n>>> [GREEN] TODOS OS TESTES TDD DE LAYOUT, WCAG E COMPETITIVIDADE APROVADOS!");
        }
    }

    private static File resolverDirApp() {
        File direto = new File("C:\\topicos-em-ia\\tec\\android_app");
        if (direto.exists()) return direto;
        File relativo = new File(".");
        if (new File(relativo, "res/layout/activity_main.xml").exists()) return relativo;
        return direto;
    }

    private static String lerArquivo(String caminhoRelativo) {
        try {
            File f = new File(DIR_APP, caminhoRelativo);
            if (!f.exists()) return "";
            byte[] bytes = Files.readAllBytes(f.toPath());
            return new String(bytes, StandardCharsets.UTF_8);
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

    /**
     * Calcula a razão de contraste WCAG 2.1 entre duas cores hexadecimais (#RRGGBB).
     */
    private static double calcularContrasteWcag(String hex1, String hex2) {
        double l1 = calcularLuminanciaRelativa(hex1);
        double l2 = calcularLuminanciaRelativa(hex2);
        double maisClara = Math.max(l1, l2);
        double maisEscura = Math.min(l1, l2);
        return (maisClara + 0.05) / (maisEscura + 0.05);
    }

    private static double calcularLuminanciaRelativa(String hex) {
        String limpo = hex.replace("#", "").trim();
        if (limpo.length() == 8) {
            limpo = limpo.substring(2);
        }
        int r = Integer.parseInt(limpo.substring(0, 2), 16);
        int g = Integer.parseInt(limpo.substring(2, 4), 16);
        int b = Integer.parseInt(limpo.substring(4, 6), 16);
        double rs = canalLinear(r / 255.0);
        double gs = canalLinear(g / 255.0);
        double bs = canalLinear(b / 255.0);
        return 0.2126 * rs + 0.7152 * gs + 0.0722 * bs;
    }

    private static double canalLinear(double c) {
        return c <= 0.03928 ? (c / 12.92) : Math.pow((c + 0.055) / 1.055, 2.4);
    }

    private static void testarPreservacaoTodosIdsOriginais() {
        System.out.println("\n--- [TDD Layout 1] Preservação de 100% dos IDs Originais (Zero Regressão) ---");
        String xml = lerArquivo("res/layout/activity_main.xml");
        String[] idsObrigatorios = new String[]{
                "scrollPrincipal", "ivIconeApp", "tvTitulo", "tvSubtitulo", "tvResultado",
                "tvTituloCardapio", "tvResumoComanda", "etBuscaQualquerBar",
                "containerEstabelecimentos", "containerCardapio", "containerBancosInstalados",
                "btnComandoVozGeral", "btnLocalizacaoAtual", "btnFiltroRegiao", "btnFiltroEstado",
                "btnFiltroCidade", "btnFiltroCategoria", "btnGoogleMapsRota", "btnGoogleMapsExplorar",
                "btnImportarBarDoMaps", "btnLocalizarBarTexto", "btnFiltroAcustico", "btnFiltroTodos",
                "btnBuscarVozLocal", "btnAbrirCardapioPopUp", "btnPedirPorVoz", "btnCadastrarItemBanco",
                "btnTaxaServico", "btnOuvirComanda", "btnAlterarTeto", "btnLimparComanda",
                "btnHistoricoBanco", "btnPagarBanco", "btnCaso1", "btnCaso2", "btnCaso3"
        };

        List<String> ausentes = new ArrayList<String>();
        for (int i = 0; i < idsObrigatorios.length; i++) {
            String id = idsObrigatorios[i];
            if (!xml.contains("android:id=\"@+id/" + id + "\"")) {
                ausentes.add(id);
            }
        }
        checar(ausentes.isEmpty(),
                "Todos os " + idsObrigatorios.length + " IDs originais preservados integralmente em activity_main.xml",
                "IDs obrigatórios ausentes em activity_main.xml: " + ausentes);
    }

    private static void testarDesignSystemDrawablesETema() {
        System.out.println("\n--- [TDD Layout 2] Design System (colors.xml, styles.xml, drawables com ripple) ---");
        String colorsXml = lerArquivo("res/values/colors.xml");
        String stylesXml = lerArquivo("res/values/styles.xml");
        String manifestXml = lerArquivo("AndroidManifest.xml");

        checar(!colorsXml.isEmpty() && colorsXml.contains("cf_bg_canvas") && colorsXml.contains("cf_btn_luna"),
                "res/values/colors.xml define a paleta unificada do Design System Comanda Falada",
                "res/values/colors.xml ausente ou incompleto (paleta ainda dispersa em cores hardcoded)!");

        checar(!stylesXml.isEmpty() && stylesXml.contains("Theme.ComandaFalada") && stylesXml.contains("statusBarColor"),
                "res/values/styles.xml define Theme.ComandaFalada com statusBarColor coordenada",
                "res/values/styles.xml ausente ou sem tema customizado Theme.ComandaFalada!");

        checar(manifestXml.contains("@style/Theme.ComandaFalada"),
                "AndroidManifest.xml aplica @style/Theme.ComandaFalada",
                "AndroidManifest.xml ainda usa tema genérico em vez de @style/Theme.ComandaFalada!");

        String[] drawablesObrigatorios = new String[]{
                "res/drawable/bg_header_hero.xml",
                "res/drawable/bg_card_secao.xml",
                "res/drawable/bg_card_status.xml",
                "res/drawable/bg_input_busca.xml",
                "res/drawable/bg_btn_luna.xml",
                "res/drawable/bg_btn_sucesso.xml",
                "res/drawable/bg_btn_primario.xml",
                "res/drawable/bg_btn_maps.xml",
                "res/drawable/bg_btn_secundario.xml",
                "res/drawable/bg_btn_perigo.xml",
                "res/drawable/bg_btn_tab.xml",
                "res/drawable/bg_dock_inferior.xml"
        };
        List<String> faltando = new ArrayList<String>();
        for (int i = 0; i < drawablesObrigatorios.length; i++) {
            String conteudo = lerArquivo(drawablesObrigatorios[i]);
            if (conteudo.isEmpty() || !conteudo.contains("corners")) {
                faltando.add(drawablesObrigatorios[i]);
            }
        }
        checar(faltando.isEmpty(),
                "Todos os " + drawablesObrigatorios.length + " drawables modernos com cantos arredondados criados",
                "Drawables modernos ausentes ou sem cantos arredondados: " + faltando);

        String btnLunaDrawable = lerArquivo("res/drawable/bg_btn_luna.xml");
        checar(btnLunaDrawable.contains("<ripple") && btnLunaDrawable.contains("stroke"),
                "Botões utilizam RippleDrawable nativo e borda de alto contraste",
                "bg_btn_luna.xml sem efeito ripple nativo ou borda de alto contraste!");
    }

    private static void testarContrasteWcagPaletaELayout() {
        System.out.println("\n--- [TDD Layout 3] Auditoria Matemática de Contraste WCAG 2.1 (AA >= 4.5 / AAA >= 7.0) ---");
        String xml = lerArquivo("res/layout/activity_main.xml");

        // Cores antigas que reprovavam WCAG AA com texto branco (#FFFFFF):
        // #059669 = 3.77:1, #D97706 = 3.19:1, #0284C7 = 4.09:1
        boolean semCoresReprovadasWcag = !xml.contains("#059669") && !xml.contains("#D97706") && !xml.contains("#0284C7");
        checar(semCoresReprovadasWcag,
                "activity_main.xml eliminou 100% das cores antigas que reprovavam WCAG AA (#059669, #D97706, #0284C7)",
                "activity_main.xml ainda contém cores de botão que reprovam WCAG AA com texto branco (#059669, #D97706 ou #0284C7)!");

        String colorsXml = lerArquivo("res/values/colors.xml");
        String[] botoesObrigatoriosAaa = new String[]{
                "cf_btn_luna", "cf_btn_sucesso", "cf_btn_primario",
                "cf_btn_maps", "cf_btn_secundario", "cf_btn_perigo"
        };
        List<String> coresReprovadas = new ArrayList<String>();
        for (int i = 0; i < botoesObrigatoriosAaa.length; i++) {
            String nomeCor = botoesObrigatoriosAaa[i];
            String hex = extrairCorDoXml(colorsXml, nomeCor);
            if (hex == null) {
                coresReprovadas.add(nomeCor + " (ausente)");
            } else {
                double ratio = calcularContrasteWcag("#FFFFFF", hex);
                if (ratio < 7.0) {
                    coresReprovadas.add(nomeCor + "=" + hex + " (contraste " + String.format(java.util.Locale.US, "%.2f", ratio) + ":1 < 7.0:1 AAA)");
                }
            }
        }
        checar(coresReprovadas.isEmpty(),
                "100% dos 6 estilos de botão do Design System atingem contraste WCAG 2.1 AAA (>= 7.0:1 com texto branco)",
                "Cores de botão abaixo do padrão WCAG 2.1 AAA (>= 7.0:1): " + coresReprovadas);
    }

    private static String extrairCorDoXml(String colorsXml, String nome) {
        if (colorsXml == null || colorsXml.isEmpty()) return null;
        Pattern p = Pattern.compile("<color\\s+name=\"" + Pattern.quote(nome) + "\">(#[0-9A-Fa-f]{6,8})</color>");
        Matcher m = p.matcher(colorsXml);
        return m.find() ? m.group(1) : null;
    }

    private static void testarAcessibilidadeAvancadaTalkBackEBaixaVisao() {
        System.out.println("\n--- [TDD Layout 4] Acessibilidade TalkBack + Baixa Visão (Headings, LiveRegion, MinHeight, NoAllCaps) ---");
        String xml = lerArquivo("res/layout/activity_main.xml");

        // 1. Verificar se TODOS os <Button> possuem android:textAllCaps="false"
        Pattern pButton = Pattern.compile("<Button\\b[^>]*>", Pattern.DOTALL);
        Matcher mBtn = pButton.matcher(xml);
        int totalBotoes = 0;
        int botoesSemAllCapsFalse = 0;
        int botoesAbaixo48dp = 0;
        while (mBtn.find()) {
            totalBotoes++;
            String bloco = mBtn.group();
            if (!bloco.contains("android:textAllCaps=\"false\"")) {
                botoesSemAllCapsFalse++;
            }
            Matcher mMinH = Pattern.compile("android:minHeight=\"(\\d+)dp\"").matcher(bloco);
            if (!mMinH.find() || Integer.parseInt(mMinH.group(1)) < 48) {
                botoesAbaixo48dp++;
            }
        }

        checar(totalBotoes >= 25 && botoesSemAllCapsFalse == 0,
                "Todos os " + totalBotoes + " botões possuem android:textAllCaps=\"false\" (melhor legibilidade para baixa visão)",
                botoesSemAllCapsFalse + " de " + totalBotoes + " botões não definem android:textAllCaps=\"false\"!");

        checar(totalBotoes >= 25 && botoesAbaixo48dp == 0,
                "Todos os " + totalBotoes + " botões atendem alvo mínimo de toque >= 48dp (WCAG / Material Design)",
                botoesAbaixo48dp + " botões estão sem minHeight >= 48dp!");

        // 2. Cabeçalhos semânticos para navegação por títulos no TalkBack
        int headings = contarOcorrencias(xml, "android:accessibilityHeading=\"true\"");
        checar(headings >= 5,
                headings + " títulos de seção marcados com android:accessibilityHeading=\"true\" para salto rápido no TalkBack",
                "Encontrados apenas " + headings + " accessibilityHeading (esperado >= 5 para as 5 seções do app)!");

        // 3. Live region no painel de status
        checar(xml.contains("android:accessibilityLiveRegion=\"polite\""),
                "Painel de status tvResultado configurado com android:accessibilityLiveRegion=\"polite\"",
                "Painel de status sem android:accessibilityLiveRegion=\"polite\"!");

        // 4. Campo de busca com ação Search no teclado
        checar(xml.contains("android:imeOptions=\"actionSearch\""),
                "Campo de busca configurado com android:imeOptions=\"actionSearch\"",
                "Campo de busca sem android:imeOptions=\"actionSearch\"!");
    }

    private static int contarOcorrencias(String texto, String alvo) {
        int count = 0;
        int idx = 0;
        while ((idx = texto.indexOf(alvo, idx)) != -1) {
            count++;
            idx += alvo.length();
        }
        return count;
    }

    private static void testarNavegacaoRapidaEBarraInferiorFixa() {
        System.out.println("\n--- [TDD Layout 5] Navegação Rápida (4 Atalhos) e Barra Inferior Fixa (Sticky Bottom Dock) ---");
        String xml = lerArquivo("res/layout/activity_main.xml");

        boolean temBarraNav = xml.contains("android:id=\"@+id/btnNavLocais\"")
                && xml.contains("android:id=\"@+id/btnNavCardapio\"")
                && xml.contains("android:id=\"@+id/btnNavComanda\"")
                && xml.contains("android:id=\"@+id/btnNavPagar\"");
        checar(temBarraNav,
                "Barra de atalhos rápidos presente (Locais | Cardápio | Comanda | Pagar)",
                "Faltando barra de navegação rápida por seções (btnNavLocais, btnNavCardapio, btnNavComanda, btnNavPagar)!");

        boolean temBarraInferior = xml.contains("android:id=\"@+id/dockComandaFixa\"")
                && xml.contains("android:id=\"@+id/tvDockResumoComanda\"")
                && xml.contains("android:id=\"@+id/btnDockComanda\"")
                && xml.contains("android:id=\"@+id/btnDockPagar\"");
        checar(temBarraInferior,
                "Barra inferior fixa de comanda (Sticky Dock) presente fora do ScrollView",
                "Faltando barra inferior fixa da comanda (dockComandaFixa, tvDockResumoComanda, btnDockComanda, btnDockPagar)!");

        int posFimScroll = xml.lastIndexOf("</ScrollView>");
        int posDock = xml.indexOf("android:id=\"@+id/dockComandaFixa\"");
        checar(posFimScroll > 0 && posDock > posFimScroll,
                "Barra inferior fixa posicionada fora do ScrollView para ficar sempre acessível na base da tela",
                "dockComandaFixa deve ficar após </ScrollView> para permanecer fixa na tela!");
    }

    private static void testarHelpersDinamicosDeLayout() {
        System.out.println("\n--- [TDD Layout 6] Helpers Dinâmicos de Barra Fixa, Badge Acústico e Scroll em Cartões ---");

        String resumoVazio = MainActivity.formatarResumoBarraInferior(0, 0, 10000);
        checar(resumoVazio != null && resumoVazio.contains("0") && resumoVazio.contains("0,00"),
                "Barra fixa formata corretamente comanda vazia: " + resumoVazio,
                "formatarResumoBarraInferior(0, 0, 10000) retornou texto inválido: " + resumoVazio);

        String resumoOk = MainActivity.formatarResumoBarraInferior(3, 4250, 10000);
        checar(resumoOk != null && resumoOk.contains("3") && resumoOk.contains("42,50"),
                "Barra fixa formata corretamente comanda ativa: " + resumoOk,
                "formatarResumoBarraInferior(3, 4250, 10000) retornou texto inválido: " + resumoOk);

        String resumoAcima = MainActivity.formatarResumoBarraInferior(5, 12500, 10000);
        checar(resumoAcima != null && resumoAcima.toLowerCase(java.util.Locale.ROOT).contains("teto"),
                "Barra fixa sinaliza claramente quando a comanda ultrapassa o teto de gastos: " + resumoAcima,
                "formatarResumoBarraInferior acima do teto não exibiu alerta de teto: " + resumoAcima);

        String corSilencioso = MainActivity.obterCorHexConfortoAcustico(58);
        String corModerado = MainActivity.obterCorHexConfortoAcustico(70);
        String corAlto = MainActivity.obterCorHexConfortoAcustico(85);
        checar(corSilencioso != null && corModerado != null && corAlto != null
                        && !corSilencioso.equals(corAlto)
                        && calcularContrasteWcag("#FFFFFF", corSilencioso) >= 7.0
                        && calcularContrasteWcag("#FFFFFF", corModerado) >= 7.0
                        && calcularContrasteWcag("#FFFFFF", corAlto) >= 7.0,
                "Cores dos selos acústicos (" + corSilencioso + ", " + corModerado + ", " + corAlto + ") todas em WCAG AAA (>= 7.0:1)",
                "Cores de conforto acústico ausentes ou abaixo de WCAG AAA!");

        checar(MainActivity.usaCartoesArredondadosDinamicos(),
                "Listas dinâmicas de estabelecimentos, cardápio e bancos usam cartões arredondados com borda",
                "Listas dinâmicas ainda usam retângulos chapados sem cantos arredondados!");
    }

    private static void testarDiferenciaisCompetitivosPesquisaCmpMd() {
        System.out.println("\n--- [TDD Layout 7] Diferenciais Competitivos da Pesquisa do Aluno (va2/cmp.md) ---");
        String xml = lerArquivo("res/layout/activity_main.xml");

        // 1. Contra Bigham et al. (ASSETS 2017) e AccessMenu (W4A 2025): subcabeçalhos do cardápio com contagem clara
        String cabCat = MainActivity.formatarCabecalhoCategoriaCardapio("Entrada", 3);
        String cabCatSing = MainActivity.formatarCabecalhoCategoriaCardapio("Sobremesa", 1);
        checar(cabCat != null && cabCat.contains("3 itens") && cabCatSing != null && cabCatSing.contains("1 item"),
                "Subcabeçalhos do cardápio informam categoria e contagem exata (" + cabCat + " / " + cabCatSing + ")",
                "formatarCabecalhoCategoriaCardapio não informa contagem clara de itens contra incerteza de Bigham et al. (2017)!");

        checar(MainActivity.usaSubcabecalhosAcessiveisNoCardapio(),
                "Categorias dinâmicas do cardápio ativam accessibilityHeading para salto rápido no TalkBack",
                "Categorias internas do cardápio ainda não ativam accessibilityHeading!");

        // 2. Contra Abdolrahmani et al. (ASSETS 2018) e Choi et al. (CHI 2020): Modo Silencioso no Salão + Velocidade da Luna
        boolean temControlesPrivacidadeEVelocidade = xml.contains("android:id=\"@+id/btnModoSilenciosoSalao\"")
                && xml.contains("android:id=\"@+id/btnVelocidadeLuna\"");
        checar(temControlesPrivacidadeEVelocidade,
                "Layout inclui controles rápidos de Modo Silencioso no Salão e Velocidade da Luna",
                "Faltando btnModoSilenciosoSalao e/ou btnVelocidadeLuna em activity_main.xml (Abdolrahmani 2018 / Choi 2020)!");

        checar(!MainActivity.deveFalarEmAltoFalante(false, true)
                        && !MainActivity.deveFalarEmAltoFalante(true, false)
                        && MainActivity.deveFalarEmAltoFalante(false, false),
                "Modo Silencioso no Salão bloqueia fala em alto-falante preservando privacidade sonora em locais públicos",
                "deveFalarEmAltoFalante não respeitou o Modo Silencioso no Salão ou TalkBack!");

        float v1 = MainActivity.proximaVelocidadeLuna(1.0f);
        float v2 = MainActivity.proximaVelocidadeLuna(1.18f);
        float v3 = MainActivity.proximaVelocidadeLuna(1.45f);
        checar(v1 > 1.1f && v2 > 1.35f && v3 <= 1.05f,
                "Ciclo de velocidade da Luna (Normal -> Rápida -> Turbo -> Normal) validado conforme Choi et al. (2020)",
                "Ciclo proximaVelocidadeLuna inválido: " + v1 + " -> " + v2 + " -> " + v3);

        // 3. Contra Allset, Goomer, Anota AI, Guiaderodas e SoundPrint: Cartão de Chegada GPS + Senha Curta + Selo de Conforto
        boolean temCartaoChegadaGps = xml.contains("android:id=\"@+id/cardChegadaGpsSenha\"")
                && xml.contains("android:id=\"@+id/tvStatusChegadaGpsSenha\"")
                && xml.contains("android:id=\"@+id/btnLiberarPreparoGps\"");
        checar(temCartaoChegadaGps,
                "Cartão dedicado de Chegada GPS + Senha Curta de Entrega presente na Seção 3",
                "Faltando cardChegadaGpsSenha / tvStatusChegadaGpsSenha / btnLiberarPreparoGps em activity_main.xml!");

        String cartaoVazio = MainActivity.formatarCartaoChegadaGpsSenha(0, "8186", false, "Bar Cais do Sertão");
        String cartaoPronto = MainActivity.formatarCartaoChegadaGpsSenha(2, "8186", false, "Bar Cais do Sertão");
        String cartaoLiberado = MainActivity.formatarCartaoChegadaGpsSenha(2, "8186", true, "Bar Cais do Sertão");
        checar(cartaoVazio != null && cartaoVazio.toLowerCase(java.util.Locale.ROOT).contains("antecipado")
                        && cartaoPronto != null && cartaoPronto.contains("8186")
                        && cartaoLiberado != null && cartaoLiberado.contains("8186")
                        && cartaoLiberado.toLowerCase(java.util.Locale.ROOT).contains("liberado"),
                "Cartão Chegada GPS + Senha Curta cobre os 3 estados (vazio, antecipado com senha e liberado na chegada)",
                "formatarCartaoChegadaGpsSenha não cobriu corretamente os 3 estados!");

        String selo = MainActivity.formatarSeloConfortoEstabelecimento(58, "Silencioso");
        checar(selo != null && selo.contains("58 dB") && selo.toLowerCase(java.util.Locale.ROOT).contains("conforto"),
                "Selo de Conforto Acústico explícito validado: " + selo,
                "formatarSeloConfortoEstabelecimento retornou texto inválido: " + selo);

        // 4. Diretriz de leitura obrigatória de va2/cmp.md registrada no AGENTS.md
        File agentsFile = new File("C:\\topicos-em-ia\\AGENTS.md");
        String agentsTxt = "";
        try {
            if (agentsFile.exists()) {
                agentsTxt = new String(Files.readAllBytes(agentsFile.toPath()), StandardCharsets.UTF_8);
            }
        } catch (Exception ignored) {
        }
        checar(agentsTxt.contains("va2/cmp.md"),
                "AGENTS.md inclui va2/cmp.md na leitura obrigatória antes de trabalhar no projeto",
                "AGENTS.md ainda não lista va2/cmp.md como arquivo de visita obrigatória!");
    }
}
