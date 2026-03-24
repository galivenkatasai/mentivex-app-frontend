import mysql.connector

def get_db_connection():
    connection = mysql.connector.connect(
        host="localhost",
        user="root",
        password="",
        database="mentivex"
    )
    return connection

# Configure your Gemini API Key here
GEMINI_API_KEY = "AIzaSyA78mp3YP4FNNW9vhN9IUESCyIyt9ZDTdY"
