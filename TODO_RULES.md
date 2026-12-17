# Règles à confirmer

Le moteur applique le livret `PROJET LO02 A26_version corrigée.pdf`.
Lorsqu'un point n'y est pas tranché, le comportement est isolé et indiqué ici.
Il ne faut pas le prendre pour une règle officielle.

## Couleurs

Le livret annonce six couleurs et cite, dans les exemples, rouge, bleu, vert et mauve.
Jaune et orange complètent le paquet de 54 cartes. Seule l'égalité de couleur entre en jeu :
les libellés jaune et orange sont interchangeables si l'équipe retient d'autres noms.

## Combat de boue

Le livret dit seulement qu'il faut quatre cartes de chaque côté.
Toutes les combinaisons décrites sont des combinaisons de trois cartes.
Le classement retenu, dans `EvaluateurCombinaison`, est le meilleur ensemble de trois cartes
parmi les quatre. Le départage par somme porte sur ce triplet.
C'est le seul endroit à modifier si la règle officielle est autre.

## Égalité et carte qui complète

À type égal, la somme la plus élevée l'emporte.
À somme égale, la borne revient à qui a complété sa formation en premier.
Le livret parle de la troisième carte. Avec le Combat de boue, le même départage
utilise la carte qui fait atteindre la capacité exigée, ici la quatrième.
Colin-Maillard ne change pas ce départage : il supprime seulement les familles de combinaisons.

Une revendication refusée ne donne pas la borne à l'adversaire.
L'autre joueur doit la revendiquer à son tour.

## Revendication anticipée

La preuve n'utilise que les cartes déjà posées pour savoir ce qui est indisponible.
Les cartes encore en main ou dans une pioche, y compris la main du demandeur,
sont traitées comme jouables par l'adversaire. La défausse ne l'est pas.
Un second Joker est exclu si l'adversaire en a déjà un de son côté.
La limite « une carte tactique de plus » n'est pas utilisée dans la preuve :
elle peut disparaître plus tard, et la preuve ne serait plus irréfutable.

Le Joker peut recevoir une couleur et une valeur déjà présentes sur la borne.
Le livret ne l'interdit pas.

## Déroulement quand aucune pose n'est possible

Le livret ouvre la revendication après avoir posé une carte sur une borne, avant la pioche.
Si le joueur ne peut plus poser de carte Clan, le moteur ouvre quand même cette fenêtre,
puis passe la main sans piocher si aucune carte n'a été jouée.
Sans cela, des bornes complètes resteraient impossibles à revendiquer en fin de partie.

Une ruse n'est pas posée sur une borne : elle n'ouvre pas la revendication.
Elle enchaîne sur la pioche, ou sur le rejet du Chasseur de tête.

## Chasseur de tête

L'action n'est acceptée que si trois cartes peuvent réellement être piochées
et si deux cartes pourront ensuite être reposées.
Après le rejet, il n'y a pas une pioche normale supplémentaire :
l'effet a déjà réalimenté la main. Les deux cartes repartent sous la pioche
de leur famille, dans l'ordre indiqué.

## Extensions

Le sujet demande de concevoir les cartes. Elles ne figurent pas dans le livret.
Trois cartes, un exemplaire chacune, entrent dans le paquet Clan si l'option est oui :

- Élan : se joue depuis la main et ouvre la revendication, puis la pioche habituelle.
- Récupération : reprend la dernière carte Clan de la défausse.
- Trouble : défausse la première carte de la pioche Clan.

Une extension ne se pose pas sur une borne. Sans l'option, aucune n'entre dans le paquet.

## Manches et départ

`manchesGagnantes` est lu comme le nombre de manches de frontière à remporter.
Le vainqueur d'une manche marque 5 points, l'autre marque autant de points que de bornes
qu'il contrôle. Avec la valeur 1, une seule manche suffit, et la victoire est celle du livret
(cinq bornes, ou trois adjacentes).

Le joueur annoncé en premier commence chaque manche.
Le critère « qui a voyagé le plus récemment près de l'Écosse » n'est pas une règle du moteur.

La variante Experts n'est ni proposée ni implémentée.

## Pioche tactique

Le choix entre les deux pioches est une décision du joueur.
Il est représenté par `TypeAction.PIOCHER`, absent du diagramme UML,
parce que le livret l'impose dès que les deux pioches ont encore des cartes.

## Modes de combat cumulés

Colin-Maillard et Combat de boue peuvent être posés sur la même borne :
chaque texte modifie une dimension différente, et aucun n'interdit l'autre.
Le Traître peut déposer la carte Clan volée sur la même borne, de son côté.
