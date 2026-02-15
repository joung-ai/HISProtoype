# NeuroHIS Backend API Server

Store-and-Forward Sync Engine for HISTablet - The "Web Brain" that receives clinical data from tablets.

## Quick Start

```bash
# Install dependencies
npm install

# Start the server
npm start

# Or with auto-reload during development
npm run dev
```

Server runs on `http://localhost:3000`

## Demo Credentials

| Username | Password      | Role       |
|----------|---------------|------------|
| doctor   | password123   | ATTENDING  |
| nurse    | password123   | RN         |

## API Endpoints

### Authentication
- `POST /api/v1/auth/login` - Login and get JWT tokens
- `POST /api/v1/auth/refresh` - Refresh access token
- `POST /api/v1/auth/logout` - Logout and invalidate session
- `GET /api/v1/auth/validate` - Validate current token

### Patients
- `POST /api/v1/patients` - Create new patient
- `GET /api/v1/patients/:mrn` - Get patient by MRN
- `POST /api/v1/patients/search` - Search patients

### Encounters
- `POST /api/v1/encounters` - Create encounter
- `POST /api/v1/encounters/:id/close` - Close/discharge encounter
- `GET /api/v1/encounters/:id/transmission-status` - Check lock status

### Observations (Vitals)
- `POST /api/v1/observations` - Submit batch vitals
- `POST /api/v1/observations/critical` - Submit critical vital alert

### Medications
- `POST /api/v1/medications` - Submit prescriptions
- `PUT /api/v1/medications/:id` - Update/cancel medication

### Clinical Notes
- `POST /api/v1/notes` - Upload clinical note
- `PUT /api/v1/notes/:id/sign` - Sign clinical note

### Claims (PhilHealth)
- `POST /api/v1/claims/philhealth` - Submit CF4 claim
- `GET /api/v1/claims/:id/status` - Check claim status

### Sync (Store-and-Forward)
- `POST /api/v1/sync/packet` - Upload complete patient record packet
- `POST /api/v1/sync/verify` - Verify sync checksum
- `GET /api/v1/sync/status` - Get sync status for device

### Reference Data
- `GET /api/v1/ref/icd10?query=` - Search ICD-10 codes
- `GET /api/v1/ref/pndf?query=` - Search PNDF drugs
- `GET /api/v1/ref/rvs?query=` - Search RVS codes

### Audit
- `POST /api/v1/audit` - Upload audit logs (one-way)

### Charges
- `POST /api/v1/charges` - Submit billable charges

## Tiered Sync Priority

| Priority | Items | Retry Strategy | Interval |
|----------|-------|----------------|----------|
| **Critical** | Stat meds, critical vitals | 10 retries, 5s-1h backoff | Every 5 min |
| **High** | Signed notes, discharges | 5 retries, 30s-1h backoff | Every 15 min |
| **Medium** | Patient updates, drafts | 3 retries, 5m-30m backoff | Every 2 hours |
| **Low** | Audit logs, reference data | 1 retry | Every 24 hours |

## Transmission Lock Flow

1. Record created locally → `transmissionStatus = 'LOCAL'`
2. Record queued for sync → `transmissionStatus = 'PENDING'`
3. Record sent to server → `transmissionStatus = 'TRANSMITTED'`, `isEditable = false`
4. Admin can unlock if needed (with audit trail)

## Database

SQLite database stored at `./neurohis.db`. Tables include:
- `users`, `sessions` - Authentication
- `patients`, `encounters` - Clinical data
- `observations`, `medications`, `clinical_notes` - Clinical records
- `claims`, `charges` - Billing
- `sync_packets`, `audit_logs` - Sync tracking
- `icd10_codes`, `pndf_drugs`, `rvs_codes` - Reference data

## Connecting from Android Tablet

Update the base URL in `NetworkModule.kt`:

```kotlin
private const val HIS_SYSTEM_BASE_URL = "http://<your-server-ip>:3000/api/v1/"
```

For local development with Android emulator, use `10.0.2.2` instead of `localhost`.

## PhilHealth Integration Notes

- CF4 claims are queued locally and submitted to PhilHealth eClaims portal
- PNDF drug formulary is seeded with common medications
- ICD-10 and RVS codes are pre-loaded for common diagnoses/procedures
