# UI/UX Design System

## Visual direction
Original, premium, trustworthy career-tech interface. Light-first, deep navy brand, restrained blue/violet AI accent, warm neutral background, clean typography, subtle borders/shadows, consistent spacing. Do not clone another app or use generic AI-template visuals.

## Starting design tokens
| Token | Value | Use |
|---|---|---|
| Primary | `#193B70` | Main actions |
| Secondary | `#4269A8` | Secondary actions |
| AI accent | `#7257C8` | AI features |
| Background | `#F5F7FB` | App background |
| Surface | `#FFFFFF` | Cards |
| Primary text | `#182230` | Main copy |
| Secondary text | `#667085` | Supporting copy |
| Success | `#16845B` | Success |
| Warning | `#B76E00` | Warning |
| Error | `#C0362C` | Error |
| Border | `#E3E8EF` | Outlines |

Check contrast before finalizing. Use `dp` and `sp`, system font scaling, and a consistent 8dp spacing rhythm.

## Dashboard hierarchy
1. Greeting/profile avatar
2. Search
3. Profile completion (not an employability score)
4. Analyze Resume / Find Jobs / Mock Interview actions
5. Recommended opportunities from actual backend data
6. Recent applications
7. Career AI entry point

## Resume result
Show target role, guideline-based score (if available), rubric breakdown, strengths, improvements, suggested edits, and AI disclaimer. Mark edits as drafts requiring user review.

## Job card
Role, company, location/remote status, employment type, experience level, source/date where known, demo label if sample, save action. Never invent salary, logo, location, or active status.

## Accessibility
Touch targets around 48dp, readable contrast, scalable text, meaningful content descriptions, status not conveyed by color alone, test small/large displays.

## Required states
Loading, content, empty, error/retry, offline/stale, permission denied. Motion should be restrained and purposeful.
