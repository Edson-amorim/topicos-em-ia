package br.ufrpe.comandafalada;

import android.database.sqlite.SQLiteDatabase;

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
}
