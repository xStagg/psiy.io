package com.thomas.cuisine.data

import kotlin.math.ceil

object Units {
    fun same(a: String, b: String) = a.trim().lowercase() == b.trim().lowercase()
}

data class ShoppingLine(
    val product: Product,
    val besoin: Double,
    val enFrigo: Double,
    val unites: Int
)

data class CheckLine(val nom: String, val quantite: Double, val unite: String)

data class ShoppingState(
    val lines: List<ShoppingLine> = emptyList(),
    val aVerifier: List<CheckLine> = emptyList()
)

object Shopping {
    fun build(
        plan: List<PlanEntry>,
        recipes: List<Recipe>,
        ingredients: List<RecipeIngredient>,
        products: List<Product>,
        fridge: List<FridgeItem>
    ): ShoppingState {
        val recipeById = recipes.associateBy { it.id }
        val productById = products.associateBy { it.id }
        val fridgeById = fridge.associateBy { it.produitId }
        val need = mutableMapOf<String, Double>()
        val verify = mutableMapOf<Pair<String, String>, Double>()

        for (entry in plan) {
            val recipe = recipeById[entry.recipeId] ?: continue
            val factor = entry.portions.toDouble() / recipe.portions
            for (ing in ingredients.filter { it.recipeId == recipe.id }) {
                val product = ing.produitId?.let { productById[it] }
                if (product != null && !ing.aVerifierMaison && Units.same(ing.unite, product.condUnite)) {
                    need[product.id] = (need[product.id] ?: 0.0) + ing.quantite * factor
                } else {
                    val nom = product?.nomFr ?: ing.nomLibre ?: continue
                    val key = nom to ing.unite
                    verify[key] = (verify[key] ?: 0.0) + ing.quantite * factor
                }
            }
        }

        val lines = need.mapNotNull { (id, besoin) ->
            val product = productById[id] ?: return@mapNotNull null
            val have = fridgeById[id]?.takeIf { Units.same(it.unite, product.condUnite) }?.quantite ?: 0.0
            val manque = besoin - have
            if (manque > 1e-6) {
                ShoppingLine(product, besoin, have, ceil(manque / product.condQuantite - 1e-9).toInt())
            } else null
        }.sortedWith(compareBy({ it.product.rayon }, { it.product.nomFr }))

        val checks = verify.map { (k, q) -> CheckLine(k.first, q, k.second) }.sortedBy { it.nom }
        return ShoppingState(lines, checks)
    }
}
