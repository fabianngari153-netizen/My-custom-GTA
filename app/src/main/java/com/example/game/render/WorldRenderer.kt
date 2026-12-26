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
import com.example.game.model.DriverId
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
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

private val floatingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    textAlign = Paint.Align.CENTER
    textSize = 26f
    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    setShadowLayer(6f, 0f, 3f, android.graphics.Color.BLACK)
}

private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    textAlign = Paint.Align.CENTER
    textSize = 18f
    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    color = android.graphics.Color.WHITE
}

private val dashEffect = PathEffect.dashPathEffect(floatArrayOf(34f, 28f), 0f)

fun DrawScope.renderSolanaWorld(engine: GameEngine) {
    val w = size.width
    val h = size.height
    val t = engine.worldTime
    val duskAmount = ((sin(engine.dayCyclePhase * 2f * PI.toFloat() - 0.8f) + 1f) * 0.5f).coerceIn(0f, 1f)

    // Subtle screen shake
    val sx = if (engine.shakeMag > 0.2f) (Random.nextFloat() * 2f - 1f) * engine.shakeMag else 0f
    val sy = if (engine.shakeMag > 0.2f) (Random.nextFloat() * 2f - 1f) * engine.shakeMag else 0f

    // Base ocean background fills edges beyond world
    drawRect(OceanDeep)

    withTransform({
        translate(left = w * 0.5f + sx, top = h * 0.5f + sy)
        scale(scaleX = engine.camZoom, scaleY = engine.camZoom, pivot = Offset.Zero)
        translate(left = -engine.camX, top = -engine.camY)
    }) {
        drawGroundAndWater(t)
        drawParkAndMarina(t)
        drawRoadsAndDetails()
        drawSkidMarks(engine)
        drawRepairBays(t)
        drawStuntRamps(t)
        drawPickups(engine, t)
        drawJobBeacon(engine, t)

        // Draw grounded vehicles sorted by airborne height z
        val sortedVehicles = engine.vehicles.sortedBy { it.z }
        for (v in sortedVehicles) {
            drawWorldVehicle(v, t, duskAmount, isPlayer = (v === engine.activeVehicle))
        }

        // Draw on-foot driver when outside vehicle
        if (engine.activeVehicle == null) {
            drawOnFootDriver(
                x = engine.playerX,
                y = engine.playerY,
                angle = engine.playerAngle,
                walkPhase = engine.playerWalkPhase,
                driver = engine.progress.selectedDriver
            )
        }

        // 2.5D Buildings with directional golden-hour shadows
        drawBuildings(duskAmount, t)

        // Boats bobbing in Marina & Ocean
        drawBoats(t)

        // Palms & beach umbrellas
        drawUmbrellas()
        drawPalms(t)

        // EMP shockwaves & particles
        drawShockwaves(engine)
        drawParticles(engine)

        // Dynamic sunset/twilight ambient color wash
        val ambientColor = when {
            duskAmount < 0.45f -> Color(0xFFFF924C).copy(alpha = 0.08f)
            duskAmount < 0.78f -> Color(0xFFB54CFF).copy(alpha = 0.11f)
            else -> Color(0xFF0E0B29).copy(alpha = 0.24f)
        }
        drawRect(ambientColor, topLeft = Offset.Zero, size = Size(SolanaCityMap.WORLD_SIZE, SolanaCityMap.WORLD_SIZE))

        // Floating cash/stunt popups
        drawFloatingTexts(engine)

        // Objective directional arrow halo around player when contract beacon is off-screen
        drawObjectivePointer(engine, t)
    }
}

