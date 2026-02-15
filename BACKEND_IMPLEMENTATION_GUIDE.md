# HISSystem Backend Implementation Guide

This guide helps you implement the HISSystem backend to integrate with the HISTablet Android application.

---

## Quick Start

### Base Configuration

**Base URL**: `http://localhost:3000/api/v1` (development)
**Production**: `https://hissystem.hospital.local/api/v1`

All endpoints follow REST conventions and return JSON responses in the standard envelope format:

```json
{
  "success": true/false,
  "data": { ... },
  "error": { "code": "ERROR_CODE", "message": "..." },
  "meta": { "timestamp": "ISO8601", "version": "1.0" }
}
```

---

## Authentication Flow

### 1. JWT Token Implementation

**Algorithm**: HS256 (HMAC with SHA-256)
**Secret Key**: Store securely in environment variables

**JWT Payload Structure**:
```json
{
  "userId": "DR123",
  "name": "Dr. Juan Dela Cruz",
  "role": "ATTENDING",
  "facilityId": "HOSP001",
  "deviceId": "TABLET_05",
  "iat": 1706500000,
  "exp": 1706500900
}
```

**Token Expiry**:
- Access Token: 15 minutes (900 seconds)
- Refresh Token: 7 days (604800 seconds)

### 2. Implementation Example (Node.js/Express)

```javascript
const jwt = require('jsonwebtoken');
const bcrypt = require('bcrypt');

const JWT_SECRET = process.env.JWT_SECRET;
const JWT_REFRESH_SECRET = process.env.JWT_REFRESH_SECRET;

// POST /auth/login
app.post('/api/v1/auth/login', async (req, res) => {
  const { username, password, deviceId, facilityId } = req.body;

  // 1. Validate credentials
  const user = await db.query(
    'SELECT * FROM users WHERE username = ?',
    [username]
  );

  if (!user || !await bcrypt.compare(password, user.passwordHash)) {
    return res.status(401).json({
      success: false,
      error: {
        code: 'AUTH_FAILED',
        message: 'Invalid credentials',
        timestamp: new Date().toISOString()
      }
    });
  }

  // 2. Generate tokens
  const accessToken = jwt.sign(
    {
      userId: user.id,
      name: user.name,
      role: user.role,
      facilityId: facilityId,
      deviceId: deviceId
    },
    JWT_SECRET,
    { expiresIn: '15m' }
  );

  const refreshToken = jwt.sign(
    { userId: user.id, deviceId: deviceId },
    JWT_REFRESH_SECRET,
    { expiresIn: '7d' }
  );

  // 3. Store refresh token
  await db.query(
    'INSERT INTO refresh_tokens (token, user_id, device_id, expires_at) VALUES (?, ?, ?, ?)',
    [refreshToken, user.id, deviceId, new Date(Date.now() + 7 * 24 * 60 * 60 * 1000)]
  );

  // 4. Return response
  res.json({
    success: true,
    data: {
      accessToken,
      refreshToken,
      expiresIn: 900,
      refreshExpiresIn: 604800,
      user: {
        userId: user.id,
        name: user.name,
        role: user.role,
        facilityId: facilityId,
        permissions: await getPermissions(user.role)
      }
    }
  });
});

// Middleware: Verify JWT
function authenticateToken(req, res, next) {
  const authHeader = req.headers['authorization'];
  const token = authHeader && authHeader.split(' ')[1];

  if (!token) {
    return res.status(401).json({
      success: false,
      error: { code: 'TOKEN_MISSING', message: 'No token provided' }
    });
  }

  jwt.verify(token, JWT_SECRET, (err, user) => {
    if (err) {
      return res.status(401).json({
        success: false,
        error: { code: 'TOKEN_INVALID', message: 'Invalid or expired token' }
      });
    }
    req.user = user;
    next();
  });
}
```

---

## Database Schema Recommendations

### Core Tables

