import subprocess
import os
import shutil
import time
import mysql.connector

def full_restore():
    mysql_bin = r"C:\xampp\mysql\bin\mysql.exe"
    mysqld = r"C:\xampp\mysql\bin\mysqld.exe"
    data_dir = r"C:\xampp\mysql\data"
    my_ini = r"C:\xampp\mysql\bin\my.ini"
    march16_sql = r"C:\xampp\mysql\mentivex_recovered_march16.sql"
    ibd_dir = r"C:\xampp\mysql\data_failed_march14_20260316_1209\mentivex"

    print("=== FULL RESTORE: Step 1 - Start clean MySQL ===")
    subprocess.run([mysqld, f"--defaults-file={my_ini}", "--standalone"], creationflags=0x00000008)  # DETACHED_PROCESS
    time.sleep(15)

    print("=== Step 2 - Create DB and import 656KB backup ===")
    subprocess.run([mysql_bin, "-u", "root", "-e", "CREATE DATABASE IF NOT EXISTS mentivex"])
    
    with open(march16_sql, "r", encoding="utf-8") as f:
        proc = subprocess.Popen(
            [mysql_bin, "-u", "root", "--default-character-set=utf8", "mentivex"],
            stdin=f, stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True
        )
        stdout, stderr = proc.communicate()
        if proc.returncode == 0:
            print("  March16 backup imported OK")
        else:
            print(f"  Import errors: {stderr[:500]}")

    print("=== Step 3 - Restore users + chat_messages via tablespace ===")
    conn = mysql.connector.connect(host="localhost", user="root", password="", autocommit=True)
    cursor = conn.cursor()
    cursor.execute("USE mentivex")
    cursor.execute("SET FOREIGN_KEY_CHECKS=0")

    # users table
    cursor.execute("DROP TABLE IF EXISTS users")
    cursor.execute("""
        CREATE TABLE users (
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
        ) ROW_FORMAT=DYNAMIC
    """)
    cursor.execute("ALTER TABLE users DISCARD TABLESPACE")
    shutil.copy2(os.path.join(ibd_dir, "users.ibd"), os.path.join(data_dir, "mentivex", "users.ibd"))
    cursor.execute("ALTER TABLE users IMPORT TABLESPACE")
    try:
        cursor.execute("ALTER TABLE users ADD UNIQUE KEY email_unique (email)")
    except: pass
    cursor.execute("SELECT COUNT(*) FROM users")
    print(f"  users: {cursor.fetchone()[0]} rows")

    # chat_messages table
    cursor.execute("DROP TABLE IF EXISTS chat_messages")
    cursor.execute("""
        CREATE TABLE chat_messages (
            id INT AUTO_INCREMENT PRIMARY KEY,
            request_id INT NOT NULL,
            sender_email VARCHAR(255) NOT NULL,
            receiver_email VARCHAR(255) NOT NULL,
            message TEXT NOT NULL,
            created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
            is_read BOOLEAN DEFAULT FALSE,
            msg_type VARCHAR(50) DEFAULT 'text',
            file_name TEXT,
            file_path TEXT
        ) ROW_FORMAT=DYNAMIC
    """)
    cursor.execute("ALTER TABLE chat_messages DISCARD TABLESPACE")
    shutil.copy2(os.path.join(ibd_dir, "chat_messages.ibd"), os.path.join(data_dir, "mentivex", "chat_messages.ibd"))
    cursor.execute("ALTER TABLE chat_messages IMPORT TABLESPACE")
    cursor.execute("SELECT COUNT(*) FROM chat_messages")
    print(f"  chat_messages: {cursor.fetchone()[0]} rows")

    # conversations, messages, active_calls tables too
    for tbl, ddl in [
        ("conversations", "CREATE TABLE conversations (id INT AUTO_INCREMENT PRIMARY KEY, student_email VARCHAR(255) NOT NULL, mentor_email VARCHAR(255) NOT NULL, status VARCHAR(50) DEFAULT 'Pending', created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP) ROW_FORMAT=DYNAMIC"),
        ("messages", "CREATE TABLE messages (id INT AUTO_INCREMENT PRIMARY KEY, conversation_id INT NOT NULL, sender_email VARCHAR(255) NOT NULL, message_text TEXT, attachment_url TEXT, is_read TINYINT(1) DEFAULT 0, created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP) ROW_FORMAT=DYNAMIC"),
        ("active_calls", "CREATE TABLE active_calls (room_id VARCHAR(255) PRIMARY KEY, caller_email VARCHAR(255) NOT NULL, receiver_email VARCHAR(255) NOT NULL, status VARCHAR(50) DEFAULT 'ringing', created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP) ROW_FORMAT=DYNAMIC"),
    ]:
        ibd = os.path.join(ibd_dir, f"{tbl}.ibd")
        if os.path.exists(ibd):
            try:
                cursor.execute(f"DROP TABLE IF EXISTS {tbl}")
                cursor.execute(ddl)
                cursor.execute(f"ALTER TABLE {tbl} DISCARD TABLESPACE")
                shutil.copy2(ibd, os.path.join(data_dir, "mentivex", f"{tbl}.ibd"))
                cursor.execute(f"ALTER TABLE {tbl} IMPORT TABLESPACE")
                cursor.execute(f"SELECT COUNT(*) FROM {tbl}")
                print(f"  {tbl}: {cursor.fetchone()[0]} rows")
            except Exception as e:
                print(f"  {tbl} tablespace failed: {e}")

    print("=== Step 4 - Create pma user ===")
    cursor.execute("CREATE USER IF NOT EXISTS 'pma'@'localhost' IDENTIFIED BY ''")
    cursor.execute("GRANT ALL PRIVILEGES ON *.* TO 'pma'@'localhost' WITH GRANT OPTION")
    cursor.execute("FLUSH PRIVILEGES")
    print("  pma user done")

    print("=== Step 5 - Final count check ===")
    for tbl in ["users", "reminders", "user_roadmaps", "chat_messages", "responses_12th", "responses_ug"]:
        try:
            cursor.execute(f"SELECT COUNT(*) FROM {tbl}")
            r = cursor.fetchone()[0]
        except Exception as e:
            r = f"ERROR: {e}"
        print(f"  {tbl}: {r}")

    cursor.close()
    conn.close()
    print("=== RESTORE COMPLETE ===")

if __name__ == "__main__":
    full_restore()
