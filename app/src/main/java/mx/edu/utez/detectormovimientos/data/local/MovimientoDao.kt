package mx.edu.utez.detectormovimientos



import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

import kotlinx.coroutines.flow.Flow

@Dao
interface MovimientoDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarMovimiento(movimiento: MovimientoBruscoEntity): Long

    @Query("SELECT * FROM movimientos_bruscos ORDER BY timestamp DESC")
    fun obtenerMovimientosDesc(): Flow<List<MovimientoBruscoEntity>>

    @Query("UPDATE movimientos_bruscos SET enviadoServidor = :enviado WHERE id = :id")
    suspend fun actualizarEstadoEnvio(id: Int, enviado: Boolean)
}