package fr.utt.lo02.schotten.persistence;

import fr.utt.lo02.schotten.domain.Action;
import fr.utt.lo02.schotten.domain.CatalogueCartes;
import fr.utt.lo02.schotten.domain.ConfigurationPartie;
import fr.utt.lo02.schotten.domain.JoueurHumain;
import fr.utt.lo02.schotten.domain.JoueurVirtuel;
import fr.utt.lo02.schotten.domain.Partie;
import fr.utt.lo02.schotten.exceptions.SauvegardeException;
import fr.utt.lo02.schotten.strategy.StrategieAttaque;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SauvegardeTest {

    @TempDir
    Path dossier;

    @Test
    void sauvegarderPuisChargerRestaureLEtat() throws Exception {
        Partie partie = Partie.nouvelle(ConfigurationPartie.classique(),
                new JoueurHumain("Aline"),
                new JoueurVirtuel("Ordi", new StrategieAttaque()),
                new Random(5));
        partie.executerAction(Action.poser(partie.getJoueurCourant().getMain().get(0), 2));
        partie.executerAction(Action.passer());
        Path fichier = dossier.resolve("partie.json");

        GestionnaireSauvegarde.getInstance().sauvegarder(partie, fichier);
        Partie chargee = GestionnaireSauvegarde.getInstance().charger(fichier);

        assertEquals(partie.description(), chargee.description());
        assertEquals(1, chargee.getIndexJoueurCourant());
        assertEquals("StrategieAttaque", Partie.nomStrategie(chargee.getJoueurs().get(1)));
        chargee.verifierInvariants();
    }

    @Test
    void laVarianteTactiqueConserveLOrdreDesPioches() throws Exception {
        Partie partie = Partie.nouvelle(ConfigurationPartie.tactique(),
                new JoueurHumain("Aline"), new JoueurHumain("Bruno"), new Random(9));
        Path fichier = dossier.resolve("tactique.json");
        GestionnaireSauvegarde.getInstance().sauvegarder(partie, fichier);
        Partie chargee = GestionnaireSauvegarde.getInstance().charger(fichier);
        assertEquals(partie.description(), chargee.description());
    }

    @Test
    void unePartieAvecExtensionsSeRecharge() throws Exception {
        ConfigurationPartie configuration = new ConfigurationPartie(false, true, 1, CatalogueCartes.paquetExtension());
        Partie partie = Partie.nouvelle(configuration,
                new JoueurHumain("Aline"), new JoueurHumain("Bruno"), new Random(3));
        Path fichier = dossier.resolve("extensions.json");
        GestionnaireSauvegarde.getInstance().sauvegarder(partie, fichier);
        Partie chargee = GestionnaireSauvegarde.getInstance().charger(fichier);
        assertEquals(partie.description(), chargee.description());
        assertEquals(3, chargee.getConfiguration().getCartesExtension().size());
    }

    @Test
    void unFichierAbsentOuInvalideEstRefuse() throws Exception {
        assertThrows(SauvegardeException.class,
                () -> GestionnaireSauvegarde.getInstance().charger(dossier.resolve("absent.json")));
        Path illisible = dossier.resolve("mauvais.json");
        Files.writeString(illisible, "{");
        assertThrows(SauvegardeException.class, () -> GestionnaireSauvegarde.getInstance().charger(illisible));
        Files.writeString(illisible, "{}");
        assertThrows(SauvegardeException.class, () -> GestionnaireSauvegarde.getInstance().charger(illisible));
    }

    @Test
    void leGestionnaireEstUnique() {
        assertSame(GestionnaireSauvegarde.getInstance(), GestionnaireSauvegarde.getInstance());
        assertTrue(GestionnaireSauvegarde.getInstance() instanceof GestionnaireSauvegarde);
    }
}
