package com.mayra.metas

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

val ES: Locale = Locale("es", "AR")

class Paso(var texto: String, var hecho: Boolean = false)

class Recuerdo(
    var fecha: String,
    var gasto: Long = 0,
    var como: String = "",
    var lugar: String = "",
    var sentimiento: String = "",
    val fotos: MutableList<String> = mutableListOf()
)

class Meta(
    val id: Long,
    var titulo: String,
    var categoria: String,
    var edad: Int?,
    var siOSi: Boolean = false,
    val pasos: MutableList<Paso> = mutableListOf(),
    var costo: Long = 0,
    var ahorrado: Long = 0,
    var fechaObjetivo: String = "",
    var aviso: String = "No",          // No, Semanal, Mensual, Un día
    var avisoFecha: String = "",
    var nota: String = "",
    var foto: String = "",
    var semana: Boolean = false,
    var cumplida: Boolean = false,
    var recuerdo: Recuerdo? = null
) {
    fun pasosHechos() = pasos.count { it.hecho }
    fun proximoPaso(): String? = pasos.firstOrNull { !it.hecho }?.texto
    fun enCurso() = !cumplida && (pasosHechos() > 0 || ahorrado > 0)
}

class Habito(val id: Long, var nombre: String, val dias: MutableSet<String> = mutableSetOf()) {
    fun hoy() = dias.contains(Fechas.hoy())
    fun racha(): Int {
        val c = Calendar.getInstance()
        if (!dias.contains(Fechas.txt(c))) c.add(Calendar.DAY_OF_MONTH, -1)
        var n = 0
        while (dias.contains(Fechas.txt(c))) { n++; c.add(Calendar.DAY_OF_MONTH, -1) }
        return n
    }
}

class Idea(val id: Long, var texto: String, var tipo: String, val fecha: String)

object Fechas {
    private val f = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    fun txt(c: Calendar): String = f.format(c.time)
    fun hoy(): String = txt(Calendar.getInstance())
    fun cal(s: String): Calendar? = try {
        val c = Calendar.getInstance(); c.time = f.parse(s)!!; c
    } catch (e: Exception) { null }

    fun lindo(s: String): String {
        val c = cal(s) ?: return s
        return "${c.get(Calendar.DAY_OF_MONTH)}/${c.get(Calendar.MONTH) + 1}/${c.get(Calendar.YEAR)}"
    }

    fun largo(s: String): String {
        val c = cal(s) ?: return s
        val meses = listOf("enero", "febrero", "marzo", "abril", "mayo", "junio", "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre")
        return "${c.get(Calendar.DAY_OF_MONTH)} de ${meses[c.get(Calendar.MONTH)]}"
    }

    /** Edad que tenés en una fecha */
    fun edadEn(nac: Calendar, en: Calendar): Int {
        var e = en.get(Calendar.YEAR) - nac.get(Calendar.YEAR)
        val m = en.get(Calendar.MONTH); val nm = nac.get(Calendar.MONTH)
        if (m < nm || (m == nm && en.get(Calendar.DAY_OF_MONTH) < nac.get(Calendar.DAY_OF_MONTH))) e--
        return e
    }

    /** Fecha en la que cumplís cierta edad */
    fun cumple(nac: Calendar, edad: Int): Calendar {
        val c = nac.clone() as Calendar
        c.add(Calendar.YEAR, edad)
        return c
    }

    fun diasHasta(c: Calendar): Int {
        val hoy = Calendar.getInstance()
        hoy.set(Calendar.HOUR_OF_DAY, 0); hoy.set(Calendar.MINUTE, 0); hoy.set(Calendar.SECOND, 0); hoy.set(Calendar.MILLISECOND, 0)
        val d = c.clone() as Calendar
        d.set(Calendar.HOUR_OF_DAY, 0); d.set(Calendar.MINUTE, 0); d.set(Calendar.SECOND, 0); d.set(Calendar.MILLISECOND, 0)
        return ((d.timeInMillis - hoy.timeInMillis) / 86_400_000L).toInt()
    }
}

fun plata(n: Long): String {
    val f = java.text.NumberFormat.getIntegerInstance(ES)
    return "$ " + f.format(n)
}

