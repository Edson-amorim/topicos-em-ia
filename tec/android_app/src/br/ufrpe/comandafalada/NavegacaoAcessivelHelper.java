package br.ufrpe.comandafalada;

import android.app.Activity;
import android.content.Context;
import android.view.View;
import android.view.ViewParent;
import android.view.accessibility.AccessibilityEvent;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.ScrollView;

/**
 * Helper modular para navegação acessível entre seções e retorno rápido à tela inicial
 * do Comanda Falada (TalkBack / WCAG 2.1 AAA).
 */
public final class NavegacaoAcessivelHelper {

    private NavegacaoAcessivelHelper() {
    }

    /**
     * Vincula todos os botões "Fechar" (barra inferior fixa + seções Cardápio, Comanda e Pagamento)
     * à ação única de retorno para a tela inicial.
     */
    public static void vincularBotoesFecharParaInicio(Activity activity, final Runnable acaoVoltarInicio) {
        if (activity == null || acaoVoltarInicio == null) return;
        int[] ids = new int[]{
                R.id.btnDockFechar,
                R.id.btnFecharCardapio,
                R.id.btnFecharComanda,
                R.id.btnFecharPagamento
        };
        View.OnClickListener listener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                acaoVoltarInicio.run();
            }
        };
        for (int i = 0; i < ids.length; i++) {
            Button btn = activity.findViewById(ids[i]);
            if (btn != null) {
                btn.setOnClickListener(listener);
            }
        }
    }

    /**
     * Rola suavemente até o topo absoluto da tela inicial, oculta o teclado virtual se aberto
     * e move o foco de acessibilidade do TalkBack para o cabeçalho principal.
     */
    public static void voltarParaTopoTelaInicial(Activity activity, final ScrollView scrollPrincipal, final View alvoTopo) {
        if (activity != null) {
            try {
                View focoAtual = activity.getCurrentFocus();
                if (focoAtual != null) {
                    InputMethodManager imm = (InputMethodManager) activity.getSystemService(Context.INPUT_METHOD_SERVICE);
                    if (imm != null) {
                        imm.hideSoftInputFromWindow(focoAtual.getWindowToken(), 0);
                    }
                    focoAtual.clearFocus();
                }
            } catch (Exception ignored) {
            }
        }
        if (scrollPrincipal != null) {
            scrollPrincipal.post(new Runnable() {
                @Override
                public void run() {
                    scrollPrincipal.smoothScrollTo(0, 0);
                    if (alvoTopo != null) {
                        alvoTopo.sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_FOCUSED);
                    }
                }
            });
        } else if (alvoTopo != null) {
            alvoTopo.sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_FOCUSED);
        }
    }

    /**
     * Rola suavemente até uma seção ou componente específico e opcionalmente move o foco do TalkBack.
     */
    public static void rolarSuavementeParaView(final ScrollView scrollPrincipal, final View alvo, final int margemTopoPx, final boolean focarNoAlvo) {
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
                scrollPrincipal.smoothScrollTo(0, Math.max(0, y - margemTopoPx));
                if (focarNoAlvo) {
                    alvo.sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_FOCUSED);
                }
            }
        });
    }
}
