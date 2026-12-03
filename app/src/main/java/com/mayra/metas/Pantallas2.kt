package com.mayra.metas

import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.CheckBox
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

// ---------- Nueva meta / editar ----------

/** edadPre: -2 = sin elegir, -1 = sin edad fija, otro = esa edad */
class PForm(
    a: MainActivity, val id: Long?,
    val edadPre: Int = -2, val catPre: String = "", val tituloPre: String = "", val ideaId: Long = -1
) : Pantalla(a) {

    private var edad: Int = -1
    private var cat: String = ""
    private var aviso = "No"
    private var avisoFecha = ""
    private var fecha = ""
    private var siOSi = false
    private var iniciado = false
    private var tituloTxt = ""
    private var costoTxt = ""
    private val pasosTxt = mutableListOf("", "")

    private fun iniciar() {
        if (iniciado) return
        iniciado = true
        val m = id?.let { Datos.meta(it) }
        if (m != null) {
            edad = m.edad ?: -1; cat = m.categoria; aviso = m.aviso; avisoFecha = m.avisoFecha
            fecha = m.fechaObjetivo; siOSi = m.siOSi; tituloTxt = m.titulo
            costoTxt = if (m.costo > 0) m.costo.toString() else ""
        } else {
            edad = if (edadPre == -2) Datos.edadFoco(a) else edadPre
            cat = catPre.ifEmpty { "Experiencias" }
            tituloTxt = tituloPre
        }
    }

    override fun construir(c: LinearLayout) {
        iniciar()
        val p = Tema.p
        val m = id?.let { Datos.meta(it) }
        a.encabezado(c, if (m == null) "Nueva meta" else "Editar meta")

        c.sumar(a.texto("Meta", 13f, p.ink, 700), 22)
        val titulo = a.campo("Ej: tirarme en paracaídas", tituloTxt)
        titulo.minHeight = a.dp(52)
        titulo.addTextChangedListener(Cambio { tituloTxt = it })
        c.sumar(titulo, 6)

        // Edad
        c.sumar(a.texto("¿A qué edad la querés cumplir?", 13f, p.ink, 700), 20)
        val filaEdad = FilaChips(a)
        val ayuda = a.texto("", 12f, p.mute, 500)
        fun pintarEdades() {
            filaEdad.removeAllViews()
            val foco = Datos.edadFoco(a)
            val ops = (listOf(foco, foco + 1, foco + 2, foco + 3, 30) + (if (edad >= 0) listOf(edad) else emptyList())).distinct().sorted()
            for (e in ops) filaEdad.addView(a.chip("$e", edad == e) { edad = e; pintarEdades() })
            filaEdad.addView(a.chip("Sin edad", edad == -1) { edad = -1; pintarEdades() })
            filaEdad.addView(a.chip("Otra", false) {
                a.pedirTexto("¿Qué edad?", "Ej: 27", numerico = true) { t -> val n = t.toIntOrNull(); if (n != null && n in 1..120) { edad = n; pintarEdades() } }
            })
            ayuda.text = if (edad < 0) "Va a tu lista de cosas para hacer en algún momento." else "A los $edad: del ${Datos.rangoEdad(a, edad).replace(" – ", " al ")}."
        }
        pintarEdades()
        c.sumar(filaEdad, 8)
        c.sumar(ayuda, 6)

        // Categoría
        c.sumar(a.texto("Categoría", 13f, p.ink, 700), 20)
        val filaCat = FilaChips(a)
        val extras = mutableListOf<String>()
        fun pintarCats() {
            filaCat.removeAllViews()
            val todas = (Datos.categorias() + extras + listOf(cat)).distinct()
            for (k in todas) filaCat.addView(a.chip(k, cat == k) { cat = k; pintarCats() })
            filaCat.addView(a.chip("+ Nueva", false) {
                a.pedirTexto("Nueva categoría", "Ej: Familia") { t -> if (t.isNotEmpty()) { extras.add(t); cat = t; pintarCats() } }
            })
        }
        pintarCats()
        c.sumar(filaCat, 8)

        // Pasos (solo al crear)
        if (m == null) {
            c.sumar(a.texto("Pasos (opcional)", 13f, p.ink, 700), 20)
            val cajaPasos = a.vertical()
            fun pintarPasos() {
                cajaPasos.removeAllViews()
                pasosTxt.forEachIndexed { i, t ->
                    val e = a.campo("${i + 1}. " + if (i == 0) "Buscar dónde se hace" else if (i == 1) "Juntar la plata" else "Otro paso", t)
                    e.addTextChangedListener(Cambio { pasosTxt[i] = it })
                    cajaPasos.sumar(e, if (i == 0) 0 else 8)
                }
            }
            pintarPasos()
            c.sumar(cajaPasos, 8)
            c.sumar(a.link("+ Otro paso") { pasosTxt.add(""); pintarPasos() }, 0, WRAP)
        }

        // Costo y fecha
        val fila = a.horizontal()
        fila.gravity = Gravity.TOP
        val c1 = a.vertical()
        c1.sumar(a.texto("Costo", 13f, p.ink, 700))
        val costo = a.campo("$ 0", costoTxt, numerico = true)
        costo.addTextChangedListener(Cambio { costoTxt = it })
        c1.sumar(costo, 6)
        fila.sumar(c1, 0, 0, WRAP, 1f)
        val c2 = a.vertical()
        c2.sumar(a.texto("Fecha objetivo", 13f, p.ink, 700))
        val bf = a.texto(if (fecha.isEmpty()) "Elegir" else Fechas.lindo(fecha), 15f, if (fecha.isEmpty()) p.mute else p.ink, 500)
        bf.background = a.fondo(p.card, 12, p.line)
        bf.relleno(12, 12)
        bf.minHeight = a.dp(48)
        bf.gravity = Gravity.CENTER_VERTICAL
        bf.setOnClickListener {
            a.elegirFecha(fecha) { f -> fecha = f; bf.text = Fechas.lindo(f); bf.setTextColor(p.ink) }
        }
        bf.setOnLongClickListener { fecha = ""; bf.text = "Elegir"; bf.setTextColor(p.mute); true }
        c2.sumar(bf, 6)
        fila.sumar(c2, 0, 0, WRAP, 1f, 10)
        c.sumar(fila, 20)

        // Recordatorio
        c.sumar(a.texto("Recordatorio", 13f, p.ink, 700), 20)
        val filaAv = FilaChips(a)
        val ayudaAv = a.texto("", 12f, p.mute, 500)
        fun pintarAvisos() {
            filaAv.removeAllViews()
            for (o in listOf("No", "Semanal", "Mensual", "Un día")) {
                filaAv.addView(a.chip(o, aviso == o) {
                    if (o == "Un día") a.elegirFecha(avisoFecha) { f -> aviso = o; avisoFecha = f; pintarAvisos() }
                    else { aviso = o; pintarAvisos() }
                })
            }
            ayudaAv.text = when (aviso) {
                "Semanal" -> "Te llega una notificación los lunes a las 10."
                "Mensual" -> "Te llega una notificación el día 1 de cada mes."
                "Un día" -> "Te llega una notificación el ${Fechas.lindo(avisoFecha)} a las 10."
                else -> "Los avisos llegan como notificación, no se cargan en tu calendario."
            }
        }
        pintarAvisos()
        c.sumar(filaAv, 8)
        c.sumar(ayudaAv, 6)

        // Prioridad
        c.sumar(a.texto("Prioridad", 13f, p.ink, 700), 20)
        val filaPr = FilaChips(a)
        fun pintarPrio() {
            filaPr.removeAllViews()
            filaPr.addView(a.chip("Sí o sí", siOSi) { siOSi = true; pintarPrio() })
            filaPr.addView(a.chip("Estaría bueno", !siOSi) { siOSi = false; pintarPrio() })
        }
        pintarPrio()
        c.sumar(filaPr, 8)

        c.sumar(a.botonLleno(if (m == null) "Guardar meta" else "Guardar cambios") { guardar() }, 28)
    }

    private fun guardar() {
        val t = tituloTxt.trim()
        if (t.isEmpty()) { a.aviso("Escribí la meta"); return }
        val e: Int? = if (edad < 0) null else edad
        val existente = id?.let { Datos.meta(it) }
        val m = existente ?: Meta(Datos.nuevoId(), t, cat, e).also { Datos.metas.add(it) }
        m.titulo = t; m.categoria = cat; m.edad = e; m.siOSi = siOSi
        m.aviso = aviso; m.avisoFecha = avisoFecha; m.fechaObjetivo = fecha
        m.costo = costoTxt.toLongOrNull() ?: 0
        if (existente == null) pasosTxt.map { it.trim() }.filter { it.isNotEmpty() }.forEach { m.pasos.add(Paso(it)) }
        if (ideaId > 0) Datos.ideas.removeAll { it.id == ideaId }
        a.guardar()
        a.aviso(if (existente == null) "Meta guardada" else "Cambios guardados")
        a.volver()
    }
}

