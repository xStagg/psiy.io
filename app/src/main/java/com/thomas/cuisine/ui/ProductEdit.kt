package com.thomas.cuisine.ui

import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.thomas.cuisine.data.Product
import java.time.LocalDate
import java.time.temporal.ChronoUnit

fun isStale(verifieLe: String?, days: Long = 30): Boolean {
    val d = verifieLe ?: return true
    return runCatching { ChronoUnit.DAYS.between(LocalDate.parse(d), LocalDate.now()) > days }
        .getOrDefault(true)
}

private val statuts = listOf("A_VERIFIER" to "À vérifier", "OK" to "Vérifié", "INTROUVABLE" to "Introuvable")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductEditDialog(
    product: Product,
    onSave: (prix: Double?, url: String?, statut: String) -> Unit,
    onDismiss: () -> Unit
) {
    val uriHandler = LocalUriHandler.current
    var prix by remember { mutableStateOf(product.prixPln?.toString() ?: "") }
    var url by remember { mutableStateOf(product.url ?: "") }
    var statut by remember { mutableStateOf(product.statutLien) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(product.nomFr) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(product.nomPl, style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = prix, onValueChange = { prix = it },
                    label = { Text("Prix (PLN)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                OutlinedTextField(
                    value = url, onValueChange = { url = it },
                    label = { Text("Lien Auchan") }, singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    statuts.forEach { (code, label) ->
                        FilterChip(selected = statut == code, onClick = { statut = code }, label = { Text(label) })
                    }
                }
                if (url.isNotBlank()) {
                    TextButton(onClick = {
                        runCatching { uriHandler.openUri(url.trim()) }
                    }) { Text("Ouvrir sur Auchan") }
                }
                Text(
                    "Vérifié le : ${product.verifieLe ?: "jamais"}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(prix.replace(',', '.').toDoubleOrNull(), url.trim().ifBlank { null }, statut)
            }) { Text("Enregistrer") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } }
    )
}