package com.example.parkingandroid.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.parkingandroid.data.model.User
import com.example.parkingandroid.data.repository.AuthRepository
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class AuthViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AuthRepository(application)

    val isLoggedIn:  StateFlow<Boolean> = repository.isLoggedIn
    val currentUser: StateFlow<User?>   = repository.currentUser

    init {
        viewModelScope.launch { repository.loadCurrentUser() }
    }

    fun register(
        email: String, password: String, fullName: String,
        onResult: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            onResult(repository.register(email, password, fullName))
        }
    }

    fun login(
        email: String, password: String,
        onResult: (Result<User>) -> Unit
    ) {
        viewModelScope.launch {
            onResult(repository.login(email, password))
        }
    }

    fun logout() = repository.logout()
}