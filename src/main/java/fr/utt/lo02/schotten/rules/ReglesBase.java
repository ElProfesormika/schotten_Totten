package fr.utt.lo02.schotten.rules;

import fr.utt.lo02.schotten.domain.Action;
import fr.utt.lo02.schotten.domain.Borne;
import fr.utt.lo02.schotten.domain.Carte;
import fr.utt.lo02.schotten.domain.CarteClan;
import fr.utt.lo02.schotten.domain.CarteExtension;
import fr.utt.lo02.schotten.domain.CarteTactique;
import fr.utt.lo02.schotten.domain.ConfigurationPartie;
import fr.utt.lo02.schotten.domain.EtatPartie;
import fr.utt.lo02.schotten.domain.Joueur;
import fr.utt.lo02.schotten.domain.MotifRefus;
import fr.utt.lo02.schotten.domain.Partie;
import fr.utt.lo02.schotten.domain.PhaseTour;
import fr.utt.lo02.schotten.domain.ResultatValidation;
import fr.utt.lo02.schotten.domain.TypeAction;
import fr.utt.lo02.schotten.domain.TypePioche;

// Règles classiques : pose d'une carte Clan, revendication après la pose, pioche d'une carte Clan, passage seulement lorsqu'aucune pose n'est possible.
public class ReglesBase implements ReglesPartie {

    private static final long serialVersionUID = 1L;

    @Override
    public ResultatValidation verifierAction(Partie partie, Joueur joueur, Action action) {
        ResultatValidation tour = verifierTour(partie, joueur);
        if (!tour.valide()) {
            return tour;
        }
        return switch (action.getType()) {
            case PLACER_CARTE -> verifierPose(partie, joueur, action);
            case REVENDIQUER_BORNE -> verifierDemandeRevendication(partie, joueur, action);
            case PASSER_TOUR -> verifierPassage(partie, joueur);
            case PIOCHER -> verifierPioche(partie, joueur, action);
            case JOUER_CARTE -> verifierJouerCarteClassique(partie, joueur, action);
            case REMPLACER_CARTE -> ResultatValidation.refus(MotifRefus.MAUVAISE_PHASE,
                    "Aucune carte n'est en attente d'être reposée.");
        };
    }

    @Override
    public int capaciteBorne(Borne borne) {
        if (borne.getCombatDeBoue() != null) {
            return ConfigurationPartie.CAPACITE_FORMATION_BOUE;
        }
        return ConfigurationPartie.CAPACITE_FORMATION_CLASSIQUE;
    }

    protected boolean tactiquesAutorisees() {
        return false;
    }

    protected ResultatValidation verifierTour(Partie partie, Joueur joueur) {
        if (partie.getEtat() == EtatPartie.TERMINEE || partie.getPhase() == PhaseTour.TERMINEE) {
            return ResultatValidation.refus(MotifRefus.PARTIE_TERMINEE, "La partie est terminée.");
        }
        if (partie.getEtat() != EtatPartie.EN_COURS) {
            return ResultatValidation.refus(MotifRefus.MAUVAISE_PHASE, "La partie n'est pas démarrée.");
        }
        if (joueur != partie.getJoueurCourant()) {
            return ResultatValidation.refus(MotifRefus.MAUVAIS_JOUEUR, "Ce n'est pas le tour de " + joueur.getNom() + ".");
        }
        return ResultatValidation.ok();
    }

    protected ResultatValidation verifierPose(Partie partie, Joueur joueur, Action action) {
        if (partie.getPhase() != PhaseTour.JOUER) {
            return ResultatValidation.refus(MotifRefus.MAUVAISE_PHASE, "Une carte se pose au début du tour.");
        }
        Carte carte = action.getCarte();
        if (carte == null || !joueur.possedeCarte(carte)) {
            return ResultatValidation.refus(MotifRefus.CARTE_ABSENTE, "Cette carte n'est pas dans la main.");
        }
        if (carte instanceof CarteExtension) {
            return ResultatValidation.refus(MotifRefus.CARTE_INTERDITE,
                    "Une carte d'extension se joue, elle ne se pose pas sur une borne.");
        }
        if (carte instanceof CarteTactique) {
            if (!tactiquesAutorisees()) {
                return ResultatValidation.refus(MotifRefus.CARTE_INTERDITE,
                        "Les cartes tactiques ne sont pas activées.");
            }
            return verifierPoseTactique(partie, joueur, (CarteTactique) carte, action.getPositionBorne());
        }
        if (!(carte instanceof CarteClan)) {
            return ResultatValidation.refus(MotifRefus.CARTE_INTERDITE, "Cette carte ne peut pas être posée.");
        }
        return verifierPoseSurFormation(partie, joueur, action.getPositionBorne());
    }

