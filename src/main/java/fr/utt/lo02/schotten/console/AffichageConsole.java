package fr.utt.lo02.schotten.console;

import fr.utt.lo02.schotten.domain.Borne;
import fr.utt.lo02.schotten.domain.Carte;
import fr.utt.lo02.schotten.domain.ChoixValeur;
import fr.utt.lo02.schotten.domain.Formation;
import fr.utt.lo02.schotten.domain.Joueur;
import fr.utt.lo02.schotten.domain.Partie;
import fr.utt.lo02.schotten.domain.PhaseTour;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Prépare le texte du plateau et des messages de la console.
 */
public final class AffichageConsole {

    public String plateau(Partie partie) {
        StringBuilder texte = new StringBuilder();
        Joueur courant = partie.getJoueurCourant();
        texte.append("Manche ").append(partie.getMancheCourante())
                .append(" — tour ").append(partie.getTour())
                .append(" — ").append(courant.getNom())
                .append(" (").append(libellePhase(partie.getPhase())).append(")\n");
        for (Joueur joueur : partie.getJoueurs()) {
            texte.append(joueur.getNom()).append(" : ")
                    .append(partie.getArbitre().nombreBornes(partie.getBornes(), joueur))
                    .append(" borne(s), ").append(joueur.getScore()).append(" point(s)");
            if (joueur.estVirtuel()) {
                texte.append(" [").append(Partie.nomStrategie(joueur)).append(']');
            }
            texte.append('\n');
        }
        for (Borne borne : partie.getBornes()) {
            texte.append(ligneBorne(partie, borne)).append('\n');
        }
        texte.append("Pioche clan : ").append(partie.getPiocheClan().nombreCartesRestantes());
        if (partie.getConfiguration().isVarianteTactique()) {
            texte.append(" | Pioche tactique : ").append(partie.getPiocheTactique().nombreCartesRestantes());
        }
        texte.append(" | Défausse : ").append(partie.getDefausse().size()).append('\n');
        return texte.toString();
    }

    /**
     * Bandeau affiché quand une manche ou la partie se termine.
     * Les tableaux sont indexés comme {@link Partie#getJoueurs()}.
     */
    public String annonceVainqueur(String evenement, Joueur vainqueur, List<Joueur> joueurs,
                                   int[] manches, int[] scores, int[] bornes) {
        String separateur = "========================================";
        StringBuilder texte = new StringBuilder();
        texte.append('\n').append(separateur).append('\n').append('\n');
        texte.append("           ").append(evenement).append('\n').append('\n');
        texte.append("           VAINQUEUR\n");
        texte.append("           ").append(vainqueur.getNom().toUpperCase(Locale.FRENCH)).append('\n').append('\n');
        for (int i = 0; i < joueurs.size(); i++) {
            Joueur joueur = joueurs.get(i);
            texte.append("  ").append(joueur.getNom());
            if (joueur == vainqueur) {
                texte.append("  (vainqueur)");
            }
            texte.append('\n');
            texte.append("    ").append(accord(manches[i], "manche gagnée", "manches gagnées"));
            texte.append("    ").append(accord(scores[i], "point", "points"));
            texte.append("    ").append(accord(bornes[i], "borne", "bornes"));
            texte.append('\n');
        }
        texte.append('\n').append(separateur).append('\n');
        return texte.toString();
    }

    public String main(Joueur joueur) {
        StringBuilder texte = new StringBuilder("Main de ");
        texte.append(joueur.getNom()).append(" :\n");
        int index = 1;
        for (Carte carte : joueur.getMain()) {
            texte.append("  ").append(index++).append(". ").append(carte.libelle())
                    .append(" [").append(carte.getId()).append("]\n");
        }
        if (joueur.getMain().isEmpty()) {
            texte.append("  (vide)\n");
        }
        return texte.toString();
    }

    public String aide() {
        return """
                Chaque choix se fait par un numéro.
                Hors partie : 1 nouvelle partie, 2 charger, 3 quitter.
                Pendant la partie, le menu propose uniquement les actions possibles.
                """;
    }

    private String ligneBorne(Partie partie, Borne borne) {
        StringBuilder ligne = new StringBuilder();
        ligne.append("Borne ").append(borne.getPosition()).append(" ");
        if (borne.estRevendiquee()) {
            ligne.append("<< ").append(borne.getProprietaire().getNom()).append(" >> ");
        }
        if (borne.getColinMaillard() != null) {
            ligne.append("[Colin-Maillard] ");
        }
        if (borne.getCombatDeBoue() != null) {
            ligne.append("[Combat de boue] ");
        }
        ligne.append(partie.getJoueurs().get(0).getNom()).append(' ')
                .append(cartes(borne.getFormation(partie.getJoueurs().get(0))));
        ligne.append(" | ");
        ligne.append(partie.getJoueurs().get(1).getNom()).append(' ')
                .append(cartes(borne.getFormation(partie.getJoueurs().get(1))));
        return ligne.toString();
    }

    private String cartes(Formation formation) {
        if (formation.taille() == 0) {
            return "[]";
        }
        StringBuilder texte = new StringBuilder("[");
        boolean premier = true;
        for (Carte carte : formation.getCartes()) {
            if (!premier) {
                texte.append(", ");
            }
            premier = false;
            ChoixValeur choix = formation.getResolutions().get(carte.getId());
            texte.append(carte.libelle());
            if (choix != null) {
                texte.append('(').append(choix.couleur().libelle()).append('-').append(choix.valeur()).append(')');
            }
        }
        texte.append(']');
        return texte.toString();
    }

    private static String accord(int nombre, String singulier, String pluriel) {
        return nombre + " " + (nombre == 1 ? singulier : pluriel);
    }

    private String libellePhase(PhaseTour phase) {
        return switch (phase) {
            case JOUER -> "poser une carte";
            case REVENDIQUER -> "revendiquer ou passer";
            case PIOCHER -> "choisir une pioche";
            case DEFAUSSER_CHASSEUR -> "reposer deux cartes";
            case TERMINEE -> "terminée";
        };
    }

    static List<String> libellesBornes(List<Integer> bornes) {
        List<String> libelles = new ArrayList<>();
        for (int borne : bornes) {
            libelles.add("Borne " + borne);
        }
        return libelles;
    }
}
