import mysql.connector
import os
import shutil

ibd_dir = r"C:\xampp\mysql\data_failed_march14_20260316_1209\mentivex"
data_dir = r"C:\xampp\mysql\data\mentivex"

conn = mysql.connector.connect(host="localhost", user="root", password="", autocommit=True)
cursor = conn.cursor()
cursor.execute("SET FOREIGN_KEY_CHECKS=0")
cursor.execute("USE mentivex")
cursor.execute("SET FOREIGN_KEY_CHECKS=0")

print("Step 1: Drop ALL tables to flush InnoDB dict...")
cursor.execute("SHOW TABLES")
tables = [r[0] for r in cursor.fetchall()]
for t in tables:
    try:
        cursor.execute(f"DROP TABLE IF EXISTS `{t}`")
        print(f"  Dropped {t}")
    except Exception as e:
        print(f"  Drop {t}: {e}")
    for ext in [".frm", ".ibd"]:
        p = os.path.join(data_dir, t + ext)
        if os.path.exists(p):
            try: os.remove(p)
            except: pass

cursor.execute("SELECT COUNT(*) FROM information_schema.INNODB_SYS_FOREIGN WHERE FOR_NAME LIKE 'mentivex/%'")
print(f"Orphan FK entries remaining: {cursor.fetchone()[0]}")

print("\nStep 2: Recreate all 16 tables...")

# Tables that use .ibd from backup
ibd_tables = {
    "users": """CREATE TABLE `users` (`id` int AUTO_INCREMENT PRIMARY KEY, `name` varchar(255) NOT NULL, `email` varchar(255) NOT NULL, `password` varchar(255) NOT NULL, `role` varchar(50) DEFAULT 'student', `profile_photo` longtext, `notifications_enabled` tinyint(1) DEFAULT 1, `daily_prep_time` varchar(20) DEFAULT '06:00 PM', `daily_prep_enabled` tinyint(1) DEFAULT 0, `created_at` timestamp DEFAULT current_timestamp()) ENGINE=InnoDB ROW_FORMAT=DYNAMIC DEFAULT CHARSET=utf8mb4""",
    "responses_12th": """CREATE TABLE `responses_12th` (`id` int AUTO_INCREMENT PRIMARY KEY, `email` varchar(255) NOT NULL, `q1` text, `q2` text, `q3` text, `q4` text, `q5` text, `q6` text, `q7` text, `q8` text, `q9` text, `q10` text, `created_at` timestamp DEFAULT current_timestamp()) ENGINE=InnoDB ROW_FORMAT=DYNAMIC DEFAULT CHARSET=utf8mb4""",
    "responses_ug": """CREATE TABLE `responses_ug` (`id` int AUTO_INCREMENT PRIMARY KEY, `email` varchar(255) NOT NULL, `q1` text, `q2` text, `q3` text, `q4` text, `q5` text, `q6` text, `q7` text, `q8` text, `q9` text, `q10` text, `created_at` timestamp DEFAULT current_timestamp()) ENGINE=InnoDB ROW_FORMAT=DYNAMIC DEFAULT CHARSET=utf8mb4""",
    "responses_startup": """CREATE TABLE `responses_startup` (`id` int AUTO_INCREMENT PRIMARY KEY, `email` varchar(255) NOT NULL, `q1` text, `q2` text, `q3` text, `q4` text, `q5` text, `q6` text, `q7` text, `q8` text, `q9` text, `q10` text, `created_at` timestamp DEFAULT current_timestamp()) ENGINE=InnoDB ROW_FORMAT=DYNAMIC DEFAULT CHARSET=utf8mb4""",
    "responses_mentor": """CREATE TABLE `responses_mentor` (`id` int AUTO_INCREMENT PRIMARY KEY, `email` varchar(255) NOT NULL, `q1` text, `q2` text, `q3` text, `q4` text, `q5` text, `created_at` timestamp DEFAULT current_timestamp()) ENGINE=InnoDB ROW_FORMAT=DYNAMIC DEFAULT CHARSET=utf8mb4""",
    "user_reviews": """CREATE TABLE `user_reviews` (`id` int AUTO_INCREMENT PRIMARY KEY, `email` varchar(255) NOT NULL, `role` varchar(50) NOT NULL, `review_data` longtext, `created_at` timestamp DEFAULT current_timestamp()) ENGINE=InnoDB ROW_FORMAT=DYNAMIC DEFAULT CHARSET=utf8mb4""",
    "mentor_requests": """CREATE TABLE `mentor_requests` (`id` int AUTO_INCREMENT PRIMARY KEY, `student_email` varchar(255) NOT NULL, `mentor_email` varchar(255) NOT NULL, `status` varchar(50) DEFAULT 'PENDING', `created_at` timestamp DEFAULT current_timestamp()) ENGINE=InnoDB ROW_FORMAT=DYNAMIC DEFAULT CHARSET=utf8mb4""",
    "chat_messages": """CREATE TABLE `chat_messages` (`id` int AUTO_INCREMENT PRIMARY KEY, `request_id` int NOT NULL, `sender_email` varchar(255) NOT NULL, `receiver_email` varchar(255) NOT NULL, `message` text NOT NULL, `created_at` timestamp DEFAULT current_timestamp(), `is_read` tinyint(1) DEFAULT 0, `msg_type` varchar(50) DEFAULT 'text', `file_name` text, `file_path` text) ENGINE=InnoDB ROW_FORMAT=DYNAMIC DEFAULT CHARSET=utf8mb4""",
    "password_resets": """CREATE TABLE `password_resets` (`id` int AUTO_INCREMENT PRIMARY KEY, `email` varchar(255) NOT NULL, `otp` varchar(6) NOT NULL, `created_at` timestamp DEFAULT current_timestamp(), `used` tinyint(1) DEFAULT 0) ENGINE=InnoDB ROW_FORMAT=DYNAMIC DEFAULT CHARSET=utf8mb4""",
    "user_roadmaps": """CREATE TABLE `user_roadmaps` (`id` int AUTO_INCREMENT PRIMARY KEY, `email` varchar(255) NOT NULL, `roadmap_json` longtext, `created_at` timestamp DEFAULT current_timestamp()) ENGINE=InnoDB ROW_FORMAT=DYNAMIC DEFAULT CHARSET=utf8mb4""",
    "session_ratings": """CREATE TABLE `session_ratings` (`id` int AUTO_INCREMENT PRIMARY KEY, `rater_email` varchar(255) NOT NULL, `ratee_email` varchar(255) NOT NULL, `rating` int NOT NULL, `feedback` text, `created_at` timestamp DEFAULT current_timestamp()) ENGINE=InnoDB ROW_FORMAT=DYNAMIC DEFAULT CHARSET=utf8mb4""",
    "video_calls": """CREATE TABLE `video_calls` (`id` int AUTO_INCREMENT PRIMARY KEY, `room_name` varchar(255) NOT NULL, `caller_email` varchar(255) NOT NULL, `receiver_email` varchar(255) NOT NULL, `status` varchar(50) DEFAULT 'ringing', `created_at` timestamp DEFAULT current_timestamp()) ENGINE=InnoDB ROW_FORMAT=DYNAMIC DEFAULT CHARSET=utf8mb4""",
    "conversations": """CREATE TABLE `conversations` (`id` int AUTO_INCREMENT PRIMARY KEY, `student_email` varchar(255) NOT NULL, `mentor_email` varchar(255) NOT NULL, `status` varchar(50) DEFAULT 'Pending', `created_at` timestamp DEFAULT current_timestamp(), `updated_at` timestamp DEFAULT current_timestamp() ON UPDATE current_timestamp()) ENGINE=InnoDB ROW_FORMAT=DYNAMIC DEFAULT CHARSET=utf8mb4""",
    "messages": """CREATE TABLE `messages` (`id` int AUTO_INCREMENT PRIMARY KEY, `conversation_id` int NOT NULL, `sender_email` varchar(255) NOT NULL, `message_text` text, `attachment_url` text, `is_read` tinyint(1) DEFAULT 0, `created_at` timestamp DEFAULT current_timestamp()) ENGINE=InnoDB ROW_FORMAT=DYNAMIC DEFAULT CHARSET=utf8mb4""",
    "active_calls": """CREATE TABLE `active_calls` (`room_id` varchar(255) PRIMARY KEY, `caller_email` varchar(255) NOT NULL, `receiver_email` varchar(255) NOT NULL, `status` varchar(50) DEFAULT 'ringing', `created_at` timestamp DEFAULT current_timestamp()) ENGINE=InnoDB ROW_FORMAT=DYNAMIC DEFAULT CHARSET=utf8mb4""",
}

