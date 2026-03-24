import mysql.connector
import shutil, os

def fix_users_v3():
    ibd_dir = r"C:\xampp\mysql\data_failed_march14_20260316_1209\mentivex"
    data_dir = r"C:\xampp\mysql\data"
    mentivex_dir = os.path.join(data_dir, "mentivex")

    conn = mysql.connector.connect(host="localhost", user="root", password="", autocommit=True)
    cursor = conn.cursor()
    cursor.execute("SET @@session.foreign_key_checks=0")
    cursor.execute("SET @@global.foreign_key_checks=0")
    cursor.execute("SET GLOBAL innodb_strict_mode=0")
    cursor.execute("USE mentivex")
    cursor.execute("SET FOREIGN_KEY_CHECKS=0")

    # Check existing InnoDB system tables for orphaned users entry
    print("Checking InnoDB system for orphaned users entry...")
    try:
        cursor.execute("SELECT TABLE_ID, NAME FROM information_schema.INNODB_SYS_TABLES WHERE NAME LIKE 'mentivex/users'")
        rows = cursor.fetchall()
        print(f"  Found: {rows}")
    except Exception as e:
        print(f"  Cannot query INNODB_SYS_TABLES: {e}")
    
    # Try DROP TABLE through information_schema workaround
    print("Trying to remove any legacy users entry...")
    try:
        cursor.execute("DROP TABLE IF EXISTS `users`")
        print("  DROP OK")
    except Exception as e:
        print(f"  DROP failed: {e}")
        for ext in ['.frm', '.ibd']:
            path = os.path.join(mentivex_dir, f"users{ext}")
            if os.path.exists(path):
                os.remove(path)
                print(f"  Removed {path}")

    # Now create the users table using a NEW statement
    print("Creating users table...")
    try:
        create_sql = (
            "CREATE TABLE `users` ("
            "`id` int(11) NOT NULL AUTO_INCREMENT,"
            "`name` varchar(255) NOT NULL,"
            "`email` varchar(255) NOT NULL,"
            "`password` varchar(255) NOT NULL,"
            "`role` varchar(50) DEFAULT 'student',"
            "`profile_photo` longtext DEFAULT NULL,"
            "`notifications_enabled` tinyint(1) DEFAULT 1,"
            "`daily_prep_time` varchar(20) DEFAULT '06:00 PM',"
            "`daily_prep_enabled` tinyint(1) DEFAULT 0,"
            "`created_at` timestamp NOT NULL DEFAULT current_timestamp(),"
            "PRIMARY KEY (`id`)"
            ") ENGINE=InnoDB ROW_FORMAT=DYNAMIC DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci"
        )
        cursor.execute(create_sql)
        print("  Users table created.")
    except Exception as e:
        print(f"  Create failed: {e}")
        return

    print("Altering tablespace...")
    cursor.execute("ALTER TABLE users DISCARD TABLESPACE")
    ibd_src = os.path.join(ibd_dir, "users.ibd")
    ibd_dst = os.path.join(mentivex_dir, "users.ibd")
    if os.path.exists(ibd_src):
        shutil.copy2(ibd_src, ibd_dst)
        print(f"  Copied {os.path.getsize(ibd_src)} bytes")
    else:
        print(f"  ERROR: {ibd_src} not found!")
        return
    
    cursor.execute("ALTER TABLE users IMPORT TABLESPACE")
    cursor.execute("SELECT COUNT(*) FROM users")
    cnt = cursor.fetchone()[0]
    print(f"  users: {cnt} rows")
    
    if cnt > 0:
        try:
            cursor.execute("ALTER TABLE users ADD UNIQUE KEY ux_email (email(191))")
            print("  Unique email index added.")
        except Exception as e:
            print(f"  Index note: {e}")

    # Add reminders from ibd too
    print("Fixing reminders via tablespace...")
    try:
        cursor.execute("DROP TABLE IF EXISTS reminders")
        cursor.execute(
            "CREATE TABLE `reminders` ("
            "`id` int(11) NOT NULL AUTO_INCREMENT,"
            "`mentor_email` varchar(255) NOT NULL,"
            "`reminder_time` varchar(20) DEFAULT NULL,"
            "`reminder_date` varchar(20) DEFAULT NULL,"
            "`message` text DEFAULT NULL,"
            "`created_at` timestamp NOT NULL DEFAULT current_timestamp(),"
            "PRIMARY KEY (`id`)"
            ") ENGINE=InnoDB ROW_FORMAT=DYNAMIC DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci"
        )
        cursor.execute("ALTER TABLE reminders DISCARD TABLESPACE")
        shutil.copy2(os.path.join(ibd_dir, "reminders.ibd"), os.path.join(mentivex_dir, "reminders.ibd"))
        cursor.execute("ALTER TABLE reminders IMPORT TABLESPACE")
        cursor.execute("SELECT COUNT(*) FROM reminders")
        print(f"  reminders: {cursor.fetchone()[0]} rows")
    except Exception as e:
        print(f"  reminders fix note: {e}")

    # Final status
    all_tables = ["users", "reminders", "user_roadmaps", "chat_messages", 
                  "responses_12th", "responses_ug", "user_reviews", 
                  "mentor_requests", "password_resets", "video_calls", 
                  "session_ratings", "responses_mentor", "responses_startup"]
    print("\n=== COMPLETE STATUS ===")
    for t in all_tables:
        try:
            cursor.execute(f"SELECT COUNT(*) FROM `{t}`")
            r = cursor.fetchone()[0]
            status = "OK"
        except Exception as e:
            r = 0
            status = f"ERR: {str(e)[:80]}"
        print(f"  {t}: {r} [{status}]")

    cursor.close()
    conn.close()
    print("\n=== DONE ===")

if __name__ == "__main__":
    fix_users_v3()
