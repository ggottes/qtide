package com.qtide.app.ui.signin

import android.app.Application
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.qtide.app.QtideApplication
import com.qtide.app.R
import com.qtide.app.data.SecretNames
import com.qtide.app.data.StoredAccount
import com.qtide.core.model.Service
import com.qtide.core.sources.amazon.AmazonClient
import com.qtide.core.sources.amazon.AmazonCountry
import com.qtide.core.sources.amazon.AmazonException
import com.qtide.core.sources.amazon.AmazonLoginStart
import com.qtide.core.util.AccountLabel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/** User-facing failure kinds of the Amazon Music browser sign-in. */
enum class AmazonSignInError(@param:StringRes val messageRes: Int) {
    COUNTRIES(R.string.signin_amazon_error_countries),
    START(R.string.signin_amazon_error_start),
    REJECTED(R.string.signin_amazon_error_rejected),
    DEVICE_LIMIT(R.string.signin_amazon_error_device_limit),
    STORE(R.string.signin_amazon_error_store),
    NETWORK(R.string.signin_amazon_error_network),
}

sealed interface AmazonSignInState {
    /** Loading the marketplace list for the country picker. */
    data object LoadingCountries : AmazonSignInState

    /** Choosing the Amazon Music marketplace; [starting] while the OAuth URL is fetched. */
    data class Picker(
        val countries: List<AmazonCountry>,
        val selected: String,
        val starting: Boolean = false,
        val error: AmazonSignInError? = null,
        val detail: String? = null,
        /** True when the marketplace list itself could not be loaded. */
        val countriesFailed: Boolean = false,
    ) : AmazonSignInState

    /** Amazon's own OAuth page is open in the in-app browser. */
    data class Browser(
        val url: String,
        val country: String,
        val error: AmazonSignInError? = null,
        val detail: String? = null,
    ) : AmazonSignInState

    /** Amazon redirected back with the authorization code; device registration is running. */
    data class Finishing(val url: String, val country: String) : AmazonSignInState

    data class Done(val label: String) : AmazonSignInState
}

private sealed interface LoginOutcome {
    data class Ok(val start: AmazonLoginStart) : LoginOutcome
    data class Failed(val error: AmazonSignInError, val detail: String) : LoginOutcome
}

private sealed interface FinishOutcome {
    data class Ok(val label: String) : FinishOutcome
    data class Failed(val error: AmazonSignInError, val detail: String = "") : FinishOutcome
}

/**
 * Amazon Music sign-in: OAuth against the Amazon mobile API. The marketplace is chosen in
 * the app, [com.qtide.core.sources.amazon.AmazonEngine.loginStart] builds the PKCE sign-in
 * URL, the in-app browser captures the `/ap/maplanding` callback and
 * [com.qtide.core.sources.amazon.AmazonEngine.loginFinish] registers/authorizes the device.
 *
 * The Amazon password is only ever typed on Amazon's own page. The resulting credentials
 * blob is stored in the encrypted [com.qtide.app.data.SecretStore] (`amazon.credentials`)
 * and never logged or shown; only the non-secret account label goes to settings.
 */
class SignInAmazonViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as QtideApplication).container

    private val _state = MutableStateFlow<AmazonSignInState>(AmazonSignInState.LoadingCountries)
    val state: StateFlow<AmazonSignInState> = _state.asStateFlow()

    private var countries: List<AmazonCountry> = emptyList()
    private var selected: String = ""
    private var loadingCountries: Boolean = false

    private fun picker(
        starting: Boolean = false,
        error: AmazonSignInError? = null,
        detail: String? = null,
    ): AmazonSignInState.Picker = AmazonSignInState.Picker(
        countries = countries,
        selected = selected,
        starting = starting,
        error = error,
        detail = detail?.trim()?.takeIf { it.isNotEmpty() },
        countriesFailed = countries.isEmpty(),
    )

    /** Loads the marketplace list once; retried from the error block when it failed. */
    fun loadCountries() {
        if (countries.isNotEmpty() || loadingCountries) return
        loadingCountries = true
        _state.value = AmazonSignInState.LoadingCountries
        viewModelScope.launch {
            val list = withContext(Dispatchers.IO) {
                runCatching { container.amazonEngine.countries() }.getOrDefault(emptyList())
            }
            loadingCountries = false
            countries = list
            if (list.isEmpty()) {
                selected = ""
                _state.value = picker(error = AmazonSignInError.COUNTRIES)
            } else {
                if (countries.none { it.code == selected }) selected = defaultCountry(list)
                _state.value = picker()
            }
        }
    }

    fun selectCountry(code: String) {
        val current = _state.value as? AmazonSignInState.Picker ?: return
        if (current.starting) return
        val normalized = code.trim().uppercase()
        if (countries.none { it.code == normalized }) return
        selected = normalized
        _state.value = current.copy(selected = normalized, error = null, detail = null)
    }

    /** Builds the OAuth URL for the chosen marketplace and opens Amazon's page. */
    fun startLogin() {
        val current = _state.value as? AmazonSignInState.Picker ?: return
        if (current.starting || countries.isEmpty()) return
        if (countries.none { it.code == selected }) selected = countries.first().code
        _state.value = picker(starting = true)
        beginLogin(selected)
    }

    private fun beginLogin(country: String) {
        viewModelScope.launch {
            val outcome = withContext(Dispatchers.IO) {
                try {
                    LoginOutcome.Ok(container.amazonEngine.loginStart(country))
                } catch (e: AmazonException) {
                    LoginOutcome.Failed(errorFor(e.code), e.message.orEmpty())
                } catch (e: Exception) {
                    LoginOutcome.Failed(AmazonSignInError.NETWORK, e.message.orEmpty())
                }
            }
            _state.value = when (outcome) {
                is LoginOutcome.Ok -> {
                    val code = outcome.start.country.trim().uppercase().ifEmpty { country }
                    AmazonSignInState.Browser(outcome.start.url, code)
                }
                is LoginOutcome.Failed -> picker(error = outcome.error, detail = outcome.detail)
            }
        }
    }

    /** Retries the browser sign-in for the same marketplace with a fresh OAuth state. */
    fun retryBrowser() {
        val current = _state.value as? AmazonSignInState.Browser ?: return
        _state.value = picker(starting = true)
        beginLogin(current.country)
    }

    /** Closes the browser and returns to the marketplace picker (drops the pending OAuth state). */
    fun backToPicker() {
        val current = _state.value
        if (current is AmazonSignInState.Picker || current is AmazonSignInState.LoadingCountries) return
        if (current is AmazonSignInState.Done) return
        dropPending()
        _state.value = picker()
    }

    /** Completes sign-in with the callback URL the in-app browser landed on. */
    fun finishLogin(callbackUrl: String) {
        val current = _state.value as? AmazonSignInState.Browser ?: return
        val url = callbackUrl.trim()
        if (url.isEmpty()) {
            _state.value = current.copy(error = AmazonSignInError.REJECTED)
            return
        }
        _state.value = AmazonSignInState.Finishing(current.url, current.country)
        viewModelScope.launch {
            val outcome = withContext(Dispatchers.IO) { completeOnIo(url) }
            _state.value = when (outcome) {
                is FinishOutcome.Ok -> {
                    container.log.info("account", "amazon: sign-in successful")
                    AmazonSignInState.Done(outcome.label)
                }
                is FinishOutcome.Failed -> AmazonSignInState.Browser(
                    url = current.url,
                    country = current.country,
                    error = outcome.error,
                    detail = outcome.detail.trim().takeIf { it.isNotEmpty() },
                )
            }
        }
    }

    private fun completeOnIo(callbackUrl: String): FinishOutcome {
        val account = try {
            container.amazonEngine.loginFinish(callbackUrl)
        } catch (e: AmazonException) {
            return FinishOutcome.Failed(errorFor(e.code), e.message.orEmpty())
        } catch (e: Exception) {
            return FinishOutcome.Failed(AmazonSignInError.NETWORK, e.message.orEmpty())
        }
        if (account.credentials.isBlank()) return FinishOutcome.Failed(AmazonSignInError.REJECTED)
        if (!container.putSecret(SecretNames.AMAZON_CREDENTIALS, account.credentials)) {
            container.log.warn("account", "amazon: session could not be saved on this device")
            return FinishOutcome.Failed(AmazonSignInError.STORE)
        }
        val country = account.country.trim().uppercase().takeIf { it.isNotEmpty() }
        val plan = account.plan.trim().takeIf { it.isNotEmpty() } ?: AmazonClient.PLAN
        val label = AccountLabel.format(Service.AMAZON, country)
        container.settings.saveAccount(
            Service.AMAZON,
            StoredAccount(
                label = label,
                plan = plan,
                country = country,
                qualitySummary = AmazonClient.QUALITY_SUMMARY,
            ),
        )
        container.accountHealth.clear(Service.AMAZON)
        return FinishOutcome.Ok(label)
    }

    /** Drops a pending browser sign-in when the screen closes before finishing. */
    fun cancelPending() {
        val current = _state.value
        if (current is AmazonSignInState.Browser || current is AmazonSignInState.Finishing) dropPending()
    }

    private fun dropPending() {
        // Best effort on a background thread: the engine lock may be held by a slow call and
        // the view model scope is cancelled when the screen is popped.
        Thread {
            runCatching { container.amazonEngine.loginCancel() }
        }.apply { isDaemon = true }.start()
    }

    override fun onCleared() {
        cancelPending()
        super.onCleared()
    }

    private fun errorFor(code: String?): AmazonSignInError = when (code?.trim()?.lowercase()) {
        "device_limit" -> AmazonSignInError.DEVICE_LIMIT
        "upstream_error" -> AmazonSignInError.NETWORK
        "bad_request", "signed_out", "unavailable" -> AmazonSignInError.REJECTED
        else -> AmazonSignInError.REJECTED
    }

    private fun defaultCountry(list: List<AmazonCountry>): String {
        val device = Locale.getDefault().country.trim().uppercase()
        if (list.any { it.code == device }) return device
        if (list.any { it.code == "US" }) return "US"
        return list.first().code
    }
}
