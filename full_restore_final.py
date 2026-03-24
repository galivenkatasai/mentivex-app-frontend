import subprocess
import os
import shutil
import time

def detect_and_convert(src):
    dst = src.replace(".sql", "_utf8.sql")
    with open(src, "rb") as f:
        raw = f.read()
    if raw.startswith(b'\xff\xfe'):
        print(f"  {os.path.basename(src)}: UTF-16 LE detected")
        text = raw.decode("utf-16-le")
    elif raw.startswith(b'\xfe\xff'):
        print(f"  {os.path.basename(src)}: UTF-16 BE detected")
        text = raw.decode("utf-16-be")
    else:
        print(f"  {os.path.basename(src)}: UTF-8/ASCII detected")
        text = raw.decode("utf-8", errors="replace")
    # Remove any null bytes just in case
    text = text.replace("\x00", "")
    with open(dst, "w", encoding="utf-8", newline="\n") as f:
        f.write(text)
    print(f"  Written to: {dst} ({os.path.getsize(dst)} bytes)")
    return dst

def import_sql(mysql_bin, sql_file, db_name):
    print(f"Importing {os.path.basename(sql_file)} into {db_name}...")
    with open(sql_file, "r", encoding="utf-8") as f:
        proc = subprocess.Popen(
            [mysql_bin, "-u", "root", "--default-character-set=utf8mb4", db_name],
            stdin=f, stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True
        )
        stdout, stderr = proc.communicate()
    if proc.returncode == 0:
        print("  Import OK")
        return True
    else:
        lines = [l for l in stderr.splitlines() if "ERROR" in l][:10]
        print(f"  Errors:\n" + "\n".join(lines))
        return False