```sql
-- Users & Authentication
CREATE TABLE users (
  id VARCHAR(50) PRIMARY KEY,
  username VARCHAR(100) UNIQUE NOT NULL,
  password_hash VARCHAR(255) NOT NULL,
  name VARCHAR(200) NOT NULL,
  role VARCHAR(50) NOT NULL,
  facility_id VARCHAR(50),
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE refresh_tokens (
  id INT AUTO_INCREMENT PRIMARY KEY,
  token TEXT NOT NULL,
  user_id VARCHAR(50),
  device_id VARCHAR(50),
  expires_at TIMESTAMP,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (user_id) REFERENCES users(id)
);

-- Patients
CREATE TABLE patients (
  id VARCHAR(50) PRIMARY KEY,
  mrn VARCHAR(50) UNIQUE NOT NULL,
  first_name VARCHAR(100),
  middle_name VARCHAR(100),
  last_name VARCHAR(100),
  date_of_birth DATE,
  gender VARCHAR(20),
  blood_type VARCHAR(10),
  contact_number VARCHAR(20),
  philhealth_number VARCHAR(50),
  allergies JSON, -- Array of allergy strings
  address JSON, -- Address object
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

-- Encounters
CREATE TABLE encounters (
  id VARCHAR(50) PRIMARY KEY,
  client_encounter_id VARCHAR(50), -- From tablet
  patient_mrn VARCHAR(50),
  encounter_type VARCHAR(50),
  chief_complaint TEXT,
  admission_datetime TIMESTAMP,
  discharge_datetime TIMESTAMP,
  status VARCHAR(50),
  attending_physician VARCHAR(50),
  facility_id VARCHAR(50),
  department VARCHAR(100),
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (patient_mrn) REFERENCES patients(mrn)
);

-- Observations (Vitals)
CREATE TABLE observations (
  id VARCHAR(50) PRIMARY KEY,
  client_observation_id VARCHAR(50),
  encounter_id VARCHAR(50),
  patient_mrn VARCHAR(50),
  type VARCHAR(50), -- BLOOD_PRESSURE, TEMPERATURE, etc.
  value VARCHAR(100),
  unit VARCHAR(20),
  taken_by VARCHAR(50),
  recorded_at TIMESTAMP,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (encounter_id) REFERENCES encounters(id)
);

-- Medications
CREATE TABLE medications (
  id VARCHAR(50) PRIMARY KEY,
  client_medication_id VARCHAR(50),
  encounter_id VARCHAR(50),
  patient_mrn VARCHAR(50),
  drug_name VARCHAR(200),
  generic_name VARCHAR(200),
  dosage VARCHAR(100),
  route VARCHAR(50),
  frequency VARCHAR(100),
  duration VARCHAR(100),
  quantity INT,
  prescribed_by VARCHAR(50),
  prescribed_at TIMESTAMP,
  status VARCHAR(50),
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (encounter_id) REFERENCES encounters(id)
);

-- Clinical Notes
CREATE TABLE clinical_notes (
  id VARCHAR(50) PRIMARY KEY,
  client_note_id VARCHAR(50),
  encounter_id VARCHAR(50),
  patient_mrn VARCHAR(50),
  note_type VARCHAR(50),
  subjective TEXT,
  objective TEXT,
  assessment TEXT,
  plan TEXT,
  icd10_codes JSON,
  author_id VARCHAR(50),
  status VARCHAR(50),
  signed_at TIMESTAMP,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (encounter_id) REFERENCES encounters(id)
);

-- PhilHealth Claims
CREATE TABLE philhealth_claims (
  id VARCHAR(50) PRIMARY KEY,
  client_claim_id VARCHAR(50),
  encounter_id VARCHAR(50),
  patient_mrn VARCHAR(50),
  philhealth_number VARCHAR(50),
  philhealth_tracking_number VARCHAR(100),
  claim_type VARCHAR(10),
  total_amount DECIMAL(10, 2),
  status VARCHAR(50), -- QUEUED, SUBMITTED, APPROVED, DENIED
  cf4_xml_data TEXT,
  submitted_at TIMESTAMP,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (encounter_id) REFERENCES encounters(id)
);

-- Audit Logs
CREATE TABLE audit_logs (
  id VARCHAR(50) PRIMARY KEY,
  user_id VARCHAR(50),
  user_name VARCHAR(200),
  role VARCHAR(50),
  action VARCHAR(50),
  entity_type VARCHAR(50),
  entity_id VARCHAR(50),
  previous_value TEXT,
  new_value TEXT,
  ip_address VARCHAR(45),
  device_id VARCHAR(50),
  timestamp TIMESTAMP,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Sync Tracking
CREATE TABLE sync_log (
  id INT AUTO_INCREMENT PRIMARY KEY,
  packet_id VARCHAR(50),
  device_id VARCHAR(50),
  records_processed JSON,
  checksum VARCHAR(64),
  checksum_verified BOOLEAN,
  status VARCHAR(50),
  processed_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

---

## Critical Endpoints Implementation

### 1. POST /patients

```javascript
app.post('/api/v1/patients', authenticateToken, async (req, res) => {
  const {
    mrn, firstName, lastName, dateOfBirth, gender,
    bloodType, contactNumber, address, philHealthNumber,
    allergies, createdBy, facilityId, deviceId, syncTimestamp
  } = req.body;

  try {
    // Check for duplicate MRN
    const existing = await db.query(
      'SELECT id FROM patients WHERE mrn = ?',
      [mrn]
    );

    if (existing.length > 0) {
      return res.status(409).json({
        success: false,
        error: {
          code: 'DUPLICATE_MRN',
          message: `Patient with MRN ${mrn} already exists`,
          existingPatientId: existing[0].id
        }
      });
    }

    // Insert patient
    const patientId = generateUUID();
    await db.query(
      `INSERT INTO patients (id, mrn, first_name, last_name, date_of_birth,
       gender, blood_type, contact_number, philhealth_number, allergies, address)
       VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`,
      [patientId, mrn, firstName, lastName, dateOfBirth, gender, bloodType,
       contactNumber, philHealthNumber, JSON.stringify(allergies), JSON.stringify(address)]
    );

    res.status(201).json({
      success: true,
      data: {
        patientId: patientId,
        mrn: mrn,
        status: 'ACTIVE',
        createdAt: new Date().toISOString(),
        syncId: `SYNC_${Date.now()}`
      }
    });

  } catch (error) {
    res.status(500).json({
      success: false,
      error: { code: 'SERVER_ERROR', message: error.message }
    });
  }
});
```

### 2. POST /encounters

```javascript
app.post('/api/v1/encounters', authenticateToken, async (req, res) => {
  const {
    encounterId, patientMrn, encounterType, chiefComplaint,
    admissionDateTime, status, attendingPhysician, facility,
    vitalSigns, createdBy, deviceId
  } = req.body;

  try {
    // Verify patient exists
    const patient = await db.query(
      'SELECT id FROM patients WHERE mrn = ?',
      [patientMrn]
    );

    if (patient.length === 0) {
      return res.status(404).json({
        success: false,
        error: { code: 'PATIENT_NOT_FOUND', message: 'Patient not found' }
      });
    }

    // Insert encounter
    const serverEncounterId = generateUUID();
    await db.query(
      `INSERT INTO encounters (id, client_encounter_id, patient_mrn,
       encounter_type, chief_complaint, admission_datetime, status,
       attending_physician, facility_id, department)
       VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`,
      [serverEncounterId, encounterId, patientMrn, encounterType,
       chiefComplaint, admissionDateTime, status, attendingPhysician,
       facility.facilityId, facility.department]
    );

    // Insert vital signs
    for (const vital of vitalSigns) {
      const obsId = generateUUID();
      await db.query(
        `INSERT INTO observations (id, client_observation_id, encounter_id,
         patient_mrn, type, value, unit, taken_by, recorded_at)
         VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)`,
        [obsId, vital.observationId || obsId, serverEncounterId, patientMrn,
         vital.type, vital.value, vital.unit, vital.takenBy, vital.timestamp]
      );
    }

    res.status(201).json({
      success: true,
      data: {
        encounterId: serverEncounterId,
        clientEncounterId: encounterId,
        patientId: patient[0].id,
        status: status,
        createdAt: new Date().toISOString(),
        syncId: `SYNC_enc_${Date.now()}`
      }
    });

  } catch (error) {
    res.status(500).json({
      success: false,
      error: { code: 'SERVER_ERROR', message: error.message }
    });
  }
});
```

### 3. POST /sync/packet (Critical!)

This is the most important endpoint - handles complete encounter packages.

```javascript
const crypto = require('crypto');

