package com.killiann.thorlauncher

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class ConsoleMenuAdapter(
    private var categories: List<ConsoleCategory>,
    private val onConsoleClicked: (ConsoleCategory) -> Unit
) : RecyclerView.Adapter<ConsoleMenuAdapter.ConsoleMenuViewHolder>() {

    class ConsoleMenuViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivConsoleIcon: ImageView = view.findViewById(R.id.ivConsoleIcon)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ConsoleMenuViewHolder {
        // On charge votre tout nouveau design XML !
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_console_menu, parent, false)
        return ConsoleMenuViewHolder(view)
    }

    override fun onBindViewHolder(holder: ConsoleMenuViewHolder, position: Int) {
        val category = categories[position]
        val context = holder.itemView.context

        // 2. LA MAGIE AUTOMATIQUE : On devine le nom de l'image ("ic_gba")
        val iconName = "ic_${category.consoleName.lowercase()}"

        // On demande à Android s'il connaît une image qui porte ce nom
        val resourceId = context.resources.getIdentifier(iconName, "drawable", context.packageName)

        if (resourceId != 0) {
            // L'image existe ! On l'affiche.
            holder.ivConsoleIcon.setImageResource(resourceId)
        } else {
            // L'image n'a pas été trouvée (vous avez oublié de la mettre).
            // On affiche une petite image par défaut (une manette par exemple) pour éviter un vide.
            holder.ivConsoleIcon.setImageResource(android.R.drawable.ic_menu_gallery)
        }

        // 3. Action au clic
        holder.itemView.setOnClickListener {
            onConsoleClicked(category)
        }
    }

    override fun getItemCount() = categories.size

    fun updateCategories(newCategories: List<ConsoleCategory>) {
        categories = newCategories
        notifyDataSetChanged()
    }
}