private fun DrawScope.drawGroundAndWater(t: Float) {
    // Urban concrete base slab
    drawRect(
        color = SidewalkLight,
        topLeft = Offset.Zero,
        size = Size(SolanaCityMap.OCEAN_X, SolanaCityMap.WORLD_SIZE)
    )

    // Subtle tile grid lines for visual crispness
    for (gx in 0..2400 step 200) {
        drawLine(
            color = SidewalkCurb.copy(alpha = 0.22f),
            start = Offset(gx.toFloat(), 0f),
            end = Offset(gx.toFloat(), SolanaCityMap.WORLD_SIZE),
            strokeWidth = 2f
        )
    }
    for (gy in 0..3200 step 200) {
        drawLine(
            color = SidewalkCurb.copy(alpha = 0.22f),
            start = Offset(0f, gy.toFloat()),
            end = Offset(SolanaCityMap.OCEAN_X, gy.toFloat()),
            strokeWidth = 2f
        )
    }

    // Boardwalk timber strip
    drawRect(
        color = BoardwalkWood,
        topLeft = Offset(SolanaCityMap.BOARDWALK_X, 0f),
        size = Size(SolanaCityMap.SAND_X - SolanaCityMap.BOARDWALK_X, SolanaCityMap.WORLD_SIZE)
    )
    for (by in 0..3200 step 24) {
        drawLine(
            color = Color(0xFF8F653E).copy(alpha = 0.45f),
            start = Offset(SolanaCityMap.BOARDWALK_X, by.toFloat()),
            end = Offset(SolanaCityMap.SAND_X, by.toFloat()),
            strokeWidth = 2f
        )
    }

    // Golden beach sand
    drawRect(
        color = BeachSand,
        topLeft = Offset(SolanaCityMap.SAND_X, 0f),
        size = Size(SolanaCityMap.OCEAN_X - SolanaCityMap.SAND_X, SolanaCityMap.WORLD_SIZE)
    )
    // Wet sand shoreline
    drawRect(
        color = BeachSandWet,
        topLeft = Offset(SolanaCityMap.OCEAN_X - 42f, 0f),
        size = Size(48f, SolanaCityMap.WORLD_SIZE)
    )

    // Ocean gradient bands
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(OceanShallow, OceanMid, OceanDeep),
            startX = SolanaCityMap.OCEAN_X,
            endX = SolanaCityMap.WORLD_SIZE
        ),
        topLeft = Offset(SolanaCityMap.OCEAN_X, 0f),
        size = Size(SolanaCityMap.WORLD_SIZE - SolanaCityMap.OCEAN_X, SolanaCityMap.WORLD_SIZE)
    )

    // Animated surf foam wave along shoreline
    val foamPath = Path()
    val waveShift = sin(t * 2.1f) * 14f
    foamPath.moveTo(SolanaCityMap.OCEAN_X + waveShift, 0f)
    for (wy in 0..3200 step 80) {
        val ox = SolanaCityMap.OCEAN_X + waveShift + sin(wy * 0.015f + t * 2.4f) * 16f
        foamPath.lineTo(ox, wy.toFloat())
    }
    drawPath(foamPath, color = SurfFoam.copy(alpha = 0.72f), style = Stroke(width = 14f, cap = StrokeCap.Round))

    // Second soft wave crest further out
    val crestShift = sin(t * 1.4f + 1.8f) * 18f
    for (wy in 40..3200 step 180) {
        drawLine(
            color = Color.White.copy(alpha = 0.25f),
            start = Offset(SolanaCityMap.OCEAN_X + 110f + crestShift, wy.toFloat()),
            end = Offset(SolanaCityMap.OCEAN_X + 135f + crestShift, wy + 78f),
            strokeWidth = 6f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawParkAndMarina(t: Float) {
    // Central Palm Park
    val p = SolanaCityMap.parkRect
    drawRoundRect(
        color = ParkGrass,
        topLeft = Offset(p.x, p.y),
        size = Size(p.w, p.h),
        cornerRadius = CornerRadius(24f, 24f)
    )
    drawRoundRect(
        color = ParkGrassAlt,
        topLeft = Offset(p.x + 28f, p.y + 28f),
        size = Size(p.w - 56f, p.h - 56f),
        cornerRadius = CornerRadius(20f, 20f)
    )
    // Walking paths cross
    drawRect(SidewalkLight, Offset(p.cx - 26f, p.y), Size(52f, p.h))
    drawRect(SidewalkLight, Offset(p.x, p.cy - 26f), Size(p.w, 52f))

    // Center Fountain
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

    // Marina harbor cove water
    val m = SolanaCityMap.marinaWaterRect
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(OceanShallow, OceanMid, OceanDeep),
            startY = m.y,
            endY = m.bottom
        ),
        topLeft = Offset(m.x, m.y),
        size = Size(m.w, m.h)
    )
    // Seawall rim
    drawRect(SidewalkCurb, Offset(m.x, m.y - 12f), Size(m.w + 12f, 16f))
    drawRect(SidewalkCurb, Offset(m.right, m.y - 12f), Size(16f, m.h + 12f))

    // Wooden piers
    for (pier in SolanaCityMap.piers) {
        drawRoundRect(Color(0xFF423020).copy(alpha = 0.4f), Offset(pier.x + 8f, pier.y + 8f), Size(pier.w, pier.h), CornerRadius(6f, 6f))
        drawRoundRect(BoardwalkWood, Offset(pier.x, pier.y), Size(pier.w, pier.h), CornerRadius(6f, 6f))
        for (py in pier.y.toInt() + 14 until pier.bottom.toInt() step 22) {
            drawLine(Color(0xFF7D5836), Offset(pier.x + 3f, py.toFloat()), Offset(pier.right - 3f, py.toFloat()), 2.5f)
        }
    }
}

