package fr.utt.lo02.schotten.domain;

import fr.utt.lo02.schotten.exceptions.ActionInvalideException;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

// Participant. Ne décide pas de la légalité d'une action.
public abstract class Joueur implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String nom;
    private final List<Carte> main = new ArrayList<>();
    private int score;
    private int nbTactiquesJouees;

    protected Joueur(String nom) {
        if (nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("Nom de joueur vide");
        }
        this.nom = nom.trim();
    }

    public String getNom() {
        return nom;
    }

    public void recevoirCarte(Carte carte) {
        main.add(Objects.requireNonNull(carte, "carte"));
    }

    public boolean possedeCarte(Carte carte) {
        return carte != null && main.contains(carte);
    }

    public void retirerCarte(Carte carte) {
        if (!main.remove(carte)) {
            throw new ActionInvalideException("La carte n'est pas dans la main de " + nom);
        }
    }

    public List<Carte> getMain() {
        return Collections.unmodifiableList(main);
    }

    public int getScore() {
        return score;
    }

    public void ajouterScore(int points) {
        if (points < 0) {
            throw new IllegalArgumentException("points");
        }
        score += points;
    }

    public void fixerScore(int score) {
        if (score < 0) {
            throw new IllegalArgumentException("score");
        }
        this.score = score;
    }

    public int getNbTactiquesJouees() {
        return nbTactiquesJouees;
    }

    public void incrementerTactiquesJouees() {
        nbTactiquesJouees++;
    }

    public void fixerTactiquesJouees(int nombre) {
        if (nombre < 0) {
            throw new IllegalArgumentException("nombre");
        }
        this.nbTactiquesJouees = nombre;
    }

    public void viderMain() {
        main.clear();
    }

    public abstract boolean estVirtuel();

    @Override
    public String toString() {
        return nom;
    }
}
