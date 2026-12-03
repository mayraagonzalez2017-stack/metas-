package com.mayra.metas

import android.content.Context
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView

val MATCH: Int = LinearLayout.LayoutParams.MATCH_PARENT
val WRAP: Int = LinearLayout.LayoutParams.WRAP_CONTENT

fun col(hex: String): Int = Color.parseColor(hex)

class Paleta(
    val nombre: String,
    val bg: Int, val line: Int, val ink: Int, val mute: Int,
    val dark: Int, val darkMute: Int, val acc: Int, val soft: Int, val trk: Int,
    val card: Int, val onAcc: Int, val chipBg: Int, val chipInk: Int, val oscuro: Boolean
)

object Tema {
    val nombres = listOf("Rosa viejo", "Verde bosque", "Azul noche", "Terracota", "Ciruela")
    val propios = listOf("#C2185B" to "Fucsia", "#D9822B" to "Naranja", "#1F7A7A" to "Turquesa", "#3D5AFE" to "Azul eléctrico", "#6D4C41" to "Marrón", "#424242" to "Gris")

    var p: Paleta = base("Rosa viejo")

    fun base(n: String): Paleta = when (n) {
        "Verde bosque" -> Paleta(n, col("#F5F4F0"), col("#E4E2DC"), col("#1C1C1A"), col("#5F5E58"), col("#1C1C1A"), col("#BDBBB3"), col("#2F5D4A"), col("#9FCBB2"), col("#3A3A37"), Color.WHITE, Color.WHITE, col("#F7E4DF"), col("#8F2F1C"), false)
        "Azul noche" -> Paleta(n, col("#F3F5F8"), col("#DFE4EC"), col("#141B2D"), col("#596379"), col("#14213D"), col("#B4BED3"), col("#2B4C8C"), col("#A9C1F0"), col("#2A3756"), Color.WHITE, Color.WHITE, col("#FCE8D9"), col("#8A3E10"), false)
        "Terracota" -> Paleta(n, col("#F7F2EC"), col("#E8DED3"), col("#2B211C"), col("#6B5D54"), col("#2B211C"), col("#CDBFB4"), col("#A4482F"), col("#F0B89F"), col("#45372F"), Color.WHITE, Color.WHITE, col("#E6EEE4"), col("#2F5D3A"), false)
        "Ciruela" -> Paleta(n, col("#F6F4F8"), col("#E3DEEA"), col("#221B2E"), col("#625A70"), col("#221B2E"), col("#C3BACF"), col("#5B3F8C"), col("#C7B4EE"), col("#3A3048"), Color.WHITE, Color.WHITE, col("#FBE6EA"), col("#8C2A44"), false)
        else -> Paleta("Rosa viejo", col("#F8F2F2"), col("#ECDFE0"), col("#2A1D20"), col("#6E5A5E"), col("#2A1D20"), col("#D2BFC2"), col("#9C4A5B"), col("#EDB3BF"), col("#45333A"), Color.WHITE, Color.WHITE, col("#E8EEE6"), col("#35583C"), false)
    }

    private fun mezclar(a: Int, b: Int, t: Float): Int {
        val r = (Color.red(a) * (1 - t) + Color.red(b) * t).toInt()
        val g = (Color.green(a) * (1 - t) + Color.green(b) * t).toInt()
        val bl = (Color.blue(a) * (1 - t) + Color.blue(b) * t).toInt()
        return Color.rgb(r, g, bl)
    }

