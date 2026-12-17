package fr.utt.lo02.schotten.rules;

import fr.utt.lo02.schotten.domain.Carte;
import fr.utt.lo02.schotten.domain.CarteTactique;
import fr.utt.lo02.schotten.domain.ChoixValeur;
import fr.utt.lo02.schotten.domain.Combinaison;
import fr.utt.lo02.schotten.domain.ContexteEvaluation;

import java.util.ArrayList;
import java.util.List;

// Choisit, pour les troupes d'élite d'une formation, la déclaration qui maximise la combinaison. Une déclaration plus faible ne peut pas réussir une revendication que la plus forte échoue.
public final class ChoixTactiques implements java.io.Serializable {

    private static final long serialVersionUID = 1L;

    private final EvaluateurCombinaison evaluateur;

    public ChoixTactiques(EvaluateurCombinaison evaluateur) {
        this.evaluateur = evaluateur;
    }

    public List<ChoixValeur> maximiser(List<Carte> cartes, ContexteEvaluation contexte) {
        List<CarteTactique> libres = new ArrayList<>();
        for (Carte carte : cartes) {
            if (carte instanceof CarteTactique tactique && tactique.estTroupeElite()) {
                libres.add(tactique);
            }
        }
        if (libres.isEmpty()) {
            return List.of();
        }
        Meilleur meilleur = new Meilleur();
        explorer(cartes, libres, 0, new ArrayList<>(), contexte, meilleur);
        if (meilleur.choix == null) {
            throw new IllegalStateException("Aucune déclaration légale");
        }
        return meilleur.choix;
    }

    private void explorer(List<Carte> cartes, List<CarteTactique> libres, int index,
                          List<ChoixValeur> courant, ContexteEvaluation contexte, Meilleur meilleur) {
        if (index == libres.size()) {
            Combinaison combinaison = evaluateur.evaluer(ResolutionCartes.resoudre(cartes, courant), contexte);
            if (meilleur.combinaison == null || combinaison.compareTo(meilleur.combinaison) > 0) {
                meilleur.combinaison = combinaison;
                meilleur.choix = List.copyOf(courant);
            }
            return;
        }
        for (ChoixValeur choix : ResolutionCartes.choixPossibles(libres.get(index))) {
            courant.add(choix);
            explorer(cartes, libres, index + 1, courant, contexte, meilleur);
            courant.remove(courant.size() - 1);
        }
    }

    private static final class Meilleur {
        private Combinaison combinaison;
        private List<ChoixValeur> choix;
    }
}
