# C04 Mis reservas (cliente) · clases MVP

Pantalla nueva para el **cliente**: ve sus reservas y su estado (pendiente, confirmada, cancelada y finalizada) con chips para filtrar, y una barra inferior con **Salas** y **Mis reservas**. Reutiliza el estilo de *D01 Reservas* (admin): colores `admin_*`, `bg_admin_etiqueta`, chips y la misma tarjeta pero sin el nombre del cliente.

## Lo que ya quedó en el proyecto (XML)

| Archivo | Qué es |
|---|---|
| `res/layout/activity_mis_reservas.xml` | Pantalla: encabezado azul, chips, lista, progreso, mensaje y barra inferior |
| `res/layout/item_mi_reserva.xml` | Tarjeta de una reserva (título, estado, fecha/hora, motivo, aviso) |
| `res/menu/menu_cliente.xml` | Barra inferior del cliente: `nav_salas` y `nav_mis_reservas` |
| `res/drawable/ic_salas.xml` | Ícono de puerta para la pestaña Salas |
| `res/layout/activity_salas.xml` | **Modificado**: se le agregó la misma barra inferior (`barraInferior`) y la lista ahora termina arriba de ella |
| `res/values/strings.xml` | **Modificado**: bloque "Nathan: C04 Mis reservas" (menuSalas, menuMisReservas, chips, textos) |

Lo de abajo es lo que tú metes a mano.

---

## 1. API PHP nueva: `mis_reservas.php`

No existe una API que liste las reservas **de un cliente** (`consultar_reservas.php` es del admin y trae todas). Esta va en `APIs/` (y en el hosting junto a las demás). Regresa la lista con los mismos campos que `Cls_Reserva`, así se reutiliza esa data class.

```php
<?php
// mis_reservas.php · C04 Mis reservas (cliente)
// GET ?id_usuario=5  →  lista de reservas de ese usuario (más recientes primero)
header("Content-Type: application/json; charset=UTF-8");
require_once "config/conexion.php";

$id_usuario = isset($_GET['id_usuario']) ? (int)$_GET['id_usuario'] : 0;

if ($id_usuario <= 0) {
    header("HTTP/1.1 400 Bad Request");
    echo json_encode([]);
    exit;
}

try {
    // Una reserva puede tener varios horarios (días); se toma el primer día,
    // la hora de inicio más temprana y la hora de fin más tarde.
    $stmt = $pdo->prepare("
        SELECT r.id_reserva, r.fecha, r.estado, r.modalidad, r.motivo,
               s.nombre AS sala,
               MIN(h.fecha) AS fecha_uso,
               MIN(h.hora_inicio) AS hora_inicio,
               MAX(h.hora_fin) AS hora_fin
        FROM reservas r
        INNER JOIN salas s ON s.id_sala = r.id_sala
        LEFT JOIN horarios h ON h.id_reserva = r.id_reserva
        WHERE r.id_usuario = ?
        GROUP BY r.id_reserva, r.fecha, r.estado, r.modalidad, r.motivo, s.nombre
        ORDER BY fecha_uso DESC, r.id_reserva DESC
    ");
    $stmt->execute([$id_usuario]);
    $filas = $stmt->fetchAll(PDO::FETCH_ASSOC);

    $reservas = [];
    foreach ($filas as $f) {
        $reservas[] = [
            "id_reserva"  => (int)$f['id_reserva'],
            "fecha"       => $f['fecha'],
            "estado"      => $f['estado'],
            "modalidad"   => $f['modalidad'],
            "motivo"      => $f['motivo'],
            "sala"        => $f['sala'],
            "cliente"     => "",            // no hace falta: son del mismo cliente
            "fecha_uso"   => $f['fecha_uso'],
            "hora_inicio" => $f['hora_inicio'],
            "hora_fin"    => $f['hora_fin']
        ];
    }
    echo json_encode($reservas);
} catch (Exception $e) {
    header("HTTP/1.1 500 Internal Server Error");
    echo json_encode([]);
}
?>
```

Prueba en Postman: `GET https://vitancoworking.grupoc.io/vitan_apis/mis_reservas.php?id_usuario=5`

> Usa la columna `reservas.motivo`, que existe en la BD del hosting. El `BD/Vitan_Coworking.sql` del repo es más viejo y no la tiene.

---

## 2. `InterfaceApi/ApiService.kt` (agregar)

