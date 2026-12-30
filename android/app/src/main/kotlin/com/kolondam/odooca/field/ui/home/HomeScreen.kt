package com.kolondam.odooca.field.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kolondam.odooca.field.AppContainer
import com.kolondam.odooca.field.data.db.OutletEntity
import com.kolondam.odooca.field.data.network.ApiException
import com.kolondam.odooca.field.data.repo.HomeSnapshot
import com.kolondam.odooca.field.data.repo.HomeEpoch
import com.kolondam.odooca.field.data.repo.SessionLease
import com.kolondam.odooca.field.data.sync.OutboxScheduler
import com.kolondam.odooca.field.designsystem.BadgeTone
import com.kolondam.odooca.field.designsystem.OdoocaColors
import com.kolondam.odooca.field.designsystem.OdoocaSpacing
import com.kolondam.odooca.field.designsystem.PrimaryButton
import com.kolondam.odooca.field.designsystem.ScreenHeader
import com.kolondam.odooca.field.designsystem.StatusBadge
import com.kolondam.odooca.field.domain.sync.CommandState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface HomeUiState {
    data object Loading : HomeUiState
    data class Ready(val snapshot: HomeSnapshot) : HomeUiState
    data class Failed(val message: String, val cache: HomeSnapshot? = null) : HomeUiState
}

class HomeViewModel(private val container: AppContainer, private val epoch: HomeEpoch) : ViewModel() {
    private val owner = epoch.ownerId

