# HISSystem API Contract v1.0

**Base URL**: `https://hissystem.hospital.local/api/v1`
**Protocol**: HTTPS only
**Content-Type**: `application/json`
**Authentication**: JWT Bearer Token

---

## Authentication Flow

### 1. Login
```http
POST /auth/login
```

**Request:**
```json
{
  "username": "dr.juan",
  "password": "hashed_password",
  "deviceId": "TABLET_05",
  "facilityId": "HOSP001",
  "biometricToken": "base64_biometric_signature"
}
```

**Response (200 OK):**
```json
{
  "success": true,
  "data": {
    "accessToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "expiresIn": 900,
    "refreshExpiresIn": 604800,
    "user": {
      "userId": "DR123",
      "name": "Dr. Juan Dela Cruz",
      "role": "ATTENDING",
      "facilityId": "HOSP001",
      "permissions": ["PATIENT_CREATE", "ENCOUNTER_CREATE", "NOTE_SIGN"]
    }
  }
}
```

**Error (401 Unauthorized):**
```json
{
  "success": false,
  "error": {
    "code": "AUTH_FAILED",
    "message": "Invalid credentials",
    "timestamp": "2026-01-29T10:30:00Z"
  }
}
```

---

### 2. Refresh Token
```http
POST /auth/refresh
Authorization: Bearer <refreshToken>
```

**Request:**
```json
{
  "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
}
```

**Response (200 OK):**
```json
{
  "success": true,
  "data": {
    "accessToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "expiresIn": 900
  }
}
```

---

### 3. Logout
```http
POST /auth/logout
Authorization: Bearer <accessToken>
```

**Request:**
```json
{
  "deviceId": "TABLET_05"
}
```

**Response (200 OK):**
```json
{
  "success": true,
  "message": "Logged out successfully"
}
```

---

### 4. Validate Token
```http
GET /auth/validate
Authorization: Bearer <accessToken>
```

**Response (200 OK):**
```json
{
  "success": true,
  "valid": true,
  "expiresAt": "2026-01-29T10:45:00Z"
}
```

---

## Patient Management

### 5. Create Patient
```http
POST /patients
Authorization: Bearer <accessToken>
```

**Request:**
```json
{
  "mrn": "MRN2026001234",
  "firstName": "Maria",
  "middleName": "Santos",
  "lastName": "Cruz",
  "suffix": null,
  "dateOfBirth": "1985-06-15",
  "gender": "FEMALE",
  "bloodType": "O+",
  "civilStatus": "MARRIED",
  "nationality": "Filipino",
  "religion": "Roman Catholic",
  "contactNumber": "+639171234567",
  "email": "maria.cruz@email.com",
  "address": {
    "street": "123 Rizal Avenue",
    "barangay": "San Roque",
    "city": "Manila",
    "province": "Metro Manila",
    "zipCode": "1000",
    "country": "Philippines"
  },
  "emergencyContact": {
    "name": "Pedro Cruz",
    "relationship": "SPOUSE",
    "contactNumber": "+639187654321"
  },
  "philHealthNumber": "12-345678901-2",
  "allergies": ["Penicillin", "Shellfish"],
  "medicalHistory": ["Hypertension", "Type 2 Diabetes"],
  "createdBy": "DR123",
  "facilityId": "HOSP001",
  "deviceId": "TABLET_05",
  "syncTimestamp": "2026-01-29T10:30:00Z"
}
```

**Response (201 Created):**
```json
{
  "success": true,
  "data": {
    "patientId": "PAT_5f8a3b2c1d",
    "mrn": "MRN2026001234",
    "status": "ACTIVE",
    "createdAt": "2026-01-29T10:30:00Z",
    "syncId": "SYNC_abc123"
  }
}
```

**Error (409 Conflict - MRN exists):**
```json
{
  "success": false,
  "error": {
    "code": "DUPLICATE_MRN",
    "message": "Patient with MRN MRN2026001234 already exists",
    "existingPatientId": "PAT_existing123"
  }
}
```

---

### 6. Update Patient
```http
PUT /patients/{mrn}
Authorization: Bearer <accessToken>
```

