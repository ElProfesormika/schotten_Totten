package fr.utt.lo02.schotten.domain;

/**
 * Liste les coups que le joueur peut demander au moteur.
 *
 * <p>{@link #PIOCHER} a été ajouté après le diagramme UML pour que le joueur
 * puisse choisir entre les deux pioches dans la variante Tactique.
 */
public enum TypeAction {
    /** Jouer une ruse, ou une carte d'extension, depuis la main. */
    JOUER_CARTE,
    /** Poser une carte Clan, une troupe d'élite ou un mode de combat sur une borne. */
    PLACER_CARTE,
    /**
     * Renvoyer deux cartes sous leur pioche après un Chasseur de tête.
     * Le déplacement d'une carte déjà posée (Stratège, Traître, Banshee)
     * est porté par {@link #JOUER_CARTE} et les paramètres de la ruse.
     */
    REMPLACER_CARTE,
    REVENDIQUER_BORNE,
    /**
     * En phase de pose : passer si aucune carte Clan ne peut être jouée.
     * En phase de revendication : ne plus revendiquer et enchaîner sur la pioche.
     */
    PASSER_TOUR,
    /** Choisir la pioche lorsque les deux sont encore disponibles. */
    PIOCHER
}
