package fr.utt.lo02.schotten.domain;

import fr.utt.lo02.schotten.strategy.StrategieJeu;

import java.util.ArrayList;
import java.util.List;

/**
 * Reconstitue une partie à partir d'une sauvegarde ou prépare une situation
 * de test. Si l'ordre de fin des formations manque, il est attribué borne par borne.
 */
public final class ConstructeurPartie {

    private final ConfigurationPartie configuration;
    private final Joueur[] joueurs = new Joueur[2];
    private final List<List<Carte>> mains = List.of(new ArrayList<>(), new ArrayList<>());
    private final List<List<List<Carte>>> poses = new ArrayList<>();
    private final CarteTactique[] colin = new CarteTactique[9];
    private final CarteTactique[] boue = new CarteTactique[9];
    private final int[] joueurColin = {-1, -1, -1, -1, -1, -1, -1, -1, -1};
    private final int[] joueurBoue = {-1, -1, -1, -1, -1, -1, -1, -1, -1};
    private final Integer[] proprietaires = new Integer[9];
    private final Integer[][] ordres = new Integer[2][9];
    private final boolean[][] ordresForces = new boolean[2][9];
    private final List<ChoixValeur>[][] resolutions = nouveauResolutions();
    private List<Carte> piocheClan = List.of();
    private List<Carte> piocheTactique = List.of();
    private List<Carte> defausse = List.of();
    private EtatPartie etat = EtatPartie.EN_COURS;
    private PhaseTour phase = PhaseTour.JOUER;
    private int indexCourant;
    private int tour = 1;
    private int manche = 1;
    private int compteur;
    private int manchesPremier;
    private int manchesSecond;
    private Integer indexVainqueur;
    private Boolean carteJouee;
    private final int[] scores = new int[2];
    private final int[] tactiques = new int[2];
    private final boolean[] tactiquesFixees = new boolean[2];

    public ConstructeurPartie(ConfigurationPartie configuration, String nomPremier, String nomSecond) {
        this.configuration = configuration;
        joueurs[0] = new JoueurHumain(nomPremier);
        joueurs[1] = new JoueurHumain(nomSecond);
        for (int i = 0; i < 9; i++) {
            poses.add(List.of(new ArrayList<>(), new ArrayList<>()));
        }
    }

    @SuppressWarnings("unchecked")
    private static List<ChoixValeur>[][] nouveauResolutions() {
        return new List[2][9];
    }

    public ConstructeurPartie virtuel(int index, StrategieJeu strategie) {
        int score = scores[index];
        joueurs[index] = new JoueurVirtuel(joueurs[index].getNom(), strategie);
        joueurs[index].fixerScore(score);
        return this;
    }

    public ConstructeurPartie main(int index, List<Carte> cartes) {
        mains.get(index).clear();
        mains.get(index).addAll(cartes);
        return this;
    }

    public ConstructeurPartie poser(int index, int borne, Carte... cartes) {
        List<Carte> cote = poses.get(borne - 1).get(index);
        for (Carte carte : cartes) {
            cote.add(carte);
        }
        return this;
    }

    public ConstructeurPartie mode(int indexJoueur, int borne, CarteTactique carte) {
        if (carte.getType() == TypeTactique.COLIN_MAILLARD) {
            colin[borne - 1] = carte;
            joueurColin[borne - 1] = indexJoueur;
        } else if (carte.getType() == TypeTactique.COMBAT_DE_BOUE) {
            boue[borne - 1] = carte;
            joueurBoue[borne - 1] = indexJoueur;
        } else {
            throw new IllegalArgumentException("Mode de combat attendu");
        }
        return this;
    }

    public ConstructeurPartie proprietaire(int borne, int index) {
        proprietaires[borne - 1] = index;
        return this;
    }

    public ConstructeurPartie ordreCompletion(int index, int borne, int ordre) {
        ordres[index][borne - 1] = ordre;
        ordresForces[index][borne - 1] = true;
        return this;
    }

    public ConstructeurPartie resolutions(int index, int borne, List<ChoixValeur> choix) {
        resolutions[index][borne - 1] = List.copyOf(choix);
        return this;
    }

    public ConstructeurPartie piocheClan(List<Carte> cartes) {
        this.piocheClan = List.copyOf(cartes);
        return this;
    }

    public ConstructeurPartie piocheTactique(List<Carte> cartes) {
        this.piocheTactique = List.copyOf(cartes);
        return this;
    }

    public ConstructeurPartie defausse(List<Carte> cartes) {
        this.defausse = List.copyOf(cartes);
        return this;
    }

