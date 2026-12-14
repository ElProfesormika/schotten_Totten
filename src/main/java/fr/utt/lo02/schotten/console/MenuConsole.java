package fr.utt.lo02.schotten.console;

import fr.utt.lo02.schotten.domain.Action;
import fr.utt.lo02.schotten.domain.Borne;
import fr.utt.lo02.schotten.domain.Carte;
import fr.utt.lo02.schotten.domain.CarteExtension;
import fr.utt.lo02.schotten.domain.CarteTactique;
import fr.utt.lo02.schotten.domain.ChoixValeur;
import fr.utt.lo02.schotten.domain.ConfigurationPartie;
import fr.utt.lo02.schotten.domain.Couleur;
import fr.utt.lo02.schotten.domain.Joueur;
import fr.utt.lo02.schotten.domain.Partie;
import fr.utt.lo02.schotten.domain.PhaseTour;
import fr.utt.lo02.schotten.domain.ResultatAction;
import fr.utt.lo02.schotten.domain.TypePioche;
import fr.utt.lo02.schotten.domain.TypeTactique;
import fr.utt.lo02.schotten.exceptions.SauvegardeException;
import fr.utt.lo02.schotten.persistence.GestionnaireSauvegarde;
import fr.utt.lo02.schotten.rules.ChoixTactiques;
import fr.utt.lo02.schotten.rules.EvaluateurCombinaison;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Random;
import java.util.Scanner;

/**
 * Affiche les menus et transmet les choix du joueur à la partie.
 */
public final class MenuConsole {

    private final DialogueConsole dialogue;
    private final FabriquePartieConsole fabrique;
    private final CommandesConsole commandes;
    private final AffichageConsole affichage = new AffichageConsole();
    private Partie partie;

    public MenuConsole(Scanner scanner, Appendable sortie) {
        this.dialogue = new DialogueConsole(scanner, sortie);
        this.fabrique = new FabriquePartieConsole(dialogue);
        this.commandes = new CommandesConsole(dialogue, affichage);
    }

    public void boucle() {
        dialogue.ecrire("Schotten Totten — moteur en ligne de commande.");
        while (true) {
            try {
                if (partie == null) {
                    if (!menuHorsPartie()) {
                        return;
                    }
                    continue;
                }
                if (partie.estTerminee()) {
                    dialogue.ecrire(affichage.plateau(partie));
                    annoncerFinDePartie();
                    partie = null;
                    continue;
                }
                if (partie.getJoueurCourant().estVirtuel()) {
                    BilanTour avant = bilanTour();
                    ResultatAction resultat = partie.jouerCoupVirtuel();
                    dialogue.ecrire(resultat.message());
                    annoncerFinDeManche(avant);
                    continue;
                }
                dialogue.ecrire(affichage.plateau(partie));
                dialogue.ecrire(affichage.main(partie.getJoueurCourant()));
                if (!tourHumain()) {
                    return;
                }
            } catch (NoSuchElementException exception) {
                return;
            }
        }
    }

    public Partie getPartie() {
        return partie;
    }

    public boolean traiter(String ligne) {
        return commandes.traiter(ligne, partie, this::jouer, this::sauvegarder);
    }

    private boolean menuHorsPartie() {
        int choix = dialogue.choisir(List.of(
                "Nouvelle partie",
                "Charger une partie",
                "Quitter"));
        switch (choix) {
            case 0 -> {
                partie = fabrique.creer();
                dialogue.ecrire("Partie démarrée.");
            }
            case 1 -> {
                String fichier = dialogue.demanderTexte("Nom du fichier : ");
                charger(Path.of(fichier));
            }
            case 2 -> {
                return false;
            }
            default -> dialogue.ecrire("Choix inattendu.");
        }
        return true;
    }

    /**
     * @return {@code false} si l'utilisateur quitte le programme
     */
    private boolean tourHumain() {
        while (true) {
            List<ChoixTour> options = optionsTour();
            int choix = dialogue.choisir("Que voulez-vous faire ?", options.stream().map(ChoixTour::libelle).toList());
            switch (options.get(choix)) {
                case POSER -> {
                    if (dialoguePoser()) {
                        return true;
                    }
                }
                case RUSE -> {
                    Action action = new DialogueRuses(partie, dialogue).choisir();
                    if (action != null) {
                        jouer(action);
                        return true;
                    }
                }
                case EXTENSION -> {
                    if (dialogueExtension()) {
                        return true;
                    }
                }
                case REVENDIQUER -> {
                    if (dialogueRevendiquer()) {
                        return true;
                    }
                }
                case PASSER -> {
                    jouer(Action.passer());
                    return true;
                }
                case PIOCHER -> {
                    if (dialoguePiocher()) {
                        return true;
                    }
                }
                case REPOSER -> {
                    if (dialogueReposer()) {
                        return true;
                    }
                }
                case SAUVEGARDER -> demanderSauvegarde();
                case QUITTER -> {
                    return false;
                }
            }
        }
    }

