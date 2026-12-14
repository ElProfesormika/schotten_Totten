package fr.utt.lo02.schotten.persistence;

import fr.utt.lo02.schotten.domain.Partie;
import fr.utt.lo02.schotten.exceptions.SauvegardeException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Gère l'enregistrement et la reprise des parties. Le fichier JSON
 * repère les cartes par leur identifiant.
 */
public final class GestionnaireSauvegarde {

    private static final GestionnaireSauvegarde INSTANCE = new GestionnaireSauvegarde();
    private final FormatSauvegarde format = new FormatSauvegarde();

    private GestionnaireSauvegarde() {
    }

    public static GestionnaireSauvegarde getInstance() {
        return INSTANCE;
    }

    public void sauvegarder(Partie partie, Path fichier) throws SauvegardeException {
        if (partie == null || fichier == null) {
            throw new SauvegardeException("Partie ou fichier manquant");
        }
        String texte = Json.ecrire(format.versJson(partie));
        try {
            if (fichier.getParent() != null) {
                Files.createDirectories(fichier.getParent());
            }
            Files.writeString(fichier, texte);
        } catch (IOException exception) {
            throw new SauvegardeException("Écriture impossible : " + fichier, exception);
        }
    }

    public Partie charger(Path fichier) throws SauvegardeException {
        if (fichier == null || !Files.isRegularFile(fichier)) {
            throw new SauvegardeException("Fichier introuvable : " + fichier);
        }
        String texte;
        try {
            texte = Files.readString(fichier);
        } catch (IOException exception) {
            throw new SauvegardeException("Lecture impossible : " + fichier, exception);
        }
        Object lu;
        try {
            lu = Json.lire(texte);
        } catch (RuntimeException exception) {
            throw new SauvegardeException("Sauvegarde illisible", exception);
        }
        try {
            return format.depuisJson(Json.objet(lu));
        } catch (SauvegardeException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new SauvegardeException("Sauvegarde incohérente : " + exception.getMessage(), exception);
        }
    }
}
