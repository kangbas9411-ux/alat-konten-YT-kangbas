package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CreatorToolType
import com.example.data.model.VaultItem
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.StudioErrorBanner
import com.example.ui.components.StudioLoadingBox
import com.example.ui.components.StudioShareUtils
import com.example.ui.components.accentColor
import com.example.ui.components.icon
import com.example.ui.theme.studioCardContainerColor
import com.example.ui.viewmodel.VaultListState
import com.example.util.SmartTypoHelper

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VaultScreen(
    vaultState: VaultListState,
    onTogglePin: (VaultItem) -> Unit,
    onCreateNote: (String, String, List<String>) -> Unit,
    onUpdateItem: (String, String, String?, String, List<String>) -> Unit,
    onDeleteItem: (String) -> Unit,
    onOpenTool: (CreatorToolType) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedToolFilter by remember { mutableStateOf<CreatorToolType?>(null) }
    var selectedDetailItem by remember { mutableStateOf<VaultItem?>(null) }
    var showQuickAddDialog by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 80.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                SectionHeaderRow(
                    title = "Gudang Konten",
                    subtitle = "Arsip cloud seluruh riset SEO, Plan Konten, Lirik & Catatan Kreator"
                )
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Cari judul, isi, atau tag...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Clear, contentDescription = "Hapus")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = studioCardContainerColor(),
                        unfocusedContainerColor = studioCardContainerColor(),
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vault_search_input")
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedToolFilter == null,
                            onClick = { selectedToolFilter = null },
                            label = { Text("Semua") },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = studioCardContainerColor(),
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                    items(CreatorToolType.entries) { tool ->
                        FilterChip(
                            selected = selectedToolFilter == tool,
                            onClick = {
                                selectedToolFilter = if (selectedToolFilter == tool) null else tool
                            },
                            label = { Text(tool.shortLabel) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = studioCardContainerColor(),
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }
            }

            when (vaultState) {
                is VaultListState.Loading -> item {
                    StudioLoadingBox("Memuat Gudang Konten dari cloud...")
                }

                is VaultListState.Error -> item {
                    StudioErrorBanner(vaultState.message)
                }

                is VaultListState.Success -> {
                    val q = searchQuery.trim()
                    val filtered = vaultState.items
                        .mapNotNull { item ->
                            val matchType = selectedToolFilter == null || item.resolvedToolType == selectedToolFilter
                            if (!matchType) return@mapNotNull null
                            if (q.isEmpty()) return@mapNotNull item to 100
                            val score = SmartTypoHelper.scoreFuzzyMatch(
                                rawQuery = q,
                                candidateTexts = listOf(
                                    item.title,
                                    item.contentBody,
                                    item.tags.joinToString(" "),
                                    item.resolvedToolType.label
                                )
                            )
                            if (score > 0) item to score else null
                        }
                        .let { list ->
                            if (q.isEmpty()) list.map { it.first }
                            else list.sortedByDescending { it.second }.map { it.first }
                        }

                    if (filtered.isEmpty()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = studioCardContainerColor()),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.BookmarkBorder,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(32.dp)
                                    )
                                    Text(
                                        text = if (vaultState.items.isEmpty()) {
                                            "Gudang Konten Masih Kosong"
                                        } else {
                                            "Tidak Ada Konten yang Cocok"
                                        },
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "Jalankan Asisten SEO YT, Plan Konten, atau tekan tombol + untuk menyimpan ide konten pertamamu.",
                                        fontSize = 11.5.sp,
                                        lineHeight = 15.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Button(
                                        onClick = { onOpenTool(CreatorToolType.SEO) },
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text("Buka Asisten SEO YT", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    } else {
                        items(filtered, key = { it.id }) { item ->
                            VaultItemCard(
                                item = item,
                                onClick = { selectedDetailItem = item },
                                onTogglePin = { onTogglePin(item) },
                                onCopy = {
                                    StudioShareUtils.copyText(context, item.title, item.contentBody)
                                },
                                onShare = {
                                    StudioShareUtils.shareText(context, item.title, item.contentBody)
                                }
                            )
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showQuickAddDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("vault_add_fab")
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Tambah catatan ide konten")
        }
    }

    selectedDetailItem?.let { item ->
        VaultDetailEditDialog(
            item = item,
            onDismiss = { selectedDetailItem = null },
            onSave = { title, summary, body, tags ->
                onUpdateItem(item.id, title, summary, body, tags)
                selectedDetailItem = null
            },
            onDelete = {
                onDeleteItem(item.id)
                selectedDetailItem = null
            },
            onCopy = {
                StudioShareUtils.copyText(context, item.title, item.contentBody)
            }
        )
    }

    if (showQuickAddDialog) {
        QuickAddVaultDialog(
            onDismiss = { showQuickAddDialog = false },
            onSave = { title, body, tags ->
                onCreateNote(title, body, tags)
                showQuickAddDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VaultItemCard(
    item: VaultItem,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit
) {
    val tool = item.resolvedToolType
    val accent = tool.accentColor()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("vault_item_${item.id}"),
        colors = CardDefaults.cardColors(containerColor = studioCardContainerColor()),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = tool.icon(),
                        contentDescription = tool.label,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    color = accent.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = tool.shortLabel,
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = onTogglePin) {
                    Icon(
                        imageVector = if (item.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                        contentDescription = if (item.pinned) "Lepas sematan" else "Sematkan",
                        tint = if (item.pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onCopy) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = "Salin",
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onShare) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = "Bagikan",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (item.summary.isNotBlank()) {
                Text(
                    text = item.summary,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = item.contentBody,
                fontSize = 11.5.sp,
                lineHeight = 15.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (item.tags.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item.tags.take(4).forEach { tag ->
                        AssistChip(
                            onClick = onClick,
                            label = { Text(tag, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultDetailEditDialog(
    item: VaultItem,
    onDismiss: () -> Unit,
    onSave: (String, String?, String, List<String>) -> Unit,
    onDelete: () -> Unit,
    onCopy: () -> Unit
) {
    var isEditing by remember { mutableStateOf(false) }
    var title by remember(item) { mutableStateOf(item.title) }
    var summary by remember(item) { mutableStateOf(item.summary) }
    var body by remember(item) { mutableStateOf(item.contentBody) }
    var tagsRaw by remember(item) { mutableStateOf(item.tags.joinToString(", ")) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (isEditing) "Edit Konten" else item.title)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isEditing) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Judul") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = summary,
                        onValueChange = { summary = it },
                        label = { Text("Ringkasan") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("Isi Konten") },
                        minLines = 5,
                        maxLines = 10,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = tagsRaw,
                        onValueChange = { tagsRaw = it },
                        label = { Text("Tag (pisahkan koma)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    if (item.summary.isNotBlank()) {
                        Text(
                            text = item.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Text(item.contentBody, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            if (isEditing) {
                Button(onClick = {
                    val tags = tagsRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    onSave(title, summary.ifBlank { null }, body, tags)
                }) {
                    Text("Simpan")
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = onCopy) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Salin")
                    }
                    Button(onClick = { isEditing = true }) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Edit")
                    }
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onDelete) {
                    Icon(
                        Icons.Filled.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
                TextButton(onClick = onDismiss) {
                    Text("Tutup")
                }
            }
        }
    )
}

@Composable
private fun QuickAddVaultDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, List<String>) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var tagsRaw by remember { mutableStateOf("ide, kangbas") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Catatan Ide Konten Baru") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Judul Ide") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Detail Naskah / Catatan") },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tagsRaw,
                    onValueChange = { tagsRaw = it },
                    label = { Text("Tag (pisahkan koma)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val tags = tagsRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    onSave(title, body, tags)
                },
                enabled = title.isNotBlank() && body.isNotBlank()
            ) {
                Text("Simpan ke Gudang")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}
