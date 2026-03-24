from config import get_db_connection
import mysql.connector
import json

def test():
    conn = get_db_connection()
    c = conn.cursor(dictionary=True)
    
    # 1. Clear existing roadmap for test user
    email = "venkattest123456@gmail.com"
    c.execute("DELETE FROM user_roadmaps WHERE email = %s", (email,))
    conn.commit()
    print(f"Cleared roadmap for {email}")
    
    # 2. Check if user has answers
    c.execute("SELECT role FROM users WHERE email = %s", (email,))
    user = c.fetchone()
    if not user:
        print(f"User {email} not found")
        return
    
    role = user['role']
    print(f"User role: {role}")
    
    c.close()
    conn.close()

if __name__ == "__main__":
    test()
