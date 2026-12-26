package com.example

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.game.audio.SynthAudioEngine
import com.example.game.data.GameStorage
import com.example.game.engine.GameEngine
import com.example.game.model.ContractDef
import com.example.game.model.DriverId
import com.example.game.model.GameScreen
import com.example.game.model.OverlayOutcome
import com.example.game.model.PersistentProgress
import com.example.game.model.VehicleSpec
import com.example.game.render.renderSolanaWorld
import com.example.game.ui.ContractsOverlay
import com.example.game.ui.GameHud
import com.example.game.ui.GarageScreen
import com.example.game.ui.OutcomeOverlay
import com.example.game.ui.PhoneOverlay
import com.example.game.ui.TitleScreen
import com.example.game.ui.UpgradeType
import com.example.ui.theme.SolanaDriftTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SolanaDriftTheme {
                SolanaDriftApp()
            }
        }
    }
}

@Composable
private fun SolanaDriftApp() {
    val context = LocalContext.current
    val storage = remember { GameStorage(context) }
    val audio = remember { SynthAudioEngine() }
    var progress by remember { mutableStateOf(storage.load()) }

    val triggerHaptic: (Boolean) -> Unit = remember {
        { strong -> performHapticPulse(context, strong) }
    }

    val engine = remember {
        GameEngine(
            audio = audio,
            onProgressChanged = { updated ->
                progress = updated
                storage.save(updated)
            },
            onHaptic = triggerHaptic
        ).apply {
            syncProgress(progress)
            startFreshSession()
        }
    }

    DisposableEffect(Unit) {
        onDispose { audio.release() }
    }

    var screen by remember { mutableStateOf(GameScreen.TITLE) }
    var showContracts by remember { mutableStateOf(false) }
    var showPhone by remember { mutableStateOf(false) }
    var frameTick by remember { mutableLongStateOf(0L) }
    var hud by remember { mutableStateOf(engine.hudSnapshot) }

    // 60 FPS decoupled fixed-ish game loop when playing
    LaunchedEffect(screen, showContracts, showPhone) {
        if (screen == GameScreen.PLAYING && !showContracts && !showPhone) {
            var lastNanos = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = now
                engine.step(dt)
                hud = engine.hudSnapshot
                frameTick++
            }
        }
    }

    // Helper functions for garage purchases & driver selection
    fun updateProgress(next: PersistentProgress) {
        progress = next
        storage.save(next)
        engine.syncProgress(next)
    }

    fun selectOrBuyVehicle(spec: VehicleSpec) {
        if (spec.id in progress.unlockedVehicles) {
            updateProgress(progress.copy(selectedVehicleId = spec.id))
            audio.playPickup()
        } else if (progress.cash >= spec.unlockCost) {
            updateProgress(
                progress.copy(
                    cash = progress.cash - spec.unlockCost,
                    unlockedVehicles = progress.unlockedVehicles + spec.id,
                    selectedVehicleId = spec.id
                )
            )
            audio.playJobComplete()
            triggerHaptic(true)
        }
    }

    fun buyUpgrade(type: UpgradeType) {
        val level = when (type) {
            UpgradeType.SPEED -> progress.speedLevel
            UpgradeType.HANDLING -> progress.handlingLevel
            UpgradeType.ARMOR -> progress.armorLevel
            UpgradeType.NITRO -> progress.nitroLevel
        }
        val cost = progress.upgradeCost(level)
        if (level >= 4 || progress.cash < cost) return
        val updated = when (type) {
            UpgradeType.SPEED -> progress.copy(cash = progress.cash - cost, speedLevel = level + 1)
            UpgradeType.HANDLING -> progress.copy(cash = progress.cash - cost, handlingLevel = level + 1)
            UpgradeType.ARMOR -> progress.copy(cash = progress.cash - cost, armorLevel = level + 1)
            UpgradeType.NITRO -> progress.copy(cash = progress.cash - cost, nitroLevel = level + 1)
        }
        updateProgress(updated)
        audio.playRepaint()
        triggerHaptic(false)
    }

    fun launchJob(job: ContractDef) {
        showContracts = false
        if (screen != GameScreen.PLAYING) {
            engine.startFreshSession(job)
            screen = GameScreen.PLAYING
        } else {
            engine.beginContract(job)
        }
        hud = engine.hudSnapshot
    }

    // Proper BackHandler navigation across screens/overlays
    BackHandler(enabled = showContracts || showPhone || screen != GameScreen.TITLE) {
        when {
            showPhone -> showPhone = false
            showContracts -> showContracts = false
            screen == GameScreen.GARAGE -> screen = GameScreen.TITLE
            screen == GameScreen.PLAYING -> {
                engine.togglePause()
                hud = engine.hudSnapshot
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Crossfade(targetState = screen, label = "screen_fade") { current ->
            when (current) {
                GameScreen.TITLE -> {
                    TitleScreen(
                        progress = progress,
                        onPlayFreeRoam = {
                            engine.startFreshSession(null)
                            hud = engine.hudSnapshot
                            screen = GameScreen.PLAYING
                        },
                        onOpenGarage = { screen = GameScreen.GARAGE },
                        onOpenJobs = { showContracts = true },
                        onSelectDriver = { driver: DriverId ->
                            updateProgress(progress.copy(selectedDriver = driver))
                            audio.playPickup()
                        }
                    )
                }

                GameScreen.GARAGE -> {
                    GarageScreen(
                        progress = progress,
                        onBack = { screen = GameScreen.TITLE },
                        onSelectOrBuyVehicle = ::selectOrBuyVehicle,
                        onSelectPaint = { idx ->
                            updateProgress(progress.copy(selectedPaintIndex = idx))
                            audio.playPickup()
                        },
                        onBuyUpgrade = ::buyUpgrade,
                        onDriveOut = {
                            engine.startFreshSession(null)
                            hud = engine.hudSnapshot
                            screen = GameScreen.PLAYING
                        }
                    )
                }

                GameScreen.PLAYING -> {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            // Read frameTick so Canvas redraws smoothly every frame
                            if (frameTick >= 0L) {
                                renderSolanaWorld(engine)
                            }
                        }

                        GameHud(
                            engine = engine,
                            hud = hud,
                            frameTick = frameTick,
                            onOpenJobs = { showContracts = true },
                            onOpenPhone = { showPhone = true },
                            onPause = {
                                engine.togglePause()
                                hud = engine.hudSnapshot
                            },
                            onToggleSound = {
                                engine.toggleSound()
                                hud = engine.hudSnapshot
                            },
                            onSwitchDriver = { driver ->
                                engine.switchDriver(driver)
                                hud = engine.hudSnapshot
                            }
                        )

                        if (hud.overlay != OverlayOutcome.NONE && !showContracts && !showPhone) {
                            OutcomeOverlay(
                                hud = hud,
                                onResume = {
                                    engine.togglePause()
                                    hud = engine.hudSnapshot
                                },
                                onRespawn = {
                                    engine.respawnAfterFail()
                                    hud = engine.hudSnapshot
                                },
                                onOpenGarage = {
                                    engine.togglePause()
                                    screen = GameScreen.GARAGE
                                },
                                onOpenJobs = { showContracts = true },
                                onReturnMenu = {
                                    screen = GameScreen.TITLE
                                }
                            )
                        }
                    }
                }
            }
        }

        if (showPhone) {
            PhoneOverlay(
                engine = engine,
                onSetGps = { x, y, label ->
                    engine.setGpsWaypoint(x, y, label)
                    hud = engine.hudSnapshot
                    showPhone = false
                },
                onClearGps = {
                    engine.clearGpsWaypoint()
                    hud = engine.hudSnapshot
                },
                onSelectRadio = { station ->
                    engine.setRadioStation(station)
                    hud = engine.hudSnapshot
                },
                onOpenJobs = {
                    showPhone = false
                    showContracts = true
                },
                onOpenGarage = {
                    showPhone = false
                    screen = GameScreen.GARAGE
                },
                onDismiss = { showPhone = false }
            )
        }

        if (showContracts) {
            ContractsOverlay(
                completedIds = progress.completedContracts,
                onStartJob = ::launchJob,
                onDismiss = { showContracts = false }
            )
        }
    }
}

private fun performHapticPulse(context: Context, strong: Boolean) {
    try {
        val duration = if (strong) 45L else 18L
        val amp = if (strong) 180 else 90
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator?.vibrate(VibrationEffect.createOneShot(duration, amp))
        } else {
            @Suppress("DEPRECATION")
            val vib = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib?.vibrate(VibrationEffect.createOneShot(duration, amp))
            } else {
                @Suppress("DEPRECATION")
                vib?.vibrate(duration)
            }
        }
    } catch (_: Exception) {
        // Ignore on devices without vibrator hardware
    }
}
