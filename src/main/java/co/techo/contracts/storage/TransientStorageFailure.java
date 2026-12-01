package co.techo.contracts.storage;

import java.util.function.Predicate;
import software.amazon.awssdk.awscore.exception.AwsServiceException;
import software.amazon.awssdk.core.exception.SdkClientException;

public class TransientStorageFailure implements Predicate<Throwable> {

    private static final int FIRST_SERVER_ERROR = 500;

    @Override
    public boolean test(Throwable failure) {
        if (failure instanceof AwsServiceException response) {
            return response.statusCode() >= FIRST_SERVER_ERROR || response.isThrottlingException();
        }
        return failure instanceof SdkClientException;
    }
}
