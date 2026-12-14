package fr.utt.lo02.schotten.domain;

import fr.utt.lo02.schotten.strategy.StrategieJeu;

import java.util.Objects;

/**
 * Demande à sa {@link StrategieJeu} de choisir le prochain coup.
 */
public class JoueurVirtuel extends Joueur {

    private StrategieJeu strategie;

    public JoueurVirtuel(String nom, StrategieJeu strategie) {
        super(nom);
        this.strategie = Objects.requireNonNull(strategie, "strategie");
    }

    public Action choisirAction(Partie partie) {
        return strategie.choisirAction(partie, this);
    }

    public void changerStrategie(StrategieJeu nouvelleStrategie) {
        this.strategie = Objects.requireNonNull(nouvelleStrategie, "strategie");
    }

    public StrategieJeu getStrategie() {
        return strategie;
    }

    @Override
    public boolean estVirtuel() {
        return true;
    }
}
