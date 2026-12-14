package fr.utt.lo02.schotten.domain;

/**
 * Couleur et force utilisées pour évaluer une carte dans une formation.
 */
public record ValeurEffective(Couleur couleur, int valeur) {

    public ValeurEffective {
        if (couleur == null) {
            throw new IllegalArgumentException("couleur");
        }
        if (valeur < 1 || valeur > 9) {
            throw new IllegalArgumentException("valeur");
        }
    }
}
