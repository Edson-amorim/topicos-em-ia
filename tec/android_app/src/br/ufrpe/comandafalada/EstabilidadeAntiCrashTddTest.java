package br.ufrpe.comandafalada;

import android.database.sqlite.SQLiteDatabase;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * Suíte TDD para prevenção de crashes e ANR ("O Comanda Falada parou de funcionar").
 * Valida:
 * 1. Persistência do ecossistema em transação única em lote (eliminando 140+ fsyncs no onCreate);
 * 2. Classificação geoespacial priorizando Haversine offline (0ms) antes de Geocoder síncrono;
 * 3. Limite seguro de renderização de cards no onCreate sem filtro de cidade (evitando travar UI/TalkBack);
 * 4. Proteção contra WindowManager.BadTokenException em diálogos quando a Activity está finalizando;
 * 5. Proteção contra NullPointerException e StringIndexOutOfBoundsException em utilitários e ações;
 * 6. Proteção contra crash de SQLite em onDowngrade.
 */
public class EstabilidadeAntiCrashTddTest {

    private static int totalTestes = 0;
    private static int sucessos = 0;
    private static final List<String> falhas = new ArrayList<String>();

    public static void main(String[] args) {
        System.out.println("================================================================================");
        System.out.println(">>> INICIANDO SUÍTE TDD: ESTABILIDADE E PREVENÇÃO DE CRASH / ANR");
        System.out.println("================================================================================");

        testarTransacaoUnicaEmLoteNoEcossistema();
        testarPriorizacaoHaversineOfflineContraAnrGeocoder();
        testarLimiteSeguroRenderizacaoListaInicial();
        testarProtecaoBadTokenExceptionEmDialogos();
        testarProtecaoNullPointerEStringIndexOutOfBounds();
        testarProtecaoOnDowngradeNoSqlite();
        testarAberturaRapidaSemBloqueioDaMainThread();

        System.out.println("\n================================================================================");
        System.out.printf(">>> RELATÓRIO TDD ESTABILIDADE: %d/%d TESTES APROVADOS (%d FALHAS)\n",
                sucessos, totalTestes, falhas.size());
        System.out.println("================================================================================");

        if (!falhas.isEmpty()) {
            System.err.println("\n[RED - RISCOS DE CRASH/ANR DETECTADOS]:");
            for (int i = 0; i < falhas.size(); i++) {
                System.err.println("  " + (i + 1) + ". " + falhas.get(i));
            }
            System.exit(1);
        } else {
            System.out.println("\n>>> [GREEN] TODOS OS TESTES TDD DE ESTABILIDADE APROVADOS!");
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

    private static void testarTransacaoUnicaEmLoteNoEcossistema() {
        System.out.println("\n--- [TDD Crash 1] Transação Única em Lote no SQLite (Anti-ANR no onCreate) ---");
        checar(MainActivity.usaTransacaoEmLoteNoEcossistema(),
                "Ecossistema usa transação única em lote (sincronizarCatalogoNoBanco) em vez de 140+ transações individuais",
                "Risco de ANR/Crash: ecossistema ainda executa dezenas/centenas de transações SQLite separadas na Main Thread!");
    }

    private static void testarPriorizacaoHaversineOfflineContraAnrGeocoder() {
        System.out.println("\n--- [TDD Crash 2] Priorização do Classificador Haversine Offline (0ms) ---");
        checar(EngineIALocalizacao.devePriorizarHaversineOffline(0.5),
                "Coordenadas próximas a cidade conhecida (0.5 km) usam Haversine instantâneo sem travar Main Thread no Geocoder",
                "Risco de ANR: Geocoder síncrono de rede era chamado na Main Thread antes do Haversine offline!");

        checar(EngineIALocalizacao.devePriorizarHaversineOffline(25.0),
                "Coordenadas dentro de 35 km de centróide conhecido usam Haversine instantâneo",
                "Raio de prioridade Haversine offline insuficiente (< 25 km)!");

        checar(!EngineIALocalizacao.devePriorizarHaversineOffline(80.0),
                "Coordenadas distantes (> 35 km de centróides) podem consultar Geocoder como complemento",
                "Coordenadas muito distantes deveriam permitir fallback para Geocoder!");
    }

    private static void testarLimiteSeguroRenderizacaoListaInicial() {
        System.out.println("\n--- [TDD Crash 3] Limite Seguro de Views na Abertura Inicial ---");
        int limiteSemFiltro = MainActivity.calcularLimiteRenderizacaoLista(164, false, false);
        checar(limiteSemFiltro > 0 && limiteSemFiltro <= 35,
                "Sem filtro de cidade, renderização inicial limita a " + limiteSemFiltro + " cards (evita travar UI/TalkBack com 164+ cards)",
                "Risco de ANR: sem filtro de cidade o app renderiza " + limiteSemFiltro + " cards (quase 500 Views) de uma vez no onCreate!");

        int limiteComFiltroSlm = MainActivity.calcularLimiteRenderizacaoLista(29, true, false);
        checar(limiteComFiltroSlm == 29,
                "Com filtro de cidade ativo (São Lourenço da Mata: 29 locais), exibe todos os 29 estabelecimentos",
                "Filtro de cidade cortou locais indevidamente (" + limiteComFiltroSlm + " != 29)!");

        int limiteExpandido = MainActivity.calcularLimiteRenderizacaoLista(164, false, true);
        checar(limiteExpandido == 164,
                "Quando o usuário toca em expandir todos, exibe os 164 locais",
                "Expansão manual não exibiu todos os locais!");
    }

    private static void testarProtecaoBadTokenExceptionEmDialogos() {
        System.out.println("\n--- [TDD Crash 4] Proteção contra BadTokenException em AlertDialog ---");
        checar(!MainActivity.podeExibirDialogoNaActivity(true, false),
                "Bloqueia exibição de AlertDialog quando Activity está finalizando (isFinishing=true)",
                "Risco de BadTokenException: tentaria exibir AlertDialog com Activity finalizando!");

        checar(!MainActivity.podeExibirDialogoNaActivity(false, true),
                "Bloqueia exibição de AlertDialog quando Activity está destruída (isDestroyed=true)",
                "Risco de BadTokenException: tentaria exibir AlertDialog com Activity destruída!");

        checar(MainActivity.podeExibirDialogoNaActivity(false, false),
                "Permite exibição de AlertDialog quando Activity está ativa",
                "Bloqueou indevidamente exibição de AlertDialog com Activity ativa!");
    }

    private static void testarProtecaoNullPointerEStringIndexOutOfBounds() {
        System.out.println("\n--- [TDD Crash 5] Proteção contra NullPointerException e StringIndexOutOfBounds ---");
        boolean semNpe = false;
        try {
            String nome = MainActivity.obterNomeEstabelecimentoSeguro(null);
            semNpe = (nome != null && !nome.trim().isEmpty());
        } catch (Throwable t) {
            semNpe = false;
        }
        checar(semNpe,
                "obterNomeEstabelecimentoSeguro(null) retorna fallback seguro sem lançar NullPointerException",
                "Crash reproduzido: obterNomeEstabelecimentoSeguro(null) lançou NullPointerException!");

        boolean semSiobe = false;
        try {
            String r1 = MainActivity.capitalizarFraseSeguro("   ");
            String r2 = MainActivity.capitalizarFraseSeguro("");
            String r3 = MainActivity.capitalizarFraseSeguro(null);
            semSiobe = "".equals(r1) && "".equals(r2) && "".equals(r3);
        } catch (Throwable t) {
            semSiobe = false;
        }
        checar(semSiobe,
                "capitalizarFraseSeguro trata espaços, vazio e null sem StringIndexOutOfBoundsException",
                "Crash reproduzido: capitalizarFraseSeguro falhou para entrada vazia/espaços!");
    }

    private static void testarProtecaoOnDowngradeNoSqlite() {
        System.out.println("\n--- [TDD Crash 6] Proteção onDowngrade no ComandaBancoDadosHelper ---");
        boolean possuiOnDowngrade = false;
        try {
            ComandaBancoDadosHelper.class.getDeclaredMethod("onDowngrade", SQLiteDatabase.class, int.class, int.class);
            possuiOnDowngrade = true;
        } catch (NoSuchMethodException e) {
            possuiOnDowngrade = false;
        }
        checar(possuiOnDowngrade,
                "ComandaBancoDadosHelper sobrescreve onDowngrade para nunca lançar SQLiteException ao reinstalar",
                "Risco de crash SQLite: ComandaBancoDadosHelper não sobrescreve onDowngrade!");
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

    private static void testarAberturaRapidaSemBloqueioDaMainThread() {
        System.out.println("\n--- [TDD Startup 7] Abertura Rápida (Cold Start sem SQLite/IPC/Regex Pesado na Main Thread) ---");

        // 1. Flag arquitetural de inicialização assíncrona fora da Main Thread
        checar(MainActivity.usaInicializacaoAssincronaNaAbertura(),
                "Abertura do app utiliza inicialização assíncrona fora da Main Thread (SQLite, bancos e ecossistema em background)",
                "Gargalo de abertura: MainActivity ainda executa SQLite/IPC/ecossistema de forma síncrona na Main Thread!");

        // 2. Lote inicial enxuto no primeiro frame sem filtro de cidade (<= 15 cards)
        int limitePrimeiroFrame = MainActivity.calcularLimiteRenderizacaoLista(164, false, false);
        checar(limitePrimeiroFrame > 0 && limitePrimeiroFrame <= 15,
                "Primeiro frame sem filtro renderiza lote enxuto de " + limitePrimeiroFrame + " cards (<= 15, abertura instantânea)",
                "Gargalo de UI no cold start: primeiro frame ainda infla " + limitePrimeiroFrame + " cards (> 15)!");

        // 3. Regex pré-compilados em ComandaPixUtilitarios.normalizarTexto (evita milhares de Pattern.compile no startup)
        String javaMain = lerArquivoApp("src/br/ufrpe/comandafalada/MainActivity.java");
        String javaUtil = lerArquivoApp("src/br/ufrpe/comandafalada/ComandaPixUtilitarios.java");
        checar((javaMain.contains("PATTERN_DIACRITICOS") || javaUtil.contains("PATTERN_DIACRITICOS"))
                        && (javaMain.contains("Pattern.compile") || javaUtil.contains("Pattern.compile")),
                "Normalização pré-compila Patterns estáticos para normalizarTexto (elimina > 100 mil Pattern.compile)",
                "Gargalo de CPU no cold start: normalizarTexto ainda compila regex toda vez!");

        // 4. onCreate não dispara SQLite síncrono nem 17 IPCs síncronos do PackageManager antes do primeiro frame
        int idxOnCreate = javaMain.indexOf("protected void onCreate(");
        int idxOnResume = javaMain.indexOf("protected void onResume()");
        String corpoOnCreate = (idxOnCreate > 0 && idxOnResume > idxOnCreate)
                ? javaMain.substring(idxOnCreate, idxOnResume)
                : "";
        checar(!corpoOnCreate.contains("inicializarCatalogoESessaoComBancoSQLite();")
                        && corpoOnCreate.contains("iniciarCargaAssincronaPosAbertura()"),
                "onCreate monta catálogo base leve em memória e agenda carga pesada (SQLite/bancos/GPS) em background",
                "Gargalo de abertura: onCreate ainda bloqueia a Main Thread chamando inicializarCatalogoESessaoComBancoSQLite() sincronamente!");

        checar(!corpoOnCreate.contains("renderizarBancosInstalados();"),
                "onCreate não executa 17 chamadas IPC síncronas ao PackageManager antes do primeiro frame",
                "Gargalo de IPC no cold start: onCreate ainda chama renderizarBancosInstalados() sincronamente na Main Thread!");

        // 5. SQLite otimizado com índice em cardapio_itens(estabelecimento_id) e lookup de colunas fora do loop
        String javaBanco = lerArquivoApp("src/br/ufrpe/comandafalada/ComandaBancoDadosHelper.java");
        checar(javaBanco.contains("idx_cardapio_estabelecimento"),
                "ComandaBancoDadosHelper cria índice SQLite idx_cardapio_estabelecimento em cardapio_itens",
                "Falta índice SQLite em cardapio_itens(estabelecimento_id)!");

        int idxCarregarBanco = javaBanco.indexOf("public List<MainActivity.Estabelecimento> carregarEstabelecimentosDoBanco()");
        int idxFimCarregarBanco = javaBanco.indexOf("public void salvarComandaAtivaNoBanco(");
        String corpoCarregarBanco = (idxCarregarBanco > 0 && idxFimCarregarBanco > idxCarregarBanco)
                ? javaBanco.substring(idxCarregarBanco, idxFimCarregarBanco)
                : "";
        checar(!corpoCarregarBanco.contains("while (cItens.moveToNext()) {\r\n                String estId = cItens.getString(cItens.getColumnIndexOrThrow")
                        && corpoCarregarBanco.contains("int colEstId ="),
                "carregarEstabelecimentosDoBanco resolve índices de colunas uma única vez fora do loop",
                "Gargalo SQLite: carregarEstabelecimentosDoBanco chama getColumnIndexOrThrow milhares de vezes dentro do loop!");

        // 6. Benchmark real de carregamento e filtragem do catálogo real verificado (5 ciclos completos < 400 ms)
        List<MainActivity.Estabelecimento> warmup = CatalogoEstabelecimentosRepositorio.carregarEstabelecimentosBase();
        CatalogoEstabelecimentosRepositorio.filtrarEstabelecimentos(warmup, "Nordeste", "PE", "São Lourenço da Mata", "Todas as Categorias", MainActivity.ModoFiltroAcustico.TODOS, "");

        long inicioNs = System.nanoTime();
        int totalProcessados = 0;
        for (int i = 0; i < 5; i++) {
            List<MainActivity.Estabelecimento> cat = CatalogoEstabelecimentosRepositorio.carregarEstabelecimentosBase();
            totalProcessados += cat.size();
            CatalogoEstabelecimentosRepositorio.filtrarEstabelecimentos(cat, "Todas as Regiões", "TODOS", "TODAS", "Todas as Categorias", MainActivity.ModoFiltroAcustico.TODOS, "");
        }
        long duracaoMs = (System.nanoTime() - inicioNs) / 1_000_000L;
        checar(totalProcessados >= 125 && duracaoMs < 400L,
                "Benchmark real: carga e filtragem de " + totalProcessados + " estabelecimentos reais concluída em " + duracaoMs + " ms (< 400 ms)",
                "Gargalo de CPU: carga do catálogo real levou " + duracaoMs + " ms (>= 400 ms) para " + totalProcessados + " locais!");
    }
}
