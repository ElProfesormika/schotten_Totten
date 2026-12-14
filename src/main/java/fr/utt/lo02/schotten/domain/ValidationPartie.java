package fr.utt.lo02.schotten.domain;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class ValidationPartie {

    private ValidationPartie() {
    }

    static void verifier(Partie partie) {
        List<Joueur> joueurs = partie.getJoueurs();
        List<Borne> bornes = partie.getBornes();
        if (joueurs.size() != 2 || bornes.size() != ConfigurationPartie.NOMBRE_BORNES) {
            throw new IllegalStateException("Effectif de joueurs ou de bornes incorrect");
        }
        Set<String> vus = new HashSet<>();
        List<Carte> toutes = toutesLesCartes(partie);
        for (Carte carte : toutes) {
            if (!vus.add(carte.getId())) {
                throw new IllegalStateException("Carte dupliquée : " + carte.getId());
            }
        }
        for (Borne borne : bornes) {
            if (borne.getPosition() != bornes.indexOf(borne) + 1) {
                throw new IllegalStateException("Positions de bornes incohérentes");
            }
            int capacite = partie.getRegles().capaciteBorne(borne);
            for (Joueur joueur : joueurs) {
                if (borne.getFormation(joueur).taille() > capacite) {
                    throw new IllegalStateException("Formation trop fournie sur la borne " + borne.getPosition());
                }
            }
            if (borne.estRevendiquee() && !joueurs.contains(borne.getProprietaire())) {
                throw new IllegalStateException("Propriétaire inconnu");
            }
        }
        for (Joueur joueur : joueurs) {
            int jokers = 0;
            for (Borne borne : bornes) {
                for (Carte carte : borne.getFormation(joueur).getCartes()) {
                    if (carte instanceof CarteTactique tactique && tactique.getType() == TypeTactique.JOKER) {
                        jokers++;
                    }
                }
            }
            if (jokers > 1) {
                throw new IllegalStateException("Plus d'un Joker du côté de " + joueur.getNom());
            }
        }
    }

    private static List<Carte> toutesLesCartes(Partie partie) {
        List<Carte> toutes = new ArrayList<>();
        for (Joueur joueur : partie.getJoueurs()) {
            toutes.addAll(joueur.getMain());
        }
        for (Borne borne : partie.getBornes()) {
            for (Joueur joueur : partie.getJoueurs()) {
                toutes.addAll(borne.getFormation(joueur).getCartes());
            }
            if (borne.getColinMaillard() != null) {
                toutes.add(borne.getColinMaillard());
            }
            if (borne.getCombatDeBoue() != null) {
                toutes.add(borne.getCombatDeBoue());
            }
        }
        toutes.addAll(partie.getPiocheClan().contenuDeHautEnBas());
        toutes.addAll(partie.getPiocheTactique().contenuDeHautEnBas());
        toutes.addAll(partie.getDefausse());
        return toutes;
    }
}
