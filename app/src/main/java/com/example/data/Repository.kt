package com.example.data

import android.content.Context
import androidx.room.Room
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import java.util.UUID

class TrashMasterRepository private constructor(context: Context) {

    private val database: TrashMasterDatabase = Room.databaseBuilder(
        context.applicationContext,
        TrashMasterDatabase::class.java,
        "trash_master_db"
    )
    .fallbackToDestructiveMigration()
    .build()

    val dao = database.trashMasterDao()

    // Current Session States
    private val _currentUserId = MutableStateFlow<String?>(null)
    val currentUserId: StateFlow<String?> = _currentUserId.asStateFlow()

    // Bins & History
    val allBins: Flow<List<BinEntity>> = dao.getAllBins()
    val allRewards: Flow<List<RewardEntity>> = dao.getAllRewards()
    val allDeposits: Flow<List<DepositEntity>> = dao.getAllDeposits()

    suspend fun getDepositsForCurrentUser(): Flow<List<DepositEntity>> {
        val uid = _currentUserId.value ?: "demo_user"
        return dao.getDepositsForUser(uid)
    }

    suspend fun getCurrentUserFlow(): Flow<UserEntity?> {
        val uid = _currentUserId.value ?: "demo_user"
        return dao.getUserById(uid)
    }

    companion object {
        @Volatile
        private var INSTANCE: TrashMasterRepository? = null

        fun getInstance(context: Context): TrashMasterRepository {
            return INSTANCE ?: synchronized(this) {
                val instance = TrashMasterRepository(context)
                INSTANCE = instance
                instance
            }
        }
    }

    // --- SEED DATA ---
    suspend fun seedInitialDataIfNecessary() {
        // Seed default bins
        val binsList = listOf(
            BinEntity(
                binId = "bin_cafeteria",
                name = "Cafeteria Eco-Bin",
                location = "Central Food Court",
                type = "Organic",
                fillPercent = 42,
                weightKg = 12.5,
                temperature = 21.4,
                isOnline = true,
                batteryPercent = 95
            ),
            BinEntity(
                binId = "bin_engineering",
                name = "Engineering Smart-Collector",
                location = "Block A Entrance",
                type = "Recyclable",
                fillPercent = 18,
                weightKg = 5.2,
                temperature = 19.8,
                isOnline = true,
                batteryPercent = 88
            ),
            BinEntity(
                binId = "bin_greenpark",
                name = "Green Park Outdoor Bin",
                location = "South Recreational Park",
                type = "General",
                fillPercent = 78,
                weightKg = 24.1,
                temperature = 25.1,
                isOnline = true,
                batteryPercent = 64
            )
        )
        dao.insertBins(binsList)

        // Seed rewards
        val rewardsList = listOf(
            RewardEntity(
                rewardId = "rew_coffee",
                title = "Free Organic Coffee",
                description = "Get a free medium organic coffee at the Campus Cafe.",
                pointsCost = 250,
                category = "Coffee",
                code = "CAF-ECO-998"
            ),
            RewardEntity(
                rewardId = "rew_transit",
                title = "$5 Transit Card Refill",
                description = "Deduct points to add $5 credit to your local eco-transit pass.",
                pointsCost = 600,
                category = "Transit",
                code = "TRN-GO-431"
            ),
            RewardEntity(
                rewardId = "rew_toothbrush",
                title = "Bamboo Toothbrush Pack",
                description = "Pick up a pair of sustainable bamboo fiber toothbrushes at the Campus Store.",
                pointsCost = 400,
                category = "Community",
                code = "SUSTAIN-902"
            ),
            RewardEntity(
                rewardId = "rew_shopping",
                title = "$10 Eco-Store Voucher",
                description = "A digital shopping voucher for participating zero-waste grocery stores.",
                pointsCost = 1000,
                category = "E-Voucher",
                code = "VOUCH-SHOP-111"
            )
        )
        // Only seed rewards if empty or not fully populated
        val existingRewards = dao.getAllRewards().first()
        if (existingRewards.isEmpty()) {
            dao.insertRewards(rewardsList)
        }

        // Seed a demo user
        val demoUser = UserEntity(
            userId = "demo_user",
            email = "demo@trashmaster.io",
            displayName = "Alex Green",
            pointsBalance = 350,
            totalDepositsWeightKg = 8.4,
            carbonOffsetKg = 10.0,
            mobileNumber = "+1234567890",
            bio = "Active eco-citizen in the central community district."
        )
        if (dao.getUserByIdSync("demo_user") == null) {
            dao.insertUser(demoUser)
        }
        
        if (_currentUserId.value == null) {
            _currentUserId.value = "demo_user"
        }
    }

    // --- AUTHENTICATION FLOWS (Simulated secure Firebase integration with OTP) ---
    suspend fun loginUser(mobileNumber: String, email: String, name: String): Boolean {
        // Find existing or create user by sanitised phone number
        val sanitisedId = mobileNumber.replace("+", "").replace(" ", "").trim()
        val existing = dao.getUserByIdSync(sanitisedId)
        if (existing != null) {
            _currentUserId.value = sanitisedId
        } else {
            val newUser = UserEntity(
                userId = sanitisedId,
                email = email.ifEmpty { "eco.citizen@trashmaster.io" },
                displayName = name.ifEmpty { "Eco Citizen" },
                pointsBalance = 0,
                totalDepositsWeightKg = 0.0,
                carbonOffsetKg = 0.0,
                mobileNumber = mobileNumber,
                bio = "Proud member of the Trash Master sustainability program!"
            )
            dao.insertUser(newUser)
            _currentUserId.value = sanitisedId
        }
        return true
    }

