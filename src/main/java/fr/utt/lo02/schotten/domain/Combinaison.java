package fr.utt.lo02.schotten.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Compare les formations selon leur type puis la somme de leurs cartes.
 * Si les deux critères sont égaux, l'arbitre regarde qui a terminé en premier.
 */
public final class Combinaison implements Comparable<Combinaison> {

    private final TypeCombinaison type;
    private final int somme;
    private final List<Integer> valeursTriees;

    public Combinaison(TypeCombinaison type, int somme, List<Integer> valeursTriees) {
        this.type = type;
        this.somme = somme;
        List<Integer> copie = new ArrayList<>(valeursTriees);
        copie.sort(Collections.reverseOrder());
        this.valeursTriees = List.copyOf(copie);
    }

    public TypeCombinaison getType() {
        return type;
    }

    public int getSomme() {
        return somme;
    }

    public List<Integer> getValeursTriees() {
        return valeursTriees;
    }

    @Override
    public int compareTo(Combinaison autre) {
        int parType = Integer.compare(type.getRang(), autre.type.getRang());
        if (parType != 0) {
            return parType;
        }
        return Integer.compare(somme, autre.somme);
    }

    @Override
    public boolean equals(Object autre) {
        return autre instanceof Combinaison combinaison && compareTo(combinaison) == 0;
    }

    @Override
    public int hashCode() {
        return 31 * type.getRang() + somme;
    }

    @Override
    public String toString() {
        return type.libelle() + " (somme " + somme + ")";
    }
}
