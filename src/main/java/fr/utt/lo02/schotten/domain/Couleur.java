package fr.utt.lo02.schotten.domain;

/**
 * Couleurs des cartes Clan.
 *
 * <p>Le livret prévoit six couleurs et en cite quatre dans ses exemples : rouge,
 * bleu, vert et mauve. Jaune et orange complètent le paquet de 54 cartes.
 * Pour comparer deux couleurs, le moteur utilise leur valeur dans cette énumération.
 */
public enum Couleur {
    ROUGE,
    BLEU,
    VERT,
    JAUNE,
    MAUVE,
    ORANGE;

    /**
     * @return le nom affichable, avec une majuscule initiale
     */
    public String libelle() {
        String nom = name().toLowerCase();
        return Character.toUpperCase(nom.charAt(0)) + nom.substring(1);
    }
}
