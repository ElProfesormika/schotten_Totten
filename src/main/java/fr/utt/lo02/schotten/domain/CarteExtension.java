package fr.utt.lo02.schotten.domain;

// Carte conçue pour ce projet. Elle se joue depuis la main et ne se pose pas sur une borne.
public final class CarteExtension extends Carte {

    private static final long serialVersionUID = 1L;

    private final TypeExtension type;
    private final int exemplaire;

    public CarteExtension(TypeExtension type, int exemplaire) {
        super(identifiant(type, exemplaire));
        if (exemplaire != 1) {
            throw new IllegalArgumentException("Exemplaire invalide pour " + type);
        }
        this.type = type;
        this.exemplaire = exemplaire;
    }

    public static String identifiant(TypeExtension type, int exemplaire) {
        return type.name() + "-" + exemplaire;
    }

    public TypeExtension getType() {
        return type;
    }

    public int getExemplaire() {
        return exemplaire;
    }

    public boolean ouvreRevendication() {
        return type == TypeExtension.ELAN;
    }

    // Priorité pour l'ordinateur. Une valeur négative signifie que la carte ne vaut pas d'être jouée.
    public int interet(Partie partie, Joueur joueur) {
        return switch (type) {
            case ELAN -> formationComplete(partie, joueur) ? 200 : 0;
            case RECUPERATION -> clanEnDefausse(partie) ? 30 : -1;
            case TROUBLE -> partie.getPiocheClan().estVide() ? -1 : 6;
        };
    }

    public String appliquerEffet(Partie partie, Action action) {
        return switch (type) {
            case ELAN -> "Vous pouvez revendiquer.";
            case RECUPERATION -> recuperer(partie);
            case TROUBLE -> troubler(partie);
        };
    }

    @Override
    public String libelle() {
        return type.libelle() + " — " + type.effet();
    }

    private static String recuperer(Partie partie) {
        Carte carte = partie.retirerDernierClanDefausse();
        if (carte == null) {
            return "Aucune carte Clan en défausse.";
        }
        partie.getJoueurCourant().recevoirCarte(carte);
        return "Vous reprenez " + carte.libelle() + ".";
    }

    private static String troubler(Partie partie) {
        Carte carte = partie.defausserSommetClan();
        if (carte == null) {
            return "La pioche Clan est vide.";
        }
        return carte.libelle() + " est défaussée.";
    }

    private static boolean formationComplete(Partie partie, Joueur joueur) {
        for (Borne borne : partie.getBornes()) {
            if (!borne.estRevendiquee()
                    && borne.getFormation(joueur).taille() >= partie.getRegles().capaciteBorne(borne)) {
                return true;
            }
        }
        return false;
    }

    private static boolean clanEnDefausse(Partie partie) {
        for (Carte carte : partie.getDefausse()) {
            if (carte instanceof CarteClan) {
                return true;
            }
        }
        return false;
    }
}
