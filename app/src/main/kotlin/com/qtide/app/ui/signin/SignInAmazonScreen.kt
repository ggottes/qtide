package com.qtide.app.ui.signin

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.qtide.app.R
import com.qtide.app.ui.components.BrandGlyph
import com.qtide.app.ui.components.CenteredContent
import com.qtide.app.ui.components.FlatRow
import com.qtide.app.ui.components.FullWidthButton
import com.qtide.app.ui.components.QtideScaffold
import com.qtide.app.web.AmazonLoginWebView
import com.qtide.core.sources.amazon.AmazonCountry

/**
 * Amazon Music sign-in. Step 1 picks the Amazon Music marketplace (Amazon mobile API OAuth
 * is per marketplace); step 2 opens Amazon's own `/ap/signin` page in the in-app browser
 * and captures the `/ap/maplanding?openid.oa2.authorization_code=…` callback, which is
 * exchanged for device credentials by [SignInAmazonViewModel.finishLogin]. The Amazon
 * password never leaves Amazon's page and is never seen by Qtide.
 */
@Composable
fun SignInAmazonScreen(
    onBack: () -> Unit,
    onSignedIn: () -> Unit,
    eyebrow: String? = null,
    onSkip: (() -> Unit)? = null,
    viewModel: SignInAmazonViewModel = viewModel(),
) {
    SecureSignInScreen()
    DisableAutofill()
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { viewModel.loadCountries() }
    LaunchedEffect(state) {
        if (state is AmazonSignInState.Done) onSignedIn()
    }

    val current = state
    if (current is AmazonSignInState.Browser || current is AmazonSignInState.Finishing) {
        val url = if (current is AmazonSignInState.Browser) current.url else (current as AmazonSignInState.Finishing).url
        val finishing = current is AmazonSignInState.Finishing
        AmazonBrowserFrame(
            url = url,
            finishing = finishing,
            error = (current as? AmazonSignInState.Browser)?.error,
            detail = (current as? AmazonSignInState.Browser)?.detail,
            onBack = viewModel::backToPicker,
            onDismiss = viewModel::backToPicker,
            onRetry = viewModel::retryBrowser,
            onCallback = viewModel::finishLogin,
        )
        return
    }

    when (current) {
        is AmazonSignInState.LoadingCountries -> AmazonPickerFrame(
            countries = emptyList(),
            selected = "",
            loading = true,
            starting = false,
            error = null,
            detail = null,
            eyebrow = eyebrow,
            onSkip = onSkip,
            onBack = onBack,
            onSelect = {},
            onContinue = {},
            onRetry = { viewModel.loadCountries() },
        )
        is AmazonSignInState.Picker -> AmazonPickerFrame(
            countries = current.countries,
            selected = current.selected,
            loading = false,
            starting = current.starting,
            error = current.error,
            detail = current.detail,
            eyebrow = eyebrow,
            onSkip = onSkip,
            onBack = {
                viewModel.cancelPending()
                onBack()
            },
            onSelect = viewModel::selectCountry,
            onContinue = viewModel::startLogin,
            onRetry = {
                if (current.countriesFailed) viewModel.loadCountries() else viewModel.startLogin()
            },
        )
        is AmazonSignInState.Done -> Box(Modifier.fillMaxSize())
        is AmazonSignInState.Browser, is AmazonSignInState.Finishing -> Unit
    }
}

