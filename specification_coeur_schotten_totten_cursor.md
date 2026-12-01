# Spécification de développement — Cœur de Schotten Totten

**Document destiné à Cursor**\
**Projet : LO02 A26 — Schotten Totten**\
**Périmètre : moteur du jeu en Java (phase 2), utilisable en ligne de commande, préparé pour une interface graphique MVC (phase 3)**

------------------------------------------------------------------------

# 0. Consignes générales

Développer le **cœur métier** d'une version électronique de Schotten Totten, sans interface graphique, pilotable depuis une **interface en ligne de commande qui sera conservée jusqu'à la remise finale**.

## 0.1 Règle absolue

**Ne jamais inventer une règle.** Les règles du jeu sont celles du PDF du projet (sujet + règles IELLO). Si un point n'est pas tranché :

1.  appliquer la **décision par défaut** du § 4.11 si elle existe ;
2.  sinon, isoler le comportement derrière un point d'extension (interface, option de configuration) ;
3.  consigner le point dans `TODO_RULES.md` (règle, hypothèse retenue, endroit du code, test associé).

## 0.2 Ce que le projet cherche à démontrer

Le sujet évalue, dans les grandes lignes : fonctionnalités du jeu (≈ 33 %), **choix de conception** — classes, extensibilité, patrons (≈ 35 %), diagramme UML (≈ 8 %), Javadoc et propreté du code (≈ 9 %), interface graphique (≈ 15 %). La conception compte donc autant que les fonctionnalités. Conséquences :

-   architecture **modulaire** (composants indépendants liés par des relations) et **extensible** (changer une règle, ajouter une carte sans réécrire le moteur) ;
-   patrons **Singleton** (sauvegarde) et **Strategy** (joueur virtuel) correctement mis en œuvre ; **Observateur** pour préparer le MVC ;
-   code propre, documenté (Javadoc), testé.

## 0.3 Avant toute modification

1.  Examiner le dépôt : fichiers, version Java, système de build, conventions. Conserver l'existant autant que possible.
2.  Dépôt vide : projet Java propre, Maven, Java 17 ou supérieur.
3.  Avancer par petites étapes ; compiler et lancer les tests après chacune.
4.  Ne pas coder l'interface graphique, mais **concevoir le moteur pour qu'elle s'y branche sans le modifier** (§ 2.4).
5.  Aucun affichage ni lecture clavier dans les classes métier ; aucune classe sans responsabilité réelle.

## 0.4 Fichiers de suivi à tenir à jour

-   `TODO_RULES.md` : points de règle ambigus (§ 4.11) ;
-   `CHANGELOG_CONCEPTION.md` : chaque écart entre le code et le diagramme UML, avec sa raison ;
-   `ETAT_APPLICATION.md` : ce qui est terminé, partiel, bogué ;
-   `EXTENSIONS.md` : description écrite de chaque carte d'extension (§ 4.9).

------------------------------------------------------------------------

# 1. Besoin et périmètre

L'application permet de jouer à Schotten Totten à **deux participants**, chacun humain ou virtuel (humain/humain, humain/ordinateur, ordinateur/humain, ordinateur/ordinateur). Un joueur virtuel suit une stratégie simple mais cohérente.

Le moteur applique les règles de pose, de formation, de comparaison, de revendication (normale et anticipée), de victoire, de pioche et de manches.

## 1.1 Notions à ne pas confondre

| Notion | Origine | Statut |
|---|---|---|
| Règles de base | Règles IELLO p. 2–10 | Obligatoire |
| Jeu en plusieurs manches | Règles IELLO p. 10 | Obligatoire (une seule manche par défaut) |
| **Variante tactique** | Règles IELLO p. 11–15 : 10 cartes Tactique officielles | Obligatoire, activable au démarrage |
| **Extensions** | Sujet : *nouvelles cartes conçues et implémentées par l'équipe* | Obligatoire, activable au démarrage, **distinctes** de la variante tactique |
| Variante Experts | Règles IELLO p. 19 | **Exclue** : ni implémentée ni proposée |

## 1.2 Priorités

**Indispensable :** partie à deux joueurs ; neuf bornes ; 54 cartes Clan ; pose ; combinaisons et départage ; revendication normale **et anticipée** ; victoire (5 bornes ou 3 adjacentes) ; pioche vide ; manches et points ; stratégie d'ordinateur ; sauvegarde/chargement ; tests.

**À intégrer de façon extensible :** variante tactique complète (effets réels des 10 cartes) ; cartes d'extension ; effets qui modifient les règles d'une borne.

**Hors périmètre :** interface graphique (seulement préparée), variante Experts, réseau, comptes, IA avancée.

------------------------------------------------------------------------

# 2. Architecture

## 2.1 Packages indicatifs

``` text
src/main/java/.../
  domain/       Partie, Joueur, JoueurHumain, JoueurVirtuel, Borne, Formation, Combinaison,
                Carte, CarteClan, CarteTactique, CarteExtension, Pioche, Action,
                ConfigurationPartie, Couleur, TypeCombinaison, TypeTactique, CategorieTactique,
                TypeAction, TypePioche, PhaseTour
  rules/        ReglesPartie, ReglesBase, ReglesTactiques, Arbitre, EvaluateurCombinaison,
                CalculateurRevendicationAnticipee, VerificateurVictoire
  effects/      EffetCarte, RegistreEffets, un EffetXxx par carte tactique ou extension
  strategy/     StrategieJeu, StrategieAttaque, StrategieDefense
  events/       PartieListener, EvenementPartie
  persistence/  GestionnaireSauvegarde, DonneesSauvegarde (DTO)
  console/      ApplicationConsole, MenuConsole, VueConsole
  exceptions/   ActionInvalideException, PartieTermineeException, SauvegardeException
src/test/java/.../   un package de test par package ci-dessus
```

