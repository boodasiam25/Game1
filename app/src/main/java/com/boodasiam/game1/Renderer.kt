package com.boodasiam.game1

import android.graphics.Color
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

class Mesh(data: FloatArray) {
    val buf: FloatBuffer = ByteBuffer.allocateDirect(data.size * 4)
        .order(ByteOrder.nativeOrder()).asFloatBuffer()
        .apply { put(data); position(0) }
    val count = data.size / 6
}

class MeshBuilder {
    private val d = ArrayList<Float>()
    fun vtx(p: FloatArray, n: FloatArray) {
        for (v in p) d.add(v)
        for (v in n) d.add(v)
    }
    fun quad(a: FloatArray, b: FloatArray, c: FloatArray, e: FloatArray, n: FloatArray) {
        vtx(a, n); vtx(b, n); vtx(c, n)
        vtx(a, n); vtx(c, n); vtx(e, n)
    }
    fun build() = Mesh(d.toFloatArray())
}

private fun norm(x: Float, y: Float, z: Float): FloatArray {
    val l = sqrt(x * x + y * y + z * z)
    return floatArrayOf(x / l, y / l, z / l)
}

object Shapes {
    fun cube(): Mesh {
        val b = MeshBuilder()
        val h = 0.5f
        fun p(x: Float, y: Float, z: Float) = floatArrayOf(x, y, z)
        b.quad(p(h, -h, -h), p(h, h, -h), p(h, h, h), p(h, -h, h), p(1f, 0f, 0f))
        b.quad(p(-h, -h, h), p(-h, h, h), p(-h, h, -h), p(-h, -h, -h), p(-1f, 0f, 0f))
        b.quad(p(-h, h, -h), p(-h, h, h), p(h, h, h), p(h, h, -h), p(0f, 1f, 0f))
        b.quad(p(-h, -h, h), p(-h, -h, -h), p(h, -h, -h), p(h, -h, h), p(0f, -1f, 0f))
        b.quad(p(-h, -h, h), p(h, -h, h), p(h, h, h), p(-h, h, h), p(0f, 0f, 1f))
        b.quad(p(h, -h, -h), p(-h, -h, -h), p(-h, h, -h), p(h, h, -h), p(0f, 0f, -1f))
        return b.build()
    }

    fun cylinder(seg: Int, topR: Float, botR: Float): Mesh {
        val b = MeshBuilder()
        val h = 0.5f
        val slope = botR - topR
        val down = floatArrayOf(0f, -1f, 0f)
        val up = floatArrayOf(0f, 1f, 0f)
        for (i in 0 until seg) {
            val a0 = (2 * PI * i / seg).toFloat()
            val a1 = (2 * PI * (i + 1) / seg).toFloat()
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val n = norm((c0 + c1) / 2, slope, (s0 + s1) / 2)
            val bl = floatArrayOf(botR * c0, -h, botR * s0)
            val br = floatArrayOf(botR * c1, -h, botR * s1)
            val tl = floatArrayOf(topR * c0, h, topR * s0)
            val tr = floatArrayOf(topR * c1, h, topR * s1)
            b.quad(bl, br, tr, tl, n)
            if (botR > 0f) {
                b.vtx(floatArrayOf(0f, -h, 0f), down)
                b.vtx(br, down)
                b.vtx(bl, down)
            }
            if (topR > 0f) {
                b.vtx(floatArrayOf(0f, h, 0f), up)
                b.vtx(tl, up)
                b.vtx(tr, up)
            }
        }
        return b.build()
    }

    fun sphere(stacks: Int, slices: Int): Mesh {
        val b = MeshBuilder()
        fun dir(i: Int, j: Int): FloatArray {
            val th = (PI * i / stacks).toFloat()
            val ph = (2 * PI * j / slices).toFloat()
            return floatArrayOf(sin(th) * cos(ph), cos(th), sin(th) * sin(ph))
        }
        fun pos(d: FloatArray) = floatArrayOf(d[0] * 0.5f, d[1] * 0.5f, d[2] * 0.5f)
        for (i in 0 until stacks) for (j in 0 until slices) {
            val a = dir(i, j)
            val bq = dir(i + 1, j)
            val c = dir(i + 1, j + 1)
            val d = dir(i, j + 1)
            for (v in listOf(a, bq, c, a, c, d)) b.vtx(pos(v), v)
        }
        return b.build()
    }
}

