package fr.utt.lo02.schotten.domain;

// Poser, puis revendiquer, puis piocher. Une ruse n'ouvre pas la revendication.
public enum PhaseTour {
    JOUER,
    REVENDIQUER,
    PIOCHER,
    // Le Chasseur de tête a été joué : deux cartes de la main doivent repartir sous leur pioche.
    DEFAUSSER_CHASSEUR,
    TERMINEE
}
