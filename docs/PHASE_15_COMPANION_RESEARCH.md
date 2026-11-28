# Phase 15, step V7 — Companion and coaching research (WP-04)

**Date:** 2026-11-28. **Method:** a web search of public pages (product pages, vendor news and press coverage). No product was installed or tested, and **no proprietary API was used or assumed to be available**. Vendor claims are the vendors' own words: they are not verified here.

## 1. What current gaming-AI companions do (public sources)

| Product | What the public sources describe | Platform | Source |
|---|---|---|---|
| Razer Project AVA / Razer AVA | Started as an esports coach concept (CES 2025): real-time advice during play, through an overlay or headset. At CES 2026 shown as a desk companion that reads on-screen activity ("PC Vision Mode"). At GDC 2026 described as agentic, with a beta programme. Razer states it is a coach and trainer, **not a tool for automated play** | PC (desk device) | razer.com/newsroom/product-news/project-ava; razer.com/blog/razer-ava-goes-agentic-a-new-chapter-at-gdc-2026; razer.com/newsroom/company-news/razer-at-ces-2026 |
| Razer Game Co-AI | In-game overlay, voice assistant and chat box modes | PC | razer.com/mena-en/software/razer-game-co-ai |
| NVIDIA Project G-Assist | Experimental, **on-device** assistant (a small Llama-based model on the GPU), voice or text. Mostly system tuning and performance readouts, not match coaching. Extended with plug-ins | PC (RTX GPUs) | nvidia.com/en-us/software/nvidia-app/g-assist; blogs.nvidia.com/blog/rtx-ai-garage-gamescom-g-assist-rtx-remix |
| SenpAI.GG | League of Legends overlay whose live tips come only from what is on screen, not from the game process | PC | techcrunch.com/2021/08/06/senpai-gg-wants-to-be-your-ai-powered-video-game-coach |
| STATUP.GG, OP.GG AI, Blitz | Live voice or overlay coaching for League of Legends and other PC games | PC | overwolf.com/app/gamer_republic-statup.gg; op.gg/ai |
| GGQ (Intel) | A companion with voice and visual tips. It reports lower latency by moving work to the CPU and NPU | PC | game.intel.com/stories/a-good-companion-ggq |
| Xbox Copilot for Gaming | A second screen in the Xbox mobile app while you play | Phone as a second screen | techcrunch.com/2025/03/13/xbox-debuts-a-new-ai-powered-gaming-companion |
| Google Play Games Sidekick | An in-game overlay (Gemini Live) for games installed from Play | Android | 9to5google.com/2025/09/23/play-games-sidekick-gemini-live |

**What was not found:** no source described a live overlay coach for a **mobile MOBA** such as Mobile Legends. No public Razer API for match coaching was found. Sphynx uses none and claims none.

## 2. Requirements taken from the sources

| # | Requirement | Seen in | Where Sphynx has it |
|---|---|---|---|
| R1 | Advice in the game, without leaving it (overlay) | AVA, Co-AI, SenpAI, Sidekick | The floating panel (`controller/OverlayManager`), coach lines (Phase 12 C4) |
| R2 | Read only the screen; never the game process or memory | SenpAI; the game's terms | Screen capture and vision only (`vision/`); no injection |
| R3 | A coach, not automated play | Razer's stated limit | Advice only by default. Supervised mode is off, gated and practice-only; bounded autonomy is locked (Phase 12 C5) |
| R4 | Low latency for live tips | GGQ | The Phase 11 tactical budget (p90 1000 ms), the Phase 10 timing, the GPU switch |
| R5 | Local / on-device inference | G-Assist | Offline-first: LiteRT-LM and llama.cpp on the phone (Phases 6–8) |
| R6 | A review after the match | AVA's coach concept | The post-match review (Phase 12 C6) |
| R7 | Context: what happened and what comes next | AVA (on-screen context) | Match context and context features (Phase 12 C2, V4); the gank warning (V5) |
| R8 | Personal adaptation | GGQ ("personalized") | V6 marks: counting only, off by default, the sample size shown |
| R9 | Voice | AVA, Co-AI, OP.GG, STATUP | **Not in Sphynx.** A possible later item. It is not in the approved roadmap scope, so the owner decides |
| R10 | Honesty about uncertainty | — (rarely stated by the vendors) | Confidence, provenance and experimental labels on every coach line (Phases 12 and 15) |

## 3. On the floating panel (V7)

The gank warning (V5) now also shows on the floating panel during a match, as one short line: `GANK RISK 72% · 3 near (experimental)`. It is advice only and is never acted on.

## 4. Limits of this research

- Vendor pages and press coverage only. The latency, accuracy and coaching quality of these products were **not** measured.
- Product names and availability change fast. This record is dated 2026-11-28.
