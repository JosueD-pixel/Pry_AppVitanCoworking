package com.example.pry_appvitancoworking.Vista

import android.app.DatePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.PagerSnapHelper
import androidx.recyclerview.widget.RecyclerView
import com.example.pry_appvitancoworking.Adaptador.Cls_GaleriaAdaptador
import com.example.pry_appvitancoworking.Adaptador.Cls_HorasAdaptador
import com.example.pry_appvitancoworking.Modelo.DetalleSalaResponse.dataDetalleSala
import com.example.pry_appvitancoworking.Modelo.HorariosResponse.dataHora
import com.example.pry_appvitancoworking.Modelo.Cls_ModeloReservar.dataResumenReserva
import com.example.pry_appvitancoworking.Presentador.Cls_DetalleSalaPresentador
import com.example.pry_appvitancoworking.R
import com.example.pry_appvitancoworking.Redes.RetrofitCliente
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.progressindicator.CircularProgressIndicator
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.card.MaterialCardView

//C02 Detalle de la sala y horario disponible (Luis)
//Se abre desde SalasActivity con el extra "EXTRA_ID_SALA"
class DetalleSalaActivity : AppCompatActivity() {
    private lateinit var presentador: Cls_DetalleSalaPresentador
    private lateinit var adaptadorGaleria: Cls_GaleriaAdaptador
    private lateinit var adaptadorHoras: Cls_HorasAdaptador
    private lateinit var progreso: CircularProgressIndicator

    private lateinit var txtTitulo: TextView
    private lateinit var rvGaleria: RecyclerView
    private lateinit var txtContadorFotos: TextView
    private lateinit var btnVideo: TextView
    private lateinit var txtTipoCapacidad: TextView
    private lateinit var txtPromocion: TextView
    private lateinit var txtPrecioHora: TextView
    private lateinit var txtPrecioDia: TextView
    private lateinit var cgMobiliario: ChipGroup
    private lateinit var llDias: LinearLayout
    private lateinit var rvHoras: RecyclerView
    private lateinit var txtResumen: TextView
    private lateinit var txtTotal: TextView
    private lateinit var btnReservar: MaterialButton
    private lateinit var btnCalendario: MaterialButton

    private lateinit var tgModalidad: MaterialButtonToggleGroup
    private lateinit var txtInstruccion: TextView
    private lateinit var llSimbologia: LinearLayout
    private lateinit var cardDiaCompleto: MaterialCardView
    private lateinit var txtDiaCompletoEstado: TextView
    private lateinit var txtDiaCompletoPrecio: TextView

    private var totalFotos = 0

