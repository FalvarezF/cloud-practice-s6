package com.example.idasss3.service;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.amazonaws.auth.AWSStaticCredentialsProvider;
import com.amazonaws.auth.BasicAWSCredentials;
import com.amazonaws.auth.BasicSessionCredentials;
import com.amazonaws.auth.DefaultAWSCredentialsProviderChain;
import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.AmazonS3ClientBuilder;
import com.amazonaws.services.s3.model.ListObjectsV2Result;
import com.amazonaws.services.s3.model.S3ObjectSummary;

/**
 * Encapsulates all interactions with Amazon S3. The service uses explicit
 * AWS credentials when they are configured, otherwise it falls back to the
 * AWS default credentials provider chain.
 */
@Service
public class S3Service {
    private final AmazonS3 s3Client;
    private final String bucketName;

    public S3Service(
        @Value("${aws.region}") String region,
        @Value("${aws.s3.bucket-name}") String bucketName,
        @Value("${aws.access-key:}") String accessKey,
        @Value("${aws.secret-key:}") String secretKey,
        @Value("${aws.session-token:}") String sessionToken
    ) {
        if (!accessKey.isBlank() && !secretKey.isBlank()) {
            if (!sessionToken.isBlank()) {
                this.s3Client = AmazonS3ClientBuilder.standard()
                        .withRegion(region)
                        .withCredentials(new AWSStaticCredentialsProvider(
                                new BasicSessionCredentials(accessKey, secretKey, sessionToken)))
                        .build();
            } else {
                this.s3Client = AmazonS3ClientBuilder.standard()
                        .withRegion(region)
                        .withCredentials(new AWSStaticCredentialsProvider(
                                new BasicAWSCredentials(accessKey, secretKey)))
                        .build();
            }
        } else {
            this.s3Client = AmazonS3ClientBuilder.standard()
                    .withRegion(region)
                    .withCredentials(new DefaultAWSCredentialsProviderChain())
                    .build();
        }
        this.bucketName = bucketName;
    }

    /**
     * Returns a list of object keys for the configured bucket. This method
     * illustrates how to call AWS S3 using the AWS Java SDK and is used by
     * {@link com.example.idasss3.controller.S3Controller} to expose the data
     * through a REST endpoint. The example uses the v2 listObjects call as
     * recommended by the AWS documentation【627979393046735†L298-L306】.
     *
     * @return list of object keys
     */
    public List<String> listObjectKeys() {
        ListObjectsV2Result result = s3Client.listObjectsV2(bucketName);
        return result.getObjectSummaries().stream()
                .map(S3ObjectSummary::getKey)
                .collect(Collectors.toList());
    }
}