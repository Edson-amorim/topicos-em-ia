package br.ufrpe.comandafalada;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;

import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Módulo determinístico de utilitários do Comanda Falada:
 * - Geração de payload Pix EMV BR Code (UTF-8, TLV, sanitização TXID e CRC16-CCITT);
 * - Fórmula geodésica de Haversine com clamping anti-NaN;
 * - Formatação de moeda visual e fonética (sem erro de ponto flutuante);
 * - Normalização de texto com Patterns pré-compilados e limpeza acessível sem emojis.
 */
public final class ComandaPixUtilitarios {

    private static final Pattern PATTERN_DIACRITICOS = Pattern.compile("[\\p{InCombiningDiacriticalMarks}]");
    private static final Pattern PATTERN_NAO_ALFANUM = Pattern.compile("[^a-z0-9\\s]");
    private static final Pattern PATTERN_PROCULRE = Pattern.compile("\\bproculre\\b");
    private static final Pattern PATTERN_PROCULRAR = Pattern.compile("\\bproculrar\\b");
    private static final Pattern PATTERN_BA = Pattern.compile("\\bba\\b");
    private static final Pattern PATTERN_ESPACOS = Pattern.compile("\\s+");
    private static final Pattern PATTERN_NAO_ALFANUM_TXID = Pattern.compile("[^A-Za-z0-9]");

    private ComandaPixUtilitarios() {
    }

    /**
     * Distância geodésica em metros usando Haversine com clamping de segurança anti-NaN
     * (padrão googlemaps/android-maps-utils SphericalUtil).
     */
    public static double calcularDistanciaHaversine(double lat1, double lon1, double lat2, double lon2) {
        if (Double.isNaN(lat1) || Double.isNaN(lon1) || Double.isNaN(lat2) || Double.isNaN(lon2)
                || Double.isInfinite(lat1) || Double.isInfinite(lon1) || Double.isInfinite(lat2) || Double.isInfinite(lon2)) {
            return 0.0;
        }
        double rTerra = 6371000.0;
        double phi1 = Math.toRadians(lat1);
        double phi2 = Math.toRadians(lat2);
        double dPhi = Math.toRadians(lat2 - lat1);
        double dLambda = Math.toRadians(lon2 - lon1);

        double a = Math.sin(dPhi / 2.0) * Math.sin(dPhi / 2.0) +
                Math.cos(phi1) * Math.cos(phi2) * Math.sin(dLambda / 2.0) * Math.sin(dLambda / 2.0);
        a = Math.max(0.0, Math.min(1.0, a));
        double c = 2.0 * Math.atan2(Math.sqrt(a), Math.sqrt(1.0 - a));
        return rTerra * c;
    }

    /**
     * Sanitiza o TXID do Pix conforme especificação EMV/BCB (apenas alfanumérico, até 25 chars, ou '***').
     */
    public static String sanitizarTxidPix(String txid) {
        if (txid == null) return "***";
        String limpo = Normalizer.normalize(txid, Normalizer.Form.NFD);
        limpo = PATTERN_DIACRITICOS.matcher(limpo).replaceAll("");
        limpo = PATTERN_NAO_ALFANUM_TXID.matcher(limpo).replaceAll("");
        if (limpo.isEmpty()) {
            return "***";
        }
        if (limpo.length() > 25) {
            limpo = limpo.substring(0, 25);
        }
        return limpo;
    }

    private static String formatarCampoTlvEmv(String tag, String valor) {
        String seguro = valor != null ? valor : "";
        int tamanhoBytes = seguro.getBytes(StandardCharsets.UTF_8).length;
        return String.format(Locale.US, "%s%02d%s", tag, tamanhoBytes, seguro);
    }

