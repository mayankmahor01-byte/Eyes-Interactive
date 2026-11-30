# GEMINI.md — Master Project Specification

> **Always follow every specification, design rule, target environment detail, and architectural requirement in this document when working in this repository.**

## 1. Project Identity
- **Project Name:** Eyes Interactive (Apple x OnePlus Liquid Glass Collaboration Edition)
- **Creator / Lead Developer:** Mayank

## 2. Target Audience & Device Environment
- **Target Audience:** Power users, custom ROM enthusiasts, and rooted Android 15 / Android 16 device users.
- **Primary Reference Device & Stack:**
  - **Device:** OnePlus 7 Pro (`GM1911`)
  - **ROMs:** crDroid / OxygenOS (Android 15/16)
  - **Root & Hook Framework:** KernelSU Next + LSPosed Vector
- **Compatibility Goal:** Support both full rooted/LSPosed hook mode and clean graceful fallbacks for non-rooted or unhooked environments.

## 3. Aesthetic & Design Philosophy
- **Design Language:** iOS 26 Liquid Glass + Apple Human Interface Guidelines (HIG) merged with OnePlus OxygenOS 120Hz fluidity.
- **Visual & Interaction Principles:**
  - Hardware-accelerated backdrop blur
  - Specular light-refraction borders
  - Dynamic spring animations tuned for 120Hz fluidity
  - Micro-haptics across interactive controls and state transitions
  - Zero clutter — clean hierarchy, purposeful surfaces, and high-craft polish

## 4. Core Features to Build

### A) System-Wide Dynamic Island (Replaces Stock OnePlus Dynamic Bar)
- Live music visualizer with album art color extraction & interactive scrubbing
- Live countdown timer / stopwatch
- SuperVOOC / MagSafe charging pill
- Incoming / ongoing call controls
- Bluetooth battery popups
- Quick clipboard / file drop zone
- Punch-hole X / Y / size calibration

### B) True Dynamic / Live App Icon
- **Rooted / LSPosed Mode:** LSPosed hook into Launcher3 / OnePlus Launcher (`BubbleTextView` / adaptive icon renderer) so the Eyes Interactive home screen icon itself animates live at 60fps (interactive tracking/blinking eyes & live ticking clock dial) without needing a widget.
- **Non-Rooted / Non-Hooked Fallback:** 1x1 live `AnalogClock` widget & `activity-alias` icon switcher fallback.

### C) Commercial UI & Customization Studio
- Interactive Apple-style setup & permission onboarding wizard
- Live Dynamic Island test triggers
- Multiple themes:
  - Apple Liquid Glass Light
  - Apple Liquid Glass Dark
  - OnePlus Obsidian Pro
  - Cyber Neon
  - Material You
- Customizable navigation bar styles:
  - Floating Glass Pill
  - Classic Bar
  - Side Rail
- Custom branding header / logo studio
