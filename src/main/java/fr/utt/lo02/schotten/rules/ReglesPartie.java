package fr.utt.lo02.schotten.rules;

import fr.utt.lo02.schotten.domain.Action;
import fr.utt.lo02.schotten.domain.Borne;
import fr.utt.lo02.schotten.domain.Joueur;
import fr.utt.lo02.schotten.domain.Partie;
import fr.utt.lo02.schotten.domain.ResultatValidation;

/**
 * Vérifie si une action est permise avant que la partie l'applique.
 * Pour une revendication, l'arbitre décide ensuite si la borne est gagnée.
 */
public interface ReglesPartie {

    ResultatValidation verifierAction(Partie partie, Joueur joueur, Action action);

    int capaciteBorne(Borne borne);
}
