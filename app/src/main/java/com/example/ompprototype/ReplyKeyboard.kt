package com.example.ompprototype

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun ReplyKeyboard(onInput: (String) -> Unit) {
    var shifted by remember { mutableStateOf(false) }
    var symbols by remember { mutableStateOf(false) }
    val rows = if (symbols) {
        listOf("1234567890", "@#%&*()-+", "!?/:;'\u0022")
    } else {
        listOf("qwertyuiop", "asdfghjkl", "zxcvbnm")
    }
    Column(Modifier.fillMaxWidth().background(Color.Black)) {
        Spacer(Modifier.fillMaxWidth().height(0.5.dp).background(Color.DarkGray))
        rows.forEachIndexed { index, letters ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (index == 2 && !symbols) {
                    Key(if (shifted) "⇪" else "⇧", "Shift", Modifier.weight(1.4f)) { shifted = !shifted }
                }
                for (letter in letters) {
                    val label = if (shifted && !symbols) letter.uppercase() else letter.toString()
                    Key(label, label, Modifier.weight(1f)) {
                        onInput(label)
                        shifted = false
                    }
                }
                if (index == 2) Key("⌫", "Backspace", Modifier.weight(1.4f)) { onInput("⌫") }
            }
        }
        Row(Modifier.fillMaxWidth()) {
            val mode = if (symbols) "ABC" else "123"
            Key(mode, mode, Modifier.weight(2f)) { symbols = !symbols; shifted = false }
            Key(",", "Comma", Modifier.weight(1f)) { onInput(",") }
            Key("space", "Space", Modifier.weight(4f)) { onInput(" ") }
            Key(".", "Period", Modifier.weight(1f)) { onInput(".") }
            Key("↵", "New line", Modifier.weight(2f)) { onInput("\n") }
        }
    }
}

@Composable
private fun Key(label: String, description: String, modifier: Modifier, onPress: () -> Unit) {
    Box(modifier.height(48.dp).clickable(role = Role.Button, onClick = onPress)
        .semantics { contentDescription = description }, contentAlignment = Alignment.Center) {
        Text(label, color = Color.White, fontSize = if (label.length > 1) 15.sp else 20.sp)
    }
}
