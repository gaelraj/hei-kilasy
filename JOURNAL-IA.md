# Journal IA — Kilasy — C1

Outil utilisé : Codex dans IntelliJ IDEA

## Changement : pénalité de retard dans la correction

### Échange 1 — 14:42 (heure de Madagascar)

Demande :
« on commence un par un pour chaque endpoint et fichier modifié, comme ca on suit chaque modification, on commence »

Proposition :
Commencer par `SubmissionController.grade()` dans un seul fichier. Calculer la note pénalisée à partir des points, du barème et des dates, puis utiliser le résultat pour la réponse HTTP et l’email. Traiter `get()`, le relevé et le CSV lors d’étapes séparées.

Décision :
Acceptée pour commencer par cette étape, sur la base de la demande de procéder un endpoint et fichier à la fois.

Pourquoi :
La méthode `grade()` produit la note renvoyée dans la réponse et celle annoncée par email.

Vérification :
`git diff --check` a réussi. `mvn -q -DskipTests compile` n’a pas abouti : Maven n’a pas pu ouvrir le verrou du dépôt local `~/.m2` pour `spring-boot-starter-parent:4.1.1`. Aucun test fonctionnel n’a été exécuté.

### Échange 2 — 14:54 (heure de Madagascar)

Demande :
« on continue avec SubmissionController.get() »

Proposition :
Appliquer dans `get()` le même calcul de pénalité par jours calendaires et le même arrondi que dans `grade()`, sans modifier les autres endpoints.

Décision :
Acceptée par la demande de poursuivre avec cet endpoint.

Pourquoi :
`get()` recalcule la note affichée dans le détail d’une soumission ; elle doit intégrer la pénalité pour rester cohérente avec la note retournée lors de la correction.

Vérification :
`git diff --check` a réussi après la modification. Aucun test fonctionnel n’a été exécuté.

### Échange 3 — 15:01 (heure de Madagascar)

Demande :
« c'est validé, maintenant passons à la methode build de gradereport.java »

Proposition :
Appliquer la pénalité dans `GradeReport.build()` avant l’arrondi final au dixième. Calculer la moyenne à partir des notes corrigées après pénalité.

