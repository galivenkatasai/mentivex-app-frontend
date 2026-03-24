
from questionnaire_backend import create_questionnaire_tables
from config import get_db_connection, GEMINI_API_KEY
from config import get_db_connection, GEMINI_API_KEY
import mysql.connector
import mysql.connector

def verify_db():
    print("Verifying Database Tables...")
    try:
        create_questionnaire_tables()
        conn = get_db_connection()
        c = conn.cursor()
        c.execute("SHOW TABLES LIKE 'user_roadmaps'")
        result = c.fetchone()
        if result:
            print("SUCCESS: Table 'user_roadmaps' exists.")
        else:
            print("FAILURE: Table 'user_roadmaps' was not found.")
        conn.close()
    except Exception as e:
        print(f"FAILURE: Database verification failed: {e}")

def verify_api_key():
    print("\nVerifying Gemini API Key...")
    if GEMINI_API_KEY == "YOUR_GEMINI_API_KEY" or not GEMINI_API_KEY:
        print("WARNING: GEMINI_API_KEY is not set in config.py.")
        print("Please replace 'YOUR_GEMINI_API_KEY' with your actual key.")
    else:
        print("SUCCESS: GEMINI_API_KEY is configured (not validating correctness yet).")

if __name__ == "__main__":
    verify_db()
    verify_api_key()
