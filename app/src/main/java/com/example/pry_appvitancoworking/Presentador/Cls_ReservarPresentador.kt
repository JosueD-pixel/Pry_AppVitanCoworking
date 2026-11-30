package com.example.pry_appvitancoworking.Presentador

import com.example.pry_appvitancoworking.Modelo.Cls_ModeloReservar
import com.example.pry_appvitancoworking.Modelo.Cls_ModeloReservar.dataResumenReserva
import com.example.pry_appvitancoworking.Vista.ConfirmarReservaActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

//C03 Confirmar reserva: lleva los servicios elegidos, recalcula el total
//y manda la reserva a reservar.php
class Cls_ReservarPresentador(private val vista: ConfirmarReservaActivity) {
    private val modelo = Cls_ModeloReservar()
    private val serviciosElegidos = mutableSetOf<Int>()   //id_servicio marcados

    //Al abrir la pantalla: pinta los servicios y los totales sin servicios
    fun iniciar(resumen: dataResumenReserva) {
        vista.mostrarServicios(resumen.servicios)
        actualizarTotales(resumen)
    }

    //Al marcar o desmarcar una casilla de servicio
    fun tocarServicio(resumen: dataResumenReserva, id_servicio: Int, marcado: Boolean) {
        if (marcado) serviciosElegidos.add(id_servicio) else serviciosElegidos.remove(id_servicio)
        actualizarTotales(resumen)
    }

    private fun actualizarTotales(resumen: dataResumenReserva) {
        val costo = costoServicios(resumen)
        vista.mostrarTotales(costo, resumen.total(costo), resumen.anticipo(costo))
    }

    private fun costoServicios(resumen: dataResumenReserva): Double =
        resumen.servicios.filter { it.id_servicio in serviciosElegidos }.sumOf { it.costo }

    fun confirmar(id_usuario: Int, resumen: dataResumenReserva, motivo: String) {
        //1 Validar antes de llamar a la API (los servicios son opcionales)
        if (id_usuario <= 0) {
            vista.mostrarError("Inicia sesión para reservar")
            return
        }
        if (motivo.isBlank()) {
            vista.mostrarErrorMotivo("Ingrese el motivo")
            return
        }
        if (motivo.length > 255) {
            vista.mostrarErrorMotivo("El motivo es muy largo (máximo 255 letras)")
            return
        }

        //2 Llamar a la API sin bloquear la pantalla
        vista.mostrarCargando(true)
        CoroutineScope(Dispatchers.Main).launch {
            try {
                val respuesta = withContext(Dispatchers.IO) {
                    modelo.reservar(id_usuario, resumen, motivo.trim(), serviciosElegidos.toList())
                }
                vista.mostrarCargando(false)
                if (respuesta.exito) {
                    vista.reservaExitosa(respuesta)
                } else {
                    //"Alguien ya apartó la sala en ese horario..."
                    vista.mostrarError(respuesta.mensaje)
                }
            } catch (e: Exception) {
                vista.mostrarCargando(false)
                vista.mostrarError("Revisa tu conexión a internet")
            }
        }
    }
}