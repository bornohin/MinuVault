package com.example.minuvault

import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import kotlin.math.abs

private const val CSV_PARTS_MIN = 4
private const val INDEX_DATE = 0
private const val INDEX_MERCHANT = 1
private const val INDEX_AMOUNT = 2
private const val INDEX_CATEGORY = 3
private const val MERCHANT_MAX_LENGTH = 48

object StatementParser {

    private val datePatterns = listOf(
        "yyyy-MM-dd", "MM/dd/yyyy", "MM/dd/yy", "dd/MM/yyyy",
        "MMM dd, yyyy", "MMM dd yyyy", "dd MMM yyyy",
    )

    /**
     * Matches typical statement lines: a leading date, a free-text
     * description, and a trailing amount. Examples:
     *   "01/15/2026  WHOLE FOODS #123 SEATTLE WA   145.20"
     *   "2026-01-15  DIRECT DEPOSIT PAYROLL  +4,500.00"
     */
    private val statementLine = Regex(
        """^\s*(\d{1,2}[/\-.]\d{1,2}[/\-.]\d{2,4}|\d{4}-\d{2}-\d{2}|[A-Za-z]{3}\.?\s+\d{1,2},?\s+\d{4})\s+""" +
            """(.+?)\s+([+\-(]?\s?\$?[\d,]+\.\d{2}\)?)\s*(?:CR|DR)?\s*$"""
    )

    private val categoryKeywords = listOf(
        Triple("Income", BudgetType.Income, listOf("payroll", "salary", "direct dep", "deposit from", "refund")),
        Triple(
            "Groceries", BudgetType.Needs,
            listOf("whole foods", "grocer", "market", "trader joe", "aldi", "kroger", "safeway", "costco"),
        ),
        Triple(
            "Housing", BudgetType.Needs,
            listOf("rent", "mortgage", "property", "lease", "hoa"),
        ),
        Triple(
            "Utilities", BudgetType.Needs,
            listOf("electric", "utility", "water", "gas co", "internet", "comcast", "verizon", "t-mobile", "at&t"),
        ),
        Triple(
            "Transport", BudgetType.Needs,
            listOf("uber", "lyft", "shell", "chevron", "gas station", "fuel", "transit", "parking", "metro"),
        ),
        Triple(
            "Health", BudgetType.Needs,
            listOf("pharmacy", "cvs", "walgreens", "clinic", "medical", "dental", "hospital"),
        ),
        Triple(
            "Dining", BudgetType.Wants,
            listOf("restaurant", "cafe", "coffee", "starbucks", "mcdonald", "pizza", "grill", "sushi", "doordash"),
        ),
        Triple(
            "Subscriptions", BudgetType.Wants,
            listOf("netflix", "spotify", "hulu", "prime", "disney", "youtube", "subscription", "apple.com"),
        ),
        Triple(
            "Entertainment", BudgetType.Wants,
            listOf("cinema", "amc", "theater", "concert", "steam", "playstation", "ticket"),
        ),
        Triple(
            "Shopping", BudgetType.Wants,
            listOf("amazon", "target", "walmart", "best buy", "nike", "zara", "ebay", "etsy"),
        ),
        Triple(
            "Savings", BudgetType.Savings,
            listOf("transfer to savings", "savings", "vanguard", "fidelity", "invest", "brokerage", "401k"),
        ),
    )

    /**
     * Basic CSV parser for exported statements.
     * Expects: Date, Merchant, Amount, Category — with an optional header row.
     */
    fun parseCsv(csvContent: String): List<Transaction> =
        csvContent.lines().mapNotNull { parseCsvLine(it) }

    /** Parses raw text extracted from a PDF bank statement. */
    fun parsePdfText(text: String): List<Transaction> =
        text.lines().mapNotNull { parseStatementLine(it) }

