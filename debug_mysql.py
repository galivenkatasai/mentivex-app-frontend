import mysql.connector
import socket

def test_db_connection():
    print(f"Testing connection to 'localhost'...")
    try:
        # Check how localhost resolves
        ips = socket.gethostbyname_ex('localhost')
        print(f"localhost resolves to: {ips}")
        
        # Try connect with 127.0.0.1 explicitly
        print("Attempting to connect with 127.0.0.1...")
        try:
            conn = mysql.connector.connect(
                host="127.0.0.1",
                user="root",
                password=""
            )
            print("Successfully connected with 127.0.0.1")
            cursor = conn.cursor()
            cursor.execute("SELECT USER(), CURRENT_USER();")
            print(f"Logged in as: {cursor.fetchone()}")
            
            cursor.execute("SELECT User, Host FROM mysql.user WHERE User='root';")
            print("Root user definitions:")
            for row in cursor.fetchall():
                print(row)
            
            cursor.close()
            conn.close()
        except Exception as e:
            print(f"Failed to connect with 127.0.0.1: {e}")

        # Try connect with localhost
        print("\nAttempting to connect with 'localhost'...")
        try:
            conn = mysql.connector.connect(
                host="localhost",
                user="root",
                password=""
            )
            print("Successfully connected with 'localhost'")
            conn.close()
        except Exception as e:
            print(f"Failed to connect with 'localhost': {e}")
            
    except Exception as e:
        print(f"An unexpected error occurred: {e}")

if __name__ == "__main__":
    test_db_connection()