class Cambio(val f: (String) -> Unit) : android.text.TextWatcher {
    override fun beforeTextChanged(s: CharSequence?, st: Int, co: Int, af: Int) {}
    override fun onTextChanged(s: CharSequence?, st: Int, be: Int, co: Int) {}
    override fun afterTextChanged(s: android.text.Editable?) { f(s?.toString() ?: "") }
}

// ---------- Recuerdo al cumplir ----------

class PRecuerdo(a: MainActivity, val id: Long) : Pantalla(a) {
    private var r: Recuerdo? = null

    override fun construir(c: LinearLayout) {
        val p = Tema.p
        val m = Datos.meta(id)
        if (m == null) { c.post { a.volver() }; return }
        if (r == null) {
            val v = m.recuerdo
            r = if (v != null) Recuerdo(v.fecha, v.gasto, v.como, v.lugar, v.sentimiento, v.fotos.toMutableList()) else Recuerdo(Fechas.hoy(), m.ahorrado)
        }
        val rec = r!!

        val top = a.horizontal()
        top.sumar(View(a), 0, 0, 1, 1f)
        top.sumar(a.botonIcono(R.drawable.ic_cerrar, "Cerrar") { a.volver() }, 0, a.dp(44), a.dp(44))
        c.sumar(top)

        val ok = FrameLayout(a)
        ok.background = a.fondo(p.acc, 99)
        ok.addView(a.icono(R.drawable.ic_check, p.onAcc, 22), FrameLayout.LayoutParams(a.dp(22), a.dp(22), Gravity.CENTER))
        c.sumar(ok, 4, a.dp(46), a.dp(46))
        c.sumar(a.texto("Meta cumplida", 13f, p.acc, 700), 12)
        c.sumar(a.texto(m.titulo, 28f, p.ink, 800), 4)
        c.sumar(a.texto("Guardá cómo fue para tenerlo en tu línea de vida.", 15f, p.mute, 500), 6)

        // Fotos
        val cajaFotos = a.vertical()
        fun pintarFotos() {
            cajaFotos.removeAllViews()
            if (rec.fotos.isEmpty()) {
                val b = a.vertical()
                b.gravity = Gravity.CENTER
                b.background = a.fondo(p.card, 16, p.mute, 1, true)
                b.sumar(a.icono(R.drawable.ic_foto, p.ink, 28), 0, a.dp(28), a.dp(28))
                b.sumar(a.texto("Agregar fotos", 14f, p.ink, 700), 8, WRAP)
                b.setOnClickListener { a.elegirFotos(true) { l -> rec.fotos.addAll(l); pintarFotos() } }
                cajaFotos.sumar(b, 0, MATCH, a.dp(170))
            } else {
                val grilla = FilaChips(a)
                val lado = (a.resources.displayMetrics.widthPixels - a.dp(40) - a.dp(16)) / 3
                for (u in rec.fotos) {
                    val iv = ImageView(a)
                    Imagen.cargar(a, u, 400)?.let { iv.setImageBitmap(it) }
                    iv.scaleType = ImageView.ScaleType.CENTER_CROP
                    iv.clipToOutline = true
                    iv.background = a.fondo(p.line, 10)
                    iv.layoutParams = android.view.ViewGroup.LayoutParams(lado, lado)
                    iv.setOnClickListener { a.confirmar("¿Quitar foto?", "La foto sigue en tu galería.", "Quitar") { rec.fotos.remove(u); pintarFotos() } }
                    grilla.addView(iv)
                }
                val mas = a.vertical()
                mas.gravity = Gravity.CENTER
                mas.background = a.fondo(p.card, 10, p.mute, 1, true)
                mas.layoutParams = android.view.ViewGroup.LayoutParams(lado, lado)
                mas.addView(a.icono(R.drawable.ic_mas, p.ink, 24))
                mas.contentDescription = "Agregar fotos"
                mas.setOnClickListener { a.elegirFotos(true) { l -> rec.fotos.addAll(l); pintarFotos() } }
                grilla.addView(mas)
                cajaFotos.sumar(grilla)
            }
        }
        pintarFotos()
        c.sumar(cajaFotos, 20)

        val fila = a.horizontal()
        fila.gravity = Gravity.TOP
        val c1 = a.vertical()
        c1.sumar(a.texto("Fecha", 13f, p.ink, 700))
        val bf = a.texto(Fechas.lindo(rec.fecha), 15f, p.ink, 500)
        bf.background = a.fondo(p.card, 12, p.line)
        bf.relleno(12, 12)
        bf.minHeight = a.dp(48)
        bf.gravity = Gravity.CENTER_VERTICAL
        bf.setOnClickListener { a.elegirFecha(rec.fecha) { f -> rec.fecha = f; bf.text = Fechas.lindo(f) } }
        c1.sumar(bf, 6)
        fila.sumar(c1, 0, 0, WRAP, 1f)
        val c2 = a.vertical()
        c2.sumar(a.texto("Gasto final", 13f, p.ink, 700))
        val gasto = a.campo("$ 0", if (rec.gasto > 0) rec.gasto.toString() else "", numerico = true)
        gasto.addTextChangedListener(Cambio { rec.gasto = it.toLongOrNull() ?: 0 })
        c2.sumar(gasto, 6)
        fila.sumar(c2, 0, 0, WRAP, 1f, 10)
        c.sumar(fila, 18)

        c.sumar(a.texto("¿Cómo fue?", 13f, p.ink, 700), 18)
        val como = a.campo("Escribí lo que quieras recordar…", rec.como, lineas = 4)
        como.addTextChangedListener(Cambio { rec.como = it })
        c.sumar(como, 6)

        c.sumar(a.texto("Lugar (opcional)", 13f, p.ink, 700), 18)
        val lugar = a.campo("Dónde pasó", rec.lugar)
        lugar.addTextChangedListener(Cambio { rec.lugar = it })
        c.sumar(lugar, 6)

        c.sumar(a.texto("¿Cómo te sentiste?", 13f, p.ink, 700), 18)
        val fs = FilaChips(a)
        fun pintarSent() {
            fs.removeAllViews()
            for (s in listOf("Orgullosa", "Aliviada", "Feliz", "Emocionada", "Tranquila")) {
                fs.addView(a.chip(s, rec.sentimiento == s) { rec.sentimiento = if (rec.sentimiento == s) "" else s; pintarSent() })
            }
        }
        pintarSent()
        c.sumar(fs, 8)

        c.sumar(a.botonLleno("Guardar recuerdo") {
            m.recuerdo = rec
            val primera = !m.cumplida
            m.cumplida = true
            m.semana = false
            a.guardar()
            a.aviso(if (primera) "¡Meta cumplida!" else "Recuerdo guardado")
            a.volver()
        }, 26)
        if (!m.cumplida) {
            val ahora = a.link("Solo marcarla, sin recuerdo") {
                m.cumplida = true; m.semana = false
                if (m.recuerdo == null) m.recuerdo = Recuerdo(Fechas.hoy())
                a.guardar(); a.volver()
            }
            ahora.gravity = Gravity.CENTER
            ahora.setTextColor(p.mute)
            c.sumar(ahora, 6)
        }
    }
}

