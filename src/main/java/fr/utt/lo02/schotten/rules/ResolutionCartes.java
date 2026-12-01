package fr.utt.lo02.schotten.rules;

import fr.utt.lo02.schotten.domain.Carte;
import fr.utt.lo02.schotten.domain.CarteClan;
import fr.utt.lo02.schotten.domain.CarteTactique;
import fr.utt.lo02.schotten.domain.ChoixValeur;
import fr.utt.lo02.schotten.domain.Couleur;
import fr.utt.lo02.schotten.domain.TypeTactique;
import fr.utt.lo02.schotten.domain.ValeurEffective;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Traduit une formation en valeurs comparables, à partir des déclarations
 * faites au moment de la revendication.
 */
final class ResolutionCartes {

    private ResolutionCartes() {
    }

    static List<ValeurEffective> resoudre(List<Carte> cartes, List<ChoixValeur> choix) {
        Map<String, ChoixValeur> parCarte = new LinkedHashMap<>();
        for (ChoixValeur declaration : choix) {
            parCarte.put(declaration.carteId(), declaration);
        }
        List<ValeurEffective> valeurs = new ArrayList<>();
        for (Carte carte : cartes) {
            valeurs.add(resoudreUne(carte, parCarte.get(carte.getId())));
        }
        return valeurs;
    }

    static ValeurEffective resoudreUne(Carte carte, ChoixValeur choix) {
        if (carte instanceof CarteClan clan) {
            return new ValeurEffective(clan.getCouleur(), clan.getValeur());
        }
        if (carte instanceof CarteTactique tactique && tactique.estTroupeElite()) {
            if (choix == null) {
                throw new IllegalArgumentException("Déclaration manquante pour " + carte.getId());
            }
            if (!choixLegal(tactique, choix)) {
                throw new IllegalArgumentException("Déclaration illégale pour " + carte.getId());
            }
            return new ValeurEffective(choix.couleur(), choix.valeur());
        }
        throw new IllegalArgumentException("Carte non évaluable dans une formation : " + carte);
    }

    static boolean choixLegal(CarteTactique tactique, ChoixValeur choix) {
        if (!tactique.getId().equals(choix.carteId())) {
            return false;
        }
        return switch (tactique.getType()) {
            case JOKER -> choix.valeur() >= 1 && choix.valeur() <= 9;
            case ESPION -> choix.valeur() == 7;
            case PORTE_BOUCLIER -> choix.valeur() >= 1 && choix.valeur() <= 3;
            default -> false;
        };
    }

    static List<ChoixValeur> choixPossibles(CarteTactique tactique) {
        List<ChoixValeur> choix = new ArrayList<>();
        switch (tactique.getType()) {
            case JOKER -> {
                for (Couleur couleur : Couleur.values()) {
                    for (int valeur = 1; valeur <= 9; valeur++) {
                        choix.add(new ChoixValeur(tactique.getId(), couleur, valeur));
                    }
                }
            }
            case ESPION -> {
                for (Couleur couleur : Couleur.values()) {
                    choix.add(new ChoixValeur(tactique.getId(), couleur, 7));
                }
            }
            case PORTE_BOUCLIER -> {
                for (Couleur couleur : Couleur.values()) {
                    for (int valeur = 1; valeur <= 3; valeur++) {
                        choix.add(new ChoixValeur(tactique.getId(), couleur, valeur));
                    }
                }
            }
            default -> throw new IllegalArgumentException("Pas une troupe d'élite");
        }
        return choix;
    }

    static boolean estJoker(Carte carte) {
        return carte instanceof CarteTactique tactique && tactique.getType() == TypeTactique.JOKER;
    }
}