private fun DrawScope.drawRoadsAndDetails() {
    // Dark curbs under roads
    for (r in SolanaCityMap.roads) {
        drawRect(
            color = SidewalkCurb,
            topLeft = Offset(r.rect.x - 8f, r.rect.y - 8f),
            size = Size(r.rect.w + 16f, r.rect.h + 16f)
        )
    }
    // Asphalt road fill
    for (r in SolanaCityMap.roads) {
        drawRect(
            color = AsphaltRoad,
            topLeft = Offset(r.rect.x, r.rect.y),
            size = Size(r.rect.w, r.rect.h)
        )
    }
    // Dashed yellow centerlines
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

    // Crosswalks at main intersections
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

private fun DrawScope.drawRepairBays(t: Float) {
    val pulse = (sin(t * 3.8f) + 1f) * 0.5f
    for (bay in SolanaCityMap.repairBays) {
        drawCircle(
            color = PalmEmerald.copy(alpha = 0.14f + pulse * 0.1f),
            radius = bay.radius + pulse * 10f,
            center = Offset(bay.x, bay.y)
        )
        drawCircle(
            color = PalmEmerald.copy(alpha = 0.85f),
            radius = bay.radius - 10f,
            center = Offset(bay.x, bay.y),
            style = Stroke(width = 4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f), t * 18f))
        )
        // Simple crisp wrench cross icon
        rotate(degrees = 45f, pivot = Offset(bay.x, bay.y)) {
            drawRoundRect(IvoryLight, Offset(bay.x - 18f, bay.y - 5f), Size(36f, 10f), CornerRadius(4f, 4f))
        }
        drawContext.canvas.nativeCanvas.drawText("FIX", bay.x, bay.y + 34f, labelPaint)
    }
}

private fun DrawScope.drawStuntRamps(t: Float) {
    val glow = (sin(t * 5f) + 1f) * 0.5f
    for (ramp in SolanaCityMap.stuntRamps) {
        withTransform({
            translate(ramp.x, ramp.y)
            rotate(degrees = Math.toDegrees(ramp.angle.toDouble()).toFloat(), pivot = Offset.Zero)
        }) {
            drawRoundRect(
                color = Color(0xFF3E3122),
                topLeft = Offset(-ramp.length * 0.5f, -ramp.width * 0.5f),
                size = Size(ramp.length, ramp.width),
                cornerRadius = CornerRadius(8f, 8f)
            )
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(SunsetAmber.copy(alpha = 0.35f), SunsetAmber)),
                topLeft = Offset(-ramp.length * 0.45f, -ramp.width * 0.44f),
                size = Size(ramp.length * 0.9f, ramp.width * 0.88f),
                cornerRadius = CornerRadius(6f, 6f)
            )
            // Forward launch chevrons
            for (c in -1..1) {
                val ox = c * 20f + glow * 4f
                val path = Path().apply {
                    moveTo(ox - 8f, -16f)
                    lineTo(ox + 8f, 0f)
                    lineTo(ox - 8f, 16f)
                }
                drawPath(path, TwilightNight.copy(alpha = 0.85f), style = Stroke(width = 5f, cap = StrokeCap.Round))
            }
        }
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
    drawCircle(
        color = NeonCoral.copy(alpha = (1f - pulse) * 0.8f),
        radius = 28f + pulse * 68f,
        center = Offset(tx, ty),
        style = Stroke(width = 5f)
    )
    drawCircle(NeonCoral.copy(alpha = 0.22f), 58f, Offset(tx, ty))
    drawCircle(IvoryLight, 14f, Offset(tx, ty))
    drawCircle(NeonCoral, 14f, Offset(tx, ty), style = Stroke(width = 4f))
}

