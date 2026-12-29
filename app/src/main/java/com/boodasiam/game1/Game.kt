package com.boodasiam.game1

import android.graphics.Color
import kotlin.math.roundToInt
import kotlin.random.Random

enum class Mode { STORY, PLAY, SHOP, OVER, WIN }
enum class CState { WALK_IN, WAIT, LEAVE }

data class Ing(val id: String, val name: String, val price: Int, val cost: Int)

val INGS = listOf(
    Ing("ful", "فول", 5, 0),
    Ing("aish", "عيش", 2, 0),
    Ing("egg", "بيض", 4, 40),
    Ing("tahina", "طحينة", 4, 90),
    Ing("shatta", "شطة", 3, 130),
    Ing("lemon", "ليمون", 2, 160)
)
val ING: Map<String, Ing> = INGS.associateBy { it.id }

val DAY_GOALS = listOf(50, 110, 190)
val DAY_STORY = listOf(
    "أهلاً يا عم حسن! ده أول يوم ليك على عربية الفول في شارع المعز. بيع للزباين واجمع فلوس تكفي تطور العربية.",
    "الزباين بدأوا يعرفوك! افتح مكونات جديدة من المتجر عشان تقدر تطلب منك أطباق أكتر.",
    "الشارع كله بيتكلم عن فول عم حسن... ده آخر يوم. ثبّت نفسك وافتح محلك!"
)

fun dayCustomers(day: Int) = 6 + 2 * day

const val WALK = 3.2f

val SKINS = listOf("#f1c27d", "#c68642", "#8d5524", "#e0ac69", "#ffdbac").map { Color.parseColor(it) }
val SHIRTS = listOf("#4a90d9", "#d94a4a", "#4ad98a", "#d9a24a", "#9a4ad9", "#ffffff").map { Color.parseColor(it) }
val HAIRS = listOf("#222222", "#5a3825", "#999999", "#c9a227").map { Color.parseColor(it) }
val SCARFS = listOf("#c0392b", "#2c3e50", "#f1c40f", "#27ae60").map { Color.parseColor(it) }

class Customer(
    val want: List<String>,
    val skin: Int,
    val shirt: Int,
    val hair: Int,
    val scarf: Int?,
    val maxT: Float
) {
    var x = 11f
    var t = maxT
    var state = CState.WALK_IN
    var walk = 0f
}

class Game {
    var mode = Mode.STORY; private set
    var day = 0; private set
    var money = 0; private set
    var dayEarn = 0; private set
    var rep = 10; private set
    var served = 0; private set
    var patience = 0; private set
    var tips = 0; private set
    var cust: Customer? = null; private set
    var flash = ""; private set
    var flashColor = Color.WHITE; private set
    var flashT = 0f; private set
    var overMsg = ""; private set

    val unlocked = linkedSetOf("ful", "aish")
    val plate = linkedSetOf<String>()

    private var spawnT = 1f

    val goal: Int get() = DAY_GOALS[minOf(day, DAY_GOALS.size - 1)]
    val totalCust: Int get() = dayCustomers(day)
    fun patienceCost() = 100 + patience * 80
    fun tipCost() = 120 + tips * 100

    @Synchronized fun startDay() {
        mode = Mode.PLAY
        served = 0
        dayEarn = 0
        cust = null
        plate.clear()
        spawnT = 1f
    }

    @Synchronized fun goStory() { mode = Mode.STORY }

    @Synchronized fun toggle(id: String) {
        if (mode != Mode.PLAY || cust?.state != CState.WAIT) return
        if (!plate.remove(id)) plate.add(id)
    }

    @Synchronized fun clearPlate() { plate.clear() }

