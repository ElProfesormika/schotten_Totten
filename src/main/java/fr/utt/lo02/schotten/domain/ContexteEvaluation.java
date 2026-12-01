package fr.utt.lo02.schotten.domain;

/**
 * Modificateurs de lecture d'une formation, posés par les modes de combat.
 *
 * @param colinMaillard vrai si seule la somme des valeurs compte
 * @param combatDeBoue  vrai si la borne exige quatre cartes
 */
public record ContexteEvaluation(boolean colinMaillard, boolean combatDeBoue) {

    public static ContexteEvaluation classique() {
        return new ContexteEvaluation(false, false);
    }
}
