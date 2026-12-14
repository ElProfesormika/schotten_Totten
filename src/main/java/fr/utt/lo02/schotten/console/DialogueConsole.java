package fr.utt.lo02.schotten.console;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;

final class DialogueConsole {

    private final Scanner scanner;
    private final Appendable sortie;

    DialogueConsole(Scanner scanner, Appendable sortie) {
        this.scanner = scanner;
        this.sortie = sortie;
    }

    String demanderTexte(String invite) {
        while (true) {
            inviter(invite);
            String ligne = lire().trim();
            if (!ligne.isBlank()) {
                return ligne;
            }
            ecrire("Cette réponse ne peut pas être vide.");
        }
    }

    int choisir(String titre, List<String> options) {
        if (titre != null && !titre.isBlank()) {
            ecrire(titre);
        }
        return choisir(options);
    }

    int choisir(List<String> options) {
        for (int i = 0; i < options.size(); i++) {
            ecrire("  " + (i + 1) + ". " + options.get(i));
        }
        while (true) {
            inviter("Choix : ");
            String ligne = lire().trim();
            try {
                int numero = Integer.parseInt(ligne);
                if (numero >= 1 && numero <= options.size()) {
                    return numero - 1;
                }
            } catch (NumberFormatException exception) {
                // La ligne n'est pas un numéro : on redemande.
            }
            ecrire("Entrez un numéro entre 1 et " + options.size() + ".");
        }
    }

    /**
     * @return l'index choisi, ou {@code -1} pour Retour
     */
    int choisirAvecRetour(String titre, List<String> options) {
        List<String> tout = new ArrayList<>(options);
        tout.add("Retour");
        int choix = choisir(titre, tout);
        return choix == options.size() ? -1 : choix;
    }

    String lire() {
        if (!scanner.hasNextLine()) {
            throw new NoSuchElementException();
        }
        return scanner.nextLine();
    }

    void inviter(String texte) {
        try {
            sortie.append(texte);
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    void ecrire(String texte) {
        try {
            sortie.append(texte).append(System.lineSeparator());
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }
}
