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

    private val pageUrl = "https://ashrafcv.wapka.site"
    private val headerColor = Color.parseColor("#111111")
    private val handler = Handler(Looper.getMainLooper())

    // Money পেজের হেডার গ্রেডিয়েন্ট (theme-color #111111 হলে ব্যবহার হবে)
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

    // পেজের theme-color, না থাকলে body/html এর আসল ব্যাকগ্রাউন্ড রং
    private val readColorJs = """
        (function(){
            var m = document.querySelector('meta[name="theme-color"]');
            if (m && m.content) return m.content;
            var c = getComputedStyle(document.body).backgroundColor;
            if (!c || c === 'rgba(0, 0, 0, 0)' || c === 'transparent') {
                c = getComputedStyle(document.documentElement).backgroundColor;
            }
            return c || '';
        })();
    """.trimIndent()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.WHITE

        root = FrameLayout(this)
        root.setBackgroundColor(Color.WHITE)

        webView = WebView(this)
        webView.setBackgroundColor(Color.WHITE)
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.isVerticalScrollBarEnabled = false
        webView.isHorizontalScrollBarEnabled = false
        webView.overScrollMode = View.OVER_SCROLL_NEVER

        webView.webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                // আগের পেজের রং যেন নতুন পেজে না আসে
                applySolidColor(Color.WHITE)
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                readPageColor(view)
                // পেজের JavaScript পরে কিছু বসালে আবার পড়া
                handler.postDelayed({ readPageColor(view) }, 800)
            }
        }

        statusBg = View(this)
        statusBg.layoutParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0
        ).apply { gravity = Gravity.TOP }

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

        applySolidColor(Color.WHITE)
        webView.loadUrl(pageUrl)
    }

    private fun readPageColor(view: WebView?) {
        view?.evaluateJavascript(readColorJs) { raw ->
            val color = parseColor(raw)
            when {
                color == null -> applySolidColor(Color.WHITE)
                color == headerColor -> applyHeaderGradient()
                else -> applySolidColor(color)
            }
        }
    }

    // "#111111" বা "rgb(r, g, b)" দুই ধরনের রংই বোঝে
    private fun parseColor(raw: String?): Int? {
        if (raw == null) return null
        val clean = raw.trim().removeSurrounding("\"")
        if (clean.isEmpty() || clean == "null") return null

        return try {
            if (clean.startsWith("#")) {
                Color.parseColor(clean)
            } else if (clean.startsWith("rgb")) {
                val nums = Regex("[\\d.]+").findAll(clean).map { it.value.toDouble().toInt() }.toList()
                if (nums.size < 3) return null
                // rgba(..., 0) হলে স্বচ্ছ, তাই বাদ
                if (nums.size == 4 && nums[3] == 0) return null
                Color.rgb(nums[0], nums[1], nums[2])
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun applyHeaderGradient() {
        statusBg.background = headerGradient
        setLightIcons(false)
    }

    private fun applySolidColor(color: Int) {
        statusBg.background = null
        statusBg.setBackgroundColor(color)
        setLightIcons(ColorUtils.calculateLuminance(color) > 0.5)
    }

    private fun setLightIcons(light: Boolean) {
        WindowInsetsControllerCompat(window, window.decorView)
            .isAppearanceLightStatusBars = light
    }
}
