import mysql.connector
import os

def fix_reminders_table():
    data_dir = r"C:\xampp\mysql\data\mentivex"
    
    conn = mysql.connector.connect(host="localhost", user="root", password="", autocommit=True)
    cursor = conn.cursor()
    cursor.execute("USE mentivex")
    cursor.execute("SET FOREIGN_KEY_CHECKS=0")
    
    print("Step 1: Forcing DROP of reminders table...")
    try:
        cursor.execute("DROP TABLE IF EXISTS reminders")
        print("  DROP OK")
    except Exception as e:
        print(f"  DROP warn: {e}")
        
    print("Step 2: Cleaning up orphaned physical files...")
    for ext in ['.frm', '.ibd']:
        p = os.path.join(data_dir, f"reminders{ext}")
        if os.path.exists(p):
            try:
                os.remove(p)
                print(f"  Removed: {p}")
            except Exception as e:
                print(f"  Could not remove {p}: {e}")
                
    print("Step 3: Recreating reminders table fresh...")
    try:
        cursor.execute('''
            CREATE TABLE reminders (
                id INT AUTO_INCREMENT PRIMARY KEY,
                mentor_email VARCHAR(255) NOT NULL,
                reminder_time VARCHAR(20),
                reminder_date VARCHAR(20),
                message TEXT,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                FOREIGN KEY (mentor_email) REFERENCES users (email) ON DELETE CASCADE
            ) ENGINE=InnoDB ROW_FORMAT=DYNAMIC DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci
        ''')
        print("  CREATE OK")
        
        cursor.execute("SELECT COUNT(*) FROM reminders")
        print(f"  Table ready with {cursor.fetchone()[0]} rows")
    except Exception as e:
        print(f"  CREATE FAILED: {e}")
        
    cursor.close()
    conn.close()

if __name__ == "__main__":
    fix_reminders_table()
