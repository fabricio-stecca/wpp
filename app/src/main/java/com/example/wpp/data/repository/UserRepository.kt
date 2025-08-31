package com.example.wpp.data.repository

import android.net.Uri
import com.example.wpp.data.model.Contact
import com.example.wpp.data.model.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserRepository @Inject constructor(
    private val auth: FirebaseAuth,
    private val database: FirebaseDatabase,
    private val storage: FirebaseStorage
) {
    
    private val usersRef = database.getReference("users")
    private val contactsRef = database.getReference("contacts")
    
    suspend fun getCurrentUserData(): Result<User?> {
        return try {
            val currentUser = auth.currentUser
            if (currentUser != null) {
                val snapshot = usersRef.child(currentUser.uid).get().await()
                val user = snapshot.getValue(User::class.java)
                Result.success(user)
            } else {
                Result.success(null)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun updateUserProfile(user: User): Result<Unit> {
        return try {
            val currentUser = auth.currentUser
            if (currentUser != null) {
                usersRef.child(currentUser.uid).setValue(user).await()
                Result.success(Unit)
            } else {
                Result.failure(Exception("Usuário não autenticado"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun uploadProfileImage(imageUri: Uri): Result<String> {
        return try {
            val currentUser = auth.currentUser
            if (currentUser != null) {
                val imageRef = storage.reference
                    .child("profile_images")
                    .child("${currentUser.uid}.jpg")
                
                val uploadTask = imageRef.putFile(imageUri).await()
                val downloadUrl = imageRef.downloadUrl.await()
                
                Result.success(downloadUrl.toString())
            } else {
                Result.failure(Exception("Usuário não autenticado"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun searchUsersByEmail(email: String): Result<List<User>> {
        return try {
            val snapshot = usersRef.orderByChild("email").equalTo(email).get().await()
            val users = mutableListOf<User>()
            
            for (userSnapshot in snapshot.children) {
                val user = userSnapshot.getValue(User::class.java)
                if (user != null && user.id != auth.currentUser?.uid) {
                    users.add(user)
                }
            }
            
            Result.success(users)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun searchUsersByPhone(phone: String): Result<List<User>> {
        return try {
            val snapshot = usersRef.orderByChild("phoneNumber").equalTo(phone).get().await()
            val users = mutableListOf<User>()
            
            for (userSnapshot in snapshot.children) {
                val user = userSnapshot.getValue(User::class.java)
                if (user != null && user.id != auth.currentUser?.uid) {
                    users.add(user)
                }
            }
            
            Result.success(users)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun addContact(contactUser: User): Result<String> {
        return try {
            val currentUser = auth.currentUser
            if (currentUser != null) {
                // Verificar se já não é um contato
                val existingContact = contactsRef
                    .child(currentUser.uid)
                    .orderByChild("contactUserId")
                    .equalTo(contactUser.id)
                    .get()
                    .await()
                
                if (existingContact.exists()) {
                    return Result.failure(Exception("Usuário já está nos seus contatos"))
                }
                
                val contactId = contactsRef.child(currentUser.uid).push().key
                    ?: return Result.failure(Exception("Erro ao gerar ID do contato"))
                
                val contact = Contact(
                    id = contactId,
                    userId = currentUser.uid,
                    name = contactUser.name,
                    email = contactUser.email,
                    phoneNumber = contactUser.phoneNumber,
                    profileImageUrl = contactUser.profileImageUrl,
                    status = contactUser.status
                )
                
                contactsRef.child(currentUser.uid).child(contactId).setValue(contact).await()
                Result.success(contactId)
            } else {
                Result.failure(Exception("Usuário não autenticado"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    fun getUserContacts(): Flow<List<Contact>> = callbackFlow {
        val currentUser = auth.currentUser
        if (currentUser == null) {
            close()
            return@callbackFlow
        }
        
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val contacts = mutableListOf<Contact>()
                for (contactSnapshot in snapshot.children) {
                    val contact = contactSnapshot.getValue(Contact::class.java)
                    if (contact != null) {
                        contacts.add(contact)
                    }
                }
                trySend(contacts)
            }
            
            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        
        contactsRef.child(currentUser.uid).addValueEventListener(listener)
        
        awaitClose {
            contactsRef.child(currentUser.uid).removeEventListener(listener)
        }
    }
    
    suspend fun removeContact(contactId: String): Result<Unit> {
        return try {
            val currentUser = auth.currentUser
            if (currentUser != null) {
                contactsRef.child(currentUser.uid).child(contactId).removeValue().await()
                Result.success(Unit)
            } else {
                Result.failure(Exception("Usuário não autenticado"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun searchUsers(query: String): List<User> {
        return try {
            val users = mutableListOf<User>()
            
            // Search by email
            val emailResults = searchUsersByEmail(query).getOrElse { emptyList() }
            users.addAll(emailResults)
            
            // Search by phone if query looks like a phone number
            if (query.matches(Regex("^[+]?[0-9\\s\\-()]*$"))) {
                val phoneResults = searchUsersByPhone(query).getOrElse { emptyList() }
                users.addAll(phoneResults)
            }
            
            // Remove duplicates
            users.distinctBy { it.id }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun getContacts(): Flow<List<Contact>> = getUserContacts()

    suspend fun addContact(userId: String) {
        try {
            val currentUser = auth.currentUser
            if (currentUser != null) {
                // Get user data first
                val userSnapshot = usersRef.child(userId).get().await()
                val user = userSnapshot.getValue(User::class.java)
                
                if (user != null) {
                    val contactId = contactsRef.child(currentUser.uid).push().key
                        ?: throw Exception("Erro ao gerar ID do contato")
                    
                    val contact = Contact(
                        id = contactId,
                        userId = userId,
                        name = user.name,
                        email = user.email,
                        phoneNumber = user.phoneNumber,
                        profileImageUrl = user.profileImageUrl,
                        status = user.status
                    )
                    
                    contactsRef.child(currentUser.uid).child(contactId).setValue(contact).await()
                } else {
                    throw Exception("Usuário não encontrado")
                }
            } else {
                throw Exception("Usuário não autenticado")
            }
        } catch (e: Exception) {
            throw e
        }
    }

    suspend fun updatePassword(newPassword: String): Result<Unit> {
        return try {
            val currentUser = auth.currentUser
            if (currentUser != null) {
                currentUser.updatePassword(newPassword).await()
                Result.success(Unit)
            } else {
                Result.failure(Exception("Usuário não autenticado"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
