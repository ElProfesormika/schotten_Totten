package fr.utt.lo02.schotten.domain;

// Modificateurs de lecture d'une formation, posés par les modes de combat.
public record ContexteEvaluation(boolean colinMaillard, boolean combatDeBoue) {

    public static ContexteEvaluation classique() {
        return new ContexteEvaluation(false, false);
    }
}
