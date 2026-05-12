package com.killiann.thorlauncher

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import android.widget.ImageView

// L'adapter prend la liste des jeux, et une fonction "onClick" pour lancer le jeu plus tard
class RomAdapter(
    private var roms: List<Rom>,
    private val onGameClicked: (Rom) -> Unit
) : RecyclerView.Adapter<RomAdapter.RomViewHolder>() {

    class RomViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvRomTitle: TextView = view.findViewById(R.id.tvRomTitle)
        val itemContainer: View = view.findViewById(R.id.itemContainer)
        val ivCover: ImageView = view.findViewById(R.id.ivCover)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RomViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_rom, parent, false)
        return RomViewHolder(view)
    }

    override fun onBindViewHolder(holder: RomViewHolder, position: Int) {
        val rom = roms[position]

        // On affiche le titre du jeu
        holder.tvRomTitle.text = rom.title

        // Si on a une URL d'image dans notre objet Rom
        if (rom.coverImagePath != null) {
            Glide.with(holder.itemView.context)
                .load(rom.coverImagePath)
                .placeholder(android.R.drawable.ic_menu_gallery) // Modification ici
                .into(holder.ivCover)
        } else {
            // Il est important de nettoyer l'image si la ROM n'a pas de jaquette
            // Sinon, avec le recyclage des vues, le jeu pourrait afficher la jaquette du jeu précédent !
            Glide.with(holder.itemView.context).clear(holder.ivCover)
            holder.ivCover.setImageResource(android.R.drawable.ic_menu_gallery)
        }

        // GESTION DU FOCUS MANETTE (Le secret de l'UX d'une console)
        holder.itemContainer.setOnFocusChangeListener { view, hasFocus ->
            if (hasFocus) {
                // Le jeu est sélectionné par le joystick : on l'agrandit (Scale)
                view.animate()
                    .scaleX(1.1f) // Agrandit de 10% en largeur
                    .scaleY(1.1f) // Agrandit de 10% en hauteur
                    .translationZ(10f) // Le met au premier plan
                    .setDuration(200) // Durée de l'animation en ms
                    .start()

                // Optionnel : Ajouter une bordure ou changer le fond pour marquer la sélection
                // view.setBackgroundResource(R.drawable.bg_focus_border)
            } else {
                // Le focus a quitté ce jeu : retour à la normale
                view.animate()
                    .scaleX(1.0f)
                    .scaleY(1.0f)
                    .translationZ(0f)
                    .setDuration(200)
                    .start()
            }
        }

        // GESTION DU CLIC (Bouton A de la manette ou toucher tactile)
        holder.itemContainer.setOnClickListener {
            onGameClicked(rom) // On déclenche l'action de lancement
        }
    }

    override fun getItemCount(): Int {
        return roms.size
    }

    fun updateRoms(newRoms: List<Rom>) {
        this.roms = newRoms
        notifyDataSetChanged() // Indique à l'interface de se rafraîchir
    }
}