package com.killiann.thorlauncher

import android.os.Bundle
import android.os.Environment
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.ImageButton
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay

class MainActivity : AppCompatActivity() {

    private lateinit var recyclerViewGames: RecyclerView
    private lateinit var consoleAdapter: ConsoleAdapter

    // Code pour identifier notre demande de permission
    private val STORAGE_PERMISSION_CODE = 100

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        recyclerViewGames = findViewById(R.id.recyclerViewGames)

        val btnSettings = findViewById<ImageButton>(R.id.btnSettings)
        btnSettings.setOnClickListener {
            // Intent pour lancer la SettingsActivity
            val intent = Intent(this, SettingsActivity::class.java)
            startActivity(intent)
        }

        // IMPORTANT : La liste principale devient VERTICALE !
        recyclerViewGames.layoutManager = LinearLayoutManager(this, LinearLayoutManager.VERTICAL, false)

        // On initialise avec une liste vide
        consoleAdapter = ConsoleAdapter(emptyList()) { rom ->
            launchGame(rom)
        }
        recyclerViewGames.adapter = consoleAdapter

        checkStoragePermissions()
    }

    // --- NOUVEAU CODE À AJOUTER ICI ---

    private fun checkStoragePermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // Pour Android 11 et plus récent (Gère tous les fichiers)
            if (!Environment.isExternalStorageManager()) {
                Toast.makeText(this, "Veuillez autoriser l'accès aux fichiers", Toast.LENGTH_LONG).show()
                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION)
                val uri = Uri.fromParts("package", packageName, null)
                intent.data = uri
                startActivity(intent)
            } else {
                startScan() // On a le droit, on scanne !
            }
        } else {
            // Pour Android 10 et plus ancien
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {

                // On affiche la popup de permission classique
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE),
                    STORAGE_PERMISSION_CODE
                )
            } else {
                startScan() // On a le droit, on scanne !
            }
        }
    }

    // Cette fonction capte la réponse de l'utilisateur à la popup (pour Android 10 et -)
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == STORAGE_PERMISSION_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startScan() // L'utilisateur a dit oui !
            } else {
                Toast.makeText(this, "Permission refusée. Impossible de scanner les jeux.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Si l'utilisateur revient des paramètres Android 11+, on revérifie
    override fun onResume() {
        super.onResume()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && Environment.isExternalStorageManager()) {
            // Si on a l'autorisation et que la liste est vide, on lance le scan
            if (consoleAdapter.itemCount == 0) {
                startScan()
            }
        }
    }

    private suspend fun scanRomsDirectory(rootDir: File): List<Rom> {
        return withContext(Dispatchers.IO) {
            val scannedRoms = mutableListOf<Rom>()

            // Liste des extensions qu'on accepte (pour ignorer les fichiers textes, saves, etc.)
            val validExtensions = listOf("gba", "nds", "sfc", "smc", "n64", "z64", "iso", "cue", "bin")

            if (rootDir.exists() && rootDir.isDirectory) {
                // 1. On liste les sous-dossiers (les consoles : "gba", "nds"...)
                val consoleDirs = rootDir.listFiles()

                consoleDirs?.forEach { consoleDir ->
                    if (consoleDir.isDirectory) {
                        val consoleId = consoleDir.name // ex: "gba"

                        // 2. On liste les fichiers dans ce dossier console
                        val games = consoleDir.listFiles()
                        games?.forEach { file ->
                            if (file.isFile && validExtensions.contains(file.extension.lowercase())) {
                                // 3. On crée l'objet Rom
                                scannedRoms.add(
                                    Rom(
                                        title = file.nameWithoutExtension, // Enlève le ".gba" du titre
                                        filePath = file.absolutePath,
                                        consoleId = consoleId
                                    )
                                )
                            }
                        }
                    }
                }
            }
            return@withContext scannedRoms
        }
    }

    private fun launchGame(rom: Rom) {
        val action = EmulatorManager.getActionForConsole(rom.consoleId)

        when (action) {
            is EmulatorAction.Unsupported -> {
                Toast.makeText(this, "Aucun émulateur configuré pour : ${rom.consoleId}", Toast.LENGTH_SHORT).show()
            }

            is EmulatorAction.RetroArch -> {
                val retroArchPackage = "com.retroarch.aarch64"
                val intent = Intent(Intent.ACTION_MAIN).apply {
                    component = ComponentName(
                        retroArchPackage,
                        "com.retroarch.browser.retroactivity.RetroActivityFuture"
                    )
                    putExtra("ROM", rom.filePath)
                    putExtra("LIBRETRO", "/data/data/$retroArchPackage/cores/${action.coreName}")
                    putExtra("CONFIGFILE", "/storage/emulated/0/Android/data/$retroArchPackage/files/retroarch.cfg")
                    putExtra("IME", "com.android.inputmethod.latin/.LatinIME")
                    putExtra("DATADIR", "/data/data/$retroArchPackage")
                    putExtra("APK", applicationInfo.sourceDir)
                    putExtra("SDCARD", "/storage/emulated/0")
                    putExtra("EXTERNAL", "/storage/emulated/0/Android/data/$retroArchPackage/files")
                    putExtra("QUITFOCUS", true)
                }
                startIntentSafely(intent, "RetroArch (aarch64)")
            }

            is EmulatorAction.Standalone -> {
                val intent = Intent(Intent.ACTION_MAIN).apply {
                    component = ComponentName(action.packageName, action.activityName)

                    // Certains émulateurs demandent le chemin en texte
                    if (action.romExtraKey != null) {
                        putExtra(action.romExtraKey, rom.filePath)
                    }

                    // D'autres demandent une URI classique
                    if (action.useDataUri) {
                        setAction(Intent.ACTION_VIEW) // ✅ CORRECTION ICI
                        setDataAndType(Uri.fromFile(File(rom.filePath)), "*/*")
                    }
                }
                startIntentSafely(intent, action.packageName)
            }
        }
    }

    // Petite fonction utilitaire pour éviter que l'appli crash si l'émulateur n'est pas installé
    private fun startIntentSafely(intent: Intent, appName: String) {
        try {
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "Erreur : L'application $appName n'est pas installée ou configurée !", Toast.LENGTH_LONG).show()
            e.printStackTrace()
        }
    }

    private fun startScan() {
        val romsFolder = File(Environment.getExternalStorageDirectory(), "roms")

        Toast.makeText(this, "Scan en cours...", Toast.LENGTH_SHORT).show()

        lifecycleScope.launch {
            val foundGames = scanRomsDirectory(romsFolder)

            // --- NOUVELLE LOGIQUE DE TRI ---
            // Liste de vos consoles autorisées (en minuscules pour correspondre aux dossiers)
            val supportedConsoles = listOf("3ds", "gba", "gc", "nds", "ps1", "ps2", "snes", "wiiu")

            // On filtre, on groupe par dossier, et on crée nos objets ConsoleCategory
            val groupedCategories = foundGames
                .filter { supportedConsoles.contains(it.consoleId.lowercase()) }
                .groupBy { it.consoleId.uppercase() } // Regroupe par ID (ex: "GBA", "SNES")
                .map { entry ->
                    ConsoleCategory(
                        consoleName = entry.key,
                        games = entry.value.sortedBy { it.title } // On trie les jeux par ordre alphabétique
                    )
                }
                .sortedBy { it.consoleName } // On trie les consoles par ordre alphabétique

            // On met à jour l'interface
            consoleAdapter.updateCategories(groupedCategories)

            Toast.makeText(
                this@MainActivity,
                "${foundGames.size} jeux trouvés !",
                Toast.LENGTH_SHORT
            ).show()

            startScrapingCovers(foundGames)
        }
    }

    private fun startScrapingCovers(games: List<Rom>) {
        // 1. Récupérer les identifiants sauvegardés
        val sharedPrefs = getSharedPreferences("ScraperPrefs", Context.MODE_PRIVATE)
        val userDevId = sharedPrefs.getString("username", "") ?: ""
        val userDevPass = sharedPrefs.getString("password", "") ?: ""

        if (userDevId.isEmpty() || userDevPass.isEmpty()) {
            Toast.makeText(this, "Identifiants Scraper manquants !", Toast.LENGTH_SHORT).show()
            return
        }

        // 2. Lancer la boucle en arrière-plan
        lifecycleScope.launch(Dispatchers.IO) {
            for (rom in games) {
                val systemId = ScraperManager.getSystemId(rom.consoleId)
                if (systemId.isEmpty()) continue // On ignore si la console n'est pas reconnue

                try {
                    // On appelle l'API pour le fichier en question
                    val response = ScraperManager.api.getGameInfo(
                        devId = userDevId,
                        devPass = userDevPass,
                        softName = "ThorLauncher", // Le nom de votre app
                        romName = File(rom.filePath).name, // Ex: "mario.gba"
                        systemId = systemId
                    )

                    // On fouille dans la réponse JSON pour trouver la jaquette 2D ou 3D
                    val medias = response.response?.jeu?.medias
                    val coverUrl = medias?.find { it.format == "box-2D" || it.format == "box-3D" }?.url

                    if (coverUrl != null) {
                        rom.coverImagePath = coverUrl

                        // On met à jour l'UI (le RecyclerView) pour CE jeu précis
                        withContext(Dispatchers.Main) {
                            consoleAdapter.notifyDataSetChanged()
                        }
                    }

                    // IMPORTANT : On fait une pause d'une seconde pour ne pas surcharger les serveurs de ScreenScraper
                    // (Sinon ils risquent de bloquer votre adresse IP !)
                    delay(1000)

                } catch (e: Exception) {
                    // Erreur réseau ou jeu non trouvé, on passe au suivant
                    e.printStackTrace()
                }
            }
        }
    }
}