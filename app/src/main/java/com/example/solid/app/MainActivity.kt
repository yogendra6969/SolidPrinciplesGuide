package com.example.solid.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The only screen host. It just shows [SolidScreen] inside a Material theme. */
class MainActivity : ComponentActivity() {
    /** @param savedInstanceState standard Android state bundle (unused). */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { Surface(Modifier.fillMaxSize()) { SolidScreen() } } }
    }
}

/**
 * The selector screen.
 *
 *  1. Top tabs choose the MODULE (Simple or Advanced).
 *  2. Chips choose the PRINCIPLE (S, O, L, I, D) = which sub-module is used.
 *  3. Cards list the demos of that sub-module; "Run" prints the result in the output panel.
 */
@Composable
fun SolidScreen() {
    var advanced by remember { mutableStateOf(false) }         // which module is selected
    var principleIndex by remember { mutableIntStateOf(0) }    // which principle is selected
    var output by remember { mutableStateOf("Tap Run on a demo to see the output here.") }

    val principle = principles[principleIndex]
    // Recomputed whenever module or principle changes.
    val demos = remember(advanced, principleIndex) { demosFor(advanced, principleIndex) }

    Column(Modifier.fillMaxSize().statusBarsPadding().padding(12.dp)) {
        Text("SOLID Principles Guide", style = MaterialTheme.typography.headlineSmall)

        // 1) module selector
        TabRow(selectedTabIndex = if (advanced) 1 else 0) {
            Tab(selected = !advanced, onClick = { advanced = false; output = "Pick a demo." }, text = { Text("Simple module") })
            Tab(selected = advanced, onClick = { advanced = true; output = "Pick a demo." }, text = { Text("Advanced module") })
        }

        // 2) principle selector
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            principles.forEachIndexed { i, p ->
                FilterChip(
                    selected = i == principleIndex,
                    onClick = { principleIndex = i; output = "Pick a demo." },
                    label = { Text(p.letter) }
                )
            }
        }

        // banner explaining the selected principle
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(10.dp)) {
                Text(principle.name, style = MaterialTheme.typography.titleMedium)
                Text("Rule: ${principle.rule}", style = MaterialTheme.typography.bodySmall)
                Text("Trick: ${principle.trick}", style = MaterialTheme.typography.bodySmall)
            }
        }

        // 3) demos of the selected sub-module
        LazyColumn(Modifier.weight(1f).padding(top = 6.dp)) {
            items(demos) { d ->
                Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Column(Modifier.padding(10.dp)) {
                        Text(d.title, style = MaterialTheme.typography.titleSmall)
                        Text(d.summary, style = MaterialTheme.typography.bodySmall)
                        Text("Notice: ${d.noticeThis}", style = MaterialTheme.typography.bodySmall)
                        Button(onClick = { output = try { d.run() } catch (t: Throwable) { "ERROR: $t" } }) { Text("Run") }
                    }
                }
            }
        }

        HorizontalDivider()
        Text("Output", style = MaterialTheme.typography.labelLarge)
        Box(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Text(output, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
        }
    }
}
