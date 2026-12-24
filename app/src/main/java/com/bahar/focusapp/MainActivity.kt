package com.bahar.focusapp

import android.app.Activity
import android.app.AlertDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var scheduleSwitch: Switch
    private lateinit var times: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        render()
    }

    override fun onResume() {
        super.onResume()
        if (::status.isInitialized) refreshStatus()
    }

    private fun render() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 36, 28, 28)
            setBackgroundColor(0xFF10131B.toInt())
        }
        fun text(value: String, size: Float, color: Int = 0xFFFFFFFF.toInt()): TextView =
            TextView(this).apply { text = value; textSize = size; setTextColor(color); gravity = Gravity.CENTER }
        root.addView(text("FocusApp", 30f))
        root.addView(text("שליטה בזמן המסך שלך", 16f, 0xFFB8C0D4.toInt()))
        status = text("", 15f, 0xFF8FE3B0.toInt())
        root.addView(status, lp(WRAP, 52))
        val choose = button("בחירת אפליקציות לחסימה") { chooseApps() }
        root.addView(choose, lp(MATCH, 56))

        scheduleSwitch = Switch(this).apply {
            text = "הגבלה לפי שעות בלבד"
            textSize = 17f
            setTextColor(-1)
            isChecked = Prefs.scheduleEnabled(this@MainActivity)
            setOnCheckedChangeListener { _, checked ->
                Prefs.setScheduleEnabled(this@MainActivity, checked)
                refreshStatus()
            }
        }
        root.addView(scheduleSwitch, lp(MATCH, 58))
        times = text("", 16f, 0xFFB8C0D4.toInt())
        root.addView(times, lp(MATCH, 34))
        root.addView(button("שעת התחלה") { pickTime(true) }, lp(MATCH, 48))
        root.addView(button("שעת סיום") { pickTime(false) }, lp(MATCH, 48))
        root.addView(button("הגדרת קוד PIN") { setPin() }, lp(MATCH, 48))
        root.addView(button("הפעלת הרשאת חסימה") { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }, lp(MATCH, 56))
        root.addView(text("כדי שהחסימה תפעל, יש להפעיל את שירות הנגישות של FocusApp בהגדרות Android.", 14f, 0xFFFFD28A.toInt()), lp(MATCH, 70))
        root.addView(button("רענון מצב") { refreshStatus() }, lp(MATCH, 44))
        setContentView(ScrollView(this).apply { addView(root) })
        refreshStatus()
    }

    private fun refreshStatus() {
        val count = Prefs.selected(this).size
        status.text = "נבחרו $count אפליקציות • " +
            if (scheduleSwitch.isChecked) "חסימה בשעות שנקבעו" else "חסימה בכל שעות היום"
        times.text = "${Prefs.timeLabel(Prefs.startMinute(this))}  עד  ${Prefs.timeLabel(Prefs.endMinute(this))}"
    }

    private fun chooseApps() {
        val pm = packageManager
        val apps = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .mapNotNull { ri ->
                val pkg = ri.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == packageName) null else pkg to (ri.loadLabel(pm)?.toString() ?: pkg)
            }.distinctBy { it.first }.sortedBy { it.second.lowercase() }
        val selected = Prefs.selected(this).toMutableSet()
        val labels = apps.map { it.second }.toTypedArray()
        val checked = BooleanArray(apps.size) { apps[it].first in selected }
        AlertDialog.Builder(this)
            .setTitle("בחר אפליקציות לחסימה")
            .setMultiChoiceItems(labels, checked) { _, which, isChecked ->
                if (isChecked) selected.add(apps[which].first) else selected.remove(apps[which].first)
            }
            .setPositiveButton("שמירה") { _, _ -> Prefs.setSelected(this, selected); refreshStatus() }
            .setNegativeButton("ביטול", null).show()
    }

    private fun pickTime(start: Boolean) {
        val current = if (start) Prefs.startMinute(this) else Prefs.endMinute(this)
        TimePickerDialog(this, { _, hour, minute ->
            val value = hour * 60 + minute
            if (start) Prefs.setStartMinute(this, value) else Prefs.setEndMinute(this, value)
            refreshStatus()
        }, current / 60, current % 60, true).show()
    }

    private fun setPin() {
        val input = EditText(this).apply { hint = "קוד בן 4 ספרות לפחות"; inputType = 2 }
        AlertDialog.Builder(this).setTitle("הגדרת PIN").setView(input)
            .setPositiveButton("שמירה") { _, _ ->
                val pin = input.text.toString()
                if (pin.length >= 4) { Prefs.setPin(this, pin); Toast.makeText(this, "הקוד נשמר", Toast.LENGTH_SHORT).show() }
                else Toast.makeText(this, "הקוד חייב להכיל לפחות 4 ספרות", Toast.LENGTH_LONG).show()
            }.setNegativeButton("ביטול", null).show()
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 16f
        setOnClickListener { action() }
    }
    private fun lp(width: Int, height: Int) = LinearLayout.LayoutParams(width, height).apply { bottomMargin = 8 }
    companion object { const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT; const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT }
}