private fun DrawScope.drawWorldVehicle(
    v: VehicleEntity,
    t: Float,
    duskAmount: Float,
    isPlayer: Boolean
) {
    val zScale = 1f + v.z * 0.0055f
    val shadowOff = 7f + v.z * 0.55f

    // Headlight cones when dusk/night
    if (duskAmount > 0.35f && !v.isTraffic || isPlayer) {
        withTransform({
            translate(v.x, v.y)
            rotate(degrees = Math.toDegrees(v.angle.toDouble()).toFloat(), pivot = Offset.Zero)
        }) {
            val coneAlpha = (duskAmount * 0.28f).coerceIn(0.08f, 0.32f)
            val lCone = Path().apply {
                moveTo(v.spec.length * 0.48f, -v.spec.width * 0.3f)
                lineTo(v.spec.length * 0.48f + 165f, -v.spec.width * 1.35f)
                lineTo(v.spec.length * 0.48f + 165f, v.spec.width * 1.35f)
                lineTo(v.spec.length * 0.48f, v.spec.width * 0.3f)
                close()
            }
            drawPath(
                lCone,
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFFFFF4C2).copy(alpha = coneAlpha), Color.Transparent),
                    startX = v.spec.length * 0.48f,
                    endX = v.spec.length * 0.48f + 165f
                )
            )
        }
    }

    // Drop shadow
    withTransform({
        translate(v.x + shadowOff, v.y + shadowOff)
        rotate(degrees = Math.toDegrees(v.angle.toDouble()).toFloat(), pivot = Offset.Zero)
    }) {
        drawRoundRect(
            color = Color.Black.copy(alpha = (0.36f - v.z * 0.002f).coerceAtLeast(0.14f)),
            topLeft = Offset(-v.spec.length * 0.5f, -v.spec.width * 0.5f),
            size = Size(v.spec.length, v.spec.width),
            cornerRadius = CornerRadius(10f, 10f)
        )
    }

    // Main car body
    withTransform({
        translate(v.x, v.y - v.z * 0.35f)
        scale(zScale, zScale, pivot = Offset.Zero)
        rotate(degrees = Math.toDegrees(v.angle.toDouble()).toFloat(), pivot = Offset.Zero)
    }) {
        drawCarModel(
            spec = v.spec,
            bodyColor = if (v.stunnedTimer > 0f && ((t * 14f).toInt() % 2 == 0)) ElectricTurquoise else v.bodyColor,
            stripeColor = v.stripeColor,
            braking = v.drifting,
            sirenPhase = if (v.isPatrol) t else -1f
        )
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

    // Four wheels protruding slightly
    val wheelW = 14f
    val wheelH = 6f
    val wx = hl * 0.56f
    val wy = hw - 2f
    drawRoundRect(Color(0xFF14151E), Offset(wx - wheelW / 2, -wy - 2f), Size(wheelW, wheelH), CornerRadius(2f, 2f))
    drawRoundRect(Color(0xFF14151E), Offset(wx - wheelW / 2, wy - 4f), Size(wheelW, wheelH), CornerRadius(2f, 2f))
    drawRoundRect(Color(0xFF14151E), Offset(-wx - wheelW / 2, -wy - 2f), Size(wheelW, wheelH), CornerRadius(2f, 2f))
    drawRoundRect(Color(0xFF14151E), Offset(-wx - wheelW / 2, wy - 4f), Size(wheelW, wheelH), CornerRadius(2f, 2f))

    // Main chassis
    val corner = when (spec.style) {
        VehicleBodyStyle.SUV -> 7f
        VehicleBodyStyle.HYPER -> 14f
        else -> 11f
    }
    drawRoundRect(bodyColor, Offset(-hl, -hw), Size(l, w), CornerRadius(corner, corner))
    drawRoundRect(Color.Black.copy(alpha = 0.28f), Offset(-hl, -hw), Size(l, w), CornerRadius(corner, corner), style = Stroke(2f))

    // Racing stripe / patrol doors
    if (spec.style == VehicleBodyStyle.PATROL) {
        drawRect(IvoryLight, Offset(-hl * 0.38f, -hw + 2f), Size(l * 0.48f, w - 4f))
    } else if (spec.style == VehicleBodyStyle.COUPE || spec.style == VehicleBodyStyle.HYPER) {
        drawRect(stripeColor.copy(alpha = 0.85f), Offset(-hl + 4f, -3.5f), Size(l - 8f, 7f))
    }

    // Windshield & rear glass
    drawRoundRect(Color(0xFF132238), Offset(hl * 0.08f, -hw + 5f), Size(l * 0.22f, w - 10f), CornerRadius(4f, 4f))
    if (spec.style == VehicleBodyStyle.CONVERTIBLE) {
        // Open retro cockpit
        drawRoundRect(Color(0xFF3E2C22), Offset(-hl * 0.48f, -hw + 6f), Size(l * 0.42f, w - 12f), CornerRadius(5f, 5f))
        drawRoundRect(Color(0xFFCFA580), Offset(-hl * 0.32f, -hw + 9f), Size(l * 0.16f, w - 18f), CornerRadius(3f, 3f))
    } else {
        drawRoundRect(Color(0xFF1A2D46), Offset(-hl * 0.56f, -hw + 6f), Size(l * 0.16f, w - 12f), CornerRadius(3f, 3f))
        // Roof panel
        val roofShade = bodyColor.copy(alpha = 0.92f)
        drawRoundRect(roofShade, Offset(-hl * 0.38f, -hw + 6f), Size(l * 0.44f, w - 12f), CornerRadius(5f, 5f))
        drawRoundRect(Color.White.copy(alpha = 0.2f), Offset(-hl * 0.32f, -hw + 8f), Size(l * 0.34f, (w - 16f) * 0.42f), CornerRadius(3f, 3f))
    }

    // Hypercar rear wing
    if (spec.style == VehicleBodyStyle.HYPER) {
        drawRoundRect(Color(0xFF16132E), Offset(-hl + 2f, -hw + 2f), Size(8f, w - 4f), CornerRadius(2f, 2f))
    }

    // Headlights
    drawRoundRect(Color(0xFFFFF6C7), Offset(hl - 5f, -hw + 4f), Size(5f, 8f), CornerRadius(2f, 2f))
    drawRoundRect(Color(0xFFFFF6C7), Offset(hl - 5f, hw - 12f), Size(5f, 8f), CornerRadius(2f, 2f))

    // Brake/tail lights
    val tailColor = if (braking) Color(0xFFFF2945) else Color(0xFFB31A2D)
    drawRoundRect(tailColor, Offset(-hl, -hw + 4f), Size(4f, 8f), CornerRadius(1.5f, 1.5f))
    drawRoundRect(tailColor, Offset(-hl, hw - 12f), Size(4f, 8f), CornerRadius(1.5f, 1.5f))

    // Patrol flashing lightbar
    if (sirenPhase >= 0f) {
        val redOn = ((sirenPhase * 9f).toInt() % 2 == 0)
        val cLeft = if (redOn) AlertRed else Color(0xFF55111A)
        val cRight = if (!redOn) PatrolBlue else Color(0xFF123060)
        drawRoundRect(cLeft, Offset(-4f, -hw + 7f), Size(8f, 10f), CornerRadius(2f, 2f))
        drawRoundRect(cRight, Offset(-4f, hw - 17f), Size(8f, 10f), CornerRadius(2f, 2f))
        if (redOn) {
            drawCircle(AlertRed.copy(alpha = 0.35f), 26f, Offset(0f, -hw + 12f))
        } else {
            drawCircle(PatrolBlue.copy(alpha = 0.35f), 26f, Offset(0f, hw - 12f))
        }
    }
}

