package com.example.pry_appvitancoworking.InterfaceApi

import com.example.pry_appvitancoworking.Modelo.Cls_Reserva
import com.example.pry_appvitancoworking.Modelo.Cls_Usuario
import com.example.pry_appvitancoworking.Modelo.LoginRequest
import com.example.pry_appvitancoworking.Modelo.LoginResponse
import com.example.pry_appvitancoworking.Modelo.PreguntaRequest
import com.example.pry_appvitancoworking.Modelo.PreguntaResponse
import com.example.pry_appvitancoworking.Modelo.RecuperarRequest
import com.example.pry_appvitancoworking.Modelo.RecuperarResponse
import com.example.pry_appvitancoworking.Modelo.RegistroRequest
import com.example.pry_appvitancoworking.Modelo.RegistroResponse
import com.example.pry_appvitancoworking.Modelo.dataCancelacion
import com.example.pry_appvitancoworking.Modelo.dataSala
import com.example.pry_appvitancoworking.Modelo.dataTipoSala

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

interface ApiService {

    @POST("login.php")
    suspend fun iniciarSesion(@Body request: LoginRequest): LoginResponse
    @POST("registro.php")
    suspend fun crearCuenta(@Body request: RegistroRequest): RegistroResponse
    @POST("obtener_pregunta.php")
    suspend fun obtenerPregunta(@Body request: PreguntaRequest): PreguntaResponse
    @POST("recuperar_contrasena.php")
    suspend fun recuperarContrasena(@Body request: RecuperarRequest): RecuperarResponse
    @GET("listar_tipos_sala.php")
    suspend fun obtenerTiposSala(): List<dataTipoSala>
    @GET("listar_salas.php")
    suspend fun obtenerSalas(@Query("id_tipo_sala") id_tipo_sala: Int): List<dataSala>
    @GET("consultar_cancelaciones.php")
    suspend fun obtenerCancelaciones(): List<dataCancelacion>
    @GET("consultar_reservas.php")
    suspend fun consultarReservas(@Query("estado") estado: String): List<Cls_Reserva>
    @GET("listar_usuarios.php")
    suspend fun listarUsuarios(@Query("id_rol") id_rol: Int): List<Cls_Usuario>
}