**Request:**
```json
{
  "contactNumber": "+639171234567",
  "email": "newemail@example.com",
  "address": {
    "street": "456 New Street",
    "barangay": "Bagong Barrio",
    "city": "Quezon City",
    "province": "Metro Manila",
    "zipCode": "1100"
  },
  "allergies": ["Penicillin", "Shellfish", "Aspirin"],
  "updatedBy": "DR123",
  "syncTimestamp": "2026-01-29T11:00:00Z"
}
```

**Response (200 OK):**
```json
{
  "success": true,
  "data": {
    "patientId": "PAT_5f8a3b2c1d",
    "mrn": "MRN2026001234",
    "updatedAt": "2026-01-29T11:00:00Z",
    "version": 2
  }
}
```

---

### 7. Get Patient Details
```http
GET /patients/{mrn}
Authorization: Bearer <accessToken>
```

**Response (200 OK):**
```json
{
  "success": true,
  "data": {
    "patientId": "PAT_5f8a3b2c1d",
    "mrn": "MRN2026001234",
    "firstName": "Maria",
    "lastName": "Cruz",
    "dateOfBirth": "1985-06-15",
    "gender": "FEMALE",
    "bloodType": "O+",
    "contactNumber": "+639171234567",
    "allergies": ["Penicillin", "Shellfish"],
    "philHealthNumber": "12-345678901-2",
    "lastEncounter": "2026-01-28T14:30:00Z",
    "status": "ACTIVE"
  }
}
```

---

### 8. Search Patients
```http
POST /patients/search
Authorization: Bearer <accessToken>
```

**Request:**
```json
{
  "query": "Maria Cruz",
  "filters": {
    "gender": "FEMALE",
    "ageRange": {
      "min": 30,
      "max": 50
    },
    "facilityId": "HOSP001"
  },
  "limit": 20,
  "offset": 0
}
```

**Response (200 OK):**
```json
{
  "success": true,
  "data": {
    "results": [
      {
        "patientId": "PAT_5f8a3b2c1d",
        "mrn": "MRN2026001234",
        "fullName": "Maria Santos Cruz",
        "dateOfBirth": "1985-06-15",
        "gender": "FEMALE",
        "contactNumber": "+639171234567"
      }
    ],
    "total": 1,
    "limit": 20,
    "offset": 0
  }
}
```

---

## Encounter Management

### 9. Create Encounter
```http
POST /encounters
Authorization: Bearer <accessToken>
```

**Request:**
```json
{
  "encounterId": "ENC_tablet_abc123",
  "patientMrn": "MRN2026001234",
  "encounterType": "OUTPATIENT",
  "chiefComplaint": "Fever and cough for 3 days",
  "admissionDateTime": "2026-01-29T09:00:00Z",
  "status": "IN_PROGRESS",
  "attendingPhysician": "DR123",
  "facility": {
    "facilityId": "HOSP001",
    "department": "INTERNAL_MEDICINE",
    "room": "OPD-3"
  },
  "vitalSigns": [
    {
      "type": "BLOOD_PRESSURE",
      "value": "120/80",
      "unit": "mmHg",
      "timestamp": "2026-01-29T09:15:00Z",
      "takenBy": "NURSE_001"
    },
    {
      "type": "TEMPERATURE",
      "value": "38.5",
      "unit": "°C",
      "timestamp": "2026-01-29T09:15:00Z",
      "takenBy": "NURSE_001"
    },
    {
      "type": "HEART_RATE",
      "value": "88",
      "unit": "bpm",
      "timestamp": "2026-01-29T09:15:00Z",
      "takenBy": "NURSE_001"
    }
  ],
  "createdBy": "DR123",
  "deviceId": "TABLET_05",
  "syncTimestamp": "2026-01-29T09:30:00Z"
}
```

**Response (201 Created):**
```json
{
  "success": true,
  "data": {
    "encounterId": "ENC_server_xyz789",
    "clientEncounterId": "ENC_tablet_abc123",
    "patientId": "PAT_5f8a3b2c1d",
    "status": "IN_PROGRESS",
    "createdAt": "2026-01-29T09:30:00Z",
    "syncId": "SYNC_enc001"
  }
}
```

---

### 10. Update Encounter
```http
PUT /encounters/{encounterId}
Authorization: Bearer <accessToken>
```

**Request:**
```json
{
  "status": "IN_PROGRESS",
  "vitalSigns": [
    {
      "type": "OXYGEN_SATURATION",
      "value": "98",
      "unit": "%",
      "timestamp": "2026-01-29T10:00:00Z",
      "takenBy": "NURSE_001"
    }
  ],
  "updatedBy": "DR123",
  "syncTimestamp": "2026-01-29T10:00:00Z"
}
```

