package fr.utt.lo02.schotten.strategy;

import fr.utt.lo02.schotten.domain.Action;
import fr.utt.lo02.schotten.domain.JoueurVirtuel;
import fr.utt.lo02.schotten.domain.Partie;

// Choix d'une action candidate. Le moteur reste seul juge de sa légalité.
public interface StrategieJeu extends java.io.Serializable {

    Action choisirAction(Partie partie, JoueurVirtuel joueur);
}
