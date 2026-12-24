package com.bahar.focusapp

import android.content.Context
import java.security.MessageDigest
import java.util.Calendar

object Prefs {
    private const val FILE = "focus_settings"
    private fun p(c: Context) = c.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun selected(c: Context): Set<String> = p(c).getStringSet("selected", emptySet())?.toSet() ?: emptySet()
    fun setSelected(c: Context, values: Set<String>) { p(c).edit().putStringSet("selected", values).apply() }

    fun scheduleEnabled(c: Context) = p(c).getBoolean("schedule_enabled", false)
    fun setScheduleEnabled(c: Context, value: Boolean) { p(c).edit().putBoolean("schedule_enabled", value).apply() }
    fun startMinute(c: Context) = p(c).getInt("start_minute", 22 * 60)
    fun endMinute(c: Context) = p(c).getInt("end_minute", 7 * 60)
    fun setStartMinute(c: Context, v: Int) { p(c).edit().putInt("start_minute", v).apply() }
    fun setEndMinute(c: Context, v: Int) { p(c).edit().putInt("end_minute", v).apply() }

    fun setPin(c: Context, pin: String) {
        val hash = MessageDigest.getInstance("SHA-256").digest(pin.toByteArray()).joinToString("") { "%02x".format(it) }
        p(c).edit().putString("pin_hash", hash).apply()
    }
    fun hasPin(c: Context) = p(c).contains("pin_hash")
    fun checkPin(c: Context, pin: String): Boolean {
        val hash = MessageDigest.getInstance("SHA-256").digest(pin.toByteArray()).joinToString("") { "%02x".format(it) }
        return hash == p(c).getString("pin_hash", "")
    }

    fun grantBreak(c: Context, packageName: String, minutes: Int) {
        p(c).edit().putLong("break_$packageName", System.currentTimeMillis() + minutes * 60_000L).apply()
    }
    fun hasBreak(c: Context, packageName: String): Boolean =
        p(c).getLong("break_$packageName", 0L) > System.currentTimeMillis()

    fun isBlocked(c: Context, packageName: String): Boolean {
        if (packageName == c.packageName || packageName == "com.android.settings") return false
        if (packageName !in selected(c) || hasBreak(c, packageName)) return false
        if (!scheduleEnabled(c)) return true
        val now = Calendar.getInstance()
        val minute = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val start = startMinute(c)
        val end = endMinute(c)
        return if (start == end) true
        else if (start < end) minute in start until end
        else minute >= start || minute < end
    }

    fun timeLabel(minutes: Int): String = "%02d:%02d".format(minutes / 60, minutes % 60)
}
