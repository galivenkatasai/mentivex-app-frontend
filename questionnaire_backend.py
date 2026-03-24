from flask import Blueprint, request, jsonify
from config import get_db_connection, GEMINI_API_KEY
import json
from google import genai

# Configure Gemini
client = genai.Client(api_key=GEMINI_API_KEY)

# Define the Blueprint
questionnaire_bp = Blueprint('questionnaire', __name__)

def parse_review_for_prompt(role, review_data):
    """Converts the raw JSON review data into a readable text format for Gemini context."""
    context = f"User Role: {role.title()}\\n\\nUser Questionnaire Responses:\\n\\n"
    if isinstance(review_data, str):
        try:
            review_data = json.loads(review_data)
        except:
            pass

    if isinstance(review_data, list):
        for item in review_data:
            q = item.get('question', '')
            a = item.get('answer', '')
            context += f"{q}: {a}\\n"
    return context

def generate_ai_roadmap(role, review_data):
    """Calls Gemini API to generate the exact roadmap structure."""
    
    # 1. Format the Context
    context_text = parse_review_for_prompt(role, review_data)
    
    # 2. Build the System Instruction / Prompt
    prompt = f"""
You are an expert career and business guidance AI.
Generate a highly detailed and actionable 4-phase roadmap tailored to the following user profile:

{context_text}

### ROADMAP RULES AND CONSTRAINTS:
1. You MUST generate EXACTLY 4 phases.
2. For 12th students, the phases must guide them through: career exploration, choosing higher education, skill building, exam preparation, and career readiness.
3. For UG graduates, the phases must guide them through: skill development, portfolio building, internships, job preparation, and career launch.
4. For startup founders, the phases must guide them through: idea validation, market research, MVP building, launch strategy, and business growth.
5. `objectives`: Must be a list of exactly 3 DETAILED explanations (NOT short bullet points). Describe WHY and HOW for each objective.
6. `skills`: Must be a list of 2 to 4 key skills to acquire during that phase.
7. `tasks`: Must be a list of exactly 4 actionable tasks. 
    - `title`: An actionable step (e.g., "Research top aviation colleges in India", "Build first prototype of product").
    - `deadline`: Must be a relative timeframe (e.g., "Day 3", "Week 2", "Month 1").
    - `priority`: Must be exactly "HIGH", "MEDIUM", or "LOW".
    - `isCompleted`: Must always be false.
8. `isExpanded`: Must always be false.
9. `roadmap_meta`: Provide summarized insights based on their profile. Include `education_info`, `timeline_info`, `skill_level_info`, `commitment_info`, a personalized `ai_insight`, and summarize their main `goal_text` and `interest_text` based on their answers.

### EXACT JSON OUTPUT FORMAT REQUIRED:
Return a JSON string strictly matching this exact schema:

{{
 "phases":[
   {{
     "number":1,
     "title":"",
     "duration":"",
     "description":"",
     "objectives":[
       "",
       "",
       ""
     ],
     "skills":[
       "",
       ""
     ],
     "tasks":[
       {{
         "title":"",
         "deadline":"",
         "priority":"HIGH",
         "isCompleted":false
       }}
     ],
     "deliverable":"",
     "isExpanded":false
   }}
 ],
 "roadmap_meta":{{
   "education_info":"",
   "timeline_info":"",
   "skill_level_info":"",
   "commitment_info":"",
   "ai_insight":"",
   "goal_text":"",
   "interest_text":""
 }}
}}
"""

    try:
        response = client.models.generate_content(
            model='gemini-2.5-flash',
            contents=prompt,
            config={
                'response_mime_type': 'application/json',
            }
        )
        text_response = response.text.strip()
        
        # Robust JSON extraction: Find the first '{' and last '}'
        start_idx = text_response.find('{')
        end_idx = text_response.rfind('}')
        
        if start_idx != -1 and end_idx != -1:
            json_str = text_response[start_idx:end_idx + 1]
            return json.loads(json_str)
        else:
            # Fallback to existing logic if braces not found (though unlikely for valid JSON)
            if text_response.startswith('```json'):
                text_response = text_response[7:]
            if text_response.startswith('```'):
                text_response = text_response[3:]
            if text_response.endswith('```'):
                text_response = text_response[:-3]
            return json.loads(text_response.strip())
    except Exception as e:
        print(f"Gemini API Error: {{e}}")
        raise e

# Mock/Rule-based Roadmap Generator (Keep for Fallback if needed, but not used actively)

