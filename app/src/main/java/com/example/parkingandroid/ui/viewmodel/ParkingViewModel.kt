package com.example.parkingandroid.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.parkingandroid.data.model.ParkingSpot
import com.example.parkingandroid.data.model.SpotStatus
import com.example.parkingandroid.data.remote.DetectionResult
import com.example.parkingandroid.data.repository.ParkingRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.take

class ParkingViewModel : ViewModel() {

    private val repository = ParkingRepository()

    // ─── Spot listesi (tek source-of-truth) ──────────────────────────────────
    private val _spots = MutableStateFlow(buildInitialSpots())
    val spots: StateFlow<List<ParkingSpot>> = _spots.asStateFlow()

    // ─── Aktif rezervasyon ───────────────────────────────────────────────────
    private val _activeReservationSpotId = MutableStateFlow<Int?>(null)
    val activeReservationSpotId: StateFlow<Int?> = _activeReservationSpotId.asStateFlow()

    private var reservingUserEmail: String? = null

    // ─── Geri sayım ──────────────────────────────────────────────────────────
    private val _remainingSeconds = MutableStateFlow(15 * 60)
    val remainingSeconds: StateFlow<Int> = _remainingSeconds.asStateFlow()

    // ─── E-posta doğrulama ───────────────────────────────────────────────────
    private val _showVerificationInput = MutableStateFlow(false)
    val showVerificationInput: StateFlow<Boolean> = _showVerificationInput.asStateFlow()

    private val _verificationCode = MutableStateFlow<String?>(null)
    /** Test modu: kod UI'da gösterilir. Prodüksiyonda bu state'i gösterme. */
    val verificationCode: StateFlow<String?> = _verificationCode.asStateFlow()

    private val _verificationError = MutableStateFlow<String?>(null)
    val verificationError: StateFlow<String?> = _verificationError.asStateFlow()

    // ─── Backend bağlantı durumu ──────────────────────────────────────────────
    private val _backendConnected = MutableStateFlow(false)
    val backendConnected: StateFlow<Boolean> = _backendConnected.asStateFlow()

    private var timerJob: kotlinx.coroutines.Job? = null
    private var codeAlreadyTriggered = false

    init { startBackendStream() }

    // ── 15 saniyede bir backend'den güncelleme – otomatik yeniden bağlanma ───
    private var currentFrame = 0
    private val FRAME_STEP = 450 // 30fps × 15sn

    private fun startBackendStream() {
        viewModelScope.launch(Dispatchers.IO) {
            while (true) {
                try {
                    val result = repository.getSnapshot("demo1.mp4", currentFrame)
                    if (result != null) {
                        _backendConnected.value = true
                        processBackendUpdate(result)
                        currentFrame += FRAME_STEP // İlerle
                    } else {
                        currentFrame = 0 // Video bitti → başa dön
                    }
                } catch (e: Exception) {
                    currentFrame = 0 // Hata → başa dön
                    _backendConnected.value = false
                    android.util.Log.w("ParkingVM", "Güncelleme: ${e.message}")
                }
                delay(60_000)
            }
        }
    }

    // ── Backend verisini işle ─────────────────────────────────────────────────
    private fun processBackendUpdate(result: DetectionResult) {
        val activeId   = _activeReservationSpotId.value
        val backendMap = result.spots.associateBy { it.spotId }

        val updated = _spots.value.map { currentSpot ->
            val bs = backendMap[currentSpot.id] ?: return@map currentSpot

            if (currentSpot.id == activeId) {
                if (bs.occupied && !codeAlreadyTriggered) {
                    codeAlreadyTriggered = true
                    viewModelScope.launch(Dispatchers.Main) { triggerVerification() }
                }
                currentSpot.copy(status = SpotStatus.RESERVED)
            } else {
                currentSpot.copy(
                    status = if (bs.occupied) SpotStatus.OCCUPIED else SpotStatus.AVAILABLE
                )
            }
        }

        val timeStr = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault())
            .format(java.util.Date())