    //Si la reserva se confirma en C03, regresa con RESULT_OK y se cierra este detalle
    private val abrirConfirmarLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { resultado ->
            if (resultado.resultCode == RESULT_OK) finish()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_detalle_sala)
        //Encabezado azul hasta arriba (detras de la hora y bateria), igual que Salas
        val tbBarra: View = findViewById(R.id.tbBarra)
        val paddingSuperior = tbBarra.paddingTop
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, 0, systemBars.right, systemBars.bottom)
            tbBarra.updatePadding(top = paddingSuperior + systemBars.top)
            insets
        }
        //Hora y bateria en blanco para que se vean sobre el azul
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = false

        //enlazar componentes XML
        progreso = findViewById(R.id.progreso)
        txtTitulo = findViewById(R.id.txtTitulo)
        rvGaleria = findViewById(R.id.rvGaleria)
        txtContadorFotos = findViewById(R.id.txtContadorFotos)
        btnVideo = findViewById(R.id.btnVideo)
        txtTipoCapacidad = findViewById(R.id.txtTipoCapacidad)
        txtPromocion = findViewById(R.id.txtPromocion)
        txtPrecioHora = findViewById(R.id.txtPrecioHora)
        txtPrecioDia = findViewById(R.id.txtPrecioDia)
        cgMobiliario = findViewById(R.id.cgMobiliario)
        llDias = findViewById(R.id.llDias)
        rvHoras = findViewById(R.id.rvHoras)
        txtResumen = findViewById(R.id.txtResumen)
        txtTotal = findViewById(R.id.txtTotal)
        btnReservar = findViewById(R.id.btnReservar)
        btnCalendario = findViewById(R.id.btnCalendario)
        findViewById<ImageButton>(R.id.btnRegresar).setOnClickListener { finish() }
        tgModalidad = findViewById(R.id.tgModalidad)
        txtInstruccion = findViewById(R.id.txtInstruccion)
        llSimbologia = findViewById(R.id.llSimbologia)
        cardDiaCompleto = findViewById(R.id.cardDiaCompleto)
        txtDiaCompletoEstado = findViewById(R.id.txtDiaCompletoEstado)
        txtDiaCompletoPrecio = findViewById(R.id.txtDiaCompletoPrecio)

        //inicializar presentador
        presentador = Cls_DetalleSalaPresentador(this)

        //galería de lado, una foto a la vez, con el contador 1/2
        adaptadorGaleria = Cls_GaleriaAdaptador(emptyList())
        val administradorGaleria = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        rvGaleria.layoutManager = administradorGaleria
        rvGaleria.adapter = adaptadorGaleria
        PagerSnapHelper().attachToRecyclerView(rvGaleria)
        rvGaleria.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                    val posicion = administradorGaleria.findFirstCompletelyVisibleItemPosition()
                    if (posicion >= 0) txtContadorFotos.text = "${posicion + 1} / $totalFotos"
                }
            }
        })

        //horas en 4 columnas
        adaptadorHoras = Cls_HorasAdaptador(emptyList(), this::tocarHora)
        rvHoras.layoutManager = GridLayoutManager(this, 4)
        rvHoras.adapter = adaptadorHoras

        btnReservar.setOnClickListener { presentador.reservar() }
        tgModalidad.addOnButtonCheckedListener { _, idBoton, elegido ->
            if (elegido) presentador.cambiarModalidad(idBoton == R.id.btnPorDia)
        }
        btnCalendario.setOnClickListener { abrirCalendario() }

        presentador.iniciar(intent.getIntExtra("EXTRA_ID_SALA", 0))
    }

    //Calendario para escoger otra fecha (desde hoy hasta 3 meses)
    private fun abrirCalendario() {
        val hoy = Calendar.getInstance()
        val dialogo = DatePickerDialog(this, { _, anio, mes, dia ->
            val fecha = String.format(Locale.US, "%04d-%02d-%02d", anio, mes + 1, dia)
            presentador.elegirFecha(fecha)
        }, hoy.get(Calendar.YEAR), hoy.get(Calendar.MONTH), hoy.get(Calendar.DAY_OF_MONTH))
        dialogo.datePicker.minDate = hoy.timeInMillis
        dialogo.datePicker.maxDate = hoy.timeInMillis + 90L * 24 * 60 * 60 * 1000
        dialogo.show()
    }

    fun mostrarCargando(cargando: Boolean) {
        progreso.visibility = if (cargando) View.VISIBLE else View.GONE
    }

    fun mostrarSala(sala: dataDetalleSala) {
        txtTitulo.text = sala.nombre
        txtTipoCapacidad.text = "${sala.tipo} · hasta ${sala.capacidad} personas"
        txtPrecioHora.text = dinero(sala.precio_hora)
        txtPrecioDia.text = dinero(sala.precio_dia)

        //promoción: "-10 % hasta 31/12" (solo si hay una activa)
        val promocion = sala.promocion
        if (promocion != null && promocion.descuento > 0) {
            var texto = "-" + String.format(Locale.US, "%.0f", promocion.descuento) + " %"
            val fechaFin = promocion.fecha_fin
            if (fechaFin.length >= 10) {
                texto += " hasta ${fechaFin.substring(8, 10)}/${fechaFin.substring(5, 7)}"
            }
            txtPromocion.text = texto
            txtPromocion.visibility = View.VISIBLE
        } else {
            txtPromocion.visibility = View.GONE
        }

        //fotos
        totalFotos = sala.imagenes.size
        adaptadorGaleria.actualizarLista(sala.imagenes)
        txtContadorFotos.text = "1 / $totalFotos"
        txtContadorFotos.visibility = if (totalFotos > 1) View.VISIBLE else View.GONE

        //video del recorrido (se abre en el reproductor del teléfono)
        val video = sala.video
        if (video.isNullOrEmpty()) {
            btnVideo.visibility = View.GONE
        } else {
            btnVideo.visibility = View.VISIBLE
            btnVideo.setOnClickListener {
                val intent = Intent(Intent.ACTION_VIEW)
                intent.setDataAndType(Uri.parse(RetrofitCliente.BASE_URL + video), "video/mp4")
                startActivity(intent)
            }
        }

        //mobiliario como chips con palomita (el TextView "Mobiliario:" se queda)
        cgMobiliario.removeViews(1, cgMobiliario.childCount - 1)
        for (mueble in sala.mobiliario) {
            val chip = Chip(this)
            chip.text = mueble.nombre
            chip.isClickable = false
            chip.chipIcon = ContextCompat.getDrawable(this, R.drawable.ic_check_circulo)
            chip.chipIconTint = ContextCompat.getColorStateList(this, R.color.textoOscuro)
            chip.setChipBackgroundColorResource(R.color.bordeCard)
            chip.setTextColor(ContextCompat.getColor(this, R.color.textoOscuro))
            chip.chipStrokeWidth = 0f
            cgMobiliario.addView(chip)
        }
    }

    //Los 5 días: "Vie 20", "Sáb 21"... (fechas en formato 2026-11-20)
    fun mostrarDias(dias: List<String>) {
        llDias.removeAllViews()
        val entrada = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val diaSemana = SimpleDateFormat("EEE", Locale.forLanguageTag("es-MX"))
        val numero = SimpleDateFormat("d", Locale.US)
        dias.forEachIndexed { posicion, fecha ->
            val vista = LayoutInflater.from(this).inflate(R.layout.item_dia, llDias, false)
            val dia = entrada.parse(fecha)
            if (dia != null) {
                vista.findViewById<TextView>(R.id.txtDiaSemana).text =
                    diaSemana.format(dia).replace(".", "").replaceFirstChar { it.uppercase() }
                vista.findViewById<TextView>(R.id.txtDiaNumero).text = numero.format(dia)
            }
            vista.setOnClickListener { presentador.seleccionarDia(posicion) }
            llDias.addView(vista)
        }
    }

    //Pinta de azul oscuro el día elegido
    fun marcarDia(posicion: Int) {
        for (i in 0 until llDias.childCount) {
            val vista = llDias.getChildAt(i)
            val elegido = i == posicion
            vista.setBackgroundResource(if (elegido) R.drawable.bg_dia_elegido else R.drawable.bg_dia)
            vista.findViewById<TextView>(R.id.txtDiaSemana).setTextColor(
                ContextCompat.getColor(this, if (elegido) R.color.white else R.color.textoGris))
            vista.findViewById<TextView>(R.id.txtDiaNumero).setTextColor(
                ContextCompat.getColor(this, if (elegido) R.color.white else R.color.textoOscuro))
        }
    }

    fun mostrarHoras(horas: List<dataHora>) {
        adaptadorHoras.actualizarLista(horas)
    }

    //al tocar una hora, la Vista le avisa al presentador
    fun tocarHora(hora: dataHora) {
        presentador.tocarHora(hora)
    }

    fun marcarHoras(elegidas: List<Int>) {
        adaptadorHoras.marcarElegidas(elegidas)
    }

    fun mostrarResumen(texto: String, total: String) {
        txtResumen.text = texto
        txtTotal.text = total
    }

    fun mostrarError(mensaje: String) {
        Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show()
    }

    fun abrirConfirmar(resumen: dataResumenReserva) {
        val intent = Intent(this, ConfirmarReservaActivity::class.java)
        intent.putExtra("EXTRA_RESUMEN", resumen)
        abrirConfirmarLauncher.launch(intent)
    }

    //Por día: oculta las horas y muestra la tarjeta "Día completo"
    fun mostrarModalidad(porDia: Boolean) {
        rvHoras.visibility = if (porDia) View.GONE else View.VISIBLE
        llSimbologia.visibility = if (porDia) View.GONE else View.VISIBLE
        cardDiaCompleto.visibility = if (porDia) View.VISIBLE else View.GONE
        txtInstruccion.text = if (porDia)
            "Elige un día sin reservas para apartar la sala todo el día"
        else
            "Toca la hora de inicio y la hora final (mínimo 2 horas seguidas)"
        //al volver a Por hora el botón queda activo otra vez
        if (!porDia) btnReservar.isEnabled = true
    }

    //Tarjeta "Día completo": "09:00 a 22:00 · día libre  $1,600" o "Este día ya tiene reservas"
    fun mostrarDiaCompleto(libre: Boolean, estado: String, precio: String) {
        txtDiaCompletoEstado.text = estado
        txtDiaCompletoEstado.setTextColor(ContextCompat.getColor(this,
            if (libre) R.color.textoGris else R.color.admin_cancelada_texto))
        txtDiaCompletoPrecio.text = precio
        btnReservar.isEnabled = libre
    }
    private fun dinero(valor: Double): String = "$" + String.format(Locale.US, "%,.0f", valor)
}