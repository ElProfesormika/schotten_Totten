package fr.utt.lo02.schotten.domain;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PoseEtTourTest {

    @Test
    void poserUneCarteDeLaMainLaDeplaceVersLaFormation() {
        Partie partie = partieClassique();
        Joueur courant = partie.getJoueurCourant();
        Carte carte = courant.getMain().get(0);
        List<String> avantAdversaire = ids(partie.getAdversaire(courant).getMain());

        ResultatAction resultat = partie.executerAction(Action.poser(carte, 3));

        assertTrue(resultat.appliquee());
        assertFalse(courant.possedeCarte(carte));
        assertEquals(5, courant.getMain().size());
        assertEquals(List.of(carte), partie.getBorne(3).getFormation(courant).getCartes());
        assertEquals(PhaseTour.REVENDIQUER, partie.getPhase());
        assertSame(courant, partie.getJoueurCourant());
        assertEquals(avantAdversaire, ids(partie.getAdversaire(courant).getMain()));
    }

    @Test
    void uneCarteAbsenteNeChangePasLEtat() {
        Partie partie = partieClassique();
        Carte absente = partie.getPiocheClan().contenuDeHautEnBas().get(0);
        String avant = partie.description();

        ResultatAction resultat = partie.executerAction(Action.poser(absente, 1));

        assertFalse(resultat.legale());
        assertEquals(MotifRefus.CARTE_ABSENTE, resultat.motif());
        assertEquals(avant, partie.description());
    }

    @Test
    void lAutreJoueurNePeutPasAgirPendantCeTour() {
        Partie partie = partieClassique();
        Joueur autre = partie.getAdversaire(partie.getJoueurCourant());
        Carte carte = autre.getMain().get(0);

        ResultatValidation validation = partie.getRegles().verifierAction(partie, autre, Action.poser(carte, 1));

        assertFalse(validation.valide());
        assertEquals(MotifRefus.MAUVAIS_JOUEUR, validation.motif());
    }

    @Test
    void laQuatriemeCarteEstRefuseeEtLaBorneRevendiqueeAussi() {
        CarteClan[] rouges = clans(Couleur.ROUGE);
        Partie pleine = new ConstructeurPartie(ConfigurationPartie.classique(), "Aline", "Bruno")
                .main(0, List.of(rouges[0]))
                .main(1, List.of(clans(Couleur.BLEU)[0]))
                .poser(0, 1, rouges[1], rouges[2], rouges[3])
                .poser(0, 2, rouges[4])
                .proprietaire(2, 0)
                .phase(PhaseTour.JOUER)
                .carteJouee(false)
                .construire();
        String avant = pleine.description();

        ResultatAction trop = pleine.executerAction(Action.poser(rouges[0], 1));
        assertFalse(trop.legale());
        assertEquals(MotifRefus.FORMATION_COMPLETE, trop.motif());
        assertEquals(avant, pleine.description());

        ResultatAction revendiquee = pleine.executerAction(Action.poser(rouges[0], 2));
        assertFalse(revendiquee.legale());
        assertEquals(MotifRefus.BORNE_REVENDIQUEE, revendiquee.motif());
        assertEquals(avant, pleine.description());
    }

    @Test
    void leTourPosePuisRevendiquePuisPiochePuisChangeDeJoueur() {
        Partie partie = partieClassique();
        Joueur premier = partie.getJoueurCourant();
        partie.executerAction(Action.poser(premier.getMain().get(0), 1));
        assertEquals(PhaseTour.REVENDIQUER, partie.getPhase());
        assertSame(premier, partie.getJoueurCourant());

        ResultatAction fin = partie.executerAction(Action.passer());

        assertTrue(fin.appliquee());
        assertEquals(6, premier.getMain().size());
        assertSame(partie.getJoueurs().get(1), partie.getJoueurCourant());
        assertEquals(PhaseTour.JOUER, partie.getPhase());
        assertEquals(41, partie.getPiocheClan().nombreCartesRestantes());
    }

    @Test
    void unePiocheVideLaisseContinuerSansCarte() {
        Carte aJouer = CatalogueCartes.clan(Couleur.ROUGE, 1);
        Carte autre = CatalogueCartes.clan(Couleur.BLEU, 1);
        Partie partie = new ConstructeurPartie(ConfigurationPartie.classique(), "Aline", "Bruno")
                .main(0, List.of(aJouer))
                .main(1, List.of(autre))
                .piocheClan(List.of())
                .construire();

        assertTrue(partie.executerAction(Action.poser(aJouer, 4)).appliquee());
        ResultatAction fin = partie.executerAction(Action.passer());

        assertTrue(fin.appliquee());
        assertTrue(fin.message().toLowerCase().contains("vide") || partie.getJoueurCourant() == partie.getJoueurs().get(1));
        assertEquals(0, partie.getJoueurs().get(0).getMain().size());
        assertSame(partie.getJoueurs().get(1), partie.getJoueurCourant());
        partie.verifierInvariants();
    }

    private static Partie partieClassique() {
        return Partie.nouvelle(ConfigurationPartie.classique(),
                new JoueurHumain("Aline"), new JoueurHumain("Bruno"), new Random(3));
    }

    private static List<String> ids(List<Carte> cartes) {
        return cartes.stream().map(Carte::getId).toList();
    }

    private static CarteClan[] clans(Couleur couleur) {
        CarteClan[] cartes = new CarteClan[9];
        for (int valeur = 1; valeur <= 9; valeur++) {
            cartes[valeur - 1] = CatalogueCartes.clan(couleur, valeur);
        }
        return cartes;
    }

}
