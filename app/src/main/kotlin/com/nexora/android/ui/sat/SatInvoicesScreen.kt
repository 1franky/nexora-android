package com.nexora.android.ui.sat

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.nexora.android.R
import com.nexora.android.data.common.ApiException
import com.nexora.android.data.sat.CfdiEstadoSat
import com.nexora.android.data.sat.CfdiInvoiceResponse
import com.nexora.android.data.sat.CfdiTipo
import com.nexora.android.data.sat.SatRepository
import com.nexora.android.ui.common.formatAmount
import com.nexora.android.ui.common.formatDateShort
import com.nexora.android.ui.common.formatDateTimeShort
import com.nexora.android.ui.components.AppCard
import com.nexora.android.ui.components.EmptyState
import com.nexora.android.ui.components.FilterChips
import com.nexora.android.ui.components.IconTile
import com.nexora.android.ui.components.NexoraPreviews
import com.nexora.android.ui.components.PageHeader
import com.nexora.android.ui.components.PillButton
import com.nexora.android.ui.components.PillVariant
import com.nexora.android.ui.components.PreviewSurface
import com.nexora.android.ui.dashboard.BackButton
import com.nexora.android.ui.dashboard.ErrorState
import com.nexora.android.ui.dashboard.LoadingState
import com.nexora.android.ui.theme.NexoraExtendedTheme
import com.nexora.android.ui.theme.NexoraShape
import kotlinx.coroutines.launch

/**
 * Listado de facturas SAT (A12): filtros de tipo/fecha + buscador de texto,
 * descarga/comparte el XML de cada factura. Igual que SatConnectionScreen,
 * vive dentro de la sección protegida por el bloqueo con huella (A10).
 */
