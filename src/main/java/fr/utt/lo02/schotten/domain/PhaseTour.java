package fr.utt.lo02.schotten.domain;

/**
 * Phase du tour du joueur courant.
 *
 * <p>Ordre retenu d'après le livret : poser une carte sur une borne, puis
 * éventuellement revendiquer une ou plusieurs bornes, puis piocher, puis
 * passer la main. Une ruse n'est pas posée sur une borne : elle n'ouvre pas
 * la phase de revendication.
 */
public enum PhaseTour {
    JOUER,
    REVENDIQUER,
    PIOCHER,
    /** Le Chasseur de tête a été joué : deux cartes de la main doivent repartir sous leur pioche. */
    DEFAUSSER_CHASSEUR,
    TERMINEE
}