**Response (200 OK):**
```json
{
  "success": true,
  "data": {
    "encounterId": "ENC_server_xyz789",
    "status": "IN_PROGRESS",
    "updatedAt": "2026-01-29T10:00:00Z",
    "version": 2
  }
}
```

---

### 11. Close Encounter
```http
POST /encounters/{encounterId}/close
Authorization: Bearer <accessToken>
```

**Request:**
```json
{
  "dischargeDateTime": "2026-01-29T12:00:00Z",
  "dischargeDisposition": "DISCHARGED_HOME",
  "followUpInstructions": "Return to clinic in 1 week if symptoms persist",
  "closedBy": "DR123",
  "syncTimestamp": "2026-01-29T12:00:00Z"
}
```

**Response (200 OK):**
```json
{
  "success": true,
  "data": {
    "encounterId": "ENC_server_xyz789",
    "status": "CLOSED",
    "dischargeDateTime": "2026-01-29T12:00:00Z",
    "closedAt": "2026-01-29T12:00:00Z"
  }
}
```

---

## Observations (Vitals)

### 12. Submit Observations (Batch)
```http
POST /observations
Authorization: Bearer <accessToken>
```

**Request:**
```json
{
  "encounterId": "ENC_tablet_abc123",
  "patientMrn": "MRN2026001234",
  "observations": [
    {
      "observationId": "OBS_tablet_001",
      "type": "BLOOD_PRESSURE",
      "value": "120/80",
      "unit": "mmHg",
      "timestamp": "2026-01-29T09:15:00Z",
      "takenBy": "NURSE_001",
      "deviceId": "BP_MONITOR_01"
    },
    {
      "observationId": "OBS_tablet_002",
      "type": "TEMPERATURE",
      "value": "38.5",
      "unit": "°C",
      "timestamp": "2026-01-29T09:15:00Z",
      "takenBy": "NURSE_001",
      "deviceId": "THERMOMETER_02"
    }
  ],
  "syncTimestamp": "2026-01-29T09:30:00Z"
}
```

**Response (201 Created):**
```json
{
  "success": true,
  "data": {
    "observationsCreated": 2,
    "observationIds": ["OBS_server_001", "OBS_server_002"],
    "syncId": "SYNC_obs001"
  }
}
```

---

### 13. Submit Critical Vital Alert
```http
POST /observations/critical
Authorization: Bearer <accessToken>
```

**Request:**
```json
{
  "encounterId": "ENC_tablet_abc123",
  "patientMrn": "MRN2026001234",
  "observation": {
    "type": "BLOOD_PRESSURE",
    "value": "180/120",
    "unit": "mmHg",
    "timestamp": "2026-01-29T09:15:00Z",
    "takenBy": "NURSE_001"
  },
  "alertType": "HYPERTENSIVE_CRISIS",
  "severity": "CRITICAL",
  "notifyUsers": ["DR123", "CHARGE_NURSE"],
  "syncTimestamp": "2026-01-29T09:15:00Z"
}
```

**Response (201 Created):**
```json
{
  "success": true,
  "data": {
    "alertId": "ALERT_001",
    "notificationsSent": 2,
    "status": "NOTIFIED"
  }
}
```

---

## Medications

### 14. Submit Prescriptions
```http
POST /medications
Authorization: Bearer <accessToken>
```

**Request:**
```json
{
  "encounterId": "ENC_tablet_abc123",
  "patientMrn": "MRN2026001234",
  "prescriptions": [
    {
      "medicationId": "MED_tablet_001",
      "drugName": "Amoxicillin",
      "genericName": "Amoxicillin",
      "brandName": "Amoxil",
      "dosage": "500mg",
      "route": "ORAL",
      "frequency": "3 times daily",
      "duration": "7 days",
      "quantity": 21,
      "instructions": "Take after meals",
      "isPNDF": true,
      "pndfCode": "PNDF_12345",
      "prescribedBy": "DR123",
      "prescribedAt": "2026-01-29T10:00:00Z",
      "status": "ACTIVE"
    },
    {
      "medicationId": "MED_tablet_002",
      "drugName": "Paracetamol",
      "genericName": "Paracetamol",
      "dosage": "500mg",
      "route": "ORAL",
      "frequency": "Every 6 hours as needed",
      "duration": "5 days",
      "quantity": 20,
      "instructions": "For fever or pain",
      "isPNDF": true,
      "pndfCode": "PNDF_67890",
      "prescribedBy": "DR123",
      "prescribedAt": "2026-01-29T10:00:00Z",
      "status": "ACTIVE"
    }
  ],
  "syncTimestamp": "2026-01-29T10:00:00Z"
}
```

