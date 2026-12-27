package com.example.omrgrader

import android.app.Application
import android.util.Log
import org.opencv.android.OpenCVLoader

class OmrApp : Application() {
    override fun onCreate() {
        super.onCreate()
        if (!OpenCVLoader.initLocal()) Log.e("OmrApp", "OpenCV failed to load")
    }
}
