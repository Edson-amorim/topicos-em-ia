package br.ufrpe.comandafalada;

import java.util.ArrayList;
import java.util.List;

/**
 * Suíte TDD para o pop-up de aviso de origem dos cardápios (Google Maps).
 * Valida:
 * 1. Título e mensagem claros e acessíveis para TalkBack informando que o Comanda Falada
 *    só tem acesso a cardápios de estabelecimentos do Google Maps;
 * 2. Regra de exibição na abertura do app (exibe uma vez por sessão, sem bloquear intents vindas do Maps);
 * 3. Proteção de foco do TalkBack no onResume enquanto o pop-up estiver aberto.
 */
public class PopupAvisoGoogleMapsTddTest {

    private static int totalTestes = 0;
    private static int sucessos = 0;
    private static final List<String> falhas = new ArrayList<String>();

    public static void main(String[] args) {
        System.out.println("================================================================================");
        System.out.println(">>> INICIANDO SUÍTE TDD: POP-UP DE AVISO DE CARDÁPIOS DO GOOGLE MAPS");
        System.out.println("================================================================================");

        testarConteudoAcessivelDoPopup();
        testarRegrasDeExibicaoDoPopup();
        testarProtecaoDeFocoTalkBackNoOnResume();

        System.out.println("\n================================================================================");
        System.out.printf(">>> RELATÓRIO TDD POP-UP: %d/%d TESTES APROVADOS (%d FALHAS)\n",
                sucessos, totalTestes, falhas.size());
        System.out.println("================================================================================");

        if (!falhas.isEmpty()) {
            System.err.println("\n[RED - FALHAS DETECTADAS NO TDD DO POP-UP]:");
            for (int i = 0; i < falhas.size(); i++) {
                System.err.println("  " + (i + 1) + ". " + falhas.get(i));
            }
            System.exit(1);
        } else {
            System.out.println("\n>>> [GREEN] TODOS OS TESTES TDD DO POP-UP APROVADOS!");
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

    private static void testarConteudoAcessivelDoPopup() {
        System.out.println("\n--- [TDD Popup 1] Conteúdo Claro e Acessível do Pop-up ---");
        String titulo = MainActivity.obterTituloPopupAvisoGoogleMaps();
        String mensagem = MainActivity.obterMensagemPopupAvisoGoogleMaps();
        String msgNorm = MainActivity.normalizarTexto(mensagem);

        checar(titulo != null && !titulo.trim().isEmpty(),
                "Título do pop-up está preenchido: \"" + titulo + "\"",
                "Título do pop-up está vazio!");

        checar(titulo != null && !titulo.isEmpty() && Character.isLetter(titulo.charAt(0)),
                "Título do pop-up começa com texto limpo (sem emoji que atrapalhe o TalkBack)",
                "Título do pop-up está vazio ou começa com símbolo/emoji: \"" + titulo + "\"");

        checar(msgNorm.contains("comanda falada"),
                "Mensagem menciona explicitamente 'Comanda Falada'",
                "Mensagem não menciona 'Comanda Falada': \"" + mensagem + "\"");

        checar(msgNorm.contains("so tem acesso") || msgNorm.contains("somente tem acesso") || msgNorm.contains("apenas"),
                "Mensagem informa claramente a limitação de acesso ('só tem acesso')",
                "Mensagem não informa que o app só tem acesso a esses cardápios: \"" + mensagem + "\"");

        checar(msgNorm.contains("cardapio"),
                "Mensagem menciona cardápios",
                "Mensagem não menciona cardápios: \"" + mensagem + "\"");

        checar(msgNorm.contains("google maps"),
                "Mensagem informa claramente que os estabelecimentos são do Google Maps",
                "Mensagem não menciona 'Google Maps': \"" + mensagem + "\"");
    }

    private static void testarRegrasDeExibicaoDoPopup() {
        System.out.println("\n--- [TDD Popup 2] Regras de Exibição do Pop-up ---");

        checar(MainActivity.deveExibirPopupAvisoGoogleMaps(false, false),
                "Pop-up DEVE ser exibido ao abrir o app pela primeira vez na sessão",
                "Pop-up não foi exibido na abertura normal do app!");

        checar(!MainActivity.deveExibirPopupAvisoGoogleMaps(true, false),
                "Pop-up NÃO se repete após já ter sido exibido na sessão",
                "Pop-up seria exibido repetidamente na mesma sessão!");

        checar(!MainActivity.deveExibirPopupAvisoGoogleMaps(false, true),
                "Pop-up NÃO interrompe o fluxo quando o app foi aberto via compartilhamento do Google Maps",
                "Pop-up interromperia o fluxo vindo diretamente do Google Maps!");
    }

    private static void testarProtecaoDeFocoTalkBackNoOnResume() {
        System.out.println("\n--- [TDD Popup 3] Proteção de Foco TalkBack no onResume ---");

        checar(!MainActivity.deveFocarPainelNoOnResume(true),
                "Enquanto o pop-up estiver aberto, onResume NÃO rouba o foco do TalkBack",
                "Bug de acessibilidade: onResume roubaria o foco do TalkBack enquanto o pop-up está aberto!");

        checar(MainActivity.deveFocarPainelNoOnResume(false),
                "Quando o pop-up não está aberto, onResume foca normalmente o painel principal",
                "onResume deixou de focar o painel principal quando não há pop-up aberto!");
    }
}
