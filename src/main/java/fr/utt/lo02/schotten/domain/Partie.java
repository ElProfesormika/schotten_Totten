package fr.utt.lo02.schotten.domain;

import fr.utt.lo02.schotten.exceptions.PartieTermineeException;
import fr.utt.lo02.schotten.rules.Arbitre;
import fr.utt.lo02.schotten.rules.ReglesBase;
import fr.utt.lo02.schotten.rules.ReglesPartie;
import fr.utt.lo02.schotten.rules.ReglesTactiques;
import fr.utt.lo02.schotten.strategy.StrategieRepli;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;

/**
 * Gère les joueurs, les tours et les manches. Elle s'appuie sur les règles
 * pour vérifier les coups et sur l'arbitre pour les revendications.
 */
public final class Partie {

    private final List<Joueur> joueurs;
    private final List<Borne> bornes;
    private final Pioche piocheClan;
    private final Pioche piocheTactique;
    private final List<Carte> defausse;
    private final ConfigurationPartie configuration;
    private final ReglesPartie regles;
    private final Arbitre arbitre;
    private final ActionsPartie actions = new ActionsPartie();
    private final Random random;

    private int indexJoueurCourant;
    private EtatPartie etat;
    private PhaseTour phase;
    private int mancheCourante;
    private int tour;
    private int compteurCompletion;
    private final int[] manchesRemportees;
    private Joueur vainqueur;
    /** Vrai si le joueur courant a déjà posé ou joué une carte pendant ce tour. */
    private boolean carteJoueeCeTour;

    private Partie(ConfigurationPartie configuration, List<Joueur> joueurs, Random random) {
        this.configuration = Objects.requireNonNull(configuration, "configuration");
        if (joueurs.size() != 2) {
            throw new IllegalArgumentException("Une partie se joue à exactement deux joueurs");
        }
        this.joueurs = List.of(joueurs.get(0), joueurs.get(1));
        if (this.joueurs.get(0) == this.joueurs.get(1)) {
            throw new IllegalArgumentException("Les deux joueurs doivent être distincts");
        }
        this.bornes = new ArrayList<>();
        this.piocheClan = new Pioche();
        this.piocheTactique = new Pioche();
        this.defausse = new ArrayList<>();
        this.regles = configuration.isVarianteTactique() ? new ReglesTactiques() : new ReglesBase();
        this.arbitre = new Arbitre(regles);
        this.random = random == null ? new Random() : random;
        this.etat = EtatPartie.PREPARATION;
        this.phase = PhaseTour.JOUER;
        this.mancheCourante = 1;
        this.tour = 1;
        this.manchesRemportees = new int[2];
        preparerBornesVides();
    }

    public static Partie nouvelle(ConfigurationPartie configuration, Joueur premier, Joueur second, Random random) {
        Partie partie = new Partie(configuration, List.of(premier, second), random);
        partie.initialiser();
        return partie;
    }

    public static Partie nouvelle(ConfigurationPartie configuration, Joueur premier, Joueur second) {
        return nouvelle(configuration, premier, second, new Random());
    }

    /**
     * Prépare les bornes et les pioches, puis distribue les cartes.
     * Les scores et le décompte de manches sont conservés.
     */
    public void initialiser() {
        for (Joueur joueur : joueurs) {
            joueur.viderMain();
            joueur.fixerTactiquesJouees(0);
        }
        defausse.clear();
        compteurCompletion = 0;
        vainqueur = null;
        preparerBornesVides();
        List<Carte> clan = CatalogueCartes.paquetClan();
        if (configuration.isExtensions()) {
            clan.addAll(configuration.getCartesExtension());
        }
        piocheClan.remplirEtMelanger(clan, random);
        if (configuration.isVarianteTactique()) {
            piocheTactique.remplirEtMelanger(CatalogueCartes.paquetTactique(), random);
        } else {
            piocheTactique.restaurer(List.of());
        }
        distribuer();
        indexJoueurCourant = 0;
        phase = PhaseTour.JOUER;
        carteJoueeCeTour = false;
        tour = 1;
        etat = EtatPartie.EN_COURS;
        verifierInvariants();
    }

    public void demarrer() {
        if (etat == EtatPartie.PREPARATION) {
            initialiser();
        }
    }

