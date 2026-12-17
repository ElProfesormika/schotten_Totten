package fr.utt.lo02.schotten.strategy;

import fr.utt.lo02.schotten.domain.Action;
import fr.utt.lo02.schotten.domain.Borne;
import fr.utt.lo02.schotten.domain.Carte;
import fr.utt.lo02.schotten.domain.CarteTactique;
import fr.utt.lo02.schotten.domain.Joueur;
import fr.utt.lo02.schotten.domain.Partie;
import fr.utt.lo02.schotten.domain.TypePioche;
import fr.utt.lo02.schotten.domain.TypeTactique;
import fr.utt.lo02.schotten.rules.GenerateurActions;

// Protège les bornes menacées et garde les cartes fortes. Pioche clan en priorité.
public final class StrategieDefense extends StrategieBase {

    private static final long serialVersionUID = 1L;

    @Override
    protected TypePioche piochePreferee() {
        return TypePioche.CLAN;
    }

    @Override
    protected int score(Partie partie, Joueur joueur, Action action) {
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
}
