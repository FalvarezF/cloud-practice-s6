package com.example.idasss3.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.idasss3.service.S3Service;

/**
 * REST controller that exposes endpoints for interacting with Amazon S3.
 * The endpoints are secured by Spring Security and require a valid JWT
 * issued by the configured identity provider. Clients should include
 * an Authorization header with a Bearer token to access these endpoints.
 */
@RestController
@RequestMapping("/s3")
public class S3Controller {

    private final S3Service s3Service;

    public S3Controller(S3Service s3Service) {
        this.s3Service = s3Service;
    }

    /**
     * Lists the object keys available in the configured S3 bucket. This
     * endpoint is protected and only accessible to callers with a valid
     * JWT token. See the README for details on how to obtain and use
     * tokens when testing the API.
     *
     * @return a list of filenames stored in S3
     */
    @GetMapping("/files")
    public ResponseEntity<List<String>> listFiles() {
        List<String> files = s3Service.listObjectKeys();
        return ResponseEntity.ok(files);
    }
}