from flask import Flask, request, jsonify, send_from_directory
import os
from flask_cors import CORS
from werkzeug.security import generate_password_hash, check_password_hash
from config import get_db_connection
from questionnaire_backend import questionnaire_bp, get_latest_answers, get_roadmap_metadata
from chat_backend import chat_bp

app = Flask(__name__)
CORS(app)
app.register_blueprint(questionnaire_bp)
app.register_blueprint(chat_bp)

@app.route('/routes')
def list_routes():
    import urllib.parse
    output = []
    for rule in app.url_map.iter_rules():
        methods = ','.join(rule.methods)
        url = urllib.parse.unquote(str(rule))
        output.append(f"{url} ({methods})")
    return jsonify(output)

# -----------------------

# SIGN UP ROUTE
# -----------------------
@app.route('/signup', methods=['POST'])
def signup():
    data = request.get_json()

    if not data:
        return jsonify({"error": "Invalid JSON"}), 400

    name = data.get("name")
    email = data.get("email")
    password = data.get("password")

    if not name or not email or not password:
        return jsonify({"error": "All fields are required"}), 400

    hashed_password = generate_password_hash(password)

    try:
        conn = get_db_connection()
        cursor = conn.cursor()

        # Ensure table exists
        cursor.execute('''
            CREATE TABLE IF NOT EXISTS users (
                id INT AUTO_INCREMENT PRIMARY KEY,
                name VARCHAR(255) NOT NULL,
                email VARCHAR(255) NOT NULL UNIQUE,
                password VARCHAR(255) NOT NULL,
                role VARCHAR(50) DEFAULT 'student',
                profile_photo LONGTEXT,
                notifications_enabled TINYINT(1) DEFAULT 1,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
            )
        ''')
        
        # Ensure column exists if table was already created earlier
        try:
            cursor.execute("ALTER TABLE users ADD COLUMN notifications_enabled TINYINT(1) DEFAULT 1")
            conn.commit()
        except:
            pass # Column already exists

        query = "INSERT INTO users (name, email, password) VALUES (%s, %s, %s)"
        cursor.execute(query, (name, email, hashed_password))
        conn.commit()

        cursor.close()
        conn.close()

        return jsonify({
            "message": "User registered successfully",
            "status": "success"
        }), 201

    except Exception as e:
        return jsonify({
            "error": "Email already exists or database error",
            "details": str(e)
        }), 400


# -----------------------
# SIGN IN ROUTE
# -----------------------
@app.route('/signin', methods=['POST'])
def signin():
    data = request.get_json()

    if not data:
        return jsonify({"error": "Invalid JSON"}), 400

    email = data.get("email")
    password = data.get("password")

    if not email or not password:
        return jsonify({"error": "Email and password are required"}), 400

    try:
        conn = get_db_connection()
        cursor = conn.cursor(dictionary=True)

        query = "SELECT id, name, email, password, role, profile_photo, notifications_enabled FROM users WHERE email = %s"
        cursor.execute(query, (email,))
        user = cursor.fetchone()

        cursor.close()
        conn.close()

        if user and check_password_hash(user["password"], password):
            role = user.get("role", "student")
            user_answers = get_latest_answers(email, role)
            roadmap_meta = get_roadmap_metadata(email)
            
            return jsonify({

                "message": "Login successful",
                "status": "success",
                "user": {
                    "id": user["id"],
                    "name": user["name"],
                    "email": user["email"],
                    "role": role,
                    "profile_photo": user.get("profile_photo", ""),
                    "notifications_enabled": bool(user.get("notifications_enabled", 1)),
                    "answers": user_answers,
                    "roadmap_goal": roadmap_meta.get('goal_text') if roadmap_meta else None,
                    "roadmap_interest": roadmap_meta.get('interest_text') if roadmap_meta else None,
                    "mentor_job_role": user_answers[0] if role == "mentor" and user_answers and len(user_answers) > 0 else None,
                    "mentor_experience": user_answers[2] if role == "mentor" and user_answers and len(user_answers) > 2 else None,
                    "mentor_target_mentees": user_answers[3] if role == "mentor" and user_answers and len(user_answers) > 3 else None
                }
            }), 200
        else:
            return jsonify({
                "error": "Invalid email or password"
            }), 401

    except Exception as e:
        return jsonify({
            "error": "Database error",
            "details": str(e)
        }), 500
    # -----------------------
