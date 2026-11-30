package com.example.pry_appvitancoworking.Presentador

import android.util.Patterns
import com.example.pry_appvitancoworking.Modelo.Cls_ModeloRegistro
import com.example.pry_appvitancoworking.Vista.RegistroActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

//A02 Crear cuenta: cliente o empresa; la empresa no lleva apellidos
class Cls_RegistroPresentador(private val vista: RegistroActivity) {
    private val modelo = Cls_ModeloRegistro()

    //Cuando el usuario cambia el tipo de cuenta
    fun cambiarTipo(esEmpresa: Boolean) {
        //con empresa se desactivan (y se limpian) los apellidos
        vista.activarApellidos(!esEmpresa)
    }

    //Solo letras (con acentos y ñ), espacios y puntos: "Huejutla de Reyes"
    private val soloLetras = Regex("""^[\p{L} .]+$""")
    //Al menos una letra; acepta números: "Colonia 20 de Noviembre"
    private val conLetras = Regex(""".*\p{L}.*""")

    fun crearCuenta(esEmpresa: Boolean, nombre: String, ap: String, am: String, correo: String,
                    telefono: String, calle: String, colonia: String, cp: String, ciudad: String,
                    contrasena: String, pregunta: String, respuesta: String) {
        val tipo = if (esEmpresa) "empresa" else "cliente"

        //1 Validaciones (la API vuelve a revisar lo mismo)
        if (nombre.isEmpty()) {
            vista.mostrarErrorCampo("nombre", "Escribe el nombre")
            return
        }
        //La empresa puede llevar números ("Coworking 360"), la persona no
        if (!esEmpresa && !nombre.matches(soloLetras)) {
            vista.mostrarErrorCampo("nombre", "El nombre solo puede llevar letras")
            return
        }
        if (!esEmpresa && ap.isEmpty()) {
            vista.mostrarErrorCampo("ap", "Escribe el apellido paterno")
            return
        }
        if (!esEmpresa && !ap.matches(soloLetras)) {
            vista.mostrarErrorCampo("ap", "El apellido solo puede llevar letras")
            return
        }
        //El materno es opcional: solo se revisa si escribió algo
        if (!esEmpresa && am.isNotEmpty() && !am.matches(soloLetras)) {
            vista.mostrarErrorCampo("am", "El apellido solo puede llevar letras")
            return
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(correo).matches()) {
            vista.mostrarErrorCampo("correo", "El correo no es valido")
            return
        }
        if (telefono.length != 10) {
            vista.mostrarErrorCampo("telefono", "El teléfono debe tener 10 dígitos")
            return
        }

        //domicilio: calle, colonia, codigo postal (5 numeros) y ciudad
        if (calle.isEmpty()) {
            vista.mostrarErrorCampo("calle", "Escribe la calle y número")
            return
        }
        if (colonia.isEmpty()) {
            vista.mostrarErrorCampo("colonia", "Escribe la colonia")
            return
        }
        if (!colonia.matches(conLetras)) {
            vista.mostrarErrorCampo("colonia", "La colonia debe llevar letras")
            return
        }
        if (cp.length != 5) {
            vista.mostrarErrorCampo("cp", "El código postal debe tener 5 dígitos")
            return
        }
        if (ciudad.isEmpty()) {
            vista.mostrarErrorCampo("ciudad", "Escribe la ciudad")
            return
        }
        if (!ciudad.matches(soloLetras)) {
            vista.mostrarErrorCampo("ciudad", "La ciudad solo puede llevar letras")
            return
        }
        if (contrasena.length < 8) {
            vista.mostrarErrorCampo("contrasena", "Mínimo 8 caracteres")
            return
        }
        if (respuesta.isEmpty()) {
            vista.mostrarErrorCampo("respuesta", "Escribe la respuesta a tu pregunta")
            return
        }

        //2 Mandar a registro.php (empresa manda los apellidos vacios y la API los guarda en NULL)
        vista.mostrarCargando(true)
        CoroutineScope(Dispatchers.Main).launch {
            try {
                val resultado = withContext(Dispatchers.IO) {
                    modelo.crearCuenta(tipo, nombre, if (esEmpresa) "" else ap, if (esEmpresa) "" else am,
                        correo, telefono, calle, colonia, cp, ciudad, contrasena, pregunta, respuesta)
                }
                vista.mostrarCargando(false)
                vista.mostrarMensaje(resultado.mensaje)
                if (resultado.exito) {
                    //regresa al login
                    vista.regresarAlLogin()
                }
            } catch (e: Exception) {
                vista.mostrarCargando(false)
                vista.mostrarMensaje("Revisa tu conexión a internet")
            }
        }
    }
}