    private fun parseCsvLine(line: String): Transaction? {
        val parts = line.split(",").map { it.trim() }
        if (parts.size < CSV_PARTS_MIN) return null

        val amount = parts[INDEX_AMOUNT].toDoubleOrNull()
        val merchant = parts[INDEX_MERCHANT]
        return if (amount == null || merchant.isBlank()) {
            null
        } else {
            val date = parseDate(parts[INDEX_DATE]) ?: System.currentTimeMillis()
            val categoryStr = parts[INDEX_CATEGORY]
            newTransaction(merchant, abs(amount), date, categoryStr, mapToBudgetType(categoryStr, merchant))
        }
    }

    private fun parseStatementLine(line: String): Transaction? {
        val match = statementLine.find(line) ?: return null
        val (dateStr, description, amountStr) = match.destructured

        val date = parseDate(dateStr)
        // A null or unparsable amount folds into 0.0, which is rejected below.
        val amount = amountStr.replace(Regex("[^\\d.]"), "").toDoubleOrNull() ?: 0.0
        val merchant = cleanMerchant(description)
        return if (date != null && amount != 0.0 && merchant.isNotBlank()) {
            val negative = amountStr.contains("-") || amountStr.contains("(")
            val (category, budgetType) =
                guessCategory(merchant, isCredit = !negative && looksLikeIncome(merchant))
            newTransaction(merchant, amount, date, category, budgetType)
        } else {
            null
        }
    }

    private fun newTransaction(
        merchant: String,
        amount: Double,
        date: Long,
        category: String,
        budgetType: BudgetType,
    ) = Transaction(
        id = UUID.randomUUID().toString(),
        title = merchant,
        merchant = merchant,
        amount = amount,
        date = date,
        category = category,
        budgetType = budgetType,
        transactionHash = transactionHash(date, amount, merchant, merchant),
    )

    private fun cleanMerchant(description: String): String =
        description
            .replace(Regex("\\s{2,}"), " ")
            .replace(Regex("(POS|ACH|DEBIT|CREDIT|PURCHASE|PAYMENT)\\s+", RegexOption.IGNORE_CASE), "")
            .trim()
            .take(MERCHANT_MAX_LENGTH)
            .split(" ")
            .joinToString(" ") { word ->
                if (word.length > 2 && word == word.uppercase()) {
                    word.lowercase().replaceFirstChar { it.titlecase(Locale.getDefault()) }
                } else {
                    word
                }
            }

    private fun looksLikeIncome(merchant: String): Boolean {
        val lower = merchant.lowercase()
        return categoryKeywords.first { it.first == "Income" }.third.any { lower.contains(it) }
    }

    private fun guessCategory(merchant: String, isCredit: Boolean): Pair<String, BudgetType> {
        if (isCredit) return "Income" to BudgetType.Income
        val lower = merchant.lowercase()
        val match = categoryKeywords.firstOrNull { (_, budgetType, keywords) ->
            budgetType != BudgetType.Income && keywords.any { lower.contains(it) }
        }
        return match?.let { it.first to it.second } ?: ("Other" to BudgetType.Wants)
    }

    private fun mapToBudgetType(category: String, merchant: String): BudgetType =
        when (category.lowercase()) {
            "needs" -> BudgetType.Needs
            "wants" -> BudgetType.Wants
            "savings" -> BudgetType.Savings
            "income" -> BudgetType.Income
            else -> categoryKeywords.find { it.first.equals(category, ignoreCase = true) }?.second
                ?: guessCategory(merchant, isCredit = false).second
        }

    private fun parseDate(raw: String): Long? {
        val cleaned = raw.trim().replace(Regex("\\s+"), " ")
        for (pattern in datePatterns) {
            try {
                val format = SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }
                val parsed = format.parse(cleaned) ?: continue
                return atMidnight(parsed.time)
            } catch (ignored: ParseException) {
                // Try the next pattern.
            }
        }
        return null
    }

    /** Day precision keeps transaction hashes stable across re-imports. */
    private fun atMidnight(timestamp: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = timestamp
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }
}
