package com.vinicius.controleleila.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import java.util.Date

@Entity(
    tableName = "cards",
    foreignKeys = [
        ForeignKey(
            entity = UserProfile::class,
            parentColumns = ["id"],
            childColumns = ["ownerId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class Card(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val bank: String,
    val paymentDay: Int,
    val ownerId: Long
)

@Entity(tableName = "user_profile")
data class UserProfile(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val salary: Double
)

enum class ExpenseType {
    FIXED, DEBIT, CREDIT
}

@Entity(tableName = "expenses")
data class Expense(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val description: String,
    val amount: Double,
    val date: Long, // Timestamp
    val type: ExpenseType,
    val userId: Long? = null, // Who made the expense. Null could mean "Joint" or not yet assigned.
    val cardId: Long? = null,
    val totalInstallments: Int = 1,
    val currentInstallment: Int = 1
)

@Entity(tableName = "investments")
data class Investment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Double,
    val date: Long,
    val userId: Long,
    val cdbPercentage: Double = 100.0 // Percentage of CDI
)
