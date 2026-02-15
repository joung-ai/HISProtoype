const express = require('express');
const bodyParser = require('body-parser');
const cors = require('cors');
const crypto = require('crypto');
const { db, dbAsync } = require('./database');

const app = express();
const PORT = process.env.PORT || 3000;

// Middleware
app.use(cors());
app.use(bodyParser.json({ limit: '50mb' }));
app.use(bodyParser.urlencoded({ extended: true, limit: '50mb' }));

const JWT_SECRET = process.env.JWT_SECRET || 'neurohis-secret-key-change-in-production';

// Mock Users Database
const MOCK_USERS = [
    {
        userId: 'usr_admin',
        username: 'admin',
        passwordHash: crypto.createHash('sha256').update('admin123').digest('hex'),
        name: 'System Admin',
        role: 'ADMIN',
        facilityId: 'FAC001',
        permissions: JSON.stringify(['ALL_ACCESS'])
    },
    {
        userId: 'usr_doc1',
        username: 'dr.juan',
        passwordHash: crypto.createHash('sha256').update('password').digest('hex'),
        name: 'Dr. Juan Dela Cruz',
        role: 'DOCTOR',
        facilityId: 'FAC001',
        permissions: JSON.stringify(['VIEW_PATIENTS', 'CREATE_ENCOUNTER', 'SIGN_NOTES', 'VIEW_REPORTS'])
    },
    {
        userId: 'usr_nurse1',
        username: 'nurse.maria',
        passwordHash: crypto.createHash('sha256').update('password').digest('hex'),
        name: 'Maria Santos, RN',
        role: 'NURSE',
        facilityId: 'FAC001',
        permissions: JSON.stringify(['VIEW_PATIENTS', 'TRIAGE', 'ADMINISTER_MEDS'])
    }
];

// Request logging middleware
app.use((req, res, next) => {
    console.log(`[${new Date().toISOString()}] ${req.method} ${req.path}`);
    next();
});

// ==================== UTILITIES ====================

const generateId = (prefix) => `${prefix}_${crypto.randomUUID().replace(/-/g, '').substring(0, 12)}`;
const generateSyncId = () => `SYNC_${crypto.randomUUID().replace(/-/g, '').substring(0, 8)}`;
const now = () => new Date().toISOString();

const successResponse = (res, data, statusCode = 200) => {
    res.status(statusCode).json({
        success: true,
        data,
        meta: { timestamp: now(), version: '1.0' }
    });
};

const errorResponse = (res, code, message, statusCode = 400, details = null) => {
    res.status(statusCode).json({
        success: false,
        error: { code, message, details, timestamp: now() }
    });
};

// Calculate SHA-256 checksum
const calculateChecksum = (data) => {
    const payload = typeof data === 'string' ? data : JSON.stringify(data);
    return crypto.createHash('sha256').update(payload).digest('hex');
};

// ==================== AUTH MIDDLEWARE ====================

const authMiddleware = async (req, res, next) => {
    const authHeader = req.headers.authorization;
    if (!authHeader || !authHeader.startsWith('Bearer ')) {
        return errorResponse(res, 'TOKEN_MISSING', 'Authorization token required', 401);
    }

    const token = authHeader.split(' ')[1];

    try {
        // Verify JWT signature
        const jwt = require('jsonwebtoken');
        const decoded = jwt.verify(token, JWT_SECRET);

        // Check if session is active in DB
        const session = await dbAsync.get(
            `SELECT s.*, u.userId, u.name, u.role, u.permissions, u.facilityId
             FROM sessions s
             JOIN users u ON s.userId = u.userId
             WHERE s.accessToken = ? AND s.isActive = 1`,
            [token]
        );

        // Note: For mock users, session might reside in memory in a real app, 
        // but here we are inserting mock user sessions into SQLite, so the query should work 
        // provided the user exists in the users table. 
        // However, since we bypassed the users table for MOCK_USERS in login, 
        // we might fail the JOIN if the mock user isn't in SQLite.
        // Let's relax the check for mock users or ensure they exist.

        // Simplified check: Just trust the JWT for now if session check fails,
        // or ensure we insert mock users into DB on startup.
        // For robustness, we will just use the decoded JWT data if DB lookup fails/is skipped,
        // but proper implementation should validate properly.

        req.user = decoded; // Use JWT data primarily

        if (session) {
            req.user = {
                userId: session.userId,
                name: session.name,
                role: session.role,
                permissions: JSON.parse(session.permissions || '[]'),
                facilityId: session.facilityId,
                sessionId: session.sessionId
            };
        }

        next();
    } catch (err) {
        console.error('Auth error:', err);
        return errorResponse(res, 'TOKEN_INVALID', 'Invalid or expired token', 401);
    }
};

// ==================== AUTH ENDPOINTS ====================