    private List<ChoixTour> optionsTour() {
        List<ChoixTour> options = new ArrayList<>();
        Joueur joueur = partie.getJoueurCourant();
        switch (partie.getPhase()) {
            case JOUER -> {
                if (!cartesPosables().isEmpty()) {
                    options.add(ChoixTour.POSER);
                }
                if (!DialogueRuses.enMain(joueur).isEmpty()) {
                    options.add(ChoixTour.RUSE);
                }
                if (!extensionsEnMain().isEmpty()) {
                    options.add(ChoixTour.EXTENSION);
                }
                if (legale(Action.passer())) {
                    options.add(ChoixTour.PASSER);
                }
            }
            case REVENDIQUER -> {
                if (!bornesRevendicables().isEmpty()) {
                    options.add(ChoixTour.REVENDIQUER);
                }
                options.add(ChoixTour.PASSER);
            }
            case PIOCHER -> options.add(ChoixTour.PIOCHER);
            case DEFAUSSER_CHASSEUR -> options.add(ChoixTour.REPOSER);
            case TERMINEE -> {
                // Le tour ne devrait pas être proposé.
            }
        }
        options.add(ChoixTour.SAUVEGARDER);
        options.add(ChoixTour.QUITTER);
        return options;
    }

    private enum ChoixTour {
        POSER("Poser une carte"),
        RUSE("Jouer une ruse"),
        EXTENSION("Jouer une extension"),
        PASSER("Passer"),
        REVENDIQUER("Revendiquer une borne"),
        PIOCHER("Piocher"),
        REPOSER("Reposer deux cartes"),
        SAUVEGARDER("Sauvegarder"),
        QUITTER("Quitter");

        private final String libelle;

        ChoixTour(String libelle) {
            this.libelle = libelle;
        }

        String libelle() {
            return libelle;
        }
    }

    private boolean dialoguePoser() {
        List<Carte> cartes = cartesPosables();
        if (cartes.isEmpty()) {
            dialogue.ecrire("Aucune carte ne peut être posée.");
            return false;
        }
        int indexCarte = dialogue.choisirAvecRetour("Quelle carte ?", libellesCartes(cartes));
        if (indexCarte < 0) {
            return false;
        }
        Carte carte = cartes.get(indexCarte);
        List<Integer> bornes = bornesLegales(carte);
        int indexBorne = dialogue.choisirAvecRetour("Sur quelle borne ?", AffichageConsole.libellesBornes(bornes));
        if (indexBorne < 0) {
            return false;
        }
        jouer(Action.poser(carte, bornes.get(indexBorne)));
        return true;
    }

    private boolean dialogueExtension() {
        List<CarteExtension> cartes = extensionsEnMain();
        if (cartes.isEmpty()) {
            dialogue.ecrire("Aucune carte d'extension en main.");
            return false;
        }
        List<String> libelles = new ArrayList<>();
        for (CarteExtension carte : cartes) {
            libelles.add(carte.libelle());
        }
        int choix = dialogue.choisirAvecRetour("Quelle extension ?", libelles);
        if (choix < 0) {
            return false;
        }
        jouer(Action.jouerExtension(cartes.get(choix)));
        return true;
    }

    private boolean dialogueRevendiquer() {
        List<Integer> bornes = bornesRevendicables();
        if (bornes.isEmpty()) {
            dialogue.ecrire("Aucune borne ne peut être revendiquée.");
            return false;
        }
        int index = dialogue.choisirAvecRetour("Quelle borne ?", AffichageConsole.libellesBornes(bornes));
        if (index < 0) {
            return false;
        }
        int position = bornes.get(index);
        jouer(Action.revendiquer(position, declarations(position)));
        return true;
    }

