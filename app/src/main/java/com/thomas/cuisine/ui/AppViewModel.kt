package com.thomas.cuisine.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.thomas.cuisine.data.AppDatabase
import com.thomas.cuisine.data.FridgeItem
import com.thomas.cuisine.data.Product
import com.thomas.cuisine.data.Recipe
import com.thomas.cuisine.data.Repository
import com.thomas.cuisine.data.Shopping
import com.thomas.cuisine.data.ShoppingLine
import com.thomas.cuisine.data.ShoppingState
import com.thomas.cuisine.data.RecipeIngredient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val db = AppDatabase.get(app)
    private val dao = db.dao()
    private val repo = Repository(db)
    private val prefs = app.getSharedPreferences("prefs", Context.MODE_PRIVATE)

    private fun <T> Flow<T>.state(initial: T): StateFlow<T> =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initial)

    val recipes = dao.recipes().state(emptyList())
    val products = dao.products().state(emptyList())
    val ingredients = dao.allIngredients().state(emptyList())
    val fridge = dao.fridge().state(emptyList())
    val plan = dao.plan().state(emptyList())
    val logs = dao.allLogs().state(emptyList())
    val prepared = dao.prepared().state(emptyList())

    val shopping: StateFlow<ShoppingState> =
        combine(plan, recipes, ingredients, products, fridge) { p, r, i, pr, f ->
            Shopping.build(p, r, i, pr, f)
        }.state(ShoppingState())

    val message = MutableStateFlow<String?>(null)
    fun clearMessage() { message.value = null }

    val weeklyGoal = MutableStateFlow(prefs.getInt("weekly_goal", 4))
    fun setWeeklyGoal(value: Int) {
        val v = value.coerceIn(1, 21)
        prefs.edit().putInt("weekly_goal", v).apply()
        weeklyGoal.value = v
    }

    private fun io(block: suspend () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) { block() }
    }

    fun importText(text: String) = io {
        message.value = runCatching { repo.importCatalogue(text) }
            .getOrElse { "Import impossible : ${it.message}" }
    }

    fun importAsset() = io {
        val text = getApplication<Application>().assets.open("catalogue_exemple.json")
            .bufferedReader().use { it.readText() }
        message.value = runCatching { repo.importCatalogue(text) }
            .getOrElse { "Import impossible : ${it.message}" }
    }

    fun importUri(uri: Uri) = io {
        val text = getApplication<Application>().contentResolver.openInputStream(uri)
            ?.bufferedReader()?.use { it.readText() }
        if (text == null) {
            message.value = "Fichier illisible"
        } else {
            message.value = runCatching { repo.importCatalogue(text) }
                .getOrElse { "Import impossible : ${it.message}" }
        }
    }

    fun togglePlan(r: Recipe) = io { repo.togglePlan(r) }
    fun setPlanPortions(id: String, n: Int) = io { repo.setPlanPortions(id, n) }
    fun removeFromPlan(id: String) = io { repo.removeFromPlan(id) }
    fun buy(line: ShoppingLine) = io { repo.buy(line) }
    fun cook(id: String) = io { repo.cook(id); message.value = "Plat cuisiné : portions disponibles" }
    fun eat(id: String) = io {
        message.value = if (repo.eat(id)) "Portion ajoutée au suivi"
        else "Aucune portion prête : cuisine d'abord la recette"
    }
    fun adjustFridge(item: FridgeItem, delta: Double) = io { repo.adjustFridge(item.produitId, item.unite, delta) }
    fun removeFridge(item: FridgeItem) = io { repo.adjustFridge(item.produitId, item.unite, -item.quantite) }
    fun addToFridge(p: Product) = io { repo.adjustFridge(p.id, p.condUnite, p.condQuantite) }

    fun saveProduct(p: Product, prix: Double?, url: String?, statut: String) = io {
        val date = if (statut == "OK") LocalDate.now().toString() else p.verifieLe
        dao.updateProductInfo(p.id, prix, url, statut, date)
    }

    val recentLogs = dao.recentLogs().state(emptyList())

    fun buyAll() = io { repo.buyAll(shopping.value.lines); message.value = "Courses ajoutées au frigo" }
    fun discardPrepared(id: String) = io { repo.discardPrepared(id) }
    fun undoLog(id: Long) = io { repo.undoLog(id); message.value = "Entrée annulée" }
    fun saveRecipe(r: Recipe, ings: List<RecipeIngredient>) = io { repo.saveRecipe(r, ings) }
    fun deleteRecipe(id: String) = io { repo.deleteRecipe(id) }

    fun exportTo(uri: Uri) = io {
        message.value = runCatching {
            val text = repo.exportAll(weeklyGoal.value)
            getApplication<Application>().contentResolver.openOutputStream(uri)
                ?.bufferedWriter()?.use { it.write(text) }
            "Sauvegarde exportée"
        }.getOrElse { "Export impossible : ${it.message}" }
    }

    fun restoreFrom(uri: Uri) = io {
        message.value = runCatching {
            val text = getApplication<Application>().contentResolver.openInputStream(uri)
                ?.bufferedReader()?.use { it.readText() } ?: error("Fichier illisible")
            setWeeklyGoal(repo.restoreAll(text))
            "Sauvegarde restaurée"
        }.getOrElse { "Restauration impossible : ${it.message}" }
    }
}