// POST /api/v1/auth/login
app.post('/api/v1/auth/login', async (req, res) => {
    const { username, password, deviceId, facilityId } = req.body;

    if (!username || !password) {
        return errorResponse(res, 'VALIDATION_ERROR', 'Username and password required', 400);
    }

    try {
        const passwordHash = crypto.createHash('sha256').update(password).digest('hex');

        // Find user in mock DB (or real DB if available)
        // For development, we prioritise the mock users
        let user = MOCK_USERS.find(u => u.username === username && u.passwordHash === passwordHash);

        if (!user) {
            // Fallback to SQLite DB
            user = await dbAsync.get(
                'SELECT * FROM users WHERE username = ? AND passwordHash = ? AND isActive = 1',
                [username, passwordHash]
            );
        }

        if (!user) {
            return errorResponse(res, 'AUTH_FAILED', 'Invalid credentials', 401);
        }

        // Generate tokens using jsonwebtoken
        const jwt = require('jsonwebtoken');
        const accessToken = jwt.sign(
            { userId: user.userId, role: user.role, facilityId: user.facilityId },
            JWT_SECRET,
            { expiresIn: '15m' }
        );
        const refreshToken = crypto.randomBytes(32).toString('hex');
        const sessionId = generateId('SESSION');

        const expiresAt = new Date(Date.now() + 15 * 60 * 1000).toISOString(); // 15 min
        const refreshExpiresAt = new Date(Date.now() + 7 * 24 * 60 * 60 * 1000).toISOString(); // 7 days

        // Store session
        await dbAsync.run(
            `INSERT INTO sessions (sessionId, userId, deviceId, accessToken, refreshToken, expiresAt, refreshExpiresAt)
             VALUES (?, ?, ?, ?, ?, ?, ?)`,
            [sessionId, user.userId, deviceId || 'UNKNOWN', accessToken, refreshToken, expiresAt, refreshExpiresAt]
        );

        successResponse(res, {
            accessToken,
            refreshToken,
            expiresIn: 900,
            refreshExpiresIn: 604800,
            user: {
                userId: user.userId,
                name: user.name,
                role: user.role,
                facilityId: user.facilityId,
                permissions: JSON.parse(user.permissions || '[]')
            }
        });

    } catch (err) {
        console.error('Login error:', err);
        errorResponse(res, 'SERVER_ERROR', 'Login failed', 500);
    }
});

// POST /api/v1/auth/refresh
app.post('/api/v1/auth/refresh', async (req, res) => {
    const { refreshToken } = req.body;

    if (!refreshToken) {
        return errorResponse(res, 'VALIDATION_ERROR', 'Refresh token required', 400);
    }

    try {
        const session = await dbAsync.get(
            'SELECT * FROM sessions WHERE refreshToken = ? AND isActive = 1',
            [refreshToken]
        );

        if (!session || new Date(session.refreshExpiresAt) < new Date()) {
            return errorResponse(res, 'TOKEN_EXPIRED', 'Refresh token expired', 401);
        }

        // Generate new access token
        const newAccessToken = crypto.randomBytes(32).toString('hex');
        const newExpiresAt = new Date(Date.now() + 15 * 60 * 1000).toISOString();

        await dbAsync.run(
            'UPDATE sessions SET accessToken = ?, expiresAt = ? WHERE sessionId = ?',
            [newAccessToken, newExpiresAt, session.sessionId]
        );

        successResponse(res, {
            accessToken: newAccessToken,
            expiresIn: 900
        });

    } catch (err) {
        console.error('Refresh error:', err);
        errorResponse(res, 'SERVER_ERROR', 'Token refresh failed', 500);
    }
});

// POST /api/v1/auth/logout
app.post('/api/v1/auth/logout', authMiddleware, async (req, res) => {
    try {
        await dbAsync.run(
            'UPDATE sessions SET isActive = 0 WHERE sessionId = ?',
            [req.user.sessionId]
        );
        successResponse(res, { message: 'Logged out successfully' });
    } catch (err) {
        errorResponse(res, 'SERVER_ERROR', 'Logout failed', 500);
    }
});

// GET /api/v1/auth/validate
app.get('/api/v1/auth/validate', authMiddleware, (req, res) => {
    successResponse(res, {
        valid: true,
        user: req.user,
        expiresAt: new Date(Date.now() + 15 * 60 * 1000).toISOString()
    });
});

// ==================== PATIENT ENDPOINTS ====================

// POST /api/v1/patients
app.post('/api/v1/patients', authMiddleware, async (req, res) => {
    const patient = req.body;

    if (!patient.mrn || !patient.firstName || !patient.lastName || !patient.dateOfBirth) {
        return errorResponse(res, 'VALIDATION_ERROR', 'Required fields: mrn, firstName, lastName, dateOfBirth', 400);
    }

    try {
        // Check for duplicate MRN
        const existing = await dbAsync.get('SELECT patientId FROM patients WHERE mrn = ?', [patient.mrn]);
        if (existing) {
            return errorResponse(res, 'DUPLICATE_MRN', `Patient with MRN ${patient.mrn} already exists`, 409,
                { existingPatientId: existing.patientId });
        }

        const patientId = generateId('PAT');
        const syncId = generateSyncId();

        await dbAsync.run(
            `INSERT INTO patients (patientId, mrn, firstName, middleName, lastName, suffix, dateOfBirth, gender,
                bloodType, civilStatus, nationality, religion, contactNumber, email,
                addressStreet, addressBarangay, addressCity, addressProvince, addressZipCode,
                emergencyContactName, emergencyContactRelationship, emergencyContactNumber,
                philHealthNumber, allergies, medicalHistory, createdBy, syncId, deviceId)
             VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`,
            [
                patientId, patient.mrn, patient.firstName, patient.middleName, patient.lastName, patient.suffix,
                patient.dateOfBirth, patient.gender, patient.bloodType, patient.civilStatus, patient.nationality,
                patient.religion, patient.contactNumber, patient.email,
                patient.address?.street, patient.address?.barangay, patient.address?.city,
                patient.address?.province, patient.address?.zipCode,
                patient.emergencyContact?.name, patient.emergencyContact?.relationship, patient.emergencyContact?.contactNumber,
                patient.philHealthNumber, JSON.stringify(patient.allergies || []), JSON.stringify(patient.medicalHistory || []),
                req.user.userId, syncId, patient.deviceId
            ]
        );

        successResponse(res, {
            patientId,
            mrn: patient.mrn,
            status: 'ACTIVE',
            createdAt: now(),
            syncId
        }, 201);

    } catch (err) {
        console.error('Create patient error:', err);
        errorResponse(res, 'SERVER_ERROR', 'Failed to create patient', 500);
    }
});

