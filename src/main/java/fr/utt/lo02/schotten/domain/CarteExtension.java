package fr.utt.lo02.schotten.domain;

// Point d'ajout d'une extension. Aucun texte de carte n'est fourni : l'effet par défaut ne fait rien.
public abstract class CarteExtension extends Carte {

    private static final long serialVersionUID = 1L;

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

    // Applique l'effet spécifique après le retrait de la main. L'implémentation par défaut ne change rien : elle existe pour les cartes dont le texte n'est pas encore fixé.
    public void appliquerEffet(Partie partie, Action action) {
        // Point d'extension volontairement sans règle inventée.
    }

    @Override
    public String libelle() {
        return "Extension " + typeExtension;
    }
}
