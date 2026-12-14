package fr.utt.lo02.schotten.console;

import fr.utt.lo02.schotten.domain.Action;
import fr.utt.lo02.schotten.domain.Borne;
import fr.utt.lo02.schotten.domain.Carte;
import fr.utt.lo02.schotten.domain.CarteClan;
import fr.utt.lo02.schotten.domain.CarteExtension;
import fr.utt.lo02.schotten.domain.CarteTactique;
import fr.utt.lo02.schotten.domain.ConfigurationPartie;
import fr.utt.lo02.schotten.domain.Joueur;
import fr.utt.lo02.schotten.domain.Partie;
import fr.utt.lo02.schotten.domain.TypePioche;

import java.util.ArrayList;
import java.util.List;

final class DialogueRuses {

    private final Partie partie;
    private final DialogueConsole dialogue;

    DialogueRuses(Partie partie, DialogueConsole dialogue) {
        this.partie = partie;
        this.dialogue = dialogue;
    }

    Action choisir() {
        List<CarteTactique> ruses = enMain(partie.getJoueurCourant());
        if (ruses.isEmpty()) {
            dialogue.ecrire("Aucune ruse en main.");
            return null;
        }
        List<String> libelles = new ArrayList<>();
        for (CarteTactique ruse : ruses) {
            libelles.add(ruse.libelle());
        }
        int index = dialogue.choisirAvecRetour("Quelle ruse ?", libelles);
        if (index < 0) {
            return null;
        }
        return jouerRuseChoisie(ruses.get(index));
    }

    private Action jouerRuseChoisie(CarteTactique carte) {
        return switch (carte.getType()) {
            case CHASSEUR_DE_TETE -> dialogueChasseur(carte);
            case BANSHEE -> dialogueBanshee(carte);
            case TRAITRE -> dialogueTraitre(carte);
            case STRATEGE -> dialogueStratege(carte);
            default -> {
                dialogue.ecrire("Cette carte n'est pas une ruse.");
                yield null;
            }
        };
    }

    private Action dialogueChasseur(CarteTactique carte) {
        List<TypePioche> tirage = new ArrayList<>();
        for (int etape = 1; etape <= 3; etape++) {
            List<String> libelles = new ArrayList<>();
            List<TypePioche> types = new ArrayList<>();
            if (reste(TypePioche.CLAN, tirage) > 0) {
                libelles.add("Clan");
                types.add(TypePioche.CLAN);
            }
            if (reste(TypePioche.TACTIQUE, tirage) > 0) {
                libelles.add("Tactique");
                types.add(TypePioche.TACTIQUE);
            }
            if (types.isEmpty()) {
                dialogue.ecrire("Les pioches ne contiennent pas trois cartes.");
                return null;
            }
            int choix = dialogue.choisirAvecRetour("Pioche " + etape + " sur 3", libelles);
            if (choix < 0) {
                return null;
            }
            tirage.add(types.get(choix));
        }
        return Action.jouerRuse(carte, null, null, null, false, tirage);
    }

    private int reste(TypePioche type, List<TypePioche> deja) {
        int reserves = partie.pioche(type).nombreCartesRestantes();
        for (TypePioche choisi : deja) {
            if (choisi == type) {
                reserves--;
            }
        }
        return reserves;
    }

    private Action dialogueBanshee(CarteTactique carte) {
        List<CartePlacee> cibles = cartesVisables(partie.getAdversaire(partie.getJoueurCourant()), false);
        if (cibles.isEmpty()) {
            dialogue.ecrire("Aucune carte adverse à défausser.");
            return null;
        }
        int choix = dialogue.choisirAvecRetour("Quelle carte défausser ?", libellesPlacees(cibles));
        if (choix < 0) {
            return null;
        }
        return Action.jouerRuse(carte, null, cibles.get(choix).carte().getId(), null, true, List.of());
    }

