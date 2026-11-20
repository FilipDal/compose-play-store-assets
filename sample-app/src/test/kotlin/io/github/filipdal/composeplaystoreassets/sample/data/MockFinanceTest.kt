package io.github.filipdal.composeplaystoreassets.sample.data

import org.junit.Assert.assertEquals
import org.junit.Test

/** Stands in for a consumer's own unit tests; the Play Store asset rendering must never touch it. */
class MockFinanceTest {

    @Test
    fun monthIncomeIsTheSumOfPositiveTransactions() {
        assertEquals(385000L + 120000L, monthIncomeCents)
    }

    @Test
    fun findTransactionReturnsTheMatchingId() {
        assertEquals(7, findTransaction(7).id)
    }
}
