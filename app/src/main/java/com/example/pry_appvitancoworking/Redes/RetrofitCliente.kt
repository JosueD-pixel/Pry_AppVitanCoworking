package com.example.pry_appvitancoworking.Redes

import com.example.pry_appvitancoworking.InterfaceApi.ApiService
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

object RetrofitCliente{
    const val BASE_URL = "https://vitancoworking.grupoc.io/vitan_apis/"

    //las fotos que sube la web solo guardan el nombre (sala_123.jpg),
    //las de prueba traen la carpeta (img/salas/x.jpg)
    fun urlImagen(ruta: String): String {
        if (ruta.startsWith("http")) return ruta
        if (ruta.contains("/")) return BASE_URL + ruta
        return BASE_URL + "img/salas/" + ruta
    }

    private val jsonConfig = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
    }

    val apiService: ApiService by lazy {
        val contentType = "application/json".toMediaType()
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(jsonConfig.asConverterFactory(contentType))
            .build()
            .create(ApiService::class.java)
    }
}