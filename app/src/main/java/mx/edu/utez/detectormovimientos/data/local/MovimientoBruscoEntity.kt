package mx.edu.utez.detectormovimientos

import androidx.room.Entity
import androidx.room.PrimaryKey


@Entity(tableName = "movimientos_bruscos")
data class MovimientoBruscoEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val fuerzaG: Float,
    val aceleracionMs2: Float,
    val umbralConfiguradoMs2: Float,
    val timestamp: Long,
    val enviadoServidor: Boolean
)