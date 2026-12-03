package com.dnfapps.arrmatey.ui.components

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedFilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dnfapps.arrmatey.arr.api.client.CertificateInfo
import com.dnfapps.arrmatey.arr.api.client.parsePemCertificates
import com.dnfapps.arrmatey.datastore.PreferencesStore
import com.dnfapps.arrmatey.instances.model.TlsTrustMode
import com.dnfapps.arrmatey.shared.*
import com.dnfapps.arrmatey.shared.MR
import com.dnfapps.arrmatey.utils.mokoString
import org.koin.compose.koinInject

@Composable
fun SecurityTlsArea(
    tlsTrustMode: TlsTrustMode,
    customCaCertificate: String?,
    onTlsTrustModeChanged: (TlsTrustMode) -> Unit,
    onCustomCaCertificateChanged: (String?) -> Unit,
    modifier: Modifier = Modifier,
    preferencesStore: PreferencesStore = koinInject(),
) {
    val context = LocalContext.current
    val certReadErrorString = mokoString(MR.strings.read_cert_file_failed)
    val invalidFileTypeString = mokoString(MR.strings.invalid_cert_file_type)
    val globalTrustUserCerts by preferencesStore.trustUserCertificates.collectAsStateWithLifecycle(false)

    val effectiveSelectedMode = if (globalTrustUserCerts && tlsTrustMode != TlsTrustMode.CustomCaCertificate) {
        TlsTrustMode.TrustUserCerts
    } else {
        tlsTrustMode
    }

    val certPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val fileName = getFileName(context, uri)
            if (fileName != null &&
                !fileName.endsWith(".crt", ignoreCase = true) &&
                !fileName.endsWith(".pem", ignoreCase = true) &&
                !fileName.endsWith(".cer", ignoreCase = true)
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
        ) {
            Text(
                text = mokoString(MR.strings.security_tls_settings),
                style = MaterialTheme.typography.titleMedium,
            )

            Text(
                text = mokoString(MR.strings.tls_trust_mode_description),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                TlsTrustMode.entries.forEach { mode ->
                    val selected = effectiveSelectedMode == mode
                    val enabled = when (mode) {
                        TlsTrustMode.SystemDefault -> !globalTrustUserCerts
                        TlsTrustMode.TrustUserCerts -> true
                        TlsTrustMode.CustomCaCertificate -> true
                    }
                    ElevatedFilterChip(
                        selected = selected,
                        enabled = enabled,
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
                        } else {
                            null
                        },
                    )
                }
            }

            if (effectiveSelectedMode == TlsTrustMode.CustomCaCertificate) {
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
                                ),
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

                    if (!customCaCertificate.isNullOrBlank()) {
                        val parsedCerts = remember(customCaCertificate) {
                            parsePemCertificates(customCaCertificate)
                        }
                        CertificateDetailsCard(certificates = parsedCerts)
                    }
                }
            }
        }
    }
}

@Composable
private fun CertificateDetailsCard(
    certificates: List<CertificateInfo>,
    modifier: Modifier = Modifier,
) {
    if (certificates.isEmpty()) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
            ),
            modifier = modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Default.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = mokoString(MR.strings.cert_invalid_format),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        }
        return
    }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.Default.VerifiedUser,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = mokoString(MR.strings.cert_details),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                if (certificates.size > 1) {
                    Text(
                        text = mokoString(MR.strings.cert_chain_count, certificates.size),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            certificates.forEachIndexed { index, cert ->
                if (index > 0) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }
                CertificateInfoEntry(cert)
            }
        }
    }
}

@Composable
private fun CertificateInfoEntry(cert: CertificateInfo) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (!cert.commonName.isNullOrBlank() || cert.isCa) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                cert.commonName?.takeIf { it.isNotBlank() }?.let { cn ->
                    Text(
                        text = "${mokoString(MR.strings.cert_common_name)}: $cn",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
                if (cert.isCa) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = MaterialTheme.shapes.extraSmall,
                    ) {
                        Text(
                            text = mokoString(MR.strings.cert_ca_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }

        if (cert.subjectAlternativeNames.isNotEmpty()) {
            Text(
                text = "${mokoString(MR.strings.cert_domains_ips)}: ${cert.subjectAlternativeNames.joinToString(", ")}",
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                color = MaterialTheme.colorScheme.primary,
            )
        }

        cert.issuer?.takeIf { it.isNotBlank() }?.let { issuer ->
            Text(
                text = "${mokoString(MR.strings.cert_issuer)}: $issuer",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        cert.notAfter?.takeIf { it.isNotBlank() }?.let { notAfter ->
            Text(
                text = "${mokoString(MR.strings.cert_valid_until)}: $notAfter",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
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
