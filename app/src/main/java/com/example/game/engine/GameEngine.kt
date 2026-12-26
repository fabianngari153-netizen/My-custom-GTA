package com.example.game.engine

import androidx.compose.ui.graphics.Color
import com.example.game.audio.SynthAudioEngine
import com.example.game.model.ActiveJobState
import com.example.game.model.ContractDef
import com.example.game.model.ContractKind
import com.example.game.model.DriverId
import com.example.game.model.FloatingText
import com.example.game.model.HudSnapshot
import com.example.game.model.NpcEntity
import com.example.game.model.NpcRole
import com.example.game.model.OverlayOutcome
import com.example.game.model.PaintSwatches
import com.example.game.model.Particle
import com.example.game.model.PatrolSpec
import com.example.game.model.PersistentProgress
import com.example.game.model.PickupItem
import com.example.game.model.PoliceHelicopter
import com.example.game.model.RadioStation
import com.example.game.model.ShockwaveRing
import com.example.game.model.SkidMark
import com.example.game.model.VehicleCatalog
import com.example.game.model.VehicleEntity
import com.example.game.model.VehicleSpec
import com.example.game.world.SolanaCityMap
import com.example.ui.theme.DecoButter
import com.example.ui.theme.DecoCoral
import com.example.ui.theme.DecoCream
import com.example.ui.theme.DecoLavender
import com.example.ui.theme.DecoMint
import com.example.ui.theme.DecoPeach
import com.example.ui.theme.ElectricTurquoise
import com.example.ui.theme.IvoryLight
import com.example.ui.theme.NeonCoral
import com.example.ui.theme.PalmEmerald
import com.example.ui.theme.SunsetAmber
import com.example.ui.theme.SunsetPeach
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

