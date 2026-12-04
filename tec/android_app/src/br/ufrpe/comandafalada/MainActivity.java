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

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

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
    private static final int REQ_LER_QR_CODE_PIX = 115;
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
        public String chavePix;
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

    private static final String[] REGIOES_BRASIL = CatalogoEstabelecimentosRepositorio.REGIOES_BRASIL;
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

    private static final EstadoInfo[] ESTADOS_BRASIL = CatalogoEstabelecimentosRepositorio.ESTADOS_BRASIL;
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
    private int numeroPessoasDivisao = 1;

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
        DialogosPagamentoPixHelper.vincularBotoesAssistenciaPagamento(this, criarCallbackPagamentoPix());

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
        NavegacaoAcessivelHelper.vincularBotoesFecharParaInicio(this, new Runnable() {
            @Override
            public void run() { voltarParaTelaInicial(); }
        });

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
        return AcessibilidadeTalkBackHelper.obterTituloPopupAvisoGoogleMaps();
    }

    public static String obterMensagemPopupAvisoGoogleMaps() {
        return AcessibilidadeTalkBackHelper.obterMensagemPopupAvisoGoogleMaps();
    }

    public static boolean deveExibirPopupAvisoGoogleMaps(boolean jaExibidoNaSessao, boolean veioDeIntentGoogleMaps) {
        return AcessibilidadeTalkBackHelper.deveExibirPopupAvisoGoogleMaps(jaExibidoNaSessao, veioDeIntentGoogleMaps);
    }

    public static boolean deveFocarPainelNoOnResume(boolean popupAvisoAberto) {
        return AcessibilidadeTalkBackHelper.deveFocarPainelNoOnResume(popupAvisoAberto);
    }

    public static boolean deveFocarPainelNoOnResume(boolean algumDialogoModalAberto, boolean retornandoDeComandoVoz, boolean painelJaFocadoNaSessao) {
        return AcessibilidadeTalkBackHelper.deveFocarPainelNoOnResume(algumDialogoModalAberto, retornandoDeComandoVoz, painelJaFocadoNaSessao);
    }

    public static boolean deveReabrirMicrofoneAutomaticamente() {
        return AcessibilidadeTalkBackHelper.deveReabrirMicrofoneAutomaticamente();
    }

    public static String construirResumoCurtoCardapioParaPainel(Estabelecimento est) {
        return AcessibilidadeTalkBackHelper.construirResumoCurtoCardapioParaPainel(est);
    }

    public static String resolverTextoUnicoPainel(String textoVisual, String textoFalado) {
        return AcessibilidadeTalkBackHelper.resolverTextoUnicoPainel(textoVisual, textoFalado);
    }

    public static boolean deveAtualizarTextoPainel(String textoAnterior, String novoTexto) {
        return AcessibilidadeTalkBackHelper.deveAtualizarTextoPainel(textoAnterior, novoTexto);
    }

    public static String[] obterComandosAjudaVoz() {
        return AcessibilidadeTalkBackHelper.obterComandosAjudaVoz();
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
        return CatalogoEstabelecimentosRepositorio.resolverEstabelecimentoAposFiltroCidade(atual, listaFiltradaCidade);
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
        return IntegracaoGoogleMapsParser.ehUfValida(uf);
    }

    public static String extrairNomeBarDeUriDoMapsEstatico(Uri uri) {
        return IntegracaoGoogleMapsParser.extrairNomeBarDeUriDoMaps(uri);
    }

    public static DadosBarMaps extrairDadosDetalhadosDoMaps(String subject, String text, Uri uri, String cidadePadrao, String ufPadrao) {
        return IntegracaoGoogleMapsParser.extrairDadosDetalhadosDoMaps(subject, text, uri, cidadePadrao, ufPadrao);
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

        if (Intent.ACTION_SEND.equals(action) && AssistentePagamentoPixIA.pareceCodigoPixEmv(text)) {
            processarQrCodePixRecebido(text);
            return true;
        }
        processarCompartilhamentoGoogleMaps(subject, text, dataUri);
        return true;
    }

    /**
     * Busca estabelecimento correspondente ao local compartilhado pelo Google Maps,
     * respeitando rigorosamente a cidade informada para nunca abrir um bar homônimo de outra cidade.
     */
    public static Estabelecimento buscarEstabelecimentoParaMaps(List<Estabelecimento> catalogo, DadosBarMaps dados) {
        return CatalogoEstabelecimentosRepositorio.buscarEstabelecimentoParaMaps(catalogo, dados);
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

        // 2. Política de veracidade absoluta: não inventar estabelecimento nem cardápio fictício
        String localInfo = dados.nomeBar + (!dados.cidade.isEmpty() ? (" (" + dados.cidade + (!dados.uf.isEmpty() ? "/" + dados.uf : "") + ")") : "");
        String avisoSemCadastro = "O estabelecimento " + localInfo +
                " ainda não possui cardápio real verificado cadastrado na Comanda Falada. " +
                "Para não exibir informações falsas, nenhum cardápio fictício foi gerado.";
        atualizarPainelEFalar(avisoSemCadastro, avisoSemCadastro);    }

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
        return CatalogoEstabelecimentosRepositorio.buscarEstadoPorUf(uf);
    }

    private EstadoInfo encontrarEstadoPorCidade(String nomeCidade) {
        return CatalogoEstabelecimentosRepositorio.encontrarEstadoPorCidade(nomeCidade);
    }

    private String detectarCidadeNoTexto(String textoNorm, EstadoInfo stPreferido) {
        return CatalogoEstabelecimentosRepositorio.detectarCidadeNoTexto(textoNorm, stPreferido);
    }

    private EstadoInfo detectarEstadoNoTexto(String textoNorm) {
        return CatalogoEstabelecimentosRepositorio.detectarEstadoNoTexto(textoNorm);
    }
    public static Estabelecimento buscarMelhorEstabelecimentoPorConsulta(
            List<Estabelecimento> catalogo,
            String consultaOriginal,
            String cidadePreferida,
            String ufPreferida
    ) {
        return CatalogoEstabelecimentosRepositorio.buscarMelhorEstabelecimentoPorConsulta(
                catalogo, consultaOriginal, cidadePreferida, ufPreferida
        );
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
        return IntegracaoGoogleMapsParser.detectarCategoriaNoTexto(norm, categoriaFiltroAtual);
    }

    public static boolean pertenceACategoria(Estabelecimento est, String categoriaFiltro) {
        return CatalogoEstabelecimentosRepositorio.pertenceACategoria(est, categoriaFiltro);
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
        CatalogoEstabelecimentosRepositorio.popularEcossistemaCompletoNaLista(st, cidade, catalogo, banco);
    }
    private void garantirBarComCardapioNaCidade(EstadoInfo st, String cidade) {
        // Política de veracidade absoluta: não inventa estabelecimentos fictícios para cidades sem cadastro verificado.
    }

    private void garantirEstabelecimentoNaCidadeECategoria(EstadoInfo st, String cidade, String categoria) {
        // Política de veracidade absoluta: não fabrica nomes fictícios por cidade/categoria.
    }
    private Estabelecimento criarEstabelecimentoPorCategoria(String idPrefix, String nomeLocal, String categoria, EstadoInfo st, String cidade) {
        EngineIALocalizacao.CidadeCentroid cc = EngineIALocalizacao.buscarCentroidCidade(cidade, st.uf);
        double lat = (cc != null) ? cc.latitude : st.lat;
        double lon = (cc != null) ? cc.longitude : st.lon;
        return criarEstabelecimentoPorCategoriaEGeo(idPrefix, nomeLocal, categoria, st, cidade, "Centro", lat, lon, 60, "Baixo (Confortável)");
    }

    public static Estabelecimento criarEstabelecimentoPorCategoriaEGeo(
            String idPrefix, String nomeLocal, String categoria, EstadoInfo st,
            String cidade, String bairro, double latitude, double longitude, int decibeis, String nivelRuido
    ) {
        return CatalogoEstabelecimentosRepositorio.criarEstabelecimentoPorCategoriaEGeo(
                idPrefix, nomeLocal, categoria, st, cidade, bairro, latitude, longitude, decibeis, nivelRuido
        );
    }

    private Estabelecimento criarEstabelecimentoComCardapioRegional(String idPrefix, String nomeBar, EstadoInfo st, String cidade) {
        EngineIALocalizacao.CidadeCentroid cc = EngineIALocalizacao.buscarCentroidCidade(cidade, st.uf);
        double lat = (cc != null) ? cc.latitude : st.lat;
        double lon = (cc != null) ? cc.longitude : st.lon;
        return criarEstabelecimentoComCardapioRegionalEGeo(idPrefix, nomeBar, st, cidade, "Centro", lat, lon, 60, "Baixo (Confortável)");
    }

    public static Estabelecimento criarEstabelecimentoComCardapioRegionalEGeo(
            String idPrefix, String nomeBar, EstadoInfo st, String cidade,
            String bairro, double latitude, double longitude, int decibeis, String nivelRuido
    ) {
        return CatalogoEstabelecimentosRepositorio.criarEstabelecimentoComCardapioRegionalEGeo(
                idPrefix, nomeBar, st, cidade, bairro, latitude, longitude, decibeis, nivelRuido
        );
    }
    private void carregarGrafoNacionalDeBares() {
        catalogoEstabelecimentos.clear();
        catalogoEstabelecimentos.addAll(CatalogoEstabelecimentosRepositorio.carregarEstabelecimentosBase());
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
    public static void completarCardapioDoEstabelecimento(Estabelecimento est) {
        CatalogoEstabelecimentosRepositorio.completarCardapioDoEstabelecimento(est);
    }

    public static void adicionarSeNaoExistir(Estabelecimento est, ItemCardapio novoItem) {
        CatalogoEstabelecimentosRepositorio.adicionarSeNaoExistir(est, novoItem);
    }
    private List<Estabelecimento> obterEstabelecimentosFiltrados() {
        return CatalogoEstabelecimentosRepositorio.filtrarEstabelecimentos(
                catalogoEstabelecimentos, regiaoFiltroAtual, ufFiltroAtual,
                cidadeFiltroAtual, categoriaFiltroAtual, filtroAcusticoAtual, termoBuscaAtual
        );
    }
    private void renderizarListaEstabelecimentos() {
        containerEstabelecimentos.removeAllViews();
        List<Estabelecimento> visiveis = obterEstabelecimentosFiltrados();

        if (visiveis.isEmpty()) {
            TextView tvVazio = new TextView(this);
            tvVazio.setText("Nenhum estabelecimento real com cardápio verificado encontrado para este filtro. Para evitar informações falsas, exibimos apenas locais reais verificados. Limpe os filtros ou toque em Explorar no Google Maps.");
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
            numeroPessoasDivisao = 1;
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
        int valorEfetivoCentavos = DialogosPagamentoPixHelper.obterValorEfetivoCentavos(ultimoTotalCentavos, numeroPessoasDivisao);
        boolean possuiPixOficial = estabelecimentoSelecionado.chavePix != null && !estabelecimentoSelecionado.chavePix.trim().isEmpty();
        ultimoPayloadPix = possuiPixOficial ? gerarPayloadPix(
                estabelecimentoSelecionado.chavePix,
                estabelecimentoSelecionado.nome,
                estabelecimentoSelecionado.cidade,
                valorEfetivoCentavos / 100.0,
                "PED" + senhaEntregaAtual
        ) : "";

        sb.append("----------------------------------------\n");
        sb.append("Subtotal dos Itens: ").append(formatarMoedaCentavos(ultimoSubtotalCentavos)).append("\n");
        sb.append("Taxa de Serviço (10%): ").append(
                adicionarTaxaDezPorCento
                        ? ("+ " + formatarMoedaCentavos(ultimaTaxaServicoCentavos) + " (Incluída)")
                        : "R$ 0,00 (Não incluída)"
        ).append("\n");
        sb.append("SOMA TOTAL DA COMANDA: ").append(formatarMoedaCentavos(ultimoTotalCentavos)).append("\n");
        if (numeroPessoasDivisao > 1) {
            sb.append(AssistentePagamentoPixIA.calcularDivisaoComanda(ultimoTotalCentavos, numeroPessoasDivisao).resumoAcessivel).append("\n");
        }
        sb.append("Teto de Gastos (").append(formatarMoedaCentavos(tetoGastosCentavos)).append("): ")
                .append(dentroDoTeto ? "Dentro do limite" : "ATENÇÃO: ULTRAPASSOU O TETO!").append("\n");
        sb.append("Senha Curta de Entrega: ").append(senhaEntregaAtual).append("\n");
        sb.append("Banco SQLite: Comanda salva automaticamente no celular\n");
        if (possuiPixOficial) {
            sb.append("Pix Copia e Cola (BR Code):\n").append(ultimoPayloadPix);
        } else {
            sb.append("Chave Pix oficial: ainda não cadastrada para este estabelecimento. Use Ler QR Code Pix ou Informar Chave Pix Real.");
        }

        tvResumoComanda.setText(sb.toString());
        tvResumoComanda.setContentDescription(
                "Resumo da comanda em " + estabelecimentoSelecionado.nome +
                        ". Subtotal dos itens: " + formatarMoedaCentavos(ultimoSubtotalCentavos) +
                        ". Taxa de dez por cento: " + (adicionarTaxaDezPorCento ? formatarMoedaCentavos(ultimaTaxaServicoCentavos) : "não incluída") +
                        ". Soma total: " + formatarMoedaCentavos(ultimoTotalCentavos) +
                        ". Senha de entrega: " + senhaEntregaAtual + "."
        );
        btnPagarBanco.setText(DialogosPagamentoPixHelper.formatarRotuloBotaoPagar(ultimoTotalCentavos, numeroPessoasDivisao));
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
        return ComandaPixUtilitarios.converterTextoReaisParaCentavos(texto);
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
        if (bancosInstaladosCache != null) return bancosInstaladosCache;
        bancosInstaladosCache = ComandaPixUtilitarios.detectarBancosInstalados(this);
        return bancosInstaladosCache;
    }
    private void renderizarBancosInstalados() {
        renderizarBancosInstaladosComLista(detectarBancosInstaladosNoCelular());
    }

    private void renderizarBancosInstaladosComLista(List<BancoAppInfo> bancos) {
        DialogosPagamentoPixHelper.renderizarBancosInstalados(this, containerBancosInstalados, bancos, new DialogosPagamentoPixHelper.CallbackBancoSelecionado() {
            @Override
            public void onBancoSelecionado(BancoAppInfo banco) {
                copiarPixEAbrirBancoEspecifico(banco);
            }
        });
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

    private DialogosPagamentoPixHelper.CallbackPagamento criarCallbackPagamentoPix() {
        return new DialogosPagamentoPixHelper.CallbackPagamento() {
            @Override public void onAbrirLeitorQrCode() { abrirLeitorQrCodePix(); }
            @Override public void onConferirPixColado() { conferirPixDaAreaDeTransferencia(); }
            @Override public void onAbrirInformarChave() { abrirDialogoInformarChavePix(); }
            @Override public void onAbrirDividirConta() { abrirDialogoDividirConta(); }
            @Override public void onAnunciarPainel(String mensagem) { atualizarPainelEFalar(mensagem, mensagem); }
            @Override public void onDivisaoContaDefinida(int numeroPessoas) { definirDivisaoConta(numeroPessoas); }
            @Override public void onChavePixInformada(String chaveNorm, String tipo, boolean salvar) { aplicarChavePixReal(chaveNorm, tipo, salvar); }
            @Override public void onSalvarChavePixExtraidaDoQr(String chavePix, String rec) { aplicarChavePixReal(chavePix, "QR Code", true); }
            @Override public void onConfirmarPagarComPayload(String payloadPronto, int valorCentavos) {
                if (payloadPronto != null && !payloadPronto.trim().isEmpty()) { ultimoPayloadPix = payloadPronto.trim(); }
                prosseguirPagamentoNosBancosConversacional();
            }
        };
    }

    private void abrirLeitorQrCodePix() {
        sessaoConversacionalLunaAtiva = false;
        Intent it = new Intent(this, LeitorQrPixActivity.class);
        it.putExtra(LeitorQrPixActivity.EXTRA_VALOR_COMANDA_CENTAVOS, DialogosPagamentoPixHelper.obterValorEfetivoCentavos(ultimoTotalCentavos, numeroPessoasDivisao));
        startActivityForResult(it, REQ_LER_QR_CODE_PIX);
    }

    private void conferirPixDaAreaDeTransferencia() {
        sessaoConversacionalLunaAtiva = false;
        boolean temChave = estabelecimentoSelecionado != null && estabelecimentoSelecionado.chavePix != null && !estabelecimentoSelecionado.chavePix.trim().isEmpty();
        AlertDialog.Builder dlg = DialogosPagamentoPixHelper.analisarAreaDeTransferenciaPix(this, DialogosPagamentoPixHelper.obterValorEfetivoCentavos(ultimoTotalCentavos, numeroPessoasDivisao), obterNomeEstabelecimentoSeguro(estabelecimentoSelecionado), temChave, criarCallbackPagamentoPix());
        if (dlg != null) exibirDialogoSeguro(dlg);
    }

    private void abrirDialogoInformarChavePix() {
        sessaoConversacionalLunaAtiva = false;
        String atual = estabelecimentoSelecionado != null ? estabelecimentoSelecionado.chavePix : "";
        exibirDialogoSeguro(DialogosPagamentoPixHelper.criarDialogoInformarChavePix(this, obterNomeEstabelecimentoSeguro(estabelecimentoSelecionado), atual, criarCallbackPagamentoPix()));
    }

    private void abrirDialogoDividirConta() {
        sessaoConversacionalLunaAtiva = false;
        exibirDialogoSeguro(DialogosPagamentoPixHelper.criarDialogoDividirConta(this, ultimoTotalCentavos, numeroPessoasDivisao, criarCallbackPagamentoPix()));
    }

    private void aplicarChavePixReal(String chaveNormalizada, String tipo, boolean salvarNoBar) {
        if (estabelecimentoSelecionado == null) return;
        estabelecimentoSelecionado.chavePix = chaveNormalizada;
        if (salvarNoBar && bancoDados != null) bancoDados.salvarOuAtualizarEstabelecimento(estabelecimentoSelecionado);
        recalcularComanda();
        String msg = "Chave Pix (" + tipo + ") registrada para " + estabelecimentoSelecionado.nome + ". Código Pix atualizado e pronto para pagar.";
        atualizarPainelEFalar(msg, msg);
    }

    private void definirDivisaoConta(int pessoas) {
        numeroPessoasDivisao = Math.max(1, Math.min(50, pessoas));
        recalcularComanda();
        String msg = AssistentePagamentoPixIA.calcularDivisaoComanda(ultimoTotalCentavos, numeroPessoasDivisao).resumoAcessivel;
        atualizarPainelEFalar(msg, msg);
    }

    private void processarQrCodePixRecebido(String textoQr) {
        if (textoQr == null || textoQr.trim().isEmpty()) return;
        int valorRef = DialogosPagamentoPixHelper.obterValorEfetivoCentavos(ultimoTotalCentavos, numeroPessoasDivisao);
        AssistentePagamentoPixIA.ResultadoAuditoriaQr res = AssistentePagamentoPixIA.auditarQrCodeContraComanda(textoQr, valorRef, obterNomeEstabelecimentoSeguro(estabelecimentoSelecionado));
        if (res.podeAbrirBancoDireto && !res.payloadPixPronto.isEmpty()) ultimoPayloadPix = res.payloadPixPronto;
        atualizarPainelEFalar(res.mensagemAcessivel, res.mensagemAcessivel);
        boolean temChave = estabelecimentoSelecionado != null && estabelecimentoSelecionado.chavePix != null && !estabelecimentoSelecionado.chavePix.trim().isEmpty();
        exibirDialogoSeguro(DialogosPagamentoPixHelper.criarDialogoAuditoriaQr(this, res, temChave, criarCallbackPagamentoPix()));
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
        final int valorPagarCentavos = DialogosPagamentoPixHelper.obterValorEfetivoCentavos(ultimoTotalCentavos, numeroPessoasDivisao);
        final String valorFmt = formatarMoedaCentavos(valorPagarCentavos);
        if (ultimoPayloadPix == null || ultimoPayloadPix.trim().isEmpty()) {
            String avisoSemPix = "Comanda salva no histórico (" + valorFmt + "). Este estabelecimento ainda não possui chave Pix oficial cadastrada. Toque em Ler QR Code Pix, Conferir Pix Colado ou Informar Chave Pix Real.";
            atualizarPainelEFalar(avisoSemPix, avisoSemPix);
            return;
        }
        copiarPixParaAreaDeTransferencia();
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
        return AcessibilidadeTalkBackHelper.ehAfirmacao(texto);
    }

    private boolean ehNegacao(String texto) {
        return AcessibilidadeTalkBackHelper.ehNegacao(texto);
    }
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
        return AcessibilidadeTalkBackHelper.ehIntencaoDeBuscaOuFiltroBares(textoNorm);
    }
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

        Estabelecimento melhorEncontrado = CatalogoEstabelecimentosRepositorio.buscarPorNumeroOuSimilaridade(
                listaEst, catalogoEstabelecimentos, entrada
        );
        if (melhorEncontrado != null) {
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
            final String[] opcoesBanco = AcessibilidadeTalkBackHelper.obterOpcoesSimulacaoBanco();
            exibirDialogoSeguro(new AlertDialog.Builder(this)
                    .setTitle("Escolha o banco para Pix")
                    .setItems(opcoesBanco, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            String[] alvos = new String[]{"nubank com 10%", "banco inter sem 10%", "caixa", "itau", "bradesco", "banco do brasil", "picpay", "com 10%", "sem 10%", "depois"};
                            tratarEscolhaBancoPorVozLuna(which >= 0 && which < alvos.length ? alvos[which] : "depois");
                        }
                    }));
        } else if (requestCode == REQ_VOZ_BUSCA_LOCAL) {
            final String[] frasesBusca = AcessibilidadeTalkBackHelper.obterFrasesSimulacaoBusca();
            exibirDialogoSeguro(new AlertDialog.Builder(this)
                    .setTitle("Escolha a busca por voz")
                    .setItems(frasesBusca, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            etBuscaQualquerBar.setText(frasesBusca[which]);
                            localizarQualquerBarComCardapio(frasesBusca[which]);
                        }
                    }));
        } else if (requestCode == REQ_VOZ_PEDIDO_CARDAPIO) {
            final String[] frasesPedido = AcessibilidadeTalkBackHelper.obterFrasesSimulacaoPedido();
            exibirDialogoSeguro(new AlertDialog.Builder(this)
                    .setTitle("Escolha o pedido falado")
                    .setItems(frasesPedido, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            executarPedidoConversacionalLuna(frasesPedido[which]);
                        }
                    }));
        } else {
            final String[] frasesUniversal = AcessibilidadeTalkBackHelper.obterFrasesSimulacaoUniversal();
            exibirDialogoSeguro(new AlertDialog.Builder(this)
                    .setTitle("Escolha um comando rápido")
                    .setItems(frasesUniversal, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            executarComandoVozUniversal(frasesUniversal[which]);
                        }
                    }));
        }
    }
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        retornandoDeReconhecimentoVoz = true;
        cancelarReaberturaAutomaticaMicrofone();

        if (requestCode == REQ_LER_QR_CODE_PIX) {
            if (resultCode == RESULT_OK && data != null) {
                processarQrCodePixRecebido(data.getStringExtra(LeitorQrPixActivity.EXTRA_QR_TEXTO));
            }
            return;
        }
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

            case LER_QR_CODE_PIX:
                abrirLeitorQrCodePix();
                break;

            case CONFERIR_PIX_COLADO:
                conferirPixDaAreaDeTransferencia();
                break;

            case INFORMAR_CHAVE_PIX:
                abrirDialogoInformarChavePix();
                break;

            case DIVIDIR_CONTA:
                definirDivisaoConta(resultado.quantidade);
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

            case VOLTAR_TELA_INICIAL:
                voltarParaTelaInicial();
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
        return CatalogoEstabelecimentosRepositorio.encontrarItensNaFrase(fraseNormalizada, est);
    }
    // --- 3 CASOS DE DEMONSTRAÇÃO ACADÊMICA (TEC.MD) ---

    private Estabelecimento buscarRealPorIdOuPrimeiro(String idDesejado) {
        if (catalogoEstabelecimentos.isEmpty()) return null;
        for (int i = 0; i < catalogoEstabelecimentos.size(); i++) {
            Estabelecimento e = catalogoEstabelecimentos.get(i);
            if (idDesejado.equals(e.id)) return e;
        }
        return catalogoEstabelecimentos.get(0);
    }

    private void executarCaso1() {
        if (catalogoEstabelecimentos.isEmpty()) return;
        regiaoFiltroAtual = "Nordeste";
        ufFiltroAtual = "PE";
        cidadeFiltroAtual = "Recife";
        filtroAcusticoAtual = ModoFiltroAcustico.COM_CONFORTO;
        atualizarRotulosFiltros();
        Estabelecimento leite = buscarRealPorIdOuPrimeiro("real_rec_restaurante_leite");
        if (leite == null) return;
        selecionarEstabelecimento(leite, false, false);
        String msg = "[Caso 1 · Busca de Local Confortável Verificado]\n\n" +
                "Voz Reconhecida: 'Quero um restaurante tranquilo no Centro do Recife para conversar.'\n\n" +
                "Recuperação em Grafo (GraphRAG):\n" +
                "• Região: Nordeste | Estado: Pernambuco (PE) | Cidade: Recife\n" +
                "• Estabelecimento Real Selecionado: " + leite.nome + " (" + leite.bairro + ")\n" +
                "• Ambiente: " + leite.nivelRuido + " (" + leite.tipoSom + ")\n" +
                "• Cardápio real verificado aberto e rota pronta no Google Maps.";
        atualizarPainelEFalar(msg, "Local real encontrado em Recife: " + leite.nome + ", ambiente silencioso com cardápio verificado aberto.");
    }

    private void executarCaso2() {
        if (catalogoEstabelecimentos.isEmpty()) return;
        regiaoFiltroAtual = "Nordeste";
        ufFiltroAtual = "PE";
        cidadeFiltroAtual = "Recife";
        filtroAcusticoAtual = ModoFiltroAcustico.TODOS;
        atualizarRotulosFiltros();
        Estabelecimento parraxaxa = buscarRealPorIdOuPrimeiro("real_rec_parraxaxa");
        if (parraxaxa == null) return;
        estabelecimentoSelecionado = parraxaxa;
        quantidadesComanda.clear();
        if (parraxaxa.cardapio.size() >= 2) {
            quantidadesComanda.put(parraxaxa.cardapio.get(0).id, 1);
            quantidadesComanda.put(parraxaxa.cardapio.get(1).id, 1);
        }
        renderizarListaEstabelecimentos();
        renderizarCardapioEstabelecimento();
        recalcularComanda();

        String totalFmt = formatarMoedaCentavos(ultimoTotalCentavos);
        String msg = "[Caso 2 · Pedido e Comanda Exata em Local Real]\n\n" +
                "Estabelecimento Real: " + parraxaxa.nome + " (" + parraxaxa.bairro + ")\n" +
                "• Total da Comanda: " + totalFmt + " (soma exata em centavos, sem erro de arredondamento)\n" +
                "• Confira os itens reais selecionados na Seção 3 abaixo.";
        atualizarPainelEFalar(msg, "Pedido confirmado no " + parraxaxa.nome + ". Total da comanda: " + totalFmt + ".");
    }

    private void executarCaso3() {
        if (catalogoEstabelecimentos.isEmpty()) return;
        regiaoFiltroAtual = "Nordeste";
        ufFiltroAtual = "PE";
        cidadeFiltroAtual = "Recife";
        filtroAcusticoAtual = ModoFiltroAcustico.COM_SOM_ANIMADO;
        atualizarRotulosFiltros();
        Estabelecimento central = buscarRealPorIdOuPrimeiro("real_rec_bar_central");
        if (central == null) return;
        estabelecimentoSelecionado = central;
        quantidadesComanda.clear();
        if (!central.cardapio.isEmpty()) {
            quantidadesComanda.put(central.cardapio.get(0).id, 1);
        }
        renderizarListaEstabelecimentos();
        renderizarCardapioEstabelecimento();
        recalcularComanda();

        String totalFmt = formatarMoedaCentavos(ultimoTotalCentavos);
        String msg = "[Caso 3 · Teste com Ruído de Bar em Local Real]\n\n" +
                "Estabelecimento Real: " + central.nome + " (" + central.bairro + ")\n" +
                "• Em ambiente animado com ruído de salão, apenas o item confirmado foi somado (" + totalFmt + ").\n" +
                "• Você pode ajustar os demais itens diretamente no cardápio acima.";
        atualizarPainelEFalar(msg, "Atenção: ambiente com ruído no " + central.nome + ". Item confirmado no valor de " + totalFmt + ".");
    }
    // --- UTILITÁRIOS DETERMINÍSTICOS (DELEGADOS A ComandaPixUtilitarios) ---

    public static double calcularDistanciaHaversine(double lat1, double lon1, double lat2, double lon2) {
        return ComandaPixUtilitarios.calcularDistanciaHaversine(lat1, lon1, lat2, lon2);
    }

    public static String sanitizarTxidPix(String txid) {
        return ComandaPixUtilitarios.sanitizarTxidPix(txid);
    }

    public static String gerarPayloadPix(String chavePix, String nomeRecebedor, String cidade, double valor, String txid) {
        return ComandaPixUtilitarios.gerarPayloadPix(chavePix, nomeRecebedor, cidade, valor, txid);
    }

    public static String formatarMoedaCentavos(int centavos) {
        return ComandaPixUtilitarios.formatarMoedaCentavos(centavos);
    }

    public static String formatarPrecoParaFala(int centavos) {
        return ComandaPixUtilitarios.formatarPrecoParaFala(centavos);
    }

    public static String normalizarTexto(String s) {
        return ComandaPixUtilitarios.normalizarTexto(s);
    }

    private static String capitalizarFrase(String s) {
        return ComandaPixUtilitarios.capitalizarFrase(s);
    }

    private static String limparTextoAcessivel(String texto) {
        return ComandaPixUtilitarios.limparTextoAcessivel(texto);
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
        NavegacaoAcessivelHelper.rolarSuavementeParaView(scrollPrincipal, alvo, dpParaPx(8), focarNoAlvo);
    }

    private void voltarParaTelaInicial() {
        sessaoConversacionalLunaAtiva = false;
        fecharDialogoComSeguranca(dialogoModalAtivo);
        View alvoTopo = findViewById(R.id.tvTitulo);
        NavegacaoAcessivelHelper.voltarParaTopoTelaInicial(this, scrollPrincipal, alvoTopo != null ? alvoTopo : btnNavLocais);
        String msg = AcessibilidadeTalkBackHelper.formatarMensagemVoltaTelaInicial(obterNomeEstabelecimentoSeguro(estabelecimentoSelecionado));
        atualizarPainelEFalar(msg, msg);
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
        return AcessibilidadeTalkBackHelper.formatarResumoBarraInferior(totalItens, totalCentavos, tetoCentavos);
    }

    static String obterCorHexConfortoAcustico(int decibeis) {
        return AcessibilidadeTalkBackHelper.obterCorHexConfortoAcustico(decibeis);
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
        return AcessibilidadeTalkBackHelper.formatarCabecalhoCategoriaCardapio(categoria, qtdItens);
    }

    static boolean usaSubcabecalhosAcessiveisNoCardapio() {
        return true;
    }

    static String formatarCartaoChegadaGpsSenha(int totalItens, String senhaCurta, boolean preparoLiberadoGps, String nomeLocal) {
        return AcessibilidadeTalkBackHelper.formatarCartaoChegadaGpsSenha(totalItens, senhaCurta, preparoLiberadoGps, nomeLocal);
    }

    static String formatarSeloConfortoEstabelecimento(int decibeis, String nivelRuido) {
        return AcessibilidadeTalkBackHelper.formatarSeloConfortoEstabelecimento(decibeis, nivelRuido);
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
