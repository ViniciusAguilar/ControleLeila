package com.vinicius.controleleila.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vinicius.controleleila.data.local.AppDatabase
import com.vinicius.controleleila.data.local.entity.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.*

class FinanceViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = AppDatabase.getDatabase(application).financeDao()

    val cards = dao.getAllCards().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val userProfiles = dao.getAllProfiles().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val expenses = dao.getAllExpenses().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val monthlyExpenses = expenses.map { list ->
        val calendar = Calendar.getInstance()
        val currentMonth = calendar.get(Calendar.MONTH)
        val currentYear = calendar.get(Calendar.YEAR)
        
        list.filter {
            val expenseCal = Calendar.getInstance().apply { timeInMillis = it.date }
            expenseCal.get(Calendar.MONTH) == currentMonth && expenseCal.get(Calendar.YEAR) == currentYear
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalSpentThisMonth = monthlyExpenses.map { list ->
        list.sumOf { it.amount }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // Expanded Summary logic to handle multiple profiles
    val financialSummary = combine(userProfiles, monthlyExpenses) { profiles, currentMonthExpenses ->
        if (profiles.isEmpty()) return@combine null
        
        val totalIncome = profiles.sumOf { it.salary }
        val totalSpent = currentMonthExpenses.sumOf { it.amount }
        val recommendedSavingsTotal = totalIncome * 0.20
        
        val individualSummaries = profiles.map { profile ->
            val userExpenses = currentMonthExpenses.filter { it.userId == profile.id }
            val spent = userExpenses.sumOf { it.amount }
            val recommendedSavings = profile.salary * 0.20
            val fixedExpenses = userExpenses.filter { it.type == ExpenseType.FIXED }.sumOf { it.amount }
            
            // Calculate "Safe to Spend" for this individual
            val individualSafeToSpend = profile.salary - recommendedSavings - spent
            
            UserSummary(
                userName = profile.name,
                totalSpent = spent,
                recommendedSavings = recommendedSavings,
                safeToSpend = maxOf(0.0, individualSafeToSpend)
            )
        }

        Summary(
            totalSpent = totalSpent,
            totalIncome = totalIncome,
            recommendedSavings = recommendedSavingsTotal,
            individualSummaries = individualSummaries,
            isOverBudget = totalSpent > (totalIncome - recommendedSavingsTotal)
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Data for the chart: total spent per month for the last 6 months
    val chartData = expenses.map { list ->
        val calendar = Calendar.getInstance()
        val data = mutableMapOf<Int, Double>()
        
        // Initialize last 6 months
        for (i in 0..5) {
            val cal = Calendar.getInstance()
            cal.add(Calendar.MONTH, -i)
            val monthKey = cal.get(Calendar.YEAR) * 100 + cal.get(Calendar.MONTH)
            data[monthKey] = 0.0
        }
        
        list.forEach { expense ->
            val expenseCal = Calendar.getInstance().apply { timeInMillis = expense.date }
            val monthKey = expenseCal.get(Calendar.YEAR) * 100 + expenseCal.get(Calendar.MONTH)
            if (data.containsKey(monthKey)) {
                data[monthKey] = data[monthKey]!! + expense.amount
            }
        }
        
        // Return values sorted by month (oldest first)
        data.toSortedMap().values.toList()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addCard(name: String, bank: String, paymentDay: Int, ownerId: Long) {
        viewModelScope.launch {
            dao.insertCard(Card(name = name, bank = bank, paymentDay = paymentDay, ownerId = ownerId))
        }
    }

    fun addProfile(name: String, salary: Double) {
        viewModelScope.launch {
            dao.insertUserProfile(UserProfile(name = name, salary = salary))
        }
    }

    fun updateProfile(profile: UserProfile) {
        viewModelScope.launch {
            dao.insertUserProfile(profile)
        }
    }
    
    fun deleteProfile(profile: UserProfile) {
        viewModelScope.launch {
            dao.deleteUserProfile(profile)
        }
    }

    fun addExpense(description: String, amount: Double, type: ExpenseType, cardId: Long? = null, installments: Int = 1, userId: Long? = null) {
        viewModelScope.launch {
            val date = System.currentTimeMillis()
            if (type == ExpenseType.CREDIT && installments > 1) {
                for (i in 1..installments) {
                    val cal = Calendar.getInstance()
                    cal.add(Calendar.MONTH, i - 1)
                    dao.insertExpense(Expense(
                        description = "$description ($i/$installments)",
                        amount = amount / installments,
                        date = cal.timeInMillis,
                        type = type,
                        userId = userId,
                        cardId = cardId,
                        totalInstallments = installments,
                        currentInstallment = i
                    ))
                }
            } else {
                dao.insertExpense(Expense(
                    description = description, 
                    amount = amount, 
                    date = date, 
                    type = type, 
                    userId = userId,
                    cardId = cardId
                ))
            }
        }
    }
    
    fun deleteExpense(expense: Expense) {
        viewModelScope.launch {
            dao.deleteExpense(expense)
        }
    }

    data class UserSummary(
        val userName: String,
        val totalSpent: Double,
        val recommendedSavings: Double,
        val safeToSpend: Double
    )

    data class Summary(
        val totalSpent: Double,
        val totalIncome: Double,
        val recommendedSavings: Double,
        val individualSummaries: List<UserSummary>,
        val isOverBudget: Boolean
    )
}
