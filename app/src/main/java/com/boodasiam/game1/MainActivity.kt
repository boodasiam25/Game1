package com.boodasiam.game1

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.opengl.GLSurfaceView
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import kotlin.math.min

private val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
private val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
private val GOLD = Color.parseColor("#e0a030")
private val BROWN = Color.parseColor("#6b4f2e")
private val GREEN = Color.parseColor("#4caf50")
private val GOLD_TEXT = Color.parseColor("#ffd27a")

class MainActivity : Activity() {

    private val game = Game()
    private lateinit var gl: GLSurfaceView
    private lateinit var hud: TextView
    private lateinit var flashTv: TextView
    private lateinit var orderTv: TextView
    private lateinit var plateTv: TextView
    private lateinit var progressTv: TextView
    private lateinit var serveBtn: Button
    private lateinit var overlay: FrameLayout
    private lateinit var overlayBox: LinearLayout
    private val ingBtns = linkedMapOf<String, Button>()
    private var shown: Mode? = null

    private val handler = Handler(Looper.getMainLooper())
    private val ticker = object : Runnable {
        override fun run() {
            refresh()
            handler.postDelayed(this, 100L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        gl = GLSurfaceView(this).apply {
            setEGLContextClientVersion(2)
            setRenderer(SceneRenderer(game))
        }
        setContentView(buildRoot())
    }

    override fun onResume() {
        super.onResume()
        gl.onResume()
        handler.post(ticker)
    }

    override fun onPause() {
        super.onPause()
        gl.onPause()
        handler.removeCallbacks(ticker)
    }

    private fun tv(size: Float, color: Int = Color.WHITE): TextView = TextView(this).apply {
        textSize = size
        setTextColor(color)
        gravity = Gravity.CENTER
        typeface = Typeface.DEFAULT_BOLD
        setPadding(10, 6, 10, 6)
    }

    private fun btn(label: String, bg: Int = GOLD, onClick: () -> Unit): Button =
        Button(this).apply {
            text = label
            setBackgroundColor(bg)
            setTextColor(Color.BLACK)
            isAllCaps = false
            setOnClickListener { onClick() }
        }

    private fun fullW() = LinearLayout.LayoutParams(MATCH, WRAP).apply { setMargins(0, 8, 0, 8) }

    private fun buildRoot(): FrameLayout {
        val column = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        column.addView(gl, LinearLayout.LayoutParams(MATCH, 0, 0.62f))
        column.addView(buildPlayPanel(), LinearLayout.LayoutParams(MATCH, 0, 0.38f))

        hud = tv(15f).apply {
            setBackgroundColor(Color.argb(170, 0, 0, 0))
            setPadding(16, 14, 16, 14)
        }

        flashTv = tv(24f).apply { alpha = 0f }

        overlayBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(48, 60, 48, 60)
        }
        overlay = FrameLayout(this).apply {
            setBackgroundColor(Color.argb(225, 0, 0, 0))
            visibility = View.GONE
            addView(ScrollView(this@MainActivity).apply { addView(overlayBox) },
                FrameLayout.LayoutParams(MATCH, MATCH))
        }

        val root = FrameLayout(this)
        root.addView(column, FrameLayout.LayoutParams(MATCH, MATCH))
        root.addView(hud, FrameLayout.LayoutParams(MATCH, WRAP, Gravity.TOP))
        root.addView(flashTv, FrameLayout.LayoutParams(MATCH, WRAP, Gravity.TOP).apply { topMargin = 200 })
        root.addView(overlay, FrameLayout.LayoutParams(MATCH, MATCH))
        return root
    }

    private fun buildPlayPanel(): LinearLayout {
        val p = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#F03a2b1e"))
            setPadding(14, 10, 14, 10)
        }
        orderTv = tv(16f)
        plateTv = tv(15f, Color.parseColor("#ffe6a8"))
        progressTv = tv(13f, Color.parseColor("#dddddd"))
        p.addView(orderTv)
        p.addView(plateTv)

        val rows = listOf(listOf("ful", "aish", "egg"), listOf("tahina", "shatta", "lemon"))
        for (row in rows) {
            val r = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }
            for (id in row) {
                val b = btn(ING.getValue(id).name, BROWN) { game.toggle(id) }
                ingBtns[id] = b
                r.addView(b, LinearLayout.LayoutParams(0, WRAP, 1f).apply { setMargins(6, 6, 6, 6) })
            }
            p.addView(r)
        }

        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        serveBtn = btn("قدّم الطلب", GOLD) { game.serve() }
        val clearBtn = btn("امسح", BROWN) { game.clearPlate() }
        actions.addView(serveBtn, LinearLayout.LayoutParams(0, WRAP, 2f).apply { setMargins(6, 8, 6, 4) })
        actions.addView(clearBtn, LinearLayout.LayoutParams(0, WRAP, 1f).apply { setMargins(6, 8, 6, 4) })
        p.addView(actions)
        p.addView(progressTv)
        return p
    }

    private fun refresh() {
        synchronized(game) {
            if (game.mode != shown) {
                shown = game.mode
                when (game.mode) {
                    Mode.STORY -> buildStory()
                    Mode.SHOP -> buildShop()
                    Mode.OVER, Mode.WIN -> buildEnd()
                    Mode.PLAY -> {}
                }
            }
            overlay.visibility = if (game.mode == Mode.PLAY) View.GONE else View.VISIBLE

            hud.text = "💰 ${game.money} ج   |   يوم ${min(game.day + 1, DAY_GOALS.size)}   |   ⭐ ${game.rep}"

            val c = game.cust
            orderTv.text = if (c == null) "الزباين جاي..."
            else "عايز: " + c.want.joinToString(" + ") { ING.getValue(it).name }
            plateTv.text = "الطبق: " + game.plate.joinToString(" + ") { ING.getValue(it).name }.ifEmpty { "فاضي" }
            progressTv.text = "الزباين: ${game.served}/${game.totalCust}   |   الكسب: ${game.dayEarn}/${game.goal} ج"

            for ((id, b) in ingBtns) {
                b.visibility = if (id in game.unlocked) View.VISIBLE else View.GONE
                b.setBackgroundColor(if (id in game.plate) GREEN else BROWN)
            }
            serveBtn.isEnabled = c?.state == CState.WAIT

            flashTv.text = game.flash
            flashTv.setTextColor(game.flashColor)
            flashTv.alpha = min(1f, game.flashT)
        }
    }

    private fun buildStory() {
        val d = min(game.day, DAY_STORY.size - 1)
        overlayBox.removeAllViews()
        overlayBox.addView(tv(26f, GOLD_TEXT).apply { text = "اليوم ${d + 1}" })
        overlayBox.addView(tv(17f).apply {
            text = DAY_STORY[d]
            setLineSpacing(0f, 1.3f)
        })
        overlayBox.addView(tv(16f, Color.parseColor("#ffe6a8")).apply { text = "الهدف: ${DAY_GOALS[d]} ج" })
        overlayBox.addView(btn("يلا نبدأ") { game.startDay() }, fullW())
    }

    private fun buildShop() {
        overlayBox.removeAllViews()
        overlayBox.addView(tv(26f, GOLD_TEXT).apply { text = "🛒 المتجر" })
        overlayBox.addView(tv(15f).apply {
            text = "رصيدك: ${game.money} ج   |   كسب اليوم اللي فات: ${game.dayEarn} ج"
        })
        for (ing in INGS) {
            if (ing.id in game.unlocked || ing.cost == 0) continue
            val b = btn("فتح ${ing.name} (${ing.cost} ج)", BROWN) {
                if (game.buyIng(ing.id)) buildShop()
            }
            b.isEnabled = game.money >= ing.cost
            overlayBox.addView(b, fullW())
        }
        val pc = game.patienceCost()
        val pb = btn("صبر الزباين +4 ث ($pc ج)", BROWN) { if (game.buyPatience()) buildShop() }
        pb.isEnabled = game.money >= pc
        overlayBox.addView(pb, fullW())

        val tc = game.tipCost()
        val tb = btn("بقشيش +50% ($tc ج)", BROWN) { if (game.buyTip()) buildShop() }
        tb.isEnabled = game.money >= tc
        overlayBox.addView(tb, fullW())

        overlayBox.addView(btn("ابدأ اليوم ${min(game.day + 1, DAY_GOALS.size)}", GOLD) { game.goStory() }, fullW())
    }

    private fun buildEnd() {
        val won = game.mode == Mode.WIN
        overlayBox.removeAllViews()
        overlayBox.addView(tv(26f, GOLD_TEXT).apply { text = if (won) "🏆 فتحت محل فول!" else "خسرت 😢" })
        overlayBox.addView(tv(17f).apply {
            text = if (won) "جمعت ${game.money} ج. عم حسن بقى أشهر فولاني في الحي!" else game.overMsg
            setLineSpacing(0f, 1.3f)
        })
        overlayBox.addView(btn("العب تاني") { game.reset() }, fullW())
    }
}