object Datos {
    val metas = mutableListOf<Meta>()
    val habitos = mutableListOf<Habito>()
    val ideas = mutableListOf<Idea>()
    val edadesExtra = mutableSetOf<Int>()
    private var cargado = false
    private var proximoId = 1L

    fun nuevoId(): Long = proximoId++

    private fun archivo(c: Context) = File(c.filesDir, "metas.json")

    fun cargar(c: Context) {
        if (cargado) return
        cargado = true
        val f = archivo(c)
        if (f.exists()) {
            try { desdeJson(JSONObject(f.readText())); return } catch (e: Exception) { }
        }
        precargar()
        guardar(c)
    }

    fun guardar(c: Context) {
        val f = archivo(c)
        val tmp = File(c.filesDir, "metas.json.tmp")
        tmp.writeText(aJson().toString())
        if (!tmp.renameTo(f)) { f.writeText(tmp.readText()); tmp.delete() }
    }

    // ---------- Edades ----------
    fun nacimiento(c: Context): Calendar = Fechas.cal(Ajustes.nacimiento(c)) ?: Fechas.cal("2003-12-09")!!
    fun edadActual(c: Context): Int = Fechas.edadEn(nacimiento(c), Calendar.getInstance())

    /** La edad cuyas metas se muestran arriba: la actual, o la que viene si todavía no hay metas para la actual */
    fun edadFoco(c: Context): Int {
        val e = edadActual(c)
        return if (metas.any { it.edad == e }) e else e + 1
    }

    fun rangoEdad(c: Context, edad: Int): String {
        val nac = nacimiento(c)
        val desde = Fechas.cumple(nac, edad)
        val hasta = Fechas.cumple(nac, edad + 1); hasta.add(Calendar.DAY_OF_MONTH, -1)
        return Fechas.lindo(Fechas.txt(desde)) + " – " + Fechas.lindo(Fechas.txt(hasta))
    }

    fun edadesVisibles(c: Context): List<Int> {
        val foco = edadFoco(c)
        val s = sortedSetOf(foco, foco + 1, 25, 30)
        metas.mapNotNull { it.edad }.forEach { s.add(it) }
        s.addAll(edadesExtra.filter { it >= edadActual(c) })
        return s.filter { it >= foco || metas.any { m -> m.edad == it } }.toList()
    }

    fun categorias(): List<String> {
        val base = listOf("Facultad", "Para tener", "Aprender", "Trámites y metas", "Profesional", "Salud", "Finanzas", "Experiencias", "Lugares a conocer")
        val extra = metas.map { it.categoria }.filter { it !in base }.distinct()
        return base + extra
    }

    fun metaSemana(): Meta? = metas.firstOrNull { it.semana && !it.cumplida }

    fun meta(id: Long): Meta? = metas.firstOrNull { it.id == id }

    // ---------- Lista inicial ----------
    private fun precargar() {
        fun m(t: String, cat: String, edad: Int?, siOSi: Boolean = false): Meta {
            val x = Meta(nuevoId(), t, cat, edad, siOSi); metas.add(x); return x
        }
        m("Aprobar 2 materias de Derecho", "Facultad", 23)
        m("Aprobar 2 materias de Diseño", "Facultad", 23)
        m("Cerrar los finales pendientes de Diseño", "Facultad", 23)
        m("Computadora", "Para tener", 23)
        m("Silla ergonómica", "Para tener", 23)
        m("Impresora", "Para tener", 23)
        m("Cargador portátil", "Para tener", 23)
        m("Ropa", "Para tener", 23)
        m("Tableta gráfica", "Para tener", 23)
        m("Lentes de contacto", "Para tener", 23)
        m("Aprender a manejar", "Aprender", 23)
        m("Mejorar Illustrator y Photoshop", "Aprender", 23)
        m("Aprender idiomas", "Aprender", 23)
        m("Sacar el registro", "Trámites y metas", 23)
        val pas = m("Hacer el pasaporte", "Trámites y metas", 23, true)
        pas.semana = true
        listOf("Sacar turno (Mi Argentina)", "Pagar el trámite", "Ir al turno: foto y huellas", "Recibirlo en casa").forEach { pas.pasos.add(Paso(it)) }
        m("Aprender oratoria", "Trámites y metas", 23)
        m("Conseguir trabajo en un estudio jurídico", "Profesional", 23)
        m("Hacer más ejercicio", "Salud", 23)
        m("Mejorar salud mental", "Salud", 23)
        m("Tener el pelo y la piel más sanos", "Salud", 23)
        m("Comer sano y tomar más agua", "Salud", 23)
        m("Abrir cuenta de ahorro", "Finanzas", 23)
        m("Tirarme en paracaídas", "Experiencias", 23)
        m("Viajar", "Experiencias", 25)
        m("Ir al concierto de BTS", "Experiencias", null)
        m("Inversiones", "Finanzas", null)
        m("Crear un emprendimiento", "Finanzas", null)
        m("Cafeterías temáticas", "Lugares a conocer", null)
        m("Eventos temáticos", "Lugares a conocer", null)
        m("Bares", "Lugares a conocer", null)
        m("Museos", "Lugares a conocer", null)
        m("Ferias", "Lugares a conocer", null)
        m("Eventos de autos", "Lugares a conocer", null)
        m("Ir a eventos deportivos nuevos", "Lugares a conocer", null)
        listOf("Tomar agua", "Hacer ejercicio", "Comer sano", "Pelo y piel").forEach { habitos.add(Habito(nuevoId(), it)) }
    }

