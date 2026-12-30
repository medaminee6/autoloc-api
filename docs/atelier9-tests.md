# Atelier 9 - Keyword et JPQL

Les 7 recherches sont exposees par `RechercheController` dans le groupe Swagger
**Atelier 9 - Keyword et JPQL**. Le controleur delegue au service ; les reponses
sont des DTO. Les trois premieres requetes utilisent les mots-cles Spring Data,
les quatre suivantes utilisent `@Query` JPQL dans les repositories.

## Tester sur votre base MySQL

1. Demarrer MySQL puis `AutolocApiApplication` avec `DB_PASSWORD` configure.
2. Ouvrir http://localhost:8081/api/swagger-ui.html.
3. Ouvrir le groupe Atelier 9, puis **Try it out**, renseigner les parametres
   et cliquer sur **Execute**.
4. Utiliser des noms, identifiants et dates presents dans votre base. Une liste
   vide avec HTTP 200 signifie qu'aucune donnee ne correspond aux filtres.

Tous les chemins ci-dessous sont des GET, precedes de `http://localhost:8081/api`.

| Besoin | Chemin | Parametres |
| --- | --- | --- |
| K1 - Contrats du client | `/recherches/keyword/contrats-client` | `nom`, `prenom` |
| K2 - Reservations du client pour un vehicule | `/recherches/keyword/reservations-client-vehicule` | `idClient`, `idVehicule`, `dateDebut`, `dateFin` |
| K3 - Agences avec un contrat au-dessus du seuil | `/recherches/keyword/agences-montant` | `montant` |
| J1 - Vehicules disponibles | `/recherches/jpql/vehicules-disponibles` | `ville`, `categorie`, `dateDebut`, `dateFin` |
| J2 - Chiffre d'affaires par agence | `/recherches/jpql/chiffre-affaires-agences` | Aucun |
| J3 - Contrats a echeance sous N heures | `/recherches/jpql/contrats-echeance` | `heures` |
| J4 - Top 5 clients | `/recherches/jpql/top-clients` | Aucun |

Dates au format `AAAA-MM-JJ`. Pour K2, les bornes filtrent **dateFin** inclusivement
et les resultats sont tries par dateFin decroissante. K3 compare chaque contrat
au seuil avec `>` et retourne chaque agence une seule fois.

Pour J1, les dates sont inclusives ; les reservations CONFIRMEE et EN_ATTENTE
qui chevauchent la periode excluent le vehicule. Le vehicule doit avoir le statut
DISPONIBLE. Les reservations ANNULEE et TERMINEE ne bloquent pas la periode.
J2 somme les montants des contrats et inclut les agences sans contrat avec 0.
J3 retourne les contrats valides lies a une reservation CONFIRMEE : le modele
utilise LocalDate et la location expire a minuit apres dateFin, heure de Tunis.
J4 compte les reservations de tous statuts et departage les egalites par ID.

## Reproduire les captures sans modifier MySQL

Dans IntelliJ, lancer la methode `main` de la classe de test
`tn.esprit.autoloc.support.Atelier9DemoApplication`.
Cette application utilise H2 en memoire sur le port **8082** :
http://localhost:8082/api/swagger-ui.html.
Les donnees sont temporaires, sans connexion a la base MySQL.

La collection `postman/AutoLoc-Atelier9.postman_collection.json` peut aussi etre
importee dans Postman. Sa variable `baseUrl` pointe sur cette demonstration.
Pour MySQL, remplacer sa valeur par `http://localhost:8081/api` et adapter les
identifiants et les dates aux donnees existantes.

Captures effectuees le 11/12/2026 avec les parametres suivants :

| Capture | Parametres | Resultat verifie (HTTP 200) |
| --- | --- | --- |
| 01 - Contrats client | `nom=med`, `prenom=med` | Contrats 1, 2 et 3 |
| 02 - Reservations triees | `idClient=1`, `idVehicule=1`, `dateDebut=2026-12-11`, `dateFin=2026-12-23` | Reservations 3, 2, 1 ; fins 23, 12, 11 decembre |
| 03 - Agences montant | `montant=300` | Agence med Tunis et Agence Sousse |
| 04 - Disponibilite | `ville=Tunis`, `categorie=CITADINE`, `dateDebut=2026-12-21`, `dateFin=2026-12-23` | Vehicule 2 uniquement ; vehicule 1 exclu pour chevauchement |
| 05 - Chiffre d'affaires | Aucun | Tunis : 720 ; Sousse : 450 ; agence sans contrat : 0 |
| 06 - Echeance | `heures=48` | Contrats 1 et 2 |
| 07 - Top 5 | Aucun | Nombres de reservations : 3, 2, 1, 1, 1 |

La demonstration utilise `med / med` et l'immatriculation `1658098` pour le
vehicule 1. Les dates des donnees de demonstration se recalculent par rapport
au jour de lancement : adapter les filtres si la demonstration est relancee
un autre jour. Les fichiers JSON joints aux captures contiennent les reponses
reelles completes, y compris les lignes qui necessitent de defiler dans Swagger.

## Verification automatique

```powershell
.\mvnw.cmd -B '-Dtest=Atelier9QueryTests,SchedulerServiceTests' test
```

15 tests passes : 8 tests Atelier 9 sur une vraie base H2 isolee et 7 tests
de regression des schedulers. Couverture des bornes de dates, chevauchements,
tri, seuil strict, sommes, limite de 5, echeances et parametres invalides.
