/**
 * incoming_call.js
 * Included in all main views to poll for and display incoming video calls
 */
(function() {
    const userEmail = localStorage.getItem('mentivex_email');
    if (!userEmail) return;

    const API_BASE_URL = window.location.hostname ? `http://${window.location.hostname}:5000` : 'http://localhost:5000';
    let isCheckingCall = false;
    let currentIncomingRoom = null;

    // Inject styles for the call modal
    const style = document.createElement('style');
    style.innerHTML = `
        #incomingCallModal {
            position: fixed;
            top: 24px;
            right: 24px;
            width: 320px;
            background: #ffffff;
            border-radius: 20px;
            box-shadow: 0 20px 25px -5px rgba(0, 0, 0, 0.1), 0 10px 10px -5px rgba(0, 0, 0, 0.04);
            z-index: 999999;
            transform: translateY(-20px) scale(0.95);
            opacity: 0;
            pointer-events: none;
            transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
            overflow: hidden;
            border: 1px solid #e2e8f0;
        }
        #incomingCallModal.show {
            transform: translateY(0) scale(1);
            opacity: 1;
            pointer-events: auto;
            animation: ringShake 2s infinite ease-in-out;
        }
        @keyframes ringShake {
            0% { transform: scale(1); }
            5% { transform: scale(1.02); }
            10% { transform: scale(0.98); }
            15% { transform: scale(1.01); }
            20% { transform: scale(1); }
            100% { transform: scale(1); }
        }
        .call-header {
            background: linear-gradient(135deg, #1e3a8a 0%, #312e81 100%);
            padding: 24px 20px 16px;
            text-align: center;
            color: white;
        }
        .call-avatar-container {
            width: 72px;
            height: 72px;
            margin: 0 auto 12px;
            border-radius: 50%;
            border: 3px solid rgba(255,255,255,0.2);
            padding: 3px;
        }
        #callAvatar {
            width: 100%;
            height: 100%;
            border-radius: 50%;
            object-fit: cover;
            background-color: white;
        }
        #callCallerName {
            margin: 0;
            font-size: 18px;
            font-weight: 700;
            font-family: 'Inter', sans-serif;
        }
        .call-status {
            margin: 4px 0 0;
            font-size: 13px;
            color: #bae6fd;
            display: flex;
            align-items: center;
            justify-content: center;
            gap: 6px;
            font-family: 'Inter', sans-serif;
        }
        .call-status span {
            display: inline-block;
            width: 6px;
            height: 6px;
            background-color: #38bdf8;
            border-radius: 50%;
            animation: pulseDot 1s infinite alternate;
        }
        @keyframes pulseDot {
            from { opacity: 0.4; transform: scale(0.8); }
            to { opacity: 1; transform: scale(1.2); }
        }
        .call-actions {
            display: flex;
            padding: 16px 20px 20px;
            gap: 12px;
        }
        .call-btn {
            flex: 1;
            padding: 10px 0;
            border: none;
            border-radius: 12px;
            font-weight: 600;
            font-size: 14px;
            cursor: pointer;
            display: flex;
            align-items: center;
            justify-content: center;
            gap: 6px;
            transition: all 0.2s;
            font-family: 'Inter', sans-serif;
        }
        .call-btn-decline {
            background-color: #fee2e2;
            color: #ef4444;
        }
        .call-btn-decline:hover {
            background-color: #fca5a5;
            color: #b91c1c;
        }
        .call-btn-accept {
            background-color: #22c55e;
            color: white;
            box-shadow: 0 4px 14px rgba(34, 197, 94, 0.4);
        }
        .call-btn-accept:hover {
            background-color: #16a34a;
            box-shadow: 0 6px 20px rgba(34, 197, 94, 0.5);
            transform: translateY(-1px);
        }
    `;
    document.head.appendChild(style);

    // Inject modal HTML
    const modalHTML = `
        <div id="incomingCallModal">
            <div class="call-header">
                <div class="call-avatar-container">
                    <img id="callAvatar" src="assets/default_avatar.svg" alt="Caller">
                </div>
                <h3 id="callCallerName">Someone</h3>
                <p class="call-status"><span></span> Incoming video call...</p>
            </div>
            <div class="call-actions">
                <button class="call-btn call-btn-decline" onclick="declineCall()">
                    <span class="material-symbols-outlined" style="font-size: 18px;">call_end</span> Decline
                </button>
                <button class="call-btn call-btn-accept" onclick="acceptCall()">
                    <span class="material-symbols-outlined" style="font-size: 18px;">call</span> Accept
                </button>
            </div>
            <!-- Audio for ringing -->
            <audio id="ringtoneAudio" loop>
                <!-- Fallback short blip if no actual ringtone file is present, or load a data URI -->
            </audio>
        </div>
    `;
    const div = document.createElement('div');
    div.innerHTML = modalHTML;
    document.body.appendChild(div.firstElementChild);

    const callModal = document.getElementById('incomingCallModal');
    const callerNameEl = document.getElementById('callCallerName');
    const callAvatarEl = document.getElementById('callAvatar');

    // Global exposed functions
    window.acceptCall = function() {
        if (!currentIncomingRoom) return;
        const room = currentIncomingRoom;
        
        hideCallModal();
        // Notify backend we accepted/joined if needed. Wait, in Android there's no accept endpoint, 
        // they just jump into the room and Jitsi handles connection.
        // Update: They DO call `update-call-status` with "ended" on hangup.
        
        // Open video_call.html
        window.location.href = `video_call.html?roomName=${encodeURIComponent(room)}`;
    };

    window.declineCall = async function() {
        if (!currentIncomingRoom) return;
        const room = currentIncomingRoom;
        
        hideCallModal();
        
        try {
            await fetch(`${API_BASE_URL}/update-call-status`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ room_name: room, status: "ended" })
            });
        } catch(e) {
            console.error("Failed to decline", e);
        }
        currentIncomingRoom = null;
    };

    function showCallModal(name, photoBase64, roomName) {
        if (callModal.classList.contains('show')) return; // already showing
        
        callerNameEl.innerText = name || "Mentor";
        if (photoBase64) {
            callAvatarEl.src = `data:image/jpeg;base64,${photoBase64}`;
        } else {
            callAvatarEl.src = "assets/default_avatar.svg";
        }
        
        currentIncomingRoom = roomName;
        callModal.classList.add('show');
    }

    function hideCallModal() {
        callModal.classList.remove('show');
    }

    // Polling Loop
    setInterval(async () => {
        if (isCheckingCall) return;
        isCheckingCall = true;

        try {
            const res = await fetch(`${API_BASE_URL}/check-incoming-call?email=${encodeURIComponent(userEmail)}`);
            const data = await res.json();
            
            if (data.incoming && data.room_name) {
                showCallModal(data.caller_name || data.caller_email, data.caller_photo, data.room_name);
            } else {
                if (callModal.classList.contains('show')) {
                    hideCallModal();
                    currentIncomingRoom = null;
                }
            }
        } catch (err) {
            // silent fail
        } finally {
            isCheckingCall = false;
        }
    }, 3000);

})();
