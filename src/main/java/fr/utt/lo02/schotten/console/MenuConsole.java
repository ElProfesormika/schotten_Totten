package fr.utt.lo02.schotten.console;

import fr.utt.lo02.schotten.domain.Action;
import fr.utt.lo02.schotten.domain.Borne;
import fr.utt.lo02.schotten.domain.Carte;
import fr.utt.lo02.schotten.domain.CarteExtension;
import fr.utt.lo02.schotten.domain.CarteTactique;
import fr.utt.lo02.schotten.domain.CatalogueCartes;
import fr.utt.lo02.schotten.domain.ChoixValeur;
import fr.utt.lo02.schotten.domain.ConfigurationPartie;
import fr.utt.lo02.schotten.domain.Couleur;
import fr.utt.lo02.schotten.domain.Formation;
import fr.utt.lo02.schotten.domain.Joueur;
import fr.utt.lo02.schotten.domain.JoueurHumain;
import fr.utt.lo02.schotten.domain.JoueurVirtuel;
import fr.utt.lo02.schotten.domain.Partie;
import fr.utt.lo02.schotten.domain.PhaseTour;
import fr.utt.lo02.schotten.domain.ResultatAction;
import fr.utt.lo02.schotten.domain.TypePioche;
import fr.utt.lo02.schotten.domain.TypeTactique;
import fr.utt.lo02.schotten.exceptions.SauvegardeException;
import fr.utt.lo02.schotten.persistence.GestionnaireSauvegarde;
import fr.utt.lo02.schotten.rules.ChoixTactiques;
import fr.utt.lo02.schotten.rules.EvaluateurCombinaison;
import fr.utt.lo02.schotten.strategy.StrategieAttaque;
import fr.utt.lo02.schotten.strategy.StrategieDefense;
import fr.utt.lo02.schotten.strategy.StrategieJeu;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Random;
import java.util.Scanner;

// Adaptation clavier / texte. Les règles restent dans le moteur.
public final class MenuConsole {

    private final Scanner scanner;
    private final Appendable sortie;
    private final AffichageConsole affichage = new AffichageConsole();
    private Partie partie;

    public MenuConsole(Scanner scanner, Appendable sortie) {
        this.scanner = scanner;
        this.sortie = sortie;
    }

