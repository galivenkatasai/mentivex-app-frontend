import mysql.connector
import json
import os

def extract_all_data():
    db_name = "mentivex"
    out_dir = r"C:\Users\galiv\AndroidStudioProjects\Mentivex\recovery_json"
    if not os.path.exists(out_dir):
        os.makedirs(out_dir)
        
    try:
        conn = mysql.connector.connect(host="localhost", user="root", password="", port=3306, autocommit=True, buffered=True)
        cursor = conn.cursor(dictionary=True)
        cursor.execute(f"USE {db_name}")
        
        # Get all tables in the database
        cursor.execute("SHOW TABLES")
        tables = [next(iter(row.values())) for row in cursor.fetchall()]
        print(f"Found tables: {tables}")
        
        for table in tables:
            print(f"Extracting {table}...")
            try:
                cursor.execute(f"SELECT * FROM `{table}`")
                data = cursor.fetchall()
                with open(os.path.join(out_dir, f"{table}.json"), 'w', encoding='utf-8') as f:
                    json.dump(data, f, default=str)
                print(f"  Saved {len(data)} rows.")
            except Exception as e:
                print(f"  FAILED extracting {table}: {e}")

        cursor.close()
        conn.close()
        print(f"Extraction complete. Files in {out_dir}")
    except Exception as e:
        print(f"Fatal Extraction Error: {e}")

if __name__ == "__main__":
    extract_all_data()
