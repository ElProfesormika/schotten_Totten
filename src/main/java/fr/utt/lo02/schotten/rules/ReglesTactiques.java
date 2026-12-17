package fr.utt.lo02.schotten.rules;

import fr.utt.lo02.schotten.domain.Action;
import fr.utt.lo02.schotten.domain.Borne;
import fr.utt.lo02.schotten.domain.Carte;
import fr.utt.lo02.schotten.domain.CarteClan;
import fr.utt.lo02.schotten.domain.CarteExtension;
import fr.utt.lo02.schotten.domain.CarteTactique;
import fr.utt.lo02.schotten.domain.CategorieTactique;
import fr.utt.lo02.schotten.domain.Joueur;
import fr.utt.lo02.schotten.domain.MotifRefus;
import fr.utt.lo02.schotten.domain.Partie;
import fr.utt.lo02.schotten.domain.PhaseTour;
import fr.utt.lo02.schotten.domain.ResultatValidation;
import fr.utt.lo02.schotten.domain.TypePioche;
import fr.utt.lo02.schotten.domain.TypeTactique;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

// Règles de la variante tactique. Elles complètent les règles classiques : troupes d'élite, modes de combat, ruses, choix de pioche et passage lorsqu'aucune carte Clan ne peut plus être posée.
public class ReglesTactiques extends ReglesBase {

    private static final long serialVersionUID = 1L;

    @Override
    protected boolean tactiquesAutorisees() {
        return true;
    }

    @Override
    public ResultatValidation verifierAction(Partie partie, Joueur joueur, Action action) {
        if (action.getCarte() instanceof CarteTactique || partie.getPhase() == PhaseTour.DEFAUSSER_CHASSEUR) {
            ResultatValidation tour = verifierTour(partie, joueur);
            if (!tour.valide()) {
                return tour;
            }
            if (partie.getPhase() == PhaseTour.DEFAUSSER_CHASSEUR) {
                return verifierRejetChasseur(partie, joueur, action);
            }
            if (action.getCarte() instanceof CarteTactique tactique && tactique.estRuse()
                    && action.getType() == fr.utt.lo02.schotten.domain.TypeAction.JOUER_CARTE) {
                return verifierRuse(partie, joueur, action, tactique);
            }
        }
        return super.verifierAction(partie, joueur, action);
    }

    private ResultatValidation verifierRejetChasseur(Partie partie, Joueur joueur, Action action) {
        if (action.getType() != fr.utt.lo02.schotten.domain.TypeAction.REMPLACER_CARTE) {
            return ResultatValidation.refus(MotifRefus.MAUVAISE_PHASE,
                    "Choisissez deux cartes de votre main à replacer sous leur pioche.");
        }
        if (action.getCartesAReposer().size() != 2) {
            return ResultatValidation.refus(MotifRefus.PARAMETRES_INVALIDES, "Deux cartes exactement doivent être reposées.");
        }
        Set<String> vues = new HashSet<>();
        for (Carte carte : action.getCartesAReposer()) {
            if (!joueur.possedeCarte(carte) || !vues.add(carte.getId())) {
                return ResultatValidation.refus(MotifRefus.CARTE_ABSENTE,
                        "Les cartes à reposer doivent être deux cartes distinctes de la main.");
            }
        }
        return ResultatValidation.ok();
    }

    private ResultatValidation verifierRuse(Partie partie, Joueur joueur, Action action, CarteTactique carte) {
        if (partie.getPhase() != PhaseTour.JOUER) {
            return ResultatValidation.refus(MotifRefus.MAUVAISE_PHASE, "Une ruse se joue au début du tour.");
        }
        if (!joueur.possedeCarte(carte)) {
            return ResultatValidation.refus(MotifRefus.CARTE_ABSENTE, "Cette carte n'est pas dans la main.");
        }
        ResultatValidation limite = verifierLimiteTactique(partie, joueur, carte);
        if (!limite.valide()) {
            return limite;
        }
        return switch (carte.getType()) {
            case CHASSEUR_DE_TETE -> verifierChasseur(partie, joueur, action);
            case STRATEGE -> verifierStratege(partie, joueur, action);
            case BANSHEE -> verifierBanshee(partie, joueur, action);
            case TRAITRE -> verifierTraitre(partie, joueur, action);
            default -> ResultatValidation.refus(MotifRefus.ACTION_INCOHERENTE, "Cette carte n'est pas une ruse.");
        };
    }

