package fr.skyle.escapy.ui.screen.scenarios.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import fr.skyle.escapy.designsystem.core.button.ESButton
import fr.skyle.escapy.designsystem.core.button.ESButtonDefaults
import fr.skyle.escapy.designsystem.core.card.ESCard
import fr.skyle.escapy.designsystem.core.card.ESCardDefaults
import fr.skyle.escapy.designsystem.core.progress.ESProgressIndicator
import fr.skyle.escapy.designsystem.core.progress.ESProgressIndicatorDefaults
import fr.skyle.escapy.designsystem.core.row.ESRow
import fr.skyle.escapy.designsystem.core.row.ESRowDefaults
import fr.skyle.escapy.designsystem.core.screenstructure.ESScreenStructure
import fr.skyle.escapy.designsystem.core.screenstructure.ESScreenStructureDefaults
import fr.skyle.escapy.designsystem.core.snackbar.ESSnackbarState
import fr.skyle.escapy.designsystem.core.snackbar.rememberESSnackbarState
import fr.skyle.escapy.designsystem.core.text.ESText
import fr.skyle.escapy.designsystem.core.topappbar.ESTopAppBar
import fr.skyle.escapy.designsystem.theme.ESTheme
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.action_discover_premium
import fr.skyle.escapy.resources.action_import_scenario
import fr.skyle.escapy.resources.action_my_scenarios
import fr.skyle.escapy.resources.action_new_scenario
import fr.skyle.escapy.resources.scenario_missions_count
import fr.skyle.escapy.resources.scenarios_full
import fr.skyle.escapy.resources.scenarios_kept_count
import fr.skyle.escapy.resources.scenarios_over_limit
import fr.skyle.escapy.resources.scenarios_empty
import fr.skyle.escapy.resources.scenarios_help
import fr.skyle.escapy.ui.core.scenario.expiryText
import fr.skyle.escapy.ui.screen.scenarios.ui.ScenariosViewModel.ScenarioItem
import fr.skyle.escapy.ui.screen.scenarios.ui.ScenariosViewModel.ScenariosUIState
import org.jetbrains.compose.resources.stringResource

@Composable
fun ScenariosScreen(
    uiState: ScenariosUIState,
    snackbarState: ESSnackbarState,
    onImportClicked: () -> Unit,
    onBackClicked: () -> Unit,
    onScenarioClicked: (scenarioId: String) -> Unit,
    onNewScenarioClicked: () -> Unit,
    onPremiumClicked: () -> Unit,
) {
    ESScreenStructure(
        style = ESScreenStructureDefaults.Style.STANDARD,
        topBar = {
            ESTopAppBar(
                title = stringResource(Res.string.action_my_scenarios),
                onBackClick = onBackClicked,
            )
        },
        snackbarState = snackbarState,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(ESTheme.spacing.l),
        ) {
            ESText(
                text = stringResource(Res.string.scenarios_help),
                style = ESTheme.typography.body,
                color = ESTheme.colors.textSecondary,
            )

            uiState.limit?.let { limit ->
                Spacer(modifier = Modifier.height(ESTheme.spacing.m))
                ESText(
                    text = stringResource(Res.string.scenarios_kept_count, uiState.scenarios.orEmpty().size.toString(), limit.toString()),
                    style = ESTheme.typography.label,
                    color = ESTheme.colors.textPrimary,
                )
            }

            if (uiState.isOverLimit) {
                Spacer(modifier = Modifier.height(ESTheme.spacing.s))
                ESText(
                    text = stringResource(Res.string.scenarios_over_limit),
                    style = ESTheme.typography.bodySmall,
                    color = ESTheme.colors.textSecondary,
                )
            }

            Spacer(modifier = Modifier.height(ESTheme.spacing.l))

            val scenarios = uiState.scenarios
            when {
                scenarios == null -> ESProgressIndicator(
                    style = ESProgressIndicatorDefaults.Style.PRIMARY,
                    size = ESProgressIndicatorDefaults.Size.SMALL,
                )

                scenarios.isEmpty() -> ESText(
                    text = stringResource(Res.string.scenarios_empty),
                    style = ESTheme.typography.body,
                    color = ESTheme.colors.textSecondary,
                )

                else -> Column(verticalArrangement = Arrangement.spacedBy(ESTheme.spacing.s)) {
                    scenarios.forEach { scenario ->
                        ScenarioCard(scenario = scenario, onClick = { onScenarioClicked(scenario.id) })
                    }
                }
            }

            Spacer(modifier = Modifier.height(ESTheme.spacing.l))

            // Told before the form, rather than refused once filled in
            if (uiState.isFull) {
                ESText(
                    text = stringResource(Res.string.scenarios_full),
                    style = ESTheme.typography.body,
                    color = ESTheme.colors.textSecondary,
                )

                // A free user may go premium to keep more
                if (!uiState.isPremium) {
                    ESButton(
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                        text = stringResource(Res.string.action_discover_premium),
                        onClick = onPremiumClicked,
                        style = ESButtonDefaults.Style.TEXT,
                        size = ESButtonDefaults.Size.MEDIUM,
                    )
                }

                Spacer(modifier = Modifier.height(ESTheme.spacing.m))
            }

            ESButton(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.action_new_scenario),
                onClick = onNewScenarioClicked,
                style = ESButtonDefaults.Style.PRIMARY,
                size = ESButtonDefaults.Size.LARGE,
                isEnabled = !uiState.isFull,
            )

            Spacer(modifier = Modifier.height(ESTheme.spacing.m))

            // A zip archive exported from a scenario, or written by hand
            ESButton(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.action_import_scenario),
                onClick = onImportClicked,
                style = ESButtonDefaults.Style.SECONDARY,
                size = ESButtonDefaults.Size.LARGE,
                isEnabled = !uiState.isImporting && !uiState.isFull,
                isLoading = uiState.isImporting,
            )
        }
    }
}

@Composable
private fun ScenarioCard(scenario: ScenarioItem, onClick: () -> Unit) {
    ESCard(
        modifier = Modifier.fillMaxWidth(),
        style = ESCardDefaults.Style.STANDARD,
    ) {
        ESRow(
            label = scenario.title,
            supportingText = listOfNotNull(
                stringResource(Res.string.scenario_missions_count, scenario.missionCount.toString()),
                expiryText(hoursLeft = scenario.hoursLeft, isKeptWhilePremium = scenario.isKeptWhilePremium),
            ).joinToString(" · "),
            onClick = onClick,
            style = ESRowDefaults.Style.STANDARD,
        )
    }
}

@Preview
@Composable
private fun PreviewScenariosScreen() {
    ESTheme {
        ScenariosScreen(
            uiState = ScenariosUIState(
                scenarios = listOf(ScenarioItem(id = "manor", title = "Le manoir", missionCount = 4, hoursLeft = 31)),
                limit = 2,
            ),
            snackbarState = rememberESSnackbarState(),
            onImportClicked = {},
            onBackClicked = {},
            onScenarioClicked = {},
            onNewScenarioClicked = {},
            onPremiumClicked = {},
        )
    }
}
