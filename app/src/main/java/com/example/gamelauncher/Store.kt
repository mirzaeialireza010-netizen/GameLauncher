package com.example.gamelauncher

import android.content.Context

class Store(context: Context) {
    private val p = context.getSharedPreferences("launcher", Context.MODE_PRIVATE)

    fun games(): Set<String> = p.getStringSet("games", emptySet()) ?: emptySet()
    fun setGames(s: Set<String>) = p.edit().putStringSet("games", s).apply()

    fun favs(): Set<String> = p.getStringSet("favs", emptySet()) ?: emptySet()
    fun toggleFav(pkg: String) {
        val s = favs().toMutableSet()
        if (!s.add(pkg)) s.remove(pkg)
        p.edit().putStringSet("favs", s).apply()
    }

    fun minutes(pkg: String) = p.getLong("min_$pkg", 0L)
    fun addMinutes(pkg: String, m: Long) =
        p.edit().putLong("min_$pkg", minutes(pkg) + m).apply()

    fun launches(pkg: String) = p.getInt("cnt_$pkg", 0)
    fun addLaunch(pkg: String) =
        p.edit().putInt("cnt_$pkg", launches(pkg) + 1).apply()

    fun last(pkg: String) = p.getLong("last_$pkg", 0L)
    fun setLast(pkg: String, t: Long) = p.edit().putLong("last_$pkg", t).apply()

    fun startedAt() = p.getLong("started_at", 0L)
    fun startedPkg(): String? = p.getString("started_pkg", null)
    fun setStarted(pkg: String?, t: Long) =
        p.edit().putString("started_pkg", pkg).putLong("started_at", t).apply()
}
