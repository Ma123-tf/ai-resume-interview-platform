package com.ai.resume.oss;

import com.ai.resume.config.PlatformProperties;
import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.aliyun.oss.model.ObjectMetadata;
import com.aliyun.oss.model.OSSObject;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * 阿里云 OSS 文件服务
 */
@Slf4j
@Service
public class OssService {

    private final PlatformProperties props;
    private final OSS client;

    public OssService(PlatformProperties props) {
        this.props = props;
        String endpoint = props.getOss().getEndpoint();
        if (endpoint.startsWith("https://")) {
            endpoint = endpoint.substring(8);
        } else if (endpoint.startsWith("http://")) {
            endpoint = endpoint.substring(7);
        }
        this.client = new OSSClientBuilder().build(
                endpoint, props.getOss().getAccessKeyId(), props.getOss().getAccessKeySecret());
    }

    public String upload(byte[] bytes, String originalFilename, String contentType, String dir) {
        String datePath = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMM"));
        String key = dir + "/" + datePath + "/" + UUID.randomUUID().toString().replace("-", "") + getExt(originalFilename);
        ObjectMetadata metadata = new ObjectMetadata();
        metadata.setContentType(contentType);
        metadata.setContentLength(bytes.length);
        client.putObject(props.getOss().getBucket(), key, new ByteArrayInputStream(bytes), metadata);
        return normalizeBaseUrl() + "/" + key;
    }

    /** 按访问 URL 反查对象并下载（用于「重新解析简历」等场景） */
    public byte[] download(String url) {
        String key = resolveKey(url);
        if (key == null) {
            return null;
        }
        try {
            OSSObject object = client.getObject(props.getOss().getBucket(), key);
            try (InputStream in = object.getObjectContent()) {
                return in.readAllBytes();
            }
        } catch (Exception e) {
            log.warn("OSS下载失败 key={} : {}", key, e.getMessage());
            throw new com.ai.resume.common.BusinessException(
                    com.ai.resume.common.ErrorCode.SERVER_ERROR, "原始文件下载失败，请重新上传简历");
        }
    }

    private String resolveKey(String url) {
        if (url == null || url.isBlank()) {
            return null;
        }
        String base = normalizeBaseUrl();
        if (url.startsWith(base + "/")) {
            return url.substring(base.length() + 1);
        }
        int protoEnd = url.indexOf("://");
        int slash = url.indexOf('/', protoEnd > 0 ? protoEnd + 3 : 0);
        return slash > 0 ? url.substring(slash + 1) : null;
    }

    private String normalizeBaseUrl() {
        String base = props.getOss().getBaseUrl();
        // 模板里的占位域名会把图片/附件地址写错，这里自动回退到真实 bucket 域名
        if (base == null || base.isBlank() || base.contains("your-bucket")) {
            return "https://" + props.getOss().getBucket() + "." + props.getOss().getEndpoint();
        }
        return base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
    }

    private String getExt(String name) {
        if (name == null || !name.contains(".")) {
            return "";
        }
        return name.substring(name.lastIndexOf(".")).toLowerCase();
    }
}