Les noms sont indicatifs ; la séparation des responsabilités prime. **Un `package-info.java` documenté par package.**

## 2.2 Principes de conception

-   **Métier indépendant de la console** : aucune classe du domaine ne lit `Scanner` ni n'affiche.
-   **Encapsulation** : collections exposées en vues non modifiables.
-   **Une seule porte d'entrée** pour modifier la partie : `Partie.executerAction(Action)`. Toute action est validée avant d'être appliquée ; une action invalide ne modifie rien.
-   **Règles centralisées** : pose, revendication, victoire, capacité d'une borne vivent dans les composants de `rules`, jamais dupliquées.
-   **Extensibilité** : aucun `switch`/`if` sur `TypeTactique` dans `Partie`, `Borne` ou `Arbitre` ; les effets de cartes passent par `EffetCarte` (§ 4.8). Ajouter une carte = une classe d'effet + un enregistrement.
-   **Testabilité** : composants testables isolément.
-   **Aléa injectable** : tout hasard (mélange, premier joueur, choix aléatoire) via un `Random` injecté.
-   Fabrique et Visiteur ne sont **plus exigés** dans la version corrigée du sujet : ne pas les ajouter artificiellement.

## 2.3 Diagramme de classes de référence (`diagramUML_4_.png`)

Le diagramme définit :

-   `GestionnaireSauvegarde` (Singleton) associé à `Partie` ;
-   `Partie` (`mancheCourante`, `terminee`, `joueurCourant`, `configuration`, `defausse` ; `initialiser`, `demarrer`, `executerAction`, `changerJoueur`, `verifierVictoire`) ;
-   `ConfigurationPartie` (`varianteTactique`, `extensions`, `manchesGagnantes`) ;
-   `ReglesPartie` (interface : `actionAutorisee`, `capaciteBorne`) ← `ReglesBase` ← `ReglesTactiques` ;
-   `Arbitre` (`verifierRevendication`, `verifierFin`), `EvaluateurCombinaison` (`evaluer`, `comparer`), `Combinaison` (`rang`, `somme`, `ordreCompletion`) ;
-   `Borne` (`position`, `proprietaire`, association `modeCombat` 0..1 vers `CarteTactique`), `Formation` (`cartes`, `ordreCompletion`), `Pioche` (1 à 2 par partie) ;
-   `Joueur` abstrait (`nom`, `main`, `nbTactiquesJouees`, `score`) ← `JoueurHumain`, `JoueurVirtuel` (`strategie`) ;
-   `Carte` abstraite ← `CarteClan`, `CarteTactique` (`typeTactique`), `CarteExtension` (`typeExtension`) ; enums `TypeTactique`, `CategorieTactique` ;
-   `StrategieJeu` (interface) ← `StrategieAttaque`, `StrategieDefense` ;
-   `Action` (`typeAction`, `carte`, `borneSource`, `borneCible`, `cartesCibles`) et enum `TypeAction` (`JOUER_CARTE`, `PLACER_CARTE`, `REMPLACER_CARTE`, `REVENDIQUER_BORNE`, `PASSER_TOUR`).

**Politique d'écart :** le diagramme est la base. Cursor peut s'en écarter quand les règles l'exigent (ex. : `PhaseTour`, `TypePioche`, `EffetCarte`, `PartieListener`, valeurs supplémentaires de `TypeAction`). **Tout écart est consigné dans `CHANGELOG_CONCEPTION.md`** (le sujet exige de justifier les différences entre diagramme initial et final).

## 2.4 Préparation du MVC (phase 3)

Le jeu devra rester jouable **simultanément en console et via l'interface graphique, dans une même partie** (deux vues concurrentes). Le moteur de la phase 2 doit donc :

-   être le **Modèle** : `Partie` ne connaît ni la console ni une bibliothèque graphique ;
-   être **observable** : interface `PartieListener` recevant des `EvenementPartie` (carte posée, borne revendiquée ou refusée, pioche, effet appliqué, changement de joueur, fin de manche, fin de partie…), avec **plusieurs écouteurs simultanés** (ne pas utiliser `java.util.Observable`, obsolète) ;
-   exposer son état en **lecture seule** ;
-   **découpler la source des décisions** : l'action d'un humain vient d'une abstraction (ex. `SourceAction`) que la console implémente et que la future vue graphique pourra aussi alimenter ;
-   fonctionner sans aucun écouteur.

`VueConsole` est déjà un `PartieListener` : elle se met à jour par événements.

------------------------------------------------------------------------

# 3. Modèle métier

Pour chaque classe : responsabilité, éléments clés. Les signatures sont indicatives.

## 3.1 `Partie`

Coordonne une partie (une ou plusieurs manches) : deux joueurs, neuf bornes, pioches, défausse, configuration, joueur courant, phase de tour.

``` java
private final List<Joueur> joueurs;        // exactement 2
private final List<Borne> bornes;          // exactement 9
private final Pioche piocheClan;
private final Pioche piocheTactique;       // seulement si variante tactique ou extensions (association 1..2 du diagramme)
private final List<Carte> defausse;        // face visible, consultable
private final ConfigurationPartie configuration;
private int indexJoueurCourant;
private PhaseTour phase;
private int mancheCourante;
private int numeroTour;                    // compteur croissant, sert à l'ordre de complétion
private boolean terminee;
private final List<PartieListener> ecouteurs;

public void initialiser();                 // prépare une manche
public void demarrer();
public ResultatAction executerAction(Action action);
public void changerJoueur();
public boolean verifierVictoire();
public void ajouterEcouteur(PartieListener l);
// accesseurs en lecture seule : getBornes(), getDefausse(), getJoueurCourant(), getPhase()…
```

