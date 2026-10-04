```mermaid
erDiagram
    PATIENT ||--o{ APPOINTMENT : "books (1-N)"
    DOCTOR ||--o{ APPOINTMENT : "has (1-N)"
    DOCTOR o|--o| OFFICE : "assigned office (optional 1-1)"
    DOCTOR ||--o{ DOCTOR_SPECIALIZATION : "has (N-N)"
    SPECIALIZATION ||--o{ DOCTOR_SPECIALIZATION : "belongs to (N-N)"

    PATIENT {
        int patient_id PK
        string full_name
        string first_name
        string last_name
    }
    DOCTOR {
        int doctor_id PK
        string full_name
        string first_name
        string last_name
        int office_id FK "nullable"
    }
    APPOINTMENT {
        int appointment_id PK
        int patient_id FK
        int doctor_id FK
        date date
        string reason
        AppointmentStatus status
    }
    OFFICE {
        int office_id PK
        string room_number
    }
    SPECIALIZATION {
        int specialization_id PK
        string name
    }
    DOCTOR_SPECIALIZATION {
        int doctor_id PK, FK
        int specialization_id PK, FK
    }
```