# Create reminders as a completely FRESH table (no .ibd import - new clean table)
fresh_tables = {
    "reminders": """CREATE TABLE `reminders` (`id` int AUTO_INCREMENT PRIMARY KEY, `mentor_email` varchar(255) NOT NULL, `reminder_time` varchar(20), `reminder_date` varchar(20), `message` text, `created_at` timestamp DEFAULT current_timestamp()) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci"""
}

for tbl, ddl in ibd_tables.items():
    ibd_src = os.path.join(ibd_dir, f"{tbl}.ibd")
    ibd_dst = os.path.join(data_dir, f"{tbl}.ibd")
    try:
        cursor.execute(ddl)
        if os.path.exists(ibd_src):
            cursor.execute(f"ALTER TABLE `{tbl}` DISCARD TABLESPACE")
            shutil.copy2(ibd_src, ibd_dst)
            cursor.execute(f"ALTER TABLE `{tbl}` IMPORT TABLESPACE")
        cursor.execute(f"SELECT COUNT(*) FROM `{tbl}`")
        print(f"  {tbl}: {cursor.fetchone()[0]} rows (from ibd)")
    except Exception as e:
        print(f"  {tbl}: FAIL - {e}")

for tbl, ddl in fresh_tables.items():
    try:
        cursor.execute(ddl)
        cursor.execute(f"SELECT COUNT(*) FROM `{tbl}`")
        print(f"  {tbl}: {cursor.fetchone()[0]} rows (FRESH - ready for new data)")
    except Exception as e:
        print(f"  {tbl}: FAIL - {e}")

# Add unique key on users.email
try:
    cursor.execute("ALTER TABLE users ADD UNIQUE KEY ux_email (email(191))")
    print("  users unique email key added.")
except Exception as e:
    print(f"  users unique key: {e}")

# Ensure pma user
cursor.execute("CREATE USER IF NOT EXISTS 'pma'@'localhost' IDENTIFIED BY ''")
cursor.execute("GRANT ALL PRIVILEGES ON *.* TO 'pma'@'localhost' WITH GRANT OPTION")
cursor.execute("FLUSH PRIVILEGES")
print("  pma user granted.")

cursor.close()
conn.close()
print("\n=== ALL DONE ===")
