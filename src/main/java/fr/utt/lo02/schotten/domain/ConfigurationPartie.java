package fr.utt.lo02.schotten.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Options choisies avant la première donne. La variante Experts n'existe pas
 * ici : le sujet l'exclut, et le livret la décrit comme une revendication
 * en début de tour, qui n'est donc pas proposée.
 */
public final class ConfigurationPartie {

    public static final int NOMBRE_BORNES = 9;
    public static final int CAPACITE_FORMATION_CLASSIQUE = 3;
    public static final int CAPACITE_FORMATION_BOUE = 4;
    public static final int CARTES_INITIALES_CLASSIQUE = 6;
    public static final int CARTES_INITIALES_TACTIQUE = 7;
    public static final int BORNES_VICTOIRE_DISPERSEES = 5;
    public static final int BORNES_VICTOIRE_ADJACENTES = 3;
    public static final int POINTS_VAINQUEUR_MANCHE = 5;
    public static final int VALEUR_MIN = 1;
    public static final int VALEUR_MAX = 9;

    private final boolean varianteTactique;
    private final boolean extensions;
    private final int manchesGagnantes;
    private final List<CarteExtension> cartesExtension;

    public ConfigurationPartie(boolean varianteTactique, boolean extensions, int manchesGagnantes) {
        this(varianteTactique, extensions, manchesGagnantes, List.of());
    }

    public ConfigurationPartie(boolean varianteTactique, boolean extensions, int manchesGagnantes,
                               List<CarteExtension> cartesExtension) {
        if (manchesGagnantes < 1) {
            throw new IllegalArgumentException("Le nombre de manches gagnantes doit être au moins 1");
        }
        this.varianteTactique = varianteTactique;
        this.extensions = extensions;
        this.manchesGagnantes = manchesGagnantes;
        this.cartesExtension = List.copyOf(cartesExtension == null ? List.of() : cartesExtension);
        if (!extensions && !this.cartesExtension.isEmpty()) {
            throw new IllegalArgumentException("Des cartes d'extension sont fournies alors que l'option est inactive");
        }
    }

    public static ConfigurationPartie classique() {
        return new ConfigurationPartie(false, false, 1);
    }

    public static ConfigurationPartie tactique() {
        return new ConfigurationPartie(true, false, 1);
    }

    public ConfigurationPartie avecManches(int manchesGagnantes) {
        return new ConfigurationPartie(varianteTactique, extensions, manchesGagnantes, cartesExtension);
    }

    public ConfigurationPartie avecExtensions(List<CarteExtension> cartes) {
        return new ConfigurationPartie(varianteTactique, true, manchesGagnantes, new ArrayList<>(cartes));
    }

    public boolean isVarianteTactique() {
        return varianteTactique;
    }

    public boolean isExtensions() {
        return extensions;
    }

    public int getManchesGagnantes() {
        return manchesGagnantes;
    }

    public List<CarteExtension> getCartesExtension() {
        return Collections.unmodifiableList(cartesExtension);
    }

    public int nombreCartesInitiales() {
        return varianteTactique ? CARTES_INITIALES_TACTIQUE : CARTES_INITIALES_CLASSIQUE;
    }

    public int capaciteFormationParDefaut() {
        return CAPACITE_FORMATION_CLASSIQUE;
    }
}
