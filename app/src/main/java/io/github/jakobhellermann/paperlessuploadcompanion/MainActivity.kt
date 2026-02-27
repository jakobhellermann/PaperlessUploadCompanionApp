package io.github.jakobhellermann.paperlessuploadcompanion

import android.app.Activity
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts.StartIntentSenderForResult
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import kotlinx.coroutines.flow.first
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import io.github.jakobhellermann.paperlessuploadcompanion.ui.theme.PaperlessUploadCompanionTheme

private sealed interface Screen {
    data object Loading : Screen

    data object Setup : Screen

    data object Home : Screen
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PaperlessUploadCompanionTheme {
                val vm: SetupViewModel = viewModel()
                val homeVm: HomeViewModel = viewModel()
                var screen by remember { mutableStateOf<Screen>(Screen.Loading) }

                LaunchedEffect(Unit) {
                    val saved = ConfigRepository(applicationContext).config.first()
                    if (saved != null) {
                        homeVm.setConnectionConfig(saved.address, saved.token)
                        screen = Screen.Home
                    } else {
                        screen = Screen.Setup
                    }
                }
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    contentWindowInsets = WindowInsets.safeDrawing,
                ) { innerPadding ->
                    AnimatedContent(
                        targetState = screen,
                        modifier = Modifier.padding(innerPadding),
                        label = "screen-transition",
                    ) { current ->
                        when (current) {
                            Screen.Loading ->
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator()
                                }
                            Screen.Setup ->
                                SetupScreen(
                                    vm = vm,
                                    onSetupComplete = {
                                        homeVm.setConnectionConfig(
                                            vm.addressState.text.toString(),
                                            vm.tokenState.text.toString(),
                                        )
                                        screen = Screen.Home
                                    },
                                )
                            Screen.Home ->
                                HomeScreen(
                                    vm = homeVm,
                                    onNavigateToSetup = {
                                        vm.resetToIdle()
                                        screen = Screen.Setup
                                    },
                                )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SetupScreen(onSetupComplete: () -> Unit, vm: SetupViewModel) {
    val state = vm.checkState
    var tokenVisible by remember { mutableStateOf(false) }

    LaunchedEffect(state) { if (state is CheckState.Success) onSetupComplete() }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Paperless Setup", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Connect to your Paperless-ngx instance",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(32.dp))

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    state = vm.addressState,
                    label = { Text("Server Address") },
                    placeholder = { Text("http://paperless.local") },
                    modifier = Modifier.fillMaxWidth(),
                    lineLimits = TextFieldLineLimits.SingleLine,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    isError = state is CheckState.Failed,
                    enabled = state !is CheckState.Checking,
                )
                OutlinedTextField(
                    state = vm.tokenState,
                    label = { Text("API Token") },
                    modifier = Modifier.fillMaxWidth(),
                    lineLimits = TextFieldLineLimits.SingleLine,
                    outputTransformation =
                        if (tokenVisible) null
                        else OutputTransformation { replace(0, length, "\u2022".repeat(length)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { tokenVisible = !tokenVisible }) {
                            Icon(
                                if (tokenVisible) Icons.Filled.VisibilityOff
                                else Icons.Filled.Visibility,
                                contentDescription =
                                    if (tokenVisible) "Hide token" else "Show token",
                            )
                        }
                    },
                    isError = state is CheckState.Failed,
                    enabled = state !is CheckState.Checking,
                )
            }
        }

        AnimatedVisibility(
            visible = state is CheckState.Failed,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            (state as? CheckState.Failed)?.let { failed ->
                Text(
                    text = failed.message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        Button(
            onClick = { vm.checkConfig() },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            enabled =
                vm.addressState.text.isNotBlank() &&
                    vm.tokenState.text.isNotBlank() &&
                    state !is CheckState.Checking,
        ) {
            if (state is CheckState.Checking) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            } else {
                Text("Verify Connection")
            }
        }
    }
}

@Composable
private fun HomeScreen(onNavigateToSetup: () -> Unit, vm: HomeViewModel) {
    val activity = LocalActivity.current ?: return

    LaunchedEffect(vm.uploadState) {
        when (val state = vm.uploadState) {
            is UploadState.Success -> {
                Toast.makeText(activity, "Uploaded successfully!", Toast.LENGTH_SHORT).show()
                vm.resetUploadState()
            }
            is UploadState.Failed -> {
                Toast.makeText(activity, state.message, Toast.LENGTH_LONG).show()
                vm.resetUploadState()
            }
            else -> Unit
        }
    }

    val scannerLauncher =
        rememberLauncherForActivityResult(StartIntentSenderForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                val pdf = GmsDocumentScanningResult.fromActivityResultIntent(result.data)?.pdf
                if (pdf != null) vm.onScanResult(pdf)
            }
        }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp).padding(bottom = 16.dp)
        ) {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(top = 56.dp, bottom = 8.dp),
            ) {
                if (vm.scannedDocs.isEmpty()) {
                    item {
                        Box(Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                "Tap Scan to add a document",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    itemsIndexed(vm.scannedDocs) { index, doc ->
                        ScannedPdfItem(doc, onRemove = { vm.removeDoc(index) })
                    }
                }
            }

            vm.scanError?.let { error ->
                Text(
                    error,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { vm.startScan(activity, scannerLauncher) },
                    modifier = Modifier.weight(1f),
                    enabled = vm.uploadState !is UploadState.Uploading,
                ) {
                    Text("Scan")
                }
                Button(
                    onClick = { vm.upload() },
                    modifier = Modifier.weight(1f),
                    enabled =
                        vm.scannedDocs.any { !it.isUploaded } &&
                            vm.uploadState !is UploadState.Uploading,
                ) {
                    if (vm.uploadState is UploadState.Uploading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Text("Upload")
                    }
                }
            }
        }

        IconButton(
            onClick = onNavigateToSetup,
            modifier = Modifier.align(Alignment.TopEnd).padding(4.dp),
        ) {
            Icon(Icons.Filled.Settings, contentDescription = "Settings")
        }
    }
}

@Composable
private fun ScannedPdfItem(doc: ScannedDocument, onRemove: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier =
                Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    .alpha(if (doc.isUploaded) 0.5f else 1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                if (doc.isUploaded) Icons.Filled.CheckCircle else Icons.Filled.Description,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Text(
                "${doc.pdf.pageCount} ${if (doc.pdf.pageCount == 1) "page" else "pages"}",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
            )
            IconButton(onClick = onRemove) {
                Icon(Icons.Filled.Close, contentDescription = "Remove")
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SetupScreenPreview() {
    PaperlessUploadCompanionTheme { SetupScreen(onSetupComplete = {}, vm = viewModel()) }
}