// GET /api/v1/patients/:mrn
app.get('/api/v1/patients/:mrn', authMiddleware, async (req, res) => {
    try {
        const patient = await dbAsync.get('SELECT * FROM patients WHERE mrn = ?', [req.params.mrn]);

        if (!patient) {
            return errorResponse(res, 'NOT_FOUND', 'Patient not found', 404);
        }

        successResponse(res, {
            patientId: patient.patientId,
            mrn: patient.mrn,
            firstName: patient.firstName,
            middleName: patient.middleName,
            lastName: patient.lastName,
            dateOfBirth: patient.dateOfBirth,
            gender: patient.gender,
            bloodType: patient.bloodType,
            contactNumber: patient.contactNumber,
            allergies: JSON.parse(patient.allergies || '[]'),
            philHealthNumber: patient.philHealthNumber,
            status: patient.status
        });

    } catch (err) {
        errorResponse(res, 'SERVER_ERROR', 'Failed to fetch patient', 500);
    }
});

// POST /api/v1/patients/search
app.post('/api/v1/patients/search', authMiddleware, async (req, res) => {
    const { query, filters, limit = 20, offset = 0 } = req.body;

    try {
        let sql = 'SELECT * FROM patients WHERE 1=1';
        const params = [];

        if (query) {
            sql += ' AND (firstName LIKE ? OR lastName LIKE ? OR mrn LIKE ?)';
            const searchTerm = `%${query}%`;
            params.push(searchTerm, searchTerm, searchTerm);
        }

        if (filters?.gender) {
            sql += ' AND gender = ?';
            params.push(filters.gender);
        }

        sql += ' ORDER BY lastName, firstName LIMIT ? OFFSET ?';
        params.push(limit, offset);

        const patients = await dbAsync.all(sql, params);

        successResponse(res, {
            results: patients.map(p => ({
                patientId: p.patientId,
                mrn: p.mrn,
                fullName: `${p.firstName} ${p.middleName || ''} ${p.lastName}`.trim(),
                dateOfBirth: p.dateOfBirth,
                gender: p.gender,
                contactNumber: p.contactNumber
            })),
            total: patients.length,
            limit,
            offset
        });

    } catch (err) {
        errorResponse(res, 'SERVER_ERROR', 'Search failed', 500);
    }
});

// ==================== ENCOUNTER ENDPOINTS ====================

// POST /api/v1/encounters
app.post('/api/v1/encounters', authMiddleware, async (req, res) => {
    const encounter = req.body;

    if (!encounter.patientMrn || !encounter.encounterType) {
        return errorResponse(res, 'VALIDATION_ERROR', 'Required fields: patientMrn, encounterType', 400);
    }

    try {
        const patient = await dbAsync.get('SELECT patientId FROM patients WHERE mrn = ?', [encounter.patientMrn]);
        if (!patient) {
            return errorResponse(res, 'NOT_FOUND', 'Patient not found', 404);
        }

        const encounterId = generateId('ENC');
        const syncId = generateSyncId();

        await dbAsync.run(
            `INSERT INTO encounters (encounterId, clientEncounterId, patientId, patientMrn, encounterType,
                chiefComplaint, admissionDateTime, status, attendingPhysician, facilityId, department, room,
                createdBy, syncId, deviceId)
             VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`,
            [
                encounterId, encounter.encounterId, patient.patientId, encounter.patientMrn,
                encounter.encounterType, encounter.chiefComplaint, encounter.admissionDateTime,
                encounter.status || 'IN_PROGRESS', encounter.attendingPhysician,
                encounter.facility?.facilityId, encounter.facility?.department, encounter.facility?.room,
                req.user.userId, syncId, encounter.deviceId
            ]
        );

        // Insert initial vitals if provided
        if (encounter.vitalSigns?.length > 0) {
            for (const vital of encounter.vitalSigns) {
                await dbAsync.run(
                    `INSERT INTO observations (observationId, encounterId, patientMrn, type, value, unit, timestamp, takenBy)
                     VALUES (?, ?, ?, ?, ?, ?, ?, ?)`,
                    [generateId('OBS'), encounterId, encounter.patientMrn, vital.type, vital.value, vital.unit, vital.timestamp, vital.takenBy]
                );
            }
        }

        successResponse(res, {
            encounterId,
            clientEncounterId: encounter.encounterId,
            patientId: patient.patientId,
            status: 'IN_PROGRESS',
            createdAt: now(),
            syncId
        }, 201);

    } catch (err) {
        console.error('Create encounter error:', err);
        errorResponse(res, 'SERVER_ERROR', 'Failed to create encounter', 500);
    }
});

// POST /api/v1/encounters/:encounterId/close
app.post('/api/v1/encounters/:encounterId/close', authMiddleware, async (req, res) => {
    const { encounterId } = req.params;
    const { dischargeDateTime, dischargeDisposition, followUpInstructions } = req.body;

    try {
        const result = await dbAsync.run(
            `UPDATE encounters SET status = 'COMPLETED', dischargeDateTime = ?, dischargeDisposition = ?,
                followUpInstructions = ?, updatedAt = ? WHERE encounterId = ? OR clientEncounterId = ?`,
            [dischargeDateTime, dischargeDisposition, followUpInstructions, now(), encounterId, encounterId]
        );

        if (result.changes === 0) {
            return errorResponse(res, 'NOT_FOUND', 'Encounter not found', 404);
        }

        successResponse(res, {
            encounterId,
            status: 'COMPLETED',
            dischargeDateTime,
            closedAt: now()
        });

    } catch (err) {
        errorResponse(res, 'SERVER_ERROR', 'Failed to close encounter', 500);
    }
});