`Partie` **orchestre** : elle délègue validation à `ReglesPartie`, arbitrage à `Arbitre`, évaluation à `EvaluateurCombinaison`, effets de cartes à `EffetCarte`, décisions de l'ordinateur à `StrategieJeu`. Le premier joueur est tiré avec le `Random` injecté ou fourni par la configuration.

## 3.2 `Joueur`, `JoueurHumain`, `JoueurVirtuel`

``` java
protected final String nom;
protected final List<Carte> main;
protected int nbTactiquesJouees;     // toutes cartes Tactique jouées : règle « +1 maximum »
protected int score;                 // points de victoire cumulés sur les manches
```

Méthodes : `recevoirCarte`, `retirerCarte`, `possedeCarte`, `getMain()` (vue non modifiable), `estVirtuel()`. `Joueur` **ne décide pas** de la légalité d'une action. Le nombre de bornes contrôlées se **déduit** des bornes (pas de compteur redondant).

`JoueurHumain` : la saisie reste dans `console`. `JoueurVirtuel` : `strategie : StrategieJeu`, `choisirAction(Partie)`, `changerStrategie(...)` ; aucun algorithme de décision dans la classe.

## 3.3 `Borne`

``` java
private final int position;                      // 1 à 9, l'adjacence est celle de cette ligne
private final Map<Joueur, Formation> formations; // un côté par joueur
private Joueur proprietaire;                     // null si non attribuée
private Optional<CarteTactique> modeCombat;      // Colin-Maillard, Combat de Boue ou extension de type mode
```

Méthodes : `getFormation(joueur)`, `ajouterCarte`, `retirerCarte` (effets Stratège/Banshee/Traître), `estRevendiquee()`, `attribuerA(joueur)`.

-   **La capacité d'une formation dépend de la borne** : 3 en jeu normal, 4 avec Combat de Boue. Elle est calculée par `ReglesPartie.capaciteBorne`, jamais codée en dur ailleurs.
-   Une borne attribuée ne reçoit plus de cartes, ne peut plus être revendiquée ni ciblée par un effet.
-   Le mode de combat est posé sur la tuile Borne : il ne compte pas dans la formation.

## 3.4 `Formation` et `Combinaison`

