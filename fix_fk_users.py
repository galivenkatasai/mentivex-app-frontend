import mysql.connector
import shutil, os

def fix_fk_and_users():
    ibd_dir = r"C:\xampp\mysql\data_failed_march14_20260316_1209\mentivex"
    data_dir = r"C:\xampp\mysql\data\mentivex"

    conn = mysql.connector.connect(host="localhost", user="root", password="", autocommit=True)
    cursor = conn.cursor()
    cursor.execute("SET FOREIGN_KEY_CHECKS=0")
    cursor.execute("SET GLOBAL innodb_strict_mode=0")
    cursor.execute("USE mentivex")
    cursor.execute("SET FOREIGN_KEY_CHECKS=0")

    # Drop tables that have FK refs to users first
    print("Dropping FK-dependent tables...")
    for t in ["mentor_requests", "user_roadmaps", "users"]:
        try:
            cursor.execute(f"DROP TABLE IF EXISTS `{t}`")
            print(f"  Dropped {t}")
        except Exception as e:
            print(f"  Drop {t} warning: {e}")
        # Remove orphaned files
        for ext in ['.frm', '.ibd']:
            p = os.path.join(data_dir, f"{t}{ext}")
            if os.path.exists(p):
                try: os.remove(p)
                except: pass

    # Create and import users
    print("Creating users table...")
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
    ) ENGINE=InnoDB ROW_FORMAT=DYNAMIC DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci""")
    
    cursor.execute("ALTER TABLE users DISCARD TABLESPACE")
    shutil.copy2(os.path.join(ibd_dir, "users.ibd"), os.path.join(data_dir, "users.ibd"))
    cursor.execute("ALTER TABLE users IMPORT TABLESPACE")
    cursor.execute("SELECT COUNT(*) FROM users")
    cnt = cursor.fetchone()[0]
    print(f"  users: {cnt} rows")

    if cnt > 0:
        try:
            cursor.execute("ALTER TABLE users ADD UNIQUE KEY ux_email (email(191))")
            print("  Unique email key added.")
        except Exception as e:
            print(f"  Unique key note: {e}")

    # Re-create mentor_requests and user_roadmaps without FK
    print("Recreating mentor_requests (from .ibd)...")
    try:
        cursor.execute("""CREATE TABLE `mentor_requests` (
            `id` int(11) NOT NULL AUTO_INCREMENT,
            `student_email` varchar(255) NOT NULL,
            `mentor_email` varchar(255) NOT NULL,
            `status` varchar(50) DEFAULT 'PENDING',
            `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
            PRIMARY KEY (`id`)
        ) ENGINE=InnoDB ROW_FORMAT=DYNAMIC DEFAULT CHARSET=utf8mb4""")
        cursor.execute("ALTER TABLE mentor_requests DISCARD TABLESPACE")
        shutil.copy2(os.path.join(ibd_dir, "mentor_requests.ibd"), os.path.join(data_dir, "mentor_requests.ibd"))
        cursor.execute("ALTER TABLE mentor_requests IMPORT TABLESPACE")
        cursor.execute("SELECT COUNT(*) FROM mentor_requests")
        print(f"  mentor_requests: {cursor.fetchone()[0]} rows")
    except Exception as e:
        print(f"  mentor_requests: {e}")

    print("Recreating user_roadmaps (from .ibd)...")
    try:
        cursor.execute("""CREATE TABLE `user_roadmaps` (
            `id` int(11) NOT NULL AUTO_INCREMENT,
            `email` varchar(255) NOT NULL,
            `roadmap_json` longtext DEFAULT NULL,
            `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
            PRIMARY KEY (`id`)
        ) ENGINE=InnoDB ROW_FORMAT=DYNAMIC DEFAULT CHARSET=utf8mb4""")
        cursor.execute("ALTER TABLE user_roadmaps DISCARD TABLESPACE")
        shutil.copy2(os.path.join(ibd_dir, "user_roadmaps.ibd"), os.path.join(data_dir, "user_roadmaps.ibd"))
        cursor.execute("ALTER TABLE user_roadmaps IMPORT TABLESPACE")
        cursor.execute("SELECT COUNT(*) FROM user_roadmaps")
        print(f"  user_roadmaps: {cursor.fetchone()[0]} rows")
    except Exception as e:
        print(f"  user_roadmaps: {e}")

    # Full status
    all_tables = ["users", "reminders", "user_roadmaps", "chat_messages",
                  "responses_12th", "responses_ug", "user_reviews",
                  "mentor_requests", "password_resets", "video_calls",
                  "session_ratings", "responses_mentor", "responses_startup",
                  "conversations", "messages", "active_calls"]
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

    cursor.close()
    conn.close()
    print("=== DONE ===")

if __name__ == "__main__":
    fix_fk_and_users()