    private List<ChoixValeur> declarations(int position) {
        Borne borne = partie.getBorne(position);
        Joueur joueur = partie.getJoueurCourant();
        List<CarteTactique> elites = new ArrayList<>();
        for (Carte carte : borne.getFormation(joueur).getCartes()) {
            if (carte instanceof CarteTactique tactique && tactique.estTroupeElite()) {
                elites.add(tactique);
            }
        }
        if (elites.isEmpty()) {
            return List.of();
        }
        int mode = dialogue.choisir("Déclaration des troupes d'élite",
                List.of("Meilleure combinaison", "Choisir couleur et valeur"));
        if (mode == 0) {
            return new ChoixTactiques(new EvaluateurCombinaison())
                    .maximiser(borne.getFormation(joueur).getCartes(), borne.contexte());
        }
        List<ChoixValeur> choix = new ArrayList<>();
        for (CarteTactique tactique : elites) {
            Couleur couleur = couleurChoisie(tactique);
            int valeur = valeurChoisie(tactique);
            choix.add(new ChoixValeur(tactique.getId(), couleur, valeur));
        }
        return choix;
    }

    private Couleur couleurChoisie(CarteTactique tactique) {
        List<String> libelles = new ArrayList<>();
        for (Couleur couleur : Couleur.values()) {
            libelles.add(couleur.libelle());
        }
        return Couleur.values()[dialogue.choisir("Couleur de " + tactique.libelle(), libelles)];
    }

    private int valeurChoisie(CarteTactique tactique) {
        if (tactique.getType() == TypeTactique.ESPION) {
            dialogue.ecrire(tactique.libelle() + " vaut 7.");
            return 7;
        }
        int max = tactique.getType() == TypeTactique.PORTE_BOUCLIER ? 3 : 9;
        List<String> libelles = new ArrayList<>();
        for (int valeur = 1; valeur <= max; valeur++) {
            libelles.add(Integer.toString(valeur));
        }
        return dialogue.choisir("Valeur de " + tactique.libelle(), libelles) + 1;
    }

    private boolean dialoguePiocher() {
        List<String> libelles = new ArrayList<>();
        List<TypePioche> types = new ArrayList<>();
        if (legale(Action.piocher(TypePioche.CLAN))) {
            libelles.add("Clan");
            types.add(TypePioche.CLAN);
        }
        if (legale(Action.piocher(TypePioche.TACTIQUE))) {
            libelles.add("Tactique");
            types.add(TypePioche.TACTIQUE);
        }
        if (types.isEmpty()) {
            dialogue.ecrire("Aucune pioche disponible.");
            return false;
        }
        int choix = dialogue.choisirAvecRetour("Quelle pioche ?", libelles);
        if (choix < 0) {
            return false;
        }
        jouer(Action.piocher(types.get(choix)));
        return true;
    }

    private boolean dialogueReposer() {
        List<Carte> main = new ArrayList<>(partie.getJoueurCourant().getMain());
        if (main.size() < 2) {
            dialogue.ecrire("La main ne contient pas deux cartes.");
            return false;
        }
        int premiere = dialogue.choisirAvecRetour("Première carte à reposer", libellesCartes(main));
        if (premiere < 0) {
            return false;
        }
        List<Carte> reste = new ArrayList<>(main);
        Carte retiree = reste.remove(premiere);
        int seconde = dialogue.choisirAvecRetour("Deuxième carte à reposer", libellesCartes(reste));
        if (seconde < 0) {
            return false;
        }
        jouer(Action.rejeterChasseur(retiree, reste.get(seconde)));
        return true;
    }

    private void demanderSauvegarde() {
        dialogue.inviter("Nom du fichier : ");
        String nom = dialogue.lire().trim();
        if (nom.isBlank()) {
            dialogue.ecrire("Sauvegarde annulée.");
            return;
        }
        sauvegarder(nom);
    }

    /**
     * Démarre une partie. La variante Experts n'est pas proposée.
     */
    public void demarrer(String nom1, String type1, String nom2, String type2,
                         boolean tactique, boolean extensions, int manches, Random random) {
        partie = fabrique.creer(nom1, type1, nom2, type2,
                tactique, extensions, manches, random);
        dialogue.ecrire("Partie démarrée.");
    }

    private void jouer(Action action) {
        if (partie.getPhase() == PhaseTour.TERMINEE) {
            dialogue.ecrire("La partie est terminée.");
            return;
        }
        BilanTour avant = bilanTour();
        ResultatAction resultat = partie.executerAction(action);
        dialogue.ecrire(resultat.message());
        annoncerFinDeManche(avant);
    }

    private void annoncerFinDePartie() {
        BilanTour bilan = bilanTour();
        annoncerVainqueur("FIN DE LA PARTIE", partie.getVainqueur(), bilan.bornes());
        attendreEntree();
    }

