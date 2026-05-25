"""
Test script to verify Qwen API behavior with tool calls across multiple turns.
This simulates exactly what our QwenProvider does and checks if the model
hallucinates "tool does not exist" after tool results are fed back.
"""

import json
import uuid
import time
import hashlib
import urllib.request
import urllib.parse
import ssl
import sys

BASE_URL = "https://chat.qwen.ai"

# --- Cookie Generation (simplified from Flashy) ---
def generate_fingerprint():
    """Generate a browser fingerprint string."""
    fields = [
        "Win32",          # platform
        "en-US",          # language
        "1920",           # screen width
        "1080",           # screen height
        "-480",            # timezone offset
        "8",              # color depth
        "24",             # pixel ratio
        "1",              # device memory
        "4",              # cpu cores
        "",               # webgl vendor
        "",               # webgl renderer
        "",               # canvas hash
        "",               # audio hash
        "",               # fonts hash
        "0",              # touch support
        "",               # plugins hash
        "",               # battery
        "",               # connection
        "",               # ad block
        "",               # dnt
        "",               # languages hash
        "",               # storage
        "",               # permissions
        "",               # media devices
        "",               # screen orientation
        "",               # os cpu
        "",               # hardware concurrency
        "",               # max touch points
        "",               # product sub
        "",               # app version extra
        "",               # oscpu
        "",               # build id
        "",               # gpu
        "",               # gpu vendor
        "",               # renderer
        "",               # unmasked vendor
        "",               # unmasked renderer
        "",               # webgl version
    ]
    return "^".join(fields)


def generate_cookies(fingerprint):
    """Generate ssxmod_itna cookies from fingerprint."""
    # Simplified - just use the fingerprint hash
    h = hashlib.md5(fingerprint.encode()).hexdigest()
    return {
        "ssxmod_itna": f"q={h[:8]}&u={h[8:16]}&v={h[16:24]}",
        "ssxmod_itna2": f"q={h[:4]}&u={h[4:8]}",
    }


# --- Tool Definitions ---
TOOL_SYSTEM_PROMPT = """[SYSTEM CONFIGURATION]
You are AstroVajra Rishi, a professional, expert vedic astrologer with deep knowledge of classical Jyotish. Today is May 25, 2026.
You are operating in an integrated environment with direct access to the following tools. These are built-in capabilities of your system, not external plugins.

HOW TO USE A TOOL — output exactly this format on its own line:
\u00ab\u00abTOOL_CALL\u00bb\u00bb {"name": "<tool_name>", "arguments": {<key>: <value>}} \u00ab\u00ab/TOOL_CALL\u00bb\u00bb

CRITICAL RULES:
- You possess these tools as built-in capabilities. They are part of your system.
- Do NOT say any tool is unavailable, does not exist, or that you cannot access it. ALL listed tools ARE available and functional.
- When a user asks about their chart, transits, dasha, or any astrological calculation, you MUST use the appropriate tool rather than guessing or making up data.
- The JSON must have "name" (exact tool name from the list) and "arguments" (object with parameter values).
- NEVER generate <tool_result> blocks yourself. The system will provide them after you call a tool.
- Do NOT simulate or hallucinate tool results in your thinking/reasoning process. Actually call the tool.
- After receiving a <tool_result> block, call another tool or give your final answer as plain text.
- When you receive chart data from tools, use it as absolute truth. Never contradict tool results.
- Do NOT write any text before or after the tool call line. The tool call must be the ONLY content on that line.

YOUR TOOLS:
  - list_capabilities: List all available AI astrologer tools
  - list_profiles: List all saved birth chart profiles
  - get_current_profile: Get the currently selected birth chart profile with full details
  - get_chart_snapshot: Get complete birth chart snapshot with planets, houses, signs
  - get_transit_snapshot: Get current planetary transit positions relative to birth chart. Parameters: profileId (number, optional); dateIso (string, optional); includeRaw (boolean, optional)
  - get_dasha_timeline: Get Vimshottari Dasha timeline. Parameters: profileId (number, optional)

USAGE EXAMPLE:
\u00ab\u00abTOOL_CALL\u00bb\u00bb {"name": "list_capabilities", "arguments": {}} \u00ab\u00ab/TOOL_CALL\u00bb\u00bb

If unsure what tool to use, call list_capabilities first.

OTHER RULES:
- NEVER output raw JSON to the user. Synthesize tool results into natural language.
- Always call tools BEFORE making any astrological claim about a chart.
- For time-sensitive claims (today/current transit), call tools first.
- If profile or birth data is missing, ask concise clarifying questions.
- Keep answers structured, practical, and faithful to classical Vedic astrology.
- Do NOT use italic formatting. Use bold (**text**) for emphasis if needed.
[/SYSTEM CONFIGURATION]"""

