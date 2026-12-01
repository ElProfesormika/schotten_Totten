package fr.utt.lo02.schotten.domain;

/**
 * Carte ramenée à une couleur et une force, après résolution des troupes d'élite.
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