`Formation` : cartes posées par un joueur sur une borne (dans l'ordre de pose) et `ordreCompletion`. Elle ne porte pas de classement.

-   `ordreCompletion` = numéro de tour où la formation devient complète ; **réinitialisé** si une carte est retirée ou si la capacité augmente (Combat de Boue), **réenregistré** quand elle redevient complète.

`Combinaison` : résultat calculé pour comparaison — `rang` (`TypeCombinaison`), `somme`, `ordreCompletion`. `TypeCombinaison`, de la plus forte à la plus faible : `SUITE_COULEUR`, `BRELAN`, `COULEUR`, `SUITE`, `SOMME`.

## 3.5 `Carte` et spécialisations

`Carte` (abstraite) expose de quoi traiter uniformément cartes Clan et cartes « troupe » spéciales :

``` java
String identifiant();                 // stable, utilisé par la sauvegarde
boolean estTroupe();                  // se pose dans une formation
Set<Couleur> couleursPossibles();     // singleton pour une carte Clan
Set<Integer> valeursPossibles();      // singleton pour une carte Clan
```

-   **`CarteClan`** : `couleur` (6), `valeur` (1 à 9) → 54 cartes.
-   **`CarteTactique`** : `TypeTactique` + `CategorieTactique` ; `appliquerEffet(partie, action)` **délègue** à l'`EffetCarte` du `RegistreEffets`.
    -   `TypeTactique` : `JOKER`, `ESPION`, `PORTE_BOUCLIER`, `COLIN_MAILLARD`, `COMBAT_DE_BOUE`, `CHASSEUR_DE_TETE`, `STRATEGE`, `BANSHEE`, `TRAITRE` (10 cartes : 2 Jokers + 8 uniques).
    -   `CategorieTactique` : `TROUPE_ELITE`, `MODE_COMBAT`, `RUSE`.
-   **`CarteExtension`** : `typeExtension` ; appartient à une catégorie existante ; effet délégué à un `EffetCarte` (§ 4.9).

Pas de méthode d'effet générique opaque : un effet = une classe distincte, documentée et testée.

## 3.6 `Pioche`

`Deque<Carte>` : `melanger(Random)`, `piocher()` (`Optional`), `placerEnDessous(carte)` (Chasseur de Tête), `estVide()`, `nombreCartesRestantes()`. Une pioche vide est un cas normal traité explicitement. L'ordre est **exact et sauvegardé**.

## 3.7 `Action` et `TypeAction`

``` java
private final TypeAction typeAction;
private final Carte carte;
private final Borne borneSource;      // effets qui ciblent/déplacent une carte
private final Borne borneCible;       // pose, revendication, destination
private final List<Carte> cartesCibles; // cartes visées, ou cartes à remettre sous la pioche
```

`TypeAction` du diagramme : `JOUER_CARTE`, `PLACER_CARTE`, `REMPLACER_CARTE`, `REVENDIQUER_BORNE`, `PASSER_TOUR`. Interprétation retenue :

-   `PLACER_CARTE` : poser une carte de troupe (Clan ou troupe d'élite) dans une formation ;
-   `JOUER_CARTE` : jouer une carte Tactique de type mode de combat ou ruse (ou extension) ;
-   `REMPLACER_CARTE` : déplacer/remplacer une carte déjà posée (Stratège, Traître) ;
-   **ajouts à consigner dans le changelog** : `TERMINER_REVENDICATIONS` et `PIOCHER` (avec choix de pioche, `TypePioche` : `CLAN`/`TACTIQUE`), nécessaires au déroulement par phases et au choix de pioche en variante tactique.

Valider la cohérence des paramètres selon le type. Une action ne modifie jamais la partie directement.

## 3.8 `ConfigurationPartie`

``` java
private final boolean varianteTactique;
private final boolean extensions;
private final int manchesGagnantes;   // 1 par défaut ; voir § 4.7 et § 4.11
```

Taille de main (6 ou 7) déduite de `varianteTactique` et `extensions` (7 dès que l'une des deux est active). Validation avant initialisation. **La variante Experts n'existe pas dans la configuration.** Pas de données qui changent à chaque tour.

------------------------------------------------------------------------

# 4. Règles du jeu (référence normative)

Résumé des règles IELLO ; en cas de divergence, **le PDF fait foi**.

## 4.1 Mise en place

-   9 bornes alignées (positions 1 à 9) ; 54 cartes Clan (6 couleurs × valeurs 1 à 9), pioche Clan mélangée.
-   **Base :** 6 cartes Clan par joueur.
-   **Variante tactique :** les 10 cartes Tactique forment une **pioche Tactique** distincte mélangée ; 7 cartes Clan par joueur.
-   Premier joueur : tirage via `Random` injectable, ou imposé par configuration.

## 4.2 Tour de jeu de base

1.  **Poser** une carte de sa main face visible de son côté d'une borne (3 cartes max par côté ; jamais sur une borne revendiquée). Une carte posée ne se déplace plus (sauf effet de carte).
2.  **Revendiquer** zéro, une ou plusieurs bornes (§ 4.5, § 4.6).
3.  **Piocher** pour revenir à la taille de main cible (6). Pioche vide : pas de pioche, la partie continue.

## 4.3 Variante tactique : changements

-   À son tour : jouer **une carte Clan ou une carte Tactique**.
-   Pioche : le joueur **choisit** Clan ou Tactique pour remonter sa main à **7**. Si l'une est vide, il prend dans l'autre ; si les deux sont vides, pas de pioche.
-   **Limite :** un joueur ne peut jamais avoir joué plus d'**une carte Tactique de plus** que son adversaire (toutes catégories confondues, `nbTactiquesJouees`).
-   **Passer :** autorisé seulement si aucune carte Clan n'est jouable (plus de Clan en main, ou toutes ses bornes disponibles sont complètes). Le joueur choisit alors entre passer et jouer une carte Tactique (si la limite « +1 » le permet).
-   Une main peut contenir autant de cartes Tactique que voulu, dans la limite de 7.

## 4.4 Combinaisons, comparaison, départage

De la plus forte à la plus faible : **Suite couleur** (3 de même couleur, valeurs successives) > **Brelan** (même valeur) > **Couleur** (même couleur) > **Suite** (valeurs successives) > **Somme** (quelconque).

Départage, dans l'ordre : 1. rang ; 2. somme des valeurs la plus élevée ; 3. **joueur dont la formation a été complétée en premier** (`ordreCompletion`). L'ordre de pose n'importe pas pour les suites ; les valeurs ne bouclent pas (9-1-2 n'est pas une suite).

**Cartes polyvalentes** (Joker, Espion, Porte-Bouclier) : leur couleur/valeur se choisit à la revendication. `EvaluateurCombinaison` **énumère les affectations** via `couleursPossibles()`/`valeursPossibles()` et retient la meilleure combinaison (rang puis somme), pour les deux côtés. Pas de saisie utilisateur nécessaire : l'affectation optimale est automatique.

**Colin-Maillard :** sur cette borne, seule la **somme** des valeurs compte, sans combinaison ; les cartes polyvalentes prennent leur valeur max. Égalité : première formation complétée.

**Combat de Boue :** 4 cartes de chaque côté ; classement à 4 cartes → § 4.11.

## 4.5 Revendication normale

-   Après la pose d'une carte et avant la pioche, sur toute borne non revendiquée.
-   Condition : **les deux formations sont complètes** (3 cartes, 4 avec Combat de Boue).
-   Le revendiquant gagne si sa combinaison est supérieure, ou égale avec départage en sa faveur.
-   La borne est **attribuée** : plus aucune carte Clan n'y est posable, même si une formation était incomplète.
-   Une revendication refusée ne change rien et ne pénalise pas.

## 4.6 Revendication anticipée

Revendiquer une borne dont l'**adversaire n'a pas complété sa formation** est possible si l'on **prouve qu'il ne pourra pas battre** sa combinaison, **quelles que soient les cartes qu'il jouera**.

-   La formation du **revendiquant doit être complète**.
-   La preuve ne s'appuie **que sur les cartes déjà posées** : les cartes de la main du revendiquant ne sont **pas** retirées des possibilités de l'adversaire.
-   `CalculateurRevendicationAnticipee` :
    1.  cartes possibles pour l'adversaire = toutes les cartes Clan **non visibles sur la table** (ni dans une formation, quelle que soit la borne ou le côté, ni dans la défausse) ; en variante tactique, y ajouter les troupes d'élite non jouées (Joker seulement si l'adversaire n'en a pas déjà un posé) ;
    2.  énumérer les complétions possibles de la formation adverse ;
    3.  évaluer chacune avec `EvaluateurCombinaison` ;
    4.  accepter si **aucune** ne bat le revendiquant (à égalité parfaite, le revendiquant gagne : il a complété en premier).
-   Ne jamais accepter par défaut ; rester performant (pruning/mémoïsation).

Exemple officiel à tester : adversaire 7 vert, 4 mauve, 3 bleu ; revendiquant 5 vert, 5 rouge + 5 bleu posé → la borne est gagnée.

## 4.7 Fin de manche et de partie

La manche s'arrête **immédiatement** quand un joueur contrôle **5 bornes** (même dispersées) ou **3 bornes adjacentes** (`i`, `i+1`, `i+2`). Vérifier après **chaque** attribution de borne, même au milieu d'une série de revendications.

**Plusieurs manches :** nombre fixé avant le début (`manchesGagnantes`). Fin de manche : le vainqueur marque **5 points**, l'adversaire marque **autant de points que de bornes qu'il contrôle**. Le plus de points à la fin l'emporte. Entre deux manches : nouvelles pioches mélangées, bornes réinitialisées, mains redistribuées, défausse vidée, `nbTactiquesJouees` remis à zéro, scores conservés.

## 4.8 Les 10 cartes Tactique

Chaque effet est une classe `EffetCarte` (Strategy) enregistrée dans `RegistreEffets` :

``` java
public interface EffetCarte {
    ResultatValidation valider(Partie partie, Joueur joueur, Action action);
    void appliquer(Partie partie, Joueur joueur, Action action);
}
```

Toutes comptent pour la limite « +1 ».

**Troupes d'élite** (se posent dans une formation comme une carte Clan) :

| Carte | Effet |
|---|---|
| **Joker** (×2) | Carte Clan de couleur et valeur libres (choisies à la revendication). **Un seul Joker par joueur de son côté de la frontière.** Si un Joker est posé et que le joueur pioche le second, il le **garde en main** jusqu'à la fin. |
| **Espion** | Valeur **7**, couleur libre. |
| **Porte-Bouclier** | Valeur **1, 2 ou 3**, couleur et valeur libres. |

**Modes de combat** (posés sur la **tuile Borne**, jamais sur une borne revendiquée) :

| Carte | Effet |
|---|---|
| **Colin-Maillard** | La borne se gagne par la **somme seule** des valeurs, sans combinaison. |
| **Combat de Boue** | Il faut **4 cartes** de chaque côté pour revendiquer ; capacité des deux formations = 4. |

**Ruses** (effet réalisé, puis carte **face visible dans la défausse**) :

| Carte | Effet |
|---|---|
| **Chasseur de Tête** | Piocher **3 cartes** d'une pioche ou des deux, puis choisir **2 cartes de toute la main** et les placer **sous la pioche correspondante** (Clan sous Clan, Tactique sous Tactique). |
| **Stratège** | Prendre une carte Clan ou Tactique **de son côté** sur une borne non revendiquée ; la placer sur **une autre borne non revendiquée** ou la **défausser**. |
| **Banshee** | **Défausser** une carte Clan ou Tactique **du côté adverse** sur une borne non revendiquée. |
| **Traître** | Prendre une carte **Clan** (pas Tactique) **du côté adverse** sur une borne non revendiquée et la placer **de son côté** sur une borne non revendiquée. |

Conséquences à gérer et tester : retirer une carte d'une formation complète la rend incomplète (`ordreCompletion` réinitialisé) ; retirer un Joker libère l'emplacement Joker ; les cartes défaussées vont dans `Partie.defausse` ; `nbTactiquesJouees` ne diminue jamais.

## 4.9 Extensions (nouvelles cartes de l'équipe)

Cartes **conçues par l'équipe**, proposées en début de partie (oui/non) :

-   décrites par écrit dans `EXTENSIONS.md` (nom, catégorie, effet, conditions, limites) ;
-   rattachées à une catégorie existante (troupe d'élite, mode de combat ou ruse) pour réutiliser pose et évaluation ;
-   implémentées par **une classe `EffetCarte` + un enregistrement dans `RegistreEffets`** : aucun changement dans `Partie`, `Arbitre` ni `ReglesBase` ;
-   testées comme les cartes officielles ; sauvegardables (identifiant stable).

Propositions de départ (l'équipe valide ou remplace ; n'implémenter que ce qui figure dans `EXTENSIONS.md`) :

| Carte | Catégorie | Effet suggéré |
|---|---|---|
| **Muraille** | Mode de combat | Sur une borne non revendiquée : les cartes de **son côté** ne peuvent plus être ciblées par Banshee, Traître ou Stratège adverses. |
| **Éclaireur** | Ruse | Consulter les 3 premières cartes d'une pioche (visibles de lui seul) et en placer une sous la pioche. |
| **Renfort** | Troupe d'élite | Valeur 5, couleur libre ; un exemplaire par joueur sur le plateau. |

## 4.10 Variante Experts

Exclue : ne pas l'implémenter ni la proposer.

## 4.11 Points ambigus et décisions par défaut

Appliquer la décision, la rendre remplaçable si possible, la noter dans `TODO_RULES.md`.

| Point | Décision par défaut |
|---|---|
| Premier joueur | Tirage aléatoire (graine injectable) ou configuration |
| Premier joueur de la manche suivante | Le perdant de la manche précédente |
| Sens de `manchesGagnantes` | Nombre de manches à jouer ; scoring 5 points / bornes contrôlées |
| Égalité finale sur plusieurs manches | Partie nulle |
| Classement à 4 cartes (Combat de Boue) | Généraliser : suite de 4 valeurs successives, 4 cartes de même valeur, de même couleur, mêmes rangs relatifs, puis somme |
| Revendication après un tour « passé » | Autorisée |
| Revendication refusée | Sans pénalité, état inchangé |
| Plusieurs modes de combat sur une borne | Au plus un |
| Ruse sans cible légale | Carte non jouable |
| Main déjà à 7 après Chasseur de Tête | Pas de pioche supplémentaire |
| Ruses futures de l'adversaire dans la revendication anticipée | Non anticipées |
| Cartes polyvalentes de l'adversaire à la comparaison | Meilleure affectation automatique |
| Blocage (aucune action possible des deux côtés) | Détecter ; fin de manche avec décompte des bornes ; égalité si égal |
| Mode de combat sur une borne déjà revendiquée | Interdit (déduit : une borne revendiquée est figée ; non écrit dans le PDF) |
| Destination d'un Stratège ou d'un Traître | Borne non revendiquée **avec place libre** dans la formation du joueur (déduit de la limite de cartes) |
| 9-1-2 comme suite | Non : les valeurs ne bouclent pas (déduit de « valeurs successives ») |
| Extensions sans variante tactique | **Autorisées** (le sujet ne les lie pas à la variante) : les cartes d'extension forment alors seules la pioche Tactique, avec main de 7, deux pioches, choix de pioche et limite « +1 » |
| Extensions : pioche et limite « +1 » | Pioche Tactique ; comptent dans la limite |

------------------------------------------------------------------------

# 5. Composants de règles

**`ReglesPartie`** (interface) isole les règles appliquées :

``` java
ResultatValidation actionAutorisee(Partie partie, Joueur joueur, Action action);
int capaciteBorne(Borne borne);
boolean peutRevendiquer(Partie partie, Joueur joueur, Borne borne);
int tailleMainCible(ConfigurationPartie configuration);
```

-   **`ReglesBase`** : 3 cartes par côté, pose sur borne non revendiquée, phases du tour, main de 6, pioche unique.
-   **`ReglesTactiques`** : spécialise `ReglesBase` pour la variante tactique : main de 7, deux pioches et choix, limite « +1 », passage, Joker unique, capacité 4 avec Combat de Boue, validation déléguée à `EffetCarte`. Préférer la composition à une hiérarchie profonde.

**`Arbitre`** — `verifierRevendication(partie, demandeur, borne)` et `verifierFin(partie)` : borne non attribuée ; formation du demandeur complète ; si les deux formations sont complètes, comparaison (mode de combat inclus) ; sinon revendication anticipée via `CalculateurRevendicationAnticipee` ; résultat structuré `ResultatRevendication(boolean acceptee, RaisonRevendication raison)` (enum, pas de chaînes en dur). Jamais d'acceptation automatique. Distinguer **demande** de revendiquer (intention) et **décision** (calculée par l'arbitre).

**`EvaluateurCombinaison`** — `evaluer(formation, borne)` et `comparer(a, b)` (positif si `a > b`, 0 si égalité parfaite, négatif sinon). Calcul pur : ne modifie jamais la partie. Gère cartes polyvalentes, Colin-Maillard, formations à 4 cartes.

**`VerificateurVictoire`** — 5 bornes ou 3 adjacentes ; calcule les points de manche. Logique unique, non dupliquée.

------------------------------------------------------------------------

# 6. Patron Strategy — joueur virtuel

``` java
public interface StrategieJeu {
    Action choisirAction(Partie partie, JoueurVirtuel joueur);
}
```

-   **`StrategieAttaque`** : privilégie la prise rapide de bornes (formations offensives, revendication dès qu'elle est valide).
-   **`StrategieDefense`** : privilégie la sécurité (préserver les formations prometteuses, limiter les risques, contrer l'adversaire).

`JoueurVirtuel` **délègue par composition** (`strategie.choisirAction(partie, this)`) ; pas d'héritage entre stratégies. Les stratégies doivent gérer **toutes les phases du tour** : pose, jeu de carte Tactique avec ses cibles, revendication (uniquement plausible, preuve anticipée incluse), fin des revendications, choix de pioche, passage.

Le moteur reste responsable de la légalité : action invalide → nouvelle proposition ou **repli sûr** (première action légale). Stratégies cohérentes, **déterministes dans les tests** (`Random` injecté), **ne bloquant jamais** la partie.

------------------------------------------------------------------------

# 7. Patron Singleton — sauvegarde

``` java
public final class GestionnaireSauvegarde {
    private static final GestionnaireSauvegarde INSTANCE = new GestionnaireSauvegarde();
    private GestionnaireSauvegarde() {}
    public static GestionnaireSauvegarde getInstance() { return INSTANCE; }
    public void sauvegarder(Partie partie, Path fichier) { ... }
    public Partie charger(Path fichier) { ... }
}
```

`INSTANCE` privé `static final`, constructeur privé, `getInstance()` publique statique, méthodes d'instance (la classe n'est pas entièrement statique).

**À sauvegarder, pour reprendre exactement la partie :** configuration ; joueurs (nom, type, stratégie) ; scores et manche courante ; joueur courant, **phase du tour**, numéro de tour ; `nbTactiquesJouees` ; mains ; formations dans l'ordre de pose avec `ordreCompletion` ; **modes de combat** posés ; propriétaires de bornes ; **pioche Clan et pioche Tactique dans l'ordre exact** (y compris cartes remises sous la pioche) ; **défausse** ; état des effets durables des extensions.

**Format :** explicite et **versionné** (JSON de préférence), identifiants de cartes stables, DTO (`DonneesSauvegarde`) ; pas de sérialisation Java native. Limiter les dépendances : si une bibliothèque JSON est utilisée, elle doit être fournie avec le livrable.

**Au chargement, vérifier les invariants** : deux joueurs, neuf bornes, **chaque carte dans exactement une zone** (main, formation, pioche, défausse, mode posé), 54 cartes Clan sans doublon ni perte (10 Tactique + extensions si actives), au plus un Joker par côté, phase et joueur valides. Fichier absent/corrompu → `SauvegardeException` explicite, sans partie à moitié reconstruite.

------------------------------------------------------------------------

# 8. Déroulement d'un tour

`PhaseTour` : `ACTION`, `REVENDICATION`, `PIOCHE`, `FIN_MANCHE`. Le moteur impose l'ordre ; ni la console ni les stratégies ne le contrôlent.

1.  Partie non terminée ; identifier le joueur courant.
2.  **ACTION** : obtenir `PLACER_CARTE`, `JOUER_CARTE`, `REMPLACER_CARTE` (si effet) ou `PASSER_TOUR` (console ou stratégie). Valider via `ReglesPartie` ; invalide → aucun changement, refus expliqué.
3.  Appliquer : troupe → ajout à la formation (`ordreCompletion` si complète) ; mode de combat → pose sur la borne et mise à jour de la capacité ; ruse/extension → effet via `EffetCarte` puis défausse ; `nbTactiquesJouees` incrémenté pour toute carte Tactique.
4.  **REVENDICATION** : 0, 1 ou plusieurs `REVENDIQUER_BORNE`, puis `TERMINER_REVENDICATIONS`. Chaque demande passe par l'`Arbitre`. Si acceptée → attribution puis **vérification immédiate de la victoire** ; victoire → la manche s'arrête (pas de pioche, pas de tour suivant).
5.  **PIOCHE** : base → pioche Clan ; tactique → `PIOCHER` avec choix (repli sur l'autre pioche si vide). Pas de pioche si la main a déjà la taille cible ou si rien n'est piochable.
6.  Détecter un blocage (§ 4.11), `changerJoueur()`.
7.  Émettre des `EvenementPartie` à chaque étape significative.

L'ordre est **centralisé dans `Partie.executerAction`** pour pouvoir l'ajuster sans disperser la logique.

------------------------------------------------------------------------

# 9. Interface en ligne de commande

Couche d'adaptation **sans règle métier**, branchée comme `PartieListener`, utilisant uniquement l'API publique du moteur.

Fonctions minimales :

1.  nouvelle partie ou chargement d'une sauvegarde ;
2.  choix du type et du nom des deux joueurs, et de la stratégie des virtuels ;
3.  options : **variante tactique (oui/non)**, **extensions (oui/non)**, **nombre de manches** (Experts jamais proposée) ;
4.  affichage des neuf bornes : formations, modes de combat, propriétaires ; pioches (cartes restantes) ; **défausse** ;
5.  affichage de la main du joueur humain courant, avec le texte d'effet des cartes Tactique ;
6.  demande d'action selon la phase (poser, jouer une Tactique avec saisie guidée de ses cibles, passer, revendiquer, terminer, choisir la pioche) ;
7.  erreurs de saisie et refus d'action avec la raison ; résultat des revendications ; scores de manche ; vainqueur ;
8.  sauvegarde en cours de partie ;
9. en humain contre humain, **masquer la main de l'autre** (écran d'échange de joueur) ; en partie avec ordinateur, afficher son action.

``` text
Borne 1 : Joueur A [Rouge-2, Bleu-4] | Joueur B [Vert-1]
Borne 2 : Joueur A []                  | Joueur B [Jaune-5] (Colin-Maillard)
Pioche Clan : 31 | Pioche Tactique : 6 | Défausse : 2
Commandes : jouer <carte> <borne> | passer | revendiquer <borne> | fin | piocher clan|tactique | sauvegarder <fichier>
```

Syntaxe indicative.

------------------------------------------------------------------------

# 10. Erreurs et invariants

**Cas à gérer proprement :** carte absente de la main ; borne inexistante ou attribuée ; formation complète ; second Joker ; limite « +1 » dépassée ; passage refusé alors qu'une carte Clan est jouable ; action hors phase ; ruse sans cible légale ou cible invalide ; revendication impossible ou refusée ; pioche(s) vide(s) ; manche ou partie terminée ; blocage ; sauvegarde absente/corrompue ; action invalide d'un joueur virtuel ; configuration incompatible.

**Invariants :** deux joueurs, neuf bornes ; chaque carte dans **exactement une zone** ; carte jouée retirée de la main ; au plus un propriétaire et un mode de combat par borne ; un joueur ne joue qu'à son tour ; action invalide sans effet sur l'état ; aucune action après la fin ; au plus un Joker par côté ; `|nbTactiquesJouees(A) − nbTactiquesJouees(B)| ≤ 1`.

Utiliser des exceptions métier ou des résultats structurés ; pas de `catch (Exception)` silencieux.

------------------------------------------------------------------------

# 11. Tests automatisés (JUnit 5)

Écrire les tests avant ou avec les règles complexes.

| Domaine | À couvrir |
|---|---|
| Création | 2 joueurs, 9 bornes, 54 cartes sans doublon (+10 Tactique), mains de 6/7, pas de pioche Tactique en jeu de base |
| Pose | carte possédée sur borne libre ; refus (non possédée, formation complète, borne attribuée) ; action invalide sans changement d'état |
| Combinaisons | les 5 types et leur ordre ; départage somme puis complétion ; 9-1-2 non suite ; ordre de pose indifférent ; Colin-Maillard ; cartes polyvalentes ; 4 cartes (Boue) |
| Revendication | formations complètes (gagnée/perdue/égalité) ; refus sans changement ; borne attribuée ; demandeur incomplet ; **anticipée** (acceptée / refusée, main du revendiquant non retirée, cartes visibles retirées) ; exemple officiel ; `ordreCompletion` après retrait |
| Victoire et manches | 5 bornes ; 3 adjacentes ; 3 non adjacentes sans victoire ; arrêt immédiat en pleine série de revendications ; scoring 5 / bornes ; enchaînement de manches ; plus d'action après la fin |
| Tour et pioche | alternance ; ordre ACTION→REVENDICATION→PIOCHE ; pioche vide ; choix de pioche et repli ; aucune pioche si les deux vides |
| Variante tactique | limite « +1 » ; passage conditionnel ; Joker unique et second Joker gardé ; Espion ; Porte-Bouclier ; Combat de Boue (capacité 4) ; Colin-Maillard ; un mode par borne ; **Chasseur de Tête, Stratège, Banshee, Traître** (cas valides et refus de cibles invalides) ; ruses dans la défausse |
| Extensions | activation au démarrage ; effets de chaque carte ; **ajout d'une carte de test dans `RegistreEffets` sans modifier `Partie`** |
| Strategy | délégation ; toutes les phases ; remplacement en cours de partie ; action invalide sans corruption ; **parties ordinateur/ordinateur toujours terminées**, avec et sans tactique, sur plusieurs graines |
| Événements | écouteurs notifiés ; plusieurs écouteurs ; moteur utilisable sans écouteur |
| Sauvegarde | aller-retour ; joueur courant, phase, scores, manche ; mains, formations, modes, propriétaires ; pioches (ordre exact) et défausse ; **partie reprise identique à une partie non interrompue** ; fichier absent/invalide/doublons → exception |

------------------------------------------------------------------------

# 12. Qualité du code et documentation

-   **Javadoc complète** sur classes, interfaces, enums, méthodes et attributs non triviaux, aux niveaux **application** (page de présentation), **packages** (`package-info.java`) et **classes** (`@param`, `@return`, `@throws`).
-   **Conventions Oracle** (nommage, indentation, blocs, casse). **Aucun code mort ni bloc commenté.**
-   Noms explicites, langue **cohérente** dans tout le projet.
-   Collections/`Optional`/enums plutôt que structures ad hoc ; `final` quand pertinent ; pas d'attribut public.
-   Pas de nombres magiques (3, 4, 6, 7, 9, 54 en constantes nommées).
-   Méthodes courtes ; une classe, une responsabilité.
-   Dépôt organisé pour la remise : sources dans `src`, classes compilées dans `classes`, documentation (Javadoc, diagrammes initial et final, état de l'application) dans `doc`.

------------------------------------------------------------------------

# 13. Plan de réalisation

Le projet reste compilable à chaque étape.

1.  **Socle** : dépôt, build, tests, packages et `package-info.java`, enums.
2.  **Modèle** : `Carte`, `CarteClan`, `Formation`, `Borne`, `Pioche`, `Joueur`, `Partie` (2 joueurs, 9 bornes, distribution).
3.  **Règles de base** : pose, évaluation, arbitrage, revendication normale **puis anticipée**, victoire, manches.
4.  **Tour, événements, console** : phases, `PartieListener`, console humain/humain, `CHANGELOG_CONCEPTION.md`.
5.  **Joueur virtuel** : `StrategieJeu`, `StrategieAttaque`, `StrategieDefense` ; les 4 confrontations.
6.  **Variante tactique** : deux pioches, main de 7, limite « +1 », passage ; `EffetCarte` + `RegistreEffets` ; les 10 cartes ; évaluateur et revendication anticipée mis à jour.
7.  **Extensions** : `EXTENSIONS.md`, effets, option au démarrage, test d'extensibilité.
8.  **Sauvegarde** : DTO, format versionné, Singleton, invariants, tests de reprise.
9.  **Validation** : tous les tests ; parties complètes (base, tactique, extensions, manches) ; pioches vides et blocages ; Javadoc ; fichiers de suivi à jour.

------------------------------------------------------------------------

# 14. Critères d'acceptation

Le moteur est prêt lorsque :

1.  le projet compile et les tests passent ;
2.  une partie complète se joue en ligne de commande, dans les **4 configurations** de joueurs ;
3.  règles de base, départage et pioche vide sont corrects ;
4.  revendications **normale et anticipée** et victoires (5 / 3 adjacentes) sont gérées, la manche s'arrêtant immédiatement ;
5.  le jeu en **plusieurs manches** avec points fonctionne ;
6.  la **variante tactique complète** fonctionne (deux pioches, main de 7, limite « +1 », passage, **les 10 cartes avec leurs effets réels**) ;
7.  les **extensions** sont activables au démarrage et les cartes validées sont jouables ;
8.  sauvegarde et chargement reprennent une partie cohérente (pioches, défausse, modes, phase) ;
9.  l'ordinateur joue des actions légales à toutes les phases ;
10. la variante Experts n'est ni proposée ni implémentée ;
11. la console n'accède pas aux données internes et passe par `PartieListener` ; le moteur est prêt pour une seconde vue sans modification des règles ;
12. Javadoc complète, code propre, `TODO_RULES.md`, `CHANGELOG_CONCEPTION.md`, `ETAT_APPLICATION.md` et `EXTENSIONS.md` à jour.

------------------------------------------------------------------------

# 15. Consignes finales à Cursor

Commence par **analyser le dépôt** et présente un court état des lieux (structure, version Java, build, classes présentes, manques). Propose ensuite un plan adapté à l'existant ; ne réécris pas tout sans nécessité ; avance par petites étapes en compilant et testant.

**Ne jamais inventer une règle** : applique la décision du § 4.11 ou note le point dans `TODO_RULES.md`, propose un point d'extension et continue.

À la fin, fournir : commandes de compilation et de lancement ; commandes console ; résumé des classes ; écarts avec le diagramme UML ; résultats des tests ; règles ou effets restant à confirmer ; état de l'application.