**Response (201 Created):**
```json
{
  "success": true,
  "data": {
    "prescriptionsCreated": 2,
    "medicationIds": ["MED_server_001", "MED_server_002"],
    "clientMedicationIds": ["MED_tablet_001", "MED_tablet_002"],
    "prescriptionNumber": "RX2026001234",
    "syncId": "SYNC_med001"
  }
}
```

---

### 15. Update/Cancel Medication
```http
PUT /medications/{medicationId}
Authorization: Bearer <accessToken>
```

**Request:**
```json
{
  "status": "CANCELLED",
  "cancellationReason": "Patient developed allergic reaction",
  "cancelledBy": "DR123",
  "cancelledAt": "2026-01-29T11:00:00Z",
  "syncTimestamp": "2026-01-29T11:00:00Z"
}
```

**Response (200 OK):**
```json
{
  "success": true,
  "data": {
    "medicationId": "MED_server_001",
    "status": "CANCELLED",
    "updatedAt": "2026-01-29T11:00:00Z"
  }
}
```

---

## Clinical Notes

### 16. Upload Clinical Note
```http
POST /notes
Authorization: Bearer <accessToken>
Content-Type: multipart/form-data
```

**Request (Multipart):**
```
Fields:
- noteData: JSON (see below)
- canvasImage: PNG file (optional)
- attachments: Files (optional, multiple)

noteData JSON:
{
  "noteId": "NOTE_tablet_001",
  "encounterId": "ENC_tablet_abc123",
  "patientMrn": "MRN2026001234",
  "noteType": "SOAP",
  "subjective": "Patient complains of fever and cough for 3 days. No dyspnea.",
  "objective": "BP 120/80, HR 88, Temp 38.5°C. Lungs clear, no wheezing.",
  "assessment": "Upper Respiratory Tract Infection",
  "plan": "Prescribed Amoxicillin 500mg TID x 7 days, Paracetamol PRN for fever",
  "icd10Codes": ["J06.9"],
  "rvsCodes": ["99213"],
  "hasCanvas": true,
  "canvasData": {
    "strokes": [...],
    "recognizedText": "Patient has productive cough",
    "inkRecognitionUsed": true
  },
  "authorId": "DR123",
  "createdAt": "2026-01-29T10:30:00Z",
  "status": "DRAFT",
  "syncTimestamp": "2026-01-29T10:30:00Z"
}
```

**Response (201 Created):**
```json
{
  "success": true,
  "data": {
    "noteId": "NOTE_server_001",
    "clientNoteId": "NOTE_tablet_001",
    "canvasUrl": "https://storage.hissystem.local/canvas/NOTE_server_001.png",
    "status": "DRAFT",
    "createdAt": "2026-01-29T10:30:00Z",
    "syncId": "SYNC_note001"
  }
}
```

---

### 17. Sign Clinical Note
```http
PUT /notes/{noteId}/sign
Authorization: Bearer <accessToken>
```

**Request:**
```json
{
  "signature": "base64_encoded_signature",
  "signatureType": "BIOMETRIC",
  "signedBy": "DR123",
  "signedAt": "2026-01-29T11:00:00Z",
  "finalDiagnosis": "Upper Respiratory Tract Infection",
  "icd10Codes": ["J06.9"],
  "syncTimestamp": "2026-01-29T11:00:00Z"
}
```

**Response (200 OK):**
```json
{
  "success": true,
  "data": {
    "noteId": "NOTE_server_001",
    "status": "SIGNED",
    "signedAt": "2026-01-29T11:00:00Z",
    "version": 2
  }
}
```

---

## Billing & Claims

### 18. Submit PhilHealth Claim (CF4)
```http
POST /claims/philhealth
Authorization: Bearer <accessToken>
```

