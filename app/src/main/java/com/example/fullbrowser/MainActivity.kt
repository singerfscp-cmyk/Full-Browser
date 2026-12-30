package com.example.moneyscreen

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.ColorUtils
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

class MainActivity : AppCompatActivity() {

    private val defaultColor = Color.parseColor("#111111")
    private val pageUrl = "https://your-link-here/money.html" // আপনার সাইটের লিংক

    // Money হেডারের গ্রেডিয়েন্ট: বাঁ দিকে হালকা ধূসর, ডান দিকে সামান্য সোনালি ছোপ
    private val headerGradient = GradientDrawable(
        GradientDrawable.Orientation.LEFT_RIGHT,
        intArrayOf(
            Color.parseColor("#353535"),
            Color.parseColor("#1E1E1E"),
            Color.parseColor("#2A2820")
        )
    )

    private lateinit var root: FrameLayout
    private lateinit var webView: WebView
    private lateinit var statusBg: View

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.TRANSPARENT

        root = FrameLayout(this).apply { setBackgroundColor(defaultColor) }

        webView = WebView(this).apply {
            setBackgroundColor(defaultColor)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true

            // স্ক্রল বার লুকানো
            isVerticalScrollBarEnabled = false
            isHorizontalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER

            webViewClient = object : WebViewClient() {
                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    applyHeaderGradient()
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    val js = "(function(){var m=document.querySelector('meta[name=\"theme-color\"]');return m?m.content:'';})();"
                    view?.evaluateJavascript(js) { raw ->
                        val color = parseColor(raw)
                        if (color == null || color == defaultColor) {
                            // Money পেজ বা রং না থাকলে: হেডারের মতো গ্রেডিয়েন্ট
                            applyHeaderGradient()
                        } else {
                            applySolidColor(color)
                        }
                    }
                }
            }
        }

        // স্ট্যাটাস বারের নিচের জায়গা (গ্রেডিয়েন্ট বা সলিড রং)
        statusBg = View(this).apply {
            layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0)
                .apply { gravity = Gravity.TOP }
            background = headerGradient
        }

        root.addView(
            webView,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
        root.addView(statusBg)
        setContentView(root)

        ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
            val top = insets.getInsets(WindowInsetsCompat.Type.systemBars()).top
            val bottom = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom
            statusBg.layoutParams.height = top
            statusBg.requestLayout()
            webView.setPadding(0, top, 0, bottom)
            insets
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (webView.canGoBack()) webView.goBack() else finish()
            }
        })

        applyHeaderGradient()
        webView.loadUrl(pageUrl)
    }

    private fun parseColor(raw: String?): Int? {
        if (raw == null) return null
        val clean = raw.trim().removeSurrounding("\"")
        if (clean.isEmpty() || clean == "null") return null
        return try {
            Color.parseColor(clean)
        } catch (e: IllegalArgumentException) {
            null
        }
    }

    private fun applyHeaderGradient() {
        statusBg.background = headerGradient
        // গাঢ় রং, তাই সাদা আইকন
        setLightIcons(false)
    }

    private fun applySolidColor(color: Int) {
        statusBg.setBackgroundColor(color)
        setLightIcons(ColorUtils.calculateLuminance(color) > 0.5)
    }

    private fun setLightIcons(light: Boolean) {
        WindowInsetsControllerCompat(window, window.decorView)
            .isAppearanceLightStatusBars = light
    }
}
