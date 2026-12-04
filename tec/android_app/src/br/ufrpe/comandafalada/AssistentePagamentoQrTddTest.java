package br.ufrpe.comandafalada;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * Suíte TDD para Assistência de IA no Pagamento Pix e Leitor de QR Code Acessível (v10.7).
 * Valida:
 * 1. Decodificação EMV BR Code completa (QR estático com/sem valor, QR dinâmico, CRC16 inválido, não-Pix);
 * 2. Auditoria anti-erro e anti-golpe da IA comparando o valor do QR Code com o total exato da comanda;
 * 3. Preenchimento automático do valor da comanda em QR Code Pix estático sem valor fixo;
 * 4. Normalização e validação de chaves Pix reais ditadas por voz ou digitadas (CPF, CNPJ, telefone, e-mail, UUID);
 * 5. Divisão exata da conta por número de pessoas em centavos + NLP de comandos de voz de pagamento e QR Code;
 * 6. Decodificação real de QR Code Pix a partir de matriz de luminância (simulando câmera real Android via ZXing Core);
 * 7. Permissões de câmera, registro da LeitorQrPixActivity e controles acessíveis no layout.
 */
public class AssistentePagamentoQrTddTest {

    private static int totalTestes = 0;
    private static int sucessos = 0;
    private static final List<String> falhas = new ArrayList<String>();

