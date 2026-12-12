# French Chic — Application « Ventes & stock » (Sprint 3)

Application Java Swing de vente en ligne. Le client consulte le catalogue,
**recherche un produit par son nom ou le filtre par catégorie**, remplit son
panier, saisit ses informations de livraison (avec des **exemples indicatifs
grisés** qui s'effacent à la saisie) et confirme sa commande (paiement à la
livraison, achat en tant qu'invité). Les produits et les commandes sont
enregistrés dans une base **PostgreSQL**, accédée via **JPA / Hibernate**.

## Nouveautés du sprint 3

- **Écran 1** : liste déroulante des catégories (« Toutes les catégories »
  par défaut) et barre de recherche par nom (partielle, sans tenir compte des
  majuscules). Les deux critères se combinent. Si rien ne correspond, le
  message « Aucun produit ne correspond à votre recherche » s'affiche.
  Le panier n'est jamais modifié par un changement de filtre.
- **Écran 3** : exemples grisés dans les champs de livraison (jamais comptés
  comme une valeur saisie) ; contrôle renforcé : nom et prénom en lettres,
  adresse d'au moins 5 caractères, email valide, téléphone français à
  10 chiffres (`0X XX XX XX XX`).
- **Base de données** : nouvelle colonne `produit.categorie` (6 produits de
  départ répartis en 6 catégories).

## Prérequis

- **Java 21** (JDK, pas seulement JRE). Vérifier : `java -version` et `javac -version`.
- **Maven 3.9 ou plus récent** (télécharge Hibernate et le pilote PostgreSQL :
  pas besoin de dossier `lib/`). Vérifier : `mvn -version`.
- **PostgreSQL 14 ou plus récent**, installé en local (port 5432).

## Installation de la base (une seule fois)

Chacun utilise sa propre base locale. Depuis la racine du projet :

```powershell
& "C:\Program Files\PostgreSQL\19\bin\psql.exe" -U postgres -c "CREATE DATABASE frenchchic"
& "C:\Program Files\PostgreSQL\19\bin\psql.exe" -U postgres -d frenchchic -f sql/schema.sql
```

(adapter `19` à votre version de PostgreSQL ; sous macOS/Linux : `psql -U postgres ...`).
Le script crée les tables `produit`, `commande` et `ligne_commande`, ajoute 6
produits de départ avec leur catégorie et peut être **relancé sans risque**.

**Vous aviez déjà une base du sprint 2 ?** Relancez simplement la même
commande `-f sql/schema.sql` : elle ajoute la colonne `categorie` et classe les
produits existants, sans toucher aux stocks ni aux commandes.

Copier ensuite `db.properties.example` en **`db.properties`** (à la racine du
projet) et y mettre le mot de passe de l'utilisateur `postgres`. Ce fichier
n'est pas versionné : le mot de passe ne part jamais sur GitHub.

## Compiler et lancer

Depuis la racine du projet :

```
mvn compile
mvn exec:java -Dexec.mainClass=frenchchic.Main
```

La fenêtre « French Chic » s'ouvre sur la liste des produits. Si le message
« Fichier de configuration introuvable » apparaît, `db.properties` n'est pas
dans le dossier depuis lequel vous lancez la commande.

## Tests

Lot 1 — couche métier, sans base de données :

```
mvn exec:java -Dexec.mainClass=Lot1MetierTests
```

Lot 2 — contrôleur (dont recherche, catégories et validation de la
livraison du sprint 3), sans base de données (dépôts simulés en mémoire) :

```
mvn exec:java -Dexec.mainClass=Lot2ControleurTests
```

Lot 2 — persistance JPA, sur une **base de test séparée** (elle est vidée à
chaque test ; les tests refusent de tourner sur une base dont l'URL ne
contient pas « test »). Création de la base de test, une seule fois :

```powershell
& "C:\Program Files\PostgreSQL\19\bin\psql.exe" -U postgres -c "CREATE DATABASE frenchchic_test"
& "C:\Program Files\PostgreSQL\19\bin\psql.exe" -U postgres -d frenchchic_test -f sql/schema.sql
```

Lancement (mêmes identifiants que `db.properties`, seule l'URL change) :

```
mvn exec:java -Dexec.mainClass=Lot2PersistanceTests -Dfrenchchic.url=jdbc:postgresql://localhost:5432/frenchchic_test
```

## Organisation du code

Architecture en trois couches (Vue / Contrôleur / Métier), plus la persistance :

| Package                            | Classes principales                                            | Rôle                                              |
|------------------------------------|----------------------------------------------------------------|---------------------------------------------------|
| `frenchchic`                       | `Main`                                                         | Crée la connexion, les dépôts, la session et la fenêtre |
| `frenchchic.vue`                   | `FenetreFrenchChic`, `EcranAccueil`, `EcranPanier`, `EcranLivraisonPaiement`, `EcranConfirmation` | Les 4 écrans et la navigation |
| `frenchchic.controleur`            | `SessionPasserCommande`, `ValidateurLivraison`                 | CU « Passer commande en ligne » (dont `consulterProduits`, `filtrerProduits`) |
| `frenchchic.metier`                | `Produit`, `Panier`, `LignePanier`, `Commande`, `InfosLivraison`, `GenerateurNumeroTransaction` | Règles métier |
| `frenchchic.metier.persistance`    | `DepotProduits`, `DepotCommandes`, `ConnexionBD`               | Accès à PostgreSQL via JPA (`ConnexionBD` lit `db.properties`) |

Choix de conception pour la persistance :

- Chaque produit a une **référence** unique (ex. `ROBE-001`), clé de la table
  `produit`, et une **catégorie** (ex. `Robes`). Deux objets `Produit` de même
  référence sont égaux (`equals`) : le dépôt crée un nouvel objet à chaque lecture.
- La recherche par nom (`LIKE` sur le libellé en minuscules) et par catégorie
  est faite par `DepotProduits.rechercher(motCle, categorie)`.
- Une commande et ses lignes sont enregistrées dans **une seule transaction**.
- Les commandes ne sont **jamais modifiées ni supprimées** (conservation
  10 ans) : la base le refuse grâce à des déclencheurs.
- Les lignes de commande gardent le libellé et le prix **du jour de l'achat**.
- Le numéro de transaction `TR-AAAAMMJJ-NNNNNN` est unique : le numéro d'ordre
  `NNNNNN` suit le plus grand déjà enregistré.

## Équipe — Groupe B

Sarah Benazouz (PO), Emna Bengara (SM), Khaoula Hajlaoui, Yasmine El-Hainous, Yassmin Zouarhi.
