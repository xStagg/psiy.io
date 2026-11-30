package com.thomas.cuisine.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.unit.dp
import com.thomas.cuisine.data.LogEntry
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HistoryScreen(vm: AppViewModel, onBack: () -> Unit) {
    val logs by vm.recentLogs.collectAsState()
    var target by remember { mutableStateOf<LogEntry?>(null) }
    val fmtDay = DateTimeFormatter.ofPattern("EEE d MMM", Locale.FRENCH)

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        item {
            TextButton(onClick = onBack) { Text("← Retour") }
            Text("Historique", style = MaterialTheme.typography.headlineSmall)
        }
        if (logs.isEmpty()) item { Text("Rien d'enregistré") }
        items(logs, key = { it.id }) { l ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(l.recipeNom)
                    Text(
                        LocalDate.ofEpochDay(l.epochDay).format(fmtDay) + " · " +
                                if (l.type == "COOKED") "Cuisinée" else "Mangée, ${l.kcal} kcal",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                TextButton(onClick = { target = l }) { Text("Annuler") }
            }
        }
    }

    target?.let { l ->
        AlertDialog(
            onDismissRequest = { target = null },
            title = { Text("Annuler cette entrée ?") },
            text = {
                Text(
                    if (l.type == "EATEN") "La portion redevient disponible."
                    else "Les portions préparées sont retirées. Le frigo n'est pas modifié."
                )
            },
            confirmButton = { TextButton(onClick = { vm.undoLog(l.id); target = null }) { Text("Annuler l'entrée") } },
            dismissButton = { TextButton(onClick = { target = null }) { Text("Garder") } }
        )
    }
}