app.post('/api/v1/sync/packet', authenticateToken, async (req, res) => {
  const {
    packetId, packetType, patientMrn, encounterId,
    patient, encounter, observations, medications, notes,
    fpeRecords, checksum, deviceId
  } = req.body;

  const connection = await db.getConnection();

  try {
    await connection.beginTransaction();

    // 1. Verify checksum
    const payloadCopy = { ...req.body };
    delete payloadCopy.checksum;
    const calculatedChecksum = crypto
      .createHash('sha256')
      .update(JSON.stringify(payloadCopy))
      .digest('hex');

    if (calculatedChecksum !== checksum) {
      await connection.rollback();
      return res.status(400).json({
        success: false,
        error: {
          code: 'CHECKSUM_MISMATCH',
          message: 'Data integrity check failed',
          expectedChecksum: checksum,
          receivedChecksum: calculatedChecksum
        }
      });
    }

    // 2. Upsert patient (if included)
    if (patient) {
      await upsertPatient(connection, patient);
    }

    // 3. Upsert encounter
    if (encounter) {
      await upsertEncounter(connection, encounter);
    }

    // 4. Insert observations
    for (const obs of observations || []) {
      await insertObservation(connection, obs, encounterId, patientMrn);
    }

    // 5. Insert medications
    for (const med of medications || []) {
      await insertMedication(connection, med, encounterId, patientMrn);
    }

    // 6. Insert clinical notes
    for (const note of notes || []) {
      await insertClinicalNote(connection, note);
    }

    // 7. Log sync
    await connection.query(
      `INSERT INTO sync_log (packet_id, device_id, records_processed,
       checksum, checksum_verified, status)
       VALUES (?, ?, ?, ?, ?, ?)`,
      [packetId, deviceId, JSON.stringify({
        patients: patient ? 1 : 0,
        encounters: encounter ? 1 : 0,
        observations: observations?.length || 0,
        medications: medications?.length || 0,
        notes: notes?.length || 0,
        fpeRecords: fpeRecords?.length || 0
      }), checksum, true, 'PROCESSED']
    );

    await connection.commit();

    res.status(201).json({
      success: true,
      data: {
        packetId: `PKT_${Date.now()}`,
        clientPacketId: packetId,
        status: 'PROCESSED',
        checksumVerified: true,
        recordsProcessed: {
          patients: patient ? 1 : 0,
          encounters: encounter ? 1 : 0,
          observations: observations?.length || 0,
          medications: medications?.length || 0,
          notes: notes?.length || 0,
          fpeRecords: fpeRecords?.length || 0
        },
        syncId: `SYNC_${Date.now()}`,
        processedAt: new Date().toISOString()
      }
    });

  } catch (error) {
    await connection.rollback();
    res.status(500).json({
      success: false,
      error: { code: 'SERVER_ERROR', message: error.message }
    });
  } finally {
    connection.release();
  }
});
```

---

## Testing Your Implementation

### 1. Use the provided Postman collection

Import [API_CONTRACT.md](./API_CONTRACT.md) into Postman for testing.

### 2. Test Authentication Flow

```bash
# 1. Login
curl -X POST http://localhost:3000/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "username": "dr.juan",
    "password": "password123",
    "deviceId": "TABLET_01",
    "facilityId": "HOSP001"
  }'

