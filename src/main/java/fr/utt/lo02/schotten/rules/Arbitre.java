package fr.utt.lo02.schotten.rules;

import fr.utt.lo02.schotten.domain.Borne;
import fr.utt.lo02.schotten.domain.Carte;
import fr.utt.lo02.schotten.domain.CarteTactique;
import fr.utt.lo02.schotten.domain.ChoixValeur;
import fr.utt.lo02.schotten.domain.Combinaison;
import fr.utt.lo02.schotten.domain.ConfigurationPartie;
import fr.utt.lo02.schotten.domain.ContexteEvaluation;
import fr.utt.lo02.schotten.domain.Formation;
import fr.utt.lo02.schotten.domain.Joueur;
import fr.utt.lo02.schotten.domain.MotifRefus;
import fr.utt.lo02.schotten.domain.Partie;
import fr.utt.lo02.schotten.domain.ResultatRevendication;
import fr.utt.lo02.schotten.domain.ValeurEffective;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Vérifie les revendications et les conditions de victoire d’une manche.
 *
 * <p>Si les deux formations sont complètes, l'arbitre les compare. À égalité,
 * le joueur qui a terminé sa formation en premier a l'avantage. Si la
 * revendication est refusée, la borne reste disponible.
 * Si la formation adverse est incomplète, le demandeur peut gagner la borne
 * lorsque les cartes encore disponibles ne permettent plus de le battre.
 */
public final class Arbitre {

    private final EvaluateurCombinaison evaluateur;
    private final ProuveurRevendication prouveur;
    private final ReglesPartie regles;

    public Arbitre(ReglesPartie regles) {
        this(regles, new EvaluateurCombinaison());
    }

    public Arbitre(ReglesPartie regles, EvaluateurCombinaison evaluateur) {
        this.regles = regles;
        this.evaluateur = evaluateur;
        this.prouveur = new ProuveurRevendication(evaluateur);
    }

    public ResultatRevendication verifierRevendication(Partie partie, Joueur demandeur, Borne borne,
                                                       List<ChoixValeur> choix) {
        if (borne.estRevendiquee()) {
            return ResultatRevendication.refusee(MotifRefus.BORNE_REVENDIQUEE,
                    "La borne " + borne.getPosition() + " est déjà attribuée.");
        }
        int capacite = regles.capaciteBorne(borne);
        Formation mienne = borne.getFormation(demandeur);
        Joueur adversaire = partie.getAdversaire(demandeur);
        Formation sienne = borne.getFormation(adversaire);
        if (mienne.taille() < capacite) {
            return ResultatRevendication.refusee(MotifRefus.FORMATION_INCOMPLETE,
                    "Votre formation sur la borne " + borne.getPosition() + " n'est pas complète.");
        }
        List<ChoixValeur> declarations = choix == null ? List.of() : choix;
        String erreur = declarationInvalide(mienne.getCartes(), declarations);
        if (erreur != null) {
            return ResultatRevendication.refusee(MotifRefus.DECLARATION_ILLEGALE, erreur);
        }
        ContexteEvaluation contexte = borne.contexte();
        List<ValeurEffective> valeurs;
        try {
            valeurs = ResolutionCartes.resoudre(mienne.getCartes(), declarations);
        } catch (IllegalArgumentException exception) {
            return ResultatRevendication.refusee(MotifRefus.DECLARATION_ILLEGALE, exception.getMessage());
        }
        Combinaison mienneCombinaison = evaluateur.evaluer(valeurs, contexte);
        if (sienne.taille() >= capacite) {
            return comparerCompletes(mienne, sienne, mienneCombinaison, contexte);
        }
        List<Carte> pool = partie.cartesAccessiblesPourPreuve(adversaire);
        boolean peutBattre = prouveur.peutStrictementBattre(
                sienne.getCartes(), pool, capacite, mienneCombinaison, contexte,
                partie.coteContientJoker(adversaire));
        if (peutBattre) {
            return ResultatRevendication.refusee(MotifRefus.REVENDICATION_REFUSEE,
                    "L'adversaire peut encore battre " + mienneCombinaison + " sur la borne "
                            + borne.getPosition() + ".");
        }
        return ResultatRevendication.gagnee(
                "Revendication anticipée acceptée : " + mienneCombinaison
                        + " ne peut plus être battue sur la borne " + borne.getPosition() + ".");
    }

