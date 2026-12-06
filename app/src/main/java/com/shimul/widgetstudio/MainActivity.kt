package com.shimul.widgetstudio

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private val bg = Color.rgb(11, 11, 18)
    private val panel = Color.rgb(28, 25, 43)
    private val purple = Color.rgb(167, 139, 250)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        if (Build.VERSION.SDK_INT >= 28) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_NEVER
            }
        }
        build()
    }

    private fun build() {
        val scroll = ScrollView(this).apply {
            setBackgroundColor(bg)
            isFillViewport = true
            clipToPadding = false
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(24), dp(22), dp(28))
        }
        scroll.addView(root)
        scroll.setOnApplyWindowInsetsListener { _, insets ->
            val topInset = if (Build.VERSION.SDK_INT >= 30) insets.getInsets(android.view.WindowInsets.Type.statusBars() or android.view.WindowInsets.Type.displayCutout()).top else insets.systemWindowInsetTop
            val bottomInset = if (Build.VERSION.SDK_INT >= 30) insets.getInsets(android.view.WindowInsets.Type.navigationBars()).bottom else insets.systemWindowInsetBottom
            root.setPadding(dp(22), dp(24) + topInset, dp(22), dp(28) + bottomInset)
            insets
        }
        setContentView(scroll)
        root.addView(text("WIDGET STUDIO", 12, purple, true).apply { letterSpacing = .22f })
        root.addView(text("Your screen.\nYour aesthetic.", 34, Color.WHITE, true).apply { setPadding(0, dp(14), 0, dp(8)) })
        root.addView(text("Create beautiful iOS-inspired widgets for your Android home screen.", 14, 0xFFB9B5C9.toInt(), false))
        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(18))
            background = rounded(0xFF29223F.toInt(), 26)
        }
        hero.addView(text("THE WIDGET EDITOR", 11, 0xFFC4B5FD.toInt(), true))
        hero.addView(text("10:24", 42, Color.WHITE, true).apply { setPadding(0, dp(10), 0, 0) })
        hero.addView(text("MONDAY  ·  DECEMBER 06", 10, 0xFFD8D2EA.toInt(), true))
        hero.addView(text("GLASS  •  MINIMAL  •  AESTHETIC", 10, 0xFFA78BFA.toInt(), true).apply { setPadding(0, dp(18), 0, 0) })
        root.addView(hero, margin(top = dp(24), bottom = dp(22)))
        root.addView(text("EXPLORE WIDGETS", 12, Color.WHITE, true).apply { setPadding(0, dp(4), 0, dp(12)) })
        addCard(root, "01  /  CLOCK STUDIO", "Minimal, digital and elegant clock styles", "ADD CLOCK WIDGET", ClockWidgetProvider::class.java)
        addCard(root, "02  /  CALENDAR", "A clean date and day view for your home screen", "ADD CALENDAR WIDGET", CalendarWidgetProvider::class.java)
        addCard(root, "03  /  BATTERY", "Keep battery percentage in your aesthetic setup", "ADD BATTERY WIDGET", BatteryWidgetProvider::class.java)
        addCard(root, "04  /  DAILY QUOTES", "A little inspiration, right where you need it", "ADD QUOTE WIDGET", QuoteWidgetProvider::class.java)
        addCard(root, "05  /  PHOTO MEMORY", "Give your favourite moments a place on screen", "ADD PHOTO WIDGET", PhotoWidgetProvider::class.java)
        root.addView(text("PERSONALIZE YOUR HOME SCREEN", 11, purple, true).apply { setPadding(0, dp(18), 0, dp(8)) })
        root.addView(text("1. Long-press an empty area on your Android home screen.\n2. Choose Widgets.\n3. Find Widget Studio.\n4. Drag your favourite widget onto the screen.\n\nTip: Resize widgets and pair them with matching wallpapers for an iPhone-inspired look.", 13, 0xFFB9B5C9.toInt(), false).apply {
            setPadding(dp(15), dp(14), dp(15), dp(14))
            background = rounded(panel, 18)
        })
        root.addView(text("MADE FOR YOUR AESTHETIC  ✦  WIDGET STUDIO", 10, 0xFF777286.toInt(), true).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(24), 0, 0)
        })
    }

    private fun addCard(root: LinearLayout, title: String, desc: String, action: String, cls: Class<*>) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(15), dp(16), dp(15))
            background = rounded(panel, 20)
        }
        card.addView(text(title, 12, 0xFFC4B5FD.toInt(), true))
        card.addView(text(desc, 13, 0xFFD5D1E1.toInt(), false).apply { setPadding(0, dp(7), 0, dp(12)) })
        val btn = Button(this).apply {
            text = action
            textSize = 10f
            setTextColor(Color.WHITE)
            isAllCaps = false
            background = rounded(0xFF7654D8.toInt(), 14)
            setOnClickListener { pinWidget(cls) }
        }
        card.addView(btn, LinearLayout.LayoutParams(-1, dp(44)))
        root.addView(card, margin(bottom = dp(12)))
    }

    private fun pinWidget(cls: Class<*>) {
        if (Build.VERSION.SDK_INT >= 26) {
            val manager = getSystemService(AppWidgetManager::class.java)
            if (manager.isRequestPinAppWidgetSupported) manager.requestPinAppWidget(ComponentName(this, cls), null, null)
            else showMessage("Open your home screen Widgets menu to add Widget Studio.")
        } else showMessage("Long-press your home screen, open Widgets, then choose Widget Studio.")
    }

    private fun showMessage(s: String) {
        android.widget.Toast.makeText(this, s, android.widget.Toast.LENGTH_LONG).show()
    }

    private fun text(s: String, size: Int, color: Int, bold: Boolean) = TextView(this).apply {
        text = s
        textSize = size.toFloat()
        setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
        setStroke(dp(1), 0x22FFFFFF)
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun margin(bottom: Int = 0, top: Int = 0) = LinearLayout.LayoutParams(-1, -2).apply {
        this.bottomMargin = bottom
        this.topMargin = top
    }
}