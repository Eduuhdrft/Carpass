package com.carpass.service_api.service;

import java.net.URI;
import java.time.Duration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.carpass.service_api.config.StorageProperties;
import com.carpass.service_api.exception.BusinessException;

import jakarta.annotation.PreDestroy;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

/**
 * Integracao minima com Cloudflare R2 via API S3 para presigned URLs de upload direto.
 */
@Service
public class R2StorageService {

	private static final Logger log = LoggerFactory.getLogger(R2StorageService.class);

	private final StorageProperties properties;
	private S3Presigner presigner;
	private S3Client s3Client;

	public R2StorageService(StorageProperties properties) {
		this.properties = properties;
		if (properties.isEnabled()) {
			validateConfig(properties);
			StaticCredentialsProvider credentials = StaticCredentialsProvider.create(
					AwsBasicCredentials.create(properties.getAccessKey(), properties.getSecretKey()));
			URI endpointUri = URI.create(properties.getEndpoint());
			S3Configuration s3Config = S3Configuration.builder()
					.pathStyleAccessEnabled(true)
					.build();

			this.presigner = S3Presigner.builder()
					.endpointOverride(endpointUri)
					.region(Region.of("auto"))
					.credentialsProvider(credentials)
					.serviceConfiguration(s3Config)
					.build();

			this.s3Client = S3Client.builder()
					.endpointOverride(endpointUri)
					.region(Region.of("auto"))
					.credentialsProvider(credentials)
					.serviceConfiguration(s3Config)
					.build();
		}
	}

	public String createPresignedPutUrl(String objectKey, String contentType, long sizeBytes) {
		if (!properties.isEnabled() || presigner == null) {
			throw new BusinessException("Armazenamento de midia (Cloudflare R2) nao configurado neste ambiente.");
		}

		PutObjectRequest objectRequest = PutObjectRequest.builder()
				.bucket(properties.getBucket())
				.key(objectKey)
				.contentType(contentType)
				.contentLength(sizeBytes)
				.build();

		PutObjectPresignRequest presignRequest = PutObjectPresignRequest.builder()
				.signatureDuration(Duration.ofSeconds(properties.getPresignExpirationSeconds()))
				.putObjectRequest(objectRequest)
				.build();

		PresignedPutObjectRequest presigned = presigner.presignPutObject(presignRequest);
		return presigned.url().toString();
	}

	public int verifyObjectAndGetSize(String objectKey, int maxBytes) {
		if (!properties.isEnabled() || s3Client == null) {
			return -1;
		}
		try {
			var head = s3Client.headObject(b -> b.bucket(properties.getBucket()).key(objectKey));
			long length = head.contentLength() == null ? 0L : head.contentLength();
			if (length <= 0 || length > maxBytes) {
				throw new BusinessException("Tamanho do arquivo enviado ao R2 excede o limite permitido.");
			}
			return (int) length;
		} catch (BusinessException ex) {
			throw ex;
		} catch (Exception ex) {
			throw new BusinessException("Arquivo ainda nao encontrado no armazenamento R2.");
		}
	}

	public void deleteObjectQuietly(String objectKey) {
		if (!properties.isEnabled() || s3Client == null) {
			return;
		}
		try {
			s3Client.deleteObject(DeleteObjectRequest.builder()
					.bucket(properties.getBucket())
					.key(objectKey)
					.build());
		} catch (Exception ex) {
			log.warn("Falha ao remover objeto {} do R2 (sera ignorado): {}", objectKey, ex.getMessage());
		}
	}

	public String buildPublicUrl(String objectKey) {
		String base = properties.getPublicUrl();
		if (base == null || base.isBlank()) {
			return objectKey;
		}
		return base.replaceAll("/+$", "") + "/" + objectKey;
	}

	public long getPresignExpirationSeconds() {
		return properties.getPresignExpirationSeconds();
	}

	private void validateConfig(StorageProperties props) {
		if (isBlank(props.getEndpoint()) || isBlank(props.getBucket())
				|| isBlank(props.getAccessKey()) || isBlank(props.getSecretKey())
				|| isBlank(props.getPublicUrl())) {
			throw new IllegalStateException(
					"CARPASS_R2_ENABLED=true exige CARPASS_R2_ENDPOINT, CARPASS_R2_BUCKET, CARPASS_R2_ACCESS_KEY, CARPASS_R2_SECRET_KEY e CARPASS_R2_PUBLIC_URL.");
		}
	}

	private boolean isBlank(String value) {
		return value == null || value.isBlank();
	}

	@PreDestroy
	void close() {
		if (presigner != null) {
			presigner.close();
		}
		if (s3Client != null) {
			s3Client.close();
		}
	}
}
