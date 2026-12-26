package com.example.game.render

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import com.example.game.engine.GameEngine
import com.example.game.model.Building
import com.example.game.model.DriverId
import com.example.game.model.NpcEntity
import com.example.game.model.NpcRole
import com.example.game.model.VehicleBodyStyle
import com.example.game.model.VehicleEntity
import com.example.game.model.VehicleSpec
import com.example.game.world.SolanaCityMap
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AsphaltRoad
import com.example.ui.theme.BeachSand
import com.example.ui.theme.BeachSandWet
import com.example.ui.theme.BoardwalkWood
import com.example.ui.theme.CrosswalkWhite
import com.example.ui.theme.ElectricTurquoise
import com.example.ui.theme.IvoryLight
import com.example.ui.theme.LaneYellow
import com.example.ui.theme.NeonCoral
import com.example.ui.theme.OceanDeep
import com.example.ui.theme.OceanMid
import com.example.ui.theme.OceanShallow
import com.example.ui.theme.PalmEmerald
import com.example.ui.theme.ParkGrass
import com.example.ui.theme.ParkGrassAlt
import com.example.ui.theme.PatrolBlue
import com.example.ui.theme.SidewalkCurb
import com.example.ui.theme.SidewalkLight
import com.example.ui.theme.SunsetAmber
import com.example.ui.theme.SurfFoam
import com.example.ui.theme.TwilightNight
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

private val floatingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    textAlign = Paint.Align.CENTER
    textSize = 26f
    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    setShadowLayer(7f, 0f, 3f, android.graphics.Color.BLACK)
}

private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    textAlign = Paint.Align.CENTER
    textSize = 17f
    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    color = android.graphics.Color.WHITE
}

private val dashEffect = PathEffect.dashPathEffect(floatArrayOf(34f, 28f), 0f)
private val gpsDashEffect = PathEffect.dashPathEffect(floatArrayOf(22f, 18f), 0f)

/** Radial 3D perspective projection matching the iconic elevated GTA skyline camera! */
private fun project3D(wx: Float, wy: Float, elevation: Float, camX: Float, camY: Float): Offset {
    val s = 1f + elevation
    return Offset(
        camX + (wx - camX) * s,
        camY + (wy - camY) * s
    )
}

fun DrawScope.renderSolanaWorld(engine: GameEngine) {
    val w = size.width
    val h = size.height
    val t = engine.worldTime
    val duskAmount = ((sin(engine.dayCyclePhase * 2f * PI.toFloat() - 0.8f) + 1f) * 0.5f).coerceIn(0f, 1f)

    val sx = if (engine.shakeMag > 0.2f) (Random.nextFloat() * 2f - 1f) * engine.shakeMag else 0f
    val sy = if (engine.shakeMag > 0.2f) (Random.nextFloat() * 2f - 1f) * engine.shakeMag else 0f

    drawRect(OceanDeep)

    withTransform({
        translate(left = w * 0.5f + sx, top = h * 0.5f + sy)
        scale(scaleX = engine.camZoom, scaleY = engine.camZoom, pivot = Offset.Zero)
        translate(left = -engine.camX, top = -engine.camY)
    }) {
        val camX = engine.camX
        val camY = engine.camY

        drawGroundAndWater(t)
        drawParkAndMarina(t)
        drawRoadsAndDetails()
        drawSkidMarks(engine)
        drawGpsRibbon(engine, t)
        drawRepairBays(t)
        drawSafehouseBeacon(t)
        drawStuntRamps(t)
        drawSpeedTraps(t)
        drawPickups(engine, t)
        drawJobBeacon(engine, t)

        // Ambient light pools from street lamps on dusk/night asphalt
        drawLampGroundPools(duskAmount)

        // Ground vehicles sorted by airborne height
        val sortedVehicles = engine.vehicles.sortedBy { it.z }
        for (v in sortedVehicles) {
            drawWorldVehicle3D(v, t, duskAmount, isPlayer = (v === engine.activeVehicle), camX = camX, camY = camY)
        }

        // Living citizens & police officers on foot
        for (npc in engine.npcs) {
            drawNpc3D(npc, camX, camY)
        }

        // Player on foot when outside vehicle
        if (engine.activeVehicle == null) {
            drawOnFootDriver3D(
                x = engine.playerX,
                y = engine.playerY,
                angle = engine.playerAngle,
                walkPhase = engine.playerWalkPhase,
                driver = engine.progress.selectedDriver,
                camX = camX,
                camY = camY
            )
        }

        // Speedboats in Marina & Ocean with 3D cabin lift
        drawBoats3D(t, camX, camY)

        // 3D Extruded Buildings (sorted far-to-near for true overlapping parallax!)
        drawBuildings3D(camX, camY, duskAmount, t)

        // 3D Street Lamps & Working Traffic Lights
        drawStreetLamps3D(camX, camY, duskAmount)
        drawTrafficLights3D(camX, camY, t)

        // 3D Beach umbrellas & swaying palm trees rising vertically
        drawUmbrellas3D(camX, camY)
        drawPalms3D(t, camX, camY)

        // EMP shockwaves & particles
        drawShockwaves(engine)
        drawParticles(engine)

        // Police Helicopter overhead with volumetric spotlight cone!
        if (engine.heli.active) {
            drawHelicopter3D(engine, camX, camY, t)
        }

        // Dynamic sunset/twilight ambient lighting wash
        val ambientColor = when {
            duskAmount < 0.45f -> Color(0xFFFF924C).copy(alpha = 0.08f)
            duskAmount < 0.78f -> Color(0xFFB54CFF).copy(alpha = 0.11f)
            else -> Color(0xFF0E0B29).copy(alpha = 0.25f)
        }
        drawRect(ambientColor, topLeft = Offset.Zero, size = Size(SolanaCityMap.WORLD_SIZE, SolanaCityMap.WORLD_SIZE))

        // Floating cash/stunt popups
        drawFloatingTexts(engine)

        // Objective directional arrow ring
        drawObjectivePointer(engine, t)
    }

    // Full-screen speed camera flash overlay
    if (engine.hudSnapshot.speedFlashAlpha > 0.01f) {
        drawRect(Color.White.copy(alpha = engine.hudSnapshot.speedFlashAlpha * 0.6f))
    }
}

