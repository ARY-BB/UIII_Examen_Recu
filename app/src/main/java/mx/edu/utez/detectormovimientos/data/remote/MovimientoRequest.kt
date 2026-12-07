package mx.edu.utez.detectormovimientos


data class MovimientoRequest(
    val fuerzaG: Float,
    val aceleracionMs2: Float,
    val umbralConfiguradoMs2: Float,
    val timestamp: Long
)