// ---------- Línea de vida ----------

class PLinea(a: MainActivity) : Pantalla(a) {
    override val tab = 1

    override fun construir(c: LinearLayout) {
        val p = Tema.p
        c.sumar(a.texto("Línea de vida", 28f, p.ink, 800))
        c.sumar(a.texto("Todo lo que fuiste cumpliendo, edad por edad.", 14f, p.mute, 500), 4)
        val nac = Datos.nacimiento(a)
        val cumplidas = Datos.metas.filter { it.cumplida }
        val porEdad = cumplidas.groupBy { m -> Fechas.cal(m.recuerdo?.fecha ?: "")?.let { Fechas.edadEn(nac, it) } ?: Datos.edadActual(a) }
        val inicio = Ajustes.inicio(a)
        val edadInicio = Fechas.cal(inicio)?.let { Fechas.edadEn(nac, it) } ?: Datos.edadActual(a)
        val edades = (porEdad.keys + edadInicio).distinct().sortedDescending()

        val cont = a.vertical()
        edades.forEachIndexed { idx, e ->
            val ms = (porEdad[e] ?: emptyList()).sortedByDescending { it.recuerdo?.fecha ?: "" }
            val fila = a.horizontal()
            fila.gravity = Gravity.TOP
            val izq = a.vertical()
            izq.gravity = Gravity.CENTER_HORIZONTAL
            val punto = View(a)
            punto.background = if (ms.isNotEmpty()) a.fondo(p.acc, 99, p.soft, 3) else a.fondo(p.bg, 99, p.mute, 2)
            izq.sumar(punto, 4, a.dp(14), a.dp(14))
            if (idx < edades.size - 1) { val ln = View(a); ln.setBackgroundColor(p.line); izq.sumar(ln, 4, a.dp(2), 0, 1f) }
            fila.sumar(izq, 0, a.dp(14), MATCH)
            val der = a.vertical()
            der.setPadding(0, 0, 0, a.dp(24))
            val tf = a.horizontal()
            tf.sumar(a.texto("$e años", 18f, p.ink, 800), 0, 0, WRAP, 1f)
            if (ms.isNotEmpty()) tf.sumar(a.texto(if (ms.size == 1) "1 cumplida" else "${ms.size} cumplidas", 12f, p.mute, 600), 0, WRAP)
            der.sumar(tf)
            for (m in ms) der.sumar(tarjetaRecuerdo(m), 10)
            if (e == edadInicio) der.sumar(a.texto("${Fechas.lindo(inicio)} · Empezaste tu lista de metas.", 14f, p.mute, 500), 8)
            fila.sumar(der, 0, 0, WRAP, 1f, 14)
            cont.sumar(fila)
        }
        c.sumar(cont, 24)
        if (cumplidas.isEmpty()) c.sumar(a.texto("Cuando cumplas tu primera meta, aparece acá con sus fotos.", 14f, p.mute, 500), 4)
    }

