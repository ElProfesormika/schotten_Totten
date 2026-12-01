package fr.utt.lo02.schotten.rules;

import fr.utt.lo02.schotten.domain.Action;
import fr.utt.lo02.schotten.domain.Carte;
import fr.utt.lo02.schotten.domain.CatalogueCartes;
import fr.utt.lo02.schotten.domain.ConfigurationPartie;
import fr.utt.lo02.schotten.domain.ConstructeurPartie;
import fr.utt.lo02.schotten.domain.Couleur;
import fr.utt.lo02.schotten.domain.EtatPartie;
import fr.utt.lo02.schotten.domain.MotifRefus;
import fr.utt.lo02.schotten.domain.Partie;
import fr.utt.lo02.schotten.domain.PhaseTour;
import fr.utt.lo02.schotten.domain.ResultatAction;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RevendicationEtVictoireTest {

    @Test
    void leDemandeurGagneLorsqueSaCombinaisonEstSuperieure() {
        Partie partie = scenario(
                List.of(clan(Couleur.ROUGE, 9), clan(Couleur.ROUGE, 8), clan(Couleur.ROUGE, 7)),
                List.of(clan(Couleur.BLEU, 9), clan(Couleur.VERT, 9), clan(Couleur.JAUNE, 9)),
                1, 2);
        ResultatAction resultat = partie.executerAction(Action.revendiquer(1, List.of()));
        assertTrue(resultat.appliquee());
        assertSame(partie.getJoueurs().get(0), partie.getBorne(1).getProprietaire());
    }

    @Test
    void leDemandeurPerdLorsqueLaCombinaisonAdverseEstSuperieure() {
        Partie partie = scenario(
                List.of(clan(Couleur.ROUGE, 4), clan(Couleur.BLEU, 5), clan(Couleur.VERT, 6)),
                List.of(clan(Couleur.ROUGE, 9), clan(Couleur.BLEU, 9), clan(Couleur.VERT, 9)),
                1, 2);
        String avant = partie.description();
        ResultatAction resultat = partie.executerAction(Action.revendiquer(1, List.of()));
        assertTrue(resultat.legale());
        assertFalse(resultat.appliquee());
        assertEquals(MotifRefus.REVENDICATION_REFUSEE, resultat.motif());
        assertEquals(avant, partie.description());
        assertNull(partie.getBorne(1).getProprietaire());
    }

    @Test
    void lEgaliteRevientACeluiQuiACompleteEnPremier() {
        List<Carte> aline = List.of(clan(Couleur.ROUGE, 9), clan(Couleur.BLEU, 2), clan(Couleur.VERT, 1));
        List<Carte> bruno = List.of(clan(Couleur.JAUNE, 9), clan(Couleur.MAUVE, 2), clan(Couleur.ORANGE, 1));
        Partie premiere = scenario(aline, bruno, 1, 2);
        assertTrue(premiere.executerAction(Action.revendiquer(1, List.of())).appliquee());

        Partie tourDeBruno = new ConstructeurPartie(ConfigurationPartie.classique(), "Aline", "Bruno")
                .poser(0, 1, aline.toArray(Carte[]::new))
                .poser(1, 1, bruno.toArray(Carte[]::new))
                .ordreCompletion(0, 1, 1)
                .ordreCompletion(1, 1, 2)
                .phase(PhaseTour.REVENDIQUER)
                .joueurCourant(1)
                .construire();
        String avant = tourDeBruno.description();
        ResultatAction refus = tourDeBruno.executerAction(Action.revendiquer(1, List.of()));
        assertFalse(refus.appliquee());
        assertEquals(avant, tourDeBruno.description());
    }

    @Test
    void laRevendicationAnticipeeReussitSiRienNePeutBattreLaSuiteCouleurMaximale() {
        Partie partie = new ConstructeurPartie(ConfigurationPartie.classique(), "Aline", "Bruno")
                .poser(0, 1, clan(Couleur.ROUGE, 9), clan(Couleur.ROUGE, 8), clan(Couleur.ROUGE, 7))
                .poser(1, 1, clan(Couleur.BLEU, 1))
                .main(1, List.of(clan(Couleur.BLEU, 2), clan(Couleur.BLEU, 4)))
                .phase(PhaseTour.REVENDIQUER)
                .construire();
        assertTrue(partie.executerAction(Action.revendiquer(1, List.of())).appliquee());
    }

    @Test
    void laRevendicationAnticipeeEchoueSiUneCarteAccessiblePeutGagner() {
        Partie partie = new ConstructeurPartie(ConfigurationPartie.classique(), "Aline", "Bruno")
                .poser(0, 1, clan(Couleur.ROUGE, 1), clan(Couleur.ROUGE, 2), clan(Couleur.ROUGE, 3))
                .poser(1, 1, clan(Couleur.BLEU, 7), clan(Couleur.BLEU, 8))
                .main(1, List.of(clan(Couleur.BLEU, 9)))
                .phase(PhaseTour.REVENDIQUER)
                .construire();
        String avant = partie.description();
        ResultatAction resultat = partie.executerAction(Action.revendiquer(1, List.of()));
        assertFalse(resultat.appliquee());
        assertEquals(avant, partie.description());
    }

    @Test
    void lesCartesDeLaMainDuDemandeurRestentAccessiblesALaPreuve() {
        Partie partie = new ConstructeurPartie(ConfigurationPartie.classique(), "Aline", "Bruno")
                .poser(0, 1, clan(Couleur.ROUGE, 1), clan(Couleur.ROUGE, 2), clan(Couleur.ROUGE, 3))
                .main(0, List.of(clan(Couleur.BLEU, 7), clan(Couleur.BLEU, 8), clan(Couleur.BLEU, 9)))
                .phase(PhaseTour.REVENDIQUER)
                .construire();
        assertFalse(partie.executerAction(Action.revendiquer(1, List.of())).appliquee());
    }

    @Test
    void uneBorneDejaAttribueeOuSansFormationRecevableEstRefusee() {
        Partie attribuee = new ConstructeurPartie(ConfigurationPartie.classique(), "Aline", "Bruno")
                .poser(0, 1, clan(Couleur.ROUGE, 9), clan(Couleur.ROUGE, 8), clan(Couleur.ROUGE, 7))
                .proprietaire(1, 0)
                .phase(PhaseTour.REVENDIQUER)
                .construire();
        String avant = attribuee.description();
        ResultatAction resultat = attribuee.executerAction(Action.revendiquer(1, List.of()));
        assertFalse(resultat.legale());
        assertEquals(MotifRefus.BORNE_REVENDIQUEE, resultat.motif());
        assertEquals(avant, attribuee.description());

        Partie vide = new ConstructeurPartie(ConfigurationPartie.classique(), "Aline", "Bruno")
                .phase(PhaseTour.REVENDIQUER)
                .construire();
        assertEquals(MotifRefus.FORMATION_INCOMPLETE,
                vide.executerAction(Action.revendiquer(4, List.of())).motif());
    }

    @Test
    void cinqBornesDisperseesDonnentLaVictoireEtBloquentLaSuite() {
        Partie partie = new ConstructeurPartie(ConfigurationPartie.classique(), "Aline", "Bruno")
                .proprietaire(1, 0)
                .proprietaire(3, 0)
                .proprietaire(5, 0)
                .proprietaire(7, 0)
                .poser(0, 9, clan(Couleur.ROUGE, 9), clan(Couleur.ROUGE, 8), clan(Couleur.ROUGE, 7))
                .phase(PhaseTour.REVENDIQUER)
                .construire();
        assertTrue(partie.executerAction(Action.revendiquer(9, List.of())).appliquee());
        assertEquals(EtatPartie.TERMINEE, partie.getEtat());
        assertSame(partie.getJoueurs().get(0), partie.getVainqueur());
        assertEquals(5, partie.getJoueurs().get(0).getScore());
        String avant = partie.description();
        ResultatAction ensuite = partie.executerAction(Action.passer());
        assertFalse(ensuite.legale());
        assertEquals(MotifRefus.PARTIE_TERMINEE, ensuite.motif());
        assertEquals(avant, partie.description());
    }

    @Test
    void troisBornesAdjacentesDonnentLaVictoire() {
        Partie partie = new ConstructeurPartie(ConfigurationPartie.classique(), "Aline", "Bruno")
                .proprietaire(4, 0)
                .proprietaire(5, 0)
                .poser(0, 6, clan(Couleur.VERT, 9), clan(Couleur.VERT, 8), clan(Couleur.VERT, 7))
                .phase(PhaseTour.REVENDIQUER)
                .construire();
        assertTrue(partie.executerAction(Action.revendiquer(6, List.of())).appliquee());
        assertTrue(partie.estTerminee());
        assertTrue(partie.getVerificateurVictoire().possedeTroisAdjacentes(partie, partie.getVainqueur()));
    }

    @Test
    void quatreBornesNonAdjacentesNeSuffisentPas() {
        Partie partie = new ConstructeurPartie(ConfigurationPartie.classique(), "Aline", "Bruno")
                .proprietaire(1, 0)
                .proprietaire(3, 0)
                .proprietaire(5, 0)
                .poser(0, 7, clan(Couleur.JAUNE, 9), clan(Couleur.JAUNE, 8), clan(Couleur.JAUNE, 7))
                .phase(PhaseTour.REVENDIQUER)
                .construire();
        assertTrue(partie.executerAction(Action.revendiquer(7, List.of())).appliquee());
        assertFalse(partie.estTerminee());
        assertEquals(4, partie.getVerificateurVictoire().nombreBornes(partie.getBornes(), partie.getJoueurs().get(0)));
    }

    @Test
    void laDeuxiemeMancheRepartApresUneVictoire() {
        Partie partie = new ConstructeurPartie(ConfigurationPartie.classique().avecManches(2), "Aline", "Bruno")
                .proprietaire(1, 0)
                .proprietaire(2, 0)
                .poser(0, 3, clan(Couleur.ROUGE, 9), clan(Couleur.ROUGE, 8), clan(Couleur.ROUGE, 7))
                .phase(PhaseTour.REVENDIQUER)
                .construire();
        assertTrue(partie.executerAction(Action.revendiquer(3, List.of())).appliquee());
        assertFalse(partie.estTerminee());
        assertEquals(2, partie.getMancheCourante());
        assertEquals(5, partie.getJoueurs().get(0).getScore());
        assertEquals(6, partie.getJoueurs().get(0).getMain().size());
        assertEquals(PhaseTour.JOUER, partie.getPhase());
    }

    private static Partie scenario(List<Carte> aline, List<Carte> bruno, int ordreAline, int ordreBruno) {
        return new ConstructeurPartie(ConfigurationPartie.classique(), "Aline", "Bruno")
                .poser(0, 1, aline.toArray(Carte[]::new))
                .poser(1, 1, bruno.toArray(Carte[]::new))
                .ordreCompletion(0, 1, ordreAline)
                .ordreCompletion(1, 1, ordreBruno)
                .phase(PhaseTour.REVENDIQUER)
                .construire();
    }

    private static Carte clan(Couleur couleur, int valeur) {
        return CatalogueCartes.clan(couleur, valeur);
    }
}
