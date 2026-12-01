package co.techo.contracts.storage;

import co.techo.contracts.platform.AwsClients;
import co.techo.contracts.platform.TechoConfig;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;
import java.net.URI;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3ClientBuilder;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

@ApplicationScoped
public class S3Clients {

    @Produces
    @Singleton
    S3Settings settings(TechoConfig config) {
        TechoConfig.S3 s3 = config.s3();
        return new S3Settings(
                config.aws().region(),
                s3.endpoint().map(URI::create),
                s3.publicEndpoint().or(s3::endpoint).map(URI::create),
                s3.bucket(),
                s3.accessKey(),
                s3.secretKey(),
                s3.uploadTtl(),
                s3.downloadTtl());
    }

    @Produces
    @Singleton
    S3Client client(S3Settings settings) {
        return buildClient(settings);
    }

    @Produces
    @Singleton
    S3Presigner presigner(S3Settings settings) {
        return buildPresigner(settings);
    }

    static S3Client buildClient(S3Settings settings) {
        S3ClientBuilder builder = S3Client.builder()
                .region(Region.of(settings.region()))
                .credentialsProvider(credentials(settings))
                .httpClientBuilder(AwsClients.httpClient())
                .overrideConfiguration(AwsClients.singleAttempt());
        settings.endpoint().ifPresent(endpoint -> builder.endpointOverride(endpoint).forcePathStyle(true));
        return builder.build();
    }

    static S3Presigner buildPresigner(S3Settings settings) {
        S3Presigner.Builder builder = S3Presigner.builder()
                .region(Region.of(settings.region()))
                .credentialsProvider(credentials(settings));
        settings.publicEndpoint().ifPresent(endpoint -> builder
                .endpointOverride(endpoint)
                .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build()));
        return builder.build();
    }

    private static AwsCredentialsProvider credentials(S3Settings settings) {
        if (settings.accessKey().isPresent() && settings.secretKey().isPresent()) {
            return StaticCredentialsProvider.create(AwsBasicCredentials.create(
                    settings.accessKey().get(), settings.secretKey().get()));
        }
        return DefaultCredentialsProvider.builder().build();
    }
}