def generate_roadmap(role, answers=None):
    # This provides a hardcoded roadmap if AI fails or answers are too few
    roadmap = {
        "phases": [],
        "roadmap_meta": {
            "education_info": "Generic Education",
            "timeline_info": "3-6 Months",
            "skill_level_info": "Beginner",
            "commitment_info": "10-15 hours/week",
            "ai_insight": "This roadmap is designed to build your foundation and guide you towards mastery.",
            "goal_text": "Not Set",
            "interest_text": "Not Set"
        }
    }
    
    goal_text = "Not Set"
    interest_text = "Not Set"
    
    if answers and len(answers) >= 4:
        role_clean = role.lower()
        if '12th' in role_clean or 'twelfth' in role_clean:
            goal_text = answers[2] if len(answers) > 2 else "Explore Options"
            interest_text = answers[3] if len(answers) > 3 else "General Science"
        elif 'ug' in role_clean:
            goal_text = answers[2] if len(answers) > 2 else "Get a Job"
            interest_text = answers[3] if len(answers) > 3 else "Software"
        elif 'business' in role_clean or 'startup' in role_clean:
            goal_text = answers[0] if len(answers) > 0 else "Start a Business"
            interest_text = answers[2] if len(answers) > 2 else "Technology"
        else:
            # Generic fallback if role is unknown
            goal_text = answers[0] if answers else "Career Development"
            interest_text = "General"

    roadmap["roadmap_meta"]["goal_text"] = goal_text
    roadmap["roadmap_meta"]["interest_text"] = interest_text
    
    # Role-based phase titles matching Android
    role_clean = role.lower()
    if '12th' in role_clean or 'twelfth' in role_clean:
        titles = ["Career Exploration", "Skill & Academic Preparation", "Competitive Readiness", "Career Entry"]
    elif 'ug' in role_clean or 'graduate' in role_clean:
        titles = ["Goal Clarification", "Skill Development", "Practical Experience", "Career Launch"]
    elif 'business' in role_clean or 'startup' in role_clean:
        titles = ["Idea & Market Research", "Planning & Validation", "Launch & Operations", "Growth & Expansion"]
    else:
        titles = ["Foundation", "Skill Development", "Implementation", "Mastery & Growth"]

    phases = [
        {
            "number": 1,
            "title": titles[0],
            "duration": "2 Weeks",
            "description": "Building the core concepts and understanding the basics.",
            "objectives": ["Understand key terminologies", "Setup environment", "Explore basic resources"],
            "skills": ["Basics", "Setup"],
            "tasks": [
                {"title": "Watch Intro Course", "deadline": "Day 3", "priority": "HIGH", "isCompleted": False},
                {"title": "Read Documentation", "deadline": "Day 5", "priority": "MEDIUM", "isCompleted": False},
                {"title": "Setup Dev Environment", "deadline": "Day 7", "priority": "HIGH", "isCompleted": False},
                {"title": "Run Hello World", "deadline": "Day 10", "priority": "MEDIUM", "isCompleted": False}
            ],
            "deliverable": "Basic Understanding",
            "isExpanded": False
        },
        {
            "number": 2,
            "title": titles[1],
            "duration": "4 Weeks",
            "description": "Deep diving into specific skills and hands-on practice.",
            "objectives": ["Learn Core Tools", "Complete Tutorials", "Small Practice Projects"],
            "skills": ["Intermediate Skills", "Tools"],
            "tasks": [
                {"title": "Complete Module 1", "deadline": "Week 2", "priority": "HIGH", "isCompleted": False},
                {"title": "Practice Exercises", "deadline": "Week 3", "priority": "MEDIUM", "isCompleted": False},
                {"title": "Build Mini Tool", "deadline": "Week 4", "priority": "HIGH", "isCompleted": False},
                {"title": "Code Review", "deadline": "Week 4", "priority": "LOW", "isCompleted": False}
            ],
            "deliverable": "Mini Project",
            "isExpanded": False
        },
        {
            "number": 3,
            "title": titles[2],
            "duration": "6 Weeks",
            "description": "Applying knowledge to build real-world applications.",
            "objectives": ["Build a Capstone Project", "Integrate APIs", "Optimize Performance"],
            "skills": ["Advanced Implementation", "Debug"],
            "tasks": [
                {"title": "Project Planning", "deadline": "Week 5", "priority": "HIGH", "isCompleted": False},
                {"title": "Core Features Dev", "deadline": "Week 7", "priority": "HIGH", "isCompleted": False},
                {"title": "UI Integration", "deadline": "Week 9", "priority": "MEDIUM", "isCompleted": False},
                {"title": "Testing & Fixes", "deadline": "Week 10", "priority": "HIGH", "isCompleted": False}
            ],
            "deliverable": "Functional Application",
            "isExpanded": False
        },
        {
            "number": 4,
            "title": titles[3],
            "duration": "Ongoing",
            "description": "Refining skills, networking, and preparing for career/launch.",
            "objectives": ["Refine Portfolio", "Apply for Opportunities", "Network"],
            "skills": ["Soft Skills", "Presentation"],
            "tasks": [
                {"title": "Update Resume", "deadline": "Week 11", "priority": "HIGH", "isCompleted": False},
                {"title": "Build Portfolio Site", "deadline": "Week 12", "priority": "HIGH", "isCompleted": False},
                {"title": "Mock Interviews", "deadline": "Week 13", "priority": "MEDIUM", "isCompleted": False},
                {"title": "Apply to Jobs/Launch", "deadline": "Week 14", "priority": "HIGH", "isCompleted": False}
            ],
            "deliverable": "Career Ready",
            "isExpanded": False
        }
    ]
    
    roadmap["phases"] = phases
    return roadmap

# Define the Blueprint
questionnaire_bp = Blueprint('questionnaire', __name__)

def create_questionnaire_tables():
    conn = get_db_connection()
    c = conn.cursor()
    
    # Table for 12th Grade Reponses
    c.execute('''
        CREATE TABLE IF NOT EXISTS responses_12th (
            id INT AUTO_INCREMENT PRIMARY KEY,
            email VARCHAR(255) NOT NULL,
            q1 TEXT, q2 TEXT, q3 TEXT, q4 TEXT, q5 TEXT,
            q6 TEXT, q7 TEXT, q8 TEXT, q9 TEXT, q10 TEXT,
            created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
            FOREIGN KEY (email) REFERENCES users (email)
        )
    ''')

    # Table for UG Reponses
    c.execute('''
        CREATE TABLE IF NOT EXISTS responses_ug (
            id INT AUTO_INCREMENT PRIMARY KEY,
            email VARCHAR(255) NOT NULL,
            q1 TEXT, q2 TEXT, q3 TEXT, q4 TEXT, q5 TEXT,
            q6 TEXT, q7 TEXT, q8 TEXT, q9 TEXT, q10 TEXT,
            created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
            FOREIGN KEY (email) REFERENCES users (email)
        )
    ''')

    # Table for Startup Reponses
    c.execute('''
        CREATE TABLE IF NOT EXISTS responses_startup (
            id INT AUTO_INCREMENT PRIMARY KEY,
            email VARCHAR(255) NOT NULL,
            q1 TEXT, q2 TEXT, q3 TEXT, q4 TEXT, q5 TEXT,
            q6 TEXT, q7 TEXT, q8 TEXT, q9 TEXT, q10 TEXT,
            created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
            FOREIGN KEY (email) REFERENCES users (email)
        )
    ''')

    # Table for User Roadmaps
    c.execute('''
        CREATE TABLE IF NOT EXISTS user_roadmaps (
            id INT AUTO_INCREMENT PRIMARY KEY,
            email VARCHAR(255) NOT NULL,
            roadmap_json LONGTEXT,
            created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
            FOREIGN KEY (email) REFERENCES users (email)
        )
    ''')
    
    # Table for Mentor Responses
    c.execute('''
        CREATE TABLE IF NOT EXISTS responses_mentor (
            id INT AUTO_INCREMENT PRIMARY KEY,
            email VARCHAR(255) NOT NULL,
            q1 TEXT, q2 TEXT, q3 TEXT, q4 TEXT, q5 TEXT,
            created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
            UNIQUE (email),
            FOREIGN KEY (email) REFERENCES users (email)
        )
    ''')

    # Table for User Reviews (Unified) - Unique per email/role to allow replacement
    c.execute('''
        CREATE TABLE IF NOT EXISTS user_reviews (
            id INT AUTO_INCREMENT PRIMARY KEY,
            email VARCHAR(255) NOT NULL,
            role VARCHAR(50) NOT NULL,
            review_data LONGTEXT,
            created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
            UNIQUE KEY (email, role),
            FOREIGN KEY (email) REFERENCES users (email)
        )
    ''')
    
    # Table for Mentor Requests
    c.execute('''
        CREATE TABLE IF NOT EXISTS mentor_requests (
            id INT AUTO_INCREMENT PRIMARY KEY,
            student_email VARCHAR(255) NOT NULL,
            mentor_email VARCHAR(255) NOT NULL,
            status VARCHAR(50) DEFAULT 'PENDING',
            created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
            FOREIGN KEY (student_email) REFERENCES users (email),
            FOREIGN KEY (mentor_email) REFERENCES users (email)
        )
    ''')

    # Table for Chat Messages
    c.execute('''
        CREATE TABLE IF NOT EXISTS chat_messages (
            id INT AUTO_INCREMENT PRIMARY KEY,
            request_id INT NOT NULL,
            sender_email VARCHAR(255) NOT NULL,
            receiver_email VARCHAR(255) NOT NULL,
            message TEXT NOT NULL,
            created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
            is_read BOOLEAN DEFAULT FALSE,
            msg_type VARCHAR(50) DEFAULT 'text',
            FOREIGN KEY (request_id) REFERENCES mentor_requests (id),
            FOREIGN KEY (sender_email) REFERENCES users (email),
            FOREIGN KEY (receiver_email) REFERENCES users (email)
        )
    ''')
    try:
        c.execute("SHOW COLUMNS FROM chat_messages LIKE 'msg_type'")
        if not c.fetchone():
            c.execute("ALTER TABLE chat_messages ADD COLUMN msg_type VARCHAR(50) DEFAULT 'text'")
            
        c.execute("SHOW COLUMNS FROM chat_messages LIKE 'file_name'")
        if not c.fetchone():
            c.execute("ALTER TABLE chat_messages ADD COLUMN file_name TEXT")
            
        c.execute("SHOW COLUMNS FROM chat_messages LIKE 'file_path'")
        if not c.fetchone():
            c.execute("ALTER TABLE chat_messages ADD COLUMN file_path TEXT")
    except Exception as e:
        print(f"Error migrating chat_messages: {e}")
    
    # Table for Reminders
    c.execute('''
        CREATE TABLE IF NOT EXISTS reminders (
            id INT AUTO_INCREMENT PRIMARY KEY,
            mentor_email VARCHAR(255) NOT NULL,
            reminder_time VARCHAR(20),
            reminder_date VARCHAR(20),
            message TEXT,
            created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
            FOREIGN KEY (mentor_email) REFERENCES users (email)
        )
    ''')
    
    conn.commit()
    c.close()
    conn.close()

