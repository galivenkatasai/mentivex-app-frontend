from flask import Blueprint, request, jsonify
from config import get_db_connection
import json
import base64
import os
import uuid
from datetime import datetime

chat_bp = Blueprint('chat', __name__)

def create_chat_tables():
    conn = get_db_connection()
    c = conn.cursor()
    
    # Conversations table
    c.execute('''
        CREATE TABLE IF NOT EXISTS conversations (
            id INT AUTO_INCREMENT PRIMARY KEY,
            student_email VARCHAR(255) NOT NULL,
            mentor_email VARCHAR(255) NOT NULL,
            status VARCHAR(50) DEFAULT 'Pending',
            created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
            updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
            UNIQUE KEY unique_pairing (student_email, mentor_email)
        )
    ''')

    # Messages table
    c.execute('''
        CREATE TABLE IF NOT EXISTS messages (
            id INT AUTO_INCREMENT PRIMARY KEY,
            conversation_id INT NOT NULL,
            sender_email VARCHAR(255) NOT NULL,
            message_text TEXT,
            attachment_url TEXT,
            is_read TINYINT(1) DEFAULT 0,
            created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
            FOREIGN KEY (conversation_id) REFERENCES conversations(id) ON DELETE CASCADE
        )
    ''')
    
    # Active calls table for Jitsi sync
    c.execute('''
        CREATE TABLE IF NOT EXISTS active_calls (
            room_id VARCHAR(255) PRIMARY KEY,
            caller_email VARCHAR(255) NOT NULL,
            receiver_email VARCHAR(255) NOT NULL,
            status VARCHAR(50) DEFAULT 'ringing', -- ringing, active, ended, declined
            created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
        )
    ''')

    conn.commit()
    c.close()
    conn.close()

try:
    create_chat_tables()
except Exception as e:
    print(f"Error creating chat tables: {e}")

# -----------------------------------
# File Upload Endpoint
# -----------------------------------
UPLOAD_FOLDER = 'uploads'
if not os.path.exists(UPLOAD_FOLDER):
    os.makedirs(UPLOAD_FOLDER)

@chat_bp.route('/upload-file', methods=['POST'])
def upload_file():
    data = request.get_json()
    if not data or 'file_data' not in data or 'filename' not in data:
        return jsonify({"error": "Missing file_data or filename"}), 400

    try:
        file_data = data['file_data']
        filename = data['filename']
        
        # Strip header if it's a data URL (e.g., data:image/png;base64,...)
        if ',' in file_data:
            file_data = file_data.split(',')[1]

        file_bytes = base64.b64decode(file_data)
        
        # Generate safe filename
        safe_filename = f"{uuid.uuid4()}_{filename}"
        filepath = os.path.join(UPLOAD_FOLDER, safe_filename)
        
        with open(filepath, 'wb') as f:
            f.write(file_bytes)
            
        file_url = f"/uploads/{safe_filename}"
        
        return jsonify({
            "status": "success",
            "file_url": file_url
        }), 200

    except Exception as e:
        return jsonify({"error": "Failed to upload file", "details": str(e)}), 500


# -----------------------------------
# Video Call Endpoints (Jitsi Sync)
# -----------------------------------
@chat_bp.route('/start-call', methods=['POST'])
def start_call():
    data = request.get_json()
    caller = data.get('caller_email')
    receiver = data.get('receiver_email')
    
    if not caller or not receiver:
        return jsonify({"error": "Missing caller or receiver email"}), 400
        
    room_id = f"mentivex_{uuid.uuid4().hex[:8]}"
    
    try:
        conn = get_db_connection()
        c = conn.cursor()
        
        # Clear any old ringing calls for this receiver to prevent stuck calls
        c.execute("UPDATE active_calls SET status = 'ended' WHERE receiver_email = %s AND status = 'ringing'", (receiver,))
        
        c.execute('''
            INSERT INTO active_calls (room_id, caller_email, receiver_email, status) 
            VALUES (%s, %s, %s, 'ringing')
        ''', (room_id, caller, receiver))
        
        conn.commit()
        c.close()
        conn.close()
        
        return jsonify({
            "status": "success",
            "room_id": room_id
        }), 200
        
    except Exception as e:
        return jsonify({"error": str(e)}), 500

@chat_bp.route('/check-incoming-call', methods=['GET'])
def check_incoming_call():
    email = request.args.get('email')
    if not email:
        return jsonify({"error": "Email required"}), 400
        
    try:
        conn = get_db_connection()
        c = conn.cursor(dictionary=True)
        
        c.execute('''
            SELECT room_id, caller_email 
            FROM active_calls 
            WHERE receiver_email = %s AND status = 'ringing'
            ORDER BY created_at DESC LIMIT 1
        ''', (email,))
        
        call = c.fetchone()
        
        if call:
            # Need caller name for UI
            c.execute("SELECT name, profile_photo FROM users WHERE email = %s", (call['caller_email'],))
            caller_info = c.fetchone()
            
            c.close()
            conn.close()
            
            return jsonify({
                "incoming": True,
                "room_id": call['room_id'],
                "caller_email": call['caller_email'],
                "caller_name": caller_info['name'] if caller_info else "Someone",
                "caller_photo": caller_info['profile_photo'] if caller_info else ""
            }), 200
            
        c.close()
        conn.close()
        return jsonify({"incoming": False}), 200
        
    except Exception as e:
        return jsonify({"error": str(e)}), 500

@chat_bp.route('/update-call-status', methods=['POST'])
def update_call_status():
    data = request.get_json()
    room_id = data.get('room_id')
    status = data.get('status') # 'active', 'declined', 'ended'
    
    if not room_id or not status:
        return jsonify({"error": "room_id and status required"}), 400
        
    try:
        conn = get_db_connection()
        c = conn.cursor()
        
        c.execute("UPDATE active_calls SET status = %s WHERE room_id = %s", (status, room_id))
        conn.commit()
        
        c.close()
        conn.close()
        
        return jsonify({"status": "success"}), 200
    except Exception as e:
        return jsonify({"error": str(e)}), 500
