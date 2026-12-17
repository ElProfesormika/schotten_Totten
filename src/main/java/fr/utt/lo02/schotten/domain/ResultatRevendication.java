package fr.utt.lo02.schotten.domain;

// Décision de l'arbitre. Un refus ne transfère pas la borne.
public record ResultatRevendication(boolean acceptee, MotifRefus motif, String raison) {

    public static ResultatRevendication gagnee(String raison) {
        return new ResultatRevendication(true, null, raison);
    }

    public static ResultatRevendication refusee(MotifRefus motif, String raison) {
        return new ResultatRevendication(false, motif, raison);
    }
}
