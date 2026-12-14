package fr.utt.lo02.schotten.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Décrit le coup que le joueur souhaite faire. Seules les données utiles
 * à ce coup sont renseignées. Les règles vérifient ensuite si le coup est permis.
 */
public final class Action {

    private final TypeAction type;
    private final Carte carte;
    private final Integer positionBorne;
    private final Integer positionBorneSource;
    private final String carteCibleId;
    private final boolean defausserCible;
    private final List<ChoixValeur> choix;
    private final List<TypePioche> pioches;
    private final List<Carte> cartesAReposer;
    private final TypePioche typePioche;

    private Action(TypeAction type, Carte carte, Integer positionBorne, Integer positionBorneSource,
                   String carteCibleId, boolean defausserCible, List<ChoixValeur> choix,
                   List<TypePioche> pioches, List<Carte> cartesAReposer, TypePioche typePioche) {
        this.type = Objects.requireNonNull(type, "type");
        this.carte = carte;
        this.positionBorne = positionBorne;
        this.positionBorneSource = positionBorneSource;
        this.carteCibleId = carteCibleId;
        this.defausserCible = defausserCible;
        this.choix = List.copyOf(choix);
        this.pioches = List.copyOf(pioches);
        this.cartesAReposer = List.copyOf(cartesAReposer);
        this.typePioche = typePioche;
    }

    public static Action poser(Carte carte, int positionBorne) {
        verifierBorne(positionBorne);
        return new Action(TypeAction.PLACER_CARTE, Objects.requireNonNull(carte, "carte"),
                positionBorne, null, null, false, List.of(), List.of(), List.of(), null);
    }

    public static Action jouerRuse(Carte carte, Integer positionBorneSource, String carteCibleId,
                                   Integer positionBorneDestination, boolean defausserCible,
                                   List<TypePioche> pioches) {
        Objects.requireNonNull(carte, "carte");
        if (positionBorneSource != null) {
            verifierBorne(positionBorneSource);
        }
        if (positionBorneDestination != null) {
            verifierBorne(positionBorneDestination);
        }
        if (defausserCible && positionBorneDestination != null) {
            throw new IllegalArgumentException("Une défausse n'a pas de borne de destination");
        }
        return new Action(TypeAction.JOUER_CARTE, carte, positionBorneDestination, positionBorneSource,
                carteCibleId, defausserCible, List.of(),
                pioches == null ? List.of() : pioches, List.of(), null);
    }

    public static Action jouerExtension(CarteExtension carte) {
        return new Action(TypeAction.JOUER_CARTE, Objects.requireNonNull(carte, "carte"),
                null, null, null, false, List.of(), List.of(), List.of(), null);
    }

    public static Action rejeterChasseur(Carte premiere, Carte seconde) {
        if (premiere == null || seconde == null) {
            throw new IllegalArgumentException("Deux cartes sont requises");
        }
        if (premiere.equals(seconde)) {
            throw new IllegalArgumentException("Les deux cartes à reposer doivent être distinctes");
        }
        return new Action(TypeAction.REMPLACER_CARTE, null, null, null, null, false,
                List.of(), List.of(), List.of(premiere, seconde), null);
    }

    public static Action revendiquer(int positionBorne, List<ChoixValeur> choix) {
        verifierBorne(positionBorne);
        return new Action(TypeAction.REVENDIQUER_BORNE, null, positionBorne, null, null, false,
                choix == null ? List.of() : choix, List.of(), List.of(), null);
    }

    public static Action passer() {
        return new Action(TypeAction.PASSER_TOUR, null, null, null, null, false,
                List.of(), List.of(), List.of(), null);
    }

    public static Action piocher(TypePioche typePioche) {
        return new Action(TypeAction.PIOCHER, null, null, null, null, false,
                List.of(), List.of(), List.of(), Objects.requireNonNull(typePioche, "pioche"));
    }

    private static void verifierBorne(int position) {
        if (position < 1 || position > ConfigurationPartie.NOMBRE_BORNES) {
            throw new IllegalArgumentException("Borne inexistante : " + position);
        }
    }

    public TypeAction getType() {
        return type;
    }

    public Carte getCarte() {
        return carte;
    }

    public Integer getPositionBorne() {
        return positionBorne;
    }

    public Integer getPositionBorneSource() {
        return positionBorneSource;
    }

    public String getCarteCibleId() {
        return carteCibleId;
    }

    public boolean isDefausserCible() {
        return defausserCible;
    }

    public List<ChoixValeur> getChoix() {
        return choix;
    }

    public List<TypePioche> getPioches() {
        return pioches;
    }

    public List<Carte> getCartesAReposer() {
        return cartesAReposer;
    }

    public TypePioche getTypePioche() {
        return typePioche;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder(type.name());
        if (carte != null) {
            sb.append(' ').append(carte.getId());
        }
        if (positionBorne != null) {
            sb.append(" borne=").append(positionBorne);
        }
        if (carteCibleId != null) {
            sb.append(" cible=").append(carteCibleId);
        }
        if (typePioche != null) {
            sb.append(' ').append(typePioche);
        }
        if (!pioches.isEmpty()) {
            sb.append(' ').append(pioches);
        }
        if (!cartesAReposer.isEmpty()) {
            List<String> ids = new ArrayList<>();
            for (Carte aReposer : cartesAReposer) {
                ids.add(aReposer.getId());
            }
            sb.append(" repose=").append(ids);
        }
        return sb.toString();
    }
}