private fun DrawScope.drawOnFootDriver(
    x: Float,
    y: Float,
    angle: Float,
    walkPhase: Float,
    driver: DriverId
) {
    val swing = sin(walkPhase) * 6f
    withTransform({
        translate(x, y)
        rotate(degrees = Math.toDegrees(angle.toDouble()).toFloat(), pivot = Offset.Zero)
    }) {
        drawCircle(Color.Black.copy(alpha = 0.32f), 14f, Offset(4f, 5f))
        // Arms / shoulders
        drawRoundRect(driver.jacketColor, Offset(-6f - swing * 0.4f, -15f), Size(14f, 9f), CornerRadius(4f, 4f))
        drawRoundRect(driver.jacketColor, Offset(-6f + swing * 0.4f, 6f), Size(14f, 9f), CornerRadius(4f, 4f))
        // Torso
        drawRoundRect(driver.accent, Offset(-8f, -10f), Size(16f, 20f), CornerRadius(6f, 6f))
        // Head & dark hair
        drawCircle(Color(0xFFD69F7E), 9f, Offset(2f, 0f))
        drawCircle(Color(0xFF231B1A), 8.5f, Offset(-2f, 0f))
        // Aviator shades glint
        drawRect(Color(0xFF10131C), Offset(7f, -5.5f), Size(3.5f, 11f))
    }
}

