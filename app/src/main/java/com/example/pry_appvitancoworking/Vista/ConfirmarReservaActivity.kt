package com.example.pry_appvitancoworking.Vista

import android.os.Build
import android.os.Bundle
import android.text.Html
import android.view.View
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.CenterCrop
import com.bumptech.glide.load.resource.bitmap.RoundedCorners
import com.example.pry_appvitancoworking.Modelo.DetalleSalaResponse.dataServicio
import com.example.pry_appvitancoworking.Modelo.ReservarResponse
import com.example.pry_appvitancoworking.Modelo.Cls_ModeloReservar.dataResumenReserva
import com.example.pry_appvitancoworking.Presentador.Cls_ReservarPresentador
import com.example.pry_appvitancoworking.R
import com.example.pry_appvitancoworking.Redes.RetrofitCliente
import com.google.android.material.button.MaterialButton
import com.google.android.material.checkbox.MaterialCheckBox
import com.google.android.material.progressindicator.CircularProgressIndicator
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import java.text.SimpleDateFormat
import java.util.Locale

//C03 Confirmar reserva (Luis): resumen, servicios extra, motivo y botón Confirmar
class ConfirmarReservaActivity : AppCompatActivity() {
    private lateinit var presentador: Cls_ReservarPresentador
    private lateinit var progreso: CircularProgressIndicator
    private lateinit var tilMotivo: TextInputLayout
    private lateinit var txtMotivo: TextInputEditText
    private lateinit var btnConfirmar: MaterialButton
    private lateinit var llServicios: LinearLayout
    private lateinit var resumen: dataResumenReserva

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_confirmar_reserva)
        //Encabezado azul hasta arriba; abajo deja espacio a los botones o al teclado
        val tbBarra: View = findViewById(R.id.tbBarra)
        val paddingSuperior = tbBarra.paddingTop
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val teclado = insets.getInsets(WindowInsetsCompat.Type.ime())
            v.setPadding(systemBars.left, 0, systemBars.right, maxOf(systemBars.bottom, teclado.bottom))
            tbBarra.updatePadding(top = paddingSuperior + systemBars.top)
            insets
        }
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = false

        //enlazar componentes XML
        progreso = findViewById(R.id.progreso)
        tilMotivo = findViewById(R.id.tilMotivo)
        txtMotivo = findViewById(R.id.txtMotivo)
        btnConfirmar = findViewById(R.id.btnConfirmar)
        llServicios = findViewById(R.id.llServicios)
        findViewById<TextView>(R.id.txtTitulo).text = "Confirmar reserva"
        findViewById<ImageButton>(R.id.btnRegresar).setOnClickListener { finish() }

        val recibido = leerResumen()
        if (recibido == null) {
            mostrarError("No llegaron los datos de la reserva")
            finish()
            return
        }
        resumen = recibido
        mostrarResumen()

        //inicializar presentador (pinta los servicios y los totales)
        presentador = Cls_ReservarPresentador(this)
        presentador.iniciar(resumen)
        btnConfirmar.setOnClickListener {
            tilMotivo.error = null
            presentador.confirmar(idUsuarioSesion(), resumen, txtMotivo.text.toString())
        }
    }

    private fun leerResumen(): dataResumenReserva? =
        if (Build.VERSION.SDK_INT >= 33) {
            intent.getSerializableExtra("EXTRA_RESUMEN", dataResumenReserva::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getSerializableExtra("EXTRA_RESUMEN") as? dataResumenReserva
        }

    //El login guarda al usuario en SharedPreferences "sesion"
    private fun idUsuarioSesion(): Int =
        getSharedPreferences("sesion", MODE_PRIVATE).getInt("id_usuario", 0)

    private fun mostrarResumen() {
        val r = resumen
        findViewById<TextView>(R.id.txtNombreSala).text = r.nombre
        findViewById<TextView>(R.id.txtTipoCapacidad).text = "${r.tipo} · hasta ${r.capacidad} personas"
        Glide.with(this)
            .load(RetrofitCliente.urlImagen(r.imagen))
            .placeholder(R.color.grisImagen)
            .error(R.color.grisImagen)
            .transform(CenterCrop(), RoundedCorners(20))
            .into(findViewById<ImageView>(R.id.imgSala))

        //"Viernes 20/11/2026"
        val dia = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(r.fecha)
        findViewById<TextView>(R.id.txtFecha).text = if (dia != null)
            SimpleDateFormat("EEEE dd/MM/yyyy", Locale.forLanguageTag("es-MX")).format(dia).replaceFirstChar { it.uppercase() }
        else r.fecha

        findViewById<TextView>(R.id.txtHorario).text = "${r.textoInicio()} a ${r.textoFin()} (${r.horas()} h)"
        findViewById<TextView>(R.id.txtPrecio).text =
            if (r.esDiaCompleto()) "Día completo = ${dinero(r.subtotal())}"
            else "${r.horas()} h × ${dinero(r.precio_hora)} = ${dinero(r.subtotal())}"

        val filaPromocion: View = findViewById(R.id.filaPromocion)
        if (r.descuento_pct > 0) {
            filaPromocion.visibility = View.VISIBLE
            findViewById<TextView>(R.id.txtPromocion).text =
                "-" + String.format(Locale.US, "%.0f", r.descuento_pct) + " % (-${dinero(r.descuento())})"
        } else {
            filaPromocion.visibility = View.GONE
        }
    }

    //Una casilla por servicio: "Proyector  +$150"
    fun mostrarServicios(servicios: List<dataServicio>) {
        llServicios.removeAllViews()
        findViewById<View>(R.id.seccionServicios).visibility =
            if (servicios.isEmpty()) View.GONE else View.VISIBLE
        for (servicio in servicios) {
            val casilla = MaterialCheckBox(this)
            casilla.text = "${servicio.nombre}  +${dinero(servicio.costo)}"
            casilla.setTextColor(getColor(R.color.textoOscuro))
            casilla.setOnCheckedChangeListener { _, marcado ->
                presentador.tocarServicio(resumen, servicio.id_servicio, marcado)
            }
            llServicios.addView(casilla)
        }
    }

    //Se llama al abrir y cada vez que marca o desmarca un servicio
    fun mostrarTotales(costoServicios: Double, total: Double, anticipo: Double) {
        val filaServicios: View = findViewById(R.id.filaServicios)
        if (costoServicios > 0) {
            filaServicios.visibility = View.VISIBLE
            findViewById<TextView>(R.id.txtServicios).text = "+${dinero(costoServicios)}"
        } else {
            filaServicios.visibility = View.GONE
        }
        findViewById<TextView>(R.id.txtTotal).text = dinero(total)
        findViewById<TextView>(R.id.txtAnticipo).text = dinero(anticipo)

        val aviso = "Tu reserva queda <b>Pendiente</b> hasta que pagues el anticipo de " +
                "${dinero(anticipo)} en recepción. El administrador la confirma."
        findViewById<TextView>(R.id.txtAviso).text = Html.fromHtml(aviso, Html.FROM_HTML_MODE_LEGACY)
    }

    fun mostrarCargando(cargando: Boolean) {
        progreso.visibility = if (cargando) View.VISIBLE else View.GONE
        btnConfirmar.isEnabled = !cargando
    }

    fun mostrarErrorMotivo(mensaje: String) {
        tilMotivo.error = mensaje
    }

    fun mostrarError(mensaje: String) {
        Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show()
    }

    fun reservaExitosa(respuesta: ReservarResponse) {
        AlertDialog.Builder(this)
            .setTitle("¡Reserva registrada!")
            .setMessage(
                "Folio: ${respuesta.id_reserva}\n" +
                        "Total: ${dinero(respuesta.total)}\n" +
                        "Anticipo: ${dinero(respuesta.anticipo)}\n\n" +
                        respuesta.mensaje
            )
            .setCancelable(false)
            .setPositiveButton("Aceptar") { _, _ ->
                setResult(RESULT_OK)
                finish()
            }
            .show()
    }

    private fun dinero(valor: Double): String = "$" + String.format(Locale.US, "%,.0f", valor)
}