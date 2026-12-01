package fr.utt.lo02.schotten.domain;

/**
 * Intention de jeu soumise au moteur. L'action ne modifie pas la partie.
 *
 * <p>{@link #PIOCHER} n'est pas sur le diagramme UML. La variante tactique
 * impose pourtant un choix entre les deux pioches : ce type isole ce choix.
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
