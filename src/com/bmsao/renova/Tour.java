package com.bmsao.renova;

/**
 * Logica pura do tour inicial: quando perguntar, navegacao entre
 * passos e progresso. Sem Android, para poder testar na JVM.
 */
public final class Tour {

    public static final int STEPS = 5;

    private Tour() {}

    /**
     * Pergunta se quer o tour so na primeira abertura de verdade:
     * nunca viu o tour e ainda nao tem nenhuma assinatura. Quem ja
     * usa o app (atualizou de versao) nao e interrompido; pode rever
     * o tour em Ajustes.
     */
    public static boolean shouldAsk(boolean tourSeen, boolean hasSubs) {
        return !tourSeen && !hasSubs;
    }

    /** Mantem o passo dentro do intervalo valido. */
    public static int clamp(int step) {
        if (step < 0) return 0;
        if (step > STEPS - 1) return STEPS - 1;
        return step;
    }

    public static int next(int step) {
        return clamp(step + 1);
    }

    public static int prev(int step) {
        return clamp(step - 1);
    }

    public static boolean isFirst(int step) {
        return clamp(step) == 0;
    }

    public static boolean isLast(int step) {
        return clamp(step) == STEPS - 1;
    }

    /** Progresso de 0 a 1 para a barra/pontos do tour. */
    public static float progress(int step) {
        return (clamp(step) + 1f) / STEPS;
    }

    /** Rotulo do botao principal de cada passo. */
    public static String primaryLabel(int step) {
        return isLast(step) ? I18n.t("Começar agora", "Get started")
                : I18n.t("Próximo", "Next");
    }
}
