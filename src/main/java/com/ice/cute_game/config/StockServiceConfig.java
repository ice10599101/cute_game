package com.ice.cute_game.config;

import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Configuration;

import java.io.File;
import java.util.concurrent.TimeUnit;

@Slf4j
@Configuration
public class StockServiceConfig implements CommandLineRunner {

    @Value("${stock.service.url:http://localhost:8000}")
    private String stockServiceUrl;

    @Value("${stock.service.auto-start:true}")
    private boolean autoStart;

    @Value("${stock.service.python-cmd:python}")
    private String pythonCmd;

    @Value("${stock.service.script-path:}")
    private String scriptPath;

    private Process pythonProcess;

    @Override
    public void run(String... args) {
        if (!autoStart) {
            log.info("[StockService] 自动启动已禁用，跳过Python后端启动");
            return;
        }

        String resolvedScriptPath = resolveScriptPath();
        if (resolvedScriptPath == null) {
            log.warn("[StockService] 未找到stock_data后端目录，跳过自动启动。请确保stock_data目录存在于项目根目录下");
            return;
        }

        startPythonService(resolvedScriptPath);
    }

    private String resolveScriptPath() {
        if (scriptPath != null && !scriptPath.isEmpty()) {
            return scriptPath;
        }

        String rootPath = System.getProperty("user.dir");
        String[] candidates = {
            rootPath + File.separator + "stock_data",
            rootPath + File.separator + ".." + File.separator + "stock_data"
        };

        for (String candidate : candidates) {
            File dir = new File(candidate);
            if (dir.exists() && dir.isDirectory()) {
                File mainPy = new File(dir, "app" + File.separator + "main.py");
                if (mainPy.exists()) {
                    String path = dir.getAbsolutePath();
                    log.info("[StockService] 找到stock_data目录: {}", path);
                    return path;
                }
            }
        }
        return null;
    }

    private void startPythonService(String stockDataPath) {
        try {
            String port = extractPort();

            ProcessBuilder pb = new ProcessBuilder(
                pythonCmd, "run.py",
                "--host", "0.0.0.0",
                "--port", port
            );
            pb.directory(new File(stockDataPath));
            pb.environment().put("PYTHONUNBUFFERED", "1");
            pb.redirectErrorStream(true);
            pb.inheritIO();

            log.info("[StockService] 正在启动Python后端... 目录: {} 端口: {}", stockDataPath, port);
            pythonProcess = pb.start();

            boolean started = waitForServiceReady(30);
            if (started) {
                log.info("[StockService] Python后端启动成功，端口: {}", port);
            } else {
                log.warn("[StockService] Python后端启动超时(30秒)，可能需要更长时间或手动检查");
            }

        } catch (Exception e) {
            log.error("[StockService] 启动Python后端失败: {}", e.getMessage());
            log.info("[StockService] 你可以手动启动: cd stock_data && python run.py");
        }
    }

    private String extractPort() {
        try {
            String port = stockServiceUrl.replaceAll(".*:(\\d+).*", "$1");
            return port.matches("\\d+") ? port : "8000";
        } catch (Exception e) {
            return "8000";
        }
    }

    private boolean waitForServiceReady(int maxWaitSeconds) {
        String healthUrl = stockServiceUrl + "/health";
        for (int i = 0; i < maxWaitSeconds; i++) {
            try {
                TimeUnit.SECONDS.sleep(1);
                java.net.URI uri = java.net.URI.create(healthUrl);
                java.net.HttpURLConnection conn = (java.net.HttpURLConnection)
                    uri.toURL().openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(2000);
                conn.setReadTimeout(2000);
                int code = conn.getResponseCode();
                conn.disconnect();
                if (code == 200) return true;
            } catch (Exception ignored) {}
        }
        return false;
    }

    @PreDestroy
    public void stopPythonService() {
        if (pythonProcess != null && pythonProcess.isAlive()) {
            log.info("[StockService] 正在停止Python后端...");
            pythonProcess.destroy();
            try {
                if (!pythonProcess.waitFor(5, TimeUnit.SECONDS)) {
                    pythonProcess.destroyForcibly();
                }
            } catch (InterruptedException e) {
                pythonProcess.destroyForcibly();
            }
            log.info("[StockService] Python后端已停止");
        }
    }
}