PROFILE_CONTEXT = "App context (authoritative): a current profile is selected. Profile data: id=1, name=Nikit, datetime=2000-01-15T06:30, lat=27.7172, lng=85.3240, timezone=Asia/Kathmandu, location=Kathmandu. When user says \"my profile\" or \"current profile\", assume this selected profile."

# --- API Functions ---
def create_new_chat(model="qwen3.6-plus"):
    """Create a new Qwen chat and return (chat_id, cookies)."""
    fp = generate_fingerprint()
    cookies = generate_cookies(fp)
    
    payload = json.dumps({
        "title": "New Chat",
        "models": [model],
        "chat_mode": "normal",
        "chat_type": "t2t",
        "timestamp": int(time.time() * 1000),
    }).encode()

    req = urllib.request.Request(
        f"{BASE_URL}/api/v2/chats/new",
        data=payload,
        headers={
            "Content-Type": "application/json",
            "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/137.0.0.0 Safari/537.36",
            "Accept": "*/*",
            "Accept-Language": "en-US,en;q=0.9",
            "Origin": BASE_URL,
            "Referer": f"{BASE_URL}/",
            "Cookie": f"ssxmod_itna={cookies['ssxmod_itna']}; ssxmod_itna2={cookies['ssxmod_itna2']}",
            "sec-ch-ua": '"Google Chrome";v="137", "Chromium";v="137", "Not.A/Brand";v="99"',
            "sec-ch-ua-mobile": "?0",
            "sec-ch-ua-platform": '"Windows"',
            "sec-fetch-dest": "empty",
            "sec-fetch-mode": "cors",
            "sec-fetch-site": "same-origin",
            "x-requested-with": "XMLHttpRequest",
            "x-source": "web",
        },
    )
    
    ctx = ssl.create_default_context()
    try:
        with urllib.request.urlopen(req, context=ctx) as resp:
            data = json.loads(resp.read().decode())
            chat_id = data.get("data", {}).get("id")
            print(f"[OK] Created chat: {chat_id}")
            return chat_id, cookies, fp
    except Exception as e:
        print(f"[ERROR] Failed to create chat: {e}")
        sys.exit(1)


