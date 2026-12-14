package fr.utt.lo02.schotten.rules;

import fr.utt.lo02.schotten.domain.Combinaison;
import fr.utt.lo02.schotten.domain.ContexteEvaluation;
import fr.utt.lo02.schotten.domain.Couleur;
import fr.utt.lo02.schotten.domain.TypeCombinaison;
import fr.utt.lo02.schotten.domain.ValeurEffective;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Calcule la force d'une formation à partir de ses cartes.
 *
 * <p>Départage du livret : à type égal, la somme la plus élevée l'emporte.
 * Si le type et la somme sont identiques, la comparaison renvoie zéro.
 * L'arbitre départage alors les joueurs selon celui qui a terminé en premier.
 */
public final class EvaluateurCombinaison {

    public Combinaison evaluer(List<ValeurEffective> cartes, ContexteEvaluation contexte) {
        if (cartes == null || cartes.isEmpty()) {
            throw new IllegalArgumentException("Formation vide");
        }
        if (contexte.colinMaillard()) {
            return somme(cartes, TypeCombinaison.SOMME);
        }
        if (cartes.size() == 3) {
            return evaluerTrois(cartes);
        }
        if (cartes.size() == 4 && contexte.combatDeBoue()) {
            return evaluerMeilleurTriplet(cartes);
        }
        throw new IllegalArgumentException(
                "Taille de formation non couverte par les règles fixées : " + cartes.size());
    }

    /**
     * Convention : positif si {@code a} est strictement supérieure à {@code b}.
     */
    public int comparer(Combinaison a, Combinaison b) {
        return a.compareTo(b);
    }

    private Combinaison evaluerMeilleurTriplet(List<ValeurEffective> cartes) {
        // Le choix de la règle pour le Combat de boue est expliqué dans TODO_RULES.md.
        Combinaison meilleure = null;
        for (int exclu = 0; exclu < cartes.size(); exclu++) {
            List<ValeurEffective> triplet = new ArrayList<>(3);
            for (int i = 0; i < cartes.size(); i++) {
                if (i != exclu) {
                    triplet.add(cartes.get(i));
                }
            }
            Combinaison candidat = evaluerTrois(triplet);
            if (meilleure == null || candidat.compareTo(meilleure) > 0) {
                meilleure = candidat;
            }
        }
        return meilleure;
    }

    private Combinaison evaluerTrois(List<ValeurEffective> cartes) {
        List<Integer> valeurs = cartes.stream().map(ValeurEffective::valeur).sorted().toList();
        boolean suite = valeurs.get(1) == valeurs.get(0) + 1 && valeurs.get(2) == valeurs.get(1) + 1;
        Couleur premiere = cartes.get(0).couleur();
        boolean memeCouleur = cartes.stream().allMatch(carte -> carte.couleur() == premiere);
        if (suite && memeCouleur) {
            return somme(cartes, TypeCombinaison.SUITE_COULEUR);
        }
        boolean brelan = valeurs.get(0).equals(valeurs.get(1)) && valeurs.get(1).equals(valeurs.get(2));
        if (brelan) {
            return somme(cartes, TypeCombinaison.BRELAN);
        }
        if (memeCouleur) {
            return somme(cartes, TypeCombinaison.COULEUR);
        }
        if (suite) {
            return somme(cartes, TypeCombinaison.SUITE);
        }
        return somme(cartes, TypeCombinaison.SOMME);
    }

    private Combinaison somme(List<ValeurEffective> cartes, TypeCombinaison type) {
        int total = 0;
        List<Integer> valeurs = new ArrayList<>();
        for (ValeurEffective carte : cartes) {
            total += carte.valeur();
            valeurs.add(carte.valeur());
        }
        valeurs.sort(Comparator.reverseOrder());
        return new Combinaison(type, total, valeurs);
    }
}
