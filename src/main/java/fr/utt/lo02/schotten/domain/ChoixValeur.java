package fr.utt.lo02.schotten.domain;

/**
 * Couleur et valeur choisies au moment de revendiquer, pour une troupe d'élite.
 *
 * @param carteId identifiant de la carte concernée
 * @param couleur couleur retenue
 * @param valeur  force retenue
 */
public record ChoixValeur(String carteId, Couleur couleur, int valeur) {

    public ChoixValeur {
        if (carteId == null || carteId.isBlank()) {
            throw new IllegalArgumentException("carteId");
        }
        if (couleur == null) {
            throw new IllegalArgumentException("couleur");
        }
        if (valeur < 1 || valeur > 9) {
            throw new IllegalArgumentException("valeur");
        }
    }
}
