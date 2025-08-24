package com.daisy.demos3app.service;

import org.apache.tika.Tika;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.UUID;

@Service
public class S3Service {

    @Autowired
    private S3Client s3Client;

    private final Tika tika = new Tika();

    @Value("${aws.bucket.name}")
    private String bucketName;

    @Value("${aws.cloud-front.distribution-domain}")
    private String distributionDomain;

    public String uploadFileToS3Bucket(MultipartFile file) {

        try {
            if(file.isEmpty()) {
                return null;
            }
            String objectKey = generateRandomName(file.getOriginalFilename());

            PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(objectKey)
                    .contentType(tika.detect(file.getOriginalFilename()))
                    .contentLength(file.getSize())
                    .build();

            ByteBuffer byteBuffer = ByteBuffer.wrap(file.getBytes());
            s3Client.putObject(putObjectRequest, RequestBody.fromByteBuffer(byteBuffer));

            return generateFileUrl(objectKey);

        } catch (IOException e) {
            System.out.println(e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private String generateFileUrl(String objectKey) {
        if (distributionDomain != null && !distributionDomain.isEmpty()) {
            return String.format("https://%s/%s", distributionDomain, objectKey);
        } else {
            return String.format("https://%s.s3.amazonaws.com/%s", bucketName, objectKey);
        }
    }

    private String generateRandomName(String originalFileName) {
        String fileExtension = "";
        int lastDotIndex = originalFileName.lastIndexOf('.');
        if (lastDotIndex >= 0) {
            fileExtension = originalFileName.substring(lastDotIndex + 1);
        }
        return UUID.randomUUID()
                .toString()
                .replace("-", "") + (fileExtension.isEmpty() ? "" : "." + fileExtension);
    }



    /*
    public void uploadFile(MultipartFile file) throws IOException {
        s3Client.putObject(
                PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(file.getOriginalFilename()).build(),
                RequestBody.fromBytes(file.getBytes())
        );
    }

    public byte[] downloadRawFile(String key) {
        ResponseBytes<GetObjectResponse> objectBytes = s3Client.getObjectAsBytes(
                GetObjectRequest.builder()
                        .bucket(bucketName)
                        .key(key)
                        .build()
        );

        return objectBytes.asByteArray();
    }
    */

}
