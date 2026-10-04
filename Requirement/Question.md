# Clinic System

**The requirement:** A clinic has doctors and patients. A patient books appointments with a doctor; an appointment has a date, a reason and a status. A doctor may have zero or one office. Doctors and specializations have a many-to-many relationship.

    1. Identify the entities nd relationship types(1-1? 1-N? N_N?).
    2. Decide where each foreign key lives, and which N-N must be promoted to an entity.
    3. Verify the generated tables in MySQL Workbench - explain each column to your neighbor.

## API Query Requirements

### Part A

1. Find patients by last name without regard to case, ordered by first name.
2. Find appointments by `AppointmentStatus`, ordered by date ascending.
3. Find appointments between inclusive `startDate` and `endDate` values parsed as `LocalDate` in the controller.
4. Reject an appointment when the doctor already has a non-cancelled appointment on that date; return HTTP 409 with `Doctor is already booked on that date`.

### Part B

1. Find doctors by specialization name without regard to case, joining the specialization collection.
2. Find doctors with no office, ordered by last name.
3. Find specializations whose doctors collection is empty.
4. Find distinct patients with appointments for a doctor; return HTTP 404 with `The doctor with that id does not exist` when the doctor is missing.