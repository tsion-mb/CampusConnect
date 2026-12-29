# OOP concepts
| Concept | Where |
|---|---|
| Encapsulation | `InformationItem` private fields with validating setters; `CampusLocation` final fields checked in the constructor |
| Inheritance | `AcademicInfo`, `FacilityInfo`, `StudentServiceInfo` extend `InformationItem`; every screen extends `Page` |
| Polymorphism | `getCategory()` overrides used through `InformationItem` references; `MainFrame` calls `refresh()` on any `Page`; `QuestionMatcher` ranks any `Matchable` |
| Abstraction | Abstract `InformationItem` and `Page`; interfaces `Matchable` and `RowMapper`; repositories hide SQL |
| Separation of duties | Packages `model`, `data`, `service`, `ui`, `app` |

## Team areas (from the structure guide)
| Member | Classes to study and explain |
|---|---|
| Hasset | `model` |
| Muktar | `data` |
| Oliyad | `QuestionMatcher`, `ChatbotService` |
| Tsion | `app`, `ui` |
| Mustefa | `AdminService` |

This version was rebuilt with AI assistance. Read your area before presenting, and follow your instructor's rules on disclosing that help.
