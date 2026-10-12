****# Clinic Management REST API

A beginner-friendly Spring Boot application for managing patients, doctors, offices, specializations, and appointments in a clinic.

This project uses Spring Boot, Spring Data JPA, and PostgreSQL to expose a REST API for common clinic operations.

## Table of Contents

- [Overview](#overview)
- [Project Structure](#project-structure)
- [Technology Stack](#technology-stack)
- [Prerequisites](#prerequisites)
- [Database Setup](#database-setup)
- [Run the Application](#run-the-application)
- [ERD / Database Model](#erd--database-model)
- [API Endpoints](#api-endpoints)
- [Request and Response Examples](#request-and-response-examples)
- [Error Handling](#error-handling)
- [Testing with Postman](#testing-with-postman)
- [Troubleshooting](#troubleshooting)
- [Notes for Beginners](#notes-for-beginners)

## Overview

The app models a small clinic system with six main tables:

- `office`
- `doctor`
- `patient`
- `specialization`
- `appointment`
- `doctor_specialization`

### Core relationships

- A doctor may have zero or one office; `officeId` is optional when creating or updating a doctor.
- One patient can have many appointments.
- One doctor can have many appointments.
- One doctor can have many specializations.
- One specialization can belong to many doctors.
- The many-to-many doctor-to-specialization relationship is handled through the junction table `doctor_specialization`.

## Project Structure

```text
clinic/
├── src/
│   ├── main/
│   │   ├── java/com/example/clinic/
│   │   │   ├── controller/
│   │   │   ├── dto/
│   │   │   ├── entity/
│   │   │   ├── exception/
│   │   │   ├── repository/
│   │   │   ├── service/
│   │   │   └── ClinicApplication.java
│   │   └── resources/
│   │       └── application.properties
│   └── test/java/com/example/clinic/
├── Requirement/
├── pom.xml
├── mvnw
├── mvnw.cmd
├── clinic-postman-all-in-one.json
├── README.md
└── target/
```

## Technology Stack

- Java 25
- Spring Boot 4.0.0
- Spring Web MVC
- Spring Data JPA
- Hibernate ORM
- PostgreSQL
- Maven
- Jakarta Validation

## Prerequisites

Before running the project, make sure you have:

- Java 25 installed
- Maven installed
- PostgreSQL installed and running
- A PostgreSQL database named `Clinic`
- A local PostgreSQL user with access to that database

## Database Setup

This application connects to PostgreSQL using the credentials in `src/main/resources/application.properties`.

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/Clinic
spring.datasource.username=postgres
spring.datasource.password=${DB_PASSWORD}
```

### Important

You must set the `DB_PASSWORD` environment variable before starting the app.

For example on Linux/macOS:

```bash
export DB_PASSWORD='your_postgres_password'
```

Then run:

```bash
./mvnw spring-boot:run
```

If `DB_PASSWORD` is missing, the app will fail to connect to PostgreSQL.

## Run the Application

From the project root:

```bash
./mvnw clean package -DskipTests
java -jar target/clinic-0.0.1-SNAPSHOT.jar
```

Or run directly with Maven:

```bash
cd /home/victoire/Desktop/My_Projects/clinic
export DB_PASSWORD='your_postgres_password'
./mvnw spring-boot:run
```

If port 8080 is already in use, stop the old process first:

```bash
lsof -t -i :8080 | xargs -r kill -9
```

By default, the API starts on:

```text
http://localhost:8080
```

## ERD / Database Model

The application uses these tables and relationships:

### 1) Office

- `office_id` (PK)
- `room_number`

### 2) Doctor

- `doctor_id` (PK)
- `full_name`
- `first_name`
- `last_name`
- `office_id` (nullable FK to `office.office_id`)

### 3) Patient

- `patient_id` (PK)
- `full_name`
- `first_name`
- `last_name`

### 4) Specialization

- `specialization_id` (PK)
- `name`

### 5) Appointment

- `appointment_id` (PK)
- `patient_id` (FK to `patient.patient_id`)
- `doctor_id` (FK to `doctor.doctor_id`)
- `date`
- `reason`
- `status`

### 6) DoctorSpecialization

- `doctor_id` (FK to `doctor.doctor_id`)
- `specialization_id` (FK to `specialization.specialization_id`)
- Composite primary key: (`doctor_id`, `specialization_id`)

## API Endpoints

All API routes are under `/api`.

### Offices

| Method | Endpoint | Description |
| --- | --- | --- |
| POST | `/api/offices` | Create an office |
| GET | `/api/offices` | Get all offices |
| GET | `/api/offices/free` | Get unassigned offices ordered by room number |
| GET | `/api/offices/{id}` | Get office by id |
| PUT | `/api/offices/{id}` | Update office |
| DELETE | `/api/offices/{id}` | Delete office |

### Patients

| Method | Endpoint | Description |
| --- | --- | --- |
| POST | `/api/patients` | Create a patient |
| GET | `/api/patients` | Get all patients |
| GET | `/api/patients/{id}` | Get patient by id |
| GET | `/api/patients/last-name/{lastName}` | Find patients by last name, case-insensitive and first-name sorted |
| GET | `/api/patients/frequent?minAppointments=N` | Get patients meeting the appointment-count threshold, most appointments first |
| GET | `/api/patients/{ssNumber}/upcoming` | Get today's and future SCHEDULED or CONFIRMED appointments, ordered by date |
| PUT | `/api/patients/{id}` | Update patient |
| DELETE | `/api/patients/{id}` | Delete patient |

### Doctors

| Method | Endpoint | Description |
| --- | --- | --- |
| POST | `/api/doctors` | Create a doctor |
| GET | `/api/doctors` | Get all doctors |
| GET | `/api/doctors/specialization/{specializationName}` | Get doctors holding a specialization, case-insensitive |
| GET | `/api/doctors/without-office` | Get doctors without an office, sorted by last name |
| GET | `/api/doctors/search?name=gis` | Search first and last names without case sensitivity, sorted by last name |
| GET | `/api/doctors/{doctorId}/agenda?date=YYYY-MM-DD` | Get a doctor's appointments for a date, excluding CANCELLED appointments |
| GET | `/api/doctors/workload?start=YYYY-MM-DD&end=YYYY-MM-DD` | Get doctors with completed appointments in the date range, most appointments first |
| PUT | `/api/doctors/{doctorId}/specializations/{specializationId}` | Add a specialization to a doctor |
| DELETE | `/api/doctors/{doctorId}/specializations/{specializationId}` | Remove a specialization from a doctor |
| PATCH | `/api/doctors/{doctorId}/office?officeNumber=104` | Move a doctor to an unoccupied office |
| GET | `/api/doctors/{id}` | Get doctor by id |
| GET | `/api/doctors/{id}/patients` | Get distinct patients who have appointments with the doctor |
| PUT | `/api/doctors/{id}` | Update doctor |
| DELETE | `/api/doctors/{id}` | Delete doctor |

### Specializations

| Method | Endpoint | Description |
| --- | --- | --- |
| POST | `/api/specializations` | Create a specialization |
| GET | `/api/specializations` | Get all specializations |
| GET | `/api/specializations/unoffered` | Get specializations held by no doctors |
| GET | `/api/specializations/{id}` | Get specialization by id |
| PUT | `/api/specializations/{id}` | Update specialization |
| DELETE | `/api/specializations/{id}` | Delete specialization |

### Appointments

| Method | Endpoint | Description |
| --- | --- | --- |
| POST | `/api/appointments/save` | Save an appointment (date must not be in the past; status starts as SCHEDULED) |
| GET | `/api/appointments` | Get all appointments |
| GET | `/api/appointments/{id}` | Get appointment by id |
| PATCH | `/api/appointments/{id}/status?status=COMPLETED` | Apply a permitted appointment status transition |
| PATCH | `/api/appointments/{id}/reschedule?newDate=2026-10-30` | Reschedule a non-final appointment |
| GET | `/api/appointments/counts-by-status` | Get `[status, count]` rows for statuses with appointments |
| GET | `/api/appointments/busiest-office` | Get the busiest office and its appointment count, or the empty-result message |
| GET | `/api/appointments/status/{status}` | Get appointments with an enum status, earliest date first |
| GET | `/api/appointments/date-range?startDate=YYYY-MM-DD&endDate=YYYY-MM-DD` | Get appointments in an inclusive date range, earliest first |
| GET | `/api/appointments/doctor/{doctorId}/pending` | Get a doctor's PENDING appointments, ordered by date ascending |
| GET | `/api/appointments/past-pending` | Get past PENDING appointments with patient name, doctor name, and date |
| GET | `/api/appointments/counts-by-doctor` | Get appointment counts for all doctors, busiest first |
| GET | `/api/appointments/specialization/{specializationId}` | Get appointments for doctors with the specified specialization |
| GET | `/api/appointments/doctor/{doctorId}/page?page=1&size=10` | Get a doctor's appointments paginated by date ascending |
| PATCH | `/api/appointments/doctor/{doctorId}/absence?date=YYYY-MM-DD` | Cancel that doctor's appointments on the date, except COMPLETED |
| DELETE | `/api/appointments/cancelled/before?beforeDate=YYYY-MM-DD` | Delete cancelled appointments strictly before the date and return the deleted count |
| PUT | `/api/appointments/{id}` | Update appointment |
| DELETE | `/api/appointments/{id}` | Delete appointment |

### Prescriptions

| Method | Endpoint | Description |
| --- | --- | --- |
| POST | `/api/prescriptions/save?appointmentId={appointmentId}` | Save a prescription for a completed appointment |
| GET | `/api/prescriptions/appointment/{appointmentId}` | Get prescriptions for an appointment |
| GET | `/api/prescriptions/patient/{ssNumber}` | Get a patient's prescription history, newest first |
| GET | `/api/prescriptions/stats/top-medicines` | Get medicines grouped by prescription count, most prescribed first |
| PUT | `/api/prescriptions/update/{id}` | Update prescription medicine, dosage, and duration |
| DELETE | `/api/prescriptions/delete/{id}` | Delete a prescription |

### Dashboard

| Method | Endpoint | Description |
| --- | --- | --- |
| GET | `/api/dashboard/summary` | Get patient, doctor, free-office, today's appointment, scheduled appointment, and prescription counts |

### Doctor-Specialization Links

| Method | Endpoint | Description |
| --- | --- | --- |
| POST | `/api/doctor-specializations` | Link a doctor to a specialization |
| GET | `/api/doctor-specializations` | Get all doctor-specialization links |
| DELETE | `/api/doctor-specializations/{doctorId}/{specializationId}` | Remove a link |

### Doctor Specializations and Office Assignment

- Adding a specialization preserves the doctor's other links. The request returns HTTP 200 with `Specialization added to the doctor`; a duplicate returns HTTP 409 with `The doctor already has that specialization`.
- Removing a specialization removes only its doctor-specialization link, not the specialization record. A successful request returns HTTP 200 with `Specialization removed from the doctor`; a missing link returns HTTP 409 with `The doctor does not have that specialization`.
- Missing doctors return HTTP 404 with `The doctor with that id does not exist`; missing specializations return HTTP 404 with `The specialization with that id does not exist`.
- `GET /api/offices/free` uses offices with no assigned doctor, ordered by `roomNumber`.
- `PATCH /api/doctors/{doctorId}/office?officeNumber=104` looks up `officeNumber` using the Office entity's `roomNumber`. A missing doctor returns HTTP 404 with `The doctor with that id does not exist`; a missing office returns HTTP 404 with `The office with that number does not exist`; an office assigned to another doctor returns HTTP 409 with `The office is already occupied`. Success returns HTTP 200 with `Office changed successfully`.

### Part A Query Rules

- Patient last-name matching ignores letter case and sorts by first name ascending. New requests can supply `firstName` and `lastName`; legacy `fullName` requests remain accepted and use the final whitespace-separated word as the last name. Existing patient rows are backfilled at application startup.
- Appointment statuses are `SCHEDULED`, `CONFIRMED`, `PENDING`, `COMPLETED`, and `CANCELLED`. Status queries sort by appointment date ascending.
- New appointments are saved as `SCHEDULED` regardless of the status in the request, and dates before today are rejected.
- Status changes allow `SCHEDULED` to `CONFIRMED` or `CANCELLED`, and `CONFIRMED` to `COMPLETED` or `CANCELLED`. `COMPLETED` and `CANCELLED` are final. The general appointment update endpoint enforces the same transition rules.
- Rescheduling rejects completed or cancelled appointments, past dates, and dates where the doctor has another non-cancelled appointment. A successful reschedule sets the status back to `SCHEDULED`.
- Prescriptions have UUID identifiers and belong to an appointment. They can only be created for completed appointments; their issue date is set to today. Appointment deletion returns HTTP 409 while prescriptions remain linked. `Patient.ssNumber` is nullable for existing patients and can be supplied in patient create/update request bodies.
- The date-range endpoint parses ISO `yyyy-MM-dd` request parameters in the controller. Both the start and end dates are included; invalid or reversed ranges return HTTP 400.
- A doctor cannot receive a second non-cancelled appointment on the same date. A cancelled appointment does not reserve the date. Conflicts return HTTP 409 with the message `Doctor is already booked on that date`.

### Part B Query Rules

- Doctor/specialization matching joins the doctor's specialization collection and ignores letter case.
- Doctors without an office are ordered by persisted last name. Legacy `fullName` values are split at the final whitespace to backfill first and last names; explicit `firstName` and `lastName` inputs are also supported.
- The unoffered-specialization query uses the empty `Specialization.doctors` collection. A specialization such as Neurology appears when no doctor is linked to it.
- A doctor's patients are returned once each even when they have multiple appointments. An unknown doctor id returns HTTP 404 with `The doctor with that id does not exist`.
- Direct doctor/specialization collections are read-only views of `doctor_specialization`; `DoctorSpecializationService` remains the writer. Existing PostgreSQL installations are migrated to allow a null `doctor.office_id`.

### Part C Query Rules

- Status counts return one `[AppointmentStatus, Long]` row per status present in the appointment table; statuses with no rows are omitted.
- Frequent patients are returned as Patient entities when appointment count is at least `minAppointments`, ordered by count descending.
- The busiest-office query returns one row ordered by appointment count descending. The current Office model has no separate name field, so the response contains `officeId`, `roomNumber`, and `appointmentCount`. With no appointments, it returns `No appointments yet`.
- Marking a doctor absent runs one transactional JPQL bulk update for the doctor/date, leaves COMPLETED and already-CANCELLED appointments unchanged, and returns `<count> appointments cancelled`.

### Part D Query Rules

- Doctor appointments are returned as `Page<Appointment>`. The controller builds the `Pageable` from the doctor id, one-based page number, and page size; the JSON page response includes `totalPages` and `totalElements`.
- Old-cancellation cleanup runs one transactional JPQL bulk DELETE for CANCELLED appointments with a date strictly before `beforeDate`. It returns `<count> appointments deleted` using the affected-row count.

## Request and Response Examples

### Create office

Request:

```http
POST /api/offices
Content-Type: application/json
```

```json
{
  "roomNumber": "Room 101"
}
```

Response:

```json
{
  "officeId": 1,
  "roomNumber": "Room 101"
}
```

### Create patient

Request:

```http
POST /api/patients
Content-Type: application/json
```

```json
{
  "firstName": "Alice",
  "lastName": "Johnson"
}
```

Response:

```json
{
  "patientId": 1,
  "firstName": "Alice",
  "lastName": "Johnson",
  "fullName": "Alice Johnson",
  "appointments": []
}
```

### Create doctor

Request:

```http
POST /api/doctors
Content-Type: application/json
```

```json
{
  "firstName": "Dr.",
  "lastName": "Smith",
  "officeId": 1
}
```

Response:

```json
{
  "doctorId": 1,
  "fullName": "Dr. Smith",
  "firstName": "Dr.",
  "lastName": "Smith",
  "office": {
    "officeId": 1,
    "roomNumber": "Room 101"
  },
  "appointments": []
}
```

### Create specialization

Request:

```http
POST /api/specializations
Content-Type: application/json
```

```json
{
  "name": "Cardiology"
}
```

Response:

```json
{
  "specializationId": 1,
  "name": "Cardiology"
}
```

### Create appointment

Request:

```http
POST /api/appointments
Content-Type: application/json
```

```json
{
  "patientId": 1,
  "doctorId": 1,
  "date": "2026-09-20",
  "reason": "Regular checkup",
  "status": "SCHEDULED"
}
```

Response:

```json
{
  "appointmentId": 1,
  "patient": {
    "patientId": 1,
    "fullName": "Alice Johnson"
  },
  "doctor": {
    "doctorId": 1,
    "fullName": "Dr. Smith"
  },
  "date": "2026-09-20",
  "reason": "Regular checkup",
  "status": "SCHEDULED"
}
```

### Link doctor to specialization

Request:

```http
POST /api/doctor-specializations
Content-Type: application/json
```

```json
{
  "doctorId": 1,
  "specializationId": 1
}
```

Response:

```json
{
  "id": {
    "doctorId": 1,
    "specializationId": 1
  },
  "doctor": {
    "doctorId": 1,
    "fullName": "Dr. Smith"
  },
  "specialization": {
    "specializationId": 1,
    "name": "Cardiology"
  }
}
```

## Error Handling

The API returns structured JSON errors.

Example error response:

```json
{
  "timestamp": "2026-09-20T12:00:00",
  "status": 404,
  "error": "Not Found",
  "message": "Patient not found with id: 99",
  "path": "/api/patients/99"
}
```

### Common error cases

- Invalid request body fields
- Missing required values
- Referencing a non-existent doctor, patient, office, or specialization
- Duplicate doctor-specialization link
- Duplicate resource creation (same room number, same patient name, or a doctor already booked on that date)

### Duplicate prevention rules

The service layer now validates repeated create requests before saving to the database so the API returns a clear error instead of a database constraint failure.

Examples:

- a room number cannot be created twice
- a patient with the same full name cannot be created twice
- a doctor cannot be created twice for the same office with the same full name
- a doctor may be created without an office
- a specialization name cannot be duplicated
- a doctor cannot have overlapping non-cancelled appointments on the same date; the API returns HTTP 409 with `Doctor is already booked on that date`

## Testing with Postman

This project includes one ready-to-import Postman collection:

- `clinic-postman-all-in-one.json`

### How to use it

1. Open Postman.
2. Click Import.
3. Select `clinic-postman-all-in-one.json` from the project root.
4. Make sure the API is running at `http://localhost:8080`.
5. Run the full lifecycle flow in the collection.

This collection creates, reads, updates, and deletes the required records while reusing dynamic IDs automatically.

## Troubleshooting

### 1) App fails to start with a PostgreSQL error

Make sure you exported the password in the same terminal before starting the app:

```bash
export DB_PASSWORD='Ushindi@123!'
./mvnw spring-boot:run
```

If the error says `password authentication failed for user "postgres"`, the password is wrong or not exported in that shell.

### 2) Port 8080 already in use

Stop the existing Java process:

```bash
lsof -t -i :8080 | xargs -r kill -9
```

Then start the app again.

### 3) Tables are not created

Check that:

- PostgreSQL is running
- The `Clinic` database exists
- Your user has permission to create tables
- `spring.jpa.hibernate.ddl-auto=update` is enabled

### 4) 404 or 400 errors

Check whether:

- The resource ID exists
- The request JSON matches the DTO fields exactly
- Required fields are not missing
- The same record is being created twice

### 5) Recursion or nested JSON issues

The project uses `@JsonIgnore` on some bidirectional relationships to prevent infinite recursion when serializing entity objects.

### 6) Deleting an office that is still assigned to a doctor

This API blocks office deletion when a doctor still references that office. The delete request returns a `409 Conflict` to protect the database integrity.

Example response:

```json
{
  "path": "/api/offices/9",
  "error": "Conflict",
  "message": "Cannot delete office with id 9 because it is assigned to one or more doctors.",
  "status": 409
}
```

To delete the office safely:

1. Find the doctor assigned to that office with `GET /api/doctors`.
2. Reassign the doctor to a different office using `PUT /api/doctors/{id}`.
3. Delete the office with `DELETE /api/offices/{id}`.

Example:

```http
PUT /api/doctors/5
Content-Type: application/json
```

```json
{
  "fullName": "Dr. Smith",
  "officeId": 3
}
```

Then:

```http
DELETE /api/offices/9
```

If the office is no longer linked to any doctor, the API returns:

```json
{
  "message": "Office deleted successfully.",
  "officeId": "9"
}
```

## Notes for Beginners

- Controllers are the API entry points.
- Services contain the business logic.
- Repositories talk to the database.
- DTOs are used for request validation.
- Entities are database models.
- Exceptions are centralized in `GlobalExceptionHandler`.

This is a clean layered architecture: Controller → Service → Repository → Database.

## Summary

This project demonstrates how to build a small, real-world clinic management API using Spring Boot and JPA. It covers the main CRUD operations for the clinic domain and shows how to model one-to-one, one-to-many, and many-to-many relationships in a relational database.

If you are learning Java + Spring Boot, this project is a great example of:

- REST API design
- Entity modeling
- Database relationships
- Validation
- Exception handling
- PostgreSQL integration

---

Created for the Clinic Management REST API in this workspace.

**Author: *@ub-victor***