    /**
     * Gera payload Pix Copia e Cola no padrão EMVCo / Banco Central do Brasil com CRC16-CCITT UTF-8.
     */
    public static String gerarPayloadPix(String chavePix, String nomeRecebedor, String cidade, double valor, String txid) {
        String chaveSegura = (chavePix != null && !chavePix.trim().isEmpty())
                ? chavePix.trim()
                : "pix@comandafalada.com.br";
        if (chaveSegura.length() > 77) {
            chaveSegura = chaveSegura.substring(0, 77);
        }

        double valorSeguro = (Double.isNaN(valor) || Double.isInfinite(valor) || valor < 0.0) ? 0.0 : valor;
        String valorStr = String.format(Locale.US, "%.2f", valorSeguro);

        String p00 = "000201";
        String gui = formatarCampoTlvEmv("00", "br.gov.bcb.pix");
        String chave = formatarCampoTlvEmv("01", chaveSegura);
        String p26 = formatarCampoTlvEmv("26", gui + chave);
        String p52 = "52040000";
        String p53 = "5303986";
        String p54 = valorSeguro > 0.0 ? formatarCampoTlvEmv("54", valorStr) : "";
        String p58 = "5802BR";

        String nomeLimpo = normalizarTexto(nomeRecebedor).toUpperCase(Locale.US);
        if (nomeLimpo.isEmpty()) nomeLimpo = "ESTABELECIMENTO";
        if (nomeLimpo.length() > 25) nomeLimpo = nomeLimpo.substring(0, 25).trim();
        String p59 = formatarCampoTlvEmv("59", nomeLimpo);

        String cidadeLimpa = normalizarTexto(cidade).toUpperCase(Locale.US);
        if (cidadeLimpa.isEmpty()) cidadeLimpa = "BRASIL";
        if (cidadeLimpa.length() > 15) cidadeLimpa = cidadeLimpa.substring(0, 15).trim();
        String p60 = formatarCampoTlvEmv("60", cidadeLimpa);

        String txidSeguro = sanitizarTxidPix(txid);
        String campoTxid = formatarCampoTlvEmv("05", txidSeguro);
        String p62 = formatarCampoTlvEmv("62", campoTxid);

        String semCrc = p00 + p26 + p52 + p53 + p54 + p58 + p59 + p60 + p62 + "6304";
        String crc = calcularCrc16(semCrc);
        return semCrc + crc;
    }

    public static String calcularCrc16(String payload) {
        int polinomio = 0x1021;
        int resultado = 0xFFFF;
        byte[] bytes = payload.getBytes(StandardCharsets.UTF_8);
        for (int i = 0; i < bytes.length; i++) {
            resultado ^= ((bytes[i] & 0xFF) << 8);
            for (int b = 0; b < 8; b++) {
                if ((resultado & 0x8000) != 0) {
                    resultado = ((resultado << 1) ^ polinomio) & 0xFFFF;
                } else {
                    resultado = (resultado << 1) & 0xFFFF;
                }
            }
        }
        return String.format(Locale.US, "%04X", resultado);
    }

    public static String formatarMoedaCentavos(int centavos) {
        int reais = centavos / 100;
        int cents = Math.abs(centavos % 100);
        return String.format(Locale.US, "R$ %d,%02d", reais, cents);
    }

    public static String formatarPrecoParaFala(int centavos) {
        int reais = centavos / 100;
        int cents = Math.abs(centavos % 100);
        if (cents == 0) {
            return reais + (reais == 1 ? " real" : " reais");
        } else if (reais == 0) {
            return cents + (cents == 1 ? " centavo" : " centavos");
        } else {
            return reais + (reais == 1 ? " real e " : " reais e ") + cents + (cents == 1 ? " centavo" : " centavos");
        }
    }

    public static int converterTextoReaisParaCentavos(String texto) {
        if (texto == null || texto.trim().isEmpty()) return 0;
        try {
            String limpo = texto.trim().replace("R$", "").replace(" ", "").replace(",", ".");
            double valor = Double.parseDouble(limpo);
            return (int) Math.round(valor * 100.0);
        } catch (Exception e) {
            return 0;
        }
    }

