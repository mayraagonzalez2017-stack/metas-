package com.mayra.metas

import android.content.res.ColorStateList
import android.graphics.Color
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.CheckBox
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout

// ---------- Piezas comunes ----------

fun MainActivity.icono(res: Int, color: Int, tam: Int = 22): ImageView {
    val iv = ImageView(this)
    iv.setImageResource(res)
    iv.imageTintList = ColorStateList.valueOf(color)
    iv.layoutParams = LinearLayout.LayoutParams(dp(tam), dp(tam))
    return iv
}

/** Botón cuadrado con ícono (volver, editar, etc.) */
fun MainActivity.botonIcono(res: Int, desc: String, accion: () -> Unit): FrameLayout {
    val p = Tema.p
    val f = FrameLayout(this)
    f.background = fondo(p.card, 12, p.line)
    f.contentDescription = desc
    val iv = icono(res, p.ink, 20)
    f.addView(iv, FrameLayout.LayoutParams(dp(20), dp(20), Gravity.CENTER))
    f.setOnClickListener { accion() }
    return f
}

fun MainActivity.encabezado(c: LinearLayout, titulo: String, sub: String? = null, derecha: View? = null) {
    val fila = horizontal()
    fila.sumar(botonIcono(R.drawable.ic_volver, "Volver") { volver() }, 0, dp(44), dp(44))
    val col = vertical()
    col.sumar(texto(titulo, 24f, Tema.p.ink, 800))
    if (sub != null) col.sumar(texto(sub, 13f, Tema.p.mute, 600), 2)
    fila.sumar(col, 0, 0, WRAP, 1f, 12)
    if (derecha != null) fila.sumar(derecha, 0, dp(44), dp(44), 0f, 8)
    c.sumar(fila)
}

fun MainActivity.titulo2(t: String, derecha: String? = null): LinearLayout {
    val fila = horizontal()
    fila.sumar(texto(t, 17f, Tema.p.ink, 800), 0, 0, WRAP, 1f)
    if (derecha != null) fila.sumar(texto(derecha, 13f, Tema.p.mute, 600), 0, WRAP)
    return fila
}

fun nombreEdad(e: Int?): String = if (e == null) "Sin edad fija" else "A los $e"

/** Círculo para tildar una meta */
fun MainActivity.circulo(hecho: Boolean, accion: () -> Unit): FrameLayout {
    val p = Tema.p
    val f = FrameLayout(this)
    val dentro = FrameLayout(this)
    dentro.background = if (hecho) fondo(p.acc, 99) else fondo(Color.TRANSPARENT, 99, p.mute, 2)
    if (hecho) dentro.addView(icono(R.drawable.ic_check, p.onAcc, 16), FrameLayout.LayoutParams(dp(16), dp(16), Gravity.CENTER))
    f.addView(dentro, FrameLayout.LayoutParams(dp(26), dp(26), Gravity.CENTER))
    f.contentDescription = if (hecho) "Cumplida" else "Marcar como cumplida"
    f.setOnClickListener { accion() }
    return f
}

fun MainActivity.filaMeta(m: Meta, ultima: Boolean): LinearLayout {
    val p = Tema.p
    val fila = horizontal()
    fila.relleno(12, 10)
    fila.minimumHeight = dp(56)
    fila.sumar(circulo(m.cumplida) {
        if (!m.cumplida) ir(PRecuerdo(this, m.id))
        else confirmar("¿Desmarcar?", "“${m.titulo}” vuelve a quedar pendiente.", "Desmarcar") {
            m.cumplida = false; guardar(); refrescar()
        }
    }, 0, dp(44), dp(44))
    val col = vertical()
    val t = texto(m.titulo, 15f, if (m.cumplida) p.mute else p.ink, 700)
    if (m.cumplida) t.paintFlags = t.paintFlags or android.graphics.Paint.STRIKE_THRU_TEXT_FLAG
    col.sumar(t)
    val partes = mutableListOf<String>()
    if (m.siOSi && !m.cumplida) partes.add("Sí o sí")
    if (m.pasos.isNotEmpty()) partes.add("${m.pasosHechos()}/${m.pasos.size} pasos")
    if (m.costo > 0) partes.add(plata(m.ahorrado) + " de " + plata(m.costo))
    if (m.cumplida && m.recuerdo != null) partes.add("Cumplida el " + Fechas.lindo(m.recuerdo!!.fecha))
    if (partes.isNotEmpty()) col.sumar(texto(partes.joinToString(" · "), 12f, p.mute, 600), 2)
    fila.sumar(col, 0, 0, WRAP, 1f, 6)
    fila.sumar(icono(R.drawable.ic_flecha, p.mute, 18), 0, dp(18), dp(18))
    fila.setOnClickListener { ir(PDetalle(this, m.id)) }
    if (!ultima) {
        val cont = vertical()
        cont.sumar(fila)
        val l = View(this); l.setBackgroundColor(p.line)
        cont.sumar(l, 0, MATCH, dp(1))
        return cont
    }
    return fila
}

