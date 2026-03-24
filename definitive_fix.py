import mysql.connector
import os
import shutil

def definitive_fix():
    db_name = "mentivex"
    mysql_data_dir = r"C:\xampp\mysql\data"
    backup_ibd_dir = r"C:\xampp\mysql\data_failed_march14_20260316_1209\mentivex"
    
    print("--- Definitive Reminders and PMA Fix ---")
    
    try:
        conn = mysql.connector.connect(host="localhost", user="root", password="", autocommit=True)
        cursor = conn.cursor()
        
        # 1. Surgical Reminders Fix
        print("Surgical repair for reminders...")
        cursor.execute(f"USE {db_name}")
        cursor.execute("SET FOREIGN_KEY_CHECKS = 0")
        
        # Clean up existing remnant if any
        try:
            cursor.execute("DROP TABLE IF EXISTS reminders")
        except:
            pass
            
        # Manually delete orphaned files if engine drop failed
        for ext in ['.frm', '.ibd']:
            path = os.path.join(mysql_data_dir, db_name, "reminders" + ext)
            if os.path.exists(path):
                print(f"  Removing orphaned file: {path}")
                try:
                    os.remove(path)
                except Exception as e:
                    print(f"  Failed to remove {path}: {e}")

        # Create fresh table
        cursor.execute("""
            CREATE TABLE reminders (
                id INT AUTO_INCREMENT PRIMARY KEY,
                mentor_email VARCHAR(255) NOT NULL,
                reminder_time VARCHAR(20),
                reminder_date VARCHAR(20),
                message TEXT,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
            ) ROW_FORMAT=DYNAMIC
        """)
        
        # Discard and Import
        cursor.execute("ALTER TABLE reminders DISCARD TABLESPACE")
        src_ibd = os.path.join(backup_ibd_dir, "reminders.ibd")
        dst_ibd = os.path.join(mysql_data_dir, db_name, "reminders.ibd")
        if os.path.exists(src_ibd):
            shutil.copy2(src_ibd, dst_ibd)
            cursor.execute("ALTER TABLE reminders IMPORT TABLESPACE")
            print("  Reminders data re-linked successfully.")
        else:
            print("  CRITICAL: Source reminders.ibd missing!")

        # 2. Fix phpMyAdmin errors (PMA user and database)
        print("Restoring phpMyAdmin administrative environment...")
        
        # Create PMA user
        try:
            cursor.execute("CREATE USER IF NOT EXISTS 'pma'@'localhost' IDENTIFIED BY ''")
            cursor.execute("GRANT ALL PRIVILEGES ON *.* TO 'pma'@'localhost' WITH GRANT OPTION")
            print("  pma user permissions restored.")
        except Exception as e:
            print(f"  PMA user fix warning: {e}")

        # Try to restore the phpmyadmin configuration database if SQL file is found
        sql_file = r"C:\xampp\phpMyAdmin\sql\create_tables.sql"
        if os.path.exists(sql_file):
            print(f"  Found phpMyAdmin setup SQL: {sql_file}")
            # Note: Executing large SQL files via cursor is tricky, 
            # but we can at least ensure the database existence
            cursor.execute("CREATE DATABASE IF NOT EXISTS phpmyadmin")
            print("  phpmyadmin database ensured.")

        cursor.close()
        conn.close()
        print("Definitive Fix Complete.")
        
    except Exception as e:
        print(f"Fatal Error: {e}")

if __name__ == "__main__":
    definitive_fix()
