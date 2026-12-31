package com.example.gamelauncher

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class GameAdapter(
    private var items: List<AppItem>,
    private val store: Store,
    private val neon: Int,
    private val pink: Int,
    private val onClick: (AppItem) -> Unit,
    private val onFav: (AppItem) -> Unit
) : RecyclerView.Adapter<GameAdapter.VH>() {

    class VH(val card: LinearLayout, val icon: ImageView,
             val name: TextView, val time: TextView) : RecyclerView.ViewHolder(card)

    fun update(list: List<AppItem>) {
        items = list
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val ctx = parent.context
        val card = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(24, 32, 24, 32)
            layoutParams = RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(12, 12, 12, 12) }
        }
        val icon = ImageView(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(180, 180)
        }
        val name = TextView(ctx).apply {
            textSize = 16f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, 16, 0, 4)
        }
        val time = TextView(ctx).apply {
            textSize = 12f
            setTextColor(Color.parseColor("#9aa0c0"))
            gravity = Gravity.CENTER
        }
        card.addView(icon)
        card.addView(name)
        card.addView(time)
        return VH(card, icon, name, time)
    }

    override fun onBindViewHolder(h: VH, pos: Int) {
        val item = items[pos]
        val fav = item.pkg in store.favs()
        val edge = if (fav) pink else neon

        h.card.background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(Color.parseColor("#1a1d36"), Color.parseColor("#0f1124"))
        ).apply {
            cornerRadius = 40f
            setStroke(3, edge)
        }
        h.card.elevation = 24f

        h.icon.setImageDrawable(item.icon)
        h.name.text = (if (fav) "\u2605 " else "") + item.name
        h.name.setShadowLayer(if (fav) 16f else 0f, 0f, 0f, pink)

        val m = store.minutes(item.pkg)
        h.time.text = (m / 60).toString() + "h " + (m % 60) + "m played"

        h.card.setOnClickListener { onClick(item) }
        h.card.setOnLongClickListener { onFav(item); true }
    }

    override fun getItemCount() = items.size
}
