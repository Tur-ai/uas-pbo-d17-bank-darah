package exception;

public class DataTidakValidException extends RuntimeException {
    public DataTidakValidException(String message) {
        super(message);
    }
}