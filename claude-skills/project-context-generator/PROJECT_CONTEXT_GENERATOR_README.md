# Project Context Generator Skill

Auto-generate AI-friendly documentation for your codebase so Claude (or any AI) can rapidly understand your project.

## 📦 What You Get

This skill includes:

1. **SKILL.md** — The Claude skill definition
2. **context_generator.py** — Python script to auto-generate context files
3. **This README** — Complete documentation

## 🚀 Quick Start (2 minutes)

### Option 1: Use Claude (Easiest)

1. Go to **claude.ai**
2. Say: *"I want to set up context files for my project. Here's my project structure..."*
3. Paste your project tree or description
4. Claude will generate all context files for you
5. Download and customize

### Option 2: Run Python Script

```bash
# 1. Download context_generator.py
wget https://path-to-skill/context_generator.py

# 2. Edit the project_info dictionary in main()
python3 context_generator.py

# 3. Files will be created in docs/context/
```

## 📋 How to Use with Claude

### First Time Setup

**Tell Claude:**
```
"I need to set up context files for my project. 
Here's my project info:
- Name: [ProjectName]
- Type: [web app/CLI/library/etc]
- Tech: [React, Node, Python, etc]
- Status: [MVP/In Development/etc]
- Key files: [list 3-5 critical files]
- Current blockers: [list any blockers]"
```

**Claude will:**
1. Generate all context markdown files
2. Create a .project-state.json metadata file
3. Show you the outputs
4. Explain what each file does

### Subsequent Sessions

**Just ask:**
```
"I'm back to work on [ProjectName]. 
Quick context update - what's changed since my last session?"
```

**Claude will:**
1. Read .project-state.json (2 seconds)
2. See recent changes from CHANGELOG.md
3. Review blockers from SESSION_NOTES
4. Ask clarifying questions if needed

**Time saved:** 10-15 minutes per session

## 📁 Generated File Structure

```
your-project/
├── PROJECT_CONTEXT.md          ← READ THIS FIRST
│   └── Project overview, status, tech stack, key files
│
├── .project-state.json         ← Metadata for Claude
│   └── File index, blockers, recent changes, metrics
│
├── docs/context/
│   ├── ARCHITECTURE.md         ← System design overview
│   ├── API_SUMMARY.md          ← Endpoints/interfaces
│   ├── CHANGELOG.md            ← Version history
│   ├── SESSION_NOTES_TEMPLATE.md ← Log template
│   └── BLOCKERS.md             ← Current issues
│
└── [your actual project files]
```

## 📝 File Descriptions

### PROJECT_CONTEXT.md
**Purpose:** Single-page overview for quick onboarding
**Update:** Weekly or per sprint
**Contains:**
- Project description
- Tech stack
- Current phase/status
- Key files index (3-7 critical files)
- Current blockers
- Questions to ask Claude

**Example:**
```markdown
# MyApp — Project Context

## What Is This?
A task management app with real-time collaboration.

## Tech Stack
React 18 + Node.js + PostgreSQL + Vercel

## Current Status
Phase: MVP (50% complete)
Last updated: 2026-07-22

## Key Files to Read First
- src/components/TaskList.tsx
- server/api/tasks.js
- database/schema.sql
```

### .project-state.json
**Purpose:** Machine-readable metadata for AI rapid-onboarding
**Update:** Per session (5 min update)
**Contains:**
- File index (critical, architecture, recent_changes, safe_to_ignore)
- Blockers with status/impact
- Tech stack list
- Key metrics
- Context questions

**Why JSON?** Faster for AI to parse than markdown

### ARCHITECTURE.md
**Purpose:** System design overview
**Update:** When major refactors happen
**Contains:**
- ASCII diagram of system
- Key components & responsibilities
- Data flow
- Technology choices & rationale
- Future planned refactors

### API_SUMMARY.md
**Purpose:** Public interfaces without full implementations
**Update:** When API changes
**Contains:**
- Endpoint signatures (not implementations)
- Request/response formats
- Status codes
- Authentication approach
- For frontend: component props, custom hooks

### CHANGELOG.md
**Purpose:** Track changes without relying on git
**Update:** With each commit/session
**Format:** Semantic versioning style
**Contains:**
- What changed (Added/Changed/Fixed/Removed)
- When it changed
- Who changed it

### SESSION_NOTES_TEMPLATE.md
**Purpose:** Log work between sessions
**Create:** Copy for each session (weekly or daily)
**Contains:**
- What you accomplished
- What you learned
- Blockers encountered
- Files modified
- For next session

### BLOCKERS.md
**Purpose:** Track current blockers
**Update:** As issues arise/resolve
**Contains:**
- Title of blocker
- Investigation status
- Impact level
- Next steps

## 🎯 When to Update Files

| File | Frequency | Trigger |
|------|-----------|---------|
| PROJECT_CONTEXT.md | Weekly | Sprint ends, major change |
| .project-state.json | Per session | Before leaving work |
| ARCHITECTURE.md | Per refactor | Major system changes |
| API_SUMMARY.md | On API change | Add/remove endpoints |
| CHANGELOG.md | Per commit | Every meaningful change |
| SESSION_NOTES_*.md | Per session | Create copy, fill out |
| BLOCKERS.md | As needed | New blocker, resolution |

## 💡 Best Practices

### 1. Keep Project Context Updated
Don't let it get stale. A 2-week-old PROJECT_CONTEXT.md wastes everyone's time.

