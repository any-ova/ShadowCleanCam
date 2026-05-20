package com.any_ova.shadowcleancam.camera

import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.any_ova.shadowcleancam.MainViewModel

class CameraXAnalyzer(
    private val viewModel: MainViewModel
) : ImageAnalysis.Analyzer {

    override fun analyze(image: ImageProxy) {
        viewModel.analyzeFrame(image)
    }
}