package com.killiann.thorlauncher

import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import java.io.File

// Définit les deux types de lancements possibles
sealed class EmulatorAction {
    data class RetroArch(val coreName: String) : EmulatorAction()
    data class Standalone(
        val packageName: String,
        val activityName: String,
        val romExtraKey: String? = null, // Si l'émulateur utilise un putExtra("clé", "chemin")
        val useDataUri: Boolean = false  // Si l'émulateur utilise intent.setData(uri)
    ) : EmulatorAction()
    object Unsupported : EmulatorAction()
}

object EmulatorManager {

    fun getActionForConsole(consoleId: String): EmulatorAction {
        return when (consoleId.lowercase()) {
            // --- JEUX RETROARCH ---
            "snes" -> EmulatorAction.RetroArch("snes9x_libretro_android.so")
            "gba" -> EmulatorAction.RetroArch("mgba_libretro_android.so")
            "ps1", "psx" -> EmulatorAction.RetroArch("pcsx_rearmed_libretro_android.so")

            // --- JEUX STANDALONE ---
            // GameCube / Wii (Dolphin Emulator)
            "gc" -> EmulatorAction.Standalone(
                packageName = "org.dolphinemu.dolphinemu",
                activityName = "org.dolphinemu.dolphinemu.ui.main.MainActivity",
                romExtraKey = "AutoStartFile"
            )
            // PS2 (AetherSX2 ou NetherSX2)
            "ps2" -> EmulatorAction.Standalone(
                packageName = "xyz.aethersx2.android",
                activityName = "xyz.aethersx2.android.MainActivity",
                romExtraKey = "bootPath"
            )
            // NDS (DraStic)
            "nds" -> EmulatorAction.Standalone(
                packageName = "com.dsemu.drastic",
                activityName = "com.dsemu.drastic.DraSticActivity",
                useDataUri = true
            )
            // 3DS (Citra) - À adapter selon votre version (Officielle ou MMJ)
            "3ds" -> EmulatorAction.Standalone(
                packageName = "org.citra.citra_emu",
                activityName = "org.citra.citra_emu.ui.main.MainActivity",
                romExtraKey = "GlobalPreferences.Audio.File" // Paramètre souvent utilisé par Citra
            )
            // N64 (Mupen64Plus FZ)
            "n64" -> EmulatorAction.Standalone(
                packageName = "org.mupen64plusae.v3.fzurita",
                activityName = "paulscode.android.mupen64plusae.SplashActivity",
                useDataUri = true
            )

            else -> EmulatorAction.Unsupported
        }
    }
}