    private fun tarjetaRecuerdo(m: Meta): View {
        val p = Tema.p
        val k = a.vertical()
        k.background = a.fondo(p.card, 14, p.line)
        k.clipToOutline = true
        val r = m.recuerdo
        val foto = r?.fotos?.firstOrNull()?.let { Imagen.cargar(a, it, 700) }
        if (foto != null) {
            val iv = ImageView(a)
            iv.setImageBitmap(foto)
            iv.scaleType = ImageView.ScaleType.CENTER_CROP
            k.sumar(iv, 0, MATCH, a.dp(160))
        }
        val t = a.vertical()
        t.relleno(14, 12)
        val datos = listOfNotNull(r?.fecha?.let { Fechas.lindo(it) }, r?.lugar?.ifEmpty { null }).joinToString(" · ")
        if (datos.isNotEmpty()) t.sumar(a.texto(datos, 12f, p.mute, 600))
        t.sumar(a.texto(m.titulo, 16f, p.ink, 800), 2)
        if (!r?.como.isNullOrEmpty()) {
            val tv = a.texto(r!!.como, 13f, p.mute, 500)
            tv.maxLines = 3
            tv.ellipsize = android.text.TextUtils.TruncateAt.END
            t.sumar(tv, 4)
        }
        k.sumar(t)
        k.setOnClickListener { a.ir(PDetalle(a, m.id)) }
        return k
    }
}

