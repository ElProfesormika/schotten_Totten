package fr.utt.lo02.schotten.strategy;

import fr.utt.lo02.schotten.domain.Action;
import fr.utt.lo02.schotten.domain.CarteExtension;
import fr.utt.lo02.schotten.domain.Joueur;
import fr.utt.lo02.schotten.domain.JoueurVirtuel;
import fr.utt.lo02.schotten.domain.Partie;
import fr.utt.lo02.schotten.domain.TypeAction;
import fr.utt.lo02.schotten.domain.TypePioche;
import fr.utt.lo02.schotten.rules.GenerateurActions;

import java.util.List;

// Enchaînement commun : lister les coups légaux, puis choisir selon la phase.
abstract class StrategieBase implements StrategieJeu {

    private static final long serialVersionUID = 1L;

    private final GenerateurActions generateur = new GenerateurActions();

    @Override
    public final Action choisirAction(Partie partie, JoueurVirtuel joueur) {
        List<Action> actions = generateur.generer(partie, joueur);
        if (actions.isEmpty()) {
            return Action.passer();
        }
        return switch (partie.getPhase()) {
            case REVENDIQUER -> premiere(actions, TypeAction.REVENDIQUER_BORNE);
            case PIOCHER -> piocher(actions, piochePreferee());
            case DEFAUSSER_CHASSEUR -> actions.get(0);
            case JOUER -> meilleurePose(partie, joueur, actions);
            default -> actions.get(0);
        };
    }

    protected abstract TypePioche piochePreferee();

    protected abstract int score(Partie partie, Joueur joueur, Action action);

    private int valeur(Partie partie, Joueur joueur, Action action) {
        if (action.getType() == TypeAction.PLACER_CARTE) {
            return score(partie, joueur, action);
        }
        if (action.getCarte() instanceof CarteExtension extension) {
            return extension.interet(partie, joueur);
        }
        return -1;
    }

    private Action meilleurePose(Partie partie, Joueur joueur, List<Action> actions) {
        Action meilleure = null;
        int meilleurScore = Integer.MIN_VALUE;
        for (Action action : actions) {
            int valeur = valeur(partie, joueur, action);
            if (valeur < 0 || valeur <= meilleurScore) {
                continue;
            }
            meilleurScore = valeur;
            meilleure = action;
        }
        if (meilleure != null) {
            return meilleure;
        }
        for (Action action : actions) {
            if (action.getType() != TypeAction.PASSER_TOUR && !(action.getCarte() instanceof CarteExtension)) {
                return action;
            }
        }
        for (Action action : actions) {
            if (action.getType() == TypeAction.PASSER_TOUR) {
                return action;
            }
        }
        return actions.get(0);
    }

    private static Action premiere(List<Action> actions, TypeAction type) {
        for (Action action : actions) {
            if (action.getType() == type) {
                return action;
            }
        }
        return actions.get(actions.size() - 1);
    }

    private static Action piocher(List<Action> actions, TypePioche preferee) {
        for (Action action : actions) {
            if (action.getTypePioche() == preferee) {
                return action;
            }
        }
        return actions.get(0);
    }
}
