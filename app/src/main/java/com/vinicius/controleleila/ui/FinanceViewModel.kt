package com.vinicius.controleleila.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vinicius.controleleila.data.local.AppDatabase
import com.vinicius.controleleila.data.local.entity.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.*
import com.vinicius.controleleila.data.local.entity.ExpenseCategory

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

    val bills = dao.getActiveBills()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val billPayments = combine(_selectedMonth, _selectedYear) { month, year ->
        month to year
    }.flatMapLatest { (month, year) ->
        dao.getBillPaymentsByMonth(month, year)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    fun setSelectedMonth(month: Int) { _selectedMonth.value = month }
    fun setSelectedYear(year: Int) { _selectedYear.value = year }

    val monthlyExpenses = combine(expenses, _selectedMonth, _selectedYear) { list, month, year ->
        list.filter { expense ->
            val expenseCal = Calendar.getInstance().apply { timeInMillis = expense.date }
            val expenseMonth = expenseCal.get(Calendar.MONTH)
            val expenseYear = expenseCal.get(Calendar.YEAR)

            if (expense.type == ExpenseType.FIXED && expense.category != ExpenseCategory.CONTAS) {
                expenseYear == year && month >= expenseMonth
            } else {
                expenseYear == year && expenseMonth == month
            }
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())


    val financialSummary = combine(
        userProfiles,
        monthlyExpenses,
        bills,
        billPayments
    ) { profiles, currentMonthExpenses, currentBills, currentPayments ->

        if (profiles.isEmpty()) return@combine null

        val totalIncome = profiles.sumOf { it.salary }

        val paidBillsTotal = currentBills.sumOf { bill ->
            val payment = currentPayments.find { it.billId == bill.id }
            if (payment?.isPaid == true) bill.amount else 0.0
        }

        val totalSpent = currentMonthExpenses.sumOf { it.amount } + paidBillsTotal

        val recommendedSavingsTotal = totalIncome * 0.20

        val individualSummaries = profiles.map { profile ->

            val userExpenses = currentMonthExpenses.filter { it.userId == profile.id }
            val userExpensesTotal = userExpenses.sumOf { it.amount }

            val userPaidBillsTotal = currentBills
                .filter { it.userId == profile.id }
                .sumOf { bill ->
                    val payment = currentPayments.find { it.billId == bill.id }
                    if (payment?.isPaid == true) bill.amount else 0.0
                }

            val spent = userExpensesTotal + userPaidBillsTotal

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

    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        null
    )

    val financialTips = combine(financialSummary, monthlyExpenses) { summary, currentMonthExpenses ->


        if (summary == null) return@combine emptyList<String>()

        val tips = mutableListOf<String>()

        // Resumo geral
        if (summary.isOverBudget) {
            tips.add("⚠️ Você ultrapassou o limite recomendado de gastos neste mês.")
        } else {
            tips.add("✅ Parabéns! Você está mantendo suas finanças sob controle.")
        }

        // Gastos por categoria
        val total = currentMonthExpenses.sumOf { it.amount }

        if (total > 0) {

            val categorias = currentMonthExpenses
                .groupBy { it.category }
                .mapValues { it.value.sumOf { gasto -> gasto.amount } }

            val fastFood = categorias[ExpenseCategory.FAST_FOOD] ?: 0.0
            val alimentacao = categorias[ExpenseCategory.ALIMENTACAO] ?: 0.0
            val farmacia = categorias[ExpenseCategory.FARMACIA] ?: 0.0
            val transporte = categorias[ExpenseCategory.TRANSPORTE] ?: 0.0
            val eletronicos = categorias[ExpenseCategory.ELETRONICOS] ?: 0.0
            val vestuario = categorias[ExpenseCategory.VESTUARIO] ?: 0.0

            if (fastFood > total * 0.15) {
                tips.add("🍔 Você gastou bastante com Fast-Food. Cozinhar mais em casa pode gerar uma boa economia.")
            }

            if (alimentacao > total * 0.30) {
                tips.add("🍽️ Alimentação representa uma parcela grande dos seus gastos. Planejar as compras pode ajudar.")
            }

            if (farmacia > total * 0.15) {
                tips.add("💊 Seus gastos com farmácia estão elevados este mês. Vale pesquisar descontos e medicamentos genéricos.")
            }

            if (transporte > total * 0.20) {
                tips.add("🚗 Transporte está consumindo boa parte do orçamento. Compare alternativas mais econômicas.")
            }

            if (vestuario > total * 0.20) {
                tips.add("👕 Houve muitos gastos com vestuário. Antes da próxima compra, avalie se ela é realmente necessária.")
            }

            if (eletronicos > total * 0.25) {
                tips.add("💻 Gastos com eletrônicos foram altos neste mês. Evite compras por impulso para manter o equilíbrio financeiro.")
            }

            // Categoria com maior gasto
            val maiorCategoria = categorias.maxByOrNull { it.value }

            maiorCategoria?.let {
                tips.add(
                    "📊 Sua maior categoria de gasto foi ${it.key.displayName}, totalizando R$ ${"%.2f".format(it.value)}."
                )
            }

            // Economia
            if (summary.totalIncome > summary.totalSpent) {
                val sobra = summary.totalIncome - summary.totalSpent
                tips.add(
                    "💰 Se guardar R$ ${"%.2f".format(sobra * 0.20)} deste valor restante, aumentará sua reserva financeira."
                )
            }

            // Nenhuma categoria exagerada
            if (
                fastFood <= total * 0.15 &&
                alimentacao <= total * 0.30 &&
                farmacia <= total * 0.15 &&
                transporte <= total * 0.20 &&
                vestuario <= total * 0.20 &&
                eletronicos <= total * 0.25
            ) {
                tips.add("🎯 Seus gastos estão bem distribuídos entre as categorias. Continue assim!")
            }
            val mercado = categorias[ExpenseCategory.MERCADO] ?: 0.0
            val lazer = categorias[ExpenseCategory.LAZER] ?: 0.0

            if (mercado > total * 0.35) {
                tips.add("🛒 Os gastos com mercado estão elevados. Fazer uma lista de compras e aproveitar promoções pode ajudar a economizar.")
            }

            if (lazer > total * 0.15) {
                tips.add("🎮 Você investiu bastante em lazer este mês. Equilibrar diversão e economia é importante para manter a saúde financeira.")
            }
        }

        tips

    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )
    val chartData = combine(
        expenses,
        bills,
        billPayments
    ) { expenseList, billList, paymentList ->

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

            val expensesTotal = expenseList.sumOf { expense ->
                val expenseCal = Calendar.getInstance().apply {
                    timeInMillis = expense.date
                }

                val expenseMonth = expenseCal.get(Calendar.MONTH)
                val expenseYear = expenseCal.get(Calendar.YEAR)

                if (expense.type == ExpenseType.FIXED) {
                    if (expenseYear == year && month >= expenseMonth) expense.amount else 0.0
                } else {
                    if (expenseYear == year && expenseMonth == month) expense.amount else 0.0
                }
            }

            val paidBillsTotal = billList.sumOf { bill ->
                val payment = paymentList.find {
                    it.billId == bill.id &&
                            it.month == month &&
                            it.year == year &&
                            it.isPaid
                }

                if (payment != null) bill.amount else 0.0
            }

            data[monthKey] = expensesTotal + paidBillsTotal
        }

        data.toSortedMap().values.toList()

    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        emptyList()
    )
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

    val monthlyBills = combine(
        bills,
        selectedMonth,
        selectedYear
    ) { billList, month, year ->

        billList.filter { bill ->
            val startsBeforeOrNow =
                bill.startYear < year ||
                        (bill.startYear == year && bill.startMonth <= month)

            val endsAfterOrNow =
                bill.endYear > year ||
                        (bill.endYear == year && bill.endMonth >= month)

            bill.isActive && startsBeforeOrNow && endsAfterOrNow
        }

    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        emptyList()
    )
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

    fun addCard(
        name: String,
        bank: String,
        paymentDay: Int,
        ownerId: Long,
        type: CardType
    ) {
        viewModelScope.launch {
            dao.insertCard(Card(name = name, bank = bank, paymentDay = paymentDay, ownerId = ownerId, type = type))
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

    fun addExpense( description: String,
                    amount: Double,
                    type: ExpenseType,
                    category: ExpenseCategory = ExpenseCategory.OUTROS,
                    cardId: Long? = null,
                    installments: Int = 1,
                    userId: Long? = null,
                    date: Long = System.currentTimeMillis(),
                    startNextMonth: Boolean = false) {
        viewModelScope.launch {
            if (type == ExpenseType.CREDIT) {
                if (installments > 1) {
                    for (i in 1..installments) {
                        val cal = Calendar.getInstance().apply { timeInMillis = date }
                        // Parcelas sempre começam no mês seguinte
                        cal.add(Calendar.MONTH, i)
                        dao.insertExpense(Expense(
                            description = "$description ($i/$installments)",
                            amount = amount / installments,
                            date = cal.timeInMillis,
                            type = type,
                            category = category,
                            userId = userId,
                            cardId = cardId,
                            totalInstallments = installments,
                            currentInstallment = i
                        ))
                    }
                } else {
                    // Para 1 parcela, decide se é agora ou mês que vem
                    val finalDate = if (startNextMonth) {
                        Calendar.getInstance().apply {
                            timeInMillis = date
                            add(Calendar.MONTH, 1)
                        }.timeInMillis
                    } else {
                        date
                    }
                    dao.insertExpense(Expense(
                        description = description, 
                        amount = amount, 
                        date = finalDate, 
                        type = type,
                        category = category,
                        userId = userId,
                        cardId = cardId
                    ))
                }
            } else {
                dao.insertExpense(Expense(
                    description = description, 
                    amount = amount, 
                    date = date, 
                    type = type,
                    category = category,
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

    fun toggleExpensePaid(expense: Expense) {
        viewModelScope.launch {
            dao.insertExpense(
                expense.copy(isPaid = !expense.isPaid)
            )
        }
    }

    fun addBill(
        description: String,
        amount: Double,
        dueDay: Int,
        userId: Long?
    ) {
        viewModelScope.launch {
            val month = selectedMonth.value
            val year = selectedYear.value

            dao.insertBill(
                Bill(
                    description = description,
                    amount = amount,
                    dueDay = dueDay,
                    userId = userId,
                    startMonth = month,
                    startYear = year,
                    endMonth = 11,
                    endYear = year
                )
            )
        }
    }

    fun toggleBillPaid(bill: Bill) {
        viewModelScope.launch {
            val month = selectedMonth.value
            val year = selectedYear.value

            val currentPayment = dao.getBillPaymentForMonth(
                billId = bill.id,
                month = month,
                year = year
            )

            if (currentPayment == null) {
                dao.insertBillPayment(
                    BillPayment(
                        billId = bill.id,
                        month = month,
                        year = year,
                        isPaid = true,
                        paidDate = System.currentTimeMillis()
                    )
                )
            } else {
                dao.insertBillPayment(
                    currentPayment.copy(
                        isPaid = !currentPayment.isPaid,
                        paidDate = if (!currentPayment.isPaid) System.currentTimeMillis() else null
                    )
                )
            }
        }
    }

    fun deleteBill(bill: Bill) {
        viewModelScope.launch {
            dao.deleteBill(bill)
        }
    }
    fun updateBill(bill: Bill) {
        viewModelScope.launch {
            dao.insertBill(bill)
        }
    }

    fun updateBillForCurrentMonth(
        bill: Bill,
        description: String,
        amount: Double,
        dueDay: Int,
        userId: Long?
    ) {
        viewModelScope.launch {
            val month = selectedMonth.value
            val year = selectedYear.value

            val currentPayment = dao.getBillPaymentForMonth(
                billId = bill.id,
                month = month,
                year = year
            )

            val paymentToSave = currentPayment?.copy(
                customDescription = description,
                customAmount = amount,
                customDueDay = dueDay,
                customUserId = userId
            ) ?: BillPayment(
                billId = bill.id,
                month = month,
                year = year,
                isPaid = false,
                customDescription = description,
                customAmount = amount,
                customDueDay = dueDay,
                customUserId = userId
            )

            dao.insertBillPayment(paymentToSave)
        }
    }
    fun deleteCard(card: Card) {
        viewModelScope.launch {
            dao.deleteCard(card)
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

    data class InvestmentSummary(
        val totalAmount: Double,
        val totalYield: Double,
        val currentBalance: Double
    )
}
