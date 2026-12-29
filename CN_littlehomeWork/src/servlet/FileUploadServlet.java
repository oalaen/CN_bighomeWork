package servlet;

import auth.JsonResponse;
import auth.SessionAuth;

import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.Part;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 文件上传接口
 * POST /upload  multipart 表单：file=文件
 * 保存到 web/uploads 目录，返回文件名、访问相对路径、大小
 */
@WebServlet("/upload")
@MultipartConfig(maxFileSize = 10 * 1024 * 1024, maxRequestSize = 15 * 1024 * 1024)
public class FileUploadServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        if (SessionAuth.account(request) == null) {
            JsonResponse.send(response, 401, 0, "请先登录", null);
            return;
        }
        try {
            Part part = request.getPart("file");
            if (part == null || part.getSize() <= 0) {
                JsonResponse.send(response, 400, 0, "未选择文件", null);
                return;
            }

            String originalName = part.getSubmittedFileName();
            if (originalName == null || originalName.trim().isEmpty()) {
                JsonResponse.send(response, 400, 0, "文件名不合法", null);
                return;
            }
            // 清洗文件名，去掉可能的路径分隔符，防止路径穿越
            originalName = originalName.replaceAll("[/\\\\:*?\"<>|]", "_");

            // 存储目录：web/uploads
            String uploadDir = request.getServletContext().getRealPath("/uploads");
            File dir = new File(uploadDir);
            if (!dir.exists()) {
                dir.mkdirs();
            }

            // 时间戳前缀防重名，保留原始扩展名
            String ext = "";
            int dot = originalName.lastIndexOf('.');
            if (dot >= 0) {
                ext = originalName.substring(dot);
            }
            String storedName = System.currentTimeMillis() + "_" + (dot >= 0 ? originalName.substring(0, dot) : originalName).replaceAll("\\s+", "") + ext;
            Path target = new File(dir, storedName).toPath();

            try (InputStream in = part.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("fileName", originalName);
            data.put("filePath", "uploads/" + storedName);
            data.put("fileSize", part.getSize());
            JsonResponse.send(response, 201, 1, "上传成功", data);
        } catch (Exception e) {
            log("文件上传失败", e);
            JsonResponse.send(response, 500, 0, "文件上传失败：" + e.getMessage(), null);
        }
    }
}
