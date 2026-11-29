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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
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

@Composable
fun ShoppingScreen(vm: AppViewModel) {
    val plan by vm.plan.collectAsState()
    val recipes by vm.recipes.collectAsState()
    val shopping by vm.shopping.collectAsState()
    val uri = LocalUriHandler.current
    val recipeById = recipes.associateBy { it.id }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item { Text("Courses de la semaine", style = MaterialTheme.typography.headlineSmall) }

        if (plan.isEmpty()) {
            item { Text("Aucune recette choisie. Ajoute des recettes depuis l'onglet Recettes.") }
        }
        items(plan, key = { it.recipeId }) { e ->
            val r = recipeById[e.recipeId]
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(r?.nom ?: e.recipeId, Modifier.weight(1f))
                TextButton(onClick = { vm.setPlanPortions(e.recipeId, e.portions - 1) }) { Text("−") }
                Text("${e.portions}")
                TextButton(onClick = { vm.setPlanPortions(e.recipeId, e.portions + 1) }) { Text("+") }
                TextButton(onClick = { vm.removeFromPlan(e.recipeId) }) { Text("✕") }
            }
        }

        if (shopping.lines.isNotEmpty()) {
            item { Text("À acheter", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp)) }
            var lastRayon = ""
            shopping.lines.forEach { line ->
                val rayon = line.product.rayon
                if (rayon != lastRayon) {
                    lastRayon = rayon
                    item(key = "rayon_$rayon") {
                        Text(rayon, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                }
                item(key = "line_${line.product.id}") {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp)) {
                            Text(line.product.nomFr, style = MaterialTheme.typography.titleSmall)
                            if (line.product.nomPl.isNotBlank()) Text(line.product.nomPl, style = MaterialTheme.typography.bodySmall)
                            Text(
                                "Ajouter ${line.unites} × ${fmt(line.product.condQuantite)} ${line.product.condUnite}" +
                                    " (besoin ${fmt(line.besoin)}, frigo ${fmt(line.enFrigo)})",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            val price = line.product.prixPln
                            val checked = line.product.verifieLe
                            Text(
                                (if (price != null) "Prix affiché : ${fmt(price)} PLN · " else "Prix non vérifié · ") +
                                    (if (checked != null) "lien vu le $checked" else "lien non daté"),
                                style = MaterialTheme.typography.bodySmall
                            )
                            Row {
                                val link = line.product.url
                                if (link != null) TextButton(onClick = { uri.openUri(link) }) { Text("Ouvrir sur Auchan") }
                                TextButton(onClick = { vm.buy(line) }) { Text("Acheté") }
                            }
                        }
                    }
                }
            }
        }

        if (shopping.aVerifier.isNotEmpty()) {
            item { Text("À vérifier à la maison", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp)) }
            items(shopping.aVerifier, key = { "chk_${it.nom}_${it.unite}" }) { c ->
                Text("• ${c.nom} : ${fmt(c.quantite)} ${c.unite}")
            }
        }
        item {
            Text(
                "Les liens servent à ajouter toi-même les articles au panier : l'app ne remplit pas ton panier.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 12.dp)
            )
        }
    }
}

@Composable
fun FridgeScreen(vm: AppViewModel) {
    val fridge by vm.fridge.collectAsState()
    val products by vm.products.collectAsState()
    val productById = products.associateBy { it.id }
    var dialog by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Frigo", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            TextButton(onClick = { dialog = true }) { Text("+ Ajouter") }
        }
        if (fridge.isEmpty()) Text("Le frigo est vide. Il se remplit avec le bouton « Acheté ».")
        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            items(fridge, key = { it.produitId }) { item ->
                val p = productById[item.produitId]
                val step = p?.condQuantite ?: 1.0
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(p?.nomFr ?: item.produitId)
                        Text("${fmt(item.quantite)} ${item.unite}", style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = { vm.adjustFridge(item, -step) }) { Text("−") }
                    TextButton(onClick = { vm.adjustFridge(item, step) }) { Text("+") }
                    TextButton(onClick = { vm.removeFridge(item) }) { Text("✕") }
                }
            }
        }
    }

    if (dialog) {
        AlertDialog(
            onDismissRequest = { dialog = false },
            confirmButton = { TextButton(onClick = { dialog = false }) { Text("Fermer") } },
            title = { Text("Ajouter un produit") },
            text = {
                LazyColumn {
                    items(products, key = { it.id }) { p ->
                        Text(
                            "${p.nomFr} (${fmt(p.condQuantite)} ${p.condUnite})",
                            Modifier.fillMaxWidth().clickable { vm.addToFridge(p); dialog = false }.padding(vertical = 10.dp)
                        )
                    }
                }
            }
        )
    }
}