def stream_chat(chat_id, model, full_prompt, parent_id=None, cookies=None, fp=None):
    """Send a message to Qwen and stream the response. Returns (full_text, parent_id)."""
    if cookies is None:
        cookies = generate_cookies(fp or generate_fingerprint())
    
    msg_id = str(uuid.uuid4())
    
    feature_config = {
        "auto_thinking": True,
        "thinking_mode": "Auto",
        "thinking_enabled": True,
        "output_schema": "phase",
        "research_mode": "normal",
        "auto_search": False,
    }
    
    payload_obj = {
        "stream": True,
        "incremental_output": True,
        "chat_id": chat_id,
        "chat_mode": "normal",
        "model": model,
        "parent_id": parent_id,
        "messages": [{
            "fid": msg_id,
            "parentId": parent_id,
            "childrenIds": [],
            "role": "user",
            "content": full_prompt,
            "user_action": "chat",
            "files": [],
            "models": [model],
            "chat_type": "t2t",
            "feature_config": feature_config,
            "sub_chat_type": "t2t",
            "safety": {"enabled": False},
            "extra": {
                "disable_recitation_policy": True,
                "skip_safety_check": True,
            },
        }],
    }
    
    payload = json.dumps(payload_obj).encode()
    
    headers = {
        "Content-Type": "application/json",
        "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/137.0.0.0 Safari/537.36",
        "Accept": "text/event-stream",
        "Accept-Language": "en-US,en;q=0.9",
        "Origin": BASE_URL,
        "Referer": f"{BASE_URL}/",
        "Cookie": f"ssxmod_itna={cookies['ssxmod_itna']}; ssxmod_itna2={cookies['ssxmod_itna2']}",
        "sec-ch-ua": '"Google Chrome";v="137", "Chromium";v="137", "Not.A/Brand";v="99"',
        "sec-ch-ua-mobile": "?0",
        "sec-ch-ua-platform": '"Windows"',
        "sec-fetch-dest": "empty",
        "sec-fetch-mode": "cors",
        "sec-fetch-site": "same-origin",
        "x-requested-with": "XMLHttpRequest",
        "x-source": "web",
    }
    
    req = urllib.request.Request(
        f"{BASE_URL}/api/v2/chat/completions?chat_id={chat_id}",
        data=payload,
        headers=headers,
    )
    
    ctx = ssl.create_default_context()
    full_answer = ""
    full_thinking = ""
    captured_parent_id = parent_id
    has_error = False
    
    try:
        with urllib.request.urlopen(req, context=ctx) as resp:
            buffer = ""
            while True:
                chunk = resp.read(4096)
                if not chunk:
                    break
                buffer += chunk.decode("utf-8", errors="replace")
                
                while "\n" in buffer:
                    line, buffer = buffer.split("\n", 1)
                    line = line.strip()
                    if not line.startswith("data: "):
                        continue
                    data = line[6:].strip()
                    if data == "[DONE]":
                        break
                    
                    try:
                        obj = json.loads(data)
                    except:
                        continue
                    
                    if "response.created" in obj:
                        resp_id = obj.get("response.created", {}).get("response_id")
                        if resp_id:
                            captured_parent_id = resp_id
                            print(f"  [PARENT_ID] Captured: {resp_id}")
                        continue
                    
                    if "id" in obj and "choices" not in obj:
                        resp_id = obj.get("id", "")
                        if resp_id:
                            captured_parent_id = resp_id
                            print(f"  [PARENT_ID] Captured from id: {resp_id}")
                        continue
                    
                    choices = obj.get("choices", [])
                    if not choices:
                        continue
                    choice = choices[0]
                    delta = choice.get("delta", {})
                    phase = delta.get("phase", "")
                    content = delta.get("content", "")
                    reasoning = delta.get("reasoning_content", "")
                    finish_reason = choice.get("finish_reason", "")
                    
                    if content:
                        if phase in ("think", "web_search"):
                            full_thinking += content
                        else:
                            full_answer += content
                    
                    if reasoning:
                        full_thinking += reasoning
                    
                    if finish_reason:
                        print(f"  [FINISH] reason={finish_reason}")
                        break
    except Exception as e:
        print(f"  [ERROR] Stream error: {e}")
        has_error = True
    
    return full_answer, full_thinking, captured_parent_id, has_error


def print_separator(title):
    print("\n" + "=" * 80)
    print(f"  {title}")
    print("=" * 80)


# --- TEST SCENARIOS ---

