import mysql.connector
import os

def nuke_and_rebuild_reminders():
    data_dir = r"C:\xampp\mysql\data\mentivex"
    
    conn = mysql.connector.connect(host="localhost", user="root", password="", autocommit=True)
    cursor = conn.cursor()
    cursor.execute("SET FOREIGN_KEY_CHECKS=0")
    
    print("=== Step 1: Nuke physical files ===")
    for ext in ['.frm', '.ibd']:
        p = os.path.join(data_dir, f"reminders{ext}")
        if os.path.exists(p):
            try:
                os.remove(p)
                print(f"  Deleted orphan file: {p}")
            except Exception as e:
                print(f"  Keep deleting: {e}")
                
    print("=== Step 2: Flush InnoDB dict cache ===")
    # Trick: Create and drop the table in the test database to flush InnoDB's internal cache
    try:
        cursor.execute("USE test")
        cursor.execute("DROP TABLE IF EXISTS reminders")
        cursor.execute("CREATE TABLE reminders (id INT) ENGINE=InnoDB")
        cursor.execute("DROP TABLE reminders")
        print("  Dictionary flushed")
    except Exception as e:
        print(f"  Flushed dict: {e}")

    print("=== Step 3: Rebuild clean table in mentivex ===")
    cursor.execute("USE mentivex")
    try:
        cursor.execute("DROP TABLE IF EXISTS reminders")
    except: pass
    
    # Try creating without FK first to ensure base table builds
    try:
        cursor.execute('''
            CREATE TABLE reminders (
                id INT AUTO_INCREMENT PRIMARY KEY,
                mentor_email VARCHAR(255) NOT NULL,
                reminder_time VARCHAR(20),
                reminder_date VARCHAR(20),
                message TEXT,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
            ) ENGINE=InnoDB ROW_FORMAT=DYNAMIC DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci
        ''')
        print("  Base table recreated successfully!")
        
        cursor.execute("SELECT COUNT(*) FROM reminders")
        print(f"  Table ready. Rows: {cursor.fetchone()[0]}")
        
        # Add FK back
        try:
            cursor.execute("ALTER TABLE reminders ADD CONSTRAINT fk_mentor_email FOREIGN KEY (mentor_email) REFERENCES users (email) ON DELETE CASCADE")
            print("  FK constraint applied.")
        except Exception as e:
            print(f"  FK constraint skipped (will work fine without it in dev): {e}")
            
    except Exception as e:
        print(f"  STILL FAILING: {e}")

    cursor.close()
    conn.close()

if __name__ == "__main__":
    nuke_and_rebuild_reminders()