        viewModelScope.launch(Dispatchers.Main) {
            _spots.value      = updated
            _lastUpdated.value = timeStr
        }
    }

    // ── Doğrulama kodu üret ve "gönder" ──────────────────────────────────────
    private fun triggerVerification() {
        val code = (100000..999999).random().toString()
        _verificationCode.value = code
        _showVerificationInput.value = true
        _verificationError.value = null

        // Logcat'te de görünür (geliştirme için)
        android.util.Log.i("VERIFICATION", "▶ KOD: $code  |  Email: $reservingUserEmail  |  Spot: B${_activeReservationSpotId.value}")

        // TODO: Gerçek e-posta göndermek için buraya backend çağrısı ekle:
        // viewModelScope.launch(Dispatchers.IO) {
        //     parkingApiService.sendCode(email = reservingUserEmail, code = code, spotId = ...)
        // }
    }

    private val _lastUpdated = MutableStateFlow("")
    val lastUpdated: StateFlow<String> = _lastUpdated.asStateFlow()

    // ── Kullanıcı kodu doğrular → spot KIRMIZIYA döner ───────────────────────
    fun verifyCode(inputCode: String): Boolean {
        return if (inputCode.trim() == _verificationCode.value) {
            _activeReservationSpotId.value?.let { id ->
                setSpotStatus(id, SpotStatus.OCCUPIED)
            }
            _activeReservationSpotId.value = null
            _showVerificationInput.value = false
            _verificationCode.value = null
            _verificationError.value = null
            codeAlreadyTriggered = false
            timerJob?.cancel()
            true
        } else {
            _verificationError.value = "Hatalı kod. Lütfen tekrar deneyin."
            false
        }
    }
    fun refreshNow() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val result = repository.getSnapshot("demo1.mp4", currentFrame)
                if (result != null) {
                    _backendConnected.value = true
                    processBackendUpdate(result)
                    currentFrame += FRAME_STEP
                } else {
                    currentFrame = 0
                }
            } catch (e: Exception) {
                currentFrame = 0
                android.util.Log.w("ParkingVM", "Manuel güncelleme: ${e.message}")
            }
        }
    }
    // ── Rezervasyon başlat ────────────────────────────────────────────────────
    fun reserveSpot(id: Int, userEmail: String? = null) {
        if (_activeReservationSpotId.value != null) return
        reservingUserEmail = userEmail
        setSpotStatus(id, SpotStatus.RESERVED)
        _activeReservationSpotId.value = id
        codeAlreadyTriggered = false
        _showVerificationInput.value = false
        _verificationCode.value = null
        _verificationError.value = null
        startTimer()
    }

    // ── Rezervasyonu iptal et ─────────────────────────────────────────────────
    fun cancelReservation() {
        _activeReservationSpotId.value?.let { setSpotStatus(it, SpotStatus.AVAILABLE) }
        _activeReservationSpotId.value = null
        timerJob?.cancel()
        _showVerificationInput.value = false
        _verificationCode.value = null
        _verificationError.value = null
        codeAlreadyTriggered = false
    }

    // ── Geri sayım ────────────────────────────────────────────────────────────
    private fun startTimer() {
        timerJob?.cancel()
        _remainingSeconds.value = 15 * 60
        timerJob = viewModelScope.launch {
            while (_remainingSeconds.value > 0) {
                delay(1_000)
                _remainingSeconds.value -= 1
            }
            cancelReservation() // Süre doldu → otomatik iptal
        }
    }

    // ── Yardımcı ──────────────────────────────────────────────────────────────
    private fun setSpotStatus(id: Int, status: SpotStatus) {
        _spots.value = _spots.value.toMutableList().apply {
            val idx = indexOfFirst { it.id == id }
            if (idx != -1) this[idx] = this[idx].copy(status = status)
        }
    }

    companion object {
        private fun buildInitialSpots() = List(11) { i ->
            ParkingSpot(id = i + 1, status = SpotStatus.AVAILABLE)
        }
    }
}