    public static void main(String[] args) {
        System.out.println("================================================================================");
        System.out.println(">>> INICIANDO SUÍTE TDD: IA DE PAGAMENTO PIX E LEITOR DE QR CODE ACESSÍVEL");
        System.out.println("================================================================================");

        testarDecodificacaoEmvQrCodePix();
        testarAuditoriaAntiErroQrCodeContraComanda();
        testarNormalizacaoEValidacaoChavePixReal();
        testarDivisaoContaEmCentavos();
        testarComandosVozPagamentoEQrCode();
        testarDecodificacaoRealDeImagemQrViaZxing();
        testarManifestActivityELayoutAcessivelQr();

        System.out.println("\n================================================================================");
        System.out.printf(">>> RELATÓRIO TDD PAGAMENTO & QR CODE: %d/%d TESTES APROVADOS (%d FALHAS)\n",
                sucessos, totalTestes, falhas.size());
        System.out.println("================================================================================");

        if (!falhas.isEmpty()) {
            System.err.println("\n[RED - FALHAS DETECTADAS NO TDD DE PAGAMENTO/QR]:");
            for (int i = 0; i < falhas.size(); i++) {
                System.err.println("  " + (i + 1) + ". " + falhas.get(i));
            }
            System.exit(1);
        } else {
            System.out.println("\n>>> [GREEN] TODOS OS TESTES TDD DE IA DE PAGAMENTO E QR CODE APROVADOS!");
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

    private static String montarEmvComCrc(String corpoSemCrc) {
        String base = corpoSemCrc + "6304";
        return base + ComandaPixUtilitarios.calcularCrc16(base);
    }

    // 1. Decodificação completa de BR Code EMV Pix
    private static void testarDecodificacaoEmvQrCodePix() {
        System.out.println("\n--- [TDD Pagamento 1] Decodificação EMV BR Code de QR Code Pix ---");

        String qrComValor = ComandaPixUtilitarios.gerarPayloadPix("12345678000199", "Bar Central", "Recife", 61.50, "PED1020");
        AssistentePagamentoPixIA.DadosQrPix d1 = AssistentePagamentoPixIA.decodificarQrCodePix(qrComValor);
        checar(d1.valido && d1.ehPix && d1.crcValido
                        && "12345678000199".equals(d1.chavePix)
                        && "Bar Central".equalsIgnoreCase(d1.nomeRecebedor)
                        && "Recife".equalsIgnoreCase(d1.cidadeRecebedor)
                        && d1.valorCentavos == 6150
                        && !d1.ehDinamico,
                "Decodifica QR Code Pix estático com valor exato (Bar Central, Recife, R$ 61,50, CRC16 válido)",
                "Falha ao decodificar QR Code Pix estático válido!");

        String qrSemValor = ComandaPixUtilitarios.gerarPayloadPix("caixa@barcentral.com.br", "Bar Central", "Recife", 0.0, "***");
        AssistentePagamentoPixIA.DadosQrPix d2 = AssistentePagamentoPixIA.decodificarQrCodePix(qrSemValor);
        checar(d2.valido && d2.ehPix && d2.crcValido && d2.valorCentavos == 0
                        && "caixa@barcentral.com.br".equals(d2.chavePix),
                "Decodifica QR Code Pix estático sem valor fixo (placa de balcão/mesa)",
                "Falha ao decodificar QR Code Pix estático sem valor!");

        String gui = "0014br.gov.bcb.pix";
        String urlDin = "2528pix.exemplo.com.br/qr/v2/abc";
        String tag26 = "26" + String.format("%02d", gui.length() + urlDin.length()) + gui + urlDin;
        String qrDinamico = montarEmvComCrc("000201010212" + tag26 + "520400005303986540575.005802BR5916TERRACO RESTAURA6006RECIFE62070503***");
        AssistentePagamentoPixIA.DadosQrPix d3 = AssistentePagamentoPixIA.decodificarQrCodePix(qrDinamico);
        checar(d3.valido && d3.ehPix && d3.crcValido && d3.ehDinamico && d3.valorCentavos == 7500,
                "Decodifica QR Code Pix dinâmico de maquininha (tag 25 URL, valor R$ 75,00, CRC16 válido)",
                "Falha ao decodificar QR Code Pix dinâmico!");

        String qrAdulterado = qrComValor.substring(0, qrComValor.length() - 4) + "FFFF";
        AssistentePagamentoPixIA.DadosQrPix d4 = AssistentePagamentoPixIA.decodificarQrCodePix(qrAdulterado);
        checar(!d4.valido && !d4.crcValido,
                "Detecta e bloqueia QR Code Pix com CRC16 inválido ou adulterado",
                "Falha de segurança: aceitou QR Code Pix com CRC16 corrompido!");

        AssistentePagamentoPixIA.DadosQrPix d5 = AssistentePagamentoPixIA.decodificarQrCodePix("https://cardapio.exemplo.com.br");
        checar(!d5.ehPix && !d5.valido,
                "Identifica que QR Code de link comum não é um QR Code de pagamento Pix",
                "Falha: tratou link comum como QR Code Pix!");
    }

    // 2. Auditoria Anti-Erro e Anti-Golpe (Comanda vs QR Code)
    private static void testarAuditoriaAntiErroQrCodeContraComanda() {
        System.out.println("\n--- [TDD Pagamento 2] Auditoria Anti-Erro da IA (QR Code vs Comanda) ---");

        String qrExato = ComandaPixUtilitarios.gerarPayloadPix("12345678000199", "Bar Central", "Recife", 61.50, "PED1020");
        AssistentePagamentoPixIA.ResultadoAuditoriaQr r1 = AssistentePagamentoPixIA.auditarQrCodeContraComanda(qrExato, 6150, "Bar Central");
        checar(r1.status == AssistentePagamentoPixIA.StatusAuditoriaQr.VALOR_CONFERE
                        && r1.diferencaCentavos == 0
                        && qrExato.equals(r1.payloadPixPronto)
                        && r1.mensagemAcessivel.toLowerCase().contains("bar central")
                        && r1.mensagemAcessivel.contains("61,50"),
                "Auditoria aprova QR Code quando valor (R$ 61,50) confere exatamente com a comanda",
                "Falha na auditoria de valor exato!");

        String qrMaisCaro = ComandaPixUtilitarios.gerarPayloadPix("12345678000199", "Bar Central", "Recife", 75.00, "PED1020");
        AssistentePagamentoPixIA.ResultadoAuditoriaQr r2 = AssistentePagamentoPixIA.auditarQrCodeContraComanda(qrMaisCaro, 6150, "Bar Central");
        checar(r2.status == AssistentePagamentoPixIA.StatusAuditoriaQr.DIVERGENCIA_VALOR
                        && r2.diferencaCentavos == 1350
                        && r2.mensagemAcessivel.toLowerCase().contains("aten")
                        && r2.mensagemAcessivel.contains("75,00")
                        && r2.mensagemAcessivel.contains("61,50"),
                "Auditoria alerta divergência de R$ 13,50 a mais no QR Code da maquininha",
                "Falha anti-golpe: não alertou cobrança maior no QR Code!");

        String qrSemValor = ComandaPixUtilitarios.gerarPayloadPix("12345678000199", "Restaurante Leite", "Recife", 0.0, "***");
        AssistentePagamentoPixIA.ResultadoAuditoriaQr r3 = AssistentePagamentoPixIA.auditarQrCodeContraComanda(qrSemValor, 8500, "Restaurante Leite");
        AssistentePagamentoPixIA.DadosQrPix redecodificado = AssistentePagamentoPixIA.decodificarQrCodePix(r3.payloadPixPronto);
        checar(r3.status == AssistentePagamentoPixIA.StatusAuditoriaQr.VALOR_PREENCHIDO_PELA_IA
                        && redecodificado.valido && redecodificado.crcValido
                        && redecodificado.valorCentavos == 8500
                        && "12345678000199".equals(redecodificado.chavePix),
                "Em QR Code estático sem valor, IA preenche automaticamente R$ 85,00 gerando BR Code válido",
                "Falha ao preencher valor automático em QR Code estático!");
    }

    // 3. Normalização e validação de chave Pix real por voz ou digitação
    private static void testarNormalizacaoEValidacaoChavePixReal() {
        System.out.println("\n--- [TDD Pagamento 3] Normalização e Validação de Chave Pix Real ---");

        AssistentePagamentoPixIA.ChavePixValidada cnpj = AssistentePagamentoPixIA.normalizarEValidarChavePix("CNPJ 12.345.678/0001-99");
        checar(cnpj.valida && "12345678000199".equals(cnpj.chaveNormalizada) && "CNPJ".equals(cnpj.tipo),
                "Normaliza CNPJ falado/formatado para 12345678000199",
                "Falha na normalização de CNPJ!");

        AssistentePagamentoPixIA.ChavePixValidada tel = AssistentePagamentoPixIA.normalizarEValidarChavePix("telefone (81) 99988-7766");
        checar(tel.valida && "+5581999887766".equals(tel.chaveNormalizada) && "Telefone".equals(tel.tipo),
                "Normaliza telefone celular brasileiro para formato E.164 (+5581999887766)",
                "Falha na normalização de telefone Pix: obteve " + tel.chaveNormalizada);

        AssistentePagamentoPixIA.ChavePixValidada email = AssistentePagamentoPixIA.normalizarEValidarChavePix("caixa arroba barcentral ponto com ponto br");
        checar(email.valida && "caixa@barcentral.com.br".equals(email.chaveNormalizada) && "E-mail".equals(email.tipo),
                "Normaliza e-mail ditado por voz ('arroba' e 'ponto') para caixa@barcentral.com.br",
                "Falha na normalização de e-mail por voz: obteve " + email.chaveNormalizada);

        AssistentePagamentoPixIA.ChavePixValidada uuid = AssistentePagamentoPixIA.normalizarEValidarChavePix("123e4567-e89b-12d3-a456-426614174000");
        checar(uuid.valida && "Chave Aleatória".equals(uuid.tipo),
                "Reconhece e valida chave aleatória EVP (UUID)",
                "Falha na validação de chave aleatória!");

        AssistentePagamentoPixIA.ChavePixValidada invalida = AssistentePagamentoPixIA.normalizarEValidarChavePix("abc");
        checar(!invalida.valida,
                "Rejeita texto curto inválido como chave Pix",
                "Aceitou texto inválido como chave Pix!");
    }

    // 4. Divisão exata da conta por pessoas
    private static void testarDivisaoContaEmCentavos() {
        System.out.println("\n--- [TDD Pagamento 4] Divisão Exata da Conta por Pessoas ---");

        AssistentePagamentoPixIA.ResultadoDivisao d4 = AssistentePagamentoPixIA.calcularDivisaoComanda(10000, 4);
        checar(d4.valorPorPessoaCentavos == 2500 && d4.pessoas == 4,
                "R$ 100,00 dividido por 4 pessoas = R$ 25,00 exatos",
                "Erro na divisão exata por 4!");

        AssistentePagamentoPixIA.ResultadoDivisao d3 = AssistentePagamentoPixIA.calcularDivisaoComanda(10000, 3);
        checar(d3.valorPorPessoaCentavos == 3334 && d3.pessoas == 3,
                "R$ 100,00 dividido por 3 pessoas = R$ 33,34 por pessoa (sem faltar centavos no caixa)",
                "Erro na divisão por 3: obteve " + d3.valorPorPessoaCentavos);

        checar(AssistentePagamentoPixIA.extrairNumeroPessoasDivisao("dividir a conta por 3 pessoas") == 3
                        && AssistentePagamentoPixIA.extrairNumeroPessoasDivisao("rachar para dois") == 2,
                "Extrai corretamente número de pessoas de frases naturais em português",
                "Falha ao extrair quantidade de pessoas para divisão!");
    }

    // 5. Comandos de voz de QR Code, Colar Pix, Chave Real e Divisão no ProcessadorComandosVoz
    private static void testarComandosVozPagamentoEQrCode() {
        System.out.println("\n--- [TDD Pagamento 5] NLP de Comandos de Voz para QR Code e Pagamento ---");

        MainActivity.Estabelecimento est = CatalogoEstabelecimentosRepositorio.carregarEstabelecimentosBase().get(0);

        ProcessadorComandosVoz.ResultadoComando rQr = ProcessadorComandosVoz.processar("ler qr code do pix", est, 5000, false);
        checar(rQr.acao == ProcessadorComandosVoz.TipoAcao.LER_QR_CODE_PIX,
                "NLP reconhece 'ler qr code do pix' -> LER_QR_CODE_PIX",
                "NLP falhou para 'ler qr code do pix' (obteve " + rQr.acao + ")");

        ProcessadorComandosVoz.ResultadoComando rColar = ProcessadorComandosVoz.processar("conferir pix colado", est, 5000, false);
        checar(rColar.acao == ProcessadorComandosVoz.TipoAcao.CONFERIR_PIX_COLADO,
                "NLP reconhece 'conferir pix colado' -> CONFERIR_PIX_COLADO",
                "NLP falhou para 'conferir pix colado' (obteve " + rColar.acao + ")");

        ProcessadorComandosVoz.ResultadoComando rDiv = ProcessadorComandosVoz.processar("dividir conta por 3 pessoas", est, 6000, false);
        checar(rDiv.acao == ProcessadorComandosVoz.TipoAcao.DIVIDIR_CONTA && rDiv.quantidade == 3,
                "NLP reconhece 'dividir conta por 3 pessoas' -> DIVIDIR_CONTA (3)",
                "NLP falhou para 'dividir conta por 3 pessoas' (obteve " + rDiv.acao + ", qtd=" + rDiv.quantidade + ")");

        ProcessadorComandosVoz.ResultadoComando rChave = ProcessadorComandosVoz.processar("informar chave pix do bar", est, 5000, false);
        checar(rChave.acao == ProcessadorComandosVoz.TipoAcao.INFORMAR_CHAVE_PIX,
                "NLP reconhece 'informar chave pix do bar' -> INFORMAR_CHAVE_PIX",
                "NLP falhou para 'informar chave pix do bar' (obteve " + rChave.acao + ")");
    }

    // 6. Decodificação real de matriz de luminância (câmera) via ZXing Core
    private static void testarDecodificacaoRealDeImagemQrViaZxing() {
        System.out.println("\n--- [TDD Pagamento 6] Decodificação Real de Imagem QR Code via ZXing Core ---");
        try {
            String payloadOriginal = ComandaPixUtilitarios.gerarPayloadPix("12345678000199", "Parraxaxa", "Recife", 46.00, "PED4455");
            int tamanho = 320;
            BitMatrix matrix = new QRCodeWriter().encode(payloadOriginal, BarcodeFormat.QR_CODE, tamanho, tamanho);
            byte[] yuvLuminancia = new byte[tamanho * tamanho];
            for (int y = 0; y < tamanho; y++) {
                for (int x = 0; x < tamanho; x++) {
                    yuvLuminancia[y * tamanho + x] = matrix.get(x, y) ? (byte) 0x10 : (byte) 0xF0;
                }
            }
            String decodificado = AssistentePagamentoPixIA.decodificarQrDeLuminancia(yuvLuminancia, tamanho, tamanho);
            checar(payloadOriginal.equals(decodificado),
                    "ZXing Core decodificou 100% offline o QR Code Pix a partir do quadro de câmera simulado",
                    "Falha na decodificação de luminância QR via ZXing Core: obteve " + decodificado);
        } catch (Exception e) {
            checar(false, "", "Exceção ao testar decodificação QR via ZXing Core: " + e.getMessage());
        }
    }

    // 7. AndroidManifest, LeitorQrPixActivity e botões acessíveis no layout
    private static void testarManifestActivityELayoutAcessivelQr() {
        System.out.println("\n--- [TDD Pagamento 7] Manifest, Câmera Acessível e Botões no Layout ---");
        String manifest = lerArquivoApp("AndroidManifest.xml");
        checar(manifest.contains("android.permission.CAMERA") && manifest.contains(".LeitorQrPixActivity"),
                "AndroidManifest declara permissão CAMERA e registra LeitorQrPixActivity",
                "AndroidManifest não declara CAMERA ou LeitorQrPixActivity!");

        String layout = lerArquivoApp("res/layout/activity_main.xml");
        checar(layout.contains("btnLerQrCodePix")
                        && layout.contains("btnConferirPixColado")
                        && layout.contains("btnInformarChavePix")
                        && layout.contains("btnDividirConta"),
                "activity_main.xml contém botões acessíveis para Ler QR Code Pix, Conferir Pix Colado, Informar Chave Pix e Dividir Conta",
                "activity_main.xml ainda não contém todos os controles acessíveis de assistência de pagamento/QR!");

        String leitor = lerArquivoApp("src/br/ufrpe/comandafalada/LeitorQrPixActivity.java");
        checar(leitor.contains("QRCodeReader") && leitor.contains("ToneGenerator") && leitor.contains("Vibrator"),
                "LeitorQrPixActivity implementa decodificação offline com feedback sonoro e tátil para pessoas cegas",
                "LeitorQrPixActivity ausente ou sem feedback sonoro/tátil acessível!");
    }
}