private fun DrawScope.drawGroundAndWater(t: Float) {
    drawRect(SidewalkLight, Offset.Zero, Size(SolanaCityMap.OCEAN_X, SolanaCityMap.WORLD_SIZE))

    for (gx in 0..2400 step 200) {
        drawLine(SidewalkCurb.copy(alpha = 0.22f), Offset(gx.toFloat(), 0f), Offset(gx.toFloat(), SolanaCityMap.WORLD_SIZE), 2f)
    }
    for (gy in 0..3200 step 200) {
        drawLine(SidewalkCurb.copy(alpha = 0.22f), Offset(0f, gy.toFloat()), Offset(SolanaCityMap.OCEAN_X, gy.toFloat()), 2f)
    }

    drawRect(BoardwalkWood, Offset(SolanaCityMap.BOARDWALK_X, 0f), Size(SolanaCityMap.SAND_X - SolanaCityMap.BOARDWALK_X, SolanaCityMap.WORLD_SIZE))
    for (by in 0..3200 step 24) {
        drawLine(Color(0xFF8F653E).copy(alpha = 0.45f), Offset(SolanaCityMap.BOARDWALK_X, by.toFloat()), Offset(SolanaCityMap.SAND_X, by.toFloat()), 2f)
    }

    drawRect(BeachSand, Offset(SolanaCityMap.SAND_X, 0f), Size(SolanaCityMap.OCEAN_X - SolanaCityMap.SAND_X, SolanaCityMap.WORLD_SIZE))
    drawRect(BeachSandWet, Offset(SolanaCityMap.OCEAN_X - 42f, 0f), Size(48f, SolanaCityMap.WORLD_SIZE))

    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(OceanShallow, OceanMid, OceanDeep),
            startX = SolanaCityMap.OCEAN_X,
            endX = SolanaCityMap.WORLD_SIZE
        ),
        topLeft = Offset(SolanaCityMap.OCEAN_X, 0f),
        size = Size(SolanaCityMap.WORLD_SIZE - SolanaCityMap.OCEAN_X, SolanaCityMap.WORLD_SIZE)
    )

    val foamPath = Path()
    val waveShift = sin(t * 2.1f) * 14f
    foamPath.moveTo(SolanaCityMap.OCEAN_X + waveShift, 0f)
    for (wy in 0..3200 step 80) {
        val ox = SolanaCityMap.OCEAN_X + waveShift + sin(wy * 0.015f + t * 2.4f) * 16f
        foamPath.lineTo(ox, wy.toFloat())
    }
    drawPath(foamPath, SurfFoam.copy(alpha = 0.72f), style = Stroke(width = 14f, cap = StrokeCap.Round))

    val crestShift = sin(t * 1.4f + 1.8f) * 18f
    for (wy in 40..3200 step 180) {
        drawLine(
            Color.White.copy(alpha = 0.25f),
            Offset(SolanaCityMap.OCEAN_X + 110f + crestShift, wy.toFloat()),
            Offset(SolanaCityMap.OCEAN_X + 135f + crestShift, wy + 78f),
            6f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawParkAndMarina(t: Float) {
    val p = SolanaCityMap.parkRect
    drawRoundRect(ParkGrass, Offset(p.x, p.y), Size(p.w, p.h), CornerRadius(24f, 24f))
    drawRoundRect(ParkGrassAlt, Offset(p.x + 28f, p.y + 28f), Size(p.w - 56f, p.h - 56f), CornerRadius(20f, 20f))
    drawRect(SidewalkLight, Offset(p.cx - 26f, p.y), Size(52f, p.h))
    drawRect(SidewalkLight, Offset(p.x, p.cy - 26f), Size(p.w, 52f))

    drawCircle(SidewalkCurb, SolanaCityMap.fountainRadius + 14f, Offset(SolanaCityMap.fountainX, SolanaCityMap.fountainY))
    drawCircle(OceanMid, SolanaCityMap.fountainRadius, Offset(SolanaCityMap.fountainX, SolanaCityMap.fountainY))
    val rippleR = 16f + ((t * 28f) % 42f)
    drawCircle(
        SurfFoam.copy(alpha = (1f - rippleR / 62f).coerceIn(0f, 0.7f)),
        rippleR,
        Offset(SolanaCityMap.fountainX, SolanaCityMap.fountainY),
        style = Stroke(width = 4f)
    )
    drawCircle(IvoryLight, 12f, Offset(SolanaCityMap.fountainX, SolanaCityMap.fountainY))

    val m = SolanaCityMap.marinaWaterRect
    drawRect(
        brush = Brush.verticalGradient(listOf(OceanShallow, OceanMid, OceanDeep), startY = m.y, endY = m.bottom),
        topLeft = Offset(m.x, m.y),
        size = Size(m.w, m.h)
    )
    drawRect(SidewalkCurb, Offset(m.x, m.y - 12f), Size(m.w + 12f, 16f))
    drawRect(SidewalkCurb, Offset(m.right, m.y - 12f), Size(16f, m.h + 12f))

    for (pier in SolanaCityMap.piers) {
        drawRoundRect(Color(0xFF423020).copy(alpha = 0.4f), Offset(pier.x + 8f, pier.y + 8f), Size(pier.w, pier.h), CornerRadius(6f, 6f))
        drawRoundRect(BoardwalkWood, Offset(pier.x, pier.y), Size(pier.w, pier.h), CornerRadius(6f, 6f))
        for (py in pier.y.toInt() + 14 until pier.bottom.toInt() step 22) {
            drawLine(Color(0xFF7D5836), Offset(pier.x + 3f, py.toFloat()), Offset(pier.right - 3f, py.toFloat()), 2.5f)
        }
    }
}

private fun DrawScope.drawRoadsAndDetails() {
    for (r in SolanaCityMap.roads) {
        drawRect(SidewalkCurb, Offset(r.rect.x - 8f, r.rect.y - 8f), Size(r.rect.w + 16f, r.rect.h + 16f))
    }
    for (r in SolanaCityMap.roads) {
        drawRect(AsphaltRoad, Offset(r.rect.x, r.rect.y), Size(r.rect.w, r.rect.h))
    }
    for (r in SolanaCityMap.roads) {
        if (r.vertical) {
            drawLine(
                color = if (r.isBoulevard) SunsetAmber else LaneYellow.copy(alpha = 0.85f),
                start = Offset(r.rect.cx, r.rect.top + 30f),
                end = Offset(r.rect.cx, r.rect.bottom - 30f),
                strokeWidth = if (r.isBoulevard) 5f else 4f,
                pathEffect = dashEffect
            )
        } else {
            drawLine(
                color = if (r.isBoulevard) SunsetAmber else LaneYellow.copy(alpha = 0.85f),
                start = Offset(r.rect.left + 30f, r.rect.cy),
                end = Offset(r.rect.right - 30f, r.rect.cy),
                strokeWidth = if (r.isBoulevard) 5f else 4f,
                pathEffect = dashEffect
            )
        }
    }
    for (vx in SolanaCityMap.verticalRoadCenters) {
        for (hy in SolanaCityMap.horizontalRoadCenters) {
            if (hy == 2820f && vx < 880f) continue
            for (s in -42..42 step 18) {
                drawRect(CrosswalkWhite.copy(alpha = 0.55f), Offset(vx + s - 4f, hy - 82f), Size(8f, 18f))
                drawRect(CrosswalkWhite.copy(alpha = 0.55f), Offset(vx + s - 4f, hy + 64f), Size(8f, 18f))
            }
        }
    }
}

private fun DrawScope.drawSkidMarks(engine: GameEngine) {
    for (s in engine.skidMarks) {
        if (!s.active) continue
        drawLine(
            color = if (s.isNitro) ElectricTurquoise.copy(alpha = s.alpha) else Color(0xFF0E0F18).copy(alpha = s.alpha),
            start = Offset(s.x1, s.y1),
            end = Offset(s.x2, s.y2),
            strokeWidth = if (s.isNitro) 6f else 5f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawGpsRibbon(engine: GameEngine, t: Float) {
    val target = engine.activeJobTarget() ?: return
    val p1 = Offset(engine.playerX, engine.playerY)
    val p2 = Offset(target.first, target.second)
    drawLine(
        color = ElectricTurquoise.copy(alpha = 0.35f),
        start = p1,
        end = p2,
        strokeWidth = 10f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(24f, 20f), -t * 70f),
        cap = StrokeCap.Round
    )
    drawLine(
        color = IvoryLight.copy(alpha = 0.72f),
        start = p1,
        end = p2,
        strokeWidth = 3f,
        pathEffect = gpsDashEffect,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawRepairBays(t: Float) {
    val pulse = (sin(t * 3.8f) + 1f) * 0.5f
    for (bay in SolanaCityMap.repairBays) {
        drawCircle(PalmEmerald.copy(alpha = 0.14f + pulse * 0.1f), bay.radius + pulse * 10f, Offset(bay.x, bay.y))
        drawCircle(
            PalmEmerald.copy(alpha = 0.85f),
            bay.radius - 10f,
            Offset(bay.x, bay.y),
            style = Stroke(width = 4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f), t * 18f))
        )
        rotate(degrees = 45f, pivot = Offset(bay.x, bay.y)) {
            drawRoundRect(IvoryLight, Offset(bay.x - 18f, bay.y - 5f), Size(36f, 10f), CornerRadius(4f, 4f))
        }
        drawContext.canvas.nativeCanvas.drawText("FIX", bay.x, bay.y + 34f, labelPaint)
    }
}

private fun DrawScope.drawSafehouseBeacon(t: Float) {
    val sh = SolanaCityMap.safehouse
    val pulse = (sin(t * 2.5f) + 1f) * 0.5f
    drawCircle(ElectricTurquoise.copy(alpha = 0.12f + pulse * 0.08f), 48f, Offset(sh.x, sh.y))
    drawCircle(ElectricTurquoise, 34f, Offset(sh.x, sh.y), style = Stroke(width = 3f))
    drawContext.canvas.nativeCanvas.drawText("HOME", sh.x, sh.y + 6f, labelPaint)
}

private fun DrawScope.drawStuntRamps(t: Float) {
    val glow = (sin(t * 5f) + 1f) * 0.5f
    for (ramp in SolanaCityMap.stuntRamps) {
        withTransform({
            translate(ramp.x, ramp.y)
            rotate(degrees = Math.toDegrees(ramp.angle.toDouble()).toFloat(), pivot = Offset.Zero)
        }) {
            drawRoundRect(Color(0xFF3E3122), Offset(-ramp.length * 0.5f, -ramp.width * 0.5f), Size(ramp.length, ramp.width), CornerRadius(8f, 8f))
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(SunsetAmber.copy(alpha = 0.35f), SunsetAmber)),
                topLeft = Offset(-ramp.length * 0.45f, -ramp.width * 0.44f),
                size = Size(ramp.length * 0.9f, ramp.width * 0.88f),
                cornerRadius = CornerRadius(6f, 6f)
            )
            for (c in -1..1) {
                val ox = c * 20f + glow * 4f
                val path = Path().apply {
                    moveTo(ox - 8f, -16f); lineTo(ox + 8f, 0f); lineTo(ox - 8f, 16f)
                }
                drawPath(path, TwilightNight.copy(alpha = 0.85f), style = Stroke(width = 5f, cap = StrokeCap.Round))
            }
        }
    }
}

private fun DrawScope.drawSpeedTraps(t: Float) {
    val blink = ((t * 4f).toInt() % 2 == 0)
    for (trap in SolanaCityMap.speedTraps) {
        drawCircle(SunsetAmber.copy(alpha = 0.14f), 42f, Offset(trap.x, trap.y))
        drawCircle(if (blink) SunsetAmber else NeonCoral, 36f, Offset(trap.x, trap.y), style = Stroke(width = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 12f), 0f)))
        drawContext.canvas.nativeCanvas.drawText("${trap.minMph}+", trap.x, trap.y + 6f, labelPaint)
    }
}

