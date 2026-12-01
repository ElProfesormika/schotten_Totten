package fr.utt.lo02.schotten.rules;

import fr.utt.lo02.schotten.domain.Carte;
import fr.utt.lo02.schotten.domain.CarteClan;
import fr.utt.lo02.schotten.domain.CarteTactique;
import fr.utt.lo02.schotten.domain.CategorieTactique;
import fr.utt.lo02.schotten.domain.Combinaison;
import fr.utt.lo02.schotten.domain.ContexteEvaluation;
import fr.utt.lo02.schotten.domain.TypeTactique;
import fr.utt.lo02.schotten.domain.ValeurEffective;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Détermine si l'adversaire peut encore constituer une formation strictement
 * plus forte que celle du demandeur.
 *
 * <p>Le livret limite la preuve aux cartes déjà posées : les cartes encore
 * en main ou dans les pioches sont considérées comme accessibles, y compris
 * celles de la main du demandeur. Les cartes déjà posées et la défausse ne
 * le sont pas. Un second joker est exclu si l'adversaire en a déjà un de
 * son côté. La limite « une tactique de plus » n'est pas utilisée dans la
 * preuve : elle peut être levée plus tard, et ne serait donc pas irréfutable.
 */
public final class ProuveurRevendication {

    private final EvaluateurCombinaison evaluateur;

    public ProuveurRevendication(EvaluateurCombinaison evaluateur) {
        this.evaluateur = evaluateur;
    }

    public boolean peutStrictementBattre(List<Carte> dejaPosees, List<Carte> pool, int capacite,
                                         Combinaison cible, ContexteEvaluation contexte,
                                         boolean jokerDejaSurLeCote) {
        if (!contexte.colinMaillard()
                && cible.getType() == fr.utt.lo02.schotten.domain.TypeCombinaison.SUITE_COULEUR
                && cible.getSomme() >= 24) {
            return false;
        }
        if (dejaPosees.size() > capacite) {
            return false;
        }
        int manquantes = capacite - dejaPosees.size();
        if (contexte.colinMaillard()) {
            return sommeMaximale(dejaPosees, pool, manquantes, jokerDejaSurLeCote) > cible.getSomme();
        }
        if (manquantes == 0) {
            return maximum(dejaPosees, contexte).compareTo(cible) > 0;
        }
        List<Carte> disponibles = filtrerPool(pool, jokerDejaSurLeCote || contientJoker(dejaPosees));
        return choisir(dejaPosees, disponibles, 0, manquantes, new ArrayList<>(), cible, contexte);
    }

    private boolean choisir(List<Carte> base, List<Carte> pool, int depuis, int restantes,
                            List<Carte> choisis, Combinaison cible, ContexteEvaluation contexte) {
        if (restantes == 0) {
            List<Carte> formation = new ArrayList<>(base.size() + choisis.size());
            formation.addAll(base);
            formation.addAll(choisis);
            return maximum(formation, contexte).compareTo(cible) > 0;
        }
        for (int i = depuis; i <= pool.size() - restantes; i++) {
            choisis.add(pool.get(i));
            if (choisir(base, pool, i + 1, restantes - 1, choisis, cible, contexte)) {
                return true;
            }
            choisis.remove(choisis.size() - 1);
        }
        return false;
    }

    Combinaison maximum(List<Carte> cartes, ContexteEvaluation contexte) {
        List<ValeurEffective> fixes = new ArrayList<>();
        List<CarteTactique> libres = new ArrayList<>();
        for (Carte carte : cartes) {
            if (carte instanceof CarteClan clan) {
                fixes.add(new ValeurEffective(clan.getCouleur(), clan.getValeur()));
            } else if (carte instanceof CarteTactique tactique && tactique.estTroupeElite()) {
                libres.add(tactique);
            } else {
                throw new IllegalArgumentException("Carte inutilisable dans une formation : " + carte);
            }
        }
        return meilleurAssignement(fixes, libres, 0, contexte, null);
    }

    private Combinaison meilleurAssignement(List<ValeurEffective> fixes, List<CarteTactique> libres,
                                            int index, ContexteEvaluation contexte, Combinaison meilleur) {
        if (index == libres.size()) {
            Combinaison candidat = evaluateur.evaluer(fixes, contexte);
            if (meilleur == null || candidat.compareTo(meilleur) > 0) {
                return candidat;
            }
            return meilleur;
        }
        Combinaison courant = meilleur;
        for (var choix : ResolutionCartes.choixPossibles(libres.get(index))) {
            fixes.add(new ValeurEffective(choix.couleur(), choix.valeur()));
            courant = meilleurAssignement(fixes, libres, index + 1, contexte, courant);
            fixes.remove(fixes.size() - 1);
        }
        return courant;
    }

    private int sommeMaximale(List<Carte> deja, List<Carte> pool, int manquantes, boolean jokerDeja) {
        List<Integer> valeurs = new ArrayList<>();
        for (Carte carte : deja) {
            valeurs.add(valeurMaximale(carte));
        }
        List<Carte> disponibles = filtrerPool(pool, jokerDeja || contientJoker(deja));
        disponibles.sort(Comparator.comparingInt(this::valeurMaximale).reversed());
        for (int i = 0; i < manquantes && i < disponibles.size(); i++) {
            valeurs.add(valeurMaximale(disponibles.get(i)));
        }
        if (valeurs.size() < deja.size() + manquantes) {
            return Integer.MIN_VALUE;
        }
        int total = 0;
        for (int valeur : valeurs) {
            total += valeur;
        }
        return total;
    }

    private int valeurMaximale(Carte carte) {
        if (carte instanceof CarteClan clan) {
            return clan.getValeur();
        }
        if (carte instanceof CarteTactique tactique) {
            return switch (tactique.getType()) {
                case JOKER -> 9;
                case ESPION -> 7;
                case PORTE_BOUCLIER -> 3;
                default -> 0;
            };
        }
        return 0;
    }

    private List<Carte> filtrerPool(List<Carte> pool, boolean interdireJoker) {
        List<Carte> disponibles = new ArrayList<>();
        boolean jokerPris = interdireJoker;
        List<Carte> tries = new ArrayList<>(pool);
        tries.sort(Comparator.comparing(Carte::getId));
        for (Carte carte : tries) {
            if (carte instanceof CarteClan) {
                disponibles.add(carte);
            } else if (carte instanceof CarteTactique tactique
                    && tactique.getCategorie() == CategorieTactique.TROUPE_ELITE) {
                if (tactique.getType() == TypeTactique.JOKER) {
                    if (jokerPris) {
                        continue;
                    }
                    jokerPris = true;
                }
                disponibles.add(carte);
            }
        }
        return disponibles;
    }

    private boolean contientJoker(List<Carte> cartes) {
        for (Carte carte : cartes) {
            if (ResolutionCartes.estJoker(carte)) {
                return true;
            }
        }
        return false;
    }
}