# Call this once to create tables when this module is imported
try:
    create_questionnaire_tables()
except Exception as e:
    print(f"Error creating tables: {e}")

# --- Routes ---

@questionnaire_bp.route('/get-roadmap', methods=['GET'])
def get_roadmap():
    email = request.args.get('email')
    if not email:
        return jsonify({'error': 'Email is required'}), 400

    conn = get_db_connection()
    c = conn.cursor()
    try:
        # Fetch the latest roadmap for this email
        c.execute('SELECT roadmap_json FROM user_roadmaps WHERE email = %s ORDER BY created_at DESC LIMIT 1', (email,))
        row = c.fetchone()
        
        if row and row[0]:
            try:
                roadmap_data = json.loads(row[0])
            except:
                roadmap_data = row[0] 
            return jsonify({'roadmap': roadmap_data}), 200
        else:
            return jsonify({'error': 'No roadmap found'}), 404
    except Exception as e:
        print(f"Error fetching roadmap: {e}")
        return jsonify({'error': str(e)}), 500
    finally:
        c.close()
        conn.close()

@questionnaire_bp.route('/generate-roadmap', methods=['POST'])
def generate_roadmap_endpoint():
    data = request.get_json()
    if not data or not data.get('email'):
        return jsonify({"error": "Email is required in JSON payload"}), 400

    email = data.get('email')
    
    conn = get_db_connection()
    c = conn.cursor(dictionary=True)
    try:
        # Step 2: Check if roadmap already exists in user_roadmaps table
        c.execute('SELECT roadmap_json FROM user_roadmaps WHERE email = %s ORDER BY created_at DESC LIMIT 1', (email,))
        existing_roadmap_row = c.fetchone()
        
        if existing_roadmap_row and existing_roadmap_row['roadmap_json']:
            # Return existing roadmap without calling Gemini
            try:
                roadmap_data = json.loads(existing_roadmap_row['roadmap_json'])
            except:
                roadmap_data = existing_roadmap_row['roadmap_json']
                
            return jsonify({
                "status": "success",
                "message": "Returned existing roadmap",
                "roadmap": roadmap_data
            }), 200

        # Step 3: If roadmap does not exist, fetch review_json from user_reviews table
        c.execute('SELECT role, review_data FROM user_reviews WHERE email = %s ORDER BY created_at DESC LIMIT 1', (email,))
        review_row = c.fetchone()
        
        if not review_row or not review_row['review_data']:
             return jsonify({
                 "status": "error",
                 "error": "No questionnaire responses found for this user. Cannot generate roadmap."
             }), 404
             
        role = review_row['role']
        review_data = review_row['review_data']
        
        # Try to generate the roadmap using Gemini API
        try:
            roadmap_json = generate_ai_roadmap(role, review_data)
        except Exception as api_err:
            print(f"Gemini API Failed, using hardcoded fallback: {api_err}")
            # Fallback to hardcoded logic
            try:
                # Load review_data to get answers list
                review_list = json.loads(review_data)
                answers_only = [item['answer'] for item in review_list]
                roadmap_json = generate_roadmap(role, answers_only)
            except Exception as fallback_err:
                print(f"Fallback also failed: {fallback_err}")
                raise fallback_err
        
        # Step 7: Store the roadmap JSON in user_roadmaps table
        roadmap_str = json.dumps(roadmap_json)
        c.execute('INSERT INTO user_roadmaps (email, roadmap_json) VALUES (%s, %s)', (email, roadmap_str))
        conn.commit()
        
        # Step 8: Return roadmap JSON as API response
        return jsonify({
            "status": "success",
            "roadmap": roadmap_json
        }), 200

    except Exception as e:
        print(f"Error generating roadmap: {e}")
        return jsonify({"status": "error", "error": str(e)}), 500
    finally:
        c.close()
        conn.close()

def save_review(email, role, questions, answers):
    try:
        conn = get_db_connection()
        c = conn.cursor()
        
        # Construct review data as list of objects
        review_data = []
        for q, a in zip(questions, answers):
            review_data.append({'question': q, 'answer': a})
            
        review_json = json.dumps(review_data)
        
        # Use REPLACE for review data to handle updates cleanly
        c.execute('''
            INSERT INTO user_reviews (email, role, review_data) 
            VALUES (%s, %s, %s)
            ON DUPLICATE KEY UPDATE review_data = VALUES(review_data), created_at = CURRENT_TIMESTAMP
        ''', (email, role, review_json))
        
        # Clear out existing roadmaps so the new goal forces an AI generation
        c.execute('DELETE FROM user_roadmaps WHERE email = %s', (email,))
        c.execute('DELETE FROM roadmaps WHERE email = %s', (email,))
        
        # CLEAR ALL HISTORICAL RESPONSES FOR TRUE FRESH START
        c.execute('DELETE FROM responses_12th WHERE email = %s', (email,))
        c.execute('DELETE FROM responses_ug WHERE email = %s', (email,))
        c.execute('DELETE FROM responses_startup WHERE email = %s', (email,))
        c.execute('DELETE FROM responses_mentor WHERE email = %s', (email,))
        
        # Clear connections/requests/chats/reminders for ALL roles to ensure clean sync
        c.execute('DELETE FROM mentor_requests WHERE mentor_email = %s OR student_email = %s', (email, email))
        c.execute('DELETE FROM chat_messages WHERE sender_email = %s OR receiver_email = %s', (email, email))
        c.execute('DELETE FROM reminders WHERE email = %s', (email,))
        
        conn.commit()
        c.close()
        conn.close()
    except Exception as e:
        print(f"Error saving review: {e}")

