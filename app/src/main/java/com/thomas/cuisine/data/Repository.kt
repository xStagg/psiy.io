package com.thomas.cuisine.data

import androidx.room.withTransaction
import kotlinx.serialization.json.Json
import java.time.LocalDate

class Repository(private val db: AppDatabase) {
    private val dao = db.dao()
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun importCatalogue(text: String): String {
        val cat = json.decodeFromString<Catalogue>(text)
        var warnings = 0
        db.withTransaction {
            val existing = dao.productsOnce().associateBy { it.id }
            dao.upsertProducts(cat.produits.map {
                val fresh = Product(
                    it.id, it.nomFr, it.nomPl, it.rayon,
                    it.conditionnement.quantite, it.conditionnement.unite,
                    it.url, it.prixPln, it.verifieLe
                )
                val old = existing[it.id]
                if (old != null && old.statutLien == "OK")
                    fresh.copy(url = old.url, prixPln = old.prixPln, verifieLe = old.verifieLe, statutLien = "OK")
                else fresh
            })
            val known = dao.productsOnce().map { it.id }.toSet()
            for (r in cat.recettes) {
                dao.upsertRecipe(
                    Recipe(
                        id = r.id,
                        nom = r.nom,
                        portions = r.portions.coerceAtLeast(1),
                        tempsTotalMin = r.tempsTotalMin,
                        tags = r.tags.joinToString(","),
                        etapes = r.etapes.joinToString("\n"),
                        kcal = r.nutrition.kcal,
                        proteines = r.nutrition.proteines,
                        glucides = r.nutrition.glucides,
                        lipides = r.nutrition.lipides,
                        conservation = r.conservation
                    )
                )
                dao.deleteIngredientsOf(r.id)
                dao.insertIngredients(r.ingredients.map { i ->
                    val ok = i.produitId == null || i.produitId in known
                    if (!ok) warnings++
                    RecipeIngredient(
                        recipeId = r.id,
                        produitId = if (ok) i.produitId else null,
                        nomLibre = if (ok) i.nomLibre else (i.nomLibre ?: i.produitId),
                        quantite = i.quantite,
                        unite = i.unite,
                        aVerifierMaison = i.aVerifierMaison || !ok
                    )
                })
            }
        }
        val extra = if (warnings > 0) " ($warnings ingrédient(s) sans produit connu)" else ""
        return "Import : ${cat.produits.size} produits, ${cat.recettes.size} recettes$extra"
    }

    suspend fun togglePlan(recipe: Recipe) {
        val inPlan = dao.planOnce().any { it.recipeId == recipe.id }
        if (inPlan) dao.removePlan(recipe.id) else dao.upsertPlan(PlanEntry(recipe.id, recipe.portions))
    }

    suspend fun setPlanPortions(recipeId: String, portions: Int) {
        if (portions < 1) dao.removePlan(recipeId) else dao.upsertPlan(PlanEntry(recipeId, portions))
    }

    suspend fun removeFromPlan(recipeId: String) = dao.removePlan(recipeId)

    suspend fun adjustFridge(productId: String, unit: String, delta: Double) {
        val current = dao.fridgeOnce().firstOrNull { it.produitId == productId }
        val q = (current?.quantite ?: 0.0) + delta
        if (q > 1e-6) dao.upsertFridge(FridgeItem(productId, q, current?.unite ?: unit))
        else dao.deleteFridge(productId)
    }

    suspend fun buy(line: ShoppingLine) {
        adjustFridge(line.product.id, line.product.condUnite, line.unites * line.product.condQuantite)
    }

    suspend fun cook(recipeId: String) = db.withTransaction {
        val r = dao.recipe(recipeId) ?: return@withTransaction
        val prods = dao.productsOnce().associateBy { it.id }
        val fridge = dao.fridgeOnce().associateBy { it.produitId }
        for (i in dao.ingredientsOf(recipeId)) {
            val pid = i.produitId ?: continue
            if (i.aVerifierMaison) continue
            val p = prods[pid] ?: continue
            val f = fridge[pid] ?: continue
            if (!Units.same(i.unite, p.condUnite) || !Units.same(f.unite, p.condUnite)) continue
            val left = f.quantite - i.quantite
            if (left > 1e-6) dao.upsertFridge(f.copy(quantite = left)) else dao.deleteFridge(pid)
        }
        val day = LocalDate.now().toEpochDay()
        dao.insertLog(LogEntry(type = "COOKED", recipeId = r.id, recipeNom = r.nom, epochDay = day, kcal = 0, proteines = 0, glucides = 0, lipides = 0))
        dao.insertLog(LogEntry(type = "EATEN", recipeId = r.id, recipeNom = r.nom, epochDay = day, kcal = r.kcal, proteines = r.proteines, glucides = r.glucides, lipides = r.lipides))
        dao.removePlan(recipeId)
    }

    suspend fun eat(recipeId: String) {
        val r = dao.recipe(recipeId) ?: return
        dao.insertLog(LogEntry(type = "EATEN", recipeId = r.id, recipeNom = r.nom, epochDay = LocalDate.now().toEpochDay(), kcal = r.kcal, proteines = r.proteines, glucides = r.glucides, lipides = r.lipides))
    }
}
