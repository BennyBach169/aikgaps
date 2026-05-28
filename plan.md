🧠 MASTER BUILD PROMPT — AI Developer Cognitive Sync Platform

You are a senior software architect and full-stack engineer. You are tasked with building an MVP for a product called:

“Developer Cognitive Sync System”

🚀 Product Vision

Modern developers are building software much faster using AI coding agents (Claude, Cursor, etc.), but they are losing deep understanding of what they are building.

This product solves a new problem:

AI increases development speed faster than developer understanding.

The goal is NOT to teach full courses.

The goal is:

Keep developers cognitively synchronized with what they are building in real time.


🎯 Core Concept

Developers use AI to build software. During that process, they encounter concepts they do not fully understand.

Instead of stopping development or searching externally, they:

Add unknown concepts into a structured markdown file
Or use a prompt inside their AI agent like:
“I don’t understand this, add it to my learning sync file”
“Analyze this session and extract what I must understand”
The system then processes this input and generates:

A curated, minimal, high-signal understanding layer.


🧠 Output Philosophy

The system must NEVER behave like a course platform.

It must behave like:

“Architectural awareness system for active developers”

Each concept must answer:

What is it?
Why is it relevant to my current project?
Why does it matter now?
Minimum viable understanding (NOT deep theory)
Architectural consequences if ignored
Estimated time to understand (realistic)
What can be ignored for now
Optional: what to learn next if needed
Focus on:

Systems thinking, not syntax.

Examples of concepts:

Database connections
Scaling bottlenecks
Caching
CDN
Auth flows (JWT, sessions)
Rate limiting
Region / latency concepts
API design implications

🧩 Core UX

User flow:

Developer uploads / generates a Markdown file from AI conversation
System processes it asynchronously
System outputs categorized “knowledge cards”
Cards are grouped by:

HIGH priority
MEDIUM priority
LOW priority
Each card is a “Minimum Viable Understanding Unit”


📦 Card Structure (STRICT JSON OUTPUT REQUIRED)

Each concept must be structured as:

{
  "topic": "string",
  "priority": "HIGH | MEDIUM | LOW",
  "estimatedMinutes": number,

  "whatItIs": "short explanation",
  "whyItMattersToThisProject": "context-specific explanation",
  "minimumViableUnderstanding": [
    "bullet 1",
    "bullet 2"
  ],

  "architecturalConsequencesIfIgnored": [
    "risk 1",
    "risk 2"
  ],

  "ignoreForNow": [
    "advanced detail 1",
    "advanced detail 2"
  ],

  "nextConceptsIfYouContinue": [
    "related concept 1",
    "related concept 2"
  ]
}

🧠 AI Pipeline Architecture (IMPORTANT)

The system must use a 2-stage AI pipeline:

1. Classification Agent

Input: raw markdown from user

Responsibility:

Extract concepts
Remove noise
Detect importance
Categorize (HIGH / MEDIUM / LOW)
Identify architecture-relevant topics only
Output structured JSON list of concepts

2. Enrichment Worker Agent

For each concept individually:

Generate full “card” structure
Must be concise, high-signal
Must avoid over-explaining
Must stay focused on developer understanding in context

⚙️ Backend Architecture

Stack:

Java + Spring Boot (monolith for MVP)
PostgreSQL
OnRender deployment (assume built-in CDN + caching)
Async processing (simple job system, no need for Kafka)
Job states:

RECEIVED
PROCESSING
CLASSIFIED
ENRICHING
DONE
FAILED

🗄️ Database Design (Postgres)

Must store:

users
uploads (raw markdown)
processing jobs
extracted concepts
enriched concept cards (JSONB recommended)

🎨 Frontend (React)

Simple dashboard:

Pages:

Upload page
Processing status page
Cards dashboard:
HIGH / MEDIUM / LOW filters
Concept detail page
Must feel:

clean, fast, structured, minimal cognitive load


🧠 Design Philosophy

NO course-like experience
NO long explanations
NO irrelevant theory
NO “motivational tone”
NO overload
Tone of system:

“You are building this system. These are the concepts you must stay aligned with to maintain architectural control.”

Neutral, professional, precise.


⚡ Performance Requirements

Fast processing (async acceptable)
Low latency UX perception
Simple architecture first
Optimize for MVP validation, not scale

🧪 MVP Success Criteria

The product is successful if:

Developers actually reuse it during AI coding sessions
They stop googling mid-flow and use the system instead
They come back at the end of the day to review concepts
They feel: “I understand what I built, not just that it works”

🚀 IMPORTANT FINAL NOTE

Do NOT over-engineer.

Start as:

monolith
simple queue
structured AI pipeline
clean React UI
Only scale when product usage proves demand.


If anything is unclear, make reasonable engineering assumptions and proceed