**Request:**
```json
{
  "claimId": "CLAIM_tablet_001",
  "encounterId": "ENC_tablet_abc123",
  "patientMrn": "MRN2026001234",
  "philHealthNumber": "12-345678901-2",
  "claimType": "CF4",
  "icd10Codes": [
    {
      "code": "J06.9",
      "description": "Acute upper respiratory infection, unspecified",
      "type": "PRIMARY"
    }
  ],
  "rvsCodes": [
    {
      "code": "99213",
      "description": "Office or outpatient visit, established patient",
      "amount": 500.00
    }
  ],
  "totalAmount": 1500.00,
  "cf4XmlData": "<CF4>...</CF4>",
  "encryptedPayload": "base64_encrypted_xml",
  "submittedBy": "DR123",
  "submittedAt": "2026-01-29T12:00:00Z",
  "syncTimestamp": "2026-01-29T12:00:00Z"
}
```

**Response (201 Created):**
```json
{
  "success": true,
  "data": {
    "claimId": "CLAIM_server_001",
    "clientClaimId": "CLAIM_tablet_001",
    "philHealthTrackingNumber": "PH2026012900001",
    "status": "QUEUED",
    "submittedAt": "2026-01-29T12:00:00Z",
    "estimatedProcessingTime": "3-5 business days",
    "syncId": "SYNC_claim001"
  }
}
```

---

### 19. Check Claim Status
```http
GET /claims/{claimId}/status
Authorization: Bearer <accessToken>
```

**Response (200 OK):**
```json
{
  "success": true,
  "data": {
    "claimId": "CLAIM_server_001",
    "philHealthTrackingNumber": "PH2026012900001",
    "status": "APPROVED",
    "statusHistory": [
      {
        "status": "QUEUED",
        "timestamp": "2026-01-29T12:00:00Z"
      },
      {
        "status": "SUBMITTED",
        "timestamp": "2026-01-29T13:00:00Z"
      },
      {
        "status": "APPROVED",
        "timestamp": "2026-01-30T10:00:00Z",
        "approvedAmount": 1500.00
      }
    ],
    "remarks": "Claim approved for full amount"
  }
}
```

---

### 20. Submit Billable Charges
```http
POST /charges
Authorization: Bearer <accessToken>
```

**Request:**
```json
{
  "encounterId": "ENC_tablet_abc123",
  "patientMrn": "MRN2026001234",
  "charges": [
    {
      "chargeId": "CHG_tablet_001",
      "chargeType": "CONSULTATION",
      "description": "OPD Consultation - Internal Medicine",
      "rvscode": "99213",
      "quantity": 1,
      "unitPrice": 500.00,
      "totalAmount": 500.00,
      "chargedBy": "DR123",
      "chargedAt": "2026-01-29T10:00:00Z"
    },
    {
      "chargeId": "CHG_tablet_002",
      "chargeType": "MEDICATION",
      "description": "Amoxicillin 500mg x 21 tablets",
      "quantity": 21,
      "unitPrice": 15.00,
      "totalAmount": 315.00,
      "chargedBy": "PHARMACY_001",
      "chargedAt": "2026-01-29T10:30:00Z"
    }
  ],
  "totalCharges": 815.00,
  "syncTimestamp": "2026-01-29T10:30:00Z"
}
```

**Response (201 Created):**
```json
{
  "success": true,
  "data": {
    "chargesCreated": 2,
    "chargeIds": ["CHG_server_001", "CHG_server_002"],
    "billingNumber": "BILL2026001234",
    "totalAmount": 815.00,
    "syncId": "SYNC_charge001"
  }
}
```

---

## Sync & Data Upload

### 21. Upload Patient Record Packet (Bulk)
```http
POST /sync/packet
Authorization: Bearer <accessToken>
```

**Request:**
```json
{
  "packetId": "PACKET_tablet_001",
  "packetType": "COMPLETE_ENCOUNTER",
  "patientMrn": "MRN2026001234",
  "encounterId": "ENC_tablet_abc123",
  "patient": {
    "mrn": "MRN2026001234",
    "firstName": "Maria",
    "lastName": "Cruz",
    ...
  },
  "encounter": {
    "encounterId": "ENC_tablet_abc123",
    "encounterType": "OUTPATIENT",
    ...
  },
  "observations": [
    {
      "type": "BLOOD_PRESSURE",
      "value": "120/80",
      ...
    }
  ],
  "medications": [
    {
      "drugName": "Amoxicillin",
      "dosage": "500mg",
      ...
    }
  ],
  "notes": [
    {
      "noteType": "SOAP",
      "subjective": "...",
      ...
    }
  ],
  "fpeRecords": [
    {
      "recordType": "FAMILY_PLANNING",
      ...
    }
  ],
  "checksum": "sha256_hash_of_packet_contents",
  "deviceId": "TABLET_05",
  "syncTimestamp": "2026-01-29T12:00:00Z"
}
```