// ---------- Inicio ----------

class PInicio(a: MainActivity) : Pantalla(a) {
    override val tab = 0

    override fun construir(c: LinearLayout) {
        val p = Tema.p
        val edad = Datos.edadActual(a)
        val nac = Datos.nacimiento(a)

        // Encabezado
        val head = a.horizontal()
        head.gravity = Gravity.TOP
        val col = a.vertical()
        val cumpleHoy = Fechas.diasHasta(Fechas.cumple(nac, edad)) == 0
        val prox = Fechas.cumple(nac, edad + 1)
        val sub = if (cumpleHoy) "¡Feliz cumple! Hoy cumplís $edad" else "Tenés $edad · cumplís ${edad + 1} el ${Fechas.largo(Fechas.txt(prox))}"
        col.sumar(a.texto(sub, 13f, p.mute, 600))
        col.sumar(a.texto("Mis metas", 30f, p.ink, 800), 2)
        head.sumar(col, 0, 0, WRAP, 1f)
        head.sumar(a.botonIcono(R.drawable.ic_ajustes, "Ajustes") { a.ir(PAjustes(a)) }, 0, a.dp(44), a.dp(44))
        c.sumar(head)

        // Repaso de cumpleaños pendiente
        val ult = Ajustes.ultimoRepaso(a)
        if (edad > ult) {
            val anterior = edad - 1
            if (Datos.metas.any { it.edad == anterior }) {
                val b = a.vertical()
                b.background = a.fondo(p.dark, 16)
                b.relleno(16)
                b.sumar(a.texto("¡Feliz cumple!", 18f, Color.WHITE, 800))
                b.sumar(a.texto("Mirá cómo te fue a los $anterior y elegí tus metas para los $edad.", 14f, p.darkMute, 500), 4)
                val ir = a.texto("Ver mi repaso", 14f, p.soft, 800)
                ir.relleno(0, 10)
                b.sumar(ir, 4)
                b.setOnClickListener { a.ir(PRepaso(a, anterior)) }
                c.sumar(b, 18)
            } else Ajustes.poner(a, "ultimoRepaso", edad)
        }

        // Meta de la semana
        val ms = Datos.metaSemana()
        val card = a.tarjeta()
        if (ms != null) {
            val f = a.horizontal()
            f.sumar(a.texto("META DE LA SEMANA", 12f, p.acc, 800), 0, 0, WRAP, 1f)
            if (ms.siOSi) f.sumar(a.etiqueta("Sí o sí", p.chipBg, p.chipInk), 0, WRAP)
            card.sumar(f)
            card.sumar(a.texto(ms.titulo, 18f, p.ink, 800), 6)
            val paso = ms.proximoPaso()
            card.sumar(a.texto(if (paso != null) "Próximo paso: $paso" else if (ms.pasos.isEmpty()) "Agregale pasos para avanzar de a poco" else "¡Hiciste todos los pasos!", 13f, p.mute, 500), 4)
            if (ms.pasos.isNotEmpty()) card.sumar(a.barra(ms.pasosHechos().toFloat() / ms.pasos.size), 10)
            card.setOnClickListener { a.ir(PDetalle(a, ms.id)) }
        } else {
            card.sumar(a.texto("META DE LA SEMANA", 12f, p.acc, 800))
            card.sumar(a.texto("Elegí una para empujar esta semana", 16f, p.ink, 700), 6)
            card.sumar(a.texto("Entrá a cualquier meta y tocá “Meta de la semana”.", 13f, p.mute, 500), 4)
        }
        c.sumar(card, 18)

        // Progreso de la edad en foco
        val foco = Datos.edadFoco(a)
        val delFoco = Datos.metas.filter { it.edad == foco }
        val hechas = delFoco.count { it.cumplida }
        val d = a.vertical()
        d.background = a.fondo(p.dark, 16)
        d.relleno(20)
        val f1 = a.horizontal()
        f1.sumar(a.texto("Metas para tus $foco", 13f, p.darkMute, 600), 0, 0, WRAP, 1f)
        val dias = Fechas.diasHasta(Fechas.cumple(nac, foco + 1))
        f1.sumar(a.texto("Te quedan $dias días", 13f, p.darkMute, 600), 0, WRAP)
        d.sumar(f1)
        val f2 = a.horizontal()
        f2.gravity = Gravity.BOTTOM
        f2.sumar(a.texto("$hechas", 40f, Color.WHITE, 800), 0, WRAP)
        f2.sumar(a.texto(" / ${delFoco.size} cumplidas", 16f, p.darkMute, 600), 0, 0, WRAP, 1f)
        val pct = if (delFoco.isEmpty()) 0 else hechas * 100 / delFoco.size
        f2.sumar(a.texto("$pct%", 15f, p.soft, 800), 0, WRAP)
        d.sumar(f2, 8)
        d.sumar(a.barra(if (delFoco.isEmpty()) 0f else hechas.toFloat() / delFoco.size, p.soft, p.trk), 12)
        d.setOnClickListener { a.ir(PGrupo(a, "edad", foco)) }
        c.sumar(d, 14)

        // Hábitos de hoy
        val hoyHechos = Datos.habitos.count { it.hoy() }
        c.sumar(a.titulo2("Hábitos de hoy", "$hoyHechos de ${Datos.habitos.size}"), 24)
        var filaH: LinearLayout? = null
        Datos.habitos.forEachIndexed { i, h ->
            if (i % 2 == 0) { filaH = a.horizontal(); c.sumar(filaH!!, 10) }
            val on = h.hoy()
            val b = a.vertical()
            b.background = if (on) a.fondo(p.acc, 12) else a.fondo(p.card, 12, p.line)
            b.relleno(12)
            b.minimumHeight = a.dp(62)
            b.sumar(a.texto(h.nombre, 14f, if (on) p.onAcc else p.ink, 700))
            val r = h.racha()
            b.sumar(a.texto(if (r == 1) "Racha: 1 día" else "Racha: $r días", 12f, if (on) p.onAcc else p.mute, 500), 2)
            b.setOnClickListener {
                if (h.hoy()) h.dias.remove(Fechas.hoy()) else h.dias.add(Fechas.hoy())
                a.guardar(); a.refrescar()
            }
            b.setOnLongClickListener {
                a.elegir(h.nombre, listOf("Cambiar nombre", "Borrar hábito")) { k ->
                    if (k == 0) a.pedirTexto("Nombre del hábito", "Ej: leer 10 minutos", h.nombre) { t -> if (t.isNotEmpty()) { h.nombre = t; a.guardar(); a.refrescar() } }
                    else a.confirmar("¿Borrar hábito?", "Se borra “${h.nombre}” y su racha.", "Borrar") { Datos.habitos.remove(h); a.guardar(); a.refrescar() }
                }
                true
            }
            filaH!!.sumar(b, 0, 0, MATCH, 1f, if (i % 2 == 0) 0 else 8)
        }
        if (Datos.habitos.size % 2 == 1) filaH!!.sumar(View(a), 0, 0, 1, 1f, 8)
        c.sumar(a.link("+ Agregar hábito") {
            a.pedirTexto("Nuevo hábito", "Ej: leer 10 minutos") { t -> if (t.isNotEmpty()) { Datos.habitos.add(Habito(Datos.nuevoId(), t)); a.guardar(); a.refrescar() } }
        }, 2, WRAP)

        // Pestañas
        val vista = Ajustes.vista(a)
        val tabs = a.horizontal()
        for ((clave, nombre) in listOf("edad" to "Por edad", "cat" to "Por categoría")) {
            val on = vista == clave
            val t = a.vertical()
            val tx = a.texto(nombre, 15f, if (on) p.ink else p.mute, if (on) 800 else 600)
            tx.gravity = Gravity.CENTER
            tx.relleno(4, 12)
            t.sumar(tx)
            val ln = View(a); ln.setBackgroundColor(if (on) p.ink else p.line)
            t.sumar(ln, 0, MATCH, a.dp(if (on) 2 else 1))
            t.setOnClickListener { Ajustes.poner(a, "vista", clave); a.refrescar() }
            tabs.sumar(t, 0, 0, WRAP, 1f)
        }
        c.sumar(tabs, 14)

        if (vista == "cat") porCategoria(c) else porEdad(c, foco)
    }

