package fr.utt.lo02.schotten.exceptions;

/**
 * Une opération interne a été appelée hors de ses préconditions
 * (carte absente, capacité dépassée après validation, etc.).
 * Les refus de règle courants sont renvoyés par un résultat, pas par cette exception.
 */
public class ActionInvalideException extends RuntimeException {

    public ActionInvalideException(String message) {
        super(message);
    }
}
