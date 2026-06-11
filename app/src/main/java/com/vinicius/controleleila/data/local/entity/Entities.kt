package com.vinicius.controleleila.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import java.util.Date

enum class CardType {
    CREDIT,
    DEBIT
}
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
    val ownerId: Long,
    val type: CardType = CardType.CREDIT
)

@Entity(tableName = "user_profile")
data class UserProfile(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val salary: Double
)

enum class ExpenseType {
    FIXED, DEBIT, CREDIT, PIX, CASH
}

enum class ExpenseCategory(val displayName: String) {
    MERCADO("Mercado"),
    CONTAS("Contas"),
    ALIMENTACAO("Alimentação"),
    TRANSPORTE("Transporte"),
    FAST_FOOD("Fast-Food"),
    FARMACIA("Farmácia"),
    VESTUARIO("Vestuário"),
    ELETRONICOS("Eletrônicos"),
    LAZER("Lazer"),
    OUTROS("Outros")
}

@Entity(tableName = "expenses")
data class Expense(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val paymentMethod: PaymentMethod = PaymentMethod.PIX,
    val debitCardId: Long? = null,
    val description: String,
    val amount: Double,
    val date: Long, // Timestamp
    val type: ExpenseType,
    val category: ExpenseCategory = ExpenseCategory.OUTROS,
    val userId: Long? = null, // Who made the expense. Null could mean "Joint" or not yet assigned.
    val cardId: Long? = null,
    val totalInstallments: Int = 1,
    val currentInstallment: Int = 1,
    val dueDate: Long? = null,
    val isPaid: Boolean = false

)

@Entity(tableName = "investments")
data class Investment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Double,
    val date: Long,
    val userId: Long,
    val cdbPercentage: Double = 100.0 // Percentage of CDI
)
@Entity(tableName = "bills")
data class Bill(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val description: String,
    val amount: Double,
    val dueDay: Int,
    val userId: Long? = null,
    val startMonth: Int,
    val startYear: Int,
    val endMonth: Int = 11,
    val endYear: Int,
    val isActive: Boolean = true
)
@Entity(tableName = "bill_payments")
data class BillPayment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val billId: Long,
    val month: Int,
    val year: Int,
    val isPaid: Boolean = false,
    val paidDate: Long? = null,

    val customDescription: String? = null,
    val customAmount: Double? = null,
    val customDueDay: Int? = null,
    val customUserId: Long? = null
)
enum class PaymentMethod {
    CREDIT_CARD,
    DEBIT_CARD,
    PIX,
    CASH
}