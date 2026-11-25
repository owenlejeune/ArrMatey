package com.dnfapps.arrmatey.ui.components

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.ExpandCircleDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedFilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dnfapps.arrmatey.instances.model.TlsTrustMode
import com.dnfapps.arrmatey.shared.*
import com.dnfapps.arrmatey.shared.MR
import com.dnfapps.arrmatey.utils.mokoString

@Composable
fun SecurityTlsArea(
    tlsTrustMode: TlsTrustMode,
    customCaCertificate: String?,
    onTlsTrustModeChanged: (TlsTrustMode) -> Unit,
    onCustomCaCertificateChanged: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val certReadErrorString = mokoString(MR.strings.read_cert_file_failed)
    val invalidFileTypeString = mokoString(MR.strings.invalid_cert_file_type)

    val certPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val fileName = getFileName(context, uri)
            if (fileName != null &&
                (!fileName.endsWith(".crt", ignoreCase = true) &&
                !fileName.endsWith(".pem", ignoreCase = true))
            ) {
                Toast.makeText(context, invalidFileTypeString, Toast.LENGTH_SHORT).show()
                return@rememberLauncherForActivityResult
            }
            try {
                val content = context.contentResolver.openInputStream(uri)?.use {
                    it.bufferedReader().readText()
                }
                if (!content.isNullOrBlank()) {
                    onCustomCaCertificateChanged(content)
                }
            } catch (_: Exception) {
                Toast.makeText(context, certReadErrorString, Toast.LENGTH_SHORT).show()
            }
        }
    }

    var tlsExpanded by remember { mutableStateOf(tlsTrustMode != TlsTrustMode.SystemDefault) }

    TlsSection(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { tlsExpanded = !tlsExpanded },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = mokoString(MR.strings.security_tls_settings),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Icon(
                imageVector = Icons.Default.ExpandCircleDown,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
        }

        AnimatedVisibility(visible = tlsExpanded) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(top = 8.dp),
            ) {
                Text(
                    text = mokoString(MR.strings.tls_trust_mode),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TlsTrustMode.entries.forEach { mode ->
                        val selected = tlsTrustMode == mode
                        ElevatedFilterChip(
                            selected = selected,
                            onClick = { onTlsTrustModeChanged(mode) },
                            label = { Text(text = mokoString(mode.resource)) },
                            leadingIcon = if (selected) {
                                {
                                    Icon(
                                        imageVector = Icons.Default.Done,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            } else null,
                        )
                    }
                }

                if (tlsTrustMode == TlsTrustMode.CustomCaCertificate) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AMOutlinedTextField(
                            value = customCaCertificate.orEmpty(),
                            onValueChange = { onCustomCaCertificateChanged(it.ifBlank { null }) },
                            label = mokoString(MR.strings.pem_certificate_content),
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 3,
                            maxLines = 6,
                        )
                        FilledTonalButton(
                            onClick = {
                                certPickerLauncher.launch(
                                    arrayOf(
                                        "application/x-x509-ca-cert",
                                        "application/x-pem-file",
                                        "application/pkix-cert",
                                        "text/plain",
                                        "*/*",
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                imageVector = Icons.Default.UploadFile,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp).size(18.dp),
                            )
                            Text(mokoString(MR.strings.import_certificate_file))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TlsSection(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

private fun getFileName(context: Context, uri: Uri): String? {
    var name: String? = null
    if (uri.scheme == "content") {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index != -1) {
                    name = cursor.getString(index)
                }
            }
        }
    }
    if (name == null) {
        name = uri.path?.let { path ->
            val cut = path.lastIndexOf('/')
            if (cut != -1) path.substring(cut + 1) else path
        }
    }
    return name
}
