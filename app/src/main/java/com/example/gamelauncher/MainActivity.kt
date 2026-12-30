package com.example.gamelauncher

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

data class AppItem(val name: String, val pkg: String, val icon: Drawable)

class MainActivity : AppCompatActivity() {

    private var all: List<AppItem> = emptyList()
    private lateinit var adapter: AppAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0d0f1a"))
            setPadding(32, 80, 32, 0)
        }

        val title = TextView(this).apply {
            text = "My Games"
            textSize = 28f
            setTextColor(Color.WHITE)
        }

        val search = EditText(this).apply {
            hint = "Search apps..."
            setHintTextColor(Color.GRAY)
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#1b1f33"))
            setPadding(32, 32, 32, 32)
        }

        val list = RecyclerView(this).apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
        }

        root.addView(title)
        root.addView(search, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = 24; bottomMargin = 24 })
        root.addView(list, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        setContentView(root)

        all = loadApps()
        adapter = AppAdapter(all) { launch(it) }
        list.adapter = adapter

        search.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                val q = s.toString().lowercase()
                adapter.update(all.filter { it.name.lowercase().contains(q) })
            }
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        })
    }

    private fun loadApps(): List<AppItem> {
        val pm = packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(intent, 0)
            .map {
                AppItem(
                    it.loadLabel(pm).toString(),
                    it.activityInfo.packageName,
                    it.loadIcon(pm)
                )
            }
            .filter { it.pkg != packageName }
            .sortedBy { it.name.lowercase() }
    }

    private fun launch(item: AppItem) {
        val i = packageManager.getLaunchIntentForPackage(item.pkg)
        if (i != null) startActivity(i)
    }
}

class AppAdapter(
    private var items: List<AppItem>,
    private val onClick: (AppItem) -> Unit
) : RecyclerView.Adapter<AppAdapter.VH>() {

    class VH(val row: LinearLayout, val icon: ImageView, val label: TextView) :
        RecyclerView.ViewHolder(row)

    fun update(newItems: List<AppItem>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val ctx = parent.context
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(24, 24, 24, 24)
            layoutParams = RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        val icon = ImageView(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(120, 120)
        }
        val label = TextView(ctx).apply {
            textSize = 18f
            setTextColor(Color.WHITE)
            setPadding(32, 0, 0, 0)
        }
        row.addView(icon)
        row.addView(label)
        return VH(row, icon, label)
    }

    override fun onBindViewHolder(h: VH, pos: Int) {
        val item = items[pos]
        h.icon.setImageDrawable(item.icon)
        h.label.text = item.name
        h.row.setOnClickListener { onClick(item) }
    }

    override fun getItemCount() = items.size
}
