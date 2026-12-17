package fr.utt.lo02.schotten.domain;

import fr.utt.lo02.schotten.strategy.StrategieJeu;

import java.util.Objects;

// Joueur dont le choix est délégué à une StrategieJeu. Les algorithmes ne sont pas écrits dans cette classe.
public class JoueurVirtuel extends Joueur {

    private static final long serialVersionUID = 1L;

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
