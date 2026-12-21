package com.mohammad.sport.ui

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

/** ML Kit text recognition بالموديل المدمج (bundled) — بيشتغل من غير Play Services،
 *  وهو شرط الهواوي من غير GMS. الموديل اللاتيني كافي لأرقام وأسماء تقرير هواوي. */
suspend fun recognizeReportText(context: Context, uri: Uri): String =
    recognize(InputImage.fromFilePath(context, uri))

suspend fun recognizeReportText(bitmap: Bitmap): String =
    recognize(InputImage.fromBitmap(bitmap, 0))

private suspend fun recognize(image: InputImage): String {
    val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    try {
        return suspendCancellableCoroutine { cont ->
            recognizer.process(image)
                .addOnSuccessListener { cont.resume(it.text) }
                .addOnFailureListener { cont.resumeWithException(it) }
        }
    } finally {
        recognizer.close()
    }
}
