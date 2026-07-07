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
private const val REFERENCE_LOOKBACK_YEARS = 10
private const val REFERENCE_LOOKAHEAD_MONTHS = 18
private const val MIN_PLAUSIBLE_YEAR = 1950

object StatementParser {

    private val datePatterns = listOf(
        "yyyy-MM-dd", "MM/dd/yyyy", "MM/dd/yy", "dd/MM/yyyy",
        "MMM dd, yyyy", "MMM dd yyyy", "dd MMM yyyy", "MMM yyyy",
    )

    /**
     * Matches typical statement lines: a leading date, a free-text
     * description, and a trailing amount. Examples:
     *   "01/15/2026  WHOLE FOODS #123 SEATTLE WA   145.20"
     *   "2026-01-15  DIRECT DEPOSIT PAYROLL  +4,500.00"
     *   "05/23       HELIUM MOBILE WWW.HELLOHELI NV      .64"   (card statements:
     *   month/day only, sub-dollar amounts without a leading zero)
     */
    private val statementLine = Regex(
        """^\s*(\d{1,2}[/\-.]\d{1,2}[/\-.]\d{2,4}|\d{4}-\d{2}-\d{2}|""" +
            """[A-Za-z]{3}\.?\s+\d{1,2},?\s+\d{4}|\d{1,2}[/\-.]\d{1,2})\s+""" +
            """(.+?)\s+([+\-(]?\s?\$?[\d,]*\.\d{2}\)?)\s*(?:CR|DR)?\s*$"""
    )

    /** A month/day pair with no year, e.g. "05/10" on credit-card statements. */
    private val monthDayOnly = Regex("""^(\d{1,2})[/\-.](\d{1,2})$""")

    /** Full dates found anywhere in the document, used to infer the statement year. */
    private val documentDate = Regex(
        """\b\d{1,2}/\d{1,2}/\d{2,4}\b|\b\d{4}-\d{2}-\d{2}\b|""" +
            """\b[A-Za-z]{3,9}\.?\s+\d{1,2},?\s+\d{4}\b|\b[A-Za-z]{3,9}\s+20\d{2}\b"""
    )

    /**
     * Card payments and autopay debits are transfers between the user's own
     * accounts — counting them as income or spending would double-count.
     */
    private val paymentTransferKeywords = listOf(
        "payment thank you", "autopay", "auto pay", "automatic payment",
        "online payment", "e-payment", "epayment", "payment received",
    )

    /** Markers that identify a credit-card statement, where negative = credit. */
    private val cardStatementMarkers = listOf(
        "minimum payment due", "payment due date", "credit limit",
        "credit access line", "purchase apr", "cash advance",
    )

