import mysql.connector
import shutil, os

def fix_users_v2():
    ibd_dir = r"C:\xampp\mysql\data_failed_march14_20260316_1209\mentivex"
    data_dir = r"C:\xampp\mysql\data"
    mentivex_dir = os.path.join(data_dir, "mentivex")

    conn = mysql.connector.connect(host="localhost", user="root", password="", autocommit=True)
    cursor = conn.cursor()
    
    # Disable ALL constraints first
    cursor.execute("SET @@global.foreign_key_checks=0")
    cursor.execute("SET @@session.foreign_key_checks=0")
    cursor.execute("SET GLOBAL innodb_strict_mode=0")
    cursor.execute("USE mentivex")
    cursor.execute("SET FOREIGN_KEY_CHECKS=0")
    
    print("Dropping old users table if exists...")
    try:
        cursor.execute("DROP TABLE IF EXISTS users")
    except Exception as e:
        print(f"  Drop warning: {e}")
        # Force remove files if table is corrupted
        for ext in ['.frm', '.ibd']:
            fp = os.path.join(mentivex_dir, f"users{ext}")
            if os.path.exists(fp):
                try:
                    os.remove(fp)
                    print(f"  Removed orphaned file: {fp}")
                except: pass

    print("Creating fresh users table (no FK, no unique)...")
    cursor.execute("""CREATE TABLE users (
        id INT AUTO_INCREMENT,
        name VARCHAR(255) NOT NULL,
        email VARCHAR(255) NOT NULL,
        password VARCHAR(255) NOT NULL,
        role VARCHAR(50) DEFAULT 'student',
        profile_photo LONGTEXT,
        notifications_enabled TINYINT(1) DEFAULT 1,
        daily_prep_time VARCHAR(20) DEFAULT '06:00 PM',
        daily_prep_enabled BOOLEAN DEFAULT FALSE,
        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
        PRIMARY KEY (id)
    ) ENGINE=InnoDB ROW_FORMAT=DYNAMIC DEFAULT CHARSET=utf8mb4""")
    print("  Table created.")

    print("Discarding tablespace...")
    cursor.execute("ALTER TABLE users DISCARD TABLESPACE")
    
    print("Copying .ibd file...")
    shutil.copy2(os.path.join(ibd_dir, "users.ibd"), os.path.join(mentivex_dir, "users.ibd"))
    
    print("Importing tablespace...")
    cursor.execute("ALTER TABLE users IMPORT TABLESPACE")
    
    cursor.execute("SELECT COUNT(*) FROM users")
    cnt = cursor.fetchone()[0]
    print(f"  users: {cnt} rows")

    if cnt > 0:
        try:
            cursor.execute("ALTER TABLE users ADD UNIQUE KEY email_unique (email(191))")
            print("  Unique email index added.")
        except Exception as e:
            print(f"  Unique index note: {e}")
    
    # Final status
    all_tables = ["users", "reminders", "user_roadmaps", "chat_messages", 
                  "responses_12th", "responses_ug", "user_reviews", 
                  "mentor_requests", "password_resets", "video_calls", 
                  "session_ratings", "responses_mentor", "responses_startup",
                  "conversations", "messages", "active_calls"]
    print("\n=== COMPLETE STATUS ===")
    for t in all_tables:
        try:
            cursor.execute(f"SELECT COUNT(*) FROM mentivex.{t}")
            r = cursor.fetchone()[0]
            status = "OK"
        except Exception as e:
            r = 0
            status = f"ERR: {str(e)[:60]}"
        print(f"  {t}: {r} rows [{status}]")

    cursor.close()
    conn.close()
    print("\n=== users fix DONE ===")

if __name__ == "__main__":
    fix_users_v2()
