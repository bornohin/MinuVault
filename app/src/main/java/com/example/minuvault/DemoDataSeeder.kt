package com.example.minuvault

import java.util.Calendar
import java.util.UUID

private const val DAY_IN_MS = 86400000L
private const val SALARY_AMOUNT = 4500.0
private const val RENT_AMOUNT = 1200.0
private const val GROCERIES_AMOUNT = 145.20
private const val GROCERIES_PREV_AMOUNT = 132.0
private const val ELECTRICITY_AMOUNT = 85.0
private const val STARBUCKS_AMOUNT = 5.45
private const val NETFLIX_AMOUNT = 15.99
private const val CINEMA_AMOUNT = 24.50
private const val SAVINGS_AMOUNT = 500.0
private const val SUSHI_AMOUNT = 85.45
private const val DAYS_AGO_2 = 2L
private const val DAYS_AGO_3 = 3L
private const val DAYS_AGO_4 = 4L
private const val DAYS_AGO_5 = 5L
private const val DAYS_AGO_10 = 10L

/** Inserts a small set of sample transactions so new users can explore the app. */
object DemoDataSeeder {

    suspend fun seed() {
        val calendar = Calendar.getInstance()
        val now = calendar.timeInMillis
        val samples = mutableListOf<Transaction>()
        samples.addAll(createCurrentMonthSamples(now))
        calendar.add(Calendar.MONTH, -1)
        samples.addAll(createPreviousMonthSamples(calendar.timeInMillis))
        TransactionRepository.insertTransactions(samples)
    }

    private fun sample(
        title: String,
        merchant: String,
        amount: Double,
        date: Long,
        category: String,
        budgetType: BudgetType,
        notes: String? = null,
    ) = Transaction(
        id = UUID.randomUUID().toString(),
        title = title,
        merchant = merchant,
        amount = amount,
        date = date,
        category = category,
        budgetType = budgetType,
        notes = notes,
        transactionHash = transactionHash(date, amount, merchant, title),
        searchBlob = buildSearchBlob(title, merchant),
    )

    private fun createCurrentMonthSamples(now: Long): List<Transaction> = listOf(
        sample("Salary", "Employer Corp", SALARY_AMOUNT, now, "Income", BudgetType.Income),
        sample("Rent", "PropMgmt", RENT_AMOUNT, now, "Housing", BudgetType.Needs),
        sample(
            "Groceries", "Whole Foods", GROCERIES_AMOUNT,
            now - (DAY_IN_MS * DAYS_AGO_2), "Groceries", BudgetType.Needs, "Weekly",
        ),
        sample(
            "Electricity", "Utility Co", ELECTRICITY_AMOUNT,
            now - (DAY_IN_MS * DAYS_AGO_5), "Utilities", BudgetType.Needs,
        ),
        sample("Dining", "Starbucks", STARBUCKS_AMOUNT, now - DAY_IN_MS, "Dining", BudgetType.Wants),
        sample(
            "Streaming", "Netflix", NETFLIX_AMOUNT,
            now - (DAY_IN_MS * DAYS_AGO_10), "Subscriptions", BudgetType.Wants,
        ),
        sample(
            "Cinema", "AMC", CINEMA_AMOUNT,
            now - (DAY_IN_MS * DAYS_AGO_3), "Entertainment", BudgetType.Wants, "Night",
        ),
        sample("Savings", "Chase", SAVINGS_AMOUNT, now, "Savings", BudgetType.Savings),
    )

    private fun createPreviousMonthSamples(prevTime: Long): List<Transaction> = listOf(
        sample("Salary", "Employer Corp", SALARY_AMOUNT, prevTime, "Income", BudgetType.Income),
        sample("Rent", "PropMgmt", RENT_AMOUNT, prevTime, "Housing", BudgetType.Needs),
        sample(
            "Groceries", "Whole Foods", GROCERIES_PREV_AMOUNT,
            prevTime - (DAY_IN_MS * DAYS_AGO_2), "Groceries", BudgetType.Needs,
        ),
        sample(
            "Dining", "Sushi Zen", SUSHI_AMOUNT,
            prevTime - (DAY_IN_MS * DAYS_AGO_4), "Dining", BudgetType.Wants,
        ),
    )
}