### 2. Use Priority Tags
In the file index:
- **critical**: Must read first
- **architecture**: System design
- **recent_changes**: What was modified
- **safe_to_ignore**: Skip these

### 3. Session Notes Are Your Friend
Write a quick 2-minute SESSION_NOTES at the end of each work session:
```markdown
# Session: 2026-07-22

## Accomplished
- Fixed WebSocket latency issue
- Added user authentication

## Blockers
None

## Files Changed
- server/websocket.js
- server/auth.js

## Next
- Implement notification system
```

### 4. Commit Context Files to Git
```bash
git add docs/context/
git commit -m "Update context documentation"
```

### 5. Link Related Issues
In SESSION_NOTES and BLOCKERS, link to related files/PRs:
```markdown
## Blocker: WebSocket latency
See: server/websocket.js (line 42)
PR: #123
Related: docs/context/ARCHITECTURE.md#data-flow
```

## 🤖 How Claude Uses These Files

### First Visit to Your Project
```
Claude reads:
1. PROJECT_CONTEXT.md (2 min)
2. .project-state.json (30 sec)
3. Asks clarifying questions
4. Only reads detailed files when needed
```

### Return Visit
```
Claude reads:
1. .project-state.json (quick scan)
2. Recent SESSION_NOTES
3. What changed in CHANGELOG
4. Asks "What should we work on?"
```

### Working on Specific Feature
```
Claude reads:
1. ARCHITECTURE.md (understand system)
2. API_SUMMARY.md (understand interfaces)
3. Specific files mentioned in index
4. Skips everything else
```

## 📊 Time Saved

| Scenario | Without Context | With Context |
|----------|-----------------|--------------|
| First session | 20-30 min (read many files) | 2-3 min |
| Return session | 15-20 min (re-read files) | 30 sec (check .project-state.json) |
| New blocker | 10 min (understand impact) | 1 min (check ARCHITECTURE.md) |
| **Total (10 sessions)** | **300 min** | **30 min** |
| **Savings** | — | **270 min (4.5 hours!)** |

## 🔧 Customization Examples

### For Web Apps
Include in ARCHITECTURE.md:
- Frontend component hierarchy
- Backend API routes
- Database schema
- State management flow

### For CLI Tools
Include:
- Command structure
- Config file format
- Data flow
- Output formats

### For Libraries
Include:
- Exported functions/classes
- Dependencies
- Usage examples
- Build process

### For Mobile Apps
Include:
- Screen flow diagram
- State management
- Local storage strategy
- Push notification setup

## 🚨 Common Mistakes to Avoid

❌ **Don't:** Include implementation details in ARCHITECTURE.md
✅ **Do:** Show system design and component boundaries

❌ **Don't:** Copy entire source code into API_SUMMARY.md
✅ **Do:** Show signatures and examples only

❌ **Don't:** Let PROJECT_CONTEXT.md get outdated
✅ **Do:** Update weekly, at minimum

❌ **Don't:** Ignore BLOCKERS.md
✅ **Do:** Track issues to unblock progress

## 📚 Template Customization

### For Your Finance App

**PROJECT_CONTEXT.md should include:**
```markdown
## Key Components
- PDF Statement Parser (bank_statement_parser.py)
- Categorization Engine (uses Ollama locally)
- SQLite Database (stores parsed transactions)
- React Dashboard (visualization + chat)

## Data Flow
Bank Statement (PDF) 
  → Parser (extract transactions)
  → Categorizer (use local LLM)
  → Database (persist)
  → Dashboard (display)
  → Chat (ask Ollama about finances)
```

**API_SUMMARY.md should include:**
```markdown
## Backend API

### POST /api/upload
Upload bank statement PDF

### POST /api/analyze
Analyze and categorize transactions

### GET /api/transactions
Get all parsed transactions

### POST /api/chat
Chat with offline LLM about finances
```

**ARCHITECTURE.md should show:**
```
┌─────────────────┐
│  React Frontend │
│  - Dashboard    │
│  - Chat UI      │
└────────┬────────┘
         │
    ┌────▼────┐
    │  FastAPI│
    │ Backend │
    └────┬────┘
         │
    ┌────┴────────────┐
    │                 │
┌───▼──────┐   ┌─────▼──────┐
│  Ollama  │   │  SQLite    │
│  (Local) │   │  Database  │
└──────────┘   └────────────┘
```

## 🆘 Getting Help

**Having trouble?**
- Share PROJECT_CONTEXT.md with Claude
- Upload .project-state.json
- Ask: "Help me debug [issue]"

**Want to improve context files?**
- Edit templates as needed
- Keep structure but customize content
- Share improvements!

## 📦 What's Included

```
project-context-generator/
├── SKILL.md .......................... Claude skill definition
├── context_generator.py .............. Python script to generate files
├── PROJECT_CONTEXT_GENERATOR_README.md  This file
└── examples/
    ├── react-app-example/
    │   └── docs/context/
    └── python-cli-example/
        └── docs/context/
```

## 🎓 Learning Path

1. **Start:** Read this README
2. **Setup:** Run context_generator.py or use with Claude
3. **Customize:** Edit generated files for your project
4. **Maintain:** Update weekly
5. **Advanced:** Automate changelog generation with git hooks

## 🤝 Contributing

Found a better template? Missing a file type?
- Suggest improvements
- Share custom templates
- Help other developers save time

---

**Happy coding! 🚀**

*Generated context files are the secret to working with AI efficiently.*