    private fun porEdad(c: LinearLayout, foco: Int) {
        val p = Tema.p
        val edades: List<Int?> = Datos.edadesVisibles(a) + listOf<Int?>(null)
        val cont = a.vertical()
        edades.forEachIndexed { idx, e ->
            val metas = Datos.metas.filter { it.edad == e }
            val fila = a.horizontal()
            fila.gravity = Gravity.TOP
            val izq = a.vertical()
            izq.gravity = Gravity.CENTER_HORIZONTAL
            val punto = View(a)
            punto.background = if (e == foco) a.fondo(p.acc, 99, p.soft, 3) else a.fondo(p.bg, 99, p.mute, 2)
            izq.sumar(punto, 4, a.dp(14), a.dp(14))
            if (idx < edades.size - 1) {
                val ln = View(a); ln.setBackgroundColor(p.line)
                izq.sumar(ln, 4, a.dp(2), 0, 1f)
            }
            fila.sumar(izq, 0, a.dp(14), MATCH)
            val der = a.vertical()
            der.setPadding(0, 0, 0, a.dp(20))
            val tf = a.horizontal()
            tf.sumar(a.texto(if (e == 30 && metas.isEmpty()) "Antes de los 30" else nombreEdad(e), 18f, p.ink, 800), 0, 0, WRAP, 1f)
            tf.sumar(a.texto(if (e == null) "cuando se dé" else Datos.rangoEdad(a, e), 12f, p.mute, 600), 0, WRAP)
            der.sumar(tf)
            if (metas.isNotEmpty()) {
                val k = a.tarjeta(14)
                val f = a.horizontal()
                f.sumar(a.texto(if (metas.size == 1) "1 meta" else "${metas.size} metas", 14f, p.ink, 700), 0, 0, WRAP, 1f)
                val h = metas.count { it.cumplida }
                f.sumar(a.texto(if (h == 1) "1 cumplida" else "$h cumplidas", 13f, p.mute, 600), 0, WRAP)
                k.sumar(f)
                val prev = metas.filter { !it.cumplida }.sortedByDescending { it.siOSi }.take(6).joinToString(" · ") { it.titulo }
                if (prev.isNotEmpty()) {
                    val tv = a.texto(prev + if (metas.count { !it.cumplida } > 6) "…" else "", 13f, p.mute, 500)
                    tv.setLineSpacing(0f, 1.2f)
                    k.sumar(tv, 6)
                }
                k.sumar(a.barra(h.toFloat() / metas.size, p.acc, p.line, 4), 10)
                k.setOnClickListener { a.ir(PGrupo(a, "edad", e)) }
                der.sumar(k, 8)
            } else {
                der.sumar(a.botonPunteado("+ Agregar metas para esta edad") { a.ir(PForm(a, null, edadPre = e ?: -1)) }, 8)
            }
            fila.sumar(der, 0, 0, WRAP, 1f, 14)
            cont.sumar(fila)
        }
        c.sumar(cont, 18)
        c.sumar(a.link("+ Agregar otra edad") {
            a.pedirTexto("¿Qué edad?", "Ej: 27", numerico = true) { t ->
                val n = t.toIntOrNull()
                if (n != null && n in 1..120) { Datos.edadesExtra.add(n); a.guardar(); a.refrescar() }
            }
        }, 0, WRAP)
    }

