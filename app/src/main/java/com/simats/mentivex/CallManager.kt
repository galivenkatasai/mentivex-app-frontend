package com.simats.mentivex

object CallManager {
    var isCallActive: Boolean = false
    var currentRoomName: String? = null
    var callerEmail: String? = null
    var receiverEmail: String? = null
    var otherEmail: String? = null
    var isMinimized: Boolean = false
    
    fun startCall(roomName: String, caller: String, receiver: String) {
        isCallActive = true
        currentRoomName = roomName
        callerEmail = caller
        receiverEmail = receiver
        isMinimized = false
    }
    
    fun endCall() {
        isCallActive = false
        currentRoomName = null
        callerEmail = null
        receiverEmail = null
        otherEmail = null
        isMinimized = false
    }
}