    suspend fun updateUserProfile(displayName: String, email: String, mobileNumber: String, bio: String): Boolean {
        val uid = _currentUserId.value ?: return false
        val user = dao.getUserByIdSync(uid) ?: return false
        val updatedUser = user.copy(
            displayName = displayName,
            email = email,
            mobileNumber = mobileNumber,
            bio = bio
        )
        dao.insertUser(updatedUser)
        return true
    }

    fun logout() {
        _currentUserId.value = null
    }

    // --- IOT DEPOSIT EMULATOR (AWS IoT Core Simulator Bridge) ---
    /**
     * Simulates depositing waste into a smart bin, acting as the AWS IoT Core transmission link.
     * Checks if waste type is validated (Organic & Plastic / Non-degradable) or rejected (Food waste, Metal waste).
     */
    suspend fun simulateIoTDeposit(binId: String, weightKg: Double, customWasteType: String): DepositEntity? {
        if (customWasteType.equals("Food Waste", ignoreCase = true) || customWasteType.equals("Metal Waste", ignoreCase = true)) {
            throw IllegalArgumentException("Validation Error: This system only validates Organic Waste and Plastic/Non-degradable products. Food Waste or Metal Waste is not allowed to prevent contaminate risks and invalid calculations.")
        }

        val bin = dao.getBinByIdSync(binId) ?: return null
        val currentUserIdVal = _currentUserId.value ?: "demo_user"
        val user = dao.getUserByIdSync(currentUserIdVal) ?: return null

        // Points & Carbon offsets calculations
        val pointsMultiplier = when {
            customWasteType.contains("Organic", ignoreCase = true) -> 30
            customWasteType.contains("Plastic", ignoreCase = true) || customWasteType.contains("Non-degradable", ignoreCase = true) -> 50
            else -> 10
        }
        val carbonMultiplier = when {
            customWasteType.contains("Organic", ignoreCase = true) -> 0.8
            customWasteType.contains("Plastic", ignoreCase = true) || customWasteType.contains("Non-degradable", ignoreCase = true) -> 1.5
            else -> 0.2
        }

        val pointsEarned = (weightKg * pointsMultiplier).toInt().coerceAtLeast(1)
        val carbonOffsetEarned = weightKg * carbonMultiplier

        // Update Bin IoT shadow state
        val updatedWeight = bin.weightKg + weightKg
        val capacityKg = when (bin.type) {
            "Organic" -> 30.0
            "Recyclable" -> 20.0
            else -> 40.0
        }
        val calculatedFill = ((updatedWeight / capacityKg) * 100).toInt().coerceIn(0, 100)

        val updatedBin = bin.copy(
            weightKg = updatedWeight,
            fillPercent = calculatedFill,
            temperature = bin.temperature + (0.1..0.4).random() - (0.0..0.2).random(), // Ambient fluctuation
            batteryPercent = (bin.batteryPercent - 1).coerceAtLeast(5)
        )
        dao.insertBin(updatedBin)

        // Update User stats
        val updatedUser = user.copy(
            pointsBalance = user.pointsBalance + pointsEarned,
            totalDepositsWeightKg = user.totalDepositsWeightKg + weightKg,
            carbonOffsetKg = user.carbonOffsetKg + carbonOffsetEarned
        )
        dao.insertUser(updatedUser)

        // Record the transaction ledger
        val deposit = DepositEntity(
            userId = currentUserIdVal,
            binId = binId,
            binName = bin.name,
            weightKg = weightKg,
            pointsEarned = pointsEarned,
            timestamp = System.currentTimeMillis(),
            wasteType = customWasteType
        )
        dao.insertDeposit(deposit)

        return deposit
    }

    suspend fun emptyBin(binId: String): Boolean {
        val bin = dao.getBinByIdSync(binId) ?: return false
        val updatedBin = bin.copy(
            weightKg = 0.0,
            fillPercent = 0,
            temperature = 18.5
        )
        dao.insertBin(updatedBin)
        return true
    }

    // --- REWARDS REDEMPTION ENGINE ---
    suspend fun redeemRewardItem(rewardId: String): RewardEntity? {
        val currentUserIdVal = _currentUserId.value ?: "demo_user"
        val user = dao.getUserByIdSync(currentUserIdVal) ?: return null
        val rewards = dao.getAllRewards().first()
        val reward = rewards.find { it.rewardId == rewardId } ?: return null

        if (user.pointsBalance >= reward.pointsCost && !reward.isRedeemed) {
            // Deduct points
            val updatedUser = user.copy(
                pointsBalance = user.pointsBalance - reward.pointsCost
            )
            dao.insertUser(updatedUser)

            // Generate secure redemption coupon code
            val redemptionCode = "SEC-TM-${UUID.randomUUID().toString().take(6).uppercase()}"
            val updatedReward = reward.copy(
                isRedeemed = true,
                code = redemptionCode,
                timestampRedeemed = System.currentTimeMillis()
            )
            
            // Overwrite in db
            dao.insertRewards(listOf(updatedReward))
            return updatedReward
        }
        return null
    }

    suspend fun resetAllData() {
        // Deletes and recreates database or resets state
        // Let's seed fresh data
        _currentUserId.value = "demo_user"
        val user = UserEntity(
            userId = "demo_user",
            email = "demo@trashmaster.io",
            displayName = "Alex Green",
            pointsBalance = 350,
            totalDepositsWeightKg = 8.4,
            carbonOffsetKg = 10.0
        )
        dao.insertUser(user)

        // Reset bins
        seedInitialDataIfNecessary()
    }
}

// Random helper extension for ambient temperature fluctuations
private fun ClosedRange<Double>.random() =
    java.util.concurrent.ThreadLocalRandom.current().nextDouble(start, endInclusive)