# FORGOT PASSWORD ROUTE
# -----------------------
@app.route('/forgot-password', methods=['POST'])
def forgot_password():
    data = request.get_json()
    email = data.get("email")

    if not email:
        return jsonify({"error": "Email is required"}), 400

    try:
        conn = get_db_connection()
        cursor = conn.cursor(dictionary=True)
        
        # Check if email exists
        cursor.execute("SELECT * FROM users WHERE email = %s", (email,))
        user = cursor.fetchone()
        
        cursor.close()
        conn.close()

        if user:
            # In a real app, you would send an email here.
            # For now, we'll just say success.
            print(f"Password reset requested for: {email}") # Log it to terminal
            return jsonify({
                "message": "Reset link sent to your email",
                "status": "success"
            }), 200
        else:
            return jsonify({"error": "Email not found"}), 404

    except Exception as e:
        return jsonify({"error": str(e)}), 500
    # -----------------------
# UPDATE ROLE ROUTE (FIXED)
# -----------------------
@app.route('/update-role', methods=['POST'])
def update_role():
    data = request.get_json()
    email = data.get("email")
    role = data.get("role")

    if not email or not role:
        return jsonify({"error": "Email and Role are required"}), 400

    try:
        conn = get_db_connection()
        cursor = conn.cursor()
        
        # 1. Check if user exists FIRST
        cursor.execute("SELECT id FROM users WHERE email = %s", (email,))
        user = cursor.fetchone()
        
        if not user:
            cursor.close()
            conn.close()
            return jsonify({"error": "User not found"}), 404

        # 2. Update the role
        query = "UPDATE users SET role = %s WHERE email = %s"
        cursor.execute(query, (role, email))
        conn.commit()
        
        cursor.close()
        conn.close()

        # Always return success if user existed
        return jsonify({
            "message": "Role updated successfully",
            "status": "success"
        }), 200

    except Exception as e:
        return jsonify({"error": str(e)}), 500


# -----------------------
# UPDATE PROFILE ROUTE
# -----------------------
@app.route('/update-profile', methods=['POST'])
def update_profile():
    data = request.get_json()
    email = data.get("email")
    new_name = data.get("new_name")
    new_email = data.get("new_email")
    profile_photo = data.get("profile_photo")

    if not email or not new_name or not new_email:
        return jsonify({"error": "Email, New Name, and New Email are required"}), 400

    try:
        conn = get_db_connection()
        cursor = conn.cursor()

        # Update Query (with or without photo)
        if profile_photo:
            query = "UPDATE users SET name = %s, email = %s, profile_photo = %s WHERE email = %s"
            cursor.execute(query, (new_name, new_email, profile_photo, email))
        else:
            query = "UPDATE users SET name = %s, email = %s WHERE email = %s"
            cursor.execute(query, (new_name, new_email, email))

        conn.commit()
        cursor.close()
        conn.close()

        return jsonify({"status": "success", "message": "Profile updated successfully"}), 200

    except Exception as e:
        return jsonify({"error": "Failed to update profile", "details": str(e)}), 500

# -----------------------
# REMINDERS ROUTES
# -----------------------
@app.route('/add-reminder', methods=['POST'])
def add_reminder():
    data = request.get_json()
    email = data.get("email")
    time = data.get("time") # Format "HH:MM AM/PM"
    title = data.get("title", "Session Reminder")

    if not email or not time:
        return jsonify({"error": "Email and time are required"}), 400

    try:
        conn = get_db_connection()
        cursor = conn.cursor()
        
        # Ensure reminders table exists
        cursor.execute('''
            CREATE TABLE IF NOT EXISTS reminders (
                id INT AUTO_INCREMENT PRIMARY KEY,
                email VARCHAR(255) NOT NULL,
                time VARCHAR(50) NOT NULL,
                title VARCHAR(255),
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                FOREIGN KEY (email) REFERENCES users (email) ON DELETE CASCADE
            )
        ''')

        query = "INSERT INTO reminders (email, time, title) VALUES (%s, %s, %s)"
        cursor.execute(query, (email, time, title))
        conn.commit()
        
        cursor.close()
        conn.close()
        
        return jsonify({"status": "success", "message": "Reminder added"}), 201
    except Exception as e:
        return jsonify({"error": str(e)}), 500