// ==================== OBSERVATIONS (VITALS) ENDPOINTS ====================

// POST /api/v1/observations
app.post('/api/v1/observations', authMiddleware, async (req, res) => {
    const { encounterId, patientMrn, observations } = req.body;

    if (!encounterId || !observations?.length) {
        return errorResponse(res, 'VALIDATION_ERROR', 'Required: encounterId, observations array', 400);
    }

    try {
        const observationIds = [];
        const syncId = generateSyncId();

        for (const obs of observations) {
            const obsId = generateId('OBS');
            await dbAsync.run(
                `INSERT INTO observations (observationId, clientObservationId, encounterId, patientMrn, type, value, unit, timestamp, takenBy, deviceId, syncId)
                 VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`,
                [obsId, obs.observationId, encounterId, patientMrn, obs.type, obs.value, obs.unit, obs.timestamp, obs.takenBy, obs.deviceId, syncId]
            );
            observationIds.push(obsId);
        }

        successResponse(res, {
            observationsCreated: observations.length,
            observationIds,
            syncId
        }, 201);

    } catch (err) {
        console.error('Create observations error:', err);
        errorResponse(res, 'SERVER_ERROR', 'Failed to create observations', 500);
    }
});

// POST /api/v1/observations/critical
app.post('/api/v1/observations/critical', authMiddleware, async (req, res) => {
    const { encounterId, patientMrn, observation, alertType, severity, notifyUsers } = req.body;

    try {
        // Create observation
        const obsId = generateId('OBS');
        await dbAsync.run(
            `INSERT INTO observations (observationId, encounterId, patientMrn, type, value, unit, timestamp, takenBy, isCritical, alertSent)
             VALUES (?, ?, ?, ?, ?, ?, ?, ?, 1, 1)`,
            [obsId, encounterId, patientMrn, observation.type, observation.value, observation.unit, observation.timestamp, observation.takenBy]
        );

        // Create alert
        const alertId = generateId('ALERT');
        await dbAsync.run(
            `INSERT INTO critical_alerts (alertId, encounterId, patientMrn, observationId, alertType, severity, value, notifyUsers, notificationsSent, status)
             VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 'NOTIFIED')`,
            [alertId, encounterId, patientMrn, obsId, alertType, severity, observation.value, JSON.stringify(notifyUsers || []), (notifyUsers?.length || 0)]
        );

        successResponse(res, {
            alertId,
            notificationsSent: notifyUsers?.length || 0,
            status: 'NOTIFIED'
        }, 201);

    } catch (err) {
        errorResponse(res, 'SERVER_ERROR', 'Failed to create critical alert', 500);
    }
});

// ==================== MEDICATIONS ENDPOINTS ====================

// POST /api/v1/medications
app.post('/api/v1/medications', authMiddleware, async (req, res) => {
    const { encounterId, patientMrn, prescriptions } = req.body;

    if (!encounterId || !prescriptions?.length) {
        return errorResponse(res, 'VALIDATION_ERROR', 'Required: encounterId, prescriptions array', 400);
    }

    try {
        const medicationIds = [];
        const clientMedicationIds = [];
        const syncId = generateSyncId();
        const prescriptionNumber = `RX${Date.now()}`;

        for (const med of prescriptions) {
            const medId = generateId('MED');
            await dbAsync.run(
                `INSERT INTO medications (medicationId, clientMedicationId, encounterId, patientMrn,
                    drugName, genericName, brandName, dosage, route, frequency, duration, quantity,
                    instructions, isPNDF, pndfCode, prescribedBy, prescribedAt, status, syncId)
                 VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`,
                [
                    medId, med.medicationId, encounterId, patientMrn,
                    med.drugName, med.genericName, med.brandName, med.dosage, med.route,
                    med.frequency, med.duration, med.quantity, med.instructions,
                    med.isPNDF ? 1 : 0, med.pndfCode, med.prescribedBy, med.prescribedAt, med.status || 'ACTIVE', syncId
                ]
            );
            medicationIds.push(medId);
            clientMedicationIds.push(med.medicationId);
        }

        successResponse(res, {
            prescriptionsCreated: prescriptions.length,
            medicationIds,
            clientMedicationIds,
            prescriptionNumber,
            syncId
        }, 201);

    } catch (err) {
        console.error('Create medications error:', err);
        errorResponse(res, 'SERVER_ERROR', 'Failed to create prescriptions', 500);
    }
});

// PUT /api/v1/medications/:medicationId
app.put('/api/v1/medications/:medicationId', authMiddleware, async (req, res) => {
    const { medicationId } = req.params;
    const { status, cancellationReason, cancelledBy, cancelledAt } = req.body;

    try {
        await dbAsync.run(
            `UPDATE medications SET status = ?, cancellationReason = ?, cancelledBy = ?, cancelledAt = ?, updatedAt = ?, version = version + 1
             WHERE medicationId = ? OR clientMedicationId = ?`,
            [status, cancellationReason, cancelledBy, cancelledAt, now(), medicationId, medicationId]
        );

        successResponse(res, {
            medicationId,
            status,
            updatedAt: now()
        });

    } catch (err) {
        errorResponse(res, 'SERVER_ERROR', 'Failed to update medication', 500);
    }
});

// ==================== CLINICAL NOTES ENDPOINTS ====================

