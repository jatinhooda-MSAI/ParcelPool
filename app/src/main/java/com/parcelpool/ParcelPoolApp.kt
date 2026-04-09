package com.parcelpool

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Application class — annotated with @HiltAndroidApp to enable Hilt DI
 * across the entire app. Hilt generates the Dagger component here.
 */
@HiltAndroidApp
class ParcelPoolApp : Application()
