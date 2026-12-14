package fr.utt.lo02.schotten.console;

import fr.utt.lo02.schotten.domain.ConfigurationPartie;
import fr.utt.lo02.schotten.domain.Joueur;
import fr.utt.lo02.schotten.domain.JoueurHumain;
import fr.utt.lo02.schotten.domain.JoueurVirtuel;
import fr.utt.lo02.schotten.domain.Partie;
import fr.utt.lo02.schotten.strategy.StrategieAttaque;
import fr.utt.lo02.schotten.strategy.StrategieDefense;
import fr.utt.lo02.schotten.strategy.StrategieJeu;

import java.util.List;
import java.util.Random;

final class FabriquePartieConsole {

    private final DialogueConsole dialogue;

    FabriquePartieConsole(DialogueConsole dialogue) {
        this.dialogue = dialogue;
    }

    Partie creer() {
        Joueur premier = demanderJoueur(1);
        Joueur second = demanderJoueur(2);
        boolean tactique = dialogue.choisir("Cartes tactiques", List.of("Oui", "Non")) == 0;
        boolean extensions = dialogue.choisir("Extensions", List.of("Oui", "Non")) == 0;
        int manches = dialogue.choisir("Nombre de manches gagnantes", List.of("1", "2", "3")) + 1;
        Random random = graineChoisie();
        return Partie.nouvelle(configuration(tactique, extensions, manches), premier, second, random);
    }

    Partie creer(String nom1, String type1, String nom2, String type2,
                 boolean tactique, boolean extensions, int manches, Random random) {
        ConfigurationPartie configuration = configuration(tactique, extensions, manches);
        return Partie.nouvelle(configuration, creerJoueur(nom1, type1), creerJoueur(nom2, type2), random);
    }

    private ConfigurationPartie configuration(boolean tactique, boolean extensions, int manches) {
        if (extensions) {
            dialogue.ecrire("Aucune carte d'extension n'est décrite dans les documents : l'option n'ajoute pas de carte.");
        }
        return new ConfigurationPartie(tactique, false, manches);
    }

    private Joueur demanderJoueur(int numero) {
        String nom = dialogue.demanderTexte("Nom du joueur " + numero + " : ");
        int type = dialogue.choisir("Type du joueur " + numero, List.of("Humain", "Ordinateur"));
        if (type == 0) {
            return new JoueurHumain(nom);
        }
        int choix = dialogue.choisir("Stratégie de l'ordinateur " + numero, List.of("Attaque", "Défense"));
        StrategieJeu strategie = choix == 0 ? new StrategieAttaque() : new StrategieDefense();
        return new JoueurVirtuel(nom, strategie);
    }

    private Random graineChoisie() {
        int choix = dialogue.choisir("Graine aléatoire", List.of("Au hasard", "Fixer une graine"));
        if (choix == 0) {
            return new Random();
        }
        while (true) {
            dialogue.inviter("Graine : ");
            String texte = dialogue.lire().trim();
            try {
                return new Random(Long.parseLong(texte));
            } catch (NumberFormatException exception) {
                dialogue.ecrire("Entrez un nombre entier.");
            }
        }
    }

    private Joueur creerJoueur(String nom, String type) {
        String choix = type.trim().toLowerCase();
        if (choix.equals("humain") || choix.equals("h")) {
            return new JoueurHumain(nom);
        }
        if (estOrdinateur(choix)) {
            return new JoueurVirtuel(nom, new StrategieAttaque());
        }
        throw new IllegalArgumentException("Type de joueur inconnu : " + type + ". Choisis humain ou ordinateur.");
    }

    private static boolean estOrdinateur(String type) {
        String choix = type.trim().toLowerCase();
        return choix.equals("ordinateur") || choix.equals("ordi") || choix.equals("o") || choix.equals("virtuel");
    }
}
