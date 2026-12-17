package fr.utt.lo02.schotten.domain;

// Six couleurs de cartes Clan. Jaune et orange complètent le livret : voir TODO_RULES.md.
public enum Couleur {
    ROUGE,
    BLEU,
    VERT,
    JAUNE,
    MAUVE,
    ORANGE;

    public String libelle() {
        String nom = name().toLowerCase();
        return Character.toUpperCase(nom.charAt(0)) + nom.substring(1);
    }
}
