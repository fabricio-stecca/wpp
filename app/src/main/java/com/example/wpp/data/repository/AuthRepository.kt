package com.example.wpp.data.repository

import com.example.wpp.data.model.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val auth: FirebaseAuth,
    private val database: FirebaseDatabase
) {
    
    suspend fun signUpWithEmail(
        email: String, 
        password: String, 
        name: String, 
        phoneNumber: String
    ): Result<User> {
        return try {
            val result = auth.createUserWithEmailAndPassword(email, password).await()
            val firebaseUser = result.user
            
            if (firebaseUser != null) {
                val user = User(
                    id = firebaseUser.uid,
                    email = email,
                    phoneNumber = phoneNumber,
                    name = name,
                    isOnline = true
                )
                
                // Salvar usuário no Realtime Database
                saveUserToDatabase(user)
                Result.success(user)
            } else {
                Result.failure(Exception("Falha ao criar conta"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun signInWithEmail(email: String, password: String): Result<User> {
        return try {
            val result = auth.signInWithEmailAndPassword(email, password).await()
            val firebaseUser = result.user
            
            if (firebaseUser != null) {
                // Buscar dados do usuário no database
                val userSnapshot = database.getReference("users")
                    .child(firebaseUser.uid)
                    .get()
                    .await()
                
                val user = userSnapshot.getValue(User::class.java) ?: User(
                    id = firebaseUser.uid,
                    email = firebaseUser.email ?: "",
                    name = firebaseUser.displayName ?: ""
                )
                
                // Atualizar status online
                updateUserOnlineStatus(user.id, true)
                Result.success(user)
            } else {
                Result.failure(Exception("Falha na autenticação"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun resetPassword(email: String): Result<Unit> {
        return try {
            auth.sendPasswordResetEmail(email).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    private suspend fun saveUserToDatabase(user: User) {
        try {
            database.getReference("users").child(user.id).setValue(user).await()
        } catch (e: Exception) {
            // Log error
        }
    }
    
    private suspend fun updateUserOnlineStatus(userId: String, isOnline: Boolean) {
        try {
            val updates = mapOf(
                "isOnline" to isOnline,
                "lastSeen" to System.currentTimeMillis()
            )
            database.getReference("users").child(userId).updateChildren(updates).await()
        } catch (e: Exception) {
            // Log error
        }
    }
    
    fun getCurrentUser(): User? {
        val firebaseUser = auth.currentUser
        return if (firebaseUser != null) {
            User(
                id = firebaseUser.uid,
                email = firebaseUser.email ?: "",
                name = firebaseUser.displayName ?: ""
            )
        } else null
    }
    
    suspend fun signOut() {
        try {
            val currentUser = getCurrentUser()
            if (currentUser != null) {
                updateUserOnlineStatus(currentUser.id, false)
            }
            auth.signOut()
        } catch (e: Exception) {
            // Log error
        }
    }
    
    fun isUserLoggedIn(): Boolean {
        return auth.currentUser != null
    }
}
