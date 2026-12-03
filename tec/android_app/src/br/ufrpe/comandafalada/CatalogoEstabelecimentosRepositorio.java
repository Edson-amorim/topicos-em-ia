package br.ufrpe.comandafalada;

import br.ufrpe.comandafalada.MainActivity.DadosBarMaps;
import br.ufrpe.comandafalada.MainActivity.Estabelecimento;
import br.ufrpe.comandafalada.MainActivity.EstadoInfo;
import br.ufrpe.comandafalada.MainActivity.ItemCardapio;
import br.ufrpe.comandafalada.MainActivity.PerfilBarEcossistema;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Módulo de repositório e domínio do catálogo de estabelecimentos e cardápios do Comanda Falada:
 * - Carregamento dos estabelecimentos base nacionais;
 * - Geração do ecossistema multi-cidade (28 perfis especializados + assinatura local única);
 * - Cardápios completos regionais e especializados;
 * - Busca inteligente por consulta, filtro por categoria e matching para Google Maps.
 */
public final class CatalogoEstabelecimentosRepositorio {

    private CatalogoEstabelecimentosRepositorio() {
    }

    private static String normalizarTexto(String s) {
        return ComandaPixUtilitarios.normalizarTexto(s);
    }

    public static final String[] REGIOES_BRASIL = new String[]{
            "Todas as Regiões",
            "Nordeste",
            "Sudeste",
            "Sul",
            "Centro-Oeste",
            "Norte"
    };

    public static final String[] TODAS_CIDADES_PERNAMBUCO = new String[]{
            "Recife", "Olinda", "Jaboatão dos Guararapes", "Caruaru", "Petrolina",
            "Paulista", "Cabo de Santo Agostinho", "Camaragibe", "Garanhuns", "Vitória de Santo Antão",
            "Igarassu", "São Lourenço da Mata", "Santa Cruz do Capibaribe", "Abreu e Lima", "Ipojuca",
            "Serra Talhada", "Araripina", "Gravatá", "Carpina", "Goiana",
            "Belo Jardim", "Arcoverde", "Ouricuri", "Escada", "Pesqueira",
            "Surubim", "Palmares", "Moreno", "Bezerros", "Salgueiro",
            "São Bento do Una", "Buíque", "Limoeiro", "Paudalho", "Timbaúba",
            "Brejo da Madre de Deus", "Bom Conselho", "Ribeirão", "Toritama", "Barreiros",
            "Águas Belas", "Lajedo", "Santa Maria da Boa Vista", "Afogados da Ingazeira", "Aliança",
            "Agrestina", "Água Preta", "Afrânio", "Alagoinha", "Altinho",
            "Amaraji", "Angelim", "Araçoiaba", "Barra de Guabiraba", "Belém de Maria",
            "Belém do São Francisco", "Betânia", "Bodocó", "Bom Jardim", "Bonito",
            "Brejão", "Brejinho", "Buenos Aires", "Cabrobó", "Cachoeirinha",
            "Caetés", "Calçado", "Calumbi", "Camocim de São Félix", "Camutanga",
            "Canhotinho", "Capoeiras", "Carnaíba", "Carnaubeira da Penha", "Casinhas",
            "Catende", "Cedro", "Chã de Alegria", "Chã Grande", "Condado",
            "Correntes", "Cortês", "Cumaru", "Cupira", "Custódia",
            "Dormentes", "Exu", "Feira Nova", "Fernando de Noronha", "Ferreiros",
            "Flores", "Floresta", "Frei Miguelinho", "Gameleira", "Glória do Goitá",
            "Granito", "Iati", "Ibimirim", "Ibirajuba", "Iguaracy",
            "Inajá", "Ingazeira", "Ipubi", "Itacuruba", "Itaíba",
            "Itamaracá (Ilha de Itamaracá)", "Itambé", "Itapetim", "Itapissuma", "Itaquitinga",
            "Jaqueira", "Jataúba", "Jatobá", "João Alfredo", "Joaquim Nabuco",
            "Jucati", "Jupi", "Jurema", "Lagoa de Itaenga", "Lagoa do Carro",
            "Lagoa do Ouro", "Lagoa dos Gatos", "Lagoa Grande", "Machados", "Manari",
            "Maraial", "Mirandiba", "Moreilândia", "Nazaré da Mata", "Orobó",
            "Orocó", "Palmeirina", "Panelas", "Paranatama", "Parnamirim",
            "Passira", "Pedra", "Petrolândia", "Poção", "Pombos",
            "Primavera", "Quipapá", "Quixaba", "Riacho das Almas", "Rio Formoso",
            "Sairé", "Salgadinho", "Salgueiro", "Saloá", "Sanharó",
            "Santa Cruz", "Santa Cruz da Baixa Verde", "Santa Filomena", "Santa Maria do Cambucá", "Santa Terezinha",
            "São Benedito do Sul", "São Caitano", "São João", "São Joaquim do Monte", "São José da Coroa Grande",
            "São José do Belmonte", "São José do Egito", "São Vicente Férrer", "Serrita", "Sertânia",
            "Sirinhaém", "Solidão", "Tabira", "Tacaimbó", "Tacaratu",
            "Tamandaré", "Taquaritinga do Norte", "Terezinha", "Terra Nova", "Tracunhaém",
            "Trindade", "Triunfo", "Tupanatinga", "Tuparetama", "Venturosa",
            "Verdejante", "Vertente do Lério", "Vertentes", "Vicência", "Xexéu"
    };

    public static final EstadoInfo[] ESTADOS_BRASIL = new EstadoInfo[]{
            // Nordeste
            new EstadoInfo("Pernambuco", "PE", "Recife", "Nordeste", -8.0617, -34.8711,
                    TODAS_CIDADES_PERNAMBUCO),
            new EstadoInfo("Bahia", "BA", "Salvador", "Nordeste", -12.9714, -38.5086,
                    "Salvador", "Feira de Santana", "Vitória da Conquista", "Camaçari", "Juazeiro", "Itabuna", "Lauro de Freitas", "Ilhéus", "Jequié", "Teixeira de Freitas", "Barreiras", "Alagoinhas", "Porto Seguro", "Simões Filho", "Paulo Afonso", "Eunápolis", "Santo Antônio de Jesus", "Valença", "Candeias", "Guanambi", "Jacobina", "Serrinha", "Senhor do Bonfim", "Dias d'Ávila"),
            new EstadoInfo("Ceará", "CE", "Fortaleza", "Nordeste", -3.7258, -38.4984,
                    "Fortaleza", "Caucaia", "Juazeiro do Norte", "Maracanaú", "Sobral", "Crato", "Itapipoca", "Maranguape", "Iguatu", "Quixadá", "Pacatuba", "Aquiraz", "Quixeramobim", "Canindé", "Russas", "Tianguá", "Crateús", "Aracati", "Cascavel", "Pacajus", "Icó", "Horizonte", "Camocim", "Jericoacoara"),
            new EstadoInfo("Paraíba", "PB", "João Pessoa", "Nordeste", -7.1195, -34.8450,
                    "João Pessoa", "Campina Grande", "Santa Rita", "Patos", "Bayeux", "Sousa", "Cabedelo", "Cajazeiras", "Guarabira", "Sapé", "Mamanguape", "Queimadas", "São Bento", "Monteiro", "Esperança", "Pombal", "Catolé do Rocha", "Conde", "Areia", "Bananeiras"),
            new EstadoInfo("Rio Grande do Norte", "RN", "Natal", "Nordeste", -5.7945, -35.2110,
                    "Natal", "Mossoró", "Parnamirim", "São Gonçalo do Amarante", "Macaíba", "Ceará-Mirim", "Caicó", "Assu", "Currais Novos", "São José de Mipibu", "Santa Cruz", "Nova Cruz", "Apodi", "João Câmara", "Pau dos Ferros", "Tibau do Sul (Pipa)", "Touros"),
            new EstadoInfo("Alagoas", "AL", "Maceió", "Nordeste", -9.6658, -35.7350,
                    "Maceió", "Arapiraca", "Rio Largo", "Palmeira dos Índios", "União dos Palmares", "Penedo", "São Miguel dos Campos", "Campo Alegre", "Delmiro Gouveia", "Coruripe", "Marechal Deodoro", "Santana do Ipanema", "Maragogi", "Piranhas"),
            new EstadoInfo("Sergipe", "SE", "Aracaju", "Nordeste", -10.9472, -37.0731,
                    "Aracaju", "Nossa Senhora do Socorro", "Lagarto", "Itabaiana", "São Cristóvão", "Estância", "Tobias Barreto", "Itabaianinha", "Simão Dias", "Nossa Senhora da Glória", "Propriá", "Canindé de São Francisco"),
            new EstadoInfo("Maranhão", "MA", "São Luís", "Nordeste", -2.5307, -44.3068,
                    "São Luís", "Imperatriz", "São José de Ribamar", "Timon", "Caxias", "Paço do Lumiar", "Codó", "Açailândia", "Bacabal", "Balsas", "Santa Inês", "Barra do Corda", "Pinheiro", "Chapadinha", "Barreirinhas"),
            new EstadoInfo("Piauí", "PI", "Teresina", "Nordeste", -5.0892, -42.8016,
                    "Teresina", "Parnaíba", "Picos", "Piripiri", "Floriano", "Barras", "Campo Maior", "União", "Altos", "Esperantina", "José de Freitas", "Pedro II", "Oeiras", "São Raimundo Nonato", "Luís Correia"),
            // Sudeste
            new EstadoInfo("São Paulo", "SP", "São Paulo", "Sudeste", -23.5558, -46.6896,
                    "São Paulo", "Campinas", "Santos", "Ribeirão Preto", "São José dos Campos", "Sorocaba", "Guarulhos"),
            new EstadoInfo("Rio de Janeiro", "RJ", "Rio de Janeiro", "Sudeste", -22.9711, -43.1825,
                    "Rio de Janeiro", "Niterói", "Búzios", "Petrópolis", "Paraty", "Cabo Frio"),
            new EstadoInfo("Minas Gerais", "MG", "Belo Horizonte", "Sudeste", -19.9386, -43.9352,
                    "Belo Horizonte", "Uberlândia", "Ouro Preto", "Tiradentes", "Juiz de Fora", "Poços de Caldas"),
            new EstadoInfo("Espírito Santo", "ES", "Vitória", "Sudeste", -20.3155, -40.3128,
                    "Vitória", "Vila Velha", "Guarapari", "Serra", "Domingos Martins"),
            // Sul
            new EstadoInfo("Rio Grande do Sul", "RS", "Porto Alegre", "Sul", -30.0392, -51.2214,
                    "Porto Alegre", "Gramado", "Canela", "Caxias do Sul", "Pelotas", "Bento Gonçalves"),
            new EstadoInfo("Paraná", "PR", "Curitiba", "Sul", -25.4284, -49.2733,
                    "Curitiba", "Foz do Iguaçu", "Londrina", "Maringá", "Ponta Grossa"),
            new EstadoInfo("Santa Catarina", "SC", "Florianópolis", "Sul", -27.5954, -48.5480,
                    "Florianópolis", "Balneário Camboriú", "Blumenau", "Joinville", "Itajaí"),
            // Centro-Oeste
            new EstadoInfo("Distrito Federal", "DF", "Brasília", "Centro-Oeste", -15.8195, -47.9022,
                    "Brasília", "Taguatinga", "Águas Claras", "Guará"),
            new EstadoInfo("Goiás", "GO", "Goiânia", "Centro-Oeste", -16.6869, -49.2648,
                    "Goiânia", "Caldas Novas", "Pirenópolis", "Anápolis", "Rio Verde"),
            new EstadoInfo("Mato Grosso", "MT", "Cuiabá", "Centro-Oeste", -15.6014, -56.0979,
                    "Cuiabá", "Chapada dos Guimarães", "Rondonópolis", "Sinop"),
            new EstadoInfo("Mato Grosso do Sul", "MS", "Campo Grande", "Centro-Oeste", -20.4697, -54.6201,
                    "Campo Grande", "Bonito", "Dourados", "Corumbá"),
            // Norte
            new EstadoInfo("Pará", "PA", "Belém", "Norte", -1.4485, -48.5002,
                    "Belém", "Santarém", "Alter do Chão", "Ananindeua", "Marabá"),
            new EstadoInfo("Amazonas", "AM", "Manaus", "Norte", -3.1190, -60.0217,
                    "Manaus", "Parintins", "Itacoatiara", "Manacapuru"),
            new EstadoInfo("Tocantins", "TO", "Palmas", "Norte", -10.1840, -48.3336,
                    "Palmas", "Araguaína", "Gurupi"),
            new EstadoInfo("Rondônia", "RO", "Porto Velho", "Norte", -8.7619, -63.9039,
                    "Porto Velho", "Ji-Paraná", "Ariquemes"),
            new EstadoInfo("Acre", "AC", "Rio Branco", "Norte", -9.9754, -67.8249,
                    "Rio Branco", "Cruzeiro do Sul"),
            new EstadoInfo("Amapá", "AP", "Macapá", "Norte", 0.0349, -51.0694,
                    "Macapá", "Santana"),
            new EstadoInfo("Roraima", "RR", "Boa Vista", "Norte", 2.8235, -60.6758,
                    "Boa Vista", "Rorainópolis")
    };

    public static EstadoInfo buscarEstadoPorUf(String uf) {
        for (int i = 0; i < ESTADOS_BRASIL.length; i++) {
            if (ESTADOS_BRASIL[i].uf.equalsIgnoreCase(uf)) {
                return ESTADOS_BRASIL[i];
            }
        }
        return null;
    }

    public static EstadoInfo encontrarEstadoPorCidade(String nomeCidade) {
        if (nomeCidade == null || nomeCidade.trim().isEmpty()) return null;
        String normCid = normalizarTexto(nomeCidade);
        for (int i = 0; i < ESTADOS_BRASIL.length; i++) {
            EstadoInfo st = ESTADOS_BRASIL[i];
            for (int c = 0; c < st.cidadesPrincipais.length; c++) {
                if (normalizarTexto(st.cidadesPrincipais[c]).equals(normCid)) {
                    return st;
                }
            }
        }
        return null;
    }

    public static String detectarCidadeNoTexto(String textoNorm, EstadoInfo stPreferido) {
        if (textoNorm == null || textoNorm.trim().isEmpty()) return null;
        String t = " " + normalizarTexto(textoNorm) + " ";

        // 1. Mapeamento fonético e ortográfico de cidades frequentes (especialmente Pernambuco / RMR)
        if (t.contains(" camaragibi ") || t.contains(" camaragibe ") || t.contains(" aldeia ")) {
            return "Camaragibe";
        }
        if (t.contains(" sao lorensso ") || t.contains(" lorensso ") || t.contains(" loreco ") ||
            t.contains(" sao lourenco ") || t.contains(" lourenco ") || t.contains(" lourenco da mata ") ||
            t.contains(" lorensso da mata ") || t.contains(" arena pernambuco ")) {
            return "São Lourenço da Mata";
        }
        if (t.contains(" igarassu ") || t.contains(" igaracu ") || t.contains(" igarasso ") || t.contains(" sitio dos marcos ")) {
            return "Igarassu";
        }
        if (t.contains(" jaboatao ") || t.contains(" guararapes ") || t.contains(" jaboatao dos guararapes ") || t.contains(" piedade ")) {
            return "Jaboatão dos Guararapes";
        }
        if (t.contains(" olinda ") || t.contains(" alto da se ") || t.contains(" sitio historico ")) {
            return "Olinda";
        }
        if (t.contains(" paulista ") || t.contains(" janga ") || t.contains(" maria farinha ")) {
            return "Paulista";
        }
        if (t.contains(" cabo ") || t.contains(" santo agostinho ") || t.contains(" cabo de santo agostinho ") || t.contains(" gaibu ")) {
            return "Cabo de Santo Agostinho";
        }
        if (t.contains(" abreu e lima ") || t.contains(" abreu ")) {
            return "Abreu e Lima";
        }
        if (t.contains(" ipojuca ") || t.contains(" porto de galinhas ")) {
            return "Ipojuca";
        }
        if (t.contains(" caruaru ") || t.contains(" alto do moura ")) {
            return "Caruaru";
        }
        if (t.contains(" petrolina ")) {
            return "Petrolina";
        }
        if (t.contains(" garanhuns ")) {
            return "Garanhuns";
        }
        if (t.contains(" vitoria de santo antao ") || t.contains(" vitoria ")) {
            return "Vitória de Santo Antão";
        }
        if (t.contains(" campina grande ") || t.contains(" campina ")) {
            return "Campina Grande";
        }
        if (t.contains(" joao pessoa ")) {
            return "João Pessoa";
        }
        if (t.contains(" recife ") || t.contains(" recife antigo ") || t.contains(" boa viagem ") || t.contains(" marco zero ")) {
            return "Recife";
        }

        // 2. Busca pelas cidades cadastradas no estado preferido
        if (stPreferido != null) {
            for (int c = 0; c < stPreferido.cidadesPrincipais.length; c++) {
                String cid = stPreferido.cidadesPrincipais[c];
                if (t.contains(" " + normalizarTexto(cid) + " ") || textoNorm.contains(normalizarTexto(cid))) {
                    return cid;
                }
            }
        }

        // 3. Busca pelas cidades de todos os estados do Brasil
        for (int i = 0; i < ESTADOS_BRASIL.length; i++) {
            EstadoInfo st = ESTADOS_BRASIL[i];
            for (int c = 0; c < st.cidadesPrincipais.length; c++) {
                String cid = st.cidadesPrincipais[c];
                if (t.contains(" " + normalizarTexto(cid) + " ") || textoNorm.contains(normalizarTexto(cid))) {
                    return cid;
                }
            }
        }

        return null;
    }

