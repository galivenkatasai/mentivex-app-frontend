import os
import xml.etree.ElementTree as ET

res_dir = 'app/src/main/res/layout'
files = sorted([f for f in os.listdir(res_dir) if 'activity_' in f and 'question' in f and '.xml' in f])

flows = {
    'Twelfth': [],
    'UG': [],
    'Startup': []
}

def clean_ns(tag):
    if '}' in tag:
        return tag.split('}')[1]
    return tag

def find_text_recursively(element, text_elements):
    tag = clean_ns(element.tag)
    android_ns = '{http://schemas.android.com/apk/res/android}'
    
    # Check for text attribute
    text = element.get(android_ns + 'text')
    eid = element.get(android_ns + 'id')
    
    if eid:
        eid = eid.replace('@+id/', '')

    if tag == 'TextView' and eid == 'tvQuestion' and text:
        text_elements['question'] = text
    elif tag == 'RadioButton' and text:
        text_elements['options'].append(f"(Radio) {text}")
    elif tag == 'CheckBox' and text:
        text_elements['options'].append(f"(Check) {text}")
    elif tag == 'EditText':
        hint = element.get(android_ns + 'hint')
        if hint:
            text_elements['options'].append(f"[Input: {hint}]")
        else:
            text_elements['options'].append(f"[Input]")
            
    for child in element:
        find_text_recursively(child, text_elements)

with open('flow_output.txt', 'w') as f:
    f.write("# Questionnaire Flow Extracted\n\n")

    for flow_name in flows.keys():
        f.write(f"## {flow_name} Flow\n")
        flow_files = sorted([file for file in files if flow_name.lower() in file.lower()])
        
        # Smart sort to handle 1, 2, ..., 10 correctly
        # Extract number from filename
        def get_num(s):
            import re
            m = re.search(r'([0-9]+)', s)
            return int(m.group(1)) if m else 0
            
        flow_files.sort(key=get_num)

        for i, xml_file in enumerate(flow_files):
            try:
                tree = ET.parse(os.path.join(res_dir, xml_file))
                root = tree.getroot()
                
                data = {'question': 'Unknown Question', 'options': []}
                text_elements = {'question': None, 'options': []}
                find_text_recursively(root, text_elements)
                
                q_text = text_elements['question'] if text_elements['question'] else "Unknown Question"
                opts = "\n   - ".join(text_elements['options'])
                
                f.write(f"{i+1}. **{q_text}**\n   - {opts}\n\n")
            except Exception as e:
                f.write(f"{i+1}. **Error parsing {xml_file}: {str(e)}**\n\n")
