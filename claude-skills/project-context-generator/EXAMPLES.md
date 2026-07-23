# Project Context Generator — Real Examples

Complete examples showing what generated context files look like for different project types.

---

## Example 1: React + Node Web App

### PROJECT_CONTEXT.md
```markdown
# TaskPro — Project Context

**Last updated:** 2026-07-22

## What Is This?
A real-time task management app with team collaboration features.
Users can create tasks, assign them, and chat in real-time.

## Tech Stack
- Frontend: React 18 + Vite + TailwindCSS + Redux
- Backend: Node.js 18 + Express + WebSockets
- Database: PostgreSQL 14
- Infrastructure: Vercel (frontend) + Railway (backend)
- Real-time: Socket.io

## Current Status
**Phase:** In active development (40% complete)
**Team size:** 2 developers
**Last major update:** 2026-07-20

## Key Architecture Points
- WebSocket connection for real-time task updates
- Redux store for state management (frontend)
- JWT authentication with refresh tokens
- Task categorization using AI (local)

## Key Files to Read First
1. **src/components/TaskList.tsx** (main UI component)
2. **src/redux/slices/taskSlice.ts** (state management)
3. **server/routes/tasks.js** (core API endpoints)
4. **database/schema.sql** (data model)
5. **server/websocket/handlers.js** (real-time logic)

## Don't Read Unless Needed
- `/tests/*` (comprehensive test suite, all passing)
- `/node_modules/*` (dependencies)
- `/docs/archived/*` (old design docs from sprint 1)
- `*.log` files (temporary logs)

## Current Status
✅ User authentication
✅ Task CRUD operations
✅ Basic UI
🔄 Real-time sync (WebSocket latency issues)
⏳ Team collaboration features
⏳ Analytics dashboard

## Current Blockers
1. **WebSocket Latency on Large Datasets**
   - Impact: HIGH
   - Status: Investigating
   - Details: When 10K+ tasks loaded, updates lag by 2-3 seconds
   - See: BLOCKERS.md

## Architecture Overview
See: `ARCHITECTURE.md` for system design

## API Endpoints
See: `API_SUMMARY.md` for detailed endpoint specs

## Recent Changes
See: `CHANGELOG.md` for version history

## Next Sprint Goals
1. Reduce WebSocket latency to <500ms
2. Add team workspace features
3. Implement notification system

## Questions for Claude
- "How can we optimize WebSocket performance?"
- "Should we refactor the Redux store?"
- "What's the best pattern for real-time data sync?"
```

### .project-state.json
```json
{
  "projectName": "TaskPro",
  "projectType": "Full-stack web app",
  "description": "Real-time task management with team collaboration",
  "lastUpdated": "2026-07-22T15:30:00Z",
  "status": "in-development",
  "phase": "MVP",
  "teamSize": 2,
  
  "fileIndex": {
    "critical": [
      "src/components/TaskList.tsx",
      "src/redux/slices/taskSlice.ts",
      "server/routes/tasks.js",
      "database/schema.sql",
      "server/websocket/handlers.js"
    ],
    "architecture": [
      "docs/context/ARCHITECTURE.md",
      "docs/context/API_SUMMARY.md",
      "server/config/index.js"
    ],
    "configuration": [
      ".env.example",
      "server/config/database.js",
      "vite.config.js"
    ],
    "recent_changes": [
      "src/components/TaskForm.tsx (improved validation)",
      "server/websocket/handlers.js (optimization attempt)",
      "database/migrations/001_initial.sql (applied)"
    ],
    "safe_to_ignore": [
      "tests/",
      "node_modules/",
      ".venv/",
      "dist/",
      "docs/archived/",
      "*.log"
    ]
  },
  
  "blockers": [
    {
      "title": "WebSocket latency on large datasets (10K+ tasks)",
      "status": "investigating",
      "impact": "high",
      "assignedTo": "alice@team.com",
      "estimatedResolution": "2026-07-25"
    }
  ],
  
  "techStack": [
    "React 18",
    "Node.js 18",
    "PostgreSQL 14",
    "Socket.io",
    "Redux",
    "Express",
    "TailwindCSS"
  ],
  
  "keyMetrics": {
    "featuresComplete": 5,
    "featuresPlanned": 12,
    "testCoverage": "75%",
    "lastDeploy": "2026-07-20T14:00:00Z"
  },
  
  "contextQuestions": [
    "What's blocking the WebSocket performance?",
    "Should we switch to a different real-time solution?",
    "How should we handle offline users?",
    "What's the team collaboration plan?"
  ]
}
```

---

## Example 2: Python CLI Tool

### PROJECT_CONTEXT.md
```markdown
# DataSync CLI — Project Context

**Last updated:** 2026-07-22

## What Is This?
A command-line tool that syncs local CSV/JSON data with Salesforce, HubSpot, 
and custom APIs. Includes built-in validation, error recovery, and reporting.

## Tech Stack
- Language: Python 3.11
- CLI Framework: Typer (Click-based)
- Data Processing: Pandas
- Database: SQLite (local cache)
- Async: asyncio, aiohttp
- Testing: pytest + pytest-asyncio
- Deployment: PyPI package

## Current Status
**Phase:** MVP ready for beta
**Last updated:** 2026-07-22
**Ready for:** Beta testing with 3 customers

## Key Files to Read First
1. `cli/main.py` — Entry point and command definitions
2. `sync/cloud_adapter.py` — Integration logic for cloud services
3. `sync/local_cache.py` — SQLite caching strategy
4. `parsers/csv_parser.py` — Data parsing and validation
5. `cli/config.py` — Configuration handling

## Don't Read Unless Needed
- `/tests/*` (comprehensive tests, all passing)
- `/docs/archived/*` (old design docs)
- `.venv/` (Python virtual environment)
- `*.egg-info` (package metadata)

## Architecture
```
CLI Input (CSV/JSON)
    ↓
Parser (validate, normalize data)
    ↓
Local Cache (SQLite)
    ↓
Adapter Pattern (connect to cloud service)
    ↓
Cloud Service (Salesforce/HubSpot/API)
    ↓
Report (success/failures/warnings)
```

## Quick Start
```bash
# Install
pip install datasync-cli

# Sync data
datasync sync --config config.yaml

# Generate report
datasync report --type monthly --output report.html

# Check cache
datasync cache --status
```

## Current Status
✅ Core sync functionality
✅ Salesforce + HubSpot adapters
✅ CSV/JSON parsing
✅ Local caching
✅ Comprehensive testing
🔄 Performance optimization (full sync takes 15+ min)
⏳ Incremental sync (only changed records)
⏳ Webhook support (real-time sync)

## Current Blockers
1. **Full Sync Performance**
   - Syncing 100K records takes 15-20 minutes
   - Need to implement batch processing + async
   - See: BLOCKERS.md

## Next Release Goals
1. Implement incremental sync (faster on re-runs)
2. Add webhook support for real-time updates
3. Publish to PyPI as public package

## Questions for Claude
- "How can we optimize the sync speed?"
- "What's the best pattern for incremental updates?"
- "Should we use Celery for async tasks?"
```

---

## Example 3: React Component Library

### PROJECT_CONTEXT.md
```markdown
# UI Kit — Project Context

**Last updated:** 2026-07-22

## What Is This?
A reusable React component library with 30+ components for building 
internal dashboards and admin panels.

## Tech Stack
- React 18 + TypeScript
- Styling: Emotion (CSS-in-JS)
- Storybook 7.0 (documentation)
- Testing: Storybook Tests + React Testing Library
- Build: Vite
- Publishing: npm

## Current Status
**Phase:** Actively maintained (v2.3.2)
**Team:** 2 developers
**Publishing:** npm registry

## Key Files to Read First
1. `src/components/index.ts` — Export all components
2. `src/components/Button/Button.tsx` — Example component
3. `src/hooks/useTheme.ts` — Custom theme hook
4. `src/styles/theme.ts` — Design tokens
5. `.storybook/preview.js` — Storybook configuration

## Don't Read Unless Needed
- `/tests/*` (extensive test coverage)
- `/storybook-static/*` (built docs)
- `/node_modules/*` (dependencies)
- `/dist/*` (built output)

## Component Categories
- **Inputs** (5): Button, Input, Select, Checkbox, Radio
- **Layouts** (8): Grid, Flex, Card, Modal, Drawer, Tabs, Accordion
- **Data Display** (12): Table, List, Badge, Tag, Avatar, Progress
- **Form** (6): Form, FormField, Validation, DatePicker, TimePicker
- **Navigation** (4): Breadcrumb, Menu, Pagination, Stepper

## Publishing
```bash
npm publish  # Publishes to npm registry
```

## Documentation
Hosted on Vercel: https://uikit.example.com
Built with Storybook

## Current Status
✅ 30+ components fully implemented
✅ Comprehensive Storybook documentation
✅ 90%+ test coverage
✅ TypeScript definitions included
🔄 Accessibility improvements (WCAG 2.1 AA target)
⏳ Dark mode support

## Next Release (v2.4.0)
- [ ] Add dark mode theme
- [ ] Improve accessibility compliance
- [ ] Add more layout combinations
- [ ] Performance optimization for large tables

## Questions for Claude
- "How should we structure a new component?"
- "What's the best pattern for theming?"
- "How do we ensure accessibility?"
```

---

## Example 4: Mobile App (React Native)

### PROJECT_CONTEXT.md
```markdown
# FinanceTracker Mobile — Project Context

**Last updated:** 2026-07-22

## What Is This?
A mobile app for tracking personal finances, budgeting, and investment monitoring.
Works iOS and Android with offline support.

## Tech Stack
- Framework: React Native + Expo
- State: Redux + Async Storage
- Database: SQLite (local), Firebase (sync)
- Auth: Firebase Auth
- Payments: Stripe SDK
- Analytics: Firebase Analytics

## Current Status
**Phase:** Beta (iOS TestFlight, Android internal testing)
**Platforms:** iOS 13+ | Android 8+
**Last update:** 2026-07-20

## Key Files to Read First
1. `src/screens/Dashboard.tsx` — Main screen
2. `src/components/TransactionList.tsx` — Core component
3. `src/redux/slices/transactionSlice.ts` — State management
4. `src/db/schema.ts` — SQLite schema
5. `src/navigation/RootNavigator.tsx` — Navigation structure

## Don't Read Unless Needed
- `/e2e/*` (end-to-end tests)
- `node_modules/`
- `dist/`
- `ios/Pods/` and `android/gradle/`

## Screen Flow
```
Splash
  ├─ Login → Dashboard (main)
  │          ├─ Transactions (list)
  │          ├─ Budget (tracking)
  │          ├─ Investments (portfolio)
  │          ├─ Settings
  │          └─ Profile
  └─ SignUp → Onboarding → Dashboard
```

## Current Status
✅ Authentication (Firebase)
✅ Transaction tracking
✅ Budget management
✅ Offline support
✅ Basic investment tracking
🔄 Real-time sync (optimizing performance)
⏳ Investment analytics
⏳ Bill reminders

## Offline Support
Uses SQLite local cache that syncs when online
See: `src/sync/` for sync logic

## Current Issues
1. **Sync latency on first install** (30+ sec)
2. **Battery drain with background sync**

## Next Release
- Improve sync performance
- Add investment analytics
- Push notifications for bills

## Questions for Claude
- "How can we improve the offline experience?"
- "What's the best pattern for syncing?"
- "How should we handle large datasets on mobile?"
```

---

## How to Adapt These Examples

### For Your Finance App (The Example from Earlier)

**PROJECT_CONTEXT.md should include:**
```markdown
# FinanceAdvisor — Project Context

## What Is This?
An offline-first personal finance advisor that parses bank statements 
and provides AI-powered financial insights.

## Key Architecture
- React/Electron frontend (desktop app)
- Python FastAPI backend
- Ollama for local LLM (completely offline)
- SQLite for data storage
- PDF parsing for bank statements

## Critical Flow
1. User uploads PDF bank statement
2. Backend parses PDF → extracts transactions
3. Ollama categorizes transactions (offline AI)
4. Data stored in SQLite
5. React dashboard shows analysis + charts
6. User can chat with Ollama about finances (all offline)

## Key Files
- `src/components/Dashboard.tsx` (main UI)
- `backend/main.py` (FastAPI server)
- `backend/parsing/bank_statement_parser.py` (PDF parsing)
- `backend/ollama_integration.py` (local LLM)
- `database/schema.sql` (transaction storage)

## Tech Stack
React + Electron + Python + FastAPI + Ollama + SQLite
```

---

## Template Checklist

When creating context files, ensure you include:

- [ ] **PROJECT_CONTEXT.md**
  - [ ] One-line description
  - [ ] Tech stack
  - [ ] Current phase
  - [ ] 3-7 critical files listed
  - [ ] Architecture overview
  - [ ] Current blockers
  
- [ ] **.project-state.json**
  - [ ] File index (critical, architecture, recent, ignore)
  - [ ] Blockers with impact levels
  - [ ] Tech stack array
  - [ ] Key metrics
  
- [ ] **ARCHITECTURE.md**
  - [ ] System diagram
  - [ ] Key components
  - [ ] Data flow
  - [ ] Technology rationale
  
- [ ] **API_SUMMARY.md** (if applicable)
  - [ ] Endpoint signatures (not implementations)
  - [ ] Request/response formats
  - [ ] Status codes
  
- [ ] **CHANGELOG.md**
  - [ ] Recent changes
  - [ ] Version history
  
- [ ] **SESSION_NOTES_TEMPLATE.md**
  - [ ] Copy format
  - [ ] Sections for accomplished/blockers/next

---

**Use these examples as templates for your own project!** 🚀
