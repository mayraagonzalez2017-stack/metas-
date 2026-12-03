package com.mayra.metas

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Toast
import org.json.JSONObject
import java.util.Calendar

abstract class Pantalla(val a: MainActivity) {
    open val tab: Int = -1          // -1: pantalla interna (sin barra de abajo)
    abstract fun construir(c: LinearLayout)
}

class MainActivity : Activity() {

    private lateinit var scroll: ScrollView
    private lateinit var contenido: LinearLayout
    private lateinit var nav: LinearLayout
    private lateinit var raiz: LinearLayout
    val pila = ArrayList<Pantalla>()
    private val resultados = HashMap<Int, (Intent?) -> Unit>()
    private var proximoReq = 100

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Datos.cargar(this)
        if (Ajustes.inicio(this).isEmpty()) Ajustes.poner(this, "inicio", Fechas.hoy())
        if (Ajustes.ultimoRepaso(this) < 0) Ajustes.poner(this, "ultimoRepaso", Datos.edadActual(this))
        temaSorpresa()
        Tema.aplicar(this)
        armar()
        pila.add(PInicio(this))
        render(true)
        manejarIntent(intent)
        Avisos.programar(this)
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
    }

    /** Si está activado, cambia de tema solo el primer día que abrís la app en un mes nuevo */
    private fun temaSorpresa() {
        if (!Ajustes.sorpresa(this)) return
        val mes = Calendar.getInstance().let { it.get(Calendar.YEAR) * 12 + it.get(Calendar.MONTH) }
        if (Ajustes.mesSorpresa(this) == mes) return
        val i = Tema.nombres.indexOf(Ajustes.tema(this))
        Ajustes.poner(this, "tema", Tema.nombres[(i + 1) % Tema.nombres.size])
        Ajustes.poner(this, "propio", 0)
        Ajustes.poner(this, "mesSorpresa", mes)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        manejarIntent(intent)
    }

    private fun manejarIntent(i: Intent?) {
        if (i == null) return
        if (i.action == Intent.ACTION_SEND) {
            val t = i.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
            val s = i.getStringExtra(Intent.EXTRA_SUBJECT)?.trim().orEmpty()
            val txt = if (s.isNotEmpty() && !t.contains(s)) "$s\n$t" else t
            if (txt.isNotEmpty()) {
                Datos.ideas.add(0, Idea(Datos.nuevoId(), txt, "Otras", Fechas.hoy()))
                guardar()
                Toast.makeText(this, "Guardado en Ideas", Toast.LENGTH_SHORT).show()
                irTab(3)
            }
            i.action = null
            return
        }
        val id = i.getLongExtra("meta", -1L)
        if (id > 0 && Datos.meta(id) != null) {
            i.removeExtra("meta")
            irTab(0)
            ir(PDetalle(this, id))
        }
    }

    // ---------- Armado de la ventana ----------
    private fun armar() {
        val p = Tema.p
        raiz = vertical()
        raiz.setBackgroundColor(p.bg)
        scroll = ScrollView(this)
        scroll.isFillViewport = true
        contenido = vertical()
        contenido.setPadding(dp(20), dp(24), dp(20), dp(32))
        scroll.addView(contenido, FrameLayout.LayoutParams(MATCH, WRAP))
        raiz.addView(scroll, LinearLayout.LayoutParams(MATCH, 0, 1f))
        nav = horizontal()
        nav.setBackgroundColor(p.card)
        nav.setPadding(dp(8), dp(8), dp(8), dp(10))
        val linea = View(this); linea.setBackgroundColor(p.line)
        raiz.addView(linea, LinearLayout.LayoutParams(MATCH, dp(1)))
        raiz.addView(nav, LinearLayout.LayoutParams(MATCH, WRAP))
        setContentView(raiz)
        window.statusBarColor = p.bg
        window.navigationBarColor = p.card
        var flags = 0
        if (!p.oscuro) {
            flags = flags or View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
            if (Build.VERSION.SDK_INT >= 26) flags = flags or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        }
        window.decorView.systemUiVisibility = flags
    }

    private fun pintarNav(activa: Int) {
        val p = Tema.p
        nav.removeAllViews()
        val items = listOf(
            Triple(0, R.drawable.ic_metas, "Metas"), Triple(1, R.drawable.ic_recuerdos, "Recuerdos"),
            Triple(2, R.drawable.ic_mas, ""), Triple(3, R.drawable.ic_ideas, "Ideas"), Triple(4, R.drawable.ic_ahorro, "Ahorro")
        )
        for ((i, icono, nombre) in items) {
            if (i == 2) {
                val caja = FrameLayout(this)
                val b = ImageView(this)
                b.setImageResource(icono)
                b.imageTintList = ColorStateList.valueOf(p.onAcc)
                b.background = fondo(p.acc, 14)
                b.setPadding(dp(14), dp(14), dp(14), dp(14))
                b.contentDescription = "Agregar meta"
                b.setOnClickListener { ir(PForm(this, null)) }
                caja.addView(b, FrameLayout.LayoutParams(dp(52), dp(52), Gravity.CENTER))
                nav.addView(caja, LinearLayout.LayoutParams(0, dp(56), 1f))
                continue
            }
            val col = vertical()
            col.gravity = Gravity.CENTER
            val on = i == activa
            val c = if (on) p.ink else p.mute
            val iv = ImageView(this)
            iv.setImageResource(icono)
            iv.imageTintList = ColorStateList.valueOf(c)
            col.addView(iv, LinearLayout.LayoutParams(dp(22), dp(22)))
            val t = texto(nombre, 11f, c, if (on) 800 else 600)
            t.gravity = Gravity.CENTER
            col.sumar(t, 3, WRAP)
            col.minimumHeight = dp(52)
            col.setOnClickListener { irTab(i) }
            nav.addView(col, LinearLayout.LayoutParams(0, dp(56), 1f))
        }
    }

    // ---------- Navegación ----------
    fun ir(p: Pantalla) { pila.add(p); render(true) }

    fun irTab(i: Int) {
        pila.clear()
        pila.add(
            when (i) {
                1 -> PLinea(this)
                3 -> PIdeas(this)
                4 -> PAhorro(this)
                else -> PInicio(this)
            }
        )
        render(true)
    }

    fun volver() {
        if (pila.size > 1) { pila.removeAt(pila.size - 1); render(true) } else finish()
    }

    /** Vuelve hasta la pantalla anterior a la indicada (para salir de un formulario y del detalle) */
    fun volver(veces: Int) {
        repeat(veces) { if (pila.size > 1) pila.removeAt(pila.size - 1) }
        render(true)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() { volver() }

    fun refrescar() { render(false) }

    private fun render(arriba: Boolean) {
        val y = scroll.scrollY
        contenido.removeAllViews()
        val actual = pila.last()
        actual.construir(contenido)
        if (actual.tab >= 0) { nav.visibility = View.VISIBLE; pintarNav(actual.tab) } else nav.visibility = View.GONE
        (raiz.getChildAt(1)).visibility = nav.visibility
        if (arriba) scroll.scrollTo(0, 0) else scroll.post { scroll.scrollTo(0, y) }
    }

    fun retemar() {
        Tema.aplicar(this)
        armar()
        render(false)
    }

    fun guardar() {
        Datos.guardar(this)
        Widget.actualizar(this)
    }

    override fun onPause() {
        super.onPause()
        guardar()
    }

    // ---------- Diálogos ----------
    private fun dialogo(): AlertDialog.Builder =
        AlertDialog.Builder(this, if (Tema.p.oscuro) android.R.style.Theme_Material_Dialog_Alert else android.R.style.Theme_Material_Light_Dialog_Alert)

    fun pedirTexto(titulo: String, hint: String, valor: String = "", numerico: Boolean = false, listo: (String) -> Unit) {
        val e = EditText(this)
        e.hint = hint
        e.setText(valor)
        if (numerico) e.inputType = android.text.InputType.TYPE_CLASS_NUMBER
        else e.inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        val caja = FrameLayout(this)
        caja.setPadding(dp(20), dp(8), dp(20), 0)
        caja.addView(e)
        dialogo().setTitle(titulo).setView(caja)
            .setPositiveButton("Listo") { _, _ -> listo(e.text.toString().trim()) }
            .setNegativeButton("Cancelar", null)
            .show()
        e.requestFocus()
    }

    fun confirmar(titulo: String, mensaje: String, si: String, accion: () -> Unit) {
        dialogo().setTitle(titulo).setMessage(mensaje)
            .setPositiveButton(si) { _, _ -> accion() }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    fun elegir(titulo: String, opciones: List<String>, listo: (Int) -> Unit) {
        dialogo().setTitle(titulo)
            .setItems(opciones.toTypedArray()) { _, i -> listo(i) }
            .show()
    }

    fun elegirFecha(inicial: String, listo: (String) -> Unit) {
        val c = Fechas.cal(inicial) ?: Calendar.getInstance()
        DatePickerDialog(this, { _, y, m, d ->
            val r = Calendar.getInstance(); r.set(y, m, d)
            listo(Fechas.txt(r))
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
    }

    fun aviso(t: String) = Toast.makeText(this, t, Toast.LENGTH_SHORT).show()

    // ---------- Fotos y archivos ----------
    private fun pedir(i: Intent, cb: (Intent?) -> Unit) {
        val req = proximoReq++
        resultados[req] = cb
        try { startActivityForResult(i, req) } catch (e: Exception) { resultados.remove(req); aviso("No se pudo abrir") }
    }

    fun elegirFotos(varias: Boolean, listo: (List<String>) -> Unit) {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*")
        if (varias) i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
        pedir(i) { data ->
            val uris = mutableListOf<Uri>()
            val clip = data?.clipData
            if (clip != null) for (k in 0 until clip.itemCount) uris.add(clip.getItemAt(k).uri)
            else data?.data?.let { uris.add(it) }
            for (u in uris) {
                try { contentResolver.takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (e: Exception) { }
            }
            if (uris.isNotEmpty()) listo(uris.map { it.toString() })
        }
    }

    fun exportar() {
        val i = Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
            .setType("application/json").putExtra(Intent.EXTRA_TITLE, "mis-metas-${Fechas.hoy()}.json")
        pedir(i) { data ->
            val u = data?.data ?: return@pedir
            try {
                val o = JSONObject().put("datos", Datos.aJson()).put("ajustes", Ajustes.aJson(this))
                contentResolver.openOutputStream(u)?.use { it.write(o.toString(2).toByteArray()) }
                aviso("Copia guardada")
            } catch (e: Exception) { aviso("No se pudo guardar la copia") }
        }
    }

    fun importar() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
        pedir(i) { data ->
            val u = data?.data ?: return@pedir
            try {
                val txt = contentResolver.openInputStream(u)?.use { it.readBytes().toString(Charsets.UTF_8) } ?: return@pedir
                val o = JSONObject(txt)
                confirmar("¿Reemplazar todo?", "Se cambian tus metas actuales por las de la copia.", "Reemplazar") {
                    Datos.desdeJson(o.getJSONObject("datos"))
                    o.optJSONObject("ajustes")?.let { Ajustes.desdeJson(this, it) }
                    guardar()
                    Tema.aplicar(this); armar(); irTab(0)
                    aviso("Copia recuperada")
                }
            } catch (e: Exception) { aviso("Ese archivo no es una copia de Mis metas") }
        }
    }

    fun compartir(t: String) {
        val i = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, t)
        try { startActivity(Intent.createChooser(i, "Compartir meta")) } catch (e: Exception) { }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        val cb = resultados.remove(requestCode) ?: return
        if (resultCode == RESULT_OK) cb(data)
    }
}
