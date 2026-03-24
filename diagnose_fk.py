import mysql.connector

def diagnose():
    conn = mysql.connector.connect(host="localhost", user="root", password="", autocommit=True)
    cursor = conn.cursor()
    
    # Check for existing FK references to users
    cursor.execute("""
        SELECT CONSTRAINT_NAME, TABLE_NAME, COLUMN_NAME, REFERENCED_TABLE_NAME, REFERENCED_COLUMN_NAME
        FROM information_schema.KEY_COLUMN_USAGE
        WHERE REFERENCED_TABLE_NAME = 'users' AND TABLE_SCHEMA = 'mentivex'
    """)
    fk_refs = cursor.fetchall()
    print("FK references to 'users':")
    for r in fk_refs:
        print(f"  {r}")
    
    # Check INNODB_SYS_FOREIGN
    try:
        cursor.execute("SELECT * FROM information_schema.INNODB_SYS_FOREIGN WHERE FOR_NAME LIKE '%mentivex%'")
        fks = cursor.fetchall()
        print("\nInnoDB foreign keys:")
        for fk in fks:
            print(f"  {fk}")
    except Exception as e:
        print(f"  Cannot query: {e}")
    
    # Try creating users with explicit charset
    print("\nTrying create with explicit charset...")
    cursor.execute("SET FOREIGN_KEY_CHECKS=0")
    cursor.execute("USE mentivex")
    try:
        cursor.execute("""CREATE TABLE IF NOT EXISTS userstest (
            id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
            email VARCHAR(255) NOT NULL
        ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4""")
        print("  'userstest' created OK - FK issue is name-specific (orphaned dict entry)")
        cursor.execute("DROP TABLE IF EXISTS userstest")
    except Exception as e:
        print(f"  Even userstest failed: {e}")
    
    cursor.close()
    conn.close()

if __name__ == "__main__":
    diagnose()
