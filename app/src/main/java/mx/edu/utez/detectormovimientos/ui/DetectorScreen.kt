package mx.edu.utez.detectormovimientos.ui.theme


import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import mx.edu.utez.detectormovimientos.MovimientoBruscoEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetectorScreen(viewModel: MovimientoViewModel = viewModel()) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val historial by viewModel.historialMovimientos.collectAsStateWithLifecycle()

    // Gestión del ciclo de vida del Acelerómetro
    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        val sensorListener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                event?.let {
                    viewModel.procesarLecturaAcelerometro(
                        x = it.values[0],
                        y = it.values[1],
                        z = it.values[2]
                    )
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        accelerometer?.let {
            sensorManager.registerListener(
                sensorListener,
                it,
                SensorManager.SENSOR_DELAY_UI
            )
        }

        onDispose {
            sensorManager.unregisterListener(sensorListener)
        }
    }

    val colorTarjetaPrincipal by animateColorAsState(
        targetValue = if (uiState.alertaActiva) Color(0xFFD32F2F) else Color(0xFF1E88E5),
        label = "colorAlerta"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Detector de Movimientos Bruscos",
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Indicador Principal en Tiempo Real (Fuerza G y m/s²)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = colorTarjetaPrincipal),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (uiState.alertaActiva) "¡MOVIMIENTO BRUSCO DETECTADO!" else "FUERZA G ACTUAL",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = String.format(Locale.US, "%.2f G", uiState.fuerzaGActual),
                        color = Color.White,
                        fontSize = 48.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = String.format(Locale.US, "%.2f m/s²", uiState.aceleracionActualMs2),
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 18.sp
                    )
                }
            }

            // 2. Indicador de Estado de Red / Servidor (solo visible tras superar el umbral)
            if (uiState.mostrarBannerRed) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            color = if (uiState.esErrorRed) Color(0xFFFFEBEE) else Color(0xFFE8F5E9),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .padding(12.dp)
                ) {
                    Text(
                        text = uiState.mensajeEstadoRed,
                        color = if (uiState.esErrorRed) Color(0xFFC62828) else Color(0xFF2E7D32),
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp
                    )
                }
            }

            // 3. Slider de Sensibilidad en m/s²
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Umbral de Sensibilidad",
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = String.format(Locale.US, "%.1f m/s²", uiState.umbralMs2),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = uiState.umbralMs2,
                        onValueChange = { viewModel.actualizarUmbral(it) },
                        valueRange = 10.0f..50.0f
                    )
                    Text(
                        text = "Reposo normal: ~9.8 m/s² (1.0 G)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 4. Historial en Room (LazyColumn)
            Text(
                text = "Historial de Movimientos (${historial.size})",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(historial, key = { it.id }) { movimiento ->
                    MovimientoItemCard(movimiento)
                }
            }
        }
    }
}

@Composable
fun MovimientoItemCard(movimiento: MovimientoBruscoEntity) {
    val formatter = remember { SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()) }
    val fechaTexto = formatter.format(Date(movimiento.timestamp))

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = String.format(
                        Locale.US,
                        "%.2f G  (%.2f m/s²)",
                        movimiento.fuerzaG,
                        movimiento.aceleracionMs2
                    ),
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Text(
                    text = "Umbral: ${String.format(Locale.US, "%.1f", movimiento.umbralConfiguradoMs2)} m/s² • $fechaTexto",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Badge(
                containerColor = if (movimiento.enviadoServidor) Color(0xFF2E7D32) else Color(0xFFD32F2F)
            ) {
                Text(
                    text = if (movimiento.enviadoServidor) "Enviado" else "Local",
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}