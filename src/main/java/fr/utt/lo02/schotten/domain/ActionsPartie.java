package fr.utt.lo02.schotten.domain;

/** Applique les actions autorisées par les règles de la partie. */
final class ActionsPartie {

    ResultatAction appliquer(Partie partie, Action action) {
        return switch (action.getType()) {
            case PLACER_CARTE -> appliquerPose(partie, action);
            case JOUER_CARTE -> appliquerJouer(partie, action);
            case REMPLACER_CARTE -> appliquerRejetChasseur(partie, action);
            case REVENDIQUER_BORNE -> appliquerRevendication(partie, action);
            case PASSER_TOUR -> appliquerPassage(partie);
            case PIOCHER -> appliquerPioche(partie, action);
        };
    }

    private ResultatAction appliquerPose(Partie partie, Action action) {
        Joueur joueur = partie.getJoueurCourant();
        Carte carte = action.getCarte();
        joueur.retirerCarte(carte);
        Borne borne = partie.getBorne(action.getPositionBorne());
        if (carte instanceof CarteTactique tactique && tactique.estModeCombat()) {
            borne.poserMode(tactique, joueur);
        } else {
            borne.ajouterCarte(joueur, carte, partie.getRegles().capaciteBorne(borne));
        }
        if (carte instanceof CarteTactique) {
            joueur.incrementerTactiquesJouees();
        }
        partie.actualiserCompletion(borne);
        partie.marquerCarteJouee();
        partie.definirPhase(PhaseTour.REVENDIQUER);
        return ResultatAction.succes(joueur.getNom() + " pose " + carte.libelle()
                + " sur la borne " + borne.getPosition() + ".");
    }

    private ResultatAction appliquerJouer(Partie partie, Action action) {
        if (action.getCarte() instanceof CarteExtension extension) {
            Joueur joueur = partie.getJoueurCourant();
            joueur.retirerCarte(extension);
            partie.defausser(extension);
            partie.marquerCarteJouee();
            extension.appliquerEffet(partie, action);
            return partie.cloturerPoseEtPiocher(extension.libelle() + " est jouée.");
        }
        CarteTactique ruse = (CarteTactique) action.getCarte();
        return ruse.appliquerEffet(partie, action);
    }

    private ResultatAction appliquerRejetChasseur(Partie partie, Action action) {
        Joueur joueur = partie.getJoueurCourant();
        for (Carte carte : action.getCartesAReposer()) {
            joueur.retirerCarte(carte);
            TypePioche type = carte instanceof CarteClan ? TypePioche.CLAN : TypePioche.TACTIQUE;
            partie.pioche(type).remettreDessous(carte);
        }
        partie.changerJoueur();
        return ResultatAction.succes("Deux cartes sont replacées sous leur pioche.");
    }

    private ResultatAction appliquerRevendication(Partie partie, Action action) {
        Joueur joueur = partie.getJoueurCourant();
        Borne borne = partie.getBorne(action.getPositionBorne());
        ResultatRevendication decision = partie.getArbitre().verifierRevendication(
                partie, joueur, borne, action.getChoix());
        if (!decision.acceptee()) {
            return ResultatAction.refusLegal(
                    decision.motif() == null ? MotifRefus.REVENDICATION_REFUSEE : decision.motif(),
                    decision.raison());
        }
        for (ChoixValeur choix : action.getChoix()) {
            borne.getFormation(joueur).enregistrerResolution(choix);
        }
        borne.attribuerA(joueur);
        if (partie.getArbitre().aGagne(partie, joueur)) {
            return partie.cloturerManche(joueur, decision.raison());
        }
        return ResultatAction.succes(decision.raison());
    }

    private ResultatAction appliquerPassage(Partie partie) {
        if (partie.getPhase() == PhaseTour.JOUER) {
            // Si le joueur ne peut rien poser, on lui laisse quand même
            // revendiquer ses bornes complètes. Voir TODO_RULES.md.
            partie.definirPhase(PhaseTour.REVENDIQUER);
            return ResultatAction.succes("Aucune carte ne peut être posée. Vous pouvez revendiquer, puis passer.");
        }
        return partie.cloturerPoseEtPiocher("Fin des revendications.");
    }

    private ResultatAction appliquerPioche(Partie partie, Action action) {
        Carte carte = partie.piocherVersMain(action.getTypePioche());
        partie.changerJoueur();
        return ResultatAction.succes("Pioche : " + carte.libelle() + ".");
    }
}