    private ResultatValidation verifierChasseur(Partie partie, Joueur joueur, Action action) {
        List<TypePioche> pioches = action.getPioches();
        if (pioches.size() != 3) {
            return ResultatValidation.refus(MotifRefus.PARAMETRES_INVALIDES,
                    "Le Chasseur de tête pioche trois cartes, indiquées par trois pioches.");
        }
        int clan = 0;
        int tactique = 0;
        for (TypePioche type : pioches) {
            if (type == TypePioche.CLAN) {
                clan++;
            } else {
                tactique++;
            }
        }
        if (clan > partie.getPiocheClan().nombreCartesRestantes()
                || tactique > partie.getPiocheTactique().nombreCartesRestantes()) {
            return ResultatValidation.refus(MotifRefus.PIOCHE_VIDE,
                    "Une des pioches ne contient pas assez de cartes pour ce tirage.");
        }
        int apresPioche = joueur.getMain().size() - 1 + pioches.size();
        if (apresPioche < 2) {
            return ResultatValidation.refus(MotifRefus.PARAMETRES_INVALIDES,
                    "La main ne permettra pas de reposer deux cartes.");
        }
        return ResultatValidation.ok();
    }

    private ResultatValidation verifierStratege(Partie partie, Joueur joueur, Action action) {
        Carte cible = carteDeMonCote(partie, joueur, action.getCarteCibleId());
        if (cible == null) {
            return ResultatValidation.refus(MotifRefus.CARTE_NON_TROUVEE,
                    "Choisissez une de vos cartes sur une borne non revendiquée.");
        }
        Borne source = partie.borneDe(cible, joueur);
        if (source == null || source.estRevendiquee()) {
            return ResultatValidation.refus(MotifRefus.BORNE_REVENDIQUEE, "La borne source est déjà revendiquée.");
        }
        if (action.isDefausserCible()) {
            return ResultatValidation.ok();
        }
        Integer destination = action.getPositionBorne();
        if (destination == null || destination == source.getPosition()) {
            return ResultatValidation.refus(MotifRefus.DESTINATION_ILLEGALE,
                    "Le Stratège déplace la carte vers une autre borne, ou la défausse.");
        }
        Borne borne = borneOuNull(partie, destination);
        if (borne == null || borne.estRevendiquee()) {
            return ResultatValidation.refus(MotifRefus.DESTINATION_ILLEGALE, "La borne de destination n'est pas libre.");
        }
        return destinationAccepte(partie, joueur, cible, borne);
    }

    private ResultatValidation verifierBanshee(Partie partie, Joueur joueur, Action action) {
        Joueur adversaire = partie.getAdversaire(joueur);
        Carte cible = carteDeMonCote(partie, adversaire, action.getCarteCibleId());
        if (cible == null) {
            return ResultatValidation.refus(MotifRefus.CARTE_NON_TROUVEE,
                    "La Banshee vise une carte adverse sur une borne non revendiquée.");
        }
        Borne source = partie.borneDe(cible, adversaire);
        if (source == null || source.estRevendiquee()) {
            return ResultatValidation.refus(MotifRefus.BORNE_REVENDIQUEE, "La borne visée est déjà revendiquée.");
        }
        if (cible instanceof CarteExtension) {
            return ResultatValidation.refus(MotifRefus.CARTE_INTERDITE, "La Banshee vise une carte Clan ou Tactique.");
        }
        return ResultatValidation.ok();
    }