    public ResultatAction executerAction(Action action) {
        if (action == null) {
            return ResultatAction.interdite(MotifRefus.ACTION_INCOHERENTE, "Aucune action.");
        }
        ResultatValidation validation = regles.verifierAction(this, getJoueurCourant(), action);
        if (!validation.valide()) {
            return ResultatAction.interdite(validation);
        }
        ResultatAction resultat = actions.appliquer(this, action);
        if (resultat.appliquee()) {
            verifierInvariants();
        }
        return resultat;
    }

    /**
     * Fait jouer le joueur virtuel. Si son choix est refusé, il essaie un autre
     * coup avec la stratégie de repli.
     */
    public ResultatAction jouerCoupVirtuel() {
        if (!(getJoueurCourant() instanceof JoueurVirtuel virtuel)) {
            return ResultatAction.interdite(MotifRefus.MAUVAIS_JOUEUR, "Le joueur courant n'est pas virtuel.");
        }
        Action proposee;
        try {
            proposee = virtuel.choisirAction(this);
        } catch (RuntimeException exception) {
            proposee = null;
        }
        if (proposee != null) {
            ResultatValidation validation = regles.verifierAction(this, virtuel, proposee);
            if (validation.valide()) {
                return executerAction(proposee);
            }
        }
        Action repli = new StrategieRepli().choisirAction(this, virtuel);
        ResultatAction resultat = executerAction(repli);
        if (!resultat.legale()) {
            return ResultatAction.interdite(MotifRefus.ACTION_INCOHERENTE,
                    "Aucune action de repli légale.");
        }
        return new ResultatAction(true, resultat.appliquee(), resultat.motif(),
                "Action illégale ignorée. Repli : " + resultat.message());
    }

    public ResultatRevendication previsualiserRevendication(Joueur joueur, int position, List<ChoixValeur> choix) {
        return arbitre.verifierRevendication(this, joueur, getBorne(position), choix);
    }

    public boolean verifierVictoire() {
        return vainqueur != null || arbitre.vainqueur(this).isPresent();
    }

    public boolean estTerminee() {
        return etat == EtatPartie.TERMINEE;
    }

    public Joueur getJoueurCourant() {
        return joueurs.get(indexJoueurCourant);
    }

    public int getIndexJoueurCourant() {
        return indexJoueurCourant;
    }

    public List<Joueur> getJoueurs() {
        return joueurs;
    }

    public Joueur getAdversaire(Joueur joueur) {
        if (joueur == joueurs.get(0)) {
            return joueurs.get(1);
        }
        if (joueur == joueurs.get(1)) {
            return joueurs.get(0);
        }
        throw new IllegalArgumentException("Joueur hors de la partie");
    }

    public int indexDe(Joueur joueur) {
        if (joueur == joueurs.get(0)) {
            return 0;
        }
        if (joueur == joueurs.get(1)) {
            return 1;
        }
        throw new IllegalArgumentException("Joueur hors de la partie");
    }

    public List<Borne> getBornes() {
        return Collections.unmodifiableList(bornes);
    }

    public Borne getBorne(int position) {
        if (position < 1 || position > bornes.size()) {
            throw new IllegalArgumentException("Borne inexistante : " + position);
        }
        return bornes.get(position - 1);
    }

    public Pioche getPiocheClan() {
        return piocheClan;
    }

    public Pioche getPiocheTactique() {
        return piocheTactique;
    }

    public Pioche pioche(TypePioche type) {
        return type == TypePioche.CLAN ? piocheClan : piocheTactique;
    }

    public List<Carte> getDefausse() {
        return Collections.unmodifiableList(defausse);
    }

    public ConfigurationPartie getConfiguration() {
        return configuration;
    }

    public EtatPartie getEtat() {
        return etat;
    }

    public PhaseTour getPhase() {
        return phase;
    }

    public int getTour() {
        return tour;
    }

    public int getMancheCourante() {
        return mancheCourante;
    }

    public int getCompteurCompletion() {
        return compteurCompletion;
    }

    public int getManchesRemportees(Joueur joueur) {
        return manchesRemportees[indexDe(joueur)];
    }

    public Joueur getVainqueur() {
        return vainqueur;
    }

    public ReglesPartie getRegles() {
        return regles;
    }

    public Arbitre getArbitre() {
        return arbitre;
    }

    public boolean coteContientJoker(Joueur joueur) {
        for (Borne borne : bornes) {
            for (Carte carte : borne.getFormation(joueur).getCartes()) {
                if (carte instanceof CarteTactique tactique && tactique.getType() == TypeTactique.JOKER) {
                    return true;
                }
            }
        }
        return false;
    }

