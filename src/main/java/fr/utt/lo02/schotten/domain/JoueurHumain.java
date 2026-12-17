package fr.utt.lo02.schotten.domain;

// Joueur commandé par une personne. La saisie reste dans la couche console.
public class JoueurHumain extends Joueur {

    private static final long serialVersionUID = 1L;

    public JoueurHumain(String nom) {
        super(nom);
    }

    @Override
    public boolean estVirtuel() {
        return false;
    }
}
