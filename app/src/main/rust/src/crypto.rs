//! AES-256-GCM Encryption for Secure Stroke Data Sync
//!
//! Provides authenticated encryption for stroke data before transmission
//! to the backend server. Compatible with the existing SQLCipher encryption
//! used in the database layer.

use aes_gcm::{
    aead::{Aead, KeyInit, OsRng},
    Aes256Gcm, Nonce,
};
use rand::RngCore;
use std::error::Error;
use std::fmt;

/// Error type for crypto operations.
#[derive(Debug)]
pub enum CryptoError {
    /// Key has invalid length (must be 32 bytes for AES-256)
    InvalidKeyLength,
    /// Nonce has invalid length (must be 12 bytes for GCM)
    InvalidNonceLength,
    /// Encryption failed
    EncryptionFailed,
    /// Decryption failed (authentication tag mismatch)
    DecryptionFailed,
    /// Data too short to contain nonce + ciphertext
    DataTooShort,
}

impl fmt::Display for CryptoError {
    fn fmt(&self, f: &mut fmt::Formatter<'_>) -> fmt::Result {
        match self {
            CryptoError::InvalidKeyLength => write!(f, "Invalid key length (expected 32 bytes)"),
            CryptoError::InvalidNonceLength => write!(f, "Invalid nonce length (expected 12 bytes)"),
            CryptoError::EncryptionFailed => write!(f, "Encryption failed"),
            CryptoError::DecryptionFailed => write!(f, "Decryption failed - authentication failed"),
            CryptoError::DataTooShort => write!(f, "Data too short"),
        }
    }
}

impl Error for CryptoError {}

/// AES-256-GCM encryption/decryption wrapper.
pub struct StrokeCrypto {
    cipher: Aes256Gcm,
}

impl StrokeCrypto {
    /// Create a new crypto instance with the given 256-bit key.
    pub fn new(key: &[u8; 32]) -> Self {
        let cipher = Aes256Gcm::new_from_slice(key)
            .expect("AES-256 key must be 32 bytes");
        Self { cipher }
    }

    /// Create from a slice (validates length).
    pub fn from_slice(key: &[u8]) -> Result<Self, CryptoError> {
        if key.len() != 32 {
            return Err(CryptoError::InvalidKeyLength);
        }

        let key_array: [u8; 32] = key.try_into().unwrap();
        Ok(Self::new(&key_array))
    }

    /// Encrypt stroke data with AES-256-GCM.
    ///
    /// Output format: [nonce (12 bytes)][ciphertext + auth tag]
    ///
    /// The nonce is randomly generated and prepended to the ciphertext.
    pub fn encrypt(&self, plaintext: &[u8]) -> Result<Vec<u8>, CryptoError> {
        // Generate random nonce
        let mut nonce_bytes = [0u8; 12];
        OsRng.fill_bytes(&mut nonce_bytes);
        let nonce = Nonce::from_slice(&nonce_bytes);

        // Encrypt
        let ciphertext = self.cipher
            .encrypt(nonce, plaintext)
            .map_err(|_| CryptoError::EncryptionFailed)?;

        // Prepend nonce to ciphertext
        let mut result = Vec::with_capacity(12 + ciphertext.len());
        result.extend_from_slice(&nonce_bytes);
        result.extend_from_slice(&ciphertext);

        Ok(result)
    }

    /// Encrypt with a specific nonce (for testing or deterministic output).
    pub fn encrypt_with_nonce(&self, plaintext: &[u8], nonce_bytes: &[u8; 12]) -> Result<Vec<u8>, CryptoError> {
        let nonce = Nonce::from_slice(nonce_bytes);

        let ciphertext = self.cipher
            .encrypt(nonce, plaintext)
            .map_err(|_| CryptoError::EncryptionFailed)?;

        let mut result = Vec::with_capacity(12 + ciphertext.len());
        result.extend_from_slice(nonce_bytes);
        result.extend_from_slice(&ciphertext);

        Ok(result)
    }

    /// Decrypt stroke data.
    ///
    /// Expects format: [nonce (12 bytes)][ciphertext + auth tag]
    pub fn decrypt(&self, encrypted: &[u8]) -> Result<Vec<u8>, CryptoError> {
        // Minimum size: 12 (nonce) + 16 (auth tag) = 28 bytes
        if encrypted.len() < 28 {
            return Err(CryptoError::DataTooShort);
        }

        let nonce = Nonce::from_slice(&encrypted[..12]);
        let ciphertext = &encrypted[12..];

        self.cipher
            .decrypt(nonce, ciphertext)
            .map_err(|_| CryptoError::DecryptionFailed)
    }
}

