package com.example.applicationproject.ui.theme

import android.content.Context
import android.graphics.Bitmap
import com.googlecode.tesseract.android.TessBaseAPI
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

object TessDataManager {
    fun initTessData(context: Context): String? {
        // Tesseract expects the path to the folder CONTAINING 'tessdata'
        val tesseractDir = File(context.filesDir, "tesseract")
        val tessdataDir = File(tesseractDir, "tessdata")
        
        if (!tessdataDir.exists()) tessdataDir.mkdirs()

        val trainedData = File(tessdataDir, "eng.traineddata")

        if (!trainedData.exists()) {
            try {
                context.assets.open("tessdata/eng.traineddata").use { input ->
                    FileOutputStream(trainedData).use { output ->
                        val buffer = ByteArray(1024)
                        var read: Int
                        while (input.read(buffer).also { read = it } != -1) {
                            output.write(buffer, 0, read)
                        }
                    }
                }
            } catch (e: IOException) {
                e.printStackTrace()
                return null
            }
        }

        return tesseractDir.absolutePath
    }
}

class TesseractOCR {
    private var tessBaseAPI: TessBaseAPI? = null

    fun init(context: Context) {
        val dataPath = TessDataManager.initTessData(context)
        if (dataPath != null) {
            tessBaseAPI = TessBaseAPI()
            tessBaseAPI?.init(dataPath, "eng")
            tessBaseAPI?.pageSegMode = TessBaseAPI.PageSegMode.PSM_AUTO
        }
    }

    fun recognizeText(bitmap: Bitmap?): String {
        if (tessBaseAPI == null || bitmap == null) return ""
        tessBaseAPI?.setImage(bitmap)
        return tessBaseAPI?.utF8Text ?: ""
    }

    fun release() {
        tessBaseAPI?.end()
        tessBaseAPI = null
    }
}
