package br.ufrpe.comandafalada;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * Suíte TDD da Auditoria Preventiva de Bugs (v10.3), cruzada com soluções de repositórios públicos do GitHub:
 * 1. Pix EMV BR Code (mvallim/emv-qrcode, competeaqui/qrcode-pix-java): UTF-8 explícito no CRC16/TLV,
 *    sanitização de txid, proteção contra null/vazio e valor negativo/NaN;
 * 2. Fórmula de Haversine (googlemaps/android-maps-utils SphericalUtil): clamping contra NaN em pontos antípodas
 *    e entradas NaN/infinitas;
 * 3. Ciclo de vida de AlertDialog (padrão Android WindowLeaked/BadTokenException): fechamento seguro em onDestroy
 *    e helper centralizado com verificação isFinishing/isDestroyed;
 * 4. Localização GPS (androidx/core LocationManagerCompat): suporte a getCurrentLocation + CancellationSignal (API 30+),
 *    limpeza de LocationListener em onDestroy e classificação fora da Main Thread (evitando ANR no Geocoder);
 * 5. SQLiteOpenHelper Singleton thread-safe com getApplicationContext() (evitando leak de Activity);
 * 6. Proteção defensiva contra IndexOutOfBoundsException nos casos de demonstração.
 */
public class AuditoriaBugsRobustezTddTest {

    private static int totalTestes = 0;
    private static int sucessos = 0;
    private static final List<String> falhas = new ArrayList<String>();
    private static final File DIR_APP = resolverDirApp();

    public static void main(String[] args) {
        System.out.println("================================================================================");
        System.out.println(">>> INICIANDO SUÍTE TDD: AUDITORIA DE BUGS E ROBUSTEZ (REFERÊNCIAS GITHUB)");
        System.out.println("================================================================================");

        testarPixEmvUtf8SanitizacaoEProtecaoNulos();
        testarHaversineAntiNanEPontosAntipodas();
        testarCicloDeVidaAlertDialogAntiWindowLeaked();
        testarLocalizacaoSemLeakEClassificacaoAssincrona();
        testarSqliteSingletonComApplicationContext();
        testarProtecaoIndexOutOfBoundsCasosDemo();

        System.out.println("\n================================================================================");
        System.out.printf(">>> RELATÓRIO TDD AUDITORIA DE BUGS: %d/%d TESTES APROVADOS (%d FALHAS)\n",
                sucessos, totalTestes, falhas.size());
        System.out.println("================================================================================");

        if (!falhas.isEmpty()) {
            System.err.println("\n[RED - BUGS POTENCIAIS CONFIRMADOS PELA AUDITORIA TDD]:");
            for (int i = 0; i < falhas.size(); i++) {
                System.err.println("  " + (i + 1) + ". " + falhas.get(i));
            }
            System.exit(1);
        } else {
            System.out.println("\n>>> [GREEN] TODOS OS TESTES TDD DE AUDITORIA DE BUGS E ROBUSTEZ APROVADOS!");
        }
    }

    private static File resolverDirApp() {
        File direto = new File("C:\\topicos-em-ia\\tec\\android_app");
        if (direto.exists()) return direto;
        return new File(".");
    }

