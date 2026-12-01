package fr.utt.lo02.schotten.domain;

import java.util.ArrayList;
import java.util.List;

/**
 * Fabrique simple des cartes du paquet. Chaque appel renvoie de nouvelles
 * instances, afin que deux parties ne partagent pas les mêmes objets.
 */
public final class CatalogueCartes {

    private CatalogueCartes() {
    }

    public static CarteClan clan(Couleur couleur, int valeur) {
        return new CarteClan(couleur, valeur);
    }

    public static CarteTactique tactique(TypeTactique type, int exemplaire) {
        return new CarteTactique(type, exemplaire);
    }

    public static Carte parId(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Identifiant de carte vide");
        }
        if (id.startsWith("CLAN-")) {
            String[] morceaux = id.split("-");
            if (morceaux.length != 3) {
                throw new IllegalArgumentException("Identifiant de clan illisible : " + id);
            }
            Couleur couleur = Couleur.valueOf(morceaux[1]);
            int valeur = Integer.parseInt(morceaux[2]);
            return new CarteClan(couleur, valeur);
        }
        int tiret = id.lastIndexOf('-');
        if (tiret <= 0) {
            throw new IllegalArgumentException("Identifiant inconnu : " + id);
        }
        TypeTactique type = TypeTactique.valueOf(id.substring(0, tiret));
        int exemplaire = Integer.parseInt(id.substring(tiret + 1));
        return new CarteTactique(type, exemplaire);
    }

    public static List<Carte> paquetClan() {
        List<Carte> cartes = new ArrayList<>(54);
        for (Couleur couleur : Couleur.values()) {
            for (int valeur = 1; valeur <= 9; valeur++) {
                cartes.add(new CarteClan(couleur, valeur));
            }
        }
        return cartes;
    }

    public static List<Carte> paquetTactique() {
        List<Carte> cartes = new ArrayList<>(10);
        for (TypeTactique type : TypeTactique.values()) {
            for (int exemplaire = 1; exemplaire <= type.getExemplaires(); exemplaire++) {
                cartes.add(new CarteTactique(type, exemplaire));
            }
        }
        return cartes;
    }
}
