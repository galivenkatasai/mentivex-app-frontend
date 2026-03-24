import sys
sys.path.append(r'C:\Mentivex_backend')
from config import get_db_connection

conn = get_db_connection()
c = conn.cursor()
try:
    c.execute('ALTER TABLE chat_messages ADD COLUMN is_read BOOLEAN DEFAULT False;')
    conn.commit()
    print("Successfully added is_read column")
except Exception as e:
    print(f"Error: {e}")
finally:
    c.close()
    conn.close()
