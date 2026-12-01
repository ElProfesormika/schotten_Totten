package fr.utt.lo02.schotten.domain;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CreationPartieTest {

    @Test
    void partieClassiqueRespecteLesInvariantsDeDonne() {
        Partie partie = Partie.nouvelle(ConfigurationPartie.classique(),
                new JoueurHumain("Aline"), new JoueurHumain("Bruno"), new Random(4));

        assertEquals(2, partie.getJoueurs().size());
        assertEquals(9, partie.getBornes().size());
        assertFalse(partie.getPiocheClan().estVide());
        assertTrue(partie.getPiocheTactique().estVide());
        assertEquals(6, partie.getJoueurs().get(0).getMain().size());
        assertEquals(6, partie.getJoueurs().get(1).getMain().size());
        assertEquals(42, partie.getPiocheClan().nombreCartesRestantes());
        assertEquals(EtatPartie.EN_COURS, partie.getEtat());
        assertEquals(PhaseTour.JOUER, partie.getPhase());

        Set<String> ids = new HashSet<>();
        for (Joueur joueur : partie.getJoueurs()) {
            for (Carte carte : joueur.getMain()) {
                assertTrue(carte instanceof CarteClan);
                assertTrue(ids.add(carte.getId()));
            }
        }
        for (Carte carte : partie.getPiocheClan().contenuDeHautEnBas()) {
            assertTrue(ids.add(carte.getId()));
        }
        assertEquals(54, ids.size());
        partie.verifierInvariants();
    }

    @Test
    void varianteTactiqueDistribueSeptCartesClanEtUnePiocheTactique() {
        Partie partie = Partie.nouvelle(ConfigurationPartie.tactique(),
                new JoueurHumain("Aline"), new JoueurHumain("Bruno"), new Random(4));

        assertEquals(7, partie.getJoueurs().get(0).getMain().size());
        assertEquals(7, partie.getJoueurs().get(1).getMain().size());
        assertEquals(40, partie.getPiocheClan().nombreCartesRestantes());
        assertEquals(10, partie.getPiocheTactique().nombreCartesRestantes());
        partie.verifierInvariants();
    }

    @Test
    void laMemeGraineProduitLaMemeDonne() {
        Partie une = Partie.nouvelle(ConfigurationPartie.classique(),
                new JoueurHumain("Aline"), new JoueurHumain("Bruno"), new Random(12));
        Partie deux = Partie.nouvelle(ConfigurationPartie.classique(),
                new JoueurHumain("Aline"), new JoueurHumain("Bruno"), new Random(12));
        assertEquals(ids(une.getJoueurs().get(0).getMain()), ids(deux.getJoueurs().get(0).getMain()));
        assertEquals(ids(une.getPiocheClan().contenuDeHautEnBas()), ids(deux.getPiocheClan().contenuDeHautEnBas()));
    }

    @Test
    void unePiocheVideNeLevePasDexception() {
        Pioche pioche = new Pioche();
        assertTrue(pioche.estVide());
        assertTrue(pioche.piocher().isEmpty());
    }

    private static List<String> ids(List<Carte> cartes) {
        return cartes.stream().map(Carte::getId).toList();
    }
}