    // ---------- JSON ----------
    fun aJson(): JSONObject {
        val o = JSONObject()
        o.put("v", 1)
        o.put("proximoId", proximoId)
        val am = JSONArray()
        for (m in metas) {
            val j = JSONObject()
            j.put("id", m.id); j.put("titulo", m.titulo); j.put("categoria", m.categoria)
            j.put("edad", m.edad ?: -1); j.put("siOSi", m.siOSi)
            val ps = JSONArray()
            m.pasos.forEach { ps.put(JSONObject().put("t", it.texto).put("h", it.hecho)) }
            j.put("pasos", ps)
            j.put("costo", m.costo); j.put("ahorrado", m.ahorrado); j.put("fechaObjetivo", m.fechaObjetivo)
            j.put("aviso", m.aviso); j.put("avisoFecha", m.avisoFecha); j.put("nota", m.nota); j.put("foto", m.foto)
            j.put("semana", m.semana); j.put("cumplida", m.cumplida)
            m.recuerdo?.let { r ->
                val jr = JSONObject()
                jr.put("fecha", r.fecha); jr.put("gasto", r.gasto); jr.put("como", r.como); jr.put("lugar", r.lugar); jr.put("sentimiento", r.sentimiento)
                val fs = JSONArray(); r.fotos.forEach { fs.put(it) }; jr.put("fotos", fs)
                j.put("recuerdo", jr)
            }
            am.put(j)
        }
        o.put("metas", am)
        val ah = JSONArray()
        for (h in habitos) {
            val d = JSONArray(); h.dias.forEach { d.put(it) }
            ah.put(JSONObject().put("id", h.id).put("nombre", h.nombre).put("dias", d))
        }
        o.put("habitos", ah)
        val ai = JSONArray()
        for (i in ideas) ai.put(JSONObject().put("id", i.id).put("texto", i.texto).put("tipo", i.tipo).put("fecha", i.fecha))
        o.put("ideas", ai)
        val ae = JSONArray(); edadesExtra.forEach { ae.put(it) }
        o.put("edadesExtra", ae)
        return o
    }

