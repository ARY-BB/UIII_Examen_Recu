package mx.edu.utez.detectormovimientos.ui.theme


import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mx.edu.utez.detectormovimientos.AppDatabase
import mx.edu.utez.detectormovimientos.MovimientoBruscoEntity
import mx.edu.utez.detectormovimientos.RetrofitClient
import mx.edu.utez.detectormovimientos.data.repository.MovimientoRepository
import mx.edu.utez.detectormovimientos.data.repository.ResultadoEnvio
import mx.edu.utez.detectormovimientos.ui.MovimientoUiState

import kotlin.math.sqrt

class MovimientoViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: MovimientoRepository

    private val _uiState = MutableStateFlow(MovimientoUiState())
    val uiState: StateFlow<MovimientoUiState> = _uiState.asStateFlow()

    val historialMovimientos: StateFlow<List<MovimientoBruscoEntity>>

    private var ultimoEnvioTimestamp: Long = 0L
    private val cooldownMs = 2000L // 2 segundos entre registros

    companion object {
        private const val GRAVEDAD_ESTANDAR = 9.80665f
    }

    init {
        val dao = AppDatabase.getDatabase(application).movimientoDao()
        repository = MovimientoRepository(dao, RetrofitClient.apiService)

        historialMovimientos = repository.historialMovimientos.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    fun actualizarUmbral(nuevoUmbral: Float) {
        _uiState.update { it.copy(umbralMs2 = nuevoUmbral) }
    }

    fun procesarLecturaAcelerometro(x: Float, y: Float, z: Float) {
        // Fórmula: a = sqrt(x^2 + y^2 + z^2)
        val aceleracionNeta = sqrt((x * x) + (y * y) + (z * z))
        val fuerzaG = aceleracionNeta / GRAVEDAD_ESTANDAR
        val umbralActual = _uiState.value.umbralMs2
        val superaUmbral = aceleracionNeta > umbralActual

        _uiState.update {
            it.copy(
                aceleracionActualMs2 = aceleracionNeta,
                fuerzaGActual = fuerzaG,
                alertaActiva = superaUmbral
            )
        }

        // Regla de registro con cooldown de 2 segundos
        val ahora = System.currentTimeMillis()
        if (superaUmbral && (ahora - ultimoEnvioTimestamp) >= cooldownMs) {
            ultimoEnvioTimestamp = ahora
            registrarEvento(fuerzaG, aceleracionNeta, umbralActual)
        }
    }

    private fun registrarEvento(fuerzaG: Float, aceleracionMs2: Float, umbralMs2: Float) {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update {
                it.copy(
                    mostrarBannerRed = true,
                    mensajeEstadoRed = "Enviando movimiento al servidor...",
                    esErrorRed = false
                )
            }

            when (val resultado =
                repository.registrarYEnviarMovimiento(fuerzaG, aceleracionMs2, umbralMs2)) {
                is ResultadoEnvio.Exito -> {
                    _uiState.update {
                        it.copy(
                            mostrarBannerRed = true,
                            mensajeEstadoRed = "Enviado correctamente al servidor",
                            esErrorRed = false
                        )
                    }
                }

                is ResultadoEnvio.ErrorConexion -> {
                    _uiState.update {
                        it.copy(
                            mostrarBannerRed = true,
                            mensajeEstadoRed = resultado.mensaje,
                            esErrorRed = true
                        )
                    }
                }
            }
        }
    }
}