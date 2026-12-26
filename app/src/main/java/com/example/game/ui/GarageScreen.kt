package com.example.game.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.game.model.PaintSwatches
import com.example.game.model.PersistentProgress
import com.example.game.model.VehicleCatalog
import com.example.game.model.VehicleSpec
import com.example.game.render.drawCarModel
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.ElectricTurquoise
import com.example.ui.theme.IvoryLight
import com.example.ui.theme.MistLavender
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonCoral
import com.example.ui.theme.PalmEmerald
import com.example.ui.theme.SunsetAmber
import com.example.ui.theme.TwilightCard
import com.example.ui.theme.TwilightDeep
import com.example.ui.theme.TwilightNight
import com.example.ui.theme.TwilightOutline

enum class UpgradeType { SPEED, HANDLING, ARMOR, NITRO }

@Composable
fun GarageScreen(
    progress: PersistentProgress,
    onBack: () -> Unit,
    onSelectOrBuyVehicle: (VehicleSpec) -> Unit,
    onSelectPaint: (Int) -> Unit,
    onBuyUpgrade: (UpgradeType) -> Unit,
    onDriveOut: () -> Unit
) {
    var inspectedVehicle by remember(progress.selectedVehicleId) {
        mutableStateOf(VehicleCatalog.firstOrNull { it.id == progress.selectedVehicleId } ?: VehicleCatalog.first())
    }
    val paintSwatch = PaintSwatches.getOrElse(progress.selectedPaintIndex) { PaintSwatches.first() }
    val isUnlocked = inspectedVehicle.id in progress.unlockedVehicles
    val isSelected = inspectedVehicle.id == progress.selectedVehicleId

    val infiniteTransition = rememberInfiniteTransition(label = "turntable")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(12000, easing = LinearEasing), RepeatMode.Restart),
        label = "car_angle"
    )
    val bannerPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_garage_banner_1798278389845)
    } else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(TwilightNight, TwilightDeep, TwilightNight)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("garage_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = IvoryLight)
                    }
                    Text(
                        text = stringResource(R.string.garage_label),
                        color = IvoryLight,
                        fontFamily = DisplayFontFamily,
                        fontSize = 24.sp,
                        letterSpacing = 1.5.sp
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = TwilightCard,
                    modifier = Modifier.border(1.dp, SunsetAmber.copy(alpha = 0.65f), RoundedCornerShape(999.dp))
                ) {
                    Text(
                        text = "$${formatCash(progress.cash)}",
                        color = SunsetAmber,
                        fontFamily = DisplayFontFamily,
                        fontSize = 15.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }

            // Hero Showroom Banner with live rotating top-down car turntable overlay
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.5.dp, ElectricTurquoise.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
            ) {
                AsyncImage(
                    model = R.drawable.img_garage_banner_1798278389845,
                    contentDescription = stringResource(R.string.cd_garage_banner),
                    placeholder = bannerPreview,
                    error = bannerPreview,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(TwilightNight.copy(alpha = 0.52f))
                )
                // Live rotating showroom preview using exact in-game car renderer
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.5f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(paintSwatch.body.copy(alpha = 0.38f), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = size.minDimension * 0.45f
                        ),
                        radius = size.minDimension * 0.45f,
                        center = Offset(cx, cy)
                    )
                    withTransform({
                        translate(cx, cy)
                        scale(2.5f, 2.5f, Offset.Zero)
                        rotate(degrees = rotation, pivot = Offset.Zero)
                    }) {
                        drawCarModel(
                            spec = inspectedVehicle,
                            bodyColor = paintSwatch.body,
                            stripeColor = paintSwatch.stripe,
                            braking = false
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp)
                ) {
                    Text(
                        text = inspectedVehicle.name,
                        color = IvoryLight,
                        fontFamily = DisplayFontFamily,
                        fontSize = 20.sp
                    )
                    Text(
                        text = inspectedVehicle.tagline,
                        color = ElectricTurquoise,
                        fontFamily = MonoFontFamily,
                        fontSize = 11.sp
                    )
                }
            }

            // Vehicle carousel
            LazyRow(
                modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(VehicleCatalog) { spec ->
                    val unlocked = spec.id in progress.unlockedVehicles
                    val active = spec.id == inspectedVehicle.id
                    Surface(
                        onClick = { inspectedVehicle = spec },
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) TwilightCard else TwilightDeep,
                        modifier = Modifier
                            .width(136.dp)
                            .border(
                                width = if (active) 2.dp else 1.dp,
                                color = if (active) NeonCoral else TwilightOutline,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .testTag("garage_car_${spec.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(spec.defaultColor)
                                )
                                Icon(
                                    imageVector = when {
                                        spec.id == progress.selectedVehicleId -> Icons.Rounded.Check
                                        unlocked -> Icons.Rounded.Build
                                        else -> Icons.Rounded.Lock
                                    },
                                    contentDescription = null,
                                    tint = if (unlocked) PalmEmerald else SunsetAmber,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = spec.name,
                                color = IvoryLight,
                                style = MaterialTheme.typography.titleMedium,
                                fontSize = 12.sp
                            )
                            Text(
                                text = if (unlocked) "OWNED" else "$${formatCash(spec.unlockCost)}",
                                color = if (unlocked) PalmEmerald else SunsetAmber,
                                fontFamily = MonoFontFamily,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }

            // Paint Swatches row
            Column(
                modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "FINISH • ${paintSwatch.name.uppercase()}",
                    color = MistLavender,
                    fontFamily = MonoFontFamily,
                    fontSize = 11.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PaintSwatches.forEachIndexed { idx, sw ->
                        val selected = idx == progress.selectedPaintIndex
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { onSelectPaint(idx) }
                                .testTag("garage_paint_$idx"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(sw.body)
                                    .border(
                                        if (selected) 3.dp else 1.dp,
                                        if (selected) IvoryLight else Color.Black.copy(alpha = 0.4f),
                                        CircleShape
                                    )
                            )
                        }
                    }
                }
            }

            // Select / Buy / Roll Out button
            Button(
                onClick = {
                    if (isSelected) {
                        onDriveOut()
                    } else {
                        onSelectOrBuyVehicle(inspectedVehicle)
                    }
                },
                enabled = isUnlocked || progress.cash >= inspectedVehicle.unlockCost,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isSelected) PalmEmerald else NeonCoral,
                    contentColor = if (isSelected) TwilightNight else IvoryLight
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .height(54.dp)
                    .testTag("garage_primary_button")
            ) {
                Text(
                    text = when {
                        isSelected -> "ROLL OUT"
                        isUnlocked -> "EQUIP ${inspectedVehicle.name}"
                        else -> "BUY FOR $${formatCash(inspectedVehicle.unlockCost)}"
                    },
                    fontFamily = DisplayFontFamily,
                    fontSize = 16.sp,
                    letterSpacing = 1.sp
                )
            }

            // 4 Performance Upgrade Cards
            Column(
                modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "PERFORMANCE TUNING",
                    color = MistLavender,
                    fontFamily = MonoFontFamily,
                    fontSize = 11.sp
                )
                UpgradeRow("TOP SPEED", progress.speedLevel, Icons.Rounded.Speed, NeonCoral, progress) {
                    onBuyUpgrade(UpgradeType.SPEED)
                }
                UpgradeRow("DRIFT GRIP", progress.handlingLevel, Icons.Rounded.Tune, ElectricTurquoise, progress) {
                    onBuyUpgrade(UpgradeType.HANDLING)
                }
                UpgradeRow("CHASSIS", progress.armorLevel, Icons.Rounded.Shield, PalmEmerald, progress) {
                    onBuyUpgrade(UpgradeType.ARMOR)
                }
                UpgradeRow("NITRO CELL", progress.nitroLevel, Icons.Rounded.Bolt, SunsetAmber, progress) {
                    onBuyUpgrade(UpgradeType.NITRO)
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun UpgradeRow(
    label: String,
    level: Int,
    icon: ImageVector,
    color: Color,
    progress: PersistentProgress,
    onUpgrade: () -> Unit
) {
    val cost = progress.upgradeCost(level)
    val maxed = level >= 4
    val canAfford = !maxed && progress.cash >= cost
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = TwilightCard,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, TwilightOutline, RoundedCornerShape(14.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(label, color = IvoryLight, style = MaterialTheme.typography.titleMedium, fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        repeat(4) { i ->
                            Box(
                                modifier = Modifier
                                    .width(24.dp)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(if (i < level) color else Color.White.copy(alpha = 0.14f))
                            )
                        }
                    }
                }
            }

            Button(
                onClick = onUpgrade,
                enabled = canAfford,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = color,
                    contentColor = TwilightNight
                ),
                modifier = Modifier.height(48.dp)
            ) {
                Text(
                    text = if (maxed) "MAX" else "$$cost",
                    fontFamily = DisplayFontFamily,
                    fontSize = 12.sp
                )
            }
        }
    }
}