private fun DrawScope.drawPickups(engine: GameEngine, t: Float) {
    val bob = sin(t * 4.2f) * 4f
    for (p in engine.pickups) {
        if (!p.active) continue
        val col = if (p.isTurbo) ElectricTurquoise else SunsetAmber
        drawCircle(col.copy(alpha = 0.24f), 26f + bob * 0.7f, Offset(p.x, p.y))
        drawCircle(TwilightNight.copy(alpha = 0.85f), 16f, Offset(p.x, p.y + bob))
        drawCircle(col, 16f, Offset(p.x, p.y + bob), style = Stroke(width = 3.5f))
        if (p.isTurbo) {
            val bolt = Path().apply {
                moveTo(p.x + 2f, p.y + bob - 9f)
                lineTo(p.x - 5f, p.y + bob + 1f)
                lineTo(p.x + 1f, p.y + bob + 1f)
                lineTo(p.x - 2f, p.y + bob + 9f)
            }
            drawPath(bolt, ElectricTurquoise, style = Stroke(width = 3f, cap = StrokeCap.Round))
        } else {
            drawContext.canvas.nativeCanvas.drawText("$", p.x, p.y + bob + 7f, labelPaint)
        }
    }
}

private fun DrawScope.drawJobBeacon(engine: GameEngine, t: Float) {
    val target = engine.activeJobTarget() ?: return
    val (tx, ty) = target
    val pulse = (t * 1.6f) % 1f
    drawCircle(NeonCoral.copy(alpha = (1f - pulse) * 0.8f), 28f + pulse * 68f, Offset(tx, ty), style = Stroke(width = 5f))
    drawCircle(NeonCoral.copy(alpha = 0.22f), 58f, Offset(tx, ty))
    drawCircle(IvoryLight, 14f, Offset(tx, ty))
    drawCircle(NeonCoral, 14f, Offset(tx, ty), style = Stroke(width = 4f))
}