@questionnaire_bp.route('/submit-12th', methods=['POST'])
def submit_12th():
    data = request.json
    email = data.get('email')
    answers = data.get('answers')
    questions = data.get('questions', []) 
    
    if not email or not answers or len(answers) != 10:
        return jsonify({'error': 'Invalid data'}), 400

    if questions:
        save_review(email, '12th', questions, answers)

    conn = get_db_connection()
    c = conn.cursor()
    try:
        c.execute('''
            INSERT INTO responses_12th (email, q1, q2, q3, q4, q5, q6, q7, q8, q9, q10)
            VALUES (%s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s)
        ''', (email, *answers))
        conn.commit()
        
        return jsonify({
            'message': '12th grade responses saved successfully', 
            'roadmap': roadmap 
        }), 201

    except Exception as e:
        print(f"ERROR: {e}")
        return jsonify({'error': str(e)}), 500
    finally:
        c.close()
        conn.close()

@questionnaire_bp.route('/submit-ug', methods=['POST'])
def submit_ug():
    data = request.json
    email = data.get('email')
    answers = data.get('answers')
    questions = data.get('questions', [])
    
    if not email or not answers or len(answers) != 10:
        return jsonify({'error': 'Invalid data'}), 400

    if questions:
        save_review(email, 'ug', questions, answers)

    conn = get_db_connection()
    c = conn.cursor()
    try:
        c.execute('''
            INSERT INTO responses_ug (email, q1, q2, q3, q4, q5, q6, q7, q8, q9, q10)
            VALUES (%s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s)
        ''', (email, *answers))
        conn.commit()
            
        return jsonify({'message': 'UG responses saved successfully', 'roadmap': roadmap}), 201

    except Exception as e:
        print(f"ERROR: {e}")
        return jsonify({'error': str(e)}), 500
    finally:
        c.close()
        conn.close()

@questionnaire_bp.route('/submit-startup', methods=['POST'])
def submit_startup():
    data = request.json
    email = data.get('email')
    answers = data.get('answers')
    questions = data.get('questions', [])
    
    if not email or not answers or len(answers) != 10:
        return jsonify({'error': 'Invalid data'}), 400

    if questions:
        save_review(email, 'startup', questions, answers)

    conn = get_db_connection()
    c = conn.cursor()
    try:
        c.execute('''
            INSERT INTO responses_startup (email, q1, q2, q3, q4, q5, q6, q7, q8, q9, q10)
            VALUES (%s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s)
        ''', (email, *answers))
        conn.commit()
            
        return jsonify({'message': 'Startup responses saved successfully', 'roadmap': roadmap}), 201

    except Exception as e:
        print(f"ERROR: {e}")
        return jsonify({'error': str(e)}), 500
    finally:
        c.close()
        conn.close()

@questionnaire_bp.route('/submit-mentor', methods=['POST'])
def submit_mentor():
    data = request.json
    email = data.get('email')
    answers = data.get('answers')
    questions = data.get('questions', [])
    
    if not email or not answers or len(answers) != 5:
        return jsonify({'error': 'Invalid data'}), 400

    if questions:
        save_review(email, 'mentor', questions, answers)

    conn = get_db_connection()
    c = conn.cursor()
    try:
        c.execute('''
            INSERT INTO responses_mentor (email, q1, q2, q3, q4, q5)
            VALUES (%s, %s, %s, %s, %s, %s)
        ''', (email, *answers))
        conn.commit()
            
        return jsonify({'message': 'Mentor responses saved successfully'}), 201

    except Exception as e:
        import traceback
        error_msg = traceback.format_exc()
        print(f"ERROR in submit_mentor: {error_msg}")
        return jsonify({'error': str(e), 'traceback': error_msg}), 500
    finally:
        c.close()
        conn.close()

@questionnaire_bp.route('/submit-responses', methods=['POST'])
def submit_responses():
    data = request.json
    email = data.get('email')
    responses = data.get('responses')
    role = data.get('role', 'ug')
    questions = data.get('questions', [])
    
    if not email or not responses:
        return jsonify({'error': 'Email and responses are required'}), 400

    if questions:
        save_review(email, role, questions, responses)

    role_clean = (role or "").lower().strip()
    table = None
    if "12th" in role_clean or "twelfth" in role_clean or "student" in role_clean:
        table = "responses_12th"
    elif "ug" in role_clean or "graduate" in role_clean:
        table = "responses_ug"
    elif "startup" in role_clean or "founder" in role_clean or "business" in role_clean:
        table = "responses_startup"
    elif "mentor" in role_clean:
        table = "responses_mentor"
    
    if not table:
        return jsonify({'error': 'Invalid role'}), 400

    conn = get_db_connection()
    c = conn.cursor()
    try:
        # Construct dynamic SQL depending on number of responses
        placeholders = ", ".join(["%s"] * len(responses))
        columns = ", ".join([f"q{i+1}" for i in range(len(responses))])
        
        query = f"""
            INSERT INTO {table} (email, {columns}) 
            VALUES (%s, {placeholders})
        """
        
        c.execute(query, (email, *responses))
        conn.commit()
        
        # Save review data for web review page
        if questions:
            save_review(email, role, questions, responses)
        
        return jsonify({'status': 'success', 'message': f'{role} responses saved successfully'}), 201
    except Exception as e:
        print(f"Error in submit-responses: {e}")
        return jsonify({'error': str(e)}), 500
    finally:
        c.close()
        conn.close()

@questionnaire_bp.route('/update-roadmap-progress', methods=['POST'])
def update_roadmap_progress():
    data = request.json
    email = data.get('email')
    roadmap_json = data.get('roadmap') 

    if not email or not roadmap_json:
        return jsonify({'error': 'Email and roadmap data are required'}), 400

    conn = get_db_connection()
    c = conn.cursor()
    try:
        # We want to Update the LATEST roadmap for this user, OR insert if none exists.
        # But for "progress" updates, we typically want to update the existing record 
        # to avoid cluttering the DB with a new row for every checkbox click.
        # However, our table structure is append-only log style (which is good for history).
        # But the User Request implies "persistence" which usually means the "current state".
        
        # Strategy: Insert a NEW record with the updated state. 
        # `get_roadmap` fetches "ORDER BY created_at DESC LIMIT 1", so this works perfect.
        
        # Ensure roadmap_json is a string
        if isinstance(roadmap_json, dict) or isinstance(roadmap_json, list):
            roadmap_str = json.dumps(roadmap_json)
        else:
            roadmap_str = roadmap_json

        c.execute('INSERT INTO user_roadmaps (email, roadmap_json) VALUES (%s, %s)', (email, roadmap_str))
        conn.commit()
        
        return jsonify({'message': 'Roadmap progress updated successfully', 'status': 'success'}), 200

    except Exception as e:
        print(f"Error updating roadmap: {e}")
        return jsonify({'error': str(e)}), 500
    finally:
        c.close()
        conn.close()

