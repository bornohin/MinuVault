package com.example.minuvault

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StatementParserTest {

    @Test
    fun `parses a typical pdf statement line`() {
        val transactions = StatementParser.parsePdfText(
            "01/15/2026  WHOLE FOODS #123 SEATTLE WA   145.20"
        )
        assertEquals(1, transactions.size)
        val tx = transactions.first()
        assertEquals(145.20, tx.amount, 0.001)
        assertEquals("Groceries", tx.category)
        assertEquals(BudgetType.Needs, tx.budgetType)
        assertTrue(tx.merchant.contains("Whole Foods"))
    }

    @Test
    fun `detects income from payroll deposits`() {
        val transactions = StatementParser.parsePdfText(
            "2026-01-15  DIRECT DEPOSIT PAYROLL  +4,500.00"
        )
        assertEquals(1, transactions.size)
        assertEquals(BudgetType.Income, transactions.first().budgetType)
        assertEquals(4500.00, transactions.first().amount, 0.001)
    }

    @Test
    fun `ignores lines that are not transactions`() {
        val text = """
            ACCOUNT SUMMARY
            Statement period: January 2026
            Page 1 of 3
        """.trimIndent()
        assertTrue(StatementParser.parsePdfText(text).isEmpty())
    }

    @Test
    fun `parses csv rows and skips the header`() {
        val csv = """
            Date, Merchant, Amount, Category
            2026-01-15, Whole Foods, 145.20, Groceries
            2026-01-16, Netflix, 15.99, Subscriptions
        """.trimIndent()
        val transactions = StatementParser.parseCsv(csv)
        assertEquals(2, transactions.size)
        assertEquals(BudgetType.Needs, transactions[0].budgetType)
        assertEquals(BudgetType.Wants, transactions[1].budgetType)
    }

    @Test
    fun `re-parsing the same line produces the same transaction hash`() {
        val line = "01/15/2026  WHOLE FOODS #123 SEATTLE WA   145.20"
        val first = StatementParser.parsePdfText(line).first()
        val second = StatementParser.parsePdfText(line).first()
        assertNotEquals(first.id, second.id)
        assertEquals(first.transactionHash, second.transactionHash)
    }

    @Test
    fun `different amounts produce different transaction hashes`() {
        val a = transactionHash(date = 1L, amount = 10.0, merchant = "Shop", title = "Shop")
        val b = transactionHash(date = 1L, amount = 10.01, merchant = "Shop", title = "Shop")
        assertNotEquals(a, b)
    }

    @Test
    fun `parses card statement lines with yearless dates using the statement year`() {
        val text = """
            Payment Due Date: 07/07/26
            Minimum Payment Due
            ACCOUNT ACTIVITY
            05/11                   H-E-B #673 ROUND ROCK TX                       8.60
            05/23                   HELIUM MOBILE WWW.HELLOHELI NV                  .64
        """.trimIndent()
        val transactions = StatementParser.parsePdfText(text)
        assertEquals(2, transactions.size)

        val heb = transactions.first { it.amount == 8.60 }
        assertEquals("Groceries", heb.category)
        assertEquals(BudgetType.Needs, heb.budgetType)
        val calendar = java.util.Calendar.getInstance().apply { timeInMillis = heb.date }
        assertEquals(2026, calendar.get(java.util.Calendar.YEAR))
        assertEquals(java.util.Calendar.MAY, calendar.get(java.util.Calendar.MONTH))
        assertEquals(11, calendar.get(java.util.Calendar.DAY_OF_MONTH))

        // Sub-dollar amount without a leading zero
        assertEquals(0.64, transactions.first { it.amount < 1 }.amount, 0.001)
    }

    @Test
    fun `skips card payments and treats card credits as income`() {
        val text = """
            Payment Due Date: 07/07/26
            PAYMENTS AND OTHER CREDITS
            05/13                   Payment Thank You-Mobile                  -3,439.95
            05/10                   DINING CREDIT ${'$'}300/YEAR              -150.00
            05/12                   Cracker Barrel 800-3339963 TN               27.11
        """.trimIndent()
        val transactions = StatementParser.parsePdfText(text)
        // The card payment is a transfer and must not appear at all.
        assertEquals(2, transactions.size)
        assertTrue(transactions.none { it.amount > 3000 })

        val credit = transactions.first { it.amount == 150.00 }
        assertEquals(BudgetType.Income, credit.budgetType)
        val purchase = transactions.first { it.amount == 27.11 }
        assertNotEquals(BudgetType.Income, purchase.budgetType)
    }

    @Test
    fun `december transactions on a january statement resolve to the previous year`() {
        val text = """
            Payment Due Date: 01/07/27
            Minimum Payment Due
            12/28                   WHOLE FOODS SEATTLE WA                      52.10
        """.trimIndent()
        val transactions = StatementParser.parsePdfText(text)
        assertEquals(1, transactions.size)
        val calendar = java.util.Calendar.getInstance().apply { timeInMillis = transactions.first().date }
        assertEquals(2026, calendar.get(java.util.Calendar.YEAR))
        assertEquals(java.util.Calendar.DECEMBER, calendar.get(java.util.Calendar.MONTH))
    }

    @Test
    fun `search blob contains punctuation-stripped and split variants`() {
        val blob = buildSearchBlob("Wal-mart #5480", "Wal-mart #5480")
        assertTrue("joined variant", blob.split(" ").contains("walmart"))
        assertTrue("split variants", blob.split(" ").containsAll(listOf("wal", "mart", "5480")))

        val star = buildSearchBlob("TST*HESTIA Austin", "TST*HESTIA Austin")
        assertTrue(star.split(" ").containsAll(listOf("tsthestia", "tst", "hestia", "austin")))
    }

    @Test
    fun `parsed transactions carry a search blob`() {
        val transactions = StatementParser.parsePdfText(
            "01/15/2026  WAL-MART #5480 ROUND ROCK TX   45.10"
        )
        assertEquals(1, transactions.size)
        assertTrue(transactions.first().searchBlob.contains("walmart"))
    }

    @Test
    fun `hash is insensitive to merchant casing and padding`() {
        val a = transactionHash(date = 1L, amount = 10.0, merchant = " Shop ", title = "Shop")
        val b = transactionHash(date = 1L, amount = 10.0, merchant = "shop", title = "SHOP")
        assertEquals(a, b)
    }
}
