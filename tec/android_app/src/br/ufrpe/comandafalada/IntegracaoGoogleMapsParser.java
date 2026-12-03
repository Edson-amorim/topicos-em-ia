package br.ufrpe.comandafalada;

import android.net.Uri;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Módulo responsável pelo parsing e extração de dados de estabelecimentos compartilhados
 * via Google Maps (intents ACTION_SEND, ACTION_VIEW, links curtos, geo: URIs e textos).
 */
public final class IntegracaoGoogleMapsParser {

    private static final String[] UFS_VALIDAS = new String[]{
            "AC", "AL", "AP", "AM", "BA", "CE", "DF", "ES", "GO",
            "MA", "MT", "MS", "MG", "PA", "PB", "PR", "PE", "PI",
            "RJ", "RN", "RS", "RO", "RR", "SC", "SP", "SE", "TO"
    };

    private static final Pattern PATTERN_UF_FIM = Pattern.compile("[\\-,/\\s\\(]+([A-Z]{2})[\\)\\s,\\.]*");

    private IntegracaoGoogleMapsParser() {
    }

    public static boolean ehUfValida(String uf) {
        if (uf == null || uf.length() != 2) return false;
        for (int i = 0; i < UFS_VALIDAS.length; i++) {
            if (UFS_VALIDAS[i].equalsIgnoreCase(uf)) {
                return true;
            }
        }
        return false;
    }

    public static String extrairNomeBarDeUriDoMaps(Uri uri) {
        if (uri == null) return "";
        try {
            String q = uri.getQueryParameter("q");
            if (q != null && !q.trim().isEmpty()) {
                return Uri.decode(q).replace("+", " ").trim();
            }
            String query = uri.getQueryParameter("query");
            if (query != null && !query.trim().isEmpty()) {
                return Uri.decode(query).replace("+", " ").trim();
            }
            String path = uri.getPath();
            if (path != null && path.contains("/place/")) {
                int idx = path.indexOf("/place/") + 7;
                String resto = path.substring(idx);
                int barra = resto.indexOf('/');
                if (barra > 0) resto = resto.substring(0, barra);
                String decodificado = Uri.decode(resto).replace("+", " ").trim();
                if (!decodificado.isEmpty()) return decodificado;
            }
            String ssp = uri.getSchemeSpecificPart();
            if (ssp != null && ssp.contains("?q=")) {
                int idx = ssp.indexOf("?q=") + 3;
                String resto = Uri.decode(ssp.substring(idx)).replace("+", " ").trim();
                if (!resto.isEmpty()) return resto;
            }
        } catch (Exception ignored) {
        }
        return "";
    }

