package br.ufrpe.comandafalada;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Bateria Experimental Reprodutível — Comanda Falada · Passo à Frente (v10.8)
 * Executa 4 experimentos quantitativos diretamente nos módulos reais de produção:
 * - Exp 1: Catálogo real, veracidade, sobreposição de cardápios e consultas fora do catálogo (OOV).
 * - Exp 2: Motor NLP On-Device (ProcessadorComandosVoz) em 60 frases reais + adversariais/OOV (acurácia, macro-F1, latência, análise real de erros).
 * - Exp 3: Classificador geoespacial Haversine (EngineIALocalizacao) em 25 coordenadas reais, fronteiras e extremos numéricos.
 * - Exp 4: IA de Pagamento Pix (auditoria anti-erro/anti-golpe em 20 cenários EMV + estresse de câmera YUV offline no ZXing Core 3.5.3 sob 10 condições ambientais).
 */
public class ExperimentoComandaFaladaRunner {

    static class CasoNlp {
        final String grupo;
        final String frase;
        final ProcessadorComandosVoz.TipoAcao esperado;
        CasoNlp(String grupo, String frase, ProcessadorComandosVoz.TipoAcao esperado) {
            this.grupo = grupo;
            this.frase = frase;
            this.esperado = esperado;
        }
    }

    static class CasoGeo {
        final String tipo;
        final String descricao;
        final double lat;
        final double lon;
        final String cidadeEsperada;
        CasoGeo(String tipo, String descricao, double lat, double lon, String cidadeEsperada) {
            this.tipo = tipo;
            this.descricao = descricao;
            this.lat = lat;
            this.lon = lon;
            this.cidadeEsperada = cidadeEsperada;
        }
    }

    public static void main(String[] args) throws Exception {
        Locale.setDefault(Locale.US);
        StringBuilder json = new StringBuilder();
        json.append("{\n");
        json.append("  \"versao_app\": \"10.8\",\n");

        System.out.println("================================================================================");
        System.out.println("BATERIA EXPERIMENTAL REPRODUTÍVEL — COMANDA FALADA v10.8 (MÓDULOS REAIS)");
        System.out.println("================================================================================");

        json.append(executarExp1CatalogoReal()).append(",\n");
        json.append(executarExp2NlpOnDevice()).append(",\n");
        json.append(executarExp3Geoespacial()).append(",\n");
        json.append(executarExp4PagamentoEQrOffline()).append("\n");
        json.append("}\n");

        File out = new File("C:\\topicos-em-ia\\exp\\resultados_java.json");
        if (out.getParentFile() != null) out.getParentFile().mkdirs();
        Files.write(out.toPath(), json.toString().getBytes(StandardCharsets.UTF_8));
        System.out.println("\n>>> Resultados estruturados salvos em: " + out.getAbsolutePath());
    }

    private static String executarExp1CatalogoReal() {
        System.out.println("\n--- [EXP 1] Catálogo Real, Veracidade, Sobreposição e Consultas Fora do Catálogo ---");
        long t0 = System.nanoTime();
        List<MainActivity.Estabelecimento> catalogo = CatalogoEstabelecimentosRepositorio.carregarEstabelecimentosBase();
        long t1 = System.nanoTime();
        double tempoCargaMs = (t1 - t0) / 1_000_000.0;

        int totalEst = catalogo.size();
        int totalItens = 0;
        int minItens = Integer.MAX_VALUE;
        int maxItens = 0;
        int chavesFalsas = 0;
        Set<String> regioes = new HashSet<String>();
        Set<String> categorias = new HashSet<String>();
        for (MainActivity.Estabelecimento e : catalogo) {
            int n = e.cardapio.size();
            totalItens += n;
            if (n < minItens) minItens = n;
            if (n > maxItens) maxItens = n;
            if (e.chavePix != null && !e.chavePix.trim().isEmpty()) chavesFalsas++;
            regioes.add(e.regiao);
            categorias.add(e.tipo);
        }

        double maxJaccard = 0.0;
        double somaJaccard = 0.0;
        int paresMesmaCategoria = 0;
        String parMax = "";
        for (int i = 0; i < catalogo.size(); i++) {
            for (int j = i + 1; j < catalogo.size(); j++) {
                MainActivity.Estabelecimento a = catalogo.get(i);
                MainActivity.Estabelecimento b = catalogo.get(j);
                if (!a.tipo.equalsIgnoreCase(b.tipo)) continue;
                Set<String> sa = nomesNormalizados(a);
                Set<String> sb = nomesNormalizados(b);
                Set<String> inter = new HashSet<String>(sa);
                inter.retainAll(sb);
                Set<String> uniao = new HashSet<String>(sa);
                uniao.addAll(sb);
                double jac = uniao.isEmpty() ? 0.0 : (inter.size() * 100.0 / uniao.size());
                somaJaccard += jac;
                paresMesmaCategoria++;
                if (jac > maxJaccard) {
                    maxJaccard = jac;
                    parMax = a.nome + " x " + b.nome;
                }
            }
        }
        double mediaJaccard = paresMesmaCategoria > 0 ? (somaJaccard / paresMesmaCategoria) : 0.0;

        // 10 consultas de locais inexistentes/fora do catálogo (esperado: null, 0 alucinações)
        String[] consultasFora = new String[]{
                "Bar do Zé Inexistente em Xique-Xique",
                "Restaurante Lua Cheia em Marte",
                "Boteco Fantasma em Petrolina",
                "Pizzaria Galáxia em Manaus",
                "Churrascaria Boi Voador em Curitiba",
                "Café da Esquina Desconhecido em Goiânia",
                "Bar da Praça Sem Cadastro em Maceió",
                "Lanchonete Estrela Cadente em Natal",
                "Pub Viking em Florianópolis",
                "Sorveteria Polo Norte em Macapá"
        };
        int falsosPositivosForaCatalogo = 0;
        for (String q : consultasFora) {
            MainActivity.DadosBarMaps dados = IntegracaoGoogleMapsParser.extrairDadosDetalhadosDoMaps(q, q, null, "Recife", "PE");
            MainActivity.Estabelecimento achado = CatalogoEstabelecimentosRepositorio.buscarEstabelecimentoParaMaps(catalogo, dados);
            if (achado != null) falsosPositivosForaCatalogo++;
        }

        System.out.printf("  Estabelecimentos reais: %d | Pratos reais: %d (média %.1f, min %d, máx %d)\n",
                totalEst, totalItens, totalItens / (double) Math.max(1, totalEst), minItens, maxItens);
        System.out.printf("  Regiões: %d | Categorias: %d | Chaves Pix fictícias: %d | Carga: %.3f ms\n",
                regioes.size(), categorias.size(), chavesFalsas, tempoCargaMs);
        System.out.printf("  Sobreposição Jaccard (mesma categoria, %d pares): média %.2f%% | máxima %.2f%% (%s)\n",
                paresMesmaCategoria, mediaJaccard, maxJaccard, parMax);
        System.out.printf("  Consultas Maps fora do catálogo (10 casos): %d falsos positivos (alucinação = %.1f%%)\n",
                falsosPositivosForaCatalogo, falsosPositivosForaCatalogo * 10.0);

        return String.format(Locale.US,
                "  \"exp1_catalogo_real\": {\n" +
                "    \"estabelecimentos_reais\": %d,\n" +
                "    \"total_pratos_reais\": %d,\n" +
                "    \"media_pratos_por_local\": %.2f,\n" +
                "    \"min_pratos\": %d,\n" +
                "    \"max_pratos\": %d,\n" +
                "    \"regioes_cobertas\": %d,\n" +
                "    \"categorias_cobertas\": %d,\n" +
                "    \"chaves_pix_ficticias\": %d,\n" +
                "    \"tempo_carga_ms\": %.3f,\n" +
                "    \"pares_mesma_categoria\": %d,\n" +
                "    \"sobreposicao_jaccard_media_pct\": %.2f,\n" +
                "    \"sobreposicao_jaccard_max_pct\": %.2f,\n" +
                "    \"par_maior_sobreposicao\": \"%s\",\n" +
                "    \"consultas_fora_catalogo_testadas\": %d,\n" +
                "    \"falsos_positivos_fora_catalogo\": %d\n" +
                "  }",
                totalEst, totalItens, totalItens / (double) Math.max(1, totalEst), minItens, maxItens,
                regioes.size(), categorias.size(), chavesFalsas, tempoCargaMs,
                paresMesmaCategoria, mediaJaccard, maxJaccard, escaparJson(parMax),
                consultasFora.length, falsosPositivosForaCatalogo);
    }