/// Generate a random 256-bit key.
pub fn generate_key() -> [u8; 32] {
    let mut key = [0u8; 32];
    OsRng.fill_bytes(&mut key);
    key
}

/// Derive an encryption key from a passphrase using simple SHA-256.
/// Note: For production, use a proper KDF like Argon2 or PBKDF2.
pub fn derive_key_simple(passphrase: &[u8]) -> [u8; 32] {
    use std::collections::hash_map::DefaultHasher;
    use std::hash::{Hash, Hasher};

    // Simple key derivation (NOT cryptographically secure - use proper KDF in production)
    // This is a placeholder; the actual implementation should use the Android Keystore
    let mut hasher = DefaultHasher::new();
    passphrase.hash(&mut hasher);
    let hash1 = hasher.finish();

    hasher = DefaultHasher::new();
    hash1.hash(&mut hasher);
    let hash2 = hasher.finish();

    let mut key = [0u8; 32];
    key[0..8].copy_from_slice(&hash1.to_le_bytes());
    key[8..16].copy_from_slice(&hash2.to_le_bytes());
    key[16..24].copy_from_slice(&hash1.to_be_bytes());
    key[24..32].copy_from_slice(&hash2.to_be_bytes());

    key
}

/// Encrypt stroke data for sync.
///
/// This is the main entry point for encrypting stroke data before
/// sending to the backend.
pub fn encrypt_stroke_data(key: &[u8; 32], data: &[u8]) -> Result<Vec<u8>, CryptoError> {
    let crypto = StrokeCrypto::new(key);
    crypto.encrypt(data)
}

/// Decrypt stroke data received from sync.
pub fn decrypt_stroke_data(key: &[u8; 32], encrypted: &[u8]) -> Result<Vec<u8>, CryptoError> {
    let crypto = StrokeCrypto::new(key);
    crypto.decrypt(encrypted)
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn test_encrypt_decrypt_roundtrip() {
        let key = generate_key();
        let plaintext = b"Hello, NeuroHIS!";

        let encrypted = encrypt_stroke_data(&key, plaintext).unwrap();
        let decrypted = decrypt_stroke_data(&key, &encrypted).unwrap();

        assert_eq!(plaintext.as_slice(), decrypted.as_slice());
    }

    #[test]
    fn test_different_keys_fail() {
        let key1 = generate_key();
        let key2 = generate_key();
        let plaintext = b"Secret data";

        let encrypted = encrypt_stroke_data(&key1, plaintext).unwrap();
        let result = decrypt_stroke_data(&key2, &encrypted);

        assert!(result.is_err());
    }

    #[test]
    fn test_tampered_data_fails() {
        let key = generate_key();
        let plaintext = b"Original data";

        let mut encrypted = encrypt_stroke_data(&key, plaintext).unwrap();

        // Tamper with ciphertext
        if let Some(byte) = encrypted.get_mut(20) {
            *byte ^= 0xFF;
        }

        let result = decrypt_stroke_data(&key, &encrypted);
        assert!(result.is_err());
    }

    #[test]
    fn test_invalid_key_length() {
        let short_key = [0u8; 16];
        let result = StrokeCrypto::from_slice(&short_key);
        assert!(matches!(result, Err(CryptoError::InvalidKeyLength)));
    }

    #[test]
    fn test_empty_plaintext() {
        let key = generate_key();
        let plaintext = b"";

        let encrypted = encrypt_stroke_data(&key, plaintext).unwrap();
        let decrypted = decrypt_stroke_data(&key, &encrypted).unwrap();

        assert!(decrypted.is_empty());
    }

    #[test]
    fn test_large_data() {
        let key = generate_key();
        let plaintext: Vec<u8> = (0..10000).map(|i| (i % 256) as u8).collect();

        let encrypted = encrypt_stroke_data(&key, &plaintext).unwrap();
        let decrypted = decrypt_stroke_data(&key, &encrypted).unwrap();

        assert_eq!(plaintext, decrypted);
    }
}
