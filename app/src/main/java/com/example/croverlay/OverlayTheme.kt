package com.example.croverlay
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun OverlayPanel(
    snapshot: AdvisorSnapshot, autoPlay: Boolean,
    onToggleAutoPlay: () -> Unit, onToggleDoubleElixir: () -> Unit, onTogglePause: () -> Unit,
    onStepMyElixir: (Int) -> Unit, onEnemyCardCost: (Int) -> Unit, onReset: () -> Unit
) {
    val surface = Color(0xF2121418); val panel = Color(0xFF1A1D24)
    val hairline = Color(0x2EE6E8EC); val accent = Color(0xFFC89D54)
    val textMain = Color(0xFFF3F4F6); val textMuted = Color(0xFF9AA1AC)
    Column(
        modifier = Modifier.widthIn(min = 256.dp, max = 320.dp)
            .background(surface, RoundedCornerShape(16.dp)).border(1.dp, hairline, RoundedCornerShape(16.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Column {
                Text("ENEMY ELIXIR", color = textMuted, fontSize = 10.sp, letterSpacing = 0.8.sp)
                Text(String.format("%.1f / 10 (%+.1f)", snapshot.enemyElixir, snapshot.elixirAdvantage), color = textMain, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                ChipButton(if (snapshot.isPaused) "PAUSED" else "LIVE", snapshot.isPaused, accent, hairline, onTogglePause)
                ChipButton(if (snapshot.isDoubleElixir) "2X" else "1X", snapshot.isDoubleElixir, accent, hairline, onToggleDoubleElixir)
                ChipButton(if (autoPlay) "AUTO" else "OFF", autoPlay, accent, hairline, onToggleAutoPlay)
            }
        }
        LinearProgressIndicator(progress = { (snapshot.enemyElixir / 10f).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)), color = accent, trackColor = panel)
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text("${snapshot.suggestion.title} · ${snapshot.suggestion.lane}", color = textMain, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                MiniAction("ME-", panel, hairline, textMuted) { onStepMyElixir(-1) }
                MiniAction("${snapshot.myElixir}", panel, hairline, accent) {}
                MiniAction("ME+", panel, hairline, textMuted) { onStepMyElixir(1) }
            }
        }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
            listOf(2, 3, 4, 5, 6).forEach { cost ->
                Box(Modifier.weight(1f).background(panel, RoundedCornerShape(8.dp)).border(1.dp, hairline, RoundedCornerShape(8.dp)).clickable { onEnemyCardCost(cost) }.padding(vertical = 6.dp), Alignment.Center) {
                    Text("-$cost", color = textMain, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }
            Box(Modifier.background(panel, RoundedCornerShape(8.dp)).border(1.dp, hairline, RoundedCornerShape(8.dp)).clickable(onClick = onReset).padding(horizontal = 8.dp, vertical = 6.dp), Alignment.Center) {
                Text("R", color = textMuted, fontSize = 12.sp)
            }
        }
        if (snapshot.recentCosts.isNotEmpty()) Text("Log: " + snapshot.recentCosts.joinToString(" ") { "-$it" }, color = textMuted, fontSize = 11.sp)
    }
}

@Composable
private fun ChipButton(label: String, active: Boolean, accent: Color, hairline: Color, onClick: () -> Unit) {
    Box(Modifier.background(if (active) accent.copy(alpha = 0.22f) else Color(0x1FFFFFFF), RoundedCornerShape(9.dp)).border(1.dp, if (active) accent else hairline, RoundedCornerShape(9.dp)).clickable(onClick = onClick).padding(horizontal = 7.dp, vertical = 4.dp)) {
        Text(label, color = if (active) accent else Color(0xFFD0D5DD), fontSize = 10.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun MiniAction(label: String, panel: Color, hairline: Color, color: Color, onClick: () -> Unit) {
    Box(Modifier.background(panel, RoundedCornerShape(6.dp)).border(1.dp, hairline, RoundedCornerShape(6.dp)).clickable(onClick = onClick).padding(horizontal = 6.dp, vertical = 3.dp)) {
        Text(label, color = color, fontSize = 10.sp, fontWeight = FontWeight.Medium)
    }
}
