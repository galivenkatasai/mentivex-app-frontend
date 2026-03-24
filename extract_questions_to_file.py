import os
import re

layout_dir = r"c:\Users\galiv\AndroidStudioProjects\Mentivex\app\src\main\res\layout"
output_file = r"c:\Users\galiv\AndroidStudioProjects\Mentivex\questions_list.txt"

def extract_question(filename):
    filepath = os.path.join(layout_dir, filename)
    with open(filepath, 'r', encoding='utf-8') as f:
        content = f.read()
    
    match = re.search(r'android:id="@+id/tvQuestion".*?android:text="([^"]+)"', content, re.DOTALL)
    if not match:
        match = re.search(r'android:text="([^"]+)"\s+android:id="@+id/tvQuestion"', content, re.DOTALL)
    
    if match:
        return match.group(1)
    
    lines = content.split('\n')
    found_id = False
    for line in lines:
        if 'android:id="@+id/tvQuestion"' in line:
            found_id = True
        if found_id and 'android:text="' in line:
            return line.split('android:text="')[1].split('"')[0]
            
    return "Question not found"

flows = {
    "Startup": [f"activity_startup_question{i}.xml" for i in range(1, 11)],
    "Twelfth": [f"activity_twelfth_question{i}.xml" for i in range(1, 11)], 
    "UG": [f"activity_ug_question{i}.xml" for i in range(1, 11)]
}

with open(output_file, 'w', encoding='utf-8') as out:
    for flow, files in flows.items():
        out.write(f"--- {flow} ---\n")
        for f in files:
            out.write(f"{f}: {extract_question(f)}\n")

print(f"Questions written to {output_file}")