    private ResultatValidation verifierTraitre(Partie partie, Joueur joueur, Action action) {
        Joueur adversaire = partie.getAdversaire(joueur);
        if (action.getCarteCibleId() == null) {
            return ResultatValidation.refus(MotifRefus.PARAMETRES_INVALIDES, "Indiquez la carte Clan à retourner.");
        }
        Carte cible = null;
        Borne source = null;
        for (Borne borne : partie.getBornes()) {
            if (borne.estRevendiquee()) {
                continue;
            }
            for (Carte carte : borne.getFormation(adversaire).getCartes()) {
                if (carte.getId().equals(action.getCarteCibleId())) {
                    cible = carte;
                    source = borne;
                }
            }
        }
        if (!(cible instanceof CarteClan) || source == null) {
            return ResultatValidation.refus(MotifRefus.CARTE_NON_TROUVEE,
                    "Le Traître ne déplace qu'une carte Clan adverse, sur une borne non revendiquée.");
        }
        Integer destination = action.getPositionBorne();
        Borne borne = destination == null ? null : borneOuNull(partie, destination);
        if (borne == null || borne.estRevendiquee()) {
            return ResultatValidation.refus(MotifRefus.DESTINATION_ILLEGALE,
                    "Déposez la carte sur une borne non revendiquée de votre côté.");
        }
        return verifierPlaceLibre(partie, joueur, borne);
    }

    private ResultatValidation destinationAccepte(Partie partie, Joueur joueur, Carte cible, Borne destination) {
        if (cible instanceof CarteClan || (cible instanceof CarteTactique tactique && tactique.estTroupeElite())) {
            if (cible instanceof CarteTactique tactique
                    && tactique.getType() == TypeTactique.JOKER
                    && partie.coteContientJoker(joueur)
                    && !destination.getFormation(joueur).getCartes().contains(cible)) {
                boolean jokerAilleurs = false;
                for (Borne borne : partie.getBornes()) {
                    if (borne.getFormation(joueur).getCartes().contains(cible)) {
                        continue;
                    }
                    for (Carte carte : borne.getFormation(joueur).getCartes()) {
                        if (carte instanceof CarteTactique autre && autre.getType() == TypeTactique.JOKER) {
                            jokerAilleurs = true;
                        }
                    }
                }
                if (jokerAilleurs) {
                    return ResultatValidation.refus(MotifRefus.JOKER_DEJA_POSE,
                            "Vous avez déjà un autre Joker de votre côté.");
                }
            }
            return verifierPlaceLibre(partie, joueur, destination);
        }
        if (cible instanceof CarteTactique mode && mode.estModeCombat()) {
            if (mode.getType() == TypeTactique.COLIN_MAILLARD && destination.getColinMaillard() != null) {
                return ResultatValidation.refus(MotifRefus.DESTINATION_ILLEGALE,
                        "La destination a déjà Colin-Maillard.");
            }
            if (mode.getType() == TypeTactique.COMBAT_DE_BOUE && destination.getCombatDeBoue() != null) {
                return ResultatValidation.refus(MotifRefus.DESTINATION_ILLEGALE,
                        "La destination a déjà un Combat de boue.");
            }
            return ResultatValidation.ok();
        }
        return ResultatValidation.refus(MotifRefus.CARTE_INTERDITE, "Cette carte ne peut pas être déplacée ainsi.");
    }

    private Carte carteDeMonCote(Partie partie, Joueur joueur, String id) {
        if (id == null) {
            return null;
        }
        for (Borne borne : partie.getBornes()) {
            if (borne.estRevendiquee()) {
                continue;
            }
            for (Carte carte : borne.getFormation(joueur).getCartes()) {
                if (carte.getId().equals(id) && carteAcceptableParRuse(carte)) {
                    return carte;
                }
            }
            if (borne.getColinMaillard() != null && borne.getJoueurColin() == joueur
                    && borne.getColinMaillard().getId().equals(id)) {
                return borne.getColinMaillard();
            }
            if (borne.getCombatDeBoue() != null && borne.getJoueurBoue() == joueur
                    && borne.getCombatDeBoue().getId().equals(id)) {
                return borne.getCombatDeBoue();
            }
        }
        return null;
    }

    private boolean carteAcceptableParRuse(Carte carte) {
        if (carte instanceof CarteClan) {
            return true;
        }
        return carte instanceof CarteTactique tactique
                && tactique.getCategorie() != CategorieTactique.RUSE;
    }
}
