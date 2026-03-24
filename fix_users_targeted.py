import mysql.connector
import shutil, os

def fix_users():
    ibd_dir = r"C:\xampp\mysql\data_failed_march14_20260316_1209\mentivex"
    data_dir = r"C:\xampp\mysql\data"

    conn = mysql.connector.connect(host="localhost", user="root", password="", autocommit=True)
    cursor = conn.cursor()
    cursor.execute("USE mentivex")
    cursor.execute("SET FOREIGN_KEY_CHECKS=0")
    cursor.execute("SET GLOBAL innodb_strict_mode=0")

    print("Trying to fix users table...")
    cursor.execute("DROP TABLE IF EXISTS users")
    # Create WITHOUT UNIQUE on email first  
    cursor.execute("""CREATE TABLE users (
        id INT AUTO_INCREMENT PRIMARY KEY,
        name VARCHAR(255) NOT NULL,
        email VARCHAR(255) NOT NULL,
        password VARCHAR(255) NOT NULL,
        role VARCHAR(50) DEFAULT 'student',
        profile_photo LONGTEXT,
        notifications_enabled TINYINT(1) DEFAULT 1,
        daily_prep_time VARCHAR(20) DEFAULT '06:00 PM',
        daily_prep_enabled BOOLEAN DEFAULT FALSE,
        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
    ) ENGINE=InnoDB ROW_FORMAT=DYNAMIC""")
    
    cursor.execute("ALTER TABLE users DISCARD TABLESPACE")
    ibd_src = os.path.join(ibd_dir, "users.ibd")
    ibd_dst = os.path.join(data_dir, "mentivex", "users.ibd")
    shutil.copy2(ibd_src, ibd_dst)
    
    cursor.execute("ALTER TABLE users IMPORT TABLESPACE")
    cursor.execute("SELECT COUNT(*) FROM users")
    cnt = cursor.fetchone()[0]
    print(f"  users: {cnt} rows")

    if cnt > 0:
        # Re-add unique key
        try:
            cursor.execute("ALTER TABLE users ADD UNIQUE KEY email_unique (email(191))")
            print("  Unique email index added.")
        except Exception as e:
            print(f"  Unique index warn: {e}")

    # Quick full check
    tables = ["users", "reminders", "user_roadmaps", "chat_messages", "responses_12th", 
              "responses_ug", "user_reviews", "mentor_requests", "password_resets", 
              "video_calls", "session_ratings", "responses_mentor", "responses_startup"]
    print("\n=== FINAL STATUS ===")
    for t in tables:
        try:
            cursor.execute(f"SELECT COUNT(*) FROM {t}")
            r = cursor.fetchone()[0]
        except Exception as e:
            r = f"FAIL: {e}"
        print(f"  {t}: {r}")

    cursor.close()
    conn.close()

if __name__ == "__main__":
    fix_users()
