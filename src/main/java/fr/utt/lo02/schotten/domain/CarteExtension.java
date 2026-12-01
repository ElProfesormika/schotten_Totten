package fr.utt.lo02.schotten.domain;

/**
 * Carte d'extension conçue pour le projet.
 *
 * <p>Aucun texte de carte d'extension ne figure dans les documents du dépôt.
 * Cette classe est le point d'ajout : une sous-classe fournit son effet.
 * Le moteur retire la carte de la main, la place dans la défausse, appelle
 * {@link #appliquerEffet}, puis passe à l'étape de pioche. L'effet ne doit
 * pas rappeler {@code Partie.executerAction}.
 */
public abstract class CarteExtension extends Carte {

    private final String typeExtension;

    protected CarteExtension(String id, String typeExtension) {
        super(id);
        if (typeExtension == null || typeExtension.isBlank()) {
            throw new IllegalArgumentException("typeExtension");
        }
        this.typeExtension = typeExtension;
    }

    public final String getTypeExtension() {
        return typeExtension;
    }

    /**
     * Applique l'effet spécifique après le retrait de la main.
     * L'implémentation par défaut ne change rien : elle existe pour les
     * cartes dont le texte n'est pas encore fixé.
     */
    public void appliquerEffet(Partie partie, Action action) {
        // Point d'extension volontairement sans règle inventée.
    }

    @Override
    public String libelle() {
        return "Extension " + typeExtension;
    }
}
