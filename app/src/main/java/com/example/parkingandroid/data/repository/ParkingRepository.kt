package com.example.parkingandroid.data.repository

import com.example.parkingandroid.data.remote.DetectionResult
import com.example.parkingandroid.data.remote.ParkingApiService
import kotlinx.coroutines.flow.Flow

class ParkingRepository {
    val apiService = ParkingApiService()

    fun streamFromBackend(
        filename: String = "demo1.mp4",
        intervalSeconds: Float = 15f
    ): Flow<DetectionResult> = apiService.streamParkingStatus(filename, intervalSeconds)

    fun getSnapshot(filename: String, frameIndex: Int): DetectionResult? =
        apiService.getSnapshot(filename, frameIndex)
}