private fun DrawScope.drawBuildings(duskAmount: Float, t: Float) {
    val neonAlpha = (0.35f + duskAmount * 0.65f + sin(t * 2.8f) * 0.08f).coerceIn(0f, 1f)
    for (b in SolanaCityMap.buildings) {
        val r = b.rect
        val shadow = 18f * b.heightFactor
        // Ground drop shadow
        drawRoundRect(
            color = TwilightNight.copy(alpha = 0.32f),
            topLeft = Offset(r.x + shadow, r.y + shadow),
            size = Size(r.w, r.h),
            cornerRadius = CornerRadius(10f, 10f)
        )
        // Side wall extrusion hint
        drawRoundRect(
            color = b.wallColor,
            topLeft = Offset(r.x + 6f, r.y + 8f),
            size = Size(r.w, r.h),
            cornerRadius = CornerRadius(10f, 10f)
        )
        // Pastel Art Deco rooftop
        drawRoundRect(
            color = b.roofColor,
            topLeft = Offset(r.x, r.y),
            size = Size(r.w, r.h),
            cornerRadius = CornerRadius(10f, 10f)
        )
        // Recessed inner parapet
        drawRoundRect(
            color = b.wallColor.copy(alpha = 0.25f),
            topLeft = Offset(r.x + 12f, r.y + 12f),
            size = Size(r.w - 24f, r.h - 24f),
            cornerRadius = CornerRadius(6f, 6f),
            style = Stroke(width = 4f)
        )
        // Optional neon roof trim
        if (b.hasNeonTrim) {
            drawRoundRect(
                color = b.accentColor.copy(alpha = neonAlpha),
                topLeft = Offset(r.x + 4f, r.y + 4f),
                size = Size(r.w - 8f, r.h - 8f),
                cornerRadius = CornerRadius(8f, 8f),
                style = Stroke(width = 3.5f)
            )
        }
        // Rooftop pool
        if (b.hasPool && r.w > 110f && r.h > 110f) {
            val pw = (r.w * 0.42f).coerceAtMost(96f)
            val ph = (r.h * 0.28f).coerceAtMost(56f)
            val px = r.x + 26f
            val py = r.y + 26f
            drawRoundRect(IvoryLight.copy(alpha = 0.8f), Offset(px - 4f, py - 4f), Size(pw + 8f, ph + 8f), CornerRadius(6f, 6f))
            drawRoundRect(OceanShallow, Offset(px, py), Size(pw, ph), CornerRadius(4f, 4f))
        }
        // Helipad
        if (b.hasHelipad && r.w > 110f) {
            val cx = r.cx
            val cy = r.cy
            val rad = minOf(r.w, r.h) * 0.24f
            drawCircle(TwilightNight.copy(alpha = 0.65f), rad, Offset(cx, cy))
            drawCircle(SunsetAmber, rad, Offset(cx, cy), style = Stroke(width = 4f))
            drawContext.canvas.nativeCanvas.drawText("H", cx, cy + 7f, labelPaint)
        }
        // Skylights / AC vents
        if (!b.hasHelipad && !b.hasPool) {
            drawRoundRect(
                color = b.wallColor.copy(alpha = 0.55f),
                topLeft = Offset(r.cx - 24f, r.cy - 18f),
                size = Size(48f, 36f),
                cornerRadius = CornerRadius(4f, 4f)
            )
        }
    }
}

