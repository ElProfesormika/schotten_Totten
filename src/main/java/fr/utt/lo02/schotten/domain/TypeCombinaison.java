package fr.utt.lo02.schotten.domain;

/**
 * Familles de combinaisons, de la plus faible à la plus forte.
 *
 * <p>Ordre du livret, de la plus forte à la plus faible : suite couleur,
 * brelan, couleur, suite, somme.
 */
public enum TypeCombinaison {
    SOMME(0),
    SUITE(1),
    COULEUR(2),
    BRELAN(3),
    SUITE_COULEUR(4);

    private final int rang;

    TypeCombinaison(int rang) {
        this.rang = rang;
    }

    public int getRang() {
        return rang;
    }

    public String libelle() {
        return switch (this) {
            case SOMME -> "Somme";
            case SUITE -> "Suite";
            case COULEUR -> "Couleur";
            case BRELAN -> "Brelan";
            case SUITE_COULEUR -> "Suite couleur";
        };
    }
}