// ---------- Ideas ----------

class PIdeas(a: MainActivity) : Pantalla(a) {
    override val tab = 3
    private var filtro = "Todas"
    private var borrador = ""

    override fun construir(c: LinearLayout) {
        val p = Tema.p
        c.sumar(a.texto("Ideas", 28f, p.ink, 800))
        c.sumar(a.texto("Cosas que viste y todavía no son meta.", 14f, p.mute, 500), 4)

        val fila = a.horizontal()
        val e = a.campo("Pegá un link o escribí una idea", borrador)
        e.addTextChangedListener(Cambio { borrador = it })
        fila.sumar(e, 0, 0, WRAP, 1f)
        val b = FrameLayout(a)
        b.background = a.fondo(p.acc, 12)
        b.contentDescription = "Guardar idea"
        b.addView(a.icono(R.drawable.ic_mas, p.onAcc, 20), FrameLayout.LayoutParams(a.dp(20), a.dp(20), Gravity.CENTER))
        b.setOnClickListener {
            val t = borrador.trim()
            if (t.isNotEmpty()) {
                Datos.ideas.add(0, Idea(Datos.nuevoId(), t, if (filtro == "Todas") "Otras" else filtro, Fechas.hoy()))
                borrador = ""
                a.guardar(); a.refrescar()
            }
        }
        fila.sumar(b, 0, a.dp(48), a.dp(48), 0f, 8)
        c.sumar(fila, 16)

        val chips = FilaChips(a)
        for (f in listOf("Todas", "Lugares", "Eventos", "Cosas", "Otras")) chips.addView(a.chip(f, filtro == f) { filtro = f; a.refrescar() })
        c.sumar(chips, 14)

        val lista = Datos.ideas.filter { filtro == "Todas" || it.tipo == filtro }
        if (lista.isEmpty()) {
            c.sumar(a.texto("Todavía no hay ideas acá. Desde Instagram o TikTok tocá Compartir y elegí “Guardar como idea”.", 14f, p.mute, 500), 20)
            return
        }
        for (i in lista) {
            val k = a.tarjeta(14)
            k.sumar(a.texto(i.texto, 15f, p.ink, 700))
            k.sumar(a.texto("${i.tipo} · ${Fechas.lindo(i.fecha)}", 12f, p.mute, 600), 4)
            val acciones = a.horizontal()
            val url = Regex("https?://\\S+").find(i.texto)?.value
            if (url != null) acciones.sumar(a.link("Abrir") {
                try { a.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))) } catch (ex: Exception) { }
            }, 0, WRAP, WRAP, 0f, 0)
            acciones.sumar(a.link("Pasar a meta") {
                val titulo = i.texto.replace(Regex("https?://\\S+"), "").trim().lines().firstOrNull()?.take(80).orEmpty()
                a.ir(PForm(a, null, tituloPre = titulo, ideaId = i.id))
            }, 0, WRAP, WRAP, 0f, if (url != null) 18 else 0)
            acciones.sumar(a.link("Tipo") {
                val tipos = listOf("Lugares", "Eventos", "Cosas", "Otras")
                a.elegir("Tipo de idea", tipos) { n -> i.tipo = tipos[n]; a.guardar(); a.refrescar() }
            }, 0, WRAP, WRAP, 0f, 18)
            val borrar = a.link("Borrar") { a.confirmar("¿Borrar idea?", i.texto.take(80), "Borrar") { Datos.ideas.remove(i); a.guardar(); a.refrescar() } }
            borrar.setTextColor(p.mute)
            acciones.sumar(borrar, 0, WRAP, WRAP, 0f, 18)
            k.sumar(acciones, 2)
            c.sumar(k, 10)
        }
    }
}