private fun DrawScope.drawLampGroundPools(duskAmount: Float) {
    if (duskAmount < 0.28f) return
    val a = ((duskAmount - 0.28f) * 0.42f).coerceIn(0f, 0.26f)
    for (lamp in SolanaCityMap.streetLamps) {
        val c = if (lamp.warm) Color(0xFFFFCA68) else ElectricTurquoise
        drawCircle(
            brush = Brush.radialGradient(listOf(c.copy(alpha = a), Color.Transparent), Offset(lamp.x, lamp.y), 95f),
            radius = 95f,
            center = Offset(lamp.x, lamp.y)
        )
    }
}

/** Multi-layer 3D extruded vehicle with volumetric roof parallax, turning wheels, and metallic sheen! */
private fun DrawScope.drawWorldVehicle3D(
    v: VehicleEntity,
    t: Float,
    duskAmount: Float,
    isPlayer: Boolean,
    camX: Float,
    camY: Float
) {
    val airElev = v.z * 0.0022f
    val shadowOff = 8f + v.z * 0.6f

    // Headlight cones
    if (duskAmount > 0.3f && !v.isTraffic || isPlayer) {
        withTransform({
            translate(v.x, v.y)
            rotate(degrees = Math.toDegrees(v.angle.toDouble()).toFloat(), pivot = Offset.Zero)
        }) {
            val coneAlpha = (duskAmount * 0.3f).coerceIn(0.1f, 0.34f)
            val lCone = Path().apply {
                moveTo(v.spec.length * 0.48f, -v.spec.width * 0.3f)
                lineTo(v.spec.length * 0.48f + 175f, -v.spec.width * 1.4f)
                lineTo(v.spec.length * 0.48f + 175f, v.spec.width * 1.4f)
                lineTo(v.spec.length * 0.48f, v.spec.width * 0.3f)
                close()
            }
            drawPath(
                lCone,
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFFFFF4C2).copy(alpha = coneAlpha), Color.Transparent),
                    startX = v.spec.length * 0.48f,
                    endX = v.spec.length * 0.48f + 175f
                )
            )
        }
    }

    // Layer 0: Ground AO Shadow
    withTransform({
        translate(v.x + shadowOff, v.y + shadowOff)
        rotate(degrees = Math.toDegrees(v.angle.toDouble()).toFloat(), pivot = Offset.Zero)
    }) {
        drawRoundRect(
            color = Color.Black.copy(alpha = (0.4f - v.z * 0.002f).coerceAtLeast(0.14f)),
            topLeft = Offset(-v.spec.length * 0.52f, -v.spec.width * 0.52f),
            size = Size(v.spec.length * 1.04f, v.spec.width * 1.04f),
            cornerRadius = CornerRadius(11f, 11f)
        )
    }

    // Layer 1 & 2: Lower Chassis projected by air elevation
    val bodyPos = project3D(v.x, v.y, airElev, camX, camY)
    val zScale = 1f + v.z * 0.0045f
    val bodyColor = if (v.stunnedTimer > 0f && ((t * 14f).toInt() % 2 == 0)) ElectricTurquoise else v.bodyColor
    val sideColor = darken(bodyColor, 0.72f)

    withTransform({
        translate(bodyPos.x, bodyPos.y)
        scale(zScale, zScale, pivot = Offset.Zero)
        rotate(degrees = Math.toDegrees(v.angle.toDouble()).toFloat(), pivot = Offset.Zero)
    }) {
        drawCarModel(
            spec = v.spec,
            bodyColor = bodyColor,
            stripeColor = v.stripeColor,
            braking = v.drifting,
            sirenPhase = -1f
        )
    }

    // Layer 3: Extruded 3D Upper Cabin / Roof lifted radially outward from camera!
    val cabinHeight = if (v.spec.style == VehicleBodyStyle.SUV) 0.044f else 0.032f
    val roofPos = project3D(v.x, v.y, airElev + cabinHeight, camX, camY)
    withTransform({
        translate(roofPos.x, roofPos.y)
        scale(zScale * 0.96f, zScale * 0.96f, pivot = Offset.Zero)
        rotate(degrees = Math.toDegrees(v.angle.toDouble()).toFloat(), pivot = Offset.Zero)
    }) {
        val hl = v.spec.length * 0.5f
        val hw = v.spec.width * 0.5f
        if (v.spec.style != VehicleBodyStyle.CONVERTIBLE) {
            // Side bevel rim
            drawRoundRect(sideColor, Offset(-hl * 0.44f, -hw + 5f), Size(v.spec.length * 0.48f, v.spec.width - 10f), CornerRadius(6f, 6f))
            // Roof top highlight
            drawRoundRect(
                color = if (v.spec.style == VehicleBodyStyle.PATROL) IvoryLight else bodyColor,
                topLeft = Offset(-hl * 0.4f, -hw + 6.5f),
                size = Size(v.spec.length * 0.42f, v.spec.width - 13f),
                cornerRadius = CornerRadius(5f, 5f)
            )
            // Specular metallic sheen band
            drawRoundRect(
                Color.White.copy(alpha = 0.24f),
                Offset(-hl * 0.34f, -hw + 8f),
                Size(v.spec.length * 0.32f, (v.spec.width - 16f) * 0.38f),
                CornerRadius(3f, 3f)
            )
        }
        // Patrol flashing 3D roof lightbar
        if (v.isPatrol) {
            val redOn = ((t * 9f).toInt() % 2 == 0)
            drawRoundRect(if (redOn) AlertRed else Color(0xFF441118), Offset(-4f, -hw + 8f), Size(9f, 10f), CornerRadius(2f, 2f))
            drawRoundRect(if (!redOn) PatrolBlue else Color(0xFF102A54), Offset(-4f, hw - 18f), Size(9f, 10f), CornerRadius(2f, 2f))
            drawCircle(
                if (redOn) AlertRed.copy(alpha = 0.4f) else PatrolBlue.copy(alpha = 0.4f),
                32f,
                Offset(0f, if (redOn) -hw + 13f else hw - 13f)
            )
        }
    }
}