    public ConstructeurPartie phase(PhaseTour phase) {
        this.phase = phase;
        return this;
    }

    public ConstructeurPartie joueurCourant(int index) {
        this.indexCourant = index;
        return this;
    }

    public ConstructeurPartie tour(int tour) {
        this.tour = tour;
        return this;
    }

    public ConstructeurPartie manche(int manche) {
        this.manche = manche;
        return this;
    }

    public ConstructeurPartie score(int index, int score) {
        scores[index] = score;
        return this;
    }

    public ConstructeurPartie tactiquesJouees(int index, int nombre) {
        tactiques[index] = nombre;
        tactiquesFixees[index] = true;
        return this;
    }

    public ConstructeurPartie manchesRemportees(int premier, int second) {
        this.manchesPremier = premier;
        this.manchesSecond = second;
        return this;
    }

    public ConstructeurPartie etat(EtatPartie etat) {
        this.etat = etat;
        return this;
    }

    public ConstructeurPartie vainqueur(int index) {
        this.indexVainqueur = index;
        return this;
    }

    public ConstructeurPartie carteJouee(boolean carteJouee) {
        this.carteJouee = carteJouee;
        return this;
    }

    public Partie construire() {
        for (int i = 0; i < 2; i++) {
            joueurs[i].viderMain();
            for (Carte carte : mains.get(i)) {
                joueurs[i].recevoirCarte(carte);
            }
            joueurs[i].fixerScore(scores[i]);
        }
        List<Borne> bornes = new ArrayList<>();
        int compteurAuto = compteur;
        for (int b = 0; b < 9; b++) {
            Borne borne = new Borne(b + 1);
            borne.preparer(joueurs[0], joueurs[1]);
            if (colin[b] != null) {
                borne.poserMode(colin[b], joueurs[joueurColin[b]]);
            }
            if (boue[b] != null) {
                borne.poserMode(boue[b], joueurs[joueurBoue[b]]);
            }
            int capacite = boue[b] != null
                    ? ConfigurationPartie.CAPACITE_FORMATION_BOUE
                    : ConfigurationPartie.CAPACITE_FORMATION_CLASSIQUE;
            for (int j = 0; j < 2; j++) {
                for (Carte carte : poses.get(b).get(j)) {
                    borne.ajouterCarte(joueurs[j], carte, capacite);
                }
                if (resolutions[j][b] != null) {
                    for (ChoixValeur choix : resolutions[j][b]) {
                        borne.getFormation(joueurs[j]).enregistrerResolution(choix);
                    }
                }
                if (ordresForces[j][b]) {
                    borne.getFormation(joueurs[j]).forcerOrdreCompletion(ordres[j][b]);
                    compteurAuto = Math.max(compteurAuto, ordres[j][b]);
                } else if (borne.getFormation(joueurs[j]).taille() >= capacite) {
                    borne.getFormation(joueurs[j]).forcerOrdreCompletion(++compteurAuto);
                }
            }
            if (proprietaires[b] != null) {
                borne.attribuerA(joueurs[proprietaires[b]]);
            }
            bornes.add(borne);
        }
        for (int i = 0; i < 2; i++) {
            if (!tactiquesFixees[i]) {
                tactiques[i] = compterTactiques(i, bornes);
            }
            joueurs[i].fixerTactiquesJouees(tactiques[i]);
        }
        Pioche clan = new Pioche();
        clan.restaurer(piocheClan);
        Pioche tactique = new Pioche();
        tactique.restaurer(piocheTactique);
        Joueur gagnant = indexVainqueur == null ? null : joueurs[indexVainqueur];
        boolean dejaJoue = carteJouee != null
                ? carteJouee
                : phase == PhaseTour.REVENDIQUER || phase == PhaseTour.PIOCHER || phase == PhaseTour.DEFAUSSER_CHASSEUR;
        return Partie.reconstituer(configuration, joueurs[0], joueurs[1], bornes, clan, tactique,
                new ArrayList<>(defausse), etat, phase, indexCourant, tour, manche, compteurAuto,
                manchesPremier, manchesSecond, gagnant, dejaJoue);
    }

    private int compterTactiques(int index, List<Borne> bornes) {
        int total = 0;
        for (Borne borne : bornes) {
            if (borne.getJoueurColin() == joueurs[index]) {
                total++;
            }
            if (borne.getJoueurBoue() == joueurs[index]) {
                total++;
            }
            for (Carte carte : borne.getFormation(joueurs[index]).getCartes()) {
                if (carte instanceof CarteTactique) {
                    total++;
                }
            }
        }
        return total;
    }
}