// ---------- Ahorro ----------

class PAhorro(a: MainActivity) : Pantalla(a) {
    override val tab = 4

    override fun construir(c: LinearLayout) {
        val p = Tema.p
        c.sumar(a.texto("Ahorro", 28f, p.ink, 800))
        c.sumar(a.texto("Lo que vas juntando para cada meta.", 14f, p.mute, 500), 4)
        val conPlata = Datos.metas.filter { !it.cumplida && (it.costo > 0 || it.ahorrado > 0) }
        val total = conPlata.sumOf { it.ahorrado }
        val falta = conPlata.sumOf { maxOf(0L, it.costo - it.ahorrado) }
        val d = a.vertical()
        d.background = a.fondo(p.dark, 16)
        d.relleno(20)
        d.sumar(a.texto("Ahorrado en total", 13f, p.darkMute, 600))
        d.sumar(a.texto(plata(total), 34f, Color.WHITE, 800), 6)
        d.sumar(a.texto("Te falta " + plata(falta) + " para todas", 14f, p.darkMute, 500), 4)
        c.sumar(d, 18)
        if (conPlata.isEmpty()) {
            c.sumar(a.texto("Entrá a una meta y poné cuánto cuesta para empezar a juntar.", 14f, p.mute, 500), 20)
            return
        }
        for (m in conPlata.sortedByDescending { if (it.costo > 0) it.ahorrado.toFloat() / it.costo else 0f }) {
            val k = a.tarjeta(14)
            val f = a.horizontal()
            f.sumar(a.texto(m.titulo, 15f, p.ink, 700), 0, 0, WRAP, 1f)
            if (m.costo > 0) f.sumar(a.texto("${(m.ahorrado * 100 / m.costo).coerceAtMost(100L)}%", 13f, p.acc, 800), 0, WRAP)
            k.sumar(f)
            k.sumar(a.texto(plata(m.ahorrado) + if (m.costo > 0) " de " + plata(m.costo) else "", 13f, p.mute, 600), 4)
            if (m.costo > 0) k.sumar(a.barra(m.ahorrado.toFloat() / m.costo), 10)
            k.setOnClickListener { a.ir(PDetalle(a, m.id)) }
            c.sumar(k, 10)
        }
    }
}

// ---------- Ajustes ----------

