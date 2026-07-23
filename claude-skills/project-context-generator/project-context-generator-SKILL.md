---
name: project-context-generator
description: Auto-generate a hierarchical context documentation system for existing projects. Use this skill whenever a user wants to scaffold rapid-onboarding docs for their codebase, needs to organize project context for AI collaboration, wants to create index files for faster context retrieval, or is setting up a new project and needs foundational documentation structure. Triggers include: "generate project docs", "create context files", "set up documentation", "organize my codebase", "make my project AI-friendly", "scaffold documentation", or any mention of needing to quickly onboard AI to a project.
compatibility: Requires access to project files (user provides file listing or tree structure)
---

# Project Context Generator

Auto-generate a hierarchical, AI-friendly documentation system for existing projects so Claude (or any AI) can rapidly understand your codebase without reading every file.

## What This Skill Does

Analyzes your project structure and generates:

1. **PROJECT_CONTEXT.md** — Single-page overview of project goals, status, tech stack
2. **.project-state.json** — Metadata file with file index, blockers, recent changes
3. **ARCHITECTURE.md** — System design overview with diagrams
4. **API_SUMMARY.md** — Public interfaces/endpoints without full implementations
5. **CHANGELOG.md** — Git-free change tracking
6. **SESSION_NOTES_TEMPLATE.md** — Format for logging work between sessions

**Output:** A `/docs/context/` folder with ready-to-use context files that scale from MVP to complex systems.

---

## How to Use This Skill

### Quick Start

1. **Provide your project structure** — Share one of:
   - `tree -I 'node_modules|.git' -L 3` output
   - Directory listing
   - Brief description of what you're building

2. **Answer 3 quick questions:**
   - What does your project do? (1 sentence)
   - What's the current status? (Planning / MVP / In Development / Shipped)
   - What tech stack? (React, Node, Python, etc.)

3. **Get generated files** — Claude creates markdown/JSON templates you customize

### Step-by-Step

**Step 1: Gather Your Project Info**

Provide:
```
Project type: (web app / CLI / library / mobile app / etc.)
Project name: 
Primary language: 
Framework/libraries: 
Current phase: (idea / setup / development / MVP / production)
Team size: (solo / small team / large)
Key files: (list 3-5 most important files)
Current blockers: (if any)
```

**Step 2: Let Claude Generate**

I'll create a complete documentation scaffold tailored to your project type.

**Step 3: Customize & Store**

You'll receive templates that you can:
- Edit to add specific details
- Store in your project root or `/docs/context/`
- Commit to git for team access
- Update weekly/per-session

---

## Template Output Examples

### Example 1: Web App (React + Node)

**PROJECT_CONTEXT.md** (generated):
```markdown
# MyApp — Project Context

## What Is This?
A task management SPA with real-time collaboration features.

## Tech Stack
- Frontend: React 18 + Vite + TailwindCSS
- Backend: Node.js + Express + WebSockets
- Database: PostgreSQL
- Deploy: Vercel (frontend) + Railway (backend)

## Current Status
**Phase:** In active development (40% complete)
**Last updated:** 2026-07-22

## Key Metrics
- Completed features: 5/12
- Blockers: 1 (WebSocket latency on large datasets)
- Test coverage: 65%

## Files to Read First (Priority Order)
1. src/components/TaskList.tsx (main UI)
2. server/api/tasks.js (core logic)
3. database/schema.sql (data model)

## Don't Read Unless Needed
- /tests/* (all passing, safe to ignore)
- /docs/archived/* (outdated specs)
- /node_modules/* (dependencies)

## Next Sprint Goals
1. Implement real-time notifications
2. Add user authentication
3. Performance optimization for 10K+ tasks

## Questions to Ask Claude
- "What's the WebSocket latency issue?"
- "Should I refactor the task reducer?"
- "How should I structure the auth flow?"
```

**.project-state.json** (generated):
```json
{
  "projectName": "MyApp",
  "lastUpdated": "2026-07-22T10:30:00Z",
  "phase": "MVP",
  "status": "in-development",
  "teamSize": "solo",
  
  "fileIndex": {
    "critical": [
      "src/components/TaskList.tsx",
      "server/api/tasks.js",
      "database/schema.sql"
    ],
    "architecture": [
      "docs/ARCHITECTURE.md",
      "server/config.js"
    ],
    "recent_changes": [
      "src/components/TaskForm.tsx (added validation)",
      "server/middleware/auth.js (WIP)"
    ],
    "safe_to_ignore": [
      "tests/",
      "node_modules/",
      "docs/archived/"
    ]
  },
  
  "blockers": [
    {
      "title": "WebSocket latency on large datasets",
      "status": "investigating",
      "impact": "high",
      "link": "docs/blockers.md"
    }
  ],
  
  "keyMetrics": {
    "featuresComplete": 5,
    "featuresTotal": 12,
    "testCoverage": "65%",
    "lastDeploy": "2026-07-20"
  },
  
  "contextQuestions": [
    "What's causing the WebSocket latency?",
    "Should I refactor the task reducer?",
    "How should I implement OAuth?"
  ]
}
```

