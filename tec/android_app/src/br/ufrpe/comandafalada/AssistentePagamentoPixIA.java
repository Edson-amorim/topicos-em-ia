package br.ufrpe.comandafalada;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.PlanarYUVLuminanceSource;
import com.google.zxing.Result;
import com.google.zxing.common.GlobalHistogramBinarizer;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;

import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Módulo de IA e Regras Determinísticas para Assistência de Pagamento Pix e QR Code Acessível (v10.7).
 * Responsabilidades:
 * 1. Decodificação completa de BR Code EMV Pix (estático, dinâmico de maquininha e verificação CRC16);
 * 2. Auditoria anti-erro e anti-golpe comparando o valor do QR Code com o total exato da comanda;
 * 3. Preenchimento automático do valor exato da comanda em QR Code estático sem valor fixo;
 * 4. Normalização e validação de chaves Pix reais ditadas por voz ou digitadas (CPF, CNPJ, telefone, e-mail, UUID);
 * 5. Divisão exata da conta por número de pessoas em centavos;
 * 6. Decodificação offline de QR Code a partir de quadro de câmera (luminância YUV) via ZXing Core.
 */
public final class AssistentePagamentoPixIA {

    private AssistentePagamentoPixIA() {
    }

    public enum StatusAuditoriaQr {
        VALOR_CONFERE,
        DIVERGENCIA_VALOR,
        VALOR_PREENCHIDO_PELA_IA,
        QR_SEM_COMANDA_ATIVA,
        NAO_EH_PIX,
        QR_INVALIDO
    }

    public static class DadosQrPix {
        public final boolean valido;
        public final boolean ehPix;
        public final boolean crcValido;
        public final boolean ehDinamico;
        public final String payloadOriginal;
        public final String chavePix;
        public final String urlDinamica;
        public final String nomeRecebedor;
        public final String cidadeRecebedor;
        public final int valorCentavos;
        public final String txid;
        public final String descricao;

        public DadosQrPix(
                boolean valido,
                boolean ehPix,
                boolean crcValido,
                boolean ehDinamico,
                String payloadOriginal,
                String chavePix,
                String urlDinamica,
                String nomeRecebedor,
                String cidadeRecebedor,
                int valorCentavos,
                String txid,
                String descricao
        ) {
            this.valido = valido;
            this.ehPix = ehPix;
            this.crcValido = crcValido;
            this.ehDinamico = ehDinamico;
            this.payloadOriginal = payloadOriginal != null ? payloadOriginal : "";
            this.chavePix = chavePix != null ? chavePix : "";
            this.urlDinamica = urlDinamica != null ? urlDinamica : "";
            this.nomeRecebedor = nomeRecebedor != null ? nomeRecebedor : "";
            this.cidadeRecebedor = cidadeRecebedor != null ? cidadeRecebedor : "";
            this.valorCentavos = Math.max(0, valorCentavos);
            this.txid = txid != null ? txid : "";
            this.descricao = descricao != null ? descricao : "";
        }
    }

    public static class ResultadoAuditoriaQr {
        public final StatusAuditoriaQr status;
        public final DadosQrPix dadosQr;
        public final int valorComandaCentavos;
        public final int diferencaCentavos;
        public final String payloadPixPronto;
        public final String mensagemAcessivel;
        public final boolean podeAbrirBancoDireto;

        public ResultadoAuditoriaQr(
                StatusAuditoriaQr status,
                DadosQrPix dadosQr,
                int valorComandaCentavos,
                int diferencaCentavos,
                String payloadPixPronto,
                String mensagemAcessivel,
                boolean podeAbrirBancoDireto
        ) {
            this.status = status;
            this.dadosQr = dadosQr;
            this.valorComandaCentavos = Math.max(0, valorComandaCentavos);
            this.diferencaCentavos = diferencaCentavos;
            this.payloadPixPronto = payloadPixPronto != null ? payloadPixPronto : "";
            this.mensagemAcessivel = mensagemAcessivel != null ? mensagemAcessivel : "";
            this.podeAbrirBancoDireto = podeAbrirBancoDireto;
        }
    }

