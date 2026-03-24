
from flask import Blueprint, request, jsonify
from config import get_db_connection
import mysql.connector

auth_bp = Blueprint('auth', __name__)

def create_users_table():
    conn = get_db_connection()
    c = conn.cursor()
    c.execute('''
        CREATE TABLE IF NOT EXISTS users (
            id INT AUTO_INCREMENT PRIMARY KEY,
            name VARCHAR(255) NOT NULL,
            email VARCHAR(255) NOT NULL UNIQUE,
            password VARCHAR(255) NOT NULL,
            role VARCHAR(50) DEFAULT 'student',
            profile_photo LONGTEXT,
            created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
        )
    ''')
    conn.commit()
    c.close()
    conn.close()

# Ensure table exists on import
try:
    create_users_table()
except Exception as e:
    print(f"Error creating users table: {e}")

@auth_bp.route('/signup', methods=['POST'])
def signup():
    data = request.json
    name = data.get('name')
    email = data.get('email')
    password = data.get('password')

    if not name or not email or not password:
        return jsonify({'error': 'Missing required fields'}), 400

    conn = get_db_connection()
    c = conn.cursor()
    try:
        c.execute('INSERT INTO users (name, email, password) VALUES (%s, %s, %s)', (name, email, password))
        conn.commit()
        return jsonify({'message': 'User registered successfully'}), 201
    except mysql.connector.Error as err:
        if err.errno == 1062: # Duplicate entry
            return jsonify({'error': 'Email already exists'}), 409
        return jsonify({'error': str(err)}), 500
    finally:
        c.close()
        conn.close()

@auth_bp.route('/signin', methods=['POST'])
def signin():
    data = request.json
    email = data.get('email')
    password = data.get('password')

    if not email or not password:
        return jsonify({'error': 'Missing credentials'}), 400

    conn = get_db_connection()
    c = conn.cursor(dictionary=True) # Return dict to access by key
    try:
        c.execute('SELECT id, name, email, password, role, profile_photo FROM users WHERE email = %s AND password = %s', (email, password))
        user = c.fetchone()
        
        if user:
            return jsonify({
                'message': 'Login successful',
                'user': {
                    'id': user['id'],
                    'name': user['name'],
                    'email': user['email'],
                    'role': user.get('role', 'student'),
                    'profile_photo': user.get('profile_photo', '')
                }
            }), 200
        else:
            return jsonify({'error': 'Invalid email or password'}), 401
    except Exception as e:
        return jsonify({'error': str(e)}), 500
    finally:
        c.close()
        conn.close()

@auth_bp.route('/forgot-password', methods=['POST'])
def forgot_password():
    data = request.json
    email = data.get('email')
    # For now, just a stub response
    return jsonify({'message': 'Password reset link sent (simulated)'}), 200

@auth_bp.route('/update-role', methods=['POST'])
def update_role():
    data = request.json
    email = data.get('email')
    role = data.get('role')
    
    conn = get_db_connection()
    c = conn.cursor()
    try:
        c.execute('UPDATE users SET role = %s WHERE email = %s', (role, email))
        conn.commit()
        return jsonify({'message': 'Role updated successfully'}), 200
    except Exception as e:
        return jsonify({'error': str(e)}), 500
    finally:
        c.close()
        conn.close()
