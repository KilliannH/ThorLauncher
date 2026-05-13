package com.killiann.thorlauncher

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import android.widget.ImageView

class RomAdapter(
    private var roms: List<Rom>,
    private val onGameClicked: (Rom) -> Unit
) : RecyclerView.Adapter<RomAdapter.RomViewHolder>() {

    class RomViewHolder(view: View) : RecyclerView.ViewHolder(view) {

        val itemContainer: View = view.findViewById(R.id.itemContainer)

        // C'est ici que l'image s'appelle "ivCover"
        val ivCover: ImageView = view.findViewById(R.id.ivCover)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RomViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_rom, parent, false)
        return RomViewHolder(view)
    }

    override fun onBindViewHolder(holder: RomViewHolder, position: Int) {
        val rom = roms[position]

        val context = holder.itemView.context

        // 2. On récupère les paramètres de l'image en utilisant le bon nom : "ivCover"
        val layoutParams = holder.ivCover.layoutParams

        // 3. La magie opère ICI ! On vérifie la console du jeu actuel
        if (rom.consoleId.lowercase() == "gba") {
            // Format CARRÉ pour la GBA
            layoutParams.width = dpToPx(130, context)
            layoutParams.height = dpToPx(130, context)
        } else {
            // Format RECTANGLE pour les autres
            layoutParams.width = dpToPx(110, context)
            layoutParams.height = dpToPx(150, context)
        }

        // 4. On applique la nouvelle taille à "ivCover"
        holder.ivCover.layoutParams = layoutParams

        // 5. On charge l'image avec Glide
        if (rom.coverImagePath?.isNotEmpty() == true) {
            Glide.with(context)
                .load(rom.coverImagePath)
                // .placeholder(R.drawable.votre_image_par_defaut) // Optionnel
                .into(holder.ivCover) // Toujours "ivCover"
        } else {
            // Si le jeu n'a pas (encore) d'image, on peut vider l'ImageView pour éviter un bug visuel
            holder.ivCover.setImageDrawable(null)
        }

        // 6. Action au clic
        holder.itemView.setOnClickListener {
            onGameClicked(rom)
        }
    }

    // Outil de conversion dp -> pixels
    private fun dpToPx(dp: Int, context: android.content.Context): Int {
        return (dp * context.resources.displayMetrics.density).toInt()
    }

    override fun getItemCount(): Int {
        return roms.size
    }

    fun updateRoms(newRoms: List<Rom>) {
        this.roms = newRoms
        notifyDataSetChanged()
    }
}