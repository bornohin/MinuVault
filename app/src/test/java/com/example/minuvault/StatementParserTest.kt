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
    fun `hash is insensitive to merchant casing and padding`() {
        val a = transactionHash(date = 1L, amount = 10.0, merchant = " Shop ", title = "Shop")
        val b = transactionHash(date = 1L, amount = 10.0, merchant = "shop", title = "SHOP")
        assertEquals(a, b)
    }
}
