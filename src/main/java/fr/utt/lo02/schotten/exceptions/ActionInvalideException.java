package fr.utt.lo02.schotten.exceptions;

// Précondition interne violée. Un coup illégal renvoie un résultat, pas cette exception.
public class ActionInvalideException extends RuntimeException {

    public ActionInvalideException(String message) {
        super(message);
    }
}