    private val categoryKeywords = listOf(
        Triple("Income", BudgetType.Income, listOf("payroll", "salary", "direct dep", "deposit from", "refund")),
        Triple(
            "Groceries", BudgetType.Needs,
            listOf(
                "whole foods", "grocer", "market", "trader joe", "aldi", "kroger", "safeway",
                "costco", "h-e-b", "h mart", "wm supercenter", "indo pak",
            ),
        ),
        Triple(
            "Housing", BudgetType.Needs,
            listOf("rent", "mortgage", "property", "lease", "hoa"),
        ),
        Triple(
            "Utilities", BudgetType.Needs,
            listOf(
                "electric", "utility", "water", "gas co", "internet", "comcast", "verizon",
                "t-mobile", "at&t", "energy",
            ),
        ),
        Triple(
            "Transport", BudgetType.Needs,
            listOf(
                "uber", "lyft", "shell", "chevron", "gas station", "fuel", "transit", "parking",
                "metro", "ez tag", "toll", "car wash",
            ),
        ),
        Triple(
            "Health", BudgetType.Needs,
            listOf("pharma", "cvs", "walgreens", "clinic", "medical", "dental", "hospital", "mychart", "eyecare"),
        ),
        Triple(
            "Dining", BudgetType.Wants,
            listOf(
                "restaurant", "cafe", "coffee", "starbucks", "mcdonald", "pizza", "grill",
                "sushi", "doordash", "grubhub", "burger", "chicken",
            ),
        ),
        Triple(
            "Subscriptions", BudgetType.Wants,
            listOf(
                "netflix", "spotify", "hulu", "prime", "disney", "youtube", "subscription",
                "apple.com", "hbomax", "hbo max", "peacock",
            ),
        ),
        Triple(
            "Entertainment", BudgetType.Wants,
            listOf("cinema", "amc", "theater", "concert", "steam", "playstation", "ticket"),
        ),
        Triple(
            "Shopping", BudgetType.Wants,
            listOf(
                "amazon", "target", "walmart", "wal-mart", "best buy", "nike", "zara", "ebay",
                "etsy", "temu", "dollartree", "dollar tree",
            ),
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

    /** Document-level context inferred once per statement. */
    private data class StatementContext(val referenceDate: Long, val isCardStatement: Boolean)

    /** Parses raw text extracted from a PDF bank statement (text layer or OCR). */
    fun parsePdfText(text: String): List<Transaction> {
        val context = StatementContext(
            referenceDate = inferReferenceDate(text),
            isCardStatement = looksLikeCardStatement(text),
        )
        return text.lines().mapNotNull { parseStatementLine(it, context) }
    }

    /**
     * Credit-card statements date transactions as month/day only. The year is
     * taken from the latest plausible full date in the document (statement
     * date, payment due date, …), falling back to today.
     */
    private fun inferReferenceDate(text: String): Long {
        val now = Calendar.getInstance()
        val earliest = (now.clone() as Calendar)
            .apply { add(Calendar.YEAR, -REFERENCE_LOOKBACK_YEARS) }.timeInMillis
        val latest = (now.clone() as Calendar)
            .apply { add(Calendar.MONTH, REFERENCE_LOOKAHEAD_MONTHS) }.timeInMillis
        return documentDate.findAll(text)
            .mapNotNull { parseDate(it.value) }
            .filter { it in earliest..latest }
            .maxOrNull() ?: now.timeInMillis
    }

    private fun looksLikeCardStatement(text: String): Boolean {
        val lower = text.lowercase()
        return cardStatementMarkers.any { lower.contains(it) }
    }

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

    private fun parseStatementLine(line: String, context: StatementContext): Transaction? {
        val match = statementLine.find(line) ?: return null
        val (dateStr, description, amountStr) = match.destructured

        val date = parseDate(dateStr)
            ?: parseMonthDay(dateStr, context.referenceDate)
            ?: return null
        // A null or unparsable amount folds into 0.0, which is rejected below.
        val amount = amountStr.replace(Regex("[^\\d.]"), "").toDoubleOrNull() ?: 0.0
        val merchant = cleanMerchant(description)
        return if (amount == 0.0 || merchant.isBlank() || isPaymentTransfer(description)) {
            null
        } else {
            val negative = amountStr.contains("-") || amountStr.contains("(")
            val (category, budgetType) = classify(merchant, negative, context.isCardStatement)
            newTransaction(merchant, amount, date, category, budgetType)
        }
    }

    /** Resolves a yearless month/day against the statement's reference date. */
    private fun parseMonthDay(raw: String, referenceDate: Long): Long? {
        val match = monthDayOnly.find(raw.trim()) ?: return null
        val (month, day) = match.destructured
        val referenceYear = Calendar.getInstance()
            .apply { timeInMillis = referenceDate }
            .get(Calendar.YEAR)
        val format = SimpleDateFormat("M/d/yyyy", Locale.US).apply { isLenient = false }
        val parsed = runCatching { format.parse("$month/$day/$referenceYear")?.time }
            .getOrNull() ?: return null
        val calendar = Calendar.getInstance().apply { timeInMillis = parsed }
        // A month/day after the reference date belongs to the previous year
        // (e.g. December purchases on a statement due in January).
        if (calendar.timeInMillis > referenceDate) calendar.add(Calendar.YEAR, -1)
        return atMidnight(calendar.timeInMillis)
    }

    private fun isPaymentTransfer(description: String): Boolean {
        val lower = description.lowercase()
        return paymentTransferKeywords.any { lower.contains(it) }
    }

    /**
     * On credit-card statements a negative amount is a credit or refund; on
     * bank statements income arrives as a positive deposit.
     */
    private fun classify(
        merchant: String,
        negative: Boolean,
        isCardStatement: Boolean,
    ): Pair<String, BudgetType> {
        val isCredit = if (isCardStatement) {
            negative || looksLikeIncome(merchant)
        } else {
            !negative && looksLikeIncome(merchant)
        }
        return guessCategory(merchant, isCredit)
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
        searchBlob = buildSearchBlob(merchant, merchant),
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
        return datePatterns.firstNotNullOfOrNull { pattern -> parseWithPattern(cleaned, pattern) }
    }

    private fun parseWithPattern(text: String, pattern: String): Long? {
        val parsed = try {
            SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }.parse(text)
        } catch (ignored: ParseException) {
            null
        } ?: return null
        // "yyyy" happily parses a two-digit year as e.g. 27 AD; skip such
        // results so the "yy" pattern can window it correctly.
        val year = Calendar.getInstance().apply { time = parsed }.get(Calendar.YEAR)
        return if (year < MIN_PLAUSIBLE_YEAR) null else atMidnight(parsed.time)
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