    public static class ChavePixValidada {
        public final boolean valida;
        public final String chaveNormalizada;
        public final String tipo;
        public final String mensagemErro;

        public ChavePixValidada(boolean valida, String chaveNormalizada, String tipo, String mensagemErro) {
            this.valida = valida;
            this.chaveNormalizada = chaveNormalizada != null ? chaveNormalizada : "";
            this.tipo = tipo != null ? tipo : "";
            this.mensagemErro = mensagemErro != null ? mensagemErro : "";
        }
    }

    public static class ResultadoDivisao {
        public final int totalCentavos;
        public final int pessoas;
        public final int valorPorPessoaCentavos;
        public final String resumoAcessivel;

        public ResultadoDivisao(int totalCentavos, int pessoas, int valorPorPessoaCentavos, String resumoAcessivel) {
            this.totalCentavos = Math.max(0, totalCentavos);
            this.pessoas = Math.max(1, pessoas);
            this.valorPorPessoaCentavos = Math.max(0, valorPorPessoaCentavos);
            this.resumoAcessivel = resumoAcessivel != null ? resumoAcessivel : "";
        }
    }

    private static final Pattern PATTERN_UUID = Pattern.compile(
            "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$"
    );
    private static final Pattern PATTERN_EMAIL = Pattern.compile(
            "^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$"
    );
    private static final Pattern PATTERN_NUMERO = Pattern.compile("\\b(\\d+)\\b");

    /**
     * Verifica rapidamente se um texto colado ou compartilhado parece ser um BR Code Pix EMV.
     */
    public static boolean pareceCodigoPixEmv(String texto) {
        if (texto == null) return false;
        String limpo = texto.trim();
        return limpo.startsWith("000201") && limpo.toLowerCase(Locale.ROOT).contains("br.gov.bcb.pix");
    }

    /**
     * Faz o parsing de campos EMV TLV (Tag 2 dígitos + Length 2 dígitos em bytes UTF-8 + Value).
     */
    private static Map<String, String> parsearTlvEmv(String bruto) {
        Map<String, String> campos = new LinkedHashMap<String, String>();
        if (bruto == null || bruto.length() < 4) return campos;
        byte[] bytes = bruto.getBytes(StandardCharsets.UTF_8);
        int idx = 0;
        while (idx + 4 <= bytes.length) {
            String tag = new String(bytes, idx, 2, StandardCharsets.UTF_8);
            String lenStr = new String(bytes, idx + 2, 2, StandardCharsets.UTF_8);
            int len;
            try {
                len = Integer.parseInt(lenStr);
            } catch (NumberFormatException e) {
                break;
            }
            if (len < 0 || idx + 4 + len > bytes.length) {
                break;
            }
            String valor = new String(bytes, idx + 4, len, StandardCharsets.UTF_8);
            campos.put(tag, valor);
            idx += 4 + len;
        }
        return campos;
    }

