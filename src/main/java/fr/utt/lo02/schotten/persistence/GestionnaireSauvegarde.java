package fr.utt.lo02.schotten.persistence;

import fr.utt.lo02.schotten.domain.Borne;
import fr.utt.lo02.schotten.domain.Carte;
import fr.utt.lo02.schotten.domain.CarteExtension;
import fr.utt.lo02.schotten.domain.CatalogueCartes;
import fr.utt.lo02.schotten.domain.ChoixValeur;
import fr.utt.lo02.schotten.domain.ConfigurationPartie;
import fr.utt.lo02.schotten.domain.ConstructeurPartie;
import fr.utt.lo02.schotten.domain.Couleur;
import fr.utt.lo02.schotten.domain.EtatPartie;
import fr.utt.lo02.schotten.domain.Formation;
import fr.utt.lo02.schotten.domain.Joueur;
import fr.utt.lo02.schotten.domain.JoueurVirtuel;
import fr.utt.lo02.schotten.domain.Partie;
import fr.utt.lo02.schotten.domain.PhaseTour;
import fr.utt.lo02.schotten.exceptions.SauvegardeException;
import fr.utt.lo02.schotten.strategy.StrategieAttaque;
import fr.utt.lo02.schotten.strategy.StrategieDefense;
import fr.utt.lo02.schotten.strategy.StrategieJeu;
import fr.utt.lo02.schotten.strategy.StrategieRepli;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Service unique de sauvegarde. Le format est un JSON explicite d'identifiants,
 * pas une sérialisation Java native.
 */
public final class GestionnaireSauvegarde {

    private static final GestionnaireSauvegarde INSTANCE = new GestionnaireSauvegarde();
    private static final int VERSION = 1;

    private GestionnaireSauvegarde() {
    }

    public static GestionnaireSauvegarde getInstance() {
        return INSTANCE;
    }

    public void sauvegarder(Partie partie, Path fichier) throws SauvegardeException {
        if (partie == null || fichier == null) {
            throw new SauvegardeException("Partie ou fichier manquant");
        }
        for (Joueur joueur : partie.getJoueurs()) {
            refuserExtension(joueur.getMain());
        }
        try {
            if (fichier.getParent() != null) {
                Files.createDirectories(fichier.getParent());
            }
            Files.writeString(fichier, Json.ecrire(versJson(partie)));
        } catch (IOException exception) {
            throw new SauvegardeException("Écriture impossible : " + fichier, exception);
        }
    }

    public Partie charger(Path fichier) throws SauvegardeException {
        if (fichier == null || !Files.isRegularFile(fichier)) {
            throw new SauvegardeException("Fichier introuvable : " + fichier);
        }
        String texte;
        try {
            texte = Files.readString(fichier);
        } catch (IOException exception) {
            throw new SauvegardeException("Lecture impossible : " + fichier, exception);
        }
        Object lu;
        try {
            lu = Json.lire(texte);
        } catch (RuntimeException exception) {
            throw new SauvegardeException("Sauvegarde illisible", exception);
        }
        try {
            return depuisJson(Json.objet(lu));
        } catch (SauvegardeException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new SauvegardeException("Sauvegarde incohérente : " + exception.getMessage(), exception);
        }
    }

