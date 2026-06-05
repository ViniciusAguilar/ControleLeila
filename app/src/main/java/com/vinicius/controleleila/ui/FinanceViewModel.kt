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
    val investments = dao.getAllInvestments().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedMonth = MutableStateFlow(Calendar.getInstance().get(Calendar.MONTH))
    val selectedMonth = _selectedMonth.asStateFlow()

    private val _selectedYear = MutableStateFlow(Calendar.getInstance().get(Calendar.YEAR))
    val selectedYear = _selectedYear.asStateFlow()

    fun setSelectedMonth(month: Int) { _selectedMonth.value = month }
    fun setSelectedYear(year: Int) { _selectedYear.value = year }

    val monthlyExpenses = combine(expenses, _selectedMonth, _selectedYear) { list, month, year ->
        list.filter { expense ->
            val expenseCal = Calendar.getInstance().apply { timeInMillis = expense.date }
            val expenseMonth = expenseCal.get(Calendar.MONTH)
            val expenseYear = expenseCal.get(Calendar.YEAR)

            if (expense.type == ExpenseType.FIXED) {
                expenseYear == year && month >= expenseMonth
            } else {
                expenseYear == year && expenseMonth == month
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val financialSummary = combine(userProfiles, monthlyExpenses) { profiles, currentMonthExpenses ->
        if (profiles.isEmpty()) return@combine null
        
        val totalIncome = profiles.sumOf { it.salary }
        val totalSpent = currentMonthExpenses.sumOf { it.amount }
        val recommendedSavingsTotal = totalIncome * 0.20
        
        val individualSummaries = profiles.map { profile ->
            val userExpenses = currentMonthExpenses.filter { it.userId == profile.id }
            val spent = userExpenses.sumOf { it.amount }
            val recommendedSavings = profile.salary * 0.20
            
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

    val financialTips = combine(financialSummary, monthlyExpenses) { summary, currentMonthExpenses ->
        if (summary == null) return@combine emptyList<String>()
        
        val tips = mutableListOf<String>()
        
        if (summary.isOverBudget) {
            tips.add("⚠️ Atenção: Seus gastos superaram o limite recomendado (80% da renda). Tente reduzir gastos variáveis.")
        } else {
            val usagePercent = if (summary.totalIncome > 0) (summary.totalSpent / summary.totalIncome * 100).toInt() else 0
            tips.add("✅ Bom trabalho! Você utilizou $usagePercent% da renda total planejada.")
        }

        val largestVariable = currentMonthExpenses
            .filter { it.type != ExpenseType.FIXED }
            .maxByOrNull { it.amount }
            
        if (largestVariable != null && largestVariable.amount > (summary.totalIncome * 0.1)) {
            tips.add("💸 Notamos um gasto alto com \"${largestVariable.description}\" (R$ ${"%.2f".format(largestVariable.amount)}). Tente reavaliar essa despesa.")
        }

        summary.individualSummaries.maxByOrNull { it.totalSpent }?.let { maxSpender ->
            if (maxSpender.totalSpent > summary.totalSpent * 0.6 && summary.individualSummaries.size > 1) {
                tips.add("💡 ${maxSpender.userName} concentrou a maior parte das despesas deste mês.")
            }
        }

        tips
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val chartData = expenses.map { list ->
        val data = mutableMapOf<Int, Double>()
        for (i in 0..5) {
            val cal = Calendar.getInstance()
            cal.add(Calendar.MONTH, -i)
            val monthKey = cal.get(Calendar.YEAR) * 100 + cal.get(Calendar.MONTH)
            data[monthKey] = 0.0
        }
        
        data.keys.forEach { monthKey ->
            val year = monthKey / 100
            val month = monthKey % 100
            
            data[monthKey] = list.sumOf { expense ->
                val expenseCal = Calendar.getInstance().apply { timeInMillis = expense.date }
                val expenseMonth = expenseCal.get(Calendar.MONTH)
                val expenseYear = expenseCal.get(Calendar.YEAR)
                
                if (expense.type == ExpenseType.FIXED) {
                    if (expenseYear == year && month >= expenseMonth) expense.amount else 0.0
                } else {
                    if (expenseYear == year && expenseMonth == month) expense.amount else 0.0
                }
            }
        }
        data.toSortedMap().values.toList()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Investment logics
    val investmentStats = investments.map { list ->
        if (list.isEmpty()) return@map null
        
        val totalInvested = list.sumOf { it.amount }
        // CDI rate: ~11.15% per year -> ~0.88% per month
        val baseMonthlyCDI = 0.0088 
        
        val totalYield = list.sumOf { inv ->
            val monthlyRate = baseMonthlyCDI * (inv.cdbPercentage / 100.0)
            val months = ((System.currentTimeMillis() - inv.date) / (1000L * 60 * 60 * 24 * 30)).toDouble()
            if (months > 0) {
                inv.amount * (Math.pow(1 + monthlyRate, months) - 1)
            } else 0.0
        }

        InvestmentSummary(
            totalAmount = totalInvested,
            totalYield = totalYield,
            currentBalance = totalInvested + totalYield
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun addInvestment(amount: Double, userId: Long, cdbPercentage: Double = 100.0, date: Long = System.currentTimeMillis()) {
        viewModelScope.launch {
            dao.insertInvestment(Investment(amount = amount, userId = userId, date = date, cdbPercentage = cdbPercentage))
        }
    }

    fun deleteInvestment(investment: Investment) {
        viewModelScope.launch {
            dao.deleteInvestment(investment)
        }
    }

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

    fun addExpense(description: String, amount: Double, type: ExpenseType, cardId: Long? = null, installments: Int = 1, userId: Long? = null, date: Long = System.currentTimeMillis()) {
        viewModelScope.launch {
            if (type == ExpenseType.CREDIT && installments > 1) {
                for (i in 1..installments) {
                    val cal = Calendar.getInstance().apply { timeInMillis = date }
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

    fun updateExpense(expense: Expense) {
        viewModelScope.launch {
            dao.insertExpense(expense)
        }
    }
    
    fun deleteExpense(expense: Expense) {
        viewModelScope.launch {
            dao.deleteExpense(expense)
        }
    }

    fun getExpenseById(id: Long): Expense? {
        return expenses.value.find { it.id == id }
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

    data class InvestmentSummary(
        val totalAmount: Double,
        val totalYield: Double,
        val currentBalance: Double
    )
}
