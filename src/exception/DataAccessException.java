package exception;

/**
 * ============================================================================
 * EXCEPTION: DataAccessException (Unchecked Exception)
 * SYLLABUS TOPIC: Unit 1C - Unchecked Exceptions (RuntimeException)
 *                 Phase 3 - JDBC / Persistence Error Wrapping
 * ============================================================================
 *
 * Wraps low-level SQLException or storage errors as an unchecked exception so
 * service contracts stay clean while never swallowing database failures.
 */
public class DataAccessException extends RuntimeException
{
    public DataAccessException(String message)
    {
        super(message);
    }

    public DataAccessException(String message, Throwable cause)
    {
        super(message, cause);
    }
}
