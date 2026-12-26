package com.example.game.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.DecoButter
import com.example.ui.theme.DecoCoral
import com.example.ui.theme.DecoCream
import com.example.ui.theme.DecoMint
import com.example.ui.theme.DecoPeach
import com.example.ui.theme.ElectricTurquoise
import com.example.ui.theme.IvoryLight
import com.example.ui.theme.NeonCoral
import com.example.ui.theme.PalmEmerald
import com.example.ui.theme.SunsetAmber
import com.example.ui.theme.SunsetPeach

enum class GameScreen {
    TITLE,
    PLAYING,
    GARAGE
}

enum class DriverId(val displayName: String, val accent: Color, val jacketColor: Color) {
    ELENA("ELENA", NeonCoral, IvoryLight),
    MARCO("MARCO", ElectricTurquoise, Color(0xFF009FA8))
}

enum class VehicleBodyStyle {
    COUPE,
    CONVERTIBLE,
    SUV,
    HYPER,
    PATROL
}

@Immutable
data class VehicleSpec(
    val id: String,
    val name: String,
    val tagline: String,
    val style: VehicleBodyStyle,
    val length: Float,
    val width: Float,
    val maxSpeed: Float,
    val accel: Float,
    val handling: Float,
    val maxHealth: Float,
    val unlockCost: Int,
    val defaultColor: Color
)

@Immutable
data class PaintSwatch(
    val name: String,
    val body: Color,
    val stripe: Color
)

val PaintSwatches = listOf(
    PaintSwatch("Coral Sunset", NeonCoral, IvoryLight),
    PaintSwatch("Bay Turquoise", ElectricTurquoise, Color(0xFF0D0B1E)),
    PaintSwatch("Palm Gold", SunsetAmber, Color(0xFF2B1B0E)),
    PaintSwatch("Mint Deco", PalmEmerald, IvoryLight),
    PaintSwatch("Pearl White", Color(0xFFF5EFE6), NeonCoral),
    PaintSwatch("Tangerine", SunsetPeach, IvoryLight),
    PaintSwatch("Midnight Plum", Color(0xFF6B3FA0), ElectricTurquoise)
)

val VehicleCatalog = listOf(
    VehicleSpec(
        id = "solana_gt",
        name = "SOLANA GT",
        tagline = "Agile Sunset Coupe",
        style = VehicleBodyStyle.COUPE,
        length = 68f,
        width = 34f,
        maxSpeed = 520f,
        accel = 420f,
        handling = 3.2f,
        maxHealth = 100f,
        unlockCost = 0,
        defaultColor = NeonCoral
    ),
    VehicleSpec(
        id = "breeze_drop",
        name = "BREEZE DROP",
        tagline = "Retro Coast Convertible",
        style = VehicleBodyStyle.CONVERTIBLE,
        length = 72f,
        width = 35f,
        maxSpeed = 490f,
        accel = 390f,
        handling = 3.45f,
        maxHealth = 95f,
        unlockCost = 1800,
        defaultColor = ElectricTurquoise
    ),
    VehicleSpec(
        id = "bayline_suv",
        name = "BAYLINE 4X4",
        tagline = "Heavy Cruiser Tank",
        style = VehicleBodyStyle.SUV,
        length = 78f,
        width = 40f,
        maxSpeed = 460f,
        accel = 350f,
        handling = 2.65f,
        maxHealth = 165f,
        unlockCost = 3200,
        defaultColor = DecoCream
    ),
    VehicleSpec(
        id = "tide_runner",
        name = "TIDE RUNNER",
        tagline = "Apex Turbo Hypercar",
        style = VehicleBodyStyle.HYPER,
        length = 74f,
        width = 36f,
        maxSpeed = 610f,
        accel = 540f,
        handling = 3.65f,
        maxHealth = 120f,
        unlockCost = 6500,
        defaultColor = SunsetAmber
    )
)

val PatrolSpec = VehicleSpec(
    id = "patrol",
    name = "INTERCEPTOR",
    tagline = "Bay Patrol Cruiser",
    style = VehicleBodyStyle.PATROL,
    length = 70f,
    width = 35f,
    maxSpeed = 475f,
    accel = 400f,
    handling = 3.1f,
    maxHealth = 110f,
    unlockCost = 999999,
    defaultColor = Color(0xFF151929)
)

