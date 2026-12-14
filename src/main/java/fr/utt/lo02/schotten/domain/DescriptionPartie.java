package fr.utt.lo02.schotten.domain;

import java.util.List;

final class DescriptionPartie {

    private DescriptionPartie() {
    }

    static String de(Partie partie) {
        List<Joueur> joueurs = partie.getJoueurs();
        Joueur vainqueur = partie.getVainqueur();
        StringBuilder texte = new StringBuilder();
        texte.append("etat=").append(partie.getEtat())
                .append(" phase=").append(partie.getPhase())
                .append(" joueur=").append(partie.getIndexJoueurCourant())
                .append(" tour=").append(partie.getTour())
                .append(" manche=").append(partie.getMancheCourante())
                .append(" jouee=").append(partie.isCarteJoueeCeTour())
                .append(" compteur=").append(partie.getCompteurCompletion())
                .append(" manches=").append(partie.getManchesRemportees(joueurs.get(0)))
                .append(',').append(partie.getManchesRemportees(joueurs.get(1)))
                .append(" vainqueur=").append(vainqueur == null ? "-" : vainqueur.getNom())
                .append('\n');
        for (int i = 0; i < joueurs.size(); i++) {
            Joueur joueur = joueurs.get(i);
            texte.append("J").append(i).append(' ').append(joueur.getNom())
                    .append(joueur.estVirtuel() ? " virtuel" : " humain")
                    .append(" score=").append(joueur.getScore())
                    .append(" tactiques=").append(joueur.getNbTactiquesJouees())
                    .append(" strategie=").append(Partie.nomStrategie(joueur))
                    .append(" main=");
            ajouterCartes(texte, joueur.getMain());
            texte.append('\n');
        }
        for (Borne borne : partie.getBornes()) {
            texte.append("B").append(borne.getPosition());
            texte.append(" proprio=").append(borne.getProprietaire() == null ? "-" : partie.indexDe(borne.getProprietaire()));
            texte.append(" colin=").append(borne.getColinMaillard() == null ? "-" : borne.getColinMaillard().getId());
            texte.append(" boue=").append(borne.getCombatDeBoue() == null ? "-" : borne.getCombatDeBoue().getId());
            for (int i = 0; i < 2; i++) {
                Formation formation = borne.getFormation(joueurs.get(i));
                texte.append(" f").append(i).append('=');
                ajouterCartes(texte, formation.getCartes());
                texte.append(" ordre=").append(formation.getOrdreCompletion());
            }
            texte.append('\n');
        }
        texte.append("clan=");
        ajouterCartes(texte, partie.getPiocheClan().contenuDeHautEnBas());
        texte.append("\ntactique=");
        ajouterCartes(texte, partie.getPiocheTactique().contenuDeHautEnBas());
        texte.append("\ndefausse=");
        ajouterCartes(texte, partie.getDefausse());
        return texte.toString();
    }

    private static void ajouterCartes(StringBuilder texte, List<Carte> cartes) {
        for (Carte carte : cartes) {
            texte.append(carte.getId()).append(',');
        }
    }
}