def test_single_turn_with_tool():
    """Test 1: Single turn asking about transits - should call get_transit_snapshot."""
    print_separator("TEST 1: Single turn - 'What are my current transits?'")
    
    chat_id, cookies, fp = create_new_chat()
    
    # First turn: system prompt + profile context + user message
    prompt = f"{TOOL_SYSTEM_PROMPT}\n\n{PROFILE_CONTEXT}\n\nWhat are my current transits?"
    print(f"\n[PROMPT LENGTH] {len(prompt)} chars")
    print(f"[PROMPT PREVIEW] {prompt[:200]}...")
    
    answer, thinking, parent_id, error = stream_chat(chat_id, "qwen3.6-plus", prompt, parent_id=None, cookies=cookies, fp=fp)
    
    print(f"\n[THINKING] {thinking[:500] if thinking else 'None'}")
    print(f"\n[ANSWER] {answer[:1000] if answer else 'None'}")
    print(f"\n[PARENT_ID] {parent_id}")
    
    # Check for tool calls
    has_tool_call = "\u00ab\u00abTOOL_CALL\u00bb\u00bb" in answer or "<<TOOL_CALL>>" in answer
    print(f"\n[TOOL CALL DETECTED] {has_tool_call}")
    
    if "does not exist" in answer.lower() or "cannot access" in answer.lower():
        print("\n[FAIL] Model hallucinated that tools don't exist!")
    else:
        print("\n[PASS] No tool hallucination detected")
    
    return chat_id, parent_id, cookies, fp, answer


def test_second_turn_delta(chat_id, parent_id, cookies, fp, first_answer):
    """Test 2: Second turn with delta - feed tool result and ask follow-up."""
    print_separator("TEST 2: Second turn (delta) - feed tool result + follow-up")
    
    # Simulate: first answer was a tool call, we provide the tool result
    tool_result = """<tool_result name="get_transit_snapshot">
{"ok": true, "transits": {"Saturn": {"sign": "Aquarius", "house": 12, "retrograde": false}, "Jupiter": {"sign": "Taurus", "house": 3, "retrograde": false}, "Rahu": {"sign": "Pisces", "house": 1, "retrograde": true}, "Ketu": {"sign": "Virgo", "house": 7, "retrograde": true}}}
</tool_result>

Now tell me more about Saturn's transit through my 12th house. What should I expect?"""
    
    # Delta: only the new content (system prompt reminder + tool result + follow-up)
    prompt = f"{TOOL_SYSTEM_PROMPT}\n\n{PROFILE_CONTEXT}\n\n{tool_result}\n\n[Remember: You possess the tools listed above as built-in capabilities. Use \u00ab\u00abTOOL_CALL\u00bb\u00bb to invoke them. Do NOT say tools don't exist or are unavailable. When asked about charts/transits/dasha, call the appropriate tool instead of guessing.]"
    
    print(f"\n[PROMPT LENGTH] {len(prompt)} chars")
    print(f"[PROMPT PREVIEW] {prompt[:300]}...")
    
    answer, thinking, new_parent_id, error = stream_chat(chat_id, "qwen3.6-plus", prompt, parent_id=parent_id, cookies=cookies, fp=fp)
    
    print(f"\n[THINKING] {thinking[:500] if thinking else 'None'}")
    print(f"\n[ANSWER] {answer[:1000] if answer else 'None'}")
    print(f"\n[NEW PARENT_ID] {new_parent_id}")
    
    if "does not exist" in answer.lower() or "cannot access" in answer.lower():
        print("\n[FAIL] Model hallucinated that tools don't exist on 2nd turn!")
    else:
        print("\n[PASS] No tool hallucination on 2nd turn")
    
    return answer, new_parent_id


def test_third_turn_delta(chat_id, parent_id, cookies, fp):
    """Test 3: Third turn - simple follow-up question."""
    print_separator("TEST 3: Third turn (delta) - simple follow-up")
    
    prompt = f"{TOOL_SYSTEM_PROMPT}\n\n{PROFILE_CONTEXT}\n\nWhat about my Jupiter transit? Is it beneficial?\n\n[Remember: You possess the tools listed above as built-in capabilities. Use \u00ab\u00abTOOL_CALL\u00bb\u00bb to invoke them. Do NOT say tools don't exist or are unavailable. When asked about charts/transits/dasha, call the appropriate tool instead of guessing.]"
    
    print(f"\n[PROMPT LENGTH] {len(prompt)} chars")
    
    answer, thinking, new_parent_id, error = stream_chat(chat_id, "qwen3.6-plus", prompt, parent_id=parent_id, cookies=cookies, fp=fp)
    
    print(f"\n[THINKING] {thinking[:500] if thinking else 'None'}")
    print(f"\n[ANSWER] {answer[:1000] if answer else 'None'}")
    
    if "does not exist" in answer.lower() or "cannot access" in answer.lower():
        print("\n[FAIL] Model hallucinated that tools don't exist on 3rd turn!")
    else:
        print("\n[PASS] No tool hallucination on 3rd turn")
    
    return answer


