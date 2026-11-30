package com.example.pry_appvitancoworking.Vista


import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageButton
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.pry_appvitancoworking.Adaptador.Cls_AdaptadorMisReservas
import com.example.pry_appvitancoworking.Modelo.Cls_Reserva
import com.example.pry_appvitancoworking.Presentador.Cls_MisReservasPresentador
import com.example.pry_appvitancoworking.R
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.chip.ChipGroup
import com.google.android.material.progressindicator.CircularProgressIndicator
import kotlin.collections.emptyList

class MisReservasActivity : AppCompatActivity(){
    private lateinit var presentador: Cls_MisReservasPresentador
    private lateinit var adaptador: Cls_AdaptadorMisReservas
    private lateinit var progreso: CircularProgressIndicator
    private lateinit var txtMensaje: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_mis_reservas)

        // Encabezado azul hasta arriba; la barra inferior maneja sola el espacio de abajo
        val encabezado: View = findViewById(R.id.encabezado)
        val paddingSuperior = encabezado.paddingTop
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, 0, systemBars.right, 0)
            encabezado.updatePadding(top = paddingSuperior + systemBars.top)
            insets
        }
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = false

        progreso = findViewById(R.id.progreso)
        txtMensaje = findViewById(R.id.txtMensaje)

        // Datos que guardó el login
        val sesion = getSharedPreferences("sesion", MODE_PRIVATE)
        val idUsuario = sesion.getInt("id_usuario", 0)
        val nombre = sesion.getString("nombre", "") ?: ""
        if (nombre.isNotEmpty()) {
            findViewById<TextView>(R.id.txtSaludo).text = "Hola, $nombre. Aquí ves el estado de tus reservas"
        }

        // Lista
        val rvMisReservas: RecyclerView = findViewById(R.id.rvMisReservas)
        rvMisReservas.layoutManager = LinearLayoutManager(this)
        adaptador = Cls_AdaptadorMisReservas(emptyList())
        rvMisReservas.adapter = adaptador

        presentador = Cls_MisReservasPresentador(this)

        // Chips → filtro por estado
        findViewById<ChipGroup>(R.id.grupoEstados).setOnCheckedStateChangeListener { _, idsElegidos ->
            presentador.filtrarPorEstado(estadoDelChip(idsElegidos.firstOrNull()))
        }

        findViewById<ImageButton>(R.id.btnCerrarSesion).setOnClickListener { cerrarSesion() }
        configurarBarraInferior()

        presentador.cargarReservas(idUsuario)
    }

    fun mostrarCargando(cargando: Boolean) {
        progreso.visibility = if (cargando) View.VISIBLE else View.GONE
        if (cargando) txtMensaje.visibility = View.GONE
    }

    fun mostrarReservas(reservas: List<Cls_Reserva>) {
        txtMensaje.visibility = View.GONE
        adaptador.actualizarLista(reservas)
    }

    fun mostrarSinReservas(mensaje: String) {
        adaptador.actualizarLista(emptyList())
        txtMensaje.text = mensaje
        txtMensaje.visibility = View.VISIBLE
    }

    fun mostrarError(mensaje: String) {
        adaptador.actualizarLista(emptyList())
        txtMensaje.text = mensaje
        txtMensaje.visibility = View.VISIBLE
    }

    // Si no hay sesión guardada, regresa al login
    fun irALogin() {
        cerrarSesion()
    }

    private fun estadoDelChip(idChip: Int?): String = when (idChip) {
        R.id.chipPendientes -> "pendiente"
        R.id.chipConfirmadas -> "confirmada"
        R.id.chipCanceladas -> "cancelada"
        R.id.chipFinalizadas -> "finalizada"
        else -> ""   // Todas
    }

    private fun configurarBarraInferior() {
        val barra: BottomNavigationView = findViewById(R.id.barraInferior)
        barra.selectedItemId = R.id.nav_mis_reservas
        barra.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_mis_reservas -> true   // ya estamos aquí
                R.id.nav_salas -> {
                    abrirPestana(SalasActivity::class.java)
                    true
                }
                else -> false
            }
        }
    }

    // Cambia de pestaña sin animación y cierra esta pantalla (igual que el admin)
    private fun abrirPestana(pantalla: Class<*>) {
        val intent = Intent(this, pantalla)
        intent.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION)
        startActivity(intent)
        finish()
    }

    private fun cerrarSesion() {
        getSharedPreferences("sesion", MODE_PRIVATE).edit().clear().apply()
        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
    }
}