    public static EstadoInfo detectarEstadoNoTexto(String textoNorm) {
        for (int i = 0; i < ESTADOS_BRASIL.length; i++) {
            EstadoInfo st = ESTADOS_BRASIL[i];
            for (int c = 0; c < st.cidadesPrincipais.length; c++) {
                if (textoNorm.contains(normalizarTexto(st.cidadesPrincipais[c]))) {
                    return st;
                }
            }
            String nomeSt = normalizarTexto(st.nome);
            String ufSt = st.uf.toLowerCase(Locale.US);
            if (textoNorm.contains(nomeSt) ||
                    textoNorm.contains(" " + ufSt + " ") || textoNorm.endsWith(" " + ufSt) ||
                    textoNorm.contains("-" + ufSt) || textoNorm.contains("(" + ufSt + ")")) {
                return st;
            }
        }
        return null;
    }
    public static Estabelecimento resolverEstabelecimentoAposFiltroCidade(
            Estabelecimento atual,
            List<Estabelecimento> listaFiltradaCidade
    ) {
        if (listaFiltradaCidade == null || listaFiltradaCidade.isEmpty()) {
            return atual;
        }
        if (atual != null) {
            for (int i = 0; i < listaFiltradaCidade.size(); i++) {
                Estabelecimento cand = listaFiltradaCidade.get(i);
                if (cand == atual || (cand.id != null && cand.id.equals(atual.id))) {
                    return cand;
                }
            }
        }
        return listaFiltradaCidade.get(0);
    }

    public static Estabelecimento buscarEstabelecimentoParaMaps(List<Estabelecimento> catalogo, DadosBarMaps dados) {
        if (catalogo == null || dados == null || dados.nomeBar == null || dados.nomeBar.trim().isEmpty()) {
            return null;
        }
        String normBusca = normalizarTexto(dados.nomeBar);
        String normCidadeAlvo = dados.cidade != null ? normalizarTexto(dados.cidade) : "";
        boolean exigirCidade = !normCidadeAlvo.isEmpty();

        Estabelecimento matchParcial = null;
        for (int i = 0; i < catalogo.size(); i++) {
            Estabelecimento est = catalogo.get(i);
            if (exigirCidade && !normalizarTexto(est.cidade).equals(normCidadeAlvo)) {
                continue;
            }
            String normEst = normalizarTexto(est.nome);
            if (normEst.equals(normBusca)) {
                return est;
            }
            if (normEst.contains(normBusca) || normBusca.contains(normEst)) {
                if (matchParcial == null) {
                    matchParcial = est;
                }
            }
        }
        return matchParcial;
    }

    public static Estabelecimento buscarMelhorEstabelecimentoPorConsulta(
            List<Estabelecimento> catalogo,
            String consultaOriginal,
            String cidadePreferida,
            String ufPreferida
    ) {
        if (catalogo == null || consultaOriginal == null) return null;
        String norm = normalizarTexto(consultaOriginal);
        if (norm.isEmpty()) return null;

        String cidadeNaConsulta = EngineIALocalizacao.detectarCidadeNoComando(consultaOriginal);
        String normCidadeAlvo = "";
        if (cidadeNaConsulta != null && !cidadeNaConsulta.trim().isEmpty()) {
            normCidadeAlvo = normalizarTexto(cidadeNaConsulta);
        } else if (cidadePreferida != null && !cidadePreferida.trim().isEmpty() && !cidadePreferida.equalsIgnoreCase("TODAS")) {
            normCidadeAlvo = normalizarTexto(cidadePreferida);
        }

        // 1. Primeiro procura na cidade prioritária (com preferência para match exato no nome)
        if (!normCidadeAlvo.isEmpty()) {
            Estabelecimento melhorNaCidade = null;
            for (int i = 0; i < catalogo.size(); i++) {
                Estabelecimento est = catalogo.get(i);
                if (!normalizarTexto(est.cidade).equals(normCidadeAlvo)) {
                    continue;
                }
                if (ufPreferida != null && !ufPreferida.isEmpty() && !ufPreferida.equalsIgnoreCase("TODOS")
                        && !est.uf.equalsIgnoreCase(ufPreferida)) {
                    continue;
                }
                String normNome = normalizarTexto(est.nome);
                if (normNome.equals(norm)) {
                    return est;
                }
                String tudoEst = normalizarTexto(est.nome + " " + est.tipo + " " + est.cidade + " " + est.bairro + " " + est.estado + " " + est.uf);
                if (tudoEst.contains(norm) || norm.contains(normNome)) {
                    if (melhorNaCidade == null) {
                        melhorNaCidade = est;
                    }
                }
            }
            if (melhorNaCidade != null) {
                return melhorNaCidade;
            }
            // Se a consulta explicitamente mencionou outra cidade, não retorna bar de cidade divergente
            if (cidadeNaConsulta != null && !cidadeNaConsulta.trim().isEmpty()) {
                return null;
            }
        }

        // 2. Fallback no catálogo geral quando não encontrado na cidade preferida
        for (int i = 0; i < catalogo.size(); i++) {
            Estabelecimento est = catalogo.get(i);
            String tudoEst = normalizarTexto(est.nome + " " + est.tipo + " " + est.cidade + " " + est.bairro + " " + est.estado + " " + est.uf);
            if (tudoEst.contains(norm) || norm.contains(normalizarTexto(est.nome))) {
                return est;
            }
        }
        return null;
    }

    public static boolean pertenceACategoria(Estabelecimento est, String categoriaFiltro) {
        if (est == null) return false;
        if (categoriaFiltro == null || categoriaFiltro.startsWith("Todas as Categorias")) return true;
        String t = normalizarTexto(est.tipo + " " + est.nome);
        String c = normalizarTexto(categoriaFiltro);
        if (c.contains("restaurantes")) {
            return t.contains("restaurante") || t.contains("gastronomia") || t.contains("culinaria") || t.contains("regional") || t.contains("cozinha") || t.contains("self") || t.contains("bistro");
        }
        if (c.contains("bares")) {
            return t.contains("bar") || t.contains("boteco") || t.contains("botequim") || t.contains("petisc") || t.contains("chopp") || t.contains("chope") || t.contains("cervejaria");
        }
        if (c.contains("padarias")) {
            return t.contains("padaria") || t.contains("cafe") || t.contains("cafeteria") || t.contains("confeitaria") || t.contains("panificadora") || t.contains("colonial");
        }
        if (c.contains("pizzarias")) {
            return t.contains("pizza") || t.contains("hamburguer") || t.contains("burger") || t.contains("burguer") || t.contains("lanchonete") || t.contains("lanche") || t.contains("sanduiche") || t.contains("pastel");
        }
        if (c.contains("churrascarias")) {
            return t.contains("churrasc") || t.contains("churrasco") || t.contains("parrilla") || t.contains("carne") || t.contains("espet") || t.contains("brasa") || t.contains("assado") || t.contains("peix") || t.contains("frutos do mar");
        }
        if (c.contains("sorveterias")) {
            return t.contains("sorvet") || t.contains("gelato") || t.contains("acai") || t.contains("doce") || t.contains("doceria") || t.contains("tapioca");
        }
        if (c.contains("mercados")) {
            return t.contains("mercado") || t.contains("quiosque") || t.contains("bistro") || t.contains("gastronomico") || t.contains("bodega") || t.contains("mirante") || t.contains("deck") || t.contains("choperia");
        }
        return true;
    }

    public static void popularEcossistemaCompletoNaLista(
            EstadoInfo st,
            String cidade,
            List<Estabelecimento> catalogo,
            ComandaBancoDadosHelper banco
    ) {
        if (st == null || cidade == null || cidade.trim().isEmpty() || catalogo == null) return;

        // 1. Contar quantos estabelecimentos já existem para essa cidade e UF
        int existentes = 0;
        String normCidade = normalizarTexto(cidade);
        for (int i = 0; i < catalogo.size(); i++) {
            Estabelecimento e = catalogo.get(i);
            if (e.uf.equalsIgnoreCase(st.uf) && normalizarTexto(e.cidade).equals(normCidade)) {
                existentes++;
            }
        }

        // Se a cidade já possui 24 ou mais estabelecimentos, ecossistema está completo e abundante
        if (existentes >= 24) {
            return;
        }

        // Centróide geoespacial da cidade para integração contínua com o Google Maps
        EngineIALocalizacao.CidadeCentroid centroid = EngineIALocalizacao.buscarCentroidCidade(cidade, st.uf);
        double latBase = centroid != null ? centroid.latitude : st.lat;
        double lonBase = centroid != null ? centroid.longitude : st.lon;

        PerfilBarEcossistema[] perfis = new PerfilBarEcossistema[]{
                // Bares, Botecos e Petiscarias
                new PerfilBarEcossistema("Boteco & Petiscaria Tradição", "Bares, Botecos e Petiscarias", "Centro Histórico", 58, "Baixo (Confortável)", 0.0021, 0.0018),
                new PerfilBarEcossistema("Bar & Cervejaria Som Ao Vivo", "Bares, Botecos e Petiscarias", "Vila Boêmia", 78, "Animado (Com Som)", 0.0045, -0.0031),
                new PerfilBarEcossistema("Bodega Tradicional & Petiscos", "Bares, Botecos e Petiscarias", "Rua do Comércio", 63, "Baixo (Confortável)", 0.0025, -0.0048),
                new PerfilBarEcossistema("Botequim da Esquina & Choperia", "Bares, Botecos e Petiscarias", "Bairro Boêmio", 65, "Baixo (Confortável)", -0.0041, 0.0037),

                // Restaurantes, Bistrôs e Self-Service
                new PerfilBarEcossistema("Restaurante Sabor da Terra Regional", "Restaurantes, Bistrôs e Self-Service", "Polo Gastronômico", 52, "Silencioso", -0.0032, 0.0025),
                new PerfilBarEcossistema("Bistrô das Artes & Cozinha Gourmet", "Restaurantes, Bistrôs e Self-Service", "Jardim das Artes", 46, "Silencioso", 0.0028, -0.0063),
                new PerfilBarEcossistema("Restaurante Self-Service & Grelhados", "Restaurantes, Bistrôs e Self-Service", "Centro Empresarial", 55, "Baixo (Confortável)", -0.0011, 0.0029),
                new PerfilBarEcossistema("Cantina & Cozinha Afetiva da Fazenda", "Restaurantes, Bistrôs e Self-Service", "Vila Verde", 48, "Silencioso", 0.0055, -0.0051),

                // Pizzarias, Hamburguerias e Lanchonetes
                new PerfilBarEcossistema("Forneria & Pizzaria Artesanal", "Pizzarias, Hamburguerias e Lanchonetes", "Avenida Principal", 54, "Baixo (Confortável)", -0.0028, -0.0042),
                new PerfilBarEcossistema("Burguer na Brasa & Lanches", "Pizzarias, Hamburguerias e Lanchonetes", "Bairro Novo", 60, "Baixo (Confortável)", 0.0051, 0.0034),
                new PerfilBarEcossistema("Pizzaria Napolitana Forno a Lenha", "Pizzarias, Hamburguerias e Lanchonetes", "Alameda dos Bosques", 56, "Baixo (Confortável)", -0.0019, -0.0061),
                new PerfilBarEcossistema("Pastelaria & Lanchonete Central", "Pizzarias, Hamburguerias e Lanchonetes", "Calçadão dos Estudantes", 62, "Baixo (Confortável)", 0.0062, -0.0018),

                // Churrascarias, Espetinhos e Peixarias
                new PerfilBarEcossistema("Churrascaria Fogo Nobre & Espetos", "Churrascarias, Espetinhos e Peixarias", "Trevo Central", 62, "Baixo (Confortável)", -0.0063, 0.0015),
                new PerfilBarEcossistema("Peixaria & Frutos das Águas", "Churrascarias, Espetinhos e Peixarias", "Beira Rio / Orla", 55, "Baixo (Confortável)", 0.0016, -0.0052),
                new PerfilBarEcossistema("Espetinho do Chefe & Petiscos na Brasa", "Churrascarias, Espetinhos e Peixarias", "Esquina Universitária", 68, "Animado (Com Som)", -0.0035, -0.0039),
                new PerfilBarEcossistema("Costelaria & Parrilla Fogo de Chão", "Churrascarias, Espetinhos e Peixarias", "Rodovia Gastronômica", 61, "Baixo (Confortável)", 0.0071, 0.0045),

                // Padarias, Cafeterias e Confeitarias
                new PerfilBarEcossistema("Panificadora Imperial & Café Colonial", "Padarias, Cafeterias e Confeitarias", "Praça Central", 48, "Silencioso", 0.0008, 0.0005),
                new PerfilBarEcossistema("Padaria Pão Dourado & Empório", "Padarias, Cafeterias e Confeitarias", "Bairro Comercial", 50, "Silencioso", -0.0038, -0.0015),
                new PerfilBarEcossistema("Cafeteria Gourmet & Doces da Vila", "Padarias, Cafeterias e Confeitarias", "Galeria Central", 47, "Silencioso", 0.0012, 0.0041),
                new PerfilBarEcossistema("Confeitaria & Casa de Bolos Finos", "Padarias, Cafeterias e Confeitarias", "Avenida dos Ipês", 49, "Silencioso", -0.0045, 0.0033),

                // Sorveterias, Açaí, Docerias e Tapiocarias
                new PerfilBarEcossistema("Tapiocaria Raízes & Açaí Gelado", "Sorveterias, Açaí, Docerias e Tapiocarias", "Calçadão dos Sabores", 50, "Silencioso", -0.0015, 0.0038),
                new PerfilBarEcossistema("Açaí Tropical & Frutas da Estação", "Sorveterias, Açaí, Docerias e Tapiocarias", "Perto da Praça", 53, "Baixo (Confortável)", 0.0031, -0.0022),
                new PerfilBarEcossistema("Gelateria & Sorveteria Artesanal Italiana", "Sorveterias, Açaí, Docerias e Tapiocarias", "Polo Gastronômico", 49, "Silencioso", -0.0021, 0.0055),
                new PerfilBarEcossistema("Casa da Tapioca & Delícias do Sertão", "Sorveterias, Açaí, Docerias e Tapiocarias", "Vila Histórica", 52, "Silencioso", 0.0048, 0.0019),

                // Mercados Gastronômicos, Quiosques e Bistrôs Culturais
                new PerfilBarEcossistema("Mercado Gastronômico Municipal", "Mercados Gastronômicos, Quiosques e Bistrôs Culturais", "Centro de Artesanato", 74, "Animado (Com Som)", 0.0036, 0.0062),
                new PerfilBarEcossistema("Mirante Bar & Deck Choperia", "Mercados Gastronômicos, Quiosques e Bistrôs Culturais", "Alto da Colina / Mirante", 64, "Baixo (Confortável)", -0.0054, -0.0027),
                new PerfilBarEcossistema("Quiosque Cultural & Sabores da Praça", "Mercados Gastronômicos, Quiosques e Bistrôs Culturais", "Parque Municipal", 58, "Baixo (Confortável)", 0.0019, 0.0065),
                new PerfilBarEcossistema("Vila Gourmet & Espaço Gastronômico", "Mercados Gastronômicos, Quiosques e Bistrôs Culturais", "Vila Nova", 67, "Animado (Com Som)", -0.0062, -0.0048)
        };

        List<Estabelecimento> recemCriados = new ArrayList<Estabelecimento>();
        for (int k = 0; k < perfis.length; k++) {
            PerfilBarEcossistema p = perfis[k];
            String nomeCompleto = p.nomeSufixo + " de " + cidade;
            boolean jaExiste = false;
            String normNome = normalizarTexto(nomeCompleto);
            for (int i = 0; i < catalogo.size(); i++) {
                Estabelecimento e = catalogo.get(i);
                if (e.uf.equalsIgnoreCase(st.uf) && normalizarTexto(e.cidade).equals(normCidade)) {
                    if (normalizarTexto(e.nome).equals(normNome)) {
                        jaExiste = true;
                        break;
                    }
                }
            }
            if (jaExiste) continue;

            String idBar = "bar_eco_" + Math.abs((cidade + "_" + st.uf + "_" + k).hashCode());
            double latBar = latBase + p.dLat;
            double lonBar = lonBase + p.dLon;

            Estabelecimento novo = criarEstabelecimentoPorCategoriaEGeo(
                    idBar,
                    nomeCompleto,
                    p.categoria,
                    st,
                    cidade,
                    p.bairro,
                    latBar,
                    lonBar,
                    p.decibeis,
                    p.nivelRuido
            );

            catalogo.add(novo);
            recemCriados.add(novo);
        }

        // Salva todos os estabelecimentos criados em UMA única transação SQLite (evita ANR na Main Thread)
        if (banco != null && !recemCriados.isEmpty()) {
            try {
                banco.sincronizarCatalogoNoBanco(recemCriados);
            } catch (Exception ignored) {
            }
        }
    }

