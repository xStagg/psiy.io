@file:OptIn(ExperimentalMaterial3Api::class)

package com.thomas.cuisine.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.thomas.cuisine.data.Recipe
import com.thomas.cuisine.data.RecipeIngredient

private data class IngredientDraft(
    val produitId: String?,
    val nomLibre: String,
    val quantite: String,
    val unite: String,
    val aVerifier: Boolean
)

@Composable
private fun Field(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    number: Boolean = false,
    single: Boolean = true
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = single,
        modifier = modifier.fillMaxWidth(),
        keyboardOptions = if (number) KeyboardOptions(keyboardType = KeyboardType.Decimal) else KeyboardOptions.Default
    )
}

@Composable
fun RecipeEditScreen(vm: AppViewModel, id: String?, onDone: () -> Unit, onDeleted: () -> Unit) {
    val recipes by vm.recipes.collectAsState()
    val products by vm.products.collectAsState()
    val allIngs by vm.ingredients.collectAsState()
    val existing = id?.let { rid -> recipes.firstOrNull { it.id == rid } }
    val key = existing?.id

    var nom by remember(key) { mutableStateOf(existing?.nom ?: "") }
    var portions by remember(key) { mutableStateOf((existing?.portions ?: 2).toString()) }
    var temps by remember(key) { mutableStateOf((existing?.tempsTotalMin ?: 30).toString()) }
    var tags by remember(key) { mutableStateOf(existing?.tags ?: "") }
    var etapes by remember(key) { mutableStateOf(existing?.etapes ?: "") }
    var kcal by remember(key) { mutableStateOf((existing?.kcal ?: 0).toString()) }
    var prot by remember(key) { mutableStateOf((existing?.proteines ?: 0).toString()) }
    var gluc by remember(key) { mutableStateOf((existing?.glucides ?: 0).toString()) }
    var lip by remember(key) { mutableStateOf((existing?.lipides ?: 0).toString()) }
    var conservation by remember(key) { mutableStateOf(existing?.conservation ?: "") }
    val ings = remember(key) {
        mutableStateListOf<IngredientDraft>().apply {
            if (existing != null) {
                addAll(allIngs.filter { it.recipeId == existing.id }.map {
                    IngredientDraft(it.produitId, it.nomLibre ?: "", fmt(it.quantite), it.unite, it.aVerifierMaison)
                })
            }
        }
    }
    var picking by remember { mutableStateOf<Int?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TextButton(onClick = onDone) { Text("← Retour") }
        Text(
            if (existing == null) "Nouvelle recette" else "Modifier la recette",
            style = MaterialTheme.typography.headlineSmall
        )
        Field(nom, { nom = it }, "Nom")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Field(portions, { portions = it }, "Portions", Modifier.weight(1f), number = true)
            Field(temps, { temps = it }, "Temps (min)", Modifier.weight(1f), number = true)
        }
        Field(tags, { tags = it }, "Tags (séparés par des virgules)")

        Text("Ingrédients", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
        ings.forEachIndexed { i, d ->
            val p = d.produitId?.let { pid -> products.firstOrNull { it.id == pid } }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            p?.nomFr ?: d.produitId ?: "Ingrédient libre",
                            Modifier.weight(1f).clickable { picking = i },
                            style = MaterialTheme.typography.titleSmall
                        )
                        TextButton(onClick = { ings.removeAt(i) }) { Text("✕") }
                    }
                    if (d.produitId == null) Field(d.nomLibre, { ings[i] = d.copy(nomLibre = it) }, "Nom")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Field(d.quantite, { ings[i] = d.copy(quantite = it) }, "Quantité", Modifier.weight(1f), number = true)
                        Field(d.unite, { ings[i] = d.copy(unite = it) }, "Unité", Modifier.weight(1f))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = d.aVerifier, onCheckedChange = { ings[i] = d.copy(aVerifier = it) })
                        Text("À vérifier à la maison")
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { picking = -1 }) { Text("+ Produit") }
            OutlinedButton(onClick = { ings.add(IngredientDraft(null, "", "", "g", true)) }) { Text("+ Libre") }
        }

        Field(etapes, { etapes = it }, "Préparation (une étape par ligne)", single = false)
        Text("Nutrition par portion", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Field(kcal, { kcal = it }, "kcal", Modifier.weight(1f), number = true)
            Field(prot, { prot = it }, "Protéines (g)", Modifier.weight(1f), number = true)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Field(gluc, { gluc = it }, "Glucides (g)", Modifier.weight(1f), number = true)
            Field(lip, { lip = it }, "Lipides (g)", Modifier.weight(1f), number = true)
        }
        Field(conservation, { conservation = it }, "Conservation", single = false)

        Button(
            enabled = nom.isNotBlank() && (portions.toIntOrNull() ?: 0) >= 1,
            onClick = {
                val rid = existing?.id ?: (
                        "perso_" + nom.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_') +
                                "_" + System.currentTimeMillis()
                        )
                val recipe = Recipe(
                    id = rid,
                    nom = nom.trim(),
                    portions = (portions.toIntOrNull() ?: 1).coerceAtLeast(1),
                    tempsTotalMin = temps.toIntOrNull() ?: 0,
                    tags = tags.split(",").map { it.trim() }.filter { it.isNotEmpty() }.joinToString(","),
                    etapes = etapes.lines().map { it.trim() }.filter { it.isNotEmpty() }.joinToString("\n"),
                    kcal = kcal.toIntOrNull() ?: 0,
                    proteines = prot.toIntOrNull() ?: 0,
                    glucides = gluc.toIntOrNull() ?: 0,
                    lipides = lip.toIntOrNull() ?: 0,
                    conservation = conservation.trim()
                )
                val list = ings.mapNotNull { d ->
                    val q = d.quantite.replace(',', '.').toDoubleOrNull() ?: return@mapNotNull null
                    if (d.produitId == null && d.nomLibre.isBlank()) return@mapNotNull null
                    RecipeIngredient(
                        recipeId = rid,
                        produitId = d.produitId,
                        nomLibre = if (d.produitId == null) d.nomLibre.trim() else null,
                        quantite = q,
                        unite = d.unite.trim().ifBlank { "g" },
                        aVerifierMaison = d.aVerifier || d.produitId == null
                    )
                }
                vm.saveRecipe(recipe, list)
                onDone()
            },
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
        ) { Text("Enregistrer") }

        if (existing != null) {
            TextButton(onClick = { confirmDelete = true }) { Text("Supprimer la recette") }
        }
    }

    picking?.let { index ->
        AlertDialog(
            onDismissRequest = { picking = null },
            confirmButton = { TextButton(onClick = { picking = null }) { Text("Fermer") } },
            title = { Text("Choisir un produit") },
            text = {
                LazyColumn(contentPadding = PaddingValues(vertical = 4.dp)) {
                    items(products, key = { it.id }) { p ->
                        Text(
                            "${p.nomFr} (${fmt(p.condQuantite)} ${p.condUnite})",
                            Modifier.fillMaxWidth().clickable {
                                if (index < 0) {
                                    ings.add(IngredientDraft(p.id, "", "", p.condUnite, false))
                                } else {
                                    ings[index] = ings[index].copy(produitId = p.id, nomLibre = "", unite = p.condUnite)
                                }
                                picking = null
                            }.padding(vertical = 10.dp)
                        )
                    }
                }
            }
        )
    }

    if (confirmDelete && existing != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Supprimer « ${existing.nom} » ?") },
            confirmButton = {
                TextButton(onClick = { vm.deleteRecipe(existing.id); confirmDelete = false; onDeleted() }) { Text("Supprimer") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Garder") } }
        )
    }
}