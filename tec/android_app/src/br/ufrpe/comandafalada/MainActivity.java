package br.ufrpe.comandafalada;

import android.Manifest;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognizerIntent;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewParent;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityManager;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.regex.Pattern;

public class MainActivity extends Activity {

    private static final int REQ_VOZ_BUSCA_LOCAL = 101;
    private static final int REQ_VOZ_PEDIDO_CARDAPIO = 102;
    private static final int REQ_VOZ_UNIVERSAL = 103;
    private static final int REQ_VOZ_ESCOLHER_ESTABELECIMENTO = 104;
    private static final int REQ_VOZ_PERGUNTAR_SABER_VALOR = 105;
    private static final int REQ_VOZ_PERGUNTAR_QUER_PAGAR = 106;
    private static final int REQ_VOZ_PERGUNTAR_TAXA_DEZ = 107;
    private static final int REQ_VOZ_ESCOLHER_BANCO = 108;
    private static final int REQ_VOZ_CONFIRMAR_ULTIMO_BAR = 109;
    private static final int REQ_PERMISSAO_LOCALIZACAO = 1010;

    // Coordenadas de referência (Marco Zero / Recife Antigo)
    private static final double LAT_USUARIO = -8.0628;
    private static final double LON_USUARIO = -34.8714;

    public static class EstadoInfo {
        public final String nome;
        public final String uf;
        public final String capital;
        public final String regiao;
        public final double lat;
        public final double lon;
        public final String[] cidadesPrincipais;

        public EstadoInfo(String nome, String uf, String capital, String regiao, double lat, double lon, String... cidadesPrincipais) {
            this.nome = nome;
            this.uf = uf;
            this.capital = capital;
            this.regiao = regiao;
            this.lat = lat;
            this.lon = lon;
            this.cidadesPrincipais = (cidadesPrincipais != null && cidadesPrincipais.length > 0)
                    ? cidadesPrincipais
                    : new String[]{capital};
        }
    }

    public static class ItemCardapio {
        public final String id;
        public final String nome;
        public final String categoria;
        public final int precoCentavos;
        public final String[] palavrasChave;

        public ItemCardapio(String id, String nome, String categoria, int precoCentavos, String... palavrasChave) {
            this.id = id;
            this.nome = nome;
            this.categoria = categoria;
            this.precoCentavos = precoCentavos;
            this.palavrasChave = palavrasChave;
        }

        public String formatarPreco() {
            return formatarMoedaCentavos(precoCentavos);
        }
    }

    public static class Estabelecimento {
        public final String id;
        public final String nome;
        public final String tipo;
        public final String regiao;
        public final String estado;
        public final String uf;
        public final String cidade;
        public final String bairro;
        public final String chavePix;
        public final double latitude;
        public final double longitude;
        public final int decibeisMedio;
        public final String nivelRuido;
        public final String tipoSom;
        public final String acessibilidade;
        public final List<ItemCardapio> cardapio = new ArrayList<ItemCardapio>();

        public Estabelecimento(
                String id,
                String nome,
                String tipo,
                String regiao,
                String estado,
                String uf,
                String cidade,
                String bairro,
                String chavePix,
                double latitude,
                double longitude,
                int decibeisMedio,
                String nivelRuido,
                String tipoSom,
                String acessibilidade
        ) {
            this.id = id;
            this.nome = nome;
            this.tipo = tipo;
            this.regiao = regiao;
            this.estado = estado;
            this.uf = uf;
            this.cidade = cidade;
            this.bairro = bairro;
            this.chavePix = chavePix;
            this.latitude = latitude;
            this.longitude = longitude;
            this.decibeisMedio = decibeisMedio;
            this.nivelRuido = nivelRuido;
            this.tipoSom = tipoSom;
            this.acessibilidade = acessibilidade;
        }
    }

    public enum ModoFiltroAcustico {
        TODOS("Som: Todos os Ambientes", "Todos os ambientes sonoros sem restrição de som"),
        COM_CONFORTO("Som: Com Conforto Acústico (até 65 dB)", "Apenas locais com conforto acústico e pouco ruído, até sessenta e cinco decibéis"),
        COM_SOM_ANIMADO("Som: Animados / Com Som (> 65 dB)", "Apenas locais animados e com som, música ao vivo e agito, acima de sessenta e cinco decibéis");

        public final String rotuloBotao;
        public final String descricaoTalkBack;

        ModoFiltroAcustico(String rotuloBotao, String descricaoTalkBack) {
            this.rotuloBotao = rotuloBotao;
            this.descricaoTalkBack = descricaoTalkBack;
        }
    }

    public static class BancoAppInfo {
        public final String nomeBanco;
        public final String pacote;
        public final Intent intentAbertura;

        public BancoAppInfo(String nomeBanco, String pacote, Intent intentAbertura) {
            this.nomeBanco = nomeBanco;
            this.pacote = pacote;
            this.intentAbertura = intentAbertura;
        }
    }

    private static final String[] REGIOES_BRASIL = new String[]{
            "Todas as Regiões",
            "Nordeste",
            "Sudeste",
            "Sul",
            "Centro-Oeste",
            "Norte"
    };

    public static final String[] CATEGORIAS_ESTABELECIMENTO = new String[]{
            "Todas as Categorias (Para Comer e Consumir)",
            "Restaurantes, Bistrôs e Self-Service",
            "Bares, Botecos e Petiscarias",
            "Padarias, Cafeterias e Confeitarias",
            "Pizzarias, Hamburguerias e Lanchonetes",
            "Churrascarias, Espetinhos e Peixarias",
            "Sorveterias, Açaí, Docerias e Tapiocarias",
            "Mercados Gastronômicos, Quiosques e Bistrôs Culturais"
    };

