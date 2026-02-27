package io.github.jakobhellermann.paperlessuploadcompanion

import android.app.Activity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions.RESULT_FORMAT_PDF
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions.SCANNER_MODE_FULL
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult

class HomeViewModel : ViewModel() {
    private val scanner =
        GmsDocumentScanning.getClient(
            GmsDocumentScannerOptions.Builder()
                .setScannerMode(SCANNER_MODE_FULL)
                .setGalleryImportAllowed(true)
                .setResultFormats(RESULT_FORMAT_PDF)
                .build()
        )

    val scannedPdfs = mutableStateListOf<GmsDocumentScanningResult.Pdf>()

    var scanError by mutableStateOf<String?>(null)
        private set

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
        scannedPdfs.add(pdf)
    }

    fun removePdf(index: Int) {
        scannedPdfs.removeAt(index)
    }

    fun upload() {
        // TODO: upload scannedPdfs to Paperless
    }
}
