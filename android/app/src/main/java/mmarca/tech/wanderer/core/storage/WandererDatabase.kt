package mmarca.tech.wanderer.core.storage

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase

@Entity(tableName = "cached_response")
data class CachedResponse(
    @PrimaryKey val cacheKey: String,
    val body: String,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Dao
interface CacheDao {
    @Query("SELECT * FROM cached_response WHERE cacheKey = :key")
    suspend fun get(key: String): CachedResponse?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(response: CachedResponse)

    @Query("DELETE FROM cached_response")
    suspend fun clear()
}

@Database(
    entities = [CachedResponse::class],
    version = 1,
    exportSchema = true,
)
abstract class WandererDatabase : RoomDatabase() {
    abstract fun cacheDao(): CacheDao

    companion object {
        fun create(context: Context): WandererDatabase =
            Room.databaseBuilder(
                context,
                WandererDatabase::class.java,
                "wanderer.db",
            ).build()
    }
}
