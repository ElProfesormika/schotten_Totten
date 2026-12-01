package fr.utt.lo02.schotten.rules;

import fr.utt.lo02.schotten.domain.Combinaison;
import fr.utt.lo02.schotten.domain.ContexteEvaluation;
import fr.utt.lo02.schotten.domain.Couleur;
import fr.utt.lo02.schotten.domain.TypeCombinaison;
import fr.utt.lo02.schotten.domain.ValeurEffective;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CombinaisonTest {

    private final EvaluateurCombinaison evaluateur = new EvaluateurCombinaison();
    private final ContexteEvaluation classique = ContexteEvaluation.classique();

    @Test
    void chaqueTypeEstReconnu() {
        assertEquals(TypeCombinaison.SUITE_COULEUR, evaluer(classique, rouge(7), rouge(8), rouge(9)).getType());
        assertEquals(TypeCombinaison.BRELAN, evaluer(classique, rouge(9), bleu(9), vert(9)).getType());
        assertEquals(TypeCombinaison.COULEUR, evaluer(classique, rouge(9), rouge(8), rouge(1)).getType());
        assertEquals(TypeCombinaison.SUITE, evaluer(classique, rouge(3), bleu(4), vert(5)).getType());
        assertEquals(TypeCombinaison.SOMME, evaluer(classique, rouge(9), bleu(2), vert(1)).getType());
    }

    @Test
    void lOrdreDePrioriteSuitLeLivret() {
        Combinaison suiteCouleur = evaluer(classique, rouge(1), rouge(2), rouge(3));
        Combinaison brelan = evaluer(classique, rouge(9), bleu(9), vert(9));
        Combinaison couleur = evaluer(classique, rouge(9), rouge(5), rouge(1));
        Combinaison suite = evaluer(classique, rouge(7), bleu(8), vert(9));
        Combinaison somme = evaluer(classique, rouge(9), bleu(8), vert(6));

        assertTrue(suiteCouleur.compareTo(brelan) > 0, suiteCouleur + " / " + brelan);
        assertTrue(brelan.compareTo(couleur) > 0, brelan + " / " + couleur);
        assertTrue(couleur.compareTo(suite) > 0, couleur + " / " + suite);
        assertTrue(suite.compareTo(somme) > 0, suite + " / " + somme);
    }

    @Test
    void laSommeDepartageLeMemeTypeEtLEgaliteEstNulle() {
        Combinaison forte = evaluer(classique, rouge(9), rouge(5), rouge(1));
        Combinaison faible = evaluer(classique, bleu(8), bleu(4), bleu(1));
        Combinaison egale = evaluer(classique, vert(9), vert(5), vert(1));
        assertTrue(forte.compareTo(faible) > 0);
        assertEquals(0, evaluateur.comparer(forte, egale));
        assertEquals(forte, egale);
    }

    @Test
    void lOrdreDesCartesNeChangePasLeClassement() {
        Combinaison directe = evaluer(classique, rouge(2), bleu(9), vert(2));
        Combinaison inverse = evaluer(classique, vert(2), rouge(2), bleu(9));
        assertEquals(0, directe.compareTo(inverse));
        assertEquals(directe.getValeursTriees(), inverse.getValeursTriees());
    }

    @Test
    void colinMaillardIgnoreLesCombinaisons() {
        ContexteEvaluation colin = new ContexteEvaluation(true, false);
        Combinaison suiteCouleur = evaluer(colin, rouge(1), rouge(2), rouge(3));
        Combinaison somme = evaluer(colin, bleu(9), vert(8), jaune(7));
        assertEquals(TypeCombinaison.SOMME, suiteCouleur.getType());
        assertEquals(6, suiteCouleur.getSomme());
        assertTrue(somme.compareTo(suiteCouleur) > 0);
    }

    @Test
    void leCombatDeBoueRetientLeMeilleurTriplet() {
        ContexteEvaluation boue = new ContexteEvaluation(false, true);
        Combinaison combinaison = evaluateur.evaluer(List.of(
                rouge(9), rouge(8), rouge(7), bleu(1)), boue);
        assertEquals(TypeCombinaison.SUITE_COULEUR, combinaison.getType());
        assertEquals(24, combinaison.getSomme());
    }

    private Combinaison evaluer(ContexteEvaluation contexte, ValeurEffective... cartes) {
        return evaluateur.evaluer(List.of(cartes), contexte);
    }

    private static ValeurEffective rouge(int valeur) {
        return new ValeurEffective(Couleur.ROUGE, valeur);
    }

    private static ValeurEffective bleu(int valeur) {
        return new ValeurEffective(Couleur.BLEU, valeur);
    }

    private static ValeurEffective vert(int valeur) {
        return new ValeurEffective(Couleur.VERT, valeur);
    }

    private static ValeurEffective jaune(int valeur) {
        return new ValeurEffective(Couleur.JAUNE, valeur);
    }
}