    private void annoncerFinDeManche(BilanTour avant) {
        if (partie.estTerminee()) {
            return;
        }
        List<Joueur> joueurs = partie.getJoueurs();
        int indexVainqueur = -1;
        for (int i = 0; i < joueurs.size(); i++) {
            if (partie.getManchesRemportees(joueurs.get(i)) > avant.manches()[i]) {
                indexVainqueur = i;
            }
        }
        if (indexVainqueur < 0) {
            return;
        }
        int[] bornes = avant.bornes().clone();
        bornes[indexVainqueur]++;
        int numero = partie.getMancheCourante() - 1;
        annoncerVainqueur("FIN DE LA MANCHE " + numero, joueurs.get(indexVainqueur), bornes);
        dialogue.ecrire("La manche suivante commence.");
        attendreEntree();
    }

    private void annoncerVainqueur(String titre, Joueur vainqueur, int[] bornes) {
        List<Joueur> joueurs = partie.getJoueurs();
        int[] manches = new int[joueurs.size()];
        int[] scores = new int[joueurs.size()];
        for (int i = 0; i < joueurs.size(); i++) {
            Joueur joueur = joueurs.get(i);
            manches[i] = partie.getManchesRemportees(joueur);
            scores[i] = joueur.getScore();
        }
        dialogue.ecrire(affichage.annonceVainqueur(titre, vainqueur, joueurs, manches, scores, bornes));
    }

    private BilanTour bilanTour() {
        List<Joueur> joueurs = partie.getJoueurs();
        int[] manches = new int[joueurs.size()];
        int[] bornes = new int[joueurs.size()];
        for (int i = 0; i < joueurs.size(); i++) {
            manches[i] = partie.getManchesRemportees(joueurs.get(i));
            bornes[i] = partie.getArbitre().nombreBornes(partie.getBornes(), joueurs.get(i));
        }
        return new BilanTour(manches, bornes);
    }

    private void attendreEntree() {
        dialogue.inviter("Appuyez sur Entrée pour continuer.");
        dialogue.lire();
    }

    private record BilanTour(int[] manches, int[] bornes) {
    }

    private void sauvegarder(String nom) {
        try {
            GestionnaireSauvegarde.getInstance().sauvegarder(partie, Path.of(nom));
            dialogue.ecrire("Partie sauvegardée.");
        } catch (SauvegardeException exception) {
            dialogue.ecrire(exception.getMessage());
        }
    }

    private void charger(Path fichier) {
        try {
            partie = GestionnaireSauvegarde.getInstance().charger(fichier);
            dialogue.ecrire("Partie chargée.");
        } catch (SauvegardeException exception) {
            dialogue.ecrire(exception.getMessage());
        }
    }

    private List<Carte> cartesPosables() {
        List<Carte> cartes = new ArrayList<>();
        for (Carte carte : partie.getJoueurCourant().getMain()) {
            if (carte instanceof CarteTactique tactique && tactique.estRuse()) {
                continue;
            }
            if (carte instanceof CarteExtension) {
                continue;
            }
            if (!bornesLegales(carte).isEmpty()) {
                cartes.add(carte);
            }
        }
        return cartes;
    }

    private List<Integer> bornesLegales(Carte carte) {
        List<Integer> bornes = new ArrayList<>();
        for (int position = 1; position <= ConfigurationPartie.NOMBRE_BORNES; position++) {
            if (legale(Action.poser(carte, position))) {
                bornes.add(position);
            }
        }
        return bornes;
    }

    private List<Integer> bornesRevendicables() {
        Joueur joueur = partie.getJoueurCourant();
        List<Integer> bornes = new ArrayList<>();
        for (Borne borne : partie.getBornes()) {
            if (borne.estRevendiquee()) {
                continue;
            }
            if (borne.getFormation(joueur).taille() >= partie.getRegles().capaciteBorne(borne)) {
                bornes.add(borne.getPosition());
            }
        }
        return bornes;
    }

    private boolean legale(Action action) {
        return partie.getRegles().verifierAction(partie, partie.getJoueurCourant(), action).valide();
    }

    private List<CarteExtension> extensionsEnMain() {
        List<CarteExtension> cartes = new ArrayList<>();
        for (Carte carte : partie.getJoueurCourant().getMain()) {
            if (carte instanceof CarteExtension extension) {
                cartes.add(extension);
            }
        }
        return cartes;
    }

    private List<String> libellesCartes(List<Carte> cartes) {
        List<Carte> main = partie.getJoueurCourant().getMain();
        List<String> libelles = new ArrayList<>();
        for (Carte carte : cartes) {
            int index = main.indexOf(carte);
            if (index < 0) {
                libelles.add(carte.libelle());
            } else {
                libelles.add("Carte " + (index + 1) + " — " + carte.libelle());
            }
        }
        return libelles;
    }

}