@questionnaire_bp.route('/get-notifications', methods=['GET'])
def get_notifications():
    email = request.args.get('email')
    if not email:
        return jsonify({'error': 'Email is required'}), 400
    
    conn = get_db_connection()
    c = conn.cursor(dictionary=True)
    try:
        # Fetch actual reminders as notifications
        c.execute('SELECT * FROM reminders WHERE mentor_email = %s ORDER BY created_at DESC', (email,))
        reminders = c.fetchall()
        
        notifications = []
        for r in reminders:
            notifications.append({
                "id": r['id'],
                "title": "Session Reminder",
                "message": r['message'] or "You have a scheduled session.",
                "date": f"{r['reminder_date']} {r['reminder_time']}",
                "isRead": False
            })

        # Add a welcome one if none exist
        if not notifications:
            notifications.append({
                "id": 0,
                "title": "Welcome to Mentivex",
                "message": "Start your journey by setting your goal.",
                "date": "Now",
                "isRead": False
            })
            
        return jsonify({'notifications': notifications, 'status': 'success'}), 200
    except Exception as e:
        return jsonify({'error': str(e)}), 500
    finally:
        c.close()
        conn.close()

@questionnaire_bp.route('/get-mentors', methods=['GET'])
def get_mentors():
    student_email = request.args.get('student_email')
    search_query = request.args.get('q', '').strip().lower()
    
    conn = get_db_connection()
    c = conn.cursor(dictionary=True)
    try:
        # 1. Fetch Student Review Data for matching
        student_keywords = []
        required_audience = ""
        
        if student_email:
            c.execute('SELECT role, review_data FROM user_reviews WHERE email = %s ORDER BY created_at DESC LIMIT 1', (student_email,))
            review_row = c.fetchone()
            if review_row and review_row['review_data']:
                role = (review_row['role'] or "").lower().strip()
                try:
                    review_data = json.loads(review_row['review_data'])
                    answers = [item.get('answer', '') for item in review_data]
                    
                    # Exact Indices from User Request:
                    # 12th Graduate: Q3, 4, 6 -> Indices 2, 3, 5
                    # UG Graduate: Q3, 4 -> Indices 2, 3
                    # Startup: Q1, 3 -> Indices 0, 2
                    target_indices = []
                    if '12th' in role or 'twelfth' in role:
                        target_indices = [2, 3, 5]
                        required_audience = "12th students"
                    elif 'ug' in role or 'graduate' in role:
                        target_indices = [2, 3]
                        required_audience = "ug graduates"
                    elif 'startup' in role or 'business' in role or 'founder' in role:
                        target_indices = [0, 2]
                        required_audience = "business founders"
                    
                    for idx in target_indices:
                        if idx < len(answers):
                            # Scrub prefixes like "Idea: ", "Goal: "
                            clean_ans = answers[idx].replace("Idea: ", "").replace("Goal: ", "").lower()
                            words = clean_ans.split()
                            student_keywords.extend([w.strip(',.') for w in words if len(w) > 2])
                except Exception as e:
                    print(f"Error parsing student review for matching: {e}")

        # 2. Fetch Mentors (Internal subquery ensures we only get the latest row per email)
        query = '''
            SELECT 
                u.name, 
                u.profile_photo,
                rm.email, 
                rm.q1 as job_role, 
                rm.q2 as expertise, 
                rm.q4 as target_mentees, 
                COALESCE(avg_s.avg_rating, 0) as avg_rating
            FROM (
                SELECT * FROM responses_mentor 
                WHERE id IN (SELECT MAX(id) FROM responses_mentor GROUP BY email)
            ) rm
            JOIN users u ON rm.email = u.email AND u.role = 'mentor'
            LEFT JOIN (
                SELECT ratee_email, AVG(rating) as avg_rating 
                FROM session_ratings 
                GROUP BY ratee_email
            ) avg_s ON rm.email = avg_s.ratee_email
        '''
        c.execute(query)
        mentors_db = c.fetchall()
        
        mentors_list = []
        for row in mentors_db:
            job_role = (row['job_role'] or "").strip()
            expertise = (row['expertise'] or "").strip()
            target_mentees = (row['target_mentees'] or "").strip()
            mentor_name = (row['name'] or "").strip()
            
            # Combine for matching (q1 and q2)
            mentor_text = f"{job_role} {expertise}".lower()
            
            # Match Percentage
            match_score = 0
            if student_keywords:
                # Add higher priority bounds to exact job_role matches vs just expertise
                matches_job = [kw for kw in student_keywords if kw in job_role.lower()]
                matches_exp = [kw for kw in student_keywords if kw in expertise.lower()]
                
                score_weight = (len(matches_job) * 3) + len(matches_exp)
                max_possible = len(student_keywords) * 4 # Max weight if matched in both
                
                match_score = int((score_weight / max_possible) * 100) if max_possible > 0 else 0
            
            # Cross-check target mentees
            is_compatible = True
            if required_audience:
                tm_lower = target_mentees.lower()
                if "12th" in required_audience:
                    is_compatible = "12th" in tm_lower
                elif "ug" in required_audience:
                    is_compatible = "ug" in tm_lower or "graduate" in tm_lower or "college" in tm_lower
                elif "business" in required_audience:
                    is_compatible = "business" in tm_lower or "founder" in tm_lower or "startup" in tm_lower or "entrepreneur" in tm_lower
            
            # Search Filter
            is_search_match = True
            if search_query:
                is_search_match = (
                    search_query in mentor_name.lower() or
                    search_query in job_role.lower() or
                    search_query in expertise.lower()
                )
            
            # Application Logic:
            # 1. Search Mode: Show anything matching search_query
            # 2. Recommendation Mode: Show only if is_compatible AND match_score > 0
            should_add = False
            if search_query:
                should_add = is_search_match
            else:
                # User said "match ... then if profile match show"
                # We interpret this as requiring at least one keyword match.
                should_add = is_compatible and match_score > 0
                
            if should_add:
                mentors_list.append({
                    "email": row['email'],
                    "name": mentor_name,
                    "profile_photo": row['profile_photo'],
                    "job_role": job_role,
                    "expertise": expertise,
                    "target_mentees": target_mentees,
                    "matchPercentage": match_score,
                    "rating": round(float(row['avg_rating']), 1) if row['avg_rating'] else 0.0,
                    "isOnline": True
                })
        
        # Sort by match percentage DESC, then by rating DESC
        mentors_list.sort(key=lambda x: (x['matchPercentage'], x['rating']), reverse=True)
        
        return jsonify({
            "status": "success",
            "mentors": mentors_list
        }), 200

    except Exception as e:
        print(f"Error fetching mentors: {e}")
        return jsonify({'error': str(e)}), 500
    finally:
        c.close()
        conn.close()

# --- MENTOR REQUESTS AND CHAT API ---

