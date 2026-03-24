import subprocess
import os

def robust_import():
    mysql_bin = r"C:\xampp\mysql\bin\mysql.exe"
    db_name = "mentivex"
    sql_file = r"C:\Users\galiv\AndroidStudioProjects\Mentivex\mentivex_RECOVERED_MASTER_UTF8.sql"
    
    print(f"--- Robust SQL Import into {db_name} ---")
    
    if not os.path.exists(sql_file):
        print(f"Error: {sql_file} missing!")
        return

    # Ensure DB exists
    subprocess.run([mysql_bin, "-u", "root", "-e", f"CREATE DATABASE IF NOT EXISTS {db_name}"])

    print(f"Importing {sql_file}...")
    try:
        with open(sql_file, "r", encoding="utf-8") as f:
            proc = subprocess.Popen(
                [mysql_bin, "-u", "root", "--default-character-set=utf8", "--binary-mode", db_name],
                stdin=f,
                stdout=subprocess.PIPE,
                stderr=subprocess.PIPE,
                text=True
            )
            stdout, stderr = proc.communicate()
            
            if proc.returncode == 0:
                print("Import successful!")
            else:
                print(f"Import failed (Return Code {proc.returncode})")
                print(f"Error: {stderr}")
    except Exception as e:
        print(f"Fatal Python Error during import: {e}")

    # Verify
    print("\nVerifying row counts...")
    queries = [
        "select count(*) from users;",
        "select count(*) from reminders;",
        "select count(*) from user_roadmaps;"
    ]
    for q in queries:
        res = subprocess.run([mysql_bin, "-u", "root", "-e", f"use {db_name}; {q}"], capture_output=True, text=True)
        print(f"  {q}: {res.stdout.strip()}")

if __name__ == "__main__":
    robust_import()
