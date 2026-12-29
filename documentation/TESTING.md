# Testing report (27 December 2026, Linux, JDK 21, compiled for Java 17)
## Passed
34 JUnit tests: first-time registration (validation, restart, no second account, four simultaneous attempts), wrong sign-ins, students refused admin operations, each department matched to its program, routes from stated locations, asking for and changing the location, no carry-over between conversations or restarts, every place except the Back Gate connected, upgrade with backup and unchanged records.
A script clicked through welcome, registration, sign-in, sign-out, relaunch, Academics, chat location choice and the map, and captured screens. The delivered database was upgraded in a copy and its records compared.
## Not tested
IntelliJ IDEA itself; Windows and macOS; the .bat files; admin edit dialogs by hand; mouse drag and wheel; a real walk of any route.
## Limits
Paths come from a hand drawing, so distances and turns are approximate. A department's program is the academic record with the same name. Typed Amharic is understood only partly; the location list works in Amharic.