@questionnaire_bp.route('/send-request', methods=['POST'])
def send_request():
    data = request.json
    student_email = data.get('student_email')
    mentor_email = data.get('mentor_email')
    
    if not student_email or not mentor_email:
        return jsonify({'error': 'Both emails are required'}), 400

    conn = get_db_connection()
    c = conn.cursor()
    try:
        # Check if request already exists
        c.execute('SELECT id FROM mentor_requests WHERE student_email=%s AND mentor_email=%s', (student_email, mentor_email))
        if c.fetchone():
            return jsonify({'error': 'Request already exists'}), 400
            
        c.execute('''
            INSERT INTO mentor_requests (student_email, mentor_email, status)
            VALUES (%s, %s, 'PENDING')
        ''', (student_email, mentor_email))
        conn.commit()
        return jsonify({'message': 'Request sent successfully', 'status': 'success'}), 201
    except Exception as e:
        return jsonify({'error': str(e)}), 500
    finally:
        c.close()
        conn.close()

@questionnaire_bp.route('/get-student-request', methods=['GET'])
def get_student_request():
    student_email = request.args.get('student_email')
    mentor_email = request.args.get('mentor_email')
    
    if not student_email or not mentor_email:
        return jsonify({'error': 'Emails required'}), 400

    conn = get_db_connection()
    c = conn.cursor(dictionary=True)
    try:
        c.execute('''
            SELECT mr.*,
                   su.profile_photo as student_photo,
                   mu.profile_photo as mentor_photo,
                   su.name as student_name,
                   mu.name as mentor_name,
                   m.q1 as mentor_job_role,
                   m.q3 as mentor_experience,
                   m.q2 as mentor_expertise,
                   CASE 
                      WHEN su.role = '12th_graduate' THEN COALESCE(r12.q3, 'Learning')
                      WHEN su.role = 'ug_graduate' THEN COALESCE(rug.q3, 'Learning')
                      WHEN su.role = 'startup' THEN COALESCE(rst.q1, 'Learning')
                      ELSE 'Learning'
                   END as student_goal,
                   CASE 
                      WHEN su.role = '12th_graduate' THEN '12th Graduate'
                      WHEN su.role = 'ug_graduate' THEN 'UG Graduate'
                      WHEN su.role = 'startup' THEN 'Startup Founder'
                      ELSE 'Student'
                   END as student_role
            FROM mentor_requests mr
            JOIN users su ON mr.student_email = su.email
            JOIN users mu ON mr.mentor_email = mu.email
            LEFT JOIN (SELECT email, MAX(q1) as q1, MAX(q2) as q2, MAX(q3) as q3 FROM responses_mentor GROUP BY email) m ON mu.email = m.email
            LEFT JOIN (SELECT email, MAX(q3) as q3, MAX(q4) as q4 FROM responses_12th GROUP BY email) r12 ON mr.student_email = r12.email
            LEFT JOIN (SELECT email, MAX(q3) as q3, MAX(q4) as q4 FROM responses_ug GROUP BY email) rug ON mr.student_email = rug.email
            LEFT JOIN (SELECT email, MAX(q1) as q1, MAX(q3) as q3 FROM responses_startup GROUP BY email) rst ON mr.student_email = rst.email
            WHERE mr.student_email=%s AND mr.mentor_email=%s
            ORDER BY mr.created_at DESC LIMIT 1
        ''', (student_email, mentor_email))
        req = c.fetchone()
        
        if req:
            return jsonify({'request': req, 'status': 'success'}), 200
        else:
            return jsonify({'request': None, 'status': 'not_found'}), 200
    except Exception as e:
        return jsonify({'error': str(e)}), 500
    finally:
        c.close()
        conn.close()

@questionnaire_bp.route('/get-requests', methods=['GET'])
def get_requests():
    # Can fetch requests for a mentor (incoming) OR a student (outgoing)
    email = request.args.get('email')
    role = request.args.get('role', 'mentor') # 'mentor' or 'student'
    
    if not email:
        return jsonify({'error': 'Email required'}), 400

    conn = get_db_connection()
    c = conn.cursor(dictionary=True)
    try:
        if role == 'mentor':
            c.execute('''
                SELECT mr.*, u.name as student_name, u.profile_photo as student_photo,
                       CASE 
                          WHEN u.role = '12th_graduate' THEN COALESCE(r12.q3, 'Learning')
                          WHEN u.role = 'ug_graduate' THEN COALESCE(rug.q3, 'Learning')
                          WHEN u.role = 'startup' THEN COALESCE(rst.q1, 'Learning')
                          ELSE 'Learning'
                       END as student_goal,
                       CASE 
                          WHEN u.role = '12th_graduate' THEN '12th Graduate'
                          WHEN u.role = 'ug_graduate' THEN 'UG Graduate'
                          WHEN u.role = 'startup' THEN 'Startup Founder'
                          ELSE 'Student'
                       END as student_role,
                       (SELECT COUNT(*) FROM chat_messages cm WHERE cm.request_id = mr.id AND cm.sender_email != %s AND cm.is_read = FALSE) as unread_count
                FROM mentor_requests mr
                JOIN users u ON mr.student_email = u.email
                LEFT JOIN (
                    SELECT r.* FROM responses_12th r 
                    INNER JOIN (SELECT email, MAX(id) as max_id FROM responses_12th GROUP BY email) latest 
                    ON r.email = latest.email AND r.id = latest.max_id
                ) r12 ON u.email = r12.email
                LEFT JOIN (
                    SELECT r.* FROM responses_ug r 
                    INNER JOIN (SELECT email, MAX(id) as max_id FROM responses_ug GROUP BY email) latest 
                    ON r.email = latest.email AND r.id = latest.max_id
                ) rug ON u.email = rug.email
                LEFT JOIN (
                    SELECT r.* FROM responses_startup r 
                    INNER JOIN (SELECT email, MAX(id) as max_id FROM responses_startup GROUP BY email) latest 
                    ON r.email = latest.email AND r.id = latest.max_id
                ) rst ON u.email = rst.email
                WHERE mr.mentor_email=%s
                ORDER BY mr.created_at DESC
            ''', (email, email))
        else:
            c.execute('''
                SELECT mr.*, u.name as mentor_name, u.profile_photo as mentor_photo,
                       CASE 
                          WHEN su.role = '12th_graduate' THEN COALESCE(r12.q3, 'Learning')
                          WHEN su.role = 'ug_graduate' THEN COALESCE(rug.q3, 'Learning')
                          WHEN su.role = 'startup' THEN COALESCE(rst.q1, 'Learning')
                          ELSE 'Learning'
                       END as student_goal,
                       CASE 
                          WHEN su.role = '12th_graduate' THEN '12th Graduate'
                          WHEN su.role = 'ug_graduate' THEN 'UG Graduate'
                          WHEN su.role = 'startup' THEN 'Startup Founder'
                          ELSE 'Student'
                       END as student_role,
                       (SELECT COUNT(*) FROM chat_messages cm WHERE cm.request_id = mr.id AND cm.sender_email != %s AND cm.is_read = FALSE) as unread_count
                FROM mentor_requests mr
                JOIN users u ON mr.mentor_email = u.email
                JOIN users su ON mr.student_email = su.email
                LEFT JOIN (
                    SELECT r.* FROM responses_12th r 
                    INNER JOIN (SELECT email, MAX(id) as max_id FROM responses_12th GROUP BY email) latest 
                    ON r.email = latest.email AND r.id = latest.max_id
                ) r12 ON mr.student_email = r12.email
                LEFT JOIN (
                    SELECT r.* FROM responses_ug r 
                    INNER JOIN (SELECT email, MAX(id) as max_id FROM responses_ug GROUP BY email) latest 
                    ON r.email = latest.email AND r.id = latest.max_id
                ) rug ON mr.student_email = rug.email
                LEFT JOIN (
                    SELECT r.* FROM responses_startup r 
                    INNER JOIN (SELECT email, MAX(id) as max_id FROM responses_startup GROUP BY email) latest 
                    ON r.email = latest.email AND r.id = latest.max_id
                ) rst ON mr.student_email = rst.email
                WHERE mr.student_email=%s
                ORDER BY mr.created_at DESC
            ''', (email, email))
            
        requests = c.fetchall()
        return jsonify({'requests': requests, 'status': 'success'}), 200
    except Exception as e:
        return jsonify({'error': str(e)}), 500
    finally:
        c.close()
        conn.close()

