import mysql.connector

def create_reminders():
    print("=== Re-creating reminders table without strict FK ===")
    conn = mysql.connector.connect(host="localhost", user="root", password="", autocommit=True)
    cursor = conn.cursor()
    cursor.execute("USE mentivex")

    cursor.execute("""CREATE TABLE `reminders` (
        `id` int AUTO_INCREMENT PRIMARY KEY,
        `mentor_email` varchar(255) NOT NULL,
        `reminder_time` varchar(20),
        `reminder_date` varchar(20),
        `message` text,
        `created_at` timestamp DEFAULT current_timestamp()
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4""")
    
    cursor.execute("SELECT COUNT(*) FROM reminders")
    print(f"  reminders created successfully! {cursor.fetchone()[0]} rows.")

    cursor.close()
    conn.close()
    print("=== COMPLETE ===")

if __name__ == "__main__":
    create_reminders()
