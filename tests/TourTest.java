import com.bmsao.renova.Tour;

/** Testes da logica do tour inicial. */
public class TourTest {
    static int passed = 0, failed = 0;

    static void check(String name, boolean ok) {
        if (ok) passed++;
        else { failed++; System.out.println("FALHOU: " + name); }
    }

    public static void main(String[] args) {
        // pergunta so na primeira abertura de verdade
        check("pergunta na primeira vez", Tour.shouldAsk(false, false));
        check("nao pergunta de novo", !Tour.shouldAsk(true, false));
        check("nao interrompe quem ja usa", !Tour.shouldAsk(false, true));
        check("nao pergunta quem viu e usa", !Tour.shouldAsk(true, true));

        // navegacao com limites
        check("comeca no passo 0", Tour.isFirst(0));
        check("ultimo passo", Tour.isLast(Tour.STEPS - 1));
        check("proximo avanca", Tour.next(0) == 1);
        check("proximo no fim fica", Tour.next(Tour.STEPS - 1) == Tour.STEPS - 1);
        check("voltar retrocede", Tour.prev(2) == 1);
        check("voltar no inicio fica", Tour.prev(0) == 0);
        check("clamp abaixo", Tour.clamp(-5) == 0);
        check("clamp acima", Tour.clamp(99) == Tour.STEPS - 1);

        // progresso e rotulos
        check("tour tem seis passos", Tour.STEPS == 6);
        check("progresso inicial", Tour.progress(0) == 1f / 6f);
        check("progresso final", Tour.progress(Tour.STEPS - 1) == 1f);
        check("rotulo proximo", Tour.primaryLabel(0).equals("Próximo"));
        check("rotulo final comeca",
                Tour.primaryLabel(Tour.STEPS - 1).equals("Começar agora"));

        System.out.println(passed + " testes do tour passaram, "
                + failed + " falharam");
        if (failed > 0) System.exit(1);
    }
}