```kotlin
    //Nathan - C04 Mis reservas: reservas del cliente que inició sesión
    @GET("mis_reservas.php")
    suspend fun obtenerMisReservas(@Query("id_usuario") id_usuario: Int): List<Cls_Reserva>
```

(`Cls_Reserva` ya está importada en ese archivo.)

---

## 3. Modelo: `Modelo/Cls_ModeloMisReservas.kt`

Se reutiliza la data class `Cls_Reserva` del admin; no hace falta una nueva.

```kotlin
package com.example.pry_appvitancoworking.Modelo

import com.example.pry_appvitancoworking.Redes.RetrofitCliente

class Cls_ModeloMisReservas {

    // Todas las reservas del cliente; el filtro por estado lo hace el presentador
    suspend fun obtenerMisReservas(id_usuario: Int): List<Cls_Reserva> {
        return RetrofitCliente.apiService.obtenerMisReservas(id_usuario)
    }
}
```

---

## 4. Presentador: `Presentador/Cls_MisReservasPresentador.kt`

```kotlin
package com.example.pry_appvitancoworking.Presentador

import com.example.pry_appvitancoworking.Modelo.Cls_ModeloMisReservas
import com.example.pry_appvitancoworking.Modelo.Cls_Reserva
import com.example.pry_appvitancoworking.Vista.MisReservasActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

class Cls_MisReservasPresentador(private val view: MisReservasActivity) {
    private val modelo = Cls_ModeloMisReservas()

    private var reservas: List<Cls_Reserva> = emptyList() // todas las reservas del cliente
    private var estado = ""                                // chip elegido ("" = todas)

    // Se pide la lista una sola vez; los chips filtran sobre ella sin volver a llamar a la API
    fun cargarReservas(id_usuario: Int) {
        if (id_usuario <= 0) {
            view.irALogin()
            return
        }
        CoroutineScope(Dispatchers.Main).launch {
            view.mostrarCargando(true)
            try {
                reservas = withContext(Dispatchers.IO) {
                    modelo.obtenerMisReservas(id_usuario)
                }
                aplicarFiltro()
            } catch (e: IOException) {
                view.mostrarError("Revisa tu conexión a internet")
            } catch (e: Exception) {
                view.mostrarError("No se pudieron cargar tus reservas")
            } finally {
                view.mostrarCargando(false)
            }
        }
    }

    // Se llama cuando cambia el chip: "pendiente", "confirmada", "cancelada", "finalizada" o ""
    fun filtrarPorEstado(nuevoEstado: String) {
        estado = nuevoEstado
        aplicarFiltro()
    }

    private fun aplicarFiltro() {
        val lista = if (estado.isEmpty()) reservas else reservas.filter { it.estado == estado }

        if (lista.isEmpty()) {
            view.mostrarSinReservas(if (estado.isEmpty()) "Aún no tienes reservas" else "No tienes reservas en este estado")
        } else {
            view.mostrarReservas(lista)
        }
    }
}
```

---

## 5. Adaptador: `Adaptador/Cls_AdaptadorMisReservas.kt`

Igual al del admin (`Cls_AdaptadorAdminReservas`) pero con `item_mi_reserva`, sin cliente y con un aviso según el estado.