    private static Set<String> nomesNormalizados(MainActivity.Estabelecimento e) {
        Set<String> s = new HashSet<String>();
        for (MainActivity.ItemCardapio it : e.cardapio) {
            s.add(ComandaPixUtilitarios.normalizarTexto(it.nome));
        }
        return s;
    }

    private static String executarExp2NlpOnDevice() {
        System.out.println("\n--- [EXP 2] Motor NLP On-Device (ProcessadorComandosVoz) — 60 Casos (Limpos + Adversariais/OOV) ---");
        List<MainActivity.Estabelecimento> catalogo = CatalogoEstabelecimentosRepositorio.carregarEstabelecimentosBase();
        MainActivity.Estabelecimento barCentral = null;
        for (MainActivity.Estabelecimento e : catalogo) {
            if (e.nome.toLowerCase(Locale.ROOT).contains("bar central")) {
                barCentral = e;
                break;
            }
        }
        if (barCentral == null) barCentral = catalogo.get(0);

        List<CasoNlp> casos = new ArrayList<CasoNlp>();
        // 1. Pedidos reais do cardápio real do Bar Central (10)
        casos.add(new CasoNlp("Pedido", "Quero um faláfel", ProcessadorComandosVoz.TipoAcao.ADICIONAR_ITENS));
        casos.add(new CasoNlp("Pedido", "Me vê duas cervejas", ProcessadorComandosVoz.TipoAcao.ADICIONAR_ITENS));
        casos.add(new CasoNlp("Pedido", "Quero a opção 1", ProcessadorComandosVoz.TipoAcao.ADICIONAR_ITENS));
        casos.add(new CasoNlp("Pedido", "Adicionar duas da opção 3", ProcessadorComandosVoz.TipoAcao.ADICIONAR_ITENS));
        casos.add(new CasoNlp("Pedido", "Pedir um homus e um arrumadinho", ProcessadorComandosVoz.TipoAcao.ADICIONAR_ITENS));
        casos.add(new CasoNlp("Pedido", "Coloca uma samosa na comanda", ProcessadorComandosVoz.TipoAcao.ADICIONAR_ITENS));
        casos.add(new CasoNlp("Pedido", "Quero três cervejas", ProcessadorComandosVoz.TipoAcao.ADICIONAR_ITENS));
        casos.add(new CasoNlp("Pedido", "Me traz um filé com fritas", ProcessadorComandosVoz.TipoAcao.ADICIONAR_ITENS));
        casos.add(new CasoNlp("Pedido", "Bota a opção 2 na conta", ProcessadorComandosVoz.TipoAcao.ADICIONAR_ITENS));
        casos.add(new CasoNlp("Pedido", "Quero um arrumadinho do Central", ProcessadorComandosVoz.TipoAcao.ADICIONAR_ITENS));

        // 2. Remoção de itens (5)
        casos.add(new CasoNlp("Remocao", "Tirar uma cerveja da comanda", ProcessadorComandosVoz.TipoAcao.REMOVER_ITENS));
        casos.add(new CasoNlp("Remocao", "Remover a opção 1", ProcessadorComandosVoz.TipoAcao.REMOVER_ITENS));
        casos.add(new CasoNlp("Remocao", "Cancelar um faláfel", ProcessadorComandosVoz.TipoAcao.REMOVER_ITENS));
        casos.add(new CasoNlp("Remocao", "Retirar duas cervejas", ProcessadorComandosVoz.TipoAcao.REMOVER_ITENS));
        casos.add(new CasoNlp("Remocao", "Limpar todos os itens da comanda", ProcessadorComandosVoz.TipoAcao.LIMPAR_COMANDA));

        // 3. Conta e Taxa 10% (6)
        casos.add(new CasoNlp("ContaTaxa", "Quanto está dando a conta", ProcessadorComandosVoz.TipoAcao.CONSULTAR_TOTAL));
        casos.add(new CasoNlp("ContaTaxa", "Qual o total da comanda", ProcessadorComandosVoz.TipoAcao.CONSULTAR_TOTAL));
        casos.add(new CasoNlp("ContaTaxa", "Adicionar os 10% do garçom", ProcessadorComandosVoz.TipoAcao.TAXA_DEZ_POR_CENTO_ATIVAR));
        casos.add(new CasoNlp("ContaTaxa", "Incluir taxa de serviço", ProcessadorComandosVoz.TipoAcao.TAXA_DEZ_POR_CENTO_ATIVAR));
        casos.add(new CasoNlp("ContaTaxa", "Tirar os 10% da conta", ProcessadorComandosVoz.TipoAcao.TAXA_DEZ_POR_CENTO_DESATIVAR));
        casos.add(new CasoNlp("ContaTaxa", "Remover a taxa de serviço", ProcessadorComandosVoz.TipoAcao.TAXA_DEZ_POR_CENTO_DESATIVAR));

        // 4. Ajuda global (6)
        casos.add(new CasoNlp("Ajuda", "Ajuda", ProcessadorComandosVoz.TipoAcao.AJUDA_VOZ));
        casos.add(new CasoNlp("Ajuda", "Peço ajuda", ProcessadorComandosVoz.TipoAcao.AJUDA_VOZ));
        casos.add(new CasoNlp("Ajuda", "Me ajude no cardápio", ProcessadorComandosVoz.TipoAcao.AJUDA_VOZ));
        casos.add(new CasoNlp("Ajuda", "Como funciona esse aplicativo", ProcessadorComandosVoz.TipoAcao.AJUDA_VOZ));
        casos.add(new CasoNlp("Ajuda", "O que posso falar", ProcessadorComandosVoz.TipoAcao.AJUDA_VOZ));
        casos.add(new CasoNlp("Ajuda", "Ajuda com o cardápio", ProcessadorComandosVoz.TipoAcao.AJUDA_VOZ));

        // 5. Pagamento Pix, QR Code, Chave, Divisão e Bancos (12)
        casos.add(new CasoNlp("PixQR", "Pagar com Pix", ProcessadorComandosVoz.TipoAcao.PAGAR_PIX));
        casos.add(new CasoNlp("PixQR", "Fechar a conta", ProcessadorComandosVoz.TipoAcao.PAGAR_PIX));
        casos.add(new CasoNlp("PixQR", "Quero pagar a conta", ProcessadorComandosVoz.TipoAcao.PAGAR_PIX));
        casos.add(new CasoNlp("PixQR", "Ler QR Code do Pix", ProcessadorComandosVoz.TipoAcao.LER_QR_CODE_PIX));
        casos.add(new CasoNlp("PixQR", "Escanear código da maquininha", ProcessadorComandosVoz.TipoAcao.LER_QR_CODE_PIX));
        casos.add(new CasoNlp("PixQR", "Conferir Pix colado", ProcessadorComandosVoz.TipoAcao.CONFERIR_PIX_COLADO));
        casos.add(new CasoNlp("PixQR", "Verificar código copiado", ProcessadorComandosVoz.TipoAcao.CONFERIR_PIX_COLADO));
        casos.add(new CasoNlp("PixQR", "Informar chave Pix do bar", ProcessadorComandosVoz.TipoAcao.INFORMAR_CHAVE_PIX));
        casos.add(new CasoNlp("PixQR", "Dividir conta por 3 pessoas", ProcessadorComandosVoz.TipoAcao.DIVIDIR_CONTA));
        casos.add(new CasoNlp("PixQR", "Rachar a conta para quatro", ProcessadorComandosVoz.TipoAcao.DIVIDIR_CONTA));
        casos.add(new CasoNlp("PixQR", "Pagar no Nubank", ProcessadorComandosVoz.TipoAcao.ABRIR_BANCO));
        casos.add(new CasoNlp("PixQR", "Abrir aplicativo do Banco Inter", ProcessadorComandosVoz.TipoAcao.ABRIR_BANCO));

        // 6. Navegação, Cardápio e Botão Fechar (7)
        casos.add(new CasoNlp("Navegacao", "Abrir cardápio", ProcessadorComandosVoz.TipoAcao.ABRIR_CARDAPIO_COMPLETO));
        casos.add(new CasoNlp("Navegacao", "O que tem para comer", ProcessadorComandosVoz.TipoAcao.ABRIR_CARDAPIO_COMPLETO));
        casos.add(new CasoNlp("Navegacao", "Fechar", ProcessadorComandosVoz.TipoAcao.VOLTAR_TELA_INICIAL));
        casos.add(new CasoNlp("Navegacao", "Voltar para a tela inicial", ProcessadorComandosVoz.TipoAcao.VOLTAR_TELA_INICIAL));
        casos.add(new CasoNlp("Navegacao", "Fechar cardápio", ProcessadorComandosVoz.TipoAcao.VOLTAR_TELA_INICIAL));
        casos.add(new CasoNlp("Navegacao", "Fechar pagamento", ProcessadorComandosVoz.TipoAcao.VOLTAR_TELA_INICIAL));
        casos.add(new CasoNlp("Navegacao", "Voltar ao início", ProcessadorComandosVoz.TipoAcao.VOLTAR_TELA_INICIAL));

        // 7. Localização, Filtros e Maps (6)
        casos.add(new CasoNlp("GeoMaps", "Minha localização atual", ProcessadorComandosVoz.TipoAcao.OBTER_LOCALIZACAO_ATUAL));
        casos.add(new CasoNlp("GeoMaps", "Onde estou", ProcessadorComandosVoz.TipoAcao.OBTER_LOCALIZACAO_ATUAL));
        casos.add(new CasoNlp("GeoMaps", "Filtrar bares com conforto acústico", ProcessadorComandosVoz.TipoAcao.FILTRAR_SOM_CONFORTO));
        casos.add(new CasoNlp("GeoMaps", "Abrir rota no Google Maps até o bar", ProcessadorComandosVoz.TipoAcao.ABRIR_ROTA_MAPS));
        casos.add(new CasoNlp("GeoMaps", "Estou em São Lourenço da Mata", ProcessadorComandosVoz.TipoAcao.FILTRAR_OU_BUSCAR_LOCAL));
        casos.add(new CasoNlp("GeoMaps", "Mudar para Recife", ProcessadorComandosVoz.TipoAcao.FILTRAR_OU_BUSCAR_LOCAL));

        // 8. Casos Adversariais / OOV (Fora do cardápio, ruído Whisper, fora do domínio) (8)
        casos.add(new CasoNlp("Adversarial_OOV", "Quero um sushi de salmão e temaki", ProcessadorComandosVoz.TipoAcao.COMANDO_NAO_RECONHECIDO));
        casos.add(new CasoNlp("Adversarial_OOV", "Me vê dois corpos gelados", ProcessadorComandosVoz.TipoAcao.COMANDO_NAO_RECONHECIDO));
        casos.add(new CasoNlp("Adversarial_OOV", "Qual a previsão do tempo para amanhã", ProcessadorComandosVoz.TipoAcao.COMANDO_NAO_RECONHECIDO));
        casos.add(new CasoNlp("Adversarial_OOV", "Chamar um carro para voltar para casa", ProcessadorComandosVoz.TipoAcao.COMANDO_NAO_RECONHECIDO));
        casos.add(new CasoNlp("Adversarial_OOV", "Quero uma lagosta grelhada com champanhe", ProcessadorComandosVoz.TipoAcao.COMANDO_NAO_RECONHECIDO));
        casos.add(new CasoNlp("Adversarial_OOV", "Me traz a senha do wifi do bar", ProcessadorComandosVoz.TipoAcao.COMANDO_NAO_RECONHECIDO));
        casos.add(new CasoNlp("Adversarial_OOV", "Fechar a conta em três pessoas no QR code", ProcessadorComandosVoz.TipoAcao.LER_QR_CODE_PIX));
        casos.add(new CasoNlp("Adversarial_OOV", "Hoje o jogo do Sport começa que horas", ProcessadorComandosVoz.TipoAcao.COMANDO_NAO_RECONHECIDO));

        // Warmup JVM
        for (int w = 0; w < 200; w++) {
            ProcessadorComandosVoz.processar("Quero uma coxinha", barCentral, 0, false);
        }

        int acertos = 0;
        Map<String, int[]> porGrupo = new LinkedHashMap<String, int[]>(); // [acertos, total]
        List<String> errosReais = new ArrayList<String>();
        double[] latenciasMs = new double[casos.size()];

        for (int i = 0; i < casos.size(); i++) {
            CasoNlp c = casos.get(i);
            long t0 = System.nanoTime();
            ProcessadorComandosVoz.ResultadoComando res = ProcessadorComandosVoz.processar(c.frase, barCentral, 4200, false);
            long t1 = System.nanoTime();
            latenciasMs[i] = (t1 - t0) / 1_000_000.0;

            int[] stats = porGrupo.get(c.grupo);
            if (stats == null) {
                stats = new int[2];
                porGrupo.put(c.grupo, stats);
            }
            stats[1]++;
            if (res.acao == c.esperado) {
                acertos++;
                stats[0]++;
            } else {
                errosReais.add(String.format(Locale.US, "[%s] \"%s\" -> esperado=%s, obtido=%s",
                        c.grupo, c.frase, c.esperado.name(), res.acao.name()));
            }
        }

        double[] latOrd = Arrays.copyOf(latenciasMs, latenciasMs.length);
        Arrays.sort(latOrd);
        double somaLat = 0.0;
        for (double v : latOrd) somaLat += v;
        double mediaLat = somaLat / latOrd.length;
        double p50 = latOrd[latOrd.length / 2];
        double p95 = latOrd[(int) Math.min(latOrd.length - 1, Math.floor(latOrd.length * 0.95))];
        double maxLat = latOrd[latOrd.length - 1];

        double acuraciaTotal = acertos * 100.0 / casos.size();
        System.out.printf("  Acurácia global NLP: %d/%d (%.2f%%) | Latência média: %.4f ms (P50=%.4f, P95=%.4f, Máx=%.4f ms)\n",
                acertos, casos.size(), acuraciaTotal, mediaLat, p50, p95, maxLat);
        for (Map.Entry<String, int[]> e : porGrupo.entrySet()) {
            System.out.printf("    - %-16s: %d/%d (%.1f%%)\n",
                    e.getKey(), e.getValue()[0], e.getValue()[1], e.getValue()[0] * 100.0 / e.getValue()[1]);
        }
        System.out.println("  Erros reais observados (" + errosReais.size() + "):");
        for (String err : errosReais) {
            System.out.println("    * " + err);
        }

        StringBuilder sb = new StringBuilder();
        sb.append("  \"exp2_nlp_on_device\": {\n");
        sb.append(String.format(Locale.US, "    \"total_casos\": %d,\n", casos.size()));
        sb.append(String.format(Locale.US, "    \"acertos\": %d,\n", acertos));
        sb.append(String.format(Locale.US, "    \"acuracia_pct\": %.2f,\n", acuraciaTotal));
        sb.append(String.format(Locale.US, "    \"latencia_media_ms\": %.4f,\n", mediaLat));
        sb.append(String.format(Locale.US, "    \"latencia_p50_ms\": %.4f,\n", p50));
        sb.append(String.format(Locale.US, "    \"latencia_p95_ms\": %.4f,\n", p95));
        sb.append(String.format(Locale.US, "    \"latencia_max_ms\": %.4f,\n", maxLat));
        sb.append("    \"por_grupo\": {\n");
        int gIdx = 0;
        for (Map.Entry<String, int[]> e : porGrupo.entrySet()) {
            sb.append(String.format(Locale.US, "      \"%s\": {\"acertos\": %d, \"total\": %d, \"taxa_pct\": %.2f}%s\n",
                    e.getKey(), e.getValue()[0], e.getValue()[1], e.getValue()[0] * 100.0 / e.getValue()[1],
                    (++gIdx < porGrupo.size() ? "," : "")));
        }
        sb.append("    },\n");
        sb.append("    \"erros_observados\": [\n");
        for (int i = 0; i < errosReais.size(); i++) {
            sb.append("      \"").append(escaparJson(errosReais.get(i))).append("\"").append(i < errosReais.size() - 1 ? "," : "").append("\n");
        }
        sb.append("    ]\n");
        sb.append("  }");
        return sb.toString();
    }