    /**
     * Decodifica um QR Code Pix (BR Code EMV) validando GUI do Banco Central e integridade CRC16-CCITT.
     */
    public static DadosQrPix decodificarQrCodePix(String textoBruto) {
        if (textoBruto == null || textoBruto.trim().isEmpty()) {
            return new DadosQrPix(false, false, false, false, "", "", "", "", "", 0, "", "");
        }
        String payload = textoBruto.trim();
        if (!payload.startsWith("000201")) {
            return new DadosQrPix(false, false, false, false, payload, "", "", "", "", 0, "", "");
        }

        Map<String, String> raiz = parsearTlvEmv(payload);
        String tag26 = raiz.get("26");
        if (tag26 == null || tag26.isEmpty()) {
            return new DadosQrPix(false, false, false, false, payload, "", "", "", "", 0, "", "");
        }

        Map<String, String> sub26 = parsearTlvEmv(tag26);
        String gui = sub26.get("00");
        boolean ehPix = gui != null && gui.equalsIgnoreCase("br.gov.bcb.pix");
        if (!ehPix) {
            return new DadosQrPix(false, false, false, false, payload, "", "", "", "", 0, "", "");
        }

        // Valida CRC16-CCITT nos 4 caracteres finais após "6304"
        boolean crcValido = false;
        String crcRecebido = raiz.get("63");
        int pos6304 = payload.lastIndexOf("6304");
        if (crcRecebido != null && crcRecebido.length() == 4 && pos6304 >= 0 && pos6304 + 8 == payload.length()) {
            String baseCrc = payload.substring(0, pos6304 + 4);
            String crcCalculado = ComandaPixUtilitarios.calcularCrc16(baseCrc);
            crcValido = crcCalculado.equalsIgnoreCase(crcRecebido);
        }

        String chavePix = sub26.containsKey("01") ? sub26.get("01") : "";
        String descricao = sub26.containsKey("02") ? sub26.get("02") : "";
        String urlDinamica = sub26.containsKey("25") ? sub26.get("25") : "";
        boolean ehDinamico = !urlDinamica.isEmpty() || "12".equals(raiz.get("01"));

        String nomeRecebedor = raiz.containsKey("59") ? raiz.get("59").trim() : "";
        String cidadeRecebedor = raiz.containsKey("60") ? raiz.get("60").trim() : "";

        int valorCentavos = 0;
        String tag54 = raiz.get("54");
        if (tag54 != null && !tag54.trim().isEmpty()) {
            try {
                double val = Double.parseDouble(tag54.trim().replace(",", "."));
                if (!Double.isNaN(val) && !Double.isInfinite(val) && val > 0.0) {
                    valorCentavos = (int) Math.round(val * 100.0);
                }
            } catch (NumberFormatException ignored) {
            }
        }

        String txid = "";
        String tag62 = raiz.get("62");
        if (tag62 != null && !tag62.isEmpty()) {
            Map<String, String> sub62 = parsearTlvEmv(tag62);
            if (sub62.containsKey("05")) {
                txid = sub62.get("05");
            }
        }

        boolean valido = crcValido && (!chavePix.isEmpty() || !urlDinamica.isEmpty());
        return new DadosQrPix(
                valido, true, crcValido, ehDinamico, payload,
                chavePix, urlDinamica, nomeRecebedor, cidadeRecebedor, valorCentavos, txid, descricao
        );
    }