class GameEngine(
    private val audio: SynthAudioEngine,
    private val onProgressChanged: (PersistentProgress) -> Unit,
    private val onHaptic: (strong: Boolean) -> Unit
) {
    // Player input state (written from UI thread, read in step)
    @Volatile var joyX: Float = 0f
    @Volatile var joyY: Float = 0f
    @Volatile var gasPressed: Boolean = false
    @Volatile var driftPressed: Boolean = false
    @Volatile var nitroPressed: Boolean = false

    // Persistent progress mirror
    var progress: PersistentProgress = PersistentProgress()
        private set

    // World entities
    val vehicles = ArrayList<VehicleEntity>(40)
    val npcs = ArrayList<NpcEntity>(40)
    val heli = PoliceHelicopter()
    val pickups: MutableList<PickupItem> = SolanaCityMap.createInitialPickups()
    val particles = Array(220) { Particle() }
    val skidMarks = Array(280) { SkidMark() }
    val shockwaves = Array(10) { ShockwaveRing() }
    val floatingTexts = Array(28) { FloatingText() }

    private var particleCursor = 0
    private var skidCursor = 0
    private var shockCursor = 0
    private var textCursor = 0
    private var nextUid = 1

    // Player state
    var playerX = 2200f
        private set
    var playerY = 1720f
        private set
    var playerAngle = (-PI / 2).toFloat()
        private set
    var playerSpeed = 0f
        private set
    var playerWalkPhase = 0f
        private set
    var activeVehicle: VehicleEntity? = null
        private set
    var nearVehicle: VehicleEntity? = null
        private set

    // Meters & timers
    var nitro = 100f
        private set
    var playerHealth = 100f
        private set
    var playerArmor = 100f
        private set
    var empCooldown = 0f
        private set
    private val empMaxCooldown = 9f
    var smokeCooldown = 0f
        private set
    private val smokeMaxCooldown = 11f
    var smokeHideTimer = 0f
        private set
    private var speedFlashAlpha = 0f
    private var speedTrapCooldown = 0f
    var radioStation: RadioStation = RadioStation.SOLANA_FM
        private set
    var gpsWaypoint: Pair<Float, Float>? = null
        private set
    var heatStars = 0
        private set
    private var heatPoints = 0f
    private var outOfSightTimer = 0f
    private var bustedHoldTimer = 0f
    private var sessionScore = 0
    private var activeJob: ActiveJobState? = null
    private var repairBayCooldown = 0f
    private var driftRewardAccum = 0f
    private var lastStuntRampId = -1
    private var stuntRampCooldown = 0f
    private var overlay: OverlayOutcome = OverlayOutcome.NONE
    private var overlayTitle = ""
    private var overlaySubtitle = ""
    private var overlayReward = 0

    // Toast feedback
    private var toastText: String? = null
    private var toastColor: Color = SunsetAmber
    private var toastTimer = 0f

    // Camera & visual FX
    var camX = playerX
        private set
    var camY = playerY
        private set
    var camZoom = 1.0f
        private set
    var shakeMag = 0f
        private set
    var worldTime = 0f
        private set
    var dayCyclePhase = 0.25f // 0..1: 0.0 sunset, 0.45 dusk, 0.75 twilight neon
        private set

    private var collisionOut = FloatArray(2)
    private var hudEmitAccum = 0f
    private var patrolSpawnTimer = 2f
    private var lastSpeedMph = 0
    private val trafficColors = listOf(DecoMint, DecoButter, DecoCoral, DecoCream, DecoLavender, DecoPeach, IvoryLight)

    // Exposed live snapshot for HUD
    var hudSnapshot = HudSnapshot()
        private set

    fun syncProgress(newProgress: PersistentProgress) {
        progress = newProgress
        audio.enabled = newProgress.soundEnabled
        val v = activeVehicle
        if (v != null && !v.isPatrol && !v.isTraffic) {
            val swatch = PaintSwatches.getOrElse(newProgress.selectedPaintIndex) { PaintSwatches.first() }
            v.bodyColor = swatch.body
            v.stripeColor = swatch.stripe
        }
        rebuildHud()
    }

    fun startFreshSession(startJob: ContractDef? = null) {
        vehicles.clear()
        npcs.clear()
        npcs.addAll(SolanaCityMap.createInitialNpcs())
        heli.active = false
        particles.forEach { it.active = false }
        skidMarks.forEach { it.active = false }
        shockwaves.forEach { it.active = false }
        floatingTexts.forEach { it.active = false }
        pickups.clear()
        pickups.addAll(SolanaCityMap.createInitialPickups())

        val spawn = SolanaCityMap.spawnPoints.first()
        playerX = spawn.x + 36f
        playerY = spawn.y + 80f
        playerAngle = (-PI / 2).toFloat()
        camX = playerX
        camY = playerY
        camZoom = 0.96f
        shakeMag = 0f

        nitro = 100f
        playerHealth = 100f
        playerArmor = 100f
        empCooldown = 0f
        smokeCooldown = 0f
        smokeHideTimer = 0f
        speedFlashAlpha = 0f
        speedTrapCooldown = 0f
        gpsWaypoint = null
        heatStars = 0
        heatPoints = 0f
        outOfSightTimer = 0f
        bustedHoldTimer = 0f
        sessionScore = 0
        driftRewardAccum = 0f
        repairBayCooldown = 0f
        stuntRampCooldown = 0f
        lastStuntRampId = -1
        overlay = OverlayOutcome.NONE
        toastText = null
        toastTimer = 0f
        audio.setRadio(radioStation)

        // Spawn player's chosen ride from Garage
        val chosenSpec = VehicleCatalog.firstOrNull { it.id == progress.selectedVehicleId } ?: VehicleCatalog.first()
        val swatch = PaintSwatches.getOrElse(progress.selectedPaintIndex) { PaintSwatches.first() }
        val armorBonus = 1f + (progress.armorLevel - 1) * 0.25f
        val heroCar = VehicleEntity(
            uid = nextUid++,
            spec = chosenSpec,
            x = playerX,
            y = playerY,
            angle = playerAngle,
            bodyColor = swatch.body,
            stripeColor = swatch.stripe,
            health = chosenSpec.maxHealth * armorBonus
        )
        vehicles.add(heroCar)
        activeVehicle = heroCar

        // Parked showcase cars near districts so player can swap rides anytime!
        spawnParkedCar(VehicleCatalog[1], 2085f, 1340f, (PI / 2).toFloat(), ElectricTurquoise)
        spawnParkedCar(VehicleCatalog[2], 1480f, 1780f, 0f, DecoCream)
        spawnParkedCar(VehicleCatalog[3], 1580f, 445f, (PI / 2).toFloat(), SunsetAmber)
        spawnParkedCar(VehicleCatalog[0], 770f, 2190f, 0f, NeonCoral)

        // Populate living traffic around Solana Bay
        repeat(11) { idx ->
            spawnTrafficCar(idx)
        }

        if (startJob != null) {
            beginContract(startJob)
        } else {
            activeJob = null
            showToast("CRUISE SOLANA BAY", ElectricTurquoise, 2.2f)
        }
        rebuildHud()
    }

    private fun spawnParkedCar(spec: VehicleSpec, x: Float, y: Float, angle: Float, color: Color) {
        vehicles.add(
            VehicleEntity(
                uid = nextUid++,
                spec = spec,
                x = x,
                y = y,
                angle = angle,
                bodyColor = color,
                stripeColor = IvoryLight,
                health = spec.maxHealth
            )
        )
    }

    private fun spawnTrafficCar(seedIndex: Int) {
        val spec = VehicleCatalog[seedIndex % 3]
        val vertical = seedIndex % 2 == 0
        val roadCenter = if (vertical) {
            SolanaCityMap.verticalRoadCenters[seedIndex % SolanaCityMap.verticalRoadCenters.size]
        } else {
            SolanaCityMap.horizontalRoadCenters[seedIndex % 4]
        }
        val dir = if (Random.nextBoolean()) 1 else -1
        val laneOffset = 34f * dir
        val along = 460f + (seedIndex * 230f) % 1800f
        val x = if (vertical) roadCenter + laneOffset else along
        val y = if (vertical) along else roadCenter + laneOffset
        val angle = if (vertical) {
            if (dir > 0) (PI / 2).toFloat() else (-PI / 2).toFloat()
        } else {
            if (dir > 0) 0f else PI.toFloat()
        }
        vehicles.add(
            VehicleEntity(
                uid = nextUid++,
                spec = spec,
                x = x,
                y = y,
                angle = angle,
                speed = 135f,
                bodyColor = trafficColors[seedIndex % trafficColors.size],
                stripeColor = IvoryLight.copy(alpha = 0.65f),
                isTraffic = true,
                laneAxisVertical = vertical,
                laneDir = dir,
                laneCoord = roadCenter + laneOffset
            )
        )
    }

    fun beginContract(contract: ContractDef) {
        activeJob = ActiveJobState(def = contract, checkpointIndex = 0, timeRemaining = contract.timeLimitSec)
        overlay = OverlayOutcome.NONE
        if (contract.heatOnStart > heatStars) {
            setHeatLevel(contract.heatOnStart)
        }
        showToast("JOB: ${contract.title}", contract.accent, 2.5f)
        audio.playRepaint()
        rebuildHud()
    }

    fun cancelActiveJob() {
        activeJob = null
        showToast("FREE ROAM", ElectricTurquoise, 1.8f)
        rebuildHud()
    }

    fun togglePause() {
        overlay = when (overlay) {
            OverlayOutcome.NONE -> OverlayOutcome.PAUSED
            OverlayOutcome.PAUSED -> OverlayOutcome.NONE
            else -> overlay
        }
        rebuildHud()
    }

    fun switchDriver(driver: DriverId) {
        if (progress.selectedDriver == driver) return
        progress = progress.copy(selectedDriver = driver)
        onProgressChanged(progress)
        showToast("${driver.displayName} TAKES THE WHEEL", driver.accent, 1.8f)
        audio.playPickup()
        rebuildHud()
    }

    fun toggleSound() {
        val next = !progress.soundEnabled
        progress = progress.copy(soundEnabled = next)
        audio.enabled = next
        onProgressChanged(progress)
        rebuildHud()
    }

    fun respawnAfterFail() {
        val currentJob = activeJob?.def
        startFreshSession(if (overlay == OverlayOutcome.JOB_FAILED) currentJob else null)
    }

    fun toggleEnterExitVehicle() {
        if (overlay != OverlayOutcome.NONE) return
        val current = activeVehicle
        if (current != null) {
            // Exit vehicle onto driver side
            val sideX = -sin(current.angle) * (current.spec.width * 0.95f + 12f)
            val sideY = cos(current.angle) * (current.spec.width * 0.95f + 12f)
            SolanaCityMap.resolveCollision(current.x + sideX, current.y + sideY, 16f, collisionOut)
            playerX = collisionOut[0]
            playerY = collisionOut[1]
            playerAngle = current.angle
            playerSpeed = 0f
            current.speed *= 0.45f
            activeVehicle = null
            audio.playEnterCar()
            onHaptic(false)
            showToast("ON FOOT", IvoryLight, 1.1f)
        } else {
            val target = nearVehicle ?: return
            activeVehicle = target
            playerX = target.x
            playerY = target.y
            playerAngle = target.angle
            audio.playEnterCar()
            onHaptic(false)
            if (target.isPatrol) {
                addHeat(120f)
                showToast("PATROL INTERCEPTOR!", NeonCoral, 1.8f)
            } else {
                showToast(target.spec.name, ElectricTurquoise, 1.4f)
            }
        }
        rebuildHud()
    }

    fun triggerEmpPulse() {
        if (overlay != OverlayOutcome.NONE || empCooldown > 0f) return
        empCooldown = empMaxCooldown
        spawnShockwave(playerX, playerY, 310f, ElectricTurquoise)
        spawnBurst(playerX, playerY, 18, ElectricTurquoise, 180f, 5f)
        shakeMag = maxOf(shakeMag, 9f)
        audio.playEmp()
        onHaptic(true)

        var stunned = 0
        for (v in vehicles) {
            if (v === activeVehicle) continue
            val dx = v.x - playerX
            val dy = v.y - playerY
            val dist = hypot(dx, dy)
            if (dist < 300f && dist > 1f) {
                val push = (1f - dist / 300f) * 320f
                v.vx += (dx / dist) * push
                v.vy += (dy / dist) * push
                v.speed *= 0.2f
                v.stunnedTimer = 3.6f
                if (v.isPatrol) {
                    stunned++
                    spawnBurst(v.x, v.y, 10, SunsetAmber, 120f, 4f)
                }
            }
        }
        if (stunned > 0) {
            addCash(150 * stunned, playerX, playerY - 34f, "EMP +$${150 * stunned}", ElectricTurquoise)
        } else {
            showToast("EMP PULSE", ElectricTurquoise, 1.0f)
        }
        rebuildHud()
    }

    fun honkHorn() {
        if (overlay != OverlayOutcome.NONE) return
        audio.playHorn()
        spawnShockwave(playerX, playerY, 160f, SunsetAmber)
        onHaptic(false)
        // Alert nearby pedestrians and nudge traffic
        for (npc in npcs) {
            if (npc.role == NpcRole.OFFICER) continue
            if (hypot(npc.x - playerX, npc.y - playerY) < 240f) {
                npc.panickedTimer = 2.6f
            }
        }
        for (v in vehicles) {
            if (v !== activeVehicle && v.isTraffic && hypot(v.x - playerX, v.y - playerY) < 180f) {
                v.speed = (v.speed * 0.4f).coerceAtLeast(30f)
            }
        }
    }

    fun triggerSmokeScreen() {
        if (overlay != OverlayOutcome.NONE || smokeCooldown > 0f) return
        smokeCooldown = smokeMaxCooldown
        smokeHideTimer = 4.5f
        audio.playSmoke()
        onHaptic(false)
        spawnBurst(playerX, playerY, 26, Color(0xFFDAD5CE), 160f, 14f)
        spawnShockwave(playerX, playerY, 190f, Color(0xFFEAE6DF))
        for (v in vehicles) {
            if (v.isPatrol && hypot(v.x - playerX, v.y - playerY) < 340f) {
                v.stunnedTimer = maxOf(v.stunnedTimer, 2.4f)
            }
        }
        showToast("SMOKE DEPLOYED • STEALTH", IvoryLight, 1.8f)
        rebuildHud()
    }

    fun setRadioStation(station: RadioStation) {
        radioStation = station
        audio.setRadio(station)
        showToast(station.displayName, station.accent, 1.4f)
        rebuildHud()
    }

    fun setGpsWaypoint(x: Float, y: Float, label: String = "GPS PIN") {
        gpsWaypoint = x to y
        showToast("ROUTE: $label", ElectricTurquoise, 1.8f)
        audio.playPickup()
        rebuildHud()
    }

    fun clearGpsWaypoint() {
        gpsWaypoint = null
        rebuildHud()
    }

    fun activeJobTarget(): Pair<Float, Float>? {
        val job = activeJob
        if (job != null && job.def.kind != ContractKind.HEAT_SURVIVAL) {
            val cp = job.def.checkpoints.getOrNull(job.checkpointIndex)
            if (cp != null) return cp.x to cp.y
        }
        return gpsWaypoint
    }

    fun step(rawDt: Float) {
        val dt = rawDt.coerceIn(0f, 0.05f)
        if (overlay != OverlayOutcome.NONE) {
            updateParticles(dt * 0.25f)
            return
        }

        worldTime += dt
        dayCyclePhase = (dayCyclePhase + dt * 0.0085f) % 1f
        if (toastTimer > 0f) {
            toastTimer -= dt
            if (toastTimer <= 0f) toastText = null
        }
        if (empCooldown > 0f) empCooldown = (empCooldown - dt).coerceAtLeast(0f)
        if (smokeCooldown > 0f) smokeCooldown = (smokeCooldown - dt).coerceAtLeast(0f)
        if (smokeHideTimer > 0f) {
            smokeHideTimer = (smokeHideTimer - dt).coerceAtLeast(0f)
            if (Random.nextFloat() < 0.35f) {
                spawnParticle(playerX + jitter(18f), playerY + jitter(18f), jitter(20f), jitter(20f), 11f, 0.7f, Color(0xFFD5D1C8), 16f)
            }
        }
        if (speedFlashAlpha > 0f) speedFlashAlpha = (speedFlashAlpha - dt * 2.4f).coerceAtLeast(0f)
        if (speedTrapCooldown > 0f) speedTrapCooldown = (speedTrapCooldown - dt).coerceAtLeast(0f)
        if (repairBayCooldown > 0f) repairBayCooldown -= dt
        if (stuntRampCooldown > 0f) stuntRampCooldown -= dt

        // Update player vehicle OR on-foot avatar
        val driven = activeVehicle
        if (driven != null) {
            updateDrivenVehicle(driven, dt)
        } else {
            updatePlayerOnFoot(dt)
        }

        // Update traffic, patrols, citizens, foot officers, helicopter
        updateOtherVehicles(dt)
        updateNpcs(dt)
        updateHelicopter(dt)
        resolveVehicleToVehicleCollisions()

        // Heat & patrol spawning
        updateHeatAndPatrols(dt)

        // Pickups, repair bays, stunt ramps, speed traps, contract progression
        updatePickups(dt)
        updateRepairBays()
        updateStuntRamps()
        updateSpeedTraps()
        updateActiveJob(dt)

        // Clear custom GPS when reached
        gpsWaypoint?.let { (gx, gy) ->
            if (hypot(gx - playerX, gy - playerY) < 90f) {
                gpsWaypoint = null
                showToast("ARRIVED AT DESTINATION", PalmEmerald, 1.8f)
                audio.playPickup()
            }
        }

        // FX updates
        updateParticles(dt)
        updateCamera(dt)

        hudEmitAccum += dt
        if (hudEmitAccum >= 0.06f) {
            hudEmitAccum = 0f
            rebuildHud()
        }
    }

    private fun updateDrivenVehicle(v: VehicleEntity, dt: Float) {
        val speedMult = 1f + (progress.speedLevel - 1) * 0.11f
        val handlingMult = 1f + (progress.handlingLevel - 1) * 0.12f
        val nitroDrainMult = 1f - (progress.nitroLevel - 1) * 0.14f
        val nitroRegenMult = 1f + (progress.nitroLevel - 1) * 0.22f

        val joyMag = hypot(joyX, joyY).coerceIn(0f, 1f)
        val wantNitro = nitroPressed && nitro > 2f && (joyMag > 0.1f || gasPressed || v.speed > 40f)
        if (wantNitro) {
            nitro = (nitro - 32f * nitroDrainMult * dt).coerceAtLeast(0f)
            if (v.speed < 180f) v.speed += 320f * dt
        } else {
            nitro = (nitro + 11f * nitroRegenMult * dt).coerceAtMost(100f)
        }

        val maxSpd = v.spec.maxSpeed * speedMult * (if (wantNitro) 1.42f else 1f)
        val accel = v.spec.accel * speedMult * (if (wantNitro) 1.65f else 1f)

        // Absolute intuitive steering via joystick + throttle
        val throttle = when {
            wantNitro -> 1f
            gasPressed -> 1f
            joyMag > 0.18f -> joyMag * 0.92f
            else -> 0f
        }

        if (joyMag > 0.15f) {
            val targetAngle = atan2(joyY, joyX)
            val delta = wrapAngle(targetAngle - v.angle)
            val turnRate = v.spec.handling * handlingMult * (if (driftPressed) 1.45f else 1f) *
                (0.58f + (v.speed.coerceAtLeast(0f) / 380f).coerceAtMost(0.65f))
            val stepTurn = (delta).coerceIn(-turnRate * dt, turnRate * dt)
            v.angle = wrapAngle(v.angle + stepTurn)
            v.steerInput = (delta / 1.2f).coerceIn(-1f, 1f)
        } else {
            v.steerInput *= 0.85f
        }

        if (driftPressed && !gasPressed && !wantNitro && joyMag < 0.2f) {
            // Braking / reversing
            v.speed -= accel * 1.15f * dt
            v.speed = v.speed.coerceAtLeast(-160f)
        } else if (throttle > 0f) {
            v.speed += accel * throttle * dt
            if (v.speed > maxSpd) v.speed -= (v.speed - maxSpd) * 4f * dt
        } else {
            val drag = if (driftPressed) 2.5f else 1.55f
            v.speed *= (1f - drag * dt).coerceAtLeast(0f)
            if (abs(v.speed) < 6f) v.speed = 0f
        }

        // Arcade drift velocity blending
        val fx = cos(v.angle)
        val fy = sin(v.angle)
        val desiredVx = fx * v.speed
        val desiredVy = fy * v.speed
        val grip = if (driftPressed || v.z > 2f) 2.7f else 6.8f
        v.vx += (desiredVx - v.vx) * (grip * dt).coerceAtMost(1f)
        v.vy += (desiredVy - v.vy) * (grip * dt).coerceAtMost(1f)

        val prevX = v.x
        val prevY = v.y
        v.x += v.vx * dt
        v.y += v.vy * dt

        // Airborne jump physics
        if (v.z > 0f || v.vz > 0f) {
            v.vz -= 540f * dt
            v.z += v.vz * dt
            if (v.z <= 0f) {
                v.z = 0f
                v.vz = 0f
                shakeMag = maxOf(shakeMag, 6f)
                spawnBurst(v.x, v.y, 10, BeachSandColor, 95f, 5f)
                audio.playBump(0.45f)
            }
        }

        // Collision with buildings/bounds (ignore low walls when airborne!)
        if (v.z < 26f) {
            val hit = SolanaCityMap.resolveCollision(v.x, v.y, v.spec.width * 0.56f, collisionOut)
            if (hit) {
                val impactSpeed = hypot(v.vx, v.vy)
                v.x = collisionOut[0]
                v.y = collisionOut[1]
                v.vx *= 0.35f
                v.vy *= 0.35f
                v.speed *= 0.42f
                if (impactSpeed > 150f) {
                    val dmg = (impactSpeed - 140f) * 0.025f
                    applyPlayerVehicleDamage(dmg, v)
                    spawnBurst(v.x, v.y, 7, SunsetAmber, 130f, 3.5f)
                    shakeMag = maxOf(shakeMag, (impactSpeed / 110f).coerceAtMost(9f))
                    audio.playBump((impactSpeed / 480f).coerceIn(0.3f, 1f))
                    onHaptic(false)
                }
            }
        }

        // Detect drift slip & leave skid marks + smoke + drift cash!
        val lateralSpeed = abs(-fy * v.vx + fx * v.vy)
        v.drifting = (driftPressed && v.speed > 130f && v.z <= 1f) || (lateralSpeed > 115f && v.z <= 1f)
        if (v.drifting || wantNitro) {
            val rx = -fy * (v.spec.width * 0.34f)
            val ry = fx * (v.spec.width * 0.34f)
            val back = -v.spec.length * 0.32f
            val bx = v.x + fx * back
            val by = v.y + fy * back
            val pbx = prevX + fx * back
            val pby = prevY + fy * back
            addSkid(pbx + rx, pby + ry, bx + rx, by + ry, wantNitro)
            addSkid(pbx - rx, pby - ry, bx - rx, by - ry, wantNitro)
            if (wantNitro) {
                spawnParticle(bx, by, -fx * 110f + jitter(40f), -fy * 110f + jitter(40f), 6.5f, 0.24f, ElectricTurquoise, 8f)
                spawnParticle(bx, by, -fx * 90f + jitter(30f), -fy * 90f + jitter(30f), 5f, 0.18f, SunsetAmber, 5f)
            } else {
                spawnParticle(bx + rx, by + ry, jitter(25f), jitter(25f), 6f, 0.42f, Color(0xFFE5DFD3), 12f)
                driftRewardAccum += dt
                if (driftRewardAccum > 0.65f) {
                    driftRewardAccum = 0f
                    addCash(35, v.x, v.y - 36f, "+$35 DRIFT", SunsetAmber)
                }
            }
        }

        // High speed near Oceanfront generates slight thrill Heat
        if (v.speed > 470f && SolanaCityMap.isOnRoad(v.x, v.y) && heatStars == 0) {
            addHeat(22f * dt)
        }

        // Slow water hazard pushback on East beach surf
        if (v.x > SolanaCityMap.OCEAN_X - 40f && v.z < 5f) {
            v.vx -= 220f * dt
        }

        playerX = v.x
        playerY = v.y
        playerAngle = v.angle
        playerSpeed = hypot(v.vx, v.vy)
        lastSpeedMph = (playerSpeed * 0.22f).toInt().coerceAtMost(195)
        nearVehicle = null
    }

    private fun updatePlayerOnFoot(dt: Float) {
        val joyMag = hypot(joyX, joyY).coerceIn(0f, 1f)
        val sprinting = nitroPressed && nitro > 2f && joyMag > 0.1f
        if (sprinting) {
            nitro = (nitro - 18f * dt).coerceAtLeast(0f)
        } else {
            nitro = (nitro + 18f * dt).coerceAtMost(100f)
        }

        val moveSpeed = (if (sprinting) 250f else 175f) * joyMag
        if (joyMag > 0.1f) {
            val targetAngle = atan2(joyY, joyX)
            val delta = wrapAngle(targetAngle - playerAngle)
            playerAngle = wrapAngle(playerAngle + delta * (12f * dt).coerceAtMost(1f))
            playerX += (joyX / joyMag) * moveSpeed * dt
            playerY += (joyY / joyMag) * moveSpeed * dt
            playerWalkPhase += dt * (if (sprinting) 15f else 10f)
        }
        playerSpeed = moveSpeed
        lastSpeedMph = (moveSpeed * 0.08f).toInt()

        SolanaCityMap.resolveCollision(playerX, playerY, 15f, collisionOut)
        playerX = collisionOut[0]
        playerY = collisionOut[1]

        // Find nearest drivable vehicle for RIDE button
        var best: VehicleEntity? = null
        var bestDist = 115f
        for (v in vehicles) {
            val d = hypot(v.x - playerX, v.y - playerY)
            if (d < bestDist) {
                bestDist = d
                best = v
            }
        }
        nearVehicle = best
    }

    private fun updateOtherVehicles(dt: Float) {
        for (v in vehicles) {
            if (v === activeVehicle) continue

            if (v.flashTimer > 0f) v.flashTimer -= dt
            if (v.stunnedTimer > 0f) {
                v.stunnedTimer -= dt
                v.vx *= (1f - 3f * dt).coerceAtLeast(0f)
                v.vy *= (1f - 3f * dt).coerceAtLeast(0f)
                v.x += v.vx * dt
                v.y += v.vy * dt
                SolanaCityMap.resolveCollision(v.x, v.y, v.spec.width * 0.56f, collisionOut)
                v.x = collisionOut[0]
                v.y = collisionOut[1]
                continue
            }

            if (v.isPatrol) {
                updatePatrolAI(v, dt)
            } else if (v.isTraffic) {
                updateTrafficAI(v, dt)
            } else {
                // Parked car settles smoothly
                v.vx *= (1f - 4f * dt).coerceAtLeast(0f)
                v.vy *= (1f - 4f * dt).coerceAtLeast(0f)
                v.speed *= (1f - 4f * dt).coerceAtLeast(0f)
                v.x += v.vx * dt
                v.y += v.vy * dt
            }
        }
    }

    private fun updateTrafficAI(v: VehicleEntity, dt: Float) {
        val targetSpeed = 135f
        val dPlayer = hypot(v.x - playerX, v.y - playerY)
        val slowForPlayer = dPlayer < 120f && (activeVehicle !== null)
        val desiredSpeed = if (slowForPlayer) 55f else targetSpeed
        v.speed += (desiredSpeed - v.speed) * (2.5f * dt).coerceAtMost(1f)

        val fx = cos(v.angle)
        val fy = sin(v.angle)
        v.vx = fx * v.speed
        v.vy = fy * v.speed
        v.x += v.vx * dt
        v.y += v.vy * dt

        // Turn cleanly around outer roads
        if (v.laneAxisVertical) {
            if (v.y < 320f) { v.laneDir = 1; v.angle = (PI / 2).toFloat() }
            if (v.y > 2240f) { v.laneDir = -1; v.angle = (-PI / 2).toFloat() }
            if (v.x < 850f && v.y > 2180f) { v.laneDir = -1; v.angle = (-PI / 2).toFloat() }
        } else {
            if (v.x < 300f) { v.laneDir = 1; v.angle = 0f }
            if (v.x > 2210f) { v.laneDir = -1; v.angle = PI.toFloat() }
        }

        if (SolanaCityMap.resolveCollision(v.x, v.y, v.spec.width * 0.54f, collisionOut)) {
            v.x = collisionOut[0]
            v.y = collisionOut[1]
            v.laneDir = -v.laneDir
            v.angle = wrapAngle(v.angle + PI.toFloat())
        }
    }

    private fun updatePatrolAI(v: VehicleEntity, dt: Float) {
        if (heatStars <= 0) {
            // Cruise away gracefully when heat is gone
            v.speed += (120f - v.speed) * dt
            v.x += cos(v.angle) * v.speed * dt
            v.y += sin(v.angle) * v.speed * dt
            if (SolanaCityMap.resolveCollision(v.x, v.y, v.spec.width * 0.54f, collisionOut)) {
                v.x = collisionOut[0]
                v.y = collisionOut[1]
                v.angle = wrapAngle(v.angle + 1.4f)
            }
            return
        }

        val dx = playerX - v.x
        val dy = playerY - v.y
        val dist = hypot(dx, dy)
        val chaseSpeed = (290f + heatStars * 34f).coerceAtMost(460f)
        val desiredAngle = atan2(dy, dx)
        val delta = wrapAngle(desiredAngle - v.angle)
        v.angle = wrapAngle(v.angle + delta.coerceIn(-2.8f * dt, 2.8f * dt))

        v.speed += (chaseSpeed - v.speed) * (2.6f * dt).coerceAtMost(1f)
        v.vx = cos(v.angle) * v.speed
        v.vy = sin(v.angle) * v.speed
        v.x += v.vx * dt
        v.y += v.vy * dt

        if (SolanaCityMap.resolveCollision(v.x, v.y, v.spec.width * 0.54f, collisionOut)) {
            v.x = collisionOut[0]
            v.y = collisionOut[1]
            v.aiStuckTimer += dt
            // Slide around block corners instead of stalling
            val slide = if (sin(desiredAngle - v.angle) >= 0) 1.3f else -1.3f
            v.angle = wrapAngle(v.angle + slide * dt * 3.5f)
            if (v.aiStuckTimer > 0.6f) {
                v.aiStuckTimer = 0f
                v.angle = wrapAngle(v.angle + (if (Random.nextBoolean()) 1.57f else -1.57f))
            }
        } else {
            v.aiStuckTimer = 0f
        }

        if (dist < 420f) {
            audio.playSirenChirp()
        }
    }

    private fun resolveVehicleToVehicleCollisions() {
        val count = vehicles.size
        for (i in 0 until count) {
            val a = vehicles[i]
            if (a.z > 22f) continue
            for (j in i + 1 until count) {
                val b = vehicles[j]
                if (b.z > 22f) continue
                val dx = b.x - a.x
                val dy = b.y - a.y
                val minDist = (a.spec.width + b.spec.width) * 0.62f
                val distSq = dx * dx + dy * dy
                if (distSq < minDist * minDist && distSq > 0.001f) {
                    val dist = kotlin.math.sqrt(distSq)
                    val nx = dx / dist
                    val ny = dy / dist
                    val overlap = (minDist - dist) * 0.5f
                    a.x -= nx * overlap
                    a.y -= ny * overlap
                    b.x += nx * overlap
                    b.y += ny * overlap

                    val relSpeed = hypot(b.vx - a.vx, b.vy - a.vy)
                    if (relSpeed > 65f) {
                        val impulse = relSpeed * 0.42f
                        a.vx -= nx * impulse
                        a.vy -= ny * impulse
                        b.vx += nx * impulse
                        b.vy += ny * impulse
                        a.speed *= 0.68f
                        b.speed *= 0.68f

                        val playerInvolved = (a === activeVehicle || b === activeVehicle)
                        if (playerInvolved) {
                            val other = if (a === activeVehicle) b else a
                            val hero = if (a === activeVehicle) a else b
                            spawnBurst((a.x + b.x) * 0.5f, (a.y + b.y) * 0.5f, 8, SunsetAmber, 140f, 3.5f)
                            shakeMag = maxOf(shakeMag, (relSpeed / 100f).coerceAtMost(8f))
                            audio.playBump((relSpeed / 400f).coerceIn(0.3f, 1f))
                            onHaptic(other.isPatrol)
                            if (other.isPatrol) {
                                applyPlayerVehicleDamage(6.5f, hero)
                            } else {
                                applyPlayerVehicleDamage(3.2f, hero)
                                addHeat(36f)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun updateHeatAndPatrols(dt: Float) {
        val maxPatrols = when (heatStars) {
            0 -> 0
            1 -> 1
            2 -> 2
            3 -> 3
            4 -> 4
            else -> 5
        }
        val currentPatrols = vehicles.count { it.isPatrol }
        if (currentPatrols < maxPatrols) {
            patrolSpawnTimer -= dt
            if (patrolSpawnTimer <= 0f) {
                patrolSpawnTimer = 2.8f
                spawnPatrolNearPlayer()
            }
        } else if (heatStars == 0 && currentPatrols > 0) {
            // Clean up patrols far from player
            vehicles.removeAll { it.isPatrol && hypot(it.x - playerX, it.y - playerY) > 900f }
        }

        if (heatStars > 0) {
            var nearestPatrolDist = Float.MAX_VALUE
            for (v in vehicles) {
                if (v.isPatrol && v.stunnedTimer <= 0f) {
                    val d = hypot(v.x - playerX, v.y - playerY)
                    if (d < nearestPatrolDist) nearestPatrolDist = d
                }
            }

            // Intercepted / Busted check when pinned slow near patrol
            if (nearestPatrolDist < 88f && playerSpeed < 68f) {
                bustedHoldTimer += dt
                if (bustedHoldTimer >= 1.55f) {
                    triggerOutcome(
                        OverlayOutcome.BUSTED,
                        "INTERCEPTED",
                        "Patrol boxed you in! Fine deducted.",
                        -(150 + heatStars * 75)
                    )
                    audio.playBusted()
                    return
                }
            } else {
                bustedHoldTimer = (bustedHoldTimer - dt * 1.4f).coerceAtLeast(0f)
            }

            // Out-of-sight cooldown (pause heat drop during HEAT_SURVIVAL job!)
            val isSurvival = activeJob?.def?.kind == ContractKind.HEAT_SURVIVAL
            if (!isSurvival && nearestPatrolDist > 520f) {
                outOfSightTimer += dt
                if (outOfSightTimer >= 9.5f) {
                    heatStars = 0
                    heatPoints = 0f
                    outOfSightTimer = 0f
                    showToast("HEAT CLEARED +$250", PalmEmerald, 2.2f)
                    addCash(250, playerX, playerY - 40f, "EVADED +$250", PalmEmerald)
                    audio.playRepaint()
                }
            } else {
                outOfSightTimer = 0f
            }
        }
    }

    private fun spawnPatrolNearPlayer() {
        val angle = Random.nextFloat() * (2f * PI.toFloat())
        val dist = 640f + Random.nextFloat() * 180f
        val sx = (playerX + cos(angle) * dist).coerceIn(120f, SolanaCityMap.OCEAN_X - 120f)
        val sy = (playerY + sin(angle) * dist).coerceIn(120f, SolanaCityMap.PLAYABLE_MAX_Y - 120f)
        SolanaCityMap.resolveCollision(sx, sy, 32f, collisionOut)
        vehicles.add(
            VehicleEntity(
                uid = nextUid++,
                spec = PatrolSpec,
                x = collisionOut[0],
                y = collisionOut[1],
                angle = atan2(playerY - collisionOut[1], playerX - collisionOut[0]),
                speed = 210f,
                bodyColor = PatrolSpec.defaultColor,
                stripeColor = IvoryLight,
                isPatrol = true
            )
        )
    }

    private fun updatePickups(dt: Float) {
        for (p in pickups) {
            if (!p.active) {
                p.respawnTimer -= dt
                if (p.respawnTimer <= 0f) p.active = true
                continue
            }
            if (hypot(p.x - playerX, p.y - playerY) < 54f) {
                p.active = false
                p.respawnTimer = 28f
                audio.playPickup()
                onHaptic(false)
                if (p.isTurbo) {
                    nitro = (nitro + 55f).coerceAtMost(100f)
                    spawnFloatingText(p.x, p.y - 24f, "+NITRO", ElectricTurquoise)
                    spawnBurst(p.x, p.y, 12, ElectricTurquoise, 140f, 4f)
                } else {
                    addCash(p.amount, p.x, p.y - 24f, "+$${p.amount}", SunsetAmber)
                    spawnBurst(p.x, p.y, 12, SunsetAmber, 130f, 4f)
                }
            }
        }
    }

    private fun updateRepairBays() {
        val car = activeVehicle ?: return
        if (repairBayCooldown > 0f) return
        for (bay in SolanaCityMap.repairBays) {
            if (hypot(bay.x - car.x, bay.y - car.y) < bay.radius) {
                repairBayCooldown = 6f
                val armorBonus = 1f + (progress.armorLevel - 1) * 0.25f
                car.health = car.spec.maxHealth * armorBonus
                nitro = 100f
                val nextPaintIdx = (progress.selectedPaintIndex + 1) % PaintSwatches.size
                val nextSwatch = PaintSwatches[nextPaintIdx]
                car.bodyColor = nextSwatch.body
                car.stripeColor = nextSwatch.stripe
                heatStars = 0
                heatPoints = 0f
                outOfSightTimer = 0f
                spawnShockwave(bay.x, bay.y, 150f, PalmEmerald)
                spawnBurst(car.x, car.y, 16, PalmEmerald, 140f, 4.5f)
                audio.playRepaint()
                showToast("FRESH COAT • HEAT CLEARED", PalmEmerald, 2.2f)
                return
            }
        }
    }

    private fun updateStuntRamps() {
        val car = activeVehicle ?: return
        if (car.z > 4f || car.speed < 200f) return
        for (ramp in SolanaCityMap.stuntRamps) {
            if (ramp.id == lastStuntRampId && stuntRampCooldown > 0f) continue
            if (hypot(ramp.x - car.x, ramp.y - car.y) < 48f) {
                lastStuntRampId = ramp.id
                stuntRampCooldown = 2.4f
                car.vz = 260f + (car.speed / 4f)
                car.z = 6f
                spawnBurst(car.x, car.y, 14, SunsetAmber, 160f, 4.5f)
                spawnShockwave(ramp.x, ramp.y, 110f, SunsetAmber)
                audio.playStuntLaunch()
                onHaptic(true)
                addCash(300, car.x, car.y - 44f, "STUNT AIR +$300!", SunsetAmber)
                addHeat(45f)

                val job = activeJob
                if (job != null && job.def.kind == ContractKind.STUNT_RUN) {
                    val nextIdx = job.checkpointIndex + 1
                    if (nextIdx >= job.def.checkpoints.size) {
                        completeActiveJob()
                    } else {
                        activeJob = job.copy(checkpointIndex = nextIdx, stuntsHit = job.stuntsHit + 1)
                        showToast("RAMP ${nextIdx}/${job.def.checkpoints.size} CLEARED!", SunsetAmber, 1.8f)
                    }
                }
                return
            }
        }
    }

    private fun updateActiveJob(dt: Float) {
        val job = activeJob ?: return
        val remaining = job.timeRemaining - dt
        if (remaining <= 0f) {
            if (job.def.kind == ContractKind.HEAT_SURVIVAL) {
                completeActiveJob()
            } else {
                triggerOutcome(
                    OverlayOutcome.JOB_FAILED,
                    "TIME EXPIRED",
                    "The coastal window closed. Retry?",
                    0
                )
                audio.playBusted()
            }
            return
        }
        activeJob = job.copy(timeRemaining = remaining)

        if (job.def.kind != ContractKind.HEAT_SURVIVAL && job.def.kind != ContractKind.STUNT_RUN) {
            val cp = job.def.checkpoints.getOrNull(job.checkpointIndex) ?: return
            if (hypot(cp.x - playerX, cp.y - playerY) < 78f) {
                spawnShockwave(cp.x, cp.y, 160f, job.def.accent)
                audio.playPickup()
                onHaptic(false)
                val nextIdx = job.checkpointIndex + 1
                if (nextIdx >= job.def.checkpoints.size) {
                    completeActiveJob()
                } else {
                    activeJob = activeJob?.copy(checkpointIndex = nextIdx)
                    addCash(200, cp.x, cp.y - 30f, "DROP +$200", job.def.accent)
                }
            }
        }
    }

    private fun completeActiveJob() {
        val job = activeJob ?: return
        val timeBonus = (job.timeRemaining * 15f).toInt().coerceAtLeast(0)
        val total = job.def.reward + timeBonus
        activeJob = null
        heatStars = 0
        heatPoints = 0f
        progress = progress.copy(
            completedContracts = progress.completedContracts + job.def.id
        )
        addCash(total, playerX, playerY - 40f, "JOB +$$total", PalmEmerald)
        audio.playJobComplete()
        onHaptic(true)
        triggerOutcome(
            OverlayOutcome.JOB_COMPLETE,
            "JOB COMPLETE",
            "${job.def.title} • +$${timeBonus} Speed Bonus",
            total
        )
    }

    private fun applyPlayerVehicleDamage(amount: Float, v: VehicleEntity) {
        val armorReduction = 1f - (progress.armorLevel - 1) * 0.12f
        v.health = (v.health - amount * armorReduction).coerceAtLeast(0f)
        if (v.health <= 0f) {
            spawnBurst(v.x, v.y, 26, SunsetPeach, 220f, 6f)
            triggerOutcome(
                OverlayOutcome.WRECKED,
                "RIDE TOTALED",
                "Roll out a fresh ride from the garage.",
                0
            )
            audio.playBusted()
        }
    }

    private fun addHeat(points: Float) {
        heatPoints = (heatPoints + points).coerceAtMost(520f)
        val nextStars = when {
            heatPoints >= 420f -> 5
            heatPoints >= 310f -> 4
            heatPoints >= 200f -> 3
            heatPoints >= 100f -> 2
            heatPoints >= 30f -> 1
            else -> 0
        }
        if (nextStars > heatStars) {
            heatStars = nextStars
            outOfSightTimer = 0f
            showToast("HEAT LEVEL $heatStars", NeonCoral, 1.6f)
        }
    }

    private fun setHeatLevel(stars: Int) {
        heatStars = stars.coerceIn(0, 5)
        heatPoints = when (heatStars) {
            1 -> 45f
            2 -> 125f
            3 -> 225f
            4 -> 335f
            5 -> 450f
            else -> 0f
        }
        outOfSightTimer = 0f
    }

    private fun addCash(amount: Int, wx: Float, wy: Float, label: String, color: Color) {
        sessionScore += amount.coerceAtLeast(0)
        val nextCash = (progress.cash + amount).coerceAtLeast(0)
        val nextBest = maxOf(progress.bestScore, sessionScore)
        progress = progress.copy(cash = nextCash, bestScore = nextBest)
        onProgressChanged(progress)
        spawnFloatingText(wx, wy, label, color)
    }

    private fun triggerOutcome(type: OverlayOutcome, title: String, subtitle: String, cashDelta: Int) {
        overlay = type
        overlayTitle = title
        overlaySubtitle = subtitle
        overlayReward = cashDelta
        if (cashDelta < 0) {
            progress = progress.copy(cash = (progress.cash + cashDelta).coerceAtLeast(0))
            onProgressChanged(progress)
        }
        rebuildHud()
    }

    private fun showToast(text: String, color: Color, duration: Float) {
        toastText = text
        toastColor = color
        toastTimer = duration
    }

    private fun updateCamera(dt: Float) {
        val lookAhead = if (activeVehicle != null) (playerSpeed * 0.28f).coerceAtMost(115f) else 25f
        val targetX = playerX + cos(playerAngle) * lookAhead
        val targetY = playerY + sin(playerAngle) * lookAhead
        camX += (targetX - camX) * (5.2f * dt).coerceAtMost(1f)
        camY += (targetY - camY) * (5.2f * dt).coerceAtMost(1f)

        val targetZoom = if (activeVehicle != null) {
            (0.96f - (playerSpeed / 700f) * 0.24f).coerceIn(0.68f, 0.98f)
        } else {
            1.16f
        }
        camZoom += (targetZoom - camZoom) * (3.2f * dt).coerceAtMost(1f)
        shakeMag = (shakeMag - 26f * dt).coerceAtLeast(0f)
    }

    private fun updateParticles(dt: Float) {
        for (p in particles) {
            if (!p.active) continue
            p.life -= dt
            if (p.life <= 0f) { p.active = false; continue }
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.vx *= (1f - 2.6f * dt).coerceAtLeast(0f)
            p.vy *= (1f - 2.6f * dt).coerceAtLeast(0f)
            p.size += p.growRate * dt
        }
        for (r in shockwaves) {
            if (!r.active) continue
            r.life -= dt
            if (r.life <= 0f) { r.active = false; continue }
            val progress = 1f - (r.life / r.maxLife)
            r.radius = r.maxRadius * progress
        }
        for (t in floatingTexts) {
            if (!t.active) continue
            t.life -= dt
            if (t.life <= 0f) { t.active = false; continue }
            t.y -= 36f * dt
        }
    }

    private fun spawnParticle(x: Float, y: Float, vx: Float, vy: Float, size: Float, life: Float, color: Color, grow: Float) {
        val p = particles[particleCursor]
        particleCursor = (particleCursor + 1) % particles.size
        p.active = true
        p.x = x; p.y = y; p.vx = vx; p.vy = vy
        p.size = size; p.life = life; p.maxLife = life; p.color = color; p.growRate = grow
    }

    private fun spawnBurst(x: Float, y: Float, count: Int, color: Color, maxSpd: Float, size: Float) {
        repeat(count) {
            val a = Random.nextFloat() * 2f * PI.toFloat()
            val spd = maxSpd * (0.35f + Random.nextFloat() * 0.65f)
            spawnParticle(x, y, cos(a) * spd, sin(a) * spd, size, 0.35f + Random.nextFloat() * 0.25f, color, 4f)
        }
    }

    private fun addSkid(x1: Float, y1: Float, x2: Float, y2: Float, isNitro: Boolean) {
        val s = skidMarks[skidCursor]
        skidCursor = (skidCursor + 1) % skidMarks.size
        s.active = true
        s.x1 = x1; s.y1 = y1; s.x2 = x2; s.y2 = y2
        s.alpha = if (isNitro) 0.55f else 0.42f
        s.isNitro = isNitro
    }

    private fun spawnShockwave(x: Float, y: Float, maxR: Float, color: Color) {
        val r = shockwaves[shockCursor]
        shockCursor = (shockCursor + 1) % shockwaves.size
        r.active = true; r.x = x; r.y = y; r.radius = 10f; r.maxRadius = maxR
        r.life = 0.55f; r.maxLife = 0.55f; r.color = color
    }

    private fun spawnFloatingText(x: Float, y: Float, text: String, color: Color) {
        val ft = floatingTexts[textCursor]
        textCursor = (textCursor + 1) % floatingTexts.size
        ft.active = true; ft.x = x; ft.y = y; ft.text = text; ft.color = color
        ft.life = 1.25f; ft.maxLife = 1.25f
    }

    private fun updateNpcs(dt: Float) {
        for (npc in npcs) {
            val dPlayer = hypot(npc.x - playerX, npc.y - playerY)
            if (npc.panickedTimer > 0f) npc.panickedTimer -= dt

            // React safely if player speeds close
            if (npc.role != NpcRole.OFFICER && dPlayer < 130f && playerSpeed > 110f) {
                npc.panickedTimer = 2.2f
            }

            if (npc.role == NpcRole.OFFICER && heatStars > 0 && smokeHideTimer <= 0f && dPlayer < 420f) {
                // Officer jogs toward wanted player
                val a = atan2(playerY - npc.y, playerX - npc.x)
                npc.angle = a
                val spd = 128f
                npc.x += cos(a) * spd * dt
                npc.y += sin(a) * spd * dt
                npc.walkPhase += dt * 11f
            } else if (npc.panickedTimer > 0f && dPlayer > 1f) {
                // Jog away from approaching vehicle
                val a = atan2(npc.y - playerY, npc.x - playerX)
                npc.angle = a
                val spd = 138f
                npc.x += cos(a) * spd * dt
                npc.y += sin(a) * spd * dt
                npc.walkPhase += dt * 13f
            } else {
                // Casual patrol along sidewalk between home & target
                val tx = npc.targetX
                val ty = npc.targetY
                val dist = hypot(tx - npc.x, ty - npc.y)
                if (dist < 18f) {
                    val tmpX = npc.homeX
                    val tmpY = npc.homeY
                    npc.homeX = npc.targetX
                    npc.homeY = npc.targetY
                    npc.targetX = tmpX
                    npc.targetY = tmpY
                } else {
                    val a = atan2(ty - npc.y, tx - npc.x)
                    npc.angle = a
                    npc.x += cos(a) * npc.speed * dt
                    npc.y += sin(a) * npc.speed * dt
                    npc.walkPhase += dt * (npc.speed * 0.14f)
                }
            }

            if (SolanaCityMap.resolveCollision(npc.x, npc.y, 12f, collisionOut)) {
                npc.x = collisionOut[0]
                npc.y = collisionOut[1]
            }
        }
    }

    private fun updateHelicopter(dt: Float) {
        val wantHeli = heatStars >= 3
        if (!wantHeli) {
            heli.active = false
            return
        }
        if (!heli.active) {
            heli.active = true
            heli.x = playerX + 520f
            heli.y = playerY - 420f
            showToast("AIR PATROL DISPATCHED!", AlertRedColor, 2.2f)
        }
        heli.rotorPhase += dt * 28f
        heli.orbitPhase += dt * 0.55f
        val orbitR = if (smokeHideTimer > 0f) 360f else 210f
        val targetX = playerX + cos(heli.orbitPhase) * orbitR
        val targetY = playerY + sin(heli.orbitPhase) * orbitR
        val dx = targetX - heli.x
        val dy = targetY - heli.y
        heli.x += dx * (1.8f * dt).coerceAtMost(1f)
        heli.y += dy * (1.8f * dt).coerceAtMost(1f)
        heli.angle = atan2(playerY - heli.y, playerX - heli.x)
        // Spotlight tracks player unless smoke screen is active
        val spotTargetX = if (smokeHideTimer > 0f) playerX + cos(heli.orbitPhase * 2f) * 160f else playerX
        val spotTargetY = if (smokeHideTimer > 0f) playerY + sin(heli.orbitPhase * 2f) * 160f else playerY
        heli.spotlightX += (spotTargetX - heli.spotlightX) * (3.2f * dt).coerceAtMost(1f)
        heli.spotlightY += (spotTargetY - heli.spotlightY) * (3.2f * dt).coerceAtMost(1f)
    }

    private fun updateSpeedTraps() {
        if (speedTrapCooldown > 0f || activeVehicle == null) return
        for (trap in SolanaCityMap.speedTraps) {
            if (hypot(trap.x - playerX, trap.y - playerY) < 62f && lastSpeedMph >= trap.minMph) {
                speedTrapCooldown = 6f
                speedFlashAlpha = 0.85f
                audio.playSpeedFlash()
                onHaptic(false)
                val bonus = 150 + (lastSpeedMph - trap.minMph) * 5
                addCash(bonus, trap.x, trap.y - 36f, "${lastSpeedMph} MPH +$$bonus", SunsetAmber)
                addHeat(38f)
                showToast("SPEED TRAP: ${trap.name}", SunsetAmber, 1.8f)
                return
            }
        }
    }

    private fun rebuildHud() {
        val car = activeVehicle
        val armorBonus = 1f + (progress.armorLevel - 1) * 0.25f
        val healthRatio = if (car != null) (car.health / (car.spec.maxHealth * armorBonus)).coerceIn(0f, 1f) else 1f
        val nearBay = SolanaCityMap.repairBays.any { hypot(it.x - playerX, it.y - playerY) < it.radius + 45f }
        val tod = when {
            dayCyclePhase < 0.35f -> "GOLDEN HOUR"
            dayCyclePhase < 0.72f -> "NEON DUSK"
            else -> "MIDNIGHT BAY"
        }
        val job = activeJob
        val objectiveText = when {
            job == null -> null
            job.def.kind == ContractKind.HEAT_SURVIVAL -> "EVADE PATROL"
            job.def.kind == ContractKind.STUNT_RUN -> "HIT STUNT RAMPS"
            else -> "REACH BEACON"
        }
        val progressText = when {
            job == null -> null
            job.def.kind == ContractKind.HEAT_SURVIVAL -> "${heatStars}★ HEAT"
            else -> "${job.checkpointIndex + 1}/${job.def.checkpoints.size}"
        }
        val gpsDist = gpsWaypoint?.let { (gx, gy) -> (hypot(gx - playerX, gy - playerY) * 0.45f).toInt() } ?: 0

        hudSnapshot = HudSnapshot(
            cash = progress.cash,
            sessionScore = sessionScore,
            speedMph = lastSpeedMph,
            inVehicle = car != null,
            vehicleName = car?.spec?.name ?: progress.selectedDriver.displayName,
            vehicleHealthRatio = healthRatio,
            playerHealthRatio = (playerHealth / 100f).coerceIn(0f, 1f),
            playerArmorRatio = (playerArmor / 100f).coerceIn(0f, 1f),
            nitroRatio = (nitro / 100f).coerceIn(0f, 1f),
            empReadyRatio = (1f - empCooldown / empMaxCooldown).coerceIn(0f, 1f),
            smokeReadyRatio = (1f - smokeCooldown / smokeMaxCooldown).coerceIn(0f, 1f),
            heatStars = heatStars,
            heatCoolingProgress = (outOfSightTimer / 9.5f).coerceIn(0f, 1f),
            heliActive = heli.active,
            nearVehiclePrompt = car == null && nearVehicle != null,
            nearVehicleName = nearVehicle?.spec?.name ?: "",
            nearRepairBay = nearBay,
            activeDriver = progress.selectedDriver,
            districtName = SolanaCityMap.districtName(playerX, playerY),
            timeOfDayLabel = tod,
            radioStation = radioStation,
            hasGpsWaypoint = gpsWaypoint != null,
            gpsDistanceMeters = gpsDist,
            jobTitle = job?.def?.title,
            jobObjective = objectiveText,
            jobTimerSec = job?.timeRemaining?.toInt()?.coerceAtLeast(0) ?: 0,
            jobProgressText = progressText,
            toastText = toastText,
            toastColor = toastColor,
            overlay = overlay,
            overlayReward = overlayReward,
            overlayTitle = overlayTitle,
            overlaySubtitle = overlaySubtitle,
            soundEnabled = progress.soundEnabled,
            speedFlashAlpha = speedFlashAlpha
        )
    }

    private fun wrapAngle(a: Float): Float {
        var r = a
        val twoPi = (2f * PI).toFloat()
        while (r > PI) r -= twoPi
        while (r < -PI) r += twoPi
        return r
    }

    private fun jitter(mag: Float): Float = (Random.nextFloat() * 2f - 1f) * mag

    companion object {
        private val BeachSandColor = Color(0xFFF3D5A5)
        private val AlertRedColor = Color(0xFFFF4055)
    }
}
