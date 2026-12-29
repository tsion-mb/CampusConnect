# Architecture

`ui` (screens) -> `service` (matching, chatbot, admin rules) -> `data` (JDBC) -> SQLite. `model` is shared. `app` wires it up.

## Technology choice
Java Swing with a custom-painted design system (Graphite & Terracotta by default). It matches the team's structure guide, is part of the JDK, and one jar runs on any operating system. JavaFX needs separate platform-specific libraries, which makes demonstration on another computer harder. FlatLaf is not used.

## Database
| Table | Holds |
|---|---|
| institutions | Name of each institution |
| information | Academic, facility and service records (category column picks the subclass), optional location link |
| locations | Places, optional coordinates, verified flag |
| location_aliases | Other names for a place |
| conversations, messages | Chat history |
| path_nodes, path_segments | Walking network |
| campus_maps | Map name, version and asset reference |
| settings | Walking speed |
| calendar_events, meal_times | Academic dates and dining hall times |
| questions, departments, contacts | Question bank, departments and contact cards |
| admin_users | Username, salt, PBKDF2 hash |
| unanswered_questions | Questions with no confident answer, with a count |

Academic, facility and service records share one table because their fields are identical.
Adding another institution later has a column ready (`institution_id`), but the screens currently show SIT only and do not filter by it.

## Chatbot
Text is normalised (case, punctuation, plurals, synonyms, "05" = "5"). Multi-word phrases score 2 per word, a keyword 2.5, a one-typo keyword 2.0, a title word 1. Below 2.0 the bot says it does not know and logs the question.

## Where the documents differed
| Topic | Documents | Decision |
|---|---|---|
| UI | Guide: Swing. Brief: choose | Swing |
| Database | Guide: one table. Brief: normalised | Several tables |
| Admin login | Not in guide. Brief: required | Added |
| Campus size | Official pages have shown 50 and 70 hectares | 70, from the current page |
| Number of departments | One news page lists five; others list six | Six |
