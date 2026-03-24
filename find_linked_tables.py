
from config import get_db_connection

def find_all_fks():
    conn = get_db_connection()
    c = conn.cursor(dictionary=True)
    
    print("--- Foreign Keys referencing users(email) ---")
    query = """
        SELECT 
            TABLE_NAME, 
            COLUMN_NAME, 
            CONSTRAINT_NAME, 
            REFERENCED_TABLE_NAME, 
            REFERENCED_COLUMN_NAME 
        FROM 
            INFORMATION_SCHEMA.KEY_COLUMN_USAGE 
        WHERE 
            REFERENCED_TABLE_SCHEMA = 'mentivex' 
            AND REFERENCED_TABLE_NAME = 'users' 
            AND REFERENCED_COLUMN_NAME = 'email'
    """
    c.execute(query)
    fks = c.fetchall()
    for fk in fks:
        print(f"Table: {fk['TABLE_NAME']}, Col: {fk['COLUMN_NAME']}, Constraint: {fk['CONSTRAINT_NAME']}")
        
    print("\n--- Tables with 'email' column (even if no FK) ---")
    query = """
        SELECT TABLE_NAME, COLUMN_NAME 
        FROM INFORMATION_SCHEMA.COLUMNS 
        WHERE TABLE_SCHEMA = 'mentivex' AND COLUMN_NAME = 'email'
    """
    c.execute(query)
    cols = c.fetchall()
    for col in cols:
        print(f"Table: {col['TABLE_NAME']}")

    c.close()
    conn.close()

if __name__ == "__main__":
    find_all_fks()
