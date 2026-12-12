package com.ledger.exception;

/**
 * Thrown when something goes wrong while reading or writing the database.
 *
 * <p>JDBC methods throw SQLException, which is a checked exception. The repository wraps it
 * in this unchecked exception so that the service and Main do not depend on JDBC types.
 * The original SQLException is kept as the "cause" so the real error is not lost.
 */
public class StorageException extends RuntimeException {

    public StorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