@Immutable
data class CityRect(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float
) {
    val left get() = x
    val top get() = y
    val right get() = x + w
    val bottom get() = y + h
    val cx get() = x + w * 0.5f
    val cy get() = y + h * 0.5f
    fun contains(px: Float, py: Float, pad: Float = 0f): Boolean =
        px >= x - pad && px <= right + pad && py >= y - pad && py <= bottom + pad
}

@Immutable
data class Building(
    val rect: CityRect,
    val roofColor: Color,
    val wallColor: Color,
    val accentColor: Color,
    val heightFactor: Float,
    val hasPool: Boolean = false,
    val hasHelipad: Boolean = false,
    val hasNeonTrim: Boolean = false,
    val skylightRows: Int = 1,
    val skylightCols: Int = 1
)

@Immutable
data class PalmTree(
    val x: Float,
    val y: Float,
    val radius: Float,
    val phase: Float
)

@Immutable
data class BeachUmbrella(
    val x: Float,
    val y: Float,
    val color: Color,
    val radius: Float
)

@Immutable
data class Boat(
    val x: Float,
    val y: Float,
    val angle: Float,
    val length: Float,
    val width: Float,
    val hullColor: Color,
    val phase: Float
)

@Immutable
data class StuntRamp(
    val id: Int,
    val x: Float,
    val y: Float,
    val width: Float,
    val length: Float,
    val angle: Float // direction of launch in radians
)

@Immutable
data class RepairBay(
    val id: Int,
    val x: Float,
    val y: Float,
    val radius: Float = 66f,
    val label: String = "PAINT & FIX"
)

@Immutable
data class RoadStrip(
    val rect: CityRect,
    val vertical: Boolean,
    val lanes: Int = 2,
    val isBoulevard: Boolean = false
)

@Immutable
data class Waypoint(val x: Float, val y: Float)

enum class ContractKind {
    COURIER,
    GETAWAY,
    STUNT_RUN,
    HARBOR_RUN,
    HEAT_SURVIVAL
}

@Immutable
data class ContractDef(
    val id: String,
    val title: String,
    val district: String,
    val description: String,
    val kind: ContractKind,
    val reward: Int,
    val timeLimitSec: Float,
    val heatOnStart: Int,
    val difficulty: Int, // 1..3
    val checkpoints: List<Waypoint>,
    val accent: Color
)

data class VehicleEntity(
    val uid: Int,
    val spec: VehicleSpec,
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var angle: Float = 0f,
    var speed: Float = 0f,
    var z: Float = 0f,
    var vz: Float = 0f,
    var steerInput: Float = 0f,
    var bodyColor: Color = spec.defaultColor,
    var stripeColor: Color = IvoryLight,
    var health: Float = spec.maxHealth,
    val isTraffic: Boolean = false,
    val isPatrol: Boolean = false,
    var aiTargetX: Float = 0f,
    var aiTargetY: Float = 0f,
    var aiStuckTimer: Float = 0f,
    var stunnedTimer: Float = 0f,
    var flashTimer: Float = 0f,
    var drifting: Boolean = false,
    var laneAxisVertical: Boolean = true,
    var laneDir: Int = 1,
    var laneCoord: Float = 0f,
    var hornCooldown: Float = 0f
)

data class PickupItem(
    val id: Int,
    val x: Float,
    val y: Float,
    val amount: Int,
    val isTurbo: Boolean = false,
    var active: Boolean = true,
    var respawnTimer: Float = 0f
)

data class Particle(
    var active: Boolean = false,
    var x: Float = 0f,
    var y: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var size: Float = 4f,
    var life: Float = 0f,
    var maxLife: Float = 1f,
    var color: Color = Color.White,
    var growRate: Float = 0f
)

data class SkidMark(
    var active: Boolean = false,
    var x1: Float = 0f,
    var y1: Float = 0f,
    var x2: Float = 0f,
    var y2: Float = 0f,
    var alpha: Float = 0.5f,
    var isNitro: Boolean = false
)

data class ShockwaveRing(
    var active: Boolean = false,
    var x: Float = 0f,
    var y: Float = 0f,
    var radius: Float = 0f,
    var maxRadius: Float = 260f,
    var life: Float = 0f,
    var maxLife: Float = 0.6f,
    var color: Color = ElectricTurquoise
)

data class FloatingText(
    var active: Boolean = false,
    var x: Float = 0f,
    var y: Float = 0f,
    var text: String = "",
    var color: Color = SunsetAmber,
    var life: Float = 0f,
    var maxLife: Float = 1.2f
)

enum class OverlayOutcome {
    NONE,
    PAUSED,
    BUSTED,
    WRECKED,
    JOB_COMPLETE,
    JOB_FAILED
}