@Composable
private fun AmazonPickerFrame(
    countries: List<AmazonCountry>,
    selected: String,
    loading: Boolean,
    starting: Boolean,
    error: AmazonSignInError?,
    detail: String?,
    eyebrow: String?,
    onSkip: (() -> Unit)?,
    onBack: () -> Unit,
    onSelect: (String) -> Unit,
    onContinue: () -> Unit,
    onRetry: () -> Unit,
) {
    var pickerOpen by rememberSaveable { mutableStateOf(false) }
    val selectedCountry = countries.firstOrNull { it.code == selected }

    QtideScaffold(
        topBar = {
            SignInTopBar(
                title = stringResource(R.string.signin_amazon_title),
                onBack = onBack,
                eyebrow = eyebrow,
                onSkip = onSkip?.let { skip -> { skip() } },
            )
        },
    ) { padding ->
        CenteredContent(
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding),
        ) {
            Spacer(Modifier.height(4.dp))
            SignInBrandHead(
                glyph = BrandGlyph.AMAZON,
                title = stringResource(R.string.signin_amazon_head_title),
                subtitle = stringResource(R.string.signin_amazon_head_subtitle),
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.signin_amazon_country_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            if (loading) {
                Text(
                    text = stringResource(R.string.signin_amazon_countries_loading),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 14.dp),
                )
            } else if (countries.isNotEmpty()) {
                FlatRow(
                    title = selectedCountry?.name ?: selected,
                    supporting = selectedCountry?.code,
                    iconRes = R.drawable.ic_symbol_apps,
                    trailingIconRes = R.drawable.ic_symbol_keyboard_arrow_down,
                    enabled = !starting,
                    onClick = { pickerOpen = true },
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            FullWidthButton(
                text = stringResource(R.string.signin_amazon_continue),
                onClick = onContinue,
                modifier = Modifier.padding(top = 10.dp),
                iconRes = R.drawable.ic_symbol_open_in_new,
                enabled = !loading && !starting && countries.isNotEmpty() && selected.isNotEmpty(),
            )
            if (starting) {
                SignInProgressBlock(
                    stageText = stringResource(R.string.signin_amazon_opening),
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
            if (error != null) {
                SignInErrorBlock(
                    message = stringResource(error.messageRes),
                    retryText = stringResource(R.string.signin_amazon_retry),
                    onRetry = onRetry,
                    modifier = Modifier.padding(top = 8.dp),
                    detail = detail,
                    retryEnabled = !starting && !loading,
                )
            }
            SignInFineText(
                text = stringResource(R.string.signin_amazon_privacy_note),
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 12.dp),
                fontSize = 11.5.sp,
                lineHeight = 17.sp,
            )
            Spacer(Modifier.height(16.dp))
        }
    }

    if (pickerOpen && countries.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { pickerOpen = false },
            title = { Text(stringResource(R.string.signin_amazon_country_picker_title)) },
            text = {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .selectableGroup(),
                ) {
                    Text(
                        text = stringResource(R.string.signin_amazon_country_picker_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
                    )
                    for (country in countries) {
                        CountryOption(
                            country = country,
                            selected = country.code == selected,
                            onClick = {
                                onSelect(country.code)
                                pickerOpen = false
                            },
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pickerOpen = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun CountryOption(
    country: AmazonCountry,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.RadioButton,
            )
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
        )
        Text(
            text = country.name,
            modifier = Modifier.padding(start = 10.dp),
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun AmazonBrowserFrame(
    url: String,
    finishing: Boolean,
    error: AmazonSignInError?,
    detail: String?,
    onBack: () -> Unit,
    onDismiss: () -> Unit,
    onRetry: () -> Unit,
    onCallback: (String) -> Unit,
) {
    var webError by remember(url) { mutableStateOf(false) }
    var loading by remember(url) { mutableStateOf(true) }
    var reloadKey by remember(url) { mutableIntStateOf(0) }

    LaunchedEffect(url) { webError = false }

    val webErrorMessage = stringResource(R.string.signin_amazon_web_error)
    val errorText = when {
        finishing -> null
        error != null -> stringResource(error.messageRes)
        webError -> webErrorMessage
        else -> null
    }
    val errorDetail = if (finishing) null else detail?.takeIf { it.isNotBlank() }

    BrowserSignInFrame(
        title = stringResource(R.string.signin_amazon_web_title),
        intro = stringResource(R.string.signin_amazon_web_note),
        urlPill = stringResource(R.string.signin_amazon_web_url),
        glyph = BrandGlyph.AMAZON,
        hostTitle = stringResource(R.string.signin_amazon_web_host),
        hostBody = stringResource(R.string.signin_amazon_web_body),
        loading = loading && !finishing,
        onBack = onBack,
        workingText = if (finishing) stringResource(R.string.signin_amazon_working) else null,
        errorText = errorText,
        errorDetail = errorDetail,
        retryLabel = stringResource(R.string.signin_amazon_retry),
        dismissLabel = stringResource(R.string.cancel),
        onRetry = {
            if (error != null) {
                onRetry()
            } else {
                webError = false
                loading = true
                reloadKey++
            }
        },
        onDismiss = onDismiss,
    ) { modifier ->
        key(reloadKey) {
            AmazonLoginWebView(
                url = url,
                onCallback = { callback -> if (!finishing) onCallback(callback) },
                onError = {
                    loading = false
                    webError = true
                },
                onLoading = { loading = it },
                modifier = modifier,
            )
        }
    }
}