@Composable
fun SatInvoicesScreen(
    satRepository: SatRepository,
    onNavigateBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val viewModel: SatInvoicesViewModel = viewModel(
        factory = viewModelFactory { initializer { SatInvoicesViewModel(satRepository) } },
    )
    val fallbackError = stringResource(R.string.sat_invoices_load_error)
    val downloadError = stringResource(R.string.sat_invoices_download_error)
    LaunchedEffect(Unit) { viewModel.search(fallbackError) }

    var downloadErrorMessage by remember { mutableStateOf<String?>(null) }
    var pendingXmlDownloadInvoice by remember { mutableStateOf<CfdiInvoiceResponse?>(null) }
    var pendingPdfDownloadInvoice by remember { mutableStateOf<CfdiInvoiceResponse?>(null) }

    val createXmlDocumentLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/xml")) { uri ->
        val invoice = pendingXmlDownloadInvoice
        pendingXmlDownloadInvoice = null
        if (uri != null && invoice != null) {
            scope.launch {
                try {
                    val bytes = viewModel.downloadXml(invoice.id, downloadError)
                    context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                } catch (e: ApiException) {
                    downloadErrorMessage = e.message ?: downloadError
                }
            }
        }
    }

    /** Mismo mecanismo que el XML, apuntando al endpoint de la representación impresa (B13/A14) — la elección de nombre de archivo abre el selector del sistema con mime type PDF. */
    val createPdfDocumentLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val invoice = pendingPdfDownloadInvoice
        pendingPdfDownloadInvoice = null
        if (uri != null && invoice != null) {
            scope.launch {
                try {
                    val bytes = viewModel.downloadPdf(invoice.id, downloadError)
                    context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                } catch (e: ApiException) {
                    downloadErrorMessage = e.message ?: downloadError
                }
            }
        }
    }

    fun shareInvoiceXml(invoice: CfdiInvoiceResponse) {
        scope.launch {
            try {
                val bytes = viewModel.downloadXml(invoice.id, downloadError)
                val intent = shareXmlIntent(context, "${invoice.uuidFiscal}.xml", bytes)
                context.startActivity(Intent.createChooser(intent, null))
            } catch (e: ApiException) {
                downloadErrorMessage = e.message ?: downloadError
            }
        }
    }

    fun shareInvoicePdf(invoice: CfdiInvoiceResponse) {
        scope.launch {
            try {
                val bytes = viewModel.downloadPdf(invoice.id, downloadError)
                val intent = sharePdfIntent(context, "${invoice.uuidFiscal}.pdf", bytes)
                context.startActivity(Intent.createChooser(intent, null))
            } catch (e: ApiException) {
                downloadErrorMessage = e.message ?: downloadError
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        PageHeader(title = stringResource(R.string.sat_invoices_title), navigation = { BackButton(onClick = onNavigateBack) })

        SatInvoiceFilters(viewModel = viewModel, onApply = { viewModel.search(fallbackError) })

        if (downloadErrorMessage != null) {
            Text(
                downloadErrorMessage!!,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
        }

        when (val state = viewModel.uiState) {
            SatInvoicesUiState.Loading -> LoadingState()
            is SatInvoicesUiState.Error -> ErrorState(state.message, onRetry = { viewModel.search(fallbackError) })
            is SatInvoicesUiState.Success -> if (state.invoices.isEmpty()) {
                AppCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
                    EmptyState(icon = Icons.AutoMirrored.Outlined.ReceiptLong, title = stringResource(R.string.sat_invoices_empty))
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(state.invoices, key = { it.id }) { invoice ->
                        InvoiceRow(
                            invoice = invoice,
                            onDownloadPdf = {
                                pendingPdfDownloadInvoice = invoice
                                createPdfDocumentLauncher.launch("${invoice.uuidFiscal}.pdf")
                            },
                            onDownloadXml = {
                                pendingXmlDownloadInvoice = invoice
                                createXmlDocumentLauncher.launch("${invoice.uuidFiscal}.xml")
                            },
                            onSharePdf = { shareInvoicePdf(invoice) },
                            onShareXml = { shareInvoiceXml(invoice) },
                        )
                    }
                    if (state.hasMore) {
                        item {
                            Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                if (state.isLoadingMore) {
                                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                                } else {
                                    PillButton(
                                        text = stringResource(R.string.sat_invoices_load_more),
                                        onClick = { viewModel.loadMore(fallbackError) },
                                        variant = PillVariant.TONAL,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SatInvoiceFilters(viewModel: SatInvoicesViewModel, onApply: () -> Unit) {
    var showDesdePicker by remember { mutableStateOf(false) }
    var showHastaPicker by remember { mutableStateOf(false) }

    val typeOptions = listOf(null, CfdiTipo.EMITIDAS, CfdiTipo.RECIBIDAS)
    Column(modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = viewModel.texto,
            onValueChange = viewModel::onTextoChange,
            label = { Text(stringResource(R.string.sat_invoices_search_label)) },
            singleLine = true,
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onApply() }),
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth(),
        )

        // Tipo: mismas tres opciones que el menú anterior, ahora en píldoras; elegir una aplica el filtro.
        FilterChips(
            options = listOf(
                stringResource(R.string.sat_invoices_filter_type_all),
                stringResource(R.string.sat_invoices_filter_type_emitidas),
                stringResource(R.string.sat_invoices_filter_type_recibidas),
            ),
            selectedIndex = typeOptions.indexOf(viewModel.tipo),
            onSelect = { index -> viewModel.onTipoChange(typeOptions[index]); onApply() },
        )

        // Rango: cada píldora abre el calendario y muestra la fecha elegida.
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val from = stringResource(R.string.sat_invoices_filter_from)
            val to = stringResource(R.string.sat_invoices_filter_to)
            PillButton(
                text = viewModel.desde?.let { "$from ${formatDateShort(it.toString())}" } ?: from,
                onClick = { showDesdePicker = true },
                variant = PillVariant.TONAL,
                icon = Icons.Outlined.CalendarMonth,
                modifier = Modifier.weight(1f),
            )
            PillButton(
                text = viewModel.hasta?.let { "$to ${formatDateShort(it.toString())}" } ?: to,
                onClick = { showHastaPicker = true },
                variant = PillVariant.TONAL,
                icon = Icons.Outlined.CalendarMonth,
                modifier = Modifier.weight(1f),
            )
        }
    }

    if (showDesdePicker) {
        DateOnlyPickerDialog(
            onDismiss = { showDesdePicker = false },
            onConfirm = { date -> showDesdePicker = false; viewModel.onDesdeChange(date); onApply() },
        )
    }
    if (showHastaPicker) {
        DateOnlyPickerDialog(
            onDismiss = { showHastaPicker = false },
            onConfirm = { date -> showHastaPicker = false; viewModel.onHastaChange(date); onApply() },
        )
    }
}

/**
 * Cada factura ofrece PDF (representación impresa, B13/A14) y XML (documento
 * fiscal original) tanto para descargar como para compartir — ambos formatos
 * se conservan, ninguno reemplaza al otro. Con la fila ya apretada (avatar +
 * contraparte + monto), se usa un DropdownMenu por acción en vez de sumar más
 * íconos; el PDF va primero en cada menú por ser la opción más usada.
 */
@Composable
private fun InvoiceRow(
    invoice: CfdiInvoiceResponse,
    onDownloadPdf: () -> Unit,
    onDownloadXml: () -> Unit,
    onSharePdf: () -> Unit,
    onShareXml: () -> Unit,
) {
    val isEmitida = invoice.tipo == CfdiTipo.EMITIDAS
    val counterpartyName = (if (isEmitida) invoice.nombreReceptor else invoice.nombreEmisor)
        ?: (if (isEmitida) invoice.rfcReceptor else invoice.rfcEmisor)
    val tint = if (isEmitida) NexoraExtendedTheme.colors.income else NexoraExtendedTheme.colors.expense

    AppCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 12.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            IconTile(
                icon = if (isEmitida) Icons.Outlined.ArrowUpward else Icons.Outlined.ArrowDownward,
                background = tint.copy(alpha = 0.14f),
                tint = tint,
            )
            Column(Modifier.weight(1f)) {
                Text(counterpartyName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    formatDateTimeShort(invoice.fechaEmision),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (invoice.estadoSat == CfdiEstadoSat.CANCELADO) {
                    Text(
                        stringResource(R.string.sat_invoices_cancelled),
                        style = MaterialTheme.typography.labelMedium,
                        color = NexoraExtendedTheme.colors.expense,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .background(NexoraExtendedTheme.colors.expense.copy(alpha = 0.12f), NexoraShape.pill)
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            Text(formatAmount(invoice.total), style = MaterialTheme.typography.titleMedium)

            var downloadMenuExpanded by remember { mutableStateOf(false) }
            Box {
                IconButton(onClick = { downloadMenuExpanded = true }, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Outlined.Download,
                        contentDescription = stringResource(R.string.sat_invoices_download),
                        modifier = Modifier.size(18.dp),
                    )
                }
                DropdownMenu(expanded = downloadMenuExpanded, onDismissRequest = { downloadMenuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.sat_invoices_download_pdf)) },
                        leadingIcon = { Icon(Icons.Outlined.PictureAsPdf, contentDescription = null) },
                        onClick = { downloadMenuExpanded = false; onDownloadPdf() },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.sat_invoices_download_xml)) },
                        leadingIcon = { Icon(Icons.Outlined.Description, contentDescription = null) },
                        onClick = { downloadMenuExpanded = false; onDownloadXml() },
                    )
                }
            }

            var shareMenuExpanded by remember { mutableStateOf(false) }
            Box {
                IconButton(onClick = { shareMenuExpanded = true }, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Outlined.Share,
                        contentDescription = stringResource(R.string.sat_invoices_share),
                        modifier = Modifier.size(18.dp),
                    )
                }
                DropdownMenu(expanded = shareMenuExpanded, onDismissRequest = { shareMenuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.sat_invoices_share_pdf)) },
                        leadingIcon = { Icon(Icons.Outlined.PictureAsPdf, contentDescription = null) },
                        onClick = { shareMenuExpanded = false; onSharePdf() },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.sat_invoices_share_xml)) },
                        leadingIcon = { Icon(Icons.Outlined.Description, contentDescription = null) },
                        onClick = { shareMenuExpanded = false; onShareXml() },
                    )
                }
            }
        }
    }
}

@NexoraPreviews
@Composable
private fun InvoiceRowPreview() = PreviewSurface {
    val invoice = CfdiInvoiceResponse(
        id = "i1", uuidFiscal = "uuid-1", tipo = CfdiTipo.RECIBIDAS, rfcEmisor = "CFE370814QI0", nombreEmisor = "CFE Suministrador",
        rfcReceptor = "XAXX010101000", fechaEmision = "2026-12-03T10:15:00", subtotal = 862.07, iva = 137.93, total = 1_000.0,
        moneda = "MXN", estadoSat = CfdiEstadoSat.VIGENTE,
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        InvoiceRow(invoice, onDownloadPdf = {}, onDownloadXml = {}, onSharePdf = {}, onShareXml = {})
        InvoiceRow(
            invoice.copy(id = "i2", tipo = CfdiTipo.EMITIDAS, nombreReceptor = "Cliente SA", total = 4_350.5, estadoSat = CfdiEstadoSat.CANCELADO),
            onDownloadPdf = {}, onDownloadXml = {}, onSharePdf = {}, onShareXml = {},
        )
    }
}