### Example 2: Python CLI Tool

**PROJECT_CONTEXT.md** (generated):
```markdown
# DataSync CLI — Project Context

## What Is This?
A command-line tool that syncs local data with cloud APIs and generates reports.

## Tech Stack
- Language: Python 3.11
- CLI: Click + Typer
- Data: Pandas + SQLite
- API: aiohttp (async)
- Testing: pytest

## Current Status
**Phase:** MVP ready for beta
**Last updated:** 2026-07-22

## Architecture
```
cli/
├── main.py (entry point)
├── sync/ (cloud sync logic)
├── reports/ (report generation)
└── db/ (local database)
```

## Quick Start
```bash
python -m datasync sync --config config.yaml
python -m datasync report --type monthly
```

## Key Files
- cli/main.py — Command definitions
- sync/cloud_adapter.py — API integration
- reports/generator.py — Report logic

## Next Tasks
1. Add incremental sync (currently full sync only)
2. Improve error handling & retries
3. Add config validation

## Common Questions
- "How do I add a new cloud provider?"
- "Why does sync take 10+ minutes?"
- "Can I run reports offline?"
```

---

## What To Include In Your Project Info

**Minimal (for quick generation):**
```
Name: MyProject
Type: Web app
Tech: React + Node
Status: In development
```

**Comprehensive (for better output):**
```
Name: FinanceAdvisor
Type: Full-stack web app
Tech: React + Python FastAPI + SQLite + Ollama
Status: MVP in development (60% done)
Key files: main.py, App.jsx, schema.sql
Current blockers: PDF parsing accuracy
Team: Solo dev
Deploy target: Desktop app (Electron)
```

---

## How Claude Will Use Generated Files

Once created, these files help Claude:

1. **First visit**: Read PROJECT_CONTEXT.md (2 min) → understand project
2. **Subsequent visits**: Check .project-state.json → see what changed
3. **Detailed work**: Only read specific files mentioned in index
4. **Context building**: Uses metadata to ask smart clarifying questions

**Time savings:**
- Without these files: Claude reads 20+ project files (15-20 min)
- With these files: Claude scans 1-2 files (2-3 min)
- **6-10x faster onboarding**

---

## File Structure Generated

```
your-project/
├── PROJECT_CONTEXT.md        ← READ THIS FIRST
├── .project-state.json       ← Metadata & index
├── docs/
│   ├── ARCHITECTURE.md       ← System design
│   ├── API_SUMMARY.md        ← Endpoints/interfaces
│   ├── CHANGELOG.md          ← Version history
│   └── SESSION_NOTES_TEMPLATE.md
├── BLOCKERS.md              ← Current issues
└── ... (your actual code)
```

---

## Customization Tips

**For Web Apps:** Include database schema, API routes, component hierarchy
**For CLI Tools:** Include command structure, config options, data flow
**For Libraries:** Include exported functions, dependencies, usage examples
**For Mobile Apps:** Include screen flow, state management, build targets

**Update Frequency:**
- PROJECT_CONTEXT.md: Weekly or per sprint
- .project-state.json: Per session (5 min update)
- ARCHITECTURE.md: When major refactors happen
- CHANGELOG.md: With each commit/change

---

## Integration with Claude Projects

These files work great in **Claude Projects** too:
1. Create a Claude Project for your codebase
2. Upload generated context files
3. Claude references them across all conversations
4. Add to git + update regularly

---

## FAQ

**Q: Do I need to include every file?**
A: No — only critical files go in the index. Aim for 3-7 "must read" files, rest are referenced as-needed.

**Q: How often should I update these?**
A: .project-state.json: Every session. PROJECT_CONTEXT.md: Weekly. Architecture: When major changes happen.

**Q: Can I automate this?**
A: Yes! Use git logs to auto-populate CHANGELOG. Use AST parsers to extract API signatures for API_SUMMARY.md.

**Q: Works for existing large projects?**
A: Yes — the skill works better on established projects. It will extract context from your current codebase.

---

## Next Steps

1. **Share your project structure** (tree output or description)
2. **Answer the quick questions above**
3. **Get your generated context files**
4. **Customize with specific details**
5. **Store in git + reference in Claude Projects**

Ready? Let's generate your context system!