def full_restore():
    mysql_bin = r"C:\xampp\mysql\bin\mysql.exe"
    mysqld_bin = r"C:\xampp\mysql\bin\mysqld.exe"
    data_dir = r"C:\xampp\mysql\data"
    my_ini = r"C:\xampp\mysql\bin\my.ini"
    march16_sql = r"C:\xampp\mysql\mentivex_recovered_march16.sql"
    ibd_dir = r"C:\xampp\mysql\data_failed_march14_20260316_1209\mentivex"
    pma_sql = r"C:\xampp\phpMyAdmin\sql\create_tables.sql"

    print("=== Step 1: Stop any running mysqld ===")
    subprocess.run(["powershell", "-Command", "Stop-Process -Name mysqld -Force -ErrorAction SilentlyContinue"], capture_output=True)
    time.sleep(5)

    print("=== Step 2: Wipe and re-init data dir ===")
    if os.path.exists(data_dir):
        shutil.rmtree(data_dir, ignore_errors=True)
    os.makedirs(data_dir, exist_ok=True)
    subprocess.run([r"C:\xampp\mysql\bin\mysql_install_db.exe", f"--datadir={data_dir}"], capture_output=True)

    print("=== Step 3: Clean my.ini (remove force_recovery) ===")
    with open(my_ini, "r") as f:
        ini = f.read()
    import re
    ini = re.sub(r'innodb_force_recovery=\d', '#innodb_force_recovery=0', ini)
    with open(my_ini, "w") as f:
        f.write(ini)

    print("=== Step 4: Start MySQL ===")
    subprocess.Popen([mysqld_bin, f"--defaults-file={my_ini}", "--standalone"])
    time.sleep(20)

    print("=== Step 5: Convert and import 656KB backup ===")
    utf8_sql = detect_and_convert(march16_sql)
    subprocess.run([mysql_bin, "-u", "root", "-e", "CREATE DATABASE IF NOT EXISTS mentivex"])
    import_sql(mysql_bin, utf8_sql, "mentivex")

    print("=== Step 6: Add missing tables via tablespace ===")
    import mysql.connector

    conn = mysql.connector.connect(host="localhost", user="root", password="", autocommit=True)
    cursor = conn.cursor()
    cursor.execute("USE mentivex")
    cursor.execute("SET FOREIGN_KEY_CHECKS=0")
    cursor.execute("SET GLOBAL innodb_strict_mode=0")

    tables = {
        "users": """CREATE TABLE users (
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
        ) ROW_FORMAT=DYNAMIC""",
        "chat_messages": """CREATE TABLE chat_messages (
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
        ) ROW_FORMAT=DYNAMIC""",
        "conversations": """CREATE TABLE conversations (
            id INT AUTO_INCREMENT PRIMARY KEY,
            student_email VARCHAR(255) NOT NULL,
            mentor_email VARCHAR(255) NOT NULL,
            status VARCHAR(50) DEFAULT 'Pending',
            created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
            updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
        ) ROW_FORMAT=DYNAMIC""",
        "messages": """CREATE TABLE messages (
            id INT AUTO_INCREMENT PRIMARY KEY,
            conversation_id INT NOT NULL,
            sender_email VARCHAR(255) NOT NULL,
            message_text TEXT,
            attachment_url TEXT,
            is_read TINYINT(1) DEFAULT 0,
            created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
        ) ROW_FORMAT=DYNAMIC""",
        "active_calls": """CREATE TABLE active_calls (
            room_id VARCHAR(255) PRIMARY KEY,
            caller_email VARCHAR(255) NOT NULL,
            receiver_email VARCHAR(255) NOT NULL,
            status VARCHAR(50) DEFAULT 'ringing',
            created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
        ) ROW_FORMAT=DYNAMIC"""
    }

    for tbl, ddl in tables.items():
        ibd = os.path.join(ibd_dir, f"{tbl}.ibd")
        if not os.path.exists(ibd):
            print(f"  {tbl}: No .ibd file found, skipping")
            continue
        try:
            cursor.execute(f"DROP TABLE IF EXISTS {tbl}")
            cursor.execute(ddl)
            cursor.execute(f"ALTER TABLE {tbl} DISCARD TABLESPACE")
            dst = os.path.join(data_dir, "mentivex", f"{tbl}.ibd")
            shutil.copy2(ibd, dst)
            cursor.execute(f"ALTER TABLE {tbl} IMPORT TABLESPACE")
            cursor.execute(f"SELECT COUNT(*) FROM {tbl}")
            count = cursor.fetchone()[0]
            print(f"  {tbl}: {count} rows (from .ibd)")
        except Exception as e:
            print(f"  {tbl}: FAILED - {e}")

    # Add unique key for users
    try:
        cursor.execute("ALTER TABLE users ADD UNIQUE KEY email_unique (email)")
    except: pass

    print("=== Step 7: Setup pma user ===")
    cursor.execute("CREATE USER IF NOT EXISTS 'pma'@'localhost' IDENTIFIED BY ''")
    cursor.execute("GRANT ALL PRIVILEGES ON *.* TO 'pma'@'localhost' WITH GRANT OPTION")
    cursor.execute("FLUSH PRIVILEGES")

    if os.path.exists(pma_sql):
        print("  Importing phpMyAdmin tables...")
        with open(pma_sql, "r", encoding="utf-8", errors="ignore") as f:
            content = f.read()
        with open("/tmp/pma_clean.sql", "w", encoding="utf-8") as f:
            f.write(content)
        import_sql(mysql_bin, pma_sql, "phpmyadmin")

    print("=== Final Verification ===")
    for tbl in ["users", "reminders", "user_roadmaps", "chat_messages", "responses_12th", "conversations"]:
        try:
            cursor.execute(f"SELECT COUNT(*) FROM {tbl}")
            r = cursor.fetchone()[0]
        except Exception as e:
            r = f"ERR: {e}"
        print(f"  {tbl}: {r}")

    cursor.close()
    conn.close()
    print("=== DONE ===")

if __name__ == "__main__":
    full_restore()
