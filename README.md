# Cuisine — app Android (v0.1)

Ouvrir le dossier `Cuisine` dans Android Studio (File > Open), laisser la synchronisation Gradle se faire, puis lancer sur le Pixel 9.

## Fonctions
- Recettes importées depuis un fichier JSON (bouton **Importer**) ou l'exemple fourni (bouton **Exemple**).
- Fiche recette : ingrédients avec noms français/polonais, liens Auchan, étapes, nutrition, boutons **Cuisinée** et **Portion mangée**.
- Frigo mis à jour par **Cuisinée** (déduction) et **Acheté** (ajout).
- Courses : recettes choisies, quantités en conditionnements, liens Auchan, section « à vérifier à la maison ».
- Stats : jour / semaine / mois, graphique en barres, répartition des macros.
- Objectifs : série, objectif hebdomadaire, badges, récap ; rappel quotidien à 18 h (récap le dimanche, alerte courses si peu de plats réalisables).

## Format du catalogue
Voir `app/src/main/assets/catalogue_exemple.json` : `produits` (id, noms, rayon, conditionnement, url) et `recettes` qui référencent les `produit_id`.
Un ingrédient n'est compté dans les courses que si son unité est identique à l'unité du conditionnement du produit et s'il n'est pas marqué `a_verifier_maison`.

## Limites connues
- Prix et disponibilités Auchan non vérifiés pour ton adresse ; les liens ne remplissent pas le panier.
- Les versions de Gradle/AGP/bibliothèques sont à mettre à jour si Android Studio le propose.
- Pas de sauvegarde automatique : l'export vers Drive reste à ajouter.
