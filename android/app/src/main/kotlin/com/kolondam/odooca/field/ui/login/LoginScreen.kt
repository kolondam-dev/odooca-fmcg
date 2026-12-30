package com.kolondam.odooca.field.ui.login

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kolondam.odooca.field.AppContainer
import com.kolondam.odooca.field.data.network.ApiException
import com.kolondam.odooca.field.designsystem.OdoocaColors
import com.kolondam.odooca.field.designsystem.OdoocaSpacing
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class LoginUiState(
    val login: String = "",
    val password: String = "",
    val loading: Boolean = false,
    val error: String? = null,
    val configured: Boolean = true,
)

class LoginViewModel(private val container: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow(LoginUiState(configured = container.config.isConfigured))
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    fun onLogin(value: String) = _state.update { it.copy(login = value, error = null) }
    fun onPassword(value: String) = _state.update { it.copy(password = value, error = null) }

    fun submit(onSuccess: () -> Unit) {
        val s = _state.value
        if (s.loading || s.login.isBlank() || s.password.isEmpty()) return
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            try {
                container.session.login(s.login, s.password)
                onSuccess()
            } catch (e: ApiException) {
                _state.update { it.copy(loading = false, error = e.message ?: "Login gagal") }
            } catch (e: IllegalStateException) {
                _state.update { it.copy(loading = false, error = e.message) }
            }
        }
    }

    private inline fun <T> MutableStateFlow<T>.update(block: (T) -> T) {
        value = block(value)
    }
}

@Composable
fun LoginScreen(container: AppContainer, onLoggedIn: () -> Unit) {
    val vm: LoginViewModel = viewModel(factory = viewModelFactory { initializer { LoginViewModel(container) } })
    val state by vm.state.collectAsStateWithLifecycle()

    LoginContent(state, vm::onLogin, vm::onPassword) { vm.submit(onLoggedIn) }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun LoginContent(
    state: LoginUiState,
    onLogin: (String) -> Unit,
    onPassword: (String) -> Unit,
    onSubmit: () -> Unit,
) {
    val message = if (state.configured) state.error else
        "Alamat backend belum dikonfigurasi. Isi properti Gradle odooca.baseUrl lalu bangun ulang aplikasi."
    val type = MaterialTheme.typography
    val input = type.bodyLarge.copy(fontSize = 15.sp, lineHeight = 22.sp)
    val label = type.labelMedium.copy(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold)
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = OdoocaColors.Surface,
        unfocusedContainerColor = OdoocaColors.Surface,
        unfocusedBorderColor = OdoocaColors.Border,
    )
    BoxWithConstraints(
        Modifier.fillMaxSize().background(OdoocaColors.Bg).safeDrawingPadding().imePadding()
            .semantics { testTagsAsResourceId = true },
    ) {
        // Reserve form space first. The identity can grow beyond its minimum when text wraps.
        val scale = LocalDensity.current.fontScale
        val reserve = 324.dp + 110.dp * (scale - 1f).coerceAtLeast(0f)
        val hero = if (message == null) (maxHeight - reserve).coerceAtLeast(0.dp) else 0.dp
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = OdoocaSpacing.S4)
                .padding(top = if (message == null) 0.dp else 24.dp, bottom = OdoocaSpacing.S4),
            verticalArrangement = Arrangement.spacedBy(OdoocaSpacing.S3),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                Modifier.heightIn(min = hero),
                verticalArrangement = Arrangement.spacedBy(OdoocaSpacing.S3, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier.width(245.dp * scale.coerceAtLeast(1f)).heightIn(min = 90.dp)
                        .background(OdoocaColors.Nav, RoundedCornerShape(14.dp)).padding(12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "Odooca Field", color = OdoocaColors.Surface, textAlign = TextAlign.Center,
                        style = type.headlineMedium.copy(fontSize = 27.sp, lineHeight = 34.sp),
                    )
                }
                Text(
                    "Masuk dengan akun Odoo Anda", color = OdoocaColors.Mute, textAlign = TextAlign.Center,
                    style = type.bodyMedium.copy(fontSize = 14.sp, lineHeight = 17.sp),
                )
            }
            if (message != null) {
                Text(
                    message, color = OdoocaColors.Bad, style = input,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 42.dp)
                        .background(OdoocaColors.BadBg, RoundedCornerShape(12.dp))
                        .semantics { liveRegion = LiveRegionMode.Polite }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }
            OutlinedTextField(
                value = state.login,
                onValueChange = onLogin,
                label = { Text("Pengguna", style = label) },
                textStyle = input,
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                colors = fieldColors,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().testTag("login_user"),
            )
            OutlinedTextField(
                value = state.password,
                onValueChange = onPassword,
                label = { Text("Kata sandi", style = label) },
                textStyle = input,
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                colors = fieldColors,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().testTag("login_password"),
            )
            Button(
                onClick = onSubmit,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("login_submit"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = OdoocaColors.Primary,
                    contentColor = OdoocaColors.Surface,
                    disabledContainerColor = OdoocaColors.Disabled,
                    disabledContentColor = OdoocaColors.DisabledFg,
                ),
                enabled = state.configured && !state.loading && state.login.isNotBlank() && state.password.isNotEmpty(),
            ) {
                Text(if (state.loading) "Memproses…" else "Masuk", style = input.copy(fontWeight = FontWeight.SemiBold))
            }
        }
    }
}
