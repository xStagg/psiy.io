package com.thomas.cuisine.data

import kotlinx.serialization.Serializable

@Serializable
data class Backup(
    val version: Int = 1,
    val weeklyGoal: Int = 4,
    val products: List<Product> = emptyList(),
    val recipes: List<Recipe> = emptyList(),
    val ingredients: List<RecipeIngredient> = emptyList(),
    val fridge: List<FridgeItem> = emptyList(),
    val plan: List<PlanEntry> = emptyList(),
    val prepared: List<PreparedMeal> = emptyList(),
    val logs: List<LogEntry> = emptyList()
)