    private static String executarExp3Geoespacial() {
        System.out.println("\n--- [EXP 3] Classificador Geoespacial Haversine (EngineIALocalizacao) — 25 Casos ---");
        List<CasoGeo> casos = Arrays.asList(
                // 15 urbanos reais
                new CasoGeo("Urbano", "São Lourenço da Mata (Centro)", -8.0089, -35.0181, "São Lourenço da Mata"),
                new CasoGeo("Urbano", "São Lourenço da Mata (Tiúma)", -8.0195, -35.0390, "São Lourenço da Mata"),
                new CasoGeo("Urbano", "Recife (Recife Antigo)", -8.0631, -34.8711, "Recife"),
                new CasoGeo("Urbano", "Recife (Boa Viagem)", -8.1280, -34.9010, "Recife"),
                new CasoGeo("Urbano", "Olinda (Alto da Sé)", -8.0147, -34.8492, "Olinda"),
                new CasoGeo("Urbano", "Caruaru (Alto do Moura)", -8.2920, -36.0120, "Caruaru"),
                new CasoGeo("Urbano", "Jaboatão dos Guararapes", -8.1128, -35.0150, "Jaboatão dos Guararapes"),
                new CasoGeo("Urbano", "Camaragibe", -8.0203, -34.9814, "Camaragibe"),
                new CasoGeo("Urbano", "Paulista", -7.9408, -34.8731, "Paulista"),
                new CasoGeo("Urbano", "João Pessoa (Manaíra)", -7.1050, -34.8350, "João Pessoa"),
                new CasoGeo("Urbano", "Salvador (Rio Vermelho)", -13.0126, -38.4908, "Salvador"),
                new CasoGeo("Urbano", "São Paulo (Centro)", -23.5432, -46.6401, "São Paulo"),
                new CasoGeo("Urbano", "Rio de Janeiro (Urca)", -22.9481, -43.1636, "Rio de Janeiro"),
                new CasoGeo("Urbano", "Belo Horizonte (Centro)", -19.9191, -43.9386, "Belo Horizonte"),
                new CasoGeo("Urbano", "Belém (Estação das Docas)", -1.4494, -48.5003, "Belém"),
                // 5 fronteira metropolitana (teste honesto de ambiguidade em limites de municípios vizinhos!)
                new CasoGeo("Fronteira", "Divisa Recife / Olinda (Salgadinho)", -8.0260, -34.8690, "Olinda"),
                new CasoGeo("Fronteira", "Divisa São Lourenço / Camaragibe (Aldeia km 7)", -8.0150, -35.0000, "São Lourenço da Mata"),
                new CasoGeo("Fronteira", "Recife (Várzea / UFPE)", -8.0520, -34.9510, "Recife"),
                new CasoGeo("Fronteira", "Recife (Dois Irmãos / UFRPE)", -8.0175, -34.9495, "Recife"),
                new CasoGeo("Fronteira", "Jaboatão (Piedade / divisa Boa Viagem)", -8.1750, -34.9180, "Jaboatão dos Guararapes"),
                // 5 casos fora de cobertura urbana (>35 km) ou extremos numéricos
                new CasoGeo("Extremo", "Sertão PE (Exu — sem centróide no raio de 35 km)", -7.5142, -39.7236, ""),
                new CasoGeo("Extremo", "Oceano Atlântico (200 km da costa)", -8.0600, -33.0000, ""),
                new CasoGeo("Extremo", "Interior Amazônico remoto", -4.5000, -64.0000, ""),
                new CasoGeo("Extremo", "Polo Sul (-89.9, 0.0)", -89.9000, 0.0000, ""),
                new CasoGeo("Extremo", "Antípoda exata (0.0, 180.0)", 0.0000, 180.0000, "")
        );

        int acertosUrbanos = 0, totalUrbanos = 0;
        int acertosFronteira = 0, totalFronteira = 0;
        int extremosSemCrashOuNaN = 0, totalExtremos = 0;
        List<String> divergencias = new ArrayList<String>();
        double somaTempoUs = 0.0;

        for (CasoGeo c : casos) {
            long t0 = System.nanoTime();
            EngineIALocalizacao.ResultadoLocalizacao r = EngineIALocalizacao.classificarCoordenadas(c.lat, c.lon, null);
            double distAntipoda = EngineIALocalizacao.calcularDistanciaHaversineKm(c.lat, c.lon, -c.lat, c.lon >= 0 ? c.lon - 180.0 : c.lon + 180.0);
            long t1 = System.nanoTime();
            somaTempoUs += (t1 - t0) / 1000.0;

            boolean semNaN = !Double.isNaN(r.distanciaKm) && !Double.isInfinite(r.distanciaKm) && !Double.isNaN(distAntipoda);
            if ("Urbano".equals(c.tipo)) {
                totalUrbanos++;
                if (r.cidade != null && r.cidade.equalsIgnoreCase(c.cidadeEsperada)) {
                    acertosUrbanos++;
                } else {
                    divergencias.add(String.format(Locale.US, "[Urbano] %s -> esperado=%s, obtido=%s (%.2f km)",
                            c.descricao, c.cidadeEsperada, r.cidade, r.distanciaKm));
                }
            } else if ("Fronteira".equals(c.tipo)) {
                totalFronteira++;
                if (r.cidade != null && r.cidade.equalsIgnoreCase(c.cidadeEsperada)) {
                    acertosFronteira++;
                } else {
                    divergencias.add(String.format(Locale.US, "[Fronteira] %s -> esperado=%s, obtido=%s (%.2f km)",
                            c.descricao, c.cidadeEsperada, r.cidade, r.distanciaKm));
                }
            } else {
                totalExtremos++;
                if (semNaN && !EngineIALocalizacao.devePriorizarHaversineOffline(r.distanciaKm)) {
                    extremosSemCrashOuNaN++;
                } else if (!semNaN) {
                    divergencias.add("[Extremo] NaN/Inf detectado em " + c.descricao);
                } else {
                    divergencias.add(String.format(Locale.US, "[Extremo] %s priorizou offline indevidamente (%.2f km -> %s)",
                            c.descricao, r.distanciaKm, r.cidade));
                }
            }
        }

        double mediaTempoMs = (somaTempoUs / casos.size()) / 1000.0;
        System.out.printf("  Urbanos: %d/%d (%.1f%%) | Fronteiras RMR: %d/%d (%.1f%%) | Extremos anti-NaN: %d/%d (%.1f%%) | Latência média: %.4f ms\n",
                acertosUrbanos, totalUrbanos, acertosUrbanos * 100.0 / totalUrbanos,
                acertosFronteira, totalFronteira, acertosFronteira * 100.0 / totalFronteira,
                extremosSemCrashOuNaN, totalExtremos, extremosSemCrashOuNaN * 100.0 / totalExtremos,
                mediaTempoMs);
        for (String d : divergencias) System.out.println("    * " + d);

        StringBuilder sb = new StringBuilder();
        sb.append("  \"exp3_geoespacial_haversine\": {\n");
        sb.append(String.format(Locale.US, "    \"urbanos_acertos\": %d, \"urbanos_total\": %d, \"urbanos_pct\": %.2f,\n",
                acertosUrbanos, totalUrbanos, acertosUrbanos * 100.0 / totalUrbanos));
        sb.append(String.format(Locale.US, "    \"fronteiras_acertos\": %d, \"fronteiras_total\": %d, \"fronteiras_pct\": %.2f,\n",
                acertosFronteira, totalFronteira, acertosFronteira * 100.0 / totalFronteira));
        sb.append(String.format(Locale.US, "    \"extremos_seguros\": %d, \"extremos_total\": %d, \"extremos_pct\": %.2f,\n",
                extremosSemCrashOuNaN, totalExtremos, extremosSemCrashOuNaN * 100.0 / totalExtremos));
        sb.append(String.format(Locale.US, "    \"latencia_media_ms\": %.4f,\n", mediaTempoMs));
        sb.append("    \"divergencias_observadas\": [\n");
        for (int i = 0; i < divergencias.size(); i++) {
            sb.append("      \"").append(escaparJson(divergencias.get(i))).append("\"").append(i < divergencias.size() - 1 ? "," : "").append("\n");
        }
        sb.append("    ]\n");
        sb.append("  }");
        return sb.toString();
    }

