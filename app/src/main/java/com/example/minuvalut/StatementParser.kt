package com.example.minuvalut

import java.util.UUID

private const val CSV_PARTS_MIN = 4
private const val INDEX_MERCHANT = 1
private const val INDEX_AMOUNT = 2
private const val INDEX_CATEGORY = 3

object StatementParser {
    /**
     * Extremely basic CSV parser for bank statements.
     * Expects: Date, Merchant, Amount, Category
     */
    fun parseCsv(csvContent: String): List<Transaction> {
        val result = mutableListOf<Transaction>()
        csvContent.lines().forEach { line ->
            val transaction = parseLine(line)
            if (transaction != null) {
                result.add(transaction)
            }
        }
        return result
    }

    private fun parseLine(line: String): Transaction? {
        val parts = line.split(",").map { it.trim() }
        if (parts.size < CSV_PARTS_MIN) return null
        
        return try {
            val amount = parts[INDEX_AMOUNT].toDouble()
            val categoryStr = parts[INDEX_CATEGORY]
            val budgetType = mapToBudgetType(categoryStr)
            
            Transaction(
                id = UUID.randomUUID().toString(),
                title = parts[INDEX_MERCHANT],
                merchant = parts[INDEX_MERCHANT],
                amount = Math.abs(amount),
                date = System.currentTimeMillis(),
                category = categoryStr,
                budgetType = budgetType,
            )
        } catch (e: NumberFormatException) {
            null
        }
    }

    private fun mapToBudgetType(category: String): BudgetType {
        return when (category.lowercase()) {
            "needs" -> BudgetType.Needs
            "wants" -> BudgetType.Wants
            "savings" -> BudgetType.Savings
            "income" -> BudgetType.Income
            else -> BudgetType.Wants
        }
    }
}