    fun desdeJson(o: JSONObject) {
        metas.clear(); habitos.clear(); ideas.clear(); edadesExtra.clear()
        proximoId = o.optLong("proximoId", 1000)
        val am = o.optJSONArray("metas") ?: JSONArray()
        for (k in 0 until am.length()) {
            val j = am.getJSONObject(k)
            val edad = j.optInt("edad", -1)
            val m = Meta(
                j.getLong("id"), j.optString("titulo"), j.optString("categoria", "Experiencias"),
                if (edad < 0) null else edad, j.optBoolean("siOSi")
            )
            val ps = j.optJSONArray("pasos") ?: JSONArray()
            for (p in 0 until ps.length()) { val jp = ps.getJSONObject(p); m.pasos.add(Paso(jp.optString("t"), jp.optBoolean("h"))) }
            m.costo = j.optLong("costo"); m.ahorrado = j.optLong("ahorrado"); m.fechaObjetivo = j.optString("fechaObjetivo")
            m.aviso = j.optString("aviso", "No"); m.avisoFecha = j.optString("avisoFecha"); m.nota = j.optString("nota"); m.foto = j.optString("foto")
            m.semana = j.optBoolean("semana"); m.cumplida = j.optBoolean("cumplida")
            val jr = j.optJSONObject("recuerdo")
            if (jr != null) {
                val r = Recuerdo(jr.optString("fecha", Fechas.hoy()), jr.optLong("gasto"), jr.optString("como"), jr.optString("lugar"), jr.optString("sentimiento"))
                val fs = jr.optJSONArray("fotos") ?: JSONArray()
                for (f in 0 until fs.length()) r.fotos.add(fs.getString(f))
                m.recuerdo = r
            }
            metas.add(m)
            if (m.id >= proximoId) proximoId = m.id + 1
        }
        val ah = o.optJSONArray("habitos") ?: JSONArray()
        for (k in 0 until ah.length()) {
            val j = ah.getJSONObject(k)
            val h = Habito(j.getLong("id"), j.optString("nombre"))
            val d = j.optJSONArray("dias") ?: JSONArray()
            for (x in 0 until d.length()) h.dias.add(d.getString(x))
            habitos.add(h)
            if (h.id >= proximoId) proximoId = h.id + 1
        }
        val ai = o.optJSONArray("ideas") ?: JSONArray()
        for (k in 0 until ai.length()) {
            val j = ai.getJSONObject(k)
            val i = Idea(j.getLong("id"), j.optString("texto"), j.optString("tipo", "Otras"), j.optString("fecha"))
            ideas.add(i)
            if (i.id >= proximoId) proximoId = i.id + 1
        }
        val ae = o.optJSONArray("edadesExtra") ?: JSONArray()
        for (k in 0 until ae.length()) edadesExtra.add(ae.getInt(k))
    }
}

object Ajustes {
    private fun p(c: Context) = c.getSharedPreferences("ajustes", Context.MODE_PRIVATE)
    fun tema(c: Context) = p(c).getString("tema", "Rosa viejo") ?: "Rosa viejo"
    fun modo(c: Context) = p(c).getString("modo", "Claro") ?: "Claro"
    fun propio(c: Context) = p(c).getInt("propio", 0)
    fun sorpresa(c: Context) = p(c).getBoolean("sorpresa", false)
    fun mesSorpresa(c: Context) = p(c).getInt("mesSorpresa", -1)
    fun nacimiento(c: Context) = p(c).getString("nacimiento", "2003-12-09") ?: "2003-12-09"
    fun ultimoRepaso(c: Context) = p(c).getInt("ultimoRepaso", -1)
    fun inicio(c: Context) = p(c).getString("inicio", "") ?: ""
    fun vista(c: Context) = p(c).getString("vista", "edad") ?: "edad"

    fun poner(c: Context, k: String, v: String) = p(c).edit().putString(k, v).apply()
    fun poner(c: Context, k: String, v: Int) = p(c).edit().putInt(k, v).apply()
    fun poner(c: Context, k: String, v: Boolean) = p(c).edit().putBoolean(k, v).apply()

    fun aJson(c: Context): JSONObject = JSONObject()
        .put("tema", tema(c)).put("modo", modo(c)).put("propio", propio(c)).put("sorpresa", sorpresa(c))
        .put("nacimiento", nacimiento(c)).put("ultimoRepaso", ultimoRepaso(c)).put("inicio", inicio(c))

    fun desdeJson(c: Context, o: JSONObject) {
        poner(c, "tema", o.optString("tema", tema(c)))
        poner(c, "modo", o.optString("modo", modo(c)))
        poner(c, "propio", o.optInt("propio", propio(c)))
        poner(c, "sorpresa", o.optBoolean("sorpresa", sorpresa(c)))
        poner(c, "nacimiento", o.optString("nacimiento", nacimiento(c)))
        poner(c, "ultimoRepaso", o.optInt("ultimoRepaso", ultimoRepaso(c)))
        poner(c, "inicio", o.optString("inicio", inicio(c)))
    }
}
