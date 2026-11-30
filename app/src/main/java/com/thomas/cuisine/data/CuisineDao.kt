package com.thomas.cuisine.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CuisineDao {
    @Query("SELECT * FROM recipes ORDER BY nom")
    fun recipes(): Flow<List<Recipe>>

    @Query("SELECT * FROM recipes")
    suspend fun recipesOnce(): List<Recipe>

    @Query("SELECT * FROM recipes WHERE id = :id")
    suspend fun recipe(id: String): Recipe?

    @Query("SELECT * FROM recipe_ingredients")
    fun allIngredients(): Flow<List<RecipeIngredient>>

    @Query("SELECT * FROM recipe_ingredients")
    suspend fun allIngredientsOnce(): List<RecipeIngredient>

    @Query("SELECT * FROM recipe_ingredients WHERE recipeId = :id")
    suspend fun ingredientsOf(id: String): List<RecipeIngredient>

    @Query("SELECT * FROM products ORDER BY nomFr")
    fun products(): Flow<List<Product>>

    @Query("SELECT * FROM products")
    suspend fun productsOnce(): List<Product>

    @Query("SELECT * FROM fridge")
    fun fridge(): Flow<List<FridgeItem>>

    @Query("SELECT * FROM fridge")
    suspend fun fridgeOnce(): List<FridgeItem>

    @Query("SELECT * FROM plan")
    fun plan(): Flow<List<PlanEntry>>

    @Query("SELECT * FROM plan")
    suspend fun planOnce(): List<PlanEntry>

    @Query("SELECT * FROM logs")
    fun allLogs(): Flow<List<LogEntry>>

    @Query("SELECT * FROM logs")
    suspend fun logsOnce(): List<LogEntry>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProducts(items: List<Product>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecipe(item: Recipe)

    @Insert
    suspend fun insertIngredients(items: List<RecipeIngredient>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFridge(item: FridgeItem)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlan(item: PlanEntry)

    @Insert
    suspend fun insertLog(item: LogEntry)

    @Query("DELETE FROM recipe_ingredients WHERE recipeId = :id")
    suspend fun deleteIngredientsOf(id: String)

    @Query("DELETE FROM plan WHERE recipeId = :id")
    suspend fun removePlan(id: String)

    @Query("DELETE FROM fridge WHERE produitId = :id")
    suspend fun deleteFridge(id: String)

    @Query("UPDATE products SET prixPln = :prix, url = :url, statutLien = :statut, verifieLe = :date WHERE id = :id")
    suspend fun updateProductInfo(id: String, prix: Double?, url: String?, statut: String, date: String?)
}
