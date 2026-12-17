package fr.utt.lo02.schotten.domain;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

// Une des neuf bornes. Deux côtés, un par joueur. Un mode de combat éventuel est posé sur la tuile et ne compte pas dans la formation.
public final class Borne implements java.io.Serializable {

    private static final long serialVersionUID = 1L;

    private final int position;
    private final Map<Joueur, Formation> formations = new LinkedHashMap<>();
    private Joueur proprietaire;
    private CarteTactique colinMaillard;
    private CarteTactique combatDeBoue;
    private Joueur joueurColin;
    private Joueur joueurBoue;

    public Borne(int position) {
        if (position < 1 || position > ConfigurationPartie.NOMBRE_BORNES) {
            throw new IllegalArgumentException("Position de borne : " + position);
        }
        this.position = position;
    }

    public void preparer(Joueur premier, Joueur second) {
        formations.clear();
        formations.put(Objects.requireNonNull(premier), new Formation());
        formations.put(Objects.requireNonNull(second), new Formation());
        proprietaire = null;
        colinMaillard = null;
        combatDeBoue = null;
        joueurColin = null;
        joueurBoue = null;
    }

    public int getPosition() {
        return position;
    }

    public Formation getFormation(Joueur joueur) {
        Formation formation = formations.get(joueur);
        if (formation == null) {
            throw new IllegalArgumentException("Ce joueur n'a pas de côté sur la borne " + position);
        }
        return formation;
    }

    public void ajouterCarte(Joueur joueur, Carte carte, int capaciteMax) {
        if (estRevendiquee()) {
            throw new IllegalStateException("Borne déjà revendiquée");
        }
        getFormation(joueur).ajouterCarte(carte, capaciteMax);
    }

    public boolean estComplete(Joueur joueur, int capacite) {
        return getFormation(joueur).estComplete(capacite);
    }

    public boolean estRevendiquee() {
        return proprietaire != null;
    }

    public void attribuerA(Joueur joueur) {
        if (joueur == null) {
            throw new IllegalArgumentException("propriétaire");
        }
        if (!formations.containsKey(joueur)) {
            throw new IllegalArgumentException("Joueur étranger à la borne");
        }
        if (proprietaire != null) {
            throw new IllegalStateException("Borne déjà attribuée");
        }
        this.proprietaire = joueur;
    }

    public Joueur getProprietaire() {
        return proprietaire;
    }

    public CarteTactique getColinMaillard() {
        return colinMaillard;
    }

    public CarteTactique getCombatDeBoue() {
        return combatDeBoue;
    }

    public void poserMode(CarteTactique carte, Joueur joueur) {
        if (estRevendiquee()) {
            throw new IllegalStateException("Borne déjà revendiquée");
        }
        if (!formations.containsKey(joueur)) {
            throw new IllegalArgumentException("Joueur étranger à la borne");
        }
        if (carte.getType() == TypeTactique.COLIN_MAILLARD) {
            if (colinMaillard != null) {
                throw new IllegalStateException("Colin-Maillard déjà présent");
            }
            colinMaillard = carte;
            joueurColin = joueur;
        } else if (carte.getType() == TypeTactique.COMBAT_DE_BOUE) {
            if (combatDeBoue != null) {
                throw new IllegalStateException("Combat de boue déjà présent");
            }
            combatDeBoue = carte;
            joueurBoue = joueur;
        } else {
            throw new IllegalArgumentException("Pas un mode de combat : " + carte);
        }
    }

    public Joueur getJoueurColin() {
        return joueurColin;
    }

    public Joueur getJoueurBoue() {
        return joueurBoue;
    }

    public CarteTactique retirerMode(TypeTactique type) {
        CarteTactique retiree;
        if (type == TypeTactique.COLIN_MAILLARD) {
            retiree = colinMaillard;
            colinMaillard = null;
            joueurColin = null;
        } else if (type == TypeTactique.COMBAT_DE_BOUE) {
            retiree = combatDeBoue;
            combatDeBoue = null;
            joueurBoue = null;
        } else {
            throw new IllegalArgumentException("Pas un mode de combat : " + type);
        }
        if (retiree == null) {
            throw new IllegalStateException("Mode absent");
        }
        return retiree;
    }

    public ContexteEvaluation contexte() {
        return new ContexteEvaluation(colinMaillard != null, combatDeBoue != null);
    }
}