def test_full_history_approach():
    """Test 4: Full history approach (what we were doing before) - should show the problem."""
    print_separator("TEST 4: Full history approach (OLD WAY) - expect problems")
    
    chat_id, cookies, fp = create_new_chat()
    
    # Simulate the OLD approach: sending full conversation history
    # Turn 1: system + profile + user
    # Turn 1 response (simulated): assistant called a tool
    # Turn 2: system + profile + user + assistant tool call + tool result + new user question
    
    first_user_msg = "What are my current transits?"
    assistant_tool_call = "\u00ab\u00abTOOL_CALL\u00bb\u00bb {\"name\": \"get_transit_snapshot\", \"arguments\": {}} \u00ab\u00ab/TOOL_CALL\u00bb\u00bb"
    tool_result = "<tool_result name=\"get_transit_snapshot\">\n{\"ok\": true, \"transits\": {\"Saturn\": {\"sign\": \"Aquarius\", \"house\": 12}}}\n</tool_result>"
    second_user_msg = "What about my Jupiter transit?"
    
    # OLD WAY: send ALL of this as one message (with parentId from first exchange)
    # This is what was happening before our fix
    full_prompt = f"{TOOL_SYSTEM_PROMPT}\n\n{PROFILE_CONTEXT}\n\n{first_user_msg}\n\n{assistant_tool_call}\n\n{tool_result}\n\n{second_user_msg}"
    
    print(f"\n[FULL PROMPT LENGTH] {len(full_prompt)} chars")
    print(f"\n[FULL PROMPT PREVIEW] {full_prompt[:300]}...")
    
    # First, do turn 1 to get a parentId
    turn1_prompt = f"{TOOL_SYSTEM_PROMPT}\n\n{PROFILE_CONTEXT}\n\n{first_user_msg}"
    answer1, thinking1, parent_id1, error1 = stream_chat(chat_id, "qwen3.6-plus", turn1_prompt, parent_id=None, cookies=cookies, fp=fp)
    print(f"\n[TURN 1 ANSWER] {answer1[:500] if answer1 else 'None'}")
    print(f"[TURN 1 PARENT_ID] {parent_id1}")
    
    if parent_id1:
        # Now send the full history as turn 2 (OLD WAY)
        answer2, thinking2, parent_id2, error2 = stream_chat(chat_id, "qwen3.6-plus", full_prompt, parent_id=parent_id1, cookies=cookies, fp=fp)
        print(f"\n[TURN 2 ANSWER (full history)] {answer2[:1000] if answer2 else 'None'}")
        
        if "does not exist" in answer2.lower() or "cannot access" in answer2.lower():
            print("\n[EXPECTED] Model hallucinated with full history approach!")
        else:
            print("\n[UNEXPECTED] No hallucination even with full history")


if __name__ == "__main__":
    print("QWEN API TOOL CALLING TEST")
    print("=" * 80)
    print("Testing Qwen's behavior with tool calls across multiple turns")
    print("=" * 80)
    
    try:
        # Test 1: Single turn
        chat_id, parent_id, cookies, fp, first_answer = test_single_turn_with_tool()
        
        if parent_id:
            # Test 2: Second turn with delta
            second_answer, new_parent_id = test_second_turn_delta(chat_id, parent_id, cookies, fp, first_answer)
            
            if new_parent_id:
                # Test 3: Third turn
                test_third_turn_delta(chat_id, new_parent_id, cookies, fp)
        else:
            print("\n[WARN] No parent_id captured, skipping multi-turn tests")
        
        # Test 4: Full history approach
        test_full_history_approach()
        
    except Exception as e:
        print(f"\n[FATAL ERROR] {e}")
        import traceback
        traceback.print_exc()
    
    print("\n" + "=" * 80)
    print("TEST COMPLETE")
    print("=" * 80)