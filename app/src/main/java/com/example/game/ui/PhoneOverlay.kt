package com.example.game.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.engine.GameEngine
import com.example.game.model.RadioStation
import com.example.game.world.SolanaCityMap
import com.example.ui.theme.AsphaltRoad
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.ElectricTurquoise
import com.example.ui.theme.IvoryLight
import com.example.ui.theme.MistLavender
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonCoral
import com.example.ui.theme.OceanMid
import com.example.ui.theme.PalmEmerald
import com.example.ui.theme.ParkGrass
import com.example.ui.theme.SunsetAmber
import com.example.ui.theme.TwilightCard
import com.example.ui.theme.TwilightDeep
import com.example.ui.theme.TwilightNight
import com.example.ui.theme.TwilightOutline

private enum class PhoneTab { MAP, RADIO }

@Composable
fun PhoneOverlay(
    engine: GameEngine,
    onSetGps: (Float, Float, String) -> Unit,
    onClearGps: () -> Unit,
    onSelectRadio: (RadioStation) -> Unit,
    onOpenJobs: () -> Unit,
    onOpenGarage: () -> Unit,
    onDismiss: () -> Unit
) {
    var tab by remember { mutableStateOf(PhoneTab.MAP) }
    val currentStation = engine.radioStation

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TwilightNight.copy(alpha = 0.78f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = TwilightDeep,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp)
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(16.dp)
                .border(3.dp, Color(0xFF4B427A), RoundedCornerShape(30.dp))
                .clickable(enabled = false, onClick = {})
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Phone status notch bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = engine.hudSnapshot.timeOfDayLabel,
                        color = ElectricTurquoise,
                        fontFamily = MonoFontFamily,
                        fontSize = 10.sp
                    )
                    Box(
                        modifier = Modifier
                            .width(48.dp)
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color.White.copy(alpha = 0.22f))
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("phone_close_button")) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close phone", tint = IvoryLight, modifier = Modifier.size(20.dp))
                    }
                }

                // App tabs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PhoneTabChip("GPS MAP", Icons.Rounded.Map, tab == PhoneTab.MAP, Modifier.weight(1f)) {
                        tab = PhoneTab.MAP
                    }
                    PhoneTabChip("RADIO FM", Icons.Rounded.Radio, tab == PhoneTab.RADIO, Modifier.weight(1f)) {
                        tab = PhoneTab.RADIO
                    }
                }

                if (tab == PhoneTab.MAP) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "TAP ANYWHERE ON SOLANA BAY TO SET GPS",
                            color = MistLavender,
                            fontFamily = MonoFontFamily,
                            fontSize = 9.sp
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .border(1.5.dp, ElectricTurquoise.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                                .pointerInput(Unit) {
                                    detectTapGestures { offset ->
                                        val wx = (offset.x / size.width) * SolanaCityMap.WORLD_SIZE
                                        val wy = (offset.y / size.height) * SolanaCityMap.WORLD_SIZE
                                        val safeX = wx.coerceIn(SolanaCityMap.PLAYABLE_MIN_X, SolanaCityMap.PLAYABLE_MAX_X)
                                        val safeY = wy.coerceIn(SolanaCityMap.PLAYABLE_MIN_Y, SolanaCityMap.PLAYABLE_MAX_Y)
                                        onSetGps(safeX, safeY, SolanaCityMap.districtName(safeX, safeY))
                                    }
                                }
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val sx = size.width / SolanaCityMap.WORLD_SIZE
                                val sy = size.height / SolanaCityMap.WORLD_SIZE
                                drawRect(Color(0xFF282342))
                                drawRect(OceanMid, Offset(SolanaCityMap.OCEAN_X * sx, 0f), Size((SolanaCityMap.WORLD_SIZE - SolanaCityMap.OCEAN_X) * sx, size.height))
                                val m = SolanaCityMap.marinaWaterRect
                                drawRect(OceanMid, Offset(m.x * sx, m.y * sy), Size(m.w * sx, m.h * sy))
                                val p = SolanaCityMap.parkRect
                                drawRect(ParkGrass, Offset(p.x * sx, p.y * sy), Size(p.w * sx, p.h * sy))
                                for (r in SolanaCityMap.roads) {
                                    drawRect(AsphaltRoad, Offset(r.rect.x * sx, r.rect.y * sy), Size(r.rect.w * sx, r.rect.h * sy))
                                }
                                // Repair bays
                                for (bay in SolanaCityMap.repairBays) {
                                    drawCircle(PalmEmerald, 6f, Offset(bay.x * sx, bay.y * sy))
                                }
                                // Speed traps
                                for (trap in SolanaCityMap.speedTraps) {
                                    drawCircle(SunsetAmber, 4.5f, Offset(trap.x * sx, trap.y * sy))
                                }
                                // GPS Pin
                                engine.gpsWaypoint?.let { (gx, gy) ->
                                    drawLine(ElectricTurquoise, Offset(engine.playerX * sx, engine.playerY * sy), Offset(gx * sx, gy * sy), 3f)
                                    drawCircle(NeonCoral, 8f, Offset(gx * sx, gy * sy))
                                }
                                // Player pin
                                drawCircle(IvoryLight, 7f, Offset(engine.playerX * sx, engine.playerY * sy))
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                onClick = {
                                    val sh = SolanaCityMap.safehouse
                                    onSetGps(sh.x, sh.y, "SAFEHOUSE")
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = TwilightCard,
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = ElectricTurquoise, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("HOME", color = IvoryLight, fontFamily = DisplayFontFamily, fontSize = 11.sp)
                                }
                            }
                            if (engine.gpsWaypoint != null) {
                                Surface(
                                    onClick = onClearGps,
                                    shape = RoundedCornerShape(10.dp),
                                    color = TwilightCard,
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("CLEAR GPS", color = NeonCoral, fontFamily = DisplayFontFamily, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "COASTAL RADIO STATIONS",
                            color = MistLavender,
                            fontFamily = MonoFontFamily,
                            fontSize = 9.sp
                        )
                        RadioStation.entries.forEach { st ->
                            val selected = st == currentStation
                            Surface(
                                onClick = { onSelectRadio(st) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) st.accent.copy(alpha = 0.22f) else TwilightCard,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(58.dp)
                                    .border(if (selected) 2.dp else 1.dp, if (selected) st.accent else TwilightOutline, RoundedCornerShape(14.dp))
                                    .testTag("radio_${st.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Box(
                                            modifier = Modifier.size(34.dp).clip(CircleShape).background(st.accent.copy(alpha = 0.28f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = st.accent, modifier = Modifier.size(18.dp))
                                        }
                                        Column {
                                            Text(st.displayName, color = IvoryLight, fontFamily = DisplayFontFamily, fontSize = 13.sp)
                                            Text(st.genre, color = MistLavender, style = MaterialTheme.typography.bodyMedium, fontSize = 11.sp)
                                        }
                                    }
                                    if (selected) {
                                        Text("ON AIR", color = st.accent, fontFamily = MonoFontFamily, fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                // Quick Jump Shortcuts: JOBS & GARAGE
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onOpenJobs,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCoral, contentColor = IvoryLight),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("JOBS", fontFamily = DisplayFontFamily, fontSize = 12.sp)
                    }
                    Button(
                        onClick = onOpenGarage,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SunsetAmber, contentColor = TwilightNight),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.DirectionsCar, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("GARAGE", fontFamily = DisplayFontFamily, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun PhoneTabChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) ElectricTurquoise else TwilightCard,
        modifier = modifier.height(48.dp)
    ) {
        Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = if (selected) TwilightNight else IvoryLight, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, color = if (selected) TwilightNight else IvoryLight, fontFamily = DisplayFontFamily, fontSize = 11.sp)
        }
    }
}