    private fun porCategoria(c: LinearLayout) {
        val p = Tema.p
        val k = a.vertical()
        k.background = a.fondo(p.card, 16, p.line)
        val cats = Datos.categorias().filter { cat -> Datos.metas.any { it.categoria == cat } }
        cats.forEachIndexed { i, cat ->
            val ms = Datos.metas.filter { it.categoria == cat }
            val fila = a.horizontal()
            fila.relleno(16, 14)
            val col = a.vertical()
            val f = a.horizontal()
            f.sumar(a.texto(cat, 15f, p.ink, 700), 0, 0, WRAP, 1f)
            f.sumar(a.texto("${ms.count { it.cumplida }} / ${ms.size}", 13f, p.mute, 600), 0, WRAP)
            col.sumar(f)
            val pv = a.texto(ms.joinToString(" · ") { it.titulo }, 13f, p.mute, 500)
            pv.maxLines = 1
            pv.ellipsize = android.text.TextUtils.TruncateAt.END
            col.sumar(pv, 3)
            fila.sumar(col, 0, 0, WRAP, 1f)
            fila.sumar(a.icono(R.drawable.ic_flecha, p.mute, 18), 0, a.dp(18), a.dp(18), 0f, 10)
            fila.setOnClickListener { a.ir(PGrupo(a, "cat", null, cat)) }
            k.sumar(fila)
            if (i < cats.size - 1) { val l = View(a); l.setBackgroundColor(p.line); k.sumar(l, 0, MATCH, a.dp(1)) }
        }
        c.sumar(k, 18)
    }
}