    public List<Carte> cartesAccessiblesPourPreuve(Joueur adversaire) {
        List<Carte> pool = new ArrayList<>();
        for (Joueur joueur : joueurs) {
            pool.addAll(joueur.getMain());
        }
        pool.addAll(piocheClan.contenuDeHautEnBas());
        pool.addAll(piocheTactique.contenuDeHautEnBas());
        return pool;
    }

    public Borne borneDe(Carte carte, Joueur joueur) {
        for (Borne borne : bornes) {
            if (borne.getFormation(joueur).getCartes().contains(carte)) {
                return borne;
            }
            if (borne.getColinMaillard() != null && borne.getColinMaillard().equals(carte)
                    && borne.getJoueurColin() == joueur) {
                return borne;
            }
            if (borne.getCombatDeBoue() != null && borne.getCombatDeBoue().equals(carte)
                    && borne.getJoueurBoue() == joueur) {
                return borne;
            }
        }
        return null;
    }

    public Carte carteSurLeCote(Joueur joueur, String id) {
        for (Borne borne : bornes) {
            for (Carte carte : borne.getFormation(joueur).getCartes()) {
                if (carte.getId().equals(id)) {
                    return carte;
                }
            }
            if (borne.getColinMaillard() != null && borne.getJoueurColin() == joueur
                    && borne.getColinMaillard().getId().equals(id)) {
                return borne.getColinMaillard();
            }
            if (borne.getCombatDeBoue() != null && borne.getJoueurBoue() == joueur
                    && borne.getCombatDeBoue().getId().equals(id)) {
                return borne.getCombatDeBoue();
            }
        }
        throw new IllegalStateException("Carte absente du côté de " + joueur.getNom() + " : " + id);
    }

    /**
     * Décrit la partie sous forme de texte pour vérifier sa reprise après chargement.
     */
    public String description() {
        return DescriptionPartie.de(this);
    }

    public static String nomStrategie(Joueur joueur) {
        if (!(joueur instanceof JoueurVirtuel virtuel)) {
            return "-";
        }
        return virtuel.getStrategie().getClass().getSimpleName();
    }

    public void verifierInvariants() {
        ValidationPartie.verifier(this);
    }

    void definirPhase(PhaseTour phase) {
        this.phase = phase;
    }

    void defausser(Carte carte) {
        defausse.add(carte);
    }

    void actualiserCompletion(Borne borne) {
        int capacite = regles.capaciteBorne(borne);
        for (Joueur joueur : joueurs) {
            Formation formation = borne.getFormation(joueur);
            if (formation.taille() >= capacite) {
                if (formation.getOrdreCompletion() == null) {
                    formation.marquerCompletion(++compteurCompletion);
                }
            } else {
                formation.annulerCompletion();
            }
        }
    }

    void marquerCarteJouee() {
        carteJoueeCeTour = true;
    }

    public boolean isCarteJoueeCeTour() {
        return carteJoueeCeTour;
    }

    ResultatAction cloturerPoseEtPiocher(String fait) {
        if (!carteJoueeCeTour) {
            changerJoueur();
            return ResultatAction.succes(fait + " Aucune carte n'a été jouée, pas de pioche.");
        }
        int cible = configuration.nombreCartesInitiales();
        Joueur joueur = getJoueurCourant();
        if (joueur.getMain().size() >= cible) {
            changerJoueur();
            return ResultatAction.succes(fait + " Main déjà complète.");
        }
        boolean clan = !piocheClan.estVide();
        boolean tactique = configuration.isVarianteTactique() && !piocheTactique.estVide();
        if (!clan && !tactique) {
            changerJoueur();
            return ResultatAction.succes(fait + " Les pioches sont vides.");
        }
        if (clan && tactique) {
            phase = PhaseTour.PIOCHER;
            return ResultatAction.succes(fait + " Choisissez la pioche clan ou tactique.");
        }
        TypePioche type = clan ? TypePioche.CLAN : TypePioche.TACTIQUE;
        Carte carte = piocherVersMain(type);
        changerJoueur();
        return ResultatAction.succes(fait + " Pioche : " + carte.libelle() + ".");
    }

    private void preparerBornesVides() {
        bornes.clear();
        for (int position = 1; position <= ConfigurationPartie.NOMBRE_BORNES; position++) {
            Borne borne = new Borne(position);
            borne.preparer(joueurs.get(0), joueurs.get(1));
            bornes.add(borne);
        }
    }