    private Action dialogueTraitre(CarteTactique carte) {
        List<CartePlacee> cibles = cartesVisables(partie.getAdversaire(partie.getJoueurCourant()), true);
        if (cibles.isEmpty()) {
            dialogue.ecrire("Aucune carte Clan adverse à déplacer.");
            return null;
        }
        int indexCible = dialogue.choisirAvecRetour("Quelle carte Clan ramener ?", libellesPlacees(cibles));
        if (indexCible < 0) {
            return null;
        }
        String id = cibles.get(indexCible).carte().getId();
        List<Integer> bornes = destinations(carte, id);
        if (bornes.isEmpty()) {
            dialogue.ecrire("Aucune borne ne peut recevoir cette carte.");
            return null;
        }
        int indexBorne = dialogue.choisirAvecRetour("Sur quelle borne la déposer ?", AffichageConsole.libellesBornes(bornes));
        if (indexBorne < 0) {
            return null;
        }
        return Action.jouerRuse(carte, null, id, bornes.get(indexBorne), false, List.of());
    }

    private Action dialogueStratege(CarteTactique carte) {
        List<CartePlacee> cibles = cartesVisables(partie.getJoueurCourant(), false);
        if (cibles.isEmpty()) {
            dialogue.ecrire("Aucune de vos cartes n'est sur une borne libre.");
            return null;
        }
        int indexCible = dialogue.choisirAvecRetour("Quelle carte déplacer ?", libellesPlacees(cibles));
        if (indexCible < 0) {
            return null;
        }
        String id = cibles.get(indexCible).carte().getId();
        int effet = dialogue.choisirAvecRetour("Que faire de cette carte ?", List.of("Défausser", "Déplacer"));
        if (effet < 0) {
            return null;
        }
        if (effet == 0) {
            return Action.jouerRuse(carte, null, id, null, true, List.of());
        }
        List<Integer> bornes = destinations(carte, id);
        if (bornes.isEmpty()) {
            dialogue.ecrire("Aucune autre borne ne peut recevoir cette carte.");
            return null;
        }
        int indexBorne = dialogue.choisirAvecRetour("Vers quelle borne ?", AffichageConsole.libellesBornes(bornes));
        if (indexBorne < 0) {
            return null;
        }
        return Action.jouerRuse(carte, null, id, bornes.get(indexBorne), false, List.of());
    }

    private List<Integer> destinations(CarteTactique carte, String id) {
        List<Integer> bornes = new ArrayList<>();
        for (int position = 1; position <= ConfigurationPartie.NOMBRE_BORNES; position++) {
            Action action = Action.jouerRuse(carte, null, id, position, false, List.of());
            if (partie.getRegles().verifierAction(partie, partie.getJoueurCourant(), action).valide()) {
                bornes.add(position);
            }
        }
        return bornes;
    }

    static List<CarteTactique> enMain(Joueur joueur) {
        List<CarteTactique> ruses = new ArrayList<>();
        for (Carte carte : joueur.getMain()) {
            if (carte instanceof CarteTactique tactique && tactique.estRuse()) {
                ruses.add(tactique);
            }
        }
        return ruses;
    }

    private List<CartePlacee> cartesVisables(Joueur joueur, boolean clanSeulement) {
        List<CartePlacee> cartes = new ArrayList<>();
        for (Borne borne : partie.getBornes()) {
            if (borne.estRevendiquee()) {
                continue;
            }
            for (Carte carte : borne.getFormation(joueur).getCartes()) {
                if (clanSeulement && !(carte instanceof CarteClan)) {
                    continue;
                }
                if (carte instanceof CarteExtension) {
                    continue;
                }
                cartes.add(new CartePlacee(carte, borne.getPosition()));
            }
            if (!clanSeulement && borne.getJoueurColin() == joueur && borne.getColinMaillard() != null) {
                cartes.add(new CartePlacee(borne.getColinMaillard(), borne.getPosition()));
            }
            if (!clanSeulement && borne.getJoueurBoue() == joueur && borne.getCombatDeBoue() != null) {
                cartes.add(new CartePlacee(borne.getCombatDeBoue(), borne.getPosition()));
            }
        }
        return cartes;
    }

    private List<String> libellesPlacees(List<CartePlacee> cartes) {
        List<String> libelles = new ArrayList<>();
        for (CartePlacee placee : cartes) {
            libelles.add("Borne " + placee.borne() + " — " + placee.carte().libelle());
        }
        return libelles;
    }

    private record CartePlacee(Carte carte, int borne) {
    }

}
