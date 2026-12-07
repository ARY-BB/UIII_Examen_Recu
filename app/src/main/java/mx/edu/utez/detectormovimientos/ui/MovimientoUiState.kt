package mx.edu.utez.detectormovimientos.ui

data class MovimientoUiState(
    val aceleracionActualMs2: Float = 9.81f,
    val fuerzaGActual: Float = 1.00f,
    val umbralMs2: Float = 18.0f,
    val alertaActiva: Boolean = false,
    val mensajeEstadoRed: String = "",
    val esErrorRed: Boolean = false,
    val mostrarBannerRed: Boolean = false
)