private fun DrawScope.drawBoats(t: Float) {
    for (boat in SolanaCityMap.boats) {
        val bob = sin(t * 2.2f + boat.phase) * 4f
        withTransform({
            translate(boat.x, boat.y + bob)
            rotate(degrees = Math.toDegrees(boat.angle.toDouble()).toFloat(), pivot = Offset.Zero)
        }) {
            val hl = boat.length * 0.5f
            val hw = boat.width * 0.5f
            // Subtle wake ring
            drawOval(SurfFoam.copy(alpha = 0.28f), Offset(-hl - 8f, -hw - 6f), Size(boat.length + 14f, boat.width + 12f))
            val hull = Path().apply {
                moveTo(hl, 0f)
                lineTo(hl * 0.4f, -hw)
                lineTo(-hl, -hw * 0.85f)
                lineTo(-hl, hw * 0.85f)
                lineTo(hl * 0.4f, hw)
                close()
            }
            drawPath(hull, boat.hullColor)
            drawPath(hull, Color.Black.copy(alpha = 0.25f), style = Stroke(2f))
            drawRoundRect(Color(0xFF17364F), Offset(-hl * 0.25f, -hw * 0.55f), Size(hl * 0.72f, boat.width * 0.55f), CornerRadius(6f, 6f))
        }
    }
}

private fun DrawScope.drawUmbrellas() {
    for (u in SolanaCityMap.umbrellas) {
        drawCircle(Color.Black.copy(alpha = 0.18f), u.radius, Offset(u.x + 8f, u.y + 8f))
        drawCircle(u.color, u.radius, Offset(u.x, u.y))
        for (i in 0 until 4) {
            val a = i * (PI / 2).toFloat() + 0.4f
            drawLine(
                IvoryLight.copy(alpha = 0.8f),
                Offset(u.x + cos(a) * u.radius, u.y + sin(a) * u.radius),
                Offset(u.x - cos(a) * u.radius, u.y - sin(a) * u.radius),
                3.5f
            )
        }
        drawCircle(IvoryLight, 4f, Offset(u.x, u.y))
    }
}

private fun DrawScope.drawPalms(t: Float) {
    for (palm in SolanaCityMap.palms) {
        val sway = sin(t * 1.6f + palm.phase) * 0.08f
        // Ground shadow offset
        drawCircle(TwilightNight.copy(alpha = 0.2f), palm.radius * 0.85f, Offset(palm.x + 14f, palm.y + 14f))
        withTransform({
            translate(palm.x, palm.y)
            rotate(degrees = Math.toDegrees(sway.toDouble()).toFloat(), pivot = Offset.Zero)
        }) {
            val fronds = 6
            for (i in 0 until fronds) {
                val a = (i.toFloat() / fronds) * 2f * PI.toFloat() + palm.phase
                val fx = cos(a) * palm.radius
                val fy = sin(a) * palm.radius
                val frond = Path().apply {
                    moveTo(0f, 0f)
                    quadraticTo(fx * 0.5f - sin(a) * 12f, fy * 0.5f + cos(a) * 12f, fx, fy)
                    quadraticTo(fx * 0.5f + sin(a) * 12f, fy * 0.5f - cos(a) * 12f, 0f, 0f)
                    close()
                }
                drawPath(frond, if (i % 2 == 0) Color(0xFF28B463) else Color(0xFF1E8E5A))
            }
            drawCircle(Color(0xFF6E472B), 6f, Offset.Zero)
        }
    }
}

private fun DrawScope.drawShockwaves(engine: GameEngine) {
    for (r in engine.shockwaves) {
        if (!r.active) continue
        val alpha = (r.life / r.maxLife).coerceIn(0f, 1f)
        drawCircle(
            color = r.color.copy(alpha = alpha * 0.85f),
            radius = r.radius,
            center = Offset(r.x, r.y),
            style = Stroke(width = 8f * alpha + 2f)
        )
    }
}

private fun DrawScope.drawParticles(engine: GameEngine) {
    for (p in engine.particles) {
        if (!p.active) continue
        val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
        drawCircle(
            color = p.color.copy(alpha = alpha * 0.9f),
            radius = p.size.coerceAtLeast(1f),
            center = Offset(p.x, p.y)
        )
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
            moveTo(14f, 0f)
            lineTo(-10f, -9f)
            lineTo(-6f, 0f)
            lineTo(-10f, 9f)
            close()
        }
        drawPath(tri, NeonCoral)
        drawPath(tri, IvoryLight, style = Stroke(width = 2f))
    }
}
