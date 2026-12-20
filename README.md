# LHM – Issue Repeat Prescription (ASE Assignment 2)

Java 17 implementation of the "Issue Repeat Prescription" use case from the
Assignment 1 UML design for LH Medical Company. This is a standard NetBeans
**Java with Ant** project.

## Open in NetBeans

1. Unzip, then File → Open Project → select the `LHMRepeatPrescription` folder → Open Project.
2. JUnit 4 and Hamcrest are bundled with NetBeans; nothing is downloaded.
3. If NetBeans reports a missing Java platform: right-click the project → Resolve Problems
   (or Properties → Libraries → Java Platform → any JDK 17 or later).

## Run the demonstration

Right-click the project → **Run** (F6). Main class: `lhm.app.Main`.
Or Source Packages → `lhm.app` → `Main.java` → right-click → **Run File** (Shift+F6).

## Run the tests (JUnit 4)

- All tests: right-click the project → **Test** (Alt+F6) → 52 tests pass.
- One class: Test Packages → `lhm` → right-click a test → **Test File** (Ctrl+F6).
- `AllTestsSuite` runs all five test classes.

## Folders

| Folder | Contents |
| --- | --- |
| `src/lhm/app` | `Main` demo, `SeedData` |
| `src/lhm/system` | `LHMSystem` facade (system class), `SafetyChecker` |
| `src/lhm/model` | Domain classes from the A1 class diagram |
| `src/lhm/payment` | Bridge pattern: `Payment` × `PaymentGateway` |
| `src/lhm/events` | Observer pattern: `NotificationService`, `AuditLog` |
| `src/lhm/ocl` | `Ocl` helper and `OclViolationException` (business rules BR01–BR15) |
| `test/lhm` | 52 JUnit 4 tests and `Fixtures` seed data |