**Response (201 Created):**
```json
{
  "success": true,
  "data": {
    "packetId": "PACKET_server_001",
    "clientPacketId": "PACKET_tablet_001",
    "status": "PROCESSED",
    "checksumVerified": true,
    "recordsProcessed": {
      "patients": 1,
      "encounters": 1,
      "observations": 3,
      "medications": 2,
      "notes": 1,
      "fpeRecords": 1
    },
    "syncId": "SYNC_packet001",
    "processedAt": "2026-01-29T12:00:05Z"
  }
}
```

**Error (400 Bad Request - Checksum Mismatch):**
```json
{
  "success": false,
  "error": {
    "code": "CHECKSUM_MISMATCH",
    "message": "Data integrity check failed",
    "expectedChecksum": "abc123...",
    "receivedChecksum": "def456..."
  }
}
```

---

### 22. Verify Sync Checksum
```http
POST /sync/verify
Authorization: Bearer <accessToken>
```

**Request:**
```json
{
  "encounterId": "ENC_tablet_abc123",
  "checksum": "sha256_hash_of_encounter_data",
  "syncTimestamp": "2026-01-29T12:00:00Z"
}
```

**Response (200 OK):**
```json
{
  "success": true,
  "data": {
    "verified": true,
    "serverChecksum": "sha256_hash_of_encounter_data",
    "lastSyncedAt": "2026-01-29T12:00:00Z"
  }
}
```

---

### 23. Get Sync Status
```http
GET /sync/status
Authorization: Bearer <accessToken>
Query: ?deviceId=TABLET_05&since=2026-01-29T00:00:00Z
```

**Response (200 OK):**
```json
{
  "success": true,
  "data": {
    "deviceId": "TABLET_05",
    "lastSyncAt": "2026-01-29T12:00:00Z",
    "pendingUploads": 0,
    "syncedToday": 15,
    "failedSyncs": 0,
    "queueStatus": {
      "patients": 0,
      "encounters": 0,
      "observations": 0,
      "medications": 0,
      "notes": 0
    }
  }
}
```

---

## Reference Data Lookup

### 24. Search ICD-10 Codes
```http
GET /ref/icd10
Authorization: Bearer <accessToken>
Query: ?query=fever&limit=10
```

**Response (200 OK):**
```json
{
  "success": true,
  "data": {
    "results": [
      {
        "code": "R50.9",
        "description": "Fever, unspecified",
        "category": "Symptoms and signs",
        "isCommon": true
      },
      {
        "code": "A01.0",
        "description": "Typhoid fever",
        "category": "Infectious diseases",
        "isCommon": false
      }
    ],
    "total": 2
  }
}
```

---

### 25. Search PNDF Drugs
```http
GET /ref/pndf
Authorization: Bearer <accessToken>
Query: ?query=amoxicillin&limit=10
```

**Response (200 OK):**
```json
{
  "success": true,
  "data": {
    "results": [
      {
        "pndfCode": "PNDF_12345",
        "genericName": "Amoxicillin",
        "brandNames": ["Amoxil", "Biomox"],
        "dosageForms": ["500mg capsule", "250mg/5ml suspension"],
        "isEssential": true,
        "standardDosage": "500mg three times daily",
        "averageCost": 15.00
      }
    ],
    "total": 1
  }
}
```

---

### 26. Search RVS Codes
```http
GET /ref/rvs
Authorization: Bearer <accessToken>
Query: ?query=consultation&limit=10
```

**Response (200 OK):**
```json
{
  "success": true,
  "data": {
    "results": [
      {
        "rvsCode": "99213",
        "description": "Office or outpatient visit, established patient",
        "category": "Evaluation and Management",
        "relativeValueUnit": 1.5,
        "philHealthAmount": 500.00
      },
      {
        "rvsCode": "99214",
        "description": "Office or outpatient visit, established patient (comprehensive)",
        "category": "Evaluation and Management",
        "relativeValueUnit": 2.0,
        "philHealthAmount": 700.00
      }
    ],
    "total": 2
  }
}
```

