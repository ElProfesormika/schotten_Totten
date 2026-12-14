package fr.utt.lo02.schotten.domain;

/**
 * Indique comment les modes de combat changent l'évaluation d'une formation.
 *
 * @param colinMaillard vrai si seule la somme des valeurs compte
 * @param combatDeBoue  vrai si la borne exige quatre cartes
 */
public record ContexteEvaluation(boolean colinMaillard, boolean combatDeBoue) {

    public static ContexteEvaluation classique() {
        return new ContexteEvaluation(false, false);
    }
}
