package com.killiann.thorlauncher

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class ConsoleAdapter(
    private var categories: List<ConsoleCategory>,
    private val onGameClicked: (Rom) -> Unit
) : RecyclerView.Adapter<ConsoleAdapter.ConsoleViewHolder>() {

    class ConsoleViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvConsoleName: TextView = view.findViewById(R.id.tvConsoleName)
        val recyclerViewGames: RecyclerView = view.findViewById(R.id.recyclerViewConsoleGames)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ConsoleViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_console, parent, false)
        return ConsoleViewHolder(view)
    }

    override fun onBindViewHolder(holder: ConsoleViewHolder, position: Int) {
        val category = categories[position]

        holder.tvConsoleName.text = category.consoleName

        // On configure la liste horizontale des jeux pour cette console spécifique
        holder.recyclerViewGames.layoutManager = LinearLayoutManager(
            holder.itemView.context,
            LinearLayoutManager.HORIZONTAL,
            false
        )

        // On réutilise votre RomAdapter !
        val romAdapter = RomAdapter(category.games, onGameClicked)
        holder.recyclerViewGames.adapter = romAdapter
    }

    override fun getItemCount(): Int = categories.size

    fun updateCategories(newCategories: List<ConsoleCategory>) {
        this.categories = newCategories
        notifyDataSetChanged()
    }
}