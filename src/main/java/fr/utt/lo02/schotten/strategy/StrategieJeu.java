package fr.utt.lo02.schotten.strategy;

import fr.utt.lo02.schotten.domain.Action;
import fr.utt.lo02.schotten.domain.JoueurVirtuel;
import fr.utt.lo02.schotten.domain.Partie;

/**
 * Propose le prochain coup du joueur virtuel. Le moteur vérifie ensuite ce coup.
 */
public interface StrategieJeu {

    Action choisirAction(Partie partie, JoueurVirtuel joueur);
}