/** Shared high-craft top-down car renderer used in both Game World and Garage Preview! */
fun DrawScope.drawCarModel(
    spec: VehicleSpec,
    bodyColor: Color,
    stripeColor: Color,
    braking: Boolean = false,
    sirenPhase: Float = -1f
) {
    val l = spec.length
    val w = spec.width
    val hl = l * 0.5f
    val hw = w * 0.5f

    val wheelW = 14f
    val wheelH = 6f
    val wx = hl * 0.56f
    val wy = hw - 2f
    drawRoundRect(Color(0xFF14151E), Offset(wx - wheelW / 2, -wy - 2f), Size(wheelW, wheelH), CornerRadius(2f, 2f))
    drawRoundRect(Color(0xFF14151E), Offset(wx - wheelW / 2, wy - 4f), Size(wheelW, wheelH), CornerRadius(2f, 2f))
    drawRoundRect(Color(0xFF14151E), Offset(-wx - wheelW / 2, -wy - 2f), Size(wheelW, wheelH), CornerRadius(2f, 2f))
    drawRoundRect(Color(0xFF14151E), Offset(-wx - wheelW / 2, wy - 4f), Size(wheelW, wheelH), CornerRadius(2f, 2f))

    val corner = when (spec.style) {
        VehicleBodyStyle.SUV -> 7f
        VehicleBodyStyle.HYPER -> 14f
        else -> 11f
    }
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(lighten(bodyColor, 1.15f), bodyColor, darken(bodyColor, 0.78f)), -hw, hw),
        topLeft = Offset(-hl, -hw),
        size = Size(l, w),
        cornerRadius = CornerRadius(corner, corner)
    )
    drawRoundRect(Color.Black.copy(alpha = 0.3f), Offset(-hl, -hw), Size(l, w), CornerRadius(corner, corner), style = Stroke(2f))

    if (spec.style == VehicleBodyStyle.PATROL) {
        drawRect(IvoryLight, Offset(-hl * 0.38f, -hw + 2f), Size(l * 0.48f, w - 4f))
    } else if (spec.style == VehicleBodyStyle.COUPE || spec.style == VehicleBodyStyle.HYPER) {
        drawRect(stripeColor.copy(alpha = 0.85f), Offset(-hl + 4f, -3.5f), Size(l - 8f, 7f))
    }

    drawRoundRect(Color(0xFF132238), Offset(hl * 0.08f, -hw + 5f), Size(l * 0.22f, w - 10f), CornerRadius(4f, 4f))
    if (spec.style == VehicleBodyStyle.CONVERTIBLE) {
        drawRoundRect(Color(0xFF3E2C22), Offset(-hl * 0.48f, -hw + 6f), Size(l * 0.42f, w - 12f), CornerRadius(5f, 5f))
        drawRoundRect(Color(0xFFCFA580), Offset(-hl * 0.32f, -hw + 9f), Size(l * 0.16f, w - 18f), CornerRadius(3f, 3f))
    } else {
        drawRoundRect(Color(0xFF1A2D46), Offset(-hl * 0.56f, -hw + 6f), Size(l * 0.16f, w - 12f), CornerRadius(3f, 3f))
    }

    if (spec.style == VehicleBodyStyle.HYPER) {
        drawRoundRect(Color(0xFF16132E), Offset(-hl + 2f, -hw + 2f), Size(8f, w - 4f), CornerRadius(2f, 2f))
    }

    drawRoundRect(Color(0xFFFFF6C7), Offset(hl - 5f, -hw + 4f), Size(5f, 8f), CornerRadius(2f, 2f))
    drawRoundRect(Color(0xFFFFF6C7), Offset(hl - 5f, hw - 12f), Size(5f, 8f), CornerRadius(2f, 2f))

    val tailColor = if (braking) Color(0xFFFF2945) else Color(0xFFB31A2D)
    drawRoundRect(tailColor, Offset(-hl, -hw + 4f), Size(4f, 8f), CornerRadius(1.5f, 1.5f))
    drawRoundRect(tailColor, Offset(-hl, hw - 12f), Size(4f, 8f), CornerRadius(1.5f, 1.5f))

    if (sirenPhase >= 0f) {
        val redOn = ((sirenPhase * 9f).toInt() % 2 == 0)
        drawRoundRect(if (redOn) AlertRed else Color(0xFF55111A), Offset(-4f, -hw + 7f), Size(8f, 10f), CornerRadius(2f, 2f))
        drawRoundRect(if (!redOn) PatrolBlue else Color(0xFF123060), Offset(-4f, hw - 17f), Size(8f, 10f), CornerRadius(2f, 2f))
    }
}

private fun DrawScope.drawNpc3D(npc: NpcEntity, camX: Float, camY: Float) {
    val swing = sin(npc.walkPhase) * 5.5f
    val headPos = project3D(npc.x, npc.y, 0.022f, camX, camY)
    drawCircle(Color.Black.copy(alpha = 0.28f), 11f, Offset(npc.x + 5f, npc.y + 5f))

    withTransform({
        translate(npc.x, npc.y)
        rotate(degrees = Math.toDegrees(npc.angle.toDouble()).toFloat(), pivot = Offset.Zero)
    }) {
        // Stepping legs
        drawCircle(Color(0xFF232534), 4.5f, Offset(swing * 0.7f, -5f))
        drawCircle(Color(0xFF232534), 4.5f, Offset(-swing * 0.7f, 5f))
        // Shoulders & swinging arms
        drawRoundRect(npc.shirtColor, Offset(-6f - swing * 0.4f, -13f), Size(11f, 7f), CornerRadius(3f, 3f))
        drawRoundRect(npc.shirtColor, Offset(-6f + swing * 0.4f, 6f), Size(11f, 7f), CornerRadius(3f, 3f))
        // Torso
        drawRoundRect(npc.shirtColor, Offset(-7f, -9f), Size(14f, 18f), CornerRadius(5f, 5f))
    }
    // 3D Elevated Head
    withTransform({
        translate(headPos.x, headPos.y)
        rotate(degrees = Math.toDegrees(npc.angle.toDouble()).toFloat(), pivot = Offset.Zero)
    }) {
        drawCircle(npc.skinColor, 7.5f, Offset(1f, 0f))
        if (npc.role == NpcRole.OFFICER) {
            drawCircle(Color(0xFF152A4A), 8f, Offset(-1f, 0f))
            drawRect(Color(0xFF0A1424), Offset(4f, -5.5f), Size(4f, 11f))
            drawCircle(SunsetAmber, 2f, Offset(5.5f, 0f))
        } else {
            drawCircle(npc.hairColor, 6.8f, Offset(-2f, 0f))
        }
    }
}

