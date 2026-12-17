package fr.utt.lo02.schotten.rules;

import fr.utt.lo02.schotten.domain.Action;
import fr.utt.lo02.schotten.domain.Borne;
import fr.utt.lo02.schotten.domain.Carte;
import fr.utt.lo02.schotten.domain.CarteClan;
import fr.utt.lo02.schotten.domain.CarteExtension;
import fr.utt.lo02.schotten.domain.CarteTactique;
import fr.utt.lo02.schotten.domain.Joueur;
import fr.utt.lo02.schotten.domain.Partie;
import fr.utt.lo02.schotten.domain.PhaseTour;
import fr.utt.lo02.schotten.domain.TypePioche;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

// Énumère des actions légales et déterministes. Les revendications proposées sont celles que l'arbitre accepterait.
public final class GenerateurActions implements java.io.Serializable {

    private static final long serialVersionUID = 1L;

    private final ChoixTactiques choixTactiques;

    public GenerateurActions() {
        EvaluateurCombinaison evaluateur = new EvaluateurCombinaison();
        this.choixTactiques = new ChoixTactiques(evaluateur);
    }

    public List<Action> generer(Partie partie, Joueur joueur) {
        List<Action> actions = new ArrayList<>();
        switch (partie.getPhase()) {
            case DEFAUSSER_CHASSEUR -> ajouterRejets(partie, joueur, actions);
            case PIOCHER -> ajouterPioches(partie, joueur, actions);
            case REVENDIQUER -> {
                ajouterRevendications(partie, joueur, actions);
                actions.add(Action.passer());
            }
            case JOUER -> {
                ajouterPoses(partie, joueur, actions);
                if (aucunePose(actions)) {
                    ajouterRusesDeSecours(partie, joueur, actions);
                }
                if (partie.getRegles().verifierAction(partie, joueur, Action.passer()).valide()) {
                    actions.add(Action.passer());
                }
            }
            default -> {
                // Partie terminée : aucune action.
            }
        }
        return List.copyOf(actions);
    }

    private void ajouterPoses(Partie partie, Joueur joueur, List<Action> actions) {
        List<Carte> main = new ArrayList<>(joueur.getMain());
        main.sort(Comparator.comparing(Carte::getId));
        for (Carte carte : main) {
            if (carte instanceof CarteExtension) {
                Action action = Action.jouerExtension((CarteExtension) carte);
                if (partie.getRegles().verifierAction(partie, joueur, action).valide()) {
                    actions.add(action);
                }
                continue;
            }
            for (Borne borne : partie.getBornes()) {
                Action action = Action.poser(carte, borne.getPosition());
                if (partie.getRegles().verifierAction(partie, joueur, action).valide()) {
                    actions.add(action);
                }
            }
        }
    }

    private void ajouterRevendications(Partie partie, Joueur joueur, List<Action> actions) {
        for (Borne borne : partie.getBornes()) {
            int capacite = partie.getRegles().capaciteBorne(borne);
            if (borne.estRevendiquee() || borne.getFormation(joueur).taille() < capacite) {
                continue;
            }
            List<fr.utt.lo02.schotten.domain.ChoixValeur> choix = choixTactiques.maximiser(
                    borne.getFormation(joueur).getCartes(), borne.contexte());
            Action action = Action.revendiquer(borne.getPosition(), choix);
            if (!partie.getRegles().verifierAction(partie, joueur, action).valide()) {
                continue;
            }
            if (partie.previsualiserRevendication(joueur, borne.getPosition(), choix).acceptee()) {
                actions.add(action);
            }
        }
    }

    private void ajouterPioches(Partie partie, Joueur joueur, List<Action> actions) {
        for (TypePioche type : TypePioche.values()) {
            Action action = Action.piocher(type);
            if (partie.getRegles().verifierAction(partie, joueur, action).valide()) {
                actions.add(action);
            }
        }
    }

    private void ajouterRejets(Partie partie, Joueur joueur, List<Action> actions) {
        List<Carte> main = new ArrayList<>(joueur.getMain());
        main.sort(Comparator.comparingInt(GenerateurActions::puissance).thenComparing(Carte::getId));
        for (int i = 0; i < main.size(); i++) {
            for (int j = i + 1; j < main.size(); j++) {
                Action action = Action.rejeterChasseur(main.get(i), main.get(j));
                if (partie.getRegles().verifierAction(partie, joueur, action).valide()) {
                    actions.add(action);
                }
            }
        }
    }

