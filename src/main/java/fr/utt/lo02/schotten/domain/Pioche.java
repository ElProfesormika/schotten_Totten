package fr.utt.lo02.schotten.domain;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.Random;

/**
 * On pioche la première carte de cette pile. Le générateur aléatoire fourni
 * permet de reproduire un mélange dans les tests.
 */
public final class Pioche {

    private final Deque<Carte> cartes = new ArrayDeque<>();

    public void remplirEtMelanger(List<Carte> nouvelles, Random random) {
        List<Carte> copie = new ArrayList<>(nouvelles);
        for (int i = copie.size() - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            Collections.swap(copie, i, j);
        }
        restaurer(copie);
    }

    public void restaurer(List<Carte> hautVersBas) {
        cartes.clear();
        cartes.addAll(hautVersBas);
    }

    public void melanger(Random random) {
        remplirEtMelanger(contenuDeHautEnBas(), random);
    }

    public Optional<Carte> piocher() {
        return Optional.ofNullable(cartes.pollFirst());
    }

    public void remettreDessous(Carte carte) {
        cartes.addLast(carte);
    }

    public boolean estVide() {
        return cartes.isEmpty();
    }

    public int nombreCartesRestantes() {
        return cartes.size();
    }

    public List<Carte> contenuDeHautEnBas() {
        return List.copyOf(cartes);
    }
}
