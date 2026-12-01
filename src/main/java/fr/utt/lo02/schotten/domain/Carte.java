package fr.utt.lo02.schotten.domain;

import java.util.Objects;

/**
 * Carte jouable. L'identité est l'identifiant stable, partagé par la
 * sauvegarde et les effets. Deux instances de même identifiant représentent
 * la même carte du paquet.
 */
public abstract class Carte {

    private final String id;

    protected Carte(String id) {
        this.id = Objects.requireNonNull(id, "id");
    }

    public final String getId() {
        return id;
    }

    public abstract String libelle();

    @Override
    public final boolean equals(Object autre) {
        return autre instanceof Carte carte && id.equals(carte.id);
    }

    @Override
    public final int hashCode() {
        return id.hashCode();
    }

    @Override
    public final String toString() {
        return libelle();
    }
}