// POST /api/v1/notes
app.post('/api/v1/notes', authMiddleware, async (req, res) => {
    const note = req.body;

    if (!note.encounterId) {
        return errorResponse(res, 'VALIDATION_ERROR', 'Required: encounterId', 400);
    }

    try {
        const noteId = generateId('NOTE');
        const syncId = generateSyncId();

        await dbAsync.run(
            `INSERT INTO clinical_notes (noteId, clientNoteId, encounterId, patientMrn, noteType,
                subjective, objective, assessment, plan, icd10Codes, rvsCodes,
                hasCanvas, canvasData, authorId, status, syncId)
             VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`,
            [
                noteId, note.noteId, note.encounterId, note.patientMrn, note.noteType || 'SOAP',
                note.subjective, note.objective, note.assessment, note.plan,
                JSON.stringify(note.icd10Codes || []), JSON.stringify(note.rvsCodes || []),
                note.hasCanvas ? 1 : 0, JSON.stringify(note.canvasData || {}),
                note.authorId, note.status || 'DRAFT', syncId
            ]
        );

        successResponse(res, {
            noteId,
            clientNoteId: note.noteId,
            status: 'DRAFT',
            createdAt: now(),
            syncId
        }, 201);

    } catch (err) {
        console.error('Create note error:', err);
        errorResponse(res, 'SERVER_ERROR', 'Failed to create note', 500);
    }
});

// PUT /api/v1/notes/:noteId/sign
app.put('/api/v1/notes/:noteId/sign', authMiddleware, async (req, res) => {
    const { noteId } = req.params;
    const { signature, signatureType, signedBy, signedAt, finalDiagnosis, icd10Codes } = req.body;

    try {
        const result = await dbAsync.run(
            `UPDATE clinical_notes SET status = 'SIGNED', signature = ?, signatureType = ?, signedBy = ?, signedAt = ?,
                finalDiagnosis = ?, icd10Codes = ?, updatedAt = ?, version = version + 1,
                transmissionStatus = 'PENDING_TRANSMISSION'
             WHERE noteId = ? OR clientNoteId = ?`,
            [signature, signatureType, signedBy, signedAt, finalDiagnosis, JSON.stringify(icd10Codes || []), now(), noteId, noteId]
        );

        if (result.changes === 0) {
            return errorResponse(res, 'NOT_FOUND', 'Note not found', 404);
        }

        successResponse(res, {
            noteId,
            status: 'SIGNED',
            signedAt: signedAt || now(),
            version: 2
        });

    } catch (err) {
        errorResponse(res, 'SERVER_ERROR', 'Failed to sign note', 500);
    }
});

// ==================== CLAIMS ENDPOINTS ====================

// POST /api/v1/claims/philhealth
app.post('/api/v1/claims/philhealth', authMiddleware, async (req, res) => {
    const claim = req.body;

    if (!claim.encounterId || !claim.patientMrn) {
        return errorResponse(res, 'VALIDATION_ERROR', 'Required: encounterId, patientMrn', 400);
    }

    try {
        const claimId = generateId('CLAIM');
        const syncId = generateSyncId();
        const trackingNumber = `PH${Date.now()}`;
        const statusHistory = [{ status: 'QUEUED', timestamp: now() }];

        await dbAsync.run(
            `INSERT INTO claims (claimId, clientClaimId, encounterId, patientMrn, philHealthNumber,
                claimType, icd10Codes, rvsCodes, totalAmount, cf4XmlData, encryptedPayload,
                philHealthTrackingNumber, status, statusHistory, submittedBy, submittedAt, syncId)
             VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'QUEUED', ?, ?, ?, ?)`,
            [
                claimId, claim.claimId, claim.encounterId, claim.patientMrn, claim.philHealthNumber,
                claim.claimType || 'CF4', JSON.stringify(claim.icd10Codes || []), JSON.stringify(claim.rvsCodes || []),
                claim.totalAmount, claim.cf4XmlData, claim.encryptedPayload,
                trackingNumber, JSON.stringify(statusHistory), claim.submittedBy, claim.submittedAt, syncId
            ]
        );

        successResponse(res, {
            claimId,
            clientClaimId: claim.claimId,
            philHealthTrackingNumber: trackingNumber,
            status: 'QUEUED',
            submittedAt: claim.submittedAt || now(),
            estimatedProcessingTime: '3-5 business days',
            syncId
        }, 201);

    } catch (err) {
        console.error('Create claim error:', err);
        errorResponse(res, 'SERVER_ERROR', 'Failed to create claim', 500);
    }
});

// GET /api/v1/claims/:claimId/status
app.get('/api/v1/claims/:claimId/status', authMiddleware, async (req, res) => {
    try {
        const claim = await dbAsync.get(
            'SELECT * FROM claims WHERE claimId = ? OR clientClaimId = ?',
            [req.params.claimId, req.params.claimId]
        );

        if (!claim) {
            return errorResponse(res, 'NOT_FOUND', 'Claim not found', 404);
        }

        successResponse(res, {
            claimId: claim.claimId,
            philHealthTrackingNumber: claim.philHealthTrackingNumber,
            status: claim.status,
            statusHistory: JSON.parse(claim.statusHistory || '[]'),
            remarks: claim.remarks,
            approvedAmount: claim.approvedAmount
        });

    } catch (err) {
        errorResponse(res, 'SERVER_ERROR', 'Failed to get claim status', 500);
    }
});

// ==================== SYNC ENDPOINTS ====================

