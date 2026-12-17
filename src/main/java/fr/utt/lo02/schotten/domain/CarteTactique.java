package fr.utt.lo02.schotten.domain;

// Carte Tactique. L'effet est appliqué par le moteur selon TypeTactique, pas par une cascade de conditions dans Partie.
public final class CarteTactique extends Carte {

    private static final long serialVersionUID = 1L;

    private final TypeTactique type;
    private final int exemplaire;

    public CarteTactique(TypeTactique type, int exemplaire) {
        super(identifiant(type, exemplaire));
        if (exemplaire < 1 || exemplaire > type.getExemplaires()) {
            throw new IllegalArgumentException("Exemplaire invalide pour " + type);
        }
        this.type = type;
        this.exemplaire = exemplaire;
    }

    public static String identifiant(TypeTactique type, int exemplaire) {
        return type.name() + "-" + exemplaire;
    }

    public TypeTactique getType() {
        return type;
    }

    public CategorieTactique getCategorie() {
        return type.getCategorie();
    }

    public int getExemplaire() {
        return exemplaire;
    }

    public boolean estTroupeElite() {
        return type.getCategorie() == CategorieTactique.TROUPE_ELITE;
    }

    public boolean estModeCombat() {
        return type.getCategorie() == CategorieTactique.MODE_COMBAT;
    }

    public boolean estRuse() {
        return type.getCategorie() == CategorieTactique.RUSE;
    }

    @Override
    public String libelle() {
        if (type.getExemplaires() > 1) {
            return type.libelle() + " " + exemplaire;
        }
        return type.libelle();
    }
}
