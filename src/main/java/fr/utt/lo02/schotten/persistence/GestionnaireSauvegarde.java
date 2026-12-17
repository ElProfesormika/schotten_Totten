package fr.utt.lo02.schotten.persistence;

import fr.utt.lo02.schotten.domain.Partie;
import fr.utt.lo02.schotten.exceptions.SauvegardeException;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

// Service unique de sauvegarde. La partie implémente java.io.Serializable : elle est écrite et relue par ObjectOutputStream et ObjectInputStream.
public final class GestionnaireSauvegarde {

    private static final GestionnaireSauvegarde INSTANCE = new GestionnaireSauvegarde();

    private GestionnaireSauvegarde() {
    }

    public static GestionnaireSauvegarde getInstance() {
        return INSTANCE;
    }

    public void sauvegarder(Partie partie, Path fichier) throws SauvegardeException {
        if (partie == null || fichier == null) {
            throw new SauvegardeException("Partie ou fichier manquant");
        }
        try {
            if (fichier.getParent() != null) {
                Files.createDirectories(fichier.getParent());
            }
            try (ObjectOutputStream sortie = new ObjectOutputStream(Files.newOutputStream(fichier))) {
                sortie.writeObject(partie);
            }
        } catch (IOException exception) {
            throw new SauvegardeException("Écriture impossible : " + fichier, exception);
        }
    }

    public Partie charger(Path fichier) throws SauvegardeException {
        if (fichier == null || !Files.isRegularFile(fichier)) {
            throw new SauvegardeException("Fichier introuvable : " + fichier);
        }
        try (ObjectInputStream entree = new ObjectInputStream(Files.newInputStream(fichier))) {
            Object lu = entree.readObject();
            if (!(lu instanceof Partie partie)) {
                throw new SauvegardeException("Le fichier ne contient pas une partie");
            }
            partie.verifierInvariants();
            return partie;
        } catch (SauvegardeException exception) {
            throw exception;
        } catch (IOException | ClassNotFoundException exception) {
            throw new SauvegardeException("Sauvegarde illisible", exception);
        }
    }
}
