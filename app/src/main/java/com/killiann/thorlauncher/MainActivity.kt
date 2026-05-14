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
import android.util.Log
import android.view.View
import android.widget.ImageButton
import android.widget.TextView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay

class MainActivity : AppCompatActivity() {

    // Nouveaux éléments d'interface
    private lateinit var rvConsoles: RecyclerView
    private lateinit var rvGames: RecyclerView
    private lateinit var btnBack: ImageButton
    private lateinit var tvMainTitle: TextView

    private lateinit var consoleMenuAdapter: ConsoleMenuAdapter
    private lateinit var romAdapter: RomAdapter // On réutilise votre super Adapter de l'étape précédente !

    // On garde en mémoire toutes les consoles trouvées
    private var allCategories: List<ConsoleCategory> = emptyList()

    private val STORAGE_PERMISSION_CODE = 100

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Initialisation des vues
        rvConsoles = findViewById(R.id.rvConsoles)
        rvGames = findViewById(R.id.rvGames)
        btnBack = findViewById(R.id.btnBack)
        tvMainTitle = findViewById(R.id.tvMainTitle)
        val btnSettings = findViewById<ImageButton>(R.id.btnSettings)

        // Configuration du menu des consoles (Liste simple verticale)
        rvConsoles.layoutManager = LinearLayoutManager(this)
        consoleMenuAdapter = ConsoleMenuAdapter(emptyList()) { category ->
            openConsoleGames(category)
        }
        rvConsoles.adapter = consoleMenuAdapter

        // Configuration de la liste des jeux (Une belle grille de 3 à 4 colonnes !)
        // Changez le '3' selon la taille de votre écran
        rvGames.layoutManager = androidx.recyclerview.widget.GridLayoutManager(this, 3)
        romAdapter = RomAdapter(emptyList()) { rom ->
            launchGame(rom)
        }
        rvGames.adapter = romAdapter

        // Actions des boutons
        btnSettings.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        btnBack.setOnClickListener {
            closeConsoleGames()
        }

