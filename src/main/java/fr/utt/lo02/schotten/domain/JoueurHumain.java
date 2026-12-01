package fr.utt.lo02.schotten.domain;

/**
 * Joueur commandé par une personne. La saisie reste dans la couche console.
 */
public class JoueurHumain extends Joueur {

    public JoueurHumain(String nom) {
        super(nom);
    }

    @Override
    public boolean estVirtuel() {
        return false;
    }
}