private val C_SAND = Color.parseColor("#d8bd8a")
private val C_ASPHALT = Color.parseColor("#5a5a5a")
private val C_BUILD1 = Color.parseColor("#e8d3a8")
private val C_BUILD2 = Color.parseColor("#f0c9a0")
private val C_BUILD3 = Color.parseColor("#d9e2c4")
private val C_BUILD4 = Color.parseColor("#e6b8a2")
private val C_WINDOW = Color.parseColor("#3b3b4a")
private val C_SANDSTONE = Color.parseColor("#d9a964")
private val C_SANDSTONE2 = Color.parseColor("#c9914f")
private val C_TRUNK = Color.parseColor("#8b5a2b")
private val C_LEAF = Color.parseColor("#3f8f3a")
private val C_LEAF2 = Color.parseColor("#5aa64d")
private val C_MINARET = Color.parseColor("#f5efe0")
private val C_DOME = Color.parseColor("#2e8b57")
private val C_GOLD = Color.parseColor("#e0b84a")
private val C_WOOD_DARK = Color.parseColor("#5b3a1e")
private val C_WOOD = Color.parseColor("#8a5a2b")
private val C_WOOD_LIGHT = Color.parseColor("#b07a45")
private val C_RED = Color.parseColor("#c0392b")
private val C_RED_DARK = Color.parseColor("#8e1e14")
private val C_WHITE = Color.parseColor("#ffffff")
private val C_METAL = Color.parseColor("#555a60")
private val C_FAVA = Color.parseColor("#6b3f1d")
private val C_STEAM = Color.parseColor("#f2f2f2")
private val C_YELLOW = Color.parseColor("#f1c40f")
private val C_CANOPY_W = Color.parseColor("#fafafa")
private val C_PANTS = Color.parseColor("#2f3e56")
private val C_DARK = Color.parseColor("#333333")
private val C_ORANGE = Color.parseColor("#f0a030")
private val C_RED_BAR = Color.parseColor("#e53935")
private val C_GREEN_BAR = Color.parseColor("#4caf50")

private const val VS = """
attribute vec3 aPos;
attribute vec3 aNor;
uniform mat4 uMVP;
uniform mat4 uModel;
varying vec3 vN;
void main() {
    gl_Position = uMVP * vec4(aPos, 1.0);
    vN = mat3(uModel) * aNor;
}
"""

private const val FS = """
precision mediump float;
uniform vec3 uColor;
varying vec3 vN;
void main() {
    vec3 n = normalize(vN);
    float d = max(dot(n, normalize(vec3(0.5, 1.0, 0.7))), 0.0);
    float l = 0.45 + 0.55 * d;
    gl_FragColor = vec4(uColor * l, 1.0);
}
"""

class SceneRenderer(private val game: Game) : GLSurfaceView.Renderer {
    private var prog = 0
    private var uMVP = 0
    private var uModel = 0
    private var uColor = 0
    private var aPos = 0
    private var aNor = 0

    private lateinit var cube: Mesh
    private lateinit var cyl: Mesh
    private lateinit var pyr: Mesh
    private lateinit var sph: Mesh

    private val proj = FloatArray(16)
    private val view = FloatArray(16)
    private val vp = FloatArray(16)
    private val model = FloatArray(16)
    private val mvp = FloatArray(16)

    private var lastNs = 0L
    private var time = 0f

    override fun onSurfaceCreated(gl: GL10?, cfg: EGLConfig?) {
        GLES20.glClearColor(0.99f, 0.8f, 0.6f, 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)

        val vs = compile(GLES20.GL_VERTEX_SHADER, VS)
        val fs = compile(GLES20.GL_FRAGMENT_SHADER, FS)
        prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vs)
        GLES20.glAttachShader(prog, fs)
        GLES20.glLinkProgram(prog)

        uMVP = GLES20.glGetUniformLocation(prog, "uMVP")
        uModel = GLES20.glGetUniformLocation(prog, "uModel")
        uColor = GLES20.glGetUniformLocation(prog, "uColor")
        aPos = GLES20.glGetAttribLocation(prog, "aPos")
        aNor = GLES20.glGetAttribLocation(prog, "aNor")

