package br.ufrpe.comandafalada;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/**
 * Helper modular para os diálogos acessíveis de Assistência de Pagamento Pix e Auditoria de QR Code (v10.7).
 * Mantém a MainActivity enxuta e 100% compatível com TalkBack (zero emojis em títulos/rótulos).
 */
public final class DialogosPagamentoPixHelper {

    private DialogosPagamentoPixHelper() {
    }

    public interface CallbackPagamento {
        void onChavePixInformada(String chaveNormalizada, String tipo, boolean salvarNoBar);
        void onDivisaoContaDefinida(int numeroPessoas);
        void onConfirmarPagarComPayload(String payloadPronto, int valorCentavos);
        void onSalvarChavePixExtraidaDoQr(String chavePix, String nomeRecebedor);
        void onAnunciarPainel(String mensagem);
        void onAbrirLeitorQrCode();
        void onConferirPixColado();
        void onAbrirInformarChave();
        void onAbrirDividirConta();
    }

    /**
     * Vincula os 4 botões acessíveis da assistência de pagamento Pix/QR Code na MainActivity.
     */
    public static void vincularBotoesAssistenciaPagamento(Activity activity, final CallbackPagamento callback) {
        if (activity == null || callback == null) return;
        Button btnQr = activity.findViewById(R.id.btnLerQrCodePix);
        if (btnQr != null) {
            btnQr.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { callback.onAbrirLeitorQrCode(); }
            });
        }
        Button btnColar = activity.findViewById(R.id.btnConferirPixColado);
        if (btnColar != null) {
            btnColar.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { callback.onConferirPixColado(); }
            });
        }
        Button btnChave = activity.findViewById(R.id.btnInformarChavePix);
        if (btnChave != null) {
            btnChave.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { callback.onAbrirInformarChave(); }
            });
        }
        Button btnDividir = activity.findViewById(R.id.btnDividirConta);
        if (btnDividir != null) {
            btnDividir.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { callback.onAbrirDividirConta(); }
            });
        }
    }

    /**
     * Calcula o valor efetivo a pagar (total ou cota individual quando a conta está dividida).
     */
    public static int obterValorEfetivoCentavos(int totalCentavos, int pessoasDivisao) {
        if (totalCentavos <= 0) return 0;
        if (pessoasDivisao <= 1) return totalCentavos;
        return AssistentePagamentoPixIA.calcularDivisaoComanda(totalCentavos, pessoasDivisao).valorPorPessoaCentavos;
    }

    /**
     * Formata o rótulo acessível do botão principal de pagamento no banco.
     */
    public static String formatarRotuloBotaoPagar(int totalCentavos, int pessoasDivisao) {
        int valorEfetivo = obterValorEfetivoCentavos(totalCentavos, pessoasDivisao);
        String valorFmt = ComandaPixUtilitarios.formatarMoedaCentavos(valorEfetivo);
        if (pessoasDivisao > 1) {
            return "Pagar Sua Parte (" + valorFmt + " de " + pessoasDivisao + "x) no App do Banco";
        }
        return "Pagar " + valorFmt + " no App do Banco";
    }

    public interface CallbackBancoSelecionado {
        void onBancoSelecionado(MainActivity.BancoAppInfo banco);
    }

    /**
     * Renderiza os botões acessíveis dos aplicativos de bancos instalados no celular.
     */
    public static void renderizarBancosInstalados(
            Context ctx,
            LinearLayout container,
            List<MainActivity.BancoAppInfo> bancos,
            final CallbackBancoSelecionado callback
    ) {
        if (ctx == null || container == null) return;
        container.removeAllViews();

        if (bancos == null || bancos.isEmpty()) {
            TextView tvInfo = new TextView(ctx);
            tvInfo.setText("Ao tocar no botão verde acima, o código Pix Copia e Cola será copiado automaticamente e o seletor de aplicativos de bancos do seu celular será aberto.");
            tvInfo.setTextColor(Color.parseColor("#CBD5E1"));
            tvInfo.setTextSize(13f);
            container.addView(tvInfo);
            return;
        }

        TextView tvSub = new TextView(ctx);
        tvSub.setText("Bancos detectados no seu celular (toque para copiar Pix e abrir direto):");
        tvSub.setTextColor(Color.parseColor("#86EFAC"));
        tvSub.setTextSize(14f);
        tvSub.setPadding(0, 4, 0, 8);
        container.addView(tvSub);

        float dens = ctx.getResources().getDisplayMetrics().density;
        for (int i = 0; i < bancos.size(); i++) {
            final MainActivity.BancoAppInfo banco = bancos.get(i);
            Button btnBanco = new Button(ctx);
            btnBanco.setAllCaps(false);
            btnBanco.setText("Pagar com " + banco.nomeBanco + " (Copiar Pix e Abrir)");
            btnBanco.setTextSize(14f);
            btnBanco.setTextColor(Color.WHITE);
            btnBanco.setPadding(24, 18, 24, 18);
            btnBanco.setMinHeight(Math.round(52 * dens));

            GradientDrawable forma = new GradientDrawable();
            forma.setShape(GradientDrawable.RECTANGLE);
            forma.setColor(Color.parseColor("#166534"));
            forma.setCornerRadius(Math.round(12f * dens));
            forma.setStroke(Math.round(1.5f * dens), Color.parseColor("#4ADE80"));
            btnBanco.setBackground(new RippleDrawable(ColorStateList.valueOf(Color.parseColor("#40FFFFFF")), forma, null));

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
                    if (callback != null) callback.onBancoSelecionado(banco);
                }
            });
            container.addView(btnBanco);
        }
    }

    /**
     * Lê o texto atual da área de transferência do Android de forma segura.
     */
    public static String lerTextoAreaDeTransferencia(Context ctx) {
        if (ctx == null) return "";
        try {
            ClipboardManager cb = (ClipboardManager) ctx.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cb == null || !cb.hasPrimaryClip()) return "";
            ClipData clip = cb.getPrimaryClip();
            if (clip == null || clip.getItemCount() == 0) return "";
            CharSequence texto = clip.getItemAt(0).coerceToText(ctx);
            return texto != null ? texto.toString().trim() : "";
        } catch (Exception e) {
            return "";
        }
    }

    /**
     * Constrói o diálogo acessível para informar ou colar a chave Pix real do estabelecimento.
     */
    public static AlertDialog.Builder criarDialogoInformarChavePix(
            Context ctx,
            String nomeEstabelecimento,
            String chaveAtual,
            final CallbackPagamento callback
    ) {
        LinearLayout layout = new LinearLayout(ctx);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(40, 24, 40, 12);

        TextView tvInstrucao = new TextView(ctx);
        tvInstrucao.setText(
                "Informe a chave Pix oficial fornecida por " + nomeEstabelecimento +
                " (CNPJ, CPF, telefone com DDD, e-mail, chave aleatória ou código Pix Copia e Cola)."
        );
        tvInstrucao.setTextSize(15f);
        layout.addView(tvInstrucao);

        final EditText etChave = new EditText(ctx);
        etChave.setHint("Ex: 12.345.678/0001-99 ou (81) 99999-8888");
        etChave.setContentDescription("Campo para digitar ou colar a chave Pix oficial do estabelecimento");
        etChave.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        etChave.setSingleLine(true);
        if (chaveAtual != null && !chaveAtual.trim().isEmpty()) {
            etChave.setText(chaveAtual.trim());
        }
        layout.addView(etChave);

        return new AlertDialog.Builder(ctx)
                .setTitle("Informar Chave Pix Real")
                .setView(layout)
                .setPositiveButton("Salvar e Gerar Pix", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        processarEntradaChave(etChave.getText() != null ? etChave.getText().toString() : "", true, callback);
                    }
                })
                .setNeutralButton("Usar Só Hoje", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        processarEntradaChave(etChave.getText() != null ? etChave.getText().toString() : "", false, callback);
                    }
                })
                .setNegativeButton("Cancelar", null);
    }

    private static void processarEntradaChave(String entrada, boolean salvarNoBar, CallbackPagamento callback) {
        if (callback == null) return;
        AssistentePagamentoPixIA.ChavePixValidada res = AssistentePagamentoPixIA.normalizarEValidarChavePix(entrada);
        if (!res.valida) {
            callback.onAnunciarPainel(res.mensagemErro);
            return;
        }
        callback.onChavePixInformada(res.chaveNormalizada, res.tipo, salvarNoBar);
    }

    /**
     * Constrói o diálogo acessível para escolher a divisão exata da conta por número de pessoas.
     */
    public static AlertDialog.Builder criarDialogoDividirConta(
            Context ctx,
            int totalCentavos,
            int pessoasAtual,
            final CallbackPagamento callback
    ) {
        final int[] opcoesPessoas = new int[]{1, 2, 3, 4, 5, 6, 8, 10};
        final String[] rotulos = new String[opcoesPessoas.length];
        for (int i = 0; i < opcoesPessoas.length; i++) {
            int p = opcoesPessoas[i];
            AssistentePagamentoPixIA.ResultadoDivisao div = AssistentePagamentoPixIA.calcularDivisaoComanda(totalCentavos, p);
            String cotaFmt = ComandaPixUtilitarios.formatarMoedaCentavos(div.valorPorPessoaCentavos);
            String sufixoAtual = (p == pessoasAtual) ? " (Atual)" : "";
            if (p == 1) {
                rotulos[i] = "1 pessoa (conta individual): " + cotaFmt + sufixoAtual;
            } else {
                rotulos[i] = p + " pessoas: " + cotaFmt + " por pessoa" + sufixoAtual;
            }
        }

        return new AlertDialog.Builder(ctx)
                .setTitle("Dividir Conta por Pessoas")
                .setItems(rotulos, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        if (callback != null && which >= 0 && which < opcoesPessoas.length) {
                            callback.onDivisaoContaDefinida(opcoesPessoas[which]);
                        }
                    }
                })
                .setNegativeButton("Cancelar", null);
    }

    /**
     * Constrói o diálogo acessível com o resultado da auditoria da IA sobre um QR Code Pix ou Pix Copia e Cola.
     */
    public static AlertDialog.Builder criarDialogoAuditoriaQr(
            Context ctx,
            final AssistentePagamentoPixIA.ResultadoAuditoriaQr resultado,
            boolean barJaTemChavePix,
            final CallbackPagamento callback
    ) {
        if (resultado == null) {
            return new AlertDialog.Builder(ctx)
                    .setTitle("Conferência de QR Code Pix")
                    .setMessage("Não foi possível analisar o código informado.")
                    .setPositiveButton("Entendi", null);
        }

        final String chaveExtraida = resultado.dadosQr != null ? resultado.dadosQr.chavePix : "";
        final String nomeRecebedor = resultado.dadosQr != null ? resultado.dadosQr.nomeRecebedor : "";
        final int valorFinalCentavos = resultado.status == AssistentePagamentoPixIA.StatusAuditoriaQr.VALOR_PREENCHIDO_PELA_IA
                ? resultado.valorComandaCentavos
                : (resultado.dadosQr != null && resultado.dadosQr.valorCentavos > 0
                        ? resultado.dadosQr.valorCentavos
                        : resultado.valorComandaCentavos);

        if (resultado.status == AssistentePagamentoPixIA.StatusAuditoriaQr.DIVERGENCIA_VALOR) {
            return new AlertDialog.Builder(ctx)
                    .setTitle("Atenção: Divergência no Valor do QR Code")
                    .setMessage(resultado.mensagemAcessivel)
                    .setPositiveButton("Cancelar e Conferir com o Garçom", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            if (callback != null) {
                                callback.onAnunciarPainel("Pagamento pausado por divergência de valor. Confira o valor com o garçom.");
                            }
                        }
                    })
                    .setNeutralButton("Pagar Mesmo Assim", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            if (callback != null) {
                                callback.onConfirmarPagarComPayload(resultado.payloadPixPronto, valorFinalCentavos);
                            }
                        }
                    });
        }

        if (resultado.status == AssistentePagamentoPixIA.StatusAuditoriaQr.NAO_EH_PIX
                || resultado.status == AssistentePagamentoPixIA.StatusAuditoriaQr.QR_INVALIDO) {
            return new AlertDialog.Builder(ctx)
                    .setTitle("Código Inválido para Pagamento Pix")
                    .setMessage(resultado.mensagemAcessivel)
                    .setPositiveButton("Entendi", null);
        }

        String titulo;
        if (resultado.status == AssistentePagamentoPixIA.StatusAuditoriaQr.VALOR_CONFERE) {
            titulo = "QR Code Pix Conferido";
        } else if (resultado.status == AssistentePagamentoPixIA.StatusAuditoriaQr.VALOR_PREENCHIDO_PELA_IA) {
            titulo = "Valor da Comanda Preenchido no Pix";
        } else {
            titulo = "QR Code Pix Verificado";
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(ctx)
                .setTitle(titulo)
                .setMessage(resultado.mensagemAcessivel)
                .setPositiveButton("Copiar Pix e Abrir Banco", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        if (callback != null) {
                            callback.onConfirmarPagarComPayload(resultado.payloadPixPronto, valorFinalCentavos);
                        }
                    }
                })
                .setNegativeButton("Fechar", null);

        if (!barJaTemChavePix && !chaveExtraida.isEmpty()) {
            builder.setNeutralButton("Salvar Chave Pix deste Bar", new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    if (callback != null) {
                        callback.onSalvarChavePixExtraidaDoQr(chaveExtraida, nomeRecebedor);
                    }
                }
            });
        }

        return builder;
    }

    /**
     * Analisa o conteúdo da área de transferência:
     * - Se for código Pix Copia e Cola (BR Code EMV): audita contra a comanda e retorna o diálogo de auditoria;
     * - Se for uma chave Pix real (CNPJ, CPF, telefone, e-mail, UUID): aplica imediatamente via callback;
     * - Caso contrário: orienta o usuário de forma acessível via callback.
     */
    public static AlertDialog.Builder analisarAreaDeTransferenciaPix(
            Context ctx,
            int valorComandaCentavos,
            String nomeEstabelecimento,
            boolean barJaTemChavePix,
            CallbackPagamento callback
    ) {
        String colado = lerTextoAreaDeTransferencia(ctx);
        if (colado.isEmpty()) {
            if (callback != null) {
                callback.onAnunciarPainel("A área de transferência está vazia. Copie o código Pix Copia e Cola enviado pelo garçom ou toque em Ler QR Code Pix.");
            }
            return null;
        }
        if (AssistentePagamentoPixIA.pareceCodigoPixEmv(colado)) {
            AssistentePagamentoPixIA.ResultadoAuditoriaQr res = AssistentePagamentoPixIA.auditarQrCodeContraComanda(
                    colado, valorComandaCentavos, nomeEstabelecimento
            );
            if (callback != null) {
                callback.onAnunciarPainel(res.mensagemAcessivel);
            }
            return criarDialogoAuditoriaQr(ctx, res, barJaTemChavePix, callback);
        }
        AssistentePagamentoPixIA.ChavePixValidada chave = AssistentePagamentoPixIA.normalizarEValidarChavePix(colado);
        if (chave.valida) {
            if (callback != null) {
                callback.onChavePixInformada(chave.chaveNormalizada, chave.tipo, true);
            }
            return null;
        }
        if (callback != null) {
            callback.onAnunciarPainel("O texto copiado não é um código Pix EMV nem uma chave Pix válida. Copie o Pix do estabelecimento ou use o botão Ler QR Code Pix.");
        }
        return null;
    }
}
