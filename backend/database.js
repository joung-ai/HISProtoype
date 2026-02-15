const sqlite3 = require('sqlite3').verbose();
const path = require('path');
const crypto = require('crypto');

// Connect to SQLite database
const dbPath = path.resolve(__dirname, 'neurohis.db');
const db = new sqlite3.Database(dbPath, (err) => {
    if (err) {
        console.error('Could not connect to database', err);
    } else {
        console.log('Connected to SQLite database:', dbPath);
    }
});

// Initialize Complete Schema
db.serialize(() => {
    // ==================== USERS & AUTH ====================
    db.run(`CREATE TABLE IF NOT EXISTS users (
        userId TEXT PRIMARY KEY,
        username TEXT UNIQUE NOT NULL,
        passwordHash TEXT NOT NULL,
        name TEXT NOT NULL,
        role TEXT NOT NULL,
        facilityId TEXT,
        permissions TEXT, -- JSON array
        isActive INTEGER DEFAULT 1,
        createdAt DATETIME DEFAULT CURRENT_TIMESTAMP,
        updatedAt DATETIME DEFAULT CURRENT_TIMESTAMP
    )`);

    db.run(`CREATE TABLE IF NOT EXISTS sessions (
        sessionId TEXT PRIMARY KEY,
        userId TEXT NOT NULL,
        deviceId TEXT NOT NULL,
        accessToken TEXT NOT NULL,
        refreshToken TEXT NOT NULL,
        expiresAt DATETIME NOT NULL,
        refreshExpiresAt DATETIME NOT NULL,
        isActive INTEGER DEFAULT 1,
        createdAt DATETIME DEFAULT CURRENT_TIMESTAMP,
        FOREIGN KEY (userId) REFERENCES users(userId)
    )`);

    // ==================== PATIENTS ====================
    db.run(`CREATE TABLE IF NOT EXISTS patients (
        patientId TEXT PRIMARY KEY,
        mrn TEXT UNIQUE NOT NULL,
        firstName TEXT NOT NULL,
        middleName TEXT,
        lastName TEXT NOT NULL,
        suffix TEXT,
        dateOfBirth TEXT NOT NULL,
        gender TEXT NOT NULL,
        bloodType TEXT,
        civilStatus TEXT,
        nationality TEXT,
        religion TEXT,
        contactNumber TEXT,
        email TEXT,
        addressStreet TEXT,
        addressBarangay TEXT,
        addressCity TEXT,
        addressProvince TEXT,
        addressZipCode TEXT,
        addressCountry TEXT DEFAULT 'Philippines',
        emergencyContactName TEXT,
        emergencyContactRelationship TEXT,
        emergencyContactNumber TEXT,
        philHealthNumber TEXT,
        allergies TEXT, -- JSON array
        medicalHistory TEXT, -- JSON array
        status TEXT DEFAULT 'ACTIVE',
        version INTEGER DEFAULT 1,
        createdBy TEXT,
        createdAt DATETIME DEFAULT CURRENT_TIMESTAMP,
        updatedAt DATETIME DEFAULT CURRENT_TIMESTAMP,
        syncId TEXT,
        deviceId TEXT
    )`);

    // ==================== ENCOUNTERS ====================
    db.run(`CREATE TABLE IF NOT EXISTS encounters (
        encounterId TEXT PRIMARY KEY,
        clientEncounterId TEXT,
        patientId TEXT NOT NULL,
        patientMrn TEXT NOT NULL,
        encounterType TEXT NOT NULL, -- OUTPATIENT, INPATIENT, EMERGENCY
        chiefComplaint TEXT,
        admissionDateTime DATETIME,
        dischargeDateTime DATETIME,
        status TEXT DEFAULT 'IN_PROGRESS', -- PLANNED, IN_PROGRESS, COMPLETED, CANCELLED
        attendingPhysician TEXT,
        facilityId TEXT,
        department TEXT,
        room TEXT,
        bedNumber TEXT,
        dischargeDisposition TEXT,
        followUpInstructions TEXT,
        transmissionStatus TEXT DEFAULT 'LOCAL', -- LOCAL, PENDING, TRANSMITTED, LOCKED
        transmittedAt DATETIME,
        transmittedBy TEXT,
        isEditable INTEGER DEFAULT 1,
        version INTEGER DEFAULT 1,
        createdBy TEXT,
        createdAt DATETIME DEFAULT CURRENT_TIMESTAMP,
        updatedAt DATETIME DEFAULT CURRENT_TIMESTAMP,
        syncId TEXT,
        deviceId TEXT,
        FOREIGN KEY (patientId) REFERENCES patients(patientId)
    )`);

    // ==================== OBSERVATIONS (Vitals) ====================
    db.run(`CREATE TABLE IF NOT EXISTS observations (
        observationId TEXT PRIMARY KEY,
        clientObservationId TEXT,
        encounterId TEXT NOT NULL,
        patientMrn TEXT NOT NULL,
        type TEXT NOT NULL, -- BLOOD_PRESSURE, TEMPERATURE, HEART_RATE, OXYGEN_SATURATION, etc.
        value TEXT NOT NULL,
        unit TEXT,
        timestamp DATETIME NOT NULL,
        takenBy TEXT,
        deviceId TEXT, -- Medical device ID (e.g., BP monitor)
        isCritical INTEGER DEFAULT 0,
        alertSent INTEGER DEFAULT 0,
        transmissionStatus TEXT DEFAULT 'LOCAL',
        transmittedAt DATETIME,
        isEditable INTEGER DEFAULT 1,
        version INTEGER DEFAULT 1,
        createdAt DATETIME DEFAULT CURRENT_TIMESTAMP,
        syncId TEXT,
        FOREIGN KEY (encounterId) REFERENCES encounters(encounterId)
    )`);

    // ==================== MEDICATIONS ====================
    db.run(`CREATE TABLE IF NOT EXISTS medications (
        medicationId TEXT PRIMARY KEY,
        clientMedicationId TEXT,
        encounterId TEXT NOT NULL,
        patientMrn TEXT NOT NULL,
        drugName TEXT NOT NULL,
        genericName TEXT,
        brandName TEXT,
        dosage TEXT NOT NULL,
        route TEXT DEFAULT 'ORAL',
        frequency TEXT,
        duration TEXT,
        quantity INTEGER,
        instructions TEXT,
        isPNDF INTEGER DEFAULT 0,
        pndfCode TEXT,
        prescribedBy TEXT,
        prescribedAt DATETIME,
        status TEXT DEFAULT 'ACTIVE', -- ACTIVE, CANCELLED, COMPLETED
        cancellationReason TEXT,
        cancelledBy TEXT,
        cancelledAt DATETIME,
        transmissionStatus TEXT DEFAULT 'LOCAL',
        transmittedAt DATETIME,
        isEditable INTEGER DEFAULT 1,
        version INTEGER DEFAULT 1,
        createdAt DATETIME DEFAULT CURRENT_TIMESTAMP,
        updatedAt DATETIME DEFAULT CURRENT_TIMESTAMP,
        syncId TEXT,
        FOREIGN KEY (encounterId) REFERENCES encounters(encounterId)
    )`);

    // ==================== CLINICAL NOTES ====================
    db.run(`CREATE TABLE IF NOT EXISTS clinical_notes (
        noteId TEXT PRIMARY KEY,
        clientNoteId TEXT,
        encounterId TEXT NOT NULL,
        patientMrn TEXT NOT NULL,
        noteType TEXT DEFAULT 'SOAP',
        subjective TEXT,
        objective TEXT,
        assessment TEXT,
        plan TEXT,
        icd10Codes TEXT, -- JSON array
        rvsCodes TEXT, -- JSON array
        hasCanvas INTEGER DEFAULT 0,
        canvasData TEXT, -- JSON with strokes, recognized text
        canvasUrl TEXT,
        authorId TEXT,
        status TEXT DEFAULT 'DRAFT', -- DRAFT, SIGNED
        signature TEXT,
        signatureType TEXT, -- BIOMETRIC, PIN, MANUAL
        signedBy TEXT,
        signedAt DATETIME,
        finalDiagnosis TEXT,
        transmissionStatus TEXT DEFAULT 'LOCAL',
        transmittedAt DATETIME,
        isEditable INTEGER DEFAULT 1,
        version INTEGER DEFAULT 1,
        createdAt DATETIME DEFAULT CURRENT_TIMESTAMP,
        updatedAt DATETIME DEFAULT CURRENT_TIMESTAMP,
        syncId TEXT,
        FOREIGN KEY (encounterId) REFERENCES encounters(encounterId)
    )`);

    // ==================== CLAIMS ====================
    db.run(`CREATE TABLE IF NOT EXISTS claims (
        claimId TEXT PRIMARY KEY,
        clientClaimId TEXT,
        encounterId TEXT NOT NULL,
        patientMrn TEXT NOT NULL,
        philHealthNumber TEXT,
        claimType TEXT DEFAULT 'CF4',
        icd10Codes TEXT, -- JSON array
        rvsCodes TEXT, -- JSON array
        totalAmount REAL,
        cf4XmlData TEXT,
        encryptedPayload TEXT,
        philHealthTrackingNumber TEXT,
        status TEXT DEFAULT 'QUEUED', -- QUEUED, SUBMITTED, PROCESSING, APPROVED, REJECTED, RETURNED
        statusHistory TEXT, -- JSON array of status changes
        remarks TEXT,
        approvedAmount REAL,
        submittedBy TEXT,
        submittedAt DATETIME,
        processedAt DATETIME,
        version INTEGER DEFAULT 1,
        createdAt DATETIME DEFAULT CURRENT_TIMESTAMP,
        updatedAt DATETIME DEFAULT CURRENT_TIMESTAMP,
        syncId TEXT,
        FOREIGN KEY (encounterId) REFERENCES encounters(encounterId)
    )`);

    // ==================== CHARGES ====================
    db.run(`CREATE TABLE IF NOT EXISTS charges (
        chargeId TEXT PRIMARY KEY,
        clientChargeId TEXT,
        encounterId TEXT NOT NULL,
        patientMrn TEXT NOT NULL,
        chargeType TEXT NOT NULL, -- CONSULTATION, MEDICATION, LAB, IMAGING, PROCEDURE
        description TEXT,
        rvsCode TEXT,
        quantity INTEGER DEFAULT 1,
        unitPrice REAL,
        totalAmount REAL,
        chargedBy TEXT,
        chargedAt DATETIME,
        billingNumber TEXT,
        version INTEGER DEFAULT 1,
        createdAt DATETIME DEFAULT CURRENT_TIMESTAMP,
        syncId TEXT,
        FOREIGN KEY (encounterId) REFERENCES encounters(encounterId)
    )`);

    // ==================== SYNC PACKETS ====================
    db.run(`CREATE TABLE IF NOT EXISTS sync_packets (
        packetId TEXT PRIMARY KEY,
        clientPacketId TEXT,
        packetType TEXT NOT NULL,
        patientMrn TEXT,
        encounterId TEXT,
        checksum TEXT NOT NULL,
        checksumVerified INTEGER DEFAULT 0,
        status TEXT DEFAULT 'RECEIVED', -- RECEIVED, PROCESSING, PROCESSED, FAILED
        recordsProcessed TEXT, -- JSON with counts
        deviceId TEXT,
        processedAt DATETIME,
        errorMessage TEXT,
        createdAt DATETIME DEFAULT CURRENT_TIMESTAMP
    )`);

    // ==================== AUDIT LOGS ====================
    db.run(`CREATE TABLE IF NOT EXISTS audit_logs (
        auditId TEXT PRIMARY KEY,
        clientAuditId TEXT,
        userId TEXT NOT NULL,
        userName TEXT,
        role TEXT,
        action TEXT NOT NULL,
        entityType TEXT NOT NULL,
        entityId TEXT,
        previousValue TEXT,
        newValue TEXT,
        ipAddress TEXT,
        deviceId TEXT,
        sessionId TEXT,
        timestamp DATETIME NOT NULL,
        receivedAt DATETIME DEFAULT CURRENT_TIMESTAMP,
        syncId TEXT
    )`);

    // ==================== CRITICAL ALERTS ====================
    db.run(`CREATE TABLE IF NOT EXISTS critical_alerts (
        alertId TEXT PRIMARY KEY,
        encounterId TEXT NOT NULL,
        patientMrn TEXT NOT NULL,
        observationId TEXT,
        alertType TEXT NOT NULL,
        severity TEXT NOT NULL, -- CRITICAL, HIGH, MEDIUM
        value TEXT,
        notifyUsers TEXT, -- JSON array
        notificationsSent INTEGER DEFAULT 0,
        status TEXT DEFAULT 'NOTIFIED', -- NOTIFIED, ACKNOWLEDGED, RESOLVED
        acknowledgedBy TEXT,
        acknowledgedAt DATETIME,
        createdAt DATETIME DEFAULT CURRENT_TIMESTAMP,
        FOREIGN KEY (encounterId) REFERENCES encounters(encounterId)
    )`);

    // ==================== FPE RECORDS (Konsulta) ====================
    db.run(`CREATE TABLE IF NOT EXISTS fpe_records (
        recordId TEXT PRIMARY KEY,
        encounterId TEXT,
        patientMrn TEXT NOT NULL,
        philHealthPin TEXT,
        recordType TEXT NOT NULL, -- FIRST_PATIENT_ENCOUNTER
        smokingStatus TEXT,
        alcoholIntake TEXT,
        familyHistory TEXT, -- JSON array
        weight REAL,
        height REAL,
        bmi REAL,
        systolicBP INTEGER,
        diastolicBP INTEGER,
        bloodGlucose REAL,
        recordData TEXT, -- Full JSON
        completedAt DATETIME,
        syncId TEXT,
        createdAt DATETIME DEFAULT CURRENT_TIMESTAMP,
        FOREIGN KEY (encounterId) REFERENCES encounters(encounterId)
    )`);

    // ==================== REFERENCE DATA (ICD-10, PNDF, RVS) ====================
    db.run(`CREATE TABLE IF NOT EXISTS icd10_codes (
        code TEXT PRIMARY KEY,
        description TEXT NOT NULL,
        category TEXT,
        isCommon INTEGER DEFAULT 0,
        createdAt DATETIME DEFAULT CURRENT_TIMESTAMP
    )`);

    db.run(`CREATE TABLE IF NOT EXISTS pndf_drugs (
        pndfCode TEXT PRIMARY KEY,
        genericName TEXT NOT NULL,
        brandNames TEXT, -- JSON array
        dosageForms TEXT, -- JSON array
        therapeuticCategory TEXT,
        isEssential INTEGER DEFAULT 0,
        standardDosage TEXT,
        averageCost REAL,
        maxReimbursablePrice REAL,
        createdAt DATETIME DEFAULT CURRENT_TIMESTAMP
    )`);

    db.run(`CREATE TABLE IF NOT EXISTS rvs_codes (
        rvsCode TEXT PRIMARY KEY,
        description TEXT NOT NULL,
        category TEXT,
        relativeValueUnit REAL,
        philHealthAmount REAL,
        createdAt DATETIME DEFAULT CURRENT_TIMESTAMP
    )`);

    // ==================== INDEXES ====================
    db.run(`CREATE INDEX IF NOT EXISTS idx_patients_mrn ON patients(mrn)`);
    db.run(`CREATE INDEX IF NOT EXISTS idx_encounters_patient ON encounters(patientId)`);
    db.run(`CREATE INDEX IF NOT EXISTS idx_encounters_status ON encounters(status)`);
    db.run(`CREATE INDEX IF NOT EXISTS idx_encounters_transmission ON encounters(transmissionStatus)`);
    db.run(`CREATE INDEX IF NOT EXISTS idx_observations_encounter ON observations(encounterId)`);
    db.run(`CREATE INDEX IF NOT EXISTS idx_medications_encounter ON medications(encounterId)`);
    db.run(`CREATE INDEX IF NOT EXISTS idx_notes_encounter ON clinical_notes(encounterId)`);
    db.run(`CREATE INDEX IF NOT EXISTS idx_claims_encounter ON claims(encounterId)`);
    db.run(`CREATE INDEX IF NOT EXISTS idx_audit_timestamp ON audit_logs(timestamp)`);
    db.run(`CREATE INDEX IF NOT EXISTS idx_sessions_token ON sessions(accessToken)`);

    // ==================== SEED DATA ====================
    // Demo User
    const demoPasswordHash = crypto.createHash('sha256').update('password123').digest('hex');
    db.run(`INSERT OR IGNORE INTO users (userId, username, passwordHash, name, role, facilityId, permissions)
            VALUES (?, ?, ?, ?, ?, ?, ?)`,
        ['DR001', 'doctor', demoPasswordHash, 'Dr. Juan Dela Cruz', 'ATTENDING', 'HOSP001',
         JSON.stringify(['PATIENT_CREATE', 'PATIENT_VIEW', 'ENCOUNTER_CREATE', 'NOTE_SIGN', 'MEDICATION_PRESCRIBE'])]);

    db.run(`INSERT OR IGNORE INTO users (userId, username, passwordHash, name, role, facilityId, permissions)
            VALUES (?, ?, ?, ?, ?, ?, ?)`,
        ['NURSE001', 'nurse', demoPasswordHash, 'Maria Santos, RN', 'RN', 'HOSP001',
         JSON.stringify(['PATIENT_VIEW', 'VITALS_RECORD', 'ENCOUNTER_VIEW', 'MEDICATION_ADMINISTER'])]);

    // Seed ICD-10 codes
    const icd10Seed = [
        ['J06.9', 'Acute upper respiratory infection, unspecified', 'Infectious diseases', 1],
        ['R50.9', 'Fever, unspecified', 'Symptoms and signs', 1],
        ['I10', 'Essential (primary) hypertension', 'Circulatory system', 1],
        ['E11.9', 'Type 2 diabetes mellitus without complications', 'Endocrine', 1],
        ['J18.9', 'Pneumonia, unspecified organism', 'Respiratory', 1],
        ['A09', 'Diarrhoea and gastroenteritis of presumed infectious origin', 'Infectious', 1],
        ['K29.7', 'Gastritis, unspecified', 'Digestive system', 1],
        ['N39.0', 'Urinary tract infection, site not specified', 'Genitourinary', 1]
    ];
    icd10Seed.forEach(([code, desc, cat, common]) => {
        db.run(`INSERT OR IGNORE INTO icd10_codes (code, description, category, isCommon) VALUES (?, ?, ?, ?)`,
            [code, desc, cat, common]);
    });

    // Seed PNDF drugs
    const pndfSeed = [
        ['PNDF_001', 'Paracetamol', '["Biogesic", "Tempra", "Tylenol"]', '["500mg tablet", "250mg/5ml syrup"]', 'Analgesic', 1, '500mg every 6 hours', 2.00, 3.00],
        ['PNDF_002', 'Amoxicillin', '["Amoxil", "Himox"]', '["500mg capsule", "250mg/5ml suspension"]', 'Antibiotic', 1, '500mg 3 times daily', 8.00, 12.00],
        ['PNDF_003', 'Metformin', '["Glucophage", "Diabetmin"]', '["500mg tablet", "850mg tablet"]', 'Antidiabetic', 1, '500mg twice daily', 5.00, 8.00],
        ['PNDF_004', 'Losartan', '["Cozaar", "Lifezar"]', '["50mg tablet", "100mg tablet"]', 'Antihypertensive', 1, '50mg once daily', 10.00, 15.00],
        ['PNDF_005', 'Salbutamol', '["Ventolin", "Asmalin"]', '["2mg tablet", "100mcg MDI"]', 'Bronchodilator', 1, '2mg 3 times daily', 3.00, 5.00]
    ];
    pndfSeed.forEach(([code, generic, brands, forms, cat, ess, dosage, cost, max]) => {
        db.run(`INSERT OR IGNORE INTO pndf_drugs (pndfCode, genericName, brandNames, dosageForms, therapeuticCategory, isEssential, standardDosage, averageCost, maxReimbursablePrice) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)`,
            [code, generic, brands, forms, cat, ess, dosage, cost, max]);
    });

    // Seed RVS codes
    const rvsSeed = [
        ['99213', 'Office or outpatient visit, established patient', 'Evaluation and Management', 1.5, 500.00],
        ['99214', 'Office or outpatient visit, established patient (comprehensive)', 'Evaluation and Management', 2.0, 700.00],
        ['99201', 'Office or outpatient visit, new patient', 'Evaluation and Management', 1.0, 400.00],
        ['36415', 'Collection of venous blood', 'Laboratory', 0.5, 150.00],
        ['71046', 'Chest X-ray, 2 views', 'Radiology', 1.0, 350.00]
    ];
    rvsSeed.forEach(([code, desc, cat, rvu, amount]) => {
        db.run(`INSERT OR IGNORE INTO rvs_codes (rvsCode, description, category, relativeValueUnit, philHealthAmount) VALUES (?, ?, ?, ?, ?)`,
            [code, desc, cat, rvu, amount]);
    });

    console.log('Database schema initialized with seed data');
});

// Promisified database methods
const dbAsync = {
    run: (sql, params = []) => {
        return new Promise((resolve, reject) => {
            db.run(sql, params, function(err) {
                if (err) reject(err);
                else resolve({ lastID: this.lastID, changes: this.changes });
            });
        });
    },
    get: (sql, params = []) => {
        return new Promise((resolve, reject) => {
            db.get(sql, params, (err, row) => {
                if (err) reject(err);
                else resolve(row);
            });
        });
    },
    all: (sql, params = []) => {
        return new Promise((resolve, reject) => {
            db.all(sql, params, (err, rows) => {
                if (err) reject(err);
                else resolve(rows);
            });
        });
    }
};

module.exports = { db, dbAsync };
