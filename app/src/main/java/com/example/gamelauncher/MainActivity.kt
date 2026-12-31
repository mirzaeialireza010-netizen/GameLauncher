package com.example.gamelauncher

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView

data class AppItem(val name: String, val pkg: String, val icon: Drawable)

class MainActivity : AppCompatActivity() {

    private lateinit var store: Store
    private var installed: List<AppItem> = emptyList()
    private lateinit var adapter: GameAdapter
    private lateinit var search: EditText
    private lateinit var recent: TextView
    private var sort = "name"

    private val neon = Color.parseColor("#00f5d4")
    private val pink = Color.parseColor("#ff2e97")
    private val bg = Color.parseColor("#0a0b16")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = Store(this)
        installed = loadApps()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(32, 90, 32, 0)
        }

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val title = TextView(this).apply {
            text = "MY GAMES"
            textSize = 28f
            setTextColor(neon)
            setShadowLayer(24f, 0f, 0f, neon)
            letterSpacing = 0.15f
        }
        val stats = btn("Stats", pink) { showStats() }
        val add = btn("+", neon) { pickGames() }
        top.addView(title, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        top.addView(stats)
        top.addView(add)

        recent = TextView(this).apply {
            textSize = 14f
            setTextColor(Color.parseColor("#9aa0c0"))
            setPadding(0, 24, 0, 8)
        }

        search = EditText(this).apply {
            hint = "Search your games..."
            setHintTextColor(Color.GRAY)
            setTextColor(Color.WHITE)
            background = glow(Color.parseColor("#14172b"), neon, 2)
            setPadding(36, 28, 36, 28)
        }

        val sorts = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 16, 0, 16)
        }
        sorts.addView(btn("A-Z", neon) { sort = "name"; refresh() })
        sorts.addView(btn("Most played", neon) { sort = "time"; refresh() })
        sorts.addView(btn("Recent", neon) { sort = "last"; refresh() })

        val list = RecyclerView(this).apply {
            layoutManager = GridLayoutManager(this@MainActivity, 2)
        }
        adapter = GameAdapter(emptyList(), store, neon, pink,
            { launch(it) }, { store.toggleFav(it.pkg); refresh() })
        list.adapter = adapter

        root.addView(top)
        root.addView(recent)
        root.addView(search)
        root.addView(sorts)
        root.addView(list, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)

        search.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) { refresh() }
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        })
    }

    override fun onResume() {
        super.onResume()
        val pkg = store.startedPkg()
        if (pkg != null) {
            val mins = (System.currentTimeMillis() - store.startedAt()) / 60000
            if (mins in 1..720) store.addMinutes(pkg, mins)
            store.setStarted(null, 0)
        }
        refresh()
    }

    private fun refresh() {
        val chosen = store.games()
        val q = search.text.toString().lowercase()
        var shown = installed.filter { it.pkg in chosen && it.name.lowercase().contains(q) }
        shown = when (sort) {
            "time" -> shown.sortedByDescending { store.minutes(it.pkg) }
            "last" -> shown.sortedByDescending { store.last(it.pkg) }
            else -> shown.sortedBy { it.name.lowercase() }
        }
        shown = shown.sortedByDescending { it.pkg in store.favs() }
        adapter.update(shown)

        val rec = installed.filter { it.pkg in chosen && store.last(it.pkg) > 0 }
            .sortedByDescending { store.last(it.pkg) }.take(3)
        recent.text = if (chosen.isEmpty()) "Tap + to choose your games"
            else if (rec.isEmpty()) "Launch a game to see it here"
            else "Recently played: " + rec.joinToString(", ") { it.name }
    }

    private fun pickGames() {
        val names = installed.map { it.name }.toTypedArray()
        val chosen = store.games().toMutableSet()
        val checked = BooleanArray(installed.size) { installed[it].pkg in chosen }
        AlertDialog.Builder(this)
            .setTitle("Choose your games")
            .setMultiChoiceItems(names, checked) { _, i, on ->
                if (on) chosen.add(installed[i].pkg) else chosen.remove(installed[i].pkg)
            }
            .setPositiveButton("Save") { _, _ -> store.setGames(chosen); refresh() }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showStats() {
        val chosen = installed.filter { it.pkg in store.games() }
        val total = chosen.sumOf { store.minutes(it.pkg) }
        val launches = chosen.sumOf { store.launches(it.pkg) }
        val lines = chosen.sortedByDescending { store.minutes(it.pkg) }.joinToString("\n") {
            it.name + ": " + fmt(store.minutes(it.pkg)) + ", " + store.launches(it.pkg) + " launches"
        }
        AlertDialog.Builder(this)
            .setTitle("Total " + fmt(total) + ", " + launches + " launches")
            .setMessage(if (lines.isEmpty()) "No games yet." else lines)
            .setPositiveButton("OK", null)
            .show()
    }

    private fun fmt(m: Long) = (m / 60).toString() + "h " + (m % 60) + "m"

    private fun launch(item: AppItem) {
        val i = packageManager.getLaunchIntentForPackage(item.pkg) ?: return
        store.addLaunch(item.pkg)
        store.setLast(item.pkg, System.currentTimeMillis())
        store.setStarted(item.pkg, System.currentTimeMillis())
        startActivity(i)
    }

    private fun loadApps(): List<AppItem> {
        val pm = packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(intent, 0)
            .map { AppItem(it.loadLabel(pm).toString(), it.activityInfo.packageName, it.loadIcon(pm)) }
            .filter { it.pkg != packageName }
            .sortedBy { it.name.lowercase() }
    }

    private fun glow(fill: Int, stroke: Int, w: Int) = GradientDrawable().apply {
        setColor(fill)
        cornerRadius = 36f
        setStroke(w, stroke)
    }

    private fun btn(label: String, color: Int, onClick: () -> Unit) = TextView(this).apply {
        text = label
        setTextColor(color)
        setShadowLayer(12f, 0f, 0f, color)
        textSize = 14f
        setPadding(28, 16, 28, 16)
        background = glow(Color.TRANSPARENT, color, 2)
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { marginStart = 12 }
        setOnClickListener { onClick() }
    }
}
