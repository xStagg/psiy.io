@file:OptIn(ExperimentalMaterial3Api::class)

package com.thomas.cuisine.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.thomas.cuisine.data.LogEntry
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle as DayStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.roundToInt
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.ui.platform.LocalContext
import com.thomas.cuisine.work.Reminders

private val fr: Locale = Locale.FRENCH

private enum class Period(val label: String) { DAY("Jour"), WEEK("Semaine"), MONTH("Mois") }

private data class DateRange(val start: LocalDate, val end: LocalDate)

private data class Totals(val kcal: Int, val p: Int, val g: Int, val l: Int)

private data class Macro(val name: String, val grams: Int, val kcal: Float, val color: Color)

private fun List<LogEntry>.totals() =
    Totals(sumOf { it.kcal }, sumOf { it.proteines }, sumOf { it.glucides }, sumOf { it.lipides })

private fun cap(s: String) = s.replaceFirstChar { it.uppercase() }

private fun rangeOf(period: Period, offset: Int, today: LocalDate): DateRange = when (period) {
    Period.DAY -> today.plusDays(offset.toLong()).let { DateRange(it, it) }
    Period.WEEK -> today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        .plusWeeks(offset.toLong()).let { DateRange(it, it.plusDays(6)) }
    Period.MONTH -> today.withDayOfMonth(1).plusMonths(offset.toLong())
        .let { DateRange(it, it.withDayOfMonth(it.lengthOfMonth())) }
}

private fun titleOf(period: Period, r: DateRange): String = when (period) {
    Period.DAY -> cap(r.start.format(DateTimeFormatter.ofPattern("EEEE d MMMM", fr)))
    Period.WEEK -> r.start.format(DateTimeFormatter.ofPattern("d MMM", fr)) + " – " +
            r.end.format(DateTimeFormatter.ofPattern("d MMM yyyy", fr))
    Period.MONTH -> cap(r.start.format(DateTimeFormatter.ofPattern("LLLL yyyy", fr)))
}

private fun daysOf(r: DateRange): List<LocalDate> =
    generateSequence(r.start) { d -> d.plusDays(1).takeIf { !it.isAfter(r.end) } }.toList()

