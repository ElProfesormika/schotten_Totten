# Schotten Totten

Moteur du jeu Schotten Totten pour le projet LO02. Il se joue en ligne de commande. Il n'y a pas d'interface graphique.

Le livret de règles est la source du comportement. Les points que le livret ne tranche pas sont isolés dans `TODO_RULES.md`. La variante Experts n'est pas implémentée.

## Prérequis

- JDK 17 ou plus récent (le code est compilé en release 17).
- Maven 3.9 ou plus récent, disponible dans le `PATH`, ou installé dans `~/.local/opt/maven`.
- Un terminal UTF-8.

Les scripts `lancer.sh` et `tester.sh` cherchent `mvn` puis `~/.local/opt/maven/bin/mvn`. Le dépôt local Maven utilisé est `~/.m2/repository`.

## Lancer une partie

Depuis la racine du projet :

```bash
./lancer.sh
```

Le script compile le projet, saute les tests, puis ouvre la console :

```bash
java -jar target/schotten-totten-1.0-SNAPSHOT.jar
```

La classe principale est `fr.utt.lo02.schotten.console.ApplicationConsole`.

Sans le script :

```bash
mvn -DskipTests package
java -jar target/schotten-totten-1.0-SNAPSHOT.jar
```

## Lancer les tests

```bash
./tester.sh
```

ou :

```bash
mvn test
```

Les tests JUnit 5 couvrent la création d'une partie, la pose et le tour, les combinaisons, la revendication et la victoire, les cartes tactiques, les stratégies, la sauvegarde et la console.

## Jouer

Chaque choix se fait par un numéro. Le menu n'affiche que les actions possibles à cet instant. Le dernier numéro d'un sous-menu est `Retour`.

Les noms des joueurs, le nom d'un fichier et une graine fixée se saisissent en texte.

### Menu principal

```text
  1. Nouvelle partie
  2. Charger une partie
  3. Quitter
```

### Nouvelle partie

1. Nom du joueur 1, puis type : `1` Humain, `2` Ordinateur.
2. Si le joueur est un ordinateur : `1` Attaque, `2` Défense.
3. Même série de questions pour le joueur 2.
4. Cartes tactiques : `1` Oui, `2` Non.
5. Extensions : `1` Oui, `2` Non. Aucune carte d'extension n'est décrite dans les documents : l'option n'ajoute pas de carte.
6. Nombre de manches gagnantes : `1`, `2` ou `3`.
7. Graine aléatoire : `1` Au hasard, `2` Fixer une graine.

Le joueur annoncé en premier commence chaque manche. Attaque et défense sont les deux stratégies de l'ordinateur, pas des types de joueur.

### Pendant le tour

Le plateau, les scores et la main du joueur humain sont affichés, puis un menu. Selon la phase :

- poser une carte, puis choisir la carte et la borne ;
- jouer une ruse (Chasseur de tête, Banshee, Traître, Stratège), avec les choix demandés un par un ;
- revendiquer une borne, ou passer ;
- piocher dans le paquet clan ou dans le paquet tactique ;
- reposer deux cartes après le Chasseur de tête ;
- sauvegarder ;
- quitter.

Une revendication qui contient un Joker, un Espion ou un Porte-bouclier propose `1` Meilleure combinaison ou `2` Choisir couleur et valeur. L'Espion vaut toujours 7. Le Porte-bouclier vaut 1, 2 ou 3.

L'ordinateur joue seul. Son coup est annoncé par un message, puis le tour passe.

### Fin de manche et fin de partie

À la fin d'une manche, un bandeau indique le vainqueur, les manches gagnées, les points et les bornes. La manche suivante ne commence qu'après Entrée.

À la fin de la partie, le plateau final reste affiché, puis le même bandeau annonce le vainqueur de la rencontre. Entrée ramène au menu principal.

Le vainqueur d'une manche marque 5 points. L'autre marque autant de points que de bornes qu'il contrôle. La partie s'arrête quand un joueur a remporté le nombre de manches demandé.

## Règles retenues

Version classique : 54 cartes Clan, 6 couleurs (rouge, bleu, vert, jaune, mauve, orange) de 1 à 9, 9 bornes, 6 cartes en main. Une formation compte 3 cartes.

