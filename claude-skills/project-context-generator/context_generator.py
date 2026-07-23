#!/usr/bin/env python3
"""
Project Context Generator
Automatically generates AI-friendly documentation files for projects.
"""

import json
import os
from datetime import datetime
from pathlib import Path


class ContextGenerator:
    """Generate context documentation files for a project."""
    
    def __init__(self, project_info: dict):
        """
        Initialize with project information.
        
        Args:
            project_info: Dict with keys:
                - name: Project name
                - type: Project type (web app, CLI, library, etc.)
                - description: One-line description
                - tech_stack: List of technologies
                - status: Current phase (Planning, MVP, In Development, Shipped)
                - key_files: List of critical files
                - blockers: List of current blockers (optional)
                - team_size: Number of developers
                - root_path: Path to project root
        """
        self.info = project_info
        self.timestamp = datetime.now().isoformat()
        self.docs_path = Path(project_info.get("root_path", ".")) / "docs" / "context"
        
    def create_docs_directory(self):
        """Create the docs/context directory."""
        self.docs_path.mkdir(parents=True, exist_ok=True)
        print(f"✓ Created directory: {self.docs_path}")
    
    def generate_project_context(self) -> str:
        """Generate PROJECT_CONTEXT.md"""
        tech_stack = self._format_list(self.info.get("tech_stack", []))
        key_files = self._format_list(self.info.get("key_files", []), bullet=True)
        blockers = self.info.get("blockers", [])
        blocker_text = "\n".join([f"- {b}" for b in blockers]) if blockers else "None currently"
        
        template = f"""# {self.info['name']} — Project Context

**Last updated:** {self.timestamp.split('T')[0]}

## What Is This?
{self.info.get('description', 'A software project.')}

## Tech Stack
{tech_stack}

## Current Status
**Phase:** {self.info.get('status', 'Unknown')}
**Team size:** {self.info.get('team_size', 'Unknown')}

## Project Type
{self.info.get('type', 'Unknown')}

## Key Files to Read First
{key_files}

## Current Blockers
{blocker_text}

## Architecture
See: `ARCHITECTURE.md`

## API/Interfaces
See: `API_SUMMARY.md`

## Recent Changes
See: `CHANGELOG.md`

## Don't Read Unless Needed
- `/tests/*` — Unit tests (safe to ignore)
- `/node_modules/*` or `/.venv/*` — Dependencies
- `/docs/archived/*` — Outdated documentation
- `*.log` files — Temporary logs

## Questions for Claude

When you return to this project, you can ask Claude:
- "What's blocking deployment?"
- "Summarize the architecture"
- "What was changed recently?"
- "What should I work on next?"

## Next Steps
1. Customize this file with specific project details
2. Update ARCHITECTURE.md with your system design
3. Add API signatures to API_SUMMARY.md
4. Commit these to git
"""
        return template
    
    def generate_project_state(self) -> dict:
        """Generate .project-state.json metadata"""
        state = {
            "projectName": self.info["name"],
            "projectType": self.info.get("type", "unknown"),
            "description": self.info.get("description", ""),
            "lastUpdated": self.timestamp,
            "status": self.info.get("status", "unknown"),
            "teamSize": self.info.get("team_size", 1),
            
            "fileIndex": {
                "critical": self.info.get("key_files", []),
                "architecture": [
                    "docs/context/ARCHITECTURE.md",
                    "docs/context/API_SUMMARY.md"
                ],
                "configuration": [],
                "recent_changes": [],
                "safe_to_ignore": [
                    "tests/",
                    "node_modules/",
                    ".venv/",
                    "dist/",
                    "build/",
                    "docs/archived/"
                ]
            },
            
            "blockers": [
                {
                    "title": blocker,
                    "status": "investigating",
                    "impact": "high"
                } for blocker in self.info.get("blockers", [])
            ],
            
            "techStack": self.info.get("tech_stack", []),
            
            "contextQuestions": [
                "What's the current status?",
                "What are the blockers?",
                "What should I work on next?",
                "How does the architecture work?"
            ]
        }
        return state
    
    def generate_architecture(self) -> str:
        """Generate ARCHITECTURE.md template"""
        tech = " + ".join(self.info.get("tech_stack", []))
        
        template = f"""# {self.info['name']} — Architecture

**Tech Stack:** {tech}

## System Overview

```
┌─────────────────────────────────────┐
│      {self.info['name']}            │
├─────────────────────────────────────┤
│                                     │
│  [Frontend/Interface]               │
│  ├─ [Component 1]                   │
│  └─ [Component 2]                   │
│                                     │
│  ─────────────────────────────────  │
│                                     │
│  [Backend/Core Logic]               │
│  ├─ [Service 1]                     │
│  └─ [Service 2]                     │
│                                     │
│  ─────────────────────────────────  │
│                                     │
│  [Data Layer]                       │
│  └─ [Database]                      │
│                                     │
└─────────────────────────────────────┘
```

## Key Components

### Component 1
**Purpose:** [What does it do?]
**Files:** [List files]
**Dependencies:** [What it depends on]

### Component 2
**Purpose:** [What does it do?]
**Files:** [List files]
**Dependencies:** [What it depends on]

## Data Flow

[Describe how data flows through the system]

## Technologies & Why

- **{self.info.get('tech_stack', ['unknown'])[0]}**: [Why this choice?]

## Design Decisions

- Decision 1: [Rationale]
- Decision 2: [Rationale]

## Future Refactors

[Planned architectural changes]
"""
        return template
    
    def generate_api_summary(self) -> str:
        """Generate API_SUMMARY.md template"""
        tech = self.info.get("tech_stack", [])
        is_backend = any(t in str(tech).lower() for t in ["node", "python", "rust", "java"])
        is_frontend = any(t in str(tech).lower() for t in ["react", "vue", "angular"])
        
        if is_backend:
            template = """# API Summary

## Endpoints Overview

### Core Endpoints

#### GET /api/[resource]
**Purpose:** Retrieve [resource]
**Request:** No body
**Response:** 
```json
{
  "data": [],
  "status": "success"
}
```
**Status Codes:** 200, 404, 500

#### POST /api/[resource]
**Purpose:** Create new [resource]
**Request:**
```json
{
  "field": "value"
}
```
**Response:** Created resource object
**Status Codes:** 201, 400, 500

### Detailed Endpoints

[Add your actual API endpoints here]

## Authentication

[How auth works - API keys, JWT, OAuth, etc.]

## Rate Limiting

[Rate limit rules if applicable]

## Error Handling

[Standard error response format]

## Webhooks

[If applicable, document webhook endpoints]
"""
        elif is_frontend:
            template = """# Component & Function Summary

## Exported Components

### Component 1
**Location:** src/components/Component1.jsx
**Props:**
```typescript
interface Props {
  prop1: string;
  prop2?: number;
  onClick: () => void;
}
```
**Usage:**
```jsx
<Component1 prop1="value" onClick={handler} />
```

## Exported Functions

### Function 1
**Location:** src/lib/function1.ts
**Signature:**
```typescript
function function1(arg: string): Promise<void>
```

**Usage:**
```typescript
await function1("input")
```

## Hooks

[Document custom hooks]

## Store/State Management

[Document global state/store]
"""
        else:
            template = """# Public Interfaces

## Core Functions/Classes

### Function/Class 1
**Location:** [file path]
**Signature:** [function signature]
**Purpose:** [What it does]
**Parameters:** [List parameters]
**Returns:** [What it returns]

### Function/Class 2
[Repeat above]

## Usage Examples

[Code examples showing how to use public APIs]

## Configuration Options

[Configurable parameters]

## Errors

[Error types and when they're raised]
"""
        return template
    
    def generate_changelog(self) -> str:
        """Generate CHANGELOG.md template"""
        template = f"""# Changelog

All notable changes to {self.info['name']} are documented here.

## [Unreleased]

### Added
- [Feature 1]
- [Feature 2]

### Changed
- [Change 1]
- [Change 2]

### Fixed
- [Bug fix 1]
- [Bug fix 2]

### Removed
- [Removed feature 1]

## [Initial Release] - {datetime.now().strftime('%Y-%m-%d')}

### Added
- Initial project setup
- Core functionality
- [Add initial features here]

---

## How to Update

After each session or deployment:
1. Add changes under [Unreleased]
2. When releasing: rename [Unreleased] to version number
3. Add new [Unreleased] section
4. Commit to git

## Version Format

We use [Semantic Versioning](https://semver.org/):
- MAJOR: Breaking changes
- MINOR: New features (backwards compatible)
- PATCH: Bug fixes
"""
        return template
    
    def generate_session_template(self) -> str:
        """Generate SESSION_NOTES_TEMPLATE.md"""
        template = f"""# Session Notes Template

Copy this template for each session working on {self.info['name']}.

---

## Session: [DATE]

**Duration:** [Start time - End time]
**Developer:** [Your name]

### What I Accomplished
- [ ] Task 1
- [ ] Task 2
- [ ] Task 3

### What I Learned
- Learning 1
- Learning 2

### Current Blocker (if any)
**Issue:** [Description]
**Impact:** [High/Medium/Low]
**Next step:** [How to unblock]

### Files Modified
- `path/to/file1.js` — Brief change description
- `path/to/file2.py` — Brief change description

### Code Review Needed
- [ ] File 1 — reason
- [ ] File 2 — reason

### For Next Session
1. Continue with [task]
2. Remember to [important detail]
3. Test [specific feature]

### Questions for Claude
- Q1?
- Q2?

### Links & References
- [Link 1]
- [Link 2]

---

**Time spent:** [X hours]
**Next session goal:** [What to work on]
"""
        return template
    
    def generate_blockers(self) -> str:
        """Generate BLOCKERS.md"""
        blockers_text = ""
        for i, blocker in enumerate(self.info.get("blockers", []), 1):
            blockers_text += f"\n### Blocker {i}: {blocker}\n\n**Status:** Investigating\n**Impact:** High\n**Assigned to:** [Name]\n**Next step:** [Investigation plan]\n"
        
        template = f"""# Current Blockers

Last updated: {self.timestamp.split('T')[0]}

## Overview
Active issues preventing progress on {self.info['name']}.

{blockers_text if blockers_text else "No current blockers."}

## How to Add a Blocker

When you encounter a blocker:
1. Add entry below with clear title
2. Document investigation steps
3. Note impact level (Critical/High/Medium/Low)
4. Link to related files/PRs

## Resolved Blockers

[Archive of previously resolved blockers]
"""
        return template
    
    def generate_gitignore_addition(self) -> str:
        """Generate additions for .gitignore"""
        return """# AI Context Files (Update manually)
docs/context/.project-state.json
docs/context/SESSION_NOTES_*.md
docs/context/BLOCKERS.md
"""
    
    def write_files(self):
        """Write all generated files to disk."""
        files_to_write = {
            "PROJECT_CONTEXT.md": self.generate_project_context(),
            ".project-state.json": json.dumps(self.generate_project_state(), indent=2),
            "ARCHITECTURE.md": self.generate_architecture(),
            "API_SUMMARY.md": self.generate_api_summary(),
            "CHANGELOG.md": self.generate_changelog(),
            "SESSION_NOTES_TEMPLATE.md": self.generate_session_template(),
            "BLOCKERS.md": self.generate_blockers(),
        }
        
        for filename, content in files_to_write.items():
            filepath = self.docs_path / filename
            filepath.write_text(content)
            print(f"✓ Generated: {filepath}")
        
        return files_to_write
    
    def generate_all(self):
        """Generate all context files."""
        print(f"\n🚀 Generating context files for: {self.info['name']}\n")
        self.create_docs_directory()
        self.write_files()
        print(f"\n✨ Done! Context files created in: {self.docs_path}\n")
        print("📝 Next steps:")
        print("   1. Read PROJECT_CONTEXT.md")
        print("   2. Customize ARCHITECTURE.md with your design")
        print("   3. Add API endpoints to API_SUMMARY.md")
        print("   4. Commit to git")
        print("   5. Use .project-state.json as metadata for Claude\n")
    
    @staticmethod
    def _format_list(items: list, bullet=False) -> str:
        """Format a list nicely."""
        if not items:
            return "None specified"
        
        if bullet:
            return "\n".join([f"- {item}" for item in items])
        else:
            return ", ".join(items)


def main():
    """Example usage of ContextGenerator."""
    # Example project info
    project_info = {
        "name": "FinanceAdvisor",
        "type": "Full-stack web app",
        "description": "AI-powered personal finance advisor with bank statement analysis",
        "tech_stack": ["React", "Python", "FastAPI", "SQLite", "Ollama"],
        "status": "MVP in development",
        "team_size": 1,
        "key_files": [
            "src/components/Dashboard.jsx",
            "backend/main.py",
            "backend/parsing/bank_statement_parser.py",
            "database/schema.sql"
        ],
        "blockers": [
            "PDF parsing accuracy for different bank formats",
            "Offline Ollama integration performance"
        ],
        "root_path": "/path/to/project"  # Change this
    }
    
    generator = ContextGenerator(project_info)
    generator.generate_all()


if __name__ == "__main__":
    main()
