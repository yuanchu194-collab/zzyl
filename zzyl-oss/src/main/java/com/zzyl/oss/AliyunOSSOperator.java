package com.zzyl.oss;

import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.aliyun.oss.common.auth.CredentialsProviderFactory;
import com.aliyun.oss.common.auth.EnvironmentVariableCredentialsProvider;
import com.aliyun.oss.model.CannedAccessControlList;
import com.aliyun.oss.model.ObjectMetadata;
import com.aliyun.oss.model.PutObjectRequest;
import com.zzyl.common.utils.file.FileUploadUtils;
import com.zzyl.common.utils.file.MimeTypeUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Component
public class AliyunOSSOperator {
    @Autowired
    private AliyunOSSProperties ossProperties;

    /**
     * 上传文件到阿里云 OSS，并返回可访问的完整 URL。
     * OSS 凭证由 SDK 从 OSS_ACCESS_KEY_ID 和 OSS_ACCESS_KEY_SECRET 环境变量读取。
     */
    public String upload(MultipartFile file) throws Exception {
        FileUploadUtils.assertAllowed(file, MimeTypeUtils.DEFAULT_ALLOWED_EXTENSION);

        String endpoint = ossProperties.getEndpoint();
        String bucketName = ossProperties.getBucketName();
        if (endpoint == null || endpoint.trim().isEmpty() || bucketName == null || bucketName.trim().isEmpty()) {
            throw new IllegalStateException("阿里云 OSS 的 endpoint 或 bucketName 未配置");
        }

        String extension = FileUploadUtils.getExtension(file);
        EnvironmentVariableCredentialsProvider credentialsProvider = CredentialsProviderFactory.newEnvironmentVariableCredentialsProvider();

        String dir = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
        String objectName = "upload/" + dir + "/" + UUID.randomUUID().toString().replace("-", "") + "." + extension;

        OSS ossClient = new OSSClientBuilder().build(endpoint, credentialsProvider);
        try (InputStream inputStream = file.getInputStream()) {
            ObjectMetadata metadata = new ObjectMetadata();
            if (file.getContentType() != null && !file.getContentType().isEmpty()) {
                metadata.setContentType(file.getContentType());
            }
            ossClient.putObject(new PutObjectRequest(bucketName, objectName, inputStream, metadata));
            ossClient.setObjectAcl(bucketName, objectName, CannedAccessControlList.PublicRead);
        } finally {
            ossClient.shutdown();
        }

        return buildObjectUrl(endpoint, bucketName, objectName);
    }

    private String buildObjectUrl(String endpoint, String bucketName, String objectName) {
        String normalizedEndpoint = endpoint.trim().replaceAll("/$", "");
        if (!normalizedEndpoint.startsWith("http://") && !normalizedEndpoint.startsWith("https://")) {
            normalizedEndpoint = "https://" + normalizedEndpoint;
        }
        int schemeEnd = normalizedEndpoint.indexOf("://") + 3;
        return normalizedEndpoint.substring(0, schemeEnd) + bucketName + "."
                + normalizedEndpoint.substring(schemeEnd) + "/" + objectName;
    }
}
