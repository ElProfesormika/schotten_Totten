package fr.utt.lo02.schotten.console;

import fr.utt.lo02.schotten.domain.Action;
import fr.utt.lo02.schotten.domain.Carte;
import fr.utt.lo02.schotten.domain.CarteExtension;
import fr.utt.lo02.schotten.domain.ChoixValeur;
import fr.utt.lo02.schotten.domain.Couleur;
import fr.utt.lo02.schotten.domain.Partie;
import fr.utt.lo02.schotten.domain.TypePioche;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

final class CommandesConsole {

    private final DialogueConsole dialogue;
    private final AffichageConsole affichage;

    CommandesConsole(DialogueConsole dialogue, AffichageConsole affichage) {
        this.dialogue = dialogue;
        this.affichage = affichage;
    }

    /**
     * @return {@code false} si l'utilisateur quitte le programme
     */
    boolean traiter(String ligne, Partie partie, Consumer<Action> jouer, Consumer<String> sauvegarder) {
        if (ligne == null) {
            return false;
        }
        String[] mots = ligne.trim().split("\\s+");
        if (mots.length == 0 || mots[0].isBlank()) {
            return true;
        }
        try {
            switch (mots[0].toLowerCase()) {
                case "quitter" -> {
                    return false;
                }
                case "aide" -> dialogue.ecrire(affichage.aide());
                case "plateau" -> {
                    if (partie != null) {
                        dialogue.ecrire(affichage.plateau(partie));
                    }
                }
                case "poser" -> exigerPartie(partie, () -> jouer.accept(Action.poser(carteMain(partie, entier(mots, 1)), entier(mots, 2))));
                case "revendiquer" -> exigerPartie(partie, () -> jouer.accept(Action.revendiquer(entier(mots, 1), declarations(mots))));
                case "passer" -> exigerPartie(partie, () -> jouer.accept(Action.passer()));
                case "piocher" -> exigerPartie(partie, () -> jouer.accept(Action.piocher(pioche(mots))));
                case "reposer" -> exigerPartie(partie, () -> jouer.accept(Action.rejeterChasseur(carteMain(partie, entier(mots, 1)), carteMain(partie, entier(mots, 2)))));
                case "extension" -> exigerPartie(partie, () -> jouer.accept(actionExtension(partie, mots)));
                case "ruse" -> exigerPartie(partie, () -> jouer.accept(actionRuse(partie, mots)));
                case "sauvegarder" -> exigerPartie(partie, () -> {
                    if (mots.length < 2) {
                        dialogue.ecrire("Usage : sauvegarder <fichier>");
                    } else {
                        sauvegarder.accept(mots[1]);
                    }
                });
                default -> dialogue.ecrire("Commande inconnue. Tapez aide.");
            }
        } catch (RuntimeException exception) {
            dialogue.ecrire(exception.getMessage() == null ? "Commande refusée." : exception.getMessage());
        }
        return true;
    }

    private Action actionRuse(Partie partie, String[] mots) {
        if (mots.length < 3) {
            throw new IllegalArgumentException("Usage : ruse <index> <effet> ...");
        }
        Carte carte = carteMain(partie, entier(mots, 1));
        String effet = mots[2].toLowerCase();
        return switch (effet) {
            case "chasseur" -> Action.jouerRuse(carte, null, null, null, false, List.of(
                    piocheMot(mots, 3), piocheMot(mots, 4), piocheMot(mots, 5)));
            case "banshee" -> Action.jouerRuse(carte, null, mots[3], null, true, List.of());
            case "traitre" -> Action.jouerRuse(carte, null, mots[3], entier(mots, 4), false, List.of());
            case "stratege" -> {
                boolean defausse = mots[4].equalsIgnoreCase("defausse");
                yield Action.jouerRuse(carte, null, mots[3], defausse ? null : entier(mots, 4), defausse, List.of());
            }
            default -> throw new IllegalArgumentException("Ruse inconnue : " + effet);
        };
    }

    private Action actionExtension(Partie partie, String[] mots) {
        Carte carte = carteMain(partie, entier(mots, 1));
        if (!(carte instanceof CarteExtension extension)) {
            throw new IllegalArgumentException("Cette carte n'est pas une extension.");
        }
        return Action.jouerExtension(extension);
    }

    private List<ChoixValeur> declarations(String[] mots) {
        List<ChoixValeur> choix = new ArrayList<>();
        for (int i = 2; i < mots.length; i++) {
            String[] couple = mots[i].split("=");
            if (couple.length != 2) {
                throw new IllegalArgumentException("Déclaration attendue : ID=COULEUR:VALEUR");
            }
            String[] valeur = couple[1].split(":");
            if (valeur.length != 2) {
                throw new IllegalArgumentException("Déclaration attendue : ID=COULEUR:VALEUR");
            }
            choix.add(new ChoixValeur(couple[0], Couleur.valueOf(valeur[0].toUpperCase()), Integer.parseInt(valeur[1])));
        }
        return choix;
    }

    private Carte carteMain(Partie partie, int indexAffiche) {
        List<Carte> main = partie.getJoueurCourant().getMain();
        if (indexAffiche < 1 || indexAffiche > main.size()) {
            throw new IllegalArgumentException("Index de carte hors de la main.");
        }
        return main.get(indexAffiche - 1);
    }

    private int entier(String[] mots, int index) {
        if (index >= mots.length) {
            throw new IllegalArgumentException("Paramètre manquant.");
        }
        return Integer.parseInt(mots[index]);
    }

    private TypePioche pioche(String[] mots) {
        if (mots.length < 2) {
            throw new IllegalArgumentException("Usage : piocher clan|tactique");
        }
        return piocheMot(mots, 1);
    }

    private TypePioche piocheMot(String[] mots, int index) {
        if (index >= mots.length) {
            throw new IllegalArgumentException("Pioche manquante.");
        }
        return switch (mots[index].toLowerCase()) {
            case "clan" -> TypePioche.CLAN;
            case "tactique" -> TypePioche.TACTIQUE;
            default -> throw new IllegalArgumentException("Pioche inconnue : " + mots[index]);
        };
    }

    private void exigerPartie(Partie partie, Runnable action) {
        if (partie == null) {
            dialogue.ecrire("Aucune partie en cours.");
            return;
        }
        action.run();
    }
}
