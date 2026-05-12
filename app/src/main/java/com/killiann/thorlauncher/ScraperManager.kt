package com.killiann.thorlauncher

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

// 1. Les modèles de données (la structure du JSON)
data class SsRoot(val response: SsResponse?)
data class SsResponse(val jeu: SsJeu?)
data class SsJeu(val medias: List<SsMedia>?)
data class SsMedia(val format: String?, val url: String?)

// 2. L'interface de l'API (qui explique comment parler au serveur)
interface ScreenScraperApi {
    @GET("jeuInfos.php")
    suspend fun getGameInfo(
        @Query("devid") devId: String,
        @Query("devpassword") devPass: String,
        @Query("softname") softName: String,
        @Query("output") output: String = "json",
        @Query("romnom") romName: String,
        @Query("systemid") systemId: String
    ): SsRoot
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
            "gba" -> "31"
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