    protected ResultatValidation verifierPoseTactique(Partie partie, Joueur joueur, CarteTactique carte, int position) {
        ResultatValidation limite = verifierLimiteTactique(partie, joueur, carte);
        if (!limite.valide()) {
            return limite;
        }
        Borne borne = borneOuNull(partie, position);
        if (borne == null) {
            return ResultatValidation.refus(MotifRefus.BORNE_INEXISTANTE, "Borne inexistante.");
        }
        if (borne.estRevendiquee()) {
            return ResultatValidation.refus(MotifRefus.BORNE_REVENDIQUEE,
                    "La borne " + position + " est déjà revendiquée.");
        }
        if (carte.estTroupeElite()) {
            if (carte.getType() == fr.utt.lo02.schotten.domain.TypeTactique.JOKER && partie.coteContientJoker(joueur)) {
                return ResultatValidation.refus(MotifRefus.JOKER_DEJA_POSE,
                        "Un seul Joker est autorisé de votre côté de la frontière.");
            }
            return verifierPlaceLibre(partie, joueur, borne);
        }
        if (carte.estModeCombat()) {
            if (carte.getType() == fr.utt.lo02.schotten.domain.TypeTactique.COLIN_MAILLARD && borne.getColinMaillard() != null) {
                return ResultatValidation.refus(MotifRefus.DESTINATION_ILLEGALE,
                        "Colin-Maillard est déjà posé sur cette borne.");
            }
            if (carte.getType() == fr.utt.lo02.schotten.domain.TypeTactique.COMBAT_DE_BOUE && borne.getCombatDeBoue() != null) {
                return ResultatValidation.refus(MotifRefus.DESTINATION_ILLEGALE,
                        "Le Combat de boue est déjà posé sur cette borne.");
            }
            return ResultatValidation.ok();
        }
        return ResultatValidation.refus(MotifRefus.CARTE_INTERDITE,
                "Une ruse ne se pose pas sur une borne.");
    }

    protected ResultatValidation verifierPoseSurFormation(Partie partie, Joueur joueur, Integer position) {
        if (position == null) {
            return ResultatValidation.refus(MotifRefus.BORNE_INEXISTANTE, "Indiquez une borne.");
        }
        Borne borne = borneOuNull(partie, position);
        if (borne == null) {
            return ResultatValidation.refus(MotifRefus.BORNE_INEXISTANTE, "Borne inexistante.");
        }
        if (borne.estRevendiquee()) {
            return ResultatValidation.refus(MotifRefus.BORNE_REVENDIQUEE,
                    "La borne " + position + " est déjà revendiquée.");
        }
        return verifierPlaceLibre(partie, joueur, borne);
    }

    protected ResultatValidation verifierPlaceLibre(Partie partie, Joueur joueur, Borne borne) {
        int capacite = capaciteBorne(borne);
        if (borne.getFormation(joueur).taille() >= capacite) {
            return ResultatValidation.refus(MotifRefus.FORMATION_COMPLETE,
                    "La formation sur la borne " + borne.getPosition() + " est complète.");
        }
        return ResultatValidation.ok();
    }

    protected ResultatValidation verifierLimiteTactique(Partie partie, Joueur joueur, CarteTactique carte) {
        Joueur adversaire = partie.getAdversaire(joueur);
        if (joueur.getNbTactiquesJouees() > adversaire.getNbTactiquesJouees()) {
            return ResultatValidation.refus(MotifRefus.LIMITE_TACTIQUE,
                    "Vous avez déjà joué une carte tactique de plus que l'adversaire.");
        }
        return ResultatValidation.ok();
    }

