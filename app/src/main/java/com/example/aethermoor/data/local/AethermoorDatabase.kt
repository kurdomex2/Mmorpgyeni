package com.example.aethermoor.data.local

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "characters")
data class CharacterSaveEntity(
    @PrimaryKey val id: String,
    val serverId: String,
    val name: String,
    val faction: String,
    val race: String,
    val heroClass: String,
    val hairColorHex: Long,
    val skinToneIndex: Int,
    val level: Int,
    val xp: Long,
    val restXpPool: Long,
    val gold: Long,
    val diamonds: Int,
    val factionPoints: Int,
    val skillPoints: Int,
    val zoneId: String,
    val posX: Float,
    val posY: Float,
    val inventoryJson: String,
    val equipmentJson: String,
    val skillLevelsJson: String,
    val questsJson: String,
    val petsJson: String,
    val mountsJson: String,
    val lifeSkillsJson: String,
    val achievementsJson: String,
    val activeTitleId: String?,
    val enhancePity: Int,
    val dailyDungeonRuns: Int,
    val socialStateJson: String = "{}",
    val lastSavedMs: Long
)

@Dao
interface CharacterDao {
    @Query("SELECT * FROM characters WHERE serverId = :serverId ORDER BY lastSavedMs DESC")
    fun observeCharactersForServer(serverId: String): Flow<List<CharacterSaveEntity>>

    @Query("SELECT * FROM characters ORDER BY lastSavedMs DESC")
    fun observeAllCharacters(): Flow<List<CharacterSaveEntity>>

    @Query("SELECT * FROM characters WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): CharacterSaveEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(character: CharacterSaveEntity)

    @Query("DELETE FROM characters WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Database(entities = [CharacterSaveEntity::class], version = 2, exportSchema = false)
abstract class AethermoorDatabase : RoomDatabase() {
    abstract fun characterDao(): CharacterDao

    companion object {
        @Volatile
        private var INSTANCE: AethermoorDatabase? = null

        fun getInstance(context: Context): AethermoorDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AethermoorDatabase::class.java,
                    "aethermoor_offline_core.db"
                ).fallbackToDestructiveMigration(true).build().also { INSTANCE = it }
            }
        }
    }
}
