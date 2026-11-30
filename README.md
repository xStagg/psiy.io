# psiy.io — gestion de recettes et de repas (Android)

Ouvrir le dossier dans Android Studio, laisser Gradle se synchroniser, lancer sur le téléphone.

## Fonctions
- Recettes : import JSON, création et modification dans l'app, fiche détaillée.
- Courses : calculées depuis les recettes choisies, prix et liens Auchan modifiables, « Tout acheté ».
- Frigo : mis à jour par « Acheté » et « Cuisinée », avec les plats prêts.
- Suivi : portions mangées, statistiques jour, semaine et mois.
- Objectifs : série, badges, objectif hebdomadaire, rappel à 18 h.
- Données : historique avec annulation, export et restauration JSON, sauvegarde Google automatique.

## Format du catalogue
Voir `app/src/main/assets/catalogue_exemple.json` : `produits` et `recettes` qui référencent les `produit_id`.
Un ingrédient entre dans les courses si son unité est celle du conditionnement du produit et s'il n'est pas marqué `a_verifier_maison`.

## Limites
- Les prix Auchan sont saisis à la main ; l'app ne remplit pas le panier.
- Le rappel quotidien peut être décalé par l'économie d'énergie d'Android.