---

## Audit Logs

### 27. Upload Audit Logs (One-Way)
```http
POST /audit
Authorization: Bearer <accessToken>
```

**Request:**
```json
{
  "logs": [
    {
      "auditId": "AUDIT_tablet_001",
      "userId": "DR123",
      "userName": "Dr. Juan Dela Cruz",
      "role": "ATTENDING",
      "action": "CREATE",
      "entityType": "ENCOUNTER",
      "entityId": "ENC_tablet_abc123",
      "previousValue": null,
      "newValue": "{\"status\":\"IN_PROGRESS\"}",
      "ipAddress": "192.168.1.100",
      "deviceId": "TABLET_05",
      "sessionId": "SESSION_xyz789",
      "timestamp": "2026-01-29T09:30:00Z"
    },
    {
      "auditId": "AUDIT_tablet_002",
      "userId": "DR123",
      "userName": "Dr. Juan Dela Cruz",
      "role": "ATTENDING",
      "action": "SIGN",
      "entityType": "CLINICAL_NOTE",
      "entityId": "NOTE_tablet_001",
      "previousValue": "{\"status\":\"DRAFT\"}",
      "newValue": "{\"status\":\"SIGNED\"}",
      "ipAddress": "192.168.1.100",
      "deviceId": "TABLET_05",
      "sessionId": "SESSION_xyz789",
      "timestamp": "2026-01-29T11:00:00Z"
    }
  ],
  "syncTimestamp": "2026-01-29T12:00:00Z"
}
```

**Response (201 Created):**
```json
{
  "success": true,
  "data": {
    "logsReceived": 2,
    "status": "ARCHIVED",
    "syncId": "SYNC_audit001"
  }
}
```

---

## Error Codes

| Code | HTTP Status | Description |
|------|-------------|-------------|
| `AUTH_FAILED` | 401 | Invalid credentials |
| `TOKEN_EXPIRED` | 401 | Access token expired |
| `TOKEN_INVALID` | 401 | Malformed or invalid token |
| `UNAUTHORIZED` | 403 | Insufficient permissions |
| `DUPLICATE_MRN` | 409 | Patient MRN already exists |
| `ENCOUNTER_NOT_FOUND` | 404 | Encounter ID not found |
| `CHECKSUM_MISMATCH` | 400 | Data integrity check failed |
| `VALIDATION_ERROR` | 400 | Request validation failed |
| `RATE_LIMIT_EXCEEDED` | 429 | Too many requests |
| `SERVER_ERROR` | 500 | Internal server error |

---

## Response Envelope

All API responses follow this structure:

**Success:**
```json
{
  "success": true,
  "data": { ... },
  "meta": {
    "timestamp": "2026-01-29T12:00:00Z",
    "version": "1.0"
  }
}
```

**Error:**
```json
{
  "success": false,
  "error": {
    "code": "ERROR_CODE",
    "message": "Human-readable error message",
    "details": { ... },
    "timestamp": "2026-01-29T12:00:00Z"
  }
}
```

---

## Rate Limiting

- **Authentication endpoints**: 10 requests per minute
- **Read operations**: 100 requests per minute
- **Write operations**: 50 requests per minute
- **Critical alerts**: Unlimited

**Headers:**
```
X-RateLimit-Limit: 100
X-RateLimit-Remaining: 95
X-RateLimit-Reset: 1706500860
```

---

## Sync Priority Levels

| Priority | Description | Max Retries | Retry Interval |
|----------|-------------|-------------|----------------|
| `CRITICAL` | Medication orders, critical vitals | 10 | 5s, 10s, 30s, 1m, ... |
| `HIGH` | Complete encounters, prescriptions | 5 | 30s, 2m, 10m, 30m, 1h |
| `MEDIUM` | Patient updates, notes | 3 | 5m, 15m, 30m |
| `LOW` | Audit logs, reference data | 1 | 1h |

---

## Versioning

API version is included in the base URL: `/api/v1/`

Breaking changes will increment the major version: `/api/v2/`

---

**Document Version**: 1.0
**Last Updated**: 2026-01-29
**Maintained By**: HISTablet Integration Team