    fun calcular(c: Context, tema: String = Ajustes.tema(c), modo: String = Ajustes.modo(c), propio: Int = Ajustes.propio(c)): Paleta {
        var b = base(tema)
        if (propio != 0) {
            b = Paleta(b.nombre, b.bg, b.line, b.ink, b.mute, b.dark, b.darkMute, propio, mezclar(propio, Color.WHITE, 0.55f), b.trk, b.card, b.onAcc, b.chipBg, b.chipInk, false)
        }
        val noche = when (modo) {
            "Oscuro" -> true
            "Automático" -> (c.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
            else -> false
        }
        if (!noche) return b
        return Paleta(
            b.nombre, col("#17121A"), col("#33282E"), col("#F3E9EB"), col("#B9A8AD"),
            col("#2A2027"), col("#B9A8AD"), b.soft, b.soft, col("#45333A"),
            col("#221A1F"), b.dark, col("#2C3A2E"), col("#CFE6D0"), true
        )
    }

    fun aplicar(c: Context) { p = calcular(c) }
}

object Fuente {
    private val cache = HashMap<Int, Typeface>()
    fun de(c: Context, peso: Int): Typeface {
        cache[peso]?.let { return it }
        var t: Typeface? = null
        if (Build.VERSION.SDK_INT >= 26) {
            try {
                if (c.assets.list("fonts")?.contains("Manrope.ttf") == true) {
                    t = Typeface.Builder(c.assets, "fonts/Manrope.ttf").setFontVariationSettings("'wght' $peso").build()
                }
            } catch (e: Exception) { t = null }
        }
        if (t == null) t = if (peso >= 650) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        cache[peso] = t!!
        return t!!
    }
}

fun Context.dp(v: Int): Int = (v * resources.displayMetrics.density + 0.5f).toInt()
fun Context.dpf(v: Float): Float = v * resources.displayMetrics.density

fun Context.fondo(color: Int, radio: Int = 14, borde: Int? = null, ancho: Int = 1, punteado: Boolean = false): GradientDrawable {
    val g = GradientDrawable()
    g.setColor(color)
    g.cornerRadius = dpf(radio.toFloat())
    if (borde != null) {
        if (punteado) g.setStroke(dp(ancho), borde, dpf(6f), dpf(4f)) else g.setStroke(dp(ancho), borde)
    }
    return g
}

fun Context.texto(t: CharSequence, sp: Float = 15f, color: Int = Tema.p.ink, peso: Int = 500): TextView {
    val tv = TextView(this)
    tv.text = t
    tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
    tv.setTextColor(color)
    tv.typeface = Fuente.de(this, peso)
    tv.includeFontPadding = true
    return tv
}

fun Context.vertical(): LinearLayout {
    val l = LinearLayout(this); l.orientation = LinearLayout.VERTICAL; return l
}

fun Context.horizontal(): LinearLayout {
    val l = LinearLayout(this); l.orientation = LinearLayout.HORIZONTAL; l.gravity = Gravity.CENTER_VERTICAL; return l
}

fun LinearLayout.sumar(v: View, arriba: Int = 0, w: Int = MATCH, h: Int = WRAP, peso: Float = 0f, izq: Int = 0): View {
    val lp = LinearLayout.LayoutParams(w, h, peso)
    lp.topMargin = context.dp(arriba)
    lp.leftMargin = context.dp(izq)
    addView(v, lp)
    return v
}

fun View.relleno(h: Int, v: Int = h) {
    setPadding(context.dp(h), context.dp(v), context.dp(h), context.dp(v))
}

/** Tarjeta blanca con borde */
fun Context.tarjeta(padding: Int = 16): LinearLayout {
    val l = vertical()
    l.background = fondo(Tema.p.card, 16, Tema.p.line)
    l.relleno(padding)
    return l
}

/** Botón principal lleno */
fun Context.botonLleno(t: String, accion: () -> Unit): TextView {
    val b = texto(t, 16f, Tema.p.onAcc, 700)
    b.gravity = Gravity.CENTER
    b.background = fondo(Tema.p.acc, 14)
    b.relleno(16, 15)
    b.minHeight = dp(52)
    b.setOnClickListener { accion() }
    return b
}

/** Botón con borde */
fun Context.botonBorde(t: String, accion: () -> Unit): TextView {
    val b = texto(t, 14f, Tema.p.ink, 700)
    b.gravity = Gravity.CENTER
    b.background = fondo(Tema.p.card, 12, Tema.p.ink)
    b.relleno(14, 12)
    b.minHeight = dp(46)
    b.setOnClickListener { accion() }
    return b
}

/** Link de texto en color de acento */
fun Context.link(t: String, accion: () -> Unit): TextView {
    val b = texto(t, 14f, Tema.p.acc, 700)
    b.relleno(0, 12)
    b.minHeight = dp(44)
    b.gravity = Gravity.CENTER_VERTICAL
    b.setOnClickListener { accion() }
    return b
}

/** Botón punteado tipo "agregar" */
fun Context.botonPunteado(t: String, accion: () -> Unit): TextView {
    val b = texto(t, 14f, Tema.p.acc, 700)
    b.background = fondo(Color.TRANSPARENT, 14, Tema.p.line, 2, true)
    b.relleno(14, 13)
    b.minHeight = dp(46)
    b.gravity = Gravity.CENTER_VERTICAL
    b.setOnClickListener { accion() }
    return b
}

fun Context.chip(t: String, activo: Boolean, accion: () -> Unit): TextView {
    val p = Tema.p
    val b = texto(t, 14f, if (activo) p.onAcc else p.ink, if (activo) 700 else 600)
    b.background = if (activo) fondo(p.acc, 10) else fondo(p.card, 10, p.line)
    b.relleno(12, 10)
    b.minHeight = dp(44)
    b.gravity = Gravity.CENTER
    b.setOnClickListener { accion() }
    return b
}

fun Context.etiqueta(t: String, fondoColor: Int, tinta: Int): TextView {
    val e = texto(t, 12f, tinta, 700)
    e.background = fondo(fondoColor, 6)
    e.relleno(8, 3)
    return e
}

fun Context.campo(hint: String, valor: String = "", numerico: Boolean = false, lineas: Int = 1): EditText {
    val p = Tema.p
    val e = EditText(this)
    e.hint = hint
    e.setText(valor)
    e.setTextColor(p.ink)
    e.setHintTextColor(p.mute)
    e.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
    e.typeface = Fuente.de(this, 500)
    e.background = fondo(p.card, 12, p.line)
    e.relleno(12, 12)
    e.minHeight = dp(48)
    if (numerico) e.inputType = InputType.TYPE_CLASS_NUMBER
    else if (lineas > 1) {
        e.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        e.minLines = lineas
        e.gravity = Gravity.TOP or Gravity.START
    } else e.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
    return e
}

/** Barra de progreso simple */
fun Context.barra(fraccion: Float, color: Int = Tema.p.acc, fondoColor: Int = Tema.p.line, alto: Int = 6): View {
    val cont = LinearLayout(this)
    cont.background = fondo(fondoColor, 99)
    val f = View(this)
    f.background = fondo(color, 99)
    val fr = fraccion.coerceIn(0f, 1f)
    cont.addView(f, LinearLayout.LayoutParams(0, dp(alto), if (fr <= 0f) 0.0001f else fr))
    cont.addView(View(this), LinearLayout.LayoutParams(0, dp(alto), if (fr >= 1f) 0.0001f else 1f - fr))
    cont.layoutParams = LinearLayout.LayoutParams(MATCH, dp(alto))
    return cont
}

fun Context.tintar(cb: android.widget.CompoundButton) {
    cb.buttonTintList = ColorStateList.valueOf(Tema.p.acc)
}

/** Fila de chips que se acomoda en varias líneas */
class FilaChips(c: Context) : android.view.ViewGroup(c) {
    private val sep = c.dp(8)
    override fun onMeasure(wSpec: Int, hSpec: Int) {
        val ancho = MeasureSpec.getSize(wSpec)
        var x = 0; var y = 0; var altoFila = 0
        for (i in 0 until childCount) {
            val v = getChildAt(i)
            measureChild(v, MeasureSpec.makeMeasureSpec(ancho, MeasureSpec.AT_MOST), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED))
            if (x > 0 && x + v.measuredWidth > ancho) { x = 0; y += altoFila + sep; altoFila = 0 }
            x += v.measuredWidth + sep
            altoFila = maxOf(altoFila, v.measuredHeight)
        }
        setMeasuredDimension(ancho, y + altoFila)
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val ancho = r - l
        var x = 0; var y = 0; var altoFila = 0
        for (i in 0 until childCount) {
            val v = getChildAt(i)
            if (x > 0 && x + v.measuredWidth > ancho) { x = 0; y += altoFila + sep; altoFila = 0 }
            v.layout(x, y, x + v.measuredWidth, y + v.measuredHeight)
            x += v.measuredWidth + sep
            altoFila = maxOf(altoFila, v.measuredHeight)
        }
    }
}
