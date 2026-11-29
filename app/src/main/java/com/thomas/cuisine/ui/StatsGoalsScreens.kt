@file:OptIn(ExperimentalMaterial3Api::class)

package com.thomas.cuisine.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import com.thomas.cuisine.data.LogEntry
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

@Composable
fun BarChart(values: List<Int>, modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.primary
    Canvas(modifier.fillMaxWidth().height(160.dp)) {
        val max = (values.maxOrNull() ?: 0).coerceAtLeast(1).toFloat()
        val n = values.size.coerceAtLeast(1)
        val gap = if (n > 14) 2f else 6f
        val barW = (size.width - gap * (n - 1)) / n
        values.forEachIndexed { i, v ->
            val h = size.height * v / max
            drawRect(color, topLeft = Offset(i * (barW + gap), size.height - h), size = Size(barW, h))
        }
    }
}

@Composable
fun StatsScreen(vm: AppViewModel) {
    val logs by vm.logs.collectAsState()
    var days by remember { mutableIntStateOf(7) }
    val today = LocalDate.now().toEpochDay()
    val from = today - days + 1
    val eaten = logs.filter { it.type == "EATEN" && it.epochDay in from..today }
    val perDay = (from..today).map { d -> eaten.filter { it.epochDay == d }.sumOf { it.kcal } }
    val kcal = eaten.sumOf { it.kcal }
    val p = eaten.sumOf { it.proteines }
    val g = eaten.sumOf { it.glucides }
    val l = eaten.sumOf { it.lipides }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("Nutrition", style = MaterialTheme.typography.headlineSmall)
        Row(Modifier.padding(vertical = 8.dp)) {
            listOf(1 to "Jour", 7 to "Semaine", 30 to "Mois").forEach { (d, label) ->
                FilterChip(
                    selected = days == d,
                    onClick = { days = d },
                    label = { Text(label) },
                    modifier = Modifier.padding(end = 8.dp)
                )
            }
        }
        Text("$kcal kcal au total" + if (days > 1) " · moyenne ${kcal / days} kcal/jour" else "")
        Text("Protéines $p g · Glucides $g g · Lipides $l g", style = MaterialTheme.typography.bodySmall)
        Text("Estimations non contraignantes, sans objectif imposé.", style = MaterialTheme.typography.bodySmall)

        BarChart(perDay, Modifier.padding(vertical = 16.dp))

        val kp = p * 4f
        val kg = g * 4f
        val kl = l * 9f
        if (kp + kg + kl > 0f) {
            Text("Répartition des calories", style = MaterialTheme.typography.titleSmall)
            Row(Modifier.fillMaxWidth().height(14.dp).padding(top = 4.dp)) {
                Box(Modifier.weight(kp.coerceAtLeast(0.01f)).fillMaxHeight().background(MaterialTheme.colorScheme.primary))
                Box(Modifier.weight(kg.coerceAtLeast(0.01f)).fillMaxHeight().background(MaterialTheme.colorScheme.secondary))
                Box(Modifier.weight(kl.coerceAtLeast(0.01f)).fillMaxHeight().background(MaterialTheme.colorScheme.tertiary))
            }
            Text("Protéines · Glucides · Lipides", style = MaterialTheme.typography.bodySmall)
        }

        if (days == 1) {
            Text("Repas du jour", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 16.dp))
            if (eaten.isEmpty()) Text("Rien d'enregistré aujourd'hui.")
            eaten.forEach { Text("• ${it.recipeNom} : ${it.kcal} kcal") }
        }
    }
}

object Gamification {
    fun streak(logs: List<LogEntry>, today: Long): Int {
        val days = logs.map { it.epochDay }.toSet()
        var d = today
        if (d !in days) d -= 1
        var count = 0
        while (d in days) {
            count++
            d--
        }
        return count
    }
}

@Composable
fun GoalsScreen(vm: AppViewModel) {
    val logs by vm.logs.collectAsState()
    val goal by vm.weeklyGoal.collectAsState()
    val today = LocalDate.now()
    val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toEpochDay()
    val cookedWeek = logs.count { it.type == "COOKED" && it.epochDay >= weekStart }
    val eatenWeek = logs.filter { it.type == "EATEN" && it.epochDay >= weekStart }
    val streak = Gamification.streak(logs, today.toEpochDay())
    val totalCooked = logs.count { it.type == "COOKED" }
    val badges = listOf(
        "Premier plat cuisiné" to (totalCooked >= 1),
        "3 jours d'affilée" to (streak >= 3),
        "7 jours d'affilée" to (streak >= 7),
        "Objectif de la semaine atteint" to (cookedWeek >= goal),
        "10 plats cuisinés" to (totalCooked >= 10)
    )

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("Objectifs", style = MaterialTheme.typography.headlineSmall)
        Text("Série en cours : $streak jour(s)", modifier = Modifier.padding(top = 8.dp))

        Text("Objectif hebdomadaire", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("$cookedWeek / $goal plats cuisinés", Modifier.weight(1f))
            TextButton(onClick = { vm.setWeeklyGoal(goal - 1) }) { Text("−") }
            TextButton(onClick = { vm.setWeeklyGoal(goal + 1) }) { Text("+") }
        }
        LinearProgressIndicator(
            progress = { (cookedWeek.toFloat() / goal).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth()
        )

        Text("Badges", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 16.dp))
        badges.forEach { (name, ok) -> Text((if (ok) "✓ " else "○ ") + name) }

        Text("Récap de la semaine", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 16.dp))
        Text("Plats cuisinés : $cookedWeek")
        Text("Calories enregistrées : ${eatenWeek.sumOf { it.kcal }} kcal")
        Text("Le récap est aussi envoyé chaque dimanche à 18 h.", style = MaterialTheme.typography.bodySmall)
    }
}
