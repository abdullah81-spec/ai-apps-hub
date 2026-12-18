package com.example.cad.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import android.content.Context
import com.example.cad.engine.CadMaterial
import com.example.cad.engine.CadPart
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Entity(tableName = "cad_parts")
data class CadPartEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val description: String,
    val materialName: String,
    val featuresJson: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Dao
interface CadPartDao {
    @Query("SELECT * FROM cad_parts ORDER BY updatedAt DESC")
    fun observeAllParts(): Flow<List<CadPartEntity>>

    @Query("SELECT COUNT(*) FROM cad_parts")
    suspend fun countParts(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPart(part: CadPartEntity): Long

    @Query("DELETE FROM cad_parts WHERE id = :id")
    suspend fun deletePartById(id: Long)
}

@Database(entities = [CadPartEntity::class], version = 1, exportSchema = false)
abstract class CadDatabase : RoomDatabase() {
    abstract fun cadPartDao(): CadPartDao

    companion object {
        @Volatile
        private var INSTANCE: CadDatabase? = null

        fun getInstance(context: Context): CadDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CadDatabase::class.java,
                    "solidcad_parts.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

class CadRepository(private val dao: CadPartDao) {

    val allParts: Flow<List<CadPart>> = dao.observeAllParts().map { list ->
        list.map { it.toDomain() }
    }

    suspend fun seedDefaultsIfEmpty(): List<CadPart> {
        if (dao.countParts() == 0) {
            val inserted = mutableListOf<CadPart>()
            val baseTime = System.currentTimeMillis()
            CadTemplates.allTemplates.take(4).forEachIndexed { idx, template ->
                val timed = template.copy(updatedAt = baseTime - idx * 60_000L)
                val newId = dao.upsertPart(timed.toEntity())
                inserted.add(timed.copy(id = newId))
            }
            return inserted
        }
        return emptyList()
    }

    suspend fun savePart(part: CadPart): Long {
        val updated = part.copy(updatedAt = System.currentTimeMillis())
        return dao.upsertPart(updated.toEntity())
    }

    suspend fun deletePart(id: Long) {
        dao.deletePartById(id)
    }

    private fun CadPartEntity.toDomain(): CadPart = CadPart(
        id = id,
        name = name,
        description = description,
        material = runCatching { CadMaterial.valueOf(materialName) }.getOrDefault(CadMaterial.STEEL),
        features = CadJsonCodec.decodeFeatures(featuresJson),
        updatedAt = updatedAt
    )

    private fun CadPart.toEntity(): CadPartEntity = CadPartEntity(
        id = id,
        name = name,
        description = description,
        materialName = material.name,
        featuresJson = CadJsonCodec.encodeFeatures(features),
        updatedAt = updatedAt
    )
}
