package fr.utt.lo02.schotten.rules;

import fr.utt.lo02.schotten.domain.Borne;
import fr.utt.lo02.schotten.domain.ConfigurationPartie;
import fr.utt.lo02.schotten.domain.Joueur;
import fr.utt.lo02.schotten.domain.Partie;

import java.util.List;
import java.util.Optional;

// Conditions de victoire d'une manche : cinq bornes, ou trois bornes adjacentes.
public final class VerificateurVictoire implements java.io.Serializable {

    private static final long serialVersionUID = 1L;

    public boolean aGagne(Partie partie, Joueur joueur) {
        return possedeCinqBornes(partie, joueur) || possedeTroisAdjacentes(partie, joueur);
    }

    public boolean possedeCinqBornes(Partie partie, Joueur joueur) {
        return nombreBornes(partie.getBornes(), joueur) >= ConfigurationPartie.BORNES_VICTOIRE_DISPERSEES;
    }

    public boolean possedeTroisAdjacentes(Partie partie, Joueur joueur) {
        List<Borne> bornes = partie.getBornes();
        for (int i = 0; i <= bornes.size() - ConfigurationPartie.BORNES_VICTOIRE_ADJACENTES; i++) {
            boolean serie = true;
            for (int decalage = 0; decalage < ConfigurationPartie.BORNES_VICTOIRE_ADJACENTES; decalage++) {
                if (bornes.get(i + decalage).getProprietaire() != joueur) {
                    serie = false;
                    break;
                }
            }
            if (serie) {
                return true;
            }
        }
        return false;
    }

    public int nombreBornes(List<Borne> bornes, Joueur joueur) {
        int total = 0;
        for (Borne borne : bornes) {
            if (borne.getProprietaire() == joueur) {
                total++;
            }
        }
        return total;
    }

    public Optional<Joueur> vainqueur(Partie partie) {
        for (Joueur joueur : partie.getJoueurs()) {
            if (aGagne(partie, joueur)) {
                return Optional.of(joueur);
            }
        }
        return Optional.empty();
    }
}