    /**
     * Audita um QR Code Pix lido pela câmera ou colado contra o valor exato da comanda do usuário.
     * - Se o valor bater: aprova e devolve o código pronto;
     * - Se houver divergência: alerta claramente para evitar erro de cobrança ou golpe;
     * - Se for QR estático sem valor (placa no caixa): preenche automaticamente o valor exato da comanda.
     */
    public static ResultadoAuditoriaQr auditarQrCodeContraComanda(
            String textoQr,
            int valorComandaCentavos,
            String nomeEstabelecimentoAtual
    ) {
        DadosQrPix dados = decodificarQrCodePix(textoQr);
        if (!dados.ehPix) {
            return new ResultadoAuditoriaQr(
                    StatusAuditoriaQr.NAO_EH_PIX,
                    dados,
                    valorComandaCentavos,
                    0,
                    "",
                    "O QR Code lido não é um código de pagamento Pix. Verifique se apontou para o QR Code de pagamento no caixa ou na maquininha.",
                    false
            );
        }
        if (!dados.valido || !dados.crcValido) {
            return new ResultadoAuditoriaQr(
                    StatusAuditoriaQr.QR_INVALIDO,
                    dados,
                    valorComandaCentavos,
                    0,
                    "",
                    "Atenção: o código Pix lido está incompleto ou com assinatura de integridade CRC16 inválida. Tente ler o QR Code novamente ou peça a chave Pix ao garçom.",
                    false
            );
        }

        String recebedor = !dados.nomeRecebedor.isEmpty() ? dados.nomeRecebedor : "Recebedor não informado";
        String cidade = !dados.cidadeRecebedor.isEmpty() ? dados.cidadeRecebedor : "Brasil";
        String tipoQr = dados.ehDinamico ? "QR Code Pix dinâmico" : "QR Code Pix estático";

        // Caso 1: QR Code estático sem valor fixo (placa de caixa/mesa) e existe comanda ativa -> IA preenche valor exato
        if (dados.valorCentavos == 0 && !dados.chavePix.isEmpty() && valorComandaCentavos > 0) {
            String txidFinal = dados.txid.isEmpty() ? "***" : dados.txid;
            String novoPayload = ComandaPixUtilitarios.gerarPayloadPix(
                    dados.chavePix,
                    recebedor,
                    cidade,
                    valorComandaCentavos / 100.0,
                    txidFinal
            );
            String valorFmt = ComandaPixUtilitarios.formatarMoedaCentavos(valorComandaCentavos);
            String msg = "QR Code Pix estático verificado de " + recebedor + " (" + cidade + "). " +
                    "Como a placa não tinha valor fixo, a IA preencheu automaticamente o valor exato da sua comanda: " +
                    valorFmt + ". Código Pix Copia e Cola pronto para abrir no seu banco.";
            return new ResultadoAuditoriaQr(
                    StatusAuditoriaQr.VALOR_PREENCHIDO_PELA_IA,
                    dados,
                    valorComandaCentavos,
                    0,
                    novoPayload,
                    msg,
                    true
            );
        }

        // Caso 2: Usuário ainda não montou comanda, mas quer conferir o QR Code lido
        if (valorComandaCentavos <= 0) {
            String valorQrStr = dados.valorCentavos > 0
                    ? ComandaPixUtilitarios.formatarMoedaCentavos(dados.valorCentavos)
                    : "valor em aberto (a digitar no banco)";
            String msg = tipoQr + " válido. Recebedor: " + recebedor + ", cidade: " + cidade +
                    ". Valor no QR Code: " + valorQrStr + ". Sua comanda está vazia no momento; confira os dados antes de pagar no banco.";
            return new ResultadoAuditoriaQr(
                    StatusAuditoriaQr.QR_SEM_COMANDA_ATIVA,
                    dados,
                    0,
                    0,
                    dados.payloadOriginal,
                    msg,
                    true
            );
        }

        // Caso 3: QR Code possui valor -> compara em centavos com o valor da comanda
        int diferenca = dados.valorCentavos - valorComandaCentavos;
        String valorQrFmt = ComandaPixUtilitarios.formatarMoedaCentavos(dados.valorCentavos);
        String valorComandaFmt = ComandaPixUtilitarios.formatarMoedaCentavos(valorComandaCentavos);

        if (diferenca == 0) {
            String msg = "Conferência aprovada! " + tipoQr + " de " + recebedor + " (" + cidade + "). " +
                    "Valor cobrado: " + valorQrFmt + ", confere exatamente com a sua comanda. " +
                    "Código Pix copiado e pronto para abrir o aplicativo do seu banco.";
            return new ResultadoAuditoriaQr(
                    StatusAuditoriaQr.VALOR_CONFERE,
                    dados,
                    valorComandaCentavos,
                    0,
                    dados.payloadOriginal,
                    msg,
                    true
            );
        }

        String difFmt = ComandaPixUtilitarios.formatarMoedaCentavos(Math.abs(diferenca));
        String direcao = diferenca > 0 ? "a mais" : "a menos";
        String msgAlerta = "Atenção: divergência no valor do QR Code! " +
                "Recebedor: " + recebedor + " (" + cidade + "). " +
                "Sua comanda soma " + valorComandaFmt + ", mas o QR Code está cobrando " + valorQrFmt +
                " (diferença de " + difFmt + " " + direcao + "). Confira com o garçom antes de pagar.";
        return new ResultadoAuditoriaQr(
                StatusAuditoriaQr.DIVERGENCIA_VALOR,
                dados,
                valorComandaCentavos,
                diferenca,
                dados.payloadOriginal,
                msgAlerta,
                false
        );
    }

