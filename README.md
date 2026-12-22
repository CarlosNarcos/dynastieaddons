# Dynastie Addons

Addon indépendant pour Dynastie. Il ajoute :

- la bordure constructible de la colonie en vue RTS avec un mur de 100 blocs, en dégradé vert en bas et bleu en haut, avec des lignes cyan ;
- un journal interne pour chaque colon, visible dans la fiche du colon ;
- des observations et conversations automatiques qui modifient les relations et l’humeur ;
- des mariages, des enfants et une généalogie automatiques.

## Prérequis

- Minecraft 26.3
- NeoForge 26.3.0.119
- Java 25
- Dynastie installé

Le projet inclut `libs/dynastie-0.24.1-alpha.jar` pour compiler contre les classes de Dynastie.
Ce jar sert uniquement de dépendance de compilation : il n’est pas embarqué dans le jar de
l’addon, et Dynastie doit rester installé séparément en jeu.

## Builder le jar

À la racine du projet, avec Gradle installé :

```bash
gradle build
```

Le jar sera dans `build/libs/dynastieaddons-1.0.0.jar`.

Sur Windows, tu peux aussi ouvrir le dossier du projet avec IntelliJ IDEA, laisser IntelliJ
import le projet Gradle, puis lancer la tâche Gradle `build`.

## Lire le journal complet

Ouvre la fiche d’un colon de ta colonie, puis clique sur **Journal interne** pour afficher
son humeur, ses relations, sa famille et tous ses souvenirs dans le chat.

La fiche affiche aussi un résumé et le dernier souvenir. Tu peux utiliser la commande
alternative :

```text
/dynastieaddons journal <uuid-du-colon>
```

Le colon doit être à proximité et appartenir à ta colonie.
