package com.example.pry_appvitancoworking.Presentador

import com.example.pry_appvitancoworking.Modelo.Cls_ModeloReservar
import com.example.pry_appvitancoworking.Modelo.Cls_ModeloReservar.dataResumenReserva
import com.example.pry_appvitancoworking.Vista.ConfirmarReservaActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

//C03 Confirmar reserva: valida y manda la reserva a reservar.php
class Cls_ReservarPresentador(private val vista: ConfirmarReservaActivity) {
    private val modelo = Cls_ModeloReservar()

    fun confirmar(id_usuario: Int, resumen: dataResumenReserva, motivo: String) {
        //1 Validar antes de llamar a la API (el motivo es opcional)
        if (id_usuario <= 0) {
            vista.mostrarError("Inicia sesión para reservar")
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
                    modelo.reservar(id_usuario, resumen, motivo.trim())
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