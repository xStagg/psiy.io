@file:OptIn(ExperimentalMaterial3Api::class)

package com.thomas.cuisine.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Spacer

@Composable
fun RecipesScreen(vm: AppViewModel, onOpen: (String) -> Unit, onNew: () -> Unit) {
    val recipes by vm.recipes.collectAsState()
    val plan by vm.plan.collectAsState()
    var query by remember { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importUri(uri)
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Recettes", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            TextButton(onClick = onNew) { Text("+ Nouvelle") }
            TextButton(onClick = { vm.importAsset() }) { Text("Exemple") }
            TextButton(onClick = { picker.launch(arrayOf("*/*")) }) { Text("Importer") }
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Rechercher") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        val list = recipes.filter { it.nom.contains(query, true) || it.tags.contains(query, true) }
        if (list.isEmpty()) {
            Text(
                "Aucune recette.",
                modifier = Modifier.padding(top = 16.dp),
                style = MaterialTheme.typography.bodyMedium
            )
        }
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            items(list, key = { it.id }) { r ->
                val planned = plan.any { it.recipeId == r.id }
                Card(Modifier.fillMaxWidth().clickable { onOpen(r.id) }) {
                    Column(Modifier.padding(12.dp)) {
                        Text(r.nom, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${r.portions} portions · ${r.tempsTotalMin} min · ${r.kcal} kcal/portion",
                            style = MaterialTheme.typography.bodySmall
                        )
                        TextButton(onClick = { vm.togglePlan(r) }) {
                            Text(if (planned) "✓ Dans la semaine" else "+ Ajouter à la semaine")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RecipeDetailScreen(vm: AppViewModel, id: String, onBack: () -> Unit, onEdit: () -> Unit) {
    val recipes by vm.recipes.collectAsState()
    val products by vm.products.collectAsState()
    val ings by vm.ingredients.collectAsState()
    val uri = LocalUriHandler.current
    val r = recipes.firstOrNull { it.id == id }
    if (r == null) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onBack) { Text("← Retour") }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onEdit) { Text("Modifier") }
            }
            Text("Recette introuvable")
        }
        return
    }
    val productById = products.associateBy { it.id }
    val list = ings.filter { it.recipeId == id }
    val prepared by vm.prepared.collectAsState()
    val available = prepared.firstOrNull { it.recipeId == id }?.portions ?: 0

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            TextButton(onClick = onBack) { Text("← Retour") }
            Text(r.nom, style = MaterialTheme.typography.headlineSmall)
            Text("${r.portions} portions · ${r.tempsTotalMin} min", style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                Button(onClick = { vm.cook(id) }) { Text("Cuisinée") }
                OutlinedButton(onClick = { vm.eat(id) }, enabled = available > 0) {
                    Text("Portion mangée ($available)")
                }
            }
            Text("Ingrédients", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 16.dp))
        }
        items(list, key = { it.id }) { i ->
            val p = i.produitId?.let { productById[it] }
            val name = p?.nomFr ?: i.nomLibre ?: "?"
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("${fmt(i.quantite)} ${i.unite} · $name" + if (i.aVerifierMaison) " (à vérifier)" else "")
                    if (p != null && p.nomPl.isNotBlank()) {
                        Text(p.nomPl, style = MaterialTheme.typography.bodySmall)
                    }
                }
                val link = p?.url
                if (link != null) TextButton(onClick = { uri.openUri(link) }) { Text("Auchan") }
            }
        }
        item {
            Text("Préparation", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 16.dp))
        }
        val steps = r.etapes.split("\n").filter { it.isNotBlank() }
        items(steps.size) { idx -> Text("${idx + 1}. ${steps[idx]}") }
        item {
            Text("Nutrition par portion", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 16.dp))
            Text("${r.kcal} kcal · protéines ${r.proteines} g · glucides ${r.glucides} g · lipides ${r.lipides} g")
            if (r.conservation.isNotBlank()) {
                Text("Conservation", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 16.dp))
                Text(r.conservation)
            }
        }
    }
}
