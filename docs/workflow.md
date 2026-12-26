# Original-to-output workflow

```mermaid
flowchart TD
    A[input/practice-data.csv] --> B[MovementCsvReader validates the file]
    B --> C[StockDatabase.process: begin transaction]
    C --> D{movement_id already saved?}
    D -- yes --> S[SKIPPED]
    D -- no --> E[Read balance, apply stock rules]
    E --> F[Save balance if applied, save movement]
    F -- success --> G[COMMIT]
    F -- error --> H[ROLLBACK]
    G --> I[Export to output/*.csv]
```
