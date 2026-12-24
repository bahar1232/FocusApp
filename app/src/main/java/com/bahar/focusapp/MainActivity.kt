package com.bahar.focusapp

import android.app.Activity
import android.app.AlertDialog
import android.app.TimePickerDialog
import android.content.Intent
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

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density + 0.5f).toInt()

    private fun render() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(24))
            setBackgroundColor(0xFF10131B.toInt())
        }

        fun text(value: String, size: Float, color: Int = 0xFFFFFFFF.toInt()): TextView =
            TextView(this).apply {
                text = value
                textSize = size
                setTextColor(color)
                gravity = Gravity.CENTER
                setPadding(dp(8), dp(6), dp(8), dp(6))
            }

        root.addView(text("FocusApp", 30f), lp(MATCH, WRAP))
        root.addView(text("שליטה בזמן המסך שלך", 16f, 0xFFB8C0D4.toInt()), lp(MATCH, WRAP))

        status = text("", 15f, 0xFF8FE3B0.toInt())
        root.addView(status, lp(MATCH, 56))

        root.addView(button("בחירת אפליקציות לחסימה") { chooseApps() }, lp(MATCH, 56))

        scheduleSwitch = Switch(this).apply {
            text = "הגבלה לפי שעות בלבד"
            textSize = 17f
            setTextColor(-1)
            isChecked = Prefs.scheduleEnabled(this@MainActivity)
            setPadding(dp(8), 0, dp(8), 0)
            setOnCheckedChangeListener { _, checked ->
                Prefs.setScheduleEnabled(this@MainActivity, checked)
                refreshStatus()
            }
        }
        root.addView(scheduleSwitch, lp(MATCH, 60))

        times = text("", 16f, 0xFFB8C0D4.toInt())
        root.addView(times, lp(MATCH, 42))

        root.addView(button("שעת התחלה") { pickTime(true) }, lp(MATCH, 52))
        root.addView(button("שעת סיום") { pickTime(false) }, lp(MATCH, 52))
        root.addView(button("הגדרת קוד PIN") { setPin() }, lp(MATCH, 52))
        root.addView(button("הפעלת הרשאת חסימה") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }, lp(MATCH, 56))

        root.addView(
            text(
                "כדי שהחסימה תפעל, יש להפעיל את שירות הנגישות של FocusApp בהגדרות Android.",
                14f,
                0xFFFFD28A.toInt()
            ),
            lp(MATCH, WRAP)
        )

        root.addView(button("רענון מצב") { refreshStatus() }, lp(MATCH, 48))

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(0xFF10131B.toInt())
            addView(root, ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ))
        }
