package fr.utt.lo02.schotten.console;

import java.util.Scanner;

/**
 * Point d'entrée du moteur en ligne de commande.
 */
public final class ApplicationConsole {

    private ApplicationConsole() {
    }

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        new MenuConsole(scanner, System.out).boucle();
    }
}
