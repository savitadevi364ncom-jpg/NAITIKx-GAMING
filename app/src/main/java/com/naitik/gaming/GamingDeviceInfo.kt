package com.naitik.gaming

import android.os.Build

data class DeviceDetails(
    val manufacturer: String,
    val model: String,
    val androidVersion: String,
    val sdkVersion: Int
)

class GamingDeviceInfo {

    fun getDeviceDetails(): DeviceDetails {
        return DeviceDetails(
            manufacturer = Build.MANUFACTURER,
            model = Build.MODEL,
            androidVersion = Build.VERSION.RELEASE,
            sdkVersion = Build.VERSION.SDK_INT
        )
    }
}
