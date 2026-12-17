package fr.utt.lo02.schotten.domain;

// Cartes ajoutées seulement si les joueurs les demandent en début de partie.
public enum TypeExtension {
    ELAN("Élan", "ouvre la revendication, sans poser de carte"),
    RECUPERATION("Récupération", "reprend la dernière carte Clan de la défausse"),
    TROUBLE("Trouble", "défausse la première carte de la pioche Clan");

    private final String nom;
    private final String effet;

    TypeExtension(String nom, String effet) {
        this.nom = nom;
        this.effet = effet;
    }

    public String libelle() {
        return nom;
    }

    public String effet() {
        return effet;
    }
}