@questionnaire_bp.route('/submit-feedback', methods=['POST'])
def submit_feedback():
    data = request.json
    rater_email = data.get('rater_email')
    ratee_email = data.get('ratee_email')
    rating = data.get('rating')
    feedback = data.get('feedback', '')
    
    if not rater_email or not ratee_email or rating is None:
        return jsonify({'error': 'Missing required fields'}), 400

    conn = get_db_connection()
    c = conn.cursor()
    try:
        c.execute('''
            INSERT INTO session_ratings (rater_email, ratee_email, rating, feedback)
            VALUES (%s, %s, %s, %s)
        ''', (rater_email, ratee_email, rating, feedback))
        conn.commit()
        return jsonify({'status': 'success', 'message': 'Feedback submitted successfully'})
    except Exception as e:
        return jsonify({'error': str(e)}), 500
    finally:
        c.close()
        conn.close()

@questionnaire_bp.route('/update-request', methods=['POST'])
def update_request():
    data = request.json
    request_id = data.get('request_id')
    new_status = data.get('status') # 'ACCEPTED' or 'DECLINED'
    
    if not request_id or not new_status:
        return jsonify({'error': 'Missing data'}), 400

    conn = get_db_connection()
    c = conn.cursor()
    try:
        c.execute('UPDATE mentor_requests SET status=%s WHERE id=%s', (new_status, request_id))
        conn.commit()
        return jsonify({'message': f'Request {new_status}', 'status': 'success'}), 200
    except Exception as e:
        return jsonify({'error': str(e)}), 500
    finally:
        c.close()
        conn.close()

@questionnaire_bp.route('/send-message', methods=['POST'])
def send_message():
    data = request.json
    request_id = data.get('request_id')
    sender_email = data.get('sender_email')
    receiver_email = data.get('receiver_email')
    message = data.get('message')
    msg_type = data.get('msg_type', 'text')
    file_name = data.get('file_name')
    file_path = data.get('file_path')
    
    conn = get_db_connection()
    c = conn.cursor()
    try:
        c.execute('''
            INSERT INTO chat_messages (request_id, sender_email, receiver_email, message, msg_type, file_name, file_path)
            VALUES (%s, %s, %s, %s, %s, %s, %s)
        ''', (request_id, sender_email, receiver_email, message, msg_type, file_name, file_path))
        conn.commit()
        return jsonify({'message': 'Message sent', 'status': 'success'}), 201
    except Exception as e:
        return jsonify({'error': str(e)}), 500
    finally:
        c.close()
        conn.close()

import os
from werkzeug.utils import secure_filename
from flask import send_from_directory
import uuid

UPLOAD_FOLDER = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'uploads')
os.makedirs(UPLOAD_FOLDER, exist_ok=True)

@questionnaire_bp.route('/upload-file', methods=['POST'])
def upload_file():
    if 'file' not in request.files:
        return jsonify({'error': 'No file part'}), 400
    file = request.files['file']
    if file.filename == '':
        return jsonify({'error': 'No selected file'}), 400
        
    if file:
        filename = secure_filename(file.filename)
        # Add UUID to prevent overwriting
        unique_filename = f"{uuid.uuid4().hex}_{filename}"
        file_path = os.path.join(UPLOAD_FOLDER, unique_filename)
        file.save(file_path)
        return jsonify({'filename': unique_filename, 'status': 'success'}), 201

@questionnaire_bp.route('/download-file/<path:filename>', methods=['GET'])
def download_file(filename):
    # Support direct viewing in browser where possible
    return send_from_directory(UPLOAD_FOLDER, filename)

@questionnaire_bp.route('/get-messages', methods=['GET'])
def get_messages():
    request_id = request.args.get('request_id')
    user_email = request.args.get('user_email')
    
    if not request_id:
        return jsonify({'error': 'request_id required'}), 400

    conn = get_db_connection()
    c = conn.cursor(dictionary=True)
    try:
        # Auto-mark messages as read if opened by the receiver
        if user_email:
            c.execute('UPDATE chat_messages SET is_read = TRUE WHERE request_id = %s AND receiver_email = %s AND is_read = FALSE', (request_id, user_email))
            conn.commit()

        c.execute('''
            SELECT * FROM chat_messages 
            WHERE request_id=%s 
            ORDER BY created_at ASC
        ''', (request_id,))
        messages = c.fetchall()
        return jsonify({'messages': messages, 'status': 'success'}), 200
    except Exception as e:
        return jsonify({'error': str(e)}), 500
    finally:
        if 'c' in locals(): c.close()
        if 'conn' in locals(): conn.close()

@questionnaire_bp.route('/get-unread-counts', methods=['GET'])
def get_unread_counts():
    email = request.args.get('email')
    if not email:
        return jsonify({'error': 'Email required'}), 400
        
    conn = get_db_connection()
    c = conn.cursor(dictionary=True)
    try:
        c.execute('''
            SELECT request_id, COUNT(*) as unread_count 
            FROM chat_messages 
            WHERE receiver_email = %s AND is_read = FALSE 
            GROUP BY request_id
        ''', (email,))
        rows = c.fetchall()
        counts = {row['request_id']: row['unread_count'] for row in rows}
        return jsonify({'status': 'success', 'unread_counts': counts}), 200
    except Exception as e:
        return jsonify({'error': str(e)}), 500
    finally:
        c.close()
        conn.close()

@questionnaire_bp.route('/get-shared-files', methods=['GET'])
def get_shared_files():
    request_id = request.args.get('request_id')
    if not request_id:
        return jsonify({'error': 'request_id required'}), 400
        
    conn = get_db_connection()
    c = conn.cursor(dictionary=True)
    try:
        c.execute('''
            SELECT * FROM chat_messages 
            WHERE request_id = %s AND msg_type = 'file' 
            ORDER BY created_at DESC
        ''', (request_id,))
        files = c.fetchall()
        return jsonify({'status': 'success', 'files': files}), 200
    except Exception as e:
        return jsonify({'error': str(e)}), 500
    finally:
        c.close()
        conn.close()

