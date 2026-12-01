package fr.utt.lo02.schotten.exceptions;

/**
 * Fichier absent, illisible ou incompatible avec les invariants d'une partie.
 */
public class SauvegardeException extends Exception {

    public SauvegardeException(String message) {
        super(message);
    }

    public SauvegardeException(String message, Throwable cause) {
        super(message, cause);
    }
}
