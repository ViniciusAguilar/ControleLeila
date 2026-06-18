package com.vinicius.controleleila.data.local.dao

import androidx.room.*
import com.vinicius.controleleila.data.local.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface FinanceDao {
    // Cards
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCard(card: Card)

    @Query("SELECT * FROM cards")
    fun getAllCards(): Flow<List<Card>>

    // User Profile
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUserProfile(profile: UserProfile)

    @Query("SELECT * FROM user_profile")
    fun getAllProfiles(): Flow<List<UserProfile>>

    @Delete
    suspend fun deleteUserProfile(profile: UserProfile)

    // Expenses
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: Expense)

    @Query("SELECT * FROM expenses ORDER BY date DESC")
    fun getAllExpenses(): Flow<List<Expense>>

    @Query("SELECT * FROM expenses WHERE strftime('%m', datetime(date/1000, 'unixepoch')) = :month")
    fun getExpensesByMonth(month: String): Flow<List<Expense>>
    
    @Delete
    suspend fun deleteExpense(expense: Expense)

    // Investments
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvestment(investment: Investment)

    @Query("SELECT * FROM investments ORDER BY date DESC")
    fun getAllInvestments(): Flow<List<Investment>>

    @Delete
    suspend fun deleteInvestment(investment: Investment)

    @Update
    suspend fun updateExpense(expense: Expense)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBill(bill: Bill)

    @Query("SELECT * FROM bills WHERE isActive = 1")
    fun getActiveBills(): Flow<List<Bill>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBillPayment(payment: BillPayment)

    @Query("SELECT * FROM bill_payments WHERE month = :month AND year = :year")
    fun getBillPaymentsByMonth(month: Int, year: Int): Flow<List<BillPayment>>

    @Query("SELECT * FROM bill_payments WHERE billId = :billId AND month = :month AND year = :year LIMIT 1")
    suspend fun getBillPaymentForMonth(billId: Long, month: Int, year: Int): BillPayment?

    @Delete
    suspend fun deleteBill(bill: Bill)
    @Delete
    suspend fun deleteCard(card: Card)
}