    @Synchronized fun serve() {
        val c = cust ?: return
        if (mode != Mode.PLAY || c.state != CState.WAIT) return
        if (plate.toSet() == c.want.toSet()) {
            val base = c.want.sumOf { ING.getValue(it).price }
            val fast = c.t / c.maxT > 0.5f
            val earned = ((base + if (fast) 3 else 0) * (1f + 0.5f * tips)).roundToInt()
            money += earned
            dayEarn += earned
            rep = minOf(20, rep + 1)
            showFlash("+$earned ج", Color.parseColor("#7CFC7C"))
        } else {
            rep -= 2
            showFlash("طلب غلط!", Color.parseColor("#FF6666"))
        }
        served++
        c.state = CState.LEAVE
        plate.clear()
        checkRep()
    }

    @Synchronized fun buyIng(id: String): Boolean {
        val ing = ING.getValue(id)
        if (mode != Mode.SHOP || id in unlocked || money < ing.cost) return false
        money -= ing.cost
        unlocked.add(id)
        return true
    }

    @Synchronized fun buyPatience(): Boolean {
        val c = patienceCost()
        if (mode != Mode.SHOP || money < c) return false
        money -= c
        patience++
        return true
    }

    @Synchronized fun buyTip(): Boolean {
        val c = tipCost()
        if (mode != Mode.SHOP || money < c) return false
        money -= c
        tips++
        return true
    }

    @Synchronized fun reset() {
        mode = Mode.STORY
        day = 0; money = 0; dayEarn = 0; rep = 10; served = 0
        patience = 0; tips = 0; cust = null
        plate.clear()
        unlocked.clear(); unlocked.addAll(listOf("ful", "aish"))
        flashT = 0f; spawnT = 1f
    }

    @Synchronized fun update(dt: Float) {
        if (flashT > 0f) flashT -= dt
        if (mode != Mode.PLAY) return

        val c = cust
        if (c == null) {
            if (served >= dayCustomers(day)) { endDay(); return }
            spawnT -= dt
            if (spawnT <= 0f) {
                cust = newCustomer()
                plate.clear()
            }
            return
        }

        when (c.state) {
            CState.WALK_IN -> {
                c.x -= WALK * dt
                c.walk += dt * 8f
                if (c.x <= 0f) {
                    c.x = 0f
                    c.state = CState.WAIT
                    c.walk = 0f
                }
            }
            CState.WAIT -> {
                c.t -= dt
                if (c.t <= 0f) {
                    rep -= 1
                    served++
                    showFlash("الزبون مشي زعلان", Color.parseColor("#FF6666"))
                    c.state = CState.LEAVE
                    plate.clear()
                    checkRep()
                }
            }
            CState.LEAVE -> {
                c.x += WALK * dt
                c.walk += dt * 8f
                if (c.x > 11f) {
                    cust = null
                    spawnT = 1.2f
                }
            }
        }
    }

    private fun newCustomer(): Customer {
        val extras = unlocked.filter { it != "ful" }.shuffled().take(Random.nextInt(0, 3))
        val want = listOf("ful") + extras
        val maxT = 14f + patience * 4f
        return Customer(
            want = want,
            skin = SKINS.random(),
            shirt = SHIRTS.random(),
            hair = HAIRS.random(),
            scarf = if (Random.nextInt(4) == 0) SCARFS.random() else null,
            maxT = maxT
        )
    }

    private fun endDay() {
        val g = DAY_GOALS[day]
        if (dayEarn < g) {
            gameOver("كسبت $dayEarn ج والهدف كان $g ج. الزباين زهقوا وسابوك.")
            return
        }
        day++
        mode = if (day >= DAY_GOALS.size) Mode.WIN else Mode.SHOP
        if (mode == Mode.WIN) overMsg = "جمعت $money ج"
    }

    private fun checkRep() {
        if (rep <= 0 && mode == Mode.PLAY) gameOver("السمعة وصلت صفر، الزباين مبقوش عايزين يرجعوا.")
    }

    private fun gameOver(msg: String) {
        overMsg = msg
        cust = null
        plate.clear()
        mode = Mode.OVER
    }

    private fun showFlash(msg: String, color: Int) {
        flash = msg
        flashColor = color
        flashT = 1.6f
    }
}
