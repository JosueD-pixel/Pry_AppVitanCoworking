package com.example.pry_appvitancoworking.Modelo

import com.example.pry_appvitancoworking.Redes.RetrofitCliente

class Cls_ModeloMisReservas {

    suspend fun obtenerMisReservas(id_usuario: Int): List<Cls_Reserva> {
        return RetrofitCliente.apiService.obtenerMisReservas(id_usuario)
    }
}