    private Map<String, Object> versJson(Partie partie) throws SauvegardeException {
        Map<String, Object> racine = new LinkedHashMap<>();
        racine.put("version", VERSION);
        Map<String, Object> config = new LinkedHashMap<>();
        config.put("varianteTactique", partie.getConfiguration().isVarianteTactique());
        config.put("extensions", partie.getConfiguration().isExtensions());
        config.put("manchesGagnantes", partie.getConfiguration().getManchesGagnantes());
        racine.put("configuration", config);
        racine.put("etat", partie.getEtat().name());
        racine.put("phase", partie.getPhase().name());
        racine.put("indexJoueurCourant", partie.getIndexJoueurCourant());
        racine.put("tour", partie.getTour());
        racine.put("mancheCourante", partie.getMancheCourante());
        racine.put("compteurCompletion", partie.getCompteurCompletion());
        racine.put("carteJoueeCeTour", partie.isCarteJoueeCeTour());
        racine.put("manchesRemportees", List.of(
                partie.getManchesRemportees(partie.getJoueurs().get(0)),
                partie.getManchesRemportees(partie.getJoueurs().get(1))));
        racine.put("vainqueur", partie.getVainqueur() == null ? null : partie.indexDe(partie.getVainqueur()));
        List<Object> joueurs = new ArrayList<>();
        for (Joueur joueur : partie.getJoueurs()) {
            Map<String, Object> objet = new LinkedHashMap<>();
            objet.put("nom", joueur.getNom());
            objet.put("virtuel", joueur.estVirtuel());
            objet.put("strategie", joueur.estVirtuel() ? Partie.nomStrategie(joueur) : null);
            objet.put("score", joueur.getScore());
            objet.put("tactiques", joueur.getNbTactiquesJouees());
            objet.put("main", ids(joueur.getMain()));
            joueurs.add(objet);
        }
        racine.put("joueurs", joueurs);
        List<Object> bornes = new ArrayList<>();
        for (Borne borne : partie.getBornes()) {
            Map<String, Object> objet = new LinkedHashMap<>();
            objet.put("position", borne.getPosition());
            objet.put("proprietaire", borne.getProprietaire() == null ? null : partie.indexDe(borne.getProprietaire()));
            objet.put("colin", borne.getColinMaillard() == null ? null : borne.getColinMaillard().getId());
            objet.put("joueurColin", borne.getJoueurColin() == null ? null : partie.indexDe(borne.getJoueurColin()));
            objet.put("boue", borne.getCombatDeBoue() == null ? null : borne.getCombatDeBoue().getId());
            objet.put("joueurBoue", borne.getJoueurBoue() == null ? null : partie.indexDe(borne.getJoueurBoue()));
            List<Object> formations = new ArrayList<>();
            for (Joueur joueur : partie.getJoueurs()) {
                Formation formation = borne.getFormation(joueur);
                Map<String, Object> cote = new LinkedHashMap<>();
                cote.put("cartes", ids(formation.getCartes()));
                cote.put("ordre", formation.getOrdreCompletion());
                List<Object> resolutions = new ArrayList<>();
                for (ChoixValeur choix : formation.getResolutions().values()) {
                    Map<String, Object> declaration = new LinkedHashMap<>();
                    declaration.put("carte", choix.carteId());
                    declaration.put("couleur", choix.couleur().name());
                    declaration.put("valeur", choix.valeur());
                    resolutions.add(declaration);
                }
                cote.put("resolutions", resolutions);
                formations.add(cote);
            }
            objet.put("formations", formations);
            bornes.add(objet);
        }
        racine.put("bornes", bornes);
        racine.put("piocheClan", ids(partie.getPiocheClan().contenuDeHautEnBas()));
        racine.put("piocheTactique", ids(partie.getPiocheTactique().contenuDeHautEnBas()));
        racine.put("defausse", ids(partie.getDefausse()));
        return racine;
    }

    private Partie depuisJson(Map<String, Object> racine) throws SauvegardeException {
        if (Json.entier(racine.get("version")) != VERSION) {
            throw new SauvegardeException("Version de sauvegarde non prise en charge");
        }
        Map<String, Object> configJson = Json.objet(racine.get("configuration"));
        boolean tactique = Json.bool(configJson.get("varianteTactique"));
        boolean extensions = Json.bool(configJson.get("extensions"));
        if (extensions) {
            throw new SauvegardeException(
                    "Les cartes d'extension ne sont pas décrites dans les documents du projet : reprise impossible.");
        }
        ConfigurationPartie configuration = new ConfigurationPartie(
                tactique, false, Json.entier(configJson.get("manchesGagnantes")));
        List<Object> joueursJson = Json.liste(racine.get("joueurs"));
        if (joueursJson.size() != 2) {
            throw new SauvegardeException("La sauvegarde doit contenir deux joueurs");
        }
        Map<String, Object> premier = Json.objet(joueursJson.get(0));
        Map<String, Object> second = Json.objet(joueursJson.get(1));
        ConstructeurPartie constructeur = new ConstructeurPartie(
                configuration, Json.chaine(premier.get("nom")), Json.chaine(second.get("nom")));
        renseignerJoueur(constructeur, 0, premier);
        renseignerJoueur(constructeur, 1, second);
        List<Object> bornes = Json.liste(racine.get("bornes"));
        if (bornes.size() != 9) {
            throw new SauvegardeException("La sauvegarde doit contenir neuf bornes");
        }
        Set<String> vus = new HashSet<>();
        constructeur.main(0, cartes(Json.liste(premier.get("main")), vus));
        constructeur.main(1, cartes(Json.liste(second.get("main")), vus));
        for (Object brute : bornes) {
            Map<String, Object> borne = Json.objet(brute);
            int position = Json.entier(borne.get("position"));
            if (borne.get("proprietaire") != null) {
                constructeur.proprietaire(position, Json.entier(borne.get("proprietaire")));
            }
            if (borne.get("colin") != null) {
                Carte carte = carte(Json.chaine(borne.get("colin")), vus);
                constructeur.mode(Json.entier(borne.get("joueurColin")), position, (fr.utt.lo02.schotten.domain.CarteTactique) carte);
            }
            if (borne.get("boue") != null) {
                Carte carte = carte(Json.chaine(borne.get("boue")), vus);
                constructeur.mode(Json.entier(borne.get("joueurBoue")), position, (fr.utt.lo02.schotten.domain.CarteTactique) carte);
            }
            List<Object> formations = Json.liste(borne.get("formations"));
            if (formations.size() != 2) {
                throw new SauvegardeException("Chaque borne a deux côtés");
            }
            for (int cote = 0; cote < 2; cote++) {
                Map<String, Object> formation = Json.objet(formations.get(cote));
                List<Carte> cartes = cartes(Json.liste(formation.get("cartes")), vus);
                if (!cartes.isEmpty()) {
                    constructeur.poser(cote, position, cartes.toArray(Carte[]::new));
                }
                if (formation.get("ordre") != null) {
                    constructeur.ordreCompletion(cote, position, Json.entier(formation.get("ordre")));
                }
                List<ChoixValeur> resolutions = new ArrayList<>();
                for (Object declarationBrute : Json.liste(formation.get("resolutions"))) {
                    Map<String, Object> declaration = Json.objet(declarationBrute);
                    resolutions.add(new ChoixValeur(
                            Json.chaine(declaration.get("carte")),
                            Couleur.valueOf(Json.chaine(declaration.get("couleur"))),
                            Json.entier(declaration.get("valeur"))));
                }
                if (!resolutions.isEmpty()) {
                    constructeur.resolutions(cote, position, resolutions);
                }
            }
        }
        constructeur.piocheClan(cartes(Json.liste(racine.get("piocheClan")), vus));
        constructeur.piocheTactique(cartes(Json.liste(racine.get("piocheTactique")), vus));
        constructeur.defausse(cartes(Json.liste(racine.get("defausse")), vus));
        verifierPaquetComplet(vus, tactique);
        constructeur.etat(EtatPartie.valueOf(Json.chaine(racine.get("etat"))));
        constructeur.phase(PhaseTour.valueOf(Json.chaine(racine.get("phase"))));
        constructeur.joueurCourant(Json.entier(racine.get("indexJoueurCourant")));
        constructeur.tour(Json.entier(racine.get("tour")));
        constructeur.manche(Json.entier(racine.get("mancheCourante")));
        constructeur.carteJouee(Json.bool(racine.get("carteJoueeCeTour")));
        List<Object> manches = Json.liste(racine.get("manchesRemportees"));
        constructeur.manchesRemportees(Json.entier(manches.get(0)), Json.entier(manches.get(1)));
        if (racine.get("vainqueur") != null) {
            constructeur.vainqueur(Json.entier(racine.get("vainqueur")));
        }
        return constructeur.construire();
    }

