package org.ruoyi.chat.util;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Optional;
import java.util.Set;


public class ImageUrlChecker {

    private static final Set<String> IMAGE_EXTENSIONS = Set.of(
            ".jpg", ".jpeg", ".png", ".gif", ".bmp",
            ".webp", ".svg", ".tiff", ".tif", ".ico"
    );

    private static final Set<String> IMAGE_MIME_TYPES = Set.of(
            "image/jpeg", "image/png", "image/gif",
            "image/bmp", "image/webp", "image/svg+xml"
    );

    private static final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    /**
     * 简单方法：通过文件扩展名判断
     */
    public static boolean isImageUrl(String url) {
        if (url == null || url.isBlank()) {
            return false;
        }

        String path = extractPath(url);
        return IMAGE_EXTENSIONS.stream()
                .anyMatch(ext -> path.endsWith(ext));
    }

    /**
     * 准确方法：发送HEAD请求检查Content-Type
     */
    public static boolean isImageUrlByHttp(String url) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .method("HEAD", HttpRequest.BodyPublishers.noBody())
                    .timeout(Duration.ofSeconds(5))
                    .header("User-Agent", "Mozilla/5.0")
                    .build();

            HttpResponse<Void> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.discarding()
            );

            Optional<String> contentType = response.headers()
                    .firstValue("Content-Type");

            return contentType
                    .map(String::toLowerCase)
                    .map(ct -> IMAGE_MIME_TYPES.stream().anyMatch(ct::contains))
                    .orElse(false);

        } catch (IOException | InterruptedException e) {
            return false;
        }
    }

    /**
     * 提取URL路径（移除查询参数和片段）
     */
    private static String extractPath(String url) {
        try {
            URI uri = URI.create(url);
            return uri.getPath().toLowerCase();
        } catch (Exception e) {
            return url.toLowerCase();
        }
    }

    /**
     * 使用switch表达式判断（Java 17特性）
     */
    public static String getImageType(String url) {
        String path = extractPath(url).toLowerCase();

        return switch (getExtension(path)) {
            case "jpg", "jpeg" -> "JPEG图片";
            case "png" -> "PNG图片";
            case "gif" -> "GIF图片";
            case "webp" -> "WebP图片";
            case "svg" -> "SVG矢量图";
            case "bmp" -> "BMP图片";
            case "ico" -> "图标文件";
            default -> "非图片文件";
        };
    }

    private static String getExtension(String path) {
        int dotIndex = path.lastIndexOf('.');
        return dotIndex > 0 ? path.substring(dotIndex + 1) : "";
    }

    public static void main(String[] args) {
        // 测试用例
        var testUrls = new String[] {
                "https://example.com/photo.jpg",
                "https://example.com/image.png?width=500",
                "https://example.com/document.pdf",
                "https://cdn.example.com/assets/logo.svg",
                "https://example.com/file.txt"
        };

        System.out.println("=== 扩展名检查 ===");
        for (String url : testUrls) {
            boolean isImage = isImageUrl(url);
            String type = getImageType(url);
            System.out.printf("%-50s => %s [%s]%n",
                    url,
                    isImage ? "✓" : "✗",
                    type
            );
        }
    }
}