    private static boolean contemNaoAscii(String s) {
        for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) > 127) return true;
        }
        return false;
    }

    public static String normalizarTexto(String s) {
        if (s == null || s.isEmpty()) return "";
        String norm = s;
        if (contemNaoAscii(norm)) {
            norm = Normalizer.normalize(norm, Normalizer.Form.NFD);
            norm = PATTERN_DIACRITICOS.matcher(norm).replaceAll("");
        }
        norm = norm.toLowerCase(Locale.US);
        norm = PATTERN_NAO_ALFANUM.matcher(norm).replaceAll(" ");
        if (norm.contains("proculr")) {
            norm = PATTERN_PROCULRE.matcher(norm).replaceAll("procure");
            norm = PATTERN_PROCULRAR.matcher(norm).replaceAll("procurar");
        }
        if (norm.contains("ba")) {
            norm = PATTERN_BA.matcher(norm).replaceAll("bar");
        }
        return PATTERN_ESPACOS.matcher(norm).replaceAll(" ").trim();
    }

    public static String capitalizarFrase(String s) {
        if (s == null || s.trim().isEmpty()) return "";
        String[] partes = s.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < partes.length; i++) {
            String p = partes[i];
            if (p == null || p.isEmpty()) continue;
            if (p.length() > 2 || i == 0) {
                sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1));
            } else {
                sb.append(p);
            }
            if (i < partes.length - 1) sb.append(" ");
        }
        return sb.toString().trim();
    }

    public static String limparTextoAcessivel(String texto) {
        if (texto == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < texto.length(); ) {
            int cp = texto.codePointAt(i);
            i += Character.charCount(cp);
            if ((cp >= 0x1F300 && cp <= 0x1FAFF)
                    || (cp >= 0x2600 && cp <= 0x27BF)
                    || cp == 0xFE0F) {
                continue;
            }
            sb.appendCodePoint(cp);
        }
        return sb.toString().replaceAll(" {2,}", " ").trim();
    }

    private static final String[][] BANCOS_CONHECIDOS_PIX = new String[][]{
            {"Nubank", "com.nu.production"},
            {"Banco Inter", "br.com.intermedium"},
            {"Itaú", "com.itau"},
            {"Bradesco", "com.bradesco"},
            {"Banco do Brasil", "br.com.bb.android"},
            {"Caixa Econômica", "br.com.gabba.Caixa"},
            {"Caixa Tem", "br.gov.caixa.tem"},
            {"Santander", "com.santander.app"},
            {"PicPay", "com.picpay"},
            {"Mercado Pago", "com.mercadopago.wallet"},
            {"C6 Bank", "com.c6bank.app"},
            {"PagBank", "br.com.uol.ps.myaccount"},
            {"Neon", "br.com.neon"},
            {"Next", "br.com.bradesco.next"},
            {"Will Bank", "br.com.willbank"},
            {"Sicredi", "br.com.sicredi.app"},
            {"Sicoob", "br.com.sicoob.app"}
    };

    /**
     * Detecta aplicativos bancários instalados no celular para pagamento Pix direto.
     */
    public static List<MainActivity.BancoAppInfo> detectarBancosInstalados(Context context) {
        List<MainActivity.BancoAppInfo> encontrados = new ArrayList<MainActivity.BancoAppInfo>();
        if (context == null) return encontrados;
        PackageManager pm = context.getPackageManager();
        if (pm == null) return encontrados;

        for (int i = 0; i < BANCOS_CONHECIDOS_PIX.length; i++) {
            String nome = BANCOS_CONHECIDOS_PIX[i][0];
            String pkg = BANCOS_CONHECIDOS_PIX[i][1];
            try {
                Intent launch = pm.getLaunchIntentForPackage(pkg);
                if (launch != null) {
                    encontrados.add(new MainActivity.BancoAppInfo(nome, pkg, launch));
                }
            } catch (Exception ignored) {
            }
        }
        return encontrados;
    }
}
