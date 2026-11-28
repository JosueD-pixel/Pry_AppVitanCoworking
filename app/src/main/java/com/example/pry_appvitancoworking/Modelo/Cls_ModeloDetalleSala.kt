package com.example.pry_appvitancoworking.Modelo

import com.example.pry_appvitancoworking.Redes.RetrofitCliente

//Luis - C02 Detalle de la sala: pide a la API la sala y sus horas libres
class Cls_ModeloDetalleSala {
    suspend fun obtenerDetalle(id_sala: Int): DetalleSalaResponse {
        return RetrofitCliente.apiService.obtenerDetalleSala(id_sala)
    }

    suspend fun obtenerHorarios(id_sala: Int, fecha: String): HorariosResponse {
        return RetrofitCliente.apiService.obtenerHorariosDisponibles(id_sala, fecha)
    }
}