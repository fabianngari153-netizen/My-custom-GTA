package com.example.game.render

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.game.engine.GameEngine
import com.example.game.world.SolanaCityMap
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AsphaltRoad
import com.example.ui.theme.ElectricTurquoise
import com.example.ui.theme.IvoryLight
import com.example.ui.theme.NeonCoral
import com.example.ui.theme.OceanMid
import com.example.ui.theme.PalmEmerald
import com.example.ui.theme.ParkGrass
import com.example.ui.theme.PatrolBlue
import com.example.ui.theme.TwilightNight

@Composable
fun MinimapRadar(
    engine: GameEngine,
    frameTick: Long,
    contentDescriptionText: String,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .size(104.dp)
            .clip(shape)
            .background(TwilightNight.copy(alpha = 0.88f))
            .border(1.5.dp, ElectricTurquoise.copy(alpha = 0.65f), shape)
            .semantics { contentDescription = contentDescriptionText }
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            // Observe frameTick to refresh radar every frame cleanly
            val tick = frameTick
            val sx = size.width / SolanaCityMap.WORLD_SIZE
            val sy = size.height / SolanaCityMap.WORLD_SIZE

            // Land base
            drawRect(Color(0xFF282342))

            // Ocean & Marina cove
            drawRect(
                OceanMid,
                Offset(SolanaCityMap.OCEAN_X * sx, 0f),
                Size((SolanaCityMap.WORLD_SIZE - SolanaCityMap.OCEAN_X) * sx, size.height)
            )
            val m = SolanaCityMap.marinaWaterRect
            drawRect(OceanMid, Offset(m.x * sx, m.y * sy), Size(m.w * sx, m.h * sy))

            // Park
            val p = SolanaCityMap.parkRect
            drawRect(ParkGrass, Offset(p.x * sx, p.y * sy), Size(p.w * sx, p.h * sy))

            // Roads
            for (r in SolanaCityMap.roads) {
                drawRect(
                    AsphaltRoad.copy(alpha = 0.95f),
                    Offset(r.rect.x * sx, r.rect.y * sy),
                    Size(r.rect.w * sx, r.rect.h * sy)
                )
            }

            // Repair bays
            for (bay in SolanaCityMap.repairBays) {
                drawCircle(PalmEmerald, 2.8f, Offset(bay.x * sx, bay.y * sy))
            }

            // Speed traps
            for (trap in SolanaCityMap.speedTraps) {
                drawCircle(Color(0xFFFFB830), 2f, Offset(trap.x * sx, trap.y * sy))
            }

            // Job target / GPS pulsing beacon
            engine.activeJobTarget()?.let { (tx, ty) ->
                drawLine(
                    ElectricTurquoise.copy(alpha = 0.55f),
                    Offset(engine.playerX * sx, engine.playerY * sy),
                    Offset(tx * sx, ty * sy),
                    1.5f
                )
                val pulse = ((tick % 30L) / 30f)
                drawCircle(
                    NeonCoral.copy(alpha = 1f - pulse),
                    radius = 4f + pulse * 8f,
                    center = Offset(tx * sx, ty * sy),
                    style = Stroke(width = 2f)
                )
                drawCircle(NeonCoral, 3.6f, Offset(tx * sx, ty * sy))
            }

            // Patrol blips (flash red/blue)
            val flashRed = ((tick / 8L) % 2L == 0L)
            for (v in engine.vehicles) {
                if (v.isPatrol) {
                    drawCircle(
                        if (flashRed) AlertRed else PatrolBlue,
                        radius = 3.2f,
                        center = Offset(v.x * sx, v.y * sy)
                    )
                }
            }

            // Helicopter blip
            if (engine.heli.active) {
                drawCircle(IvoryLight, 4.5f, Offset(engine.heli.x * sx, engine.heli.y * sy), style = Stroke(1.5f))
                drawCircle(if (flashRed) AlertRed else PatrolBlue, 2.4f, Offset(engine.heli.x * sx, engine.heli.y * sy))
            }

            // Player directional arrow
            val px = engine.playerX * sx
            val py = engine.playerY * sy
            rotate(degrees = Math.toDegrees(engine.playerAngle.toDouble()).toFloat(), pivot = Offset(px, py)) {
                val arrow = Path().apply {
                    moveTo(px + 6f, py)
                    lineTo(px - 4.5f, py - 4.2f)
                    lineTo(px - 2.2f, py)
                    lineTo(px - 4.5f, py + 4.2f)
                    close()
                }
                drawPath(arrow, IvoryLight)
            }
        }
    }
}