    private void ajouterRusesDeSecours(Partie partie, Joueur joueur, List<Action> actions) {
        for (Carte carte : joueur.getMain()) {
            if (!(carte instanceof CarteTactique tactique) || !tactique.estRuse()) {
                continue;
            }
            switch (tactique.getType()) {
                case CHASSEUR_DE_TETE -> ajouterChasseur(partie, joueur, tactique, actions);
                case BANSHEE -> ajouterBanshee(partie, joueur, tactique, actions);
                case TRAITRE -> ajouterTraitre(partie, joueur, tactique, actions);
                case STRATEGE -> ajouterStratege(partie, joueur, tactique, actions);
                default -> {
                    // Autres cartes : pas une ruse.
                }
            }
        }
    }

    private void ajouterChasseur(Partie partie, Joueur joueur, CarteTactique carte, List<Action> actions) {
        List<TypePioche> tirage = new ArrayList<>(3);
        int tactiques = partie.getPiocheTactique().nombreCartesRestantes();
        int clans = partie.getPiocheClan().nombreCartesRestantes();
        while (tirage.size() < 3 && tactiques > 0) {
            tirage.add(TypePioche.TACTIQUE);
            tactiques--;
        }
        while (tirage.size() < 3 && clans > 0) {
            tirage.add(TypePioche.CLAN);
            clans--;
        }
        if (tirage.size() < 3) {
            return;
        }
        Action action = Action.jouerRuse(carte, null, null, null, false, tirage);
        if (partie.getRegles().verifierAction(partie, joueur, action).valide()) {
            actions.add(action);
        }
    }

    private void ajouterBanshee(Partie partie, Joueur joueur, CarteTactique carte, List<Action> actions) {
        Carte cible = carteAdverseLaPlusForte(partie, joueur);
        if (cible == null) {
            return;
        }
        Action action = Action.jouerRuse(carte, null, cible.getId(), null, true, List.of());
        if (partie.getRegles().verifierAction(partie, joueur, action).valide()) {
            actions.add(action);
        }
    }

    private void ajouterTraitre(Partie partie, Joueur joueur, CarteTactique carte, List<Action> actions) {
        Carte cible = null;
        for (Borne borne : partie.getBornes()) {
            if (borne.estRevendiquee()) {
                continue;
            }
            for (Carte posee : borne.getFormation(partie.getAdversaire(joueur)).getCartes()) {
                if (posee instanceof CarteClan clan && (cible == null || clan.getValeur() > ((CarteClan) cible).getValeur())) {
                    cible = clan;
                }
            }
        }
        if (cible == null) {
            return;
        }
        for (Borne destination : partie.getBornes()) {
            Action action = Action.jouerRuse(carte, null, cible.getId(), destination.getPosition(), false, List.of());
            if (partie.getRegles().verifierAction(partie, joueur, action).valide()) {
                actions.add(action);
                return;
            }
        }
    }

    private void ajouterStratege(Partie partie, Joueur joueur, CarteTactique carte, List<Action> actions) {
        for (Borne source : partie.getBornes()) {
            if (source.estRevendiquee()) {
                continue;
            }
            for (Carte posee : source.getFormation(joueur).getCartes()) {
                Action defausse = Action.jouerRuse(carte, source.getPosition(), posee.getId(), null, true, List.of());
                if (partie.getRegles().verifierAction(partie, joueur, defausse).valide()) {
                    actions.add(defausse);
                    return;
                }
            }
        }
    }

    private Carte carteAdverseLaPlusForte(Partie partie, Joueur joueur) {
        Carte meilleure = null;
        int force = Integer.MIN_VALUE;
        Joueur adversaire = partie.getAdversaire(joueur);
        for (Borne borne : partie.getBornes()) {
            if (borne.estRevendiquee()) {
                continue;
            }
            for (Carte carte : borne.getFormation(adversaire).getCartes()) {
                int valeur = puissance(carte);
                if (valeur > force) {
                    force = valeur;
                    meilleure = carte;
                }
            }
        }
        return meilleure;
    }

    private boolean aucunePose(List<Action> actions) {
        for (Action action : actions) {
            if (action.getType() == fr.utt.lo02.schotten.domain.TypeAction.PLACER_CARTE
                    || action.getCarte() instanceof CarteExtension) {
                return false;
            }
        }
        return true;
    }

    public static int puissance(Carte carte) {
        if (carte instanceof CarteClan clan) {
            return clan.getValeur();
        }
        if (carte instanceof CarteTactique tactique) {
            return switch (tactique.getType()) {
                case JOKER -> 8;
                case ESPION -> 7;
                case PORTE_BOUCLIER -> 2;
                default -> 0;
            };
        }
        return 0;
    }
}
