import os

def convert_sql():
    src = r"C:\Users\galiv\AndroidStudioProjects\Mentivex\mentivex_RECOVERED_FINAL.sql"
    dst = r"C:\Users\galiv\AndroidStudioProjects\Mentivex\mentivex_RECOVERED_MASTER_UTF8.sql"
    
    print(f"Reading source: {src}")
    with open(src, "rb") as f:
        data = f.read()
    
    # Check for UTF-16 BOM
    if data.startswith(b'\xff\xfe') or data.startswith(b'\xfe\xff'):
        print("Detected UTF-16 encoding. Converting...")
        decoded = data.decode("utf-16")
    else:
        print("Standard UTF-8 or ASCII detected.")
        decoded = data.decode("utf-8", errors="ignore")
        
    print(f"Writing to: {dst} (UTF-8 No BOM)")
    with open(dst, "w", encoding="utf-8") as f:
        f.write(decoded)
    print("Conversion complete.")

if __name__ == "__main__":
    convert_sql()
