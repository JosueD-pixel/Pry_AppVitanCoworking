package com.example.pry_appvitancoworking.Modelo

import com.example.pry_appvitancoworking.Redes.RetrofitCliente
import java.io.Serializable

//Luis - C03 Confirmar reserva: manda la reserva a reservar.php
class Cls_ModeloReservar {
    suspend fun reservar(id_usuario: Int, resumen: dataResumenReserva, motivo: String, servicios: List<Int>): ReservarResponse {
        val request = ReservarRequest(
            id_usuario = id_usuario,
            id_sala = resumen.id_sala,
            fecha = resumen.fecha,
            hora_inicio = resumen.textoInicio(),
            hora_fin = resumen.textoFin(),
            motivo = motivo,
            servicios = servicios
        )
        return RetrofitCliente.apiService.reservar(request)
    }

    //Luis - Lo que el cliente eligió en C02 y se manda a C03 por el Intent.
    //La cotización NO se guarda en la BD: se calcula aquí (reservar.php la vuelve a calcular).
    data class dataResumenReserva(
        val id_sala: Int = 0,
        val nombre: String = "",
        val tipo: String = "",
        val capacidad: Int = 0,
        val imagen: String = "",          //primera foto, ruta relativa
        val fecha: String = "",           //2026-11-20
        val hora_inicio: Int = 0,         //11 -> 11:00
        val hora_fin: Int = 0,            //15 -> 15:00
        val precio_hora: Double = 0.0,
        val precio_dia: Double = 0.0,
        val descuento_pct: Double = 0.0,  //10.0 = 10 %, 0 si no hay promoción
        val hora_apertura: Int = 9,
        val hora_cierre: Int = 22,
        val servicios: List<DetalleSalaResponse.dataServicio> = emptyList()   //los que se pueden elegir
    ) : Serializable {

        fun horas(): Int = hora_fin - hora_inicio

        //Si por horas sale igual o más caro que el día, se cobra el precio por día
        fun esDiaCompleto(): Boolean = horas() * precio_hora >= precio_dia

        fun subtotal(): Double = if (esDiaCompleto()) precio_dia else horas() * precio_hora
        fun descuento(): Double = subtotal() * descuento_pct / 100.0
        //horas × precio − % de promoción + servicios (la promoción no aplica a los servicios)
        fun total(costoServicios: Double = 0.0): Double = subtotal() - descuento() + costoServicios
        fun anticipo(costoServicios: Double = 0.0): Double = total(costoServicios) * 0.5     //anticipo del 50 %

        fun textoInicio(): String = String.format("%02d:00", hora_inicio)
        fun textoFin(): String = String.format("%02d:00", hora_fin)
    }
}