class PAjustes(a: MainActivity) : Pantalla(a) {
    override fun construir(c: LinearLayout) {
        val p = Tema.p
        a.encabezado(c, "Ajustes")

        c.sumar(a.texto("Apariencia", 20f, p.ink, 800), 24)

        // Vista previa
        val prev = a.vertical()
        prev.background = a.fondo(Color.TRANSPARENT, 18, p.line, 1, true)
        prev.relleno(14)
        prev.sumar(a.texto("Vista previa", 12f, p.mute, 600))
        val k = a.tarjeta(12)
        k.sumar(a.texto("META DE LA SEMANA", 11f, p.acc, 800))
        k.sumar(a.texto(Datos.metaSemana()?.titulo ?: "Tu próxima meta", 16f, p.ink, 800), 4)
        prev.sumar(k, 8)
        val d = a.vertical()
        d.background = a.fondo(p.dark, 12)
        d.relleno(14)
        d.sumar(a.texto("Metas para tus ${Datos.edadFoco(a)}", 12f, p.darkMute, 600))
        d.sumar(a.barra(0.2f, p.soft, p.trk), 10)
        prev.sumar(d, 8)
        val bt = a.botonLleno("Marcar como cumplida") {}
        prev.sumar(bt, 8)
        c.sumar(prev, 12)

        c.sumar(a.texto("Tema", 15f, p.ink, 800), 20)
        val actual = Ajustes.tema(a)
        val propio = Ajustes.propio(a)
        for (n in Tema.nombres) {
            val b = Tema.base(n)
            val on = n == actual && propio == 0
            val fila = a.horizontal()
            fila.background = if (on) a.fondo(p.card, 12, p.acc, 2) else a.fondo(p.card, 12, p.line)
            fila.relleno(14, 0)
            fila.minimumHeight = a.dp(52)
            for ((i, colr) in listOf(b.bg, b.dark, b.acc).withIndex()) {
                val s = View(a); s.background = a.fondo(colr, 99, col("#22000000"))
                fila.sumar(s, 0, a.dp(18), a.dp(18), 0f, if (i == 0) 0 else 4)
            }
            fila.sumar(a.texto(n, 15f, p.ink, 700), 0, 0, WRAP, 1f, 12)
            if (on) fila.sumar(a.texto("Activo", 13f, p.acc, 700), 0, WRAP)
            fila.setOnClickListener { Ajustes.poner(a, "tema", n); Ajustes.poner(a, "propio", 0); a.retemar() }
            c.sumar(fila, 8)
        }

        c.sumar(a.texto("Modo", 15f, p.ink, 800), 20)
        val modos = FilaChips(a)
        for (m in listOf("Claro", "Oscuro", "Automático")) modos.addView(a.chip(m, Ajustes.modo(a) == m) { Ajustes.poner(a, "modo", m); a.retemar() })
        c.sumar(modos, 8)

        c.sumar(a.texto("Color propio", 15f, p.ink, 800), 20)
        c.sumar(a.texto("¿Ninguno te convence? Elegí un color de acento y la app arma el resto.", 13f, p.mute, 500), 4)
        val prop = FilaChips(a)
        for ((hex, nombre) in Tema.propios) {
            val colr = col(hex)
            val s = View(a)
            s.background = a.fondo(colr, 99, if (propio == colr) p.ink else p.line, if (propio == colr) 3 else 1)
            s.layoutParams = android.view.ViewGroup.LayoutParams(a.dp(44), a.dp(44))
            s.contentDescription = nombre
            s.setOnClickListener { Ajustes.poner(a, "propio", colr); a.retemar() }
            prop.addView(s)
        }
        if (propio != 0) prop.addView(a.chip("Quitar", false) { Ajustes.poner(a, "propio", 0); a.retemar() })
        c.sumar(prop, 10)

        val sorpresa = CheckBox(a)
        sorpresa.text = "Cambiar de tema solo cada mes (sorpresa el día 1)"
        sorpresa.setTextColor(p.ink)
        sorpresa.textSize = 15f
        sorpresa.typeface = Fuente.de(a, 600)
        sorpresa.isChecked = Ajustes.sorpresa(a)
        a.tintar(sorpresa)
        sorpresa.minHeight = a.dp(48)
        sorpresa.setOnCheckedChangeListener { _, v ->
            Ajustes.poner(a, "sorpresa", v)
            if (v) {
                val mes = java.util.Calendar.getInstance().let { it.get(java.util.Calendar.YEAR) * 12 + it.get(java.util.Calendar.MONTH) }
                Ajustes.poner(a, "mesSorpresa", mes)
            }
        }
        c.sumar(sorpresa, 16)

        // Cumpleaños
        c.sumar(a.texto("Tu cumpleaños", 20f, p.ink, 800), 30)
        val fc = a.tarjeta(14)
        val ff = a.horizontal()
        ff.sumar(a.texto(Fechas.lindo(Ajustes.nacimiento(a)), 15f, p.ink, 700), 0, 0, WRAP, 1f)
        ff.sumar(a.texto("Cambiar", 14f, p.acc, 700), 0, WRAP)
        fc.sumar(ff)
        fc.sumar(a.texto("Con esto la app calcula tu edad y arma la línea de tiempo.", 12f, p.mute, 500), 4)
        fc.setOnClickListener { a.elegirFecha(Ajustes.nacimiento(a)) { f -> Ajustes.poner(a, "nacimiento", f); a.refrescar() } }
        c.sumar(fc, 10)

        val pasadas = Datos.metas.mapNotNull { it.edad }.filter { it < Datos.edadActual(a) }.distinct().sorted()
        for (e in pasadas) c.sumar(a.link("Ver el repaso de tus $e") { a.ir(PRepaso(a, e)) }, 2, WRAP)

        // Copia de seguridad
        c.sumar(a.texto("Copia de seguridad", 20f, p.ink, 800), 30)
        c.sumar(a.texto("Guardá un archivo con todas tus metas, hábitos e ideas para no perderlas si cambiás de celu. Las fotos quedan en tu galería.", 13f, p.mute, 500), 6)
        val fb = a.horizontal()
        fb.sumar(a.botonBorde("Exportar") { a.exportar() }, 0, 0, WRAP, 1f)
        fb.sumar(a.botonBorde("Importar") { a.importar() }, 0, 0, WRAP, 1f, 8)
        c.sumar(fb, 12)

        c.sumar(a.texto("Mis metas · versión 1.0", 12f, p.mute, 500), 30)
    }
}

// ---------- Repaso del cumpleaños ----------

class PRepaso(a: MainActivity, val edad: Int) : Pantalla(a) {
    private val pasar = mutableSetOf<Long>()
    private val sumar = mutableSetOf<Long>()
    private var iniciado = false

