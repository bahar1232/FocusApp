package com.bahar.focusapp

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*
import java.util.concurrent.Executor

class LockActivity : Activity() {
    private var blockedPackage: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        blockedPackage = intent.getStringExtra("blocked_package") ?: ""
        showLock()
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        if (intent != null) blockedPackage = intent.getStringExtra("blocked_package") ?: blockedPackage
        showLock()
    }

    private fun showLock() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(30, 30, 30, 30)
            setBackgroundColor(0xFF10131B.toInt())
        }
        root.addView(TextView(this).apply {
            text = "קח רגע לעצמך"
            textSize = 30f
            setTextColor(-1)
            gravity = Gravity.CENTER
        }, lp(ViewGroup.LayoutParams.MATCH_PARENT, 90))
        root.addView(TextView(this).apply {
            text = "האפליקציה הזו חסומה כרגע באמצעות FocusApp."
            textSize = 17f
            setTextColor(0xFFB8C0D4.toInt())
            gravity = Gravity.CENTER
        }, lp(ViewGroup.LayoutParams.MATCH_PARENT, 80))
        root.addView(makeButton("הפסקה של 5 דקות") { grant(5) }, lp(ViewGroup.LayoutParams.MATCH_PARENT, 58))
        root.addView(makeButton("הפסקה של 10 דקות") { grant(10) }, lp(ViewGroup.LayoutParams.MATCH_PARENT, 58))
        root.addView(makeButton("פתיחה עם טביעת אצבע") { biometric() }, lp(ViewGroup.LayoutParams.MATCH_PARENT, 58))
        root.addView(makeButton("פתיחה עם PIN") { pinDialog() }, lp(ViewGroup.LayoutParams.MATCH_PARENT, 58))
        root.addView(makeButton("חזרה למסך הבית") { goHome() }, lp(ViewGroup.LayoutParams.MATCH_PARENT, 58))
        setContentView(root)
    }

    private fun grant(minutes: Int) {
        if (!Prefs.hasPin(this)) {
            AlertDialog.Builder(this).setMessage("כדי לאשר הפסקה, הגדר קודם קוד PIN במסך הראשי.")
                .setPositiveButton("הבנתי", null).show()
            return
        }
        Prefs.grantBreak(this, blockedPackage, minutes)
        goHome()
    }

    private fun pinDialog() {
        if (!Prefs.hasPin(this)) {
            AlertDialog.Builder(this).setMessage("עדיין לא הוגדר PIN. חזור למסך הראשי והגדר קוד.")
                .setPositiveButton("הבנתי", null).show()
            return
        }
        val input = EditText(this).apply { hint = "PIN"; inputType = 2 }
        AlertDialog.Builder(this).setTitle("הזן קוד").setView(input)
            .setPositiveButton("אישור") { _, _ ->
                if (Prefs.checkPin(this, input.text.toString())) {
                    Prefs.grantBreak(this, blockedPackage, 5)
                    goHome()
                } else Toast.makeText(this, "קוד שגוי", Toast.LENGTH_SHORT).show()
            }.setNegativeButton("ביטול", null).show()
    }

    private fun biometric() {
        if (Build.VERSION.SDK_INT < 28) {
            Toast.makeText(this, "טביעת אצבע אינה נתמכת בגרסת Android זו", Toast.LENGTH_LONG).show()
            return
        }
        try {
            val prompt = BiometricPrompt.Builder(this)
                .setTitle("אישור הפסקה")
                .setSubtitle("אימות באמצעות טביעת אצבע או ביומטריה זמינה")
                .setNegativeButton("ביטול", mainExecutor) { _, _ -> }
                .build()
            prompt.authenticate(
                android.os.CancellationSignal(),
                mainExecutor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                        Prefs.grantBreak(this@LockActivity, blockedPackage, 5)
                        goHome()
                    }
                }
            )
        } catch (_: Exception) {
            Toast.makeText(this, "לא ניתן להפעיל אימות ביומטרי. בדוק שטביעת אצבע מוגדרת במכשיר.", Toast.LENGTH_LONG).show()
        }
    }

    private fun goHome() {
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        i.flags = Intent.FLAG_ACTIVITY_NEW_TASK
        startActivity(i)
        finish()
    }
    private fun makeButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 16f
        setOnClickListener { action() }
    }
    private fun lp(w: Int, h: Int) = LinearLayout.LayoutParams(w, h).apply { bottomMargin = 12 }
}
