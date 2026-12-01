package fr.utt.lo02.schotten.domain;

/**
 * Couleurs des cartes Clan.
 *
 * <p>Le livret impose six couleurs. Les exemples citent rouge, bleu, vert et
 * mauve. Jaune et orange ne sont pas nommées dans l'annexe : ce sont les deux
 * couleurs complémentaires retenues pour constituer le paquet de 54 cartes.
 * Seule l'identité de couleur compte pour les combinaisons, pas le libellé.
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