    private void renseignerJoueur(ConstructeurPartie constructeur, int index, Map<String, Object> json)
            throws SauvegardeException {
        constructeur.score(index, Json.entier(json.get("score")));
        constructeur.tactiquesJouees(index, Json.entier(json.get("tactiques")));
        if (Json.bool(json.get("virtuel"))) {
            if (json.get("strategie") == null) {
                throw new SauvegardeException("Stratégie manquante pour un joueur virtuel");
            }
            constructeur.virtuel(index, strategie(Json.chaine(json.get("strategie"))));
        }
    }

    private StrategieJeu strategie(String nom) throws SauvegardeException {
        return switch (nom) {
            case "StrategieAttaque" -> new StrategieAttaque();
            case "StrategieDefense" -> new StrategieDefense();
            case "StrategieRepli" -> new StrategieRepli();
            default -> throw new SauvegardeException("Stratégie inconnue : " + nom);
        };
    }

    private List<Carte> cartes(List<Object> ids, Set<String> vus) throws SauvegardeException {
        List<Carte> cartes = new ArrayList<>();
        for (Object id : ids) {
            cartes.add(carte(Json.chaine(id), vus));
        }
        return cartes;
    }

    private Carte carte(String id, Set<String> vus) throws SauvegardeException {
        if (!vus.add(id)) {
            throw new SauvegardeException("Carte dupliquée : " + id);
        }
        try {
            return CatalogueCartes.parId(id);
        } catch (RuntimeException exception) {
            throw new SauvegardeException("Carte inconnue : " + id, exception);
        }
    }

    private void verifierPaquetComplet(Set<String> presents, boolean tactique) throws SauvegardeException {
        Set<String> attendus = new HashSet<>();
        for (Carte carte : CatalogueCartes.paquetClan()) {
            attendus.add(carte.getId());
        }
        if (tactique) {
            for (Carte carte : CatalogueCartes.paquetTactique()) {
                attendus.add(carte.getId());
            }
        }
        if (!attendus.equals(presents)) {
            throw new SauvegardeException("Le paquet sauvegardé ne correspond pas aux cartes de la variante");
        }
    }

    private void refuserExtension(List<Carte> cartes) throws SauvegardeException {
        for (Carte carte : cartes) {
            if (carte instanceof CarteExtension) {
                throw new SauvegardeException(
                        "La sauvegarde d'une carte d'extension est refusée : son effet n'est pas fixé par les documents.");
            }
        }
    }

    private List<String> ids(List<Carte> cartes) throws SauvegardeException {
        refuserExtension(cartes);
        List<String> ids = new ArrayList<>();
        for (Carte carte : cartes) {
            ids.add(carte.getId());
        }
        return ids;
    }
}
