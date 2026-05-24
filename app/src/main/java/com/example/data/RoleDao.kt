package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface RoleDao {
    @Query("SELECT * FROM roles ORDER BY category DESC, nameAr ASC")
    fun getAllRolesFlow(): Flow<List<RoleEntity>>

    @Query("SELECT * FROM roles")
    suspend fun getAllRoles(): List<RoleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRole(role: RoleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllRoles(roles: List<RoleEntity>)

    @Update
    suspend fun updateRole(role: RoleEntity)

    @Delete
    suspend fun deleteRole(role: RoleEntity)

    @Query("SELECT COUNT(*) FROM roles")
    suspend fun getRolesCount(): Int
}
