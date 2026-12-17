package fr.utt.lo02.schotten.domain;

// Compte rendu d'une action soumise au moteur.
public record ResultatAction(boolean legale, boolean appliquee, MotifRefus motif, String message) {

    public static ResultatAction succes(String message) {
        return new ResultatAction(true, true, null, message);
    }

    public static ResultatAction refusLegal(MotifRefus motif, String message) {
        return new ResultatAction(true, false, motif, message);
    }

    public static ResultatAction interdite(ResultatValidation validation) {
        return new ResultatAction(false, false, validation.motif(), validation.message());
    }

    public static ResultatAction interdite(MotifRefus motif, String message) {
        return new ResultatAction(false, false, motif, message);
    }
}
