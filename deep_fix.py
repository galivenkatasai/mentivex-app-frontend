import mysql.connector
import shutil, os

def deep_diagnose_and_fix():
    ibd_dir = r"C:\xampp\mysql\data_failed_march14_20260316_1209\mentivex"
    data_dir = r"C:\xampp\mysql\data\mentivex"

    conn = mysql.connector.connect(host="localhost", user="root", password="", autocommit=True)
    cursor = conn.cursor()
    cursor.execute("SET FOREIGN_KEY_CHECKS=0")
    cursor.execute("SET GLOBAL innodb_strict_mode=0")
    cursor.execute("USE mentivex")
    cursor.execute("SET FOREIGN_KEY_CHECKS=0")

    # Show all InnoDB FKs in system tables
    print("=== InnoDB FK System Entries ===")
    try:
        cursor.execute("SELECT ID, FOR_NAME, REF_NAME, N_COLS, TYPE FROM information_schema.INNODB_SYS_FOREIGN")
        rows = cursor.fetchall()
        for r in rows:
            print(f"  {r}")
    except Exception as e:
        print(f"  Error: {e}")

    # Show all tables currently present
    print("\n=== Current Tables ===")
    cursor.execute("SHOW TABLES")
    print([r[0] for r in cursor.fetchall()])

    # Test: can we create a table named 'users' from scratch?
    print("\n=== Testing CREATE TABLE users ===")
    # First remove all physical traces
    for ext in ['.frm', '.ibd', '.cfg']:
        p = os.path.join(data_dir, f"users{ext}")
        if os.path.exists(p):
            os.remove(p)
            print(f"  Removed: {p}")

    # Try to clean InnoDB dict entry using this trick:
    # Create a dummy table with the same name in 'test' DB, then drop it
    try:
        cursor.execute("USE test")
        cursor.execute("DROP TABLE IF EXISTS users")
        cursor.execute("""CREATE TABLE users (id INT PRIMARY KEY) ENGINE=InnoDB""")
        cursor.execute("DROP TABLE users")
        cursor.execute("USE mentivex")
        print("  Dummy create/drop in test DB done")
    except Exception as e:
        print(f"  Dummy test: {e}")
        cursor.execute("USE mentivex")

    # Now try in mentivex
    try:
        cursor.execute("""CREATE TABLE `users` (
            `id` int(11) NOT NULL AUTO_INCREMENT,
            `name` varchar(255) NOT NULL,
            `email` varchar(255) NOT NULL,
            `password` varchar(255) NOT NULL,
            `role` varchar(50) DEFAULT 'student',
            `profile_photo` longtext DEFAULT NULL,
            `notifications_enabled` tinyint(1) DEFAULT 1,
            `daily_prep_time` varchar(20) DEFAULT '06:00 PM',
            `daily_prep_enabled` tinyint(1) DEFAULT 0,
            `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
            PRIMARY KEY (`id`)
        ) ENGINE=InnoDB ROW_FORMAT=DYNAMIC DEFAULT CHARSET=utf8mb4""")
        print("  SUCCESS: users table created!")
        
        cursor.execute("ALTER TABLE users DISCARD TABLESPACE")
        shutil.copy2(os.path.join(ibd_dir, "users.ibd"), os.path.join(data_dir, "users.ibd"))
        cursor.execute("ALTER TABLE users IMPORT TABLESPACE")
        cursor.execute("SELECT COUNT(*) FROM users")
        cnt = cursor.fetchone()[0]
        print(f"  users: {cnt} rows")
        
        try:
            cursor.execute("ALTER TABLE users ADD UNIQUE KEY ux_email (email(191))")
        except: pass

        # Restore mentor_requests and user_roadmaps
        for tbl, ddl in [
            ("mentor_requests", """CREATE TABLE `mentor_requests` (
                `id` int(11) NOT NULL AUTO_INCREMENT,
                `student_email` varchar(255) NOT NULL,
                `mentor_email` varchar(255) NOT NULL,
                `status` varchar(50) DEFAULT 'PENDING',
                `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
                PRIMARY KEY (`id`)
            ) ENGINE=InnoDB ROW_FORMAT=DYNAMIC DEFAULT CHARSET=utf8mb4"""),
            ("user_roadmaps", """CREATE TABLE `user_roadmaps` (
                `id` int(11) NOT NULL AUTO_INCREMENT,
                `email` varchar(255) NOT NULL,
                `roadmap_json` longtext DEFAULT NULL,
                `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
                PRIMARY KEY (`id`)
            ) ENGINE=InnoDB ROW_FORMAT=DYNAMIC DEFAULT CHARSET=utf8mb4"""),
        ]:
            ibd = os.path.join(ibd_dir, f"{tbl}.ibd")
            dst = os.path.join(data_dir, f"{tbl}.ibd")
            try:
                cursor.execute(f"DROP TABLE IF EXISTS `{tbl}`")
                cursor.execute(ddl)
                cursor.execute(f"ALTER TABLE `{tbl}` DISCARD TABLESPACE")
                shutil.copy2(ibd, dst)
                cursor.execute(f"ALTER TABLE `{tbl}` IMPORT TABLESPACE")
                cursor.execute(f"SELECT COUNT(*) FROM `{tbl}`")
                print(f"  {tbl}: {cursor.fetchone()[0]} rows")
            except Exception as e:
                print(f"  {tbl}: {e}")

    except Exception as e:
        print(f"  FAILED: {e}")

    # Full count
    all_tables = ["users", "reminders", "user_roadmaps", "chat_messages",
                  "responses_12th", "responses_ug", "user_reviews",
                  "mentor_requests", "password_resets", "video_calls",
                  "session_ratings", "responses_mentor", "responses_startup"]
    print("\n=== FINAL STATUS ===")
    for t in all_tables:
        try:
            cursor.execute(f"SELECT COUNT(*) FROM `{t}`")
            r = cursor.fetchone()[0]
            status = "OK"
        except Exception as e:
            r = 0
            status = f"ERR: {str(e)[:70]}"
        print(f"  {t}: {r} [{status}]")

    # Setup pma user
    cursor.execute("CREATE USER IF NOT EXISTS 'pma'@'localhost' IDENTIFIED BY ''")
    cursor.execute("GRANT ALL PRIVILEGES ON *.* TO 'pma'@'localhost' WITH GRANT OPTION")
    cursor.execute("FLUSH PRIVILEGES")
    print("\n  pma user granted.")
    
    cursor.close()
    conn.close()
    print("=== DONE ===")

if __name__ == "__main__":
    deep_diagnose_and_fix()