private fun DrawScope.drawOnFootDriver3D(
    x: Float,
    y: Float,
    angle: Float,
    walkPhase: Float,
    driver: DriverId,
    camX: Float,
    camY: Float
) {
    val swing = sin(walkPhase) * 6.5f
    val headPos = project3D(x, y, 0.026f, camX, camY)
    drawCircle(Color.Black.copy(alpha = 0.34f), 14f, Offset(x + 6f, y + 6f))
    // Selection halo underfoot for instant readability
    drawCircle(driver.accent.copy(alpha = 0.35f), 22f, Offset(x, y), style = Stroke(width = 2.5f))

    withTransform({
        translate(x, y)
        rotate(degrees = Math.toDegrees(angle.toDouble()).toFloat(), pivot = Offset.Zero)
    }) {
        drawRoundRect(driver.jacketColor, Offset(-6f - swing * 0.4f, -15f), Size(14f, 9f), CornerRadius(4f, 4f))
        drawRoundRect(driver.jacketColor, Offset(-6f + swing * 0.4f, 6f), Size(14f, 9f), CornerRadius(4f, 4f))
        drawRoundRect(driver.accent, Offset(-8f, -10f), Size(16f, 20f), CornerRadius(6f, 6f))
    }
    withTransform({
        translate(headPos.x, headPos.y)
        rotate(degrees = Math.toDegrees(angle.toDouble()).toFloat(), pivot = Offset.Zero)
    }) {
        drawCircle(Color(0xFFD69F7E), 9.5f, Offset(2f, 0f))
        drawCircle(Color(0xFF231B1A), 9f, Offset(-2f, 0f))
        drawRect(Color(0xFF10131C), Offset(7f, -5.5f), Size(3.5f, 11f))
    }
}

/** TRUE 3D Perspective Extruded Skyscrapers & Art Deco Hotels! */
private fun DrawScope.drawBuildings3D(camX: Float, camY: Float, duskAmount: Float, t: Float) {
    val neonAlpha = (0.4f + duskAmount * 0.6f + sin(t * 2.8f) * 0.08f).coerceIn(0f, 1f)
    // Sort farthest to closest so taller buildings properly occlude behind them
    val sorted = SolanaCityMap.buildings.sortedByDescending { b ->
        val dx = b.rect.cx - camX
        val dy = b.rect.cy - camY
        dx * dx + dy * dy
    }

    for (b in sorted) {
        val r = b.rect
        // Quick offscreen cull check for buttery 60 FPS
        if (abs(r.cx - camX) > 1250f || abs(r.cy - camY) > 1250f) continue

        val elev = 0.14f + b.heightFactor * 0.2f
        val bTL = Offset(r.left, r.top)
        val bTR = Offset(r.right, r.top)
        val bBR = Offset(r.right, r.bottom)
        val bBL = Offset(r.left, r.bottom)

        val rTL = project3D(r.left, r.top, elev, camX, camY)
        val rTR = project3D(r.right, r.top, elev, camX, camY)
        val rBR = project3D(r.right, r.bottom, elev, camX, camY)
        val rBL = project3D(r.left, r.bottom, elev, camX, camY)

        // Street-level ambient occlusion shadow
        drawRoundRect(
            color = TwilightNight.copy(alpha = 0.36f),
            topLeft = Offset(r.left + 16f * b.heightFactor, r.top + 16f * b.heightFactor),
            size = Size(r.w, r.h),
            cornerRadius = CornerRadius(10f, 10f)
        )

        // Draw visible extruded 3D side walls facing the camera
        if (camY < r.top) {
            drawWallQuad(bTL, bTR, rTR, rTL, darken(b.wallColor, 1.08f), duskAmount, b)
        }
        if (camY > r.bottom) {
            drawWallQuad(bBL, bBR, rBR, rBL, darken(b.wallColor, 0.72f), duskAmount, b)
        }
        if (camX < r.left) {
            drawWallQuad(bTL, bBL, rBL, rTL, darken(b.wallColor, 0.94f), duskAmount, b)
        }
        if (camX > r.right) {
            drawWallQuad(bTR, bBR, rBR, rTR, darken(b.wallColor, 0.8f), duskAmount, b)
        }

        // Elevated 3D Rooftop polygon
        val roofPath = Path().apply {
            moveTo(rTL.x, rTL.y); lineTo(rTR.x, rTR.y); lineTo(rBR.x, rBR.y); lineTo(rBL.x, rBL.y); close()
        }
        drawPath(roofPath, b.roofColor)
        drawPath(roofPath, darken(b.roofColor, 0.65f), style = Stroke(width = 3.5f))

        // Inner roof parapet inset
        val pTL = lerpOffset(rTL, rBR, 0.06f)
        val pTR = lerpOffset(rTR, rBL, 0.06f)
        val pBR = lerpOffset(rBR, rTL, 0.06f)
        val pBL = lerpOffset(rBL, rTR, 0.06f)
        val parapet = Path().apply {
            moveTo(pTL.x, pTL.y); lineTo(pTR.x, pTR.y); lineTo(pBR.x, pBR.y); lineTo(pBL.x, pBL.y); close()
        }
        if (b.hasNeonTrim) {
            drawPath(parapet, b.accentColor.copy(alpha = neonAlpha), style = Stroke(width = 4.5f))
        } else {
            drawPath(parapet, b.wallColor.copy(alpha = 0.45f), style = Stroke(width = 3f))
        }

        // Rooftop Pool projected onto the elevated roof
        val roofW = rTR.x - rTL.x
        val roofH = rBL.y - rTL.y
        if (b.hasPool && roofW > 110f && roofH > 110f) {
            val px = rTL.x + roofW * 0.16f
            val py = rTL.y + roofH * 0.18f
            val pw = roofW * 0.4f
            val ph = roofH * 0.3f
            drawRoundRect(IvoryLight.copy(alpha = 0.85f), Offset(px - 4f, py - 4f), Size(pw + 8f, ph + 8f), CornerRadius(6f, 6f))
            drawRoundRect(OceanShallow, Offset(px, py), Size(pw, ph), CornerRadius(4f, 4f))
        }
        // Rooftop Helipad
        if (b.hasHelipad && roofW > 100f) {
            val cx = (rTL.x + rBR.x) * 0.5f
            val cy = (rTL.y + rBR.y) * 0.5f
            val rad = minOf(roofW, roofH) * 0.25f
            drawCircle(TwilightNight.copy(alpha = 0.72f), rad, Offset(cx, cy))
            drawCircle(SunsetAmber, rad, Offset(cx, cy), style = Stroke(width = 4f))
            drawContext.canvas.nativeCanvas.drawText("H", cx, cy + 7f, labelPaint)
        }
    }
}

