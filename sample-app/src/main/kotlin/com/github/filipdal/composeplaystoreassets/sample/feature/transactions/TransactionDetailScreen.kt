package com.github.filipdal.composeplaystoreassets.sample.feature.transactions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.github.filipdal.composeplaystoreassets.sample.R
import com.github.filipdal.composeplaystoreassets.sample.data.findTransaction
import com.github.filipdal.composeplaystoreassets.sample.data.formatSignedAmount

@Composable
fun TransactionDetailScreen(
    modifier: Modifier = Modifier,
    transactionId: Int = 1,
) {
    val tx = findTransaction(transactionId)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(72.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = tx.category.icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        Text(
            text = stringResource(tx.titleRes),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold
        )

        Text(
            text = formatSignedAmount(tx.amountCents),
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
            color = if (tx.isIncome) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurface
        )

        AssistChip(
            onClick = {},
            label = { Text(stringResource(tx.category.titleRes)) }
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                DetailRow(
                    labelRes = R.string.detail_merchant,
                    value = stringResource(tx.titleRes)
                )
                HorizontalDivider(Modifier.padding(vertical = 12.dp))
                DetailRow(
                    labelRes = R.string.detail_account,
                    value = stringResource(R.string.detail_account_main)
                )
                HorizontalDivider(Modifier.padding(vertical = 12.dp))
                DetailRow(
                    labelRes = R.string.detail_status,
                    value = stringResource(R.string.detail_status_posted)
                )
                HorizontalDivider(Modifier.padding(vertical = 12.dp))
                DetailRow(
                    labelRes = R.string.detail_note,
                    value = stringResource(R.string.detail_note_sample)
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        Button(
            onClick = {},
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.detail_mark_reviewed))
        }
        OutlinedButton(
            onClick = {},
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.detail_delete))
        }
    }
}

@Composable
private fun DetailRow(labelRes: Int, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium
        )
    }
}

@Preview
@Composable
private fun TransactionDetailScreenPreview() {
    MaterialTheme { TransactionDetailScreen(transactionId = 1) }
}