        cube = Shapes.cube()
        cyl = Shapes.cylinder(18, 0.5f, 0.5f)
        pyr = Shapes.cylinder(4, 0f, 0.5f)
        sph = Shapes.sphere(10, 14)
    }

    private fun compile(type: Int, src: String): Int {
        val s = GLES20.glCreateShader(type)
        GLES20.glShaderSource(s, src)
        GLES20.glCompileShader(s)
        return s
    }

    override fun onSurfaceChanged(gl: GL10?, w: Int, h: Int) {
        GLES20.glViewport(0, 0, w, h)
        Matrix.perspectiveM(proj, 0, 55f, w.toFloat() / h, 0.1f, 100f)
        Matrix.setLookAtM(view, 0, 0f, 3.6f, 7.5f, 0f, 1.1f, 0.4f, 0f, 1f, 0f)
        Matrix.multiplyMM(vp, 0, proj, 0, view, 0)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = if (lastNs == 0L) 0f else min(0.05f, (now - lastNs) / 1e9f)
        lastNs = now
        time += dt

        game.update(dt)

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        GLES20.glUseProgram(prog)
        synchronized(game) {
            drawWorld()
            drawCart()
            game.cust?.let { drawCustomer(it) }
        }
    }

    private fun obj(
        m: Mesh, col: Int,
        tx: Float, ty: Float, tz: Float,
        sx: Float, sy: Float, sz: Float,
        ry: Float = 0f, rz: Float = 0f, rx: Float = 0f
    ) {
        Matrix.setIdentityM(model, 0)
        Matrix.translateM(model, 0, tx, ty, tz)
        if (ry != 0f) Matrix.rotateM(model, 0, ry, 0f, 1f, 0f)
        if (rz != 0f) Matrix.rotateM(model, 0, rz, 0f, 0f, 1f)
        if (rx != 0f) Matrix.rotateM(model, 0, rx, 1f, 0f, 0f)
        Matrix.scaleM(model, 0, sx, sy, sz)
        Matrix.multiplyMM(mvp, 0, vp, 0, model, 0)

        GLES20.glUniformMatrix4fv(uMVP, 1, false, mvp, 0)
        GLES20.glUniformMatrix4fv(uModel, 1, false, model, 0)
        GLES20.glUniform3f(uColor, Color.red(col) / 255f, Color.green(col) / 255f, Color.blue(col) / 255f)

        GLES20.glEnableVertexAttribArray(aPos)
        GLES20.glEnableVertexAttribArray(aNor)
        m.buf.position(0)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, 24, m.buf)
        m.buf.position(3)
        GLES20.glVertexAttribPointer(aNor, 3, GLES20.GL_FLOAT, false, 24, m.buf)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, m.count)
    }

    private fun box(c: Int, x: Float, y: Float, z: Float, w: Float, h: Float, d: Float) =
        obj(cube, c, x, y, z, w, h, d)

    private fun cyl(c: Int, x: Float, y: Float, z: Float, r: Float, h: Float, rz: Float = 0f) =
        obj(cyl, c, x, y, z, 2 * r, h, 2 * r, 0f, rz)

    private fun sph(c: Int, x: Float, y: Float, z: Float, r: Float,
                    sx: Float = 1f, sy: Float = 1f, sz: Float = 1f) =
        obj(sph, c, x, y, z, 2 * r * sx, 2 * r * sy, 2 * r * sz)

    private fun pyramid(c: Int, x: Float, z: Float, size: Float) =
        obj(pyr, c, x, size / 2, z, size, size, size, 45f)

    private fun palm(x: Float, z: Float) {
        cyl(C_TRUNK, x, 1.5f, z, 0.12f, 3f)
        sph(C_LEAF, x, 3.2f, z, 0.45f, 2.6f, 0.35f, 2.6f)
        sph(C_LEAF2, x + 0.2f, 3.05f, z + 0.1f, 0.4f, 2.2f, 0.3f, 2.2f)
    }

    private fun drawWorld() {
        box(C_SAND, 0f, -0.05f, 0f, 60f, 0.1f, 60f)
        box(C_ASPHALT, 0f, 0.01f, 2.6f, 60f, 0.02f, 2.4f)

        val facades = intArrayOf(C_BUILD1, C_BUILD2, C_BUILD3, C_BUILD4)
        for (i in -6..6) {
            val h = 4.5f + ((i * 7 + 13) % 5) * 1.3f
            val x = i * 3.4f
            box(facades[(i + 6) % facades.size], x, h / 2, -9f, 3f, h, 3f)
            var row = 0
            while (row * 1.8f + 1.4f < h - 0.5f) {
                box(C_WINDOW, x - 0.7f, 1.2f + row * 1.8f, -7.45f, 0.5f, 0.7f, 0.05f)
                box(C_WINDOW, x + 0.7f, 1.2f + row * 1.8f, -7.45f, 0.5f, 0.7f, 0.05f)
                row++
            }
        }

        pyramid(C_SANDSTONE, -12f, -24f, 8f)
        pyramid(C_SANDSTONE2, -3f, -28f, 6f)

        cyl(C_MINARET, 8f, 3.5f, -12f, 0.6f, 7f)
        cyl(C_MINARET, 8f, 6.2f, -12f, 0.75f, 0.4f)
        sph(C_DOME, 8f, 7.1f, -12f, 0.55f, 1f, 0.8f, 1f)
        cyl(C_GOLD, 8f, 7.9f, -12f, 0.05f, 0.8f)

        palm(-5.5f, -2.5f)
        palm(6.5f, -4.5f)
        palm(-8f, -1.5f)
    }

    private fun drawCart() {
        val cz = -0.6f

        cyl(C_WOOD_DARK, -1.15f, 0.32f, cz, 0.32f, 0.12f, 90f)
        cyl(C_WOOD_DARK, 1.15f, 0.32f, cz, 0.32f, 0.12f, 90f)

        box(C_WOOD, 0f, 0.55f, cz, 2.4f, 0.15f, 1.7f)
        box(C_RED, 0f, 1.1f, cz, 2.2f, 0.95f, 1.5f)
        for (i in 0 until 6) {
            box(if (i % 2 == 0) C_WHITE else C_RED_DARK,
                -1.1f + (i + 0.5f) * (2.2f / 6f), 1.1f, cz + 0.765f,
                2.2f / 6f, 0.95f, 0.02f)
        }

        box(C_WOOD_LIGHT, 0f, 1.6f, cz + 0.05f, 2.3f, 0.08f, 1.9f)

        cyl(C_METAL, 0f, 1.88f, cz - 0.1f, 0.5f, 0.45f)
        cyl(C_FAVA, 0f, 2.05f, cz - 0.1f, 0.44f, 0.06f)

        for (sx in listOf(-1f, 1f)) for (sz in listOf(-0.7f, 0.7f)) {
            cyl(C_METAL, sx * 1.0f, 2.1f, cz + sz, 0.05f, 1.1f)
        }
        for (i in 0 until 6) {
            box(if (i % 2 == 0) C_CANOPY_W else C_RED,
                -1.3f + (i + 0.5f) * (2.6f / 6f), 2.72f, cz,
                2.6f / 6f, 0.08f, 1.9f)
        }
        box(C_WHITE, 0f, 2.6f, cz + 0.9f, 2.6f, 0.2f, 0.03f)
        box(C_YELLOW, 0f, 2.95f, cz + 0.9f, 1.6f, 0.3f, 0.05f)

        for (k in 0 until 3) {
            val p = ((time * 0.5f) + k / 3f) % 1f
            sph(C_STEAM, (k - 1) * 0.12f, 2.2f + p * 1.1f, cz - 0.1f, 0.1f + p * 0.12f)
        }
    }

    private fun drawCustomer(c: Customer) {
        val x = c.x
        val z = 1.3f
        val swing = if (c.state == CState.WAIT) 0f else sin(c.walk) * 28f

        obj(cube, C_PANTS, x - 0.14f, 0.38f, z, 0.22f, 0.76f, 0.22f, rx = swing)
        obj(cube, C_PANTS, x + 0.14f, 0.38f, z, 0.22f, 0.76f, 0.22f, rx = -swing)
        box(c.shirt, x, 1.1f, z, 0.62f, 0.7f, 0.36f)
        box(c.skin, x - 0.44f, 1.1f, z, 0.18f, 0.7f, 0.18f)
        box(c.skin, x + 0.44f, 1.1f, z, 0.18f, 0.7f, 0.18f)
        sph(c.skin, x, 1.62f, z, 0.25f)
        sph(c.scarf ?: c.hair, x, 1.72f, z, 0.265f, 1f, 0.55f, 1f)

        if (c.state == CState.WAIT) {
            val r = (c.t / c.maxT).coerceIn(0f, 1f)
            val col = when {
                r > 0.5f -> C_GREEN_BAR
                r > 0.25f -> C_ORANGE
                else -> C_RED_BAR
            }
            box(C_DARK, x, 2.25f, z, 0.9f, 0.1f, 0.03f)
            box(col, x - 0.45f * (1f - r), 2.25f, z + 0.03f, 0.9f * r, 0.1f, 0.03f)
        }
    }
}