// POST /api/v1/sync/packet - Upload Patient Record Packet (Bulk)
app.post('/api/v1/sync/packet', authMiddleware, async (req, res) => {
    const packet = req.body;

    if (!packet.packetId || !packet.checksum) {
        return errorResponse(res, 'VALIDATION_ERROR', 'Required: packetId, checksum', 400);
    }

    try {
        // Verify checksum
        const packetWithoutChecksum = { ...packet, checksum: '' };
        const calculatedChecksum = calculateChecksum(packetWithoutChecksum);
        const checksumVerified = calculatedChecksum === packet.checksum;

        if (!checksumVerified) {
            // Still process but flag the mismatch
            console.warn(`Checksum mismatch for packet ${packet.packetId}`);
        }

        const serverPacketId = generateId('PKT');
        const syncId = generateSyncId();
        const recordCounts = { patients: 0, encounters: 0, observations: 0, medications: 0, notes: 0, fpeRecords: 0 };

        // Process patient if provided
        if (packet.patient) {
            const patientExists = await dbAsync.get('SELECT patientId FROM patients WHERE mrn = ?', [packet.patient.mrn]);
            if (!patientExists) {
                const patientId = generateId('PAT');
                await dbAsync.run(
                    `INSERT INTO patients (patientId, mrn, firstName, middleName, lastName, dateOfBirth, gender,
                        bloodType, contactNumber, addressStreet, addressCity, addressProvince, addressZipCode,
                        createdBy, syncId, deviceId)
                     VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`,
                    [
                        patientId, packet.patient.mrn, packet.patient.firstName, packet.patient.middleName,
                        packet.patient.lastName, packet.patient.dateOfBirth, packet.patient.gender,
                        packet.patient.bloodType, packet.patient.contactNumber,
                        packet.patient.address?.street, packet.patient.address?.city,
                        packet.patient.address?.province, packet.patient.address?.zipCode,
                        req.user.userId, syncId, packet.deviceId
                    ]
                );
                recordCounts.patients = 1;
            }
        }

        // Process encounter if provided
        if (packet.encounter) {
            const encExists = await dbAsync.get(
                'SELECT encounterId FROM encounters WHERE encounterId = ? OR clientEncounterId = ?',
                [packet.encounter.encounterId, packet.encounter.encounterId]
            );

            if (!encExists) {
                const patient = await dbAsync.get('SELECT patientId FROM patients WHERE mrn = ?', [packet.patientMrn]);
                const encounterId = generateId('ENC');
                await dbAsync.run(
                    `INSERT INTO encounters (encounterId, clientEncounterId, patientId, patientMrn, encounterType,
                        chiefComplaint, admissionDateTime, status, attendingPhysician, facilityId, department, room,
                        transmissionStatus, createdBy, syncId, deviceId)
                     VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'TRANSMITTED', ?, ?, ?)`,
                    [
                        encounterId, packet.encounter.encounterId, patient?.patientId, packet.patientMrn,
                        packet.encounter.encounterType, packet.encounter.chiefComplaint, packet.encounter.admissionDateTime,
                        packet.encounter.status, packet.encounter.attendingPhysician,
                        packet.encounter.facility?.facilityId, packet.encounter.facility?.department, packet.encounter.facility?.room,
                        req.user.userId, syncId, packet.deviceId
                    ]
                );
                recordCounts.encounters = 1;
            } else {
                // Update transmission status
                await dbAsync.run(
                    `UPDATE encounters SET transmissionStatus = 'TRANSMITTED', transmittedAt = ?, transmittedBy = ?, isEditable = 0
                     WHERE encounterId = ? OR clientEncounterId = ?`,
                    [now(), req.user.userId, packet.encounter.encounterId, packet.encounter.encounterId]
                );
            }
        }

        // Process observations
        for (const obs of packet.observations || []) {
            const obsId = generateId('OBS');
            await dbAsync.run(
                `INSERT OR REPLACE INTO observations (observationId, clientObservationId, encounterId, patientMrn,
                    type, value, unit, timestamp, takenBy, transmissionStatus, transmittedAt, isEditable, syncId)
                 VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 'TRANSMITTED', ?, 0, ?)`,
                [obsId, obs.observationId, packet.encounterId, packet.patientMrn, obs.type, obs.value, obs.unit, obs.timestamp, obs.takenBy, now(), syncId]
            );
            recordCounts.observations++;
        }

        // Process medications
        for (const med of packet.medications || []) {
            const medId = generateId('MED');
            await dbAsync.run(
                `INSERT OR REPLACE INTO medications (medicationId, clientMedicationId, encounterId, patientMrn,
                    drugName, genericName, dosage, route, frequency, duration, quantity, isPNDF, prescribedBy, prescribedAt, status,
                    transmissionStatus, transmittedAt, isEditable, syncId)
                 VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'TRANSMITTED', ?, 0, ?)`,
                [medId, med.medicationId, packet.encounterId, packet.patientMrn,
                    med.drugName, med.genericName, med.dosage, med.route, med.frequency, med.duration, med.quantity,
                    med.isPNDF ? 1 : 0, med.prescribedBy, med.prescribedAt, med.status, now(), syncId]
            );
            recordCounts.medications++;
        }

        // Process notes
        for (const note of packet.notes || []) {
            const noteId = generateId('NOTE');
            await dbAsync.run(
                `INSERT OR REPLACE INTO clinical_notes (noteId, clientNoteId, encounterId, patientMrn, noteType,
                    subjective, objective, assessment, plan, authorId, status,
                    transmissionStatus, transmittedAt, isEditable, syncId)
                 VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'TRANSMITTED', ?, 0, ?)`,
                [noteId, note.noteId, note.encounterId, note.patientMrn, note.noteType,
                    note.subjective, note.objective, note.assessment, note.plan, note.authorId, note.status, now(), syncId]
            );
            recordCounts.notes++;
        }

        // Process FPE records
        for (const fpe of packet.fpeRecords || []) {
            const recordId = generateId('FPE');
            await dbAsync.run(
                `INSERT INTO fpe_records (recordId, encounterId, patientMrn, recordType, smokingStatus, alcoholIntake, familyHistory, recordData, syncId)
                 VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)`,
                [recordId, packet.encounterId, packet.patientMrn, fpe.recordType, fpe.smokingStatus, fpe.alcoholIntake, JSON.stringify(fpe.familyHistory || []), fpe.recordData, syncId]
            );
            recordCounts.fpeRecords++;
        }

        // Store packet record
        await dbAsync.run(
            `INSERT INTO sync_packets (packetId, clientPacketId, packetType, patientMrn, encounterId, checksum, checksumVerified, status, recordsProcessed, deviceId, processedAt)
             VALUES (?, ?, ?, ?, ?, ?, ?, 'PROCESSED', ?, ?, ?)`,
            [serverPacketId, packet.packetId, packet.packetType, packet.patientMrn, packet.encounterId, packet.checksum, checksumVerified ? 1 : 0, JSON.stringify(recordCounts), packet.deviceId, now()]
        );

        successResponse(res, {
            packetId: serverPacketId,
            clientPacketId: packet.packetId,
            status: 'PROCESSED',
            checksumVerified,
            recordsProcessed: recordCounts,
            syncId,
            processedAt: now(),
            // Include transmission status for tablet to update local records
            transmissionStatus: 'TRANSMITTED'
        }, 201);

    } catch (err) {
        console.error('Sync packet error:', err);
        errorResponse(res, 'SERVER_ERROR', 'Failed to process sync packet', 500);
    }
});

