package io.github.jakobhellermann.paperlessuploadcompanion

import android.app.Activity
import android.app.Application
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions.RESULT_FORMAT_PDF
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions.SCANNER_MODE_FULL
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

sealed interface UploadState {
    data object Idle : UploadState

    data object Uploading : UploadState

    data object Success : UploadState

    data class Failed(val message: String) : UploadState
}

data class ScannedDocument(val pdf: GmsDocumentScanningResult.Pdf, val isUploaded: Boolean = false)

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val scanner =
        GmsDocumentScanning.getClient(
            GmsDocumentScannerOptions.Builder()
                .setScannerMode(SCANNER_MODE_FULL)
                .setGalleryImportAllowed(true)
                .setResultFormats(RESULT_FORMAT_PDF)
                .build()
        )

    private var address = ""
    private var token = ""

    val scannedDocs = mutableStateListOf<ScannedDocument>()

    var scanError by mutableStateOf<String?>(null)
        private set

    var uploadState by mutableStateOf<UploadState>(UploadState.Idle)
        private set

    fun setConnectionConfig(address: String, token: String) {
        this.address = address
        this.token = token
    }

    fun startScan(activity: Activity, launcher: ActivityResultLauncher<IntentSenderRequest>) {
        scanError = null
        scanner
            .getStartScanIntent(activity)
            .addOnSuccessListener { intentSender ->
                launcher.launch(IntentSenderRequest.Builder(intentSender).build())
            }
            .addOnFailureListener { e -> scanError = e.message ?: "Failed to start scanner" }
    }

    fun onScanResult(pdf: GmsDocumentScanningResult.Pdf) {
        scannedDocs.add(ScannedDocument(pdf))
    }

    fun removeDoc(index: Int) {
        scannedDocs.removeAt(index)
    }

    fun resetUploadState() {
        uploadState = UploadState.Idle
    }

    fun upload() {
        uploadState = UploadState.Uploading
        viewModelScope.launch {
            val api = PaperlessApi.create(address)
            val contentResolver = getApplication<Application>().contentResolver
            val errors = mutableListOf<String>()

            for ((index, doc) in scannedDocs.withIndex().filter { !it.value.isUploaded }) {
                try {
                    val bytes =
                        withContext(Dispatchers.IO) {
                            contentResolver.openInputStream(doc.pdf.uri)?.use { it.readBytes() }
                                ?: error("Could not open PDF")
                        }
                    val part =
                        MultipartBody.Part.createFormData(
                            "document",
                            "scan.pdf",
                            bytes.toRequestBody("application/pdf".toMediaType()),
                        )
                    val response = api.postDocument(token.asBearerToken(), part)
                    if (response.isSuccessful) {
                        scannedDocs[index] = doc.copy(isUploaded = true)
                    } else {
                        val body = withContext(Dispatchers.IO) { response.errorBody()?.string() }
                        errors.add("HTTP ${response.code()}: $body")
                    }
                } catch (e: Exception) {
                    errors.add(e.message ?: "Unknown error")
                }
            }

            uploadState =
                if (errors.isEmpty()) UploadState.Success
                else UploadState.Failed(errors.joinToString("\n"))
        }
    }
}
