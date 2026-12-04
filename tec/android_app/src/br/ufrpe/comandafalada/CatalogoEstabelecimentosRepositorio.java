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

    /**
     * Política de Veracidade Absoluta (v10.6):
     * NÃO fabrica estabelecimentos fictícios por cidade. Apenas estabelecimentos reais verificados
     * (carregados em carregarEstabelecimentosBase()) podem aparecer no catálogo do aplicativo.
     */
    public static void popularEcossistemaCompletoNaLista(
            EstadoInfo st,
            String cidade,
            List<Estabelecimento> catalogo,
            ComandaBancoDadosHelper banco
    ) {
        // Intencionalmente vazio: nunca inventar bares fictícios para cidades sem locais verificados.
    }

    /**
     * Política de Veracidade Absoluta (v10.6):
     * Estabelecimentos sem cadastro verificado NÃO recebem cardápio sintético inventado.
     */
    public static boolean deveInventarCardapioParaLocalSemCadastro() {
        return false;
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
        if (st == null || nomeLocal == null || nomeLocal.trim().isEmpty()) return null;
        return new Estabelecimento(
                idPrefix,
                nomeLocal,
                categoria,
                st.regiao,
                st.nome,
                st.uf,
                cidade,
                bairro,
                "",
                latitude,
                longitude,
                decibeis,
                nivelRuido,
                "Perfil acústico não avaliado (local sem cadastro oficial)",
                "Estabelecimento sem cardápio verificado cadastrado"
        );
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
        return criarEstabelecimentoPorCategoriaEGeo(
                idPrefix, nomeBar, "Bar & Restaurante", st, cidade, bairro, latitude, longitude, decibeis, nivelRuido
        );
    }

    /**
     * Carrega exclusivamente os 27 estabelecimentos REAIS e VERIFICADOS nas 5 regiões do Brasil,
     * com endereços reais, coordenadas reais, pratos reais publicados por cada casa e zero chaves Pix falsas.
     */
    public static List<Estabelecimento> carregarEstabelecimentosBase() {
        List<Estabelecimento> lista = new ArrayList<Estabelecimento>();

        // =========================================================================
        // PERNAMBUCO — SÃO LOURENÇO DA MATA (4 estabelecimentos reais verificados)
        // =========================================================================

        // 1. Terraço Restaurante (São Lourenço da Mata - PE)
        Estabelecimento terracoSlm = new Estabelecimento(
                "real_slm_terraco",
                "Terraço Restaurante",
                "Restaurantes, Bistrôs e Self-Service",
                "Nordeste", "Pernambuco", "PE", "São Lourenço da Mata", "Muribara (próximo à Arena de Pernambuco)",
                "",
                -8.0218, -35.0086, 58, "Baixo (Confortável)",
                "Ambiente amplo com música ambiente moderada",
                "Endereço real: Região de Muribara, São Lourenço da Mata - PE. Preços de referência."
        );
        terracoSlm.cardapio.add(new ItemCardapio("tslm_galeto", "Galeto Completo na Brasa (Arroz, Feijão, Fritas, Vinagrete e Farofa)", "Prato Principal", 7800, "galeto", "brasa", "frango"));
        terracoSlm.cardapio.add(new ItemCardapio("tslm_parmegiana", "Parmegiana de Carne com Macarrão ao Molho de Tomate e Purê", "Prato Principal", 6900, "parmegiana", "carne", "macarrao"));
        terracoSlm.cardapio.add(new ItemCardapio("tslm_carnesol", "Carne de Sol na Nata com Macaxeira", "Prato Regional", 6500, "carne de sol", "nata", "macaxeira"));
        terracoSlm.cardapio.add(new ItemCardapio("tslm_charque", "Charque na Brasa com Acompanhamentos", "Prato Regional", 6200, "charque", "brasa"));
        terracoSlm.cardapio.add(new ItemCardapio("tslm_arrumadinho", "Arrumadinho Regional Completo", "Petisco", 4400, "arrumadinho", "petisco"));
        terracoSlm.cardapio.add(new ItemCardapio("tslm_suco", "Suco Natural da Fruta (Copo)", "Bebida", 1000, "suco", "bebida"));
        lista.add(terracoSlm);

        // 2. Restaurante Bode do Mundinho (São Lourenço da Mata - PE)
        Estabelecimento bodeMundinho = new Estabelecimento(
                "real_slm_bode_mundinho",
                "Restaurante Bode do Mundinho",
                "Churrascarias, Espetinhos e Peixarias",
                "Nordeste", "Pernambuco", "PE", "São Lourenço da Mata", "Margens da BR-408",
                "",
                -8.0045, -35.0274, 60, "Baixo (Confortável)",
                "Salão regional familiar na BR-408",
                "Endereço real: BR-408, São Lourenço da Mata - PE. Preços de referência."
        );
        bodeMundinho.cardapio.add(new ItemCardapio("bmun_bode_assado", "Bode Assado na Brasa com Macaxeira, Feijão Verde e Farofa", "Especialidade de Bode", 7200, "bode", "assado", "brasa"));
        bodeMundinho.cardapio.add(new ItemCardapio("bmun_carne_sol_bode", "Carne de Sol de Bode Completa", "Especialidade de Bode", 7600, "carne de sol", "bode"));
        bodeMundinho.cardapio.add(new ItemCardapio("bmun_cha_bode", "Chã de Bode Grelhada com Arroz e Vinagrete", "Prato Principal", 6800, "cha de bode", "bode"));
        bodeMundinho.cardapio.add(new ItemCardapio("bmun_guisado", "Bode Guisado Tradicional com Pirão", "Prato Regional", 5400, "guisado", "bode", "pirao"));
        bodeMundinho.cardapio.add(new ItemCardapio("bmun_super_bode", "Super Bode da Casa (Porção para Compartilhar)", "Prato Principal", 8900, "super bode", "bode"));
        bodeMundinho.cardapio.add(new ItemCardapio("bmun_agua", "Água Mineral ou Refrigerante Lata", "Bebida", 750, "agua", "refrigerante"));
        lista.add(bodeMundinho);

        // 3. Bodega Sertaneja (São Lourenço da Mata - PE)
        Estabelecimento bodegaSertaneja = new Estabelecimento(
                "real_slm_bodega_sertaneja",
                "Bodega Sertaneja",
                "Bares, Botecos e Petiscarias",
                "Nordeste", "Pernambuco", "PE", "São Lourenço da Mata", "Centro",
                "",
                -8.0029, -35.0195, 57, "Baixo (Confortável)",
                "Ambiente rústico e familiar de culinária sertaneja",
                "Endereço real: Região central de São Lourenço da Mata - PE. Preços de referência."
        );
        bodegaSertaneja.cardapio.add(new ItemCardapio("bser_buchada", "Buchada de Bode Tradicional Sertaneja", "Prato Regional", 5800, "buchada", "bode"));
        bodegaSertaneja.cardapio.add(new ItemCardapio("bser_cabidela", "Galinha à Cabidela Caseira com Pirão", "Prato Principal", 5200, "galinha", "cabidela"));
        bodegaSertaneja.cardapio.add(new ItemCardapio("bser_carnesol", "Carne de Sol com Queijo Coalho e Macaxeira Frita", "Prato Principal", 6400, "carne de sol", "queijo", "macaxeira"));
        bodegaSertaneja.cardapio.add(new ItemCardapio("bser_baiao", "Baião de Dois Sertanejo", "Prato Regional", 4200, "baiao", "dois"));
        bodegaSertaneja.cardapio.add(new ItemCardapio("bser_caldinho", "Caldinho Regional da Casa", "Entrada", 1400, "caldinho", "entrada"));
        bodegaSertaneja.cardapio.add(new ItemCardapio("bser_cajuina", "Cajuína ou Suco Regional Gelado", "Bebida", 950, "cajuina", "suco"));
        lista.add(bodegaSertaneja);

        // 4. Almirante Restaurante, Pizzaria & Bar (São Lourenço da Mata - PE)
        Estabelecimento almiranteSlm = new Estabelecimento(
                "real_slm_almirante",
                "Almirante Restaurante, Pizzaria & Bar",
                "Pizzarias, Hamburguerias e Lanchonetes",
                "Nordeste", "Pernambuco", "PE", "São Lourenço da Mata", "Centro (Rua Almirante Tamandaré, 194)",
                "",
                -8.0018, -35.0184, 62, "Médio (Agradável)",
                "Restaurante, pizzaria e bar tradicional no Centro",
                "Endereço real: Rua Almirante Tamandaré, 194 - Centro, São Lourenço da Mata - PE. Preços de referência."
        );
        almiranteSlm.cardapio.add(new ItemCardapio("alm_pizza_calabresa", "Pizza Grande Calabresa com Cebola", "Pizzaria", 5400, "pizza", "calabresa"));
        almiranteSlm.cardapio.add(new ItemCardapio("alm_pizza_frango", "Pizza Grande Frango com Catupiry", "Pizzaria", 5600, "pizza", "frango", "catupiry"));
        almiranteSlm.cardapio.add(new ItemCardapio("alm_pizza_portuguesa", "Pizza Grande Portuguesa", "Pizzaria", 5800, "pizza", "portuguesa"));
        almiranteSlm.cardapio.add(new ItemCardapio("alm_petisco_fritas", "Porção de Batata Frita com Carne de Sol", "Petisco", 3800, "batata", "carne de sol"));
        almiranteSlm.cardapio.add(new ItemCardapio("alm_chope", "Cerveja Gelada ou Chope", "Bebida", 1200, "cerveja", "chope"));
        almiranteSlm.cardapio.add(new ItemCardapio("alm_refri", "Refrigerante Lata Gelado", "Bebida", 750, "refrigerante", "lata"));
        lista.add(almiranteSlm);

        // =========================================================================
        // PERNAMBUCO — RECIFE (9 estabelecimentos reais verificados)
        // =========================================================================

        // 5. Restaurante Leite (Recife - PE — fundado em 1882)
        Estabelecimento restLeite = new Estabelecimento(
                "real_rec_restaurante_leite",
                "Restaurante Leite",
                "Restaurantes, Bistrôs e Self-Service",
                "Nordeste", "Pernambuco", "PE", "Recife", "Santo Antônio (Praça Joaquim Nabuco, 147)",
                "",
                -8.0631, -34.8794, 52, "Muito Baixo (Silencioso)",
                "Salão histórico climatizado com piano acústico suave",
                "Endereço real: Praça Joaquim Nabuco, 147 - Santo Antônio, Recife - PE. Preços de referência."
        );
        restLeite.cardapio.add(new ItemCardapio("leite_bolinho", "Bolinho de Bacalhau Tradicional", "Entrada", 3400, "bolinho", "bacalhau"));
        restLeite.cardapio.add(new ItemCardapio("leite_bacalhau", "Bacalhau à Manoel Leite no Azeite com Batatas e Pimentões", "Prato Principal", 14800, "bacalhau", "manoel leite"));
        restLeite.cardapio.add(new ItemCardapio("leite_camarao", "Arroz de Camarão à Portuguesa", "Prato Principal", 11800, "arroz", "camarao", "portuguesa"));
        restLeite.cardapio.add(new ItemCardapio("leite_executivo", "Menu Executivo da Casa (Entrada e Prato Principal)", "Almoço", 8500, "executivo", "almoco"));
        restLeite.cardapio.add(new ItemCardapio("leite_cartola", "Cartola Pernambucana Clássica (Banana, Queijo Coalho e Canela)", "Sobremesa", 2600, "cartola", "sobremesa"));
        restLeite.cardapio.add(new ItemCardapio("leite_suco", "Suco Natural de Laranja", "Bebida", 1200, "suco", "laranja"));
        lista.add(restLeite);

        // 6. Bar Central (Recife - PE)
        Estabelecimento barCentral = new Estabelecimento(
                "real_rec_bar_central",
                "Bar Central",
                "Bares, Botecos e Petiscarias",
                "Nordeste", "Pernambuco", "PE", "Recife", "Santo Amaro (Rua Mamede Simões, 144)",
                "",
                -8.0539, -34.8856, 72, "Animado (Com Som)",
                "Trilha sonora em radiola de fichas e clima boêmio",
                "Endereço real: Rua Mamede Simões, 144 - Santo Amaro, Recife - PE. Preços de referência."
        );
        barCentral.cardapio.add(new ItemCardapio("bcent_falafel", "Faláfel Artesanal com Molho Tahine", "Entrada", 2900, "falafel", "arabe"));
        barCentral.cardapio.add(new ItemCardapio("bcent_homus", "Homus e Babaganuche com Pão Sírio", "Entrada", 3200, "homus", "babaganuche"));
        barCentral.cardapio.add(new ItemCardapio("bcent_samosa", "Samosas e Vareniques da Casa", "Petisco", 3400, "samosa", "varenique"));
        barCentral.cardapio.add(new ItemCardapio("bcent_arrumadinho", "Arrumadinho do Central", "Prato Principal", 4800, "arrumadinho", "charque"));
        barCentral.cardapio.add(new ItemCardapio("bcent_file", "Filé com Fritas no Prato", "Prato Principal", 5900, "file", "fritas"));
        barCentral.cardapio.add(new ItemCardapio("bcent_chope", "Chope Gelado 300ml", "Bebida", 1100, "chope", "chopp", "cerveja"));
        barCentral.cardapio.add(new ItemCardapio("bcent_caipirinha", "Caipirinha de Frutas Regionais", "Drinks", 2200, "caipirinha", "drink"));
        lista.add(barCentral);

        // 7. Entre Amigos o Bode (Recife - PE)
        Estabelecimento entreAmigos = new Estabelecimento(
                "real_rec_entre_amigos_bode",
                "Entre Amigos o Bode",
                "Churrascarias, Espetinhos e Peixarias",
                "Nordeste", "Pernambuco", "PE", "Recife", "Boa Viagem (Rua Marquês de Valença, 50)",
                "",
                -8.1225, -34.9016, 62, "Baixo (Confortável)",
                "Salão amplo climatizado para famílias e grupos",
                "Endereço real: Rua Marquês de Valença, 50 - Boa Viagem, Recife - PE. Preços de referência."
        );
        entreAmigos.cardapio.add(new ItemCardapio("eam_pernil_bode", "Pernil Baby Bode com Farofa de Cenoura e Pirão de Queijo", "Prato Principal", 12900, "pernil", "bode", "pirao"));
        entreAmigos.cardapio.add(new ItemCardapio("eam_costelinha", "Costelinha de Bode na Brasa", "Churrasco Regional", 8400, "costelinha", "bode"));
        entreAmigos.cardapio.add(new ItemCardapio("eam_carne_sol_bode", "Carne de Sol de Bode Acebolada", "Prato Principal", 8200, "carne de sol", "bode"));
        entreAmigos.cardapio.add(new ItemCardapio("eam_torresmo", "Torresmo de Panceta Suína com Goiabada Picante", "Petisco", 4600, "torresmo", "panceta", "goiabada"));
        entreAmigos.cardapio.add(new ItemCardapio("eam_caldinho_bode", "Caldinho de Bode ou Feijoada", "Entrada", 1600, "caldinho", "bode", "feijoada"));
        entreAmigos.cardapio.add(new ItemCardapio("eam_caldinho_camarao", "Caldinho de Camarão da Casa", "Entrada", 1800, "caldinho", "camarao"));
        lista.add(entreAmigos);

        // 8. Parraxaxá (Recife - PE)
        Estabelecimento parraxaxa = new Estabelecimento(
                "real_rec_parraxaxa",
                "Parraxaxá",
                "Restaurantes, Bistrôs e Self-Service",
                "Nordeste", "Pernambuco", "PE", "Recife", "Boa Viagem (Av. Fernando Simões Barbosa, 1200)",
                "",
                -8.1173, -34.9046, 58, "Baixo (Confortável)",
                "Restaurante temático nordestino com som regional suave",
                "Endereço real: Av. Fernando Simões Barbosa, 1200 - Boa Viagem, Recife - PE. Preços de referência."
        );
        parraxaxa.cardapio.add(new ItemCardapio("par_caldinho", "Caldinho de Feijão Regional", "Entrada", 1550, "caldinho", "feijao"));
        parraxaxa.cardapio.add(new ItemCardapio("par_carnesol", "Carne de Sol Desfiada com Macaxeira e Queijo Coalho", "Prato Regional", 4600, "carne de sol", "macaxeira", "queijo"));
        parraxaxa.cardapio.add(new ItemCardapio("par_escondidinho", "Escondidinho Nordestino de Macaxeira", "Prato Principal", 3850, "escondidinho", "macaxeira"));
        parraxaxa.cardapio.add(new ItemCardapio("par_tapioca", "Tapioca Recheada de Carne de Sol na Nata", "Tapiocaria", 2450, "tapioca", "carne de sol"));
        parraxaxa.cardapio.add(new ItemCardapio("par_cuscuz", "Cuscuz Recheado com Queijo do Reino", "Regional", 2200, "cuscuz", "queijo"));
        parraxaxa.cardapio.add(new ItemCardapio("par_bolo_rolo", "Bolo de Rolo Pernambucano (Fatia)", "Sobremesa", 1500, "bolo de rolo", "sobremesa"));
        lista.add(parraxaxa);

        // 9. Bode do Nô (Recife - PE — fundado em 1991)
        Estabelecimento bodeDoNo = new Estabelecimento(
                "real_rec_bode_do_no",
                "Bode do Nô",
                "Bares, Botecos e Petiscarias",
                "Nordeste", "Pernambuco", "PE", "Recife", "Boa Viagem (Rua Dr. João Guilherme Pontes Sobrinho, 245)",
                "",
                -8.1208, -34.9032, 61, "Baixo (Confortável)",
                "Salão regional tradicional de Pernambuco",
                "Endereço real: Rua Dr. João Guilherme Pontes Sobrinho, 245 - Boa Viagem, Recife - PE. Preços de referência."
        );
        bodeDoNo.cardapio.add(new ItemCardapio("bno_buchada", "Buchada de Bode na Panela de Barro", "Prato Regional", 6800, "buchada", "bode"));
        bodeDoNo.cardapio.add(new ItemCardapio("bno_carne_matuta", "Carne de Sol Matuta na Chapa com Queijo Coalho e Cebola", "Prato Principal", 7900, "carne de sol", "matuta", "queijo"));
        bodeDoNo.cardapio.add(new ItemCardapio("bno_maminha", "Maminha Matuta com Feijão de Corda e Fava", "Prato Principal", 8200, "maminha", "feijao", "fava"));
        bodeDoNo.cardapio.add(new ItemCardapio("bno_cupim", "Cupim na Nata com Macaxeira Frita", "Prato Principal", 8400, "cupim", "nata", "macaxeira"));
        bodeDoNo.cardapio.add(new ItemCardapio("bno_cabidela", "Galinha à Cabidela Tradicional", "Prato Regional", 6600, "galinha", "cabidela"));
        bodeDoNo.cardapio.add(new ItemCardapio("bno_guisado", "Guisado de Bode com Farofa de Manteiga", "Prato Regional", 6900, "guisado", "bode"));
        lista.add(bodeDoNo);

        // 10. São Pedro Restaurante (Recife - PE)
        Estabelecimento saoPedro = new Estabelecimento(
                "real_rec_sao_pedro",
                "São Pedro Restaurante",
                "Churrascarias, Espetinhos e Peixarias",
                "Nordeste", "Pernambuco", "PE", "Recife", "São José (Pátio de São Pedro, 33)",
                "",
                -8.0659, -34.8789, 56, "Baixo (Confortável)",
                "Casarão histórico no Pátio de São Pedro com foco em frutos do mar",
                "Endereço real: Pátio de São Pedro, 33 - São José, Recife - PE. Preços de referência."
        );
        saoPedro.cardapio.add(new ItemCardapio("sped_caranguejo", "Arroz de Caranguejo com Patolas Empanadas Crocantes", "Frutos do Mar", 7900, "arroz", "caranguejo"));
        saoPedro.cardapio.add(new ItemCardapio("sped_sururu", "Sururu Defumado com Batata-Doce em Conserva e Pães da Casa", "Entrada", 4200, "sururu", "entrada"));
        saoPedro.cardapio.add(new ItemCardapio("sped_baiao_peixe", "Baião de Peixe (Arroz Vermelho, Feijão Verde, Nata e Peixe)", "Peixaria", 8400, "baiao", "peixe"));
        saoPedro.cardapio.add(new ItemCardapio("sped_tartar", "Tartar de Peixe Fresco com Cajuína", "Entrada", 4600, "tartar", "peixe", "cajuina"));
        saoPedro.cardapio.add(new ItemCardapio("sped_caldeirada", "Caldeirada Pernambucana de Pescados Frescos", "Peixaria", 9200, "caldeirada", "peixe"));
        saoPedro.cardapio.add(new ItemCardapio("sped_drink", "Drink Autoral Raizeiro ou Craveiro", "Drinks", 3200, "drink", "raizeiro"));
        lista.add(saoPedro);

        // 11. Pizzaria Atlântico (Recife - PE)
        Estabelecimento pizzariaAtlantico = new Estabelecimento(
                "real_rec_pizzaria_atlantico",
                "Pizzaria Atlântico",
                "Pizzarias, Hamburguerias e Lanchonetes",
                "Nordeste", "Pernambuco", "PE", "Recife", "Graças (Av. Rui Barbosa, 500)",
                "",
                -8.0462, -34.9001, 59, "Baixo (Confortável)",
                "Pizzaria e restaurante tradicional nas Graças",
                "Endereço real: Av. Rui Barbosa, 500 - Graças, Recife - PE. Preços de referência."
        );
        pizzariaAtlantico.cardapio.add(new ItemCardapio("atl_calabresa", "Pizza Grande Calabresa Tradicional", "Pizzaria", 6200, "pizza", "calabresa"));
        pizzariaAtlantico.cardapio.add(new ItemCardapio("atl_marguerita", "Pizza Grande Marguerita", "Pizzaria", 5900, "pizza", "marguerita"));
        pizzariaAtlantico.cardapio.add(new ItemCardapio("atl_frango_cubana", "Frango à Cubana Completo", "Prato Principal", 5800, "frango", "cubana"));
        pizzariaAtlantico.cardapio.add(new ItemCardapio("atl_frango_parmegiana", "Frango à Parmegiana com Acompanhamentos", "Prato Principal", 6100, "frango", "parmegiana"));
        pizzariaAtlantico.cardapio.add(new ItemCardapio("atl_frango_delicia", "Frango à Delícia da Casa", "Prato Principal", 5900, "frango", "delicia"));
        pizzariaAtlantico.cardapio.add(new ItemCardapio("atl_carne_sol", "Carne de Sol na Chapa com Feijão-Macassar, Macaxeira e Farofa", "Prato Principal", 7400, "carne de sol", "chapa"));
        lista.add(pizzariaAtlantico);

        // 12. Casa dos Frios (Recife - PE)
        Estabelecimento casaDosFrios = new Estabelecimento(
                "real_rec_casa_dos_frios",
                "Casa dos Frios",
                "Padarias, Cafeterias e Confeitarias",
                "Nordeste", "Pernambuco", "PE", "Recife", "Graças (Av. Rui Barbosa, 412)",
                "",
                -8.0471, -34.8995, 50, "Muito Baixo (Silencioso)",
                "Empório, padaria fina, confeitaria e rotisseria tradicional",
                "Endereço real: Av. Rui Barbosa, 412 - Graças, Recife - PE. Preços de referência."
        );
        casaDosFrios.cardapio.add(new ItemCardapio("cdf_bolo_rolo", "Bolo de Rolo Tradicional Casa dos Frios (Goiabada)", "Confeitaria", 3900, "bolo de rolo", "goiabada"));
        casaDosFrios.cardapio.add(new ItemCardapio("cdf_souza_leao", "Bolo Souza Leão Tradicional Pernambucano", "Confeitaria", 4200, "souza leao", "bolo"));
        casaDosFrios.cardapio.add(new ItemCardapio("cdf_biscoito_queijo", "Biscoito de Queijo Parmesão Tradicional", "Padaria", 2400, "biscoito", "queijo", "parmesao"));
        casaDosFrios.cardapio.add(new ItemCardapio("cdf_bobo", "Bobó de Camarão da Rotisseria", "Rotisseria", 5400, "bobo", "camarao"));
        casaDosFrios.cardapio.add(new ItemCardapio("cdf_camarao_beatriz", "Camarão à Beatriz", "Rotisseria", 6200, "camarao", "beatriz"));
        casaDosFrios.cardapio.add(new ItemCardapio("cdf_polvo_coco", "Polvo ao Coco Pernambucano", "Rotisseria", 6800, "polvo", "coco"));
        lista.add(casaDosFrios);

        // 13. FriSabor (Recife - PE — fundada em 1957)
        Estabelecimento frisabor = new Estabelecimento(
                "real_rec_frisabor",
                "FriSabor",
                "Sorveterias, Açaí, Docerias e Tapiocarias",
                "Nordeste", "Pernambuco", "PE", "Recife", "Casa Forte (Praça de Casa Forte, 409)",
                "",
                -8.0342, -34.9182, 53, "Baixo (Confortável)",
                "Sorveteria tradicional pernambucana desde 1957",
                "Endereço real: Praça de Casa Forte, 409 - Casa Forte, Recife - PE. Preços de referência."
        );
        frisabor.cardapio.add(new ItemCardapio("fri_sorvete_frutas", "Sorvete Artesanal 2 Bolas (Cajá, Mangaba ou Delícia de Abacaxi)", "Sorveteria", 1900, "sorvete", "caja", "mangaba"));
        frisabor.cardapio.add(new ItemCardapio("fri_amor_perfeito", "Sorvete Clássico Amor Perfeito ou Chocolate Belga", "Sorveteria", 1900, "sorvete", "amor perfeito", "chocolate"));
        frisabor.cardapio.add(new ItemCardapio("fri_fricai", "Friçaí na Tigela (Açaí da FriSabor)", "Açaí", 2400, "fricai", "acai"));
        frisabor.cardapio.add(new ItemCardapio("fri_milkshake", "Milkshake Cremoso de Ovomaltine ou Oreo", "Bebida Gelada", 2300, "milkshake", "ovomaltine", "oreo"));
        frisabor.cardapio.add(new ItemCardapio("fri_brownie", "Brownie Docecleta com Bola de Sorvete", "Sobremesa", 2600, "brownie", "sorvete"));
        frisabor.cardapio.add(new ItemCardapio("fri_sundae", "FriSundae ou FriGateau Especial", "Taças", 2500, "sundae", "frigateau"));
        lista.add(frisabor);

        // =========================================================================
        // PERNAMBUCO — OLINDA E CARUARU (3 estabelecimentos reais verificados)
        // =========================================================================

        // 14. Oficina do Sabor (Olinda - PE)
        Estabelecimento oficinaSabor = new Estabelecimento(
                "real_oli_oficina_do_sabor",
                "Oficina do Sabor",
                "Restaurantes, Bistrôs e Self-Service",
                "Nordeste", "Pernambuco", "PE", "Olinda", "Cidade Alta (Rua do Amparo, 335)",
                "",
                -8.0152, -34.8531, 55, "Baixo (Confortável)",
                "Restaurante premiado do Chef César Santos no Sítio Histórico",
                "Endereço real: Rua do Amparo, 335 - Cidade Alta, Olinda - PE. Preços de referência."
        );
        oficinaSabor.cardapio.add(new ItemCardapio("ofi_jerimum_camarao", "Jerimum Recheado com Camarão e Lagostim ao Molho de Maracujá (2 pessoas)", "Prato Principal", 17900, "jerimum", "camarao", "lagostim"));
        oficinaSabor.cardapio.add(new ItemCardapio("ofi_jerimum_charque", "Jerimum Recheado com Charque ao Coco (2 pessoas)", "Prato Regional", 8900, "jerimum", "charque"));
        oficinaSabor.cardapio.add(new ItemCardapio("ofi_baiao_mar", "Baião de Dois do Mar (Camarão, Lagostim, Peixe e Polvo - 2 pessoas)", "Frutos do Mar", 19400, "baiao", "mar", "polvo"));
        oficinaSabor.cardapio.add(new ItemCardapio("ofi_moqueca", "Moqueca de Peixe e Camarão com Frutas e Verduras (2 pessoas)", "Frutos do Mar", 15200, "moqueca", "peixe", "camarao"));
        oficinaSabor.cardapio.add(new ItemCardapio("ofi_bolinho_charque", "Bolinhos de Charque com Macaxeira (Entrada)", "Entrada", 5400, "bolinho", "charque"));
        oficinaSabor.cardapio.add(new ItemCardapio("ofi_baba_moca", "Baba de Moça com Quero Mais Neguinho (Sorvete de Tapioca e Cocada)", "Sobremesa", 2400, "baba de moca", "cocada", "sobremesa"));
        lista.add(oficinaSabor);

        // 15. Patuá Delícias do Mar (Olinda - PE)
        Estabelecimento patuaOlinda = new Estabelecimento(
                "real_oli_patua",
                "Patuá Delícias do Mar",
                "Churrascarias, Espetinhos e Peixarias",
                "Nordeste", "Pernambuco", "PE", "Olinda", "Ribeira (Rua Bernardo Vieira de Melo)",
                "",
                -8.0169, -34.8508, 56, "Baixo (Confortável)",
                "Casarão acolhedor no Sítio Histórico de Olinda",
                "Endereço real: Rua Bernardo Vieira de Melo, Ribeira - Olinda - PE. Preços de referência."
        );
        patuaOlinda.cardapio.add(new ItemCardapio("pat_aue_oya", "Auê-Oyá (Arroz de Frutos do Mar ao Leite de Coco Natural)", "Frutos do Mar", 13800, "aue oya", "frutos do mar", "arroz"));
        patuaOlinda.cardapio.add(new ItemCardapio("pat_filetino", "Filetino do Patuá (Cubos de Filé Mignon na Manteiga de Garrafa)", "Prato Principal", 8900, "filetino", "file", "manteiga"));
        patuaOlinda.cardapio.add(new ItemCardapio("pat_pasteis", "Pastéis de Queijo Coalho e Charque com Molho Picante", "Entrada", 3800, "pastel", "charque", "queijo"));
        patuaOlinda.cardapio.add(new ItemCardapio("pat_fritada", "Fritada de Bacalhau Tradicional", "Entrada", 4600, "fritada", "bacalhau"));
        patuaOlinda.cardapio.add(new ItemCardapio("pat_cocada", "Cocada Mole com Sorvete de Tapioca", "Sobremesa", 2600, "cocada", "tapioca", "sobremesa"));
        patuaOlinda.cardapio.add(new ItemCardapio("pat_cartola", "Cartola Tradicional do Patuá", "Sobremesa", 2500, "cartola", "sobremesa"));
        lista.add(patuaOlinda);

        // 16. Bode Assado do Luciano (Caruaru - PE)
        Estabelecimento bodeLuciano = new Estabelecimento(
                "real_car_bode_luciano",
                "Bode Assado do Luciano",
                "Churrascarias, Espetinhos e Peixarias",
                "Nordeste", "Pernambuco", "PE", "Caruaru", "Alto do Moura (Rua Mestre Vitalino, 511)",
                "",
                -8.2846, -36.0138, 60, "Baixo (Confortável)",
                "Restaurante clássico do polo gastronômico do Alto do Moura",
                "Endereço real: Rua Mestre Vitalino, 511 - Alto do Moura, Caruaru - PE. Preços de referência."
        );
        bodeLuciano.cardapio.add(new ItemCardapio("bluc_bode_osso", "Bode Assado com Osso (Arroz, Feijão-Verde, Vinagrete e Farofa)", "Churrasco Regional", 7400, "bode", "assado"));
        bodeLuciano.cardapio.add(new ItemCardapio("bluc_carne_nata", "Carne de Sol na Nata do Agreste", "Prato Regional", 6900, "carne de sol", "nata"));
        bodeLuciano.cardapio.add(new ItemCardapio("bluc_maminha", "Maminha na Brasa Completa", "Churrasco", 7200, "maminha", "brasa"));
        bodeLuciano.cardapio.add(new ItemCardapio("bluc_picanha", "Picanha Argentina na Brasa", "Churrasco", 9800, "picanha", "argentina"));
        bodeLuciano.cardapio.add(new ItemCardapio("bluc_sarapatel", "Sarapatel Tradicional do Alto do Moura", "Entrada", 3400, "sarapatel", "regional"));
        bodeLuciano.cardapio.add(new ItemCardapio("bluc_macaxeira", "Macaxeira Frita com Manteiga de Garrafa", "Acompanhamento", 2200, "macaxeira", "frita"));
        lista.add(bodeLuciano);

        // =========================================================================
        // NORDESTE — PARAÍBA E BAHIA (2 estabelecimentos reais verificados)
        // =========================================================================

        // 17. Mangai (João Pessoa - PB)
        Estabelecimento mangaiJp = new Estabelecimento(
                "real_pb_mangai",
                "Mangai",
                "Restaurantes, Bistrôs e Self-Service",
                "Nordeste", "Paraíba", "PB", "João Pessoa", "Manaíra (Av. Gen. Edson Ramalho, 696)",
                "",
                -7.1051, -34.8329, 60, "Baixo (Confortável)",
                "Restaurante tradicional de culinária nordestina em Manaíra",
                "Endereço real: Av. Gen. Edson Ramalho, 696 - Manaíra, João Pessoa - PB. Preços de referência."
        );
        mangaiJp.cardapio.add(new ItemCardapio("mng_carnesol", "Carne de Sol com Nata e Macaxeira", "Prato Regional", 5600, "carne de sol", "nata"));
        mangaiJp.cardapio.add(new ItemCardapio("mng_rubacao", "Rubacão Paraibano (Arroz, Feijão Verde, Queijo Coalho e Charque)", "Prato Regional", 4800, "rubacao", "charque"));
        mangaiJp.cardapio.add(new ItemCardapio("mng_lasanha", "Lasanha de Macaxeira com Carne de Sol", "Prato Principal", 5200, "lasanha", "macaxeira"));
        mangaiJp.cardapio.add(new ItemCardapio("mng_pernil", "Pernil de Bode Assado com Arroz de Leite", "Prato Principal", 6400, "pernil", "bode", "arroz de leite"));
        mangaiJp.cardapio.add(new ItemCardapio("mng_pacoca", "Paçoca de Carne de Sol Artesanal", "Entrada", 2800, "pacoca", "carne de sol"));
        mangaiJp.cardapio.add(new ItemCardapio("mng_pao_macaxeira", "Pão de Macaxeira e Tapioca Recheada da Casa", "Padaria Regional", 1900, "pao", "macaxeira", "tapioca"));
        lista.add(mangaiJp);

        // 18. Casa de Tereza (Salvador - BA)
        Estabelecimento casaTereza = new Estabelecimento(
                "real_ba_casa_de_tereza",
                "Casa de Tereza",
                "Restaurantes, Bistrôs e Self-Service",
                "Nordeste", "Bahia", "BA", "Salvador", "Rio Vermelho (Rua Odilon Santos, 45)",
                "",
                -13.0135, -38.4902, 57, "Baixo (Confortável)",
                "Restaurante cultural da Chef Tereza Paim no Rio Vermelho",
                "Endereço real: Rua Odilon Santos, 45 - Rio Vermelho, Salvador - BA. Preços de referência."
        );
        casaTereza.cardapio.add(new ItemCardapio("ter_moqueca", "Moqueca Baiana Tradicional de Peixe no Dendê", "Culinária Baiana", 11800, "moqueca", "peixe", "baiana"));
        casaTereza.cardapio.add(new ItemCardapio("ter_moqueca_mista", "Moqueca Mista de Peixe e Camarão", "Culinária Baiana", 13600, "moqueca", "camarao"));
        casaTereza.cardapio.add(new ItemCardapio("ter_polenta", "Polenta do Mar com Ragu do Sertão", "Prato Autoral", 8900, "polenta", "mar", "ragu"));
        casaTereza.cardapio.add(new ItemCardapio("ter_feijoada", "Feijoada Completa Baiana", "Prato Principal", 8400, "feijoada", "completa"));
        casaTereza.cardapio.add(new ItemCardapio("ter_cacau", "Cacau com Dengo (Sobremesa Regional da Chef)", "Sobremesa", 3200, "cacau", "sobremesa"));
        lista.add(casaTereza);

        // =========================================================================
        // SUDESTE — SÃO PAULO, RIO DE JANEIRO E BELO HORIZONTE (5 locais reais)
        // =========================================================================

        // 19. Bar Brahma (São Paulo - SP)
        Estabelecimento barBrahma = new Estabelecimento(
                "real_sp_bar_brahma",
                "Bar Brahma",
                "Bares, Botecos e Petiscarias",
                "Sudeste", "São Paulo", "SP", "São Paulo", "Centro Histórico (Av. São João, 677 - Esquina com Ipiranga)",
                "",
                -23.5427, -46.6396, 78, "Animado (Música ao Vivo)",
                "Samba e MPB ao vivo na esquina da Ipiranga com São João",
                "Endereço real: Av. São João, 677 - Centro, São Paulo - SP. Preços de referência."
        );
        barBrahma.cardapio.add(new ItemCardapio("brh_chopp_claro", "Chopp Brahma Claro (O Tal do Colarinho)", "Choperia", 1390, "chopp", "chope", "claro"));
        barBrahma.cardapio.add(new ItemCardapio("brh_chopp_black", "Chopp Brahma Black Cremoso", "Choperia", 1590, "chopp", "black"));
        barBrahma.cardapio.add(new ItemCardapio("brh_caneca", "Caneca de Chopp Brahma 600ml", "Choperia", 3390, "caneca", "chopp"));
        barBrahma.cardapio.add(new ItemCardapio("brh_cupim", "Cupim Assado Executivo da Casa", "Prato Principal", 5900, "cupim", "executivo"));
        barBrahma.cardapio.add(new ItemCardapio("brh_galeto", "Galeto do Dia com Acompanhamentos", "Prato Principal", 5200, "galeto", "frango"));
        lista.add(barBrahma);

        // 20. Bar e Lanches Estadão (São Paulo - SP — 24 horas)
        Estabelecimento estadaoSp = new Estabelecimento(
                "real_sp_estadao",
                "Bar e Lanches Estadão",
                "Pizzarias, Hamburguerias e Lanchonetes",
                "Sudeste", "São Paulo", "SP", "São Paulo", "Centro Histórico (Viaduto Nove de Julho, 193)",
                "",
                -23.5478, -46.6416, 65, "Médio (Agradável)",
                "Lanchonete e bar histórico 24 horas no Centro de São Paulo",
                "Endereço real: Viaduto Nove de Julho, 193 - Centro, São Paulo - SP. Preços de referência."
        );
        estadaoSp.cardapio.add(new ItemCardapio("est_pernil", "Sanduíche de Pernil Tradicional com Vinagrete e Queijo no Pão Francês", "Lanche", 3400, "pernil", "sanduiche"));
        estadaoSp.cardapio.add(new ItemCardapio("est_mortadela", "Lanche de Mortadela na Chapa", "Lanche", 2800, "mortadela", "lanche"));
        estadaoSp.cardapio.add(new ItemCardapio("est_coxacreme", "Coxa-Creme Tradicional do Estadão", "Salgado", 1600, "coxa creme", "salgado"));
        estadaoSp.cardapio.add(new ItemCardapio("est_picadinho", "Picadinho Paulista Completo", "Prato Principal", 4800, "picadinho", "carne"));
        estadaoSp.cardapio.add(new ItemCardapio("est_costela", "Costela Bovina com Arroz, Feijão e Farofa", "Prato Principal", 5400, "costela", "arroz"));
        estadaoSp.cardapio.add(new ItemCardapio("est_parmegiana", "Filé Mignon à Parmegiana com Fritas", "Prato Principal", 6200, "parmegiana", "file"));
        lista.add(estadaoSp);

        // 21. Bar Urca (Rio de Janeiro - RJ)
        Estabelecimento barUrca = new Estabelecimento(
                "real_rj_bar_urca",
                "Bar Urca",
                "Bares, Botecos e Petiscarias",
                "Sudeste", "Rio de Janeiro", "RJ", "Rio de Janeiro", "Urca (Rua Cândido Gaffrée, 205)",
                "",
                -22.9478, -43.1636, 64, "Médio (Agradável)",
                "Tradicional bar carioca de frente para a mureta da Baía de Guanabara",
                "Endereço real: Rua Cândido Gaffrée, 205 - Urca, Rio de Janeiro - RJ. Preços de referência."
        );
        barUrca.cardapio.add(new ItemCardapio("urc_empada_camarao", "Empada de Camarão da Mureta", "Petisco", 1500, "empada", "camarao"));
        barUrca.cardapio.add(new ItemCardapio("urc_empada_siri", "Empada de Siri da Casa", "Petisco", 1500, "empada", "siri"));
        barUrca.cardapio.add(new ItemCardapio("urc_bacalhau", "Bolinho de Bacalhau (Unidade)", "Petisco", 1400, "bolinho", "bacalhau"));
        barUrca.cardapio.add(new ItemCardapio("urc_sardinha", "Sardinha Frita da Barraca", "Petisco", 900, "sardinha", "peixe"));
        barUrca.cardapio.add(new ItemCardapio("urc_moranga", "Camarão na Moranga do Salão (2 a 3 pessoas)", "Frutos do Mar", 28500, "camarao", "moranga"));
        barUrca.cardapio.add(new ItemCardapio("urc_chopp", "Chopp Brahma Gelado 300ml", "Bebida", 1100, "chopp", "chope"));
        lista.add(barUrca);

        // 22. Café Lamas (Rio de Janeiro - RJ — fundado em 1874)
        Estabelecimento cafeLamas = new Estabelecimento(
                "real_rj_cafe_lamas",
                "Café Lamas",
                "Restaurantes, Bistrôs e Self-Service",
                "Sudeste", "Rio de Janeiro", "RJ", "Rio de Janeiro", "Flamengo (Rua Marquês de Abrantes, 18)",
                "",
                -22.9327, -43.1774, 58, "Baixo (Confortável)",
                "Restaurante tradicional fundado em 1874 no Flamengo",
                "Endereço real: Rua Marquês de Abrantes, 18 - Flamengo, Rio de Janeiro - RJ. Preços de referência."
        );
        cafeLamas.cardapio.add(new ItemCardapio("lam_oswaldo", "Filé Mignon à Oswaldo Aranha (Alho Frito, Batatas Portuguesas e Arroz)", "Prato Principal", 9800, "oswaldo aranha", "file"));
        cafeLamas.cardapio.add(new ItemCardapio("lam_francesa", "Filé à Milanesa à Francesa (Batata Palha, Presunto e Ervilhas)", "Prato Principal", 9600, "milanesa", "francesa", "file"));
        cafeLamas.cardapio.add(new ItemCardapio("lam_parmegiana", "Filé à Parmegiana do Lamas", "Prato Principal", 9400, "parmegiana", "file"));
        cafeLamas.cardapio.add(new ItemCardapio("lam_bacalhau", "Bacalhau à Gomes de Sá", "Prato Principal", 12400, "bacalhau", "gomes de sa"));
        cafeLamas.cardapio.add(new ItemCardapio("lam_profiteroles", "Profiteroles Clássico com Calda de Chocolate", "Sobremesa", 2800, "profiteroles", "sobremesa"));
        lista.add(cafeLamas);

        // 23. Café Palhares (Belo Horizonte - MG — fundado em 1938)
        Estabelecimento cafePalhares = new Estabelecimento(
                "real_mg_cafe_palhares",
                "Café Palhares",
                "Bares, Botecos e Petiscarias",
                "Sudeste", "Minas Gerais", "MG", "Belo Horizonte", "Centro (Rua dos Tupinambás, 638)",
                "",
                -19.9182, -43.9398, 63, "Médio (Agradável)",
                "Tradicional boteco mineiro fundado em 1938, berço do KAOL",
                "Endereço real: Rua dos Tupinambás, 638 - Centro, Belo Horizonte - MG. Preços de referência."
        );
        cafePalhares.cardapio.add(new ItemCardapio("pal_kaol_linguica", "KAOL Tradicional com Linguiça (Arroz, Farofa, Couve, Ovo e Torresmo)", "Prato Típico", 2800, "kaol", "linguica"));
        cafePalhares.cardapio.add(new ItemCardapio("pal_kaol_carne", "KAOL com Carne Cozida e Molho da Casa", "Prato Típico", 2900, "kaol", "carne"));
        cafePalhares.cardapio.add(new ItemCardapio("pal_kaol_lingua", "KAOL com Língua de Boi ao Molho", "Prato Típico", 2900, "kaol", "lingua"));
        cafePalhares.cardapio.add(new ItemCardapio("pal_kaol_dobradinha", "KAOL com Dobradinha Mineira", "Prato Típico", 2900, "kaol", "dobradinha"));
        cafePalhares.cardapio.add(new ItemCardapio("pal_kaol_pernil", "KAOL Especial com Pernil Assado", "Prato Típico", 3400, "kaol", "pernil"));
        lista.add(cafePalhares);

        // =========================================================================
        // SUL — PORTO ALEGRE (2 estabelecimentos reais verificados)
        // =========================================================================

        // 24. Gambrinus (Porto Alegre - RS — fundado em 1889 no Mercado Público)
        Estabelecimento gambrinusPoa = new Estabelecimento(
                "real_rs_gambrinus",
                "Gambrinus",
                "Mercados Gastronômicos, Quiosques e Bistrôs Culturais",
                "Sul", "Rio Grande do Sul", "RS", "Porto Alegre", "Centro Histórico (Mercado Público, Loja 85)",
                "",
                -30.0277, -51.2279, 59, "Baixo (Confortável)",
                "Restaurante mais antigo do RS (1889), dentro do Mercado Público",
                "Endereço real: Largo Glênio Péres, 1 - Mercado Público, Loja 85, Porto Alegre - RS. Preços de referência."
        );
        gambrinusPoa.cardapio.add(new ItemCardapio("gam_bolinho", "Bolinho de Bacalhau Clássico do Gambrinus", "Entrada", 3600, "bolinho", "bacalhau"));
        gambrinusPoa.cardapio.add(new ItemCardapio("gam_linguado", "Linguado ao Molho de Camarão", "Peixaria", 11200, "linguado", "camarao", "peixe"));
        gambrinusPoa.cardapio.add(new ItemCardapio("gam_bacalhau", "Bacalhau à Gomes de Sá", "Prato Principal", 13200, "bacalhau", "gomes de sa"));
        gambrinusPoa.cardapio.add(new ItemCardapio("gam_tainha", "Tainha Recheada com Camarão", "Peixaria", 11800, "tainha", "camarao"));
        gambrinusPoa.cardapio.add(new ItemCardapio("gam_figado", "Fígado Grelhado Tradicional da Casa", "Prato Principal", 6400, "figado", "grelhado"));
        gambrinusPoa.cardapio.add(new ItemCardapio("gam_pastel_nata", "Pastel de Nata Português", "Sobremesa", 1600, "pastel de nata", "sobremesa"));
        lista.add(gambrinusPoa);

        // 25. Churrascaria Barranco (Porto Alegre - RS)
        Estabelecimento barrancoPoa = new Estabelecimento(
                "real_rs_churrascaria_barranco",
                "Churrascaria Barranco",
                "Churrascarias, Espetinhos e Peixarias",
                "Sul", "Rio Grande do Sul", "RS", "Porto Alegre", "Petrópolis (Av. Protásio Alves, 1578)",
                "",
                -30.0365, -51.1965, 61, "Baixo (Confortável)",
                "Churrascaria tradicional a céu aberto e salão em Porto Alegre",
                "Endereço real: Av. Protásio Alves, 1578 - Petrópolis, Porto Alegre - RS. Preços de referência."
        );
        barrancoPoa.cardapio.add(new ItemCardapio("bar_picanha", "Picanha à Barranco Angus Certificada", "Churrasco", 14800, "picanha", "barranco", "churrasco"));
        barrancoPoa.cardapio.add(new ItemCardapio("bar_costela", "Costela Angus Certificada na Brasa", "Churrasco", 12600, "costela", "angus"));
        barrancoPoa.cardapio.add(new ItemCardapio("bar_xixo", "Xixo à Barranco no Espeto", "Churrasco", 8200, "xixo", "espeto"));
        barrancoPoa.cardapio.add(new ItemCardapio("bar_cordeiro", "Paleta de Cordeiro Assada", "Churrasco", 13400, "cordeiro", "paleta"));
        barrancoPoa.cardapio.add(new ItemCardapio("bar_carreteiro", "Carreteiro de Filé Tradicional", "Prato Principal", 7800, "carreteiro", "file"));
        barrancoPoa.cardapio.add(new ItemCardapio("bar_torta_sorvete", "Torta de Sorvete com Calda de Chocolate", "Sobremesa", 2400, "torta", "sorvete", "sobremesa"));
        lista.add(barrancoPoa);

        // =========================================================================
        // CENTRO-OESTE — BRASÍLIA (1 estabelecimento real verificado)
        // =========================================================================

        // 26. Bar Beirute (Brasília - DF)
        Estabelecimento barBeirute = new Estabelecimento(
                "real_df_bar_beirute",
                "Bar Beirute",
                "Bares, Botecos e Petiscarias",
                "Centro-Oeste", "Distrito Federal", "DF", "Brasília", "Asa Sul (CLS 109, Bloco A)",
                "",
                -15.8188, -47.9056, 63, "Médio (Agradável)",
                "Ponto histórico de encontro na Asa Sul desde a década de 1960",
                "Endereço real: CLS 109, Bloco A - Asa Sul, Brasília - DF. Preços de referência."
        );
        barBeirute.cardapio.add(new ItemCardapio("bei_beirute", "Sanduíche Beirute Clássico no Pão Sírio", "Lanche", 4200, "beirute", "sanduiche"));
        barBeirute.cardapio.add(new ItemCardapio("bei_kibe", "Kibe Frito Artesanal com Coalhada Seca", "Entrada", 2600, "kibe", "coalhada"));
        barBeirute.cardapio.add(new ItemCardapio("bei_parmegiana", "Filé à Parmegiana Executivo", "Prato Principal", 6250, "parmegiana", "file"));
        barBeirute.cardapio.add(new ItemCardapio("bei_peixe", "Peixe com Alcaparras (Menu Executivo)", "Prato Principal", 5890, "peixe", "alcaparras"));
        barBeirute.cardapio.add(new ItemCardapio("bei_frango", "Frango à Brasileira Executivo", "Prato Principal", 5190, "frango", "brasileira"));
        lista.add(barBeirute);

        // =========================================================================
        // NORTE — BELÉM (1 estabelecimento real verificado)
        // =========================================================================

        // 27. Point do Açaí (Belém - PA)
        Estabelecimento pointAcai = new Estabelecimento(
                "real_pa_point_do_acai",
                "Point do Açaí",
                "Sorveterias, Açaí, Docerias e Tapiocarias",
                "Norte", "Pará", "PA", "Belém", "Cidade Velha (Rua Veiga Cabral, 450)",
                "",
                -1.4566, -48.5042, 59, "Baixo (Confortável)",
                "Restaurante tradicional de culinária paraense na Cidade Velha",
                "Endereço real: Rua Veiga Cabral, 450 - Cidade Velha, Belém - PA. Preços de referência."
        );
        pointAcai.cardapio.add(new ItemCardapio("pai_chapa", "Chapa Mista Paraense (Filhote, Camarão Rosa, Charque e Açaí)", "Prato Regional", 11500, "chapa", "filhote", "camarao", "acai"));
        pointAcai.cardapio.add(new ItemCardapio("pai_filhote_acai", "Peixe Filhote Frito com Açaí Tradicional Paraense", "Prato Principal", 7800, "filhote", "peixe", "acai"));
        pointAcai.cardapio.add(new ItemCardapio("pai_pirarucu", "Pirarucu Frito com Farinha D'água e Açaí", "Prato Principal", 7200, "pirarucu", "peixe", "acai"));
        pointAcai.cardapio.add(new ItemCardapio("pai_manicoba", "Maniçoba Paraense Tradicional", "Prato Regional", 5400, "manicoba", "paraense"));
        pointAcai.cardapio.add(new ItemCardapio("pai_vatapa", "Vatapá Paraense com Camarão", "Prato Regional", 4600, "vatapa", "camarao"));
        pointAcai.cardapio.add(new ItemCardapio("pai_tacaca", "Tacacá Quentinho na Cuia com Jambu", "Entrada", 2800, "tacaca", "jambu"));
        lista.add(pointAcai);

        return lista;
    }

    /**
     * Política de Veracidade Absoluta (v10.6):
     * NÃO injeta pratos fictícios ou genéricos sobre o cardápio real verificado do estabelecimento.
     */
    public static void completarCardapioDoEstabelecimento(Estabelecimento est) {
        // Intencionalmente vazio: nunca inventar pratos fictícios no cardápio de um estabelecimento real.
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