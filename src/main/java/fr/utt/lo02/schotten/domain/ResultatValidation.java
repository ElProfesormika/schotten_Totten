package fr.utt.lo02.schotten.domain;

/**
 * Résultat de la validation d'une action, avant toute modification.
 */
public record ResultatValidation(boolean valide, MotifRefus motif, String message) {

    public static ResultatValidation ok() {
        return new ResultatValidation(true, null, "Action autorisée");
    }

    public static ResultatValidation refus(MotifRefus motif, String message) {
        return new ResultatValidation(false, motif, message);
    }
}