    protected ResultatValidation verifierDemandeRevendication(Partie partie, Joueur joueur, Action action) {
        if (partie.getPhase() != PhaseTour.REVENDIQUER) {
            return ResultatValidation.refus(MotifRefus.MAUVAISE_PHASE,
                    "Une borne se revendique après avoir posé une carte, avant de piocher.");
        }
        Integer position = action.getPositionBorne();
        Borne borne = position == null ? null : borneOuNull(partie, position);
        if (borne == null) {
            return ResultatValidation.refus(MotifRefus.BORNE_INEXISTANTE, "Borne inexistante.");
        }
        if (borne.estRevendiquee()) {
            return ResultatValidation.refus(MotifRefus.BORNE_REVENDIQUEE,
                    "La borne " + position + " est déjà revendiquée.");
        }
        if (borne.getFormation(joueur).taille() < capaciteBorne(borne)) {
            return ResultatValidation.refus(MotifRefus.FORMATION_INCOMPLETE,
                    "Votre formation doit être complète pour revendiquer la borne " + position + ".");
        }
        return ResultatValidation.ok();
    }

    protected ResultatValidation verifierPassage(Partie partie, Joueur joueur) {
        if (partie.getPhase() == PhaseTour.REVENDIQUER) {
            return ResultatValidation.ok();
        }
        if (partie.getPhase() != PhaseTour.JOUER) {
            return ResultatValidation.refus(MotifRefus.MAUVAISE_PHASE, "Vous ne pouvez pas passer maintenant.");
        }
        if (peutPoserCarteClan(partie, joueur)) {
            return ResultatValidation.refus(MotifRefus.PASSER_INTERDIT,
                    "Vous pouvez encore poser une carte Clan.");
        }
        if (!tactiquesAutorisees() && aUneCarteClanBloquee(joueur)) {
            return ResultatValidation.ok();
        }
        return ResultatValidation.ok();
    }

    protected ResultatValidation verifierPioche(Partie partie, Joueur joueur, Action action) {
        if (partie.getPhase() != PhaseTour.PIOCHER) {
            return ResultatValidation.refus(MotifRefus.MAUVAISE_PHASE, "Ce n'est pas le moment de piocher.");
        }
        TypePioche type = action.getTypePioche();
        if (type == null) {
            return ResultatValidation.refus(MotifRefus.PARAMETRES_INVALIDES, "Indiquez la pioche.");
        }
        if (type == TypePioche.TACTIQUE && !tactiquesAutorisees()) {
            return ResultatValidation.refus(MotifRefus.PIOCHE_INDISPONIBLE, "Il n'y a pas de pioche tactique.");
        }
        if (partie.pioche(type).estVide()) {
            return ResultatValidation.refus(MotifRefus.PIOCHE_VIDE, "Cette pioche est vide.");
        }
        return ResultatValidation.ok();
    }

    protected ResultatValidation verifierJouerCarteClassique(Partie partie, Joueur joueur, Action action) {
        if (!(action.getCarte() instanceof CarteExtension)) {
            return ResultatValidation.refus(MotifRefus.CARTE_INTERDITE,
                    "Les ruses ne sont disponibles qu'avec la variante tactique.");
        }
        return verifierExtension(partie, joueur, action);
    }

    protected ResultatValidation verifierExtension(Partie partie, Joueur joueur, Action action) {
        if (!partie.getConfiguration().isExtensions()) {
            return ResultatValidation.refus(MotifRefus.CARTE_INTERDITE, "Les extensions ne sont pas activées.");
        }
        if (partie.getPhase() != PhaseTour.JOUER) {
            return ResultatValidation.refus(MotifRefus.MAUVAISE_PHASE, "La carte se joue au début du tour.");
        }
        if (!(action.getCarte() instanceof CarteExtension) || !joueur.possedeCarte(action.getCarte())) {
            return ResultatValidation.refus(MotifRefus.CARTE_ABSENTE, "Cette carte d'extension n'est pas dans la main.");
        }
        return ResultatValidation.ok();
    }

    public boolean peutPoserCarteClan(Partie partie, Joueur joueur) {
        for (Carte carte : joueur.getMain()) {
            if (!(carte instanceof CarteClan)) {
                continue;
            }
            for (Borne borne : partie.getBornes()) {
                if (!borne.estRevendiquee() && borne.getFormation(joueur).taille() < capaciteBorne(borne)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean aUneCarteClanBloquee(Joueur joueur) {
        for (Carte carte : joueur.getMain()) {
            if (carte instanceof CarteClan) {
                return true;
            }
        }
        return false;
    }

    protected Borne borneOuNull(Partie partie, int position) {
        if (position < 1 || position > ConfigurationPartie.NOMBRE_BORNES) {
            return null;
        }
        return partie.getBorne(position);
    }
}
