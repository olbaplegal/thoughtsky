package dev.thouthsky.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thouthsky.app.ui.theme.ThouthskyIcons
import dev.thouthsky.app.ui.theme.ThouthskyTheme

/** Shown while the app has no all files access. */
@Composable
fun PermissionScreen(onAllow: () -> Unit) {
    val colors = ThouthskyTheme.colors
    Surface(color = colors.background, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.systemBarsPadding().padding(horizontal = 28.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(ThouthskyIcons.Cloud, contentDescription = null, tint = colors.accent, modifier = Modifier.size(26.dp))
                Spacer(Modifier.size(10.dp))
                Text("Thoughtsky", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = colors.text)
            }
            Spacer(Modifier.weight(1f))
            Text("Permitir acesso às notas", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = colors.text)
            Text(
                "Cada nota é um arquivo .md na pasta Documents/Thoughtsky, " +
                    "para você sincronizar e abrir no Obsidian. Para ler e gravar nessa pasta, " +
                    "o Android pede o acesso a todos os arquivos.",
                fontSize = 15.sp,
                lineHeight = 22.sp,
                color = colors.secondary,
            )
            Spacer(Modifier.height(8.dp))
            Button(onClick = onAllow, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text("Permitir", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.weight(1f))
        }
    }
}
