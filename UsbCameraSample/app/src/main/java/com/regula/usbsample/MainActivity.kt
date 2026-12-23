package com.regula.usbsample

import android.os.Bundle
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.ViewModelProvider
import com.regula.docreaderusbsample.R
import com.regula.docreaderusbsample.databinding.ActivityMainBinding
import com.regula.documentreader.api.enums.eGraphicFieldType

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private val viewModel: MainViewModel by lazy {
        ViewModelProvider(this, MainViewModelFactory())[MainViewModel::class.java]
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyEdgeToEdgeInsets()

        setupButtons()
        observeResults()

        if(!viewModel.isInit)
            viewModel.initSdk(this)
    }


    private fun setupButtons() {
        binding.nativeCameraButton.setOnClickListener {
            if (!applySettingsFromUi()) return@setOnClickListener
            clearResult()
            viewModel.start(this, isUsbCamera = false)
        }
        binding.usbCameraButton.setOnClickListener {
            if (!applySettingsFromUi()) return@setOnClickListener
            clearResult()
            viewModel.start(this, isUsbCamera = true)
        }
    }

    private fun applySettingsFromUi(): Boolean {

        viewModel.angle = when (binding.rotationGroup.checkedRadioButtonId) {
            R.id.rotation90 -> 90
            R.id.rotation180 -> 180
            R.id.rotation270 -> 270
            else -> 0
        }
        viewModel.flip = binding.flipCheckbox.isChecked
        return true
    }

    private fun observeResults() {
        viewModel.docReaderCompletion.observe(this) { response ->
            response ?: return@observe
            response.let {
                binding.resultStatus.text = response.documentType.firstOrNull()?.name
                binding.resultImage.setImageBitmap(response.getGraphicFieldImageByType(
                    eGraphicFieldType.GF_DOCUMENT_IMAGE))
            }
        }
        viewModel.docReaderError.observe(this) { response ->
            response ?: return@observe
            response.let {
                binding.resultStatus.text = response.message
                binding.resultImage.setImageBitmap(null)
            }
        }
    }

    private fun clearResult() {
        binding.resultStatus.text = ""
        binding.resultImage.setImageBitmap(null)
    }

    private fun applyEdgeToEdgeInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
                        or WindowInsetsCompat.Type.displayCutout()
            )
            (view.layoutParams as? ViewGroup.MarginLayoutParams)?.also { params ->
                params.setMargins(
                    systemBars.left,
                    systemBars.top,
                    systemBars.right,
                    systemBars.bottom
                )
                view.layoutParams = params
            }
            insets
        }
    }
}
