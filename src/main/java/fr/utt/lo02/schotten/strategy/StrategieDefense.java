package fr.utt.lo02.schotten.strategy;

import fr.utt.lo02.schotten.domain.Action;
import fr.utt.lo02.schotten.domain.Borne;
import fr.utt.lo02.schotten.domain.Carte;
import fr.utt.lo02.schotten.domain.CarteTactique;
import fr.utt.lo02.schotten.domain.Joueur;
import fr.utt.lo02.schotten.domain.JoueurVirtuel;
import fr.utt.lo02.schotten.domain.Partie;
import fr.utt.lo02.schotten.domain.TypeAction;
import fr.utt.lo02.schotten.domain.TypePioche;
import fr.utt.lo02.schotten.domain.TypeTactique;
import fr.utt.lo02.schotten.rules.GenerateurActions;

import java.util.List;

/**
 * Renforce les bornes menacées et conserve les cartes fortes.
 * Le nom suit le diagramme UML ({@code StrategieDefense}).
 */
public final class StrategieDefense implements StrategieJeu {

    private final GenerateurActions generateur = new GenerateurActions();

    @Override
    public Action choisirAction(Partie partie, JoueurVirtuel joueur) {
        List<Action> actions = generateur.generer(partie, joueur);
        if (actions.isEmpty()) {
            return Action.passer();
        }
        return switch (partie.getPhase()) {
            case REVENDIQUER -> premiereRevendication(actions);
            case PIOCHER -> piocherClan(actions);
            case DEFAUSSER_CHASSEUR -> actions.get(0);
            case JOUER -> meilleurePose(partie, joueur, actions);
            default -> actions.get(0);
        };
    }

    private Action meilleurePose(Partie partie, Joueur joueur, List<Action> actions) {
        Action meilleure = null;
        int meilleurScore = Integer.MIN_VALUE;
        for (Action action : actions) {
            if (action.getType() != TypeAction.PLACER_CARTE) {
                continue;
            }
            int score = score(partie, joueur, action);
            if (score > meilleurScore) {
                meilleurScore = score;
                meilleure = action;
            }
        }
        if (meilleure != null) {
            return meilleure;
        }
        for (Action action : actions) {
            if (action.getType() != TypeAction.PASSER_TOUR) {
                return action;
            }
        }
        return actions.get(0);
    }

    private int score(Partie partie, Joueur joueur, Action action) {
        Borne borne = partie.getBorne(action.getPositionBorne());
        int capacite = partie.getRegles().capaciteBorne(borne);
        int moi = borne.getFormation(joueur).taille();
        int adverse = borne.getFormation(partie.getAdversaire(joueur)).taille();
        Carte carte = action.getCarte();
        int menace = Math.max(0, adverse - moi);
        int complet = moi + 1 == capacite ? 220 : 0;
        int bonusBoue = 0;
        if (carte instanceof CarteTactique tactique && tactique.getType() == TypeTactique.COMBAT_DE_BOUE
                && adverse >= moi && adverse >= 2) {
            bonusBoue = 500;
        }
        return menace * 90 + bonusBoue + complet + (12 - GenerateurActions.puissance(carte));
    }

    private Action premiereRevendication(List<Action> actions) {
        for (Action action : actions) {
            if (action.getType() == TypeAction.REVENDIQUER_BORNE) {
                return action;
            }
        }
        return actions.get(actions.size() - 1);
    }

    private Action piocherClan(List<Action> actions) {
        for (Action action : actions) {
            if (action.getTypePioche() == TypePioche.CLAN) {
                return action;
            }
        }
        return actions.get(0);
    }
}
