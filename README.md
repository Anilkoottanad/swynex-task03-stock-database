# Task 03: Persist records in database

Swynex Java Developer Internship (simulated warehouse project). All data is synthetic.

## Deliverables
| What | Where |
|---|---|
| Database-backed application | `src/warehouse/` (database code in `StockDatabase.java`) |
| Original input (unchanged) | `input/practice-data.csv`, `input/data-dictionary.csv` |
| Output | `output/balances.csv`, `output/movement-log.csv` |
| Validation results and test log | `evidence/` |
| Workflow | `docs/workflow.md` |

## Tools
Java 21 (tested on Linux) and the H2 database 2.4.240, included in `lib/`. H2 is an open source library (MPL 2.0 or EPL 1.0, https://h2database.com). No database server or installation is needed.

## How to run
Windows: double-click `run.bat`. Linux or macOS: `sh run.sh`.
The script deletes the old `data` folder, compiles, imports the CSV twice and runs the tests.

## Database
| Table | Columns | Rules |
|---|---|---|
| balances | sku, warehouse, balance | primary key (sku, warehouse), balance >= 0 |
| movements | movement_id, sku, direction, quantity, warehouse, status, balance_after, reason | primary key movement_id, direction in/out, quantity > 0 |

- All values are passed with `PreparedStatement` parameters.
- Each movement is one transaction: balance and movement record are committed together or rolled back together.
- A movement ID already in the database is skipped, so importing twice changes nothing.

## Result for the practice data
First run: 17 applied, 7 rejected. Second run: 24 skipped. Total stock is 85.

## Assumptions
- Balances start at 0, because the data has no opening stock.
- Movements are processed in file order.
- An invalid or missing value rejects the whole file before anything is saved.
- A rejected movement is saved with its reason and is not retried.

## Limitations
- Designed for one program using the database at a time.
- Each movement commits separately, so a database failure part way leaves earlier movements saved; running again skips them.
- The local H2 database uses the default user with an empty password. It is for practice only.
- The CSV reader does not support quoted fields.

## Changes from Task 02
Added `StockDatabase`. `Main` now saves to the database and exports from it. `MovementService` gained `restore`, to start from a saved balance. The stock rules are unchanged.
The `input/synthetic-T0*.csv` files are synthetic and created by the test runner.
