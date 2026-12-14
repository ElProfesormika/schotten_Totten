package fr.utt.lo02.schotten.strategy;

import fr.utt.lo02.schotten.domain.Action;
import fr.utt.lo02.schotten.domain.JoueurVirtuel;
import fr.utt.lo02.schotten.domain.Partie;
import fr.utt.lo02.schotten.domain.TypeAction;
import fr.utt.lo02.schotten.domain.TypePioche;
import fr.utt.lo02.schotten.rules.GenerateurActions;

import java.util.List;
import java.util.function.ToIntFunction;

final class SelectionStrategique {

    private final GenerateurActions generateur = new GenerateurActions();

    Action choisir(Partie partie, JoueurVirtuel joueur, TypePioche piochePreferee,
                   ToIntFunction<Action> evaluer) {
        List<Action> actions = generateur.generer(partie, joueur);
        if (actions.isEmpty()) {
            return Action.passer();
        }
        return switch (partie.getPhase()) {
            case REVENDIQUER -> premiereRevendication(actions);
            case PIOCHER -> piocher(actions, piochePreferee);
            case JOUER -> meilleurePose(actions, evaluer);
            default -> actions.get(0);
        };
    }

    private Action meilleurePose(List<Action> actions, ToIntFunction<Action> evaluer) {
        Action meilleure = null;
        int meilleurScore = Integer.MIN_VALUE;
        for (Action action : actions) {
            if (action.getType() != TypeAction.PLACER_CARTE) {
                continue;
            }
            int score = evaluer.applyAsInt(action);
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

    private Action premiereRevendication(List<Action> actions) {
        for (Action action : actions) {
            if (action.getType() == TypeAction.REVENDIQUER_BORNE) {
                return action;
            }
        }
        return actions.get(actions.size() - 1);
    }

    private Action piocher(List<Action> actions, TypePioche preferee) {
        for (Action action : actions) {
            if (action.getTypePioche() == preferee) {
                return action;
            }
        }
        return actions.get(0);
    }
}
