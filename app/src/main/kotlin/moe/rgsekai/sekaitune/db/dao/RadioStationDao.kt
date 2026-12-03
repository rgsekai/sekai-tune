/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import moe.rgsekai.sekaitune.db.entities.RadioStationEntity

@Dao
interface RadioStationDao {

    @Upsert
    suspend fun favorite(station: RadioStationEntity)

    @Query("DELETE FROM radio_station WHERE stationUuid = :stationUuid")
    suspend fun unfavorite(stationUuid: String)

    @Query("SELECT * FROM radio_station ORDER BY addedAt DESC")
    fun observeFavorites(): Flow<List<RadioStationEntity>>

    @Query("SELECT stationUuid FROM radio_station")
    fun observeFavoriteUuids(): Flow<List<String>>
}