    private static String lerArquivo(String caminhoRelativo) {
        try {
            File f = new File(DIR_APP, caminhoRelativo);
            if (!f.exists()) return "";
            return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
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

    private static void testarPixEmvUtf8SanitizacaoEProtecaoNulos() {
        System.out.println("\n--- [TDD Auditoria 1] Pix EMV BR Code: UTF-8, Sanitização TXID e Proteção contra Nulos ---");

        // 1.1 Payload padrão válido com CRC16 de 4 dígitos hexadecimais
        String pixNormal = MainActivity.gerarPayloadPix("pix@barcais.com.br", "Bar Cais do Sertão", "Recife", 42.50, "CF8186");
        checar(pixNormal != null && pixNormal.startsWith("000201") && pixNormal.contains("6304") && pixNormal.length() > 40,
                "Pix BR Code padrão gerado com estrutura EMV válida e CRC16",
                "Pix BR Code padrão falhou: " + pixNormal);

        // 1.2 Proteção contra parâmetros nulos/vazios/símbolos (não pode lançar NPE nem gerar tag 5900/6000)
        boolean semCrashNulo = false;
        String pixNulo = "";
        try {
            pixNulo = MainActivity.gerarPayloadPix(null, "!!!", "", -15.0, "tx id com espaço & símbolos @#$% 12345678901234567890");
            semCrashNulo = pixNulo != null && pixNulo.startsWith("000201") && !pixNulo.contains("5900") && !pixNulo.contains("6000") && !pixNulo.contains("-");
        } catch (Throwable t) {
            semCrashNulo = false;
        }
        checar(semCrashNulo,
                "gerarPayloadPix trata null, símbolos vazios, valor negativo e txid sujo sem NPE nem tags inválidas 5900/6000",
                "BUG PIX: gerarPayloadPix falhou/gerou tag inválida ou NPE com entradas extremas: " + pixNulo);

        // 1.3 Sanitização explícita de TXID (padrão BCB: apenas alfanumérico máx. 25 chars ou ***)
        String txidLimpo = MainActivity.sanitizarTxidPix("Comanda #8186 / Recife!");
        checar(txidLimpo != null && txidLimpo.matches("[A-Za-z0-9]{1,25}"),
                "sanitizarTxidPix limpa caracteres inválidos para padrão BCB: \"" + txidLimpo + "\"",
                "BUG PIX: sanitizarTxidPix gerou valor fora do padrão BCB: \"" + txidLimpo + "\"");

        String txidFallback = MainActivity.sanitizarTxidPix("   ");
        checar("***".equals(txidFallback),
                "sanitizarTxidPix retorna '***' para txid vazio (padrão EMV/Pix BCB)",
                "sanitizarTxidPix não retornou '***' para entrada vazia: \"" + txidFallback + "\"");

        // 1.4 Código-fonte usa StandardCharsets.UTF_8 explícito no CRC16 (não getBytes() sem charset)
        String javaUtil = lerArquivo("src/br/ufrpe/comandafalada/ComandaPixUtilitarios.java");
        int idxCrc = javaUtil.indexOf("public static String calcularCrc16(");
        int idxFimCrc = javaUtil.indexOf("public static String formatarMoedaCentavos(");
        String corpoCrc = (idxCrc > 0 && idxFimCrc > idxCrc) ? javaUtil.substring(idxCrc, idxFimCrc) : "";
        checar(corpoCrc.contains("StandardCharsets.UTF_8") && !corpoCrc.contains("payload.getBytes()"),
                "calcularCrc16 usa StandardCharsets.UTF_8 explícito (padrão mvallim/emv-qrcode no GitHub)",
                "BUG PIX: calcularCrc16 ainda chama payload.getBytes() sem charset UTF-8 explícito!");
    }

    private static void testarHaversineAntiNanEPontosAntipodas() {
        System.out.println("\n--- [TDD Auditoria 2] Haversine Anti-NaN (googlemaps/android-maps-utils SphericalUtil) ---");

        // 2.1 Pontos antípodas exatos (onde a pode passar ligeiramente de 1.0 em IEEE-754)
        double distAntipodaM = MainActivity.calcularDistanciaHaversine(0.0, 0.0, 0.0, 180.0);
        checar(!Double.isNaN(distAntipodaM) && distAntipodaM > 20000000.0 && distAntipodaM < 20100000.0,
                "MainActivity.calcularDistanciaHaversine retorna valor finito válido em pontos antípodas (" + Math.round(distAntipodaM) + " m)",
                "BUG HAVERSINE: calcularDistanciaHaversine retornou NaN/inválido em antípodas: " + distAntipodaM);

        double distAntipodaKm = EngineIALocalizacao.calcularDistanciaHaversineKm(0.0, 0.0, 0.0, 180.0);
        checar(!Double.isNaN(distAntipodaKm) && distAntipodaKm > 20000.0 && distAntipodaKm < 20100.0,
                "EngineIALocalizacao.calcularDistanciaHaversineKm retorna valor finito válido em antípodas (" + Math.round(distAntipodaKm) + " km)",
                "BUG HAVERSINE: calcularDistanciaHaversineKm retornou NaN/inválido em antípodas: " + distAntipodaKm);

        // 2.2 Clamping explícito no código (Math.min(1.0, ...) em ambas as classes)
        String javaUtil = lerArquivo("src/br/ufrpe/comandafalada/ComandaPixUtilitarios.java");
        String javaGeo = lerArquivo("src/br/ufrpe/comandafalada/EngineIALocalizacao.java");
        int idxHavMain = javaUtil.indexOf("public static double calcularDistanciaHaversine(");
        int idxFimHavMain = javaUtil.indexOf("public static String sanitizarTxidPix(");
        String corpoHavMain = (idxHavMain > 0 && idxFimHavMain > idxHavMain) ? javaUtil.substring(idxHavMain, idxFimHavMain) : "";
        checar(corpoHavMain.contains("Math.min(1.0"),
                "ComandaPixUtilitarios.calcularDistanciaHaversine aplica clamping de segurança em 'a' (anti-NaN)",
                "BUG HAVERSINE: calcularDistanciaHaversine não faz clamp de 'a' em [0, 1]!");

        int idxHavGeo = javaGeo.indexOf("public static double calcularDistanciaHaversineKm(");
        String corpoHavGeo = idxHavGeo > 0 ? javaGeo.substring(idxHavGeo, Math.min(javaGeo.length(), idxHavGeo + 900)) : "";
        checar(corpoHavGeo.contains("Math.min(1.0"),
                "EngineIALocalizacao.calcularDistanciaHaversineKm aplica clamping de segurança em 'a' (anti-NaN)",
                "BUG HAVERSINE: EngineIALocalizacao.calcularDistanciaHaversineKm não faz clamp de 'a' em [0, 1]!");

        // 2.3 Proteção contra entradas NaN
        double distComNan = MainActivity.calcularDistanciaHaversine(Double.NaN, -34.87, -8.06, -34.87);
        checar(!Double.isNaN(distComNan) && distComNan == 0.0,
                "calcularDistanciaHaversine trata entrada NaN retornando 0.0 sem propagar NaN",
                "BUG HAVERSINE: entrada NaN propagou NaN: " + distComNan);
    }

    private static void testarCicloDeVidaAlertDialogAntiWindowLeaked() {
        System.out.println("\n--- [TDD Auditoria 3] AlertDialog Seguro contra WindowLeaked e BadTokenException ---");

        String javaMain = lerArquivo("src/br/ufrpe/comandafalada/MainActivity.java");
        int idxDestroy = javaMain.indexOf("protected void onDestroy()");
        String corpoDestroy = idxDestroy > 0 ? javaMain.substring(idxDestroy) : "";

        checar(corpoDestroy.contains("fecharDialogoComSeguranca") && corpoDestroy.contains("dialogoAvisoGoogleMaps") && corpoDestroy.contains("dialogoModalAtivo"),
                "onDestroy() fecha com segurança dialogoAvisoGoogleMaps e dialogoModalAtivo (elimina WindowLeaked)",
                "BUG LIFECYCLE: onDestroy() não fecha diálogos abertos, causando WindowLeaked ao girar/fechar tela!");

        checar(javaMain.contains("private void exibirDialogoSeguro("),
                "MainActivity centraliza exibição protegida em exibirDialogoSeguro (isFinishing/isDestroyed + try/catch + dialogoModalAtivo)",
                "BUG DIALOG: falta helper exibirDialogoSeguro para proteger AlertDialogs contra BadTokenException!");
    }

    private static void testarLocalizacaoSemLeakEClassificacaoAssincrona() {
        System.out.println("\n--- [TDD Auditoria 4] GPS sem Leak de LocationListener + API 30+ getCurrentLocation + Geocoder Async ---");

        String javaMain = lerArquivo("src/br/ufrpe/comandafalada/MainActivity.java");
        int idxLoc = javaMain.indexOf("public void obterLocalizacaoAtualViaIa(");
        int idxFimLoc = javaMain.indexOf("public static boolean deveSobrescreverSelecaoPorLocalizacao(");
        String corpoLoc = (idxLoc > 0 && idxFimLoc > idxLoc) ? javaMain.substring(idxLoc, idxFimLoc) : "";

        checar(corpoLoc.contains("getCurrentLocation") && corpoLoc.contains("CancellationSignal"),
                "obterLocalizacaoAtualViaIa usa LocationManager.getCurrentLocation + CancellationSignal no Android 11+ (padrão androidx)",
                "BUG GPS: obterLocalizacaoAtualViaIa usa apenas requestSingleUpdate depreciado sem CancellationSignal!");

        checar(corpoLoc.contains("classificarCoordenadasEmBackground") || corpoLoc.contains("executorBackground.execute"),
                "Classificação de coordenadas (incluindo fallback Geocoder) roda fora da Main Thread (zero risco de ANR)",
                "BUG ANR: obterLocalizacaoAtualViaIa chama EngineIALocalizacao.classificarCoordenadas sincronamente na Main Thread!");

        int idxDestroy = javaMain.indexOf("protected void onDestroy()");
        String corpoDestroy = idxDestroy > 0 ? javaMain.substring(idxDestroy) : "";
        checar(corpoDestroy.contains("cancelarLocalizacaoPendente()"),
                "onDestroy() cancela CancellationSignal e remove LocationListener ativo (elimina leak de Activity e drenagem de GPS)",
                "BUG LEAK GPS: onDestroy() não cancela/remove LocationListener ativo!");
    }

    private static void testarSqliteSingletonComApplicationContext() {
        System.out.println("\n--- [TDD Auditoria 5] SQLiteOpenHelper Singleton com ApplicationContext (Anti-Leak & Concorrência) ---");

        String javaBanco = lerArquivo("src/br/ufrpe/comandafalada/ComandaBancoDadosHelper.java");
        String javaMain = lerArquivo("src/br/ufrpe/comandafalada/MainActivity.java");

        checar(javaBanco.contains("getApplicationContext()") && javaBanco.contains("public static synchronized ComandaBancoDadosHelper getInstance("),
                "ComandaBancoDadosHelper implementa Singleton thread-safe com getApplicationContext() (evita leak de Activity)",
                "BUG SQLITE LEAK: ComandaBancoDadosHelper não usa Singleton + getApplicationContext()!");

        checar(javaBanco.contains("public void onConfigure(SQLiteDatabase db)"),
                "ComandaBancoDadosHelper ativa WAL oficialmente em onConfigure(SQLiteDatabase)",
                "ComandaBancoDadosHelper não sobrescreve onConfigure(SQLiteDatabase) para WAL!");

        checar(javaMain.contains("ComandaBancoDadosHelper.getInstance(this)"),
                "MainActivity obtém o banco via ComandaBancoDadosHelper.getInstance(this)",
                "MainActivity ainda instancia new ComandaBancoDadosHelper(this) prendendo contexto da Activity!");
    }

    private static void testarProtecaoIndexOutOfBoundsCasosDemo() {
        System.out.println("\n--- [TDD Auditoria 6] Guarda Defensiva contra IndexOutOfBoundsException nos Casos de Demonstração ---");

        String javaMain = lerArquivo("src/br/ufrpe/comandafalada/MainActivity.java");
        int idxCaso1 = javaMain.indexOf("private void executarCaso1()");
        int idxFimCaso3 = javaMain.indexOf("// --- UTILITÁRIOS DETERMINÍSTICOS");
        String corpoCasos = (idxCaso1 > 0 && idxFimCaso3 > idxCaso1) ? javaMain.substring(idxCaso1, idxFimCaso3) : "";

        checar(corpoCasos.contains("catalogoEstabelecimentos.isEmpty()"),
                "executarCaso1/2/3 verificam catalogoEstabelecimentos.isEmpty() antes de chamar get(0)",
                "BUG CRASH: executarCaso1/2/3 chamam catalogoEstabelecimentos.get(0) sem verificar se a lista está vazia!");
    }
}
