package fr.utt.lo02.schotten.domain;

import java.util.ArrayList;
import java.util.List;

/** Carte tactique et, pour les ruses, mise en œuvre de leur effet. */
public final class CarteTactique extends Carte {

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

    /** Applique une ruse après validation de son action par les règles. */
    ResultatAction appliquerEffet(Partie partie, Action action) {
        Joueur joueur = partie.getJoueurCourant();
        joueur.retirerCarte(this);
        partie.defausser(this);
        joueur.incrementerTactiquesJouees();
        partie.marquerCarteJouee();
        return switch (type) {
            case CHASSEUR_DE_TETE -> chasseur(partie, joueur, action);
            case STRATEGE -> stratege(partie, joueur, action);
            case BANSHEE -> banshee(partie, joueur, action);
            case TRAITRE -> traitre(partie, joueur, action);
            default -> throw new IllegalStateException("Ruse inattendue : " + type);
        };
    }

    private ResultatAction chasseur(Partie partie, Joueur joueur, Action action) {
        List<String> piochees = new ArrayList<>();
        for (TypePioche type : action.getPioches()) {
            Carte carte = partie.pioche(type).piocher()
                    .orElseThrow(() -> new IllegalStateException("Pioche vide malgré la validation"));
            joueur.recevoirCarte(carte);
            piochees.add(carte.libelle());
        }
        partie.definirPhase(PhaseTour.DEFAUSSER_CHASSEUR);
        return ResultatAction.succes("Chasseur de tête : cartes piochées " + piochees
                + ". Reposez deux cartes sous leur pioche.");
    }

    private ResultatAction stratege(Partie partie, Joueur joueur, Action action) {
        Carte cible = partie.carteSurLeCote(joueur, action.getCarteCibleId());
        Borne source = partie.borneDe(cible, joueur);
        retirerDuCote(joueur, source, cible);
        if (action.isDefausserCible()) {
            partie.defausser(cible);
            partie.actualiserCompletion(source);
            return partie.cloturerPoseEtPiocher("Stratège : " + cible.libelle() + " est défaussée.");
        }
        Borne destination = partie.getBorne(action.getPositionBorne());
        deposer(partie, joueur, destination, cible);
        partie.actualiserCompletion(source);
        partie.actualiserCompletion(destination);
        return partie.cloturerPoseEtPiocher("Stratège : " + cible.libelle()
                + " passe sur la borne " + destination.getPosition() + ".");
    }

    private ResultatAction banshee(Partie partie, Joueur joueur, Action action) {
        Joueur adversaire = partie.getAdversaire(joueur);
        Carte cible = partie.carteSurLeCote(adversaire, action.getCarteCibleId());
        Borne source = partie.borneDe(cible, adversaire);
        retirerDuCote(adversaire, source, cible);
        partie.defausser(cible);
        partie.actualiserCompletion(source);
        return partie.cloturerPoseEtPiocher("Banshee : " + cible.libelle() + " est défaussée.");
    }

    private ResultatAction traitre(Partie partie, Joueur joueur, Action action) {
        Joueur adversaire = partie.getAdversaire(joueur);
        Carte cible = partie.carteSurLeCote(adversaire, action.getCarteCibleId());
        Borne source = partie.borneDe(cible, adversaire);
        retirerDuCote(adversaire, source, cible);
        Borne destination = partie.getBorne(action.getPositionBorne());
        destination.ajouterCarte(joueur, cible, partie.getRegles().capaciteBorne(destination));
        partie.actualiserCompletion(source);
        partie.actualiserCompletion(destination);
        return partie.cloturerPoseEtPiocher("Traître : " + cible.libelle()
                + " rejoint votre côté de la borne " + destination.getPosition() + ".");
    }

    private void retirerDuCote(Joueur proprietaire, Borne borne, Carte carte) {
        if (borne.getFormation(proprietaire).getCartes().contains(carte)) {
            borne.getFormation(proprietaire).retirerCarte(carte);
            return;
        }
        if (carte instanceof CarteTactique tactique && tactique.estModeCombat()) {
            borne.retirerMode(tactique.getType());
            return;
        }
        throw new IllegalStateException("Carte introuvable sur la borne " + borne.getPosition());
    }

    private void deposer(Partie partie, Joueur joueur, Borne borne, Carte carte) {
        if (carte instanceof CarteTactique tactique && tactique.estModeCombat()) {
            borne.poserMode(tactique, joueur);
            return;
        }
        borne.ajouterCarte(joueur, carte, partie.getRegles().capaciteBorne(borne));
    }
}
