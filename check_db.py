import mysql.connector

try:
    conn = mysql.connector.connect(
        host="localhost",
        user="root",
        password="",
        database="mentivex"
    )
    cursor = conn.cursor()
    cursor.execute("DESCRIBE responses_mentor")
    for column in cursor:
        print(column)
    cursor.close()
    conn.close()
except Exception as e:
    print(e)
