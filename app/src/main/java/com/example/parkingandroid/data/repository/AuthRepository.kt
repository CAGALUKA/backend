package com.example.parkingandroid.data.repository

import android.content.Context
import com.example.parkingandroid.data.local.AppDatabase
import com.example.parkingandroid.data.model.User
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.security.MessageDigest

class AuthRepository(private val context: Context) {

    private val userDao = AppDatabase.getDatabase(context).userDao()
    private val prefs   = context.getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)

    private val _isLoggedIn  = MutableStateFlow(prefs.getString("loggedInEmail", null) != null)
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn

    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser

    // ─── Başlangıçta oturumu yükle ───────────────────────────────────────────
    suspend fun loadCurrentUser() {
        val email = prefs.getString("loggedInEmail", null) ?: return
        _currentUser.value = userDao.getUserByEmail(email)
    }

    // ─── Kayıt ───────────────────────────────────────────────────────────────
    suspend fun register(email: String, password: String, fullName: String): Result<Unit> {
        return try {
            if (userDao.emailExists(email.trim().lowercase())) {
                Result.failure(Exception("Bu e-posta zaten kayıtlı."))
            } else {
                userDao.insertUser(
                    User(
                        email        = email.trim().lowercase(),
                        passwordHash = hash(password),
                        fullName     = fullName.trim()
                    )
                )
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ─── Giriş ───────────────────────────────────────────────────────────────
    suspend fun login(email: String, password: String): Result<User> {
        return try {
            val user = userDao.login(email.trim().lowercase(), hash(password))
            if (user != null) {
                prefs.edit().putString("loggedInEmail", user.email).apply()
                _isLoggedIn.value  = true
                _currentUser.value = user
                Result.success(user)
            } else {
                Result.failure(Exception("E-posta veya şifre hatalı."))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ─── Çıkış ───────────────────────────────────────────────────────────────
    fun logout() {
        prefs.edit().remove("loggedInEmail").apply()
        _isLoggedIn.value  = false
        _currentUser.value = null
    }

    // ─── SHA-256 ──────────────────────────────────────────────────────────────
    private fun hash(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}