    public static Estabelecimento criarEstabelecimentoPorCategoriaEGeo(
            String idPrefix,
            String nomeLocal,
            String categoria,
            EstadoInfo st,
            String cidade,
            String bairro,
            double latitude,
            double longitude,
            int decibeis,
            String nivelRuido
    ) {
        String chavePix = "pix@" + normalizarTexto(nomeLocal).replaceAll("[^a-z0-9]", "") + ".com.br";
        String cNorm = normalizarTexto(categoria);
        String nLocal = normalizarTexto(nomeLocal);
        Estabelecimento novo = new Estabelecimento(
                idPrefix,
                nomeLocal,
                categoria,
                st.regiao,
                st.nome,
                st.uf,
                cidade,
                bairro,
                chavePix,
                latitude,
                longitude,
                decibeis,
                nivelRuido,
                "Ambiente acolhedor e tranquilo para comer, conversar e visitar",
                "Entrada acessível com rampa, integrado ao Google Maps, cardápio lido pelo TalkBack e pagamento Pix"
        );

        if (aplicarCardapioEspecializadoPorPerfil(novo, idPrefix, nLocal)) {
            aplicarAssinaturaLocalNoCardapio(novo);
            completarCardapioDoEstabelecimento(novo);
            return novo;
        }

        if (cNorm.contains("padarias")) {
            novo.cardapio.add(new ItemCardapio(idPrefix + "_1", "Café Expresso ou Café com Leite Grande", "Cafeteria", 850, "cafe", "expresso", "leite"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_2", "Cuscuz Recheado com Queijo Coalho e Carne de Sol", "Prato Regional", 2200, "cuscuz", "queijo", "carne"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_3", "Pão na Chapa / Tapioca Quentinha na Manteiga", "Padaria", 1100, "pao", "tapioca", "manteiga"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_4", "Fatia de Bolo de Rolo ou Torta Confeitada", "Confeitaria", 1500, "bolo", "torta", "doce"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_5", "Suco Natural de Laranja ou Acerola", "Bebida", 1000, "suco", "laranja", "acerola"));
            aplicarAssinaturaLocalNoCardapio(novo);
            completarCardapioDoEstabelecimento(novo);
            return novo;
        }
        if (cNorm.contains("pizzarias")) {
            novo.cardapio.add(new ItemCardapio(idPrefix + "_1", "Pizza Grande Artesanal (Calabresa / Marguerita / Frango)", "Pizzaria", 5200, "pizza", "calabresa", "frango"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_2", "Hambúrguer Artesanal na Brasa com Queijo e Fritas", "Hamburgueria", 3200, "hamburguer", "burger", "fritas"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_3", "Sanduíche Bauru / Pastel Especial Recheado", "Lanchonete", 2100, "sanduiche", "pastel", "lanche"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_4", "Suco Natural ou Refrigerante Gelado", "Bebida", 950, "suco", "refrigerante", "coca"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_5", "Petit Gateau ou Brownie com Sorvete", "Sobremesa", 1800, "brownie", "sorvete", "sobremesa"));
            aplicarAssinaturaLocalNoCardapio(novo);
            completarCardapioDoEstabelecimento(novo);
            return novo;
        }
        if (cNorm.contains("churrascarias")) {
            novo.cardapio.add(new ItemCardapio(idPrefix + "_1", "Picanha ou Carne de Sol na Brasa Completa", "Churrasco", 5900, "picanha", "carne", "churrasco"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_2", "Peixe Inteiro Grelhado / Camarão ao Alho e Óleo", "Peixaria", 5400, "peixe", "camarao"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_3", "Espetinho Completo com Baião de Dois e Macaxeira", "Espetinho", 2600, "espetinho", "baiao", "macaxeira"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_4", "Suco Natural da Fruta Jarra / Copo", "Bebida", 1100, "suco", "jarra"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_5", "Pudim de Leite ou Cartola Tradicional", "Sobremesa", 1600, "pudim", "cartola", "sobremesa"));
            aplicarAssinaturaLocalNoCardapio(novo);
            completarCardapioDoEstabelecimento(novo);
            return novo;
        }
        if (cNorm.contains("sorveterias")) {
            novo.cardapio.add(new ItemCardapio(idPrefix + "_1", "Tigela de Açaí Completo com Frutas e Granola (500ml)", "Açaí", 2200, "acai", "tigela", "frutas"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_2", "Taça de Sorvete Artesanal Regional (2 bolas)", "Sorveteria", 1600, "sorvete", "taca", "gelato"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_3", "Tapioca Recheada (Coco com Queijo ou Carne de Sol)", "Tapiocaria", 1800, "tapioca", "coco", "queijo"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_4", "Doces Regionais / Bolo de Rolo com Sorvete", "Doceria", 1700, "doce", "bolo de rolo"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_5", "Água de Coco ou Água Mineral Gelada", "Bebida", 700, "agua", "coco"));
            aplicarAssinaturaLocalNoCardapio(novo);
            completarCardapioDoEstabelecimento(novo);
            return novo;
        }
        if (cNorm.contains("mercados")) {
            novo.cardapio.add(new ItemCardapio(idPrefix + "_1", "Prato Típico Regional (Carne de Sol, Baião e Macaxeira)", "Almoço Regional", 3800, "prato", "almoco", "regional", "carne"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_2", "Tapioca Recheada de Queijo Coalho com Carne de Sol", "Tapiocaria", 1800, "tapioca", "queijo", "carne"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_3", "Pastel Especial Quentinho com Caldo de Cana / Suco", "Lanche Tradicional", 1600, "pastel", "caldo", "suco"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_4", "Café Especial com Bolo de Rolo Pernambucano", "Cafeteria", 1500, "cafe", "bolo"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_5", "Água de Coco Gelada ou Suco Natural da Fruta", "Bebida", 800, "agua", "coco", "suco"));
            aplicarAssinaturaLocalNoCardapio(novo);
            completarCardapioDoEstabelecimento(novo);
            return novo;
        }

        return criarEstabelecimentoComCardapioRegionalEGeo(idPrefix, nomeLocal, st, cidade, bairro, latitude, longitude, decibeis, nivelRuido);
    }

    /**
     * Garante que o primeiro prato (especialidade da casa) carregue a identidade própria
     * do estabelecimento e de sua cidade, evitando cardápios clonados tanto entre locais
     * dinâmicos/importados do Maps na mesma cidade quanto ao trocar entre cidades diferentes.
     */
    private static void aplicarAssinaturaLocalNoCardapio(Estabelecimento est) {
        if (est == null || est.cardapio == null || est.cardapio.isEmpty()) return;
        ItemCardapio primeiro = est.cardapio.get(0);
        if (primeiro == null || primeiro.nome == null) return;

        String nomeBaseLocal = est.nome != null ? est.nome.trim() : "";
        String sufixoCidade = est.cidade != null ? (" de " + est.cidade.trim()) : "";
        String identidade;
        if (!sufixoCidade.trim().isEmpty() && nomeBaseLocal.toLowerCase(Locale.ROOT).endsWith(sufixoCidade.toLowerCase(Locale.ROOT))) {
            // Estabelecimento do ecossistema da cidade: destaca a cidade no prato assinatura
            identidade = "Especialidade de " + est.cidade.trim();
        } else if (!nomeBaseLocal.isEmpty()) {
            // Estabelecimento dinâmico / importado do Maps: destaca o nome próprio do estabelecimento
            identidade = "Especialidade " + nomeBaseLocal;
        } else {
            return;
        }

        if (!primeiro.nome.contains(identidade)) {
            int variacaoCentavos = (Math.abs((nomeBaseLocal + "_" + est.cidade).hashCode()) % 5) * 100;
            ItemCardapio personalizado = new ItemCardapio(
                    primeiro.id,
                    primeiro.nome + " (" + identidade + ")",
                    primeiro.categoria,
                    primeiro.precoCentavos + variacaoCentavos,
                    primeiro.palavrasChave
            );
            est.cardapio.set(0, personalizado);
        }
    }