@app.route('/get-reminders', methods=['GET'])
def get_reminders():
    email = request.args.get('email')
    if not email:
        return jsonify({"error": "Email is required"}), 400

    try:
        conn = get_db_connection()
        cursor = conn.cursor(dictionary=True)
        cursor.execute("SELECT id, time, title FROM reminders WHERE email = %s ORDER BY created_at DESC", (email,))
        reminders = cursor.fetchall()
        cursor.close()
        conn.close()
        return jsonify({"status": "success", "reminders": reminders}), 200
    except Exception as e:
        return jsonify({"error": str(e)}), 500

@app.route('/delete-reminder', methods=['POST'])
def delete_reminder():
    data = request.get_json()
    reminder_id = data.get("id")
    
    if not reminder_id:
        return jsonify({"error": "ID is required"}), 400

    try:
        conn = get_db_connection()
        cursor = conn.cursor()
        cursor.execute("DELETE FROM reminders WHERE id = %s", (reminder_id,))
        conn.commit()
        cursor.close()
        conn.close()
        return jsonify({"status": "success", "message": "Reminder deleted"}), 200
    except Exception as e:
        return jsonify({"error": str(e)}), 500

# -----------------------
# UPDATE PASSWORD ROUTE
# -----------------------
@app.route('/update-password', methods=['POST'])
def update_password():
    data = request.get_json()
    email = data.get("email")
    new_password = data.get("new_password")

    if not email or not new_password:
        return jsonify({"error": "Email and New Password are required"}), 400

    hashed_password = generate_password_hash(new_password)

    try:
        conn = get_db_connection()
        cursor = conn.cursor()

        query = "UPDATE users SET password = %s WHERE email = %s"
        cursor.execute(query, (hashed_password, email))

        conn.commit()
        cursor.close()
        conn.close()

        return jsonify({"status": "success", "message": "Password updated successfully"}), 200

    except Exception as e:
        return jsonify({"error": "Failed to update password", "details": str(e)}), 500

# -----------------------
# UPDATE NOTIFICATIONS ROUTE
# -----------------------
@app.route('/update-notifications', methods=['POST'])
def update_notifications():
    data = request.get_json()
    email = data.get("email")
    enabled = data.get("enabled")

    if email is None or enabled is None:
        return jsonify({"error": "Email and enabled status are required"}), 400

    try:
        conn = get_db_connection()
        cursor = conn.cursor()

        query = "UPDATE users SET notifications_enabled = %s WHERE email = %s"
        cursor.execute(query, (1 if enabled else 0, email))

        conn.commit()
        cursor.close()
        conn.close()

        return jsonify({"status": "success", "message": "Notification preference updated"}), 200

    except Exception as e:
        return jsonify({"error": "Failed to update notification settings", "details": str(e)}), 500

@app.route('/update-call-status', methods=['POST'])
def update_call_status():
    data = request.get_json()
    room_name = data.get("room_name")
    status = data.get("status")
    
    if not room_name or not status:
        return jsonify({"error": "Missing data"}), 400
        
    try:
        conn = get_db_connection()
        cursor = conn.cursor()
        # For now, we log the status update. You can add a sessions table if needed.
        print(f"Call {room_name} status updated to {status}")
        return jsonify({"message": "Status updated"}), 200
    except Exception as e:
        return jsonify({"error": str(e)}), 500

@app.route('/submit-feedback', methods=['POST'])
def submit_feedback():
    data = request.get_json()
    rater = data.get("rater")
    ratee = data.get("ratee")
    rating = data.get("rating")
    feedback = data.get("feedback")
    
    if not rater or rating is None:
        return jsonify({"error": "Missing rater or rating"}), 400
        
    try:
        conn = get_db_connection()
        cursor = conn.cursor()
        cursor.execute('''
            CREATE TABLE IF NOT EXISTS feedbacks (
                id INT AUTO_INCREMENT PRIMARY KEY,
                rater_email VARCHAR(255),
                ratee_email VARCHAR(255),
                rating INT,
                feedback TEXT,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
            )
        ''')
        cursor.execute(
            "INSERT INTO feedbacks (rater_email, ratee_email, rating, feedback) VALUES (%s, %s, %s, %s)",
            (rater, ratee, rating, feedback)
        )
        conn.commit()
        return jsonify({"message": "Feedback submitted"}), 201
    except Exception as e:
        return jsonify({"error": str(e)}), 500

@app.route('/')
def index():
    return send_from_directory('web', 'signin.html')

@app.route('/<path:path>')
def serve_web(path):
    return send_from_directory('web', path)

if __name__ == '__main__':
    app.run(host='0.0.0.0', port=5000, debug=True)
