package br.ufrpe.comandafalada;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Suíte TDD para validação de Layout Profissional, Acessibilidade Nativa Android (TalkBack / WCAG 2.1 AAA)
 * e Arquitetura Competitiva sem reinventar o leitor de tela do sistema.
 */
public class LayoutAcessibilidadeCompetitivoTddTest {

    private static int totalTestes = 0;
    private static int sucessos = 0;
    private static final List<String> falhas = new ArrayList<String>();

    private static final File DIR_APP = resolverDirApp();

    public static void main(String[] args) throws Exception {
        System.out.println("================================================================================");
        System.out.println(">>> INICIANDO SUÍTE TDD: LAYOUT COMPETITIVO, WCAG 2.1 AAA E ACESSIBILIDADE NATIVA");
        System.out.println("================================================================================");

        testarPreservacaoIdsEssenciais();
        testarDesignSystemDrawablesETema();
        testarContrasteWcagPaletaELayout();
        testarAcessibilidadeAvancadaTalkBackEBaixaVisao();
        testarNavegacaoRapidaEBarraInferiorFixa();
        testarHelpersDinamicosDeLayout();
        testarDiferenciaisCompetitivosPesquisaCmpMd();
        testarAcessibilidadeNativaSemReinventarLeitorDeTela();

        System.out.println("\n================================================================================");
        System.out.printf(">>> RELATÓRIO TDD LAYOUT E ACESSIBILIDADE NATIVA: %d/%d TESTES APROVADOS (%d FALHAS)\n",
                sucessos, totalTestes, falhas.size());
        System.out.println("================================================================================");

        if (!falhas.isEmpty()) {
            System.err.println("\n[RED - PONTOS DE MELHORIA / FALHAS DE ACESSIBILIDADE DETECTADAS]:");
            for (int i = 0; i < falhas.size(); i++) {
                System.err.println("  " + (i + 1) + ". " + falhas.get(i));
            }
            System.exit(1);
        } else {
            System.out.println("\n>>> [GREEN] TODOS OS TESTES TDD DE LAYOUT, WCAG E ACESSIBILIDADE NATIVA APROVADOS!");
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

    private static void testarPreservacaoIdsEssenciais() {
        System.out.println("\n--- [TDD Layout 1] Preservação dos IDs Essenciais (Zero Regressão Funcional) ---");
        String xml = lerArquivo("res/layout/activity_main.xml");
        String[] idsObrigatorios = new String[]{
                "scrollPrincipal", "ivIconeApp", "tvTitulo", "tvSubtitulo", "tvResultado",
                "tvTituloCardapio", "tvResumoComanda", "etBuscaQualquerBar",
                "containerEstabelecimentos", "containerCardapio", "containerBancosInstalados",
                "btnComandoVozGeral", "btnLocalizacaoAtual", "btnFiltroRegiao", "btnFiltroEstado",
                "btnFiltroCidade", "btnFiltroCategoria", "btnGoogleMapsRota", "btnGoogleMapsExplorar",
                "btnImportarBarDoMaps", "btnLocalizarBarTexto", "btnFiltroAcustico", "btnFiltroTodos",
                "btnBuscarVozLocal", "btnAbrirCardapioPopUp", "btnPedirPorVoz", "btnCadastrarItemBanco",
                "btnTaxaServico", "btnAlterarTeto", "btnLimparComanda",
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
                "Todos os " + idsObrigatorios.length + " IDs essenciais preservados integralmente em activity_main.xml",
                "IDs obrigatórios ausentes em activity_main.xml: " + ausentes);
    }

    private static void testarDesignSystemDrawablesETema() {
        System.out.println("\n--- [TDD Layout 2] Design System (colors.xml, styles.xml, drawables com ripple) ---");
        String colorsXml = lerArquivo("res/values/colors.xml");
        String stylesXml = lerArquivo("res/values/styles.xml");
        String manifestXml = lerArquivo("AndroidManifest.xml");

        checar(!colorsXml.isEmpty() && colorsXml.contains("cf_bg_canvas") && colorsXml.contains("cf_btn_luna"),
                "res/values/colors.xml define a paleta unificada do Design System Comanda Falada",
                "res/values/colors.xml ausente ou incompleto!");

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

        boolean semCoresReprovadasWcag = !xml.contains("#059669") && !xml.contains("#D97706") && !xml.contains("#0284C7");
        checar(semCoresReprovadasWcag,
                "activity_main.xml eliminou 100% das cores antigas que reprovavam WCAG AA (#059669, #D97706, #0284C7)",
                "activity_main.xml ainda contém cores de botão que reprovam WCAG AA com texto branco!");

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

        checar(totalBotoes >= 20 && botoesSemAllCapsFalse == 0,
                "Todos os " + totalBotoes + " botões possuem android:textAllCaps=\"false\" (melhor legibilidade para baixa visão)",
                botoesSemAllCapsFalse + " de " + totalBotoes + " botões não definem android:textAllCaps=\"false\"!");

        checar(totalBotoes >= 20 && botoesAbaixo48dp == 0,
                "Todos os " + totalBotoes + " botões atendem alvo mínimo de toque >= 48dp (WCAG / Material Design)",
                botoesAbaixo48dp + " botões estão sem minHeight >= 48dp!");

        int headings = contarOcorrencias(xml, "android:accessibilityHeading=\"true\"");
        checar(headings >= 5,
                headings + " títulos de seção marcados com android:accessibilityHeading=\"true\" para salto rápido no TalkBack",
                "Encontrados apenas " + headings + " accessibilityHeading (esperado >= 5 para as 5 seções do app)!");

        checar(xml.contains("android:accessibilityLiveRegion=\"polite\""),
                "Painel de status tvResultado configurado com android:accessibilityLiveRegion=\"polite\"",
                "Painel de status sem android:accessibilityLiveRegion=\"polite\"!");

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
                "Faltando barra de navegação rápida por seções!");

        boolean temBarraInferior = xml.contains("android:id=\"@+id/dockComandaFixa\"")
                && xml.contains("android:id=\"@+id/tvDockResumoComanda\"")
                && xml.contains("android:id=\"@+id/btnDockFechar\"")
                && xml.contains("android:id=\"@+id/btnDockComanda\"")
                && xml.contains("android:id=\"@+id/btnDockPagar\"");
        checar(temBarraInferior,
                "Barra inferior fixa de comanda (Sticky Dock) presente fora do ScrollView com botão Fechar",
                "Faltando barra inferior fixa da comanda ou botão Fechar (btnDockFechar)!");

        int posFimScroll = xml.lastIndexOf("</ScrollView>");
        int posDock = xml.indexOf("android:id=\"@+id/dockComandaFixa\"");
        int posDockFechar = xml.indexOf("android:id=\"@+id/btnDockFechar\"");
        checar(posFimScroll > 0 && posDock > posFimScroll && posDockFechar > posDock,
                "Barra inferior fixa com botão Fechar posicionada fora do ScrollView para ficar sempre acessível na base da tela",
                "dockComandaFixa e btnDockFechar devem ficar após </ScrollView>!");

        boolean temBotoesFecharSecoes = xml.contains("android:id=\"@+id/btnFecharCardapio\"")
                && xml.contains("android:id=\"@+id/btnFecharComanda\"")
                && xml.contains("android:id=\"@+id/btnFecharPagamento\"");
        checar(temBotoesFecharSecoes,
                "Seções Cardápio, Comanda e Pagamento possuem botão Fechar para voltar à tela inicial",
                "Faltando btnFecharCardapio, btnFecharComanda ou btnFecharPagamento em activity_main.xml!");

        String msgVolta = AcessibilidadeTalkBackHelper.formatarMensagemVoltaTelaInicial("Bar Central");
        checar(msgVolta != null && msgVolta.toLowerCase(java.util.Locale.ROOT).contains("tela inicial") && !contemEmoji(msgVolta),
                "Mensagem de retorno à tela inicial clara e sem emojis: " + msgVolta,
                "formatarMensagemVoltaTelaInicial retornou mensagem inválida ou com emoji: " + msgVolta);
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

        String cabCat = MainActivity.formatarCabecalhoCategoriaCardapio("Entrada", 3);
        String cabCatSing = MainActivity.formatarCabecalhoCategoriaCardapio("Sobremesa", 1);
        checar(cabCat != null && cabCat.contains("3 itens") && cabCatSing != null && cabCatSing.contains("1 item")
                        && !contemEmoji(cabCat) && !contemEmoji(cabCatSing),
                "Subcabeçalhos do cardápio informam categoria e contagem exata sem emojis (" + cabCat + " / " + cabCatSing + ")",
                "formatarCabecalhoCategoriaCardapio sem contagem clara ou contendo emoji: " + cabCat);

        checar(MainActivity.usaSubcabecalhosAcessiveisNoCardapio(),
                "Categorias dinâmicas do cardápio ativam accessibilityHeading para salto rápido no TalkBack",
                "Categorias internas do cardápio ainda não ativam accessibilityHeading!");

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
                        && cartaoPronto != null && cartaoPronto.contains("8186") && !contemEmoji(cartaoPronto)
                        && cartaoLiberado != null && cartaoLiberado.contains("8186") && !contemEmoji(cartaoLiberado)
                        && cartaoLiberado.toLowerCase(java.util.Locale.ROOT).contains("liberado"),
                "Cartão Chegada GPS + Senha Curta cobre os 3 estados com texto limpo (sem emojis)",
                "formatarCartaoChegadaGpsSenha incompleto ou com emoji!");

        String selo = MainActivity.formatarSeloConfortoEstabelecimento(58, "Silencioso");
        checar(selo != null && selo.contains("58 dB") && selo.toLowerCase(java.util.Locale.ROOT).contains("conforto") && !contemEmoji(selo),
                "Selo de Conforto Acústico explícito e limpo validado: " + selo,
                "formatarSeloConfortoEstabelecimento inválido ou com emoji: " + selo);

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

    private static void testarAcessibilidadeNativaSemReinventarLeitorDeTela() {
        System.out.println("\n--- [TDD Layout 8] Acessibilidade Nativa Android (100% Leitor de Tela do Sistema, Zero Anti-Patterns) ---");
        String xml = lerArquivo("res/layout/activity_main.xml");
        String javaMain = lerArquivo("src/br/ufrpe/comandafalada/MainActivity.java");

        // 1. Remover componentes rejeitados pela comunidade cega que reinventam o leitor de tela
        boolean semBotoesRejeitadosXml = !xml.contains("btnOuvirComanda")
                && !xml.contains("btnModoSilenciosoSalao")
                && !xml.contains("btnVelocidadeLuna");
        checar(semBotoesRejeitadosXml,
                "activity_main.xml removeu botões rejeitados que duplicam o leitor de tela (btnOuvirComanda, btnModoSilenciosoSalao, btnVelocidadeLuna)",
                "activity_main.xml ainda contém botões rejeitados de TTS/leitura paralela!");

        boolean semTtsProprioJava = !javaMain.contains("TextToSpeech")
                && !javaMain.contains("ttsLuna")
                && !javaMain.contains("btnOuvirComanda")
                && !javaMain.contains("btnModoSilenciosoSalao")
                && !javaMain.contains("btnVelocidadeLuna");
        checar(semTtsProprioJava,
                "MainActivity.java delega 100% da leitura de tela ao leitor do sistema (zero TextToSpeech interno)",
                "MainActivity.java ainda mantém sintetizador TextToSpeech interno ou controles paralelos de voz!");

        // 2. Remover APIs depreciadas (announceForAccessibility / TYPE_ANNOUNCEMENT) que causam leitura duplicada com LiveRegion
        boolean semAnnounceDepreciado = !javaMain.contains("announceForAccessibility")
                && !javaMain.contains("TYPE_ANNOUNCEMENT");
        checar(semAnnounceDepreciado,
                "MainActivity.java não usa announceForAccessibility nem TYPE_ANNOUNCEMENT (evita leitura duplicada com accessibilityLiveRegion)",
                "MainActivity.java ainda chama announceForAccessibility ou TYPE_ANNOUNCEMENT (depreciados pelo Android)!");

        // 3. EditText sem contentDescription e associado via labelFor
        Pattern pEdit = Pattern.compile("<EditText\\b[^>]*>", Pattern.DOTALL);
        Matcher mEdit = pEdit.matcher(xml);
        boolean editTextSemContentDesc = true;
        if (mEdit.find()) {
            editTextSemContentDesc = !mEdit.group().contains("android:contentDescription");
        }
        checar(editTextSemContentDesc && xml.contains("android:labelFor=\"@+id/etBuscaQualquerBar\""),
                "EditText de busca não usa contentDescription e possui TextView associado via android:labelFor",
                "Anti-pattern Android: EditText ainda usa contentDescription ou falta android:labelFor!");

        // 4. Switch nativo para a taxa de 10% do garçom
        Pattern pSwitchTaxa = Pattern.compile("<Switch\\b[^>]*android:id=\"@\\+id/btnTaxaServico\"[^>]*>", Pattern.DOTALL);
        checar(pSwitchTaxa.matcher(xml).find(),
                "Taxa de 10% do garçom utiliza componente nativo <Switch> (anúncio automático de estado pelo TalkBack)",
                "Taxa de 10% ainda usa <Button> improvisado em vez de <Switch> nativo do Android!");

        // 5. Ícone decorativo do cabeçalho oculto da árvore de acessibilidade
        Pattern pIcone = Pattern.compile("<ImageView\\b[^>]*android:id=\"@\\+id/ivIconeApp\"[^>]*>", Pattern.DOTALL);
        Matcher mIcone = pIcone.matcher(xml);
        boolean iconeDecorativoOculto = mIcone.find()
                && mIcone.group().contains("android:importantForAccessibility=\"no\"")
                && !mIcone.group().contains("android:contentDescription");
        checar(iconeDecorativoOculto,
                "Ícone decorativo ivIconeApp marcado com importantForAccessibility=\"no\" (evita ruído no topo da tela)",
                "ivIconeApp ainda força leitura de descrição longa em vez de importantForAccessibility=\"no\"!");

        // 6. Zero frases redundantes ("Toque duas vezes" / "Botão ...") em XML e Java
        String xmlLower = xml.toLowerCase(java.util.Locale.ROOT);
        String javaLower = javaMain.toLowerCase(java.util.Locale.ROOT);
        boolean semRedundanciaGestos = !xmlLower.contains("toque duas vezes")
                && !javaLower.contains("toque duas vezes")
                && !xml.contains("android:contentDescription=\"Botão ");
        checar(semRedundanciaGestos,
                "XML e Java eliminaram frases redundantes ('Toque duas vezes', 'Botão ...') que o TalkBack já anuncia nativamente",
                "Ainda existem frases redundantes ('Toque duas vezes' ou 'Botão ...') em contentDescription!");

        // 7. Zero emojis nos textos visíveis de XML e nos rótulos de filtro acústico
        boolean semEmojisXml = !contemEmoji(xml);
        checar(semEmojisXml,
                "activity_main.xml possui 0 emojis em botões e textos (evita leitura de nomes de emojis no TalkBack)",
                "activity_main.xml ainda contém emojis que geram ruído no leitor de tela!");

        boolean semEmojisFiltroAcustico = true;
        for (MainActivity.ModoFiltroAcustico modo : MainActivity.ModoFiltroAcustico.values()) {
            if (contemEmoji(modo.rotuloBotao) || contemEmoji(modo.descricaoTalkBack)) {
                semEmojisFiltroAcustico = false;
            }
        }
        checar(semEmojisFiltroAcustico,
                "ModoFiltroAcustico possui rótulos 100% limpos sem emojis",
                "ModoFiltroAcustico ainda contém emojis nos rótulos!");

        // 8. Ações personalizadas nativas de acessibilidade nos cartões dinâmicos
        checar(javaMain.contains("AccessibilityDelegate") && javaMain.contains("AccessibilityAction"),
                "Cartões dinâmicos usam AccessibilityDelegate com AccessibilityAction nativa do Android para reduzir gestos no TalkBack",
                "Falta configurar AccessibilityDelegate / AccessibilityAction nativa nos cartões dinâmicos!");
    }
}