    public static MainActivity.DadosBarMaps extrairDadosDetalhadosDoMaps(
            String subject,
            String text,
            Uri uri,
            String cidadePadrao,
            String ufPadrao
    ) {
        String candidatoNome = "";
        String candidatoEndereco = "";

        if (subject != null && !subject.trim().isEmpty()) {
            String s = subject.trim();
            if (!s.startsWith("http://") && !s.startsWith("https://") &&
                    !s.equalsIgnoreCase("Google Maps") &&
                    !s.toLowerCase(Locale.ROOT).contains("local compartilhado") &&
                    !s.toLowerCase(Locale.ROOT).contains("veja este lugar")) {
                candidatoNome = s;
            }
        }

        String textoLimpo = text != null ? text.trim() : "";
        textoLimpo = textoLimpo.replaceAll("https?://\\S+", " ")
                .replaceAll("(?i)veja este lugar no google maps:?", " ")
                .replaceAll("(?i)confira este lugar no google maps:?", " ")
                .replaceAll("(?i)compartilhado via google maps", " ")
                .replaceAll("(?i)veja no maps:?", " ")
                .replaceAll("\\r", " ")
                .trim();

        String conteudoParenteses = "";
        if (candidatoNome.contains("(") && candidatoNome.contains(")")) {
            int pIni = candidatoNome.indexOf('(');
            int pFim = candidatoNome.indexOf(')', pIni);
            if (pFim > pIni) {
                conteudoParenteses = candidatoNome.substring(pIni + 1, pFim).trim();
                candidatoNome = (candidatoNome.substring(0, pIni) + " " + candidatoNome.substring(pFim + 1)).trim();
            }
        }
        if (textoLimpo.contains("(") && textoLimpo.contains(")")) {
            int pIni = textoLimpo.indexOf('(');
            int pFim = textoLimpo.indexOf(')', pIni);
            if (pFim > pIni) {
                if (conteudoParenteses.isEmpty()) {
                    conteudoParenteses = textoLimpo.substring(pIni + 1, pFim).trim();
                }
                textoLimpo = (textoLimpo.substring(0, pIni) + " " + textoLimpo.substring(pFim + 1)).trim();
            }
        }

        if (candidatoNome.isEmpty() && !textoLimpo.isEmpty()) {
            if (textoLimpo.contains("\n")) {
                String[] linhas = textoLimpo.split("\n");
                for (int i = 0; i < linhas.length; i++) {
                    String limpa = linhas[i].trim();
                    if (!limpa.isEmpty()) {
                        if (candidatoNome.isEmpty()) {
                            candidatoNome = limpa;
                        } else {
                            if (!candidatoEndereco.isEmpty()) candidatoEndereco += ", ";
                            candidatoEndereco += limpa;
                        }
                    }
                }
            } else {
                int idxTraco = textoLimpo.indexOf(" - ");
                if (idxTraco > 0) {
                    candidatoNome = textoLimpo.substring(0, idxTraco).trim();
                    candidatoEndereco = textoLimpo.substring(idxTraco + 3).trim();
                } else {
                    int idxVirgula = textoLimpo.indexOf(", ");
                    if (idxVirgula > 2 && idxVirgula < 40) {
                        candidatoNome = textoLimpo.substring(0, idxVirgula).trim();
                        candidatoEndereco = textoLimpo.substring(idxVirgula + 2).trim();
                    } else {
                        candidatoNome = textoLimpo;
                    }
                }
            }
        } else if (!textoLimpo.isEmpty() && candidatoEndereco.isEmpty()) {
            candidatoEndereco = textoLimpo;
        }

        if (candidatoNome.isEmpty() && uri != null) {
            candidatoNome = extrairNomeBarDeUriDoMaps(uri);
        }

        candidatoNome = candidatoNome.replaceAll(",?\\s*\\d{5}\\-?\\d{3}$", "").trim();
        candidatoNome = candidatoNome.replaceAll("^[\\-\\.,/\\s]+|[\\-\\.,/\\s]+$", "").trim();

        String textoGeral = (candidatoNome + " " + candidatoEndereco + " " + conteudoParenteses).toUpperCase(Locale.ROOT);
        String uf = "";
        Matcher mUfFim = PATTERN_UF_FIM.matcher(textoGeral);
        while (mUfFim.find()) {
            String candUf = mUfFim.group(1);
            if (ehUfValida(candUf)) {
                uf = candUf;
            }
        }

        String cidade = "";
        String cidDetectada = EngineIALocalizacao.extrairQualquerCidadeDeComando("estou em " + candidatoEndereco + " " + conteudoParenteses);
        if (cidDetectada == null || cidDetectada.trim().isEmpty()) {
            cidDetectada = EngineIALocalizacao.extrairQualquerCidadeDeComando("estou em " + candidatoNome);
        }
        if (cidDetectada != null && !cidDetectada.trim().isEmpty()) {
            cidade = cidDetectada.trim();
        }

        if (cidade.isEmpty() && cidadePadrao != null && !cidadePadrao.isEmpty() && !cidadePadrao.equals("TODAS")) {
            cidade = cidadePadrao;
        }
        if (uf.isEmpty() && ufPadrao != null && !ufPadrao.isEmpty() && !ufPadrao.equals("TODOS")) {
            uf = ufPadrao;
        }

        if (cidade.isEmpty()) cidade = "Recife";
        if (uf.isEmpty()) uf = "PE";

        boolean ehValido = !candidatoNome.isEmpty() && candidatoNome.length() >= 2 && !candidatoNome.equalsIgnoreCase("null");

        return new MainActivity.DadosBarMaps(candidatoNome, candidatoEndereco, cidade, uf, ehValido);
    }

    public static String detectarCategoriaNoTexto(String norm, String categoriaFiltroAtual) {
        if (norm == null) norm = "";
        if (norm.contains("padaria") || norm.contains("panificadora") || norm.contains("cafe") || norm.contains("cafeteria") || norm.contains("confeitaria")) {
            return "Padarias, Cafeterias e Confeitarias";
        }
        if (norm.contains("pizza") || norm.contains("pizzaria") || norm.contains("hamburguer") || norm.contains("burger") || norm.contains("lanchonete") || norm.contains("pastel") || norm.contains("lanche")) {
            return "Pizzarias, Hamburguerias e Lanchonetes";
        }
        if (norm.contains("churrasc") || norm.contains("espetinho") || norm.contains("parrilla") || norm.contains("peixaria") || norm.contains("frutos do mar") || norm.contains("bododromo")) {
            return "Churrascarias, Espetinhos e Peixarias";
        }
        if (norm.contains("sorvet") || norm.contains("acai") || norm.contains("doceria") || norm.contains("tapioca") || norm.contains("bolo") || norm.contains("gelato")) {
            return "Sorveterias, Açaí, Docerias e Tapiocarias";
        }
        if (norm.contains("mercado") || norm.contains("feira") || norm.contains("quiosque") || norm.contains("bistro") || norm.contains("mirante")) {
            return "Mercados Gastronômicos, Quiosques e Bistrôs Culturais";
        }
        if (norm.contains("bar") || norm.contains("boteco") || norm.contains("chopp") || norm.contains("petisc")) {
            return "Bares, Botecos e Petiscarias";
        }
        if (categoriaFiltroAtual != null && !categoriaFiltroAtual.startsWith("Todas as Categorias")) {
            return categoriaFiltroAtual;
        }
        return "Restaurantes, Bistrôs e Self-Service";
    }
}