    /**
     * Normaliza e valida uma chave Pix real ditada por voz ou digitada pelo usuário.
     * Suporta: CNPJ (14 dígitos), CPF (11 dígitos), Telefone brasileiro (+55...), E-mail (com "arroba"/"ponto") e UUID.
     */
    public static ChavePixValidada normalizarEValidarChavePix(String entradaBruta) {
        if (entradaBruta == null || entradaBruta.trim().isEmpty()) {
            return new ChavePixValidada(false, "", "", "Informe a chave Pix oficial fornecida pelo estabelecimento.");
        }

        String texto = entradaBruta.trim();
        // Se o usuário colou um código Pix EMV inteiro no campo de chave, extrai a chave automaticamente
        if (pareceCodigoPixEmv(texto)) {
            DadosQrPix qr = decodificarQrCodePix(texto);
            if (qr.valido && !qr.chavePix.isEmpty()) {
                return normalizarEValidarChavePix(qr.chavePix);
            }
        }

        String lower = texto.toLowerCase(Locale.ROOT);
        boolean mencionouTelefone = lower.contains("telefone") || lower.contains("celular") || lower.contains("whatsapp") || lower.contains("zap");
        boolean mencionouCnpj = lower.contains("cnpj");
        boolean mencionouCpf = lower.contains("cpf");

        // Remove prefixos comuns ditados por voz
        String limpo = texto.replaceAll("(?i)^\\s*(chave\\s*pix|pix|cnpj|cpf|telefone|celular|whatsapp|e-?mail)\\s*[:\\-]?\\s*", "").trim();

        // 1. Chave aleatória UUID
        if (PATTERN_UUID.matcher(limpo).matches()) {
            return new ChavePixValidada(true, limpo.toLowerCase(Locale.ROOT), "Chave Aleatória", "");
        }

        // 2. E-mail (inclusive ditado por voz: "arroba" -> "@", "ponto" -> ".")
        if (limpo.contains("@") || lower.contains(" arroba ")) {
            String email = limpo.toLowerCase(Locale.ROOT)
                    .replaceAll("\\s+arroba\\s+", "@")
                    .replaceAll("\\s+ponto\\s+", ".")
                    .replaceAll("\\s+", "");
            if (PATTERN_EMAIL.matcher(email).matches()) {
                return new ChavePixValidada(true, email, "E-mail", "");
            }
            return new ChavePixValidada(false, "", "", "E-mail Pix inválido. Exemplo: financeiro@restaurante.com.br");
        }

        // 3. Numéricos (CNPJ, CPF ou Telefone)
        String digitos = limpo.replaceAll("[^0-9]", "");
        boolean tinhaMais = limpo.startsWith("+");

        if (mencionouCnpj || (!mencionouTelefone && digitos.length() == 14)) {
            if (digitos.length() == 14) {
                return new ChavePixValidada(true, digitos, "CNPJ", "");
            }
        }

        if (mencionouTelefone || tinhaMais) {
            if (digitos.length() == 10 || digitos.length() == 11) {
                return new ChavePixValidada(true, "+55" + digitos, "Telefone", "");
            }
            if ((digitos.length() == 12 || digitos.length() == 13) && digitos.startsWith("55")) {
                return new ChavePixValidada(true, "+" + digitos, "Telefone", "");
            }
        }

        if (mencionouCpf && digitos.length() == 11) {
            return new ChavePixValidada(true, digitos, "CPF", "");
        }

        if (digitos.length() == 11) {
            // Se tem formato de telefone com parênteses/espaço no DDD (ex: (81) 99999-8888), trata como telefone
            if (limpo.contains("(") || limpo.contains(")")) {
                return new ChavePixValidada(true, "+55" + digitos, "Telefone", "");
            }
            return new ChavePixValidada(true, digitos, "CPF", "");
        }

        if (digitos.length() == 10) {
            return new ChavePixValidada(true, "+55" + digitos, "Telefone", "");
        }

        if (digitos.length() == 13 && digitos.startsWith("55")) {
            return new ChavePixValidada(true, "+" + digitos, "Telefone", "");
        }

        return new ChavePixValidada(false, "", "", "Chave Pix não reconhecida. Informe CNPJ, CPF, telefone com DDD, e-mail ou chave aleatória.");
    }