Version tactique : 7 cartes en main et un second paquet de 10 cartes Tactique (2 Jokers, Espion, Porte-bouclier, Colin-Maillard, Combat de boue, Chasseur de tête, Stratège, Banshee, Traître). On ne peut pas avoir joué plus d'une carte tactique de plus que l'adversaire. Un seul Joker est autorisé de chaque côté de la frontière.

Un tour consiste à poser une carte sur une borne, éventuellement revendiquer une ou plusieurs bornes, puis piocher. Si les deux paquets contiennent encore des cartes, le joueur choisit lequel. Une pioche vide n'empêche pas de continuer. Une ruse n'est pas posée sur une borne : elle n'ouvre pas la revendication.

Combinaisons, de la plus forte à la plus faible : suite couleur, brelan, couleur, suite, somme. À type égal, la somme la plus élevée l'emporte. À somme égale, la borne revient à qui a complété sa formation en premier. Une revendication refusée ne donne pas la borne à l'adversaire.

La manche est gagnée avec 5 bornes, ou avec 3 bornes adjacentes.

La revendication anticipée exige une formation complète, et que l'adversaire ne puisse pas la battre strictement avec les cartes encore jouables (mains et pioches). La défausse est exclue.

## Sauvegarde

Depuis une partie : menu `Sauvegarder`, puis le nom du fichier. Depuis le menu principal : `Charger une partie`, puis le nom du fichier.

Le format est un JSON propre au projet, version 1. `GestionnaireSauvegarde` est un singleton. La stratégie d'un ordinateur est relue par son nom (`StrategieAttaque`, `StrategieDefense`, `StrategieRepli`). Une sauvegarde qui contient une carte d'extension, ou le drapeau `extensions` à vrai, est refusée.

## Architecture

```text
src/main/java/fr/utt/lo02/schotten/
  domain/        cartes, bornes, joueurs, partie, actions
  rules/         légalité, combinaisons, revendication, victoire
  strategy/      StrategieAttaque, StrategieDefense, StrategieRepli
  persistence/   JSON et GestionnaireSauvegarde
  console/       saisie, affichage, menus
  exceptions/
src/test/java/   tests JUnit 5
```

Le domaine ne lit pas le clavier et n'écrit pas sur la console. Une action illégale ne modifie pas la partie : `executerAction` renvoie un `ResultatAction`. Si la stratégie d'un ordinateur propose un coup illégal, `StrategieRepli` le remplace.

Le [diagramme UML](<diagramUML(4).png>) donne les rôles principaux du moteur.

- `Partie` orchestre les tours et les manches. Elle demande à `ReglesPartie` de vérifier le coup, puis délègue son application à `ActionsPartie`. `Arbitre` vérifie les revendications et les conditions de victoire. `CarteTactique` applique les effets des ruses après validation du coup.
- `JoueurVirtuel` utilise une `StrategieJeu`. L'attaque et la défense partagent la sélection des actions légales dans `SelectionStrategique`. Chaque stratégie fixe sa préférence de pioche et sa manière de noter les poses.
- `GestionnaireSauvegarde` est le singleton chargé des fichiers. `FormatSauvegarde` convertit l'état de la partie vers et depuis le format JSON version 1.
- `MenuConsole` pilote les menus. `FabriquePartieConsole` crée la partie et ses joueurs. `CommandesConsole` traduit les commandes textuelles en actions du moteur.

Les phases sont `JOUER`, `REVENDIQUER`, `PIOCHER`, `DEFAUSSER_CHASSEUR` et `TERMINEE`. Le code ajoute l'action `TypeAction.PIOCHER` au modèle UML pour respecter le choix de pioche prévu par le livret.

## Hors périmètre

- Interface graphique.
- Variante Experts.
- Cartes d'extension concrètes. `CarteExtension` est le point d'ajout ; aucun effet n'a été inventé.
- Le départ « qui a voyagé le plus récemment près de l'Écosse ». Le premier joueur annoncé commence chaque manche.

## Règles isolées

`TODO_RULES.md` décrit les choix qui ne sont pas tranchés par le livret : noms jaune et orange, meilleur triplet en Combat de boue, revendication anticipée, fenêtre de revendication quand aucune pose n'est possible, Chasseur de tête, manches, et cumul des modes de combat. Ce fichier ne doit pas être lu comme une règle officielle.
