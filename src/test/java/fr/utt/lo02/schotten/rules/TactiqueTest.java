package fr.utt.lo02.schotten.rules;

import fr.utt.lo02.schotten.domain.Action;
import fr.utt.lo02.schotten.domain.Carte;
import fr.utt.lo02.schotten.domain.CarteExtension;
import fr.utt.lo02.schotten.domain.CarteTactique;
import fr.utt.lo02.schotten.domain.CatalogueCartes;
import fr.utt.lo02.schotten.domain.ConfigurationPartie;
import fr.utt.lo02.schotten.domain.ConstructeurPartie;
import fr.utt.lo02.schotten.domain.Couleur;
import fr.utt.lo02.schotten.domain.MotifRefus;
import fr.utt.lo02.schotten.domain.Partie;
import fr.utt.lo02.schotten.domain.PhaseTour;
import fr.utt.lo02.schotten.domain.ResultatAction;
import fr.utt.lo02.schotten.domain.TypeExtension;
import fr.utt.lo02.schotten.domain.TypePioche;
import fr.utt.lo02.schotten.domain.TypeTactique;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TactiqueTest {

    @Test
    void onNeJouePasUneTactiqueDePlusQueLAdversaire() {
        CarteTactique joker = CatalogueCartes.tactique(TypeTactique.JOKER, 1);
        CarteTactique espion = CatalogueCartes.tactique(TypeTactique.ESPION, 1);
        Partie bloque = baseTactique()
                .poser(0, 1, joker)
                .main(0, List.of(espion))
                .tactiquesJouees(0, 1)
                .tactiquesJouees(1, 0)
                .construire();
        assertEquals(MotifRefus.LIMITE_TACTIQUE, bloque.executerAction(Action.poser(espion, 2)).motif());

        Partie autorise = baseTactique()
                .poser(0, 1, joker)
                .main(0, List.of(espion))
                .tactiquesJouees(0, 1)
                .tactiquesJouees(1, 1)
                .construire();
        assertTrue(autorise.executerAction(Action.poser(espion, 2)).appliquee());
    }

    @Test
    void unSecondJokerSurSonCoteEstInterdit() {
        CarteTactique premier = CatalogueCartes.tactique(TypeTactique.JOKER, 1);
        CarteTactique second = CatalogueCartes.tactique(TypeTactique.JOKER, 2);
        Partie partie = baseTactique()
                .poser(0, 1, premier)
                .main(0, List.of(second))
                .tactiquesJouees(0, 1)
                .tactiquesJouees(1, 1)
                .construire();
        ResultatAction resultat = partie.executerAction(Action.poser(second, 2));
        assertEquals(MotifRefus.JOKER_DEJA_POSE, resultat.motif());
    }

    @Test
    void leCombatDeBoueExigeQuatreCartes() {
        CarteTactique boue = CatalogueCartes.tactique(TypeTactique.COMBAT_DE_BOUE, 1);
        Partie partie = baseTactique()
                .mode(0, 1, boue)
                .poser(0, 1, clan(1), clan(2), clan(3))
                .phase(PhaseTour.REVENDIQUER)
                .tactiquesJouees(0, 1)
                .construire();
        assertEquals(4, partie.getRegles().capaciteBorne(partie.getBorne(1)));
        assertEquals(MotifRefus.FORMATION_INCOMPLETE, partie.executerAction(Action.revendiquer(1, List.of())).motif());
    }

    @Test
    void colinMaillardCompareLesSommes() {
        CarteTactique colin = CatalogueCartes.tactique(TypeTactique.COLIN_MAILLARD, 1);
        Partie partie = baseTactique()
                .mode(1, 1, colin)
                .poser(0, 1, CatalogueCartes.clan(Couleur.ROUGE, 1), CatalogueCartes.clan(Couleur.ROUGE, 2), CatalogueCartes.clan(Couleur.ROUGE, 3))
                .poser(1, 1, CatalogueCartes.clan(Couleur.BLEU, 9), CatalogueCartes.clan(Couleur.VERT, 8), CatalogueCartes.clan(Couleur.JAUNE, 1))
                .ordreCompletion(0, 1, 1)
                .ordreCompletion(1, 1, 2)
                .phase(PhaseTour.REVENDIQUER)
                .joueurCourant(1)
                .tactiquesJouees(1, 1)
                .construire();
        assertTrue(partie.executerAction(Action.revendiquer(1, List.of())).appliquee());
        assertSame(partie.getJoueurs().get(1), partie.getBorne(1).getProprietaire());
    }

    @Test
    void leChasseurPiocheTroisCartesPuisEnReposeDeux() {
        CarteTactique chasseur = CatalogueCartes.tactique(TypeTactique.CHASSEUR_DE_TETE, 1);
        Carte a = clan(1);
        Carte b = clan(2);
        List<Carte> dessous = List.of(clan(4), clan(5), clan(6));
        Partie partie = baseTactique()
                .main(0, List.of(chasseur, a, b))
                .piocheClan(dessous)
                .tactiquesJouees(0, 0)
                .construire();
        ResultatAction jeu = partie.executerAction(Action.jouerRuse(chasseur, null, null, null, false,
                List.of(TypePioche.CLAN, TypePioche.CLAN, TypePioche.CLAN)));
        assertTrue(jeu.appliquee());
        assertEquals(PhaseTour.DEFAUSSER_CHASSEUR, partie.getPhase());
        assertEquals(5, partie.getJoueurCourant().getMain().size());
        ResultatAction rejet = partie.executerAction(Action.rejeterChasseur(a, b));
        assertTrue(rejet.appliquee());
        assertEquals(3, partie.getJoueurs().get(0).getMain().size());
        assertTrue(partie.getDefausse().contains(chasseur));
        List<String> fond = partie.getPiocheClan().contenuDeHautEnBas().stream().map(Carte::getId).toList();
        assertEquals(List.of(a.getId(), b.getId()), fond.subList(fond.size() - 2, fond.size()));
        assertSame(partie.getJoueurs().get(1), partie.getJoueurCourant());
    }

    @Test
    void traitreBansheeEtStrategeDeplacentLesCartesAnnoncees() {
        Carte adverse = CatalogueCartes.clan(Couleur.BLEU, 8);
        Carte mienne = CatalogueCartes.clan(Couleur.ROUGE, 4);
        CarteTactique traitre = CatalogueCartes.tactique(TypeTactique.TRAITRE, 1);
        Partie traîtrise = baseTactique()
                .poser(1, 1, adverse)
                .main(0, List.of(traitre))
                .tactiquesJouees(0, 0)
                .tactiquesJouees(1, 1)
                .piocheClan(List.of())
                .piocheTactique(List.of())
                .construire();
        assertTrue(traîtrise.executerAction(Action.jouerRuse(traitre, null, adverse.getId(), 2, false, List.of())).appliquee());
        assertTrue(traîtrise.getBorne(1).getFormation(traîtrise.getJoueurs().get(1)).getCartes().isEmpty());
        assertEquals(adverse, traîtrise.getBorne(2).getFormation(traîtrise.getJoueurs().get(0)).getCartes().get(0));

        CarteTactique banshee = CatalogueCartes.tactique(TypeTactique.BANSHEE, 1);
        Partie bansheePartie = baseTactique()
                .poser(1, 3, adverse)
                .main(0, List.of(banshee))
                .tactiquesJouees(0, 0)
                .tactiquesJouees(1, 1)
                .piocheClan(List.of())
                .piocheTactique(List.of())
                .construire();
        assertTrue(bansheePartie.executerAction(Action.jouerRuse(banshee, null, adverse.getId(), null, true, List.of())).appliquee());
        assertTrue(bansheePartie.getDefausse().contains(adverse));

        CarteTactique stratege = CatalogueCartes.tactique(TypeTactique.STRATEGE, 1);
        Partie strategePartie = baseTactique()
                .poser(0, 1, mienne)
                .main(0, List.of(stratege))
                .tactiquesJouees(0, 0)
                .tactiquesJouees(1, 1)
                .piocheClan(List.of())
                .piocheTactique(List.of())
                .construire();
        assertTrue(strategePartie.executerAction(
                Action.jouerRuse(stratege, 1, mienne.getId(), 4, false, List.of())).appliquee());
        assertTrue(strategePartie.getBorne(1).getFormation(strategePartie.getJoueurs().get(0)).getCartes().isEmpty());
        assertEquals(List.of(mienne), strategePartie.getBorne(4).getFormation(strategePartie.getJoueurs().get(0)).getCartes());
    }

    @Test
    void leTraitreNePrendPasUneCarteTactique() {
        CarteTactique espion = CatalogueCartes.tactique(TypeTactique.ESPION, 1);
        CarteTactique traitre = CatalogueCartes.tactique(TypeTactique.TRAITRE, 1);
        Partie partie = baseTactique()
                .poser(1, 1, espion)
                .main(0, List.of(traitre))
                .tactiquesJouees(0, 0)
                .tactiquesJouees(1, 1)
                .construire();
        assertFalse(partie.executerAction(Action.jouerRuse(traitre, null, espion.getId(), 2, false, List.of())).legale());
    }

    @Test
    void passerNestAutoriseQueSiAucuneCarteClanNePeutEtrePosee() {
        Partie bloquee = baseTactique()
                .main(0, List.of(CatalogueCartes.tactique(TypeTactique.BANSHEE, 1)))
                .construire();
        assertTrue(bloquee.getRegles().verifierAction(bloquee, bloquee.getJoueurCourant(), Action.passer()).valide());

        Partie libre = baseTactique()
                .main(0, List.of(clan(3)))
                .construire();
        assertEquals(MotifRefus.PASSER_INTERDIT,
                libre.getRegles().verifierAction(libre, libre.getJoueurCourant(), Action.passer()).motif());
    }

    @Test
    void lesExtensionsOntLeurEffetEtRestentOptionnelles() {
        CarteExtension elan = CatalogueCartes.extension(TypeExtension.ELAN, 1);
        Partie avecElan = partieExtension(elan).piocheClan(List.of()).construire();
        assertTrue(avecElan.executerAction(Action.jouerExtension(elan)).appliquee());
        assertEquals(PhaseTour.REVENDIQUER, avecElan.getPhase());
        assertTrue(avecElan.getDefausse().contains(elan));

        Carte reprise = CatalogueCartes.clan(Couleur.ROUGE, 4);
        CarteExtension recuperation = CatalogueCartes.extension(TypeExtension.RECUPERATION, 1);
        Partie avecRecuperation = partieExtension(recuperation)
                .defausse(List.of(reprise))
                .piocheClan(List.of())
                .construire();
        ResultatAction repriseFaite = avecRecuperation.executerAction(Action.jouerExtension(recuperation));
        assertTrue(repriseFaite.appliquee());
        assertTrue(repriseFaite.message().contains("Rouge-4"));
        assertTrue(avecRecuperation.getJoueurs().get(0).getMain().contains(reprise));

        Carte dessus = CatalogueCartes.clan(Couleur.BLEU, 1);
        Carte suivante = CatalogueCartes.clan(Couleur.BLEU, 2);
        CarteExtension trouble = CatalogueCartes.extension(TypeExtension.TROUBLE, 1);
        Partie avecTrouble = partieExtension(trouble)
                .piocheClan(List.of(dessus, suivante))
                .construire();
        ResultatAction troubleJoue = avecTrouble.executerAction(Action.jouerExtension(trouble));
        assertTrue(troubleJoue.appliquee());
        assertTrue(troubleJoue.message().contains("Bleu-1"));
        assertTrue(avecTrouble.getDefausse().contains(dessus));
        assertTrue(avecTrouble.getJoueurs().get(0).getMain().contains(suivante));

        Partie sans = new ConstructeurPartie(ConfigurationPartie.classique(), "Aline", "Bruno")
                .main(0, List.of(elan))
                .construire();
        assertFalse(sans.executerAction(Action.jouerExtension(elan)).legale());
    }

    private static ConstructeurPartie partieExtension(CarteExtension carte) {
        return new ConstructeurPartie(ConfigurationPartie.classique().avecExtensions(List.of(carte)), "Aline", "Bruno")
                .main(0, List.of(carte));
    }

    private static ConstructeurPartie baseTactique() {
        return new ConstructeurPartie(ConfigurationPartie.tactique(), "Aline", "Bruno");
    }

    private static Carte clan(int valeur) {
        return CatalogueCartes.clan(Couleur.ROUGE, valeur);
    }
}