    private void distribuer() {
        int nombre = configuration.nombreCartesInitiales();
        for (int i = 0; i < nombre; i++) {
            for (Joueur joueur : joueurs) {
                Optional<Carte> carte = piocheClan.piocher();
                if (carte.isEmpty()) {
                    throw new IllegalStateException("La pioche Clan est insuffisante pour la donne");
                }
                joueur.recevoirCarte(carte.get());
            }
        }
    }

    Carte piocherVersMain(TypePioche type) {
        Carte carte = pioche(type).piocher()
                .orElseThrow(() -> new IllegalStateException("Pioche vide"));
        getJoueurCourant().recevoirCarte(carte);
        return carte;
    }

    ResultatAction cloturerManche(Joueur vainqueurManche, String raison) {
        Joueur perdant = getAdversaire(vainqueurManche);
        vainqueurManche.ajouterScore(ConfigurationPartie.POINTS_VAINQUEUR_MANCHE);
        perdant.ajouterScore(arbitre.nombreBornes(bornes, perdant));
        manchesRemportees[indexDe(vainqueurManche)]++;
        String message = raison + " " + vainqueurManche.getNom() + " remporte la manche "
                + mancheCourante + " (" + vainqueurManche.getScore() + " points, "
                + perdant.getNom() + " " + perdant.getScore() + ").";
        if (manchesRemportees[indexDe(vainqueurManche)] >= configuration.getManchesGagnantes()) {
            vainqueur = vainqueurManche;
            etat = EtatPartie.TERMINEE;
            phase = PhaseTour.TERMINEE;
            return ResultatAction.succes(message + " Victoire de la rencontre.");
        }
        mancheCourante++;
        initialiser();
        return ResultatAction.succes(message + " Manche " + mancheCourante + ".");
    }

    void changerJoueur() {
        if (etat == EtatPartie.TERMINEE) {
            throw new PartieTermineeException("La partie est terminée");
        }
        indexJoueurCourant = 1 - indexJoueurCourant;
        phase = PhaseTour.JOUER;
        carteJoueeCeTour = false;
        tour++;
    }

    /**
     * Reconstruit une partie déjà distribuée. Utilisé par la sauvegarde et les scénarios de test.
     */
    public static Partie reconstituer(ConfigurationPartie configuration, Joueur premier, Joueur second,
                                      List<Borne> bornesPretes, Pioche clan, Pioche tactique,
                                      List<Carte> defausse, EtatPartie etat, PhaseTour phase,
                                      int indexJoueur, int tour, int manche, int compteur,
                                      int manchesPremier, int manchesSecond, Joueur vainqueur,
                                      boolean carteJoueeCeTour) {
        Partie partie = new Partie(configuration, List.of(premier, second), new Random(0));
        if (bornesPretes.size() != ConfigurationPartie.NOMBRE_BORNES) {
            throw new IllegalArgumentException("Neuf bornes sont requises");
        }
        partie.bornes.clear();
        partie.bornes.addAll(bornesPretes);
        partie.piocheClan.restaurer(clan.contenuDeHautEnBas());
        partie.piocheTactique.restaurer(tactique.contenuDeHautEnBas());
        partie.defausse.clear();
        partie.defausse.addAll(defausse);
        partie.etat = etat;
        partie.phase = phase;
        partie.indexJoueurCourant = indexJoueur;
        partie.tour = tour;
        partie.mancheCourante = manche;
        partie.compteurCompletion = compteur;
        partie.manchesRemportees[0] = manchesPremier;
        partie.manchesRemportees[1] = manchesSecond;
        partie.vainqueur = vainqueur;
        partie.carteJoueeCeTour = carteJoueeCeTour;
        for (Borne borne : partie.bornes) {
            partie.actualiserCompletion(borne);
        }
        int max = partie.compteurCompletion;
        for (Borne borne : partie.bornes) {
            for (Joueur joueur : partie.joueurs) {
                Integer ordre = borne.getFormation(joueur).getOrdreCompletion();
                if (ordre != null) {
                    max = Math.max(max, ordre);
                }
            }
        }
        partie.compteurCompletion = Math.max(max, compteur);
        if (indexJoueur != 0 && indexJoueur != 1) {
            throw new IllegalArgumentException("Joueur courant invalide");
        }
        if (manche < 1 || tour < 1) {
            throw new IllegalArgumentException("Manche ou tour invalide");
        }
        if (etat == EtatPartie.TERMINEE && vainqueur == null) {
            throw new IllegalArgumentException("Une partie terminée a un vainqueur");
        }
        partie.verifierInvariants();
        return partie;
    }
}