private fun DrawScope.drawWallQuad(
    b1: Offset,
    b2: Offset,
    r2: Offset,
    r1: Offset,
    color: Color,
    duskAmount: Float,
    b: Building
) {
    val wall = Path().apply {
        moveTo(b1.x, b1.y); lineTo(b2.x, b2.y); lineTo(r2.x, r2.y); lineTo(r1.x, r1.y); close()
    }
    drawPath(wall, color)
    drawPath(wall, Color.Black.copy(alpha = 0.22f), style = Stroke(width = 2f))

    // Draw realistic illuminated glass window bands on the 3D wall!
    val floors = (3 + (b.heightFactor * 3).toInt()).coerceIn(3, 6)
    val litAlpha = (0.28f + duskAmount * 0.58f).coerceIn(0.25f, 0.86f)
    val winColor = if (duskAmount > 0.45f) Color(0xFFFFE599).copy(alpha = litAlpha) else Color(0xFFA8DADC).copy(alpha = 0.55f)
    for (f in 1 until floors) {
        val frac = f.toFloat() / floors.toFloat()
        val left = lerpOffset(b1, r1, frac)
        val right = lerpOffset(b2, r2, frac)
        drawLine(
            color = winColor,
            start = lerpOffset(left, right, 0.08f),
            end = lerpOffset(left, right, 0.92f),
            strokeWidth = 5f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), f * 7f)
        )
    }
}

private fun DrawScope.drawStreetLamps3D(camX: Float, camY: Float, duskAmount: Float) {
    for (lamp in SolanaCityMap.streetLamps) {
        if (abs(lamp.x - camX) > 1050f || abs(lamp.y - camY) > 1050f) continue
        val top = project3D(lamp.x, lamp.y, 0.09f, camX, camY)
        drawLine(Color(0xFF474C63), Offset(lamp.x, lamp.y), top, strokeWidth = 4f, cap = StrokeCap.Round)
        val glowCol = if (lamp.warm) Color(0xFFFFDF8A) else ElectricTurquoise
        drawCircle(glowCol.copy(alpha = 0.3f + duskAmount * 0.45f), 11f, top)
        drawCircle(IvoryLight, 4.5f, top)
    }
}

private fun DrawScope.drawTrafficLights3D(camX: Float, camY: Float, t: Float) {
    for (node in SolanaCityMap.trafficLights) {
        if (abs(node.x - camX) > 950f || abs(node.y - camY) > 950f) continue
        val poleX = node.x + 76f
        val poleY = node.y + 76f
        val top = project3D(poleX, poleY, 0.075f, camX, camY)
        drawLine(Color(0xFF2B2E3D), Offset(poleX, poleY), top, strokeWidth = 5f, cap = StrokeCap.Round)
        val cycle = ((t + node.phaseOffset) % 8f)
        val activeColor = when {
            cycle < 4.5f -> PalmEmerald
            cycle < 5.6f -> SunsetAmber
            else -> AlertRed
        }
        drawCircle(Color(0xFF161822), 7f, top)
        drawCircle(activeColor, 4.5f, top)
    }
}

private fun DrawScope.drawBoats3D(t: Float, camX: Float, camY: Float) {
    for (boat in SolanaCityMap.boats) {
        val bob = sin(t * 2.2f + boat.phase) * 4f
        val by = boat.y + bob
        val cabinPos = project3D(boat.x, by, 0.03f, camX, camY)
        withTransform({
            translate(boat.x, by)
            rotate(degrees = Math.toDegrees(boat.angle.toDouble()).toFloat(), pivot = Offset.Zero)
        }) {
            val hl = boat.length * 0.5f
            val hw = boat.width * 0.5f
            drawOval(SurfFoam.copy(alpha = 0.28f), Offset(-hl - 8f, -hw - 6f), Size(boat.length + 14f, boat.width + 12f))
            val hull = Path().apply {
                moveTo(hl, 0f); lineTo(hl * 0.4f, -hw); lineTo(-hl, -hw * 0.85f); lineTo(-hl, hw * 0.85f); lineTo(hl * 0.4f, hw); close()
            }
            drawPath(hull, boat.hullColor)
            drawPath(hull, Color.Black.copy(alpha = 0.25f), style = Stroke(2f))
        }
        withTransform({
            translate(cabinPos.x, cabinPos.y)
            rotate(degrees = Math.toDegrees(boat.angle.toDouble()).toFloat(), pivot = Offset.Zero)
        }) {
            drawRoundRect(Color(0xFF17364F), Offset(-boat.length * 0.14f, -boat.width * 0.28f), Size(boat.length * 0.36f, boat.width * 0.56f), CornerRadius(6f, 6f))
        }
    }
}

private fun DrawScope.drawUmbrellas3D(camX: Float, camY: Float) {
    for (u in SolanaCityMap.umbrellas) {
        if (abs(u.x - camX) > 1050f || abs(u.y - camY) > 1050f) continue
        val top = project3D(u.x, u.y, 0.038f, camX, camY)
        drawCircle(Color.Black.copy(alpha = 0.18f), u.radius, Offset(u.x + 10f, u.y + 10f))
        drawCircle(u.color, u.radius, top)
        for (i in 0 until 4) {
            val a = i * (PI / 2).toFloat() + 0.4f
            drawLine(
                IvoryLight.copy(alpha = 0.82f),
                Offset(top.x + cos(a) * u.radius, top.y + sin(a) * u.radius),
                Offset(top.x - cos(a) * u.radius, top.y - sin(a) * u.radius),
                3.5f
            )
        }
        drawCircle(IvoryLight, 4.5f, top)
    }
}

