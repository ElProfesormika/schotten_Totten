package fr.utt.lo02.schotten.strategy;

import fr.utt.lo02.schotten.domain.Action;
import fr.utt.lo02.schotten.domain.Carte;
import fr.utt.lo02.schotten.domain.ConfigurationPartie;
import fr.utt.lo02.schotten.domain.JoueurHumain;
import fr.utt.lo02.schotten.domain.JoueurVirtuel;
import fr.utt.lo02.schotten.domain.Partie;
import fr.utt.lo02.schotten.domain.PhaseTour;
import fr.utt.lo02.schotten.domain.ResultatAction;
import org.junit.jupiter.api.Test;

import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StrategieTest {

    @Test
    void leJoueurVirtuelDelegueASaStrategie() {
        AtomicInteger appels = new AtomicInteger();
        StrategieJeu strategie = (partie, joueur) -> {
            appels.incrementAndGet();
            return Action.passer();
        };
        JoueurVirtuel ordi = new JoueurVirtuel("Ordi", strategie);
        Partie partie = Partie.nouvelle(ConfigurationPartie.classique(), ordi, new JoueurHumain("Aline"), new Random(1));

        ordi.choisirAction(partie);

        assertEquals(1, appels.get());
    }

    @Test
    void lesDeuxStrategiesRenvoientUneActionLegale() {
        assertTrue(actionLegale(new StrategieAttaque()));
        assertTrue(actionLegale(new StrategieDefense()));
    }

    @Test
    void laStrategiePeutEtreRemplacee() {
        JoueurVirtuel ordi = new JoueurVirtuel("Ordi", new StrategieAttaque());
        ordi.changerStrategie(new StrategieDefense());
        assertInstanceOf(StrategieDefense.class, ordi.getStrategie());
    }

    @Test
    void uneActionIllegaleEstRemplaceeSansCorrompreLaPartie() {
        StrategieJeu mauvaise = (partie, joueur) -> Action.poser(
                partie.getPiocheClan().contenuDeHautEnBas().get(0), 1);
        JoueurVirtuel ordi = new JoueurVirtuel("Ordi", mauvaise);
        Partie partie = Partie.nouvelle(ConfigurationPartie.classique(), ordi, new JoueurHumain("Aline"), new Random(2));
        Carte horsMain = partie.getPiocheClan().contenuDeHautEnBas().get(0);

        ResultatAction resultat = partie.jouerCoupVirtuel();

        assertTrue(resultat.legale());
        assertTrue(resultat.appliquee());
        assertEquals(5, ordi.getMain().size());
        assertEquals(PhaseTour.REVENDIQUER, partie.getPhase());
        assertTrue(partie.getBorne(1).getFormation(ordi).getCartes().stream().noneMatch(horsMain::equals)
                || ordi.getMain().stream().noneMatch(horsMain::equals));
        assertTrue(partie.getPiocheClan().contenuDeHautEnBas().contains(horsMain)
                || partie.getJoueurs().get(1).getMain().contains(horsMain));
        partie.verifierInvariants();
    }

    @Test
    void unePartieOrdinateurContreOrdinateurSeTermine() {
        Partie partie = Partie.nouvelle(ConfigurationPartie.classique(),
                new JoueurVirtuel("Nord", new StrategieAttaque()),
                new JoueurVirtuel("Sud", new StrategieDefense()),
                new Random(8));
        int securite = 0;
        while (!partie.estTerminee() && securite < 700) {
            ResultatAction resultat = partie.jouerCoupVirtuel();
            assertTrue(resultat.legale(), resultat.message());
            securite++;
        }
        assertTrue(partie.estTerminee(), "phase=" + partie.getPhase() + " tour=" + partie.getTour());
        assertTrue(partie.getVainqueur() == partie.getJoueurs().get(0)
                || partie.getVainqueur() == partie.getJoueurs().get(1));
        partie.verifierInvariants();
    }

    private static boolean actionLegale(StrategieJeu strategie) {
        JoueurVirtuel ordi = new JoueurVirtuel("Ordi", strategie);
        Partie partie = Partie.nouvelle(ConfigurationPartie.classique(), ordi, new JoueurHumain("Aline"), new Random(1));
        Action action = ordi.choisirAction(partie);
        return partie.getRegles().verifierAction(partie, ordi, action).valide();
    }
}
