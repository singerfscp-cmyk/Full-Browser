package com.example.fullbrowser

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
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
    private val pageUrl = "https://ashrafcv.wapka.site"
    private val handler = Handler(Looper.getMainLooper())

    // Money হেডারের গ্রেডিয়েন্ট (স্ট্যাটাস বারের ডিফল্ট)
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

    private val readThemeJs =
        "(function(){var m=document.querySelector('meta[name=\"theme-color\"]');return m?m.content:'';})();"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = defaultColor

        root = FrameLayout(this)
        root.setBackgroundColor(defaultColor)

        webView = WebView(this)
        webView.setBackgroundColor(defaultColor)
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.isVerticalScrollBarEnabled = false
        webView.isHorizontalScrollBarEnabled = false
        webView.overScrollMode = View.OVER_SCROLL_NEVER

        webView.webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                applyHeaderGradient()
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                readThemeColor(view)
                // পেজের JavaScript পরে meta ট্যাগ বসালে আবার পড়া
                handler.postDelayed({ readThemeColor(view) }, 800)
            }
        }

        statusBg = View(this)
        statusBg.layoutParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0
        ).apply { gravity = Gravity.TOP }

        // WebView স্ট্যাটাস বারের নিচ থেকে শুরু হবে, তাই স্ক্রলে লেখা ঢাকা পড়বে না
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
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())

            statusBg.layoutParams.height = bars.top
            statusBg.requestLayout()

            val lp = webView.layoutParams as FrameLayout.LayoutParams
            lp.topMargin = bars.top
            lp.bottomMargin = bars.bottom
            webView.layoutParams = lp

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

    private fun readThemeColor(view: WebView?) {
        view?.evaluateJavascript(readThemeJs) { raw ->
            val color = parseColor(raw)
            if (color == null) {
                applyHeaderGradient()
            } else {
                applySolidColor(color)
            }
        }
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
