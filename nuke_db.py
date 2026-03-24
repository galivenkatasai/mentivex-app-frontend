import mysql.connector
import shutil, os, time

def nuclear_db_recreate():
    ibd_dir = r"C:\xampp\mysql\data_failed_march14_20260316_1209\mentivex"
    data_dir = r"C:\xampp\mysql\data\mentivex"

    print("=== Step 1: Drop entire mentivex database ===")
    conn = mysql.connector.connect(host="localhost", user="root", password="", autocommit=True)
    cursor = conn.cursor()
    cursor.execute("SET GLOBAL innodb_strict_mode=0")
    
    try:
        cursor.execute("DROP DATABASE IF EXISTS mentivex")
        print("  Database dropped.")
    except Exception as e:
        print(f"  Drop DB failed: {e}")
        
    # Ensure physical folder is gone to kill any ghost files
    if os.path.exists(data_dir):
        print("  Physical folder still exists. Forcing removal...")
        try:
            shutil.rmtree(data_dir, ignore_errors=True)
        except: pass

    time.sleep(2)
    
    print("=== Step 2: Recreate database ===")
    cursor.execute("CREATE DATABASE mentivex")
    cursor.execute("USE mentivex")
    cursor.execute("SET FOREIGN_KEY_CHECKS=0")

    print("=== Step 3: Create base users table ===")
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
    
    cursor.execute("ALTER TABLE users DISCARD TABLESPACE")
    shutil.copy2(os.path.join(ibd_dir, "users.ibd"), os.path.join(data_dir, "users.ibd"))
    cursor.execute("ALTER TABLE users IMPORT TABLESPACE")
    cursor.execute("SELECT COUNT(*) FROM users")
    print(f"  users: {cursor.fetchone()[0]} rows")
    try:
        cursor.execute("ALTER TABLE users ADD UNIQUE KEY ux_email (email(191))")
    except: pass

    print("=== Step 4: Create FRESH reminders table ===")
    cursor.execute("""CREATE TABLE `reminders` (
        `id` int AUTO_INCREMENT PRIMARY KEY,
        `mentor_email` varchar(255) NOT NULL,
        `reminder_time` varchar(20),
        `reminder_date` varchar(20),
        `message` text,
        `created_at` timestamp DEFAULT current_timestamp(),
        FOREIGN KEY (mentor_email) REFERENCES users (email) ON DELETE CASCADE
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4""")
    cursor.execute("SELECT COUNT(*) FROM reminders")
    print(f"  reminders: {cursor.fetchone()[0]} rows (FRESH TABLE)")

    print("=== Step 5: Restore all other 14 tables via .ibd ===")
    schema = {
        "responses_12th": "CREATE TABLE `responses_12th` (`id` int AUTO_INCREMENT PRIMARY KEY, `email` varchar(255) NOT NULL, `q1` text, `q2` text, `q3` text, `q4` text, `q5` text, `q6` text, `q7` text, `q8` text, `q9` text, `q10` text, `created_at` timestamp DEFAULT current_timestamp()) ENGINE=InnoDB ROW_FORMAT=DYNAMIC DEFAULT CHARSET=utf8mb4",
        "responses_ug": "CREATE TABLE `responses_ug` (`id` int AUTO_INCREMENT PRIMARY KEY, `email` varchar(255) NOT NULL, `q1` text, `q2` text, `q3` text, `q4` text, `q5` text, `q6` text, `q7` text, `q8` text, `q9` text, `q10` text, `created_at` timestamp DEFAULT current_timestamp()) ENGINE=InnoDB ROW_FORMAT=DYNAMIC DEFAULT CHARSET=utf8mb4",
        "responses_startup": "CREATE TABLE `responses_startup` (`id` int AUTO_INCREMENT PRIMARY KEY, `email` varchar(255) NOT NULL, `q1` text, `q2` text, `q3` text, `q4` text, `q5` text, `q6` text, `q7` text, `q8` text, `q9` text, `q10` text, `created_at` timestamp DEFAULT current_timestamp()) ENGINE=InnoDB ROW_FORMAT=DYNAMIC DEFAULT CHARSET=utf8mb4",
        "responses_mentor": "CREATE TABLE `responses_mentor` (`id` int AUTO_INCREMENT PRIMARY KEY, `email` varchar(255) NOT NULL, `q1` text, `q2` text, `q3` text, `q4` text, `q5` text, `created_at` timestamp DEFAULT current_timestamp()) ENGINE=InnoDB ROW_FORMAT=DYNAMIC DEFAULT CHARSET=utf8mb4",
        "user_reviews": "CREATE TABLE `user_reviews` (`id` int AUTO_INCREMENT PRIMARY KEY, `email` varchar(255) NOT NULL, `role` varchar(50) NOT NULL, `review_data` longtext, `created_at` timestamp DEFAULT current_timestamp()) ENGINE=InnoDB ROW_FORMAT=DYNAMIC DEFAULT CHARSET=utf8mb4",
        "mentor_requests": "CREATE TABLE `mentor_requests` (`id` int AUTO_INCREMENT PRIMARY KEY, `student_email` varchar(255) NOT NULL, `mentor_email` varchar(255) NOT NULL, `status` varchar(50) DEFAULT 'PENDING', `created_at` timestamp DEFAULT current_timestamp()) ENGINE=InnoDB ROW_FORMAT=DYNAMIC DEFAULT CHARSET=utf8mb4",
        "chat_messages": "CREATE TABLE `chat_messages` (`id` int AUTO_INCREMENT PRIMARY KEY, `request_id` int NOT NULL, `sender_email` varchar(255) NOT NULL, `receiver_email` varchar(255) NOT NULL, `message` text NOT NULL, `created_at` timestamp DEFAULT current_timestamp(), `is_read` tinyint(1) DEFAULT 0, `msg_type` varchar(50) DEFAULT 'text', `file_name` text, `file_path` text) ENGINE=InnoDB ROW_FORMAT=DYNAMIC DEFAULT CHARSET=utf8mb4",
        "password_resets": "CREATE TABLE `password_resets` (`id` int AUTO_INCREMENT PRIMARY KEY, `email` varchar(255) NOT NULL, `otp` varchar(6) NOT NULL, `created_at` timestamp DEFAULT current_timestamp(), `used` tinyint(1) DEFAULT 0) ENGINE=InnoDB ROW_FORMAT=DYNAMIC DEFAULT CHARSET=utf8mb4",
        "user_roadmaps": "CREATE TABLE `user_roadmaps` (`id` int AUTO_INCREMENT PRIMARY KEY, `email` varchar(255) NOT NULL, `roadmap_json` longtext, `created_at` timestamp DEFAULT current_timestamp()) ENGINE=InnoDB ROW_FORMAT=DYNAMIC DEFAULT CHARSET=utf8mb4",
        "session_ratings": "CREATE TABLE `session_ratings` (`id` int AUTO_INCREMENT PRIMARY KEY, `rater_email` varchar(255) NOT NULL, `ratee_email` varchar(255) NOT NULL, `rating` int NOT NULL, `feedback` text, `created_at` timestamp DEFAULT current_timestamp()) ENGINE=InnoDB ROW_FORMAT=DYNAMIC DEFAULT CHARSET=utf8mb4",
        "conversations": "CREATE TABLE `conversations` (`id` int AUTO_INCREMENT PRIMARY KEY, `student_email` varchar(255) NOT NULL, `mentor_email` varchar(255) NOT NULL, `status` varchar(50) DEFAULT 'Pending', `created_at` timestamp DEFAULT current_timestamp(), `updated_at` timestamp DEFAULT current_timestamp() ON UPDATE current_timestamp()) ENGINE=InnoDB ROW_FORMAT=DYNAMIC DEFAULT CHARSET=utf8mb4",
        "messages": "CREATE TABLE `messages` (`id` int AUTO_INCREMENT PRIMARY KEY, `conversation_id` int NOT NULL, `sender_email` varchar(255) NOT NULL, `message_text` text, `attachment_url` text, `is_read` tinyint(1) DEFAULT 0, `created_at` timestamp DEFAULT current_timestamp()) ENGINE=InnoDB ROW_FORMAT=DYNAMIC DEFAULT CHARSET=utf8mb4",
        "active_calls": "CREATE TABLE `active_calls` (`room_id` varchar(255) PRIMARY KEY, `caller_email` varchar(255) NOT NULL, `receiver_email` varchar(255) NOT NULL, `status` varchar(50) DEFAULT 'ringing', `created_at` timestamp DEFAULT current_timestamp()) ENGINE=InnoDB ROW_FORMAT=DYNAMIC DEFAULT CHARSET=utf8mb4",
        "video_calls": "CREATE TABLE `video_calls` (`id` int AUTO_INCREMENT PRIMARY KEY, `room_name` varchar(255) NOT NULL, `caller_email` varchar(255) NOT NULL, `receiver_email` varchar(255) NOT NULL, `status` varchar(50) DEFAULT 'ringing', `created_at` timestamp DEFAULT current_timestamp()) ENGINE=InnoDB ROW_FORMAT=DYNAMIC DEFAULT CHARSET=utf8mb4",
    }

    for tbl, ddl in schema.items():
        ibd = os.path.join(ibd_dir, f"{tbl}.ibd")
        dst = os.path.join(data_dir, f"{tbl}.ibd")
        try:
            cursor.execute(ddl)
            if os.path.exists(ibd):
                cursor.execute(f"ALTER TABLE `{tbl}` DISCARD TABLESPACE")
                shutil.copy2(ibd, dst)
                cursor.execute(f"ALTER TABLE `{tbl}` IMPORT TABLESPACE")
            cursor.execute(f"SELECT COUNT(*) FROM `{tbl}`")
            cnt = cursor.fetchone()[0]
            print(f"  {tbl}: {cnt} rows")
        except Exception as e:
            print(f"  {tbl}: ERR - {e}")

    cursor.close()
    conn.close()
    print("=== COMPLETE ===")

if __name__ == "__main__":
    nuclear_db_recreate()