// ---------- Lista de un grupo (una edad o una categoría) ----------

class PGrupo(a: MainActivity, val tipo: String, val edad: Int?, val cat: String = "") : Pantalla(a) {
    override fun construir(c: LinearLayout) {
        val p = Tema.p
        val metas = if (tipo == "cat") Datos.metas.filter { it.categoria == cat } else Datos.metas.filter { it.edad == edad }
        val titulo = if (tipo == "cat") cat else nombreEdad(edad)
        val sub = if (tipo == "cat") "${metas.count { it.cumplida }} de ${metas.size} cumplidas"
        else if (edad == null) "Para cuando se dé" else Datos.rangoEdad(a, edad)
        a.encabezado(c, titulo, sub)

        val pend = metas.filter { !it.cumplida }.sortedWith(compareByDescending<Meta> { it.siOSi }.thenByDescending { it.semana })
        val hechas = metas.filter { it.cumplida }
        if (pend.isNotEmpty()) {
            c.sumar(a.titulo2("Pendientes", "${pend.size}"), 22)
            val k = a.vertical(); k.background = a.fondo(p.card, 16, p.line)
            pend.forEachIndexed { i, m -> k.sumar(a.filaMeta(m, i == pend.size - 1)) }
            c.sumar(k, 10)
        }
        if (hechas.isNotEmpty()) {
            c.sumar(a.titulo2("Cumplidas", "${hechas.size}"), 22)
            val k = a.vertical(); k.background = a.fondo(p.card, 16, p.line)
            hechas.forEachIndexed { i, m -> k.sumar(a.filaMeta(m, i == hechas.size - 1)) }
            c.sumar(k, 10)
        }
        if (metas.isEmpty()) c.sumar(a.texto("Todavía no hay metas acá.", 15f, p.mute, 500), 24)
        c.sumar(a.botonPunteado("+ Agregar meta") {
            if (tipo == "cat") a.ir(PForm(a, null, catPre = cat)) else a.ir(PForm(a, null, edadPre = edad ?: -1))
        }, 16)
    }
}

// ---------- Detalle de una meta ----------

