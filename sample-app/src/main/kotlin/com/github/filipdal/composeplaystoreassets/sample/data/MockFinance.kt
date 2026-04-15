package com.github.filipdal.composeplaystoreassets.sample.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.graphics.vector.ImageVector
import com.github.filipdal.composeplaystoreassets.sample.R
import java.text.NumberFormat
import java.util.Locale

enum class Category(val titleRes: Int, val icon: ImageVector) {
    Food(R.string.tx_category_food, Icons.Default.ShoppingCart),
    Salary(R.string.tx_category_salary, Icons.Default.KeyboardArrowUp),
    Entertainment(R.string.tx_category_entertainment, Icons.Default.PlayArrow),
    Housing(R.string.tx_category_rent, Icons.Default.Home),
    Transport(R.string.tx_category_transport, Icons.Default.Place),
    Shopping(R.string.tx_category_shopping, Icons.Default.Star),
    Utilities(R.string.tx_category_utilities, Icons.Default.Settings),
    Health(R.string.tx_category_health, Icons.Default.Favorite),
}

data class Transaction(
    val id: Int,
    val titleRes: Int,
    val category: Category,
    val amountCents: Long,
    val daysAgo: Int,
) {
    val isIncome: Boolean get() = amountCents > 0
}

val mockTransactions: List<Transaction> = listOf(
    Transaction(1, R.string.tx_title_1, Category.Food, -4280, 0),
    Transaction(4, R.string.tx_title_4, Category.Food, -540, 0),
    Transaction(3, R.string.tx_title_3, Category.Entertainment, -1599, 1),
    Transaction(6, R.string.tx_title_6, Category.Transport, -1820, 1),
    Transaction(2, R.string.tx_title_2, Category.Salary, 385000, 2),
    Transaction(7, R.string.tx_title_7, Category.Shopping, -7499, 3),
    Transaction(10, R.string.tx_title_10, Category.Food, -5640, 4),
    Transaction(8, R.string.tx_title_8, Category.Entertainment, -3999, 5),
    Transaction(12, R.string.tx_title_12, Category.Health, -1245, 6),
    Transaction(11, R.string.tx_title_11, Category.Salary, 120000, 8),
    Transaction(9, R.string.tx_title_9, Category.Utilities, -4870, 12),
    Transaction(5, R.string.tx_title_5, Category.Housing, -145000, 15),
)

val totalBalanceCents: Long = 842355
val monthIncomeCents: Long = mockTransactions.filter { it.isIncome }.sumOf { it.amountCents }
val monthExpenseCents: Long = -mockTransactions.filter { !it.isIncome }.sumOf { it.amountCents }

val weeklySpend: List<Float> = listOf(32f, 58f, 21f, 74f, 46f, 90f, 38f)

fun formatAmount(cents: Long, locale: Locale = Locale.getDefault()): String {
    val nf = NumberFormat.getCurrencyInstance(locale)
    return nf.format(cents / 100.0)
}

fun formatSignedAmount(cents: Long, locale: Locale = Locale.getDefault()): String {
    val formatted = formatAmount(kotlin.math.abs(cents), locale)
    return if (cents > 0) "+$formatted" else "-$formatted"
}

fun findTransaction(id: Int): Transaction = mockTransactions.first { it.id == id }
