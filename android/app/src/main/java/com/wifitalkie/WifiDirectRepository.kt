package com.wifitalkie

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.wifi.p2p.WifiP2pConfig
import android.net.wifi.p2p.WifiP2pDevice
import android.net.wifi.p2p.WifiP2pGroup
import android.net.wifi.p2p.WifiP2pInfo
import android.net.wifi.p2p.WifiP2pManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.facebook.react.bridge.Arguments
import com.facebook.react.bridge.Promise
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.bridge.WritableArray
import com.facebook.react.bridge.WritableMap
import android.util.Log

class WifiDirectRepository(
    private val reactContext: ReactApplicationContext,
    private val onStateChanged: (WritableMap) -> Unit
) {

    private val TAG = "WifiDirectDebug"
    private val manager =
        reactContext.getSystemService(Context.WIFI_P2P_SERVICE) as WifiP2pManager

    private val channel: WifiP2pManager.Channel =
        manager.initialize(reactContext, reactContext.mainLooper, null)

    private var receiver: WifiDirectReceiver? = null
    private var receiverRegistered = false

    private var currentPeers: List<WifiP2pDevice> = emptyList()
    private var currentConnectedDeviceName: String? = null
    private var isWifiP2pEnabled: Boolean = false
    private var isHosting: Boolean = false
    private var isConnected: Boolean = false
    private var isGroupOwner: Boolean = false
    private var statusMessage: String = "Idle"

    init {
        registerReceiver()
    }

    fun cleanup() {
        unregisterReceiver()
    }

    private fun registerReceiver() {
        if (receiverRegistered) return

        receiver = WifiDirectReceiver(
            manager = manager,
            channel = channel,
            onWifiStateChanged = { enabled ->
                isWifiP2pEnabled = enabled
                statusMessage = if (enabled) "Wi-Fi Direct enabled" else "Wi-Fi Direct disabled"
                emitState()
            },
            onPeersChanged = {
                requestPeers()
            },
            onConnectionChanged = {
                requestConnectionInfo()
                requestGroupInfo()
            },
            onThisDeviceChanged = { device ->
                emitState(deviceName = device?.deviceName)
            }
        )

        val filter = IntentFilter().apply {
            addAction(WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION)
            addAction(WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION)
            addAction(WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION)
            addAction(WifiP2pManager.WIFI_P2P_THIS_DEVICE_CHANGED_ACTION)
        }

        reactContext.registerReceiver(receiver, filter)
        receiverRegistered = true
    }

    private fun unregisterReceiver() {
        if (!receiverRegistered || receiver == null) return
        reactContext.unregisterReceiver(receiver)
        receiverRegistered = false
        receiver = null
    }

    private fun hasRequiredPermissions(): Boolean {
        val sdk = Build.VERSION.SDK_INT

        val fineLocationGranted = ContextCompat.checkSelfPermission(
            reactContext,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val nearbyWifiGranted = if (sdk >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                reactContext,
                Manifest.permission.NEARBY_WIFI_DEVICES
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        Log.d(
            TAG,
            "hasRequiredPermissions sdk=$sdk fineLocationGranted=$fineLocationGranted nearbyWifiGranted=$nearbyWifiGranted"
        )

        return if (sdk >= Build.VERSION_CODES.TIRAMISU) {
            nearbyWifiGranted
        } else {
            fineLocationGranted
        }
    }

    private fun rejectIfNoPermissions(promise: Promise): Boolean {
        Log.d(TAG, "rejectIfNoPermissions")
        if (!hasRequiredPermissions()) {
            promise.reject(
                "PERMISSION_MISSING",
                "Missing required Wi-Fi Direct permissions. Grant Nearby Wi-Fi Devices and Location."
            )
            statusMessage = "Permission missing"
            emitState()
            return true
        }
        return false
    }

    @SuppressLint("MissingPermission")
    fun hostSession(promise: Promise) {
         Log.d(TAG, "hostSession called")
        if (rejectIfNoPermissions(promise)) return

        statusMessage = "Creating host session..."
        isHosting = true
        emitState()

        manager.createGroup(channel, object : WifiP2pManager.ActionListener {
            override fun onSuccess() {
                statusMessage = "Host session created. Waiting for friend..."
                isHosting = true
                emitState(role = "Host")
                promise.resolve("Host session started")
            }

            override fun onFailure(reason: Int) {
                isHosting = false
                statusMessage = "Failed to host session: ${reasonToText(reason)}"
                emitState(error = statusMessage)
                promise.reject("CREATE_GROUP_FAILED", statusMessage)
            }
        })
    }

    @SuppressLint("MissingPermission")
    fun discoverPeers(promise: Promise) {
        Log.d(TAG, "discoverPeers called")
        if (rejectIfNoPermissions(promise)) return

        statusMessage = "Discovering nearby devices..."
        emitState()

        manager.discoverPeers(channel, object : WifiP2pManager.ActionListener {
            override fun onSuccess() {
                statusMessage = "Scanning for nearby devices..."
                emitState()
                promise.resolve("Peer discovery started")
            }

            override fun onFailure(reason: Int) {
                statusMessage = "Failed to discover peers: ${reasonToText(reason)}"
                emitState(error = statusMessage)
                promise.reject("DISCOVER_FAILED", statusMessage)
            }
        })
    }

    @SuppressLint("MissingPermission")
    fun connectToPeer(deviceAddress: String, promise: Promise) {
        Log.d(TAG, "connectToPeer called for $deviceAddress")
        if (rejectIfNoPermissions(promise)) return

        val config = WifiP2pConfig().apply {
            this.deviceAddress = deviceAddress
        }

        statusMessage = "Connecting to friend..."
        emitState()

        manager.connect(channel, config, object : WifiP2pManager.ActionListener {
            override fun onSuccess() {
                statusMessage = "Connection request sent"
                emitState()
                promise.resolve("Connection request sent")
            }

            override fun onFailure(reason: Int) {
                statusMessage = "Failed to connect: ${reasonToText(reason)}"
                emitState(error = statusMessage)
                promise.reject("CONNECT_FAILED", statusMessage)
            }
        })
    }

    @SuppressLint("MissingPermission")
    fun disconnect(promise: Promise) {
        manager.removeGroup(channel, object : WifiP2pManager.ActionListener {
            override fun onSuccess() {
                isHosting = false
                isConnected = false
                isGroupOwner = false
                currentConnectedDeviceName = null
                currentPeers = emptyList()
                statusMessage = "Disconnected"
                emitState(role = "None")
                promise.resolve("Disconnected")
            }

            override fun onFailure(reason: Int) {
                statusMessage = "Failed to disconnect: ${reasonToText(reason)}"
                emitState(error = statusMessage)
                promise.reject("DISCONNECT_FAILED", statusMessage)
            }
        })
    }

    @SuppressLint("MissingPermission")
    private fun requestPeers() {
        if (!hasRequiredPermissions()) return

        manager.requestPeers(channel) { peers ->
            currentPeers = peers.deviceList.toList()
            statusMessage = if (currentPeers.isEmpty()) {
                "No nearby devices found"
            } else {
                "Found ${currentPeers.size} nearby device(s)"
            }
            emitState()
        }
    }

    @SuppressLint("MissingPermission")
    private fun requestConnectionInfo() {
        if (!hasRequiredPermissions()) return

        manager.requestConnectionInfo(channel) { info: WifiP2pInfo ->
            isConnected = info.groupFormed
            isGroupOwner = info.isGroupOwner

            statusMessage = when {
                info.groupFormed && info.isGroupOwner -> "Connected as Host"
                info.groupFormed -> "Connected as Client"
                else -> "Not connected"
            }

            emitState(role = if (info.groupFormed) {
                if (info.isGroupOwner) "Host" else "Client"
            } else {
                "None"
            })
        }
    }

    @SuppressLint("MissingPermission")
    private fun requestGroupInfo() {
        if (!hasRequiredPermissions()) return

        manager.requestGroupInfo(channel) { group: WifiP2pGroup? ->
            if (group != null) {
                currentConnectedDeviceName = when {
                    group.owner != null && !isGroupOwner -> group.owner.deviceName
                    group.clientList.isNotEmpty() && isGroupOwner -> group.clientList.first().deviceName
                    else -> null
                }
            } else {
                currentConnectedDeviceName = null
            }

            emitState()
        }
    }

    private fun peersToWritableArray(peers: List<WifiP2pDevice>): WritableArray {
        val array = Arguments.createArray()
        peers.forEach { peer ->
            val map = Arguments.createMap().apply {
                putString("deviceName", peer.deviceName ?: "Unknown device")
                putString("deviceAddress", peer.deviceAddress ?: "")
                putInt("status", peer.status)
            }
            array.pushMap(map)
        }
        return array
    }

    private fun emitState(
        role: String? = null,
        error: String? = null,
        deviceName: String? = null
    ) {
        val state = Arguments.createMap().apply {
            putBoolean("isWifiP2pEnabled", isWifiP2pEnabled)
            putBoolean("isHosting", isHosting)
            putBoolean("isConnected", isConnected)
            putBoolean("isGroupOwner", isGroupOwner)
            putString("statusMessage", statusMessage)
            putString("role", role ?: if (isConnected) {
                if (isGroupOwner) "Host" else "Client"
            } else {
                "None"
            })
            putString("connectedDeviceName", currentConnectedDeviceName ?: "Not connected")
            putString("thisDeviceName", deviceName ?: "")
            putArray("peers", peersToWritableArray(currentPeers))
            putString("errorMessage", error)
        }

        onStateChanged(state)
    }

    private fun reasonToText(reason: Int): String {
        return when (reason) {
            WifiP2pManager.P2P_UNSUPPORTED -> "P2P unsupported on this device"
            WifiP2pManager.BUSY -> "System busy"
            WifiP2pManager.ERROR -> "Internal error"
            else -> "Unknown error ($reason)"
        }
    }
}