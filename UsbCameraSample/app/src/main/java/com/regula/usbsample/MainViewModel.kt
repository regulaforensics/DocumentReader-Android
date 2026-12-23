package com.regula.usbsample

import android.content.Context
import android.util.Log
import android.widget.Toast
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.regula.docreaderusbsample.R
import com.regula.documentreader.api.DocumentReader
import com.regula.documentreader.api.completions.IDocumentReaderCompletion
import com.regula.documentreader.api.completions.IDocumentReaderInitCompletion
import com.regula.documentreader.api.config.ScannerConfig
import com.regula.documentreader.api.enums.CameraMode
import com.regula.documentreader.api.enums.DocReaderAction
import com.regula.documentreader.api.enums.Scenario
import com.regula.documentreader.api.errors.DocumentReaderException
import com.regula.documentreader.api.params.DocReaderConfig
import com.regula.documentreader.api.results.DocumentReaderResults
import java.io.IOException
import java.io.InputStream
import java.util.Arrays

class MainViewModel : ViewModel() {

    var flip: Boolean = false
    var angle: Int = 0
    var isInit = false;

    val docReaderCompletion = MutableLiveData<DocumentReaderResults?>()
    val docReaderError = MutableLiveData<DocumentReaderException?>()

    fun initSdk(context: Context) {
        val license = readFileFromAssets("Regula", "regula.license", context)
        val config = license?.let { DocReaderConfig(it) }
        config?.let {
            DocumentReader.Instance().initializeReader(context, it, object : IDocumentReaderInitCompletion {
                override fun onInitCompleted(status: Boolean, e: DocumentReaderException?) {
                    isInit = status;
                    if (!status) {
                        Toast.makeText(
                            context,
                            "Init finished with error: " + (e?.message ?: ""),
                            Toast.LENGTH_LONG
                        ).show()
                        return
                    }
                }
            })
        }
    }

    fun start(context: Context, isUsbCamera: Boolean) {
        val builder = ScannerConfig.Builder(Scenario.SCENARIO_FULL_PROCESS)

        var cameraMode = CameraMode.CAMERA2;

        if (isUsbCamera) {
            builder
                .setUsbCameraMirrorPreview(flip)
                .setCameraRotationAngle(angle)

            cameraMode = CameraMode.CAMERA_EXTERNAL_USB
        }
        val configuration = builder.build()

        DocumentReader.Instance().functionality().edit()
            .setCameraMode(cameraMode)
            .setCameraSize(1920, 1080)
            .apply()
        DocumentReader.Instance()
            .startScanner(context, configuration, object : IDocumentReaderCompletion {
                override fun onCompleted(
                    action: Int,
                    results: DocumentReaderResults?,
                    ex: DocumentReaderException?
                ) {
                    Log.d("Action", action.toString())
                    if (action == DocReaderAction.COMPLETE ||
                        action == DocReaderAction.TIMEOUT) {
                        docReaderCompletion.value = results
                        return
                    }

                    if (action == DocReaderAction.ERROR) {
                        docReaderError.value = ex
                        return
                    }
                }
            })
    }

    fun readFileFromAssets(
        assetPackageName: String,
        fileName: String,
        context: Context
    ): ByteArray? {
        val licInput: InputStream
        try {
            if (context.assets.list(assetPackageName) == null
                || !Arrays.asList(*context.assets.list(assetPackageName)).contains(fileName)
            ) {
                Log.e("FileUtil", "asset: $fileName is absent")
                return null
            }
        } catch (e: IOException) {
            e.printStackTrace()
        }
        try {
            licInput = context.assets.open("$assetPackageName/$fileName")
            val available = licInput.available()
            if (available == 0) return null
            val license = ByteArray(available)
            licInput.read(license)
            licInput.close()
            return license
        } catch (e: Exception) {
            e.message
        }
        return null
    }
}