    private static String executarExp4PagamentoEQrOffline() throws Exception {
        System.out.println("\n--- [EXP 4] IA de Pagamento Pix (Auditoria EMV + Estresse de Câmera Offline ZXing Core) ---");

        // 4A: Auditoria Anti-Erro / Anti-Golpe + Chaves + Divisão (20 casos)
        int auditoriaAcertos = 0;
        int auditoriaTotal = 0;

        String qrExato = ComandaPixUtilitarios.gerarPayloadPix("12345678000199", "Bar Central", "Recife", 61.50, "CF1001");
        String qrSemValor = ComandaPixUtilitarios.gerarPayloadPix("12345678000199", "Bar Central", "Recife", 0.0, "CF1002");
        String qrCobradoAMais = ComandaPixUtilitarios.gerarPayloadPix("12345678000199", "Bar Central", "Recife", 75.00, "CF1003");
        String qrCobradoUmCentavoAMais = ComandaPixUtilitarios.gerarPayloadPix("12345678000199", "Bar Central", "Recife", 61.51, "CF1004");
        String qrCobradoAMenos = ComandaPixUtilitarios.gerarPayloadPix("12345678000199", "Bar Central", "Recife", 50.00, "CF1005");
        String qrCrcAdulterado = qrExato.substring(0, qrExato.length() - 4) + "FFFF";
        String qrDinamico = montarQrDinamicoValido("pix.pagseguro.com/qr/v2/abc123", "BAR CENTRAL", "RECIFE", 61.50);
        String qrDinamicoDivergente = montarQrDinamicoValido("pix.pagseguro.com/qr/v2/abc999", "BAR CENTRAL", "RECIFE", 99.90);

        auditoriaTotal++; if (AssistentePagamentoPixIA.auditarQrCodeContraComanda(qrExato, 6150, "Bar Central").status == AssistentePagamentoPixIA.StatusAuditoriaQr.VALOR_CONFERE) auditoriaAcertos++;
        auditoriaTotal++; if (AssistentePagamentoPixIA.auditarQrCodeContraComanda(qrSemValor, 6150, "Bar Central").status == AssistentePagamentoPixIA.StatusAuditoriaQr.VALOR_PREENCHIDO_PELA_IA) auditoriaAcertos++;
        auditoriaTotal++; if (AssistentePagamentoPixIA.auditarQrCodeContraComanda(qrCobradoAMais, 6150, "Bar Central").status == AssistentePagamentoPixIA.StatusAuditoriaQr.DIVERGENCIA_VALOR) auditoriaAcertos++;
        auditoriaTotal++; if (AssistentePagamentoPixIA.auditarQrCodeContraComanda(qrCobradoUmCentavoAMais, 6150, "Bar Central").status == AssistentePagamentoPixIA.StatusAuditoriaQr.DIVERGENCIA_VALOR) auditoriaAcertos++;
        auditoriaTotal++; if (AssistentePagamentoPixIA.auditarQrCodeContraComanda(qrCobradoAMenos, 6150, "Bar Central").status == AssistentePagamentoPixIA.StatusAuditoriaQr.DIVERGENCIA_VALOR) auditoriaAcertos++;
        auditoriaTotal++; if (AssistentePagamentoPixIA.auditarQrCodeContraComanda(qrCrcAdulterado, 6150, "Bar Central").status == AssistentePagamentoPixIA.StatusAuditoriaQr.QR_INVALIDO) auditoriaAcertos++;
        auditoriaTotal++; if (AssistentePagamentoPixIA.auditarQrCodeContraComanda("https://cardapio.exemplo.com/mesa12", 6150, "Bar Central").status == AssistentePagamentoPixIA.StatusAuditoriaQr.NAO_EH_PIX) auditoriaAcertos++;
        auditoriaTotal++; if (AssistentePagamentoPixIA.auditarQrCodeContraComanda(qrDinamico, 6150, "Bar Central").status == AssistentePagamentoPixIA.StatusAuditoriaQr.VALOR_CONFERE) auditoriaAcertos++;
        auditoriaTotal++; if (AssistentePagamentoPixIA.auditarQrCodeContraComanda(qrDinamicoDivergente, 6150, "Bar Central").status == AssistentePagamentoPixIA.StatusAuditoriaQr.DIVERGENCIA_VALOR) auditoriaAcertos++;
        auditoriaTotal++; if (AssistentePagamentoPixIA.auditarQrCodeContraComanda("texto aleatorio invalido", 6150, "Bar Central").status == AssistentePagamentoPixIA.StatusAuditoriaQr.NAO_EH_PIX) auditoriaAcertos++;

        // Normalização de chaves (6 casos)
        auditoriaTotal++; if (AssistentePagamentoPixIA.normalizarEValidarChavePix("12.345.678/0001-99").valida) auditoriaAcertos++;
        auditoriaTotal++; if (AssistentePagamentoPixIA.normalizarEValidarChavePix("(81) 99988-7766").chaveNormalizada.equals("+5581999887766")) auditoriaAcertos++;
        auditoriaTotal++; if (AssistentePagamentoPixIA.normalizarEValidarChavePix("caixa arroba barcentral ponto com ponto br").chaveNormalizada.equals("caixa@barcentral.com.br")) auditoriaAcertos++;
        auditoriaTotal++; if (AssistentePagamentoPixIA.normalizarEValidarChavePix("123e4567-e89b-12d3-a456-426614174000").valida) auditoriaAcertos++;
        auditoriaTotal++; if (!AssistentePagamentoPixIA.normalizarEValidarChavePix("abc").valida) auditoriaAcertos++;
        auditoriaTotal++; if (AssistentePagamentoPixIA.normalizarEValidarChavePix(qrExato).chaveNormalizada.equals("12345678000199")) auditoriaAcertos++;

        // Divisão exata em centavos (4 casos: soma das cotas >= total e erro máximo de arredondamento < pessoas centavos)
        int[][] divs = new int[][]{{10000, 4, 2500}, {10000, 3, 3334}, {8755, 3, 2919}, {5500, 2, 2750}};
        for (int[] d : divs) {
            auditoriaTotal++;
            AssistentePagamentoPixIA.ResultadoDivisao rd = AssistentePagamentoPixIA.calcularDivisaoComanda(d[0], d[1]);
            if (rd.valorPorPessoaCentavos == d[2] && rd.valorPorPessoaCentavos * d[1] >= d[0]) auditoriaAcertos++;
        }

        System.out.printf("  [4A] Auditoria EMV + Chaves + Divisão: %d/%d (%.1f%%)\n",
                auditoriaAcertos, auditoriaTotal, auditoriaAcertos * 100.0 / auditoriaTotal);

        // 4B: Estresse de imagem YUV offline no ZXing Core 3.5.3 (10 condições ambientais x 5 sementes = 50 quadros reais)
        QRCodeWriter writer = new QRCodeWriter();
        BitMatrix matrix = writer.encode(qrExato, BarcodeFormat.QR_CODE, 320, 320);

        String[] nomesCond = new String[]{
                "1_Ideal_Alto_Contraste",
                "2_Bar_Iluminado",
                "3_Bar_Meia_Luz",
                "4_Bar_Escuro_Sem_Lanterna_C40",
                "5_Bar_Muito_Escuro_Sem_Lanterna_C16",
                "6_Bar_Escuro_Com_Lanterna",
                "7_Tela_Maquininha_Com_Reflexo",
                "8_Desfoque_Leve_Mao_Tremendo",
                "9_Ruido_Sensor_ISO_Alto_45",
                "10_Ruido_Sensor_ISO_Extremo_80"
        };
        int repeticoes = 5;
        int totalQuadros = 0;
        int totalDecodificados = 0;
        StringBuilder sbCond = new StringBuilder();

        System.out.println("  [4B] Estresse de Decodificação Offline ZXing Core 3.5.3 (50 quadros YUV 640x480):");
        for (int c = 0; c < nomesCond.length; c++) {
            int ok = 0;
            double somaMs = 0.0;
            for (int r = 0; r < repeticoes; r++) {
                byte[] yuv = gerarQuadroYuvCondicao(matrix, 640, 480, c, new Random(1000L + c * 31L + r));
                long t0 = System.nanoTime();
                String dec = AssistentePagamentoPixIA.decodificarQrDeLuminancia(yuv, 640, 480);
                long t1 = System.nanoTime();
                somaMs += (t1 - t0) / 1_000_000.0;
                totalQuadros++;
                if (qrExato.equals(dec)) {
                    ok++;
                    totalDecodificados++;
                }
            }
            double taxa = ok * 100.0 / repeticoes;
            double mediaMs = somaMs / repeticoes;
            System.out.printf("    - %-36s: %d/%d (%5.1f%%) | tempo médio: %6.2f ms\n", nomesCond[c], ok, repeticoes, taxa, mediaMs);
            sbCond.append(String.format(Locale.US,
                    "      {\"condicao\": \"%s\", \"sucessos\": %d, \"tentativas\": %d, \"taxa_pct\": %.1f, \"tempo_medio_ms\": %.2f}%s\n",
                    nomesCond[c], ok, repeticoes, taxa, mediaMs, (c < nomesCond.length - 1 ? "," : "")));
        }

        return String.format(Locale.US,
                "  \"exp4_pagamento_pix_qr\": {\n" +
                "    \"auditoria_emv_acertos\": %d,\n" +
                "    \"auditoria_emv_total\": %d,\n" +
                "    \"auditoria_emv_pct\": %.2f,\n" +
                "    \"estresse_camera_total_quadros\": %d,\n" +
                "    \"estresse_camera_decodificados\": %d,\n" +
                "    \"estresse_camera_taxa_global_pct\": %.2f,\n" +
                "    \"condicoes\": [\n%s    ]\n" +
                "  }",
                auditoriaAcertos, auditoriaTotal, auditoriaAcertos * 100.0 / auditoriaTotal,
                totalQuadros, totalDecodificados, totalDecodificados * 100.0 / totalQuadros,
                sbCond.toString());
    }