    private ResultatRevendication comparerCompletes(Formation mienne, Formation sienne,
                                                    Combinaison mienneCombinaison, ContexteEvaluation contexte) {
        Combinaison adverse = prouveur.maximum(sienne.getCartes(), contexte);
        int comparaison = evaluateur.comparer(mienneCombinaison, adverse);
        if (comparaison > 0) {
            return ResultatRevendication.gagnee(mienneCombinaison + " l'emporte sur " + adverse + ".");
        }
        if (comparaison < 0) {
            return ResultatRevendication.refusee(MotifRefus.REVENDICATION_REFUSEE,
                    adverse + " est plus forte que " + mienneCombinaison + ".");
        }
        Integer ordreDemandeur = mienne.getOrdreCompletion();
        Integer ordreAdverse = sienne.getOrdreCompletion();
        if (ordreDemandeur != null && ordreAdverse != null && ordreDemandeur < ordreAdverse) {
            return ResultatRevendication.gagnee(
                    "Égalité " + mienneCombinaison + " : la formation a été complétée en premier.");
        }
        return ResultatRevendication.refusee(MotifRefus.REVENDICATION_REFUSEE,
                "Égalité " + mienneCombinaison + " : l'adversaire a complété sa formation en premier.");
    }

    private String declarationInvalide(List<Carte> cartes, List<ChoixValeur> choix) {
        List<String> attendus = new ArrayList<>();
        for (Carte carte : cartes) {
            if (carte instanceof CarteTactique tactique && tactique.estTroupeElite()) {
                attendus.add(carte.getId());
            }
        }
        if (choix.size() != attendus.size()) {
            return "Chaque troupe d'élite de la formation doit être déclarée, et aucune autre.";
        }
        for (String id : attendus) {
            boolean trouve = false;
            for (ChoixValeur declaration : choix) {
                if (declaration.carteId().equals(id)) {
                    trouve = true;
                    break;
                }
            }
            if (!trouve) {
                return "Déclaration manquante pour " + id + ".";
            }
        }
        return null;
    }

    public EvaluateurCombinaison getEvaluateur() {
        return evaluateur;
    }

    public boolean aGagne(Partie partie, Joueur joueur) {
        return possedeCinqBornes(partie, joueur) || possedeTroisAdjacentes(partie, joueur);
    }

    public boolean possedeCinqBornes(Partie partie, Joueur joueur) {
        return nombreBornes(partie.getBornes(), joueur) >= ConfigurationPartie.BORNES_VICTOIRE_DISPERSEES;
    }

    public boolean possedeTroisAdjacentes(Partie partie, Joueur joueur) {
        List<Borne> bornes = partie.getBornes();
        int consecutives = 0;
        for (Borne borne : bornes) {
            consecutives = borne.getProprietaire() == joueur ? consecutives + 1 : 0;
            if (consecutives == ConfigurationPartie.BORNES_VICTOIRE_ADJACENTES) {
                return true;
            }
        }
        return false;
    }

    public int nombreBornes(List<Borne> bornes, Joueur joueur) {
        int total = 0;
        for (Borne borne : bornes) {
            if (borne.getProprietaire() == joueur) {
                total++;
            }
        }
        return total;
    }

    public Optional<Joueur> vainqueur(Partie partie) {
        for (Joueur joueur : partie.getJoueurs()) {
            if (aGagne(partie, joueur)) {
                return Optional.of(joueur);
            }
        }
        return Optional.empty();
    }
}
