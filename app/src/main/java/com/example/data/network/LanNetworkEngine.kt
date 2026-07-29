package com.example.data.network

import android.content.Context
import android.util.Log
import com.example.data.local.dao.SocialDao
import com.example.data.local.entity.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.NetworkInterface
import java.util.*

class LanNetworkEngine(
    private val context: Context,
    private val dao: SocialDao
) {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private val _localIp = MutableStateFlow("127.0.0.1")
    val localIp: StateFlow<String> = _localIp.asStateFlow()

    private val _activePeerCount = MutableStateFlow(1)
    val activePeerCount: StateFlow<Int> = _activePeerCount.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val defaultAvatarColors = listOf(
        0xFF1E88E5.toInt(), // Blue
        0xFF43A047.toInt(), // Green
        0xFFE53935.toInt(), // Red
        0xFFFB8C00.toInt(), // Orange
        0xFF8E24AA.toInt(), // Purple
        0xFF00ACC1.toInt()  // Cyan
    )

    fun initialize() {
        scope.launch {
            _localIp.value = detectLocalIpAddress()
            setupDefaultUserAndData()
            startUdpBroadcastListener()
        }
    }

    private suspend fun setupDefaultUserAndData() {
        // Clean up legacy demo peers from DB if any exist
        dao.deleteDemoPeers()

        var currentUser = dao.getCurrentUser()
        if (currentUser == null) {
            currentUser = UserProfileEntity(
                id = "my_user_id",
                username = "Вы (Пользователь LAN)",
                handle = "@my_node",
                avatarColor = 0xFF1E88E5.toInt(),
                bio = "Участник локальной сети. Данные передаются напрямик в LAN.",
                ipAddress = _localIp.value,
                isCurrentUser = true,
                isOnline = true
            )
            dao.insertOrUpdateUser(currentUser)
        } else {
            // Update local IP if changed
            dao.insertOrUpdateUser(currentUser.copy(ipAddress = _localIp.value, isOnline = true))
        }

        // Initialize default LAN groups if empty
        val existingGroup = dao.getGroupById("group_general")
        if (existingGroup == null) {
            val initialGroups = listOf(
                GroupEntity(
                    id = "group_general",
                    name = "Общий Чат LAN",
                    description = "Общий канал общения участников вашей локальной сети.",
                    category = "Общий",
                    avatarColor = 0xFF1E88E5.toInt(),
                    creatorId = currentUser.id,
                    memberCount = 1,
                    isJoined = true
                ),
                GroupEntity(
                    id = "group_files",
                    name = "Файловый Обменник",
                    description = "Прямой обмен файлами и медиа в локальной сети.",
                    category = "Файлы",
                    avatarColor = 0xFF43A047.toInt(),
                    creatorId = currentUser.id,
                    memberCount = 1,
                    isJoined = true
                )
            )
            dao.insertGroups(initialGroups)
        }
    }

    private fun startUdpBroadcastListener() {
        scope.launch(Dispatchers.IO) {
            try {
                val socket = DatagramSocket(8888)
                socket.broadcast = true
                val buffer = ByteArray(2048)
                while (isActive) {
                    val packet = DatagramPacket(buffer, buffer.size)
                    try {
                        socket.receive(packet)
                        val message = String(packet.data, 0, packet.length).trim()
                        val senderIp = packet.address.hostAddress ?: ""
                        
                        if (message.isNotEmpty() && senderIp != _localIp.value) {
                            handleIncomingPacket(message, senderIp)
                        }
                    } catch (e: Exception) {
                        // socket timeout or closed
                    }
                }
            } catch (e: Exception) {
                Log.e("LanNetworkEngine", "UDP socket error: ${e.message}")
            }
        }
    }

    private suspend fun handleIncomingPacket(message: String, senderIp: String) {
        val parts = message.split("|")
        val command = parts.getOrNull(0) ?: return

        when (command) {
            "DISCOVER_PING" -> {
                // Another device is scanning or broadcasting its presence
                val peerId = parts.getOrNull(1) ?: return
                val peerName = parts.getOrNull(2) ?: "Узел LAN"
                val peerHandle = parts.getOrNull(3) ?: "@lan_peer"
                val avatarColor = parts.getOrNull(4)?.toIntOrNull() ?: defaultAvatarColors.random()

                val discoveredPeer = UserProfileEntity(
                    id = peerId,
                    username = peerName,
                    handle = peerHandle,
                    avatarColor = avatarColor,
                    bio = "Узел обнаружен в локальной сети ($senderIp).",
                    ipAddress = senderIp,
                    isOnline = true
                )
                dao.insertOrUpdateUser(discoveredPeer)

                // Respond with PONG to announce ourselves
                val currentUser = dao.getCurrentUser()
                if (currentUser != null) {
                    val pongMsg = "DISCOVER_PONG|${currentUser.id}|${currentUser.username}|${currentUser.handle}|${currentUser.avatarColor}|${_localIp.value}"
                    sendUdpPacketToIp(senderIp, pongMsg)
                }
            }

            "DISCOVER_PONG" -> {
                val peerId = parts.getOrNull(1) ?: return
                val peerName = parts.getOrNull(2) ?: "Узел LAN"
                val peerHandle = parts.getOrNull(3) ?: "@lan_peer"
                val avatarColor = parts.getOrNull(4)?.toIntOrNull() ?: defaultAvatarColors.random()

                val discoveredPeer = UserProfileEntity(
                    id = peerId,
                    username = peerName,
                    handle = peerHandle,
                    avatarColor = avatarColor,
                    bio = "Подключен к сети LAN ($senderIp).",
                    ipAddress = senderIp,
                    isOnline = true
                )
                dao.insertOrUpdateUser(discoveredPeer)
            }
        }
    }

    private fun sendUdpPacketToIp(ipAddress: String, message: String) {
        scope.launch(Dispatchers.IO) {
            try {
                val socket = DatagramSocket()
                val sendData = message.toByteArray()
                val targetAddr = InetAddress.getByName(ipAddress)
                val packet = DatagramPacket(sendData, sendData.size, targetAddr, 8888)
                socket.send(packet)
                socket.close()
            } catch (e: Exception) {
                Log.e("LanNetworkEngine", "Send UDP error to $ipAddress: ${e.message}")
            }
        }
    }

    fun broadcastPacket(message: String) {
        scope.launch(Dispatchers.IO) {
            try {
                val socket = DatagramSocket()
                socket.broadcast = true
                val sendData = message.toByteArray()
                val broadcastAddress = InetAddress.getByName("255.255.255.255")
                val packet = DatagramPacket(sendData, sendData.size, broadcastAddress, 8888)
                socket.send(packet)
                socket.close()
            } catch (e: Exception) {
                Log.e("LanNetworkEngine", "UDP broadcast send error: ${e.message}")
            }
        }
    }

    suspend fun scanLocalNetwork() {
        _isScanning.value = true
        _localIp.value = detectLocalIpAddress()

        val currentUser = dao.getCurrentUser()
        if (currentUser != null) {
            val pingMsg = "DISCOVER_PING|${currentUser.id}|${currentUser.username}|${currentUser.handle}|${currentUser.avatarColor}|${_localIp.value}"
            broadcastPacket(pingMsg)
        }

        delay(1200) // Scan animation duration
        _isScanning.value = false
    }

    private fun detectLocalIpAddress(): String {
        try {
            val interfaces: List<NetworkInterface> = Collections.list(NetworkInterface.getNetworkInterfaces())
            for (intf in interfaces) {
                val addrs: List<InetAddress> = Collections.list(intf.inetAddresses)
                for (addr in addrs) {
                    if (!addr.isLoopbackAddress) {
                        val sAddr = addr.hostAddress
                        if (sAddr != null && sAddr.indexOf(':') < 0) {
                            return sAddr
                        }
                    }
                }
            }
        } catch (ignored: Exception) {
        }
        return "192.168.1.105"
    }
}
