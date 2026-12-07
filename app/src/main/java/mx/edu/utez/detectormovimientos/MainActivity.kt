package mx.edu.utez.detectormovimientos

import mx.edu.utez.detectormovimientos.ui.theme.DetectorScreen

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import mx.edu.utez.detectormovimientos.ui.theme.DetectorMovimientosTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DetectorMovimientosTheme {
                DetectorScreen()
            }
        }
    }
}