class PDetalle(a: MainActivity, val id: Long) : Pantalla(a) {
    override fun construir(c: LinearLayout) {
        val p = Tema.p
        val m = Datos.meta(id)
        if (m == null) { c.post { a.volver() }; return }

        val top = a.horizontal()
        top.sumar(a.botonIcono(R.drawable.ic_volver, "Volver") { a.volver() }, 0, a.dp(44), a.dp(44))
        top.sumar(View(a), 0, 0, 1, 1f)
        top.sumar(a.botonIcono(R.drawable.ic_editar, "Editar meta") { a.ir(PForm(a, m.id)) }, 0, a.dp(44), a.dp(44))
        top.sumar(a.botonIcono(R.drawable.ic_borrar, "Borrar meta") {
            a.confirmar("¿Borrar meta?", "Se borra “${m.titulo}” con sus pasos y su recuerdo.", "Borrar") {
                Datos.metas.remove(m); a.guardar(); a.volver()
            }
        }, 0, a.dp(44), a.dp(44), 0f, 8)
        c.sumar(top)

        // Foto de inspiración
        val bmp = if (m.foto.isNotEmpty()) Imagen.cargar(a, m.foto, 900) else null
        if (bmp != null) {
            val iv = ImageView(a)
            iv.setImageBitmap(bmp)
            iv.scaleType = ImageView.ScaleType.CENTER_CROP
            iv.clipToOutline = true
            iv.background = a.fondo(p.line, 16)
            iv.contentDescription = "Foto de inspiración"
            iv.setOnClickListener {
                a.elegir("Foto de inspiración", listOf("Cambiar foto", "Quitar foto")) { k ->
                    if (k == 0) a.elegirFotos(false) { l -> m.foto = l[0]; a.guardar(); a.refrescar() }
                    else { m.foto = ""; a.guardar(); a.refrescar() }
                }
            }
            c.sumar(iv, 16, MATCH, a.dp(190))
        } else {
            val b = a.horizontal()
            b.gravity = Gravity.CENTER
            b.background = a.fondo(p.line, 16, p.mute, 1, true)
            b.sumar(a.icono(R.drawable.ic_foto, p.ink, 22), 0, a.dp(22), a.dp(22))
            b.sumar(a.texto("Agregar foto de inspiración", 14f, p.ink, 700), 0, WRAP, WRAP, 0f, 8)
            b.setOnClickListener { a.elegirFotos(false) { l -> m.foto = l[0]; a.guardar(); a.refrescar() } }
            c.sumar(b, 16, MATCH, a.dp(120))
        }

        c.sumar(a.texto("${m.categoria} · ${nombreEdad(m.edad)}", 13f, p.mute, 600), 18)
        c.sumar(a.texto(m.titulo, 28f, p.ink, 800), 6)
        val estado = when {
            m.cumplida -> "Cumplida"
            m.pasos.isNotEmpty() && m.pasosHechos() == m.pasos.size -> "Lista para cerrar"
            m.enCurso() -> "En curso"
            else -> "Sin empezar"
        }
        val obj = if (m.fechaObjetivo.isNotEmpty()) "Para el ${Fechas.lindo(m.fechaObjetivo)} · " else ""
        c.sumar(a.texto(obj + estado, 13f, p.mute, 600), 8)

        // Prioridad, compartir, semana
        val chips = FilaChips(a)
        val prio = a.texto(if (m.siOSi) "Prioridad: sí o sí" else "Prioridad: estaría bueno", 13f, if (m.siOSi) p.chipInk else p.mute, 700)
        prio.background = if (m.siOSi) a.fondo(p.chipBg, 10) else a.fondo(p.card, 10, p.line)
        prio.relleno(12, 10)
        prio.setOnClickListener { m.siOSi = !m.siOSi; a.guardar(); a.refrescar() }
        chips.addView(prio)
        val sem = a.chip(if (m.semana) "Es la meta de la semana" else "Meta de la semana", m.semana) {
            val nuevo = !m.semana
            Datos.metas.forEach { it.semana = false }
            m.semana = nuevo
            a.guardar(); a.refrescar()
        }
        sem.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 13f)
        if (!m.cumplida) chips.addView(sem)
        val comp = a.chip("Hacerla con alguien", false) {
            a.compartir("¿Hacemos juntas esta meta? “${m.titulo}”" + (m.proximoPaso()?.let { "\nPrimer paso: $it" } ?: ""))
        }
        comp.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 13f)
        chips.addView(comp)
        c.sumar(chips, 14)

        // Recuerdo si está cumplida
        val r = m.recuerdo
        if (m.cumplida) {
            val k = a.tarjeta()
            k.sumar(a.texto("Tu recuerdo", 16f, p.ink, 800))
            if (r != null) {
                val datos = listOfNotNull(Fechas.lindo(r.fecha), r.lugar.ifEmpty { null }, r.sentimiento.ifEmpty { null }).joinToString(" · ")
                k.sumar(a.texto(datos, 13f, p.mute, 600), 4)
                if (r.fotos.isNotEmpty()) {
                    val fila = a.horizontal()
                    r.fotos.take(3).forEachIndexed { i, u ->
                        val iv = ImageView(a)
                        Imagen.cargar(a, u, 400)?.let { iv.setImageBitmap(it) }
                        iv.scaleType = ImageView.ScaleType.CENTER_CROP
                        iv.clipToOutline = true
                        iv.background = a.fondo(p.line, 10)
                        fila.sumar(iv, 0, 0, a.dp(90), 1f, if (i == 0) 0 else 6)
                    }
                    k.sumar(fila, 10)
                }
                if (r.como.isNotEmpty()) k.sumar(a.texto(r.como, 15f, p.ink, 500), 10)
                if (r.gasto > 0) k.sumar(a.texto("Gastaste " + plata(r.gasto), 13f, p.mute, 600), 8)
            }
            k.sumar(a.link(if (r == null) "+ Agregar recuerdo" else "Editar recuerdo") { a.ir(PRecuerdo(a, m.id)) }, 4, WRAP)
            c.sumar(k, 18)
        }

        // Pasos
        val kp = a.tarjeta()
        kp.sumar(a.titulo2("Pasos", if (m.pasos.isEmpty()) null else "${m.pasosHechos()} de ${m.pasos.size}"))
        if (m.pasos.isNotEmpty()) kp.sumar(a.barra(m.pasosHechos().toFloat() / m.pasos.size), 10)
        m.pasos.forEachIndexed { i, ps ->
            val cb = CheckBox(a)
            cb.text = ps.texto
            cb.isChecked = ps.hecho
            cb.setTextColor(if (ps.hecho) p.mute else p.ink)
            cb.textSize = 15f
            cb.typeface = Fuente.de(a, 500)
            if (ps.hecho) cb.paintFlags = cb.paintFlags or android.graphics.Paint.STRIKE_THRU_TEXT_FLAG
            a.tintar(cb)
            cb.minHeight = a.dp(46)
            cb.setOnCheckedChangeListener { _, v -> ps.hecho = v; a.guardar(); a.refrescar() }
            cb.setOnLongClickListener {
                a.elegir(ps.texto, listOf("Cambiar texto", "Subir", "Borrar paso")) { k ->
                    when (k) {
                        0 -> a.pedirTexto("Paso", "", ps.texto) { t -> if (t.isNotEmpty()) { ps.texto = t; a.guardar(); a.refrescar() } }
                        1 -> if (i > 0) { m.pasos.removeAt(i); m.pasos.add(i - 1, ps); a.guardar(); a.refrescar() }
                        else -> { m.pasos.removeAt(i); a.guardar(); a.refrescar() }
                    }
                }
                true
            }
            kp.sumar(cb, if (i == 0) 6 else 0)
        }
        kp.sumar(a.link("+ Agregar paso") {
            a.pedirTexto("Nuevo paso", "Ej: averiguar precios") { t -> if (t.isNotEmpty()) { m.pasos.add(Paso(t)); a.guardar(); a.refrescar() } }
        }, 2, WRAP)
        if (m.pasos.isNotEmpty()) kp.sumar(a.texto("Mantené apretado un paso para editarlo.", 12f, p.mute, 500))
        c.sumar(kp, 18)

        // Ahorro
        val ka = a.tarjeta()
        ka.sumar(a.titulo2("Ahorro"))
        val fa = a.horizontal()
        val c1 = a.vertical()
        c1.sumar(a.texto("Costo", 12f, p.mute, 600))
        c1.sumar(a.texto(if (m.costo > 0) plata(m.costo) else "Tocá para poner", 19f, if (m.costo > 0) p.ink else p.mute, 800), 2)
        c1.setOnClickListener {
            a.pedirTexto("¿Cuánto cuesta?", "En pesos", if (m.costo > 0) m.costo.toString() else "", true) { t -> m.costo = t.toLongOrNull() ?: 0; a.guardar(); a.refrescar() }
        }
        fa.sumar(c1, 0, 0, WRAP, 1f)
        val c2 = a.vertical()
        c2.sumar(a.texto("Ahorrado", 12f, p.mute, 600))
        c2.sumar(a.texto(plata(m.ahorrado), 19f, p.ink, 800), 2)
        fa.sumar(c2, 0, 0, WRAP, 1f, 12)
        ka.sumar(fa, 12)
        if (m.costo > 0) ka.sumar(a.barra(m.ahorrado.toFloat() / m.costo), 12)
        val fb = a.horizontal()
        fb.sumar(a.botonBorde("Sumar ahorro") {
            a.pedirTexto("¿Cuánto sumás?", "En pesos", numerico = true) { t -> val n = t.toLongOrNull() ?: 0; if (n > 0) { m.ahorrado += n; a.guardar(); a.refrescar() } }
        }, 0, 0, WRAP, 1f)
        fb.sumar(a.botonBorde("Sacar") {
            a.pedirTexto("¿Cuánto sacás?", "En pesos", numerico = true) { t -> val n = t.toLongOrNull() ?: 0; if (n > 0) { m.ahorrado = maxOf(0, m.ahorrado - n); a.guardar(); a.refrescar() } }
        }, 0, 0, WRAP, 1f, 8)
        ka.sumar(fb, 12)
        c.sumar(ka, 14)

        // Recordatorio
        val kr = a.tarjeta()
        val fr = a.horizontal()
        val cr = a.vertical()
        cr.sumar(a.texto("Recordatorio", 15f, p.ink, 700))
        val txtAviso = when (m.aviso) {
            "Semanal" -> "Notificación los lunes a las 10"
            "Mensual" -> "Notificación el día 1 de cada mes"
            "Un día" -> "Notificación el ${Fechas.lindo(m.avisoFecha)} a las 10"
            else -> "Apagado"
        }
        cr.sumar(a.texto(txtAviso, 13f, p.mute, 500), 2)
        fr.sumar(cr, 0, 0, WRAP, 1f)
        fr.sumar(a.texto("Cambiar", 14f, p.acc, 700), 0, WRAP)
        kr.sumar(fr)
        kr.setOnClickListener {
            a.elegir("Recordatorio", listOf("Apagado", "Todas las semanas", "Todos los meses", "Un día")) { k ->
                when (k) {
                    0 -> m.aviso = "No"
                    1 -> m.aviso = "Semanal"
                    2 -> m.aviso = "Mensual"
                    else -> { a.elegirFecha(m.avisoFecha) { f -> m.aviso = "Un día"; m.avisoFecha = f; a.guardar(); a.refrescar() }; return@elegir }
                }
                a.guardar(); a.refrescar()
            }
        }
        c.sumar(kr, 14)

        // Nota
        c.sumar(a.texto("Notas", 14f, p.ink, 700), 18)
        val nota = a.campo("Qué llevar, dónde queda, links útiles…", m.nota, lineas = 3)
        nota.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, st: Int, co: Int, af: Int) {}
            override fun onTextChanged(s: CharSequence?, st: Int, be: Int, co: Int) {}
            override fun afterTextChanged(s: Editable?) { m.nota = s?.toString() ?: "" }
        })
        c.sumar(nota, 6)

        if (!m.cumplida) c.sumar(a.botonLleno("Marcar como cumplida") { a.ir(PRecuerdo(a, m.id)) }, 22)
    }
}
