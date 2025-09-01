package com.example.wpp.data.repository

import com.example.wpp.data.model.Group
import com.example.wpp.data.model.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GroupRepository @Inject constructor(
    private val auth: FirebaseAuth,
    private val database: FirebaseDatabase
) {
    
    private val groupsRef = database.getReference("groups")
    private val usersRef = database.getReference("users")
    
    suspend fun createGroup(
        name: String,
        description: String,
        participantIds: List<String>
    ): Result<String> {
        return try {
            val currentUser = auth.currentUser
            if (currentUser != null) {
                val groupId = groupsRef.push().key ?: throw Exception("Erro ao gerar ID do grupo")
                
                val allParticipants = (participantIds + currentUser.uid).distinct()
                
                val group = Group(
                    id = groupId,
                    name = name,
                    description = description,
                    adminIds = listOf(currentUser.uid),
                    participantIds = allParticipants,
                    createdBy = currentUser.uid,
                    createdAt = System.currentTimeMillis()
                )
                
                groupsRef.child(groupId).setValue(group).await()
                Result.success(groupId)
            } else {
                Result.failure(Exception("Usuário não autenticado"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun updateGroupInfo(
        groupId: String,
        name: String,
        description: String
    ): Result<Unit> {
        return try {
            val currentUser = auth.currentUser
            if (currentUser != null) {
                val updates = mapOf(
                    "name" to name,
                    "description" to description
                )
                groupsRef.child(groupId).updateChildren(updates).await()
                Result.success(Unit)
            } else {
                Result.failure(Exception("Usuário não autenticado"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun addParticipants(
        groupId: String,
        newParticipantIds: List<String>
    ): Result<Unit> {
        return try {
            val currentUser = auth.currentUser
            if (currentUser != null) {
                // Verificar se o usuário é admin
                val groupSnapshot = groupsRef.child(groupId).get().await()
                val group = groupSnapshot.getValue(Group::class.java)
                
                if (group != null && group.adminIds.contains(currentUser.uid)) {
                    val updatedParticipants = (group.participantIds + newParticipantIds).distinct()
                    groupsRef.child(groupId).child("participantIds").setValue(updatedParticipants).await()
                    Result.success(Unit)
                } else {
                    Result.failure(Exception("Apenas administradores podem adicionar participantes"))
                }
            } else {
                Result.failure(Exception("Usuário não autenticado"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun removeParticipant(
        groupId: String,
        participantId: String
    ): Result<Unit> {
        return try {
            val currentUser = auth.currentUser
            if (currentUser != null) {
                val groupSnapshot = groupsRef.child(groupId).get().await()
                val group = groupSnapshot.getValue(Group::class.java)
                
                if (group != null && group.adminIds.contains(currentUser.uid)) {
                    val updatedParticipants = group.participantIds.filter { it != participantId }
                    groupsRef.child(groupId).child("participantIds").setValue(updatedParticipants).await()
                    Result.success(Unit)
                } else {
                    Result.failure(Exception("Apenas administradores podem remover participantes"))
                }
            } else {
                Result.failure(Exception("Usuário não autenticado"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun leaveGroup(groupId: String): Result<Unit> {
        return try {
            val currentUser = auth.currentUser
            if (currentUser != null) {
                val groupSnapshot = groupsRef.child(groupId).get().await()
                val group = groupSnapshot.getValue(Group::class.java)
                
                if (group != null) {
                    val updatedParticipants = group.participantIds.filter { it != currentUser.uid }
                    val updatedAdmins = group.adminIds.filter { it != currentUser.uid }
                    
                    val updates = mapOf(
                        "participantIds" to updatedParticipants,
                        "adminIds" to updatedAdmins
                    )
                    
                    groupsRef.child(groupId).updateChildren(updates).await()
                    Result.success(Unit)
                } else {
                    Result.failure(Exception("Grupo não encontrado"))
                }
            } else {
                Result.failure(Exception("Usuário não autenticado"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun getGroupDetails(groupId: String): Result<Group> {
        return try {
            val groupSnapshot = groupsRef.child(groupId).get().await()
            val group = groupSnapshot.getValue(Group::class.java)
            if (group != null) {
                Result.success(group)
            } else {
                Result.failure(Exception("Grupo não encontrado"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun getGroupParticipants(groupId: String): Result<List<User>> {
        return try {
            val groupSnapshot = groupsRef.child(groupId).get().await()
            val group = groupSnapshot.getValue(Group::class.java)
            
            if (group != null) {
                val participants = mutableListOf<User>()
                
                for (participantId in group.participantIds) {
                    val userSnapshot = usersRef.child(participantId).get().await()
                    val user = userSnapshot.getValue(User::class.java)
                    if (user != null) {
                        participants.add(user)
                    }
                }
                
                Result.success(participants)
            } else {
                Result.failure(Exception("Grupo não encontrado"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
