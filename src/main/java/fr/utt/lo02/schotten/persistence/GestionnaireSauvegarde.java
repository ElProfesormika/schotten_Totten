package fr.utt.lo02.schotten.persistence;

import fr.utt.lo02.schotten.domain.Borne;
import fr.utt.lo02.schotten.domain.Carte;
import fr.utt.lo02.schotten.domain.CarteExtension;
import fr.utt.lo02.schotten.domain.Joueur;
import fr.utt.lo02.schotten.domain.Partie;
import fr.utt.lo02.schotten.exceptions.SauvegardeException;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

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
        refuserExtension(partie);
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

    private void refuserExtension(Partie partie) throws SauvegardeException {
        List<Carte> cartes = new ArrayList<>();
        for (Joueur joueur : partie.getJoueurs()) {
            cartes.addAll(joueur.getMain());
        }
        cartes.addAll(partie.getPiocheClan().contenuDeHautEnBas());
        cartes.addAll(partie.getPiocheTactique().contenuDeHautEnBas());
        cartes.addAll(partie.getDefausse());
        cartes.addAll(partie.getConfiguration().getCartesExtension());
        for (Borne borne : partie.getBornes()) {
            if (borne.getColinMaillard() != null) {
                cartes.add(borne.getColinMaillard());
            }
            if (borne.getCombatDeBoue() != null) {
                cartes.add(borne.getCombatDeBoue());
            }
            for (Joueur joueur : partie.getJoueurs()) {
                cartes.addAll(borne.getFormation(joueur).getCartes());
            }
        }
        for (Carte carte : cartes) {
            if (carte instanceof CarteExtension) {
                throw new SauvegardeException(
                        "La sauvegarde d'une carte d'extension est refusée : son effet n'est pas fixé par les documents.");
            }
        }
    }
}
