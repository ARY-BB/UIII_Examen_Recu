package mx.edu.utez.detectormovimientos.data.repository

import kotlinx.coroutines.flow.Flow
import mx.edu.utez.detectormovimientos.MovimientoApiService
import mx.edu.utez.detectormovimientos.MovimientoBruscoEntity
import mx.edu.utez.detectormovimientos.MovimientoDao
import mx.edu.utez.detectormovimientos.MovimientoRequest

import retrofit2.HttpException
import java.io.IOException

sealed class ResultadoEnvio {
    data object Exito : ResultadoEnvio()
    data class ErrorConexion(val mensaje: String) : ResultadoEnvio()
}

class MovimientoRepository(
    private val dao: MovimientoDao,
    private val apiService: MovimientoApiService
) {
    val historialMovimientos: Flow<List<MovimientoBruscoEntity>> = dao.obtenerMovimientosDesc()

    suspend fun registrarYEnviarMovimiento(
        fuerzaG: Float,
        aceleracionMs2: Float,
        umbralConfiguradoMs2: Float
    ): ResultadoEnvio {
        val timestampActual = System.currentTimeMillis()

        val entidad = MovimientoBruscoEntity(
            fuerzaG = fuerzaG,
            aceleracionMs2 = aceleracionMs2,
            umbralConfiguradoMs2 = umbralConfiguradoMs2,
            timestamp = timestampActual,
            enviadoServidor = false
        )
        val rowId = dao.insertarMovimiento(entidad).toInt()

        val request = MovimientoRequest(
            fuerzaG = fuerzaG,
            aceleracionMs2 = aceleracionMs2,
            umbralConfiguradoMs2 = umbralConfiguradoMs2,
            timestamp = timestampActual
        )

        return try {
            val response = apiService.registrarMovimiento(request)
            if (response.isSuccessful) {
                dao.actualizarEstadoEnvio(id = rowId, enviado = true)
                ResultadoEnvio.Exito
            } else {
                throw HttpException(response)
            }
        } catch (e: IOException) {
            ResultadoEnvio.ErrorConexion("Error de conexión con el servidor (Guardado localmente)")
        } catch (e: HttpException) {
            ResultadoEnvio.ErrorConexion("Error del servidor HTTP ${e.code()} (Guardado localmente)")
        } catch (e: Exception) {
            ResultadoEnvio.ErrorConexion("Error inesperado al enviar: ${e.localizedMessage ?: "Desconocido"}")
        }
    }
}