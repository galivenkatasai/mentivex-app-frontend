import subprocess
import os
import time

def clean_rebuild_and_import():
    mysql_bin = r"C:\xampp\mysql\bin\mysql.exe"
    mysql_install_db = r"C:\xampp\mysql\bin\mysql_install_db.exe"
    mysqld = r"C:\xampp\mysql\bin\mysqld.exe"
    data_dir = r"C:\xampp\mysql\data"
    my_ini = r"C:\xampp\mysql\bin\my.ini"
    backup_sql = r"C:\Users\galiv\AndroidStudioProjects\Mentivex\mentivex_RECOVERED_UTF8.sql"
    pma_sql = r"C:\xampp\phpMyAdmin\sql\create_tables.sql"

    print("--- Nuclear Option: Clean Rebuild and SQL Import ---")
    
    # 1. Kill existing
    subprocess.run(["powershell", "-Command", "Stop-Process -Name mysqld -Force -ErrorAction SilentlyContinue"], capture_output=True)
    time.sleep(3)
    
    # 2. Wipe data
    print("Wiping data directory...")
    subprocess.run(["powershell", "-Command", f"Remove-Item -Path '{data_dir}' -Recurse -Force -ErrorAction SilentlyContinue"], capture_output=True)
    os.makedirs(data_dir, exist_ok=True)
    
    # 3. Init DB
    print("Initializing fresh system database...")
    subprocess.run([mysql_install_db, f"--datadir={data_dir}"], capture_output=True)
    
    # 4. Cleanup my.ini
    print("Cleaning my.ini...")
    with open(my_ini, 'r') as f:
        content = f.read()
    content = content.replace("innodb_force_recovery=6", "#innodb_force_recovery=6")
    content = content.replace("innodb_force_recovery=5", "#innodb_force_recovery=5")
    with open(my_ini, 'w') as f:
        f.write(content)
        
    # 5. Start MySQL
    print("Starting MySQL...")
    subprocess.Popen([mysqld, f"--defaults-file={my_ini}", "--standalone"])
    time.sleep(15)
    
    # 6. Create database and import
    print("Importing mentivex data...")
    subprocess.run([mysql_bin, "-u", "root", "-e", "CREATE DATABASE mentivex"], capture_output=True)
    
    # Use shell for redirection
    import_cmd = f'"{mysql_bin}" -u root mentivex < "{backup_sql}"'
    subprocess.run(f"cmd /c {import_cmd}", shell=True)
    
    # 7. Setup users and phpMyAdmin
    print("Setting up pma user and phpmyadmin database...")
    setup_queries = [
        "CREATE USER IF NOT EXISTS 'pma'@'localhost' IDENTIFIED BY ''",
        "GRANT ALL PRIVILEGES ON *.* TO 'pma'@'localhost' WITH GRANT OPTION",
        "FLUSH PRIVILEGES"
    ]
    for q in setup_queries:
        subprocess.run([mysql_bin, "-u", "root", "-e", q], capture_output=True)
        
    if os.path.exists(pma_sql):
        pma_cmd = f'"{mysql_bin}" -u root < "{pma_sql}"'
        subprocess.run(f"cmd /c {pma_cmd}", shell=True)
        print("  phpMyAdmin tables initialized.")
        
    # 8. Final verification
    print("Final Verification:")
    verify_queries = [
        "use mentivex; select count(*) as Users from users",
        "use mentivex; select count(*) as Reminders from reminders",
        "use mentivex; select count(*) as Roadmaps from user_roadmaps"
    ]
    for q in verify_queries:
        res = subprocess.run([mysql_bin, "-u", "root", "-e", q], capture_output=True, text=True)
        print(f"  {q}: {res.stdout.strip()}")
        
    print("Nuclear Restoration Complete.")

if __name__ == "__main__":
    clean_rebuild_and_import()