    private static final String[] TODAS_CIDADES_PERNAMBUCO = new String[]{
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

    private static final EstadoInfo[] ESTADOS_BRASIL = new EstadoInfo[]{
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

    private ScrollView scrollPrincipal;
    private TextView tvResultado;
    private TextView tvTituloCardapio;
    private TextView tvResumoComanda;
    private EditText etBuscaQualquerBar;
    private LinearLayout containerEstabelecimentos;
    private LinearLayout containerCardapio;
    private LinearLayout containerBancosInstalados;
    private Button btnComandoVozGeral;
    private Button btnLocalizacaoAtual;
    private Button btnFiltroRegiao;
    private Button btnFiltroEstado;
    private Button btnFiltroCidade;
    private Button btnFiltroCategoria;
    private Button btnGoogleMapsRota;
    private Button btnGoogleMapsExplorar;
    private Button btnImportarBarDoMaps;
    private Button btnLocalizarBarTexto;
    private Button btnFiltroAcustico;
    private Button btnFiltroTodos;
    private Button btnBuscarVozLocal;
    private Button btnAbrirCardapioPopUp;
    private Button btnPedirPorVoz;
    private Button btnCadastrarItemBanco;
    private Switch btnTaxaServico;
    private Button btnAlterarTeto;
    private Button btnLimparComanda;
    private Button btnHistoricoBanco;
    private Button btnPagarBanco;
    private Button btnCaso1;
    private Button btnCaso2;
    private Button btnCaso3;
    private View secaoLocais;
    private View secaoCardapio;
    private View secaoComanda;
    private View secaoPagamento;
    private Button btnNavLocais;
    private Button btnNavCardapio;
    private Button btnNavComanda;
    private Button btnNavPagar;
    private TextView tvDockResumoComanda;
    private Button btnDockComanda;
    private Button btnDockPagar;
    private TextView tvStatusChegadaGpsSenha;
    private Button btnLiberarPreparoGps;

    private boolean atualizandoSwitchTaxaInternamente = false;
    private boolean preparoLiberadoViaGps = false;

    private AccessibilityManager accessibilityManager;
    private boolean avisoGoogleMapsExibidoNaSessao = false;
    private AlertDialog dialogoAvisoGoogleMaps = null;
    private AlertDialog dialogoModalAtivo = null;
    private boolean retornandoDeReconhecimentoVoz = false;
    private boolean painelJaFocadoNoOnResume = false;
    private String ultimoTextoPainelAnunciado = "";
    private boolean exibirTodosEstabelecimentosExpandido = false;
    /**
     * Indica se o usuário está ativamente em uma sessão conversacional com a assistente Luna
     * (iniciada pelo botão de voz ou por diálogo falado).
     * Se false, o usuário está navegando manualmente pela interface ou via leitor de tela (TalkBack);
     * nesse caso, a Luna NÃO abre microfone e qualquer leitura é realizada exclusivamente pelo
     * leitor de tela nativo do sistema para não atrapalhar o usuário.
     */
    private boolean sessaoConversacionalLunaAtiva = false;
    private final Handler handlerLuna = new Handler(Looper.getMainLooper());
    private final ExecutorService executorBackground = Executors.newSingleThreadExecutor();
    private List<BancoAppInfo> bancosInstaladosCache = null;
    private LocationManager locationManagerAtivo = null;
    private LocationListener locationListenerAtivo = null;
    private CancellationSignal cancellationSignalLocalizacao = null;
    private Runnable runnableTimeoutLuna;
    private ComandaBancoDadosHelper bancoDados;
    public final List<Estabelecimento> catalogoEstabelecimentos = new ArrayList<Estabelecimento>();
    private Estabelecimento estabelecimentoSelecionado;
    private boolean barEscolhidoPeloUsuario = false;
    private Estabelecimento ultimoBarSalvoSessao = null;
    private boolean usuarioDecidiuSobreUltimoBar = false;

    private String regiaoFiltroAtual = "Todas as Regiões";
    private String ufFiltroAtual = "TODOS";
    private String cidadeFiltroAtual = "TODAS";
    private EngineIALocalizacao.ResultadoLocalizacao localizacaoAtualDetectada = null;
    private String categoriaFiltroAtual = "Todas as Categorias (Para Comer e Consumir)";
    private String termoBuscaAtual = "";
    private ModoFiltroAcustico filtroAcusticoAtual = ModoFiltroAcustico.TODOS;

    private final Map<String, Integer> quantidadesComanda = new LinkedHashMap<String, Integer>();
    private int tetoGastosCentavos = 10000; // R$ 100,00 padrão
    private boolean adicionarTaxaDezPorCento = false;
    private int ultimoSubtotalCentavos = 0;
    private int ultimaTaxaServicoCentavos = 0;
    private String senhaEntregaAtual = "8186";
    private String ultimoPayloadPix = "";
    private int ultimoTotalCentavos = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        scrollPrincipal = findViewById(R.id.scrollPrincipal);
        tvResultado = findViewById(R.id.tvResultado);
        tvTituloCardapio = findViewById(R.id.tvTituloCardapio);
        tvResumoComanda = findViewById(R.id.tvResumoComanda);
        etBuscaQualquerBar = findViewById(R.id.etBuscaQualquerBar);
        containerEstabelecimentos = findViewById(R.id.containerEstabelecimentos);
        containerCardapio = findViewById(R.id.containerCardapio);
        containerBancosInstalados = findViewById(R.id.containerBancosInstalados);

        btnComandoVozGeral = findViewById(R.id.btnComandoVozGeral);
        btnLocalizacaoAtual = findViewById(R.id.btnLocalizacaoAtual);
        btnFiltroRegiao = findViewById(R.id.btnFiltroRegiao);
        btnFiltroEstado = findViewById(R.id.btnFiltroEstado);
        btnFiltroCidade = findViewById(R.id.btnFiltroCidade);
        btnFiltroCategoria = findViewById(R.id.btnFiltroCategoria);
        btnGoogleMapsRota = findViewById(R.id.btnGoogleMapsRota);
        btnGoogleMapsExplorar = findViewById(R.id.btnGoogleMapsExplorar);
        btnImportarBarDoMaps = findViewById(R.id.btnImportarBarDoMaps);
        btnLocalizarBarTexto = findViewById(R.id.btnLocalizarBarTexto);
        btnFiltroAcustico = findViewById(R.id.btnFiltroAcustico);
        btnFiltroTodos = findViewById(R.id.btnFiltroTodos);
        btnBuscarVozLocal = findViewById(R.id.btnBuscarVozLocal);
        btnAbrirCardapioPopUp = findViewById(R.id.btnAbrirCardapioPopUp);
        btnPedirPorVoz = findViewById(R.id.btnPedirPorVoz);
        btnCadastrarItemBanco = findViewById(R.id.btnCadastrarItemBanco);
        btnTaxaServico = findViewById(R.id.btnTaxaServico);
        btnAlterarTeto = findViewById(R.id.btnAlterarTeto);
        btnLimparComanda = findViewById(R.id.btnLimparComanda);
        btnHistoricoBanco = findViewById(R.id.btnHistoricoBanco);
        btnPagarBanco = findViewById(R.id.btnPagarBanco);
        btnCaso1 = findViewById(R.id.btnCaso1);
        btnCaso2 = findViewById(R.id.btnCaso2);
        btnCaso3 = findViewById(R.id.btnCaso3);
        secaoLocais = findViewById(R.id.secaoLocais);
        secaoCardapio = findViewById(R.id.secaoCardapio);
        secaoComanda = findViewById(R.id.secaoComanda);
        secaoPagamento = findViewById(R.id.secaoPagamento);
        btnNavLocais = findViewById(R.id.btnNavLocais);
        btnNavCardapio = findViewById(R.id.btnNavCardapio);
        btnNavComanda = findViewById(R.id.btnNavComanda);
        btnNavPagar = findViewById(R.id.btnNavPagar);
        tvDockResumoComanda = findViewById(R.id.tvDockResumoComanda);
        btnDockComanda = findViewById(R.id.btnDockComanda);
        btnDockPagar = findViewById(R.id.btnDockPagar);
        tvStatusChegadaGpsSenha = findViewById(R.id.tvStatusChegadaGpsSenha);
        btnLiberarPreparoGps = findViewById(R.id.btnLiberarPreparoGps);

        accessibilityManager = (AccessibilityManager) getSystemService(Context.ACCESSIBILITY_SERVICE);
        bancoDados = ComandaBancoDadosHelper.getInstance(this);

        inicializarCatalogoBaseInstantaneo();

        btnComandoVozGeral.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sessaoConversacionalLunaAtiva = true;
                acionarAjudaLunaConversacional();
            }
        });

        btnLocalizacaoAtual.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sessaoConversacionalLunaAtiva = false;
                obterLocalizacaoAtualViaIa(true);
            }
        });

        btnFiltroRegiao.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sessaoConversacionalLunaAtiva = false;
                abrirDialogoFiltroRegiao();
            }
        });

        btnFiltroEstado.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sessaoConversacionalLunaAtiva = false;
                abrirDialogoFiltroEstado();
            }
        });

        btnFiltroCidade.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sessaoConversacionalLunaAtiva = false;
                abrirDialogoFiltroCidade();
            }
        });

        btnFiltroCategoria.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sessaoConversacionalLunaAtiva = false;
                abrirDialogoFiltroCategoria();
            }
        });

        btnGoogleMapsRota.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sessaoConversacionalLunaAtiva = false;
                if (estabelecimentoSelecionado != null) {
                    abrirBarNoGoogleMaps(estabelecimentoSelecionado, true);
                }
            }
        });

        btnGoogleMapsExplorar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sessaoConversacionalLunaAtiva = false;
                explorarBaresDaCidadeNoGoogleMaps();
            }
        });

        btnImportarBarDoMaps.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sessaoConversacionalLunaAtiva = false;
                abrirFluxoBarVindoDoGoogleMaps();
            }
        });

        btnLocalizarBarTexto.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sessaoConversacionalLunaAtiva = false;
                String digitado = etBuscaQualquerBar.getText() != null ? etBuscaQualquerBar.getText().toString().trim() : "";
                if (digitado.isEmpty()) {
                    abrirDialogoSugestoesDeBusca();
                } else {
                    localizarQualquerBarComCardapio(digitado);
                }
            }
        });

        btnFiltroAcustico.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sessaoConversacionalLunaAtiva = false;
                abrirDialogoFiltroAcustico();
            }
        });

        btnFiltroTodos.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sessaoConversacionalLunaAtiva = false;
                regiaoFiltroAtual = "Todas as Regiões";
                ufFiltroAtual = "TODOS";
                cidadeFiltroAtual = "TODAS";
                categoriaFiltroAtual = "Todas as Categorias (Para Comer e Consumir)";
                termoBuscaAtual = "";
                filtroAcusticoAtual = ModoFiltroAcustico.TODOS;
                etBuscaQualquerBar.setText("");
                atualizarRotulosFiltros();
                renderizarListaEstabelecimentos();
                List<Estabelecimento> visiveis = obterEstabelecimentosFiltrados();
                if (!visiveis.isEmpty()) {
                    selecionarEstabelecimento(visiveis.get(0), false, false);
                }
                String msg = "Todos os filtros limpos. " + visiveis.size() + " locais disponíveis.";
                atualizarPainelEFalar(msg, msg);
            }
        });

        btnBuscarVozLocal.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sessaoConversacionalLunaAtiva = true;
                iniciarReconhecimentoVoz(
                        REQ_VOZ_BUSCA_LOCAL,
                        "Fale o nome de qualquer bar, restaurante, cidade, estado ou região do Brasil"
                );
            }
        });

        btnAbrirCardapioPopUp.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sessaoConversacionalLunaAtiva = false;
                abrirDialogoCardapioCompletoInterativo();
            }
        });

        btnPedirPorVoz.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sessaoConversacionalLunaAtiva = true;
                confirmarBarAntesDePedirPorVoz();
            }
        });

        btnCadastrarItemBanco.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sessaoConversacionalLunaAtiva = false;
                abrirDialogoCadastrarNovoItemNoBanco();
            }
        });

        btnTaxaServico.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (atualizandoSwitchTaxaInternamente) return;
                sessaoConversacionalLunaAtiva = false;
                definirTaxaDezPorCento(isChecked, false, null);
            }
        });

        btnAlterarTeto.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sessaoConversacionalLunaAtiva = false;
                alternarTetoDeGastos();
            }
        });

        btnLimparComanda.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sessaoConversacionalLunaAtiva = false;
                quantidadesComanda.clear();
                if (bancoDados != null && estabelecimentoSelecionado != null) {
                    bancoDados.salvarComandaAtivaNoBanco(estabelecimentoSelecionado.id, quantidadesComanda);
                }
                renderizarCardapioEstabelecimento();
                recalcularComanda();
                String msg = "Comanda limpa no aplicativo e no banco de dados SQLite. Escolha novos itens no cardápio de " + obterNomeEstabelecimentoSeguro(estabelecimentoSelecionado) + ".";
                atualizarPainelEFalar(msg, msg);
            }
        });

        btnHistoricoBanco.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                abrirPainelBancoDeDadosEHistorico();
            }
        });

        btnPagarBanco.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                acaoPagarComandaNosBancos();
            }
        });

        btnCaso1.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                executarCaso1();
            }
        });

        btnCaso2.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                executarCaso2();
            }
        });

        btnCaso3.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                executarCaso3();
            }
        });

        // Atalhos da barra de navegação rápida por seções (1 toque para TalkBack e uso visual)
        if (btnNavLocais != null) {
            btnNavLocais.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    sessaoConversacionalLunaAtiva = false;
                    rolarSuavementeParaView(secaoLocais != null ? secaoLocais : containerEstabelecimentos, false);
                }
            });
        }
        if (btnNavCardapio != null) {
            btnNavCardapio.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    sessaoConversacionalLunaAtiva = false;
                    rolarSuavementeParaView(tvTituloCardapio != null ? tvTituloCardapio : secaoCardapio, true);
                }
            });
        }
        if (btnNavComanda != null) {
            btnNavComanda.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    sessaoConversacionalLunaAtiva = false;
                    rolarSuavementeParaView(secaoComanda != null ? secaoComanda : tvResumoComanda, false);
                    if (tvResumoComanda != null) {
                        tvResumoComanda.sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_FOCUSED);
                    }
                }
            });
        }
        if (btnNavPagar != null) {
            btnNavPagar.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    sessaoConversacionalLunaAtiva = false;
                    rolarSuavementeParaView(secaoPagamento != null ? secaoPagamento : btnPagarBanco, false);
                    if (btnPagarBanco != null) {
                        btnPagarBanco.sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_FOCUSED);
                    }
                }
            });
        }

        // Atalhos da barra inferior fixa da comanda (Sticky Bottom Dock)
        if (btnDockComanda != null) {
            btnDockComanda.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    sessaoConversacionalLunaAtiva = false;
                    rolarSuavementeParaView(secaoComanda != null ? secaoComanda : tvResumoComanda, false);
                }
            });
        }
        if (btnDockPagar != null) {
            btnDockPagar.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    sessaoConversacionalLunaAtiva = false;
                    if (ultimoSubtotalCentavos > 0) {
                        acaoPagarComandaNosBancos();
                    } else {
                        rolarSuavementeParaView(tvTituloCardapio != null ? tvTituloCardapio : secaoCardapio, true);
                        String msg = "Sua comanda está vazia. Escolha um item do cardápio para somar e pagar com Pix.";
                        atualizarPainelEFalar(msg, msg);
                    }
                }
            });
        }

        // Ação de pesquisa direta pelo teclado virtual (imeOptions="actionSearch")
        if (etBuscaQualquerBar != null) {
            etBuscaQualquerBar.setOnEditorActionListener(new TextView.OnEditorActionListener() {
                @Override
                public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
                    if (actionId == EditorInfo.IME_ACTION_SEARCH
                            || actionId == EditorInfo.IME_ACTION_DONE
                            || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER && event.getAction() == KeyEvent.ACTION_DOWN)) {
                        sessaoConversacionalLunaAtiva = false;
                        String consulta = etBuscaQualquerBar.getText().toString().trim();
                        if (!consulta.isEmpty()) {
                            localizarQualquerBarComCardapio(consulta);
                        }
                        return true;
                    }
                    return false;
                }
            });
        }

        // Botão de liberação do preparo na chegada pelo GPS com Senha Curta na Mesa (Seção 6 de va2/cmp.md)
        if (btnLiberarPreparoGps != null) {
            btnLiberarPreparoGps.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    sessaoConversacionalLunaAtiva = false;
                    if (ultimoSubtotalCentavos <= 0 || estabelecimentoSelecionado == null) {
                        rolarSuavementeParaView(tvTituloCardapio != null ? tvTituloCardapio : secaoCardapio, true);
                        String msg = "Monte primeiro sua comanda no cardápio para gerar sua senha curta e liberar o preparo na chegada pelo GPS.";
                        atualizarPainelEFalar(msg, msg);
                        return;
                    }
                    preparoLiberadoViaGps = true;
                    recalcularComanda();
                    String nomeLocal = obterNomeEstabelecimentoSeguro(estabelecimentoSelecionado);
                    String msg = "Chegada confirmada pelo GPS em " + nomeLocal + ". Preparo liberado para a cozinha com sua senha curta " +
                            senhaEntregaAtual + ". Informe a senha " + senhaEntregaAtual + " ao garçom na entrega na mesa, sem QR Code e sem fila.";
                    atualizarPainelEFalar(msg, msg);
                }
            });
        }

        atualizarRotulosFiltros();
        renderizarListaEstabelecimentos();
        renderizarCardapioEstabelecimento();
        recalcularComanda();

        String saudacaoInicial = "Comanda Falada. Escolha um estabelecimento para ver o cardápio ou use os filtros por região, estado e cidade.";
        ultimoTextoPainelAnunciado = saudacaoInicial;
        tvResultado.setContentDescription(null);
        tvResultado.setText(saudacaoInicial);

        // Verifica se o aplicativo foi aberto a partir do Google Maps (Compartilhar ou Link de Mapa)
        boolean veioDoGoogleMaps = tratarIntentRecebidaDoGoogleMaps(getIntent());

        // Exibe pop-up acessível informando que o Comanda Falada só tem acesso a cardápios do Google Maps
        if (deveExibirPopupAvisoGoogleMaps(avisoGoogleMapsExibidoNaSessao, veioDoGoogleMaps)) {
            exibirPopupAvisoCardapiosGoogleMaps();
        }

        // Agenda SQLite, expansão de ecossistema, detecção de bancos (IPC) e localização fora da Main Thread
        iniciarCargaAssincronaPosAbertura();
    }

    @Override
    protected void onResume() {
        super.onResume();
        boolean popupMapsAberto = dialogoAvisoGoogleMaps != null && dialogoAvisoGoogleMaps.isShowing();
        boolean modalAtivoAberto = dialogoModalAtivo != null && dialogoModalAtivo.isShowing();
        boolean algumDialogoAberto = popupMapsAberto || modalAtivoAberto;
        boolean voltandoDeVoz = retornandoDeReconhecimentoVoz;
        retornandoDeReconhecimentoVoz = false;

        if (tvResultado != null && deveFocarPainelNoOnResume(algumDialogoAberto, voltandoDeVoz, painelJaFocadoNoOnResume)) {
            painelJaFocadoNoOnResume = true;
            tvResultado.post(new Runnable() {
                @Override
                public void run() {
                    boolean dialogoAindaAberto = (dialogoAvisoGoogleMaps != null && dialogoAvisoGoogleMaps.isShowing())
                            || (dialogoModalAtivo != null && dialogoModalAtivo.isShowing());
                    if (!dialogoAindaAberto && podeExibirDialogoNaActivity(isFinishing(), isDestroyed())) {
                        tvResultado.sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_FOCUSED);
                    }
                }
            });
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        cancelarReaberturaAutomaticaMicrofone();
    }

    private void cancelarReaberturaAutomaticaMicrofone() {
        if (runnableTimeoutLuna != null) {
            handlerLuna.removeCallbacks(runnableTimeoutLuna);
            runnableTimeoutLuna = null;
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        tratarIntentRecebidaDoGoogleMaps(intent);
    }

    public static String obterTituloPopupAvisoGoogleMaps() {
        return "Aviso sobre os Cardápios";
    }

    public static String obterMensagemPopupAvisoGoogleMaps() {
        return "O Comanda Falada só tem acesso a cardápios de estabelecimentos disponíveis no Google Maps. " +
                "Escolha um local integrado ao Google Maps ou compartilhe o estabelecimento diretamente pelo aplicativo Google Maps.";
    }

    public static boolean deveExibirPopupAvisoGoogleMaps(boolean jaExibidoNaSessao, boolean veioDeIntentGoogleMaps) {
        return !jaExibidoNaSessao && !veioDeIntentGoogleMaps;
    }

    public static boolean deveFocarPainelNoOnResume(boolean popupAvisoAberto) {
        return !popupAvisoAberto;
    }

    public static boolean deveFocarPainelNoOnResume(boolean algumDialogoModalAberto, boolean retornandoDeComandoVoz, boolean painelJaFocadoNaSessao) {
        return !algumDialogoModalAberto && !retornandoDeComandoVoz && !painelJaFocadoNaSessao;
    }

    /**
     * Com leitura 100% delegada ao leitor de tela do sistema (TalkBack), o app adota
     * o padrão push-to-talk de mercado (Google Assistant, Be My Eyes, Seeing AI, Envision AI):
     * nunca reabre o microfone automaticamente por timer sobre a fala do leitor de tela,
     * eliminando auto-captura acústica e loops repetitivos.
     */
    public static boolean deveReabrirMicrofoneAutomaticamente() {
        return false;
    }

    /**
     * Constrói um resumo conciso do cardápio para a Live Region (tvResultado), evitando
     * despejar todos os 16+ itens em um único bloco monolítico (AccessMenu W4A 2025 / Lee et al. CHI 2021).
     */
    public static String construirResumoCurtoCardapioParaPainel(Estabelecimento est) {
        if (est == null) {
            return "Nenhum estabelecimento selecionado. Escolha um local na lista ou toque em Falar com a Luna.";
        }
        String nome = obterNomeEstabelecimentoSeguro(est);
        int totalItens = est.cardapio != null ? est.cardapio.size() : 0;
        List<String> categorias = new ArrayList<String>();
        if (est.cardapio != null) {
            for (int i = 0; i < est.cardapio.size(); i++) {
                String cat = est.cardapio.get(i).categoria;
                if (cat != null && !cat.trim().isEmpty() && !categorias.contains(cat.trim())) {
                    categorias.add(cat.trim());
                }
            }
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Cardápio de ").append(nome)
                .append(" aberto com ").append(totalItens).append(totalItens == 1 ? " item" : " itens");
        if (!categorias.isEmpty()) {
            sb.append(" (");
            int limiteCat = Math.min(4, categorias.size());
            for (int i = 0; i < limiteCat; i++) {
                sb.append(categorias.get(i));
                if (i < limiteCat - 1) sb.append(", ");
            }
            sb.append(")");
        }
        sb.append(". Navegue pela seção Cardápio abaixo ou toque no botão de voz para pedir.");
        return limparTextoAcessivel(sb.toString());
    }

    /**
     * Resolve um único texto limpo (sem emojis) para a Live Region, evitando mutações
     * duplas (setText + setContentDescription divergente) que causam leitura repetida no TalkBack.
     */
    public static String resolverTextoUnicoPainel(String textoVisual, String textoFalado) {
        String faladoLimpo = limparTextoAcessivel(textoFalado);
        String visualLimpo = limparTextoAcessivel(textoVisual);
        if (!faladoLimpo.isEmpty()) {
            return faladoLimpo;
        }
        return visualLimpo;
    }

    /**
     * Deduplicação de Live Region: impede reanúncio repetido no TalkBack quando o texto não mudou.
     */
    public static boolean deveAtualizarTextoPainel(String textoAnterior, String novoTexto) {
        if (novoTexto == null || novoTexto.trim().isEmpty()) {
            return false;
        }
        if (textoAnterior == null) {
            return true;
        }
        return !textoAnterior.trim().equals(novoTexto.trim());
    }

    /**
     * Lista limpa (sem emojis) de comandos de voz exibida no diálogo de ajuda.
     */
    public static String[] obterComandosAjudaVoz() {
        return new String[]{
                "1. Pedir itens: diga Quero duas coxinhas e uma cerveja",
                "2. Remover item: diga Tirar uma cerveja da comanda",
                "3. Consultar conta: diga Quanto está dando a conta",
                "4. Taxa de 10%: diga Adicionar os 10% ou Tirar os 10%",
                "5. Filtro acústico: diga Filtrar bares com conforto acústico",
                "6. Pagamento Pix: diga Pagar com Pix ou Abrir Nubank",
                "7. Rota no mapa: diga Abrir rota no Google Maps até o bar",
                "8. Explorar opções: diga Ver pratos ou navegue pela seção Cardápio",
                "9. Histórico: diga Salvar no histórico ou Ouvir histórico",
                "10. Localização e bares: diga Minha localização, Listar bares ou nome da cidade",
                "11. Limpar comanda: diga Limpar todos os itens da comanda"
        };
    }

    public static boolean podeExibirDialogoNaActivity(boolean finishing, boolean destroyed) {
        return !finishing && !destroyed;
    }

    /**
     * Fecha um AlertDialog com segurança (padrão oficial Android anti-WindowLeaked / IllegalArgumentException).
     */
    private void fecharDialogoComSeguranca(AlertDialog dialogo) {
        if (dialogo == null) return;
        try {
            if (dialogo.isShowing()) {
                dialogo.dismiss();
            }
        } catch (Exception ignored) {
        }
    }

    /**
     * Exibe um AlertDialog com proteção contra BadTokenException e rastreamento em dialogoModalAtivo.
     */
    private void exibirDialogoSeguro(AlertDialog.Builder builder) {
        if (builder == null || !podeExibirDialogoNaActivity(isFinishing(), isDestroyed())) {
            return;
        }
        try {
            fecharDialogoComSeguranca(dialogoModalAtivo);
            AlertDialog dlg = builder.create();
            dialogoModalAtivo = dlg;
            dlg.setOnDismissListener(new DialogInterface.OnDismissListener() {
                @Override
                public void onDismiss(DialogInterface dialog) {
                    if (dialogoModalAtivo == dialog) {
                        dialogoModalAtivo = null;
                    }
                }
            });
            dlg.show();
        } catch (Exception ignored) {
            dialogoModalAtivo = null;
        }
    }

    public static int calcularLimiteRenderizacaoLista(int totalVisiveis, boolean temFiltroCidade, boolean exibirTodosExpandido) {
        if (totalVisiveis <= 0) return 0;
        if (temFiltroCidade || exibirTodosExpandido) {
            return totalVisiveis;
        }
        return Math.min(totalVisiveis, 12);
    }

    public static boolean usaTransacaoEmLoteNoEcossistema() {
        return true;
    }

    public static boolean usaInicializacaoAssincronaNaAbertura() {
        return true;
    }

    public static String obterNomeEstabelecimentoSeguro(Estabelecimento est) {
        if (est != null && est.nome != null && !est.nome.trim().isEmpty()) {
            return est.nome;
        }
        return "Estabelecimento";
    }

    public static String capitalizarFraseSeguro(String s) {
        return capitalizarFrase(s);
    }

    private void exibirPopupAvisoCardapiosGoogleMaps() {
        if (!podeExibirDialogoNaActivity(isFinishing(), isDestroyed())) {
            return;
        }
        avisoGoogleMapsExibidoNaSessao = true;
        sessaoConversacionalLunaAtiva = false;

        try {
            AlertDialog.Builder builder = new AlertDialog.Builder(this)
                    .setTitle(obterTituloPopupAvisoGoogleMaps())
                    .setMessage(obterMensagemPopupAvisoGoogleMaps())
                    .setCancelable(true)
                    .setPositiveButton("Entendi", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            dialog.dismiss();
                        }
                    })
                    .setNeutralButton("Abrir Google Maps", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            explorarBaresDaCidadeNoGoogleMaps();
                        }
                    });

            dialogoAvisoGoogleMaps = builder.create();
            dialogoAvisoGoogleMaps.setOnDismissListener(new DialogInterface.OnDismissListener() {
                @Override
                public void onDismiss(DialogInterface dialog) {
                    dialogoAvisoGoogleMaps = null;
                    if (tvResultado != null && podeExibirDialogoNaActivity(isFinishing(), isDestroyed())) {
                        tvResultado.post(new Runnable() {
                            @Override
                            public void run() {
                                tvResultado.sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_FOCUSED);
                            }
                        });
                    }
                }
            });
            dialogoAvisoGoogleMaps.show();
        } catch (Exception ignored) {
            dialogoAvisoGoogleMaps = null;
        }
    }

    // --- SELETORES DE FILTRO POR REGIÃO, ESTADO (UF) E CIDADE ---

    private void abrirDialogoFiltroRegiao() {
        new AlertDialog.Builder(this)
                .setTitle("Filtrar por Região do Brasil")
                .setItems(REGIOES_BRASIL, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        regiaoFiltroAtual = REGIOES_BRASIL[which];
                        ufFiltroAtual = "TODOS";
                        cidadeFiltroAtual = "TODAS";
                        termoBuscaAtual = "";
                        atualizarRotulosFiltros();

                        List<Estabelecimento> visiveis = obterEstabelecimentosFiltrados();
                        if (!visiveis.isEmpty()) {
                            selecionarEstabelecimento(visiveis.get(0), false, false);
                        } else {
                            renderizarListaEstabelecimentos();
                        }

                        String msg = "Região selecionada: " + regiaoFiltroAtual + ". " + visiveis.size() +
                                " locais encontrados.";
                        atualizarPainelEFalar(msg, msg);
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void abrirDialogoFiltroEstado() {
        final List<EstadoInfo> estadosDisponiveis = new ArrayList<EstadoInfo>();
        for (int i = 0; i < ESTADOS_BRASIL.length; i++) {
            EstadoInfo st = ESTADOS_BRASIL[i];
            if (regiaoFiltroAtual.equals("Todas as Regiões") || st.regiao.equalsIgnoreCase(regiaoFiltroAtual)) {
                estadosDisponiveis.add(st);
            }
        }

        final String[] opcoes = new String[estadosDisponiveis.size() + 1];
        opcoes[0] = "🏳️ Todos os Estados (" + regiaoFiltroAtual + ")";
        for (int i = 0; i < estadosDisponiveis.size(); i++) {
            EstadoInfo st = estadosDisponiveis.get(i);
            opcoes[i + 1] = st.nome + " (" + st.uf + ") — Região " + st.regiao;
        }

        new AlertDialog.Builder(this)
                .setTitle("Filtrar por Estado (UF)")
                .setItems(opcoes, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        if (which == 0) {
                            ufFiltroAtual = "TODOS";
                            cidadeFiltroAtual = "TODAS";
                            atualizarRotulosFiltros();

                            List<Estabelecimento> visiveis = obterEstabelecimentosFiltrados();
                            if (!visiveis.isEmpty()) {
                                selecionarEstabelecimento(visiveis.get(0), false, false);
                            } else {
                                renderizarListaEstabelecimentos();
                            }

                            String msg = "Exibindo locais de todos os estados em " + regiaoFiltroAtual + ". " + visiveis.size() + " encontrados.";
                            atualizarPainelEFalar(msg, msg);
                            return;
                        }

                        EstadoInfo escolhido = estadosDisponiveis.get(which - 1);
                        ufFiltroAtual = escolhido.uf;
                        regiaoFiltroAtual = escolhido.regiao;
                        cidadeFiltroAtual = "TODAS";
                        termoBuscaAtual = "";

                        garantirBarComCardapioNaCidade(escolhido, escolhido.capital);

                        atualizarRotulosFiltros();

                        List<Estabelecimento> visiveis = obterEstabelecimentosFiltrados();
                        if (!visiveis.isEmpty()) {
                            selecionarEstabelecimento(visiveis.get(0), false, false);
                        } else {
                            renderizarListaEstabelecimentos();
                        }

                        String msg = "Estado selecionado: " + escolhido.nome + " (" + escolhido.uf + "). " + visiveis.size() + " locais encontrados.";
                        atualizarPainelEFalar(msg, msg);
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    /**
     * Obtém a localização atual do dispositivo via GPS / Network e aciona o Modelo de IA
     * Geoespacial On-Device em background (zero risco de ANR no Geocoder e zero leak de LocationListener).
     */
    public void obterLocalizacaoAtualViaIa(final boolean interativo) {
        boolean temPermissao = checkCallingOrSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                checkCallingOrSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;

        if (!temPermissao) {
            if (interativo) {
                requestPermissions(
                        new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION},
                        REQ_PERMISSAO_LOCALIZACAO
                );
            }
            return;
        }

        Location loc = EngineIALocalizacao.obterUltimaLocalizacaoConhecida(this);
        if (loc != null) {
            classificarCoordenadasEmBackground(loc.getLatitude(), loc.getLongitude(), interativo);
        } else {
            final LocationManager lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
            if (lm != null) {
                cancelarLocalizacaoPendente();
                locationManagerAtivo = lm;
                String provedor = null;
                try {
                    if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                        provedor = LocationManager.GPS_PROVIDER;
                    } else if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                        provedor = LocationManager.NETWORK_PROVIDER;
                    }
                } catch (Exception ignored) {
                }

                if (provedor != null) {
                    try {
                        if (Build.VERSION.SDK_INT >= 30) {
                            // Padrão Android 11+ (androidx LocationManagerCompat): one-shot seguro com CancellationSignal
                            cancellationSignalLocalizacao = new CancellationSignal();
                            lm.getCurrentLocation(
                                    provedor,
                                    cancellationSignalLocalizacao,
                                    getMainExecutor(),
                                    new Consumer<Location>() {
                                        @Override
                                        public void accept(Location location) {
                                            cancellationSignalLocalizacao = null;
                                            if (location != null && podeExibirDialogoNaActivity(isFinishing(), isDestroyed())) {
                                                classificarCoordenadasEmBackground(location.getLatitude(), location.getLongitude(), interativo);
                                            }
                                        }
                                    }
                            );
                        } else {
                            // Fallback seguro para API 26-29 com remoção garantida em onDestroy()
                            locationListenerAtivo = new LocationListener() {
                                @Override
                                public void onLocationChanged(Location location) {
                                    cancelarLocalizacaoPendente();
                                    if (location != null && podeExibirDialogoNaActivity(isFinishing(), isDestroyed())) {
                                        classificarCoordenadasEmBackground(location.getLatitude(), location.getLongitude(), interativo);
                                    }
                                }
                                @Override public void onStatusChanged(String provider, int status, Bundle extras) {}
                                @Override public void onProviderEnabled(String provider) {}
                                @Override public void onProviderDisabled(String provider) {}
                            };
                            lm.requestSingleUpdate(provedor, locationListenerAtivo, Looper.getMainLooper());
                        }
                    } catch (SecurityException ignored) {
                    } catch (Exception ignored) {
                    }
                }
            }

            if (interativo) {
                String msgAviso = "Buscando sinal do GPS... Enquanto isso, você pode escolher qualquer cidade no filtro.";
                atualizarPainelEFalar(msgAviso, msgAviso);
            }
        }
    }

    private void classificarCoordenadasEmBackground(final double lat, final double lon, final boolean interativo) {
        final Context appCtx = getApplicationContext();
        try {
            executorBackground.execute(new Runnable() {
                @Override
                public void run() {
                    final EngineIALocalizacao.ResultadoLocalizacao res =
                            EngineIALocalizacao.classificarCoordenadas(lat, lon, appCtx);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (podeExibirDialogoNaActivity(isFinishing(), isDestroyed())) {
                                aplicarLocalizacaoDetectada(res, interativo);
                            }
                        }
                    });
                }
            });
        } catch (Exception ignored) {
        }
    }

    private void cancelarLocalizacaoPendente() {
        if (cancellationSignalLocalizacao != null) {
            try {
                if (!cancellationSignalLocalizacao.isCanceled()) {
                    cancellationSignalLocalizacao.cancel();
                }
            } catch (Exception ignored) {
            }
            cancellationSignalLocalizacao = null;
        }
        if (locationManagerAtivo != null && locationListenerAtivo != null) {
            try {
                locationManagerAtivo.removeUpdates(locationListenerAtivo);
            } catch (Exception ignored) {
            }
        }
        locationListenerAtivo = null;
        locationManagerAtivo = null;
    }

    /**
     * Impede que uma atualização automática de GPS em segundo plano sobrescreva
     * um estabelecimento que o usuário já selecionou manualmente.
     */
    public static boolean deveSobrescreverSelecaoPorLocalizacao(boolean barEscolhidoPeloUsuario, boolean interativo) {
        return interativo || !barEscolhidoPeloUsuario;
    }

    /**
     * Garante que, após filtrar ou buscar estabelecimentos em uma cidade, a seleção ativa
     * pertença à nova lista filtrada e nunca fique presa em um estabelecimento anterior.
     */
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

    /**
     * Só recarrega comanda antiga salva no SQLite quando a seleção não solicitar limpeza prévia.
     */
    public static boolean deveCarregarComandaSalvaAoSelecionar(boolean limparComandaAnterior) {
        return !limparComandaAnterior;
    }

    public void aplicarLocalizacaoDetectada(EngineIALocalizacao.ResultadoLocalizacao res, boolean falar) {
        if (res == null) return;
        localizacaoAtualDetectada = res;

        // Se o usuário já escolheu manualmente um bar e a detecção veio em segundo plano (falar=false),
        // não sobrescreve a cidade nem o cardápio escolhido pelo usuário.
        if (!deveSobrescreverSelecaoPorLocalizacao(barEscolhidoPeloUsuario, falar)) {
            if (btnLocalizacaoAtual != null) {
                btnLocalizacaoAtual.setText("📍 Localização: " + res.cidade + " (" + res.uf + ")");
            }
            return;
        }

        regiaoFiltroAtual = res.regiao;
        ufFiltroAtual = res.uf;
        cidadeFiltroAtual = res.cidade;

        if (btnLocalizacaoAtual != null) {
            btnLocalizacaoAtual.setText("📍 Localização: " + res.cidade + " (" + res.uf + ")");
        }
        if (btnFiltroCidade != null) {
            btnFiltroCidade.setText("🏙️ Cidade: " + res.cidade);
        }

        EstadoInfo estInfo = buscarEstadoPorUf(res.uf);
        if (estInfo == null) estInfo = ESTADOS_BRASIL[0];
        garantirEcossistemaCompletoDeBaresNaCidade(estInfo, res.cidade);

        atualizarRotulosFiltros();
        renderizarListaEstabelecimentos();

        List<Estabelecimento> visiveis = obterEstabelecimentosFiltrados();

        if (!visiveis.isEmpty()) {
            selecionarEstabelecimento(visiveis.get(0), true, false);
        }

        String msgVisual = "📍 Localização Atual Detectada pela IA: " + res.cidade + " (" + res.uf + ")\n" +
                "• Estabelecimentos locais: " + visiveis.size() + "\n" +
                "• Você pode pedir por voz ou filtrar por qualquer outra cidade a qualquer momento.";
        String msgFala = "Localização identificada: " + res.cidade + ", " + res.uf + ". Encontrei os estabelecimentos locais para você.";

        if (falar) {
            atualizarPainelEFalar(msgVisual, msgFala);
        } else {
            String msgSilenciosa = "Localização atual: " + res.cidade + " (" + res.uf + "). " + visiveis.size() + " estabelecimentos disponíveis.";
            atualizarPainelEFalar(msgSilenciosa, msgSilenciosa);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_PERMISSAO_LOCALIZACAO) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                obterLocalizacaoAtualViaIa(true);
            } else {
                String msg = "Permissão de localização não concedida. Você pode filtrar sua cidade manualmente no botão de cidades.";
                atualizarPainelEFalar("📍 " + msg, msg);
            }
        }
    }

    private void abrirDialogoFiltroCidade() {
        exibirDialogoCidadesFiltradas("");
    }

    private void exibirDialogoCidadesFiltradas(final String filtroDigitado) {
        final List<String> cidadesLista = new ArrayList<String>();
        final List<EstadoInfo> estadoDeCadaCidade = new ArrayList<EstadoInfo>();
        final String normFiltro = normalizarTexto(filtroDigitado);

        for (int i = 0; i < ESTADOS_BRASIL.length; i++) {
            EstadoInfo st = ESTADOS_BRASIL[i];
            if (!ufFiltroAtual.equals("TODOS") && !st.uf.equalsIgnoreCase(ufFiltroAtual)) {
                continue;
            }
            if (!regiaoFiltroAtual.equals("Todas as Regiões") && !st.regiao.equalsIgnoreCase(regiaoFiltroAtual)) {
                continue;
            }
            for (int c = 0; c < st.cidadesPrincipais.length; c++) {
                String nomeCid = st.cidadesPrincipais[c];
                if (!normFiltro.isEmpty() && !normalizarTexto(nomeCid).contains(normFiltro)) {
                    continue;
                }
                cidadesLista.add(nomeCid);
                estadoDeCadaCidade.add(st);
            }
        }

        final String[] opcoes = new String[cidadesLista.size() + 3];
        opcoes[0] = "📍 Usar Minha Localização Atual (GPS / IA)";
        opcoes[1] = "🔎 Pesquisar / Digitar Nome da Cidade...";
        opcoes[2] = "🏙️ Todas as Cidades";
        for (int i = 0; i < cidadesLista.size(); i++) {
            EstadoInfo st = estadoDeCadaCidade.get(i);
            opcoes[i + 3] = cidadesLista.get(i) + " (" + st.uf + ")";
        }

        String tituloDialogo = ufFiltroAtual.equals("PE")
                ? "🏙️ Cidades de Pernambuco (" + cidadesLista.size() + " opções):"
                : "🏙️ Filtrar por Cidade (" + cidadesLista.size() + " opções):";

        new AlertDialog.Builder(this)
                .setTitle(tituloDialogo)
                .setItems(opcoes, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        if (which == 0) {
                            obterLocalizacaoAtualViaIa(true);
                            return;
                        }
                        if (which == 1) {
                            abrirDialogoPesquisarCidadePorNome();
                            return;
                        }
                        if (which == 2) {
                            cidadeFiltroAtual = "TODAS";
                            atualizarRotulosFiltros();

                            List<Estabelecimento> visiveis = obterEstabelecimentosFiltrados();
                            if (!visiveis.isEmpty()) {
                                selecionarEstabelecimento(visiveis.get(0), false, false);
                            } else {
                                renderizarListaEstabelecimentos();
                            }

                            String msg = "Filtro de cidade limpo. Mostrando todas as cidades. " + visiveis.size() + " locais encontrados.";
                            atualizarPainelEFalar(msg, msg);
                            return;
                        }

                        String cidadeEscolhida = cidadesLista.get(which - 3);
                        EstadoInfo stEscolhido = estadoDeCadaCidade.get(which - 3);
                        selecionarCidadeEEstado(stEscolhido, cidadeEscolhida);
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void abrirDialogoPesquisarCidadePorNome() {
        final EditText input = new EditText(this);
        input.setHint("Ex: São Lourenço da Mata, Caruaru, Sobral, Campinas...");
        input.setSingleLine(true);

        new AlertDialog.Builder(this)
                .setTitle("Digite qualquer cidade do Brasil")
                .setView(input)
                .setPositiveButton("Filtrar Cidade", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String texto = input.getText() != null ? input.getText().toString().trim() : "";
                        if (texto.isEmpty()) {
                            exibirDialogoCidadesFiltradas("");
                            return;
                        }
                        aplicarFiltroQualquerCidade(texto);
                    }
                })
                .setNeutralButton("Ver Cidades de PE (185)", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        ufFiltroAtual = "PE";
                        regiaoFiltroAtual = "Nordeste";
                        exibirDialogoCidadesFiltradas("");
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    public void aplicarFiltroQualquerCidade(String nomeCidadeDigitada) {
        if (nomeCidadeDigitada == null || nomeCidadeDigitada.trim().isEmpty()) return;
        String cidadeFormatada = formatarNomeCidade(nomeCidadeDigitada.trim());

        EstadoInfo stEncontrado = encontrarEstadoPorCidade(cidadeFormatada);
        if (stEncontrado == null) {
            stEncontrado = detectarEstadoNoTexto(normalizarTexto(nomeCidadeDigitada));
        }
        if (stEncontrado == null && !ufFiltroAtual.equals("TODOS")) {
            stEncontrado = buscarEstadoPorUf(ufFiltroAtual);
        }
        if (stEncontrado == null) {
            stEncontrado = ESTADOS_BRASIL[0]; // Pernambuco padrão como fallback de Estado
        }

        selecionarCidadeEEstado(stEncontrado, cidadeFormatada);
    }

    public String formatarNomeCidade(String nome) {
        return EngineIALocalizacao.formatarNomeCidade(nome);
    }

    private void selecionarCidadeEEstado(EstadoInfo stEscolhido, String cidadeEscolhida) {
        regiaoFiltroAtual = stEscolhido.regiao;
        ufFiltroAtual = stEscolhido.uf;
        cidadeFiltroAtual = cidadeEscolhida;
        termoBuscaAtual = "";

        // Regra para usuário de qualquer cidade: SEMPRE começar do 0!
        quantidadesComanda.clear();
        ultimoSubtotalCentavos = 0;
        ultimaTaxaServicoCentavos = 0;
        ultimoTotalCentavos = 0;
        barEscolhidoPeloUsuario = false;

        garantirBarComCardapioNaCidade(stEscolhido, cidadeEscolhida);

        if (btnFiltroCidade != null) {
            btnFiltroCidade.setText("🏙️ Cidade: " + cidadeEscolhida);
        }

        atualizarRotulosFiltros();

        List<Estabelecimento> visiveis = obterEstabelecimentosFiltrados();
        if (!visiveis.isEmpty()) {
            selecionarEstabelecimento(visiveis.get(0), true, false);
        } else {
            renderizarListaEstabelecimentos();
        }

        String msg = "Cidade selecionada: " + cidadeEscolhida + " (" + stEscolhido.uf + "). " + visiveis.size() + " locais com cardápio completo.";
        atualizarPainelEFalar(msg, msg);
    }

    private void abrirDialogoFiltroCategoria() {
        new AlertDialog.Builder(this)
                .setTitle("Filtrar por Categoria")
                .setItems(CATEGORIAS_ESTABELECIMENTO, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        categoriaFiltroAtual = CATEGORIAS_ESTABELECIMENTO[which];
                        termoBuscaAtual = "";

                        EstadoInfo stAlvo = !ufFiltroAtual.equals("TODOS") ? buscarEstadoPorUf(ufFiltroAtual) : ESTADOS_BRASIL[0];
                        if (stAlvo == null) stAlvo = ESTADOS_BRASIL[0];
                        String cidAlvo = !cidadeFiltroAtual.equals("TODAS") ? cidadeFiltroAtual : stAlvo.capital;

                        if (!categoriaFiltroAtual.startsWith("Todas as Categorias")) {
                            garantirEstabelecimentoNaCidadeECategoria(stAlvo, cidAlvo, categoriaFiltroAtual);
                        }

                        atualizarRotulosFiltros();

                        List<Estabelecimento> visiveis = obterEstabelecimentosFiltrados();
                        if (!visiveis.isEmpty()) {
                            selecionarEstabelecimento(visiveis.get(0), false, false);
                        } else {
                            renderizarListaEstabelecimentos();
                        }

                        String msg = "Categoria selecionada: " + categoriaFiltroAtual + ". " + visiveis.size() + " locais encontrados.";
                        atualizarPainelEFalar(msg, msg);
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void abrirDialogoFiltroAcustico() {
        final String[] opcoesSom = new String[]{
                "🔊 Todos os Ambientes (Qualquer nível de som)",
                "🔉 Com Conforto Acústico / Silencioso (Até 65 dB - conversa e TalkBack)",
                "🎉 Ambientes Animados / Com Som (Acima de 65 dB - música ao vivo e agito)"
        };

        new AlertDialog.Builder(this)
                .setTitle("Perfil de Som e Conforto Acústico")
                .setItems(opcoesSom, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        if (which == 0) {
                            filtroAcusticoAtual = ModoFiltroAcustico.TODOS;
                        } else if (which == 1) {
                            filtroAcusticoAtual = ModoFiltroAcustico.COM_CONFORTO;
                        } else {
                            filtroAcusticoAtual = ModoFiltroAcustico.COM_SOM_ANIMADO;
                        }

                        atualizarRotulosFiltros();
                        renderizarListaEstabelecimentos();
                        List<Estabelecimento> visiveis = obterEstabelecimentosFiltrados();
                        if (!visiveis.isEmpty()) {
                            selecionarEstabelecimento(visiveis.get(0), false, false);
                        }

                        String msg = "Filtro de som atualizado: " + filtroAcusticoAtual.rotuloBotao + ". " +
                                visiveis.size() + " estabelecimentos encontrados.";
                        atualizarPainelEFalar(msg, msg);
                    }
                })
                .setNegativeButton("Fechar", null)
                .show();
    }

    // --- INTEGRAÇÃO COM O GOOGLE MAPS (ROTA GUIADA E BUSCA DE BARES NO MAPA) ---

    private void abrirBarNoGoogleMaps(Estabelecimento est, boolean iniciarNavegacao) {
        if (est == null) return;

        String consulta = est.nome + ", " + est.bairro + ", " + est.cidade + " - " + est.uf;
        String msg = "Abrindo o Google Maps para " + est.nome + " em " + est.cidade + ", " + est.estado + ".";
        atualizarPainelEFalar(msg, msg);
        Toast.makeText(this, "Abrindo Google Maps: " + est.nome + " (" + est.cidade + "/" + est.uf + ")", Toast.LENGTH_LONG).show();

        try {
            Uri uriGeo = Uri.parse("geo:" + est.latitude + "," + est.longitude + "?q=" + Uri.encode(consulta));
            Intent mapIntent = new Intent(Intent.ACTION_VIEW, uriGeo);
            mapIntent.setPackage("com.google.android.apps.maps");
            if (mapIntent.resolveActivity(getPackageManager()) != null) {
                startActivity(mapIntent);
                return;
            }
        } catch (Exception ignored) {
        }

        // Fallback para qualquer app de mapas ou navegador com Google Maps oficial
        try {
            Uri uriWeb = Uri.parse("https://www.google.com/maps/search/?api=1&query=" + Uri.encode(consulta));
            Intent webIntent = new Intent(Intent.ACTION_VIEW, uriWeb);
            startActivity(webIntent);
        } catch (Exception e) {
            Toast.makeText(this, "Não foi possível abrir o Google Maps.", Toast.LENGTH_SHORT).show();
        }
    }

    private void explorarBaresDaCidadeNoGoogleMaps() {
        explorarBaresNoGoogleMaps(null);
    }

    /**
     * Abre a busca de bares e estabelecimentos diretamente no Google Maps.
     */
    private void explorarBaresNoGoogleMaps(String consultaOuCidade) {
        String queryMaps;
        if (consultaOuCidade != null && !consultaOuCidade.trim().isEmpty()) {
            String cNorm = normalizarTexto(consultaOuCidade);
            EstadoInfo st = detectarEstadoNoTexto(cNorm);
            String cid = detectarCidadeNoTexto(cNorm, st);
            if (cid != null) {
                queryMaps = "bares e restaurantes em " + cid + ", " + (st != null ? st.uf : "PE");
            } else {
                queryMaps = "bares em " + consultaOuCidade;
            }
        } else if (!cidadeFiltroAtual.equals("TODAS")) {
            queryMaps = "bares e restaurantes em " + cidadeFiltroAtual + " - " + ufFiltroAtual;
        } else if (estabelecimentoSelecionado != null) {
            queryMaps = "bares e restaurantes em " + estabelecimentoSelecionado.cidade + " - " + estabelecimentoSelecionado.uf;
        } else {
            queryMaps = "bares e restaurantes em Recife - PE";
        }

        String msg = "Abrindo o Google Maps para buscar " + queryMaps + "...";
        atualizarPainelEFalar("🗺️ " + msg, msg);
        Toast.makeText(this, "Google Maps: " + queryMaps, Toast.LENGTH_LONG).show();

        try {
            Uri uriGeo = Uri.parse("geo:0,0?q=" + Uri.encode(queryMaps));
            Intent mapIntent = new Intent(Intent.ACTION_VIEW, uriGeo);
            mapIntent.setPackage("com.google.android.apps.maps");
            if (mapIntent.resolveActivity(getPackageManager()) != null) {
                startActivity(mapIntent);
                return;
            }
        } catch (Exception ignored) {
        }

        try {
            Uri uriWeb = Uri.parse("https://www.google.com/maps/search/?api=1&query=" + Uri.encode(queryMaps));
            Intent webIntent = new Intent(Intent.ACTION_VIEW, uriWeb);
            startActivity(webIntent);
        } catch (Exception e) {
            Toast.makeText(this, "Não foi possível abrir o Google Maps.", Toast.LENGTH_SHORT).show();
        }
    }

    public static class DadosBarMaps {
        public final String nomeBar;
        public final String endereco;
        public final String cidade;
        public final String uf;
        public final boolean temCardapioSugerido;

        public DadosBarMaps(String nomeBar, String endereco, String cidade, String uf, boolean temCardapioSugerido) {
            this.nomeBar = nomeBar;
            this.endereco = endereco;
            this.cidade = cidade;
            this.uf = uf;
            this.temCardapioSugerido = temCardapioSugerido;
        }
    }

    public static boolean ehUfValidaEstatica(String uf) {
        if (uf == null || uf.length() != 2) return false;
        for (int i = 0; i < ESTADOS_BRASIL.length; i++) {
            if (ESTADOS_BRASIL[i].uf.equalsIgnoreCase(uf)) {
                return true;
            }
        }
        return false;
    }

    public static String extrairNomeBarDeUriDoMapsEstatico(Uri uri) {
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

    public static DadosBarMaps extrairDadosDetalhadosDoMaps(String subject, String text, Uri uri, String cidadePadrao, String ufPadrao) {
        String candidatoNome = "";
        String candidatoEndereco = "";

        // 1. Extração do Subject se preenchido e não genérico
        if (subject != null && !subject.trim().isEmpty()) {
            String s = subject.trim();
            if (!s.startsWith("http://") && !s.startsWith("https://") &&
                    !s.equalsIgnoreCase("Google Maps") &&
                    !s.toLowerCase(Locale.ROOT).contains("local compartilhado") &&
                    !s.toLowerCase(Locale.ROOT).contains("veja este lugar")) {
                candidatoNome = s;
            }
        }

        // 2. Limpeza do texto bruto
        String textoLimpo = text != null ? text.trim() : "";
        textoLimpo = textoLimpo.replaceAll("https?://\\S+", " ")
                .replaceAll("(?i)veja este lugar no google maps:?", " ")
                .replaceAll("(?i)confira este lugar no google maps:?", " ")
                .replaceAll("(?i)compartilhado via google maps", " ")
                .replaceAll("(?i)veja no maps:?", " ")
                .replaceAll("\\r", " ")
                .trim();

        // Trata parênteses antes de dividir por hífen/vírgula (ex: "Bodega Mestre Vitalino (Caruaru - PE)")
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

        // 3. Se ainda sem nome, tenta extrair da URI
        if (candidatoNome.isEmpty() && uri != null) {
            candidatoNome = extrairNomeBarDeUriDoMapsEstatico(uri);
        }

        // 4. Limpeza de formatações acessórias no nome do bar
        candidatoNome = candidatoNome.replaceAll(",?\\s*\\d{5}\\-?\\d{3}$", "").trim();
        candidatoNome = candidatoNome.replaceAll("^[\\-\\.,/\\s]+|[\\-\\.,/\\s]+$", "").trim();

        // 5. Detectar UF
        String textoGeral = (candidatoNome + " " + candidatoEndereco + " " + conteudoParenteses).toUpperCase(Locale.ROOT);
        String uf = "";
        java.util.regex.Matcher mUfFim = java.util.regex.Pattern.compile("[\\-,/\\s\\(]+([A-Z]{2})[\\)\\s,\\.]*").matcher(textoGeral);
        while (mUfFim.find()) {
            String candUf = mUfFim.group(1);
            if (ehUfValidaEstatica(candUf)) {
                uf = candUf;
            }
        }

        // 6. Detectar Cidade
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

        return new DadosBarMaps(candidatoNome, candidatoEndereco, cidade, uf, ehValido);
    }

    /**
     * Recebe um bar ou restaurante compartilhado ou aberto diretamente pelo Google Maps
     * (via botão "Compartilhar" no Google Maps -> "Comanda Falada" ou link de mapa)
     * e traz o cardápio específico daquele estabelecimento. Se não possuir cardápio,
     * informa com clareza e NUNCA abre o cardápio de outro bar.
     */
    private boolean tratarIntentRecebidaDoGoogleMaps(Intent intent) {
        sessaoConversacionalLunaAtiva = false;
        if (intent == null) return false;
        String action = intent.getAction();
        if (action == null) return false;

        String subject = null;
        String text = null;
        Uri dataUri = null;

        if (Intent.ACTION_SEND.equals(action)) {
            subject = intent.getStringExtra(Intent.EXTRA_SUBJECT);
            text = intent.getStringExtra(Intent.EXTRA_TEXT);
        } else if (Intent.ACTION_VIEW.equals(action)) {
            dataUri = intent.getData();
        } else {
            return false;
        }

        processarCompartilhamentoGoogleMaps(subject, text, dataUri);
        return true;
    }

    /**
     * Busca estabelecimento correspondente ao local compartilhado pelo Google Maps,
     * respeitando rigorosamente a cidade informada para nunca abrir um bar homônimo de outra cidade.
     */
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

    private void processarCompartilhamentoGoogleMaps(String subject, String text, Uri dataUri) {
        String cidRef = !cidadeFiltroAtual.equals("TODAS") ? cidadeFiltroAtual : (localizacaoAtualDetectada != null ? localizacaoAtualDetectada.cidade : "Recife");
        String ufRef = !ufFiltroAtual.equals("TODOS") ? ufFiltroAtual : (localizacaoAtualDetectada != null ? localizacaoAtualDetectada.uf : "PE");

        DadosBarMaps dados = extrairDadosDetalhadosDoMaps(subject, text, dataUri, cidRef, ufRef);

        if (dados == null || dados.nomeBar.trim().isEmpty() || !dados.temCardapioSugerido) {
            String aviso = "O estabelecimento compartilhado pelo Google Maps não possui cardápio cadastrado na Comanda Falada.";
            atualizarPainelEFalar("❌ " + aviso, aviso);
            return;
        }

        // 1. Procura se já existe no catálogo na cidade correta
        Estabelecimento encontrado = buscarEstabelecimentoParaMaps(catalogoEstabelecimentos, dados);

        if (encontrado != null) {
            // Se o estabelecimento encontrado não possui itens de cardápio, informa e NÃO abre cardápio de outro bar!
            if (encontrado.cardapio == null || encontrado.cardapio.isEmpty()) {
                String aviso = "O estabelecimento " + encontrado.nome + " (" + encontrado.cidade + "/" + encontrado.uf + ") não possui cardápio cadastrado na Comanda Falada.";
                atualizarPainelEFalar("❌ " + aviso, aviso);
                return;
            }

            regiaoFiltroAtual = encontrado.regiao;
            ufFiltroAtual = encontrado.uf;
            cidadeFiltroAtual = encontrado.cidade;
            categoriaFiltroAtual = "Todas as Categorias (Para Comer e Consumir)";
            filtroAcusticoAtual = ModoFiltroAcustico.TODOS;
            termoBuscaAtual = "";
            atualizarRotulosFiltros();
            selecionarEstabelecimento(encontrado, true, false);
            if (etBuscaQualquerBar != null) etBuscaQualquerBar.setText(encontrado.nome);

            String avisoMaps = "📍 Recebido do Google Maps: cardápio completo de " + encontrado.nome +
                    " (" + encontrado.cidade + "/" + encontrado.uf + ") com " +
                    encontrado.cardapio.size() + " itens aberto automaticamente! " +
                    "Escolha os itens para a IA somar na comanda.";
            atualizarPainelEFalar(avisoMaps, avisoMaps);
            rolarParaCardapioEAbrirJanelaCompleta();
            return;
        }

        // 2. Estabelecimento não existe no catálogo: traz o cardápio do bar compartilhado!
        EstadoInfo st = buscarEstadoPorUf(dados.uf);
        if (st == null) st = encontrarEstadoPorCidade(dados.cidade);
        if (st == null) st = buscarEstadoPorUf("PE");
        if (st == null) st = ESTADOS_BRASIL[0];

        String cidadeFinal = !dados.cidade.isEmpty() ? dados.cidade : st.capital;
        String categoria = detectarCategoriaNoTexto(dados.nomeBar);
        String idGerado = "maps_" + Math.abs((dados.nomeBar + "_" + cidadeFinal + "_" + st.uf).hashCode());

        Estabelecimento novoBar = criarEstabelecimentoPorCategoria(idGerado, dados.nomeBar, categoria, st, cidadeFinal);
        if (novoBar == null || novoBar.cardapio == null || novoBar.cardapio.isEmpty()) {
            String aviso = "O estabelecimento " + dados.nomeBar + " não possui cardápio cadastrado na Comanda Falada.";
            atualizarPainelEFalar("❌ " + aviso, aviso);
            return;
        }

        catalogoEstabelecimentos.add(0, novoBar);
        if (bancoDados != null) {
            bancoDados.salvarOuAtualizarEstabelecimento(novoBar);
        }

        regiaoFiltroAtual = novoBar.regiao;
        ufFiltroAtual = novoBar.uf;
        cidadeFiltroAtual = novoBar.cidade;
        categoriaFiltroAtual = "Todas as Categorias (Para Comer e Consumir)";
        filtroAcusticoAtual = ModoFiltroAcustico.TODOS;
        termoBuscaAtual = "";
        atualizarRotulosFiltros();
        selecionarEstabelecimento(novoBar, true, false);
        if (etBuscaQualquerBar != null) etBuscaQualquerBar.setText(novoBar.nome);

        String avisoMaps = "📍 Recebido do Google Maps: cardápio completo de " + novoBar.nome +
                " (" + novoBar.cidade + "/" + novoBar.uf + ") com " +
                novoBar.cardapio.size() + " itens carregado com sucesso! " +
                "Escolha os itens para a IA somar na comanda.";
        atualizarPainelEFalar(avisoMaps, avisoMaps);
        rolarParaCardapioEAbrirJanelaCompleta();
    }

    private String extrairNomeBarDeTextoDoMaps(String bruto) {
        if (bruto == null || bruto.trim().isEmpty()) return "";
        DadosBarMaps d = extrairDadosDetalhadosDoMaps(null, bruto, null, cidadeFiltroAtual, ufFiltroAtual);
        if (d != null && !d.nomeBar.isEmpty()) {
            return d.nomeBar;
        }
        String cidRef = !cidadeFiltroAtual.equals("TODAS") ? cidadeFiltroAtual : (localizacaoAtualDetectada != null ? localizacaoAtualDetectada.cidade : "Sua Região");
        return "Bar do Google Maps (" + cidRef + ")";
    }

    private String extrairNomeBarDeUriDoMaps(Uri uri) {
        if (uri == null) return "";
        String nome = extrairNomeBarDeUriDoMapsEstatico(uri);
        if (!nome.isEmpty()) return nome;
        String cidRef = !cidadeFiltroAtual.equals("TODAS") ? cidadeFiltroAtual : (localizacaoAtualDetectada != null ? localizacaoAtualDetectada.cidade : "Sua Região");
        return "Bar Localizado no Google Maps (" + cidRef + ")";
    }

    private void abrirFluxoBarVindoDoGoogleMaps() {
        String textoClipboard = "";
        try {
            ClipboardManager cb = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cb != null && cb.hasPrimaryClip() && cb.getPrimaryClip() != null && cb.getPrimaryClip().getItemCount() > 0) {
                CharSequence cs = cb.getPrimaryClip().getItemAt(0).getText();
                if (cs != null) textoClipboard = cs.toString().trim();
            }
        } catch (Exception ignored) {
        }

        final String textoClipboardFinal = textoClipboard;
        final String clipLimpo = extrairNomeBarDeTextoDoMaps(textoClipboard);
        final boolean temClipUtil = !clipLimpo.isEmpty() && clipLimpo.length() >= 3 && !clipLimpo.startsWith("000201");

        final List<String> opcoes = new ArrayList<String>();
        if (temClipUtil) {
            opcoes.add("📋 Abrir Cardápio do Local Copiado: " + clipLimpo);
        }
        opcoes.add("🗺️ Abrir Google Maps Agora (No Maps: toque em Compartilhar -> Comanda Falada)");
        opcoes.add("🍽️ Simular Bar Compartilhado do Maps: Bar Cais do Sertão (Recife - PE)");
        opcoes.add("🍽️ Simular Bar Compartilhado do Maps: Mirante do Alto da Sé (Olinda - PE)");
        opcoes.add("🍽️ Simular Bar Compartilhado do Maps: Bodega Mestre Vitalino (Caruaru - PE)");
        opcoes.add("🍽️ Simular Bar Compartilhado do Maps: Bar & Bistrô Esquina Paulista (São Paulo - SP)");

        new AlertDialog.Builder(this)
                .setTitle("Cardápio pelo Google Maps")
                .setItems(opcoes.toArray(new String[0]), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String escolha = opcoes.get(which);
                        if (temClipUtil && which == 0) {
                            Intent intentClip = new Intent(Intent.ACTION_SEND);
                            intentClip.setType("text/plain");
                            intentClip.putExtra(Intent.EXTRA_TEXT, textoClipboardFinal);
                            tratarIntentRecebidaDoGoogleMaps(intentClip);
                        } else if (escolha.startsWith("🗺️")) {
                            explorarBaresDaCidadeNoGoogleMaps();
                        } else {
                            int idx = escolha.indexOf(": ");
                            String localSimulado = idx > 0 ? escolha.substring(idx + 2) : escolha;
                            Intent intentSimulada = new Intent(Intent.ACTION_SEND);
                            intentSimulada.setType("text/plain");
                            intentSimulada.putExtra(Intent.EXTRA_SUBJECT, localSimulado);
                            intentSimulada.putExtra(Intent.EXTRA_TEXT, localSimulado + " https://maps.app.goo.gl/exemplo");
                            tratarIntentRecebidaDoGoogleMaps(intentSimulada);
                        }
                    }
                })
                .setNegativeButton("Fechar", null)
                .show();
    }

    private void abrirDialogoSugestoesDeBusca() {
        final String[] exemplos = new String[]{
                "Instituto & Castelo Brennand + Café do Museu (Recife - PE)",
                "Padaria, Confeitaria & Café Colonial do Parque (Recife - PE)",
                "Pizzaria & Hamburgueria Forno de Pedra (Recife - PE)",
                "Mercado de São José & Polo Cultural (Recife - PE)",
                "Sorveteria, Açaí & Tapiocaria da Orla (Recife - PE)",
                "Complexo Gastronômico Bodódromo (Petrolina - PE)",
                "Mirante & Tapioquinha do Alto da Sé (Olinda - PE)",
                "Bodega & Bar Mestre Vitalino (Caruaru - PE)"
        };
        new AlertDialog.Builder(this)
                .setTitle("Localizar estabelecimento")
                .setItems(exemplos, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        etBuscaQualquerBar.setText(exemplos[which]);
                        localizarQualquerBarComCardapio(exemplos[which]);
                    }
                })
                .setNegativeButton("Fechar", null)
                .show();
    }

    private void atualizarRotulosFiltros() {
        btnFiltroRegiao.setText("Região: " + regiaoFiltroAtual);
        btnFiltroRegiao.setContentDescription("Filtrar por Região do Brasil. Atual: " + regiaoFiltroAtual);

        String textoEstado = "Todos os Estados";
        if (!ufFiltroAtual.equals("TODOS")) {
            EstadoInfo st = buscarEstadoPorUf(ufFiltroAtual);
            if (st != null) {
                textoEstado = st.nome + " (" + st.uf + ")";
            } else {
                textoEstado = ufFiltroAtual;
            }
        }
        btnFiltroEstado.setText("Estado: " + textoEstado);
        btnFiltroEstado.setContentDescription("Filtrar por Estado. Atual: " + textoEstado);

        String textoCidade = cidadeFiltroAtual.equals("TODAS") ? "Todas as Cidades" : cidadeFiltroAtual;
        btnFiltroCidade.setText("Cidade: " + textoCidade);
        btnFiltroCidade.setContentDescription("Filtrar por Cidade. Atual: " + textoCidade);

        btnFiltroCategoria.setText("Categoria: " + categoriaFiltroAtual);
        btnFiltroCategoria.setContentDescription("Filtrar por Categoria. Atual: " + categoriaFiltroAtual);

        if (btnFiltroAcustico != null) {
            btnFiltroAcustico.setText(filtroAcusticoAtual.rotuloBotao);
            btnFiltroAcustico.setContentDescription(
                    "Filtro de Conforto Acústico. Atual: " + filtroAcusticoAtual.descricaoTalkBack
            );
        }

        if (estabelecimentoSelecionado != null) {
            btnGoogleMapsRota.setText("Rota no Maps: " + estabelecimentoSelecionado.nome);
            btnGoogleMapsRota.setContentDescription("Abrir rota no Google Maps para " + estabelecimentoSelecionado.nome + " em " + estabelecimentoSelecionado.cidade);
        }
    }

    private EstadoInfo buscarEstadoPorUf(String uf) {
        for (int i = 0; i < ESTADOS_BRASIL.length; i++) {
            if (ESTADOS_BRASIL[i].uf.equalsIgnoreCase(uf)) {
                return ESTADOS_BRASIL[i];
            }
        }
        return null;
    }

    private EstadoInfo encontrarEstadoPorCidade(String nomeCidade) {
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

    private String detectarCidadeNoTexto(String textoNorm, EstadoInfo stPreferido) {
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

    private EstadoInfo detectarEstadoNoTexto(String textoNorm) {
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

    /**
     * Busca o melhor estabelecimento para uma consulta textual, priorizando sempre a cidade
     * explicitada na consulta ou a cidade atualmente filtrada antes de buscar em outras cidades.
     */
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

    private void localizarQualquerBarComCardapio(String consultaOriginal) {
        String norm = normalizarTexto(consultaOriginal);
        if (norm.isEmpty()) return;

        if (norm.contains("maps") || norm.contains("nomeps") || norm.contains("no mapa") || norm.contains("mapa")) {
            explorarBaresNoGoogleMaps(consultaOriginal);
            return;
        }

        if (ehIntencaoDeBuscaOuFiltroBares(norm)) {
            buscarEListarBaresLuna(consultaOriginal);
            return;
        }

        Estabelecimento encontrado = buscarMelhorEstabelecimentoPorConsulta(
                catalogoEstabelecimentos,
                consultaOriginal,
                cidadeFiltroAtual,
                ufFiltroAtual
        );

        if (encontrado != null) {
            regiaoFiltroAtual = encontrado.regiao;
            ufFiltroAtual = encontrado.uf;
            cidadeFiltroAtual = encontrado.cidade;
            categoriaFiltroAtual = "Todas as Categorias (Para Comer e Consumir)";
            filtroAcusticoAtual = ModoFiltroAcustico.TODOS;
            termoBuscaAtual = "";
            atualizarRotulosFiltros();
            selecionarEstabelecimento(encontrado, true, false);

            String msgVisual = "✅ Local Localizado:\n" +
                    "• " + encontrado.nome + " [" + encontrado.tipo + "] — " + encontrado.cidade + "/" + encontrado.uf + "\n" +
                    "• Conforto Acústico: " + encontrado.decibeisMedio + " dB (" + encontrado.nivelRuido + ")\n" +
                    "• Cardápio Completo: " + encontrado.cardapio.size() + " itens disponíveis abaixo e na janela rápida!";
            String msgFalada = "Local encontrado: " + encontrado.nome + ", na cidade de " + encontrado.cidade +
                    ". O cardápio completo com " + encontrado.cardapio.size() + " itens está aberto!";
            atualizarPainelEFalar(msgVisual, msgFalada);
            rolarParaCardapioEAbrirJanelaCompleta();
        } else {
            // Se o estabelecimento não existe no catálogo, NUNCA inventar bar fictício nem abrir cardápio!
            String cid = !cidadeFiltroAtual.equals("TODAS") ? cidadeFiltroAtual : (localizacaoAtualDetectada != null ? localizacaoAtualDetectada.cidade : "sua cidade");
            List<Estabelecimento> listaEst = obterEstabelecimentosFiltrados();
            if (listaEst.isEmpty()) listaEst = catalogoEstabelecimentos;
            StringBuilder sbNomes = new StringBuilder();
            int max = Math.min(3, listaEst.size());
            for (int i = 0; i < max; i++) {
                sbNomes.append(listaEst.get(i).nome);
                if (i < max - 1) sbNomes.append(", ");
            }

            String msgVisual = "❌ Estabelecimento não encontrado: \"" + consultaOriginal + "\"\n\n" +
                    "Nenhum bar com esse nome existe no catálogo.\n" +
                    "Bares cadastrados em " + cid + ":\n" + sbNomes.toString() + "\n\n" +
                    "Escolha um dos bares existentes ou toque em 'Solicitar Ajuda da Luna'.";
            String msgFalada = "Não encontrei nenhum estabelecimento com o nome " + consultaOriginal +
                    ". Temos os seguintes bares em " + cid + ": " + sbNomes.toString() +
                    ". Diga o nome ou número do bar que você prefere.";
            if (sessaoConversacionalLunaAtiva) {
                lunaFalarEChamarReconhecimentoVoz(msgVisual, msgFalada, REQ_VOZ_ESCOLHER_ESTABELECIMENTO, "Luna ouvindo: diga o nome ou número do bar...");
            } else {
                atualizarPainelEFalar(msgVisual, msgFalada);
            }
        }
    }

    private String detectarCategoriaNoTexto(String norm) {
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
        if (!categoriaFiltroAtual.startsWith("Todas as Categorias")) {
            return categoriaFiltroAtual;
        }
        return "Restaurantes, Bistrôs e Self-Service";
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

    public static class PerfilBarEcossistema {
        public final String nomeSufixo;
        public final String categoria;
        public final String bairro;
        public final int decibeis;
        public final String nivelRuido;
        public final double dLat;
        public final double dLon;

        public PerfilBarEcossistema(String nomeSufixo, String categoria, String bairro, int decibeis, String nivelRuido, double dLat, double dLon) {
            this.nomeSufixo = nomeSufixo;
            this.categoria = categoria;
            this.bairro = bairro;
            this.decibeis = decibeis;
            this.nivelRuido = nivelRuido;
            this.dLat = dLat;
            this.dLon = dLon;
        }
    }

    /**
     * Garante um ecossistema completo de estabelecimentos (>= 10 locais diversificados) para qualquer
     * cidade do Brasil com integração contínua ao Google Maps, cobrindo todas as categorias gastronômicas,
     * níveis acústicos e cardápio estruturado com persistência no banco SQLite.
     */
    public void garantirEcossistemaCompletoDeBaresNaCidade(EstadoInfo st, String cidade) {
        popularEcossistemaCompletoNaLista(st, cidade, catalogoEstabelecimentos, bancoDados);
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

    private void garantirBarComCardapioNaCidade(EstadoInfo st, String cidade) {
        if (st == null || cidade == null || cidade.trim().isEmpty()) return;
        garantirEcossistemaCompletoDeBaresNaCidade(st, cidade);
        String catAlvo = categoriaFiltroAtual.startsWith("Todas as Categorias")
                ? "Restaurantes, Bistrôs e Self-Service"
                : categoriaFiltroAtual;
        garantirEstabelecimentoNaCidadeECategoria(st, cidade, catAlvo);
    }

    private void garantirEstabelecimentoNaCidadeECategoria(EstadoInfo st, String cidade, String categoria) {
        if (st == null || cidade == null || cidade.trim().isEmpty()) return;
        for (int i = 0; i < catalogoEstabelecimentos.size(); i++) {
            Estabelecimento est = catalogoEstabelecimentos.get(i);
            if (est.uf.equalsIgnoreCase(st.uf) && est.cidade.equalsIgnoreCase(cidade) && pertenceACategoria(est, categoria)) {
                return;
            }
        }
        String prefixoNome;
        String cNorm = normalizarTexto(categoria);
        if (cNorm.contains("padarias")) {
            prefixoNome = "Padaria & Café Central de " + cidade;
        } else if (cNorm.contains("pizzarias")) {
            prefixoNome = "Pizzaria & Hamburgueria Artesanal de " + cidade;
        } else if (cNorm.contains("churrascarias")) {
            prefixoNome = "Churrascaria & Peixaria Brasa de " + cidade;
        } else if (cNorm.contains("sorveterias")) {
            prefixoNome = "Tapiocaria, Açaí & Sorveteria de " + cidade;
        } else if (cNorm.contains("mercados")) {
            prefixoNome = "Mercado Gastronômico & Bistrô de " + cidade;
        } else if (cNorm.contains("bares")) {
            prefixoNome = "Bar & Petiscaria Estação de " + cidade;
        } else {
            prefixoNome = "Restaurante & Cozinha Regional de " + cidade;
        }

        Estabelecimento novo = criarEstabelecimentoPorCategoria(
                "loc_" + Math.abs((cidade + "_" + st.uf + "_" + categoria).hashCode()),
                prefixoNome,
                categoria,
                st,
                cidade
        );
        catalogoEstabelecimentos.add(0, novo);
        if (bancoDados != null) {
            bancoDados.salvarOuAtualizarEstabelecimento(novo);
        }
    }

    private Estabelecimento criarEstabelecimentoPorCategoria(
            String idPrefix,
            String nomeLocal,
            String categoria,
            EstadoInfo st,
            String cidade
    ) {
        EngineIALocalizacao.CidadeCentroid centroid = EngineIALocalizacao.buscarCentroidCidade(cidade, st.uf);
        double lat = centroid != null ? centroid.latitude : st.lat;
        double lon = centroid != null ? centroid.longitude : st.lon;
        return criarEstabelecimentoPorCategoriaEGeo(
                idPrefix,
                nomeLocal,
                categoria,
                st,
                cidade,
                "Centro / Ponto de Visitação",
                lat,
                lon,
                55,
                "Baixo (Confortável)"
        );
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

    private Estabelecimento criarEstabelecimentoComCardapioRegional(
            String idPrefix,
            String nomeBar,
            EstadoInfo st,
            String cidade
    ) {
        EngineIALocalizacao.CidadeCentroid centroid = EngineIALocalizacao.buscarCentroidCidade(cidade, st.uf);
        double lat = centroid != null ? centroid.latitude : st.lat;
        double lon = centroid != null ? centroid.longitude : st.lon;
        return criarEstabelecimentoComCardapioRegionalEGeo(
                idPrefix,
                nomeBar,
                st,
                cidade,
                "Centro / Polo Gastronômico",
                lat,
                lon,
                57,
                "Baixo (Confortável)"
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

    private void carregarGrafoNacionalDeBares() {
        catalogoEstabelecimentos.clear();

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
    }

    /**
     * Inicialização instantânea na Main Thread (< 15 ms): carrega apenas o catálogo base em memória
     * e prepara a sessão zerada para exibir o primeiro frame imediatamente sem I/O de disco nem IPC.
     */
    private void inicializarCatalogoBaseInstantaneo() {
        carregarGrafoNacionalDeBares();
        if (!catalogoEstabelecimentos.isEmpty()) {
            estabelecimentoSelecionado = catalogoEstabelecimentos.get(0);
        }
        ultimoBarSalvoSessao = null;
        usuarioDecidiuSobreUltimoBar = true;
        barEscolhidoPeloUsuario = false;
        quantidadesComanda.clear();
        ultimoSubtotalCentavos = 0;
        ultimaTaxaServicoCentavos = 0;
        ultimoTotalCentavos = 0;
    }

    /**
     * Executa toda a carga pesada fora da Main Thread após o primeiro frame pintar na tela:
     * 1. Expansão do ecossistema das cidades-chave em memória;
     * 2. Leitura/sincronização do banco SQLite em transação em lote;
     * 3. Detecção dos aplicativos de bancos instalados (evitando 17 IPCs de PackageManager no onCreate);
     * 4. Atualização segura da interface e detecção silenciosa de localização na volta à UI Thread.
     */
    private void iniciarCargaAssincronaPosAbertura() {
        final List<Estabelecimento> snapshotBase = new ArrayList<Estabelecimento>(catalogoEstabelecimentos);
        executorBackground.execute(new Runnable() {
            @Override
            public void run() {
                final List<Estabelecimento> extrasGerados = new ArrayList<Estabelecimento>();
                final List<Estabelecimento> listaTrabalho = new ArrayList<Estabelecimento>(snapshotBase);
                Map<String, Estabelecimento> mapaPorId = new LinkedHashMap<String, Estabelecimento>();
                for (int i = 0; i < listaTrabalho.size(); i++) {
                    Estabelecimento e = listaTrabalho.get(i);
                    mapaPorId.put(e.id, e);
                }

                // 1. Gera ecossistema completo das cidades-chave fora da Main Thread
                EstadoInfo stPe = buscarEstadoPorUf("PE");
                if (stPe != null) {
                    int antes = listaTrabalho.size();
                    popularEcossistemaCompletoNaLista(stPe, "São Lourenço da Mata", listaTrabalho, null);
                    popularEcossistemaCompletoNaLista(stPe, "Recife", listaTrabalho, null);
                    popularEcossistemaCompletoNaLista(stPe, "Caruaru", listaTrabalho, null);
                    popularEcossistemaCompletoNaLista(stPe, "Olinda", listaTrabalho, null);
                    popularEcossistemaCompletoNaLista(stPe, "Camaragibe", listaTrabalho, null);
                    for (int i = antes; i < listaTrabalho.size(); i++) {
                        Estabelecimento novo = listaTrabalho.get(i);
                        mapaPorId.put(novo.id, novo);
                        extrasGerados.add(novo);
                    }
                }

                // 2. Sincroniza/carrega SQLite fora da Main Thread
                ComandaBancoDadosHelper.EstadoSessaoSalva sessaoCarregada = null;
                final List<Estabelecimento> extrasDoBanco = new ArrayList<Estabelecimento>();
                if (bancoDados != null) {
                    try {
                        List<Estabelecimento> salvosNoBanco = bancoDados.carregarEstabelecimentosDoBanco();
                        if (salvosNoBanco.isEmpty()) {
                            bancoDados.sincronizarCatalogoNoBanco(listaTrabalho);
                        } else {
                            List<Estabelecimento> faltantesNoBanco = new ArrayList<Estabelecimento>();
                            Map<String, Estabelecimento> idsNoBanco = new LinkedHashMap<String, Estabelecimento>();
                            for (int i = 0; i < salvosNoBanco.size(); i++) {
                                Estabelecimento estBanco = salvosNoBanco.get(i);
                                idsNoBanco.put(estBanco.id, estBanco);
                                if (!mapaPorId.containsKey(estBanco.id)) {
                                    if (estBanco.cardapio.size() < 12) {
                                        completarCardapioDoEstabelecimento(estBanco);
                                    }
                                    mapaPorId.put(estBanco.id, estBanco);
                                    extrasDoBanco.add(estBanco);
                                }
                            }
                            for (int i = 0; i < listaTrabalho.size(); i++) {
                                Estabelecimento estMem = listaTrabalho.get(i);
                                if (!idsNoBanco.containsKey(estMem.id)) {
                                    faltantesNoBanco.add(estMem);
                                }
                            }
                            if (!faltantesNoBanco.isEmpty()) {
                                bancoDados.sincronizarCatalogoNoBanco(faltantesNoBanco);
                            }
                        }
                        sessaoCarregada = bancoDados.carregarConfiguracaoSessao();
                    } catch (Exception ignored) {
                        // Fallback seguro em memória
                    }
                }

                // 3. Detecta aplicativos de bancos instalados fora da Main Thread (elimina 17 IPCs no onCreate)
                final List<BancoAppInfo> bancosDetectados = detectarBancosInstaladosNoCelular();
                final ComandaBancoDadosHelper.EstadoSessaoSalva sessaoFinal = sessaoCarregada;

                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (!podeExibirDialogoNaActivity(isFinishing(), isDestroyed())) {
                            return;
                        }
                        Map<String, Estabelecimento> existentesUi = new LinkedHashMap<String, Estabelecimento>();
                        for (int i = 0; i < catalogoEstabelecimentos.size(); i++) {
                            existentesUi.put(catalogoEstabelecimentos.get(i).id, catalogoEstabelecimentos.get(i));
                        }
                        boolean houveAdicao = false;
                        for (int i = 0; i < extrasGerados.size(); i++) {
                            Estabelecimento e = extrasGerados.get(i);
                            if (!existentesUi.containsKey(e.id)) {
                                catalogoEstabelecimentos.add(e);
                                existentesUi.put(e.id, e);
                                houveAdicao = true;
                            }
                        }
                        for (int i = 0; i < extrasDoBanco.size(); i++) {
                            Estabelecimento e = extrasDoBanco.get(i);
                            if (!existentesUi.containsKey(e.id)) {
                                catalogoEstabelecimentos.add(e);
                                existentesUi.put(e.id, e);
                                houveAdicao = true;
                            }
                        }
                        if (sessaoFinal != null) {
                            tetoGastosCentavos = sessaoFinal.tetoGastosCentavos;
                            adicionarTaxaDezPorCento = sessaoFinal.adicionarTaxaDezPorCento;
                            if (btnAlterarTeto != null) {
                                btnAlterarTeto.setText("Teto: R$ " + (tetoGastosCentavos / 100));
                            }
                            recalcularComanda();
                        }
                        bancosInstaladosCache = bancosDetectados;
                        renderizarBancosInstaladosComLista(bancosDetectados);
                        if (houveAdicao) {
                            renderizarListaEstabelecimentos();
                        }
                        obterLocalizacaoAtualViaIa(false);
                    }
                });
            }
        });
    }

    /**
     * Inicializa o Banco de Dados Relacional SQLite (mantido para compatibilidade auxiliar).
     */
    private void inicializarCatalogoESessaoComBancoSQLite() {
        carregarGrafoNacionalDeBares();
        if (bancoDados == null) {
            if (!catalogoEstabelecimentos.isEmpty()) {
                estabelecimentoSelecionado = catalogoEstabelecimentos.get(0);
            }
            return;
        }

        try {
            List<Estabelecimento> salvosNoBanco = bancoDados.carregarEstabelecimentosDoBanco();
            if (salvosNoBanco.isEmpty()) {
                bancoDados.sincronizarCatalogoNoBanco(catalogoEstabelecimentos);
            } else {
                Map<String, Estabelecimento> mapaBase = new LinkedHashMap<String, Estabelecimento>();
                for (int i = 0; i < catalogoEstabelecimentos.size(); i++) {
                    Estabelecimento e = catalogoEstabelecimentos.get(i);
                    mapaBase.put(e.id, e);
                }
                List<Estabelecimento> novosParaSincronizar = new ArrayList<Estabelecimento>();
                for (int i = 0; i < salvosNoBanco.size(); i++) {
                    Estabelecimento estBanco = salvosNoBanco.get(i);
                    completarCardapioDoEstabelecimento(estBanco);
                    if (mapaBase.containsKey(estBanco.id)) {
                        Estabelecimento estBase = mapaBase.get(estBanco.id);
                        for (int k = 0; k < estBanco.cardapio.size(); k++) {
                            adicionarSeNaoExistir(estBase, estBanco.cardapio.get(k));
                        }
                    } else {
                        catalogoEstabelecimentos.add(estBanco);
                    }
                }
                if (!novosParaSincronizar.isEmpty()) {
                    bancoDados.sincronizarCatalogoNoBanco(novosParaSincronizar);
                }
            }

            ComandaBancoDadosHelper.EstadoSessaoSalva sessao = bancoDados.carregarConfiguracaoSessao();
            if (sessao != null) {
                tetoGastosCentavos = sessao.tetoGastosCentavos;
                adicionarTaxaDezPorCento = sessao.adicionarTaxaDezPorCento;
                if (btnAlterarTeto != null) {
                    btnAlterarTeto.setText("Teto: R$ " + (tetoGastosCentavos / 100));
                }
            }

            // Garante que TODOS os estabelecimentos do catálogo fiquem com cardápio completo em uma única sincronização
            List<Estabelecimento> paraAtualizarNoBanco = new ArrayList<Estabelecimento>();
            for (int i = 0; i < catalogoEstabelecimentos.size(); i++) {
                Estabelecimento est = catalogoEstabelecimentos.get(i);
                if (est.cardapio.size() < 12) {
                    completarCardapioDoEstabelecimento(est);
                    paraAtualizarNoBanco.add(est);
                }
            }
            if (!paraAtualizarNoBanco.isEmpty()) {
                bancoDados.sincronizarCatalogoNoBanco(paraAtualizarNoBanco);
            }
        } catch (Exception ignored) {
            // Fallback seguro em memória: nunca derruba o aplicativo por falha de SQLite
        }

        if (!catalogoEstabelecimentos.isEmpty()) {
            estabelecimentoSelecionado = catalogoEstabelecimentos.get(0);
        }

        // O usuário deve começar SEMPRE DO 0: limpa comanda e sessão anterior
        ultimoBarSalvoSessao = null;
        usuarioDecidiuSobreUltimoBar = true;
        barEscolhidoPeloUsuario = false;
        quantidadesComanda.clear();
        ultimoSubtotalCentavos = 0;
        ultimaTaxaServicoCentavos = 0;
        ultimoTotalCentavos = 0;
    }

    /**
     * Garante que qualquer estabelecimento tenha um Cardápio Completo (Entradas, Pratos Principais,
     * Lanches/Porções, Bebidas sem Álcool, Cervejas/Drinks e Sobremesas/Cafeteria), evitando cardápios curtos.
     */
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

    private List<Estabelecimento> obterEstabelecimentosFiltrados() {
        List<Estabelecimento> filtrados = new ArrayList<Estabelecimento>();
        for (int i = 0; i < catalogoEstabelecimentos.size(); i++) {
            Estabelecimento est = catalogoEstabelecimentos.get(i);
            if (!regiaoFiltroAtual.equals("Todas as Regiões") && !est.regiao.equalsIgnoreCase(regiaoFiltroAtual)) {
                continue;
            }
            if (!ufFiltroAtual.equals("TODOS") && !est.uf.equalsIgnoreCase(ufFiltroAtual)) {
                continue;
            }
            if (!cidadeFiltroAtual.equals("TODAS") && !est.cidade.equalsIgnoreCase(cidadeFiltroAtual)) {
                continue;
            }
            if (!categoriaFiltroAtual.startsWith("Todas as Categorias") && !pertenceACategoria(est, categoriaFiltroAtual)) {
                continue;
            }
            if (est.cardapio == null || est.cardapio.isEmpty()) {
                continue;
            }
            if (filtroAcusticoAtual == ModoFiltroAcustico.COM_CONFORTO && est.decibeisMedio > 65) {
                continue;
            }
            if (filtroAcusticoAtual == ModoFiltroAcustico.COM_SOM_ANIMADO && est.decibeisMedio <= 65) {
                continue;
            }
            if (!termoBuscaAtual.isEmpty()) {
                String alvo = normalizarTexto(est.nome + " " + est.tipo + " " + est.cidade + " " + est.bairro + " " + est.estado + " " + est.uf + " " + est.regiao);
                if (!alvo.contains(normalizarTexto(termoBuscaAtual))) {
                    continue;
                }
            }
            filtrados.add(est);
        }
        return filtrados;
    }

    private void renderizarListaEstabelecimentos() {
        containerEstabelecimentos.removeAllViews();
        List<Estabelecimento> visiveis = obterEstabelecimentosFiltrados();

        if (visiveis.isEmpty()) {
            TextView tvVazio = new TextView(this);
            tvVazio.setText("Nenhum bar encontrado com esse filtro. Digite qualquer nome de bar na caixa acima e toque em 'Localizar Bar / Cardápio'!");
            tvVazio.setTextColor(Color.parseColor("#FCA5A5"));
            tvVazio.setTextSize(14f);
            tvVazio.setPadding(12, 12, 12, 12);
            containerEstabelecimentos.addView(tvVazio);
            return;
        }

        boolean temFiltroCidade = cidadeFiltroAtual != null && !cidadeFiltroAtual.equals("TODAS");
        int limiteRender = calcularLimiteRenderizacaoLista(visiveis.size(), temFiltroCidade, exibirTodosEstabelecimentosExpandido);

        for (int i = 0; i < limiteRender; i++) {
            final Estabelecimento est = visiveis.get(i);
            boolean selecionado = (est == estabelecimentoSelecionado);

            LinearLayout linhaBar = new LinearLayout(this);
            linhaBar.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams lpLinha = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            lpLinha.setMargins(0, 0, 0, 14);
            linhaBar.setLayoutParams(lpLinha);

            Button btnEst = new Button(this);
            btnEst.setAllCaps(false);
            btnEst.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
            btnEst.setPadding(24, 20, 24, 20);
            btnEst.setTextSize(13.5f);
            btnEst.setTypeface(null, selecionado ? Typeface.BOLD : Typeface.NORMAL);
            btnEst.setTextColor(Color.WHITE);
            btnEst.setMinHeight(dpParaPx(54));
            String corBordaEst = selecionado ? "#FACC15" : obterCorHexConfortoAcustico(est.decibeisMedio);
            aplicarEstiloCartaoBotao(btnEst, selecionado ? "#1E40AF" : "#16223C", corBordaEst, 12f);

            String prefixo = selecionado ? "[Cardápio aberto] " : "";
            String seloConforto = formatarSeloConfortoEstabelecimento(est.decibeisMedio, est.nivelRuido);
            String textoBotao = prefixo + est.nome + "\n" +
                    "• Categoria: " + est.tipo + "\n" +
                    "• Cidade: " + est.cidade + " - " + est.uf + " (" + est.bairro + " | " + est.regiao + ")\n" +
                    "• " + seloConforto + "\n" +
                    "• Cardápio: " + est.cardapio.size() + " itens";
            btnEst.setText(textoBotao);
            btnEst.setContentDescription(
                    (selecionado ? "Cardápio aberto: " : "") + est.nome + ", " + est.tipo + ", em " + est.cidade +
                            ", " + est.estado + ". " + seloConforto +
                            ". " + est.cardapio.size() + " itens no cardápio."
            );
            final int idAcaoMaps = 0x7F0A0001;
            btnEst.setAccessibilityDelegate(new View.AccessibilityDelegate() {
                @Override
                public void onInitializeAccessibilityNodeInfo(View host, AccessibilityNodeInfo info) {
                    super.onInitializeAccessibilityNodeInfo(host, info);
                    info.addAction(new AccessibilityNodeInfo.AccessibilityAction(
                            idAcaoMaps,
                            "Abrir rota no Google Maps para " + est.nome
                    ));
                }

                @Override
                public boolean performAccessibilityAction(View host, int action, Bundle args) {
                    if (action == idAcaoMaps) {
                        sessaoConversacionalLunaAtiva = false;
                        abrirBarNoGoogleMaps(est, true);
                        return true;
                    }
                    return super.performAccessibilityAction(host, action, args);
                }
            });

            LinearLayout.LayoutParams lpEst = new LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1.0f
            );
            btnEst.setLayoutParams(lpEst);
            btnEst.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    sessaoConversacionalLunaAtiva = false;
                    mostrarConfirmacaoBarSelecionado(est);
                }
            });
            linhaBar.addView(btnEst);

            // Botão lateral direto para abrir este bar no Google Maps
            Button btnMaps = new Button(this);
            btnMaps.setAllCaps(false);
            btnMaps.setText("Maps");
            btnMaps.setTextSize(12f);
            btnMaps.setTextColor(Color.WHITE);
            btnMaps.setPadding(20, 16, 20, 16);
            btnMaps.setMinHeight(dpParaPx(54));
            aplicarEstiloCartaoBotao(btnMaps, "#92400E", "#FBBF24", 12f);
            btnMaps.setContentDescription("Abrir " + est.nome + " de " + est.cidade + " no Google Maps");
            LinearLayout.LayoutParams lpMaps = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.MATCH_PARENT
            );
            lpMaps.setMargins(8, 0, 0, 0);
            btnMaps.setLayoutParams(lpMaps);
            btnMaps.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    sessaoConversacionalLunaAtiva = false;
                    abrirBarNoGoogleMaps(est, true);
                }
            });
            linhaBar.addView(btnMaps);

            containerEstabelecimentos.addView(linhaBar);
        }

        if (limiteRender < visiveis.size()) {
            Button btnMostrarTodos = new Button(this);
            btnMostrarTodos.setAllCaps(false);
            btnMostrarTodos.setText("Mostrar todos os " + visiveis.size() + " estabelecimentos");
            btnMostrarTodos.setTextColor(Color.WHITE);
            btnMostrarTodos.setMinHeight(dpParaPx(50));
            aplicarEstiloCartaoBotao(btnMostrarTodos, "#1E293B", "#475569", 12f);
            btnMostrarTodos.setPadding(24, 20, 24, 20);
            btnMostrarTodos.setContentDescription("Mostrar todos os " + visiveis.size() + " estabelecimentos na lista");
            btnMostrarTodos.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    exibirTodosEstabelecimentosExpandido = true;
                    renderizarListaEstabelecimentos();
                }
            });
            containerEstabelecimentos.addView(btnMostrarTodos);
        }
    }

    private void selecionarEstabelecimento(Estabelecimento novoEst, boolean limparComandaAnterior) {
        selecionarEstabelecimento(novoEst, limparComandaAnterior, true);
    }

    private void selecionarEstabelecimento(Estabelecimento novoEst, boolean limparComandaAnterior, boolean anunciar) {
        if (novoEst == null) return;
        if (novoEst.cardapio.size() < 12) {
            completarCardapioDoEstabelecimento(novoEst);
            if (bancoDados != null) {
                bancoDados.atualizarCardapioEstabelecimentoNoBanco(novoEst);
            }
        }
        if (estabelecimentoSelecionado != novoEst || limparComandaAnterior) {
            quantidadesComanda.clear();
            if (deveCarregarComandaSalvaAoSelecionar(limparComandaAnterior) && bancoDados != null) {
                Map<String, Integer> comandaSalvaDoLocal = bancoDados.carregarComandaAtivaDoBanco(novoEst.id);
                if (!comandaSalvaDoLocal.isEmpty()) {
                    quantidadesComanda.putAll(comandaSalvaDoLocal);
                }
            }
        }
        estabelecimentoSelecionado = novoEst;
        atualizarRotulosFiltros();
        renderizarListaEstabelecimentos();
        renderizarCardapioEstabelecimento();
        recalcularComanda();

        if (btnAbrirCardapioPopUp != null) {
            btnAbrirCardapioPopUp.setText("Abrir Cardápio em Lista Rápida (" + novoEst.cardapio.size() + " itens)");
            btnAbrirCardapioPopUp.setContentDescription(
                    "Abrir lista rápida do cardápio de " + novoEst.nome + " com " +
                            novoEst.cardapio.size() + " itens"
            );
        }

        if (anunciar) {
            barEscolhidoPeloUsuario = true;
            String msgVisual = "Cardápio Aberto: " + novoEst.nome + " (" + novoEst.cidade + "/" + novoEst.uf + ").\n" +
                    "Ruído: " + novoEst.decibeisMedio + " dB (" + novoEst.nivelRuido + "). " + novoEst.cardapio.size() + " opções no cardápio.";
            String msgFalada = "Cardápio aberto de " + novoEst.nome + ", em " + novoEst.cidade + ", com " + novoEst.cardapio.size() + " itens disponíveis.";
            atualizarPainelEFalar(msgVisual, msgFalada);
        }
    }

    private void rolarParaCardapioEAbrirJanelaCompleta() {
        rolarSuavementeParaView(tvTituloCardapio, true);
        abrirDialogoCardapioCompletoInterativo();
    }

    /**
     * Abre uma janela modal acessível (AlertDialog) com 100% dos itens do cardápio do estabelecimento
     * selecionado, permitindo ao usuário com TalkBack ou visão normal ouvir todos os pratos, bebidas e
     * sobremesas imediatamente sem precisar rolar a lista de estabelecimentos.
     */
    private void abrirDialogoCardapioCompletoInterativo() {
        if (estabelecimentoSelecionado == null) return;
        if (estabelecimentoSelecionado.cardapio.size() < 12) {
            completarCardapioDoEstabelecimento(estabelecimentoSelecionado);
        }

        final List<ItemCardapio> itens = estabelecimentoSelecionado.cardapio;
        final String[] opcoes = new String[itens.size()];

        for (int i = 0; i < itens.size(); i++) {
            ItemCardapio it = itens.get(i);
            int qtd = quantidadesComanda.containsKey(it.id) ? quantidadesComanda.get(it.id) : 0;
            String marcador = qtd > 0 ? (" [" + qtd + "x na comanda]") : "";
            opcoes[i] = (i + 1) + ". [" + it.categoria + "] " + it.nome + " — " + it.formatarPreco() + marcador;
        }

        String titulo = "Cardápio Completo: " + estabelecimentoSelecionado.nome + " (" + itens.size() + " itens)";

        if (!podeExibirDialogoNaActivity(isFinishing(), isDestroyed())) return;
        AlertDialog dlgCardapio = new AlertDialog.Builder(this)
                .setTitle(titulo)
                .setItems(opcoes, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        ItemCardapio escolhido = itens.get(which);
                        alterarQuantidadeItem(escolhido, 1);
                        mostrarConfirmacaoItemNoCardapioCompleto(escolhido);
                    }
                })
                .setPositiveButton("Alternar 10% (" + formatarMoedaCentavos(ultimoTotalCentavos) + ")", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        alternarTaxaDezPorCento(false, null);
                    }
                })
                .setNeutralButton("Pedir por Voz", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        iniciarReconhecimentoVoz(
                                REQ_VOZ_PEDIDO_CARDAPIO,
                                "Fale os itens do cardápio de " + estabelecimentoSelecionado.nome + " para a IA somar na comanda"
                        );
                    }
                })
                .setNegativeButton("Fechar Janela", null)
                .create();
        dialogoModalAtivo = dlgCardapio;
        dlgCardapio.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(DialogInterface dialog) {
                if (dialogoModalAtivo == dialog) {
                    dialogoModalAtivo = null;
                }
            }
        });
        dlgCardapio.show();
    }

    private void mostrarConfirmacaoItemNoCardapioCompleto(final ItemCardapio recemAdicionado) {
        int qtdAtual = quantidadesComanda.containsKey(recemAdicionado.id) ? quantidadesComanda.get(recemAdicionado.id) : 0;

        final String[] acoes = new String[]{
                "Continuar escolhendo no Cardápio (" + estabelecimentoSelecionado.cardapio.size() + " itens)",
                "Alternar Taxa de 10% do Garçom (" + (adicionarTaxaDezPorCento ? "Ativa" : "Desativada") + ")",
                "Ir para Pagamento Pix (" + formatarMoedaCentavos(ultimoTotalCentavos) + ")",
                "Remover 1x " + recemAdicionado.nome + " da comanda"
        };

        new AlertDialog.Builder(this)
                .setTitle(recemAdicionado.nome + " adicionado")
                .setItems(acoes, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        if (which == 0) {
                            abrirDialogoCardapioCompletoInterativo();
                        } else if (which == 1) {
                            alternarTaxaDezPorCento(false, null);
                        } else if (which == 2) {
                            acaoPagarComandaNosBancos();
                        } else if (which == 3) {
                            alterarQuantidadeItem(recemAdicionado, -1);
                            abrirDialogoCardapioCompletoInterativo();
                        }
                    }
                })
                .setNegativeButton("Voltar à Tela Principal", null)
                .show();
    }

    private void renderizarCardapioEstabelecimento() {
        containerCardapio.removeAllViews();
        if (estabelecimentoSelecionado == null) return;
        if (estabelecimentoSelecionado.cardapio.size() < 12) {
            completarCardapioDoEstabelecimento(estabelecimentoSelecionado);
        }

        tvTituloCardapio.setText("2. Cardápio Completo (" + estabelecimentoSelecionado.cardapio.size() + " itens): " +
                estabelecimentoSelecionado.nome +
                " (" + estabelecimentoSelecionado.cidade + "/" + estabelecimentoSelecionado.uf + ")");
        tvTituloCardapio.setContentDescription(
                "Seção 2: Cardápio completo de " + estabelecimentoSelecionado.nome + " em " +
                        estabelecimentoSelecionado.cidade + ", com " + estabelecimentoSelecionado.cardapio.size() + " itens."
        );
        if (btnAbrirCardapioPopUp != null) {
            btnAbrirCardapioPopUp.setText("Abrir Cardápio em Lista Rápida (" + estabelecimentoSelecionado.cardapio.size() + " itens)");
        }

        Map<String, Integer> contagemPorCategoria = new LinkedHashMap<String, Integer>();
        for (int i = 0; i < estabelecimentoSelecionado.cardapio.size(); i++) {
            String catChave = estabelecimentoSelecionado.cardapio.get(i).categoria.toLowerCase(new Locale("pt", "BR"));
            Integer atualCont = contagemPorCategoria.get(catChave);
            contagemPorCategoria.put(catChave, atualCont == null ? 1 : atualCont + 1);
        }

        String categoriaAnterior = "";
        for (int i = 0; i < estabelecimentoSelecionado.cardapio.size(); i++) {
            final ItemCardapio item = estabelecimentoSelecionado.cardapio.get(i);
            final int qtdAtual = quantidadesComanda.containsKey(item.id) ? quantidadesComanda.get(item.id) : 0;

            if (!item.categoria.equalsIgnoreCase(categoriaAnterior)) {
                categoriaAnterior = item.categoria;
                String catChave = item.categoria.toLowerCase(new Locale("pt", "BR"));
                int qtdCategoria = contagemPorCategoria.containsKey(catChave) ? contagemPorCategoria.get(catChave) : 1;
                TextView tvSecaoCat = new TextView(this);
                String rotuloCat = formatarCabecalhoCategoriaCardapio(item.categoria, qtdCategoria);
                tvSecaoCat.setText(rotuloCat);
                tvSecaoCat.setTextColor(Color.parseColor("#FDE047"));
                tvSecaoCat.setTextSize(14f);
                tvSecaoCat.setTypeface(null, Typeface.BOLD);
                tvSecaoCat.setPadding(8, 16, 8, 6);
                if (Build.VERSION.SDK_INT >= 28) {
                    tvSecaoCat.setAccessibilityHeading(true);
                }
                tvSecaoCat.setContentDescription("Seção do cardápio: " + item.categoria + ", com " +
                        (qtdCategoria == 1 ? "1 item disponível." : (qtdCategoria + " itens disponíveis.")));
                containerCardapio.addView(tvSecaoCat);
            }

            LinearLayout linha = new LinearLayout(this);
            linha.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams lpLinha = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            lpLinha.setMargins(0, 0, 0, 12);
            linha.setLayoutParams(lpLinha);

            Button btnAdd = new Button(this);
            btnAdd.setAllCaps(false);
            btnAdd.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
            btnAdd.setPadding(24, 20, 24, 20);
            btnAdd.setTextSize(14f);
            btnAdd.setTextColor(Color.WHITE);
            btnAdd.setTypeface(null, qtdAtual > 0 ? Typeface.BOLD : Typeface.NORMAL);
            btnAdd.setMinHeight(dpParaPx(54));
            aplicarEstiloCartaoBotao(
                    btnAdd,
                    qtdAtual > 0 ? "#166534" : "#16223C",
                    qtdAtual > 0 ? "#4ADE80" : "#38507A",
                    12f
            );

            String badgeQtd = qtdAtual > 0 ? (" [" + qtdAtual + "x na comanda]") : "";
            btnAdd.setText("Item " + (i + 1) + ": " + item.nome + " — " + item.formatarPreco() + "\nCategoria: " + item.categoria + badgeQtd);
            btnAdd.setContentDescription(
                    "Item " + (i + 1) + " de " + estabelecimentoSelecionado.cardapio.size() + ": Adicionar " + item.nome +
                            ", categoria " + item.categoria + ", preço " + item.formatarPreco() +
                            (qtdAtual > 0 ? (". " + qtdAtual + " na comanda.") : ".")
            );
            if (qtdAtual > 0) {
                final int idAcaoRemover = 0x7F0A0002;
                btnAdd.setAccessibilityDelegate(new View.AccessibilityDelegate() {
                    @Override
                    public void onInitializeAccessibilityNodeInfo(View host, AccessibilityNodeInfo info) {
                        super.onInitializeAccessibilityNodeInfo(host, info);
                        info.addAction(new AccessibilityNodeInfo.AccessibilityAction(
                                idAcaoRemover,
                                "Remover 1 unidade de " + item.nome
                        ));
                    }

                    @Override
                    public boolean performAccessibilityAction(View host, int action, Bundle args) {
                        if (action == idAcaoRemover) {
                            alterarQuantidadeItem(item, -1);
                            return true;
                        }
                        return super.performAccessibilityAction(host, action, args);
                    }
                });
            }

            LinearLayout.LayoutParams lpAdd = new LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1.0f
            );
            btnAdd.setLayoutParams(lpAdd);
            btnAdd.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    alterarQuantidadeItem(item, 1);
                }
            });
            linha.addView(btnAdd);

            if (qtdAtual > 0) {
                Button btnRem = new Button(this);
                btnRem.setAllCaps(false);
                btnRem.setText("-1");
                btnRem.setTextSize(14f);
                btnRem.setTextColor(Color.WHITE);
                btnRem.setPadding(20, 16, 20, 16);
                btnRem.setMinHeight(dpParaPx(54));
                aplicarEstiloCartaoBotao(btnRem, "#991B1B", "#F87171", 12f);
                btnRem.setContentDescription("Remover uma unidade de " + item.nome + " da comanda");
                LinearLayout.LayoutParams lpRem = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.MATCH_PARENT
                );
                lpRem.setMargins(10, 0, 0, 0);
                btnRem.setLayoutParams(lpRem);
                btnRem.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        alterarQuantidadeItem(item, -1);
                    }
                });
                linha.addView(btnRem);
            }

            containerCardapio.addView(linha);
        }
    }

    private void alterarQuantidadeItem(ItemCardapio item, int delta) {
        sessaoConversacionalLunaAtiva = false;
        int atual = quantidadesComanda.containsKey(item.id) ? quantidadesComanda.get(item.id) : 0;
        int nova = Math.max(0, atual + delta);
        if (nova == 0) {
            quantidadesComanda.remove(item.id);
        } else {
            quantidadesComanda.put(item.id, nova);
        }

        renderizarCardapioEstabelecimento();
        recalcularComanda();
        if (bancoDados != null && estabelecimentoSelecionado != null) {
            bancoDados.salvarComandaAtivaNoBanco(estabelecimentoSelecionado.id, quantidadesComanda);
        }

        String acao = delta > 0 ? ("Adicionado " + item.nome + " (" + nova + "x).") : ("Removido 1 " + item.nome + ".");
        String totalFmt = formatarMoedaCentavos(ultimoTotalCentavos);
        String alertaTeto = ultimoTotalCentavos > tetoGastosCentavos
                ? " Atenção: ultrapassou o seu teto de " + formatarMoedaCentavos(tetoGastosCentavos) + "!"
                : " Dentro do seu teto de gastos.";
        String msg = acao + " Soma atual da comanda pela IA: " + totalFmt + "." + alertaTeto;
        atualizarPainelEFalar(msg, msg);
    }

    private void recalcularComanda() {
        if (estabelecimentoSelecionado == null) return;

        int somaCentavos = 0;
        int totalUnidades = 0;
        StringBuilder sb = new StringBuilder();
        sb.append("Local: ").append(estabelecimentoSelecionado.nome)
                .append(" (").append(estabelecimentoSelecionado.cidade).append("/").append(estabelecimentoSelecionado.uf).append(")\n");
        sb.append("----------------------------------------\n");

        for (int i = 0; i < estabelecimentoSelecionado.cardapio.size(); i++) {
            ItemCardapio item = estabelecimentoSelecionado.cardapio.get(i);
            Integer qtd = quantidadesComanda.get(item.id);
            if (qtd != null && qtd > 0) {
                int subtotal = qtd * item.precoCentavos;
                somaCentavos += subtotal;
                totalUnidades += qtd;
                sb.append("• ").append(qtd).append("x ").append(item.nome)
                        .append(" (").append(item.formatarPreco()).append(") = ")
                        .append(formatarMoedaCentavos(subtotal)).append("\n");
            }
        }

        ultimoSubtotalCentavos = somaCentavos;
        ultimaTaxaServicoCentavos = adicionarTaxaDezPorCento ? (int) Math.round(somaCentavos * 0.10) : 0;
        ultimoTotalCentavos = ultimoSubtotalCentavos + ultimaTaxaServicoCentavos;

        if (btnTaxaServico != null) {
            int valorDezExemplo = (int) Math.round(somaCentavos * 0.10);
            String sufixoValor = somaCentavos > 0 ? (" (" + formatarMoedaCentavos(valorDezExemplo) + ")") : "";
            atualizandoSwitchTaxaInternamente = true;
            btnTaxaServico.setChecked(adicionarTaxaDezPorCento);
            btnTaxaServico.setText("Incluir taxa de 10% do garçom" + sufixoValor);
            atualizandoSwitchTaxaInternamente = false;
        }

        if (totalUnidades == 0) {
            ultimoPayloadPix = "";
            preparoLiberadoViaGps = false;
            sb.append("Nenhum item selecionado ainda.\n");
            sb.append("Escolha pratos ou bebidas no cardápio acima ou fale seu pedido por voz.");
            tvResumoComanda.setText(sb.toString());
            tvResumoComanda.setContentDescription("Comanda vazia em " + estabelecimentoSelecionado.nome + ". Escolha itens no cardápio acima.");
            btnPagarBanco.setText("Copiar Pix e Abrir App do Banco");
            atualizarBarraInferiorFixa(0, 0);
            atualizarCartaoChegadaGpsSenha(0);
            return;
        }

        boolean dentroDoTeto = ultimoTotalCentavos <= tetoGastosCentavos;
        senhaEntregaAtual = String.format(Locale.US, "%04d", 1000 + Math.abs((estabelecimentoSelecionado.id.hashCode() + ultimoTotalCentavos) % 9000));
        ultimoPayloadPix = gerarPayloadPix(
                estabelecimentoSelecionado.chavePix,
                estabelecimentoSelecionado.nome,
                estabelecimentoSelecionado.cidade,
                ultimoTotalCentavos / 100.0,
                "PED" + senhaEntregaAtual
        );

        sb.append("----------------------------------------\n");
        sb.append("Subtotal dos Itens: ").append(formatarMoedaCentavos(ultimoSubtotalCentavos)).append("\n");
        sb.append("Taxa de Serviço (10%): ").append(
                adicionarTaxaDezPorCento
                        ? ("+ " + formatarMoedaCentavos(ultimaTaxaServicoCentavos) + " (Incluída)")
                        : "R$ 0,00 (Não incluída)"
        ).append("\n");
        sb.append("SOMA TOTAL DA COMANDA: ").append(formatarMoedaCentavos(ultimoTotalCentavos)).append("\n");
        sb.append("Teto de Gastos (").append(formatarMoedaCentavos(tetoGastosCentavos)).append("): ")
                .append(dentroDoTeto ? "Dentro do limite" : "ATENÇÃO: ULTRAPASSOU O TETO!").append("\n");
        sb.append("Senha Curta de Entrega: ").append(senhaEntregaAtual).append("\n");
        sb.append("Banco SQLite: Comanda salva automaticamente no celular\n");
        sb.append("Pix Copia e Cola (BR Code):\n").append(ultimoPayloadPix);

        tvResumoComanda.setText(sb.toString());
        tvResumoComanda.setContentDescription(
                "Resumo da comanda em " + estabelecimentoSelecionado.nome +
                        ". Subtotal dos itens: " + formatarMoedaCentavos(ultimoSubtotalCentavos) +
                        ". Taxa de dez por cento: " + (adicionarTaxaDezPorCento ? formatarMoedaCentavos(ultimaTaxaServicoCentavos) : "não incluída") +
                        ". Soma total: " + formatarMoedaCentavos(ultimoTotalCentavos) +
                        ". Senha de entrega: " + senhaEntregaAtual + "."
        );
        btnPagarBanco.setText("Pagar " + formatarMoedaCentavos(ultimoTotalCentavos) + " no App do Banco");
        atualizarBarraInferiorFixa(totalUnidades, ultimoTotalCentavos);
        atualizarCartaoChegadaGpsSenha(totalUnidades);
    }

    /**
     * Alterna a inclusão da taxa de serviço de 10% diretamente (toggle direto de um toque),
     * sem abrir caixas de diálogo modais que forçam o usuário a clicar em Sim ou Não.
     */
    private void alternarTaxaDezPorCento(final boolean abrirPagamentoDepois, final BancoAppInfo bancoEspecifico) {
        definirTaxaDezPorCento(!adicionarTaxaDezPorCento, abrirPagamentoDepois, bancoEspecifico);
    }

    /**
     * Define o estado da taxa de serviço de 10% de forma imediata e anuncia em áudio e texto.
     */
    private void definirTaxaDezPorCento(final boolean ativar, final boolean abrirPagamentoDepois, final BancoAppInfo bancoEspecifico) {
        if (ultimoSubtotalCentavos <= 0 && abrirPagamentoDepois) {
            String msg = "Sua comanda ainda está vazia! Escolha pelo menos um item do cardápio para a IA somar.";
            atualizarPainelEFalar(msg, msg);
            return;
        }

        adicionarTaxaDezPorCento = ativar;
        recalcularComanda();
        if (bancoDados != null && estabelecimentoSelecionado != null) {
            bancoDados.salvarConfiguracaoSessao(estabelecimentoSelecionado.id, tetoGastosCentavos, adicionarTaxaDezPorCento);
        }

        String confirmacao = adicionarTaxaDezPorCento
                ? ("Taxa de 10% de " + formatarMoedaCentavos(ultimaTaxaServicoCentavos) + " adicionada! Total da conta: " + formatarMoedaCentavos(ultimoTotalCentavos) + ".")
                : ("Sem taxa de 10%. Total da conta mantido em: " + formatarMoedaCentavos(ultimoTotalCentavos) + ".");
        atualizarPainelEFalar(confirmacao, confirmacao);

        if (abrirPagamentoDepois) {
            if (bancoEspecifico != null) {
                executarAberturaBancoComPix(bancoEspecifico);
            } else {
                prosseguirPagamentoNosBancos();
            }
        }
    }

    private void alternarTetoDeGastos() {
        if (tetoGastosCentavos == 5000) {
            tetoGastosCentavos = 10000;
        } else if (tetoGastosCentavos == 10000) {
            tetoGastosCentavos = 15000;
        } else if (tetoGastosCentavos == 15000) {
            tetoGastosCentavos = 20000;
        } else {
            tetoGastosCentavos = 5000;
        }
        btnAlterarTeto.setText("Teto: R$ " + (tetoGastosCentavos / 100));
        recalcularComanda();
        if (bancoDados != null && estabelecimentoSelecionado != null) {
            bancoDados.salvarConfiguracaoSessao(estabelecimentoSelecionado.id, tetoGastosCentavos, adicionarTaxaDezPorCento);
        }
        String msg = "Teto de gastos ajustado e salvo no banco de dados SQLite para " + formatarMoedaCentavos(tetoGastosCentavos) + ".";
        atualizarPainelEFalar(msg, msg);
    }

    // --- BANCO DE DADOS RELACIONAL SQLITE (CADASTRO DE ITENS E HISTÓRICO DE COMANDAS) ---

    private void abrirDialogoCadastrarNovoItemNoBanco() {
        if (estabelecimentoSelecionado == null) return;

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(36, 24, 36, 16);

        final EditText etNomeItem = new EditText(this);
        etNomeItem.setHint("Nome do prato ou bebida (Ex: Parmegiana de Camarão)");
        etNomeItem.setSingleLine(true);
        layout.addView(etNomeItem);

        final EditText etCategoriaItem = new EditText(this);
        etCategoriaItem.setHint("Seção (Ex: Prato Principal, Entrada, Bebida, Sobremesa)");
        etCategoriaItem.setSingleLine(true);
        layout.addView(etCategoriaItem);

        final EditText etPrecoReais = new EditText(this);
        etPrecoReais.setHint("Preço em R$ (Ex: 35,90 ou 12)");
        etPrecoReais.setSingleLine(true);
        layout.addView(etPrecoReais);

        new AlertDialog.Builder(this)
                .setTitle("Cadastrar item em " + estabelecimentoSelecionado.nome)
                .setView(layout)
                .setPositiveButton("💾 Salvar no Banco e Somar", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String nome = etNomeItem.getText() != null ? etNomeItem.getText().toString().trim() : "";
                        String cat = etCategoriaItem.getText() != null ? etCategoriaItem.getText().toString().trim() : "";
                        String precoTxt = etPrecoReais.getText() != null ? etPrecoReais.getText().toString().trim() : "";

                        if (nome.isEmpty()) {
                            nome = "Prato Especial da Casa";
                        }
                        if (cat.isEmpty()) {
                            cat = "Prato Principal";
                        }
                        int centavos = converterTextoReaisParaCentavos(precoTxt);
                        if (centavos <= 0) {
                            centavos = 2500; // R$ 25,00 padrão caso não digite número
                        }

                        String idNovo = estabelecimentoSelecionado.id + "_sql_" + System.currentTimeMillis();
                        String[] palavras = normalizarTexto(nome).split("\\s+");
                        ItemCardapio novoItem = new ItemCardapio(idNovo, nome, cat, centavos, palavras);
                        estabelecimentoSelecionado.cardapio.add(0, novoItem);

                        if (bancoDados != null) {
                            bancoDados.salvarOuAtualizarEstabelecimento(estabelecimentoSelecionado);
                        }
                        alterarQuantidadeItem(novoItem, 1);

                        String msg = "✅ Item \"" + nome + "\" (" + formatarMoedaCentavos(centavos) +
                                ") salvo permanentemente no Banco de Dados SQLite de " + estabelecimentoSelecionado.nome +
                                " e já adicionado à sua comanda!";
                        atualizarPainelEFalar(msg, msg);
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private int converterTextoReaisParaCentavos(String texto) {
        if (texto == null) return 0;
        String limpo = texto.replace("R$", "").replace("r$", "").replace(" ", "").replace(",", ".").trim();
        if (limpo.isEmpty()) return 0;
        try {
            double valor = Double.parseDouble(limpo);
            return (int) Math.round(valor * 100.0);
        } catch (Exception e) {
            return 0;
        }
    }

    private void salvarComandaAtualNoHistoricoSQLite() {
        if (bancoDados == null || estabelecimentoSelecionado == null || ultimoSubtotalCentavos <= 0) return;

        StringBuilder resumo = new StringBuilder();
        for (int i = 0; i < estabelecimentoSelecionado.cardapio.size(); i++) {
            ItemCardapio it = estabelecimentoSelecionado.cardapio.get(i);
            Integer qtd = quantidadesComanda.get(it.id);
            if (qtd != null && qtd > 0) {
                if (resumo.length() > 0) resumo.append(", ");
                resumo.append(qtd).append("x ").append(it.nome);
            }
        }
        if (resumo.length() == 0) return;

        bancoDados.registrarComandaNoHistorico(
                estabelecimentoSelecionado.nome,
                estabelecimentoSelecionado.cidade + "/" + estabelecimentoSelecionado.uf,
                resumo.toString(),
                ultimoSubtotalCentavos,
                adicionarTaxaDezPorCento,
                ultimaTaxaServicoCentavos,
                ultimoTotalCentavos,
                senhaEntregaAtual
        );
    }

    private void abrirPainelBancoDeDadosEHistorico() {
        if (bancoDados == null) return;

        int totalLocais = bancoDados.contarEstabelecimentosNoBanco();
        int totalItens = bancoDados.contarItensCardapioNoBanco();
        final List<ComandaBancoDadosHelper.RegistroHistoricoComanda> historico = bancoDados.listarHistoricoComandas();

        final List<String> opcoes = new ArrayList<String>();
        opcoes.add("📊 Status SQLite: " + totalLocais + " locais | " + totalItens + " itens de cardápio | " + historico.size() + " comandas no histórico");
        if (ultimoSubtotalCentavos > 0) {
            opcoes.add("💾 Salvar Comanda Atual no Histórico SQLite Agora (" + formatarMoedaCentavos(ultimoTotalCentavos) + ")");
        }
        opcoes.add("➕ Cadastrar Novo Prato / Bebida no Banco de Dados deste Local");

        for (int i = 0; i < historico.size(); i++) {
            ComandaBancoDadosHelper.RegistroHistoricoComanda reg = historico.get(i);
            String tagDez = reg.incluiuDezPorCento ? " (c/ 10%)" : " (s/ 10%)";
            opcoes.add("🧾 [" + reg.dataHora + "] " + reg.nomeEstabelecimento + " (" + reg.cidadeUf + ") — Total: " +
                    formatarMoedaCentavos(reg.totalCentavos) + tagDez + " | Itens: " + reg.resumoItens);
        }

        if (!historico.isEmpty()) {
            opcoes.add("🗑️ Limpar Histórico de Comandas Salvas");
        }

        new AlertDialog.Builder(this)
                .setTitle("Histórico de Comandas (SQLite)")
                .setItems(opcoes.toArray(new String[0]), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String escolha = opcoes.get(which);
                        if (escolha.startsWith("📊")) {
                            String msg = "Banco de Dados SQLite (comanda_falada.db): " + totalLocais + " estabelecimentos cadastrados, " +
                                    totalItens + " pratos e bebidas sincronizados e " + historico.size() + " comandas registradas no histórico.";
                            atualizarPainelEFalar(msg, msg);
                        } else if (escolha.startsWith("💾")) {
                            salvarComandaAtualNoHistoricoSQLite();
                            String msg = "✅ Comanda atual de " + estabelecimentoSelecionado.nome + " no valor de " +
                                    formatarMoedaCentavos(ultimoTotalCentavos) + " gravada com sucesso na tabela historico_comandas do SQLite!";
                            atualizarPainelEFalar(msg, msg);
                        } else if (escolha.startsWith("➕")) {
                            abrirDialogoCadastrarNovoItemNoBanco();
                        } else if (escolha.startsWith("🗑️")) {
                            bancoDados.limparHistoricoComandas();
                            String msg = "Histórico de comandas limpo no banco de dados SQLite.";
                            atualizarPainelEFalar(msg, msg);
                        } else if (escolha.startsWith("🧾")) {
                            atualizarPainelEFalar(escolha, escolha);
                        }
                    }
                })
                .setNegativeButton("Fechar", null)
                .show();
    }

    // --- DETECÇÃO E ABERTURA DOS APPS DE BANCOS INSTALADOS NO CELULAR ---

    private List<BancoAppInfo> detectarBancosInstaladosNoCelular() {
        if (bancosInstaladosCache != null) {
            return bancosInstaladosCache;
        }
        List<BancoAppInfo> encontrados = new ArrayList<BancoAppInfo>();
        PackageManager pm = getPackageManager();

        String[][] bancosConhecidos = new String[][]{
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

        for (int i = 0; i < bancosConhecidos.length; i++) {
            String nome = bancosConhecidos[i][0];
            String pkg = bancosConhecidos[i][1];
            try {
                Intent launch = pm.getLaunchIntentForPackage(pkg);
                if (launch != null) {
                    encontrados.add(new BancoAppInfo(nome, pkg, launch));
                }
            } catch (Exception ignored) {
            }
        }

        bancosInstaladosCache = encontrados;
        return encontrados;
    }

    private void renderizarBancosInstalados() {
        renderizarBancosInstaladosComLista(detectarBancosInstaladosNoCelular());
    }

    private void renderizarBancosInstaladosComLista(List<BancoAppInfo> bancos) {
        if (containerBancosInstalados == null) return;
        containerBancosInstalados.removeAllViews();

        if (bancos == null || bancos.isEmpty()) {
            TextView tvInfo = new TextView(this);
            tvInfo.setText("Ao tocar no botão verde acima, o código Pix Copia e Cola será copiado automaticamente e o seletor de aplicativos de bancos do seu celular será aberto.");
            tvInfo.setTextColor(Color.parseColor("#CBD5E1"));
            tvInfo.setTextSize(13f);
            containerBancosInstalados.addView(tvInfo);
            return;
        }

        TextView tvSub = new TextView(this);
        tvSub.setText("Bancos detectados no seu celular (toque para copiar Pix e abrir direto):");
        tvSub.setTextColor(Color.parseColor("#86EFAC"));
        tvSub.setTextSize(14f);
        tvSub.setPadding(0, 4, 0, 8);
        containerBancosInstalados.addView(tvSub);

        for (int i = 0; i < bancos.size(); i++) {
            final BancoAppInfo banco = bancos.get(i);
            Button btnBanco = new Button(this);
            btnBanco.setAllCaps(false);
            btnBanco.setText("Pagar com " + banco.nomeBanco + " (Copiar Pix e Abrir)");
            btnBanco.setTextSize(14f);
            btnBanco.setTextColor(Color.WHITE);
            btnBanco.setPadding(24, 18, 24, 18);
            btnBanco.setMinHeight(dpParaPx(52));
            aplicarEstiloCartaoBotao(btnBanco, "#166534", "#4ADE80", 12f);
            btnBanco.setContentDescription(
                    "Pagar com o aplicativo " + banco.nomeBanco + " instalado no seu celular. Copia o código Pix automaticamente e abre o banco."
            );

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            lp.setMargins(0, 0, 0, 10);
            btnBanco.setLayoutParams(lp);

            btnBanco.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    copiarPixEAbrirBancoEspecifico(banco);
                }
            });
            containerBancosInstalados.addView(btnBanco);
        }
    }

    private void copiarPixParaAreaDeTransferencia() {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null && !ultimoPayloadPix.isEmpty()) {
            ClipData clip = ClipData.newPlainText("Pix Comanda Falada", ultimoPayloadPix);
            clipboard.setPrimaryClip(clip);
        }
    }

    private void copiarPixEAbrirBancoEspecifico(BancoAppInfo banco) {
        if (ultimoSubtotalCentavos <= 0) {
            String msg = "Sua comanda ainda está vazia! Escolha pelo menos um item do cardápio antes de pagar no " + banco.nomeBanco + ".";
            atualizarPainelEFalar(msg, msg);
            return;
        }
        executarAberturaBancoComPix(banco);
    }

    private void executarAberturaBancoComPix(BancoAppInfo banco) {
        salvarComandaAtualNoHistoricoSQLite();
        copiarPixParaAreaDeTransferencia();
        String valorFmt = formatarMoedaCentavos(ultimoTotalCentavos);
        String msg = "Comanda salva no histórico do Banco de Dados SQLite e Código Pix Copia e Cola de " + valorFmt + " copiado! Abrindo o aplicativo " + banco.nomeBanco + " para finalizar o pagamento.";
        atualizarPainelEFalar(msg, msg);
        Toast.makeText(this, "Pix (" + valorFmt + ") copiado e salvo no SQLite! Abrindo " + banco.nomeBanco + "...", Toast.LENGTH_LONG).show();

        try {
            banco.intentAbertura.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(banco.intentAbertura);
        } catch (Exception e) {
            Toast.makeText(this, "Não foi possível abrir " + banco.nomeBanco + ".", Toast.LENGTH_SHORT).show();
        }
    }

    private void acaoPagarComandaNosBancos() {
        if (ultimoSubtotalCentavos <= 0) {
            String msg = "Sua comanda está vazia. Escolha os pratos ou bebidas no cardápio antes de abrir o aplicativo do banco!";
            if (sessaoConversacionalLunaAtiva) {
                lunaFalarEChamarReconhecimentoVoz(msg, msg, REQ_VOZ_PEDIDO_CARDAPIO, "Luna ouvindo seu pedido...");
            } else {
                atualizarPainelEFalar(msg, msg);
            }
            return;
        }
        prosseguirPagamentoNosBancosConversacional();
    }

    private void prosseguirPagamentoNosBancos() {
        prosseguirPagamentoNosBancosConversacional();
    }

    // --- RECONHECIMENTO DE VOZ, LUNA E PROCESSAMENTO NLP DA IA ---

    /**
     * Aciona o reconhecimento de voz no padrão push-to-talk acessível (Google Assistant, Be My Eyes,
     * Seeing AI, Envision AI): abre o microfone diretamente sem enfileirar discursos na Live Region
     * e sem timers cegos que possam competir com o TalkBack.
     */
    private void acionarAjudaLunaConversacional() {
        cancelarReaberturaAutomaticaMicrofone();
        sessaoConversacionalLunaAtiva = true;
        String prompt = (barEscolhidoPeloUsuario && estabelecimentoSelecionado != null)
                ? "Fale seu comando em " + obterNomeEstabelecimentoSeguro(estabelecimentoSelecionado) + " (pedir, conta, Pix ou ajuda)"
                : "Fale seu comando: cidade, bar, pedido, conta, Pix ou ajuda";
        iniciarReconhecimentoVoz(REQ_VOZ_UNIVERSAL, prompt);
    }

    /**
     * Pergunta por voz e tela se o usuário deseja continuar no último estabelecimento registrado ou escolher outro bar.
     */
    private void perguntarSeContinuaNoUltimoBarLuna() {
        if (ultimoBarSalvoSessao == null) {
            listarEstabelecimentosEPerguntarLuna();
            return;
        }

        String estNome = ultimoBarSalvoSessao.nome;
        String fala = "Continuar no " + estNome + " ou escolher outro bar?";

        String visual = "🌙 Luna: Identifiquei seu último local salvo:\n" +
                "📍 " + estNome + " (" + ultimoBarSalvoSessao.cidade + "/" + ultimoBarSalvoSessao.uf + ")\n\n" +
                "• Diga \"Sim\" ou \"Continuar\" para reabrir este bar.\n" +
                "• Ou diga \"Outro bar\" para ver a lista de bares disponíveis.";

        lunaFalarEChamarReconhecimentoVoz(
                visual,
                fala,
                REQ_VOZ_CONFIRMAR_ULTIMO_BAR,
                "Luna ouvindo: continuar no último bar ou escolher outro bar?"
        );
    }

    /**
     * Trata a resposta por voz do usuário para a confirmação do último estabelecimento salvo.
     */
    private void tratarRespostaConfirmarUltimoBarLuna(String fraseFalada) {
        if (fraseFalada == null || fraseFalada.trim().isEmpty()) {
            perguntarSeContinuaNoUltimoBarLuna();
            return;
        }

        String norm = normalizarTexto(fraseFalada);
        usuarioDecidiuSobreUltimoBar = true;

        // Se o usuário confirmou continuar no último bar:
        if (norm.contains("sim") || norm.contains("continuar") || norm.contains("nele") ||
                norm.contains("mesmo") || norm.contains("manter") || norm.contains("abrir") ||
                norm.contains("quero") || norm.contains("ficar") ||
                (ultimoBarSalvoSessao != null && norm.contains(normalizarTexto(ultimoBarSalvoSessao.nome)))) {

            barEscolhidoPeloUsuario = true;
            if (ultimoBarSalvoSessao != null) {
                selecionarEstabelecimento(ultimoBarSalvoSessao, false, false);
                if (bancoDados != null) {
                    Map<String, Integer> comandaSalva = bancoDados.carregarComandaAtivaDoBanco(ultimoBarSalvoSessao.id);
                    quantidadesComanda.clear();
                    quantidadesComanda.putAll(comandaSalva);
                    recalcularComanda();
                }
            }
            String estNome = estabelecimentoSelecionado != null ? estabelecimentoSelecionado.nome : "seu bar";
            String fala = "Perfeito! Continuando no " + estNome + ". O que você deseja pedir? Diga o prato ou 'ver cardápio'.";
            String visual = "✅ Continuando no " + estNome + "!\n" +
                    "• Diga o que deseja pedir (ex: \"Quero 1 caldinho e 1 suco\")\n" +
                    "• Ou diga \"Ver cardápio\" para ouvir todas as opções.";
            lunaFalarEChamarReconhecimentoVoz(visual, fala, REQ_VOZ_PEDIDO_CARDAPIO, "Luna ouvindo seu pedido...");
            return;
        }

        // Se o usuário respondeu negativamente ou pediu para mudar de bar:
        if (norm.contains("nao") || norm.contains("outro") || norm.contains("mudar") ||
                norm.contains("trocar") || norm.contains("listar") || norm.contains("ver bares") ||
                norm.contains("escolher outro") || norm.contains("diferente")) {

            barEscolhidoPeloUsuario = false;
            ultimoBarSalvoSessao = null;
            quantidadesComanda.clear();
            recalcularComanda();
            listarEstabelecimentosEPerguntarLuna();
            return;
        }

        // Se o usuário já falou o nome ou número de outro bar diretamente:
        barEscolhidoPeloUsuario = false;
        ultimoBarSalvoSessao = null;
        tratarEscolhaEstabelecimentoPorTextoOuVoz(fraseFalada);
    }

    /**
     * Lista estabelecimentos disponíveis por voz e tela com inteligência artificial,
     * numerando cada opção e abrindo o microfone para escolha direta por voz.
     */
    private void listarEstabelecimentosEPerguntarLuna() {
        String cidNome = !cidadeFiltroAtual.equals("TODAS") ? cidadeFiltroAtual : (localizacaoAtualDetectada != null ? localizacaoAtualDetectada.cidade : "sua cidade");
        if (!cidadeFiltroAtual.equals("TODAS")) {
            EstadoInfo stRef = encontrarEstadoPorCidade(cidNome);
            if (stRef == null && !ufFiltroAtual.equals("TODOS")) {
                stRef = buscarEstadoPorUf(ufFiltroAtual);
            }
            if (stRef == null) stRef = ESTADOS_BRASIL[0];
            garantirBarComCardapioNaCidade(stRef, cidNome);
        }

        final List<Estabelecimento> listaVisiveis = obterEstabelecimentosFiltrados();
        final List<Estabelecimento> listaEst = (!listaVisiveis.isEmpty())
                ? listaVisiveis
                : new ArrayList<Estabelecimento>(catalogoEstabelecimentos);

        // A Luna fala os bares disponíveis em voz alta pelo alto-falante com numeração explícita:
        StringBuilder nomesFalados = new StringBuilder();
        int limiteFalado = Math.min(5, listaEst.size());
        for (int i = 0; i < limiteFalado; i++) {
            nomesFalados.append("Número ").append(i + 1).append(": ").append(listaEst.get(i).nome);
            if (i < limiteFalado - 1) nomesFalados.append("; ");
        }

        String perguntaFalada = "Temos estes bares disponíveis em " + cidNome + ": " +
                nomesFalados.toString() + ". Diga o número ou o nome do bar que você prefere.";

        String resumoVisual = "🌙 Luna: Bares disponíveis em " + cidNome + ":\n" +
                nomesFalados.toString().replace("; ", "\n• ").replace("Número ", "• ") +
                "\n\nOuvindo sua escolha no microfone da Luna (diga o número ou o nome)...";

        // Rola suavemente até a lista de estabelecimentos sem abrir janelas modais bloqueantes
        rolarSuavementeParaView(containerEstabelecimentos, false);

        // Faz a Luna falar os bares e, ao terminar a fala completa, abre o microfone para o usuário responder:
        lunaFalarEChamarReconhecimentoVoz(
                resumoVisual,
                perguntaFalada,
                REQ_VOZ_ESCOLHER_ESTABELECIMENTO,
                "Luna ouvindo: diga o número ou nome do bar..."
        );
    }

    /**
     * Quando o usuário escolhe o bar:
     * Seleciona o estabelecimento, anuncia um resumo conciso na Live Region (sem despejar
     * todos os itens de forma monolítica) e posiciona o foco de acessibilidade na seção estruturada
     * do cardápio para navegação item a item no TalkBack.
     */
    private void mostrarConfirmacaoBarSelecionado(final Estabelecimento est) {
        if (est == null) return;
        barEscolhidoPeloUsuario = true;
        selecionarEstabelecimento(est, true, false);

        if (est.cardapio.size() < 12) {
            completarCardapioDoEstabelecimento(est);
            if (bancoDados != null) {
                bancoDados.atualizarCardapioEstabelecimentoNoBanco(est);
            }
        }

        String resumoCurto = construirResumoCurtoCardapioParaPainel(est);
        atualizarPainelEFalar(resumoCurto, resumoCurto);
        rolarSuavementeParaView(tvTituloCardapio, true);
    }

    /**
     * Processa o pedido por voz feito pelo usuário e, em seguida, pergunta se deseja saber o valor da conta.
     */
    private void executarPedidoConversacionalLuna(String fraseFalada) {
        if (fraseFalada == null || fraseFalada.trim().isEmpty()) {
            return;
        }

        ProcessadorComandosVoz.ResultadoComando resultado = ProcessadorComandosVoz.processar(
                fraseFalada,
                estabelecimentoSelecionado,
                ultimoTotalCentavos,
                adicionarTaxaDezPorCento
        );

        if (resultado.acao == ProcessadorComandosVoz.TipoAcao.ADICIONAR_ITENS && !resultado.itensModificados.isEmpty()) {
            executarAdicaoItensConversacionalLuna(resultado);
        } else if (resultado.acao != ProcessadorComandosVoz.TipoAcao.COMANDO_NAO_RECONHECIDO) {
            executarComandoVozUniversal(fraseFalada);
        } else {
            // Item não reconhecido no cardápio: orienta por voz e REABRE o microfone sem travar a assistente!
            String estNome = estabelecimentoSelecionado != null ? estabelecimentoSelecionado.nome : "cardápio";
            String falaAviso = "Não reconheci esse item no cardápio de " + estNome + ". Diga o número da opção ou o nome do prato que você deseja pedir.";
            String visualAviso = "❓ Item não reconhecido: \"" + fraseFalada + "\"\n\n" +
                    "Diga o número da opção (ex: \"Opção 1\") ou o nome do prato (ex: \"Caldinho de Feijão\").";
            lunaFalarEChamarReconhecimentoVoz(visualAviso, falaAviso, REQ_VOZ_PEDIDO_CARDAPIO, "Luna ouvindo: diga o número ou prato...");
        }
    }

    /**
     * Adiciona os itens à comanda de forma direta e fluida, sem abrir caixas de diálogo bloqueantes
     * mandando o usuário clicar em Sim ou Não.
     */
    private void executarAdicaoItensConversacionalLuna(ProcessadorComandosVoz.ResultadoComando resultado) {
        StringBuilder nomes = new StringBuilder();
        for (int i = 0; i < resultado.itensModificados.size(); i++) {
            ProcessadorComandosVoz.ItemQtd iq = resultado.itensModificados.get(i);
            int atual = quantidadesComanda.containsKey(iq.item.id) ? quantidadesComanda.get(iq.item.id) : 0;
            quantidadesComanda.put(iq.item.id, atual + iq.quantidade);
            nomes.append(iq.quantidade).append("x ").append(iq.item.nome);
            if (i < resultado.itensModificados.size() - 1) nomes.append(", ");
        }

        // Se a própria fala já indicava com ou sem 10%, aplica diretamente
        String fraseNorm = normalizarTexto(resultado.fraseOriginal);
        if (fraseNorm.contains("com 10") || fraseNorm.contains("com dez") || fraseNorm.contains("com taxa") || fraseNorm.contains("incluir 10")) {
            adicionarTaxaDezPorCento = true;
        } else if (fraseNorm.contains("sem 10") || fraseNorm.contains("sem dez") || fraseNorm.contains("sem taxa") || fraseNorm.contains("tirar 10")) {
            adicionarTaxaDezPorCento = false;
        }

        renderizarCardapioEstabelecimento();
        recalcularComanda();
        if (bancoDados != null && estabelecimentoSelecionado != null) {
            bancoDados.salvarComandaAtivaNoBanco(estabelecimentoSelecionado.id, quantidadesComanda);
            bancoDados.salvarConfiguracaoSessao(estabelecimentoSelecionado.id, tetoGastosCentavos, adicionarTaxaDezPorCento);
        }

        final int subtotal = ultimoSubtotalCentavos;
        String subtotalFmt = formatarMoedaCentavos(subtotal);
        String totalFmt = formatarMoedaCentavos(ultimoTotalCentavos);

        String fala = "Adicionado " + nomes.toString() + ". Total: " + totalFmt + ". O que mais deseja pedir?";

        String visual = "✅ Adicionado: " + nomes.toString() + "\n" +
                "• Subtotal: " + subtotalFmt + "\n" +
                "• Taxa de 10%: " + (adicionarTaxaDezPorCento ? ("+ " + formatarMoedaCentavos(ultimaTaxaServicoCentavos) + " (Inclusa)") : "R$ 0,00 (Desativada)") + "\n" +
                "💰 Total da Comanda: " + totalFmt + "\n\n" +
                "💡 Dica da Luna: Pode continuar pedindo por voz, ou dizer 'com 10%' / 'sem 10%'.";

        // Deixa a Luna pronta para continuar ouvindo por voz sem nenhum AlertDialog bloqueando a tela
        lunaFalarEChamarReconhecimentoVoz(visual, fala, REQ_VOZ_PEDIDO_CARDAPIO, "Luna ouvindo seu próximo pedido...");
    }

    /**
     * Trata a resposta por voz sobre a inclusão da taxa de 10% de forma conversacional e limpa,
     * sem abrir janelas modais mandando clicar em Sim ou Não.
     */
    private void tratarRespostaTaxaDezLuna(String resposta) {
        if (ehAfirmacao(resposta)) {
            definirTaxaDezPorCento(true, false, null);
        } else if (ehNegacao(resposta)) {
            definirTaxaDezPorCento(false, false, null);
        } else {
            executarComandoVozUniversal(resposta);
        }
    }

    /**
     * Se o usuário consultar o valor da conta pela Luna, ela pergunta sobre os 10% antes de fechar.
     */
    private void tratarRespostaSaberValorLuna(String resposta) {
        if (ehAfirmacao(resposta)) {
            tratarRespostaTaxaDezLuna("sim");
        } else {
            String msg = "Tudo bem! Os itens continuam anotados na sua comanda. Bom apetite! O que mais deseja pedir ou consultar?";
            lunaFalarEChamarReconhecimentoVoz(msg, msg, REQ_VOZ_PEDIDO_CARDAPIO, "Luna ouvindo seu próximo pedido...");
        }
    }

    /**
     * Trata a resposta sobre querer pagar com Pix agora, com autonomia para entender
     * diretamente o nome do banco, confirmações ("sim", "pagar", "pix") ou ajustes de taxa.
     */
    private void tratarRespostaQuerPagarLuna(String resposta) {
        if (resposta == null || resposta.trim().isEmpty()) {
            iniciarFluxoPagamentoPixLuna();
            return;
        }

        String norm = normalizarTexto(resposta);
        String normEspaco = " " + norm + " ";

        // 1. Se o usuário já falou o banco direto (ex: "nubank", "no inter", "quero pagar no bradesco"):
        String bancoFalado = ProcessadorComandosVoz.identificarBanco(normEspaco);
        if (bancoFalado != null) {
            verificarAjusteTaxaDezPorFrase(resposta);
            executarAberturaBancoPorVoz(bancoFalado);
            return;
        }

        // 2. Se for afirmação de pagamento (ex: "sim", "quero", "pagar", "pix", "com certeza", "bora"):
        if (ehAfirmacao(resposta) || normEspaco.contains(" pagar ") || normEspaco.contains(" pix ") || normEspaco.contains(" conta ")) {
            iniciarFluxoPagamentoPixLuna();
            return;
        }

        // 3. Se for negação (ex: "não", "agora não", "depois"):
        if (ehNegacao(resposta)) {
            String estNome = estabelecimentoSelecionado != null ? estabelecimentoSelecionado.nome : "estabelecimento";
            String msg = "Comanda mantida aberta em " + estNome + ". Quando quiser fechar a conta, é só chamar a Luna!";
            lunaFalarEChamarReconhecimentoVoz(msg, msg, REQ_VOZ_PEDIDO_CARDAPIO, "Luna ouvindo seu próximo pedido...");
            return;
        }

        // 4. Se falou qualquer outra coisa (ex: "com 10%", "sem taxa"):
        verificarAjusteTaxaDezPorFrase(resposta);
        iniciarFluxoPagamentoPixLuna();
    }

    /**
     * Fluxo conversacional autônomo da Luna para fechamento de conta e escolha de banco:
     * Informa subtotal, taxa de 10% e total a pagar, e pergunta por voz qual banco o usuário deseja usar.
     */
    private void iniciarFluxoPagamentoPixLuna() {
        if (ultimoSubtotalCentavos <= 0) {
            String vazia = "Sua comanda ainda está vazia! Escolha pratos ou bebidas no cardápio antes de fechar a conta.";
            lunaFalarEChamarReconhecimentoVoz(vazia, vazia, REQ_VOZ_PEDIDO_CARDAPIO, "Luna ouvindo seu pedido...");
            return;
        }

        recalcularComanda();
        String estNome = estabelecimentoSelecionado != null ? estabelecimentoSelecionado.nome : "seu bar";
        String subtotalFmt = formatarMoedaCentavos(ultimoSubtotalCentavos);
        String taxaFmt = formatarMoedaCentavos(ultimaTaxaServicoCentavos);
        String totalFmt = formatarMoedaCentavos(ultimoTotalCentavos);

        String msgVisual = "💳 Fechamento da Comanda (" + estNome + "):\n" +
                "• Subtotal: " + subtotalFmt + "\n" +
                "• Taxa 10% Garçom: " + (adicionarTaxaDezPorCento ? taxaFmt + " (Inclusa)" : "Desativada") + "\n" +
                "• TOTAL A PAGAR: " + totalFmt + "\n\n" +
                "🎙️ Luna ouvindo: Diga Nubank, Inter, Caixa, Itaú ou Bradesco (ou diga 'com 10%' / 'sem 10%').";

        String msgFalada = "Total a pagar: " + totalFmt + ". Qual banco para Pix? Nubank, Inter, Caixa, Itaú ou Bradesco?";

        lunaFalarEChamarReconhecimentoVoz(msgVisual, msgFalada, REQ_VOZ_ESCOLHER_BANCO, "Luna ouvindo: fale o nome do seu banco...");
    }

    /**
     * Processa a resposta falada pelo usuário ao escolher o banco ou alterar os 10% de taxa.
     */
    private void tratarEscolhaBancoPorVozLuna(String resposta) {
        if (resposta == null || resposta.trim().isEmpty()) {
            String msg = "Qual o seu banco para Pix? Diga Nubank, Inter, Caixa, Itaú ou Bradesco.";
            lunaFalarEChamarReconhecimentoVoz(msg, msg, REQ_VOZ_ESCOLHER_BANCO, "Luna ouvindo: diga o seu banco...");
            return;
        }

        String norm = normalizarTexto(resposta);
        String normEspaco = " " + norm + " ";

        // 1. Ajuste autônomo da taxa de 10% de serviço
        boolean alterouTaxa = false;
        if (normEspaco.contains(" com 10 ") || normEspaco.contains(" com dez ") ||
            normEspaco.contains(" adicionar 10 ") || normEspaco.contains(" adicionar dez ") ||
            normEspaco.contains(" botar 10 ") || normEspaco.contains(" botar dez ") ||
            normEspaco.contains(" incluir 10 ") || normEspaco.contains(" com taxa ") ||
            norm.equals("com 10") || norm.equals("com dez")) {
            if (!adicionarTaxaDezPorCento) {
                adicionarTaxaDezPorCento = true;
                alterouTaxa = true;
                recalcularComanda();
                if (bancoDados != null && estabelecimentoSelecionado != null) {
                    bancoDados.salvarConfiguracaoSessao(estabelecimentoSelecionado.id, tetoGastosCentavos, adicionarTaxaDezPorCento);
                }
            }
        } else if (normEspaco.contains(" sem 10 ") || normEspaco.contains(" sem dez ") ||
                   normEspaco.contains(" tirar 10 ") || normEspaco.contains(" tirar dez ") ||
                   normEspaco.contains(" remover 10 ") || normEspaco.contains(" remover dez ") ||
                   normEspaco.contains(" sem taxa ") || normEspaco.contains(" cancelar 10 ") ||
                   norm.equals("sem 10") || norm.equals("sem dez")) {
            if (adicionarTaxaDezPorCento) {
                adicionarTaxaDezPorCento = false;
                alterouTaxa = true;
                recalcularComanda();
                if (bancoDados != null && estabelecimentoSelecionado != null) {
                    bancoDados.salvarConfiguracaoSessao(estabelecimentoSelecionado.id, tetoGastosCentavos, adicionarTaxaDezPorCento);
                }
            }
        }

        // 2. Identificação do banco falado pelo usuário
        String bancoAlvo = ProcessadorComandosVoz.identificarBanco(normEspaco);
        if (bancoAlvo != null) {
            executarAberturaBancoPorVoz(bancoAlvo);
            return;
        }

        // Se alterou a taxa e ainda não especificou o banco, anuncia o novo valor e reabre o microfone
        if (alterouTaxa) {
            String totalFmt = formatarMoedaCentavos(ultimoTotalCentavos);
            String fala = (adicionarTaxaDezPorCento
                    ? "Taxa de dez por cento do garçom incluída! Novo total: " + totalFmt
                    : "Taxa de dez por cento removida! Novo total: " + totalFmt) +
                    ". Em qual banco deseja pagar? Diga Nubank, Inter, Caixa, Itaú ou Bradesco.";
            lunaFalarEChamarReconhecimentoVoz(fala, fala, REQ_VOZ_ESCOLHER_BANCO, "Luna ouvindo: qual o banco para pagamento?");
            return;
        }

        // 3. Negação / Desistir do pagamento
        if (ehNegacao(resposta)) {
            String estNome = estabelecimentoSelecionado != null ? estabelecimentoSelecionado.nome : "seu bar";
            String msg = "Tudo bem! Comanda mantida aberta em " + estNome + ". Quando quiser fechar a conta ou pedir mais itens, é só chamar a Luna!";
            lunaFalarEChamarReconhecimentoVoz(msg, msg, REQ_VOZ_PEDIDO_CARDAPIO, "Luna ouvindo seu próximo pedido...");
            return;
        }

        // 4. Afirmação genérica (ex: "sim", "pagar", "abrir qualquer um", "pix")
        if (ehAfirmacao(resposta) || normEspaco.contains(" qualquer ") || normEspaco.contains(" qualquer um ")) {
            prosseguirPagamentoNosBancosConversacional();
            return;
        }

        // 5. Fallback para banco não reconhecido
        String totalFmt = formatarMoedaCentavos(ultimoTotalCentavos);
        String falaNaoEntendeu = "Total da conta: " + totalFmt +
                ". Diga Nubank, Inter, Caixa, Itaú ou Bradesco. Ou diga 'com 10%' ou 'sem 10%'.";
        lunaFalarEChamarReconhecimentoVoz("🎙️ Luna aguardando: Diga Nubank, Inter, Caixa, Itaú ou Bradesco.", falaNaoEntendeu, REQ_VOZ_ESCOLHER_BANCO, "Luna ouvindo: fale o nome do seu banco...");
    }

    /**
     * Verifica e aplica autonomamente o ajuste da taxa de 10% a partir da frase falada pelo usuário.
     */
    private void verificarAjusteTaxaDezPorFrase(String frase) {
        if (frase == null || frase.trim().isEmpty()) return;
        String norm = normalizarTexto(frase);
        String normEspaco = " " + norm + " ";

        if (normEspaco.contains(" com 10 ") || normEspaco.contains(" com dez ") ||
            normEspaco.contains(" adicionar 10 ") || normEspaco.contains(" botar 10 ") ||
            normEspaco.contains(" incluir 10 ") || normEspaco.contains(" com taxa ")) {
            if (!adicionarTaxaDezPorCento) {
                adicionarTaxaDezPorCento = true;
                recalcularComanda();
                if (bancoDados != null && estabelecimentoSelecionado != null) {
                    bancoDados.salvarConfiguracaoSessao(estabelecimentoSelecionado.id, tetoGastosCentavos, adicionarTaxaDezPorCento);
                }
            }
        } else if (normEspaco.contains(" sem 10 ") || normEspaco.contains(" sem dez ") ||
                   normEspaco.contains(" tirar 10 ") || normEspaco.contains(" remover 10 ") ||
                   normEspaco.contains(" sem taxa ")) {
            if (adicionarTaxaDezPorCento) {
                adicionarTaxaDezPorCento = false;
                recalcularComanda();
                if (bancoDados != null && estabelecimentoSelecionado != null) {
                    bancoDados.salvarConfiguracaoSessao(estabelecimentoSelecionado.id, tetoGastosCentavos, adicionarTaxaDezPorCento);
                }
            }
        }
    }

    /**
     * Prossegue com a abertura do banco ou seletor de compartilhamento sem exibir diálogos modais bloqueantes.
     */
    private void prosseguirPagamentoNosBancosConversacional() {
        salvarComandaAtualNoHistoricoSQLite();
        copiarPixParaAreaDeTransferencia();
        final String valorFmt = formatarMoedaCentavos(ultimoTotalCentavos);
        final List<BancoAppInfo> bancosInstalados = detectarBancosInstaladosNoCelular();

        if (!bancosInstalados.isEmpty()) {
            BancoAppInfo b = bancosInstalados.get(0);
            String msg = "Código Pix de " + valorFmt + " copiado para a área de transferência! Abrindo o aplicativo " + b.nomeBanco + " para finalizar o pagamento.";
            atualizarPainelEFalar(msg, msg);
            executarAberturaBancoComPix(b);
        } else {
            String msg = "Código Pix de " + valorFmt + " copiado para a área de transferência! Abrindo as opções do celular para colar e pagar.";
            atualizarPainelEFalar(msg, msg);
            abrirSeletorCompartilhamentoPix(valorFmt);
        }
    }

    /**
     * Abre o compartilhamento do sistema Android com o código Pix copia e cola.
     */
    private void abrirSeletorCompartilhamentoPix(String valorFmt) {
        try {
            Intent sendIntent = new Intent(Intent.ACTION_SEND);
            sendIntent.setType("text/plain");
            sendIntent.putExtra(Intent.EXTRA_SUBJECT, "Pagamento Pix Comanda Falada - " + valorFmt);
            sendIntent.putExtra(Intent.EXTRA_TEXT, ultimoPayloadPix);
            startActivity(Intent.createChooser(sendIntent, "Abrir Pix de " + valorFmt + " com:"));
        } catch (Exception e) {
            Toast.makeText(this, "Pix copiado: " + valorFmt, Toast.LENGTH_SHORT).show();
        }
    }

    private boolean ehAfirmacao(String texto) {
        if (texto == null || texto.trim().isEmpty()) return false;
        String n = " " + normalizarTexto(texto) + " ";
        return n.contains(" sim ") || n.contains(" quero ") || n.contains(" pode ") ||
                n.contains(" quanto ") || n.contains(" pagar ") || n.contains(" com certeza ") ||
                n.contains(" claro ") || n.contains(" por favor ") || n.contains(" bora ") ||
                n.contains(" vamos ") || n.contains(" me diga ") || n.contains(" fale ") ||
                n.contains(" ok ") || n.contains(" positivo ");
    }

    private boolean ehNegacao(String texto) {
        if (texto == null || texto.trim().isEmpty()) return false;
        String n = " " + normalizarTexto(texto) + " ";
        return n.contains(" nao ") || n.contains(" depois ") || n.contains(" agora nao ") ||
                n.contains(" ainda nao ") || n.contains(" deixa ") || n.contains(" cancelar ") ||
                n.contains(" negativo ");
    }

    /**
     * Aciona diretamente o reconhecimento de voz para pedir pratos e bebidas no bar atual,
     * sem abrir janelas extras nem recitar listas de bares.
     */
    private void confirmarBarAntesDePedirPorVoz() {
        cancelarReaberturaAutomaticaMicrofone();
        if (estabelecimentoSelecionado == null && !catalogoEstabelecimentos.isEmpty()) {
            estabelecimentoSelecionado = catalogoEstabelecimentos.get(0);
        }
        String nomeBar = obterNomeEstabelecimentoSeguro(estabelecimentoSelecionado);
        iniciarReconhecimentoVoz(
                REQ_VOZ_PEDIDO_CARDAPIO,
                "Fale os pratos ou bebidas que deseja pedir em " + nomeBar + ", ou diga ajuda"
        );
    }

    /**
     * Permite digitar o nome ou o número do bar para a Luna (ideal para locais barulhentos).
     */
    private void abrirDialogoDigitarNomeBarLuna() {
        final EditText etNome = new EditText(this);
        etNome.setHint("Ex.: Bar do Cuscuz, Cais do Porto, 1, 2...");
        etNome.setContentDescription("Campo para digitar o nome ou número do estabelecimento para a Luna");
        etNome.setPadding(32, 24, 32, 24);

        new AlertDialog.Builder(this)
                .setTitle("Digitar estabelecimento")
                .setMessage("Digite o nome ou o número do estabelecimento em que você está:")
                .setView(etNome)
                .setPositiveButton("Confirmar Bar", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String digitado = etNome.getText() != null ? etNome.getText().toString().trim() : "";
                        if (!digitado.isEmpty()) {
                            tratarEscolhaEstabelecimentoPorTextoOuVoz(digitado);
                        }
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    /**
     * Detecta se a fala do usuário é uma intenção de busca, pesquisa ou filtro de bares/cidades,
     * como "procure um bar em recife", "proculre um ba em recife", "buscar bares em olinda", etc.
     */
    private boolean ehIntencaoDeBuscaOuFiltroBares(String textoNorm) {
        if (textoNorm == null || textoNorm.trim().isEmpty()) return false;
        String t = " " + textoNorm.trim().toLowerCase(Locale.ROOT) + " ";

        // Verbos e termos de busca / listagem com tolerância fonética
        if (t.contains(" procure ") || t.contains(" procurar ") ||
            t.contains(" proculre ") || t.contains(" proculrar ") ||
            t.contains(" busca ") || t.contains(" buscar ") || t.contains(" busque ") ||
            t.contains(" localizar ") || t.contains(" localize ") ||
            t.contains(" pesquisar ") || t.contains(" pesquise ") ||
            t.contains(" filtrar ") || t.contains(" filtre ") ||
            t.contains(" achar ") || t.contains(" ache ") ||
            t.contains(" encontrar ") || t.contains(" encontre ") ||
            t.contains(" listar ") || t.contains(" liste ") ||
            t.contains(" quais ") || t.contains(" quais sao ") ||
            t.contains(" ver ") || t.contains(" mostrar ") ||
            t.contains(" tem bar ") || t.contains(" tem ba ") || t.contains(" tem bares ")) {
            return true;
        }

        // Se fala "bar em...", "ba em...", "bares em...", "bar no...", "bar na..."
        if ((t.contains(" bar ") || t.contains(" ba ") || t.contains(" bares ") || t.contains(" boteco ") || t.contains(" restaurante ")) &&
            (t.contains(" em ") || t.contains(" no ") || t.contains(" na ") || t.contains(" de "))) {
            return true;
        }

        // Se fala cidade conhecida ("recife", "olinda", "caruaru") acompanhada de "bar" ou isolada
        EstadoInfo st = detectarEstadoNoTexto(textoNorm);
        String cid = detectarCidadeNoTexto(textoNorm, st);
        if (cid != null && (textoNorm.trim().equalsIgnoreCase(normalizarTexto(cid)) || t.contains(" bar ") || t.contains(" ba "))) {
            return true;
        }

        return false;
    }

    /**
     * Quando o usuário pede para a Luna procurar/buscar bares em uma cidade (ex.: "procure um bar em recife"):
     * A Luna filtra a cidade e categoria solicitadas, lista os estabelecimentos reais e fala em voz alta
     * os bares disponíveis para que o usuário possa escolher onde ser atendido.
     */
    private void buscarEListarBaresLuna(String entrada) {
        if (entrada == null || entrada.trim().isEmpty()) {
            listarEstabelecimentosEPerguntarLuna();
            return;
        }

        String norm = normalizarTexto(entrada);

        EstadoInfo estado = detectarEstadoNoTexto(norm);
        if (estado == null && !ufFiltroAtual.equals("TODOS")) {
            estado = buscarEstadoPorUf(ufFiltroAtual);
        }
        if (estado == null) {
            estado = ESTADOS_BRASIL[0]; // Pernambuco padrão
        }

        String cidadeTemp = EngineIALocalizacao.extrairQualquerCidadeDeComando(entrada);
        if (cidadeTemp == null || cidadeTemp.isEmpty()) {
            cidadeTemp = EngineIALocalizacao.detectarCidadeNoComando(norm);
        }
        if (cidadeTemp == null || cidadeTemp.isEmpty()) {
            cidadeTemp = detectarCidadeNoTexto(norm, estado);
        }
        if (cidadeTemp != null && !cidadeTemp.isEmpty()) {
            cidadeTemp = formatarNomeCidade(cidadeTemp);
            EstadoInfo estEncontrado = encontrarEstadoPorCidade(cidadeTemp);
            if (estEncontrado != null) {
                estado = estEncontrado;
            }
        } else {
            cidadeTemp = !cidadeFiltroAtual.equals("TODAS")
                    ? cidadeFiltroAtual
                    : (localizacaoAtualDetectada != null ? localizacaoAtualDetectada.cidade : estado.capital);
        }
        final String cidade = cidadeTemp;

        // Regra para usuário de qualquer cidade: SEMPRE começar do 0!
        quantidadesComanda.clear();
        ultimoSubtotalCentavos = 0;
        ultimaTaxaServicoCentavos = 0;
        ultimoTotalCentavos = 0;
        barEscolhidoPeloUsuario = false;

        String categoria = "Bares, Botecos e Petiscarias";
        if (norm.contains("restaurante")) {
            categoria = "Restaurantes, Bistrôs e Self-Service";
        } else if (norm.contains("padaria") || norm.contains("cafe") || norm.contains("cafeteria")) {
            categoria = "Padarias, Cafeterias e Confeitarias";
        } else if (norm.contains("pizza") || norm.contains("hamburguer") || norm.contains("lanche")) {
            categoria = "Pizzarias, Hamburguerias e Lanchonetes";
        } else if (norm.contains("churrasc") || norm.contains("espetinho")) {
            categoria = "Churrascarias, Espetinhos e Peixarias";
        } else if (norm.contains("sorvet") || norm.contains("acai") || norm.contains("tapioca")) {
            categoria = "Sorveterias, Açaí, Docerias e Tapiocarias";
        }

        regiaoFiltroAtual = estado.regiao;
        ufFiltroAtual = estado.uf;
        cidadeFiltroAtual = cidade;
        categoriaFiltroAtual = categoria;
        filtroAcusticoAtual = ModoFiltroAcustico.TODOS;
        termoBuscaAtual = "";
        garantirBarComCardapioNaCidade(estado, cidade);
        atualizarRotulosFiltros();
        renderizarListaEstabelecimentos();

        List<Estabelecimento> listaEst = obterEstabelecimentosFiltrados();
        if (listaEst.isEmpty()) {
            garantirEstabelecimentoNaCidadeECategoria(estado, cidade, categoria);
            renderizarListaEstabelecimentos();
            listaEst = obterEstabelecimentosFiltrados();
        }

        if (listaEst.isEmpty()) {
            categoriaFiltroAtual = "Todas as Categorias (Para Comer e Consumir)";
            atualizarRotulosFiltros();
            renderizarListaEstabelecimentos();
            listaEst = obterEstabelecimentosFiltrados();
        }

        if (listaEst.isEmpty()) {
            listaEst = catalogoEstabelecimentos;
        }

        // Sincroniza o estabelecimento selecionado e o cardápio da tela com a nova cidade filtrada,
        // impedindo que o app continue exibindo o cardápio do estabelecimento anterior.
        Estabelecimento alvoCidade = resolverEstabelecimentoAposFiltroCidade(estabelecimentoSelecionado, listaEst);
        if (alvoCidade != null && alvoCidade != estabelecimentoSelecionado) {
            selecionarEstabelecimento(alvoCidade, true, false);
        }

        // A Luna fala os bares encontrados na cidade pelo alto-falante:
        StringBuilder sbNomes = new StringBuilder();
        int maxFalados = Math.min(4, listaEst.size());
        for (int i = 0; i < maxFalados; i++) {
            sbNomes.append(listaEst.get(i).nome);
            if (i < maxFalados - 1) sbNomes.append(", ");
        }

        String perguntaFalada = "Encontrei os seguintes bares em " + cidade + ": " + sbNomes.toString() +
                ". Em qual bar você deseja ser atendido? Diga o nome ou o número do bar.";

        String resumoVisual = "🌙 Luna falando: Bares encontrados em " + cidade + " (" + estado.uf + "):\n" +
                sbNomes.toString() + "\n\nOuvindo sua resposta no microfone...";

        final List<Estabelecimento> listaFinal = listaEst;
        final String[] opcoes = new String[listaFinal.size() + 2];
        opcoes[0] = "🎤 Responder por Voz (Microfone da Luna)";
        opcoes[1] = "⌨️ Digitar o Nome do Bar";
        for (int i = 0; i < listaFinal.size(); i++) {
            Estabelecimento e = listaFinal.get(i);
            opcoes[i + 2] = (i + 1) + ". " + e.nome + " (" + e.cidade + "/" + e.uf + ") — " + e.tipo;
        }

        rolarSuavementeParaView(containerEstabelecimentos, false);

        lunaFalarEChamarReconhecimentoVoz(
                resumoVisual,
                perguntaFalada,
                REQ_VOZ_ESCOLHER_ESTABELECIMENTO,
                "Luna ouvindo: diga o nome ou número do bar em " + cidade + "..."
        );
    }

    /**
     * Interpreta a fala ou o texto digitado (número ou nome do bar) e confirma o bar correspondente.
     */
    private void tratarEscolhaEstabelecimentoPorTextoOuVoz(String entrada) {
        if (entrada == null || entrada.trim().isEmpty()) return;
        String limpo = normalizarTexto(entrada.trim());

        // Se pediu explicitamente para listar os bares novamente
        if (ProcessadorComandosVoz.ehIntencaoListarBares(" " + limpo + " ")) {
            listarEstabelecimentosEPerguntarLuna();
            return;
        }

        // Se for uma intenção de busca por cidade (ex: "procure um bar em recife", "bares em olinda"):
        if (ehIntencaoDeBuscaOuFiltroBares(limpo)) {
            buscarEListarBaresLuna(entrada);
            return;
        }

        List<Estabelecimento> listaEst = obterEstabelecimentosFiltrados();
        if (listaEst.isEmpty()) {
            listaEst = catalogoEstabelecimentos;
        }

        // 1. Interpretação robusta de número cardinal ou ordinal (ex: "o primeiro", "número 2", "opção 3", "bar 1", "3")
        int indiceEscolhido = ProcessadorComandosVoz.interpretarNumeroEscolha(entrada, listaEst.size());
        if (indiceEscolhido >= 0 && indiceEscolhido < listaEst.size()) {
            mostrarConfirmacaoBarSelecionado(listaEst.get(indiceEscolhido));
            return;
        }

        // 2. Busca por similaridade semântica e correspondência de palavras no nome dos bares
        Estabelecimento melhorEncontrado = null;
        int maiorScore = 0;

        for (int i = 0; i < listaEst.size(); i++) {
            Estabelecimento e = listaEst.get(i);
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
                melhorEncontrado = e;
            }
        }

        // Se não achou na lista filtrada, procura no catálogo geral
        if (melhorEncontrado == null || maiorScore < 20) {
            for (int i = 0; i < catalogoEstabelecimentos.size(); i++) {
                Estabelecimento e = catalogoEstabelecimentos.get(i);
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
                    melhorEncontrado = e;
                }
            }
        }

        if (melhorEncontrado != null && maiorScore >= 20) {
            mostrarConfirmacaoBarSelecionado(melhorEncontrado);
            return;
        }

        // Se o usuário falou uma função ou comando (ex.: ajuda, teto de gastos, total, comanda, pix, etc.),
        // executa a função solicitada em vez de tentar inventar um bar!
        ProcessadorComandosVoz.ResultadoComando cmd = ProcessadorComandosVoz.processar(
                entrada,
                estabelecimentoSelecionado,
                ultimoTotalCentavos,
                adicionarTaxaDezPorCento
        );
        if (cmd.acao != ProcessadorComandosVoz.TipoAcao.COMANDO_NAO_RECONHECIDO &&
            cmd.acao != ProcessadorComandosVoz.TipoAcao.FILTRAR_OU_BUSCAR_LOCAL) {
            executarComandoVozUniversal(entrada);
            return;
        }

        // O estabelecimento NÃO existe no catálogo! NUNCA deixar o usuário no vácuo
        String cid = !cidadeFiltroAtual.equals("TODAS") ? cidadeFiltroAtual : (localizacaoAtualDetectada != null ? localizacaoAtualDetectada.cidade : "sua cidade");
        StringBuilder sbNomes = new StringBuilder();
        int max = Math.min(3, listaEst.size());
        for (int i = 0; i < max; i++) {
            sbNomes.append("Número ").append(i + 1).append(": ").append(listaEst.get(i).nome);
            if (i < max - 1) sbNomes.append(", ");
        }

        String falaAviso = "Não encontrei o bar " + entrada + ". Temos os seguintes bares em " + cid + ": " +
                sbNomes.toString() + ". Diga o número ou o nome de um bar cadastrado.";

        String visualAviso = "❌ Bar não encontrado: \"" + entrada + "\"\n\n" +
                "Bares disponíveis em " + cid + ":\n" + sbNomes.toString().replace(", ", "\n• ").replace("Número ", "• ") + "\n\n" +
                "Ouvindo seu comando no microfone da Luna (diga o número ou o nome)...";

        lunaFalarEChamarReconhecimentoVoz(
                visualAviso,
                falaAviso,
                REQ_VOZ_ESCOLHER_ESTABELECIMENTO,
                "Luna ouvindo: diga o número ou nome de um bar em " + cid + "..."
        );
    }

    private void iniciarReconhecimentoVoz(final int requestCode, String promptFalado) {
        if (runnableTimeoutLuna != null) {
            handlerLuna.removeCallbacks(runnableTimeoutLuna);
            runnableTimeoutLuna = null;
        }
        try {
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR");
            intent.putExtra(RecognizerIntent.EXTRA_PROMPT, promptFalado);
            startActivityForResult(intent, requestCode);
        } catch (Exception e) {
            mostrarDialogoSimulacaoVoz(requestCode);
        }
    }

    private void mostrarDialogoSimulacaoVoz(final int requestCode) {
        if (requestCode == REQ_VOZ_CONFIRMAR_ULTIMO_BAR) {
            final String nomeUltimo = ultimoBarSalvoSessao != null ? ultimoBarSalvoSessao.nome : "último local";
            final String[] opcoes = new String[]{
                    "✅ Sim, continuar no " + nomeUltimo,
                    "🔄 Escolher outro bar da lista"
            };
            new AlertDialog.Builder(this)
                    .setTitle("Continuar no último estabelecimento?")
                    .setItems(opcoes, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            tratarRespostaConfirmarUltimoBarLuna(which == 0 ? "sim" : "outro");
                        }
                    })
                    .setCancelable(true)
                    .show();
        } else if (requestCode == REQ_VOZ_ESCOLHER_ESTABELECIMENTO) {
            final List<Estabelecimento> listaEst = obterEstabelecimentosFiltrados().isEmpty()
                    ? catalogoEstabelecimentos
                    : obterEstabelecimentosFiltrados();

            final String[] nomes = new String[listaEst.size()];
            for (int i = 0; i < listaEst.size(); i++) {
                nomes[i] = (i + 1) + ". " + listaEst.get(i).nome + " (" + listaEst.get(i).cidade + ")";
            }

            new AlertDialog.Builder(this)
                    .setTitle("Escolha o estabelecimento")
                    .setItems(nomes, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            mostrarConfirmacaoBarSelecionado(listaEst.get(which));
                        }
                    })
                    .show();
        } else if (requestCode == REQ_VOZ_PERGUNTAR_SABER_VALOR) {
            final String[] opcoes = new String[]{"👍 Sim, quero saber o valor da conta", "👎 Não, continuar pedindo"};
            new AlertDialog.Builder(this)
                    .setTitle("Saber o valor da comanda?")
                    .setItems(opcoes, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            tratarRespostaSaberValorLuna(which == 0 ? "sim" : "nao");
                        }
                    })
                    .show();
        } else if (requestCode == REQ_VOZ_PERGUNTAR_TAXA_DEZ) {
            alternarTaxaDezPorCento(false, null);
        } else if (requestCode == REQ_VOZ_PERGUNTAR_QUER_PAGAR) {
            final String[] opcoes = new String[]{"💳 Sim, pagar agora nos bancos com Pix", "⏳ Não, pagar depois"};
            new AlertDialog.Builder(this)
                    .setTitle("Efetuar pagamento agora?")
                    .setItems(opcoes, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            tratarRespostaQuerPagarLuna(which == 0 ? "sim" : "nao");
                        }
                    })
                    .show();
        } else if (requestCode == REQ_VOZ_ESCOLHER_BANCO) {
            final String[] opcoesBanco = new String[]{
                    "💜 Nubank (com 10%)",
                    "🧡 Banco Inter (sem 10%)",
                    "💙 Caixa Econômica / Caixa Tem",
                    "🧡 Itaú",
                    "❤️ Bradesco",
                    "💛 Banco do Brasil",
                    "💚 PicPay / Mercado Pago",
                    "💁 Adicionar 10% do garçom",
                    "🙅 Tirar 10% do garçom",
                    "⏳ Cancelar e pagar depois"
            };
            new AlertDialog.Builder(this)
                    .setTitle("Escolha o banco para Pix")
                    .setItems(opcoesBanco, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            switch (which) {
                                case 0: tratarEscolhaBancoPorVozLuna("nubank com 10%"); break;
                                case 1: tratarEscolhaBancoPorVozLuna("banco inter sem 10%"); break;
                                case 2: tratarEscolhaBancoPorVozLuna("caixa"); break;
                                case 3: tratarEscolhaBancoPorVozLuna("itau"); break;
                                case 4: tratarEscolhaBancoPorVozLuna("bradesco"); break;
                                case 5: tratarEscolhaBancoPorVozLuna("banco do brasil"); break;
                                case 6: tratarEscolhaBancoPorVozLuna("picpay"); break;
                                case 7: tratarEscolhaBancoPorVozLuna("com 10%"); break;
                                case 8: tratarEscolhaBancoPorVozLuna("sem 10%"); break;
                                default: tratarEscolhaBancoPorVozLuna("depois"); break;
                            }
                        }
                    })
                    .show();
        } else if (requestCode == REQ_VOZ_BUSCA_LOCAL) {
            final String[] frasesBusca = new String[]{
                    "Quero um bar no Recife Antigo em Pernambuco com música baixa",
                    "Localizar bar no Alto da Sé em Olinda",
                    "Buscar bar em Caruaru no Alto do Moura",
                    "Localizar Bar do Cuscuz em Campina Grande na Paraíba",
                    "Buscar bar na Vila Madalena em São Paulo",
                    "Localizar restaurante na Estação das Docas em Belém do Pará"
            };
            new AlertDialog.Builder(this)
                    .setTitle("Escolha a busca por voz")
                    .setItems(frasesBusca, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            etBuscaQualquerBar.setText(frasesBusca[which]);
                            localizarQualquerBarComCardapio(frasesBusca[which]);
                        }
                    })
                    .show();
        } else if (requestCode == REQ_VOZ_PEDIDO_CARDAPIO) {
            final String[] frasesPedido = new String[]{
                    "Quero um caldinho de feijão e um suco de laranja natural",
                    "Me vê dois chopes gelados e uma macaxeira frita com queijo coalho",
                    "Adicionar o prato principal do cardápio e um suco natural",
                    "Quero uma porção de entrada e dois chopes gelados"
            };
            new AlertDialog.Builder(this)
                    .setTitle("Escolha o pedido falado")
                    .setItems(frasesPedido, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            executarPedidoConversacionalLuna(frasesPedido[which]);
                        }
                    })
                    .show();
        } else {
            final String[] frasesUniversal = new String[]{
                    "Quero duas coxinhas e uma cerveja gelada",
                    "Tirar uma cerveja da minha comanda",
                    "Quanto tá dando a conta com os 10%?",
                    "Adicionar os 10% de taxa de serviço",
                    "Tirar a taxa de 10% do garçom",
                    "Filtrar bares com conforto acústico (silenciosos)",
                    "Filtrar bares animados com som e música ao vivo",
                    "Mostrar bares com todos os níveis de som",
                    "Gerar Pix e abrir o aplicativo do Nubank",
                    "Abrir rota no Google Maps até este restaurante",
                    "Abrir cardápio completo deste bar",
                    "Salvar esta comanda no histórico do SQLite",
                    "Ouvir histórico de comandas salvas no banco",
                    "Localizar Bar do Cuscuz em Campina Grande",
                    "Limpar todos os itens da comanda",
                    "Ajuda com comandos de voz"
            };
            new AlertDialog.Builder(this)
                    .setTitle("Escolha um comando rápido")
                    .setItems(frasesUniversal, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            executarComandoVozUniversal(frasesUniversal[which]);
                        }
                    })
                    .show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        retornandoDeReconhecimentoVoz = true;
        cancelarReaberturaAutomaticaMicrofone();

        if (resultCode == RESULT_OK && data != null) {
            sessaoConversacionalLunaAtiva = true;
            ArrayList<String> matches = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (matches != null && !matches.isEmpty()) {
                String textoFalado = matches.get(0);

                // Intenção Global de Ajuda (Global Help Intent / Escape Hatch):
                // Intercepta pedidos de ajuda em qualquer etapa de voz, sem disparar busca ou repetição de cardápio.
                if (ProcessadorComandosVoz.ehIntencaoAjuda(textoFalado)) {
                    ProcessadorComandosVoz.ResultadoComando resAjuda = ProcessadorComandosVoz.processar(
                            textoFalado,
                            estabelecimentoSelecionado,
                            ultimoTotalCentavos,
                            adicionarTaxaDezPorCento
                    );
                    exibirDialogoAjudaVoz(resAjuda.mensagemTalkBack);
                    return;
                }

                if (requestCode == REQ_VOZ_CONFIRMAR_ULTIMO_BAR) {
                    tratarRespostaConfirmarUltimoBarLuna(textoFalado);
                } else if (requestCode == REQ_VOZ_BUSCA_LOCAL) {
                    etBuscaQualquerBar.setText(textoFalado);
                    localizarQualquerBarComCardapio(textoFalado);
                } else if (requestCode == REQ_VOZ_ESCOLHER_ESTABELECIMENTO) {
                    tratarEscolhaEstabelecimentoPorTextoOuVoz(textoFalado);
                } else if (requestCode == REQ_VOZ_PEDIDO_CARDAPIO) {
                    executarPedidoConversacionalLuna(textoFalado);
                } else if (requestCode == REQ_VOZ_PERGUNTAR_SABER_VALOR) {
                    tratarRespostaSaberValorLuna(textoFalado);
                } else if (requestCode == REQ_VOZ_PERGUNTAR_TAXA_DEZ) {
                    tratarRespostaTaxaDezLuna(textoFalado);
                } else if (requestCode == REQ_VOZ_PERGUNTAR_QUER_PAGAR) {
                    tratarRespostaQuerPagarLuna(textoFalado);
                } else if (requestCode == REQ_VOZ_ESCOLHER_BANCO) {
                    tratarEscolhaBancoPorVozLuna(textoFalado);
                } else {
                    executarComandoVozUniversal(textoFalado);
                }
            } else {
                sessaoConversacionalLunaAtiva = false;
            }
        } else if (resultCode == RESULT_CANCELED) {
            sessaoConversacionalLunaAtiva = false;
            String estNome = obterNomeEstabelecimentoSeguro(estabelecimentoSelecionado);
            String msg = "Comando de voz cancelado em " + estNome + ". Toque em Falar com a Luna quando quiser falar novamente.";
            atualizarPainelEFalar(msg, msg);
        }
    }

    /**
     * Motor Semântico e Intent Parser de Voz On-Device (Modelo 3).
     * Processa a fala em tempo real (0 ms de latência) e dispara a ação no aplicativo.
     */
    private void executarComandoVozUniversal(String fraseFalada) {
        ProcessadorComandosVoz.ResultadoComando resultado = ProcessadorComandosVoz.processar(
                fraseFalada,
                estabelecimentoSelecionado,
                ultimoTotalCentavos,
                adicionarTaxaDezPorCento
        );

        switch (resultado.acao) {
            case ADICIONAR_ITENS:
                executarAdicaoItensPorVoz(resultado);
                break;

            case REMOVER_ITENS:
                executarRemocaoItensPorVoz(resultado);
                break;

            case LIMPAR_COMANDA:
                executarLimpezaComandaPorVoz();
                break;

            case CONSULTAR_TOTAL:
                executarConsultaTotalPorVoz();
                break;

            case TAXA_DEZ_POR_CENTO_ATIVAR:
                executarAlteracaoTaxaPorVoz(true);
                break;

            case TAXA_DEZ_POR_CENTO_DESATIVAR:
                executarAlteracaoTaxaPorVoz(false);
                break;

            case TAXA_DEZ_POR_CENTO_PERGUNTAR:
                alternarTaxaDezPorCento(false, null);
                break;

            case FILTRAR_SOM_CONFORTO:
                aplicarFiltroSomPorVoz(ModoFiltroAcustico.COM_CONFORTO, resultado);
                break;

            case FILTRAR_SOM_ANIMADO:
                aplicarFiltroSomPorVoz(ModoFiltroAcustico.COM_SOM_ANIMADO, resultado);
                break;

            case FILTRAR_SOM_TODOS:
                aplicarFiltroSomPorVoz(ModoFiltroAcustico.TODOS, resultado);
                break;

            case PAGAR_PIX:
                iniciarFluxoPagamentoPixLuna();
                break;

            case ABRIR_BANCO:
                verificarAjusteTaxaDezPorFrase(resultado.fraseOriginal);
                executarAberturaBancoPorVoz(resultado.parametroTexto);
                break;

            case ABRIR_CARDAPIO_COMPLETO:
                falarCardapioCompletoEPerguntarPedido();
                break;

            case ABRIR_ROTA_MAPS:
                if (estabelecimentoSelecionado != null) {
                    abrirBarNoGoogleMaps(estabelecimentoSelecionado, true);
                } else {
                    atualizarPainelEFalar("Nenhum estabelecimento selecionado para traçar rota.", "Nenhum bar selecionado.");
                }
                break;

            case VER_BARES_MAPS:
                explorarBaresNoGoogleMaps(resultado.parametroTexto);
                break;

            case SALVAR_HISTORICO_BANCO:
                salvarComandaAtualNoHistoricoSQLite();
                String msgHist = "Comanda gravada com sucesso no histórico do SQLite. O que mais você deseja pedir ou consultar?";
                lunaFalarEChamarReconhecimentoVoz("💾 Comanda gravada no histórico do SQLite", msgHist, REQ_VOZ_PEDIDO_CARDAPIO, "Luna ouvindo seu próximo pedido...");
                break;

            case OUVIR_HISTORICO_BANCO:
                abrirPainelBancoDeDadosEHistorico();
                break;

            case CADASTRAR_PRATO_BANCO:
                abrirDialogoCadastrarNovoItemNoBanco();
                break;

            case ALTERAR_TETO_GASTOS:
                alternarTetoDeGastos();
                break;

            case OBTER_LOCALIZACAO_ATUAL:
                obterLocalizacaoAtualViaIa(true);
                break;

            case FILTRAR_OU_BUSCAR_LOCAL:
                etBuscaQualquerBar.setText(resultado.parametroTexto);
                if (ehIntencaoDeBuscaOuFiltroBares(resultado.parametroTexto)) {
                    buscarEListarBaresLuna(resultado.parametroTexto);
                } else {
                    localizarQualquerBarComCardapio(resultado.parametroTexto);
                }
                break;

            case AJUDA_VOZ:
                exibirDialogoAjudaVoz(resultado.mensagemTalkBack);
                break;

            case LISTAR_ESTABELECIMENTOS_LUNA:
                listarEstabelecimentosEPerguntarLuna();
                break;

            case COMANDO_NAO_RECONHECIDO:
            default:
                String avisoFalado = resultado.mensagemTalkBack;
                if (avisoFalado == null || avisoFalado.trim().isEmpty()) {
                    avisoFalado = "Não entendi esse comando. Você pode me pedir para listar os bares, escolher um prato, consultar a comanda ou pagar com Pix. Diga o que deseja fazer.";
                }
                lunaFalarEChamarReconhecimentoVoz(
                        resultado.mensagemVisual,
                        avisoFalado,
                        REQ_VOZ_UNIVERSAL,
                        "Luna ouvindo seu comando..."
                );
                break;
        }
    }

    private void aplicarFiltroSomPorVoz(ModoFiltroAcustico novoModo, ProcessadorComandosVoz.ResultadoComando resultado) {
        filtroAcusticoAtual = novoModo;
        atualizarRotulosFiltros();
        renderizarListaEstabelecimentos();
        List<Estabelecimento> visiveis = obterEstabelecimentosFiltrados();
        if (!visiveis.isEmpty()) {
            selecionarEstabelecimento(visiveis.get(0), false, false);
        }
        String msgVisual = "🔊 Filtro de Som por Voz: \"" + resultado.fraseOriginal + "\"\n" +
                "• Situação Atual: " + novoModo.rotuloBotao + "\n" +
                "• " + visiveis.size() + " estabelecimentos disponíveis.";
        String msgFalada = resultado.mensagemTalkBack + " " + visiveis.size() + " locais encontrados. Diga o nome do bar ou seu comando.";
        lunaFalarEChamarReconhecimentoVoz(msgVisual, msgFalada, REQ_VOZ_ESCOLHER_ESTABELECIMENTO, "Luna ouvindo: escolha o bar ou diga seu comando...");
    }

    private void executarAdicaoItensPorVoz(ProcessadorComandosVoz.ResultadoComando resultado) {
        StringBuilder nomes = new StringBuilder();
        for (int i = 0; i < resultado.itensModificados.size(); i++) {
            ProcessadorComandosVoz.ItemQtd iq = resultado.itensModificados.get(i);
            int atual = quantidadesComanda.containsKey(iq.item.id) ? quantidadesComanda.get(iq.item.id) : 0;
            quantidadesComanda.put(iq.item.id, atual + iq.quantidade);
            nomes.append(iq.quantidade).append("x ").append(iq.item.nome);
            if (i < resultado.itensModificados.size() - 1) nomes.append(", ");
        }

        renderizarCardapioEstabelecimento();
        recalcularComanda();
        if (bancoDados != null && estabelecimentoSelecionado != null) {
            bancoDados.salvarComandaAtivaNoBanco(estabelecimentoSelecionado.id, quantidadesComanda);
        }

        String msgVisual = "🎙️ Pedido por Voz: \"" + resultado.fraseOriginal + "\"\n" +
                "✅ Adicionado à comanda: " + nomes.toString() + "\n" +
                "💰 Total Atual: " + formatarMoedaCentavos(ultimoTotalCentavos) + " (Senha: " + senhaEntregaAtual + ")";
        String msgFalada = "Adicionado à sua conta: " + nomes.toString() +
                ". Total da comanda: " + formatarMoedaCentavos(ultimoTotalCentavos) +
                ". Senha: " + senhaEntregaAtual + ". O que mais deseja pedir?";
        lunaFalarEChamarReconhecimentoVoz(msgVisual, msgFalada, REQ_VOZ_PEDIDO_CARDAPIO, "Luna ouvindo seu próximo pedido...");
    }

    private void executarRemocaoItensPorVoz(ProcessadorComandosVoz.ResultadoComando resultado) {
        StringBuilder nomes = new StringBuilder();
        for (int i = 0; i < resultado.itensModificados.size(); i++) {
            ProcessadorComandosVoz.ItemQtd iq = resultado.itensModificados.get(i);
            int atual = quantidadesComanda.containsKey(iq.item.id) ? quantidadesComanda.get(iq.item.id) : 0;
            int novo = Math.max(0, atual - iq.quantidade);
            if (novo > 0) {
                quantidadesComanda.put(iq.item.id, novo);
            } else {
                quantidadesComanda.remove(iq.item.id);
            }
            nomes.append(iq.quantidade).append("x ").append(iq.item.nome);
            if (i < resultado.itensModificados.size() - 1) nomes.append(", ");
        }

        renderizarCardapioEstabelecimento();
        recalcularComanda();
        if (bancoDados != null && estabelecimentoSelecionado != null) {
            bancoDados.salvarComandaAtivaNoBanco(estabelecimentoSelecionado.id, quantidadesComanda);
            bancoDados.salvarConfiguracaoSessao(estabelecimentoSelecionado.id, tetoGastosCentavos, adicionarTaxaDezPorCento);
        }

        String totalFmt = formatarMoedaCentavos(ultimoTotalCentavos);
        String msgFalada = "Removi " + nomes.toString() + " da sua comanda. " +
                "Novo total a pagar: " + totalFmt + ". O que mais você deseja pedir ou consultar?";
        String msgVisual = "➖ Removido: " + nomes.toString() + "\n" +
                "💰 Novo Total: " + totalFmt + "\n\n" +
                "💡 Dica da Luna: Pode continuar pedindo por voz, tirar mais itens ou pedir a conta.";

        lunaFalarEChamarReconhecimentoVoz(msgVisual, msgFalada, REQ_VOZ_PEDIDO_CARDAPIO, "Luna ouvindo seu próximo pedido...");
    }

    private void executarLimpezaComandaPorVoz() {
        quantidadesComanda.clear();
        renderizarCardapioEstabelecimento();
        recalcularComanda();
        if (bancoDados != null && estabelecimentoSelecionado != null) {
            bancoDados.salvarComandaAtivaNoBanco(estabelecimentoSelecionado.id, quantidadesComanda);
            bancoDados.salvarConfiguracaoSessao(estabelecimentoSelecionado.id, tetoGastosCentavos, adicionarTaxaDezPorCento);
        }
        String msgVisual = "🗑️ Comanda Zerada por Voz com Sucesso!\nTodos os pratos e bebidas foram cancelados.";
        String msgFalada = "Todos os itens da sua comanda foram cancelados e a conta foi zerada com sucesso. O que você deseja pedir agora?";
        lunaFalarEChamarReconhecimentoVoz(msgVisual, msgFalada, REQ_VOZ_PEDIDO_CARDAPIO, "Luna ouvindo novos pedidos...");
    }

    private void falarCardapioCompletoEPerguntarPedido() {
        if (estabelecimentoSelecionado == null) {
            listarEstabelecimentosEPerguntarLuna();
            return;
        }

        barEscolhidoPeloUsuario = true;
        if (estabelecimentoSelecionado.cardapio.size() < 12) {
            completarCardapioDoEstabelecimento(estabelecimentoSelecionado);
            if (bancoDados != null) {
                bancoDados.atualizarCardapioEstabelecimentoNoBanco(estabelecimentoSelecionado);
            }
        }

        // Anuncia resumo conciso na Live Region (sem despejar 16+ itens corridos) e move o foco
        // para a seção estruturada do cardápio (subcabeçalhos por categoria e itens navegáveis no TalkBack).
        String resumoCurto = construirResumoCurtoCardapioParaPainel(estabelecimentoSelecionado);
        atualizarPainelEFalar(resumoCurto, resumoCurto);
        rolarSuavementeParaView(tvTituloCardapio, true);
    }

    private void executarConsultaTotalPorVoz() {
        int totalItens = 0;
        for (int q : quantidadesComanda.values()) totalItens += q;

        String estNome = estabelecimentoSelecionado != null ? estabelecimentoSelecionado.nome : "Estabelecimento";
        String subtotalFmt = formatarMoedaCentavos(ultimoSubtotalCentavos);
        String taxaFmt = formatarMoedaCentavos(ultimaTaxaServicoCentavos);
        String totalFmt = formatarMoedaCentavos(ultimoTotalCentavos);

        String msgVisual = "💰 Resumo da Comanda (" + estNome + "):\n" +
                "• Itens pedidos: " + totalItens + "\n" +
                "• Subtotal: " + subtotalFmt + "\n" +
                "• Taxa de 10%: " + (adicionarTaxaDezPorCento ? taxaFmt + " (Inclusa)" : "Desativada") + "\n" +
                "• TOTAL A PAGAR: " + totalFmt + "\n" +
                "• Senha de Atendimento: " + senhaEntregaAtual;

        if (totalItens > 0) {
            String msgFaladaCurta = "Total: " + totalFmt + ". Deseja pagar com Pix agora?";
            msgVisual += "\n\n💡 Dica da Luna: Diga \"Sim\" para pagar com Pix, ou faça mais pedidos.";
            lunaFalarEChamarReconhecimentoVoz(msgVisual, msgFaladaCurta, REQ_VOZ_PERGUNTAR_QUER_PAGAR, "Luna ouvindo: quer pagar com Pix agora?");
        } else {
            String vazia = "Comanda vazia. Diga o que deseja pedir ou 'ver cardápio'.";
            lunaFalarEChamarReconhecimentoVoz(msgVisual, vazia, REQ_VOZ_PEDIDO_CARDAPIO, "Luna ouvindo: o que deseja pedir?");
        }
    }

    private void executarAlteracaoTaxaPorVoz(boolean ativar) {
        adicionarTaxaDezPorCento = ativar;
        recalcularComanda();
        if (bancoDados != null && estabelecimentoSelecionado != null) {
            bancoDados.salvarConfiguracaoSessao(estabelecimentoSelecionado.id, tetoGastosCentavos, adicionarTaxaDezPorCento);
        }
        String taxaFmt = formatarMoedaCentavos(ultimaTaxaServicoCentavos);
        String totalFmt = formatarMoedaCentavos(ultimoTotalCentavos);

        String msgVisual = ativar
                ? "💁 Taxa de 10% do Garçom ADICIONADA por voz (" + taxaFmt + ")!\nNovo Total da Conta: " + totalFmt
                : "💁 Taxa de 10% do Garçom REMOVIDA por voz!\nNovo Total da Conta: " + totalFmt;
        String msgFalada = ativar
                ? "Taxa de dez por cento de " + taxaFmt + " adicionada à sua conta. O novo total a pagar é " + totalFmt + ". O que deseja pedir ou consultar?"
                : "Taxa de dez por cento removida da conta. O novo total a pagar é " + totalFmt + ". O que deseja pedir ou consultar?";

        lunaFalarEChamarReconhecimentoVoz(msgVisual, msgFalada, REQ_VOZ_PEDIDO_CARDAPIO, "Luna ouvindo seu próximo comando...");
    }

    private void executarAberturaBancoPorVoz(String nomeBanco) {
        if (ultimoSubtotalCentavos <= 0) {
            String msg = "Sua comanda ainda está vazia. Escolha itens no cardápio antes de abrir o aplicativo do " + nomeBanco + "!";
            lunaFalarEChamarReconhecimentoVoz(msg, msg, REQ_VOZ_PEDIDO_CARDAPIO, "Luna ouvindo seu pedido...");
            return;
        }

        List<BancoAppInfo> bancosInstalados = detectarBancosInstaladosNoCelular();
        BancoAppInfo bancoAlvo = null;
        for (BancoAppInfo b : bancosInstalados) {
            if (b.nomeBanco.equalsIgnoreCase(nomeBanco) || b.nomeBanco.toLowerCase(Locale.ROOT).contains(nomeBanco.toLowerCase(Locale.ROOT))) {
                bancoAlvo = b;
                break;
            }
        }

        if (bancoAlvo != null) {
            executarAberturaBancoComPix(bancoAlvo);
        } else {
            salvarComandaAtualNoHistoricoSQLite();
            copiarPixParaAreaDeTransferencia();
            String valorFmt = formatarMoedaCentavos(ultimoTotalCentavos);

            if (!bancosInstalados.isEmpty()) {
                BancoAppInfo primeiro = bancosInstalados.get(0);
                String msg = "O aplicativo do " + nomeBanco + " não está instalado neste celular. " +
                        "Mas encontrei o " + primeiro.nomeBanco + "! O código Pix de " + valorFmt +
                        " foi copiado. Abrindo o " + primeiro.nomeBanco + " para finalizar o pagamento.";
                atualizarPainelEFalar(msg, msg);
                executarAberturaBancoComPix(primeiro);
            } else {
                String msg = "O aplicativo do " + nomeBanco + " não está instalado neste celular. " +
                        "O código Pix de " + valorFmt + " foi copiado para a sua área de transferência. " +
                        "Abrindo o seletor do sistema para você colar e pagar!";
                atualizarPainelEFalar(msg, msg);
                abrirSeletorCompartilhamentoPix(valorFmt);
            }
        }
    }

    private void exibirDialogoAjudaVoz(String textoAjuda) {
        cancelarReaberturaAutomaticaMicrofone();
        sessaoConversacionalLunaAtiva = false;
        if (!podeExibirDialogoNaActivity(isFinishing(), isDestroyed())) {
            return;
        }

        final String[] comandosExemplos = obterComandosAjudaVoz();

        try {
            if (dialogoModalAtivo != null && dialogoModalAtivo.isShowing()) {
                dialogoModalAtivo.dismiss();
            }
            AlertDialog dlgAjuda = new AlertDialog.Builder(this)
                    .setTitle("Comandos de voz disponíveis")
                    .setItems(comandosExemplos, null)
                    .setPositiveButton("Entendido", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            dialog.dismiss();
                        }
                    })
                    .setNeutralButton("Falar comando agora", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            dialog.dismiss();
                            acionarAjudaLunaConversacional();
                        }
                    })
                    .create();
            dialogoModalAtivo = dlgAjuda;
            dlgAjuda.setOnDismissListener(new DialogInterface.OnDismissListener() {
                @Override
                public void onDismiss(DialogInterface dialog) {
                    if (dialogoModalAtivo == dialog) {
                        dialogoModalAtivo = null;
                    }
                }
            });
            dlgAjuda.show();
        } catch (Exception ignored) {
            dialogoModalAtivo = null;
        }
    }

    private List<ItemCardapio> encontrarItensNaFrase(String fraseNormalizada, Estabelecimento est) {
        List<ItemCardapio> achados = new ArrayList<ItemCardapio>();
        if (est == null) return achados;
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

    // --- 3 CASOS DE DEMONSTRAÇÃO ACADÊMICA (TEC.MD) ---

    private void executarCaso1() {
        if (catalogoEstabelecimentos.isEmpty()) return;
        regiaoFiltroAtual = "Nordeste";
        ufFiltroAtual = "PE";
        cidadeFiltroAtual = "Recife";
        filtroAcusticoAtual = ModoFiltroAcustico.COM_CONFORTO;
        atualizarRotulosFiltros();
        selecionarEstabelecimento(catalogoEstabelecimentos.get(0), false, false);
        String msg = "[Caso 1 · Busca de Bar Acústico]\n\n" +
                "Voz Reconhecida: 'Quero um bar no Recife Antigo com música baixa e espaço tranquilo para conversar.'\n\n" +
                "Recuperação em Grafo (GraphRAG):\n" +
                "• Região: Nordeste | Estado: Pernambuco (PE) | Cidade: Recife\n" +
                "• Bar Selecionado: Bar Cais do Sertão & Chopp (Recife Antigo)\n" +
                "• Ruído Médio: 58 dB (música instrumental ambiente baixa)\n" +
                "• Cardápio aberto e botão do Google Maps pronto para traçar a rota!";
        atualizarPainelEFalar(msg, "Bar encontrado em Recife, Pernambuco: Bar Cais do Sertão, com cinquenta e oito decibéis e cardápio aberto.");
    }

    private void executarCaso2() {
        if (catalogoEstabelecimentos.isEmpty()) return;
        regiaoFiltroAtual = "Nordeste";
        ufFiltroAtual = "PE";
        cidadeFiltroAtual = "Recife";
        filtroAcusticoAtual = ModoFiltroAcustico.TODOS;
        atualizarRotulosFiltros();
        Estabelecimento cais = catalogoEstabelecimentos.get(0);
        estabelecimentoSelecionado = cais;
        quantidadesComanda.clear();
        quantidadesComanda.put("cais_caldinho", 1);
        quantidadesComanda.put("cais_suco", 1);
        renderizarListaEstabelecimentos();
        renderizarCardapioEstabelecimento();
        recalcularComanda();

        String msg = "[Caso 2 · Pedido e Comanda Exata]\n\n" +
                "Voz Reconhecida: 'Vou querer uma porção de caldinho de feijão e um suco de laranja natural, por favor.'\n\n" +
                "Itens Somados na Comanda:\n" +
                "1. Caldinho de feijão: R$ 12,00\n" +
                "2. Suco de laranja natural: R$ 10,00\n" +
                "• Total da Comanda: R$ 22,00 (sem erro de centavos)\n" +
                "• Toque no botão verde 'PAGAR R$ 22,00 NO APP DO SEU BANCO' para pagar!";
        atualizarPainelEFalar(msg, "Pedido confirmado: um caldinho de feijão e um suco de laranja. Total: vinte e dois reais. Toque no botão verde para abrir o aplicativo do seu banco.");
    }

    private void executarCaso3() {
        if (catalogoEstabelecimentos.isEmpty()) return;
        regiaoFiltroAtual = "Nordeste";
        ufFiltroAtual = "PE";
        cidadeFiltroAtual = "Recife";
        filtroAcusticoAtual = ModoFiltroAcustico.COM_SOM_ANIMADO;
        atualizarRotulosFiltros();
        Estabelecimento cais = catalogoEstabelecimentos.get(0);
        estabelecimentoSelecionado = cais;
        quantidadesComanda.clear();
        quantidadesComanda.put("cais_macaxeira", 1);
        renderizarListaEstabelecimentos();
        renderizarCardapioEstabelecimento();
        recalcularComanda();

        String msg = "[Caso 3 · Teste com Ruído de Bar (Onde a IA Erra)]\n\n" +
                "Áudio de Entrada: 'Me vê dois chopes gelados e uma porção de macaxeira frita com queijo coalho.'\n" +
                "Transcrição com Ruído (84 dB): 'com 2 corpos gelados e uma corção de macaxeira frita com queijo coalho'\n\n" +
                "• O modelo trocou 'dois chopes' por '2 corpos', somando apenas a Macaxeira Frita (R$ 34,00).\n" +
                "• O usuário pode adicionar os 2 chopes diretamente no cardápio interativo acima antes de pagar no banco!";
        atualizarPainelEFalar(msg, "Atenção: áudio com ruído. Apenas macaxeira frita foi confirmada por trinta e quatro reais. Você pode tocar no Chope no cardápio para completar o pedido.");
    }

    // --- UTILITÁRIOS DETERMINÍSTICOS (HAVERSINE, PIX BR CODE CRC16, TEXTO) ---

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
        limpo = limpo.replaceAll("[^A-Za-z0-9]", "");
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

    private static String calcularCrc16(String payload) {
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

    private static final Pattern PATTERN_DIACRITICOS = Pattern.compile("[\\p{InCombiningDiacriticalMarks}]");
    private static final Pattern PATTERN_NAO_ALFANUM = Pattern.compile("[^a-z0-9\\s]");
    private static final Pattern PATTERN_PROCULRE = Pattern.compile("\\bproculre\\b");
    private static final Pattern PATTERN_PROCULRAR = Pattern.compile("\\bproculrar\\b");
    private static final Pattern PATTERN_BA = Pattern.compile("\\bba\\b");
    private static final Pattern PATTERN_ESPACOS = Pattern.compile("\\s+");

    public static String normalizarTexto(String s) {
        if (s == null) return "";
        String norm = Normalizer.normalize(s, Normalizer.Form.NFD);
        norm = PATTERN_DIACRITICOS.matcher(norm).replaceAll("").toLowerCase(Locale.US);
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

    private static String capitalizarFrase(String s) {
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

    private static String limparTextoAcessivel(String texto) {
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

    /**
     * Atualiza o painel de status (configurado com android:accessibilityLiveRegion="polite").
     * Emite uma única mutação limpa (setText sem contentDescription divergente) e deduplica
     * mensagens idênticas consecutivas para evitar leitura duplicada no TalkBack.
     */
    private void atualizarPainelEFalar(final String textoVisual, final String textoFalado) {
        if (tvResultado == null) return;
        String textoUnico = resolverTextoUnicoPainel(textoVisual, textoFalado);
        if (!deveAtualizarTextoPainel(ultimoTextoPainelAnunciado, textoUnico)) {
            return;
        }
        ultimoTextoPainelAnunciado = textoUnico;
        tvResultado.setContentDescription(null);
        tvResultado.setText(textoUnico);
    }

    /**
     * Atualiza o painel de status para o leitor de tela do sistema (TalkBack).
     * Seguindo o padrão push-to-talk acessível de mercado (Google Assistant, Be My Eyes,
     * Seeing AI, Envision AI), não reabre o microfone automaticamente por timer sobre a fala
     * do leitor de tela, evitando auto-captura acústica e repetições em loop.
     */
    private void lunaFalarEChamarReconhecimentoVoz(final String textoParaFalar, final int requestCodeVoz, final String promptMicrofone) {
        lunaFalarEChamarReconhecimentoVoz(null, textoParaFalar, requestCodeVoz, promptMicrofone);
    }

    private void lunaFalarEChamarReconhecimentoVoz(final String textoVisual, final String textoParaFalar, final int requestCodeVoz, final String promptMicrofone) {
        cancelarReaberturaAutomaticaMicrofone();
        atualizarPainelEFalar(
                (textoVisual != null && !textoVisual.trim().isEmpty()) ? textoVisual : textoParaFalar,
                textoParaFalar
        );

        if (!sessaoConversacionalLunaAtiva || !deveReabrirMicrofoneAutomaticamente()) {
            sessaoConversacionalLunaAtiva = false;
            return;
        }
    }

    private void falar(String texto) {
        if (texto == null || texto.trim().isEmpty()) return;
        atualizarPainelEFalar(texto, texto);
    }

    private int dpParaPx(float dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }

    private void aplicarEstiloCartaoBotao(Button btn, String hexFundo, String hexBorda, float raioDp) {
        if (btn == null) return;
        GradientDrawable forma = new GradientDrawable();
        forma.setShape(GradientDrawable.RECTANGLE);
        forma.setColor(Color.parseColor(hexFundo));
        forma.setCornerRadius(dpParaPx(raioDp));
        forma.setStroke(dpParaPx(1.5f), Color.parseColor(hexBorda));
        RippleDrawable ripple = new RippleDrawable(
                ColorStateList.valueOf(Color.parseColor("#40FFFFFF")),
                forma,
                null
        );
        btn.setBackground(ripple);
    }

    private void rolarSuavementeParaView(final View alvo, final boolean focarNoAlvo) {
        if (scrollPrincipal == null || alvo == null) return;
        scrollPrincipal.post(new Runnable() {
            @Override
            public void run() {
                int y = 0;
                View atual = alvo;
                while (atual != null && atual != scrollPrincipal) {
                    y += atual.getTop();
                    ViewParent pai = atual.getParent();
                    if (pai instanceof View && pai != scrollPrincipal) {
                        atual = (View) pai;
                    } else {
                        break;
                    }
                }
                scrollPrincipal.smoothScrollTo(0, Math.max(0, y - dpParaPx(8)));
                if (focarNoAlvo) {
                    alvo.sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_FOCUSED);
                }
            }
        });
    }

    private void atualizarBarraInferiorFixa(int totalUnidades, int totalCentavos) {
        if (tvDockResumoComanda == null) return;
        String textoResumo = formatarResumoBarraInferior(totalUnidades, totalCentavos, tetoGastosCentavos);
        tvDockResumoComanda.setText(textoResumo);
        boolean acimaTeto = totalUnidades > 0 && totalCentavos > tetoGastosCentavos;
        tvDockResumoComanda.setTextColor(Color.parseColor(acimaTeto ? "#FCA5A5" : "#FACC15"));
        String descItens = totalUnidades == 1 ? "1 item" : (totalUnidades + " itens");
        tvDockResumoComanda.setContentDescription(
                "Resumo fixo da comanda: " + descItens + ", total " + formatarMoedaCentavos(totalCentavos) +
                        (acimaTeto ? ". Atenção: ultrapassou o teto de gastos." : ".")
        );
        if (btnDockPagar != null) {
            btnDockPagar.setText(totalUnidades > 0 ? "Pagar " + formatarMoedaCentavos(totalCentavos) : "Pagar Pix");
        }
    }

    static String formatarResumoBarraInferior(int totalItens, int totalCentavos, int tetoCentavos) {
        int qtdSegura = Math.max(0, totalItens);
        int centavosSeguro = Math.max(0, totalCentavos);
        String rotuloItens = qtdSegura == 1 ? "1 item" : (qtdSegura + " itens");
        String valorFmt = formatarMoedaCentavos(centavosSeguro);
        if (qtdSegura > 0 && tetoCentavos > 0 && centavosSeguro > tetoCentavos) {
            return "Comanda: " + rotuloItens + " • " + valorFmt + " (Acima do teto)";
        }
        return "Comanda: " + rotuloItens + " • " + valorFmt;
    }

    static String obterCorHexConfortoAcustico(int decibeis) {
        if (decibeis <= 62) {
            return "#166534"; // Verde AAA (7.13:1) - Conforto acústico silencioso
        } else if (decibeis <= 74) {
            return "#92400E"; // Âmbar escuro AAA (7.08:1) - Som moderado
        } else {
            return "#991B1B"; // Vermelho escuro AAA (8.09:1) - Ambiente agitado
        }
    }

    static boolean usaCartoesArredondadosDinamicos() {
        return true;
    }

    private void atualizarCartaoChegadaGpsSenha(int totalUnidades) {
        if (tvStatusChegadaGpsSenha == null) return;
        String nomeLocal = obterNomeEstabelecimentoSeguro(estabelecimentoSelecionado);
        String textoCartao = formatarCartaoChegadaGpsSenha(totalUnidades, senhaEntregaAtual, preparoLiberadoViaGps, nomeLocal);
        tvStatusChegadaGpsSenha.setText(textoCartao);
        tvStatusChegadaGpsSenha.setContentDescription(textoCartao);
        if (btnLiberarPreparoGps != null) {
            if (totalUnidades <= 0) {
                btnLiberarPreparoGps.setText("Cheguei no Bar: Liberar Preparo com Senha");
            } else if (preparoLiberadoViaGps) {
                btnLiberarPreparoGps.setText("Preparo Liberado na Mesa • Senha " + senhaEntregaAtual);
            } else {
                btnLiberarPreparoGps.setText("Cheguei no Bar: Liberar Senha " + senhaEntregaAtual);
            }
        }
    }

    static String formatarCabecalhoCategoriaCardapio(String categoria, int qtdItens) {
        String catLimpa = (categoria == null || categoria.trim().isEmpty()) ? "Cardápio" : categoria.trim();
        int qtdSegura = Math.max(0, qtdItens);
        String contagem = qtdSegura == 1 ? "1 item" : (qtdSegura + " itens");
        return catLimpa.toUpperCase(new Locale("pt", "BR")) + " (" + contagem + ")";
    }

    static boolean usaSubcabecalhosAcessiveisNoCardapio() {
        return true;
    }

    static String formatarCartaoChegadaGpsSenha(int totalItens, String senhaCurta, boolean preparoLiberadoGps, String nomeLocal) {
        String localSeguro = (nomeLocal == null || nomeLocal.trim().isEmpty()) ? "estabelecimento escolhido" : nomeLocal.trim();
        String senhaSegura = (senhaCurta == null || senhaCurta.trim().isEmpty()) ? "0000" : senhaCurta.trim();
        if (totalItens <= 0) {
            return "Pedido Antecipado (Antes de Sair): Monte sua comanda para gerar sua Senha Curta e liberar o preparo na chegada pelo GPS, sem QR Code e sem fila.";
        }
        if (preparoLiberadoGps) {
            return "Chegada GPS confirmada em " + localSeguro + " • Preparo liberado. Senha Curta na Mesa: " + senhaSegura + " (informe ao garçom, sem QR Code e sem fila).";
        }
        return "Senha Curta na Mesa: " + senhaSegura + " • Pedido Antecipado pronto em " + localSeguro + ". Ao chegar, libere o preparo pelo GPS sem QR Code e sem fila.";
    }

    static String formatarSeloConfortoEstabelecimento(int decibeis, String nivelRuido) {
        String nivelSeguro = (nivelRuido == null || nivelRuido.trim().isEmpty()) ? "Moderado" : nivelRuido.trim();
        return "Selo Conforto Acústico: " + nivelSeguro + " (" + decibeis + " dB) • Sem QR Code / GPS";
    }

    @Override
    protected void onDestroy() {
        fecharDialogoComSeguranca(dialogoAvisoGoogleMaps);
        dialogoAvisoGoogleMaps = null;
        fecharDialogoComSeguranca(dialogoModalAtivo);
        dialogoModalAtivo = null;
        cancelarReaberturaAutomaticaMicrofone();
        cancelarLocalizacaoPendente();
        executorBackground.shutdownNow();
        super.onDestroy();
    }
}
