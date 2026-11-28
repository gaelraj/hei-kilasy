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
