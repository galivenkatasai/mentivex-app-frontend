import os

def convert_final_sql():
    src = r"C:\Users\galiv\AndroidStudioProjects\Mentivex\mentivex_RECOVERED_FINAL.sql"
    dst = r"C:\Users\galiv\AndroidStudioProjects\Mentivex\mentivex_MASTER_RESTORE_2MB.sql"
    
    print(f"Reading source: {src} ({os.path.getsize(src)} bytes)")
    with open(src, "rb") as f:
        data = f.read()
    
    # Try UTF-16 first (as MariaDB dumps on Windows often are)
    try:
        if data.startswith(b'\xff\xfe') or data.startswith(b'\xfe\xff'):
            print("Detected UTF-16 BOM. Decoding...")
            decoded = data.decode("utf-16")
        else:
            decoded = data.decode("utf-8")
            print("Decoded as UTF-8.")
    except Exception as e:
        print(f"Decoding failed: {e}. Trying latin-1 fallback...")
        decoded = data.decode("latin-1")
        
    print(f"Writing to: {dst}")
    with open(dst, "w", encoding="utf-8") as f:
        f.write(decoded)
    print(f"Conversion complete. Final size: {os.path.getsize(dst)} bytes")

if __name__ == "__main__":
    convert_final_sql()