        checkStoragePermissions()
    }

    // --- LA MAGIE DE LA NAVIGATION ---

    private fun openConsoleGames(category: ConsoleCategory) {
        // 1. On donne les jeux au RomAdapter
        romAdapter.updateRoms(category.games)

        // 2. On change le titre ("Jeux GBA")
        tvMainTitle.text = "Jeux ${category.consoleName}"

        // 3. On cache les consoles, on montre les jeux et le bouton retour
        rvConsoles.visibility = View.GONE
        rvGames.visibility = View.VISIBLE
        btnBack.visibility = View.VISIBLE
    }

    private fun closeConsoleGames() {
        // 1. On remet le titre d'origine
        tvMainTitle.text = "Mes Consoles"

        // 2. On cache les jeux et le bouton retour, on remontre les consoles
        rvGames.visibility = View.GONE
        btnBack.visibility = View.GONE
        rvConsoles.visibility = View.VISIBLE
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

    private suspend fun scanRomsDirectory(rootDir: File): List<Rom> {
        return withContext(Dispatchers.IO) {
            val scannedRoms = mutableListOf<Rom>()

            // Liste des extensions qu'on accepte (pour ignorer les fichiers textes, saves, etc.)
            val validExtensions = listOf("gba", "nds", "mht", "sfc", "smc", "n64", "z64", "iso", "cue", "bin")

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
            consoleMenuAdapter.updateCategories(groupedCategories)

            Toast.makeText(
                this@MainActivity,
                "${foundGames.size} jeux trouvés !",
                Toast.LENGTH_SHORT
            ).show()

            startScrapingCovers(foundGames)
        }
    }

    private fun startScrapingCovers(games: List<Rom>) {
        Log.w("ScraperBug", "--- DÉBUT DU SCRAPING ---")
        Log.w("ScraperBug", "Nombre de jeux à analyser : ${games.size}")

        // 1. Récupérer les identifiants sauvegardés
        val sharedPrefs = getSharedPreferences("ScraperPrefs", Context.MODE_PRIVATE)
        val userDevId = sharedPrefs.getString("username", "") ?: ""
        val userDevPass = sharedPrefs.getString("password", "") ?: ""

        Log.w("ScraperBug", "Identifiants récupérés -> User: '$userDevId' | Pass: '$userDevPass'")

        if (userDevId.isEmpty() || userDevPass.isEmpty()) {
            Log.e("ScraperBug", "ARRÊT : Les identifiants sont vides !")
            Toast.makeText(this, "Identifiants Scraper manquants !", Toast.LENGTH_SHORT).show()
            return
        }

        // 2. Lancer la boucle en arrière-plan
        lifecycleScope.launch(Dispatchers.IO) {
            Log.w("ScraperBug", "Lancement de la Coroutine...")
            for (rom in games) {
                val systemId = ScraperManager.getSystemId(rom.consoleId)
                Log.w("ScraperBug", "Analyse du jeu : ${rom.title} (Console: ${rom.consoleId} -> SystemID: $systemId)")

                if (systemId.isEmpty()) {
                    Log.w("ScraperBug", "Console inconnue, on passe au jeu suivant.")
                    continue
                }

                try {
                    Log.w("ScraperBug", "-> Envoi de la requête getGameInfo au serveur...")

                    // On appelle l'API (Rappelez-vous, on force ici aussi VOS identifiants Dev)
                    val response = ScraperManager.api.getGameInfo(
                        devId = userDevId,
                        devPass = userDevPass,
                        softName = "ThorLauncher",
                        romName = File(rom.filePath).name,
                        systemId = systemId
                    )

                    Log.w("ScraperBug", "-> Réponse 200 OK reçue ! Extraction de l'image...")

                    val medias = response.response?.jeu?.medias
                    val coverUrl = medias?.find { it.type == "box-2D" || it.type == "box-3D" }?.url
                        ?: medias?.firstOrNull()?.url // Secours ultime : on prend la 1ère image trouvée !

                    if (coverUrl != null) {
                        rom.coverImagePath = coverUrl
                        withContext(Dispatchers.Main) {
                            consoleMenuAdapter.notifyDataSetChanged()
                        }
                        Log.w("ScraperBug", "-> SUCCÈS : Image appliquée pour ${rom.title}")
                    } else {
                        Log.w("ScraperBug", "-> ÉCHEC : Pas d'image 2D/3D trouvée dans le JSON.")
                    }

                    delay(1000)

                } catch (e: retrofit2.HttpException) {
                    Log.w("ScraperBug", "-> Erreur HTTP ${e.code()} ! Lancement du Plan B...")

                    try {
                        val cleanTitle = rom.title
                            .replace(Regex("\\s*\\(.*?\\)"), "") // Enlève (E), (USA), etc.
                            .replace(Regex("\\s*\\[.*?\\]"), "") // Enlève [!], [b]
                            .substringBefore(" -") // Coupe au tiret
                            .trim()
                        // 1. On lance la recherche avec VOS VRAIS identifiants développeur
                        val searchResponse = ScraperManager.api.searchGameByName(
                            devId = userDevId,    // <-- Vos identifiants développeur
                            devPass = userDevPass,  // <-- Vos identifiants développeur
                            softName = "ThorLauncher",  // <-- Le nom de votre app
                            userId = "atvxperience2",         // Identifiants joueur (des paramètres)
                            userPass = "atvxperience1",
                            searchName = cleanTitle,
                            systemId = systemId
                        )

                        // 2. On lit la réponse EXACTE du serveur
                        val rawJson = searchResponse.string()
                        Log.w("Scraper", "RÉPONSE BRUTE DU SERVEUR : $rawJson")

                        // BOUCLIER ANTI-CRASH : On vérifie si c'est bien du JSON (qui commence par '{')
                        if (!rawJson.trim().startsWith("{")) {
                            Log.e("Scraper", "Le serveur a renvoyé un message texte, arrêt du Plan B : $rawJson")
                        } else {
                            // 3. C'est bien du JSON, on extrait manuellement
                            val jsonObject = org.json.JSONObject(rawJson)
                            val responseObj = jsonObject.optJSONObject("response")

                            if (responseObj != null) {
                                if (responseObj.has("erreur")) {
                                    Log.e("Scraper", "Le serveur a refusé : ${responseObj.getString("erreur")}")
                                } else {
                                    var firstGameId: String? = null

                                    val jeuxObj = responseObj.optJSONObject("jeux") ?: responseObj.optJSONObject("jeu")
                                    val jeuxArray = responseObj.optJSONArray("jeux") ?: responseObj.optJSONArray("jeu")

                                    // Extraction de l'ID selon le format
                                    if (jeuxArray != null && jeuxArray.length() > 0) {
                                        firstGameId = jeuxArray.getJSONObject(0).optString("id")
                                    } else if (jeuxObj != null && jeuxObj.has("id")) {
                                        firstGameId = jeuxObj.optString("id")
                                    } else if (jeuxObj != null && jeuxObj.has("jeu")) {
                                        val subJeuArray = jeuxObj.optJSONArray("jeu")
                                        if (subJeuArray != null && subJeuArray.length() > 0) {
                                            firstGameId = subJeuArray.getJSONObject(0).optString("id")
                                        } else {
                                            firstGameId = jeuxObj.optJSONObject("jeu")?.optString("id")
                                        }
                                    }

                                    // 4. BINGO ! On a trouvé l'ID !
                                    // NOUVEAU : On vérifie que firstGameId n'est ni null, ni vide !
                                    if (!firstGameId.isNullOrBlank()) {
                                        Log.w("Scraper", "VICTOIRE ! L'ID trouvé est : $firstGameId")

                                        // On relance la requête d'image avec les BONS identifiants
                                        val gameInfoResponse = ScraperManager.api.getGameInfoById(
                                            devId = "atvxperience2",
                                            devPass = "atvxperience1",
                                            softName = "ThorLauncher",
                                            gameId = firstGameId
                                        )

                                        val medias = gameInfoResponse.response?.jeu?.medias
                                        val coverUrl = medias?.find { it.type == "box-2D" || it.type == "box-3D" }?.url
                                            ?: medias?.firstOrNull()?.url // Secours ultime : on prend la 1ère image trouvée !

                                        if (coverUrl != null) {
                                            rom.coverImagePath = coverUrl
                                            withContext(Dispatchers.Main) {
                                                consoleMenuAdapter.notifyDataSetChanged()
                                            }
                                        }
                                    } else {
                                        Log.w("Scraper", "ScreenScraper a cherché, mais aucun jeu ne correspond à cette recherche (Objet vide).")
                                    }
                                }
                            }
                        }

                        delay(1000)

                    } catch (searchError: Exception) {
                        Log.e("Scraper", "Erreur réseau : ${searchError.message}")
                        searchError.printStackTrace()
                    }
                }
            }
        }
    }
}