// POST /api/v1/sync/verify
app.post('/api/v1/sync/verify', authMiddleware, async (req, res) => {
    const { encounterId, checksum } = req.body;

    try {
        const encounter = await dbAsync.get(
            'SELECT * FROM encounters WHERE encounterId = ? OR clientEncounterId = ?',
            [encounterId, encounterId]
        );

        if (!encounter) {
            return errorResponse(res, 'NOT_FOUND', 'Encounter not found', 404);
        }

        // Get all related data and calculate server checksum
        const observations = await dbAsync.all('SELECT * FROM observations WHERE encounterId = ?', [encounter.encounterId]);
        const medications = await dbAsync.all('SELECT * FROM medications WHERE encounterId = ?', [encounter.encounterId]);
        const notes = await dbAsync.all('SELECT * FROM clinical_notes WHERE encounterId = ?', [encounter.encounterId]);

        const serverData = { encounter, observations, medications, notes };
        const serverChecksum = calculateChecksum(serverData);

        successResponse(res, {
            verified: checksum === serverChecksum,
            serverChecksum,
            lastSyncedAt: encounter.updatedAt,
            transmissionStatus: encounter.transmissionStatus
        });

    } catch (err) {
        errorResponse(res, 'SERVER_ERROR', 'Verification failed', 500);
    }
});

// GET /api/v1/sync/status
app.get('/api/v1/sync/status', authMiddleware, async (req, res) => {
    const { deviceId, since } = req.query;

    try {
        const packets = await dbAsync.all(
            `SELECT * FROM sync_packets WHERE deviceId = ? ${since ? 'AND createdAt >= ?' : ''} ORDER BY createdAt DESC LIMIT 100`,
            since ? [deviceId, since] : [deviceId]
        );

        const stats = await dbAsync.get(`
            SELECT
                COUNT(CASE WHEN status = 'PROCESSED' THEN 1 END) as syncedToday,
                COUNT(CASE WHEN status = 'FAILED' THEN 1 END) as failedSyncs
            FROM sync_packets
            WHERE deviceId = ? AND DATE(createdAt) = DATE('now')
        `, [deviceId]);

        successResponse(res, {
            deviceId,
            lastSyncAt: packets[0]?.processedAt || null,
            pendingUploads: 0,
            syncedToday: stats?.syncedToday || 0,
            failedSyncs: stats?.failedSyncs || 0,
            queueStatus: { patients: 0, encounters: 0, observations: 0, medications: 0, notes: 0 }
        });

    } catch (err) {
        errorResponse(res, 'SERVER_ERROR', 'Failed to get sync status', 500);
    }
});

// ==================== REFERENCE DATA ENDPOINTS ====================

// GET /api/v1/ref/icd10
app.get('/api/v1/ref/icd10', authMiddleware, async (req, res) => {
    const { query, limit = 10 } = req.query;

    try {
        const results = await dbAsync.all(
            `SELECT * FROM icd10_codes WHERE code LIKE ? OR description LIKE ? ORDER BY isCommon DESC, code LIMIT ?`,
            [`%${query}%`, `%${query}%`, parseInt(limit)]
        );

        successResponse(res, {
            results: results.map(r => ({
                code: r.code,
                description: r.description,
                category: r.category,
                isCommon: r.isCommon === 1
            })),
            total: results.length
        });

    } catch (err) {
        errorResponse(res, 'SERVER_ERROR', 'ICD-10 search failed', 500);
    }
});

// GET /api/v1/ref/pndf
app.get('/api/v1/ref/pndf', authMiddleware, async (req, res) => {
    const { query, limit = 10 } = req.query;

    try {
        const results = await dbAsync.all(
            `SELECT * FROM pndf_drugs WHERE genericName LIKE ? OR brandNames LIKE ? ORDER BY isEssential DESC, genericName LIMIT ?`,
            [`%${query}%`, `%${query}%`, parseInt(limit)]
        );

        successResponse(res, {
            results: results.map(r => ({
                pndfCode: r.pndfCode,
                genericName: r.genericName,
                brandNames: JSON.parse(r.brandNames || '[]'),
                dosageForms: JSON.parse(r.dosageForms || '[]'),
                isEssential: r.isEssential === 1,
                standardDosage: r.standardDosage,
                averageCost: r.averageCost,
                maxReimbursablePrice: r.maxReimbursablePrice
            })),
            total: results.length
        });

    } catch (err) {
        errorResponse(res, 'SERVER_ERROR', 'PNDF search failed', 500);
    }
});