# 2. Use access token in subsequent requests
curl -X GET http://localhost:3000/api/v1/patients/MRN001 \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN"
```

### 3. Test Sync Packet

```bash
curl -X POST http://localhost:3000/api/v1/sync/packet \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN" \
  -H "Content-Type: application/json" \
  -d @test_packet.json
```

---

## Deployment Checklist

- [ ] Configure JWT secret keys (strong, random)
- [ ] Set up HTTPS/TLS certificates
- [ ] Configure CORS for tablet app origin
- [ ] Set up database indexes (mrn, encounter_id, patient_mrn)
- [ ] Configure rate limiting (per user/device)
- [ ] Set up logging and monitoring
- [ ] Configure backup strategy
- [ ] Test failover and recovery
- [ ] Load test with multiple tablets
- [ ] Set up health check endpoint

---

## Support & Troubleshooting

### Common Issues

1. **Checksum Mismatch**: Ensure JSON serialization is deterministic (no extra whitespace)
2. **Token Expired**: Implement refresh token flow properly
3. **Duplicate Keys**: Handle MRN/encounter ID conflicts gracefully
4. **Large Payloads**: Consider chunking for encounters with many observations

### Contact

For integration support, contact the HISTablet development team.

---

**Document Version**: 1.0
**Last Updated**: 2026-01-29
