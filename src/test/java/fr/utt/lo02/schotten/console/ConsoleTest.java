package fr.utt.lo02.schotten.console;

import fr.utt.lo02.schotten.domain.JoueurHumain;
import fr.utt.lo02.schotten.domain.PhaseTour;
import org.junit.jupiter.api.Test;

import java.util.List;

import java.io.StringReader;
import java.util.Random;
import java.util.Scanner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConsoleTest {

    @Test
    void laConsoleTransmetLaPoseEtLePassageAuMoteur() {
        StringBuilder sortie = new StringBuilder();
        MenuConsole menu = new MenuConsole(new Scanner(new StringReader("")), sortie);
        menu.demarrer("Aline", "humain", "Bruno", "humain", false, false, 1, new Random(1));

        assertTrue(menu.traiter("poser 1 1"));
        assertEquals(PhaseTour.REVENDIQUER, menu.getPartie().getPhase());
        assertEquals(5, menu.getPartie().getJoueurs().get(0).getMain().size());

        assertTrue(menu.traiter("passer"));
        assertEquals(PhaseTour.JOUER, menu.getPartie().getPhase());
        assertEquals(1, menu.getPartie().getIndexJoueurCourant());
        assertTrue(sortie.toString().contains("Borne") || sortie.toString().contains("Partie démarrée"));
    }

    @Test
    void lesChoixSeFontParNumero() {
        String script = String.join("\n",
                "nouvelle",
                "3",
                "");
        StringBuilder sortie = new StringBuilder();
        MenuConsole menu = new MenuConsole(new Scanner(new StringReader(script)), sortie);
        menu.boucle();

        assertTrue(sortie.toString().contains("1. Nouvelle partie"));
        assertTrue(sortie.toString().contains("2. Charger une partie"));
        assertTrue(sortie.toString().contains("3. Quitter"));
        assertTrue(sortie.toString().contains("Entrez un numéro entre 1 et 3."));
        assertEquals(null, menu.getPartie());
    }

    @Test
    void uneNouvellePartieSeJoueAuClavierNumerote() {
        String script = String.join("\n",
                "1",
                "Aline",
                "1",
                "Bruno",
                "1",
                "2",
                "2",
                "1",
                "1",
                "1",
                "1",
                "1",
                "2",
                "3",
                "");
        StringBuilder sortie = new StringBuilder();
        MenuConsole menu = new MenuConsole(new Scanner(new StringReader(script)), sortie);
        menu.boucle();

        String texte = sortie.toString();
        assertTrue(texte.contains("1. Humain"));
        assertTrue(texte.contains("2. Ordinateur"));
        assertTrue(texte.contains("1. Oui"));
        assertTrue(texte.contains("2. Non"));
        assertTrue(texte.contains("Partie démarrée."));
        assertTrue(texte.contains("1. Poser une carte"));
        assertTrue(texte.contains("1. Revendiquer une borne"));
        assertTrue(texte.contains("2. Passer"));
        assertEquals(PhaseTour.JOUER, menu.getPartie().getPhase());
        assertEquals(1, menu.getPartie().getIndexJoueurCourant());
        assertEquals(6, menu.getPartie().getJoueurs().get(0).getMain().size());
        assertEquals(1, menu.getPartie().getBorne(1).getFormation(menu.getPartie().getJoueurs().get(0)).taille());
    }

    @Test
    void leJournalVirtuelNeParleDeRevendicationQueLorsquelleALieu() {
        StringBuilder sortie = new StringBuilder();
        MenuConsole menu = new MenuConsole(new Scanner(new StringReader("\n3\n")), sortie);
        menu.demarrer("a", "ordinateur", "h", "ordinateur", false, false, 1, new Random(1));
        menu.boucle();

        String texte = sortie.toString();
        assertTrue(texte.contains("Tour 1 — a"));
        assertTrue(texte.contains("revendique la borne"));
        assertFalse(texte.contains("Fin des revendications"));
        assertFalse(texte.contains("Victoire de la rencontre"));
        assertTrue(texte.contains("VAINQUEUR"));
    }

    @Test
    void leVainqueurEstAfficheEnBandeau() {
        JoueurHumain aline = new JoueurHumain("Aline");
        JoueurHumain bruno = new JoueurHumain("Bruno");
        String texte = new AffichageConsole().annonceVainqueur(
                "FIN DE LA PARTIE",
                aline,
                List.of(aline, bruno),
                new int[] {1, 0},
                new int[] {5, 2},
                new int[] {5, 2});

        assertTrue(texte.contains("FIN DE LA PARTIE"));
        assertTrue(texte.contains("VAINQUEUR"));
        assertTrue(texte.contains("ALINE"));
        assertTrue(texte.contains("Aline  (vainqueur)"));
        assertTrue(texte.contains("1 manche gagnée"));
        assertTrue(texte.contains("0 manches gagnées"));
        assertTrue(texte.contains("5 points"));
        assertTrue(texte.contains("2 bornes"));
    }
}
