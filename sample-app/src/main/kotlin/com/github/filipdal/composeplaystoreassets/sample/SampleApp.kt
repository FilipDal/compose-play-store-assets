package com.github.filipdal.composeplaystoreassets.sample

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.retain.retain
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.github.filipdal.composeplaystoreassets.sample.feature.dashboard.DashboardScreen
import com.github.filipdal.composeplaystoreassets.sample.feature.transactions.TransactionDetailScreen
import com.github.filipdal.composeplaystoreassets.sample.feature.transactions.TransactionsScreen

sealed interface Screen {
    data object Dashboard : Screen
    data object Transactions : Screen
    data class TransactionDetail(val id: Int) : Screen
}

@Composable
fun SampleAppTheme(content: @Composable () -> Unit) {
    val colors = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
    MaterialTheme(colorScheme = colors, content = content)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SampleApp(
    defaultScreen: Screen = Screen.Dashboard
) {
    SampleAppTheme {
        var current by retain { mutableStateOf(defaultScreen) }

        BackHandler(enabled = current !is Screen.Dashboard) {
            current = when (current) {
                is Screen.TransactionDetail -> Screen.Transactions
                else -> Screen.Dashboard
            }
        }

        val titleRes = when (current) {
            is Screen.Dashboard -> R.string.dashboard_title
            is Screen.Transactions -> R.string.transactions_title
            is Screen.TransactionDetail -> R.string.detail_title
        }

        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text(stringResource(titleRes)) },
                    navigationIcon = {
                        if (current is Screen.TransactionDetail) {
                            IconButton(onClick = { current = Screen.Transactions }) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(R.string.action_back)
                                )
                            }
                        }
                    }
                )
            },
            bottomBar = {
                if (current !is Screen.TransactionDetail) {
                    NavigationBar {
                        NavigationBarItem(
                            selected = current is Screen.Dashboard,
                            onClick = { current = Screen.Dashboard },
                            icon = { Icon(Icons.Default.Home, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_dashboard)) }
                        )
                        NavigationBarItem(
                            selected = current is Screen.Transactions,
                            onClick = { current = Screen.Transactions },
                            icon = {
                                Icon(
                                    Icons.AutoMirrored.Filled.List,
                                    contentDescription = null
                                )
                            },
                            label = { Text(stringResource(R.string.nav_transactions)) }
                        )
                    }
                }
            }
        ) { padding ->
            val contentModifier = Modifier.padding(padding)
            when (val screen = current) {
                is Screen.Dashboard -> DashboardScreen(
                    modifier = contentModifier,
                    onTransactionClick = { current = Screen.TransactionDetail(it) },
                    onSeeAllClick = { current = Screen.Transactions }
                )

                is Screen.Transactions -> TransactionsScreen(
                    modifier = contentModifier,
                    onTransactionClick = { current = Screen.TransactionDetail(it) }
                )

                is Screen.TransactionDetail -> TransactionDetailScreen(
                    modifier = contentModifier,
                    transactionId = screen.id
                )
            }
        }
    }
}

@Preview
@Composable
private fun SampleAppPreview() {
    SampleApp()
}