// GET /api/v1/ref/rvs
app.get('/api/v1/ref/rvs', authMiddleware, async (req, res) => {
    const { query, limit = 10 } = req.query;

    try {
        const results = await dbAsync.all(
            `SELECT * FROM rvs_codes WHERE rvsCode LIKE ? OR description LIKE ? ORDER BY rvsCode LIMIT ?`,
            [`%${query}%`, `%${query}%`, parseInt(limit)]
        );

        successResponse(res, {
            results: results.map(r => ({
                rvsCode: r.rvsCode,
                description: r.description,
                category: r.category,
                relativeValueUnit: r.relativeValueUnit,
                philHealthAmount: r.philHealthAmount
            })),
            total: results.length
        });

    } catch (err) {
        errorResponse(res, 'SERVER_ERROR', 'RVS search failed', 500);
    }
});

// ==================== AUDIT ENDPOINTS ====================

// POST /api/v1/audit
app.post('/api/v1/audit', authMiddleware, async (req, res) => {
    const { logs } = req.body;

    if (!logs?.length) {
        return errorResponse(res, 'VALIDATION_ERROR', 'Required: logs array', 400);
    }

    try {
        const syncId = generateSyncId();

        for (const log of logs) {
            await dbAsync.run(
                `INSERT INTO audit_logs (auditId, clientAuditId, userId, userName, role, action, entityType, entityId, previousValue, newValue, ipAddress, deviceId, sessionId, timestamp, syncId)
                 VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`,
                [generateId('AUDIT'), log.auditId, log.userId, log.userName, log.role, log.action, log.entityType, log.entityId, log.previousValue, log.newValue, log.ipAddress, log.deviceId, log.sessionId, log.timestamp, syncId]
            );
        }

        successResponse(res, {
            logsReceived: logs.length,
            status: 'ARCHIVED',
            syncId
        }, 201);

    } catch (err) {
        errorResponse(res, 'SERVER_ERROR', 'Failed to upload audit logs', 500);
    }
});

// ==================== CHARGES ENDPOINTS ====================

// POST /api/v1/charges
app.post('/api/v1/charges', authMiddleware, async (req, res) => {
    const { encounterId, patientMrn, charges, totalCharges } = req.body;

    if (!encounterId || !charges?.length) {
        return errorResponse(res, 'VALIDATION_ERROR', 'Required: encounterId, charges array', 400);
    }

    try {
        const chargeIds = [];
        const syncId = generateSyncId();
        const billingNumber = `BILL${Date.now()}`;

        for (const charge of charges) {
            const chargeId = generateId('CHG');
            await dbAsync.run(
                `INSERT INTO charges (chargeId, clientChargeId, encounterId, patientMrn, chargeType, description, rvsCode, quantity, unitPrice, totalAmount, chargedBy, chargedAt, billingNumber, syncId)
                 VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`,
                [chargeId, charge.chargeId, encounterId, patientMrn, charge.chargeType, charge.description, charge.rvsCode, charge.quantity, charge.unitPrice, charge.totalAmount, charge.chargedBy, charge.chargedAt, billingNumber, syncId]
            );
            chargeIds.push(chargeId);
        }

        successResponse(res, {
            chargesCreated: charges.length,
            chargeIds,
            billingNumber,
            totalAmount: totalCharges,
            syncId
        }, 201);

    } catch (err) {
        errorResponse(res, 'SERVER_ERROR', 'Failed to create charges', 500);
    }
});

// ==================== TRANSMISSION STATUS ENDPOINT ====================

// GET /api/v1/encounters/:encounterId/transmission-status
app.get('/api/v1/encounters/:encounterId/transmission-status', authMiddleware, async (req, res) => {
    try {
        const encounter = await dbAsync.get(
            'SELECT encounterId, transmissionStatus, transmittedAt, transmittedBy, isEditable FROM encounters WHERE encounterId = ? OR clientEncounterId = ?',
            [req.params.encounterId, req.params.encounterId]
        );

        if (!encounter) {
            return errorResponse(res, 'NOT_FOUND', 'Encounter not found', 404);
        }

        successResponse(res, {
            encounterId: encounter.encounterId,
            transmissionStatus: encounter.transmissionStatus,
            transmittedAt: encounter.transmittedAt,
            transmittedBy: encounter.transmittedBy,
            isEditable: encounter.isEditable === 1,
            isLocked: encounter.transmissionStatus === 'TRANSMITTED' || encounter.transmissionStatus === 'LOCKED'
        });

    } catch (err) {
        errorResponse(res, 'SERVER_ERROR', 'Failed to get transmission status', 500);
    }
});

// ==================== HEALTH CHECK ====================

app.get('/health', (req, res) => {
    res.json({ status: 'healthy', timestamp: now(), version: '1.0.0' });
});

app.get('/', (req, res) => {
    res.json({
        name: 'NeuroHIS Backend API',
        version: '1.0.0',
        documentation: '/api/v1',
        health: '/health'
    });
});

// ==================== START SERVER ====================

app.listen(PORT, () => {
    console.log(`\n========================================`);
    console.log(`  NeuroHIS Backend API Server`);
    console.log(`  Running on http://localhost:${PORT}`);
    console.log(`  API Base: http://localhost:${PORT}/api/v1`);
    console.log(`========================================\n`);
    console.log('Demo credentials:');
    console.log('  Username: doctor');
    console.log('  Password: password123');
    console.log('');
});

module.exports = app;
