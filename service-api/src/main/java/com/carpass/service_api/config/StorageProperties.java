package com.carpass.service_api.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuracoes de armazenamento de midia no Cloudflare R2 (API compativel com S3).
 */
@ConfigurationProperties(prefix = "carpass.storage.r2")
public class StorageProperties {

	private boolean enabled = false;
	private String endpoint = "";
	private String bucket = "";
	private String accessKey = "";
	private String secretKey = "";
	private String publicUrl = "";
	private long presignExpirationSeconds = 300L;

	public boolean isEnabled() {
		return enabled;
	}

	public void setEnabled(boolean enabled) {
		this.enabled = enabled;
	}

	public String getEndpoint() {
		return endpoint;
	}

	public void setEndpoint(String endpoint) {
		this.endpoint = endpoint;
	}

	public String getBucket() {
		return bucket;
	}

	public void setBucket(String bucket) {
		this.bucket = bucket;
	}

	public String getAccessKey() {
		return accessKey;
	}

	public void setAccessKey(String accessKey) {
		this.accessKey = accessKey;
	}

	public String getSecretKey() {
		return secretKey;
	}

	public void setSecretKey(String secretKey) {
		this.secretKey = secretKey;
	}

	public String getPublicUrl() {
		return publicUrl;
	}

	public void setPublicUrl(String publicUrl) {
		this.publicUrl = publicUrl;
	}

	public long getPresignExpirationSeconds() {
		return presignExpirationSeconds;
	}

	public void setPresignExpirationSeconds(long presignExpirationSeconds) {
		this.presignExpirationSeconds = presignExpirationSeconds;
	}
}
