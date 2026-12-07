package mx.edu.utez.detectormovimientos


import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST


interface MovimientoApiService {
    @POST("movimientos")
    suspend fun registrarMovimiento(@Body request: MovimientoRequest): Response<Unit>
}