    /**
     * Atribui especialidades exclusivas no topo do cardápio conforme o perfil específico do estabelecimento,
     * garantindo que nenhum par de estabelecimentos na mesma cidade exiba um cardápio clonado/idêntico.
     */
    private static boolean aplicarCardapioEspecializadoPorPerfil(Estabelecimento novo, String idPrefix, String nLocal) {
        // --- BARES, BOTECOS E PETISCARIAS ---
        if (nLocal.contains("boteco") && nLocal.contains("tradicao")) {
            novo.cardapio.add(new ItemCardapio(idPrefix + "_1", "Torresmo Pururuca Tradicional com Limão", "Petisco da Casa", 2600, "torresmo", "pururuca", "petisco"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_2", "Bolinho de Macaxeira com Carne Seca (8 unid)", "Entrada", 2800, "bolinho", "macaxeira", "carne seca"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_3", "Caldinho de Feijão Preto com Bacon Crocante", "Entrada", 1350, "caldinho", "feijao", "bacon"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_4", "Chope Pilsen da Torneira 350ml", "Bebida", 1050, "chope", "chopp", "cerveja"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_5", "Suco Natural de Cajá Gelado", "Bebida", 950, "suco", "caja"));
            return true;
        }
        if (nLocal.contains("cervejaria") && nLocal.contains("som ao vivo")) {
            novo.cardapio.add(new ItemCardapio(idPrefix + "_1", "Tábua de Linguiça Artesanal na Brasa com Farofa", "Petisco da Casa", 4200, "tabua", "linguica", "brasa"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_2", "Cerveja IPA Artesanal Gelada 500ml", "Cervejaria", 1900, "ipa", "cerveja", "artesanal"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_3", "Isca de Tilápia Crocante com Molho Tártaro", "Petisco", 3800, "isca", "tilapia", "peixe"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_4", "Batata Rústica com Alecrim e Páprica", "Entrada", 2400, "batata", "rustica"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_5", "Caipirinha de Limão Siciliano", "Drinks", 1950, "caipirinha", "limao", "drink"));
            return true;
        }
        if (nLocal.contains("bodega tradicional")) {
            novo.cardapio.add(new ItemCardapio(idPrefix + "_1", "Sarapatel Regional na Cumbuca com Farinha", "Especialidade da Bodega", 2900, "sarapatel", "regional", "cumbuca"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_2", "Charque Acebolada com Macaxeira e Farofa D'água", "Prato Principal", 4700, "charque", "acebolada", "macaxeira"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_3", "Queijo Coalho na Brasa com Mel de Engenho", "Petisco", 2150, "queijo", "coalho", "mel"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_4", "Cerveja 600ml Trincando no Balde", "Bebida", 1300, "cerveja", "600ml"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_5", "Cajuína Nordestina Gelada", "Bebida", 850, "cajuina", "suco"));
            return true;
        }
        if (nLocal.contains("botequim da esquina")) {
            novo.cardapio.add(new ItemCardapio(idPrefix + "_1", "Frango à Passarinho Crocante ao Alho e Óleo", "Petisco do Botequim", 3500, "frango", "passarinho", "alho"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_2", "Pastelzinho de Camarão do Botequim (8 unid)", "Entrada", 3100, "pastel", "pastelzinho", "camarao"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_3", "Caldinho de Sururu Temperado no Coco", "Entrada", 1600, "caldinho", "sururu"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_4", "Chope Claro ou Escuro na Caneca Zero Grau", "Choperia", 1150, "chope", "escuro", "caneca"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_5", "Gin Tônica Cítrica com Alecrim", "Drinks", 2400, "gin", "tonica", "drink"));
            return true;
        }

        // --- RESTAURANTES, BISTRÔS E SELF-SERVICE ---
        if (nLocal.contains("sabor da terra")) {
            novo.cardapio.add(new ItemCardapio(idPrefix + "_1", "Carne de Sol na Nata com Macaxeira Cozida", "Prato Principal", 4800, "carne de sol", "nata", "macaxeira"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_2", "Arrumadinho de Charque com Feijão Verde", "Prato Regional", 3900, "arrumadinho", "charque", "feijao verde"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_3", "Baião de Dois Completo da Casa", "Prato Principal", 3600, "baiao", "dois"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_4", "Suco Natural de Graviola 400ml", "Bebida", 1050, "suco", "graviola"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_5", "Cartola Quente de Banana com Queijo Coalho", "Sobremesa", 1750, "cartola", "banana", "sobremesa"));
            return true;
        }
        if (nLocal.contains("bistro das artes")) {
            novo.cardapio.add(new ItemCardapio(idPrefix + "_1", "Risoto de Camarão com Limão Siciliano", "Cozinha Gourmet", 6400, "risoto", "camarao", "limao"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_2", "Filé Mignon ao Molho Poivre com Purê Trufado", "Prato Principal", 6900, "file", "mignon", "poivre"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_3", "Bruschetta de Tomate Confit com Manjericão", "Entrada", 2500, "bruschetta", "tomate", "entrada"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_4", "Soda Italiana de Frutas Vermelhas", "Bebida", 1400, "soda", "frutas vermelhas"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_5", "Petit Gateau de Chocolate Belga com Sorvete", "Sobremesa", 2200, "petit gateau", "chocolate", "sobremesa"));
            return true;
        }
        if (nLocal.contains("self service") || nLocal.contains("self-service")) {
            novo.cardapio.add(new ItemCardapio(idPrefix + "_1", "Prato Executivo Grelhado (Alcatra ou Frango c/ Salada)", "Almoço", 2800, "executivo", "alcatra", "grelhado"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_2", "Buffet Livre Regional Completo com Sobremesa", "Self-Service", 4400, "buffet", "self service", "almoco"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_3", "Filé de Peixe Grelhado com Legumes no Vapor", "Prato Leve", 3400, "peixe", "grelhado", "legumes"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_4", "Suco Natural de Laranja Espremido 400ml", "Bebida", 950, "suco", "laranja"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_5", "Pudim de Leite Condensado Caseiro", "Sobremesa", 1200, "pudim", "sobremesa"));
            return true;
        }
        if (nLocal.contains("cantina") && nLocal.contains("fazenda")) {
            novo.cardapio.add(new ItemCardapio(idPrefix + "_1", "Galinha Cabidela ou Guisada da Fazenda com Pirão", "Cozinha da Fazenda", 4500, "galinha", "cabidela", "pirao"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_2", "Costelinha Suína Assada ao Molho Barbecue Caseiro", "Prato Principal", 4900, "costelinha", "suina", "barbecue"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_3", "Feijoada Completa de Panela de Barro", "Prato Principal", 4600, "feijoada", "panela"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_4", "Suco de Acerola Fresca 400ml", "Bebida", 900, "suco", "acerola"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_5", "Doce de Leite Artesanal com Queijo Minas", "Sobremesa", 1500, "doce de leite", "queijo", "sobremesa"));
            return true;
        }

        // --- PIZZARIAS, HAMBURGUERIAS E LANCHONETES ---
        if (nLocal.contains("forneria") && nLocal.contains("artesanal")) {
            novo.cardapio.add(new ItemCardapio(idPrefix + "_1", "Pizza Grande Artesanal (Calabresa / Marguerita / Frango)", "Pizzaria", 5200, "pizza", "calabresa", "marguerita"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_2", "Pizza Meia a Meia de Carne de Sol com Catupiry", "Pizzaria", 5800, "pizza", "carne de sol", "catupiry"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_3", "Focaccia de Alecrim com Azeite Extra Virgem", "Entrada", 2100, "focaccia", "alecrim", "entrada"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_4", "Refrigerante Lata Gelado 350ml", "Bebida", 800, "refrigerante", "coca", "guarana"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_5", "Calzone Doce de Nutella com Morango", "Sobremesa", 2900, "calzone", "nutella", "morango"));
            return true;
        }
        if (nLocal.contains("burguer na brasa") || nLocal.contains("burger na brasa")) {
            novo.cardapio.add(new ItemCardapio(idPrefix + "_1", "Hambúrguer Artesanal na Brasa 180g com Cheddar e Bacon", "Hamburgueria", 3400, "hamburguer", "burger", "cheddar", "bacon"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_2", "Duplo Smash Burger da Casa no Pão Brioche", "Hamburgueria", 3900, "smash", "burger", "brioche"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_3", "Anéis de Cebola Empanados com Molho Barbecue", "Entrada", 2200, "cebola", "onion rings", "barbecue"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_4", "Milkshake Cremoso de Ovomaltine 400ml", "Bebida", 1900, "milkshake", "ovomaltine"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_5", "Brownie Quente com Sorvete de Creme", "Sobremesa", 1850, "brownie", "sorvete", "sobremesa"));
            return true;
        }
        if (nLocal.contains("napolitana")) {
            novo.cardapio.add(new ItemCardapio(idPrefix + "_1", "Pizza Napolitana Fermentação Natural (Margherita DOP)", "Forno a Lenha", 5900, "pizza", "napolitana", "margherita"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_2", "Pizza Quattro Formaggi no Forno a Lenha", "Forno a Lenha", 6100, "pizza", "quatro queijos", "formaggi"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_3", "Corniccione Crocante de Alho e Parmesão", "Entrada", 2300, "corniccione", "alho", "parmesao"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_4", "Chope Artesanal Pilsen 400ml", "Bebida", 1300, "chope", "pilsen"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_5", "Tiramisù Clássico Italiano", "Sobremesa", 2400, "tiramisu", "sobremesa"));
            return true;
        }
        if (nLocal.contains("pastelaria")) {
            novo.cardapio.add(new ItemCardapio(idPrefix + "_1", "Pastel Grande Recheado de Carne Seca com Catupiry", "Pastelaria", 1800, "pastel", "carne seca", "catupiry"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_2", "Pastel Especial de Camarão com Cream Cheese", "Pastelaria", 2100, "pastel", "camarao"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_3", "Combo 3 Mini Pastéis (Queijo, Frango e Carne)", "Lanche", 1600, "combo", "mini pastel", "pasteis"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_4", "Caldo de Cana Gelado com Limão 500ml", "Bebida", 900, "caldo de cana", "cana", "suco"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_5", "Pastel Doce de Romeu e Julieta (Goiabada e Queijo)", "Sobremesa", 1500, "pastel doce", "romeu e julieta"));
            return true;
        }

        // --- CHURRASCARIAS, ESPETINHOS E PEIXARIAS ---
        if (nLocal.contains("fogo nobre")) {
            novo.cardapio.add(new ItemCardapio(idPrefix + "_1", "Picanha Nobre na Brasa com Arroz Biro-Biro", "Churrasco", 6200, "picanha", "churrasco", "biro biro"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_2", "Maminha na Manteiga de Garrafa com Farofa", "Churrasco", 5400, "maminha", "carne", "farofa"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_3", "Coração de Frango e Pão de Alho na Grelha", "Entrada", 2400, "coracao", "pao de alho"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_4", "Jarra de Suco de Abacaxi com Hortelã", "Bebida", 1600, "suco", "abacaxi", "hortela"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_5", "Abacaxi Assado na Brasa com Canela e Sorvete", "Sobremesa", 1700, "abacaxi", "canela", "sobremesa"));
            return true;
        }
        if (nLocal.contains("peixaria")) {
            novo.cardapio.add(new ItemCardapio(idPrefix + "_1", "Peixe Inteiro Assado na Brasa com Pirão e Arroz", "Peixaria", 5800, "peixe", "assado", "pirao"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_2", "Moqueca de Peixe e Camarão no Leite de Coco", "Frutos do Mar", 6400, "moqueca", "peixe", "camarao"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_3", "Casquinha de Siri e Camarão ao Alho e Óleo", "Entrada", 3400, "siri", "camarao", "alho"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_4", "Água de Coco Natural Bem Gelada", "Bebida", 800, "agua de coco", "coco"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_5", "Cocada Cremosa de Forno com Sorvete", "Sobremesa", 1650, "cocada", "sobremesa"));
            return true;
        }
        if (nLocal.contains("espetinho do chefe")) {
            novo.cardapio.add(new ItemCardapio(idPrefix + "_1", "Combo 4 Espetinhos na Brasa (Alcatra, Cupim, Frango e Coalho)", "Espetinhos", 3800, "espetinho", "espetinhos", "combo"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_2", "Espetinho Especial de Camarão Empanado", "Espetinhos", 1900, "espetinho", "camarao"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_3", "Jantinha Completa com Feijão Tropeiro e Vinagrete", "Prato Individual", 2700, "jantinha", "tropeiro", "vinagrete"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_4", "Cerveja Long Neck Ultra Gelada", "Bebida", 1100, "cerveja", "long neck"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_5", "Espetinho Doce de Morango com Chocolate", "Sobremesa", 1400, "morango", "chocolate", "sobremesa"));
            return true;
        }
        if (nLocal.contains("costelaria") || nLocal.contains("parrilla")) {
            novo.cardapio.add(new ItemCardapio(idPrefix + "_1", "Costela Bovina no Bafo 12 Horas com Mandioca", "Costelaria", 6600, "costela", "bafo", "mandioca"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_2", "Bife de Chorizo na Parrilla com Chimichurri", "Parrilla", 5900, "chorizo", "parrilla", "chimichurri"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_3", "Provoleta Grelhada na Pedra com Orégano", "Entrada", 2900, "provoleta", "queijo"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_4", "Suco de Uva Integral ou Taça de Vinho Tinto", "Bebida", 1800, "vinho", "uva", "suco"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_5", "Panqueca de Doce de Leite Argentino", "Sobremesa", 1900, "panqueca", "doce de leite", "sobremesa"));
            return true;
        }

        // --- PADARIAS, CAFETERIAS E CONFEITARIAS ---
        if (nLocal.contains("panificadora imperial")) {
            novo.cardapio.add(new ItemCardapio(idPrefix + "_1", "Café Colonial Completo (Pães, Frios, Bolos e Café)", "Café Colonial", 3600, "cafe colonial", "paes", "frios"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_2", "Pão Francês Quentinho na Chapa com Manteiga", "Padaria", 750, "pao", "chapa", "manteiga"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_3", "Cuscuz Temperado com Ovo Caipira e Coalho", "Prato Regional", 1900, "cuscuz", "ovo", "coalho"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_4", "Suco de Laranja Espremido na Hora", "Bebida", 950, "suco", "laranja"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_5", "Sonho de Creme Confeitado", "Confeitaria", 900, "sonho", "creme", "doce"));
            return true;
        }
        if (nLocal.contains("pao dourado")) {
            novo.cardapio.add(new ItemCardapio(idPrefix + "_1", "Croissant Francês Recheado de Peito de Peru e Queijo", "Padaria", 1650, "croissant", "peru", "queijo"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_2", "Pão de Fermentação Natural com Requeijão Cremoso", "Empório", 1400, "pao", "fermentacao", "requeijao"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_3", "Empada de Frango Cremoso ou Folhado Assado", "Salgado", 1050, "empada", "folhado", "salgado"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_4", "Café com Leite Grande Cremoso", "Cafeteria", 850, "cafe", "leite"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_5", "Fatia de Torta de Limão Siciliano", "Confeitaria", 1600, "torta", "limao", "doce"));
            return true;
        }
        if (nLocal.contains("cafeteria gourmet")) {
            novo.cardapio.add(new ItemCardapio(idPrefix + "_1", "Café Especial Coado no V60 ou Expresso Duplo", "Cafeteria Especial", 1100, "cafe", "v60", "expresso"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_2", "Cappuccino Artesanal com Canela e Chantilly", "Cafeteria Especial", 1450, "cappuccino", "canela"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_3", "Toast de Abacate com Ovo Pochê no Pão Italiano", "Brunch", 2600, "toast", "abacate", "ovo"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_4", "Frappuccino Gelado de Caramelo", "Bebida Gelada", 1700, "frappuccino", "caramelo"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_5", "Cheesecake de Frutas Vermelhas", "Doces", 1950, "cheesecake", "frutas vermelhas"));
            return true;
        }
        if (nLocal.contains("confeitaria") && nLocal.contains("bolos finos")) {
            novo.cardapio.add(new ItemCardapio(idPrefix + "_1", "Fatia de Bolo de Rolo Tradicional de Goiabada", "Bolos Finos", 1400, "bolo de rolo", "goiabada", "bolo"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_2", "Bolo Red Velvet ou Chocolate Belga Recheado (Fatia)", "Bolos Finos", 1850, "red velvet", "chocolate", "bolo"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_3", "Kit 6 Brigadeiros Gourmet Sortidos", "Doceria", 2100, "brigadeiro", "brigadeiros", "doce"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_4", "Chá Gelado de Pêssego ou Café Filtrado", "Bebida", 950, "cha", "pessego", "cafe"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_5", "Pavê de Leite Ninho com Morangos Frescos", "Sobremesa", 1700, "pave", "ninho", "morango"));
            return true;
        }

        // --- SORVETERIAS, AÇAÍ, DOCERIAS E TAPIOCARIAS ---
        if (nLocal.contains("tapiocaria raizes")) {
            novo.cardapio.add(new ItemCardapio(idPrefix + "_1", "Tapioca Recheada de Carne de Sol com Queijo Coalho", "Tapiocaria", 2000, "tapioca", "carne de sol", "queijo"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_2", "Tapioca Doce de Coco Fresco com Leite Condensado", "Tapiocaria", 1500, "tapioca", "coco", "leite condensado"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_3", "Tigela de Açaí Raízes 400ml com Paçoca e Banana", "Açaí", 1950, "acai", "pacoca", "banana"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_4", "Água de Coco Gelada 400ml", "Bebida", 750, "agua de coco", "coco"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_5", "Beiju Crocante na Manteiga de Garrafa", "Regional", 1200, "beiju", "manteiga"));
            return true;
        }
        if (nLocal.contains("acai tropical")) {
            novo.cardapio.add(new ItemCardapio(idPrefix + "_1", "Barquinha de Açaí Tropical 600ml com Morango e Kiwi", "Açaí", 2800, "barquinha", "acai", "morango", "kiwi"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_2", "Creme de Cupuaçu com Açaí Casadinho 500ml", "Cremes", 2300, "cupuacu", "casadinho", "acai"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_3", "Salada de Frutas Frescas com Granola e Mel", "Frutas", 1600, "salada de frutas", "granola", "mel"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_4", "Vitamina Tropical de Açaí com Guaraná", "Bebida", 1500, "vitamina", "acai", "guarana"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_5", "Sorbet Natural de Manga", "Sorvete", 1400, "sorbet", "manga", "sorvete"));
            return true;
        }
        if (nLocal.contains("gelateria")) {
            novo.cardapio.add(new ItemCardapio(idPrefix + "_1", "Gelato Artesanal Italiano (2 Sabores: Pistache e Ninho)", "Gelateria", 1900, "gelato", "pistache", "sorvete"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_2", "Taça Affogato (Gelato de Baunilha com Café Expresso)", "Gelateria", 2200, "affogato", "gelato", "cafe"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_3", "Cascão Artesanal Crocante de Chocolate Amargo", "Sorveteria", 1750, "cascao", "chocolate", "sorvete"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_4", "Soda Limonada Siciliana Gelada", "Bebida", 1100, "soda", "limonada"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_5", "Paleta Mexicana Recheada de Morango com Leite Condensado", "Paletas", 1300, "paleta", "morango"));
            return true;
        }
        if (nLocal.contains("casa da tapioca")) {
            novo.cardapio.add(new ItemCardapio(idPrefix + "_1", "Tapioca Invertida de Queijo Coalho Dourado com Charque", "Tapiocaria", 2250, "tapioca", "invertida", "charque"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_2", "Mungunzá Doce Quentinho ou Canjica Regional", "Delícias do Sertão", 1300, "mungunza", "canjica", "milho"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_3", "Bolo de Macaxeira com Coco Ralado da Roça", "Regional", 1250, "bolo", "macaxeira", "coco"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_4", "Suco Natural de Mangaba ou Cajá", "Bebida", 1000, "suco", "mangaba", "caja"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_5", "Pamonha Doce Tradicional com Queijo", "Delícias do Sertão", 1400, "pamonha", "queijo"));
            return true;
        }

        // --- MERCADOS GASTRONÔMICOS, QUIOSQUES E BISTRÔS CULTURAIS ---
        if (nLocal.contains("mercado gastronomico")) {
            novo.cardapio.add(new ItemCardapio(idPrefix + "_1", "Prato Típico do Mercado (Rubacão com Carne de Sol)", "Mercado Regional", 3900, "rubacao", "carne de sol", "mercado"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_2", "Pastel de Feira Recheado com Caldo de Cana", "Lanche do Mercado", 1650, "pastel", "feira", "caldo de cana"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_3", "Tábua de Queijos Artesanais e Embutidos Regionais", "Petisco", 3400, "queijos", "tabua", "artesanais"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_4", "Suco Natural da Banca 500ml", "Bebida", 950, "suco", "banca"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_5", "Rapadura Cremosa com Queijo Coalho", "Sobremesa", 1400, "rapadura", "queijo"));
            return true;
        }
        if (nLocal.contains("mirante bar")) {
            novo.cardapio.add(new ItemCardapio(idPrefix + "_1", "Camarão Crocante do Mirante com Molho de Maracujá", "Especialidade do Mirante", 4600, "camarao", "mirante", "maracuja"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_2", "Chope Artesanal no Deck com Vista 400ml", "Choperia", 1350, "chope", "deck"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_3", "Filé Mignon em Cubos ao Molho Gorgonzola", "Petisco", 5200, "file", "gorgonzola"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_4", "Drink Pôr do Sol (Cítrico com ou sem Álcool)", "Drinks", 2200, "drink", "por do sol"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_5", "Brownie do Mirante com Sorvete de Creme", "Sobremesa", 1900, "brownie", "sorvete"));
            return true;
        }
        if (nLocal.contains("quiosque cultural")) {
            novo.cardapio.add(new ItemCardapio(idPrefix + "_1", "Espetinho de Queijo Coalho com Orégano da Praça", "Quiosque", 1200, "espetinho", "queijo", "coalho"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_2", "Milho Cozido na Manteiga ou Caldinho da Praça", "Regional", 1000, "milho", "caldinho"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_3", "Tapioca Cultural de Frango Desfiado com Milho", "Tapiocaria", 1700, "tapioca", "frango", "milho"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_4", "Água de Coco Gelada no Coco Verde", "Bebida", 800, "agua de coco", "coco verde"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_5", "Cocada Puxa-Puxa Artesanal da Praça", "Doce Regional", 900, "cocada", "doce"));
            return true;
        }
        if (nLocal.contains("vila gourmet")) {
            novo.cardapio.add(new ItemCardapio(idPrefix + "_1", "Tábua Degustação Vila Gourmet (Mini Burgers e Coxinhas)", "Vila Gourmet", 4800, "tabua", "degustacao", "mini burger"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_2", "Escondidinho de Carne de Sol Gratinado no Forno", "Prato Principal", 3700, "escondidinho", "carne de sol"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_3", "Nachos Artesanais com Guacamole e Cheddar", "Petisco", 3200, "nachos", "guacamole", "cheddar"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_4", "Limonada Suíça Cremosa ou Spritz da Vila", "Bebida", 1300, "limonada", "spritz"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_5", "Churros Gourmet Recheados com Doce de Leite", "Sobremesa", 1800, "churros", "doce de leite"));
            return true;
        }

        return false;
    }

    public static Estabelecimento criarEstabelecimentoComCardapioRegionalEGeo(
            String idPrefix,
            String nomeBar,
            EstadoInfo st,
            String cidade,
            String bairro,
            double latitude,
            double longitude,
            int decibeis,
            String nivelRuido
    ) {
        String chavePix = "pix@" + normalizarTexto(nomeBar).replaceAll("[^a-z0-9]", "") + ".com.br";
        Estabelecimento novo = new Estabelecimento(
                idPrefix,
                nomeBar,
                "Bar & Gastronomia Regional",
                st.regiao,
                st.nome,
                st.uf,
                cidade,
                bairro,
                chavePix,
                latitude,
                longitude,
                decibeis,
                nivelRuido,
                "Ambiente agradável com som acústico controlado e culinária típica",
                "Entrada acessível, localizado no Google Maps, cardápio estruturado para TalkBack e Pix imediato"
        );

        if (st.regiao.equals("Nordeste")) {
            novo.cardapio.add(new ItemCardapio(idPrefix + "_1", "Carne de Sol na Nata com Macaxeira", "Prato Principal", 4600, "carne", "sol", "macaxeira"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_2", "Caldinho Regional (Feijão ou Camarão)", "Entrada", 1400, "caldinho", "feijao", "camarao"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_3", "Queijo Coalho Assado com Mel de Engenho", "Petisco", 2200, "queijo", "coalho", "mel"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_4", "Chope Pilsen Gelado 350ml", "Bebida", 1100, "chope", "chopp", "cerveja"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_5", "Suco Natural da Fruta (Cajá / Laranja)", "Bebida", 1000, "suco", "caja", "laranja"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_6", "Cartola ou Bolo de Rolo com Café", "Sobremesa", 1700, "cartola", "bolo", "sobremesa"));
        } else if (st.regiao.equals("Sudeste")) {
            novo.cardapio.add(new ItemCardapio(idPrefix + "_1", "Picanha Fatiada na Chapa com Mandioca", "Prato Principal", 5800, "picanha", "chapa", "mandioca"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_2", "Porção de Bolinho de Bacalhau / Feijoada", "Entrada", 2900, "bolinho", "bacalhau", "feijoada"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_3", "Pastel Artesanal Recheado (6 unid)", "Petisco", 2600, "pastel", "porcao"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_4", "Chope Artesanal Gelado", "Bebida", 1300, "chope", "chopp", "cerveja"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_5", "Suco de Laranja Natural", "Bebida", 1100, "suco", "laranja"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_6", "Pudim de Leite ou Doce de Leite Mineiro", "Sobremesa", 1600, "pudim", "doce", "sobremesa"));
        } else if (st.regiao.equals("Sul")) {
            novo.cardapio.add(new ItemCardapio(idPrefix + "_1", "Entrecot Grelhado na Brasa com Polenta", "Prato Principal", 5900, "entrecot", "churrasco", "polenta"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_2", "Tábua de Linguiça Campeira e Queijos", "Petisco", 3600, "linguica", "queijo", "tabua"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_3", "Porção de Polenta Frita com Parmesão", "Entrada", 2400, "polenta", "frita"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_4", "Chope Artesanal Weiss / Pilsen", "Bebida", 1300, "chope", "chopp", "cerveja"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_5", "Suco de Uva Integral da Serra", "Bebida", 1150, "suco", "uva"));
        } else if (st.regiao.equals("Centro-Oeste")) {
            novo.cardapio.add(new ItemCardapio(idPrefix + "_1", "Filé de Pintado na Brasa com Mandioca", "Prato Principal", 5400, "pintado", "peixe", "mandioca"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_2", "Empadão Goiano Tradicional", "Entrada", 2400, "empadao", "goiano"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_3", "Porção de Pastelzinho de Carne Seca", "Petisco", 2700, "pastel", "carne"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_4", "Chope Claro Bem Gelado", "Bebida", 1150, "chope", "chopp", "cerveja"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_5", "Suco Natural do Cerrado / Laranja", "Bebida", 1050, "suco", "laranja"));
        } else {
            novo.cardapio.add(new ItemCardapio(idPrefix + "_1", "Peixe Amazônico Grelhado (Tambaqui / Filhote)", "Prato Principal", 5600, "tambaqui", "filhote", "peixe"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_2", "Tacacá Tradicional ou Caldinho Regional", "Entrada", 2500, "tacaca", "caldinho"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_3", "Bolinho de Pirarucu com Macaxeira", "Petisco", 3100, "bolinho", "pirarucu", "macaxeira"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_4", "Chope Gelado na Caneca", "Bebida", 1150, "chope", "chopp", "cerveja"));
            novo.cardapio.add(new ItemCardapio(idPrefix + "_5", "Suco de Cupuaçu ou Açaí na Tigela", "Bebida", 1400, "cupuacu", "acai", "suco"));
        }

        aplicarAssinaturaLocalNoCardapio(novo);
        completarCardapioDoEstabelecimento(novo);
        return novo;
    }

    public static List<Estabelecimento> carregarEstabelecimentosBase() {
        List<Estabelecimento> catalogoEstabelecimentos = new ArrayList<Estabelecimento>();

        // 1. Pernambuco (PE) - Recife Antigo
        Estabelecimento barCais = new Estabelecimento(
                "bar_cais_antigo",
                "Bar Cais do Sertão & Chopp",
                "Bar & Petiscaria",
                "Nordeste", "Pernambuco", "PE", "Recife", "Recife Antigo",
                "pix@barcaisdosertao.com.br",
                -8.0617, -34.8711, 58, "Baixo (Confortável)",
                "Música instrumental ambiente baixa",
                "Calçada acessível, espaço amplo entre mesas e garçom atencioso"
        );
        barCais.cardapio.add(new ItemCardapio("cais_caldinho", "Caldinho de Feijão", "Entrada", 1200, "caldinho", "feijao"));
        barCais.cardapio.add(new ItemCardapio("cais_suco", "Suco de Laranja Natural", "Bebida", 1000, "suco", "laranja"));
        barCais.cardapio.add(new ItemCardapio("cais_chope", "Chope Artesanal Gelado", "Bebida", 1150, "chope", "chopp"));
        barCais.cardapio.add(new ItemCardapio("cais_macaxeira", "Macaxeira Frita com Queijo Coalho", "Petisco", 3400, "macaxeira", "queijo", "coalho"));
        barCais.cardapio.add(new ItemCardapio("cais_carne_sol", "Carne de Sol com Fritas", "Prato Principal", 4800, "carne de sol", "fritas", "carne"));
        barCais.cardapio.add(new ItemCardapio("cais_coca", "Coca-Cola Gelada Lata", "Bebida", 800, "coca", "refrigerante"));
        barCais.cardapio.add(new ItemCardapio("cais_agua", "Água Mineral sem Gás", "Bebida", 600, "agua", "mineral"));
        catalogoEstabelecimentos.add(barCais);

        // 2. Pernambuco (PE) - Recife Graças
        Estabelecimento restAgreste = new Estabelecimento(
                "rest_sabor_agreste",
                "Restaurante Sabor do Agreste",
                "Restaurante Regional",
                "Nordeste", "Pernambuco", "PE", "Recife", "Graças",
                "pagamento@sabordagreste.com.br",
                -8.0482, -34.9012, 54, "Muito Baixo (Silencioso)",
                "Ambiente climatizado silencioso sem caixa de som",
                "Rampa de entrada, mesas espaçadas e atendimento prioritário na mesa"
        );
        restAgreste.cardapio.add(new ItemCardapio("agr_arrumadinho", "Arrumadinho de Charque Completo", "Prato Principal", 3800, "arrumadinho", "charque"));
        restAgreste.cardapio.add(new ItemCardapio("agr_escondidinho", "Escondidinho de Carne de Sol", "Prato Principal", 3600, "escondidinho", "carne de sol"));
        restAgreste.cardapio.add(new ItemCardapio("agr_bacalhau", "Bolinho de Bacalhau (6 unid)", "Entrada", 2800, "bolinho", "bacalhau"));
        restAgreste.cardapio.add(new ItemCardapio("agr_caldo_verde", "Caldo Verde com Torradas", "Entrada", 1500, "caldo verde", "torradas", "caldo"));
        restAgreste.cardapio.add(new ItemCardapio("agr_suco_acerola", "Suco de Acerola com Laranja", "Bebida", 1050, "acerola", "suco"));
        restAgreste.cardapio.add(new ItemCardapio("agr_bolo_rolo", "Café Expresso com Bolo de Rolo", "Sobremesa", 1650, "cafe", "bolo de rolo", "sobremesa"));
        catalogoEstabelecimentos.add(restAgreste);

        // 3. Pernambuco (PE) - Recife Boa Viagem
        Estabelecimento restVaranda = new Estabelecimento(
                "bar_jardim_boa_viagem",
                "Restaurante Varanda Jardim da Praia",
                "Restaurante & Frutos do Mar",
                "Nordeste", "Pernambuco", "PE", "Recife", "Boa Viagem",
                "pix@varandajardim.com.br",
                -8.1256, -34.9015, 65, "Médio (Agradável)",
                "Som de brisa do mar e MPB suave ao fundo",
                "Rampa de acesso e piso tátil até a entrada"
        );
        restVaranda.cardapio.add(new ItemCardapio("var_camarao", "Caldinho de Camarão", "Entrada", 1600, "caldinho", "camarao"));
        restVaranda.cardapio.add(new ItemCardapio("var_peixe", "Isca de Peixe com Molho Tártaro", "Petisco", 4200, "isca", "peixe", "tartaro"));
        restVaranda.cardapio.add(new ItemCardapio("var_moqueca", "Moqueca Pernambucana Individual", "Prato Principal", 5400, "moqueca", "pernambucana"));
        restVaranda.cardapio.add(new ItemCardapio("var_suco", "Suco de Laranja Natural", "Bebida", 1100, "suco", "laranja"));
        restVaranda.cardapio.add(new ItemCardapio("var_coco", "Água de Coco Gelada", "Bebida", 900, "agua de coco", "coco"));
        restVaranda.cardapio.add(new ItemCardapio("var_pudim", "Pudim de Leite Condensado", "Sobremesa", 1400, "pudim", "sobremesa"));
        catalogoEstabelecimentos.add(restVaranda);

        // 4. Pernambuco (PE) - Olinda
        Estabelecimento barOlinda = new Estabelecimento(
                "bar_alto_da_se_olinda",
                "Mirante & Tapioquinha do Alto da Sé",
                "Bar & Mirante Regional",
                "Nordeste", "Pernambuco", "PE", "Olinda", "Alto da Sé",
                "pix@mirantealtodase.com.br",
                -8.0138, -34.8492, 59, "Baixo (Confortável)",
                "Brisa do alto e chorinho pernambucano baixo",
                "Acesso ao terraço térreo, mesas espaçadas e garçom guia"
        );
        barOlinda.cardapio.add(new ItemCardapio("oli_tapioca", "Tapioca de Carne de Sol com Queijo Coalho", "Entrada", 1800, "tapioca", "queijo", "carne"));
        barOlinda.cardapio.add(new ItemCardapio("oli_caldinho", "Caldinho de Sururu e Feijão", "Entrada", 1400, "caldinho", "sururu", "feijao"));
        barOlinda.cardapio.add(new ItemCardapio("oli_peixe", "Peixada Pernambucana Completa", "Prato Principal", 5200, "peixada", "peixe"));
        barOlinda.cardapio.add(new ItemCardapio("oli_chope", "Chope Artesanal de Olinda", "Bebida", 1200, "chope", "chopp"));
        barOlinda.cardapio.add(new ItemCardapio("oli_suco", "Suco de Mangaba Natural", "Bebida", 1100, "suco", "mangaba"));
        catalogoEstabelecimentos.add(barOlinda);

        // 5. Pernambuco (PE) - Caruaru
        Estabelecimento barCaruaru = new Estabelecimento(
                "bar_alto_do_moura_caruaru",
                "Bodega & Bar Mestre Vitalino",
                "Bar & Carne de Sol",
                "Nordeste", "Pernambuco", "PE", "Caruaru", "Alto do Moura",
                "pix@bodegavitalino.com.br",
                -8.2842, -36.0125, 57, "Baixo (Confortável)",
                "Forró pé de serra instrumental suave",
                "Rampa de acesso na entrada e salão amplo"
        );
        barCaruaru.cardapio.add(new ItemCardapio("car_carne", "Carne de Sol do Agreste com Queijo Manteiga", "Prato Principal", 4900, "carne de sol", "queijo"));
        barCaruaru.cardapio.add(new ItemCardapio("car_buchada", "Porção de Sarapatel / Petisco Regional", "Entrada", 2400, "sarapatel", "porcao"));
        barCaruaru.cardapio.add(new ItemCardapio("car_macaxeira", "Macaxeira Cozida na Manteiga de Garrafa", "Petisco", 1800, "macaxeira", "manteiga"));
        barCaruaru.cardapio.add(new ItemCardapio("car_suco", "Suco de Graviola Natural", "Bebida", 1000, "suco", "graviola"));
        barCaruaru.cardapio.add(new ItemCardapio("car_chope", "Cerveja Gelada / Chope", "Bebida", 1100, "cerveja", "chope"));
        catalogoEstabelecimentos.add(barCaruaru);

        // 5.1 Pernambuco (PE) - Igarassu
        Estabelecimento barIgarassu = new Estabelecimento(
                "bar_sitio_marcos_igarassu",
                "Bar & Restaurante Histórico do Sítio dos Marcos",
                "Bar & Petiscaria",
                "Nordeste", "Pernambuco", "PE", "Igarassu", "Sítio Histórico",
                "pix@sitiodosmarcosigarassu.com.br",
                -7.8341, -34.9064, 56, "Baixo (Confortável)",
                "Música acústica ambiente ao ar livre",
                "Rampa de acesso ao centro histórico, mesas espaçosas e garçom acolhedor"
        );
        barIgarassu.cardapio.add(new ItemCardapio("iga_peixada", "Peixada Pernambucana com Pirão", "Prato Principal", 4800, "peixada", "peixe", "pirao"));
        barIgarassu.cardapio.add(new ItemCardapio("iga_caldinho", "Caldinho de Sururu e Feijão", "Entrada", 1200, "caldinho", "sururu", "feijao"));
        barIgarassu.cardapio.add(new ItemCardapio("iga_macaxeira", "Macaxeira Cozida com Manteiga de Garrafa", "Petisco", 2200, "macaxeira", "manteiga"));
        barIgarassu.cardapio.add(new ItemCardapio("iga_chope", "Chope Artesanal Igarassu", "Bebida", 1000, "chope", "chopp", "cerveja"));
        barIgarassu.cardapio.add(new ItemCardapio("iga_suco", "Suco Natural de Caju", "Bebida", 800, "suco", "caju"));
        barIgarassu.cardapio.add(new ItemCardapio("iga_agua", "Água Mineral", "Bebida", 500, "agua", "mineral"));
        catalogoEstabelecimentos.add(barIgarassu);

        // 5.2 Pernambuco (PE) - Camaragibe
        Estabelecimento barCamaragibe = new Estabelecimento(
                "bar_aldeia_camaragibe",
                "Bar & Espetaria Aldeia Camaragibe",
                "Bar & Petiscaria",
                "Nordeste", "Pernambuco", "PE", "Camaragibe", "Aldeia dos Camarás (km 9)",
                "pix@espetariaaldeiacamaragibe.com.br",
                -7.9897, -34.9814, 52, "Muito Baixo (Silencioso)",
                "Brisa fresca da mata e canto de pássaros",
                "Acesso plano, área verde ampla e atendimento assistivo dedicado"
        );
        barCamaragibe.cardapio.add(new ItemCardapio("cam_espeto", "Espetinho Gourmet de Picanha com Farofa", "Petisco", 2400, "espetinho", "picanha", "espeto"));
        barCamaragibe.cardapio.add(new ItemCardapio("cam_caldinho", "Caldinho de Feijão Preto Tradicional", "Entrada", 1100, "caldinho", "feijao"));
        barCamaragibe.cardapio.add(new ItemCardapio("cam_macaxeira", "Macaxeira Frita Crocante com Queijo Coalho", "Petisco", 2600, "macaxeira", "queijo", "coalho"));
        barCamaragibe.cardapio.add(new ItemCardapio("cam_chope", "Chope IPA Artesanal Gelado", "Bebida", 1300, "chope", "chopp", "cerveja"));
        barCamaragibe.cardapio.add(new ItemCardapio("cam_suco", "Suco de Graviola Natural", "Bebida", 900, "suco", "graviola"));
        barCamaragibe.cardapio.add(new ItemCardapio("cam_refrigerante", "Refrigerante Lata", "Bebida", 750, "refrigerante", "coca", "guarana"));
        catalogoEstabelecimentos.add(barCamaragibe);

        // 5.3 Pernambuco (PE) - São Lourenço da Mata
        Estabelecimento barSaoLourenco = new Estabelecimento(
                "boteco_arena_grill_slm",
                "Boteco & Restaurante Arena Grill",
                "Bar & Petiscaria",
                "Nordeste", "Pernambuco", "PE", "São Lourenço da Mata", "Penedo / Perto da Arena",
                "pix@arenagrillslm.com.br",
                -8.0089, -35.0181, 58, "Baixo (Confortável)",
                "Ambiente climatizado e MPB acústica suave",
                "Rampa com piso antiderrapante, mesas acessíveis e cardápio por voz"
        );
        barSaoLourenco.cardapio.add(new ItemCardapio("slm_picanha", "Picanha na Chapa com Queijo Coalho", "Prato Principal", 5600, "picanha", "carne", "queijo"));
        barSaoLourenco.cardapio.add(new ItemCardapio("slm_caldinho", "Caldinho de Feijão com Ovo de Codorna", "Entrada", 1200, "caldinho", "feijao"));
        barSaoLourenco.cardapio.add(new ItemCardapio("slm_isca", "Isca de Frango Empanada com Molho da Casa", "Petisco", 2800, "isca", "frango"));
        barSaoLourenco.cardapio.add(new ItemCardapio("slm_chope", "Chope Pilsen Gelado da Casa", "Bebida", 1050, "chope", "chopp", "cerveja"));
        barSaoLourenco.cardapio.add(new ItemCardapio("slm_suco", "Suco Natural de Maracujá", "Bebida", 900, "suco", "maracuja"));
        barSaoLourenco.cardapio.add(new ItemCardapio("slm_refrigerante", "Refrigerante Guaraná Antárctica", "Bebida", 700, "guarana", "refrigerante"));
        catalogoEstabelecimentos.add(barSaoLourenco);

        // 6. Bahia (BA) - Salvador
        Estabelecimento barBahia = new Estabelecimento(
                "bar_pelourinho_bahia",
                "Bar & Restaurante Solar do Pelourinho",
                "Bar & Culinária Baiana",
                "Nordeste", "Bahia", "BA", "Salvador", "Pelourinho",
                "pix@solardopelourinho.com.br",
                -12.9714, -38.5086, 60, "Baixo (Confortável)",
                "Violão e MPB suave",
                "Salão térreo acessível, cardápio falado e mesas largas"
        );
        barBahia.cardapio.add(new ItemCardapio("ba_acaraje", "Acarajé Completo no Prato", "Entrada", 2400, "acaraje", "vatapa"));
        barBahia.cardapio.add(new ItemCardapio("ba_moqueca", "Moqueca Baiana de Camarão e Peixe", "Prato Principal", 5800, "moqueca", "camarao", "peixe"));
        barBahia.cardapio.add(new ItemCardapio("ba_bobo", "Bobó de Camarão com Arroz", "Prato Principal", 5200, "bobo", "camarao"));
        barBahia.cardapio.add(new ItemCardapio("ba_suco", "Suco de Cacau Natural", "Bebida", 1200, "suco", "cacau"));
        barBahia.cardapio.add(new ItemCardapio("ba_cerveja", "Cerveja Artesanal Gelada", "Bebida", 1400, "cerveja", "chope"));
        catalogoEstabelecimentos.add(barBahia);

        // 7. Ceará (CE) - Fortaleza
        Estabelecimento barCeara = new Estabelecimento(
                "bar_beira_mar_ceara",
                "Boteco Brisa de Iracema",
                "Bar & Petiscaria Praiana",
                "Nordeste", "Ceará", "CE", "Fortaleza", "Meireles",
                "pix@brisadeiracema.com.br",
                -3.7258, -38.4984, 62, "Médio (Agradável)",
                "Som do mar e música instrumental",
                "Rampa de acesso na orla, piso tátil e atendimento guia"
        );
        barCeara.cardapio.add(new ItemCardapio("ce_baiao", "Baião de Dois Cremoso com Carne de Sol", "Prato Principal", 4400, "baiao", "carne de sol"));
        barCeara.cardapio.add(new ItemCardapio("ce_caranguejo", "Patinha de Caranguejo Empanada", "Petisco", 3200, "patinha", "caranguejo"));
        barCeara.cardapio.add(new ItemCardapio("ce_caldinho", "Caldinho de Peixe", "Entrada", 1400, "caldinho", "peixe"));
        barCeara.cardapio.add(new ItemCardapio("ce_cajuina", "Cajuína Gelada", "Bebida", 950, "cajuina", "suco"));
        barCeara.cardapio.add(new ItemCardapio("ce_chope", "Chope Pilsen Gelado", "Bebida", 1100, "chope", "chopp"));
        catalogoEstabelecimentos.add(barCeara);

        // 8. São Paulo (SP)
        Estabelecimento barSp = new Estabelecimento(
                "bar_vila_madalena_sp",
                "Bar & Bistrô Esquina Paulista",
                "Bar & Gastronomia",
                "Sudeste", "São Paulo", "SP", "São Paulo", "Vila Madalena",
                "pix@esquinapaulista.com.br",
                -23.5558, -46.6896, 57, "Baixo (Confortável)",
                "Jazz e Bossa Nova em volume baixo",
                "Entrada nivelada sem degraus, banheiro adaptado e garçom treinado"
        );
        barSp.cardapio.add(new ItemCardapio("sp_coxinha", "Coxinha Cremosa de Frango c/ Catupiry (4 unid)", "Entrada", 2600, "coxinha", "frango"));
        barSp.cardapio.add(new ItemCardapio("sp_picanha", "Picanha na Chapa com Mandioca", "Prato Principal", 6400, "picanha", "mandioca"));
        barSp.cardapio.add(new ItemCardapio("sp_pernil", "Sanduíche de Pernil Paulistano", "Petisco", 3100, "sanduiche", "pernil"));
        barSp.cardapio.add(new ItemCardapio("sp_chope", "Chope Artesanal IPA", "Bebida", 1600, "chope", "ipa"));
        barSp.cardapio.add(new ItemCardapio("sp_suco", "Suco de Laranja Natural", "Bebida", 1200, "suco", "laranja"));
        catalogoEstabelecimentos.add(barSp);

        // 9. Rio de Janeiro (RJ)
        Estabelecimento barRj = new Estabelecimento(
                "bar_lapa_rj",
                "Boteco Bossa de Copacabana",
                "Boteco Tradicional Carioca",
                "Sudeste", "Rio de Janeiro", "RJ", "Rio de Janeiro", "Copacabana",
                "pix@bossacopacabana.com.br",
                -22.9711, -43.1825, 59, "Baixo (Confortável)",
                "Bossa Nova acústica suave",
                "Calçada com piso tátil e mesas externas acessíveis"
        );
        barRj.cardapio.add(new ItemCardapio("rj_feijoada", "Bolinho de Feijoada (6 unid)", "Entrada", 2900, "bolinho", "feijoada"));
        barRj.cardapio.add(new ItemCardapio("rj_oswaldo", "Filé Oswaldo Aranha Completo", "Prato Principal", 5600, "file", "oswaldo"));
        barRj.cardapio.add(new ItemCardapio("rj_pastel", "Pastel de Camarão com Catupiry", "Petisco", 1400, "pastel", "camarao"));
        barRj.cardapio.add(new ItemCardapio("rj_chope", "Chope Carioca na Régua", "Bebida", 1100, "chope", "chopp"));
        barRj.cardapio.add(new ItemCardapio("rj_mate", "Mate Gelado da Praia com Limão", "Bebida", 900, "mate", "limao"));
        catalogoEstabelecimentos.add(barRj);

        // 10. Minas Gerais (MG)
        Estabelecimento barMg = new Estabelecimento(
                "bar_savassi_mg",
                "Bar & Prosa da Savassi",
                "Bar Mineiro",
                "Sudeste", "Minas Gerais", "MG", "Belo Horizonte", "Savassi",
                "pix@prosadasavassi.com.br",
                -19.9386, -43.9352, 55, "Muito Baixo (Silencioso)",
                "Clube da Esquina instrumental baixo",
                "Acesso plano, mesas amplas e atendimento imediato"
        );
        barMg.cardapio.add(new ItemCardapio("mg_tropeiro", "Feijão Tropeiro Mineiro Completo", "Prato Principal", 4200, "feijao", "tropeiro"));
        barMg.cardapio.add(new ItemCardapio("mg_paoqueijo", "Pão de Queijo Recheado com Pernil", "Entrada", 2800, "pao de queijo", "pernil"));
        barMg.cardapio.add(new ItemCardapio("mg_torresmo", "Torresmo de Barriga Crocante", "Petisco", 3200, "torresmo", "barriga"));
        barMg.cardapio.add(new ItemCardapio("mg_limonada", "Limonada Suíça Cremosa", "Bebida", 1000, "limonada", "suco"));
        barMg.cardapio.add(new ItemCardapio("mg_doce", "Doce de Leite com Queijo Canastra", "Sobremesa", 1800, "doce de leite", "queijo"));
        catalogoEstabelecimentos.add(barMg);

        // 11. Rio Grande do Sul (RS)
        Estabelecimento barRs = new Estabelecimento(
                "bar_cidade_baixa_rs",
                "Galpão & Chopp Gaúcho",
                "Bar & Parrilla",
                "Sul", "Rio Grande do Sul", "RS", "Porto Alegre", "Cidade Baixa",
                "pix@galpaogaucho.com.br",
                -30.0392, -51.2214, 56, "Baixo (Confortável)",
                "Música acústica ambiente",
                "Rampa de acesso e iluminação/espaço confortável"
        );
        barRs.cardapio.add(new ItemCardapio("rs_entrecot", "Entrecot Grelhado com Batata Rústica", "Prato Principal", 5900, "entrecot", "churrasco"));
        barRs.cardapio.add(new ItemCardapio("rs_polenta", "Polenta Frita com Parmesão", "Entrada", 2400, "polenta", "queijo"));
        barRs.cardapio.add(new ItemCardapio("rs_linguica", "Linguiça Campeira Aperitivo", "Petisco", 3400, "linguica", "campeira"));
        barRs.cardapio.add(new ItemCardapio("rs_chope", "Chope Artesanal Pilsen", "Bebida", 1200, "chope", "chopp"));
        barRs.cardapio.add(new ItemCardapio("rs_uva", "Suco de Uva Integral", "Bebida", 1100, "suco", "uva"));
        catalogoEstabelecimentos.add(barRs);

        // 12. Distrito Federal (DF)
        Estabelecimento barDf = new Estabelecimento(
                "bar_asa_sul_df",
                "Varanda do Cerrado Bar & Cozinha",
                "Bar & Restaurante",
                "Centro-Oeste", "Distrito Federal", "DF", "Brasília", "Asa Sul",
                "pix@varandadocerrado.com.br",
                -15.8195, -47.9022, 55, "Muito Baixo (Silencioso)",
                "MPB instrumental em volume de conversa",
                "Quadra plana com rampa e piso tátil completo"
        );
        barDf.cardapio.add(new ItemCardapio("df_galinhada", "Galinhada Goiana Tradicional", "Prato Principal", 4100, "galinhada", "frango"));
        barDf.cardapio.add(new ItemCardapio("df_pastel", "Pastelzinho de Carne Seca (6 unid)", "Entrada", 2500, "pastel", "carne"));
        barDf.cardapio.add(new ItemCardapio("df_tilapia", "Tilápia Grelhada com Legumes", "Prato Principal", 4600, "tilapia", "peixe"));
        barDf.cardapio.add(new ItemCardapio("df_suco", "Suco de Maracujá Natural", "Bebida", 1050, "suco", "maracuja"));
        barDf.cardapio.add(new ItemCardapio("df_chope", "Chope Claro Gelado", "Bebida", 1200, "chope", "chopp"));
        catalogoEstabelecimentos.add(barDf);

        // 13. Pará (PA)
        Estabelecimento barPa = new Estabelecimento(
                "bar_estacao_docas_pa",
                "Restaurante & Bar Estação Amazônia",
                "Bar & Culinária Amazônica",
                "Norte", "Pará", "PA", "Belém", "Campina",
                "pix@estacaoamazonia.com.br",
                -1.4485, -48.5002, 58, "Baixo (Confortável)",
                "Som ambiente da baía e violão regional suave",
                "Corredores largos, rampa de acesso e atendimento guiado"
        );
        barPa.cardapio.add(new ItemCardapio("pa_tacaca", "Tacacá Tradicional na Cuia", "Entrada", 2600, "tacaca", "jambu"));
        barPa.cardapio.add(new ItemCardapio("pa_filhote", "Filhote Grelhado com Arroz de Jambu", "Prato Principal", 6200, "filhote", "peixe", "jambu"));
        barPa.cardapio.add(new ItemCardapio("pa_unha", "Unha de Caranguejo Paraense", "Petisco", 2200, "unha", "caranguejo"));
        barPa.cardapio.add(new ItemCardapio("pa_cupuacu", "Suco de Cupuaçu Gelado", "Bebida", 1100, "cupuacu", "suco"));
        barPa.cardapio.add(new ItemCardapio("pa_acai", "Creme de Açaí com Tapioca", "Sobremesa", 1800, "acai", "tapioca"));
        catalogoEstabelecimentos.add(barPa);

        // 14. Boteco do Galo Frito (PE - Ruidoso para Caso 3)
        Estabelecimento botecoGalo = new Estabelecimento(
                "bar_boemia_ruidoso",
                "Boteco do Galo Frito",
                "Boteco Boêmio",
                "Nordeste", "Pernambuco", "PE", "Recife", "Recife Antigo",
                "pix@botecogalofrito.com.br",
                -8.0635, -34.8732, 84, "Alto (Ruidoso ⚠️)",
                "Música ao vivo com percussão alta e caixas no corredor",
                "Mesas próximas; barulho elevado exige atenção ao usar leitor de telas"
        );
        botecoGalo.cardapio.add(new ItemCardapio("galo_espetinho", "Espetinho de Carne com Farofa", "Petisco", 1500, "espetinho", "farofa", "carne"));
        botecoGalo.cardapio.add(new ItemCardapio("galo_pastel", "Porção de Pastel de Festa (8 unid)", "Petisco", 2600, "pastel", "porcao"));
        botecoGalo.cardapio.add(new ItemCardapio("galo_chope", "Chope Gelado Caneca", "Bebida", 1000, "chope", "chopp"));
        botecoGalo.cardapio.add(new ItemCardapio("galo_cerveja", "Cerveja Lata 350ml", "Bebida", 800, "cerveja", "lata"));
        catalogoEstabelecimentos.add(botecoGalo);
        // 15. Padaria, Cafeteria e Confeitaria (PE)
        Estabelecimento padariaRecife = new Estabelecimento(
                "padaria_cafe_jaqueira",
                "Padaria, Confeitaria & Café Colonial do Parque",
                "Padarias, Cafeterias e Confeitarias",
                "Nordeste", "Pernambuco", "PE", "Recife", "Jaqueira",
                "pix@padariacolonial.com.br",
                -8.0372, -34.9041, 52, "Muito Baixo (Silencioso)",
                "Ambiente silencioso de cafeteria e leitura",
                "Rampa de entrada, balcão rebaixado e atendimento na mesa"
        );
        padariaRecife.cardapio.add(new ItemCardapio("pad_cuscuz", "Cuscuz Pernambucano com Queijo Coalho e Carne de Sol", "Cafeteria", 2200, "cuscuz", "queijo", "carne"));
        padariaRecife.cardapio.add(new ItemCardapio("pad_cafe", "Café Expresso Duplo ou Cappuccino Cremoso", "Bebida", 950, "cafe", "expresso", "cappuccino"));
        padariaRecife.cardapio.add(new ItemCardapio("pad_bolo", "Fatia de Bolo de Rolo Tradicional com Queijo do Reino", "Confeitaria", 1600, "bolo", "rolo", "queijo"));
        padariaRecife.cardapio.add(new ItemCardapio("pad_pao", "Cesta de Pães Quentinhos na Manteiga e Suco Natural", "Padaria", 1800, "pao", "manteiga", "suco"));
        catalogoEstabelecimentos.add(padariaRecife);

        // 16. Pizzaria, Hamburgueria e Lanchonete (PE)
        Estabelecimento pizzariaRecife = new Estabelecimento(
                "pizzaria_forno_artesanal",
                "Pizzaria & Hamburgueria Forno de Pedra",
                "Pizzarias, Hamburguerias e Lanchonetes",
                "Nordeste", "Pernambuco", "PE", "Recife", "Espinheiro",
                "pix@fornodepedra.com.br",
                -8.0421, -34.8920, 56, "Baixo (Confortável)",
                "Som ambiente suave",
                "Entrada acessível sem degraus e mesas largas"
        );
        pizzariaRecife.cardapio.add(new ItemCardapio("piz_grande", "Pizza Grande no Forno a Lenha (Calabresa / Marguerita)", "Pizzaria", 5400, "pizza", "calabresa", "marguerita"));
        pizzariaRecife.cardapio.add(new ItemCardapio("piz_burger", "Hambúrguer Artesanal na Brasa com Queijo Cheddar e Fritas", "Hamburgueria", 3400, "hamburguer", "burger", "fritas"));
        pizzariaRecife.cardapio.add(new ItemCardapio("piz_suco", "Jarra de Suco Natural ou Refrigerante", "Bebida", 1400, "suco", "jarra", "refrigerante"));
        pizzariaRecife.cardapio.add(new ItemCardapio("piz_brownie", "Brownie de Chocolate Quente com Sorvete", "Sobremesa", 1900, "brownie", "sorvete"));
        catalogoEstabelecimentos.add(pizzariaRecife);

        // 17. Bistrô e Cafeteria do Jardim (PE - Visitar para Comer e Consumir)
        Estabelecimento bistroJardim = new Estabelecimento(
                "bistro_cafe_jardim_recife",
                "Bistrô & Cafeteria Jardim da Várzea",
                "Mercados Gastronômicos, Quiosques e Bistrôs Culturais",
                "Nordeste", "Pernambuco", "PE", "Recife", "Várzea",
                "pix@bistrojardimvarzea.com.br",
                -8.0531, -34.9628, 50, "Muito Baixo (Silencioso)",
                "Jardim silencioso com mesas ao ar livre",
                "Acessibilidade completa, rampa e atendimento prioritário na mesa"
        );
        bistroJardim.cardapio.add(new ItemCardapio("bis_quiche", "Quiche de Queijo do Reino com Salada e Grelhado", "Almoço", 3200, "quiche", "salada", "almoco"));
        bistroJardim.cardapio.add(new ItemCardapio("bis_sanduiche", "Sanduíche Artesanal no Pão Ciabatta com Carne de Sol", "Lanche", 2600, "sanduiche", "carne", "pao"));
        bistroJardim.cardapio.add(new ItemCardapio("bis_cafe", "Café Especial Moído na Hora com Bolo de Noiva Pernambucano", "Cafeteria", 1900, "cafe", "bolo"));
        bistroJardim.cardapio.add(new ItemCardapio("bis_suco", "Suco de Frutas Vermelhas ou Água de Coco Gelada", "Bebida", 1200, "suco", "agua", "coco"));
        catalogoEstabelecimentos.add(bistroJardim);

        // 18. Mercado Gastronômico de São José (PE)
        Estabelecimento mercadoSaoJose = new Estabelecimento(
                "mercado_sao_jose_recife",
                "Boxes Gastronômicos do Mercado de São José",
                "Mercados Gastronômicos, Quiosques e Bistrôs Culturais",
                "Nordeste", "Pernambuco", "PE", "Recife", "São José",
                "pix@mercadosaojose.com.br",
                -8.0684, -34.8781, 63, "Médio (Agradável)",
                "Ambiente tradicional de boxes gastronômicos regionais",
                "Corredores térreos e boxes de culinária típica pernambucana"
        );
        mercadoSaoJose.cardapio.add(new ItemCardapio("mer_macaxeira", "Macaxeira Cozida com Guisado de Carne de Sol / Bode", "Prato Regional", 3200, "macaxeira", "carne", "bode"));
        mercadoSaoJose.cardapio.add(new ItemCardapio("mer_tapioca", "Tapioca Rendada de Coco Fresco com Queijo Coalho", "Tapiocaria", 1500, "tapioca", "coco", "queijo"));
        mercadoSaoJose.cardapio.add(new ItemCardapio("mer_caldo", "Caldo de Cana Gelado com Limão + Pastel de Feira", "Lanche", 1400, "caldo", "cana", "pastel"));
        mercadoSaoJose.cardapio.add(new ItemCardapio("mer_doce", "Bolo de Rolo Pernambucano com Café Quentinho", "Sobremesa", 1600, "doce", "cafe", "bolo"));
        catalogoEstabelecimentos.add(mercadoSaoJose);

        // 19. Sorveteria, Açaí e Tapiocaria (PE)
        Estabelecimento sorveteriaBoaViagem = new Estabelecimento(
                "sorveteria_acai_orla",
                "Sorveteria, Açaí & Tapiocaria da Orla",
                "Sorveterias, Açaí, Docerias e Tapiocarias",
                "Nordeste", "Pernambuco", "PE", "Recife", "Boa Viagem",
                "pix@sorveteriaorla.com.br",
                -8.1180, -34.8965, 55, "Baixo (Confortável)",
                "Brisa da praia e ambiente familiar tranquilo",
                "Calçadão plano com piso tátil e mesas acessíveis"
        );
        sorveteriaBoaViagem.cardapio.add(new ItemCardapio("sor_acai", "Tigela de Açaí 500ml com Banana, Morango e Castanha", "Açaí", 2300, "acai", "tigela", "morango"));
        sorveteriaBoaViagem.cardapio.add(new ItemCardapio("sor_taca", "Sorvete Artesanal de Cajá, Mangaba e Castanha (2 bolas)", "Sorveteria", 1600, "sorvete", "caja", "mangaba"));
        sorveteriaBoaViagem.cardapio.add(new ItemCardapio("sor_tapioca", "Tapioca Doce de Cartola (Banana, Queijo e Canela)", "Tapiocaria", 1800, "tapioca", "cartola", "banana"));
        sorveteriaBoaViagem.cardapio.add(new ItemCardapio("sor_coco", "Água de Coco Gelada na Fruta", "Bebida", 700, "agua", "coco"));
        catalogoEstabelecimentos.add(sorveteriaBoaViagem);

        // 20. Churrascaria e Bodódromo de Petrolina (PE)
        Estabelecimento bododromoPetrolina = new Estabelecimento(
                "churrascaria_bododromo_petrolina",
                "Complexo Gastronômico Bodódromo & Churrascaria do Vale",
                "Churrascarias, Espetinhos e Peixarias",
                "Nordeste", "Pernambuco", "PE", "Petrolina", "Areia Branca",
                "pix@bododromopetrolina.com.br",
                -9.3891, -40.5027, 58, "Baixo (Confortável)",
                "Som ambiente regional do Vale do São Francisco",
                "Pátio amplo, plano e totalmente acessível"
        );
        bododromoPetrolina.cardapio.add(new ItemCardapio("pet_carne", "Picanha de Carneiro / Carne de Sol Assada na Brasa", "Churrasco", 6200, "picanha", "carne", "churrasco"));
        bododromoPetrolina.cardapio.add(new ItemCardapio("pet_peixe", "Surubim do Rio São Francisco Grelhado com Pirão", "Peixaria", 5800, "surubim", "peixe", "pirao"));
        bododromoPetrolina.cardapio.add(new ItemCardapio("pet_baiao", "Baião de Dois Cremoso com Macaxeira e Queijo Coalho", "Acompanhamento", 2400, "baiao", "macaxeira", "queijo"));
        bododromoPetrolina.cardapio.add(new ItemCardapio("pet_uva", "Suco de Uva Integral do Vale do São Francisco", "Bebida", 1200, "suco", "uva"));
        catalogoEstabelecimentos.add(bododromoPetrolina);

        // 21. Olinda (PE) - Quatro Cantos (Animado / Com Som e Frevo)
        Estabelecimento sambaOlinda = new Estabelecimento(
                "bar_samba_olinda",
                "Casa do Samba & Forró dos Quatro Cantos",
                "Bares, Botecos e Petiscarias",
                "Nordeste", "Pernambuco", "PE", "Olinda", "Quatro Cantos",
                "pix@sambadosquatrocantos.com.br",
                -8.0162, -34.8510, 78, "Alto (Animado / Música ao Vivo 🎉)",
                "Roda de samba, frevo e forró ao vivo no casarão histórico",
                "Salão térreo amplo, mesas no pátio e atendimento prioritário na mesa"
        );
        sambaOlinda.cardapio.add(new ItemCardapio("sol_coxinha", "Porção de Coxinhas Crocantes (6 unid)", "Petisco", 2600, "coxinha", "porcao"));
        sambaOlinda.cardapio.add(new ItemCardapio("sol_chope", "Chope Artesanal Geladíssimo", "Bebida", 1200, "chope", "chopp"));
        sambaOlinda.cardapio.add(new ItemCardapio("sol_caldinho", "Caldinho de Feijão com Torresmo", "Entrada", 1300, "caldinho", "feijao"));
        sambaOlinda.cardapio.add(new ItemCardapio("sol_caipirinha", "Caipirinha Tradicional de Frutas da Estação", "Bebida", 1800, "caipirinha", "drink"));
        catalogoEstabelecimentos.add(sambaOlinda);

        // 22. Caruaru (PE) - Alto do Moura (Animado / Forró ao Vivo)
        Estabelecimento forroCaruaru = new Estabelecimento(
                "bar_forro_caruaru",
                "Toca do Forró Tradicional do Alto do Moura",
                "Bares, Botecos e Petiscarias",
                "Nordeste", "Pernambuco", "PE", "Caruaru", "Alto do Moura",
                "pix@tocadofforrocaruaru.com.br",
                -8.2865, -36.0150, 80, "Alto (Animado / Forró Pé de Serra ao Vivo 🎉)",
                "Trio de forró pé de serra nordestino ao vivo com sanfona, zabumba e triângulo",
                "Acesso amplo nivelado, salão arejado e garçom atencioso"
        );
        forroCaruaru.cardapio.add(new ItemCardapio("fcar_carne", "Carne de Sol Acebolada com Macaxeira Frita", "Petisco", 3800, "carne de sol", "macaxeira"));
        forroCaruaru.cardapio.add(new ItemCardapio("fcar_cerveja", "Cerveja Puro Malte Garrafa 600ml Gelada", "Bebida", 1400, "cerveja", "garrafa"));
        forroCaruaru.cardapio.add(new ItemCardapio("fcar_baiao", "Baião de Dois do Agreste Completo", "Prato Principal", 4400, "baiao", "agreste"));
        forroCaruaru.cardapio.add(new ItemCardapio("fcar_suco", "Suco de Cajuína Regional Gelada", "Bebida", 950, "cajuina", "suco"));
        catalogoEstabelecimentos.add(forroCaruaru);

        // 23. Recife (PE) - Rua da Moeda (Animado / Samba da Moeda)
        Estabelecimento sambaMoeda = new Estabelecimento(
                "bar_samba_moeda_recife",
                "Boteco Boêmio do Samba da Moeda",
                "Bares, Botecos e Petiscarias",
                "Nordeste", "Pernambuco", "PE", "Recife", "Recife Antigo",
                "pix@sambadamoeda.com.br",
                -8.0642, -34.8725, 82, "Alto (Animado / Roda de Samba ao Vivo 🎉)",
                "Roda de samba tradicional ao vivo com pandeiro e cavaquinho na calçada",
                "Mesas no calçadão histórico com rampa de acesso do Recife Antigo"
        );
        sambaMoeda.cardapio.add(new ItemCardapio("smo_pastel", "Pastéis Sortidos de Carne Seca e Queijo (6 unid)", "Petisco", 2800, "pastel", "carne", "queijo"));
        sambaMoeda.cardapio.add(new ItemCardapio("smo_chope", "Chope Caneca Zero Grau", "Bebida", 1100, "chope", "caneca"));
        sambaMoeda.cardapio.add(new ItemCardapio("smo_arrumadinho", "Arrumadinho de Charque Individual", "Prato Principal", 3600, "arrumadinho", "charque"));
        sambaMoeda.cardapio.add(new ItemCardapio("smo_suco", "Suco Natural de Maracujá", "Bebida", 1000, "suco", "maracuja"));
        catalogoEstabelecimentos.add(sambaMoeda);

        // 24. Rio de Janeiro (RJ) - Lapa (Animado / Roda de Samba Carioca)
        Estabelecimento sambaLapa = new Estabelecimento(
                "bar_samba_lapa_rj",
                "Botequim Roda de Samba da Lapa Carioca",
                "Bares, Botecos e Petiscarias",
                "Sudeste", "Rio de Janeiro", "RJ", "Rio de Janeiro", "Lapa",
                "pix@sambadalapa.com.br",
                -22.9128, -43.1810, 81, "Alto (Animado / Choro e Samba ao Vivo 🎉)",
                "Chorinho e samba de raiz ao vivo sob os Arcos da Lapa",
                "Acesso térreo com mesas largas e atendimento na mesa"
        );
        sambaLapa.cardapio.add(new ItemCardapio("lapa_feijoada", "Bolinho de Feijoada Carioca Crocante", "Petisco", 3200, "bolinho", "feijoada"));
        sambaLapa.cardapio.add(new ItemCardapio("lapa_chope", "Chope Garotinho Carioca Geladíssimo", "Bebida", 950, "chope", "garotinho"));
        sambaLapa.cardapio.add(new ItemCardapio("lapa_file", "Filé de Costela com Batatas Rústicas", "Prato Principal", 5400, "file", "costela", "batata"));
        sambaLapa.cardapio.add(new ItemCardapio("lapa_caipirinha", "Caipirinha Tradicional de Limão", "Bebida", 1700, "caipirinha", "limao"));
        catalogoEstabelecimentos.add(sambaLapa);

        // Garante que TODOS os estabelecimentos base tenham cardápio completo (14 a 18 itens)
        for (int i = 0; i < catalogoEstabelecimentos.size(); i++) {
            completarCardapioDoEstabelecimento(catalogoEstabelecimentos.get(i));
        }
            return catalogoEstabelecimentos;
    }

    public static void completarCardapioDoEstabelecimento(Estabelecimento est) {
        if (est == null) return;
        String p = est.id;
        String t = normalizarTexto(est.tipo + " " + est.nome);

        if (t.contains("padaria") || t.contains("cafe") || t.contains("confeitaria")) {
            adicionarSeNaoExistir(est, new ItemCardapio(p + "_c1", "Tapioca Rendada de Queijo Coalho com Coco", "Tapiocaria", 1400, "tapioca", "queijo", "coco"));
            adicionarSeNaoExistir(est, new ItemCardapio(p + "_c2", "Sanduíche Misto Quente ou Queijo Quente no Pão Francês", "Lanche", 1200, "misto", "sanduiche", "queijo"));
            adicionarSeNaoExistir(est, new ItemCardapio(p + "_c3", "Omelete Completo com Queijo, Presunto e Tomate", "Prato Leve", 1800, "omelete", "ovos"));
            adicionarSeNaoExistir(est, new ItemCardapio(p + "_c4", "Coxinha de Frango com Catupiry / Empada Especial", "Salgado", 950, "coxinha", "empada", "salgado"));
            adicionarSeNaoExistir(est, new ItemCardapio(p + "_c5", "Pão de Queijo Mineiro Quentinho (Porção 6 unid)", "Padaria", 1300, "pao de queijo", "porcao"));
            adicionarSeNaoExistir(est, new ItemCardapio(p + "_c6", "Prato Executivo do Dia (Filé de Frango / Carne com Arroz e Salada)", "Almoço", 2900, "prato", "almoco", "executivo", "frango"));
            adicionarSeNaoExistir(est, new ItemCardapio(p + "_c7", "Cappuccino Italiano Cremoso com Canela e Chocolate", "Cafeteria", 1200, "cappuccino", "chocolate", "cafe"));
            adicionarSeNaoExistir(est, new ItemCardapio(p + "_c8", "Vitamina de Banana com Aveia / Mamão com Laranja (400ml)", "Bebida", 1300, "vitamina", "banana", "mamao"));
            adicionarSeNaoExistir(est, new ItemCardapio(p + "_c9", "Refrigerante Lata 350ml (Coca-Cola / Guaraná)", "Bebida", 750, "refrigerante", "coca", "guarana"));
            adicionarSeNaoExistir(est, new ItemCardapio(p + "_c10", "Água Mineral sem Gás / com Gás 500ml", "Bebida", 550, "agua", "mineral"));
            adicionarSeNaoExistir(est, new ItemCardapio(p + "_c11", "Torta Holandesa / Pudim de Leite Condensado (Fatia)", "Sobremesa", 1500, "torta", "pudim", "sobremesa"));
            adicionarSeNaoExistir(est, new ItemCardapio(p + "_c12", "Cartola Pernambucana Tradicional (Banana, Queijo e Canela)", "Sobremesa", 1700, "cartola", "banana", "sobremesa"));
            return;
        }

        if (t.contains("pizza") || t.contains("hamburguer") || t.contains("lanchonete")) {
            adicionarSeNaoExistir(est, new ItemCardapio(p + "_c1", "Pizza Grande Portuguesa / Quatro Queijos / Frango c/ Catupiry", "Pizzaria", 5600, "pizza", "portuguesa", "queijos"));
            adicionarSeNaoExistir(est, new ItemCardapio(p + "_c2", "Pizza Brotinho Individual (Qualquer Sabor Tradicional)", "Pizzaria", 3100, "brotinho", "pizza individual"));
            adicionarSeNaoExistir(est, new ItemCardapio(p + "_c3", "Duplo Smash Burger Bacon com Queijo Prato e Maionese da Casa", "Hamburgueria", 3600, "smash", "bacon", "hamburguer"));
            adicionarSeNaoExistir(est, new ItemCardapio(p + "_c4", "Porção de Batata Frita Crocante com Cheddar e Bacon", "Entrada / Porção", 2600, "batata", "frita", "cheddar"));
            adicionarSeNaoExistir(est, new ItemCardapio(p + "_c5", "Pão de Alho Gratinado com Queijo Mussarela", "Entrada", 1600, "pao de alho", "entrada"));
            adicionarSeNaoExistir(est, new ItemCardapio(p + "_c6", "Beirute / Filé com Fritas no Pão Sírio Completo", "Lanche", 3400, "beirute", "file", "lanche"));
            adicionarSeNaoExistir(est, new ItemCardapio(p + "_c7", "Lasanha à Bolonhesa Gratinada no Forno", "Prato Principal", 3900, "lasanha", "massa"));
            adicionarSeNaoExistir(est, new ItemCardapio(p + "_c8", "Milkshake Cremoso de Chocolate ou Morango (400ml)", "Bebida / Doce", 1800, "milkshake", "morango", "chocolate"));
            adicionarSeNaoExistir(est, new ItemCardapio(p + "_c9", "Refrigerante 1 Litro / Lata Gelada (Coca-Cola / Guaraná)", "Bebida", 900, "refrigerante", "coca", "guarana"));
            adicionarSeNaoExistir(est, new ItemCardapio(p + "_c10", "Chope Pilsen Gelado / Cerveja Long Neck", "Bebida Alcoólica", 1200, "chope", "cerveja"));
            adicionarSeNaoExistir(est, new ItemCardapio(p + "_c11", "Água Mineral sem Gás / com Gás 500ml", "Bebida", 600, "agua", "mineral"));
            adicionarSeNaoExistir(est, new ItemCardapio(p + "_c12", "Pizza Doce de Chocolate com Morango (Brotinho)", "Sobremesa", 2800, "pizza doce", "chocolate", "sobremesa"));
            return;
        }

        if (t.contains("sorvet") || t.contains("acai") || t.contains("tapioca")) {
            adicionarSeNaoExistir(est, new ItemCardapio(p + "_c1", "Tapioca Salgada de Frango com Catupiry e Queijo Coalho", "Tapiocaria", 1900, "tapioca", "frango", "catupiry"));
            adicionarSeNaoExistir(est, new ItemCardapio(p + "_c2", "Tapioca Salgada de Charque Desfiada na Nata com Queijo", "Tapiocaria", 2200, "charque", "tapioca"));
            adicionarSeNaoExistir(est, new ItemCardapio(p + "_c3", "Crepe Francês Recheado (Queijo e Presunto / Frango)", "Lanche", 2100, "crepe", "lanche"));
            adicionarSeNaoExistir(est, new ItemCardapio(p + "_c4", "Sundae Especial com Calda de Chocolate, Castanha e Cereja", "Sorveteria", 1900, "sundae", "sorvete"));
            adicionarSeNaoExistir(est, new ItemCardapio(p + "_c5", "Banana Split Completa (3 bolas de sorvete, frutas e chantilly)", "Sorveteria", 2600, "banana split", "sorvete"));
            adicionarSeNaoExistir(est, new ItemCardapio(p + "_c6", "Creme de Cupuaçu ou Graviola na Tigela (400ml)", "Açaí e Cremes", 2000, "cupuacu", "graviola"));
            adicionarSeNaoExistir(est, new ItemCardapio(p + "_c7", "Picolé Artesanal Regional (Cajá, Coco, Milho Verde ou Chocolate)", "Sorveteria", 800, "picole", "coco", "caja"));
            adicionarSeNaoExistir(est, new ItemCardapio(p + "_c8", "Empada de Camarão ou Frango + Suco Natural", "Lanche", 1600, "empada", "camarao", "suco"));
            adicionarSeNaoExistir(est, new ItemCardapio(p + "_c9", "Café Expresso com Fatia de Bolo de Rolo e Sorvete de Creme", "Sobremesa", 1800, "cafe", "bolo de rolo"));
            adicionarSeNaoExistir(est, new ItemCardapio(p + "_c10", "Suco Natural da Fruta (Laranja, Acerola ou Maracujá 400ml)", "Bebida", 1000, "suco", "laranja", "maracuja"));
            adicionarSeNaoExistir(est, new ItemCardapio(p + "_c11", "Refrigerante Lata 350ml (Coca-Cola / Guaraná)", "Bebida", 750, "refrigerante", "coca", "guarana"));
            adicionarSeNaoExistir(est, new ItemCardapio(p + "_c12", "Água Mineral sem Gás / com Gás 500ml", "Bebida", 550, "agua", "mineral"));
            return;
        }

        // Cardápio completo padrão para Restaurantes, Bares, Botecos, Churrascarias, Peixarias e Mercados Gastronômicos
        adicionarSeNaoExistir(est, new ItemCardapio(p + "_c1", "Caldinho Tradicional (Feijão ou Camarão com Azeitona e Codorna)", "Entrada", 1300, "caldinho", "feijao", "camarao"));
        adicionarSeNaoExistir(est, new ItemCardapio(p + "_c2", "Porção de Pastéis Artesanais (Carne, Queijo ou Camarão - 6 unid)", "Entrada", 2400, "pastel", "pasteis", "entrada"));
        adicionarSeNaoExistir(est, new ItemCardapio(p + "_c3", "Bolinho de Bacalhau ou Macaxeira com Charque (6 unid)", "Entrada", 2700, "bolinho", "bacalhau", "charque"));
        adicionarSeNaoExistir(est, new ItemCardapio(p + "_c4", "Queijo Coalho Assado na Brasa com Mel de Engenho e Orégano", "Petisco", 2100, "queijo coalho", "mel", "petisco"));
        adicionarSeNaoExistir(est, new ItemCardapio(p + "_c5", "Batata Frita ou Macaxeira Frita Crocante na Manteiga de Garrafa", "Petisco", 2500, "batata frita", "macaxeira", "porcao"));
        adicionarSeNaoExistir(est, new ItemCardapio(p + "_c6", "Isca de Frango ou Filé Trinchado Acebolado com Farofa e Vinagrete", "Petisco", 3900, "isca", "frango", "file", "trinchado"));
        adicionarSeNaoExistir(est, new ItemCardapio(p + "_c7", "Carne de Sol Completa com Baião de Dois, Macaxeira e Queijo Coalho", "Prato Principal", 5200, "carne de sol", "baiao", "almoco"));
        adicionarSeNaoExistir(est, new ItemCardapio(p + "_c8", "Filé à Parmegiana (Carne ou Frango) com Arroz e Purê / Fritas", "Prato Principal", 4600, "parmegiana", "file", "arroz"));
        adicionarSeNaoExistir(est, new ItemCardapio(p + "_c9", "Peixe Grelhado / Camarão ao Alho e Óleo com Arroz e Legumes", "Prato Principal", 5400, "peixe", "camarao", "grelhado"));
        adicionarSeNaoExistir(est, new ItemCardapio(p + "_c10", "Prato Executivo Individual do Dia (Carne, Frango ou Peixe)", "Prato Individual", 2900, "executivo", "individual", "prato feito"));
        adicionarSeNaoExistir(est, new ItemCardapio(p + "_c11", "Suco Natural da Fruta Copo 400ml (Laranja, Cajá, Acerola ou Limão)", "Bebida sem Álcool", 1000, "suco", "laranja", "caja", "acerola"));
        adicionarSeNaoExistir(est, new ItemCardapio(p + "_c12", "Refrigerante Lata 350ml (Coca-Cola, Coca Zero ou Guaraná)", "Bebida sem Álcool", 800, "refrigerante", "coca", "guarana"));
        adicionarSeNaoExistir(est, new ItemCardapio(p + "_c13", "Água Mineral sem Gás / com Gás ou Água de Coco Gelada", "Bebida sem Álcool", 650, "agua", "coco", "mineral"));
        adicionarSeNaoExistir(est, new ItemCardapio(p + "_c14", "Cerveja Gelada 600ml / Chope Pilsen na Caneca Congelada", "Bebida Alcoólica", 1250, "cerveja", "chope", "chopp"));
        adicionarSeNaoExistir(est, new ItemCardapio(p + "_c15", "Caipirinha de Limão ou Caipiroska de Frutas Regionais", "Drinks", 1800, "caipirinha", "caipiroska", "drink"));
        adicionarSeNaoExistir(est, new ItemCardapio(p + "_c16", "Sobremesa Regional: Cartola Pernambucana ou Bolo de Rolo c/ Sorvete", "Sobremesa", 1700, "cartola", "bolo de rolo", "sobremesa"));
        adicionarSeNaoExistir(est, new ItemCardapio(p + "_c17", "Pudim de Leite Condensado + Café Expresso Quentinho", "Sobremesa / Café", 1400, "pudim", "cafe", "expresso"));
    }

    public static void adicionarSeNaoExistir(Estabelecimento est, ItemCardapio novoItem) {
        if (est == null || novoItem == null) return;
        String normNovo = null;
        for (int i = 0; i < est.cardapio.size(); i++) {
            ItemCardapio existente = est.cardapio.get(i);
            if (existente.id != null && existente.id.equals(novoItem.id)) {
                return;
            }
            if (existente.nome != null && existente.nome.equalsIgnoreCase(novoItem.nome)) {
                return;
            }
            if (normNovo == null) {
                normNovo = normalizarTexto(novoItem.nome);
            }
            if (normalizarTexto(existente.nome).equals(normNovo)) {
                return;
            }
        }
        est.cardapio.add(novoItem);
    }

    public static List<Estabelecimento> filtrarEstabelecimentos(
            List<Estabelecimento> catalogo,
            String regiaoFiltro,
            String ufFiltro,
            String cidadeFiltro,
            String categoriaFiltro,
            MainActivity.ModoFiltroAcustico filtroAcustico,
            String termoBusca
    ) {
        List<Estabelecimento> filtrados = new ArrayList<Estabelecimento>();
        if (catalogo == null) return filtrados;
        String termoNorm = (termoBusca != null && !termoBusca.isEmpty()) ? normalizarTexto(termoBusca) : "";
        for (int i = 0; i < catalogo.size(); i++) {
            Estabelecimento est = catalogo.get(i);
            if (regiaoFiltro != null && !regiaoFiltro.equals("Todas as Regiões") && !est.regiao.equalsIgnoreCase(regiaoFiltro)) continue;
            if (ufFiltro != null && !ufFiltro.equals("TODOS") && !est.uf.equalsIgnoreCase(ufFiltro)) continue;
            if (cidadeFiltro != null && !cidadeFiltro.equals("TODAS") && !est.cidade.equalsIgnoreCase(cidadeFiltro)) continue;
            if (categoriaFiltro != null && !categoriaFiltro.startsWith("Todas as Categorias") && !pertenceACategoria(est, categoriaFiltro)) continue;
            if (est.cardapio == null || est.cardapio.isEmpty()) continue;
            if (filtroAcustico == MainActivity.ModoFiltroAcustico.COM_CONFORTO && est.decibeisMedio > 65) continue;
            if (filtroAcustico == MainActivity.ModoFiltroAcustico.COM_SOM_ANIMADO && est.decibeisMedio <= 65) continue;
            if (!termoNorm.isEmpty()) {
                String alvo = normalizarTexto(est.nome + " " + est.tipo + " " + est.cidade + " " + est.bairro + " " + est.estado + " " + est.uf + " " + est.regiao);
                if (!alvo.contains(termoNorm)) continue;
            }
            filtrados.add(est);
        }
        return filtrados;
    }

    public static List<ItemCardapio> encontrarItensNaFrase(String fraseNormalizada, Estabelecimento est) {
        List<ItemCardapio> achados = new ArrayList<ItemCardapio>();
        if (est == null || fraseNormalizada == null) return achados;
        for (int i = 0; i < est.cardapio.size(); i++) {
            ItemCardapio item = est.cardapio.get(i);
            for (int k = 0; k < item.palavrasChave.length; k++) {
                if (fraseNormalizada.contains(normalizarTexto(item.palavrasChave[k]))) {
                    achados.add(item);
                    break;
                }
            }
        }
        return achados;
    }

    /**
     * Busca estabelecimento por número (1-baseado) ou similaridade de nome,
     * priorizando a lista filtrada atual antes do catálogo geral.
     */
    public static Estabelecimento buscarPorNumeroOuSimilaridade(
            List<Estabelecimento> listaFiltrada,
            List<Estabelecimento> catalogoGeral,
            String entrada
    ) {
        if (entrada == null || entrada.trim().isEmpty()) return null;
        if (listaFiltrada != null && !listaFiltrada.isEmpty()) {
            int idx = ProcessadorComandosVoz.interpretarNumeroEscolha(entrada, listaFiltrada.size());
            if (idx >= 0 && idx < listaFiltrada.size()) {
                return listaFiltrada.get(idx);
            }
        }
        String limpo = normalizarTexto(entrada.trim());
        Estabelecimento melhor = pontuarMelhorMatch(listaFiltrada, limpo);
        if (melhor != null) return melhor;
        return pontuarMelhorMatch(catalogoGeral, limpo);
    }

    private static Estabelecimento pontuarMelhorMatch(List<Estabelecimento> lista, String limpo) {
        if (lista == null || limpo == null || limpo.isEmpty()) return null;
        Estabelecimento melhor = null;
        int maiorScore = 0;
        for (int i = 0; i < lista.size(); i++) {
            Estabelecimento e = lista.get(i);
            String nomeNorm = normalizarTexto(e.nome);
            int score = 0;
            if (nomeNorm.equals(limpo) || limpo.contains(nomeNorm)) {
                score = 100;
            } else if (nomeNorm.contains(limpo)) {
                score = 80;
            } else {
                String[] palavras = nomeNorm.split("\\s+");
                for (String p : palavras) {
                    if (p.length() > 2 && limpo.contains(p)) {
                        score += 20;
                    }
                }
            }
            if (score > maiorScore) {
                maiorScore = score;
                melhor = e;
            }
        }
        return maiorScore >= 20 ? melhor : null;
    }
}