    val pending: StateFlow<Int> = container.outbox.observe(owner)
        .map { list ->
            list.count {
                it.state == CommandState.QUEUED.name || it.state == CommandState.SENDING.name ||
                    it.state == CommandState.AUTH_REQUIRED.name
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val _ui = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val ui: StateFlow<HomeUiState> = _ui.asStateFlow()

    val ownerId: String get() = owner

    private var running = false

    fun refresh() {
        if (running) return
        running = true
        _ui.value = HomeUiState.Loading
        viewModelScope.launch {
            var expired: SessionLease? = null
            try {
                container.session.withHome(epoch) { user, lease ->
                    fun serverTime() = System.currentTimeMillis() + container.session.serverClockOffsetMs
                    _ui.value = try {
                        val result = container.snapshots.refresh(user)
                        if (epoch.restored && !container.snapshots.isCurrentDay(user, serverTime())) {
                            HomeUiState.Failed("Tanggal penugasan berbeda. Silakan masuk ulang.")
                        } else {
                            HomeUiState.Ready(result)
                        }
                    } catch (e: ApiException) {
                        when (e.status) {
                            401 -> {
                                expired = lease
                                HomeUiState.Loading
                            }
                            null -> HomeUiState.Failed(
                                "Tidak ada koneksi.", container.snapshots.cached(user, serverTime()),
                            )
                            403 -> HomeUiState.Failed("Akses penugasan ditolak.")
                            422 -> HomeUiState.Failed("Penugasan tidak dapat diproses.")
                            409 -> HomeUiState.Failed("Data penugasan berubah. Sinkronkan ulang.")
                            else -> HomeUiState.Failed("Server gagal memuat penugasan (HTTP ${e.status}).")
                        }
                    }
                }
                expired?.let { container.session.invalidate(it) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                container.session.withHome(epoch) { _, _ ->
                    _ui.value = HomeUiState.Failed("Data penugasan tidak dapat dibaca.")
                }
            } finally {
                running = false
            }
        }
    }

    fun logout() {
        viewModelScope.launch { container.session.logoutHome(epoch) }
    }
}

@Composable
fun HomeScreen(container: AppContainer, onOpenCalibration: () -> Unit, onOpenApproval: () -> Unit) {
    val identity by container.session.identity.collectAsStateWithLifecycle()
    val active by container.session.homeEpoch.collectAsStateWithLifecycle()
    val epoch = active ?: return
    val user = identity ?: return
    if (epoch.ownerId != user.id ||
        epoch.companyId != user.companyId || epoch.businessDate != user.businessDate ||
        "attendance.approval_only" in user.capabilities
    ) return
    key(epoch) {
        HomeContent(container, epoch, user.name, user.title, onOpenCalibration, onOpenApproval)
    }
}

@Composable
private fun HomeContent(
    container: AppContainer,
    epoch: HomeEpoch,
    name: String,
    title: String,
    onOpenCalibration: () -> Unit,
    onOpenApproval: () -> Unit,
) {
    val vm: HomeViewModel = viewModel(
        key = "home-$epoch",
        factory = viewModelFactory { initializer { HomeViewModel(container, epoch) } },
    )
    val pending by vm.pending.collectAsStateWithLifecycle()
    val ui by vm.ui.collectAsStateWithLifecycle()
    val context = LocalContext.current.applicationContext

    LaunchedEffect(vm) { vm.refresh() }

    val refreshing = ui is HomeUiState.Loading
    val failure = ui as? HomeUiState.Failed
    val ready = ui as? HomeUiState.Ready
    val snapshot = ready?.snapshot ?: failure?.cache
    val info = snapshot?.metadata?.let { "Data ${it.businessDate} • versi ${it.version.take(8)}" }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(
            title = name,
            subtitle = listOfNotNull(title.takeIf { it.isNotBlank() }, info).joinToString(" • "),
        )
        Column(
            Modifier.fillMaxWidth().padding(OdoocaSpacing.S4),
            verticalArrangement = Arrangement.spacedBy(OdoocaSpacing.S2),
        ) {
            failure?.let { error ->
                Text(error.message, color = OdoocaColors.Bad, style = MaterialTheme.typography.bodyMedium)
                error.cache?.let {
                    val format = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.ROOT).apply {
                        timeZone = TimeZone.getTimeZone("Asia/Makassar")
                    }
                    Text("Data tersimpan • ${format.format(Date(it.metadata.fetchedAtMs))} WITA")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(OdoocaSpacing.S2)) {
                if (refreshing) StatusBadge("Menyinkronkan…", BadgeTone.INFO)
                if (pending > 0) StatusBadge("$pending menunggu kirim", BadgeTone.WARN)
            }
            PrimaryButton(
                text = if (refreshing) "Menyinkronkan…" else "Sinkronkan data",
                onClick = vm::refresh,
                enabled = !refreshing,
            )
            TextButton(onClick = onOpenApproval) { Text("Koreksi dan persetujuan absensi") }
            if (pending > 0) {
                TextButton(onClick = { OutboxScheduler.kick(context, vm.ownerId) }) { Text("Kirim antrean sekarang") }
            }
        }
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                horizontal = OdoocaSpacing.S4, vertical = OdoocaSpacing.S2,
            ),
            verticalArrangement = Arrangement.spacedBy(OdoocaSpacing.S2),
        ) {
            if (ready?.snapshot?.outlets?.isEmpty() == true) {
                item {
                    Text(
                        "Belum ada outlet pada penugasan hari ini.",
                        color = OdoocaColors.Mute,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            items(snapshot?.outlets.orEmpty(), key = { it.id }) { OutletCard(it) }
        }
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = OdoocaSpacing.S2),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            TextButton(onClick = onOpenCalibration) { Text("Kalibrasi GPS perangkat") }
            TextButton(onClick = vm::logout) { Text("Keluar") }
        }
    }
}

@Composable
private fun OutletCard(outlet: OutletEntity) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = OdoocaColors.Surface),
        border = BorderStroke(1.dp, OdoocaColors.Line),
    ) {
        Column(
            Modifier.padding(OdoocaSpacing.S4),
            verticalArrangement = Arrangement.spacedBy(OdoocaSpacing.S1),
        ) {
            Text(outlet.name, style = MaterialTheme.typography.titleMedium, color = OdoocaColors.Ink)
            if (outlet.address.isNotBlank()) {
                Text(outlet.address, style = MaterialTheme.typography.bodyMedium, color = OdoocaColors.Mute)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(OdoocaSpacing.S2)) {
                if (outlet.channel.isNotBlank()) StatusBadge(outlet.channel, BadgeTone.NEUTRAL)
                StatusBadge("radius ${outlet.radius.toInt()} m", BadgeTone.INFO)
                // Jarak/jam hanya ditampilkan bila server mengirim nilainya.
                if (outlet.distance.isNotBlank()) StatusBadge(outlet.distance, BadgeTone.NEUTRAL)
                if (outlet.time.isNotBlank()) StatusBadge(outlet.time, BadgeTone.NEUTRAL)
            }
        }
    }
}
