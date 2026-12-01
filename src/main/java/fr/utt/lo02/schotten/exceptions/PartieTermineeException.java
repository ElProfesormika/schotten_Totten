package fr.utt.lo02.schotten.exceptions;

/**
 * Action de jeu demandée alors que la rencontre est déjà terminée,
 * lorsque l'appelant a ignoré le résultat structuré.
 */
public class PartieTermineeException extends RuntimeException {

    public PartieTermineeException(String message) {
        super(message);
    }
}
