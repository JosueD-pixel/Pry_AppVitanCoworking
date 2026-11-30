package com.example.pry_appvitancoworking.Presentador
import com.example.pry_appvitancoworking.Modelo.Cls_ModeloMisReservas
import com.example.pry_appvitancoworking.Modelo.Cls_Reserva
import com.example.pry_appvitancoworking.Vista.MisReservasActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

class Cls_MisReservasPresentador (private val vista: MisReservasActivity){

    private val modelo = Cls_ModeloMisReservas()

    private var reservas: List<Cls_Reserva> = emptyList() // todas las reservas del cliente
    private var estado = ""                                // chip elegido ("" = todas)

    // Se pide la lista una sola vez; los chips filtran sobre ella sin volver a llamar a la API
    fun cargarReservas(id_usuario: Int) {
        if (id_usuario <= 0) {
            vista.irALogin()
            return
        }
        CoroutineScope(Dispatchers.Main).launch {
            vista.mostrarCargando(true)
            try {
                reservas = withContext(Dispatchers.IO) {
                    modelo.obtenerMisReservas(id_usuario)
                }
                aplicarFiltro()
            } catch (e: IOException) {
                vista.mostrarError("Revisa tu conexión a internet")
            } catch (e: Exception) {
                vista.mostrarError("No se pudieron cargar tus reservas")
            } finally {
                vista.mostrarCargando(false)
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
            vista.mostrarSinReservas(if (estado.isEmpty()) "Aún no tienes reservas" else "No tienes reservas en este estado")
        } else {
            vista.mostrarReservas(lista)
        }
    }
}