    private static byte[] gerarQuadroYuvCondicao(BitMatrix matrix, int w, int h, int cond, Random rnd) {
        int[][] img = new int[h][w];
        int bg = 245, fg = 10;
        int noiseAmp = 0;
        boolean reflexo = false;
        boolean desfoque = false;

        switch (cond) {
            case 0: bg = 245; fg = 10; break;
            case 1: bg = 210; fg = 35; noiseAmp = 6; break;
            case 2: bg = 150; fg = 45; noiseAmp = 10; break;
            case 3: bg = 65; fg = 25; noiseAmp = 12; break;
            case 4: bg = 38; fg = 22; noiseAmp = 14; break;
            case 5: bg = 225; fg = 20; noiseAmp = 8; break;
            case 6: bg = 215; fg = 28; reflexo = true; noiseAmp = 8; break;
            case 7: bg = 210; fg = 30; desfoque = true; noiseAmp = 8; break;
            case 8: bg = 200; fg = 35; noiseAmp = 45; break;
            case 9: bg = 185; fg = 45; noiseAmp = 80; break;
            default: break;
        }

        int mw = matrix.getWidth();
        int mh = matrix.getHeight();
        int offX = (w - mw) / 2;
        int offY = (h - mh) / 2;

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                boolean preto = false;
                if (x >= offX && x < offX + mw && y >= offY && y < offY + mh) {
                    preto = matrix.get(x - offX, y - offY);
                }
                int val = preto ? fg : bg;
                if (reflexo) {
                    // Faixa de reflexo de luz sobre parte da tela da maquininha
                    double dx = (x - (offX + mw * 0.72));
                    double dy = (y - (offY + mh * 0.30));
                    double dist = Math.sqrt(dx * dx + dy * dy);
                    if (dist < 75.0) {
                        val += (int) ((75.0 - dist) * 2.2);
                    }
                }
                img[y][x] = clampByte(val);
            }
        }

        if (desfoque) {
            int[][] blur = new int[h][w];
            for (int y = 1; y < h - 1; y++) {
                for (int x = 1; x < w - 1; x++) {
                    int s = 0;
                    for (int ky = -1; ky <= 1; ky++) {
                        for (int kx = -1; kx <= 1; kx++) {
                            s += img[y + ky][x + kx];
                        }
                    }
                    blur[y][x] = s / 9;
                }
            }
            img = blur;
        }

        byte[] yuv = new byte[w * h + (w * h) / 2];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int v = img[y][x];
                if (noiseAmp > 0) {
                    v += rnd.nextInt(noiseAmp * 2 + 1) - noiseAmp;
                }
                yuv[y * w + x] = (byte) clampByte(v);
            }
        }
        return yuv;
    }

    private static int clampByte(int v) {
        if (v < 0) return 0;
        if (v > 255) return 255;
        return v;
    }

    private static String montarQrDinamicoValido(String url, String nome, String cidade, double valor) {
        String gui = tlv("00", "br.gov.bcb.pix");
        String urlField = tlv("25", url);
        String mai = tlv("26", gui + urlField);
        String valorStr = String.format(Locale.US, "%.2f", valor);
        String semCrc = tlv("00", "01")
                + tlv("01", "12")
                + mai
                + tlv("52", "0000")
                + tlv("53", "986")
                + tlv("54", valorStr)
                + tlv("58", "BR")
                + tlv("59", nome)
                + tlv("60", cidade)
                + tlv("62", tlv("05", "***"))
                + "6304";
        return semCrc + ComandaPixUtilitarios.calcularCrc16(semCrc);
    }

    private static String tlv(String id, String val) {
        int len = val.getBytes(StandardCharsets.UTF_8).length;
        return id + String.format(Locale.US, "%02d", len) + val;
    }

    private static String escaparJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n");
    }
}