```kotlin
package com.example.pry_appvitancoworking.Adaptador

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.pry_appvitancoworking.Modelo.Cls_Reserva
import com.example.pry_appvitancoworking.R

class Cls_AdaptadorMisReservas(
    private var listaReservas: List<Cls_Reserva>
) : RecyclerView.Adapter<Cls_AdaptadorMisReservas.MiReservaViewHolder>() {

    class MiReservaViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val txtTitulo: TextView = itemView.findViewById(R.id.txtTitulo)
        val txtEstado: TextView = itemView.findViewById(R.id.txtEstado)
        val txtFechaHora: TextView = itemView.findViewById(R.id.txtFechaHora)
        val txtMotivo: TextView = itemView.findViewById(R.id.txtMotivo)
        val txtAviso: TextView = itemView.findViewById(R.id.txtAviso)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MiReservaViewHolder {
        val vista = LayoutInflater.from(parent.context).inflate(R.layout.item_mi_reserva, parent, false)
        return MiReservaViewHolder(vista)
    }

    override fun onBindViewHolder(holder: MiReservaViewHolder, position: Int) {
        val reserva = listaReservas[position]
        val contexto = holder.itemView.context

        holder.txtTitulo.text = "#${reserva.id_reserva} · ${reserva.sala}"
        holder.txtFechaHora.text = "${formatearFecha(reserva.fecha_uso)} · ${formatearHorario(reserva)}"
        holder.txtMotivo.text = "Motivo: ${reserva.motivo}"
        holder.txtAviso.text = "Reservada el ${formatearFecha(reserva.fecha)} · ${avisoDelEstado(reserva.estado)}"

        // Etiqueta del estado con su color (mismos colores que el admin)
        holder.txtEstado.text = reserva.estado.replaceFirstChar { it.uppercase() }
        val (colorFondo, colorTexto) = when (reserva.estado) {
            "pendiente" -> R.color.admin_pendiente_fondo to R.color.admin_pendiente_texto
            "confirmada" -> R.color.admin_confirmada_fondo to R.color.admin_confirmada_texto
            "cancelada" -> R.color.admin_cancelada_fondo to R.color.admin_cancelada_texto
            else -> R.color.admin_finalizada_fondo to R.color.admin_finalizada_texto
        }
        holder.txtEstado.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(contexto, colorFondo))
        holder.txtEstado.setTextColor(ContextCompat.getColor(contexto, colorTexto))
    }

    override fun getItemCount(): Int = listaReservas.size

    fun actualizarLista(nuevaLista: List<Cls_Reserva>) {
        listaReservas = nuevaLista
        notifyDataSetChanged()
    }

    // Texto corto para que el cliente sepa qué sigue
    private fun avisoDelEstado(estado: String): String = when (estado) {
        "pendiente" -> "Paga el anticipo para confirmarla"
        "confirmada" -> "¡Listo! Te esperamos"
        "cancelada" -> "Esta reserva fue cancelada"
        else -> "Gracias por tu visita"
    }

    // "2026-11-20" → "20/11/2026"
    private fun formatearFecha(fecha: String?): String {
        val partes = fecha?.split("-")
        return if (partes != null && partes.size == 3) partes.reversed().joinToString("/") else "Sin fecha"
    }

    // Por día: "día completo"; por hora: "11:00 a 15:00"
    private fun formatearHorario(reserva: Cls_Reserva): String {
        val inicio = reserva.hora_inicio
        val fin = reserva.hora_fin
        return when {
            reserva.modalidad == "dia" -> "día completo"
            inicio != null && fin != null -> "${inicio.take(5)} a ${fin.take(5)}"
            else -> "sin horario"
        }
    }
}
```

---

## 6. Vista: `Vista/MisReservasActivity.kt`

```kotlin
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

//C04 Mis reservas (cliente)
class MisReservasActivity : AppCompatActivity() {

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

    // ---------- Funciones que llama el presentador ----------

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

    // ---------- Ayudantes de la pantalla ----------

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
```

---

## 7. Cambios en `Vista/SalasActivity.kt` (para que funcione la barra en Salas)

**a)** Imports nuevos:

```kotlin
import com.google.android.material.bottomnavigation.BottomNavigationView
```

**b)** En el listener de insets, el padding de abajo ahora es `0` (la barra inferior ya deja su espacio):

```kotlin
            v.setPadding(systemBars.left, 0, systemBars.right, 0)
```

**c)** En `onCreate`, antes de `presentador.iniciar()`:

```kotlin
        configurarBarraInferior()
```

**d)** Función nueva en la clase:

```kotlin
    //Barra inferior del cliente: Salas (aqui) y Mis reservas
    private fun configurarBarraInferior() {
        val barra: BottomNavigationView = findViewById(R.id.barraInferior)
        barra.selectedItemId = R.id.nav_salas
        barra.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_salas -> true
                R.id.nav_mis_reservas -> {
                    val intent = Intent(this, MisReservasActivity::class.java)
                    intent.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION)
                    startActivity(intent)
                    finish()
                    true
                }
                else -> false
            }
        }
    }
```

---

## 8. `AndroidManifest.xml` (agregar dentro de `<application>`)

```xml
        <!-- Nathan: C04 Mis reservas (cliente) -->
        <activity
            android:name=".Vista.MisReservasActivity"
            android:exported="false" />
```

---

## Prueba rápida

1. Sube `mis_reservas.php` al hosting y pruébalo en Postman con un `id_usuario` de cliente que tenga reservas.
2. Inicia sesión como cliente → Salas → toca **Mis reservas** en la barra.
3. Cambia de chip (Pendientes, Confirmadas, Canceladas, Finalizadas) y regresa a **Salas**.