private fun DrawScope.drawPalms3D(t: Float, camX: Float, camY: Float) {
    for (palm in SolanaCityMap.palms) {
        if (abs(palm.x - camX) > 1100f || abs(palm.y - camY) > 1100f) continue
        val sway = sin(t * 1.6f + palm.phase) * 0.09f
        val base = Offset(palm.x, palm.y)
        val crown = project3D(palm.x, palm.y, 0.12f, camX, camY)
        drawCircle(TwilightNight.copy(alpha = 0.22f), palm.radius * 0.88f, Offset(palm.x + 18f, palm.y + 18f))
        // Vertical 3D curved palm trunk!
        drawLine(Color(0xFF7D5333), base, crown, strokeWidth = 9f, cap = StrokeCap.Round)
        drawLine(Color(0xFF5A3921), base, crown, strokeWidth = 4f, cap = StrokeCap.Round)
        withTransform({
            translate(crown.x, crown.y)
            rotate(degrees = Math.toDegrees(sway.toDouble()).toFloat(), pivot = Offset.Zero)
        }) {
            val fronds = 7
            for (i in 0 until fronds) {
                val a = (i.toFloat() / fronds) * 2f * PI.toFloat() + palm.phase
                val fx = cos(a) * palm.radius
                val fy = sin(a) * palm.radius
                val frond = Path().apply {
                    moveTo(0f, 0f)
                    quadraticTo(fx * 0.5f - sin(a) * 13f, fy * 0.5f + cos(a) * 13f, fx, fy)
                    quadraticTo(fx * 0.5f + sin(a) * 13f, fy * 0.5f - cos(a) * 13f, 0f, 0f)
                    close()
                }
                drawPath(frond, if (i % 2 == 0) Color(0xFF28B463) else Color(0xFF1A8454))
            }
            drawCircle(Color(0xFF5C3A21), 6f, Offset.Zero)
        }
    }
}

private fun DrawScope.drawHelicopter3D(engine: GameEngine, camX: Float, camY: Float, t: Float) {
    val h = engine.heli
    // Ground spotlight beam circle sweeping across streets
    val spotCenter = Offset(h.spotlightX, h.spotlightY)
    drawCircle(
        brush = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.42f), Color(0xFFFFF4C2).copy(alpha = 0.14f), Color.Transparent), spotCenter, 130f),
        radius = 130f,
        center = spotCenter
    )
    val heliPos = project3D(h.x, h.y, 0.34f, camX, camY)
    // Volumetric cone beam from chopper to ground spotlight
    drawLine(Color.White.copy(alpha = 0.18f), heliPos, spotCenter, strokeWidth = 42f, cap = StrokeCap.Round)

    withTransform({
        translate(heliPos.x, heliPos.y)
        rotate(degrees = Math.toDegrees(h.angle.toDouble()).toFloat(), pivot = Offset.Zero)
    }) {
        // Tail boom
        drawRoundRect(Color(0xFF141824), Offset(-68f, -5f), Size(46f, 10f), CornerRadius(3f, 3f))
        // Chopper fuselage
        drawOval(Color(0xFF1B2336), Offset(-28f, -18f), Size(62f, 36f))
        drawOval(Color(0xFF425478), Offset(2f, -14f), Size(28f, 28f))
        // Flashing police beacon
        drawCircle(if ((t * 10f).toInt() % 2 == 0) AlertRed else PatrolBlue, 6f, Offset(-58f, 0f))
    }
    // Spinning main rotor blades
    withTransform({
        translate(heliPos.x, heliPos.y)
        rotate(degrees = Math.toDegrees(h.rotorPhase.toDouble()).toFloat(), pivot = Offset.Zero)
    }) {
        drawCircle(Color.Black.copy(alpha = 0.18f), 78f, Offset.Zero)
        drawLine(Color(0xFF11131A), Offset(-78f, 0f), Offset(78f, 0f), 6f, cap = StrokeCap.Round)
        drawLine(Color(0xFF11131A), Offset(0f, -78f), Offset(0f, 78f), 6f, cap = StrokeCap.Round)
        drawCircle(IvoryLight, 6f, Offset.Zero)
    }
}

private fun DrawScope.drawShockwaves(engine: GameEngine) {
    for (r in engine.shockwaves) {
        if (!r.active) continue
        val alpha = (r.life / r.maxLife).coerceIn(0f, 1f)
        drawCircle(r.color.copy(alpha = alpha * 0.85f), r.radius, Offset(r.x, r.y), style = Stroke(width = 8f * alpha + 2f))
    }
}

private fun DrawScope.drawParticles(engine: GameEngine) {
    for (p in engine.particles) {
        if (!p.active) continue
        val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
        drawCircle(p.color.copy(alpha = alpha * 0.9f), p.size.coerceAtLeast(1f), Offset(p.x, p.y))
    }
}

private fun DrawScope.drawFloatingTexts(engine: GameEngine) {
    val canvas = drawContext.canvas.nativeCanvas
    for (ft in engine.floatingTexts) {
        if (!ft.active) continue
        val alpha = ((ft.life / ft.maxLife) * 255f).toInt().coerceIn(0, 255)
        floatingPaint.color = android.graphics.Color.argb(
            alpha,
            (ft.color.red * 255).toInt(),
            (ft.color.green * 255).toInt(),
            (ft.color.blue * 255).toInt()
        )
        canvas.drawText(ft.text, ft.x, ft.y, floatingPaint)
    }
}

private fun DrawScope.drawObjectivePointer(engine: GameEngine, t: Float) {
    val target = engine.activeJobTarget() ?: return
    val dx = target.first - engine.playerX
    val dy = target.second - engine.playerY
    val dist = hypot(dx, dy)
    if (dist < 150f) return
    val angle = atan2(dy, dx)
    val orbit = 74f + sin(t * 5f) * 5f
    val px = engine.playerX + cos(angle) * orbit
    val py = engine.playerY + sin(angle) * orbit
    withTransform({
        translate(px, py)
        rotate(degrees = Math.toDegrees(angle.toDouble()).toFloat(), pivot = Offset.Zero)
    }) {
        val tri = Path().apply {
            moveTo(14f, 0f); lineTo(-10f, -9f); lineTo(-6f, 0f); lineTo(-10f, 9f); close()
        }
        drawPath(tri, NeonCoral)
        drawPath(tri, IvoryLight, style = Stroke(width = 2f))
    }
}

private fun lerpOffset(a: Offset, b: Offset, f: Float): Offset =
    Offset(a.x + (b.x - a.x) * f, a.y + (b.y - a.y) * f)

private fun darken(c: Color, factor: Float): Color = Color(
    red = (c.red * factor).coerceIn(0f, 1f),
    green = (c.green * factor).coerceIn(0f, 1f),
    blue = (c.blue * factor).coerceIn(0f, 1f),
    alpha = c.alpha
)

private fun lighten(c: Color, factor: Float): Color = Color(
    red = (c.red * factor).coerceIn(0f, 1f),
    green = (c.green * factor).coerceIn(0f, 1f),
    blue = (c.blue * factor).coerceIn(0f, 1f),
    alpha = c.alpha
)