    public void boucle() {
        ecrire("Schotten Totten — moteur en ligne de commande.");
        while (true) {
            try {
                if (partie == null) {
                    if (!menuHorsPartie()) {
                        return;
                    }
                    continue;
                }
                if (partie.estTerminee()) {
                    ecrire("");
                    ecrire(affichage.plateau(partie));
                    annoncerFinDePartie();
                    partie = null;
                    continue;
                }
                if (partie.getJoueurCourant().estVirtuel()) {
                    jouerTourVirtuel();
                    continue;
                }
                ecrire(affichage.plateau(partie));
                ecrire(affichage.main(partie.getJoueurCourant()));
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
        if (ligne == null) {
            return false;
        }
        String[] mots = ligne.trim().split("\\s+");
        if (mots.length == 0 || mots[0].isBlank()) {
            return true;
        }
        try {
            switch (mots[0].toLowerCase()) {
                case "quitter" -> {
                    return false;
                }
                case "aide" -> ecrire(affichage.aide());
                case "plateau" -> {
                    if (partie != null) {
                        ecrire(affichage.plateau(partie));
                    }
                }
                case "poser" -> exigerPartie(() -> jouer(Action.poser(carteMain(entier(mots, 1)), entier(mots, 2))));
                case "revendiquer" -> exigerPartie(() -> jouer(Action.revendiquer(entier(mots, 1), declarations(mots))));
                case "passer" -> exigerPartie(() -> jouer(Action.passer()));
                case "piocher" -> exigerPartie(() -> jouer(Action.piocher(pioche(mots))));
                case "reposer" -> exigerPartie(() -> jouer(Action.rejeterChasseur(carteMain(entier(mots, 1)), carteMain(entier(mots, 2)))));
                case "extension" -> exigerPartie(() -> extension(mots));
                case "ruse" -> exigerPartie(() -> jouerRuse(mots));
                case "sauvegarder" -> sauvegarder(mots);
                default -> ecrire("Commande inconnue. Tapez aide.");
            }
        } catch (RuntimeException exception) {
            ecrire(exception.getMessage() == null ? "Commande refusée." : exception.getMessage());
        }
        return true;
    }

    private boolean menuHorsPartie() {
        int choix = choisir(List.of(
                "Nouvelle partie",
                "Charger une partie",
                "Quitter"));
        switch (choix) {
            case 0 -> creerPartieDialogue();
            case 1 -> {
                String fichier = demanderTexte("Nom du fichier : ");
                charger(Path.of(fichier));
            }
            case 2 -> {
                return false;
            }
            default -> ecrire("Choix inattendu.");
        }
        return true;
    }

    private void creerPartieDialogue() {
        String nom1 = demanderTexte("Nom du joueur 1 : ");
        String type1 = choisir("Type du joueur 1", List.of("Humain", "Ordinateur")) == 0
                ? "humain" : "ordinateur";
        String strategie1 = strategieSiOrdinateur(type1, 1);
        String nom2 = demanderTexte("Nom du joueur 2 : ");
        String type2 = choisir("Type du joueur 2", List.of("Humain", "Ordinateur")) == 0
                ? "humain" : "ordinateur";
        String strategie2 = strategieSiOrdinateur(type2, 2);
        boolean tactique = choisir("Cartes tactiques", List.of("Oui", "Non")) == 0;
        boolean extensions = choisir("Extensions", List.of("Oui", "Non")) == 0;
        int manches = choisir("Nombre de manches gagnantes", List.of("1", "2", "3")) + 1;
        Random random = graineChoisie();
        ConfigurationPartie configuration = creerConfiguration(tactique, extensions, manches);
        partie = Partie.nouvelle(configuration,
                creerJoueur(nom1, type1, strategie1),
                creerJoueur(nom2, type2, strategie2),
                random);
        ecrire("Partie démarrée.");
    }

    private String strategieSiOrdinateur(String type, int numero) {
        if (!estOrdinateur(type)) {
            return null;
        }
        int choix = choisir("Stratégie de l'ordinateur " + numero, List.of("Attaque", "Défense"));
        return choix == 0 ? "attaque" : "defense";
    }

    private Random graineChoisie() {
        int choix = choisir("Graine aléatoire", List.of("Au hasard", "Fixer une graine"));
        if (choix == 0) {
            return new Random();
        }
        while (true) {
            inviter("Graine : ");
            String texte = lireObligatoire().trim();
            try {
                return new Random(Long.parseLong(texte));
            } catch (NumberFormatException exception) {
                ecrire("Entrez un nombre entier.");
            }
        }
    }

    private boolean tourHumain() {
        while (true) {
            List<String> libelles = new ArrayList<>();
            List<String> codes = new ArrayList<>();
            remplirMenuTour(libelles, codes);
            int choix = choisir("Que voulez-vous faire ?", libelles);
            switch (codes.get(choix)) {
                case "poser" -> {
                    if (dialoguePoser()) {
                        return true;
                    }
                }
                case "ruse" -> {
                    if (dialogueRuse()) {
                        return true;
                    }
                }
                case "extension" -> {
                    if (dialogueExtension()) {
                        return true;
                    }
                }
                case "revendiquer" -> {
                    if (dialogueRevendiquer()) {
                        return true;
                    }
                }
                case "passer" -> {
                    jouer(Action.passer());
                    return true;
                }
                case "piocher" -> {
                    if (dialoguePiocher()) {
                        return true;
                    }
                }
                case "reposer" -> {
                    if (dialogueReposer()) {
                        return true;
                    }
                }
                case "sauvegarder" -> demanderSauvegarde();
                case "quitter" -> {
                    return false;
                }
                default -> ecrire("Choix inattendu.");
            }
        }
    }

    private void remplirMenuTour(List<String> libelles, List<String> codes) {
        switch (partie.getPhase()) {
            case JOUER -> {
                if (!cartesPosables().isEmpty()) {
                    ajouter(libelles, codes, "Poser une carte", "poser");
                }
                if (aUneRuse()) {
                    ajouter(libelles, codes, "Jouer une ruse", "ruse");
                }
                if (aUneExtension()) {
                    ajouter(libelles, codes, "Jouer une extension", "extension");
                }
                if (passageLegal()) {
                    ajouter(libelles, codes, "Passer", "passer");
                }
            }
            case REVENDIQUER -> {
                ajouter(libelles, codes, "Revendiquer une borne", "revendiquer");
                ajouter(libelles, codes, "Passer", "passer");
            }
            case PIOCHER -> ajouter(libelles, codes, "Piocher", "piocher");
            case DEFAUSSER_CHASSEUR -> ajouter(libelles, codes, "Reposer deux cartes", "reposer");
            case TERMINEE -> {
                // Le tour ne devrait pas être proposé.
            }
        }
        ajouter(libelles, codes, "Sauvegarder", "sauvegarder");
        ajouter(libelles, codes, "Quitter", "quitter");
    }

    private static void ajouter(List<String> libelles, List<String> codes, String libelle, String code) {
        libelles.add(libelle);
        codes.add(code);
    }

    private boolean dialoguePoser() {
        List<Carte> cartes = cartesPosables();
        if (cartes.isEmpty()) {
            ecrire("Aucune carte ne peut être posée.");
            return false;
        }
        int indexCarte = choisirAvecRetour("Quelle carte ?", libellesCartes(cartes));
        if (indexCarte < 0) {
            return false;
        }
        Carte carte = cartes.get(indexCarte);
        List<Integer> bornes = bornesLegales(carte);
        int indexBorne = choisirAvecRetour("Sur quelle borne ?", libellesBornes(bornes));
        if (indexBorne < 0) {
            return false;
        }
        jouer(Action.poser(carte, bornes.get(indexBorne)));
        return true;
    }

    private boolean dialogueRuse() {
        List<CarteTactique> ruses = rusesEnMain();
        if (ruses.isEmpty()) {
            ecrire("Aucune ruse en main.");
            return false;
        }
        List<String> libelles = new ArrayList<>();
        for (CarteTactique ruse : ruses) {
            libelles.add(ruse.libelle());
        }
        int index = choisirAvecRetour("Quelle ruse ?", libelles);
        if (index < 0) {
            return false;
        }
        return jouerRuseChoisie(ruses.get(index));
    }

    private boolean jouerRuseChoisie(CarteTactique carte) {
        return switch (carte.getType()) {
            case CHASSEUR_DE_TETE -> dialogueChasseur(carte);
            case BANSHEE -> dialogueBanshee(carte);
            case TRAITRE -> dialogueTraitre(carte);
            case STRATEGE -> dialogueStratege(carte);
            default -> {
                ecrire("Cette carte n'est pas une ruse.");
                yield false;
            }
        };
    }

    private boolean dialogueChasseur(CarteTactique carte) {
        List<TypePioche> tirage = new ArrayList<>();
        for (int etape = 1; etape <= 3; etape++) {
            List<String> libelles = new ArrayList<>();
            List<TypePioche> types = new ArrayList<>();
            if (reste(TypePioche.CLAN, tirage) > 0) {
                libelles.add("Clan");
                types.add(TypePioche.CLAN);
            }
            if (reste(TypePioche.TACTIQUE, tirage) > 0) {
                libelles.add("Tactique");
                types.add(TypePioche.TACTIQUE);
            }
            if (types.isEmpty()) {
                ecrire("Les pioches ne contiennent pas trois cartes.");
                return false;
            }
            int choix = choisirAvecRetour("Pioche " + etape + " sur 3", libelles);
            if (choix < 0) {
                return false;
            }
            tirage.add(types.get(choix));
        }
        jouer(Action.jouerRuse(carte, null, null, null, false, tirage));
        return true;
    }

    private int reste(TypePioche type, List<TypePioche> deja) {
        int reserves = partie.pioche(type).nombreCartesRestantes();
        for (TypePioche choisi : deja) {
            if (choisi == type) {
                reserves--;
            }
        }
        return reserves;
    }

    private boolean dialogueBanshee(CarteTactique carte) {
        List<CartePlacee> cibles = cartesVisables(partie.getAdversaire(partie.getJoueurCourant()), false);
        if (cibles.isEmpty()) {
            ecrire("Aucune carte adverse à défausser.");
            return false;
        }
        int choix = choisirAvecRetour("Quelle carte défausser ?", libellesPlacees(cibles));
        if (choix < 0) {
            return false;
        }
        jouer(Action.jouerRuse(carte, null, cibles.get(choix).carte().getId(), null, true, List.of()));
        return true;
    }

    private boolean dialogueTraitre(CarteTactique carte) {
        List<CartePlacee> cibles = cartesVisables(partie.getAdversaire(partie.getJoueurCourant()), true);
        if (cibles.isEmpty()) {
            ecrire("Aucune carte Clan adverse à déplacer.");
            return false;
        }
        int indexCible = choisirAvecRetour("Quelle carte Clan ramener ?", libellesPlacees(cibles));
        if (indexCible < 0) {
            return false;
        }
        String id = cibles.get(indexCible).carte().getId();
        List<Integer> bornes = new ArrayList<>();
        for (int position = 1; position <= ConfigurationPartie.NOMBRE_BORNES; position++) {
            Action action = Action.jouerRuse(carte, null, id, position, false, List.of());
            if (legale(action)) {
                bornes.add(position);
            }
        }
        if (bornes.isEmpty()) {
            ecrire("Aucune borne ne peut recevoir cette carte.");
            return false;
        }
        int indexBorne = choisirAvecRetour("Sur quelle borne la déposer ?", libellesBornes(bornes));
        if (indexBorne < 0) {
            return false;
        }
        jouer(Action.jouerRuse(carte, null, id, bornes.get(indexBorne), false, List.of()));
        return true;
    }

    private boolean dialogueStratege(CarteTactique carte) {
        List<CartePlacee> cibles = cartesVisables(partie.getJoueurCourant(), false);
        if (cibles.isEmpty()) {
            ecrire("Aucune de vos cartes n'est sur une borne libre.");
            return false;
        }
        int indexCible = choisirAvecRetour("Quelle carte déplacer ?", libellesPlacees(cibles));
        if (indexCible < 0) {
            return false;
        }
        String id = cibles.get(indexCible).carte().getId();
        int effet = choisirAvecRetour("Que faire de cette carte ?", List.of("Défausser", "Déplacer"));
        if (effet < 0) {
            return false;
        }
        if (effet == 0) {
            jouer(Action.jouerRuse(carte, null, id, null, true, List.of()));
            return true;
        }
        List<Integer> bornes = new ArrayList<>();
        for (int position = 1; position <= ConfigurationPartie.NOMBRE_BORNES; position++) {
            Action action = Action.jouerRuse(carte, null, id, position, false, List.of());
            if (legale(action)) {
                bornes.add(position);
            }
        }
        if (bornes.isEmpty()) {
            ecrire("Aucune autre borne ne peut recevoir cette carte.");
            return false;
        }
        int indexBorne = choisirAvecRetour("Vers quelle borne ?", libellesBornes(bornes));
        if (indexBorne < 0) {
            return false;
        }
        jouer(Action.jouerRuse(carte, null, id, bornes.get(indexBorne), false, List.of()));
        return true;
    }

    private boolean dialogueExtension() {
        List<CarteExtension> cartes = extensionsEnMain();
        if (cartes.isEmpty()) {
            ecrire("Aucune carte d'extension en main.");
            return false;
        }
        List<String> libelles = new ArrayList<>();
        for (CarteExtension carte : cartes) {
            libelles.add(carte.libelle());
        }
        int choix = choisirAvecRetour("Quelle extension ?", libelles);
        if (choix < 0) {
            return false;
        }
        jouer(Action.jouerExtension(cartes.get(choix)));
        return true;
    }

    private boolean dialogueRevendiquer() {
        List<Integer> bornes = bornesNonRevendiquees();
        if (bornes.isEmpty()) {
            ecrire("Toutes les bornes sont déjà revendiquées.");
            return false;
        }
        int index = choisirAvecRetour("Quelle borne revendiquer ?", libellesRevendication(bornes));
        if (index < 0) {
            return false;
        }
        int position = bornes.get(index);
        Joueur joueur = partie.getJoueurCourant();
        Borne borne = partie.getBorne(position);
        int capacite = partie.getRegles().capaciteBorne(borne);
        int taille = borne.getFormation(joueur).taille();
        if (taille < capacite) {
            ecrire("La borne " + position + " ne peut pas encore être revendiquée : "
                    + taille + " carte(s) sur " + capacite + ". La formation doit être complète.");
            return false;
        }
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
        int mode = choisir("Déclaration des troupes d'élite",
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
        return Couleur.values()[choisir("Couleur de " + tactique.libelle(), libelles)];
    }

    private int valeurChoisie(CarteTactique tactique) {
        if (tactique.getType() == TypeTactique.ESPION) {
            ecrire(tactique.libelle() + " vaut 7.");
            return 7;
        }
        int max = tactique.getType() == TypeTactique.PORTE_BOUCLIER ? 3 : 9;
        List<String> libelles = new ArrayList<>();
        for (int valeur = 1; valeur <= max; valeur++) {
            libelles.add(Integer.toString(valeur));
        }
        return choisir("Valeur de " + tactique.libelle(), libelles) + 1;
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
            ecrire("Aucune pioche disponible.");
            return false;
        }
        int choix = choisirAvecRetour("Quelle pioche ?", libelles);
        if (choix < 0) {
            return false;
        }
        jouer(Action.piocher(types.get(choix)));
        return true;
    }

    private boolean dialogueReposer() {
        List<Carte> main = new ArrayList<>(partie.getJoueurCourant().getMain());
        if (main.size() < 2) {
            ecrire("La main ne contient pas deux cartes.");
            return false;
        }
        int premiere = choisirAvecRetour("Première carte à reposer", libellesCartes(main));
        if (premiere < 0) {
            return false;
        }
        List<Carte> reste = new ArrayList<>(main);
        Carte retiree = reste.remove(premiere);
        int seconde = choisirAvecRetour("Deuxième carte à reposer", libellesCartes(reste));
        if (seconde < 0) {
            return false;
        }
        jouer(Action.rejeterChasseur(retiree, reste.get(seconde)));
        return true;
    }

    private void demanderSauvegarde() {
        inviter("Nom du fichier : ");
        String nom = lireObligatoire().trim();
        if (nom.isBlank()) {
            ecrire("Sauvegarde annulée.");
            return;
        }
        sauvegarder(new String[] {"sauvegarder", nom});
    }

    // Démarre une partie. La variante Experts n'est pas proposée.
    public void demarrer(String nom1, String type1, String nom2, String type2,
                         boolean tactique, boolean extensions, int manches, Random random) {
        ConfigurationPartie configuration = creerConfiguration(tactique, extensions, manches);
        partie = Partie.nouvelle(configuration,
                creerJoueur(nom1, type1, null),
                creerJoueur(nom2, type2, null),
                random);
        ecrire("Partie démarrée.");
    }

    private ConfigurationPartie creerConfiguration(boolean tactique, boolean extensions, int manches) {
        if (!extensions) {
            return new ConfigurationPartie(tactique, false, manches);
        }
        return new ConfigurationPartie(tactique, true, manches, CatalogueCartes.paquetExtension());
    }

    private Joueur creerJoueur(String nom, String type, String strategie) {
        String choix = type.trim().toLowerCase();
        if (choix.equals("humain") || choix.equals("h")) {
            return new JoueurHumain(nom);
        }
        if (estOrdinateur(choix)) {
            return new JoueurVirtuel(nom, strategieDe(strategie == null ? "attaque" : strategie));
        }
        throw new IllegalArgumentException("Type de joueur inconnu : " + type + ". Choisis humain ou ordinateur.");
    }

    private static boolean estOrdinateur(String type) {
        String choix = type.trim().toLowerCase();
        return choix.equals("ordinateur") || choix.equals("ordi") || choix.equals("o") || choix.equals("virtuel");
    }

    private static StrategieJeu strategieDe(String strategie) {
        return switch (strategie.trim().toLowerCase()) {
            case "attaque", "agressive", "agressif" -> new StrategieAttaque();
            case "defense", "défensive", "defensive", "défense" -> new StrategieDefense();
            default -> throw new IllegalArgumentException(
                    "Stratégie inconnue : " + strategie + ". Choisis attaque ou defense.");
        };
    }

    private void jouer(Action action) {
        if (partie.getPhase() == PhaseTour.TERMINEE) {
            ecrire("La partie est terminée.");
            return;
        }
        BilanAvantCoup avant = bilanAvantCoup();
        ResultatAction resultat = partie.executerAction(action);
        ecrire(resultat.message());
        annoncerFinDeManche(avant);
    }

    private void jouerTourVirtuel() {
        Joueur joueur = partie.getJoueurCourant();
        int tour = partie.getTour();
        BilanAvantCoup avant = bilanAvantCoup();
        List<String> lignes = new ArrayList<>();
        int garde = 0;
        while (garde++ < 12 && !partie.estTerminee() && partie.getJoueurCourant() == joueur) {
            ResultatAction resultat = partie.jouerCoupVirtuel();
            String ligne = ligneUtile(resultat.message());
            if (!ligne.isBlank()) {
                lignes.add(ligne);
            }
            if (partie.estTerminee() || partie.getJoueurCourant() != joueur || manchesOntChange(avant)) {
                break;
            }
        }
        ecrire(blocTour(tour, joueur.getNom(), lignes));
        annoncerFinDeManche(avant);
    }

    private static String blocTour(int tour, String nom, List<String> lignes) {
        StringBuilder texte = new StringBuilder();
        texte.append("Tour ").append(tour).append(" — ").append(nom);
        for (String ligne : lignes) {
            texte.append('\n').append("  ").append(ligne);
        }
        return texte.toString();
    }

    private static String ligneUtile(String message) {
        if (message == null) {
            return "";
        }
        String texte = message.trim();
        if (texte.startsWith("Fin des revendications.")) {
            texte = texte.substring("Fin des revendications.".length()).trim();
        }
        return texte;
    }

    private boolean manchesOntChange(BilanAvantCoup avant) {
        List<Joueur> joueurs = partie.getJoueurs();
        for (int i = 0; i < joueurs.size(); i++) {
            if (partie.getManchesRemportees(joueurs.get(i)) != avant.manches()[i]) {
                return true;
            }
        }
        return false;
    }

    private void annoncerFinDePartie() {
        List<Joueur> joueurs = partie.getJoueurs();
        int[] manches = new int[joueurs.size()];
        int[] scores = new int[joueurs.size()];
        int[] bornes = new int[joueurs.size()];
        for (int i = 0; i < joueurs.size(); i++) {
            Joueur joueur = joueurs.get(i);
            manches[i] = partie.getManchesRemportees(joueur);
            scores[i] = joueur.getScore();
            bornes[i] = partie.getVerificateurVictoire().nombreBornes(partie.getBornes(), joueur);
        }
        ecrire(affichage.annonceVainqueur("FIN DE LA PARTIE", partie.getVainqueur(), joueurs, manches, scores, bornes));
        attendreEntree();
    }

    private void annoncerFinDeManche(BilanAvantCoup avant) {
        if (partie.estTerminee()) {
            return;
        }
        List<Joueur> joueurs = partie.getJoueurs();
        int indexVainqueur = -1;
        for (int i = 0; i < joueurs.size(); i++) {
            if (partie.getManchesRemportees(joueurs.get(i)) > avant.manches[i]) {
                indexVainqueur = i;
            }
        }
        if (indexVainqueur < 0) {
            return;
        }
        int[] manches = new int[joueurs.size()];
        int[] scores = new int[joueurs.size()];
        int[] bornes = new int[joueurs.size()];
        for (int i = 0; i < joueurs.size(); i++) {
            manches[i] = partie.getManchesRemportees(joueurs.get(i));
            scores[i] = joueurs.get(i).getScore();
            bornes[i] = avant.bornes[i] + (i == indexVainqueur ? 1 : 0);
        }
        int numero = partie.getMancheCourante() - 1;
        ecrire(affichage.annonceVainqueur(
                "FIN DE LA MANCHE " + numero,
                joueurs.get(indexVainqueur),
                joueurs, manches, scores, bornes));
        ecrire("La manche suivante commence.");
        attendreEntree();
    }

    private BilanAvantCoup bilanAvantCoup() {
        List<Joueur> joueurs = partie.getJoueurs();
        int[] manches = new int[joueurs.size()];
        int[] bornes = new int[joueurs.size()];
        for (int i = 0; i < joueurs.size(); i++) {
            manches[i] = partie.getManchesRemportees(joueurs.get(i));
            bornes[i] = partie.getVerificateurVictoire().nombreBornes(partie.getBornes(), joueurs.get(i));
        }
        return new BilanAvantCoup(manches, bornes);
    }

    private void attendreEntree() {
        inviter("Appuyez sur Entrée pour continuer.");
        lireObligatoire();
    }

    private record BilanAvantCoup(int[] manches, int[] bornes) {
    }

    private void jouerRuse(String[] mots) {
        if (mots.length < 3) {
            throw new IllegalArgumentException("Usage : ruse <index> <effet> ...");
        }
        Carte carte = carteMain(entier(mots, 1));
        String effet = mots[2].toLowerCase();
        Action action = switch (effet) {
            case "chasseur" -> Action.jouerRuse(carte, null, null, null, false, List.of(
                    piocheMot(mots, 3), piocheMot(mots, 4), piocheMot(mots, 5)));
            case "banshee" -> Action.jouerRuse(carte, null, mots[3], null, true, List.of());
            case "traitre" -> Action.jouerRuse(carte, null, mots[3], entier(mots, 4), false, List.of());
            case "stratege" -> {
                boolean defausse = mots[4].equalsIgnoreCase("defausse");
                yield Action.jouerRuse(carte, null, mots[3], defausse ? null : entier(mots, 4), defausse, List.of());
            }
            default -> throw new IllegalArgumentException("Ruse inconnue : " + effet);
        };
        jouer(action);
    }

    private void extension(String[] mots) {
        Carte carte = carteMain(entier(mots, 1));
        if (!(carte instanceof CarteExtension extension)) {
            throw new IllegalArgumentException("Cette carte n'est pas une extension.");
        }
        jouer(Action.jouerExtension(extension));
    }

    private List<ChoixValeur> declarations(String[] mots) {
        List<ChoixValeur> choix = new ArrayList<>();
        for (int i = 2; i < mots.length; i++) {
            String[] couple = mots[i].split("=");
            if (couple.length != 2) {
                throw new IllegalArgumentException("Déclaration attendue : ID=COULEUR:VALEUR");
            }
            String[] valeur = couple[1].split(":");
            if (valeur.length != 2) {
                throw new IllegalArgumentException("Déclaration attendue : ID=COULEUR:VALEUR");
            }
            choix.add(new ChoixValeur(couple[0], Couleur.valueOf(valeur[0].toUpperCase()), Integer.parseInt(valeur[1])));
        }
        return choix;
    }

    private Carte carteMain(int indexAffiche) {
        List<Carte> main = partie.getJoueurCourant().getMain();
        if (indexAffiche < 1 || indexAffiche > main.size()) {
            throw new IllegalArgumentException("Index de carte hors de la main.");
        }
        return main.get(indexAffiche - 1);
    }

    private int entier(String[] mots, int index) {
        if (index >= mots.length) {
            throw new IllegalArgumentException("Paramètre manquant.");
        }
        return Integer.parseInt(mots[index]);
    }

    private TypePioche pioche(String[] mots) {
        if (mots.length < 2) {
            throw new IllegalArgumentException("Usage : piocher clan|tactique");
        }
        return piocheMot(mots, 1);
    }

    private TypePioche piocheMot(String[] mots, int index) {
        if (index >= mots.length) {
            throw new IllegalArgumentException("Pioche manquante.");
        }
        return switch (mots[index].toLowerCase()) {
            case "clan" -> TypePioche.CLAN;
            case "tactique" -> TypePioche.TACTIQUE;
            default -> throw new IllegalArgumentException("Pioche inconnue : " + mots[index]);
        };
    }

    private void sauvegarder(String[] mots) {
        if (partie == null) {
            ecrire("Aucune partie en cours.");
            return;
        }
        if (mots.length < 2) {
            ecrire("Usage : sauvegarder <fichier>");
            return;
        }
        try {
            GestionnaireSauvegarde.getInstance().sauvegarder(partie, Path.of(mots[1]));
            ecrire("Partie sauvegardée.");
        } catch (SauvegardeException exception) {
            ecrire(exception.getMessage());
        }
    }

    private void charger(Path fichier) {
        try {
            partie = GestionnaireSauvegarde.getInstance().charger(fichier);
            ecrire("Partie chargée.");
        } catch (SauvegardeException exception) {
            ecrire(exception.getMessage());
        }
    }

    private void exigerPartie(Runnable action) {
        if (partie == null) {
            ecrire("Aucune partie en cours.");
            return;
        }
        action.run();
    }

    private String demanderTexte(String invite) {
        while (true) {
            inviter(invite);
            String ligne = lireObligatoire().trim();
            if (!ligne.isBlank()) {
                return ligne;
            }
            ecrire("Cette réponse ne peut pas être vide.");
        }
    }

    private int choisir(String titre, List<String> options) {
        if (titre != null && !titre.isBlank()) {
            ecrire(titre);
        }
        return choisir(options);
    }

    private int choisir(List<String> options) {
        for (int i = 0; i < options.size(); i++) {
            ecrire("  " + (i + 1) + ". " + options.get(i));
        }
        while (true) {
            inviter("Choix : ");
            String ligne = lireObligatoire().trim();
            try {
                int numero = Integer.parseInt(ligne);
                if (numero >= 1 && numero <= options.size()) {
                    return numero - 1;
                }
            } catch (NumberFormatException exception) {
                // La ligne n'est pas un numéro : on redemande.
            }
            ecrire("Entrez un numéro entre 1 et " + options.size() + ".");
        }
    }

    private int choisirAvecRetour(String titre, List<String> options) {
        List<String> tout = new ArrayList<>(options);
        tout.add("Retour");
        int choix = choisir(titre, tout);
        return choix == options.size() ? -1 : choix;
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

    private List<Integer> bornesNonRevendiquees() {
        List<Integer> bornes = new ArrayList<>();
        for (Borne borne : partie.getBornes()) {
            if (!borne.estRevendiquee()) {
                bornes.add(borne.getPosition());
            }
        }
        return bornes;
    }

    private List<String> libellesRevendication(List<Integer> positions) {
        Joueur joueur = partie.getJoueurCourant();
        List<String> libelles = new ArrayList<>();
        for (int position : positions) {
            Borne borne = partie.getBorne(position);
            int capacite = partie.getRegles().capaciteBorne(borne);
            int taille = borne.getFormation(joueur).taille();
            String cartes = taille == 0 ? "vide" : cartesFormation(borne.getFormation(joueur));
            String etat = taille >= capacite ? "complète" : taille + "/" + capacite;
            libelles.add("Borne " + position + " — " + cartes + " (" + etat + ")");
        }
        return libelles;
    }

    private String cartesFormation(Formation formation) {
        StringBuilder texte = new StringBuilder();
        boolean premier = true;
        for (Carte carte : formation.getCartes()) {
            if (!premier) {
                texte.append(", ");
            }
            premier = false;
            texte.append(carte.libelle());
        }
        return texte.toString();
    }

    private boolean passageLegal() {
        return legale(Action.passer());
    }

    private boolean legale(Action action) {
        return partie.getRegles().verifierAction(partie, partie.getJoueurCourant(), action).valide();
    }

    private boolean aUneRuse() {
        return !rusesEnMain().isEmpty();
    }

    private List<CarteTactique> rusesEnMain() {
        List<CarteTactique> ruses = new ArrayList<>();
        for (Carte carte : partie.getJoueurCourant().getMain()) {
            if (carte instanceof CarteTactique tactique && tactique.estRuse()) {
                ruses.add(tactique);
            }
        }
        return ruses;
    }

    private boolean aUneExtension() {
        return !extensionsEnMain().isEmpty();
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

    private List<CartePlacee> cartesVisables(Joueur joueur, boolean clanSeulement) {
        List<CartePlacee> cartes = new ArrayList<>();
        for (Borne borne : partie.getBornes()) {
            if (borne.estRevendiquee()) {
                continue;
            }
            for (Carte carte : borne.getFormation(joueur).getCartes()) {
                if (clanSeulement && !(carte instanceof fr.utt.lo02.schotten.domain.CarteClan)) {
                    continue;
                }
                if (carte instanceof CarteExtension) {
                    continue;
                }
                cartes.add(new CartePlacee(carte, borne.getPosition()));
            }
            if (!clanSeulement && borne.getJoueurColin() == joueur && borne.getColinMaillard() != null) {
                cartes.add(new CartePlacee(borne.getColinMaillard(), borne.getPosition()));
            }
            if (!clanSeulement && borne.getJoueurBoue() == joueur && borne.getCombatDeBoue() != null) {
                cartes.add(new CartePlacee(borne.getCombatDeBoue(), borne.getPosition()));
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

    private List<String> libellesBornes(List<Integer> bornes) {
        List<String> libelles = new ArrayList<>();
        for (int borne : bornes) {
            libelles.add("Borne " + borne);
        }
        return libelles;
    }

    private List<String> libellesPlacees(List<CartePlacee> cartes) {
        List<String> libelles = new ArrayList<>();
        for (CartePlacee placee : cartes) {
            libelles.add("Borne " + placee.borne() + " — " + placee.carte().libelle());
        }
        return libelles;
    }

    private String lireObligatoire() {
        String ligne = lire();
        if (ligne == null) {
            throw new NoSuchElementException();
        }
        return ligne;
    }

    private String lire() {
        if (!scanner.hasNextLine()) {
            throw new NoSuchElementException();
        }
        return scanner.nextLine();
    }

    private void inviter(String texte) {
        try {
            sortie.append(texte);
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private void ecrire(String texte) {
        try {
            sortie.append(texte).append(System.lineSeparator());
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private record CartePlacee(Carte carte, int borne) {
    }

}
