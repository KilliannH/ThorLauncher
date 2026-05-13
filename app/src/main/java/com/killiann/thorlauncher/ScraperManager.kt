package com.killiann.thorlauncher

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

// 1. Les modèles de données (la structure du JSON)
data class SsRoot(val response: SsResponse?)
data class SsResponse(val jeu: SsJeu?)
data class SsJeu(val id: String?, val medias: List<SsMedia>?)
data class SsMedia(
    val type: String?, // <-- C'est "type" qu'il faut utiliser !
    val url: String?
)
data class SsSearchRoot(val response: SsSearchResponse?)
data class SsSearchResponse(val jeu: List<SsJeu>?)

// 2. L'interface de l'API (qui explique comment parler au serveur)
interface ScreenScraperApi {
    @GET("jeuInfos.php")
    suspend fun getGameInfo(
        @Query("devid") devId: String,
        @Query("devpassword") devPass: String,
        @Query("softname") softName: String,
        @Query("output") output: String = "json",
        @Query("romnom") romName: String,
        @Query("systemeid") systemId: String
    ): SsRoot

    @GET("jeuInfos.php")
    suspend fun getGameInfoById(
        @Query("devid") devId: String,
        @Query("devpassword") devPass: String,
        @Query("softname") softName: String,
        @Query("output") output: String = "json",
        @Query("gameid") gameId: String // <- C'est la nouveauté !
    ): SsRoot

    @GET("jeuRecherche.php")
    suspend fun searchGameByName(
        @Query("devid") devId: String = "test", // Identifiant "Développeur" générique
        @Query("devpassword") devPass: String = "test",
        @Query("softname") softName: String = "test",
        @Query("output") output: String = "json",
        @Query("ssid") userId: String,          // VOS identifiants joueurs !
        @Query("sspassword") userPass: String,
        @Query("recherche") searchName: String,
        @Query("systemeid") systemId: String
    ): okhttp3.ResponseBody // MAGIE : On demande le texte brut
}

// 3. Le gestionnaire principal (qui contient la conversion d'ID et le client réseau)
object ScraperManager {

    private const val BASE_URL = "https://www.screenscraper.fr/api2/"

    // L'instance prête à l'emploi de notre API
    val api: ScreenScraperApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ScreenScraperApi::class.java)
    }

    // Le convertisseur d'ID de console
    fun getSystemId(consoleName: String): String {
        return when (consoleName.lowercase()) {
            "snes" -> "4"
            "gba" -> "12"
            "gc" -> "3"
            "n64" -> "14"
            "nds" -> "15"
            "ps1", "psx" -> "57"
            "ps2" -> "58"
            "3ds" -> "136"
            "wiiu" -> "137"
            else -> ""
        }
    }
}