    override fun construir(c: LinearLayout) {
        val p = Tema.p
        val metas = Datos.metas.filter { it.edad == edad }
        val pend = metas.filter { !it.cumplida }
        val hechas = metas.filter { it.cumplida }
        val sinEdad = Datos.metas.filter { it.edad == null && !it.cumplida }
        if (!iniciado) { iniciado = true; pasar.addAll(pend.map { it.id }) }
        val siguiente = edad + 1

        val top = a.horizontal()
        top.sumar(a.botonIcono(R.drawable.ic_volver, "Volver") { a.volver() }, 0, a.dp(44), a.dp(44))
        c.sumar(top)

        val d = a.vertical()
        d.background = a.fondo(p.dark, 18)
        d.relleno(20)
        d.sumar(a.texto("Repaso de tus $edad", 13f, p.darkMute, 600))
        d.sumar(a.texto("¡Feliz cumple!", 28f, Color.WHITE, 800), 4)
        d.sumar(a.texto("Así te fue con tus metas de los $edad.", 15f, p.darkMute, 500), 4)
        val st = a.horizontal()
        val recuerdos = hechas.count { (it.recuerdo?.fotos?.isNotEmpty() == true) || (it.recuerdo?.como?.isNotEmpty() == true) }
        val ahorro = metas.sumOf { it.ahorrado }
        for ((i, par) in listOf("${hechas.size} de ${metas.size}" to "Cumplidas", "$recuerdos" to "Recuerdos", plata(ahorro) to "Ahorrado").withIndex()) {
            val b = a.vertical()
            b.background = a.fondo(p.trk, 12)
            b.relleno(10)
            b.sumar(a.texto(par.first, 16f, Color.WHITE, 800))
            b.sumar(a.texto(par.second, 12f, p.darkMute, 500), 2)
            st.sumar(b, 0, 0, WRAP, 1f, if (i == 0) 0 else 8)
        }
        d.sumar(st, 16)
        c.sumar(d, 12)

        val fotos = hechas.flatMap { it.recuerdo?.fotos ?: emptyList() }.take(6)
        if (fotos.isNotEmpty()) {
            c.sumar(a.titulo2("Lo que lograste"), 22)
            val g = FilaChips(a)
            val lado = (a.resources.displayMetrics.widthPixels - a.dp(40) - a.dp(16)) / 3
            for (u in fotos) {
                val iv = ImageView(a)
                Imagen.cargar(a, u, 400)?.let { iv.setImageBitmap(it) }
                iv.scaleType = ImageView.ScaleType.CENTER_CROP
                iv.clipToOutline = true
                iv.background = a.fondo(p.line, 10)
                iv.layoutParams = android.view.ViewGroup.LayoutParams(lado, lado)
                g.addView(iv)
            }
            c.sumar(g, 10)
        } else if (hechas.isNotEmpty()) {
            c.sumar(a.titulo2("Lo que lograste"), 22)
            c.sumar(a.texto(hechas.joinToString(" · ") { it.titulo }, 14f, p.mute, 500), 6)
        }

        if (pend.isNotEmpty()) {
            c.sumar(a.titulo2("Quedaron pendientes"), 22)
            c.sumar(a.texto("Elegí cuáles pasan a tus $siguiente.", 13f, p.mute, 500), 2)
            val k = a.tarjeta(10)
            for (m in pend) {
                val cb = CheckBox(a)
                cb.text = m.titulo
                cb.setTextColor(p.ink)
                cb.textSize = 15f
                cb.typeface = Fuente.de(a, 500)
                cb.isChecked = m.id in pasar
                a.tintar(cb)
                cb.minHeight = a.dp(46)
                cb.setOnCheckedChangeListener { _, v -> if (v) pasar.add(m.id) else pasar.remove(m.id) }
                k.sumar(cb)
            }
            c.sumar(k, 10)
        }

        if (sinEdad.isNotEmpty()) {
            c.sumar(a.titulo2("Sumá de tu lista sin edad"), 22)
            c.sumar(a.texto("¿Este es el año?", 13f, p.mute, 500), 2)
            val ch = FilaChips(a)
            for (m in sinEdad) ch.addView(a.chip(m.titulo, m.id in sumar) {
                if (m.id in sumar) sumar.remove(m.id) else sumar.add(m.id); a.refrescar()
            })
            c.sumar(ch, 10)
        }

        c.sumar(a.botonLleno("Empezar mis $siguiente") {
            Datos.metas.forEach { m -> if (m.id in pasar || m.id in sumar) m.edad = siguiente }
            Ajustes.poner(a, "ultimoRepaso", maxOf(Ajustes.ultimoRepaso(a), Datos.edadActual(a)))
            a.guardar()
            a.aviso("¡A por tus $siguiente!")
            a.irTab(0)
        }, 26)
    }
}
