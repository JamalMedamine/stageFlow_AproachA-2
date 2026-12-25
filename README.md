# StageFlow Lite

Application web en français de gestion des offres de stage, des candidatures et de leur attribution. Java 21, Spring Boot 3, Spring Security, Spring Data JPA, Thymeleaf et H2.

## Démarrage

Prérequis : JDK 21 et Maven 3.9+.

À la racine du projet, lancer :

```powershell
mvn spring-boot:run
```

Ouvrir <http://localhost:8080>. Au premier démarrage, l’application crée la base H2 locale dans `data/` et initialise les comptes et exemples fictifs. L’application n’a besoin d’aucun service externe.

## Comptes de démonstration

Tous les comptes de démonstration utilisent le mot de passe public `StageFlow!2026`. Ces identifiants sont réservés au développement et ne doivent jamais être réutilisés en production.

| Identifiant | Rôle | Filière / entreprise |
|---|---|---|
| `alice` | Étudiante | Informatique |
| `karim` | Étudiant | Informatique |
| `lea` | Étudiante | Marketing |
| `nora` | Étudiante | Marketing |
| `tuteur.nova` | Tuteur entreprise | NovaTech |
| `tuteur.orbit` | Tuteur entreprise | Orbit Conseil |
| `resp.info` | Responsable | Informatique |
| `resp.marketing` | Responsable | Marketing |

Le hash BCrypt du mot de passe de démonstration est utilisé pour initialiser les utilisateurs ; aucun mot de passe en clair n’est enregistré dans la base. Pour remplacer ce hash en développement, définir `STAGEFLOW_DEMO_PASSWORD_HASH` (hash BCrypt) avant le démarrage. Les données de démonstration ne sont insérées que lorsque la table des comptes est vide.

## Fonctionnalités

- **Étudiant** : recherche par mot-clé et lieu parmi les offres publiées de sa filière ; candidature avec lettre ; suivi, retrait ou acceptation d’une candidature retenue.
- **Tuteur** : création et modification de ses brouillons, soumission à validation, lecture des candidatures de ses offres, passage en étude, décision de retenir ou refuser.
- **Responsable** : validation ou refus motivé des offres soumises de sa filière ; indicateurs du nombre d’offres par statut, du volume de candidatures et du taux de placement.
- **Sécurité** : authentification par identifiant/mot de passe BCrypt ; autorisations serveur par rôle et propriété des données ; CSRF activé sur les formulaires ; historique des transitions de statut.

Les transitions métier sont appliquées dans des transactions. Une offre refusée repasse en brouillon comme demandé ; lorsqu’un étudiant accepte une offre retenue, les autres candidatures actives de cet étudiant sont retirées et le poste accepté est comptabilisé. L’offre passe à « pourvue » lorsque son dernier poste est attribué.

## Tests

```powershell
mvn verify
```

La suite comprend des tests unitaires du service métier, des tests d’intégration Spring MVC/JPA et des tests de bout en bout HTTP avec authentification, formulaires CSRF et rendu Thymeleaf. JaCoCo publie son rapport sous `target/site/jacoco/` et `mvn verify` échoue si la couverture en lignes de `StageFlowService` est inférieure à 60 %.

## Base de données

H2 fichier est la configuration par défaut. Pour utiliser PostgreSQL, fournir une URL JDBC et les identifiants via `DATABASE_URL`, `DATABASE_USERNAME` et `DATABASE_PASSWORD`. Par exemple :

```text
DATABASE_URL=jdbc:postgresql://localhost:5432/stageflow
DATABASE_USERNAME=stageflow
DATABASE_PASSWORD=<mot-de-passe-local>
```

Les secrets PostgreSQL sont injectés depuis l’environnement et ne doivent pas être ajoutés au dépôt.

## Interprétations et limites

- Le besoin ne donne pas de catalogue de filières : la démonstration utilise **Informatique** et **Marketing**, et ces deux valeurs sont les filières proposées dans le formulaire d’offre.
- « Candidature active » désigne les statuts soumise, en étude et retenue ; les statuts refusée, retirée et acceptée ne comptent plus dans la limite de cinq.
- Le taux de placement est calculé par le nombre de candidatures acceptées divisé par le nombre d’étudiants enregistrés dans la filière, affiché en pourcentage.
- Une candidature acceptée reçoit le statut « acceptée », nécessaire au suivi de l’attribution et au calcul du placement.
- Les données préchargées illustrent une offre publiée par filière, une offre en attente de validation et une candidature existante. Toute donnée de démonstration est fictive.
- Aucun serveur SonarQube n’étant fourni avec le dépôt, le contrôle reproductible dans le projet est la règle JaCoCo de couverture métier à 60 % ; l’analyse Sonar du cours peut être lancée dans l’environnement qui la configure.

## Exigences d’interface

Les formulaires sont rendus côté serveur, étiquetés en français et utilisables au clavier. L’interface s’adapte aux petits écrans et conserve un indicateur de focus visible.