    /**
     * Calcula a divisão exata da comanda por número de pessoas em centavos
     * (arredondamento seguro para cima para evitar faltar centavos no pagamento do caixa).
     */
    public static ResultadoDivisao calcularDivisaoComanda(int totalCentavos, int numeroPessoas) {
        int pessoas = Math.max(1, Math.min(50, numeroPessoas));
        int total = Math.max(0, totalCentavos);
        int porPessoa = (total + pessoas - 1) / pessoas;
        String totalFmt = ComandaPixUtilitarios.formatarMoedaCentavos(total);
        String cotaFmt = ComandaPixUtilitarios.formatarMoedaCentavos(porPessoa);
        String msg = pessoas == 1
                ? ("Conta individual: " + totalFmt + ".")
                : ("Conta de " + totalFmt + " dividida para " + pessoas + " pessoas: " + cotaFmt + " por pessoa.");
        return new ResultadoDivisao(total, pessoas, porPessoa, msg);
    }

    /**
     * Extrai o número de pessoas de comandos naturais como "dividir por 3 pessoas", "rachar para dois".
     */
    public static int extrairNumeroPessoasDivisao(String frase) {
        if (frase == null || frase.trim().isEmpty()) return 0;
        String t = " " + ComandaPixUtilitarios.normalizarTexto(frase) + " ";
        Matcher m = PATTERN_NUMERO.matcher(t);
        if (m.find()) {
            try {
                int v = Integer.parseInt(m.group(1));
                if (v >= 1 && v <= 50) return v;
            } catch (NumberFormatException ignored) {
            }
        }
        if (t.contains(" dois ") || t.contains(" duas ") || t.contains(" meio ") || t.contains(" metade ")) return 2;
        if (t.contains(" tres ")) return 3;
        if (t.contains(" quatro ")) return 4;
        if (t.contains(" cinco ")) return 5;
        if (t.contains(" seis ")) return 6;
        if (t.contains(" sete ")) return 7;
        if (t.contains(" oito ")) return 8;
        if (t.contains(" nove ")) return 9;
        if (t.contains(" dez ")) return 10;
        if (t.contains(" um ") || t.contains(" uma ") || t.contains(" sozinho ") || t.contains(" individual ")) return 1;
        return 0;
    }

    /**
     * Decodifica um QR Code 100% offline a partir de bytes de luminância (formato YUV NV21 da câmera Android)
     * utilizando ZXing Core com fallback de binarizador para telas de maquininha com brilho/reflexo.
     */
    public static String decodificarQrDeLuminancia(byte[] yuvData, int largura, int altura) {
        if (yuvData == null || largura <= 0 || altura <= 0 || yuvData.length < largura * altura) {
            return null;
        }
        Map<DecodeHintType, Object> hints = new EnumMap<DecodeHintType, Object>(DecodeHintType.class);
        hints.put(DecodeHintType.CHARACTER_SET, "UTF-8");
        hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);

        PlanarYUVLuminanceSource source = new PlanarYUVLuminanceSource(
                yuvData, largura, altura, 0, 0, largura, altura, false
        );
        QRCodeReader reader = new QRCodeReader();

        try {
            Result res = reader.decode(new BinaryBitmap(new HybridBinarizer(source)), hints);
            if (res != null && res.getText() != null && !res.getText().trim().isEmpty()) {
                return res.getText().trim();
            }
        } catch (Exception ignored) {
        } finally {
            reader.reset();
        }

        // Fallback com GlobalHistogramBinarizer (melhor em maquininhas com brilho alto ou contraste baixo)
        try {
            Result res = reader.decode(new BinaryBitmap(new GlobalHistogramBinarizer(source)), hints);
            if (res != null && res.getText() != null && !res.getText().trim().isEmpty()) {
                return res.getText().trim();
            }
        } catch (Exception ignored) {
        } finally {
            reader.reset();
        }

        return null;
    }
}