data class ActiveJobState(
    val def: ContractDef,
    val checkpointIndex: Int = 0,
    val timeRemaining: Float = def.timeLimitSec,
    val stuntsHit: Int = 0
)

@Immutable
data class PersistentProgress(
    val cash: Int = 850,
    val bestScore: Int = 0,
    val selectedDriver: DriverId = DriverId.ELENA,
    val selectedVehicleId: String = "solana_gt",
    val selectedPaintIndex: Int = 0,
    val unlockedVehicles: Set<String> = setOf("solana_gt"),
    val speedLevel: Int = 1,
    val handlingLevel: Int = 1,
    val armorLevel: Int = 1,
    val nitroLevel: Int = 1,
    val completedContracts: Set<String> = emptySet(),
    val soundEnabled: Boolean = true
) {
    fun upgradeCost(level: Int): Int = when (level) {
        1 -> 600
        2 -> 1400
        3 -> 2800
        else -> 0
    }
}

enum class RadioStation(val displayName: String, val genre: String, val accent: Color) {
    OFF("RADIO OFF", "Ambient City", Color(0xFF7D74A3)),
    SOLANA_FM("SOLANA FM", "Sunset Synthwave", NeonCoral),
    PALM_GROOVE("PALM GROOVE", "Coastal Funk", ElectricTurquoise),
    NIGHT_DRIVE("NIGHT DRIVE", "Midnight Bass", SunsetAmber)
}

enum class NpcRole {
    TOURIST,
    EXECUTIVE,
    BEACHGOER,
    JOGGER,
    OFFICER
}

data class NpcEntity(
    val id: Int,
    val role: NpcRole,
    var x: Float,
    var y: Float,
    var angle: Float,
    var speed: Float,
    var homeX: Float,
    var homeY: Float,
    var targetX: Float,
    var targetY: Float,
    var walkPhase: Float,
    var shirtColor: Color,
    var hairColor: Color,
    var skinColor: Color,
    var panickedTimer: Float = 0f,
    var idleTimer: Float = 0f
)

data class PoliceHelicopter(
    var active: Boolean = false,
    var x: Float = 1600f,
    var y: Float = 1600f,
    var angle: Float = 0f,
    var rotorPhase: Float = 0f,
    var orbitPhase: Float = 0f,
    var spotlightX: Float = 1600f,
    var spotlightY: Float = 1600f
)

@Immutable
data class StreetLamp(
    val x: Float,
    val y: Float,
    val warm: Boolean = true
)

@Immutable
data class TrafficLightNode(
    val x: Float,
    val y: Float,
    val phaseOffset: Float
)

@Immutable
data class SpeedTrap(
    val id: Int,
    val x: Float,
    val y: Float,
    val name: String,
    val minMph: Int = 68
)

@Immutable
data class HudSnapshot(
    val cash: Int = 850,
    val sessionScore: Int = 0,
    val speedMph: Int = 0,
    val inVehicle: Boolean = true,
    val vehicleName: String = "SOLANA GT",
    val vehicleHealthRatio: Float = 1f,
    val playerHealthRatio: Float = 1f,
    val playerArmorRatio: Float = 1f,
    val nitroRatio: Float = 1f,
    val empReadyRatio: Float = 1f,
    val smokeReadyRatio: Float = 1f,
    val heatStars: Int = 0,
    val heatCoolingProgress: Float = 0f,
    val heliActive: Boolean = false,
    val nearVehiclePrompt: Boolean = false,
    val nearVehicleName: String = "",
    val nearRepairBay: Boolean = false,
    val activeDriver: DriverId = DriverId.ELENA,
    val districtName: String = "OCEANFRONT",
    val timeOfDayLabel: String = "SUNSET",
    val radioStation: RadioStation = RadioStation.SOLANA_FM,
    val hasGpsWaypoint: Boolean = false,
    val gpsDistanceMeters: Int = 0,
    val jobTitle: String? = null,
    val jobObjective: String? = null,
    val jobTimerSec: Int = 0,
    val jobProgressText: String? = null,
    val toastText: String? = null,
    val toastColor: Color = SunsetAmber,
    val overlay: OverlayOutcome = OverlayOutcome.NONE,
    val overlayReward: Int = 0,
    val overlayTitle: String = "",
    val overlaySubtitle: String = "",
    val soundEnabled: Boolean = true,
    val speedFlashAlpha: Float = 0f
)

val DecoPalette = listOf(DecoCoral, DecoMint, DecoButter, DecoCream, DecoPeach)
