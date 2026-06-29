package com.example.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

// --- ENTITIES ---

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val userId: String,
    val email: String,
    val displayName: String,
    val pointsBalance: Int,
    val totalDepositsWeightKg: Double,
    val carbonOffsetKg: Double,
    val mobileNumber: String = "",
    val bio: String = ""
)

@Entity(tableName = "bins")
data class BinEntity(
    @PrimaryKey val binId: String,
    val name: String,
    val location: String,
    val type: String, // "Recyclable", "Organic", "General"
    val fillPercent: Int,
    val weightKg: Double,
    val temperature: Double,
    val isOnline: Boolean,
    val batteryPercent: Int
)

@Entity(tableName = "deposits")
data class DepositEntity(
    @PrimaryKey(autoGenerate = true) val depositId: Int = 0,
    val userId: String,
    val binId: String,
    val binName: String,
    val weightKg: Double,
    val pointsEarned: Int,
    val timestamp: Long,
    val wasteType: String
)

@Entity(tableName = "rewards")
data class RewardEntity(
    @PrimaryKey val rewardId: String,
    val title: String,
    val description: String,
    val pointsCost: Int,
    val category: String, // "Coffee", "Transit", "E-Voucher", "Community"
    val code: String, // Secure redemption coupon code
    val isRedeemed: Boolean = false,
    val timestampRedeemed: Long = 0L
)

// --- DAO ---

@Dao
interface TrashMasterDao {
    // User Queries
    @Query("SELECT * FROM users WHERE userId = :userId LIMIT 1")
    fun getUserById(userId: String): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE userId = :userId LIMIT 1")
    suspend fun getUserByIdSync(userId: String): UserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserEntity)

    // Bin Queries
    @Query("SELECT * FROM bins")
    fun getAllBins(): Flow<List<BinEntity>>

    @Query("SELECT * FROM bins WHERE binId = :binId LIMIT 1")
    suspend fun getBinByIdSync(binId: String): BinEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBins(bins: List<BinEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBin(bin: BinEntity)

    // Deposit Queries
    @Query("SELECT * FROM deposits ORDER BY timestamp DESC")
    fun getAllDeposits(): Flow<List<DepositEntity>>

    @Query("SELECT * FROM deposits WHERE userId = :userId ORDER BY timestamp DESC")
    fun getDepositsForUser(userId: String): Flow<List<DepositEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDeposit(deposit: DepositEntity)

    // Reward Queries
    @Query("SELECT * FROM rewards")
    fun getAllRewards(): Flow<List<RewardEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRewards(rewards: List<RewardEntity>)

    @Query("UPDATE rewards SET isRedeemed = 1, timestampRedeemed = :timestamp, code = :code WHERE rewardId = :rewardId")
    suspend fun redeemReward(rewardId: String, code: String, timestamp: Long)
}

// --- DATABASE ---

@Database(
    entities = [UserEntity::class, BinEntity::class, DepositEntity::class, RewardEntity::class],
    version = 2,
    exportSchema = false
)
abstract class TrashMasterDatabase : RoomDatabase() {
    abstract fun trashMasterDao(): TrashMasterDao
}
