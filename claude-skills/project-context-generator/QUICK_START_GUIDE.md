# Project Context Generator — Quick Start Guide

## 🎯 In 5 Minutes

### Step 1: Gather Project Info (1 min)
Answer these questions about your project:
```
📝 Project name: _________________
📝 Project type: (web app / CLI / library / mobile)
📝 Tech stack: _________________
📝 Current status: (planning / MVP / in development / shipped)
📝 List 3-5 critical files: _________________
📝 Any current blockers: _________________
```

### Step 2: Ask Claude (1 min)
Copy and paste into Claude:

```
I'm setting up context documentation for my project. 
Can you generate the files for me?

Project Info:
- Name: [Your project name]
- Type: [web app / CLI / etc]
- Description: [One sentence about what it does]
- Tech Stack: [List technologies]
- Status: [Current phase]
- Key Files: [List 3-5 critical files]
- Blockers: [Any current issues]
- Root path: [Project location]
```

### Step 3: Receive Files (1 min)
Claude generates:
- ✅ PROJECT_CONTEXT.md
- ✅ .project-state.json
- ✅ ARCHITECTURE.md
- ✅ API_SUMMARY.md
- ✅ CHANGELOG.md
- ✅ SESSION_NOTES_TEMPLATE.md
- ✅ BLOCKERS.md

### Step 4: Save Files (2 min)
```bash
# Create the directory
mkdir -p docs/context

# Copy generated files there
# Or download from Claude artifacts
```

### Step 5: Customize (Optional)
Edit files to add:
- Your actual system architecture
- Real API endpoints
- Specific tech choices and why

---

## 📚 File Quick Reference

| File | Purpose | Update | Read First? |
|------|---------|--------|------------|
| **PROJECT_CONTEXT.md** | Overview + key files | Weekly | ✅ YES |
| **.project-state.json** | Metadata index | Per session | ✅ YES |
| **ARCHITECTURE.md** | System design | On refactor | For deep dives |
| **API_SUMMARY.md** | Interfaces/endpoints | On API change | For implementations |
| **CHANGELOG.md** | Version history | Each commit | For context |
| **SESSION_NOTES_TEMPLATE.md** | Work log | Per session | Create copies |
| **BLOCKERS.md** | Current issues | As needed | When stuck |

---

## 🚀 Workflow Examples

### Scenario 1: New Session
```
You:  "I'm back to work on [ProjectName]"
Claude reads:
  1. PROJECT_CONTEXT.md (30 seconds)
  2. .project-state.json (15 seconds)
  3. Latest SESSION_NOTES.md (1 minute)
Claude: "Here's what's changed since your last session..."
You:  Continue working, 90% faster onboarding
```

### Scenario 2: Stuck on Bug
```
You:  "I'm debugging this error in [file.js]"
Claude reads:
  1. ARCHITECTURE.md (understand system)
  2. API_SUMMARY.md (understand interfaces)
  3. Specific file in question
Claude: "Here's likely the issue..."
```

### Scenario 3: New Feature
```
You:  "I need to add [feature]. Here's the context."
Claude reads:
  1. PROJECT_CONTEXT.md
  2. ARCHITECTURE.md
  3. Specific relevant files
Claude: "Here's my approach... Let me show you the code."
```

---

## 📋 Session Workflow

**At START of session:**
```markdown
# Session: 2026-07-22

**Goal:** [What you plan to accomplish]
**Time:** 2 hours
```

**At END of session:**
```markdown
## Accomplished
- ✅ [Task 1]
- ✅ [Task 2]

## Blockers
- [Any issues encountered]

## Files Changed
- file1.js
- file2.py

## Next Session
- [What to work on]
```

**Copy template:** `SESSION_NOTES_TEMPLATE.md` → `SESSION_NOTES_2026-07-22.md`

---

## 🎓 For Different Project Types

### Web App (React + Node)
**Critical files to list:**
- `src/App.jsx` or entry component
- `server/index.js` or main server file
- `database/schema.sql`
- `src/components/Main.jsx` (core UI)
- `.env.example`

### Python CLI
**Critical files to list:**
- `cli/main.py`
- `cli/commands/` (core commands)
- `config.yaml.example`
- `src/core_logic.py`
- `README.md`

### React Component Library
**Critical files to list:**
- `src/components/index.ts`
- `src/hooks/` (custom hooks)
- `src/utils/` (utilities)
- `package.json`
- `.storybook/` (if using Storybook)

### Mobile App (React Native)
**Critical files to list:**
- `App.js` or entry point
- `src/navigation/`
- `src/screens/` (main screens)
- `src/api/` (backend calls)
- `app.json` (config)

---

## 📊 Impact Metrics

**Time saved per session:** ~10-15 minutes
**Team efficiency gain:** 6-10x faster context switching
**Code quality:** Better when AI understands architecture
**Onboarding time:** Reduced from hours to minutes

---

## ⚡ Pro Tips

### Tip 1: Link Everything
In SESSION_NOTES, link to files:
```markdown
## Files Changed
- src/auth.js (line 42-56: refactored login logic)
See ARCHITECTURE.md#authentication for context
```

### Tip 2: Tag Your TODOs
```markdown
## For Next Session
1. [CRITICAL] Fix WebSocket latency (see BLOCKERS.md)
2. [HIGH] Add unit tests for new API
3. [MEDIUM] Refactor component hierarchy
```

### Tip 3: Keep BLOCKERS.md Updated
```json
{
  "title": "WebSocket latency",
  "status": "investigating",
  "impact": "high",
  "files": ["server/websocket.js"],
  "links": ["#123", "ARCHITECTURE.md#realtime"]
}
```

### Tip 4: Automate Updates
Use git hooks to auto-generate CHANGELOG:
```bash
# In .git/hooks/post-commit
# Auto-append to CHANGELOG.md with git commit message
```

### Tip 5: Share with Team
Commit context files to git:
```bash
git add docs/context/
git commit -m "Update project context"
```

All team members can stay aligned!

---

## ❓ FAQ

**Q: How often should I update?**
A: PROJECT_CONTEXT.md weekly, SESSION_NOTES per session, CHANGELOG per commit

**Q: Do I need to include all files?**
A: No — only 3-7 critical files in the index. Others are referenced as-needed.

**Q: Can I automate this?**
A: Yes! Use AST parsers to extract API signatures, git logs for CHANGELOG

**Q: Works for existing large projects?**
A: Yes! Start with your current codebase and backfill context files.

**Q: How does Claude use these?**
A: First visit: reads PROJECT_CONTEXT.md (2 min)
   Return visits: scans .project-state.json (30 sec)
   Only reads detailed files when needed

**Q: What if my tech stack changes?**
A: Update PROJECT_CONTEXT.md + ARCHITECTURE.md

**Q: Can I use this with other LLMs?**
A: Yes! These files work with Claude, GPT, Grok, or any AI model

---

## 🎬 Getting Started Now

### Option A: Use Claude (Easiest)
1. Go to claude.ai
2. Trigger the `project-context-generator` skill
3. Answer the quick questions
4. Download files
5. Copy to your project's `docs/context/` folder

### Option B: Run Python Script
```bash
python3 context_generator.py
# Files appear in docs/context/
```

### Option C: Manual (Most Control)
1. Copy template files from SKILL.md
2. Edit to match your project
3. Save to `docs/context/`

---

**Ready? Start with your project info and ask Claude!** 🚀

---

*Save 10+ hours per month on context switching. Your future self will thank you.*
