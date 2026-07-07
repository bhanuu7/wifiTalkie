package com.wifitalkie

import com.facebook.react.bridge.*
import com.facebook.react.modules.core.DeviceEventManagerModule

class WifiDirectModule(private val reactContext: ReactApplicationContext) :
    ReactContextBaseJavaModule(reactContext) {

    private val repo = WifiDirectRepository(reactContext) { state ->
        sendEvent("WifiDirectState", state)
    }

    override fun getName(): String = "WifiDirectModule"

    @ReactMethod
    fun hostSession(promise: Promise) {
        repo.hostSession(promise)
    }

    @ReactMethod
    fun discoverPeers(promise: Promise) {
        repo.discoverPeers(promise)
    }

    @ReactMethod
    fun connectToPeer(deviceAddress: String, promise: Promise) {
        repo.connectToPeer(deviceAddress, promise)
    }

    @ReactMethod
    fun disconnect(promise: Promise) {
        repo.disconnect(promise)
    }

    private fun sendEvent(eventName: String, params: WritableMap) {
        reactContext
            .getJSModule(DeviceEventManagerModule.RCTDeviceEventEmitter::class.java)
            .emit(eventName, params)
    }

    override fun invalidate() {
        super.invalidate()
        repo.cleanup()
    }
}