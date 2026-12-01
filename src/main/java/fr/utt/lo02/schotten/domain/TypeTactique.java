package fr.utt.lo02.schotten.domain;

/**
 * Les dix cartes Tactique de la variante (deux jokers et huit cartes uniques).
 */
public enum TypeTactique {
    JOKER(CategorieTactique.TROUPE_ELITE, 2),
    ESPION(CategorieTactique.TROUPE_ELITE, 1),
    PORTE_BOUCLIER(CategorieTactique.TROUPE_ELITE, 1),
    COLIN_MAILLARD(CategorieTactique.MODE_COMBAT, 1),
    COMBAT_DE_BOUE(CategorieTactique.MODE_COMBAT, 1),
    CHASSEUR_DE_TETE(CategorieTactique.RUSE, 1),
    STRATEGE(CategorieTactique.RUSE, 1),
    BANSHEE(CategorieTactique.RUSE, 1),
    TRAITRE(CategorieTactique.RUSE, 1);

    private final CategorieTactique categorie;
    private final int exemplaires;

    TypeTactique(CategorieTactique categorie, int exemplaires) {
        this.categorie = categorie;
        this.exemplaires = exemplaires;
    }

    public CategorieTactique getCategorie() {
        return categorie;
    }

    public int getExemplaires() {
        return exemplaires;
    }

    public String libelle() {
        return switch (this) {
            case JOKER -> "Joker";
            case ESPION -> "Espion";
            case PORTE_BOUCLIER -> "Porte-bouclier";
            case COLIN_MAILLARD -> "Colin-Maillard";
            case COMBAT_DE_BOUE -> "Combat de boue";
            case CHASSEUR_DE_TETE -> "Chasseur de tête";
            case STRATEGE -> "Stratège";
            case BANSHEE -> "Banshee";
            case TRAITRE -> "Traître";
        };
    }
}
