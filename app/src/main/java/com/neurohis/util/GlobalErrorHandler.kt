package com.neurohis.util

import android.util.Log
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Global Error Handler
 * 
 * Centralized error handling for the application.
 * Captures errors from coroutines and provides a unified
 * way to display and log errors.
 */
@Singleton
class GlobalErrorHandler @Inject constructor() {
    
    private val _errors = MutableSharedFlow<AppError>(extraBufferCapacity = 10)
    val errors: SharedFlow<AppError> = _errors.asSharedFlow()
    
    private val _toasts = MutableSharedFlow<String>(extraBufferCapacity = 10)
    val toasts: SharedFlow<String> = _toasts.asSharedFlow()
    
    /**
     * Coroutine exception handler for use in ViewModels
     */
    val coroutineExceptionHandler = CoroutineExceptionHandler { _, throwable ->
        handleException(throwable)
    }
    
    /**
     * Handle an exception and emit appropriate error
     */
    fun handleException(throwable: Throwable, context: String? = null) {
        Log.e(TAG, "Error in ${context ?: "unknown context"}: ${throwable.message}", throwable)
        
        val appError = when (throwable) {
            is NetworkException -> AppError(
                type = ErrorType.NETWORK,
                message = "Network error. Please check your connection.",
                throwable = throwable
            )
            is AuthenticationException -> AppError(
                type = ErrorType.AUTHENTICATION,
                message = "Session expired. Please log in again.",
                throwable = throwable
            )
            is DataSyncException -> AppError(
                type = ErrorType.SYNC,
                message = "Sync failed. Changes saved locally.",
                throwable = throwable
            )
            is ValidationException -> AppError(
                type = ErrorType.VALIDATION,
                message = throwable.message ?: "Invalid input",
                throwable = throwable
            )
            else -> AppError(
                type = ErrorType.GENERAL,
                message = throwable.message ?: "An unexpected error occurred",
                throwable = throwable
            )
        }
        
        _errors.tryEmit(appError)
    }
    
    /**
     * Show a toast message
     */
    fun showToast(message: String) {
        _toasts.tryEmit(message)
    }
    
    /**
     * Show a success message
     */
    fun showSuccess(message: String) {
        _toasts.tryEmit("✓ $message")
    }
    
    /**
     * Execute a suspending block with error handling
     */
    suspend fun <T> safeExecute(
        context: String? = null,
        onError: ((Throwable) -> Unit)? = null,
        block: suspend () -> T
    ): Result<T> {
        return try {
            Result.success(block())
        } catch (e: Exception) {
            handleException(e, context)
            onError?.invoke(e)
            Result.failure(e)
        }
    }
    
    /**
     * Launch a coroutine with error handling
     */
    fun CoroutineScope.launchSafe(
        context: String? = null,
        onError: ((Throwable) -> Unit)? = null,
        block: suspend () -> Unit
    ) = launch(coroutineExceptionHandler) {
        try {
            block()
        } catch (e: Exception) {
            handleException(e, context)
            onError?.invoke(e)
        }
    }
    
    companion object {
        private const val TAG = "GlobalErrorHandler"
    }
}

/**
 * App error data class
 */
data class AppError(
    val type: ErrorType,
    val message: String,
    val throwable: Throwable? = null,
    val isRecoverable: Boolean = true
)

/**
 * Error types for categorization
 */
enum class ErrorType {
    NETWORK,
    AUTHENTICATION,
    VALIDATION,
    SYNC,
    DATABASE,
    PERMISSION,
    GENERAL
}

// Custom exceptions
class NetworkException(message: String, cause: Throwable? = null) : Exception(message, cause)
class AuthenticationException(message: String) : Exception(message)
class DataSyncException(message: String, cause: Throwable? = null) : Exception(message, cause)
class ValidationException(message: String) : Exception(message)
class DatabaseException(message: String, cause: Throwable? = null) : Exception(message, cause)
