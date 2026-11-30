package com.thomas.cuisine.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "products")
data class Product(
    @PrimaryKey val id: String,
    val nomFr: String,
    val nomPl: String,
    val rayon: String,
    val condQuantite: Double,
    val condUnite: String,
    val url: String?,
    val prixPln: Double?,
    val verifieLe: String?,
    val statutLien: String = "A_VERIFIER"   // A_VERIFIER, OK ou INTROUVABLE
)
@Serializable
@Entity(tableName = "recipes")
data class Recipe(
    @PrimaryKey val id: String,
    val nom: String,
    val portions: Int,
    val tempsTotalMin: Int,
    val tags: String,
    val etapes: String,
    val kcal: Int,
    val proteines: Int,
    val glucides: Int,
    val lipides: Int,
    val conservation: String
)

@Serializable
@Entity(tableName = "recipe_ingredients", indices = [Index("recipeId")])
data class RecipeIngredient(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val recipeId: String,
    val produitId: String?,
    val nomLibre: String?,
    val quantite: Double,
    val unite: String,
    val aVerifierMaison: Boolean
)

@Serializable
@Entity(tableName = "fridge")
data class FridgeItem(
    @PrimaryKey val produitId: String,
    val quantite: Double,
    val unite: String
)

@Serializable
@Entity(tableName = "plan")
data class PlanEntry(
    @PrimaryKey val recipeId: String,
    val portions: Int
)

/** type = "COOKED" (plat cuisiné, sans nutrition) ou "EATEN" (portion mangée, avec nutrition). */
@Serializable
@Entity(tableName = "logs")
data class LogEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,
    val recipeId: String,
    val recipeNom: String,
    val epochDay: Long,
    val kcal: Int,
    val proteines: Int,
    val glucides: Int,
    val lipides: Int,
    val portions: Int = 0
)

@Serializable
@Entity(tableName = "prepared")
data class PreparedMeal(
    @PrimaryKey val recipeId: String,
    val portions: Int
)
