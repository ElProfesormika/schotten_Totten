package fr.utt.lo02.schotten.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Cartes posées par un joueur sur une borne. Ne classe pas la combinaison.
public final class Formation implements java.io.Serializable {

    private static final long serialVersionUID = 1L;

    private final List<Carte> cartes = new ArrayList<>();
    private final Map<String, ChoixValeur> resolutions = new LinkedHashMap<>();
    private Integer ordreCompletion;

    public void ajouterCarte(Carte carte, int capaciteMax) {
        if (carte == null) {
            throw new IllegalArgumentException("carte");
        }
        if (cartes.size() >= capaciteMax) {
            throw new IllegalStateException("Formation déjà à capacité (" + capaciteMax + ")");
        }
        cartes.add(carte);
    }

    public boolean retirerCarte(Carte carte) {
        boolean retiree = cartes.remove(carte);
        if (retiree) {
            resolutions.remove(carte.getId());
        }
        return retiree;
    }

    public List<Carte> getCartes() {
        return Collections.unmodifiableList(cartes);
    }

    public boolean estComplete(int capacite) {
        return cartes.size() >= capacite;
    }

    public int taille() {
        return cartes.size();
    }

    public Integer getOrdreCompletion() {
        return ordreCompletion;
    }

    public void marquerCompletion(int ordre) {
        if (ordreCompletion == null) {
            ordreCompletion = ordre;
        }
    }

    public void annulerCompletion() {
        ordreCompletion = null;
    }

    public void forcerOrdreCompletion(Integer ordre) {
        this.ordreCompletion = ordre;
    }

    public void enregistrerResolution(ChoixValeur choix) {
        resolutions.put(choix.carteId(), choix);
    }

    public Map<String, ChoixValeur> getResolutions() {
        return Collections.unmodifiableMap(resolutions);
    }

    public void vider() {
        cartes.clear();
        resolutions.clear();
        ordreCompletion = null;
    }
}
