package com.thomas.cuisine.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Catalogue(
    val version: Int = 1,
    val produits: List<ProduitJson> = emptyList(),
    val recettes: List<RecetteJson> = emptyList()
)

@Serializable
data class ConditionnementJson(val quantite: Double, val unite: String)

@Serializable
data class ProduitJson(
    val id: String,
    @SerialName("nom_fr") val nomFr: String,
    @SerialName("nom_pl") val nomPl: String = "",
    val rayon: String = "Autre",
    val conditionnement: ConditionnementJson,
    val url: String? = null,
    @SerialName("prix_pln") val prixPln: Double? = null,
    @SerialName("verifie_le") val verifieLe: String? = null
)

@Serializable
data class IngredientJson(
    @SerialName("produit_id") val produitId: String? = null,
    @SerialName("nom_libre") val nomLibre: String? = null,
    val quantite: Double,
    val unite: String,
    @SerialName("a_verifier_maison") val aVerifierMaison: Boolean = false
)

@Serializable
data class NutritionJson(
    val kcal: Int = 0,
    @SerialName("proteines_g") val proteines: Int = 0,
    @SerialName("glucides_g") val glucides: Int = 0,
    @SerialName("lipides_g") val lipides: Int = 0
)

@Serializable
data class RecetteJson(
    val id: String,
    val nom: String,
    val portions: Int,
    @SerialName("temps_total_min") val tempsTotalMin: Int = 0,
    val tags: List<String> = emptyList(),
    val ingredients: List<IngredientJson>,
    val etapes: List<String>,
    @SerialName("nutrition_par_portion") val nutrition: NutritionJson = NutritionJson(),
    val conservation: String = ""
)