Décision :
Acceptée explicitement (« c'est validé ») pour cette étape.

Pourquoi :
Le relevé et sa moyenne doivent présenter les mêmes notes pénalisées que la correction et le détail des soumissions.

Vérification :
`git diff --check` a réussi après la modification. Aucun test fonctionnel n’a été exécuté.

### Échange 4 — 15:05 (heure de Madagascar)

Demande :
« c'est validé, passons maintenant à la methode export de csvexport.java »

Proposition :
Appliquer dans `CsvExport.export()` la pénalité calculée à partir des jours calendaires de retard, avec un plafond de cinq jours, puis arrondir la note finale au dixième avant son formatage dans le CSV.

Décision :
Acceptée explicitement (« c'est validé ») pour cette étape.

Pourquoi :
L’export CSV doit afficher la même note pénalisée que la correction, le détail de soumission et le relevé.

Vérification :
`git diff --check` a réussi après la modification. Aucun test fonctionnel n’a été exécuté.

### Échange 5 — 15:16 (heure de Madagascar)

Demande :
« on passe maintenant au test manuels avec curl pour vérifier notre modification. Présente moi les résultats attendus et les réellements obtenus »

Proposition :
Vérifier les soumissions à l’heure, avec un, trois et plus de cinq jours de retard, puis comparer correction, détail, relevé, CSV et email.

Décision :
Acceptée par la demande d’exécuter les tests manuels.

Pourquoi :
Les appels permettent de confronter les notes calculées dans les différents endpoints à la même règle métier.

Vérification :
L’ancien serveur sur le port 8080 renvoyait encore les notes non pénalisées (16,0 pour les soumissions 2 à 4) et n’a pas été utilisé pour conclure. J’ai démarré l’application compilée depuis les sources modifiées sur le port 8081.

Résultats attendus puis réellement obtenus :
- `GET /submissions/1` : 16,0 à l’heure ; obtenu 16,0 et `late=false`.
- `GET /submissions/2` : 16 × 0,90 = 14,4 après un jour ; obtenu 14,4.
- `GET /submissions/3` : 16 × 0,70 = 11,2 après trois jours ; obtenu 11,2.
- `GET /submissions/4` : plafond de 50 %, donc 16 × 0,50 = 8,0 après plus de cinq jours ; obtenu 8,0.
- `GET /submissions/10` : 30/40 converti en 15/20, puis pénalité de 20 % pour deux jours = 12,0 ; obtenu 12,0.
- `GET /students/2/transcript` et la ligne de Bob dans le CSV : 14,4 ; obtenu 14,4 dans les deux.
- La soumission 11 d’Emma est datée le jour de l’échéance : aucune pénalité ; le CSV indique `en_retard=non` et `13,8` (arrondi au dixième).
- `PUT /submissions/5/grade` avec 15 points : réponse attendue à 15,0, car la soumission est à l’heure ; obtenu 15,0. `GET /submissions/5`, le relevé de Felix et le CSV indiquent aussi 15,0. Mailpit contient le message destiné à Felix avec 15.0/20.
- Aucun cas avec des points bruts nuls n’a été soumis ; le plancher à zéro n’a donc pas été vérifié par curl.

## Bilan

- Fichiers modifiés : `src/main/java/hei/school/SubmissionController.java`, `src/main/java/hei/school/GradeReport.java`, `src/main/java/hei/school/CsvExport.java`, `JOURNAL-IA.md`.
- Changements effectués : `grade()`, `get()`, `GradeReport.build()` et `CsvExport.export()` calculent le retard en jours calendaires, plafonnent les jours pénalisés à cinq, appliquent 10 % par jour et bornent la note à zéro. La réponse de correction, l’email, le détail, le relevé et le CSV affichent la note pénalisée au dixième. La moyenne du relevé inclut les notes pénalisées.
- Vérifications réalisées : `git diff --check` réussi ; `mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=8081` a compilé les sources et démarré l’application ; appels curl ci-dessus vérifiés, email constaté dans Mailpit.
- Difficultés rencontrées : le premier lancement Maven sous sandbox était bloqué par l’accès au verrou dans `~/.m2` ; le serveur déjà actif sur 8080 servait une ancienne version, donc la version modifiée a été lancée sur 8081.
- Limites restantes : le cas de points bruts nuls n’a pas été testé par curl.

# Journal IA — Kilasy — C2

Outil utilisé : Codex dans IntelliJ IDEA

## Changement : SMS simulé à la publication d’une note

### Échange 1 — 14:10 (heure de Madagascar, début de l’implémentation)

Demande :
Ajouter un SMS simulé sans interrompre la publication de la note en cas d’échec SMS et permettre le remplacement du fournisseur sans modifier la notation.

Proposition :
Ajouter `SmsSender` et `LogSmsSender` dans `SubmissionController.java`. Appeler `SmsSender` après l’email avec la note finale et intercepter uniquement les exceptions de cet appel.

Décision :
Proposition acceptée explicitement (« j'accepte la proposition »). L’utilisateur a confirmé que C1 était déjà poussé.

Pourquoi :
La dépendance à l’interface permet de remplacer le simulateur. La note est déjà enregistrée quand le SMS est tenté. Le contrôleur traite un échec SMS séparément de la publication.

Vérification :
`mvn spring-boot:run` a démarré l’application sur le port 18082 avec un schéma PostgreSQL temporaire. Les appels suivants ont été effectués avec `curl`.

- `PUT /submissions/2/grade` avec 16 points : note attendue de 14,4/20 après un jour de retard. La réponse et l’email visible dans Mailpit indiquent 14,4/20. Le log `[SMS]` affiche la même note et le numéro de Bob.
- Après avoir retiré le numéro de Bob dans le schéma temporaire, `PUT /submissions/2/grade` avec 18 points : note attendue de 16,2/20 malgré l’exception SMS. Le log montre `IllegalArgumentException: Numéro de téléphone manquant`. La réponse du `PUT`, l’email dans Mailpit et `GET /submissions/2` indiquent 16,2/20. Le schéma temporaire a été supprimé après les essais.

## Bilan C2

- Fichiers modifiés : `SubmissionController.java`, `JOURNAL-IA.md`.
- Changements effectués : ajout du SMS simulé et traitement séparé de son échec.
- Vérifications réalisées : démarrage de l’application et essais manuels du cas normal et du cas d’échec.
- Difficultés rencontrées : aucune pendant ces essais.
- Limites restantes : l’envoi est simulé dans les logs.

# Journal IA — Kilasy — C3

Outil utilisé : Codex dans IntelliJ IDEA

## Changement : schéma et création des exercices minutés

### Échange 1 — 16:04 (heure de Madagascar, début de l’implémentation)

Demande :
« on commence », après présentation du plan C3 qui débute par le schéma et la création des exercices.

Proposition :
Ajouter la durée facultative à `exercise`, autoriser une échéance absente quand une durée est définie et créer la table `exercise_start`. Adapter `Exercise` et les méthodes `create()`, `list()` et `get()` d’`ExerciseController`.

Décision :
L’utilisateur a demandé de commencer la première étape. Il a confirmé précédemment que C2 était poussé.

Pourquoi :
L’enseignant peut définir une échéance, une durée ou les deux. La table `exercise_start` pourra enregistrer le départ avant la soumission, avec une seule ligne par étudiant et par exercice.

Vérification :
`mvn spring-boot:run` a démarré l’application sur le port 18083 avec un schéma PostgreSQL temporaire. Les appels `curl` suivants ont été vérifiés.

- `POST /exercises` a renvoyé `201` pour les trois configurations : échéance seule, durée seule de 30 minutes et échéance avec durée de 15 minutes.
- `POST /exercises` a renvoyé `400` sans échéance ni durée, avec une durée de zéro, négative, fractionnaire ou textuelle, et avec une échéance au mauvais format.
- `GET /exercises` a listé les trois exercices créés. `GET /exercises/7` a renvoyé une échéance nulle et une durée de 30 minutes. `GET /exercises/1` a conservé la forme existante pour un exercice sans durée.
- Une requête PostgreSQL avec `to_regclass` a confirmé la création de `exercise_start`. Le schéma temporaire a été supprimé après les essais.

### Échange 2 — 16:18 (heure de Madagascar, début de l’étape)

Demande :
« on continue au deuxième étape. »

Proposition :
Ajouter `POST /exercises/{id}/start` dans `ExerciseController.java`. Enregistrer le premier départ et renvoyer `startedAt` et `endsAt`. Les appels suivants relisent le départ existant.

Décision :
L’utilisateur a demandé de poursuivre avec l’étape de démarrage du chrono.

Pourquoi :
Chaque étudiant a son propre départ. La clé de `exercise_start` et `ON CONFLICT DO NOTHING` empêchent de réinitialiser le chrono en répétant l’appel.

Vérification :
Sur un schéma PostgreSQL temporaire, `POST /exercises/6/start` a renvoyé `200` pour deux étudiants. Un deuxième appel pour le premier étudiant a renvoyé les mêmes horodatages. Pour un exercice de deux minutes, `endsAt` était bien égal à `startedAt` plus deux minutes. PostgreSQL contenait exactement deux départs. Les appels ont aussi renvoyé `422` pour un exercice sans durée, `404` pour un exercice ou un étudiant inconnu, et `400` pour un identifiant étudiant absent ou fractionnaire. Le schéma temporaire a été supprimé.

### Échange 3 — 16:31 (heure de Madagascar, début de l’étape)

Demande :
« on passe à l' étape 3 »

Proposition :
Dans `SubmissionController.submit()`, utiliser le départ propre à l’étudiant pour comparer l’heure de soumission à la fin du chrono avant d’insérer la soumission. Calculer le retard C1 séparément, seulement si une échéance existe.

Décision :
L’utilisateur a demandé de poursuivre avec le contrôle du chrono à la soumission.

Pourquoi :
Le chrono détermine si la soumission peut être enregistrée. L’échéance indique si la soumission acceptée est en retard au sens de C1.

Vérification :
Sur un schéma PostgreSQL temporaire, les appels `curl` à `POST /exercises/{id}/submissions` ont renvoyé `201` dans le temps et `422` avec un message distinct pour chacun des deux refus : départ absent ou temps imparti dépassé. Pour simuler le dépassement, le départ a été reculé de 31 minutes sur un exercice de 30 minutes. Une requête PostgreSQL a confirmé qu’aucune des soumissions refusées n’avait été enregistrée. Deux exercices sans durée ont renvoyé `201` sans appel à `/start`, avec `late=false` avant l’échéance et `late=true` après. Un exercice avec durée et échéance a aussi renvoyé `201` et `late=true` lorsque le chrono était respecté mais l’échéance passée. Le schéma temporaire a été supprimé.

### Échange 4 — 16:43 (heure de Madagascar, début de l’étape)

Demande :
« l'étape trois est validé on passe à l'étape 4 »

Proposition :
Gérer les exercices sans échéance dans le détail, la notation, le relevé et le CSV. Dans le relevé, calculer `timeUsedSeconds` à partir du départ et de l’heure de soumission.

Décision :
L’utilisateur a validé l’étape 3 et demandé de poursuivre avec l’étape 4.

Pourquoi :
Une durée seule n’entraîne aucune pénalité C1. Lorsqu’une échéance existe, la pénalité reste applicable même si le chrono est respecté. Le temps utilisé est une information du relevé.

Vérification :
Sur un schéma PostgreSQL temporaire, deux soumissions minutées ont été envoyées et notées avec `curl`. La correction, le détail, le relevé, le CSV et les logs SMS ont indiqué `16,0/20` pour l’exercice sans échéance et `14,4/20` pour l’exercice avec un jour de retard et un chrono respecté. Le CSV a laissé la cellule d’échéance vide pour l’exercice sans échéance. Pour vérifier le calcul du temps, le départ a été ajusté dans le schéma de test à 12 min 30 s avant la soumission. Le relevé a affiché `750` secondes dans les deux cas et `null` pour un étudiant ayant démarré sans soumettre. Un exercice sans durée n’a pas affiché le champ. Le schéma temporaire a été supprimé.

## Bilan C3

- Fichiers modifiés : `schema.sql`, `Exercise.java`, `ExerciseController.java`, `SubmissionController.java`, `GradeReport.java`, `CsvExport.java`, `JOURNAL-IA.md`.
- Changements effectués : durée facultative, démarrage du chrono par étudiant, contrôle à la soumission, adaptation de la notation et des affichages à une échéance facultative, et ajout du temps utilisé au relevé.
- Vérifications réalisées : essais HTTP et PostgreSQL sur la création, le démarrage, les refus de soumission, la notation, le relevé et l’export CSV.
- Difficultés rencontrées : aucune pendant les essais.
- Limites restantes : la base de développement existante n’a pas été recréée. Les essais ont utilisé des schémas temporaires. Le commit et le push restent à faire.
