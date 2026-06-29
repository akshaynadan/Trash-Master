package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BinEntity
import com.example.data.DepositEntity
import com.example.data.RewardEntity
import com.example.data.TrashMasterRepository
import com.example.data.UserEntity
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TrashMasterViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = TrashMasterRepository.getInstance(application)

    // Flow of current active user ID
    val currentUserId: StateFlow<String?> = repository.currentUserId

    // Reactive flow of user entity
    val currentUser: StateFlow<UserEntity?> = repository.currentUserId
        .flatMapLatest { uid ->
            if (uid != null) {
                repository.getCurrentUserFlow()
            } else {
                flowOf(null)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Bins, History, & Rewards list
    val bins: StateFlow<List<BinEntity>> = repository.allBins
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val rewards: StateFlow<List<RewardEntity>> = repository.allRewards
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val deposits: StateFlow<List<DepositEntity>> = repository.allDeposits
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Simulated states
    private val _iotSimulateInProgress = MutableStateFlow(false)
    val iotSimulateInProgress = _iotSimulateInProgress.asStateFlow()

    private val _recentDepositSuccess = MutableStateFlow<DepositEntity?>(null)
    val recentDepositSuccess = _recentDepositSuccess.asStateFlow()

    private val _errorMessage = MutableSharedFlow<String>()
    val errorMessage: SharedFlow<String> = _errorMessage.asSharedFlow()

    init {
        viewModelScope.launch {
            // Seed initial data to populate bins and rewards instantly
            repository.seedInitialDataIfNecessary()
        }
    }

    // Authentication Actions
    fun login(mobileNumber: String, email: String, name: String) {
        viewModelScope.launch {
            if (mobileNumber.length >= 7) {
                repository.loginUser(mobileNumber, email, name)
            } else {
                _errorMessage.emit("Please enter a valid mobile number (minimum 7 digits).")
            }
        }
    }

    fun updateProfile(displayName: String, email: String, mobileNumber: String, bio: String) {
        viewModelScope.launch {
            if (displayName.trim().isEmpty()) {
                _errorMessage.emit("Display Name cannot be empty.")
                return@launch
            }
            if (mobileNumber.trim().isEmpty()) {
                _errorMessage.emit("Mobile Number cannot be empty.")
                return@launch
            }
            val success = repository.updateUserProfile(displayName, email, mobileNumber, bio)
            if (success) {
                _errorMessage.emit("Profile updated successfully!")
            } else {
                _errorMessage.emit("Failed to update profile.")
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
        }
    }

    // IoT Deposit Simulation Action
    fun simulateTrashDeposit(binId: String, weightKg: Double, customWasteType: String) {
        viewModelScope.launch {
            _iotSimulateInProgress.value = true
            // Simulate AWS IoT Core processing network lag (e.g. 1.2 seconds)
            delay(1200)
            try {
                val deposit = repository.simulateIoTDeposit(binId, weightKg, customWasteType)
                if (deposit != null) {
                    _recentDepositSuccess.value = deposit
                } else {
                    _errorMessage.emit("Error registering deposit. Bin not found.")
                }
            } catch (e: Exception) {
                _errorMessage.emit("${e.message}")
            } finally {
                _iotSimulateInProgress.value = false
            }
        }
    }

    fun emptyBin(binId: String) {
        viewModelScope.launch {
            val success = repository.emptyBin(binId)
            if (success) {
                _errorMessage.emit("Smart Bin emptied successfully! Alerts cleared.")
            } else {
                _errorMessage.emit("Failed to empty the smart bin.")
            }
        }
    }

    fun dismissDepositPopup() {
        _recentDepositSuccess.value = null
    }

    // Reward Redemption Action
    fun redeemReward(rewardId: String) {
        viewModelScope.launch {
            val success = repository.redeemRewardItem(rewardId)
            if (success == null) {
                _errorMessage.emit("Insufficient points or reward already redeemed.")
            }
        }
    }

    // Reset Sandbox State
    fun resetSandbox() {
        viewModelScope.launch {
            repository.resetAllData()
        }
    }
}
