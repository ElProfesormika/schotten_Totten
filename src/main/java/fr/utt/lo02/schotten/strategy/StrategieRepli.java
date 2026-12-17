package fr.utt.lo02.schotten.strategy;

import fr.utt.lo02.schotten.domain.Action;
import fr.utt.lo02.schotten.domain.JoueurVirtuel;
import fr.utt.lo02.schotten.domain.Partie;
import fr.utt.lo02.schotten.domain.TypeAction;
import fr.utt.lo02.schotten.rules.GenerateurActions;

// Premier coup légal dans un ordre stable. Sert de filet lorsque la stratégie courante propose une action refusée.
public final class StrategieRepli implements StrategieJeu {

    private static final long serialVersionUID = 1L;

    private final GenerateurActions generateur = new GenerateurActions();

    @Override
    public Action choisirAction(Partie partie, JoueurVirtuel joueur) {
        for (Action action : generateur.generer(partie, joueur)) {
            if (partie.getRegles().verifierAction(partie, joueur, action).valide()) {
                if (action.getType() == TypeAction.REVENDIQUER_BORNE
                        && !partie.previsualiserRevendication(joueur, action.getPositionBorne(), action.getChoix()).acceptee()) {
                    continue;
                }
                return action;
            }
        }
        return Action.passer();
    }
}