@questionnaire_bp.route('/end-chat', methods=['POST'])
def end_chat():
    data = request.json
    req_id = data.get('request_id')
    
    if not req_id:
        return jsonify({'error': 'Missing request_id'}), 400
        
    conn = get_db_connection()
    c = conn.cursor()
    try:
        # 1. Delete messages first
        c.execute('DELETE FROM chat_messages WHERE request_id = %s', (req_id,))
        # 2. Delete the request
        c.execute('DELETE FROM mentor_requests WHERE id = %s', (req_id,))
        conn.commit()
        return jsonify({'status': 'success', 'message': 'Chat ended and connection removed'}), 200
    except Exception as e:
        return jsonify({'error': str(e)}), 500
    finally:
        c.close()
        conn.close()

# --- VIDEO CALL ENDPOINTS ---

@questionnaire_bp.route('/start-call', methods=['POST'])
def start_call():
    data = request.json
    caller = data.get('caller_email')
    receiver = data.get('receiver_email')
    
    if not caller or not receiver:
        return jsonify({'error': 'Missing emails'}), 400
        
    import time
    import uuid
    # Use strictly alphanumeric room names for Jitsi compatibility
    clean_uid = uuid.uuid4().hex[:12]
    room_name = f"mentivex{clean_uid}{int(time.time())}"
    conn = get_db_connection()
    c = conn.cursor()
    try:
        # Clear any existing ringing calls between these users to avoid ghost calls
        c.execute("UPDATE video_calls SET status='ended' WHERE caller_email=%s AND receiver_email=%s AND status='ringing'", (caller, receiver))
        
        c.execute(
            "INSERT INTO video_calls (room_name, caller_email, receiver_email, status) VALUES (%s, %s, %s, 'ringing')",
            (room_name, caller, receiver)
        )
        conn.commit()
        return jsonify({'status': 'success', 'room_name': room_name}), 200
    except Exception as e:
        return jsonify({'error': str(e)}), 500
    finally:
        c.close()
        conn.close()

@questionnaire_bp.route('/check-incoming-call', methods=['GET'])
def check_incoming_call():
    email = request.args.get('email')
    if not email:
        return jsonify({'error': 'Email required'}), 400
        
    conn = get_db_connection()
    c = conn.cursor(dictionary=True)
    try:
        c.execute(
            "SELECT id, room_name, caller_email FROM video_calls WHERE receiver_email=%s AND status='ringing' ORDER BY created_at DESC LIMIT 1",
            (email,)
        )
        call = c.fetchone()
        
        if call:
            # Fetch caller profile details
            c.execute("SELECT name, role FROM users WHERE email=%s", (call['caller_email'],))
            caller_info = c.fetchone()
            name = caller_info['name'] if caller_info else "User"
            
            # Fetch photo if mentor or student
            c.execute("SELECT profile_photo FROM users WHERE email=%s", (call['caller_email'],))
            photo_row = c.fetchone()
            photo = photo_row['profile_photo'] if photo_row and 'profile_photo' in photo_row else ""
            
            return jsonify({
                'incoming': True, 
                'room_name': call['room_name'], 
                'caller_email': call['caller_email'],
                'caller_name': name,
                'caller_photo': photo,
                'call_id': call['id']
            }), 200
        else:
            return jsonify({'incoming': False}), 200
    except Exception as e:
        return jsonify({'error': str(e)}), 500
    finally:
        c.close()
        conn.close()

@questionnaire_bp.route('/update-call-status', methods=['POST'])
def update_call_status():
    data = request.json
    room_name = data.get('room_name')
    status = data.get('status') # 'ongoing', 'declined', 'ended'
    
    if not room_name or not status:
        return jsonify({'error': 'Missing parameters'}), 400
        
    conn = get_db_connection()
    c = conn.cursor()
    try:
        c.execute("UPDATE video_calls SET status=%s WHERE room_name=%s", (status, room_name))
        conn.commit()
        return jsonify({'status': 'success'}), 200
    except Exception as e:
        return jsonify({'error': str(e)}), 500
    finally:
        c.close()
        conn.close()
def get_latest_answers(email, role):
    try:
        conn = get_db_connection()
        c = conn.cursor(dictionary=True)
        # Normalize role to table name
        role_clean = (role or "").lower().strip()
        table = None
        if "12th" in role_clean or "twelfth" in role_clean:
            table = "responses_12th"
        elif "ug" in role_clean or "graduate" in role_clean:
            table = "responses_ug"
        elif "startup" in role_clean or "business" in role_clean:
            table = "responses_startup"
        elif "mentor" in role_clean:
            table = "responses_mentor"
        
        if not table:
            # Fallback: search all tables and pick the most recent one
            tables = ["responses_12th", "responses_ug", "responses_startup"]
            latest_row = None
            for t in tables:
                q = f"SELECT q1, q2, q3, q4, q5, q6, q7, q8, q9, q10, created_at FROM {t} WHERE email = %s ORDER BY created_at DESC LIMIT 1"
                c.execute(q, (email,))
                r = c.fetchone()
                if r:
                    if not latest_row or r['created_at'] > latest_row['created_at']:
                        latest_row = r
            row = latest_row
        else:
            # Dynamically fetch ONLY the columns that exist in the target table
            c.execute(f"DESCRIBE {table}")
            existing_cols = [col[0] for col in c.fetchall() if col[0].startswith('q')]
            col_string = ", ".join(existing_cols)
            
            query = f"SELECT {col_string} FROM {table} WHERE email = %s ORDER BY created_at DESC LIMIT 1"
            c.execute(query, (email,))
            row = c.fetchone()
            
        c.close()
        conn.close()
        
        if row:
            # Extract q-columns in numerical order
            keys = sorted([k for k in row.keys() if k.startswith('q')], key=lambda x: int(x[1:]))
            return [str(row[k]) for k in keys if row[k] is not None]
        return None
    except Exception as e:
        print(f"Error fetching answers: {e}")
        return None

def get_roadmap_metadata(email):
    try:
        conn = get_db_connection()
        c = conn.cursor(dictionary=True)
        c.execute('SELECT roadmap_json FROM user_roadmaps WHERE email = %s ORDER BY created_at DESC LIMIT 1', (email,))
        row = c.fetchone()
        c.close()
        conn.close()
        
        if row and row['roadmap_json']:
            try:
                data = json.loads(row['roadmap_json'])
            except:
                data = row['roadmap_json']
                
            # The structure in RoadmapModels.kt is roadmap -> roadmap_meta -> goal_text
            # It might be nested or direct
            roadmap = data.get('roadmap') if isinstance(data, dict) else None
            meta = None
            if roadmap:
                meta = roadmap.get('roadmap_meta')
            elif isinstance(data, dict):
                meta = data.get('roadmap_meta')
                
            if meta:
                return {
                    'goal_text': meta.get('goal_text'),
                    'interest_text': meta.get('interest_text')
                }
        return None
    except Exception as e:
        print(f"Error fetching roadmap metadata: {e}")
        return None