@Composable
private fun StatBlock(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(value, style = MaterialTheme.typography.titleLarge)
        Text(label, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun DayBars(
    days: List<LocalDate>,
    values: List<Int>,
    today: LocalDate,
    selected: LocalDate?,
    onSelect: (LocalDate) -> Unit
) {
    val max = (values.maxOrNull() ?: 0).coerceAtLeast(1)
    val month = days.size > 7
    val gap = if (month) 2.dp else 8.dp
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().height(150.dp), horizontalArrangement = Arrangement.spacedBy(gap)) {
            days.forEachIndexed { i, d ->
                val v = values[i]
                val color = when {
                    d == selected -> MaterialTheme.colorScheme.tertiary
                    v > 0 -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.surfaceVariant
                }
                Column(
                    Modifier.weight(1f).fillMaxHeight().clickable { onSelect(d) },
                    verticalArrangement = Arrangement.Bottom
                ) {
                    val h = if (v == 0) Modifier.height(3.dp)
                    else Modifier.fillMaxHeight((v.toFloat() / max).coerceIn(0.03f, 1f))
                    Box(
                        Modifier.fillMaxWidth().then(h)
                            .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                            .background(color)
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(gap)) {
            days.forEach { d ->
                val label = when {
                    !month -> cap(d.dayOfWeek.getDisplayName(DayStyle.NARROW, fr))
                    d.dayOfMonth == 1 || d.dayOfMonth % 5 == 0 -> d.dayOfMonth.toString()
                    else -> ""
                }
                Text(
                    label,
                    Modifier.weight(1f).wrapContentWidth(unbounded = true),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (d == today) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onBackground
                )
            }
        }
    }
}

@Composable
private fun MacroSplit(t: Totals) {
    val macros = listOf(
        Macro("Protéines", t.p, t.p * 4f, MaterialTheme.colorScheme.primary),
        Macro("Glucides", t.g, t.g * 4f, MaterialTheme.colorScheme.tertiary),
        Macro("Lipides", t.l, t.l * 9f, MaterialTheme.colorScheme.secondary)
    )
    val sum = macros.sumOf { it.kcal.toDouble() }.toFloat()
    if (sum <= 0f) return
    Text("Répartition des calories", style = MaterialTheme.typography.titleSmall)
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp).height(12.dp).clip(RoundedCornerShape(6.dp))
    ) {
        macros.filter { it.kcal > 0f }.forEach {
            Box(Modifier.weight(it.kcal).fillMaxHeight().background(it.color))
        }
    }
    macros.forEach {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(it.color))
            Spacer(Modifier.width(8.dp))
            Text(
                "${it.name} · ${it.grams} g · ${(it.kcal / sum * 100).roundToInt()} %",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
fun StatsScreen(vm: AppViewModel) {
    val logs by vm.logs.collectAsState()
    val today = LocalDate.now()
    var period by remember { mutableStateOf(Period.WEEK) }
    var offset by remember { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf<LocalDate?>(null) }

    val range = rangeOf(period, offset, today)
    val days = daysOf(range)
    val eaten = logs.filter {
        it.type == "EATEN" && it.epochDay in range.start.toEpochDay()..range.end.toEpochDay()
    }
    val byDay = eaten.groupBy { it.epochDay }
    val perDay = days.map { d -> byDay[d.toEpochDay()].orEmpty().sumOf { it.kcal } }
    val total = eaten.totals()
    val elapsed = days.count { !it.isAfter(today) }.coerceAtLeast(1)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("Nutrition", style = MaterialTheme.typography.headlineSmall)

        Row(Modifier.padding(vertical = 8.dp)) {
            Period.entries.forEach { p ->
                FilterChip(
                    selected = period == p,
                    onClick = { period = p; offset = 0; selected = null },
                    label = { Text(p.label) },
                    modifier = Modifier.padding(end = 8.dp)
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { offset--; selected = null }) { Text("◀") }
            Text(
                titleOf(period, range),
                Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleMedium
            )
            TextButton(onClick = { offset++; selected = null }, enabled = offset < 0) { Text("▶") }
        }

        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
            StatBlock("${total.kcal}", "kcal au total", Modifier.weight(1f))
            if (period != Period.DAY) {
                StatBlock("${total.kcal / elapsed}", "kcal / jour", Modifier.weight(1f))
                StatBlock("${byDay.size}", "jours avec repas", Modifier.weight(1f))
            }
        }

        if (eaten.isEmpty()) {
            Text(
                "Aucune portion enregistrée sur cette période. Valide « Portion mangée » depuis une recette cuisinée.",
                style = MaterialTheme.typography.bodyMedium
            )
        }

        if (period != Period.DAY) {
            DayBars(days, perDay, today, selected) { d -> selected = if (selected == d) null else d }
        }

        val detailDay = if (period == Period.DAY) range.start else selected
        detailDay?.let { d ->
            val meals = byDay[d.toEpochDay()].orEmpty()
            Text(
                cap(d.format(DateTimeFormatter.ofPattern("EEEE d MMMM", fr))) +
                        " : ${meals.sumOf { it.kcal }} kcal",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(top = 16.dp)
            )
            if (meals.isEmpty()) Text("Aucun repas enregistré.")
            meals.forEach { Text("• ${it.recipeNom} : ${it.kcal} kcal") }
        }

        Column(Modifier.padding(top = 16.dp)) { MacroSplit(total) }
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
fun GoalsScreen(vm: AppViewModel, onHistory: () -> Unit) {
    val logs by vm.logs.collectAsState()
    val goal by vm.weeklyGoal.collectAsState()
    val today = LocalDate.now()
    val ctx = LocalContext.current
    var pending by remember { mutableStateOf<Uri?>(null) }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) vm.exportTo(uri)
    }
    val restorer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pending = uri
    }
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
        Text("Données", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 16.dp))
        Row {
            TextButton(onClick = onHistory) { Text("Historique") }
            TextButton(onClick = { exporter.launch("psiy-sauvegarde-$today.json") }) { Text("Exporter") }
            TextButton(onClick = { restorer.launch(arrayOf("*/*")) }) { Text("Restaurer") }
        }
        TextButton(onClick = { Reminders.testNow(ctx) }) { Text("Tester le rappel") }
    }
    pending?.let { uri ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text("Remplacer toutes les données ?") },
            confirmButton = { TextButton(onClick = { vm.restoreFrom(uri); pending = null }) { Text("Restaurer") } },
            dismissButton = { TextButton(onClick = { pending = null }) { Text("Annuler") } }
        )
    }
}