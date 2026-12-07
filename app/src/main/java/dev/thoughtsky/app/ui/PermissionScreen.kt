package dev.thoughtsky.app.ui

import dev.thoughtsky.app.R
import androidx.compose.ui.res.stringResource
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
import dev.thoughtsky.app.ui.theme.ThoughtskyIcons
import dev.thoughtsky.app.ui.theme.ThoughtskyTheme

/** Shown while no notes folder is picked: its button opens the system folder picker (AD-011). */
@Composable
fun PermissionScreen(onAllow: () -> Unit) {
    val colors = ThoughtskyTheme.colors
    Surface(color = colors.background, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.systemBarsPadding().padding(horizontal = 28.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(ThoughtskyIcons.Cloud, contentDescription = null, tint = colors.accent, modifier = Modifier.size(26.dp))
                Spacer(Modifier.size(10.dp))
                Text("Thoughtsky", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = colors.text)
            }
            Spacer(Modifier.weight(1f))
            Text(stringResource(R.string.permission_title), fontSize = 26.sp, fontWeight = FontWeight.Bold, color = colors.text)
            Text(
                stringResource(R.string.permission_text),
                fontSize = 15.sp,
                lineHeight = 22.sp,
                color = colors.secondary,
            )
            Spacer(Modifier.height(8.dp))
            Button(onClick = onAllow, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text(stringResource(R.string.permission_allow), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.weight(1f))
        }
    }
}
