package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "roles")
data class RoleEntity(
    @PrimaryKey val id: String,
    val nameAr: String,
    val nameEn: String,
    val descriptionAr: String,
    val descriptionEn: String,
    val category: String, // "EVIL", "GOOD", "SPECIAL"
    val isEnabled: Boolean = true,
    val defaultQuantity: Int = 1,
    val isCustom: Boolean = false
)
