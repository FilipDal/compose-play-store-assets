package com.github.filipdal.composeplaystoreassets.sample.feature.transactions

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.github.filipdal.composeplaystoreassets.sample.R
import com.github.filipdal.composeplaystoreassets.sample.data.Transaction
import com.github.filipdal.composeplaystoreassets.sample.data.formatSignedAmount
import com.github.filipdal.composeplaystoreassets.sample.data.mockTransactions

enum class TxFilter { All, Income, Expense }

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TransactionsScreen(
    modifier: Modifier = Modifier,
    onTransactionClick: (Int) -> Unit = {},
) {
    var filter by rememberSaveable { mutableStateOf(TxFilter.All) }

    val filtered = mockTransactions.filter {
        when (filter) {
            TxFilter.All -> true
            TxFilter.Income -> it.isIncome
            TxFilter.Expense -> !it.isIncome
        }
    }

    val grouped: List<Pair<Int, List<Transaction>>> = filtered
        .groupBy { bucketFor(it.daysAgo) }
        .toList()
        .sortedBy { (bucket, _) -> bucket }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterOption(
                    selected = filter == TxFilter.All,
                    labelRes = R.string.tx_filter_all,
                    onClick = { filter = TxFilter.All }
                )
                FilterOption(
                    selected = filter == TxFilter.Income,
                    labelRes = R.string.tx_filter_income,
                    onClick = { filter = TxFilter.Income }
                )
                FilterOption(
                    selected = filter == TxFilter.Expense,
                    labelRes = R.string.tx_filter_expense,
                    onClick = { filter = TxFilter.Expense }
                )
            }
        }

        grouped.forEach { (bucket, items) ->
            stickyHeader(key = "h$bucket") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Text(
                        text = stringResource(bucketLabel(bucket)),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
            items(items.size, key = { i -> items[i].id }) { i ->
                val tx = items[i]
                TransactionRow(tx, onClick = { onTransactionClick(tx.id) })
                if (i < items.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 72.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterOption(selected: Boolean, labelRes: Int, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(stringResource(labelRes)) }
    )
}

@Composable
private fun TransactionRow(tx: Transaction, onClick: () -> Unit) {
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        headlineContent = { Text(stringResource(tx.titleRes)) },
        supportingContent = { Text(stringResource(tx.category.titleRes)) },
        leadingContent = {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = tx.category.icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        },
        trailingContent = {
            Text(
                text = formatSignedAmount(tx.amountCents),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (tx.isIncome) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurface
            )
        }
    )
}

private fun bucketFor(daysAgo: Int): Int = when {
    daysAgo == 0 -> 0
    daysAgo == 1 -> 1
    daysAgo in 2..6 -> 2
    else -> 3
}

private fun bucketLabel(bucket: Int): Int = when (bucket) {
    0 -> R.string.date_today
    1 -> R.string.date_yesterday
    2 -> R.string.date_this_week
    else -> R.string.date_earlier
}

@Preview
@Composable
private fun TransactionsScreenPreview() {
    MaterialTheme { TransactionsScreen() }
}
