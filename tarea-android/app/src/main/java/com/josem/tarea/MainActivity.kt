package com.josem.tarea

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.text.InputFilter
import android.text.InputType
import android.view.Gravity
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {

    private val BG = Color.parseColor("#0D0D0F")
    private val CAMPO = Color.parseColor("#1A1A1E")
    private val CHIP = Color.parseColor("#202025")
    private val BORDE = Color.parseColor("#2A2A31")
    private val FG = Color.parseColor("#F4F4F6")
    private val MUTED = Color.parseColor("#8B8B96")
    private val ACENTO = Color.parseColor("#8B7CFF")
    private val ERROR = Color.parseColor("#FF6B7A")

    private var unidadHoras = false

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun redondeado(fill: Int, radio: Int, borde: Int? = null) = GradientDrawable().apply {
        setColor(fill)
        cornerRadius = dp(radio).toFloat()
        if (borde != null) setStroke(dp(1), borde)
    }

    private fun lp(w: Int = WRAP_CONTENT, h: Int = WRAP_CONTENT, top: Int = 0, left: Int = 0) =
        LinearLayout.LayoutParams(w, h).apply { setMargins(dp(left), dp(top), 0, 0) }

    private fun texto(t: String, sp: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = t; textSize = sp; setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }

    private fun campo(sp: Float, centrado: Boolean, tipo: Int, maxLen: Int? = null) = EditText(this).apply {
        textSize = sp
        setTextColor(FG)
        background = redondeado(CAMPO, 12, BORDE)
        setPadding(dp(14), dp(12), dp(14), dp(12))
        gravity = if (centrado) Gravity.CENTER else Gravity.START or Gravity.CENTER_VERTICAL
        setSingleLine()
        inputType = tipo
        if (maxLen != null) filters = arrayOf(InputFilter.LengthFilter(maxLen))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = BG
        window.navigationBarColor = BG
        Avisos.crearCanal(this)
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)

        val cont = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(48), dp(24), dp(24))
        }
        setContentView(ScrollView(this).apply {
            setBackgroundColor(BG); isFillViewport = true; addView(cont)
        })

        fun etiqueta(t: String, arriba: Int) =
            cont.addView(texto(t.uppercase(), 11f, MUTED, true), lp(top = arriba))

        // ----- Cabecera -----
        cont.addView(texto("Nueva tarea", 26f, FG, true))
        cont.addView(texto("Notificación en el móvil, sin conexión", 14f, MUTED), lp(top = 2))

        // ----- Tiempo -----
        etiqueta("Avisarme dentro de", 28)
        val fila = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        cont.addView(fila, lp(MATCH_PARENT, top = 8))

        val valor = campo(22f, true, InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
        fila.addView(valor, LinearLayout.LayoutParams(dp(96), WRAP_CONTENT))

        val pills = mutableMapOf<String, TextView>()
        fun elegirUnidad(horas: Boolean) {
            unidadHoras = horas
            for ((n, w) in pills) {
                val act = (n == "Horas") == horas
                w.background = redondeado(if (act) ACENTO else CHIP, 12)
                w.setTextColor(if (act) Color.WHITE else MUTED)
            }
        }
        for (n in listOf("Minutos", "Horas")) {
            val p = texto(n, 14f, MUTED, true).apply { setPadding(dp(16), dp(14), dp(16), dp(14)) }
            p.setOnClickListener { elegirUnidad(n == "Horas") }
            pills[n] = p
            fila.addView(p, lp(left = 8))
        }
        elegirUnidad(false)

        val rapidos = LinearLayout(this)
        cont.addView(rapidos, lp(top = 12))
        for (m in listOf(15, 30, 45, 60)) {
            val c = texto("$m min", 13f, FG).apply {
                background = redondeado(CHIP, 10)
                setPadding(dp(12), dp(8), dp(12), dp(8))
                setOnClickListener { valor.setText(m.toString()); elegirUnidad(false) }
            }
            rapidos.addView(c, lp(left = if (m == 15) 0 else 6))
        }

        // ----- Reloj -----
        etiqueta("O a una hora exacta", 28)
        val reloj = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        cont.addView(reloj, lp(top = 8))
        val hh = campo(24f, true, InputType.TYPE_CLASS_NUMBER, 2)
        val mm = campo(24f, true, InputType.TYPE_CLASS_NUMBER, 2)
        reloj.addView(hh, LinearLayout.LayoutParams(dp(72), WRAP_CONTENT))
        reloj.addView(texto(":", 24f, MUTED, true), lp(left = 8))
        reloj.addView(mm, lp(left = 8).apply { width = dp(72) })
        val borrar = texto("Borrar", 13f, MUTED).apply {
            paint.isUnderlineText = true
            setPadding(dp(8), dp(8), dp(8), dp(8))
            setOnClickListener { hh.setText(""); mm.setText("") }
        }
        reloj.addView(borrar, lp(left = 12))

        // ----- Concepto -----
        etiqueta("Concepto (opcional)", 28)
        val concepto = campo(16f, false, InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES)
        concepto.imeOptions = EditorInfo.IME_ACTION_DONE
        cont.addView(concepto, lp(MATCH_PARENT, top = 8))

        // ----- Aviso + botón -----
        val aviso = texto("", 13f, ERROR)
        cont.addView(aviso, lp(top = 12))

        fun aceptar() {
            val momento = try {
                calcular(valor.text.toString(), unidadHoras, hh.text.toString(), mm.text.toString())
            } catch (e: NumberFormatException) {
                aviso.text = "Revisa los números."; return
            } catch (e: IllegalArgumentException) {
                aviso.text = e.message; return
            }
            val titulo = concepto.text.toString().trim().ifEmpty { "Tarea pendiente" }
            Avisos.programar(this, momento, titulo)
            val hora = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(momento))
            Toast.makeText(this, "Aviso programado para las $hora", Toast.LENGTH_LONG).show()
            finish()
        }

        concepto.setOnEditorActionListener { _, id, _ ->
            if (id == EditorInfo.IME_ACTION_DONE) { aceptar(); true } else false
        }

        val crear = texto("Crear tarea", 17f, Color.WHITE, true).apply {
            gravity = Gravity.CENTER
            background = redondeado(ACENTO, 14)
            setPadding(0, dp(16), 0, dp(16))
            setOnClickListener { aceptar() }
        }
        cont.addView(crear, lp(MATCH_PARENT, top = 10))
    }

    private fun calcular(valor: String, horas: Boolean, hh: String, mm: String): Long {
        val ahora = LocalDateTime.now()
        if (hh.isNotBlank() || mm.isNotBlank()) {
            val h = hh.ifBlank { "0" }.toInt()
            val m = mm.ifBlank { "0" }.toInt()
            if (h !in 0..23 || m !in 0..59) throw IllegalArgumentException("La hora debe estar entre 00:00 y 23:59.")
            var objetivo = ahora.withHour(h).withMinute(m).withSecond(0).withNano(0)
            if (!objetivo.isAfter(ahora)) objetivo = objetivo.plusDays(1) // si ya pasó hoy, mañana
            return objetivo.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        }
        if (valor.isNotBlank()) {
            val n = valor.replace(',', '.').trim().toDouble()
            if (n <= 0) throw IllegalArgumentException("Escribe un número mayor que 0.")
            return System.currentTimeMillis() + (n * (if (horas) 3_600_000 else 60_000)).toLong()
        }
        return System.currentTimeMillis() + 2000 // sin nada: aviso casi instantáneo
    }
}
