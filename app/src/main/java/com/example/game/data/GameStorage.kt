package com.example.game.data

import android.content.Context
import com.example.game.model.DriverId
import com.example.game.model.PersistentProgress

class GameStorage(context: Context) {
    private val prefs = context.getSharedPreferences("solana_drift_prefs", Context.MODE_PRIVATE)

    fun load(): PersistentProgress {
        val unlockedRaw = prefs.getStringSet("unlocked_vehicles", setOf("solana_gt")) ?: setOf("solana_gt")
        val completedRaw = prefs.getStringSet("completed_contracts", emptySet()) ?: emptySet()
        val driverName = prefs.getString("selected_driver", DriverId.ELENA.name) ?: DriverId.ELENA.name
        val driver = DriverId.entries.firstOrNull { it.name == driverName } ?: DriverId.ELENA

        return PersistentProgress(
            cash = prefs.getInt("cash", 850),
            bestScore = prefs.getInt("best_score", 0),
            selectedDriver = driver,
            selectedVehicleId = prefs.getString("selected_vehicle_id", "solana_gt") ?: "solana_gt",
            selectedPaintIndex = prefs.getInt("selected_paint_index", 0),
            unlockedVehicles = unlockedRaw.toSet().ifEmpty { setOf("solana_gt") },
            speedLevel = prefs.getInt("speed_level", 1).coerceIn(1, 4),
            handlingLevel = prefs.getInt("handling_level", 1).coerceIn(1, 4),
            armorLevel = prefs.getInt("armor_level", 1).coerceIn(1, 4),
            nitroLevel = prefs.getInt("nitro_level", 1).coerceIn(1, 4),
            completedContracts = completedRaw.toSet(),
            soundEnabled = prefs.getBoolean("sound_enabled", true)
        )
    }

    fun save(progress: PersistentProgress) {
        prefs.edit()
            .putInt("cash", progress.cash)
            .putInt("best_score", progress.bestScore)
            .putString("selected_driver", progress.selectedDriver.name)
            .putString("selected_vehicle_id", progress.selectedVehicleId)
            .putInt("selected_paint_index", progress.selectedPaintIndex)
            .putStringSet("unlocked_vehicles", progress.unlockedVehicles)
            .putInt("speed_level", progress.speedLevel)
            .putInt("handling_level", progress.handlingLevel)
            .putInt("armor_level", progress.armorLevel)
            .putInt("nitro_level", progress.nitroLevel)
            .putStringSet("completed_contracts", progress.completedContracts)
            .putBoolean("sound_enabled", progress.soundEnabled)
            .apply()
    }
}
