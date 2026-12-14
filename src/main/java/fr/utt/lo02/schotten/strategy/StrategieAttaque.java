package fr.utt.lo02.schotten.strategy;

import fr.utt.lo02.schotten.domain.Action;
import fr.utt.lo02.schotten.domain.Borne;
import fr.utt.lo02.schotten.domain.Carte;
import fr.utt.lo02.schotten.domain.CarteTactique;
import fr.utt.lo02.schotten.domain.Joueur;
import fr.utt.lo02.schotten.domain.JoueurVirtuel;
import fr.utt.lo02.schotten.domain.Partie;
import fr.utt.lo02.schotten.domain.TypePioche;
import fr.utt.lo02.schotten.domain.TypeTactique;
import fr.utt.lo02.schotten.rules.GenerateurActions;

/**
 * Privilégie les coups qui complètent une formation et aident à gagner une borne.
 */
public final class StrategieAttaque implements StrategieJeu {

    private final SelectionStrategique selection = new SelectionStrategique();

    @Override
    public Action choisirAction(Partie partie, JoueurVirtuel joueur) {
        return selection.choisir(partie, joueur, TypePioche.TACTIQUE,
                action -> score(partie, joueur, action));
    }

    private int score(Partie partie, Joueur joueur, Action action) {
        Borne borne = partie.getBorne(action.getPositionBorne());
        int capacite = partie.getRegles().capaciteBorne(borne);
        int moi = borne.getFormation(joueur).taille();
        int adverse = borne.getFormation(partie.getAdversaire(joueur)).taille();
        Carte carte = action.getCarte();
        int complet = moi + 1 == capacite ? 500 : 0;
        int bonusBoue = 0;
        if (carte instanceof CarteTactique tactique && tactique.getType() == TypeTactique.COMBAT_DE_BOUE
                && adverse >= 3 && moi < 3) {
            bonusBoue = 700;
        }
        return bonusBoue + complet + moi * 40 + adverse * 30 + GenerateurActions.puissance(carte);
    }
}
