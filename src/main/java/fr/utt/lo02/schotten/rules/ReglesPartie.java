package fr.utt.lo02.schotten.rules;

import fr.utt.lo02.schotten.domain.Action;
import fr.utt.lo02.schotten.domain.Borne;
import fr.utt.lo02.schotten.domain.Joueur;
import fr.utt.lo02.schotten.domain.Partie;
import fr.utt.lo02.schotten.domain.ResultatValidation;

// Règles appliquées à une partie. La validation précède toute mutation. « Demander à revendiquer » n'est pas « gagner la borne ».
public interface ReglesPartie extends java.io.Serializable {

    ResultatValidation verifierAction(Partie partie, Joueur joueur, Action action);

    int capaciteBorne(Borne borne);
}
