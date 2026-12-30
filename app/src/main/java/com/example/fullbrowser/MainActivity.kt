package com.example.fullbrowser

import android.animation.ArgbEvaluator
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.ColorUtils
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout

class MainActivity : AppCompatActivity() {

    private lateinit var statusBg: View
    private lateinit var webView: WebView
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var fullscreenHolder: FrameLayout

    private val homeUrl = "https://ashrafcv.wapka.site"

    private var currentColor = Color.WHITE
    private var colorAnimator: ValueAnimator? = null
    private val handler = Handler(Looper.getMainLooper())

    // Priority 1: theme-color meta tag of the current page.
    // Priority 2: background of the element at the top, skipping body/html
    // (body background was being picked up and making the status bar light).
    private val colorJs = """
        (function(){
          function toHex(c){
            var m=c.match(/[\d.]+/g);
            if(!m||m.length<3) return null;
            var a=m.length>3?parseFloat(m[3]):1;
            if(a<0.05) return null;
            return '#'+[0,1,2].map(function(i){
              return ('0'+parseInt(m[i]).toString(16)).slice(-2);
            }).join('');
          }
          try{
            var t=document.querySelector('meta[name="theme-color"]');
            if(t && t.content){
              var x=document.createElement('canvas').getContext('2d');
              x.fillStyle=t.content;
              var v=x.fillStyle;
              if(v.charAt(0)=='#') return v;
            }
            var e=document.elementFromPoint(window.innerWidth/2,2);
            while(e && e!==document.body && e!==document.documentElement){
              var c=toHex(getComputedStyle(e).backgroundColor);
              if(c) return c;
              e=e.parentElement;
            }
          }catch(err){}
          return '#ffffff';
        })()
    """.trimIndent()

    private val zoomJs = """
        (function(){
          var m=document.querySelector('meta[name=viewport]');
          if(m){
            m.content=m.content
              .replace(/user-scalable\s*=\s*(no|0)/gi,'user-scalable=yes')
              .replace(/maximum-scale\s*=\s*[\d.]+/gi,'maximum-scale=10');
          }
        })()
    """.trimIndent()

    private val poller = object : Runnable {
        override fun run() {
            detectColor()
            handler.postDelayed(this, 500)
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= 28) {
            window.attributes.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)

        buildUi()

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            loadWithOverviewMode = true
            useWideViewPort = true
            mediaPlaybackRequiresUserGesture = false
            setSupportZoom(true)
            builtInZoomControls = true
            displayZoomControls = false
        }
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(v: WebView, r: WebResourceRequest) = false
            override fun onPageFinished(v: WebView, url: String?) {
                swipeRefresh.isRefreshing = false
                detectColor()
                v.evaluateJavascript(zoomJs, null)
            }
        }
        webView.webChromeClient = object : WebChromeClient() {
            override fun onShowCustomView(view: View, cb: CustomViewCallback) {
                fullscreenHolder.addView(view)
                fullscreenHolder.visibility = View.VISIBLE
            }
            override fun onHideCustomView() {
                fullscreenHolder.removeAllViews()
                fullscreenHolder.visibility = View.GONE
            }
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (webView.canGoBack()) webView.goBack() else finish()
            }
        })

        webView.loadUrl(intent?.dataString ?: homeUrl)
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.WHITE)
        }

        statusBg = View(this).apply { setBackgroundColor(Color.WHITE) }
        root.addView(statusBg, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0))

        webView = WebView(this)

        // উপর থেকে নিচে টানলে রিফ্রেশ
        swipeRefresh = SwipeRefreshLayout(this).apply {
            addView(
                webView,
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            )
            setOnRefreshListener { webView.reload() }
            // পেজ একদম উপরে থাকলেই শুধু রিফ্রেশ হবে
            setOnChildScrollUpCallback { _, _ -> webView.scrollY > 0 }
        }
        root.addView(
            swipeRefresh,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        )

        fullscreenHolder = FrameLayout(this).apply {
            visibility = View.GONE
            setBackgroundColor(Color.BLACK)
        }
        val container = FrameLayout(this)
        container.addView(root, FrameLayout.LayoutParams(-1, -1))
        container.addView(fullscreenHolder, FrameLayout.LayoutParams(-1, -1))
        setContentView(container)

        ViewCompat.setOnApplyWindowInsetsListener(container) { _, insets ->
            val sb = insets.getInsets(WindowInsetsCompat.Type.statusBars())
            val nav = insets.getInsets(WindowInsetsCompat.Type.navigationBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            statusBg.layoutParams.height = sb.top
            statusBg.requestLayout()
            root.setPadding(0, 0, 0, maxOf(nav.bottom, ime.bottom))
            insets
        }
    }

    private fun detectColor() {
        webView.evaluateJavascript(colorJs) { raw ->
            val hex = raw?.trim('"') ?: return@evaluateJavascript
            val target = try { Color.parseColor(hex) } catch (e: Exception) { Color.WHITE }
            applyStatusColor(target)
        }
    }

    private fun applyStatusColor(target: Int) {
        if (target == currentColor) return
        colorAnimator?.cancel()
        colorAnimator = ValueAnimator.ofObject(ArgbEvaluator(), currentColor, target).apply {
            duration = 250
            addUpdateListener { statusBg.setBackgroundColor(it.animatedValue as Int) }
            start()
        }
        currentColor = target
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars =
            ColorUtils.calculateLuminance(target) > 0.5
    }

    override fun onResume() {
        super.onResume()
        webView.onResume()
        handler.post(poller)
    }

    override fun onPause() {
        handler.removeCallbacks(poller)
        webView.onPause()
        super.onPause()
    }

    override fun onDestroy() {
        webView.destroy()
        super.onDestroy()
    }
}
