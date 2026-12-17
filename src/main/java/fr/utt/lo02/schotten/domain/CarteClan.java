package fr.utt.lo02.schotten.domain;

import java.util.Objects;

// Carte Clan : une couleur et une force de 1 à 9.
public final class CarteClan extends Carte {

    private static final long serialVersionUID = 1L;

    private final Couleur couleur;
    private final int valeur;

    public CarteClan(Couleur couleur, int valeur) {
        super(identifiant(couleur, valeur));
        if (valeur < 1 || valeur > 9) {
            throw new IllegalArgumentException("Valeur de clan hors de 1..9 : " + valeur);
        }
        this.couleur = Objects.requireNonNull(couleur, "couleur");
        this.valeur = valeur;
    }

    public static String identifiant(Couleur couleur, int valeur) {
        return "CLAN-" + couleur.name() + "-" + valeur;
    }

    public Couleur getCouleur() {
        return couleur;
    }

    public int getValeur() {
        return valeur;
    }

    @Override
    public String libelle() {
        return couleur.libelle() + "-" + valeur;
    }
}
