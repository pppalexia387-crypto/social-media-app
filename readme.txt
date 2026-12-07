Database Architecture and Deletion Strategy Justification

For the deletion of a user's friendships when a user account is removed,
this project uses explicit deletion within the Application/Service layer instead
of relying on database-level ON DELETE CASCADE.

Justification for explicit service-level deletion:
1. Business Logic Visibility: Handling the deletion explicitly in the Java Service
layer keeps all business rules and data flow visible in the code, rather than hiding
automatic side-effects in the database schema.

2. Extensibility: If future features require side-effects when a friendship ends
(such as sending a notification to the disconnected user, archiving the chat, or
logging the event), it is much easier to implement this if the deletion is
handled step-by-step in the code.

3. Separation of Concerns: It prevents the database from silently modifying data,
ensuring the application remains the single source of truth for complex domain operations.