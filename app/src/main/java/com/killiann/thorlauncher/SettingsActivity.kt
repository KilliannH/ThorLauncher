package com.killiann.thorlauncher

import android.content.Context
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class SettingsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        val etUsername = findViewById<EditText>(R.id.etUsername)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val btnSave = findViewById<Button>(R.id.btnSaveSettings)

        // 1. Ouvrir les SharedPreferences (notre petit fichier de sauvegarde local)
        val sharedPrefs = getSharedPreferences("ScraperPrefs", Context.MODE_PRIVATE)

        // 2. Charger les données existantes (pour pré-remplir les champs)
        val savedUsername = sharedPrefs.getString("username", "")
        val savedPassword = sharedPrefs.getString("password", "")

        etUsername.setText(savedUsername)
        etPassword.setText(savedPassword)

        // 3. Gérer le clic sur le bouton Sauvegarder
        btnSave.setOnClickListener {
            val inputUser = etUsername.text.toString().trim()
            val inputPass = etPassword.text.toString().trim()

            // On sauvegarde dans les SharedPreferences
            sharedPrefs.edit()
                .putString("username", inputUser)
                .putString("password", inputPass)
                .apply() // .apply() sauvegarde en arrière-plan (recommandé)

            Toast.makeText(this, "Identifiants sauvegardés !", Toast.LENGTH_SHORT).show()

            // Ferme l'écran des paramètres et retourne à l'accueil
            finish()
        }
    }
}